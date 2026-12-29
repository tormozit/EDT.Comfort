package tormozit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.diagnostics.ExceptionDiagnostic;
import org.eclipse.xtext.diagnostics.Severity;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.ui.editor.validation.AnnotationIssueProcessor;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.validation.CheckMode;
import org.eclipse.xtext.validation.CheckType;
import org.eclipse.xtext.validation.Issue;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.texteditor.IDocumentProvider;
import org.eclipse.ui.texteditor.IDocumentProviderExtension;
import org.eclipse.ui.texteditor.IElementStateListener;
import org.eclipse.ui.texteditor.IElementStateListenerExtension;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.event.BmEvent;
import com._1c.g5.v8.bm.integration.IBmLifecycleListener;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.bm.integration.event.IBmSyncEventListener;
import com._1c.g5.v8.dt.bsl.model.BslContextDef;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment.Description;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.model.BslIndexPackage;
import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.model.ExplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleContextDefIndex;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.BslLightClusteringBuilderStateCallback;
import com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.bsl.validation.BslCancelableDiagnostician;
import com._1c.g5.v8.dt.bsl.validation.IBslValidationContributor.ContextHolderAdapter;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.core.bm.launch.IBmLaunchLifecycleListenerContributor;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.lcore.validation.IResourceValidatorListener;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerIndex;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com._1c.g5.v8.dt.validation.git.IGitMarkerFilterManager;
import com.e1c.g5.v8.dt.check.settings.CheckSettingsChange;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com.e1c.g5.v8.dt.check.settings.ICheckSettingsChangeListener;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsManager;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsChangeListener;
import com.e1c.g5.dt.core.api.naming.INamingService;

import tormozit.early.BslSyntaxErrors;

/**
 * Штатная EDT в {@code CustomXtextDocumentLocker.waitUpdatingDataModel} на UI-потоке
 * спит до 5 с ({@code Thread.sleep(25)}), пока не сменится parse result — в том числе
 * при Ctrl+S из {@code BslBreakpointMarkerUpdater.updateMarker}. Комфорт на потоке UI
 * этот цикл пропускает: сохранение не блокирует интерфейс.
 *
 * <p>Вплетение в блокировщик — в раннем бандле ({@code tormozit.early.Activator}, цель
 * {@code DOC_LOCKER}): класс грузится раньше активации основного бандла, а агента перезагрузки
 * классов в EDT нет, поэтому вплетение отсюда не срабатывало ни разу (временный лог 15.10.2026
 * 10:33). Здесь — только функция пропуска ожидания ({@link #PROP_SKIP_WAIT}); ранний бандл
 * зовёт её через {@code System.getProperties}.
 */
public final class BslXtextDocumentHook implements IStartup
{
    private static Object normalizeGlobalExportUri(Object candidate, Object resourceUri)
    {
        if (!(candidate instanceof URI uri) || !uri.isRelative() || !uri.hasEmptyPath()
            || !(resourceUri instanceof URI base) || !base.isPlatformResource()
            || !"bsl".equalsIgnoreCase(base.fileExtension())) //$NON-NLS-1$
            return candidate;
        String fragment = uri.fragment();
        if (fragment == null || !(fragment.startsWith("/0/@contextDef/@methods.") //$NON-NLS-1$
            || fragment.startsWith("/0/@contextDef/@properties."))) //$NON-NLS-1$
            return candidate;

        // CopiedResourceDescription хранит прокси, а LightStateBasedContainer сравнивает URI его файла с проектом.
        return uri.resolve(base);
    }

    /** Совпадает с {@code EarlyWeaving.PROP_SKIP_WAIT} раннего бандла. */
    static final String PROP_SKIP_WAIT = "tormozit.bslXtextDoc.skipWaitUpdatingDataModel"; //$NON-NLS-1$
    /** Совпадает с {@code EarlyWeaving.PROP_ASSIST_READ_DEPTH}: глубина вплетённого чтения на потоке. */
    private static final String PROP_ASSIST_READ_DEPTH = "tormozit.bslXtextDoc.assistReadDepth"; //$NON-NLS-1$
    /** Совпадает с {@code EarlyWeaving.PROP_ASSIST_READ_OBSERVER}. */
    private static final String PROP_ASSIST_READ_OBSERVER = "tormozit.bslXtextDoc.assistReadObserver"; //$NON-NLS-1$
    /** Совпадает с {@code EarlyWeaving.PROP_DOC_LOCKER_PATCH}: итог вплетения в блокировщик. */
    private static final String PROP_DOC_LOCKER_PATCH = "tormozit.bslXtextDoc.lockerPatch"; //$NON-NLS-1$
    private static final String CMD_SAVE = "org.eclipse.ui.file.save"; //$NON-NLS-1$

    private static final AtomicInteger SAVE_SKIP = new AtomicInteger();
    private static final AtomicInteger SAVE_WAIT = new AtomicInteger();
    private static final ThreadLocal<Long> SAVE_STARTED_MS = new ThreadLocal<>();
    private static final ThreadLocal<String> SAVE_MODULE = new ThreadLocal<>();
    private static volatile boolean saveActive;
    private static volatile long saveUiUntilMs;
    private static final AtomicBoolean uiInstalled = new AtomicBoolean();

    /**
     * Наблюдатель раннего бандла: ожидание монитора ресурса и блокировки чтения во вплетённом
     * {@code readOnlyForContentAssist} (от 5 мс) и ошибки рефлексии.
     */
    private static void observeAssistRead(String event, Long ms)
    {
        if (event.startsWith("lockDiag.")) //$NON-NLS-1$
        {
            Global.tempLog("assist-lock-wait", event + " waitMs=" + ms //$NON-NLS-1$ //$NON-NLS-2$
                + " observerThread=" + Thread.currentThread().getName()); //$NON-NLS-1$
            return;
        }
        SmartContentAssistProcessor.uiBlockLog("modelSync.readLock", //$NON-NLS-1$
            event + " waitMs=" + ms + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Итог вплетения раннего бандла: {@code woven wait=1 read=1}; {@code null} — класс через хук не проходил. */
    private static String lockerPatch()
    {
        return System.getProperty(PROP_DOC_LOCKER_PATCH);
    }

    /**
     * Как можно раньше, из {@link Activator#start}: функция пропуска ожидания должна стоять до
     * первого сохранения.
     */
    public static void install()
    {
        System.getProperties().put("tormozit.globalExport.copyUri", //$NON-NLS-1$
            (BiFunction<Object, Object, Object>) BslXtextDocumentHook::normalizeGlobalExportUri);
        IncrementalEditorValidation.install();
        SavedModuleValidation.install();
        System.getProperties().put(PROP_SKIP_WAIT,
            (BooleanSupplier) BslXtextDocumentHook::skipWaitUpdatingDataModel);
        // #region agent log
        System.getProperties().put(PROP_ASSIST_READ_OBSERVER,
            (BiConsumer<String, Long>) BslXtextDocumentHook::observeAssistRead);
        // #endregion
    }

    /** Подключает проверку к текущему частичному обходу редактора, если такой проход выполняется. */
    public static org.eclipse.emf.common.util.TreeIterator<EObject> validationContents(Module module)
    {
        var contents = module.eAllContents();
        var methods = IncrementalEditorValidation.methods(module);
        var scoped = methods == null ? contents : new IncrementalEditorValidation.ScopedContents(contents, methods);
        return BackgroundJobsStatusLineHook.trackValidationContents(module, scoped);
    }

    static boolean isPartialEditorValidation(Module module)
    {
        return IncrementalEditorValidation.methods(module) != null;
    }

    static boolean isEditorModuleCheck(XtextResource resource)
    {
        var scope = IncrementalEditorValidation.CHECK_SCOPE.get();
        var session = scope == null ? null : scope.get();
        return session != null && session.resource() == resource && session.parse() == resource.getParseResult()
            && IncrementalEditorValidation.activeSession(resource) == session;
    }

    static void deferEditorValidationForStructureModels(XtextResource resource)
    {
        var session = IncrementalEditorValidation.activeSession(resource);
        if (session != null && isEditorModuleCheck(resource))
            session.waitingForStructureModels().set(true);
    }

    static boolean hasUnvalidatedEditorEdit(Resource resource)
    {
        if (!(resource instanceof BslResource bsl))
            return false;
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(bsl.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return false;
        synchronized (state)
        {
            return state.edits > 0;
        }
    }

    static void rememberEditedDocumentation(Resource resource, String method)
    {
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state != null && method != null)
            synchronized (state)
            {
                state.rememberEditedDocumentation(method);
            }
    }

    /** Снимок только для проверки редактора. Источники хранятся до выгрузки модели. */
    static Map<URI, Set<String>> editedDocumentationSources(XtextResource consumer)
    {
        if (!isEditorModuleCheck(consumer))
            return Map.of();
        Map<URI, Set<String>> sources = new LinkedHashMap<>();
        var local = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(consumer.eAdapters(),
            IncrementalEditorValidation.State.class);
        collectEditedDocumentation(sources, consumer.getURI(), local);
        for (var document : BslQueryResultTypes.openDocuments())
        {
            URI uri = document.getResourceURI();
            if (uri != null && !uri.equals(consumer.getURI()))
                collectEditedDocumentation(sources, uri, IncrementalEditorValidation.documentState(document));
        }
        return sources;
    }

    private static void collectEditedDocumentation(Map<URI, Set<String>> sources, URI uri,
        IncrementalEditorValidation.State state)
    {
        if (state == null)
            return;
        Set<String> edited = state.editedDocumentationSources;
        if (!edited.isEmpty())
            sources.computeIfAbsent(uri, ignored -> new LinkedHashSet<>()).addAll(edited);
    }

    static void includeRecomputedMethodsInValidation(Resource resource, List<Method> methods)
    {
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return;
        synchronized (state)
        {
            int previous = state.affectedNames.size();
            if (state.edits > 0)
                for (Method method : methods)
                    if (method.eResource() == resource)
                        state.affectedNames.add(IncrementalEditorValidation.methodKey(method));
            Global.tempLog("bsl-validation-method-scope", "recomputed module=" + resource.getURI()
                + " edits=" + state.edits + " methods=" + methods.size()
                + " added=" + (state.affectedNames.size() - previous));
        }
    }

    static Set<Method> documentationTypeDependents(BslResource resource, Method changed)
    {
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return Set.of();
        IncrementalEditorValidation.DocumentationCalls documentation;
        synchronized (state)
        {
            if (!state.documentationMethods.contains(IncrementalEditorValidation.methodKey(changed)))
                return Set.of();
            documentation = state.documentationCalls;
        }
        Set<Method> dependents = documentation.relatedMethods(changed, BslUtil.getDependMethodsTree(changed), false);
        dependents.remove(changed);
        dependents.removeIf(method -> method.eResource() != resource || method.eIsProxy());
        Global.tempLog("bsl-documentation-type-dependents", "module=" + resource.getURI()
            + " changed=" + changed.getName() + " methods=" + dependents.stream().map(Method::getName).toList());
        return dependents;
    }

    static void prepareTypeRefreshValidation(IDocument document, Set<URI> consumers)
    {
        var state = IncrementalEditorValidation.documentState(document);
        if (state == null || consumers.isEmpty())
            return;
        synchronized (state)
        {
            long revision = ++state.typeRefreshRevision;
            for (URI consumer : consumers)
                state.pendingTypeRefresh.put(consumer, revision);
        }
    }

    static boolean structureCopyTimingEnabled()
    {
        return StructureCopyComparison.DIRECTORY != null;
    }

    static MarkerSeverity editorProblemSeverity(IDocument document)
    {
        var state = IncrementalEditorValidation.documentState(document);
        var validated = state == null ? null : state.tabProblems;
        return validated != null && document instanceof IDocumentExtension4 stamped
            && validated.stamp() == stamped.getModificationStamp() ? validated.severity() : null;
    }

    static void recordStructureCopyTiming(Module module, String phases)
    {
        if (StructureCopyComparison.DIRECTORY != null)
            StructureCopyComparison.recordTiming(IncrementalEditorValidation.validationSession(module), phases);
    }

    /** Замер обычного открытия и сравнение опубликованных замечаний с сохранённым эталоном. */
    private static final class StructureCopyComparison
    {
        private static final String TOPIC = "bsl-structure-copy-comparison";
        private static final java.nio.file.Path DIRECTORY = comparisonDirectory();
        private static volatile boolean captured = DIRECTORY != null && Files.isRegularFile(DIRECTORY.resolve("optimized.tsv"));
        private static java.lang.ref.WeakReference<IncrementalEditorValidation.Session> timingSession;
        private static String timing;

        private static java.nio.file.Path comparisonDirectory()
        {
            java.nio.file.Path parent = Global.tempLogParent();
            java.nio.file.Path directory = parent == null ? null : parent.resolve("structure-copy-ab").resolve("clean");
            return directory != null && Files.isRegularFile(directory.resolve("enabled")) ? directory : null;
        }

        private static boolean opening(IncrementalEditorValidation.Session session)
        {
            return session != null && session.opening() && session.resource().getURI() != null
                && URI.decode(session.resource().getURI().toString())
                    .equals("platform:/resource/БСП_3/src/CommonModules/УправлениеДоступомСлужебный/Module.bsl");
        }

        private static synchronized void recordTiming(IncrementalEditorValidation.Session session, String phases)
        {
            if (!captured && opening(session))
            {
                timingSession = new java.lang.ref.WeakReference<>(session);
                timing = phases;
            }
        }

        private static synchronized void capture(IncrementalEditorValidation.Session session, IDocument document,
            long openingStamp, List<Issue> issues)
        {
            if (DIRECTORY == null || captured || !opening(session))
                return;
            URI module = session.resource().getURI();
            String run = "module=" + module;
            java.nio.file.Path output = DIRECTORY.resolve("optimized.tsv");
            if (Files.exists(output))
                return;
            if (timingSession == null || timingSession.get() != session)
            {
                Global.tempLog(TOPIC, run + " status=noOpeningTiming");
                return;
            }
            if (!(document instanceof IDocumentExtension4 stamped))
            {
                Global.tempLog(TOPIC, run + " status=noDocumentStamp");
                return;
            }
            try
            {
                long stamp = stamped.getModificationStamp();
                if (stamp != openingStamp)
                {
                    Global.tempLog(TOPIC, run + " status=documentChanged");
                    return;
                }
                String header = module + "\t" + sourceDigest(document);
                if (stamp != stamped.getModificationStamp())
                {
                    Global.tempLog(TOPIC, run + " status=documentChangedDuringCapture");
                    return;
                }
                List<String> snapshot = new ArrayList<>(issues.size() + 1);
                for (Issue issue : issues)
                    snapshot.add(issueRow(issue));
                snapshot.sort(String::compareTo);
                snapshot.add(0, header);
                saveSnapshot(DIRECTORY.resolve("timing.log"), List.of(timing));
                saveSnapshot(output, snapshot);
                captured = true;
                timingSession = null;
                timing = null;
                Global.tempLog(TOPIC, run + " issues=" + issues.size() + " saved=true");
                java.nio.file.Path baseline = DIRECTORY.getParent().resolve("baseline.tsv");
                if (Files.isRegularFile(baseline))
                    compare(run, Files.readAllLines(baseline, StandardCharsets.UTF_8), snapshot);
                else
                    Global.tempLog(TOPIC, run + " status=noBaselineIssues");
            }
            catch (IOException | NoSuchAlgorithmException | BadLocationException failure)
            {
                Global.tempLogException(TOPIC, run, failure);
            }
        }

        private static void compare(String run, List<String> before, List<String> after)
        {
            if (before.isEmpty() || !after.get(0).equals(before.get(0)))
            {
                Global.tempLog(TOPIC, run + " status=sourceMismatch");
                return;
            }
            int added = 0;
            int removed = 0;
            if (!before.equals(after))
            {
                Map<String, Integer> differences = new java.util.TreeMap<>();
                for (String row : before.subList(1, before.size()))
                    differences.merge(row, -1, Integer::sum);
                for (String row : after.subList(1, after.size()))
                    differences.merge(row, 1, Integer::sum);
                for (var entry : differences.entrySet())
                {
                    int count = entry.getValue();
                    if (count > 0) added += count;
                    if (count < 0) removed -= count;
                    if (count != 0)
                        Global.tempLog(TOPIC, run + " difference=" + count + "\t" + entry.getKey());
                }
            }
            Global.tempLog(TOPIC, run + " sameSource=true before=" + (before.size() - 1)
                + " after=" + (after.size() - 1) + " added=" + added + " removed=" + removed);
        }

        private static void saveSnapshot(java.nio.file.Path output, List<String> snapshot) throws IOException
        {
            java.nio.file.Path pending = output.resolveSibling(output.getFileName() + ".tmp");
            Files.write(pending, snapshot, StandardCharsets.UTF_8);
            Files.move(pending, output, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        private static String sourceDigest(IDocument document) throws NoSuchAlgorithmException, BadLocationException
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            int length = document.getLength();
            for (int offset = 0; offset < length; offset += 4096)
                digest.update(document.get(offset, Math.min(4096, length - offset)).getBytes(StandardCharsets.UTF_16BE));
            return java.util.HexFormat.of().formatHex(digest.digest());
        }

        private static String issueRow(Issue issue)
        {
            return String.join("\t", cell(issue.getCode()), cell(issue.getOffset()), cell(issue.getLength()),
                cell(issue.getSeverity()), cell(issue.getUriToProblem()), cell(issue.getMessage()));
        }

        private static String cell(Object value)
        {
            return value == null ? "\\0" : value.toString().replace("\\", "\\\\").replace("\t", "\\t")
                .replace("\r", "\\r").replace("\n", "\\n");
        }
    }

    /** Подключает проверку к текущему частичному обходу на уровне методов. */
    public static java.util.List<Method> validationMethods(Module module)
    {
        var methods = IncrementalEditorValidation.methods(module);
        return methods == null ? module.allMethods()
            : module.allMethods().stream().filter(methods::contains).toList();
    }

    /** Согласованный с ранним вплетением режим проверки только незаписанной модели редактора. */
    private static final class IncrementalEditorValidation
    {
        private static final String PREFIX = "tormozit.editorValidation.";
        private static final String SESSION = PREFIX + "session";
        private static final String JOB = "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocumentProvider$BslValidationJob";
        private static final java.util.Map<IDocument, java.lang.ref.WeakReference<State>> DOCUMENT_STATES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, Long> OPENING_DOCUMENT_STAMPS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final ThreadLocal<java.lang.ref.WeakReference<Session>> CHECK_SCOPE = new ThreadLocal<>();

        private static void attachValidation(Object source, Object candidate)
        {
            if (source instanceof IXtextDocument document && source instanceof IDocumentExtension4 stamped
                && candidate instanceof Job job)
            {
                OPENING_DOCUMENT_STAMPS.put(document, stamped.getModificationStamp());
                URI module = document.getResourceURI();
                BackgroundJobsStatusLineHook.logEditorValidation(job, "attached", "module=" + module);
                job.addJobChangeListener(new JobChangeAdapter()
                {
                    @Override public void scheduled(IJobChangeEvent event)
                    {
                        BackgroundJobsStatusLineHook.logEditorValidation(event.getJob(), "scheduled",
                            "module=" + module + " delayMs=" + event.getDelay());
                    }

                    @Override public void running(IJobChangeEvent event)
                    {
                        BackgroundJobsStatusLineHook.logEditorValidation(event.getJob(), "running", "module=" + module);
                    }

                    @Override public void done(IJobChangeEvent event)
                    {
                        BackgroundJobsStatusLineHook.logEditorValidation(event.getJob(), "done", "module=" + module
                            + " result=" + event.getResult());
                    }
                });
                BslQueryResultTypes.registerEditorTypeResource(document);
                if (Integer.valueOf(5).equals(System.getProperties().get(PREFIX + "revision"))
                    && !Boolean.FALSE.equals(System.getProperties().get(PREFIX + "patch." + JOB + "$1")))
                    BslQueryResultTypes.registerOpeningQueryRefresh(document);
                SavedEditorProblems.schedule(document, stamped, job);
            }
        }

        /** Показывает сохранённые проблемы проекта до первой публикации живой проверки редактора. */
        private static final class SavedEditorProblems extends JobChangeAdapter
        {
            private final IXtextDocument document;
            private final IDocumentExtension4 stamped;
            private final IAnnotationModelExtension model;
            private final AnnotationIssueProcessor processor;
            private final URI module;
            private final Display display;
            private final long stamp;
            private final AtomicBoolean validated = new AtomicBoolean();
            private Annotation[] shown = {};

            private record SavedProblem(Severity severity, String code, String message, URI problemUri,
                boolean syntaxError, Integer offset, Integer length, Integer line) {}

            private SavedEditorProblems(IXtextDocument document, IDocumentExtension4 stamped,
                IAnnotationModelExtension model, AnnotationIssueProcessor processor, URI module, Display display)
            {
                this.document = document;
                this.stamped = stamped;
                this.model = model;
                this.processor = processor;
                this.module = module;
                this.display = display;
                stamp = stamped.getModificationStamp();
            }

            static void schedule(IXtextDocument document, IDocumentExtension4 stamped, Job validationJob)
            {
                URI module = document.getResourceURI();
                Display display = PlatformUI.isWorkbenchRunning() ? PlatformUI.getWorkbench().getDisplay() : null;
                Object annotationModel = Global.getField(validationJob, "annotationModel"); //$NON-NLS-1$
                Object issueProcessor = Global.getField(validationJob, "validationIssueProcessor"); //$NON-NLS-1$
                if (module == null || !module.isPlatformResource() || display == null || display.isDisposed()
                    || !(annotationModel instanceof IAnnotationModelExtension model)
                    || !(issueProcessor instanceof AnnotationIssueProcessor processor))
                return;
                var preview = new SavedEditorProblems(document, stamped, model, processor, module, display);
                validationJob.addJobChangeListener(preview);
                Job read = Job.createSystem("Комфорт: сохранённые проблемы модуля", preview::read); //$NON-NLS-1$
                read.setPriority(Job.SHORT);
                read.schedule();
            }

            private void read(IProgressMonitor monitor)
            {
                var markerManager = Global.getOsgiService(IMarkerManagerV2.class);
                IFile file = ForeignModuleModel.fileOf(module);
                if (markerManager == null || file == null)
                return;
                var project = file.getProject();
                Set<Object> paths = new LinkedHashSet<>();
                paths.add(file.getFullPath().toString());
                paths.add(module.toPlatformString(false));
                paths.add(module.toPlatformString(true));
                paths.add(module.toString());
                var bySource = MarkerFilter.createProjectFilter(project);
                paths.forEach(path -> bySource.addValue(MarkerIndex.SOURCE_OBJECT_ID, path));
                List<SavedProblem> problems = new ArrayList<>();
                try
                {
                    var reader = markerManager.createReader(project);
                    try (var markers = reader.markers(MarkerFilter.createObjectFilter(project, paths)))
                    {
                        collect(markers.iterator(), problems, Set.of(), monitor);
                    }
                    try (var markers = reader.markers(bySource))
                    {
                        collect(markers.iterator(), problems, paths, monitor);
                    }
                    // У языкового маркера объектом может быть URI отдельного элемента с фрагментом.
                    // Если индекс по файлу промахнулся, отбираем по URI из самих маркеров хранилища.
                    if (problems.isEmpty() && !monitor.isCanceled() && !validated.get())
                    {
                        try (var markers = reader.markers(MarkerFilter.createProjectFilter(project)))
                        {
                            collect(markers.iterator(), problems, Set.of(), monitor);
                        }
                    }
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    return;
                }
                if (!monitor.isCanceled() && !validated.get() && !problems.isEmpty() && !display.isDisposed())
                {
                    var additions = createAnnotations(problems, monitor);
                    if (!display.isDisposed() && !monitor.isCanceled())
                        display.asyncExec(() -> show(additions));
                }
            }

            private void collect(java.util.Iterator<Marker> markers, List<SavedProblem> problems,
                Set<Object> alreadyScannedObjectIds, IProgressMonitor monitor)
            {
                while (!monitor.isCanceled() && !validated.get() && markers.hasNext())
                {
                    Marker marker = markers.next();
                    if (!ProblemIndicatorSupport.inModule(marker, module))
                        continue;
                    // Пересечение индексов не должно добавлять запись дважды. Совпадающие
                    // сообщения из одного индекса остаются отдельными записями хранилища EDT.
                    Object objectId = MarkerIndex.OBJECT_ID.getValue(marker);
                    if (objectId != null && alreadyScannedObjectIds.contains(objectId))
                    continue;
                    Integer offset = StandardExtraInfo.TEXT_OFFSET.get(marker);
                    Integer length = StandardExtraInfo.TEXT_LENGTH.get(marker);
                    Integer line = StandardExtraInfo.TEXT_LINE.get(marker);
                    String message = marker.getMessage();
                    MarkerSeverity severity = marker.getSeverity();
                    if ((offset == null || offset < 0) && (line == null || line <= 0)
                        || message == null || message.isBlank() || severity == null || severity == MarkerSeverity.NONE)
                        continue;
                    Severity diagnostic = switch (severity)
                    {
                        case ERRORS, BLOCKER, CRITICAL, MAJOR -> Severity.ERROR;
                        case MINOR -> Severity.WARNING;
                        case TRIVIAL, NONE -> Severity.INFO;
                    };
                    problems.add(new SavedProblem(diagnostic, marker.getCheckId(), message,
                        ProblemIndicatorSupport.markerUri(marker),
                        Boolean.TRUE.equals(StandardExtraInfo.TEXT_SYNTAX_ERROR.get(marker)), offset, length, line));
                }
            }

            private Map<Annotation, Position> createAnnotations(List<SavedProblem> problems, IProgressMonitor monitor)
            {
                List<Issue> issues = new ArrayList<>();
                for (SavedProblem problem : problems)
                {
                    Position position = position(problem);
                    if (position == null)
                        continue;
                    var issue = new Issue.IssueImpl();
                    issue.setOffset(position.getOffset());
                    issue.setLength(position.getLength());
                    issue.setCode(problem.code());
                    issue.setMessage(problem.message());
                    issue.setSeverity(problem.severity());
                    issue.setType(org.eclipse.xtext.validation.CheckType.NORMAL);
                    issue.setUriToProblem(problem.problemUri());
                    issue.setSyntaxError(problem.syntaxError());
                    issue.setData(new String[0]);
                    issues.add(issue);
                }
                try
                {
                    // Этот же метод Xtext создаёт живые аннотации редактора. processIssues здесь
                    // заменил бы весь набор диагностик и вызвал бы потребителей новой проверки.
                    Class<?> multimap = AnnotationIssueProcessor.class.getClassLoader()
                        .loadClass("com.google.common.collect.ArrayListMultimap"); //$NON-NLS-1$
                    Object positions = Global.invoke(multimap, "create"); //$NON-NLS-1$
                    Object result = positions == null ? null
                        : Global.invoke(processor, "getAnnotationsToAdd", positions, issues, monitor); //$NON-NLS-1$
                    var annotations = new LinkedHashMap<Annotation, Position>();
                    if (result instanceof Map<?, ?> generated)
                        generated.forEach((key, value) ->
                        {
                            if (key instanceof XtextAnnotation annotation && value instanceof Position position)
                                annotations.put(annotation, position);
                        });
                    return annotations;
                }
                catch (ClassNotFoundException | RuntimeException | LinkageError ignored)
                {
                    return Map.of();
                }
            }

            private void show(Map<Annotation, Position> additions)
            {
                boolean current = module.equals(document.getResourceURI()) && stamp == stamped.getModificationStamp();
                if (current && !validated.get() && !additions.isEmpty())
                {
                    shown = additions.keySet().toArray(Annotation[]::new);
                    model.replaceAnnotations(new Annotation[0], additions);
                    Global.tempLog(FullModuleMarkers.LOG, "preview shown module=" + module + " issues=" + shown.length);
                }
            }

            private Position position(SavedProblem problem)
            {
                Integer offset = problem.offset();
                Integer length = problem.length();
                int documentLength = document.getLength();
                if (offset != null && offset >= 0 && offset <= documentLength
                    && length != null && length >= 0 && length <= documentLength - offset)
                    return new Position(offset, length);
                if (problem.line() != null && problem.line() > 0)
                {
                    try
                    {
                        var line = document.getLineInformation(problem.line() - 1);
                        return new Position(line.getOffset(), 0);
                    }
                    catch (BadLocationException ignored)
                    {
                        // Сохранённая строка вышла за пределы текущего документа.
                    }
                }
                return offset != null && offset >= 0 && offset <= documentLength ? new Position(offset, 0) : null;
            }

            @Override
            public void done(IJobChangeEvent event)
            {
                if (!event.getResult().isOK())
                    return;
                validated.set(true);
                event.getJob().removeJobChangeListener(this);
                if (!display.isDisposed())
                    display.asyncExec(() ->
                    {
                        if (shown.length != 0)
                        {
                            Global.tempLog(FullModuleMarkers.LOG, "preview removed module=" + module + " issues=" + shown.length);
                            model.replaceAnnotations(shown, Map.of());
                            shown = new Annotation[0];
                        }
                    });
            }
        }

        /** На ресурсе, а не в глобальном кэше: старые AST и закрытые редакторы не удерживаются. */
        private static final class State extends AdapterImpl
        {
            int edits;
            boolean baseline;
            final AtomicBoolean openingValidationRetried = new AtomicBoolean();
            final Set<String> documentationMethods = new LinkedHashSet<>();
            volatile Set<String> editedDocumentationSources = Set.of();
            DocumentationCalls documentationCalls = DocumentationCalls.EMPTY;
            String header;
            String commentMethod;
            String declarationMethod;
            int commentSlash = -1;
            int originalMethodCount = -1;
            Session active;
            Session prepared;
            List<Issue> validatedIssues = List.of();
            volatile TabProblems tabProblems;
            java.lang.ref.WeakReference<IParseResult> validatedParse;
            String validatedHeader;
            String validatedScopeMethod;
            boolean validatedFormMemberCheckSuppressed;
            BodyRange range;
            final Map<String, String> editedMethods = new LinkedHashMap<>();
            final List<BodyEdit> bodyEdits = new ArrayList<>();
            final java.util.Set<String> affectedNames = new java.util.HashSet<>();
            final java.util.Set<String> validatedNames = new java.util.HashSet<>();
            final Map<URI, Long> pendingTypeRefresh = new LinkedHashMap<>();
            long typeRefreshRevision;

            void rememberEditedDocumentation(String method)
            {
                if (method == null)
                    return;
                String name = method.toLowerCase(java.util.Locale.ROOT);
                if (editedDocumentationSources.contains(name))
                    return;
                Set<String> updated = new LinkedHashSet<>(editedDocumentationSources);
                updated.add(name);
                editedDocumentationSources = Set.copyOf(updated);
            }

            @Override public boolean isAdapterForType(Object type) { return type == State.class; }
        }

        private record TabProblems(long stamp, MarkerSeverity severity) {}

        private record Session(BslResource resource, IParseResult parse, long documentStamp, int edits, boolean partial, boolean opening,
            Method primary, boolean scopeOverride, Set<Method> methods, boolean multipleMethods,
            boolean typeRefreshScope, Map<URI, Long> typeRefresh,
            List<BodyEdit> issueEdits, List<CheckedRange> checkedRanges,
            boolean formMemberCheckSuppressed, FullModuleMarkers markers, AtomicBoolean waitingForStructureModels) { }

        private record CheckedRange(int start, int end)
        {
            boolean contains(int offset)
            {
                return start <= offset && offset < end;
            }
        }

        /** Координаты каждой правки относятся к тексту непосредственно перед ней. */
        private record BodyEdit(int offset, int removed, int inserted)
        {
            int translate(int position, boolean rangeEnd)
            {
                if (position < offset || rangeEnd && position == offset)
                    return position;
                if (position >= offset + removed)
                    return position + inserted - removed;
                return rangeEnd ? offset + inserted : offset;
            }
        }

        private record BodyRange(int methodStart, int openingEnd, int end, String header, String closing)
        {
            boolean matches(ICompositeNode node, INode opening, String currentHeader, String source)
            {
                return node != null && opening != null && methodStart == node.getOffset()
                    && openingEnd == opening.getEndOffset() && header != null && header.equals(currentHeader)
                    && closing != null && !closing.isEmpty() && source.regionMatches(end, closing, 0, closing.length());
            }

            BodyRange shifted(int delta, boolean beforeSignature)
            {
                int startShift = beforeSignature ? delta : 0;
                return new BodyRange(methodStart + startShift, openingEnd + startShift, end + delta, header, closing);
            }
        }

        static void install()
        {
            var properties = System.getProperties();
            properties.put(PREFIX + "automaticJob", (BiConsumer<Object, Object>) IncrementalEditorValidation::attachValidation);
            properties.put(PREFIX + "before", (java.util.function.Consumer<Object[]>) IncrementalEditorValidation::beforeUpdate);
            properties.put(PREFIX + "diagnosticPhase", (BiConsumer<Object, Object>) (target, phase) ->
            {
                if (target instanceof Module module && module.eResource() != null)
                {
                    String name = String.valueOf(phase);
                    Job job = Job.getJobManager().currentJob();
                    if (job != null && JOB.equals(job.getClass().getName()))
                        BackgroundJobsStatusLineHook.logEditorValidation(job, name, "module=" + module.eResource().getURI());
                    if ("moduleChecks.begin".equals(name))
                        BackgroundJobsStatusLineHook.validationModuleChecksStarted(job, module);
                    BslStructureInsertCommentTypes.validationTypeRepeatsPhase(module, name);
                }
            });
            properties.put(PREFIX + "progressPlan", (java.util.function.Consumer<Object[]>) plan ->
            {
                if (plan[0] instanceof Module module && plan[1] instanceof Map<?, ?> validationContext
                    && plan[2] instanceof List<?> blocks)
                {
                    BackgroundJobsStatusLineHook.validationPlan(module, validationContext, blocks);
                    Session session = activeSession(module.eResource());
                    if (session != null && session.markers() != null)
                        session.markers().plan(module, validationContext.get("check.mode"), blocks);
                }
            });
            properties.put(PREFIX + "progressMethodDone", (BiConsumer<Object, Object>) (context, block) ->
            {
                if (context instanceof Map<?, ?> validationContext && block instanceof Method method)
                    BackgroundJobsStatusLineHook.validationMethodDone(validationContext, method);
            });
            properties.put(PREFIX + "progressChecks", (BiConsumer<Object, Object>) (target, checks) ->
            {
                if (target instanceof Module module && checks instanceof Collection<?> planned)
                    BackgroundJobsStatusLineHook.validationChecksPlanned(module, planned.size());
            });
            properties.put(PREFIX + "progressNextCheck", (java.util.function.Consumer<Object>) target ->
            {
                if (target instanceof Module module)
                    BackgroundJobsStatusLineHook.validationNextCheck(module);
            });
            properties.put(PREFIX + "mark", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::mark);
            properties.put(PREFIX + "filter", (java.util.function.BiFunction<Object, Object, Object>) IncrementalEditorValidation::filter);
            properties.put(PREFIX + "finish", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::finish);
            properties.put(PREFIX + "workFailure", (BiConsumer<Object, Object>) (failure, target) ->
            {
                if (failure instanceof Throwable exception && target instanceof Resource resource)
                    Global.tempLogException("bsl-editor-validation-failure", "module=" + resource.getURI(), exception);
            });
            properties.put(PREFIX + "issuesBegin", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::issuesBegin);
            properties.put(PREFIX + "issuesEnd", (BiFunction<Object, Object, Object>) IncrementalEditorValidation::issuesEnd);
            properties.put(PREFIX + "graph", (java.util.function.BiFunction<Object, Object, Object>) IncrementalEditorValidation::graph);
            properties.put(PREFIX + "singleThreadValidation",
                (BiFunction<Object, Object, Object>) IncrementalEditorValidation::singleThreadValidation);
            properties.put(PREFIX + "commentScope", (java.util.function.BiFunction<Object, Object, Object>) (original, target) ->
            {
                Session session = session(target);
                if (session == null || !session.scopeOverride())
                    return original;
                return original instanceof Boolean ? Boolean.TRUE : session.primary();
            });
            properties.put(PREFIX + "module", (java.util.function.Consumer<Object[]>) event ->
            {
                boolean entering = Boolean.TRUE.equals(event[2]);
                if (event[0] instanceof Module module)
                {
                    if (event[1] instanceof com.e1c.g5.v8.dt.check.ICheck<?> check)
                    {
                        var settings = event.length > 3 && event[3] instanceof com.e1c.g5.v8.dt.check.settings.ICheckSettings value
                            ? value : null;
                        BackgroundJobsStatusLineHook.validationCheckChanged(module, check, settings, entering);
                    }
                    BslStructureInsertCommentTypes.validationTypeRepeatsCheck(module, event[1], entering);
                }
                Session scope = entering && event[0] instanceof Module ? validationSession(event[0]) : null;
                if (scope == null)
                    CHECK_SCOPE.remove();
                else
                    CHECK_SCOPE.set(new java.lang.ref.WeakReference<>(scope));
                if (event[1] instanceof com.e1c.g5.v8.dt.check.ICheck<?> check
                    && ComfortCheckIds.BSL_VALUE_TYPE.equals(check.getCheckId()))
                {
                    if (scope != null && event[0] instanceof Module module)
                        SavedBslInputChecks.begin(scope.resource(), isPartialEditorValidation(module));
                    else
                        SavedBslInputChecks.end();
                }
            });
            properties.put(PREFIX + "skipNativeMerge", (BiFunction<Object, Object, Object>) (original, document) ->
            {
                State state = documentState(document);
                if (state == null)
                    return original;
                synchronized (state)
                {
                    return state.prepared != null && state.prepared.partial() ? Boolean.TRUE : original;
                }
            });
            // При записи во время проверки частичный результат также не публикуется в «Проблемы».
            properties.put(PREFIX + "stamp", (java.util.function.BiFunction<Object, Object, Object>) (original, target) ->
            {
                if (target instanceof BslResource resource)
                {
                    State state = (State)EcoreUtil.getAdapter(resource.eAdapters(), State.class);
                    if (state != null)
                        synchronized (state)
                        {
                            if (state.active != null && state.active.partial() && resource.getContextHolder() != null
                                && resource.getContextHolder().getContext().get(SESSION) == state.active)
                                return -1L;
                        }
                }
                return original;
            });
        }

        private static State state(BslResource resource)
        {
            State state = (State)EcoreUtil.getAdapter(resource.eAdapters(), State.class);
            if (state == null)
            {
                state = new State();
                resource.eAdapters().add(state);
            }
            return state;
        }

        private static java.util.Set<Method> methods(Module module)
        {
            if (!(module.eResource() instanceof BslResource resource))
                return null;
            State state = (State)EcoreUtil.getAdapter(resource.eAdapters(), State.class);
            var current = CHECK_SCOPE.get();
            if (state == null || current == null)
                return null;
            synchronized (state)
            {
                Session session = state.active;
                return session != null && current.get() == session && session.partial() && session.parse() == resource.getParseResult()
                    && state.edits == session.edits() && resource.getContextHolder() != null
                    && resource.getContextHolder().getContext().get(SESSION) == session ? session.methods() : null;
            }
        }

        private static Session session(Object target)
        {
            BslResource resource = target instanceof BslResource value ? value
                : target instanceof EObject object && object.eResource() instanceof BslResource value ? value : null;
            if (resource == null || resource.getContextHolder() == null)
                return null;
            Object candidate = resource.getContextHolder().getContext().get(SESSION);
            if (!(candidate instanceof Session session) || !session.partial() || session.parse() != resource.getParseResult())
                return null;
            State state = state(resource);
            synchronized (state)
            {
                return state.active == session && state.edits == session.edits() ? session : null;
            }
        }

        private static Session validationSession(Object object)
        {
            if (!(object instanceof EObject target) || !(target.eResource() instanceof BslResource resource))
                return null;
            ContextHolderAdapter holder = resource.getContextHolder();
            if (holder == null)
                return null;
            Object value = holder.getContext().get(SESSION);
            return value instanceof Session session && session.resource() == resource ? session : null;
        }

        /** И старые вызываемые методы нужны после удаления вызова в одной из накопленных правок. */
        private static Object graph(Object original, Object target)
        {
            Session session = session(target);
            if (session == null || !(original instanceof java.util.Collection<?> collection))
                return original;
            Set<Object> result = new LinkedHashSet<>();
            if (!session.multipleMethods())
                result.addAll(collection);
            Method current = session.primary();
            for (Method method : session.methods())
                if (method != current && !current.getCallees().contains(method))
                    result.add(method);
            result.addAll(collection);
            return result;
        }

        private static String methodKey(Method method)
        {
            return method.getUniqueName() == null ? method.getName() : method.getUniqueName();
        }

        private static final class ScopedContents implements org.eclipse.emf.common.util.TreeIterator<EObject>
        {
            private final org.eclipse.emf.common.util.TreeIterator<EObject> source;
            private final java.util.Set<Method> methods;
            private EObject next;

            ScopedContents(org.eclipse.emf.common.util.TreeIterator<EObject> source, java.util.Set<Method> methods)
            {
                this.source = source;
                this.methods = methods;
            }

            @Override public boolean hasNext()
            {
                while (next == null && source.hasNext())
                {
                    EObject candidate = source.next();
                    if (candidate instanceof Method method && !methods.contains(method))
                        source.prune();
                    else
                        next = candidate;
                }
                return next != null;
            }

            @Override public EObject next()
            {
                if (!hasNext()) throw new java.util.NoSuchElementException();
                EObject result = next;
                next = null;
                return result;
            }

            @Override public void prune()
            {
                if (next != null) throw new IllegalStateException("prune after hasNext");
                source.prune();
            }
        }

        private static boolean patchesReady()
        {
            Object revision = System.getProperties().get(PREFIX + "revision");
            if (!Integer.valueOf(4).equals(revision) && !Integer.valueOf(5).equals(revision))
                return false;
            for (String target : java.util.List.of("com._1c.g5.v8.dt.bsl.resource.BslResource", JOB, JOB + "$1",
                "com._1c.g5.v8.dt.bsl.validation.BslCancelableDiagnostician",
                "com._1c.g5.v8.dt.bsl.validation.BslNotifyingResourceValidator",
                "com.e1c.g5.v8.dt.internal.check.CheckExecutor"))
                if (!Boolean.TRUE.equals(System.getProperties().get(PREFIX + "patch." + target)))
                    return false;
            return true;
        }

        private static String header(Method method)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
            INode opening = openingParenthesis(method, node);
            return opening == null ? null : node.getRootNode().getText().substring(node.getOffset(), opening.getEndOffset());
        }

        /** Скобка объявления метода, а не скобка прагмы, параметра или выражения. */
        private static INode openingParenthesis(Method method, ICompositeNode node)
        {
            if (node == null)
                return null;
            var names = NodeModelUtils.findNodesForFeature(method, McorePackage.Literals.NAMED_ELEMENT__NAME);
            if (names.isEmpty())
                return null;
            int nameEnd = names.get(0).getEndOffset();
            for (var leaf : node.getLeafNodes())
                if (!leaf.isHidden() && leaf.getLength() != 0 && leaf.getOffset() >= nameEnd)
                    return "(".equals(leaf.getText()) ? leaf : null; //$NON-NLS-1$
            return null;
        }

        /** Keyword конца метода; для горячего разбора согласовано исключение ExtName после точки с новой строки. */
        private static int bodyEnd(Method method, ICompositeNode node)
        {
            if (node == null) return -1;
            boolean function = method instanceof com._1c.g5.v8.dt.bsl.model.Function;
            String ruleName = function ? "Function" : "Procedure";
            String english = function ? "EndFunction" : "EndProcedure";
            String russian = function ? "КонецФункции" : "КонецПроцедуры";
            int end = -1;
            for (var leaf : node.getLeafNodes())
                if (!leaf.isHidden() && leaf.getGrammarElement() instanceof org.eclipse.xtext.Keyword keyword
                    && (english.equalsIgnoreCase(keyword.getValue()) || russian.equalsIgnoreCase(keyword.getValue())))
                {
                    var rule = EcoreUtil2.getContainerOfType(keyword, org.eclipse.xtext.ParserRule.class);
                    if (rule != null && ruleName.equals(rule.getName()))
                        end = leaf.getOffset();
                    else if (rule != null && "ExtName".equals(rule.getName())
                        && afterDotOnNewLine(node.getRootNode().getText(), leaf.getOffset()))
                    {
                        end = leaf.getOffset();
                    }
                }
            return end;
        }

        private static boolean afterDotOnNewLine(String source, int offset)
        {
            int lineStart = source.lastIndexOf('\n', offset - 1) + 1;
            if (lineStart == 0)
                return false;
            for (int index = lineStart; index < offset; index++)
                if (!Character.isWhitespace(source.charAt(index)))
                    return false;
            int previous = offset - 1;
            while (previous >= 0 && Character.isWhitespace(source.charAt(previous)))
                previous--;
            return previous >= 0 && source.charAt(previous) == '.';
        }

        /** Принимаем только документацию этого метода и только изменения, сохраняющие код после комментария. */
        private static boolean editsDocumentation(BslResource resource, Method method, INode methodNode,
            String source, int offset, int removed, String inserted)
        {
            if (methodNode == null || offset + removed > methodNode.getOffset())
                return false;
            var provider = resource.getResourceServiceProvider().get(BslMultiLineCommentDocumentationProvider.class);
            if (provider == null)
                return false;
            var nodes = provider.getDocumentationNodes(method);
            if (!nodes.isEmpty())
            {
                int first = nodes.get(0).getOffset();
                int start = lineStart(source, first);
                int last = nodes.get(nodes.size() - 1).getEndOffset();
                if (offset >= start && offset <= last && source.substring(start, first).isBlank())
                {
                    String updated = source.substring(start, offset) + inserted
                        + source.substring(offset + removed, methodNode.getOffset());
                    return isCommentPrefix(updated);
                }
            }
            int start = lineStart(source, methodNode.getOffset());
            return removed == 0 && offset >= start && source.substring(start, methodNode.getOffset()).isBlank()
                && inserted.contains("//") && isCommentPrefix(inserted); //$NON-NLS-1$
        }

        private static int lineStart(String text, int offset)
        {
            return 1 + Math.max(text.lastIndexOf('\n', offset - 1), text.lastIndexOf('\r', offset - 1));
        }

        private static boolean isCommentPrefix(String prefix)
        {
            return prefix.substring(lineStart(prefix, prefix.length())).isBlank()
                && prefix.lines().allMatch(line -> line.isBlank() || line.stripLeading().startsWith("//")); //$NON-NLS-1$
        }

        private static boolean plainCommentLines(String text)
        {
            return text.lines().allMatch(line ->
            {
                String trimmed = line.stripLeading();
                return trimmed.isEmpty() || trimmed.startsWith("//") //$NON-NLS-1$
                    && !trimmed.substring(2).stripLeading().startsWith("@skip-check"); //$NON-NLS-1$
            });
        }

        /** Выбирает метод для проверки, не связывая комментарий с его документацией. */
        private static Method methodAfterComment(IParseResult parse, String source, int offset, int removed, String inserted)
        {
            if (!(parse.getRootASTElement() instanceof Module module))
                return null;
            int start = lineStart(source, offset);
            int end = offset + removed;
            boolean endsAtNextLine = end > start && lineStart(source, end) == end;
            String updatedPrefix = source.substring(start, offset) + inserted;
            // Если правка убрала разделитель, проверяем и строку, которая к нему примкнула.
            if (!endsAtNextLine || !isCommentPrefix(updatedPrefix))
                while (end < source.length() && source.charAt(end) != '\n' && source.charAt(end) != '\r')
                    end++;
            String before = source.substring(start, end);
            String after = updatedPrefix + source.substring(offset + removed, end);
            if (!(before.contains("//") || after.contains("//")) || !plainCommentLines(before) || !plainCommentLines(after)) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            boolean previous = false;
            int nextStart = source.length();
            Method next = null;
            for (Method method : module.allMethods())
            {
                INode node = NodeModelUtils.findActualNodeFor(method);
                if (node == null)
                    continue;
                if (node.getEndOffset() <= start)
                    previous = true;
                else if (node.getOffset() < end)
                    return null;
                else if (node.getOffset() < nextStart)
                {
                    nextStart = node.getOffset();
                    next = method;
                }
            }
            return previous ? next : null;
        }

        private static boolean completesCommentPrefix(String source, int slash, int offset, int removed, String inserted)
        {
            if (slash >= source.length() || source.charAt(slash) != '/')
                return false;
            if (offset == slash && removed == 1)
                return inserted.isEmpty() || inserted.startsWith("//") && plainCommentLines(inserted); //$NON-NLS-1$
            return offset == slash + 1 && removed == 0 && inserted.startsWith("/") //$NON-NLS-1$
                && plainCommentLines("/" + inserted); //$NON-NLS-1$
        }

        /** Вызов внутри updateWriteLock, непосредственно перед штатным обновлением ресурса. */
        private static void beforeUpdate(Object[] event)
        {
            if (!(event[0] instanceof BslResource resource))
                return;
            State state = state(resource);
            synchronized (state)
            {
                try
                {
                    int offset = (Integer)event[1];
                    int removed = (Integer)event[2];
                    String inserted = event[3] instanceof String text ? text : "";
                    IParseResult parse = resource.getParseResult();
                    ICompositeNode root = parse == null ? null : parse.getRootNode();
                    // То же условие isNullEdit, что у штатного BslPartialParsingHelper.
                    // Синхронизация автодополнения вызывает также update(0, 0, "").
                    if (removed == inserted.length() && (removed == 0 || root != null
                        && root.getText().regionMatches(offset, inserted, 0, removed)))
                    {
                        if (offset == 0 && removed == 0 && root != null
                            && StackWalker.getInstance().walk(frames -> frames.anyMatch(frame -> frame.getClassName()
                                .equals("org.eclipse.handly.xtext.ui.editor.HandlyXtextDocument$T2MReconcilingUnitOfWork"))))
                        {
                            // При принудительной синхронизации Handly вызывает update(0, 0, "").
                            // BslPartialParsingHelper оставляет прежний результат, а BslResource с частичным
                            // результатом сохраняет старые ошибки на живых узлах. Передаём тот же AST целиком.
                            boolean partialParse = resource.isOnlyMethodReparse();
                            if (partialParse)
                                resource.setParseResult(BslSyntaxErrors.copyAsFullResult(parse, root));
                            state.baseline = false;
                        }
                        return;
                    }
                    String previousHeader = state.header;
                    String previousCommentMethod = state.commentMethod;
                    int previousSlash = state.commentSlash;
                    BodyRange previousRange = state.range;
                    state.edits++;
                    if (state.edits == 1 && resource.getParseResult() != null
                        && resource.getParseResult().getRootASTElement() instanceof Module module)
                        state.originalMethodCount = module.allMethods().size();
                    state.header = null;
                    state.commentMethod = null;
                    state.declarationMethod = null;
                    state.commentSlash = -1;
                    state.range = null;
                    if (!state.baseline || root == null || state.edits > 1 && previousHeader == null)
                        return;
                    String source = root.getText();
                    if (previousSlash >= 0)
                    {
                        if (completesCommentPrefix(source, previousSlash, offset, removed, inserted))
                        {
                            state.header = previousHeader;
                            state.commentMethod = previousCommentMethod;
                            state.documentationMethods.add(previousCommentMethod);
                            state.editedMethods.put(previousCommentMethod, previousHeader);
                            state.bodyEdits.add(new BodyEdit(offset, removed, inserted.length()));
                            state.range = previousRange == null ? null : previousRange.shifted(inserted.length() - removed, true);
                        }
                        return;
                    }
                    var leaf = BslNodeLookup.leafAt(root, offset);
                    if (leaf == null)
                        return;
                    Method method = EcoreUtil2.getContainerOfType(NodeModelUtils.findActualSemanticObjectFor(leaf), Method.class);
                    // При неполном операторе semantic object может отсутствовать; родительский
                    // узел метода в node model при этом остаётся (в том числе у пустого метода).
                    if (method == null)
                        for (INode owner = leaf.getParent(); owner != null; owner = owner.getParent())
                            if (owner.getSemanticElement() instanceof Method value) { method = value; break; }
                    ICompositeNode methodNode = method == null ? null : NodeModelUtils.findActualNodeFor(method);
                    boolean comment = methodNode != null
                        && editsDocumentation(resource, method, methodNode, source, offset, removed, inserted);
                    boolean commentPrefix = false;
                    if (!comment && (leaf.isHidden() || methodNode != null && offset == methodNode.getOffset()))
                    {
                        Method next = methodAfterComment(parse, source, offset, removed, inserted);
                        if (next == null && removed == 0 && "/".equals(inserted)) //$NON-NLS-1$
                        {
                            next = methodAfterComment(parse, source, offset, 0, "//"); //$NON-NLS-1$
                            commentPrefix = next != null;
                        }
                        if (next != null)
                        {
                            method = next;
                            methodNode = NodeModelUtils.findActualNodeFor(method);
                            comment = true;
                        }
                    }
                    if (method == null)
                        return;
                    INode opening = openingParenthesis(method, methodNode);
                    String currentHeader = opening == null ? null : source.substring(methodNode.getOffset(), opening.getEndOffset());
                    int parsedEnd = bodyEnd(method, methodNode);
                    BodyRange range = previousRange;
                    if (parsedEnd >= 0 && opening != null)
                    {
                        var closing = BslNodeLookup.leafAt(methodNode, parsedEnd);
                        if (closing != null)
                            range = new BodyRange(methodNode.getOffset(), opening.getEndOffset(), parsedEnd, currentHeader, closing.getText());
                    }
                    boolean knownRange = range != null && range.matches(methodNode, opening, currentHeader, source);
                    boolean insideBody = knownRange && offset >= range.openingEnd() && offset + removed <= range.end();
                    INode signatureEnd = insideBody ? BslUtil.getMethodSignatureLastNode(method) : null;
                    boolean declaration = insideBody && (signatureEnd == null || offset <= signatureEnd.getEndOffset());
                    if (currentHeader == null || !insideBody && !comment)
                        return;
                    String key = methodKey(method);
                    String previousMethodHeader = state.editedMethods.get(key);
                    if (previousMethodHeader != null && !previousMethodHeader.equals(currentHeader))
                        return;
                    var callers = BslUtil.getDependMethodsTree(method);
                    Set<Method> affected = new LinkedHashSet<>();
                    addGraph(method, callers, state.documentationCalls, affected, false);
                    for (Method related : affected)
                        state.affectedNames.add(methodKey(related));
                    // При следующей правке того же метода штатные связи могут ещё не восстановиться.
                    // Обновляем и те методы, чьи результаты только что были пересчитаны на этой модели.
                    boolean reusedScope = state.edits == 1 && state.validatedParse != null
                        && state.validatedParse.get() == parse && resource.getReparseMethod() == method
                        && currentHeader.equals(state.validatedHeader);
                    if (reusedScope)
                        state.affectedNames.addAll(state.validatedNames);
                    state.editedMethods.put(key, currentHeader);
                    state.bodyEdits.add(new BodyEdit(offset, removed, inserted.length()));
                    state.header = currentHeader;
                    state.commentMethod = comment ? key : null;
                    if (comment)
                    {
                        state.documentationMethods.add(key);
                        state.rememberEditedDocumentation(method.getName());
                    }
                    state.declarationMethod = declaration ? key : null;
                    state.commentSlash = commentPrefix ? offset : -1;
                    state.range = knownRange ? range.shifted(inserted.length() - removed, comment) : null;
                }
                catch (RuntimeException error)
                {
                    state.baseline = false;
                    state.header = null;
                    state.commentMethod = null;
                    state.declarationMethod = null;
                    state.commentSlash = -1;
                    state.range = null;
                }
            }
        }

        /** Вызывается только для нового адаптера, созданного самой BslValidationJob. */
        private static void mark(Object candidate, Object target)
        {
            if (!(candidate instanceof ContextHolderAdapter holder) || !(target instanceof Object[] values)
                || !(values[0] instanceof BslResource resource) || !(values[1] instanceof IDocument document))
                return;
            boolean fullModuleRequested = values.length > 3 && values[3] == BslCancelableDiagnostician.ALL_FOR_FULL_MODULE;
            State state = state(resource);
            DOCUMENT_STATES.put(document, new java.lang.ref.WeakReference<>(state));
            if (document instanceof IXtextDocument xtext && values.length > 2
                && values[2] instanceof CancelIndicator cancel)
                BslQueryResultTypes.prepareOpeningQueryTypes(xtext, resource, cancel);
            synchronized (state)
            {
                try
                {
                    long stamp = resource.getTimeStamp();
                    Method nativeMethod = resource.getReparseMethod();
                    IParseResult parse = resource.getParseResult();
                    Module parsedModule = parse != null && parse.getRootASTElement() instanceof Module module ? module : null;
                    if (parsedModule != null && (stamp == 0 || stamp == -1) && document instanceof IXtextDocument xtext)
                    {
                        try
                        {
                            BslDocCommentComputedTypes.publishEditorSignatures(xtext, resource, parsedModule);
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            Global.tempLogException("bsl-doc-signature-validation", "publish failed module=" + resource.getURI(), failure);
                        }
                    }
                    boolean sameModel = state.edits == 0 && state.validatedParse != null && state.validatedParse.get() == parse;
                    boolean formMemberCheckSuppressed = sameModel ? state.validatedFormMemberCheckSuppressed
                        : BslFormDynamicNames.isFormMemberCheckSuppressed(parsedModule,
                            parse != null ? parse.getRootNode() : null, () -> false);
                    boolean formSuppressionChanged = formMemberCheckSuppressed != state.validatedFormMemberCheckSuppressed;
                    String scopeKey = sameModel ? state.validatedScopeMethod
                        : state.commentMethod != null ? state.commentMethod : state.declarationMethod;
                    Method method = nativeMethod;
                    if (scopeKey != null && (method == null || !scopeKey.equals(methodKey(method))))
                    {
                        method = null;
                        if (parsedModule != null)
                            for (Method candidateMethod : parsedModule.allMethods())
                                if (scopeKey.equals(methodKey(candidateMethod)))
                                {
                                    method = candidateMethod;
                                    break;
                                }
                    }
                    boolean unchanged = sameModel && state.validatedHeader != null
                        && method != null && state.validatedHeader.equals(header(method));
                    String expectedHeader = unchanged ? state.validatedHeader : state.header;
                    String reason = fullModuleRequested ? "full-command"
                        : !patchesReady() ? "patches" : !state.baseline ? "baseline"
                        : formSuppressionChanged ? "form-suppressions"
                        : expectedHeader == null ? "outside-body"
                        : stamp != 0 && stamp != -1 ? "persisted-resource"
                        : resource.getResourceSet() == null || BslUtil.isBuildOperationResourceSet(resource.getResourceSet()) ? "build"
                        : parse == null || method == null || scopeKey == null && !resource.isOnlyMethodReparse() ? "full-parse"
                        : state.edits > 0 && state.originalMethodCount >= 0
                            && parse.getRootASTElement() instanceof Module module
                            && module.allMethods().size() != state.originalMethodCount ? "method-set"
                        : parse.getRootASTElement() instanceof Module module && !module.getStatements().isEmpty() ? "module-statements"
                        : !expectedHeader.equals(header(method)) ? "signature" : unchanged ? "unchanged-model" : "body";
                    Map<String, Method> edited = new LinkedHashMap<>();
                    if ("body".equals(reason) && state.editedMethods.size() > 1)
                    {
                        if (parse.getRootASTElement() instanceof Module module)
                            for (Method candidateMethod : module.allMethods())
                            {
                                String key = methodKey(candidateMethod);
                                String savedHeader = state.editedMethods.get(key);
                                if (savedHeader != null && savedHeader.equals(header(candidateMethod)))
                                    edited.put(key, candidateMethod);
                            }
                        if (edited.size() != state.editedMethods.size() || edited.get(methodKey(method)) != method)
                            reason = "edited-methods";
                    }
                    Map<URI, Long> typeRefresh = Map.copyOf(state.pendingTypeRefresh);
                    List<Method> refreshed = List.of();
                    if (!fullModuleRequested && !typeRefresh.isEmpty())
                    {
                        reason = "type-refresh-full";
                        if (!typeRefresh.containsKey(resource.getURI()) && patchesReady() && state.baseline && sameModel
                            && (stamp == 0 || stamp == -1)
                            && resource.getResourceSet() != null && !BslUtil.isBuildOperationResourceSet(resource.getResourceSet())
                            && parsedModule != null && parsedModule.getStatements().isEmpty())
                        {
                            refreshed = parsedModule.allMethods().stream()
                                .filter(candidateMethod -> typeRefresh.containsKey(EcoreUtil.getURI(candidateMethod))).toList();
                            if (refreshed.size() == typeRefresh.size())
                            {
                                method = refreshed.get(0);
                                reason = "type-refresh";
                            }
                            else
                                reason = "type-refresh-missing-method";
                        }
                    }
                    Set<Method> methods = new LinkedHashSet<>();
                    List<CheckedRange> ranges = new ArrayList<>();
                    boolean typeRefreshScope = "type-refresh".equals(reason);
                    boolean partial = typeRefreshScope || "body".equals(reason) || "unchanged-model".equals(reason);
                    boolean multipleMethods = typeRefreshScope || partial && !edited.isEmpty();
                    if (parse != null && parse.getRootASTElement() instanceof Module module
                        && (stamp == 0 || stamp == -1) && resource.getResourceSet() != null
                        && !BslUtil.isBuildOperationResourceSet(resource.getResourceSet())
                        && (!partial || !state.documentationMethods.isEmpty()
                            || state.documentationCalls == DocumentationCalls.EMPTY))
                    {
                        state.documentationCalls = DocumentationCalls.read(module, resource, !state.documentationMethods.isEmpty());
                    }
                    if (partial)
                    {
                        if (typeRefreshScope)
                        {
                            for (Method refreshedMethod : refreshed)
                                addGraph(refreshedMethod, BslUtil.getDependMethodsTree(refreshedMethod),
                                    state.documentationCalls, methods, true);
                        }
                        else
                        {
                            for (String key : state.editedMethods.keySet())
                            {
                                Method prior = edited.get(key);
                                if (prior != null && prior != method)
                                    addGraph(prior, BslUtil.getDependMethodsTree(prior), state.documentationCalls, methods, true);
                            }
                            addGraph(method, BslUtil.getDependMethodsTree(method), state.documentationCalls, methods, true);
                            if (parsedModule != null)
                            {
                                List<Method> documentationRoots = new ArrayList<>();
                                for (Method candidateMethod : parsedModule.allMethods())
                                {
                                    String key = methodKey(candidateMethod);
                                    if ((unchanged ? state.validatedNames : state.affectedNames).contains(key))
                                        methods.add(candidateMethod);
                                    if (state.documentationMethods.contains(key))
                                        documentationRoots.add(candidateMethod);
                                }
                                if (!state.documentationMethods.isEmpty())
                                    addDocumentationArgumentCallees(documentationRoots, methods);
                            }
                        }
                        var documentation = resource.getResourceServiceProvider()
                            .get(BslMultiLineCommentDocumentationProvider.class);
                        for (Method checked : methods)
                        {
                            ICompositeNode node = NodeModelUtils.getNode(checked);
                            if (node == null)
                            {
                                partial = false;
                                break;
                            }
                            var comments = documentation == null ? List.<INode>of()
                                : documentation.getDocumentationNodes(checked);
                            int start = comments.isEmpty() ? node.getTotalOffset() : comments.get(0).getOffset();
                            ranges.add(new CheckedRange(start, node.getTotalEndOffset()));
                        }
                        if (state.bodyEdits.size() != state.edits)
                        {
                            partial = false;
                        }
                        if (state.validatedIssues.stream().anyMatch(issue -> issue.getOffset() == null || issue.getOffset() < 0))
                        {
                            partial = false;
                        }
                    }
                    if (typeRefreshScope && !partial)
                    {
                        method = nativeMethod;
                    }
                    Global.tempLog("bsl-validation-method-scope", "module=" + resource.getURI()
                        + " reason=" + reason + " partial=" + partial + " primary=" + (method == null ? null : methodKey(method))
                        + " methods=" + methods.stream().map(IncrementalEditorValidation::methodKey).toList());
                    boolean scopeOverride = partial && (typeRefreshScope || method != nativeMethod);
                    Long openingStamp = OPENING_DOCUMENT_STAMPS.get(document);
                    boolean opening = openingStamp != null && document instanceof IDocumentExtension4 stamped
                        && stamped.getModificationStamp() == openingStamp.longValue() && state.edits == 0
                        && !partial && parse != null && !resource.isOnlyMethodReparse();
                    long documentStamp = document instanceof IDocumentExtension4 stamped
                        ? stamped.getModificationStamp() : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
                    Session session = new Session(resource, parse, documentStamp, state.edits, partial, opening,
                        method, scopeOverride, methods, multipleMethods,
                        partial && typeRefreshScope, typeRefresh,
                        partial ? List.copyOf(state.bodyEdits) : List.of(), List.copyOf(ranges), formMemberCheckSuppressed,
                        partial ? null : FullModuleMarkers.begin(resource, parse, document,
                            opening ? state.openingValidationRetried : null), new AtomicBoolean());
                    state.active = session;
                    holder.getContext().put(SESSION, session);
                }
                catch (RuntimeException ignored)
                {
                    state.active = null;
                }
            }
        }

        private static void addGraph(Method method, Collection<Block> callers,
            DocumentationCalls documentationCalls, Set<Method> methods, boolean scanCallerInvocations)
        {
            methods.addAll(documentationCalls.relatedMethods(method, callers, true));
            methods.addAll(method.getCallees());
            addResolvedCallees(method, methods, false);
            methods.add(method);

            // Вызывающий метод может передать изменившийся результат дальше как аргумент.
            // До правки сохраняем готовые связи, при проверке дополняем их вызовами из нового AST.
            Resource resource = method.eResource();
            for (Block block : callers)
            {
                if (!(block instanceof Method caller) || caller == method || caller.eResource() != resource)
                    continue;
                for (Method callee : caller.getCallees())
                    if (!callee.eIsProxy() && callee.eResource() == resource && !callee.getFormalParams().isEmpty())
                        methods.add(callee);
                if (scanCallerInvocations)
                    addResolvedCallees(caller, methods, true);
            }
        }

        private static void addResolvedCallees(Method method, Set<Method> methods, boolean argumentsOnly)
        {
            // Список EDT пополняется при расчёте типов. Разрешённые вызовы есть в AST и до этого расчёта.
            Resource resource = method.eResource();
            for (Invocation invocation : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
                if ((!argumentsOnly || !invocation.getParams().isEmpty())
                    && invocation.getMethodAccess() instanceof StaticFeatureAccess access)
                    for (var entry : access.getFeatureEntries())
                        if (entry.getFeature() instanceof Method callee && !callee.eIsProxy()
                            && callee.eResource() == resource && (!argumentsOnly || !callee.getFormalParams().isEmpty()))
                            methods.add(callee);
        }

        private static void addDocumentationArgumentCallees(List<Method> roots, Set<Method> methods)
        {
            // Состав из комментария параметра может передаваться дальше по цепочке локальных вызовов.
            Set<Method> visited = new LinkedHashSet<>(roots);
            var pending = new ArrayDeque<>(roots);
            Set<Method> callees = new LinkedHashSet<>();
            while (!pending.isEmpty())
            {
                callees.clear();
                addResolvedCallees(pending.removeFirst(), callees, true);
                for (Method callee : callees)
                    if (visited.add(callee))
                        pending.addLast(callee);
            }
            methods.addAll(visited);
        }

        /** Связи документации по именам методов, без удержания узлов предыдущего разбора. */
        private record DocumentationCalls(Map<String, Set<String>> callers, Map<String, Set<String>> callees)
        {
            static final DocumentationCalls EMPTY = new DocumentationCalls(Map.of(), Map.of());

            static DocumentationCalls read(Module module, BslResource resource, boolean includeAssignmentLinks)
            {
                var services = resource.getResourceServiceProvider();
                var provider = services == null ? null : services.get(BslMultiLineCommentDocumentationProvider.class);
                Map<String, Set<String>> callers = new LinkedHashMap<>();
                Map<String, Set<String>> callees = new LinkedHashMap<>();
                if (provider != null)
                {
                    boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
                    Map<ExplicitVariable, LinkPart> declarations = new LinkedHashMap<>();
                    for (var declaration : module.allDeclareStatements())
                    {
                        var link = BslStructureInsertCommentTypes.declarationDocumentationLink(declaration, oldFormat);
                        if (link != null)
                            for (ExplicitVariable variable : declaration.getVariables())
                                declarations.put(variable, link);
                    }
                    for (Method source : module.allMethods())
                    {
                        try
                        {
                            Set<LinkPart> links = new LinkedHashSet<>();
                            collectDeclarationLinks(source, declarations, links);
                            LinkPart signature = null;
                            if (!provider.getDocumentationNodes(source).isEmpty())
                            {
                                var comment = BslCommentUtils.parseTemplateComment(source, oldFormat, provider);
                                signature = BslStructureInsertCommentTypes.inheritedDocumentationLink(comment);
                                collectLinks(comment, links);
                                // Новый разборщик EDT пропускает часть ссылок «См.», в том числе в описаниях типов.
                                if (!oldFormat)
                                {
                                    var oldComment = BslCommentUtils.parseTemplateComment(source, true, provider);
                                    if (signature == null)
                                        signature = BslStructureInsertCommentTypes.inheritedDocumentationLink(oldComment);
                                    collectLinks(oldComment, links);
                                }
                            }
                            if (includeAssignmentLinks)
                            {
                                for (var assignment : EcoreUtil2.getAllContentsOfType(source, SimpleStatement.class))
                                {
                                    var link = BslStructureInsertCommentTypes.assignmentTypeLink(assignment, source, oldFormat);
                                    if (link != null && link.getPartsWithOffset().size() > 1)
                                        links.add(link);
                                }
                            }
                            String from = methodKey(source);
                            Set<String> seen = new LinkedHashSet<>();
                            for (LinkPart link : links)
                            {
                                if (!seen.add(link.getInitialContent()))
                                    continue;
                                EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveIndexedTarget(link,
                                    source, services);
                                if (target instanceof BslContextDefMethod exported && exported.getSourceUri() != null)
                                {
                                    URI sourceUri = exported.getSourceUri().resolve(resource.getURI());
                                    if (signature != null && signature.getInitialContent().equals(link.getInitialContent()))
                                        BslDocCommentComputedTypes.rememberSignatureLink(sourceUri, source);
                                    if (sourceUri.hasFragment() && sourceUri.trimFragment().equals(resource.getURI()))
                                        target = resource.getEObject(sourceUri.fragment());
                                }
                                Method callee = target instanceof Method value ? value
                                    : target == null ? null : EcoreUtil2.getContainerOfType(target, Method.class);
                                boolean local = callee != null && callee.eResource() == resource && !callee.eIsProxy();
                                if (local)
                                {
                                    String to = methodKey(callee);
                                    callers.computeIfAbsent(to, key -> new LinkedHashSet<>()).add(from);
                                    callees.computeIfAbsent(from, key -> new LinkedHashSet<>()).add(to);
                                }
                            }
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                                throw failure;
                        }
                    }
                }
                return new DocumentationCalls(callers, callees);
            }

            private static void collectDeclarationLinks(Method method, Map<ExplicitVariable, LinkPart> declarations,
                Set<LinkPart> links)
            {
                if (declarations.isEmpty())
                    return;
                for (StaticFeatureAccess access : EcoreUtil2.getAllContentsOfType(method, StaticFeatureAccess.class))
                    for (var entry : access.getFeatureEntries())
                        if (entry.getFeature() instanceof ExplicitVariable variable)
                        {
                            var link = declarations.get(variable);
                            if (link != null)
                                links.add(link);
                        }
            }

            private static void collectLinks(BslDocumentationComment comment, Set<LinkPart> links)
            {
                if (comment == null)
                    return;
                collectLinks(comment.getDescription(), links);
                var parameters = comment.getParametersSection();
                if (parameters != null)
                {
                    collectLinks(parameters.getDescription(), links);
                    collectLinks(parameters.getSourceDescription(), links);
                    parameters.getParameterDefinitions().forEach(field -> collectLinks(field, links));
                }
                var returns = comment.getReturnSection();
                if (returns != null)
                {
                    collectLinks(returns.getDescription(), links);
                    returns.getReturnTypes().forEach(section -> collectLinks(section, links));
                }
                var examples = comment.getExampleSection();
                if (examples != null)
                    collectLinks(examples.getDescription(), links);
                var options = comment.getCallOptionsSection();
                if (options != null)
                    collectLinks(options.getDescription(), links);
            }

            private static void collectLinks(Description description, Set<LinkPart> links)
            {
                if (description != null)
                    for (var part : description.getParts())
                        if (part instanceof LinkPart link)
                            links.add(link);
            }

            private static void collectLinks(TypeSection.FieldDefinition field, Set<LinkPart> links)
            {
                collectLinks(field.getDescription(), links);
                field.getTypeSections().forEach(section -> collectLinks(section, links));
            }

            private static void collectLinks(TypeSection section, Set<LinkPart> links)
            {
                collectLinks(section.getSourceDescription(), links);
                collectLinks(section.getCurrentDescription(), links);
                collectLinks(section.getSourceExtensionDescription(), links);
                section.getTypeDefinitions().forEach(type -> collectLinks(type, links));
            }

            private static void collectLinks(TypeSection.TypeDefinition type, Set<LinkPart> links)
            {
                if (type instanceof TypeSection.LinkContainsTypeDefinition linked)
                    links.add(linked.getLink());
                if (type.getLinkToExtensionFields() != null)
                    links.add(type.getLinkToExtensionFields());
                type.getContainTypes().forEach(nested -> collectLinks(nested, links));
                type.getFieldDefinitionExtension().forEach(field -> collectLinks(field, links));
            }

            Set<Method> relatedMethods(Method method, Collection<Block> codeCallers, boolean includeCallees)
            {
                Set<Method> result = new LinkedHashSet<>();
                for (var block : codeCallers)
                    if (block instanceof Method caller)
                        result.add(caller);
                String key = methodKey(method);
                if (!callers.containsKey(key) && !callees.containsKey(key)
                    && result.stream().noneMatch(caller -> callers.containsKey(methodKey(caller))))
                    return result;
                Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                if (module == null)
                    return result;

                Map<String, Method> methods = new LinkedHashMap<>();
                for (Method candidate : module.allMethods())
                    methods.put(methodKey(candidate), candidate);

                var pending = new ArrayDeque<>(result);
                pending.add(method);
                result.add(method);
                while (!pending.isEmpty())
                {
                    Method current = pending.removeFirst();
                    for (String name : callers.getOrDefault(methodKey(current), Set.of()))
                    {
                        Method caller = methods.get(name);
                        if (caller == null || !result.add(caller))
                            continue;
                        pending.add(caller);
                        for (var block : BslUtil.getDependMethodsTree(caller))
                            if (block instanceof Method dependent && result.add(dependent))
                                pending.add(dependent);
                    }
                }
                if (includeCallees)
                {
                    for (String name : callees.getOrDefault(key, Set.of()))
                    {
                        Method callee = methods.get(name);
                        if (callee != null)
                            result.add(callee);
                    }
                }
                return result;
            }
        }

        private static Object singleThreadValidation(Object original, Object target)
        {
            if (!(target instanceof Module module) || !(module.eResource() instanceof BslResource resource))
                return original;
            ContextHolderAdapter holder = resource.getContextHolder();
            if (holder == null || !(holder.getContext().get(SESSION) instanceof Session session))
                return original;
            if (!session.opening())
                return original;
            State state = state(resource);
            boolean eligible;
            synchronized (state)
            {
                eligible = state.active == session && state.edits == session.edits()
                    && resource.getParseResult() == session.parse() && session.parse().getRootASTElement() == module;
            }
            return eligible ? Boolean.FALSE : original;
        }

        /** Меняет только ответ двух условий выбора охвата; настоящий контекст остаётся установленным. */
        private static Object filter(Object original, Object target)
        {
            if (!(original instanceof ContextHolderAdapter holder))
                return original;
            BslResource resource = target instanceof BslResource value ? value
                : target instanceof EObject object && object.eResource() instanceof BslResource value ? value : null;
            if (!(holder.getContext().get(SESSION) instanceof Session session) || session.resource() != resource || !session.partial())
                return original;
            State state = state(resource);
            synchronized (state)
            {
                return state.active == session && state.edits == session.edits() && resource.getParseResult() == session.parse()
                    ? null : original;
            }
        }

        private static void finish(Object target, Object indicator)
        {
            if (!(target instanceof BslResource resource) || !(indicator instanceof CancelIndicator cancel))
                return;
            State state = state(resource);
            Session session = activeSession(resource);
            FullModuleMarkers markers = session == null ? null : session.markers();
            // ExceptionDiagnostic содержит исключение связывания Xtext, а не синтаксическую ошибку BSL.
            for (Resource.Diagnostic problem : resource.getErrors())
                if (problem instanceof ExceptionDiagnostic failure)
                {
                    Global.tempLogException("bsl-editor-validation-failure",
                        "module=" + resource.getURI() + " origin=resource", failure.getException());
                    if (markers != null)
                        markers.invalidate("linking-error");
                }
            if (markers != null && !cancel.isCanceled() && resource.getParseResult() == session.parse())
                markers.finishModel();
            synchronized (state)
            {
                if (session == null || state.active != session)
                    return;
                state.active = null;
                boolean canceled = cancel.isCanceled();
                boolean sameParse = resource.getParseResult() == session.parse();
                boolean complete = !canceled && sameParse && state.edits == session.edits();
                state.prepared = complete ? session : null;
                if (!complete)
                {
                    state.baseline = false;
                }
            }
        }

        private static State documentState(Object source)
        {
            var reference = source instanceof IDocument document ? DOCUMENT_STATES.get(document) : null;
            return reference == null ? null : reference.get();
        }

        private static Session activeSession(Resource resource)
        {
            if (!(resource instanceof BslResource bsl))
                return null;
            State state = (State)EcoreUtil.getAdapter(bsl.eAdapters(), State.class);
            if (state == null)
                return null;
            synchronized (state)
            {
                return state.active;
            }
        }

        private static final class FullModuleMarkers
        {
            private static final String LOG = "bsl-full-editor-markers";
            private static final String BM_SYNC = "bm-sync";
            // ExportMethodTypeProvider сохраняет типы экспортных методов в BLOB с этим суффиксом.
            private static final String EXPORT_METHOD_TYPE_INDEX_SUFFIX = ".mti"; //$NON-NLS-1$
            private static final String BSL_LISTENER =
                "com._1c.g5.v8.dt.bsl.bm.validation.BslBmAwareResourceValidatorListener";

            private final BslResource resource;
            private final IDocumentExtension4 document;
            private final IFile file;
            private final URI module;
            private final long stamp;
            private final List<Runnable> unsubscribe = new ArrayList<>();
            private final AtomicReference<String> invalidation = new AtomicReference<>();
            private final Job openingJob;
            private final AtomicBoolean openingValidationRetried;
            private volatile boolean exportIndexRewritten;
            private volatile boolean closed;
            private volatile boolean fullPlan;
            private String fileVersion;
            private Map<URI, String> openVersions;
            private Map<URI, String> dependencyVersions;
            private IGitMarkerFilterManager git;

            private FullModuleMarkers(BslResource resource, IDocumentExtension4 document, IFile file,
                Job openingJob, AtomicBoolean openingValidationRetried)
            {
                this.resource = resource;
                this.document = document;
                this.file = file;
                this.openingJob = openingJob;
                this.openingValidationRetried = openingValidationRetried;
                module = resource.getURI();
                stamp = document.getModificationStamp();
            }

            static FullModuleMarkers begin(BslResource resource, IParseResult parse, IDocument document,
                AtomicBoolean openingValidationRetried)
            {
                if (!(document instanceof IXtextDocument) || !(document instanceof IDocumentExtension4 stamped)
                    || parse == null || parse.getRootNode() == null || BslAstCompleteness.isTruncated(parse)
                    || resource.getURI() == null || resource.getResourceSet() == null
                    || BslUtil.isBuildOperationResourceSet(resource.getResourceSet())
                    || resource.getTimeStamp() != 0 && resource.getTimeStamp() != -1)
                    return null;
                Job job = Job.getJobManager().currentJob();
                IFile file = ForeignModuleModel.fileOf(resource.getURI());
                if (job == null || file == null || stamped.getModificationStamp() == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    return null;

                // Повторный прогон должен обновить аннотации редактора. BM-синхронизация по-прежнему
                // делает его снимок непригодным для записи постоянных маркеров.
                Job openingJob = openingValidationRetried != null && !openingValidationRetried.get()
                    && job == Global.invoke(document, "getValidationJob") //$NON-NLS-1$
                    ? job : null;
                FullModuleMarkers candidate = new FullModuleMarkers(resource, stamped, file, openingJob,
                    openingValidationRetried);
                boolean ready = false;
                try
                {
                    if (!candidate.observeChanges())
                        return null;
                    candidate.fileVersion = BslModuleVersion.synchronizedFile(file);
                    if (candidate.fileVersion == null || !matchesFile(file, document.get(), parse.getRootNode().getText()))
                        return null;
                    candidate.openVersions = openSavedVersions();
                    if (candidate.openVersions == null || !candidate.isCurrent())
                        return null;
                    job.addJobChangeListener(new JobChangeAdapter()
                    {
                        @Override public void done(IJobChangeEvent event)
                        {
                            event.getJob().removeJobChangeListener(this);
                            candidate.close();
                        }
                    });
                    ready = true;
                    return candidate;
                }
                catch (IOException | CoreException | RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "prepare module=" + candidate.module, failure);
                    return null;
                }
                finally
                {
                    Global.tempLog(LOG, "prepare module=" + candidate.module + " eligible=" + ready);
                    if (!ready)
                        candidate.close();
                }
            }

            private static boolean matchesFile(IFile file, String document, String parsed) throws IOException, CoreException
            {
                if (!document.equals(parsed))
                    return false;
                try (var stream = file.getContents(false))
                {
                    String saved = new String(stream.readAllBytes(), file.getCharset());
                    return saved.equals(document) || saved.startsWith("\uFEFF") && saved.substring(1).equals(document);
                }
            }

            private static Map<URI, String> openSavedVersions()
            {
                Map<URI, String> versions = new LinkedHashMap<>();
                for (var open : BslQueryResultTypes.openDocuments())
                {
                    URI uri = open.getResourceURI();
                    if (!ForeignModuleModel.isBslResource(uri) || versions.containsKey(uri))
                        continue;
                    String version = BslModuleVersion.savedFile(uri);
                    if (version == null)
                        return null;
                    versions.put(uri, version);
                }
                return versions;
            }

            private boolean observeChanges()
            {
                var workspace = file.getWorkspace();
                IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
                ICheckRepository settings = Global.getOsgiService(ICheckRepository.class);
                ISuppressSettingsManager suppressions = Global.getOsgiService(ISuppressSettingsManager.class);
                git = Global.getOsgiService(IGitMarkerFilterManager.class);
                if (models == null || settings == null || suppressions == null || git == null || git.isFilterApplied()
                    || models.getModel(file.getProject()) == null)
                    return false;

                IResourceChangeListener changes = event ->
                {
                    if (event.getType() != IResourceChangeEvent.POST_CHANGE || changesResources(event.getDelta()))
                        invalidate("resource-event=" + event.getType());
                };
                workspace.addResourceChangeListener(changes, IResourceChangeEvent.POST_CHANGE
                    | IResourceChangeEvent.PRE_BUILD | IResourceChangeEvent.PRE_CLOSE | IResourceChangeEvent.PRE_DELETE);
                unsubscribe.add(() -> workspace.removeResourceChangeListener(changes));

                ICheckSettingsChangeListener checkSettings = new ICheckSettingsChangeListener()
                {
                    @Override public void onChange(IProject project, Collection<CheckSettingsChange> changes)
                    {
                        invalidate("check-settings");
                    }

                    @Override public void onPreferenceChange(IProject project)
                    {
                        invalidate("check-preference");
                    }
                };
                settings.addChangeListener(checkSettings);
                unsubscribe.add(() -> settings.removeChangeListener(checkSettings));

                ISuppressSettingsChangeListener suppressionSettings = uri -> invalidate("suppression=" + uri);
                suppressions.addListener(suppressionSettings);
                unsubscribe.add(() -> suppressions.removeListener(suppressionSettings));

                IBmSyncEventListener modelChanges = this::onModelSync;
                Set<IBmModel> watched = new LinkedHashSet<>();
                for (IProject project : workspace.getRoot().getProjects())
                {
                    if (!project.isAccessible())
                        continue;
                    IBmModel model = models.getModel(project);
                    if (model != null && watched.add(model))
                    {
                        model.addSyncEventListener(modelChanges);
                        unsubscribe.add(() -> model.removeSyncEventListener(modelChanges));
                    }
                }
                return true;
            }

            private void onModelSync(BmEvent event)
            {
                var blobs = event.getBlobEvent();
                var changed = blobs == null ? null : blobs.getChanged();
                boolean objectsChanged = event.getChangeEvents() != null && !event.getChangeEvents().isEmpty();
                boolean associationsChanged = event.getAssociationEvent() != null;
                var created = blobs == null ? null : blobs.getCreated();
                var removed = blobs == null ? null : blobs.getRemoved();
                boolean structureChanged = objectsChanged || associationsChanged
                    || created != null && !created.isEmpty() || removed != null && !removed.isEmpty();
                boolean blobsChanged = changed != null && !changed.isEmpty();
                boolean empty = !structureChanged && !blobsChanged;
                boolean indexRewriteOnly = !structureChanged && blobsChanged
                    && changed.stream().allMatch(name -> name.endsWith(EXPORT_METHOD_TYPE_INDEX_SUFFIX));
                Global.tempLog(LOG, "bm event module=" + module + " objectsChanged=" + objectsChanged
                    + " associationsChanged=" + associationsChanged + " createdBlobs=" + created
                    + " changedBlobs=" + changed + " removedBlobs=" + removed + " empty=" + empty
                    + " indexRewriteOnly=" + indexRewriteOnly);
                if (empty)
                    return;
                if (indexRewriteOnly)
                {
                    // Сравнение типов в BslTypesComputerHook назначает проверку затронутых методов.
                    // Текущий проход редактора продолжается, а его снимок маркеров не публикуется для проекта.
                    exportIndexRewritten = true;
                    return;
                }
                invalidate(BM_SYNC);
            }

            private static boolean changesResources(IResourceDelta delta)
            {
                if (delta == null || delta.getKind() != IResourceDelta.CHANGED
                    || (delta.getFlags() & ~IResourceDelta.MARKERS) != 0)
                    return true;
                for (IResourceDelta child : delta.getAffectedChildren())
                    if (changesResources(child))
                        return true;
                return false;
            }

            void plan(Module root, Object mode, List<?> blocks)
            {
                var checked = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                checked.addAll(blocks);
                fullPlan = (mode == CheckMode.ALL || mode == BslCancelableDiagnostician.ALL_FOR_FULL_MODULE)
                    && (!resource.isOnlyMethodReparse() || mode == BslCancelableDiagnostician.ALL_FOR_FULL_MODULE)
                    && checked.contains(root) && checked.containsAll(root.allMethods());
                Global.tempLog(LOG, "plan module=" + module + " mode=" + mode + " blocks=" + blocks.size()
                    + " methods=" + root.allMethods().size() + " full=" + fullPlan);
            }

            void invalidate(String reason)
            {
                if (invalidation.compareAndSet(null, reason))
                {
                    if (BM_SYNC.equals(reason) && openingJob != null)
                        restartInvalidOpening();
                    Global.tempLog(LOG, "invalidated module=" + module + " reason=" + reason);
                }
            }

            private void restartInvalidOpening()
            {
                var editorDocument = (IXtextDocument)document;
                boolean current = !closed && openingJob.getState() == Job.RUNNING
                    && stamp == document.getModificationStamp() && module.equals(editorDocument.getResourceURI());
                boolean retry = current && openingValidationRetried.compareAndSet(false, true);
                if (retry)
                {
                    // Ставим это же задание сразу. Eclipse запустит его после выхода отменённого прогона.
                    ContentAssistSessionReloader.restartEditorValidation(editorDocument);
                }
                Global.tempLog(LOG, "opening invalidated module=" + module + " current=" + current + " retry=" + retry);
            }

            void finishModel()
            {
                try
                {
                    if (!fullPlan || !canPublish())
                        return;
                    Map<URI, String> versions = new LinkedHashMap<>();
                    for (Resource dependency : List.copyOf(resource.getResourceSet().getResources()))
                    {
                        if (dependency == resource || !(dependency instanceof BslResource bsl) || !bsl.isLoaded())
                            continue;
                        URI uri = bsl.getURI();
                        String saved = ForeignModuleModel.isBslResource(uri) ? BslModuleVersion.savedFile(uri) : null;
                        if (saved == null || !saved.equals(BslModuleVersion.ofModel(bsl)))
                        {
                            Global.tempLog(LOG, "unverified dependency module=" + module + " dependency=" + uri);
                            return;
                        }
                        versions.put(uri, saved);
                    }
                    dependencyVersions = versions;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "check dependencies module=" + module, failure);
                }
            }

            private boolean isCurrent()
            {
                return invalidation.get() == null && document.getModificationStamp() == stamp && !git.isFilterApplied()
                    && fileVersion.equals(BslModuleVersion.synchronizedFile(file));
            }

            private boolean canPublish()
            {
                return !exportIndexRewritten && isCurrent();
            }

            void publish(List<Issue> issues, IProgressMonitor monitor)
            {
                String outcome = "scope-or-version";
                try
                {
                    Global.tempLog(LOG, "candidate module=" + module + " canceled=" + monitor.isCanceled()
                        + " dependenciesReady=" + (dependencyVersions != null) + " current=" + canPublish()
                        + " dynamicProperties=" + issues.stream()
                            .filter(issue -> issue.getMessage() != null
                                && issue.getMessage().startsWith("Неизвестное динамическое свойство ")) //$NON-NLS-1$
                            .map(issue -> issue.getOffset() + ":" + issue.getLength() + ":" + issue.getMessage()).toList());
                    if (dependencyVersions == null || monitor.isCanceled() || !canPublish()
                        || !openVersions.equals(openSavedVersions()) || !dependenciesCurrent()
                        || issues.stream().anyMatch(issue -> issue.getUriToProblem() != null
                            && !module.equals(issue.getUriToProblem().trimFragment())))
                        return;
                    outcome = "marker-scope";
                    Boolean published = ContentAssistSessionReloader.readOnlyPeekAst((IXtextDocument)document, current ->
                    {
                        if (current != resource || monitor.isCanceled() || !canPublish())
                            return false;
                        var manager = Global.getOsgiService(IMarkerManagerV2.class);
                        var services = resource.getResourceServiceProvider();
                        var listener = services == null ? null : services.get(IResourceValidatorListener.class);
                        boolean nativeListener = listener != null && BSL_LISTENER.equals(listener.getClass().getName());
                        boolean bslOnly = manager != null && onlyBslMarkers(manager);
                        Global.tempLog(LOG, "writer module=" + module + " native=" + nativeListener + " bslOnly=" + bslOnly);
                        if (!nativeListener || !bslOnly || monitor.isCanceled() || !canPublish())
                            return false;
                        listener.onComplete(resource, issues);
                        return true;
                    });
                    if (Boolean.TRUE.equals(published))
                        outcome = "published";
                }
                catch (RuntimeException | LinkageError failure)
                {
                    outcome = "failed";
                    Global.tempLogException(LOG, "publish module=" + module, failure);
                }
                finally
                {
                    Global.tempLog(LOG, "finish module=" + module + " status=" + outcome + " issues=" + issues.size());
                }
            }

            private boolean dependenciesCurrent()
            {
                for (var dependency : dependencyVersions.entrySet())
                    if (!dependency.getValue().equals(BslModuleVersion.savedFile(dependency.getKey())))
                        return false;
                return true;
            }

            private boolean onlyBslMarkers(IMarkerManagerV2 manager)
            {
                String path = module.toPlatformString(true);
                if (path == null)
                    return false;
                IProject project = file.getProject();
                var reader = manager.createReader(project);
                // Штатный обработчик BSL заменяет записи по этим двум индексам объекта.
                for (MarkerIndex index : List.of(MarkerIndex.OBJECT_ID, MarkerIndex.TOP_OBJECT_ID))
                    try (var existing = reader.markers(MarkerFilter.createProjectFilter(project).addValue(index, path)))
                    {
                        if (existing.anyMatch(marker -> !ProblemIndicatorSupport.BSL_EDITOR_SOURCE.equals(marker.getSourceType())))
                            return false;
                    }
                return true;
            }

            private void close()
            {
                closed = true;
                for (Runnable remove : unsubscribe)
                    try
                    {
                        remove.run();
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        Global.tempLogException(LOG, "unsubscribe module=" + module, failure);
                    }
                unsubscribe.clear();
            }
        }

        private static void issuesBegin(Object source, Object owner)
        {
            if (source instanceof IXtextDocument document && owner instanceof Job job)
            {
                URI module = document.getResourceURI();
                Job running = Job.getJobManager().currentJob();
                BackgroundJobsStatusLineHook.logEditorValidation(job, "createIssues", "module=" + module
                    + " currentJobMatches=" + (running == job));
                // Сюда входят и автоматическая задача редактора, и отдельная задача команды «Проверить».
                if (running == job && module != null)
                {
                    job.addJobChangeListener(new JobChangeAdapter()
                    {
                        @Override
                        public void done(IJobChangeEvent event)
                        {
                            Job finishedJob = event.getJob();
                            finishedJob.removeJobChangeListener(this);
                            BackgroundJobsStatusLineHook.validationFinished(finishedJob);
                        }
                    });
                    long stamp = document instanceof IDocumentExtension4 stamped ? stamped.getModificationStamp()
                        : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
                    BackgroundJobsStatusLineHook.editorValidationStarted(job, module, stamp);
                }
            }
            State state = documentState(source);
            if (state == null) return;
            synchronized (state)
            {
                // Предыдущий createIssues не вернул результат: его слияние могло оборваться.
                if (state.prepared != null)
                {
                    state.baseline = false;
                }
                state.prepared = null;
            }
        }

        /** Частичная проверка обновляет результаты в своём охвате и сохраняет остальные. */
        @SuppressWarnings("unchecked")
        private static Object issuesEnd(Object result, Object context)
        {
            if (!(result instanceof List<?>) || !(context instanceof Object[] values)
                || !(values[0] instanceof IDocument document) || !(values[1] instanceof IProgressMonitor monitor)
                || !(values[2] instanceof Set<?> retainCodes))
                return result;
            State state = documentState(document);
            if (state == null)
                return result;
            List<Issue> issues = (List<Issue>)result;
            FullModuleMarkers markers = null;
            Session validated = null;
            List<Issue> tabIssues = null;
            synchronized (state)
            {
                Session session = state.prepared;
                state.prepared = null;
                if (session == null)
                    return issues;
                boolean complete = !monitor.isCanceled() && session.resource().getParseResult() == session.parse()
                    && state.edits == session.edits();
                if (session.waitingForStructureModels().get())
                {
                    // Сохраняем прежние аннотации до проверки с готовым составом структуры.
                    BackgroundJobsStatusLineHook.editorValidationDeferred(Job.getJobManager().currentJob());
                    Global.tempLog(FullModuleMarkers.LOG, "retain annotations module=" + session.resource().getURI()
                        + " reason=pending-structure-models issues=" + issues.size() + " canceled=" + monitor.isCanceled());
                    complete = false;
                }
                FullModuleMarkers opening = session.opening() ? session.markers() : null;
                if (complete && opening != null && opening.openingJob != null
                    && FullModuleMarkers.BM_SYNC.equals(opening.invalidation.get()))
                {
                    // Событие BM может прийти одновременно с выходом из validate, до отмены задания.
                    complete = false;
                    Global.tempLog(FullModuleMarkers.LOG, "opening discarded module=" + opening.module
                        + " reason=" + opening.invalidation.get() + " issues=" + issues.size());
                }
                state.baseline = complete;
                SavedBslInputChecks.finished(session.resource(), complete);
                if (complete)
                {
                    markers = session.markers();
                    Long openingStamp = OPENING_DOCUMENT_STAMPS.remove(document);
                    if (session.partial())
                        issues = mergeIssues(state, session, document, issues, retainCodes);
                    else if (session.opening() && openingStamp != null)
                        StructureCopyComparison.capture(session, document, openingStamp, issues);
                    state.validatedIssues = List.copyOf(issues);
                    if (document instanceof IXtextDocument
                        && session.documentStamp() != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    {
                        validated = session;
                        tabIssues = state.validatedIssues;
                    }
                    state.validatedParse = new java.lang.ref.WeakReference<>(session.parse());
                    state.validatedFormMemberCheckSuppressed = session.formMemberCheckSuppressed();
                    session.typeRefresh().forEach(state.pendingTypeRefresh::remove);
                    if (!session.typeRefreshScope())
                    {
                        Method method = session.primary();
                        state.validatedHeader = method == null ? null : header(method);
                        state.validatedScopeMethod = session.scopeOverride() ? methodKey(method) : null;
                        state.validatedNames.clear();
                        for (Method checked : session.methods()) state.validatedNames.add(methodKey(checked));
                    }
                    state.affectedNames.clear();
                    state.editedMethods.clear();
                    state.bodyEdits.clear();
                    state.edits = 0;
                    state.documentationMethods.clear();
                    state.declarationMethod = null;
                    if (state.commentSlash < 0)
                    {
                        state.header = null;
                        state.commentMethod = null;
                    }
                    state.originalMethodCount = -1;
                }
                else
                {
                    monitor.setCanceled(true);
                }
            }
            if (markers != null)
                markers.publish(issues, monitor);
            if (validated != null && !monitor.isCanceled() && document instanceof IXtextDocument xtext)
            {
                updateTabProblems(state, validated, xtext, tabIssues);
                BackgroundJobsStatusLineHook.editorValidationCompleted(Job.getJobManager().currentJob());
            }
            return issues;
        }

        private static void updateTabProblems(State state, Session session, IXtextDocument document, List<Issue> issues)
        {
            URI module = session.resource().getURI();
            try
            {
                MarkerSeverity severity = ProblemIndicatorSupport.bslSeverity(module, issues);
                var current = new TabProblems(session.documentStamp(), severity);
                boolean refresh;
                synchronized (state)
                {
                    if (state.validatedIssues != issues || !(document instanceof IDocumentExtension4 stamped)
                        || current.stamp() != stamped.getModificationStamp())
                        return;
                    refresh = !current.equals(state.tabProblems);
                    state.tabProblems = current;
                }
                if (refresh)
                    EditorTabIconDiagHook.editorProblemsChanged(document);
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Обновление значка не прерывает проверку редактора.
            }
        }

        private static List<Issue> mergeIssues(State state, Session session, IDocument document, List<Issue> fresh, Set<?> retainCodes)
        {
            record IssueKey(Integer offset, Integer length, String code, String message,
                org.eclipse.xtext.diagnostics.Severity severity, org.eclipse.xtext.validation.CheckType type)
            {
                IssueKey(Issue issue)
                {
                    this(issue.getOffset(), issue.getLength(), issue.getCode(), issue.getMessage(),
                        issue.getSeverity(), issue.getType());
                }
            }
            Set<IssueKey> freshKeys = new java.util.HashSet<>();
            for (Issue issue : fresh)
                freshKeys.add(new IssueKey(issue));
            List<Issue> merged = new ArrayList<>(fresh);
            for (Issue old : state.validatedIssues)
            {
                String code = old.getCode();
                int offset = old.getOffset();
                int length = old.getLength() == null ? 0 : old.getLength();
                int end = offset + length;
                boolean positionChanged = false;
                boolean removed = false;
                for (BodyEdit edit : session.issueEdits())
                {
                    positionChanged |= edit.offset() <= end;
                    removed |= edit.removed() != 0 && offset < edit.offset() + edit.removed()
                        && Math.max(offset + 1, end) > edit.offset();
                    offset = edit.translate(offset, false);
                    end = length == 0 ? offset : Math.max(offset, edit.translate(end, true));
                }
                int currentOffset = offset;
                if ((removed || session.checkedRanges().stream().anyMatch(range -> range.contains(currentOffset)))
                    && (code == null || !retainCodes.contains(code)))
                    continue;
                Issue carried = positionChanged ? moveIssue(document, old, offset, end) : old;
                if (!freshKeys.contains(new IssueKey(carried)))
                    merged.add(carried);
            }
            return merged;
        }

        private static Issue moveIssue(IDocument document, Issue old, int offset, int end)
        {
            Issue.IssueImpl issue = new Issue.IssueImpl();
            issue.setOffset(offset);
            issue.setLength(old.getLength() == null ? null : end - offset);
            issue.setCode(old.getCode());
            issue.setMessage(old.getMessage());
            issue.setSeverity(old.getSeverity());
            issue.setType(old.getType());
            issue.setData(old.getData());
            issue.setUriToProblem(old.getUriToProblem());
            issue.setSyntaxError(old.isSyntaxError());
            try
            {
                end = Math.min(document.getLength(), end);
                int line = document.getLineOfOffset(offset);
                int endLine = document.getLineOfOffset(end);
                issue.setLineNumber(line + 1);
                issue.setColumn(offset - document.getLineOffset(line) + 1);
                issue.setLineNumberEnd(endLine + 1);
                issue.setColumnEnd(end - document.getLineOffset(endLine) + 1);
            }
            catch (org.eclipse.jface.text.BadLocationException error)
            {
            }
            return issue;
        }
    }

    @Override
    public void earlyStartup()
    {
        install();
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(BslXtextDocumentHook::installUi);
    }

    /**
     * Поток фонового расчёта автодополнения. Ctrl+Space считает список на UI и это
     * ожидание пропускает; фоновый расчёт того же списка должен вести себя так же,
     * иначе он отсиживает до 1000 мс там, где эталон не ждёт ничего.
     */
    private static final ThreadLocal<Boolean> ASSIST_BACKGROUND = new ThreadLocal<>();

    /** Метка на время фонового расчёта автодополнения. Снимать в {@code finally}. */
    public static void markAssistBackground(boolean on)
    {
        if (on)
            ASSIST_BACKGROUND.set(Boolean.TRUE);
        else
            ASSIST_BACKGROUND.remove();
    }

    /**
     * Вызов из вплетённого {@code waitUpdatingDataModel}: {@code true} — сразу выйти, не ждать
     * смены parse result.
     */
    public static boolean skipWaitUpdatingDataModel()
    {
        // Внутри вплетённого readOnlyForContentAssist разбор ждёт наш же монитор — смена
        // parse result до выхода невозможна, ждать её (до 1 с) бессмысленно.
        boolean ui = Display.getCurrent() != null
            || Boolean.TRUE.equals(ASSIST_BACKGROUND.get())
            || isInsideAssistRead();
        if (saveActive && SaveDebug.isEnabled())
        {
            int n = ui ? SAVE_SKIP.incrementAndGet() : SAVE_WAIT.incrementAndGet();
            if (n == 1)
            {
                SaveDebug.step("waitUpdatingDataModel", //$NON-NLS-1$
                    (ui ? "skip" : "wait") //$NON-NLS-1$ //$NON-NLS-2$
                        + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$
            }
        }
        return ui;
    }

    /** Поток сейчас внутри вплетённого {@code readOnlyForContentAssist} (стек — в раннем бандле). */
    static boolean isInsideAssistRead()
    {
        return System.getProperties().get(PROP_ASSIST_READ_DEPTH) instanceof IntSupplier depth
            && depth.getAsInt() > 0;
    }

    private static void installUi()
    {
        if (!uiInstalled.compareAndSet(false, true))
            return;
        installSaveLog();
        Display display = Display.getCurrent();
        if (display == null || display.isDisposed())
            return;
        display.addFilter(SWT.Show, event ->
        {
            if (!saveActive && System.currentTimeMillis() > saveUiUntilMs)
                return;
            if (!(event.widget instanceof Shell shell) || shell.isDisposed())
                return;
            String title = shell.getText();
            if (title == null || title.isBlank())
                return;
            boolean modal = (shell.getStyle() & (SWT.APPLICATION_MODAL | SWT.PRIMARY_MODAL
                | SWT.SYSTEM_MODAL)) != 0;
            if (!modal && !looksLikeJobsDialog(title))
                return;
            SaveDebug.step("modal", (modal ? "modal " : "") + title //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " jobs=" + runningJobsBrief()); //$NON-NLS-1$
        });
    }

    public static final class CommonModuleLifecycleContributor implements IBmLaunchLifecycleListenerContributor
    {
        @Override
        public IBmLifecycleListener getListener(IBmModel model)
        {
            return new CommonModuleContexts(model);
        }
    }

    /** Смена контекстов общего модуля приходит от BM без изменения файла BSL. */
    private static final class CommonModuleContexts implements IBmLifecycleListener, IBmSyncEventListener
    {
        private static final MdClassPackage MD = MdClassPackage.eINSTANCE;
        private static final EStructuralFeature SERVER_CALL = MD.getCommonModule_ServerCall();
        private static final Set<EStructuralFeature> CONTEXT_FEATURES = Set.of(
            MD.getCommonModule_ClientManagedApplication(), MD.getCommonModule_ClientOrdinaryApplication(),
            MD.getCommonModule_Server(), MD.getCommonModule_ExternalConnection(), MD.getCommonModule_Global(), SERVER_CALL);
        private static final Path MODULE_FILE = new Path("Module.bsl"); //$NON-NLS-1$

        private final IBmModel model;

        CommonModuleContexts(IBmModel model)
        {
            this.model = model;
        }

        @Override
        public void onAfterStart(boolean fresh)
        {
            model.addSyncEventListener(this);
        }

        @Override
        public void onBeforeClose(boolean suspended)
        {
            model.removeSyncEventListener(this);
        }

        /** Та же доставка BM-события, на которой EDT собирает контексты в BmRawEventHandler. */
        @Override
        public void handleSyncEvent(BmEvent event)
        {
            if (event.getChangeEvents() == null)
                return;
            Map<Long, Boolean> modules = new LinkedHashMap<>();
            for (var change : event.getChangeEvents().values())
            {
                EObject changed = change.getObject();
                if (!(changed instanceof CommonModule) || !(changed instanceof IBmObject module))
                    continue;
                if (!java.util.Collections.disjoint(change.getFeatures(), CONTEXT_FEATURES))
                    modules.put(module.bmGetId(), change.getFeatures().contains(SERVER_CALL));
            }
            if (!modules.isEmpty())
                scheduleRefresh(modules);
        }

        private void scheduleRefresh(Map<Long, Boolean> modules)
        {
            Job job = Job.create("Пересчёт проверок общего модуля", monitor -> //$NON-NLS-1$
            {
                if (monitor.isCanceled())
                    return;
                IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
                IProject project = manager == null ? null : manager.getProject(model);
                if (project == null || !project.isAccessible())
                    return;
                if (CompareConfigMenuHook.deferDuringMerge(project, () -> scheduleRefresh(modules)))
                    return;
                Map<IFile, Boolean> files = resolveModuleFiles(project, manager, modules);
                for (var entry : files.entrySet())
                {
                    if (monitor.isCanceled())
                        return;
                    IFile file = entry.getKey();
                    boolean serverCallChanged = entry.getValue();
                    publishChangedContext(project, manager, file, serverCallChanged, monitor);
                    if (!monitor.isCanceled())
                        scheduleResourceDescriptionUpdate(file);
                    refresh(file);
                }
            });
            job.setSystem(true);
            job.setRule(ForeignModuleModel.SERIAL);
            job.schedule();
        }

        private static void publishChangedContext(IProject project, IBmModelManager models, IFile file,
            boolean serverCallChanged, IProgressMonitor monitor)
        {
            URI uri = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
            Activator.invalidatePreparedBslModule(uri);
            long stamp = file.getModificationStamp();
            try
            {
                ForeignModuleModel.readFresh(uri, file, resource ->
                {
                    if (!(resource instanceof BslResource bsl) || bsl.getParseResult() == null
                        || BslSyntaxErrors.hasErrors(bsl.getParseResult())
                        || !(bsl.getParseResult().getRootASTElement() instanceof Module module)
                        || !(module.getOwner() instanceof CommonModule owner)
                        || !(module.getContextDef() instanceof BslContextDef context)
                        || context.getModuleUri() == null || !uri.equals(context.getModuleUri().trimFragment())
                        || context.getEnvironments() == null)
                        return null;
                    var naming = bsl.getResourceServiceProvider().get(INamingService.class);
                    String fqn = naming.getDependentObjectFqnAsString(context.getModuleUri(),
                        BslIndexPackage.Literals.MODULE_CONTEXT_DEF_INDEX);
                    Environments fresh = context.getEnvironments();
                    Environments saved = publishedEnvironments(project, models, fqn);
                    // «Вызов сервера» хранится в экспортных методах отдельно от контекстов модуля.
                    if (!serverCallChanged && fresh.equals(saved))
                        return null;

                    var provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
                    var derived = provider == null ? null : provider.get(project);
                    if (derived == null || monitor.isCanceled() || file.getModificationStamp() != stamp)
                        return null;
                    if (serverCallChanged && fresh.equals(saved))
                    {
                        publishServerCall(project, models, fqn, owner.isServerCall());
                        return null;
                    }

                    // При смене флагов BM рассчитывает контекст без этапа публикации в сборщике.
                    try
                    {
                        new BslLightClusteringBuilderStateCallback().afterWriteNewResourceDescriptions(bsl);
                    }
                    finally
                    {
                        // Штатный updater выключает автообёртку в текущем потоке сборки.
                        derived.enableAutoWrapping();
                    }
                    var methodTypes = bsl.getResourceServiceProvider().get(ExportMethodTypeProvider.class);
                    if (methodTypes != null && !monitor.isCanceled() && file.getModificationStamp() == stamp)
                        methodTypes.saveContextDefMethodType(context, monitor::isCanceled);
                    return null;
                });
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Проект или модель могли закрыться во время фонового пересчёта.
            }
        }

        private static void scheduleResourceDescriptionUpdate(IFile file)
        {
            var workspace = file.getWorkspace();
            Job job = Job.create("Обновление индекса общего модуля", monitor -> //$NON-NLS-1$
            {
                if (monitor.isCanceled() || !file.isAccessible())
                    return;
                try
                {
                    // Дельта файла запускает штатное обновление описания Xtext и его зависимостей.
                    file.touch(monitor);
                }
                catch (CoreException | RuntimeException ignored)
                {
                    // Файл мог стать недоступным после проверки isAccessible().
                }
            });
            job.setSystem(true);
            job.setRule(workspace.getRuleFactory().modifyRule(file));
            job.schedule();
        }

        private static void publishServerCall(IProject project, IBmModelManager models, String fqn, boolean serverCall)
        {
            models.executeReadWriteTask(project, transaction ->
            {
                if (!(transaction.getTopObjectByFqn(fqn) instanceof ModuleContextDefIndex index)
                    || index.getContextDef() == null)
                    return null;
                // Сохраняем существующие ссылки типов и обновляем оба представления методов в одной транзакции.
                for (var method : index.getContextDef().getMethods())
                    if (method instanceof BslContextDefMethod exported && exported.isServerCall() != serverCall)
                        exported.setServerCall(serverCall);
                for (var method : index.getMethods())
                    if (method.isServerCall() != serverCall)
                        method.setServerCall(serverCall);
                return null;
            });
        }

        private static Environments publishedEnvironments(IProject project, IBmModelManager models, String fqn)
        {
            return models.executeReadOnlyTask(project, transaction ->
            {
                BslContextDef saved = transaction.getTopObjectByFqn(fqn) instanceof ModuleContextDefIndex index
                    ? index.getContextDef() : null;
                return saved == null ? null : saved.getEnvironments();
            });
        }

        private static Map<IFile, Boolean> resolveModuleFiles(IProject project, IBmModelManager manager,
            Map<Long, Boolean> modules)
        {
            try
            {
                IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
                Map<IFile, Boolean> files = lookup == null ? null : manager.executeReadOnlyTask(project, transaction ->
                {
                    Map<IFile, Boolean> result = new LinkedHashMap<>();
                    for (var entry : modules.entrySet())
                    {
                        EObject object = transaction.getObjectById(entry.getKey());
                        IFile metadata = object instanceof CommonModule ? lookup.getPlatformResource(object) : null;
                        IFile file = metadata == null ? null : metadata.getParent().getFile(MODULE_FILE);
                        if (file != null && file.isAccessible())
                            result.put(file, entry.getValue());
                    }
                    return result;
                });
                return files == null ? Map.of() : files;
            }
            catch (RuntimeException ignored)
            {
                // Модель проекта могла закрыться во время чтения.
                return Map.of();
            }
        }

        private static void refresh(IFile file)
        {
            URI uri = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
            var documents = BslQueryResultTypes.openDocuments(uri);
            for (XtextDocument document : documents)
                refreshDocument(document, uri);
            try
            {
                ComfortCheckRecompute.invalidateModuleChecks(file);
            }
            catch (RuntimeException ignored)
            {
                // Проект мог закрыться, пока обновлялись документы.
            }
        }

        private static void refreshDocument(XtextDocument document, URI uri)
        {
            try
            {
                Boolean updated = document.internalModify(resource ->
                {
                    if (!(resource instanceof BslResource bsl) || !uri.equals(bsl.getURI()) || bsl.getParseResult() == null)
                        return false;
                    return BslStructureInsertCommentTypes.relinkModuleForChangedContexts(bsl);
                });
                if (Boolean.TRUE.equals(updated))
                    ContentAssistSessionReloader.restartEditorValidation(document);
            }
            catch (RuntimeException ignored)
            {
                // Редактор мог закрыться между поиском документа и его обновлением.
            }
        }
    }

    private static boolean looksLikeJobsDialog(String title)
    {
        String t = title.toLowerCase();
        return t.contains("ожид") //$NON-NLS-1$
            || t.contains("wait") //$NON-NLS-1$
            || t.contains("фонов") //$NON-NLS-1$
            || t.contains("операция"); //$NON-NLS-1$
    }

    private static String runningJobsBrief()
    {
        Job[] jobs = Job.getJobManager().find(null);
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Job job : jobs)
        {
            if (job.getState() != Job.RUNNING)
                continue;
            n++;
            if (n > 6)
            {
                sb.append(" …"); //$NON-NLS-1$
                break;
            }
            if (sb.length() > 0)
                sb.append("; "); //$NON-NLS-1$
            sb.append(job.getName());
        }
        return n == 0 ? "none" : n + " " + sb; //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static void installSaveLog()
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commands == null)
            return;
        commands.addExecutionListener(SAVE_COMMANDS);
    }

    private static final IExecutionListener SAVE_COMMANDS = new IExecutionListener()
    {
        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            if (!CMD_SAVE.equals(commandId))
                return;
            SAVE_STARTED_MS.remove();
            SAVE_MODULE.remove();
            saveActive = false;
            SAVE_SKIP.set(0);
            SAVE_WAIT.set(0);
            IEditorPart editor = resolveEditor(event);
            BslXtextEditor bsl = GetRef.getActiveBslEditor(editor);
            StateValidationAfterSave.beforeSave(bsl);
            if (!SaveDebug.isEnabled())
                return;
            if (bsl == null)
                return;
            String module = moduleLabel(bsl);
            SAVE_STARTED_MS.set(Long.valueOf(System.currentTimeMillis()));
            SAVE_MODULE.set(module);
            saveActive = true;
            saveUiUntilMs = Long.MAX_VALUE;
            boolean dirty = editor != null && editor.isDirty();
            SaveDebug.step("save", module + " dirty=" + dirty //$NON-NLS-1$ //$NON-NLS-2$
                + " lockerPatch=" + lockerPatch()); //$NON-NLS-1$
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            endSave(commandId, "ok"); //$NON-NLS-1$
            if (CMD_SAVE.equals(commandId))
                StateValidationAfterSave.afterSave();
        }

        @Override
        public void postExecuteFailure(String commandId, ExecutionException exception)
        {
            endSave(commandId, "fail"); //$NON-NLS-1$
        }

        @Override
        public void notHandled(String commandId, NotHandledException exception)
        {
            endSave(commandId, "notHandled"); //$NON-NLS-1$
        }
    };

    private static void endSave(String commandId, String outcome)
    {
        if (!CMD_SAVE.equals(commandId))
            return;
        Long started = SAVE_STARTED_MS.get();
        String module = SAVE_MODULE.get();
        SAVE_STARTED_MS.remove();
        SAVE_MODULE.remove();
        if (started == null)
            return;
        long spent = System.currentTimeMillis() - started.longValue();
        String name = module != null && !module.isEmpty() ? module : "?"; //$NON-NLS-1$
        saveActive = false;
        saveUiUntilMs = System.currentTimeMillis() + 5_000L;
        SaveDebug.step("save-end", name + " " + outcome + " " + spent + "ms" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            + " skipWait=" + SAVE_SKIP.get() //$NON-NLS-1$
            + " waitModel=" + SAVE_WAIT.get() //$NON-NLS-1$
            + " lockerPatch=" + lockerPatch()); //$NON-NLS-1$
    }

    private static IEditorPart resolveEditor(ExecutionEvent event)
    {
        if (event != null)
        {
            try
            {
                IEditorPart fromEvent = HandlerUtil.getActiveEditor(event);
                if (fromEvent != null)
                    return fromEvent;
            }
            catch (RuntimeException ignored)
            {
            }
        }
        if (!PlatformUI.isWorkbenchRunning())
            return null;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window == null || window.getActivePage() == null)
            return null;
        return window.getActivePage().getActiveEditor();
    }

    private static String moduleLabel(BslXtextEditor editor)
    {
        IEditorInput input = editor.getEditorInput();
        if (input instanceof IFileEditorInput fileInput)
        {
            IFile file = fileInput.getFile();
            if (file != null)
                return file.getFullPath().toString();
        }
        return input != null ? input.getName() : "?"; //$NON-NLS-1$
    }

    /**
     * После сохранения поставщик документа сбрасывает у редактора признак «состояние
     * проверено», и первая клавиша зовёт {@code validateEditorInputState}: проверке нужна
     * блокировка файла, а её держит сборка, запущенная этим же сохранением. Ввод стоит всю
     * сборку, поверх — окно «Операция пользователя находится в состоянии ожидания».
     * Проверяем состояние сразу после сохранения, пока сборка блокировку ещё не взяла.
     * Взяла — ничего не делаем: первая клавиша подождёт, как штатно.
     * <p>
     * Сброс признака может прийти и позже команды (и при автосохранении), поэтому на поставщик
     * документа сохраняемого редактора вешается слушатель — один раз на поставщик.
     */
    private static final class StateValidationAfterSave
        implements IElementStateListener, IElementStateListenerExtension
    {
        private static final java.util.Map<IDocumentProvider, Boolean> LISTENED =
            new java.util.WeakHashMap<>();
        private static java.lang.ref.WeakReference<BslXtextEditor> saving =
            new java.lang.ref.WeakReference<>(null);

        private final java.lang.ref.WeakReference<BslXtextEditor> editor;

        private StateValidationAfterSave(BslXtextEditor editor)
        {
            this.editor = new java.lang.ref.WeakReference<>(editor);
        }

        /** UI-поток, {@code preExecute} команды сохранения. */
        static void beforeSave(BslXtextEditor bsl)
        {
            saving = new java.lang.ref.WeakReference<>(bsl);
            IDocumentProvider provider = bsl == null ? null : bsl.getDocumentProvider();
            if (provider == null || LISTENED.containsKey(provider))
                return;
            LISTENED.put(provider, Boolean.TRUE);
            provider.addElementStateListener(new StateValidationAfterSave(bsl));
        }

        /** UI-поток, сразу после успешной команды сохранения. */
        static void afterSave()
        {
            validateIfFree(saving.get(), "afterSave"); //$NON-NLS-1$
        }

        @Override
        public void elementStateValidationChanged(Object element, boolean isStateValidated)
        {
            if (isStateValidated)
                return;
            BslXtextEditor bsl = editor.get();
            if (bsl == null || element == null || !element.equals(bsl.getEditorInput()))
                return;
            // Сброс приходит изнутри операции сохранения или оповещения об изменении ресурсов:
            // там дерево ресурсов занято, проверку — следующим шагом UI.
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> validateIfFree(bsl, "invalidated")); //$NON-NLS-1$
        }

        private static void validateIfFree(BslXtextEditor bsl, String why)
        {
            if (bsl == null || bsl.getSite() == null || bsl.getEditorInput() == null)
                return;
            IEditorInput input = bsl.getEditorInput();
            if (!(bsl.getDocumentProvider() instanceof IDocumentProviderExtension extension)
                || extension.isStateValidated(input))
                return;
            IFile file = input.getAdapter(IFile.class);
            if (file == null)
                return;
            String busy = conflictingRunningJob(file);
            if (busy != null)
            {
                // #region agent log
                // #endregion
                return;
            }
            long started = System.nanoTime();
            boolean ok = bsl.validateEditorInputState();
            // #region agent log
            // #endregion
        }

        /** Имя выполняющегося задания, чьё правило пересекается с файлом; {@code null} — свободно. */
        private static String conflictingRunningJob(IFile file)
        {
            for (Job job : Job.getJobManager().find(null))
            {
                if (job.getState() != Job.RUNNING)
                    continue;
                org.eclipse.core.runtime.jobs.ISchedulingRule rule = job.getRule();
                if (rule != null && rule.isConflicting(file)
                    || job.belongsTo(ResourcesPlugin.FAMILY_AUTO_BUILD)
                    || job.belongsTo(ResourcesPlugin.FAMILY_MANUAL_BUILD))
                    return job.getName();
            }
            return null;
        }

        @Override public void elementDirtyStateChanged(Object element, boolean isDirty) {}
        @Override public void elementContentAboutToBeReplaced(Object element) {}
        @Override public void elementContentReplaced(Object element) {}
        @Override public void elementDeleted(Object element) {}
        @Override public void elementMoved(Object originalElement, Object movedElement) {}
        @Override public void elementStateChanging(Object element) {}
        @Override public void elementStateChangeFailed(Object element) {}
    }

    private static final class SavedModuleValidation
    {
        private static final QualifiedName SAVE_STAMP = new QualifiedName("tormozit.comfort", "bslSaveStamp"); //$NON-NLS-1$ //$NON-NLS-2$
        private static final String LOG = "bsl-save-validation"; //$NON-NLS-1$

        static void install()
        {
            var properties = System.getProperties();
            properties.put("tormozit.editorValidation.savedModule", //$NON-NLS-1$
                (java.util.function.Consumer<Object>) SavedModuleValidation::saved);
            properties.put("tormozit.editorValidation.deepAnalysisModules", //$NON-NLS-1$
                (BiFunction<Object, Object, Object>) SavedModuleValidation::filter);
            properties.put("tormozit.editorValidation.skipSynchronizedModule", //$NON-NLS-1$
                (Predicate<Object>) file -> file instanceof IFile resource && skipSavedVersion(resource, "sync", true)); //$NON-NLS-1$
        }

        private static void saved(Object input)
        {
            if (!(input instanceof IFileEditorInput fileInput))
            {
                Global.tempLog(LOG, "save.untracked input=" + (input == null ? null : input.getClass().getName())); //$NON-NLS-1$
                return;
            }
            IFile file = fileInput.getFile();
            long stamp = file.getModificationStamp();
            try
            {
                if (stamp != IResource.NULL_STAMP)
                    file.setSessionProperty(SAVE_STAMP, stamp);
                Global.tempLog(LOG, "save file=" + file.getFullPath() + " stamp=" + stamp); //$NON-NLS-1$ //$NON-NLS-2$
                if (stamp != IResource.NULL_STAMP)
                    SavedBslInputChecks.saved(file, stamp);
            }
            catch (CoreException error)
            {
                Global.tempLog(LOG, "save.error file=" + file.getFullPath() + " error=" + error.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static Object filter(Object original, Object buildType)
        {
            if (!(original instanceof Collection<?> modules) || modules.isEmpty())
                return original;
            boolean incremental = buildType instanceof Enum<?> type && "INCREMENTAL".equals(type.name()); //$NON-NLS-1$
            var remaining = new ArrayList<Object>(modules.size());
            for (Object module : modules)
            {
                if (module instanceof URI uri && uri.isPlatformResource())
                {
                    IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(new Path(uri.toPlatformString(true)));
                    if (skipSavedVersion(file, "build type=" + buildType, incremental)) //$NON-NLS-1$
                        continue;
                }
                remaining.add(module);
            }
            return remaining.size() == modules.size() ? original : remaining;
        }

        private static boolean skipSavedVersion(IFile file, String source, boolean canSkip)
        {
            try
            {
                Object saved = file.getSessionProperty(SAVE_STAMP);
                long current = file.getModificationStamp();
                // Синхронизация модели и сборка Xtext независимо читают один штамп записи.
                boolean skip = canSkip && saved instanceof Long stamp && current == stamp.longValue();
                Global.tempLog(LOG, source + " file=" + file.getFullPath() + " saved=" + saved //$NON-NLS-1$ //$NON-NLS-2$
                    + " current=" + current + " skip=" + skip); //$NON-NLS-1$ //$NON-NLS-2$
                return skip;
            }
            catch (CoreException error)
            {
                Global.tempLog(LOG, source + ".error file=" + file.getFullPath() + " error=" + error.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
        }
    }

    private static final class SaveDebug
    {
        private static final String DEBUG_TAG = "BslModuleSave"; //$NON-NLS-1$

        private SaveDebug() {}

        static boolean isEnabled()
        {
            return Global.isLogEnabled();
        }

        static void step(String phase, String detail)
        {
            if (!isEnabled())
                return;
            if (detail == null || detail.isEmpty())
                Global.log(DEBUG_TAG, phase);
            else
                Global.log(DEBUG_TAG, phase + " " + detail); //$NON-NLS-1$
        }

        static void problem(String msg)
        {
            if (isEnabled())
                Global.log(DEBUG_TAG, "[!] " + msg); //$NON-NLS-1$
        }
    }
}
