package tormozit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.IResourceDescription;
import org.eclipse.xtext.resource.impl.ResourceDescriptionsProvider;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.util.Triple;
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
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.model.BslIndexPackage;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleContextDefIndex;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.resource.BslLightClusteringBuilderStateCallback;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.bsl.validation.IBslValidationContributor.ContextHolderAdapter;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.core.bm.launch.IBmLaunchLifecycleListenerContributor;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com.e1c.g5.dt.core.api.naming.INamingService;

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
    private static final String TYPE_MODEL_LOG = "bsl-type-model-1177"; //$NON-NLS-1$
    private static final Set<TypeModelFailureSite> LOGGED_TYPE_MODEL_FAILURES = ConcurrentHashMap.newKeySet();

    private record TypeModelFailureSite(Class<?> type, List<StackTraceElement> origin)
    {
    }

    private static final class GlobalExportDiagnostics
    {
        private static final String LOG = "bsl-global-exports"; //$NON-NLS-1$
        private static final String INDEX = "org.eclipse.xtext.builder.clustering.CurrentDescriptions"; //$NON-NLS-1$

        static void install()
        {
            var properties = System.getProperties();
            properties.put("tormozit.globalExport.export", (BiConsumer<Object, Object>) GlobalExportDiagnostics::exported); //$NON-NLS-1$
            properties.put("tormozit.globalExport.register", (BiConsumer<Object, Object>) GlobalExportDiagnostics::registered); //$NON-NLS-1$
            properties.put("tormozit.globalExport.lookup", (BiConsumer<Object, Object>) GlobalExportDiagnostics::lookedUp); //$NON-NLS-1$
        }

        private static boolean tracked(String name)
        {
            return "ПараметрыПриложения".equalsIgnoreCase(name) //$NON-NLS-1$
                || "ПроверитьТекущиеНапоминания".equalsIgnoreCase(name) //$NON-NLS-1$
                || "ПодключитьОбработчикОбновленияСтатусаПереходаВСервис".equalsIgnoreCase(name); //$NON-NLS-1$
        }

        private static void exported(Object value, Object module)
        {
            try
            {
                if (value instanceof IEObjectDescription description && tracked(description.getName().getLastSegment()))
                    log("export module=" + module + " " + describe(description)); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "export diagnostic failed", error); //$NON-NLS-1$
            }
        }

        private static void registered(Object index, Object value)
        {
            try
            {
                if (!(value instanceof IResourceDescription.Delta delta) || !trackedModule(delta.getUri()))
                    return;
                var description = delta.getNew();
                String kind = description == null ? "removed" : description.getClass().getName(); //$NON-NLS-1$
                List<String> exports = new ArrayList<>();
                // Копия уже содержит готовые описания. Чтение живого описания может запустить их расчёт.
                boolean copied = "org.eclipse.xtext.builder.clustering.CopiedResourceDescription".equals(kind); //$NON-NLS-1$
                if (copied)
                    for (IEObjectDescription item : description.getExportedObjects())
                        if (tracked(item.getName().getLastSegment()))
                            exports.add(describe(item));
                log("register module=" + delta.getUri() + " index=" + System.identityHashCode(index) //$NON-NLS-1$ //$NON-NLS-2$
                    + " resourceSet=" + System.identityHashCode(index instanceof Adapter adapter ? adapter.getTarget() : null) //$NON-NLS-1$
                    + " description=" + kind + " exports=" + (copied ? exports : "unread")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "register diagnostic failed", error); //$NON-NLS-1$
            }
        }

        private static boolean trackedModule(URI uri)
        {
            String path = uri.toString();
            return path.endsWith("/Configuration/ManagedApplicationModule.bsl") //$NON-NLS-1$
                || path.endsWith("/Configuration/OrdinaryApplicationModule.bsl") //$NON-NLS-1$
                || path.endsWith("/CommonModules/НапоминанияПользователяГлобальный/Module.bsl") //$NON-NLS-1$
                || path.endsWith("/CommonModules/МиграцияПриложенийГлобальный/Module.bsl"); //$NON-NLS-1$
        }

        private static void lookedUp(Object value, Object input)
        {
            try
            {
                if (!(input instanceof Triple<?, ?, ?> triple) || !(triple.getFirst() instanceof FeatureEntry entry)
                    || !(entry.eContainer() instanceof StaticFeatureAccess access) || !tracked(access.getName())
                    || !(value instanceof List<?> results))
                    return;
                Resource resource = entry.eResource();
                var resourceSet = resource == null ? null : resource.getResourceSet();
                var options = resourceSet == null ? Map.of() : resourceSet.getLoadOptions();
                var index = resourceSet == null ? null : resourceSet.eAdapters().stream()
                    .filter(adapter -> INDEX.equals(adapter.getClass().getName())).findFirst().orElse(null);
                List<String> targets = new ArrayList<>(results.size());
                for (Object result : results)
                    if (result instanceof EObject object)
                        targets.add(String.valueOf(object.eIsProxy() ? EcoreUtil.getURI(object)
                            : object.eResource() == null ? null : object.eResource().getURI()));
                log("lookup name=" + access.getName() + " resource=" + (resource == null ? null : resource.getURI()) //$NON-NLS-1$ //$NON-NLS-2$
                    + " line=" + (triple.getThird() instanceof INode node ? node.getStartLine() : -1) //$NON-NLS-1$
                    + " resourceSet=" + System.identityHashCode(resourceSet) //$NON-NLS-1$
                    + " index=" + System.identityHashCode(index) //$NON-NLS-1$
                    + " build=" + BslUtil.isBuildOperationResourceSet(resourceSet) //$NON-NLS-1$
                    + " builderScope=" + options.containsKey(ResourceDescriptionsProvider.NAMED_BUILDER_SCOPE) //$NON-NLS-1$
                    + " liveScope=" + options.containsKey(ResourceDescriptionsProvider.LIVE_SCOPE) //$NON-NLS-1$
                    + " environments=" + entry.getEnvironments() + " results=" + results.size() + " targets=" + targets); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "lookup diagnostic failed", error); //$NON-NLS-1$
            }
        }

        private static String describe(IEObjectDescription description)
        {
            return description.getName() + " uri=" + description.getEObjectURI() //$NON-NLS-1$
                + " keys=" + Arrays.toString(description.getUserDataKeys()); //$NON-NLS-1$
        }

        private static void log(String message)
        {
            Global.tempLog(LOG, message + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$
        }
    }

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
        URI resolved = uri.resolve(base);
        Global.tempLog("bsl-global-exports", "copy.uri original=" + uri + " resolved=" + resolved); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return resolved;
    }

    /** Снимок уже записанных состояний. Чтение не инициирует расчёт или разрешение типов. */
    static void logTypeModel(Module module, String phase, String detail, boolean inspectVariables, Throwable failure)
    {
        logTypeModel(module, null, phase, detail, inspectVariables, failure);
    }

    private static void logTypeModel(Module module, Resource resource, String phase, String detail,
        boolean inspectVariables, Throwable failure)
    {
        try
        {
            if (resource == null && module != null)
                resource = module.eResource();
            BslResource bsl = resource instanceof BslResource value ? value : null;
            var parse = bsl == null ? null : bsl.getParseResult();
            if (module == null && parse != null && parse.getRootASTElement() instanceof Module parsed)
                module = parsed;
            var resourceSet = resource == null ? null : resource.getResourceSet();
            StringBuilder line = new StringBuilder(phase)
                .append(" resource=").append(resource == null ? null : resource.getURI()) //$NON-NLS-1$
                .append(" instance=").append(System.identityHashCode(resource)) //$NON-NLS-1$
                .append(" module=").append(System.identityHashCode(module)) //$NON-NLS-1$
                .append(" resourceSet=").append(System.identityHashCode(resourceSet)) //$NON-NLS-1$
                .append(" build=").append(BslUtil.isBuildOperationResourceSet(resourceSet)) //$NON-NLS-1$
                .append(" thread=").append(Thread.currentThread().getName()); //$NON-NLS-1$
            if (bsl != null)
            {
                line.append(" parse=").append(System.identityHashCode(parse)) //$NON-NLS-1$
                    .append(" initialized=").append(bsl.isFullyInitialized()) //$NON-NLS-1$
                    .append(" linkedBatch=").append(bsl.isLinkedBatch()) //$NON-NLS-1$
                    .append(" partial=").append(bsl.isOnlyMethodReparse()) //$NON-NLS-1$
                    .append(" deep=").append(bsl.isDeepAnalysing()) //$NON-NLS-1$
                    .append(" singleThread=").append(BslResource.isSingleThreadMode()) //$NON-NLS-1$
                    .append(" validationContext=").append(bsl.getContextHolder() != null); //$NON-NLS-1$
            }
            if (inspectVariables && module != null)
            {
                int variables = 0;
                int normalProviders = 0;
                int normalStates = 0;
                int normalTypes = 0;
                int lightProviders = 0;
                int lightWithoutTypesWithNormal = 0;
                var contents = module.eAllContents();
                while (contents.hasNext())
                {
                    if (!(contents.next() instanceof Variable variable))
                        continue;
                    variables++;
                    var collector = variable.getTypeStateProvider();
                    if (collector == null)
                        continue;
                    var normal = collector.get(TypeSystemMode.NORMAL);
                    boolean hasNormalTypes = false;
                    if (normal != null)
                    {
                        normalProviders++;
                        var states = normal.getAll();
                        if (!states.isEmpty())
                            normalStates++;
                        hasNormalTypes = states.stream().anyMatch(state -> state != null && state.hasTypes());
                        if (hasNormalTypes)
                            normalTypes++;
                    }
                    var light = collector.get(TypeSystemMode.LIGHT);
                    if (light != null)
                    {
                        lightProviders++;
                        if (hasNormalTypes && light.getAll().stream().noneMatch(state -> state != null && state.hasTypes()))
                            lightWithoutTypesWithNormal++;
                    }
                }
                line.append(" variables=").append(variables) //$NON-NLS-1$
                    .append(" withNormalProvider=").append(normalProviders) //$NON-NLS-1$
                    .append(" withNormalStates=").append(normalStates) //$NON-NLS-1$
                    .append(" withNormalTypes=").append(normalTypes) //$NON-NLS-1$
                    .append(" withLightProvider=").append(lightProviders) //$NON-NLS-1$
                    .append(" emptyLightWithNormalTypes=").append(lightWithoutTypesWithNormal); //$NON-NLS-1$
            }
            if (detail != null)
                line.append(' ').append(detail);
            if (failure == null)
                Global.tempLog(TYPE_MODEL_LOG, line.toString());
            else
                logTypeModelFailure(line.toString(), failure);
        }
        catch (RuntimeException | LinkageError error)
        {
            logTypeModelFailure(phase + " diagnostic failed", error); //$NON-NLS-1$
        }
    }

    private static void logTypeModelFailure(String event, Throwable failure)
    {
        String header = event + " error=" + failure; //$NON-NLS-1$
        if (!(failure instanceof OperationCanceledException))
        {
            var stack = failure.getStackTrace();
            // Сохраняем путь от исключения до места вызова плагина, общий для повторов на разных модулях.
            var origin = new TypeModelFailureSite(failure.getClass(),
                List.of(Arrays.copyOf(stack, Math.min(stack.length, 16))));
            if (LOGGED_TYPE_MODEL_FAILURES.add(origin))
            {
                Global.tempLogException(TYPE_MODEL_LOG, header, failure);
                return;
            }
        }
        Global.tempLog(TYPE_MODEL_LOG, header);
    }

    private static void logResourceTypeModel(Object[] event)
    {
        if (!(event[0] instanceof String phase) || !(event[1] instanceof BslResource resource))
            return;
        logTypeModel(null, resource, phase, null, false, event[2] instanceof Throwable error ? error : null);
    }

    private static void logUnpersistableReference(Object[] event)
    {
        String header = "derived.reference.rejected thread=" + Thread.currentThread().getName() //$NON-NLS-1$
            + " feature=" + (event[2] instanceof EStructuralFeature feature ? feature.getName() : event[2]) //$NON-NLS-1$
            + " targetIdentity=" + Integer.toHexString(System.identityHashCode(event[0])); //$NON-NLS-1$
        Global.tempLog(TYPE_MODEL_LOG, header + " source=" + describeReferenceObject(event[1]) //$NON-NLS-1$
            + " target=" + describeReferenceObject(event[0])); //$NON-NLS-1$
    }

    private static String describeReferenceObject(Object value)
    {
        if (!(value instanceof EObject object))
            return String.valueOf(value);
        var result = new StringBuilder();
        try
        {
            for (EObject current = object; current != null; current = current.eContainer())
            {
                if (!result.isEmpty())
                    result.append(" <- "); //$NON-NLS-1$
                result.append(current.eClass().getName());
                if (current instanceof org.eclipse.emf.ecore.InternalEObject proxy && current.eIsProxy())
                {
                    result.append('(').append(proxy.eProxyURI()).append(')');
                    break;
                }
                var name = current.eClass().getEStructuralFeature("name"); //$NON-NLS-1$
                if (name != null && current.eGet(name, false) instanceof String text)
                    result.append('(').append(text).append(')');
                if (current instanceof IBmObject bm)
                    result.append('#').append(bm.bmGetId());
            }
            Resource resource = object.eResource();
            return result.append(" resource=").append(resource == null ? null : resource.getURI()).toString(); //$NON-NLS-1$
        }
        catch (RuntimeException | LinkageError error)
        {
            return result.append(" diagnosticError=").append(error).toString(); //$NON-NLS-1$
        }
    }

    static void logTypeModelRecheck(IFile moduleFile, String mode, boolean marked)
    {
        Global.tempLog(TYPE_MODEL_LOG, "comfort.recheck resource=" //$NON-NLS-1$
            + URI.createPlatformResourceURI(moduleFile.getFullPath().toString(), true)
            + " mode=" + mode + " marked=" + marked); //$NON-NLS-1$ //$NON-NLS-2$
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
        GlobalExportDiagnostics.install();
        IncrementalEditorValidation.install();
        System.getProperties().put(PROP_SKIP_WAIT,
            (BooleanSupplier) BslXtextDocumentHook::skipWaitUpdatingDataModel);
        // #region agent log
        System.getProperties().put(PROP_ASSIST_READ_OBSERVER,
            (BiConsumer<String, Long>) BslXtextDocumentHook::observeAssistRead);
        // #endregion
    }

    /** Обход выражений для проверок; модель и анализ зависимостей остаются полными. */
    public static org.eclipse.emf.common.util.TreeIterator<EObject> validationContents(Module module)
    {
        var contents = module.eAllContents();
        var methods = IncrementalEditorValidation.methods(module);
        return methods == null ? contents : new IncrementalEditorValidation.ScopedContents(contents, methods);
    }

    /** Методы, выбранные для проверки редактора; при записи возвращаются все методы. */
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
        private static final String VALIDATION_LOG = "bsl-problem-marker"; //$NON-NLS-1$
        private static final java.util.Map<IDocument, java.lang.ref.WeakReference<State>> DOCUMENT_STATES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final ThreadLocal<java.lang.ref.WeakReference<Session>> CHECK_SCOPE = new ThreadLocal<>();

        /** Замер повторно используемого задания автопроверки редактора BSL. */
        private static final class AutomaticValidationProbe extends JobChangeAdapter
        {
            private static final String LOG = "editor-module-validation"; //$NON-NLS-1$
            private static final java.nio.file.Path DUMP = java.nio.file.Path.of(
                "C:/VC/EDT.Comfort/.tmp/slow-derived-validation-stacks.txt"); //$NON-NLS-1$
            private static final long DELAY_SECONDS = 30L;
            private static final java.util.concurrent.ScheduledThreadPoolExecutor TIMER = createTimer();

            private final Job job;
            private final IXtextDocument document;
            private long sequence;
            private Run active;
            private java.util.concurrent.ScheduledFuture<?> pending;

            private record Run(long scheduledAt, String detail)
            {
                long elapsedMs()
                {
                    return (System.nanoTime() - scheduledAt) / 1_000_000L;
                }
            }

            private AutomaticValidationProbe(Job job, IXtextDocument document)
            {
                this.job = job;
                this.document = document;
            }

            private static java.util.concurrent.ScheduledThreadPoolExecutor createTimer()
            {
                var executor = new java.util.concurrent.ScheduledThreadPoolExecutor(1, action -> {
                    Thread thread = new Thread(action, "Comfort: editor module validation diagnostics"); //$NON-NLS-1$
                    thread.setDaemon(true);
                    return thread;
                });
                executor.setRemoveOnCancelPolicy(true);
                return executor;
            }

            private static void attach(Object source, Object candidate)
            {
                if (!(candidate instanceof Job job) || !(source instanceof IXtextDocument document))
                    return;
                try
                {
                    job.addJobChangeListener(new AutomaticValidationProbe(job, document));
                }
                catch (RuntimeException failure)
                {
                    Global.tempLog(LOG, "attach-error " + failure); //$NON-NLS-1$
                }
            }

            @Override
            public synchronized void scheduled(IJobChangeEvent event)
            {
                if (pending != null)
                    pending.cancel(false);
                String detail = " job=" + Integer.toHexString(System.identityHashCode(job)) //$NON-NLS-1$
                    + " run=" + ++sequence + " module=" + document.getResourceURI(); //$NON-NLS-1$ //$NON-NLS-2$
                Run run = new Run(System.nanoTime(), detail);
                active = run;
                Global.tempLog(LOG, "scheduled" + detail); //$NON-NLS-1$
                pending = TIMER.schedule(() -> capture(run), DELAY_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            }

            @Override
            public synchronized void running(IJobChangeEvent event)
            {
                if (active != null)
                    Global.tempLog(LOG, "running" + active.detail() + " elapsedMs=" + active.elapsedMs() //$NON-NLS-1$ //$NON-NLS-2$
                        + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$
            }

            @Override
            public synchronized void done(IJobChangeEvent event)
            {
                if (active == null)
                    return;
                pending.cancel(false);
                pending = null;
                Global.tempLog(LOG, "done" + active.detail() + " elapsedMs=" + active.elapsedMs() //$NON-NLS-1$ //$NON-NLS-2$
                    + " severity=" + event.getResult().getSeverity()); //$NON-NLS-1$
                active = null;
            }

            private void capture(Run run)
            {
                String trigger;
                synchronized (this)
                {
                    if (active != run || job.getState() == Job.NONE)
                        return;
                    trigger = run.detail() + " elapsedMs=" + run.elapsedMs() + " jobState=" + job.getState(); //$NON-NLS-1$ //$NON-NLS-2$
                }
                try
                {
                    var bean = java.lang.management.ManagementFactory.getThreadMXBean();
                    var threads = bean.dumpAllThreads(bean.isObjectMonitorUsageSupported(),
                        bean.isSynchronizerUsageSupported(), 64);
                    StringBuilder dump = new StringBuilder(java.time.OffsetDateTime.now().toString()).append(trigger);
                    for (var thread : threads)
                    {
                        dump.append("\r\n\r\n\"").append(thread.getThreadName()).append("\" id=") //$NON-NLS-1$ //$NON-NLS-2$
                            .append(thread.getThreadId()).append(' ').append(thread.getThreadState())
                            .append(" waitsFor=").append(thread.getLockInfo()) //$NON-NLS-1$
                            .append(" ownerId=").append(thread.getLockOwnerId()); //$NON-NLS-1$
                        for (var frame : thread.getStackTrace())
                            dump.append("\r\n    at ").append(frame); //$NON-NLS-1$
                        for (var monitor : thread.getLockedMonitors())
                            dump.append("\r\n    holds ").append(monitor).append(" at ") //$NON-NLS-1$ //$NON-NLS-2$
                                .append(monitor.getLockedStackFrame());
                        for (var lock : thread.getLockedSynchronizers())
                            dump.append("\r\n    holds ").append(lock); //$NON-NLS-1$
                    }
                    synchronized (this)
                    {
                        if (active != run || job.getState() == Job.NONE)
                            return;
                        java.nio.file.Files.createDirectories(DUMP.getParent());
                        java.nio.file.Files.writeString(DUMP, dump.append("\r\n").toString()); //$NON-NLS-1$
                        Global.tempLog(LOG, "stack-written" + trigger); //$NON-NLS-1$
                    }
                }
                catch (Exception failure)
                {
                    Global.tempLog(LOG, "stack-error" + trigger + " error=" + failure); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
        }

        /** На ресурсе, а не в глобальном кэше: старые AST и закрытые редакторы не удерживаются. */
        private static final class State extends AdapterImpl
        {
            int edits;
            boolean baseline;
            String header;
            String commentMethod;
            String declarationMethod;
            int commentSlash = -1;
            int originalMethodCount = -1;
            int changePosition = -1;
            int changeShift;
            Session active;
            Session prepared;
            java.lang.ref.WeakReference<IParseResult> validatedParse;
            String validatedHeader;
            String validatedScopeMethod;
            BodyRange range;
            final Map<String, String> editedMethods = new LinkedHashMap<>();
            final List<BodyEdit> bodyEdits = new ArrayList<>();
            final java.util.Set<String> affectedNames = new java.util.HashSet<>();
            final java.util.Set<String> validatedNames = new java.util.HashSet<>();
            final java.util.Set<String> moduleChecks = java.util.concurrent.ConcurrentHashMap.newKeySet();

            @Override public boolean isAdapterForType(Object type) { return type == State.class; }
        }

        private record Session(BslResource resource, IParseResult parse, int edits, boolean partial,
            Method primary, boolean scopeOverride, Set<Method> methods, int position, int shift,
            List<BodyEdit> positionEdits) { }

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

        private static boolean scopedCheck(Object check)
        {
            String type = check.getClass().getName();
            return type.startsWith("tormozit.checks.StaticFeatureAccessChecks$") || java.util.Set.of(
                "tormozit.checks.BslValueTypeCheck", "tormozit.checks.BslNumericIndexCheck",
                "tormozit.checks.BslForEachCollectionCheck", "tormozit.checks.BslUnknownLiteralCheck",
                "tormozit.checks.BslGotoLabelCheck", "tormozit.checks.BslQueryResultFieldCheck").contains(type);
        }

        static void install()
        {
            var properties = System.getProperties();
            properties.put(PREFIX + "automaticJob", (BiConsumer<Object, Object>) AutomaticValidationProbe::attach);
            properties.put(PREFIX + "before", (java.util.function.Consumer<Object[]>) IncrementalEditorValidation::beforeUpdate);
            properties.put(PREFIX + "mark", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::mark);
            properties.put(PREFIX + "filter", (java.util.function.BiFunction<Object, Object, Object>) IncrementalEditorValidation::filter);
            properties.put(PREFIX + "finish", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::finish);
            properties.put(PREFIX + "issuesBegin", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::issuesBegin);
            properties.put(PREFIX + "issuesEnd", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::issuesEnd);
            properties.put(PREFIX + "graph", (java.util.function.BiFunction<Object, Object, Object>) IncrementalEditorValidation::graph);
            properties.put(PREFIX + "moduleTypeModel", (java.util.function.Consumer<Object[]>) event -> //$NON-NLS-1$
            {
                if (event[0] instanceof Module module)
                    logTypeModel(module, "checks.begin", "manualWindow=" + MassiveChecksExemptionHook.isManual(event[1]) //$NON-NLS-1$ //$NON-NLS-2$
                        + " cancelled=" + (event[2] instanceof IProgressMonitor monitor && monitor.isCanceled()), //$NON-NLS-1$
                        true, null);
            });
            properties.put(PREFIX + "resourceTypeModel", //$NON-NLS-1$
                (java.util.function.Consumer<Object[]>) BslXtextDocumentHook::logResourceTypeModel);
            properties.put("tormozit.typeModel.unpersistableReference", //$NON-NLS-1$
                (java.util.function.Consumer<Object[]>) BslXtextDocumentHook::logUnpersistableReference);
            properties.put(PREFIX + "commentScope", (java.util.function.BiFunction<Object, Object, Object>) (original, target) ->
            {
                Session session = session(target);
                if (session == null || !session.scopeOverride())
                    return original;
                return original instanceof Boolean ? Boolean.TRUE : session.primary();
            });
            properties.put(PREFIX + "offset", (java.util.function.BiFunction<Object, Object, Object>) (original, target) ->
            {
                Session session = session(target);
                return session == null ? original : session.position();
            });
            properties.put(PREFIX + "shift", (java.util.function.BiFunction<Object, Object, Object>) (original, target) ->
            {
                Session session = session(target);
                return session == null ? original : session.shift();
            });
            properties.put(PREFIX + "module", (java.util.function.Consumer<Object[]>) event ->
            {
                if (!(event[1] instanceof Module module))
                    return;
                if (!(module.eResource() instanceof BslResource resource))
                    return;
                State state = (State)EcoreUtil.getAdapter(resource.eAdapters(), State.class);
                if (state == null)
                    return;
                synchronized (state)
                {
                    if (state.active == null)
                        return;
                    String code = (String)event[0];
                    boolean scoped = scopedCheck(event[2]);
                    if (Boolean.TRUE.equals(event[3]))
                    {
                        if (scoped && state.active.partial()) CHECK_SCOPE.set(new java.lang.ref.WeakReference<>(state.active));
                        else CHECK_SCOPE.remove();
                        if (scoped) state.moduleChecks.remove(code); else state.moduleChecks.add(code);
                    }
                    else
                    {
                        CHECK_SCOPE.remove();
                    }
                }
            });
            properties.put(PREFIX + "replace", (java.util.function.BiFunction<Object, Object, Object>) (original, argument) ->
            {
                if (Boolean.TRUE.equals(original))
                    return true;
                if (argument instanceof Object[] values && values[0] instanceof String code && values[1] instanceof IDocument document)
                {
                    var reference = DOCUMENT_STATES.get(document);
                    State state = reference == null ? null : reference.get();
                    return state != null && state.moduleChecks.contains(code);
                }
                return false;
            });
            properties.put(PREFIX + "position", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::position);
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

        /** И старые вызываемые методы нужны после удаления вызова в одной из накопленных правок. */
        private static Object graph(Object original, Object target)
        {
            Session session = session(target);
            if (session == null || !(original instanceof java.util.Collection<?> collection))
                return original;
            Set<Object> result = new LinkedHashSet<>();
            if (session.positionEdits().isEmpty())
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
            if (!Integer.valueOf(2).equals(System.getProperties().get(PREFIX + "revision")))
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
                    state.changePosition = state.changePosition < 0 ? offset : Math.min(state.changePosition, offset);
                    state.changeShift += inserted.length() - removed;
                    if (!state.baseline || root == null || state.edits > 1 && previousHeader == null)
                        return;
                    String source = root.getText();
                    if (previousSlash >= 0)
                    {
                        if (completesCommentPrefix(source, previousSlash, offset, removed, inserted))
                        {
                            state.header = previousHeader;
                            state.commentMethod = previousCommentMethod;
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
                    for (var caller : BslUtil.getDependMethodsTree(method))
                        if (caller instanceof Method dependent) state.affectedNames.add(methodKey(dependent));
                    for (Method callee : method.getCallees()) state.affectedNames.add(methodKey(callee));
                    state.affectedNames.add(key);
                    state.editedMethods.put(key, currentHeader);
                    state.bodyEdits.add(new BodyEdit(offset, removed, inserted.length()));
                    state.header = currentHeader;
                    state.commentMethod = comment ? key : null;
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
            State state = state(resource);
            DOCUMENT_STATES.put(document, new java.lang.ref.WeakReference<>(state));
            synchronized (state)
            {
                try
                {
                    long stamp = resource.getTimeStamp();
                    Method nativeMethod = resource.getReparseMethod();
                    IParseResult parse = resource.getParseResult();
                    boolean sameModel = state.edits == 0 && state.validatedParse != null && state.validatedParse.get() == parse;
                    String scopeKey = sameModel ? state.validatedScopeMethod
                        : state.commentMethod != null ? state.commentMethod : state.declarationMethod;
                    Method method = nativeMethod;
                    if (scopeKey != null && (method == null || !scopeKey.equals(methodKey(method))))
                    {
                        method = null;
                        if (parse != null && parse.getRootASTElement() instanceof Module module)
                            for (Method candidateMethod : module.allMethods())
                                if (scopeKey.equals(methodKey(candidateMethod)))
                                {
                                    method = candidateMethod;
                                    break;
                                }
                    }
                    boolean unchanged = sameModel && state.validatedHeader != null
                        && method != null && state.validatedHeader.equals(header(method));
                    String expectedHeader = unchanged ? state.validatedHeader : state.header;
                    String reason = !patchesReady() ? "patches" : !state.baseline ? "baseline"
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
                    Set<Method> methods = new LinkedHashSet<>();
                    boolean partial = "body".equals(reason) || "unchanged-model".equals(reason);
                    boolean multipleMethods = partial && !edited.isEmpty();
                    if (partial)
                    {
                        for (String key : state.editedMethods.keySet())
                        {
                            Method prior = edited.get(key);
                            if (prior != null && prior != method)
                                addGraph(prior, methods);
                        }
                        addGraph(method, methods);
                        if (parse.getRootASTElement() instanceof Module module)
                            for (Method candidateMethod : module.allMethods())
                                if ((unchanged ? state.validatedNames : state.affectedNames).contains(methodKey(candidateMethod)))
                                    methods.add(candidateMethod);
                    }
                    boolean scopeOverride = partial && method != nativeMethod;
                    Session session = new Session(resource, parse, state.edits, partial, method, scopeOverride, methods,
                        unchanged || multipleMethods ? 0 : Math.max(0, state.changePosition),
                        unchanged || multipleMethods ? 0 : state.changeShift,
                        multipleMethods ? List.copyOf(state.bodyEdits) : List.of());
                    state.active = session;
                    holder.getContext().put(SESSION, session);
                    Global.tempLog(VALIDATION_LOG, "validate resource=" + resource.getURI() //$NON-NLS-1$
                        + " mode=" + (partial ? "Частичный" : "Полный") + " reason=" + reason //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                        + " edits=" + state.edits + " methodCount=" + (partial ? methods.size() : "all")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
                catch (RuntimeException error)
                {
                    state.active = null;
                    Global.tempLog(VALIDATION_LOG, "validate resource=" + resource.getURI() //$NON-NLS-1$
                        + " mode=Полный reason=scope-error edits=" + state.edits + " methodCount=all error=" + error); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
        }

        private static void addGraph(Method method, Set<Method> methods)
        {
            for (var block : BslUtil.getDependMethodsTree(method))
                if (block instanceof Method dependent)
                    methods.add(dependent);
            methods.addAll(method.getCallees());
            methods.add(method);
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
            synchronized (state)
            {
                Session session = state.active;
                state.active = null;
                if (session == null)
                    return;
                boolean complete = !cancel.isCanceled() && resource.getParseResult() == session.parse() && state.edits == session.edits();
                state.prepared = complete ? session : null;
                if (!complete)
                    state.baseline = false;
            }
        }

        private static State documentState(Object source)
        {
            var reference = source instanceof IDocument document ? DOCUMENT_STATES.get(document) : null;
            return reference == null ? null : reference.get();
        }

        private static void issuesBegin(Object source, Object monitor)
        {
            State state = documentState(source);
            if (state == null) return;
            synchronized (state)
            {
                // Предыдущий createIssues не вернул результат: его слияние могло оборваться.
                if (state.prepared != null) state.baseline = false;
                state.prepared = null;
            }
        }

        /** Baseline принимается после слияния Issues, а не после одного расчёта модели. */
        private static void issuesEnd(Object source, Object indicator)
        {
            State state = documentState(source);
            if (state == null || !(indicator instanceof org.eclipse.core.runtime.IProgressMonitor monitor)) return;
            synchronized (state)
            {
                Session session = state.prepared;
                state.prepared = null;
                if (session == null)
                    return;
                boolean complete = !monitor.isCanceled() && session.resource().getParseResult() == session.parse()
                    && state.edits == session.edits();
                state.baseline = complete;
                if (complete)
                {
                    state.validatedParse = new java.lang.ref.WeakReference<>(session.parse());
                    Method method = session.primary();
                    state.validatedHeader = method == null ? null : header(method);
                    state.validatedScopeMethod = session.scopeOverride() ? methodKey(method) : null;
                    state.validatedNames.clear();
                    for (Method checked : session.methods()) state.validatedNames.add(methodKey(checked));
                    state.affectedNames.clear();
                    state.editedMethods.clear();
                    state.bodyEdits.clear();
                    state.edits = 0;
                    state.declarationMethod = null;
                    if (state.commentSlash < 0)
                    {
                        state.header = null;
                        state.commentMethod = null;
                    }
                    state.changePosition = -1;
                    state.changeShift = 0;
                    state.originalMethodCount = -1;
                }
            }
        }

        /** При правках разных методов EDT передаёт исходный offset с нулевым сдвигом. */
        private static void position(Object source, Object candidate)
        {
            if (!(source instanceof IDocument document) || !(candidate instanceof Issue.IssueImpl issue) || issue.getOffset() == null)
                return;
            try
            {
                int offset = issue.getOffset();
                int length = issue.getLength() == null ? 0 : issue.getLength();
                int end = offset + length;
                State state = documentState(document);
                Session session = null;
                if (state != null)
                    synchronized (state)
                    {
                        session = state.prepared;
                    }
                if (session != null && !session.positionEdits().isEmpty())
                {
                    for (BodyEdit edit : session.positionEdits())
                    {
                        offset = edit.translate(offset, false);
                        end = length == 0 ? offset : Math.max(offset, edit.translate(end, true));
                    }
                    issue.setOffset(offset);
                    if (issue.getLength() != null)
                        issue.setLength(end - offset);
                }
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
        private static final Set<EStructuralFeature> CONTEXT_FEATURES = Set.of(
            MD.getCommonModule_ClientManagedApplication(), MD.getCommonModule_ClientOrdinaryApplication(),
            MD.getCommonModule_Server(), MD.getCommonModule_ExternalConnection());
        private static final Path MODULE_FILE = new Path("Module.bsl"); //$NON-NLS-1$
        private static final String LOG = "common-module-context-rebuild"; //$NON-NLS-1$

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
            Set<Long> moduleIds = new LinkedHashSet<>();
            for (var change : event.getChangeEvents().values())
            {
                EObject changed = change.getObject();
                if (!(changed instanceof CommonModule) || !(changed instanceof IBmObject module))
                    continue;
                if (!java.util.Collections.disjoint(change.getFeatures(), CONTEXT_FEATURES))
                    moduleIds.add(module.bmGetId());
            }
            if (!moduleIds.isEmpty())
                scheduleRefresh(moduleIds);
        }

        private void scheduleRefresh(Set<Long> moduleIds)
        {
            Job job = Job.create("Пересчёт проверок общего модуля", monitor -> //$NON-NLS-1$
            {
                if (monitor.isCanceled())
                    return;
                IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
                IProject project = manager == null ? null : manager.getProject(model);
                if (project == null || !project.isAccessible())
                {
                    Global.tempLog(LOG, "project unavailable moduleIds=" + moduleIds); //$NON-NLS-1$
                    return;
                }
                if (CompareConfigMenuHook.deferDuringMerge(project, () -> scheduleRefresh(moduleIds)))
                {
                    Global.tempLog(LOG, "deferred until merge finishes project=" + project.getName() //$NON-NLS-1$
                        + " moduleIds=" + moduleIds); //$NON-NLS-1$
                    return;
                }
                Set<IFile> files = resolveModuleFiles(project, manager, moduleIds);
                Global.tempLog(LOG, "project=" + project.getName() + " moduleIds=" + moduleIds //$NON-NLS-1$ //$NON-NLS-2$
                    + " files=" + files); //$NON-NLS-1$
                for (IFile file : files)
                {
                    if (monitor.isCanceled())
                        return;
                    publishChangedContext(project, manager, file, monitor);
                    refresh(file);
                }
            });
            job.setSystem(true);
            job.setRule(ForeignModuleModel.SERIAL);
            job.schedule();
        }

        private static void publishChangedContext(IProject project, IBmModelManager models, IFile file,
            IProgressMonitor monitor)
        {
            URI uri = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
            Activator.invalidatePreparedBslModule(uri);
            long stamp = file.getModificationStamp();
            try
            {
                var read = ForeignModuleModel.readFresh(uri, file, resource ->
                {
                    if (!(resource instanceof BslResource bsl) || bsl.getParseResult() == null
                        || bsl.getParseResult().hasSyntaxErrors()
                        || !(bsl.getParseResult().getRootASTElement() instanceof Module module)
                        || !(module.getOwner() instanceof CommonModule)
                        || !(module.getContextDef() instanceof BslContextDef context)
                        || context.getModuleUri() == null || !uri.equals(context.getModuleUri().trimFragment())
                        || context.getEnvironments() == null)
                        return "fresh context unavailable"; //$NON-NLS-1$
                    var naming = bsl.getResourceServiceProvider().get(INamingService.class);
                    String fqn = naming.getDependentObjectFqnAsString(context.getModuleUri(),
                        BslIndexPackage.Literals.MODULE_CONTEXT_DEF_INDEX);
                    Environments fresh = context.getEnvironments();
                    Environments saved = publishedEnvironments(project, models, fqn);
                    Global.tempLog(LOG, "compare uri=" + uri + " stamp=" + stamp //$NON-NLS-1$ //$NON-NLS-2$
                        + " fqn=" + fqn + " saved=" + saved + " fresh=" + fresh); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    if (fresh.equals(saved))
                        return "already published"; //$NON-NLS-1$

                    var provider = Global.getOsgiService(IDerivedDataManagerProvider.class);
                    var derived = provider == null ? null : provider.get(project);
                    if (derived == null || monitor.isCanceled() || file.getModificationStamp() != stamp)
                        return "publication skipped: model unavailable, canceled or file changed"; //$NON-NLS-1$
                    // При смене флагов BM рассчитывает контекст без этапа публикации в сборщике.
                    // Штатный обработчик обновляет и запись BM, и индекс экспортных методов.
                    try
                    {
                        new BslLightClusteringBuilderStateCallback().afterWriteNewResourceDescriptions(bsl);
                    }
                    finally
                    {
                        // Штатный updater выключает автообёртку в текущем потоке сборки.
                        derived.enableAutoWrapping();
                    }
                    return "publication finished: saved=" + publishedEnvironments(project, models, fqn); //$NON-NLS-1$
                });
                Global.tempLog(LOG, "publish uri=" + uri + " result=" + read.value()); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "publish failed for " + uri, error); //$NON-NLS-1$
            }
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

        private static Set<IFile> resolveModuleFiles(IProject project, IBmModelManager manager, Set<Long> moduleIds)
        {
            try
            {
                IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
                Set<IFile> files = lookup == null ? null : manager.executeReadOnlyTask(project, transaction ->
                {
                    Set<IFile> result = new LinkedHashSet<>();
                    for (long id : moduleIds)
                    {
                        EObject object = transaction.getObjectById(id);
                        IFile metadata = object instanceof CommonModule ? lookup.getPlatformResource(object) : null;
                        IFile file = metadata == null ? null : metadata.getParent().getFile(MODULE_FILE);
                        if (file != null && file.isAccessible())
                            result.add(file);
                    }
                    return result;
                });
                return files == null ? Set.of() : files;
            }
            catch (RuntimeException error)
            {
                Global.tempLogException(LOG, "resolve failed for " + project.getName(), error); //$NON-NLS-1$
                return Set.of();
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
        private static final String TOPIC = "save-state-validation"; //$NON-NLS-1$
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
                Global.tempLog(TOPIC, why + " skip busy=" + busy + " file=" + file.getName()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                // #endregion
                return;
            }
            long started = System.nanoTime();
            boolean ok = bsl.validateEditorInputState();
            // #region agent log
            Global.tempLog(TOPIC, why + " validated ok=" + ok + " ms=" //$NON-NLS-1$ //$NON-NLS-2$
                + (System.nanoTime() - started) / 1_000_000 + " file=" + file.getName()); //$NON-NLS-1$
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
