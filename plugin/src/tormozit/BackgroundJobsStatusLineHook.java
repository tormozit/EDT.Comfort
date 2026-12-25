package tormozit;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.validation.ValidationJob;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.validation.CancelableDiagnostician;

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
    private static final String VALIDATION_LOG = "bsl-validation-progress";
    private static final Map<Job, ValidationProgress> VALIDATIONS = new WeakHashMap<>();
    private static final Map<String, NavigatorValidation> NAVIGATOR_VALIDATIONS = new HashMap<>();
    private static final Map<IProgressMonitor, NavigatorValidation> NAVIGATOR_WORKERS = new WeakHashMap<>();
    private static final Map<Job, WeakReference<IDerivedDataManager>> NATIVE_VALIDATION_JOBS = new WeakHashMap<>();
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
        scheduleRecheck(display);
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
        Global.tempLog(VALIDATION_LOG, "started job=" + System.identityHashCode(job)
            + " name=" + moduleName + " uri=" + module);
        redrawValidation();
    }

    private static String shortModuleName(URI module)
    {
        String fileName = module.trimFileExtension().lastSegment();
        // В проекте Module.bsl и ObjectModule.bsl лежат в каталоге объекта, Module.bsl формы — в каталоге формы.
        String name = module.isPlatformResource() && module.segmentCount() >= 6 && fileName.endsWith("Module")
            ? module.segment(module.segmentCount() - 2) : fileName;
        return URI.decode(name);
    }

    static void validationPlan(Module module, Map<?, ?> context, List<?> blocks)
    {
        Job job = Job.getJobManager().currentJob();
        int total;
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
            total = progress.pending.size();
            progress.context = new WeakReference<>(context);
            progress.total = total;
            progress.completed = 0;
            if (progress.navigator)
                progress.module = new WeakReference<>(module);
        }
        Global.tempLog(VALIDATION_LOG, "plan job=" + System.identityHashCode(job)
            + " methods=" + total + " context=" + System.identityHashCode(context));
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
            NavigatorValidation navigator = navigatorWorker();
            if (navigator != null && navigator.progress.context != null && navigator.progress.context.get() == context)
                percentChanged = navigator.progress.methodDone(method);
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
        Global.tempLog(VALIDATION_LOG, "finished job=" + System.identityHashCode(job)
            + " completed=" + progress.completed + " methods=" + progress.total
            + " selectedChecks=" + (progress.checkIndex + 1) + " plannedChecks=" + progress.checkCount);
        redrawValidation();
    }

    static void validationModuleChecksStarted(Job job, Module module)
    {
        int total;
        int completed;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = validationForInput(job, module);
            if (progress == null)
                return;
            progress.module = new WeakReference<>(module);
            progress.checkingModule = true;
            total = progress.total;
            completed = progress.completed;
        }
        Global.tempLog(VALIDATION_LOG, "module-checks.begin job=" + System.identityHashCode(job)
            + " completed=" + completed + " methods=" + total);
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
        }
        Global.tempLog(VALIDATION_LOG, "checks.plan job=" + System.identityHashCode(job) + " checks=" + checkCount);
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
            progress = navigator == null ? null : navigator.progress;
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
        var resource = navigator == null ? null : module.eResource();
        URI uri = resource == null ? null : resource.getURI();
        return uri != null && navigator.path.equals(uri.toPlatformString(false)) ? navigator.progress : null;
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
        Global.tempLog(VALIDATION_LOG, "navigator.worker.begin path=" + path + " monitor="
            + System.identityHashCode(monitor) + " currentMonitor=" + System.identityHashCode(currentMonitor)
            + " thread=" + Thread.currentThread().getName());
        if (monitor == currentMonitor)
            redrawValidation();
    }

    static void navigatorWorkerFinished(String path, IProgressMonitor monitor)
    {
        boolean canceled = monitor.isCanceled();
        boolean completed;
        synchronized (VALIDATIONS)
        {
            NavigatorValidation navigator = NAVIGATOR_WORKERS.get(monitor);
            if (navigator == null || !navigator.path.equals(path))
                return;
            NAVIGATOR_WORKERS.remove(monitor);
            completed = !canceled && navigator.progress.module != null;
            navigator.progress.navigatorDone = completed;
            if (canceled)
            {
                navigator.progress.reset();
                navigator.progress.navigatorRetry = true;
            }
        }
        Global.tempLog(VALIDATION_LOG, "navigator.worker.end path=" + path + " monitor="
            + System.identityHashCode(monitor) + " completed=" + completed + " canceled=" + canceled);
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
            Global.tempLog(VALIDATION_LOG, "navigator.queued path=" + path
                + " manager=" + System.identityHashCode(manager.get()));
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
            Global.tempLog(VALIDATION_LOG, "navigator.wait.end path=" + path + " job=" + System.identityHashCode(job));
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
        synchronized (VALIDATIONS)
        {
            NATIVE_VALIDATION_JOBS.put(job, new WeakReference<>(manager));
        }
        Global.tempLog(VALIDATION_LOG, "panel.native job=" + System.identityHashCode(job)
            + " manager=" + System.identityHashCode(manager) + " name=" + job.getName());
    }

    private static String panelTitle(String title, Job job)
    {
        if (job.getState() != Job.RUNNING || !job.getName().equals(title))
            return title;
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = panelProgress(job);
            if (progress == null)
                return title;
            String suffix = progress.suffix();
            String activeCheck = suffix.endsWith("%") && progress.checkTitle != null && !progress.checkTitle.isBlank()
                ? " · " + progress.checkTitle : "";
            return title + " · " + progress.moduleName + suffix + activeCheck;
        }
    }

    /** Вызывается под блокировкой VALIDATIONS. */
    private static ValidationProgress panelProgress(Job job)
    {
        ValidationProgress progress = VALIDATIONS.get(job);
        if (progress != null)
            return progress;
        WeakReference<IDerivedDataManager> reference = NATIVE_VALIDATION_JOBS.get(job);
        IDerivedDataManager manager = reference == null ? null : reference.get();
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
        Global.tempLog(VALIDATION_LOG, "walk.begin job=" + System.identityHashCode(job)
            + " check=" + checkId + " pass=" + (pass + 1) + "/" + passes + " lines=" + lastLine);
        return lastLine > 0 && pass < passes
            ? new ValidationWalk(contents, progress, pass, passes, lastLine, System.identityHashCode(job), checkId)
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
                if (Global.invoke(viewer, "getControl") instanceof Control control && !control.isDisposed())
                    control.redraw();
                refreshValidationPanel();
            }));
        }
        catch (SWTException error)
        {
            VALIDATION_REDRAW_PENDING.set(false);
            Global.tempLogException(VALIDATION_LOG, "redraw", error);
        }
    }

    private static void refreshValidationPanel()
    {
        Object manager = progressManager();
        Object[] infos = activeJobInfos(manager);
        if (infos == null)
            return;
        for (Object info : infos)
        {
            if (!(Global.invoke(info, "getJob") instanceof Job job))
                continue;
            boolean refresh;
            synchronized (VALIDATIONS)
            {
                refresh = VALIDATIONS.containsKey(job) || NATIVE_VALIDATION_JOBS.containsKey(job);
            }
            if (refresh)
                Global.invoke(manager, "refreshJobInfo", info); //$NON-NLS-1$
        }
    }

    private static final class ValidationProgress
    {
        final String moduleName;
        final boolean navigator;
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
        int walksStarted;
        boolean checkingModule;
        boolean navigatorDone;
        boolean navigatorRetry;

        ValidationProgress(String moduleName, boolean navigator)
        {
            this.moduleName = moduleName;
            this.navigator = navigator;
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
            if (navigatorDone)
                return " · готово";
            int tenths = percentTenths();
            if (navigatorRetry && tenths < 10)
                return " · повтор";
            if (tenths < 0)
                return "";
            return " " + (tenths / 10) + "%";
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
        private final int jobId;
        private final String checkId;
        private EObject previous;
        private int visited;
        private boolean ended;

        ValidationWalk(TreeIterator<EObject> source, ValidationProgress progress, int pass, int passes, int lastLine,
            int jobId, String checkId)
        {
            this.source = source;
            this.progress = progress;
            this.pass = pass;
            this.passes = passes;
            this.lastLine = lastLine;
            this.jobId = jobId;
            this.checkId = checkId;
        }

        @Override public boolean hasNext()
        {
            boolean more = source.hasNext();
            if (!more && !ended)
            {
                ended = true;
                previous = null;
                update(lastLine);
                Global.tempLog(VALIDATION_LOG, "walk.end job=" + jobId + " check=" + checkId
                    + " pass=" + (pass + 1) + "/" + passes + " nodes=" + visited);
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
            if (changed)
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
        if (Global.invoke(viewer, "getControl") instanceof Control control)
        {
            control.addPaintListener(event ->
            {
                Object displayed = Global.getField(viewer, "displayedItems"); //$NON-NLS-1$
                if (!(displayed instanceof Object[] items))
                {
                    Global.tempLog("bsl-validation-timeline", "paint unavailable control="
                        + Integer.toHexString(System.identityHashCode(control)));
                    return;
                }
                Object value = items.length == 0 ? null : Global.invoke(items[0], "getJob"); //$NON-NLS-1$
                Job job = value instanceof Job displayedJob ? displayedJob : null;
                Global.tempLog("bsl-validation-timeline", "paint control="
                    + Integer.toHexString(System.identityHashCode(control)) + " visible=" + control.isVisible()
                    + " rows=" + items.length + " job=" + Integer.toHexString(System.identityHashCode(job))
                    + " name=" + (job == null ? null : job.getName()));
            });
        }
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
        synchronized (VALIDATIONS)
        {
            ValidationProgress progress = VALIDATIONS.get(mainJob);
            if (progress == null || !progress.navigator)
            {
                for (Object info : jobInfos)
                {
                    if (Global.invoke(info, "getJob") instanceof Job activeJob)
                    {
                        ValidationProgress candidate = VALIDATIONS.get(activeJob);
                        if (candidate != null && candidate.navigator && !candidate.navigatorDone)
                        {
                            progress = candidate;
                            break;
                        }
                    }
                }
            }
            if (progress != null)
            {
                String prefix = jobInfos.length > 1 ? jobInfos.length + ". Проверка." : "Проверка.";
                return new String[] { prefix, progress.moduleName, progress.suffix() };
            }
        }

        Integer mainPercent = percentOf(mainJobInfo);
        String taskName = mainJob.getName();
        boolean showMainPercent = mainPercent != null || !(mainJob instanceof ValidationJob);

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
        if (showMainPercent)
            suffix.append(' ').append(mainPercent != null ? mainPercent : 0).append('%');
        for (int percent : otherPercents)
            suffix.append(suffix.length() == 0 ? " " : ", ").append(percent).append('%'); //$NON-NLS-1$

        // Число в префиксе — реальное количество задач (jobInfos.length), а НЕ количество показанных
        // процентов: часть задач может не предоставлять процент (percentOf вернул null для них и они
        // не попали в otherPercents) — они всё равно должны учитываться в счётчике. На случай редкой
        // гонки, когда mainJobInfo к моменту вызова уже не входит в jobInfos (тогда цикл выше не находит
        // и не пропускает "свой" элемент, и otherPercents.size() может доходить до jobInfos.length) —
        // берём max, чтобы N никогда не оказалось меньше количества реально показанных процентов.
        int shownPercents = (showMainPercent ? 1 : 0) + otherPercents.size();
        String prefix = Math.max(jobInfos.length, shownPercents) + ". "; //$NON-NLS-1$
        return new String[] { prefix, taskName, suffix.toString() };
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
            String text = fitToControlWidth(control instanceof Control ? (Control) control : null,
                parts[0], parts[1], parts[2]);
            List<String> jobs = new ArrayList<>();
            for (Object info : jobInfos)
            {
                if (Global.invoke(info, "getJob") instanceof Job job) //$NON-NLS-1$
                    jobs.add(Integer.toHexString(System.identityHashCode(job)) + "=" + job.getName());
            }
            Global.tempLog("bsl-validation-timeline", "render control="
                + Integer.toHexString(System.identityHashCode(control)) + " text=" + text + " countedJobs=" + jobs);
            return text;
        }

        @Override
        public Image getImage(Object element)
        {
            Object image = Global.invoke(original, "getImage", element); //$NON-NLS-1$
            return image instanceof Image ? (Image) image : null;
        }
    }
}
