package tormozit;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.swt.widgets.Display;
import org.eclipse.xtext.service.OperationCanceledError;

import com._1c.g5.v8.bm.core.BmTransactionCancelledException;
import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.derived.IDerivedDataManager;
import com._1c.g5.v8.derived.IDerivedDataUpdate;
import com._1c.g5.v8.derived.computer.DerivedDataComputerMonitorHolder;
import com._1c.g5.v8.derived.context.IContextCollectingSession;
import com._1c.g5.v8.derived.context.IObjectDerivedDataContext;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.validation.IBslDeepAnalisysService;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.core.platform.IDtProjectManager;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.metadata.mdclass.AbstractForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.validation.ISubordinateObjectsProvider;
import com._1c.g5.v8.dt.validation.marker.IMarkerInfo;
import com._1c.g5.v8.dt.validation.marker.IMarkerManager;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.MarkerException;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerIndex;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;
import com._1c.g5.v8.dt.validation.marker.MarkerUpdateBatch;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheck;
import com.e1c.g5.v8.dt.check.ICheckScheduler;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsManager;

/**
 * Точечный перезапуск проверок конфигурации для конкретных объектов, без пересчёта всего проекта.
 * <p>
 * {@code ICheckScheduler.scheduleValidation} для этой задачи не работает (проверено), а
 * {@code IDerivedDataManager.recomputeAll()} пересчитывает проект целиком — десятки секунд на
 * средней конфигурации. Рабочий путь — пометить объекту контекст производных данных сегмента
 * проверок как «полная перепроверка» ({@code setFullRebuild} + {@code setInactive(false)} +
 * {@code addCheckIds}) и продавить отложенные обновления через {@code applyForcedUpdates}.
 * <p>
 * Штатный {@code CheckContextCollectingSession#addFullCheck} этого недостаточно: он не снимает
 * флаг {@code inactive} у контекста, и помеченные проверки не запускаются. Эталон — путь
 * «Запустить автопроверки» в меню навигатора.
 * <p>
 * Для объекта МД дополнительно помечаются вложенные {@link BasicForm} (у форм свой BM).
 * {@code BasicForm.getForm()} вызывается только внутри {@code updateDerivedData}.
 * <p>
 * Модельных сегментов мало: проверки текста модулей живут в языковых сегментах
 * {@code L_CHECKS_SEGMENT} / {@code CL_CHECKS_SEGMENT}, и контекст там заводится не на BM-объект,
 * а на путь файла {@code *.bsl}. Пока такие контексты не помечались, запуск проверки по модулю не
 * делал ничего: проблемы модуля обновлялись только при изменении его текста (единственный путь,
 * который эти контексты собирает, — синхронизация файлов рабочей области). Поэтому вместе с
 * объектом помечаются все {@code *.bsl} его папки — модуль объекта, модуль менеджера, модули форм
 * и команд, — см. {@link #markLanguageSelectedChecks}.
 * <p>
 * Ручной запуск не должен глушиться режимом «Отключить массовые проверки», поэтому перед
 * пометкой открывается окно исключения ({@link MassiveChecksExemptionHook#openManualWindow}).
 */
public final class ComfortCheckRecompute
{
    /** Сегмент обычных (NORMAL) модельных проверок. */
    private static final String M_CHECKS_SEGMENT = "M_CHECKS_SEGMENT"; //$NON-NLS-1$

    /** Сегмент сложных (COMPLEX) модельных проверок. */
    private static final String CM_CHECKS_SEGMENT = "CM_CHECKS_SEGMENT"; //$NON-NLS-1$

    /** Сегмент обычных (NORMAL) языковых проверок — проверки текста модулей. */
    private static final String L_CHECKS_SEGMENT = "L_CHECKS_SEGMENT"; //$NON-NLS-1$

    /** Сегмент сложных (COMPLEX) языковых проверок. */
    private static final String CL_CHECKS_SEGMENT = "CL_CHECKS_SEGMENT"; //$NON-NLS-1$

    /** Контекст языковых проверок; пакет internal бандла проверок не экспортируется. */
    private static final String LANGUAGE_CONTEXT_CLASS =
        "com.e1c.g5.v8.dt.internal.check.context.LanguageCheckObjectContext"; //$NON-NLS-1$

    private static final String BSL_EXTENSION = "bsl"; //$NON-NLS-1$
    private static final Set<IProject> ACTIVE_NAVIGATOR_VALIDATIONS = ConcurrentHashMap.newKeySet();
    private static final Set<IProject> ACTIVE_PROJECT_CHECKS = ConcurrentHashMap.newKeySet();

    private record NavigatorLanguageValidation(IBslDeepAnalisysService analysis, ISuppressSettingsManager suppressions,
        Constructor<?> contextConstructor, Set<String> checkIds, List<IFile> files, IFile trackedModule)
    {
        private static final String CONTEXT_CLASS = "com.e1c.g5.v8.dt.internal.check.bsl.LanguageValidationContext";

        static NavigatorLanguageValidation create(Set<String> checkIds, List<IFile> files, IFile trackedModule)
        {
            var analysis = Global.getOsgiService(IBslDeepAnalisysService.class);
            var suppressions = Global.getOsgiService(ISuppressSettingsManager.class);
            if (analysis == null || suppressions == null)
                return null;
            try
            {
                Class<?> contextClass = ICheckRepository.class.getClassLoader().loadClass(CONTEXT_CLASS);
                return new NavigatorLanguageValidation(analysis, suppressions, contextClass.getConstructor(Set.class),
                    checkIds, files, trackedModule);
            }
            catch (ReflectiveOperationException | LinkageError ignored)
            {
                return null;
            }
        }

        void run(IProject project, IProgressMonitor monitor)
        {
            Job job = Job.getJobManager().currentJob();
            for (IFile file : files)
            {
                if (monitor.isCanceled())
                    return;
                if (!file.exists())
                    continue;
                URI uri = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
                boolean tracked = file.equals(trackedModule);
                if (tracked)
                    BackgroundJobsStatusLineHook.validationStarted(job, uri);
                IProgressMonitor previousMonitor = DerivedDataComputerMonitorHolder.getCurrentMonitor();
                DerivedDataComputerMonitorHolder.setCurrentMonitor(monitor);
                try
                {
                    Object context = contextConstructor.newInstance(checkIds);
                    var session = suppressions.prepareSuppressionSession();
                    try
                    {
                        analysis.performDeepAnalisys(project, uri, Map.of("LANGUAGE_VALIDATION_CONTEXT", context), monitor);
                    }
                    finally
                    {
                        suppressions.finishSuppressionSession(session);
                    }
                }
                catch (OperationCanceledException | OperationCanceledError | BmTransactionCancelledException failure)
                {
                    monitor.setCanceled(true);
                }
                catch (ReflectiveOperationException failure)
                {
                    throw new IllegalStateException("Не удалось создать контекст проверки модуля " + file.getFullPath(),
                        failure);
                }
                finally
                {
                    if (previousMonitor == null)
                        DerivedDataComputerMonitorHolder.cleanMonitor();
                    else
                        DerivedDataComputerMonitorHolder.setCurrentMonitor(previousMonitor);
                    if (tracked)
                        BackgroundJobsStatusLineHook.validationFinished(job);
                }
            }
        }
    }

    static void installModuleCheckOrder()
    {
        var properties = System.getProperties();
        properties.put(SelectedLanguageMarkers.WRITE, (Predicate<Object[]>) SelectedLanguageMarkers::write);
        properties.put("tormozit.moduleCheckOrder.prepare", (Consumer<Object>) ModuleCheckOrder::prepare);
        properties.put("tormozit.moduleCheckOrder.iterator", (Function<Object[], Object>) ModuleCheckOrder::iterator);
        properties.put("tormozit.moduleCheckOrder.cancel", (Consumer<Object>) ModuleCheckOrder::onCancellation);
        properties.put("tormozit.moduleCheckOrder.capacityLog",
            (Consumer<String>) message -> Global.tempLog("bsl-check-capacity-cancel", message));
        properties.put("tormozit.navigatorValidation.begin",
            (Consumer<Object[]>) args -> navigatorWorker(args[0], args[1], args[2], true));
        properties.put("tormozit.navigatorValidation.end",
            (BiConsumer<Object, Object>) (task, monitor) -> navigatorWorker(task, null, monitor, false));
        properties.put("tormozit.navigatorValidation.protectedFromIdleCancel",
            (Predicate<Object>) NavigatorModuleChecks::protectFromIdleCancel);
        properties.put("tormozit.navigatorValidation.keepLongestOnIdleExit",
            (Function<Collection<?>, Object>) ModuleCheckOrder::longestRunningModuleWorker);
        properties.put("tormozit.navigatorValidation.workerFinished", (Consumer<Object>) monitor ->
        {
            if (monitor instanceof IProgressMonitor progressMonitor)
            {
                NavigatorModuleChecks.workerFinished(progressMonitor);
                BackgroundJobsStatusLineHook.nativeModuleFinished(progressMonitor);
                AutomaticModuleChecks.workerFinished(progressMonitor, false);
            }
        });
        properties.put("tormozit.validationPanel.derivedJob", (Consumer<Object[]>) args ->
        {
            if (args[0] instanceof Job job && args[1] instanceof IDerivedDataManager manager && args[2] instanceof String segment)
            {
                if (L_CHECKS_SEGMENT.equals(segment))
                    BackgroundJobsStatusLineHook.registerNativeValidationJob(job, manager);
                if (ModuleCheckOrder.languageSegment(segment))
                    AutomaticModuleChecks.observe(() -> AutomaticModuleChecks.registerIndicator(job, manager, segment));
            }
        });
        properties.put("tormozit.automaticModuleChecks.requestScope", (BiConsumer<Object, Object>)
            (scope, request) -> AutomaticModuleChecks.observe(() -> AutomaticModuleChecks.requestScope(scope, request)));
    }

    private static void navigatorWorker(Object task, Object model, Object monitor, boolean running)
    {
        if (task instanceof IObjectDerivedDataContext context && ModuleCheckOrder.languageSegment(context.getSegmentId())
            && context.getObjectId() instanceof String path && monitor instanceof IProgressMonitor progressMonitor)
        {
            if (running)
                AutomaticModuleChecks.observe(() -> AutomaticModuleChecks.workerStarted(path, context.getSegmentId(), progressMonitor));
            else
                AutomaticModuleChecks.workerFinished(progressMonitor, !progressMonitor.isCanceled());
            if (!L_CHECKS_SEGMENT.equals(context.getSegmentId()))
                return;
            if (running)
            {
                NavigatorModuleChecks.workerStarted(path, progressMonitor);
                BackgroundJobsStatusLineHook.navigatorWorkerStarted(path, progressMonitor);
                if (model instanceof IBmModel bmModel)
                    BackgroundJobsStatusLineHook.nativeModuleStarted(path, bmModel, progressMonitor);
            }
            else
                BackgroundJobsStatusLineHook.navigatorWorkerFinished(path, progressMonitor);
        }
    }

    private static final class NavigatorModuleChecks implements AutoCloseable
    {
        private static final Map<String, NavigatorModuleChecks> QUEUED = new HashMap<>();
        private static final Map<IProgressMonitor, Run> RUNNING = new WeakHashMap<>();

        private record Run(String path, NavigatorModuleChecks request) {}

        private final Set<String> paths = new HashSet<>();
        private boolean waiting;

        void queued(String path)
        {
            synchronized (QUEUED)
            {
                paths.add(path);
                QUEUED.put(path, this);
            }
        }

        boolean hasPending()
        {
            synchronized (QUEUED)
            {
                return !paths.isEmpty();
            }
        }

        static void workerStarted(String path, IProgressMonitor monitor)
        {
            synchronized (QUEUED)
            {
                NavigatorModuleChecks request = QUEUED.get(path);
                if (request != null)
                    RUNNING.put(monitor, new Run(path, request));
            }
        }

        static void workerFinished(IProgressMonitor monitor)
        {
            boolean canceled = monitor.isCanceled();
            synchronized (QUEUED)
            {
                Run run = RUNNING.remove(monitor);
                if (run != null && !canceled)
                {
                    QUEUED.remove(run.path(), run.request());
                    run.request().paths.remove(run.path());
                }
            }
        }

        static boolean protectFromIdleCancel(Object worker)
        {
            if (worker == null
                || !"com._1c.g5.v8.internal.derived.WorkerManager$TaskProcessor".equals(worker.getClass().getName()))
                return false;
            boolean projectCheck = !ACTIVE_PROJECT_CHECKS.isEmpty();
            boolean navigatorCheck;
            synchronized (QUEUED)
            {
                navigatorCheck = !QUEUED.isEmpty();
            }
            if (!projectCheck && !navigatorCheck)
                return false;
            Object task = Global.getField(worker, "task"); //$NON-NLS-1$
            if (task == null
                || !"com._1c.g5.v8.internal.derived.pipeline.AsyncProcessingTask".equals(task.getClass().getName()))
                return false;
            Object segment = Global.invoke(task, "getSegmentId"); //$NON-NLS-1$
            if (projectCheck && segment instanceof String checkSegment && protectManualProjectTask(worker, checkSegment))
                return true;
            if (!navigatorCheck || !L_CHECKS_SEGMENT.equals(segment))
                return false;
            Object objectId = Global.invoke(task, "getObjectId"); //$NON-NLS-1$
            String path = objectId instanceof String file ? file : null;
            synchronized (QUEUED)
            {
                return QUEUED.containsKey(path);
            }
        }

        @SuppressWarnings("unchecked")
        private static boolean protectManualProjectTask(Object worker, String segment)
        {
            Object owner = Global.getField(worker, "this$0"); //$NON-NLS-1$
            Object model = Global.getField(owner, "bmModel"); //$NON-NLS-1$
            Object check = System.getProperties().get("tormozit.derivedCancel.protectProjectCheck");
            return check instanceof BiPredicate<?, ?> predicate
                && ((BiPredicate<Object, String>) predicate).test(model, segment);
        }

        void keepUntil(Job waitJob)
        {
            synchronized (QUEUED)
            {
                waiting = true;
            }
            waitJob.addJobChangeListener(new JobChangeAdapter()
            {
                @Override
                public void done(IJobChangeEvent event)
                {
                    waitJob.removeJobChangeListener(this);
                    finish();
                }
            });
        }

        void finish()
        {
            synchronized (QUEUED)
            {
                waiting = false;
                unregister();
            }
        }

        @Override
        public void close()
        {
            synchronized (QUEUED)
            {
                if (!waiting)
                    unregister();
            }
        }

        private void unregister()
        {
            for (String path : paths)
                QUEUED.remove(path, this);
            paths.clear();
            RUNNING.values().removeIf(run -> run.request() == this);
        }
    }

    private static final class ModuleCheckOrder
    {
        private static final int PRIORITY_LINES = 5_000;
        private static final int HEAVY_LINES = 10_000;
        private static final String LOG = "bsl-module-check-order"; //$NON-NLS-1$

        private record Size(String path, long stamp, int lines, String moduleName)
        {
            boolean hasPriority()
            {
                return lines > PRIORITY_LINES;
            }
        }

        private static final Map<String, Size> SIZES = new ConcurrentHashMap<>();
        private static final Comparator<Size> HEAVIEST_FIRST =
            Comparator.comparingInt(Size::lines).reversed().thenComparing(Size::moduleName).thenComparing(Size::path);
        // Descending size puts modules above HEAVY_LINES ahead of the intermediate group.
        private static final Set<Size> PRIORITY = new ConcurrentSkipListSet<>(HEAVIEST_FIRST);

        private static boolean heavierThan(Size size, Size other)
        {
            return size != null && (other == null || HEAVIEST_FIRST.compare(size, other) < 0);
        }

        private static boolean languageSegment(Object segment)
        {
            return L_CHECKS_SEGMENT.equals(segment) || CL_CHECKS_SEGMENT.equals(segment);
        }

        private static IFile longestModule(List<IFile> files)
        {
            IFile longest = null;
            Size largest = null;
            for (IFile file : files)
            {
                String path = file.getFullPath().toPortableString();
                try
                {
                    Size size = SIZES.compute(path, ModuleCheckOrder::readSize);
                    if (heavierThan(size, largest))
                    {
                        longest = file;
                        largest = size;
                    }
                }
                catch (RuntimeException error)
                {
                    Global.tempLogException(LOG, "navigator.size.error file=" + path, error);
                }
            }
            Global.tempLog(LOG, "navigator.size file=" + (largest == null ? null : largest.path())
                + " lines=" + (largest == null ? 0 : largest.lines()));
            return longest;
        }

        private static Object longestRunningModuleWorker(Collection<?> candidates)
        {
            Map<IProgressMonitor, Object> workers = new HashMap<>();
            for (Object worker : candidates)
                if (Global.getField(worker, "progressMonitor") instanceof IProgressMonitor monitor && !monitor.isCanceled())
                    workers.put(monitor, worker);
            var running = BackgroundJobsStatusLineHook.runningNativeModulePaths(workers.keySet());
            Object longest = null;
            Size largest = null;
            for (var entry : running.entrySet())
            {
                // Размер заполняется при постановке проверки в очередь. Поток планировщика файлы не читает.
                Size size = SIZES.get(entry.getValue());
                if (heavierThan(size, largest))
                {
                    longest = workers.get(entry.getKey());
                    largest = size;
                }
            }
            return longest;
        }

        private static void onCancellation(Object processor)
        {
            boolean rescheduled = StackWalker.getInstance().walk(frames -> frames.skip(1).limit(12).anyMatch(frame ->
                "com._1c.g5.v8.internal.derived.scheduler.DerivedDataExecutorPool".equals(frame.getClassName())
                    && ("cancelNonPriorityTasks".equals(frame.getMethodName())
                        || "dropTasksBeyondCapacity".equals(frame.getMethodName()))));
            if (rescheduled
                && Global.getField(processor, "progressMonitor") instanceof IProgressMonitor progressMonitor)
            {
                BackgroundJobsStatusLineHook.nativeModuleRescheduled(progressMonitor);
                if (!ACTIVE_PROJECT_CHECKS.isEmpty() && !progressMonitor.isCanceled()
                    && Global.getField(processor, "currentThread") != null
                    && !Boolean.TRUE.equals(Global.getField(processor, "isFinished")))
                    recordProjectReset(processor, progressMonitor);
            }
        }

        @SuppressWarnings("unchecked")
        private static void recordProjectReset(Object processor, IProgressMonitor monitor)
        {
            Object task = Global.getField(processor, "task");
            if (task == null
                || !"com._1c.g5.v8.internal.derived.pipeline.AsyncProcessingTask".equals(task.getClass().getName()))
                return;
            Object owner = Global.getField(processor, "this$0");
            Object model = Global.getField(owner, "bmModel");
            Object segment = Global.invoke(task, "getSegmentId");
            if (System.getProperties().get("tormozit.derivedCancel.projectReset") instanceof Consumer<?> consumer)
                ((Consumer<Object[]>) consumer).accept(new Object[] {model, segment, monitor});
        }

        private static void prepare(Object value)
        {
            if (!(value instanceof Collection<?> contexts))
                return;
            long start = System.nanoTime();
            int modules = 0;
            var heavy = new LinkedHashSet<String>();
            var medium = new LinkedHashSet<String>();
            for (Object element : contexts)
            {
                if (!(element instanceof IObjectDerivedDataContext context) || !languageSegment(context.getSegmentId())
                    || !(context.getObjectId() instanceof String path))
                    continue;
                modules++;
                try
                {
                    Size size = SIZES.compute(path, ModuleCheckOrder::readSize);
                    if (size != null && size.hasPriority())
                    {
                        var category = size.lines() > HEAVY_LINES ? heavy : medium;
                        category.add(path + "=" + size.lines()); //$NON-NLS-1$
                    }
                }
                catch (RuntimeException error)
                {
                    Global.tempLog(LOG, "size.error file=" + path + " error=" + error); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
            if (modules != 0)
            {
                Global.tempLog(LOG, "prepare modules=" + modules + " heavy=" + heavy //$NON-NLS-1$ //$NON-NLS-2$
                    + " medium=" + medium + " ms=" + (System.nanoTime() - start) / 1_000_000); //$NON-NLS-1$
            }
        }

        private static Size readSize(String path, Size previous)
        {
            IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(Path.fromPortableString(path));
            long stamp = file.getModificationStamp();
            if (previous != null && previous.stamp() == stamp)
                return previous;
            if (previous != null && previous.hasPriority())
                PRIORITY.remove(previous);
            if (stamp == IResource.NULL_STAMP)
                return null;

            try
            {
                int lines = 0;
                try (var reader = new BufferedReader(new InputStreamReader(file.getContents(true), file.getCharset())))
                {
                    while (reader.readLine() != null)
                        lines++;
                }
                if (stamp != file.getModificationStamp())
                    return null;
                Size size = new Size(path, stamp, lines, moduleName(path));
                if (size.hasPriority())
                    PRIORITY.add(size);
                return size;
            }
            catch (CoreException | IOException error)
            {
                Global.tempLog(LOG, "size.error file=" + path + " error=" + error.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        private static String moduleName(String path)
        {
            int separator = path.lastIndexOf('/');
            String file = path.substring(separator + 1);
            return switch (file)
            {
                case "Module.bsl", "ObjectModule.bsl", "ManagerModule.bsl", "RecordSetModule.bsl", "CommandModule.bsl" ->
                    separator > 0 ? path.substring(path.lastIndexOf('/', separator - 1) + 1, separator) : file;
                default -> file;
            };
        }

        private static Iterator<?> iterator(Object[] args)
        {
            Set<?> scheduled = (Set<?>) args[0];
            if (languageSegment(args[1]))
            {
                Map<?, ?> running = (Map<?, ?>) args[2];
                for (Size module : PRIORITY)
                {
                    if (scheduled.contains(module.path()) && !running.containsKey(module.path()))
                    {
                        Global.tempLog(LOG, "priority segment=" + args[1] + " file=" + module.path() //$NON-NLS-1$ //$NON-NLS-2$
                            + " lines=" + module.lines() + " pending=" + scheduled.size()); //$NON-NLS-1$ //$NON-NLS-2$
                        return List.of(module.path()).iterator();
                    }
                }
                // EDT берёт первый доступный путь. Для выбора достаточно одного прохода по очереди.
                String first = null;
                String firstName = null;
                for (Object candidate : scheduled)
                {
                    if (!(candidate instanceof String path) || running.containsKey(path))
                        continue;
                    Size size = SIZES.get(path);
                    String name = size != null ? size.moduleName() : moduleName(path);
                    int byName = firstName == null ? -1 : name.compareTo(firstName);
                    if (byName < 0 || byName == 0 && path.compareTo(first) < 0)
                    {
                        first = path;
                        firstName = name;
                    }
                }
                if (first != null)
                {
                    Global.tempLog(LOG, "by-name segment=" + args[1] + " file=" + first
                        + " name=" + firstName + " pending=" + scheduled.size());
                    return List.of(first).iterator();
                }
            }
            return scheduled.iterator();
        }
    }

    private static volatile Class<?> languageContextClass;

    /** Сколько ждать завершения перепроверки в фоне, прежде чем сообщить о таймауте. */
    private static final long WAIT_COMPLETION_TIMEOUT_MS = 60_000L;

    /** Предел ожидания полной проверки проекта: на большой конфигурации она идёт десятки минут. */
    private static final long PROJECT_WAIT_TIMEOUT_MS = 60 * 60_000L;

    /** Пауза после затишья: убеждаемся, что следующей волны проверок не будет. */
    private static final long SETTLE_PAUSE_MS = 3_000L;

    private ComfortCheckRecompute() {}

    /** Значок «Запустить проверки» — тот же, что у штатной команды запуска проверок EDT. */
    public static org.eclipse.swt.graphics.Image icon()
    {
        String key = "tormozit.checks.recompute"; //$NON-NLS-1$
        var registry = Activator.getDefault().getImageRegistry();
        org.eclipse.swt.graphics.Image image = registry.get(key);
        if (image == null)
        {
            var descriptor = org.eclipse.ui.plugin.AbstractUIPlugin.imageDescriptorFromPlugin(
                "com._1c.g5.v8.dt.ui", "icons/obj16/check.png"); //$NON-NLS-1$ //$NON-NLS-2$
            if (descriptor != null)
            {
                registry.put(key, descriptor);
                image = registry.get(key);
            }
        }
        return image;
    }

    /**
     * Полная проверка всех объектов проекта — то, что должно происходить на корневом узле.
     * <p>
     * Точечная разметка контекстов здесь не годится: перепроверять пришлось бы каждый объект
     * конфигурации, а разметка одной только конфигурации отрабатывает мгновенно и не проверяет
     * ничего. Поэтому зовём штатный планировщик так же, как это делает команда ЕДТ «Запустить
     * проверку»: {@code ICheckScheduler.scheduleValidation} с пустыми наборами проверок и
     * объектов — при пустом наборе объектов он уходит в {@code scheduleScopedFullRebuild},
     * то есть полную перепроверку проекта. Проверка покрывает все отложенные объекты, поэтому
     * их накопленные пометки снимаются ({@link DeferredCheckContexts#clear}).
     *
     * @param project проект; {@code null} — ничего не делать
     */
    public static void recomputeProject(IProject project)
    {
        recomputeProject(project, Set.of());
    }

    /** Перепроверка проекта указанными кодами; пустой набор означает все проверки. */
    public static void recomputeProject(IProject project, Set<String> requestedChecks)
    {
        Set<String> checkIds = new LinkedHashSet<>(requestedChecks);
        Debug.log("проверка проекта: вход, проект=" //$NON-NLS-1$
            + (project == null ? "null" : project.getName())); //$NON-NLS-1$
        if (project == null || !project.isAccessible())
        {
            toast("Запустить проверки", "Проект недоступен."); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (ACTIVE_PROJECT_CHECKS.contains(project))
        {
            toast("Запустить проверки", "Проверка проекта " + project.getName() + " уже выполняется.");
            return;
        }
        ICheckScheduler scheduler = Global.getOsgiService(ICheckScheduler.class);
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null ? provider.get(project) : null;
        if (scheduler == null || manager == null)
        {
            toast("Запустить проверки", "Планировщик проверок недоступен для проекта " + project.getName() + "."); //$NON-NLS-1$
            return;
        }

        if (!checkIds.isEmpty())
        {
            ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
            if (repository == null)
            {
                toast("Запустить проверки", "Каталог проверок недоступен.");
                return;
            }
            // Планировщик не выполняет выключенные проверки. Не превращаем пустой итог в «все».
            checkIds.removeIf(id -> repository.toUid(id, project).stream().noneMatch(uid ->
            {
                var settings = repository.getSettings(uid, project);
                return settings != null && settings.isEnabled();
            }));
            if (checkIds.isEmpty())
            {
                toast("Запустить проверки", "Нет включённых обновлённых проверок. Их можно включить в списке «Проверки».");
                return;
            }
        }
        Map<String, String> resultTokens = deferredResultTokens(project, checkIds);

        // Режим «Отключить массовые проверки» не должен глушить то, что запросил пользователь
        MassiveChecksExemptionHook.openManualWindow(project);
        long startMs = System.currentTimeMillis();
        Map<Object, Long> durationsBefore = CheckDurations.snapshot();
        toast("Запустить проверки", "Запущен пересчет " + checkCount(checkIds) + " проверок проекта " //$NON-NLS-1$ //$NON-NLS-2$
            + project.getName() + ". По окончании будет показано уведомление.");

        IDtProjectManager projectManager = Global.getOsgiService(IDtProjectManager.class);
        // Менеджер хранит активные контексты; внешние библиотеки в число проектов РМ не входят.
        boolean severalProjects = projectManager != null && projectManager.getDtProjects().stream()
            .filter(candidate -> candidate.getWorkspaceProject() != null).limit(2).count() > 1;
        String jobTitle = "Комфорт: проверка проекта" //$NON-NLS-1$
            + (severalProjects ? " (" + project.getName() + ")" : ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        if (checkIds.isEmpty())
        {
            scheduleFullProjectCheck(project, scheduler, manager, jobTitle, startMs, durationsBefore, resultTokens);
            return;
        }
        resumeStoppedProject(project);
        Job job = Job.create(jobTitle, monitor ->
        {
            try
            {
                Debug.log("проверка проекта: планировщик вызван"); //$NON-NLS-1$
                var before = projectProblemSnapshot(project, checkIds);
                scheduleProjectValidation(scheduler, project, checkIds, monitor);
                Debug.log("проверка проекта: планировщик отработал, ждём завершения"); //$NON-NLS-1$
                // Ход расчёта показывает штатный индикатор EDT; ожидание конца — ради уведомления, в «Состоянии» его не видно
                Job wait = Job.create(jobTitle + ": ожидание завершения", waitMonitor -> //$NON-NLS-1$
                {
                    if (notifyProjectComplete(manager, project, checkIds, before, startMs, durationsBefore, waitMonitor, null, null, null))
                        completeDeferredResults(project, resultTokens);
                    return org.eclipse.core.runtime.Status.OK_STATUS;
                });
                wait.setSystem(true);
                wait.schedule();
            }
            catch (RuntimeException e)
            {
                toast("Запустить проверки", "Не удалось запустить проверку проекта " + project.getName() //$NON-NLS-1$
                    + ": " + e.getClass().getSimpleName()); //$NON-NLS-1$
            }
            return org.eclipse.core.runtime.Status.OK_STATUS;
        });
        job.schedule();
    }

    private static void scheduleFullProjectCheck(IProject project, ICheckScheduler scheduler,
        IDerivedDataManager derivedDataManager, String title, long startMs, Map<Object, Long> durationsBefore,
        Map<String, String> resultTokens)
    {
        IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = Global.getField(derivedDataManager, "model") instanceof IBmModel managed ? managed
            : models == null ? null : models.getModel(project);
        Object callback = System.getProperties().get("tormozit.derivedCancel.project");
        if (model == null || !(callback instanceof BiConsumer<?, ?>))
        {
            toast("Запустить проверки", "Не удалось запустить проверку проекта " + project.getName() + ".");
            return;
        }
        if (!ACTIVE_PROJECT_CHECKS.add(project))
            return;
        @SuppressWarnings("unchecked")
        BiConsumer<String, Object[]> control = (BiConsumer<String, Object[]>) callback;
        AtomicBoolean canceled = new AtomicBoolean();
        ProjectResets resets = new ProjectResets();
        FullCheckTiming timing = new FullCheckTiming(project.getName(), startMs);
        timing.log("queued", "");
        Object[] request = {derivedDataManager, model, project, canceled, (BooleanSupplier) derivedDataManager::isIdle,
            (Consumer<Object>) resets::record};
        Job job = new Job(title)
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                String outcome = "failed";
                Runnable releaseOrigins = () -> {};
                monitor.beginTask("Проверка проекта " + project.getName(), IProgressMonitor.UNKNOWN);
                try
                {
                    releaseOrigins = BslLiteralValues.freezeProjectColumnOrigins(project.getName());
                    timing.log("job-started", "");
                    control.accept("begin", request);
                    timing.log("project-control-ready", "");
                    if (monitor.isCanceled() || canceled.get())
                        return Status.CANCEL_STATUS;
                    var before = projectProblemSnapshot(project, Set.of());
                    timing.log("markers-before-read", "");
                    scheduleProjectValidation(scheduler, project, Set.of(), monitor);
                    timing.log("scheduled", "");
                    if (notifyProjectComplete(derivedDataManager, project, Set.of(), before, startMs, durationsBefore, monitor,
                        canceled, resets, timing))
                    {
                        DeferredCheckContexts.clear(project);
                        completeDeferredResults(project, resultTokens);
                        outcome = "completed";
                    }
                    else
                        outcome = "incomplete";
                    return monitor.isCanceled() || canceled.get() ? Status.CANCEL_STATUS : Status.OK_STATUS;
                }
                catch (RuntimeException failure)
                {
                    if (monitor.isCanceled() || canceled.get())
                        return Status.CANCEL_STATUS;
                    return new Status(IStatus.ERROR, Activator.PLUGIN_ID,
                        "Не удалось запустить проверку проекта " + project.getName(), failure);
                }
                finally
                {
                    releaseOrigins.run();
                    try
                    {
                        control.accept("end", request);
                        monitor.done();
                    }
                    finally
                    {
                        timing.log("job-ended", " outcome=" + (monitor.isCanceled() || canceled.get() ? "canceled" : outcome)
                            + " rescheduled=" + resets.count());
                    }
                }
            }

            @Override
            protected void canceling()
            {
                canceled.set(true);
                control.accept("cancel", request);
            }
        };
        job.setSystem(true);
        job.addJobChangeListener(new JobChangeAdapter()
        {
            @Override
            public void done(IJobChangeEvent event)
            {
                job.removeJobChangeListener(this);
                ACTIVE_PROJECT_CHECKS.remove(project);
                IStatus status = event.getResult();
                timing.log("job-done", " status=" + (status == null ? "unknown" : status.getSeverity()));
            }
        });
        try
        {
            job.schedule();
        }
        catch (RuntimeException | Error failure)
        {
            ACTIVE_PROJECT_CHECKS.remove(project);
            throw failure;
        }
    }

    private static void scheduleProjectValidation(ICheckScheduler scheduler, IProject project, Set<String> checkIds,
        IProgressMonitor monitor)
    {
        // Ранний шлюз распознаёт ручной запуск по точному имени этого класса в стеке вызовов.
        scheduler.scheduleValidation(project, checkIds, List.of(), monitor);
    }

    /** Команда в списке проверок передаёт в каждый сегмент только выбранные проверки. */
    static void scheduleSelectedProjectChecks(IProject project, Set<CheckUid> selected, ICheckRepository repository,
        ICheckScheduler scheduler, IDerivedDataManager manager, IProgressMonitor monitor) throws CoreException
    {
        Set<String> modelChecks = new LinkedHashSet<>();
        Set<String> languageChecks = new LinkedHashSet<>();
        Set<String> complexLanguageChecks = new LinkedHashSet<>();
        Set<String> languageMarkers = new LinkedHashSet<>();
        Set<String> complexLanguageMarkers = new LinkedHashSet<>();
        Set<CheckUid> language = repository.getLanguageChecks();
        var complexities = repository.getCheckComplexities();
        for (CheckUid uid : selected)
        {
            String id = uid.getCheckId();
            if (!language.contains(uid))
                modelChecks.add(id);
            else
            {
                boolean complex = complexities.get(uid) == CheckComplexity.COMPLEX;
                (complex ? complexLanguageChecks : languageChecks).add(id);
                String shortUid = repository.getShortUid(uid, project);
                if (shortUid == null || shortUid.isBlank())
                    throw new IllegalStateException("Не удалось определить код маркера проверки " + id);
                (complex ? complexLanguageMarkers : languageMarkers).add(shortUid);
            }
        }
        if (!languageChecks.isEmpty() || !complexLanguageChecks.isEmpty())
        {
            SelectedLanguageMarkers.requireWriter();
            Set<String> normalScope = SelectedLanguageMarkers.withMarkerIds(languageChecks, languageMarkers);
            Set<String> complexScope = SelectedLanguageMarkers.withMarkerIds(complexLanguageChecks, complexLanguageMarkers);
            List<IFile> files = new ArrayList<>();
            project.accept(resource ->
            {
                if (monitor.isCanceled())
                    throw new OperationCanceledException();
                if (resource instanceof IFile file && BSL_EXTENSION.equalsIgnoreCase(file.getFileExtension()))
                    files.add(file);
                return true;
            });
            if (!files.isEmpty())
            {
                int[] marked = { 0 };
                int expected = files.size() * (languageChecks.isEmpty() || complexLanguageChecks.isEmpty() ? 1 : 2);
                boolean scheduled = manager.updateDerivedData((session, model) ->
                {
                    for (IFile file : files)
                    {
                        if (!normalScope.isEmpty() && markLanguageSelectedChecks(session, file, L_CHECKS_SEGMENT, normalScope))
                            marked[0]++;
                        if (!complexScope.isEmpty()
                            && markLanguageSelectedChecks(session, file, CL_CHECKS_SEGMENT, complexScope))
                            marked[0]++;
                    }
                }, 0L, "comfort-selected-project-checks");
                if (!scheduled || marked[0] != expected)
                    throw new IllegalStateException("Не удалось запланировать выбранные проверки модулей");
            }
        }

        if (!modelChecks.isEmpty())
        {
            var models = Global.getOsgiService(IBmModelManager.class);
            IBmModel model = models == null ? null : models.getModel(project);
            if (model == null)
                throw new IllegalStateException("Модель проекта недоступна");
            model.executeReadonlyTask(new AbstractBmTask<Void>("comfort.scheduleSelectedModelChecks")
            {
                @Override
                public Void execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
                {
                    List<Object> objects = new ArrayList<>();
                    var classes = transaction.getTopObjectEClasses();
                    while (classes.hasNext())
                    {
                        var ids = transaction.getTopObjectIdsByEClass(classes.next());
                        while (ids.hasNext())
                        {
                            if (monitor.isCanceled() || taskMonitor.isCanceled())
                                throw new OperationCanceledException();
                            objects.add(ids.next());
                        }
                    }
                    // При пустом списке объектов EDT запускает полный пересчёт зависимых модулей.
                    if (!objects.isEmpty())
                        scheduler.scheduleValidation(project, modelChecks, objects, false, transaction, monitor);
                    return null;
                }
            }, true);
        }
    }

    private static final class SelectedLanguageMarkers
    {
        private static final String CONTEXT = "tormozit.selectedCheckMarkers.context";
        private static final String WRITE = "tormozit.selectedCheckMarkers.write";
        private static final String PREFIX = "tormozit.comfort.selected-marker:";
        private static final String METHOD_PREFIX = "tormozit.comfort.documented-method:";
        private static final String LANGUAGE_COMPUTER =
            "com.e1c.g5.v8.dt.internal.check.derived.LanguageCheckDerivedDataComputer";
        private static final String MARKER_LISTENER =
            "com._1c.g5.v8.dt.bm.xtext.validation.BmAwareResourceValidatorListener";

        static void requireWriter()
        {
            try
            {
                ICheckRepository.class.getClassLoader().loadClass(LANGUAGE_COMPUTER);
                var bundle = Platform.getBundle("com._1c.g5.v8.dt.bm.xtext");
                if (bundle != null)
                    bundle.loadClass(MARKER_LISTENER);
            }
            catch (ClassNotFoundException failure)
            {
                throw new IllegalStateException("Пакетная запись проблем языковых проверок недоступна", failure);
            }
            if (!"woven".equals(System.getProperty(CONTEXT + ".status"))
                || !"woven".equals(System.getProperty(WRITE + ".status")))
                throw new IllegalStateException("Пакетная запись проблем языковых проверок недоступна");
        }

        // Языковой контекст сохраняет набор строк при повторной постановке задачи.
        // Служебные записи извлекаются из копии набора до запуска CheckExecutor.
        static Set<String> withMarkerIds(Set<String> checks, Set<String> markerIds)
        {
            Set<String> scope = new LinkedHashSet<>(checks);
            for (String id : markerIds)
                scope.add(PREFIX + id);
            return scope;
        }

        static boolean write(Object[] arguments)
        {
            if (!(arguments[4] instanceof BslResource resource))
                return false;
            var holder = resource.getContextHolder();
            if (holder == null || !(holder.getContext().get(WRITE) instanceof Set<?> ids))
                return false;
            var monitor = DerivedDataComputerMonitorHolder.getCurrentMonitor();
            if (monitor != null && monitor.isCanceled())
                return true;

            var manager = (IMarkerManager)arguments[0];
            var project = (IProject)arguments[1];
            Object objectId = arguments[2];
            var markers = (Marker[])arguments[3];
            Map<String, List<Marker>> byCheck = new HashMap<>();
            for (Object id : ids)
                byCheck.put((String)id, new ArrayList<>());
            for (Marker marker : markers)
            {
                List<Marker> group = byCheck.get(marker.getCheckId());
                if (group != null)
                    group.add(marker);
            }
            if (BslXtextDocumentHook.isDocumentedTypeCheck(resource))
            {
                IFile file = ForeignModuleModel.fileOf(resource.getURI());
                if (!BslXtextDocumentHook.documentedTypeCheckIsCurrent(resource, file)
                    || !retainOtherMethods(project, objectId, resource, byCheck)
                    || !BslXtextDocumentHook.documentedTypeCheckIsCurrent(resource, file))
                {
                    if (file != null && file.isAccessible())
                        Job.createSystem("Комфорт: обновление замечаний модуля",
                            (org.eclipse.core.runtime.ICoreRunnable) retryMonitor -> invalidateModuleChecks(file)).schedule();
                    return true;
                }
            }
            var batch = new MarkerUpdateBatch(byCheck.size());
            byCheck.forEach((id, group) -> batch.addNewMarkers(null, objectId, id, group.toArray(Marker[]::new)));
            manager.setMarkers(project, batch);
            return true;
        }

        private static boolean retainOtherMethods(IProject project, Object objectId, BslResource resource,
            Map<String, List<Marker>> byCheck)
        {
            var manager = Global.getOsgiService(IMarkerManagerV2.class);
            var repository = Global.getOsgiService(ICheckRepository.class);
            if (manager == null || repository == null)
                return false;
            Set<String> wholeModule = BslXtextDocumentHook.documentedTypeModuleChecks(resource);
            Set<String> wholeModuleMarkers = new HashSet<>(wholeModule);
            for (CheckUid uid : repository.getLanguageChecks())
                if (wholeModule.contains(uid.getCheckId()))
                    wholeModuleMarkers.add(repository.getShortUid(uid, project));
            var reader = manager.createReader(project);
            try (var previous = reader.markers(MarkerFilter.createObjectFilter(project, List.of(objectId))))
            {
                previous.filter(marker -> ProblemIndicatorSupport.BSL_EDITOR_SOURCE.equals(marker.getSourceType())
                        && ProblemIndicatorSupport.inModule(marker, resource.getURI())
                        && byCheck.containsKey(marker.getCheckId())
                        && BslXtextDocumentHook.keepDocumentedTypeMarker(resource, marker, wholeModuleMarkers))
                    .forEach(marker -> byCheck.get(marker.getCheckId()).add(marker));
            }
            catch (RuntimeException | LinkageError failure)
            {
                if (failure instanceof OperationCanceledException)
                    throw failure;
                Global.tempLogException("bsl-documented-type-checks", "retain markers module=" + resource.getURI(), failure);
                return false;
            }
            return true;
        }
    }

    record DocumentedTypeCheckScope(Set<String> methods, int maxMethods) {}

    static boolean scheduleDocumentedTypeChecks(Map<IFile, DocumentedTypeCheckScope> requested)
    {
        if (requested.isEmpty())
            return false;
        IProject project = requested.keySet().iterator().next().getProject();
        var repository = Global.getOsgiService(ICheckRepository.class);
        var provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        var manager = provider == null ? null : provider.get(project);
        if (repository == null || manager == null)
            return false;
        SelectedLanguageMarkers.requireWriter();
        Map<String, Set<String>> checkIds = new HashMap<>();
        Map<String, Set<String>> markerIds = new HashMap<>();
        var complexities = repository.getCheckComplexities();
        for (CheckUid uid : repository.getLanguageChecks())
        {
            var settings = repository.getSettings(uid, project);
            if (settings == null || !settings.isEnabled())
                continue;
            String marker = repository.getShortUid(uid, project);
            if (marker == null || marker.isBlank())
                return false;
            String segment = complexities.get(uid) == CheckComplexity.COMPLEX ? CL_CHECKS_SEGMENT : L_CHECKS_SEGMENT;
            checkIds.computeIfAbsent(segment, key -> new LinkedHashSet<>()).add(uid.getCheckId());
            markerIds.computeIfAbsent(segment, key -> new LinkedHashSet<>()).add(marker);
        }
        Map<IFile, Map<String, Set<String>>> scopes = new java.util.LinkedHashMap<>();
        for (var entry : requested.entrySet())
        {
            long stamp = entry.getKey().getModificationStamp();
            if (stamp == IResource.NULL_STAMP)
                return false;
            Map<String, Set<String>> fileScopes = new HashMap<>();
            checkIds.forEach((segment, ids) ->
            {
                Set<String> scope = SelectedLanguageMarkers.withMarkerIds(ids, markerIds.get(segment));
                var requestedScope = entry.getValue();
                String prefix = SelectedLanguageMarkers.METHOD_PREFIX + stamp + ":limit=" + requestedScope.maxMethods() + ":";
                requestedScope.methods().forEach(method -> scope.add(prefix + method));
                fileScopes.put(segment, scope);
            });
            scopes.put(entry.getKey(), fileScopes);
        }
        if (checkIds.isEmpty())
            return false;
        boolean queued = manager.updateDerivedData((session, model) ->
        {
            scopes.forEach((file, fileScopes) -> fileScopes.forEach((segment, scope) ->
            {
                if (!markLanguageSelectedChecks(session, file, segment, scope, null, true)
                    && !markLanguageFullRebuild(session, file, segment, checkIds.get(segment)))
                    throw new IllegalStateException("Не удалось поставить проверку зависимых методов " + file.getFullPath());
            }));
        }, 0L, "comfort-documented-type-checks"); //$NON-NLS-1$
        Global.tempLog("bsl-documented-type-checks", "gateway request project=" + project.getName()
            + " modules=" + scopes.size() + " queued=" + queued);
        return queued;
    }

    static Set<String> moduleMarkerIds(IFile file)
    {
        String path = file.getFullPath().toString();
        URI uri = URI.createPlatformResourceURI(path, true);
        Set<String> ids = new LinkedHashSet<>();
        ids.add(path);
        ids.add(uri.toPlatformString(false));
        ids.add(uri.toString());
        return ids;
    }

    /** Итог штатной расширенной проверки, включая вторую фазу языковых проверок. */
    private static final class AutomaticModuleChecks extends Job
    {
        private static final String LOG = "bsl-partial-validation-notification";
        private static final Map<IDerivedDataManager, AutomaticModuleChecks> PENDING = new HashMap<>();
        private static final Map<IProgressMonitor, Worker> WORKERS = new WeakHashMap<>();
        private record Worker(AutomaticModuleChecks batch, IFile file) {}

        private final IDerivedDataManager manager;
        private final Map<String, Job> indicators = new HashMap<>();
        private final Set<IFile> completedModules = new LinkedHashSet<>();
        private final Map<IFile, ProblemSnapshot> before = new ConcurrentHashMap<>();
        private int pendingSnapshots;
        private IProject project;
        private String excluded;
        private long revision;

        private AutomaticModuleChecks(IDerivedDataManager manager)
        {
            super("Комфорт: результаты расширенной проверки модулей");
            this.manager = manager;
            setSystem(true);
        }

        private static AutomaticModuleChecks pending(IDerivedDataManager manager)
        {
            return PENDING.computeIfAbsent(manager, key ->
            {
                var batch = new AutomaticModuleChecks(key);
                batch.schedule();
                return batch;
            });
        }

        private static IDerivedDataManager manager(IProject project)
        {
            var provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
            return provider == null ? null : provider.get(project);
        }

        static synchronized void registerIndicator(Job indicator, IDerivedDataManager manager, String segment)
        {
            var batch = pending(manager);
            batch.indicators.put(segment, indicator);
            batch.revision++;
            Global.tempLog(LOG, "job registered segment=" + segment + " name=" + indicator.getName());
            indicator.addJobChangeListener(new JobChangeAdapter()
            {
                @Override public void done(IJobChangeEvent event)
                {
                    indicator.removeJobChangeListener(this);
                    synchronized (AutomaticModuleChecks.class)
                    {
                        batch.indicators.remove(segment, indicator);
                        batch.revision++;
                    }
                    // При штатном завершении сегмента EDT также отменяет его индикатор.
                    Global.tempLog(LOG, "job done segment=" + segment + " result=" + event.getResult());
                }
            });
        }

        static void workerStarted(String path, String segment, IProgressMonitor monitor)
        {
            IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(Path.fromPortableString(path));
            IProject project = file.getProject();
            var manager = manager(project);
            if (manager == null)
            {
                Global.tempLog(LOG, "module start without manager segment=" + segment + " file=" + path);
                return;
            }
            AutomaticModuleChecks batch;
            boolean capture;
            synchronized (AutomaticModuleChecks.class)
            {
                batch = pending(manager);
                batch.project = project;
                if (isManualScope(project))
                    batch.excluded = "manual";
                WORKERS.put(monitor, new Worker(batch, file));
                batch.revision++;
                capture = batch.excluded == null;
                Global.tempLog(LOG, "module start segment=" + segment + " file=" + path + " excluded=" + batch.excluded);
            }
            if (capture)
                batch.before.computeIfAbsent(file, key -> moduleSnapshots(project, Set.of(key), false).get(key));
        }

        static synchronized void workerFinished(IProgressMonitor monitor, boolean completed)
        {
            Worker worker = WORKERS.remove(monitor);
            if (worker == null)
                return;
            var batch = worker.batch();
            if (completed)
                batch.completedModules.add(worker.file());
            batch.revision++;
            Global.tempLog(LOG, "module end file=" + worker.file().getFullPath() + " completed=" + completed);
        }

        static void observe(Runnable action)
        {
            try
            {
                if (ComfortSettings.isAutomaticValidationProblemNotificationEnabled())
                    action.run();
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(LOG, "observer", failure);
            }
        }

        static void requestScope(Object scope, Object request)
        {
            IProject project = scope instanceof IProject workspaceProject ? workspaceProject : null;
            IDerivedDataManager manager = scope instanceof IDerivedDataManager derived ? derived
                : project != null ? manager(project) : null;
            if (manager == null)
                return;
            Collection<?> modules = request instanceof Collection<?> values ? values : List.of();
            AutomaticModuleChecks batch;
            boolean capture;
            synchronized (AutomaticModuleChecks.class)
            {
                batch = pending(manager);
                if (request instanceof String reason)
                    batch.excluded = reason;
                capture = batch.excluded == null && project != null && !modules.isEmpty() && !isManualScope(project);
                if (capture)
                    batch.pendingSnapshots++;
                batch.revision++;
                Global.tempLog(LOG, "request scope=" + scope + " excluded=" + batch.excluded);
            }
            if (!capture)
                return;
            try
            {
                Set<IFile> files = new LinkedHashSet<>();
                for (Object module : modules)
                {
                    IFile file = module instanceof URI uri ? ForeignModuleModel.fileOf(uri) : null;
                    if (file != null && project.equals(file.getProject()) && !batch.before.containsKey(file))
                        files.add(file);
                }
                moduleSnapshots(project, files, false).forEach(batch.before::putIfAbsent);
            }
            finally
            {
                synchronized (AutomaticModuleChecks.class)
                {
                    batch.pendingSnapshots--;
                    batch.revision++;
                }
            }
        }

        private static boolean isManualScope(IProject project)
        {
            return ACTIVE_PROJECT_CHECKS.contains(project) || ACTIVE_NAVIGATOR_VALIDATIONS.contains(project)
                || MassiveChecksExemptionHook.isManual(project);
        }

        @Override
        protected IStatus run(IProgressMonitor monitor)
        {
            String outcome = "canceled-or-timed-out";
            try
            {
                long deadline = System.currentTimeMillis() + PROJECT_WAIT_TIMEOUT_MS;
                while (!monitor.isCanceled() && System.currentTimeMillis() < deadline)
                {
                    if (!ComfortSettings.isAutomaticValidationProblemNotificationEnabled())
                    {
                        outcome = "notification-disabled";
                        return Status.OK_STATUS;
                    }
                    Thread.sleep(SETTLE_PAUSE_MS);
                    Set<IFile> checked;
                    long currentRevision;
                    IProject checkedProject;
                    String reason;
                    synchronized (AutomaticModuleChecks.class)
                    {
                        if (pendingSnapshots != 0 || !indicators.isEmpty()
                            || WORKERS.values().stream().anyMatch(worker -> worker.batch() == this))
                            continue;
                        checked = new LinkedHashSet<>(completedModules);
                        currentRevision = revision;
                        checkedProject = project;
                        reason = excluded;
                    }
                    boolean ready = manager.isComputed(L_CHECKS_SEGMENT, CL_CHECKS_SEGMENT);
                    Global.tempLog(LOG, "settle project=" + checkedProject + " revision=" + currentRevision
                        + " segmentsReady=" + ready + " excluded=" + reason);
                    if (checkedProject != null && !checkedProject.isAccessible())
                        break;
                    if (!ready)
                        continue;
                    ProblemChanges changes = reason == null && !checked.isEmpty() ? changes(checkedProject, checked) : null;
                    if (!manager.isComputed(L_CHECKS_SEGMENT, CL_CHECKS_SEGMENT))
                        continue;
                    synchronized (AutomaticModuleChecks.class)
                    {
                        if (currentRevision != revision)
                            continue;
                        if (monitor.isCanceled())
                            break;
                        PENDING.remove(manager, this);
                    }
                    IFile module = checked.size() == 1 ? checked.iterator().next() : null;
                    if (changes != null && changes.hasChanges()
                        && ComfortSettings.isAutomaticValidationProblemNotificationEnabled())
                        toastWithAction("Проверка связанных модулей",
                            "В проверенных модулях (" + checked.size() + ") изменился состав проблем: значительные "
                                + changes.text(),
                            () -> ProblemViewHook.showAutomaticModuleChecks(checkedProject, module), "Показать проблемы");
                    outcome = "completed modules=" + checked.size() + " significantChanges=" + changes;
                    return Status.OK_STATUS;
                }
                return Status.CANCEL_STATUS;
            }
            catch (InterruptedException interrupted)
            {
                Thread.currentThread().interrupt();
                return Status.CANCEL_STATUS;
            }
            catch (OperationCanceledException canceled)
            {
                return Status.CANCEL_STATUS;
            }
            catch (RuntimeException | LinkageError failure)
            {
                outcome = "failed";
                Global.tempLogException(LOG, "project=" + project, failure);
                return Status.OK_STATUS;
            }
            finally
            {
                synchronized (AutomaticModuleChecks.class)
                {
                    PENDING.remove(manager, this);
                    WORKERS.values().removeIf(worker -> worker.batch() == this);
                }
                Global.tempLog(LOG, "finish project=" + project + " status=" + outcome);
            }
        }

        private ProblemChanges changes(IProject project, Set<IFile> checked)
        {
            if (!before.keySet().containsAll(checked))
            {
                Global.tempLog(LOG, "baseline incomplete project=" + project.getName() + " checked=" + checked
                    + " captured=" + before.keySet());
                return null;
            }
            var after = moduleSnapshots(project, checked, true);
            if (!after.keySet().containsAll(checked))
                return null;
            int added = 0;
            int removed = 0;
            for (IFile file : checked)
            {
                var delta = before.get(file).changesTo(after.get(file)).significant();
                added += delta.added();
                removed += delta.removed();
            }
            return new ProblemChanges(added, removed);
        }

        private static Map<IFile, ProblemSnapshot> moduleSnapshots(IProject project, Set<IFile> files, boolean commit)
        {
            if (files.isEmpty())
                return Map.of();
            try
            {
                var manager = Global.getOsgiService(IMarkerManagerV2.class);
                if (manager == null)
                {
                    Global.tempLog(LOG, "module snapshot unavailable project=" + project.getName() + " modules=" + files);
                    return Map.of();
                }
                Map<String, Map<ProblemSnapshot.ProblemKey, Integer>> byPath = new HashMap<>();
                Set<Object> ids = new LinkedHashSet<>();
                for (IFile file : files)
                {
                    byPath.put(file.getFullPath().toString(), new HashMap<>());
                    ids.addAll(moduleMarkerIds(file));
                }
                if (commit)
                    manager.commit(List.of(project));
                try (var rows = manager.createReader(project).markers(MarkerFilter.createObjectFilter(project, ids)))
                {
                    rows.filter(marker -> ProblemIndicatorSupport.BSL_EDITOR_SOURCE.equals(marker.getSourceType())
                        && significant(marker.getSeverity())).forEach(marker ->
                    {
                        URI uri = ProblemIndicatorSupport.markerUri(marker);
                        var occurrences = uri == null ? null : byPath.get(uri.toPlatformString(true));
                        if (occurrences != null)
                            occurrences.merge(new ProblemSnapshot.ProblemKey(marker), 1, Integer::sum);
                    });
                }
                Map<IFile, ProblemSnapshot> snapshots = new HashMap<>();
                for (IFile file : files)
                    snapshots.put(file, ProblemSnapshot.fromOccurrences(byPath.get(file.getFullPath().toString())));
                Global.tempLog(LOG, "module snapshot project=" + project.getName() + " modules=" + files
                    + " final=" + commit);
                return snapshots;
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(LOG, "module snapshot project=" + project.getName() + " modules=" + files, failure);
                return Map.of();
            }
        }
    }

    /**
     * Пересчёт контекстов, отложенных шлюзом раннего бандла (большая пачка без ручного запуска).
     * Элемент — {@code {идентификатор объекта, EClass, сегмент, класс контекста}}; контекст заводится
     * заново той же перегрузкой {@code getTypedObjectContext}, что и у языковых проверок.
     *
     * @param quiet без уведомлений и без окна ручного запуска — для объектов, открытых в редакторах:
     *     шлюз пропускает их и так, а окно пропустило бы и чужую массовую пачку
     * @param settled ровно один раз: {@code true} — расчёт завершён или ни один контекст не удалось
     *     завести (повторять нечего), {@code false} — пересчёт не состоялся или прерван
     */
    public static void recomputeContexts(IProject project, List<?> contexts, boolean quiet,
        java.util.function.Consumer<Boolean> settled)
    {
        if (project == null || !project.isAccessible() || contexts == null || contexts.isEmpty())
        {
            if (!quiet)
                toast("Запустить проверки", "Нечего перепроверять: проект недоступен или список пуст."); //$NON-NLS-1$
            settled.accept(Boolean.FALSE);
            return;
        }
        if (quiet && stoppedProject(project))
        {
            settled.accept(Boolean.FALSE);
            return;
        }
        Set<String> checkIds = enabledCheckIds(project);
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null ? provider.get(project) : null;
        if (checkIds.isEmpty() || manager == null)
        {
            if (!quiet)
                toast("Запустить проверки", "Менеджер проверок недоступен или в профиле проекта " + project.getName() //$NON-NLS-1$
                    + " нет включённых проверок."); //$NON-NLS-1$
            settled.accept(Boolean.FALSE);
            return;
        }

        // Шлюз пропускает ручной запуск; окно держит цикл ожидания ниже
        if (!quiet)
        {
            resumeStoppedProject(project);
            MassiveChecksExemptionHook.openManualWindow(project);
        }
        int[] marked = { 0 };
        long unpreparedSince = System.currentTimeMillis();
        boolean scheduled = manager.updateDerivedData(new IDerivedDataUpdate()
        {
            @Override
            public void update(IContextCollectingSession session, IBmModel model)
            {
                for (Object item : contexts)
                {
                    if (item instanceof Object[] entry && (entry.length == 4 || entry.length == 5)
                        && markStoredContext(session, entry, checkIds))
                        marked[0]++;
                }
            }
        }, 0L, "comfort-recompute-checks"); //$NON-NLS-1$
        Debug.log("отложенные контексты: всего=" + contexts.size() + ", помечено=" + marked[0] //$NON-NLS-1$ //$NON-NLS-2$
            + (quiet ? ", открытые" : "")); //$NON-NLS-1$ //$NON-NLS-2$
        if (!scheduled || marked[0] == 0)
        {
            if (!quiet)
                toast("Запустить проверки", "Не удалось запланировать пересчет отложенных проверок проекта " //$NON-NLS-1$
                    + project.getName() + "."); //$NON-NLS-1$
            settled.accept(Boolean.valueOf(scheduled));
            return;
        }
        Map<Object, Long> durationsBefore = CheckDurations.snapshot();
        manager.applyForcedUpdates();
        long startMs = System.currentTimeMillis();
        if (!quiet)
            toast("Запустить проверки", "Запущен пересчет отложенных проверок проекта " + project.getName() //$NON-NLS-1$
                + ". По окончании будет показано уведомление.");

        Job job = Job.create("Комфорт: пересчет отложенных проверок", monitor -> //$NON-NLS-1$
        {
            // Счёт объектов читает модель — здесь, а не в потоке UI нажатия «Запустить»
            int count = quiet ? 0 : countContextObjects(project, contexts);
            String label = "объектов проекта " + project.getName() + " (" + count + ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            long deadline = System.currentTimeMillis() + PROJECT_WAIT_TIMEOUT_MS;
            boolean completed = false;
            try
            {
                while (!monitor.isCanceled() && System.currentTimeMillis() < deadline)
                {
                    if (!quiet)
                        MassiveChecksExemptionHook.openManualWindow(project);
                    if (!manager.waitAllComputations(WAIT_COMPLETION_TIMEOUT_MS))
                        continue;
                    // Конец расчёта — до паузы проверки затишья
                    long endMs = System.currentTimeMillis();
                    Thread.sleep(SETTLE_PAUSE_MS);
                    if (manager.isIdle())
                    {
                        completed = true;
                        settled.accept(Boolean.TRUE);
                        if (quiet)
                            break;
                        int[] counts = errorsAndWarnings(projectProblemInfo(project, Set.of()));
                        toastWithAction("Запустить проверки", "Завершен пересчет проверок " + label //$NON-NLS-1$
                            + " за " + LongOperationNotifyHook.formatDuration(endMs - startMs) //$NON-NLS-1$
                            + ". В проекте ошибок: " + counts[0] + ", предупреждений: " + counts[1] //$NON-NLS-1$ //$NON-NLS-2$
                            + DynamicFeatureAccessComputerHook.unpreparedCommonModuleSummary(unpreparedSince)
                            + CheckDurations.top(durationsBefore, project, endMs - startMs),
                            () -> ProblemViewMarkers.showChecked(project, List.of(), Set.of()),
                            "Показать результаты"); //$NON-NLS-1$
                        break;
                    }
                }
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
            }
            finally
            {
                if (!completed)
                    settled.accept(Boolean.FALSE);
            }
            return org.eclipse.core.runtime.Status.OK_STATUS;
        });
        job.setSystem(quiet);
        job.schedule();
    }

    @SuppressWarnings("unchecked")
    private static boolean stoppedProject(IProject project)
    {
        Object callback = System.getProperties().get("tormozit.derivedCancel.projectStopped");
        return callback instanceof Predicate<?> predicate && ((Predicate<Object>) predicate).test(project);
    }

    @SuppressWarnings("unchecked")
    static void resumeStoppedProject(IProject project)
    {
        if (System.getProperties().get("tormozit.derivedCancel.resumeProject") instanceof Consumer<?> resume)
            ((Consumer<Object>) resume).accept(project);
    }

    /**
     * Сколько объектов метаданных за отложенными контекстами: сам объект и его модули — один объект,
     * форма — отдельный. Ключ — папка объекта или формы; модель читается, поэтому не в потоке UI.
     */
    public static int countContextObjects(IProject project, List<?> contexts)
    {
        Set<String> objects = new HashSet<>();
        List<Long> bmIds = new ArrayList<>();
        for (Object item : contexts)
        {
            if (!(item instanceof Object[] entry) || entry.length == 0)
                continue;
            if (entry[0] instanceof String path)
                objects.add(objectKey(path));
            else if (entry[0] instanceof Long id)
                bmIds.add(id);
        }
        if (!bmIds.isEmpty())
            objects.addAll(bmObjectKeys(project, bmIds).values());
        return objects.size();
    }

    /**
     * {@code /Проект/src/Тип/Имя/…} → {@code /Проект/src/Тип/Имя}; форма — отдельный объект
     * ({@code …/Имя/Forms/Форма}), корень конфигурации — {@code /Проект/src/Configuration}. Тот же
     * ключ у порога шлюза в раннем бандле.
     */
    static String objectKey(String path)
    {
        String[] parts = path.split("/"); //$NON-NLS-1$
        int depth = parts.length > 3 && "Configuration".equals(parts[3]) ? 4 //$NON-NLS-1$
            : parts.length > 7 && "Forms".equals(parts[5]) ? 7 : 5; //$NON-NLS-1$
        return String.join("/", java.util.Arrays.copyOf(parts, Math.min(depth, parts.length))); //$NON-NLS-1$
    }

    /** Ключи объектов по BM-идентификаторам: верхний объект → его файл → папка объекта. */
    static Map<Long, String> bmObjectKeys(IProject project, List<Long> ids)
    {
        Map<Long, String> keys = new java.util.HashMap<>();
        IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = models != null ? models.getModel(project) : null;
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        try
        {
            if (model != null && lookup != null)
            {
                model.executeReadonlyTask(new AbstractBmTask<Void>("comfort.countDeferredObjects") //$NON-NLS-1$
                {
                    @Override
                    public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        for (Long id : ids)
                        {
                            IBmObject object = transaction.getObjectById(id.longValue());
                            IBmObject top = object == null || object.bmIsTop() ? object : object.bmGetTopObject();
                            IFile file = top instanceof EObject eObject ? lookup.getPlatformResource(eObject) : null;
                            keys.put(id, file != null
                                ? objectKey(URI.createPlatformResourceURI(file.getFullPath().toString(), true)
                                    .toPlatformString(false))
                                : "bm:" + (top != null ? top.bmGetId() : id)); //$NON-NLS-1$
                        }
                        return null;
                    }
                }, true);
                return keys;
            }
        }
        catch (RuntimeException e)
        {
            Debug.log("счёт отложенных объектов: " + e); //$NON-NLS-1$
        }
        keys.clear();
        ids.forEach(id -> keys.put(id, "bm:" + id)); //$NON-NLS-1$
        return keys;
    }

    /** Отложенный контекст заново: BM-объект — по числовому идентификатору, модуль — по пути файла. */
    private static boolean markStoredContext(IContextCollectingSession session, Object[] entry, Set<String> checkIds)
    {
        try
        {
            Method method = entry[0] instanceof Long
                ? IContextCollectingSession.class.getMethod("getTypedObjectContext", //$NON-NLS-1$
                    long.class, EClass.class, String.class, Class.class)
                : IContextCollectingSession.class.getMethod("getTypedObjectContext", //$NON-NLS-1$
                    Object.class, EClass.class, String.class, Class.class);
            Object ctx = method.invoke(session, entry[0], entry[1], entry[2], entry[3]);
            if (entry.length == 5 && entry[4] instanceof Set<?> saved && ctx instanceof IObjectDerivedDataContext typed)
            {
                if (typed.isFullRebuild())
                    return true;
                Set<String> ids = new LinkedHashSet<>();
                for (Object value : saved)
                    if (value instanceof String id && (checkIds.contains(id) || id.startsWith(SelectedLanguageMarkers.PREFIX)
                        || id.startsWith(SelectedLanguageMarkers.METHOD_PREFIX)))
                        ids.add(id);
                if (!java.util.Collections.disjoint(ids, checkIds))
                {
                    typed.setInactive(false);
                    ctx.getClass().getMethod("addCheckIds", Set.class).invoke(ctx, ids);
                    return true;
                }
            }
            return markContextFullRebuild(ctx, checkIds);
        }
        catch (Exception e)
        {
            Debug.log("отложенный контекст " + entry[2] + " " + entry[0] + ": " + e); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> deferredResultTokens(IProject project, Set<String> checkIds)
    {
        Object bridge = System.getProperties().get("tormozit.checkRecompute.event.results");
        if (!(bridge instanceof java.util.function.Function<?, ?> function))
            return Map.of();
        Map<String, String> snapshot = (Map<String, String>) ((java.util.function.Function<Object[], Object>) function)
            .apply(new Object[] { "snapshot", String.valueOf(project) });
        Map<String, String> tokens = new java.util.HashMap<>();
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        if (repository == null)
            return Map.of();
        for (var entry : snapshot.entrySet())
        {
            int separator = entry.getKey().indexOf('\t');
            if (separator < 0)
                continue;
            String id = entry.getKey().substring(separator + 1);
            if (!checkIds.isEmpty() && !checkIds.contains(id))
                continue;
            CheckUid uid = new CheckUid(id, entry.getKey().substring(0, separator));
            if (!repository.toUid(id, project).contains(uid))
                continue;
            var settings = repository.getSettings(uid, project);
            if (settings != null && settings.isEnabled())
                tokens.put(entry.getKey(), entry.getValue());
        }
        return Map.copyOf(tokens);
    }

    @SuppressWarnings("unchecked")
    private static void completeDeferredResults(IProject project, Map<String, String> tokens)
    {
        if (tokens.isEmpty())
            return;
        Object bridge = System.getProperties().get("tormozit.checkRecompute.event.results");
        if (bridge instanceof java.util.function.Function<?, ?> function)
            ((java.util.function.Function<Object[], Object>) function)
                .apply(new Object[] { "complete", String.valueOf(project), tokens });
    }

    private static final class ProjectResets
    {
        private final Map<Object, Boolean> counted = new WeakHashMap<>();
        private int total;

        synchronized void record(Object monitor)
        {
            if (counted.putIfAbsent(monitor, Boolean.TRUE) == null)
                total++;
        }

        synchronized int count()
        {
            return total;
        }

        synchronized String suffix()
        {
            int lastTwo = total % 100;
            String noun = lastTwo >= 11 && lastTwo <= 14 ? "сбросов" : switch (total % 10)
            {
                case 1 -> "сброс";
                case 2, 3, 4 -> "сброса";
                default -> "сбросов";
            };
            return " (" + total + " " + noun + ")";
        }
    }

    private record FullCheckTiming(String project, long runStartMs)
    {
        private static final String LOG = "full-project-validation-timing";

        void log(String phase, String details)
        {
            Runtime runtime = Runtime.getRuntime();
            long cpuMs = ProcessHandle.current().info().totalCpuDuration().map(java.time.Duration::toMillis).orElse(-1L);
            Global.tempLog(LOG, "pid=" + ProcessHandle.current().pid() + " run=" + runStartMs + " project=" + project
                + " phase=" + phase + " elapsedMs=" + (System.currentTimeMillis() - runStartMs)
                + " processCpuMs=" + cpuMs + " heapUsedBytes=" + (runtime.totalMemory() - runtime.freeMemory())
                + " heapCommittedBytes=" + runtime.totalMemory() + details);
        }

        void logChecks(Map<Object, Long> before)
        {
            Map<String, Long> elapsed = new java.util.TreeMap<>();
            CheckDurations.snapshot().forEach((key, nanos) -> {
                long delta = nanos - before.getOrDefault(key, 0L);
                if (delta > 0 && key instanceof ICheck<?> check)
                {
                    String id = check.getCheckId();
                    elapsed.merge(id == null ? check.getClass().getName() : id, delta, Long::sum);
                }
            });
            // Счётчики EDT общие для JVM. Включают ожидания внутри вызова и работу параллельных потоков.
            for (var entry : elapsed.entrySet())
                Global.tempLog(LOG, "pid=" + ProcessHandle.current().pid() + " run=" + runStartMs + " project=" + project
                    + " phase=check-time check=" + entry.getKey() + " jvmCheckElapsedUs=" + entry.getValue() / 1_000);
        }
    }

    /**
     * Ждёт завершения проверки проекта. Ожидание идёт отрезками: полная проверка большой
     * конфигурации длится куда дольше {@link #WAIT_COMPLETION_TIMEOUT_MS}, а отменить задачу
     * пользователь должен мочь в любой момент.
     */
    private static boolean notifyProjectComplete(IDerivedDataManager manager, IProject project,
        Set<String> checkIds, ProblemSnapshot before, long startMs, Map<Object, Long> durationsBefore,
        IProgressMonitor monitor, AtomicBoolean canceled, ProjectResets resets, FullCheckTiming timing)
    {
        long deadline = System.currentTimeMillis() + PROJECT_WAIT_TIMEOUT_MS;
        long endMs;
        int polls = 0;
        int idleWindows = 0;
        long settleNs = 0;
        try
        {
            while (true)
            {
                if (monitor.isCanceled() || canceled != null && canceled.get())
                    return false;
                MassiveChecksExemptionHook.openManualWindow(project);
                if (System.currentTimeMillis() > deadline)
                {
                    if (timing != null)
                        timing.log("wait-timeout", " polls=" + polls + " idleWindows=" + idleWindows);
                    toast("Запустить проверки", "Проверка проекта " + project.getName() //$NON-NLS-1$
                        + " не завершилась за " + (PROJECT_WAIT_TIMEOUT_MS / 60_000) + " мин."); //$NON-NLS-1$ //$NON-NLS-2$
                    return false;
                }
                polls++;
                if (!manager.waitAllComputations(canceled == null ? WAIT_COMPLETION_TIMEOUT_MS : 1_000L))
                {
                    if (timing != null && polls % 5 == 0)
                        timing.log("waiting", " polls=" + polls + " idleWindows=" + idleWindows
                            + " rescheduled=" + resets.count());
                    continue;
                }
                endMs = System.currentTimeMillis();
                // Проверка идёт волнами: за паузой приходит следующая пачка объектов, и счёт
                // сразу после первого затишья выходит заниженным
                idleWindows++;
                long settleStarted = System.nanoTime();
                Thread.sleep(SETTLE_PAUSE_MS);
                settleNs += System.nanoTime() - settleStarted;
                if (monitor.isCanceled() || canceled != null && canceled.get())
                    return false;
                if (manager.isIdle())
                    break;
            }
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return false;
        }

        if (monitor.isCanceled() || canceled != null && canceled.get())
            return false;
        if (timing != null)
        {
            timing.log("validation-settled", " lastIdleElapsedMs=" + (endMs - startMs) + " polls=" + polls
                + " idleWindows=" + idleWindows + " settleMs=" + settleNs / 1_000_000);
            timing.logChecks(durationsBefore);
            timing.log("check-times-read", "");
        }
        String counts = projectProblemSummary(project, checkIds, before);
        if (timing != null)
            timing.log("markers-after-read", "");
        if (monitor.isCanceled() || canceled != null && canceled.get())
            return false;
        showProjectCheckCompletion(project, "Завершен пересчет " + checkCount(checkIds) + " проверок проекта " //$NON-NLS-1$
            + project.getName() + " за " + LongOperationNotifyHook.formatDuration(endMs - startMs) //$NON-NLS-1$
            + (resets == null ? "" : resets.suffix()), counts, startMs, endMs, durationsBefore, Set.of());
        return true;
    }

    static LongConsumer selectedProjectCompletion(IProject project, Set<CheckUid> selected)
    {
        long startMs = System.currentTimeMillis();
        Map<Object, Long> durationsBefore = CheckDurations.snapshot();
        Set<String> checkIds = selected.stream().map(CheckUid::getCheckId).collect(Collectors.toUnmodifiableSet());
        var before = projectProblemSnapshot(project, checkIds);
        int selectedCount = selected.size();
        return endMs -> showProjectCheckCompletion(project,
            "Завершена выборочная проверка проекта " + project.getName() + " за "
                + LongOperationNotifyHook.formatDuration(endMs - startMs) + ". Выбрано проверок — " + selectedCount,
            projectProblemSummary(project, checkIds, before), startMs, endMs, durationsBefore, checkIds);
    }

    private static void showProjectCheckCompletion(IProject project, String message, String counts,
        long startMs, long endMs, Map<Object, Long> durationsBefore, Set<String> durationCheckIds)
    {
        toastWithAction("Запустить проверки", message //$NON-NLS-1$
            + ". " + counts //$NON-NLS-1$
            + DynamicFeatureAccessComputerHook.unpreparedCommonModuleSummary(startMs)
            + CheckDurations.top(durationsBefore, project, endMs - startMs, durationCheckIds),
            () -> ProblemViewMarkers.showChecked(project, List.of(), Set.of()), "Показать результаты"); //$NON-NLS-1$
    }

    /**
     * Проблемы всего проекта — из того же источника, что и шапка панели.
     * <p>
     * Считать потоком маркеров под отбором проекта нельзя: числа выходят заниженными. У менеджера
     * маркеров есть готовый агрегат {@link IMarkerInfo} с количеством по каждой критичности —
     * именно из него {@code MarkerStats} панели строит «Ошибок / Предупреждений».
     */
    private static String checkCount(Set<String> checkIds)
    {
        return checkIds.isEmpty() ? "всех" : String.valueOf(checkIds.size()); //$NON-NLS-1$
    }

    /** Пустой набор — все проблемы проекта; иначе только маркеры указанных проверок (по их коду). */
    private static IMarkerInfo projectProblemInfo(IProject project, Set<String> checkIds)
    {
        IMarkerInfo info;
        if (checkIds.isEmpty())
        {
            IMarkerManager markerManager = Global.getOsgiService(IMarkerManager.class);
            info = markerManager != null ? markerManager.getMarkerInfo(project) : null;
        }
        else
        {
            IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
            MarkerFilter filter = projectProblemFilter(project, checkIds);
            if (markers == null || filter == null)
                return null;
            info = markers.createReader(project).getMarkerInfo(filter);
        }
        return info;
    }

    private static MarkerFilter projectProblemFilter(IProject project, Set<String> checkIds)
    {
        MarkerFilter filter = MarkerFilter.createProjectFilter(project);
        if (checkIds.isEmpty())
            return filter;
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        if (repository == null)
            return null;
        for (String id : checkIds)
        {
            Set<CheckUid> uids = repository.toUid(id, project);
            // Внутренние проверки BSL без CheckUid пишут в маркер свой код.
            if (uids.isEmpty())
                filter.addValue(MarkerIndex.CHECK_ID, id);
            for (CheckUid uid : uids)
            {
                String code = repository.getShortUid(uid, project);
                if (code != null)
                    filter.addValue(MarkerIndex.CHECK_ID, code);
            }
        }
        return filter;
    }

    private static ProblemSnapshot projectProblemSnapshot(IProject project, Set<String> checkIds)
    {
        return ProblemSnapshot.capture(project, () -> projectProblemFilter(project, checkIds), true);
    }

    private static String projectProblemSummary(IProject project, Set<String> checkIds, ProblemSnapshot before)
    {
        var after = before == null ? null : projectProblemSnapshot(project, checkIds);
        return ProblemSnapshot.format(ProblemTotals.of(projectProblemInfo(project, checkIds)), before, after);
    }

    private static boolean significant(MarkerSeverity severity)
    {
        return severity == MarkerSeverity.ERRORS || severity == MarkerSeverity.BLOCKER
            || severity == MarkerSeverity.CRITICAL || severity == MarkerSeverity.MAJOR;
    }

    private record ProblemTotals(int significant, int other)
    {
        static ProblemTotals of(IMarkerInfo info)
        {
            return info == null ? new ProblemTotals(0, 0) : new ProblemTotals(
                info.getCount(MarkerSeverity.ERRORS) + info.getCount(MarkerSeverity.BLOCKER)
                    + info.getCount(MarkerSeverity.CRITICAL) + info.getCount(MarkerSeverity.MAJOR),
                info.getCount(MarkerSeverity.MINOR) + info.getCount(MarkerSeverity.TRIVIAL));
        }
    }

    private record ProblemChanges(int added, int removed)
    {
        boolean hasChanges()
        {
            return added != 0 || removed != 0;
        }

        String text()
        {
            return "+" + added + "-" + removed;
        }
    }

    private record ProblemDelta(ProblemChanges significant, ProblemChanges other) {}

    private record ProblemSnapshot(Map<ProblemKey, Integer> occurrences, ProblemTotals totals)
    {
        private static final String LOG = "manual-check-problem-delta";

        private record ProblemKey(Object objectId, Object sourceId, String source, String check, int feature,
            String message, String anchor, boolean significant)
        {
            ProblemKey(Marker marker)
            {
                this(marker.getMarkerObjectId(), marker.getSourceObjectId(), marker.getSourceType(), marker.getCheckId(),
                    marker.getFeatureId(), marker.getMessage(), marker.getExtraInfo().get(Activator.MARKER_ANCHOR),
                    ComfortCheckRecompute.significant(marker.getSeverity()));
            }
        }

        static ProblemSnapshot capture(IProject project, java.util.function.Supplier<MarkerFilter> scope, boolean commit)
        {
            try
            {
                var manager = Global.getOsgiService(IMarkerManagerV2.class);
                MarkerFilter filter = scope.get();
                if (manager == null || filter == null)
                {
                    Global.tempLog(LOG, "snapshot unavailable project=" + project.getName() + " filter=" + filter);
                    return null;
                }
                if (commit)
                    manager.commit(List.of(project));
                var reader = manager.createReader(project);
                Map<ProblemKey, Integer> markers = new HashMap<>();
                try (var rows = reader.markers(filter))
                {
                    rows.filter(marker -> marker.getSeverity() != null && marker.getSeverity() != MarkerSeverity.NONE)
                        .forEach(marker -> markers.merge(new ProblemKey(marker), 1, Integer::sum));
                }
                var snapshot = fromOccurrences(markers);
                var expected = ProblemTotals.of(reader.getMarkerInfo(filter));
                boolean complete = snapshot.totals().equals(expected);
                Global.tempLog(LOG, "snapshot project=" + project.getName() + " filter=" + filter + " commit=" + commit
                    + " rows=" + snapshot.totals() + " totals=" + expected + " complete=" + complete);
                return complete ? snapshot : null;
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(LOG, "snapshot project=" + project.getName(), failure);
                return null;
            }
        }

        static ProblemSnapshot fromOccurrences(Map<ProblemKey, Integer> markers)
        {
            int significant = 0;
            int other = 0;
            for (var entry : markers.entrySet())
            {
                if (entry.getKey().significant())
                    significant += entry.getValue();
                else
                    other += entry.getValue();
            }
            return new ProblemSnapshot(markers, new ProblemTotals(significant, other));
        }

        ProblemDelta changesTo(ProblemSnapshot after)
        {
            int sameSignificant = 0;
            int sameOther = 0;
            for (var entry : after.occurrences.entrySet())
            {
                int same = Math.min(occurrences.getOrDefault(entry.getKey(), 0), entry.getValue());
                if (entry.getKey().significant())
                    sameSignificant += same;
                else
                    sameOther += same;
            }
            return new ProblemDelta(
                new ProblemChanges(after.totals.significant() - sameSignificant, totals.significant() - sameSignificant),
                new ProblemChanges(after.totals.other() - sameOther, totals.other() - sameOther));
        }

        static String format(ProblemTotals totals, ProblemSnapshot before, ProblemSnapshot after)
        {
            String heading = "Проблемы: значительные " + totals.significant();
            if (before == null || after == null || !after.totals.equals(totals))
                return heading + ", прочие " + totals.other();
            var delta = before.changesTo(after);
            return heading + " (" + delta.significant().text() + "), прочие " + totals.other()
                + " (" + delta.other().text() + ")";
        }
    }

    /** Деление как в {@code MarkerStats} панели: ошибки — ERRORS, предупреждения — BLOCKER…TRIVIAL. */
    private static int[] errorsAndWarnings(IMarkerInfo info)
    {
        if (info == null)
            return new int[] { 0, 0 };

        int warnings = 0;
        for (MarkerSeverity severity : new MarkerSeverity[] { MarkerSeverity.BLOCKER, MarkerSeverity.CRITICAL,
            MarkerSeverity.MAJOR, MarkerSeverity.MINOR, MarkerSeverity.TRIVIAL })
        {
            warnings += info.getCount(severity);
        }
        return new int[] { info.getCount(MarkerSeverity.ERRORS), warnings };
    }

    /**
     * Перезапускает все включённые в профиле проверки для указанных объектов проекта.
     *
     * @param project проект объектов; {@code null} — ничего не делать
     * @param objects объекты (обычно top-объекты метаданных); не-BM объекты пропускаются
     */
    public static void recomputeObjects(IProject project, Collection<? extends EObject> objects)
    {
        recomputeObjects(project, objects, false, false);
    }

    static void recomputeNavigatorObjects(IProject project, Collection<? extends EObject> objects, boolean trackSingleModule)
    {
        recomputeObjects(project, objects, true, trackSingleModule);
    }

    private static void recomputeObjects(IProject project, Collection<? extends EObject> objects,
        boolean fromNavigator, boolean trackSingleModule)
    {
        try
        {
            recomputeObjectsBody(project, objects, fromNavigator, trackSingleModule);
        }
        catch (Throwable t)
        {
            toast("Запустить проверки", "Ошибка при запуске проверки: " + t.getClass().getSimpleName() //$NON-NLS-1$
                + (t.getMessage() != null ? " — " + t.getMessage() : "")); //$NON-NLS-1$
        }
    }

    /**
     * То же, что {@link #recomputeObjects}, но сначала в фоне дожидается затишья менеджера
     * производных данных. Нужно там, где перепроверку запускает не пользователь, а сам плагин
     * сразу после изменения файлов проекта: ЕДТ в этот момент ещё перечитывает изменённое, и
     * немедленный запуск упирается в «Предыдущая перепроверка ещё выполняется». Расчёт производных
     * данных идёт вне заданий Eclipse, поэтому в панели фоновых задач его не видно.
     *
     * @param project проект объектов; {@code null} — ничего не делать
     * @param objects объекты для перепроверки
     */
    public static void recomputeObjectsWhenIdle(IProject project, Collection<? extends EObject> objects)
    {
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null && project != null ? provider.get(project) : null;
        if (manager == null)
        {
            recomputeObjects(project, objects);
            return;
        }
        Job job = Job.create("Комфорт: ожидание перед перепроверкой", monitor -> //$NON-NLS-1$
        {
            long deadline = System.currentTimeMillis() + WAIT_COMPLETION_TIMEOUT_MS;
            try
            {
                // Расчёт идёт волнами: после затишья может прийти следующая пачка
                while (!manager.isIdle())
                {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0 || monitor.isCanceled())
                        break;
                    manager.waitAllComputations(left);
                }
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return org.eclipse.core.runtime.Status.CANCEL_STATUS;
            }
            if (!monitor.isCanceled())
                recomputeObjects(project, objects);
            return org.eclipse.core.runtime.Status.OK_STATUS;
        });
        job.setSystem(true);
        job.schedule();
    }

    /**
     * Перепроверяет текст указанных модулей только переданными проверками обычной сложности.
     * Вызывающий поток блокируется до конца расчёта. После успешного завершения
     * {@code onComplete} выполняется в потоке интерфейса.
     * <p>
     * Полная перепроверка здесь не ставится: при ней языковой сегмент считает все свои проверки,
     * а не переданный набор. Проверка встаёт в текущий конвейер и не ждёт, пока он освободится.
     *
     * @return {@code false}, если проверку не удалось запланировать или она не завершилась
     */
    public static boolean recomputeModuleChecks(IProject project, Collection<IFile> moduleFiles,
        Set<String> checkIds, Runnable onComplete)
    {
        if (project == null || !project.isAccessible() || moduleFiles == null || moduleFiles.isEmpty()
            || checkIds == null || checkIds.isEmpty())
            return false;
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null ? provider.get(project) : null;
        if (manager == null)
            return false;
        List<IFile> files = new ArrayList<>();
        for (IFile file : moduleFiles)
            if (file != null && file.isAccessible())
                files.add(file);
        if (files.isEmpty())
            return false;
        // Ручной запуск не должен глушиться режимом «Отключить массовые проверки».
        MassiveChecksExemptionHook.openManualWindow(project);
        if (!queueModuleChecks(manager, files, checkIds, "comfort-common-module-assign")) //$NON-NLS-1$
            return false;
        long deadline = System.currentTimeMillis() + PROJECT_WAIT_TIMEOUT_MS;
        try
        {
            while (true)
            {
                MassiveChecksExemptionHook.openManualWindow(project);
                if (System.currentTimeMillis() > deadline)
                    return false;
                if (!manager.waitAllComputations(WAIT_COMPLETION_TIMEOUT_MS))
                    continue;
                // Следующая пачка может стартовать сразу после затишья.
                Thread.sleep(SETTLE_PAUSE_MS);
                if (manager.isIdle())
                    break;
            }
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return false;
        }
        if (onComplete != null)
        {
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(onComplete);
        }
        return true;
    }

    /** Ставит проверки конкретных модулей в очередь, без ожидания и исключения из массового режима. */
    static boolean queueModuleChecks(IProject project, Collection<IFile> files, Set<String> checkIds)
    {
        if (project == null || !project.isAccessible() || files.isEmpty() || checkIds.isEmpty())
            return false;
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null ? provider.get(project) : null;
        List<IFile> accessible = files.stream().filter(file -> project.equals(file.getProject()) && file.isAccessible())
            .toList();
        return manager != null && !accessible.isEmpty()
            && queueModuleChecks(manager, accessible, checkIds, "comfort-form-dynamic-names"); //$NON-NLS-1$
    }

    private static boolean queueModuleChecks(IDerivedDataManager manager, Collection<IFile> files,
        Set<String> checkIds, String group)
    {
        int[] marked = { 0 };
        boolean scheduled = manager.updateDerivedData((session, model) ->
        {
            for (IFile file : files)
                if (markLanguageSelectedChecks(session, file, L_CHECKS_SEGMENT, checkIds))
                    marked[0]++;
        }, 0L, group);
        return scheduled && marked[0] != 0;
    }

    private static void recomputeObjectsBody(IProject project, Collection<? extends EObject> objects,
        boolean fromNavigator, boolean trackSingleModule)
    {
        if (project == null || objects == null || objects.isEmpty())
        {
            toast("Запустить проверки", "Не выбран объект для проверки."); //$NON-NLS-1$
            return;
        }

        Set<String> checkIds = enabledCheckIds(project);
        if (checkIds.isEmpty())
        {
            toast("Запустить проверки", //$NON-NLS-1$
                "В профиле проекта нет включённых проверок — перепроверять нечего.");
            return;
        }

        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider != null ? provider.get(project) : null;
        if (manager == null)
        {
            toast("Запустить проверки", "Менеджер проверок недоступен для проекта " + project.getName() + "."); //$NON-NLS-1$
            return;
        }

        if (ACTIVE_NAVIGATOR_VALIDATIONS.contains(project) || !manager.isIdle())
        {
            toast("Запустить проверки", //$NON-NLS-1$
                "Предыдущая перепроверка ещё выполняется. Повторите через несколько секунд.");
            return;
        }

        // Источники — как пришли из UI (для формы это BasicForm/DocumentFormImpl).
        // Form.model.Form резолвим только внутри updateDerivedData.
        List<EObject> sources = new ArrayList<>();
        for (EObject object : objects)
        {
            if (object == null)
                continue;
            if (object instanceof IBmObject || object instanceof BasicForm)
                sources.add(object);
        }
        if (sources.isEmpty())
        {
            toast("Запустить проверки", "Выбранный элемент нельзя точечно перепроверить."); //$NON-NLS-1$
            return;
        }

        String objectsLabel = describeObjects(sources);

        // Языковые проверки ставятся по пути файла одним списком обычных и расширенных проверок.
        List<IFile> moduleFiles = collectModuleFiles(sources);
        Set<String> languageCheckIds = moduleFiles.isEmpty() ? Set.of() : enabledLanguageCheckIds(project);
        // Отмена Job передаётся непосредственно проверке. Отмена рабочего потока EDT означает повтор контекста.
        boolean runModulesInJob = fromNavigator && trackSingleModule && sources.size() == 1 && !languageCheckIds.isEmpty();
        IFile trackedModule = runModulesInJob
            ? ModuleCheckOrder.longestModule(moduleFiles) : null;
        NavigatorLanguageValidation languageValidation = runModulesInJob
            ? NavigatorLanguageValidation.create(languageCheckIds, moduleFiles, trackedModule) : null;
        if (runModulesInJob && languageValidation == null)
        {
            toast("Запустить проверки", "Проверка модулей недоступна для проекта " + project.getName() + ".");
            return;
        }
        toast("Запустить проверки", //$NON-NLS-1$
            "Запущен пересчет всех проверок " + objectsLabel
                + " с вложенными. По окончании будет показано уведомление.");
        boolean traceLanguageChecks = objectsLabel.contains("ВыгрузкаЗагрузкаДанныхXML");

        // Режим «Отключить массовые проверки» не должен глушить то, что пользователь запросил сам.
        MassiveChecksExemptionHook.openManualWindow(project);

        List<IBmObject> targets = new ArrayList<>();
        Set<Long> targetIds = new HashSet<>();
        Set<Object> baselineTopIds = new LinkedHashSet<>();
        ProblemSnapshot[] before = { null };
        int[] marked = { 0 };
        List<IFile> modulesToQueue = runModulesInJob ? List.of() : moduleFiles;
        try (var navigatorChecks = fromNavigator && !runModulesInJob && !languageCheckIds.isEmpty()
            ? new NavigatorModuleChecks() : null)
        {
            boolean scheduled = manager.updateDerivedData(new IDerivedDataUpdate()
            {
                @Override
                public void update(IContextCollectingSession session, IBmModel model)
                {
                    for (EObject source : sources)
                    {
                        for (EObject item : expandToCheckItems(source))
                        {
                            EObject target = toCheckTarget(item);
                            if (!(target instanceof IBmObject bmObject))
                                continue;
                            long id = bmObject.bmGetId();
                            if (!targetIds.add(id))
                                continue;
                            targets.add(bmObject);
                        }
                    }

                    if (!targets.isEmpty())
                        before[0] = ProblemSnapshot.capture(project, () ->
                        {
                            baselineTopIds.addAll(checkedTopIds(project, targets, sources));
                            return baselineTopIds.isEmpty() ? null : objectProblemFilter(project, baselineTopIds);
                        }, false);

                    for (IBmObject target : targets)
                    {
                        boolean okM = markSegmentFullRebuild(session, target, M_CHECKS_SEGMENT, checkIds);
                        boolean okCm = markSegmentFullRebuild(session, target, CM_CHECKS_SEGMENT, checkIds);
                        if (okM || okCm)
                            marked[0]++;
                    }

                    for (IFile moduleFile : modulesToQueue)
                    {
                        // При fullRebuild сегмент подставляет свой список вместо переданного.
                        boolean queued = !languageCheckIds.isEmpty()
                            && markLanguageSelectedChecks(session, moduleFile, L_CHECKS_SEGMENT, languageCheckIds,
                                navigatorChecks);
                        if (traceLanguageChecks)
                            Global.tempLog("bsl-warning-count", "queue module=" + moduleFile.getFullPath()
                                + " segment=" + L_CHECKS_SEGMENT + " checks=" + languageCheckIds + " queued=" + queued);
                        if (queued)
                            marked[0]++;
                    }
                }
            }, 0L, "comfort-recompute-checks"); //$NON-NLS-1$
            if (!scheduled)
            {
                toast("Запустить проверки", "Не удалось запланировать перепроверку " + objectsLabel + "."); //$NON-NLS-1$
                return;
            }
            if (targets.isEmpty())
            {
                toast("Запустить проверки", "Не удалось определить объект проверки для " + objectsLabel + "."); //$NON-NLS-1$
                return;
            }
            if (marked[0] == 0 && !runModulesInJob)
            {
                toast("Запустить проверки", //$NON-NLS-1$
                    "Не удалось пометить проверки для " + objectsLabel + " — перепроверка не запущена.");
                return;
            }
            Map<Object, Long> durationsBefore = CheckDurations.snapshot();
            long sinceMs = System.currentTimeMillis();
            manager.applyForcedUpdates();
            notifyWhenComplete(manager, project, objectsLabel, sources, targets, durationsBefore, sinceMs,
                navigatorChecks, languageValidation, baselineTopIds, before[0]);
        }
    }

    /**
     * Разбор привязки маркеров проверенного объекта — в журнал «Комфорт» и только при включённом
     * флажке «Вести журнал»: проход идёт по всем маркерам проекта.
     * <p>
     * Нужен потому, что запрос маркеров по идентификатору объекта возвращает не всё, что панель
     * показывает для того же объекта. В строке видно все четыре привязки маркера
     * ({@code markerObjectId}, {@code topObjectId}, {@code sourceObjectId},
     * {@code sourceObjectTopObjectId}) — по ним и определяется, каким полем зацеплена
     * недосчитанная проблема.
     */
    private static void logRelatedMarkers(IMarkerManager markerManager, IProject project,
        Collection<Object> objectIds, Collection<? extends EObject> sources)
    {
        if (!Global.isLogEnabled())
            return;
        try
        {
            String name = null;
            for (EObject source : sources)
            {
                if (source instanceof MdObject md && md.getName() != null)
                {
                    name = md.getName();
                    break;
                }
            }
            if (name == null)
                return;

            int shown = 0;
            for (Marker marker : markerManager.markers(MarkerFilter.createProjectFilter(project))
                .collect(Collectors.toList()))
            {
                if (marker == null || shown >= 20)
                    continue;
                String ids = String.valueOf(marker.getMarkerObjectId()) + '|' + marker.getTopObjectId() + '|'
                    + marker.getSourceObjectId() + '|' + marker.getSourceObjectTopObjectId();
                boolean related = ids.contains(name) || objectIds.contains(marker.getTopObjectId())
                    || objectIds.contains(marker.getMarkerObjectId());
                if (!related)
                    continue;
                shown++;
                Debug.log("маркер: критичность=" + marker.getSeverity() //$NON-NLS-1$
                    + ", проверка=" + marker.getCheckId() //$NON-NLS-1$
                    + ", объект=" + marker.getMarkerObjectId() //$NON-NLS-1$
                    + ", top=" + marker.getTopObjectId() //$NON-NLS-1$
                    + ", источник=" + marker.getSourceObjectId() //$NON-NLS-1$
                    + ", top источника=" + marker.getSourceObjectTopObjectId() //$NON-NLS-1$
                    + ", сообщение=" + marker.getMessage()); //$NON-NLS-1$
            }
            Debug.log("маркеров, связанных с «" + name + "», найдено " + shown); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (RuntimeException e)
        {
            Global.logError(Debug.TAG, "разбор маркеров проекта", e); //$NON-NLS-1$
        }
    }

    /**
     * Ждёт в фоне завершения текущего цикла перепроверки и сообщает об этом тостом — иначе
     * пользователь не видит, когда можно смотреть на обновлённый результат в панели.
     */
    private static void notifyWhenComplete(IDerivedDataManager manager, IProject project, String objectsLabel,
        Collection<? extends EObject> objects, List<IBmObject> targets, Map<Object, Long> durationsBefore, long sinceMs,
        NavigatorModuleChecks navigatorChecks, NavigatorLanguageValidation languageValidation,
        Set<Object> baselineTopIds, ProblemSnapshot before)
    {
        long startMs = System.currentTimeMillis();
        boolean trace = objectsLabel.contains("ВыгрузкаЗагрузкаДанныхXML");
        Job waitJob = Job.create("Комфорт: перепроверка конфигурации", monitor -> //$NON-NLS-1$
        {
            monitor.beginTask("Перепроверка конфигурации", org.eclipse.core.runtime.IProgressMonitor.UNKNOWN); //$NON-NLS-1$
            try
            {
                if (trace)
                    traceWarningCount(sinceMs, "wait.begin object=" + objectsLabel);
                if (languageValidation != null)
                {
                    languageValidation.run(project, monitor);
                    if (monitor.isCanceled())
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                }
                boolean tracked = languageValidation != null || navigatorChecks != null && navigatorChecks.hasPending();
                boolean completed = tracked ? waitForNavigatorValidation(manager, project, monitor)
                    : manager.waitAllComputations(WAIT_COMPLETION_TIMEOUT_MS);
                if (tracked && monitor.isCanceled())
                    return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                if (trace)
                    traceWarningCount(sinceMs, "wait.end completed=" + completed + " idle=" + manager.isIdle());
                if (completed)
                {
                    long durationMs = System.currentTimeMillis() - startMs;
                    Set<Object> topIds = baselineTopIds.isEmpty() ? checkedTopIds(project, targets, objects) : baselineTopIds;
                    ProblemTotals counts;
                    try
                    {
                        counts = countProblems(project, targets, objects, topIds, trace ? sinceMs : 0L);
                    }
                    catch (MarkerException failure)
                    {
                        if (trace)
                            traceWarningCount(sinceMs, "count.failed " + failure);
                        Global.logError(Debug.TAG, "подсчёт результатов перепроверки", failure); //$NON-NLS-1$
                        toastWithAction("Запустить проверки", "Перепроверка завершена. Итоговое число проблем недоступно.", //$NON-NLS-1$
                            () -> ProblemViewMarkers.showChecked(project, objects, topIds), "Показать результаты"); //$NON-NLS-1$
                        return org.eclipse.core.runtime.Status.OK_STATUS;
                    }
                    if (trace)
                        traceWarningCount(sinceMs, "toast other=" + counts.other());
                    var after = before == null ? null
                        : ProblemSnapshot.capture(project, () -> objectProblemFilter(project, topIds), false);
                    toastWithAction("Запустить проверки", "Завершено проверки " + objectsLabel //$NON-NLS-1$
                        + " за " + LongOperationNotifyHook.formatDuration(durationMs) //$NON-NLS-1$
                        + ". " + ProblemSnapshot.format(counts, before, after) //$NON-NLS-1$
                        + DynamicFeatureAccessComputerHook.unpreparedCommonModuleSummary(sinceMs)
                        + CheckDurations.top(durationsBefore, project, durationMs),
                        () -> ProblemViewMarkers.showChecked(project, objects, topIds), "Показать результаты"); //$NON-NLS-1$
                }
                else
                {
                    toast("Запустить проверки", "Перепроверка " + objectsLabel //$NON-NLS-1$
                        + " не завершилась за " //$NON-NLS-1$
                        + (tracked ? (PROJECT_WAIT_TIMEOUT_MS / 60_000) + " мин." : (WAIT_COMPLETION_TIMEOUT_MS / 1000) + " с."));
                }
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
            }
            finally
            {
                monitor.done();
            }
            return org.eclipse.core.runtime.Status.OK_STATUS;
        });
        if (navigatorChecks != null)
            navigatorChecks.keepUntil(waitJob);
        if (languageValidation != null)
        {
            ACTIVE_NAVIGATOR_VALIDATIONS.add(project);
            waitJob.addJobChangeListener(new JobChangeAdapter()
            {
                @Override
                public void done(IJobChangeEvent event)
                {
                    waitJob.removeJobChangeListener(this);
                    ACTIVE_NAVIGATOR_VALIDATIONS.remove(project);
                }
            });
        }
        try
        {
            waitJob.schedule();
        }
        catch (RuntimeException | Error failure)
        {
            if (navigatorChecks != null)
                navigatorChecks.finish();
            if (languageValidation != null)
                ACTIVE_NAVIGATOR_VALIDATIONS.remove(project);
            throw failure;
        }
    }

    private static boolean waitForNavigatorValidation(IDerivedDataManager manager, IProject project,
        IProgressMonitor monitor) throws InterruptedException
    {
        long deadline = System.currentTimeMillis() + PROJECT_WAIT_TIMEOUT_MS;
        long remaining;
        while (!monitor.isCanceled() && (remaining = deadline - System.currentTimeMillis()) > 0)
        {
            MassiveChecksExemptionHook.openManualWindow(project);
            if (!manager.waitAllComputations(Math.min(remaining, 1_000L)))
                continue;
            Thread.sleep(SETTLE_PAUSE_MS);
            if (!monitor.isCanceled() && manager.isIdle())
                return true;
        }
        return false;
    }

    /**
     * Считает проблемы проверенных объектов так же, как шапка панели «Проблемы конфигурации»:
     * «Ошибок: N, Предупреждений: M».
     * <p>
     * Деление на два числа — как в {@code MarkerStats} панели: ошибка это только
     * {@link MarkerSeverity#ERRORS} (группа «Ошибки конфигурации»), а предупреждения — все прочие
     * критичности от {@link MarkerSeverity#BLOCKER} до {@link MarkerSeverity#TRIVIAL} (группы
     * «Значительные», «Незначительные», «Тривиальные»).
     * <p>
     * Отбор — как у области «Текущий объект» панели ({@code LazyProblemView.filterByScope}
     * в ui.validation 11.0.100): {@link MarkerIndex#TOP_OBJECT_ID} из идентификаторов top-объектов
     * и их подчинённых top-объектов ({@link ISubordinateObjectsProvider}). По BM-объекту
     * ({@code getNestedMarkers}) не считать: проблемы текста модуля привязаны к файлу и теряются.
     *
     * @param topIds проверенные top-объекты с подчинёнными — {@link #checkedTopIds}
     * @return массив из двух чисел: ошибки и предупреждения
     */
    private static ProblemTotals countProblems(IProject project, List<IBmObject> targets,
        Collection<? extends EObject> sources, Set<Object> topIds, long traceRun)
    {
        IMarkerManager markerManager = Global.getOsgiService(IMarkerManager.class);
        IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
        if (markerManager == null || markers == null)
            return ProblemTotals.of(null);

        LinkedHashSet<Object> objectIds = new LinkedHashSet<>();
        for (IBmObject bmObject : checkedBmObjects(targets, sources))
            objectIds.add(Long.valueOf(bmObject.bmGetId()));
        MarkerFilter filter = objectProblemFilter(project, topIds);
        // Производные данные уже посчитаны, но EDT публикует изменения маркеров отдельной пачкой.
        // commit синхронно обновляет поисковый индекс перед чтением результата.
        if (traceRun != 0L)
            traceWarningCount(traceRun, "marker.commit.begin"); //$NON-NLS-1$
        markers.commit(List.of(project));
        if (traceRun != 0L)
            traceWarningCount(traceRun, "count.begin filter=" + filter);
        IMarkerInfo info = markers.createReader(project).getMarkerInfo(filter);
        int[] counts = errorsAndWarnings(info);
        if (traceRun != 0L)
        {
            traceWarningCount(traceRun, "count.end errors=" + counts[0] + " warnings=" + counts[1]);
            traceWarningMarkers(traceRun, "at-count", project, markers, filter);
            Display display = Display.getDefault();
            display.asyncExec(() -> display.timerExec((int)SETTLE_PAUSE_MS, () ->
            {
                var page = Global.getActivePage();
                var view = page == null ? null : page.findView(ProblemViewMarkers.PROBLEM_VIEW_ID);
                var panelFilter = view == null ? null : ProblemViewMarkers.currentFilter(view);
                traceWarningCount(traceRun, "panel.filter=" + panelFilter);
                Job.create("Диагностика предупреждений", monitor ->
                {
                    traceWarningMarkers(traceRun, "later-same-scope", project, markers, filter);
                    if (panelFilter != null)
                        traceWarningMarkers(traceRun, "later-panel-scope", project, markers, panelFilter);
                    return org.eclipse.core.runtime.Status.OK_STATUS;
                }).schedule();
            }));
        }
        Debug.log("счёт по объекту: отбор=" + filter + ", ошибок=" + counts[0] //$NON-NLS-1$ //$NON-NLS-2$
            + ", предупреждений=" + counts[1]); //$NON-NLS-1$
        logRelatedMarkers(markerManager, project, objectIds, sources);
        return ProblemTotals.of(info);
    }

    private static MarkerFilter objectProblemFilter(IProject project, Set<Object> topIds)
    {
        MarkerFilter filter = MarkerFilter.createProjectFilter(project);
        for (Object topId : topIds)
            filter.addValue(MarkerIndex.TOP_OBJECT_ID, topId);
        return filter;
    }

    private static void traceWarningCount(long run, String detail)
    {
        Global.tempLog("bsl-warning-count", "run=" + run + " " + detail); //$NON-NLS-1$
    }

    private static void traceWarningMarkers(long run, String stage, IProject project, IMarkerManagerV2 markers,
        MarkerFilter filter)
    {
        try
        {
            var reader = markers.createReader(project);
            int warnings = errorsAndWarnings(reader.getMarkerInfo(filter))[1];
            try (var stream = reader.markers(filter))
            {
                List<String> rows = stream.filter(marker -> marker.getSeverity() != null
                    && marker.getSeverity() != MarkerSeverity.ERRORS && marker.getSeverity() != MarkerSeverity.NONE)
                    .limit(150)
                    .map(marker -> "id=" + marker.getMarkerId() + " check=" + marker.getCheckId()
                        + " severity=" + marker.getSeverity() + " source=" + marker.getSourceObjectId()
                        + " object=" + marker.getMarkerObjectId() + " top=" + marker.getTopObjectId()
                        + " line=" + StandardExtraInfo.TEXT_LINE.get(marker)
                        + " offset=" + StandardExtraInfo.TEXT_OFFSET.get(marker)
                        + " message=" + String.valueOf(marker.getMessage()).replace('\n', ' ').replace('\r', ' '))
                    .toList();
                traceWarningCount(run, stage + " warnings=" + warnings + " sampled=" + rows.size() + " filter=" + filter);
                rows.forEach(row -> traceWarningCount(run, stage + " " + row));
            }
        }
        catch (RuntimeException failure)
        {
            traceWarningCount(run, stage + " failed=" + failure);
        }
    }

    /**
     * Идентификаторы top-объектов проверенного набора вместе с их подчинёнными top-объектами
     * ({@link ISubordinateObjectsProvider}) — по ним панель отбирает область «Текущий объект».
     */
    private static Set<Object> checkedTopIds(IProject project, List<IBmObject> targets,
        Collection<? extends EObject> sources)
    {
        LinkedHashSet<Object> ownTopIds = new LinkedHashSet<>();
        for (IBmObject bmObject : checkedBmObjects(targets, sources))
        {
            IBmObject top = bmObject.bmGetTopObject();
            ownTopIds.add(Long.valueOf((top != null ? top : bmObject).bmGetId()));
        }
        LinkedHashSet<Object> topIds = new LinkedHashSet<>();
        ISubordinateObjectsProvider subordinates = Global.getOsgiService(ISubordinateObjectsProvider.class);
        for (Object topId : ownTopIds)
        {
            topIds.add(topId);
            if (subordinates != null)
                topIds.addAll(subordinates.getSubordinateTopObjectIds(project, topId));
        }
        return topIds;
    }

    private static List<IBmObject> checkedBmObjects(List<IBmObject> targets, Collection<? extends EObject> sources)
    {
        List<IBmObject> objects = new ArrayList<>(targets);
        if (sources != null)
        {
            for (EObject source : sources)
            {
                if (source instanceof IBmObject bm)
                    objects.add(bm);
            }
        }
        return objects;
    }

    /**
     * Человекочитаемое имя объектов для тостов запуска/завершения перепроверки, например
     * {@code объекта ОбщаяФорма.Форма1} или {@code объектов: 3} для нескольких.
     * <p>
     * Для {@link BasicForm} не вызываем {@code bmGetFqn()} — на форме он тянет модель Form
     * до сессии DD и срывает последующий {@code updateDerivedData}.
     */
    private static String describeObjects(Collection<? extends EObject> objects)
    {
        if (objects.isEmpty())
            return "объекта ?"; //$NON-NLS-1$
        if (objects.size() == 1)
            return "объекта " + describeOneSafe(objects.iterator().next()); //$NON-NLS-1$
        return "объектов: " + objects.size(); //$NON-NLS-1$
    }

    private static String describeOneSafe(EObject object)
    {
        if (object == null)
            return "?"; //$NON-NLS-1$
        try
        {
            if (object instanceof BasicForm basicForm)
            {
                String formName = object instanceof MdObject mdForm ? mdForm.getName() : null;
                if (formName == null || formName.isBlank())
                    formName = basicForm.eClass().getName();
                String owner = describeFormOwner(basicForm);
                if (owner != null)
                    return owner + ".Форма." + formName; //$NON-NLS-1$
                String selfType = MdTypeMapping.anyToRu(basicForm.eClass().getName());
                return (selfType != null ? selfType : "Форма") + "." + formName; //$NON-NLS-1$ //$NON-NLS-2$
            }
            if (object instanceof IBmObject bmObject)
            {
                String name = MdTypeMapping.bmFqnToRuFullName(bmObject.bmGetFqn());
                if (name != null)
                    return name;
                String fqn = bmObject.bmGetFqn();
                if (fqn != null)
                    return fqn;
            }
            if (object instanceof MdObject md && md.getName() != null && !md.getName().isBlank())
                return object.eClass().getName() + "." + md.getName(); //$NON-NLS-1$
        }
        catch (RuntimeException ignored)
        {
        }
        return object.eClass().getName();
    }

    /**
     * Владелец формы полным русским именем: {@code Справочник.Валюты}. Нужен, чтобы в уведомлении
     * стояло «Справочник.Валюты.Форма.ФормаСписка», а не безадресное «Форма.ФормаСписка».
     * <p>
     * Имя берётся у владельца, а не у самой формы: {@code bmGetFqn()} на {@link BasicForm} тянет
     * модель {@code Form} до сессии производных данных и срывает последующий
     * {@code updateDerivedData}. Обход контейнера такой цены не имеет.
     *
     * @return полное имя владельца или {@code null}, если владельца нет (общая форма лежит прямо в
     * конфигурации)
     */
    private static String describeFormOwner(BasicForm basicForm)
    {
        EObject owner = basicForm.eContainer();
        if (!(owner instanceof MdObject ownerObject) || "Configuration".equals(owner.eClass().getName())) //$NON-NLS-1$
            return null;
        try
        {
            if (owner instanceof IBmObject bmOwner)
            {
                String ru = MdTypeMapping.bmFqnToRuFullName(bmOwner.bmGetFqn());
                if (ru != null)
                    return ru;
            }
            String ownerName = ownerObject.getName();
            if (ownerName == null || ownerName.isBlank())
                return null;
            String ownerType = MdTypeMapping.anyToRu(owner.eClass().getName());
            return (ownerType != null ? ownerType : owner.eClass().getName()) + "." + ownerName; //$NON-NLS-1$
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    /**
     * Что помечать проверками для выбранного узла.
     * <p>
     * Сам объект всегда. Если это не форма или макет, а объект МД (документ, справочник…) — ещё все
     * вложенные {@link BasicForm} и {@link BasicTemplate}: у их тел свой BM ({@code form.model.Form},
     * схема компоновки и т.п.), и fullRebuild родителя их не пересчитывает.
     * <p>
     * Только перечисление из containment (без {@code getForm()}/{@code getTemplate()}): тело
     * резолвится в {@link #toCheckTarget} уже в сессии DD.
     */
    private static List<EObject> expandToCheckItems(EObject source)
    {
        List<EObject> items = new ArrayList<>();
        if (source == null)
            return items;
        items.add(source);
        if (source instanceof BasicForm || source instanceof BasicTemplate)
            return items;
        try
        {
            TreeIterator<EObject> it = source.eAllContents();
            while (it.hasNext())
            {
                EObject next = it.next();
                if (next instanceof BasicForm || next instanceof BasicTemplate)
                    items.add(next);
            }
        }
        catch (RuntimeException ignored)
        {
        }
        return items;
    }

    /**
     * Приводит объект к тому, на который навешаны проверки.
     * <p>
     * Из навигатора и из области отбора панели приходит объект метаданных формы
     * ({@code BasicForm}: {@code DocumentFormImpl}, {@code CommonFormImpl} и т.п.), а проверки форм
     * зарегистрированы на {@code form.model.Form} — вложенный объект, который и привязан к
     * BM-транзакции. Без этого перехода контекст сегмента проверок для формы не находится.
     * <p>
     * Вызывать только внутри {@code IDerivedDataUpdate#update}.
     */
    private static EObject toCheckTarget(EObject object)
    {
        if (object instanceof BasicForm basicForm)
        {
            AbstractForm form = basicForm.getForm();
            if (form != null)
                return form;
        }
        // Проверки макета (запрос схемы компоновки и т.п.) зарегистрированы на его теле — своём top-объекте.
        if (object instanceof BasicTemplate basicTemplate)
        {
            EObject body = basicTemplate.getTemplate();
            if (body instanceof IBmObject bm && !body.eIsProxy() && bm.bmIsTop() && bm.bmGetId() != IBmObject.BM_NULL_ID)
                return body;
            return null;
        }
        return object;
    }

    /**
     * Помечает контекст сегмента проверок на полную перепроверку всех {@code checkIds}.
     *
     * @return {@code true}, если контекст успешно помечен
     */
    private static boolean markSegmentFullRebuild(IContextCollectingSession session, IBmObject bmObject,
        String segmentId, Set<String> checkIds)
    {
        try
        {
            return markContextFullRebuild(session.getObjectContext(bmObject, segmentId), checkIds);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /**
     * Помечает языковой контекст модуля только переданными проверками.
     * {@code setFullRebuild(false)} обязателен: при полной перепроверке сегмент выполняет
     * все свои проверки и игнорирует набор идентификаторов.
     *
     * @return {@code true}, если контекст успешно помечен
     */
    private static boolean markLanguageSelectedChecks(IContextCollectingSession session, IFile moduleFile,
        String segmentId, Set<String> checkIds)
    {
        return markLanguageSelectedChecks(session, moduleFile, segmentId, checkIds, null);
    }

    private static boolean markLanguageSelectedChecks(IContextCollectingSession session, IFile moduleFile,
        String segmentId, Set<String> checkIds, NavigatorModuleChecks navigatorChecks)
    {
        return markLanguageSelectedChecks(session, moduleFile, segmentId, checkIds, navigatorChecks, false);
    }

    private static boolean markLanguageSelectedChecks(IContextCollectingSession session, IFile moduleFile,
        String segmentId, Set<String> checkIds, NavigatorModuleChecks navigatorChecks, boolean keepFullRebuild)
    {
        try
        {
            Class<?> contextClass = languageContextClass();
            if (contextClass == null)
                return false;
            String objectId =
                URI.createPlatformResourceURI(moduleFile.getFullPath().toString(), true).toPlatformString(false);
            Method method = IContextCollectingSession.class.getMethod("getTypedObjectContext", //$NON-NLS-1$
                Object.class, EClass.class, String.class, Class.class);
            Object ctx = method.invoke(session, objectId, BslPackage.Literals.MODULE, segmentId, contextClass);
            if (ctx == null)
                return false;
            if (ctx instanceof IObjectDerivedDataContext typed)
            {
                if (keepFullRebuild && typed.isFullRebuild())
                    return true;
                typed.setInactive(false);
                typed.setFullRebuild(false);
            }
            else
            {
                ctx.getClass().getMethod("setInactive", boolean.class).invoke(ctx, Boolean.FALSE); //$NON-NLS-1$
                ctx.getClass().getMethod("setFullRebuild", boolean.class).invoke(ctx, Boolean.FALSE); //$NON-NLS-1$
            }
            ctx.getClass().getMethod("addCheckIds", Set.class).invoke(ctx, checkIds); //$NON-NLS-1$
            if (navigatorChecks != null)
                navigatorChecks.queued(objectId);
            return true;
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    /**
     * Помечает на полную перепроверку контекст языкового сегмента модуля.
     * <p>
     * Контекст языковых проверок заводится не на BM-объект, а на путь файла — ровно так, как это
     * делает {@code CheckScheduler}: идентификатор объекта это
     * {@code URI.createPlatformResourceURI(путь, true).toPlatformString(false)}, класс контекста —
     * {@code LanguageCheckObjectContext}, класс объекта — {@code BslPackage.Literals.MODULE}.
     * Пакет с контекстом бандл проверок не экспортирует, поэтому класс грузится загрузчиком самого
     * бандла, а метод сессии вызывается через интерфейс (у него две перегрузки на четыре
     * аргумента, и выбирать нужную должны мы, а не механизм подбора).
     *
     * @return {@code true}, если контекст успешно помечен
     */
    private static boolean markLanguageFullRebuild(IContextCollectingSession session, IFile moduleFile,
        String segmentId, Set<String> checkIds)
    {
        try
        {
            Class<?> contextClass = languageContextClass();
            if (contextClass == null)
                return false;
            String objectId =
                URI.createPlatformResourceURI(moduleFile.getFullPath().toString(), true).toPlatformString(false);
            Method method = IContextCollectingSession.class.getMethod("getTypedObjectContext", //$NON-NLS-1$
                Object.class, EClass.class, String.class, Class.class);
            Object ctx = method.invoke(session, objectId, BslPackage.Literals.MODULE, segmentId, contextClass);
            return markContextFullRebuild(ctx, checkIds);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /** Ставит все языковые проверки одного файла в очередь штатной проверки EDT. */
    static boolean invalidateModuleChecks(IFile moduleFile)
    {
        IProject project = moduleFile.getProject();
        IDerivedDataManagerProvider provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
        IDerivedDataManager manager = provider == null ? null : provider.get(project);
        if (manager == null)
            return false;
        Set<String> checkIds = enabledCheckIds(project);
        if (checkIds.isEmpty())
            return false;
        return manager.updateDerivedData((session, model) ->
        {
            markLanguageFullRebuild(session, moduleFile, L_CHECKS_SEGMENT, checkIds);
            markLanguageFullRebuild(session, moduleFile, CL_CHECKS_SEGMENT, checkIds);
        }, 0L, "comfort-module-context-checks"); //$NON-NLS-1$
    }

    /** Класс контекста языковых проверок из непубличного пакета бандла проверок. */
    private static Class<?> languageContextClass()
    {
        Class<?> cached = languageContextClass;
        if (cached != null)
            return cached;
        try
        {
            cached = ICheckRepository.class.getClassLoader().loadClass(LANGUAGE_CONTEXT_CLASS);
            languageContextClass = cached;
            return cached;
        }
        catch (ClassNotFoundException | LinkageError e)
        {
            return null;
        }
    }

    /** Общая часть разметки: полная перепроверка всех {@code checkIds} по готовому контексту. */
    private static boolean markContextFullRebuild(Object ctx, Set<String> checkIds)
    {
        try
        {
            if (ctx == null)
                return false;
            if (ctx instanceof IObjectDerivedDataContext typed)
            {
                typed.setFullRebuild(true);
                typed.setInactive(false);
            }
            else
            {
                ctx.getClass().getMethod("setFullRebuild", boolean.class).invoke(ctx, Boolean.TRUE); //$NON-NLS-1$
                ctx.getClass().getMethod("setInactive", boolean.class).invoke(ctx, Boolean.FALSE); //$NON-NLS-1$
            }
            ctx.getClass().getMethod("addCheckIds", Set.class).invoke(ctx, checkIds); //$NON-NLS-1$
            if (ctx instanceof IObjectDerivedDataContext typed)
                typed.setFullRebuild(true);
            else
                ctx.getClass().getMethod("setFullRebuild", boolean.class).invoke(ctx, Boolean.TRUE); //$NON-NLS-1$
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /**
     * Файлы модулей проверяемых объектов: у объекта МД это его собственная папка со всеми
     * вложенными {@code *.bsl} (модуль объекта, модуль менеджера, модули форм и команд).
     */
    private static List<IFile> collectModuleFiles(Collection<? extends EObject> sources)
    {
        List<IFile> files = new ArrayList<>();
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        if (lookup == null)
            return files;

        Set<String> seen = new HashSet<>();
        for (EObject source : sources)
        {
            IFile objectFile;
            try
            {
                objectFile = lookup.getPlatformResource(source);
            }
            catch (RuntimeException e)
            {
                continue;
            }
            IContainer folder = objectFile != null ? objectFile.getParent() : null;
            if (folder == null || !folder.isAccessible())
                continue;
            try
            {
                folder.accept((IResource resource) ->
                {
                    if (resource instanceof IFile file && BSL_EXTENSION.equalsIgnoreCase(file.getFileExtension())
                        && seen.add(file.getFullPath().toString()))
                    {
                        files.add(file);
                    }
                    return true;
                });
            }
            catch (CoreException e)
            {
                continue;
            }
        }
        return files;
    }

    static void toast(String title, String message)
    {
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(() -> ToastNotification.show(title, message, 5_000));
    }

    /**
     * Самые долгие проверки пересчёта по суммам раннего бандла ({@code tormozit.checkDuration.totals}):
     * собственное время проверки, сложенное по всем потокам. Туда попадают и проверки, параллельно
     * шедшие по другим поводам.
     */
    private static final class CheckDurations
    {
        /** Короче — список не нужен. */
        private static final long MIN_WALL_MS = 20_000L;
        private static final int TOP = 3;

        private CheckDurations()
        {
        }

        /** Суммы на этот момент; пусто — ранний бандл замер не поставил. */
        @SuppressWarnings("unchecked")
        static Map<Object, Long> snapshot()
        {
            Object totals = System.getProperties().get("tormozit.checkDuration.totals"); //$NON-NLS-1$
            return totals instanceof java.util.function.Supplier<?> supplier
                ? (Map<Object, Long>)supplier.get() : Map.of();
        }

        /**
         * Строка для уведомления: три самые долгие проверки с названиями и их доли в общем однопоточном
         * времени всех проверок — столько сэкономит отключение проверки. Пусто, если пересчёт был
         * короче 20 с.
         */
        static String top(Map<Object, Long> before, IProject project, long wallMs)
        {
            return top(before, project, wallMs, Set.of());
        }

        static String top(Map<Object, Long> before, IProject project, long wallMs, Set<String> checkIds)
        {
            if (wallMs <= MIN_WALL_MS)
                return ""; //$NON-NLS-1$
            ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
            Map<String, Long> byTitle = new java.util.HashMap<>();
            long total = 0;
            for (var entry : snapshot().entrySet())
            {
                long nanos = entry.getValue().longValue() - before.getOrDefault(entry.getKey(), Long.valueOf(0)).longValue();
                if (nanos > 0 && entry.getKey() instanceof ICheck<?> check
                    && (checkIds.isEmpty() || checkIds.contains(check.getCheckId())))
                {
                    byTitle.merge(title(repository, check, project), Long.valueOf(nanos), Long::sum);
                    total += nanos;
                }
            }
            if (total <= 0)
                return ""; //$NON-NLS-1$
            long all = total;
            String list = byTitle.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(TOP)
                .map(entry -> percent(entry.getValue().longValue(), all) + " - " + entry.getKey()) //$NON-NLS-1$
                .collect(Collectors.joining("\n")); //$NON-NLS-1$
            return ".\nСамые долгие:\n" + list; //$NON-NLS-1$
        }

        private static String percent(long part, long total)
        {
            long value = Math.round(part * 100.0 / total);
            return value < 1 ? "<1%" : value + "%"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        /**
         * Название проверки, как в списке «Проверки»; без него — идентификатор. Короткий код
         * {@code SU…} не показывать: его назначает реестр проекта, человеку он ничего не говорит.
         */
        private static String title(ICheckRepository repository, ICheck<?> check, IProject project)
        {
            String id = check.getCheckId();
            if (repository != null && id != null)
            {
                for (CheckUid uid : repository.toUid(id, project))
                {
                    var settings = repository.getSettings(uid, project);
                    String title = settings != null ? settings.getTitle() : null;
                    if (title != null && !title.isBlank())
                        return title;
                }
            }
            return id != null ? id : check.getClass().getSimpleName();
        }
    }

    /** Журнал «Комфорт» — при включённом флажке «Вести журнал». */
    private static final class Debug
    {
        static final String TAG = "CheckRecompute"; //$NON-NLS-1$

        private Debug()
        {
        }

        static void log(String msg)
        {
            if (Global.isLogEnabled())
                Global.log(TAG, msg);
        }
    }

    private static void toastWithAction(String title, String message, Runnable action, String actionLabel)
    {
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(() -> ToastNotification.show(title, message, 5_000, action, actionLabel));
    }

    private static Set<String> enabledLanguageCheckIds(IProject project)
    {
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        if (repository == null)
            return Set.of();
        return repository.getLanguageChecks().stream()
            .filter(uid ->
            {
                var settings = repository.getSettings(uid, project);
                return settings != null && settings.isEnabled();
            })
            .map(CheckUid::getCheckId)
            .collect(Collectors.toSet());
    }

    /** Идентификаторы проверок, включённых в профиле проекта. */
    private static Set<String> enabledCheckIds(IProject project)
    {
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        IDtProject dtProject = Global.getDtProjectFromWorkspaceProject(project);
        if (repository == null || dtProject == null)
            return Set.of();
        Map<IDtProject, Set<CheckUid>> uidsByProject = repository.getCheckUids();
        Set<CheckUid> uids = uidsByProject != null ? uidsByProject.get(dtProject) : null;
        if (uids == null || uids.isEmpty())
            return Set.of();
        return uids.stream().map(CheckUid::getCheckId).collect(Collectors.toSet());
    }
}
