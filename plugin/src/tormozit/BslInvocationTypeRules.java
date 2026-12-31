package tormozit;

import java.lang.instrument.ClassFileTransformer;
import java.lang.ref.WeakReference;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IGlobalScopeProvider;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.util.Pair;

import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BooleanLiteral;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.VariablesScopeSpec;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider;
import com._1c.g5.v8.dt.bsl.typesystem.IInvocationTypesComputerExtension;
import com._1c.g5.v8.dt.bsl.typesystem.IInvocationTypesComputerParametersDependent;
import com._1c.g5.v8.dt.bsl.typesystem.InvocationTypesComputerExtensionRegistry;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTableDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeContainerDef;
import com._1c.g5.v8.dt.mcore.TypeContainerRef;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.BasicFeature;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.DbObjectTabularSection;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.TemplateType;
import com._1c.g5.v8.dt.metadata.mdtype.MdRecordSetType;
import com._1c.g5.v8.dt.metadata.mdtype.MdRecordType;
import com._1c.g5.v8.dt.metadata.mdtype.MdType;
import com._1c.g5.v8.dt.metadata.mdtype.TabularSectionTypes;
import com._1c.g5.v8.dt.moxel.Cell;
import com._1c.g5.v8.dt.moxel.Row;
import com._1c.g5.v8.dt.moxel.SpreadsheetDocument;
import com._1c.g5.v8.dt.moxel.sheet.SheetAccessor;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;

/**
 * Правила вычисления результата функции по фактическим параметрам — перенос из ИР
 * ({@code ирКлсПолеТекстаПрограммы.НайтиПравилоВычисленияФункции} и функции {@code Вычислить…}, issue #893).
 * Перенесены правила, которых нет в EDT; правила, которые EDT считает штатно, не дублируются.
 *
 * <p>Правило ищется как в ИР: по типу контекста и имени метода, затем среди правил «*». Если тот же вызов
 * посчитал другой вычислитель этой точки расширения (штатный EDT, ssl-support, другие расширения «Комфорта»),
 * правило молчит: реестр EDT складывает результаты всех вычислителей, и ответ двух дал бы двойной тип.
 *
 * <p>Расхождения с ИР — только там, где в EDT иначе нельзя: ИР получает типы реквизитов пустым запросом к базе
 * и макеты — вызовом на сервере, здесь они берутся из модели метаданных проекта.
 *
 * <p>Правила вызовов действуют независимо от флажка проекта «Дополнять документирующий тип функции».
 */
public class BslInvocationTypeRules
    implements IInvocationTypesComputerExtension
{
    // Временный переключатель контрольного замера CPU для обоих расширений, включая WithParameters.
    private static final boolean TEMPORARILY_DISABLED_FOR_CPU_COMPARISON = false;

    /** Те же правила для вызовов, тип которых зависит от типов переменных-параметров. */
    public static final class WithParameters
        extends BslInvocationTypeRules
        implements IInvocationTypesComputerParametersDependent
    {
    }

    private enum Rule
    {
        COMMON_MODULE, ATTRIBUTES_VALUES, ATTRIBUTE_VALUE, COPY_RECURSIVE, ROW_TO_STRUCTURE, TABLE_TO_ARRAY,
        PRINT_FORM_TEMPLATE, OBJECT_MANAGER, COLLECTION_ADD, COPY_COLUMNS, UNLOAD_COLUMN, FORM_DATA_TO_VALUE,
        READ_JSON, STORED_VALUE, READ_JSON_VALUE, STORAGE_CONTENT, SPREADSHEET_TO_VALUE_TABLE, COMPOSITION_OUTPUT,
        REFERENCE_OBJECT
    }

    /** Контекст правила ИР ({@code ТипКонтекста}). */
    private enum Context
    {
        /** «*» — любой получатель. */
        ANY,
        /** «Глобальный» — вызов без получателя. */
        GLOBAL,
        /** Получатель — таблица или дерево значений. */
        VALUE_TABLE_OR_TREE,
        /** «ОбщийМодуль.ОбщегоНазначения». */
        COMMON,
        /** «ОбщийМодуль.УправлениеПечатью». */
        PRINT_MANAGEMENT
    }

    private record Entry(Rule rule, Context context)
    {
    }

    private static final Map<String, Entry> RULES = new java.util.HashMap<>();

    private static void rule(Rule rule, Context context, String... names)
    {
        for (String name : names)
            RULES.put(name.toLowerCase(Locale.ROOT), new Entry(rule, context));
    }

    static
    {
        // БСП
        rule(Rule.COMMON_MODULE, Context.ANY, "ОбщийМодуль", "CommonModule"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.ATTRIBUTES_VALUES, Context.ANY, "ЗначенияРеквизитовОбъекта", "ObjectAttributesValues", //$NON-NLS-1$ //$NON-NLS-2$
            "ЗначенияРеквизитовОбъектов", "ObjectsAttributesValues"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.ATTRIBUTE_VALUE, Context.ANY, "ЗначениеРеквизитаОбъекта", "ObjectAttributeValue"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.COPY_RECURSIVE, Context.COMMON, "СкопироватьРекурсивно", "CopyRecursive"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.ROW_TO_STRUCTURE, Context.COMMON, "СтрокаТаблицыЗначенийВСтруктуру", "ValueTableRowToStructure"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.TABLE_TO_ARRAY, Context.COMMON, "ТаблицаЗначенийВМассив", "ValueTableToArray"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.PRINT_FORM_TEMPLATE, Context.PRINT_MANAGEMENT, "МакетПечатнойФормы", "PrintFormTemplate"); //$NON-NLS-1$ //$NON-NLS-2$
        // В ИР контекст этих двух правил записан как «ОбщегоНазначения» без «ОбщийМодуль.»
        rule(Rule.OBJECT_MANAGER, Context.COMMON, "МенеджерОбъектаПоПолномуИмени", "ObjectManagerByFullName", //$NON-NLS-1$ //$NON-NLS-2$
            "МенеджерОбъектаПоСсылке", "ObjectManagerByRef"); //$NON-NLS-1$ //$NON-NLS-2$
        // Платформа
        rule(Rule.COLLECTION_ADD, Context.ANY, "Добавить", "Add", "Вставить", "Insert"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        rule(Rule.COPY_COLUMNS, Context.VALUE_TABLE_OR_TREE, "Скопировать", "Copy", "СкопироватьКолонки", "CopyColumns"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        rule(Rule.COPY_COLUMNS, Context.ANY, "ВыгрузитьКолонки", "UnloadColumns", "Выгрузить", "Unload"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        rule(Rule.UNLOAD_COLUMN, Context.ANY, "ВыгрузитьКолонку", "UnloadColumn"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.FORM_DATA_TO_VALUE, Context.GLOBAL, "ДанныеФормыВЗначение", "FormDataToValue"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.READ_JSON, Context.GLOBAL, "ПрочитатьJSON", "ReadJSON"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.STORED_VALUE, Context.GLOBAL, "ПолучитьИзВременногоХранилища", "GetFromTempStorage", //$NON-NLS-1$ //$NON-NLS-2$
            "ЗначениеИзСтрокиВнутр", "ValueFromStringInternal"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.READ_JSON_VALUE, Context.GLOBAL, "ПрочитатьЗначениеJSON", "ReadJSONValue"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.STORAGE_CONTENT, Context.ANY, "Получить", "Get"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.REFERENCE_OBJECT, Context.ANY, "ПолучитьОбъект", "GetObject"); //$NON-NLS-1$ //$NON-NLS-2$
        rule(Rule.SPREADSHEET_TO_VALUE_TABLE, Context.ANY, "ТаблицаЗначенийИзТабличногоДокументаЛкс"); //$NON-NLS-1$
        rule(Rule.COMPOSITION_OUTPUT, Context.ANY, "Вывести", "Output"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Функции, результат которых — строка, «несущая» тип своего первого параметра
     * ({@code ВычислитьПоместитьВоВременноеХранилище}: в ИР тип кладётся в метаданные строки).
     */
    private static final Set<String> WRITERS = Set.of("поместитьвовременноехранилище", "puttotempstorage", //$NON-NLS-1$ //$NON-NLS-2$
        "значениевстрокувнутр", "valuetostringinternal", "записатьзначениеjson", "writejsonvalue"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

    private static final Set<String> COMMON_MODULES = Set.of("общегоназначения", "common"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final Set<String> PRINT_MANAGEMENT_MODULES = Set.of("управлениепечатью", "printmanagement"); //$NON-NLS-1$ //$NON-NLS-2$

    private static final Pattern IDENTIFIER = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*"); //$NON-NLS-1$
    private static final Pattern QUALIFIED_CONTENT_LINK = Pattern.compile(
        IDENTIFIER.pattern() + "(?:\\." + IDENTIFIER.pattern() + ")+(?:\\(\\))?"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final Pattern ALIAS = Pattern.compile("(?iu)\\s+(?:как|as)\\s+"); //$NON-NLS-1$

    /** Вызовы, для которых сейчас считается штатный тип ({@link #stockTypes}): правило для них молчит. */
    private static final ThreadLocal<Set<Invocation>> STOCK =
        ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    /** Цикл зависимостей писателя и читателя хранилища: тот же AST-вызов уже вычисляется этим правилом. */
    private static final ThreadLocal<Set<Invocation>> COMPUTING =
        ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private static final BslSourceModelCache ASSIGNMENTS = new BslSourceModelCache();
    private static final ThreadLocal<RootTypes> ROOT_TYPES = new ThreadLocal<>();
    private static final Pattern WHITESPACE = Pattern.compile("\\s+"); //$NON-NLS-1$

    /** Типы живут в границах одного защищённого чтения готовой модели. */
    static <T> T readWithRootTypes(Resource resource, Supplier<T> read)
    {
        RootTypes previous = ROOT_TYPES.get();
        RootTypes current = new RootTypes(resource);
        ROOT_TYPES.set(current);
        try
        {
            return read.get();
        }
        finally
        {
            if (previous == null)
                ROOT_TYPES.remove();
            else
                ROOT_TYPES.set(previous);
            SmartContentAssistProcessor.uiBlockLog("expectedType.moduleTypes", //$NON-NLS-1$
                "hits=" + current.hits + " expressions=" + current.expressions.size() //$NON-NLS-1$ //$NON-NLS-2$
                    + " metadataTypes=" + current.metadata.size()); //$NON-NLS-1$
        }
    }

    private record RootExpression(Expression expression, Environments environments) {}

    private record AssignmentScope(EObject owner) {}

    private static final class RootTypes
    {
        final Resource resource;
        final Map<RootExpression, List<TypeItem>> expressions = new java.util.HashMap<>();
        final Map<URI, Type> metadata = new java.util.HashMap<>();
        int hits;

        RootTypes(Resource resource)
        {
            this.resource = resource;
        }
    }

    /**
     * EDT bsl 28.0.1.v202605050943: UnloadRecordSetInvocationTypesComputer.getTypes возвращает
     * таблицу по первому найденному методу коллекции, игнорируя список колонок. Уточняем результат
     * для наборов записей, табличных частей и коллекций данных формы. Вычислитель общий для TypesComputer и CreatorTreeState.
     * Остальные правила видят уже исправленный ответ через computedByOthers и не добавляют второй тип.
     */
    static void installTabularUnload()
    {
        TabularUnload.install();
    }

    /** Известные колонки и подтверждение, что ими исчерпывается состав. */
    record UnloadColumns(List<Property> columns, boolean complete)
    {
    }

    static boolean hasMetadataCollectionRow(TypeItem item)
    {
        return item instanceof Type type && unloadMetadataRow(type) != null;
    }

    /** Произведённый тип строки или записи задаёт состав конкретного объекта метаданных. */
    private static Type unloadMetadataRow(Type receiver)
    {
        if (!(receiver.eContainer() instanceof MdType objectType))
            return null;
        EObject produced = objectType.eContainer();
        if (produced instanceof TabularSectionTypes section && section.getObjectType() == objectType)
            return section.getRowType() != null ? section.getRowType().getType() : null;
        if (objectType instanceof MdRecordSetType)
        {
            var feature = produced != null ? produced.eClass().getEStructuralFeature("recordType") : null; //$NON-NLS-1$
            return feature != null && produced.eGet(feature) instanceof MdRecordType record ? record.getType() : null;
        }
        return null;
    }

    static boolean isComputedUnload(TypeItem type)
    {
        return type.eAdapters().stream().anyMatch(UnloadComposition.class::isInstance);
    }

    static boolean hasIncompleteUnloadColumns(Type type)
    {
        return type != null && type.eAdapters().stream()
            .anyMatch(adapter -> adapter instanceof UnloadComposition composition && !composition.complete);
    }

    static boolean hasCompleteUnloadColumns(Type type)
    {
        return type != null && type.eAdapters().stream()
            .anyMatch(adapter -> adapter instanceof UnloadComposition composition && composition.complete);
    }

    static Expression columnProjectionBoundSource(Type type)
    {
        if (type != null)
            for (var adapter : type.eAdapters())
                if (adapter instanceof UnloadComposition composition && composition.boundSource != null)
                    return composition.boundSource.get();
        return null;
    }

    /** Копирование типа с последующими изменениями колонок сохраняет полноту исходной выгрузки. */
    static void copyUnloadComposition(Type source, Type copy)
    {
        boolean complete = hasCompleteUnloadColumns(source);
        Expression boundSource = columnProjectionBoundSource(source);
        copy.eAdapters().add(new UnloadComposition(complete, boundSource));
        TypeContainer rows = copy.getCollectionElementTypes();
        TypeContainer columns = ValueTableDynamicContextDefProvider.getColumnCollectionType(copy);
        for (TypeContainer container : new TypeContainer[] {rows, columns})
            if (container != null)
                for (TypeItem item : container.allTypes())
                    if (EcoreUtil.isAncestor(copy, item))
                        item.eAdapters().add(new UnloadComposition(complete, boundSource));
    }

    /** Колонки всех возможных получателей. Свойства платформенной строки сами по себе не доказывают полноту. */
    static UnloadColumns unloadSourceColumns(List<TypeItem> receivers, EObject context)
    {
        List<Property> available = new ArrayList<>();
        boolean recognized = false;
        boolean complete = true;
        for (TypeItem item : receivers)
        {
            TypeItem receiver = Call.resolveItem(item, context);
            if ("Undefined".equals(Call.typeName(receiver))) //$NON-NLS-1$
                continue;
            if (!(receiver instanceof Type type) || !isUnloadCollection(type))
            {
                complete = false;
                continue;
            }
            recognized = true;
            Type row = unloadMetadataRow(type);
            if (row != null && !row.eIsProxy() && row.getContextDef() != null && !row.getContextDef().eIsProxy()
                && !row.getContextDef().getProperties().isEmpty())
            {
                List<Property> properties = row.getContextDef().getProperties();
                complete &= properties.stream().noneMatch(Property::isDependsOnMetadata);
                Call.mergeTabularColumns(available, Call.concreteColumns(properties));
                continue;
            }
            boolean documented = false;
            var container = type.getCollectionElementTypes();
            if (container != null)
            {
                List<TypeItem> elements = container.allTypes();
                for (TypeItem element : elements)
                    if (Call.resolveItem(element, context) instanceof Type elementType && !elementType.eIsProxy()
                        && elementType.getContextDef() != null)
                    {
                        Call.mergeTabularColumns(available,
                            Call.concreteColumns(elementType.getContextDef().allProperties()));
                        documented = elements.size() == 1
                            && BslDocCommentTypeMerge.hasDocumentedCollectionColumns(type, elementType);
                    }
            }
            complete &= documented;
        }
        return recognized ? new UnloadColumns(available, complete) : null;
    }

    private static boolean isUnloadCollection(Type type)
    {
        String name = Call.typeName(type);
        String category = McoreUtil.getTypeCategory(type);
        return Call.isTabularSection(type) || type.eContainer() instanceof MdRecordSetType
            || category != null && category.endsWith("RecordSet") //$NON-NLS-1$
            || "FormDataCollection".equals(name) || "FormDataStructureAndCollection".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static int unloadColumnArgument(String name)
    {
        if ("Выгрузить".equalsIgnoreCase(name) || "Unload".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return 1;
        if ("ВыгрузитьКолонки".equalsIgnoreCase(name) || "UnloadColumns".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return 0;
        return -1;
    }

    static Boolean columnProjectionComplete(Invocation invocation, DynamicFeatureAccess access,
        List<TypeItem> receivers, Function<Expression, List<TypeItem>> typesOf)
    {
        int argument = unloadColumnArgument(access.getName());
        if (argument >= 0)
        {
            UnloadColumns result = new Call(invocation, access).unloadColumns(receivers, argument);
            return result == null ? null : result.complete();
        }
        int copyArgument = valueTableCopyColumnArgument(access.getName());
        if (copyArgument < 0 || receivers.stream().noneMatch(Call::isValueTable))
            return null;
        Call call = new Call(invocation, access);
        String names = call.columnArgument(copyArgument);
        if (names == null || names.isBlank())
            return null;
        List<TypeItem> result = typesOf.apply(invocation);
        return !result.isEmpty() && result.stream().allMatch(item -> call.resolve(item) instanceof Type type
            && hasCompleteUnloadColumns(type));
    }

    static List<TypeItem> interactiveColumnProjection(Invocation invocation, DynamicFeatureAccess access,
        List<TypeItem> receivers)
    {
        if (receivers.isEmpty())
            return null;
        int argument = unloadColumnArgument(access.getName());
        if (argument >= 0)
            return new Call(invocation, access).collectionUnload(receivers, argument);
        List<TypeItem> trees = copyValueTrees(invocation, access, receivers);
        if (trees != null)
            return trees;
        int copyArgument = valueTableCopyColumnArgument(access.getName());
        if (copyArgument >= 0 && receivers.stream().anyMatch(Call::isValueTable))
        {
            Call call = new Call(invocation, access);
            String names = call.columnArgument(copyArgument);
            if (names != null && !names.isBlank())
                return call.explicitTableCopy(receivers, names);
        }
        return null;
    }

    /** Копия дерева без списка колонок сохраняет типы его строк и коллекции колонок. */
    private static List<TypeItem> copyValueTrees(Invocation invocation, FeatureAccess access, List<TypeItem> receivers)
    {
        if (valueTableCopyColumnArgument(access.getName()) != 1 || !invocation.getParams().isEmpty()
            || receivers.isEmpty() || !receivers.stream().allMatch(item -> "ValueTree".equals(Call.typeName(item)))) //$NON-NLS-1$
            return null;
        List<TypeItem> copies = new ArrayList<>();
        for (TypeItem item : receivers)
        {
            if (!(Call.resolveItem(item, invocation) instanceof Type tree) || tree.eIsProxy())
                continue;
            TypeContainer rows = ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(tree);
            if (rows == null || rows.allTypes().stream().noneMatch(row -> EcoreUtil.isAncestor(tree, row)))
                continue;
            copies.add(EcoreUtil2.cloneWithProxies(tree));
        }
        return copies.isEmpty() ? null : copies;
    }

    private static int valueTableCopyColumnArgument(String name)
    {
        if ("Скопировать".equalsIgnoreCase(name) || "Copy".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return 1;
        if ("СкопироватьКолонки".equalsIgnoreCase(name) || "CopyColumns".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return 0;
        return -1;
    }

    /** Схема получателя после свёртки. Общий тип платформы не меняется. */
    static Type groupedValueTable(Invocation invocation, Type receiver, boolean keepOriginal)
    {
        return Call.isValueTable(receiver)
            ? new Call(invocation, invocation.getMethodAccess()).groupedTable(receiver, keepOriginal) : null;
    }

    private static final class UnloadComposition extends AdapterImpl
    {
        private final boolean complete;
        /** Операция может оставить любую из входных колонок, но сама колонки не создаёт. */
        private final WeakReference<Expression> boundSource;

        private UnloadComposition(boolean complete, Expression boundSource)
        {
            this.complete = complete;
            this.boundSource = boundSource == null ? null : new WeakReference<>(boundSource);
        }
    }

    static void installAttributesValues()
    {
        AttributesValues.install();
    }

    static boolean isAttributesValuesInvocation(Invocation invocation)
    {
        FeatureAccess access = invocation.getMethodAccess();
        if (access == null || access.getName() == null)
            return false;
        Entry entry = RULES.get(access.getName().toLowerCase(Locale.ROOT));
        return entry != null && entry.rule() == Rule.ATTRIBUTES_VALUES;
    }

    static boolean isComputedAttributesValues(TypeItem item)
    {
        if (hasComputedAttributeFields(item))
            return true;
        return item instanceof Type type && "Map".equals(Call.typeName(type)) && type.getContextDef() != null //$NON-NLS-1$
            && type.getContextDef().allMethods().stream()
                .filter(method -> "Get".equals(method.getName())) //$NON-NLS-1$
                .flatMap(method -> method.getRetValType().stream())
                .anyMatch(BslInvocationTypeRules::hasComputedAttributeFields);
    }

    private static boolean hasComputedAttributeFields(TypeItem item)
    {
        return item.eAdapters().stream().anyMatch(ComputedAttributeFields.class::isInstance);
    }

    /** Ключи результата ссылаются на вызов. Точный диапазон нужен только при переходе. */
    static BslStructureInsertCommentTypes.PropertySourceTarget attributeKeyTarget(Invocation call, String name)
    {
        FeatureAccess access = call.getMethodAccess();
        Entry entry = access == null || access.getName() == null ? null : RULES.get(access.getName().toLowerCase(Locale.ROOT));
        if (entry == null || entry.rule() != Rule.ATTRIBUTES_VALUES || call.getParams().size() < 2)
            return null;
        var argument = Call.attributeArgument(call.getParams().get(1));
        var keys = argument == null ? null : Call.attributeKeys(argument.text());
        var key = keys == null ? null : keys.get(name);
        if (key == null)
            return null;
        var origin = argument.literalAt(key.from());
        var end = argument.literalAt(key.to() - 1);
        if (origin == null || end == null)
            return null;
        int start = origin.offsetOf(key.from());
        int last = end.offsetOf(key.to() - 1);
        return start < 0 || last < start ? null
            : new BslStructureInsertCommentTypes.PropertySourceTarget(EcoreUtil.getURI(origin.literal()),
                start, last + 1 - start, key.name());
    }

    private static class CompleteStructureFields extends AdapterImpl
    {
    }

    private static final class ComputedAttributeFields extends CompleteStructureFields
    {
    }

    static boolean hasCompleteStructureFields(TypeItem item)
    {
        return item instanceof Type type && !type.eIsProxy() && type.getContextDef() != null
            && type.eAdapters().stream().anyMatch(CompleteStructureFields.class::isInstance);
    }

    static boolean mayReturnComputedStructure(Invocation invocation)
    {
        FeatureAccess access = invocation.getMethodAccess();
        Entry entry = access == null ? null : RULES.get(Call.lower(access.getName()));
        return entry != null && switch (entry.rule())
        {
            case ATTRIBUTES_VALUES, ATTRIBUTE_VALUE, COPY_RECURSIVE, ROW_TO_STRUCTURE, TABLE_TO_ARRAY, READ_JSON, STORED_VALUE,
                READ_JSON_VALUE, STORAGE_CONTENT -> true;
            default -> false;
        };
    }

    /** БСП 0.7.0 и 0.8.0 строит структуру обеих функций в одном вычислителе. */
    private static final class AttributesValues implements ClassFileTransformer
    {
        private static final String TARGET = "com.e1c.ssl.bsl.CommonFunctionObjectAttributesValuesTypesComputer"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.invocation.attributesValues"; //$NON-NLS-1$
        private static final String METHOD = "createCustomTypeByPropertyNames"; //$NON-NLS-1$
        private static final String DESCRIPTOR =
            "(Ljava/util/List;Ljava/util/Map;Lorg/eclipse/emf/ecore/EObject;)Ljava/util/List;"; //$NON-NLS-1$

        static void install()
        {
            System.getProperties().put(CALLBACK, (Function<Object[], Object>)AttributesValues::correct);
            if (!Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
                BslDocCommentDescriptionFix.registerExtraTransformer(new AttributesValues(), TARGET);
        }

        private static Object correct(Object[] args)
        {
            if (!(args[0] instanceof List<?> results) || !(args[1] instanceof Invocation invocation))
                return args[0];
            FeatureAccess access = invocation.getMethodAccess();
            if (access == null || invocation.eResource() == null)
                return args[0];
            try
            {
                Call call = new Call(invocation, access);
                String names = Call.stringValue(call.param(1));
                List<TypeItem> refs = call.typesOf(call.param(0));
                if (!refs.isEmpty() && "Array".equals(Call.typeName(refs.get(0)))) //$NON-NLS-1$
                    refs = new ArrayList<>(TypeSystemUtil.getCollectionElementTypes(List.of(refs.get(0)), invocation));
                Type projected = results.isEmpty() || refs.isEmpty() ? null : call.attributesStructure(refs.get(0), names);
                // Множественная форма БСП сама помещает эту структуру в значение соответствия.
                if (projected != null)
                    return List.of(projected);
            }
            catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Сохраняем штатный результат при недоступности схемы.
            }
            return args[0];
        }

        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefining, ProtectionDomain domain, byte[] bytes)
        {
            return TARGET.replace('.', '/').equals(name)
                ? BslTypesComputerHook.transformReturnCallback(TARGET, bytes, METHOD, DESCRIPTOR, CALLBACK, 3) : null;
        }
    }

    private static final class TabularUnload implements ClassFileTransformer
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.bsl.typesystem.UnloadRecordSetInvocationTypesComputer"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.invocation.tabularUnload"; //$NON-NLS-1$
        private static final String DESCRIPTOR =
            "(Lcom/_1c/g5/v8/dt/bsl/model/Invocation;)Ljava/util/List;"; //$NON-NLS-1$
        private static final AtomicBoolean installed = new AtomicBoolean();
        private static final ThreadLocal<Set<Invocation>> computing =
            ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            System.getProperties().put(CALLBACK, (Function<Object[], Object>)TabularUnload::replace);
            if (Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
                return;
            boolean ok = BslDocCommentDescriptionFix.registerExtraTransformer(new TabularUnload(), TARGET);
            if (!ok)
                installed.set(false);
        }

        private static Object replace(Object[] args)
        {
            Invocation invocation = (Invocation)args[1];
            if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
                return args[0];
            int argument = unloadColumnArgument(access.getName());
            if (argument < 0)
                return args[0];
            Set<Invocation> active = computing.get();
            if (!active.add(invocation))
                return args[0];
            try
            {
                Call call = new Call(invocation, access);
                List<TypeItem> receivers = call.receiverTypes();
                List<TypeItem> sources = new ArrayList<>(receivers);
                for (TypeItem section : call.assignedTabularSections())
                    Call.addDistinct(sources, section);
                List<TypeItem> result = call.collectionUnload(sources, argument);
                return result == null ? args[0] : result;
            }
            catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return args[0];
            }
            finally
            {
                active.remove(invocation);
                if (active.isEmpty())
                    computing.remove();
            }
        }

        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefining, ProtectionDomain domain, byte[] bytes)
        {
            return TARGET.replace('.', '/').equals(name)
                ? BslTypesComputerHook.transformReturnCallback(TARGET, bytes, "getTypes", DESCRIPTOR, CALLBACK) : null; //$NON-NLS-1$
        }
    }

    @Override
    public List<TypeItem> getTypes(Invocation invocation)
    {
        if (TEMPORARILY_DISABLED_FOR_CPU_COMPARISON)
            return List.of();
        FeatureAccess access = invocation.getMethodAccess();
        Entry entry = access == null || access.getName() == null ? null
            : RULES.get(access.getName().toLowerCase(Locale.ROOT));
        if (entry == null || STOCK.get().contains(invocation))
            return List.of();
        Set<Invocation> computing = COMPUTING.get();
        boolean entered = computing.add(invocation);
        if (!entered)
            return List.of();
        try
        {
            Call call = new Call(invocation, access);
            if (!call.inContext(entry.context()) || call.computedByOthers())
                return List.of();
            List<TypeItem> types = call.compute(entry.rule());
            return types == null ? List.of() : types;
        }
        // Отмена транзакции BM (BmTransactionCancelledException) и задачи — не ошибка: отдаём её EDT.
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            Global.logError("BslInvocationTypeRules", access.getName(), failure); //$NON-NLS-1$
            return List.of();
        }
        finally
        {
            computing.remove(invocation);
            if (computing.isEmpty())
                COMPUTING.remove();
        }
    }

    /** Платформа возвращает ту коллекцию, которая передана в УстановитьОбъект. */
    static List<TypeItem> compositionOutputTypes(Invocation invocation, Function<Expression, List<TypeItem>> typesOf)
    {
        if (invocation.eResource() == null || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
            || !("вывести".equals(Call.lower(access.getName())) || "output".equals(Call.lower(access.getName())))) //$NON-NLS-1$ //$NON-NLS-2$
            return List.of();
        Expression target = compositionOutputTarget(invocation, access);
        List<TypeItem> argumentTypes = target == null ? List.of() : typesOf.apply(target);
        Set<String> names = new java.util.LinkedHashSet<>();
        for (TypeItem item : argumentTypes)
            names.add(Call.typeName(Call.resolveItem(item, invocation)));
        List<TypeItem> result = new ArrayList<>();
        if (!names.isEmpty() && names.stream().allMatch(name -> "ValueTree".equals(name) || "ValueTable".equals(name))) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Call call = new Call(invocation, access);
            for (String name : names)
            {
                Type type = call.platformType(name);
                if (type != null)
                    result.add(type);
            }
            if (result.size() != names.size())
                result.clear();
        }
        return result;
    }

    private static Expression compositionOutputTarget(Invocation invocation, DynamicFeatureAccess access)
    {
        if (!(access.getSource() instanceof StaticFeatureAccess receiver) || receiver.getName() == null)
            return null;
        String name = receiver.getName();
        Statement use = EcoreUtil2.getContainerOfType(invocation, Statement.class);
        if (!(use instanceof SimpleStatement || use instanceof ReturnStatement)
            || use.eContainer() == null || !use.eContainingFeature().isMany()
            || !(use.eContainer().eGet(use.eContainingFeature(), false) instanceof List<?> statements)
            || Call.referencesVariable(use, name, invocation)
            || invocation.getParams().stream().anyMatch(parameter -> Call.referencesVariable(parameter, name, null)))
            return null;

        Expression target = null;
        for (int i = statements.indexOf(use) - 1; i >= 0 && statements.get(i) instanceof SimpleStatement previous; i--)
        {
            BslNodeLookup.checkCanceled();
            if (previous.getLeft() instanceof StaticFeatureAccess assigned && name.equalsIgnoreCase(assigned.getName()))
            {
                if (target == null || !(previous.getRight() instanceof OperatorStyleCreator creator)
                    || !"DataCompositionResultValueCollectionOutputProcessor".equals(Call.typeName(creator.getType()))) //$NON-NLS-1$
                    return null;
                Method method = EcoreUtil2.getContainerOfType(use, Method.class);
                Variable implicit = assigned.getImplicitVariable();
                boolean local = method != null && (implicit != null
                    && EcoreUtil2.getContainerOfType(implicit, Method.class) == method
                    || assigned.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() instanceof Variable variable
                        && EcoreUtil2.getContainerOfType(variable, Method.class) == method));
                return local ? target : null;
            }
            if (previous.getRight() == null && previous.getLeft() instanceof Invocation setting
                && setting.getMethodAccess() instanceof DynamicFeatureAccess setter
                && setter.getSource() instanceof StaticFeatureAccess source && name.equalsIgnoreCase(source.getName())
                && ("установитьобъект".equals(Call.lower(setter.getName())) || "setobject".equals(Call.lower(setter.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                && setting.getParams().size() == 1 && setting.getParams().get(0) != null)
            {
                Expression argument = setting.getParams().get(0);
                if (Call.referencesVariable(argument, name, null))
                    return null;
                if (target == null)
                    target = argument;
            }
            else if (Call.referencesVariable(previous, name, null))
                return null;
        }
        return null;
    }

    /**
     * Интерактивный расчёт уже прочитал сигнатуру метода и результат EDT. Применяем правило ИР
     * к сигнатуре, затем сохраняем из результата EDT расширения только вычисленного элемента.
     * {@code null} оставляет обычное объединение типов.
     */
    static List<TypeItem> interactiveCollectionAdd(Invocation invocation, List<TypeItem> owners,
        List<TypeItem> signature, List<TypeItem> nativeTypes)
    {
        FeatureAccess access = invocation.getMethodAccess();
        Entry entry = access == null ? null : RULES.get(Call.lower(access.getName()));
        if (entry == null || entry.rule() != Rule.COLLECTION_ADD || signature.size() < 2 || owners.isEmpty()
            || invocation.getParams().isEmpty() || invocation.getParams().get(0) == null)
            return null;
        try
        {
            Call call = new Call(invocation, access);
            int index = call.collectionAddTypeIndex(owners);
            List<TypeItem> computed = call.collectionAdd(signature, index, true);
            if (computed == null || computed.stream().anyMatch(element ->
                signature.stream().noneMatch(type -> Call.typeName(element).equals(Call.typeName(type)))))
                return null;
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem type : nativeTypes)
            {
                String name = Call.typeName(type);
                if (computed.stream().anyMatch(element ->
                    Call.typeName(element).equals(name) || FormItemTypes.isExtensionOfBase(type, element)))
                    result.add(type);
            }
            for (TypeItem element : computed)
                if (result.stream().noneMatch(type -> Call.typeName(element).equals(Call.typeName(type))))
                    result.add(element);
            return result;
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    /** Ключи и типы значений соответствия, полученного при разборе JSON. */
    static Map<String, List<TypeItem>> jsonMapEntries(TypeItem type)
    {
        for (var adapter : type.eAdapters())
            if (adapter instanceof JsonMapEntries json)
                return json.entries;
        return Map.of();
    }

    /** Точный тип простого конструктора для ссылки «см. …» до появления готового возврата EDT. */
    static List<TypeItem> jsonReaderReturnTypes(Method method)
    {
        List<Statement> statements = method.getStatements();
        int last = statements.size() - 1;
        if (last < 2 || !(statements.get(last) instanceof ReturnStatement returned)
            || !(returned.getExpression() instanceof Invocation invocation)
            || !(invocation.getMethodAccess() instanceof StaticFeatureAccess access))
            return List.of();
        Entry entry = RULES.get(Call.lower(access.getName()));
        if (entry == null || entry.rule() != Rule.READ_JSON
            || statements.subList(0, last).stream().anyMatch(statement -> !(statement instanceof SimpleStatement)))
            return List.of();
        return new Call(invocation, access).readJson(true);
    }

    static void copyJsonMapEntries(TypeItem source, TypeItem target)
    {
        Map<String, List<TypeItem>> entries = jsonMapEntries(source);
        if (!entries.isEmpty())
            target.eAdapters().add(new JsonMapEntries(entries));
    }

    private static final class JsonMapEntries extends AdapterImpl
    {
        final Map<String, List<TypeItem>> entries;

        JsonMapEntries(Map<String, List<TypeItem>> entries)
        {
            this.entries = entries;
        }
    }

    /** Общий разбор типа содержимого для вычислителя и представления реквизита. */
    static List<TypeItem> metadataContentTypes(EObject source, String containerName, EObject context)
    {
        if (!(source instanceof BasicFeature attribute) || attribute.getType() == null)
            return List.of();
        var description = attribute.getType();
        boolean eligible = description.getTypes().stream().anyMatch(type ->
            containerName.equals(Call.typeName(Call.resolveItem(type, attribute))));
        if ("String".equals(containerName) && description.getStringQualifiers() != null //$NON-NLS-1$
            && description.getStringQualifiers().getLength() != 0)
            eligible = false;
        String comment = attribute.getComment();
        if (!eligible || comment == null || comment.isBlank())
            return List.of();
        EObject scopeContext = context != null && context.eResource() != null ? context : attribute;
        if (scopeContext.eResource() == null)
            return List.of();
        var services = IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(URI.createURI("comfort.bsl")); //$NON-NLS-1$
        String[] parts = comment.strip().split("\\s+", 3); //$NON-NLS-1$
        if ("см.".equalsIgnoreCase(parts[0]) || "see".equalsIgnoreCase(parts[0]) //$NON-NLS-1$ //$NON-NLS-2$
            || "see.".equalsIgnoreCase(parts[0])) //$NON-NLS-1$
            return linkedContentTypes(parts.length > 1 ? parts[1] : "", scopeContext, services); //$NON-NLS-1$
        IScope scope = scopeContext instanceof Invocation
            ? services.get(IScopeProvider.class).getScope(scopeContext, McorePackage.Literals.TYPE_DESCRIPTION__TYPES)
            : services.get(IGlobalScopeProvider.class).getScope(scopeContext.eResource(),
                McorePackage.Literals.TYPE_DESCRIPTION__TYPES, null);
        var element = scope.getSingleElement(QualifiedName.create(parts[0].split("\\."))); //$NON-NLS-1$
        if (element == null)
            return List.of();
        RootTypes cache = ROOT_TYPES.get();
        EObject target = element.getEObjectOrProxy();
        if (target == null || !target.eIsProxy())
            return target instanceof Type type ? List.of(type) : List.of();
        URI key = cache != null && cache.resource == scopeContext.eResource() ? element.getEObjectURI() : null;
        Type cached = key == null ? null : cache.metadata.get(key);
        if (cached != null)
        {
            cache.hits++;
            return List.of(cached);
        }
        EObject resolved = EcoreUtil.resolve(target, scopeContext);
        if (!(resolved instanceof Type type) || type.eIsProxy())
            return List.of();
        if (key != null)
            cache.metadata.put(key, type);
        return List.of(type);
    }

    /** Ссылка из метаданных использует готовый результат функции или её экспортный индекс. */
    private static List<TypeItem> linkedContentTypes(String reference, EObject context,
        IResourceServiceProvider services)
    {
        if (!QUALIFIED_CONTENT_LINK.matcher(reference).matches())
            return List.of();
        String name = reference.endsWith("()") ? reference.substring(0, reference.length() - 2) : reference; //$NON-NLS-1$
        EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveIndexedTarget(
            new LinkPart(null, 0, 0, name, name), context, services);
        if (!(target instanceof com._1c.g5.v8.dt.mcore.Method method))
            return List.of();

        List<TypeItem> ready = method instanceof BslContextDefMethod exported
            ? localContentReturnTypes(exported, context) : List.of();
        List<TypeItem> indexed = List.of();
        boolean plainTable = ready.stream().anyMatch(BslInvocationTypeRules::plainContentTable);
        if (method.isRetVal() && (ready.isEmpty() || plainTable))
            indexed = resolveContentReturnTypes(services.get(ExportMethodTypeProvider.class).getMethodType(method),
                context);
        if (plainTable && indexed.stream().anyMatch(type -> !contentColumnNames(type).isEmpty()))
        {
            List<TypeItem> result = new ArrayList<>(ready);
            result.removeIf(BslInvocationTypeRules::plainContentTable);
            indexed.stream().filter(type -> !contentColumnNames(type).isEmpty()).forEach(result::add);
            return result;
        }
        return ready.isEmpty() ? indexed : ready;
    }

    /** Открытый модуль уже читается в текущем расчёте типов. Чужой редактор здесь не блокируем. */
    private static List<TypeItem> localContentReturnTypes(BslContextDefMethod exported, EObject context)
    {
        URI source = exported.getSourceUri();
        Resource resource = context.eResource();
        if (source == null || !source.trimFragment().equals(resource.getURI())
            || !(BslNodeLookup.rootAst(resource) instanceof Module module))
            return List.of();
        for (Method method : module.allMethods())
        {
            if (!(method instanceof com._1c.g5.v8.dt.bsl.model.Function function) || !function.isExport()
                || !exported.getName().equalsIgnoreCase(function.getName())
                || !function.environments().containsAny(exported.environments()))
                continue;
            List<TypeItem> types = resolveContentReturnTypes(BslDocCommentComputedTypes.readyNormalReturnTypes(function),
                function);
            if (types.isEmpty() || types.stream().anyMatch(BslInvocationTypeRules::plainContentTable))
            {
                List<TypeItem> cached = resolveContentReturnTypes(BslDocCommentComputedTypes.cachedTypesFor(function),
                    function);
                if (types.isEmpty() || cached.stream().anyMatch(type -> !contentColumnNames(type).isEmpty()))
                    return cached;
            }
            return types;
        }
        return List.of();
    }

    private static List<TypeItem> resolveContentReturnTypes(List<?> types, EObject context)
    {
        if (types == null || types.isEmpty())
            return List.of();
        List<TypeItem> resolvedTypes = new ArrayList<>();
        for (Object candidate : types)
            if (candidate instanceof TypeItem item)
            {
                TypeItem resolved = Call.resolveItem(item, context);
                if (!resolved.eIsProxy())
                    resolvedTypes.add(resolved);
            }
        if (resolvedTypes.stream().anyMatch(type -> !contentColumnNames(type).isEmpty()))
            resolvedTypes.removeIf(BslInvocationTypeRules::plainContentTable);
        return resolvedTypes;
    }

    private static boolean plainContentTable(TypeItem type)
    {
        return "ValueTable".equals(Call.typeName(type)) && contentColumnNames(type).isEmpty(); //$NON-NLS-1$
    }

    private static List<String> contentColumnNames(TypeItem type)
    {
        if (!(type instanceof Type table) || !"ValueTable".equals(Call.typeName(table))) //$NON-NLS-1$
            return List.of();
        var columns = ValueTableDynamicContextDefProvider.getColumnCollectionType(table);
        if (!(columns instanceof TypeContainerDef))
            return List.of();
        return columns.allTypes().stream().filter(Type.class::isInstance).map(Type.class::cast)
            .filter(collection -> !collection.eIsProxy() && collection.getContextDef() != null)
            .flatMap(collection -> collection.getContextDef().getProperties().stream())
            .filter(DerivedProperty.class::isInstance).map(Property::getName).distinct().toList();
    }

    /** Схема из описания содержимого реквизита или адреса хранилища. */
    static boolean hasDeclaredExternalColumns(Invocation invocation, FeatureAccess access)
    {
        Entry entry = RULES.get(Call.lower(access.getName()));
        if (entry == null || IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(invocation.eResource().getURI()) == null)
            return false;
        List<TypeItem> contents = switch (entry.rule())
        {
            case STORAGE_CONTENT -> new Call(invocation, access)
                .annotatedContents(((DynamicFeatureAccess)access).getSource(), "ValueStorage"); //$NON-NLS-1$
            case STORED_VALUE, READ_JSON_VALUE -> new Call(invocation, access).annotatedContents(
                invocation.getParams().isEmpty() ? null : invocation.getParams().get(0), "String"); //$NON-NLS-1$
            default -> List.of();
        };
        return !contents.isEmpty() && contents.stream().allMatch(item -> item instanceof Type type
            && !hasIncompleteUnloadColumns(type)
            && (hasCompleteUnloadColumns(type) || !contentColumnNames(type).isEmpty()));
    }

    /** Сервисы системы типов BSL: одни на всю среду, берутся при первом вызове. */
    private record Services(TypesComputer types, DynamicFeatureAccessComputer features, IScopeProvider scopes,
        IRuntimeVersionSupport versions, InvocationTypesComputerExtensionRegistry registry,
        ValueTableDynamicContextDefProvider valueTables)
    {
        private static volatile Services instance;

        static Services of(Resource resource)
        {
            Services current = instance;
            if (current != null)
                return current;
            IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(resource.getURI());
            current = new Services(rsp.get(TypesComputer.class), rsp.get(DynamicFeatureAccessComputer.class),
                rsp.get(IScopeProvider.class), rsp.get(IRuntimeVersionSupport.class),
                rsp.get(InvocationTypesComputerExtensionRegistry.class),
                rsp.get(ValueTableDynamicContextDefProvider.class));
            instance = current;
            return current;
        }
    }

    /** Один вызов: {@code РодительскаяСтруктураТипа} — получатель, {@code МассивПараметров} — параметры. */
    private static final class Call
    {
        final Invocation invocation;
        final FeatureAccess access;
        final String name;
        final List<Expression> params;
        final Resource resource;
        final Services services;
        final Environments environments;

        Call(Invocation invocation, FeatureAccess access)
        {
            this.invocation = invocation;
            this.access = access;
            this.name = access.getName();
            this.params = invocation.getParams();
            this.resource = invocation.eResource();
            this.services = Services.of(resource);
            Environmental environmental = EcoreUtil2.getContainerOfType(invocation, Environmental.class);
            this.environments = environmental != null ? environmental.environments() : Environments.ALL;
        }

        // ---- выбор правила ----

        boolean inContext(Context context)
        {
            return switch (context)
            {
                case ANY -> true;
                case GLOBAL -> access instanceof StaticFeatureAccess;
                case VALUE_TABLE_OR_TREE -> receiverTypes().stream().anyMatch(type -> isValueTable(type)
                    || "ValueTree".equals(typeName(type))); //$NON-NLS-1$
                case COMMON -> COMMON_MODULES.contains(lower(receiverModule()));
                case PRINT_MANAGEMENT -> PRINT_MANAGEMENT_MODULES.contains(lower(receiverModule()));
            };
        }

        /** Имя общего модуля-получателя; у вызова без получателя — модуль, в котором вызов записан. */
        String receiverModule()
        {
            if (access instanceof DynamicFeatureAccess dynamic)
                return dynamic.getSource() instanceof StaticFeatureAccess source ? source.getName() : null;
            URI uri = resource.getURI();
            return uri.segmentCount() >= 2 ? URI.decode(uri.segment(uri.segmentCount() - 2)) : null;
        }

        boolean computedByOthers()
        {
            for (IInvocationTypesComputerExtension computer : services.registry().getComputer(name))
                if (!(computer instanceof BslInvocationTypeRules) && !computer.getTypes(invocation).isEmpty())
                    return true;
            return false;
        }

        List<TypeItem> compute(Rule rule)
        {
            return switch (rule)
            {
                case COMMON_MODULE -> commonModule();
                case ATTRIBUTES_VALUES -> attributesValues();
                case ATTRIBUTE_VALUE -> attributeValue();
                case COPY_RECURSIVE -> copyRecursive();
                case ROW_TO_STRUCTURE -> rowToStructure();
                case TABLE_TO_ARRAY -> tableToArray();
                case PRINT_FORM_TEMPLATE -> printFormTemplate();
                case OBJECT_MANAGER -> objectManager();
                case COLLECTION_ADD -> collectionAdd();
                case COPY_COLUMNS -> copyColumns();
                case UNLOAD_COLUMN -> unloadColumn();
                case FORM_DATA_TO_VALUE -> formDataToValue();
                case READ_JSON -> readJson();
                case STORED_VALUE -> storedValue();
                case READ_JSON_VALUE -> readJsonValue();
                case STORAGE_CONTENT -> storageContent();
                case SPREADSHEET_TO_VALUE_TABLE -> spreadsheetToValueTable();
                case COMPOSITION_OUTPUT -> compositionOutputTypes(invocation, this::typesOf);
                case REFERENCE_OBJECT -> referenceObject();
            };
        }

        // ---- правила ----

        /** Тип конкретной ссылки сохраняется. В результате ЛюбаяСсылка.ПолучитьОбъект() сохраняем Неопределено. */
        List<TypeItem> referenceObject()
        {
            if (!(access instanceof DynamicFeatureAccess) || !invocation.getParams().isEmpty())
                return null;
            if (!BslReferenceObjectType.isAnyRefReceiver(receiverTypes().stream().map(Call::typeName).toList()))
                return null;

            var scope = services.scopes().getScope(invocation, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            var description = scope.getSingleElement(QualifiedName.create(BslReferenceObjectType.NAME));
            List<TypeItem> stock = stockTypes();
            EObject resolved = description == null ? null : EcoreUtil.resolve(description.getEObjectOrProxy(), invocation);
            if (stock.isEmpty() || !(resolved instanceof TypeSet type) || type.eIsProxy())
                return null;
            List<TypeItem> result = new ArrayList<>();
            result.add(type);
            for (TypeItem item : stock)
                if (!BslReferenceObjectType.isObjectCategory(typeName(item)))
                    addDistinct(result, item);
            return result;
        }

        /** {@code ВычислитьОбщийМодуль}. */
        List<TypeItem> commonModule()
        {
            String moduleName = stringValue(param(0));
            if (moduleName == null || !IDENTIFIER.matcher(moduleName).matches() || commonModuleMd(moduleName) == null)
                return null;
            VariablesScopeSpec spec = BslFactory.eINSTANCE.createVariablesScopeSpec();
            spec.setModule(EcoreUtil2.getContainerOfType(invocation, Module.class));
            spec.setMethod(EcoreUtil2.getContainerOfType(invocation, Method.class));
            spec.setEnvironments(environments);
            IScope scope = services.scopes().getScope(spec, BslPackage.Literals.FAKE_REFERENCE__PROPERTY);
            IEObjectDescription element = scope.getSingleElement(QualifiedName.create(moduleName));
            if (element == null)
                return null;
            EObject property = EcoreUtil.resolve(element.getEObjectOrProxy(), invocation);
            return property instanceof Property found ? new ArrayList<>(found.getTypes()) : null;
        }

        /** {@code ВычислитьЗначенияРеквизитовОбъектаБСП}. */
        List<TypeItem> attributesValues()
        {
            if (params.size() < 2)
                return null;
            String names = stringValue(param(1));
            Type structure = null;
            if (names == null)
            {
                List<TypeItem> nameTypes = typesOf(param(1));
                if (!nameTypes.isEmpty() && "Structure".equals(typeName(nameTypes.get(0))) //$NON-NLS-1$
                    && resolve(nameTypes.get(0)) instanceof Type type)
                    structure = type;
                else
                    return null;
            }
            boolean single = true;
            List<TypeItem> refs = typesOf(param(0));
            if (!refs.isEmpty() && "Array".equals(typeName(refs.get(0)))) //$NON-NLS-1$
            {
                single = false;
                refs = new ArrayList<>(TypeSystemUtil.getCollectionElementTypes(List.of(refs.get(0)), invocation));
            }
            Type result = null;
            if (!refs.isEmpty())
                result = attributesStructure(refs.get(0), names);
            if (result == null)
                result = structure != null ? copyStructure(structure, completeArgumentFields(param(1), List.of(structure)))
                    : namesStructure(names);
            if (result == null)
                return null;
            if (single)
                return List.of(result);
            return List.of(mapType(refs, List.of(result)));
        }

        /** Проекция пустого запроса, как в ИР {@code ВычислитьЗначенияРеквизитовОбъектаБСП}. */
        Type attributesStructure(TypeItem ref, String names)
        {
            if (names == null || names.isBlank())
                return null;
            TypeItem resolved = resolve(ref);
            MdObject metadata = resolved == null ? null : MdTypeUtil.getTypeProducer(resolved);
            if (metadata == null || metadata.eIsProxy())
                return null;
            String tableKind = metadata.eClass().getName();
            String tableName = metadata.getName();
            if (tableName == null || !IDENTIFIER.matcher(tableName).matches() || !IDENTIFIER.matcher(tableKind).matches())
                return null;
            List<String> selection = new ArrayList<>();
            Set<String> keys = new LinkedHashSet<>();
            for (String part : names.replace("\r", "").replace("\n", " ").split(",")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
            {
                String[] pathAndAlias = ALIAS.split(part.trim(), 2);
                String[] segments = pathAndAlias[0].trim().split("\\.", -1); //$NON-NLS-1$
                for (int i = 0; i < segments.length; i++)
                {
                    segments[i] = segments[i].trim();
                    if (!IDENTIFIER.matcher(segments[i]).matches())
                        return null;
                }
                String key = pathAndAlias.length > 1 ? pathAndAlias[1].trim() : String.join("", segments); //$NON-NLS-1$
                if (!IDENTIFIER.matcher(key).matches() || !keys.add(key))
                    return null;
                selection.add("Т." + String.join(".", segments) + " КАК " + key); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            String query = "ВЫБРАТЬ ПЕРВЫЕ 0 " + String.join(", ", selection) //$NON-NLS-1$ //$NON-NLS-2$
                + " ИЗ " + tableKind + "." + tableName + " КАК Т"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            Map<String, Collection<TypeItem>> projection =
                BslQueryResultTypes.virtualQueryFields(invocation, query, environments, this::platformType);
            if (projection == null)
                return null;
            Map<String, Collection<TypeItem>> byName = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            byName.putAll(projection);
            Map<String, Collection<TypeItem>> fields = new LinkedHashMap<>();
            for (String key : keys)
            {
                Collection<TypeItem> types = byName.get(key);
                if (types == null)
                    return null;
                fields.put(key, types);
            }
            Type result = newAttributeStructure(fields);
            if (result != null)
                result.eAdapters().add(new ComputedAttributeFields());
            return result;
        }

        /** {@code Новый Структура(ИменаРеквизитов)}: ключи без типов; не имена — структуры нет. */
        Type namesStructure(String names)
        {
            if (names == null || names.isBlank())
                return null;
            Map<String, Collection<TypeItem>> fields = new LinkedHashMap<>();
            for (String part : names.split(",")) //$NON-NLS-1$
            {
                String key = part.trim();
                if (!IDENTIFIER.matcher(key).matches())
                    return null;
                fields.put(key, List.of());
            }
            return completeStructure(newAttributeStructure(fields));
        }

        private Type newAttributeStructure(Map<String, Collection<TypeItem>> fields)
        {
            BslDerivedPropertySource source = fields.isEmpty() ? null : attributeStructureSource(invocation);
            return newStructure(fields, () -> source);
        }

        private static BslDerivedPropertySource attributeStructureSource(Invocation call)
        {
            Resource resource = call.eResource();
            FeatureAccess access = call.getMethodAccess();
            if (resource == null || resource.getURI() == null || access == null)
                return null;
            var names = NodeModelUtils.findNodesForFeature(access, BslPackage.Literals.FEATURE_ACCESS__NAME);
            Method method = EcoreUtil2.getContainerOfType(call, Method.class);
            EObject scope = method == null ? EcoreUtil2.getContainerOfType(call, Module.class) : method;
            ICompositeNode node = scope == null ? null : NodeModelUtils.findActualNodeFor(scope);
            if (node == null || names.isEmpty())
                return null;
            var source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
            source.setModuleUri(resource.getURI().toString());
            if (method != null)
                source.setMethodName(method.getName());
            source.setLocalOffset(names.get(0).getOffset() - node.getTotalOffset());
            return source;
        }

        /** {@code ВычислитьЗначениеРеквизитаОбъектаБСП}: значение реквизита пустой ссылки первого подходящего типа. */
        List<TypeItem> attributeValue()
        {
            if (params.size() < 2)
                return null;
            String attribute = stringValue(param(1));
            if (attribute == null || !IDENTIFIER.matcher(attribute).matches())
                return null;
            if ("Представление".equalsIgnoreCase(attribute)) //$NON-NLS-1$
            {
                Type string = platformType("String"); //$NON-NLS-1$
                return string == null ? null : List.of(string);
            }
            for (TypeItem ref : typesOf(param(0)))
            {
                if (MdTypeUtil.getTypeProducer(ref) == null)
                    continue;
                Property property = propertyByPath(List.of(ref), attribute);
                if (property != null)
                    return new ArrayList<>(property.getTypes());
            }
            return null;
        }

        /** {@code ВычислитьФункцияКопированияПараметра}. */
        List<TypeItem> copyRecursive()
        {
            Expression source = param(0);
            List<TypeItem> types = typesOf(source);
            return types.isEmpty() ? null : copyStructureCompositions(source, types, true);
        }

        /** {@code ВычислитьСтрокаТаблицыЗначенийВСтруктуруБСП}. */
        List<TypeItem> rowToStructure()
        {
            Expression row = param(0);
            Type structure = row == null ? null : rowStructure(typesOf(row), row, true);
            return structure == null ? null : List.of(structure);
        }

        /** {@code ВычислитьТаблицаЗначенийВМассивБСП}: массив структур строки {@code Таблица[0]}. */
        List<TypeItem> tableToArray()
        {
            if (params.isEmpty())
                return null;
            Expression table = param(0);
            List<TypeItem> rows = new ArrayList<>(TypeSystemUtil.getCollectionElementTypes(typesOf(table), invocation));
            Type structure = rowStructure(rows, table, false);
            return List.of(arrayType(structure == null ? List.of() : List.of(structure)));
        }

        /** {@code ВычислитьМакетПечатнойФормыБСП}: макет по полному имени «Документ.Х.Макет» или «ОбщийМакет.Х». */
        List<TypeItem> printFormTemplate()
        {
            String path = stringValue(param(0));
            if (path == null)
                return null;
            String[] parts = path.trim().split("\\."); //$NON-NLS-1$
            BasicTemplate template = null;
            if (parts.length == 2 && ("ОбщийМакет".equalsIgnoreCase(parts[0]) || "CommonTemplate".equalsIgnoreCase(parts[0]))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                Configuration configuration = configuration();
                if (configuration != null)
                    for (BasicTemplate common : configuration.getCommonTemplates())
                        if (parts[1].equalsIgnoreCase(common.getName()))
                            template = common;
            }
            else if (parts.length == 3)
            {
                MdObject owner = managerProducer(parts[0], parts[1]);
                var feature = owner == null ? null : owner.eClass().getEStructuralFeature("templates"); //$NON-NLS-1$
                if (feature != null && owner.eGet(feature) instanceof List<?> templates)
                    for (Object candidate : templates)
                        if (candidate instanceof BasicTemplate basic && parts[2].equalsIgnoreCase(basic.getName()))
                            template = basic;
            }
            String typeName = template == null ? null : templateTypeName(template.getTemplateType());
            Type type = typeName == null ? null : platformType(typeName);
            return type == null ? null : List.of(type);
        }

        /**
         * {@code ТаблицаЗначенийИзТабличногоДокументаЛкс}: таблица значений с колонками по тексту первой строки
         * табличного документа макета. Типы значений колонок неизвестны — правило задаёт только имена.
         */
        List<TypeItem> spreadsheetToValueTable()
        {
            SpreadsheetDocument document = params.isEmpty() ? null : tabularDocument(param(0));
            List<String> names = document == null ? List.of() : firstRowNames(document);
            if (names.isEmpty())
                return null;
            List<Property> columns = new ArrayList<>();
            for (String name : names)
                columns.add(newProperty(name, List.of(), true));
            // Имена подсказаны по заголовку макета. Преобразование не доказывает, что только они будут в результате.
            Type table = projectedTable(new UnloadColumns(columns, false));
            return table == null ? null : List.of(table);
        }

        /** Макет табличного документа, переданный аргументом или присвоенный переменной перед вызовом. */
        SpreadsheetDocument tabularDocument(Expression expression)
        {
            for (Expression origin : origins(expression))
            {
                Invocation call = templateCall(origin);
                if (call == null)
                    continue;
                BasicTemplate template = templateOf(call);
                EObject content = template == null ? null : template.getTemplate();
                if (content != null && content.eIsProxy())
                    content = EcoreUtil.resolve(content, invocation);
                if (content instanceof SpreadsheetDocument document)
                    return document;
            }
            return null;
        }

        static Invocation templateCall(Expression expression)
        {
            if (!(expression instanceof Invocation call) || call.getMethodAccess() == null)
                return null;
            String name = lower(call.getMethodAccess().getName());
            return Set.of("получитьмакет", "gettemplate", "получитьобщиймакет", "getcommontemplate") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                .contains(name) ? call : null;
        }

        BasicTemplate templateOf(Invocation call)
        {
            if (call.getParams().isEmpty())
                return null;
            String name = stringValue(call.getParams().get(0));
            if (name == null || name.isBlank())
                return null;
            String method = lower(call.getMethodAccess().getName());
            Configuration configuration = configuration();
            if (Set.of("получитьобщиймакет", "getcommontemplate").contains(method)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (configuration == null)
                    return null;
                String shortName = name.substring(name.lastIndexOf('.') + 1);
                for (BasicTemplate common : configuration.getCommonTemplates())
                    if (shortName.equalsIgnoreCase(common.getName()))
                        return common;
                return null;
            }
            MdObject owner = call.getMethodAccess() instanceof DynamicFeatureAccess dynamic
                ? mdOfTypes(typesOf(dynamic.getSource())) : moduleOwner();
            if (owner == null)
                return null;
            var feature = owner.eClass().getEStructuralFeature("templates"); //$NON-NLS-1$
            if (feature == null || !(owner.eGet(feature) instanceof List<?> templates))
                return null;
            for (Object candidate : templates)
                if (candidate instanceof BasicTemplate basic && name.equalsIgnoreCase(basic.getName()))
                    return basic;
            return null;
        }

        MdObject moduleOwner()
        {
            Module module = EcoreUtil2.getContainerOfType(invocation, Module.class);
            return module != null && module.getOwner() instanceof MdObject md ? md : null;
        }

        MdObject mdOfTypes(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                MdObject md = MdTypeUtil.getTypeProducer(resolve(item));
                if (md != null)
                    return md;
                md = mdByTypeName(typeName(resolve(item)));
                if (md != null)
                    return md;
            }
            return null;
        }

        /**
         * Объект метаданных по имени типа ({@code DataProcessor.Имя}, {@code СправочникСсылка.Имя}):
         * поиск по папке метаданных, как в {@code BslLiteralValues.mdByKind}.
         */
        MdObject mdByTypeName(String type)
        {
            int dot = type.indexOf('.');
            if (dot <= 0)
                return null;
            String prefix = type.substring(0, dot);
            String folder = MdTypeMapping.anyToFolder(prefix);
            if (folder == null && prefix.endsWith("Manager")) //$NON-NLS-1$
                folder = MdTypeMapping.anyToFolder(prefix.substring(0, prefix.length() - 7));
            Configuration configuration = folder == null ? null : configuration();
            if (configuration == null)
                return null;
            String name = type.substring(dot + 1);
            int next = name.indexOf('.');
            if (next > 0)
                name = name.substring(0, next);
            var feature = configuration.eClass()
                .getEStructuralFeature(Character.toLowerCase(folder.charAt(0)) + folder.substring(1)); //$NON-NLS-1$
            if (feature == null || !(configuration.eGet(feature) instanceof List<?> objects))
                return null;
            for (Object object : objects)
                if (object instanceof MdObject md && name.equalsIgnoreCase(md.getName()))
                    return md;
            return null;
        }

        /** Текст ячеек нулевой строки макета в порядке колонок. */
        static List<String> firstRowNames(SpreadsheetDocument document)
        {
            Row row = document.getRows().get(Integer.valueOf(0));
            if (row == null)
                return List.of();
            SheetAccessor sheet;
            try
            {
                sheet = new SheetAccessor(document);
            }
            catch (RuntimeException failure)
            {
                return List.of();
            }
            Map<Integer, Cell> cells = new TreeMap<>();
            for (var entry : row.getCells())
                if (entry.getValue() != null)
                    cells.put(entry.getKey(), entry.getValue());
            List<String> names = new ArrayList<>();
            Set<String> used = new HashSet<>();
            for (Cell cell : cells.values())
            {
                String name = cellName(sheet, cell);
                if (name != null && !name.isBlank() && used.add(name))
                    names.add(name);
            }
            return names;
        }

        static String cellName(SheetAccessor sheet, Cell cell)
        {
            String text = null;
            try
            {
                text = sheet.getCellText(cell);
            }
            catch (RuntimeException failure)
            {
                // Текст недоступен — берём параметр ячейки.
            }
            if (text == null || text.isBlank())
                text = cell.getParameter();
            if (text == null || text.isBlank())
                text = cell.getDetailParameter();
            if ((text == null || text.isBlank()) && cell.getText() != null)
                for (String translation : cell.getText().getContent().values())
                    if (translation != null && !translation.isBlank())
                    {
                        text = translation;
                        break;
                    }
            return text == null ? null : text.strip();
        }

        /** {@code ВычислитьПолучитьМенеджерЛкс}: менеджер по ссылке или по полному имени «Справочник.Х». */
        List<TypeItem> objectManager()
        {
            if (params.isEmpty())
                return null;
            String fullName = stringValue(param(0));
            if (fullName != null)
            {
                String[] parts = fullName.trim().split("\\."); //$NON-NLS-1$
                Type manager = parts.length == 2 ? managerType(MdTypeMapping.anyToEnSing(parts[0]), parts[1]) : null;
                return manager == null ? null : List.of(manager);
            }
            for (TypeItem type : typesOf(param(0)))
            {
                MdObject md = MdTypeUtil.getTypeProducer(type);
                Type manager = md == null ? null : managerType(md.eClass().getName(), md.getName());
                if (manager != null)
                    return List.of(manager);
            }
            return null;
        }

        /**
         * {@code ВычислитьКоллекцияДобавить}: из нескольких типов элемента штатного результата
         * ({@code Элементы.Добавить(Тип("…"))}) — тип, указанный параметром {@code Тип("…")} или {@code ТипЗнч(…)}.
         */
        List<TypeItem> collectionAdd()
        {
            if (params.isEmpty() || param(0) == null)
                return null;
            List<TypeItem> stock = stockTypes();
            if (stock.size() < 2)
                return null;
            return collectionAdd(stock, collectionAddTypeIndex(receiverTypes()), false);
        }

        /** Позиция аргумента из ИР: у «Вставить» и «ВсеЭлементыФормы» тип второй, у остальных первый. */
        int collectionAddTypeIndex(List<TypeItem> owners)
        {
            if (name.equalsIgnoreCase("Вставить") || name.equalsIgnoreCase("Insert")) //$NON-NLS-1$ //$NON-NLS-2$
                return 1;
            long formCollections = owners.stream().filter(type -> "FormAllItems".equals(typeName(type))).count(); //$NON-NLS-1$
            if (formCollections == 0)
                return 0;
            return formCollections == owners.size() ? 1 : -1;
        }

        List<TypeItem> collectionAdd(List<TypeItem> stock, int index, boolean signatureOnly)
        {
            if (index < 0)
                return null;
            Expression typeExpression = param(index);
            String typeLiteral = typeLiteral(typeExpression);
            if (typeLiteral != null)
            {
                String literal = typeLiteral.trim();
                for (TypeItem candidate : stock)
                    if (literal.equalsIgnoreCase(typeName(candidate)) || literal.equalsIgnoreCase(typeNameRu(candidate)))
                        return List.of(candidate);
                if (signatureOnly)
                    return null;
                Type type = typeByName(typeLiteral);
                if (type == null)
                    return null;
                for (TypeItem candidate : stock)
                    if (typeName(type).equals(typeName(candidate)))
                        return List.of(candidate);
                return List.of(type);
            }
            Expression valueTypeOf = typeOfArgument(typeExpression);
            if (valueTypeOf == null)
                return null;
            List<TypeItem> types = typesOf(valueTypeOf);
            return types.isEmpty() ? null : new ArrayList<>(types);
        }

        /**
         * {@code ВычислитьСкопироватьКолонки}: таблица значений с колонками получателя; имена колонок —
         * второй параметр у {@code Скопировать/Выгрузить}, первый у остальных.
         * Явный список у {@code Скопировать} уточняет состав результата так же, как у выгрузки.
         */
        List<TypeItem> copyColumns()
        {
            int copyArgument = valueTableCopyColumnArgument(name);
            List<TypeItem> receivers = receiverTypes();
            List<TypeItem> trees = copyValueTrees(invocation, access, receivers);
            if (trees != null)
                return trees;
            if (copyArgument >= 0 && receivers.stream().noneMatch(Call::isValueTable))
                return null;
            String names = columnArgument(copyArgument >= 0 ? copyArgument : unloadColumnArgument(name));
            if (copyArgument >= 0 && names != null && !names.isBlank())
                return explicitTableCopy(receivers, names);
            if (names == null)
                return null;
            List<Property> all = concreteColumns(allRowProperties(receiverRows()));
            if (all.isEmpty() && names.isBlank())
                return null;
            List<Property> columns = names.isBlank() ? all : columnsByNames(all, names, false);
            UnloadColumns source = unloadSourceColumns(receivers, invocation);
            Expression receiver = access instanceof DynamicFeatureAccess dynamic ? dynamic.getSource() : null;
            boolean complete = source != null ? !names.isBlank() || source.complete()
                : copyArgument >= 0 && completeSourceColumns(receiver, receivers, all, false);
            Type table = columns != null ? projectedTable(new UnloadColumns(columns, complete)) : null;
            return table == null ? null : List.of(table);
        }

        private static boolean isValueTable(TypeItem type)
        {
            return "ValueTable".equals(typeName(type)); //$NON-NLS-1$
        }

        private List<Property> tableColumns(List<TypeItem> receivers)
        {
            List<Property> columns = new ArrayList<>();
            for (TypeItem item : receivers)
                if (isValueTable(item))
                    for (TypeItem row : rowsOf(List.of(item)))
                        mergeTabularColumns(columns, concreteColumns(properties(List.of(row))));
            return columns;
        }

        private String columnArgument(int index)
        {
            Expression argument = param(index);
            return argument == null || argument instanceof com._1c.g5.v8.dt.bsl.model.EmptyExpression
                ? "" : stringValue(argument); //$NON-NLS-1$
        }

        List<TypeItem> explicitTableCopy(List<TypeItem> receivers, String names)
        {
            UnloadColumns projection = explicitColumnProjection(tableColumns(receivers), names);
            Type table = projection.complete() ? projectedTable(projection) : null;
            return table == null ? null : List.of(table);
        }

        Type groupedTable(Type receiver, boolean keepOriginal)
        {
            List<Property> source = tableColumns(List.of(receiver));
            List<Property> selected = new ArrayList<>();
            boolean complete = !keepOriginal;
            for (int index = 0; index < 2; index++)
            {
                String names = columnArgument(index);
                if (names != null && names.isBlank())
                    continue;
                UnloadColumns part = names == null ? new UnloadColumns(List.of(), false)
                    : explicitColumnProjection(source, names);
                mergeColumnNames(selected, part.columns());
                complete &= part.complete();
            }
            Expression boundSource = null;
            boolean inputComplete = hasCompleteUnloadColumns(receiver);
            if (!complete)
            {
                selected = source;
                complete = inputComplete;
                if (!complete && access instanceof DynamicFeatureAccess grouping)
                    boundSource = grouping.getSource();
            }
            return projectedTable(new UnloadColumns(selected, complete), boundSource);
        }

        /**
         * Имена из параметра. Колонки нет в известном составе: если в типе колонок нет вообще
         * и таблица не собрана конструктором, имя принимается. Для явной выгрузки коллекции формы
         * имена берутся из параметра, даже если исходный тип содержит лишь часть её реквизитов.
         */
        private List<Property> columnsByNames(List<Property> all, String names, boolean allowMissing)
        {
            List<Property> selected = new ArrayList<>();
            boolean missing = false;
            for (String part : names.split(",")) //$NON-NLS-1$
            {
                String columnName = part.trim();
                if (columnName.isEmpty() || !IDENTIFIER.matcher(columnName).matches())
                    return null;
                Property column = byName(all, columnName);
                if (column == null)
                {
                    missing = true;
                    Type arbitrary = platformType("Arbitrary"); //$NON-NLS-1$
                    List<TypeItem> types = new ArrayList<>();
                    if (arbitrary != null)
                        types.add(arbitrary);
                    selected.add(newProperty(columnName, types, true));
                }
                else
                    selected.add(column);
            }
            if (!missing || allowMissing)
                return selected;
            Expression source = access instanceof DynamicFeatureAccess dynamic ? dynamic.getSource() : null;
            // Известные колонки или пустой конструктор: чужое имя не выдумываем.
            if (!all.isEmpty() || BslLiteralValues.rootedInValueTableConstructor(source))
                return null;
            return selected;
        }

        /** Шаблон «ИмяКолонки» не входит в известный состав. */
        private static List<Property> concreteColumns(List<Property> properties)
        {
            List<Property> result = new ArrayList<>();
            for (Property property : properties)
                if (property != null && !property.isDependsOnMetadata())
                    result.add(property);
            return result;
        }

        UnloadColumns unloadColumns(List<TypeItem> receivers, int argumentIndex)
        {
            UnloadColumns source = unloadSourceColumns(receivers, invocation);
            if (source == null)
                return null;
            Expression argument = param(argumentIndex);
            String names = argument == null || text(argument).isEmpty() ? "" : stringValue(argument); //$NON-NLS-1$
            UnloadColumns result = source;
            if (names == null)
                result = new UnloadColumns(source.columns(), false);
            else if (!names.isBlank())
                result = explicitColumnProjection(source.columns(), names);
            return result;
        }

        private UnloadColumns explicitColumnProjection(List<Property> source, String names)
        {
            List<Property> selected = columnsByNames(source, names, true);
            return selected == null || selected.isEmpty()
                ? new UnloadColumns(List.of(), false) : new UnloadColumns(selected, true);
        }

        List<TypeItem> collectionUnload(List<TypeItem> receivers, int argumentIndex)
        {
            UnloadColumns result = unloadColumns(receivers, argumentIndex);
            Type table = result == null ? null : projectedTable(result);
            return table == null ? null : List.of(table);
        }

        private Type projectedTable(UnloadColumns result)
        {
            return projectedTable(result, null);
        }

        private Type projectedTable(UnloadColumns result, Expression boundSource)
        {
            List<Property> columnsForResult = new ArrayList<>();
            mergeColumnNames(columnsForResult, result.columns());
            Type table = valueTableType(columnsForResult);
            if (table == null)
                return null;
            TypeItem row = table.getCollectionElementTypes().allTypes().get(0);
            TypeItem columns = ValueTableDynamicContextDefProvider.getColumnCollectionType(table).allTypes().get(0);
            table.eAdapters().add(new UnloadComposition(result.complete(), boundSource));
            row.eAdapters().add(new UnloadComposition(result.complete(), boundSource));
            columns.eAdapters().add(new UnloadComposition(result.complete(), boundSource));
            return table;
        }

        /** {@code ВычислитьТаблицаЗначенийВыгрузитьКолонку}: массив значений колонки (имя или номер). */
        List<TypeItem> unloadColumn()
        {
            if (params.isEmpty() || receiverTypes().stream().anyMatch(type -> typeName(type).startsWith("CommonModule"))) //$NON-NLS-1$
                return null;
            List<Property> columns = rowProperties(receiverRows());
            Property column = null;
            if (param(0) instanceof NumberLiteral number)
            {
                int index = parseIndex(text(number));
                if (index >= 0 && index < columns.size())
                    column = columns.get(index);
            }
            else
            {
                String columnName = stringValue(param(0));
                if (columnName != null && IDENTIFIER.matcher(columnName).matches())
                    column = byName(columns, columnName);
            }
            return column == null || column.getTypes().isEmpty() ? null
                : List.of(arrayType(new ArrayList<>(column.getTypes())));
        }

        /** {@code ВычислитьДанныеФормыВЗначение}: тип из второго параметра {@code Тип("…")}. */
        List<TypeItem> formDataToValue()
        {
            String typeLiteral = params.size() < 2 ? null : typeLiteral(param(1));
            Type type = typeLiteral == null ? null : typeByName(typeLiteral);
            return type == null ? null : List.of(type);
        }

        /** {@code ВычислитьПрочитатьJSON}: тип из JSON с учётом параметра «ПрочитатьВСоответствие». */
        List<TypeItem> readJson()
        {
            return readJson(false);
        }

        private List<TypeItem> readJson(boolean requireReaderText)
        {
            String flag = text(param(1));
            boolean structures = flag.isEmpty() || flag.equalsIgnoreCase("Ложь") || flag.equalsIgnoreCase("False"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean maps = flag.equalsIgnoreCase("Истина") || flag.equalsIgnoreCase("True"); //$NON-NLS-1$ //$NON-NLS-2$
            List<TypeItem> types = params.size() <= 2 && (structures || maps)
                ? readJsonText(structures, requireReaderText) : List.of();
            if (!types.isEmpty() || requireReaderText)
                return types;

            List<String> names;
            if (structures)
                names = List.of("Array", "Structure"); //$NON-NLS-1$ //$NON-NLS-2$
            else if (maps)
                names = List.of("Array", "Map"); //$NON-NLS-1$ //$NON-NLS-2$
            else
                names = List.of("Array", "Structure", "Map"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            types = new ArrayList<>();
            for (String typeName : names)
            {
                Type type = platformType(typeName);
                if (type != null)
                    types.add(type);
            }
            return types.isEmpty() ? null : types;
        }

        List<TypeItem> readJsonText(boolean structures, boolean requireReaderText)
        {
            Expression readerText = jsonReaderText(param(0));
            if (readerText == null && requireReaderText)
                return List.of();
            List<Expression> texts = readerText == null ? origins(param(0)) : List.of(readerText);
            List<TypeItem> types = new ArrayList<>();
            for (Expression origin : texts)
            {
                String json = stringValue(origin);
                Object data = json == null ? null : Json.parse(json);
                if (data == null || structures && !Json.allKeysAreNames(data))
                    return List.of();
                TypeItem type = jsonType(data, structures, jsonPropertySource(origin), true);
                if (type == null)
                    return List.of();
                types.add(type);
            }
            return types;
        }

        /** Ближайшая установка строки на новом ЧтениеJSON в том же линейном участке кода. */
        private Expression jsonReaderText(Expression argument)
        {
            if (!(argument instanceof StaticFeatureAccess reader) || reader.getName() == null)
                return null;
            String readerName = reader.getName();
            Statement statement = EcoreUtil2.getContainerOfType(invocation, Statement.class);
            if (!(statement instanceof ReturnStatement || statement instanceof SimpleStatement)
                || !statement.eContainingFeature().isMany()
                || !(statement.eContainer().eGet(statement.eContainingFeature(), false) instanceof List<?> statements)
                || referencesVariable(statement, readerName, invocation))
                return null;

            int index = statements.indexOf(statement);
            Expression text = null;
            for (int i = index - 1; i >= 0 && statements.get(i) instanceof SimpleStatement previous; i--)
            {
                BslNodeLookup.checkCanceled();
                if (previous.getLeft() instanceof StaticFeatureAccess target
                    && readerName.equalsIgnoreCase(target.getName()))
                {
                    boolean initialized = previous.getRight() instanceof OperatorStyleCreator creator
                        && "JSONReader".equals(McoreUtil.getTypeName(creator.getType())); //$NON-NLS-1$
                    return initialized ? text : null;
                }
                if (previous.getRight() == null && previous.getLeft() instanceof Invocation call
                    && call.getMethodAccess() instanceof DynamicFeatureAccess setter
                    && setter.getSource() instanceof StaticFeatureAccess receiver
                    && readerName.equalsIgnoreCase(receiver.getName())
                    && ("УстановитьСтроку".equalsIgnoreCase(setter.getName()) //$NON-NLS-1$
                        || "SetString".equalsIgnoreCase(setter.getName())) //$NON-NLS-1$
                    && call.getParams().size() == 1)
                {
                    Expression value = call.getParams().get(0);
                    if (referencesVariable(value, readerName, null))
                        return null;
                    if (text == null)
                        text = value;
                }
                else if (referencesVariable(previous, readerName, null))
                    return null;
            }
            return null;
        }

        private static boolean referencesVariable(EObject root, String name, Invocation ignored)
        {
            if (root == null)
                return false;
            if (root instanceof StaticFeatureAccess reference && name.equalsIgnoreCase(reference.getName()))
                return true;
            for (var descendants = root.eAllContents(); descendants.hasNext();)
            {
                BslNodeLookup.checkCanceled();
                EObject child = descendants.next();
                if (child == ignored)
                    descendants.prune();
                else if (child instanceof StaticFeatureAccess reference && name.equalsIgnoreCase(reference.getName()))
                    return true;
            }
            return false;
        }

        /**
         * {@code ВычислитьПолучитьИзВременногоХранилища}: тип значения, которое записала в адрес (строку)
         * функция-писатель ({@link #WRITERS}). В EDT тип не хранится в строке, поэтому аргумент прослеживается
         * по присваиваниям до вызова писателя.
         */
        List<TypeItem> storedValue()
        {
            List<TypeItem> types = writtenTypes(param(0), origins(param(0)));
            if (types.isEmpty())
                types = annotatedContents(param(0), "String"); //$NON-NLS-1$
            return types.isEmpty() ? null : types;
        }

        /** Сам реквизит остаётся хранилищем; комментарий задаёт только результат Получить(). */
        List<TypeItem> storageContent()
        {
            if (!(access instanceof DynamicFeatureAccess dynamic) || !params.isEmpty())
                return null;
            Expression receiver = dynamic.getSource();
            List<TypeItem> receivers = typesOf(receiver, ROOT_TYPES.get() != null && moduleMember(receiver) != null);
            if (receivers.stream().noneMatch(type -> "ValueStorage".equals(typeName(resolve(type))))) //$NON-NLS-1$
                return null;
            return annotatedContents(receiver, "ValueStorage"); //$NON-NLS-1$
        }

        /** Тип содержимого из комментариев реквизитов, от которых получено выражение. */
        List<TypeItem> annotatedContents(Expression expression, String containerName)
        {
            List<TypeItem> result = new ArrayList<>();
            List<Expression> candidates = new ArrayList<>();
            if (expression != null)
                candidates.add(expression);
            for (Expression origin : origins(expression))
                if (!candidates.contains(origin))
                    candidates.add(origin);
            for (Expression origin : candidates)
            {
                if (!(origin instanceof StaticFeatureAccess || origin instanceof DynamicFeatureAccess))
                    continue;
                var entries = services.features().resolveObject((FeatureAccess)origin, environments);
                for (var entry : entries)
                {
                    EObject feature = entry.getFeature();
                    EObject source = feature instanceof DerivedProperty property ? property.getSource() : feature;
                    if (source != null)
                        source = EcoreUtil.resolve(source, invocation);
                    for (TypeItem type : metadataContentTypes(source, containerName, invocation))
                        addDistinct(result, type);
                }
            }
            return result;
        }

        /**
         * {@code ВычислитьПрочитатьЗначениеJSON}: тип значения, записанного в строку писателем, иначе — тип данных
         * из текста JSON строкового литерала.
         */
        List<TypeItem> readJsonValue()
        {
            List<Expression> origins = origins(param(0));
            List<TypeItem> types = writtenTypes(param(0), origins);
            if (types.isEmpty())
                types = annotatedContents(param(0), "String"); //$NON-NLS-1$
            if (!types.isEmpty())
                return types;
            for (Expression origin : origins)
            {
                String json = stringValue(origin);
                Object data = json == null ? null : Json.parse(json);
                if (data == null)
                    continue;
                TypeItem type = jsonType(data, Json.allKeysAreNames(data), jsonPropertySource(origin), origins.size() == 1);
                if (type != null)
                    return List.of(type);
            }
            return null;
        }

        List<TypeItem> writtenTypes(Expression source, List<Expression> origins)
        {
            List<TypeItem> types = new ArrayList<>();
            boolean moduleRoot = ROOT_TYPES.get() != null && moduleMember(source) != null;
            for (Expression origin : origins)
                if (origin instanceof Invocation call && isWriter(call) && !call.getParams().isEmpty())
                {
                    Expression value = call.getParams().get(0);
                    types.addAll(copyStructureCompositions(value, typesOf(value, moduleRoot), origins.size() == 1));
                }
            return types;
        }

        static boolean isWriter(Invocation call)
        {
            return call.getMethodAccess() instanceof StaticFeatureAccess method
                && WRITERS.contains(lower(method.getName()));
        }

        /**
         * Выражения, от которых получено значение {@code expression}: само выражение или правые части присваиваний
         * той же переменной (того же пути {@code А.Б}) до места чтения, рекурсивно. Поиск в других
         * методах разрешён только для подтверждённого члена модуля и той же ссылки на него.
         */
        List<Expression> origins(Expression expression)
        {
            List<Expression> result = new ArrayList<>();
            collectOrigins(expression, offsetOf(invocation), Collections.newSetFromMap(new IdentityHashMap<>()), result);
            return result;
        }

        void collectOrigins(Expression expression, int before, Set<EObject> visited, List<Expression> result)
        {
            if (expression == null || !visited.add(expression))
                return;
            if (!(expression instanceof StaticFeatureAccess || expression instanceof DynamicFeatureAccess)
                || expression instanceof Invocation)
            {
                result.add(expression);
                return;
            }
            String target = withoutSpaces(text(expression));
            Method method = EcoreUtil2.getContainerOfType(expression, Method.class);
            List<SimpleStatement> assignments = assignments(method, target, before);
            if (assignments.isEmpty())
            {
                EObject member = moduleMember(expression);
                if (member != null)
                {
                    Module module = EcoreUtil2.getContainerOfType(expression, Module.class);
                    List<SimpleStatement> candidates = assignments(module, target, Integer.MAX_VALUE);
                    assignments = candidates.stream()
                        .filter(statement -> moduleMember(statement.getLeft()) == member).toList();
                }
            }
            if (assignments.isEmpty())
                result.add(expression);
            for (SimpleStatement statement : assignments)
                collectOrigins(statement.getRight(), offsetOf(statement), visited, result);
        }

        private static EObject moduleMember(Expression expression)
        {
            while (expression instanceof DynamicFeatureAccess dynamic)
                expression = dynamic.getSource();
            if (!(expression instanceof StaticFeatureAccess root))
                return null;
            Module module = EcoreUtil2.getContainerOfType(root, Module.class);
            if (module == null)
                return null;
            Variable implicit = root.getImplicitVariable();
            if (implicit != null)
                return EcoreUtil2.getContainerOfType(implicit, Module.class) == module
                    && EcoreUtil2.getContainerOfType(implicit, Method.class) == null ? implicit : null;
            EObject member = null;
            for (var entry : root.getFeatureEntries())
            {
                EObject feature = entry == null ? null : entry.getFeature();
                if (feature == null || feature.eIsProxy())
                    continue;
                if (!(feature instanceof Property || feature instanceof Variable
                    && EcoreUtil2.getContainerOfType(feature, Module.class) == module
                    && EcoreUtil2.getContainerOfType(feature, Method.class) == null))
                    return null;
                if (feature instanceof DerivedProperty property && property.getSource() instanceof BasicFeature source
                    && !source.eIsProxy())
                    feature = source;
                if (member != null && member != feature)
                    return null;
                member = feature;
            }
            return member;
        }

        static List<SimpleStatement> assignments(EObject scope, String target, int before)
        {
            if (scope == null || target.isEmpty())
                return List.of();
            Resource resource = scope.eResource();
            var index = resource == null ? indexAssignments(scope)
                : ASSIGNMENTS.get(new AssignmentScope(scope), resource, () -> indexAssignments(scope));
            return index.getOrDefault(target, List.of()).stream()
                .filter(statement -> offsetOf(statement) < before).toList();
        }

        private static Map<String, List<SimpleStatement>> indexAssignments(EObject scope)
        {
            long started = System.nanoTime();
            Map<String, List<SimpleStatement>> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            scope.eAllContents().forEachRemaining(object -> {
                BslNodeLookup.checkCanceled();
                if (object instanceof SimpleStatement statement && statement.getRight() != null
                    && statement.getLeft() != null)
                {
                    String left = withoutSpaces(text(statement.getLeft()));
                    result.computeIfAbsent(left, ignored -> new ArrayList<>()).add(statement);
                }
            });
            if (scope instanceof Module)
                SmartContentAssistProcessor.uiBlockLog("typeRules.moduleAssignments", //$NON-NLS-1$
                    "names=" + result.size() + " ms=" + ((System.nanoTime() - started) / 1_000_000L)); //$NON-NLS-1$ //$NON-NLS-2$
            return result;
        }

        /** Источник поля для переноса в секцию возврата посредством штатного TypeSection.fill. */
        private static BslDerivedPropertySource jsonPropertySource(Expression origin)
        {
            Method method = EcoreUtil2.getContainerOfType(origin, Method.class);
            ICompositeNode valueNode = NodeModelUtils.findActualNodeFor(origin);
            ICompositeNode methodNode = method == null ? null : NodeModelUtils.findActualNodeFor(method);
            if (valueNode == null || methodNode == null || method.eResource() == null)
                return null;
            BslDerivedPropertySource source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
            source.setMethodName(method.getName());
            source.setModuleUri(method.eResource().getURI().toString());
            source.setLocalOffset(valueNode.getOffset() - methodNode.getTotalOffset());
            return source;
        }

        /** Тип данных JSON ({@code ОбъектИзТекстаЖСОНЛкс}): объекты — структуры, а если ключ не имя — соответствия. */
        TypeItem jsonType(Object data, boolean structures, BslDerivedPropertySource source, boolean complete)
        {
            if (data == Json.NULL)
                return platformType("Undefined"); //$NON-NLS-1$
            if (data instanceof String)
                return platformType("String"); //$NON-NLS-1$
            if (data instanceof Number)
                return platformType("Number"); //$NON-NLS-1$
            if (data instanceof Boolean)
                return platformType("Boolean"); //$NON-NLS-1$
            if (data instanceof List<?> list)
            {
                List<TypeItem> elements = new ArrayList<>();
                for (Object element : list)
                    addDistinct(elements, jsonType(element, structures, source, complete));
                return arrayType(elements);
            }
            if (!(data instanceof Map<?, ?> object))
                return null;
            if (!structures)
            {
                List<TypeItem> values = new ArrayList<>();
                Map<String, List<TypeItem>> entries = new LinkedHashMap<>();
                for (Map.Entry<?, ?> field : object.entrySet())
                {
                    TypeItem value = jsonType(field.getValue(), false, source, complete);
                    addDistinct(values, value);
                    entries.put((String)field.getKey(), value == null ? List.of() : List.of(value));
                }
                Type string = platformType("String"); //$NON-NLS-1$
                return mapType(string == null ? List.of() : List.of(string), values, entries);
            }
            Map<String, Collection<TypeItem>> fields = new LinkedHashMap<>();
            for (Map.Entry<?, ?> field : object.entrySet())
            {
                TypeItem type = jsonType(field.getValue(), true, source, complete);
                fields.put(String.valueOf(field.getKey()), type == null ? List.of() : List.of(type));
            }
            Type result = newStructure(fields, () -> source == null ? null : EcoreUtil.copy(source));
            return complete ? completeStructure(result) : result;
        }

        /** Простые типы — по одному на имя; составные (структуры с полями и т.п.) — все. */
        static void addDistinct(List<TypeItem> types, TypeItem type)
        {
            if (type == null)
                return;
            if (!(type instanceof com._1c.g5.v8.dt.bsl.model.ExtendedType)
                && !(type instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType) && jsonMapEntries(type).isEmpty())
                for (TypeItem existing : types)
                    if (typeName(existing).equals(typeName(type)))
                        return;
            types.add(type);
        }

        // ---- типы выражений ----

        Expression param(int index)
        {
            return index < params.size() ? params.get(index) : null;
        }

        List<TypeItem> typesOf(Expression expression)
        {
            return typesOf(expression, false);
        }

        List<TypeItem> typesOf(Expression expression, boolean moduleRoot)
        {
            if (expression == null)
                return List.of();
            RootTypes cache = moduleRoot ? ROOT_TYPES.get() : null;
            RootExpression key = cache != null && expression.eResource() == cache.resource
                ? new RootExpression(expression, environments) : null;
            List<TypeItem> cached = key == null ? null : cache.expressions.get(key);
            if (cached != null)
            {
                cache.hits++;
                return cached;
            }
            List<TypeItem> types = services.types().computeTypes(expression, environments);
            if (key != null && types != null && !types.isEmpty())
                cache.expressions.put(key, List.copyOf(types));
            return types == null ? List.of() : types;
        }

        List<TypeItem> receiverTypes()
        {
            return access instanceof DynamicFeatureAccess dynamic ? typesOf(dynamic.getSource()) : List.of();
        }

        /** Штатный тип вызова — как если бы правила не было. */
        List<TypeItem> stockTypes()
        {
            Set<Invocation> stock = STOCK.get();
            stock.add(invocation);
            try
            {
                List<TypeItem> types = services.types().computeTypes(invocation, environments);
                return types == null ? List.of() : types;
            }
            finally
            {
                stock.remove(invocation);
            }
        }

        /**
         * Типы строк получателя. У объединения табличных частей ({@code Если … тч = Объект.Товары … КонецЕсли})
         * штатный разбор коллекции бывает пуст или содержит только одну ветвь: дополняем его строками
         * из присваиваний переменной и произведённых типов каждой табличной части.
         */
        List<TypeItem> receiverRows()
        {
            List<TypeItem> types = receiverTypes();
            List<TypeItem> rows = rowsOf(types);
            List<TypeItem> sections = tabularSections(types);
            for (TypeItem section : assignedTabularSections())
                addDistinct(sections, section);
            for (TypeItem section : sections)
            {
                List<TypeItem> sectionRows = rowsOf(List.of(section));
                if (sectionRows.isEmpty())
                    sectionRows = metadataRows(List.of(section));
                for (TypeItem row : sectionRows)
                    addDistinct(rows, row);
            }
            return rows;
        }

        /** Строки коллекции: штатный разбор (с проверкой {@code isIterable}), затем — элементы напрямую. */
        List<TypeItem> rowsOf(List<TypeItem> types)
        {
            List<TypeItem> rows = new ArrayList<>(TypeSystemUtil.getCollectionElementTypes(types, invocation));
            if (!rows.isEmpty())
                return rows;
            for (TypeItem item : types)
                if (resolve(item) instanceof Type type && type.getCollectionElementTypes() != null)
                    rows.addAll(type.getCollectionElementTypes().allTypes());
            return rows;
        }

        /** Табличные части среди типов получателя (без типов строк). */
        static List<TypeItem> tabularSections(List<TypeItem> types)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem item : types)
                if (isTabularSection(item))
                    addDistinct(result, item);
            return result;
        }

        static boolean isTabularSection(TypeItem item)
        {
            String typeName = typeName(item);
            return typeName.contains("TabularSection") && !typeName.contains("TabularSectionRow"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Табличные части, присвоенные переменной-получателю выше вызова (ветви {@code Если}). */
        List<TypeItem> assignedTabularSections()
        {
            if (!(access instanceof DynamicFeatureAccess dynamic))
                return List.of();
            List<TypeItem> result = new ArrayList<>();
            for (Expression value : assignedValues(dynamic.getSource()))
                for (TypeItem type : typesOf(value))
                    if (isTabularSection(type))
                        addDistinct(result, type);
            return result;
        }

        /**
         * Значения выражения выше места вызова: правые части присваиваний переменной, рекурсивно. В отличие от
         * {@link #origins}, выражение без присваиваний — тоже значение: получатель {@code Объект.Товары}
         * присваиванием не является.
         */
        List<Expression> assignedValues(Expression expression)
        {
            List<Expression> result = new ArrayList<>();
            collectAssignedValues(expression, offsetOf(invocation), Collections.newSetFromMap(new IdentityHashMap<>()),
                result);
            return result;
        }

        void collectAssignedValues(Expression expression, int before, Set<EObject> visited, List<Expression> result)
        {
            if (expression == null || !visited.add(expression))
                return;
            boolean variable = (expression instanceof StaticFeatureAccess || expression instanceof DynamicFeatureAccess)
                && !(expression instanceof Invocation);
            Method method = variable ? EcoreUtil2.getContainerOfType(expression, Method.class) : null;
            List<SimpleStatement> assignments = method == null ? List.of()
                : assignments(method, withoutSpaces(text(expression)), before);
            if (assignments.isEmpty())
            {
                result.add(expression);
                return;
            }
            for (SimpleStatement statement : assignments)
                collectAssignedValues(statement.getRight(), offsetOf(statement), visited, result);
        }

        /** Строки табличной части по метаданным: произведённый тип строки части. */
        List<TypeItem> metadataRows(List<TypeItem> sections)
        {
            List<TypeItem> rows = new ArrayList<>();
            for (TypeItem item : sections)
            {
                MdObject md = MdTypeUtil.getTypeProducer(resolve(item));
                EObject produced = md instanceof DbObjectTabularSection section ? section.getProducedTypes() : null;
                produced = produced == null ? null : EcoreUtil.resolve(produced, invocation);
                if (produced instanceof TabularSectionTypes types && types.getRowType() != null)
                    addDistinct(rows, types.getRowType().getType());
            }
            return rows;
        }

        /** Свойства первого типа строки, у которого они есть ({@code ЛучшийТипИзТаблицыТипов}). */
        List<Property> rowProperties(List<TypeItem> rows)
        {
            for (TypeItem row : rows)
            {
                List<Property> properties = properties(List.of(row));
                if (!properties.isEmpty())
                    return properties;
            }
            return List.of();
        }

        /**
         * Свойства всех типов строки, объединённые по имени: у объединения табличных частей с разным
         * составом колонок нужны колонки каждой части, а не только первой. Одноимённое свойство берётся
         * у первого типа — для выбора колонки по имени этого достаточно.
         */
        List<Property> allRowProperties(List<TypeItem> rows)
        {
            List<Property> result = new ArrayList<>();
            for (TypeItem row : rows)
                mergeColumnNames(result, properties(List.of(row)));
            return result;
        }

        private static void mergeColumnNames(List<Property> result, List<Property> columns)
        {
            for (Property property : columns)
            {
                String name = property.getName();
                String nameRu = property.getNameRu();
                if ((name == null || byName(result, name) == null) && (nameRu == null || byName(result, nameRu) == null))
                    result.add(property);
            }
        }

        /** У одноимённых колонок сохраняются типы из всех табличных частей. */
        private static void mergeTabularColumns(List<Property> result, List<Property> columns)
        {
            for (Property column : columns)
            {
                Property existing = column.getName() == null ? null : byName(result, column.getName());
                if (existing == null && column.getNameRu() != null)
                    existing = byName(result, column.getNameRu());
                if (existing == null)
                    result.add(column);
                else if (existing != column)
                {
                    List<TypeItem> types = new ArrayList<>(existing.getTypes());
                    for (TypeItem type : column.getTypes())
                        addDistinct(types, type);
                    if (types.size() != existing.getTypes().size())
                    {
                        DerivedProperty merged = copyProperty(existing, existing.isWritable());
                        TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                        container.getTypes().addAll(types);
                        merged.setTypeContainer(container);
                        result.set(result.indexOf(existing), merged);
                    }
                }
            }
        }

        Type rowStructure(List<TypeItem> rows, Expression source, boolean singleRow)
        {
            List<Property> properties = allRowProperties(rows);
            if (properties.isEmpty())
                return null;
            Type structure = baseStructure();
            if (structure == null)
                return null;
            for (Property property : properties)
                structure.getContextDef().getProperties().add(copyProperty(property, true));
            List<TypeItem> owners = singleRow ? rows : typesOf(source);
            return completeSourceColumns(source, owners, properties, singleRow) ? completeStructure(structure) : structure;
        }

        private boolean completeSourceColumns(Expression source, List<TypeItem> types, List<Property> properties, boolean rows)
        {
            if (source == null || types.isEmpty())
                return false;
            if (rows && types.stream().allMatch(item -> resolve(item) instanceof Type type
                && "LineOfATabularSection".equals(typeName(type)) //$NON-NLS-1$
                && DynamicFeatureAccessComputerHook.hasFixedMetadataProducer(type) && type.getContextDef() != null
                && type.getContextDef().allProperties().stream().noneMatch(Property::isDependsOnMetadata)))
                return true;
            if (!(source.eResource() instanceof XtextResource xtext)
                || !types.stream().allMatch(rows ? BslLiteralValues::isColumnRow : BslLiteralValues::isColumnTable))
                return false;
            var composition = BslLiteralValues.describeDynamicColumns(source, types, xtext, rows);
            return composition.complete() && composition.names().stream().allMatch(column -> byName(properties, column) != null);
        }

        List<Property> properties(Collection<TypeItem> types)
        {
            List<Property> result = new ArrayList<>();
            for (Pair<Collection<Property>, TypeItem> pair : services.features().getAllProperties(types, resource))
                result.addAll(pair.getFirst());
            return result;
        }

        Property propertyByPath(Collection<TypeItem> types, String path)
        {
            Property property = null;
            Collection<TypeItem> current = types;
            for (String segment : path.split("\\.")) //$NON-NLS-1$
            {
                property = byName(properties(current), segment.trim());
                if (property == null)
                    return null;
                current = property.getTypes();
            }
            return property;
        }

        static Property byName(List<Property> properties, String name)
        {
            for (Property property : properties)
                if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                    return property;
            return null;
        }

        // ---- создание типов ----

        Type platformType(String typeName)
        {
            Version version = services.versions().getRuntimeVersionOrDefault(invocation, Version.LATEST);
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            EObject resolved = EcoreUtil.resolve(provider.getProxy(typeName), invocation);
            return resolved instanceof Type type && !type.eIsProxy() ? type : null;
        }

        /** Тип по имени из {@code Тип("…")}: платформенный или объекта метаданных, по-русски или по-английски. */
        Type typeByName(String typeName)
        {
            IScope scope = services.scopes().getScope(invocation, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            IEObjectDescription element = scope.getSingleElement(QualifiedName.create(typeName.trim().split("\\."))); //$NON-NLS-1$
            EObject resolved = element == null ? null : EcoreUtil.resolve(element.getEObjectOrProxy(), invocation);
            return resolved instanceof Type type && !type.eIsProxy() ? type : null;
        }

        Type managerType(String kindEn, String objectName)
        {
            if (kindEn == null || objectName == null || objectName.isBlank())
                return null;
            IScope scope = services.scopes().getScope(invocation, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            IEObjectDescription element = scope.getSingleElement(QualifiedName.create(kindEn + "Manager", objectName)); //$NON-NLS-1$
            EObject resolved = element == null ? null : EcoreUtil.resolve(element.getEObjectOrProxy(), invocation);
            return resolved instanceof Type type && !type.eIsProxy() ? type : null;
        }

        MdObject managerProducer(String kind, String objectName)
        {
            Type manager = managerType(MdTypeMapping.anyToEnSing(kind), objectName);
            return manager == null ? null : MdTypeUtil.getTypeProducer(manager);
        }

        Configuration configuration()
        {
            var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
            IV8Project project = projects == null ? null : projects.getProject(resource.getURI());
            return project instanceof IConfigurationAware aware ? aware.getConfiguration() : null;
        }

        CommonModule commonModuleMd(String moduleName)
        {
            Configuration configuration = configuration();
            if (configuration != null)
                for (CommonModule module : configuration.getCommonModules())
                    if (moduleName.equalsIgnoreCase(module.getName()))
                        return module;
            return null;
        }

        Type baseStructure()
        {
            Type structure = platformType("Structure"); //$NON-NLS-1$
            return structure == null ? null : BslDocCommentTypeMerge.copyWithRefContext(structure, environments, false);
        }

        private Type newStructure(Map<String, Collection<TypeItem>> fields, Supplier<BslDerivedPropertySource> source)
        {
            Type structure = baseStructure();
            if (structure != null)
                addStructureFields(structure, fields, source);
            return structure;
        }

        private static void addStructureFields(Type structure, Map<String, Collection<TypeItem>> fields,
            Supplier<BslDerivedPropertySource> source)
        {
            for (Map.Entry<String, Collection<TypeItem>> field : fields.entrySet())
            {
                DerivedProperty property = newProperty(field.getKey(), field.getValue(), true);
                BslDerivedPropertySource fieldSource = source.get();
                if (fieldSource != null)
                    property.setSource(fieldSource);
                structure.getContextDef().getProperties().add(property);
            }
        }

        /** Структура с теми же ключами и типами значений, что у структуры-параметра. */
        private List<TypeItem> copyStructureCompositions(Expression argument, List<TypeItem> types, boolean mayBeComplete)
        {
            if (types.stream().noneMatch(BslStructureInsertCommentTypes::hasStructureKeys))
                return types;
            boolean complete = mayBeComplete && completeArgumentFields(argument, types);
            List<TypeItem> result = new ArrayList<>(types.size());
            for (TypeItem item : types)
                if (resolve(item) instanceof Type type && BslStructureInsertCommentTypes.hasStructureKeys(type)
                    && (complete || hasCompleteStructureFields(type)))
                {
                    Type copy = BslDocCommentTypeMerge.copyWithRefContext(type, environments, true);
                    result.add(complete ? completeStructure(copy) : copy);
                }
                else
                    result.add(item);
            return result;
        }

        private boolean completeArgumentFields(Expression argument, List<TypeItem> types)
        {
            var composition = BslStructureInsertCommentTypes.structureKeyComposition(argument, types, environments);
            return composition != null && composition.complete()
                && types.stream().allMatch(item -> resolve(item) instanceof Type type && type.getContextDef() != null
                    && composition.keys().stream().allMatch(key -> byName(type.getContextDef().getProperties(), key) != null)
                    && type.getContextDef().getProperties().stream().filter(property -> !BslLiteralValues.isPropertyNameTemplate(property))
                        .allMatch(property -> (property.getName() != null && composition.keys().contains(property.getName()))
                            || (property.getNameRu() != null && composition.keys().contains(property.getNameRu()))));
        }

        private Type copyStructure(Type source, boolean complete)
        {
            Type structure = baseStructure();
            if (structure == null || source.getContextDef() == null)
                return null;
            for (Property property : source.getContextDef().getProperties())
                structure.getContextDef().getProperties().add(copyProperty(property, true));
            return complete ? completeStructure(structure) : structure;
        }

        private static Type completeStructure(Type structure)
        {
            if (structure != null)
                structure.eAdapters().add(new CompleteStructureFields());
            return structure;
        }

        static DerivedProperty newProperty(String propertyName, Collection<TypeItem> types, boolean writable)
        {
            DerivedProperty property = McoreFactory.eINSTANCE.createDerivedProperty();
            property.setName(propertyName);
            property.setNameRu(propertyName);
            property.setReadable(true);
            property.setWritable(writable);
            property.setEnvironments(Environments.ALL);
            TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
            container.getTypes().addAll(types);
            property.setTypeContainer(container);
            return property;
        }

        static DerivedProperty copyProperty(Property source, boolean writable)
        {
            DerivedProperty property = newProperty(source.getName(), source.getTypes(), writable);
            property.setNameRu(source.getNameRu() == null || source.getNameRu().isBlank() ? source.getName()
                : source.getNameRu());
            if (source instanceof DerivedProperty derived)
                property.setSource(derived.getSource());
            return property;
        }

        Type arrayType(List<TypeItem> elements)
        {
            Version version = services.versions().getRuntimeVersionOrDefault(invocation, Version.LATEST);
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            return TypeSystemUtil.createExtendedArrayType(elements, provider, invocation);
        }

        /** Соответствие с типами ключа и значения (как ssl-support {@code TypesComputerHelper.createCustomMapType}). */
        Type mapType(List<TypeItem> keys, List<TypeItem> values)
        {
            return mapType(keys, values, Map.of());
        }

        Type mapType(List<TypeItem> keys, List<TypeItem> values, Map<String, List<TypeItem>> entries)
        {
            Type map = platformType("Map"); //$NON-NLS-1$
            Type keyAndValue = platformType("KeyAndValue"); //$NON-NLS-1$
            if (map == null || keyAndValue == null)
                return map;
            Type result = EcoreUtil2.cloneWithProxies(map);
            if (!entries.isEmpty())
                result.eAdapters().add(new JsonMapEntries(Collections.unmodifiableMap(entries)));
            Type element = EcoreUtil2.cloneWithProxies(keyAndValue);
            TypeContainerDef elements = McoreFactory.eINSTANCE.createTypeContainerDef();
            elements.getTypes().add(element);
            result.setCollectionElementTypes(elements);
            for (Property property : element.getContextDef().getProperties())
            {
                List<TypeItem> types = "Key".equals(property.getName()) ? keys //$NON-NLS-1$
                    : "Value".equals(property.getName()) ? values : null; //$NON-NLS-1$
                if (types == null)
                    continue;
                TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                container.getTypes().addAll(types);
                property.setTypeContainer(container);
            }
            // Только собственные методы копии: ссылочные принадлежат платформенному типу
            for (com._1c.g5.v8.dt.mcore.Method method : result.getContextDef().getMethods())
                if ("Get".equals(method.getName())) //$NON-NLS-1$
                {
                    method.getRetValType().clear();
                    method.getRetValType().addAll(values);
                }
            return result;
        }

        /** Таблица значений с колонками {@code columns} — тот же тип, что EDT создаёт для «Новый ТаблицаЗначений». */
        Type valueTableType(List<Property> columns)
        {
            Type platform = platformType("ValueTable"); //$NON-NLS-1$
            if (platform == null)
                return null;
            Type table = services.valueTables().computeDerivedValueTableType(invocation,
                EcoreUtil2.cloneWithProxies(platform));
            if (table == null || table.getCollectionElementTypes() == null
                || table.getCollectionElementTypes().allTypes().isEmpty()
                || !(table.getCollectionElementTypes().allTypes().get(0) instanceof Type row))
                return null;
            Type columnCollection = (Type)ValueTableDynamicContextDefProvider.getColumnCollectionType(table)
                .allTypes().get(0);
            Type columnType = platformType("ValueTableColumn"); //$NON-NLS-1$
            for (Property column : columns)
            {
                row.getContextDef().getProperties().add(copyProperty(column, true));
                if (columnType != null)
                {
                    DerivedProperty columnProperty = copyProperty(column, false);
                    TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
                    types.getTypes().add(columnType);
                    columnProperty.setTypeContainer(types);
                    columnCollection.getContextDef().getProperties().add(columnProperty);
                }
            }
            BslQueryResultTypes.stripColumnNameTemplate(row);
            BslQueryResultTypes.stripColumnNameTemplate(columnCollection);
            return table;
        }

        // ---- значения выражений ----

        private record AttributeKey(String name, int from, int to) {}

        private record AttributeLiteral(StringLiteral literal, DefaultStringLiteralTextProvider provider,
            int from, int to, int sourceBase)
        {
            int offsetOf(int position)
            {
                var location = sourceBase < 0 ? null : provider.getLocation(position - from);
                return location == null ? -1 : sourceBase + location.getSecond();
            }
        }

        private record AttributeArgument(String text, List<AttributeLiteral> literals)
        {
            AttributeLiteral literalAt(int position)
            {
                for (AttributeLiteral literal : literals)
                    if (position >= literal.from() && position < literal.to())
                        return literal;
                return null;
            }
        }

        private static AttributeArgument attributeArgument(Expression expression)
        {
            StringBuilder text = new StringBuilder();
            List<AttributeLiteral> literals = new ArrayList<>();
            return collectAttributeLiterals(expression, text, literals) ? new AttributeArgument(text.toString(), literals) : null;
        }

        private static boolean collectAttributeLiterals(Expression expression, StringBuilder text, List<AttributeLiteral> literals)
        {
            if (expression instanceof StringLiteral literal)
            {
                var provider = new DefaultStringLiteralTextProvider(literal);
                var lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
                int start = text.length();
                text.append(provider.getText());
                literals.add(new AttributeLiteral(literal, provider, start, text.length(),
                    lines.isEmpty() ? -1 : lines.get(0).getOffset()));
                return true;
            }
            return expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS
                && collectAttributeLiterals(binary.getLeft(), text, literals)
                && collectAttributeLiterals(binary.getRight(), text, literals);
        }

        private static Map<String, AttributeKey> attributeKeys(String text)
        {
            Map<String, AttributeKey> keys = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            int offset = 0;
            for (String part : text.replace('\r', ' ').replace('\n', ' ').split(",")) //$NON-NLS-1$
            {
                String token = part.trim();
                var alias = ALIAS.matcher(token);
                boolean aliased = alias.find();
                String path = aliased ? token.substring(0, alias.start()) : token;
                String[] segments = path.split("\\.", -1); //$NON-NLS-1$
                for (int i = 0; i < segments.length; i++)
                {
                    segments[i] = segments[i].trim();
                    if (!IDENTIFIER.matcher(segments[i]).matches())
                        return null;
                }
                String spelling = aliased ? token.substring(alias.end()) : token;
                String name = aliased ? spelling : String.join("", segments); //$NON-NLS-1$
                if (!IDENTIFIER.matcher(name).matches() || keys.containsKey(name))
                    return null;
                int start = offset + part.indexOf(token) + (aliased ? alias.end() : 0);
                keys.put(name, new AttributeKey(name, start, start + spelling.length()));
                offset += part.length() + 1;
            }
            return keys;
        }

        /** {@code ВычислитьЗначениеВыражения} для строки: литерал или сложение литералов. */
        static String stringValue(Expression expression)
        {
            if (expression instanceof StringLiteral literal)
                return new DefaultStringLiteralTextProvider(literal).getText();
            if (expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS)
            {
                String left = stringValue(binary.getLeft());
                String right = left == null ? null : stringValue(binary.getRight());
                return right == null ? null : left + right;
            }
            return null;
        }

        /** Имя типа из выражения {@code Тип("…")}; другое выражение — {@code null}. */
        static String typeLiteral(Expression expression)
        {
            if (!(expression instanceof Invocation call) || call.getParams().size() != 1
                || !(call.getMethodAccess() instanceof StaticFeatureAccess method)
                || !("Тип".equalsIgnoreCase(method.getName()) || "Type".equalsIgnoreCase(method.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            String value = stringValue(call.getParams().get(0));
            return value == null || value.isBlank() ? null : value;
        }

        /** Аргумент выражения {@code ТипЗнч(…)}; другое выражение — {@code null}. */
        static Expression typeOfArgument(Expression expression)
        {
            if (!(expression instanceof Invocation call) || call.getParams().size() != 1
                || !(call.getMethodAccess() instanceof StaticFeatureAccess method)
                || !("ТипЗнч".equalsIgnoreCase(method.getName()) || "TypeOf".equalsIgnoreCase(method.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            return call.getParams().get(0);
        }

        static String text(EObject object)
        {
            if (object instanceof BooleanLiteral bool)
                return bool.isIsTrue() ? "Истина" : "Ложь"; //$NON-NLS-1$ //$NON-NLS-2$
            ICompositeNode node = object == null ? null : NodeModelUtils.findActualNodeFor(object);
            String text = node == null ? null : NodeModelUtils.getTokenText(node);
            return text == null ? "" : text.trim(); //$NON-NLS-1$
        }

        static int offsetOf(EObject object)
        {
            ICompositeNode node = object == null ? null : NodeModelUtils.findActualNodeFor(object);
            return node == null ? -1 : node.getOffset();
        }

        static String withoutSpaces(String text)
        {
            return WHITESPACE.matcher(text).replaceAll(""); //$NON-NLS-1$
        }

        static int parseIndex(String text)
        {
            try
            {
                return Integer.parseInt(text.trim());
            }
            catch (NumberFormatException notInteger)
            {
                return -1;
            }
        }

        static TypeItem resolveItem(TypeItem item, EObject context)
        {
            return item != null && item.eIsProxy() ? (TypeItem)EcoreUtil.resolve(item, context) : item;
        }

        TypeItem resolve(TypeItem item)
        {
            return resolveItem(item, invocation);
        }

        static String typeName(TypeItem item)
        {
            String typeName = item == null ? null : McoreUtil.getTypeName(item);
            return typeName == null ? "" : typeName; //$NON-NLS-1$
        }

        static String typeNameRu(TypeItem item)
        {
            String typeName = item == null ? null : McoreUtil.getTypeNameRu(item);
            return typeName == null ? "" : typeName; //$NON-NLS-1$
        }

        /** Тип значения макета — как у штатного {@code ПолучитьМакет} ({@code GetTemplateInvocationTypesComputer}). */
        static String templateTypeName(TemplateType type)
        {
            if (type == null)
                return null;
            return switch (type)
            {
                case SPREADSHEET_DOCUMENT -> "SpreadsheetDocument"; //$NON-NLS-1$
                case TEXT_DOCUMENT -> "TextDocument"; //$NON-NLS-1$
                case BINARY_DATA -> "BinaryData"; //$NON-NLS-1$
                case ACTIVE_DOCUMENT -> "ActiveDocumentShell"; //$NON-NLS-1$
                case HTML_DOCUMENT -> "HTMLDocumentShell"; //$NON-NLS-1$
                case GEOGRAPHICAL_SCHEMA -> "GeographicalSchema"; //$NON-NLS-1$
                case GRAPHICAL_SCHEMA -> "GraphicalSchema"; //$NON-NLS-1$
                case DATA_COMPOSITION_SCHEMA -> "DataCompositionSchema"; //$NON-NLS-1$
                case DATA_COMPOSITION_APPEARANCE_TEMPLATE -> "DataCompositionAppearanceTemplate"; //$NON-NLS-1$
                default -> null;
            };
        }

        static String lower(String value)
        {
            return value == null ? "" : value.toLowerCase(Locale.ROOT); //$NON-NLS-1$
        }
    }

    /**
     * Разбор текста JSON в значения Java: объект — {@link LinkedHashMap}, массив — {@link List}, строка,
     * число, булево, {@link #NULL}. Текст не JSON — {@code null}.
     */
    private static final class Json
    {
        static final Object NULL = new Object();

        private final String text;
        private int position;

        private Json(String text)
        {
            this.text = text;
        }

        static Object parse(String text)
        {
            try
            {
                Json json = new Json(text);
                json.skipSpaces();
                if (json.position >= text.length() || (text.charAt(json.position) != '{' && text.charAt(json.position) != '['))
                    return null;
                Object value = json.value();
                json.skipSpaces();
                return json.position == text.length() ? value : null;
            }
            catch (IllegalArgumentException | IndexOutOfBoundsException notJson)
            {
                return null;
            }
        }

        /** Все ключи объектов — имена: {@code ПрочитатьJSON} без чтения в соответствие не падает. */
        static boolean allKeysAreNames(Object data)
        {
            if (data instanceof List<?> list)
                return list.stream().allMatch(Json::allKeysAreNames);
            if (data instanceof Map<?, ?> map)
                return map.entrySet().stream().allMatch(entry -> IDENTIFIER.matcher(String.valueOf(entry.getKey())).matches()
                    && allKeysAreNames(entry.getValue()));
            return true;
        }

        private Object value()
        {
            skipSpaces();
            char c = text.charAt(position);
            if (c == '{')
                return object();
            if (c == '[')
                return array();
            if (c == '"')
                return string();
            if (text.startsWith("true", position)) //$NON-NLS-1$
            {
                position += 4;
                return Boolean.TRUE;
            }
            if (text.startsWith("false", position)) //$NON-NLS-1$
            {
                position += 5;
                return Boolean.FALSE;
            }
            if (text.startsWith("null", position)) //$NON-NLS-1$
            {
                position += 4;
                return NULL;
            }
            int start = position;
            while (position < text.length() && "+-0123456789.eE".indexOf(text.charAt(position)) >= 0) //$NON-NLS-1$
                position++;
            if (start == position)
                throw new IllegalArgumentException();
            return Double.valueOf(text.substring(start, position));
        }

        private Map<String, Object> object()
        {
            Map<String, Object> result = new LinkedHashMap<>();
            position++;
            skipSpaces();
            if (text.charAt(position) == '}')
            {
                position++;
                return result;
            }
            while (true)
            {
                skipSpaces();
                String key = string();
                skipSpaces();
                expect(':');
                result.put(key, value());
                skipSpaces();
                if (text.charAt(position) == ',')
                {
                    position++;
                    continue;
                }
                expect('}');
                return result;
            }
        }

        private List<Object> array()
        {
            List<Object> result = new ArrayList<>();
            position++;
            skipSpaces();
            if (text.charAt(position) == ']')
            {
                position++;
                return result;
            }
            while (true)
            {
                result.add(value());
                skipSpaces();
                if (text.charAt(position) == ',')
                {
                    position++;
                    continue;
                }
                expect(']');
                return result;
            }
        }

        private String string()
        {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (true)
            {
                char c = text.charAt(position++);
                if (c == '"')
                    return result.toString();
                if (c == '\\')
                {
                    char escaped = text.charAt(position++);
                    if (escaped == 'u')
                    {
                        result.append((char)Integer.parseInt(text.substring(position, position + 4), 16));
                        position += 4;
                    }
                    else
                        result.append(switch (escaped)
                        {
                            case 'n' -> '\n';
                            case 't' -> '\t';
                            case 'r' -> '\r';
                            case 'b' -> '\b';
                            case 'f' -> '\f';
                            default -> escaped;
                        });
                }
                else
                    result.append(c);
            }
        }

        private void expect(char c)
        {
            if (text.charAt(position) != c)
                throw new IllegalArgumentException();
            position++;
        }

        private void skipSpaces()
        {
            while (position < text.length() && Character.isWhitespace(text.charAt(position)))
                position++;
        }
    }
}
