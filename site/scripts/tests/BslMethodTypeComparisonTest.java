import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.typesytem.SingleTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeStateWithSubStates;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;

/** Сравнивает готовые состояния параметров на модели EDT через рабочий снимок редактора. */
public final class BslMethodTypeComparisonTest
{
    private static final BslFactory BSL = BslFactory.eINSTANCE;
    private static final McoreFactory MCORE = McoreFactory.eINSTANCE;
    private static final int DEEP_CHAIN_LENGTH = 16;

    private final Constructor<?> constructor;
    private final java.lang.reflect.Method read;
    private final List<String> failures = new ArrayList<>();
    private int passed;

    public static void main(String[] args) throws Exception
    {
        var test = new BslMethodTypeComparisonTest();
        if (args.length > 1 && "--performance".equals(args[1]))
            test.performance();
        else
            test.run();
    }

    private BslMethodTypeComparisonTest() throws ReflectiveOperationException
    {
        var type = Class.forName("tormozit.BslXtextDocumentHook$IncrementalEditorValidation$TypeSnapshot");
        constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        read = type.getDeclaredMethod("read", Method.class);
        read.setAccessible(true);
    }

    private void run() throws ReflectiveOperationException
    {
        check("одинаковые типы у разных экземпляров моделей", () -> same(
            signature(method("String", "Number", "Boolean")), signature(method("String", "Number", "Boolean"))));
        check("замена входного типа", () -> different(
            signature(method("String", "Number", "Boolean")), signature(method("Date", "Number", "Boolean"))));
        check("замена выходного типа", () -> different(
            signature(method("String", "Number", "Boolean")), signature(method("String", "Date", "Boolean"))));
        check("замена типа результата", () -> different(
            signature(method("String", "Number", "Boolean")), signature(method("String", "Number", "Date"))));
        check("порядок вариантов одного параметра незначим", () -> same(
            signature(procedure(collector(Environments.ALL, type("String"), type("Number")))),
            signature(procedure(collector(Environments.ALL, type("Number"), type("String"))))));
        check("позиции двух параметров значимы", () -> different(
            signature(procedure(collector(type("String")), collector(type("Number")))),
            signature(procedure(collector(type("Number")), collector(type("String"))))));
        check("среда рассчитанного типа значима", () -> different(
            signature(procedure(collector(Environments.SERVER, type("String")))),
            signature(procedure(collector(Environments.ALL_CLIENTS, type("String"))))));
        check("переключение NORMAL и LIGHT при прежнем типе", () -> same(
            signature(procedure(collector(type("String")))),
            signature(procedure(collector(TypeSystemMode.LIGHT, Environments.ALL, type("String"))))));
        check("история состояний не меняет итоговый тип", this::sameFinalState);
        check("группировка сред не меняет типы в каждой среде", this::sameTypeInSplitEnvironments);
        check("агрегированное состояние не подменяет тип в конкретной среде", this::sameEffectiveType);
        check("изменение вложенного свойства при прежнем имени типа", () -> different(
            signature(procedure(collector(nested(3, "String")))),
            signature(procedure(collector(nested(3, "Number"))))));
        check("изменение типа элемента коллекции", () -> different(
            signature(procedure(collector(collection(type("String"))))),
            signature(procedure(collector(collection(type("Number")))))));
        check("снимок возврата для «см.» не учитывает тип шаблона имени колонки", () -> same(
            docReturnSignature(valueTable("ColumnName", "Arbitrary", true)),
            docReturnSignature(valueTable("ColumnName", "String", true))));
        check("снимок возврата для «см.» учитывает тип настоящей колонки ColumnName", () -> different(
            docReturnSignature(valueTable("ColumnName", "Arbitrary", false)),
            docReturnSignature(valueTable("ColumnName", "String", false))));
        check("снимок возврата для «см.» видит потерю конкретной колонки", () -> different(
            docReturnSignature(valueTable("ColumnName", "Arbitrary", true), valueTable("Recorder", "String", false)),
            docReturnSignature(valueTable("ColumnName", "Arbitrary", true))));
        check("снимок возврата для «см.» одинаков для ссылки и загруженного типа свойства Индексы",
            this::samePlatformTableIndexes);
        check("рекурсивный тип сравнивается по форме", () -> same(
            signature(procedure(collector(recursive()))), signature(procedure(collector(recursive())))));
        check("пустой дубль свойства не меняет тип", () -> same(
            signature(procedure(collector(structureWithDuplicate("Number", true, null)))),
            signature(procedure(collector(structureWithDuplicate("Number", false, null))))));
        check("отдельное свойство с неизвестным типом учитывается", () -> different(
            signature(procedure(collector(structureWithDuplicate(null, true, null)))),
            signature(procedure(collector(structureWithDuplicate(null, false, null))))));
        check("второй известный тип свойства учитывается", () -> different(
            signature(procedure(collector(structureWithDuplicate("Number", false, "String")))),
            signature(procedure(collector(structureWithDuplicate("Number", false, null))))));
        check("снимок возврата для «см.» сворачивает пустой дубль свойства", () -> same(
            docReturnSignature(structureWithDuplicate("Number", true, null)),
            docReturnSignature(structureWithDuplicate("Number", false, null))));
        check("снимок возврата для «см.» видит второй известный тип свойства", () -> different(
            docReturnSignature(structureWithDuplicate("Number", false, "String")),
            docReturnSignature(structureWithDuplicate("Number", false, null))));
        check("пустой дубль с другой доступностью учитывается", () -> different(
            signature(procedure(collector(structureWithDistinctReadOnlyProperty()))),
            signature(procedure(collector(structureWithDuplicate("Number", false, null))))));
        check("изменение колонок копии не меняет тип исходной таблицы", this::copiedValueTableIsIndependent);
        check("старый снимок сохраняется при изменении модели EDT", this::frozenSnapshot);
        check("нерассчитанный параметр отличается от пустого набора типов", this::missingState);
        check("одинаковый вычисленный тип с глубокой цепочкой свойств", () -> same(
            signature(procedure(collector(nested(DEEP_CHAIN_LENGTH, "String")))),
            signature(procedure(collector(nested(DEEP_CHAIN_LENGTH, "String"))))));
        check("изменение свойства в глубокой цепочке", () -> different(
            signature(procedure(collector(nested(DEEP_CHAIN_LENGTH, "String")))),
            signature(procedure(collector(nested(DEEP_CHAIN_LENGTH, "Number"))))));
        check("именованный тип с глубокой цепочкой унаследованных свойств", this::namedTypeWithInheritedProperties);
        check("ссылка и загруженный объект одного именованного типа", this::sameNamedType);

        System.out.printf("Итого прошло %d, не прошло %d%n", passed, failures.size());
        if (!failures.isEmpty())
            throw new AssertionError(String.join(System.lineSeparator(), failures));
    }

    private void frozenSnapshot() throws ReflectiveOperationException
    {
        Type changed = type("Boolean");
        Method method = procedure(collector(changed));
        Object before = signature(method);
        changed.setName("Number");
        same(before, signature(procedure(collector(type("Boolean")))));
        different(before, signature(method));
    }

    private void sameFinalState() throws ReflectiveOperationException
    {
        var provider = new VariableTypeStateProvider();
        provider.addState(state(Environments.ALL, 1, type("Number")));
        provider.addState(state(Environments.ALL, 2, type("String")));
        same(signature(procedure(collector(TypeSystemMode.NORMAL, provider))),
            signature(procedure(collector(type("String")))));
    }

    private void sameTypeInSplitEnvironments() throws ReflectiveOperationException
    {
        Type type = type("String");
        var provider = new VariableTypeStateProvider();
        provider.addState(state(Environments.SERVER, 1, type));
        provider.addState(state(Environments.ALL_CLIENTS, 1, type));
        same(signature(procedure(collector(TypeSystemMode.NORMAL, provider))),
            signature(procedure(collector(Environments.SERVER.add(Environments.ALL_CLIENTS), type))));
    }

    private void sameEffectiveType() throws ReflectiveOperationException
    {
        var tree = new VariableTreeTypeStateWithSubStates(null, Environments.SERVER, 1, null);
        tree.addTypes(List.of(type("Number")));
        tree.getConcreteState(Environments.SERVER).addTypes(List.of(type("String")));
        var provider = new SingleTypeStateProvider();
        provider.addState(tree);
        same(signature(procedure(collector(TypeSystemMode.NORMAL, provider))),
            signature(procedure(collector(Environments.SERVER, type("String")))));
    }

    private void missingState() throws ReflectiveOperationException
    {
        signature(procedure(collector()));
        if (snapshot(procedure(new VariableTypeStateProviderCollector())) != null)
            throw new AssertionError("Для параметра нет рассчитанного состояния");
    }

    private void namedTypeWithInheritedProperties() throws ReflectiveOperationException
    {
        var resource = new ResourceImpl(URI.createURI("platform:/plugin/test/types/Named.type"));
        var named = type("Named");
        resource.getContents().add(named);
        var parent = MCORE.createContextDef();
        parent.getProperties().add(property(nested(DEEP_CHAIN_LENGTH, "String")));
        resource.getContents().add(parent);
        var child = MCORE.createContextDef();
        child.getRefContextDefs().add(parent);
        named.setContextDef(child);
        if (child.allProperties().isEmpty())
            throw new AssertionError("Тестовый тип должен наследовать свойство");
        same(signature(procedure(collector(named))), signature(procedure(collector(named))));
    }

    private void sameNamedType() throws ReflectiveOperationException
    {
        var resource = new ResourceImpl(URI.createURI("platform:/plugin/test/types/Symbol.type"));
        Type named = type("Symbol");
        resource.getContents().add(named);
        Type reference = MCORE.createType();
        ((InternalEObject)reference).eSetProxyURI(EcoreUtil.getURI(named));
        same(signature(procedure(collector(named))), signature(procedure(collector(reference))));
    }

    private Object snapshot(Method method) throws ReflectiveOperationException
    {
        return read.invoke(constructor.newInstance(), method);
    }

    private void performance() throws ReflectiveOperationException
    {
        verifyMutualCycle();
        Type shared = recursive();
        for (int level = 0; level < 15; level++)
            shared = sharedStructure(shared, shared);

        List<Type> roots = new ArrayList<>();
        for (int index = 0; index < 32; index++)
            roots.add(sharedStructure(shared, type("Leaf" + index)));
        List<Method> methods = new ArrayList<>();
        for (int index = 0; index < 882; index++)
            methods.add(procedure(collector(roots.get(index % roots.size()))));

        Object batch = constructor.newInstance();
        long start = System.nanoTime();
        for (Method method : methods)
            if (read.invoke(batch, method) == null)
                throw new AssertionError("Снимок рассчитанного типа отброшен");
        long elapsed = System.nanoTime() - start;
        System.out.printf("Снимки %d методов за %.1f мс%n", methods.size(), elapsed / 1_000_000.0);
        if (elapsed > TimeUnit.SECONDS.toNanos(2))
            throw new AssertionError("Превышено 2 с на снимки общего рекурсивного графа");
    }

    private void verifyMutualCycle() throws ReflectiveOperationException
    {
        Type first = type("First");
        Type second = type("Second");
        var firstElements = MCORE.createTypeContainerRef();
        firstElements.getTypes().add(second);
        first.setCollectionElementTypes(firstElements);
        var secondElements = MCORE.createTypeContainerRef();
        secondElements.getTypes().add(first);
        second.setCollectionElementTypes(secondElements);

        Method firstMethod = procedure(collector(first));
        Method secondMethod = procedure(collector(second));
        Object reused = constructor.newInstance();
        same(signature(firstMethod), read.invoke(reused, firstMethod));
        same(signature(secondMethod), read.invoke(reused, secondMethod));
        Method withBoth = procedure(collector(sharedStructure(first, second)));
        same(signature(withBoth), read.invoke(reused, withBoth));
    }

    private static Type sharedStructure(TypeItem left, TypeItem right)
    {
        var context = MCORE.createContextDef();
        var first = MCORE.createProperty();
        first.setName("Left");
        var firstTypes = MCORE.createTypeContainerRef();
        firstTypes.getTypes().add(left);
        first.setTypeContainer(firstTypes);
        var second = MCORE.createProperty();
        second.setName("Right");
        var secondTypes = MCORE.createTypeContainerRef();
        secondTypes.getTypes().add(right);
        second.setTypeContainer(secondTypes);
        context.getProperties().addAll(List.of(first, second));
        Type result = type("Structure");
        result.setContextDef(context);
        return result;
    }

    private Object signature(Method method) throws ReflectiveOperationException
    {
        Object result = snapshot(method);
        if (result == null)
            throw new AssertionError("Рассчитанные типы есть, но снимок отброшен");
        return result;
    }

    private static Function method(String input, String output, String result)
    {
        Function method = BSL.createFunction();
        method.getFormalParams().add(BSL.createFormalParam());
        method.getFinalInParamState().add(collector(type(input)));
        method.getFinalOutParamState().add(collector(type(output)));
        method.setFinalReturnState(collector(type(result)));
        return method;
    }

    private static Method procedure(VariableTypeStateProviderCollector... inputs)
    {
        Method method = BSL.createProcedure();
        for (var input : inputs)
        {
            method.getFormalParams().add(BSL.createFormalParam());
            method.getFinalInParamState().add(input);
        }
        return method;
    }

    private static VariableTypeStateProviderCollector collector(TypeItem... types)
    {
        return collector(Environments.ALL, types);
    }

    private static VariableTypeStateProviderCollector collector(Environments environments, TypeItem... types)
    {
        return collector(TypeSystemMode.NORMAL, environments, types);
    }

    private static VariableTypeStateProviderCollector collector(TypeSystemMode mode, Environments environments, TypeItem... types)
    {
        var provider = new SingleTypeStateProvider();
        provider.addState(state(environments, 0, types));
        return collector(mode, provider);
    }

    private static VariableTypeState state(Environments environments, int offset, TypeItem... types)
    {
        var state = new VariableTypeState(null, environments, offset, null);
        state.addTypes(List.of(types));
        return state;
    }

    private static VariableTypeStateProviderCollector collector(TypeSystemMode mode, VariableTypeStateProvider provider)
    {
        var result = new VariableTypeStateProviderCollector();
        result.add(mode, provider);
        return result;
    }

    private static Type structureWithDuplicate(String firstType, boolean empty, String secondType)
    {
        Type structure = type("Structure");
        var context = MCORE.createContextDefWithRefItem();
        structure.setContextDef(context);
        if (firstType != null)
            context.getRefProperties().add(derivedProperty(firstType));
        if (empty)
            context.getProperties().add(derivedProperty(null));
        if (secondType != null)
            context.getProperties().add(derivedProperty(secondType));
        return structure;
    }

    private static Type structureWithDistinctReadOnlyProperty()
    {
        Type structure = structureWithDuplicate("Number", false, null);
        var empty = derivedProperty(null);
        empty.setWritable(false);
        structure.getContextDef().getProperties().add(empty);
        return structure;
    }

    private static com._1c.g5.v8.dt.mcore.Property derivedProperty(String typeName)
    {
        var property = MCORE.createDerivedProperty();
        property.setName("ГраницаВремениОбработки");
        property.setEnvironments(Environments.ALL);
        property.setReadable(true);
        property.setWritable(true);
        var values = MCORE.createTypeContainerDef();
        if (typeName != null)
            values.getTypes().add(type(typeName));
        property.setTypeContainer(values);
        return property;
    }

    private static Type nested(int depth, String leaf)
    {
        Type result = type(leaf);
        for (int level = 0; level < depth; level++)
        {
            var context = MCORE.createContextDef();
            context.getProperties().add(property(result));
            result = type("Structure");
            result.setContextDef(context);
        }
        return result;
    }

    private static com._1c.g5.v8.dt.mcore.Property property(TypeItem value)
    {
        var property = MCORE.createProperty();
        property.setName("Value");
        var types = MCORE.createTypeContainerDef();
        types.getTypes().add(value);
        property.setTypeContainer(types);
        return property;
    }

    private static Type recursive()
    {
        Type result = type("Collection");
        var values = MCORE.createTypeContainerDef();
        values.getTypes().add(result);
        result.setCollectionElementTypes(values);
        return result;
    }

    private static Type collection(TypeItem element)
    {
        Type result = type("Collection");
        var values = MCORE.createTypeContainerDef();
        values.getTypes().add(element);
        result.setCollectionElementTypes(values);
        return result;
    }

    private static Object docReturnSignature(Type... types) throws ReflectiveOperationException
    {
        var signature = Class.forName("tormozit.BslDocCommentComputedTypes").getDeclaredMethod("typeSignature", List.class);
        signature.setAccessible(true);
        return signature.invoke(null, List.of(types));
    }

    private void copiedValueTableIsIndependent() throws ReflectiveOperationException
    {
        Type source = valueTable("Recorder", "String", false);
        Type untouched = type("Undefined");
        var copyTypes = Class.forName("tormozit.BslStructureInsertCommentTypes$ComfortTypesComputer")
            .getDeclaredMethod("copyValueTableReturns", List.class);
        copyTypes.setAccessible(true);
        var variants = (List<?>)copyTypes.invoke(null, List.of(source, untouched));
        Type copy = (Type)variants.get(0);
        if (copy == source || variants.get(1) != untouched)
            throw new AssertionError("Ожидалась отдельная копия только таблицы");
        same(docReturnSignature(source), docReturnSignature(copy));
        Type row = (Type)copy.getCollectionElementTypes().allTypes().get(0);
        var added = property(type("Number"));
        added.setName("ТекущаяСсылка");
        row.getContextDef().getProperties().add(added);
        same(docReturnSignature(source), docReturnSignature(valueTable("Recorder", "String", false)));
        different(docReturnSignature(source), docReturnSignature(copy));
    }

    private static Type valueTable(String name, String value, boolean template)
    {
        var column = property(type(value));
        column.setName(name);
        column.setDependsOnMetadata(template);
        var context = MCORE.createContextDef();
        context.getProperties().add(column);
        Type row = type("ValueTableRow");
        row.setContextDef(context);
        var rows = MCORE.createTypeContainerDef();
        rows.getTypes().add(row);
        Type table = type("ValueTable");
        table.setCollectionElementTypes(rows);
        return table;
    }

    private void samePlatformTableIndexes() throws ReflectiveOperationException
    {
        var uri = URI.createURI("platform:/plugin/com._1c.g5.v8.dt.platform_v8.5.1/resources/v8.5.1/types/CollectionIndexes.type");
        var unresolved = MCORE.createType();
        ((InternalEObject)unresolved).eSetProxyURI(uri.appendFragment("/0"));
        var loaded = type("CollectionIndexes");
        new ResourceImpl(uri).getContents().add(loaded);
        same(docReturnSignature(indexedTable(unresolved)), docReturnSignature(indexedTable(loaded)));
        different(docReturnSignature(indexedTable(type("Arbitrary"))), docReturnSignature(indexedTable(loaded)));
    }

    private static Type indexedTable(Type indexes)
    {
        Type table = valueTable("Recorder", "String", false);
        var context = MCORE.createContextDef();
        var property = MCORE.createProperty();
        property.setName("Indexes");
        var types = MCORE.createTypeContainerRef();
        types.getTypes().add(indexes);
        property.setTypeContainer(types);
        context.getProperties().add(property);
        table.setContextDef(context);
        return table;
    }

    private static Type type(String name)
    {
        Type result = MCORE.createType();
        result.setName(name);
        return result;
    }

    private static void same(Object first, Object second)
    {
        if (!Objects.equals(first, second))
            throw new AssertionError("Ожидались одинаковые типы");
    }

    private static void different(Object first, Object second)
    {
        if (Objects.equals(first, second))
            throw new AssertionError("Ожидалось изменение типов");
    }

    private void check(String name, TestCase test) throws ReflectiveOperationException
    {
        try
        {
            test.verify();
            passed++;
            System.out.println("PASS " + name);
        }
        catch (AssertionError failure)
        {
            failures.add(name + " — " + failure.getMessage());
            System.out.println("FAIL " + failures.get(failures.size() - 1));
        }
        catch (InvocationTargetException failure)
        {
            throw new AssertionError("Не удалось запустить сценарий «" + name + "»", failure.getCause());
        }
    }

    @FunctionalInterface
    private interface TestCase
    {
        void verify() throws ReflectiveOperationException;
    }
}
