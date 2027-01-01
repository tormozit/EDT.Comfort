package tormozit.checks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.util.CancelIndicator;

import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefProperty;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.EmptyExpression;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.bsl.validation.BslJavaValidator.ErrorDescr;
import com._1c.g5.v8.dt.bsl.validation.TypesChecker;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Method;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.Catalog;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslQueryResultTypes;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.BslLiteralValues;
import tormozit.BslMethodParameterTypes;
import tormozit.BslMethodParameterTypes.IndexedTypes.InputLookup;
import tormozit.BslDocCommentTypeMerge;
import tormozit.BslReferenceObjectType;
import tormozit.ComfortCheckIds;
import tormozit.FormItemTypes;
import tormozit.Global;
import tormozit.MdTypeMapping;
import tormozit.PlatformTemplateTypes;
import tormozit.TypeDescriptionPresentationHook;

/**
 * Замена BslJavaValidator.checkExpressionType из com._1c.g5.v8.dt.bsl 28.0.1.v202605050943.
 * Штатные ветки выполняются через TypesChecker; дополнены аргументы функций платформы
 * и присваивания свойствам платформы. Единственный ожидаемый Undefined допускает любой тип;
 * в наборе с конкретными типами он означает допустимое значение Неопределено.
 */
public final class BslValueTypeCheck extends BasicCheck<Object>
{
    private static final String WRONG_TYPE = "wrong-type-expression"; //$NON-NLS-1$

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_VALUE_TYPE;
    }

    @Override
    protected void configureCheck(CheckConfigurer configurer)
    {
        configurer.title("Несовместимые типы (тяжелая)")
            .description("Проверяет типы выражений, аргументов вызова и значений, присваиваемых свойствам платформы. "
                + "Единственный ожидаемый тип Неопределено допускает любое значение; "
                + "вместе с конкретными типами он разрешает также значение Неопределено. "
                + "Ожидаемый тип Строка допускает значение любого типа. "
                + "Строковое значение можно присваивать и передавать параметрам типа Число: платформа преобразует его автоматически. "
                + "Значение Неопределено можно присваивать и передавать параметрам любого типа. "
                + "Значение типа-расширения (например, РасширениеТаблицыФормыДляДинамическогоСписка) "
                + "совместимо с его базовым типом (ТаблицаФормы). "
                + "Базовый тип без известного вида элемента совместим с любым расширением своего семейства. "
                + "Разные расширения одного семейства между собой не совместимы. "
                + "Значение типа-наследника (ОбъектМетаданныхСправочник) совместимо с типом-предком (ОбъектМетаданных). "
                + "Шаблонный тип (СправочникОбъектИмяСправочника) совместим со своим общим типом "
                + "(СправочникОбъект) в обоих направлениях; аналогично для других видов метаданных. "
                + "Значение ЭтотОбъект (ЭтаФорма) в модуле формы — тип-расширение этой формы "
                + "(РасширениеФормыКлиентскогоПриложенияДляСправочника для формы справочника и т. п.)."
                + "<br><br>Динамически замещает штатную проверку "
                + ComfortCheckIds.builtinCheckLink("bsl-legacy-check-expression-type") + ".") //$NON-NLS-1$ //$NON-NLS-2$
            .complexity(CheckComplexity.NORMAL).severity(IssueSeverity.MINOR).issueType(IssueType.WARNING)
            .parameter(OpenModulesOnly.PARAMETER, Boolean.class, "true", OpenModulesOnly.TITLE) //$NON-NLS-1$
            .module().checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters,
        IProgressMonitor monitor)
    {
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource resource)
            || monitor.isCanceled())
            return;
        if (OpenModulesOnly.skip(module, parameters))
            return;
        boolean queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(module);
        try
        {
            new Session(resource, acceptor, monitor::isCanceled).check(module, monitor);
        }
        finally
        {
            BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
        }
    }

    private static final class Session
    {
        private enum ImplicitConversions { ALLOWED, DISALLOWED }

        private final TypesChecker legacy;
        private final DynamicFeatureAccessComputer dynamic;
        private final IBslPreferences preferences;
        private final ResultAcceptor acceptor;
        private final boolean projectValidation;
        private final boolean traceManagerAssignment;
        private final URI moduleUri;
        private final Set<Integer> unstableTypeLines;
        private final boolean traceUnstableClientCalls;
        private final CancelIndicator cancellation;
        private final BslQueryResultTypes.ParameterCheckPass queryParameters = new BslQueryResultTypes.ParameterCheckPass();
        private final Set<IssueKey> reported = new HashSet<>();
        private final Map<EObject, Environments> typeIssues = new IdentityHashMap<>();
        /**
         * Типы параметров из комментария вызываемого метода: на каждый вызов комментарий заново разбирался
         * и типы считались заново. Живёт одну проверку модуля; null — описания нет.
         */
        private final Map<com._1c.g5.v8.dt.bsl.model.FormalParam, List<TypeItem>> documentedParameters =
            new IdentityHashMap<>();
        private final BslMethodParameterTypes.CheckComments parameterComments = new BslMethodParameterTypes.CheckComments();
        /** Исходные BSL-методы экспортных методов модулей по URI: разрешение грузит модуль вызываемого метода. */
        private final Map<URI, com._1c.g5.v8.dt.bsl.model.Method> sourceMethods = new HashMap<>();
        private BslMethodParameterTypes.IndexedTypes indexedTypes;
        Session(XtextResource resource, ResultAcceptor acceptor, CancelIndicator cancellation)
        {
            var services = resource.getResourceServiceProvider();
            legacy = services.get(TypesChecker.class);
            dynamic = services.get(DynamicFeatureAccessComputer.class);
            preferences = services.get(IBslPreferences.class);
            this.acceptor = acceptor;
            this.cancellation = cancellation;
            projectValidation = BslLiteralValues.isProjectValidation(resource);
            moduleUri = resource.getURI();
            traceManagerAssignment = moduleUri.toString()
                .endsWith("/DataProcessors/ВыгрузкаЗагрузкаДанныхXML/ObjectModule.bsl"); //$NON-NLS-1$
            String path = moduleUri.toPlatformString(true);
            traceUnstableClientCalls = path != null
                && path.endsWith("/CommonModules/ЭлектроннаяПодписьСлужебныйКлиент/Module.bsl");
            if (path == null)
                unstableTypeLines = Set.of();
            else if (traceUnstableClientCalls)
                unstableTypeLines = Set.of(503, 1439, 2067, 2068, 7679, 7684);
            else if (path.endsWith("/CommonForms/ВводНаРазныхЯзыках/Module.bsl"))
                unstableTypeLines = Set.of(16);
            else if (path.endsWith("/Catalogs/_ДемоОрганизации/Forms/ФормаЭлемента/Module.bsl"))
                unstableTypeLines = Set.of(27, 110);
            else if (path.endsWith("/CommonModules/ВариантыОтчетов/Module.bsl"))
                unstableTypeLines = Set.of(7354, 7364, 9134);
            else if (path.endsWith("/CommonModules/ИнформационныйЦентрСервер/Module.bsl"))
                unstableTypeLines = Set.of(197, 562);
            else if (path.endsWith("/CommonModules/УправлениеКонтактнойИнформацией/Module.bsl"))
                unstableTypeLines = Set.of(317);
            else if (path.endsWith("/DataProcessors/СкрытиеКонфиденциальнойИнформации/ObjectModule.bsl"))
                unstableTypeLines = Set.of(699);
            else if (path.endsWith("/InformationRegisters/КалендарныеГрафики/ManagerModule.bsl"))
                unstableTypeLines = Set.of(475);
            else
                unstableTypeLines = Set.of();
        }

        private List<TypeItem> expressionTypes(EObject expression, Environments environments)
        {
            return expressionTypes(expression, environments, false);
        }

        private List<TypeItem> expressionTypes(EObject expression, Environments environments, boolean withoutNested)
        {
            return BslStructureInsertCommentTypes.expressionTypes(expression, environments, cancellation::isCanceled, withoutNested);
        }

        void check(Module module, IProgressMonitor monitor)
        {
            if (projectValidation)
            {
                BslLiteralValues.loadExportedMethodIndex();
                try
                {
                    indexedTypes = new BslMethodParameterTypes.IndexedTypes((XtextResource)module.eResource());
                }
                catch (RuntimeException ignored)
                {
                    // Проверяем вызовы по исходным моделям.
                }
            }
            checkLegacy(module, monitor);
            checkSupplemental(module, monitor);
            if (indexedTypes != null && !monitor.isCanceled())
            {
                BslLiteralValues.indexReadExportedMethods(module.eResource().getURI(), sourceMethods,
                    parameterComments, monitor::isCanceled);
                BslLiteralValues.indexExportedMethodTypes(module, monitor::isCanceled);
            }
        }

        private void checkLegacy(Module module, IProgressMonitor monitor)
        {
            if (traceManagerAssignment)
            {
                BslResource resource = (BslResource)module.eResource();
                var holder = resource.getContextHolder();
                var context = holder == null ? null : holder.getContext().get("LANGUAGE_VALIDATION_CONTEXT"); //$NON-NLS-1$
                traceManager("begin uri=" + resource.getURI() + " projectValidation=" + projectValidation
                    + " linkedBatch=" + resource.isLinkedBatch() + " initialized=" + resource.isFullyInitialized()
                    + " contextHolder=" + holder + " requestedChecks=" + Global.invoke(context, "getCheckIds"));
            }
            // Сохраняем арифметику, условия, возврат, передачу клиент/сервер и остальные ветки EDT.
            TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
            while (all.hasNext() && !monitor.isCanceled())
            {
                EObject next = all.next();
                if (!(next instanceof Statement))
                    continue;
                Environments envs = environments(next);
                if (envs.isEmpty())
                    continue;
                int traceLine = traceUnstableClientCalls ? unstableTypeLine(next) : -1;
                for (Environment environment : envs.toArray())
                {
                    Environments current = new Environments(environment);
                    List<ErrorDescr> errors;
                    try
                    {
                        errors = BslStructureInsertCommentTypes.withValidationTypes(module, monitor::isCanceled,
                            () -> legacy.checkTypes(next, current));
                    }
                    catch (NullPointerException failure)
                    {
                        var node = NodeModelUtils.getNode(next);
                        throw failure;
                    }
                    if (traceLine > 0)
                        traceClientCall(traceLine, current, "legacy=" + errors.stream().map(error ->
                            error.errorCode + " source=" + (error.source == null ? "-" : error.source.eClass().getName())
                                + " feature=" + (error.feature == null ? "-" : error.feature.getName())
                                + " message=" + error.message).toList());
                    for (var error : errors)
                    {
                        if (traceManagerAssignment && isManagerAssignment(next))
                            traceManager("legacy env=" + current + " code=" + error.errorCode + " message=" + error.message);
                        boolean typeError = error.errorCode == null || WRONG_TYPE.equals(error.errorCode);
                        // EDT проверяет каждый метод родительского типа отдельно. Аргументы
                        // перепроверяем ниже по объединению всех подходящих сигнатур.
                        if (typeError && (isInvocationArgument(error.source)
                            || canRecheckAssignment(error.source, current)
                            || isUndefinedAssignment(error.source, current)
                            || isStringConcatenation(error.source, current)))
                            continue;
                        issue(error.message, error.source, error.feature,
                            error.errorCode == null ? WRONG_TYPE : error.errorCode, current);
                    }
                }
            }
        }

        private void checkSupplemental(Module module, IProgressMonitor monitor)
        {
            TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
            while (all.hasNext() && !monitor.isCanceled())
            {
                EObject next = all.next();
                if (next instanceof Invocation invocation)
                {
                    if (invocation.getParams().isEmpty())
                        continue;
                    // Не смешиваем сигнатуры и типы из разных контекстов выполнения.
                    for (Environment environment : environments(next).toArray())
                        checkInvocation(invocation, new Environments(environment));
                    continue;
                }
                if (!(next instanceof SimpleStatement assignment)
                    || !(assignment.getLeft() instanceof FeatureAccess access) || assignment.getRight() == null)
                    continue;
                for (Environment environment : environments(next).toArray())
                    checkAssignment(access, assignment.getRight(), new Environments(environment));
            }
            if (traceManagerAssignment && !monitor.isCanceled())
                traceManagerSources(module);
        }

        private static boolean isInvocationArgument(EObject source)
        {
            return source instanceof Expression value
                && value.eContainer() instanceof Invocation call && call.getParams().contains(value);
        }

        private static boolean isManagerAssignment(EObject statement)
        {
            return statement instanceof SimpleStatement assignment
                && assignment.getLeft() instanceof DynamicFeatureAccess access
                && "Менеджер".equalsIgnoreCase(access.getName())
                && assignment.getRight() instanceof StaticFeatureAccess value
                && "ПланыВидовРасчета".equalsIgnoreCase(value.getName());
        }

        private static void traceManager(String detail)
        {
            Global.tempLog("bsl-manager-assignment", "thread=" + Thread.currentThread().getName() + " " + detail); //$NON-NLS-1$
        }

        private static String traceTypeNames(List<TypeItem> items)
        {
            return items == null ? "null" : items.stream().map(McoreUtil::getTypeName).toList().toString(); //$NON-NLS-1$
        }

        private void traceManagerSources(Module module)
        {
            Environments server = new Environments(Environment.SERVER);
            try
            {
                for (var method : module.allMethods())
                {
                    if ("КоллекцияОписанийМетаданных".equals(method.getName())
                        || "НоваяСтрокаОписанияМетаданных".equals(method.getName()))
                        traceManagerTypes(method.getName(), expressionTypes(method, server));
                }
                for (var nodes = module.eAllContents(); nodes.hasNext();)
                {
                    if (!(nodes.next() instanceof SimpleStatement assignment) || assignment.getRight() == null)
                        continue;
                    if (isManagerAssignment(assignment))
                    {
                        var access = (DynamicFeatureAccess)assignment.getLeft();
                        traceManagerTypes("receiver", expressionTypes(access.getSource(), server)); //$NON-NLS-1$
                        continue;
                    }
                    var node = NodeModelUtils.getNode(assignment);
                    if (node != null && node.getStartLine() == 2077
                        && assignment.getRight() instanceof DynamicFeatureAccess rows)
                        traceRowsResolution(rows, server);
                    else if (node != null && (node.getStartLine() == 2075 || node.getStartLine() == 2266))
                        traceManagerTypes("line=" + node.getStartLine(), expressionTypes(assignment.getRight(), server));
                }
            }
            catch (RuntimeException failure)
            {
                traceManager("source trace failed: " + failure); //$NON-NLS-1$
            }
        }

        private void traceRowsResolution(DynamicFeatureAccess rows, Environments envs)
        {
            for (FeatureEntry entry : rows.getFeatureEntries())
                if (entry.getFeature() instanceof Property property)
                    traceManagerTypes("rows cached env=" + entry.getEnvironments(), property.getTypes());
            traceManagerTypes("rows expression", expressionTypes(rows, envs)); //$NON-NLS-1$
            List<TypeItem> owners = expressionTypes(rows.getSource(), envs);
            traceManagerTypes("rows receiver expression", owners); //$NON-NLS-1$
            for (FeatureEntry entry : dynamic.getObjectFromContextDefOfTypes(owners, envs, rows.getName(),
                true, rows.eResource(), cancellation))
                if (entry.getFeature() instanceof Property property)
                    traceManagerTypes("rows fresh lookup env=" + entry.getEnvironments(), property.getTypes());
        }

        private void traceManagerTypes(String label, List<TypeItem> items)
        {
            traceManager(label + " types=" + traceTypeNames(items) + " ids="
                + items.stream().map(System::identityHashCode).toList());
            for (TypeItem item : items)
            {
                if (!(item instanceof Type type) || type.eIsProxy())
                    continue;
                var rows = "ValueTree".equals(McoreUtil.getTypeName(type)) //$NON-NLS-1$
                    ? ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(type)
                    : type.getCollectionElementTypes();
                if (rows != null)
                    for (TypeItem row : rows.allTypes())
                        if (row instanceof Type rowType && !rowType.eIsProxy())
                            traceManagerColumn(label, rowType);
                traceManagerColumn(label, type);
            }
        }

        private void traceManagerColumn(String label, Type type)
        {
            var context = type.getContextDef();
            if (context == null || context.eIsProxy())
                return;
            for (Property property : context.allProperties())
                if ("Менеджер".equalsIgnoreCase(property.getName()) || "Менеджер".equalsIgnoreCase(property.getNameRu()))
                    traceManager(label + " column owner=" + McoreUtil.getTypeName(type)
                        + " property=" + property.eClass().getName() + " types=" + traceTypeNames(property.getTypes()));
        }

        /** При сложении со строкой другой операнд преобразуется в строковое представление. */
        private boolean isStringConcatenation(EObject source, Environments envs)
        {
            if (!(source instanceof Expression value)
                || !(value.eContainer() instanceof BinaryExpression binary)
                || binary.getOperation() != BinaryOperation.PLUS)
                return false;
            boolean compatible = canBeString(binary.getLeft(), envs) || canBeString(binary.getRight(), envs);
            return compatible;
        }

        /** EDT вычисляет тип сложения только по левой части и может потерять строку справа. */
        private boolean canBeString(Expression expression, Environments envs)
        {
            if (expression == null)
                return false;
            if (expression instanceof StringLiteral)
                return true;
            if (expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS
                && (canBeString(binary.getLeft(), envs) || canBeString(binary.getRight(), envs)))
                return true;
            List<TypeItem> computed = resolve(expressionTypes(expression, envs), expression);
            return computed != null && hasType(computed, "String"); //$NON-NLS-1$
        }

        /** Неопределено допустимо как значение присваивания и фактического параметра. */
        private boolean isUndefinedAssignment(EObject source, Environments envs)
        {
            if (!(source instanceof Expression value))
                return false;
            EObject parent = value.eContainer();
            if (!(parent instanceof SimpleStatement assignment && assignment.getRight() == value)
                && !(parent instanceof Invocation invocation && invocation.getParams().contains(value)))
                return false;
            List<TypeItem> actual = resolve(expressionTypes(value, envs), value);
            return actual != null && !actual.isEmpty()
                && actual.stream().allMatch(item -> "Undefined".equals(McoreUtil.getTypeName(item))); //$NON-NLS-1$
        }

        private Environments environments(EObject object)
        {
            Environmental owner = EcoreUtil2.getContainerOfType(object, Environmental.class);
            Environments result = owner == null ? Environments.EMPTY
                : preferences.getLoadEnvs(object).intersect(owner.environments());
            return result;
        }

        private List<FeatureEntry> entries(FeatureAccess access, Environments envs)
        {
            if (access instanceof StaticFeatureAccess stat)
                return stat.getFeatureEntries();
            if (access instanceof DynamicFeatureAccess dyn)
                return dynamic.getLastObject(dyn, envs, true);
            return List.of();
        }

        private List<TypeItem> documentedParameterTypes(com._1c.g5.v8.dt.bsl.model.Method method,
            com._1c.g5.v8.dt.bsl.model.FormalParam parameter)
        {
            if (documentedParameters.containsKey(parameter))
                return documentedParameters.get(parameter);
            List<TypeItem> declared = parameterComments.types(method, parameter);
            if (declared != null)
                declared = declared.isEmpty() ? List.of() : new ArrayList<>(declared);
            documentedParameters.put(parameter, declared);
            return declared;
        }

        /**
         * Исходный BSL-метод экспортного метода модуля: {@code BslContextDefMethod} не хранит типы
         * параметров, а его {@code sourceUri} указывает на метод в модуле, где есть документирующий
         * комментарий. Проверка проекта может прочитать метод из уже подготовленной модели.
         */
        private com._1c.g5.v8.dt.bsl.model.Method sourceMethod(BslContextDefMethod exported, Invocation context)
        {
            URI uri = sourceUri(exported, context);
            if (uri == null)
                return null;
            Resource contextResource = context.eResource();
            if (sourceMethods.containsKey(uri))
                return sourceMethods.get(uri);
            com._1c.g5.v8.dt.bsl.model.Method method = null;
            ResourceSet set = contextResource == null ? null : contextResource.getResourceSet();
            URI sourceModule = uri.trimFragment();
            boolean loaded = set != null && set.getResource(sourceModule, false) != null;
            try
            {
                if (projectValidation && !loaded && contextResource != null)
                {
                    try
                    {
                        method = BslMethodParameterTypes.peekPreparedSourceMethod(uri, contextResource.getURI(),
                            exported.getName());
                    }
                    catch (RuntimeException ignored)
                    {
                        // При недоступной подготовленной модели используем штатное разрешение.
                    }
                }
                if (method == null)
                {
                    EObject proxy = EcoreFactory.eINSTANCE.createEObject();
                    ((InternalEObject)proxy).eSetProxyURI(uri);
                    EObject candidate = EcoreUtil.resolve(proxy, context);
                    if (candidate instanceof com._1c.g5.v8.dt.bsl.model.Method resolved
                        && !resolved.eIsProxy())
                        method = resolved;
                }
            }
            catch (RuntimeException ignored)
            {
                // Контекст модели недоступен: вызов остаётся непроверенным, как и раньше.
            }
            sourceMethods.put(uri, method);
            return method;
        }

        private static URI sourceUri(BslContextDefMethod exported, EObject caller)
        {
            URI uri = exported.getSourceUri();
            Resource context = caller.eResource();
            return uri != null && uri.isRelative() && context != null && context.getURI() != null
                ? uri.resolve(context.getURI()) : uri;
        }

        private InputLookup indexedInputs(BslContextDefMethod exported, Invocation caller)
        {
            URI uri = sourceUri(exported, caller);
            var result = new InputLookup("outside-index", 0, null);
            try
            {
                if (uri != null && indexedTypes.accepts(uri))
                    result = indexedTypes.inputs(uri, exported.getName(), caller.getParams().size());
            }
            catch (RuntimeException ignored)
            {
                result = new InputLookup("error", 0, null);
            }
            return result;
        }

        private void addExpectedParameter(List<List<TypeItem>> expected, boolean[] unrestricted, int index,
            List<TypeItem> declared, Invocation invocation)
        {
            List<TypeItem> resolved = declared != null
                ? resolve(declared, invocation) : null;
            unrestricted[index] |= resolved == null || resolved.isEmpty()
                || resolved.stream().allMatch(item -> "Undefined".equals(McoreUtil.getTypeName(item))); //$NON-NLS-1$
            if (declared != null)
                expected.get(index).addAll(declared);
        }

        private void checkInvocation(Invocation invocation, Environments envs)
        {
            FeatureAccess access = invocation.getMethodAccess();
            if (access == null)
                return;
            int traceLine = traceUnstableClientCalls ? unstableTypeLine(invocation) : -1;
            if (traceLine > 0)
                traceClientCall(traceLine, envs, "invocation=" + access.getName() + " index=" + (indexedTypes != null));
            checkQueryParameter(invocation, envs);
            List<List<TypeItem>> expected = new ArrayList<>();
            for (int i = 0; i < invocation.getParams().size(); i++)
                expected.add(new ArrayList<>());
            boolean[] unrestricted = new boolean[invocation.getParams().size()];
            boolean methodFound = false;
            for (FeatureEntry entry : entries(access, envs))
            {
                if (!envs.containsAny(entry.getEnvironments()))
                    continue;
                EObject feature = entry.getFeature();
                if (feature instanceof BslContextDefMethod exported)
                {
                    InputLookup lookup = indexedTypes != null ? indexedInputs(exported, invocation) : null;
                    List<List<TypeItem>> inputs = lookup != null ? lookup.types() : null;
                    if (traceLine > 0)
                        traceClientCall(traceLine, envs, "target=" + exported.getSourceUri() + " method="
                            + exported.getName() + " index=" + (lookup == null ? "disabled" : lookup.status())
                            + " failedParam=" + (lookup == null ? "-" : lookup.parameter()));
                    if (inputs != null)
                    {
                        methodFound = true;
                        for (int i = 0; i < inputs.size(); i++)
                            addExpectedParameter(expected, unrestricted, i, inputs.get(i), invocation);
                        continue;
                    }
                    com._1c.g5.v8.dt.bsl.model.Method source = sourceMethod(exported, invocation);
                    if (source != null)
                        feature = source;
                }
                if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method local)
                {
                    if (traceLine > 0)
                        traceClientCall(traceLine, envs, "sourceSignature=" + local.getName()
                            + " resource=" + (local.eResource() == null ? "-" : local.eResource().getURI()));
                    int count = invocation.getParams().size();
                    if (local.eIsProxy() || count > local.getFormalParams().size())
                        return;
                    for (int i = count; i < local.getFormalParams().size(); i++)
                        if (local.getFormalParams().get(i).getDefaultValue() == null)
                            return;
                    methodFound = true;
                    for (int i = 0; i < count; i++)
                    {
                        var parameter = local.getFormalParams().get(i);
                        List<TypeItem> declared = documentedParameterTypes(local, parameter);
                        addExpectedParameter(expected, unrestricted, i, declared, invocation);
                    }
                    continue;
                }
                // Все варианты родительского типа участвуют в одной проверке аргумента,
                // включая методы модулей: несовместимость одного варианта недостаточна.
                if (!(feature instanceof Method method) || method.eIsProxy())
                {
                    if (traceLine > 0)
                        traceClientCall(traceLine, envs, "unresolved signature");
                    return;
                }
                methodFound = true;
                boolean matching = false;
                for (ParamSet set : method.getParamSet())
                {
                    int count = invocation.getParams().size();
                    if (count < set.getMinParams() || set.getMaxParams() != -1 && count > set.getMaxParams())
                        continue;
                    matching = true;
                    for (int i = 0; i < Math.min(count, set.getParams().size()); i++)
                    {
                        var parameter = set.getParams().get(i);
                        List<TypeItem> declaredTypes = catalogSearchParameterTypes(method, parameter, invocation);
                        List<TypeItem> parameterTypes = resolve(declaredTypes, invocation);
                        // В модели платформы out=true у всех параметров, включая входные,
                        // поэтому направление не учитываем: иначе аргументы платформы
                        // не проверяются вовсе.
                        unrestricted[i] |= parameterTypes == null || parameterTypes.isEmpty()
                            || parameterTypes.stream()
                                .allMatch(item -> "Undefined".equals(McoreUtil.getTypeName(item))); //$NON-NLS-1$
                        expected.get(i).addAll(declaredTypes);
                    }
                    for (int i = set.getParams().size(); i < count; i++)
                        unrestricted[i] = true;
                }
                // Неверное число параметров проверяется отдельно; не угадываем сигнатуру.
                if (!matching)
                    return;
            }
            if (traceLine > 0)
                traceClientCall(traceLine, envs, "matched=" + methodFound + " expected="
                    + expected.stream().map(Session::traceTypeNames).toList()
                    + " unrestricted=" + java.util.Arrays.toString(unrestricted));
            if (!methodFound)
                return;
            for (int i = 0; i < expected.size(); i++)
            {
                // EDT помечает значение УстановитьЗначение как out: ограничение выбранного
                // поля проверяем отдельно, сохраняя типы сигнатуры.
                if (i == 1 && checkDataLockValue(invocation, envs, expected.get(i)))
                    continue;
                if (!unrestricted[i])
                    checkValue(invocation.getParams().get(i), expected.get(i), envs, ImplicitConversions.ALLOWED);
            }
        }

        /** Методы поиска менеджера возвращают ссылку на его справочник. Состав владельцев берём из этого справочника. */
        private List<TypeItem> catalogSearchParameterTypes(Method method, Parameter parameter, Invocation invocation)
        {
            List<TypeItem> declared = parameter.getType();
            // Коды методов НайтиПоКоду, НайтиПоНаименованию и НайтиПоРеквизиту менеджера справочника.
            if (!"Owner".equals(parameter.getName())
                || (method.getCode() != 250 && method.getCode() != 251 && method.getCode() != 252))
                return declared;
            List<TypeItem> results = resolve(method.getRetValType(), invocation);
            Catalog catalog = null;
            if (results != null)
                for (TypeItem item : results)
                    if (MdTypeUtil.getTypeProducer(item) instanceof Catalog producer)
                    {
                        catalog = producer;
                        break;
                    }
            List<TypeItem> owners = new ArrayList<>();
            boolean complete = catalog != null;
            if (catalog != null)
                for (var owner : catalog.getOwners())
                {
                    Type type = owner.eIsProxy() ? null : MdTypeUtil.getRefType(owner);
                    if (type == null || type.eIsProxy())
                        complete = false;
                    else
                        owners.add(type);
                }
            return complete && !owners.isEmpty() ? owners : declared;
        }

        /** Тип значения при установке параметра задаёт схема запроса. */
        private void checkQueryParameter(Invocation invocation, Environments envs)
        {
            if (invocation.getParams().size() != 2
                || BslQueryResultTypes.queryParameterReceiver(invocation) == null
                || !(invocation.getParams().get(0) instanceof StringLiteral literal))
                return;
            String name = new DefaultStringLiteralTextProvider(literal).getText();
            List<TypeItem> expected = queryParameters.types(invocation, name, cancellation);
            Expression value = invocation.getParams().get(1);
            checkValue(value, expected, envs, ImplicitConversions.DISALLOWED);
        }

        /** Ограничение значения задаёт поле объекта метаданных, сохранённого в типе элемента блокировки. */
        private boolean checkDataLockValue(Invocation invocation, Environments envs, List<TypeItem> parameterTypes)
        {
            if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                || !("УстановитьЗначение".equalsIgnoreCase(access.getName()) //$NON-NLS-1$
                    || "SetValue".equalsIgnoreCase(access.getName()))) //$NON-NLS-1$
                return false;
            if (invocation.getParams().size() != 2
                || !(invocation.getParams().get(0) instanceof StringLiteral literal)
                || !(invocation.eResource() instanceof XtextResource resource))
                return false;
            List<TypeItem> sourceTypes = resolve(expressionTypes(access.getSource(), envs), invocation);
            if (sourceTypes == null || !hasType(sourceTypes, "DataLockItem")) //$NON-NLS-1$
                return false;
            String name = new DefaultStringLiteralTextProvider(literal).getText();
            List<TypeItem> expected = BslLiteralValues.dataLockFieldTypes(resource, sourceTypes, name, parameterTypes);
            Expression value = invocation.getParams().get(1);
            checkValue(value, expected, envs, ImplicitConversions.ALLOWED);
            return true;
        }

        private void checkAssignment(FeatureAccess access, Expression value, Environments envs)
        {
            List<TypeItem> expected = assignmentTypes(access, envs);
            if (traceManagerAssignment && isManagerAssignment(value.eContainer()))
                traceManager("assignment env=" + envs + " rawExpected=" + traceTypeNames(expected)
                    + " alreadyReported=" + typeIssues.getOrDefault(value, Environments.EMPTY).containsAny(envs));
            if (expected != null)
                checkValue(value, expected, envs, ImplicitConversions.ALLOWED);
        }

        private boolean canRecheckAssignment(EObject source, Environments envs)
        {
            if (!(source instanceof Expression value)
                || !(value.eContainer() instanceof SimpleStatement assignment)
                || assignment.getRight() != value
                || !(assignment.getLeft() instanceof FeatureAccess access))
                return false;
            List<TypeItem> expected = assignmentTypes(access, envs);
            return expected != null && !expected.isEmpty();
        }

        /** null — присваивание остаётся в ведении штатной проверки EDT. */
        private List<TypeItem> assignmentTypes(FeatureAccess access, Environments envs)
        {
            boolean propertyFound = false;
            for (FeatureEntry entry : entries(access, envs))
            {
                if (!envs.containsAny(entry.getEnvironments()))
                    continue;
                if (!(entry.getFeature() instanceof Property property) || property.eIsProxy()
                    || property instanceof BslContextDefProperty)
                    return null;
                propertyFound = true;
            }
            return propertyFound ? expressionTypes(access, envs) : List.of();
        }

        private void checkValue(Expression value, List<TypeItem> expected, Environments envs,
            ImplicitConversions conversions)
        {
            if (value == null || value instanceof EmptyExpression || expected.isEmpty()
                || typeIssues.getOrDefault(value, Environments.EMPTY).containsAny(envs))
                return;
            List<TypeItem> resolvedExpected = resolve(expected, value);
            // Голый Undefined в сигнатуре — неизвестный (произвольный) ожидаемый тип.
            // Повторения при объединении сигнатур не добавляют конкретного ограничения.
            if (resolvedExpected != null && resolvedExpected.stream()
                .allMatch(item -> "Undefined".equals(McoreUtil.getTypeName(item)))) //$NON-NLS-1$
                return;
            if (!traceManagerAssignment && (resolvedExpected == null || hasType(resolvedExpected, "Arbitrary") //$NON-NLS-1$
                || conversions == ImplicitConversions.ALLOWED && hasType(resolvedExpected, "String"))) //$NON-NLS-1$
                return;
            boolean withoutNested = !traceManagerAssignment && resolvedExpected != null
                && resolvedExpected.stream().noneMatch(item -> isValueCollection(McoreUtil.getTypeName(item)));
            compareValue(value, resolvedExpected, envs, conversions, withoutNested);
        }

        private void compareValue(Expression value, List<TypeItem> resolvedExpected, Environments envs,
            ImplicitConversions conversions, boolean withoutNested)
        {
            List<TypeItem> actual = formObjectTypes(value, resolve(expressionTypes(value, envs, withoutNested), value));
            int traceLine = unstableTypeLine(value);
            if (traceLine > 0)
                Global.tempLog("bsl-unstable-value-types", "module=" + moduleUri + " line=" + traceLine
                    + " projectValidation=" + projectValidation + " env=" + envs + " withoutNested=" + withoutNested
                    + " expected=" + traceTypeNames(resolvedExpected) + " actual=" + traceTypeNames(actual));
            if (withoutNested && (actual == null || actual.isEmpty()
                || hasType(actual, "Arbitrary") || hasType(actual, "Undefined")))
            {
                compareValue(value, resolvedExpected, envs, conversions, false);
                return;
            }
            if (traceManagerAssignment && isManagerAssignment(value.eContainer()))
                traceManager("comparison env=" + envs + " expected=" + traceTypeNames(resolvedExpected)
                    + " actual=" + traceTypeNames(actual));
            if (resolvedExpected == null || actual == null || actual.isEmpty())
                return;
            List<TypeItem> concreteActual = new ArrayList<>(actual);
            if (hasType(actual, "Undefined")) //$NON-NLS-1$
            {
                // В составном фактическом типе Неопределено не отменяет проверку конкретных типов.
                concreteActual.removeIf(item -> "Undefined".equals(McoreUtil.getTypeName(item))); //$NON-NLS-1$
                // Единственный фактический тип Неопределено совместим с любым приёмником.
                if (concreteActual.isEmpty())
                    return;
            }
            List<TypeItem> concreteExpected = new ArrayList<>();
            for (TypeItem item : resolvedExpected)
                if (!"Undefined".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                    concreteExpected.add(item);
            if (hasType(concreteExpected, "Arbitrary")) //$NON-NLS-1$
                return;
            // Неявное строковое представление и преобразование строки в число действуют в BSL.
            if (conversions == ImplicitConversions.ALLOWED && (hasType(concreteExpected, "String") //$NON-NLS-1$
                || hasType(concreteExpected, "Number") && hasType(concreteActual, "String"))) //$NON-NLS-1$ //$NON-NLS-2$
                return;
            if (!concreteExpected.isEmpty() && !concreteActual.isEmpty())
            {
                boolean compatible = compatibleTypes(concreteExpected, concreteActual, value, conversions, new IdentityHashMap<>());
                if (compatible)
                    return;
            }
            if (hasType(actual, "Arbitrary")) //$NON-NLS-1$
                return;
            if (withoutNested)
            {
                compareValue(value, resolvedExpected, envs, conversions, false);
                return;
            }
            String message = mismatchMessage(typesLine(withKnownExtensions(resolvedExpected), value),
                typesLine(withKnownExtensions(actual), value), envs);
            issue(message, value, null, WRONG_TYPE, envs, false);
        }

        private int unstableTypeLine(EObject value)
        {
            if (unstableTypeLines.isEmpty())
                return -1;
            var node = NodeModelUtils.getNode(value);
            return node != null && unstableTypeLines.contains(node.getStartLine()) ? node.getStartLine() : -1;
        }

        private void traceClientCall(int line, Environments envs, String detail)
        {
            Global.tempLog("bsl-unstable-value-types", "module=" + moduleUri + " line=" + line
                + " projectValidation=" + projectValidation + " env=" + envs
                + " thread=" + Thread.currentThread().getName() + " " + detail);
        }

        /**
         * {@code ЭтотОбъект}/{@code ЭтаФорма} модуля формы: EDT вычисляет базовый тип формы
         * ({@code ClientApplicationForm}), а само значение относится к типу-расширению формы
         * ({@code РасширениеФормыКлиентскогоПриложенияДляСправочника}). Тип-расширение EDT держит
         * в {@code refContextDefs} копии базового типа. Без подмены документированный тип-расширение
         * даёт ложное несоответствие (#1070).
         */
        private List<TypeItem> formObjectTypes(Expression value, List<TypeItem> actual)
        {
            if (actual == null || actual.isEmpty() || !(value instanceof StaticFeatureAccess access)
                || !isFormObjectName(access.getName()))
                return actual;
            Module owner = EcoreUtil2.getContainerOfType(value, Module.class);
            if (owner == null || owner.getModuleType() != ModuleType.FORM_MODULE)
                return actual;
            List<TypeItem> specialized = new ArrayList<>(actual);
            for (int i = 0; i < specialized.size(); i++)
            {
                TypeItem extension = FormItemTypes.formExtension(specialized.get(i));
                if (extension != null)
                    specialized.set(i, extension);
            }
            return specialized;
        }

        private static boolean isFormObjectName(String name)
        {
            return name != null && ("ЭтотОбъект".equalsIgnoreCase(name) || "ЭтаФорма".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                || "ThisObject".equalsIgnoreCase(name) || "ThisForm".equalsIgnoreCase(name)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static String mismatchMessage(String expected, String actual, Environments environments)
        {
            return "Несовместимые типы [" + environmentsText(environments) + "]:" //$NON-NLS-1$ //$NON-NLS-2$
                + "\n- ожидаемыми: " + expected //$NON-NLS-1$
                + "\n- полученными: " + actual; //$NON-NLS-1$
        }

        private static String environmentsText(Environments environments)
        {
            return java.util.Arrays.stream(environments.toArray()).map(McoreUtil::getEnvironmentText)
                .collect(java.util.stream.Collectors.joining(", ")); //$NON-NLS-1$
        }

        /** В тексте ошибки сохраняем типы значений массивов и списков значений. */
        private static String typesLine(List<TypeItem> types, EObject context)
        {
            return "<" + typesLine(types, context, java.util.Collections.newSetFromMap(new IdentityHashMap<>()), " | ") + ">"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        private static String typesLine(List<TypeItem> types, EObject context, Set<TypeItem> path, String separator)
        {
            Set<String> names = new java.util.LinkedHashSet<>();
            // Порядок как в подсказках и полях ввода; сортируем до усечения списка (#965).
            int[] order = TypeDescriptionPresentationHook.displayOrder(types, context);
            List<TypeItem> sorted = types;
            if (order != null)
            {
                sorted = new ArrayList<>(types.size());
                for (int index : order)
                    sorted.add(types.get(index));
            }
            for (TypeItem item : sorted)
            {
                String name = MdTypeMapping.diagnosticTypeDisplayName(item);
                if (name == null)
                    name = ""; //$NON-NLS-1$
                if (item instanceof Type collection && isValueCollection(McoreUtil.getTypeName(item))
                    && path.add(item))
                {
                    try
                    {
                        List<TypeItem> elements = collectionValues(collection, context);
                        if (elements != null && !elements.isEmpty() && !hasType(elements, "Arbitrary")) //$NON-NLS-1$
                        {
                            String elementNames = typesLine(elements, context, path, ", "); //$NON-NLS-1$
                            name += " из " + elementNames; //$NON-NLS-1$
                        }
                    }
                    finally
                    {
                        path.remove(item);
                    }
                }
                names.add(name);
            }
            if (names.size() <= MAX_TYPES_IN_MESSAGE)
                return String.join(separator, names);
            return String.join(separator, new ArrayList<>(names).subList(0, MAX_TYPES_IN_MESSAGE)) + ", ..."; //$NON-NLS-1$
        }

        /** Больше типов в тексте ошибки не показываем (#965). */
        private static final int MAX_TYPES_IN_MESSAGE = 10;

        /**
         * BslUtil.intersectTypeItem через getCastingType допускает Date вместо Number/Boolean
         * и наоборот. Конкретные ссылки и объекты метаданных также нельзя
         * считать совместимыми по общему родителю (CatalogRef, DocumentObject, AnyRef).
         * Составные типы сравниваем попарно: достаточно одной допустимой пары.
         */
        private static boolean compatibleTypes(List<TypeItem> expected, List<TypeItem> actual, EObject context,
            ImplicitConversions conversions, Map<TypeItem, Set<TypeItem>> comparing)
        {
            expected = withKnownExtensions(expected);
            actual = withKnownExtensions(actual);
            for (TypeItem target : expected)
                for (TypeItem value : actual)
                    if (isAnyRefOf(target, value) || isAnyRefOf(value, target)
                        || isReferenceSetOf(target, value) || isReferenceSetOf(value, target)
                        || BslReferenceObjectType.intersects(target, value)
                        || PlatformTemplateTypes.isTemplateOf(value, target, context)
                        || PlatformTemplateTypes.isTemplateOf(target, value, context)
                        || FormItemTypes.isExtensionOfBase(value, target)
                        || baseWithoutExtension(target, value, actual) || descends(value, target, context))
                        return true;
            boolean dateConversion = hasType(expected, "Date") //$NON-NLS-1$
                && (hasType(actual, "Number") || hasType(actual, "Boolean")) //$NON-NLS-1$ //$NON-NLS-2$
                || hasType(actual, "Date") //$NON-NLS-1$
                && (hasType(expected, "Number") || hasType(expected, "Boolean")); //$NON-NLS-1$ //$NON-NLS-2$
            boolean concreteMetadataValues = expected.stream().anyMatch(Session::isConcreteMetadataValue)
                && actual.stream().anyMatch(Session::isConcreteMetadataValue);
            boolean matchingCollections = hasType(expected, "Array") && hasType(actual, "Array") //$NON-NLS-1$ //$NON-NLS-2$
                || hasType(expected, "ValueList") && hasType(actual, "ValueList"); //$NON-NLS-1$ //$NON-NLS-2$
            if (conversions == ImplicitConversions.ALLOWED && !dateConversion && !concreteMetadataValues
                && !matchingCollections)
                return BslUtil.intersectTypeItem(expected, actual, context);
            Set<String> strict = Set.of("Date", "Number", "Boolean"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            for (TypeItem target : expected)
                for (TypeItem value : actual)
                {
                    String targetName = McoreUtil.getTypeName(target);
                    String valueName = McoreUtil.getTypeName(value);
                    if (isValueCollection(targetName) && targetName.equals(valueName)
                        && target instanceof Type targetCollection && value instanceof Type valueCollection)
                    {
                        if (compatibleCollectionValues(targetCollection, valueCollection, context, conversions, comparing))
                            return true;
                        continue;
                    }
                    if (conversions == ImplicitConversions.DISALLOWED)
                    {
                        if (targetName != null && targetName.equals(valueName))
                            return true;
                        continue;
                    }
                    if (isConcreteMetadataValue(target) && isConcreteMetadataValue(value))
                    {
                        if (targetName.equals(valueName))
                            return true;
                        continue;
                    }
                    if (targetName != null && valueName != null && strict.contains(targetName)
                        && strict.contains(valueName) && !targetName.equals(valueName)
                        && ("Date".equals(targetName) || "Date".equals(valueName))) //$NON-NLS-1$ //$NON-NLS-2$
                        continue;
                    if (BslUtil.intersectTypeItem(List.of(target), List.of(value), context))
                        return true;
                }
            return false;
        }

        /** Имена базовых типов из платформенного typeSets/anyRefTypeSet.xml. */
        private static final Set<String> ANY_REF_TEMPLATES = Set.of(
            "CatalogRefCatalogName", //$NON-NLS-1$
            "ExchangePlanRefExchangePlanName", //$NON-NLS-1$
            "ChartOfCharacteristicTypesRefChartOfCharacteristicTypesName", //$NON-NLS-1$
            "ChartOfAccountsRefChartOfAccountsName", //$NON-NLS-1$
            "DocumentRefDocumentName", //$NON-NLS-1$
            "EnumRefEnumerationName", //$NON-NLS-1$
            "BusinessProcessRefNameOfBusinessProcess", //$NON-NLS-1$
            "BusinessProcessRoutePointRefBusinessProcessName", //$NON-NLS-1$
            "TaskRefTaskName", //$NON-NLS-1$
            "ChartOfCalculationTypesRefChartOfCalculationTypesName"); //$NON-NLS-1$

        /** ЛюбаяСсылка включает конкретные ссылки, наборы ссылок и их платформенные шаблоны. */
        private static boolean isAnyRefOf(TypeItem anyRef, TypeItem reference)
        {
            if (!"AnyRef".equals(McoreUtil.getTypeName(anyRef))) //$NON-NLS-1$
                return false;
            String name = McoreUtil.getTypeName(reference);
            if (name == null)
                return false;
            if (reference instanceof Type && ANY_REF_TEMPLATES.contains(name))
                return true;
            return (reference instanceof TypeSet || name.indexOf('.') > 0)
                && McoreUtil.getTypeCategory(reference).endsWith("Ref"); //$NON-NLS-1$
        }

        /** Набор ссылок одного вида метаданных пересекается с конкретной ссылкой из этого набора. */
        private static boolean isReferenceSetOf(TypeItem set, TypeItem reference)
        {
            if (!(set instanceof TypeSet))
                return false;
            String name = McoreUtil.getTypeName(set);
            if (name == null || !name.endsWith("Ref")) //$NON-NLS-1$
                return false;
            String referenceName = McoreUtil.getTypeName(reference);
            return referenceName != null && referenceName.startsWith(name + '.');
        }

        /** Базовый тип с единственным видом в refContextDefs сравнивается как этот вид. */
        private static List<TypeItem> withKnownExtensions(List<TypeItem> types)
        {
            List<TypeItem> result = null;
            for (int i = 0; i < types.size(); i++)
            {
                TypeItem known = FormItemTypes.soleExtension(types.get(i));
                if (known == null)
                    continue;
                if (result == null)
                    result = new ArrayList<>(types);
                result.set(i, known);
            }
            return result == null ? types : result;
        }

        /**
         * Ожидаемое расширение принимает фактический базовый тип только пока вид элемента не известен.
         * {@code ПолеФормы} с видом поля ввода не подходит туда, где ждут расширение поля диаграммы.
         */
        private static boolean baseWithoutExtension(TypeItem expected, TypeItem actual, List<TypeItem> actualTypes)
        {
            if (!FormItemTypes.isExtensionOfBase(expected, actual))
                return false;
            for (TypeItem item : actualTypes)
                if (FormItemTypes.isExtensionOfBase(item, actual))
                    return false;
            return true;
        }

        /** Наследник по цепочке getParentType: ОбъектМетаданныхСправочник передаётся туда, где ждут ОбъектМетаданных. */
        private static boolean descends(TypeItem value, TypeItem target, EObject context)
        {
            String targetName = McoreUtil.getTypeName(target);
            if (targetName == null || !(value instanceof Type type))
                return false;
            TypeItem current = type.getParentType();
            for (int depth = 0; current != null && depth < 32; depth++)
            {
                if (!(EcoreUtil.resolve(current, context) instanceof Type parent) || parent.eIsProxy())
                    return false;
                if (targetName.equals(McoreUtil.getTypeName(parent)))
                    return true;
                current = parent.getParentType();
            }
            return false;
        }

        private static boolean isValueCollection(String name)
        {
            return "Array".equals(name) || "ValueList".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** В списке значений сравниваем свойство Значение, в массиве — сам элемент. */
        private static List<TypeItem> collectionValues(Type collection, EObject context)
        {
            if (collection.getCollectionElementTypes() == null)
                return null;
            List<TypeItem> elements = resolve(collection.getCollectionElementTypes().allTypes(), context);
            if (elements == null || !"ValueList".equals(McoreUtil.getTypeName(collection))) //$NON-NLS-1$
                return elements;
            List<TypeItem> values = new ArrayList<>();
            for (TypeItem item : elements)
            {
                if (!(item instanceof Type listItem) || listItem.getContextDef() == null)
                    return null;
                List<TypeItem> itemValues = List.of();
                for (Property property : listItem.getContextDef().allProperties())
                    if ("Value".equals(property.getName())) //$NON-NLS-1$
                    {
                        itemValues = resolve(property.getTypes(), context);
                        break;
                    }
                if (itemValues == null || itemValues.isEmpty())
                    return null;
                values.addAll(itemValues);
            }
            return values;
        }

        /** Неизвестный состав коллекции не доказывает несовместимость. */
        private static boolean compatibleCollectionValues(Type expected, Type actual, EObject context,
            ImplicitConversions conversions, Map<TypeItem, Set<TypeItem>> comparing)
        {
            List<TypeItem> targets = collectionValues(expected, context);
            List<TypeItem> values = collectionValues(actual, context);
            if (targets == null || values == null || targets.isEmpty() || values.isEmpty())
                return true;
            if (targets.stream().allMatch(type -> "Undefined".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                return true;
            values.removeIf(type -> "Undefined".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
            targets.removeIf(type -> "Undefined".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
            if (values.isEmpty() || conversions == ImplicitConversions.ALLOWED && hasType(targets, "String") //$NON-NLS-1$
                || hasType(targets, "Arbitrary") //$NON-NLS-1$
                || hasType(values, "Arbitrary")) //$NON-NLS-1$
                return true;
            Set<TypeItem> paired = comparing.computeIfAbsent(expected,
                key -> java.util.Collections.newSetFromMap(new IdentityHashMap<>()));
            // Повтор той же пары на текущем пути — циклические типы коллекций.
            if (!paired.add(actual))
                return true;
            try
            {
                boolean compatible = compatibleTypes(targets, values, context, conversions, comparing);
                return compatible;
            }
            finally
            {
                paired.remove(actual);
            }
        }

        /** Ссылка или объект с именем метаданных: CatalogRef.Валюты, DocumentObject.Заказ и т.п. */
        private static boolean isConcreteMetadataValue(TypeItem type)
        {
            String name = McoreUtil.getTypeName(type);
            return name != null && name.indexOf('.') > 0
                && (McoreUtil.getTypeCategory(type).endsWith("Ref") //$NON-NLS-1$
                    || McoreUtil.getTypeCategory(type).endsWith("Object")); //$NON-NLS-1$
        }

        /** Неразрешённая ссылка — неполное знание, а не доказанная несовместимость. */
        private static List<TypeItem> resolve(List<TypeItem> items, EObject context)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem item : items)
                if (!resolveItem(item, context, result))
                    return null;
            return result;
        }

        private static boolean resolveItem(TypeItem item, EObject context, List<TypeItem> result)
        {
            if (!(EcoreUtil.resolve(item, context) instanceof TypeItem resolved) || resolved.eIsProxy())
                return false;
            List<TypeItem> alternatives = BslDocCommentTypeMerge.alternatives(resolved);
            if (alternatives.size() != 1 || alternatives.get(0) != resolved)
            {
                List<TypeItem> expanded = resolve(alternatives, context);
                if (expanded == null)
                    return false;
                result.addAll(expanded);
                return true;
            }
            // У порождённого TypeSet getTypes() не отражает состав в контексте проекта.
            // Именно этот геттер читает BslUtil.intersectTypeItem, поэтому раскрываем заранее.
            if (resolved instanceof TypeSet
                && Set.of("DefinedType", "Characteristic").contains(McoreUtil.getTypeCategory(resolved))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                List<TypeItem> expanded = McoreUtil.flatTypes(List.of(resolved), context);
                for (TypeItem member : expanded)
                {
                    if (!(EcoreUtil.resolve(member, context) instanceof TypeItem concrete) || concrete.eIsProxy())
                        return false;
                    result.add(concrete);
                }
            }
            else
                result.add(resolved);
            return true;
        }

        private static boolean hasType(List<TypeItem> items, String name)
        {
            for (TypeItem item : items)
                if (name.equals(McoreUtil.getTypeName(item)))
                    return true;
            return false;
        }

        private void issue(String message, EObject source, EStructuralFeature feature, String code,
            Environments envs)
        {
            issue(message, source, feature, code, envs, true);
        }

        private void issue(String message, EObject source, EStructuralFeature feature, String code,
            Environments envs, boolean appendEnvironments)
        {
            if (traceManagerAssignment && isManagerAssignment(source.eContainer()))
                traceManager("issue env=" + envs + " legacy=" + appendEnvironments + " message="
                    + message.replace('\n', ' '));
            if (!reported.add(new IssueKey(source, feature, code, message, envs)))
                return;
            if (WRONG_TYPE.equals(code))
                typeIssues.merge(source, envs, Environments::add);
            String text = appendEnvironments ? message + " [" + environmentsText(envs) + "]" : message; //$NON-NLS-1$ //$NON-NLS-2$
            int traceLine = unstableTypeLine(source);
            if (traceLine > 0)
                Global.tempLog("bsl-unstable-value-types", "module=" + moduleUri + " line=" + traceLine
                    + " projectValidation=" + projectValidation + " env=" + envs + " emitted=" + text.replace('\n', ' '));
            if (traceManagerAssignment)
            {
                var node = NodeModelUtils.getNode(source);
                Global.tempLog("bsl-warning-count", "emitted thread=" + Thread.currentThread().getName()
                    + " check=" + ComfortCheckIds.BSL_VALUE_TYPE
                    + " line=" + (node == null ? -1 : node.getStartLine())
                    + " offset=" + (node == null ? -1 : node.getOffset())
                    + " message=" + text.replace('\n', ' ').replace('\r', ' '));
            }
            if (feature == null)
                acceptor.addIssue(text, source);
            else
                acceptor.addIssue(text, source, feature);
        }
    }

    private static record IssueKey(EObject source, EStructuralFeature feature, String code, String message,
        Environments environments) {}
}

