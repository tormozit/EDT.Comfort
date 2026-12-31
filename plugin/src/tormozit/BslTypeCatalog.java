package tormozit;

import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.link.LinkedPosition;
import org.eclipse.jface.text.link.ProposalPosition;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;

import com._1c.g5.v8.bm.core.event.BmEvent;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.bm.integration.event.IBmSyncEventListener;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.modeling.xtext.scoping.ISlicedScope;
import com._1c.g5.modeling.xtext.scoping.IIndexSlicePredicateService;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProvider.IBslStringLiteralProposalImageProvider;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.ExternalDataProcessor;
import com._1c.g5.v8.dt.metadata.mdclass.ExternalReport;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;

/** Общий каталог проверки и штатного автодополнения. */
final class BslTypeCatalog
{
    private static final boolean ENABLED = true;
    private static final String CALLBACK = "tormozit.stringLiteralTypeNames.proposals";
    private static final String FORM_CALLBACK = "tormozit.stringLiteralFormNames.proposals";
    private static final String CONSTRUCTOR_TIMING = "tormozit.constructorTypeNames.timing";
    private static final String CONSTRUCTOR_ARGUMENTS = "tormozit.constructorTypeNames.arguments";
    private static final String PROVIDERS = "com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.";
    private static final Set<String> CONTEXTUAL_FORM_ROOTS =
        Set.of("внешняяобработка", "внешнийотчет", "externaldataprocessor", "externalreport");
    private static final ThreadLocal<Boolean> NATIVE_FORM_PROVIDER = new ThreadLocal<>();
    private static final Map<IProject, ProjectCatalog> PROJECTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final IResourceChangeListener WORKSPACE_LISTENER = BslTypeCatalog::workspaceChanged;
    private static final Map<IXtextDocument, org.eclipse.core.runtime.jobs.Job> WARMUPS = new WeakHashMap<>();
    private static final Map<IXtextDocument, org.eclipse.xtext.ui.editor.model.IXtextModelListener> PENDING_MODELS = new WeakHashMap<>();
    private static final ThreadLocal<org.eclipse.core.runtime.IProgressMonitor> WARM_MONITOR = new ThreadLocal<>();
    private static volatile boolean running;

    /** Версия структуры проекта; правки текста BSL её не меняют. */
    static long revision(String projectName)
    {
        synchronized (PROJECTS)
        {
            for (var entry : PROJECTS.entrySet())
                if (entry.getKey().getName().equals(projectName))
                    return entry.getValue().state.generation;
        }
        return -1;
    }

    static void activate(org.eclipse.ui.IEditorPart part)
    {
        var editor = GetRef.getActiveBslEditor(part);
        if (editor != null && editor.getDocument() != null)
            warm(editor.getDocument());
    }

    private record WarmRequest(XtextResource resource, Environments environments,
        com._1c.g5.v8.dt.bsl.model.ModuleType moduleType, boolean russian) {}

    private static void warm(IXtextDocument document)
    {
        synchronized (WARMUPS)
        {
            if (!running || WARMUPS.containsKey(document) || PENDING_MODELS.containsKey(document))
                return;
            var job = new org.eclipse.core.runtime.jobs.Job("Комфорт: каталог типов")
            {
                @Override
                protected org.eclipse.core.runtime.IStatus run(org.eclipse.core.runtime.IProgressMonitor monitor)
                {
                    WARM_MONITOR.set(monitor);
                    try
                    {
                        WarmRequest request = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                            if (!(BslNodeLookup.rootAst(resource) instanceof Module module))
                                return null;
                            IV8Project project = v8Project(resource);
                            return new WarmRequest(resource, module.environments(), module.getModuleType(),
                                project == null || project.getScriptVariant() != ScriptVariant.ENGLISH);
                        });
                        if (request == null)
                        {
                            // Первая активация может предшествовать первому результату разбора.
                            var listener = new org.eclipse.xtext.ui.editor.model.IXtextModelListener()
                            {
                                @Override
                                public void modelChanged(XtextResource resource)
                                {
                                    document.removeModelListener(this);
                                    synchronized (WARMUPS)
                                    {
                                        PENDING_MODELS.remove(document, this);
                                    }
                                    // Текущее задание к этому моменту должно выйти из WARMUPS.
                                    org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> warm(document));
                                }
                            };
                            synchronized (WARMUPS)
                            {
                                if (running)
                                {
                                    PENDING_MODELS.put(document, listener);
                                    document.addModelListener(listener);
                                }
                            }
                            return org.eclipse.core.runtime.Status.OK_STATUS;
                        }
                        List<Environments> variants = new ArrayList<>();
                        if (request.moduleType() == com._1c.g5.v8.dt.bsl.model.ModuleType.FORM_MODULE
                            || request.moduleType() == com._1c.g5.v8.dt.bsl.model.ModuleType.COMMAND_MODULE)
                        {
                            variants.add(request.environments().intersect(Environments.ALL_CLIENTS));
                            variants.add(request.environments().intersect(Environments.ALL_SERVERS));
                        }
                        else
                            variants.add(request.environments());
                        var services = request.resource().getResourceServiceProvider();
                        var global = services.get(org.eclipse.xtext.scoping.IGlobalScopeProvider.class);
                        var slices = services.get(IIndexSlicePredicateService.class);
                        var information = services.get(com._1c.g5.v8.dt.bsl.resource.BslAdditionalIndexInformationHelper.class);
                        for (Environments environments : variants)
                        {
                            if (environments == null || environments.isEmpty())
                                continue;
                            var filter = new com._1c.g5.v8.dt.bsl.scoping.BslGlobalScopeFilter(
                                environments, false, false, information);
                            java.util.function.Supplier<IScope> scope = () -> global.getScope(request.resource(),
                                McorePackage.Literals.TYPE_DESCRIPTION__TYPES, filter);
                            for (boolean constructor : new boolean[] { false, true })
                            {
                                if (monitor.isCanceled())
                                    throw new org.eclipse.core.runtime.OperationCanceledException();
                                catalog(request.resource(), environments, request.russian(), constructor, scope, slices);
                            }
                        }
                        return org.eclipse.core.runtime.Status.OK_STATUS;
                    }
                    catch (org.eclipse.core.runtime.OperationCanceledException canceled)
                    {
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    }
                    finally
                    {
                        WARM_MONITOR.remove();
                        synchronized (WARMUPS)
                        {
                            WARMUPS.remove(document, this);
                        }
                    }
                }
            };
            WARMUPS.put(document, job);
            job.setSystem(true);
            job.schedule();
        }
    }

    static void install()
    {
        running = ENABLED;
        System.getProperties().put(CALLBACK, (java.util.function.Function<Object[], Object>)BslTypeCatalog::proposals);
        System.getProperties().put(FORM_CALLBACK, (java.util.function.Function<Object[], Object>)BslTypeCatalog::formProposals);
        System.getProperties().put(CONSTRUCTOR_ARGUMENTS,
            (BiFunction<MethodHandle, Object[], Integer>)BslTypeCatalog::deferConstructorArguments);
        System.getProperties().put(CONSTRUCTOR_TIMING, (java.util.function.BiConsumer<Object, String>)(context, timing) ->
        {
            var assist = (org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext)context;
            ContentAssistSessionReloader.logAssistTiming(assist.getDocument(), "constructorNative",
                System.nanoTime(), "offset=" + assist.getOffset() + " " + timing);
        });
        ResourcesPlugin.getWorkspace().addResourceChangeListener(WORKSPACE_LISTENER,
            IResourceChangeEvent.POST_CHANGE | IResourceChangeEvent.PRE_CLOSE | IResourceChangeEvent.PRE_DELETE);
    }

    static void stop()
    {
        synchronized (WARMUPS)
        {
            running = false;
            WARMUPS.values().forEach(org.eclipse.core.runtime.jobs.Job::cancel);
            PENDING_MODELS.forEach(IXtextDocument::removeModelListener);
            PENDING_MODELS.clear();
        }
        System.getProperties().put(CALLBACK, (java.util.function.Function<Object[], Object>)args -> null);
        System.getProperties().put(FORM_CALLBACK, (java.util.function.Function<Object[], Object>)args -> null);
        System.getProperties().remove(CONSTRUCTOR_TIMING);
        System.getProperties().remove(CONSTRUCTOR_ARGUMENTS);
        ResourcesPlugin.getWorkspace().removeResourceChangeListener(WORKSPACE_LISTENER);
        List<ProjectCatalog> catalogs;
        synchronized (PROJECTS)
        {
            catalogs = new ArrayList<>(PROJECTS.values());
            PROJECTS.clear();
        }
        catalogs.forEach(ProjectCatalog::close);
    }

    @SuppressWarnings("unchecked")
    private static int deferConstructorArguments(MethodHandle method, Object[] arguments)
    {
        var positions = (List<LinkedPosition>)arguments[8];
        int first = positions.size();
        int end = tormozit.early.Activator.invokeConstructorArguments(method, arguments, true);
        if (positions.size() == first)
            return end;

        // Сохраняем те же входные данные EDT для выбранной перегрузки. Убираем ссылки
        // на исходные буферы строк и список позиций, чтобы не удерживать их через замыкание.
        Object[] deferred = arguments.clone();
        deferred[5] = null;
        deferred[6] = null;
        deferred[8] = null;
        var choices = new ConstructorArgumentChoices(method, deferred);
        for (int i = first; i < positions.size(); i++)
            positions.set(i, new DeferredConstructorPosition((ProposalPosition)positions.get(i), choices, i - first));
        return end;
    }

    static boolean suppressDeferredConstructorChoices(ProposalPosition position)
    {
        if (!(position instanceof DeferredConstructorPosition deferred))
            return false;
        deferred.suppressed = true;
        return true;
    }

    private static final class ConstructorArgumentChoices
    {
        private MethodHandle method;
        private Object[] arguments;
        private List<LinkedPosition> positions;

        ConstructorArgumentChoices(MethodHandle method, Object[] arguments)
        {
            this.method = method;
            this.arguments = arguments;
        }

        synchronized ICompletionProposal[] forPosition(int index, int shift)
        {
            if (positions == null)
            {
                long started = System.nanoTime();
                var result = new ArrayList<LinkedPosition>();
                Object[] request = arguments.clone();
                request[4] = (Integer)request[4] + shift;
                request[5] = new StringBuilder();
                request[6] = new StringBuilder();
                request[8] = result;
                tormozit.early.Activator.invokeConstructorArguments(method, request, false);
                var context = (org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext)request[9];
                ContentAssistSessionReloader.logAssistTiming(context.getDocument(), "constructorArgumentChoices",
                    System.nanoTime(), "positions=" + result.size() + " elapsedNs=" + (System.nanoTime() - started));
                positions = result;
                arguments = null;
                method = null;
            }
            return ((ProposalPosition)positions.get(index)).getChoices();
        }
    }

    private static final class DeferredConstructorPosition extends ProposalPosition
    {
        private final ConstructorArgumentChoices choices;
        private final int index;
        private final int originalOffset;
        private boolean suppressed;

        DeferredConstructorPosition(ProposalPosition position, ConstructorArgumentChoices choices, int index)
        {
            super(position.getDocument(), position.getOffset(), position.getLength(), position.getSequenceNumber(),
                new ICompletionProposal[0]);
            this.choices = choices;
            this.index = index;
            originalOffset = position.getOffset();
        }

        @Override
        public ICompletionProposal[] getChoices()
        {
            return suppressed ? super.getChoices() : choices.forPosition(index, getOffset() - originalOffset);
        }
    }

    private static Object proposals(Object[] args)
    {
        if (!ENABLED)
            return null;
        try
        {
            Object provider = args[0];
            String name = provider.getClass().getName();
            boolean constructor = name.equals(PROVIDERS + "StringLiteralProposalProviderFuncCtor");
            boolean description = name.equals(PROVIDERS + "StringLiteralProposalProviderTypeDescription");
            if (!constructor && !description && !name.equals(PROVIDERS + "StringLiteralProposalProviderMethodType"))
                return null;
            EObject context = (EObject)args[1];
            if (!(context.eResource() instanceof XtextResource resource) || !(args[2] instanceof String typed))
                return null;
            Environments environments = environments(context);
            if (environments == null)
                return null;
            boolean russian = (Boolean)args[5];
            NameIndex index = catalog(resource, environments, russian, constructor,
                () -> ((IScopeProvider)args[3]).getScope(context, McorePackage.Literals.TYPE_DESCRIPTION__TYPES),
                (IIndexSlicePredicateService)args[4]);
            if (index == null)
                return null;
            String token = typed;
            String before = "";
            if (description)
            {
                String[] parts = typed.split(",");
                if (parts.length == 0)
                    return List.of();
                token = parts[parts.length - 1].trim();
                before = typed.substring(0, typed.lastIndexOf(token));
            }
            int dot = token.lastIndexOf('.');
            String parent = dot >= 0 ? token.substring(0, dot) : "";
            List<NameOption> options = (description ? index.description : index.ordinary)
                .getOrDefault(parent, List.of());
            List<Triple<String, String, IBslStringLiteralProposalImageProvider>> result = new ArrayList<>(options.size());
            for (NameOption option : options)
                result.add(Tuples.create("\"" + before + option.text, option.label,
                    IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER));
            return result;
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    private static NameIndex catalog(XtextResource resource, Environments environments,
        boolean russian, boolean constructor, java.util.function.Supplier<IScope> scope,
        IIndexSlicePredicateService slices)
    {
        ProjectCatalog projectCatalog = projectCatalog(v8Project(resource));
        if (projectCatalog == null)
            return null;
        CatalogState state = projectCatalog.state;
        TypeNameKey key = new TypeNameKey(environments, constructor);
        LanguageCatalog catalog = state.catalogs.computeIfAbsent(key, unused -> new LanguageCatalog());
        int language = russian ? 0 : 1;
        NameIndex index = catalog.languages.get(language);
        if (index == null)
        {
            index = build(scope.get(), slices, russian, constructor);
            // Публикуется только готовый каталог. Строим без замка: другой расчёт может держать AST.
            catalog.languages.compareAndSet(language, null, index);
            index = catalog.languages.get(language);
        }
        return index;
    }

    private static ProjectCatalog projectCatalog(IV8Project v8)
    {
        IProject project = v8 != null ? v8.getProject() : null;
        IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = project != null && models != null ? models.getModel(project) : null;
        if (project == null || model == null || model.isDisposed())
            return null;
        if (v8 instanceof com._1c.g5.v8.dt.core.platform.IDependentProject dependent
            && dependent.getParent() != null)
        {
            IProject parent = dependent.getParent().getProject();
            IBmModel parentModel = parent != null ? models.getModel(parent) : null;
            if (parentModel == null || parentModel.isDisposed())
                return null;
            ProjectCatalog parentCatalog;
            synchronized (PROJECTS)
            {
                parentCatalog = PROJECTS.computeIfAbsent(parent, key -> new ProjectCatalog(key.getName()));
            }
            // Изменение базовой конфигурации должно сбрасывать каталог расширения,
            // даже если сам каталог базового проекта ещё ни разу не запрашивали.
            parentCatalog.watch(parentModel);
        }
        ProjectCatalog projectCatalog;
        synchronized (PROJECTS)
        {
            projectCatalog = PROJECTS.computeIfAbsent(project, key -> new ProjectCatalog(key.getName()));
        }
        projectCatalog.watch(model);
        return projectCatalog;
    }

    private static Object formProposals(Object[] args)
    {
        if (!running || NATIVE_FORM_PROVIDER.get() != null || !BslLiteralValues.formProviderCacheEnabled())
            return null;
        if (!(args[0] instanceof IStringLiteralProposalProviderExtension provider) || !(args[1] instanceof EObject context)
            || !(context.eResource() instanceof XtextResource resource) || !(args[2] instanceof String prefix))
            return null;
        boolean root = prefix.indexOf('.') < 0;
        boolean contextual = contextualFormPath(prefix) || BslLiteralValues.contextualFormArgument(context)
            || prefix.isBlank() && externalFormModule(resource);
        if (contextual && !root)
            return null;
        boolean russian = (Boolean)args[5];
        ScriptVariant language = russian ? ScriptVariant.RUSSIAN : ScriptVariant.ENGLISH;
        IScopeProvider scopes = (IScopeProvider)args[3];
        IIndexSlicePredicateService slices = (IIndexSlicePredicateService)args[4];
        try
        {
            var result = contextual ? null : formCatalog(resource, language,
                () -> projectFormProposals(resource, provider, scopes, slices, language));
            if (!root)
                return result == null ? null : result.catalog().forPrefix(prefix);
            var proposals = result == null ? withoutFormCatalog(() -> provider.computeProposals(
                Tuples.<EObject, List<Expression>, Integer>create(context, List.of(), 0), prefix, scopes, slices, russian))
                : result.catalog().proposals();
            return withExternalFormPrefixes(proposals, russian);
        }
        catch (RuntimeException | LinkageError failure)
        {
            if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                throw failure;
            return null;
        }
    }

    static <T> T withoutFormCatalog(Supplier<T> action)
    {
        if (NATIVE_FORM_PROVIDER.get() != null)
            return action.get();
        NATIVE_FORM_PROVIDER.set(Boolean.TRUE);
        try
        {
            return action.get();
        }
        finally
        {
            NATIVE_FORM_PROVIDER.remove();
        }
    }

    static boolean contextualFormName(String name)
    {
        return CONTEXTUAL_FORM_ROOTS.contains(formRoot(name));
    }

    static boolean contextualFormPath(String value)
    {
        return value.indexOf('.') >= 0 && contextualFormName(value);
    }

    private static List<Triple<String, String, IBslStringLiteralProposalImageProvider>> withExternalFormPrefixes(
        List<Triple<String, String, IBslStringLiteralProposalImageProvider>> proposals, boolean russian)
    {
        var result = new ArrayList<>(proposals);
        for (String root : russian ? List.of("ВнешняяОбработка", "ВнешнийОтчет")
            : List.of("ExternalDataProcessor", "ExternalReport"))
            result.add(Tuples.create("\"" + root + ".", root,
                IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER));
        return result;
    }

    private static String formRoot(String value)
    {
        String name = value.stripLeading();
        if (name.startsWith("\""))
            name = name.substring(1);
        int dot = name.indexOf('.');
        return lower(dot < 0 ? name : name.substring(0, dot));
    }

    private static boolean externalFormModule(XtextResource resource)
    {
        if (BslNodeLookup.rootAst(resource) instanceof Module module)
            for (EObject owner = module.getOwner(); owner != null; owner = owner.eContainer())
                if (owner instanceof ExternalDataProcessor || owner instanceof ExternalReport)
                    return true;
        return false;
    }

    static List<Triple<String, String, IBslStringLiteralProposalImageProvider>> projectFormProposals(XtextResource resource,
        IStringLiteralProposalProviderExtension provider, IScopeProvider scopes, IIndexSlicePredicateService slices,
        ScriptVariant language)
    {
        if (!(BslNodeLookup.rootAst(resource) instanceof Module module))
            return null;
        // У синтетического вызова нет ресурса: вплетение пропустит его в штатный провайдер.
        var call = BslFactory.eINSTANCE.createInvocation();
        var method = BslFactory.eINSTANCE.createStaticFeatureAccess();
        boolean russian = language == ScriptVariant.RUSSIAN;
        method.setName(russian ? "ПолучитьФорму" : "GetForm");
        call.setMethodAccess(method);
        var argument = BslFactory.eINSTANCE.createStringLiteral();
        argument.getLines().add("\"\"");
        call.getParams().add(argument);
        var context = Tuples.<EObject, List<Expression>, Integer>create(call, call.getParams(), 0);
        return provider.computeProposals(context, "", (ignored, reference) -> scopes.getScope(module, reference), slices, russian);
    }

    static FormCatalogAccess formCatalog(XtextResource resource, ScriptVariant language,
        Supplier<List<Triple<String, String, IBslStringLiteralProposalImageProvider>>> proposals)
    {
        ProjectCatalog project = projectCatalog(v8Project(resource));
        if (project == null)
            return null;
        CatalogState state = project.state;
        FormCatalogAccess result = state.formCatalog(proposals, language);
        return project.state == state ? result : null;
    }

    record FormCatalogAccess(FormCatalog catalog, boolean built) {}

    record FormCatalog(List<Triple<String, String, IBslStringLiteralProposalImageProvider>> proposals,
        Set<String> names, List<List<Triple<String, String, IBslStringLiteralProposalImageProvider>>> byDepth)
    {
        boolean contains(String name)
        {
            return names.contains(lower(name));
        }

        List<Triple<String, String, IBslStringLiteralProposalImageProvider>> forPrefix(String prefix)
        {
            int dots = (int)prefix.chars().filter(character -> character == '.').count();
            if (dots == 0)
                return proposals;
            return dots <= byDepth.size() ? byDepth.get(dots - 1) : List.of();
        }
    }

    private static FormCatalog buildFormCatalog(List<Triple<String, String, IBslStringLiteralProposalImageProvider>> proposals)
    {
        Set<String> names = new HashSet<>();
        List<Triple<String, String, IBslStringLiteralProposalImageProvider>> projectProposals = new ArrayList<>();
        List<List<Triple<String, String, IBslStringLiteralProposalImageProvider>>> byDepth = new ArrayList<>();
        for (var entry : proposals)
        {
            String proposal = entry.getFirst();
            if (proposal != null && contextualFormName(proposal))
                continue;
            projectProposals.add(entry);
            if (proposal == null)
                continue;
            String name = proposal.startsWith("\"") ? proposal.substring(1).trim() : proposal.trim();
            if (!name.isEmpty())
                names.add(lower(name));
            int dots = (int)name.chars().filter(character -> character == '.').count();
            for (int i = 0; i < dots; i++)
            {
                if (byDepth.size() == i)
                    byDepth.add(new ArrayList<>());
                byDepth.get(i).add(entry);
            }
        }
        return new FormCatalog(List.copyOf(projectProposals), Set.copyOf(names), byDepth.stream().map(List::copyOf).toList());
    }

    private static Environments environments(EObject context)
    {
        Method method = EcoreUtil2.getContainerOfType(context, Method.class);
        Module module = EcoreUtil2.getContainerOfType(context, Module.class);
        return method != null ? method.environments() : module != null ? module.environments() : null;
    }

    private static NameIndex build(IScope scope, IIndexSlicePredicateService slices,
        boolean russian, boolean constructor)
    {
        var filter = slices.getPredicate(russian ? "indexSliceScriptRu" : "indexSliceScriptIntnl");
        Map<String, Map<String, NameOption>> ordinary = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Map<String, NameOption>> description = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (IEObjectDescription item : ((ISlicedScope)scope).getAllElements(List.of(filter)))
        {
            if (Thread.currentThread().isInterrupted()
                || (WARM_MONITOR.get() != null && WARM_MONITOR.get().isCanceled()))
                throw new org.eclipse.core.runtime.OperationCanceledException();
            boolean plainType = item.getEClass() == McorePackage.Literals.TYPE;
            if (item.getUserData("MetaType") != null || item.getEClass() == McorePackage.Literals.TYPE_SET)
                continue;
            if (constructor && (!plainType || !((Type)item.getEObjectOrProxy()).isCreatedByNewOperator()))
                continue;
            QualifiedName name = item.getQualifiedName();
            String parent = "";
            for (int segment = 0; segment < name.getSegmentCount(); segment++)
            {
                String label = name.getSegment(segment);
                String text = parent.isEmpty() ? label : parent + "." + label;
                NameOption option = new NameOption(text, label);
                description.computeIfAbsent(parent, unused -> new LinkedHashMap<>())
                    .putIfAbsent(lower(text), option);
                if (plainType)
                    ordinary.computeIfAbsent(parent, unused -> new LinkedHashMap<>())
                        .putIfAbsent(lower(text), option);
                parent = text;
            }
        }
        return new NameIndex(freeze(ordinary), freeze(description));
    }

    private static Map<String, List<NameOption>> freeze(Map<String, Map<String, NameOption>> source)
    {
        Map<String, List<NameOption>> result = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        source.forEach((parent, options) -> result.put(parent, List.copyOf(options.values())));
        return Collections.unmodifiableMap(result);
    }

    private static void invalidateProjects(String reason)
    {
        List<ProjectCatalog> catalogs;
        synchronized (PROJECTS)
        {
            catalogs = new ArrayList<>(PROJECTS.values());
        }
        // Зависимые проекты и расширения тоже могут использовать типы изменённой конфигурации.
        catalogs.forEach(catalog -> catalog.invalidate(reason));
    }

    private static void workspaceChanged(IResourceChangeEvent event)
    {
        if (event.getType() != IResourceChangeEvent.POST_CHANGE)
        {
            if (event.getResource() instanceof IProject project)
            {
                ProjectCatalog removed = PROJECTS.remove(project);
                if (removed != null)
                    removed.close();
                invalidateProjects("projectClosed:" + project.getName());
            }
            return;
        }
        if (event.getDelta() == null)
            return;
        for (var delta : event.getDelta().getAffectedChildren())
            if (delta.getResource() instanceof IProject project
                && (delta.findMember(new org.eclipse.core.runtime.Path(".settings")) != null
                    || delta.findMember(new org.eclipse.core.runtime.Path(".project")) != null
                    || (delta.getFlags() & org.eclipse.core.resources.IResourceDelta.OPEN) != 0))
            {
                invalidateProjects("projectSettings:" + project.getName());
            }
    }

    private static record TypeNameKey(Environments environments, boolean constructor)
    {
    }

    private static record NameOption(String text, String label)
    {
    }

    private static record NameIndex(Map<String, List<NameOption>> ordinary,
        Map<String, List<NameOption>> description)
    {
    }

    private static final class LanguageCatalog
    {
        final java.util.concurrent.atomic.AtomicReferenceArray<NameIndex> languages =
            new java.util.concurrent.atomic.AtomicReferenceArray<>(2);
    }

    private static final class CatalogState
    {
        final long generation;
        final Map<TypeNameKey, LanguageCatalog> catalogs = new ConcurrentHashMap<>();
        private final AtomicReferenceArray<FormCatalog> forms = new AtomicReferenceArray<>(ScriptVariant.values().length);

        CatalogState(long generation)
        {
            this.generation = generation;
        }

        FormCatalogAccess formCatalog(Supplier<List<Triple<String, String, IBslStringLiteralProposalImageProvider>>> proposals,
            ScriptVariant language)
        {
            int index = language.ordinal();
            FormCatalog catalog = forms.get(index);
            boolean built = false;
            if (catalog == null)
            {
                synchronized (this)
                {
                    catalog = forms.get(index);
                    if (catalog == null)
                    {
                        var supplied = proposals.get();
                        if (supplied == null)
                            return null;
                        catalog = buildFormCatalog(supplied);
                        forms.set(index, catalog);
                        built = true;
                    }
                }
            }
            return new FormCatalogAccess(catalog, built);
        }
    }

    private static final class ProjectCatalog
    {
        final String projectName;
        volatile CatalogState state = new CatalogState(0);
        private java.lang.ref.WeakReference<IBmModel> model = new java.lang.ref.WeakReference<>(null);
        private final IBmSyncEventListener listener = this::metadataChanged;

        ProjectCatalog(String projectName)
        {
            this.projectName = projectName;
        }

        synchronized void watch(IBmModel current)
        {
            if (model.get() == current)
                return;
            close();
            current.addSyncEventListener(listener);
            model = new java.lang.ref.WeakReference<>(current);
            invalidate("modelChanged");
        }

        synchronized void close()
        {
            IBmModel previous = model.get();
            if (previous != null && !previous.isDisposed())
                previous.removeSyncEventListener(listener);
            model.clear();
            invalidate("close");
        }

        void invalidate(String reason)
        {
            // Новый объект состояния: расчёт, начавшийся до события, не заполнит новый каталог.
            CatalogState previous = state;
            state = new CatalogState(previous.generation + 1);
        }

        private static boolean metadata(Object object)
        {
            return object instanceof EObject node
                && node.eClass().getEPackage() == com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage.eINSTANCE;
        }

        private void metadataChanged(BmEvent event)
        {
            try
            {
                onMetadataChanged(event);
            }
            catch (RuntimeException | LinkageError failure)
            {
                metadataInvalidated("listenerFailure");
            }
        }

        private void metadataInvalidated(String reason)
        {
            invalidateProjects("metadata:" + projectName + ":" + reason);
        }

        private void onMetadataChanged(BmEvent event)
        {
            if (event.getChangeEvents() != null)
                for (var change : event.getChangeEvents().values())
                    if (metadata(change.getObject()))
                    {
                        metadataInvalidated(change.isFqnChanged() ? "rename:" + change.getOldFqn() : "metadataChange");
                        return;
                    }
            var association = event.getAssociationEvent();
            if (association == null)
                return;
            if (association.getAssociated() != null)
                for (Object object : association.getAssociated())
                    if (metadata(object))
                    {
                        metadataInvalidated("metadataAdded");
                        return;
                    }
            if (association.getDeassociated() != null)
                for (Object object : association.getDeassociated())
                    if (metadata(object))
                    {
                        metadataInvalidated("metadataRemoved");
                        return;
                    }
            // При удалении BM может передать только идентификаторы уже отсоединённых объектов.
            if (association.isDeassociated()
                && (association.getDeassociated() == null || association.getDeassociated().isEmpty()))
                metadataInvalidated("removedIds");
        }
    }
    private static String lower(String value)
    {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT);
    }

    private static IV8Project v8Project(XtextResource resource)
    {
        var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        return projects != null && resource != null ? projects.getProject(resource.getURI()) : null;
    }
}


