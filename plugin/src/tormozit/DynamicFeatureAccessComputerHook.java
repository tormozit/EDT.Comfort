package tormozit;

import java.io.IOException;
import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IStartup;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.validation.RangeBasedDiagnostic;
import org.eclipse.xtext.validation.ValidationMessageAcceptor;
import org.eclipse.xtext.util.Pair;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.DirectLocation;
import com.e1c.g5.v8.dt.check.ICheckResultAcceptor;
import com._1c.g5.v8.dt.bsl.model.IfPreprocessor;
import com._1c.g5.v8.dt.bsl.model.PreprocessorConditional;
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

import com._1c.g5.v8.bm.common.check.BmAssertionException;
import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.bsl.model.BslContextDef;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslIndexPackage;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleContextDefIndex;
import com._1c.g5.v8.dt.bsl.validation.IBslDeepAnalisysService;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.PropertyType;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.NamingCollectionServiceProvider;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaDataSetField;
import com._1c.g5.v8.dt.form.model.DataPathReferredObject;
import com._1c.g5.v8.dt.form.model.DynamicListExtInfo;
import com._1c.g5.v8.dt.form.model.DynamicListKeyType;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.Table;
import com._1c.g5.v8.dt.metadata.dbview.DbViewTableDef;
import com._1c.g5.v8.dt.metadata.mdclass.AccountingRegister;
import com._1c.g5.v8.dt.metadata.mdclass.AccumulationRegister;
import com._1c.g5.v8.dt.metadata.mdclass.CalculationRegister;
import com._1c.g5.v8.dt.metadata.mdclass.InformationRegister;
import com._1c.g5.v8.dt.metadata.mdtype.BasicRegisterTypes;
import com._1c.g5.v8.dt.metadata.mdtype.MdRecordKeyType;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.ITypeNameMapping;
import com._1c.g5.v8.dt.mcore.RefContextDelegatingContextDef;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPage;
import com._1c.g5.v8.dt.platform.doc.PlatformDocProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeId;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeShortId;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.v8.dt.mcore.Method;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.ChartOfCharacteristicTypes;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.DefinedType;
import com.e1c.g5.dt.core.api.naming.INamingService;

/**
 * Доработки {@code DynamicFeatureAccessComputer} — вычислителя членов выражения «через точку».
 *
 * <p>Методы значения определяемого типа и характеристики (1C-Company/1c-edt-issues#2402). Методы
 * {@link TypeSet} ищет {@code DynamicFeatureAccessComputer$TypeSetMethodProvider.get(имя)}: сначала в
 * {@code getBaseTypes()} — у набора определяемого типа он пуст, — потом в {@code types(context)}, но
 * там берёт только {@code BslContextDefMethod} (методы модулей) и отбрасывает платформенные
 * ({@code Пустая()}, {@code УникальныйИдентификатор()}). Свойства EDT ищет через {@code types(context)}
 * без такого отбора, поэтому с ними всё работает. Итог для методов — ложная проблема «Свойство (метод)
 * объекта не обнаружено» и «Ничего не найдено» в подсказке при наведении.
 *
 * <p>Если провайдер ничего не нашёл, а набор принадлежит определяемому типу или плану видов
 * характеристик, методы с этим именем
 * добираются из всех типов {@code types(context)}. Через этот провайдер идут и проверка модуля, и
 * подсказка, и переход к определению — правка одна на всех.
 *
 * <p>Обобщённый {@code Отбор}: BSL 28.0.1.v202605050943 создаёт свойство именованной коллекции
 * с типом {@code FilterItem}, но без {@code DerivedProperty.source}. Валидатор
 * {@code isUnknownDFAPart} считает его неизвестным и через {@code unknownLeftPart} сообщает
 * ложную ошибку в цепочке. Источник связываем с платформенным шаблоном {@code FilterElementName}.
 * Копии Filter конкретных регистров находятся в модели метаданных; их проверка имён остаётся
 * штатной. Это вплетение ставит
 * ранний бандл {@code tormozit.comfort.early}, до загрузки вычислителя BSL.
 *
 * <p>Члены после закрытых коллекций метаданных проверяет динамическая проверка
 * («Свойство (метод) объекта не обнаружено»), но только там, где не работает статическая: обе
 * сообщают через один {@code unknownLeftPart}, и на слове после {@code Справочники.} было по две
 * пометки — {@code …-static-feature-access…} и {@code …-dynamic-feature-access…}. Разделение
 * делает {@link #dynamicAllowed}.
 *
 * <p>Строковая специализация {@code КлючИЗначение}: общий список свойств модели исключает
 * унаследованный произвольный ключ; собственный строковый ключ получает код документации
 * из базового свойства. Вплетение {@code ContextDefImpl.allProperties} ставит ранний бандл.
 *
 * <p>Окружение значений системных перечислений: в данных платформы у части значений оно уже окружения
 * самого перечисления (например, у {@code РежимРедактированияКолонки.Непосредственно} нет сервера), хотя в
 * справке доступность одна на всё перечисление. Проверка члена после точки сообщала ложное «Свойство (метод)
 * объекта не обнаружено [Сервер]». Окружение значения расширяется до окружения перечисления в
 * {@code EnvironmentalExtension.environments}, поэтому подсказки и переход к определению согласованы с
 * проверкой. Вплетение ставит ранний бандл {@code tormozit.comfort.early}.
 *
 * <p>Инструментирование через {@code WeavingHook}, как {@link OpenHelperAttributePropertiesHook}:
 * вызов через {@code System.getProperties}, без зависимости бандла BSL от Комфорта.
 */
public final class DynamicFeatureAccessComputerHook implements IStartup
{
    static final String PROP_TYPE_SET_METHODS = "tormozit.dynamicFeatureAccess.typeSetMethods"; //$NON-NLS-1$
    private static final String TARGET =
        "com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer$TypeSetMethodProvider"; //$NON-NLS-1$
    private static final String TARGET_INTERNAL = TARGET.replace('.', '/');
    private static final String GET_DESC = "(Ljava/lang/String;)Ljava/util/Collection;"; //$NON-NLS-1$
    private static final String PROP_PROPERTY_TRACE = "tormozit.dynamicFeatureAccess.propertyTrace"; //$NON-NLS-1$
    private static final String ANY_REF = "AnyRef"; //$NON-NLS-1$

    private static final AtomicBoolean weavingHookInstalled = new AtomicBoolean();
    private static volatile boolean woven;

    /** Регистрация {@link WeavingHook}; как можно раньше из {@code Activator.start}. */
    public static void installWeavingHook()
    {
        if (!weavingHookInstalled.compareAndSet(false, true))
            return;
        System.getProperties().put(PROP_TYPE_SET_METHODS,
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::typeSetMethods);
        System.getProperties().put(PROP_PROPERTY_TRACE,
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::traceProperty);
        System.getProperties().put("tormozit.platform.structureKey", //$NON-NLS-1$
            (Function<Object[], Object>) args -> AbstractTypeMembers.properties(StructureKeyDefinition.complete(args),
                args[1]));
        System.getProperties().put("tormozit.platform.contextMethods", //$NON-NLS-1$
            (Function<Object[], Object>) args -> AbstractTypeMembers.methods(args[0], args[1]));
        System.getProperties().put("tormozit.platform.environments", //$NON-NLS-1$
            (Function<Object[], Object>) MemberEnvironments::extend);
        System.getProperties().put("tormozit.dynamicFeatureAccess.allMembers", //$NON-NLS-1$
            (Function<Object[], Object>) args -> CurrentRowDefinition.members(AbstractTypeMembers.byOwner(
                SpecialMemberTemplates.withoutMetadataNameTemplate(
                    SpecialMemberTemplates.withoutGenericFormItems(args[0]))),
                args.length > 1 ? (Resource)args[1] : null));
        System.getProperties().put("tormozit.dynamicFeatureAccess.propertyPairs", //$NON-NLS-1$
            (Function<Object[], Object>) args -> CurrentRowDefinition.propertyPairs(args[0], (Resource)args[1],
                args.length > 2 && args[2] instanceof String propertyName ? propertyName : null));
        System.getProperties().put("tormozit.dynamicFeatureAccess.formItemTypes", //$NON-NLS-1$
            (Function<Object[], Object>) args -> AbstractTypeMembers.withNodeOwners(FormItemTypes.expand(args), args[1],
                null, false));
        System.getProperties().put("tormozit.dynamicFeatureAccess.methodTypes", //$NON-NLS-1$
            (Function<Object[], Object>) args -> AbstractTypeMembers.withNodeOwners(
                AbstractTypeMembers.withChildren(withPlatformAnyRef(FormItemTypes.expand(args), args[1]),
                    args[1], args[2]), args[1], args[2], true));
        System.getProperties().put("tormozit.dynamicFeatureAccess.propertyTypes", //$NON-NLS-1$
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::propertyOwners);
        System.getProperties().put("tormozit.dynamicFeatureAccess.partTypes", //$NON-NLS-1$
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::partTypes);
        System.getProperties().put("tormozit.dynamicFeatureAccess.cachedFeatures", //$NON-NLS-1$
            (Function<Object[], Object>) args -> Boolean.TRUE.equals(args[0])
                && cachedPropertiesAvailable((DynamicFeatureAccess)args[1]));
        System.getProperties().put("tormozit.dynamicFeatureAccess.lastObject", //$NON-NLS-1$
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::lastObject);
        System.getProperties().put("tormozit.bslValidator.checkLastMember",
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::checkLastMember);
        System.getProperties().put("tormozit.bslValidator.unknownMethodReceiverTypes", //$NON-NLS-1$
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::unknownMethodReceiverTypes);
        System.getProperties().put("tormozit.bslValidator.unknownMemberDescription", //$NON-NLS-1$
            (java.util.function.BiFunction<Object[], String, String>) DynamicFeatureAccessComputerHook::unknownMemberDescription);
        System.getProperties().put("tormozit.bslValidator.openType", //$NON-NLS-1$
            (Function<Object[], Object>) args -> AbstractTypeMembers.validatorOpenType(
                args[0], args[1], args[2], args[3], args[4], args.length > 5 ? args[5] : null));
        System.getProperties().put("tormozit.bslValidator.dynamicAllowed", //$NON-NLS-1$
            (Function<Object[], Object>) DynamicFeatureAccessComputerHook::dynamicAllowed);
        System.getProperties().put("tormozit.bslValidator.preprocessorPartError", //$NON-NLS-1$
            (Function<Object, Object>) DynamicFeatureAccessComputerHook::preprocessorPartError);
        System.getProperties().put("tormozit.legacyCheck.rangeIssue", //$NON-NLS-1$
            (java.util.function.BiPredicate<Object, Object>) DynamicFeatureAccessComputerHook::preprocessorPartIssue);
        System.getProperties().put("tormozit.dynamicFeatureAccess.namingCollections", //$NON-NLS-1$
            (Function<Object[], Object>) SpecialMemberTemplates::namingCollections);
        Bundle bundle = FrameworkUtil.getBundle(DynamicFeatureAccessComputerHook.class);
        BundleContext context = bundle != null ? bundle.getBundleContext() : null;
        if (context != null)
            context.registerService(WeavingHook.class, new ProviderWeavingHook(), null);
    }


    /**
     * Ошибка проверки {@code bsl-legacy-check-if-preprocessor-part-environments} — на открывающей инструкции ветки
     * ({@code #Если … Тогда}, {@code #ИначеЕсли … Тогда}, {@code #Иначе}), а не на её теле. Аргумент —
     * {@code List.of(List.of(сообщение, объект, свойство, код, данные), приёмник)} из вплетения раннего бандла.
     */
    private static Object preprocessorPartError(Object payload)
    {
        java.util.List<?> call = (java.util.List<?>)payload;
        java.util.List<?> args = (java.util.List<?>)call.get(0);
        ValidationMessageAcceptor acceptor = (ValidationMessageAcceptor)call.get(1);
        String message = (String)args.get(0);
        EObject object = (EObject)args.get(1);
        EStructuralFeature feature = (EStructuralFeature)args.get(2);
        String code = (String)args.get(3);
        String[] data = (String[])args.get(4);
        int[] region = object instanceof PreprocessorConditional conditional ? openingDirectiveRegion(conditional) : null;
        if (region != null)
            acceptor.acceptError(message, object, region[0], region[1], code, data);
        else
            acceptor.acceptError(message, object, feature, ValidationMessageAcceptor.INSIGNIFICANT_INDEX, code, data);
        return null;
    }

    /**
     * Диагностика проверки ветки препроцессора с текстовым диапазоном → замечание {@link BslDirectLocationIssue}:
     * штатный {@code LegacyCheckAdapter} диапазон отбрасывает и ставит замечание на весь объект.
     *
     * @return {@code true} — замечание добавлено, штатная обработка не нужна
     */
    private static boolean preprocessorPartIssue(Object acceptor, Object diagnostic)
    {
        if (!(diagnostic instanceof RangeBasedDiagnostic range) || !(acceptor instanceof ICheckResultAcceptor results))
            return false;
        String code = range.getIssueCode();
        if (!"code-never-compiled".equals(code) && !"unreachable-code".equals(code)) //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        EObject source = range.getSourceEObject();
        if (source == null)
            return false;
        ICompositeNode root = NodeModelUtils.getNode(EcoreUtil.getRootContainer(source));
        Integer line = root != null
            ? Integer.valueOf(NodeModelUtils.getLineAndColumn(root, range.getOffset()).getLine()) : null;
        DirectLocation location = new DirectLocation(Integer.valueOf(range.getOffset()),
            Integer.valueOf(range.getLength()), line, source);
        results.addIssue(source, new BslDirectLocationIssue(range.getMessage(), location, range.getIssueData()));
        return true;
    }

    /**
     * Диапазон открывающей инструкции: от её первого токена ({@code #Если} — у директивы, {@code #ИначеЕсли} и
     * {@code #Иначе} — у самой ветки) до последнего значимого токена перед телом ветки.
     *
     * @return {смещение, длина} либо {@code null}
     */
    private static int[] openingDirectiveRegion(PreprocessorConditional conditional)
    {
        ICompositeNode node = NodeModelUtils.getNode(conditional);
        if (node == null)
            return null;
        ICompositeNode startNode = node;
        if (conditional.eContainer() instanceof IfPreprocessor directive && directive.getIfPart() == conditional)
            startNode = NodeModelUtils.getNode(directive);
        if (startNode == null)
            return null;
        ICompositeNode itemNode = conditional.getItem() != null ? NodeModelUtils.getNode(conditional.getItem()) : null;
        int itemStart = itemNode != null ? itemNode.getTotalOffset() : Integer.MAX_VALUE;
        int start = -1;
        int end = -1;
        for (ILeafNode leaf : startNode.getLeafNodes())
        {
            if (leaf.isHidden() || leaf.getTotalLength() == 0)
                continue;
            if (leaf.getTotalOffset() >= itemStart)
                break;
            if (start < 0)
                start = leaf.getTotalOffset();
            end = leaf.getTotalEndOffset();
        }
        return start >= 0 && end > start ? new int[] { start, end - start } : null;
    }

    /** Типы-менеджеры метаданных: именованные члены такого типа EDT получает из произведённых типов. */
    private static final java.util.Set<String> METADATA_MANAGERS = java.util.Set.of(
        "CatalogsManager", "DocumentsManager", "ChartsOfCharacteristicTypesManager",
        "ChartsOfCalculationTypesManager", "ExchangePlansManager", "EnumsManager",
        "InformationRegistersManager", "AccumulationRegistersManager", "ConstantsManager", "SequencesManager",
        "DocumentJournalsManager", "ReportsManager", "DataProcessorsManager", "TasksManager",
        "FilterCriteriaManager", "SettingsStoragesManager", "BusinessProcessesManager", "WSReferencesManager",
        "CalculationRegistersManager", "ChartsOfAccountsManager", "ExternalDataSourcesManager",
        "IntegrationServicesManager", "AccountingRegistersManager");
    /** Те же имена в нижнем регистре — сверка с именами типов модели без учёта регистра. */
    private static final java.util.Set<String> METADATA_MANAGERS_LOWER = METADATA_MANAGERS.stream()
        .map(name -> name.toLowerCase(java.util.Locale.ROOT))
        .collect(java.util.stream.Collectors.toUnmodifiableSet());

    /**
     * Разрешение динамической проверке рассмотреть цепочку: {@code {обращение, окружения, значение}} из
     * {@code BslJavaValidator.checkDynamicFeatureAccessForUnknownLeftPart}. Наружу — только {@link Boolean}:
     * в байткоде после вызова стоит {@code CHECKCAST Boolean}. {@code false} — цепочку уже проверяет
     * статическая проверка ({@link #staticallyChecked}), иначе обе сообщали бы об одном слове через
     * {@code unknownLeftPart}.
     */
    private static Object dynamicAllowed(Object[] args)
    {
        Object value = args[2];
        boolean enabled = value instanceof Boolean flag ? flag : Integer.valueOf(1).equals(value);
        try
        {
            if (args[0] instanceof DynamicFeatureAccess feature
                && args[1] instanceof Environments environments)
            {
                TypesComputer types = typesComputer(feature);
                if (StandardAttributeCollections.missingInChain(feature, environments, types) != null)
                    return Boolean.TRUE;
                if (enabled && types != null && staticallyChecked(feature, environments, types)
                    && staticCoversFeature(feature, environments, types))
                    return Boolean.FALSE;
            }
        }
        catch (RuntimeException exception)
        {
            // Остаётся штатное поведение проверки.
        }
        return Boolean.valueOf(enabled);
    }

    private static final ThreadLocal<Boolean> COVER_BUSY = new ThreadLocal<>();

    /**
     * Статическая проверка идёт от корня, пока тип может иметь свои члены, и останавливается на вызове:
     * член сразу после него ({@code ПолучитьМакет().Параметры}, {@code Выгрузить().Колонки}) она не смотрит.
     * Таблица значений и её коллекция колонок тоже остаются динамической проверке.
     */
    private static boolean staticCoversFeature(DynamicFeatureAccess feature, Environments environments,
        TypesComputer computer)
    {
        EObject source = feature.getSource();
        if (source == null || Boolean.TRUE.equals(COVER_BUSY.get()))
            return true;
        if (source instanceof Invocation)
            return false;
        COVER_BUSY.set(Boolean.TRUE);
        try
        {
            java.util.List<TypeItem> types = computer.computeTypes(source, environments);
            if (types == null || types.isEmpty() || canHaveUserMethodOrProperty(types))
                return true;
            for (TypeItem item : types)
            {
                String name = McoreUtil.getTypeName(item);
                if (name != null && (name.startsWith("ValueTable") || name.startsWith("ValueTree")) //$NON-NLS-1$ //$NON-NLS-2$
                    || BslLiteralValues.isColumnRowName(name))
                    return false;
            }
            return true;
        }
        catch (RuntimeException exception)
        {
            return true;
        }
        finally
        {
            COVER_BUSY.remove();
        }
    }

    /** Имя с точкой или тип-менеджер: у него EDT ищет члены пользователя. */
    private static boolean canHaveUserMethodOrProperty(java.util.List<TypeItem> types)
    {
        for (TypeItem type : types)
        {
            if (type instanceof TypeSet)
                return true;
            String name = McoreUtil.getTypeName(type);
            if (name != null && (name.indexOf('.') >= 0
                || METADATA_MANAGERS_LOWER.contains(name.toLowerCase(java.util.Locale.ROOT))))
                return true;
        }
        return false;
    }

    /** После замены свойства в BM возвращаем EDT в штатную ветку разрешения члена. */
    private static boolean cachedPropertiesAvailable(DynamicFeatureAccess access)
    {
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (!(entry.getFeature() instanceof Property property) || !(property instanceof IBmObject)
                || property.eIsProxy())
                continue;
            try
            {
                property.getTypeContainer();
            }
            catch (IllegalStateException error)
            {
                if (!"Object is removed".equals(error.getMessage())) //$NON-NLS-1$
                    throw error;
                Resource resource = access.eResource();
                Global.tempLog("bsl-removed-cached-property", "relink module=" //$NON-NLS-1$ //$NON-NLS-2$
                    + (resource != null ? resource.getURI() : null) + " member=" + access.getName() //$NON-NLS-1$
                    + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$
                BslEditorHoverHook.recoverStaleDocumentation(resource, error);
                return false;
            }
        }
        return true;
    }

    private static Object lastObject(Object[] args)
    {
        var access = (DynamicFeatureAccess)args[1];
        var environments = (Environments)args[2];
        boolean trace = InsertLookupTrace.matches(access);
        String stock = trace ? InsertLookupTrace.entries(args[0]) : null;
        Object result = currentEditorExports(
            BslStructureInsertCommentTypes.preferDocumentedReturnFields(resolveNarrowedProperty(
                dropClosedCollectionSynthetic(BslStructureInsertCommentTypes.widenResolvedColumn(args), args), args),
                access), access, environments);
        if (trace)
            InsertLookupTrace.log(access, "lookup environments=" + environments + " edtEntries=" + stock
                + " finalEntries=" + InsertLookupTrace.entries(result));
        return result;
    }

    /** Оставляет свойства типов, допустимых после сужения получателя по условию. */
    private static Object currentEditorExports(Object result, DynamicFeatureAccess access, Environments environments)
    {
        if (!(result instanceof List<?> entries) || !isMethodAccess(access)
            || !BslXtextDocumentHook.isCurrentEditorValidation(access.eResource()))
            return result;
        List<Object> remaining = null;
        for (int i = 0; i < entries.size(); i++)
        {
            Object value = entries.get(i);
            if (value instanceof FeatureEntry entry && entry.getFeature() instanceof BslContextDefMethod exported
                && BslDocCommentComputedTypes.removedFromEditorExports(exported.getSourceUri(), access.eResource()))
            {
                if (remaining == null)
                    remaining = new ArrayList<>(entries.subList(0, i));
            }
            else if (remaining != null)
                remaining.add(value);
        }
        List<?> visible = remaining == null ? entries : remaining;
        if (!visible.isEmpty())
            return visible;
        var current = new ArrayList<FeatureEntry>();
        for (var export : BslDocCommentComputedTypes.qualifiedEditorExports(access))
        {
            Environments available = export.environments().intersect(environments);
            if (available.isEmpty() && export.serverCall() && Environments.ALL_CLIENTS.containsAll(environments))
                available = environments;
            if (!available.isEmpty())
                current.add(draftExportEntry(access, export, available));
        }
        return current.isEmpty() ? visible : current;
    }

    private static FeatureEntry draftExportEntry(DynamicFeatureAccess access,
        BslDocCommentComputedTypes.DraftExport export, Environments available)
    {
        // Штатный DynamicFeatureAccessComputer создаёт такую же запись вызова с диапазоном параметров и URI источника.
        var method = com._1c.g5.v8.dt.bsl.model.BslContextDefFactory.eINSTANCE.createBslContextDefMockMethod();
        method.setContext(access);
        method.setSourceUri(export.source());
        method.setName(export.name());
        method.setNameRu(export.name());
        method.setEnvironments(new Environments(export.environments().toArray()));
        method.setRetVal(export.function());
        method.setServerCall(export.serverCall());
        method.setDeprecated(export.deprecated());
        var parameters = McoreFactory.eINSTANCE.createParamSet();
        parameters.setMinParams(export.minParameters());
        parameters.setMaxParams(export.maxParameters());
        for (boolean out : export.outParameters())
        {
            var parameter = McoreFactory.eINSTANCE.createParameter();
            parameter.setName("Param" + (parameters.getParams().size() + 1)); //$NON-NLS-1$
            parameter.setNameRu(parameter.getName());
            parameter.setOut(out);
            parameters.getParams().add(parameter);
        }
        method.getParamSet().add(parameters);
        var entry = BslFactory.eINSTANCE.createFeatureEntry();
        entry.setFeature(method);
        entry.setEnvironments(available);
        Global.tempLog("bsl-draft-export-validation", "use qualified caller=" + access.eResource().getURI()
            + " target=" + export.source() + " environments=" + available);
        return entry;
    }

    private static Object resolveNarrowedProperty(Object entries, Object[] args)
    {
        if (!(entries instanceof List<?> found)
            || !(args[1] instanceof DynamicFeatureAccess access) || access.getSource() == null
            || access.getName() == null || access.getName().isBlank() || isMethodAccess(access))
            return entries;

        Expression receiver = access.getSource();
        if (!(receiver instanceof StaticFeatureAccess) && !found.isEmpty())
            return entries;
        List<TypeItem> owners = new ArrayList<>();
        for (Object item : found)
        {
            Type owner = propertyOwner(item);
            if (owner != null && !owners.contains(owner))
                owners.add(owner);
        }
        if (found.isEmpty())
            owners.addAll(receiver.getTypes());
        List<TypeItem> narrowed = receiver instanceof StaticFeatureAccess variable
            ? BslStructureInsertCommentTypes.narrowPropertyOwners(owners, variable) : owners;
        if (narrowed.isEmpty() || narrowed == owners && !found.isEmpty())
            return entries;

        // Поиск EDT уже учитывал расширения вида. После сужения нужны те же владельцы свойств.
        List<TypeItem> expanded = FormItemTypes.expand(narrowed);
        List<URI> additionalOwners = expanded.subList(narrowed.size(), expanded.size()).stream()
            .map(type -> EcoreUtil.getURI(type).trimFragment()).toList();
        List<Object> kept = new ArrayList<>(found);
        kept.removeIf(item -> {
            Type owner = propertyOwner(item);
            return owner != null && !additionalOwners.contains(EcoreUtil.getURI(owner).trimFragment())
                && narrowed.stream().noneMatch(type -> canInheritProperty(type, owner));
        });
        int removed = found.size() - kept.size();
        Type templateOwner = narrowed.size() == 1 && narrowed.get(0) instanceof Type owner
            && !owner.eIsProxy() && owner.getContextDef() != null ? owner : null;
        Resource accessResource = access.eResource();
        if (kept.isEmpty() && (!additionalOwners.isEmpty() || templateOwner != null))
        {
            Environments environments = args.length > 2 && args[2] instanceof Environments actual
                ? actual : BslLiteralValues.memberValidationEnvironments(access);
            if (!additionalOwners.isEmpty() && accessResource instanceof XtextResource resource
                && resource.getResourceServiceProvider() != null)
            {
                var members = resource.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
                if (members != null)
                    kept.addAll(members.getObjectFromContextDefOfTypes(expanded, environments, access.getName(),
                        false, resource, org.eclipse.xtext.util.CancelIndicator.NullImpl));
            }
            if (kept.isEmpty() && templateOwner != null)
            {
                FeatureEntry fallback = resolvePropertyTemplate(access, templateOwner, environments);
                if (fallback != null)
                    kept.add(fallback);
            }
        }
        return removed == 0 && kept.size() == found.size() ? entries : kept;
    }

    /** Имя из кода относится к единственному шаблону, если конкретного свойства в контексте нет. */
    private static FeatureEntry resolvePropertyTemplate(DynamicFeatureAccess access, Type owner, Environments environments)
    {
        Property template = null;
        boolean ambiguous = false;
        for (Property property : owner.getContextDef().allProperties())
        {
            if (property.eIsProxy())
                continue;
            Environments available = environments.intersect(property.environments());
            if (available.isEmpty())
                continue;
            if (BslLiteralValues.isPropertyNameTemplate(property))
            {
                ambiguous |= template != null && template != property;
                template = property;
            }
            else if (access.getName().equalsIgnoreCase(property.getName())
                || access.getName().equalsIgnoreCase(property.getNameRu()))
                return propertyEntry(property, available);
        }
        boolean useTemplate = template != null && !ambiguous && hasIncompletePropertyComposition(owner, access);
        if ("Structure".equals(McoreUtil.getTypeName(owner))) //$NON-NLS-1$
        {
            if (useTemplate)
            {
                // Шаблон платформы доступен только для чтения. Ключ изменяемой структуры доступен и для записи.
                // Синтетическая запись без источника не подтверждает наличие ключа в строгом составе.
                DerivedProperty key = McoreFactory.eINSTANCE.createDerivedProperty();
                Environments available = environments.intersect(template.environments());
                key.setName(access.getName());
                key.setNameRu(access.getName());
                key.setReadable(template.isReadable());
                key.setWritable(true);
                key.setEnvironments(available);
                var values = McoreFactory.eINSTANCE.createTypeContainerRef();
                values.getTypes().addAll(template.getTypes());
                key.setTypeContainer(values);
                return propertyEntry(key, available);
            }
        }
        return useTemplate ? propertyEntry(template, environments.intersect(template.environments())) : null;
    }

    private static FeatureEntry propertyEntry(Property property, Environments environments)
    {
        FeatureEntry entry = BslFactory.eINSTANCE.createFeatureEntry();
        entry.setFeature(property);
        entry.setEnvironments(environments);
        return entry;
    }

    private static Type propertyOwner(Object item)
    {
        if (!(item instanceof FeatureEntry entry) || !(entry.getFeature() instanceof Property property))
            return null;
        Type owner = EcoreUtil2.getContainerOfType(property, Type.class);
        if (owner == null && property instanceof DerivedProperty derived && derived.getSource() instanceof Property source)
            owner = EcoreUtil2.getContainerOfType(source, Type.class);
        return owner == null || owner.getName() == null || owner.getName().isBlank() ? null : owner;
    }

    private static boolean canInheritProperty(TypeItem type, Type owner)
    {
        String ownerName = McoreUtil.getTypeName(owner);
        for (int depth = 0; type != null && depth < 32; depth++)
        {
            if (type == owner || ownerName != null && ownerName.equals(McoreUtil.getTypeName(type)) || type.eIsProxy())
                return true;
            if (!(type instanceof Type concrete))
                return true;
            type = concrete.getParentType();
        }
        return type != null;
    }

    private static Object dropClosedCollectionSynthetic(Object entries, Object[] args)
    {
        if (!(entries instanceof java.util.List<?> found) || found.isEmpty()
            || args == null || args.length < 2 || !(args[1] instanceof DynamicFeatureAccess access)
            || Boolean.TRUE.equals(COVER_BUSY.get()))
            return entries;
        boolean synthetic = false;
        for (Object item : found)
        {
            if (item instanceof FeatureEntry entry && entry.getFeature() instanceof DerivedProperty property
                && property.eContainer() == null)
            {
                synthetic = true;
                break;
            }
        }
        if (!synthetic || !closedColumnCollection(access))
            return entries;
        java.util.List<Object> kept = new java.util.ArrayList<>();
        for (Object item : found)
        {
            if (item instanceof FeatureEntry entry && entry.getFeature() instanceof DerivedProperty property
                && property.eContainer() == null)
                continue;
            kept.add(item);
        }
        return kept;
    }

    /** Коллекция колонок с полным составом: неизвестное имя — ошибка. Шаблон «ИмяКолонки» не решает. */
    private static boolean closedColumnCollection(DynamicFeatureAccess access)
    {
        TypesComputer computer = typesComputer(access);
        EObject source = access.getSource();
        if (computer == null || !(source instanceof com._1c.g5.v8.dt.bsl.model.Expression expression))
            return false;
        COVER_BUSY.set(Boolean.TRUE);
        try
        {
            boolean collection = false;
            for (TypeItem item : computer.computeTypes(source, Environments.ALL))
            {
                String name = McoreUtil.getTypeName(item);
                if (isColumnCollectionName(name))
                    collection = true;
            }
            return collection && BslLiteralValues.columnSetComplete(expression);
        }
        catch (RuntimeException exception)
        {
            return false;
        }
        finally
        {
            COVER_BUSY.remove();
        }
    }

    private static boolean isColumnCollectionName(String name)
    {
        return "ValueTableColumnCollection".equals(name) || "ValueTreeColumnCollection".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** У строк и коллекций колонок убираем из списка платформенные шаблоны имён. */
    private static Object withoutColumnTemplates(Object result)
    {
        if (!(result instanceof java.util.Collection<?> triples))
            return result;
        java.util.List<Object> output = new java.util.ArrayList<>();
        boolean changed = false;
        for (Object raw : triples)
        {
            if (!(raw instanceof org.eclipse.xtext.util.Triple<?, ?, ?> triple)
                || !(triple.getThird() instanceof Type owner)
                || !(triple.getSecond() instanceof java.util.Collection<?> existing))
            {
                output.add(raw);
                continue;
            }
            String typeName = McoreUtil.getTypeName(owner);
            if (!"ValueTableRow".equals(typeName) && !"ValueTreeRow".equals(typeName) //$NON-NLS-1$ //$NON-NLS-2$
                && !"ValueTableColumnCollection".equals(typeName) && !"ValueTreeColumnCollection".equals(typeName)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                output.add(raw);
                continue;
            }
            java.util.List<Object> kept = new java.util.ArrayList<>();
            boolean stripped = false;
            for (Object item : existing)
            {
                if (item instanceof Property property && BslLiteralValues.isPropertyNameTemplate(property))
                {
                    stripped = true;
                    continue;
                }
                kept.add(item);
            }
            if (!stripped)
            {
                output.add(raw);
                continue;
            }
            changed = true;
            output.add(org.eclipse.xtext.util.Tuples.create(triple.getFirst(), kept, owner));
        }
        return changed ? output : result;
    }

    /**
     * Тип части цепочки при её разборе: {@code {типы, части, индекс}} из {@code getTypesForPartByIndex}. Штатный
     * разбор считает тип найденного члена, а не обращения в тексте, поэтому сужение условием
     * {@code Если ТипЗнч(А.Б) = Тип("Х") Тогда} (#1000) применяется здесь отдельно. Без этого проверка члена после
     * точки не находила {@code А.Б.Член()}, а {@code unknownLeftPart} видел суженный тип и сообщал об ошибке.
     * Член после вызова ({@code Выгрузить(...).Строки}) берётся из типа вызова в плане, а не из всех
     * возвратов сигнатуры метода.
     */
    @SuppressWarnings("unchecked")
    private static Object partTypes(Object[] args)
    {
        Object result = args[0];
        try
        {
            if (result instanceof java.util.List<?> types && args[1] instanceof java.util.List<?> parts
                && args[2] instanceof Integer index && index >= 0 && index < parts.size()
                && parts.get(index) instanceof DynamicFeatureAccess access)
            {
                boolean traceRows = access.getSource() instanceof StaticFeatureAccess source
                    && "МетаданныеОписание".equalsIgnoreCase(source.getName())
                    && ManagerRowsTrace.matches(access.eResource(), access.getName());
                if (traceRows)
                    ManagerRowsTrace.part("rows stock result", access, types);
                java.util.List<TypeItem> signature = (java.util.List<TypeItem>)types;
                if (access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                {
                    java.util.List<TypeItem> narrowed = BslQueryResultTypes.typesOf(invocation);
                    if (!narrowed.isEmpty())
                        signature = narrowed;
                }
                else if (access.getSource() instanceof Invocation source)
                {
                    java.util.List<TypeItem> member = BslQueryResultTypes.memberTypes(source, access.getName());
                    if (!member.isEmpty())
                        signature = member;
                }
                signature = BslQueryResultTypes.narrowIteration(signature, access);
                var computed = BslStructureInsertCommentTypes.arrayExpressionTypes(signature, access, null);
                computed = StandardAttributeCollections.expand(computed, access);
                if ("Columns".equalsIgnoreCase(access.getName()) || "Колонки".equalsIgnoreCase(access.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    // Коллекция с полями запроса вместо платформенной того же вида.
                    TypeItem synthesizedColumns = BslQueryResultTypes.synthesizedColumnsType(access);
                    java.util.List<TypeItem> comfort = new java.util.ArrayList<>(computed);
                    if (synthesizedColumns != null)
                        comfort.add(synthesizedColumns);
                    String synthesizedName = synthesizedColumns == null ? null
                        : com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(synthesizedColumns);
                    comfort.removeIf(item ->
                    {
                        if (item == synthesizedColumns)
                            return false;
                        String n = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
                        if (n == null || synthesizedName == null)
                            return false;
                        if (synthesizedName.equalsIgnoreCase(n))
                            return true;
                        return "ValueTableColumnCollection".equalsIgnoreCase(synthesizedName) //$NON-NLS-1$
                            && "ValueTreeColumnCollection".equalsIgnoreCase(n) //$NON-NLS-1$
                            || "ValueTreeColumnCollection".equalsIgnoreCase(synthesizedName) //$NON-NLS-1$
                            && "ValueTableColumnCollection".equalsIgnoreCase(n); //$NON-NLS-1$
                    });
                    result = comfort;
                }
                else if (BslQueryResultTypes.returnsUnloadedRow(access.getName())
                    && access.eContainer() instanceof Invocation
                    && BslQueryResultTypes.hasUnloadedRow(computed))
                    result = BslQueryResultTypes.withRichRow(computed, access.getSource());
                else
                    result = computed;
                if (traceRows)
                    ManagerRowsTrace.part("rows result after hook", access, (List<?>)result);
            }
            else if (result instanceof java.util.List<?> types && args[1] instanceof java.util.List<?> parts
                && args[2] instanceof Integer index && index >= 0 && index < parts.size()
                && parts.get(index) instanceof com._1c.g5.v8.dt.bsl.model.IndexAccess indexAccess)
            {
                // Убрать платформенный ValueTable/ValueTableRow и заменить нашим синтезированным (как Новый ТаблицаЗначений).
                java.util.List<TypeItem> indexed = (java.util.List<TypeItem>)types;
                result = preferSynthesized(BslQueryResultTypes.hasUnloadedRow(indexed)
                    ? new java.util.ArrayList<>(BslQueryResultTypes.withRichRow(indexed, indexAccess.getSource()))
                    : new java.util.ArrayList<>(indexed));
            }
            if (result instanceof java.util.List<?> list)
                result = preferSynthesized(new java.util.ArrayList<>((java.util.List<TypeItem>)list));
            result = correctInformationRegisterKeyType(result, partName(args));
            result = withMergedColumnTypes(result, args);
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Остаётся штатный тип части.
        }
        if (args[1] instanceof List<?> parts && args[2] instanceof Integer index
            && index >= 0 && index < parts.size() - 1
            && parts.get(index + 1) instanceof DynamicFeatureAccess method
            && method.getSource() == parts.get(index) && InsertLookupTrace.matches(method))
            InsertLookupTrace.log(method, "lookupReceiver edtTypes=" + InsertLookupTrace.types(args[0])
                + " lookupTypes=" + InsertLookupTrace.types(result));
        return result;
    }

    private static Object propertyOwners(Object[] args)
    {
        Object owners = AbstractTypeMembers.withNodeOwners(
            AbstractTypeMembers.withPropertyOwners(FormItemTypes.expand(args), args[1], args[2]), args[1], args[2], false);
        if (args[1] instanceof Resource resource && args[2] instanceof String name
            && ManagerRowsTrace.matches(resource, name))
            ManagerRowsTrace.log(resource, "rows lookup name=" + name + " input=" + ManagerRowsTrace.identity(args[0])
                + " owners=" + ManagerRowsTrace.identity(owners));
        return owners;
    }

    /**
     * EDT сохраняет найденное свойство Строки в обращении до уточнения типа дерева.
     * Одноимённые коллекции разных вариантов дерева несут разные типы колонок.
     */
    static List<TypeItem> restoreValueTreeRowsTypes(List<TypeItem> types, DynamicFeatureAccess access,
        Environments environments)
    {
        String name = access.getName();
        if (environments == null || types == null || types.size() != 1
            || !"ValueTreeRowCollection".equals(McoreUtil.getTypeName(types.get(0))) //$NON-NLS-1$
            || !isRowsPropertyName(name)
            || !(access.getSource() instanceof StaticFeatureAccess source)
            || !(access.eResource() instanceof XtextResource resource))
            return types;

        var services = resource.getResourceServiceProvider();
        var computer = services.get(TypesComputer.class);
        var members = services.get(DynamicFeatureAccessComputer.class);
        List<TypeItem> owners = computer.computeTypes(source, environments).stream()
            .filter(type -> type instanceof Type && !type.eIsProxy() && "ValueTree".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
            .toList();
        List<TypeItem> restored = new ArrayList<>(types);
        if (owners.size() > 1)
            for (FeatureEntry entry : members.getObjectFromContextDefOfTypes(owners, environments, name,
                true, resource, Thread.currentThread()::isInterrupted))
                if (entry.getFeature() instanceof Property property)
                    for (TypeItem item : property.getTypes())
                        if ("ValueTreeRowCollection".equals(McoreUtil.getTypeName(item)) //$NON-NLS-1$
                            && restored.stream().noneMatch(existing -> existing == item))
                            restored.add(item);
        if ("МетаданныеОписание".equalsIgnoreCase(source.getName()) && ManagerRowsTrace.matches(resource, name))
            ManagerRowsTrace.log(resource, "rows restore env=" + environments + " owners=" + ManagerRowsTrace.identity(owners)
                + " cached=" + ManagerRowsTrace.identity(types) + " result=" + ManagerRowsTrace.identity(restored));
        return restored.size() == types.size() ? types : restored;
    }

    static boolean isRowsPropertyName(String name)
    {
        return "Строки".equalsIgnoreCase(name) || "Rows".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static final class ManagerRowsTrace
    {
        static boolean matches(Resource resource, String name)
        {
            return ("Строки".equalsIgnoreCase(name) || "Rows".equalsIgnoreCase(name))
                && resource != null && resource.getURI() != null
                && resource.getURI().toString().endsWith("/DataProcessors/ВыгрузкаЗагрузкаДанныхXML/ObjectModule.bsl");
        }

        static void part(String stage, DynamicFeatureAccess access, List<?> result)
        {
            var entries = access.getFeatureEntries().stream()
                .map(entry -> entry.getFeature() instanceof Property property
                    ? entry.getEnvironments() + ":" + identity(property.getTypes()) : String.valueOf(entry.getEnvironments()))
                .toList();
            log(access.eResource(), stage + " entries=" + entries + " types=" + identity(result));
        }

        static List<String> identity(Object value)
        {
            if (!(value instanceof Collection<?> values))
                return List.of();
            return values.stream().map(item -> (item instanceof TypeItem type ? McoreUtil.getTypeName(type) : "?")
                + "@" + System.identityHashCode(item) + (item instanceof EObject model && model.eIsProxy() ? "(proxy)" : ""))
                .toList();
        }

        static void log(Resource resource, String detail)
        {
            Global.tempLog("bsl-manager-assignment", "thread=" + Thread.currentThread().getName() + " resource="
                + System.identityHashCode(resource) + " " + detail);
        }
    }

    /**
     * К типам колонки, рождённой раньше {@code Добавить}, добавляется состав определяемого типа.
     * В свойство он не записывается, поэтому выше по тексту того метода его нет.
     */
    private static Object withMergedColumnTypes(Object result, Object[] args)
    {
        if (!(result instanceof java.util.List<?> list) || !(args[1] instanceof java.util.List<?> parts)
            || !(args[2] instanceof Integer index) || index < 0 || index >= parts.size()
            || !(parts.get(index) instanceof DynamicFeatureAccess access))
            return result;
        java.util.List<TypeItem> extra = BslStructureInsertCommentTypes.columnConstituents(access);
        if (extra.isEmpty())
            return result;
        java.util.List<TypeItem> merged = new java.util.ArrayList<>();
        for (Object item : list)
            if (item instanceof TypeItem type)
                merged.add(type);
        java.util.Set<String> present = new java.util.HashSet<>();
        for (TypeItem item : merged)
        {
            String name = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if (name != null)
                present.add(name);
        }
        for (TypeItem item : extra)
        {
            String name = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if (name != null && present.add(name))
                merged.add(item);
        }
        return merged;
    }

    /**
     * Тип «Ключ» и «ЗначениеКопирования» у формы объекта регистра сведений: штатный контекст кладёт
     * {@code InformationRegisterRecord}, а нужен ключ записи из того же {@code InformationRegisterTypes}.
     * У записи таблицы внешнего источника EDT уже берёт ключ записи для обоих параметров.
     *
     * @return тот же список, если замены не было
     */
    static Object correctInformationRegisterKeyType(Object result, String memberName)
    {
        if (!(result instanceof java.util.List<?> list) || !isRecordKeyParameter(memberName))
            return result;
        java.util.List<TypeItem> types = new java.util.ArrayList<>();
        TypeItem record = null;
        boolean keyPresent = false;
        for (Object item : list)
        {
            if (!(item instanceof TypeItem type))
                return result;
            types.add(type);
            if (record == null && isInformationRegisterRecord(type))
                record = type;
            else if (isInformationRegisterRecordKey(type))
                keyPresent = true;
        }
        if (record == null)
            return result;
        TypeItem keyType = keyPresent ? null : recordKeyTypeFromContainer(record);
        if (!keyPresent && keyType == null)
            return result;
        java.util.List<TypeItem> corrected = new java.util.ArrayList<>();
        boolean added = keyPresent;
        for (TypeItem type : types)
        {
            if (isInformationRegisterRecord(type))
                continue;
            if (isInformationRegisterRecordKey(type))
                added = true;
            corrected.add(type);
        }
        if (!added)
            corrected.add(keyType);
        return corrected;
    }

    /** Подсказка читает типы самого свойства: запись регистра в этом списке заменяется ключом записи. */
    static Property propertyWithRecordKey(Property property)
    {
        if (property == null)
            return null;
        Object types = property.getTypes();
        Object corrected = correctInformationRegisterKeyType(types, property.getName());
        if (corrected == types)
            corrected = correctInformationRegisterKeyType(types, property.getNameRu());
        if (corrected == types || corrected == property.getTypes())
            return property;
        Property copy = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createProperty();
        copy.setName(property.getName());
        copy.setNameRu(property.getNameRu());
        copy.setReadable(property.isReadable());
        copy.setWritable(property.isWritable());
        copy.setCode(property.getCode());
        var container = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createTypeContainerRef();
        if (corrected instanceof java.util.List<?> correctedTypes)
            for (Object item : correctedTypes)
                if (item instanceof TypeItem type)
                    container.getTypes().add(EcoreUtil.copy(type));
        copy.setTypeContainer(container);
        return copy;
    }

    private static String partName(Object[] args)
    {
        if (!(args[1] instanceof java.util.List<?> parts) || !(args[2] instanceof Integer index)
            || index < 0 || index >= parts.size())
            return null;
        Object part = parts.get(index);
        if (part instanceof DynamicFeatureAccess access)
            return access.getName();
        if (part instanceof StaticFeatureAccess access)
            return access.getName();
        return null;
    }

    private static boolean isRecordKeyParameter(String name)
    {
        return "Key".equalsIgnoreCase(name) || "Ключ".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "CopyingValue".equalsIgnoreCase(name) || "ЗначениеКопирования".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Категория {@code InformationRegisterRecord}, включая {@code InformationRegisterRecord.Имя}. */
    private static boolean isInformationRegisterRecord(TypeItem type)
    {
        String name = McoreUtil.getTypeName(type);
        if (name == null)
            return false;
        if (startsWithType(name, "InformationRegisterRecordKey") //$NON-NLS-1$
            || startsWithType(name, "InformationRegisterRecordSet") //$NON-NLS-1$
            || startsWithType(name, "InformationRegisterRecordManager")) //$NON-NLS-1$
            return false;
        return startsWithType(name, "InformationRegisterRecord"); //$NON-NLS-1$
    }

    private static boolean isInformationRegisterRecordKey(TypeItem type)
    {
        String name = McoreUtil.getTypeName(type);
        return startsWithType(name, "InformationRegisterRecordKey"); //$NON-NLS-1$
    }

    private static boolean startsWithType(String name, String category)
    {
        return name != null && (name.equalsIgnoreCase(category)
            || name.regionMatches(true, 0, category + ".", 0, category.length() + 1)); //$NON-NLS-1$
    }

    /** Ключ записи лежит рядом с типом записи в {@code InformationRegisterTypes}. */
    private static TypeItem recordKeyTypeFromContainer(TypeItem recordType)
    {
        EObject current = recordType;
        while (current != null)
        {
            if (current instanceof com._1c.g5.v8.dt.metadata.mdtype.InformationRegisterTypes registerTypes)
            {
                com._1c.g5.v8.dt.metadata.mdtype.MdRecordKeyType keyType = registerTypes.getRecordKeyType();
                return keyType == null ? null : keyType.getType();
            }
            current = current.eContainer();
        }
        return null;
    }

    private static int propCount(TypeItem item)
    {
        if (item instanceof Type type && !type.eIsProxy())
        {
            var context = type.getContextDef();
            return context == null ? 0 : context.getProperties().size();
        }
        return 0;
    }

    /**
     * Убрать платформенные `ValueTable`/`ValueTableColumnCollection`/`ValueTableRow`/`ValueTree*`,
     * если есть более богатый синтезированный тип с тем же именем; снять дубли.
     */
    private static java.util.List<TypeItem> preferSynthesized(java.util.List<TypeItem> types)
    {
        types = BslTemplateTypes.preferCompleteSpreadsheetCollections(types);
        if (types.size() < 2)
            return types;
        class TypeProperties
        {
            private final TypeItem item;
            private final String name;
            private int count = -1;

            TypeProperties(TypeItem item)
            {
                this.item = item;
                name = McoreUtil.getTypeName(item);
            }

            int count()
            {
                if (count < 0)
                    count = propCount(item);
                return count;
            }
        }
        class NamedTypes
        {
            private final TypeProperties first;
            private int max = -1;

            NamedTypes(TypeProperties first)
            {
                this.first = first;
            }

            void add(TypeProperties other)
            {
                int previous = max < 0 ? first.count() : max;
                max = Math.max(previous, other.count());
            }

            boolean retains(TypeProperties type)
            {
                if (max < 0 && first == type)
                    return true;
                return type.count() >= (max < 0 ? first.count() : max);
            }
        }
        var properties = new IdentityHashMap<TypeItem, TypeProperties>();
        var groups = new TreeMap<String, NamedTypes>(String.CASE_INSENSITIVE_ORDER);
        for (TypeItem item : types)
        {
            if (properties.containsKey(item))
                continue;
            var info = new TypeProperties(item);
            properties.put(item, info);
            if (info.name == null)
                continue;
            NamedTypes group = groups.get(info.name);
            if (group == null)
                groups.put(info.name, new NamedTypes(info));
            else
                group.add(info);
        }

        List<TypeItem> out = new ArrayList<>();
        for (TypeItem item : types)
        {
            TypeProperties info = properties.get(item);
            // null сравнивается с пустым именем только со стороны проверяемого типа.
            NamedTypes group = groups.get(java.util.Objects.toString(info.name, "")); //$NON-NLS-1$
            if (BslTemplateTypes.hasCompleteSpreadsheetCollection(item) || group == null || group.retains(info))
                out.add(item);
        }
        // ValueTree-альтернатива для Колонки/строки не нужна, когда есть ValueTable-версия
        boolean hasValueTable = out.stream().anyMatch(t ->
        {
            String n = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(t);
            return n != null && (n.startsWith("ValueTable") || "ValueTable".equalsIgnoreCase(n)); //$NON-NLS-1$
        });
        if (hasValueTable)
            out.removeIf(t ->
            {
                String n = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(t);
                return n != null && n.startsWith("ValueTree"); //$NON-NLS-1$
            });
        return new ArrayList<>(new LinkedHashSet<>(out));
    }

    private static java.util.List<String> describeMemberTypes(java.util.List<TypeItem> types)
    {
        return types.stream().map(item ->
        {
            String name = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if (item instanceof Type type && !type.eIsProxy() && type.getContextDef() != null)
                return name + "@" + Integer.toHexString(System.identityHashCode(type)) //$NON-NLS-1$
                    + type.getContextDef().getProperties().stream().map(Property::getName).toList();
            return name + "@" + Integer.toHexString(System.identityHashCode(item)); //$NON-NLS-1$
        }).toList();
    }

    /**
     * Итог {@code getLastObject} для {@code BslJavaValidator.checkDynamicFeatureAccessForUnknownLeftPart}:
     * член не найден, а состав свойств получателя известен, значит обращение ошибочно. Цепочку,
     * которую уже проверяет статическая проверка, не трогаем — см. {@link #staticallyChecked}.
     */
    private static Object checkLastMember(Object[] args)
    {
        try
        {
            var entries = (Collection<?>) args[0];
            var access = (DynamicFeatureAccess) args[1];
            var environments = (Environments) args[2];
            if (!(access.eResource() instanceof XtextResource resource) || resource.getResourceServiceProvider() == null)
                return args;

            var services = resource.getResourceServiceProvider();
            TypesComputer types = services.get(TypesComputer.class);
            DynamicFeatureAccessComputer members = services.get(DynamicFeatureAccessComputer.class);
            DynamicFeatureAccess missingAttribute = StandardAttributeCollections.missingInChain(access, environments, types);
            if (missingAttribute != null)
                return new Object[] {List.of(), missingAttribute};
            DynamicFeatureAccess missing = null;
            for (DynamicFeatureAccess part = access; part != null; part = precedingMember(part))
            {
                Collection<?> known = part == access ? entries : part.getFeatureEntries();
                if (part.getSource() == null || part.getName() == null || part.getName().isEmpty()
                    || isMethodAccess(part) || hasResolvedMember(known))
                    continue;
                var sourceTypes = types.computeTypes(part.getSource(), environments);
                boolean closed = !sourceTypes.isEmpty()
                    && sourceTypes.stream().allMatch(DynamicFeatureAccessComputerHook::isClosedPropertyOwner)
                    && !hasSeparatelyCheckedProperties(part, sourceTypes);
                if (!closed)
                    continue;
                if (part == access || !hasResolvedMember(members.getLastObject(part, environments, true)))
                    missing = part;
            }
            return missing == null ? args : new Object[] {java.util.List.of(), missing};
        }
        catch (RuntimeException failure)
        {
            throw failure;
        }
    }

    private static Object unknownMethodReceiverTypes(Object[] args)
    {
        Object original = args[0];
        if (!(args[1] instanceof DynamicFeatureAccess access) || !isMethodAccess(access)
            || !(args[2] instanceof DynamicFeatureAccess receiver) || access.getSource() != receiver
            || !(args[3] instanceof Environments environments) || !(original instanceof List<?> nativeTypes))
            return original;
        try
        {
            List<String> names = nativeTypes.stream()
                .map(type -> type instanceof TypeItem item ? McoreUtil.getTypeName(item) : null).toList();
            // При частичном разборе штатный расчёт может ещё не видеть тип динамического поля.
            boolean needsTypes = names.stream().allMatch(name -> name == null || "Undefined".equals(name)) //$NON-NLS-1$
                || names.contains("Arbitrary"); //$NON-NLS-1$
            List<TypeItem> refined = List.of();
            if (needsTypes)
                try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
                {
                    refined = BslStructureInsertCommentTypes.interactiveExpressionTypes(receiver, environments);
                }
            // Форматирование предупреждения по-прежнему проверяет полноту и наличие самого метода.
            Object result = refined.isEmpty() ? original : refined;
            if (InsertLookupTrace.matches(access))
                InsertLookupTrace.log(access, "validatorReceiver environments=" + environments
                    + " edtTypes=" + InsertLookupTrace.types(original)
                    + " checkedTypes=" + InsertLookupTrace.types(result));
            return result;
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            if (InsertLookupTrace.matches(access))
                InsertLookupTrace.log(access, "validatorReceiver edtTypes=" + InsertLookupTrace.types(original)
                    + " refinementFailed=" + failure);
            return original;
        }
    }

    // Временная диагностика обращения в ОтчетыСервер.
    private static final class InsertLookupTrace
    {
        static boolean matches(FeatureAccess access)
        {
            return "Вставить".equalsIgnoreCase(access.getName()) && access instanceof DynamicFeatureAccess method
                && method.getSource() instanceof DynamicFeatureAccess receiver
                && "Группы".equalsIgnoreCase(receiver.getName())
                && receiver.getSource() instanceof StaticFeatureAccess variable
                && "СвойстваЭлементов".equalsIgnoreCase(variable.getName())
                && method.eResource() != null && method.eResource().getURI() != null
                && method.eResource().getURI().toString().endsWith("/CommonModules/ОтчетыСервер/Module.bsl");
        }

        static String types(Object value)
        {
            if (!(value instanceof List<?> types))
                return String.valueOf(value);
            return types.stream().map(type -> type instanceof TypeItem item
                ? McoreUtil.getTypeName(item) + "/" + item.eClass().getName() + (item.eIsProxy() ? "(proxy)" : "")
                : String.valueOf(type)).toList().toString();
        }

        static String entries(Object value)
        {
            if (!(value instanceof Collection<?> entries))
                return String.valueOf(value);
            return entries.stream().map(item -> {
                if (!(item instanceof FeatureEntry entry))
                    return String.valueOf(item);
                var feature = entry.getFeature();
                String member = feature instanceof Method method ? method.getName() + "/" + method.getNameRu()
                    : feature == null ? "null" : feature.eClass().getName();
                return member + "@" + entry.getEnvironments();
            }).toList().toString();
        }

        static void log(FeatureAccess access, String detail)
        {
            var node = NodeModelUtils.getNode(access);
            Global.tempLog("bsl-reports-server-insert", "module=" + access.eResource().getURI()
                + " offset=" + (node == null ? -1 : node.getOffset())
                + " thread=" + Thread.currentThread().getName() + " " + detail);
        }
    }

    private static boolean hasResolvedMember(Collection<?> entries)
    {
        return entries.stream().anyMatch(entry ->
            !(entry instanceof FeatureEntry feature && feature.getFeature() instanceof DerivedProperty property
                && property.getSource() == null && property.eContainer() == null));
    }

    private static DynamicFeatureAccess precedingMember(DynamicFeatureAccess access)
    {
        var source = access.getSource();
        if (source instanceof Invocation invocation)
            return invocation.getMethodAccess() instanceof DynamicFeatureAccess member ? member : null;
        if (source instanceof IndexAccess index)
            source = index.getSource();
        return source instanceof DynamicFeatureAccess member ? member : null;
    }

    static boolean isMethodAccess(FeatureAccess access)
    {
        return access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access;
    }

    private record ConfirmedDynamicNames(String original, long revision, PropertyComposition composition,
        List<WeakReference<TypeItem>> receivers)
    {
        List<String> names()
        {
            return composition.names();
        }

        OpenConstructorLocation documentation()
        {
            return composition.constructor();
        }
    }

    private static final Map<DynamicFeatureAccess, ConfirmedDynamicNames> DYNAMIC_PROPERTY_NAMES =
        Collections.synchronizedMap(new WeakHashMap<>());

    record OpenConstructorLocation(URI module, String method, BslStructureInsertCommentTypes.OpenReturnKind kind,
        List<String> path, boolean returnValue, boolean documentedFields)
    {
        boolean matches(com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource source, Resource context)
        {
            if (source.getModuleUri() == null || !method.equalsIgnoreCase(source.getMethodName()))
                return false;
            URI origin = URI.createURI(source.getModuleUri());
            if (origin.isRelative())
                origin = origin.resolve(context.getURI());
            return module.equals(origin.trimFragment());
        }

        static OpenConstructorLocation of(URI source, String method, BslStructureInsertCommentTypes.OpenReturnKind kind,
            List<String> path, boolean returnValue,
            com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection.TypeDefinition definition)
        {
            if (!ForeignModuleModel.isBslResource(source) || method == null || method.isBlank())
                return null;
            boolean documented = definition != null && !definition.getFieldDefinitionExtension().isEmpty()
                && definition.getFieldDefinitionExtension().stream()
                    .noneMatch(BslStructureInsertCommentTypes.OpenReturnKind::isOpenField);
            return new OpenConstructorLocation(source.trimFragment(), method, kind, path, returnValue, documented);
        }
    }

    static OpenConstructorLocation openConstructorForFix(DynamicFeatureAccess access, boolean prepare)
    {
        ConfirmedDynamicNames confirmed = confirmedDynamicProperty(access);
        if (confirmed == null && prepare && access.getSource() != null && !isMethodAccess(access))
        {
            Environments environments = BslLiteralValues.memberValidationEnvironments(access);
            try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
            {
                var types = propertyFixReceivers(access, environments, null);
                confirmed = prepareDynamicPropertyFix(access, environments, types);
            }
        }
        return confirmed == null ? null : confirmed.documentation();
    }

    private static ConfirmedDynamicNames confirmedDynamicProperty(DynamicFeatureAccess access)
    {
        ConfirmedDynamicNames composition = DYNAMIC_PROPERTY_NAMES.get(access);
        return composition != null && access.eResource() != null && composition.original().equals(access.getName())
            && composition.revision() == FunctionReturnTypes.knownContextRevision(access.eResource().getURI()) ? composition : null;
    }

    /** Кандидаты по подтверждённому динамическому составу и штатным свойствам получателя. */
    static List<String> dynamicPropertyNamesForFix(DynamicFeatureAccess access)
    {
        if (access.getSource() == null || isMethodAccess(access))
            return List.of();

        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
        {
            ConfirmedDynamicNames confirmed = confirmedDynamicProperty(access);
            List<TypeItem> types = propertyFixReceivers(access, environments, confirmed);

            if (confirmed == null)
                confirmed = prepareDynamicPropertyFix(access, environments, types);
            if (confirmed == null)
                return List.of();
            Set<String> names = new LinkedHashSet<>(confirmed.names());
            var documentation = confirmed.composition().documentedColumns();
            addDeclaredMemberNames(names, access, types, environments, documentation);
            return List.copyOf(names);
        }
    }

    static List<TypeItem> replacementPropertyTypes(DynamicFeatureAccess access, String replacement)
    {
        if (access.getSource() == null || isMethodAccess(access))
            return List.of();
        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
        {
            var confirmed = confirmedDynamicProperty(access);
            var documentation = confirmed == null ? null : confirmed.composition().documentedColumns();
            List<String> documentedTypes = documentation == null ? null : documentation.typesOf(replacement);
            if (documentedTypes != null && !documentedTypes.isEmpty())
                return BslStructureInsertCommentTypes.documentedColumnTypes(access, documentation.source(), documentedTypes);
            List<TypeItem> types = propertyFixReceivers(access, environments, confirmed);
            return BslStructureInsertCommentTypes.interactivePropertyMemberTypes(access, types, replacement, environments);
        }
    }

    private static List<TypeItem> propertyFixReceivers(DynamicFeatureAccess access, Environments environments,
        ConfirmedDynamicNames confirmed)
    {
        List<TypeItem> types = confirmed == null ? List.of()
            : confirmed.receivers().stream().map(WeakReference::get).toList();
        return types.isEmpty() || types.stream().anyMatch(Objects::isNull)
            ? BslStructureInsertCommentTypes.interactiveExpressionTypes(access.getSource(), environments) : types;
    }

    private static ConfirmedDynamicNames prepareDynamicPropertyFix(DynamicFeatureAccess access, Environments environments,
        List<TypeItem> types)
    {
        var composition = checkedDynamicPropertyComposition(access, environments, types);
        return composition == null || !composition.missing(access.getName()) ? null
            : rememberDynamicProperty(access, types, composition);
    }

    private static ConfirmedDynamicNames rememberDynamicProperty(DynamicFeatureAccess access, List<TypeItem> types,
        PropertyComposition composition)
    {
        var confirmed = new ConfirmedDynamicNames(access.getName(),
            FunctionReturnTypes.knownContextRevision(access.eResource().getURI()), composition,
            types.stream().map(WeakReference::new).toList());
        DYNAMIC_PROPERTY_NAMES.put(access, confirmed);
        return confirmed;
    }

    /** Проверяет только те наборы динамических свойств, для которых есть доказательство полноты. */
    public static String unknownDynamicPropertyDiagnostic(DynamicFeatureAccess access, Environments environments,
        List<TypeItem> types)
    {
        PropertyComposition composition = checkedDynamicPropertyComposition(access, environments, types);
        if (composition == null || !composition.missing(access.getName()))
        {
            DYNAMIC_PROPERTY_NAMES.remove(access);
            return null;
        }
        var target = composition.constructor();
        rememberDynamicProperty(access, types, composition);
        return formatUnknownDynamicProperty(access, types);
    }

    /** В пределах прохода уточняем только колонки из изменённых описаний открытых модулей. */
    public static java.util.function.Predicate<Property> editedColumnDocumentation(XtextResource consumer)
    {
        Map<URI, Set<String>> edited = BslXtextDocumentHook.editedDocumentationSources(consumer);
        if (edited.isEmpty())
            return property -> false;
        return property -> canHaveStaleColumn(property, consumer.getURI(), edited);
    }

    static boolean canHaveStaleColumn(Property property, URI consumer, Map<URI, Set<String>> edited)
    {
        if (!(property instanceof DerivedProperty derived)
            || !(derived.getSource() instanceof com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource source)
            || source.getModuleUri() == null || source.getMethodName() == null
            || !(property.eContainer() instanceof ContextDef context) || !(context.eContainer() instanceof Type owner)
            || !(BslLiteralValues.isColumnRow(owner) || BslLiteralValues.isColumnTable(owner)))
            return false;
        URI module = URI.createURI(source.getModuleUri());
        if (module.isRelative())
            module = module.resolve(consumer);
        Set<String> methods = edited.get(module.trimFragment());
        return methods != null && methods.contains(source.getMethodName().toLowerCase(Locale.ROOT));
    }

    /** Вызывается сразу после диагностики в том же проходе проверки. */
    public static boolean confirmedObsoleteColumn(DynamicFeatureAccess access, Property property)
    {
        var confirmed = confirmedDynamicProperty(access);
        var documentation = confirmed == null ? null : confirmed.composition().documentedColumns();
        return documentation != null && documentation.supersedes(property, access.eResource());
    }

    static String dynamicPropertyHeading(DynamicFeatureAccess access, List<TypeItem> types,
        List<TypeItem> dynamicOwners, boolean resolved)
    {
        // Подсказка использует тот же расчёт полноты, не сохраняя результат проверки для быстрых исправлений.
        PropertyComposition composition = resolved ? null : checkedDynamicPropertyComposition(access,
            BslLiteralValues.memberValidationEnvironments(access), types);
        boolean missing = composition != null && composition.missing(access.getName());
        Global.tempLog("bsl-dynamic-property-heading", "module=" + access.eResource().getURI()
            + " member=" + access.getName() + " resolved=" + resolved
            + " complete=" + (composition == null ? null : composition.complete()) + " missing=" + missing);
        return missing ? formatUnknownDynamicProperty(access, dynamicOwners)
            : formatMemberMessage(access, dynamicOwners, "Динамическое свойство", ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String formatUnknownDynamicProperty(DynamicFeatureAccess access, List<TypeItem> types)
    {
        return formatMemberMessage(access, types, "Неизвестное динамическое свойство", ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static PropertyComposition checkedDynamicPropertyComposition(DynamicFeatureAccess access,
        Environments environments, List<TypeItem> types)
    {
        Expression receiver = access.getSource();
        if (isMethodAccess(access) || receiver == null || !(access.eResource() instanceof XtextResource resource))
            return null;
        boolean formProperty = types.stream().anyMatch(DynamicFeatureAccessComputerHook::isFormPropertyOwner);
        // Реквизиты формы и поля выборки имеют собственные проверки и сообщения.
        if (formProperty && !types.stream().allMatch(BslDocCommentTypeMerge::isDocumentedCollectionElement)
            || !types.isEmpty() && types.stream().allMatch(type -> "QueryResultSelection".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            return null;
        PropertyComposition composition;
        try
        {
            composition = describeDynamicProperties(receiver, receiver, null, types, resource, environments);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        if (composition == null || !composition.missing(access.getName()))
            return composition;
        if (types.stream().anyMatch(BslLiteralValues::isColumnRow)
            && types.stream().anyMatch(type -> "Undefined".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
            && !BslUndefinedOrigin.isKnownColumnReceiverValue(receiver))
            return null;
        var documentation = composition.documentedColumns();
        Set<String> declared = new LinkedHashSet<>();
        addDeclaredMemberNames(declared, access, types, environments, documentation);
        boolean known = declared.stream().anyMatch(access.getName()::equalsIgnoreCase);
        return known ? null : composition;
    }

    /** Возвращает null, если по типу получателя отсутствие члена установить нельзя. */
    private static String unknownMemberDescription(Object[] args, String fallback)
    {
        if (!(args[2] instanceof FeatureAccess access))
            return fallback;
        if (InsertLookupTrace.matches(access))
            InsertLookupTrace.log(access, "warning context=" + InsertLookupTrace.types(args[3]) + " text=" + fallback);
        // unknownLeftPart передаёт типы получателя для обеих штатных проверок этой цепочки.
        if (args[3] instanceof List<?> receiverTypes)
        {
            String member = isMethodAccess(access) ? "Неизвестный метод" : "Неизвестное свойство"; //$NON-NLS-1$ //$NON-NLS-2$
            return unknownMemberDiagnostic(access, receiverTypes, types -> formatMemberMessage(access, types, member, "")); //$NON-NLS-1$
        }
        return unknownMemberDiagnostic(access, args[3], types -> formatUnknownMemberMessage(access, fallback, types));
    }

    /** Быстрый поиск нашёл член в части окружений. Для динамического состава есть отдельная проверка. */
    public static String partiallyUnavailableMemberDiagnostic(FeatureAccess access,
        Environments actual, Environments missing)
    {
        try
        {
            if (access instanceof DynamicFeatureAccess dynamic
                && hasSeparatelyCheckedProperties(dynamic, unknownMemberReceiverTypes(access, actual)))
                return null;
            return unknownMemberDiagnostic(access, missing, types -> formatMemberMessage(access, types, " недоступно")); //$NON-NLS-1$
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }

    private static String unknownMemberDiagnostic(FeatureAccess access, Object context,
        Function<List<?>, String> formatMessage)
    {
        try
        {
            List<?> types = unknownMemberReceiverTypes(access, context);
            if (types.stream().anyMatch(candidate -> candidate instanceof TypeItem type
                && hasOpenMembers(McoreUtil.getTypeName(type))))
                return null;
            // Пустой индекс экспортных методов — ещё не «метода нет». Вердикт после подготовки модуля.
            if (UnreadyCommonModule.hold(access, types))
                return null;
            if (access instanceof DynamicFeatureAccess dynamic && dynamic.getSource() != null)
            {
                if (hasSeparatelyCheckedProperties(dynamic, types))
                    return null;
                Environments environments = context instanceof Environments actual ? actual
                    : BslLiteralValues.memberValidationEnvironments(dynamic);
                return refinedUnknownMemberDiagnostic(dynamic, environments, formatMessage);
            }

            return formatMessage.apply(types);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    private static String refinedUnknownMemberDiagnostic(DynamicFeatureAccess access, Environments environments,
        Function<List<?>, String> formatMessage)
    {
        try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
        {
            List<TypeItem> refined = BslStructureInsertCommentTypes.interactiveExpressionTypes(access.getSource(), environments);
            if (hasSeparatelyCheckedProperties(access, refined))
                return null;
            boolean method = isMethodAccess(access);
            List<TypeItem> owners = method ? refined : diagnosticPropertyOwners(access, refined);
            boolean found = BslStructureInsertCommentTypes.interactiveMemberExists(access, owners, environments);
            if (!found)
                UnreadyCommonModule.hold(access, owners);
            boolean complete = !found && refinedMemberListComplete(access, owners);
            if (InsertLookupTrace.matches(access))
                InsertLookupTrace.log(access, "warningDecision environments=" + environments
                    + " checkedTypes=" + InsertLookupTrace.types(owners)
                    + " methodFound=" + found + " reportMissingMethod=" + complete);
            return complete ? formatMessage.apply(refined) : null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<TypeItem> diagnosticPropertyOwners(DynamicFeatureAccess access, List<TypeItem> types)
    {
        return (List<TypeItem>)AbstractTypeMembers.withNodeOwners(FormItemTypes.expand(types), access.eResource(), null,
            false);
    }

    private static boolean hasSeparatelyCheckedProperties(DynamicFeatureAccess access, List<?> receiverTypes)
    {
        if (isMethodAccess(access))
            return false;
        for (Object candidate : receiverTypes)
            if (candidate instanceof TypeItem type && (isFormPropertyOwner(type) || isDynamicPropertyOwner(type, access)))
                return true;
        return false;
    }

    private static boolean isFormPropertyOwner(TypeItem type)
    {
        return isFormPropertyOwner(McoreUtil.getTypeName(type));
    }

    private static boolean isFormPropertyOwner(String name)
    {
        return isExtensibleFormData(name) || "FormItems".equals(name) //$NON-NLS-1$
            || "FormAllItems".equals(name) || "FormCommands".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
            || BslFormDynamicNames.isFormValueType(name);
    }

    static boolean isExtensibleFormData(String name)
    {
        return name != null && (name.startsWith("FormData") || name.startsWith("ДанныеФормы")); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isDynamicPropertyOwner(TypeItem type, EObject context)
    {
        String name = McoreUtil.getTypeName(type);
        if (name == null || METADATA_MANAGERS.contains(name) || isMetadataCollection(name)
            || BslLiteralValues.isStyleCollectionType(name))
            return false;
        return isKnownDynamicPropertyOwner(name) || BslLiteralValues.isColumnTable(type)
            || isPlatformNamingCollection(name, context);
    }

    private static final Set<String> DYNAMIC_PROPERTY_OWNER_NAMES = Set.of(
        "Structure", "FixedStructure", "QueryResultSelection", "QueryParametersDescription", //$NON-NLS-1$
        "SpreadsheetDocumentTemplateParameters", "XDTODataObject", //$NON-NLS-1$
        "ValueTableRow", "ValueTreeRow", "FormDataCollectionItem", //$NON-NLS-1$
        "ValueTableColumnCollection", "ValueTreeColumnCollection", "QueryResultColumnsCollection"); //$NON-NLS-1$

    private static boolean isQueryColumnCollection(TypeItem type)
    {
        return "QueryResultColumnsCollection".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
    }

    private static boolean isKnownDynamicPropertyOwner(String name)
    {
        return name != null && (DYNAMIC_PROPERTY_OWNER_NAMES.contains(name) || BslLiteralValues.isColumnRowName(name));
    }

    /** Быстрая классификация готового типа без обращения к реестру коллекций платформы. */
    static boolean hasKnownDynamicProperties(TypeItem type)
    {
        if (type == null || hasFixedMetadataProducer(type))
            return false;
        String name = McoreUtil.getTypeName(type);
        return isKnownDynamicPropertyOwner(name) || isFormPropertyOwner(name) || BslLiteralValues.isColumnTable(type)
            || "ValueTreeRowCollection".equals(name); //$NON-NLS-1$
    }

    /** Имена из ссылок типа в заголовке EDT могут быть уже локализованы. */
    static boolean hasKnownDynamicProperties(String name)
    {
        return name != null && (isKnownDynamicPropertyOwner(name) || isFormPropertyOwner(name)
            || "ValueTable".equals(name) || name.equals(ITypeNameMapping.DEFAULT.getRussianTypeName("ValueTable")) //$NON-NLS-1$
            || "ValueTree".equals(name) || name.equals(ITypeNameMapping.DEFAULT.getRussianTypeName("ValueTree")) //$NON-NLS-1$
            || "ValueTreeRowCollection".equals(name) //$NON-NLS-1$
            || name.equals(ITypeNameMapping.DEFAULT.getRussianTypeName("ValueTreeRowCollection")) //$NON-NLS-1$
            || DYNAMIC_PROPERTY_OWNER_NAMES.stream().map(ITypeNameMapping.DEFAULT::getRussianTypeName).anyMatch(name::equals));
    }

    record CompositionSource(URI module, int offset, int length)
    {
        static CompositionSource at(EObject cause)
        {
            return cause.eResource() == null ? null
                : at(cause.eResource().getURI(), NodeModelUtils.findActualNodeFor(cause));
        }

        static CompositionSource at(URI module, org.eclipse.xtext.nodemodel.INode node)
        {
            return ForeignModuleModel.isBslResource(module) && node != null && node.getLength() > 0
                ? new CompositionSource(module.trimFragment(), node.getOffset(), node.getLength()) : null;
        }
    }

    record StructureSourceLookup(WeakReference<Expression> expression,
        WeakReference<com._1c.g5.v8.dt.bsl.model.Method> constructor, Environments environments)
    {
        CompositionSource find(XtextResource resource, java.util.function.BooleanSupplier canceled)
        {
            Expression receiver = expression.get();
            if (receiver == null || receiver.eResource() != resource || canceled.getAsBoolean())
                return null;
            var method = constructor.get();
            var documented = method == null ? null : BslStructureInsertCommentTypes.openFieldSource(method,
                BslStructureInsertCommentTypes.OpenReturnKind.STRUCTURE, List.of());
            if (documented != null)
                return documented;
            var types = BslStructureInsertCommentTypes.interactiveExpressionTypes(receiver, environments);
            return BslStructureInsertCommentTypes.structureInsertionSource(receiver, types, environments, canceled);
        }
    }

    record DocumentedColumns(OpenConstructorLocation source, Map<String, List<String>> types, Set<String> obsolete,
        Set<URI> dependencies)
    {
        List<String> typesOf(String name)
        {
            if (name == null)
                return null;
            return types.entrySet().stream().filter(field -> name.equalsIgnoreCase(field.getKey()))
                .findFirst().map(Map.Entry::getValue).orElse(null);
        }

        boolean obsolete(String name)
        {
            if (name == null)
                return false;
            String key = name.toLowerCase(Locale.ROOT);
            return obsolete.contains(key) && typesOf(name) == null;
        }

        boolean supersedes(Property property, Resource context)
        {
            return (obsolete(property.getName()) || obsolete(property.getNameRu()))
                && property instanceof DerivedProperty derived
                && derived.getSource() instanceof com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource origin
                && source.matches(origin, context);
        }

        BslStructureInsertCommentTypes.PropertySourceTarget definition(String name)
        {
            return typesOf(name) == null ? null
                : new BslStructureInsertCommentTypes.PropertySourceTarget(source.module(), -1, 0, name, source);
        }
    }

    record PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver, List<String> aliases,
        OpenConstructorLocation constructor, CompositionSource incompleteSource, List<StructureSourceLookup> sourceLookups,
        DocumentedColumns documentedColumns)
    {
        PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver, List<String> aliases,
            OpenConstructorLocation constructor, CompositionSource incompleteSource, List<StructureSourceLookup> sourceLookups)
        {
            this(names, complete, independentOfReceiver, aliases, constructor, incompleteSource, sourceLookups, null);
        }

        PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver, List<String> aliases,
            OpenConstructorLocation constructor, CompositionSource incompleteSource)
        {
            this(names, complete, independentOfReceiver, aliases, constructor, incompleteSource, List.of());
        }

        PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver, List<String> aliases,
            OpenConstructorLocation constructor)
        {
            this(names, complete, independentOfReceiver, aliases, constructor, null);
        }

        PropertyComposition(List<String> names, boolean complete)
        {
            this(names, complete, false);
        }

        PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver)
        {
            this(names, complete, independentOfReceiver, List.of());
        }

        PropertyComposition(List<String> names, boolean complete, boolean independentOfReceiver, List<String> aliases)
        {
            this(names, complete, independentOfReceiver, aliases, null);
        }

        boolean missing(String name)
        {
            return complete && names.stream().noneMatch(name::equalsIgnoreCase)
                && aliases.stream().noneMatch(name::equalsIgnoreCase);
        }
    }

    private static boolean isMetadataPropertyOwnerName(String name)
    {
        return name != null && (METADATA_MANAGERS.contains(name) || isMetadataCollection(name)
            || BslLiteralValues.isStyleCollectionType(name) || "LineOfATabularSection".equals(name) //$NON-NLS-1$
            || "TabularSection".equals(name) || PlatformTemplateTypes.isTemplateName(name)); //$NON-NLS-1$
    }

    static boolean hasFixedMetadataProducer(TypeItem type)
    {
        return !type.eIsProxy() && !isExtensibleFormData(McoreUtil.getTypeName(type))
            && MdTypeUtil.getTypeProducer(type) != null;
    }

    static boolean isFixedMetadataPropertyType(TypeItem type)
    {
        return hasFixedMetadataProducer(type) || isMetadataPropertyOwnerName(McoreUtil.getTypeName(type));
    }

    static boolean isRuntimePropertyModelOwner(Type type, EObject context)
    {
        return isFormPropertyOwner(type) || isDynamicPropertyOwner(type, context);
    }

    static boolean isRuntimePropertyModelComplete(Type type, EObject context)
    {
        if (BslDocCommentTypeMerge.isDocumentedCollectionElement(type) || BslQueryResultTypes.hasCompleteQueryMembers(type)
            || BslTemplateTypes.hasCompleteSpreadsheetCollection(type))
            return true;
        String name = McoreUtil.getTypeName(type);
        return !hasOpenMembers(name) && !BslFormDynamicNames.isFormValueType(name) && !isExtensibleFormData(name)
            && !BslLiteralValues.isColumnRow(type)
            && !BslLiteralValues.isColumnTable(type) && !isQueryColumnCollection(type)
            && !isColumnCollectionName(name) && !"QueryResultSelection".equals(name) //$NON-NLS-1$
            && !hasIncompletePropertyComposition(type, context);
    }

    /** Динамические свойства значения и элементов его коллекций. */
    static PropertyComposition describeDynamicProperties(EObject object, Expression expression, Expression proposalOwner,
        List<TypeItem> input, XtextResource resource, Environments environments)
    {
        return describeDynamicProperties(object, expression, proposalOwner, input, resource, environments, false);
    }

    static PropertyComposition describeDynamicProperties(EObject object, Expression expression, Expression proposalOwner,
        List<TypeItem> input, XtextResource resource, Environments environments, boolean sourceLinks)
    {
        List<TypeItem> types = new ArrayList<>();
        for (TypeItem item : input)
        {
            TypeItem resolved = ForeignModuleModel.resolveForHint(item, resource) instanceof TypeItem type ? type : item;
            if (resolved instanceof TypeSet set && !set.eIsProxy())
            {
                var alternatives = set.types(object);
                if (!alternatives.isEmpty())
                {
                    types.addAll(alternatives);
                    continue;
                }
            }
            types.add(resolved);
        }
        types = BslTemplateTypes.preferCompleteSpreadsheetCollections(types);
        // Неопределено не добавляет колонок или ключей к составу значения.
        types = BslLiteralValues.withoutUndefined(types);
        var concreteForm = BslFormDynamicNames.concreteForm(types);
        List<TypeItem> candidates = types.stream()
            .filter(item -> BslLiteralValues.canDescribeDynamicProperties(item, object, resource)).toList();
        if (candidates.isEmpty() && concreteForm == null)
            return input.isEmpty() && expression instanceof StaticFeatureAccess
                ? structurePropertyComposition(expression, input, resource, environments, sourceLinks) : null;
        PropertyComposition composition;
        if (concreteForm != null)
            composition = BslLiteralValues.modelDynamicProperties(candidates, object, expression, proposalOwner, resource, concreteForm);
        else
        {
            if (expression != null && types.stream().anyMatch(BslStructureInsertCommentTypes::hasStructureKeys)
                && types.stream().allMatch(type -> BslStructureInsertCommentTypes.hasStructureKeys(type)
                    || "Arbitrary".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            {
                var exact = structurePropertyComposition(expression, types, resource, environments, sourceLinks);
                if (exact != null && exact.complete())
                    return exact;
            }
            Map<CompositionKind, List<TypeItem>> groups = new LinkedHashMap<>();
            for (TypeItem type : types)
                groups.computeIfAbsent(compositionKind(type), ignored -> new ArrayList<>()).add(type);
            List<PropertyComposition> parts = new ArrayList<>(groups.size());
            for (var group : groups.entrySet())
                parts.add(group.getKey() == CompositionKind.METADATA
                    ? describeMetadataComposition(group.getValue(), object)
                    : describePropertyGroup(object, expression, proposalOwner, group.getValue(), resource, environments,
                        sourceLinks));
            composition = unionPropertyCompositions(parts);
        }
        if (composition != null && composition.complete() && expression != null && !composition.independentOfReceiver()
            && BslLiteralValues.hasArbitraryMemberReceiver(expression))
            return new PropertyComposition(composition.names(), false, false, composition.aliases(), composition.constructor(),
                composition.incompleteSource(), composition.sourceLookups());
        return composition;
    }

    private enum CompositionKind { TABLE, ROW, COLUMNS, TREE_ROWS, QUERY, STRUCTURE, METADATA, OTHER }

    private static CompositionKind compositionKind(TypeItem type)
    {
        String name = McoreUtil.getTypeName(type);
        if (BslLiteralValues.isColumnTable(type))
            return CompositionKind.TABLE;
        if (BslLiteralValues.isColumnRow(type) && !"FormDataCollectionItem".equals(name)) //$NON-NLS-1$
            return CompositionKind.ROW;
        if (isColumnCollectionName(name))
            return CompositionKind.COLUMNS;
        if ("ValueTreeRowCollection".equals(name)) //$NON-NLS-1$
            return CompositionKind.TREE_ROWS;
        if (BslQueryResultTypes.isQueryMemberType(type))
            return CompositionKind.QUERY;
        if (BslStructureInsertCommentTypes.hasStructureKeys(type))
            return CompositionKind.STRUCTURE;
        return isFixedMetadataPropertyType(type) || BslInvocationTypeRules.hasMetadataCollectionRow(type)
            ? CompositionKind.METADATA : CompositionKind.OTHER;
    }

    private static PropertyComposition describeMetadataComposition(List<TypeItem> types, EObject context)
    {
        List<PropertyComposition> parts = new ArrayList<>(types.size());
        for (TypeItem item : types)
        {
            if (!(item instanceof Type type) || type.eIsProxy())
            {
                parts.add(null);
                continue;
            }
            var columns = BslInvocationTypeRules.unloadSourceColumns(List.of(type), context);
            ContextDef definition = type.getContextDef();
            if (columns == null && (definition == null || definition.eIsProxy()
                || type.getCollectionElementTypes() != null && !type.getCollectionElementTypes().allTypes().isEmpty()))
            {
                parts.add(null);
                continue;
            }
            List<Property> properties = columns != null ? columns.columns() : definition.allProperties();
            Set<String> names = new LinkedHashSet<>();
            Set<String> aliases = new LinkedHashSet<>();
            boolean complete = columns != null ? columns.complete() : !hasIncompletePropertyComposition(type, context);
            for (Property property : properties)
            {
                if (property.eIsProxy() || BslLiteralValues.isPropertyNameTemplate(property))
                {
                    complete = false;
                    continue;
                }
                String name = property.getName();
                String russian = property.getNameRu();
                if (name != null && !name.isBlank())
                    aliases.add(name);
                if (russian != null && !russian.isBlank())
                    names.add(russian);
                else if (name != null && !name.isBlank())
                    names.add(name);
            }
            parts.add(new PropertyComposition(List.copyOf(names), complete, false, List.copyOf(aliases)));
        }
        return unionPropertyCompositions(parts);
    }

    private static PropertyComposition unionPropertyCompositions(List<PropertyComposition> parts)
    {
        if (parts.size() == 1)
            return parts.get(0);
        Map<String, String> names = new LinkedHashMap<>();
        Set<String> aliases = new LinkedHashSet<>();
        boolean complete = true;
        boolean independentOfReceiver = true;
        boolean known = false;
        CompositionSource incompleteSource = null;
        List<StructureSourceLookup> sourceLookups = List.of();
        for (PropertyComposition part : parts)
        {
            if (part == null)
            {
                complete = false;
                continue;
            }
            known = true;
            complete &= part.complete();
            independentOfReceiver &= part.independentOfReceiver();
            if (incompleteSource == null)
            {
                if (!part.sourceLookups().isEmpty())
                {
                    if (sourceLookups.isEmpty())
                        sourceLookups = new ArrayList<>();
                    sourceLookups.addAll(part.sourceLookups());
                }
                incompleteSource = part.incompleteSource();
            }
            for (String name : part.names())
                names.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
            aliases.addAll(part.aliases());
        }
        return known ? new PropertyComposition(List.copyOf(names.values()), complete, independentOfReceiver,
            List.copyOf(aliases), null, incompleteSource, List.copyOf(sourceLookups)) : null;
    }

    private static PropertyComposition describePropertyGroup(EObject object, Expression expression, Expression proposalOwner,
        List<TypeItem> types, XtextResource resource, Environments environments, boolean sourceLinks)
    {
        List<TypeItem> candidates = types.stream()
            .filter(item -> BslLiteralValues.canDescribeDynamicProperties(item, object, resource)).toList();
        if (candidates.isEmpty())
            return null;
        boolean queryMembers = candidates.stream().allMatch(BslQueryResultTypes::isQueryMemberType);
        PropertyComposition specialized = queryMembers ? BslLiteralValues.describeQueryMembers(candidates)
            : specializedPropertyComposition(object, expression, proposalOwner, candidates, resource);
        if (specialized == null && expression != null
            && candidates.stream().anyMatch(BslStructureInsertCommentTypes::hasStructureKeys))
        {
            // Проверка неизвестного поля тоже передаёт все альтернативы типа получателя.
            specialized = structurePropertyComposition(expression, types, resource, environments, sourceLinks);
            if (specialized != null && specialized.complete())
                return specialized;
        }
        PropertyComposition composition = specialized;
        if (specialized == null || !specialized.complete() && !queryMembers)
        {
            PropertyComposition model = BslLiteralValues.modelDynamicProperties(candidates, object, expression, proposalOwner,
                resource, null);
            if (specialized == null)
                composition = model;
            else if (model != null)
            {
                var known = new LinkedHashSet<>(specialized.names());
                known.addAll(model.names());
                composition = new PropertyComposition(List.copyOf(known), false, false, List.of(), null,
                    specialized.incompleteSource(), specialized.sourceLookups());
            }
        }
        if (composition != null && composition.complete() && types.size() != candidates.size())
            return new PropertyComposition(composition.names(), false, false, composition.aliases(), composition.constructor(),
                composition.incompleteSource(), composition.sourceLookups());
        return composition;
    }

    private static PropertyComposition specializedPropertyComposition(EObject object, Expression expression,
        Expression proposedRowsOwner, List<TypeItem> types, XtextResource resource)
    {
        if (types.isEmpty())
            return null;
        List<TypeItem> tables = types.stream().filter(BslLiteralValues::isColumnTable).toList();
        if (!tables.isEmpty())
        {
            PropertyComposition columns = expression == null && object instanceof FormalParam parameter
                ? BslLiteralValues.describeDeclaredTableColumns(parameter, tables, resource)
                : BslLiteralValues.describeDynamicColumns(expression, tables, resource, false);
            return tables.size() == types.size() ? columns : new PropertyComposition(columns.names(), false, false,
                List.of(), null, columns.incompleteSource());
        }
        if (types.stream().anyMatch(type -> BslLiteralValues.isColumnRow(type)
            && !"FormDataCollectionItem".equals(McoreUtil.getTypeName(type))) && expression != null) //$NON-NLS-1$
            return BslLiteralValues.describeDynamicColumns(expression, types, resource, true);
        if (types.stream().allMatch(type -> isColumnCollectionName(McoreUtil.getTypeName(type))))
            return BslLiteralValues.describeDynamicColumns(expression, types, resource, false);
        if (types.stream().allMatch(type -> "ValueTreeRowCollection".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            return BslLiteralValues.describeValueTreeRows(expression, proposedRowsOwner, types, resource);
        return null;
    }

    private static PropertyComposition structurePropertyComposition(Expression expression, List<TypeItem> types,
        XtextResource resource, Environments environments, boolean sourceLinks)
    {
        if (expression == null)
            return null;
        var exact = BslStructureInsertCommentTypes.structureKeyComposition(expression, types, environments);
        if (exact == null && types.stream().noneMatch(BslStructureInsertCommentTypes::hasStructureKeys))
            return null;
        var names = new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(BslLiteralValues.guardedStructureKeys(expression, resource));
        if (exact == null)
            names.addAll(BslStructureInsertCommentTypes.reachingStructureKeys(expression, environments));
        boolean independentOfReceiver = exact != null && exact.independentOfReceiver();
        boolean complete = exact != null && exact.complete() && exact.keys().containsAll(names)
            && (independentOfReceiver || !BslLiteralValues.hasArbitraryMemberReceiver(expression));
        if (exact != null)
            names.addAll(exact.keys());
        List<StructureSourceLookup> sourceLookups = !complete && sourceLinks
            ? List.of(new StructureSourceLookup(new WeakReference<>(expression),
                new WeakReference<>(exact == null ? null : exact.constructor()), environments)) : List.of();
        OpenConstructorLocation constructor = exact == null ? null : structureConstructorLocation(exact.constructor(), resource);
        if (constructor == null && complete && expression instanceof Invocation call)
            constructor = exportedStructureLocation(call, resource, environments);
        return new PropertyComposition(List.copyOf(names), complete, independentOfReceiver, List.of(), constructor, null,
            sourceLookups);
    }

    private static OpenConstructorLocation exportedStructureLocation(Invocation call, XtextResource receiver,
        Environments environments)
    {
        var access = call.getMethodAccess();
        if (access == null || environments == null || environments.isEmpty())
            return null;
        var remaining = new Environments(environments.toArray());
        OpenConstructorLocation location = null;
        for (FeatureEntry entry : BslLiteralValues.featureEntries(access))
        {
            Environments available = entry.getEnvironments();
            if (available == null)
                return null;
            if (!environments.containsAny(available))
                continue;
            if (!(entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof BslContextDefMethod exported)
                || exported.eIsProxy() || !exported.isRetVal() || exported.getSourceUri() == null)
                return null;
            URI source = exported.getSourceUri();
            if (source.isRelative())
                source = source.resolve(receiver.getURI());
            var candidate = OpenConstructorLocation.of(source, exported.getName(),
                BslStructureInsertCommentTypes.OpenReturnKind.STRUCTURE, List.of(), true, null);
            if (candidate == null || candidate.module().equals(receiver.getURI())
                || location != null && !location.equals(candidate))
                return null;
            location = candidate;
            remaining = remaining.remove(available);
        }
        return remaining.isEmpty() ? location : null;
    }

    private static OpenConstructorLocation structureConstructorLocation(
        com._1c.g5.v8.dt.bsl.model.Method method, XtextResource receiver)
    {
        if (method == null || method.eResource() == null)
            return null;
        URI uri = method.eResource().getURI();
        var kind = BslStructureInsertCommentTypes.OpenReturnKind.STRUCTURE;
        Module owner = EcoreUtil2.getContainerOfType(method, Module.class);
        var definition = owner == null || Objects.equals(uri, receiver.getURI()) ? null
            : kind.returnType(BslStructureInsertCommentTypes.parseMethodComment(method, owner, true));
        return OpenConstructorLocation.of(uri, method.getName(), kind, List.of(), true, definition);
    }

    /** Готовый список кандидатов для замены. Null означает, что полнота не установлена. */
    static List<String> completeMemberNames(DynamicFeatureAccess access)
    {
        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        try (var scope = BslStructureInsertCommentTypes.memberRefinementTypes(access))
        {
            List<TypeItem> types = BslStructureInsertCommentTypes.interactiveExpressionTypes(access.getSource(), environments);
            Set<String> names = new LinkedHashSet<>();
            DocumentedColumns documentation = null;
            if (hasSeparatelyCheckedProperties(access, types))
            {
                if (!(access.eResource() instanceof XtextResource resource))
                    return null;
                PropertyComposition composition = describeDynamicProperties(access.getSource(), access.getSource(), null,
                    types, resource, environments);
                if (composition == null || !composition.complete())
                    return null;
                names.addAll(composition.names());
                documentation = composition.documentedColumns();
            }
            else
            {
                if (!isMethodAccess(access))
                    types = diagnosticPropertyOwners(access, types);
                if (!refinedMemberListComplete(access, types))
                    return null;
            }

            addDeclaredMemberNames(names, access, types, environments, documentation);
            return List.copyOf(names);
        }
    }

    private static void addDeclaredMemberNames(Set<String> names, DynamicFeatureAccess access,
        List<TypeItem> types, Environments environments, DocumentedColumns documentation)
    {
        boolean method = isMethodAccess(access);
        List<TypeItem> owners = new ArrayList<>(types);
        Set<EObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < owners.size(); i++)
        {
            EObject resolved = EcoreUtil.resolve(owners.get(i), access);
            if (resolved == null || resolved.eIsProxy() || !seen.add(resolved))
                continue;
            if (resolved instanceof TypeSet set)
            {
                owners.addAll(set.types(access));
                continue;
            }
            if (!(resolved instanceof Type type) || type.getContextDef() == null)
                continue;
            ContextDef definition = type.getContextDef();
            List<? extends com._1c.g5.v8.dt.mcore.DuallyNamedElement> members =
                method ? definition.allMethods() : definition.allProperties();
            for (var member : members)
            {
                if (member.eIsProxy() || member instanceof Property property && BslLiteralValues.isPropertyNameTemplate(property)
                    || member instanceof Environmental available && available.environments() != null
                        && !available.environments().containsAny(environments))
                    continue;
                if (documentation != null && member instanceof Property property
                    && documentation.supersedes(property, access.eResource()))
                    continue;
                if (member.getName() != null)
                    names.add(member.getName());
                if (member.getNameRu() != null)
                    names.add(member.getNameRu());
            }
        }
    }

    private static boolean refinedMemberListComplete(DynamicFeatureAccess access, List<TypeItem> types)
    {
        boolean method = isMethodAccess(access);
        // Экспортные члены шаблонного типа зависят от конкретного объекта метаданных.
        if (types.isEmpty() || types.stream().map(McoreUtil::getTypeName)
            .anyMatch(name -> hasOpenMembers(name) || method && PlatformTemplateTypes.isTemplateName(name))
            || BslLiteralValues.hasArbitraryMemberReceiver(access.getSource())
            || !UnreadyCommonModule.unpreparedModuleNames(types).isEmpty())
            return false;
        List<Type> owners = new ArrayList<>();
        for (TypeItem item : types)
        {
            if (!method && BslTemplateTypes.hasCompleteSpreadsheetParameters(item))
                continue;
            if (!(EcoreUtil.resolve(item, access) instanceof Type type) || type.eIsProxy())
                return false;
            owners.add(type);
        }
        return method || incompletePropertyOwners(owners, access).isEmpty();
    }

    private static boolean hasOpenMembers(String name)
    {
        // Виртуальные наборы берут конкретные типы из индекса, который может быть ещё неполным.
        return name == null || "Arbitrary".equals(name) || BslReferenceObjectType.isVirtualSet(name) //$NON-NLS-1$
            || hasRuntimeDependentMembers(name);
    }

    private static java.util.List<?> unknownMemberReceiverTypes(FeatureAccess access, Object context)
    {
        if (context instanceof java.util.List<?> types)
            return types;
        if (context instanceof Environments environments && access instanceof DynamicFeatureAccess dynamic
            && dynamic.getSource() != null)
        {
            TypesComputer computer = typesComputer(access);
            if (computer != null)
            {
                var types = computer.computeTypes(dynamic.getSource(), environments);
                if (types != null)
                    return types;
            }
        }
        return java.util.List.of();
    }

    private static String formatUnknownMemberMessage(FeatureAccess access, String message, java.util.List<?> types)
    {
        String name = access.getName();
        if (message == null || name == null || name.isEmpty())
            return message;
        String stockPrefix = "Свойство (метод) объекта не обнаружено"; //$NON-NLS-1$
        if (!message.startsWith(stockPrefix))
            return "'" + name + "': " + message; //$NON-NLS-1$ //$NON-NLS-2$
        return formatMemberMessage(access, types, " не обнаружено" + message.substring(stockPrefix.length())); //$NON-NLS-1$
    }

    private static String formatMemberMessage(FeatureAccess access, List<?> types, String ending)
    {
        String member = isMethodAccess(access) ? "Метод" : "Свойство"; //$NON-NLS-1$ //$NON-NLS-2$
        return formatMemberMessage(access, types, member, ending);
    }

    private static String formatMemberMessage(FeatureAccess access, List<?> types, String member, String ending)
    {
        String name = access.getName();
        String nameSuffix = name == null || name.isEmpty() ? "" : " '" + name + "'"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        String typeName = MdTypeMapping.diagnosticTypeName(types);
        String typeSuffix = typeName == null || typeName.isBlank() ? "" : " '" + typeName + "'"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return member + nameSuffix + " объекта" + typeSuffix + ending; //$NON-NLS-1$
    }

    private static boolean hasRuntimeDependentMembers(String name)
    {
        return "CommonModule".equals(name) || "AddInObject".equals(name) || "ExternalDataProcessor".equals(name)
            || "ExternalReport".equals(name)
            || PlatformTemplateTypes.genericObjectTemplateName(name) != null
            || "ExternalDataProcessorObject".equals(name) || "ExternalReportObject".equals(name)
            || name != null && (name.startsWith("ExternalDataProcessorObject.") || name.startsWith("ExternalReportObject."));
    }

    private static boolean isClosedPropertyOwner(TypeItem type)
    {
        return BslQueryResultTypes.hasCompleteQueryParameters(type)
            || BslQueryResultTypes.hasCompleteQueryColumns(type)
            || StandardAttributeCollections.isComplete(type)
            || METADATA_MANAGERS.contains(java.util.Objects.toString(McoreUtil.getTypeName(type), ""))
            || type instanceof PropertyType property && isMetadataCollection(property.getName())
                && !property.getPropertyName().isEmpty();
    }

    private static boolean isMetadataCollection(String name)
    {
        return "MetadataObjectCollection".equals(name) || "MetadataObjectPropertyValueCollection".equals(name);
    }

    static void preferExpandedStandardAttributes(DynamicFeatureAccess access, List<TypeItem> types)
    {
        if (access == null || !StandardAttributeCollections.isAccess(access))
            return;

        if (types.stream().anyMatch(StandardAttributeCollections::isComplete))
            types.removeIf(type -> StandardAttributeCollections.COLLECTION.equals(McoreUtil.getTypeName(type))
                && !StandardAttributeCollections.isComplete(type));
    }

    /** Стандартные реквизиты общего ОбъектМетаданных — объединение шаблонов платформы. */
    private static final class StandardAttributeCollections
    {
        private static final String COLLECTION = "StandardAttributeDescriptions"; //$NON-NLS-1$
        // Только типы платформы из отдельного ResourceSet, без ссылок на модули и проекты.
        private static final Map<Version, Type> COMPLETE = new ConcurrentHashMap<>();

        static List<TypeItem> expand(List<TypeItem> types, DynamicFeatureAccess access)
        {
            if (!isAccess(access) || access.getSource() == null
                || !(access.eResource() instanceof XtextResource resource)
                || resource.getResourceServiceProvider() == null)
                return types;

            try
            {
                Environmental scope = EcoreUtil2.getContainerOfType(access, Environmental.class);
                TypesComputer computer = typesComputer(access);
                List<TypeItem> owners = scope == null || computer == null ? List.of()
                    : computer.computeTypes(access.getSource(), scope.environments());
                boolean generic = owners.stream().anyMatch(type -> "MetadataObject".equals(McoreUtil.getTypeName(type)) //$NON-NLS-1$
                    && !(type instanceof PropertyType property && !property.getPropertyName().isEmpty()));
                if (!generic)
                    return types;

                IRuntimeVersionSupport versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                if (versions == null)
                    return types;
                Version version = versions.getRuntimeVersionOrDefault(resource, Version.LATEST);
                Type complete = COMPLETE.get(version);
                if (complete == null)
                {
                    complete = load(version);
                    if (complete == null)
                        return types;
                    Type previous = COMPLETE.putIfAbsent(version, complete);
                    if (previous != null)
                        complete = previous;
                }
                List<TypeItem> result = new ArrayList<>(types);
                result.removeIf(type -> COLLECTION.equals(McoreUtil.getTypeName(type)));
                result.add(complete);
                return result;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return types;
            }
        }

        private static Type load(Version version)
        {
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            URI baseUri = provider == null ? null : provider.getUri(COLLECTION);
            if (baseUri == null)
                return null;
            Set<URI> resources = new LinkedHashSet<>();
            provider.collectResources(resources);
            List<URI> templates = resources.stream().filter(uri -> uri.lastSegment() != null
                && uri.lastSegment().endsWith("$" + COLLECTION + ".type")) //$NON-NLS-1$ //$NON-NLS-2$
                .sorted(Comparator.comparing(URI::toString)).toList();
            if (templates.isEmpty())
                return null;

            ResourceSet platform = new ResourceSetImpl();
            Type base = (Type)platform.getEObject(baseUri, true);
            Map<Pair<String, String>, Property> properties = new LinkedHashMap<>();
            for (URI uri : templates)
            {
                if (!(platform.getResource(uri, true).getContents().get(0) instanceof Type template)
                    || template.getParentType() != base || template.getContextDef() == null)
                    return null;
                for (Property property : template.getContextDef().getProperties())
                    // У планов счетов и журналов документов разные русские имена для Type.
                    properties.putIfAbsent(Tuples.create(property.getName(), property.getNameRu()), property);
            }
            Type complete = EcoreUtil.copy(base);
            complete.setParentType(base);
            var context = McoreFactory.eINSTANCE.createContextDefWithRefItem();
            context.setEnvironments(base.getContextDef().getEnvironments());
            context.getRefMethods().addAll(base.getContextDef().allMethods());
            context.getRefProperties().addAll(base.getContextDef().allProperties());
            context.getRefProperties().addAll(properties.values());
            complete.setContextDef(context);
            return complete;
        }

        static boolean isComplete(TypeItem type)
        {
            return type != null && COLLECTION.equals(McoreUtil.getTypeName(type)) && COMPLETE.containsValue(type);
        }

        private static boolean isAccess(DynamicFeatureAccess access)
        {
            String name = access.getName();
            return ("StandardAttributes".equalsIgnoreCase(name) || "СтандартныеРеквизиты".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                && !isMethodAccess(access);
        }

        /** Статическая проверка может остановиться на вызове, стоящем перед коллекцией. */
        static DynamicFeatureAccess missingInChain(DynamicFeatureAccess access, Environments environments,
            TypesComputer computer)
        {
            if (computer == null)
                return null;
            for (DynamicFeatureAccess part = access; part != null; part = precedingMember(part))
            {
                if (!(part.getSource() instanceof DynamicFeatureAccess collection) || !isAccess(collection)
                    || isMethodAccess(part) || part.getName() == null || part.getName().isEmpty())
                    continue;
                List<TypeItem> owners = computer.computeTypes(collection, environments);
                boolean complete = owners.stream().anyMatch(StandardAttributeCollections::isComplete)
                    && owners.stream().allMatch(item -> item instanceof Type type
                        && !type.eIsProxy() && type.getContextDef() != null
                        && !hasIncompletePropertyComposition(type, collection));
                String name = part.getName();
                boolean found = complete && owners.stream().map(Type.class::cast)
                    .flatMap(type -> type.getContextDef().allProperties().stream())
                    .anyMatch(property -> name.equalsIgnoreCase(property.getName())
                        || name.equalsIgnoreCase(property.getNameRu()));
                if (complete && !found)
                    return part;
            }
            return null;
        }
    }

    /**
     * Результат {@code ПолучитьМакет}. Неразрешённый прокси платформы не имеет контекста,
     * и без этого список свойств считается неполным: опечатка свойства пропускается, опечатка метода — нет.
     */
    private static boolean fixedTemplateDocument(String name)
    {
        return "SpreadsheetDocument".equals(name) || "TextDocument".equals(name) || "BinaryData".equals(name) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            || "ActiveDocumentShell".equals(name) || "HTMLDocumentShell".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "GeographicalSchema".equals(name) || "GraphicalSchema".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "DataCompositionSchema".equals(name) || "DataCompositionAppearanceTemplate".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Общий признак неполноты свойств для обращения через точку и строковый индекс. */
    static boolean hasIncompletePropertyComposition(Type type, EObject context)
    {
        String name = type == null ? null : McoreUtil.getTypeName(type);
        boolean incomplete;
        if (name == null)
            incomplete = true;
        else if (AbstractTypeMembers.NODE_LIST_CODES.containsKey(name))
            incomplete = !(context != null && context.eResource() instanceof XtextResource resource
                && NodeDocumentation.types(resource, type, AbstractTypeMembers.NODE_LIST_CODES.get(name)).complete());
        else if (isClosedPropertyOwner(type) || BslLiteralValues.isStyleCollectionType(name) || "PictureLib".equals(name) //$NON-NLS-1$
            || fixedTemplateDocument(name))
            incomplete = false;
        else if (AbstractTypeMembers.ABSTRACT_TYPE.equals(name))
            incomplete = !AbstractTypeMembers.verified;
        else
        {
            incomplete = hasRuntimeDependentMembers(name) || BslLiteralValues.hasUnresolvedPropertyTemplates(type, context);
        }
        return incomplete;
    }

    static Set<Type> incompletePropertyOwners(Collection<Type> types, EObject context)
    {
        Set<Type> incomplete = new LinkedHashSet<>();
        Set<String> refined = new HashSet<>();
        for (Type type : types)
            if (hasIncompletePropertyComposition(type, context))
                incomplete.add(type);
            else if (type instanceof PropertyType propertyType && !propertyType.getPropertyName().isEmpty())
                refined.add(McoreUtil.getTypeName(type));
        // EDT может вернуть отдельно общую декларацию типа и тот же тип с конкретным путём к объекту.
        incomplete.removeIf(type -> type.eClass() == McorePackage.Literals.TYPE
            && refined.contains(McoreUtil.getTypeName(type)));
        return incomplete;
    }

    private static boolean isPlatformNamingCollection(String name, EObject context)
    {
        if (context == null || !(context.eResource() instanceof XtextResource resource))
            return false;
        var services = resource.getResourceServiceProvider();
        if (services == null)
            return false;
        NamingCollectionServiceProvider collections = services.get(NamingCollectionServiceProvider.class);
        IRuntimeVersionSupport versions = services.get(IRuntimeVersionSupport.class);
        return collections != null && versions != null
            && collections.isNamingCollectionTypeName(name, versions.getRuntimeVersionOrDefault(resource, Version.LATEST));
    }

    /**
     * Цепочку уже проверяет статическая проверка
     * {@code BslJavaValidator.checkStaticFeatureAccessForUnknownLeftPart}. Её корень — обращение с типом,
     * для которого EDT ищет члены пользователя ({@code canHaveUserMethodOrProperty} того же валидатора):
     * набор типов, имя с квалификатором ({@code CatalogObject.Имя}), тип-менеджер метаданных или
     * {@code ConfigurationMetadataObject} (обращения к {@code Метаданные}). Тогда статическая проверка
     * сама доходит до верха цепочки и сообщает об отсутствующем члене, а динамическая только
     * продублировала бы пометку на том же слове: обе сообщают через {@code unknownLeftPart}.
     * Поэтому динамическая оставляет себе цепочки, в которые статическая не входит, — с корнем-вызовом
     * типа без квалификатора ({@code РеквизитФормыВЗначение(…).Товары.Реквизит}).
     */
    private static boolean staticallyChecked(DynamicFeatureAccess access, Environments environments,
        TypesComputer computer)
    {
        StaticFeatureAccess name = leftmostName(access);
        if (name == null)
            return false;
        java.util.List<TypeItem> declared;
        try
        {
            declared = computer.computeTypes(name, environments);
        }
        catch (RuntimeException exception)
        {
            return false;
        }
        for (TypeItem item : declared)
        {
            if (item instanceof TypeSet)
                return true;
            String typeName = McoreUtil.getTypeName(item);
            if (typeName != null && (typeName.indexOf('.') >= 0 || "ConfigurationMetadataObject".equals(typeName)
                || METADATA_MANAGERS_LOWER.contains(typeName.toLowerCase(java.util.Locale.ROOT))))
                return true;
        }
        return false;
    }

    /** Самое левое обращение цепочки; {@code null}, если цепочка начинается не с имени. */
    private static StaticFeatureAccess leftmostName(DynamicFeatureAccess access)
    {
        EObject current = access.getSource();
        for (int depth = 0; current != null && depth < 32; depth++)
        {
            if (current instanceof StaticFeatureAccess name)
                return name;
            if (current instanceof DynamicFeatureAccess part)
                current = part.getSource();
            else if (current instanceof Invocation invocation)
                current = invocation.getMethodAccess();
            else if (current instanceof IndexAccess index)
                current = index.getSource();
            else
                return null;
        }
        return null;
    }

    private static TypesComputer typesComputer(EObject object)
    {
        return object != null && object.eResource() instanceof XtextResource resource
            && resource.getResourceServiceProvider() != null
            ? resource.getResourceServiceProvider().get(TypesComputer.class) : null;
    }

    @Override
    public void earlyStartup()
    {
        installWeavingHook();
        if (woven)
            return;
        // Класс мог загрузиться до регистрации WeavingHook — тогда остаётся только агент.
        BslDocCommentDescriptionFix.registerExtraTransformer(
            new ProviderTransformer(), TARGET);
    }

    /** Строковая специализация ключа; общий Key соответствия сюда не попадает. */
    static boolean isStringKey(Property property)
    {
        return property != null && "Key".equals(property.getName()) //$NON-NLS-1$
            && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef context
            && context.eContainer() instanceof Type owner && "KeyAndValue".equals(owner.getName()) //$NON-NLS-1$
            && property.getTypes().size() == 1
            && "String".equals(com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(property.getTypes().get(0))); //$NON-NLS-1$
    }

    /** Окружения членов перечислений и преобразованных данных формы. */
    private static final class MemberEnvironments
    {
        /** {@code {окружение, элемент}} — штатное окружение или окружение типа-владельца. */
        static Object extend(Object[] args)
        {
            Object result = args[0];
            try
            {
                // AbstractUObjectConverterForDynamicTypes.changeEnvironmentsForCreatingType
                // сбрасывает Property.environments, но сохраняет ContextDef.environments исходного объекта.
                // Для клона данных формы наследуем окружение преобразованного типа, как задумано конвертером.
                if (result instanceof Environments environments
                    && args[1] instanceof com._1c.g5.v8.dt.mcore.ContextDef context
                    && context.eContainer() instanceof Type owner && owner.getCode() == -1
                    && owner.getName() != null && owner.getName().startsWith("FormData")) //$NON-NLS-1$
                {
                    Environments converted = owner.environments();
                    if (converted != null && !converted.isEmpty())
                        return converted;
                }
                // НомерСтроки строки табличной части копируется на ДанныеФормыЭлементКоллекции
                // вместе с окружением СтрокаТабличнойЧасти: тонкого клиента там нет, хотя у данных
                // формы свойство доступно. Проверки берут окружение типа данных формы (#1161).
                if (result instanceof Environments environments && args[1] instanceof Property property
                    && property.getCode() == 3005 && "LineNumber".equals(property.getName()) //$NON-NLS-1$
                    && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef context
                    && context.eContainer() instanceof Type owner
                    && "FormDataCollectionItem".equals(owner.getName())) //$NON-NLS-1$
                {
                    Environments ownerEnvironments = owner.environments();
                    if (ownerEnvironments != null && !ownerEnvironments.isEmpty()
                        && !environments.containsAll(ownerEnvironments))
                        return ownerEnvironments;
                }
                if (result instanceof Environments environments && args[1] instanceof Property property
                    && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef context
                    && context.eContainer() instanceof Type owner && owner.isSysEnum())
                {
                    Environments ownerEnvironments = owner.environments();
                    if (ownerEnvironments != null && !ownerEnvironments.isEmpty()
                        && !environments.containsAll(ownerEnvironments))
                        return ownerEnvironments;
                }
            }
            catch (RuntimeException exception)
            {
                // Остаётся штатное окружение.
            }
            return result;
        }
    }

    /** Интерактивный расчёт читает свойства напрямую из ContextDef. */
    static Property currentRowProperty(Property property, Type owner, Resource resource)
    {
        return CurrentRowDefinition.specialize(property, owner, resource);
    }

    /** Тип текущей строки из готового контекста получателя для анализатора и предложений EDT. */
    private static final class CurrentRowDefinition
    {
        private static final int PROPERTY_CODE = 7167;

        static Object members(Object result, Resource resource)
        {
            if (!(result instanceof Collection<?> members))
                return result;
            List<Object> updated = null;
            int index = 0;
            for (Object member : members)
            {
                if (member instanceof Triple<?, ?, ?> triple
                    && triple.getSecond() instanceof Collection<?> properties)
                {
                    Collection<?> specialized = FormItemTypes.withTableCommandBars(
                        specialize(properties, triple.getThird(), resource), triple.getThird(), resource, null);
                    if (specialized != properties)
                    {
                        if (updated == null)
                            updated = new ArrayList<>(members);
                        updated.set(index, Tuples.create(triple.getFirst(), specialized, triple.getThird()));
                    }
                }
                index++;
            }
            return updated == null ? result : updated;
        }

        static Object propertyPairs(Object result, Resource resource, String name)
        {
            if (!(result instanceof Collection<?> pairs))
                return result;
            List<Object> updated = null;
            int index = 0;
            for (Object item : pairs)
            {
                if (item instanceof Pair<?, ?> pair && pair.getFirst() instanceof Collection<?> properties)
                {
                    Collection<?> specialized = specialize(properties, pair.getSecond(), resource);
                    if (name != null)
                        specialized = FormItemTypes.withTableCommandBars(specialized, pair.getSecond(), resource, name);
                    if (specialized != properties)
                    {
                        if (updated == null)
                            updated = new ArrayList<>(pairs);
                        updated.set(index, Tuples.create(specialized, pair.getSecond()));
                    }
                }
                index++;
            }
            return updated == null ? result : updated;
        }

        private static Collection<?> specialize(Collection<?> properties, Object owner, Resource resource)
        {
            if (!(owner instanceof Type type) || !"FormTable".equals(type.getName())) //$NON-NLS-1$
                return properties;
            List<Object> updated = null;
            int index = 0;
            for (Object item : properties)
            {
                if (item instanceof Property property)
                {
                    Property specialized = specialize(property, type, resource);
                    if (specialized != property)
                    {
                        if (updated == null)
                            updated = new ArrayList<>(properties);
                        updated.set(index, specialized);
                    }
                }
                index++;
            }
            return updated == null ? properties : updated;
        }

        private static Property specialize(Property property, Type owner, Resource resource)
        {
            if (FormItemTypes.isCommandBarName(property.getName(), property.getNameRu()))
                return FormItemTypes.withTableCommandBarType(property, owner, resource);
            if (property.getCode() != PROPERTY_CODE || !"CurrentRow".equals(property.getName()) //$NON-NLS-1$
                || !"FormTable".equals(owner.getName())) //$NON-NLS-1$
                return property;
            try
            {
                // У копии FormTable контейнер типов принадлежит свойству элемента формы. EDT
                // записывает сам элемент в source при построении контекста (как для CurrentData).
                EObject container = owner.eContainer();
                Table table = container != null && container.eContainer() instanceof DerivedProperty itemProperty
                    && itemProperty.getSource() instanceof Table source ? source : null;
                DynamicListExtInfo list = dynamicList(table);
                List<TypeItem> types = list == null ? List.of() : keyTypes(list, resource);
                if (types.isEmpty())
                    types = platformType("Number", resource); //$NON-NLS-1$
                if (types.isEmpty() || property.getTypes().equals(types))
                    return property;
                DerivedProperty replacement = McoreFactory.eINSTANCE.createDerivedProperty();
                replacement.setName(property.getName());
                replacement.setNameRu(property.getNameRu());
                replacement.setCode(property.getCode());
                replacement.setReadable(property.isReadable());
                replacement.setWritable(property.isWritable());
                replacement.setEnvironments(new Environments(property.environments().toArray()));
                replacement.setSource(property instanceof DerivedProperty derived ? derived.getSource() : property);
                var typeContainer = McoreFactory.eINSTANCE.createTypeContainerRef();
                typeContainer.getTypes().addAll(types);
                replacement.setTypeContainer(typeContainer);
                return replacement;
            }
            catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return property;
            }
        }

        private static DynamicListExtInfo dynamicList(Table table)
        {
            var path = table == null ? null : table.getDataPath();
            if (path == null || path.getSegments().size() != 1)
                return null;
            for (DataPathReferredObject entry : path.getObjects())
                if (entry.getSegmentIdx() == 0 && !entry.isVirtual() && !entry.isIndex()
                    && entry.getObject() instanceof FormAttribute attribute
                    && attribute.getExtInfo() instanceof DynamicListExtInfo list)
                    return list;
            return null;
        }

        private static List<TypeItem> keyTypes(DynamicListExtInfo list, Resource resource)
        {
            DynamicListKeyType keyType = list.getKeyType();
            return switch (keyType == null ? DynamicListKeyType.AUTO : keyType)
            {
                case ROW_NUMBER -> List.of();
                case FIELD_VALUE -> keyFieldTypes(list);
                case ROW_KEY -> platformType("DynamicListRowKey", resource); //$NON-NLS-1$
                case AUTO ->
                {
                    var mainTable = list.getMainTable();
                    if (mainTable instanceof DbViewTableDef table && !table.eIsProxy())
                        yield mainTableKeyTypes(table);
                    if (mainTable != null || list.getKeyField().isEmpty())
                        yield List.of();
                    yield list.getKeyField().size() == 1 ? keyFieldTypes(list)
                        : platformType("DynamicListRowKey", resource); //$NON-NLS-1$
                }
            };
        }

        private static List<TypeItem> keyFieldTypes(DynamicListExtInfo list)
        {
            if (list.getKeyField().size() != 1)
                return List.of();
            String name = list.getKeyField().get(0);
            for (Object item : list.getFields())
                if (item instanceof DataCompositionSchemaDataSetField field && name.equalsIgnoreCase(field.getDataPath())
                    && field.getValueType() != null)
                    return List.copyOf(field.getValueType().getTypes());
            return List.of();
        }

        private static List<TypeItem> mainTableKeyTypes(DbViewTableDef table)
        {
            var objectDefinition = table.getDbObjectDef();
            if (objectDefinition != null)
            {
                var ref = objectDefinition.getRecordRefField();
                return ref == null || ref.getType() == null ? List.of() : List.copyOf(ref.getType().getTypes());
            }
            EObject metadata = table.getMdObject();
            if (metadata == null || metadata.eIsProxy())
                return List.of();
            BasicRegisterTypes types = null;
            if (metadata instanceof InformationRegister register)
                types = register.getProducedTypes();
            else if (metadata instanceof AccumulationRegister register)
                types = register.getProducedTypes();
            else if (metadata instanceof AccountingRegister register)
                types = register.getProducedTypes();
            else if (metadata instanceof CalculationRegister register)
                types = register.getProducedTypes();
            MdRecordKeyType key = types == null ? null : types.getRecordKeyType();
            TypeItem type = key == null ? null : key.getType();
            return type == null ? List.of() : List.of(type);
        }

        private static List<TypeItem> platformType(String name, Resource resource)
        {
            if (resource instanceof XtextResource xtext && xtext.getResourceServiceProvider() != null)
            {
                IRuntimeVersionSupport versions = xtext.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                if (versions != null)
                {
                    Version version = versions.getRuntimeVersionOrDefault(resource, Version.LATEST);
                    IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
                    if (provider != null && provider.<EObject>getProxy(name) instanceof TypeItem type)
                        return List.of(type);
                }
            }
            TypeItem type = FormItemTypes.platformType(name);
            return type == null ? List.of() : List.of(type);
        }
    }

    /** Исправление определения свойства структуры, общее для расчёта типов и документации EDT. */
    private static final class StructureKeyDefinition
    {
        static Object complete(Object[] args)
        {
            if (!(args[1] instanceof com._1c.g5.v8.dt.mcore.ContextDef context)
                || !(context.eContainer() instanceof Type owner) || !"KeyAndValue".equals(owner.getName())) //$NON-NLS-1$
                return args[0];
            @SuppressWarnings("unchecked")
            var properties = (org.eclipse.emf.common.util.EList<Property>)args[0];
            Property key = null;
            for (Property property : context.getProperties())
                if (isStringKey(property))
                    key = property;
            if (key == null)
                return properties;
            var result = new org.eclipse.emf.common.util.BasicEList<Property>();
            int removed = 0;
            for (Property property : properties)
            {
                if (property != key && "Key".equals(property.getName())) //$NON-NLS-1$
                {
                    // Специализация из $String_Arbitrary$KeyAndValue.type не имеет своего code.
                    // Код берём из унаследованного определения, а тип оставляем строковым.
                    if (key.getCode() == -1 && property.getCode() != -1)
                        key.setCode(property.getCode());
                    removed++;
                }
                else
                    result.add(property);
            }
            return removed == 0 ? properties : org.eclipse.emf.common.util.ECollections.unmodifiableEList(result);
        }
    }

    /**
     * Члены абстрактного типа «ОбъектМетаданных» ({@code MetadataObject}) — свойства и методы всех его
     * типов-наследников. Подмена в результате {@code ContextDefImpl.allProperties/allMethods}: тот же набор
     * видят автодополнение, проверки, подсказки и значения литералов. {@code BslUtil} вызывает
     * {@code allProperties/allMethods} у ссылочных контекстов. Для конкретного получателя из ответа такого
     * вызова исключаются члены посторонних наследников. Типы-наследники ищутся среди типов
     * платформы той же версии (имена начинаются с имени предка, принадлежность подтверждает цепочка
     * {@code getParentType()}).
     */
    private static final class AbstractTypeMembers
    {
        private static final String ABSTRACT_TYPE = "MetadataObject"; //$NON-NLS-1$
        // Коды страниц «СписокУзловDOM» и «СписокУзловHTML» в синтакс-помощнике.
        private static final Map<String, Integer> NODE_LIST_CODES = Map.of("DOMNode", 1060, "HTMLNode", 1764); //$NON-NLS-1$ //$NON-NLS-2$
        private static final java.util.Map<Type, java.util.List<java.lang.ref.WeakReference<Type>>> CHILDREN =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private static final ThreadLocal<Boolean> BUSY = new ThreadLocal<>();
        /** Типы-наследники найдены: набор членов {@code MetadataObject} полный, проверку членов можно включать. */
        private static volatile boolean verified;

        /**
         * Имя типа из списка открытых в {@code BslJavaValidator.unknownLeftPart}: то же имя — тип пропускается
         * (штатное поведение), другое — проверяется. {@code MetadataObject} проверяется, когда объединение членов
         * наследников подтверждено ({@link #verified}). Типы с динамическими ключами ({@code Структура}, строка
         * таблицы и т. п.) проверяются только для вызова метода: динамические у них ключи, а не методы. Метод
         * ли помечаемый элемент, определяется не по последнему обращению цепочки, а по самому помечаемому — части
         * с номером {@code index - 1}: в {@code Выборка.Поле.Выгрузить()} помечалось бы поле выборки.
         */
        static String validatorOpenType(Object typeName, Object access, Object parts, Object index, Object typeNames,
            Object receiverTypes)
        {
            String name = String.valueOf(typeName);
            boolean method = flaggedIsMethodCall(access, parts, index);
            boolean undefined = typeNames instanceof Collection<?> unknownTypes
                && unknownTypes.contains("Undefined"); //$NON-NLS-1$
            if (undefined)
                return name;
            // Состав членов анонимного общего модуля и внешнего объекта зависит от фактического получателя.
            if ("Structure".equals(name) && typeNames instanceof java.util.Collection<?> names) //$NON-NLS-1$
            {
                // Общая ветка именованных коллекций пропускает даже коллекцию с подтверждённым составом.
                if (!method && !names.isEmpty() && names.stream().allMatch(candidate ->
                    candidate instanceof String type && isColumnCollectionName(type)))
                    return (String)names.iterator().next();
                String incompleteType = names.stream().filter(String.class::isInstance).map(String.class::cast)
                    .filter(DynamicFeatureAccessComputerHook::hasRuntimeDependentMembers).findFirst().orElse(null);
                if (incompleteType != null)
                    return incompleteType;
            }
            // Член найден, но EDT считает его неизвестным: isUnknownDFAPart принимает любое DerivedProperty без
            // source за заглушку имени, которую поиск создаёт для неизвестного элемента коллекции. Такое же свойство
            // без source объявляет и контекст формы (ПодчиненныеЭлементы группы). Объявленное в ContextDef — не
            // заглушка: возвращается имя из набора типов — тип пропускается.
            if ("Structure".equals(name) && typeNames instanceof java.util.Collection<?> declared //$NON-NLS-1$
                && flaggedIsDeclaredDerivedProperty(parts, index))
            {
                for (Object candidate : declared)
                    if (candidate instanceof String text)
                        return text;
            }
            if ("Structure".equals(name) && typeNames instanceof java.util.Collection<?> names //$NON-NLS-1$
                && !method)
            {
                EObject context = access instanceof EObject object ? object : null;
                String member = parts instanceof List<?> chain && index instanceof Integer position
                    && position > 0 && position <= chain.size()
                    && chain.get(position - 1) instanceof FeatureAccess feature ? feature.getName() : null;
                Resource resource = context == null ? null : context.eResource();
                ResourceSet resources = resource == null ? null : resource.getResourceSet();
                Set<String> classifiedNames = new HashSet<>();
                List<Type> classifiedTypes = new ArrayList<>();
                if (receiverTypes instanceof java.util.List<?> types)
                    for (Object candidate : types)
                        if (candidate instanceof Type type)
                        {
                            String candidateName = McoreUtil.getTypeName(type);
                            // Строки проверяются в своей ветке по общему расчёту полноты колонок.
                            if (candidateName != null && names.contains(candidateName)
                                && !BslLiteralValues.isColumnRowName(candidateName))
                            {
                                Type owner = resolvePropertyOwner(type, resources);
                                classifiedNames.add(candidateName);
                                classifiedTypes.add(owner);
                            }
                        }
                for (Type incomplete : incompletePropertyOwners(classifiedTypes, context))
                    return McoreUtil.getTypeName(incomplete);
                for (Object candidate : names)
                    if (candidate instanceof String text && !classifiedNames.contains(text)
                        && !BslLiteralValues.isColumnRowName(text) && PlatformMemberTemplates.allowsUnknown(text, context, member))
                        return text;
            }
            // Шаблонный анонимный тип («СправочникОбъектИмяСправочника» от Справочники[Имя].СоздатьЭлемент()):
            // только свои члены, реквизиты зависят от имени, известного только при выполнении.
            if (method && "Structure".equals(name) && typeNames instanceof java.util.Collection<?> generic) //$NON-NLS-1$
                for (Object candidate : generic)
                    if (candidate instanceof String text && PlatformTemplateTypes.isTemplateName(text))
                        return text;
            // БиблиотекаКартинок: набор членов полный, EDT пропускает тип напрасно — проверяется всегда.
            if ("PictureLib".equals(name)) //$NON-NLS-1$
                return name + ".comfort-members-complete"; //$NON-NLS-1$
            if ("SequencesManager".equals(name))
                return name + ".comfort-members-complete";
            if (ABSTRACT_TYPE.equals(name))
                return verified ? name + ".comfort-members-merged" : name; //$NON-NLS-1$
            return method ? name + ".comfort-method-checked" : name; //$NON-NLS-1$
        }

        /** Резолвер модели EDT обрабатывает ссылки на типы через getEObject. */
        private static Type resolvePropertyOwner(Type type, ResourceSet resources)
        {
            if (!type.eIsProxy() || resources == null)
                return type;
            var uri = EcoreUtil.getURI(type);
            if (uri.fragment() == null)
                return type;
            try
            {
                if (resources.getEObject(uri, false) instanceof Type owner && !owner.eIsProxy())
                    return owner;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException failure)
            {
            }
            return type;
        }

        /** Единственный найденный член помечаемой части — свойство без source, объявленное в контексте типа. */
        private static boolean flaggedIsDeclaredDerivedProperty(Object parts, Object index)
        {
            if (!(parts instanceof java.util.List<?> list) || !(index instanceof Integer position)
                || position < 1 || position > list.size()
                || !(list.get(position - 1) instanceof com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess flagged))
                return false;
            var entries = flagged.getFeatureEntries();
            return entries.size() == 1
                && entries.get(0).getFeature() instanceof com._1c.g5.v8.dt.mcore.DerivedProperty property
                && property.getSource() == null
                && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef;
        }

        private static boolean flaggedIsMethodCall(Object access, Object parts, Object index)
        {
            Object flagged = parts instanceof java.util.List<?> list && index instanceof Integer position
                && position >= 1 && position <= list.size() ? list.get(position - 1) : access;
            if (flagged instanceof com._1c.g5.v8.dt.bsl.model.Invocation)
                return true;
            return flagged instanceof com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess dynamic
                && dynamic.eContainer() instanceof com._1c.g5.v8.dt.bsl.model.Invocation invocation
                && invocation.getMethodAccess() == dynamic;
        }

        /**
         * Список типов поиска методов: к абстрактному типу добавляются его наследники. Поиск метода берёт у типа
         * только собственные методы ({@code getMethods}), а не {@code allMethods}, где объединение уже сделано.
         */
        static Object withChildren(Object types, Object resource, Object memberName)
        {
            if (!(types instanceof java.util.Collection<?> list) || list.isEmpty() || list.size() > 32)
                return types;
            try
            {
                Type abstractType = null;
                for (Object candidate : list)
                    if (candidate instanceof TypeItem item
                        && EcoreUtil.resolve(item, (org.eclipse.emf.ecore.resource.Resource)resource) instanceof Type type
                        && ABSTRACT_TYPE.equals(type.getName()))
                    {
                        abstractType = type;
                        break;
                    }
                if (abstractType == null)
                    return types;
                java.util.List<Object> result = new java.util.ArrayList<>(list);
                // Одноимённый метод у наследников описан по-разному: у части платформа не отмечает возвращаемое
                // значение (ПолучитьИменаПредопределенных у планов счетов и видов расчёта). Если есть описания
                // со значением — остаются только они, иначе проверка видит «процедуру» вместо функции.
                java.util.List<Type> owners = new java.util.ArrayList<>();
                boolean anyReturns = false;
                for (Type child : children(abstractType))
                {
                    Method found = child.getContextDef() != null ? methodNamed(child, memberName) : null;
                    if (found == null)
                    {
                        if (memberName == null)
                            owners.add(child);
                        continue;
                    }
                    owners.add(child);
                    anyReturns |= found.isRetVal();
                }
                for (Type child : owners)
                {
                    Method found = memberName != null ? methodNamed(child, memberName) : null;
                    if (anyReturns && found != null && !found.isRetVal())
                        continue;
                    if (!result.contains(child))
                        result.add(child);
                }
                return result;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return types;
            }
        }

        /**
         * Список типов поиска свойства: к абстрактному типу добавляются наследники, объявляющие свойство с этим
         * именем. Поиск свойства берёт у типа только собственные свойства ({@code getProperties}), а не
         * {@code allProperties}, где объединение уже сделано.
         */
        static Object withPropertyOwners(Object types, Object resource, Object memberName)
        {
            if (!(memberName instanceof String name) || !(types instanceof java.util.Collection<?> list) || list.isEmpty()
                || list.size() > 32)
                return types;
            try
            {
                Type abstractType = abstractTypeIn(list, resource);
                if (abstractType == null)
                    return types;
                java.util.List<Object> result = null;
                for (Type child : children(abstractType))
                {
                    if (child.getContextDef() == null || list.contains(child))
                        continue;
                    for (Property property : child.getContextDef().getProperties())
                        if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                        {
                            if (result == null)
                                result = new java.util.ArrayList<>(list);
                            result.add(child);
                            break;
                        }
                }
                return result != null ? result : types;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return types;
            }
        }

        private static Type abstractTypeIn(java.util.Collection<?> list, Object resource)
        {
            for (Object candidate : list)
                if (candidate instanceof TypeItem item
                    && EcoreUtil.resolve(item, (org.eclipse.emf.ecore.resource.Resource)resource) instanceof Type type
                    && ABSTRACT_TYPE.equals(type.getName()))
                    return type;
            return null;
        }

        /** Расширяются только получатели текущего обращения. Сами выражения сохраняют тип узла. */
        static Object withNodeOwners(Object types, Object resource, Object memberName, boolean method)
        {
            if (!(types instanceof Collection<?> receivers) || !(resource instanceof XtextResource model))
                return types;
            List<Object> expanded = null;
            for (Object candidate : receivers)
            {
                if (!(candidate instanceof TypeItem item))
                    continue;
                String name = FormItemTypes.segmentOf(item);
                Integer collectionCode = name == null ? null : NODE_LIST_CODES.get(name);
                if (collectionCode == null)
                    continue;
                try
                {
                    if (!(EcoreUtil.resolve(item, model) instanceof Type owner) || owner.eIsProxy()
                        || !name.equals(owner.getName()))
                        continue;
                    // Общий член уже имеет штатную сигнатуру, в том числе тип узла и Неопределено.
                    if (memberName != null && declaresMember(owner, memberName, method))
                        continue;
                    List<Type> alternatives = NodeDocumentation.types(model, owner, collectionCode).types();
                    for (Type child : alternatives)
                    {
                        if (memberName != null && !declaresMember(child, memberName, method))
                            continue;
                        if (expanded == null)
                            expanded = new ArrayList<>(receivers);
                        if (!expanded.contains(child))
                            expanded.add(child);
                    }
                }
                catch (org.eclipse.core.runtime.OperationCanceledException canceled)
                {
                    throw canceled;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    // При недоступной модели оставляем штатные типы и уже найденные варианты.
                }
            }
            return expanded != null ? expanded : types;
        }

        private static boolean declaresMember(Type owner, Object memberName, boolean method)
        {
            if (method)
                return methodNamed(owner, memberName) != null;
            if (!(memberName instanceof String name) || owner.getContextDef() == null)
                return false;
            for (Property property : owner.getContextDef().getProperties())
                if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                    return true;
            return false;
        }

        private static Method methodNamed(Type type, Object memberName)
        {
            if (!(memberName instanceof String name) || type.getContextDef() == null)
                return null;
            for (Method method : type.getContextDef().getMethods())
                if (name.equalsIgnoreCase(method.getName()) || name.equalsIgnoreCase(method.getNameRu()))
                    return method;
            return null;
        }

        static Object properties(Object result, Object self)
        {
            return merge(result, self, true);
        }

        static Object methods(Object result, Object self)
        {
            return merge(result, self, false);
        }

        /** Свойства строки таблицы дописываются в список членов её коллекции колонок. */
        static Object rowColumnsOnCollection(Object result)
        {
            result = withoutColumnTemplates(result);
            if (!(result instanceof java.util.Collection<?> triples))
                return result;
            java.util.List<Object> output = new java.util.ArrayList<>();
            boolean changed = false;
            for (Object raw : triples)
            {
                if (!(raw instanceof Triple<?, ?, ?> triple) || !(triple.getThird() instanceof Type owner)
                    || !(triple.getSecond() instanceof java.util.Collection<?> existing))
                {
                    output.add(raw);
                    continue;
                }
                String typeName = McoreUtil.getTypeName(owner);
                if (!"ValueTableColumnCollection".equals(typeName) && !"ValueTreeColumnCollection".equals(typeName)) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    output.add(raw);
                    continue;
                }
                Type table = org.eclipse.xtext.EcoreUtil2.getContainerOfType(owner, Type.class);
                String tableName = table == null ? null : McoreUtil.getTypeName(table);
                if (!"ValueTable".equals(tableName) && !"ValueTree".equals(tableName)) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    output.add(raw);
                    continue;
                }
                com._1c.g5.v8.dt.mcore.TypeContainer rows = "ValueTree".equals(tableName) //$NON-NLS-1$
                    ? com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider
                        .getValueTreeCollectionElementType(table)
                    : table.getCollectionElementTypes();
                if (rows == null)
                {
                    output.add(raw);
                    continue;
                }
                java.util.List<Property> properties = new java.util.ArrayList<>();
                java.util.Set<String> present = new java.util.HashSet<>();
                Property template = null;
                for (Object item : existing)
                    if (item instanceof Property property)
                    {
                        properties.add(property);
                        if (template == null && property.getTypeContainer() != null)
                            template = property;
                        if (property.getName() != null)
                            present.add(property.getName().toLowerCase(java.util.Locale.ROOT));
                    }
                boolean grew = false;
                for (TypeItem rowItem : rows.allTypes())
                {
                    EObject resolved = rowItem != null && rowItem.eIsProxy() ? EcoreUtil.resolve(rowItem, table) : rowItem;
                    if (!(resolved instanceof Type row) || row.eIsProxy() || row.getContextDef() == null)
                        continue;
                    for (Property property : row.getContextDef().getProperties())
                    {
                        if (property.getName() == null || BslLiteralValues.isPropertyNameTemplate(property)
                            || !present.add(property.getName().toLowerCase(java.util.Locale.ROOT)))
                            continue;
                        com._1c.g5.v8.dt.mcore.DerivedProperty member = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE
                            .createDerivedProperty();
                        member.setName(property.getName());
                        member.setNameRu(property.getNameRu() == null ? property.getName() : property.getNameRu());
                        member.setReadable(true);
                        if (template != null && template.getTypeContainer() != null)
                            member.setTypeContainer(EcoreUtil.copy(template.getTypeContainer()));
                        properties.add(member);
                        grew = true;
                    }
                }
                if (!grew)
                {
                    output.add(raw);
                    continue;
                }
                changed = true;
                output.add(org.eclipse.xtext.util.Tuples.create(triple.getFirst(), properties, owner));
            }
            return changed ? output : result;
        }

        /**
         * Результат {@code getAllMethodAndProperties}: тройки {@code {методы, свойства, тип}}. Члены абстрактного
         * типа, объявленные в типах-наследниках, переносятся в тройки этих наследников — подпись «~ Владелец» в
         * списке и подсказка берут тип из тройки. Одноимённый член у нескольких наследников попадает в тройку каждого:
         * штатное группирование по имени подписывает его перечнем владельцев.
         */
        @SuppressWarnings("unchecked")
        static Object byOwner(Object result)
        {
            result = rowColumnsOnCollection(result);
            if (!(result instanceof java.util.Collection<?> triples))
                return result;
            try
            {
                Set<String> completeSpreadsheetCollections = BslTemplateTypes.completeSpreadsheetCollectionNames(
                    triples.stream().filter(raw -> raw instanceof Triple<?, ?, ?> triple && triple.getThird() instanceof Type)
                        .map(raw -> (TypeItem)((Triple<?, ?, ?>)raw).getThird()));
                java.util.List<Object> output = new java.util.ArrayList<>();
                boolean changed = false;
                for (Object raw : triples)
                {
                    if (!(raw instanceof Triple<?, ?, ?> triple) || !(triple.getThird() instanceof Type owner))
                    {
                        output.add(raw);
                        continue;
                    }
                    if (!ABSTRACT_TYPE.equals(owner.getName()))
                    {
                        if (BslTemplateTypes.isPlatformSpreadsheetCollectionFallback(owner, completeSpreadsheetCollections))
                        {
                            changed = true;
                            continue;
                        }
                        Triple<?, ?, ?> filtered = withoutForeignMembers(triple, owner);
                        output.add(filtered);
                        changed |= filtered != triple;
                        continue;
                    }
                    java.util.List<Type> children = children(owner);
                    java.util.Set<Type> childSet = new java.util.HashSet<>(children);
                    java.util.List<Method> keptMethods = new java.util.ArrayList<>();
                    java.util.List<Property> keptProperties = new java.util.ArrayList<>();
                    java.util.Map<Type, java.util.List<Method>> methodsOf = new java.util.LinkedHashMap<>();
                    java.util.Map<Type, java.util.List<Property>> propertiesOf = new java.util.LinkedHashMap<>();
                    for (Object item : (java.util.Collection<Object>)triple.getFirst())
                    {
                        Method method = (Method)item;
                        if (!childSet.contains(containerType(method)))
                        {
                            keptMethods.add(method);
                            continue;
                        }
                        for (Type child : children)
                            if (child.getContextDef() != null)
                                for (Method own : child.getContextDef().getMethods())
                                    if (sameRussianName(own, method))
                                        methodsOf.computeIfAbsent(child, k -> new java.util.ArrayList<>()).add(own);
                    }
                    for (Object item : (java.util.Collection<Object>)triple.getSecond())
                    {
                        Property property = (Property)item;
                        if (!childSet.contains(containerType(property)))
                        {
                            keptProperties.add(property);
                            continue;
                        }
                        for (Type child : children)
                            if (child.getContextDef() != null)
                                for (Property own : child.getContextDef().getProperties())
                                    if (sameRussianName(own, property))
                                        propertiesOf.computeIfAbsent(child, k -> new java.util.ArrayList<>()).add(own);
                    }
                    if (methodsOf.isEmpty() && propertiesOf.isEmpty())
                    {
                        output.add(raw);
                        continue;
                    }
                    changed = true;
                    if (!keptMethods.isEmpty() || !keptProperties.isEmpty())
                        output.add(org.eclipse.xtext.util.Tuples.create(keptMethods, keptProperties, owner));
                    java.util.Set<Type> ordered = new java.util.LinkedHashSet<>(methodsOf.keySet());
                    ordered.addAll(propertiesOf.keySet());
                    for (Type child : ordered)
                        output.add(org.eclipse.xtext.util.Tuples.create(
                            methodsOf.getOrDefault(child, java.util.List.<Method>of()),
                            propertiesOf.getOrDefault(child, java.util.List.<Property>of()), child));
                }
                return changed ? output : result;
            }
            catch (RuntimeException exception)
            {
                return result;
            }
        }

        private static java.util.List<String> propertyNames(Triple<?, ?, ?> members)
        {
            return members.getSecond() instanceof Collection<?> properties
                ? properties.stream().filter(Property.class::isInstance).map(Property.class::cast)
                    .map(Property::getName).toList()
                : java.util.List.of();
        }

        private static java.util.List<String> methodNames(Triple<?, ?, ?> members)
        {
            return members.getFirst() instanceof Collection<?> methods
                ? methods.stream().filter(Method.class::isInstance).map(Method.class::cast)
                    .map(Method::getName).toList()
                : java.util.List.of();
        }

        private static java.util.List<String> contextPropertyNames(ContextDef context, boolean all)
        {
            if (context == null)
                return java.util.List.of();
            var properties = all ? context.allProperties() : context.getProperties();
            return properties.stream().map(Property::getName).toList();
        }

        private static java.util.List<String> contextMethodNames(ContextDef context, boolean all)
        {
            if (context == null)
                return java.util.List.of();
            var methods = all ? context.allMethods() : context.getMethods();
            return methods.stream().map(Method::getName).toList();
        }

        /** У конкретного получателя сохраняются собственный и штатные ссылочные контексты EDT. */
        private static Triple<?, ?, ?> withoutForeignMembers(Triple<?, ?, ?> triple, Type owner)
        {
            ContextDef context = owner.getContextDef();
            if (context == null || !(triple.getFirst() instanceof Collection<?> methods)
                || !(triple.getSecond() instanceof Collection<?> properties))
                return triple;

            var references = context.allRefContextDefs();
            for (ContextDef reference : references)
            {
                if (!(reference.eContainer() instanceof Type base) || !ABSTRACT_TYPE.equals(base.getName()))
                    continue;

                Set<ContextDef> foreignContexts = new HashSet<>();
                for (Type child : children(base))
                    foreignContexts.add(child.getContextDef());
                foreignContexts.remove(null);
                foreignContexts.remove(context);
                foreignContexts.removeAll(references);

                var keptMethods = methods.stream().filter(member -> belongsToReceiver(member, foreignContexts)).toList();
                var keptProperties = properties.stream().filter(member -> belongsToReceiver(member, foreignContexts)).toList();
                return methods.size() == keptMethods.size() && properties.size() == keptProperties.size() ? triple
                    : Tuples.create(keptMethods, keptProperties, owner);
            }
            return triple;
        }

        private static boolean belongsToReceiver(Object member, Set<ContextDef> foreignContexts)
        {
            return !(member instanceof EObject object) || !foreignContexts.contains(object.eContainer());
        }

        private static Type containerType(EObject member)
        {
            EObject container = member.eContainer();
            return container != null && container.eContainer() instanceof Type type ? type : null;
        }

        private static boolean sameRussianName(com._1c.g5.v8.dt.mcore.DuallyNamedElement left,
            com._1c.g5.v8.dt.mcore.DuallyNamedElement right)
        {
            String name = left.getNameRu();
            return left == right || name != null && !name.isEmpty() && name.equalsIgnoreCase(right.getNameRu());
        }

        @SuppressWarnings("unchecked")
        private static Object merge(Object result, Object self, boolean properties)
        {
            if (!(self instanceof com._1c.g5.v8.dt.mcore.ContextDef context)
                || !(context.eContainer() instanceof Type owner)
                || BUSY.get() != null || !(result instanceof java.util.List<?> own))
                return result;
            if (!ABSTRACT_TYPE.equals(owner.getName()))
                return result;
            BUSY.set(Boolean.TRUE);
            try
            {
                java.util.List<Type> children = children(owner);
                if (children.isEmpty())
                    return result;
                java.util.Set<String> names = new java.util.HashSet<>();
                for (Object item : own)
                    names.add(russianNameKey((com._1c.g5.v8.dt.mcore.DuallyNamedElement)item));
                java.util.List<Object> merged = new java.util.ArrayList<>((java.util.List<Object>)own);
                for (Type child : children)
                {
                    com._1c.g5.v8.dt.mcore.ContextDef def = child.getContextDef();
                    if (def == null)
                        continue;
                    for (com._1c.g5.v8.dt.mcore.DuallyNamedElement member : properties
                        ? (java.util.List<? extends com._1c.g5.v8.dt.mcore.DuallyNamedElement>)def.getProperties()
                        : (java.util.List<? extends com._1c.g5.v8.dt.mcore.DuallyNamedElement>)def.getMethods())
                    {
                        String memberKey = russianNameKey(member);
                        if (memberKey == null || names.add(memberKey))
                        {
                            merged.add(member);
                            continue;
                        }
                        // Описание со значением заменяет описание-процедуру того же метода у другого наследника
                        if (!properties && member instanceof Method method && method.isRetVal())
                            for (int index = own.size(); index < merged.size(); index++)
                                if (merged.get(index) instanceof Method kept && !kept.isRetVal()
                                    && memberKey.equals(russianNameKey(kept)))
                                    merged.set(index, member);
                    }
                }
                // Штатный allMethods возвращает EList; BslUtil.allMethods — изменяемый список, его так и оставляем.
                return result instanceof org.eclipse.emf.common.util.EList
                    ? new org.eclipse.emf.common.util.DelegatingEList.UnmodifiableEList<>(merged) : merged;
            }
            catch (RuntimeException exception)
            {
                return result;
            }
            finally
            {
                BUSY.remove();
            }
        }

        private static String russianNameKey(com._1c.g5.v8.dt.mcore.DuallyNamedElement member)
        {
            String name = member.getNameRu();
            return name == null || name.isEmpty() ? null : name.toLowerCase(Locale.ROOT);
        }

        private static java.util.List<Type> children(Type owner)
        {
            java.util.List<java.lang.ref.WeakReference<Type>> cached = CHILDREN.get(owner);
            if (cached != null)
            {
                java.util.List<Type> live = new java.util.ArrayList<>(cached.size());
                for (java.lang.ref.WeakReference<Type> reference : cached)
                {
                    Type type = reference.get();
                    if (type == null)
                    {
                        live = null;
                        break;
                    }
                    live.add(type);
                }
                if (live != null)
                    return live;
            }
            java.util.List<Type> found = find(owner);
            verified = verified || !found.isEmpty();
            java.util.List<java.lang.ref.WeakReference<Type>> references = new java.util.ArrayList<>(found.size());
            for (Type type : found)
                references.add(new java.lang.ref.WeakReference<>(type));
            CHILDREN.put(owner, references);
            return found;
        }

        private static java.util.List<Type> find(Type owner)
        {
            java.util.List<Type> found = new java.util.ArrayList<>();
            URI ownerUri = EcoreUtil.getURI(owner);
            com._1c.g5.v8.dt.platform.IEObjectProvider provider = null;
            for (com._1c.g5.v8.dt.platform.version.Version version
                : com._1c.g5.v8.dt.platform.version.Version.getPlatformSupportVersions())
            {
                com._1c.g5.v8.dt.platform.IEObjectProvider candidate = com._1c.g5.v8.dt.platform.IEObjectProvider.Registry.INSTANCE
                    .get(com._1c.g5.v8.dt.mcore.McorePackage.Literals.TYPE_ITEM, version);
                org.eclipse.xtext.resource.IEObjectDescription description = candidate != null
                    ? candidate.getEObjectDescription(owner.getName()) : null;
                if (description != null && ownerUri.equals(EcoreUtil.getURI(description.getEObjectOrProxy())))
                {
                    provider = candidate;
                    break;
                }
            }
            if (provider == null)
                return found;
            String prefix = owner.getName().toLowerCase(java.util.Locale.ROOT);
            for (org.eclipse.xtext.resource.IEObjectDescription description : provider.getEObjectDescriptions(
                d -> d.getName() != null && d.getName().toString().length() > prefix.length()
                    && d.getName().toString().toLowerCase(java.util.Locale.ROOT).startsWith(prefix)))
            {
                if (EcoreUtil.resolve(description.getEObjectOrProxy(), owner) instanceof Type child
                    && child != owner && descends(child, owner))
                    found.add(child);
            }
            return found;
        }

        private static boolean descends(Type type, Type owner)
        {
            TypeItem current = type.getParentType();
            for (int depth = 0; current != null && depth < 32; depth++)
            {
                if (!(EcoreUtil.resolve(current, owner) instanceof Type parent))
                    return false;
                if (parent == owner)
                    return true;
                current = parent.getParentType();
            }
            return false;
        }
    }

    /** Типы элементов берутся из одноимённого раздела документации версии проекта (#1189). */
    private static final class NodeDocumentation
    {
        private static final Pattern TYPE_LINK = Pattern.compile(
            "\\bhref\\s*=\\s*[\"'](?:[^\"']*/)?(SyntaxHelperContext/[^\"']+)[\"']"); //$NON-NLS-1$
        private static final Map<PageKey, List<String>> NAMES = new ConcurrentHashMap<>();
        private static final Set<PageKey> LOADING = ConcurrentHashMap.newKeySet();

        private record PageKey(Version version, int collectionCode) {}

        private record NodeTypes(List<Type> types, boolean complete) {}

        static NodeTypes types(XtextResource resource, Type owner, int collectionCode)
        {
            IRuntimeVersionSupport versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
            Version version = versions.getRuntimeVersionOrDefault(resource, Version.LATEST);
            List<String> names = names(new PageKey(version, collectionCode));
            if (names.isEmpty())
                return new NodeTypes(List.of(), false);
            IEObjectProvider platform = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            List<Type> resolved = new ArrayList<>();
            for (String name : names)
            {
                var description = platform == null ? null : platform.getEObjectDescription(name);
                if (description != null && EcoreUtil.resolve(description.getEObjectOrProxy(), owner) instanceof Type child
                    && !child.eIsProxy())
                    resolved.add(child);
            }
            return new NodeTypes(resolved, resolved.size() == names.size());
        }

        private static List<String> names(PageKey key)
        {
            List<String> cached = NAMES.get(key);
            if (cached != null)
                return cached;
            if (Display.getCurrent() == null && !BslStructureInsertCommentTypes.interactiveTypesActive())
            {
                List<String> loaded = NAMES.computeIfAbsent(key, NodeDocumentation::readNames);
                return loaded == null ? List.of() : loaded;
            }
            if (LOADING.add(key))
                Job.createSystem("Комфорт: документация списка узлов", monitor ->
                {
                    try
                    {
                        NAMES.computeIfAbsent(key, NodeDocumentation::readNames);
                    }
                    finally
                    {
                        LOADING.remove(key);
                    }
                }).schedule();
            return List.of();
        }

        private static List<String> readNames(PageKey key)
        {
            try
            {
                if (!(BslSyntaxAssist.injected(PlatformDocProvider.class.getName()) instanceof PlatformDocProvider docs))
                    return null;
                Version version = key.version();
                var tree = docs.getTree(version);
                var collection = tree.getNode(PlatformDocTreeNodeShortId.fromType(key.collectionCode()));
                String html = collection == null ? null : docs.loadPage(collection.getPath(), version, "ru") //$NON-NLS-1$
                    .getValue(PlatformDocPage.COLLECTION_ELEMENTS);
                Set<String> names = new LinkedHashSet<>();
                if (html != null)
                {
                    var links = TYPE_LINK.matcher(html);
                    while (links.find())
                    {
                        var node = tree.getNode(links.group(1));
                        if (node != null && node.getId() != null && node.getId().getObjectType() == PlatformDocTreeNodeId.OBJECT
                            && node.getId().getSubObjectType() == 0 && node.getElementName(false) != null)
                            names.add(node.getElementName(false));
                    }
                }
                return List.copyOf(names);
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (IOException | RuntimeException | LinkageError failure)
            {
                return null;
            }
        }
    }

    /**
     * Дополнения ИР к шаблонным членам. Именованные коллекции подключаются к штатному реестру EDT:
     * поиск свойства создаёт DerivedProperty с введённым именем и типами элементов коллекции.
     * КомандыФормы включены для имён, добавляемых при выполнении: генерация EDT знает только команды формы.
     * COMОбъект уже допускает произвольные обращения в штатном валидаторе, тип значения неизвестен.
     */
    private static final class SpecialMemberTemplates
    {
        /**
         * FormItemPropertyContextDefInferrer создаёт типы коллекций внутри свойств конкретной формы,
         * ссылаясь из их контекста на платформенный контекст. Унаследованный ControlName — шаблон,
         * а не элемент этой формы. Убираем его и из соседних платформенных списков того же типа,
         * а для всех элементов формы — также из контекстов её дочерних коллекций FormItems.
         * Поиск динамических имён остаётся штатным.
         */
        static Object withoutGenericFormItems(Object result)
        {
            if (!(result instanceof Collection<?> triples))
                return result;
            java.util.Set<String> concreteCollections = new java.util.HashSet<>();
            for (Object raw : triples)
            {
                if (!(raw instanceof Triple<?, ?, ?> triple) || !(triple.getThird() instanceof Type owner))
                    continue;
                String name = owner.getName();
                if (!isFormItemCollection(name))
                    continue;
                try
                {
                    if (EcoreUtil2.getContainerOfType(owner, com._1c.g5.v8.dt.form.model.Form.class) != null)
                        concreteCollections.add(name);
                }
                catch (BmAssertionException missingContainer)
                {
                    // При записи формы BM может снять контейнер типа, пока список ещё содержит этот тип.
                }
            }
            if (concreteCollections.isEmpty())
                return result;
            java.util.List<Object> output = new java.util.ArrayList<>();
            boolean changed = false;
            for (Object raw : triples)
            {
                if (!(raw instanceof org.eclipse.xtext.util.Triple<?, ?, ?> triple)
                    || !(triple.getThird() instanceof Type owner)
                    || !concreteCollections.contains(owner.getName())
                    || !(triple.getSecond() instanceof Collection<?> properties))
                {
                    output.add(raw);
                    continue;
                }
                java.util.List<Object> kept = new java.util.ArrayList<>();
                for (Object item : properties)
                {
                    if (item instanceof Property property && "ControlName".equals(property.getName()) //$NON-NLS-1$
                        && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef context
                        && context.eContainer() instanceof Type declaration
                        && isFormItemCollection(FormItemTypes.segmentOf(declaration)))
                        continue;
                    kept.add(item);
                }
                if (kept.size() == properties.size())
                    output.add(raw);
                else
                {
                    changed = true;
                    output.add(org.eclipse.xtext.util.Tuples.create(triple.getFirst(), kept, owner));
                }
            }
            return changed ? output : result;
        }

        /** Платформенный образец имени не является свойством конкретной коллекции метаданных. */
        static Object withoutMetadataNameTemplate(Object result)
        {
            if (!(result instanceof Collection<?> triples))
                return result;
            java.util.List<Object> output = new java.util.ArrayList<>();
            int removed = 0;
            for (Object raw : triples)
            {
                if (!(raw instanceof org.eclipse.xtext.util.Triple<?, ?, ?> triple)
                    || !(triple.getSecond() instanceof Collection<?> properties))
                {
                    output.add(raw);
                    continue;
                }
                java.util.List<Object> kept = new java.util.ArrayList<>();
                for (Object item : properties)
                {
                    if (item instanceof Property property
                        && "MetadataDescriptionObjectName".equals(property.getName())
                        && property.eContainer() instanceof com._1c.g5.v8.dt.mcore.ContextDef context
                        && context.eContainer() instanceof Type declaration
                        && "MetadataObjectCollection".equals(declaration.getName())
                        && EcoreUtil.getURI(declaration).isPlatformPlugin())
                    {
                        removed++;
                        continue;
                    }
                    kept.add(item);
                }
                output.add(kept.size() == properties.size() ? raw
                    : org.eclipse.xtext.util.Tuples.create(triple.getFirst(), kept, triple.getThird()));
            }
            return removed == 0 ? result : output;
        }

        private static boolean isFormItemCollection(String name)
        {
            return "FormAllItems".equals(name) || "FormItems".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static final java.util.Map<String, java.util.List<String>> COLLECTIONS = java.util.Map.of(
            "FormCommands", java.util.List.of("FormCommand"), //$NON-NLS-1$ //$NON-NLS-2$
            "PanelPages", java.util.List.of("PanelPage"), //$NON-NLS-1$ //$NON-NLS-2$
            "CustomFields", java.util.List.of("CustomField"), //$NON-NLS-1$ //$NON-NLS-2$
            "DataCompositionSchemaDataSets", java.util.List.of("DataCompositionSchemaDataSetQuery", //$NON-NLS-1$ //$NON-NLS-2$
                "DataCompositionSchemaDataSetObject", "DataCompositionSchemaDataSetUnion"), //$NON-NLS-1$ //$NON-NLS-2$
            "DataCompositionTemplateDataSets", java.util.List.of("DataCompositionTemplateDataSetQuery", //$NON-NLS-1$ //$NON-NLS-2$
                "DataCompositionTemplateDataSetObject", "DataCompositionTemplateDataSetUnion"), //$NON-NLS-1$ //$NON-NLS-2$
            "DataCompositionSchemaParameters", java.util.List.of("DataCompositionSchemaParameter"), //$NON-NLS-1$ //$NON-NLS-2$
            "FilterSettings", java.util.List.of("FilterItemControl"), //$NON-NLS-1$ //$NON-NLS-2$
            "DataCompositionSettingsVariants", java.util.List.of("DataCompositionSettingsVariant")); //$NON-NLS-1$ //$NON-NLS-2$

        /** {штатный реестр, версия}; вызывается до помещения реестра в кэш NamingCollectionServiceProvider. */
        static Object namingCollections(Object[] args)
        {
            if (!(args[0] instanceof java.util.Map<?, ?> original) || !(args[1] instanceof Version version))
                return args[0];
            java.util.Map<Object, Object> result = new java.util.HashMap<>(original);
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            if (provider == null)
                return args[0];
            for (var rule : COLLECTIONS.entrySet())
            {
                if (original.containsKey(rule.getKey()))
                    continue;
                if (provider.getEObjectDescription(rule.getKey()) == null)
                    continue; // Тип отсутствует в этой версии платформы.
                java.util.List<URI> elements = new java.util.ArrayList<>();
                for (String name : rule.getValue())
                {
                    var description = provider.getEObjectDescription(name);
                    if (description != null)
                        elements.add(EcoreUtil.getURI(description.getEObjectOrProxy()));
                }
                if (elements.size() == rule.getValue().size())
                    result.put(rule.getKey(), java.util.List.copyOf(elements));
            }
            return result;
        }


    }

    /** Дополняет источник найденного свойства, сохраняя штатный список результата. */
    static Object traceProperty(Object[] args)
    {
        completeGenericFilterSource(args);
        return args[0];
    }

    private static void completeGenericFilterSource(Object[] args)
    {
        if (!(args[0] instanceof Collection<?> found) || found.isEmpty()
            || !(args[1] instanceof Collection<?> types) || !(args[3] instanceof Resource resource))
            return;
        for (Object raw : types)
        {
            if (!(raw instanceof TypeItem item) || !isGenericFilter(item))
                continue;
            if (!(EcoreUtil.resolve(item, resource) instanceof Type type) || type.getContextDef() == null)
                continue;
            for (Property template : type.getContextDef().allProperties())
            {
                if (!template.isDependsOnMetadata() || !"FilterElementName".equals(template.getName())) //$NON-NLS-1$
                    continue;
                for (Object entry : found)
                    if (entry instanceof com._1c.g5.v8.dt.bsl.model.FeatureEntry feature
                        && feature.getFeature() instanceof DerivedProperty property && property.getSource() == null)
                    {
                        property.setSource(template);
                    }
                return;
            }
        }
    }

    private static boolean isGenericFilter(TypeItem item)
    {
        URI uri = EcoreUtil.getURI(item);
        return uri != null
            && uri.toString().startsWith("platform:/plugin/com._1c.g5.v8.dt.platform_v") //$NON-NLS-1$
            && "Filter.type".equals(uri.lastSegment()); //$NON-NLS-1$
    }

    /**
     * В модели платформы {@code УдалениеОбъекта.Ссылка} указывает на {@code AnyRef} в {@code TypeSets/Md},
     * а набор с базовыми типами ссылок зарегистрирован в {@code TypeSets/AnyRef}. Добавляем его к поиску
     * методов, чтобы EDT сама разрешила платформенные методы с учётом окружения вызова.
     */
    private static Object withPlatformAnyRef(Object types, Object resource)
    {
        if (!(types instanceof Collection<?> receivers) || !(resource instanceof XtextResource module)
            || module.getResourceServiceProvider() == null)
            return types;
        for (Object receiver : receivers)
            if (receiver instanceof TypeSet set && isAnyRef(set))
            {
                try
                {
                    var versions = module.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                    Version version = versions.getRuntimeVersionOrDefault(module, Version.LATEST);
                    IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM,
                        version);
                    var description = provider == null ? null : provider.getEObjectDescription(ANY_REF);
                    if (description == null)
                        return types;
                    if (!(EcoreUtil.resolve(description.getEObjectOrProxy(), module) instanceof TypeSet platformSet)
                        || platformSet.eIsProxy() || platformSet.getBaseTypes().isEmpty()
                        || receivers.contains(platformSet))
                        return types;
                    List<Object> result = new ArrayList<>(receivers);
                    result.add(platformSet);
                    return result;
                }
                catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
                {
                    throw canceled;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    return types;
                }
            }
        return types;
    }

    private static boolean isAnyRef(TypeSet set)
    {
        URI uri = EcoreUtil.getURI(set);
        return "v8".equals(uri.scheme()) && "/AnyRef".equals(uri.fragment()) //$NON-NLS-1$ //$NON-NLS-2$
            || ANY_REF.equals(McoreUtil.getTypeName(set));
    }

    /**
     * Вызов из инструментированного {@code TypeSetMethodProvider.get} перед возвратом:
     * {@code {найденное, typeSet, context, имя}}. Возвращает дополненный результат.
     */
    @SuppressWarnings("unchecked")
    static Object typeSetMethods(Object[] args)
    {
        Object result = args[0];
        try
        {
            if (!(result instanceof Collection<?> found) || !found.isEmpty()
                || !(args[1] instanceof TypeSet set) || !(args[3] instanceof String name))
                return result;
            var producer = BslEditorHyperlinkHook.typeProducer(set);
            if (!(producer instanceof DefinedType) && !(producer instanceof ChartOfCharacteristicTypes))
                return result;
            EObject context = args[2] instanceof EObject object ? object : null;
            Collection<Object> methods = (Collection<Object>)found;
            for (TypeItem item : set.types(context))
            {
                if (!(item instanceof Type type) || type.getContextDef() == null)
                    continue;
                for (Method method : type.getContextDef().allMethods())
                    if ((name.equalsIgnoreCase(method.getName()) || name.equalsIgnoreCase(method.getNameRu()))
                        && !methods.contains(method))
                        methods.add(method);
            }
        }
        catch (RuntimeException exception)
        {
            // Не удалось добрать — остаётся штатный результат EDT.
        }
        return result;
    }

    private static final class ProviderTransformer implements ClassFileTransformer
    {
        @Override
        public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
            ProtectionDomain protectionDomain, byte[] classfileBuffer)
        {
            if (!TARGET_INTERNAL.equals(className))
                return null;
            try
            {
                byte[] transformed = transformProvider(classfileBuffer);
                return transformed;
            }
            catch (Throwable t)
            {
                return null;
            }
        }
    }

    private static final class ProviderWeavingHook implements WeavingHook
    {
        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING
                || !TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                byte[] transformed = transformProvider(wovenClass.getBytes());
                if (transformed != null)
                {
                    wovenClass.setBytes(transformed);
                    woven = true;
                }
            }
            catch (Throwable exception)
            {
            }
        }
    }

    static byte[] transformProvider(byte[] classfileBuffer)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
        {
            @Override
            protected String getCommonSuperClass(String type1, String type2)
            {
                return "java/lang/Object"; //$NON-NLS-1$
            }
        };
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (mv == null || !"get".equals(name) || !GET_DESC.equals(descriptor)) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN)
                            emitTypeSetMethods(this, touched);
                        super.visitInsn(opcode);
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);
        return touched.get() ? writer.toByteArray() : null;
    }

    /**
     * Стек при {@code ARETURN}: найденные методы. Если в свойствах есть {@link Function} —
     * результат заменяется на {@code apply({найденное, typeSet, context, имя})}.
     */
    private static void emitTypeSetMethods(MethodVisitor mv, AtomicBoolean touched)
    {
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
            "()Ljava/util/Properties;", false); //$NON-NLS-1$
        mv.visitLdcInsn(PROP_TYPE_SET_METHODS);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
        // найденное, функция
        mv.visitInsn(Opcodes.DUP);
        Label skip = new Label();
        mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, skip);
        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
        mv.visitInsn(Opcodes.SWAP);
        // функция, найденное
        mv.visitInsn(Opcodes.ICONST_4);
        mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
        mv.visitInsn(Opcodes.DUP_X1);
        mv.visitInsn(Opcodes.SWAP);
        // функция, массив, массив, найденное
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitInsn(Opcodes.SWAP);
        mv.visitInsn(Opcodes.AASTORE);
        emitStoreField(mv, 1, "typeSet", "Lcom/_1c/g5/v8/dt/mcore/TypeSet;"); //$NON-NLS-1$ //$NON-NLS-2$
        emitStoreField(mv, 2, "context", "Lorg/eclipse/emf/ecore/EObject;"); //$NON-NLS-1$ //$NON-NLS-2$
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(Opcodes.ICONST_3);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitInsn(Opcodes.AASTORE);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
        Label end = new Label();
        mv.visitJumpInsn(Opcodes.GOTO, end);
        mv.visitLabel(skip);
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(end);
        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Collection"); //$NON-NLS-1$
        touched.set(true);
    }

    /** Стек: массив → массив; кладёт в элемент {@code index} поле провайдера. */
    private static void emitStoreField(MethodVisitor mv, int index, String field, String descriptor)
    {
        mv.visitInsn(Opcodes.DUP);
        mv.visitIntInsn(Opcodes.BIPUSH, index);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, TARGET_INTERNAL, field, descriptor);
        mv.visitInsn(Opcodes.AASTORE);
    }

    /**
     * Строка для уведомления в конце прогона: сколько общих модулей за время прогона
     * были ещё не подготовлены. Пусто, если таких не было.
     */
    static String unpreparedCommonModuleSummary(long sinceMs)
    {
        return UnreadyCommonModule.summarySince(sinceMs);
    }

        /**
         * Общий модуль, чей индекс экспортных методов ещё пуст. Проверка в этот момент
         * считает закрытый набор членов пустым и пишет «метод не обнаружен» на каждый вызов.
         * Ждать индекс в потоке проверки нельзя: она держит транзакцию чтения, а индекс пишется отдельно.
         * Замечание не записывается. Ожидание — опрос с паузой до 30 с, не дольше 3 минут.
         * Таймаут пишется в системный журнал с уровнем «ошибка», затем проверка завершается как есть.
         */
    private static final class UnreadyCommonModule
    {
        private static final long LIMIT_MS = 3 * 60 * 1000L;
        private static final int MAX_HOLDS = 2;
        private static final Map<IProject, Pending> PENDING = new ConcurrentHashMap<>();
        private static final Map<URI, Integer> ATTEMPTS = new ConcurrentHashMap<>();
        private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
        /** Имя общего модуля → момент, когда проверка застала его неподготовленным. */
        private static final Map<String, Long> SEEN = new ConcurrentHashMap<>();

        private UnreadyCommonModule()
        {
        }

        /** true — замечание писать нельзя, повторный прогон уже поставлен или будет поставлен. */
        private static boolean hold(FeatureAccess access, java.util.List<?> types)
        {
            try
            {
            java.util.List<String> moduleNames = unpreparedModuleNames(types);
            if (moduleNames.isEmpty())
                return false;
            long now = System.currentTimeMillis();
            for (String moduleName : moduleNames)
                SEEN.put(moduleName, Long.valueOf(now));
            Resource resource = access.eResource();
            URI uri = resource == null ? null : resource.getURI();
            if (uri != null && ATTEMPTS.getOrDefault(uri, 0) >= MAX_HOLDS)
            {
                return false;
            }
            IProject project = projectOf(uri);
            if (project == null || uri == null)
            {
                return true;
            }
            Pending pending = null;
            boolean added = false;
            for (int attempt = 0; attempt < 4 && pending == null; attempt++)
            {
                Pending current = PENDING.computeIfAbsent(project, key -> new Pending());
                boolean closed;
                synchronized (current)
                {
                    closed = current.closed;
                    if (!closed)
                    {
                        added = current.callers.add(uri);
                        current.targets.addAll(moduleNames);
                        if (current.started == 0)
                            current.started = System.currentTimeMillis();
                        pending = current;
                    }
                }
                if (closed)
                    PENDING.replace(project, current, new Pending());
            }
            if (pending == null)
            {
                return true;
            }
            ensureJob(project);
            return true;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return false;
            }
        }

        private static java.util.List<String> unpreparedModuleNames(java.util.List<?> types)
        {
            java.util.List<String> names = new ArrayList<>();
            for (Object candidate : types)
            {
                if (!(candidate instanceof Type type) || type.eIsProxy())
                    continue;
                String name = McoreUtil.getTypeName(type);
                if (name == null || !name.regionMatches(true, 0, "CommonModule.", 0, "CommonModule.".length())) //$NON-NLS-1$ //$NON-NLS-2$
                    continue;
                String reason = unpreparedReason(type);
                if (reason == null)
                    continue;
                String moduleName = name.substring("CommonModule.".length()); //$NON-NLS-1$
                names.add(moduleName);
            }
            return names;
        }

        /** null — контекст уже можно читать; иначе почему индекс ещё не готов. */
        private static String unpreparedReason(Type type)
        {
            ContextDef context = type.getContextDef();
            if (context == null || context.eIsProxy())
                return "no context"; //$NON-NLS-1$
            if (context instanceof RefContextDelegatingContextDef delegating)
            {
                String empty = null;
                boolean any = false;
                for (ContextDef ref : delegating.getRefContextDefs())
                {
                    any = true;
                    String reason = defReason(ref);
                    if (reason == null)
                        return null;
                    empty = reason;
                }
                return any ? empty : "no ref context"; //$NON-NLS-1$
            }
            return defReason(context);
        }

        private static String defReason(ContextDef context)
        {
            if (context == null || context.eIsProxy())
                return context == null ? "no ref context" : "context proxy uri=" + EcoreUtil.getURI(context); //$NON-NLS-1$ //$NON-NLS-2$
            if (context.eContainer() instanceof ModuleContextDefIndex index)
                return indexReason(index);
            if (context.getMethods().isEmpty() && context.getProperties().isEmpty())
                return "context empty"; //$NON-NLS-1$
            return null;
        }

        /** null, если в индексе уже есть члены или у загруженного модуля нет экспортных методов. */
        private static String indexReason(ModuleContextDefIndex index)
        {
            if (index.eIsProxy())
                return "index proxy"; //$NON-NLS-1$
            if (!index.getMethods().isEmpty() || !index.getProperties().isEmpty())
                return null;
            EObject context = index.getContextDef();
            if (!(context instanceof BslContextDef bsl) || bsl.getModuleUri() == null)
                return "export index empty"; //$NON-NLS-1$
            ResourceSet set = index.eResource() == null ? null : index.eResource().getResourceSet();
            Resource loaded = set == null ? null : set.getResource(bsl.getModuleUri(), false);
            if (!(loaded instanceof XtextResource xtext) || xtext.getContents().isEmpty()
                || !(xtext.getContents().get(0) instanceof Module module))
                return "module not loaded"; //$NON-NLS-1$
            for (var method : module.allMethods())
            {
                if (method.isExport())
                    return "export index empty"; //$NON-NLS-1$
            }
            return null;
        }

        private static IProject projectOf(URI uri)
        {
            if (uri == null || !uri.isPlatformResource() || uri.segmentCount() < 1)
                return null;
            return ResourcesPlugin.getWorkspace().getRoot().getProject(uri.segment(1));
        }

        private static void ensureJob(IProject project)
        {
            Pending pending = PENDING.get(project);
            if (pending == null)
                return;
            synchronized (pending)
            {
                if (pending.closed || pending.job != null)
                    return;
                pending.job = newJob(project);
                pending.job.schedule(2_000L);
            }
        }

        private static void reschedule(IProject project, int delaySeconds)
        {
            Pending pending = PENDING.get(project);
            if (pending == null)
                return;
            synchronized (pending)
            {
                if (pending.closed)
                    return;
                pending.job = newJob(project);
                pending.job.schedule(delaySeconds * 1000L);
            }
        }

        private static Job newJob(IProject project)
        {
            Job job = Job.create("Комфорт: контекст общего модуля", monitor -> { //$NON-NLS-1$
                tick(project);
                return Status.OK_STATUS;
            });
            job.setSystem(true);
            return job;
        }

        private static void tick(IProject project)
        {
            Pending pending = PENDING.get(project);
            if (pending == null)
                return;
            Set<String> targets;
            Set<URI> callers;
            long started;
            int polls;
            synchronized (pending)
            {
                targets = Set.copyOf(pending.targets);
                callers = Set.copyOf(pending.callers);
                started = pending.started;
                polls = pending.polls;
            }
            boolean ready = true;
            for (String name : targets)
            {
                if (stillUnprepared(project, name))
                {
                    ready = false;
                    break;
                }
            }
            boolean expired = System.currentTimeMillis() - started > LIMIT_MS;
            if (!ready && !expired)
            {
                synchronized (pending)
                {
                    pending.polls = polls + 1;
                }
                reschedule(project, Math.min(30, 2 + polls * 3));
                return;
            }
            boolean grown;
            synchronized (pending)
            {
                grown = pending.closed || pending.targets.size() != targets.size()
                    || pending.callers.size() != callers.size();
                if (!grown)
                {
                    pending.closed = true;
                    callers = Set.copyOf(pending.callers);
                    PENDING.remove(project, pending);
                }
            }
            if (grown)
            {
                if (pending.closed)
                    return;
                reschedule(project, 2);
                return;
            }
            if (!ready)
                logTimeout(targets);
            for (URI caller : callers)
            {
                if (ready)
                    ATTEMPTS.remove(caller);
                else
                    ATTEMPTS.merge(caller, 1, Integer::sum);
            }
            try
            {
                IBslDeepAnalisysService service = Global.getOsgiService(IBslDeepAnalisysService.class);
                if (service == null)
                {
                    return;
                }
                service.scheduleDeepAnalisys(project, callers);
            }
            catch (RuntimeException | LinkageError failure)
            {
            }
        }

        /** Пусто, если с {@code sinceMs} ни один общий модуль не застали неподготовленным. */
        private static String summarySince(long sinceMs)
        {
            int count = 0;
            for (Long seen : SEEN.values())
            {
                if (seen.longValue() >= sinceMs)
                    count++;
            }
            return count == 0 ? "" : "\nНе подготовлено общих модулей: " + count; //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Таймаут трёх минут: модуль так и не подготовлен. В системный журнал — уровень «ошибка». */
        private static void logTimeout(Set<String> modules)
        {
            String message = "Таймаут подготовки общего модуля (3 мин): " + String.join(", ", modules); //$NON-NLS-1$ //$NON-NLS-2$
            try
            {
                Bundle bundle = FrameworkUtil.getBundle(DynamicFeatureAccessComputerHook.class);
                if (bundle == null)
                    return;
                Platform.getLog(bundle).log(new Status(IStatus.ERROR, bundle.getSymbolicName(), message));
            }
            catch (RuntimeException | LinkageError failure)
            {
            }
        }

        /** Вне транзакции проверки: здесь загрузка модуля не упирается в её блокировку чтения. */
        private static boolean stillUnprepared(IProject project, String moduleName)
        {
            String probe = "probe project=" + project.getName() + " module=" + moduleName; //$NON-NLS-1$ //$NON-NLS-2$
            try
            {
                var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
                IV8Project v8 = projects == null ? null : projects.getProject(project);
                Configuration configuration = v8 instanceof IConfigurationAware aware ? aware.getConfiguration() : null;
                if (configuration == null)
                {
                    return true;
                }
                CommonModule common = null;
                for (CommonModule candidate : configuration.getCommonModules())
                {
                    if (moduleName.equalsIgnoreCase(candidate.getName()))
                    {
                        common = candidate;
                        break;
                    }
                }
                if (common == null)
                {
                    return false;
                }
                Module module = common.getModule();
                if (module == null || module.eIsProxy())
                {
                    return true;
                }
                Resource resource = module.eResource();
                URI uri = resource == null ? null : resource.getURI();
                var parse = resource instanceof XtextResource xtext ? xtext.getParseResult() : null;
                boolean exports = false;
                for (var method : module.allMethods())
                {
                    if (method.isExport())
                    {
                        exports = true;
                        break;
                    }
                }
                if (!exports)
                    return false;
                return indexEmpty(project, uri);
            }
            catch (RuntimeException | LinkageError failure)
            {
                return true;
            }
        }

        private static boolean indexEmpty(IProject project, URI uri)
        {
            if (uri == null)
                return true;
            INamingService naming = Global.getOsgiService(INamingService.class);
            IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
            if (naming == null || models == null)
            {
                return true;
            }
            String fqn = naming.getDependentObjectFqnAsString(uri, BslIndexPackage.Literals.MODULE_CONTEXT_DEF_INDEX);
            if (fqn == null || fqn.isEmpty())
            {
                return true;
            }
            String probe = "index probe project=" + project.getName() + " uri=" + uri + " fqn=" + fqn; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            Boolean empty = models.executeReadOnlyTask(project, transaction ->
            {
                Object found = transaction.getTopObjectByFqn(fqn);
                if (!(found instanceof ModuleContextDefIndex index))
                {
                    return Boolean.TRUE;
                }
                BslContextDef context = index.getContextDef();
                boolean membersEmpty = index.getMethods().isEmpty() && index.getProperties().isEmpty();
                return membersEmpty;
            });
            return empty == null || empty.booleanValue();
        }

        private static final class Pending
        {
            private final Set<URI> callers = ConcurrentHashMap.newKeySet();
            private final Set<String> targets = ConcurrentHashMap.newKeySet();
            private long started;
            private int polls;
            private Job job;
            private boolean closed;
        }
    }
}
