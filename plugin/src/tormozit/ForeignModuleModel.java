package tormozit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.ISchedulingRule;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;

import com._1c.g5.v8.bm.core.BmPlatform;
import com._1c.g5.v8.dt.bsl.resource.BslResolveCrossReferencesJob;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;

/**
 * Модель BSL-модуля с рассчитанными типами для фоновых досчётов, которым не хватает копии модуля
 * у вызывающего редактора (у каждого редактора EDT свой {@code ResourceSet}, чужой модуль там без
 * {@code linkBatched}): модель открытого редактора либо общий кэш связанных модулей.
 * Промах кэша обрабатывается фоновым расчётом с диска.
 *
 * <p>Модель модуля из снимка текста открытого редактора не строить: её связывание и производное
 * состояние задевали общий объект модуля, и в других редакторах переставали разрешаться обращения
 * через точку (#877, 23.10.2026).
 */
final class ForeignModuleModel
{
    /** Подготовка одной модели может обслужить несколько вызывающих модулей. */
    private static final Map<Dependency, Set<LiteralValidationBatch>> PENDING = new HashMap<>();
    private static final Object PREPARATION_FAMILY = new Object();
    private static final IStatus EDITOR_MODEL_READY =
        new Status(IStatus.OK, "tormozit.comfort", "BSL editor model ready"); //$NON-NLS-1$ //$NON-NLS-2$
    private static volatile BmPlatform stoppedPlatform;
    private static volatile boolean stopping;
    private static final QualifiedName LITERAL_VALIDATION =
        new QualifiedName("tormozit.comfort", "literal-validation");

    private record Dependency(URI uri, long stamp)
    {
    }

    /** Состояние хранится в IFile на время сессии, модели из кэша здесь не удерживаются. */
    private static final class LiteralValidationBatch
    {
        private final URI consumer;
        private final IFile file;
        private final String revision;
        private final Map<URI, Long> prepared = new HashMap<>();
        private final Set<Dependency> waiting = new HashSet<>();
        private boolean progressed;

        private LiteralValidationBatch(URI consumer, IFile file, String revision)
        {
            this.consumer = consumer;
            this.file = file;
            this.revision = revision;
        }

        private boolean add(Dependency dependency)
        {
            // Вытеснение модели из LRU не даёт нового повода перепроверять тот же текст.
            return !Long.valueOf(dependency.stamp()).equals(prepared.get(dependency.uri()))
                && waiting.add(dependency);
        }

        private boolean complete(Dependency dependency, boolean ready)
        {
            waiting.remove(dependency);
            if (ready)
            {
                prepared.put(dependency.uri(), dependency.stamp());
                progressed = true;
            }
            if (!waiting.isEmpty() || !progressed)
                return false;
            progressed = false;
            return true;
        }
    }

    /** Расчёты по одному: модель BSL на общих ресурсах не потокобезопасна. */
    static final ISchedulingRule SERIAL = new ISchedulingRule()
    {
        @Override
        public boolean contains(ISchedulingRule rule)
        {
            return rule == this;
        }

        @Override
        public boolean isConflicting(ISchedulingRule rule)
        {
            return rule == this;
        }
    };

    /** Результат чтения и откуда взят текст модуля: {@code editor} (снимок) или {@code disk}. */
    record Read<T>(T value, String source)
    {
    }

    private ForeignModuleModel()
    {
    }

    static void startPreparations()
    {
        stoppedPlatform = null;
        stopping = false;
    }

    static void stopPreparations()
    {
        stopping = true;
        Job.getJobManager().cancel(PREPARATION_FAMILY);
    }

    private static BmPlatform bmPlatform()
    {
        IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
        return manager == null ? null : manager.getBmPlatform();
    }

    private static boolean preparationsAllowed()
    {
        if (stopping || (PlatformUI.isWorkbenchRunning() && PlatformUI.getWorkbench().isClosing()))
            return false;
        BmPlatform failed = stoppedPlatform;
        if (failed == null)
            return true;
        BmPlatform current = bmPlatform();
        return current != null && current != failed;
    }

    private static boolean isBmPlatformStopped(Throwable error)
    {
        for (Throwable cause = error; cause != null; cause = cause.getCause())
        {
            if (!(cause instanceof IllegalStateException))
                continue;
            StackTraceElement[] frames = cause.getStackTrace();
            if (frames.length == 0)
                continue;
            StackTraceElement top = frames[0];
            // beginTransaction бросает это, когда состояние платформы не RUNNING.
            // Это не повод гасить всю очередь: соседние задания ещё считаются.
            if (("com._1c.g5.v8.bm.core.internal.SynchronizedPlatformOrchestrator".equals(top.getClassName())
                && "beginTransaction".equals(top.getMethodName()))
                || ("com._1c.g5.v8.bm.core.internal.engine.BmEngineDelegate".equals(top.getClassName())
                    && "checkPlatformActive".equals(top.getMethodName())))
                return true;
        }
        return false;
    }

    static IFile fileOf(URI uri)
    {
        if (uri == null || !uri.isPlatformResource())
            return null;
        IFile file = ResourcesPlugin.getWorkspace().getRoot()
            .getFile(new Path(uri.toPlatformString(true)));
        return file.exists() ? file : null;
    }

    static boolean isBslResource(URI uri)
    {
        return uri != null && uri.isPlatformResource() && "bsl".equalsIgnoreCase(uri.trimFragment().fileExtension());
    }

    /** Читает только готовую модель. Промах ставит отдельную подготовку в фон. */
    static XtextResource peek(URI uri, Resource context, boolean prepareMissing)
    {
        if (uri == null)
            return null;
        URI source = uri.trimFragment();
        if (source.isRelative() && context != null && context.getURI() != null)
            source = source.resolve(context.getURI());
        if (context instanceof XtextResource xtext && source.equals(context.getURI()))
            return xtext;
        IFile file = isBslResource(source) ? fileOf(source) : null;
        if (file == null)
            return null;
        var prepared = Activator.prepareBslModule(source, file, false);
        if (prepared.resource() == null && prepareMissing && !Activator.isPreparingBslModule())
        {
            BslResource editorResource = openEditorResource(source);
            if (readyEditorResource(editorResource))
                return editorResource;
            if (BslStructureInsertCommentTypes.deferMissingStructureCompositionModel(source))
                return null;
            Job job;
            synchronized (PENDING)
            {
                job = preparationsAllowed()
                    ? queuePreparation(new Dependency(source, file.getModificationStamp()), file, null) : null;
            }
            if (job != null)
            {
                scheduleAfterEditorLinking(job, editorResource);
            }
        }
        return prepared.resource();
    }

    private static BslResource openEditorResource(URI uri)
    {
        var documents = BslQueryResultTypes.openDocuments(uri);
        return documents.size() == 1 && Global.getField(documents.get(0), "resource") instanceof BslResource resource
            && uri.equals(resource.getURI()) ? resource : null;
    }

    private static boolean readyEditorResource(BslResource resource)
    {
        return resource != null && resource.isLinkedBatch() && resource.isFullyInitialized()
            && resource.getParseResult() != null;
    }

    static boolean isOpenEditorResource(Resource resource)
    {
        return resource != null && isBslResource(resource.getURI())
            && BslQueryResultTypes.openDocuments(resource.getURI()).stream()
                .anyMatch(document -> Global.getField(document, "resource") == resource); //$NON-NLS-1$
    }

    /** Снимок версий заёмной модели. Живёт только до конца проверки редактора. */
    record CleanEditorModel(IFile file, URI uri, IDocumentExtension4 document, BslResource resource,
        IParseResult parse, String fileVersion, long documentStamp, long modelStamp)
    {
        String versionProblem()
        {
            if (!uri.equals(resource.getURI()) || Global.getField(document, "resource") != resource //$NON-NLS-1$
                || BslQueryResultTypes.openDocuments(uri).stream().noneMatch(open -> open == document))
                return "editor-detached"; //$NON-NLS-1$
            if (documentStamp != document.getModificationStamp())
                return "document-stamp"; //$NON-NLS-1$
            if (!fileVersion.equals(BslModuleVersion.synchronizedFile(file)))
                return "file-version"; //$NON-NLS-1$
            // Повторная перевязка того же сохранённого текста допустима. При замене AST
            // ещё раз удостоверяемся, что редактор по-прежнему представляет этот файл.
            if ((parse != resource.getParseResult() || modelStamp != resource.getModificationStamp())
                && !fileVersion.equals(BslModuleVersion.ofModel(resource)))
                return "model-source"; //$NON-NLS-1$
            return null;
        }
    }

    static CleanEditorModel cleanEditorModel(URI uri)
    {
        long start = System.nanoTime();
        String outcome = "no-editor"; //$NON-NLS-1$
        try
        {
            if (!isBslResource(uri))
                return null;
            var documents = BslQueryResultTypes.openDocuments(uri);
            if (documents.size() != 1)
            {
                if (!documents.isEmpty())
                    outcome = "multiple-editors"; //$NON-NLS-1$
                return null;
            }
            IDocument editor = documents.get(0);
            if (!(editor instanceof IDocumentExtension4 document)
                || !(Global.getField(document, "resource") instanceof BslResource resource) //$NON-NLS-1$
                || !uri.equals(resource.getURI()))
            {
                outcome = "no-editor-resource"; //$NON-NLS-1$
                return null;
            }
            var parse = resource.getParseResult();
            boolean batch = resource.isLinkedBatch();
            boolean busy = ContentAssistSessionReloader.isModelSyncBusy(editor);
            if (parse == null || !batch || busy)
            {
                outcome = "editor-not-ready parse=" + (parse != null) + " batch=" + batch //$NON-NLS-1$ //$NON-NLS-2$
                    + " initialized=" + resource.isFullyInitialized() + " busy=" + busy; //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            long documentStamp = document.getModificationStamp();
            long modelStamp = resource.getModificationStamp();
            String saved = BslModuleVersion.savedFile(uri);
            if (saved == null || documentStamp == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
                || !saved.equals(BslModuleVersion.ofModel(resource)))
            {
                outcome = "editor-version-unverified"; //$NON-NLS-1$
                return null;
            }
            IFile file = fileOf(uri);
            if (file == null)
                return null;
            var model = new CleanEditorModel(file, uri, document, resource, parse, saved, documentStamp, modelStamp);
            String problem = parse != resource.getParseResult() || modelStamp != resource.getModificationStamp()
                || !resource.isLinkedBatch() ? "linking" : model.versionProblem(); //$NON-NLS-1$
            if (problem != null)
            {
                outcome = "editor-changed reason=" + problem; //$NON-NLS-1$
                return null;
            }
            outcome = "reused"; //$NON-NLS-1$
            return model;
        }
        finally
        {
            Global.tempLog("bsl-literal-editor-model", "dependency=" + uri + " status=" + outcome //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " elapsedUs=" + (System.nanoTime() - start) / 1000); //$NON-NLS-1$
        }
    }

    /** Во время связывания редактора откладываем запуск подготовки без ожидания под SERIAL. */
    private static void scheduleAfterEditorLinking(Job preparation, BslResource resource)
    {
        var linkJobs = resource == null ? List.<BslResolveCrossReferencesJob>of()
            : BslResolveCrossReferencesJob.findJobsByResource(resource);
        for (var linkJob : linkJobs)
        {
            // EDT ищет семейство по URI. Убедимся, что задание считает именно ресурс редактора.
            if (linkJob.getState() != Job.RUNNING || Global.getField(linkJob, "resource") != resource)
                continue;
            URI uri = resource.getURI();
            AtomicBoolean scheduled = new AtomicBoolean();
            JobChangeAdapter listener = new JobChangeAdapter()
            {
                @Override public void done(IJobChangeEvent event)
                {
                    if (scheduled.compareAndSet(false, true))
                    {
                        linkJob.removeJobChangeListener(this);
                        preparation.schedule();
                    }
                }
            };
            linkJob.addJobChangeListener(listener);
            if (linkJob.getState() == Job.NONE)
                listener.done(null);
            return;
        }
        preparation.schedule();
    }

    static EObject peekObject(URI uri, Resource context)
    {
        XtextResource resource = peek(uri, context, true);
        return resource != null && uri.hasFragment() ? resource.getEObject(uri.fragment()) : null;
    }

    static EObject resolveForHint(EObject object, Resource context)
    {
        if (object == null || !object.eIsProxy())
            return object;
        URI uri = EcoreUtil.getURI(object);
        if (uri.isRelative() && context != null && context.getURI() != null)
            uri = uri.resolve(context.getURI());
        if (!isBslResource(uri))
            return EcoreUtil.resolve(object, context);
        EObject ready = peekObject(uri, context);
        return ready == null ? object : ready;
    }

    static EObject readObject(URI uri)
    {
        if (!isBslResource(uri) || !uri.hasFragment())
            return null;
        URI source = uri.trimFragment();
        IFile file = fileOf(source);
        return file == null ? null : read(source, file, null, resource -> resource.getEObject(uri.fragment())).value();
    }

    /** Холодная зависимость входит в текущую проверку проекта, как и остальной расчёт типов. */
    static XtextResource prepareForProjectLiteralCheck(URI dependency, Runnable checkCanceled)
    {
        IFile file = fileOf(dependency);
        if (file == null || !preparationsAllowed())
            return null;
        return Activator.prepareSharedBslModule(dependency, file, checkCanceled).resource();
    }

    static void prepareForEditorCheck(URI consumer, Set<URI> dependencies)
    {
        IFile file = isBslResource(consumer) ? fileOf(consumer) : null;
        if (file == null || dependencies.isEmpty() || !preparationsAllowed())
            return;
        var documents = BslQueryResultTypes.openDocuments(consumer);
        if (documents.isEmpty())
            return;
        String revision = stamp(file, documents.get(0));
        List<Job> jobs = new ArrayList<>();
        try
        {
            synchronized (PENDING)
            {
                if (!preparationsAllowed())
                    return;
                var batch = (LiteralValidationBatch)file.getSessionProperty(LITERAL_VALIDATION);
                if (batch == null || !batch.revision.equals(revision))
                {
                    batch = new LiteralValidationBatch(consumer, file, revision);
                    file.setSessionProperty(LITERAL_VALIDATION, batch);
                }
                // Зарегистрировать все зависимости до завершения любого фонового расчёта.
                for (URI uri : dependencies)
                {
                    IFile target = fileOf(uri);
                    if (target == null)
                        continue;
                    var dependency = new Dependency(uri, target.getModificationStamp());
                    if (!batch.add(dependency))
                        continue;
                    Job job = queuePreparation(dependency, target, batch);
                    if (job != null)
                        jobs.add(job);
                }
            }
        }
        catch (CoreException ignored)
        {
        }
        jobs.forEach(Job::schedule);
    }

    /** Вызывается под PENDING. Планирование новой задачи выполняется после выхода из блокировки. */
    private static Job queuePreparation(Dependency dependency, IFile file, LiteralValidationBatch consumer)
    {
        Set<LiteralValidationBatch> consumers = PENDING.get(dependency);
        if (consumers != null)
        {
            if (consumer != null)
                consumers.add(consumer);
            Global.tempLog("bsl-prepared-model-cache", "event=queue-joined module=" + dependency.uri()
                + " stamp=" + dependency.stamp() + " subscribers=" + consumers.size()
                + " consumer=" + (consumer == null ? null : consumer.consumer));
            return null;
        }
        Set<LiteralValidationBatch> subscribers = new HashSet<>();
        if (consumer != null)
            subscribers.add(consumer);
        PENDING.put(dependency, subscribers);
        URI uri = dependency.uri();
        long queuedAt = System.nanoTime();
        Global.tempLog("bsl-prepared-model-cache", "event=queued module=" + uri + " stamp=" + dependency.stamp()
            + " queueId=" + queuedAt
            + " origin=" + (consumer == null ? "ready-model-request" : "editor-validation")
            + " consumer=" + (consumer == null ? null : consumer.consumer));
        Job job = new Job("Комфорт: подготовка модели модуля")
        {
            @Override public boolean belongsTo(Object family)
            {
                return family == PREPARATION_FAMILY;
            }

            @Override protected IStatus run(IProgressMonitor monitor)
            {
                Global.tempLog("bsl-prepared-model-cache", "event=queue-start module=" + uri
                    + " stamp=" + dependency.stamp() + " queueId=" + queuedAt
                    + " queuedUs=" + (System.nanoTime() - queuedAt) / 1000 + " threadId=" + Thread.currentThread().getId());
                if (monitor.isCanceled() || !preparationsAllowed() || file.getModificationStamp() != dependency.stamp())
                    return Status.CANCEL_STATUS;
                try
                {
                    if (consumer == null && readyEditorResource(openEditorResource(uri)))
                    {
                        boolean hintsOnly;
                        synchronized (PENDING)
                        {
                            hintsOnly = subscribers.isEmpty();
                        }
                        if (hintsOnly)
                        {
                            return EDITOR_MODEL_READY;
                        }
                    }
                    if (monitor.isCanceled() || !preparationsAllowed()
                        || file.getModificationStamp() != dependency.stamp())
                        return Status.CANCEL_STATUS;
                    return Activator.prepareSharedBslModule(uri, file, () -> {
                        if (monitor.isCanceled() || file.getModificationStamp() != dependency.stamp())
                            throw new org.eclipse.core.runtime.OperationCanceledException();
                    }).resource() != null
                        ? Status.OK_STATUS : Status.CANCEL_STATUS;
                }
                catch (RuntimeException | LinkageError error)
                {
                    // Гонка списка адаптеров и отмена расчёта не должны открывать диалог Eclipse.
                    if (isBmPlatformStopped(error)
                        || error instanceof NullPointerException
                        || error instanceof java.util.ConcurrentModificationException
                        || error instanceof org.eclipse.core.runtime.OperationCanceledException)
                        return Status.CANCEL_STATUS;
                    throw error;
                }
            }
        };
        job.addJobChangeListener(new JobChangeAdapter()
        {
            @Override
            public void done(IJobChangeEvent event)
            {
                boolean allowed = preparationsAllowed();
                boolean editorReady = event.getResult() == EDITOR_MODEL_READY;
                boolean ready = allowed && (editorReady || event.getResult().isOK());
                boolean current = allowed && file.getModificationStamp() == dependency.stamp();
                Global.tempLog("bsl-prepared-model-cache", "event=queue-end module=" + uri
                    + " stamp=" + dependency.stamp() + " queueId=" + queuedAt
                    + " elapsedUs=" + (System.nanoTime() - queuedAt) / 1000
                    + " ready=" + ready + " current=" + current + " editor=" + editorReady);
                List<LiteralValidationBatch> rechecks = new ArrayList<>();
                Job sharedPreparation = null;
                synchronized (PENDING)
                {
                    PENDING.remove(dependency);
                    for (LiteralValidationBatch batch : subscribers)
                    {
                        // Проверка могла подписаться после решения использовать только модель редактора.
                        if (editorReady && current)
                        {
                            Job next = queuePreparation(dependency, file, batch);
                            if (next != null)
                                sharedPreparation = next;
                        }
                        else if (batch.complete(dependency, ready && current) && allowed)
                            rechecks.add(batch);
                    }
                }
                if (sharedPreparation != null)
                    sharedPreparation.schedule();
                for (LiteralValidationBatch batch : rechecks)
                {
                    try
                    {
                        var documents = BslQueryResultTypes.openDocuments(batch.consumer);
                        boolean currentRevision = !documents.isEmpty()
                            && batch.revision.equals(stamp(batch.file, documents.get(0)));
                        if (currentRevision)
                            documents.forEach(ContentAssistSessionReloader::restartEditorValidation);
                    }
                    catch (RuntimeException | LinkageError ignored)
                    {
                    }
                }
                if (ready)
                    BslExpectedTypePremiums.hoverReceiverTargetReady(uri);
            }
        });
        job.setRule(SERIAL);
        job.setSystem(true);
        return BackgroundJobsStatusLineHook.showSlowTypeJob(job, uri);
    }

    /** Документ уже открытого редактора модуля или {@code null}. Только UI-поток. */
    static IXtextDocument openDocument(IFile file)
    {
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            for (IWorkbenchPage page : window.getPages())
            {
                for (IEditorReference reference : page.getEditorReferences())
                {
                    IEditorPart part = reference.getEditor(false);
                    BslXtextEditor editor = part != null ? GetRef.getActiveBslEditor(part) : null;
                    if (editor == null || editor.getEditorInput() == null)
                        continue;
                    if (file.equals(editor.getEditorInput().getAdapter(IFile.class)))
                        return editor.getDocument();
                }
            }
        }
        return null;
    }

    /** Модуль открыт в редакторе с несохранёнными правками. UI-поток. */
    static boolean isDirty(IFile file)
    {
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            for (IWorkbenchPage page : window.getPages())
            {
                for (IEditorReference reference : page.getEditorReferences())
                {
                    IEditorPart part = reference.getEditor(false);
                    BslXtextEditor editor = part != null ? GetRef.getActiveBslEditor(part) : null;
                    if (editor != null && editor.getEditorInput() != null
                        && file.equals(editor.getEditorInput().getAdapter(IFile.class)) && editor.isDirty())
                        return true;
                }
            }
        }
        return false;
    }

    /**
     * Штамп состояния модуля: документа открытого редактора ({@code d…}, несохранённые правки),
     * иначе файла ({@code f…}).
     */
    static String stamp(IFile file, IXtextDocument document)
    {
        return BslModuleVersion.editorOrFile(file, document);
    }

    /**
     * Чтение модели модуля вне UI-потока: сначала модель открытого редактора ({@code readOnly}),
     * если она не дала ответа — общая связанная модель. {@code reader} получает ресурс модуля.
     */
    static <T> Read<T> read(URI uri, IFile file, IXtextDocument document,
        Function<Resource, T> reader)
    {
        T value = null;
        if (document != null)
            value = document.readOnly(resource -> reader.apply(resource));
        if (value != null)
            return new Read<>(value, "editor"); //$NON-NLS-1$
        return readPrepared(Activator.prepareBslModule(uri, file, true), reader);
    }

    static <T> Read<T> readFresh(URI uri, IFile file, Function<Resource, T> reader)
    {
        return readPrepared(Activator.rebuildBslModule(uri, file), reader);
    }

    static <T> Read<T> readShared(URI uri, IFile file, Runnable checkCanceled, Function<Resource, T> reader)
    {
        return readPrepared(Activator.prepareSharedBslModule(uri, file, checkCanceled), reader);
    }

    private static <T> Read<T> readPrepared(Activator.PreparedBslModule prepared, Function<Resource, T> reader)
    {
        XtextResource resource = prepared.resource();
        if (resource instanceof BslResource bsl && bsl.getLock() != null)
        {
            synchronized (bsl.getLock())
            {
                return new Read<>(reader.apply(resource), prepared.source());
            }
        }
        return new Read<>(null, prepared.source());
    }
}
