package tormozit;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

import tormozit.BslMethodParameterTypes.CheckComments;
import tormozit.BslMethodParameterTypes.IndexedTypes.InputLookup;
import tormozit.early.BslSyntaxErrors;

/** Перепроверяет вызовы открытых редакторов после записи документированных сигнатур. */
final class SavedBslInputChecks
{
    private static final String LOG = "bsl-saved-input-checks";
    private static final Object LOCK = new Object();
    private static final ThreadLocal<EditorPass> ACTIVE = new ThreadLocal<>();
    private static final Map<XtextResource, EditorPass> RUNNING = new WeakHashMap<>();
    private static final Map<XtextResource, Map<Call, InputShape>> CHECKED = new WeakHashMap<>();
    private static final Map<Call, SavedInputs> REFRESHED = new HashMap<>();

    private record Call(URI method, String name, int count) {}

    /** null вместо формы означает, что типы нельзя достоверно сравнить по именам. */
    private record InputShape(List<Set<String>> parameters) {}

    private record SavedInputs(String version, InputShape shape, List<List<TypeItem>> types) {}

    private SavedBslInputChecks() {}

    static void begin(XtextResource resource, boolean partial)
    {
        var pass = new EditorPass(resource.getURI(), partial, false);
        synchronized (LOCK)
        {
            RUNNING.put(resource, pass);
        }
        ACTIVE.set(pass);
    }

    static void end()
    {
        ACTIVE.remove();
    }

    static EditorPass editorPass()
    {
        return ACTIVE.get();
    }

    static List<TypeItem> documentedTypes(Method method, FormalParam parameter)
    {
        EditorPass pass = ACTIVE.get();
        if (pass == null || !method.isExport() || method.getName() == null)
            return null;
        URI owner = method.eResource().getURI();
        if (!ForeignModuleModel.isBslResource(owner) || owner.equals(pass.caller)
            || !ForeignModuleModel.isBslResource(pass.caller) || !owner.segment(1).equals(pass.caller.segment(1)))
            return null;
        int position = method.getFormalParams().indexOf(parameter);
        if (position < 0)
            return null;
        var call = new Call(EcoreUtil.getURI(method), method.getName().toLowerCase(Locale.ROOT), method.getFormalParams().size());
        SavedInputs saved = pass.current(call);
        pass.remember(call, saved != null ? saved.shape() : null);
        return saved == null ? null : copyFreeTypes(List.of(saved.types().get(position))).get(0);
    }

    static final class EditorPass
    {
        private final URI caller;
        private final boolean partial;
        private final boolean observeOnly;
        private final Map<Call, InputShape> calls = new HashMap<>();
        private final Map<URI, String> versions = new HashMap<>();

        private EditorPass(URI caller, boolean partial, boolean observeOnly)
        {
            this.caller = caller;
            this.partial = partial;
            this.observeOnly = observeOnly;
        }

        static EditorPass observeBatch(URI caller)
        {
            return new EditorPass(caller, false, true);
        }

        CheckedCalls snapshot()
        {
            synchronized (LOCK)
            {
                return new CheckedCalls(calls);
            }
        }

        InputLookup inputs(URI source, String name, int count, Supplier<InputLookup> indexed)
        {
            var call = new Call(source, name.toLowerCase(Locale.ROOT), count);
            SavedInputs saved = current(call);
            InputLookup result = saved != null ? new InputLookup("saved-inputs", 0, copyFreeTypes(saved.types())) : indexed.get();
            remember(call, saved != null ? saved.shape() : indexedShape(result.types()));
            return result;
        }

        private SavedInputs current(Call call)
        {
            if (observeOnly)
                return null;
            SavedInputs saved;
            synchronized (LOCK)
            {
                saved = REFRESHED.get(call);
            }
            // Снимок не перекрывает новую несохранённую редакцию исходного модуля.
            URI owner = call.method().trimFragment();
            if (saved != null && !versions.containsKey(owner))
                versions.put(owner, BslModuleVersion.savedFile(owner));
            return saved != null && saved.version().equals(versions.get(owner)) ? saved : null;
        }

        private void remember(Call call, InputShape shape)
        {
            synchronized (LOCK)
            {
                // Индекс мог дать точную форму раньше, чем проверка читала комментарий из AST.
                if (shape != null || !calls.containsKey(call))
                    calls.put(call, shape);
            }
        }
    }

    static void finished(XtextResource resource, boolean complete)
    {
        boolean outdated;
        synchronized (LOCK)
        {
            EditorPass pass = RUNNING.remove(resource);
            if (pass == null || !complete)
                return;
            Map<Call, InputShape> checked = CHECKED.computeIfAbsent(resource, ignored -> new HashMap<>());
            if (!pass.partial)
                checked.clear();
            checked.putAll(pass.calls);
            // Сохранение могло завершиться, пока проверялись вызовы по старой сигнатуре.
            outdated = pass.calls.entrySet().stream().anyMatch(entry -> {
                SavedInputs current = REFRESHED.get(entry.getKey());
                return current != null && !pass.versions.containsKey(entry.getKey().method().trimFragment())
                    && !sameKnownShape(entry.getValue(), current.shape());
            });
            Global.tempLog(LOG, "checked caller=" + resource.getURI() + " partial=" + pass.partial
                + " calls=" + pass.calls.size() + " covered=" + checked.size() + " outdated=" + outdated);
        }
        if (outdated)
            scheduleEditorChecks(Set.of(resource.getURI()));
    }

    static final class CheckedCalls
    {
        private final Map<Call, InputShape> calls;

        private CheckedCalls(Map<Call, InputShape> calls)
        {
            this.calls = Collections.unmodifiableMap(new HashMap<>(calls));
        }

        CheckedCalls merge(CheckedCalls other)
        {
            Map<Call, InputShape> combined = new HashMap<>(calls);
            other.calls.forEach((call, shape) ->
            {
                if (shape != null || !combined.containsKey(call))
                    combined.put(call, shape);
            });
            return new CheckedCalls(combined);
        }

        void writeTo(DataOutput out) throws IOException
        {
            out.writeInt(calls.size());
            for (var entry : calls.entrySet())
            {
                Call call = entry.getKey();
                out.writeUTF(call.method().toString());
                out.writeUTF(call.name());
                out.writeInt(call.count());
                InputShape shape = entry.getValue();
                out.writeBoolean(shape != null);
                if (shape == null)
                    continue;
                List<Set<String>> parameters = shape.parameters();
                out.writeInt(parameters.size());
                for (Set<String> types : parameters)
                {
                    out.writeInt(types.size());
                    for (String type : types)
                        out.writeUTF(type);
                }
            }
        }

        static CheckedCalls readFrom(DataInput in) throws IOException
        {
            Map<Call, InputShape> calls = new HashMap<>();
            int count = readSize(in);
            for (int i = 0; i < count; i++)
            {
                var call = new Call(URI.createURI(in.readUTF()), in.readUTF(), in.readInt());
                if (!in.readBoolean())
                {
                    calls.put(call, null);
                    continue;
                }
                int arity = readSize(in);
                List<Set<String>> parameters = new ArrayList<>(arity);
                for (int parameter = 0; parameter < arity; parameter++)
                {
                    int typeCount = readSize(in);
                    Set<String> types = new HashSet<>();
                    for (int type = 0; type < typeCount; type++)
                        types.add(in.readUTF());
                    parameters.add(Set.copyOf(types));
                }
                calls.put(call, new InputShape(List.copyOf(parameters)));
            }
            return new CheckedCalls(calls);
        }

        private static int readSize(DataInput in) throws IOException
        {
            int size = in.readInt();
            if (size < 0 || size > 1_000_000)
                throw new IOException("Invalid checked calls size"); //$NON-NLS-1$
            return size;
        }
    }

    static CheckedCalls snapshotCheckedCalls(XtextResource resource)
    {
        synchronized (LOCK)
        {
            return new CheckedCalls(CHECKED.getOrDefault(resource, Map.of()));
        }
    }

    static void restoreCheckedCalls(XtextResource resource, CheckedCalls snapshot)
    {
        synchronized (LOCK)
        {
            if (snapshot.calls.isEmpty())
                CHECKED.remove(resource);
            else
                CHECKED.put(resource, new HashMap<>(snapshot.calls));
        }
    }

    static void saved(IFile file, long stamp)
    {
        URI source = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
        if (!ForeignModuleModel.isBslResource(source))
            return;
        Set<URI> open = BslQueryResultTypes.openDocuments().stream().map(document -> document.getResourceURI())
            .collect(Collectors.toSet());
        Map<URI, Map<Call, InputShape>> consumers = new HashMap<>();
        synchronized (LOCK)
        {
            CHECKED.keySet().removeIf(resource -> !open.contains(resource.getURI()));
            CHECKED.forEach((resource, calls) -> collect(source, resource, calls, consumers));
            RUNNING.forEach((resource, pass) -> collect(source, resource, pass.calls, consumers));
            Set<Call> watched = new HashSet<>();
            CHECKED.values().forEach(calls -> watched.addAll(calls.keySet()));
            RUNNING.values().forEach(pass -> watched.addAll(pass.calls.keySet()));
            REFRESHED.keySet().removeIf(call -> source.equals(call.method().trimFragment()) || !watched.contains(call));
        }
        Global.tempLog(LOG, "save source=" + source + " stamp=" + stamp + " consumers=" + consumers.keySet());
        if (consumers.isEmpty())
            return;
        Job job = new Job("Комфорт: обновление типов параметров сохранённого модуля")
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                refresh(file, source, stamp, consumers, monitor);
                return monitor.isCanceled() ? Status.CANCEL_STATUS : Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.setRule(ForeignModuleModel.SERIAL);
        job.schedule();
    }

    private static void collect(URI source, XtextResource caller, Map<Call, InputShape> calls,
        Map<URI, Map<Call, InputShape>> consumers)
    {
        calls.forEach((call, shape) -> {
            if (source.equals(call.method().trimFragment()))
                consumers.computeIfAbsent(caller.getURI(), ignored -> new HashMap<>()).put(call, shape);
        });
    }

    private static void refresh(IFile file, URI source, long stamp, Map<URI, Map<Call, InputShape>> consumers,
        IProgressMonitor monitor)
    {
        if (monitor.isCanceled() || file.getModificationStamp() != stamp)
            return;
        Set<Call> calls = new HashSet<>();
        consumers.values().forEach(entries -> calls.addAll(entries.keySet()));
        try
        {
            Map<Call, SavedInputs> current = ForeignModuleModel.readFresh(source, file, resource -> {
                if (!(resource instanceof XtextResource xtext))
                    return null;
                String version = BslModuleVersion.synchronizedFile(file);
                return version != null && version.equals(BslModuleVersion.ofModel(xtext))
                    && xtext.getParseResult() != null && !BslSyntaxErrors.hasErrors(xtext.getParseResult())
                    ? readInputs(xtext, version, calls, monitor) : null;
            }).value();
            if (current == null || monitor.isCanceled() || file.getModificationStamp() != stamp)
            {
                Global.tempLog(LOG, "discard source=" + source + " stamp=" + stamp + " ready=" + (current != null)
                    + " canceled=" + monitor.isCanceled() + " currentStamp=" + file.getModificationStamp());
                return;
            }
            synchronized (LOCK)
            {
                if (file.getModificationStamp() != stamp)
                    return;
                BslXtextDocumentHook.invalidateOpeningValidationResults(file.getProject());
                REFRESHED.putAll(current);
            }
            Set<URI> changed = new HashSet<>();
            consumers.forEach((caller, entries) -> {
                if (entries.entrySet().stream().anyMatch(entry -> {
                    SavedInputs fresh = current.get(entry.getKey());
                    return fresh == null || !sameKnownShape(entry.getValue(), fresh.shape());
                }))
                    changed.add(caller);
            });
            Global.tempLog(LOG, "compared source=" + source + " stamp=" + stamp + " calls=" + calls.size()
                + " ready=" + current.size() + " recheck=" + changed);
            scheduleEditorChecks(changed);
        }
        catch (RuntimeException failure)
        {
            Global.tempLogException(LOG, "refresh source=" + source + " stamp=" + stamp, failure);
        }
    }

    private static Map<Call, SavedInputs> readInputs(XtextResource resource, String version, Set<Call> calls,
        IProgressMonitor monitor)
    {
        var comments = new CheckComments();
        Map<Call, SavedInputs> result = new HashMap<>();
        for (Call call : calls)
        {
            if (monitor.isCanceled())
                break;
            if (!(resource.getEObject(call.method().fragment()) instanceof Method method) || !method.isExport()
                || method.getName() == null || !call.name().equals(method.getName().toLowerCase(Locale.ROOT)))
                continue;
            var signature = comments.indexedSignature(method, resource).types();
            if (call.count() < signature.minimum() || call.count() > signature.maximum())
                continue;
            List<Set<String>> names = new ArrayList<>(call.count());
            List<List<TypeItem>> types = new ArrayList<>(call.count());
            boolean known = true;
            for (int i = 0; i < call.count(); i++)
            {
                List<String> indexed = signature.inputs().get(i);
                known &= indexed != null;
                names.add(indexed != null ? Set.copyOf(indexed) : Set.of());
                List<TypeItem> declared = indexed != null
                    ? BslMethodParameterTypes.materializeSavedInputNames(method, resource, indexed) : null;
                if (declared == null)
                    declared = comments.types(method, method.getFormalParams().get(i));
                types.add(declared == null ? List.of() : declared);
            }
            result.put(call, new SavedInputs(version, known ? new InputShape(List.copyOf(names)) : null,
                copyFreeTypes(types)));
        }
        return result;
    }

    private static boolean sameKnownShape(InputShape old, InputShape current)
    {
        return old != null && old.equals(current);
    }

    private static InputShape indexedShape(List<List<TypeItem>> types)
    {
        return types == null ? null : new InputShape(types.stream()
            .map(parameter -> parameter.stream().map(McoreUtil::getTypeName).collect(Collectors.toSet())).toList());
    }

    private static List<List<TypeItem>> copyFreeTypes(List<List<TypeItem>> types)
    {
        return types.stream().map(parameter -> parameter.stream()
            .map(type -> type.eResource() == null ? (TypeItem)EcoreUtil.copy(type) : type).toList()).toList();
    }

    private static void scheduleEditorChecks(Set<URI> consumers)
    {
        if (consumers.isEmpty())
            return;
        Job.createSystem("Комфорт: перепроверка вызовов сохранённого модуля", monitor -> {
            for (URI consumer : consumers)
                for (var document : BslQueryResultTypes.openDocuments(consumer))
                {
                    if (monitor.isCanceled())
                        return;
                    try
                    {
                        document.internalModify(resource -> {
                            if (resource instanceof BslResource bsl && bsl.isOnlyMethodReparse())
                            {
                                var parse = bsl.getParseResult();
                                if (parse != null)
                                    bsl.setParseResult(BslSyntaxErrors.copyAsFullResult(parse, parse.getRootNode()));
                            }
                            return null;
                        });
                        Global.tempLog(LOG, "restart caller=" + consumer);
                        BslXtextDocumentHook.prepareTypeRefreshValidation(document, Set.of(consumer));
                        ContentAssistSessionReloader.restartEditorValidation(document);
                    }
                    catch (RuntimeException failure)
                    {
                        Global.tempLogException(LOG, "restart caller=" + consumer, failure);
                    }
                }
        }).schedule();
    }
}
