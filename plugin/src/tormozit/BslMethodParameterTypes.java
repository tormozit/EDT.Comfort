package tormozit;

import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com.e1c.g5.dt.core.api.naming.INamingService;
import com.e1c.g5.dt.core.api.platform.BmOperationContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.IQualifiedNameConverter;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScopeProvider;

/** Типы параметров из актуального комментария для подсказок и проверок вызова. */
public final class BslMethodParameterTypes
{
    private BslMethodParameterTypes() {}

    record IndexedSignature(int minimum, int maximum, boolean oldFormat, String platformVersion,
        Map<Integer, List<String>> inputs, List<String> result) {}

    record IndexedDeclaration(IndexedSignature types, Map<URI, String> dependencies) {}

    /** Материализует только платформенные типы из готовой входной сигнатуры. */
    public static final class IndexedTypes
    {
        private final URI module;
        private final boolean oldFormat;
        private final Version version;
        private final IEObjectProvider provider;
        private final SavedBslInputChecks.EditorPass editorPass;

        public IndexedTypes(XtextResource resource)
        {
            module = resource.getURI();
            oldFormat = oldCommentFormat(resource);
            version = runtimeVersion(resource.getContents().get(0), resource);
            provider = typeProvider(version);
            editorPass = SavedBslInputChecks.editorPass();
        }

        public boolean accepts(URI source)
        {
            return ForeignModuleModel.isBslResource(source) && source.hasFragment()
                && ForeignModuleModel.isBslResource(module) && !module.equals(source.trimFragment())
                && module.segment(1).equals(source.segment(1));
        }

        public record InputLookup(String status, int parameter, List<List<TypeItem>> types) {}

        public InputLookup inputs(URI source, String name, int count)
        {
            if (editorPass == null)
                return indexedInputs(source, name, count);
            return editorPass.inputs(source, name, count, () -> indexedInputs(source, name, count));
        }

        private InputLookup indexedInputs(URI source, String name, int count)
        {
            IndexedSignature signature = BslLiteralValues.indexedMethodTypes(source, name);
            if (signature == null)
                return new InputLookup("missing-signature", 0, null);
            if (signature.oldFormat() != oldFormat)
                return new InputLookup("comment-format", 0, null);
            if (!version.toString().equals(signature.platformVersion()))
                return new InputLookup("platform-version", 0, null);
            if (count < signature.minimum() || count > signature.maximum())
                return new InputLookup("arity", 0, null);
            List<List<TypeItem>> result = new ArrayList<>(count);
            for (int i = 0; i < count; i++)
            {
                List<String> names = signature.inputs().get(i);
                if (names == null)
                    return new InputLookup("missing-parameter-type", i + 1, null);
                List<TypeItem> types = materializeInputNames(names, provider);
                if (types == null)
                    return new InputLookup("unresolved-type", i + 1, null);
                result.add(types);
            }
            return new InputLookup("hit", 0, result);
        }
    }

    static Map<Method, IndexedDeclaration> indexSignatures(Module module, XtextResource resource,
        java.util.function.BooleanSupplier canceled)
    {
        var result = new IdentityHashMap<Method, IndexedDeclaration>();
        LightLinks links = new LightLinks(new CheckComments());
        CommentEnvironment environment = CommentEnvironment.read(resource);
        Version version = runtimeVersion(module, resource);
        IEObjectProvider provider = typeProvider(version);
        Map<URI, List<String>> returns = preparedReturnNames(module);
        for (Method method : module.allMethods())
        {
            if (canceled.getAsBoolean())
                break;
            if (!method.isExport() || method.eIsProxy())
                continue;
            MethodComment description = new MethodComment(method, resource, environment);
            result.put(method, description.signature(version, provider,
                returns.getOrDefault(EcoreUtil.getURI(method), List.of()), links));
        }
        return result;
    }

    private static Map<URI, List<String>> preparedReturnNames(Module module)
    {
        Map<URI, List<String>> returns = new java.util.HashMap<>();
        if (module.getContextDef() != null)
            for (var method : module.getContextDef().getMethods())
                if (method instanceof BslContextDefMethod exported && exported.isRetVal()
                    && exported.getSourceUri() != null)
                    returns.put(exported.getSourceUri(), method.getRetValType().stream()
                        .map(McoreUtil::getTypeName).filter(java.util.Objects::nonNull).distinct().toList());
        return returns;
    }

    private static Version runtimeVersion(EObject context, XtextResource resource)
    {
        IRuntimeVersionSupport support = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
        return support.getRuntimeVersionOrDefault(context, Version.LATEST);
    }

    static List<TypeItem> materializeSavedInputNames(Method method, XtextResource resource, List<String> names)
    {
        return materializeInputNames(names, typeProvider(runtimeVersion(method, resource)));
    }

    private static List<TypeItem> materializeInputNames(List<String> names, IEObjectProvider provider)
    {
        List<TypeItem> types = new ArrayList<>(names.size());
        for (String name : names)
        {
            List<TypeItem> found = BslUtil.getTypeByName(name, provider);
            if (found.size() != 1)
                return null;
            types.add(found.get(0));
        }
        return types;
    }

    private static IEObjectProvider typeProvider(Version version)
    {
        return IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
    }

    /** Читает точный фрагмент готовой модели того же проекта для проверки аргументов. */
    public static Method peekPreparedSourceMethod(URI source, URI caller, String name)
    {
        if (!ForeignModuleModel.isBslResource(source) || !source.hasFragment()
            || caller == null || !caller.isPlatformResource()
            || !source.segment(1).equals(caller.segment(1)) || name == null)
            return null;

        URI module = source.trimFragment();
        var file = ForeignModuleModel.fileOf(module);
        XtextResource cached = file != null ? Activator.peekCachedDiskBslModule(module, file) : null;
        if (cached != null && cached.getEObject(source.fragment()) instanceof Method method
            && !method.eIsProxy() && method.eResource() == cached && name.equalsIgnoreCase(method.getName()))
            return method;
        return null;
    }

    /** Возвращает null, если описание параметра или контекст его вычисления отсутствуют. */
    public static List<TypeItem> fromComment(Method method, FormalParam parameter)
    {
        return fromComment(method, parameter, method);
    }

    /** Штатная подсказка передаёт место использования параметра в расчёт секций его типа. */
    static List<TypeItem> fromComment(Method method, FormalParam parameter, EObject use)
    {
        try
        {
            if (method.eResource() instanceof XtextResource resource)
                return new MethodComment(method, resource, CommentEnvironment.read(resource)).types(parameter, use);
        }
        catch (RuntimeException error)
        {
            // Контекст недоступен: вызывающий код использует прежний путь расчёта типов.
        }
        return null;
    }

    /** Разбирает комментарий один раз на метод за проход проверки модуля. */
    public static final class CheckComments
    {
        private final Map<Method, MethodComment> methods = new IdentityHashMap<>();
        private final Map<XtextResource, CommentEnvironment> environments = new IdentityHashMap<>();
        private final Map<Module, Map<URI, List<String>>> preparedReturns = new IdentityHashMap<>();
        private long setupNanos;
        private long parseNanos;
        private long computeNanos;
        private int parses;
        private int computations;

        public List<TypeItem> types(Method method, FormalParam parameter)
        {
            if (!(method.eResource() instanceof XtextResource resource))
                return null;
            try
            {
                List<TypeItem> saved = SavedBslInputChecks.documentedTypes(method, parameter);
                if (saved != null)
                    return saved;
                MethodComment source;
                long started = System.nanoTime();
                try
                {
                    source = methodComment(method, resource);
                }
                finally
                {
                    setupNanos += System.nanoTime() - started;
                }
                if (source.comment == null)
                {
                    started = System.nanoTime();
                    try
                    {
                        source.parse();
                    }
                    finally
                    {
                        parseNanos += System.nanoTime() - started;
                        parses++;
                    }
                }
                List<TypeSection> sections = source.sections(parameter);
                if (sections == null)
                    return null;
                started = System.nanoTime();
                try
                {
                    return source.compute(sections, method);
                }
                finally
                {
                    computeNanos += System.nanoTime() - started;
                    computations++;
                }
            }
            catch (RuntimeException error)
            {
                // Неподготовленная модель оставляет параметр без вычисленного описания.
                return null;
            }
        }

        private final LightLinks indexLinks = new LightLinks(this);

        private MethodComment methodComment(Method method, XtextResource resource)
        {
            return methods.computeIfAbsent(method, unused -> new MethodComment(method, resource,
                environments.computeIfAbsent(resource, CommentEnvironment::read)));
        }

        IndexedDeclaration indexedSignature(Method method, XtextResource resource)
        {
            MethodComment source = methodComment(method, resource);
            Version version = runtimeVersion(method, resource);
            Module module = org.eclipse.xtext.EcoreUtil2.getContainerOfType(method, Module.class);
            List<String> result = module != null && method instanceof com._1c.g5.v8.dt.bsl.model.Function
                ? preparedReturns.computeIfAbsent(module, BslMethodParameterTypes::preparedReturnNames)
                    .getOrDefault(EcoreUtil.getURI(method), List.of())
                : List.of();
            return source.signature(version, typeProvider(version), result, indexLinks);
        }

        public String timings()
        {
            return " parameterCommentParseUs=" + parseNanos / 1_000 + " parameterCommentParses=" + parses
                + " parameterCommentComputeUs=" + computeNanos / 1_000 + " parameterCommentComputations=" + computations
                + " parameterCommentSetupUs=" + setupNanos / 1_000;
        }
    }

    private static boolean oldCommentFormat(XtextResource resource)
    {
        var services = resource.getResourceServiceProvider();
        var project = services.get(IV8ProjectManager.class).getProject(resource.getURI());
        return project == null || project.getProject() == null
            || services.get(IBslPreferences.class).getDocumentCommentProperties(project.getProject()).oldCommentFormat();
    }

    private record CommentEnvironment(BslMultiLineCommentDocumentationProvider comments, IV8ProjectManager projects,
        boolean oldFormat)
    {
        static CommentEnvironment read(XtextResource resource)
        {
            var services = resource.getResourceServiceProvider();
            var comments = services.get(BslMultiLineCommentDocumentationProvider.class);
            var projects = services.get(IV8ProjectManager.class);
            return new CommentEnvironment(comments, projects, oldCommentFormat(resource));
        }
    }

    private static final class MethodComment
    {
        private final Method method;
        private final XtextResource resource;
        private final BslMultiLineCommentDocumentationProvider comments;
        private final IV8ProjectManager projects;
        private final boolean oldFormat;
        private BslDocumentationComment comment;

        MethodComment(Method method, XtextResource resource, CommentEnvironment environment)
        {
            this.method = method;
            this.resource = resource;
            comments = environment.comments();
            projects = environment.projects();
            oldFormat = environment.oldFormat();
        }

        void parse()
        {
            // Именно эта перегрузка используется в штатной подсказке параметров.
            comment = BslCommentUtils.parseTemplateComment(comments.getCommentLines(method), method, oldFormat);
        }

        List<TypeSection> sections(FormalParam parameter)
        {
            var field = comment.getParametersSection() != null
                ? comment.getParametersSection().getParameterByName(parameter.getName()) : null;
            return field != null ? field.getTypeSections() : null;
        }

        private org.eclipse.xtext.scoping.IScope typeScope;
        private IQualifiedNameConverter nameConverter;

        IndexedDeclaration signature(Version version, IEObjectProvider provider, List<String> result, LightLinks links)
        {
            var parameters = method.getFormalParams();
            int minimum = 0;
            Map<Integer, List<String>> inputs = new HashMap<>();
            Map<URI, String> dependencies = new HashMap<>();
            if (!parameters.isEmpty() && comment == null)
                parse();
            for (int index = 0; index < parameters.size(); index++)
            {
                FormalParam parameter = parameters.get(index);
                if (parameter.getDefaultValue() == null)
                    minimum = index + 1;
                var light = lightTypes(parameter, provider, links);
                if (light != null && LightLinks.addDependencies(dependencies, light.dependencies()))
                    inputs.put(index, light.names());
            }
            var types = new IndexedSignature(minimum, parameters.size(), oldFormat, version.toString(), Map.copyOf(inputs), result);
            return new IndexedDeclaration(types, Map.copyOf(dependencies));
        }

        /** Берёт идентичность базового типа из того же scope, что и EDT. */
        LightParameter lightTypes(FormalParam parameter, IEObjectProvider provider, LightLinks links)
        {
            var fields = comment.getParametersSection();
            var field = fields != null ? fields.getParameterByName(parameter.getName()) : null;
            if (field == null)
                return LightParameter.UNDOCUMENTED;
            List<TypeSection> sections = field.getTypeSections();
            if (sections.isEmpty())
            {
                var names = new java.util.LinkedHashSet<String>();
                Map<URI, String> dependencies = new HashMap<>();
                for (var part : field.getDescription().getParts())
                    if (part instanceof LinkPart link)
                    {
                        LightParameter linked = links.resolve(this, link, provider);
                        if (linked == null || !LightLinks.addDependencies(dependencies, linked.dependencies()))
                            return null;
                        names.addAll(linked.names());
                    }
                return names.isEmpty() ? null : new LightParameter(List.copyOf(names), Map.copyOf(dependencies));
            }
            if (typeScope == null)
            {
                var services = resource.getResourceServiceProvider();
                typeScope = services.get(IScopeProvider.class).getScope(method, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
                nameConverter = services.get(IQualifiedNameConverter.class);
            }
            var names = new java.util.LinkedHashSet<String>();
            Map<URI, String> dependencies = new HashMap<>();
            for (TypeSection section : sections)
            {
                if (section.getTypeDefinitions().isEmpty())
                    return null;
                for (var definition : section.getTypeDefinitions())
                {
                    if (!definition.getContainTypes().isEmpty() || definition.getLinkToExtensionFields() != null)
                        return null;
                    if (definition instanceof TypeSection.LinkContainsTypeDefinition reference)
                    {
                        if (!definition.getFieldDefinitionExtension().isEmpty())
                            return null;
                        var linked = links.resolve(this, reference.getLink(), provider);
                        if (linked == null || !LightLinks.addDependencies(dependencies, linked.dependencies()))
                            return null;
                        names.addAll(linked.names());
                        continue;
                    }
                    String declared = definition.getTypeName();
                    if (declared == null || declared.isBlank())
                        return null;
                    var entry = typeScope.getSingleElement(nameConverter.toQualifiedName(declared));
                    if (entry == null || !(entry.getEObjectOrProxy() instanceof TypeItem item))
                        return null;
                    String name = McoreUtil.getTypeName(item);
                    if (name == null || !definition.getFieldDefinitionExtension().isEmpty()
                        && !"Structure".equals(name) && !"FixedStructure".equals(name))
                        return null;
                    List<TypeItem> platform = BslUtil.getTypeByName(name, provider);
                    if (platform.size() != 1
                        || !entry.getEObjectURI().equals(EcoreUtil.getURI(platform.get(0))))
                        return null;
                    names.add(name);
                }
            }
            return new LightParameter(List.copyOf(names), Map.copyOf(dependencies));
        }

        List<TypeItem> types(FormalParam parameter, EObject use)
        {
            parse();
            List<TypeSection> sections = sections(parameter);
            return sections == null ? null : compute(sections, use);
        }

        List<TypeItem> compute(List<TypeSection> sections, EObject use)
        {
            var services = resource.getResourceServiceProvider();
            var scopeProvider = services.get(IScopeProvider.class);
            var scope = scopeProvider.getScope(method, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            var converter = services.get(IQualifiedNameConverter.class);
            return inCommentContext(context ->
            {
                List<TypeItem> result = new ArrayList<>();
                for (TypeSection section : sections)
                    result.addAll(comment.computeTypeSectionTypes(section, scope, scopeProvider,
                        converter, comments, projects, oldFormat, use, context));
                return result;
            });
        }

        EObject resolveLink(LinkPart link)
        {
            var scopeProvider = resource.getResourceServiceProvider().get(IScopeProvider.class);
            return inCommentContext(context -> BslCommentUtils.getObjectByLinkPart(link, scopeProvider, method, projects, context));
        }

        private <T> T inCommentContext(Function<BmOperationContext, T> operation)
        {
            var services = resource.getResourceServiceProvider();
            var models = services.get(IBmModelManager.class);
            var naming = services.get(INamingService.class);
            var model = models.getModel(resource.getURI());
            if (model == null)
                return null;
            var task = new AbstractBmTask<T>("comfort.expectedParameterTypes") //$NON-NLS-1$
            {
                @Override
                public T execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    return operation.apply(new BmOperationContext(naming, models, transaction));
                }
            };
            if (Global.invoke(model.getEngine(), "getCurrentTransaction") //$NON-NLS-1$
                instanceof IBmTransaction currentTransaction)
                return task.execute(currentTransaction, null);
            return model.executeReadonlyTask(task, true);
        }
    }

    private record LightParameter(List<String> names, Map<URI, String> dependencies)
    {
        private static final LightParameter UNDOCUMENTED = new LightParameter(List.of(), Map.of());
    }

    /** Разрешает ссылки штатным scope EDT и обходит только объявления типов параметров. */
    private static final class LightLinks
    {
        private final CheckComments comments;
        private final Set<URI> active = new HashSet<>();
        private final Map<IEObjectProvider, Map<URI, LightParameter>> completed = new IdentityHashMap<>();
        private final Map<URI, Method> linkedMethods = new HashMap<>();
        private final Map<XtextResource, Optional<String>> versions = new IdentityHashMap<>();

        LightLinks(CheckComments comments)
        {
            this.comments = comments;
        }

        LightParameter resolve(MethodComment origin, LinkPart link, IEObjectProvider provider)
        {
            long started = System.nanoTime();
            URI uri = null;
            String status = "unresolved";
            try
            {
                EObject target = link != null ? origin.resolveLink(link) : null;
                FormalParam parameter = targetParameter(target, origin.method);
                if (parameter == null || !(parameter.eContainer() instanceof Method owner)
                    || !(owner.eResource() instanceof XtextResource resource)
                    || !ForeignModuleModel.isBslResource(resource.getURI()))
                    return null;
                uri = EcoreUtil.getURI(parameter);
                var version = versions.computeIfAbsent(resource,
                    model -> Optional.ofNullable(BslLiteralValues.confirmedSignatureVersion(model)));
                if (version.isEmpty())
                {
                    status = "unconfirmed-source";
                    return null;
                }
                var readyTypes = completed.computeIfAbsent(provider, unused -> new HashMap<>());
                LightParameter ready = readyTypes.get(uri);
                if (ready != null && version.get().equals(ready.dependencies().get(resource.getURI())))
                {
                    status = "reused";
                    return ready;
                }
                if (!active.add(uri))
                {
                    status = "cycle";
                    return null;
                }
                try
                {
                    var description = comments.methodComment(owner, resource);
                    if (description.comment == null)
                        description.parse();
                    LightParameter light = description.lightTypes(parameter, provider, this);
                    if (light == null || light.names().isEmpty())
                    {
                        status = "unsupported-type";
                        return null;
                    }
                    Map<URI, String> dependencies = new HashMap<>(light.dependencies());
                    if (!addDependencies(dependencies, Map.of(resource.getURI(), version.get())))
                    {
                        status = "conflicting-versions";
                        return null;
                    }
                    var result = new LightParameter(light.names(), Map.copyOf(dependencies));
                    readyTypes.put(uri, result);
                    status = "resolved";
                    return result;
                }
                finally
                {
                    active.remove(uri);
                }
            }
            finally
            {
                Global.tempLog("bsl-export-parameter-links", "method=" + EcoreUtil.getURI(origin.method)
                    + " link=" + (link != null ? link.getLinkText() : null) + " target=" + uri
                    + " status=" + status + " us=" + (System.nanoTime() - started) / 1_000);
            }
        }

        private FormalParam targetParameter(EObject target, Method origin)
        {
            if (target instanceof FormalParam parameter && !parameter.eIsProxy())
                return parameter;
            if (!(target instanceof com._1c.g5.v8.dt.mcore.Parameter parameter)
                || !(EcoreUtil2.getContainerOfType(parameter, com._1c.g5.v8.dt.mcore.Method.class)
                    instanceof BslContextDefMethod exported))
                return null;
            URI source = exported.getSourceUri();
            if (source == null)
                return null;
            if (source.isRelative())
            {
                if (exported.eResource() == null)
                    return null;
                source = source.resolve(exported.eResource().getURI());
            }
            Method owner = linkedMethods.computeIfAbsent(source, uri ->
            {
                Method prepared = peekPreparedSourceMethod(uri, origin.eResource().getURI(), exported.getName());
                if (prepared != null)
                    return prepared;
                EObject proxy = EcoreFactory.eINSTANCE.createEObject();
                ((InternalEObject)proxy).eSetProxyURI(uri);
                return EcoreUtil.resolve(proxy, origin) instanceof Method resolved && !resolved.eIsProxy()
                    ? resolved : null;
            });
            if (owner == null)
                return null;
            for (FormalParam candidate : owner.getFormalParams())
                if (candidate.getName() != null && candidate.getName().equalsIgnoreCase(parameter.getName()))
                    return candidate;
            return null;
        }

        static boolean addDependencies(Map<URI, String> current, Map<URI, String> added)
        {
            for (var entry : added.entrySet())
            {
                String existing = current.get(entry.getKey());
                if (existing != null && !existing.equals(entry.getValue()))
                    return false;
            }
            current.putAll(added);
            return true;
        }
    }

    /** Из {@link BslDocCommentTypeMerge#installWeavingHook()}: после колбэков раннего бандла. */
    public static void installReturnTypesMemo()
    {
        ReturnTypesMemo.install();
    }

    /** Ключ, прочитанный из множества посещённых без добавления ({@code skipVisitedLinkTarget}). */
    public static void recordConsulted(String key)
    {
        ReturnTypesMemo.consulted(key);
    }

    /**
     * Типы возврата цели «см. Функция» на время одной проверки {@code BslValueTypeCheck} модуля.
     * Штатный {@code BslDocumentationComment.computeReturnTypes} считает их заново для каждого поля,
     * ссылающегося на функцию: на большом модуле это почти всё время {@link #fromComment}.
     *
     * <p>Результат зависит от множества посещённых только через его ключи: штатный код их добавляет
     * ({@code Set.add}), а {@code skipVisitedLinkTarget} проверяет. Поэтому функция считается один раз
     * с пустым множеством, и запоминаются типы, добавленные ключи и все затронутые ключи. Запомненное
     * отдаётся, только если ни один затронутый ключ не входит в текущее множество: тогда штатный обход
     * прошёл бы тот же путь и добавил те же ключи. Иначе — штатный расчёт. Свободные объекты типов
     * (вне ресурса) отдаются копиями, как штатный расчёт создаёт их заново.
     *
     * <p>Область — вызов {@code ICheck.check} этой проверки (колбэки {@code tormozit.checkDuration.begin/end}
     * раннего бандла) либо один корневой {@code computeReturnTypes} с пустым множеством посещённых.
     * Во втором случае результаты не переживают даже один расчёт комментария: соседние шаги
     * установки системы типов могут изменить модель.
     */
    private static final class ReturnTypesMemo
    {
        private static final String CALLBACK = "tormozit.formData.returnMemo"; //$NON-NLS-1$
        private static final String CHECK_DURATION = "tormozit.checkDuration"; //$NON-NLS-1$
        private static final String CHECK = "tormozit.checks.BslValueTypeCheck"; //$NON-NLS-1$
        private static final java.util.concurrent.atomic.AtomicBoolean INSTALLED =
            new java.util.concurrent.atomic.AtomicBoolean();
        private static final ThreadLocal<Scope> SCOPE = new ThreadLocal<>();
        private static volatile java.lang.reflect.Method compute;

        private static final class Scope
        {
            int depth;
            Object[] rootCall;
            long requests;
            long hits;
            long computed;
            long conflicts;
            long recursiveFallbacks;
            final java.util.Map<String, Entry> memo = new java.util.HashMap<>();
            final java.util.Set<String> computing = new java.util.HashSet<>();
            /** Множество, с которым идёт корневой вызов свежего расчёта: его пропускаем к штатному. */
            java.util.Set<?> bypass;
            /** Затронутые ключи идущих свежих расчётов, от внешнего к внутреннему. */
            final java.util.ArrayDeque<java.util.Set<String>> touched = new java.util.ArrayDeque<>();
        }

        private record Item(Object value, boolean free) {}

        private record Entry(List<Item> types, java.util.Set<String> added, java.util.Set<String> touched) {}

        static void install()
        {
            if (!INSTALLED.compareAndSet(false, true))
                return;
            System.getProperties().put(CALLBACK,
                (java.util.function.Function<Object[], Object>) ReturnTypesMemo::apply);
            chain(".begin", true); //$NON-NLS-1$
            chain(".end", false); //$NON-NLS-1$
        }

        @SuppressWarnings("unchecked")
        private static boolean chain(String suffix, boolean begin)
        {
            if (!(System.getProperties().get(CHECK_DURATION + suffix)
                instanceof java.util.function.Consumer<?> previous))
                return false;
            java.util.function.Consumer<Object> stock = (java.util.function.Consumer<Object>) previous;
            System.getProperties().put(CHECK_DURATION + suffix, (java.util.function.Consumer<Object>) check -> {
                if (begin)
                    enter(check);
                try
                {
                    stock.accept(check);
                }
                finally
                {
                    if (!begin)
                        exit(check);
                }
            });
            return true;
        }

        private static boolean isScopeCheck(Object check)
        {
            return check != null && CHECK.equals(check.getClass().getName());
        }

        private static void enter(Object check)
        {
            if (!isScopeCheck(check))
                return;
            Scope scope = SCOPE.get();
            if (scope == null)
                SCOPE.set(scope = new Scope());
            scope.depth++;
        }

        private static void exit(Object check)
        {
            Scope scope = isScopeCheck(check) ? SCOPE.get() : null;
            if (scope != null && --scope.depth <= 0)
                SCOPE.remove();
        }

        static void consulted(String key)
        {
            Scope scope = SCOPE.get();
            if (scope != null && key != null)
                for (java.util.Set<String> touched : scope.touched)
                    touched.add(key);
        }

        /** [comment, scope, scopeProvider, converter, docs, projects, oldFormat, context, visited, ctx]. */
        @SuppressWarnings("unchecked")
        private static Object apply(Object[] args)
        {
            if (args == null || args.length != 10
                || !(args[8] instanceof java.util.Set<?> visited))
                return null;
            Scope scope = SCOPE.get();
            if (scope == null)
            {
                // Публичный computeReturnTypes EDT начинает обход с пустого HashSet
                // (BslDocumentationComment.javap-c.txt). Вложенные вызовы используют
                // тот же существующий алгоритм memo; за границы корневого вызова он не выходит.
                if (!visited.isEmpty())
                    return null;
                Scope root = new Scope();
                root.depth = 1;
                root.rootCall = args;
                SCOPE.set(root);
                try
                {
                    return apply(args);
                }
                finally
                {
                    SCOPE.remove();
                }
            }
            scope.requests++;
            if (visited == scope.bypass)
            {
                scope.bypass = null;
                return null;
            }
            Object uri = Global.getField(args[0], "methodURI"); //$NON-NLS-1$
            // Функция уже посещена: штатный расчёт сразу вернёт пустой список.
            if (uri == null || visited.contains(uri.toString()))
                return null;
            String key = uri + (Boolean.TRUE.equals(args[6]) ? "|old" : "|new"); //$NON-NLS-1$ //$NON-NLS-2$
            Entry entry = scope.memo.get(key);
            java.util.Collection<?> computed = null;
            if (entry == null)
            {
                java.lang.reflect.Method method = computeMethod(args[0]);
                if (method == null)
                    return null;
                // Свежий обход обнуляет visited. Если тот же ключ уже считается,
                // штатный вызов с исходным visited сохраняет остановку на цикле.
                if (!scope.computing.add(key))
                {
                    scope.recursiveFallbacks++;
                    return null;
                }
                java.util.Set<String> fresh = new java.util.HashSet<>();
                scope.computed++;
                java.util.Set<String> touched = new java.util.HashSet<>();
                Object[] call = java.util.Arrays.copyOfRange(args, 1, args.length);
                call[7] = fresh;
                scope.touched.push(touched);
                scope.bypass = fresh;
                try
                {
                    computed = (java.util.Collection<?>) method.invoke(args[0], call);
                }
                catch (java.lang.reflect.InvocationTargetException error)
                {
                    // Отмена и ошибки расчёта — как у штатного вызова.
                    if (error.getCause() instanceof RuntimeException runtime)
                        throw runtime;
                    if (error.getCause() instanceof Error fatal)
                        throw fatal;
                    return null;
                }
                catch (ReflectiveOperationException | RuntimeException error)
                {
                    return null;
                }
                finally
                {
                    scope.bypass = null;
                    scope.touched.pop();
                    scope.computing.remove(key);
                }
                // Корневой результат сразу уходит вызывающему, а область закрывается:
                // снимок его дерева типов не будет прочитан ни одним следующим вызовом.
                if (args == scope.rootCall && computed != null)
                {
                    ((java.util.Set<Object>) visited).addAll(fresh);
                    return computed;
                }
                touched.addAll(fresh);
                entry = new Entry(snapshot(computed), java.util.Set.copyOf(fresh), java.util.Set.copyOf(touched));
                scope.memo.put(key, entry);
            }
            for (String reached : entry.touched)
                if (visited.contains(reached))
                {
                    scope.conflicts++;
                    return null;
                }
            for (java.util.Set<String> outer : scope.touched)
                outer.addAll(entry.touched);
            ((java.util.Set<Object>) visited).addAll(entry.added);
            if (computed != null)
                return computed;
            scope.hits++;
            List<Object> result = new ArrayList<>(entry.types.size());
            for (Item item : entry.types)
                result.add(item.free ? org.eclipse.emf.ecore.util.EcoreUtil.copy((org.eclipse.emf.ecore.EObject) item.value)
                    : item.value);
            return result;
        }

        private static List<Item> snapshot(java.util.Collection<?> types)
        {
            List<Item> items = new ArrayList<>();
            if (types != null)
                for (Object type : types)
                {
                    boolean free = type instanceof org.eclipse.emf.ecore.EObject object
                        && org.eclipse.emf.ecore.util.EcoreUtil.getRootContainer(object).eResource() == null;
                    // Копия сразу: первый получатель может вложить исходный объект в своё свойство.
                    items.add(new Item(free ? org.eclipse.emf.ecore.util.EcoreUtil.copy(
                        (org.eclipse.emf.ecore.EObject) type) : type, free));
                }
            return items;
        }

        private static java.lang.reflect.Method computeMethod(Object comment)
        {
            java.lang.reflect.Method method = compute;
            if (method != null)
                return method;
            try
            {
                method = comment.getClass().getDeclaredMethod("computeReturnTypes", //$NON-NLS-1$
                    org.eclipse.xtext.scoping.IScope.class, IScopeProvider.class, IQualifiedNameConverter.class,
                    BslMultiLineCommentDocumentationProvider.class, IV8ProjectManager.class, boolean.class,
                    org.eclipse.emf.ecore.EObject.class, java.util.Set.class, BmOperationContext.class);
                method.setAccessible(true);
                compute = method;
                return method;
            }
            catch (ReflectiveOperationException | RuntimeException error)
            {
                return null;
            }
        }
    }
}

