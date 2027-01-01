package tormozit;

import java.lang.ref.WeakReference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.IReferenceDescription;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.IXtextModelListener;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.util.CancelIndicator;

import com._1c.g5.v8.bm.core.event.BmChangeEvent;
import com._1c.g5.v8.bm.core.event.BmEvent;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.bm.integration.event.BmEventFilter;
import com._1c.g5.v8.bm.integration.event.IBmAsyncEventListener;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.LoopStatement;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.UnaryExpression;
import com._1c.g5.v8.dt.bsl.model.UnaryOperation;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.typesystem.IInvocationTypesComputerExtension;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTableDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.AbstractStringLiteralProposalProvider;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProvider.IBslStringLiteralProposalImageProvider;
import com._1c.g5.modeling.xtext.scoping.IIndexSlicePredicateService;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.mcore.ContextDefWithRefItem;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainerRef;
import com._1c.g5.v8.dt.mcore.TypeDescription;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.metadata.dbview.DbViewFieldDef;
import com._1c.g5.v8.dt.metadata.dbview.DbViewDef;
import com._1c.g5.v8.dt.metadata.dbview.DbViewElement;
import com._1c.g5.v8.dt.metadata.dbview.DbViewFieldTableDef;
import com._1c.g5.v8.dt.metadata.dbview.DbViewVirtualFieldDef;
import com._1c.g5.v8.dt.metadata.dbview.Table;
import com._1c.g5.v8.dt.metadata.dbview.util.DbViewUtil;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.v8.dt.ql.DerivedTypeComputerForDbViewQuery;
import com._1c.g5.v8.dt.ql.dcs.resource.IDependentQuerySchemaProvider;
import com._1c.g5.v8.dt.ql.model.ABinaryOperatorsExpression;
import com._1c.g5.v8.dt.ql.model.AbstractQuerySchemaQuerySourceJoin;
import com._1c.g5.v8.dt.ql.model.AbstractQuerySchemaTable;
import com._1c.g5.v8.dt.ql.model.CommonExpression;
import com._1c.g5.v8.dt.ql.model.DbViewDescriptionTempTable;
import com._1c.g5.v8.dt.ql.model.DbViewFromQuery;
import com._1c.g5.v8.dt.ql.model.DbViewNestedTableFromQuery;
import com._1c.g5.v8.dt.ql.model.InExpression;
import com._1c.g5.v8.dt.ql.model.MultiPartCommonExpression;
import com._1c.g5.v8.dt.ql.model.NestedTableAllFieldsExpression;
import com._1c.g5.v8.dt.ql.model.ParameterExpression;
import com._1c.g5.v8.dt.ql.model.QuerySchema;
import com._1c.g5.v8.dt.ql.model.QuerySchemaExpression;
import com._1c.g5.v8.dt.ql.model.QuerySchemaNestedQuery;
import com._1c.g5.v8.dt.ql.model.QuerySchemaOperator;
import com._1c.g5.v8.dt.ql.model.QuerySchemaQuerySourceJoin;
import com._1c.g5.v8.dt.ql.model.QuerySchemaSelectQuery;
import com._1c.g5.v8.dt.ql.model.QuerySchemaSource;
import com._1c.g5.v8.dt.ql.model.QuerySchemaTable;
import com._1c.g5.v8.dt.ql.model.SinglePartCommonExpression;
import com._1c.g5.v8.dt.ql.model.QuerySchemaTotalControlPoint;
import com._1c.g5.v8.dt.ql.model.QlPackage;
import com._1c.g5.v8.dt.ql.model.StarExpression;
import com._1c.g5.v8.dt.ql.model.UnresolvedDbView;
import com._1c.g5.v8.dt.ql.resource.QlMapper;
import com._1c.g5.v8.dt.ql.resource.QlParametersFinder;
import com._1c.g5.v8.dt.ql.typesystem.IDynamicDbViewFieldComputer;
import com._1c.g5.v8.dt.validation.git.IGitMarkerFilterManager;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;

/**
 * Поля выборки и выгрузки запроса из отдельного литерала (issue 836).
 * Схему получает тот же сервис, что у проверки «Хаб языка запросов».
 * Расширение системы типов читает готовый план; если плана нет, а расчёт разрешён (открытый модуль
 * или включённая проверка «Хаб языка запросов»), план считается по требованию — иначе проверки
 * видят поле выгрузки запроса как нетипизированное (#1028).
 * Проверки рассчитывают схемы закрытых модулей только при включённой проверке «Хаб языка запросов» в профиле проекта.
 */
public final class BslQueryResultTypes implements IInvocationTypesComputerExtension
{
    private static final Set<String> RESULT_METHODS = Set.of(
        "execute", "выполнить", "executebatch", "выполнитьпакет", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "select", "выбрать", "unload", "выгрузить", "get", "получить", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "getdata", "получитьданные"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final String QUERY_PARAMETERS = "QueryParametersDescription"; //$NON-NLS-1$
    private static final Set<String> FIND_PARAMETERS_METHODS = Set.of("findparameters", "найтипараметры"); //$NON-NLS-1$ //$NON-NLS-2$

    /** Для контрольного замера той же сборки без предварительных планов выставить false. */
    private static final boolean INITIAL_EDITOR_QUERY_PLANS_EXPERIMENT = true;
    private static final boolean REUSE_INITIAL_EDITOR_QUERY_RESULTS = true;
    private static final Set<XtextResource> EDITOR_TYPE_RESOURCES =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Вызывается при установке задания проверки документа, до регистрации автодополнения. */
    static void registerEditorTypeResource(IXtextDocument document)
    {
        Object current = Global.getField(document, "resource"); //$NON-NLS-1$
        if (current instanceof XtextResource resource)
            EDITOR_TYPE_RESOURCES.add(resource);
    }

    static boolean isRegisteredEditorTypeResource(Resource resource)
    {
        return EDITOR_TYPE_RESOURCES.contains(resource);
    }

    @Override
    public List<TypeItem> getTypes(Invocation invocation)
    {
        return typesOf(invocation);
    }

    /** Тип вызова из плана метода. Без {@code TypesComputer}: тот подмешивает платформенные перегрузки. */
    static List<TypeItem> typesOf(Invocation invocation)
    {
        if (invocation == null)
            return List.of();
        Resource resource = invocation.eResource();
        Session session = session(resource, false);
        Method method = EcoreUtil2.getContainerOfType(invocation, Method.class);
        Plan plan = session == null || method == null ? null : session.plans.get(method);
        if (method != null && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
        {
            String name = lower(access.getName());
            if (isQueryOperation(name))
            {
                Shape source = queryColumnsShape(access.getSource());
                Shape output = queryOperation(invocation, name, source);
                if (output != null)
                {
                    try
                    {
                        return List.of(new Plan(method, "", List.of()).resultType(output)); //$NON-NLS-1$
                    }
                    catch (PlatformTypeUnavailableException ignored)
                    {
                        // Тип может быть доступен в уже рассчитанном плане.
                    }
                }
            }
        }
        List<TypeItem> planned = plan == null ? null : plan.types.get(invocation);
        if (planned != null)
            return planned;
        InitialEditorQueryPlans initial = session == null ? null : session.initialEditorPlans;
        if (initial != null)
        {
            List<TypeItem> early = initial.typesOf(invocation);
            if (early != null)
                return early;
        }
        List<TypeItem> onDemand = plannedOnDemand(invocation, session, method);
        if (onDemand != null)
            return onDemand;
        return method == null || !TYPE_WITHOUT_PLAN ? List.of() : queryResultWithoutPlan(method, invocation);
    }

    /** Эксперимент только для модели первого полного расчёта открытого редактора. */
    static InitialEditorQueryPlans prepareInitialEditorPlans(Module module, CancelIndicator cancellation)
    {
        if (!(module.eResource() instanceof XtextResource resource) || resource.getURI() == null)
            return null;
        boolean registered = isRegisteredEditorTypeResource(resource);
        boolean editorResource = registered || openDocuments(resource.getURI()).stream()
            .anyMatch(document -> Global.getField(document, "resource") == resource); //$NON-NLS-1$
        if (!editorResource || !INITIAL_EDITOR_QUERY_PLANS_EXPERIMENT)
            return null;
        Session session = session(resource, true);
        if (session.initialEditorPlansPrepared)
            return null;

        var types = new IdentityHashMap<Invocation, InitialQueryResult>();
        long metadata = METADATA_GENERATION.get();
        Boolean previous = PLAN_ON_DEMAND.get();
        PLAN_ON_DEMAND.set(Boolean.TRUE);
        try
        {
            for (Method method : module.allMethods())
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                List<Invocation> invocations = BslIndexTimings.collect(method, "initial-query-types", Invocation.class);
                if (invocations.stream().noneMatch(BslQueryResultTypes::mayHaveQueryType))
                    continue;
                Plan plan = new Plan(method, ""); //$NON-NLS-1$
                plan.cancellation = cancellation;
                var shapes = new IdentityHashMap<Invocation, Shape>();
                plan.prepare(invocations, shapes);
                plan.types.forEach((invocation, result) ->
                    types.put(invocation, new InitialQueryResult(method, shapes.get(invocation), result)));
            }
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
        finally
        {
            if (previous == null)
                PLAN_ON_DEMAND.remove();
            else
                PLAN_ON_DEMAND.set(previous);
        }

        session.initialEditorPlansPrepared = true;
        var initial = new InitialEditorQueryPlans(session, resource, metadata, Map.copyOf(types));
        session.initialEditorPlans = initial;
        return initial;
    }

    private record InitialQueryResult(Method method, Shape shape, List<TypeItem> types) {}

    private record AppliedInitialQueryPlans(WeakReference<IParseResult> parse, long metadata,
        Map<Method, Map<Invocation, InitialQueryResult>> byMethod) {}

    static final class InitialEditorQueryPlans implements AutoCloseable
    {
        private final Session session;
        private final XtextResource resource;
        private final IParseResult parse;
        private final long metadata;
        private final Map<Invocation, InitialQueryResult> types;
        private final Set<Invocation> used = java.util.concurrent.ConcurrentHashMap.newKeySet();

        private InitialEditorQueryPlans(Session session, XtextResource resource, long metadata,
            Map<Invocation, InitialQueryResult> types)
        {
            this.session = session;
            this.resource = resource;
            parse = resource.getParseResult();
            this.metadata = metadata;
            this.types = types;
        }

        private List<TypeItem> typesOf(Invocation invocation)
        {
            InitialQueryResult planned = metadata == METADATA_GENERATION.get() ? types.get(invocation) : null;
            if (planned == null)
                return null;
            used.add(invocation);
            return planned.types();
        }

        void completed()
        {
            if (parse != resource.getParseResult() || used.isEmpty())
                return;
            var byMethod = new IdentityHashMap<Method, Map<Invocation, InitialQueryResult>>();
            for (Invocation invocation : used)
            {
                InitialQueryResult result = types.get(invocation);
                byMethod.computeIfAbsent(result.method(), key -> new IdentityHashMap<>()).put(invocation, result);
            }
            session.appliedInitialPlans = new AppliedInitialQueryPlans(new WeakReference<>(parse), metadata, byMethod);
        }

        @Override
        public void close()
        {
            session.initialEditorPlans = null;
        }
    }

    private static boolean mayHaveQueryType(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return false;
        String name = lower(access.getName());
        return RESULT_METHODS.contains(name) || FIND_PARAMETERS_METHODS.contains(name);
    }

    /**
     * Убрать из уже посчитанного списка типов чужое семейство выгрузки.
     * План метода сюда не подменяется: переменная по-прежнему получает дерево из плана.
     * Список короче двух типов или без литерала обхода возвращается как был.
     */
    static List<TypeItem> narrowIteration(List<TypeItem> types, DynamicFeatureAccess access)
    {
        if (types == null || types.size() < 2 || access == null)
            return types;
        Invocation invocation = iterationInvocation(access);
        String kind = invocation == null ? null : iterationKindOf(invocation);
        if (kind == null)
            return types;
        String drop = "ValueTree".equals(kind) ? "ValueTable" : "ValueTree"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        boolean found = false;
        for (TypeItem item : types)
        {
            String name = McoreUtil.getTypeName(item);
            if (name != null && name.startsWith(drop))
            {
                found = true;
                break;
            }
        }
        if (!found)
            return types;
        List<TypeItem> kept = new ArrayList<>();
        for (TypeItem item : types)
        {
            String name = McoreUtil.getTypeName(item);
            if (name != null && name.startsWith(drop))
                continue;
            kept.add(item);
        }
        // Подсказка и автодополнение читают найденные методы/свойства, а не возвращённый список типов.
        retainFeatures(access, drop);
        return kept;
    }

    /** Снять привязки чужого семейства. У метода с обоими возвратами оставить только нужные. */
    private static void retainFeatures(DynamicFeatureAccess access, String drop)
    {
        var entries = access.getFeatureEntries();
        if (entries == null || entries.isEmpty())
            return;
        List<com._1c.g5.v8.dt.bsl.model.FeatureEntry> remove = new ArrayList<>();
        for (com._1c.g5.v8.dt.bsl.model.FeatureEntry entry : List.copyOf(entries))
        {
            if (entry == null || entry.getFeature() == null)
                continue;
            EObject feature = entry.getFeature();
            if (droppedFeature(feature, drop))
                remove.add(entry);
            else if (feature instanceof com._1c.g5.v8.dt.mcore.Method method && mixedReturn(method, drop))
                entry.setFeature(narrowedMethod(method, drop));
        }
        if (!remove.isEmpty() && remove.size() < entries.size())
            entries.removeAll(remove);
    }

    private static boolean droppedFeature(EObject feature, String drop)
    {
        if (feature instanceof com._1c.g5.v8.dt.mcore.Property property)
        {
            String owner = ownerTypeName(property);
            if (owner != null && owner.startsWith(drop))
                return true;
            var container = property.getTypeContainer();
            List<TypeItem> types = container == null ? List.of() : container.allTypes();
            return !types.isEmpty() && allDropped(types, drop);
        }
        if (feature instanceof com._1c.g5.v8.dt.mcore.Method method)
            return !method.getRetValType().isEmpty() && allDropped(method.getRetValType(), drop);
        return false;
    }

    private static boolean mixedReturn(com._1c.g5.v8.dt.mcore.Method method, String drop)
    {
        boolean dropped = false;
        boolean kept = false;
        for (TypeItem type : method.getRetValType())
        {
            String name = McoreUtil.getTypeName(type);
            if (name != null && name.startsWith(drop))
                dropped = true;
            else
                kept = true;
        }
        return dropped && kept;
    }

    private static boolean allDropped(List<? extends TypeItem> types, String drop)
    {
        for (TypeItem type : types)
        {
            String name = McoreUtil.getTypeName(type);
            if (name == null || !name.startsWith(drop))
                return false;
        }
        return true;
    }

    private static String ownerTypeName(EObject feature)
    {
        for (EObject container = feature.eContainer(); container != null; container = container.eContainer())
            if (container instanceof Type type && type.getName() != null)
                return type.getName();
        return null;
    }

    /** Копия метода только с возвратами нужного семейства. Платформенный метод не меняется. */
    private static com._1c.g5.v8.dt.mcore.Method narrowedMethod(com._1c.g5.v8.dt.mcore.Method method, String drop)
    {
        // Платформенный метод не имеет URI исходного BSL-модуля.
        // BslUtil.getRealObject ожидает этот URI у BslContextDefMockMethod.
        var narrowed = McoreFactory.eINSTANCE.createMethod();
        narrowed.setName(method.getName());
        String russian = method.getNameRu();
        narrowed.setNameRu(russian == null || russian.isBlank() ? method.getName() : russian);
        narrowed.setRetVal(true);
        if (method.environments() != null)
            narrowed.setEnvironments(method.environments());
        if (!method.getParamSet().isEmpty())
            narrowed.getParamSet().add(EcoreUtil.copy(method.getParamSet().get(0)));
        for (TypeItem type : method.getRetValType())
        {
            String name = McoreUtil.getTypeName(type);
            if (name != null && name.startsWith(drop))
                continue;
            narrowed.getRetValType().add(type);
        }
        return narrowed;
    }

    /** Выгрузка результата запроса с литералом обхода: сам вызов или член сразу после него. */
    private static Invocation iterationInvocation(DynamicFeatureAccess access)
    {
        if (access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access
            && iterationKindOf(invocation) != null)
            return invocation;
        if (access.getSource() instanceof Invocation invocation && iterationKindOf(invocation) != null)
            return invocation;
        return null;
    }

    private static String iterationKindOf(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return null;
        String name = lower(access.getName());
        if ((!name.equals("unload") && !name.equals("выгрузить")) || invocation.getParams().isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        return iterationKind(Plan.argumentText(invocation.getParams().get(0)));
    }

    /** Литерал обхода без пробелов: таблица, дерево или {@code null}, если это не он. */
    private static String iterationKind(String text)
    {
        if (text.equalsIgnoreCase("ОбходРезультатаЗапроса.Прямой") //$NON-NLS-1$
            || text.equalsIgnoreCase("QueryResultIteration.Linear")) //$NON-NLS-1$
            return "ValueTable"; //$NON-NLS-1$
        if (text.equalsIgnoreCase("ОбходРезультатаЗапроса.ПоГруппировкам") //$NON-NLS-1$
            || text.equalsIgnoreCase("ОбходРезультатаЗапроса.ПоГруппировкамСИерархией") //$NON-NLS-1$
            || text.equalsIgnoreCase("QueryResultIteration.ByGroups") //$NON-NLS-1$
            || text.equalsIgnoreCase("QueryResultIteration.ByGroupsWithHierarchy")) //$NON-NLS-1$
            return "ValueTree"; //$NON-NLS-1$
        return null;
    }

    /**
     * Тип члена после вызова: только по типу из плана, без остальных возвратов сигнатуры.
     * Пустой список — плана нет, остаётся штатный набор.
     */
    static List<TypeItem> memberTypes(Invocation invocation, String name)
    {
        List<TypeItem> owners = typesOf(invocation);
        if (owners.isEmpty() || name == null || name.isBlank())
            return List.of();
        List<TypeItem> result = new ArrayList<>();
        for (TypeItem item : owners)
        {
            EObject resolved = EcoreUtil.resolve(item, invocation);
            if (!(resolved instanceof Type type) || type.eIsProxy() || type.getContextDef() == null)
                continue;
            for (var property : type.getContextDef().allProperties())
            {
                if (property == null || property.eIsProxy()
                    || (!name.equalsIgnoreCase(property.getName()) && !name.equalsIgnoreCase(property.getNameRu()))
                    || property.getTypeContainer() == null)
                    continue;
                result.addAll(property.getTypeContainer().allTypes());
            }
            for (var method : type.getContextDef().allMethods())
            {
                if (method == null || method.eIsProxy()
                    || (!name.equalsIgnoreCase(method.getName()) && !name.equalsIgnoreCase(method.getNameRu())))
                    continue;
                result.addAll(method.getRetValType());
            }
        }
        return result;
    }

    /** Снимает шаблоны динамических имён с копии строки или коллекции колонок. */
    public static void stripColumnNameTemplate(Type type)
    {
        if (type == null || type.eIsProxy() || type.getContextDef() == null || type.eResource() != null)
            return;
        type.getContextDef().getProperties().removeIf(BslLiteralValues::isPropertyNameTemplate);
        if (type.getContextDef() instanceof ContextDefWithRefItem ref)
            ref.getRefProperties().removeIf(BslLiteralValues::isPropertyNameTemplate);
    }

    /**
     * Синтезированная коллекция {@code Колонки}/{@code Columns}: у выгрузки — колонки таблицы,
     * у результата запроса — колонки {@code QueryResultColumnsCollection}. {@code null}, если их нет.
     * Тип живёт в плане ресурса и уходит вместе с моделью модуля.
     */
    public static TypeItem synthesizedColumnsType(DynamicFeatureAccess access)
    {
        EObject source = access == null ? null : access.getSource();
        Type table = richestUnloadedTable(source);
        TypeItem columns = table == null ? null : columnCollection(table);
        if (derivedPropertyCount(columns) > 0)
            return columns;
        return queryResultColumns(source);
    }

    /**
     * Колонки {@code Колонки}/{@code Columns} из готового плана: результат запроса, таблица или дерево выгрузки.
     * Схему здесь не считаем: в потоке подсказки план уже подготовлен, промах кэша оставляет штатную коллекцию.
     * Сужение {@code Выгрузить(обход)} до дерева само полей запроса не содержит.
     */
    private static Type queryResultColumns(EObject source)
    {
        if (!(source instanceof Expression expression))
            return null;
        Method method = EcoreUtil2.getContainerOfType(expression, Method.class);
        Session session = session(expression.eResource(), false);
        Plan plan = session == null || method == null ? null : session.plans.get(method);
        if (plan == null)
            return null;
        QUERY_CACHE_ONLY.set(Boolean.TRUE);
        try
        {
            Shape shape = plan.shape(expression, Collections.newSetFromMap(new IdentityHashMap<>()));
            return plan.namedColumns(shape);
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        finally
        {
            QUERY_CACHE_ONLY.remove();
        }
    }

    /**
     * Колонки запроса для строкового литерала ({@code НайтиСтроки(Новый Структура("…"))}):
     * имя → типы значения, как у колонки обычной таблицы. {@code Строки}/{@code Колонки} снимаются
     * до таблицы. {@code null} — плана нет. Схему в потоке подсказки не считаем.
     */
    static Map<String, List<TypeItem>> columnNamesOf(Expression expression)
    {
        Expression target = columnSource(expression);
        if (target == null)
            return null;
        Method method = EcoreUtil2.getContainerOfType(target, Method.class);
        Session session = session(target.eResource(), false);
        Plan plan = session == null || method == null ? null : session.plans.get(method);
        if (plan == null)
            return null;
        QUERY_CACHE_ONLY.set(Boolean.TRUE);
        try
        {
            return columnNames(plan, target);
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        finally
        {
            QUERY_CACHE_ONLY.remove();
        }
    }

    private static Map<String, List<TypeItem>> columnNames(Plan plan, Expression target)
    {
        Shape shape = plan.shape(target, Collections.newSetFromMap(new IdentityHashMap<>()));
        if (shape == null || shape.results.isEmpty()
            || (!shape.kind.equals("QueryResult") && !shape.kind.equals("ValueTable") //$NON-NLS-1$ //$NON-NLS-2$
                && !shape.kind.equals("ValueTree"))) //$NON-NLS-1$
            return null;
        Result result = shape.results.get(0);
        if (!result.ordinary)
            return null;
        Map<String, List<TypeItem>> names = new java.util.LinkedHashMap<>();
        for (Field field : result.fields)
        {
            String name = field.nameRu != null && !field.nameRu.isBlank() ? field.nameRu : field.name;
            if (name != null && !name.isBlank())
                names.putIfAbsent(name, field.types != null ? field.types : List.of());
        }
        return names;
    }

    /**
     * Полнота колонок выражения из плана запроса. {@code null} — плана нет или это не таблица,
     * дерево и не результат запроса. {@code false} — проекция неполная (звезда из неизвестного источника).
     */
    static Boolean queryColumnsComplete(Expression expression)
    {
        Expression target = columnSource(expression);
        if (target == null)
            return null;
        Method method = EcoreUtil2.getContainerOfType(target, Method.class);
        Session session = session(target.eResource(), false);
        Plan plan = session == null || method == null ? null : session.plans.get(method);
        if (plan == null)
            return null;
        QUERY_CACHE_ONLY.set(Boolean.TRUE);
        try
        {
            Shape shape = plan.shape(target, Collections.newSetFromMap(new IdentityHashMap<>()));
            if (shape == null || shape.results.isEmpty()
                || (!shape.kind.equals("QueryResult") && !shape.kind.equals("ValueTable") //$NON-NLS-1$ //$NON-NLS-2$
                    && !shape.kind.equals("ValueTree"))) //$NON-NLS-1$
                return null;
            Result result = shape.results.get(0);
            if (!result.ordinary)
                return Boolean.FALSE;
            return result.columnsComplete;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        finally
        {
            QUERY_CACHE_ONLY.remove();
        }
    }

    /** Таблица или дерево, чьи колонки читает обращение к {@code Строки} или {@code Колонки}. */
    private static Expression columnSource(Expression expression)
    {
        if (expression instanceof DynamicFeatureAccess access && access.getSource() != null)
        {
            String name = lower(access.getName());
            if (name.equals("rows") || name.equals("строки") || name.equals("columns") || name.equals("колонки")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                return access.getSource();
        }
        return expression;
    }

    /**
     * Строка выгруженной таблицы с колонками запроса. Платформенная строка того же имени их не содержит:
     * индекс, {@code Найти} и {@code Получить} берут её из сигнатуры метода. Статического кэша нет —
     * тип живёт в плане ресурса и уходит вместе с моделью модуля.
     */
    public static List<TypeItem> withRichRow(List<? extends TypeItem> types, org.eclipse.emf.ecore.EObject source)
    {
        Type rich = richestRow(source);
        if (rich == null)
            return types == null ? List.of() : new java.util.ArrayList<>(types);
        String name = McoreUtil.getTypeName(rich);
        int score = derivedPropertyCount(rich);
        List<TypeItem> result = new java.util.ArrayList<>();
        boolean present = false;
        if (types != null)
            for (TypeItem item : types)
            {
                if (item != null && name.equalsIgnoreCase(McoreUtil.getTypeName(item)))
                {
                    if (derivedPropertyCount(item) >= score)
                    {
                        result.add(item);
                        present = true;
                    }
                    continue;
                }
                if (item != null)
                    result.add(item);
            }
        if (!present)
            result.add(rich);
        return result;
    }

    public static boolean hasUnloadedRow(List<? extends TypeItem> types)
    {
        if (types == null)
            return false;
        for (TypeItem item : types)
        {
            String name = item == null ? null : McoreUtil.getTypeName(item);
            if ("ValueTableRow".equalsIgnoreCase(name) || "ValueTreeRow".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                return true;
        }
        return false;
    }

    /** {@code Найти}/{@code Find}, {@code Получить}/{@code Get}, {@code ВыбратьСтроку}/{@code ChooseRow}. */
    public static boolean returnsUnloadedRow(String name)
    {
        return name != null && (name.equalsIgnoreCase("Find") || name.equalsIgnoreCase("Найти") //$NON-NLS-1$ //$NON-NLS-2$
            || name.equalsIgnoreCase("Get") || name.equalsIgnoreCase("Получить") //$NON-NLS-1$ //$NON-NLS-2$
            || name.equalsIgnoreCase("ChooseRow") || name.equalsIgnoreCase("ВыбратьСтроку")); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static final ThreadLocal<java.util.Set<org.eclipse.emf.ecore.EObject>> TABLE_LOOKUP =
        ThreadLocal.withInitial(() -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /**
     * Таблица или дерево выгрузки, у строки или колонок которого есть поля запроса.
     * Для вызова читается план, а не {@code TypesComputer}: у {@code Выгрузить} без нашего типа
     * штатный расчёт возвращает платформенные таблицу и дерево, и колонки запроса пропадают.
     */
    private static Type richestUnloadedTable(org.eclipse.emf.ecore.EObject source)
    {
        java.util.Set<org.eclipse.emf.ecore.EObject> visiting = TABLE_LOOKUP.get();
        if (source == null || !visiting.add(source))
            return null;
        try
        {
            java.util.List<TypeItem> types;
            if (source instanceof Invocation invocation)
                types = typesOf(invocation);
            else
            {
                Invocation assigned = unloadInvocation(source);
                if (assigned != null)
                    types = typesOf(assigned);
                else
                {
                    TypesComputer computer = source.eResource() instanceof org.eclipse.xtext.resource.XtextResource resource
                        && resource.getResourceServiceProvider() != null
                            ? resource.getResourceServiceProvider().get(TypesComputer.class) : null;
                    types = computer == null ? java.util.List.of() : computer.computeTypes(source, Environments.ALL);
                }
            }
            Type best = null;
            int bestScore = 0;
            if (types != null)
                for (TypeItem item : types)
                {
                    if (!(item instanceof Type type) || type.eIsProxy())
                        continue;
                    String name = McoreUtil.getTypeName(type);
                    if (!"ValueTable".equalsIgnoreCase(name) && !"ValueTree".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                        continue;
                    int score = Math.max(derivedPropertyCount(rowOf(type)), derivedPropertyCount(columnCollection(type)));
                    if (score > bestScore)
                    {
                        best = type;
                        bestScore = score;
                    }
                }
            return best;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        finally
        {
            visiting.remove(source);
            if (visiting.isEmpty())
                TABLE_LOOKUP.remove();
        }
    }

    /**
     * {@code Таблица = Запрос.Выполнить().Выгрузить()} — выгрузка, чья таблица сейчас в переменной.
     * Штатный тип переменной этой таблицы не содержит.
     */
    private static Invocation unloadInvocation(org.eclipse.emf.ecore.EObject source)
    {
        if (!(source instanceof Expression expression))
            return null;
        Method method = EcoreUtil2.getContainerOfType(expression, Method.class);
        Session session = session(expression.eResource(), false);
        Plan plan = session == null || method == null ? null : session.plans.get(method);
        if (plan == null)
            return null;
        return plan.unloadInvocation(expression,
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
    }

    /** Вызов выгрузки, который общий проход плана не запомнил: посчитать его схему и сохранить. */
    private static List<TypeItem> rememberUnload(Plan plan, Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return null;
        String name = lower(access.getName());
        if (!name.equals("unload") && !name.equals("выгрузить")) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        Shape shape = plan.shape(invocation, java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        if (shape == null || shape.kind.equals("ValueTableRow")) //$NON-NLS-1$
            return null;
        Type type = plan.resultType(shape);
        if (type == null)
            return null;
        List<TypeItem> types = List.of(type);
        plan.types.put(invocation, types);
        return types;
    }

    private static Type richestRow(org.eclipse.emf.ecore.EObject source)
    {
        Type table = richestUnloadedTable(source);
        Type row = table == null ? null : rowOf(table);
        return derivedPropertyCount(row) > 0 ? row : null;
    }

    private static Type rowOf(Type table)
    {
        String name = McoreUtil.getTypeName(table);
        if ("ValueTable".equalsIgnoreCase(name) && table.getCollectionElementTypes() != null //$NON-NLS-1$
            && !table.getCollectionElementTypes().allTypes().isEmpty()
            && table.getCollectionElementTypes().allTypes().get(0) instanceof Type row)
            return row;
        if ("ValueTree".equalsIgnoreCase(name)) //$NON-NLS-1$
        {
            var elements = ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(table);
            if (elements != null && !elements.allTypes().isEmpty() && elements.allTypes().get(0) instanceof Type row)
                return row;
        }
        return null;
    }

    private static Type columnCollection(Type table)
    {
        if (table.getContextDef() == null)
            return null;
        for (com._1c.g5.v8.dt.mcore.Property property : table.getContextDef().getProperties())
        {
            if (!"Columns".equalsIgnoreCase(property.getName()) && !"Колонки".equalsIgnoreCase(property.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                continue;
            if (property.getTypeContainer() != null && !property.getTypeContainer().allTypes().isEmpty()
                && property.getTypeContainer().allTypes().get(0) instanceof Type columns)
                return columns;
        }
        return null;
    }

    private static int derivedPropertyCount(TypeItem item)
    {
        if (!(item instanceof Type type) || type.eIsProxy() || type.getContextDef() == null)
            return 0;
        int count = 0;
        for (com._1c.g5.v8.dt.mcore.Property property : type.getContextDef().getProperties())
            if (property instanceof DerivedProperty derived && derived.getSource() instanceof BslDerivedPropertySource)
                count++;
        return count;
    }

    /** Состав результата {@code getTypes}: имя типа, его свойства, свойство Columns и экземпляр. */
    private static String describeTypeItems(List<TypeItem> items)
    {
        java.util.List<String> described = new java.util.ArrayList<>();
        for (TypeItem item : items)
        {
            String name = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if (item instanceof com._1c.g5.v8.dt.mcore.Type type && !type.eIsProxy()
                && type.getContextDef() != null)
            {
                // Синтезированная нами таблица и платформенный прокси ValueTable различаются
                // только типом свойства Columns: у синтезированного там колонки запроса.
                String columns = type.getContextDef().getProperties().stream()
                    .filter(property -> "Columns".equalsIgnoreCase(property.getName())) //$NON-NLS-1$
                    .findFirst()
                    .map(property -> {
                        if (property.getTypeContainer() == null)
                            return "no-container"; //$NON-NLS-1$
                        java.util.List<String> inner = new java.util.ArrayList<>();
                        for (var item2 : property.getTypeContainer().allTypes())
                        {
                            String innerName = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item2);
                            if (item2 instanceof com._1c.g5.v8.dt.mcore.Type innerType && !innerType.eIsProxy()
                                && innerType.getContextDef() != null)
                                innerName += innerType.getContextDef().getProperties().stream()
                                    .map(com._1c.g5.v8.dt.mcore.Property::getName).toList();
                            inner.add(innerName);
                        }
                        return inner.toString();
                    })
                    .orElse("absent"); //$NON-NLS-1$
                described.add(name + "@" + Integer.toHexString(System.identityHashCode(type)) //$NON-NLS-1$
                    + type.getContextDef().getProperties().stream()
                        .map(com._1c.g5.v8.dt.mcore.Property::getName).toList()
                    + ";Columns->" + columns); //$NON-NLS-1$
            }
            else
                described.add(name);
        }
        return described.toString();
    }

    /**
     * Отключено 21.10.2026: мигание предупреждения «Для каждого» устранила замена штатной проверки
     * ({@code comfort-bsl-for-each-collection}), а расчёт без плана стоит облегчённого плана метода на
     * каждый {@code Х.Выполнить()}, в том числе при сборке. Оставлено на случай, если понадобится.
     */
    private static final boolean TYPE_WITHOUT_PLAN = false;

    /** Идёт расчёт плана по требованию: вложенный запрос типов не запускает второй расчёт. */
    private static final ThreadLocal<Boolean> PLAN_ON_DEMAND = new ThreadLocal<>();

    /** Подсказка читает уже посчитанный план и не запускает разбор схемы запроса. */
    private static final ThreadLocal<Boolean> QUERY_CACHE_ONLY = new ThreadLocal<>();

    /**
     * План метода по требованию (#1028): проверки и валидация идут на своём экземпляре ресурса, где плана
     * редактора нет, и без него поле выгрузки запроса остаётся нетипизированным. Считается только для вызова,
     * возвращающего результат запроса, и только там, где расчёт разрешён {@link #canComputeQueryModel}.
     * Готовый план остаётся в сессии этого ресурса. {@code null} — путь не применялся.
     */
    private static List<TypeItem> plannedOnDemand(Invocation invocation, Session session, Method method)
    {
        if (method == null || !mayHaveQueryType(invocation))
            return null;
        // UI-поток (подсказки, подсветка) не ждёт расчёт схемы: там план готовит отложенный досчёт редактора.
        boolean nested = Boolean.TRUE.equals(PLAN_ON_DEMAND.get());
        boolean allowed = canComputeQueryModel(invocation);
        boolean ui = Display.getCurrent() != null;
        if (nested || !allowed || ui)
            return null;
        PLAN_ON_DEMAND.set(Boolean.TRUE);
        try
        {
            Session target = session != null ? session : session(invocation.eResource(), true);
            ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
            String text = node == null ? null : node.getText();
            if (target == null || text == null)
                return List.of();
            Plan plan = target.plans.get(method);
            if (plan != null && !current(plan, text))
            {
                target.plans.remove(method);
                plan = null;
            }
            if (plan == null)
            {
                plan = new Plan(method, text);
                plan.prepare();
                target.plans.put(method, plan);
            }
            List<TypeItem> types = plan.types.get(invocation);
            if (types == null)
                types = rememberUnload(plan, invocation);
            return types == null ? List.of() : types;
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Неудачу не кэшируем: следующий запрос повторит расчёт.
            return List.of();
        }
        finally
        {
            PLAN_ON_DEMAND.remove();
        }
    }

    /**
     * Тип {@code Запрос.Выполнить()}, пока плана нет: тот же признак запроса, что у плана, но без
     * разбора текста запроса — поэтому без полей. Иначе у вызова штатный {@code [QueryResult, Undefined]},
     * и проверка «Для каждого» молчит до готовности плана, а после — предупреждает (мигание маркера).
     */
    private static List<TypeItem> queryResultWithoutPlan(Method method, Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return List.of();
        String name = lower(access.getName());
        if (!name.equals("execute") && !name.equals("выполнить")) //$NON-NLS-1$ //$NON-NLS-2$
            return List.of();
        try
        {
            Plan plan = new Plan(method, ""); //$NON-NLS-1$
            plan.originsOnly = true;
            Shape shape = plan.shape(invocation, Collections.newSetFromMap(new IdentityHashMap<>()));
            if (shape == null || !shape.kind.equals("QueryResult")) //$NON-NLS-1$
                return List.of();
            return List.of(plan.baseType("QueryResult")); //$NON-NLS-1$
        }
        catch (RuntimeException | LinkageError failure)
        {
            return List.of();
        }
    }

    /** Только происхождение обращения к полю; схемы и типы запросов здесь не рассчитываются. */
    static boolean isQueryFieldAt(XtextResource resource, int offset)
    {
        EObject object = BslNodeLookup.resolveContainedElementAt(resource, offset);
        DynamicFeatureAccess access = EcoreUtil2.getContainerOfType(object, DynamicFeatureAccess.class);
        Method method = access == null ? null : EcoreUtil2.getContainerOfType(access, Method.class);
        if (method == null || access.eContainer() instanceof Invocation invocation
            && invocation.getMethodAccess() == access)
            return false;
        ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
        var leaf = node == null ? null : BslNodeLookup.findLeafNodeAtOffset(node, offset);
        if (leaf == null || leaf.isHidden() || !leaf.getText().equalsIgnoreCase(access.getName()))
            return false;
        Plan plan = new Plan(method, ""); //$NON-NLS-1$
        plan.originsOnly = true;
        Shape source = plan.shape(access.getSource(), Collections.newSetFromMap(new IdentityHashMap<>()));
        return source != null && (source.kind.equals("QueryResultSelection") || source.kind.equals("ValueTableRow")); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Кандидаты быстрого исправления: только готовый план, без расчёта схемы в UI. */
    static List<String> fieldNamesAt(XtextResource resource, int offset)
    {
        List<String> names = new ArrayList<>();
        Object lock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (lock == null)
            return List.of();
        synchronized (lock)
        {
            EObject object = BslNodeLookup.containedAt(new EObjectAtOffsetHelper(), resource, offset);
            DynamicFeatureAccess access = EcoreUtil2.getContainerOfType(object, DynamicFeatureAccess.class);
            Method method = access == null ? null : EcoreUtil2.getContainerOfType(access, Method.class);
            Session session = session(resource, false);
            Plan plan = session == null || method == null ? null : session.plans.get(method);
            ICompositeNode node = method == null ? null : NodeModelUtils.findActualNodeFor(method);
            if (plan == null || node == null || !node.getText().equals(plan.text)
                || access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                return List.of();
            var composition = selectionComposition(plan.selectionSchema(access.getSource()));
            if (composition != null && composition.complete())
            {
                names.addAll(composition.names());
                composition.aliases().stream().filter(name -> !names.contains(name)).forEach(names::add);
            }
        }
        return names;
    }

    private static final Set<String> SET_PARAMETER_METHODS = Set.of("setparameter", "установитьпараметр"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final Set<String> INSERT_METHODS = Set.of("insert", "вставить"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final Set<String> PARAMETERS_PROPERTIES = Set.of("parameters", "параметры"); //$NON-NLS-1$ //$NON-NLS-2$

    private static final ThreadLocal<Boolean> OPEN_MODULE_CALCULATION = new ThreadLocal<>();

    /** Начало цепочки из открытого модуля. Вложенный расчёт не становится владельцем разрешения. */
    public static boolean beginOpenModuleCalculation(EObject context)
    {
        if (Boolean.TRUE.equals(OPEN_MODULE_CALCULATION.get()))
            return false;
        Module module = EcoreUtil2.getContainerOfType(context, Module.class);
        if (module == null || module.eResource() == null
            || !MassiveChecksExemptionHook.isModuleOpen(module.eResource().getURI()))
            return false;
        OPEN_MODULE_CALCULATION.set(Boolean.TRUE);
        return true;
    }

    /** Только владелец снимает разрешение, обязательно из finally. */
    public static void endOpenModuleCalculation(boolean owner)
    {
        if (owner)
            OPEN_MODULE_CALCULATION.remove();
    }

    /** Общий допуск к расчёту схем из проверок, включая анализ колонок строковых литералов. */
    private static boolean canComputeQueryModel(EObject context)
    {
        if (Boolean.TRUE.equals(OPEN_MODULE_CALCULATION.get()))
            return true;
        Module module = EcoreUtil2.getContainerOfType(context, Module.class);
        if (module == null || module.eResource() == null)
            return false;
        if (MassiveChecksExemptionHook.isModuleOpen(module.eResource().getURI()))
            return true;
        IProject project = BslStructureInsertCommentTypes.projectOf(module);
        ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
        if (project == null || checks == null)
            return false;
        for (var uid : checks.getCheckUidForCheckId("bsl-ql-hub", project)) //$NON-NLS-1$
        {
            var settings = checks.getSettings(uid, project);
            if (settings != null && settings.isEnabled())
                return true;
        }
        return false;
    }

    /**
     * Имена параметров для первого аргумента {@code Запрос.УстановитьПараметр} или {@code Запрос.Параметры.Вставить}:
     * имена из всех текстов, с которыми объект выполняется ниже вызова.
     * Пустой результат означает, что назначение литерала не определено.
     * Вызывающий держит readOnly документа.
     */
    static Map<String, com._1c.g5.v8.dt.mcore.Property> queryParametersAt(XtextResource resource, int offset)
    {
        EObject object = BslNodeLookup.containedAt(new EObjectAtOffsetHelper(), resource, offset);
        StringLiteral argument = EcoreUtil2.getContainerOfType(object, StringLiteral.class);
        if (argument == null || !(argument.eContainer() instanceof Invocation invocation)
            || invocation.getParams().indexOf(argument) != 0
            || queryParameterReceiver(invocation) == null)
            return Map.of();
        return queryParametersOf(invocation);
    }

    /** Ожидаемые типы значения именованного параметра из схемы запроса. Вызывающий держит readOnly документа. */
    public static List<TypeItem> queryParameterTypes(Invocation invocation, String name)
    {
        return typesOfQueryParameter(queryParametersOf(invocation), name);
    }

    /** Проверка типов параметров не зависит от флажка расширенного расчёта типов редактора. */
    public static List<TypeItem> queryParameterTypesForCheck(Invocation invocation, String name)
    {
        return new ParameterCheckPass().types(invocation, name, CancelIndicator.NullImpl);
    }

    private static List<TypeItem> typesOfQueryParameter(Map<String, Property> parameters, String name)
    {
        for (var entry : parameters.entrySet())
            if (name.equalsIgnoreCase(entry.getKey()))
                return new ArrayList<>(entry.getValue().getTypes());
        return List.of();
    }

    static Map<String, Property> queryParametersOf(Invocation invocation)
    {
        Method method = parameterMethod(invocation);
        if (method == null)
            return Map.of();
        Plan plan = new Plan(method, ""); //$NON-NLS-1$
        return queryParametersOf(plan, plan.parameterQueryLiterals(invocation), false);
    }

    private static Map<String, Property> queryParametersOf(Plan plan, ParameterTexts texts, boolean requireComplete)
    {
        if (texts.candidates().isEmpty() || requireComplete && !texts.complete())
            return Map.of();
        IDependentQuerySchemaProvider provider = Global.getOsgiService(IDependentQuerySchemaProvider.class);
        if (provider == null)
            return Map.of();
        List<ParameterSchema> schemas = new ArrayList<>();
        for (ParameterText candidate : texts.candidates())
        {
            QuerySchema schema = provider.getQuerySchema(candidate.literal(),
                com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.STRING_LITERAL__LINES,
                (object, feature) -> candidate.text(), plan.cancellation);
            if (requireComplete && !hasCompleteParameterNames(schema))
                return Map.of();
            if (schema != null)
                schemas.add(new ParameterSchema(schema, parameterNames(schema)));
        }
        return plan.parameters(schemas);
    }

    /** План и результаты последней группы установок параметров живут только в проходе проверки. */
    public static final class ParameterCheckPass
    {
        private Plan plan;
        private Invocation previous;
        private ParameterTexts texts;
        private boolean namesComputed;
        private Collection<String> names;
        private Map<String, Property> properties;

        Collection<String> names(Invocation invocation, CancelIndicator cancellation)
        {
            if (!prepare(invocation, cancellation))
                return null;
            if (!namesComputed)
            {
                names = completeNames();
                namesComputed = true;
            }
            return names;
        }

        public List<TypeItem> types(Invocation invocation, String name, CancelIndicator cancellation)
        {
            if (!prepare(invocation, cancellation))
                return List.of();
            if (properties == null)
                properties = queryParametersOf(plan, texts, true);
            return typesOfQueryParameter(properties, name);
        }

        private Collection<String> completeNames()
        {
            if (!texts.complete())
                return null;
            Map<String, String> result = new java.util.LinkedHashMap<>();
            for (ParameterText candidate : texts.candidates())
            {
                ParameterSchema parameters = plan.completeParameterSchema(candidate.literal(), candidate.text());
                if (parameters == null)
                    return null;
                parameters.names().forEach(result::putIfAbsent);
            }
            return List.copyOf(result.values());
        }

        private boolean prepare(Invocation invocation, CancelIndicator cancellation)
        {
            Method method = parameterMethod(invocation);
            if (method == null)
                return false;
            if (cancellation.isCanceled())
                throw new org.eclipse.core.runtime.OperationCanceledException();
            if (plan == null || plan.method != method)
            {
                plan = new Plan(method, ""); //$NON-NLS-1$
                previous = null;
            }
            plan.cancellation = cancellation;
            if (invocation == previous)
                return true;
            if (previous == null || !sharesRange(previous, invocation))
            {
                texts = plan.parameterQueryLiterals(invocation);
                namesComputed = false;
                names = null;
                properties = null;
            }
            previous = invocation;
            return true;
        }

        /** Между соседними операторами одной ветви нет смены текста, объекта или выполнения запроса. */
        private static boolean sharesRange(Invocation first, Invocation second)
        {
            if (!(first.eContainer() instanceof SimpleStatement firstStatement)
                || !(second.eContainer() instanceof SimpleStatement secondStatement)
                || firstStatement.getLeft() != first || firstStatement.getRight() != null
                || secondStatement.getLeft() != second || secondStatement.getRight() != null
                || firstStatement.eContainer() != secondStatement.eContainer()
                || firstStatement.eContainingFeature() != secondStatement.eContainingFeature()
                || !firstStatement.eContainingFeature().isMany())
                return false;
            Variable target = variable(queryParameterReceiver(first));
            if (target == null || target != variable(queryParameterReceiver(second)))
                return false;
            List<?> statements = (List<?>)firstStatement.eContainer().eGet(firstStatement.eContainingFeature());
            int position = statements.indexOf(firstStatement);
            // В аргументах может находиться выполнение запроса или преобразование его текста.
            return position >= 0 && position + 1 < statements.size() && statements.get(position + 1) == secondStatement
                && EcoreUtil2.getAllContentsOfType(first, Invocation.class).isEmpty()
                && EcoreUtil2.getAllContentsOfType(second, Invocation.class).isEmpty();
        }
    }

    private static Method parameterMethod(Invocation invocation)
    {
        if (queryParameterReceiver(invocation) == null || !canComputeQueryModel(invocation))
            return null;
        return EcoreUtil2.getContainerOfType(invocation, Method.class);
    }

    /** Получатель из формы вызова. Тип запроса подтверждается при поиске его создания и текста. */
    public static Expression queryParameterReceiver(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return null;
        if (SET_PARAMETER_METHODS.contains(lower(access.getName())))
            return access.getSource();
        return isQueryParametersInsert(access) ? ((DynamicFeatureAccess)access.getSource()).getSource() : null;
    }

    static boolean isQueryParametersInsert(Invocation invocation)
    {
        return invocation.getMethodAccess() instanceof DynamicFeatureAccess access && isQueryParametersInsert(access);
    }

    private static boolean isQueryParametersInsert(DynamicFeatureAccess access)
    {
        return INSERT_METHODS.contains(lower(access.getName()))
            && access.getSource() instanceof DynamicFeatureAccess property
            && PARAMETERS_PROPERTIES.contains(lower(property.getName()));
    }

    private record ParameterSchema(QuerySchema schema, Map<String, String> names) {}
    private record ParameterText(StringLiteral literal, String text) {}

    private record ParameterTexts(List<ParameterText> candidates, boolean complete)
    {
        static ParameterTexts fromLiterals(Collection<StringLiteral> literals, boolean complete)
        {
            List<ParameterText> candidates = new ArrayList<>();
            for (StringLiteral literal : literals)
            {
                String text = queryText(literal);
                if (text == null)
                    complete = false;
                else if (text.indexOf('&') >= 0)
                    candidates.add(new ParameterText(literal, text));
            }
            return new ParameterTexts(List.copyOf(candidates), complete);
        }
    }

    private static boolean hasCompleteParameterNames(QuerySchema schema)
    {
        return schema != null && schema.eResource() instanceof XtextResource resource
            && resource.getParseResult() != null && !resource.getParseResult().hasSyntaxErrors()
            && !schema.getQueries().isEmpty();
    }

    static boolean hasCompleteQueryParameters(TypeItem item)
    {
        return item instanceof Type type && QUERY_PARAMETERS.equals(type.getName())
            && type.eAdapters().stream().anyMatch(CompleteQueryParameters.class::isInstance);
    }

    static boolean isPlatformQueryParameters(TypeItem item)
    {
        return QUERY_PARAMETERS.equals(McoreUtil.getTypeName(item)) && EcoreUtil.getURI(item).isPlatformPlugin();
    }

    private static final class CompleteQueryParameters extends AdapterImpl {}

    /** Имена параметров в порядке первого упоминания, включая табличные параметры. */
    private static Map<String, String> parameterNames(QuerySchema schema)
    {
        Map<String, String> names = new java.util.LinkedHashMap<>();
        for (ParameterExpression parameter : EcoreUtil2.getAllContentsOfType(schema, ParameterExpression.class))
        {
            String name = parameter.getName();
            if (name != null && name.startsWith("&")) //$NON-NLS-1$
                name = name.substring(1);
            if (name != null && !name.isBlank())
                names.putIfAbsent(lower(name), name);
        }
        return names;
    }

    /**
     * Колонки итогов ({@code ИТОГИ ПО}) запроса, результат которого — {@code expression}: замена
     * {@code ПостроительЗапроса.Измерения} ИР. Запрос — тот, чей результат возвращает {@code Выполнить()}
     * (последний в пакете без {@code ПОМЕСТИТЬ}). {@code null} — текст запроса не определён.
     * Вызывающий держит readOnly документа.
     */
    static List<String> totalColumnsOf(Expression expression)
    {
        Method method = expression == null ? null : EcoreUtil2.getContainerOfType(expression, Method.class);
        if (method == null)
            return null;
        try
        {
            Plan plan = new Plan(method, ""); //$NON-NLS-1$
            Shape shape = plan.shape(expression, Collections.newSetFromMap(new IdentityHashMap<>()));
            List<String> totals = shape != null && shape.kind.equals("QueryResult") //$NON-NLS-1$
                ? shape.results.get(0).totals : null;
            return totals;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    /**
     * Колонки результата запроса {@code expression} ({@code РезультатЗапроса.Колонки} ИР) с типами: имя (русское,
     * если есть) → типы. {@code null} — текст запроса не определён. Вызывающий держит readOnly документа.
     */
    static Map<String, List<TypeItem>> resultColumnsOf(Expression expression)
    {
        return resultColumnsOf(expression, "QueryResult", false); //$NON-NLS-1$
    }

    /** Полный набор полей выборки; {@code null}, если состав полей неизвестен целиком. */
    static Map<String, List<TypeItem>> selectionColumnsOf(Expression expression)
    {
        return resultColumnsOf(expression, "QueryResultSelection", true); //$NON-NLS-1$
    }

    private static Map<String, List<TypeItem>> resultColumnsOf(Expression expression, String kind, boolean requireComplete)
    {
        if (!canComputeQueryModel(expression))
            return null;
        Method method = expression == null ? null : EcoreUtil2.getContainerOfType(expression, Method.class);
        if (method == null)
            return null;
        try
        {
            Plan plan = new Plan(method, ""); //$NON-NLS-1$
            Shape shape = plan.shape(expression, Collections.newSetFromMap(new IdentityHashMap<>()));
            if (shape == null || !shape.kind.equals(kind) || shape.results.isEmpty()
                || !shape.results.get(0).ordinary)
                return null;
            Result result = shape.results.get(0);
            if (requireComplete && !completeSelectionFields(result))
                return null;
            Map<String, List<TypeItem>> columns = new java.util.LinkedHashMap<>();
            for (Field field : result.fields)
            {
                String name = field.nameRu != null && !field.nameRu.isBlank() ? field.nameRu : field.name;
                if (name != null && !name.isBlank())
                    columns.putIfAbsent(name, field.types != null ? field.types : List.of());
            }
            return columns;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    /** Имя колонки точки итогов: {@code ИТОГИ ПО Поле КАК Колонка} — колонка, иначе псевдоним или поле. */
    private static String totalColumnName(QuerySchemaTotalControlPoint point)
    {
        String name = point.getColumnName();
        QuerySchemaExpression expression = point.getExpression();
        if ((name == null || name.isBlank()) && expression != null)
        {
            name = expression.getAlias();
            if (name == null || name.isBlank())
            {
                ICompositeNode node = expression.getExpression() != null
                    ? NodeModelUtils.findActualNodeFor(expression.getExpression()) : null;
                String text = node != null ? NodeModelUtils.getTokenText(node).trim() : ""; //$NON-NLS-1$
                name = text.substring(text.lastIndexOf('.') + 1);
            }
        }
        return name == null ? "" : name.trim(); //$NON-NLS-1$
    }

    /**
     * Общий результат для автопроверки отдельного бандла. Подготовка схемы выполняется
     * один раз для текущей версии метода; проверка не меняет состояния типов BSL.
     */
    public static List<DynamicFeatureAccess> unknownFields(Module module, CancelIndicator cancellation)
    {
        boolean queryScopeOwner = beginOpenModuleCalculation(module);
        try
        {
            return unknownFieldsInScope(module, cancellation);
        }
        finally
        {
            endOpenModuleCalculation(queryScopeOwner);
        }
    }

    private static List<DynamicFeatureAccess> unknownFieldsInScope(Module module, CancelIndicator cancellation)
    {
        List<DynamicFeatureAccess> problems = new ArrayList<>();
        if (module == null || !(module.eResource() instanceof XtextResource)
            || !canComputeQueryModel(module))
            return List.of();
        Object lock = Global.invoke(module.eResource(), "getLock"); //$NON-NLS-1$
        if (lock == null)
        {
            return List.of();
        }
        synchronized (lock)
        {
            Session session = session(module.eResource(), true);
            dropStalePlans(session, module.allMethods());
            for (Method method : BslXtextDocumentHook.validationMethods(module))
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
                if (node == null)
                    continue;
                try
                {
                    Plan plan = session.plans.get(method);
                    String text = node.getText();
                    if (!current(plan, text))
                    {
                        session.plans.remove(method);
                        plan = new Plan(method, text);
                        plan.originsOnly = true;
                        try
                        {
                            // Без обращений к полям схемы для автопроверки не нужны.
                            if (!plan.hasQueryFieldAccess(cancellation))
                            {
                                continue;
                            }
                        }
                        finally
                        {
                            plan.originsOnly = false;
                        }
                        plan.cancellation = cancellation;
                        try
                        {
                            plan.prepare();
                        }
                        finally
                        {
                            plan.cancellation = CancelIndicator.NullImpl;
                        }
                        if (!plan.queries.isEmpty())
                            session.hasQueries = true;
                        session.plans.put(method, plan);
                        if (!plan.types.isEmpty())
                            scheduleTypesRefresh(module.eResource(), node.getOffset());
                    }
                    problems.addAll(plan.unknownFields(cancellation));
                }
                catch (QuerySchemaUnavailableException | PlatformTypeUnavailableException failure)
                {
                    // При следующем проходе план строится заново.
                    session.plans.remove(method);
                }
            }
        }
        return problems;
    }

    /** Вызывающий держит readOnly документа и блокировку перевязки ресурса. */
    static void refresh(Resource resource, int offset, Consumer<String> status,
        Predicate<Method> recompute)
        {
        if (!(resource instanceof XtextResource xtext))
            return;
        Method method = EcoreUtil2.getContainerOfType(
            BslNodeLookup.containedAt(new EObjectAtOffsetHelper(), xtext, offset), Method.class);
        if (method != null)
            refresh(session(resource, true), method, status, recompute, true, null);
    }

    /**
     * Досчёт планов всех методов одного AST. Вызывающий держит блокировку перевязки ресурса.
     */
    static boolean refreshModule(Resource resource, Module module, Predicate<Method> recompute,
        CancelIndicator cancellation)
    {
        Session session = session(resource, true);
        List<Method> methods = new ArrayList<>(module.allMethods());
        AppliedInitialQueryPlans applied = REUSE_INITIAL_EDITOR_QUERY_RESULTS ? session.appliedInitialPlans : null;
        session.appliedInitialPlans = null;
        if (applied != null && (!(resource instanceof XtextResource xtext) || applied.parse().get() != xtext.getParseResult()))
            applied = null;
        dropStalePlans(session, methods);
        boolean complete = true;
        for (Method method : methods)
        {
            if (cancellation.isCanceled())
                throw new OperationCanceledException();
            complete &= refresh(session, method, status -> {}, recompute, false, applied);
        }
        return complete;
    }

    private static boolean refresh(Session session, Method method, Consumer<String> status, Predicate<Method> recompute,
        boolean pruneStalePlans, AppliedInitialQueryPlans applied)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
        if (node == null)
            return true;
        String text = node.getText();
        Plan previous = session.plans.get(method);
        Map<Invocation, InitialQueryResult> installed = applied == null ? null : applied.byMethod().get(method);
        if (installed == null && previous != null && previous.complete && current(previous, text))
            return true;
        try
        {
            Plan plan = installed == null && current(previous, text) ? previous : new Plan(method, text);
            Map<Invocation, Shape> shapes = installed == null ? null : new IdentityHashMap<>();
            // Валидация могла уже подготовить план, не переустанавливая типы BSL.
            if (plan != previous)
                plan.prepare(shapes);
            if (!plan.queries.isEmpty())
                session.hasQueries = true;
            // В плане нет ссылок на другие методы: при частичном переразборе заменяется
            // только он. Старые методы удаляем, чтобы ресурс редактора их не удерживал.
            if (pruneStalePlans)
            {
                Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                if (module != null)
                    dropStalePlans(session, module.allMethods());
            }
            session.plans.put(method, plan);
            // Первичная установка уже получила именно эти результаты. Используем те же объекты
            // типов, чтобы позиции в плане и состояния EDT указывали на один набор колонок.
            if (installed != null && canReuseInitialResults(plan, shapes, installed, applied.metadata()))
            {
                plan.types.replaceAll((invocation, result) -> installed.get(invocation).types());
                plan.complete = true;
                return true;
            }
            if (installed != null || !plan.types.isEmpty() || previous != null && !previous.types.isEmpty())
            {
                status.accept("Расчёт типов результата запроса…"); //$NON-NLS-1$
                if (!recompute.test(method))
                    return false;
                BslDocCommentComputedTypes.bumpTypesGeneration();
            }
            plan.complete = true;
            return true;
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Не сохраняем неудачу как готовый результат: следующий запрос повторит расчёт.
            session.plans.remove(method);
            return false;
        }
    }

    private static boolean canReuseInitialResults(Plan plan, Map<Invocation, Shape> shapes,
        Map<Invocation, InitialQueryResult> installed, long installedMetadata)
    {
        if (plan.metadataGeneration != installedMetadata || !plan.types.keySet().equals(installed.keySet()))
            return false;
        for (var entry : installed.entrySet())
            if (!entry.getValue().shape().equals(shapes.get(entry.getKey())))
                return false;
        return installedMetadata == METADATA_GENERATION.get();
    }

    // ---- Досчёт плана после разбора правки открытого модуля ---------------------------------------

    /** Пауза после разбора правки до досчёта: серия правок склеивается в один досчёт. */
    private static final int EDIT_REFRESH_DELAY_MS = 500;
    private static final Map<IXtextDocument, EditRefresh> WATCHED_DOCUMENTS =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<IXtextDocument, OpeningRefresh> OPENING_REFRESHES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final class OpeningRefresh
    {
        volatile int caretOffset = -1;
        volatile Long preparedStamp;
        volatile boolean fallback;
    }

    static void registerOpeningQueryRefresh(IXtextDocument document)
    {
        OPENING_REFRESHES.putIfAbsent(document, new OpeningRefresh());
        Global.tempLog("bsl-opening-query-types", "registered module=" + document.getResourceURI());
    }

    /** Штатная проверка уже читает модель документа и ещё не передала её валидатору. */
    static void prepareOpeningQueryTypes(IXtextDocument document, XtextResource resource, CancelIndicator cancel)
    {
        OpeningRefresh opening = OPENING_REFRESHES.get(document);
        String scope = " module=" + document.getResourceURI();
        Global.tempLog("bsl-opening-query-types", "prepare registered=" + (opening != null)
            + " preparedStamp=" + (opening == null ? null : opening.preparedStamp)
            + " fallback=" + (opening != null && opening.fallback) + scope);
        if (opening == null || opening.preparedStamp != null || opening.fallback
            || !(document instanceof IDocumentExtension4 stamped))
            return;
        long stamp = stamped.getModificationStamp();
        var parse = resource.getParseResult();
        CancelIndicator stale = () -> cancel.isCanceled() || stamped.getModificationStamp() != stamp;
        boolean queryScope = beginOpenModuleCalculation(BslNodeLookup.rootAst(resource));
        try
        {
            if (stale.isCanceled() || parse == null || parse.getRootNode() == null
                || !parse.getRootNode().getText().equals(document.get()))
                throw new OperationCanceledException();
            boolean ready = BslNodeLookup.assistRead(() ->
            {
                if (!BslStructureInsertCommentTypes.refreshQueryTypesForModule(resource, stale, () -> {}))
                    return false;
                int offset = opening.caretOffset;
                if (offset >= 0)
                    BslStructureInsertCommentTypes.refreshQueryTypesForAssist(resource, offset, status -> {},
                        stale, () -> {});
                BslTempTableSessions.refreshDocument(document, resource,
                    offset < 0 ? new int[0] : new int[] { offset }, stale);
                return true;
            });
            if (stale.isCanceled() || resource.getParseResult() != parse)
                throw new OperationCanceledException();
            if (ready)
                opening.preparedStamp = stamp;
            Global.tempLog("bsl-opening-query-types", "prepared ready=" + ready + " stamp=" + stamp + scope);
        }
        catch (OperationCanceledException canceled)
        {
            Global.tempLog("bsl-opening-query-types", "canceled stamp=" + stamp + scope);
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Если подготовка не удалась, досчёт повторит старый фоновый путь.
            Global.tempLog("bsl-opening-query-types", "failed " + failure + scope);
        }
        finally
        {
            endOpenModuleCalculation(queryScope);
        }
        if (opening.preparedStamp == null)
        {
            opening.fallback = true;
            EditRefresh watcher = WATCHED_DOCUMENTS.get(document);
            if (watcher != null)
                watcher.modelChanged(resource);
        }
    }

    /**
     * План запросов метода под кареткой досчитывается в фоне после каждого разбора правки открытого модуля:
     * типы результатов запросов (поля выборки и выгрузки) оказываются в модели к любому чтению — списку из
     * UI-потока, премиям, подсказкам, переходам, — а не только у тех, кто досчитывает сам перед чтением.
     * Досчёт перед списком и наведением остаётся быстрым путём: при актуальном плане он возвращается сразу.
     * Изменивший типы досчёт перезапускает проверку модуля: она прошла после разбора, до плана.
     * UI-поток; слушатель ставится один раз на документ.
     */
    static void watchEditor(BslXtextEditor editor)
    {
        IXtextDocument document = editor == null ? null : editor.getDocument();
        ISourceViewer viewer = editor == null ? null : editor.getInternalSourceViewer();
        StyledText widget = viewer == null ? null : viewer.getTextWidget();
        if (document == null || widget == null || widget.isDisposed() || WATCHED_DOCUMENTS.containsKey(document))
            return;
        OpeningRefresh opening = OPENING_REFRESHES.get(document);
        if (opening != null)
            opening.caretOffset = viewer.getSelectedRange().x;
        EditRefresh refresh = new EditRefresh(editor, document, opening);
        WATCHED_DOCUMENTS.put(document, refresh);
        ContentAssistSessionReloader.editorValidationOpened(document);
        document.addModelListener(refresh);
        widget.addDisposeListener(event ->
        {
            document.removeModelListener(refresh);
            WATCHED_DOCUMENTS.remove(document);
            OPENING_REFRESHES.remove(document);
            ContentAssistSessionReloader.editorValidationClosed(document);
            refresh.closed = true;
            widget.getDisplay().timerExec(-1, refresh.fire);
            TypeRefreshJob job;
            synchronized (TYPE_REFRESH_JOBS)
            {
                job = TYPE_REFRESH_JOBS.remove(document);
                if (job != null)
                {
                    job.closed = true;
                    job.pending.clear();
                }
            }
            if (job != null)
                job.cancel();
        });
        // Модуль только открыт: разбор уже прошёл, своего события до первой правки не будет
        refresh.modelChanged(null);
    }

    /** Слушатель разбора одного открытого модуля. */
    private static final class EditRefresh implements IXtextModelListener
    {
        private final java.lang.ref.WeakReference<BslXtextEditor> editor;
        private final IXtextDocument document;
        private final OpeningRefresh opening;
        private final Runnable fire = this::fire;
        private volatile boolean closed;
        private volatile boolean editedAfterOpening;
        /**
         * Первый досчёт после открытия — по всем методам: тип в методе под кареткой может зависеть от
         * запроса в другом (параметр по вызову), а правки до сих пор не было.
         */
        private boolean wholeModule = true;

        EditRefresh(BslXtextEditor editor, IXtextDocument document, OpeningRefresh opening)
        {
            this.editor = new java.lang.ref.WeakReference<>(editor);
            this.document = document;
            this.opening = opening;
        }

        /** Xtext зовёт после разбора; здесь только перевзвод таймера на UI-потоке. */
        @Override
        public void modelChanged(XtextResource resource)
        {
            if (opening != null && !opening.fallback && !editedAfterOpening)
            {
                Long prepared = opening.preparedStamp;
                if (prepared == null || document instanceof IDocumentExtension4 stamped
                    && stamped.getModificationStamp() == prepared.longValue())
                    return;
                editedAfterOpening = true;
            }
            Display display = PlatformUI.isWorkbenchRunning() ? PlatformUI.getWorkbench().getDisplay() : null;
            if (display == null || display.isDisposed())
                return;
            if (Display.getCurrent() == display)
                restart(display, EDIT_REFRESH_DELAY_MS);
            else
                display.asyncExec(() -> restart(display, EDIT_REFRESH_DELAY_MS));
        }

        private void restart(Display display, int delayMs)
        {
            if (closed)
                return;
            display.timerExec(-1, fire);
            display.timerExec(delayMs, fire);
        }

        /** UI: при открытом списке досчёт делает сам список — откладываем; каретка — модельное смещение. */
        private void fire()
        {
            if (closed)
                return;
            BslXtextEditor current = editor.get();
            ISourceViewer viewer = current == null ? null : current.getInternalSourceViewer();
            StyledText widget = viewer == null ? null : viewer.getTextWidget();
            if (widget == null || widget.isDisposed())
                return;
            if (assistOpen(current))
            {
                restart(widget.getDisplay(), RELINK_ASSIST_RETRY_MS);
                return;
            }
            // Проверка модуля после разбора идёт раньше досчёта плана и ставит маркеры полей по штатным типам.
            Global.tempLog("bsl-opening-query-types", "schedule source=model-listener wholeModule=" + wholeModule
                + " registered=" + (opening != null)
                + " fallback=" + (opening != null && opening.fallback) + " module=" + document.getResourceURI());
            if (wholeModule && (opening == null || opening.fallback))
                scheduleTypesRefresh(document, WHOLE_MODULE, true);
            wholeModule = false;
            scheduleTypesRefresh(document, viewer.getSelectedRange().x, true);
        }
    }

    /**
     * Фоновый досчёт плана метода по смещению {@code offset} (модельному).
     * @param revalidate перезапустить проверку модуля, если досчёт изменил типы: маркеры ставились по старым
     */
    private static void scheduleTypesRefresh(IXtextDocument document, int offset, boolean revalidate)
    {
        synchronized (TYPE_REFRESH_JOBS)
        {
            if (!WATCHED_DOCUMENTS.containsKey(document))
                return;
            TypeRefreshJob job = TYPE_REFRESH_JOBS.get(document);
            boolean created = job == null;
            if (created)
            {
                job = new TypeRefreshJob(document);
                TYPE_REFRESH_JOBS.put(document, job);
            }
            job.pending.merge(Integer.valueOf(offset), Boolean.valueOf(revalidate), (a, b) -> a || b);
            if (created)
                job.schedule();
        }
    }

    private static final Map<IXtextDocument, TypeRefreshJob> TYPE_REFRESH_JOBS = new IdentityHashMap<>();

    /** Смещение-признак в очереди досчёта: все методы модуля. */
    private static final int WHOLE_MODULE = -1;

    /** Один читатель документа: запросы методов объединяются, одинаковые смещения не дублируются. */
    private static final class TypeRefreshJob extends Job
    {
        private final IXtextDocument document;
        private final Map<Integer, Boolean> pending = new java.util.LinkedHashMap<>();
        private boolean needsValidation;
        private volatile boolean closed;

        TypeRefreshJob(IXtextDocument document)
        {
            super("Комфорт: типы результатов запросов"); //$NON-NLS-1$
            this.document = document;
            setSystem(true);
            BackgroundJobsStatusLineHook.showSlowTypeJob(this, document.getResourceURI());
        }

        @Override
        protected IStatus run(IProgressMonitor monitor)
        {
            if (closed)
                return Status.CANCEL_STATUS;
            Map<Integer, Boolean> batch;
            synchronized (TYPE_REFRESH_JOBS)
            {
                batch = new java.util.LinkedHashMap<>(pending);
                pending.clear();
            }
            boolean retry = false;
            boolean completed = false;
            boolean drained = false;
            boolean[] typesUpdated = { false };
            Runnable onTypesUpdated = () -> typesUpdated[0] = true;
            try
            {
                if (closed || monitor.isCanceled())
                    return Status.CANCEL_STATUS;
                if (!ContentAssistSessionReloader.isModelCurrent(document))
                {
                    retry = true;
                    return Status.CANCEL_STATUS;
                }
                completed = Boolean.TRUE.equals(BslNodeLookup.compute(monitor,
                    () -> ContentAssistSessionReloader.readOnlyPeekAstLowPriority(document, monitor, resource ->
                {
                    if (closed || monitor.isCanceled() || !ContentAssistSessionReloader.isModelCurrent(document))
                        throw new org.eclipse.core.runtime.OperationCanceledException();
                    java.util.Set<Integer> offsets = new java.util.LinkedHashSet<>(batch.keySet());
                    if (offsets.remove(Integer.valueOf(WHOLE_MODULE)))
                        BslStructureInsertCommentTypes.refreshQueryTypesForModule(resource,
                            () -> closed || monitor.isCanceled(), onTypesUpdated);
                    for (Integer offset : offsets)
                    {
                        if (closed || monitor.isCanceled())
                            throw new org.eclipse.core.runtime.OperationCanceledException();
                        BslStructureInsertCommentTypes.refreshQueryTypesForAssist(resource, offset.intValue(),
                            status -> {}, () -> closed || monitor.isCanceled(), onTypesUpdated);
                    }
                    // Один обход литералов для всех методов пакета, под тем же чтением модели.
                    // Сеансы временных таблиц — только у методов под кареткой, не у всего модуля.
                    BslTempTableSessions.refreshDocument(document, resource, batch.keySet().stream()
                        .mapToInt(Integer::intValue).filter(offset -> offset != WHOLE_MODULE).toArray(),
                        () -> closed || monitor.isCanceled());
                    return Boolean.TRUE;
                })));
                if (closed || !completed || monitor.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                retry = true;
                return Status.CANCEL_STATUS;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Ошибка расчёта досчёта не отменяет задачу: следующий досчёт повторит попытку.
            }
            finally
            {
                needsValidation |= batch.containsValue(Boolean.TRUE) && typesUpdated[0];
                drained = finishBatch(batch, retry);
            }
            if (!closed && completed && drained && needsValidation)
            {
                Global.tempLog("bsl-opening-query-types", "restart-validation module=" + document.getResourceURI());
                ContentAssistSessionReloader.restartEditorValidation(document);
                needsValidation = false;
            }
            return Status.OK_STATUS;
        }

        private boolean finishBatch(Map<Integer, Boolean> batch, boolean retry)
        {
            synchronized (TYPE_REFRESH_JOBS)
            {
                if (closed)
                    pending.clear();
                else if (retry && WATCHED_DOCUMENTS.containsKey(document))
                    batch.forEach((offset, revalidate) -> pending.merge(offset, revalidate, (a, b) -> a || b));
                if (pending.isEmpty())
                {
                    TYPE_REFRESH_JOBS.remove(document, this);
                    return true;
                }
                // Job.schedule во время run назначает следующий проход после завершения.
                schedule(retry ? RELINK_ASSIST_RETRY_MS : 0L);
                return false;
            }
        }
    }

    /**
     * Проверка подготовила план метода с типами результатов, но в модель типы вносит только досчёт, а он
     * при открытии идёт лишь для метода под кареткой: остальные методы остаются со штатными типами и
     * ложными ошибками полей выборки до первого автодополнения. Досчёт запускается по открытому документу.
     */
    private static void scheduleTypesRefresh(Resource resource, int offset)
    {
        List<XtextDocument> documents = openDocuments(resource.getURI());
        Global.tempLog("bsl-opening-query-types", "schedule source=query-field-check offset=" + offset
            + " openDocuments=" + documents.size() + " module=" + resource.getURI());
        if (!documents.isEmpty())
            scheduleTypesRefresh(documents.get(0), offset, true);
    }

    /** Документы BSL с живым виджетом редактора, в том числе вложенного. */
    static List<XtextDocument> openDocuments()
    {
        synchronized (WATCHED_DOCUMENTS)
        {
            return WATCHED_DOCUMENTS.keySet().stream().filter(XtextDocument.class::isInstance)
                .map(XtextDocument.class::cast).toList();
        }
    }

    static List<XtextDocument> openDocuments(URI uri)
    {
        List<XtextDocument> documents = new ArrayList<>();
        synchronized (WATCHED_DOCUMENTS)
        {
            for (IXtextDocument document : WATCHED_DOCUMENTS.keySet())
                if (document instanceof XtextDocument xtext && uri.equals(xtext.getResourceURI()))
                    documents.add(xtext);
        }
        return documents;
    }

    /**
     * Убрать планы методов, которых уже нет в модуле. Методы — один раз в набор по ссылке:
     * {@code allMethods()} внутри условия строит список на каждый план — квадратично от числа методов
     * (18 с на проход по модулю БСП из 882 методов).
     */
    private static void dropStalePlans(Session session, Collection<? extends Method> methods)
    {
        Set<Method> live = Collections.newSetFromMap(new IdentityHashMap<>());
        live.addAll(methods);
        session.plans.keySet().removeIf(old -> !live.contains(old));
    }

    /** Одна сессия планов на ресурс: создание сериализовано между фоновыми расчётами. */
    private static final Object SESSION_CREATION_LOCK = new Object();

    private static Session session(Resource resource, boolean create)
    {
        if (resource == null)
            return null;
        for (var adapter : resource.eAdapters())
            if (adapter instanceof Session session)
                return session;
        if (!create)
            return null;
        // Создание сессии из разных фоновых расчётов: без общей блокировки в список адаптеров ресурса
        // добавляются две сессии, и половина планов теряется.
        synchronized (SESSION_CREATION_LOCK)
        {
            for (var adapter : resource.eAdapters())
                if (adapter instanceof Session session)
                    return session;
            Session session = new Session();
            resource.eAdapters().add(session);
            if (BslNodeLookup.rootAst(resource) instanceof Module module)
                watchMetadata(module);
            return session;
        }
    }

    static void invalidatePlans(Resource resource)
    {
        Session session = session(resource, false);
        if (session != null)
        {
            session.plans.clear();
            session.appliedInitialPlans = null;
        }
    }

    /**
     * Типы полей запроса зависят от представления данных (dbview), а не только от текста метода:
     * смена типа реквизита/измерения обязана сбросить готовые планы, иначе в выборке остаётся старый тип.
     */
    private static final AtomicLong METADATA_GENERATION = new AtomicLong();
    private static final Map<IBmModel, Boolean> WATCHED_MODELS =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final IBmAsyncEventListener METADATA_LISTENER = BslQueryResultTypes::onBmEvent;

    private static void watchMetadata(Module module)
    {
        IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
        IProject project = BslStructureInsertCommentTypes.projectOf(module);
        IBmModel model = models != null && project != null ? models.getModel(project) : null;
        boolean added = model != null && WATCHED_MODELS.putIfAbsent(model, Boolean.TRUE) == null;
        if (added)
            model.addAsyncEventListener(METADATA_LISTENER, BmEventFilter.changeFilter());
    }

    private static void onBmEvent(BmEvent event)
    {
        if (event.getChangeEvents() == null)
            return;
        // Поля запросов задаёт только представление данных (dbview): его строят таблицы,
        // доступные в запросах; обработки, отчёты, команды его не меняют.
        for (BmChangeEvent change : event.getChangeEvents().values())
            if (change.getObject() != null
                && change.getObject().eClass().getEPackage() == com._1c.g5.v8.dt.metadata.dbview.DbViewPackage.eINSTANCE)
            {
                METADATA_GENERATION.incrementAndGet();
                scheduleRelink(RELINK_DELAY_MS);
                return;
            }
    }

    /**
     * Привязки вызовов модуля после перестройки dbview ведут на удалённые объекты, и частичный
     * пересчёт типов падает. Открытые модули с запросами перевязываем, как после правки текста.
     */
    private static final int RELINK_DELAY_MS = 500;
    private static final int RELINK_ASSIST_RETRY_MS = 1000;
    private static final AtomicBoolean RELINK_PENDING = new AtomicBoolean();

    /**
     * Включено скрытие проблем базовой версии, и в модуле нет отличий от неё. Сервис отвечает
     * по строкам; у файла без отличий скрыта любая строка ({@code GitMarkerFilterManager.shouldSkipIssue}).
     */
    private static boolean unchangedFromBaseline(IXtextDocument document)
    {
        IGitMarkerFilterManager baseline = Global.getOsgiService(IGitMarkerFilterManager.class);
        if (baseline == null || !baseline.isFilterApplied() || !(document instanceof XtextDocument xtext))
            return false;
        URI uri = xtext.getResourceURI();
        if (uri == null)
            return false;
        // Строка Xtext начинается с единицы, как в BslNotifyingResourceValidator.
        for (int line = 1; line <= document.getNumberOfLines(); line++)
            if (!baseline.shouldSkipIssue(uri, line))
                return false;
        return true;
    }

    private static void scheduleRelink(int delayMs)
    {
        if (!PlatformUI.isWorkbenchRunning() || !RELINK_PENDING.compareAndSet(false, true))
            return;
        Display display = PlatformUI.getWorkbench().getDisplay();
        if (display.isDisposed())
        {
            RELINK_PENDING.set(false);
            return;
        }
        display.asyncExec(() -> display.timerExec(delayMs, BslQueryResultTypes::relinkOpenModules));
    }

    /**
     * Структуру данных могут править каждые пару секунд: активный модуль перевязываем сразу,
     * остальные открытые — через эту паузу после последнего изменения (или при их активации).
     */
    private static final int RELINK_INACTIVE_DELAY_MS = 5000;
    /** Открытые неактивные модули, ждущие перевязки по таймеру. */
    private static final Map<IXtextDocument, Boolean> INACTIVE_RELINK =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Runnable RELINK_INACTIVE = BslQueryResultTypes::relinkInactiveModules;

    /** UI: активный модуль — сразу, прочие открытые — по таймеру; при открытом списке автодополнения — позже. */
    private static void relinkOpenModules()
    {
        RELINK_PENDING.set(false);
        BslXtextEditor active = activeModuleEditor();
        if (assistOpen(active))
        {
            scheduleRelink(RELINK_ASSIST_RETRY_MS);
            return;
        }
        IXtextDocument activeDocument = active == null ? null : active.getDocument();
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
            for (IWorkbenchPage page : window.getPages())
                for (IEditorReference reference : page.getEditorReferences())
                {
                    BslXtextEditor editor = GetRef.getActiveBslEditor(reference.getEditor(false));
                    IXtextDocument document = editor == null ? null : editor.getDocument();
                    if (document != null && document != activeDocument)
                        INACTIVE_RELINK.put(document, Boolean.TRUE);
                }
        ensureActivationListener();
        if (!INACTIVE_RELINK.isEmpty())
        {
            // Каждое новое изменение отодвигает перевязку неактивных модулей.
            Display display = PlatformUI.getWorkbench().getDisplay();
            display.timerExec(-1, RELINK_INACTIVE);
            display.timerExec(RELINK_INACTIVE_DELAY_MS, RELINK_INACTIVE);
        }
        if (activeDocument != null)
        {
            INACTIVE_RELINK.remove(activeDocument);
            scheduleRelinkJob(List.of(activeDocument), false);
        }
    }

    /** UI: таймер неактивных модулей. */
    private static void relinkInactiveModules()
    {
        BslXtextEditor active = activeModuleEditor();
        List<IXtextDocument> documents;
        synchronized (INACTIVE_RELINK)
        {
            documents = new ArrayList<>(INACTIVE_RELINK.keySet());
        }
        if (active != null && documents.contains(active.getDocument()) && assistOpen(active))
        {
            PlatformUI.getWorkbench().getDisplay().timerExec(RELINK_ASSIST_RETRY_MS, RELINK_INACTIVE);
            return;
        }
        documents.forEach(INACTIVE_RELINK::remove);
        scheduleRelinkJob(documents, false);
    }

    /** UI: модуль в активном редакторе активной страницы (фокус может быть в панели). */
    private static BslXtextEditor activeModuleEditor()
    {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window == null ? null : window.getActivePage();
        return page == null ? null : GetRef.getActiveBslEditor(page.getActiveEditor());
    }

    private static boolean assistOpen(BslXtextEditor editor)
    {
        if (editor == null || !(editor.getInternalSourceViewer() instanceof SourceViewer viewer))
            return false;
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.forViewer(viewer);
        return reloader != null ? reloader.isCompletionOpeningOrVisible()
            : ContentAssistPopupSync.isPopupVisible(ContentAssistPatcher.getContentAssistant(viewer));
    }

    private static void scheduleRelinkJob(List<IXtextDocument> documents, boolean onActivation)
    {
        if (documents.isEmpty())
            return;
        Job job = new Job("Перевязка модулей после изменения структуры данных") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                for (IXtextDocument document : documents)
                {
                    if (monitor.isCanceled())
                        return Status.CANCEL_STATUS;
                    relink(document, onActivation);
                }
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    /** Модули без отличий от базовой версии: перевязка отложена до активации их редактора. */
    private static final Map<IXtextDocument, Boolean> DEFERRED_RELINK =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicBoolean ACTIVATION_LISTENER_INSTALLED = new AtomicBoolean();

    private static void deferUntilActivation(IXtextDocument document)
    {
        DEFERRED_RELINK.put(document, Boolean.TRUE);
        ensureActivationListener();
    }

    private static void ensureActivationListener()
    {
        if (!ACTIVATION_LISTENER_INSTALLED.compareAndSet(false, true))
            return;
        Display display = PlatformUI.getWorkbench().getDisplay();
        display.asyncExec(() ->
        {
            for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
                window.getPartService().addPartListener(ACTIVATION_LISTENER);
            PlatformUI.getWorkbench().addWindowListener(new org.eclipse.ui.IWindowListener()
            {
                @Override
                public void windowOpened(IWorkbenchWindow window)
                {
                    window.getPartService().addPartListener(ACTIVATION_LISTENER);
                }

                @Override
                public void windowActivated(IWorkbenchWindow window) {}

                @Override
                public void windowDeactivated(IWorkbenchWindow window) {}

                @Override
                public void windowClosed(IWorkbenchWindow window) {}
            });
        });
    }

    private static final IPartListener2 ACTIVATION_LISTENER = new IPartListener2()
    {
        @Override
        public void partActivated(IWorkbenchPartReference reference)
        {
            BslXtextEditor editor = GetRef.getActiveBslEditor(reference.getPart(false));
            IXtextDocument document = editor == null ? null : editor.getDocument();
            if (document == null)
                return;
            // Не ждём таймера неактивных: модуль стал активным. Перевязан ли он уже для
            // текущей версии структуры данных, relink проверит сам по сеансу ресурса.
            DEFERRED_RELINK.remove(document);
            INACTIVE_RELINK.remove(document);
            scheduleRelinkJob(List.of(document), true);
        }
    };

    private static void relink(IXtextDocument document, boolean onActivation)
    {
        if (!onActivation && unchangedFromBaseline(document))
        {
            deferUntilActivation(document);
            return;
        }
        long generation = METADATA_GENERATION.get();
        // Не modify: тот сериализует перевязанную модель в текст документа.
        Boolean relinked = document.readOnly(resource ->
        {
            Session session = session(resource, false);
            // В модуле без запросов перевязка не нужна.
            if (session == null || !session.hasQueries || session.relinkedGeneration == generation)
                return false;
            session.relinkedGeneration = generation;
            try
            {
                if (!BslStructureInsertCommentTypes.relinkModuleFully(resource))
                    return false;
                // Планы построены по прежним привязкам: следующий запрос пересчитает их.
                session.plans.clear();
                return true;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return false;
            }
        });
        // Перевязка не меняет текст, и проверку редактора никто не планирует: маркеры модуля
        // и отметка на вкладке остались бы по прежней структуре данных. Вне readOnly.
        if (Boolean.TRUE.equals(relinked) && document instanceof XtextDocument xtext)
        {
            xtext.checkAndUpdateAnnotations();
        }
    }

    /** План построен по тому же тексту метода и тем же метаданным. */
    private static boolean current(Plan plan, String text)
    {
        return plan != null && text.equals(plan.text) && plan.metadataGeneration == METADATA_GENERATION.get();
    }

    /** Общий адрес для команды определения, Ctrl+клика и ссылок в обеих подсказках. */
    static BslStructureInsertCommentTypes.PropertySourceTarget sourceTarget(
        com._1c.g5.v8.dt.mcore.Property property, BslDerivedPropertySource source, Module module)
    {
        Session session = session(module.eResource(), false);
        if (session == null || property.getName() == null)
            return null;
        for (Plan plan : session.plans.values())
        {
            if (!plan.method.getName().equalsIgnoreCase(source.getMethodName()))
                continue;
            ICompositeNode node = NodeModelUtils.findActualNodeFor(plan.method);
            if (node == null || !plan.text.equals(node.getText()))
                return null;
            return plan.sources.get(sourceKey(property.getName(), source.getLocalOffset()));
        }
        return null;
    }

    private static String sourceKey(String name, int localOffset)
    {
        return lower(name) + "/" + localOffset; //$NON-NLS-1$
    }

    /**
     * Штатная точка расширения строковых подсказок. Состав колонок берётся из типа
     * таблицы; место параметра определяется по штатной сигнатуре, без списка методов.
     * Сортировать обслуживает собственный провайдер EDT с направлениями сортировки.
     */
    public static final class ColumnProposals extends AbstractStringLiteralProposalProvider
    {
        @Override
        public boolean isAppropriate(Triple<EObject, List<Expression>, Integer> context)
        {
            return BslLiteralValues.measureStockColumnProposals(BslLiteralValues.ValidationPhase.COLUMN_APPLICABILITY,
                () -> !columnTables(context, BslLiteralValues.ValidationPhase.COLUMN_APPLICABILITY_TYPES).isEmpty());
        }

        @Override
        public List<Triple<String, String, IBslStringLiteralProposalImageProvider>> computeProposals(
            Triple<EObject, List<Expression>, Integer> context, String prefix,
            IScopeProvider scope, IIndexSlicePredicateService slices, boolean russian)
        {
            int tokenStart = prefix.lastIndexOf(',') + 1;
            while (tokenStart < prefix.length() && Character.isWhitespace(prefix.charAt(tokenStart)))
                tokenStart++;
            String typed = lower(prefix.substring(tokenStart));
            String before = "\"" + prefix.substring(0, tokenStart); //$NON-NLS-1$
            List<Type> tables = BslLiteralValues.measureStockColumnProposals(
                BslLiteralValues.ValidationPhase.COLUMN_PROPOSAL_TABLES,
                () -> columnTables(context, BslLiteralValues.ValidationPhase.COLUMN_PROPOSAL_TYPES));
            return BslLiteralValues.measureStockColumnProposals(BslLiteralValues.ValidationPhase.COLUMN_PROPOSAL_NAMES,
                () -> columnNames(tables, typed, before, russian));
        }

        private static List<Triple<String, String, IBslStringLiteralProposalImageProvider>> columnNames(
            List<Type> tables, String typed, String before, boolean russian)
        {
            var proposals = new ArrayList<Triple<String, String, IBslStringLiteralProposalImageProvider>>();
            Set<String> names = new java.util.LinkedHashSet<>();
            for (Type table : tables)
                for (TypeItem item : rowTypes(table))
                    if (item instanceof Type row && row.getContextDef() != null)
                        for (var property : row.getContextDef().allProperties())
                        {
                            if (property.isDependsOnMetadata())
                                continue;
                            String name = russian ? property.getNameRu() : property.getName();
                            if (name == null || name.isBlank())
                                name = property.getName();
                            if (name != null && lower(name).startsWith(typed) && names.add(lower(name)))
                                proposals.add(Tuples.create(before + name, name,
                                    IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER));
                        }
            return proposals;
        }

        private static List<Type> columnTables(Triple<EObject, List<Expression>, Integer> context,
            BslLiteralValues.ValidationPhase receiverTypesPhase)
        {
            EObject target = context.getFirst();
            int argument = context.getThird();
            boolean filterKeys = target instanceof OperatorStyleCreator;
            if (filterKeys)
            {
                OperatorStyleCreator creator = (OperatorStyleCreator) target;
                // Только список ключей непосредственно переданной структуры отбора.
                // Строковые значения (второй и следующие аргументы) сюда не попадают.
                if (argument != 0 || !"Structure".equals(McoreUtil.getTypeName(creator.getType())) //$NON-NLS-1$
                    || !(creator.eContainer() instanceof Invocation outer))
                    return List.of();
                argument = outer.getParams().indexOf(creator);
                target = outer;
            }
            if (!(target instanceof Invocation invocation)
                || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                || access.getSource() == null || argument < 0)
                return List.of();
            String name = lower(access.getName());
            if (name.equals("sort") || name.equals("сортировать")) //$NON-NLS-1$ //$NON-NLS-2$
                return List.of();
            // У вставки строки таблицы и коллекции строк дерева единственный параметр Index.
            if (name.equals("insert") || name.equals("вставить")) //$NON-NLS-1$ //$NON-NLS-2$
                return List.of();
            var rsp = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(invocation.eResource().getURI());
            Method method = EcoreUtil2.getContainerOfType(invocation, Method.class);
            if (method == null)
                return List.of();
            int parameterIndex = argument;
            List<Type> tables = new ArrayList<>();
            var receiverTypes = BslLiteralValues.measureStockColumnProposals(receiverTypesPhase,
                () -> rsp.get(TypesComputer.class).computeTypes(access.getSource(), method.environments()));
            for (TypeItem item : receiverTypes)
            {
                EObject resolved = EcoreUtil.resolve(item, invocation);
                if (!(resolved instanceof Type table) || table.eIsProxy()
                    || !Set.of("ValueTable", "ValueTree", "ValueTreeRowCollection") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        .contains(McoreUtil.getTypeName(table))
                    || table.getContextDef() == null || rowTypes(table).isEmpty())
                    continue;
                boolean columnParameter = table.getContextDef().allMethods().stream()
                    .filter(candidate -> name.equals(lower(candidate.getName()))
                        || name.equals(lower(candidate.getNameRu())))
                    .flatMap(candidate -> candidate.getParamSet().stream())
                    .filter(parameters -> parameterIndex < parameters.getParams().size())
                    .map(parameters -> parameters.getParams().get(parameterIndex))
                    .anyMatch(parameter -> filterKeys
                        ? "FilterParameters".equalsIgnoreCase(parameter.getName()) //$NON-NLS-1$
                        : "Columns".equalsIgnoreCase(parameter.getName()) //$NON-NLS-1$
                            || "Column".equalsIgnoreCase(parameter.getName())); //$NON-NLS-1$
                if (columnParameter)
                    tables.add(table);
            }
            return tables;
        }

        private static List<TypeItem> rowTypes(Type table)
        {
            var rows = "ValueTree".equals(McoreUtil.getTypeName(table)) //$NON-NLS-1$
                ? ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(table)
                : table.getCollectionElementTypes();
            return rows == null ? List.of() : rows.allTypes();
        }

        @Override
        public Collection<QualifiedName> getExportedName(
            Triple<EObject, List<Expression>, Integer> context, IScopeProvider scope)
        {
            return List.of();
        }

        @Override
        public List<IReferenceDescription> getReferenceDescriptions(
            Triple<EObject, List<Expression>, Integer> context, IScopeProvider scope)
        {
            return List.of();
        }

        @Override
        public boolean isCorrectValue(String value, Triple<EObject, List<Expression>, Integer> context,
            IScopeProvider scope, IIndexSlicePredicateService slices)
        {
            // Это дополнение списка, а не проверка значения строкового параметра.
            return true;
        }

        @Override
        public boolean hasHyperlinks(Triple<EObject, List<Expression>, Integer> context)
        {
            return false;
        }
    }

    private static final class Session extends AdapterImpl
    {
        final Map<Method, Plan> plans = new java.util.concurrent.ConcurrentHashMap<>();
        volatile InitialEditorQueryPlans initialEditorPlans;
        AppliedInitialQueryPlans appliedInitialPlans;
        boolean initialEditorPlansPrepared;
        /** В модуле разбирался текст запроса: его типы зависят от структуры данных. */
        volatile boolean hasQueries;
        /** Версия структуры данных, для которой модуль уже перевязан. */
        volatile long relinkedGeneration;
    }

    /** Версия метаданных, на которой получена схема запроса литерала. */
    private static final class SchemaGeneration extends AdapterImpl
    {
        final long generation;

        SchemaGeneration(long generation)
        {
            this.generation = generation;
        }

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == SchemaGeneration.class;
        }
    }

    /**
     * @param nested колонки вложенной таблицы запроса ({@code Поле.(Колонка1, Колонка2)}) или табличной части,
     *     выбранной целиком ({@code Справочник1.ТабличнаяЧасть}): значение поля — РезультатЗапроса; иначе null
     */
    private record Field(String name, String nameRu, List<TypeItem> types,
        URI literalUri, int offset, int length, Result nested)
    {
        Field(String name, String nameRu, List<TypeItem> types, URI literalUri, int offset, int length)
        {
            this(name, nameRu, types, literalUri, offset, length, null);
        }
    }
    /** @param totals колонки итогов {@code ИТОГИ ПО} в порядке уровней */
    private record Result(List<Field> fields, boolean ordinary, boolean dropped, List<String> totals,
        boolean columnsComplete, boolean singleAutomaticColumn)
    {
        Result(List<Field> fields, boolean ordinary, boolean dropped, List<String> totals, boolean columnsComplete)
        {
            this(fields, ordinary, dropped, totals, columnsComplete, false);
        }
    }
    private record Shape(String kind, List<Result> results, List<String> parameterNames)
    {
        Shape(String kind, List<Result> results)
        {
            this(kind, results, List.of());
        }
    }

    /** Схема значений хранится у коллекции Колонки вместе с её именованными членами. */
    private static final class QueryColumnSchema extends AdapterImpl
    {
        private final Result result;

        QueryColumnSchema(Result result)
        {
            this.result = result;
        }
    }

    static boolean hasCompleteQueryColumns(TypeItem item)
    {
        return completeNamedColumns(queryColumnSchema(item));
    }

    static boolean hasCompleteQueryMembers(TypeItem item)
    {
        if ("QueryResultSelection".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
            return completeSelectionFields(memberColumnSchema(item));
        return hasCompleteQueryParameters(item) || hasCompleteQueryColumns(item);
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition selectionComposition(TypeItem item)
    {
        return "QueryResultSelection".equals(McoreUtil.getTypeName(item)) //$NON-NLS-1$
            ? selectionComposition(memberColumnSchema(item)) : null;
    }

    private static DynamicFeatureAccessComputerHook.PropertyComposition selectionComposition(Result schema)
    {
        if (schema == null)
            return null;
        Set<String> names = new LinkedHashSet<>();
        Set<String> aliases = new LinkedHashSet<>();
        for (Field field : schema.fields)
            if (field.name != null && !field.name.isBlank())
            {
                names.add(field.nameRu == null || field.nameRu.isBlank() ? field.name : field.nameRu);
                aliases.add(field.name);
            }
        return new DynamicFeatureAccessComputerHook.PropertyComposition(List.copyOf(names), completeSelectionFields(schema),
            false, List.copyOf(aliases));
    }

    static boolean isQueryMemberType(TypeItem item)
    {
        String name = McoreUtil.getTypeName(item);
        return QUERY_PARAMETERS.equals(name) || "QueryResultColumnsCollection".equals(name) //$NON-NLS-1$
            || "QueryResultSelection".equals(name); //$NON-NLS-1$
    }

    private static boolean completeNamedColumns(Result schema)
    {
        return schema != null && schema.columnsComplete && !schema.fields.isEmpty()
            && schema.fields.stream().allMatch(field -> field.name != null && !field.name.isBlank());
    }

    private static boolean completeSelectionFields(Result schema)
    {
        return schema != null && schema.ordinary && schema.columnsComplete;
    }

    private static Result queryColumnSchema(TypeItem item)
    {
        return item != null && "QueryResultColumnsCollection".equals(McoreUtil.getTypeName(item)) //$NON-NLS-1$
            ? memberColumnSchema(item) : null;
    }

    private static Result memberColumnSchema(TypeItem item)
    {
        if (item instanceof Type type && !type.eIsProxy() && type.getContextDef() != null)
            for (var adapter : type.eAdapters())
                if (adapter instanceof QueryColumnSchema schema)
                    return schema.result;
        return null;
    }

    /** Готовая коллекция с проекцией, уже привязанная к свойству Колонки. */
    static Type queryResultColumnCollection(TypeItem item)
    {
        if (item instanceof Type type && !type.eIsProxy() && type.getContextDef() != null
            && "QueryResult".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
            for (Property property : type.getContextDef().getProperties())
                if ("Columns".equals(property.getName()) && property.getTypes().size() == 1 //$NON-NLS-1$
                    && property.getTypes().get(0) instanceof Type collection && queryColumnSchema(collection) != null)
                    return collection;
        return null;
    }

    private static Shape queryColumnsShape(Expression expression)
    {
        if (expression == null)
            return null;
        if (expression instanceof DynamicFeatureAccess access && !access.getFeatureEntries().isEmpty())
        {
            List<TypeItem> types = new ArrayList<>();
            for (var entry : access.getFeatureEntries())
            {
                if (!(entry.getFeature() instanceof Property property))
                    return null;
                types.addAll(property.getTypes());
            }
            Shape linked = queryColumnsShape(types);
            if (linked != null)
                return linked;
        }
        return queryColumnsShape(BslStructureInsertCommentTypes.readyExpressionTypes(expression,
            BslLiteralValues.memberValidationEnvironments(expression)));
    }

    private static Shape queryColumnsShape(List<TypeItem> types)
    {
        if (types == null)
            return null;
        Result result = null;
        for (TypeItem item : types)
        {
            Result candidate = queryColumnSchema(queryResultColumnCollection(item));
            if (candidate == null || result != null && !result.equals(candidate))
                return null;
            result = candidate;
        }
        return result == null ? null : new Shape("QueryResult", List.of(result)); //$NON-NLS-1$
    }

    private static boolean isQueryOperation(String name)
    {
        return "select".equals(name) || "выбрать".equals(name) || "unload".equals(name) || "выгрузить".equals(name); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    }

    private static Shape queryOperation(Invocation invocation, String name, Shape source)
    {
        if (source == null || !("QueryResult".equals(source.kind) || "QueryResultSelection".equals(source.kind))) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        if ("select".equals(name) || "выбрать".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return new Shape("QueryResultSelection", source.results); //$NON-NLS-1$
        if ("unload".equals(name) || "выгрузить".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
        {
            String kind = Plan.unloadKind(invocation, source.kind);
            if (kind != null)
                return new Shape(kind, source.results);
        }
        return null;
    }

    private record VirtualProjection(String text, long generation, WeakReference<QuerySchema> schema,
        Map<String, Collection<TypeItem>> fields) {}

    private static final class VirtualQuery extends AdapterImpl
    {
        private final AtomicBoolean calculating = new AtomicBoolean();
        private volatile VirtualProjection projection;

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == VirtualQuery.class;
        }
    }

    /** Проекция виртуального запроса. В модели БСЛ текст аргументов не меняется. */
    static Map<String, Collection<TypeItem>> virtualQueryFields(Invocation invocation, String text,
        Environments environments, Function<String, Type> platformType)
    {
        long generation = METADATA_GENERATION.get();
        var cache = (VirtualQuery)EcoreUtil.getExistingAdapter(invocation, VirtualQuery.class);
        VirtualProjection saved = cache == null ? null : cache.projection;
        if (saved != null && saved.generation == generation && saved.text.equals(text))
            return saved.fields;
        if (Display.getCurrent() != null || Boolean.TRUE.equals(QUERY_CACHE_ONLY.get()))
            return null;
        if (cache == null)
            synchronized (invocation.eAdapters())
            {
                cache = (VirtualQuery)EcoreUtil.getExistingAdapter(invocation, VirtualQuery.class);
                if (cache == null)
                {
                    cache = new VirtualQuery();
                    invocation.eAdapters().add(cache);
                }
            }
        if (!cache.calculating.compareAndSet(false, true))
            return null;
        try
        {
            saved = cache.projection;
            if (saved != null && saved.generation == generation && saved.text.equals(text))
                return saved.fields;
            var provider = Global.getOsgiService(IDependentQuerySchemaProvider.class);
            if (provider == null)
                return null;
            QuerySchema previous = saved == null ? null : saved.schema.get();
            if (previous != null)
            {
                cache.projection = null;
                provider.unload(previous);
            }
            QuerySchema schema = provider.getQuerySchema(invocation,
                com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.INVOCATION__PARAMS,
                (object, feature) -> text, Thread.currentThread()::isInterrupted);
            Map<String, Collection<TypeItem>> fields = new java.util.LinkedHashMap<>();
            if (schema != null && schema.eResource() instanceof XtextResource resource
                && resource.getErrors().isEmpty() && schema.getQueries().size() == 1
                && schema.getQueries().get(0) instanceof QuerySchemaSelectQuery select
                && select.getDbViewByThis() != null && !select.getDbViewByThis().eIsProxy())
            {
                var services = resource.getResourceServiceProvider();
                var computer = services.get(DerivedTypeComputerForDbViewQuery.class);
                var mapper = services.get(QlMapper.class);
                for (DbViewFieldDef selected : select.getDbViewByThis().getActualFields())
                    for (DbViewFieldDef field : resultFields(selected, resource))
                    {
                        Field column = Plan.schemaField(field, selected, select, mapper, computer, null, -1, 0);
                        String name = column.nameRu == null || column.nameRu.isBlank() ? column.name : column.nameRu;
                        if (name != null && !name.isBlank())
                        {
                            Type nested = column.nested == null ? null
                                : queryResultType(column.nested, environments, platformType);
                            fields.put(name, nested == null ? column.types : List.of(nested));
                        }
                    }
            }
            Map<String, Collection<TypeItem>> projection = fields.isEmpty() ? null : Collections.unmodifiableMap(fields);
            if (schema != null)
                cache.projection = new VirtualProjection(text, generation, new WeakReference<>(schema), projection);
            return projection;
        }
        catch (java.util.concurrent.CancellationException | OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
        finally
        {
            cache.calculating.set(false);
        }
    }

    /** Результат запроса с именованными колонками из проекции. */
    private static Type queryResultType(Result result, Environments environments, Function<String, Type> platformType)
    {
        Type resultType = platformType.apply("QueryResult"); //$NON-NLS-1$
        if (resultType == null)
            return null;
        Type collectionType = result.fields.isEmpty() ? null : platformType.apply("QueryResultColumnsCollection"); //$NON-NLS-1$
        Type columnType = collectionType == null ? null : platformType.apply("QueryResultColumn"); //$NON-NLS-1$
        if (columnType == null)
            return BslDocCommentTypeMerge.copyWithRefContext(resultType, environments, false);

        Type collection = BslDocCommentTypeMerge.copyWithRefContext(collectionType, environments, false);
        collection.setIndexAccessible(collectionType.isIndexAccessible());
        collection.setCollectionElementTypes(EcoreUtil.copy(collectionType.getCollectionElementTypes()));
        if (result.columnsComplete)
            stripColumnNameTemplate(collection);
        for (Field field : result.fields)
            if (field.name != null && !field.name.isBlank())
                collection.getContextDef().getProperties().add(namedColumn(field.name, field.nameRu, columnType));
        collection.eAdapters().add(new QueryColumnSchema(result));

        Type typed = BslDocCommentTypeMerge.copyWithRefContext(resultType, environments, false);
        ContextDefWithRefItem context = (ContextDefWithRefItem)typed.getContextDef();
        for (Property property : List.copyOf(context.getRefProperties()))
            if ("Columns".equals(property.getName())) //$NON-NLS-1$
            {
                Property columns = EcoreUtil.copy(property);
                TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                container.getTypes().add(collection);
                columns.setTypeContainer(container);
                context.getRefProperties().remove(property);
                context.getProperties().add(columns);
                return typed;
            }
        return resultType;
    }

    private static DerivedProperty namedColumn(String name, String nameRu, Type columnType)
    {
        DerivedProperty property = McoreFactory.eINSTANCE.createDerivedProperty();
        property.setName(name);
        property.setNameRu(nameRu == null || nameRu.isBlank() ? name : nameRu);
        property.setReadable(true);
        property.setWritable(false);
        property.setEnvironments(Environments.ALL);
        TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
        container.getTypes().add(columnType);
        property.setTypeContainer(container);
        return property;
    }

    private static final class QuerySchemaUnavailableException extends IllegalStateException
    {
        private static final long serialVersionUID = 1L;

        QuerySchemaUnavailableException()
        {
            super("Query schema unavailable"); //$NON-NLS-1$
        }
    }

    private static final class PlatformTypeUnavailableException extends IllegalStateException
    {
        private static final long serialVersionUID = 1L;

        PlatformTypeUnavailableException(String name)
        {
            super("Platform type unavailable: " + name); //$NON-NLS-1$
        }
    }

    private static final class Plan
    {
        final Method method;
        final String text;
        final long metadataGeneration = METADATA_GENERATION.get();
        final Map<Invocation, List<TypeItem>> types = new IdentityHashMap<>();
        final Map<StringLiteral, List<Result>> queries = new IdentityHashMap<>();
        /** Коллекции колонок по виду результата. Ключ — результат из кэша плана, не модуль. */
        final Map<Result, Map<String, Type>> namedColumnCollections = new IdentityHashMap<>();
        final Map<String, BslStructureInsertCommentTypes.PropertySourceTarget> sources = new java.util.HashMap<>();
        final List<SimpleStatement> assignments;
        private List<Invocation> methodInvocations;
        private Map<SimpleStatement, AssignmentRange> validationAssignmentRanges;
        List<StaticFeatureAccess> staticAccesses;
        final Map<String, Set<String>> nativeProperties = new java.util.HashMap<>();
        boolean complete;
        boolean originsOnly;
        CancelIndicator cancellation = CancelIndicator.NullImpl;

        Plan(Method method, String text)
        {
            this(method, text, BslIndexTimings.collect(method, "query-types", SimpleStatement.class));
        }

        Plan(Method method, String text, List<SimpleStatement> assignments)
        {
            this.method = method;
            this.text = text;
            this.assignments = assignments;
        }

        void prepare()
        {
            prepare(null);
        }

        void prepare(Map<Invocation, Shape> shapes)
        {
            prepare(invocations(), shapes);
        }

        private List<Invocation> invocations()
        {
            if (methodInvocations == null)
                methodInvocations = BslIndexTimings.collect(method, "query-types", Invocation.class);
            return methodInvocations;
        }

        void prepare(List<Invocation> invocations, Map<Invocation, Shape> shapes)
        {
            methodInvocations = invocations;
            for (Invocation invocation : invocations)
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (!mayHaveQueryType(invocation))
                    continue;
                Shape shape = shape(invocation, Collections.newSetFromMap(new IdentityHashMap<>()));
                // Строки выводит штатная система типов из общего типа таблицы.
                if (shape == null || shape.kind.equals("ValueTableRow")) //$NON-NLS-1$
                    continue;
                Type type = resultType(shape);
                if (type != null)
                {
                    types.put(invocation, List.of(type));
                    if (shapes != null)
                        shapes.put(invocation, shape);
                }
            }
        }

        boolean hasQueryFieldAccess(CancelIndicator indicator)
        {
            // При обходе ссылок одни и те же присваивания проверяются многократно.
            // Абсолютные смещения действительны только в пределах текущего обхода AST.
            validationAssignmentRanges = new IdentityHashMap<>();
            cancellation = indicator;
            try
            {
                for (DynamicFeatureAccess access : EcoreUtil2.getAllContentsOfType(method, DynamicFeatureAccess.class))
                {
                    if (indicator.isCanceled())
                        throw new org.eclipse.core.runtime.OperationCanceledException();
                    if (access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                        continue;
                    Shape source = shape(access.getSource(), Collections.newSetFromMap(new IdentityHashMap<>()));
                    if (source != null && source.kind.equals("QueryResultSelection")) //$NON-NLS-1$
                        return true;
                }
                return false;
            }
            finally
            {
                cancellation = CancelIndicator.NullImpl;
                validationAssignmentRanges = null;
            }
        }

        List<DynamicFeatureAccess> unknownFields(CancelIndicator indicator)
        {
            List<DynamicFeatureAccess> problems = new ArrayList<>();
            for (DynamicFeatureAccess access : EcoreUtil2.getAllContentsOfType(method, DynamicFeatureAccess.class))
            {
                if (indicator.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (access.getName() == null || access.getName().isBlank()
                    || access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                    continue;
                var composition = selectionComposition(selectionSchema(access.getSource()));
                if (composition == null || !composition.missing(access.getName()))
                    continue;
                String name = lower(access.getName());
                if (!nativeProperties.computeIfAbsent("QueryResultSelection", kind -> //$NON-NLS-1$
                    {
                        Set<String> names = new java.util.HashSet<>();
                        for (var property : baseType(kind).getContextDef().allProperties())
                        {
                            names.add(lower(property.getName()));
                            names.add(lower(property.getNameRu()));
                        }
                        return names;
                    }).contains(name))
                    problems.add(access);
            }
            return problems;
        }

        private Result selectionSchema(Expression expression)
        {
            Shape source = shape(expression, Collections.newSetFromMap(new IdentityHashMap<>()));
            // Выгруженная таблица может менять состав колонок, а выборка запроса неизменяема.
            if (source == null || !"QueryResultSelection".equals(source.kind) || source.results.size() != 1) //$NON-NLS-1$
                return null;
            return source.results.get(0);
        }

        private Shape shape(Expression expression, Set<EObject> visiting)
        {
            if (expression == null || !visiting.add(expression))
                return null;
            try
            {
                Variable variable = variable(expression);
                if (variable != null)
                {
                    if (hasLoopWrite(variable, expression, false))
                        return null;
                    SimpleStatement assignment = lastAssignment(variable, expression, false, -1);
                    if (assignment != null && dominates(assignment, expression))
                        return shape(assignment.getRight(), visiting);
                    // Строка цикла наследует неизвестность колонок коллекции.
                    return loopCollection(variable, expression, visiting);
                }
                // Имя без единственной привязки к объявлению: то же присваивание, что у выгрузки.
                if (expression instanceof StaticFeatureAccess access)
                {
                    SimpleStatement assignment = lastAssignmentByName(access);
                    if (assignment != null && dominates(assignment, expression))
                        return shape(assignment.getRight(), visiting);
                }
                // Временная таблица менеджера: М.Таблицы["Вт"], М.Таблицы.Найти("Вт") (issue 889)
                if (BslTempTableSessions.isTempTableExpression(expression))
                    return tempTable(expression);
                if (expression instanceof IndexAccess index)
                    return indexed(shape(index.getSource(), visiting), index.getIndex(), visiting);
                // Вложенное поле выборки — результат запроса, строки выгруженной таблицы — таблица значений.
                if (expression instanceof DynamicFeatureAccess fieldAccess && fieldAccess.getName() != null)
                {
                    String featureName = lower(fieldAccess.getName());
                    Shape owner = shape(fieldAccess.getSource(), visiting);
                    // Строки выгруженного дерева — тот же состав колонок, включая неизвестность.
                    if (owner != null && owner.kind.equals("ValueTree") //$NON-NLS-1$
                        && (featureName.equals("строки") || featureName.equals("rows"))) //$NON-NLS-1$ //$NON-NLS-2$
                        return owner;
                    if (owner == null || owner.results.size() != 1
                        || !(owner.kind.equals("QueryResultSelection") || owner.kind.equals("ValueTableRow"))) //$NON-NLS-1$ //$NON-NLS-2$
                        return queryColumnsShape(fieldAccess);
                    String fieldName = lower(fieldAccess.getName());
                    for (Field field : owner.results.get(0).fields)
                        if (field.nested != null && (fieldName.equals(lower(field.name)) || fieldName.equals(lower(field.nameRu))))
                            return new Shape(owner.kind.equals("ValueTableRow") ? "ValueTable" : "QueryResult", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                List.of(field.nested));
                    return null;
                }
                if (!(expression instanceof Invocation invocation)
                    || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
                    return null;
                String name = lower(access.getName());
                if (FIND_PARAMETERS_METHODS.contains(name))
                {
                    if (originsOnly || Boolean.TRUE.equals(QUERY_CACHE_ONLY.get()) || !invocation.getParams().isEmpty())
                        return null;
                    ParameterSchema parameters = completeParameterSchema(invocation);
                    return parameters == null ? null
                        : new Shape(QUERY_PARAMETERS, List.of(), List.copyOf(parameters.names().values()));
                }
                if (name.equals("execute") || name.equals("выполнить") //$NON-NLS-1$ //$NON-NLS-2$
                    || name.equals("executebatch") || name.equals("выполнитьпакет")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    if (!invocation.getParams().isEmpty())
                        return null;
                    int position = start(invocation);
                    Expression text = queryTextExpression(access.getSource(), invocation, position, false);
                    Expression textSource = queryTextCopySource(text);
                    Expression replacedText = replacedTextSource(textSource);
                    StringLiteral literal = queryTextLiteral(replacedText == null ? textSource : replacedText, false);
                    if (literal == null)
                        return null;
                    List<Result> results = originsOnly
                        ? List.of(new Result(List.of(), true, false, List.of(), false)) : query(literal);
                    if (results.isEmpty())
                        return null;
                    // При строковой замене выше разобран исходный шаблон. Даже явно названное
                    // поле шаблона может быть заменено целым списком колонок.
                    boolean templateProjection = replacedText != null;
                    boolean automaticProjection = !templateProjection && results.stream().anyMatch(Result::singleAutomaticColumn)
                        && hasQueryTextReplacement(access.getSource(), invocation, end(text), position);
                    if (templateProjection || automaticProjection)
                        results = results.stream().map(result -> result.columnsComplete()
                            && (templateProjection || result.singleAutomaticColumn())
                            ? new Result(result.fields, result.ordinary, result.dropped, result.totals, false) : result)
                            .toList();
                    if ("ИзменитьЯзыкВНезависимыхРегистрахСведений".equals(method.getName())
                        && literal.eResource() != null && literal.eResource().getURI() != null
                        && literal.eResource().getURI().toString().endsWith("/CommonModules/МультиязычностьСервер/Module.bsl"))
                        Global.tempLog("bsl-unstable-query-columns", "module=" + literal.eResource().getURI()
                            + " executeOffset=" + position + " templateProjection=" + templateProjection
                            + " automaticProjection=" + automaticProjection
                            + " columnsComplete=" + results.stream().map(Result::columnsComplete).toList());
                    if (name.equals("execute") || name.equals("выполнить")) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        Result result = results.get(results.size() - 1);
                        for (int i = results.size() - 1; i >= 0; i--)
                            if (results.get(i).ordinary)
                            {
                                result = results.get(i);
                                break;
                            }
                        return single(result);
                    }
                    return new Shape("Array", results); //$NON-NLS-1$
                }
                Shape source = shape(access.getSource(), visiting);
                if (source == null)
                    return unloadByParameter(invocation, name);
                if ((name.equals("get") || name.equals("получить")) && invocation.getParams().size() == 1) //$NON-NLS-1$ //$NON-NLS-2$
                    return indexed(source, invocation.getParams().get(0), visiting);
                if ((name.equals("getdata") || name.equals("получитьданные")) && invocation.getParams().isEmpty() //$NON-NLS-1$ //$NON-NLS-2$
                    && source.kind.equals("QueryTempTable")) //$NON-NLS-1$
                    return new Shape("QueryResult", source.results); //$NON-NLS-1$
                return queryOperation(invocation, name, source);
            }
            finally
            {
                visiting.remove(expression);
            }
        }

        /** Временная таблица менеджера ({@code ВременнаяТаблицаЗапроса} ИР) — поля {@code ПолучитьДанные()}. */
        private Shape tempTable(Expression expression)
        {
            if (originsOnly)
                return new Shape("QueryTempTable", List.of(new Result(List.of(), true, false, List.of(), false))); //$NON-NLS-1$
            BslTempTableSessions.Table table = BslTempTableSessions.tempTable(expression, cancellation);
            if (table == null)
                return null;
            List<Field> fields = new ArrayList<>();
            for (BslTempTableSessions.Column column : table.columns())
            {
                var target = column.target();
                fields.add(new Field(column.name(), column.name(),
                    column.type() == null ? List.of() : List.copyOf(column.type().getTypes()),
                    target == null ? null : target.uri(), target == null ? -1 : target.offset(),
                    target == null ? 0 : target.length()));
            }
            return new Shape("QueryTempTable", List.of(new Result(List.copyOf(fields), true, false, List.of(), true))); //$NON-NLS-1$
        }

        /** Источник выгрузки планом не прослежен: вид берётся из текста параметра {@code Выгрузить}. */
        private Shape unloadByParameter(Invocation invocation, String name)
        {
            if ((!name.equals("unload") && !name.equals("выгрузить")) || invocation.getParams().isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            String kind = iterationKind(argumentText(invocation.getParams().get(0)));
            if (kind == null)
                return null;
            return new Shape(kind, List.of(new Result(List.of(), true, false, List.of(), false)));
        }

        /**
         * {@code ВычислитьРезультатЗапросаВыгрузить} ИР: без параметра и
         * {@code ОбходРезультатаЗапроса.Прямой} — таблица значений, иначе дерево.
         * У выборки параметра обхода нет.
         */
        private static String unloadKind(Invocation invocation, String sourceKind)
        {
            if (!"QueryResult".equals(sourceKind) || invocation.getParams().isEmpty()) //$NON-NLS-1$
                return invocation.getParams().isEmpty() ? "ValueTable" : null; //$NON-NLS-1$
            String first = argumentText(invocation.getParams().get(0));
            if (first.isEmpty()
                || first.equalsIgnoreCase("ОбходРезультатаЗапроса.Прямой") //$NON-NLS-1$
                || first.equalsIgnoreCase("QueryResultIteration.Linear")) //$NON-NLS-1$
                return "ValueTable"; //$NON-NLS-1$
            return "ValueTree"; //$NON-NLS-1$
        }

        private static String argumentText(Expression expression)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(expression);
            return node == null ? "" : node.getText().replaceAll("\\s+", ""); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private Shape indexed(Shape source, Expression index, Set<EObject> visiting)
        {
            if (source == null)
                return null;
            Integer position = integerValue(index, visiting);
            if (source.kind.equals("ValueTree")) //$NON-NLS-1$
                return source;
            if (position == null)
                return null;
            if (source.kind.equals("ValueTable") && position >= 0) //$NON-NLS-1$
                return new Shape("ValueTableRow", source.results); //$NON-NLS-1$
            if (!source.kind.equals("Array")) //$NON-NLS-1$
                return null;
            // Происхождение поля не зависит от номера запроса: размер пакета здесь фиктивный.
            if (originsOnly)
                return single(source.results.get(0));
            return position < 0 || position >= source.results.size() ? null
                : single(source.results.get(position));
        }

        /**
         * Номер запроса в пакете (issue 1159): литерал, {@code Количество()}/{@code ВГраница()}
         * массива результатов и арифметика из этих значений, в том числе через переменную
         * ({@code РезультатПакета[КоличествоРезультатов - 2]}). Размер — число запросов текста,
         * включая {@code ПОМЕСТИТЬ} и {@code УНИЧТОЖИТЬ}.
         */
        private Integer integerValue(Expression expression, Set<EObject> visiting)
        {
            if (expression == null || !visiting.add(expression))
                return null;
            try
            {
                if (expression instanceof NumberLiteral number)
                    return literalInteger(number);
                if (expression instanceof UnaryExpression unary)
                    return unaryInteger(unary, visiting);
                if (expression instanceof BinaryExpression binary)
                    return binaryInteger(binary, visiting);
                Integer bound = collectionBound(expression, visiting);
                if (bound != null)
                    return bound;
                Variable variable = variable(expression);
                if (variable == null || hasLoopWrite(variable, expression, false))
                    return null;
                SimpleStatement assignment = lastAssignment(variable, expression, false, -1);
                return assignment == null || !dominates(assignment, expression)
                    ? null : integerValue(assignment.getRight(), visiting);
            }
            finally
            {
                visiting.remove(expression);
            }
        }

        private static Integer literalInteger(NumberLiteral number)
        {
            try
            {
                long value = Long.parseLong(String.join("", number.getValue())); //$NON-NLS-1$
                return value >= 0 && value <= Integer.MAX_VALUE ? (int)value : null;
            }
            catch (NumberFormatException ignored)
            {
                return null;
            }
        }

        private Integer unaryInteger(UnaryExpression unary, Set<EObject> visiting)
        {
            Integer operand = integerValue(unary.getOperand(), visiting);
            if (operand == null)
                return null;
            try
            {
                if (unary.getOperation() == UnaryOperation.PLUS)
                    return operand;
                if (unary.getOperation() == UnaryOperation.MINUS)
                    return Math.negateExact(operand);
            }
            catch (ArithmeticException ignored)
            {
                return null;
            }
            return null;
        }

        private Integer binaryInteger(BinaryExpression binary, Set<EObject> visiting)
        {
            Integer left = integerValue(binary.getLeft(), visiting);
            Integer right = integerValue(binary.getRight(), visiting);
            if (left == null || right == null)
                return null;
            try
            {
                BinaryOperation operation = binary.getOperation();
                if (operation == BinaryOperation.PLUS)
                    return Math.addExact(left, right);
                if (operation == BinaryOperation.MINUS)
                    return Math.subtractExact(left, right);
                if (operation == BinaryOperation.MULTIPLY)
                    return Math.multiplyExact(left, right);
                if (operation == BinaryOperation.DIVIDE)
                    return right != 0 && left % right == 0 ? left / right : null;
                if (operation == BinaryOperation.MODULO)
                    return right > 0 && left >= 0 ? left % right : null;
            }
            catch (ArithmeticException ignored)
            {
                return null;
            }
            return null;
        }

        /** {@code Количество()}/{@code Count()} и {@code ВГраница()}/{@code UBound()} массива пакета. */
        private Integer collectionBound(Expression expression, Set<EObject> visiting)
        {
            if (!(expression instanceof Invocation invocation)
                || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                || !invocation.getParams().isEmpty())
                return null;
            String name = lower(access.getName());
            boolean count = name.equals("count") || name.equals("количество"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean bound = name.equals("ubound") || name.equals("вграница"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!count && !bound)
                return null;
            Shape owner = shape(access.getSource(), visiting);
            if (owner == null || !owner.kind.equals("Array")) //$NON-NLS-1$
                return null;
            int size = owner.results.size();
            return bound ? size - 1 : size;
        }

        private Shape single(Result result)
        {
            return new Shape(result.dropped ? "Undefined" : "QueryResult", List.of(result)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private StringLiteral queryLiteral(Expression expression, Invocation execute, boolean strictQueryText)
        {
            return queryLiteral(expression, execute, start(execute), strictQueryText);
        }

        private StringLiteral queryLiteral(Expression expression, Invocation use, int position, boolean strictQueryText)
        {
            return queryTextLiteral(queryTextExpression(expression, use, position, strictQueryText), strictQueryText);
        }

        private Expression queryTextExpression(Expression expression, Invocation use, int position, boolean strictQueryText)
        {
            Variable variable = variable(expression);
            SimpleStatement creation = variable == null ? null : lastAssignment(variable, position, false, -1, false);
            if (creation != null && !dominates(creation, use))
                return null;
            if (variable != null && (hasLoopWrite(variable, use, position, false, false)
                || hasLoopWrite(variable, use, position, true, strictQueryText)
                || escaped(variable, creation, position, strictQueryText)))
                return null;
            Expression constructor = creation == null ? expression : creation.getRight();
            OperatorStyleCreator creator = constructor instanceof OperatorStyleCreator created
                && "Query".equals(McoreUtil.getTypeName(created.getType())) ? created : null; //$NON-NLS-1$
            // Запрос из функции («Запрос = Главный2()», issue 889): текст — только присваиванием после неё
            if (creator == null && (variable == null || creation == null || !BslTempTableSessions.returnsQuery(constructor)))
                return null;
            if (variable != null)
            {
                SimpleStatement textAssignment = lastAssignment(variable, position, true, end(creation), strictQueryText);
                if (textAssignment != null)
                    return dominates(textAssignment, use) ? textAssignment.getRight() : null;
            }
            return creator != null && creator.getParams().size() == 1 ? creator.getParams().get(0) : null;
        }

        /** Копия хранит значение источника на момент присваивания. */
        private Expression queryTextCopySource(Expression expression)
        {
            Expression source = expression;
            for (Variable target = variable(source); target != null; target = variable(source))
            {
                SimpleStatement assignment = lastAssignment(target, source, false, -1);
                if (assignment == null || !dominates(assignment, source) || hasLoopWrite(target, source, false))
                    break;
                Expression value = assignment.getRight();
                if (value instanceof StringLiteral || replacedTextSource(value) != null)
                    return value;
                if (variable(value) == null)
                    break;
                source = value;
            }
            return source == expression ? expression : null;
        }

        private Expression replacedTextSource(Expression expression)
        {
            if (expression instanceof Invocation call
                && call.getMethodAccess() instanceof StaticFeatureAccess access && call.getParams().size() == 3
                && ("СтрЗаменить".equalsIgnoreCase(access.getName()) || "StrReplace".equalsIgnoreCase(access.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                && access.getFeatureEntries().stream().noneMatch(entry -> entry.getFeature() instanceof Method))
                return call.getParams().get(0);
            return null;
        }

        /** Исходный полный текст переменной; последующие преобразования строки не вычисляем. */
        private StringLiteral queryTextLiteral(Expression expression, boolean strictQueryText)
        {
            if (expression instanceof StringLiteral literal)
                return literal;
            Variable target = variable(expression);
            if (target == null)
            {
                return null;
            }
            if (strictQueryText)
            {
                SimpleStatement last = lastAssignment(target, expression, false, -1);
                return last != null && dominates(last, expression) && !hasLoopWrite(target, expression, false)
                    && last.getRight() instanceof StringLiteral literal ? literal : null;
            }
            SimpleStatement last = null;
            for (SimpleStatement assignment : assignments)
            {
                if (!(assignment.getRight() instanceof StringLiteral)
                    || variable(assignment.getLeft()) != target || end(assignment) > start(expression))
                    continue;
                if (last == null || start(assignment) > start(last))
                    last = assignment;
            }
            return last != null && dominates(last, expression) ? (StringLiteral)last.getRight() : null;
        }

        /**
         * Только однозначное присваивание до использования. Запись в соседней ветви
         * не выбирается по текстовому смещению: если она могла изменить значение,
         * результат не определяем. Конкатенацию и вызовы не вычисляем.
         */
        private SimpleStatement lastAssignment(Variable target, EObject use, boolean queryText, int after)
        {
            return lastAssignment(target, use, queryText, after, false);
        }

        private SimpleStatement lastAssignment(Variable target, EObject use, boolean queryText, int after,
            boolean strictQueryText)
        {
            return lastAssignment(target, start(use), queryText, after, strictQueryText);
        }

        private SimpleStatement lastAssignment(Variable target, int position, boolean queryText, int after,
            boolean strictQueryText)
        {
            SimpleStatement last = null;
            int lastStart = -1;
            for (SimpleStatement assignment : assignments)
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (assignment.getRight() == null)
                    continue;
                AssignmentRange range = validationAssignmentRanges == null ? null
                    : validationAssignmentRanges.computeIfAbsent(assignment, AssignmentRange::of);
                if ((range == null ? end(assignment) : range.end()) > position)
                    continue;
                int assignmentStart = range == null ? start(assignment) : range.start();
                if (assignmentStart <= after)
                    continue;
                Expression left = assignment.getLeft();
                if (queryText)
                {
                    if (!isQueryText(left, target))
                        continue;
                    if (!strictQueryText && passesQueryText(assignment, target))
                        continue;
                }
                else if (variable(left) != target)
                    continue;
                if (last == null || assignmentStart > lastStart)
                {
                    last = assignment;
                    lastStart = assignmentStart;
                }
            }
            return last;
        }

        private record AssignmentRange(int start, int end)
        {
            private static AssignmentRange of(SimpleStatement assignment)
            {
                ICompositeNode node = NodeModelUtils.findActualNodeFor(assignment);
                return node == null ? new AssignmentRange(-1, -1)
                    : new AssignmentRange(node.getOffset(), node.getEndOffset());
            }
        }

        /** Для модели запроса {@code Запрос.Текст = Ф(..., Запрос.Текст, ...)} сохраняет исходный текст. */
        private boolean passesQueryText(SimpleStatement assignment, Variable target)
        {
            if (!(assignment.getRight() instanceof Invocation invocation))
                return false;
            return invocation.getParams().stream().anyMatch(argument -> isQueryText(argument, target));
        }

        private boolean isQueryText(Expression expression, Variable target)
        {
            return expression instanceof DynamicFeatureAccess access
                && ("text".equalsIgnoreCase(access.getName()) || "текст".equalsIgnoreCase(access.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                && variable(access.getSource()) == target;
        }

        /** Поздняя запись в теле цикла достигает использования на следующей итерации. */
        private boolean hasLoopWrite(Variable target, EObject use, boolean queryText)
        {
            return hasLoopWrite(target, use, start(use), queryText, false);
        }

        private boolean hasLoopWrite(Variable target, EObject use, int position, boolean queryText, boolean strictQueryText)
        {
            for (EObject parent = use.eContainer(); parent != null && parent != method; parent = parent.eContainer())
            {
                if (!(parent instanceof LoopStatement))
                    continue;
                for (SimpleStatement assignment : assignments)
                {
                    if (assignment.getRight() == null || start(assignment) <= position
                        || !EcoreUtil.isAncestor(parent, assignment))
                        continue;
                    Expression left = assignment.getLeft();
                    if (!queryText && variable(left) == target)
                        return true;
                    if (queryText && isQueryText(left, target)
                        && (strictQueryText || !passesQueryText(assignment, target)))
                        return true;
                }
            }
            return false;
        }

        /**
         * Переменная цикла: колонки строки те же, что у коллекции, в том числе когда они неизвестны.
         */
        private Shape loopCollection(Variable variable, Expression use, Set<EObject> visiting)
        {
            for (EObject container = use; container != null; container = container.eContainer())
            {
                if (!(container instanceof ForEachStatement loop))
                    continue;
                if (variable(loop.getVariableAccess()) != variable)
                    continue;
                return shape(loop.getCollection(), visiting);
            }
            return null;
        }

        /**
         * Присваивание запроса другой переменной допускает изменение его текста по другой ссылке.
         * Передачу запроса или его текста в параметры вызовов не проверяем.
         */
        private boolean escaped(Variable target, SimpleStatement creation, int position, boolean strictQueryText)
        {
            if (staticAccesses == null)
                staticAccesses = BslIndexTimings.collect(method, "query-types", StaticFeatureAccess.class);
            for (StaticFeatureAccess access : staticAccesses)
            {
                if (variable(access) != target || start(access) <= end(creation) || end(access) >= position)
                    continue;
                SimpleStatement assignment = EcoreUtil2.getContainerOfType(access, SimpleStatement.class);
                if (assignment != null && assignment.getRight() == access)
                    return true;
                if (strictQueryText && access.eContainer() instanceof Invocation call
                    && call.getParams().contains(access))
                    return true;
            }
            return false;
        }

        /**
         * Выгрузка, значение которой сейчас в этом выражении: переменная ведёт к правой части
         * присваивания, индекс и {@code Получить}/{@code Найти} — к своей таблице.
         */
        private Invocation unloadInvocation(Expression expression, Set<EObject> visiting)
        {
            if (expression == null || !visiting.add(expression))
                return null;
            try
            {
                Variable variable = variable(expression);
                if (variable != null && hasLoopWrite(variable, expression, false))
                    return null;
                if (variable != null)
                {
                    SimpleStatement assignment = lastAssignment(variable, expression, false, -1);
                    if (assignment != null && dominates(assignment, expression))
                        return unloadInvocation(assignment.getRight(), visiting);
                }
                if (expression instanceof StaticFeatureAccess access)
                {
                    SimpleStatement assignment = lastAssignmentByName(access);
                    return assignment == null || !dominates(assignment, expression)
                        ? null : unloadInvocation(assignment.getRight(), visiting);
                }
                if (expression instanceof IndexAccess index)
                    return unloadInvocation(index.getSource(), visiting);
                if (expression instanceof Invocation invocation
                    && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                {
                    String name = lower(access.getName());
                    if (name.equals("unload") || name.equals("выгрузить")) //$NON-NLS-1$ //$NON-NLS-2$
                        return invocation;
                    if (name.equals("get") || name.equals("получить") //$NON-NLS-1$ //$NON-NLS-2$
                        || name.equals("find") || name.equals("найти") //$NON-NLS-1$ //$NON-NLS-2$
                        || name.equals("chooserow") || name.equals("выбратьстроку")) //$NON-NLS-1$ //$NON-NLS-2$
                        return unloadInvocation(access.getSource(), visiting);
                    return null;
                }
                if (expression instanceof DynamicFeatureAccess access)
                    return unloadInvocation(access.getSource(), visiting);
                return null;
            }
            finally
            {
                visiting.remove(expression);
            }
        }

        /** То же, что {@link #lastAssignment}, когда у обращения ещё нет единственной привязки к переменной. */
        private SimpleStatement lastAssignmentByName(StaticFeatureAccess use)
        {
            String name = use.getName();
            if (name == null || name.isBlank())
                return null;
            SimpleStatement last = null;
            int lastStart = -1;
            int position = start(use);
            for (SimpleStatement assignment : assignments)
            {
                if (assignment.getRight() == null || end(assignment) > position)
                    continue;
                if (!(assignment.getLeft() instanceof StaticFeatureAccess left)
                    || !name.equalsIgnoreCase(left.getName()))
                    continue;
                int assignmentStart = start(assignment);
                if (last == null || assignmentStart > lastStart)
                {
                    last = assignment;
                    lastStart = assignmentStart;
                }
            }
            return last;
        }

        /** Присваивание и использование проходят через один список операторов одной ветви. */
        private boolean dominates(Statement preceding, EObject use)
        {
            for (EObject statement = preceding; statement.eContainer() != null; statement = statement.eContainer())
            {
                if (!(statement instanceof Statement) || !statement.eContainingFeature().isMany())
                    continue;
                for (EObject current = use; current != null; current = current.eContainer())
                    if (current.eContainer() == statement.eContainer()
                        && current.eContainingFeature() == statement.eContainingFeature())
                        return true;
                return false;
            }
            return false;
        }

        private List<Result> query(StringLiteral literal)
        {
            List<Result> cached = queries.get(literal);
            if (cached != null)
            {
                return cached;
            }
            if (Boolean.TRUE.equals(QUERY_CACHE_ONLY.get()))
                return List.of();
            DefaultStringLiteralTextProvider textProvider = new DefaultStringLiteralTextProvider(literal);
            QuerySchema schema = literalSchema(literal, cancellation);
            if (schema == null || schema.eResource() == null)
            {
                throw new QuerySchemaUnavailableException();
            }
            // Временные таблицы других пакетов менеджера и таблицы-параметры (issue 889)
            BslTempTableSessions.enrich(schema.eResource(), BslTempTableSessions.compute(literal, cancellation));
            // DependentModelProvider.createDependentModel уже вызывает
            // EcoreUtil2.resolveLazyCrossReferences перед возвратом схемы.
            if (!schema.eResource().getErrors().isEmpty())
            {
                queries.put(literal, List.of());
                return List.of();
            }
            DerivedTypeComputerForDbViewQuery computer =
                ((XtextResource)schema.eResource()).getResourceServiceProvider()
                    .get(DerivedTypeComputerForDbViewQuery.class);
            QlMapper mapper = ((XtextResource)schema.eResource()).getResourceServiceProvider().get(QlMapper.class);
            int firstLine = NodeModelUtils.findNodesForFeature(literal,
                com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.STRING_LITERAL__LINES).get(0).getOffset();
            URI literalUri = EcoreUtil.getURI(literal);
            List<Result> results = new ArrayList<>();
            for (var query : schema.getQueries())
            {
                List<Field> fields = new ArrayList<>();
                List<String> totals = new ArrayList<>();
                boolean columnsComplete = false;
                if (query instanceof QuerySchemaSelectQuery select && select.getPlacementTable() == null)
                {
                    columnsComplete = hasCompleteProjection(select);
                    for (QuerySchemaTotalControlPoint point : select.getTotalControlPoints())
                    {
                        String name = totalColumnName(point);
                        if (!name.isEmpty())
                            totals.add(name);
                    }
                    var view = select.getDbViewByThis();
                    if (view == null || view.eIsProxy())
                        throw new IllegalStateException("Query result fields unavailable"); //$NON-NLS-1$
                    for (DbViewFieldDef selected : view.getActualFields())
                    for (DbViewFieldDef field : resultFields(selected, (XtextResource)schema.eResource()))
                    {
                        int offset;
                        int length;
                        INode source = fieldNode(selected, select, mapper);
                        var location = source == null ? null : textProvider.getLocation(source.getOffset());
                        var endLocation = source == null ? null : textProvider.getLocation(source.getEndOffset());
                        offset = location == null ? -1 : firstLine + location.getSecond();
                        length = location == null || endLocation == null ? 0
                            : endLocation.getSecond() - location.getSecond();
                        fields.add(schemaField(field, selected, select, mapper, computer, literalUri, offset, length));
                    }
                }
                // Сохраняем место УНИЧТОЖИТЬ/ПОМЕСТИТЬ в пакете. Его колонки
                // не равны колонкам SELECT: их здесь не подставляем.
                boolean singleAutomaticColumn = columnsComplete && fields.size() == 1
                    && ("Поле1".equalsIgnoreCase(fields.get(0).nameRu) || "Field1".equalsIgnoreCase(fields.get(0).name)) //$NON-NLS-1$ //$NON-NLS-2$
                    && query instanceof QuerySchemaSelectQuery select && hasAutomaticProjection(select);
                results.add(new Result(List.copyOf(fields),
                    query instanceof QuerySchemaSelectQuery select && select.getPlacementTable() == null,
                    query instanceof com._1c.g5.v8.dt.ql.model.QuerySchemaDropTableQuery, List.copyOf(totals),
                    columnsComplete, singleAutomaticColumn));
            }
            cached = List.copyOf(results);
            queries.put(literal, cached);
            return cached;
        }

        private static Field schemaField(DbViewFieldDef field, DbViewFieldDef selected, QuerySchemaSelectQuery select,
            QlMapper mapper, DerivedTypeComputerForDbViewQuery computer, URI literalUri, int offset, int length)
        {
            TypeDescription type = computer.getFieldType(field).getFirst();
            return new Field(field.getName(), field.getNameRu(), type == null ? List.of() : List.copyOf(type.getTypes()),
                literalUri, offset, length,
                field instanceof DbViewNestedTableFromQuery nestedTable
                    ? nestedResult(nestedTable, computer, literalUri, offset, length)
                    : field == selected ? tableResult(selected, select, mapper, computer, literalUri, offset, length)
                        : null);
        }

        /** Автоколонка может пройти через ВЫБРАТЬ * из вложенного запроса. */
        private boolean hasAutomaticProjection(QuerySchemaSelectQuery select)
        {
            return !select.getOperators().isEmpty() && select.getOperators().stream().allMatch(operator -> {
                if (operator.getSelectFields().size() != 1)
                    return false;
                QuerySchemaExpression field = operator.getSelectFields().get(0);
                if (!(field.getExpression() instanceof StarExpression))
                    return field.isComputeAlias() && !(field.getExpression() instanceof CommonExpression);
                if (operator.getSources().size() != 1)
                    return false;
                QuerySchemaSource source = operator.getSources().get(0);
                return source.getJoins().isEmpty() && source.getSource() instanceof QuerySchemaNestedQuery nested
                    && nested.getQuery() != null && hasAutomaticProjection(nested.getQuery());
            });
        }

        /** EDT строит dbview результата даже для звёздочки из неизвестного источника. */
        private boolean hasCompleteProjection(QuerySchemaSelectQuery select)
        {
            boolean complete = true;
            for (QuerySchemaOperator operator : select.getOperators())
            {
                if (operator.getSelectFields().stream().noneMatch(field -> field.getExpression() instanceof StarExpression))
                    continue;
                List<DbViewDef> sources = operator.getDbViewByFrom();
                boolean resolved = !sources.isEmpty() && sources.stream().allMatch(this::hasKnownStarSource);
                complete &= resolved;
            }
            return complete;
        }

        private boolean hasKnownStarSource(DbViewDef source)
        {
            // EDT раскрывает обычную звёздочку только по DbViewFromQuery.
            if (!(source instanceof DbViewFromQuery) || source.eIsProxy())
                return false;
            EObject origin = source.getMdObject();
            if (origin instanceof QuerySchemaNestedQuery nested)
                return nested.getQuery() != null && hasCompleteProjection(nested.getQuery());
            if (!(origin instanceof AbstractQuerySchemaTable reference))
                return false;
            DbViewElement table = reference.getComputeDbView();
            if (table == null)
                table = reference.getTableDbView();
            if (!(table instanceof Table) || table.eIsProxy() || table instanceof UnresolvedDbView)
                return false;
            if (table instanceof DbViewDescriptionTempTable temporary)
                return BslTempTableSessions.hasKnownColumns(temporary);
            return true;
        }

        /** Колонки вложенной таблицы запроса — как обычный результат: из него строится РезультатЗапроса поля. */
        private static Result nestedResult(DbViewNestedTableFromQuery nested,
            DerivedTypeComputerForDbViewQuery computer, URI literalUri, int offset, int length)
        {
            return columnsResult(nested.getActualFields(), computer, literalUri, offset, length);
        }

        /**
         * Табличная часть, выбранная целиком ({@code Справочник1.ТабличнаяЧасть}), — тоже вложенная таблица:
         * в результате запроса это РезультатЗапроса, после {@code Выгрузить()} — ТаблицаЗначений.
         * Колонки берём из dbview табличной части, которую находим по ссылкам модели запроса
         * (itemDbView выражения и dbview таблицы из FROM). Только чтение: расчёт производных данных
         * здесь запускать нельзя — проверка модулей после него ставит сама себя заново и зацикливается (#985).
         */
        private static Result tableResult(DbViewFieldDef field, QuerySchemaSelectQuery select, QlMapper mapper,
            DerivedTypeComputerForDbViewQuery computer, URI literalUri, int offset, int length)
        {
            if (field == null)
                return null;
            for (EObject source : mapper.getSourceObjects(field))
            {
                CommonExpression expression = source instanceof QuerySchemaExpression schemaExpression
                    && schemaExpression.getExpression() instanceof CommonExpression common ? common : null;
                DbViewElement dbView = expression == null ? null : tableDbView(expression, select);
                Result result = dbView instanceof DbViewFieldTableDef table
                    ? columnsResult(fields(table), computer, literalUri, offset, length) : null;
                if (result != null)
                    return result;
            }
            return null;
        }

        /** dbview последней части выражения ({@code ТабличнаяЧасть93} в {@code Справочник1.ТабличнаяЧасть93}). */
        private static DbViewElement tableDbView(CommonExpression expression, QuerySchemaSelectQuery select)
        {
            if (expression == null)
                return null;
            if (expression instanceof SinglePartCommonExpression single)
            {
                DbViewElement item = single.getItemDbView();
                return item != null ? item : fromTableDbView(select, single.getContent());
            }
            if (!(expression instanceof MultiPartCommonExpression multi))
                return expression.getItemDbView();
            DbViewElement found = fieldByName(tableDbView(multi.getSourceTable(), select), multi.getContent());
            return found != null ? found
                : fieldByName(fromTableDbView(select, headName(expression)), multi.getContent());
        }

        /** Самое левое имя выражения — имя или псевдоним таблицы из FROM. */
        private static String headName(CommonExpression expression)
        {
            CommonExpression current = expression;
            while (current instanceof MultiPartCommonExpression multi)
                current = multi.getSourceTable();
            return current == null ? null : current.getContent();
        }

        /** Таблица из FROM по её имени или псевдониму — ссылка {@code tableDbView} заполняется расчётом схемы. */
        private static DbViewElement fromTableDbView(QuerySchemaSelectQuery select, String alias)
        {
            if (select == null || alias == null || alias.isBlank())
                return null;
            for (QuerySchemaOperator operator : select.getOperators())
            for (QuerySchemaSource source : allSources(operator))
            {
                if (source.getSource() instanceof QuerySchemaTable queryTable && queryTable.getTable() != null)
                {
                    AbstractQuerySchemaTable target = queryTable.getTable();
                    String name = queryTable.getAlias() == null ? target.getTableName() : queryTable.getAlias();
                    if (name == null || !name.equalsIgnoreCase(alias))
                        continue;
                    // У таблицы-результата запроса ссылка на таблицу пуста, заполнена вычисленная (#1028).
                    DbViewElement dbView = target.getTableDbView();
                    return dbView != null ? dbView : target.getComputeDbView();
                }
                // Источник-вложенный запрос: его dbview лежит в списке оператора и ссылается на сам источник.
                if (source.getSource() == null || !alias.equalsIgnoreCase(source.getSource().getAlias()))
                    continue;
                for (DbViewDef dbView : operator.getDbViewByFrom())
                    if (dbView.getMdObject() == source || dbView.getMdObject() == source.getSource())
                        return dbView;
            }
            return null;
        }

        /** Источники FROM с учётом соединений: {@code ИЗ A ЛЕВОЕ СОЕДИНЕНИЕ B КАК Псевдоним}. */
        private static List<QuerySchemaSource> allSources(QuerySchemaOperator operator)
        {
            List<QuerySchemaSource> sources = new ArrayList<>();
            for (QuerySchemaSource source : operator.getSources())
                addSource(source, sources);
            return sources;
        }

        private static void addSource(QuerySchemaSource source, List<QuerySchemaSource> sources)
        {
            if (source == null)
                return;
            sources.add(source);
            for (AbstractQuerySchemaQuerySourceJoin join : source.getJoins())
                if (join instanceof QuerySchemaQuerySourceJoin sourceJoin)
                    addSource(sourceJoin.getSource(), sources);
        }

        private static DbViewElement fieldByName(DbViewElement element, String content)
        {
            DbViewElement found = nameIn(fields(element), content);
            // Часть выражения — ссылочное поле: следующая идёт по полям его типа
            // ({@code Ссылка.ФункциональныеОпции}), а не по полям таблицы.
            return found != null ? found : nameIn(typeFields(element), content);
        }

        /** Поля таблицы dbview: у результата запроса они лежат в актуальных, а не в собственных (#1028). */
        private static List<DbViewFieldDef> fields(DbViewElement element)
        {
            if (!(element instanceof Table table))
                return List.of();
            return table instanceof DbViewFromQuery fromQuery ? fromQuery.getActualFields() : table.getFields();
        }

        /** Поля типа поля dbview — табличные части ссылочного типа, прочитанные из метаданных. */
        private static List<DbViewFieldDef> typeFields(DbViewElement element)
        {
            if (!(element instanceof DbViewFieldDef field) || field.getType() == null)
                return List.of();
            try
            {
                return DbViewUtil.getFields(field, field);
            }
            catch (RuntimeException | AssertionError error)
            {
                return List.of();
            }
        }

        private static DbViewElement nameIn(List<DbViewFieldDef> fields, String content)
        {
            if (content == null || content.isBlank())
                return null;
            for (DbViewFieldDef candidate : fields)
                if (content.equalsIgnoreCase(candidate.getName())
                    || content.equalsIgnoreCase(candidate.getNameRu()))
                    return candidate;
            return null;
        }

        private static Result columnsResult(List<DbViewFieldDef> columnsSource,
            DerivedTypeComputerForDbViewQuery computer, URI literalUri, int offset, int length)
        {
            List<Field> columns = new ArrayList<>();
            for (DbViewFieldDef column : columnsSource)
            {
                TypeDescription type = computer.getFieldType(column).getFirst();
                columns.add(new Field(column.getName(), column.getNameRu(),
                    type == null ? List.of() : List.copyOf(type.getTypes()), literalUri, offset, length,
                    column instanceof DbViewNestedTableFromQuery deeper
                        ? nestedResult(deeper, computer, literalUri, offset, length) : null));
            }
            return new Result(List.copyOf(columns), true, false, List.of(), true);
        }

        /** НайтиПараметры читает текст, присвоенный к моменту этого вызова. */
        private ParameterSchema completeParameterSchema(Invocation invocation)
        {
            DynamicFeatureAccess access = (DynamicFeatureAccess)invocation.getMethodAccess();
            Expression receiver = access.getSource();
            StringLiteral literal = queryLiteral(receiver, invocation, true);
            return literal != null && !hasQueryTextReplacement(receiver, invocation, -1, Integer.MAX_VALUE)
                ? completeParameterSchema(literal, queryText(literal)) : null;
        }

        private ParameterSchema completeParameterSchema(StringLiteral literal, String text)
        {
            try
            {
                QuerySchema schema = literalSchema(literal, text, cancellation);
                return hasCompleteParameterNames(schema) ? new ParameterSchema(schema, parameterNames(schema)) : null;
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

        /** Для каждого выполнения берём текст на момент этого выполнения. */
        private ParameterTexts parameterQueryLiterals(Invocation use)
        {
            Expression receiver = queryParameterReceiver(use);
            Variable target = variable(receiver);
            int limit = target == null ? end(method) : parameterQueryEnd(target, use);
            List<Invocation> executions = target == null ? List.of() : parameterExecutions(target, use, limit);
            if (executions.isEmpty())
            {
                StringLiteral literal = parameterQueryLiteral(receiver, target, use, null, limit);
                return literal == null ? new ParameterTexts(List.of(), false)
                    : ParameterTexts.fromLiterals(List.of(literal), true);
            }
            Set<StringLiteral> literals = new java.util.LinkedHashSet<>();
            boolean complete = true;
            for (Invocation execution : executions)
            {
                StringLiteral literal = parameterQueryLiteral(receiver, target, use, execution, limit);
                complete &= literal != null;
                if (literal != null)
                    literals.add(literal);
            }
            return ParameterTexts.fromLiterals(literals, complete);
        }

        private StringLiteral parameterQueryLiteral(Expression receiver, Variable target, Invocation use,
            Invocation execution, int limit)
        {
            int before = execution == null ? limit : start(execution);
            StringLiteral literal = queryLiteral(receiver, execution == null ? use : execution, before, true);
            int after = literal == null || target == null ? -1 : end(lastAssignment(target, before, true, -1, true));
            return literal != null && hasQueryTextReplacement(receiver, use, after, before) ? null : literal;
        }

        /** Конец метода или первое переприсваивание переменной другому значению. */
        private int parameterQueryEnd(Variable target, Invocation use)
        {
            int limit = end(method);
            int after = end(use);
            for (SimpleStatement assignment : assignments)
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (assignment.getRight() == null || variable(assignment.getLeft()) != target)
                    continue;
                int position = start(assignment);
                if (position >= after && position < limit)
                    limit = position;
            }
            return limit;
        }

        private List<Invocation> parameterExecutions(Variable target, Invocation use, int limit)
        {
            if (!(executionStatement(use) instanceof Statement setter) || end(use) < 0)
                return List.of();
            int after = end(use);
            List<Invocation> executions = new ArrayList<>();
            for (Invocation call : invocations())
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (!(call.getMethodAccess() instanceof DynamicFeatureAccess access)
                    || !BslTempTableSessions.isQueryExecution(access.getName()) || variable(access.getSource()) != target)
                    continue;
                int position = start(call);
                if (position < after || position >= limit
                    || !(executionStatement(call) instanceof Statement statement)
                    || !(dominates(statement, use) || dominates(setter, call)))
                    continue;
                executions.add(call);
            }
            return executions;
        }

        private boolean hasQueryTextReplacement(Expression receiver, Invocation use, int after, int before)
        {
            Variable target = variable(receiver);
            if (target == null)
                return false;
            int useStart = start(use);
            SimpleStatement creation = lastAssignment(target, use, false, -1);
            int creationEnd = Math.max(end(creation), after);
            List<Expression> replacements = new ArrayList<>();
            List<Statement> boundaries = new ArrayList<>();
            for (Invocation call : invocations())
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (call.getMethodAccess() instanceof DynamicFeatureAccess access && call.getParams().isEmpty()
                    && BslTempTableSessions.isQueryExecution(access.getName()) && variable(access.getSource()) == target)
                {
                    if (start(call) > useStart && executionStatement(call) instanceof SimpleStatement statement)
                        boundaries.add(statement);
                }
                else if (replacesQueryText(call, target) && start(call) >= creationEnd)
                    replacements.add(call);
            }
            for (SimpleStatement assignment : assignments)
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (isQueryText(assignment.getLeft(), target)
                    && assignment.getRight() instanceof BinaryExpression binary
                    && concatenatesQueryText(binary, target) && start(binary) >= creationEnd)
                    replacements.add(binary);
            }
            if (replacements.isEmpty())
                return false;

            boundaries.addAll(EcoreUtil2.getAllContentsOfType(method, ReturnStatement.class));
            for (Expression replacement : replacements)
            {
                int position = start(replacement);
                // Выполнение или возврат закрывают интервал только на пути к этой замене.
                boolean pastBoundary = boundaries.stream().anyMatch(boundary -> end(boundary) <= position
                    && dominates(boundary, replacement));
                SimpleStatement assignment = position > useStart ? lastAssignment(target, replacement, false, useStart) : null;
                boolean newQuery = assignment != null && dominates(assignment, replacement)
                    && assignment.getRight() instanceof OperatorStyleCreator created
                    && "Query".equals(McoreUtil.getTypeName(created.getType())); //$NON-NLS-1$
                if (position < before && !pastBoundary && !newQuery)
                    return true;
            }
            return false;
        }

        private boolean concatenatesQueryText(Expression expression, Variable target)
        {
            return isQueryText(expression, target)
                || expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS
                    && (concatenatesQueryText(binary.getLeft(), target) || concatenatesQueryText(binary.getRight(), target));
        }

        private boolean replacesQueryText(Invocation call, Variable target)
        {
            return !call.getParams().isEmpty() && call.getMethodAccess() != null
                && lower(call.getMethodAccess().getName()).contains("стрзаменить") //$NON-NLS-1$
                && isQueryText(call.getParams().get(0), target)
                || call.eContainer() instanceof SimpleStatement assignment && assignment.getRight() == call
                    && isQueryText(assignment.getLeft(), target) && passesQueryText(assignment, target);
        }

        private EObject executionStatement(Invocation call)
        {
            Expression expression = call;
            // Например, Запрос.Выполнить().Выгрузить().
            while (expression.eContainer() instanceof DynamicFeatureAccess access && access.getSource() == expression
                && access.eContainer() instanceof Invocation parent && parent.getMethodAccess() == access)
                expression = parent;
            return expression.eContainer();
        }

        /** Ожидаемые типы значений параметров из EDT. */
        private Map<String, Property> parameters(List<ParameterSchema> schemas)
        {
            Map<String, String> names = new java.util.LinkedHashMap<>();
            Map<String, java.util.Set<TypeItem>> types = new java.util.HashMap<>();
            for (ParameterSchema parameters : schemas)
            {
                parameters.names().forEach(names::putIfAbsent);
                if (!parameters.names().isEmpty())
                    collectParameterTypes(parameters.schema(), types);
            }
            Map<String, Property> result = new java.util.LinkedHashMap<>();
            for (var entry : names.entrySet())
                result.put(entry.getValue(), BslLiteralValues.valueDescription(entry.getValue(),
                    types.getOrDefault(entry.getKey(), Set.of())));
            return result;
        }

        private void collectParameterTypes(QuerySchema schema, Map<String, Set<TypeItem>> types)
        {
            try
            {
                if (schema.eResource() instanceof XtextResource queryResource)
                {
                    QlParametersFinder finder = queryResource.getResourceServiceProvider().get(QlParametersFinder.class);
                    var parameterTypes = finder.find(schema).getParametersAsExpressionWithTypes();
                    for (var entry : parameterTypes.entrySet())
                    {
                        java.util.Set<TypeItem> labels = types.computeIfAbsent(lower(entry.getKey().getString()),
                            key -> new java.util.LinkedHashSet<>());
                        for (var occurrence : entry.getValue())
                        {
                            var parameter = occurrence.getFirst();
                            var expected = occurrence.getSecond();
                            boolean inOperand = parameter.eContainer() instanceof InExpression in
                                && in.eContainer() instanceof ABinaryOperatorsExpression binary
                                && binary.getRight() == in;
                            if (expected == null)
                                continue;
                            List<TypeItem> scalarTypes = new ArrayList<>();
                            for (TypeItem item : expected.getTypes())
                            {
                                if (item != null)
                                {
                                    labels.add(item);
                                    scalarTypes.add(item);
                                }
                            }
                            if (inOperand && !scalarTypes.isEmpty())
                            {
                                var services = ((XtextResource)method.eResource()).getResourceServiceProvider();
                                Version version = services.get(IRuntimeVersionSupport.class)
                                    .getRuntimeVersionOrDefault(method, Version.LATEST);
                                IEObjectProvider typeProvider = IEObjectProvider.Registry.INSTANCE
                                    .get(McorePackage.Literals.TYPE_ITEM, version);
                                Type array = TypeSystemUtil.createExtendedArrayType(scalarTypes, typeProvider, method);
                                labels.add(array);
                                labels.add(queryParameterValueList(scalarTypes));
                            }
                        }
                    }
                }
            }
            catch (RuntimeException | LinkageError failure)
            {
                // Ошибка расчёта типов не должна убирать найденные имена параметров.
            }
        }

        private Type queryParameterValueList(List<TypeItem> valueTypes)
        {
            Type item = EcoreUtil2.cloneWithProxies(platformType("ValueListItem")); //$NON-NLS-1$
            for (var property : item.getContextDef().getProperties())
                if ("Value".equals(property.getName())) //$NON-NLS-1$
                {
                    TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
                    types.getTypes().addAll(valueTypes);
                    property.setTypeContainer(types);
                    break;
                }
            Type list = EcoreUtil2.cloneWithProxies(platformType("ValueList")); //$NON-NLS-1$
            var elements = McoreFactory.eINSTANCE.createTypeContainerDef();
            elements.getTypes().add(item);
            list.setCollectionElementTypes(elements);
            return list;
        }

        /** Псевдоним SELECT; без псевдонима — имя поля, иначе само выражение (в том числе *). */
        private static INode fieldNode(DbViewFieldDef field, QuerySchemaSelectQuery select, QlMapper mapper)
        {
            QuerySchemaExpression expression = mapper.getSourceObjects(field).stream()
                .filter(object -> object instanceof QuerySchemaExpression
                    && EcoreUtil2.getContainerOfType(object, QuerySchemaSelectQuery.class) == select
                    && NodeModelUtils.findActualNodeFor(object) != null)
                .map(object -> (QuerySchemaExpression)object)
                .min(java.util.Comparator.comparingInt(BslQueryResultTypes::start)).orElse(null);
            if (expression == null)
                return null;
            List<INode> aliases = NodeModelUtils.findNodesForFeature(expression,
                QlPackage.Literals.QUERY_SCHEMA_EXPRESSION__ALIAS);
            if (!aliases.isEmpty())
                return aliases.get(0);
            ICompositeNode node = NodeModelUtils.findActualNodeFor(expression.getExpression());
            if (node == null)
                return null;
            INode last = null;
            for (var leaf : node.getLeafNodes())
                if (!leaf.isHidden() && (leaf.getText().equalsIgnoreCase(field.getName())
                    || leaf.getText().equalsIgnoreCase(field.getNameRu())))
                    last = leaf;
            return last == null ? node : last;
        }

        private Type resultType(Shape shape)
        {
            if (QUERY_PARAMETERS.equals(shape.kind))
                return queryParametersType(shape.parameterNames());
            if (shape.kind.equals("ValueTable")) //$NON-NLS-1$
                return valueTableType(shape.results.get(0));
            if (shape.kind.equals("ValueTree")) //$NON-NLS-1$
                return valueTreeType(shape.results.get(0));
            if (shape.kind.equals("QueryResult")) //$NON-NLS-1$
                return queryResultType(shape.results.get(0), method.environments(), this::platformType);
            Type type = baseType(shape.kind);
            if (type == null)
                return null;
            if (shape.kind.equals("Array")) //$NON-NLS-1$
            {
                TypeContainerRef elements = McoreFactory.eINSTANCE.createTypeContainerRef();
                if (shape.results.stream().anyMatch(result -> !result.dropped))
                    elements.getTypes().add(baseType("QueryResult")); //$NON-NLS-1$
                if (shape.results.stream().anyMatch(Result::dropped))
                {
                    // TypeContainerRef хранит ссылку. Для Неопределено не требуется копия платформенного объекта.
                    String name = "Undefined"; //$NON-NLS-1$
                    TypeItem undefined = platformTypeProvider().getProxy(name);
                    if (undefined == null)
                        throw new PlatformTypeUnavailableException(name);
                    elements.getTypes().add(undefined);
                }
                type.setCollectionElementTypes(elements);
            }
            else if (shape.kind.equals("QueryResultSelection")) //$NON-NLS-1$
                fillSelectionFields(type, shape.results.get(0));
            return type;
        }

        private void fillSelectionFields(Type type, Result result)
        {
            fillFields(type, result);
            type.eAdapters().add(new QueryColumnSchema(result));
            // При неполной схеме сохраняем платформенное «ИмяПоля» для доступа к остальным полям.
            if (completeSelectionFields(result) && !result.fields.isEmpty() && type.getContextDef() instanceof ContextDefWithRefItem ref)
                ref.getRefProperties().removeIf(BslLiteralValues::isPropertyNameTemplate);
        }

        private Type queryParametersType(List<String> names)
        {
            Type platform = platformType(QUERY_PARAMETERS);
            Type type = BslDocCommentTypeMerge.copyWithRefContext(platform, method.environments(), false);
            type.setIndexAccessible(platform.isIndexAccessible());
            type.setCollectionElementTypes(EcoreUtil.copy(platform.getCollectionElementTypes()));
            ContextDefWithRefItem context = (ContextDefWithRefItem)type.getContextDef();
            context.getRefProperties().removeIf(BslLiteralValues::isPropertyNameTemplate);
            for (String name : names)
            {
                Property property = McoreFactory.eINSTANCE.createProperty();
                property.setName(name);
                property.setNameRu(name);
                property.setReadable(true);
                property.setEnvironments(platform.environments());
                property.setTypeContainer(EcoreUtil.copy(platform.getCollectionElementTypes()));
                context.getProperties().add(property);
            }
            type.eAdapters().add(new CompleteQueryParameters());
            return type;
        }

        /**
         * Тот же тип таблицы, который EDT создаёт для «Новый ТаблицаЗначений»:
         * общий тип строки для элементов коллекции и методов, собственный контекст колонок.
         * Параметры и их описания остаются штатными; подсказка Сортировать читает
         * свойства этого же типа строки через getCollectionElementTypes().
         */
        private Type valueTableType(Result result)
        {
            // Штатный провайдер помещает строку в TypeContainerDef; ссылку туда помещать нельзя.
            platformType("ValueTableRow"); //$NON-NLS-1$
            var rsp = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(method.eResource().getURI());
            // Провайдер изменяет собственные методы и свойства. Ссылочный контекст
            // copyWithRefContext здесь нельзя использовать: он ссылается на платформу.
            Type table = rsp.get(ValueTableDynamicContextDefProvider.class)
                .computeDerivedValueTableType(method,
                    EcoreUtil2.cloneWithProxies(platformType("ValueTable"))); //$NON-NLS-1$
            Type row = (Type) table.getCollectionElementTypes().allTypes().get(0);
            stripColumnNameTemplate(row);
            List<DerivedProperty> fields = fillFields(row, result);
            // Как expandValueTableAndTreeType в EDT: те же имена доступны через Колонки,
            // но тип значения там — колонка таблицы, а не значение ячейки.
            Type columns = (Type) ValueTableDynamicContextDefProvider.getColumnCollectionType(table)
                .allTypes().get(0);
            stripColumnNameTemplate(columns);
            Type columnType = platformType("ValueTableColumn"); //$NON-NLS-1$
            addUnloadedColumns(columns, columnType, fields);
            return table;
        }

        /**
         * Имена полей запроса в коллекции {@code Колонки}: результат запроса, таблица или дерево выгрузки.
         * Заглушка {@code ИмяКолонки} снимается, раз имена уже известны.
         */
        private Type namedColumns(Shape shape)
        {
            if (shape == null || shape.results.isEmpty())
                return null;
            String collectionName;
            String columnName;
            if (shape.kind.equals("QueryResult")) //$NON-NLS-1$
            {
                collectionName = "QueryResultColumnsCollection"; //$NON-NLS-1$
                columnName = "QueryResultColumn"; //$NON-NLS-1$
            }
            else if (shape.kind.equals("ValueTable")) //$NON-NLS-1$
            {
                collectionName = "ValueTableColumnCollection"; //$NON-NLS-1$
                columnName = "ValueTableColumn"; //$NON-NLS-1$
            }
            else if (shape.kind.equals("ValueTree")) //$NON-NLS-1$
            {
                collectionName = "ValueTreeColumnCollection"; //$NON-NLS-1$
                columnName = "ValueTreeColumn"; //$NON-NLS-1$
            }
            else
                return null;
            Result result = shape.results.get(0);
            if (!result.ordinary)
                return null;
            Map<String, Type> byKind = namedColumnCollections.computeIfAbsent(result,
                key -> new java.util.HashMap<>());
            Type cached = byKind.get(shape.kind);
            if (cached != null)
                return cached;
            Type collection = baseType(collectionName);
            Type columnType = platformType(columnName);
            if (collection.getContextDef() == null)
                return null;
            int added = 0;
            for (Field field : result.fields)
            {
                if (field.name == null || field.name.isBlank())
                    continue;
                DerivedProperty property = namedColumn(field.name, field.nameRu, columnType);
                if (field.offset >= 0 && field.length > 0)
                {
                    BslDerivedPropertySource source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
                    source.setMethodName(method.getName());
                    source.setModuleUri(method.eResource().getURI().toString());
                    ICompositeNode methodNode = NodeModelUtils.findActualNodeFor(method);
                    source.setLocalOffset(field.offset - (methodNode == null ? 0 : methodNode.getTotalOffset()));
                    property.setSource(source);
                    sources.put(sourceKey(field.name, source.getLocalOffset()),
                        new BslStructureInsertCommentTypes.PropertySourceTarget(
                            field.literalUri, field.offset, field.length));
                }
                collection.getContextDef().getProperties().add(property);
                added++;
            }
            if (added == 0)
                return null;
            if ("QueryResult".equals(shape.kind)) //$NON-NLS-1$
            {
                collection.eAdapters().add(new QueryColumnSchema(result));
                if (result.columnsComplete)
                    stripColumnNameTemplate(collection);
            }
            else
                stripColumnNameTemplate(collection);
            byKind.put(shape.kind, collection);
            return collection;
        }

        /** То же, что {@link #valueTableType}, для {@code Выгрузить} с обходом по группировкам. */
        private Type valueTreeType(Result result)
        {
            platformType("ValueTreeColumnCollection"); //$NON-NLS-1$
            platformType("ValueTreeRowCollection"); //$NON-NLS-1$
            platformType("ValueTreeRow"); //$NON-NLS-1$
            var rsp = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(method.eResource().getURI());
            Type tree = rsp.get(ValueTreeDynamicContextDefProvider.class)
                .computeDerivedValueTreeType(method,
                    EcoreUtil2.cloneWithProxies(platformType("ValueTree"))); //$NON-NLS-1$
            Type row = (Type) ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(tree)
                .allTypes().get(0);
            stripColumnNameTemplate(row);
            List<DerivedProperty> fields = fillFields(row, result);
            Type columns = (Type) ValueTreeDynamicContextDefProvider.getColumnCollectionType(tree)
                .allTypes().get(0);
            stripColumnNameTemplate(columns);
            Type columnType = platformType("ValueTreeColumn"); //$NON-NLS-1$
            addUnloadedColumns(columns, columnType, fields);
            return tree;
        }

        private static void addUnloadedColumns(Type columns, Type columnType, List<DerivedProperty> fields)
        {
            for (DerivedProperty field : fields)
            {
                DerivedProperty column = EcoreUtil2.cloneWithProxies(field);
                column.setWritable(false);
                TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
                types.getTypes().add(columnType);
                column.setTypeContainer(types);
                columns.getContextDef().getProperties().add(column);
            }
        }

        private Type baseType(String name)
        {
            return BslDocCommentTypeMerge.copyWithRefContext(platformType(name), method.environments(), false);
        }

        private Type platformType(String name)
        {
            EObject proxy = platformTypeProvider().getProxy(name);
            EObject resolved = proxy == null ? null : EcoreUtil.resolve(proxy, method);
            if (!(resolved instanceof Type type) || type.eIsProxy())
                throw new PlatformTypeUnavailableException(name);
            return type;
        }

        private IEObjectProvider platformTypeProvider()
        {
            var rsp = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(method.eResource().getURI());
            IRuntimeVersionSupport versions = rsp.get(IRuntimeVersionSupport.class);
            Version version = versions.getRuntimeVersionOrDefault(method, Version.LATEST);
            return IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
        }

        private List<DerivedProperty> fillFields(Type type, Result result)
        {
            List<DerivedProperty> fields = new ArrayList<>(result.fields.size());
            for (Field field : result.fields)
            {
                if (field.name == null || field.name.isBlank())
                    continue;
                DerivedProperty property = McoreFactory.eINSTANCE.createDerivedProperty();
                property.setName(field.name);
                property.setNameRu(field.nameRu == null || field.nameRu.isBlank() ? field.name : field.nameRu);
                property.setReadable(true);
                boolean unloadedRow = type.getName().equals("ValueTableRow") //$NON-NLS-1$
                    || type.getName().equals("ValueTreeRow"); //$NON-NLS-1$
                property.setWritable(unloadedRow);
                property.setEnvironments(Environments.ALL);
                TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                if (field.nested != null)
                    // Выгрузка преобразует вложенные результаты на всех уровнях, сохраняя их колонки.
                    container.getTypes().add(unloadedRow
                        ? valueTableType(field.nested)
                        : queryResultType(field.nested, method.environments(), this::platformType));
                else
                    container.getTypes().addAll(field.types);
                property.setTypeContainer(container);
                if (field.offset >= 0 && field.length > 0)
                {
                    BslDerivedPropertySource source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
                    source.setMethodName(method.getName());
                    source.setModuleUri(method.eResource().getURI().toString());
                    source.setLocalOffset(field.offset - NodeModelUtils.findActualNodeFor(method).getTotalOffset());
                    property.setSource(source);
                    sources.put(sourceKey(field.name, source.getLocalOffset()),
                        new BslStructureInsertCommentTypes.PropertySourceTarget(field.literalUri, field.offset, field.length));
                }
                type.getContextDef().getProperties().add(property);
                fields.add(property);
            }
            return fields;
        }
    }

    /** Текст литерала запроса. Пустой не отдаём в схему: EDT пишет предупреждение на каждый такой ресурс. */
    private static String queryText(StringLiteral literal)
    {
        String text = new DefaultStringLiteralTextProvider(literal).getText();
        return text == null || text.isBlank() ? null : text;
    }

    /**
     * Схема запроса литерала штатным сервисом хаба (одна на литерал). EDT держит схему на литерале, пока не
     * изменится сам литерал: после правки метаданных её ссылки ведут на прежние поля — тогда схема перечитывается.
     */
    static QuerySchema literalSchema(StringLiteral literal, CancelIndicator cancellation)
    {
        return literalSchema(literal, queryText(literal), cancellation);
    }

    private static QuerySchema literalSchema(StringLiteral literal, String text, CancelIndicator cancellation)
    {
        IDependentQuerySchemaProvider provider = Global.getOsgiService(IDependentQuerySchemaProvider.class);
        if (provider == null)
            throw new IllegalStateException("IDependentQuerySchemaProvider unavailable"); //$NON-NLS-1$
        if (text == null)
            return null;
        QuerySchema schema = provider.getQuerySchema(literal,
            com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.STRING_LITERAL__LINES,
            (object, feature) -> text, cancellation);
        long generation = METADATA_GENERATION.get();
        SchemaGeneration stamp = schema == null ? null
            : (SchemaGeneration)EcoreUtil.getExistingAdapter(schema, SchemaGeneration.class);
        if (stamp != null && stamp.generation != generation)
        {
            provider.unload(schema);
            schema = provider.getQuerySchema(literal,
                com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.STRING_LITERAL__LINES,
                (object, feature) -> text, cancellation);
            stamp = null;
        }
        if (schema != null && stamp == null)
            schema.eAdapters().add(new SchemaGeneration(generation));
        return schema;
    }

    /**
     * EDT представляет Источник.* как DbViewNestedTableFromQuery (issue 989).
     * Раскрываем его в колонки результата, когда слева источник запроса, а не поле-табличная часть.
     * Табличная часть как источник FROM — тоже источник: её dbview имеет тип {@code DbViewFieldTableDef},
     * и EDT оставляет {@code actualFields} пустым (issue 1215). Исходную схему не меняем.
     */
    static List<DbViewFieldDef> resultFields(DbViewFieldDef selected, XtextResource resource)
    {
        if (!(selected instanceof DbViewNestedTableFromQuery nested))
            return List.of(selected);
        QlMapper mapper = resource.getResourceServiceProvider().get(QlMapper.class);
        IDynamicDbViewFieldComputer computer = resource.getResourceServiceProvider()
            .get(IDynamicDbViewFieldComputer.class);
        for (EObject source : mapper.getSourceObjects(selected))
        {
            if (!(source instanceof QuerySchemaExpression expression)
                || !(expression.getExpression() instanceof NestedTableAllFieldsExpression star))
                continue;
            EObject table = computer.computeDbView(star.getTable());
            List<DbViewFieldDef> actual = nested.getActualFields().stream()
                .filter(field -> !(field instanceof DbViewVirtualFieldDef)).toList();
            if (table instanceof DbViewDef && !(table instanceof DbViewFieldDef) && !actual.isEmpty())
                return actual;
            List<DbViewFieldDef> tabular = tabularSectionSourceFields(star, table, computer);
            if (tabular != null)
                return tabular;
            if (table instanceof DbViewDef && !(table instanceof DbViewFieldDef))
                return actual;
        }
        return List.of(selected);
    }

    /**
     * Поля табличной части, выбранной как источник ({@code ИЗ Справочник.Справочник1.Товары КАК Т} / {@code Т.*}).
     * {@code null} — это не такой источник: поле {@code Справочник.ТабличнаяЧасть.*} остаётся вложенным результатом.
     */
    private static List<DbViewFieldDef> tabularSectionSourceFields(NestedTableAllFieldsExpression star, EObject table,
        IDynamicDbViewFieldComputer computer)
    {
        if (!(star.getTable() instanceof SinglePartCommonExpression single))
            return null;
        Table metadata = starMetadata(table, computer);
        if (!(metadata instanceof DbViewFieldTableDef) || metadata.eIsProxy())
            return null;
        if (!namesQuerySource(single.getContent(), star))
            return null;
        List<DbViewFieldDef> fields = metadata.getFields().stream()
            .filter(field -> field != null && !(field instanceof DbViewVirtualFieldDef)).toList();
        return fields.isEmpty() ? null : fields;
    }

    /** Таблица метаданных у звёздочки: сама табличная часть либо таблица внутри dbview источника. */
    private static Table starMetadata(EObject table, IDynamicDbViewFieldComputer computer)
    {
        if (table instanceof DbViewFieldTableDef fieldTable)
            return fieldTable;
        if (!(table instanceof DbViewFromQuery from) || from.getMdObject() == null)
            return null;
        EObject computed = computer.computeDbView(from.getMdObject());
        if (computed instanceof DbViewFieldTableDef fieldTable)
            return fieldTable;
        return from.getOriginalDbView() instanceof DbViewFieldTableDef original ? original : null;
    }

    /** Имя слева от {@code .*} совпадает с псевдонимом или именем источника FROM, включая соединения. */
    private static boolean namesQuerySource(String name, EObject context)
    {
        if (name == null || name.isBlank())
            return false;
        QuerySchemaOperator operator = EcoreUtil2.getContainerOfType(context, QuerySchemaOperator.class);
        if (operator == null)
            return false;
        for (QuerySchemaSource source : operator.getSources())
            if (sourceNamed(source, name))
                return true;
        return false;
    }

    private static boolean sourceNamed(QuerySchemaSource source, String name)
    {
        if (source == null)
            return false;
        if (source.getSource() instanceof QuerySchemaTable queryTable && queryTable.getTable() != null)
        {
            AbstractQuerySchemaTable target = queryTable.getTable();
            String sourceName = queryTable.getAlias() == null || queryTable.getAlias().isBlank()
                ? target.getTableName() : queryTable.getAlias();
            if (name.equalsIgnoreCase(sourceName))
                return true;
        }
        for (AbstractQuerySchemaQuerySourceJoin join : source.getJoins())
            if (join instanceof QuerySchemaQuerySourceJoin sourceJoin && sourceNamed(sourceJoin.getSource(), name))
                return true;
        return false;
    }

    /** Версия структуры данных: типы полей запросов действительны в пределах одной версии. */
    static long metadataGeneration()
    {
        return METADATA_GENERATION.get();
    }

    /** Место поля запроса литерала в модуле: псевдоним, иначе имя поля или выражение; {@code null} — места нет. */
    static BslStructureInsertCommentTypes.PropertySourceTarget queryFieldTarget(StringLiteral literal,
        DbViewFieldDef field, QuerySchemaSelectQuery select, XtextResource qlResource)
    {
        INode source = Plan.fieldNode(field, select, qlResource.getResourceServiceProvider().get(QlMapper.class));
        return source == null ? null : literalTarget(literal, source.getOffset(), source.getEndOffset());
    }

    /** Диапазон {@code [from, to)} текста запроса литерала — место в модуле; {@code null} — вне литерала. */
    static BslStructureInsertCommentTypes.PropertySourceTarget literalTarget(StringLiteral literal, int from, int to)
    {
        var lines = NodeModelUtils.findNodesForFeature(literal,
            com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.STRING_LITERAL__LINES);
        if (lines.isEmpty())
            return null;
        DefaultStringLiteralTextProvider textProvider = new DefaultStringLiteralTextProvider(literal);
        var location = textProvider.getLocation(from);
        var endLocation = textProvider.getLocation(to);
        if (location == null)
            return null;
        int offset = lines.get(0).getOffset() + location.getSecond();
        int length = endLocation == null ? 0 : endLocation.getSecond() - location.getSecond();
        return new BslStructureInsertCommentTypes.PropertySourceTarget(EcoreUtil.getURI(literal), offset, length);
    }

    private static Variable variable(Expression expression)
    {
        if (!(expression instanceof StaticFeatureAccess access) || access.getFeatureEntries().size() != 1)
            return null;
        return access.getFeatureEntries().get(0).getFeature() instanceof Variable variable ? variable : null;
    }

    private static String lower(String name)
    {
        return name == null ? "" : name.toLowerCase(Locale.ROOT); //$NON-NLS-1$
    }

    private static int start(EObject object)
    {
        ICompositeNode node = object == null ? null : NodeModelUtils.findActualNodeFor(object);
        return node == null ? -1 : node.getOffset();
    }

    private static int end(EObject object)
    {
        ICompositeNode node = object == null ? null : NodeModelUtils.findActualNodeFor(object);
        return node == null ? -1 : node.getEndOffset();
    }
}
