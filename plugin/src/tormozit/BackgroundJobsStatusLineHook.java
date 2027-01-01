package tormozit;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.progress.IProgressConstants;
import org.eclipse.xtext.ui.editor.XtextEditor;
import org.eclipse.xtext.ui.editor.XtextSourceViewer;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.validation.CancelableDiagnostician;

import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.derived.IDerivedDataManager;
import com._1c.g5.v8.derived.computer.DerivedDataComputerMonitorHolder;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com.e1c.g5.v8.dt.check.ICheck;
import com.e1c.g5.v8.dt.check.settings.ICheckSettings;

/**
 * Дополняет текст текущей фоновой задачи в индикаторе строки состояния (тот самый узкий виджет
 * рядом с «1С:Напарник» — {@code org.eclipse.ui.internal.progress.ProgressCanvasViewer}, который
 * сам рисует текст через {@code LabelProvider}, а не через {@code Label}/{@code CLabel}) счётчиком
 * активных задач и процентами остальных: "N. Имя задачи NN%, п1%, п2%". Для редактора BSL
 * показывает имя модуля и прогресс обхода методов и проверок модуля. Внутри проверок,
 * обходящих дерево модуля, учитывает положение в исходном тексте.
 *
 * <p>Подменяем {@code LabelProvider} этого JFace-вьювера на свой обёрточный — тогда вьювер сам
 * вызывает {@link BackgroundJobsLabelProvider#getText} при каждой штатной перерисовке (её вызывает
 * {@code ProgressViewerUpdater} при обновлении штатного прогресса задачи). Изменения счётчика
 * методов запрашивают перерисовку отдельно, объединяя частые обновления.
 */
public class BackgroundJobsStatusLineHook implements IStartup
{
    private static final int RECHECK_MS = 3000;
    private static final int VALIDATION_REDRAW_MS = 150;
    private static final int LINE_SAMPLE_NODES = 32;
    private static final int METHOD_STAGE_TENTHS = 100;
    private static final int PERCENT_TENTHS = 1000;
    private static final int DEPENDENCIES_READY_TENTHS = 900;
    private static final Map<Job, ValidationProgress> VALIDATIONS = new WeakHashMap<>();
    private static final Map<Job, EditorContinuation> EDITOR_CONTINUATIONS = new WeakHashMap<>();
    private static final Map<Job, EditorWaiting> EDITOR_WAITING = new WeakHashMap<>();
    private static final Map<String, NavigatorValidation> NAVIGATOR_VALIDATIONS = new HashMap<>();
    private static final Map<IProgressMonitor, NavigatorValidation> NAVIGATOR_WORKERS = new WeakHashMap<>();
    private static final Map<Job, NativeValidationJob> NATIVE_VALIDATION_JOBS = new WeakHashMap<>();
    private static final Map<IProgressMonitor, NativeModuleRun> NATIVE_MODULE_RUNS = new WeakHashMap<>();
    private static final long SLOW_JOB_DELAY_MS = 2000;
    private static final Map<Job, JobTiming> JOB_TIMINGS = new WeakHashMap<>();
    private static final long LONG_MODULE_NANOS = TimeUnit.MILLISECONDS.toNanos(SLOW_JOB_DELAY_MS);
    private static final int MAX_VISIBLE_JOBS = 10;
    private static final String OUTLINE_JOB =
        "org.eclipse.handly.ui.outline.SourceElementLinkingHelper$LinkToOutlineJob"; //$NON-NLS-1$
    private static final String HIGHLIGHTING_JOB = "calculating highlighting"; //$NON-NLS-1$
    private static final String RECONCILER_JOB = "Xtext Editor Reconciler"; //$NON-NLS-1$
    private static final Map<Job, URI> BACKGROUND_MODULES = new WeakHashMap<>();
    private static final Map<Job, TypePreparationProgress> SYSTEM_JOB_PROGRESS = new HashMap<>();
    private static final Set<TypePreparationProgress> VISIBLE_SYSTEM_JOB_PROGRESS = new HashSet<>();
    private static final Set<TypePreparationProgress> DEFERRED_SYSTEM_JOB_PROGRESS = new LinkedHashSet<>();
    private static boolean systemJobProgressActive;
    private static final String RESTART_LABEL = "перезапуск";
    private static final AtomicBoolean NATIVE_REFRESH_PENDING = new AtomicBoolean();
    private static final AtomicBoolean VALIDATION_REDRAW_PENDING = new AtomicBoolean();

    private static boolean isInstalled = false;
    private static volatile Display statusDisplay;

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() -> install(Display.getDefault()));
    }

    public static void install(Display display)
    {
        if (isInstalled || display == null || display.isDisposed())
            return;
        isInstalled = true;
        statusDisplay = display;
        System.getProperties().put("tormozit.validationPanel.title",
            (BiFunction<String, Job, String>) BackgroundJobsStatusLineHook::panelTitle);
        System.getProperties().put("tormozit.validationPanel.status",
            (BiFunction<String, Job, String>) BackgroundJobsStatusLineHook::panelStatus);
        System.getProperties().put("tormozit.validationPanel.duration",
            (BiFunction<String, Job, String>) BackgroundJobsStatusLineHook::withJobDuration);
        installSystemJobProgress(display);
        new JobDurationRefresh(display).install();
        scheduleRecheck(display);
    }

    static void logEditorValidation(Job job, String phase, String detail)
    {
        Global.tempLog("bsl-editor-validation-progress", "phase=" + phase + " job="
            + Integer.toHexString(System.identityHashCode(job)) + " nanoTime=" + System.nanoTime()
            + " thread=" + Thread.currentThread().getName() + " " + detail);
    }

    static void validationStarted(Job job, URI module)
    {
        if (module == null || module.lastSegment() == null)
            return;
        String moduleName = shortModuleName(module);
        synchronized (VALIDATIONS)
        {
            VALIDATIONS.put(job, new ValidationProgress(moduleName, false));
        }
        logEditorValidation(job, "progress-registered", "module=" + module + " system=" + job.isSystem());
        redrawValidation();
    }

    static Consumer<IStatus> typePreparationStarted(URI module)
    {
        var indicator = new TypePreparationProgress(module, "Проверка", null);
        var progress = new ValidationProgress(shortModuleName(module), false);
        progress.editorModule = module;
        progress.preparingTypes = true;
        synchronized (VALIDATIONS)
        {
            VALIDATIONS.put(indicator, progress);
        }
        logEditorValidation(indicator, "type-preparation-registered", "module=" + module);
        indicator.schedule();
        return indicator::finish;
    }

    /** Добавляет модуль к штатному названию фоновой задачи в панели «Состояния». */
    static Job showSlowTypeJob(Job job, URI module)
    {
        if (module != null)
        {
            synchronized (SYSTEM_JOB_PROGRESS)
            {
                BACKGROUND_MODULES.put(job, module);
            }
        }
        return job;
    }

    /** У XtextDocument URI берётся из поля resource, без чтения модели через tryReadOnly. */
    static URI editorDocumentUri(IXtextDocument document)
    {
        return document instanceof XtextDocument xtext ? xtext.getResourceURI() : null;
    }

    static URI currentEditorJobModule()
    {
        Job job = Job.getJobManager().currentJob();
        if (job == null)
            return null;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = VALIDATIONS.get(job);
            if (progress != null && progress.editorModule != null)
                return progress.editorModule;
        }
        if (BslEditorHighlightingHook.SERVER_CALL_HIGHLIGHTING_JOB.equals(job.getName()))
        {
            synchronized (SYSTEM_JOB_PROGRESS)
            {
                return BACKGROUND_MODULES.get(job);
            }
        }
        return nativeEditorJobModule(job);
    }

    private static String nativeEditorJobTitle(Job job)
    {
        return switch (job.getName())
        {
            case HIGHLIGHTING_JOB -> "Раскраска кода модуля";
            case OUTLINE_JOB -> "Синхронизация структуры модуля с курсором";
            case RECONCILER_JOB -> "Обновление модели модуля в редакторе";
            case "Bsl resolve cross references job" -> "Разрешение перекрёстных ссылок BSL";
            default -> null;
        };
    }

    private static URI nativeEditorJobModule(Job job)
    {
        return switch (job.getName())
        {
            case HIGHLIGHTING_JOB -> {
                Object reconciler = Global.getField(job, "this$0"); //$NON-NLS-1$
                Object viewer = Global.getField(reconciler, "sourceViewer"); //$NON-NLS-1$
                yield viewer instanceof XtextSourceViewer source ? editorDocumentUri(source.getXtextDocument()) : null;
            }
            case OUTLINE_JOB -> {
                // Handly выбирает страницу собственного редактора. Обращаемся к страницам только из UI.
                Object linker = Display.getCurrent() == null ? null : Global.getField(job, "this$0"); //$NON-NLS-1$
                Object editor = Global.invoke(linker, "getTargetEditor"); //$NON-NLS-1$
                yield editor instanceof XtextEditor xtext ? editorDocumentUri(xtext.getDocument()) : null;
            }
            case RECONCILER_JOB -> {
                // Handly хранит viewer, штатный XtextReconciler — editor.
                Object viewer = Global.getField(job, "viewer"); //$NON-NLS-1$
                if (viewer instanceof ITextViewer text && text.getDocument() instanceof IXtextDocument document)
                    yield editorDocumentUri(document);
                Object editor = Global.getField(job, "editor"); //$NON-NLS-1$
                yield editor instanceof XtextEditor xtext ? editorDocumentUri(xtext.getDocument()) : null;
            }
            default -> null;
        };
    }

    static String editorModulePath(URI module)
    {
        String path = module.toPlatformString(true);
        return path == null || module.segmentCount() < 3 ? shortModuleName(module)
            : URI.decode(module.segment(1)) + " · " + qualifiedModuleName(path);
    }

    private static void installSystemJobProgress(Display display)
    {
        var manager = Job.getJobManager();
        synchronized (SYSTEM_JOB_PROGRESS)
        {
            systemJobProgressActive = true;
        }
        var listener = new JobChangeAdapter()
        {
            @Override
            public void running(IJobChangeEvent event)
            {
                Job job = event.getJob();
                synchronized (JOB_TIMINGS)
                {
                    JobTiming source = job instanceof TypePreparationProgress indicator
                        ? JOB_TIMINGS.get(indicator.source) : null;
                    long started = source == null ? System.nanoTime() : source.started();
                    JOB_TIMINGS.put(job, new JobTiming(started, -1));
                }
                trackSystemJob(job);
            }

            @Override
            public void done(IJobChangeEvent event)
            {
                Job finished = event.getJob();
                long ended = System.nanoTime();
                synchronized (JOB_TIMINGS)
                {
                    JOB_TIMINGS.computeIfPresent(finished,
                        (job, timing) -> new JobTiming(timing.started(), ended - timing.started()));
                }
                TypePreparationProgress indicator;
                synchronized (SYSTEM_JOB_PROGRESS)
                {
                    if (finished instanceof TypePreparationProgress progress)
                        VISIBLE_SYSTEM_JOB_PROGRESS.remove(progress);
                    indicator = SYSTEM_JOB_PROGRESS.remove(finished);
                    DEFERRED_SYSTEM_JOB_PROGRESS.remove(indicator);
                }
                if (indicator != null)
                    indicator.finish(event.getResult());
                showDeferredSystemJobs();
            }
        };
        manager.addJobChangeListener(listener);
        for (Job job : manager.find(null))
        {
            synchronized (JOB_TIMINGS)
            {
                if (job.getState() == Job.RUNNING)
                    JOB_TIMINGS.putIfAbsent(job, new JobTiming(System.nanoTime(), -1));
            }
            trackSystemJob(job);
        }

        display.disposeExec(() ->
        {
            manager.removeJobChangeListener(listener);
            synchronized (JOB_TIMINGS)
            {
                JOB_TIMINGS.clear();
            }
            List<TypePreparationProgress> indicators;
            synchronized (SYSTEM_JOB_PROGRESS)
            {
                systemJobProgressActive = false;
                indicators = List.copyOf(SYSTEM_JOB_PROGRESS.values());
                SYSTEM_JOB_PROGRESS.clear();
                VISIBLE_SYSTEM_JOB_PROGRESS.clear();
                DEFERRED_SYSTEM_JOB_PROGRESS.clear();
                BACKGROUND_MODULES.clear();
            }
            indicators.forEach(indicator -> indicator.finish(Status.CANCEL_STATUS));
        });
    }

    private record JobTiming(long started, long elapsedNanos) {}

    private static String withJobDuration(String text, Job job)
    {
        int state = job.getState();
        if (text == null || (state != Job.RUNNING && state != Job.NONE))
            return text;
        JobTiming timing;
        synchronized (JOB_TIMINGS)
        {
            timing = JOB_TIMINGS.get(job);
        }
        if (timing == null)
            return text;
        long nanos = timing.elapsedNanos() < 0 ? System.nanoTime() - timing.started() : timing.elapsedNanos();
        long seconds = TimeUnit.NANOSECONDS.toSeconds(nanos);
        String duration = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        return text.isEmpty() ? duration : duration + " · " + text;
    }

    private static final class JobDurationRefresh implements IWindowListener, IPartListener2, Runnable
    {
        private final Display display;
        private final Set<IWorkbenchWindow> windows = new HashSet<>();
        private final Listener shellVisibility = event -> updateTimer();
        private boolean ticking;

        JobDurationRefresh(Display display)
        {
            this.display = display;
        }

        void install()
        {
            var workbench = PlatformUI.getWorkbench();
            workbench.addWindowListener(this);
            for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
                windowOpened(window);
            display.disposeExec(() ->
            {
                workbench.removeWindowListener(this);
                windows.forEach(this::detachWindow);
                windows.clear();
            });
        }

        @Override public void windowOpened(IWorkbenchWindow window)
        {
            if (!windows.add(window))
                return;
            window.getPartService().addPartListener(this);
            var shell = window.getShell();
            shell.addListener(SWT.Iconify, shellVisibility);
            shell.addListener(SWT.Deiconify, shellVisibility);
            updateTimer();
        }

        @Override public void windowClosed(IWorkbenchWindow window)
        {
            if (windows.remove(window))
                detachWindow(window);
            updateTimer();
        }

        private void detachWindow(IWorkbenchWindow window)
        {
            window.getPartService().removePartListener(this);
            var shell = window.getShell();
            if (shell != null && !shell.isDisposed())
            {
                shell.removeListener(SWT.Iconify, shellVisibility);
                shell.removeListener(SWT.Deiconify, shellVisibility);
            }
        }

        @Override public void windowActivated(IWorkbenchWindow window) { updateTimer(); }
        @Override public void windowDeactivated(IWorkbenchWindow window) {}

        @Override public void partVisible(IWorkbenchPartReference reference)
        {
            if (IProgressConstants.PROGRESS_VIEW_ID.equals(reference.getId()))
                updateTimer();
        }

        @Override public void partHidden(IWorkbenchPartReference reference) { partVisible(reference); }
        @Override public void partClosed(IWorkbenchPartReference reference) { partVisible(reference); }

        private boolean isPanelVisible()
        {
            for (IWorkbenchWindow window : windows)
            {
                var shell = window.getShell();
                if (shell == null || shell.isDisposed() || shell.getMinimized())
                    continue;
                var page = window.getActivePage();
                var reference = page == null ? null : page.findViewReference(IProgressConstants.PROGRESS_VIEW_ID);
                var view = reference == null ? null : reference.getView(false);
                if (view != null && page.isPartVisible(view))
                    return true;
            }
            return false;
        }

        private void updateTimer()
        {
            boolean visible = !isWorkbenchClosing() && isPanelVisible();
            if (visible == ticking)
                return;
            ticking = visible;
            display.timerExec(visible ? 0 : -1, this);
        }

        @Override public void run()
        {
            if (isWorkbenchClosing() || !isPanelVisible())
            {
                ticking = false;
                return;
            }
            Object manager = progressManager();
            Object[] infos = activeJobInfos(manager);
            if (infos != null)
                for (Object info : infos)
                    if (Global.invoke(info, "getJob") instanceof Job job && job.getState() == Job.RUNNING)
                        Global.invoke(manager, "refreshJobInfo", info);
            display.timerExec(1000, this);
        }
    }

    private static void trackSystemJob(Job job)
    {
        if (!job.isSystem())
            return;
        synchronized (SYSTEM_JOB_PROGRESS)
        {
            if (!systemJobProgressActive || job.getState() != Job.RUNNING || SYSTEM_JOB_PROGRESS.containsKey(job))
                return;
            URI module = BACKGROUND_MODULES.get(job);
            String editorTitle = nativeEditorJobTitle(job);
            String name = editorTitle == null ? job.getName() : editorTitle;
            if (name.isBlank())
                name = "Фоновая задача EDT";
            String title = BslEditorHighlightingHook.SERVER_CALL_HIGHLIGHTING_JOB.equals(name) ? withEditor(name, module)
                : module == null ? name : name + " · " + shortModuleName(module);
            var indicator = new TypePreparationProgress(module, title, job);
            SYSTEM_JOB_PROGRESS.put(job, indicator);
            indicator.schedule(SLOW_JOB_DELAY_MS);
        }
    }

    private static boolean admitSystemJobIndicator(TypePreparationProgress indicator)
    {
        synchronized (SYSTEM_JOB_PROGRESS)
        {
            if (SYSTEM_JOB_PROGRESS.get(indicator.source) != indicator)
                return false;
            if (visibleJobCount() >= MAX_VISIBLE_JOBS)
            {
                DEFERRED_SYSTEM_JOB_PROGRESS.add(indicator);
                return false;
            }
            VISIBLE_SYSTEM_JOB_PROGRESS.add(indicator);
            return true;
        }
    }

    private static void showDeferredSystemJobs()
    {
        synchronized (SYSTEM_JOB_PROGRESS)
        {
            if (DEFERRED_SYSTEM_JOB_PROGRESS.isEmpty())
                return;
            int available = MAX_VISIBLE_JOBS - visibleJobCount();
            var deferred = DEFERRED_SYSTEM_JOB_PROGRESS.iterator();
            while (available > 0 && deferred.hasNext())
            {
                var indicator = deferred.next();
                if (indicator.getState() == Job.NONE)
                {
                    deferred.remove();
                    indicator.schedule();
                    available--;
                }
            }
        }
    }

    /** Под блокировкой SYSTEM_JOB_PROGRESS. Ожидающие допуска индикаторы ещё не считаются видимыми. */
    private static int visibleJobCount()
    {
        int count = VISIBLE_SYSTEM_JOB_PROGRESS.size();
        for (Job job : Job.getJobManager().find(null))
            if (job.getState() == Job.RUNNING && !job.isSystem()
                && !(job instanceof TypePreparationProgress progress && progress.source != null))
                count++;
        return count;
    }

    /** Видимая строка прогресса для работы, которую выполняет другое задание. */
    private static final class TypePreparationProgress extends Job
    {
        private final URI module;
        private final Job source;
        private final long started = System.nanoTime();
        private IProgressMonitor progress;
        private IStatus result;

        TypePreparationProgress(URI module, String title, Job source)
        {
            super(title);
            this.module = module;
            this.source = source;
            setPriority(Job.SHORT);
        }

        @Override protected synchronized IStatus run(IProgressMonitor monitor)
        {
            if (result != null)
                return result;
            if (source != null && (!source.isSystem() || source.getState() != Job.RUNNING
                || !admitSystemJobIndicator(this)))
                return Status.CANCEL_STATUS;
            progress = monitor;
            monitor.beginTask(getName(), IProgressMonitor.UNKNOWN);
            logEditorValidation(this, "type-preparation-visible-job", "name=" + getName() + " module=" + module);
            redrawValidation();
            return ASYNC_FINISH;
        }

        void finish(IStatus status)
        {
            IProgressMonitor monitor;
            synchronized (this)
            {
                if (result != null)
                    return;
                result = status;
                monitor = progress;
                progress = null;
            }
            logEditorValidation(this, "type-preparation-finished", "module=" + module + " ok=" + status.isOK()
                + " elapsedMs=" + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            validationFinished(this);
            if (monitor == null)
                cancel();
            else
            {
                monitor.done();
                done(status);
            }
        }

        @Override protected void canceling()
        {
            finish(Status.CANCEL_STATUS);
        }
    }

    private enum EditorStage { FIRST, WAITING, FINAL, COMPLETE }

    private record EditorContinuation(URI module, long documentStamp) {}

    private static final class EditorWaiting
    {
        final Job indicator;
        final EditorContinuation revision;
        final Consumer<IStatus> finish;
        int shownTenths = DEPENDENCIES_READY_TENTHS;

        EditorWaiting(Job indicator, EditorContinuation revision, Consumer<IStatus> finish)
        {
            this.indicator = indicator;
            this.revision = revision;
            this.finish = finish;
        }
    }

    static void editorValidationStarted(Job job, URI module, long documentStamp)
    {
        EditorStage stage;
        EditorWaiting obsolete = null;
        synchronized (VALIDATIONS)
        {
            var revision = new EditorContinuation(module, documentStamp);
            var waiting = EDITOR_WAITING.get(job);
            if (waiting != null && !waiting.revision.equals(revision))
            {
                obsolete = EDITOR_WAITING.remove(job);
                waiting = null;
            }
            if (revision.equals(EDITOR_CONTINUATIONS.get(job)))
                stage = EditorStage.FINAL;
            else
            {
                EDITOR_CONTINUATIONS.remove(job);
                stage = waiting == null ? EditorStage.FIRST : EditorStage.WAITING;
            }
            var progress = new ValidationProgress(shortModuleName(module), false);
            progress.editorModule = module;
            progress.editorStage = stage;
            progress.editorWaiting = waiting;
            VALIDATIONS.put(job, progress);
        }
        if (obsolete != null)
            obsolete.finish.accept(Status.CANCEL_STATUS);
        logEditorValidation(job, "progress-registered", "module=" + module + " stage=" + stage);
        redrawValidation();
    }

    static void editorValidationWaiting(Job indicator, Job editor, URI module, long documentStamp, Consumer<IStatus> finish)
    {
        var waiting = new EditorWaiting(indicator, new EditorContinuation(module, documentStamp), finish);
        var editorRef = new WeakReference<>(editor);
        EditorWaiting previous;
        synchronized (VALIDATIONS)
        {
            var progress = new ValidationProgress(shortModuleName(module), false);
            progress.editorModule = module;
            progress.editorStage = EditorStage.WAITING;
            progress.editorJob = editorRef;
            progress.editorWaiting = waiting;
            VALIDATIONS.put(indicator, progress);
            previous = editor == null ? null : EDITOR_WAITING.put(editor, waiting);
            if (previous != null && previous.revision.equals(waiting.revision))
                waiting.shownTenths = previous.shownTenths;
            var active = VALIDATIONS.get(editor);
            if (active != null)
                active.editorWaiting = waiting;
        }
        if (previous != null)
            previous.finish.accept(Status.CANCEL_STATUS);
        indicator.addJobChangeListener(new JobChangeAdapter()
        {
            @Override public void done(IJobChangeEvent event)
            {
                indicator.removeJobChangeListener(this);
                synchronized (VALIDATIONS)
                {
                    EDITOR_WAITING.remove(editorRef.get(), waiting);
                }
                validationFinished(indicator);
            }
        });
        logEditorValidation(indicator, "progress-registered", "module=" + module + " stage=WAITING");
        redrawValidation();
    }

    static void editorValidationReady(Job editor, URI module, long documentStamp)
    {
        if (editor == null)
            return;
        synchronized (VALIDATIONS)
        {
            EDITOR_CONTINUATIONS.put(editor, new EditorContinuation(module, documentStamp));
        }
    }

    static void editorValidationCompleted(Job editor)
    {
        EditorWaiting waiting;
        synchronized (VALIDATIONS)
        {
            var progress = VALIDATIONS.get(editor);
            if (progress == null || progress.editorStage == null || progress.editorStage == EditorStage.WAITING)
                return;
            progress.editorStage = EditorStage.COMPLETE;
            EDITOR_CONTINUATIONS.remove(editor);
            waiting = EDITOR_WAITING.remove(editor);
        }
        if (waiting != null)
            waiting.finish.accept(Status.OK_STATUS);
        redrawValidation();
    }

    static void editorValidationClosed(Job editor)
    {
        EditorWaiting waiting;
        synchronized (VALIDATIONS)
        {
            EDITOR_CONTINUATIONS.remove(editor);
            waiting = EDITOR_WAITING.remove(editor);
        }
        if (waiting != null)
            waiting.finish.accept(Status.CANCEL_STATUS);
    }

    static void editorValidationDeferred(Job editor)
    {
        setEditorStage(editor, EditorStage.WAITING);
    }

    private static void setEditorStage(Job editor, EditorStage stage)
    {
        synchronized (VALIDATIONS)
        {
            var progress = VALIDATIONS.get(editor);
            if (progress == null || progress.editorStage == null)
                return;
            progress.editorStage = stage;
        }
        redrawValidation();
    }

    static String shortModuleName(URI module)
    {
        String fileName = module.trimFileExtension().lastSegment();
        // В проекте Module.bsl и ObjectModule.bsl лежат в каталоге объекта, Module.bsl формы — в каталоге формы.
        String name = module.isPlatformResource() && module.segmentCount() >= 6 && fileName.endsWith("Module")
            ? module.segment(module.segmentCount() - 2) : fileName;
        return URI.decode(name);
    }

    static void validationPlan(Module module, Map<?, ?> context, List<?> blocks, int completedMethods)
    {
        Job job = Job.getJobManager().currentJob();
        boolean nativeModule;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationForInput(job, module);
            if (progress == null)
                return;
            progress.pending.clear();
            for (Object block : blocks)
            {
                if (block instanceof Method method)
                    progress.pending.add(method);
            }
            progress.context = new WeakReference<>(context);
            progress.total = progress.pending.size() + completedMethods;
            progress.completed = completedMethods;
            if (!progress.navigator && !progress.nativeModule)
                logEditorValidation(job, "method-plan", "methods=" + progress.total + " completed=" + completedMethods);
            nativeModule = progress.nativeModule;
            if (progress.navigator)
                progress.module = new WeakReference<>(module);
        }
        if (!nativeModule)
            redrawValidation();
    }

    static void validationMethodDone(Map<?, ?> context, Method method)
    {
        if (context.get(CancelableDiagnostician.CANCEL_INDICATOR) instanceof CancelIndicator cancel
            && cancel.isCanceled())
            return;
        boolean percentChanged;
        synchronized (VALIDATIONS)
        {
            NativeModuleRun nativeRun = nativeModuleRun();
            NavigatorValidation navigator = navigatorWorker();
            ValidationProgress running = navigator != null ? navigator.progress : nativeRun == null ? null : nativeRun.progress();
            if (running != null && running.context != null && running.context.get() == context)
                percentChanged = running.methodDone(method) && !running.nativeModule;
            else
            {
                percentChanged = false;
                for (ValidationProgress progress : VALIDATIONS.values())
                {
                    if (progress.navigator || progress.context == null || progress.context.get() != context)
                        continue;
                    percentChanged = progress.methodDone(method);
                    break;
                }
            }
        }
        if (percentChanged)
            redrawValidation();
    }

    static void validationFinished(Job job)
    {
        ValidationProgress progress;
        synchronized (VALIDATIONS)
        {
            progress = VALIDATIONS.remove(job);
        }
        if (progress == null)
            return;
        redrawValidation();
    }

    static void validationModuleChecksStarted(Job job, Module module)
    {
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationForInput(job, module);
            if (progress == null)
                return;
            progress.module = new WeakReference<>(module);
            progress.checkingModule = true;
            if (progress.nativeModule)
                return;
        }
        redrawValidation();
    }

    static void validationChecksPlanned(Module module, int checkCount)
    {
        Job job = Job.getJobManager().currentJob();
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationFor(job, module);
            if (progress == null)
                return;
            progress.checkCount = checkCount;
            progress.checkIndex = -1;
            progress.checkFraction = 0;
            if (progress.nativeModule)
                return;
        }
        redrawValidation();
    }

    static void validationNextCheck(Module module)
    {
        Job job = Job.getJobManager().currentJob();
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationFor(job, module);
            if (progress == null)
                return;
            progress.checkIndex++;
            progress.checkFraction = 0;
            progress.checkId = null;
            progress.checkTitle = null;
            if (progress.nativeModule)
                return;
        }
        redrawValidation();
    }

    static void validationCheckChanged(Module module, ICheck<?> check, ICheckSettings settings, boolean entering)
    {
        boolean titleChanged;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationFor(Job.getJobManager().currentJob(), module);
            if (progress == null || progress.checkIndex < 0)
                return;
            progress.checkId = entering ? check.getCheckId() : null;
            progress.walksStarted = 0;
            if (progress.nativeModule)
                return;
            String title = entering && settings != null ? settings.getTitle() : null;
            titleChanged = !java.util.Objects.equals(progress.checkTitle, title);
            progress.checkTitle = title;
        }
        if (titleChanged)
            redrawValidation();
    }

    /** Вызывается под блокировкой VALIDATIONS. */
    private static ValidationProgress validationFor(Job job, Module module)
    {
        ValidationProgress progress = VALIDATIONS.get(job);
        if (progress == null || progress.navigator)
        {
            NavigatorValidation navigator = navigatorWorker();
            NativeModuleRun nativeRun = nativeModuleRun();
            progress = navigator != null ? navigator.progress : nativeRun == null ? null : nativeRun.progress();
        }
        return progress != null && progress.module != null && progress.module.get() == module ? progress : null;
    }

    /** При первом обходе модель ещё не привязана к индикатору задачи производных данных. */
    private static ValidationProgress validationForInput(Job job, Module module)
    {
        ValidationProgress progress = VALIDATIONS.get(job);
        if (progress != null && !progress.navigator)
            return progress;
        NavigatorValidation navigator = navigatorWorker();
        NativeModuleRun nativeRun = nativeModuleRun();
        var resource = navigator == null && nativeRun == null ? null : module.eResource();
        URI uri = resource == null ? null : resource.getURI();
        if (uri == null)
            return null;
        String path = uri.toPlatformString(false);
        if (navigator != null && navigator.path.equals(path))
            return navigator.progress;
        return nativeRun != null && nativeRun.path().equals(path) ? nativeRun.progress() : null;
    }

    private static NavigatorValidation navigatorWorker()
    {
        return NAVIGATOR_WORKERS.isEmpty() ? null
            : NAVIGATOR_WORKERS.get(DerivedDataComputerMonitorHolder.getCurrentMonitor());
    }

    static void navigatorWorkerStarted(String path, IProgressMonitor monitor)
    {
        IProgressMonitor currentMonitor;
        synchronized (VALIDATIONS)
        {
            NavigatorValidation navigator = NAVIGATOR_VALIDATIONS.get(path);
            if (navigator == null || navigator.progress.navigatorDone)
                return;
            currentMonitor = DerivedDataComputerMonitorHolder.getCurrentMonitor();
            if (monitor == currentMonitor)
            {
                NAVIGATOR_WORKERS.values().removeIf(previous -> previous == navigator);
                NAVIGATOR_WORKERS.put(monitor, navigator);
                navigator.progress.reset();
            }
        }
        if (monitor == currentMonitor)
            redrawValidation();
    }

    static void navigatorWorkerFinished(String path, IProgressMonitor monitor)
    {
        boolean canceled = monitor.isCanceled();
        synchronized (VALIDATIONS)
        {
            NavigatorValidation navigator = NAVIGATOR_WORKERS.get(monitor);
            if (navigator == null || !navigator.path.equals(path))
                return;
            NAVIGATOR_WORKERS.remove(monitor);
            navigator.progress.navigatorDone = !canceled && navigator.progress.module != null;
            if (canceled)
            {
                navigator.progress.reset();
                navigator.progress.navigatorRetry = true;
            }
        }
        redrawValidation();
    }

    static final class NavigatorValidation implements AutoCloseable
    {
        private final String path;
        private final WeakReference<IDerivedDataManager> manager;
        private final ValidationProgress progress;
        private boolean waiting;

        NavigatorValidation(URI module, IDerivedDataManager manager)
        {
            path = module.toPlatformString(false);
            this.manager = new WeakReference<>(manager);
            progress = new ValidationProgress(shortModuleName(module), true);
        }

        void queued()
        {
            synchronized (VALIDATIONS)
            {
                NAVIGATOR_VALIDATIONS.put(path, this);
            }
        }

        void schedule(Job job)
        {
            boolean attached;
            synchronized (VALIDATIONS)
            {
                attached = NAVIGATOR_VALIDATIONS.get(path) == this;
                if (attached)
                {
                    waiting = true;
                    VALIDATIONS.put(job, progress);
                }
            }
            if (attached)
            {
                job.addJobChangeListener(new JobChangeAdapter()
                {
                    @Override
                    public void done(IJobChangeEvent event)
                    {
                        job.removeJobChangeListener(this);
                        finish(job);
                    }
                });
            }
            try
            {
                job.schedule();
            }
            catch (RuntimeException | Error failure)
            {
                finish(job);
                throw failure;
            }
        }

        boolean isWaiting()
        {
            synchronized (VALIDATIONS)
            {
                return waiting;
            }
        }

        private void finish(Job job)
        {
            synchronized (VALIDATIONS)
            {
                waiting = false;
                unregister();
                VALIDATIONS.remove(job, progress);
            }
            redrawValidation();
        }

        @Override
        public void close()
        {
            synchronized (VALIDATIONS)
            {
                if (!waiting)
                    unregister();
            }
        }

        private void unregister()
        {
            NAVIGATOR_VALIDATIONS.remove(path, this);
            NAVIGATOR_WORKERS.values().removeIf(worker -> worker == this);
        }
    }

    static void registerNativeValidationJob(Job job, IDerivedDataManager manager)
    {
        Object model = Global.getField(manager, "model");
        synchronized (VALIDATIONS)
        {
            NATIVE_VALIDATION_JOBS.put(job,
                new NativeValidationJob(new WeakReference<>(manager), new WeakReference<>(model), new HashMap<>()));
        }
    }

    private record NativeValidationJob(WeakReference<IDerivedDataManager> manager, WeakReference<Object> model,
        Map<String, NativeModuleAge> retries) {}

    private record NativeModuleAge(long firstStarted, boolean alreadyLong) {}

    private record NativeModuleRun(String path, IBmModel model, long started, NativeModuleAge age,
        ValidationProgress progress, boolean rescheduled)
    {
        boolean isLong(long now)
        {
            return age.alreadyLong() || now - started >= LONG_MODULE_NANOS;
        }
    }

    private record NativeModuleStatus(String path, long firstStarted, String suffix) {}

    private static NativeModuleRun nativeModuleRun()
    {
        return NATIVE_MODULE_RUNS.isEmpty() ? null
            : NATIVE_MODULE_RUNS.get(DerivedDataComputerMonitorHolder.getCurrentMonitor());
    }

    static Map<IProgressMonitor, String> runningNativeModulePaths(Collection<IProgressMonitor> monitors)
    {
        Map<IProgressMonitor, String> paths = new HashMap<>();
        synchronized (VALIDATIONS)
        {
            for (IProgressMonitor monitor : monitors)
            {
                NativeModuleRun run = NATIVE_MODULE_RUNS.get(monitor);
                if (run != null)
                    paths.put(monitor, run.path());
            }
        }
        return paths;
    }

    static void nativeModuleStarted(String path, IBmModel model, IProgressMonitor monitor)
    {
        synchronized (VALIDATIONS)
        {
            long started = System.nanoTime();
            long firstStarted = started;
            boolean alreadyLong = false;
            for (var entry : NATIVE_VALIDATION_JOBS.entrySet())
            {
                NativeValidationJob job = entry.getValue();
                if (job.model().get() != model || entry.getKey().getState() != Job.RUNNING)
                    continue;
                NativeModuleAge previous = job.retries().remove(path);
                if (previous != null)
                {
                    firstStarted = Math.min(firstStarted, previous.firstStarted());
                    alreadyLong |= previous.alreadyLong();
                }
            }
            NavigatorValidation navigator = NAVIGATOR_WORKERS.get(monitor);
            ValidationProgress progress = navigator == null ? new ValidationProgress(path, true, true) : navigator.progress;
            NATIVE_MODULE_RUNS.put(monitor,
                new NativeModuleRun(path, model, started, new NativeModuleAge(firstStarted, alreadyLong), progress, false));
        }
        scheduleNativeRefresh();
    }

    static void nativeModuleRescheduled(IProgressMonitor monitor)
    {
        synchronized (VALIDATIONS)
        {
            NativeModuleRun run = NATIVE_MODULE_RUNS.get(monitor);
            if (run != null && !run.rescheduled())
                NATIVE_MODULE_RUNS.put(monitor,
                    new NativeModuleRun(run.path(), run.model(), run.started(), run.age(), run.progress(), true));
        }
    }

    static void nativeModuleFinished(IProgressMonitor monitor)
    {
        NativeModuleRun run;
        long finished = System.nanoTime();
        boolean longRun;
        boolean canceled;
        synchronized (VALIDATIONS)
        {
            run = NATIVE_MODULE_RUNS.remove(monitor);
            if (run == null)
                return;
            longRun = run.isLong(finished);
            canceled = monitor.isCanceled();
            if (run.rescheduled() && canceled)
                for (var entry : NATIVE_VALIDATION_JOBS.entrySet())
                {
                    NativeValidationJob job = entry.getValue();
                    if (job.model().get() == run.model() && entry.getKey().getState() == Job.RUNNING)
                        job.retries().put(run.path(), new NativeModuleAge(run.age().firstStarted(), longRun));
                }
        }
        if (longRun)
            redrawValidation();
    }

    private static void scheduleNativeRefresh()
    {
        Display display = statusDisplay;
        if (display == null || display.isDisposed() || !NATIVE_REFRESH_PENDING.compareAndSet(false, true))
            return;
        try
        {
            display.asyncExec(() -> display.timerExec(500, () ->
            {
                NATIVE_REFRESH_PENDING.set(false);
                boolean longRunning;
                synchronized (VALIDATIONS)
                {
                    if (NATIVE_MODULE_RUNS.isEmpty())
                        return;
                    long now = System.nanoTime();
                    longRunning = NATIVE_MODULE_RUNS.values().stream()
                        .anyMatch(run -> run.isLong(now));
                }
                if (longRunning)
                    refreshValidationPanel();
                scheduleNativeRefresh();
            }));
        }
        catch (SWTException ignored)
        {
            NATIVE_REFRESH_PENDING.set(false);
        }
    }

    private static String panelStatus(String status, Job job)
    {
        if (status == null || job.getState() != Job.RUNNING)
            return status;
        synchronized (VALIDATIONS)
        {
            NativeValidationJob nativeJob = NATIVE_VALIDATION_JOBS.get(job);
            Object model = nativeJob == null ? null : nativeJob.model().get();
            if (model == null)
                return status;
            long now = System.nanoTime();
            List<NativeModuleStatus> modules = new ArrayList<>();
            for (NativeModuleRun run : NATIVE_MODULE_RUNS.values())
            {
                if (run.model() != model || !run.isLong(now))
                    continue;
                int tenths = run.progress().percentTenths();
                String suffix = tenths >= 0 ? " " + tenths / 10 + "%" : "";
                modules.add(new NativeModuleStatus(run.path(), run.age().firstStarted(), suffix));
            }
            nativeJob.retries().forEach((path, age) ->
            {
                if (age.alreadyLong())
                    modules.add(new NativeModuleStatus(path, age.firstStarted(), " (" + RESTART_LABEL + ")"));
            });
            if (modules.isEmpty())
                return status;
            modules.sort(Comparator.comparingLong(NativeModuleStatus::firstStarted).thenComparing(NativeModuleStatus::path));
            StringBuilder result = new StringBuilder(status.stripTrailing());
            if (!result.isEmpty())
                result.append(result.charAt(result.length() - 1) == '.' ? " " : ". ");
            result.append("Текущие долгие: ");
            var names = new java.util.StringJoiner(", ");
            for (NativeModuleStatus module : modules)
                names.add(qualifiedModuleName(module.path()) + module.suffix());
            return result.append(names).toString();
        }
    }

    private static String qualifiedModuleName(String path)
    {
        int src = path.indexOf("/src/", 1);
        String[] parts = path.substring(src < 0 ? 0 : src + "/src/".length()).split("/");
        String file = parts[parts.length - 1];
        String module = MdTypeMapping.bslFilenameToModuleRu(file);
        if (module == null)
            module = file.endsWith(".bsl") ? file.substring(0, file.length() - 4) : file;
        StringBuilder name = new StringBuilder();
        for (int i = 0; i + 1 < parts.length - 1; i += 2)
        {
            String type = MdTypeMapping.anyToRu(parts[i]);
            if (type == null)
                break;
            if (!name.isEmpty())
                name.append('.');
            name.append(type).append('.').append(parts[i + 1]);
        }
        if (name.isEmpty())
            return module;
        if (!"CommonModules".equals(parts[0]) || !"Module.bsl".equals(file))
            name.append('.').append(module);
        return name.toString();
    }

    private static String panelTitle(String title, Job job)
    {
        if (job.getState() != Job.RUNNING)
            return title;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = panelProgress(job);
            if (progress != null)
            {
                String activeCheck = progress.checkTitle == null || progress.checkTitle.isBlank()
                    ? "" : " · " + progress.checkTitle;
                String suffix = progress.suffix();
                if (progress.editorModule != null)
                    return replaceJobTitle(title, job.getName(),
                        withEditor("Проверка кода", progress.editorModule) + suffix + activeCheck);
                if (job.getName().equals(title))
                    return title + " · " + progress.moduleName + suffix + (suffix.endsWith("%") ? activeCheck : "");
            }
        }
        if (job instanceof TypePreparationProgress indicator && indicator.source != null)
        {
            if (nativeEditorJobTitle(indicator.source) != null)
                return replaceJobTitle(title, job.getName(),
                    withEditor(job.getName(), nativeEditorJobModule(indicator.source)));
            return title;
        }
        String caption = nativeEditorJobTitle(job);
        return caption == null ? title
            : replaceJobTitle(title, job.getName(), withEditor(caption, nativeEditorJobModule(job)));
    }

    private static String withEditor(String title, URI module)
    {
        return module == null ? title : title + " · редактор " + editorModulePath(module);
    }

    private static String replaceJobTitle(String title, String oldName, String caption)
    {
        int start = title.indexOf(oldName);
        return start < 0 ? title : title.substring(0, start) + caption + title.substring(start + oldName.length());
    }

    /** Вызывается под блокировкой VALIDATIONS. */
    private static ValidationProgress panelProgress(Job job)
    {
        ValidationProgress progress = VALIDATIONS.get(job);
        if (progress != null)
            return progress;
        NativeValidationJob nativeJob = NATIVE_VALIDATION_JOBS.get(job);
        IDerivedDataManager manager = nativeJob == null ? null : nativeJob.manager().get();
        if (manager != null)
        {
            for (NavigatorValidation navigator : NAVIGATOR_VALIDATIONS.values())
            {
                if (navigator.manager.get() == manager && !navigator.progress.navigatorDone)
                    return navigator.progress;
            }
        }
        return null;
    }

    static TreeIterator<EObject> trackValidationContents(Module module, TreeIterator<EObject> contents)
    {
        Job job = Job.getJobManager().currentJob();
        ValidationProgress progress;
        String checkId;
        int pass;
        int passes;
        synchronized (VALIDATIONS)
        {
            progress = validationFor(job, module);
            if (progress == null || progress.checkCount == 0 || progress.checkId == null)
                return contents;
            checkId = progress.checkId;
            // Проверка типов выполняет два обхода: штатные правила и отдельная проверка вызовов и присваиваний.
            passes = ComfortCheckIds.BSL_VALUE_TYPE.equals(checkId) ? 2 : 1;
            pass = progress.walksStarted++;
        }
        var parse = module.eResource() instanceof XtextResource resource ? resource.getParseResult() : null;
        var root = parse == null ? null : parse.getRootNode();
        int lastLine = root == null ? 0 : root.getEndLine();
        return lastLine > 0 && pass < passes
            ? new ValidationWalk(contents, progress, pass, passes, lastLine)
            : contents;
    }

    private static void redrawValidation()
    {
        Display display = statusDisplay;
        if (display == null || display.isDisposed() || !VALIDATION_REDRAW_PENDING.compareAndSet(false, true))
            return;
        try
        {
            display.asyncExec(() -> display.timerExec(VALIDATION_REDRAW_MS, () ->
            {
                VALIDATION_REDRAW_PENDING.set(false);
                Object viewer = findActiveProgressCanvasViewer();
                Control control = Global.invoke(viewer, "getControl") instanceof Control found ? found : null;
                boolean canRedraw = control != null && !control.isDisposed();
                if (canRedraw)
                    control.redraw();
                refreshValidationPanel(canRedraw);
            }));
        }
        catch (SWTException ignored)
        {
            VALIDATION_REDRAW_PENDING.set(false);
        }
    }

    private static void refreshValidationPanel()
    {
        refreshValidationPanel(null);
    }

    private static void refreshValidationPanel(Boolean canRedraw)
    {
        Object manager = progressManager();
        Object[] infos = activeJobInfos(manager);
        Set<Job> editorJobs = new HashSet<>();
        if (canRedraw != null)
        {
            synchronized (VALIDATIONS)
            {
                VALIDATIONS.forEach((job, progress) ->
                {
                    if (job != null && !progress.navigator && !progress.nativeModule)
                        editorJobs.add(job);
                });
            }
        }
        if (infos == null)
        {
            editorJobs.forEach(job -> logEditorValidation(job, "ui-refresh",
                "viewer=" + canRedraw + " jobInfos=unavailable"));
            return;
        }
        for (Object info : infos)
        {
            if (!(Global.invoke(info, "getJob") instanceof Job job))
                continue;
            if (editorJobs.remove(job))
                logEditorValidation(job, "ui-refresh", "viewer=" + canRedraw + " inJobInfos=true");
            boolean refresh;
            synchronized (VALIDATIONS)
            {
                refresh = VALIDATIONS.containsKey(job) || NATIVE_VALIDATION_JOBS.containsKey(job);
            }
            if (refresh)
                Global.invoke(manager, "refreshJobInfo", info); //$NON-NLS-1$
        }
        editorJobs.forEach(job -> logEditorValidation(job, "ui-refresh",
            "viewer=" + canRedraw + " inJobInfos=false"));
    }

    private static final class ValidationProgress
    {
        final String moduleName;
        final boolean navigator;
        final boolean nativeModule;
        final Set<Method> pending = Collections.newSetFromMap(new WeakHashMap<>());
        WeakReference<Map<?, ?>> context;
        int total;
        int completed;
        WeakReference<Module> module;
        int checkCount;
        int checkIndex = -1;
        int checkFraction;
        String checkId;
        String checkTitle;
        URI editorModule;
        int walksStarted;
        boolean checkingModule;
        boolean preparingTypes;
        boolean navigatorDone;
        boolean navigatorRetry;
        EditorStage editorStage;
        WeakReference<Job> editorJob;
        EditorWaiting editorWaiting;

        ValidationProgress(String moduleName, boolean navigator)
        {
            this(moduleName, navigator, false);
        }

        ValidationProgress(String moduleName, boolean navigator, boolean nativeModule)
        {
            this.moduleName = moduleName;
            this.navigator = navigator;
            this.nativeModule = nativeModule;
        }

        void reset()
        {
            pending.clear();
            context = null;
            module = null;
            total = 0;
            completed = 0;
            checkCount = 0;
            checkIndex = -1;
            checkFraction = 0;
            checkId = null;
            checkTitle = null;
            walksStarted = 0;
            checkingModule = false;
        }

        boolean methodDone(Method method)
        {
            if (!pending.remove(method))
                return false;
            int previous = percentTenths();
            completed++;
            return percentTenths() != previous;
        }

        int percentTenths()
        {
            if (!checkingModule)
                return total == 0 ? -1 : (int)(METHOD_STAGE_TENTHS * (long)completed / total);
            if (checkCount == 0 || checkIndex < 0)
                return METHOD_STAGE_TENTHS;
            long completedChecks = checkIndex * (long)PERCENT_TENTHS + checkFraction;
            long moduleTenths = (PERCENT_TENTHS - METHOD_STAGE_TENTHS) * completedChecks
                / (checkCount * (long)PERCENT_TENTHS);
            return (int)Math.min(PERCENT_TENTHS - 1, METHOD_STAGE_TENTHS + moduleTenths);
        }

        String suffix()
        {
            if (preparingTypes)
                return " · расчёт типов";
            if (navigatorDone)
                return " · готово";
            int tenths = displayedPercentTenths();
            if (navigatorRetry && tenths < 10)
                return " · " + RESTART_LABEL;
            if (tenths < 0)
                return "";
            return " " + (tenths / 10) + "%";
        }

        private int displayedPercentTenths()
        {
            int tenths = percentTenths();
            if (editorStage == null)
                return tenths;
            int displayed = switch (editorStage)
            {
                case FIRST -> Math.max(tenths, 0) * DEPENDENCIES_READY_TENTHS / PERCENT_TENTHS;
                case WAITING -> DEPENDENCIES_READY_TENTHS;
                case FINAL -> DEPENDENCIES_READY_TENTHS
                    + Math.max(tenths, 0) * (PERCENT_TENTHS - DEPENDENCIES_READY_TENTHS) / PERCENT_TENTHS;
                case COMPLETE -> PERCENT_TENTHS;
            };
            if (editorWaiting == null || editorStage == EditorStage.FIRST)
                return displayed;
            editorWaiting.shownTenths = Math.max(displayed, editorWaiting.shownTenths);
            return editorWaiting.shownTenths;
        }
    }

    /** Отмечает уже обработанную строку при переходе к следующему элементу дерева. */
    private static final class ValidationWalk implements TreeIterator<EObject>
    {
        private final TreeIterator<EObject> source;
        private final ValidationProgress progress;
        private final int pass;
        private final int passes;
        private final int lastLine;
        private EObject previous;
        private int visited;
        private boolean ended;

        ValidationWalk(TreeIterator<EObject> source, ValidationProgress progress, int pass, int passes, int lastLine)
        {
            this.source = source;
            this.progress = progress;
            this.pass = pass;
            this.passes = passes;
            this.lastLine = lastLine;
        }

        @Override public boolean hasNext()
        {
            boolean more = source.hasNext();
            if (!more && !ended)
            {
                ended = true;
                previous = null;
                update(lastLine);
            }
            return more;
        }

        @Override public EObject next()
        {
            if (previous != null && (visited - 1) % LINE_SAMPLE_NODES == 0)
            {
                var node = NodeModelUtils.getNode(previous);
                if (node != null)
                    update(node.getStartLine() - 1);
            }
            previous = source.next();
            visited++;
            return previous;
        }

        @Override public void prune()
        {
            source.prune();
        }

        @Override public void remove()
        {
            source.remove();
        }

        private void update(int lines)
        {
            long lineFraction = PERCENT_TENTHS * (long)Math.max(0, Math.min(lastLine, lines)) / lastLine;
            int fraction = (int)((pass * PERCENT_TENTHS + lineFraction) / passes);
            boolean changed;
            synchronized (VALIDATIONS)
            {
                int previousPercent = progress.percentTenths();
                progress.checkFraction = Math.max(progress.checkFraction, fraction);
                changed = progress.percentTenths() != previousPercent;
            }
            if (changed && !progress.nativeModule)
                redrawValidation();
        }
    }

    /**
     * Периодически (не часто — это лишь подстраховка) проверяет, что LabelProvider вьювера всё ещё
     * наш обёрточный — окно/trim могут быть пересозданы (новое окно EDT, сброс перспективы и т.п.).
     */
    private static void scheduleRecheck(Display display)
    {
        if (display == null || display.isDisposed())
            return;
        display.timerExec(RECHECK_MS, () ->
        {
            if (isWorkbenchClosing())
                return; // не переопланируем дальше — иначе зависание javaw.exe при закрытии (issue #130)

            try
            {
                ensureLabelProviderWrapped();
            }
            catch (Throwable ignored) {}
            finally
            {
                scheduleRecheck(display);
            }
        });
    }

    private static boolean isWorkbenchClosing()
    {
        return !PlatformUI.isWorkbenchRunning() || PlatformUI.getWorkbench().isClosing();
    }

    private static void ensureLabelProviderWrapped()
    {
        Object viewer = findActiveProgressCanvasViewer();
        if (viewer == null)
            return;
        Object currentProvider = Global.invoke(viewer, "getLabelProvider"); //$NON-NLS-1$
        if (currentProvider == null || currentProvider instanceof BackgroundJobsLabelProvider)
            return;
        Global.invoke(viewer, "setLabelProvider", new BackgroundJobsLabelProvider(currentProvider, viewer)); //$NON-NLS-1$
    }

    /**
     * {@code AnimationManager.getInstance().animationProcessor.items} — список всех {@code AnimationItem}
     * (в т.ч. {@code ProgressAnimationItem}, у которого есть {@code progressRegion.viewer}) через
     * рефлексию — внутренний пакет {@code org.eclipse.ui.internal.progress}, не экспортирован для
     * прямой компиляции. Предпочитаем элемент активного окна, иначе берём первый найденный.
     */
    private static Object findActiveProgressCanvasViewer()
    {
        try
        {
            ClassLoader loader = IStartup.class.getClassLoader(); // org.eclipse.ui.workbench, тот же бандл
            Class<?> animationManagerClass = Class.forName(
                "org.eclipse.ui.internal.progress.AnimationManager", true, loader); //$NON-NLS-1$
            Object animationManager = Global.invoke(animationManagerClass, "getInstance"); //$NON-NLS-1$
            Object processor = Global.getField(animationManager, "animationProcessor"); //$NON-NLS-1$
            Object itemsObj = Global.getField(processor, "items"); //$NON-NLS-1$
            if (!(itemsObj instanceof List))
                return null;

            IWorkbenchWindow activeWindow = PlatformUI.isWorkbenchRunning()
                ? PlatformUI.getWorkbench().getActiveWorkbenchWindow() : null;

            Object fallback = null;
            for (Object item : (List<?>) itemsObj)
            {
                Object progressRegion = Global.getField(item, "progressRegion"); //$NON-NLS-1$
                if (progressRegion == null)
                    continue;
                Object viewer = Global.getField(progressRegion, "viewer"); //$NON-NLS-1$
                if (viewer == null)
                    continue;
                if (fallback == null)
                    fallback = viewer;
                Object window = Global.getField(progressRegion, "workbenchWindow"); //$NON-NLS-1$
                if (activeWindow != null && window == activeWindow)
                    return viewer;
            }
            return fallback;
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    private static final int MIN_TASK_NAME_LETTERS = 6;
    private static final String ELLIPSIS = "…"; //$NON-NLS-1$

    /**
     * @return {@code [prefix, taskName, suffix]}, где итоговый текст — {@code prefix + taskName + suffix},
     *         а усекать (в середине) можно только {@code taskName}; или {@code null}, если не наша задача.
     */
    private static String[] formatParts(Object mainJobInfo, Object[] jobInfos)
    {
        Object job = Global.invoke(mainJobInfo, "getJob"); //$NON-NLS-1$
        if (!(job instanceof Job mainJob))
            return null;
        Integer mainPercent = percentOf(mainJobInfo);
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = statusValidationProgress(mainJob);
            String progressSuffix = progress == null ? "" : progress.suffix();
            int priority = statusJobPriority(mainJob, mainPercent, progressSuffix);
            for (Object info : jobInfos)
            {
                if (priority == 3)
                    break;
                if (info == mainJobInfo || !(Global.invoke(info, "getJob") instanceof Job activeJob)
                    || activeJob.getState() != Job.RUNNING || Boolean.TRUE.equals(Global.invoke(info, "isBlocked")))
                    continue;
                Integer percent = percentOf(info);
                ValidationProgress candidate = statusValidationProgress(activeJob);
                String suffix = candidate == null ? "" : candidate.suffix();
                int candidatePriority = statusJobPriority(activeJob, percent, suffix);
                if (candidatePriority <= priority)
                    continue;
                mainJobInfo = info;
                mainJob = activeJob;
                mainPercent = percent;
                progress = candidate;
                progressSuffix = suffix;
                priority = candidatePriority;
            }
            if (progress == null || !progress.navigator)
            {
                for (Object info : jobInfos)
                {
                    if (Global.invoke(info, "getJob") instanceof Job activeJob)
                    {
                        ValidationProgress candidate = VALIDATIONS.get(activeJob);
                        if (candidate != null && candidate.navigator && !candidate.navigatorDone)
                        {
                            String suffix = candidate.suffix();
                            if (progressSuffix.endsWith("%") && !suffix.endsWith("%"))
                                continue;
                            progress = candidate;
                            progressSuffix = suffix;
                            break;
                        }
                    }
                }
            }
            if (progress != null && (mainPercent == null || progressSuffix.endsWith("%")))
            {
                int taskCount = logicalJobCount(jobInfos);
                String prefix = taskCount > 1 ? taskCount + ". Проверка." : "Проверка.";
                if (!progress.navigator && !progress.nativeModule)
                    logEditorValidation(mainJob, "status-label", "text=" + prefix + progress.moduleName + progressSuffix);
                return new String[] { prefix, progress.moduleName, progressSuffix };
            }
        }

        String taskName = panelTitle(mainJob.getName(), mainJob);

        List<Integer> otherPercents = new ArrayList<>();
        for (Object jobInfo : jobInfos)
        {
            if (jobInfo == mainJobInfo)
                continue;
            Integer percent = percentOf(jobInfo);
            if (percent != null)
                otherPercents.add(percent);
        }

        StringBuilder suffix = new StringBuilder();
        if (mainPercent != null)
            suffix.append(' ').append(mainPercent).append('%');
        for (int percent : otherPercents)
            suffix.append(suffix.length() == 0 ? " " : ", ").append(percent).append('%'); //$NON-NLS-1$

        // Число в префиксе — реальное количество задач (jobInfos.length), а НЕ количество показанных
        // процентов: часть задач может не предоставлять процент (percentOf вернул null для них и они
        // не попали в otherPercents) — они всё равно должны учитываться в счётчике. На случай редкой
        // гонки, когда mainJobInfo к моменту вызова уже не входит в jobInfos (тогда цикл выше не находит
        // и не пропускает "свой" элемент, и otherPercents.size() может доходить до jobInfos.length) —
        // берём max, чтобы N никогда не оказалось меньше количества реально показанных процентов.
        int shownPercents = (mainPercent != null ? 1 : 0) + otherPercents.size();
        String prefix = Math.max(jobInfos.length, shownPercents) + ". "; //$NON-NLS-1$
        return new String[] { prefix, taskName, suffix.toString() };
    }

    private static int statusJobPriority(Job job, Integer percent, String progressSuffix)
    {
        // Индикатор скрытого задания уступает обычному. Внутри каждой группы приоритет у задания с процентом.
        int priority = job instanceof TypePreparationProgress indicator && indicator.source != null ? 0 : 2;
        return percent != null || progressSuffix.endsWith("%") ? priority + 1 : priority;
    }

    /** Вызывается под блокировкой VALIDATIONS. */
    private static ValidationProgress statusValidationProgress(Job job)
    {
        ValidationProgress progress = VALIDATIONS.get(job);
        if (progress != null && progress.editorJob != null)
        {
            ValidationProgress editorProgress = VALIDATIONS.get(progress.editorJob.get());
            if (editorProgress != null)
                return editorProgress;
        }
        return progress;
    }

    /** Вызывается под блокировкой VALIDATIONS. */
    private static int logicalJobCount(Object[] jobInfos)
    {
        Set<Object> tasks = new HashSet<>();
        for (Object info : jobInfos)
        {
            Object job = Global.invoke(info, "getJob"); //$NON-NLS-1$
            var progress = job instanceof Job ? VALIDATIONS.get(job) : null;
            Job editor = progress == null || progress.editorJob == null ? null : progress.editorJob.get();
            tasks.add(editor != null ? editor : job != null ? job : info);
        }
        return tasks.size();
    }

    /**
     * Подгоняет {@code prefix + name + suffix} под доступную ширину {@code control} через
     * {@link GC#textExtent}, усекая {@code name} по середине (вставляя {@value #ELLIPSIS}), но
     * оставляя не менее {@link #MIN_TASK_NAME_LETTERS} букв самого имени задачи.
     */
    private static String fitToControlWidth(Control control, String prefix, String name, String suffix)
    {
        String full = prefix + name + suffix;
        if (control == null || control.isDisposed())
            return full;
        int available = control.getBounds().width; // getClientArea() есть только у Scrollable, не у Control
        if (available <= 0)
            return full;

        GC gc = new GC(control);
        try
        {
            gc.setFont(control.getFont());
            if (gc.textExtent(full).x <= available)
                return full;

            for (int keep = name.length() - 1; keep >= MIN_TASK_NAME_LETTERS; keep--)
            {
                String shortened = middleTruncate(name, keep);
                String candidate = prefix + shortened + suffix;
                if (gc.textExtent(candidate).x <= available)
                    return candidate;
            }
            return prefix + middleTruncate(name, MIN_TASK_NAME_LETTERS) + suffix; // предел — как есть
        }
        finally
        {
            gc.dispose();
        }
    }

    /** Оставляет {@code keep} букв {@code text} (примерно поровну с начала и с конца) + многоточие в середине. */
    private static String middleTruncate(String text, int keep)
    {
        if (keep >= text.length())
            return text;
        int headLen = (keep + 1) / 2;
        int tailLen = keep - headLen;
        return text.substring(0, headLen) + ELLIPSIS + text.substring(text.length() - tailLen);
    }

    private static String jobName(Object jobInfo)
    {
        Object job = Global.invoke(jobInfo, "getJob"); //$NON-NLS-1$
        return job instanceof Job ? ((Job) job).getName() : null;
    }

    private static Integer percentOf(Object jobInfo)
    {
        Object percent = Global.invoke(jobInfo, "getPercentDone"); //$NON-NLS-1$
        if (!(percent instanceof Integer) || (Integer) percent < 0)
            return null;
        return (Integer) percent;
    }

    private static Object progressManager()
    {
        try
        {
            ClassLoader loader = IStartup.class.getClassLoader();
            Class<?> progressManagerClass = Class.forName(
                "org.eclipse.ui.internal.progress.ProgressManager", true, loader); //$NON-NLS-1$
            return Global.invoke(progressManagerClass, "getInstance"); //$NON-NLS-1$
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /** {@code org.eclipse.ui.internal.progress.ProgressManager.getJobInfos(false)} через рефлексию. */
    private static Object[] activeJobInfos(Object manager)
    {
        Object result = Global.invoke(manager, "getJobInfos", Boolean.FALSE); //$NON-NLS-1$
        return result instanceof Object[] infos ? infos : null;
    }

    /**
     * Обёртка над штатным {@code ProgressViewerLabelProvider} (internal, поэтому оборачиваем не
     * подклассом, а композицией + рефлексией на исходный провайдер). Наследуем публичный JFace
     * {@link LabelProvider}, чтобы объект реально был {@code ILabelProvider}/{@code IBaseLabelProvider}
     * без Proxy — вьювер проверяет конкретный тип при выборе стратегии рендеринга.
     */
    private static final class BackgroundJobsLabelProvider extends LabelProvider
    {
        private final Object original;
        private final Object viewer;

        BackgroundJobsLabelProvider(Object original, Object viewer)
        {
            this.original = original;
            this.viewer = viewer;
        }

        @Override
        public String getText(Object element)
        {
            Object base = Global.invoke(original, "getText", element); //$NON-NLS-1$
            String baseText = base instanceof String ? (String) base : null;

            if (jobName(element) == null) // не JobInfo (например GroupInfo) — не наша забота
                return baseText;
            Object[] jobInfos = activeJobInfos(progressManager());
            if (jobInfos == null || jobInfos.length == 0)
                return baseText;
            // Префикс "N." показываем и при N=1 — иначе текст "прыгает" между форматами
            // при колебании числа задач около 1↔2

            String[] parts = formatParts(element, jobInfos);
            if (parts == null)
                return baseText;
            Object control = Global.invoke(viewer, "getControl"); //$NON-NLS-1$
            return fitToControlWidth(control instanceof Control ? (Control) control : null,
                parts[0], parts[1], parts[2]);
        }

        @Override
        public Image getImage(Object element)
        {
            Object image = Global.invoke(original, "getImage", element); //$NON-NLS-1$
            return image instanceof Image ? (Image) image : null;
        }
    }
}
