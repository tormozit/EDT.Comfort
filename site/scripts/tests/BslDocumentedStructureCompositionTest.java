import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParser;

import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.IfStatement;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.google.inject.Guice;

/** Проверяет анализ потока по настоящему AST EDT и готовым типам возврата. */
public final class BslDocumentedStructureCompositionTest
{
    private static final String METHOD = "ОтметитьНекорректныеАргументыИЗапрещенныеУзлы";
    private static final String PARAMETER = "Условие";
    private static final String READ = "Условие.ПервыйАргумент.Узел";
    private static final String LOOKUP = "ДоступностьУзла = ДоступныеУзлы.Получить";
    private static final Set<String> DOCUMENTED_KEYS = Set.of("Узел", "Источник", "ПервыйАргумент", "ВторойАргумент");
    private static final Set<String> ALL_KEYS = Set.of("мяк", "Узел", "Источник", "ПервыйАргумент", "ВторойАргумент");
    private static final String FIXTURE = """
        Процедура ОтметитьНекорректныеАргументыИЗапрещенныеУзлы(Условие, ДоступныеУзлы, Контекст)
            Если Не ЗначениеЗаполнено(Условие) Тогда
                Возврат;
            КонецЕсли;
            ДоступностьУзла = ДоступныеУзлы.Получить(Условие.Узел);
            Если ДоступностьУзла = Неопределено Тогда
                УстановитьОшибкуУзелЗапрещен(Условие.Источник, Контекст);
            КонецЕсли;
            Если Условие.Узел = "=" Тогда
                Результат = Условие.ПервыйАргумент.Узел;
            КонецЕсли;
        КонецПроцедуры
        """;

    private final Class<?> flow = Class.forName("tormozit.BslStructureInsertCommentTypes$ClosedStructureKeys");
    private final Class<?> shape = Class.forName("tormozit.BslStructureInsertCommentTypes$StructureKeyComposition");
    private final Method advance = method("advance", Statement.class, Expression.class, Variable.class, shape, int.class);
    private final Method possibleEffects = method("possibleEffects", EObject.class, String.class, shape,
        int.class, EObject.class, boolean.class);
    private final Method atExpression = method("atExpression", Statement.class, Expression.class, String.class, shape, int.class);
    private final IParser parser;

    public static void main(String[] args) throws Exception
    {
        var test = new BslDocumentedStructureCompositionTest(Path.of(args[0]));
        test.check(FIXTURE, true, "состав после записи ошибки во вложенный объект");
        if (args.length > 1)
        {
            var source = Files.readString(Path.of(args[1]));
            int begin = source.indexOf("Процедура " + METHOD + "(");
            int end = source.indexOf("КонецПроцедуры", begin);
            if (begin < 0 || end < 0)
                throw new AssertionError("Процедура БСП отсутствует");
            test.check(source.substring(begin, end + "КонецПроцедуры".length()), true, "БСП, прямое чтение Условие");
        }
        test.check(FIXTURE.replace(LOOKUP, "НеизвестныйМетод(Условие);\n    " + LOOKUP),
            false, "передача всей структуры неизвестному методу сбрасывает полноту");
        test.check(FIXTURE.replace(LOOKUP, "ДругаяПеременная = Условие;\n    " + LOOKUP),
            false, "утечка ссылки в другую переменную сбрасывает полноту");
        test.check(FIXTURE.replace(LOOKUP, "Условие.Вставить(ИмяКлюча, 1);\n    " + LOOKUP),
            false, "вставка ключа с неизвестным именем сбрасывает полноту");
        test.checkUnknownInsertionSource();
        test.checkIterationCollection("", true);
        test.checkIterationCollection("Пара = Неопределено;", false);
    }

    private BslDocumentedStructureCompositionTest(Path logDirectory) throws Exception
    {
        var registry = org.eclipse.core.runtime.RegistryFactory.createRegistry(null, null, null);
        org.eclipse.core.runtime.RegistryFactory.setDefaultRegistryProvider(() -> registry);
        var log = Class.forName("tormozit.Global").getDeclaredField("tempLogDir");
        log.setAccessible(true);
        log.set(null, logDirectory.toFile());
        org.eclipse.xtext.common.TerminalsStandaloneSetup.doSetup();
        BslPackage.eINSTANCE.getName();
        parser = Guice.createInjector(binder ->
        {
            var runtime = new BslRuntimeModule();
            binder.bind(org.eclipse.xtext.IGrammarAccess.class).to(runtime.bindIGrammarAccess());
            binder.bind(IParser.class).to(runtime.bindIParser());
            binder.bind(org.eclipse.xtext.parser.antlr.IAntlrTokenFileProvider.class).to(runtime.bindIAntlrTokenFileProvider());
            binder.bind(org.eclipse.xtext.parser.antlr.ITokenDefProvider.class).to(runtime.bindITokenDefProvider());
            binder.bind(org.eclipse.xtext.parser.ITokenToStringConverter.class).to(runtime.bindITokenToStringConverter());
            binder.bindConstant().annotatedWith(com.google.inject.name.Names.named("languageName"))
                .to("com._1c.g5.v8.dt.bsl.Bsl");
            binder.bind(org.eclipse.xtext.parser.IAstFactory.class).to(org.eclipse.xtext.parser.DefaultEcoreElementFactory.class);
            binder.bind(org.eclipse.xtext.conversion.IValueConverterService.class)
                .to(org.eclipse.xtext.common.services.DefaultTerminalConverters.class);
            binder.bind(org.eclipse.xtext.conversion.impl.AbstractIDValueConverter.class).to(runtime.bindAbstractIDValueConverter());
            runtime.configureRuntimeLexer(binder);
        }).getInstance(IParser.class);
    }

    private Method method(String name, Class<?>... types) throws Exception
    {
        Method result = flow.getDeclaredMethod(name, types);
        result.setAccessible(true);
        return result;
    }

    private void checkUnknownInsertionSource() throws Exception
    {
        String literal = "СтруктураДанных.Вставить(\"ИзвестныйКлюч\", 0);";
        String insertion = "СтруктураДанных.Вставить(ИмяКлюча, 1);";
        checkUnknownInsertionSource(literal, true, null);
        checkUnknownInsertionSource(literal + "\n" + insertion, false, insertion);
        checkUnknownInsertionSource(insertion + "\nСтруктураДанных.Insert(ДругоеИмя, 2);", false, null);
        String constructor = "Новый Структура(ИменаКлючей)";
        checkUnknownInsertionSource("СтруктураДанных = " + constructor + ";", false, constructor);
        checkUnknownInsertionSource("СтруктураДанных = " + constructor + ";\n" + insertion, false, null);
        checkUnknownInsertionSource("СтруктураДанных = Новый Структура(\"ИзвестныйКлюч\");", true, null);
    }

    private void checkUnknownInsertionSource(String statements, boolean strict, String expected) throws Exception
    {
        String source = """
            Процедура Проверить(ИменаКлючей)
                СтруктураДанных = Новый Структура;
            %s
            КонецПроцедуры
            """.formatted(statements);
        var ordinary = applyStructureWrites(source);
        if (strict ? ordinary == null || !complete(ordinary) : ordinary != null)
            throw new AssertionError("Обычный расчёт строгости для " + statements + ": " + ordinary);

        var lookup = Class.forName("tormozit.BslStructureInsertCommentTypes")
            .getDeclaredMethod("insertionSourceTypes", BooleanSupplier.class);
        lookup.setAccessible(true);
        try (var scope = (AutoCloseable)lookup.invoke(null, (BooleanSupplier)() -> false))
        {
            var composition = applyStructureWrites(source);
            if (composition == null || complete(composition) != strict)
                throw new AssertionError("Строгость состава при поиске вставки для " + statements + ": " + composition);
            var sourceOf = shape.getDeclaredMethod("unknownInsertion");
            sourceOf.setAccessible(true);
            var target = sourceOf.invoke(composition);
            if (expected == null ? target != null : target == null || sourceOffset(target) != source.indexOf(expected))
                throw new AssertionError("Цель перехода для " + statements + ": " + target);
        }
    }

    private Object applyStructureWrites(String source) throws Exception
    {
        var parsed = parser.parse(new StringReader(source));
        var module = (Module)parsed.getRootASTElement();
        new ResourceImpl(URI.createURI("platform:/resource/Fixture/Module.bsl")).getContents().add(module);
        var environments = module.allMethods().get(0).environments();
        var constructor = flow.getDeclaredConstructor(Module.class, Environments.class, Statement.class, Statement.class, Map.class);
        constructor.setAccessible(true);
        var analysis = constructor.newInstance(module, environments, null, null, null);
        var compositionOf = method("constructorComposition", Expression.class, int.class, Environments.class);
        var applyWrite = method("applyWrite", shape, Invocation.class, boolean.class, int.class);
        Object composition = null;
        for (var nodes = module.eAllContents(); nodes.hasNext();)
        {
            var node = nodes.next();
            if (node instanceof OperatorStyleCreator creator)
            {
                creator.eSet(BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE, structure(Set.of()));
                composition = compositionOf.invoke(null, creator, 0, environments);
                if (composition == null)
                    return null;
            }
            if (node instanceof Invocation invocation)
            {
                composition = applyWrite.invoke(analysis, composition, invocation, false, 0);
                if (composition == null)
                    return null;
            }
        }
        return composition;
    }

    private boolean complete(Object composition) throws Exception
    {
        var method = shape.getDeclaredMethod("complete");
        method.setAccessible(true);
        return (boolean)method.invoke(composition);
    }

    private static int sourceOffset(Object target) throws Exception
    {
        var offset = target.getClass().getDeclaredMethod("offset");
        offset.setAccessible(true);
        return (int)offset.invoke(target);
    }

    private void checkIterationCollection(String overwrite, boolean expectCollection) throws Exception
    {
        var parsed = parser.parse(new StringReader("""
            Процедура Проверить(Пара)
                Для Каждого Пара Из ТабличныеЧастиСХранилищем Цикл
                    Для Каждого СтрокаТабличнойЧасти Из Объект[Пара.Ключ] Цикл
                        %s
                        Результат = Пара.Значение;
                    КонецЦикла;
                КонецЦикла;
            КонецПроцедуры
            """.formatted(overwrite)));
        var module = (Module)parsed.getRootASTElement();
        var procedure = module.allMethods().get(0);
        var pair = procedure.getFormalParams().get(0);
        Expression collection = null;
        StaticFeatureAccess receiver = null;
        for (var nodes = procedure.eAllContents(); nodes.hasNext();)
        {
            var node = nodes.next();
            if (node instanceof ForEachStatement loop && "Пара".equals(loop.getVariableAccess().getName()))
                collection = loop.getCollection();
            if (node instanceof StaticFeatureAccess access && "Пара".equals(access.getName()))
            {
                var entry = BslFactory.eINSTANCE.createFeatureEntry();
                entry.setFeature(pair);
                entry.setEnvironments(Environments.ALL);
                access.getFeatureEntries().add(entry);
                if (access.eContainer() instanceof DynamicFeatureAccess property && "Значение".equals(property.getName()))
                    receiver = access;
            }
        }
        if (collection == null || receiver == null)
            throw new AssertionError("Коллекция цикла или обращение к значению отсутствует");
        var engine = Class.forName("tormozit.BslStructureInsertCommentTypes$InteractiveTypes");
        var constructor = engine.getDeclaredConstructor(BooleanSupplier.class);
        constructor.setAccessible(true);
        var find = engine.getDeclaredMethod("iterationCollection", StaticFeatureAccess.class);
        find.setAccessible(true);
        var result = find.invoke(constructor.newInstance((BooleanSupplier)() -> false), receiver);
        if (result != (expectCollection ? collection : null))
            throw new AssertionError("Коллекция для Пара.Значение: " + result);
    }

    private void check(String source, boolean strict, String label) throws Exception
    {
        var parsed = parser.parse(new StringReader(source));
        if (parsed.hasSyntaxErrors())
            throw new AssertionError(parsed.getSyntaxErrors().iterator().next());
        var module = (Module)parsed.getRootASTElement();
        new ResourceImpl(URI.createURI("platform:/resource/Fixture/Module.bsl")).getContents().add(module);
        var procedure = module.allMethods().stream().filter(candidate -> METHOD.equals(candidate.getName())).findFirst().orElseThrow();
        var variable = procedure.getFormalParams().get(0);
        StaticFeatureAccess read = null;
        SimpleStatement statement = null;
        for (var nodes = procedure.eAllContents(); nodes.hasNext();)
        {
            var item = nodes.next();
            if (item instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess member
                && "ЗначениеЗаполнено".equalsIgnoreCase(member.getName()))
                bindPlatform(member);
            if (item instanceof SimpleStatement simple && simple.getRight() != null
                && NodeModelUtils.getTokenText(NodeModelUtils.getNode(simple.getRight())).contains(READ))
                statement = simple;
            if (statement != null && item instanceof StaticFeatureAccess access && PARAMETER.equals(access.getName())
                && EcoreUtil.isAncestor(statement.getRight(), access))
                read = access;
        }
        if (statement == null || read == null)
            throw new AssertionError("Точка чтения отсутствует");

        var constructor = flow.getDeclaredConstructor(Module.class, Environments.class, Statement.class, Statement.class, Map.class);
        constructor.setAccessible(true);
        Object analysis = constructor.newInstance(module, Environments.ALL, null, null, null);
        var entryConstructor = shape.getDeclaredConstructor(TypeItem.class, Set.class);
        entryConstructor.setAccessible(true);
        Type body = structure(Set.of("мяк"));
        Object returned = entryConstructor.newInstance(body, Set.of("мяк"));
        Object entry = method("documentedParameterEntry", shape, List.class, EObject.class)
            .invoke(null, returned, List.of(body, structure(DOCUMENTED_KEYS)), procedure);
        if (entry == null)
            throw new AssertionError("Готовый объединённый тип не принят как состав на входе");
        Object before = before(analysis, procedure.getStatements(), statement, read, variable, entry);
        Object actual = before == null ? null : atExpression.invoke(analysis, statement, read, PARAMETER, before, 0);
        var keys = shape.getDeclaredMethod("keys");
        keys.setAccessible(true);
        if (strict ? actual == null || !ALL_KEYS.equals(keys.invoke(actual)) : actual != null)
            throw new AssertionError(label + ": состав " + (actual == null ? "нестрогий" : keys.invoke(actual)));
        System.out.println("Пройдено: " + label);
    }

    private Object before(Object analysis, List<Statement> statements, Statement readStatement, Expression read,
        Variable variable, Object state) throws Exception
    {
        for (Statement statement : statements)
        {
            if (state == null || statement == readStatement)
                return state;
            if (statement instanceof IfStatement choice && EcoreUtil.isAncestor(choice, readStatement))
            {
                var branches = new ArrayList<>(choice.getElsIfParts());
                branches.add(0, choice.getIfPart());
                var borrowed = shape.getDeclaredMethod("borrowed");
                borrowed.setAccessible(true);
                for (var branch : branches)
                {
                    state = possibleEffects.invoke(analysis, branch.getPredicate(), PARAMETER, state, 0, null, borrowed.invoke(state));
                    if (state == null || EcoreUtil.isAncestor(branch, readStatement))
                        return before(analysis, branch.getStatements(), readStatement, read, variable, state);
                }
                return before(analysis, choice.getElseStatements(), readStatement, read, variable, state);
            }
            state = advance.invoke(analysis, statement, read, variable, state, 0);
        }
        throw new AssertionError("Не найден путь до чтения");
    }

    private static Type structure(Set<String> names)
    {
        var type = McoreFactory.eINSTANCE.createType();
        type.setName("Structure");
        type.setContextDef(McoreFactory.eINSTANCE.createContextDef());
        for (String name : names)
        {
            var property = McoreFactory.eINSTANCE.createProperty();
            property.setName(name);
            type.getContextDef().getProperties().add(property);
        }
        return type;
    }

    private static void bindPlatform(StaticFeatureAccess access)
    {
        var target = McoreFactory.eINSTANCE.createMethod();
        target.setName("ValueIsFilled");
        new ResourceImpl(URI.createURI("platform:/plugin/com._1c.g5.v8.dt.platform/test")).getContents().add(target);
        var entry = BslFactory.eINSTANCE.createFeatureEntry();
        entry.setFeature(target);
        entry.setEnvironments(Environments.ALL);
        access.getFeatureEntries().add(entry);
    }
}
