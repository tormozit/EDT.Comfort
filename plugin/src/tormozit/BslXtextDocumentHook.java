package tormozit;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.DigestOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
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
import org.eclipse.core.resources.ProjectScope;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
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
import org.eclipse.xtext.resource.IResourceDescription;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.ui.editor.validation.AnnotationIssueProcessor;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;
import org.eclipse.xtext.validation.CancelableDiagnostician;
import org.eclipse.xtext.validation.CheckMode;
import org.eclipse.xtext.validation.CheckType;
import org.eclipse.xtext.validation.IDiagnosticConverter;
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

import org.osgi.framework.FrameworkUtil;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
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
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleContextDefIndex;
import com._1c.g5.v8.dt.bsl.validation.BslSuppressionProvider.BslSuppressionRange;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeStateWithSubStates;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.bsl.resource.BslLightClusteringBuilderStateCallback;
import com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.bsl.validation.BslCancelableDiagnostician;
import com._1c.g5.v8.dt.bsl.validation.IBslValidationContributor.ContextHolderAdapter;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.core.bm.launch.IBmLaunchLifecycleListenerContributor;
import com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDtProjectManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.lcore.validation.IResourceValidatorListener;
import com._1c.g5.v8.dt.mcore.util.Environment;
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
        DocumentedTypeChecks.install();
        System.getProperties().put("tormozit.bsl.documentedTypeImports", //$NON-NLS-1$
            (java.util.function.Consumer<Object[]>) IncrementalEditorValidation.DocumentationCalls::indexTypeLinks);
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
        if (methods == null)
            methods = DocumentedTypeChecks.scopedTraversal(module);
        var scoped = methods == null ? contents : new IncrementalEditorValidation.ScopedContents(contents, methods);
        return BackgroundJobsStatusLineHook.trackValidationContents(module, scoped);
    }

    static boolean isPartialEditorValidation(Module module)
    {
        return IncrementalEditorValidation.methods(module) != null;
    }

    private static final QualifiedName VALIDATION_MODEL_READ_FINISHED =
        new QualifiedName("tormozit.comfort", "validationModelReadFinished"); //$NON-NLS-1$ //$NON-NLS-2$

    static boolean validationModelReadFinished(Job job)
    {
        return Boolean.TRUE.equals(job.getProperty(VALIDATION_MODEL_READ_FINISHED));
    }

    static boolean isEditorModuleCheck(XtextResource resource)
    {
        var scope = IncrementalEditorValidation.CHECK_SCOPE.get();
        var session = scope == null ? null : scope.get();
        return session != null && session.resource() == resource && session.parse() == resource.getParseResult()
            && IncrementalEditorValidation.activeSession(resource) == session;
    }

    static boolean isCurrentEditorValidation(Resource resource)
    {
        if (!(resource instanceof BslResource bsl) || bsl.getContextHolder() == null
            || !(bsl.getContextHolder().getContext().get(IncrementalEditorValidation.SESSION)
                instanceof IncrementalEditorValidation.Session session))
            return false;
        return session.resource() == bsl && session.parse() == bsl.getParseResult()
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

    static void includeRecomputedMethodsInValidation(Resource resource, List<Method> methods, Set<Method> supporting)
    {
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return;
        synchronized (state)
        {
            if (state.edits > 0)
                for (Method method : methods)
                    if (method.eResource() == resource)
                    {
                        String name = IncrementalEditorValidation.methodKey(method);
                        if (!supporting.contains(method))
                            state.affectedNames.add(name);
                        state.recomputedNames.add(name);
                    }
        }
    }

    static Set<Method> editorValidationTypeMethods(Module module)
    {
        if (!(module.eResource() instanceof BslResource resource))
            return Set.of();
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return Set.of();
        synchronized (state)
        {
            if (state.edits == 0 || state.affectedNames.size() < IncrementalEditorValidation.LARGE_SCOPE_LIMIT)
                return Set.of();
            Set<Method> methods = new LinkedHashSet<>();
            for (Method method : module.allMethods())
                if (state.affectedNames.contains(IncrementalEditorValidation.methodKey(method)))
                    methods.add(method);
            return methods;
        }
    }

    static boolean hasLargeEditorValidationScope(BslResource resource)
    {
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(resource.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return false;
        synchronized (state)
        {
            return state.edits > 0 && state.affectedNames.size() >= IncrementalEditorValidation.LARGE_SCOPE_LIMIT;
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
        prepareTypeRefreshValidation(document, consumers, null);
    }

    record TypeRefreshSelection(Set<URI> methods, long stamp, long revision) { }

    static TypeRefreshSelection selectDocumentationRefresh(IXtextDocument document, Set<URI> consumers,
        Set<URI> affectedBefore, Set<URI> requiredConsumers)
    {
        return selectDocumentationRefresh(document, consumers, affectedBefore, requiredConsumers,
            document::readOnly, CancelIndicator.NullImpl);
    }

    static TypeRefreshSelection selectDocumentationRefresh(IXtextDocument document, Set<URI> consumers,
        Set<URI> affectedBefore, Set<URI> requiredConsumers, IProgressMonitor monitor)
    {
        return selectDocumentationRefresh(document, consumers, affectedBefore, requiredConsumers,
            work -> ContentAssistSessionReloader.readOnlyPeekAstLowPriority(document, monitor, work),
            monitor::isCanceled);
    }

    private static TypeRefreshSelection selectDocumentationRefresh(IXtextDocument document, Set<URI> consumers,
        Set<URI> affectedBefore, Set<URI> requiredConsumers,
        java.util.function.Function<IUnitOfWork<TypeRefreshSelection, XtextResource>, TypeRefreshSelection> read,
        CancelIndicator cancellation)
    {
        if (!(document instanceof IDocumentExtension4 stamped))
            return null;
        long stamp = stamped.getModificationStamp();
        if (stamp == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
            return null;
        return read.apply(resource -> {
            if (!(resource instanceof BslResource bsl) || resource.getParseResult() == null
                || !(resource.getParseResult().getRootASTElement() instanceof Module module)
                || !module.getStatements().isEmpty())
                return null;
            var state = IncrementalEditorValidation.documentState(document);
            if (state == null)
                return null;
            synchronized (state)
            {
                if (!state.baseline || state.edits != 0 || state.active != null || state.validatedParse == null
                    || state.validatedParse.get() != resource.getParseResult())
                {
                    Global.tempLog("bsl-validation-refresh-scope", "phase=queue-fallback module=" + bsl.getURI()
                        + " reason=editor-state baseline=" + state.baseline + " edits=" + state.edits
                        + " active=" + (state.active != null));
                    return null;
                }
                Set<Method> candidates = new LinkedHashSet<>();
                Set<Method> preserved = new LinkedHashSet<>();
                int resolved = 0;
                int resolvedBefore = 0;
                for (Method method : module.allMethods())
                {
                    if (cancellation.isCanceled())
                        return null;
                    URI uri = EcoreUtil.getURI(method);
                    if (affectedBefore.contains(uri))
                    {
                        candidates.add(method);
                        resolvedBefore++;
                    }
                    if (!consumers.contains(uri))
                        continue;
                    resolved++;
                    IncrementalEditorValidation.addGraph(method, BslUtil.getDependMethodsTree(method),
                        state.documentationCalls, candidates, true);
                    if (requiredConsumers.contains(uri) || hasBodyComment(method))
                        preserved.add(method);
                }
                int original = candidates.size();
                boolean limited = IncrementalEditorValidation.LIMITED_DOCUMENTS.containsKey(document)
                    || original >= IncrementalEditorValidation.LARGE_SCOPE_LIMIT;
                if (!limited || resolved != consumers.size() || resolvedBefore != affectedBefore.size()
                    || candidates.stream().anyMatch(method -> method.eResource() != bsl))
                {
                    Global.tempLog("bsl-validation-refresh-scope", "phase=queue-fallback module=" + bsl.getURI()
                        + " consumers=" + consumers.size() + " resolved=" + resolved + " oldCandidates=" + affectedBefore.size()
                        + " resolvedBefore=" + resolvedBefore + " candidates=" + original
                        + " limited=" + limited);
                    return null;
                }
                IncrementalEditorValidation.removeUnchangedTypes(candidates, null, state, bsl, false, preserved,
                    true, cancellation);
                if (cancellation.isCanceled())
                    return null;
                Set<URI> selected = new LinkedHashSet<>();
                for (Method candidate : candidates)
                    selected.add(EcoreUtil.getURI(candidate));
                Global.tempLog("bsl-validation-refresh-scope", "phase=queue-compare module=" + bsl.getURI()
                    + " consumers=" + consumers.size() + " candidates=" + original + " preserved=" + preserved.size()
                    + " selected=" + selected.size());
                return new TypeRefreshSelection(Set.copyOf(selected), stamp, state.typeRefreshRevision);
            }
        });
    }

    private static boolean hasBodyComment(Method method)
    {
        var node = NodeModelUtils.getNode(method);
        if (node == null)
            return true;
        // Боковое описание может менять тип локального выражения при прежней сигнатуре метода.
        int start = node.getOffset();
        for (var leaf : node.getLeafNodes())
            if (leaf.getTotalOffset() >= start && leaf.getGrammarElement() instanceof org.eclipse.xtext.TerminalRule rule
                && "SL_COMMENT".equals(rule.getName()))
                return true;
        return false;
    }

    static boolean prepareTypeRefreshValidation(IDocument document, Set<URI> consumers, TypeRefreshSelection selection)
    {
        var state = IncrementalEditorValidation.documentState(document);
        if (consumers.isEmpty())
            return false;
        if (state == null)
            return true;
        synchronized (state)
        {
            boolean exact = selection != null && document instanceof IDocumentExtension4 stamped
                && stamped.getModificationStamp() == selection.stamp() && state.typeRefreshRevision == selection.revision();
            Set<URI> selected = exact ? selection.methods() : consumers;
            if (selected.isEmpty())
                return false;
            var results = IncrementalEditorValidation.OpeningValidationResults.RESULTS;
            URI module = document instanceof IXtextDocument xtext ? xtext.getResourceURI() : null;
            var saved = module == null ? null : results.get(module);
            if (saved != null && saved.draft().hasBaseline()
                && selected.stream().allMatch(method -> module.equals(method.trimFragment())))
                IncrementalEditorValidation.OpeningValidationResults.retainDraft(module, saved, "type-refresh");
            else
                IncrementalEditorValidation.OpeningValidationResults.invalidate(
                    IncrementalEditorValidation.OpeningValidationResults.projectOf(module), "type-refresh methods=" + selected);
            long revision = ++state.typeRefreshRevision;
            for (URI method : selected)
            {
                var previous = state.pendingTypeRefresh.get(method);
                state.pendingTypeRefresh.put(method, new IncrementalEditorValidation.TypeRefreshEntry(revision,
                    !exact || previous != null && previous.expand()));
            }
            return true;
        }
    }

    static boolean continueSavedValidationAfterClose(IDocument document, Job job)
    {
        var saved = IncrementalEditorValidation.RETAINED_SAVES.get(document);
        return saved != null && saved.editorClosed(job);
    }

    static SavedBslInputChecks.EditorPass batchOpeningCalls(XtextResource resource)
    {
        return IncrementalEditorValidation.BatchOpeningResults.calls(resource);
    }

    static void invalidateOpeningValidationResults(IProject project)
    {
        IncrementalEditorValidation.OpeningValidationResults.invalidate(project, "saved-input-types");
    }

    static byte[] openingDraftIndex(URI module)
    {
        var saved = IncrementalEditorValidation.OpeningValidationResults.RESULTS.get(module);
        return saved == null ? null : saved.draft().baseline();
    }

    static boolean needsOpeningDraftIndex(URI module)
    {
        var saved = IncrementalEditorValidation.OpeningValidationResults.RESULTS.get(module);
        return saved != null && saved.draft().needsBaseline();
    }

    static byte[] rememberOpeningDraftIndex(URI module, byte[] signature)
    {
        var saved = IncrementalEditorValidation.OpeningValidationResults.RESULTS.get(module);
        return saved == null ? null : saved.draft().remember(signature);
    }

    static void openingDraftIndexCompared(URI module, byte[] baseline, boolean restored)
    {
        var saved = IncrementalEditorValidation.OpeningValidationResults.RESULTS.get(module);
        if (saved != null)
            saved.draft().compared(baseline, restored);
    }

    /** Пустой набор означает отсутствие базы для сравнения, null откладывает обновление до окончания проверки. */
    static Set<URI> captureBeforeDocumentationRefresh(Resource resource, Method consumer, CancelIndicator cancellation)
    {
        if (!(resource instanceof BslResource bsl))
            return Set.of();
        var state = (IncrementalEditorValidation.State)EcoreUtil.getAdapter(bsl.eAdapters(),
            IncrementalEditorValidation.State.class);
        if (state == null)
            return Set.of();
        synchronized (state)
        {
            if (state.active != null || state.prepared != null || state.baseline && state.edits != 0)
            {
                Global.tempLog(IncrementalEditorValidation.TIMING_LOG, "phase=defer-doc-type-refresh module=" + resource.getURI()
                    + " consumer=" + consumer.getName() + " baseline=" + state.baseline + " edits=" + state.edits
                    + " active=" + (state.active != null) + " prepared=" + (state.prepared != null));
                return null;
            }
            if (!state.baseline)
                return Set.of();
            long started = System.nanoTime();
            Set<Method> methods = new LinkedHashSet<>();
            IncrementalEditorValidation.addGraph(consumer, BslUtil.getDependMethodsTree(consumer),
                state.documentationCalls, methods, true);
            var snapshot = new IncrementalEditorValidation.TypeSnapshot();
            Set<URI> affected = new LinkedHashSet<>();
            int captured = 0;
            for (Method related : methods)
            {
                if (cancellation.isCanceled())
                    return Set.of();
                affected.add(EcoreUtil.getURI(related));
                if (related.eResource() != resource)
                    continue;
                String key = IncrementalEditorValidation.methodKey(related);
                state.uncheckedDocumentationTypes.add(key);
                if (!state.validatedTypes.containsKey(key))
                {
                    state.validatedTypes.put(key, snapshot.read(related));
                    captured++;
                }
            }
            Global.tempLog(IncrementalEditorValidation.TIMING_LOG, "phase=before-doc-type-refresh module=" + resource.getURI()
                + " consumer=" + consumer.getName() + " candidates=" + methods.size() + " captured=" + captured
                + " elapsedUs=" + (System.nanoTime() - started) / 1_000 + snapshot.diagnostics());
            return affected;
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
        private static final String TIMING_LOG = "bsl-partial-validation-timing";
        private static final String FORMATTING_LOG = "bsl-validation-formatting";
        private static final int LARGE_SCOPE_LIMIT = 50;
        private static final String PREFIX = "tormozit.editorValidation.";
        private static final String SESSION = PREFIX + "session";
        private static final String OPENING_PASS = PREFIX + "openingPass";
        private static final String JOB = "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocumentProvider$BslValidationJob";
        private static final java.util.Map<IDocument, java.lang.ref.WeakReference<State>> DOCUMENT_STATES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, Long> OPENING_DOCUMENT_STAMPS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, Boolean> LIMITED_DOCUMENTS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, OpeningSource> OPENING_SOURCES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, SavedEditorVersion> SAVED_EDITOR_VERSIONS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final Map<IDocument, RetainedSave> RETAINED_SAVES = new ConcurrentHashMap<>();
        private static final ThreadLocal<java.lang.ref.WeakReference<Session>> CHECK_SCOPE = new ThreadLocal<>();

        private record OpeningSource(IFile file, URI module, String fileVersion, String text) {}
        private record SavedEditorVersion(long stamp, String fileVersion, AtomicBoolean editorPublished,
            AtomicBoolean recheckScheduled) {}

        private static final class RetainedSave extends JobChangeAdapter
        {
            private final IXtextDocument document;
            private final IFileEditorInput input;
            private final IDocumentProvider provider;
            private final Job validation;
            private final SavedEditorVersion version;
            private final Display display;
            private volatile boolean closed;
            private boolean retried;

            RetainedSave(IXtextDocument document, IFileEditorInput input, IDocumentProvider provider, Job validation,
                SavedEditorVersion version, Display display)
            {
                this.document = document;
                this.input = input;
                this.provider = provider;
                this.validation = validation;
                this.version = version;
                this.display = display;
            }

            boolean editorClosed(Job job)
            {
                if (job != validation || !current() || PlatformUI.getWorkbench().isClosing())
                {
                    release();
                    return false;
                }
                closed = true;
                traceSavedProof("closed-editor validation retained file=" + input.getFile().getFullPath()
                    + " version=" + version.fileVersion() + " jobState=" + job.getState());
                // EDT при закрытии вкладки сама берёт блокировку модели для очистки BM-сессии.
                // Освобождаем её, затем запускаем частичную проверку на удержанном документе.
                job.cancel();
                resume();
                return true;
            }

            private boolean current()
            {
                return RETAINED_SAVES.get(document) == this && version.equals(SAVED_EDITOR_VERSIONS.get(document))
                    && document instanceof IDocumentExtension4 stamped && stamped.getModificationStamp() == version.stamp()
                    && version.fileVersion().equals(BslModuleVersion.synchronizedFile(input.getFile()));
            }

            @Override public void done(IJobChangeEvent event)
            {
                State state = documentState(document);
                boolean finished = false;
                if (state != null && event.getResult().isOK())
                    synchronized (state)
                    {
                        finished = state.savedPartialPass != null && state.savedPartialPass.stamp() == version.stamp();
                    }
                if (!current() || finished || version.editorPublished().get())
                {
                    if (!finished && !version.editorPublished().get())
                        scheduleSavedModuleRecheck(input.getFile(), version);
                    release();
                }
                else if (closed)
                    resume();
            }

            private void resume()
            {
                display.asyncExec(() ->
                {
                    if (!current() || PlatformUI.getWorkbench().isClosing())
                        release();
                    else if (validation.getState() == Job.NONE)
                    {
                        if (retried)
                        {
                            scheduleSavedModuleRecheck(input.getFile(), version);
                            release();
                            return;
                        }
                        retried = true;
                        Global.invokeVoid(document, "checkAndUpdateAnnotations");
                        if (validation.getState() == Job.NONE)
                        {
                            scheduleSavedModuleRecheck(input.getFile(), version);
                            release();
                        }
                    }
                });
            }

            void release()
            {
                if (!RETAINED_SAVES.remove(document, this))
                    return;
                validation.removeJobChangeListener(this);
                if (!display.isDisposed())
                    display.asyncExec(() -> provider.disconnect(input));
            }
        }

        private static void attachValidation(Object source, Object candidate)
        {
            if (source instanceof IXtextDocument document && source instanceof IDocumentExtension4 stamped
                && candidate instanceof Job job)
            {
                OPENING_DOCUMENT_STAMPS.put(document, stamped.getModificationStamp());
                document.removeDocumentListener(OpeningValidationResults.DOCUMENT_CHANGES);
                document.addDocumentListener(OpeningValidationResults.DOCUMENT_CHANGES);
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
                if (markerManager == null || file == null || monitor.isCanceled() || validated.get())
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
            ReconciledBodyScope reconciledBodyScope;
            int originalMethodCount = -1;
            Session active;
            Session prepared;
            OpeningWork openingWork;
            List<Issue> validatedIssues = List.of();
            String savedBaselineSignature;
            OpeningValidationResults.SavedResult checkedBaseline;
            SavedPartialPass savedPartialPass;
            volatile TabProblems tabProblems;
            java.lang.ref.WeakReference<IParseResult> validatedParse;
            String validatedHeader;
            String validatedScopeMethod;
            boolean validatedFormMemberCheckSuppressed;
            BodyRange range;
            final Map<String, String> editedMethods = new LinkedHashMap<>();
            final List<BodyEdit> bodyEdits = new ArrayList<>();
            List<ValidationToken> formattingTokens;
            final java.util.Set<String> affectedNames = new java.util.HashSet<>();
            final Set<String> recomputedNames = new LinkedHashSet<>();
            final Map<String, MethodTypes> previousTypes = new LinkedHashMap<>();
            final Map<String, MethodTypes> validatedTypes = new LinkedHashMap<>();
            final Set<String> uncheckedDocumentationTypes = new LinkedHashSet<>();
            final java.util.Set<String> validatedNames = new java.util.HashSet<>();
            final Map<URI, TypeRefreshEntry> pendingTypeRefresh = new LinkedHashMap<>();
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

        private record SavedPartialPass(long stamp, IParseResult parse, List<Issue> issues, AtomicBoolean publishing) {}

        private record ReconciledBodyScope(String method, java.lang.ref.WeakReference<IParseResult> result)
        {
            String methodFor(IParseResult parse)
            {
                var previous = result.get();
                return previous != null && parse != null && previous.getRootNode() == parse.getRootNode()
                    && previous.getRootASTElement() == parse.getRootASTElement() ? method : null;
            }
        }

        private record TabProblems(long stamp, MarkerSeverity severity) {}

        private record SuppressedLines(int start, int end, Set<String> checks) {}
        private record CheckedMethod(java.lang.ref.WeakReference<Method> method, int offset,
            Set<SuppressedLines> suppressions, List<Issue> issues) {}
        private record ResumedIssues(List<Issue> issues, int shift) {}

        private static final class OpeningWork
        {
            private final long version;
            private final Set<IProject> projects;
            private final IProject ownProject;
            private final String ownIndex;
            private final String ownFile;
            private final Map<URI, Long> otherDocuments;
            private final Map<String, CheckedMethod> completed = new ConcurrentHashMap<>();
            private final Map<String, Map<String, CheckedMethod>> external = new LinkedHashMap<>();
            private final Set<String> edited = new LinkedHashSet<>();

            OpeningWork(long version, Set<IProject> projects, IFile file, String ownIndex,
                Map<URI, Long> otherDocuments)
            {
                this.version = version;
                this.projects = projects;
                ownProject = file.getProject();
                this.ownIndex = ownIndex;
                ownFile = file.getFullPath().toString();
                this.otherDocuments = otherDocuments;
            }

            boolean current(URI module)
            {
                String reason = !openingResumeAllowed() ? "git-filter"
                    : OpeningValidationResults.openingChange(projects, version, ownProject, ownIndex, ownFile);
                if (reason == null && !otherDocuments.equals(otherDocumentStamps(module, projects)))
                    reason = "other-open-documents";
                if (reason != null)
                    Global.tempLog(TIMING_LOG, "phase=opening-resume-reset module=" + module + " reason=" + reason
                        + " completed=" + completed.size());
                return reason == null;
            }

            void forgetAffected(Method method, DocumentationCalls documentation)
            {
                Set<Method> affected = new LinkedHashSet<>();
                addGraph(method, BslUtil.getDependMethodsTree(method), documentation, affected, true);
                for (Method related : affected)
                {
                    completed.remove(methodKey(related));
                    for (var checks : external.values())
                        checks.remove(methodKey(related));
                }
            }

            void clear()
            {
                completed.clear();
                external.clear();
            }
        }

        private static final class OpeningPass
        {
            private final OpeningWork work;
            private final IDiagnosticConverter converter;
            private final IDocument document;
            private final Map<BasicDiagnostic, Integer> methodStarts = new ConcurrentHashMap<>();
            private final List<ResumedIssues> reused = new ArrayList<>();
            private Set<SuppressedLines> suppressions = Set.of();
            private int reusedMethods;
            private boolean planned;
            private ExternalCheck externalCheck;
            private FullModuleMarkers markersAfterSave;
            private volatile boolean failed;

            OpeningPass(OpeningWork work, IDiagnosticConverter converter, IDocument document)
            {
                this.work = work;
                this.converter = converter;
                this.document = document;
            }

            void plan(Module module, List<?> blocks, DocumentationCalls documentation, Object nativeSuppressions)
            {
                URI uri = module.eResource().getURI();
                if (!work.current(uri))
                {
                    work.clear();
                    return;
                }
                for (Method method : module.allMethods())
                    if (work.edited.contains(methodKey(method)))
                        work.forgetAffected(method, documentation);
                work.edited.clear();
                if (nativeSuppressions instanceof Map<?, ?> ranges)
                {
                    Set<SuppressedLines> all = new LinkedHashSet<>();
                    for (Object group : ranges.values())
                        if (group instanceof Collection<?> values)
                            for (Object value : values)
                                if (value instanceof BslSuppressionRange range)
                                    all.add(new SuppressedLines(range.getStartLine(), range.getEndLine(), Set.copyOf(range.getCheckIds())));
                    suppressions = Set.copyOf(all);
                }
                int checkpoints = work.completed.size();
                blocks.removeIf(block ->
                {
                    if (!(block instanceof Method method))
                        return false;
                    var completed = work.completed.get(methodKey(method));
                    var node = NodeModelUtils.getNode(method);
                    if (completed == null || completed.method().get() != method || node == null
                        || !completed.suppressions().equals(suppressionsAt(node)))
                        return false;
                    reused.add(new ResumedIssues(completed.issues(), node.getTotalOffset() - completed.offset()));
                    reusedMethods++;
                    return true;
                });
                Global.tempLog(TIMING_LOG, "phase=opening-resume-plan module=" + uri + " reused=" + reusedMethods
                    + " remaining=" + (blocks.size() - 1) + " total=" + module.allMethods().size()
                    + " checkpoints=" + checkpoints + " notReused=" + (checkpoints - reusedMethods));
                planned = true;
            }

            private Set<SuppressedLines> suppressionsAt(ICompositeNode node)
            {
                if (suppressions.isEmpty())
                    return Set.of();
                int start = node.getStartLine();
                int end = node.getEndLine();
                Set<SuppressedLines> local = new LinkedHashSet<>();
                for (var range : suppressions)
                    if (range.start() <= end && range.end() >= start)
                        local.add(new SuppressedLines(Math.max(range.start(), start) - start,
                            Math.min(range.end(), end) - start, range.checks()));
                return local;
            }

            private CheckedMethod matching(CheckedMethod checked, Method method, ICompositeNode node)
            {
                return checked != null && checked.method().get() == method && node != null
                    && checked.suppressions().equals(suppressionsAt(node)) ? checked : null;
            }

            private CheckedMethod checked(Method method, ICompositeNode node, List<Issue> issues)
            {
                return new CheckedMethod(new java.lang.ref.WeakReference<>(method), node.getTotalOffset(),
                    suppressionsAt(node), List.copyOf(issues));
            }

            private final class ExternalCheck
            {
                private final String id;
                private final BasicDiagnostic diagnostics;
                private final int start;
                private final Map<String, CheckedMethod> previous;
                private final Set<Method> pending = new LinkedHashSet<>();
                private final List<ResumedIssues> retained = new ArrayList<>();
                private boolean usedScope;

                ExternalCheck(Module module, String id, BasicDiagnostic diagnostics)
                {
                    this.id = id;
                    this.diagnostics = diagnostics;
                    start = diagnostics.getChildren().size();
                    previous = work.external.computeIfAbsent(id, key -> new LinkedHashMap<>());
                    for (Method method : module.allMethods())
                    {
                        var node = NodeModelUtils.getNode(method);
                        var checked = matching(previous.get(methodKey(method)), method, node);
                        if (checked == null)
                            pending.add(method);
                        else
                            retained.add(new ResumedIssues(checked.issues(), node.getTotalOffset() - checked.offset()));
                    }
                }

                void finish(URI module)
                {
                    if (!usedScope)
                        return;
                    record MethodNode(Method method, ICompositeNode node) {}
                    var methodNodes = new java.util.TreeMap<Integer, MethodNode>();
                    for (Method method : pending)
                    {
                        var node = NodeModelUtils.getNode(method);
                        if (node != null)
                            methodNodes.put(node.getTotalOffset(), new MethodNode(method, node));
                    }
                    var byMethod = new java.util.HashMap<Method, List<Issue>>();
                    var children = diagnostics.getChildren();
                    for (int i = start; i < children.size(); i++)
                        converter.convertValidatorDiagnostic(children.get(i), issue ->
                        {
                            if (issue.getOffset() == null || issue.getUriToProblem() != null
                                && !module.equals(issue.getUriToProblem().trimFragment()))
                                return;
                            var entry = methodNodes.floorEntry(issue.getOffset());
                            if (entry != null && issue.getOffset() < entry.getValue().node().getTotalEndOffset())
                                byMethod.computeIfAbsent(entry.getValue().method(), key -> new ArrayList<>()).add(issue);
                        });
                    for (var entry : methodNodes.values())
                    {
                        Method method = entry.method();
                        ICompositeNode node = entry.node();
                        previous.put(methodKey(method), checked(method, node, byMethod.getOrDefault(method, List.of())));
                    }
                    Global.tempLog(TIMING_LOG, "phase=opening-resume-external module=" + module + " check=" + id
                        + " reused=" + retained.size() + " checked=" + pending.size());
                }
            }

            void externalCheck(Module module, String id, BasicDiagnostic diagnostics, IProgressMonitor monitor, boolean entering)
            {
                if (entering)
                {
                    // Эти проверки используют validationContents и относят диагностику к тому же элементу обхода.
                    boolean scoped = ComfortCheckIds.BSL_NUMERIC_INDEX.equals(id)
                        || ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY.equals(id);
                    externalCheck = null;
                    if (planned && !failed && scoped && !monitor.isCanceled())
                        externalCheck = new ExternalCheck(module, id, diagnostics);
                }
                else if (externalCheck != null && externalCheck.id.equals(id) && externalCheck.diagnostics == diagnostics)
                {
                    var finished = externalCheck;
                    externalCheck = null;
                    if (!failed && !monitor.isCanceled())
                        finished.finish(module.eResource().getURI());
                }
            }

            Set<Method> externalScope()
            {
                if (externalCheck == null)
                    return null;
                if (!externalCheck.usedScope)
                {
                    externalCheck.usedScope = true;
                    reused.addAll(externalCheck.retained);
                }
                return externalCheck.pending;
            }

            void checkpoint(Method method, BasicDiagnostic diagnostics, CancelIndicator cancel, boolean entering)
            {
                if (entering)
                {
                    if (!cancel.isCanceled())
                        methodStarts.put(diagnostics, diagnostics.getChildren().size());
                    return;
                }
                Integer start = methodStarts.remove(diagnostics);
                if (start == null || failed || cancel.isCanceled() || method.eResource() == null)
                    return;
                var node = NodeModelUtils.getNode(method);
                if (node == null)
                    return;
                var children = diagnostics.getChildren();
                List<Issue> issues = new ArrayList<>();
                for (int i = start; i < children.size(); i++)
                    converter.convertValidatorDiagnostic(children.get(i), issues::add);
                if (issues.stream().anyMatch(issue -> issue.getOffset() == null || issue.getOffset() < node.getTotalOffset()
                    || issue.getOffset() + (issue.getLength() == null ? 0 : issue.getLength()) > node.getTotalEndOffset()
                    || issue.getUriToProblem() != null
                        && !method.eResource().getURI().equals(issue.getUriToProblem().trimFragment())))
                    return;
                work.completed.put(methodKey(method), checked(method, node, issues));
            }

            List<Issue> merge(IDocument document, List<Issue> fresh)
            {
                List<Issue> result = new ArrayList<>(fresh);
                for (var retained : reused)
                    for (Issue issue : retained.issues())
                    {
                        int offset = issue.getOffset() + retained.shift();
                        // Пересчитываем и строки, даже когда суммарное смещение в символах осталось прежним.
                        result.add(moveIssue(document, issue, offset,
                            offset + (issue.getLength() == null ? 0 : issue.getLength())));
                    }
                return result;
            }
        }

        private record TypeRefreshEntry(long revision, boolean expand) {}

        private record Session(BslResource resource, IParseResult parse, long documentStamp, int edits, boolean partial, boolean opening,
            Method primary, boolean scopeOverride, Set<Method> methods, boolean multipleMethods, boolean restrictNativeScope,
            int originalMethodScope, Set<Method> unchangedTypes, boolean typeRefreshScope, Map<URI, TypeRefreshEntry> typeRefresh,
            Map<String, MethodTypes> checkedTypes,
            List<BodyEdit> issueEdits, List<CheckedRange> checkedRanges,
            boolean formMemberCheckSuppressed, FullModuleMarkers markers, AtomicBoolean waitingForStructureModels,
            AtomicBoolean savedPartialPlan, OpeningPass openingPass) { }

        private record ValidationToken(EObject grammar, String text) { }

        private record MethodTypes(List<Set<StateTypes>> input, List<Set<StateTypes>> output, Set<StateTypes> result) { }

        private record StateTypes(Environments environments, String typeShape) { }

        /** Снимок итоговых типов по средам без ссылок на AST и изменяемые типы EDT. */
        private static final class TypeSnapshot
        {
            private static final Environments[] SINGLE_ENVIRONMENTS = java.util.Arrays.stream(Environment.values())
                .map(Environments::new).toArray(Environments[]::new);

            private final java.util.function.Function<Iterable<? extends TypeItem>, String> typeShape;
            private int missingStates;

            TypeSnapshot()
            {
                this(CancelIndicator.NullImpl);
            }

            TypeSnapshot(CancelIndicator cancellation)
            {
                typeShape = BslDocCommentComputedTypes.typeShapeSignatureReader(cancellation);
            }

            MethodTypes read(Method method)
            {
                try
                {
                    int parameters = method.getFormalParams().size();
                    if (method.getFinalInParamState().size() != parameters
                        || !method.getFinalOutParamState().isEmpty() && method.getFinalOutParamState().size() != parameters)
                        return null;
                    var input = parameters(method.getFinalInParamState());
                    var output = parameters(method.getFinalOutParamState());
                    var result = method instanceof Function function ? states(function.getFinalReturnState()) : Set.<StateTypes>of();
                    return input == null || output == null || result == null ? null : new MethodTypes(input, output, result);
                }
                catch (org.eclipse.core.runtime.OperationCanceledException canceled)
                {
                    return null;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(TIMING_LOG, "type-snapshot method=" + method.getName(), failure);
                    return null;
                }
            }

            private List<Set<StateTypes>> parameters(List<VariableTypeStateProviderCollector> parameters)
            {
                List<Set<StateTypes>> result = new ArrayList<>();
                for (var collector : parameters)
                {
                    var states = states(collector);
                    if (states == null)
                        return null;
                    result.add(states);
                }
                return result;
            }

            private Set<StateTypes> states(VariableTypeStateProviderCollector collector)
            {
                var provider = collector == null ? null : collector.get(TypeSystemMode.NORMAL);
                var finalStates = provider == null ? List.<VariableTypeState>of() : provider.getLastState();
                if (finalStates.isEmpty())
                {
                    provider = collector == null ? null : collector.get(TypeSystemMode.LIGHT);
                    finalStates = provider == null ? List.of() : provider.getLastState();
                }
                if (finalStates.isEmpty() || finalStates.stream().anyMatch(state -> state == null || state.getEnvironments() == null))
                {
                    missingStates++;
                    return null;
                }
                if (finalStates.size() == 1)
                {
                    var state = finalStates.get(0);
                    if (!(state instanceof VariableTreeTypeStateWithSubStates) || state.getEnvironments().isEmpty())
                        return Set.of(new StateTypes(state.getEnvironments(), typeShape.apply(state.getTypes())));
                }

                Set<StateTypes> result = new LinkedHashSet<>();
                Map<Set<TypeItem>, String> signatures = new LinkedHashMap<>();
                Map<String, Environments> environmentsByShape = new LinkedHashMap<>();
                for (var environment : Environment.values())
                {
                    Environments single = SINGLE_ENVIRONMENTS[environment.ordinal()];
                    Set<TypeItem> types = new LinkedHashSet<>();
                    boolean covered = false;
                    for (VariableTypeState state : finalStates)
                    {
                        if (!state.getEnvironments().contains(environment))
                            continue;
                        covered = true;
                        var variants = state instanceof VariableTreeTypeStateWithSubStates tree ? tree.getSubStates(single) : List.<VariableTypeState>of();
                        if (variants.isEmpty())
                            state.getTypes().forEach(types::add);
                        else
                            variants.forEach(variant -> variant.getTypes().forEach(types::add));
                    }
                    if (covered)
                        environmentsByShape.merge(signatures.computeIfAbsent(types, typeShape), single, Environments::add);
                }
                for (VariableTypeState state : finalStates)
                    if (state.getEnvironments().isEmpty())
                        result.add(new StateTypes(Environments.EMPTY, typeShape.apply(state.getTypes())));
                environmentsByShape.forEach((shape, environments) -> result.add(new StateTypes(environments, shape)));
                return result;
            }

            String diagnostics()
            {
                return " missingStates=" + missingStates;
            }
        }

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
                    if ("moduleChecks.end".equals(name))
                        BatchOpeningResults.checksFinished(module);
                    BslStructureInsertCommentTypes.validationTypeRepeatsPhase(module, name);
                }
            });
            properties.put(PREFIX + "progressPlan", (java.util.function.Consumer<Object[]>) plan ->
            {
                if (plan[0] instanceof Module module && plan[1] instanceof Map<?, ?> validationContext
                    && plan[2] instanceof List<?> blocks)
                {
                    Session session = activeSession(module.eResource());
                    if (session == null)
                        DocumentedTypeChecks.restrict(module, blocks);
                    if (session != null && session.restrictNativeScope())
                        blocks.removeIf(block -> block instanceof Method && !session.methods().contains(block));
                    else if (session != null && !session.unchangedTypes().isEmpty())
                        blocks.removeIf(session.unchangedTypes()::contains);
                    Object mode = validationContext.get("check.mode");
                    if (session != null && !session.partial() && session.markers() != null)
                        session.markers().plan(module, mode, blocks);
                    if (session != null && session.openingPass() != null && mode == CheckMode.ALL
                        && blocks.contains(module) && new java.util.HashSet<>(blocks).containsAll(module.allMethods()))
                    {
                        @SuppressWarnings("unchecked")
                        var context = (Map<Object, Object>)validationContext;
                        var pass = session.openingPass();
                        context.put(OPENING_PASS, pass);
                        pass.plan(module, blocks, state(session.resource()).documentationCalls, validationContext.get("SuppressRangesKey"));
                    }
                    int reused = session != null && session.openingPass() != null ? session.openingPass().reusedMethods : 0;
                    BackgroundJobsStatusLineHook.validationPlan(module, validationContext, blocks, reused);
                    if (session != null)
                        Global.tempLog(TIMING_LOG, "phase=method-plan module=" + module.eResource().getURI()
                            + " session=" + Integer.toHexString(System.identityHashCode(session)) + " nanoTime=" + System.nanoTime()
                            + " partial=" + session.partial() + " mode=" + validationContext.get("check.mode")
                            + " originalMethods=" + session.originalMethodScope() + " blocks=" + blocks.size());
                    if (session == null)
                        BatchOpeningResults.plan(module, mode, blocks);
                    else if (session.partial())
                        session.savedPartialPlan().set(mode == CheckMode.ALL && blocks.containsAll(session.methods()));
                }
            });
            properties.put(PREFIX + "progressMethodDone", (BiConsumer<Object, Object>) (context, block) ->
            {
                if (context instanceof Map<?, ?> validationContext && block instanceof Method method)
                    BackgroundJobsStatusLineHook.validationMethodDone(validationContext, method);
            });
            properties.put(PREFIX + "openingMethodCheckpoint", (java.util.function.Consumer<Object[]>) event ->
            {
                if (event[0] instanceof Map<?, ?> context && context.get(OPENING_PASS) instanceof OpeningPass pass
                    && event[1] instanceof Method method && event[2] instanceof BasicDiagnostic diagnostics
                    && context.get(CancelableDiagnostician.CANCEL_INDICATOR) instanceof CancelIndicator cancel)
                {
                    try
                    {
                        pass.checkpoint(method, diagnostics, cancel, Boolean.TRUE.equals(event[3]));
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        pass.failed = true;
                        pass.work.clear();
                        Global.tempLogException(TIMING_LOG, "opening checkpoint method=" + method.getName(), failure);
                    }
                }
            });
            properties.put(PREFIX + "openingExternalCheck", (java.util.function.Consumer<Object[]>) event ->
            {
                if (event[0] instanceof Module module && event[1] instanceof com.e1c.g5.v8.dt.check.ICheck<?> check
                    && event[2] instanceof BasicDiagnostic diagnostics && event[3] instanceof IProgressMonitor monitor)
                {
                    var session = validationSession(module);
                    if (session != null && session.openingPass() != null)
                    {
                        try
                        {
                            session.openingPass().externalCheck(module, check.getCheckId(), diagnostics, monitor,
                                Boolean.TRUE.equals(event[4]));
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            Global.tempLogException(TIMING_LOG, "opening external checkpoint module="
                                + session.resource().getURI() + " check=" + check.getCheckId(), failure);
                        }
                    }
                }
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
            properties.put(PREFIX + "reuseOpeningIssues",
                (BiFunction<Object, Object, Object>) IncrementalEditorValidation::reuseOpeningIssues);
            properties.put(PREFIX + "preserveFastBuildMarkers", (Predicate<Object>) SavedModuleValidation::preserveFastBuildMarkers);
            properties.put(PREFIX + "batchMarkersPublished", (BiConsumer<Object, Object>) BatchOpeningResults::published);
            properties.put(PREFIX + "batchCheckFailed", (BiConsumer<Object, Object>) (target, failure) ->
            {
                BatchOpeningResults.checkFailed(target, failure);
                if (target instanceof EObject element && failure instanceof Throwable exception)
                {
                    Session session = activeSession(element.eResource());
                    if (session != null && session.partial())
                        session.savedPartialPlan().set(false);
                    if (session != null && session.openingPass() != null)
                    {
                        var pass = session.openingPass();
                        boolean canceled = exception instanceof org.eclipse.core.runtime.OperationCanceledException
                            || exception instanceof org.eclipse.xtext.service.OperationCanceledError
                            || exception instanceof com._1c.g5.v8.bm.core.BmTransactionCancelledException;
                        Global.tempLog(TIMING_LOG, "phase=opening-resume-check-interrupted module="
                            + session.resource().getURI() + " canceled=" + canceled
                            + " completed=" + pass.work.completed.size() + " exception=" + exception.getClass().getName());
                        pass.failed = true;
                        if (!canceled)
                            pass.work.clear();
                    }
                }
            });
            properties.put(PREFIX + "workFailure", (BiConsumer<Object, Object>) (failure, target) ->
            {
                if (failure instanceof Throwable exception && target instanceof Resource resource)
                    Global.tempLogException("bsl-editor-validation-failure", "module=" + resource.getURI(), exception);
            });
            properties.put(PREFIX + "issuesBegin", (java.util.function.BiConsumer<Object, Object>) IncrementalEditorValidation::issuesBegin);
            properties.put(PREFIX + "modelReadFinished", (java.util.function.Consumer<Object>)owner ->
            {
                if (owner instanceof Job job && Job.getJobManager().currentJob() == job)
                    job.setProperty(VALIDATION_MODEL_READ_FINISHED, Boolean.TRUE);
            });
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
                        DocumentedTypeChecks.moduleCheck(module, check.getCheckId(), entering);
                        Session session = validationSession(module);
                        if (session != null)
                            Global.tempLog(TIMING_LOG, "phase=" + (entering ? "check.begin" : "check.end")
                                + " module=" + session.resource().getURI()
                                + " session=" + Integer.toHexString(System.identityHashCode(session)) + " nanoTime=" + System.nanoTime()
                                + " thread=" + Thread.currentThread().getName() + " check=" + check.getCheckId());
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
                    Session prepared = state.prepared;
                    return prepared != null && (prepared.partial()
                        || prepared.markers() != null && prepared.markers().reused != null) ? Boolean.TRUE : original;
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
                if (session == null || current.get() != session || session.parse() != resource.getParseResult()
                    || state.edits != session.edits() || resource.getContextHolder() == null
                    || resource.getContextHolder().getContext().get(SESSION) != session)
                    return null;
                return session.partial() ? session.methods() : session.openingPass() == null
                    ? null : session.openingPass().externalScope();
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
            var nativeScope = collection;
            if (session.restrictNativeScope())
                nativeScope = collection.stream().filter(session.methods()::contains).toList();
            else if (!session.unchangedTypes().isEmpty())
                nativeScope = collection.stream().filter(block -> !session.unchangedTypes().contains(block)).toList();
            Set<Object> result = new LinkedHashSet<>();
            if (!session.multipleMethods())
                result.addAll(nativeScope);
            Method current = session.primary();
            for (Method method : session.methods())
                if (method != current && (session.restrictNativeScope() || !current.getCallees().contains(method)))
                    result.add(method);
            result.addAll(nativeScope);
            Global.tempLog(TIMING_LOG, "phase=graph module=" + session.resource().getURI()
                + " session=" + Integer.toHexString(System.identityHashCode(session)) + " nanoTime=" + System.nanoTime()
                + " primary=" + current.getName() + " native=" + collection.size() + " expanded=" + result.size());
            return result;
        }

        private static String methodKey(Method method)
        {
            return method.getUniqueName() == null ? method.getName() : method.getUniqueName();
        }

        private static void notifyLargeScope(URI module)
        {
//            Display display = Display.getDefault();
//            if (display != null && !display.isDisposed())
//                display.asyncExec(() -> ToastNotification.show("Автопроверка модуля",
//                    "В редакторе модуля " + BackgroundJobsStatusLineHook.shortModuleName(module)
//                        + " отключен автопересчет проверок далеких методов (их много)", 10_000));
        }

        private static boolean horizontalSpace(String text)
        {
            return text.chars().allMatch(character -> character == ' ' || character == '\t');
        }

        private static List<ValidationToken> validationTokens(ICompositeNode syntax)
        {
            if (syntax == null)
                return null;
            List<ValidationToken> tokens = new ArrayList<>();
            StringBuilder lineBreaks = new StringBuilder();
            for (var leaf : syntax.getLeafNodes())
            {
                String text = leaf.getText();
                if (text.isEmpty())
                    continue;
                if (leaf.isHidden() && text.chars().allMatch(character ->
                    character == ' ' || character == '\t' || character == '\r' || character == '\n'))
                {
                    lineBreaks.append(text.replace(" ", "").replace("\t", ""));
                    continue;
                }
                if (!lineBreaks.isEmpty())
                {
                    tokens.add(new ValidationToken(null, lineBreaks.toString()));
                    lineBreaks.setLength(0);
                }
                tokens.add(new ValidationToken(leaf.getGrammarElement(), text));
            }
            if (!lineBreaks.isEmpty())
                tokens.add(new ValidationToken(null, lineBreaks.toString()));
            return tokens;
        }

        private static boolean formattingEdit(Method method, IParseResult parse, State state)
        {
            List<ValidationToken> before = state.formattingTokens;
            List<ValidationToken> after = before == null ? null : validationTokens(NodeModelUtils.getNode(method));
            int differentAt = 0;
            boolean sameTokens = false;
            if (before != null && after != null)
            {
                int commonLength = Math.min(before.size(), after.size());
                while (differentAt < commonLength && before.get(differentAt).equals(after.get(differentAt)))
                    differentAt++;
                sameTokens = differentAt == before.size() && differentAt == after.size();
            }
            boolean formatting = sameTokens && !BslSyntaxErrors.hasErrors(parse);
            Global.tempLog(FORMATTING_LOG, "phase=compare module=" + method.eResource().getURI()
                + " method=" + method.getName() + " edits=" + state.edits + " formatting=" + formatting
                + " before=" + (before == null ? -1 : before.size()) + " after=" + (after == null ? -1 : after.size())
                + " commonPrefix=" + differentAt + " sameTokens=" + sameTokens);
            return formatting;
        }

        private static Set<Method> removeUnchangedTypes(Set<Method> methods, Method primary, State state, BslResource resource,
            boolean combinedTypeRefresh, Set<Method> preserved, boolean filterUnchanged,
            CancelIndicator cancellation)
        {
            long started = System.nanoTime();
            var snapshot = new TypeSnapshot(cancellation);
            Set<Method> unchanged = new LinkedHashSet<>();
            Set<Method> returnTypeCallers = new LinkedHashSet<>();
            int changed = 0;
            int unknown = 0;
            int documentationBaselines = 0;
            long snapshotNs = 0;
            long equalityNs = 0;
            long callerLookupNs = 0;
            long diffLogNs = 0;
            int snapshotsRead = 0;
            for (Method method : methods)
            {
                if (cancellation.isCanceled())
                    break;
                String key = methodKey(method);
                boolean canBeRemoved = filterUnchanged && !preserved.contains(method)
                    && (state.edits == 0 || method != primary && !state.editedMethods.containsKey(key));
                long callerLookupStarted = System.nanoTime();
                List<Method> callers = method instanceof Function && method.eResource() == resource
                    ? method.getCallers().stream().filter(Method.class::isInstance).map(Method.class::cast)
                        .filter(caller -> caller.eResource() == resource && (filterUnchanged || !methods.contains(caller)))
                        .toList()
                    : List.of();
                callerLookupNs += System.nanoTime() - callerLookupStarted;
                if (!canBeRemoved && callers.isEmpty())
                    continue;
                MethodTypes before = null;
                if (method.eResource() == resource && (state.edits == 0 || state.recomputedNames.contains(key)))
                {
                    // При совмещённом обновлении снимок перед правкой уже может содержать ещё не проверенные типы.
                    boolean documentationBaseline = state.uncheckedDocumentationTypes.contains(key);
                    if (documentationBaseline)
                        documentationBaselines++;
                    before = combinedTypeRefresh || documentationBaseline ? state.validatedTypes.get(key)
                        : state.previousTypes.getOrDefault(key, state.validatedTypes.get(key));
                }
                MethodTypes after = null;
                if (before != null)
                {
                    long readStarted = System.nanoTime();
                    after = snapshot.read(method);
                    snapshotNs += System.nanoTime() - readStarted;
                    snapshotsRead++;
                }
                long equalityStarted = System.nanoTime();
                boolean sameTypes = after != null && before.equals(after);
                boolean sameReturn = sameTypes || after != null && before.result().equals(after.result());
                equalityNs += System.nanoTime() - equalityStarted;
                if (after == null)
                    unknown++;
                else if (sameTypes)
                {
                    if (canBeRemoved)
                        unchanged.add(method);
                }
                else
                {
                    changed++;
                    if (!sameReturn)
                        returnTypeCallers.addAll(callers);
                    long diffLogStarted = System.nanoTime();
                    Global.tempLog("bsl-validation-type-difference", "module=" + resource.getURI() + " method=" + key
                        + " input=" + changedParameters(before.input(), after.input())
                        + " output=" + changedParameters(before.output(), after.output())
                        + " return=" + (sameReturn ? "=" : before.result() + " -> " + after.result()));
                    diffLogNs += System.nanoTime() - diffLogStarted;
                }
            }
            // Сначала проверяем всю область, поскольку вызывающий может встретиться раньше функции.
            unchanged.removeAll(returnTypeCallers);
            methods.removeAll(unchanged);
            methods.addAll(returnTypeCallers);
            Global.tempLog(TIMING_LOG, "phase=compare-types module=" + resource.getURI()
                + " oldSnapshots=" + state.previousTypes.size() + " checkedSnapshots=" + state.validatedTypes.size()
                + " recomputed=" + state.recomputedNames.size()
                + " documentationBaselines=" + documentationBaselines
                + " unchanged=" + unchanged.size() + " changed=" + changed + " unknown=" + unknown
                + " returnTypeCallers=" + returnTypeCallers.size() + " selected=" + methods.size()
                + " snapshotsRead=" + snapshotsRead + " snapshotUs=" + snapshotNs / 1_000
                + " equalityUs=" + equalityNs / 1_000 + " callerLookupUs=" + callerLookupNs / 1_000
                + " diffLogUs=" + diffLogNs / 1_000 + " canceled=" + cancellation.isCanceled()
                + " elapsedUs=" + (System.nanoTime() - started) / 1_000 + snapshot.diagnostics());
            return unchanged;
        }

        private static List<String> changedParameters(List<Set<StateTypes>> before, List<Set<StateTypes>> after)
        {
            List<String> changes = new ArrayList<>();
            for (int i = 0; i < Math.max(before.size(), after.size()); i++)
            {
                var previous = i < before.size() ? before.get(i) : null;
                var current = i < after.size() ? after.get(i) : null;
                if (!Objects.equals(previous, current))
                    changes.add((i + 1) + ": " + previous + " -> " + current);
            }
            return changes;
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
                            prepareReconcileWithoutTextChange(state, resource, parse, root);
                        }
                        return;
                    }
                    if (!state.baseline && state.edits == 0 && root != null)
                        restoreBaselineBeforeEdit(resource, state, parse, root);
                    invalidateOpeningMethods(state, resource, root, offset, removed);
                    state.reconciledBodyScope = null;
                    String previousHeader = state.header;
                    String previousCommentMethod = state.commentMethod;
                    int previousSlash = state.commentSlash;
                    BodyRange previousRange = state.range;
                    List<ValidationToken> previousTokens = state.formattingTokens;
                    state.formattingTokens = null;
                    state.edits++;
                    state.recomputedNames.clear();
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
                    Method method = containingMethod(leaf);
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
                    boolean previouslyAffected = state.affectedNames.contains(key);
                    for (Method related : affected)
                        state.affectedNames.add(methodKey(related));
                    // При пачке правок сравниваем с состоянием до первой правки.
                    if (state.edits == 1)
                    {
                        long started = System.nanoTime();
                        var snapshot = new TypeSnapshot();
                        for (Method related : affected)
                            if (related.eResource() == resource)
                            {
                                MethodTypes types = snapshot.read(related);
                                if (types != null)
                                    state.previousTypes.put(methodKey(related), types);
                            }
                        Global.tempLog(TIMING_LOG, "phase=snapshot-types module=" + resource.getURI()
                            + " candidates=" + affected.size() + " ready=" + state.previousTypes.size()
                            + " elapsedUs=" + (System.nanoTime() - started) / 1_000 + snapshot.diagnostics());
                    }
                    else if (method instanceof Function && !previouslyAffected)
                    {
                        MethodTypes types = new TypeSnapshot().read(method);
                        if (types != null)
                            state.previousTypes.putIfAbsent(key, types);
                    }
                    // При следующей правке того же метода штатные связи могут ещё не восстановиться.
                    // Обновляем и те методы, чьи результаты только что были пересчитаны на этой модели.
                    boolean reusedScope = state.edits == 1 && state.validatedParse != null
                        && state.validatedParse.get() == parse && resource.getReparseMethod() == method
                        && currentHeader.equals(state.validatedHeader);
                    if (reusedScope)
                        state.affectedNames.addAll(state.validatedNames);
                    // Сравниваем с началом пачки. Промежуточный текст при быстром вводе может отличаться от итогового.
                    if (insideBody && !declaration && !comment)
                    {
                        if (state.edits == 1 && !BslSyntaxErrors.hasErrors(parse))
                            state.formattingTokens = validationTokens(NodeModelUtils.getNode(method));
                        else if (state.editedMethods.size() == 1 && previousMethodHeader != null)
                            state.formattingTokens = previousTokens;
                    }
                    Global.tempLog(FORMATTING_LOG, "phase=edit module=" + resource.getURI() + " method=" + method.getName()
                        + " edits=" + state.edits + " body=" + insideBody + " declaration=" + declaration + " documentation=" + comment
                        + " offset=" + offset + " removed=" + removed + " inserted=" + inserted.length()
                        + " horizontalOnly=" + (horizontalSpace(inserted) && horizontalSpace(source.substring(offset, offset + removed)))
                        + " baselineTokens=" + (state.formattingTokens == null ? -1 : state.formattingTokens.size()));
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
                    Global.tempLogException(TIMING_LOG, "phase=update-baseline-failed module=" + resource.getURI(), error);
                    state.header = null;
                    state.commentMethod = null;
                    state.declarationMethod = null;
                    state.commentSlash = -1;
                    state.range = null;
                }
            }
        }

        private static Method containingMethod(INode leaf)
        {
            if (leaf == null)
                return null;
            Method method = EcoreUtil2.getContainerOfType(NodeModelUtils.findActualSemanticObjectFor(leaf), Method.class);
            if (method != null)
                return method;
            // У незаконченного оператора может не быть семантического объекта.
            for (INode owner = leaf.getParent(); owner != null; owner = owner.getParent())
                if (owner.getSemanticElement() instanceof Method value)
                    return value;
            return null;
        }

        private static void invalidateOpeningMethods(State state, BslResource resource, ICompositeNode root,
            int offset, int removed)
        {
            var work = state.openingWork;
            if (work == null || work.completed.isEmpty() && work.external.isEmpty())
                return;
            Method method = root == null ? null : containingMethod(BslNodeLookup.leafAt(root, offset));
            var node = method == null ? null : NodeModelUtils.findActualNodeFor(method);
            var signature = node == null ? null : BslUtil.getMethodSignatureLastNode(method);
            if (signature == null || offset <= signature.getEndOffset() || offset + removed > bodyEnd(method, node))
            {
                state.openingWork = null;
                Global.tempLog(TIMING_LOG, "phase=opening-resume-invalidate module=" + resource.getURI() + " coverage=all");
                return;
            }
            int before = work.completed.size();
            work.forgetAffected(method, state.documentationCalls);
            work.edited.add(methodKey(method));
            Global.tempLog(TIMING_LOG, "phase=opening-resume-invalidate module=" + resource.getURI()
                + " method=" + method.getName() + " dropped=" + (before - work.completed.size()));
        }

        private static Map<URI, Long> otherDocumentStamps(URI module, Set<IProject> projects)
        {
            Map<URI, Long> stamps = new LinkedHashMap<>();
            for (var document : BslQueryResultTypes.openDocuments())
            {
                URI uri = document.getResourceURI();
                if (uri != null && !uri.equals(module) && projects.contains(OpeningValidationResults.projectOf(uri)))
                    stamps.put(uri, document.getModificationStamp());
            }
            return stamps;
        }

        private static OpeningPass openingPass(State state, BslResource resource, IDocument document)
        {
            URI module = resource.getURI();
            IFile file = module == null ? null : ForeignModuleModel.fileOf(module);
            var services = resource.getResourceServiceProvider();
            var converter = services == null ? null : services.get(IDiagnosticConverter.class);
            if (file == null || converter == null || !openingResumeAllowed() || resource.getResourceSet() == null
                || BslUtil.isBuildOperationResourceSet(resource.getResourceSet()))
                return null;
            var projects = OpeningValidationResults.resourceProjects(file.getProject());
            if (projects == null)
                return null;
            projects = OpeningValidationResults.withBslDependencies(projects,
                resource.getResourceSet().getResources().stream().filter(BslResource.class::isInstance)
                    .map(Resource::getURI).toList());
            String ownIndex = FullModuleMarkers.exportIndexName(resource);
            var previous = state.openingWork;
            boolean sameScope = previous != null && previous.projects.equals(projects)
                && java.util.Objects.equals(previous.ownIndex, ownIndex);
            if (previous != null && !sameScope)
                Global.tempLog(TIMING_LOG, "phase=opening-resume-reset module=" + module + " reason=scope"
                    + " completed=" + previous.completed.size() + " previousProjects=" + previous.projects
                    + " projects=" + projects + " previousIndex=" + previous.ownIndex + " index=" + ownIndex);
            if (!sameScope || !previous.current(module))
            {
                long version = OpeningValidationResults.start();
                if (version < 0)
                    return null;
                state.openingWork = new OpeningWork(version, projects, file, ownIndex,
                    otherDocumentStamps(module, projects));
            }
            return new OpeningPass(state.openingWork, converter, document);
        }

        private static boolean openingResumeAllowed()
        {
            var git = Global.getOsgiService(IGitMarkerFilterManager.class);
            return git != null && !git.isFilterApplied();
        }

        private static void prepareReconcileWithoutTextChange(State state, BslResource resource, IParseResult parse,
            ICompositeNode root)
        {
            // Handly вызывает update(0, 0, ""). Для разрешения ссылок нужен полный вид того же результата.
            boolean partialParse = resource.isOnlyMethodReparse();
            Method method = resource.getReparseMethod();
            String key = method != null ? methodKey(method)
                : state.reconciledBodyScope == null ? null : state.reconciledBodyScope.methodFor(parse);
            boolean pendingBody = state.baseline && state.edits > 0 && state.edits == state.bodyEdits.size()
                && key != null && state.header != null && state.header.equals(state.editedMethods.get(key));
            boolean scopedTypeRefresh = state.baseline && state.edits == 0
                && state.validatedParse != null && state.validatedParse.get() == parse
                && !state.pendingTypeRefresh.isEmpty() && !state.pendingTypeRefresh.containsKey(resource.getURI());
            if (partialParse)
            {
                resource.setParseResult(BslSyntaxErrors.copyAsFullResult(parse, root));
                // Меняется обёртка результата, а AST и текст проверенной версии остаются прежними.
                if (scopedTypeRefresh)
                    state.validatedParse = new java.lang.ref.WeakReference<>(resource.getParseResult());
            }
            state.reconciledBodyScope = pendingBody
                ? new ReconciledBodyScope(key, new java.lang.ref.WeakReference<>(resource.getParseResult())) : null;
            if (!pendingBody && !scopedTypeRefresh)
                state.baseline = false;
            Global.tempLog(TIMING_LOG, "phase=reconcile-no-edit module=" + resource.getURI()
                + " partialParse=" + partialParse + " pending=" + state.pendingTypeRefresh.size()
                + " scopedTypeRefresh=" + scopedTypeRefresh + " pendingBody=" + pendingBody
                + " method=" + key + " edits=" + state.edits + " recordedEdits=" + state.bodyEdits.size()
                + " baseline=" + state.baseline);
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
            CancelIndicator cancellation = values.length > 2 && values[2] instanceof CancelIndicator cancel
                ? cancel : CancelIndicator.NullImpl;
            if (document instanceof IXtextDocument xtext)
                BslQueryResultTypes.prepareOpeningQueryTypes(xtext, resource, cancellation);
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
                    if (scopeKey == null && state.reconciledBodyScope != null)
                        scopeKey = state.reconciledBodyScope.methodFor(parse);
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
                    boolean formattingEdit = "body".equals(reason) && formattingEdit(method, parse, state);
                    Map<URI, TypeRefreshEntry> typeRefresh = Map.copyOf(state.pendingTypeRefresh);
                    List<Method> refreshed = List.of();
                    boolean combineTypeRefresh = false;
                    if (!fullModuleRequested && !typeRefresh.isEmpty())
                    {
                        boolean bodyEdit = "body".equals(reason);
                        reason = "type-refresh-full";
                        boolean wholeModule = typeRefresh.containsKey(resource.getURI());
                        boolean patches = patchesReady();
                        boolean validStamp = stamp == 0 || stamp == -1;
                        boolean editorResourceSet = resource.getResourceSet() != null
                            && !BslUtil.isBuildOperationResourceSet(resource.getResourceSet());
                        boolean methodOnlyModule = parsedModule != null && parsedModule.getStatements().isEmpty();
                        if (!wholeModule && patches && state.baseline
                            && (sameModel || bodyEdit)
                            && validStamp && editorResourceSet && methodOnlyModule)
                        {
                            refreshed = parsedModule.allMethods().stream()
                                .filter(candidateMethod -> typeRefresh.containsKey(EcoreUtil.getURI(candidateMethod))).toList();
                            if (refreshed.size() == typeRefresh.size())
                            {
                                combineTypeRefresh = bodyEdit;
                                if (combineTypeRefresh)
                                    reason = "body";
                                else
                                {
                                    method = refreshed.get(0);
                                    reason = "type-refresh";
                                }
                            }
                            else
                                reason = "type-refresh-missing-method";
                        }
                        Global.tempLog("bsl-validation-refresh-scope", "module=" + resource.getURI()
                            + " body=" + bodyEdit + " pending=" + typeRefresh.size() + " resolved=" + refreshed.size()
                            + " reason=" + reason + " combined=" + combineTypeRefresh
                            + " wholeModule=" + wholeModule + " patches=" + patches + " baseline=" + state.baseline
                            + " sameModel=" + sameModel + " stamp=" + stamp + " editorResourceSet=" + editorResourceSet
                            + " methodOnlyModule=" + methodOnlyModule + " methods=" + typeRefresh.keySet());
                    }
                    Set<Method> methods = new LinkedHashSet<>();
                    List<CheckedRange> ranges = new ArrayList<>();
                    int originalMethodScope = 0;
                    boolean comparedTypes = false;
                    Set<Method> unchangedTypes = Set.of();
                    boolean typeRefreshScope = "type-refresh".equals(reason);
                    boolean partial = typeRefreshScope || "body".equals(reason) || "unchanged-model".equals(reason);
                    boolean multipleMethods = typeRefreshScope || combineTypeRefresh || partial && !edited.isEmpty();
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
                        Set<Method> selectedForRefresh = new LinkedHashSet<>();
                        for (Method refreshedMethod : refreshed)
                            if (typeRefresh.get(EcoreUtil.getURI(refreshedMethod)).expand())
                                addGraph(refreshedMethod, BslUtil.getDependMethodsTree(refreshedMethod),
                                    state.documentationCalls, methods, true);
                            else
                                selectedForRefresh.add(refreshedMethod);
                        methods.addAll(selectedForRefresh);
                        if (!typeRefreshScope)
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
                        originalMethodScope = methods.size();
                        partial = state.bodyEdits.size() == state.edits
                            && state.validatedIssues.stream().noneMatch(issue -> issue.getOffset() == null || issue.getOffset() < 0);
                        comparedTypes = partial && originalMethodScope >= LARGE_SCOPE_LIMIT && methods.size() > selectedForRefresh.size();
                        if (partial && methods.size() > selectedForRefresh.size())
                            unchangedTypes = removeUnchangedTypes(methods, method, state, resource, combineTypeRefresh,
                                selectedForRefresh, comparedTypes, cancellation);
                        boolean canceled = cancellation.isCanceled();
                        Global.tempLog(TIMING_LOG, "phase=scope-type-comparison module=" + resource.getURI()
                            + " methods=" + originalMethodScope + " canceled=" + canceled);
                        if (canceled)
                            return;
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
                    }
                    if (typeRefreshScope && !partial)
                    {
                        method = nativeMethod;
                    }
                    boolean scopeOverride = partial && (typeRefreshScope || method != nativeMethod);
                    var retainedSave = RETAINED_SAVES.get(document);
                    if (!partial && retainedSave != null && retainedSave.closed
                        && Job.getJobManager().currentJob() == retainedSave.validation)
                    {
                        traceSavedProof("closed-editor partial scope unavailable module=" + resource.getURI() + " reason=" + reason);
                        retainedSave.release();
                        retainedSave.validation.cancel();
                        return;
                    }
                    Long openingStamp = OPENING_DOCUMENT_STAMPS.get(document);
                    boolean opening = openingStamp != null && document instanceof IDocumentExtension4 stamped
                        && stamped.getModificationStamp() == openingStamp.longValue() && state.edits == 0
                        && !partial && parse != null && !resource.isOnlyMethodReparse();
                    long documentStamp = document instanceof IDocumentExtension4 stamped
                        ? stamped.getModificationStamp() : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
                    OpeningPass openingPass = !fullModuleRequested && !partial && openingStamp != null && parsedModule != null
                        && document.getNumberOfLines() > ComfortSettings.getOpeningValidationMinLines()
                        ? openingPass(state, resource, document) : null;
                    boolean exactTypeRefresh = typeRefreshScope && typeRefresh.values().stream().noneMatch(TypeRefreshEntry::expand);
                    Session session = new Session(resource, parse, documentStamp, state.edits, partial, opening,
                        method, scopeOverride, methods, multipleMethods, partial && exactTypeRefresh,
                        originalMethodScope, partial ? unchangedTypes : Set.of(), partial && typeRefreshScope, typeRefresh,
                        new LinkedHashMap<>(),
                        partial ? List.copyOf(state.bodyEdits) : List.of(), List.copyOf(ranges), formMemberCheckSuppressed,
                        partial ? null : FullModuleMarkers.begin(resource, parse, document,
                            opening ? state.openingValidationRetried : null, false),
                        new AtomicBoolean(), new AtomicBoolean(), openingPass);
                    state.active = session;
                    holder.getContext().put(SESSION, session);
                    if (partial && (comparedTypes || exactTypeRefresh) && LIMITED_DOCUMENTS.putIfAbsent(document, Boolean.TRUE) == null)
                        notifyLargeScope(resource.getURI());
                    Global.tempLog(TIMING_LOG, "phase=scope module=" + resource.getURI()
                        + " session=" + Integer.toHexString(System.identityHashCode(session)) + " nanoTime=" + System.nanoTime()
                        + " stamp=" + documentStamp + " reason=" + reason + " partial=" + partial + " edits=" + state.edits
                        + " primary=" + (method == null ? null : method.getName()) + " selected=" + methods.size()
                        + " originalMethods=" + originalMethodScope + " comparedTypes=" + comparedTypes + " formattingEdit=" + formattingEdit
                        + " combinedTypeRefresh=" + combineTypeRefresh + " refreshedMethods=" + refreshed.size()
                        + " previous=" + state.validatedNames.size() + " affected=" + state.affectedNames.size());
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
            private static final String INDEX_LOG = "bsl-documented-type-imports"; //$NON-NLS-1$
            private static final java.util.regex.Pattern SEE_WORD =
                java.util.regex.Pattern.compile("\\b(?:см|see)\\b",
                    java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

            private static void indexTypeLinks(Object[] arguments)
            {
                if (!(arguments[1] instanceof Module module) || !(module.eResource() instanceof BslResource resource)
                    || !(arguments[0] instanceof List<?> imports) || resource.getURI() == null)
                    return;
                CancelIndicator cancel = arguments[2] instanceof CancelIndicator indicator ? indicator : CancelIndicator.NullImpl;
                var services = resource.getResourceServiceProvider();
                var provider = services == null ? null : services.get(BslMultiLineCommentDocumentationProvider.class);
                var found = new LinkedHashSet<org.eclipse.xtext.naming.QualifiedName>();
                try
                {
                    if (provider == null || !resource.getURI().isPlatformResource())
                        return;
                    boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
                    for (Method method : module.allMethods())
                    {
                        if (cancel.isCanceled())
                            return;
                        if (provider.getDocumentationNodes(method).stream()
                            .noneMatch(node -> SEE_WORD.matcher(node.getText()).find()))
                            continue;
                        var links = new LinkedHashSet<LinkPart>();
                        collectTypeLinks(BslCommentUtils.parseTemplateComment(method, oldFormat, provider), links);
                        if (!oldFormat)
                            collectTypeLinks(BslCommentUtils.parseTemplateComment(method, true, provider), links);
                        var seen = new LinkedHashSet<String>();
                        String consumer = EcoreUtil.getURI(method).fragment();
                        for (LinkPart link : links)
                        {
                            if (cancel.isCanceled())
                                return;
                            if (!seen.add(link.getInitialContent()))
                                continue;
                            EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveIndexedTarget(link, method, services);
                            URI targetUri = target instanceof BslContextDefMethod exported && exported.isRetVal()
                                ? exported.getSourceUri() : target instanceof Function function && function.isExport()
                                    ? EcoreUtil.getURI(function) : null;
                            if (targetUri == null || !targetUri.hasFragment())
                                continue;
                            if (targetUri.isRelative())
                                targetUri = targetUri.resolve(resource.getURI());
                            String name = target instanceof BslContextDefMethod exported ? exported.getName()
                                : ((Function)target).getName();
                            if (name != null && consumer != null && targetUri.isPlatformResource()
                                && !targetUri.trimFragment().equals(resource.getURI()))
                                found.add(org.eclipse.xtext.naming.QualifiedName.create(DocumentedTypeChecks.TYPE_IMPORT,
                                    targetUri.trimFragment().toPlatformString(true).toLowerCase(Locale.ROOT),
                                    name.toLowerCase(Locale.ROOT), consumer.toLowerCase(Locale.ROOT)));
                        }
                    }
                    if (!cancel.isCanceled())
                    {
                        @SuppressWarnings("unchecked")
                        var names = (List<org.eclipse.xtext.naming.QualifiedName>)imports;
                        names.addAll(found);
                    }
                }
                catch (RuntimeException | LinkageError failure)
                {
                    if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                        throw failure;
                    Global.tempLogException(INDEX_LOG, "module=" + resource.getURI(), failure);
                }
                finally
                {
                    Global.tempLog(INDEX_LOG, "module=" + resource.getURI() + " canceled=" + cancel.isCanceled()
                        + " dependencies=" + found);
                }
            }

            private static void collectTypeLinks(BslDocumentationComment comment, Set<LinkPart> links)
            {
                if (comment == null)
                    return;
                LinkPart signature = BslStructureInsertCommentTypes.inheritedDocumentationLink(comment);
                if (signature != null)
                    links.add(signature);
                var parameters = comment.getParametersSection();
                if (parameters != null)
                    for (var field : parameters.getParameterDefinitions())
                        field.getTypeSections().forEach(section -> collectLinks(section, links));
                var returns = comment.getReturnSection();
                if (returns != null)
                {
                    returns.getReturnTypes().forEach(section -> collectLinks(section, links));
                    if (returns.getReturnTypes().isEmpty())
                        collectLinks(returns.getDescription(), links);
                }
            }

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
            if (markers == null && session != null && !cancel.isCanceled() && resource.getParseResult() == session.parse())
            {
                var opening = session.openingPass();
                if (opening != null && opening.planned && !opening.failed && !session.waitingForStructureModels().get())
                {
                    var saved = SAVED_EDITOR_VERSIONS.get(opening.document);
                    if (saved != null && saved.stamp() == session.documentStamp()
                        && opening.document instanceof IDocumentExtension4 document
                        && document.getModificationStamp() == saved.stamp() && opening.work.current(resource.getURI()))
                    {
                        markers = FullModuleMarkers.begin(resource, session.parse(), opening.document, null, false);
                        if (markers != null)
                        {
                            markers.coveredPlan = saved.fileVersion().equals(markers.fileVersion);
                            opening.markersAfterSave = markers;
                        }
                        Global.tempLog(FullModuleMarkers.LOG, "save during opening validation module=" + resource.getURI()
                            + " stamp=" + saved.stamp() + " ready=" + (markers != null && markers.coveredPlan));
                    }
                }
            }
            // ExceptionDiagnostic содержит исключение связывания Xtext, а не синтаксическую ошибку BSL.
            for (Resource.Diagnostic problem : resource.getErrors())
                if (problem instanceof ExceptionDiagnostic failure)
                {
                    Global.tempLogException("bsl-editor-validation-failure",
                        "module=" + resource.getURI() + " origin=resource", failure.getException());
                    if (markers != null)
                        markers.invalidate("linking-error");
                }
            if (markers != null && markers.reused == null && !cancel.isCanceled()
                && resource.getParseResult() == session.parse())
                markers.finishModel();
            synchronized (state)
            {
                if (session == null || state.active != session)
                    return;
                state.active = null;
                boolean canceled = cancel.isCanceled();
                boolean sameParse = resource.getParseResult() == session.parse();
                boolean complete = !canceled && sameParse && state.edits == session.edits();
                if (complete && session.partial() && !session.waitingForStructureModels().get())
                    captureCheckedTypes(session, cancel);
                else if (complete)
                    Global.tempLog(TIMING_LOG, "phase=checked-types-skipped module=" + resource.getURI()
                        + " reason=" + (session.waitingForStructureModels().get() ? "pending-structure-models" : "full-validation"));
                if (complete && !cancel.isCanceled())
                    state.prepared = session;
                else
                {
                    state.prepared = null;
                    discardIncompleteValidation(state, session, "finish");
                }
            }
        }

        private static void discardIncompleteValidation(State state, Session session, String phase)
        {
            // Частичный результат ещё не слит с прежними диагностическими сообщениями.
            // Сохраняем их и всю пачку правок для следующей попытки.
            if (!session.partial())
                state.baseline = false;
            if (session.openingPass() != null)
                Global.tempLog(TIMING_LOG, "phase=opening-resume-paused module=" + session.resource().getURI()
                    + " completed=" + session.openingPass().work.completed.size());
            Global.tempLog(TIMING_LOG, "phase=discard-validation module=" + session.resource().getURI()
                + " at=" + phase + " stamp=" + session.documentStamp() + " partial=" + session.partial()
                + " baseline=" + state.baseline + " edits=" + state.edits + " recordedEdits=" + state.bodyEdits.size());
        }

        private static Object reuseOpeningIssues(Object target, Object indicator)
        {
            if (!(target instanceof BslResource resource) || !(indicator instanceof CancelIndicator cancel))
                return null;
            Session session = activeSession(resource);
            if (session == null || !session.opening() || session.markers() == null)
                return null;
            FullModuleMarkers markers = session.markers();
            if (markers.openingJob == null || markers.openingResultsVersion < 0 || resource.getParseResult() != session.parse())
                return null;
            return session.typeRefresh().isEmpty() ? markers.reuseOpeningIssues(cancel) : null;
        }

        private static void captureCheckedTypes(Session session, CancelIndicator cancel)
        {
            long started = System.nanoTime();
            var snapshot = new TypeSnapshot(cancel);
            Set<Method> checked = session.methods();
            int ready = 0;
            for (Method method : checked)
            {
                if (cancel.isCanceled())
                    break;
                if (method.eResource() == session.resource())
                {
                    MethodTypes types = snapshot.read(method);
                    session.checkedTypes().put(methodKey(method), types);
                    if (types != null)
                        ready++;
                }
            }
            Global.tempLog(TIMING_LOG, "phase=checked-types module=" + session.resource().getURI()
                + " candidates=" + checked.size() + " ready=" + ready + " canceled=" + cancel.isCanceled()
                + " elapsedUs=" + (System.nanoTime() - started) / 1_000 + snapshot.diagnostics());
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

        private static final class OpeningValidationResults
        {
            private static final String LOG = "bsl-opening-validation-reuse";
            private static final AtomicLong VERSION = new AtomicLong();
            private static final AtomicLong GLOBAL_INVALIDATION = new AtomicLong();
            private static final AtomicLong GLOBAL_EDIT = new AtomicLong();
            private static final Map<IProject, Long> INVALIDATIONS = new ConcurrentHashMap<>();
            private static final Map<IProject, OpeningChanges> OPENING_CHANGES = new ConcurrentHashMap<>();
            private static final Map<IProject, OpeningChanges> OPENING_SAVES = new ConcurrentHashMap<>();
            private static final Map<IProject, Long> EDITS = new ConcurrentHashMap<>();
            private static final AtomicLong MARKER_CHANGES = new AtomicLong();
            private static final Map<IProject, Long> MARKER_VERSIONS = new ConcurrentHashMap<>();
            private static final Map<URI, Result> RESULTS = new ConcurrentHashMap<>();
            private static boolean observingSettings;

            private record OpeningChange(long version, String index, String reason) {}

            // Достаточно двух последних событий с разными индексами: из сравнения исключается ровно один свой индекс.
            private record OpeningChanges(OpeningChange latest, OpeningChange previous)
            {
                OpeningChanges record(OpeningChange change)
                {
                    if (change.version() > latest.version())
                        return new OpeningChanges(change, java.util.Objects.equals(change.index(), latest.index())
                            ? previous : latest);
                    if (!java.util.Objects.equals(change.index(), latest.index())
                        && (previous == null || change.version() > previous.version()))
                        return new OpeningChanges(latest, change);
                    return this;
                }

                OpeningChange relevant(String excludedIndex)
                {
                    return excludedIndex != null && excludedIndex.equals(latest.index()) ? previous : latest;
                }
            }

            private static final IDocumentListener DOCUMENT_CHANGES = new IDocumentListener()
            {
                @Override public void documentAboutToBeChanged(DocumentEvent event)
                {
                    if (event.getLength() != 0 || event.getText() != null && !event.getText().isEmpty())
                    {
                        var retained = RETAINED_SAVES.get(event.getDocument());
                        if (retained != null)
                            retained.release();
                        rememberOpeningSource(event.getDocument());
                    }
                    documentChange(event, "before");
                }

                @Override public void documentChanged(DocumentEvent event)
                {
                    // Снимок активной проверки может быть получен между уведомлением и сменой текста.
                    documentChange(event, "after");
                }

                private void documentChange(DocumentEvent event, String phase)
                {
                    if (event.getLength() != 0 || event.getText() != null && !event.getText().isEmpty())
                    {
                        URI module = event.getDocument() instanceof IXtextDocument xtext ? xtext.getResourceURI() : null;
                        // Сохранённая версия продолжает существовать, пока изменения только в редакторе.
                        IProject project = projectOf(module);
                        long edit = recordChange(project, GLOBAL_EDIT, EDITS);
                        BatchOpeningResults.invalidate(project, edit);
                        Result saved = module == null ? null : RESULTS.get(module);
                        if (saved != null)
                            saved.draft().edited();
                        Global.tempLog(LOG, "editor edit=" + edit + " phase=" + phase + " module=" + module
                            + " offset=" + event.getOffset() + " removed=" + event.getLength()
                            + " inserted=" + (event.getText() == null ? 0 : event.getText().length()));
                    }
                }
            };

            private record Result(long version, String fileVersion, Map<URI, String> dependencies,
                PublishedMarkers markers, SavedBslInputChecks.CheckedCalls checkedCalls,
                IBmModel model, String indexName, DraftIndex draft, Set<IProject> projects) {}

            static IProject projectOf(URI uri)
            {
                return uri == null || !uri.isPlatformResource() ? null
                    : ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1));
            }

            static Set<IProject> resourceProjects(IProject project)
            {
                var manager = Global.getOsgiService(IDtProjectManager.class);
                var dtProject = manager == null ? null : manager.getDtProject(project);
                if (dtProject == null)
                    return null;
                var parent = manager.findParentProject(dtProject);
                IProject base = parent == null ? null : parent.getWorkspaceProject();
                return base == null || base.equals(project) ? Set.of(project) : Set.of(project, base);
            }

            static Set<IProject> withBslDependencies(Set<IProject> projects, Collection<URI> dependencies)
            {
                Set<IProject> scope = new LinkedHashSet<>(projects);
                for (URI dependency : dependencies)
                {
                    IProject project = projectOf(dependency);
                    if (project != null)
                        scope.add(project);
                }
                return Set.copyOf(scope);
            }

            private static long recordChange(IProject project, AtomicLong global, Map<IProject, Long> changes)
            {
                long version = VERSION.incrementAndGet();
                if (project == null)
                    global.accumulateAndGet(version, Math::max);
                else
                    changes.merge(project, version, Math::max);
                return version;
            }

            static boolean unchanged(Set<IProject> projects, long since, boolean edits)
            {
                if (GLOBAL_INVALIDATION.get() > since || edits && GLOBAL_EDIT.get() > since)
                    return false;
                for (IProject project : projects)
                    if (INVALIDATIONS.getOrDefault(project, 0L) > since || edits && EDITS.getOrDefault(project, 0L) > since)
                        return false;
                return true;
            }

            static boolean unchangedEdits(Set<IProject> projects, long since)
            {
                if (GLOBAL_EDIT.get() > since)
                    return false;
                for (IProject project : projects)
                    if (EDITS.getOrDefault(project, 0L) > since)
                        return false;
                return true;
            }

            static String openingChange(Set<IProject> projects, long since, IProject ownProject, String ownIndex,
                String ownFile)
            {
                if (GLOBAL_INVALIDATION.get() > since)
                    return "global-invalidation";
                for (IProject project : projects)
                {
                    var changes = OPENING_CHANGES.get(project);
                    boolean own = project.equals(ownProject);
                    var relevant = changes == null ? null : changes.relevant(own ? ownIndex : null);
                    if (relevant != null && relevant.version() > since)
                        return "project=" + project.getName() + " " + relevant.reason();
                    var saves = OPENING_SAVES.get(project);
                    var saved = saves == null ? null : saves.relevant(own ? ownFile : null);
                    if (saved != null && saved.version() > since)
                        return "project=" + project.getName() + " " + saved.reason();
                }
                return null;
            }

            private static final class DraftIndex
            {
                private boolean edited;
                private boolean restored;
                private byte[] original;

                synchronized void edited()
                {
                    if (restored)
                        original = null;
                    edited = true;
                    restored = false;
                }

                synchronized byte[] baseline()
                {
                    return original;
                }

                synchronized boolean needsBaseline()
                {
                    return edited && original == null;
                }

                synchronized byte[] remember(byte[] signature)
                {
                    if (needsBaseline())
                        original = signature;
                    return original;
                }

                synchronized boolean hasBaseline()
                {
                    return original != null;
                }

                synchronized void compared(byte[] baseline, boolean matches)
                {
                    if (original == baseline)
                        restored = matches;
                }

                synchronized boolean matchesSavedIndex()
                {
                    return !edited || original == null || restored;
                }
            }

            private record PersistentInputs(String fileVersion, String settings, Map<URI, String> indexes) {}

            private record SavedResult(PersistentInputs inputs, Map<URI, String> dependencies, Map<URI, String> indexNames,
                PublishedMarkers markers, SavedBslInputChecks.CheckedCalls checkedCalls) {}

            private static final class PersistentResults
            {
                private static final int FORMAT = 8;
                private static final int MAX_FILE_SIZE = 16 * 1024 * 1024;
                private static final String LOG = "bsl-opening-validation-disk";
                private static final List<String> PREFERENCES = List.of("com._1c.g5.v8.dt.bsl",
                    "com._1c.g5.v8.dt.bsl.ui", "com.e1c.g5.v8.dt.check", "com._1c.g5.v8.dt.ql");

                private static java.nio.file.Path file(URI module)
                {
                    var digest = markerDigest();
                    var state = Activator.getDefault().getStateLocation();
                    return state.append("bsl-opening-validation").append(HexFormat.of().formatHex(
                        digest.digest(module.toString().getBytes(StandardCharsets.UTF_8))) + ".bin").toFile().toPath();
                }

                static SavedResult read(URI module)
                {
                    try
                    {
                        var path = file(module);
                        if (!Files.isRegularFile(path) || Files.size(path) > MAX_FILE_SIZE)
                            return null;
                        try (var in = new DataInputStream(new java.io.BufferedInputStream(Files.newInputStream(path))))
                        {
                            if (in.readInt() != FORMAT || !module.toString().equals(in.readUTF()))
                                return null;
                            var inputs = new PersistentInputs(in.readUTF(), in.readUTF(), readMap(in));
                            var dependencies = readMap(in);
                            var indexes = readMap(in);
                            String markerSignature = in.readUTF();
                            int markerCount = readSize(in);
                            int count = readSize(in);
                            Map<MarkerKey, IssueDetails> details = new LinkedHashMap<>();
                            for (int i = 0; i < count; i++)
                            {
                                var key = new MarkerKey(in.readUTF(), in.readInt());
                                String severity = readNullable(in);
                                String type = readNullable(in);
                                String[] data = null;
                                if (in.readBoolean())
                                {
                                    data = new String[readSize(in)];
                                    for (int j = 0; j < data.length; j++)
                                        data[j] = readNullable(in);
                                }
                                details.put(key, new IssueDetails(severity == null ? null : Severity.valueOf(severity),
                                    type == null ? null : CheckType.valueOf(type), data,
                                    readInt(in), readInt(in), readInt(in)));
                            }
                            var calls = SavedBslInputChecks.CheckedCalls.readFrom(in);
                            if (in.read() != -1)
                                return null;
                            return new SavedResult(inputs, dependencies, indexes,
                                new PublishedMarkers(markerSignature, markerCount, Map.copyOf(details)), calls);
                        }
                    }
                    catch (IOException | RuntimeException failure)
                    {
                        Global.tempLogException(LOG, "read module=" + module, failure);
                        return null;
                    }
                }

                static boolean write(URI module, SavedResult saved, BooleanSupplier current)
                {
                    java.nio.file.Path pending = null;
                    try
                    {
                        var path = file(module);
                        Files.createDirectories(path.getParent());
                        pending = Files.createTempFile(path.getParent(), "validation-", ".part");
                        try (var out = new DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(pending))))
                        {
                            out.writeInt(FORMAT);
                            out.writeUTF(module.toString());
                            out.writeUTF(saved.inputs().fileVersion());
                            out.writeUTF(saved.inputs().settings());
                            writeMap(out, saved.inputs().indexes());
                            writeMap(out, saved.dependencies());
                            writeMap(out, saved.indexNames());
                            out.writeUTF(saved.markers().signature());
                            out.writeInt(saved.markers().count());
                            out.writeInt(saved.markers().details().size());
                            for (var entry : saved.markers().details().entrySet())
                            {
                                out.writeUTF(entry.getKey().signature());
                                out.writeInt(entry.getKey().occurrence());
                                IssueDetails detail = entry.getValue();
                                writeNullable(out, Objects.toString(detail.severity(), null));
                                writeNullable(out, Objects.toString(detail.type(), null));
                                out.writeBoolean(detail.data() != null);
                                if (detail.data() != null)
                                {
                                    out.writeInt(detail.data().length);
                                    for (String value : detail.data())
                                        writeNullable(out, value);
                                }
                                writeInt(out, detail.lineEnd());
                                writeInt(out, detail.column());
                                writeInt(out, detail.columnEnd());
                            }
                            saved.checkedCalls().writeTo(out);
                        }
                        boolean published = current.getAsBoolean() && Files.size(pending) <= MAX_FILE_SIZE;
                        if (published)
                            Files.move(pending, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                        Global.tempLog(LOG, "write module=" + module + " stored=" + published
                            + " markers=" + saved.markers().count());
                        traceSavedProof("write module=" + module + " version=" + saved.inputs().fileVersion()
                            + " stored=" + published + " markers=" + saved.markers().count());
                        return published;
                    }
                    catch (IOException | RuntimeException failure)
                    {
                        Global.tempLogException(LOG, "write module=" + module, failure);
                        return false;
                    }
                    finally
                    {
                        if (pending != null)
                            try
                            {
                                Files.deleteIfExists(pending);
                            }
                            catch (IOException failure)
                            {
                                Global.tempLogException(LOG, "cleanup module=" + module, failure);
                            }
                    }
                }

                static PersistentInputs snapshot(IFile file, BslResource resource, Map<URI, String> indexes,
                    CancelIndicator cancel)
                {
                    return indexes.isEmpty() ? null : snapshot(file, resource, indexes, null, cancel);
                }

                static PersistentInputs verify(IFile file, BslResource resource, SavedResult saved, CancelIndicator cancel)
                {
                    return verify(file, resource, saved, saved.inputs().fileVersion(), cancel);
                }

                static PersistentInputs verify(IFile file, BslResource resource, SavedResult saved,
                    String fileVersion, CancelIndicator cancel)
                {
                    var expected = saved.inputs();
                    if (expected.indexes().isEmpty())
                        return null;

                    // The editor can regenerate its own export index on opening the same saved source.
                    // The index name still identifies this module for tracking unsaved drafts.
                    URI module = resource.getURI();
                    var indexes = new LinkedHashMap<>(saved.indexNames());
                    var versions = new LinkedHashMap<>(expected.indexes());
                    indexes.remove(module);
                    boolean ownIndexSkipped = versions.remove(module) != null;
                    Global.tempLog(LOG, "lookup file=" + file.getFullPath() + " ownIndexSkipped=" + ownIndexSkipped
                        + " dependencyIndexes=" + versions.size());
                    return snapshot(file, resource, indexes,
                        new PersistentInputs(fileVersion, expected.settings(), versions), cancel);
                }

                private static PersistentInputs snapshot(IFile file, BslResource resource, Map<URI, String> indexes,
                    PersistentInputs expected, CancelIndicator cancel)
                {
                    if (cancel.isCanceled())
                        return null;
                    try
                    {
                        String fileVersion = BslModuleVersion.synchronizedFile(file);
                        if (fileVersion == null || expected != null && !expected.fileVersion().equals(fileVersion))
                        {
                            Global.tempLog(LOG, "lookup file=" + file.getFullPath()
                                + " match=false reason=module-version settings=skipped indexes=skipped");
                            traceSavedProof("lookup file=" + file.getFullPath() + " checkedVersion="
                                + (expected == null ? null : expected.fileVersion())
                                + " fileVersion=" + fileVersion);
                            return null;
                        }
                        Set<IProject> projects = resourceProjects(file.getProject());
                        if (projects == null)
                            return null;
                        long started = System.nanoTime();
                        String settings = settings(file.getProject(), projects);
                        long settingsUs = (System.nanoTime() - started) / 1_000;
                        if (expected != null && !expected.settings().equals(settings))
                        {
                            Global.tempLog(LOG, "lookup file=" + file.getFullPath()
                                + " match=false reason=settings settingsUs=" + settingsUs + " indexes=skipped");
                            return null;
                        }
                        if (cancel.isCanceled())
                            return null;
                        Map<URI, String> indexVersions = Map.of();
                        if (!indexes.isEmpty())
                        {
                            started = System.nanoTime();
                            var provider = resource.getResourceServiceProvider().get(ExportMethodTypeProvider.class);
                            indexVersions = provider == null ? null : indexVersions(provider, indexes, cancel);
                            long indexesUs = (System.nanoTime() - started) / 1_000;
                            Global.tempLog(LOG, "type indexes file=" + file.getFullPath()
                                + " observed=" + (indexVersions == null ? 0 : indexVersions.size()) + " expected=" + indexes.size()
                                + " provider=" + (provider != null) + " canceled=" + cancel.isCanceled()
                                + " settingsUs=" + settingsUs + " indexesUs=" + indexesUs);
                            if (indexVersions == null || cancel.isCanceled())
                                return null;
                        }
                        if (expected != null && !expected.indexes().equals(indexVersions))
                        {
                            var observed = indexVersions;
                            var changed = expected.indexes().entrySet().stream()
                                .filter(entry -> !entry.getValue().equals(observed.get(entry.getKey())))
                                .map(Map.Entry::getKey).sorted(Comparator.comparing(URI::toString)).toList();
                            Global.tempLog(LOG, "lookup file=" + file.getFullPath()
                                + " match=false reason=indexes settings=true changedIndexes=" + changed);
                            return null;
                        }
                        if (expected != null && !settings.equals(settings(file.getProject(), projects)))
                        {
                            Global.tempLog(LOG, "lookup file=" + file.getFullPath()
                                + " match=false reason=settings-changed-during-lookup");
                            return null;
                        }
                        if (!fileVersion.equals(BslModuleVersion.synchronizedFile(file)))
                        {
                            Global.tempLog(LOG, "lookup file=" + file.getFullPath()
                                + " match=false reason=module-version-changed");
                            return null;
                        }
                        return new PersistentInputs(fileVersion, settings, indexVersions);
                    }
                    catch (IOException | BackingStoreException | RuntimeException | LinkageError failure)
                    {
                        Global.tempLogException(LOG, "snapshot file=" + file.getFullPath(), failure);
                        return null;
                    }
                }

                private static String settings(IProject project, Set<IProject> projects)
                    throws IOException, BackingStoreException
                {
                    var digest = markerDigest();
                    var repository = Global.getOsgiService(ICheckRepository.class);
                    if (repository == null)
                        throw new IOException("Check settings are unavailable");
                    try (var out = new DataOutputStream(new DigestOutputStream(OutputStream.nullOutputStream(), digest)))
                    {
                        var scope = projects.stream().map(IProject::getName).sorted().toList();
                        out.writeInt(scope.size());
                        for (String name : scope)
                            writeMarkerField(out, name);
                        writeMarkerField(out, java.util.Locale.getDefault().toLanguageTag());
                        writeMarkerField(out, repository.getActiveSettingsProfile(project));
                        out.writeBoolean(repository.getCheckProcessPreferences().isHideLegacyCheckResults());
                        for (var uid : repository.getChecks(description -> true).stream()
                            .sorted(Comparator.comparing(check -> check.getContributorId() + "/" + check.getCheckId())).toList())
                        {
                            writeMarkerField(out, uid.getContributorId());
                            writeMarkerField(out, uid.getCheckId());
                            var setup = repository.getSettings(uid, project);
                            out.writeBoolean(setup != null);
                            if (setup == null)
                                continue;
                            out.writeBoolean(setup.isEnabled());
                            out.writeBoolean(setup.isProtectedObjectCheckEnabled());
                            writeMarkerField(out, setup.getSeverity());
                            writeMarkerField(out, setup.getType());
                            var parameters = new TreeMap<>(setup.getParameters());
                            out.writeInt(parameters.size());
                            for (var entry : parameters.entrySet())
                            {
                                writeMarkerField(out, entry.getKey());
                                writeMarkerField(out, entry.getValue().getValue());
                            }
                        }
                        for (String node : PREFERENCES)
                        {
                            preferenceTree(out, InstanceScope.INSTANCE.getNode(node));
                            preferenceTree(out, new ProjectScope(project).getNode(node));
                        }
                        var bundles = FrameworkUtil.getBundle(BslXtextDocumentHook.class).getBundleContext().getBundles();
                        var versions = Arrays.stream(bundles).filter(bundle -> bundle.getSymbolicName() != null)
                            .filter(bundle -> {
                                String name = bundle.getSymbolicName();
                                return name.startsWith("tormozit.") || name.startsWith("org.eclipse.xtext")
                                    || name.startsWith("com._1c.g5.") || name.startsWith("com.e1c.g5.");
                            })
                            .map(bundle -> bundle.getSymbolicName() + ":" + bundle.getVersion()).sorted().toList();
                        for (String version : versions)
                            writeMarkerField(out, version);
                    }
                    return HexFormat.of().formatHex(digest.digest());
                }

                private static void preferenceTree(DataOutputStream out, Preferences node)
                    throws IOException, BackingStoreException
                {
                    writeMarkerField(out, node.absolutePath());
                    String[] keys = node.keys();
                    Arrays.sort(keys);
                    out.writeInt(keys.length);
                    for (String key : keys)
                    {
                        writeMarkerField(out, key);
                        writeMarkerField(out, node.get(key, null));
                    }
                    String[] children = node.childrenNames();
                    Arrays.sort(children);
                    out.writeInt(children.length);
                    for (String child : children)
                        preferenceTree(out, node.node(child));
                }

                private static Map<URI, String> indexVersions(ExportMethodTypeProvider provider, Map<URI, String> names,
                    CancelIndicator cancel)
                {
                    var models = Global.getOsgiService(IBmModelManager.class);
                    if (models == null)
                        return null;
                    Map<String, Map<URI, String>> byProject = new TreeMap<>();
                    names.forEach((uri, name) -> byProject.computeIfAbsent(uri.segment(1), unused -> new LinkedHashMap<>())
                        .put(uri, name));
                    Map<URI, String> signatures = new LinkedHashMap<>();
                    for (var entry : byProject.entrySet())
                    {
                        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(entry.getKey());
                        IBmModel model = models.getModel(project);
                        if (model == null || cancel.isCanceled())
                            return null;
                        var current = model.getEngine().getCurrentTransaction();
                        Boolean complete = current != null
                            ? readIndexSignatures(provider, current, entry.getValue(), signatures, cancel)
                            : models.executeReadOnlyTask(project,
                                transaction -> readIndexSignatures(provider, transaction, entry.getValue(), signatures, cancel));
                        if (!Boolean.TRUE.equals(complete))
                            return null;
                    }
                    return Map.copyOf(signatures);
                }

                private static boolean readIndexSignatures(ExportMethodTypeProvider provider, IBmTransaction transaction,
                    Map<URI, String> names, Map<URI, String> signatures, CancelIndicator cancel)
                {
                    for (var entry : names.entrySet())
                    {
                        if (cancel.isCanceled())
                            return false;
                        var blob = transaction.getBlob(entry.getValue());
                        if (blob == null)
                        {
                            signatures.put(entry.getKey(), "missing");
                            continue;
                        }
                        if (blob.getLength() == 0)
                        {
                            signatures.put(entry.getKey(), "empty");
                            continue;
                        }
                        try (var input = blob.getContent())
                        {
                            if (input == null)
                                return false;
                            byte[] version = BslTypesComputerHook.exportIndexSignature(provider, entry.getKey(), input, cancel);
                            if (version == null)
                                return false;
                            signatures.put(entry.getKey(), HexFormat.of().formatHex(version));
                        }
                        catch (IOException | ReflectiveOperationException | NoSuchAlgorithmException | RuntimeException failure)
                        {
                            Global.tempLogException(LOG, "type index module=" + entry.getKey() + " blob=" + entry.getValue(), failure);
                            return false;
                        }
                    }
                    return true;
                }

                private static Map<URI, String> readMap(DataInputStream in) throws IOException
                {
                    Map<URI, String> values = new LinkedHashMap<>();
                    int count = readSize(in);
                    for (int i = 0; i < count; i++)
                        values.put(URI.createURI(in.readUTF()), in.readUTF());
                    return Map.copyOf(values);
                }

                private static void writeMap(DataOutputStream out, Map<URI, String> values) throws IOException
                {
                    out.writeInt(values.size());
                    for (var entry : values.entrySet())
                    {
                        out.writeUTF(entry.getKey().toString());
                        out.writeUTF(entry.getValue());
                    }
                }

                private static int readSize(DataInputStream in) throws IOException
                {
                    int size = in.readInt();
                    if (size < 0 || size > 1_000_000)
                        throw new IOException("Invalid validation record size");
                    return size;
                }

                private static String readNullable(DataInputStream in) throws IOException
                {
                    return in.readBoolean() ? in.readUTF() : null;
                }

                private static void writeNullable(DataOutputStream out, String value) throws IOException
                {
                    out.writeBoolean(value != null);
                    if (value != null)
                        out.writeUTF(value);
                }

                private static Integer readInt(DataInputStream in) throws IOException
                {
                    return in.readBoolean() ? in.readInt() : null;
                }

                private static void writeInt(DataOutputStream out, Integer value) throws IOException
                {
                    out.writeBoolean(value != null);
                    if (value != null)
                        out.writeInt(value);
                }
            }

            private record MarkerText(String code, String message, String uri, boolean syntaxError,
                Integer offset, Integer length, Integer line)
            {
                MarkerText(Issue issue)
                {
                    this(issue.getCode(), issue.getMessage(), Objects.toString(issue.getUriToProblem(), null),
                        issue.isSyntaxError(), issue.getOffset(), issue.getLength(), issue.getLineNumber());
                }

                MarkerText(Marker marker)
                {
                    this(marker.getCheckId(), marker.getMessage(), StandardExtraInfo.TEXT_URI_TO_PROBLEM.get(marker),
                        Boolean.TRUE.equals(StandardExtraInfo.TEXT_SYNTAX_ERROR.get(marker)),
                        StandardExtraInfo.TEXT_OFFSET.get(marker), StandardExtraInfo.TEXT_LENGTH.get(marker),
                        StandardExtraInfo.TEXT_LINE.get(marker));
                }
            }

            private record StoredMarker(MarkerSeverity severity, MarkerText text) {}

            private record MarkerKey(String signature, int occurrence) {}

            // EDT stores the marker text and position. Only Xtext fields absent from the marker need a supplement.
            private record IssueDetails(Severity severity, CheckType type, String[] data, Integer lineEnd,
                Integer column, Integer columnEnd)
            {
                static IssueDetails from(Issue issue, MarkerSeverity markerSeverity)
                {
                    Severity severity = issue.getSeverity();
                    CheckType type = issue.getType();
                    String[] data = issue.getData();
                    if (severity == editorSeverity(markerSeverity) && type == CheckType.NORMAL && data == null
                        && issue.getLineNumberEnd() == null && issue.getColumn() == null && issue.getColumnEnd() == null)
                        return null;
                    return new IssueDetails(severity, type, data == null ? null : data.clone(), issue.getLineNumberEnd(),
                        issue.getColumn(), issue.getColumnEnd());
                }

                void apply(Issue.IssueImpl issue)
                {
                    issue.setSeverity(severity);
                    issue.setType(type);
                    issue.setData(data == null ? null : data.clone());
                    issue.setLineNumberEnd(lineEnd);
                    issue.setColumn(column);
                    issue.setColumnEnd(columnEnd);
                }
            }

            private record PublishedMarkers(String signature, int count, Map<MarkerKey, IssueDetails> details) {}

            private record MarkerVersion(long allProjects, Long project) {}

            private static MarkerVersion markerVersion(IProject project)
            {
                return new MarkerVersion(MARKER_CHANGES.get(), MARKER_VERSIONS.get(project));
            }

            private static Severity editorSeverity(MarkerSeverity severity)
            {
                return switch (severity)
                {
                    case ERRORS, BLOCKER, CRITICAL, MAJOR -> Severity.ERROR;
                    case MINOR -> Severity.WARNING;
                    case TRIVIAL, NONE -> Severity.INFO;
                };
            }

            static StoredMarker storedMarker(URI module, Issue issue)
            {
                return new StoredMarker(ProblemIndicatorSupport.bslSeverity(module, List.of(issue)), new MarkerText(issue));
            }

            static Map<StoredMarker, Integer> markerCounts(URI module, List<Issue> issues)
            {
                Map<StoredMarker, Integer> counts = new LinkedHashMap<>();
                for (Issue issue : issues)
                    counts.merge(storedMarker(module, issue), 1, Integer::sum);
                return counts;
            }

            static PublishedMarkers expectedMarkers(URI module, List<Issue> issues)
            {
                List<String> signatures = new ArrayList<>(issues.size());
                Map<String, Integer> occurrences = new LinkedHashMap<>();
                Map<MarkerKey, IssueDetails> details = new LinkedHashMap<>();
                for (Issue issue : issues)
                {
                    var marker = storedMarker(module, issue);
                    String signature = markerSignature(marker);
                    signatures.add(signature);
                    int occurrence = occurrences.merge(signature, 1, Integer::sum);
                    var supplement = IssueDetails.from(issue, marker.severity());
                    if (supplement != null)
                        details.put(new MarkerKey(signature, occurrence), supplement);
                }
                return new PublishedMarkers(markerSetSignature(signatures), signatures.size(), Map.copyOf(details));
            }

            private static MessageDigest markerDigest()
            {
                try
                {
                    return MessageDigest.getInstance("SHA-256");
                }
                catch (NoSuchAlgorithmException failure)
                {
                    throw new IllegalStateException(failure);
                }
            }

            private static String markerSignature(StoredMarker marker)
            {
                MarkerText text = marker.text();
                var digest = markerDigest();
                try (var out = new DataOutputStream(new DigestOutputStream(OutputStream.nullOutputStream(), digest)))
                {
                    writeMarkerField(out, marker.severity());
                    writeMarkerField(out, text.code());
                    writeMarkerField(out, text.message());
                    writeMarkerField(out, text.uri());
                    out.writeBoolean(text.syntaxError());
                    writeMarkerField(out, text.offset());
                    writeMarkerField(out, text.length());
                    writeMarkerField(out, text.line());
                }
                catch (IOException failure)
                {
                    throw new java.io.UncheckedIOException(failure);
                }
                return HexFormat.of().formatHex(digest.digest());
            }

            private static void writeMarkerField(DataOutputStream out, Object value) throws IOException
            {
                if (value == null)
                    out.writeInt(-1);
                else
                {
                    byte[] bytes = value.toString().getBytes(StandardCharsets.UTF_8);
                    out.writeInt(bytes.length);
                    out.write(bytes);
                }
            }

            private static String markerSetSignature(List<String> signatures)
            {
                var digest = markerDigest();
                // Each element is a fixed-length SHA-256 digest. Sorting preserves duplicate markers.
                signatures.sort(null);
                for (String signature : signatures)
                    digest.update(signature.getBytes(StandardCharsets.US_ASCII));
                return HexFormat.of().formatHex(digest.digest());
            }

            static synchronized long start()
            {
                if (!observingSettings)
                {
                    var settings = Global.getOsgiService(ICheckRepository.class);
                    var suppressions = Global.getOsgiService(ISuppressSettingsManager.class);
                    var markers = Global.getOsgiService(IMarkerManagerV2.class);
                    if (settings == null || suppressions == null || markers == null)
                        return -1;
                    markers.addListener(event ->
                    {
                        var projects = event == null ? null : event.getChangedProjects();
                        if (projects == null || projects.isEmpty())
                            MARKER_CHANGES.incrementAndGet();
                        else
                            for (IProject project : projects)
                                MARKER_VERSIONS.merge(project, 1L, Long::sum);
                    });
                    settings.addChangeListener(new ICheckSettingsChangeListener()
                    {
                        @Override public void onChange(IProject project, Collection<CheckSettingsChange> changes)
                        {
                            invalidate(project, "check-settings changes=" + changes.size());
                        }

                        @Override public void onPreferenceChange(IProject project)
                        {
                            invalidate(project, "check-preference");
                        }
                    });
                    suppressions.addListener(uri -> invalidate(projectOf(uri), "suppression uri=" + uri));
                    ResourcesPlugin.getWorkspace().addResourceChangeListener(event ->
                    {
                        for (IProject project : changedProjects(event))
                        {
                            IFile saved = savedEditorFile(event, project);
                            if (saved == null)
                                invalidate(project, "workspace event=" + event.getType());
                            else
                                invalidateEditorSave(project, saved);
                        }
                    }, IResourceChangeEvent.POST_CHANGE | IResourceChangeEvent.PRE_CLOSE | IResourceChangeEvent.PRE_DELETE);
                    observingSettings = true;
                }
                return VERSION.get();
            }

            static Set<IProject> changedProjects(IResourceChangeEvent event)
            {
                return changedProjects(event, null);
            }

            static Set<IProject> changedProjects(IResourceChangeEvent event, IFile savedFile)
            {
                if (event.getType() != IResourceChangeEvent.POST_CHANGE)
                {
                    IResource resource = event.getResource();
                    return resource == null || resource.getProject() == null ? Set.of() : Set.of(resource.getProject());
                }
                IResourceDelta delta = event.getDelta();
                if (delta == null)
                    return Set.of();
                IProject project = delta.getResource().getProject();
                if (project != null)
                    return FullModuleMarkers.changesResources(delta, savedFile) ? Set.of(project) : Set.of();
                Set<IProject> changed = new LinkedHashSet<>();
                for (IResourceDelta child : delta.getAffectedChildren())
                {
                    project = child.getResource().getProject();
                    if (project != null && FullModuleMarkers.changesResources(child, savedFile))
                        changed.add(project);
                }
                return changed;
            }

            private static IFile savedEditorFile(IResourceChangeEvent event, IProject project)
            {
                if (event.getType() != IResourceChangeEvent.POST_CHANGE || event.getDelta() == null)
                    return null;
                IResourceDelta delta = event.getDelta();
                if (!project.equals(delta.getResource().getProject()))
                    delta = delta.findMember(project.getFullPath());
                if (delta == null)
                    return null;
                IFile file = savedEditorFile(delta);
                return file != null && !FullModuleMarkers.changesResources(delta, file) ? file : null;
            }

            private static IFile savedEditorFile(IResourceDelta delta)
            {
                if (delta.getKind() != IResourceDelta.CHANGED)
                    return null;
                if (delta.getResource() instanceof IFile file)
                    return (delta.getFlags() & IResourceDelta.CONTENT) != 0 && SavedModuleValidation.matchesSaveStamp(file)
                        ? file : null;
                for (IResourceDelta child : delta.getAffectedChildren())
                {
                    IFile file = savedEditorFile(child);
                    if (file != null)
                        return file;
                }
                return null;
            }

            private static void invalidateEditorSave(IProject project, IFile file)
            {
                String path = file.getFullPath().toString();
                String reason = "editor-save file=" + path;
                long version = recordChange(project, GLOBAL_INVALIDATION, INVALIDATIONS);
                recordOpeningChange(OPENING_SAVES, project, new OpeningChange(version, path, reason));
                invalidateStored(project, reason, false, version);
            }

            static void invalidate(IProject project, String reason)
            {
                invalidate(project, reason, false);
            }

            static void invalidate(IProject project, String reason, boolean derivedIndexesOnly)
            {
                invalidate(project, reason, derivedIndexesOnly, null);
            }

            static void invalidate(IProject project, String reason, boolean derivedIndexesOnly, String index)
            {
                long version = recordChange(project, GLOBAL_INVALIDATION, INVALIDATIONS);
                if (project != null)
                    recordOpeningChange(OPENING_CHANGES, project, new OpeningChange(version, index, reason));
                invalidateStored(project, reason, derivedIndexesOnly, version);
            }

            private static void recordOpeningChange(Map<IProject, OpeningChanges> history, IProject project, OpeningChange change)
            {
                history.compute(project, (unused, changes) -> changes == null
                    ? new OpeningChanges(change, null) : changes.record(change));
            }

            private static void invalidateStored(IProject project, String reason, boolean derivedIndexesOnly, long version)
            {
                RESULTS.entrySet().removeIf(entry -> entry.getValue().version() < version
                    && (project == null || entry.getValue().projects().contains(project)));
                if (!derivedIndexesOnly)
                    BatchOpeningResults.invalidate(project, version);
                Global.tempLog(LOG, "invalidated version=" + version + " project=" + project + " reason=" + reason);
            }

            static boolean retainIndexDraft(IBmModel model, String name)
            {
                for (var entry : RESULTS.entrySet())
                {
                    Result saved = entry.getValue();
                    if (saved.model() == model && name.equals(saved.indexName()) && saved.draft().hasBaseline())
                    {
                        retainDraft(entry.getKey(), saved, "index=" + name);
                        return true;
                    }
                }
                return false;
            }

            static void retainDraft(URI module, Result saved, String reason)
            {
                IProject project = projectOf(module);
                long edit = recordChange(project, GLOBAL_EDIT, EDITS);
                RESULTS.entrySet().removeIf(entry -> (!module.equals(entry.getKey()) || entry.getValue() != saved)
                    && (project == null || entry.getValue().projects().contains(project)));
                Global.tempLog(LOG, "draft retained module=" + module + " edit=" + edit + " reason=" + reason);
            }

            static List<Issue> readStoredIssues(IFile file, URI module, PublishedMarkers expected, CancelIndicator cancel)
            {
                return readStoredIssues(file, module, expected, cancel, true);
            }

            static List<Issue> readStoredIssues(IFile file, URI module, PublishedMarkers expected, CancelIndicator cancel,
                boolean tryProjectScope)
            {
                var manager = Global.getOsgiService(IMarkerManagerV2.class);
                String path = module.toPlatformString(true);
                if (manager == null || path == null)
                {
                    Global.tempLog(LOG, "markers module=" + module + " status=unavailable");
                    return null;
                }
                IProject project = file.getProject();
                var reader = manager.createReader(project);
                var ids = List.<Object>of(file.getFullPath().toString(), path, module.toPlatformString(false),
                    module.toString());
                List<StoredMarker> actual;
                try (var markers = reader.markers(MarkerFilter.createObjectFilter(project, ids)))
                {
                    actual = collectMarkers(module, markers, cancel);
                }
                List<Issue> issues = actual.isEmpty() && tryProjectScope ? null : restoreIssues(actual, expected);
                if (issues != null)
                {
                    Global.tempLog(LOG, "markers module=" + module + " scope=object match=true issues=" + issues.size()
                        + " supplements=" + expected.details().size());
                    return issues;
                }
                if (!tryProjectScope || cancel.isCanceled())
                    return null;
                // The object index can omit markers. Verify the complete module set via the project index.
                try (var markers = reader.markers(MarkerFilter.createProjectFilter(project)))
                {
                    actual = collectMarkers(module, markers, cancel);
                }
                issues = restoreIssues(actual, expected);
                Global.tempLog(LOG, "markers module=" + module + " scope=project match=" + (issues != null)
                    + " expected=" + expected.count() + " actual=" + actual.size() + " supplements=" + expected.details().size());
                return issues;
            }

            private static List<StoredMarker> collectMarkers(URI module, java.util.stream.Stream<Marker> markers,
                CancelIndicator cancel)
            {
                return markers.takeWhile(marker -> !cancel.isCanceled())
                    .filter(marker -> ProblemIndicatorSupport.BSL_EDITOR_SOURCE.equals(marker.getSourceType())
                        && ProblemIndicatorSupport.inModule(marker, module))
                    .map(marker -> new StoredMarker(marker.getSeverity(), new MarkerText(marker))).toList();
            }

            private static List<Issue> restoreIssues(List<StoredMarker> markers, PublishedMarkers expected)
            {
                if (markers.size() != expected.count())
                    return null;
                List<String> signatures = new ArrayList<>(markers.size());
                Map<String, Integer> occurrences = new LinkedHashMap<>();
                List<Issue> issues = new ArrayList<>(markers.size());
                for (StoredMarker marker : markers)
                {
                    String signature = markerSignature(marker);
                    signatures.add(signature);
                    int occurrence = occurrences.merge(signature, 1, Integer::sum);
                    MarkerText text = marker.text();
                    var issue = new Issue.IssueImpl();
                    issue.setCode(text.code());
                    issue.setMessage(text.message());
                    issue.setSeverity(editorSeverity(marker.severity()));
                    issue.setType(CheckType.NORMAL);
                    issue.setUriToProblem(text.uri() == null ? null : URI.createURI(text.uri()));
                    issue.setSyntaxError(text.syntaxError());
                    issue.setOffset(text.offset());
                    issue.setLength(text.length());
                    issue.setLineNumber(text.line());
                    var supplement = expected.details().get(new MarkerKey(signature, occurrence));
                    if (supplement != null)
                        supplement.apply(issue);
                    issues.add(issue);
                }
                return expected.signature().equals(markerSetSignature(signatures)) ? issues : null;
            }
        }

        private static final class BatchOpeningResults
        {
            private static final String LOG = "bsl-opening-validation-batch";
            private static final Map<ContextHolderAdapter, Pass> ACTIVE =
                java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
            private static final Map<URI, Part> PENDING = new ConcurrentHashMap<>();

            private record Pass(IFile file, String fileVersion, long version, Set<String> required, Set<String> requested,
                SavedBslInputChecks.EditorPass calls, AtomicBoolean checksFinished, AtomicBoolean failed) {}

            private record Part(long version, Set<IProject> projects, OpeningValidationResults.PersistentInputs inputs,
                Map<URI, String> dependencies, Map<URI, String> indexes, Set<String> covered, List<Issue> issues,
                SavedBslInputChecks.CheckedCalls calls) {}

            static void plan(Module module, Object mode, List<?> blocks)
            {
                if (!(module.eResource() instanceof BslResource resource) || resource.getContextHolder() == null
                    || !FullModuleMarkers.isFullPlan(module, mode, blocks))
                    return;
                var parse = resource.getParseResult();
                if (parse == null || parse.getRootNode() == null || BslAstCompleteness.isTruncated(parse)
                    || parse.getRootNode().getEndLine() <= ComfortSettings.getOpeningValidationMinLines())
                    return;
                var holder = resource.getContextHolder();
                try
                {
                    if (holder.getContext().containsKey("tormozit.selectedCheckMarkers.write")
                        || holder.getContext().containsKey("REGION_PROVIDER"))
                    {
                        Global.tempLog(LOG, "plan module=" + resource.getURI() + " status=restricted");
                        return;
                    }
                    Object context = holder.getContext().get("LANGUAGE_VALIDATION_CONTEXT");
                    if (context == null || !(Global.invoke(context, "getCheckIds") instanceof Set<?> ids))
                        return;
                    IFile file = ForeignModuleModel.fileOf(resource.getURI());
                    String fileVersion = file == null ? null : BslModuleVersion.synchronizedFile(file);
                    if (fileVersion == null)
                        return;
                    Set<String> required = enabledLanguageChecks(file.getProject());
                    if (required.isEmpty())
                        return;
                    // Пустой набор EDT передаёт CheckExecutor как все применимые проверки.
                    Set<String> requested = new LinkedHashSet<>(required);
                    if (!ids.isEmpty())
                        requested.retainAll(ids);
                    if (requested.isEmpty())
                        return;
                    long version = OpeningValidationResults.start();
                    if (version < 0)
                        return;
                    ACTIVE.putIfAbsent(holder, new Pass(file, fileVersion, version, Set.copyOf(required),
                        Set.copyOf(requested), SavedBslInputChecks.EditorPass.observeBatch(resource.getURI()),
                        new AtomicBoolean(), new AtomicBoolean()));
                    Global.tempLog(LOG, "plan module=" + resource.getURI() + " requested=" + requested.size()
                        + " required=" + required.size() + " full=" + requested.equals(required));
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "plan module=" + resource.getURI(), failure);
                }
            }

            private static Set<String> enabledLanguageChecks(IProject project)
            {
                var repository = Global.getOsgiService(ICheckRepository.class);
                if (repository == null)
                    return Set.of();
                Set<String> enabled = new LinkedHashSet<>();
                for (var uid : repository.getLanguageChecks())
                {
                    var setting = repository.getSettings(uid, project);
                    if (setting != null && setting.isEnabled())
                        enabled.add(uid.getCheckId());
                }
                return enabled;
            }

            static SavedBslInputChecks.EditorPass calls(XtextResource resource)
            {
                var pass = pass(resource);
                return pass == null ? null : pass.calls();
            }

            static void checksFinished(Module module)
            {
                var pass = pass(module.eResource());
                if (pass != null)
                    pass.checksFinished().set(true);
            }

            static void checkFailed(Object object, Object failure)
            {
                if (object instanceof EObject element && failure instanceof Throwable error)
                {
                    var pass = pass(element.eResource());
                    if (pass != null)
                    {
                        pass.failed().set(true);
                        Global.tempLogException(LOG, "check failed module=" + element.eResource().getURI(), error);
                    }
                }
            }

            private static Pass pass(Resource resource)
            {
                return resource instanceof BslResource bsl && bsl.getContextHolder() != null
                    ? ACTIVE.get(bsl.getContextHolder()) : null;
            }

            static void invalidate(IProject project, long version)
            {
                PENDING.entrySet().removeIf(entry -> entry.getValue().version() < version
                    && (project == null || entry.getValue().projects().contains(project)));
            }

            static boolean preserveMarkersForOlderSource(BslResource resource, IParseResult parse)
            {
                Pass pass = pass(resource);
                if (pass == null || !SavedModuleValidation.isSavedVersion(pass.file()))
                    return false;
                boolean preserve = true;
                try
                {
                    String source = parse.getRootNode().getText();
                    preserve = !pass.fileVersion().equals(BslModuleVersion.synchronizedFile(pass.file()))
                        || !FullModuleMarkers.matchesFile(pass.file(), source, source);
                    return preserve;
                }
                catch (IOException | CoreException | RuntimeException failure)
                {
                    Global.tempLogException(LOG, "saved source check module=" + resource.getURI(), failure);
                    return true;
                }
                finally
                {
                    if (preserve)
                        ACTIVE.remove(resource.getContextHolder(), pass);
                    Global.tempLog(LOG, "saved source check module=" + resource.getURI() + " preserve=" + preserve);
                }
            }

            static void published(Object target, Object rawIssues)
            {
                if (!(target instanceof BslResource resource) || !(rawIssues instanceof List<?> values))
                    return;
                if (resource.getContextHolder() == null)
                    return;
                Pass pass = ACTIVE.remove(resource.getContextHolder());
                if (pass == null)
                    return;
                URI module = resource.getURI();
                String outcome = "incomplete";
                try
                {
                    if (!pass.checksFinished().get() || pass.failed().get())
                        return;
                    outcome = "model";
                    IFile file = pass.file();
                    if (!pass.required().equals(enabledLanguageChecks(file.getProject())))
                    {
                        outcome = "changed-check-settings";
                        return;
                    }
                    var parse = resource.getParseResult();
                    var git = Global.getOsgiService(IGitMarkerFilterManager.class);
                    var settings = OpeningValidationResults.resourceProjects(file.getProject());
                    if (parse == null || parse.getRootNode() == null || git == null || git.isFilterApplied() || settings == null)
                        return;
                    String source = parse.getRootNode().getText();
                    if (!FullModuleMarkers.matchesFile(file, source, source))
                        return;
                    var dependencies = FullModuleMarkers.checkedModuleInputs(resource);
                    if (dependencies == null || dependencies.indexes().size() != dependencies.versions().size() + 1)
                        return;
                    var projects = OpeningValidationResults.withBslDependencies(settings, dependencies.versions().keySet());
                    var monitor = com._1c.g5.v8.derived.computer.DerivedDataComputerMonitorHolder.getCurrentMonitor();
                    BooleanSupplier canceled = () -> monitor != null && monitor.isCanceled()
                        || !OpeningValidationResults.unchanged(projects, pass.version(), true);
                    BooleanSupplier current = () -> !canceled.getAsBoolean() && !git.isFilterApplied()
                        && pass.fileVersion().equals(BslModuleVersion.synchronizedFile(file))
                        && FullModuleMarkers.dependenciesCurrent(dependencies.versions());
                    if (!current.getAsBoolean() || FullModuleMarkers.openSavedVersions(projects) == null)
                        return;
                    List<Issue> issues = new ArrayList<>(values.size());
                    for (Object value : values)
                    {
                        if (!(value instanceof Issue issue) || issue.getUriToProblem() != null
                            && !module.equals(issue.getUriToProblem().trimFragment()))
                            return;
                        issues.add(issue);
                    }
                    outcome = "inputs";
                    var inputs = OpeningValidationResults.PersistentResults.snapshot(file, resource, dependencies.indexes(),
                        canceled::getAsBoolean);
                    if (inputs == null || !current.getAsBoolean())
                        return;
                    var part = new Part(pass.version(), projects, inputs, dependencies.versions(), dependencies.indexes(),
                        pass.requested(), issues, pass.calls().snapshot());
                    var combined = new AtomicReference<Part>();
                    PENDING.compute(module, (key, previous) ->
                    {
                        var result = combine(module, previous, part);
                        combined.set(result);
                        return result.covered().containsAll(pass.required()) ? null : result;
                    });
                    var result = combined.get();
                    outcome = "partial";
                    Global.tempLog(LOG, "coverage module=" + module + " covered=" + result.covered().size()
                        + " required=" + pass.required().size() + " combined=" + (result != part));
                    if (!result.covered().containsAll(pass.required()) || !current.getAsBoolean())
                        return;
                    BooleanSupplier allCurrent = () -> current.getAsBoolean()
                        && OpeningValidationResults.unchanged(result.projects(), result.version(), true)
                        && FullModuleMarkers.dependenciesCurrent(result.dependencies());
                    if (result != part)
                    {
                        outcome = "combined-inputs";
                        var combinedInputs = OpeningValidationResults.PersistentResults.snapshot(file, resource, result.indexes(),
                            () -> canceled.getAsBoolean()
                                || !OpeningValidationResults.unchanged(result.projects(), result.version(), true));
                        if (!result.inputs().equals(combinedInputs) || !allCurrent.getAsBoolean())
                            return;
                    }
                    outcome = "markers";
                    var expected = OpeningValidationResults.expectedMarkers(module, result.issues());
                    if (OpeningValidationResults.readStoredIssues(file, module, expected, () -> !current.getAsBoolean()) == null)
                    {
                        if (result == part || !current.getAsBoolean())
                            return;
                        var markers = Global.getOsgiService(IMarkerManagerV2.class);
                        var listener = resource.getResourceServiceProvider().get(IResourceValidatorListener.class);
                        if (markers == null || listener == null || !FullModuleMarkers.BSL_LISTENER.equals(listener.getClass().getName())
                            || !FullModuleMarkers.onlyBslMarkers(markers, file, module) || !allCurrent.getAsBoolean())
                            return;
                        // Штатная запись отдельной фазы заменяет маркеры объекта. Публикуем объединение
                        // только после подтверждения полного набора и неизменности всех его входов.
                        listener.onComplete(resource, result.issues());
                        if (OpeningValidationResults.readStoredIssues(file, module, expected, () -> !current.getAsBoolean()) == null)
                            return;
                    }
                    var markerVersion = OpeningValidationResults.markerVersion(file.getProject());
                    var saved = new OpeningValidationResults.SavedResult(result.inputs(), result.dependencies(), result.indexes(),
                        expected, result.calls());
                    OpeningValidationResults.PersistentResults.write(module, saved,
                        () -> allCurrent.getAsBoolean()
                            && markerVersion.equals(OpeningValidationResults.markerVersion(file.getProject())));
                    if (allCurrent.getAsBoolean() && markerVersion.equals(OpeningValidationResults.markerVersion(file.getProject())))
                    {
                        var models = Global.getOsgiService(IBmModelManager.class);
                        var confirmed = new OpeningValidationResults.Result(result.version(), pass.fileVersion(),
                            result.dependencies(), expected, result.calls(), models == null ? null : models.getModel(file.getProject()),
                            result.indexes().get(module), new OpeningValidationResults.DraftIndex(), result.projects());
                        OpeningValidationResults.RESULTS.compute(module, (key, old) ->
                            old == null || old.version() <= confirmed.version() ? confirmed : old);
                        outcome = "confirmed";
                    }
                }
                catch (IOException | CoreException | RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "publish module=" + module, failure);
                }
                finally
                {
                    Global.tempLog(LOG, "publish module=" + module + " status=" + outcome
                        + " requested=" + pass.requested().size() + " required=" + pass.required().size());
                }
            }

            private static Part combine(URI module, Part previous, Part next)
            {
                if (previous == null || next.covered().containsAll(previous.covered())
                    || !previous.inputs().fileVersion().equals(next.inputs().fileVersion())
                    || !previous.inputs().settings().equals(next.inputs().settings())
                    || !agree(previous.inputs().indexes(), next.inputs().indexes())
                    || !agree(previous.dependencies(), next.dependencies()) || !agree(previous.indexes(), next.indexes()))
                    return next;
                Set<String> covered = new LinkedHashSet<>(previous.covered());
                covered.addAll(next.covered());
                // Стандартные диагностики Xtext могут присутствовать в обоих проходах.
                Map<OpeningValidationResults.StoredMarker, Integer> existing =
                    new LinkedHashMap<>(OpeningValidationResults.markerCounts(module, next.issues()));
                List<Issue> issues = new ArrayList<>(next.issues());
                for (Issue issue : previous.issues())
                {
                    var key = OpeningValidationResults.storedMarker(module, issue);
                    if (existing.getOrDefault(key, 0) > 0)
                        existing.merge(key, -1, Integer::sum);
                    else
                        issues.add(issue);
                }
                Set<IProject> projects = new LinkedHashSet<>(previous.projects());
                projects.addAll(next.projects());
                var inputs = new OpeningValidationResults.PersistentInputs(next.inputs().fileVersion(), next.inputs().settings(),
                    joined(previous.inputs().indexes(), next.inputs().indexes()));
                return new Part(next.version(), Set.copyOf(projects), inputs,
                    joined(previous.dependencies(), next.dependencies()), joined(previous.indexes(), next.indexes()),
                    Set.copyOf(covered), issues, previous.calls().merge(next.calls()));
            }

            private static boolean agree(Map<URI, String> left, Map<URI, String> right)
            {
                return left.entrySet().stream().allMatch(entry -> !right.containsKey(entry.getKey())
                    || entry.getValue().equals(right.get(entry.getKey())));
            }

            private static Map<URI, String> joined(Map<URI, String> left, Map<URI, String> right)
            {
                Map<URI, String> joined = new LinkedHashMap<>(left);
                joined.putAll(right);
                return Map.copyOf(joined);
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
            private static final Set<String> CONTEXT_INDEX_FEATURES = Set.of("contextDef", "methods", "properties");
            private static final Set<String> CONTEXT_INDEX_OBJECTS = Set.of(
                "BslContextDef", "BslContextDefMethod", "Parameter", "ParamSet", "ContextDefMethodInfo");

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
            private volatile boolean coveredPlan;
            private final boolean partial;
            private final String savedExportIndex;
            private OpeningValidationResults.SavedResult partialBaseline;
            private long openingResultsVersion = -1;
            private Set<IProject> resourceProjects;
            private Set<IProject> observedProjects;
            private OpeningValidationResults.Result reused;
            private String fileVersion;
            private Map<URI, String> openVersions;
            private Map<URI, String> dependencyVersions;
            private Map<URI, String> dependencyIndexes;
            private IGitMarkerFilterManager git;

            private OpeningValidationResults.MarkerVersion reusedMarkerVersion;
            private boolean persistedInputsVerified;

            private FullModuleMarkers(BslResource resource, IDocumentExtension4 document, IFile file,
                Job openingJob, AtomicBoolean openingValidationRetried, boolean partial)
            {
                this.partial = partial;
                this.resource = resource;
                this.document = document;
                this.file = file;
                this.openingJob = openingJob;
                this.openingValidationRetried = openingValidationRetried;
                module = resource.getURI();
                stamp = document.getModificationStamp();
                savedExportIndex = exportIndexName(resource);
            }

            static FullModuleMarkers begin(BslResource resource, IParseResult parse, IDocument document,
                AtomicBoolean openingValidationRetried, boolean partial)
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

                if (partial && (document.getNumberOfLines() <= ComfortSettings.getOpeningValidationMinLines()
                    || !SavedModuleValidation.isSavedVersion(file)))
                    return null;

                // Повторный прогон должен обновить аннотации редактора. BM-синхронизация по-прежнему
                // делает его снимок непригодным для записи постоянных маркеров.
                Job openingJob = openingValidationRetried != null
                    && job == Global.invoke(document, "getValidationJob") //$NON-NLS-1$
                    ? job : null;
                FullModuleMarkers candidate = new FullModuleMarkers(resource, stamped, file, openingJob,
                    openingValidationRetried, partial);
                boolean ready = false;
                try
                {
                    candidate.resourceProjects = OpeningValidationResults.resourceProjects(file.getProject());
                    if (candidate.resourceProjects == null)
                        return null;
                    candidate.observedProjects = OpeningValidationResults.withBslDependencies(candidate.resourceProjects,
                        resource.getResourceSet().getResources().stream().filter(BslResource.class::isInstance)
                            .map(Resource::getURI).toList());
                    candidate.fileVersion = BslModuleVersion.synchronizedFile(file);
                    if (!candidate.observeChanges())
                        return null;
                    if (document.getNumberOfLines() > ComfortSettings.getOpeningValidationMinLines())
                        candidate.openingResultsVersion = OpeningValidationResults.start();
                    if (candidate.fileVersion == null || !matchesFile(file, document.get(), parse.getRootNode().getText()))
                    {
                        Global.tempLog(OpeningValidationResults.LOG, "ineligible module=" + candidate.module
                            + " reason=source fileVersion=" + candidate.fileVersion);
                        return null;
                    }
                    candidate.openVersions = openSavedVersions(candidate.observedProjects);
                    // Посторонние несохранённые редакторы мешают публикации, но не чтению готовых проблем.
                    if (!candidate.isCurrent() || (candidate.openVersions == null && candidate.openingResultsVersion < 0))
                    {
                        Global.tempLog(OpeningValidationResults.LOG, "ineligible module=" + candidate.module
                            + " openVersions=" + (candidate.openVersions != null)
                            + " invalidation=" + candidate.invalidation.get());
                        return null;
                    }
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
                    Global.tempLog(LOG, "prepare module=" + candidate.module + " eligible=" + ready + " partial=" + partial);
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

            private static Map<URI, String> openSavedVersions(Set<IProject> projects)
            {
                Map<URI, String> versions = new LinkedHashMap<>();
                for (var open : BslQueryResultTypes.openDocuments())
                {
                    URI uri = open.getResourceURI();
                    if (!ForeignModuleModel.isBslResource(uri) || versions.containsKey(uri)
                        || !projects.contains(OpeningValidationResults.projectOf(uri)))
                        continue;
                    String version = BslModuleVersion.savedFile(uri);
                    if (version == null)
                    {
                        Global.tempLog(LOG, "unverified open document module=" + uri);
                        return null;
                    }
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
                IBmModel ownModel = models == null ? null : models.getModel(file.getProject());
                if (ownModel == null || settings == null || suppressions == null || git == null || git.isFilterApplied())
                    return false;

                IResourceChangeListener changes = event ->
                {
                    // POST_CHANGE от уже учтённой записи может прийти после запуска публикации.
                    IFile savedFile = partial && fileVersion != null && fileVersion.equals(BslModuleVersion.synchronizedFile(file))
                        ? file : null;
                    if (OpeningValidationResults.changedProjects(event, savedFile).stream().anyMatch(observedProjects::contains))
                        invalidate("resource-event=" + event.getType());
                    else if (savedFile != null && event.getType() == IResourceChangeEvent.POST_CHANGE
                        && event.getDelta() != null && event.getDelta().findMember(file.getFullPath()) != null)
                        Global.tempLog(LOG, "saved-partial accepted save event module=" + module + " version=" + fileVersion);
                };
                workspace.addResourceChangeListener(changes, IResourceChangeEvent.POST_CHANGE
                    | IResourceChangeEvent.PRE_CLOSE | IResourceChangeEvent.PRE_DELETE);
                unsubscribe.add(() -> workspace.removeResourceChangeListener(changes));

                ICheckSettingsChangeListener checkSettings = new ICheckSettingsChangeListener()
                {
                    @Override public void onChange(IProject project, Collection<CheckSettingsChange> changes)
                    {
                        if (project == null || observedProjects.contains(project))
                            invalidate("check-settings");
                    }

                    @Override public void onPreferenceChange(IProject project)
                    {
                        if (project == null || observedProjects.contains(project))
                            invalidate("check-preference");
                    }
                };
                settings.addChangeListener(checkSettings);
                unsubscribe.add(() -> settings.removeChangeListener(checkSettings));

                ISuppressSettingsChangeListener suppressionSettings = uri ->
                {
                    IProject project = OpeningValidationResults.projectOf(uri);
                    if (project == null || observedProjects.contains(project))
                        invalidate("suppression=" + uri);
                };
                suppressions.addListener(suppressionSettings);
                unsubscribe.add(() -> suppressions.removeListener(suppressionSettings));

                Set<IBmModel> watched = new LinkedHashSet<>();
                for (IProject project : observedProjects)
                {
                    if (!project.isAccessible())
                        continue;
                    IBmModel model = models.getModel(project);
                    if (model != null && watched.add(model))
                    {
                        IBmSyncEventListener modelChanges = event -> onModelSync(event, model == ownModel);
                        model.addSyncEventListener(modelChanges);
                        unsubscribe.add(() -> model.removeSyncEventListener(modelChanges));
                    }
                }
                return true;
            }

            private void onModelSync(BmEvent event, boolean ownModel)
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
                if (CommonModuleContexts.resourceDescriptionUpdate(event))
                {
                    Global.tempLog(LOG, "derived resource description accepted module=" + module);
                    return;
                }
                if (ownModel && savedExportIndex != null && isCurrent() && ownExportIndexChange(event, savedExportIndex))
                {
                    Global.tempLog(LOG, "saved-partial accepted export index event module=" + module
                        + " index=" + savedExportIndex + " version=" + fileVersion);
                    return;
                }
                if (indexRewriteOnly)
                {
                    // Сравнение типов в BslTypesComputerHook назначает проверку затронутых методов.
                    // Текущий проход редактора продолжается, а его снимок маркеров не публикуется для проекта.
                    exportIndexRewritten = true;
                    return;
                }
                invalidate(BM_SYNC);
            }

            private static boolean ownExportIndexChange(BmEvent event, String expectedIndex)
            {
                var blobs = event.getBlobEvent();
                var changes = event.getChangeEvents();
                var association = event.getAssociationEvent();
                if (blobs != null)
                    return association == null && (changes == null || changes.isEmpty())
                        && (blobs.getCreated() == null || blobs.getCreated().isEmpty())
                        && (blobs.getRemoved() == null || blobs.getRemoved().isEmpty())
                        && blobs.getChanged() != null && blobs.getChanged().size() == 1
                        && expectedIndex.equals(blobs.getChanged().iterator().next());
                if (changes == null || changes.size() != 1)
                    return false;
                var change = changes.values().iterator().next();
                if (!(change.getObject() instanceof ModuleContextDefIndex index) || index.bmGetFqn() == null
                    || !expectedIndex.equals(index.bmGetFqn() + EXPORT_METHOD_TYPE_INDEX_SUFFIX)
                    || change.getFeatures().isEmpty()
                    || !change.getFeatures().stream().allMatch(feature -> CONTEXT_INDEX_FEATURES.contains(feature.getName())))
                    return false;
                if (association == null)
                    return true;
                var added = association.getAssociated();
                var removed = association.getDeassociated();
                if (added != null && !added.stream().allMatch(entry -> CONTEXT_INDEX_OBJECTS.contains(entry.eClass().getName()))
                    || removed != null && !removed.stream().allMatch(entry -> CONTEXT_INDEX_OBJECTS.contains(entry.eClass().getName())))
                    return false;
                var removedIds = association.getDeassociatedIds();
                return removedIds == null || removedIds.isEmpty()
                    || removed != null && removed.stream().map(IBmObject::bmGetId).collect(java.util.stream.Collectors.toSet())
                        .containsAll(removedIds);
            }

            private static boolean changesResources(IResourceDelta delta, IFile savedFile)
            {
                int saveFlags = IResourceDelta.CONTENT | IResourceDelta.SYNC | IResourceDelta.MARKERS;
                if (delta != null && delta.getKind() == IResourceDelta.CHANGED && delta.getResource().equals(savedFile)
                    && (delta.getFlags() & ~saveFlags) == 0)
                    return false;
                if (delta == null || delta.getKind() != IResourceDelta.CHANGED
                    || (delta.getFlags() & ~IResourceDelta.MARKERS) != 0)
                    return true;
                for (IResourceDelta child : delta.getAffectedChildren())
                    if (changesResources(child, savedFile))
                        return true;
                return false;
            }

            void plan(Module root, Object mode, List<?> blocks)
            {
                coveredPlan = isFullPlan(root, mode, blocks);
                Global.tempLog(LOG, "plan module=" + module + " mode=" + mode + " blocks=" + blocks.size()
                    + " methods=" + root.allMethods().size() + " partial=" + partial + " covered=" + coveredPlan);
            }

            static boolean isFullPlan(Module module, Object mode, List<?> blocks)
            {
                if (mode != CheckMode.ALL && mode != BslCancelableDiagnostician.ALL_FOR_FULL_MODULE)
                    return false;
                var checked = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                checked.addAll(blocks);
                return (mode == BslCancelableDiagnostician.ALL_FOR_FULL_MODULE
                    || !((BslResource)module.eResource()).isOnlyMethodReparse())
                    && checked.contains(module) && checked.containsAll(module.allMethods());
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
                    if (!coveredPlan || !canPublish())
                        return;
                    var inputs = checkedModuleInputs(resource, partial);
                    if (inputs != null)
                    {
                        dependencyVersions = inputs.versions();
                        if (inputs.indexes().size() == dependencyVersions.size() + 1)
                            dependencyIndexes = inputs.indexes();
                    }
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "check dependencies module=" + module, failure);
                }
            }

            private record CheckedModuleInputs(Map<URI, String> versions, Map<URI, String> indexes) {}

            static CheckedModuleInputs checkedModuleInputs(BslResource resource)
            {
                return checkedModuleInputs(resource, false);
            }

            private static CheckedModuleInputs checkedModuleInputs(BslResource resource, boolean partial)
            {
                Map<URI, String> versions = new LinkedHashMap<>();
                Map<URI, String> indexes = new LinkedHashMap<>();
                String ownIndex = exportIndexName(resource);
                if (ownIndex != null)
                    indexes.put(resource.getURI(), ownIndex);
                for (Resource dependency : List.copyOf(resource.getResourceSet().getResources()))
                {
                    if (dependency == resource || !(dependency instanceof BslResource bsl) || !bsl.isLoaded())
                        continue;
                    URI uri = bsl.getURI();
                    if (partial && (uri == null || uri.isEmpty()))
                    {
                        Global.tempLog(LOG, "saved-partial anonymous resource module=" + resource.getURI());
                        continue;
                    }
                    String saved = ForeignModuleModel.isBslResource(uri) ? BslModuleVersion.savedFile(uri) : null;
                    if (saved == null || !saved.equals(BslModuleVersion.ofModel(bsl)))
                    {
                        Global.tempLog(LOG, "unverified dependency module=" + resource.getURI() + " dependency=" + uri);
                        return null;
                    }
                    versions.put(uri, saved);
                    String index = exportIndexName(bsl);
                    if (index != null)
                        indexes.put(uri, index);
                }
                return new CheckedModuleInputs(Map.copyOf(versions), Map.copyOf(indexes));
            }

            private static String exportIndexName(BslResource resource)
            {
                var naming = resource.getResourceServiceProvider().get(INamingService.class);
                var parse = resource.getParseResult();
                return parse != null && parse.getRootASTElement() instanceof Module root
                    && root.getContextDef() instanceof BslContextDef context && context.getModuleUri() != null
                    && naming != null ? naming.getDependentObjectFqnAsString(context.getModuleUri(),
                        BslIndexPackage.Literals.MODULE_CONTEXT_DEF_INDEX) + EXPORT_METHOD_TYPE_INDEX_SUFFIX : null;
            }

            private OpeningValidationResults.Result loadPersistentResult(CancelIndicator cancel)
            {
                var store = OpeningValidationResults.PersistentResults.read(module);
                if (store == null || cancel.isCanceled())
                    return null;
                Set<IProject> projects = OpeningValidationResults.withBslDependencies(resourceProjects, store.dependencies().keySet());
                if (!currentOpeningVersion(projects))
                    return null;
                long started = System.nanoTime();
                if (!dependenciesCurrent(store.dependencies()))
                {
                    Global.tempLog("bsl-opening-validation-disk", "lookup module=" + module
                        + " match=false reason=dependencies settings=skipped indexes=skipped elapsedUs="
                        + (System.nanoTime() - started) / 1_000);
                    return null;
                }
                var inputs = OpeningValidationResults.PersistentResults.verify(file, resource, store, cancel);
                if (inputs == null)
                    return null;
                boolean dependenciesMatch = dependenciesCurrent(store.dependencies());
                boolean matches = dependenciesMatch && currentOpeningVersion(projects) && !cancel.isCanceled();
                persistedInputsVerified = matches;
                Global.tempLog("bsl-opening-validation-disk", "lookup module=" + module + " match=" + matches
                    + " moduleVersion=true settings=true indexes=" + (inputs.indexes().isEmpty() ? "skipped" : "true")
                    + " dependencies=" + dependenciesMatch
                    + " elapsedUs=" + (System.nanoTime() - started) / 1_000);
                if (!matches)
                    return null;
                var models = Global.getOsgiService(IBmModelManager.class);
                return new OpeningValidationResults.Result(openingResultsVersion, fileVersion, store.dependencies(),
                    store.markers(), store.checkedCalls(), models == null ? null : models.getModel(file.getProject()),
                    store.indexNames().get(module), new OpeningValidationResults.DraftIndex(), projects);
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

            private boolean currentOpeningVersion(Set<IProject> projects)
            {
                return OpeningValidationResults.unchangedEdits(projects, openingResultsVersion)
                    && OpeningValidationResults.openingChange(projects, openingResultsVersion, file.getProject(),
                        savedExportIndex, file.getFullPath().toString()) == null
                    && resourceProjects.equals(OpeningValidationResults.resourceProjects(file.getProject())) && isCurrent();
            }

            private boolean reusableContext(Set<IProject> projects)
            {
                return !exportIndexRewritten && currentOpeningVersion(projects);
            }

            private boolean reusableResult(OpeningValidationResults.Result result)
            {
                return result.draft().matchesSavedIndex()
                    && currentOpeningVersion(result.projects())
                    && OpeningValidationResults.unchanged(result.projects(), result.version(), false)
                    && (!exportIndexRewritten || result.draft().hasBaseline() || persistedInputsVerified);
            }

            List<Issue> reuseOpeningIssues(CancelIndicator cancel)
            {
                String outcome = "no-result";
                try
                {
                    var result = OpeningValidationResults.RESULTS.get(module);
                    boolean fromDisk = result == null;
                    if (fromDisk)
                        result = loadPersistentResult(cancel);
                    if (result == null)
                        return null;
                    outcome = "context";
                    if (cancel.isCanceled() || !reusableResult(result) || !fileVersion.equals(result.fileVersion())
                        || !dependenciesCurrent(result.dependencies()))
                        return null;
                    outcome = "markers";
                    var markerVersion = OpeningValidationResults.markerVersion(file.getProject());
                    List<Issue> issues = OpeningValidationResults.readStoredIssues(file, module, result.markers(), cancel);
                    if (issues == null || cancel.isCanceled() || !reusableResult(result))
                        return null;
                    outcome = "marker-update";
                    if (!markerVersion.equals(OpeningValidationResults.markerVersion(file.getProject())))
                        return null;
                    reusedMarkerVersion = markerVersion;
                    reused = result;
                    if (fromDisk)
                        OpeningValidationResults.RESULTS.putIfAbsent(module, result);
                    outcome = fromDisk ? "reused-disk" : "reused";
                    return issues;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(OpeningValidationResults.LOG, "read module=" + module, failure);
                    return null;
                }
                finally
                {
                    Global.tempLog(OpeningValidationResults.LOG, "lookup module=" + module + " status=" + outcome
                        + " version=" + openingResultsVersion + " currentVersion=" + OpeningValidationResults.VERSION.get());
                }
            }

            boolean confirmReuse()
            {
                boolean current = false;
                try
                {
                    current = reusableResult(reused) && dependenciesCurrent(reused.dependencies())
                        && reusedMarkerVersion.equals(OpeningValidationResults.markerVersion(file.getProject()))
                        && reusableResult(reused);
                    return current;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(OpeningValidationResults.LOG, "confirm module=" + module, failure);
                    return false;
                }
                finally
                {
                    Global.tempLog(OpeningValidationResults.LOG, "confirm module=" + module + " current=" + current);
                    if (!current)
                    {
                        OpeningValidationResults.RESULTS.remove(module, reused);
                        restartInvalidOpening();
                    }
                }
            }

            boolean confirmPartialBaseline(String baselineSignature, OpeningValidationResults.SavedResult checkedBaseline)
            {
                String source = "none";
                try
                {
                    if (!canPublish())
                        return false;
                    boolean fromEditor = checkedBaseline != null && checkedBaseline.markers().signature().equals(baselineSignature);
                    var saved = fromEditor ? checkedBaseline : OpeningValidationResults.PersistentResults.read(module);
                    source = fromEditor ? "editor" : saved == null ? "none" : "disk";
                    boolean confirmed = saved != null && !saved.inputs().indexes().isEmpty()
                        && saved.markers().signature().equals(baselineSignature)
                        && dependenciesCurrent(saved.dependencies());
                    if (confirmed && saved.inputs().settings().equals(
                        OpeningValidationResults.PersistentResults.settings(file.getProject(), resourceProjects)))
                        partialBaseline = saved;
                    return partialBaseline != null;
                }
                catch (IOException | BackingStoreException | RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(LOG, "saved-partial baseline module=" + module, failure);
                    return false;
                }
                finally
                {
                    Global.tempLog(LOG, "saved-partial baseline module=" + module + " confirmed=" + (partialBaseline != null)
                        + " source=" + source);
                }
            }

            private boolean matchesPartialBaseline(OpeningValidationResults.PersistentInputs inputs)
            {
                if (inputs == null || !partialBaseline.inputs().settings().equals(inputs.settings()))
                    return false;
                return partialBaseline.inputs().indexes().entrySet().stream()
                    .filter(entry -> !module.equals(entry.getKey()))
                    .allMatch(entry -> entry.getValue().equals(inputs.indexes().get(entry.getKey())));
            }

            private OpeningValidationResults.SavedResult captureCheckedBaseline(List<Issue> issues, IProgressMonitor monitor)
            {
                if (openingResultsVersion < 0 || dependencyIndexes == null)
                    return null;
                Map<URI, String> versions = new LinkedHashMap<>();
                Map<URI, String> indexes = new LinkedHashMap<>();
                if (partial)
                {
                    versions.putAll(partialBaseline.dependencies());
                    indexes.putAll(partialBaseline.indexNames());
                }
                versions.putAll(dependencyVersions);
                indexes.putAll(dependencyIndexes);
                var inputs = OpeningValidationResults.PersistentResults.snapshot(file, resource, indexes,
                    () -> monitor.isCanceled() || !canPublish());
                boolean verified = inputs != null && (!partial || matchesPartialBaseline(inputs))
                    && dependenciesCurrent(versions) && canPublish() && !monitor.isCanceled();
                Global.tempLog(LOG, "checked baseline module=" + module + " partial=" + partial + " verified=" + verified);
                return verified ? new OpeningValidationResults.SavedResult(inputs, Map.copyOf(versions), Map.copyOf(indexes),
                    OpeningValidationResults.expectedMarkers(module, issues), SavedBslInputChecks.snapshotCheckedCalls(resource)) : null;
            }

            private void rememberPublished(List<Issue> issues, IProgressMonitor monitor,
                OpeningValidationResults.SavedResult checkedBaseline)
            {
                if (openingResultsVersion < 0)
                    return;
                String outcome = "context";
                try
                {
                    Job job = Job.getJobManager().currentJob();
                    var versions = checkedBaseline == null ? dependencyVersions : checkedBaseline.dependencies();
                    var indexes = checkedBaseline == null
                        ? dependencyIndexes == null ? Map.<URI, String>of() : dependencyIndexes
                        : checkedBaseline.indexNames();
                    Set<IProject> projects = OpeningValidationResults.withBslDependencies(resourceProjects, versions.keySet());
                    // Событие записи может прийти уже после публикации редактора.
                    // Для частичного результата сверяем сам файл и входы проверок.
                    BooleanSupplier current = partial
                        ? () -> fileVersion.equals(BslModuleVersion.synchronizedFile(file)) && !git.isFilterApplied()
                        : () -> reusableContext(projects);
                    if (job == null || monitor.isCanceled() || !current.getAsBoolean() || openSavedVersions(projects) == null)
                        return;
                    IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
                    IBmModel model = models == null ? null : models.getModel(file.getProject());
                    String indexName = exportIndexName(resource);
                    // EDT публикует маркеры через commitLater. Сверяем их при повторном открытии.
                    var result = new OpeningValidationResults.Result(openingResultsVersion, fileVersion,
                        versions, checkedBaseline == null ? OpeningValidationResults.expectedMarkers(module, issues) : checkedBaseline.markers(),
                        checkedBaseline == null ? SavedBslInputChecks.snapshotCheckedCalls(resource) : checkedBaseline.checkedCalls(), model, indexName,
                        new OpeningValidationResults.DraftIndex(), projects);
                    job.addJobChangeListener(new JobChangeAdapter()
                    {
                        @Override public void done(IJobChangeEvent event)
                        {
                            job.removeJobChangeListener(this);
                            boolean stored = event.getResult().isOK() && current.getAsBoolean();
                            var inputs = stored && checkedBaseline != null ? checkedBaseline.inputs() : null;
                            if (partial)
                            {
                                stored = stored && inputs != null && dependenciesCurrent(result.dependencies())
                                    && current.getAsBoolean();
                                Global.tempLog(LOG, "saved-partial proof module=" + module + " current=" + stored);
                                traceSavedProof("partial-proof module=" + module + " version=" + fileVersion
                                    + " verified=" + stored + " inputs=" + (inputs != null)
                                    + " jobOk=" + event.getResult().isOK());
                            }
                            if (stored && !partial)
                                OpeningValidationResults.RESULTS.put(module, result);
                            Global.tempLog(OpeningValidationResults.LOG, "completed module=" + module + " stored=" + stored
                                + " issues=" + result.markers().count() + " version=" + result.version()
                                + " currentVersion=" + OpeningValidationResults.VERSION.get() + " jobResult=" + event.getResult());
                            if (stored && indexes.isEmpty())
                                Global.tempLog("bsl-opening-validation-disk", "write module=" + module + " status=no-indexes");
                            if (stored && !partial && inputs == null && !indexes.isEmpty())
                                inputs = OpeningValidationResults.PersistentResults.snapshot(file, resource, indexes,
                                    () -> !current.getAsBoolean());
                            if (stored && inputs != null)
                            {
                                boolean written = OpeningValidationResults.PersistentResults.write(module,
                                    new OpeningValidationResults.SavedResult(inputs, result.dependencies(), indexes,
                                        result.markers(), result.checkedCalls()), current);
                                if (written && partial)
                                {
                                    OpeningValidationResults.RESULTS.computeIfPresent(module, (key, previous) ->
                                        previous.version() <= result.version() ? null : previous);
                                }
                            }
                        }
                    });
                    outcome = "awaiting-completion";
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(OpeningValidationResults.LOG, "capture module=" + module, failure);
                }
                finally
                {
                    Global.tempLog(OpeningValidationResults.LOG, "capture module=" + module + " status=" + outcome);
                }
            }

            boolean publish(List<Issue> issues, IProgressMonitor monitor, State state)
            {
                String outcome = "scope-or-version";
                try
                {
                    Global.tempLog(LOG, "candidate module=" + module + " canceled=" + monitor.isCanceled()
                        + " dependenciesReady=" + (dependencyVersions != null) + " current=" + canPublish()
                        + " savedOpenDocuments=" + (openVersions != null)
                        + " dynamicProperties=" + issues.stream()
                            .filter(issue -> issue.getMessage() != null
                                && issue.getMessage().startsWith("Неизвестное динамическое свойство ")) //$NON-NLS-1$
                            .map(issue -> issue.getOffset() + ":" + issue.getLength() + ":" + issue.getMessage()).toList());
                    if (dependencyVersions == null || monitor.isCanceled() || !canPublish()
                        || openVersions == null || !openVersions.equals(openSavedVersions(observedProjects))
                        || !dependenciesCurrent(dependencyVersions)
                        || issues.stream().anyMatch(issue -> issue.getUriToProblem() != null
                            && !module.equals(issue.getUriToProblem().trimFragment())))
                        return false;
                    var checkedBaseline = captureCheckedBaseline(issues, monitor);
                    if (partial && checkedBaseline == null)
                        return false;
                    outcome = "marker-scope";
                    if (!openVersions.equals(openSavedVersions(observedProjects)))
                        return false;
                    Boolean published = ContentAssistSessionReloader.readOnlyPeekAst((IXtextDocument)document, current ->
                    {
                        if (current != resource || monitor.isCanceled() || !canPublish())
                            return false;
                        var manager = Global.getOsgiService(IMarkerManagerV2.class);
                        var services = resource.getResourceServiceProvider();
                        var listener = services == null ? null : services.get(IResourceValidatorListener.class);
                        boolean nativeListener = listener != null && BSL_LISTENER.equals(listener.getClass().getName());
                        boolean bslOnly = manager != null && onlyBslMarkers(manager, file, module);
                        Global.tempLog(LOG, "writer module=" + module + " native=" + nativeListener + " bslOnly=" + bslOnly);
                        if (!nativeListener || !bslOnly || monitor.isCanceled() || !canPublish())
                            return false;
                        listener.onComplete(resource, issues);
                        return true;
                    });
                    if (Boolean.TRUE.equals(published))
                    {
                        outcome = "published";
                        if (checkedBaseline != null)
                            synchronized (state)
                            {
                                if (state.validatedIssues.equals(issues) && stamp == document.getModificationStamp())
                                {
                                    state.checkedBaseline = checkedBaseline;
                                    state.savedBaselineSignature = checkedBaseline.markers().signature();
                                }
                            }
                        var saved = SAVED_EDITOR_VERSIONS.get(document);
                        boolean matchesSave = saved != null && saved.fileVersion().equals(fileVersion) && saved.stamp() == stamp;
                        boolean closingSave = matchesSave && PlatformUI.isWorkbenchRunning() && PlatformUI.getWorkbench().isClosing();
                        if (!closingSave || commitClosingSave(issues, monitor))
                        {
                            if (matchesSave)
                                saved.editorPublished().set(true);
                            rememberPublished(issues, monitor, checkedBaseline);
                        }
                        else
                            outcome = "closing-commit-failed";
                    }
                }
                catch (RuntimeException | LinkageError failure)
                {
                    outcome = "failed";
                    Global.tempLogException(LOG, "publish module=" + module, failure);
                }
                finally
                {
                    Global.tempLog(LOG, "finish module=" + module + " status=" + outcome + " issues=" + issues.size()
                        + " partial=" + partial);
                }
                return "published".equals(outcome);
            }

            private boolean commitClosingSave(List<Issue> issues, IProgressMonitor monitor)
            {
                var manager = Global.getOsgiService(IMarkerManagerV2.class);
                if (manager == null || monitor.isCanceled() || !canPublish())
                    return false;
                long started = System.nanoTime();
                manager.commit(List.of(file.getProject()));
                var expected = OpeningValidationResults.expectedMarkers(module, issues);
                boolean committed = OpeningValidationResults.readStoredIssues(file, module, expected,
                    () -> monitor.isCanceled() || !canPublish(), false) != null && canPublish() && !monitor.isCanceled();
                traceSavedProof("closing-marker-commit module=" + module + " version=" + fileVersion
                    + " confirmed=" + committed + " elapsedUs=" + (System.nanoTime() - started) / 1_000);
                return committed;
            }

            private static boolean dependenciesCurrent(Map<URI, String> versions)
            {
                for (var dependency : versions.entrySet())
                    if (!dependency.getValue().equals(BslModuleVersion.savedFile(dependency.getKey())))
                        return false;
                return true;
            }

            private static boolean onlyBslMarkers(IMarkerManagerV2 manager, IFile file, URI module)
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
                if (running == job)
                    job.setProperty(VALIDATION_MODEL_READ_FINISHED, null);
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
                            finishedJob.setProperty(VALIDATION_MODEL_READ_FINISHED, null);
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
                    discardIncompleteValidation(state, state.prepared, "issues-begin");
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
            SavedPartialPass savedPartial = null;
            synchronized (state)
            {
                Session session = state.prepared;
                state.prepared = null;
                if (session == null)
                    return issues;
                boolean complete = !monitor.isCanceled() && session.resource().getParseResult() == session.parse()
                    && state.edits == session.edits();
                if (complete && document instanceof IDocumentExtension4 stamped
                    && session.documentStamp() != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
                    && session.documentStamp() != stamped.getModificationStamp())
                {
                    Global.tempLog(TIMING_LOG, "phase=discard-stale-document module=" + session.resource().getURI()
                        + " checkedStamp=" + session.documentStamp() + " documentStamp=" + stamped.getModificationStamp());
                    complete = false;
                }
                OpeningPass resume = session.openingPass();
                if (complete && resume != null && (resume.reusedMethods != 0 || !resume.reused.isEmpty())
                    && (resume.failed || state.openingWork != resume.work || !resume.work.current(session.resource().getURI())))
                {
                    Global.tempLog(TIMING_LOG, "phase=opening-resume-discard module=" + session.resource().getURI());
                    complete = false;
                }
                if (session.waitingForStructureModels().get())
                {
                    // Сохраняем прежние аннотации до проверки с готовым составом структуры.
                    BackgroundJobsStatusLineHook.editorValidationDeferred(Job.getJobManager().currentJob());
                    Global.tempLog(FullModuleMarkers.LOG, "retain annotations module=" + session.resource().getURI()
                        + " reason=pending-structure-models issues=" + issues.size() + " canceled=" + monitor.isCanceled());
                    complete = false;
                }
                FullModuleMarkers opening = session.opening() ? session.markers() : null;
                if (complete && opening != null && opening.reused != null && !opening.confirmReuse())
                    complete = false;
                if (complete && opening != null && opening.openingJob != null
                    && !opening.openingValidationRetried.get()
                    && FullModuleMarkers.BM_SYNC.equals(opening.invalidation.get()))
                {
                    // Событие BM может прийти одновременно с выходом из validate, до отмены задания.
                    complete = false;
                    Global.tempLog(FullModuleMarkers.LOG, "opening discarded module=" + opening.module
                        + " reason=" + opening.invalidation.get() + " issues=" + issues.size());
                }
                SavedBslInputChecks.finished(session.resource(), complete);
                if (complete)
                {
                    if (opening != null && opening.reused != null)
                        SavedBslInputChecks.restoreCheckedCalls(session.resource(), opening.reused.checkedCalls());
                    markers = session.markers() != null && session.markers().reused == null ? session.markers()
                        : resume == null ? null : resume.markersAfterSave;
                    Long openingStamp = OPENING_DOCUMENT_STAMPS.remove(document);
                    OPENING_SOURCES.remove(document);
                    state.openingWork = null;
                    if (resume != null && !resume.reused.isEmpty())
                        issues = resume.merge(document, issues);
                    if (session.partial())
                        issues = mergeIssues(state, session, document, issues, retainCodes);
                    else
                    {
                        state.checkedBaseline = null;
                        if (session.opening() && openingStamp != null)
                            StructureCopyComparison.capture(session, document, openingStamp, issues);
                        state.savedBaselineSignature = opening != null && opening.reused != null
                            ? opening.reused.markers().signature()
                            : markers != null && markers.coveredPlan
                                && document.getNumberOfLines() > ComfortSettings.getOpeningValidationMinLines()
                                    ? OpeningValidationResults.expectedMarkers(session.resource().getURI(), issues).signature() : null;
                    }
                    state.validatedIssues = List.copyOf(issues);
                    state.savedPartialPass = null;
                    if (session.partial() && session.savedPartialPlan().get() && state.savedBaselineSignature != null)
                    {
                        savedPartial = new SavedPartialPass(session.documentStamp(), session.parse(),
                            state.validatedIssues, new AtomicBoolean());
                        state.savedPartialPass = savedPartial;
                    }
                    state.baseline = true;
                    if (document instanceof IXtextDocument
                        && session.documentStamp() != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    {
                        validated = session;
                        tabIssues = state.validatedIssues;
                    }
                    state.validatedParse = new java.lang.ref.WeakReference<>(session.parse());
                    state.validatedFormMemberCheckSuppressed = session.formMemberCheckSuppressed();
                    session.typeRefresh().forEach(state.pendingTypeRefresh::remove);
                    if (!session.partial())
                    {
                        state.validatedTypes.clear();
                        state.uncheckedDocumentationTypes.clear();
                    }
                    session.checkedTypes().forEach((name, types) -> {
                        if (types == null)
                            state.validatedTypes.remove(name);
                        else
                        {
                            state.validatedTypes.put(name, types);
                            state.uncheckedDocumentationTypes.remove(name);
                        }
                    });
                    for (Method unchanged : session.unchangedTypes())
                        state.uncheckedDocumentationTypes.remove(methodKey(unchanged));
                    if (!session.typeRefreshScope())
                    {
                        Method method = session.primary();
                        state.validatedHeader = method == null ? null : header(method);
                        state.validatedScopeMethod = session.scopeOverride() ? methodKey(method) : null;
                        state.validatedNames.clear();
                        for (Method checked : session.methods()) state.validatedNames.add(methodKey(checked));
                    }
                    state.affectedNames.clear();
                    state.previousTypes.clear();
                    state.recomputedNames.clear();
                    state.editedMethods.clear();
                    state.reconciledBodyScope = null;
                    state.bodyEdits.clear();
                    state.formattingTokens = null;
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
                    if (opening != null && opening.reused != null)
                        Global.tempLog(OpeningValidationResults.LOG, "discard reused module=" + opening.module
                            + " canceled=" + monitor.isCanceled() + " sameParse="
                            + (session.resource().getParseResult() == session.parse()) + " sameEdits="
                            + (state.edits == session.edits()));
                    discardIncompleteValidation(state, session, "issues-end");
                    monitor.setCanceled(true);
                }
            }
            boolean published = markers != null && markers.publish(issues, monitor, state);
            if (savedPartial != null && document instanceof IXtextDocument xtext)
                publishSavedPartial(xtext, state, savedPartial, monitor);
            if (validated != null && !monitor.isCanceled() && document instanceof IXtextDocument xtext)
            {
                var version = SAVED_EDITOR_VERSIONS.get(document);
                if (!published && savedPartial == null && version != null && version.stamp() == validated.documentStamp())
                {
                    IFile file = ForeignModuleModel.fileOf(validated.resource().getURI());
                    if (file != null)
                        scheduleSavedModuleRecheck(file, version);
                }
                updateTabProblems(state, validated, xtext, tabIssues);
                BackgroundJobsStatusLineHook.editorValidationCompleted(Job.getJobManager().currentJob());
            }
            return issues;
        }

        private static void rememberOpeningSource(IDocument source)
        {
            if (!(source instanceof IXtextDocument document) || !(source instanceof IDocumentExtension4 stamped)
                || !Long.valueOf(stamped.getModificationStamp()).equals(OPENING_DOCUMENT_STAMPS.get(source))
                || source.getNumberOfLines() <= ComfortSettings.getOpeningValidationMinLines())
                return;
            URI module = document.getResourceURI();
            IFile file = module == null ? null : ForeignModuleModel.fileOf(module);
            if (file == null)
                return;
            String version = BslModuleVersion.synchronizedFile(file);
            boolean captured = false;
            try
            {
                if (version == null)
                    return;
                String text = source.get();
                if (FullModuleMarkers.matchesFile(file, text, text) && version.equals(BslModuleVersion.synchronizedFile(file)))
                {
                    OPENING_SOURCES.put(source, new OpeningSource(file, module, version, text));
                    captured = true;
                }
            }
            catch (IOException | CoreException failure)
            {
                Global.tempLogException(FullModuleMarkers.LOG, "saved-partial opening source module=" + module, failure);
            }
            finally
            {
                Global.tempLog(FullModuleMarkers.LOG, "saved-partial opening source module=" + module + " captured=" + captured);
            }
        }

        private static void restoreBaselineBeforeEdit(BslResource resource, State state, IParseResult parse, ICompositeNode root)
        {
            URI module = resource.getURI();
            long stamp = resource.getTimeStamp();
            if (module == null || stamp != 0 && stamp != -1 || resource.getResourceSet() == null
                || BslUtil.isBuildOperationResourceSet(resource.getResourceSet()))
                return;
            List<OpeningSource> sources;
            synchronized (OPENING_SOURCES)
            {
                sources = OPENING_SOURCES.values().stream().filter(source -> module.equals(source.module())).toList();
            }
            if (sources.isEmpty())
                return;
            String text = root.getText();
            OpeningSource source = sources.stream().filter(entry -> text.equals(entry.text())).findFirst().orElse(null);
            if (source == null)
                return;
            boolean restored = false;
            try
            {
                var store = OpeningValidationResults.PersistentResults.read(module);
                String current = BslModuleVersion.synchronizedFile(source.file());
                if (store == null || !source.fileVersion().equals(store.inputs().fileVersion()) || current == null
                    || !FullModuleMarkers.dependenciesCurrent(store.dependencies())
                    || OpeningValidationResults.PersistentResults.verify(source.file(), resource, store, current, CancelIndicator.NullImpl) == null)
                    return;
                var issues = OpeningValidationResults.readStoredIssues(source.file(), module, store.markers(), CancelIndicator.NullImpl);
                if (issues == null || issues.stream().anyMatch(issue -> issue.getOffset() == null || issue.getOffset() < 0))
                    return;
                SavedBslInputChecks.restoreCheckedCalls(resource, store.checkedCalls());
                state.validatedIssues = List.copyOf(issues);
                state.savedBaselineSignature = store.markers().signature();
                state.checkedBaseline = store;
                state.validatedParse = new java.lang.ref.WeakReference<>(parse);
                state.validatedFormMemberCheckSuppressed = BslFormDynamicNames.isFormMemberCheckSuppressed(
                    parse.getRootASTElement() instanceof Module parsed ? parsed : null, root, () -> false);
                state.baseline = true;
                restored = true;
            }
            finally
            {
                Global.tempLog(FullModuleMarkers.LOG, "saved-partial early baseline module=" + module + " restored=" + restored);
            }
        }

        private static void savedEditorResult(IFileEditorInput input, IXtextDocument document, IDocumentProvider provider)
        {
            IFile file = input.getFile();
            if (!(document instanceof IDocumentExtension4 stamped)
                || document.getNumberOfLines() <= ComfortSettings.getOpeningValidationMinLines())
                return;
            long stamp = stamped.getModificationStamp();
            String version = BslModuleVersion.synchronizedFile(file);
            if (version == null || stamp == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                return;
            var savedVersion = new SavedEditorVersion(stamp, version, new AtomicBoolean(), new AtomicBoolean());
            SAVED_EDITOR_VERSIONS.put(document, savedVersion);
            var previous = RETAINED_SAVES.get(document);
            if (previous != null)
                previous.release();
            State state = documentState(document);
            SavedPartialPass pass = null;
            boolean checked = false;
            if (state != null)
                synchronized (state)
                {
                    pass = state.savedPartialPass;
                    checked = state.tabProblems != null && state.tabProblems.stamp() == stamp;
                }
            boolean ready = pass != null && pass.stamp() == stamp;
            Global.tempLog(FullModuleMarkers.LOG, "save handoff module=" + document.getResourceURI() + " validated=" + ready);
            traceSavedProof("save file=" + file.getFullPath() + " version=" + version + " stamp=" + stamp + " ready=" + ready);
            if (ready)
            {
                SavedPartialPass checkedPass = pass;
                Job.createSystem("Комфорт: сохранение проблем модуля",
                    (org.eclipse.core.runtime.ICoreRunnable)monitor ->
                    {
                        if (stamp != stamped.getModificationStamp() || monitor.isCanceled())
                            scheduleSavedModuleRecheck(file, savedVersion);
                        else
                            publishSavedPartial(document, state, checkedPass, monitor);
                    }).schedule();
            }
            else if (checked)
                scheduleSavedModuleRecheck(file, savedVersion);
            else if (provider != null && Display.getCurrent() != null
                && !PlatformUI.getWorkbench().isClosing() && provider.getDocument(input) == document
                && Global.invoke(document, "getValidationJob") instanceof Job validation)
            {
                try
                {
                    provider.connect(input);
                    var retained = new RetainedSave(document, input, provider, validation, savedVersion, Display.getCurrent());
                    RETAINED_SAVES.put(document, retained);
                    validation.addJobChangeListener(retained);
                    traceSavedProof("retained saved editor file=" + file.getFullPath() + " version=" + version);
                }
                catch (CoreException | RuntimeException failure)
                {
                    Global.tempLogException(FullModuleMarkers.LOG, "retain saved editor " + file.getFullPath(), failure);
                    scheduleSavedModuleRecheck(file, savedVersion);
                }
            }
            else
                scheduleSavedModuleRecheck(file, savedVersion);
        }

        private static void publishSavedPartial(IXtextDocument document, State state, SavedPartialPass pass,
            IProgressMonitor monitor)
        {
            if (!(document instanceof IDocumentExtension4 stamped) || pass.stamp() == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
                || pass.stamp() != stamped.getModificationStamp() || monitor.isCanceled())
                return;
            URI module = document.getResourceURI();
            String baselineSignature;
            OpeningValidationResults.SavedResult checkedBaseline;
            SavedEditorVersion version = SAVED_EDITOR_VERSIONS.get(document);
            boolean saved = version != null && version.stamp() == pass.stamp();
            synchronized (state)
            {
                if (state.savedPartialPass != pass)
                    return;
                baselineSignature = state.savedBaselineSignature;
                checkedBaseline = state.checkedBaseline;
            }
            Global.tempLog(FullModuleMarkers.LOG, "saved-partial ready module=" + module
                + " stamp=" + pass.stamp() + " saved=" + saved);
            if (!saved)
                return;
            IFile file = module == null ? null : ForeignModuleModel.fileOf(module);
            if (file == null || !version.fileVersion().equals(BslModuleVersion.synchronizedFile(file))
                || !SavedModuleValidation.isSavedVersion(file) || !pass.publishing().compareAndSet(false, true))
                return;
            boolean published = false;
            try
            {
                FullModuleMarkers prepared = ContentAssistSessionReloader.readOnlyPeekAst(document, current ->
                {
                    if (!(current instanceof BslResource resource) || resource.getParseResult() != pass.parse()
                        || pass.stamp() != stamped.getModificationStamp() || monitor.isCanceled())
                        return null;
                    var candidate = FullModuleMarkers.begin(resource, pass.parse(), document, null, true);
                    if (candidate == null || !candidate.confirmPartialBaseline(baselineSignature, checkedBaseline))
                        return null;
                    candidate.coveredPlan = true;
                    candidate.finishModel();
                    return candidate;
                });
                published = prepared != null && prepared.publish(pass.issues(), monitor, state);
                Global.tempLog(FullModuleMarkers.LOG, "saved-partial handoff module=" + module
                    + " stamp=" + pass.stamp() + " published=" + published);
                traceSavedProof("handoff module=" + module + " version=" + version.fileVersion()
                    + " prepared=" + (prepared != null) + " published=" + published);
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(FullModuleMarkers.LOG, "saved-partial handoff module=" + module, failure);
            }
            finally
            {
                if (!published)
                {
                    // Синхронизация и сборка пропускают эту версию. Без результата редактора
                    // актуальные маркеры должна пересчитать штатная проверка сохранённого модуля.
                    scheduleSavedModuleRecheck(file, version);
                    pass.publishing().set(false);
                }
            }
        }

        private static void scheduleSavedModuleRecheck(IFile file, SavedEditorVersion version)
        {
            if (!version.recheckScheduled().compareAndSet(false, true))
                return;
            Job.createSystem("Комфорт: перепроверка сохранённого модуля",
                (org.eclipse.core.runtime.ICoreRunnable)monitor ->
                {
                    String outcome = "outdated-or-canceled";
                    try
                    {
                        if (version.editorPublished().get())
                            outcome = "editor-published";
                        else if (!monitor.isCanceled() && SavedModuleValidation.matchesSaveStamp(file)
                            && version.fileVersion().equals(BslModuleVersion.synchronizedFile(file)))
                            outcome = ComfortCheckRecompute.invalidateModuleChecks(file) ? "queued" : "not-queued";
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        outcome = "failed";
                        Global.tempLogException(FullModuleMarkers.LOG, "saved-partial recheck file=" + file.getFullPath(), failure);
                    }
                    finally
                    {
                        Global.tempLog(FullModuleMarkers.LOG, "saved-partial recheck file=" + file.getFullPath()
                            + " version=" + version.fileVersion() + " status=" + outcome);
                    }
                }).schedule();
        }

        private static void traceSavedProof(String detail)
        {
            // Временная трассировка этой гонки должна пережить очистку temp-logs при следующем запуске.
            boolean closing = PlatformUI.isWorkbenchRunning() && PlatformUI.getWorkbench().isClosing();
            org.eclipse.core.runtime.Platform.getLog(BslXtextDocumentHook.class)
                .info("[BSL save proof] " + detail + " closing=" + closing);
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

        private static boolean derivedIndexesOnly(BmEvent event)
        {
            if (event.getAssociationEvent() != null)
                return false;
            var changes = event.getChangeEvents();
            var blobs = event.getBlobEvent();
            if (blobs != null)
                return (changes == null || changes.isEmpty())
                    && (blobs.getCreated() == null || blobs.getCreated().isEmpty())
                    && (blobs.getRemoved() == null || blobs.getRemoved().isEmpty())
                    && blobs.getChanged() != null && !blobs.getChanged().isEmpty()
                    && blobs.getChanged().stream().allMatch(name -> name.endsWith(".mti"));
            return changes != null && !changes.isEmpty() && changes.values().stream().allMatch(change ->
                "ModuleResourceDescriptionIndex".equals(change.getObject().eClass().getName())
                    && change.getFeatures().stream().allMatch(feature -> "resourceDescriptionStore".equals(feature.getName())
                        || "resourceDescriptionReferenceStore".equals(feature.getName())));
        }

        private static boolean resourceDescriptionUpdate(BmEvent event)
        {
            var changes = event.getChangeEvents();
            if (event.getBlobEvent() != null)
                return false;
            var association = event.getAssociationEvent();
            if (association != null)
            {
                var added = association.getAssociated();
                var removed = association.getDeassociated();
                var removedIds = association.getDeassociatedIds();
                return (changes == null || changes.isEmpty()) && added != null && !added.isEmpty()
                    && (removed == null || removed.isEmpty()) && (removedIds == null || removedIds.isEmpty())
                    && added.stream().allMatch(object -> BslIndexPackage.Literals.MODULE_RESOURCE_DESCRIPTION_INDEX == object.eClass());
            }
            return changes != null && !changes.isEmpty() && changes.values().stream().allMatch(change ->
                    BslIndexPackage.Literals.MODULE_RESOURCE_DESCRIPTION_INDEX == change.getObject().eClass()
                    && !change.getFeatures().isEmpty() && change.getFeatures().stream().allMatch(feature ->
                        feature == BslIndexPackage.Literals.MODULE_RESOURCE_DESCRIPTION_INDEX__RESOURCE_DESCRIPTION_STORE
                        || feature == BslIndexPackage.Literals.MODULE_RESOURCE_DESCRIPTION_INDEX__RESOURCE_DESCRIPTION_REFERENCE_STORE
                        || feature == BslIndexPackage.Literals.MODULE_RESOURCE_DESCRIPTION_INDEX__IMPORTED_NAMES));
        }

        private static String singleContextIndex(BmEvent event)
        {
            var blobs = event.getBlobEvent();
            var changes = event.getChangeEvents();
            String index = null;
            if (blobs != null && blobs.getChanged() != null && blobs.getChanged().size() == 1)
                index = blobs.getChanged().iterator().next();
            else if (blobs == null && changes != null && changes.size() == 1
                && changes.values().iterator().next().getObject() instanceof ModuleContextDefIndex context
                && context.bmGetFqn() != null)
                index = context.bmGetFqn() + IncrementalEditorValidation.FullModuleMarkers.EXPORT_METHOD_TYPE_INDEX_SUFFIX;
            return index != null && index.endsWith(IncrementalEditorValidation.FullModuleMarkers.EXPORT_METHOD_TYPE_INDEX_SUFFIX)
                && IncrementalEditorValidation.FullModuleMarkers.ownExportIndexChange(event, index) ? index : null;
        }

        private final IBmModel model;
        private IProject project;

        CommonModuleContexts(IBmModel model)
        {
            this.model = model;
        }

        @Override
        public void onAfterStart(boolean fresh)
        {
            var models = Global.getOsgiService(IBmModelManager.class);
            project = models == null ? null : models.getProject(model);
            IncrementalEditorValidation.OpeningValidationResults.invalidate(project, "bm-start");
            model.addSyncEventListener(this);
        }

        @Override
        public void onBeforeClose(boolean suspended)
        {
            IncrementalEditorValidation.OpeningValidationResults.invalidate(project, "bm-close");
            model.removeSyncEventListener(this);
        }

        /** Та же доставка BM-события, на которой EDT собирает контексты в BmRawEventHandler. */
        @Override
        public void handleSyncEvent(BmEvent event)
        {
            var blobs = event.getBlobEvent();
            boolean associationsChanged = event.getAssociationEvent() != null;
            boolean objectsChanged = event.getChangeEvents() != null && !event.getChangeEvents().isEmpty();
            var affected = new ArrayList<String>();
            if (event.getChangeEvents() != null)
                for (var change : event.getChangeEvents().values())
                    affected.add(change.getObject().eClass().getName() + ":"
                        + change.getFeatures().stream().map(feature -> feature.getName()).toList());
            var association = event.getAssociationEvent();
            var associated = new ArrayList<String>();
            var deassociated = new ArrayList<String>();
            if (association != null && association.getAssociated() != null)
                for (Object object : association.getAssociated())
                    if (object instanceof EObject entry)
                        associated.add(entry.eClass().getName());
            if (association != null && association.getDeassociated() != null)
                for (Object object : association.getDeassociated())
                    if (object instanceof EObject entry)
                        deassociated.add(entry.eClass().getName());
            Global.tempLog("bsl-opening-bm-changes", "operation=" + event.getOperationId()
                + " service=" + event.getServiceId() + " affected=" + affected
                + " associated=" + associated + " deassociated=" + deassociated
                + " removedIds=" + (association != null && association.isDeassociated() && deassociated.isEmpty())
                + " blobs=" + (blobs == null ? null : blobs.getChanged()));
            if (resourceDescriptionUpdate(event))
            {
                Global.tempLog("bsl-opening-bm-changes", "derived resource description accepted project=" + project);
                return;
            }
            if (!objectsChanged && !associationsChanged && blobs != null
                && (blobs.getCreated() == null || blobs.getCreated().isEmpty())
                && (blobs.getRemoved() == null || blobs.getRemoved().isEmpty())
                && blobs.getChanged() != null && blobs.getChanged().size() == 1
                && IncrementalEditorValidation.OpeningValidationResults.retainIndexDraft(model,
                    blobs.getChanged().iterator().next()))
                return;
            if (blobs == null && event.getChangeEvents() != null && event.getChangeEvents().size() == 1
                && associated.stream().allMatch("ContextDefMethodInfo"::equals)
                && deassociated.stream().allMatch("ContextDefMethodInfo"::equals)
                && (association == null || !association.isDeassociated() || !deassociated.isEmpty()))
            {
                var change = event.getChangeEvents().values().iterator().next();
                if (change.getObject() instanceof ModuleContextDefIndex index
                    && change.getFeatures().stream().allMatch(feature -> "methods".equals(feature.getName())
                        || "properties".equals(feature.getName())))
                {
                    String indexName = index.bmGetFqn();
                    boolean retained = indexName != null && IncrementalEditorValidation.OpeningValidationResults
                        .retainIndexDraft(model, indexName + ".mti");
                    Global.tempLog("bsl-opening-bm-changes", "draft context index=" + indexName + " retained=" + retained);
                    if (retained)
                        return;
                }
            }
            if (associationsChanged || objectsChanged
                || blobs != null && (blobs.getCreated() != null && !blobs.getCreated().isEmpty()
                    || blobs.getChanged() != null && !blobs.getChanged().isEmpty()
                    || blobs.getRemoved() != null && !blobs.getRemoved().isEmpty()))
                IncrementalEditorValidation.OpeningValidationResults.invalidate(project, "bm-sync objects=" + objectsChanged
                    + " associations=" + associationsChanged + " createdBlobs=" + (blobs == null ? null : blobs.getCreated())
                    + " changedBlobs=" + (blobs == null ? null : blobs.getChanged())
                    + " removedBlobs=" + (blobs == null ? null : blobs.getRemoved()), derivedIndexesOnly(event),
                    singleContextIndex(event));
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
                    if (!BslStructureInsertCommentTypes.relinkModuleForChangedContexts(bsl))
                        return false;
                    // Смена контекстов затрагивает весь модуль, включая методы вне очереди обновления типов.
                    var state = IncrementalEditorValidation.state(bsl);
                    synchronized (state)
                    {
                        state.baseline = false;
                    }
                    return true;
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

    private static final class DocumentedTypeChecks
    {
        private static final String TYPE_IMPORT = "tormozit:documented-type"; //$NON-NLS-1$
        private static final String SCOPE = "tormozit.bsl.documentedMethodScope"; //$NON-NLS-1$
        private static final String DEFER_FAST = "tormozit.bsl.deferDocumentedTypeFastChecks"; //$NON-NLS-1$
        private static final String LOG = "bsl-documented-type-checks"; //$NON-NLS-1$
        private static final Map<Job, Build> BUILDS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final ThreadLocal<Boolean> NATIVE_ONLY = new ThreadLocal<>();
        private static final Map<Resource, Pass> PASSES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final ThreadLocal<String> CURRENT_CHECK = new ThreadLocal<>();

        private record Span(int start, int end)
        {
            boolean contains(int offset)
            {
                return start <= offset && offset < end;
            }
        }

        private record Pass(Set<java.lang.ref.WeakReference<Method>> methods, java.util.NavigableMap<Integer, Span> retained,
            Set<String> moduleChecks, long stamp) {}

        private static final class Build
        {
            final Map<URI, Set<String>> queued = new ConcurrentHashMap<>();
            final Set<URI> nativeAffected = ConcurrentHashMap.newKeySet();
            final Map<IResourceDescription.Delta, Set<String>> changes = new ConcurrentHashMap<>();
        }

        static void install()
        {
            var properties = System.getProperties();
            properties.put("tormozit.bsl.documentedTypeAffected", (Predicate<Object[]>) DocumentedTypeChecks::affected);
            properties.put(DEFER_FAST, (Predicate<Object>) DocumentedTypeChecks::deferFast);
            properties.put("tormozit.editorValidation.documentedTypeChecks",
                (BiFunction<Object, Object, Object>) DocumentedTypeChecks::schedule);
            try
            {
                var builder = org.eclipse.core.runtime.Platform.getBundle("org.eclipse.xtext.builder");
                if (builder != null)
                    builder.loadClass("org.eclipse.xtext.builder.builderState.MarkerUpdaterImpl");
                Global.tempLog(LOG, "before-gateway marker hook=" + Boolean.getBoolean(DEFER_FAST + ".woven"));
            }
            catch (ClassNotFoundException | LinkageError failure)
            {
                Global.tempLogException(LOG, "before-gateway marker hook", failure);
            }
        }

        private static boolean deferFast(Object value)
        {
            if (!(value instanceof IResourceDescription.Delta delta) || delta.getOld() == null || delta.getNew() == null)
                return false;
            var build = BUILDS.get(Job.getJobManager().currentJob());
            boolean defer = build != null && build.queued.containsKey(delta.getUri());
            if (defer)
                Global.tempLog(LOG, "defer fast checks to gateway module=" + delta.getUri());
            return defer;
        }

        private static boolean affected(Object[] arguments)
        {
            if (Boolean.TRUE.equals(NATIVE_ONLY.get()) || !(arguments[2] instanceof IResourceDescription candidate))
                return false;
            Job job = Job.getJobManager().currentJob();
            if (job == null || !ForeignModuleModel.isBslResource(candidate.getURI()))
                return false;
            if (Boolean.TRUE.equals(arguments[0]))
            {
                var build = BUILDS.computeIfAbsent(job, key -> new Build());
                build.nativeAffected.add(candidate.getURI());
                build.queued.remove(candidate.getURI());
                return false;
            }
            if (!Boolean.getBoolean(DEFER_FAST + ".woven") || !(arguments[1] instanceof Collection<?> deltas))
                return false;
            var documented = typeImports(candidate);
            if (documented.isEmpty())
                return false;
            Build build = BUILDS.computeIfAbsent(job, key -> new Build());
            Set<String> methods = consumers(documented, changes(deltas, candidate.getURI(), build));
            if (methods.isEmpty())
                return false;
            build.queued.merge(candidate.getURI(), methods, (previous, next) ->
            {
                var merged = new LinkedHashSet<>(previous);
                merged.addAll(next);
                return merged;
            });
            Global.tempLog(LOG, "select module=" + candidate.getURI() + " methods=" + methods);
            return true;
        }

        private static Map<String, Set<String>> changes(Collection<?> deltas, URI consumer, Build build)
        {
            Map<String, Set<String>> changes = new LinkedHashMap<>();
            for (Object value : deltas)
                if (value instanceof IResourceDescription.Delta delta && delta.haveEObjectDescriptionsChanged()
                    && ForeignModuleModel.isBslResource(delta.getUri()) && !consumer.equals(delta.getUri()))
                {
                    Set<String> names = build.changes.computeIfAbsent(delta, DocumentedTypeChecks::changedExports);
                    if (!names.isEmpty())
                        changes.computeIfAbsent(delta.getUri().toPlatformString(true).toLowerCase(Locale.ROOT),
                            key -> new LinkedHashSet<>()).addAll(names);
                }
            return changes;
        }

        private static Set<String> changedExports(IResourceDescription.Delta delta)
        {
            Map<String, String> before = exports(delta.getOld());
            Map<String, String> after = exports(delta.getNew());
            Set<String> names = new LinkedHashSet<>(before.keySet());
            names.addAll(after.keySet());
            names.removeIf(name -> before.containsKey(name) && after.containsKey(name)
                && before.get(name).equalsIgnoreCase(after.get(name)));
            return names;
        }

        private static Map<String, String> exports(IResourceDescription resource)
        {
            Map<String, String> exports = new LinkedHashMap<>();
            if (resource != null)
                for (var object : resource.getExportedObjects())
                {
                    if (!"Module".equals(object.getEClass().getName()))
                        continue;
                    String signature = object.getUserData("ContextDefInformation"); //$NON-NLS-1$
                    if (signature == null)
                        continue;
                    for (String item : signature.split("\\$"))
                    {
                        int hash = item.indexOf('#');
                        if (hash > 2 && item.startsWith("f_"))
                            exports.put(item.substring(2, hash).toLowerCase(Locale.ROOT), item.substring(hash + 1));
                    }
                }
            return exports;
        }

        private static List<org.eclipse.xtext.naming.QualifiedName> typeImports(IResourceDescription description)
        {
            var imports = new ArrayList<org.eclipse.xtext.naming.QualifiedName>();
            for (var name : description.getImportedNames())
                if (name.getSegmentCount() == 4 && TYPE_IMPORT.equals(name.getFirstSegment()))
                    imports.add(name);
            return imports;
        }

        private static Set<String> consumers(List<org.eclipse.xtext.naming.QualifiedName> imports,
            Map<String, Set<String>> changes)
        {
            Set<String> methods = new LinkedHashSet<>();
            for (var name : imports)
                if (changes.getOrDefault(name.getSegment(1).toLowerCase(Locale.ROOT), Set.of())
                    .contains(name.getSegment(2).toLowerCase(Locale.ROOT)))
                    methods.add(name.getLastSegment().toLowerCase(Locale.ROOT));
            return methods;
        }

        private static Object schedule(Object original, Object batch)
        {
            if (!(original instanceof Collection<?> modules) || !(batch instanceof Object[] context)
                || !(context[0] instanceof List<?> deltas))
                return original;
            var build = BUILDS.remove(Job.getJobManager().currentJob());
            if (build == null || build.queued.isEmpty() && build.nativeAffected.isEmpty()
                || !(context[1] instanceof Enum<?> type) || !"INCREMENTAL".equals(type.name()))
                return original;
            List<IResourceDescription.Delta> changes = deltas.stream()
                .filter(IResourceDescription.Delta.class::isInstance).map(IResourceDescription.Delta.class::cast).toList();
            List<IResourceDescription.Delta> otherChanges = new ArrayList<>();
            Set<URI> savedSources = new LinkedHashSet<>();
            for (var delta : changes)
            {
                IFile source = delta.getNew() != null && ForeignModuleModel.isBslResource(delta.getUri())
                    ? ForeignModuleModel.fileOf(delta.getUri()) : null;
                if (source != null && SavedModuleValidation.matchesSaveStamp(source))
                    savedSources.add(delta.getUri());
                else
                    otherChanges.add(delta);
            }
            // Изменения описаний зависимых модулей могут сами повлечь дальнейшую перепроверку.
            // Отдельное изменение исходника или удаление ресурса оставляет штатную очередь без сужения.
            boolean saveOnly = !savedSources.isEmpty() && otherChanges.stream().noneMatch(delta ->
                delta.getOld() == null || delta.getNew() == null || delta.haveEObjectDescriptionsChanged()
                    && !build.nativeAffected.contains(delta.getUri()) && !build.queued.containsKey(delta.getUri()));
            Map<IFile, Set<String>> requested = new LinkedHashMap<>();
            Map<IProject, Map<IFile, ComfortCheckRecompute.DocumentedTypeCheckScope>> byProject = new LinkedHashMap<>();
            for (Object module : modules)
            {
                if (module instanceof URI uri && build.queued.containsKey(uri))
                {
                    IFile file = ForeignModuleModel.fileOf(uri);
                    if (file == null)
                        continue;
                    Set<String> methods = checkScope(uri, file, changes, build);
                    if (methods.isEmpty())
                        continue;
                    if (saveOnly || !savedSources.isEmpty()
                        && !hasOtherDocumentedTypeChanges(uri, changes, otherChanges, build))
                        requested.put(file, methods);
                    else
                        byProject.computeIfAbsent(file.getProject(), key -> new LinkedHashMap<>())
                            .put(file, new ComfortCheckRecompute.DocumentedTypeCheckScope(methods, Integer.MAX_VALUE));
                }
            }
            int moduleLimit = ComfortSettings.getSaveValidationMaxRelatedModules();
            int methodLimit = ComfortSettings.getSaveValidationMaxRelatedMethods();
            int remaining = methodLimit;
            Set<IFile> handled = new LinkedHashSet<>();
            Map<IFile, Set<String>> selected = new LinkedHashMap<>();
            for (IFile file : requested.keySet().stream()
                .sorted(java.util.Comparator.comparing(file -> file.getFullPath().toPortableString())).toList())
            {
                Set<String> methods = requested.get(file);
                if (remaining == 0 || selected.size() >= moduleLimit)
                    handled.add(file);
                else
                {
                    List<String> roots = methods.stream().sorted().limit(remaining).toList();
                    selected.put(file, new LinkedHashSet<>(roots));
                    remaining -= roots.size();
                }
            }

            // Сначала резервируем места для прямых зависимостей, остаток делим между модулями.
            int modulesLeft = selected.size();
            int selectedMethods = methodLimit - remaining;
            for (var entry : selected.entrySet())
            {
                int extra = remaining / modulesLeft;
                remaining -= extra;
                modulesLeft--;
                var scope = new ComfortCheckRecompute.DocumentedTypeCheckScope(
                    entry.getValue(), entry.getValue().size() + extra);
                byProject.computeIfAbsent(entry.getKey().getProject(), key -> new LinkedHashMap<>())
                    .put(entry.getKey(), scope);
            }
            int nativeCandidates = 0;
            int nativeSelected = 0;
            if (saveOnly)
            {
                int nativeLimit = methodLimit == 0 ? 0 : moduleLimit - selected.size();
                Set<IFile> nativeFiles = new LinkedHashSet<>();
                for (Object module : modules)
                {
                    if (module instanceof URI uri && !savedSources.contains(uri)
                        && (build.nativeAffected.contains(uri) || build.queued.containsKey(uri)))
                    {
                        IFile file = ForeignModuleModel.fileOf(uri);
                        if (file != null && !requested.containsKey(file))
                            nativeFiles.add(file);
                    }
                }
                nativeCandidates = nativeFiles.size();
                for (IFile file : nativeFiles)
                {
                    if (nativeSelected < nativeLimit)
                        nativeSelected++;
                    else
                        handled.add(file);
                }
            }
            Global.tempLog(LOG, "save moduleLimit=" + moduleLimit + " methodLimit=" + methodLimit
                + " savedSources=" + savedSources + " saveOnly=" + saveOnly
                + " originalModules=" + modules.size() + " recordedNativeAffected=" + build.nativeAffected.size()
                + " candidateModules=" + requested.size()
                + " selectedModules=" + selected.size() + " selectedRoots=" + selectedMethods
                + " nativeCandidates=" + nativeCandidates + " nativeSelected=" + nativeSelected
                + " otherChanged=" + otherChanges.stream().filter(IResourceDescription.Delta::haveEObjectDescriptionsChanged)
                    .map(IResourceDescription.Delta::getUri).toList());
            for (var scopes : byProject.values())
            {
                try
                {
                    if (ComfortCheckRecompute.scheduleDocumentedTypeChecks(scopes))
                        handled.addAll(scopes.keySet());
                }
                catch (RuntimeException | LinkageError failure)
                {
                    if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                        throw failure;
                    Global.tempLogException(LOG, "schedule modules=" + scopes.keySet(), failure);
                }
            }
            var nativeQueue = modules.stream().filter(module -> !(module instanceof URI uri)
                || !handled.contains(ForeignModuleModel.fileOf(uri))).toList();
            Global.tempLog(LOG, "remaining native queue modules=" + nativeQueue.size()
                + " original=" + modules.size());
            return nativeQueue;
        }

        private static boolean hasOtherDocumentedTypeChanges(URI uri, List<IResourceDescription.Delta> deltas,
            List<IResourceDescription.Delta> otherChanges, Build build)
        {
            var changes = changes(otherChanges, uri, build);
            return !changes.isEmpty() && deltas.stream().filter(delta -> uri.equals(delta.getUri()))
                .map(IResourceDescription.Delta::getOld).filter(Objects::nonNull).findFirst()
                .map(candidate -> !consumers(typeImports(candidate), changes).isEmpty()).orElse(false);
        }

        private static Set<String> checkScope(URI uri, IFile file, List<IResourceDescription.Delta> deltas, Build build)
        {
            if (!file.isAccessible() || !BslQueryResultTypes.openDocuments(uri).isEmpty())
                return Set.of();
            IResourceDescription candidate = deltas.stream().filter(delta -> uri.equals(delta.getUri()))
                .map(IResourceDescription.Delta::getOld).filter(Objects::nonNull).findFirst().orElse(null);
            if (candidate == null)
                return Set.of();
            Set<String> methods = consumers(typeImports(candidate), changes(deltas, uri, build));
            if (methods.isEmpty())
                return Set.of();
            // Если в той же сборке появился другой повод проверить модуль, не сужаем штатный проход.
            var provider = IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(uri);
            var manager = provider == null ? null : provider.get(IResourceDescription.Manager.class);
            var descriptions = provider == null ? null : provider.get(org.eclipse.xtext.resource.IResourceDescriptions.class);
            if (manager == null || descriptions == null)
                return Set.of();
            try
            {
                NATIVE_ONLY.set(Boolean.TRUE);
                if (manager.isAffected(deltas.stream().filter(delta -> !uri.equals(delta.getUri())).toList(),
                    candidate, descriptions))
                    return Set.of();
                return methods;
            }
            catch (RuntimeException | LinkageError failure)
            {
                if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                    throw failure;
                Global.tempLogException(LOG, "schedule module=" + uri, failure);
                return Set.of();
            }
            finally
            {
                NATIVE_ONLY.remove();
            }
        }

        static void restrict(Module module, List<?> blocks)
        {
            if (!(module.eResource() instanceof BslResource resource))
                return;
            PASSES.remove(resource);
            if (resource.getParseResult() == null || BslAstCompleteness.isTruncated(resource.getParseResult()))
                return;
            var holder = resource.getContextHolder();
            Set<String> fragments;
            int maxMethods = 0;
            long stamp;
            if (holder != null && holder.getContext().get(SCOPE) instanceof Set<?> requested)
            {
                IFile file = ForeignModuleModel.fileOf(resource.getURI());
                if (file == null || (stamp = file.getModificationStamp()) == IResource.NULL_STAMP)
                    return;
                String prefix = stamp + ":";
                fragments = new LinkedHashSet<>();
                for (Object value : requested)
                {
                    if (!(value instanceof String text) || !text.startsWith(prefix))
                        return;
                    String scope = text.substring(prefix.length());
                    int separator = scope.indexOf(':');
                    if (!scope.startsWith("limit=") || separator < "limit=".length())
                    {
                        // Ранее поставленные задания содержат только штамп и фрагмент.
                        fragments.add(scope);
                        maxMethods = Integer.MAX_VALUE;
                    }
                    else
                    {
                        int limit = Integer.parseInt(scope.substring("limit=".length(), separator));
                        fragments.add(scope.substring(separator + 1));
                        maxMethods = Math.max(maxMethods, limit);
                    }
                }
            }
            else
                return;
            var methods = new LinkedHashSet<Method>();
            for (Method method : module.allMethods())
                if (fragments.contains(Objects.toString(EcoreUtil.getURI(method).fragment(), "").toLowerCase(Locale.ROOT)))
                    methods.add(method);
            if (methods.size() != fragments.size() || methods.isEmpty())
                return;
            int roots = methods.size();
            if (roots > maxMethods)
            {
                var iterator = methods.iterator();
                for (int i = 0; iterator.hasNext(); i++)
                {
                    iterator.next();
                    if (i >= maxMethods)
                        iterator.remove();
                }
            }
            if (methods.size() < maxMethods)
            {
                var documentation = IncrementalEditorValidation.DocumentationCalls.read(module, resource, false);
                var pending = new ArrayDeque<>(methods);
                while (!pending.isEmpty() && methods.size() < maxMethods)
                {
                    Method method = pending.removeFirst();
                    for (Method related : documentation.relatedMethods(method, BslUtil.getDependMethodsTree(method), false))
                    {
                        if (methods.size() == maxMethods)
                            break;
                        if (related.eResource() == resource && methods.add(related))
                            pending.addLast(related);
                    }
                }
            }
            var retained = new TreeMap<Integer, Span>();
            for (Method method : module.allMethods())
                if (!methods.contains(method))
                {
                    ICompositeNode node = NodeModelUtils.getNode(method);
                    if (node == null)
                        return;
                    retained.put(node.getTotalOffset(), new Span(node.getTotalOffset(), node.getTotalEndOffset()));
                }
            Set<String> names = new LinkedHashSet<>();
            methods.forEach(method -> names.add(method.getName()));
            Set<java.lang.ref.WeakReference<Method>> selected = new LinkedHashSet<>();
            methods.forEach(method -> selected.add(new java.lang.ref.WeakReference<>(method)));
            PASSES.put(resource, new Pass(selected, retained, ConcurrentHashMap.newKeySet(), stamp));
            blocks.removeIf(block -> block instanceof Method method && !methods.contains(method));
            Global.tempLog(LOG, "validate module=" + resource.getURI() + " methods=" + names
                + " roots=" + roots + " limit=" + maxMethods + " retained=" + retained.size() + " moduleChecks=true");
        }

        static void moduleCheck(Module module, String check, boolean entering)
        {
            Pass pass = PASSES.get(module.eResource());
            if (entering && pass != null)
            {
                pass.moduleChecks().add(check);
                CURRENT_CHECK.set(check);
            }
            else
                CURRENT_CHECK.remove();
        }

        static Set<Method> scopedTraversal(Module module)
        {
            Pass pass = PASSES.get(module.eResource());
            String check = CURRENT_CHECK.get();
            if (pass == null || check == null)
                return null;
            // Только проверки с явным вызовом validationContents поддерживают частичный обход.
            Set<Method> methods = new LinkedHashSet<>();
            for (var reference : pass.methods())
            {
                Method method = reference.get();
                if (method == null)
                    return null;
                methods.add(method);
            }
            pass.moduleChecks().remove(check);
            return methods;
        }
    }

    static boolean keepDocumentedTypeMarker(BslResource resource, Marker marker, Set<String> moduleCheckMarkers)
    {
        var pass = DocumentedTypeChecks.PASSES.get(resource);
        if (pass == null || pass.stamp() == IResource.NULL_STAMP || moduleCheckMarkers.contains(marker.getCheckId()))
            return false;
        Integer offset = StandardExtraInfo.TEXT_OFFSET.get(marker);
        var method = offset == null ? null : pass.retained().floorEntry(offset);
        return method != null && method.getValue().contains(offset);
    }

    static Set<String> documentedTypeModuleChecks(BslResource resource)
    {
        var pass = DocumentedTypeChecks.PASSES.get(resource);
        return pass == null ? Set.of() : Set.copyOf(pass.moduleChecks());
    }

    static boolean isDocumentedTypeCheck(BslResource resource)
    {
        var pass = DocumentedTypeChecks.PASSES.get(resource);
        return pass != null && pass.stamp() != IResource.NULL_STAMP;
    }

    static boolean documentedTypeCheckIsCurrent(BslResource resource, IFile file)
    {
        var pass = DocumentedTypeChecks.PASSES.get(resource);
        return pass != null && file != null && file.isAccessible() && pass.stamp() == file.getModificationStamp();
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

        private static void saved(Object event)
        {
            Object input = event instanceof Object[] values ? values[0] : event;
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
                {
                    SavedBslInputChecks.saved(file, stamp);
                    if (event instanceof Object[] values && values[1] instanceof IXtextDocument document)
                        IncrementalEditorValidation.savedEditorResult(fileInput, document,
                            values.length > 2 && values[2] instanceof IDocumentProvider provider ? provider : null);
                }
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

        private static boolean isSavedVersion(IFile file)
        {
            return skipSavedVersion(file, "saved-partial", true); //$NON-NLS-1$
        }

        private static boolean matchesSaveStamp(IFile file)
        {
            try
            {
                return file.getSessionProperty(SAVE_STAMP) instanceof Long saved && file.getModificationStamp() == saved;
            }
            catch (CoreException error)
            {
                Global.tempLog(LOG, "save delta.error file=" + file.getFullPath() + " error=" + error.getMessage());
                return false;
            }
        }

        private static boolean preserveFastBuildMarkers(Object target)
        {
            if (!(target instanceof BslResource resource))
                return false;
            var parse = resource.getParseResult();
            if (parse == null || parse.getRootNode() == null
                || parse.getRootNode().getEndLine() <= ComfortSettings.getOpeningValidationMinLines())
                return false;
            // MarkerUpdaterImpl still gets the issues for Eclipse markers. Keep the existing
            // EDT configuration markers until a full validation publishes their replacement.
            if (IncrementalEditorValidation.BatchOpeningResults.preserveMarkersForOlderSource(resource, parse))
                return true;
            if (resource.isDeepAnalysing())
                return false;
            boolean preserve = StackWalker.getInstance().walk(frames -> frames.anyMatch(frame ->
                "org.eclipse.xtext.builder.builderState.MarkerUpdaterImpl".equals(frame.getClassName())
                    && "processDelta".equals(frame.getMethodName())));
            if (preserve)
                Global.tempLog(LOG, "keep EDT markers module=" + resource.getURI() + " reason=normal-and-fast");
            return preserve;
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
