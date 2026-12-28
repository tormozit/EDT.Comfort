// BslFormTypeContextEnrichment.java
package tormozit;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectDescription;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;

import com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.v8.dt.metadata.mdclass.AbstractForm;
import com._1c.g5.v8.dt.metadata.mdclass.DataProcessorAttribute;

/**
 * Дополнение типа формы экспортом её модуля и допуск {@code ПолучитьФорму} в
 * {@code GetOrOpenFormInvocationTypesComputer}.
 * <p>
 * EDT при {@code см. ОбщаяФорма.…} и {@code ОткрытьФорму/ПолучитьФорму("…")}
 * кладёт в {@code refContextDefs} только {@code Form.getFormContext()} (реквизиты/
 * элементы). Экспортные процедуры и переменные модуля живут в
 * {@code Module.getContextDef()} и туда не попадают — после точки их не видно.
 * <p>
 * Допуск глобального {@code ПолучитьФорму} (реквизиты конкретной формы) — безусловный:
 * это дыра EDT в {@code StaticFeatureAccess}, не «расширенный» расчёт.
 * Типы из {@code см.} в параметрах считает уже загруженный {@code BslTreeTypeSystem};
 * обогащение экспортом — после {@code installTypeSystem} через подкласс в
 * {@link BslStructureInsertCommentTypes}.
 */
public final class BslFormTypeContextEnrichment
{
    /** Защита от рекурсии {@code installTypeSystem} модуля формы из чужого модуля. */
    private static final Set<Module> INSTALLING_FORM_MODULE =
        Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    /**
     * Модули формы, для которых полный расчёт уже делали в этой сессии JVM. Ключи слабые: каждая
     * перепроверка проекта даёт новые экземпляры модулей, и сильный набор удерживал все прежние вместе
     * с деревом разбора и набором ресурсов (issue 948). {@code Module} равен только самому себе.
     */
    private static final Set<Module> FORM_MODULE_INSTALLED =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private static final String TARGET_GET_OR_OPEN =
        "com._1c.g5.v8.dt.bsl.typesystem.GetOrOpenFormInvocationTypesComputer"; //$NON-NLS-1$
    private static final String TARGET_TYPE_SYSTEM_UTIL =
        "com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil"; //$NON-NLS-1$
    private static final String SELF_INTERNAL = "tormozit/BslFormTypeContextEnrichment"; //$NON-NLS-1$
    private static final String AFTER_TYPES_LIST_DESC =
        "(Ljava/util/List;)Ljava/util/List;"; //$NON-NLS-1$
    private static final String AFTER_TYPES_COLLECTION_DESC =
        "(Ljava/util/Collection;)Ljava/util/Collection;"; //$NON-NLS-1$
    private static final String IS_GET_FORM_DESC = "(Ljava/lang/String;)Z"; //$NON-NLS-1$

    private static final AtomicBoolean installed = new AtomicBoolean();
    private static final AtomicBoolean attributeTransformerInstalled = new AtomicBoolean();
    private static final String ATTRIBUTE_INFERRER =
        "com._1c.g5.v8.dt.form.resource.FormImplicitRefInferrer"; //$NON-NLS-1$
    private static final String INTERNAL_ATTRIBUTE_INFERRER =
        "com._1c.g5.v8.dt.internal.form.resource.FormImplicitRefInferrer";
    private static final String PROPERTY_COMPUTER =
        "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
    private static final String ATTRIBUTE_CALLBACK = "tormozit.formAttribute.types"; //$NON-NLS-1$
    private static final String ATTRIBUTE_ACCESS_CALLBACK = "tormozit.formAttribute.accessTypes"; //$NON-NLS-1$
    private static final String INDEX_ACCESS_CALLBACK = "tormozit.indexAccess.types"; //$NON-NLS-1$
    private static final ThreadLocal<Set<StaticFeatureAccess>> ATTRIBUTE_ACCESS_VISITING =
        ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private BslFormTypeContextEnrichment() {}

    /** Регистрация {@link WeavingHook}; как можно раньше из {@code Activator.start}. */
    public static void installWeavingHook()
    {
        if (!installed.compareAndSet(false, true))
            return;
        System.getProperties().put(ATTRIBUTE_CALLBACK,
            (java.util.function.Function<Object[], Object>) BslFormTypeContextEnrichment::afterAttributeTypes);
        System.getProperties().put(ATTRIBUTE_ACCESS_CALLBACK,
            (java.util.function.Function<Object[], Object>) BslFormTypeContextEnrichment::afterAttributeAccessTypes);
        System.getProperties().put(INDEX_ACCESS_CALLBACK,
            (java.util.function.Function<Object[], Object>) BslFormTypeContextEnrichment::afterIndexAccessTypes);
        Bundle bundle = FrameworkUtil.getBundle(BslFormTypeContextEnrichment.class);
        BundleContext context = bundle != null ? bundle.getBundleContext() : null;
        if (context != null)
            context.registerService(WeavingHook.class, new FormTypesWeavingHook(), null);
    }

    /** Уже загруженные вычислители и сохранённые контексты форм проходят тот же нормализатор. */
    static void installAttributeTypes()
    {
        if (!attributeTransformerInstalled.compareAndSet(false, true))
            return;
        if (Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
        {
            return;
        }
        boolean ok = BslDocCommentDescriptionFix.registerExtraTransformer(new AttributeTypesTransformer(),
            ATTRIBUTE_INFERRER, INTERNAL_ATTRIBUTE_INFERRER, PROPERTY_COMPUTER);
        if (!ok)
            attributeTransformerInstalled.set(false);
    }

    /** Пустой тип реквизита формы означает Произвольный, а не отсутствие значения. */
    private static Object afterAttributeTypes(Object[] args)
    {
        Object result = args[0];
        Property namedProperty = args[1] instanceof Property prop ? prop : null;
        DerivedProperty property = namedProperty instanceof DerivedProperty derived ? derived
            : result instanceof DerivedProperty derived ? derived : null;
        Property commandBarProperty = namedProperty != null ? namedProperty : property;
        if (result instanceof List<?> && namedProperty != null)
        {
            Object keyType = DynamicFeatureAccessComputerHook.correctInformationRegisterKeyType(result,
                namedProperty.getName());
            if (keyType == result)
                keyType = DynamicFeatureAccessComputerHook.correctInformationRegisterKeyType(result,
                    namedProperty.getNameRu());
            if (keyType != result)
                return keyType;
        }
        FormAttribute attribute = args[1] instanceof FormAttribute formAttribute ? formAttribute
            : property != null && property.getSource() instanceof FormAttribute formAttribute ? formAttribute : null;
        // КоманднаяПанель/CommandBar: дополняем FormGroup расширением командной панели.
        if (commandBarProperty != null)
            result = FormItemTypes.withCommandBarExtension(result, commandBarProperty.getName(),
                commandBarProperty.getNameRu());
        if (property == null || attribute == null || attribute.eIsProxy())
            return result;
        if (!property.getTypes().isEmpty() || attribute.getValueType() == null
            || !attribute.getValueType().getTypes().isEmpty())
            return result;
        IRuntimeVersionSupport versions = (IRuntimeVersionSupport)args[2];
        Version version = versions.getRuntimeVersionOrDefault(attribute, Version.LATEST);
        IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
        TypeItem arbitrary = (TypeItem)provider.getProxy("Arbitrary"); //$NON-NLS-1$
        // Чтение уже сохранённого BM-контекста может идти в read-only транзакции.
        if (result instanceof List<?>)
            return List.of(arbitrary);
        var container = McoreFactory.eINSTANCE.createTypeContainerRef();
        container.getTypes().add(arbitrary);
        property.setTypeContainer(container);
        return result;
    }

    /**
     * {@code Структура[Ключ]}: у типа нет метода {@code Получить}, и EDT берёт тип элемента коллекции —
     * {@code КлючИЗначение} (элемент обхода), хотя по ключу читается значение.
     * Для полного индексного обращения без вычисленного типа результат — Произвольный (#1115).
     */
    private static Object afterIndexAccessTypes(Object[] args)
    {
        if (!(args[0] instanceof List<?> result)
            || !(args[1] instanceof IndexAccess access)
            || access.getSource() == null || access.getIndex() == null)
            return args[0];
        // Список после точки у [0] берёт этот результат, а не разбор цепочки.
        // У переменной с выгрузкой здесь платформенная строка без колонок запроса.
        if (BslQueryResultTypes.hasUnloadedRow(
            result.stream().filter(TypeItem.class::isInstance).map(TypeItem.class::cast).toList()))
            return BslQueryResultTypes.withRichRow(
                result.stream().filter(TypeItem.class::isInstance).map(TypeItem.class::cast).toList(),
                access.getSource());
        boolean onlyPairs = result.stream().allMatch(item ->
            item instanceof TypeItem type && "KeyAndValue".equals(McoreUtil.getTypeName(type)));
        if (!onlyPairs && !result.stream().allMatch(item -> item instanceof TypeItem type && isArbitrary(type)))
            return args[0];

        Environments environments = (Environments)args[4];
        List<TypeItem> source = ((TypesComputer)args[3]).computeTypes(access.getSource(), environments);
        List<TypeItem> dynamicListValues = dynamicListIndexTypes(access, source, environments);
        if (!dynamicListValues.isEmpty())
            return dynamicListValues;
        if (!result.isEmpty())
        {
            if (!onlyPairs || source.isEmpty())
                return args[0];
            for (TypeItem item : source)
            {
                String name = McoreUtil.getTypeName(item);
                if (!"Structure".equals(name) && !"FixedStructure".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                    return args[0];
            }
        }
        IRuntimeVersionSupport versions = (IRuntimeVersionSupport)args[2];
        Version version = versions.getRuntimeVersionOrDefault(access, Version.LATEST);
        IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
        return List.of((TypeItem)provider.getProxy("Arbitrary")); //$NON-NLS-1$
    }

    /** Индексный доступ к коллекциям динамического списка возвращает результат метода Получить. */
    static List<TypeItem> dynamicListIndexTypes(IndexAccess access, List<TypeItem> owners, Environments environments)
    {
        if (owners.isEmpty() || !owners.stream().map(McoreUtil::getTypeName).allMatch(name ->
            "DynamicListRows".equals(name) || "DynamicListCellAppearances".equals(name)))
            return List.of();

        var resource = access.eResource();
        Set<TypeItem> values = new LinkedHashSet<>();
        for (TypeItem owner : owners)
        {
            if (ForeignModuleModel.resolveForHint(owner, resource) instanceof Type type && type.getContextDef() != null)
                for (var method : type.getContextDef().allMethods())
                    if ("Get".equals(method.getName()) && method.environments().containsAny(environments))
                        values.addAll(method.getRetValType());
        }
        return List.copyOf(values);
    }

    /** Тип произвольного реквизита формы или обработки уточняется по присваиваниям в модуле. */
    private static Object afterAttributeAccessTypes(Object[] args)
    {
        StaticFeatureAccess access = (StaticFeatureAccess)args[1];
        // КоманднаяПанель/CommandBar: дополняем FormGroup расширением командной панели.
        Object commandBarResult = FormItemTypes.withCommandBarExtension(args[0], access.getName());
        if (access.getFeatureEntries().isEmpty()
            || !(access.getFeatureEntries().get(0).getFeature() instanceof DerivedProperty property))
            return commandBarResult;
        EObject source = property.getSource();
        var type = source instanceof FormAttribute attribute ? attribute.getValueType()
            : source instanceof DataProcessorAttribute attribute && !attribute.eIsProxy() ? attribute.getType() : null;
        boolean arbitrary = type != null && type.getTypes().stream().allMatch(BslFormTypeContextEnrichment::isArbitrary);
        if (!arbitrary || !access.getFeatureEntries().stream().allMatch(entry -> sameProperty(entry.getFeature(), property)))
            return commandBarResult;
        Set<StaticFeatureAccess> visiting = ATTRIBUTE_ACCESS_VISITING.get();
        if (!visiting.add(access))
            return commandBarResult;
        try
        {
            TypesComputer computer = (TypesComputer)args[3];
            Environments environments = (Environments)args[4];
            Module module = EcoreUtil2.getContainerOfType(access, Module.class);
            Method method = EcoreUtil2.getContainerOfType(access, Method.class);
            SimpleStatement assigned = precedingAssignment(method, access, property);
            List<TypeItem> computed = assigned == null || module == null ? List.of()
                : BslDocCommentComputedTypes.assignmentValueTypes(assigned, module, computer, environments);
            var node = NodeModelUtils.findActualNodeFor(access);
            computed = BslStructureInsertCommentTypes.moduleAssignmentTypes(module, property, computed,
                node == null ? -1 : node.getOffset(), environments, access.getName(), property.getName(),
                property.getNameRu());
            return computed.isEmpty() ? commandBarResult : new ArrayList<>(computed);
        }
        finally
        {
            visiting.remove(access);
            if (visiting.isEmpty())
                ATTRIBUTE_ACCESS_VISITING.remove();
        }
    }

    private static boolean isArbitrary(TypeItem type)
    {
        return "Arbitrary".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
    }

    private static SimpleStatement precedingAssignment(Method method, StaticFeatureAccess access,
        DerivedProperty property)
    {
        if (method == null)
            return null;
        Statement current = EcoreUtil2.getContainerOfType(access, Statement.class);
        if (current instanceof SimpleStatement simple && simple.getLeft() == access && simple.getRight() != null)
            return simple;
        // Соседние операторы в одной ветке имеют общий список, даже если его владелец не метод.
        if (current != null && current.eContainer() != method && current.eContainmentFeature().isMany()
            && !writesAttribute(current, property)
            && current.eContainer().eGet(current.eContainmentFeature()) instanceof List<?> statements)
        {
            int position = statements.indexOf(current);
            if (position > 0 && statements.get(position - 1) instanceof SimpleStatement previous
                && previous.getRight() != null && refersToAttribute(previous.getLeft(), property))
                return previous;
        }
        SimpleStatement assigned = null;
        for (Statement statement : method.getStatements())
        {
            if (EcoreUtil.isAncestor(statement, access))
                return writesAttribute(statement, property) ? null : assigned;
            if (statement instanceof SimpleStatement simple && refersToAttribute(simple.getLeft(), property))
                assigned = simple.getRight() == null ? null : simple;
            else if (writesAttribute(statement, property))
                assigned = null;
        }
        return null;
    }

    private static boolean writesAttribute(Statement statement, DerivedProperty property)
    {
        if (statement instanceof SimpleStatement simple && refersToAttribute(simple.getLeft(), property))
            return true;
        for (SimpleStatement simple : EcoreUtil2.getAllContentsOfType(statement, SimpleStatement.class))
            if (refersToAttribute(simple.getLeft(), property))
                return true;
        return false;
    }

    static boolean refersToAttribute(Expression expression, DerivedProperty property)
    {
        if (expression instanceof StaticFeatureAccess access)
            return access.getFeatureEntries().stream().anyMatch(entry -> sameProperty(entry.getFeature(), property));
        if (expression instanceof DynamicFeatureAccess access && access.getSource() instanceof StaticFeatureAccess source
            && isCurrentFormName(source.getName()))
            return access.getFeatureEntries().stream().anyMatch(entry -> sameProperty(entry.getFeature(), property));
        return false;
    }

    private static boolean sameProperty(EObject feature, DerivedProperty property)
    {
        if (feature == property)
            return true;
        if (!(feature instanceof DerivedProperty derived))
            return false;
        EObject source = derived.getSource();
        EObject attribute = property.getSource();
        if (!(source instanceof FormAttribute && attribute instanceof FormAttribute)
            && !(source instanceof DataProcessorAttribute && attribute instanceof DataProcessorAttribute))
            return false;
        return source == attribute || (source.eResource() != null || source.eIsProxy())
            && (attribute.eResource() != null || attribute.eIsProxy())
            && EcoreUtil.getURI(source).equals(EcoreUtil.getURI(attribute));
    }

    private static boolean isCurrentFormName(String name)
    {
        return "ЭтотОбъект".equalsIgnoreCase(name) || "ЭтаФорма".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "ThisObject".equalsIgnoreCase(name) || "ThisForm".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isFormInferrer(String className)
    {
        return ATTRIBUTE_INFERRER.equals(className) || INTERNAL_ATTRIBUTE_INFERRER.equals(className);
    }

    /** Точки возврата FormImplicitRefInferrer и TypesComputer в EDT 2026.1 и 2026.2. */
    static byte[] transformAttributeTypes(String className, byte[] bytes)
    {
        boolean inferrer = isFormInferrer(className);
        String descriptor = inferrer
            ? "(Lcom/_1c/g5/v8/dt/form/model/FormAttribute;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Lcom/_1c/g5/v8/dt/mcore/DerivedProperty;" //$NON-NLS-1$
            : "(Lcom/_1c/g5/v8/dt/mcore/Property;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
        byte[] transformed = BslTypesComputerHook.transformReturnCallback(className, bytes,
            inferrer ? "inferProperty" : "_compute", descriptor, ATTRIBUTE_CALLBACK); //$NON-NLS-1$ //$NON-NLS-2$
        if (!inferrer && transformed != null)
            transformed = BslTypesComputerHook.transformReturnCallback(className, transformed, "_compute", //$NON-NLS-1$
                "(Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;", //$NON-NLS-1$
                ATTRIBUTE_ACCESS_CALLBACK);
        if (!inferrer && transformed != null)
            transformed = BslTypesComputerHook.transformReturnCallback(className, transformed, "_compute", //$NON-NLS-1$
                "(Lcom/_1c/g5/v8/dt/bsl/model/IndexAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;", //$NON-NLS-1$
                INDEX_ACCESS_CALLBACK);
        return transformed;
    }

    private static final class AttributeTypesTransformer implements ClassFileTransformer
    {
        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefining, ProtectionDomain domain,
            byte[] bytes)
        {
            String className = name == null ? "" : name.replace('/', '.'); //$NON-NLS-1$
            return isFormInferrer(className) || PROPERTY_COMPUTER.equals(className)
                ? transformAttributeTypes(className, bytes) : null;
        }
    }

    /**
     * Глобальный {@code ПолучитьФорму}/{@code GetForm} — то, что EDT отсекает в
     * {@code StaticFeatureAccess} до разбора имени формы.
     */
    public static boolean isStaticGetFormMethod(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        return "getform".equalsIgnoreCase(name) //$NON-NLS-1$
            || "получитьформу".equalsIgnoreCase(name); //$NON-NLS-1$
    }

    /** Глобальный {@code ОткрытьФорму}/{@code OpenForm}. */
    public static boolean isStaticOpenFormMethod(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        return "openform".equalsIgnoreCase(name) //$NON-NLS-1$
            || "открытьформу".equalsIgnoreCase(name); //$NON-NLS-1$
    }

    /** Имя формы в строковом аргументе {@code ПолучитьФорму}/{@code ОткрытьФорму}. */
    public static boolean isStaticGetOrOpenFormMethod(String name)
    {
        return isStaticGetFormMethod(name) || isStaticOpenFormMethod(name);
    }

    /**
     * EDT 28.0.1.v202605050943 ищет имя в scope форм без разрешения роли (issue 980).
     * На промахе используем общий поиск формы; тип по BasicForm дальше считает сама EDT.
     */
    public static IEObjectDescription findForm(IScope scope, QualifiedName name, Invocation invocation)
    {
        IEObjectDescription found = scope.getSingleElement(name);
        if (found != null || name.getSegmentCount() != 3
            || !BslLiteralValues.STANDARD_FORMS.containsKey(name.getLastSegment())
            || !(invocation.eResource() instanceof XtextResource resource))
            return found;
        var form = BslLiteralValues.basicFormByName(name.toString(), resource);
        return form != null ? EObjectDescription.create(name, form) : null;
    }

    /** Обогащает типы формы экспортом модуля; список тот же экземпляр. */
    public static List<?> afterFormTypes(List<?> types)
    {
        enrichTypes(types);
        return types;
    }

    /** То же для {@code Collection} из документирующего комментария. */
    public static Collection<?> afterCommentTypes(Collection<?> types)
    {
        enrichTypes(types);
        return types;
    }

    /**
     * После {@code BslTreeTypeSystem.installTypeSystem}: типы из {@code см.} уже лежат
     * в состояниях параметров, но без экспорта модуля. Weaving {@code BslTreeTypeSystem}
     * невозможен (синглтон загружен до Comfort) — обогащаем состояния на месте.
     */
    public static void enrichModule(Module module)
    {
        if (module == null || module.eIsProxy())
            return;
        try
        {
            BslStructureInsertCommentTypes.enrichExportModuleVariables(module);
            for (Method method : module.allMethods())
                enrichMethodUnchecked(method);
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * Узкий проход для {@code lightInstallingTypeSystem} — только текущий метод.
     */
    public static void enrichMethod(Method method)
    {
        if (method == null || method.eIsProxy())
            return;
        enrichMethodUnchecked(method);
    }

    private static void enrichMethodUnchecked(Method method)
    {
        try
        {
            for (FormalParam param : method.getFormalParams())
                enrichStateCollector(param.getTypeStateProvider());
            enrichStateCollectorList(method.getFinalInParamState());
            enrichStateCollectorList(method.getFinalOutParamState());
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * Добавляет {@code Module.getContextDef()} к {@code refContextDefs} типа формы.
     */
    public static void enrichTypes(Collection<?> types)
    {
        if (types == null || types.isEmpty())
            return;
        boolean scopeOwner = BslStructureInsertCommentTypes.beginExportVarsScope();
        try
        {
            for (Object item : types)
                enrichTypeItem(item);
        }
        catch (Throwable ignored)
        {
        }
        finally
        {
            BslStructureInsertCommentTypes.endExportVarsScope(scopeOwner);
        }
    }

    private static void enrichStateCollectorList(
        org.eclipse.emf.common.util.EList<VariableTypeStateProviderCollector> collectors)
    {
        if (collectors == null || collectors.isEmpty())
            return;
        for (VariableTypeStateProviderCollector collector : collectors)
            enrichStateCollector(collector);
    }

    private static void enrichStateCollector(VariableTypeStateProviderCollector collector)
    {
        if (collector == null)
            return;
        for (TypeSystemMode mode : TypeSystemMode.values())
        {
            VariableTypeStateProvider provider = collector.get(mode);
            if (provider == null)
                continue;
            List<VariableTypeState> states = provider.getAll();
            if (states == null || states.isEmpty())
                continue;
            for (VariableTypeState state : states)
            {
                if (state == null || !state.hasTypes())
                    continue;
                for (Object item : state.getTypes())
                    enrichTypeItem(item);
            }
        }
    }

    private static void enrichTypeItem(Object item)
    {
        if (!(item instanceof Type type))
            return;
        ContextDef contextDef = type.getContextDef();
        if (contextDef == null)
            return;
        EList<ContextDef> refs = contextDef.getRefContextDefs();
        if (refs == null || refs.isEmpty())
            return;
        List<ContextDef> toAdd = new ArrayList<>();
        for (ContextDef ref : new ArrayList<>(refs))
        {
            if (ref == null || ref.eIsProxy())
                continue;
            EObject container = ref.eContainer();
            if (!(container instanceof AbstractForm form) || form.eIsProxy())
                continue;
            Module module = form.getModule();
            if (module == null || module.eIsProxy())
                continue;
            prepareFormModuleExportContext(module);
            ContextDef moduleCtx = module.getContextDef();
            if (moduleCtx == null || moduleCtx.eIsProxy())
                continue;
            if (refs.contains(moduleCtx) || toAdd.contains(moduleCtx))
                continue;
            toAdd.add(moduleCtx);
        }
        if (!toAdd.isEmpty())
            refs.addAll(toAdd);
    }

    /**
     * Модуль формы из {@code см. …} в чужом модуле: состояния переменных уже могли
     * обогатиться, но {@code ContextDef} экспорта — снимок {@code ContextDefTypesBuilder}.
     */
    private static void prepareFormModuleExportContext(Module module)
    {
        try
        {
            ensureFormModuleTypesInstalled(module);
            BslStructureInsertCommentTypes.enrichExportModuleVariables(module);
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * Модуль формы из {@code см. …} в чужом модуле: без полного расчёта типов
     * {@code Перем … Экспорт; // см. …} не попадает в {@code ContextDef}.
     */
    private static void ensureFormModuleTypesInstalled(Module module)
    {
        if (module == null || module.eIsProxy())
            return;
        if (FORM_MODULE_INSTALLED.contains(module))
            return;
        // В сборке вложенный полный расчёт модуля формы тянет цепочку по всей конфигурации
        // (разбор модулей, десятки ГБ, паралич GC). Берём только уже посчитанное.
        if (BslDocCommentComputedTypes.isBuildThread())
            return;
        if (!INSTALLING_FORM_MODULE.add(module))
            return;
        try
        {
            BslTreeTypeSystem tree = BslStructureInsertCommentTypes.peekTreeTypeSystem();
            if (tree == null)
                return;
            BslStructureInsertCommentTypes.installTypeSystemNonInterruptable(tree, module);
            FORM_MODULE_INSTALLED.add(module);
        }
        catch (Throwable ignored)
        {
        }
        finally
        {
            INSTALLING_FORM_MODULE.remove(module);
        }
    }

    static byte[] transformGetOrOpenForm(byte[] classfileBuffer)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (mv == null)
                    return null;
                if ("getTypes".equals(name) //$NON-NLS-1$
                    && descriptor != null
                    && descriptor.endsWith(")Ljava/util/List;")) //$NON-NLS-1$
                {
                    return new EnrichListReturnVisitor(mv, touched);
                }
                if ("computeTypes".equals(name) //$NON-NLS-1$
                    && descriptor != null
                    && descriptor.endsWith(")Ljava/util/List;")) //$NON-NLS-1$
                {
                    return new AllowStaticGetFormVisitor(mv, touched);
                }
                return mv;
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    static byte[] transformTypeSystemUtil(byte[] classfileBuffer)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (mv == null)
                    return null;
                if (!"computeCommentTypes".equals(name) //$NON-NLS-1$
                    || descriptor == null
                    || !descriptor.endsWith(")Ljava/util/Collection;")) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN)
                        {
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                "afterCommentTypes", AFTER_TYPES_COLLECTION_DESC, false); //$NON-NLS-1$
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    /** Перед {@code ARETURN} списка типов вызывает {@link #afterFormTypes}. */
    private static final class EnrichListReturnVisitor extends MethodVisitor
    {
        private final AtomicBoolean touched;

        EnrichListReturnVisitor(MethodVisitor mv, AtomicBoolean touched)
        {
            super(Opcodes.ASM9, mv);
            this.touched = touched;
        }

        @Override
        public void visitInsn(int opcode)
        {
            if (opcode == Opcodes.ARETURN)
            {
                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                    "afterFormTypes", AFTER_TYPES_LIST_DESC, false); //$NON-NLS-1$
                touched.set(true);
            }
            super.visitInsn(opcode);
        }
    }

    /**
     * После проверки {@code OpenForm}, перед {@code emptyList}, допускает
     * {@code ПолучитьФорму}/{@code GetForm} с переходом на ту же метку, что и у
     * успешного {@code OpenForm}.
     */
    private static final class AllowStaticGetFormVisitor extends MethodVisitor
    {
        private final AtomicBoolean touched;
        private boolean sawOpenFormLdc;
        private boolean afterOpenFormEquals;
        private Label continueAfterOpenFormCheck;
        private boolean gatePatched;

        AllowStaticGetFormVisitor(MethodVisitor mv, AtomicBoolean touched)
        {
            super(Opcodes.ASM9, mv);
            this.touched = touched;
        }

        @Override
        public void visitLdcInsn(Object value)
        {
            if ("OpenForm".equals(value)) //$NON-NLS-1$
                sawOpenFormLdc = true;
            super.visitLdcInsn(value);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
            boolean isInterface)
        {
            // Стек уже содержит scope и QualifiedName. Добавляем контекст вызова,
            // чтобы общий поиск разрешал основную форму в том же проекте.
            if (opcode == Opcodes.INVOKEINTERFACE
                && "org/eclipse/xtext/scoping/IScope".equals(owner) //$NON-NLS-1$
                && "getSingleElement".equals(name) //$NON-NLS-1$
                && "(Lorg/eclipse/xtext/naming/QualifiedName;)Lorg/eclipse/xtext/resource/IEObjectDescription;" //$NON-NLS-1$
                    .equals(descriptor))
            {
                super.visitVarInsn(Opcodes.ALOAD, 1);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "findForm", //$NON-NLS-1$
                    "(Lorg/eclipse/xtext/scoping/IScope;Lorg/eclipse/xtext/naming/QualifiedName;Lcom/_1c/g5/v8/dt/bsl/model/Invocation;)Lorg/eclipse/xtext/resource/IEObjectDescription;", false); //$NON-NLS-1$
                touched.set(true);
                return;
            }
            if (sawOpenFormLdc
                && opcode == Opcodes.INVOKEVIRTUAL
                && "equalsIgnoreCase".equals(name)) //$NON-NLS-1$
            {
                afterOpenFormEquals = true;
                sawOpenFormLdc = false;
            }
            if (!gatePatched
                && continueAfterOpenFormCheck != null
                && opcode == Opcodes.INVOKESTATIC
                && "java/util/Collections".equals(owner) //$NON-NLS-1$
                && "emptyList".equals(name)) //$NON-NLS-1$
            {
                // aload_1 (Invocation) уже не на стеке — заново:
                visitVarInsn(Opcodes.ALOAD, 1);
                visitMethodInsn(Opcodes.INVOKEINTERFACE,
                    "com/_1c/g5/v8/dt/bsl/model/Invocation", //$NON-NLS-1$
                    "getMethodAccess", //$NON-NLS-1$
                    "()Lcom/_1c/g5/v8/dt/bsl/model/FeatureAccess;", //$NON-NLS-1$
                    true);
                visitMethodInsn(Opcodes.INVOKEINTERFACE,
                    "com/_1c/g5/v8/dt/bsl/model/FeatureAccess", //$NON-NLS-1$
                    "getName", //$NON-NLS-1$
                    "()Ljava/lang/String;", //$NON-NLS-1$
                    true);
                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                    "isStaticGetFormMethod", IS_GET_FORM_DESC, false); //$NON-NLS-1$
                visitJumpInsn(Opcodes.IFNE, continueAfterOpenFormCheck);
                gatePatched = true;
                touched.set(true);
            }
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }

        @Override
        public void visitJumpInsn(int opcode, Label label)
        {
            if (afterOpenFormEquals && opcode == Opcodes.IFNE)
            {
                continueAfterOpenFormCheck = label;
                afterOpenFormEquals = false;
            }
            super.visitJumpInsn(opcode, label);
        }
    }

    private static final class FormTypesWeavingHook implements WeavingHook
    {
        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING)
                return;
            String className = wovenClass.getClassName();
            try
            {
                byte[] transformed = null;
                if (TARGET_GET_OR_OPEN.equals(className))
                    transformed = transformGetOrOpenForm(wovenClass.getBytes());
                else if (TARGET_TYPE_SYSTEM_UTIL.equals(className))
                    transformed = transformTypeSystemUtil(wovenClass.getBytes());
                if (transformed != null)
                {
                    wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                    wovenClass.setBytes(transformed);
                }
            }
            catch (Throwable ignored)
            {
            }
        }
    }
}
