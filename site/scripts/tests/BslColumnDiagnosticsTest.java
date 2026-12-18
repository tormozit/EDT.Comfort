import java.io.StringReader;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.RegistryFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.AnnotationModel;
import org.eclipse.ui.internal.editors.text.EditorsPlugin;
import org.eclipse.xtext.diagnostics.Severity;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.quickfix.IssueResolution;
import org.eclipse.xtext.ui.editor.quickfix.IssueResolutionProvider;
import org.eclipse.xtext.util.Pair;
import org.eclipse.xtext.util.Tuples;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.ui.editor.BslAnnotationIssueProcessor;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.google.inject.Guice;

import tormozit.BslLiteralValues;
import tormozit.DynamicFeatureAccessComputerHook;
import tormozit.Global;

/** Проверяет диапазоны диагностических аннотаций после переименования колонки. */
public final class BslColumnDiagnosticsTest
{
    private static final String UNKNOWN = "ДатаНеРасхода";
    private static final String KNOWN = "ДатаРасхода";
    private static final String BSL = """
        Процедура ПроверитьКолонки()
            М_Движения = Новый ТаблицаЗначений;
            М_Движения.Колонки.Добавить("ДатаОтгрузки", Новый ОписаниеТипов("Строка"));
            М_Движения.Колонки.Найти("ДатаОтгрузки").Имя = "ДатаРасхода";
            Имя = "ДатаНеРасхода";
            Для Каждого М_Элемент Из М_Движения Цикл
                Результат = М_Элемент.ДатаНеРасхода;
                Результат = М_Элемент["ДатаНеРасхода"];
                Результат = М_Элемент[Имя];
                Результат = М_Элемент.ДатаРасхода;
                Результат = М_Элемент["ДатаРасхода"];
            КонецЦикла;
        КонецПроцедуры
        """;

    public static void main(String[] args) throws Exception
    {
        initializePlatform(Path.of(args[0]));
        var parsed = parser().parse(new StringReader(BSL));
        if (parsed.hasSyntaxErrors())
            throw new AssertionError(parsed.getSyntaxErrors().iterator().next());
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/ColumnDiagnostics/Module.bsl"));
        resource.setParseResult(parsed);
        resource.getContents().add(parsed.getRootASTElement());
        Method procedure = ((Module)parsed.getRootASTElement()).allMethods().get(0);

        var literals = new ArrayList<StringLiteral>();
        var members = new ArrayList<DynamicFeatureAccess>();
        var constructors = new ArrayList<OperatorStyleCreator>();
        for (var nodes = procedure.eAllContents(); nodes.hasNext();)
        {
            EObject node = nodes.next();
            if (node instanceof StringLiteral literal)
                literals.add(literal);
            else if (node instanceof DynamicFeatureAccess access
                && (UNKNOWN.equals(access.getName()) || KNOWN.equals(access.getName())))
                members.add(access);
            else if (node instanceof OperatorStyleCreator constructor)
                constructors.add(constructor);
        }
        Type row = renamedFixtureRow(resource, procedure, literals);
        Type table = type("ValueTable");
        var rows = McoreFactory.eINSTANCE.createTypeContainerRef();
        rows.getTypes().add(row);
        table.setCollectionElementTypes(rows);
        Type description = type("TypeDescription");
        constructors.forEach(constructor -> constructor.setType(constructor.getParams().isEmpty() ? table : description));
        installTypeServices(resource, table, row);

        List<Issue> issues = diagnostics(resource, row, members, literals);
        var token = Pattern.compile(Pattern.quote(UNKNOWN)).matcher(BSL);
        var expected = new ArrayList<Position>();
        while (token.find())
            expected.add(new Position(token.start(), token.end() - token.start()));
        List<Position> actual = annotationPositions(issues);
        if (expected.size() != 3 || !expected.equals(actual))
            throw new AssertionError("Ожидались диапазоны трёх вхождений «" + UNKNOWN
                + "» без кавычек, получены диапазоны " + actual + ", ожидались " + expected);
        System.out.println("Все три вхождения «" + UNKNOWN + "» получили аннотации с точными границами.");
    }

    private static Type renamedFixtureRow(XtextResource resource, Method procedure, List<StringLiteral> literals)
        throws Exception
    {
        StringLiteral added = literal(literals, "ДатаОтгрузки");
        StringLiteral renamed = literal(literals, KNOWN);
        var source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
        source.setModuleUri(resource.getURI().toString());
        source.setMethodName(procedure.getName());
        source.setLocalOffset(NodeModelUtils.getNode(added).getOffset() + 1
            - NodeModelUtils.getNode(procedure).getTotalOffset());
        var property = McoreFactory.eINSTANCE.createDerivedProperty();
        property.setName("ДатаОтгрузки");
        property.setNameRu("ДатаОтгрузки");
        property.setEnvironments(Environments.ALL);
        property.setReadable(true);
        property.setWritable(true);
        property.setSource(source);
        var values = McoreFactory.eINSTANCE.createTypeContainerRef();
        values.getTypes().add(type("String"));
        property.setTypeContainer(values);
        Type row = type("ValueTableRow");
        row.getContextDef().getProperties().add(property);
        // Начальный тип имитирует вывод EDT из Колонки.Добавить. Переименование выполняет код плагина.
        var rename = Class.forName("tormozit.BslStructureInsertCommentTypes$ColumnRenames")
            .getDeclaredMethod("renameProperty", Type.class, String.class, String.class,
                EObject.class, Method.class, boolean.class);
        rename.setAccessible(true);
        if (!Boolean.TRUE.equals(rename.invoke(null, row, "ДатаОтгрузки", KNOWN, renamed, procedure, false)))
            throw new AssertionError("Колонка не переименована.");
        return row;
    }

    private static StringLiteral literal(List<StringLiteral> literals, String text)
    {
        return literals.stream().filter(literal ->
            ('"' + text + '"').equals(NodeModelUtils.getTokenText(NodeModelUtils.getNode(literal))))
            .findFirst().orElseThrow(() -> new AssertionError("В тексте нет литерала «" + text + "»."));
    }

    @SuppressWarnings("unchecked")
    private static List<Issue> diagnostics(XtextResource resource, Type row, List<DynamicFeatureAccess> members,
        List<StringLiteral> literals) throws Exception
    {
        var issues = new ArrayList<Issue>();
        var warning = DynamicFeatureAccessComputerHook.class.getDeclaredMethod("missingRowMemberMessage", Object[].class);
        warning.setAccessible(true);
        for (DynamicFeatureAccess member : members)
        {
            var args = new Object[] {member, List.of(row), "Свойство (метод) объекта не обнаружено"};
            String message = (String)warning.invoke(null, (Object)args);
            if (message != null)
            {
                INode name = NodeModelUtils.findNodesForFeature(member, BslPackage.Literals.FEATURE_ACCESS__NAME).get(0);
                issues.add(issue(message, "unknown-method-property", name.getOffset(), name.getLength()));
            }
        }
        var pass = new BslLiteralValues.Pass();
        var languages = BslLiteralValues.Pass.class.getDeclaredField("russian");
        languages.setAccessible(true);
        ((Map<XtextResource, Boolean>)languages.get(pass)).put(resource, true);
        for (StringLiteral literal : literals)
            for (var part : BslLiteralValues.unknownLiteralParts(literal, () -> false, pass))
                issues.add(issue(part.value(), "unknown-literal", part.offset(), part.length()));
        return issues;
    }

    private static Issue issue(String message, String code, int offset, int length)
    {
        var issue = new Issue.IssueImpl();
        issue.setMessage(message);
        issue.setCode(code);
        issue.setSeverity(Severity.WARNING);
        issue.setOffset(offset);
        issue.setLength(length);
        return issue;
    }

    private static List<Position> annotationPositions(List<Issue> issues)
    {
        var model = new AnnotationModel();
        model.connect(new Document(BSL));
        var resolutions = new IssueResolutionProvider()
        {
            @Override public boolean hasResolutionFor(String code) { return false; }
            @Override public List<IssueResolution> getResolutions(Issue issue) { return List.of(); }
        };
        new BslAnnotationIssueProcessor(null, model, resolutions).processIssues(issues, new NullProgressMonitor());
        var result = new ArrayList<Position>();
        model.getAnnotationIterator().forEachRemaining(annotation -> result.add(model.getPosition(annotation)));
        result.sort(Comparator.comparingInt(Position::getOffset));
        return result;
    }

    private static Type type(String name)
    {
        var type = McoreFactory.eINSTANCE.createType();
        type.setName(name);
        type.setContextDef(McoreFactory.eINSTANCE.createContextDefWithRefItem());
        return type;
    }

    private static void installTypeServices(XtextResource resource, Type table, Type row)
    {
        var types = new TypesComputer()
        {
            @Override public List<TypeItem> computeTypes(EObject object, Environments environments)
            {
                if (object instanceof StaticFeatureAccess access)
                    return switch (access.getName())
                    {
                        case "М_Движения" -> List.of(table);
                        case "М_Элемент" -> List.of(row);
                        default -> List.of();
                    };
                return object instanceof OperatorStyleCreator constructor ? List.of(constructor.getType()) : List.of();
            }
        };
        var properties = new DynamicFeatureAccessComputer()
        {
            @Override public Collection<Pair<Collection<Property>, TypeItem>> getAllProperties(
                Collection<TypeItem> owners, Resource context)
            {
                return owners.contains(row) ? List.of(Tuples.create(row.getContextDef().allProperties(), row)) : List.of();
            }
        };
        resource.setResourceServiceProvider((IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] {IResourceServiceProvider.class},
            (proxy, method, args) -> !method.getName().equals("get") ? null
                : args[0] == TypesComputer.class ? types
                : args[0] == DynamicFeatureAccessComputer.class ? properties : null));
    }

    private static void initializePlatform(Path logDirectory) throws Exception
    {
        var registry = RegistryFactory.createRegistry(null, null, null);
        RegistryFactory.setDefaultRegistryProvider(() -> registry);
        new EditorsPlugin();
        var platform = Class.forName("com._1c.g5.v8.dt.internal.platform.PlatformPlugin");
        var plugin = platform.getDeclaredConstructor().newInstance();
        var instance = platform.getDeclaredField("plugin");
        instance.setAccessible(true);
        instance.set(null, plugin);
        var runtimes = platform.getDeclaredField("runtimeRegistry");
        runtimes.setAccessible(true);
        runtimes.set(plugin, Class.forName("com._1c.g5.v8.dt.internal.platform.RuntimeRegistry")
            .getDeclaredConstructor().newInstance());
        var logs = Global.class.getDeclaredField("tempLogDir");
        logs.setAccessible(true);
        logs.set(null, logDirectory.toFile());
    }

    private static IParser parser()
    {
        org.eclipse.xtext.common.TerminalsStandaloneSetup.doSetup();
        BslPackage.eINSTANCE.getName();
        return Guice.createInjector(binder ->
        {
            var runtime = new BslRuntimeModule();
            binder.bind(org.eclipse.xtext.IGrammarAccess.class).to(runtime.bindIGrammarAccess());
            binder.bind(IParser.class).to(runtime.bindIParser());
            binder.bind(org.eclipse.xtext.parser.antlr.IAntlrTokenFileProvider.class).to(runtime.bindIAntlrTokenFileProvider());
            binder.bind(org.eclipse.xtext.parser.antlr.ITokenDefProvider.class).to(runtime.bindITokenDefProvider());
            binder.bind(org.eclipse.xtext.parser.ITokenToStringConverter.class).to(runtime.bindITokenToStringConverter());
            binder.bindConstant().annotatedWith(com.google.inject.name.Names.named("languageName")).to("com._1c.g5.v8.dt.bsl.Bsl");
            binder.bind(org.eclipse.xtext.parser.IAstFactory.class).to(org.eclipse.xtext.parser.DefaultEcoreElementFactory.class);
            binder.bind(org.eclipse.xtext.conversion.IValueConverterService.class)
                .to(org.eclipse.xtext.common.services.DefaultTerminalConverters.class);
            binder.bind(org.eclipse.xtext.conversion.impl.AbstractIDValueConverter.class).to(runtime.bindAbstractIDValueConverter());
            runtime.configureRuntimeLexer(binder);
        }).getInstance(IParser.class);
    }
}
