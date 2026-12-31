import java.io.StringReader;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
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
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.EObjectDescription;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.scoping.impl.SimpleScope;
import org.eclipse.xtext.ui.editor.quickfix.IssueResolution;
import org.eclipse.xtext.ui.editor.quickfix.IssueResolutionProvider;
import org.eclipse.xtext.util.Pair;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.ui.editor.BslAnnotationIssueProcessor;
import com._1c.g5.modeling.xtext.scoping.IIndexSlicePredicateService;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;
import com._1c.g5.v8.dt.metadata.mdtype.MdTypeFactory;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.Version;
import com.google.inject.Guice;

import tormozit.BslLiteralValues;
import tormozit.DynamicFeatureAccessComputerHook;
import tormozit.ComfortCheckIds;
import tormozit.Global;
import tormozit.MdTypeMapping;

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
        if (args.length > 1 && "attribute-key-definition".equals(args[1]))
        {
            verifyAttributeKeyDefinitions();
            return;
        }
        if (args.length > 1 && "column-alias".equals(args[1]))
        {
            verifyColumnCollectionAlias();
            verifyUnknownColumnDefinitions();
            return;
        }
        if (args.length > 1 && "column-parameter-completeness".equals(args[1]))
        {
            verifyColumnParameterCompleteness();
            verifyGroupedColumnBounds();
            return;
        }
        if (args.length > 1 && "platform-undefined".equals(args[1]))
        {
            verifyPlatformUndefinedFromTreeSearch();
            return;
        }
        if (args.length > 1 && "documented-column-removal".equals(args[1]))
        {
            verifyColumnParameterCompleteness(Path.of(args[0], "documented-column-removal.log"));
            return;
        }
        if (args.length > 1 && "documented-form-collection-member".equals(args[1]))
        {
            verifyDocumentedFormCollectionMembers();
            return;
        }
        if (args.length > 1 && "name-collision".equals(args[1]))
        {
            verifyNameCollisions();
            return;
        }
        if (args.length > 1 && ("form-literal-cache".equals(args[1]) || "form-literal-native".equals(args[1])))
        {
            verifyNativeFormNameLookup();
            if ("form-literal-cache".equals(args[1]))
            {
                verifyFormNameCache();
                verifyExternalFormParameter();
                verifyFormParameterReadsThroughCalls();
            }
            return;
        }
        if (args.length > 1 && "unknown-literal-benchmark".equals(args[1]))
        {
            new UnknownLiteralBenchmark(false).run(Path.of(args[0]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
            return;
        }
        if (args.length > 1 && "export-literal-skip".equals(args[1]))
        {
            verifyExportedLiteralSkip();
            return;
        }
        if (args.length > 1 && "type-cache-lifecycle".equals(args[1]))
        {
            try
            {
                verifyTemporaryParseTypeCache();
            }
            finally
            {
                Global.stopTempLogFlusher();
            }
            System.out.println("OK: снимок кэша типов при временном и реальном частичном разборе");
            return;
        }
        if (args.length > 1 && "export-literal-file-index".equals(args[1]))
        {
            verifyBslModuleVersion();
            verifyWithoutNestedCacheKey();
            verifyWithoutNestedReceiver();
            verifyExportedLiteralFileIndex(Path.of(args[0]));
            return;
        }
        verifyColumnParameterCompleteness();
        verifyAttributeKeyDefinitions();
        verifyColumnParameterCompleteness(Path.of(args[0], "documented-column-removal.log"));
        verifyGroupedColumnBounds();
        verifyColumnCollectionAlias();
        verifyUnknownColumnDefinitions();
        verifyDocumentedFormCollectionMembers();
        verifyPlatformUndefinedFromTreeSearch();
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

    private static void verifyColumnParameterCompleteness() throws Exception
    {
        verifyColumnParameterCompleteness(null);
    }

    private static void verifyAttributeKeyDefinitions() throws Exception
    {
        String text = """
            Процедура Проверить()
                СтарыеЗначения = ОбщегоНазначения.ЗначенияРеквизитовОбъекта(Ссылка,
                    "Ссылка, Пользователи, Профиль.Наименование КАК ИмяПрофиля, "
                    + "Атрибут.Представление, Пометка" + "Удаления");
                Результат = СтарыеЗначения.Пользователи;
            КонецПроцедуры
            """;
        IParseResult parsed = parser().parse(new StringReader(text));
        var resource = new XtextResource(URI.createPlatformResourceURI("/ColumnDiagnostics/AttributeKeys.bsl", true));
        resource.setParseResult(parsed);
        resource.getContents().add(parsed.getRootASTElement());
        Invocation call = org.eclipse.xtext.EcoreUtil2.getAllContentsOfType(parsed.getRootASTElement(),
            Invocation.class).get(0);

        Class<?> engine = Class.forName("tormozit.BslInvocationTypeRules$Call");
        Map<String, String> spellings = Map.of("Ссылка", "Ссылка", "Пользователи", "Пользователи",
            "ИмяПрофиля", "ИмяПрофиля", "АтрибутПредставление", "Атрибут.Представление",
            "ПометкаУдаления", "Пометка\" + \"Удаления");
        Map<String, List<TypeItem>> fields = new java.util.LinkedHashMap<>();
        spellings.keySet().forEach(key -> fields.put(key, List.of(type("String"))));
        var origin = engine.getDeclaredMethod("attributeStructureSource", Invocation.class);
        origin.setAccessible(true);
        var source = (com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource)origin.invoke(null, call);
        if (source == null)
            throw new AssertionError("Вычисленная структура должна хранить ссылку на вызов.");
        var fill = engine.getDeclaredMethod("addStructureFields", Type.class, Map.class, Supplier.class);
        fill.setAccessible(true);
        Type result = type("Structure");
        fill.invoke(null, result, fields, (Supplier<?>)() -> source);
        var target = Class.forName("tormozit.BslStructureInsertCommentTypes")
            .getDeclaredMethod("propertySourceUriFor", Property.class, Resource.class);
        target.setAccessible(true);
        int argumentOffset = NodeModelUtils.findActualNodeFor(call.getParams().get(1)).getOffset();
        if (result.getContextDef().getProperties().size() != spellings.size())
            throw new AssertionError("Не все ключи аргумента попали в тип структуры: " + fields.keySet());
        for (Property property : result.getContextDef().getProperties())
        {
            if (!(property instanceof com._1c.g5.v8.dt.mcore.DerivedProperty derived) || derived.getSource() != source)
                throw new AssertionError("Ключ должен ссылаться на общий источник вызова: " + property.getName());
            var definition = target.invoke(null, property, resource);
            String spelling = spellings.get(property.getName());
            if (definition == null)
                throw new AssertionError("У ключа нет определения: " + property.getName());
            var offset = definition.getClass().getDeclaredMethod("offset");
            var length = definition.getClass().getDeclaredMethod("length");
            offset.setAccessible(true);
            length.setAccessible(true);
            int expected = text.indexOf(spelling, argumentOffset);
            if (!Integer.valueOf(expected).equals(offset.invoke(definition))
                || !Integer.valueOf(spelling.length()).equals(length.invoke(definition)))
                throw new AssertionError("Неверный диапазон ключа " + property.getName() + ": " + definition);
        }
        String shift = "// Добавленная строка\n";
        IParseResult edited = parser().parse(new StringReader(shift + text));
        var current = new XtextResource(resource.getURI());
        current.setParseResult(edited);
        current.getContents().add(edited.getRootASTElement());
        var revalidate = target.getDeclaringClass().getDeclaredMethod("currentPropertySources", Resource.class,
            target.getReturnType());
        revalidate.setAccessible(true);
        Property users = result.getContextDef().getProperties().stream()
            .filter(property -> "Пользователи".equals(property.getName())).findFirst().orElseThrow();
        Object saved = target.invoke(null, users, resource);
        List<?> updated = (List<?>)revalidate.invoke(null, current, saved);
        var offset = saved.getClass().getDeclaredMethod("offset");
        offset.setAccessible(true);
        if (updated == null || updated.size() != 1
            || !Integer.valueOf(text.indexOf("Пользователи", argumentOffset) + shift.length())
                .equals(offset.invoke(updated.get(0))))
            throw new AssertionError("Переход должен уточнить диапазон ключа в актуальном тексте.");
        System.out.println("Все ключи структуры ведут в свои диапазоны аргумента.");
    }

    private static void verifyColumnParameterCompleteness(Path removalLog) throws Exception
    {
        String source = """
            // Параметры:
            //  М_Движения - ТаблицаЗначений
            Процедура ДополнитьВыборку(М_Движения) Экспорт
                М_Движения.НоваяСсылка = Истина;
                КолонкаСсылки = М_Движения.Колонки.Найти("Ссылка");
                Если КолонкаСсылки <> Неопределено Тогда
                    КолонкаСсылки.Имя = "НоваяСсылка";
                    М_Движения.Колонки.Добавить("Ссылка");
                    Для Каждого СтрокаТаблицы Из М_Движения Цикл
                        СтрокаТаблицы.Ссылка = СтрокаТаблицы.НоваяСсылка;
                    КонецЦикла;
                    М_Движения.Колонки.Удалить(КолонкаСсылки);
                КонецЕсли;
            КонецПроцедуры

            Процедура ПроверитьНовуюТаблицу()
                М_Движения = Новый ТаблицаЗначений;
                М_Движения.Колонки.Добавить("Ссылка");
                М_Движения.НоваяСсылка = Истина;
                КолонкаСсылки = М_Движения.Колонки.Найти("Ссылка");
                Для Каждого СтрокаТаблицы Из М_Движения Цикл
                    Значение = СтрокаТаблицы.НоваяСсылка;
                КонецЦикла;
            КонецПроцедуры

            // Параметры:
            //  М_Движения - ТаблицаЗначений - описание:
            //   * Ссылка - Строка
            //   * НоваяСсылка - Строка
            Процедура ПроверитьОбновленноеОписание(М_Движения) Экспорт
                М_Движения.НоваяСсылка = Истина;
                КолонкаСсылки = М_Движения.Колонки.Найти("Ссылка");
                Для Каждого СтрокаТаблицы Из М_Движения Цикл
                    Значение = СтрокаТаблицы.НоваяСсылка;
                КонецЦикла;
            КонецПроцедуры
            """;
        int removedColumnOffset = source.indexOf("* НоваяСсылка - Строка") + 2;
        if (removalLog != null)
            source = source.replace("//   * НоваяСсылка - Строка\n", "");
        var parsed = parser().parse(new StringReader(source));
        var commentProvider = new BslMultiLineCommentDocumentationProvider();
        var documentationServices = (IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] {IResourceServiceProvider.class},
            (proxy, method, args) -> method.getName().equals("get") && args[0] == BslMultiLineCommentDocumentationProvider.class
                ? commentProvider : null);
        var providers = IResourceServiceProvider.Registry.INSTANCE.getExtensionToFactoryMap();
        Object previous = providers.put("bsl", documentationServices);
        try
        {
            verifyColumnParameterCompleteness(source, parsed, removalLog, removedColumnOffset);
        }
        finally
        {
            if (previous == null)
                providers.remove("bsl");
            else
                providers.put("bsl", previous);
            Global.stopTempLogFlusher();
        }
    }

    private static void verifyColumnParameterCompleteness(String source, IParseResult parsed, Path removalLog,
        int removedColumnOffset) throws Exception
    {
        var resource = new XtextResource(URI.createURI("platform:/resource/ColumnDiagnostics/Parameter.bsl"));
        resource.setParseResult(parsed);
        Module module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        module.setEnvironments(Environments.ALL);
        var describe = BslLiteralValues.class.getDeclaredMethod("describeDynamicColumns",
            com._1c.g5.v8.dt.bsl.model.Expression.class, List.class, XtextResource.class, boolean.class);
        describe.setAccessible(true);
        var complete = BslLiteralValues.class.getDeclaredMethod("columnSetComplete",
            com._1c.g5.v8.dt.bsl.model.Expression.class);
        complete.setAccessible(true);
        var describeDeclaration = BslLiteralValues.class.getDeclaredMethod("describeDeclaredTableColumns",
            com._1c.g5.v8.dt.bsl.model.FormalParam.class, List.class, XtextResource.class);
        describeDeclaration.setAccessible(true);
        var hasSeparatePropertyCheck = DynamicFeatureAccessComputerHook.class.getDeclaredMethod(
            "hasSeparatelyCheckedProperties", DynamicFeatureAccess.class, List.class);
        hasSeparatePropertyCheck.setAccessible(true);
        Type collection = type("ValueTableColumnCollection");
        for (Method procedure : module.allMethods())
        {
            procedure.setEnvironments(Environments.ALL);
            boolean constructed = procedure.getFormalParams().isEmpty();
            boolean updatedDocumentation = "ПроверитьОбновленноеОписание".equals(procedure.getName());
            if (removalLog != null && !updatedDocumentation)
                continue;
            DynamicFeatureAccess columns = null;
            DynamicFeatureAccess tableMember = null;
            DynamicFeatureAccess rowMember = null;
            StringLiteral added = null;
            Type table = type("ValueTable");
            Type row = type("ValueTableRow");
            for (var nodes = procedure.eAllContents(); nodes.hasNext();)
            {
                EObject node = nodes.next();
                if (node instanceof OperatorStyleCreator constructor)
                    constructor.setType(table);
                else if (node instanceof StaticFeatureAccess access && !constructed
                    && "М_Движения".equals(access.getName()))
                {
                    UnknownLiteralBenchmark.bind(access, procedure.getFormalParams().get(0));
                    access.getTypes().add(table);
                }
                else if (node instanceof DynamicFeatureAccess access && "НоваяСсылка".equals(access.getName()))
                {
                    if (access.getSource() instanceof StaticFeatureAccess receiver && "М_Движения".equals(receiver.getName()))
                        tableMember = access;
                    else
                        rowMember = access;
                }
                else if (node instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess access)
                {
                    if ("Найти".equals(access.getName()))
                        columns = (DynamicFeatureAccess)access.getSource();
                    else if ("Добавить".equals(access.getName()))
                        added = (StringLiteral)call.getParams().get(0);
                }
            }
            if (columns == null || added == null && !updatedDocumentation || tableMember == null || rowMember == null)
                throw new AssertionError("В сценарии должны быть поиск колонки, обращения к таблице и строке.");
            // В готовом типе EDT есть одна колонка, выведенная из кода или из прежнего комментария.
            var origin = BslFactory.eINSTANCE.createBslDerivedPropertySource();
            origin.setModuleUri(resource.getURI().toString());
            origin.setMethodName(procedure.getName());
            int columnOffset = updatedDocumentation ? source.indexOf("* Ссылка - Строка") + 2
                : NodeModelUtils.getNode(added).getOffset() + 1;
            origin.setLocalOffset(columnOffset - NodeModelUtils.getNode(procedure).getTotalOffset());
            var column = McoreFactory.eINSTANCE.createDerivedProperty();
            column.setName("Ссылка");
            column.setNameRu("Ссылка");
            column.setEnvironments(Environments.ALL);
            column.setReadable(true);
            column.setSource(origin);
            row.getContextDef().getProperties().add(column);
            if (removalLog != null)
            {
                var staleColumn = McoreFactory.eINSTANCE.createDerivedProperty();
                staleColumn.setName("НоваяСсылка");
                staleColumn.setNameRu("НоваяСсылка");
                staleColumn.setEnvironments(Environments.ALL);
                staleColumn.setReadable(true);
                var staleOrigin = org.eclipse.emf.ecore.util.EcoreUtil.copy(origin);
                staleOrigin.setLocalOffset(removedColumnOffset - NodeModelUtils.getNode(procedure).getTotalOffset());
                staleColumn.setSource(staleOrigin);
                row.getContextDef().getProperties().add(staleColumn);
                verifyDocumentedColumnRecheck(staleColumn, resource.getURI(), procedure.getName());
            }
            var rows = McoreFactory.eINSTANCE.createTypeContainerRef();
            rows.getTypes().add(row);
            table.setCollectionElementTypes(rows);
            if (constructed)
            {
                columns.getSource().getTypes().add(table);
                tableMember.getSource().getTypes().add(table);
            }
            rowMember.getSource().getTypes().add(row);
            installTypeServices(resource, table, row);

            Object composition = describe.invoke(null, columns, List.of(collection), resource, false);
            var namesAccessor = composition.getClass().getDeclaredMethod("names");
            namesAccessor.setAccessible(true);
            var completeAccessor = composition.getClass().getDeclaredMethod("complete");
            completeAccessor.setAccessible(true);
            Object names = namesAccessor.invoke(composition);
            boolean hoverComplete = (boolean)completeAccessor.invoke(composition);
            boolean checkComplete = (boolean)complete.invoke(null, columns);
            String diagnostic = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(rowMember,
                Environments.ALL, List.of(row));
            String result = procedure.getName() + " names=" + names + " hoverComplete=" + hoverComplete
                + " checkComplete=" + checkComplete + " rowDiagnostic=" + diagnostic;
            if (removalLog != null)
            {
                Object rowComposition = describe.invoke(null, rowMember.getSource(), List.of(row), resource, true);
                Object rowNames = namesAccessor.invoke(rowComposition);
                boolean rowComplete = (boolean)completeAccessor.invoke(rowComposition);
                String tableDiagnostic = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(tableMember,
                    Environments.ALL, List.of(table));
                var documentedColumns = rowComposition.getClass().getDeclaredMethod("documentedColumns");
                documentedColumns.setAccessible(true);
                Object documentation = documentedColumns.invoke(rowComposition);
                String observed = result + " rowNames=" + rowNames + " rowComplete=" + rowComplete
                    + " tableDiagnostic=" + tableDiagnostic + " documentation=" + documentation;
                Files.writeString(removalLog, observed + System.lineSeparator());
                if (!List.of("Ссылка").equals(names) || !List.of("Ссылка").equals(rowNames)
                    || !hoverComplete || !checkComplete || !rowComplete || diagnostic == null || tableDiagnostic == null
                    || documentation == null)
                    throw new AssertionError("Удалённая колонка осталась в составе или не вернулась диагностика: " + observed);
                var typesOf = documentation.getClass().getDeclaredMethod("typesOf", String.class);
                var definition = documentation.getClass().getDeclaredMethod("definition", String.class);
                typesOf.setAccessible(true);
                definition.setAccessible(true);
                if (!List.of("Строка").equals(typesOf.invoke(documentation, "Ссылка"))
                    || definition.invoke(documentation, "Ссылка") == null
                    || definition.invoke(documentation, "НоваяСсылка") != null)
                    throw new AssertionError("Тип и источник колонки должны соответствовать актуальному описанию: " + observed);
                System.out.println("Удаление документированной колонки отражено в таблице, строке и диагностике.");
                return;
            }
            List<String> expectedNames = updatedDocumentation ? List.of("Ссылка", "НоваяСсылка") : List.of("Ссылка");
            boolean expectedComplete = constructed || updatedDocumentation;
            if (updatedDocumentation)
            {
                Object declaration = describeDeclaration.invoke(null, procedure.getFormalParams().get(0), List.of(table), resource);
                if (!expectedNames.equals(namesAccessor.invoke(declaration))
                    || !Boolean.TRUE.equals(completeAccessor.invoke(declaration)))
                    throw new AssertionError("Состав из комментария параметра: " + declaration);
            }
            if (!expectedNames.equals(names) || hoverComplete != expectedComplete || checkComplete != expectedComplete
                || (diagnostic != null) != constructed)
                throw new AssertionError(result + " expectedComplete=" + expectedComplete);
            if (updatedDocumentation)
            {
                Object rowComposition = describe.invoke(null, rowMember.getSource(), List.of(row), resource, true);
                if (!expectedNames.equals(namesAccessor.invoke(rowComposition))
                    || !Boolean.TRUE.equals(completeAccessor.invoke(rowComposition)))
                    throw new AssertionError("Состав строки после правки комментария: " + rowComposition);
            }
            String tableDiagnostic = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(tableMember,
                Environments.ALL, List.of(table));
            if ((tableDiagnostic != null) != constructed)
                throw new AssertionError(procedure.getName() + ": диагностика колонки таблицы: " + tableDiagnostic);
            if (!Boolean.TRUE.equals(hasSeparatePropertyCheck.invoke(null, tableMember, List.of(table))))
                throw new AssertionError(procedure.getName() + ": обращение к колонке обходит проверку динамических свойств.");
        }
        if (removalLog != null)
            throw new AssertionError("Не найден сценарий удаления документированной колонки.");
        System.out.println("Полнота колонок совпадает в подсказке и проверке для параметра и новой таблицы.");
    }

    private static void verifyDocumentedColumnRecheck(Property property, URI module, String method) throws Exception
    {
        var check = DynamicFeatureAccessComputerHook.class.getDeclaredMethod("canHaveStaleColumn",
            Property.class, URI.class, Map.class);
        check.setAccessible(true);
        var unrelatedModule = URI.createPlatformResourceURI("/ColumnDiagnostics/Unrelated.bsl", true);
        String scope = method.toLowerCase(java.util.Locale.ROOT);
        if (Boolean.TRUE.equals(check.invoke(null, property, module, Map.of()))
            || Boolean.TRUE.equals(check.invoke(null, property, module, Map.of(module, Set.of("другойметод"))))
            || Boolean.TRUE.equals(check.invoke(null, property, module, Map.of(unrelatedModule, Set.of(scope))))
            || !Boolean.TRUE.equals(check.invoke(null, property, module, Map.of(module, Set.of(scope)))))
            throw new AssertionError("Готовая колонка должна перепроверяться только при правке её источника.");
    }


    private static void verifyColumnCollectionAlias() throws Exception
    {
        var resource = parseLiteralFixture("""
            Процедура Разместить(ФайлыПакета, Колонки, Замена, Имя)
                Колонки = ФайлыПакета.Картинки.Колонки;
                Колонки.Добавить("Адрес", Новый ОписаниеТипов("Строка"));
                Колонки.Добавить("Подпись", Новый ОписаниеТипов("Строка"));
                Значение = 0;
                Колонки.Добавить("ЧерезОператор", Новый ОписаниеТипов("Строка"));
                Колонки = Замена;
                Колонки.Добавить("Чужая");
                Для Каждого Картинка Из ФайлыПакета.Картинки Цикл
                    Значение = Картинка.Адрес;
                КонецЦикла;
                Колонки = ФайлыПакета.Картинки.Колонки;
                Колонки.Добавить(Имя);
                Для Каждого Картинка Из ФайлыПакета.Картинки Цикл
                    Значение = Картинка.Адрес;
                КонецЦикла;
                ФайлыПакета.Картинки = Замена;
                Колонки.Добавить("Старая");
                Для Каждого Картинка Из ФайлыПакета.Картинки Цикл
                    Значение = Картинка.Адрес;
                КонецЦикла;
            КонецПроцедуры
            """, "ColumnAlias");
        Method procedure = ((Module)resource.getParseResult().getRootASTElement()).allMethods().get(0);
        var reads = new ArrayList<DynamicFeatureAccess>();
        for (var nodes = procedure.eAllContents(); nodes.hasNext();)
        {
            EObject node = nodes.next();
            if (node instanceof StaticFeatureAccess access)
                for (var parameter : procedure.getFormalParams())
                    if (parameter.getName().equalsIgnoreCase(access.getName()))
                        UnknownLiteralBenchmark.bind(access, parameter);
            if (node instanceof ForEachStatement loop && loop.getCollection() instanceof DynamicFeatureAccess table)
                reads.add(table);
        }
        Type table = type("ValueTable");
        var rows = McoreFactory.eINSTANCE.createTypeContainerDef();
        Type row = type("ValueTableRow");
        row.getContextDef().getProperties().add(typedProperty("Данные", type("String")));
        rows.getTypes().add(row);
        table.setCollectionElementTypes(rows);
        table.getContextDef().getProperties().add(typedProperty("Columns", type("ValueTableColumnCollection")));
        Type packet = type("Structure");
        packet.getContextDef().getProperties().add(typedProperty("Картинки", table));
        installTypeServices(resource, table, row);
        var rewrite = Class.forName("tormozit.BslStructureInsertCommentTypes$ColumnRenames")
            .getDeclaredMethod("withPropertyTableColumns", List.class, Variable.class,
                StaticFeatureAccess.class, Environments.class);
        rewrite.setAccessible(true);
        for (int i = 0; i < reads.size(); i++)
        {
            var read = (StaticFeatureAccess)reads.get(i).getSource();
            var updated = (List<?>)rewrite.invoke(null, List.of(packet), procedure.getFormalParams().get(0),
                read, Environments.ALL);
            Type updatedPacket = (Type)updated.get(0);
            Type updatedTable = (Type)updatedPacket.getContextDef().getProperties().get(0).getTypes().get(0);
            Type updatedRow = (Type)updatedTable.getCollectionElementTypes().allTypes().get(0);
            var names = updatedRow.getContextDef().allProperties().stream().map(Property::getName).toList();
            List<String> expected = i < 2 ? List.of("Данные", "Адрес", "Подпись", "ЧерезОператор") : List.of("Данные");
            if (!names.equals(expected))
                throw new AssertionError("Чтение " + i + ": ожидались " + expected + ", получены " + names);
        }
        var unknown = Class.forName("tormozit.BslStructureInsertCommentTypes")
            .getDeclaredMethod("unknownColumnAliasAddition", Expression.class);
        unknown.setAccessible(true);
        if (unknown.invoke(null, reads.get(0)) != null || unknown.invoke(null, reads.get(1)) == null)
            throw new AssertionError("Вычисляемое имя колонки должно учитываться с позиции вызова Добавить.");
    }

    private static Property typedProperty(String name, Type type)
    {
        Property property = McoreFactory.eINSTANCE.createProperty();
        property.setName(name);
        property.setNameRu(name);
        property.setEnvironments(Environments.ALL);
        var types = McoreFactory.eINSTANCE.createTypeContainerDef();
        types.getTypes().add(type);
        property.setTypeContainer(types);
        return property;
    }

    private static void verifyUnknownColumnDefinitions() throws Exception
    {
        String add = "Таблица.Колонки.Добавить(Имя);";
        String insert = "Таблица.Колонки.Вставить(0, ДругоеИмя);";
        String alias = "Коллекция.Добавить(Имя);";
        verifyUnknownColumnDefinition(add, add, false);
        verifyUnknownColumnDefinition(insert, insert, true);
        verifyUnknownColumnDefinition(add + "\n" + insert, null, false);
        verifyUnknownColumnDefinition("Коллекция = Таблица.Колонки;\n" + alias, alias, false);
        verifyUnknownColumnDefinition("Коллекция = Таблица.Колонки;\n" + alias + "\n" + insert, null, false);
    }

    private static void verifyUnknownColumnDefinition(String additions, String expected, boolean readRow) throws Exception
    {
        String read = readRow ? """
            Для Каждого СтрокаТаблицы Из Таблица Цикл
                Результат = СтрокаТаблицы.НеизвестнаяКолонка;
            КонецЦикла;
            """ : "Результат = Таблица.НеизвестнаяКолонка;";
        String source = """
            Процедура Проверить(Таблица, СтрокаТаблицы, Коллекция, Имя, ДругоеИмя)
                Таблица = Новый ТаблицаЗначений;
            %s
            %s
            КонецПроцедуры
            """.formatted(additions, read);
        var resource = parseLiteralFixture(source, "UnknownColumnDefinition");
        var procedure = ((Module)resource.getParseResult().getRootASTElement()).allMethods().get(0);
        Type table = type("ValueTable");
        Type row = type("ValueTableRow");
        var rows = McoreFactory.eINSTANCE.createTypeContainerRef();
        rows.getTypes().add(row);
        table.setCollectionElementTypes(rows);
        installTypeServices(resource, table, row);
        Expression receiver = null;
        for (var nodes = procedure.eAllContents(); nodes.hasNext();)
        {
            EObject node = nodes.next();
            if (node instanceof StaticFeatureAccess access)
            {
                for (var parameter : procedure.getFormalParams())
                    if (parameter.getName().equalsIgnoreCase(access.getName()))
                        UnknownLiteralBenchmark.bind(access, parameter);
                if ("Таблица".equals(access.getName()))
                    access.getTypes().add(table);
                if ("СтрокаТаблицы".equals(access.getName()))
                    access.getTypes().add(row);
            }
            if (node instanceof DynamicFeatureAccess access && "НеизвестнаяКолонка".equals(access.getName()))
                receiver = access.getSource();
        }
        if (receiver == null)
            throw new AssertionError("Обращение к неизвестной колонке отсутствует");
        var describe = BslLiteralValues.class.getDeclaredMethod("describeDynamicColumns", Expression.class, List.class,
            XtextResource.class, boolean.class, BooleanSupplier.class);
        describe.setAccessible(true);
        var composition = describe.invoke(null, receiver, List.of(readRow ? row : table), resource,
            readRow, (BooleanSupplier)() -> false);
        var sourceOf = composition.getClass().getDeclaredMethod("incompleteSource");
        sourceOf.setAccessible(true);
        var target = sourceOf.invoke(composition);
        if (expected == null ? target != null : target == null || definitionOffset(target) != source.indexOf(expected))
            throw new AssertionError("Место добавления неизвестных колонок для " + additions + ": " + target);
    }

    private static int definitionOffset(Object target) throws Exception
    {
        var offset = target.getClass().getDeclaredMethod("offset");
        offset.setAccessible(true);
        return (int)offset.invoke(target);
    }

    private static void verifyGroupedColumnBounds() throws Exception
    {
        var parsed = parser().parse(new StringReader("""
            Процедура Проверить(Поля)
                Таблица = Новый ТаблицаЗначений;
                Таблица.Свернуть(Поля);
                Таблица.НайтиСтроки(Новый Структура);
            КонецПроцедуры
            """));
        var resource = new XtextResource(URI.createURI("platform:/resource/ColumnDiagnostics/Grouped.bsl"));
        resource.setParseResult(parsed);
        Module module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        module.setEnvironments(Environments.ALL);
        Method method = module.allMethods().get(0);
        method.setEnvironments(Environments.ALL);
        var calls = org.eclipse.xtext.EcoreUtil2.getAllContentsOfType(method, Invocation.class);
        var before = ((DynamicFeatureAccess)calls.get(0).getMethodAccess()).getSource();
        var after = ((DynamicFeatureAccess)calls.get(1).getMethodAccess()).getSource();

        Type input = type("ValueTable");
        Type grouped = type("ValueTable");
        Type row = type("ValueTableRow");
        Property column = McoreFactory.eINSTANCE.createProperty();
        column.setName("Ссылка");
        row.getContextDef().getProperties().add(column);
        var rows = McoreFactory.eINSTANCE.createTypeContainerRef();
        rows.getTypes().add(row);
        input.setCollectionElementTypes(rows);
        grouped.setCollectionElementTypes(org.eclipse.emf.ecore.util.EcoreUtil.copy(rows));
        before.getTypes().add(input);
        after.getTypes().add(grouped);
        installTypeServices(resource, input, row);

        var projection = Class.forName("tormozit.BslInvocationTypeRules$UnloadComposition").getDeclaredConstructor(
            boolean.class, com._1c.g5.v8.dt.bsl.model.Expression.class);
        projection.setAccessible(true);
        grouped.eAdapters().add((org.eclipse.emf.common.notify.Adapter)projection.newInstance(false, before));
        var complete = BslLiteralValues.class.getDeclaredMethod("columnSetComplete", com._1c.g5.v8.dt.bsl.model.Expression.class);
        complete.setAccessible(true);
        if (!Boolean.TRUE.equals(complete.invoke(null, after)))
            throw new AssertionError("Свёртка с вычисляемым списком сохраняет полный набор возможных входных колонок.");
        verifyColumnCompositionUnion(resource, after, grouped, true);
        input.eAdapters().add((org.eclipse.emf.common.notify.Adapter)projection.newInstance(false, null));
        if (!Boolean.FALSE.equals(complete.invoke(null, after)))
            throw new AssertionError("Свёртка с вычисляемым списком не подтверждает полноту открытого входного состава.");
        verifyColumnCompositionUnion(resource, after, grouped, false);
    }

    private static void verifyColumnCompositionUnion(XtextResource resource,
        com._1c.g5.v8.dt.bsl.model.Expression expression, Type table, boolean expectedComplete) throws Exception
    {
        var metadata = MdTypeFactory.eINSTANCE;
        var register = metadata.createInformationRegisterTypes();
        var recordSet = type("InformationRegisterRecordSet.Напоминания");
        var recordSetType = metadata.createMdRecordSetType();
        recordSetType.setType(recordSet);
        register.setRecordSetType(recordSetType);
        var record = type("InformationRegisterRecord.Напоминания");
        var recordType = metadata.createMdRecordType();
        recordType.setType(record);
        register.setRecordType(recordType);
        Property dimension = McoreFactory.eINSTANCE.createProperty();
        dimension.setName("Пользователь");
        record.getContextDef().getProperties().add(dimension);

        var describe = DynamicFeatureAccessComputerHook.class.getDeclaredMethod("describeDynamicProperties", EObject.class,
            com._1c.g5.v8.dt.bsl.model.Expression.class, com._1c.g5.v8.dt.bsl.model.Expression.class,
            List.class, XtextResource.class, Environments.class);
        describe.setAccessible(true);
        Object composition = describe.invoke(null, expression, expression, null, List.of(table, recordSet), resource, Environments.ALL);
        var names = composition.getClass().getDeclaredMethod("names");
        var complete = composition.getClass().getDeclaredMethod("complete");
        names.setAccessible(true);
        complete.setAccessible(true);
        if (!List.of("Ссылка", "Пользователь").equals(names.invoke(composition))
            || !Boolean.valueOf(expectedComplete).equals(complete.invoke(composition)))
            throw new AssertionError("Состав таблицы и набора записей должен включать обе ветки: " + composition);
    }

    private static void verifyNameCollisions() throws Exception
    {
        var platforms = new java.util.LinkedHashMap<String, Type>();
        var subjects = new ArrayList<Type>();
        var expectedNames = List.of("ИмяКолонки", "ColumnName", "ИмяКлюча", "ИмяПараметра", "ИмяЗначенияПеречисления");
        var typeNames = List.of("ValueTableRow", "ValueTreeRow", "Structure",
            "SpreadsheetDocumentTemplateParameters", "EnumManagerEnumerationName");
        var englishNames = List.of("ColumnName", "ColumnName", "KeyName", "ParameterName", "EnumValueName");
        var russianNames = List.of("ИмяКолонки", "ИмяКолонки", "ИмяКлюча", "ИмяПараметра", "ИмяЗначенияПеречисления");
        var platformResource = new org.eclipse.emf.ecore.resource.impl.ResourceImpl(
            URI.createURI("platform:/plugin/Fixture/collections"));
        for (int i = 0; i < typeNames.size(); i++)
        {
            Type templateType = type(typeNames.get(i));
            platformResource.getContents().add(templateType);
            var template = McoreFactory.eINSTANCE.createProperty();
            template.setName(englishNames.get(i));
            template.setNameRu(russianNames.get(i));
            template.setDependsOnMetadata(i < 2);
            templateType.getContextDef().getProperties().add(template);
            var staticProperty = McoreFactory.eINSTANCE.createProperty();
            staticProperty.setName("Parent");
            staticProperty.setNameRu("Родитель");
            templateType.getContextDef().getProperties().add(staticProperty);
            platforms.put(templateType.getName(), templateType);

            Type subject = type(typeNames.get(i));
            subject.getContextDef().getProperties().add(org.eclipse.emf.ecore.util.EcoreUtil.copy(staticProperty));
            var field = McoreFactory.eINSTANCE.createProperty();
            field.setName(expectedNames.get(i));
            field.setNameRu(expectedNames.get(i));
            field.setReadable(true);
            subject.getContextDef().getProperties().add(field);
            subjects.add(subject);
        }
        var registry = IEObjectProvider.Registry.INSTANCE;
        var providers = registry.getClass().getDeclaredField("providerByClass");
        providers.setAccessible(true);
        var provider = (IEObjectProvider)Proxy.newProxyInstance(IEObjectProvider.class.getClassLoader(),
            new Class<?>[] {IEObjectProvider.class}, (proxy, method, args) -> switch (method.getName())
            {
                case "getEClass" -> McorePackage.Literals.TYPE_ITEM;
                case "getProxy" -> platforms.get(args[0]);
                default -> throw new UnsupportedOperationException(method.getName());
            });
        providers.set(registry, Map.of(McorePackage.Literals.TYPE_ITEM, Map.of(Version.LATEST, provider)));

        var analysisType = Class.forName("tormozit.BslLiteralValues$Analysis");
        var constructor = analysisType.getDeclaredConstructor(XtextResource.class, boolean.class,
            boolean.class, String.class, int.class);
        constructor.setAccessible(true);
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/Fixtures/Module.bsl"));
        var analysis = constructor.newInstance(resource, false, true, "", 0);
        var platformNames = analysisType.getDeclaredMethod("platformPropertyNames", Type.class);
        platformNames.setAccessible(true);
        var columns = analysisType.getDeclaredMethod("columnProperties", List.class);
        columns.setAccessible(true);
        var copyContext = Class.forName("tormozit.BslDocCommentTypeMerge").getDeclaredMethod("copyWithRefContext",
            Type.class, Environments.class, boolean.class);
        copyContext.setAccessible(true);
        var keys = analysisType.getDeclaredMethod("structureKeyNames", List.class);
        keys.setAccessible(true);
        var failures = new ArrayList<String>();
        for (int i = 0; i < subjects.size(); i++)
        {
            Type subject = subjects.get(i);
            String expected = expectedNames.get(i);
            Set<?> reserved = (Set<?>)platformNames.invoke(analysis, subject);
            if (reserved.contains(expected.toLowerCase(java.util.Locale.ROOT)) || !reserved.contains("родитель"))
                failures.add(subject.getName() + " reserves template name or loses standard property: " + reserved);
            if (i < 2)
            {
                List<?> actual = (List<?>)columns.invoke(analysis, List.of(subject));
                if (!actual.equals(List.of(subject.getContextDef().getProperties().get(1))))
                    failures.add(subject.getName() + " loses declared column " + expected);
                var templateCopy = org.eclipse.emf.ecore.util.EcoreUtil.copy(
                    platforms.get(subject.getName()).getContextDef().getProperties().get(0));
                subject.getContextDef().getProperties().add(templateCopy);
                tormozit.BslQueryResultTypes.stripColumnNameTemplate(subject);
                if (subject.getContextDef().getProperties().contains(templateCopy))
                    failures.add(subject.getName() + " keeps the copied column template");
                if (subject.getContextDef().getProperties().stream().noneMatch(p -> expected.equals(p.getName())))
                    failures.add(subject.getName() + " strips declared column " + expected);
            }
            else if (i == 2)
            {
                if (!((List<?>)keys.invoke(analysis, List.of(subject))).contains(expected))
                    failures.add("Structure loses declared key " + expected);
                Type copied = (Type)copyContext.invoke(null, subject, Environments.ALL, true);
                if (copied.getContextDef().allProperties().stream().noneMatch(p -> expected.equals(p.getName())))
                    failures.add("Structure copy loses declared key " + expected);
            }
        }
        failures.forEach(System.out::println);
        if (!failures.isEmpty())
            throw new AssertionError("Platform template collisions: " + failures.size());
        System.out.println("OK: declared names preserved across five collection types; static names still excluded.");
    }

    private static void verifyNativeFormNameLookup() throws Exception
    {
        String source = """
            Процедура Формы()
                ОткрытьФорму("Справочник.Контрагенты.Форма.Выбор");
                OpenForm("Catalog.Контрагенты.Form.Выбор");
                ПолучитьФорму("ОбщаяФорма.Настройки");
                ОткрытьФорму("Справочник.Контрагенты.Форма.Удаленная");
            КонецПроцедуры
            """;
        var parsed = parser().parse(new StringReader(source));
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/FormLiteral/Module.bsl"));
        resource.setParseResult(parsed);
        resource.getContents().add(parsed.getRootASTElement());
        var provider = (com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension)
            Class.forName("com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.StringLiteralProposalProviderGetOrOpenForm")
                .getConstructor().newInstance();
        var form = type("Form");
        var formData = Map.of("renameObjectUri", "platform:/resource/FormLiteral/Form",
            "parentRenameObjectUri", "platform:/resource/FormLiteral/Catalog");
        var scope = new SimpleScope(List.of(
            EObjectDescription.create(QualifiedName.create("справочник", "контрагенты", "форма", "выбор"), form, formData),
            EObjectDescription.create(QualifiedName.create("catalog", "контрагенты", "form", "выбор"), form, formData),
            EObjectDescription.create(QualifiedName.create("общаяформа", "настройки"), form, formData)));
        int checked = 0;
        for (var nodes = parsed.getRootASTElement().eAllContents(); nodes.hasNext();)
        {
            if (!(nodes.next() instanceof Invocation call) || call.getParams().isEmpty()
                || !(call.getParams().get(0) instanceof StringLiteral literal))
                continue;
            String name = NodeModelUtils.getNode(literal).getText().strip().replace("\"", "");
            var context = Tuples.<EObject, List<com._1c.g5.v8.dt.bsl.model.Expression>, Integer>create(
                call, call.getParams(), 0);
            boolean accepted = provider.isCorrectValue(name, context, (target, reference) -> scope, null);
            boolean expected = !name.endsWith("Удаленная");
            if (accepted != expected)
                throw new AssertionError("Точный поиск формы «" + name + "» вернул " + accepted);
            checked++;
        }
        if (checked != 4)
            throw new AssertionError("Ожидались четыре вызова открытия формы.");
        System.out.println("Точный поиск EDT проверен для русских и английских имён и отсутствующей формы.");
    }

    private static void verifyFormNameCache() throws Exception
    {
        var catalogType = Class.forName("tormozit.BslTypeCatalog");
        var contextual = catalogType.getDeclaredMethod("contextualFormName", String.class);
        contextual.setAccessible(true);
        var contextualPrefix = catalogType.getDeclaredMethod("contextualFormPath", String.class);
        contextualPrefix.setAccessible(true);
        for (String name : List.of("ВнешняяОбработка.Загрузка.Форма.Основная", "ВНЕШНИЙОТЧЕТ.Итоги.Форма.Основная",
            "ExternalDataProcessor.Load.Form.Main", "ExternalReport.Totals.Form.Main"))
            if (!Boolean.TRUE.equals(contextual.invoke(null, name)))
                throw new AssertionError("Для внешней формы нужен штатный провайдер: " + name);
        if (!Boolean.TRUE.equals(contextualPrefix.invoke(null, "\"ВнешняяОбработка."))
            || !Boolean.TRUE.equals(contextualPrefix.invoke(null, "ExternalReport.Totals.Form.Main"))
            || Boolean.TRUE.equals(contextualPrefix.invoke(null, "ExternalReport"))
            || Boolean.TRUE.equals(contextualPrefix.invoke(null, "ВнешняяОбработка"))
            || Boolean.TRUE.equals(contextualPrefix.invoke(null, "Обработка.ВнешняяОбработка.Форма.")))
            throw new AssertionError("Неверно выбран провайдер по префиксу формы.");
        var addPrefixes = catalogType.getDeclaredMethod("withExternalFormPrefixes", List.class, boolean.class);
        addPrefixes.setAccessible(true);
        var initialProposals = List.of(formProposal("ФормаПоиска"));
        var russianPrefixes = (List<?>)addPrefixes.invoke(null, initialProposals, true);
        var englishPrefixes = (List<?>)addPrefixes.invoke(null, List.of(), false);
        if (russianPrefixes.size() != 3 || !russianPrefixes.get(0).equals(initialProposals.get(0))
            || !"\"ВнешняяОбработка.".equals(((org.eclipse.xtext.util.Triple<?, ?, ?>)russianPrefixes.get(1)).getFirst())
            || !"\"ВнешнийОтчет.".equals(((org.eclipse.xtext.util.Triple<?, ?, ?>)russianPrefixes.get(2)).getFirst())
            || !"\"ExternalDataProcessor.".equals(((org.eclipse.xtext.util.Triple<?, ?, ?>)englishPrefixes.get(0)).getFirst())
            || !"\"ExternalReport.".equals(((org.eclipse.xtext.util.Triple<?, ?, ?>)englishPrefixes.get(1)).getFirst()))
            throw new AssertionError("Корневой список должен содержать префиксы внешних объектов и исходные формы.");

        var qualification = BslLiteralValues.class.getDeclaredMethod("qualifiedFormNameLanguage", String.class);
        qualification.setAccessible(true);
        if (qualification.invoke(null, "Справочник.Контрагенты.Форма.Выбор") != ScriptVariant.RUSSIAN
            || qualification.invoke(null, "Catalog.Форма.Form.Choice") != ScriptVariant.ENGLISH
            || qualification.invoke(null, "CommonForm.Options") != ScriptVariant.ENGLISH)
            throw new AssertionError("Неверно выбран язык полного имени формы.");
        for (String name : List.of("Выбор", "Справочник.Контрагенты.ФормаОбъекта", "CommonForm.Options,Other"))
            if (qualification.invoke(null, name) != null)
                throw new AssertionError("Ожидался штатный путь для имени: " + name);

        var catalogLanguage = BslLiteralValues.class.getDeclaredMethod("formCatalogLanguage", String.class);
        catalogLanguage.setAccessible(true);
        if (catalogLanguage.invoke(null, "Справочник.Контрагенты.ФормаОбъекта") != ScriptVariant.RUSSIAN
            || catalogLanguage.invoke(null, "Catalog.Контрагенты.ObjectForm") != ScriptVariant.ENGLISH)
            throw new AssertionError("Неверно выбран язык имени формы по роли.");

        var projectClass = Class.forName("tormozit.BslTypeCatalog$ProjectCatalog");
        var constructor = projectClass.getDeclaredConstructor(String.class);
        constructor.setAccessible(true);
        Object project = constructor.newInstance("FormLiteral");
        Object otherProject = constructor.newInstance("OtherFormLiteral");
        var stateField = projectClass.getDeclaredField("state");
        stateField.setAccessible(true);
        var invalidate = projectClass.getDeclaredMethod("invalidate", String.class);
        invalidate.setAccessible(true);
        Object state = stateField.get(project);
        var lookup = state.getClass().getDeclaredMethod("formCatalog", Supplier.class, ScriptVariant.class);
        lookup.setAccessible(true);

        int[] builds = {0};
        Supplier<?> russianProposals = () ->
        {
            builds[0]++;
            return List.of(formProposal("Справочник.Контрагенты.Форма.Выбор"), formProposal("ОбщаяФорма.Настройки"),
                formProposal("Справочник.Контрагенты.ФормаОбъекта"), formProposal("ВнешнийОтчет.Итоги.Форма.Основная"));
        };
        var englishProposals = new ArrayList<>(List.of(formProposal("Catalog.Контрагенты.Form.Choice"),
            formProposal("CommonForm.Настройки"), formProposal("Catalog.Контрагенты.ObjectForm")));
        Supplier<?> englishSource = () ->
        {
            builds[0]++;
            var supplied = new ArrayList<>(englishProposals);
            supplied.add(formProposal("ExternalDataProcessor.Load.Form.Main"));
            return supplied;
        };
        Supplier<?> unexpected = () -> { throw new AssertionError("Каталог повторно вызвал провайдер EDT."); };
        Object initial = lookup.invoke(state, russianProposals, ScriptVariant.RUSSIAN);
        var catalog = initial.getClass().getDeclaredMethod("catalog");
        catalog.setAccessible(true);
        var built = initial.getClass().getDeclaredMethod("built");
        built.setAccessible(true);
        Object russian = catalog.invoke(initial);
        var contains = russian.getClass().getDeclaredMethod("contains", String.class);
        contains.setAccessible(true);
        if (!Boolean.TRUE.equals(built.invoke(initial))
            || catalog.invoke(lookup.invoke(state, unexpected, ScriptVariant.RUSSIAN)) != russian
            || !Boolean.TRUE.equals(contains.invoke(russian, "Справочник.Контрагенты.Форма.Выбор"))
            || !Boolean.TRUE.equals(contains.invoke(russian, "Справочник.Контрагенты.ФормаОбъекта"))
            || Boolean.TRUE.equals(contains.invoke(russian, "ВнешнийОтчет.Итоги.Форма.Основная"))
            || Boolean.TRUE.equals(contains.invoke(russian, "CommonForm.Настройки")))
            throw new AssertionError("Неверное или повторное заполнение русского каталога.");

        Object englishAccess = lookup.invoke(state, englishSource, ScriptVariant.ENGLISH);
        Object english = catalog.invoke(englishAccess);
        var proposals = english.getClass().getDeclaredMethod("proposals");
        proposals.setAccessible(true);
        var forPrefix = english.getClass().getDeclaredMethod("forPrefix", String.class);
        forPrefix.setAccessible(true);
        if (!Boolean.TRUE.equals(built.invoke(englishAccess))
            || catalog.invoke(lookup.invoke(state, unexpected, ScriptVariant.ENGLISH)) != english
            || !englishProposals.equals(proposals.invoke(english))
            || !Boolean.TRUE.equals(contains.invoke(english, "Catalog.Контрагенты.Form.choice"))
            || !Boolean.TRUE.equals(contains.invoke(english, "Catalog.Контрагенты.ObjectForm"))
            || Boolean.TRUE.equals(contains.invoke(english, "Catalog.Контрагенты.Form.Удаленная"))
            || !List.of(englishProposals.get(0), englishProposals.get(2)).equals(forPrefix.invoke(english, "Catalog.Контрагенты."))
            || !List.of(englishProposals.get(0)).equals(forPrefix.invoke(english, "Catalog.Контрагенты.Form."))
            || builds[0] != 2)
            throw new AssertionError("Английские предложения провайдера не сохранены целиком.");

        var empty = (Supplier<?>)() -> List.of();
        Object isolated = catalog.invoke(lookup.invoke(stateField.get(otherProject), empty, ScriptVariant.ENGLISH));
        if (Boolean.TRUE.equals(contains.invoke(isolated, "CommonForm.Настройки"))
            || isolated != catalog.invoke(lookup.invoke(stateField.get(otherProject), unexpected, ScriptVariant.ENGLISH)))
            throw new AssertionError("Предложения разных проектов пересеклись или пустой каталог перестроился.");

        englishProposals.set(1, formProposal("CommonForm.НовыеНастройки"));
        invalidate.invoke(project, "fixture");
        Object current = stateField.get(project);
        Object renamedAccess = lookup.invoke(current, englishSource, ScriptVariant.ENGLISH);
        Object renamed = catalog.invoke(renamedAccess);
        if (!Boolean.TRUE.equals(contains.invoke(renamed, "CommonForm.НовыеНастройки"))
            || !Boolean.TRUE.equals(built.invoke(renamedAccess))
            || Boolean.TRUE.equals(contains.invoke(renamed, "CommonForm.Настройки")) || builds[0] != 3)
            throw new AssertionError("Каталог не перестроился после смены поколения проекта.");
        System.out.println("Каталог сохраняет весь список провайдера один раз на язык проекта и сбрасывается при изменении модели.");
    }

    private static org.eclipse.xtext.util.Triple<String, String,
        com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProvider.IBslStringLiteralProposalImageProvider>
        formProposal(String name)
    {
        return Tuples.create("\"" + name, name,
            com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProvider
                .IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER);
    }

    @SuppressWarnings("unchecked")
    private static void verifyExternalFormParameter() throws Exception
    {
        String source = """
            Процедура Формы()
                ПолучитьФорму("ВнешняяОбработка.Загрузка.Форма.Основная");
                ОткрытьФорму("ОбщаяФорма.Настройки", "ВнешнийОтчет.Итоги.Форма.Основная");
                ПередатьСтроку("ВнешняяОбработка.Загрузка.Форма.Основная");
            КонецПроцедуры
            """;
        var parsed = parser().parse(new StringReader(source));
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/FormLiteral/External.bsl"));
        resource.setParseResult(parsed);
        resource.getContents().add(parsed.getRootASTElement());
        var provider = Class.forName(
            "com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.StringLiteralProposalProviderGetOrOpenForm")
            .getConstructor().newInstance();
        var pass = new BslLiteralValues.Pass();
        var servicesClass = Class.forName("tormozit.BslLiteralValues$StockServices");
        var servicesConstructor = servicesClass.getDeclaredConstructor(List.class, IScopeProvider.class,
            IIndexSlicePredicateService.class);
        servicesConstructor.setAccessible(true);
        IScopeProvider noEnumeration = (target, reference) ->
        {
            throw new AssertionError("Проверка внешнего имени формы перечислила предложения EDT.");
        };
        var stockServices = BslLiteralValues.Pass.class.getDeclaredField("stockServices");
        stockServices.setAccessible(true);
        ((Map<XtextResource, Object>)stockServices.get(pass)).put(resource,
            servicesConstructor.newInstance(List.of(provider), noEnumeration, null));
        var analysisClass = Class.forName("tormozit.BslLiteralValues$Analysis");
        var analysisConstructor = analysisClass.getDeclaredConstructor(XtextResource.class, boolean.class,
            boolean.class, String.class, int.class, BslLiteralValues.Pass.class);
        analysisConstructor.setAccessible(true);
        var validation = analysisClass.getDeclaredField("validation");
        validation.setAccessible(true);
        var confirmed = analysisClass.getDeclaredField("confirmedFormName");
        confirmed.setAccessible(true);
        var proposals = analysisClass.getDeclaredMethod("computeStockProposals", Triple.class, String.class, boolean.class);
        proposals.setAccessible(true);
        int checked = 0;
        for (var nodes = parsed.getRootASTElement().eAllContents(); nodes.hasNext();)
        {
            if (!(nodes.next() instanceof Invocation call)
                || !(call.getMethodAccess() instanceof StaticFeatureAccess access))
                continue;
            var platform = McoreFactory.eINSTANCE.createMethod();
            platform.setName(access.getName());
            UnknownLiteralBenchmark.bind(access, platform);
            int position = "ОткрытьФорму".equals(access.getName()) ? 1 : 0;
            Object analysis = analysisConstructor.newInstance(resource, false, true, "", 0, pass);
            validation.setBoolean(analysis, true);
            var context = Tuples.<EObject, List<com._1c.g5.v8.dt.bsl.model.Expression>, Integer>create(
                call, call.getParams(), position);
            proposals.invoke(analysis, context, "", false);
            if (confirmed.getBoolean(analysis) != "ПолучитьФорму".equals(access.getName()))
                throw new AssertionError("Исключение применилось к неверному параметру: " + access.getName());
            checked++;
        }
        if (checked != 3)
            throw new AssertionError("Ожидались три вызова проверки.");
    }

    private static void verifyFormParameterReadsThroughCalls() throws Exception
    {
        String source = """
            Процедура ПриСозданииНаСервере(Отказ, СтандартнаяОбработка)
                Подготовить(Параметры);
                Подготовить(Новый Структура);
                Прочитать(Новый Структура, "ЧужойКлюч", Неопределено);
            КонецПроцедуры

            Процедура Подготовить(ПереданныеПараметры)
                Прочитать(ПереданныеПараметры, "УведомитьОДоставке", НеизвестныйРеквизит());
                Прочитать(ПереданныеПараметры, "Получено", "ОтправленоПолучено");
                Заголовки = ПереданныеПараметры.ЗаголовкиИнтернета;
            КонецПроцедуры

            Процедура Прочитать(Коллекция, ИмяПараметра, ИмяРеквизита)
                Если Коллекция.Свойство(ИмяПараметра) Тогда
                    ЗначениеПараметра = Коллекция[ИмяПараметра];
                КонецЕсли;
                ЗначениеПоИндексу = Коллекция["ТолькоИндекс"];
            КонецПроцедуры
            """;
        var parsed = parser().parse(new StringReader(source));
        var resource = new XtextResource(URI.createURI("platform:/resource/FormLiteral/FormModule.bsl"));
        resource.setParseResult(parsed);
        var module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        var analysisClass = Class.forName("tormozit.BslLiteralValues$Analysis");
        var constructor = analysisClass.getDeclaredConstructor(XtextResource.class, boolean.class, boolean.class,
            String.class, int.class, BslLiteralValues.Pass.class);
        constructor.setAccessible(true);
        Object analysis = constructor.newInstance(resource, false, true, "", 0, new BslLiteralValues.Pass());
        var targetKey = analysisClass.getDeclaredField("formParameterKey");
        targetKey.setAccessible(true);
        targetKey.set(analysis, "УведомитьОДоставке");
        var targets = analysisClass.getDeclaredField("formParameterTargets");
        targets.setAccessible(true);
        targets.set(analysis, new java.util.LinkedHashMap<String, EObject>());
        var collect = analysisClass.getDeclaredMethod("collectFormParameterReads", Module.class,
            com._1c.g5.v8.dt.mcore.ContextDef.class, String.class);
        collect.setAccessible(true);
        String formName = "ОбщаяФорма.НастройкиПисьма";
        if (!(boolean)collect.invoke(analysis, module, null, formName))
            throw new AssertionError("Посторонний аргумент повлиял на полноту списка параметров формы.");
        var values = analysisClass.getDeclaredField("values");
        values.setAccessible(true);
        Set<?> names = ((Map<?, ?>)values.get(analysis)).keySet();
        if (!names.equals(Set.of("уведомитьодоставке", "получено", "заголовкиинтернета", "толькоиндекс")))
            throw new AssertionError("Неверные параметры формы: " + names);
        Object target = ((Map<?, ?>)targets.get(analysis)).get(formName);
        if (!(target instanceof StringLiteral literal) || !(literal.eContainer() instanceof Invocation call)
            || call.getParams().get(1) != literal)
            throw new AssertionError("Переход должен вести к фактическому аргументу с именем параметра.");

        var export = analysisClass.getDeclaredMethod("formParameterExport", Module.class, String.class);
        export.setAccessible(true);
        Object firstExport = export.invoke(analysis, module, formName);
        Object secondAnalysis = constructor.newInstance(resource, false, true, "", 0, new BslLiteralValues.Pass());
        if (firstExport != export.invoke(secondAnalysis, module, formName))
            throw new AssertionError("Два запроса к одному разбору должны использовать один экспорт.");
        var updated = parser().parse(new StringReader(source.replace("УведомитьОДоставке", "НовыйКлюч")));
        var updatedModule = (Module)updated.getRootASTElement();
        resource.getContents().set(0, updatedModule);
        resource.setParseResult(updated);
        Object updatedAnalysis = constructor.newInstance(resource, false, true, "", 0, new BslLiteralValues.Pass());
        if (firstExport == export.invoke(updatedAnalysis, updatedModule, formName))
            throw new AssertionError("После правки модуля формы нужен новый экспорт.");
        collect.invoke(updatedAnalysis, updatedModule, null, formName);
        Set<?> updatedNames = ((Map<?, ?>)values.get(updatedAnalysis)).keySet();
        if (!updatedNames.contains("новыйключ") || updatedNames.contains("уведомитьодоставке"))
            throw new AssertionError("Ключи формы остались от предыдущей версии: " + updatedNames);
    }

    private static void verifyTemporaryParseTypeCache() throws Exception
    {
        var parsed = parser().parse(new StringReader("Процедура ПроверитьСнимок()\nКонецПроцедуры"));
        var module = (Module)parsed.getRootASTElement();
        var procedure = module.allMethods().get(0);
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/TypeCacheLifecycle/Module.bsl"));
        resource.setParseResult(parsed);
        resource.getContents().add(module);

        var cacheClass = Class.forName("tormozit.BslSourceModelCache");
        var constructor = cacheClass.getDeclaredConstructor(boolean.class, boolean.class);
        constructor.setAccessible(true);
        Object cache = constructor.newInstance(false, true);
        var getOrCreate = cacheClass.getDeclaredMethod("getOrCreate", Object.class, Resource.class, Supplier.class);
        getOrCreate.setAccessible(true);
        Supplier<Object> newSnapshot = Object::new;
        Object key = new Object();
        Object snapshot = getOrCreate.invoke(cache, key, resource, newSnapshot);

        var tree = Class.forName("tormozit.BslStructureInsertCommentTypes$ComfortTreeTypeSystem");
        var install = tree.getDeclaredMethod("installTemporaryPartialParse", Module.class, Method.class);
        install.setAccessible(true);
        var restore = (Runnable)install.invoke(null, module, procedure);
        if (restore == null)
            throw new AssertionError("Временная оболочка не установлена.");
        IParseResult wrapper;
        try
        {
            wrapper = resource.getParseResult();
            if (wrapper == parsed || getOrCreate.invoke(cache, key, resource, newSnapshot) != snapshot)
                throw new AssertionError("Временная оболочка сменила снимок кэша типов.");
        }
        finally
        {
            restore.run();
        }
        if (resource.getParseResult() != parsed || getOrCreate.invoke(cache, key, resource, newSnapshot) != snapshot)
            throw new AssertionError("Возврат исходного разбора сменил снимок кэша типов.");

        // Штатный частичный разбор может оставить тот же корень. Оболочка того же класса
        // должна инвалидировать кэш, если её установил сам парсер.
        var reparse = (IParseResult)wrapper.getClass().getConstructor(IParseResult.class, Method.class)
            .newInstance(parsed, procedure);
        var restoreAfterReparse = (Runnable)install.invoke(null, module, procedure);
        if (restoreAfterReparse == null)
            throw new AssertionError("Повторная временная оболочка не установлена.");
        Object reparsedSnapshot;
        try
        {
            resource.setParseResult(reparse);
            reparsedSnapshot = getOrCreate.invoke(cache, key, resource, newSnapshot);
            if (resource.getContents().get(0) != module || reparse.getRootASTElement() != module
                || reparsedSnapshot == snapshot)
                throw new AssertionError("Штатный частичный разбор с прежним корнем должен сменить снимок.");
        }
        finally
        {
            restoreAfterReparse.run();
        }
        if (resource.getParseResult() != reparse
            || getOrCreate.invoke(cache, key, resource, newSnapshot) != reparsedSnapshot)
            throw new AssertionError("Завершение временного расчёта затёрло результат штатного разбора.");
    }

    private static void verifyWithoutNestedCacheKey() throws Exception
    {
        var query = Class.forName("tormozit.BslStructureInsertCommentTypes$TypeQuery");
        var mode = query.getDeclaredConstructor(EObject.class, Environments.class, int.class, boolean.class);
        var full = query.getDeclaredConstructor(EObject.class, Environments.class);
        mode.setAccessible(true);
        full.setAccessible(true);
        EObject expression = com._1c.g5.v8.dt.bsl.model.BslFactory.eINSTANCE.createInvocation();
        var fullQuery = full.newInstance(expression, Environments.ALL);
        var lightQuery = mode.newInstance(expression, Environments.ALL, -1, true);
        var results = Map.of(fullQuery, "Структура с полями", lightQuery, "Структура");
        if (!"Структура с полями".equals(results.get(mode.newInstance(expression, Environments.ALL, -1, false)))
            || !"Структура".equals(results.get(mode.newInstance(expression, Environments.ALL, -1, true))))
            throw new AssertionError("Лёгкий результат вытеснил полный из кэша типов.");
    }

    private static void verifyWithoutNestedReceiver() throws Exception
    {
        var resource = parseLiteralFixture("""
            Процедура Проверить()
                Значение1 = Источник().Поле;
                Значение2 = Источник()["Поле"];
            КонецПроцедуры
            """, "WithoutNestedReceiver");
        var module = (Module)resource.getContents().get(0);
        List<com._1c.g5.v8.dt.bsl.model.Expression> accesses = new ArrayList<>();
        Map<EObject, List<Boolean>> observed = new java.util.IdentityHashMap<>();
        for (var all = module.eAllContents(); all.hasNext();)
        {
            EObject object = all.next();
            if (object instanceof com._1c.g5.v8.dt.bsl.model.SimpleStatement stmt)
                accesses.add(stmt.getRight());
        }
        var structure = type("Structure");
        var field = McoreFactory.eINSTANCE.createProperty();
        field.setName("Поле");
        field.setTypeContainer(McoreFactory.eINSTANCE.createTypeContainerRef());
        Type string = type("String");
        field.getTypes().add(string);
        structure.getContextDef().getProperties().add(field);

        var calculator = Class.forName("tormozit.BslStructureInsertCommentTypes");
        var active = calculator.getDeclaredField("INTERACTIVE_TYPES");
        active.setAccessible(true);
        var mode = Class.forName(calculator.getName() + "$InteractiveTypes").getDeclaredField("withoutNested");
        mode.setAccessible(true);
        var types = new TypesComputer()
        {
            @Override
            public List<TypeItem> computeTypes(EObject object, Environments environments)
            {
                try
                {
                    Object engine = ((ThreadLocal<?>)active.get(null)).get();
                    observed.computeIfAbsent(object, ignored -> new ArrayList<>()).add(mode.getBoolean(engine));
                }
                catch (ReflectiveOperationException error)
                {
                    throw new AssertionError(error);
                }
                return object instanceof Invocation ? List.of(structure) : List.of();
            }
        };
        resource.setResourceServiceProvider((IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] {IResourceServiceProvider.class},
            (proxy, method, args) -> method.getName().equals("get") && args[0] == TypesComputer.class ? types : null));

        if (accesses.size() != 2 || !(accesses.get(0) instanceof DynamicFeatureAccess member)
            || !(accesses.get(1) instanceof com._1c.g5.v8.dt.bsl.model.IndexAccess index))
            throw new AssertionError("Тестовый BSL должен содержать обращение через точку и строковый индекс.");
        var owners = List.of(member.getSource(), index.getSource());
        BooleanSupplier canceled = () -> false;
        for (int i = 0; i < accesses.size(); i++)
        {
            var access = accesses.get(i);
            var light = tormozit.BslStructureInsertCommentTypes.expressionTypes(access, Environments.ALL, canceled, true);
            var cached = tormozit.BslStructureInsertCommentTypes.expressionTypes(access, Environments.ALL, canceled, true);
            if (!light.contains(string) || !cached.equals(light) || !List.of(false).equals(observed.get(owners.get(i)))
                || !List.of(true).equals(observed.get(access)))
                throw new AssertionError("Лёгкое обращение должно один раз рассчитать полный тип получателя и найти поле.");
            var full = tormozit.BslStructureInsertCommentTypes.expressionTypes(access, Environments.ALL, canceled);
            if (!full.contains(string) || !List.of(true, false).equals(observed.get(access)))
                throw new AssertionError("Лёгкий результат обращения занял место полного в кэше.");
        }
    }

    private static void verifyBslModuleVersion() throws Exception
    {
        var type = Class.forName("tormozit.BslModuleVersion");
        var synchronizedFile = type.getDeclaredMethod("synchronizedFile", org.eclipse.core.resources.IFile.class);
        var editorOrFile = type.getDeclaredMethod("editorOrFile", org.eclipse.core.resources.IFile.class,
            org.eclipse.jface.text.IDocument.class);
        var remember = type.getDeclaredMethod("rememberDiskLoad", XtextResource.class,
            org.eclipse.core.resources.IFile.class, String.class);
        var ofModel = type.getDeclaredMethod("ofModel", XtextResource.class);
        var matchesEditor = type.getDeclaredMethod("matchesEditorFile", org.eclipse.jface.text.IDocument.class,
            org.eclipse.core.resources.IFile.class, URI.class, String.class);
        for (var method : List.of(synchronizedFile, editorOrFile, remember, ofModel, matchesEditor))
            method.setAccessible(true);

        var workspaceFile = (org.eclipse.core.resources.IFile)Proxy.newProxyInstance(
            org.eclipse.core.resources.IFile.class.getClassLoader(), new Class<?>[] {org.eclipse.core.resources.IFile.class},
            (proxy, method, args) -> switch (method.getName())
            {
                case "isAccessible", "isSynchronized" -> true;
                case "getModificationStamp" -> 17L;
                case "getLocalTimeStamp" -> 23L;
                case "getContents" -> new java.io.ByteArrayInputStream("Один\r\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                case "getCharset" -> "UTF-8";
                default -> throw new UnsupportedOperationException(method.getName());
            });
        String fileVersion = (String)synchronizedFile.invoke(null, workspaceFile);
        if (!"f17:23".equals(fileVersion) || !fileVersion.equals(editorOrFile.invoke(null, workspaceFile, null)))
            throw new AssertionError("Модель и файловый индекс используют разные версии файла.");
        var editor = new Document("Один\n");
        URI editorUri = URI.createURI("platform:/resource/LiteralFileIndex/Editor.bsl");
        if (!(boolean)matchesEditor.invoke(null, editor, workspaceFile, editorUri, fileVersion))
            throw new AssertionError("Текст открытого чистого редактора не сопоставился с файлом.");
        Object beforeEdit = editorOrFile.invoke(null, workspaceFile, editor);
        editor.set("Два");
        Object afterEdit = editorOrFile.invoke(null, workspaceFile, editor);
        if ((boolean)matchesEditor.invoke(null, editor, workspaceFile, editorUri, fileVersion))
            throw new AssertionError("Несохранённая правка ошибочно получила версию файла.");
        if (beforeEdit.equals(afterEdit) || fileVersion.equals(afterEdit))
            throw new AssertionError("Версия несохранённого документа совпала с прежней или с версией файла.");
        var resource = parseLiteralFixture("Процедура СтарыйМетод()\nКонецПроцедуры", "Versioned");
        resource.setTimeStamp(23L);
        remember.invoke(null, resource, workspaceFile, fileVersion);
        if (!fileVersion.equals(ofModel.invoke(null, resource)))
            throw new AssertionError("Загруженная модель потеряла готовую версию файла.");
        resource.setParseResult(parser().parse(new StringReader("Процедура НовыйМетод()\nКонецПроцедуры")));
        Object modelVersion = ofModel.invoke(null, resource);
        if (fileVersion.equals(modelVersion) || !modelVersion.equals(ofModel.invoke(null, resource)))
            throw new AssertionError("Версия AST устарела либо меняется без правки.");
    }

    private static void verifyExportedLiteralFileIndex(Path output) throws Exception
    {
        URI caller = URI.createURI("platform:/resource/LiteralFileIndex/Caller.bsl");
        URI callee = URI.createURI("platform:/resource/LiteralFileIndex/Callee.bsl");
        URI independent = URI.createURI("platform:/resource/LiteralFileIndex/Independent.bsl");
        URI unrelated = URI.createURI("platform:/resource/LiteralFileIndex/Unrelated.bsl");
        var index = Class.forName("tormozit.BslLiteralValues$ExportLiteralFlags");
        var key = index.getDeclaredMethod("key", URI.class, String.class);
        key.setAccessible(true);
        Object dependent = key.invoke(null, caller.appendFragment("method"), "СОбходом");
        Object standalone = key.invoke(null, independent.appendFragment("method"), "Самостоятельный");
        var saved = Class.forName(index.getName() + "$SavedMethod").getDeclaredConstructor(byte[].class, Map.class);
        saved.setAccessible(true);
        var signature = Class.forName("tormozit.BslMethodParameterTypes$IndexedSignature")
            .getDeclaredConstructor(int.class, int.class, boolean.class, String.class, Map.class, List.class);
        signature.setAccessible(true);
        var savedSignature = Class.forName(index.getName() + "$SavedSignature")
            .getDeclaredConstructor(Map.class, signature.getDeclaringClass());
        savedSignature.setAccessible(true);
        var signatureTypes = savedSignature.getDeclaringClass().getDeclaredMethod("types");
        signatureTypes.setAccessible(true);
        var write = index.getDeclaredMethod("writeFile", Path.class, Map.class, Map.class,
            java.util.function.Function.class, BooleanSupplier.class);
        write.setAccessible(true);
        var read = index.getDeclaredMethod("readFile", Path.class, java.util.function.Function.class);
        read.setAccessible(true);
        var contents = Class.forName(index.getName() + "$FileContents").getDeclaredMethod("methods");
        contents.setAccessible(true);
        var indexedTypes = contents.getDeclaringClass().getDeclaredMethod("signatures");
        indexedTypes.setAccessible(true);
        Map<URI, Path> sources = Map.of(caller, output.resolve("Caller.bsl"), callee, output.resolve("Callee.bsl"),
            independent, output.resolve("Independent.bsl"), unrelated, output.resolve("Unrelated.bsl"));
        for (var entry : sources.entrySet())
            Files.writeString(entry.getValue(), "// " + entry.getKey().lastSegment() + " v1");
        java.util.function.Function<URI, String> stamp = module ->
        {
            try
            {
                return "f1:" + Files.getLastModifiedTime(sources.get(module)).toMillis();
            }
            catch (Exception failure)
            {
                throw new AssertionError(failure);
            }
        };
        Path file = output.resolve("module-export.bin");
        Path previous = output.resolve("literal-export-index.bin");
        var readLocation = index.getDeclaredMethod("readLocation", Path.class);
        readLocation.setAccessible(true);
        var indexEntries = Map.of(
            dependent, saved.newInstance(new byte[] {1, 2}, Map.of(caller, stamp.apply(caller), callee, stamp.apply(callee))),
            standalone, saved.newInstance(new byte[] {1}, Map.of(independent, stamp.apply(independent))));
        Object expectedSignature = signature.newInstance(1, 3, false, "test",
            Map.of(0, List.of("String", "Number"), 1, List.of()), List.of("Boolean"));
        var bsl = com._1c.g5.v8.dt.bsl.model.BslFactory.eINSTANCE;
        var method = bsl.createProcedure();
        method.setName("ПриЗаполненииОграниченияДоступа");
        var formal = bsl.createFormalParam();
        formal.setName("Ограничение");
        method.getFormalParams().add(formal);
        var declaration = com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils.parseTemplateComment(List.of(
            "// Параметры:",
            "//   Ограничение - см. УправлениеДоступомПереопределяемый.ПриЗаполненииОграниченияДоступа.Ограничение."),
            method, true);
        var parameter = declaration.getParametersSection().getParameterByName("Ограничение");
        if (parameter == null || parameter.getTypeSections().stream()
            .flatMap(section -> section.getTypeDefinitions().stream())
            .noneMatch(com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection.LinkContainsTypeDefinition.class::isInstance))
            throw new AssertionError("Парсер EDT потерял ссылку на объявление параметра.");
        Object linkedKey = key.invoke(null, caller.appendFragment("linked"), "ПоСсылке");
        Object linkedSignature = signature.newInstance(1, 1, false, "test",
            Map.of(0, List.of("Structure")), List.of());
        var signatureEntries = Map.of(
            dependent, savedSignature.newInstance(Map.of(caller, stamp.apply(caller)), expectedSignature),
            linkedKey, savedSignature.newInstance(Map.of(caller, stamp.apply(caller), callee, stamp.apply(callee)), linkedSignature));
        Files.deleteIfExists(file);
        write.invoke(null, previous, indexEntries, signatureEntries, stamp, (BooleanSupplier)() -> true);
        Path migrationSource = (Path)readLocation.invoke(null, file);
        if (!previous.equals(migrationSource))
            throw new AssertionError("Старое имя индекса не используется при переименовании.");
        Object previousContents = read.invoke(null, migrationSource, stamp);
        write.invoke(null, file, contents.invoke(previousContents), indexedTypes.invoke(previousContents),
            stamp, (BooleanSupplier)() -> true);
        if (!file.equals(readLocation.invoke(null, file)))
            throw new AssertionError("Новое имя индекса не имеет приоритета.");

        var signatures = (Map<?, ?>)indexedTypes.invoke(read.invoke(null, file, stamp));
        if (signatures.size() != 2 || !expectedSignature.equals(signatureTypes.invoke(signatures.get(dependent)))
            || !linkedSignature.equals(signatureTypes.invoke(signatures.get(linkedKey))))
            throw new AssertionError("Обычная или связанная сигнатура не восстановилась из файлового индекса.");
        var reread = (Map<?, ?>)contents.invoke(read.invoke(null, file, stamp));
        var flags = saved.getDeclaringClass().getDeclaredMethod("flags");
        flags.setAccessible(true);
        if (reread.size() != 2 || !java.util.Arrays.equals((byte[])flags.invoke(reread.get(dependent)), new byte[] {1, 2}))
            throw new AssertionError("Флаги не восстановились из файлового индекса.");
        Files.writeString(sources.get(unrelated), "// Unrelated.bsl v2");
        if (((Map<?, ?>)contents.invoke(read.invoke(null, file, stamp))).size() != 2)
            throw new AssertionError("Посторонняя правка сбросила сохранённые флаги.");
        var beforeEdit = Files.getLastModifiedTime(sources.get(callee));
        Files.writeString(sources.get(callee), "// Callee.bsl v2");
        Files.setLastModifiedTime(sources.get(callee), java.nio.file.attribute.FileTime.fromMillis(beforeEdit.toMillis() + 5_000));
        var afterDependencyEdit = (Map<?, ?>)contents.invoke(read.invoke(null, file, stamp));
        if (afterDependencyEdit.containsKey(dependent) || !afterDependencyEdit.containsKey(standalone))
            throw new AssertionError("Правка вложенного метода не сбросила только зависимую запись.");
        var signaturesAfterDependencyEdit = (Map<?, ?>)indexedTypes.invoke(read.invoke(null, file, stamp));
        if (!signaturesAfterDependencyEdit.containsKey(dependent) || signaturesAfterDependencyEdit.containsKey(linkedKey))
            throw new AssertionError("Правка объявления по ссылке должна сбросить только связанную сигнатуру.");

        var rewritten = output.resolve("module-export-after-dependency-edit.bin");
        write.invoke(null, rewritten, indexEntries, signatureEntries, stamp, (BooleanSupplier)() -> true);
        if (((Map<?, ?>)indexedTypes.invoke(read.invoke(null, rewritten, stamp))).containsKey(linkedKey))
            throw new AssertionError("Устаревшая связанная сигнатура снова записалась в индекс.");
        Files.writeString(sources.get(callee), "// Callee.bsl v1");
        Files.setLastModifiedTime(sources.get(callee), beforeEdit);
        var restored = (Map<?, ?>)contents.invoke(read.invoke(null, file, stamp));
        if (!restored.containsKey(dependent)
            || !((Map<?, ?>)indexedTypes.invoke(read.invoke(null, file, stamp))).containsKey(linkedKey))
            throw new AssertionError("Версия вложенного модуля не восстановилась.");
        var callerBeforeEdit = Files.getLastModifiedTime(sources.get(caller));
        Files.writeString(sources.get(caller), "// Caller.bsl v2");
        Files.setLastModifiedTime(sources.get(caller), java.nio.file.attribute.FileTime.fromMillis(callerBeforeEdit.toMillis() + 5_000));
        var afterSourceEdit = read.invoke(null, file, stamp);
        var typesAfterSourceEdit = (Map<?, ?>)indexedTypes.invoke(afterSourceEdit);
        if (((Map<?, ?>)contents.invoke(afterSourceEdit)).containsKey(dependent)
            || typesAfterSourceEdit.containsKey(dependent) || typesAfterSourceEdit.containsKey(linkedKey))
            throw new AssertionError("Правка самого модуля не сбросила флаги и типы.");
        System.out.println("EXPORT_LITERAL_FILE_INDEX_OK persisted=2 unrelatedRetained=2 dependencyRetained=1");
    }

    private static void verifyExportedLiteralSkip() throws Exception
    {
        String caller = """
            Процедура Проверка()
                Модуль.Игнорировать("СвободноеЗначение");
                Модуль.Проверить("ПервыйТекст", "НесуществующееПоле");
                Модуль.Проверить("ВторойТекст", "ВертикальноеПоложение");
            КонецПроцедуры
            """;
        String callee = """
            Процедура Игнорировать(Текст) Экспорт
                Копия = Текст;
            КонецПроцедуры

            Процедура Проверить(Текст, Имя) Экспорт
                Копия = Текст;
                Оформление.УстановитьЗначениеПараметра(Имя, Истина);
            КонецПроцедуры
            """;
        var callerResource = parseLiteralFixture(caller, "Caller");
        var calleeResource = parseLiteralFixture(callee, "Callee");
        var callerModule = (Module)callerResource.getContents().get(0);
        var calleeModule = (Module)calleeResource.getContents().get(0);
        Type appearance = type("DataCompositionAppearance");
        appearance.setNameRu("ОформлениеКомпоновкиДанных");
        var setParameter = UnknownLiteralBenchmark.nativeMethod(
            "SetParameterValue", "УстановитьЗначениеПараметра", "Параметр", "Значение");
        appearance.getContextDef().getMethods().add(setParameter);
        for (var nodes = calleeModule.eAllContents(); nodes.hasNext();)
            if (nodes.next() instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                UnknownLiteralBenchmark.bind(access, setParameter);

        var exports = new java.util.HashMap<String, EObject>();
        for (Method method : calleeModule.allMethods())
        {
            var exported = com._1c.g5.v8.dt.bsl.model.BslContextDefFactory.eINSTANCE.createBslContextDefMockMethod();
            exported.setName(method.getName());
            exported.setNameRu(method.getName());
            exported.setSourceUri(org.eclipse.emf.ecore.util.EcoreUtil.getURI(method));
            exported.setContext(calleeModule);
            exported.setEnvironments(Environments.ALL);
            exports.put(method.getName(), exported);
        }
        var inputs = new ArrayList<StringLiteral>();
        for (var nodes = callerModule.eAllContents(); nodes.hasNext();)
        {
            EObject node = nodes.next();
            if (node instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                UnknownLiteralBenchmark.bind(access, exports.get(access.getName()));
            else if (node instanceof StringLiteral literal)
                inputs.add(literal);
        }

        var invalidate = BslLiteralValues.class.getDeclaredMethod("invalidateExportLiteralFlags");
        invalidate.setAccessible(true);
        var invalidateSources = BslLiteralValues.class.getDeclaredMethod("invalidateExportLiteralFlags",
            Set.class, Set.class, String.class);
        invalidateSources.setAccessible(true);
        invalidate.invoke(null);
        try
        {
            var baseline = runExportedLiteralCheck(callerModule, callerResource, inputs, 0, 0, 5);
            if (!baseline.stream().map(BslLiteralValues.UnknownLiteralPart::value).toList().equals(List.of("НесуществующееПоле")))
                throw new AssertionError("Контрольный проход должен выдать замечание на имя поля. " + baseline);
            URI unrelated = URI.createURI("platform:/resource/OtherProject/src/Unrelated.bsl");
            invalidateSources.invoke(null, Set.of(unrelated), Set.of(), "test-unrelated-module");
            // Последний вызов обходит ограниченный аргумент первым, а свободный — уже при готовой цели вызова.
            var reordered = List.of(inputs.get(0), inputs.get(1), inputs.get(2), inputs.get(4), inputs.get(3));
            var optimized = runExportedLiteralCheck(callerModule, callerResource, reordered, 3, 2, 2);
            if (!baseline.equals(optimized))
                throw new AssertionError("Пропуск изменил замечания: " + baseline + " / " + optimized);
            invalidateSources.invoke(null, Set.of(calleeResource.getURI()), Set.of(), "test-dependent-module");
            var afterEdit = runExportedLiteralCheck(callerModule, callerResource, inputs, 0, 0, 5);
            if (!baseline.equals(afterEdit))
                throw new AssertionError("Инвалидация источника изменила замечания: " + baseline + " / " + afterEdit);
            System.out.println("EXPORT_LITERAL_SKIP_OK issues=" + optimized.size() + " parameterSkips=3 sourceSkips=2");
        }
        finally
        {
            invalidate.invoke(null);
            Global.stopTempLogFlusher();
        }
    }

    private static XtextResource parseLiteralFixture(String source, String name) throws Exception
    {
        var parsed = parser().parse(new StringReader(source));
        var resource = new XtextResource(URI.createURI("platform:/resource/ExportLiteralSkip/" + name + ".bsl"));
        resource.setParseResult(parsed);
        var module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        module.setEnvironments(Environments.ALL);
        module.allMethods().forEach(method -> method.setEnvironments(Environments.ALL));
        return resource;
    }

    private static List<BslLiteralValues.UnknownLiteralPart> runExportedLiteralCheck(Module module, XtextResource resource,
        List<StringLiteral> inputs, long parameterSkips, long sourceSkips, long scans) throws Exception
    {
        BooleanSupplier canceled = () -> false;
        try (var validation = BslLiteralValues.validationPass(module, canceled))
        {
            seedRussian(validation.pass(), resource);
            var issues = new ArrayList<BslLiteralValues.UnknownLiteralPart>();
            for (StringLiteral literal : inputs)
                issues.addAll(BslLiteralValues.unknownLiteralParts(literal, canceled, validation.pass()));
            var timings = BslLiteralValues.Pass.class.getDeclaredField("timings");
            timings.setAccessible(true);
            Object value = timings.get(validation.pass());
            var summary = value.getClass().getDeclaredMethod("forwardingSummary");
            summary.setAccessible(true);
            String counters = (String)summary.invoke(value);
            if (UnknownLiteralBenchmark.metric(counters, "exportedLiteralParameterSkips") != parameterSkips
                || UnknownLiteralBenchmark.metric(counters, "exportedLiteralSourceSkips") != sourceSkips
                || UnknownLiteralBenchmark.metric(counters, "parameters") != scans)
                throw new AssertionError("Неверные счётчики пропуска экспортного параметра. " + counters);
            validation.complete();
            return issues;
        }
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
        seedRussian(pass, resource);
        for (StringLiteral literal : literals)
            for (var part : BslLiteralValues.unknownLiteralParts(literal, () -> false, pass))
                issues.add(issue(part.value(), "unknown-literal", part.offset(), part.length()));
        return issues;
    }

    @SuppressWarnings("unchecked")
    private static void seedRussian(BslLiteralValues.Pass pass, XtextResource resource) throws Exception
    {
        var languages = BslLiteralValues.Pass.class.getDeclaredField("russian");
        languages.setAccessible(true);
        ((Map<XtextResource, Boolean>)languages.get(pass)).put(resource, true);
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

    private static void verifyPlatformUndefinedFromTreeSearch() throws Exception
    {
        var parsed = parser().parse(new StringReader("""
            Процедура Проверить()
                СтрокаДерева = Дерево.Строки.Найти("Ключ", "Имя", Истина);
                ЗаполнитьЗначенияСвойств(СтрокаДерева, Источник);
                СтрокаДерева.Синоним2 = ПолучитьСиноним(СтрокаДерева);
            КонецПроцедуры

            Функция ПолучитьСиноним(Строка)
                Возврат Строка.Синоним;
            КонецФункции

            Функция ПерезаписатьСтроку(Строка)
                Строка = Неопределено;
                Возврат "";
            КонецФункции
            """));
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/ColumnDiagnostics/TreeSearch.bsl"));
        resource.setParseResult(parsed);
        var module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        var method = module.allMethods().get(0);
        var rowVariable = BslFactory.eINSTANCE.createImplicitVariable();
        rowVariable.setName("СтрокаДерева");
        var statements = method.getStatements();
        var firstAssignment = (SimpleStatement)statements.get(0);
        ((StaticFeatureAccess)firstAssignment.getLeft()).setImplicitVariable(rowVariable);

        var row = type("ValueTreeRow");
        var synonym = McoreFactory.eINSTANCE.createProperty();
        synonym.setName("Синоним");
        synonym.setNameRu("Синоним");
        synonym.setReadable(true);
        synonym.setEnvironments(Environments.ALL);
        row.getContextDef().getProperties().add(synonym);
        var undefined = type("Undefined");
        var collection = type("ValueTreeRowCollection");
        var find = McoreFactory.eINSTANCE.createMethod();
        find.setName("Find");
        find.getRetValType().addAll(List.of(row, undefined));
        collection.getContextDef().getMethods().add(find);
        var fill = McoreFactory.eINSTANCE.createMethod();
        fill.setName("FillPropertyValues");
        fill.setCode(2304);
        var signature = McoreFactory.eINSTANCE.createParamSet();
        signature.setMinParams(2);
        signature.setMaxParams(4);
        var receiverParam = McoreFactory.eINSTANCE.createParameter();
        receiverParam.setOut(true);
        signature.getParams().add(receiverParam);
        fill.getParamSet().add(signature);
        new org.eclipse.emf.ecore.resource.impl.ResourceImpl(URI.createURI("platform:/plugin/Fixture/GlobalContext.type"))
            .getContents().add(fill);

        for (var nodes = method.eAllContents(); nodes.hasNext();)
        {
            var node = nodes.next();
            if (node instanceof StaticFeatureAccess access && "СтрокаДерева".equals(access.getName()))
                UnknownLiteralBenchmark.bind(access, rowVariable);
        }
        var search = (Invocation)firstAssignment.getRight();
        UnknownLiteralBenchmark.bind(search.getMethodAccess(), find);
        var fillCall = (Invocation)((SimpleStatement)statements.get(1)).getLeft();
        UnknownLiteralBenchmark.bind(fillCall.getMethodAccess(), fill);
        var assignment = (SimpleStatement)statements.get(2);
        var typo = (DynamicFeatureAccess)assignment.getLeft();
        var readCall = (StaticFeatureAccess)((Invocation)assignment.getRight()).getMethodAccess();
        UnknownLiteralBenchmark.bind(readCall, module.allMethods().get(1));

        var known = Class.forName("tormozit.BslUndefinedOrigin").getDeclaredMethod("isKnownColumnReceiverValue",
            com._1c.g5.v8.dt.bsl.model.Expression.class);
        known.setAccessible(true);
        if (!(boolean)known.invoke(null, search))
            throw new AssertionError("Копия платформенного Строки.Найти теряет происхождение Неопределено");
        if (!(boolean)known.invoke(null, typo.getSource()))
            throw new AssertionError("Заполнение свойств и чтение параметра не заменяют значение строки");
        installTypeServices(resource, collection, row);
        var types = List.<TypeItem>of(row, undefined);
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(typo, Environments.ALL, types) == null)
            throw new AssertionError("Проверка пропустила Синоним2 при строгом составе строки дерева");
        readCall.getFeatureEntries().clear();
        UnknownLiteralBenchmark.bind(readCall, module.allMethods().get(2));
        if ((boolean)known.invoke(null, typo.getSource()))
            throw new AssertionError("Перезапись параметра по ссылке должна сбросить происхождение значения");
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(typo, Environments.ALL, types) != null)
            throw new AssertionError("После перезаписи происхождение Неопределено не подтверждено");
        System.out.println("OK: происхождение Неопределено из Строки.Найти");
    }

    private static void verifyDocumentedFormCollectionMembers() throws Exception
    {
        Type undefined = type("Undefined");
        undefined.setNameRu("Неопределено");
        Type number = type("Number");
        number.setNameRu("Число");
        if (!"Число...".equals(MdTypeMapping.diagnosticTypeName(List.of(undefined, number)))
            || !"Число...".equals(MdTypeMapping.diagnosticTypeName(List.of("Неопределено", "Число", "Строка")))
            || !"Число".equals(MdTypeMapping.diagnosticTypeName(List.of(number, number))))
            throw new AssertionError("Диагностика должна выбрать один тип и отметить остальные многоточием");
        verifyDocumentedFormCollectionMember("FormDataTreeItem", "ЗаписьФайла.ПолучитьЭлементы().Получить()",
            "Зашифрован1", "Зашифрован", "", null);
        verifyDocumentedFormCollectionMember("FormDataCollectionItem", "ЗаписиФайлов.Получить(0)",
            "Зашифрован1", "Зашифрован", "", null);
        verifyDocumentedFormCollectionMember("FormDataTreeItem", "ЗаписьФайла.ПолучитьЭлементы().Получить()",
            "Родитель1", "Родитель", "", "\"Родитель\" (СтрокаДерева)");
        verifyDocumentedFormCollectionMember("FormDataTreeItem", "ЗаписьФайла.ПолучитьЭлементы().Получить()",
            "Родитель1", "Родитель", "1 * ", "\"Родитель\" (СтрокаДерева->Число)");
    }

    private static void verifyDocumentedFormCollectionMember(String typeName, String source, String typo,
        String replacement, String expressionPrefix, String label) throws Exception
    {
        var parsed = parser().parse(new StringReader("""
            Процедура ПроверитьСтроку()
                ЗаписьФайла = 0;
                ЗаписиФайлов = 0;
                Ф = %s%s.%s;
            КонецПроцедуры
            """.formatted(expressionPrefix, source, typo)));
        var resource = new XtextResource();
        resource.setURI(URI.createURI("platform:/resource/ColumnDiagnostics/" + typeName + ".bsl"));
        resource.setParseResult(parsed);
        var module = (Module)parsed.getRootASTElement();
        module.setEnvironments(Environments.ALL);
        module.allMethods().forEach(method -> method.setEnvironments(Environments.ALL));
        resource.getContents().add(module);
        DynamicFeatureAccess member = null;
        for (var nodes = parsed.getRootASTElement().eAllContents(); nodes.hasNext();)
            if (nodes.next() instanceof DynamicFeatureAccess access && typo.equals(access.getName()))
                member = access;
        if (member == null)
            throw new AssertionError("Не разобрано обращение к колонке: " + source);

        Type child = type(typeName);
        var column = McoreFactory.eINSTANCE.createDerivedProperty();
        column.setName("Зашифрован");
        column.setNameRu("Зашифрован");
        column.setReadable(true);
        column.setEnvironments(Environments.ALL);
        column.setSource(BslFactory.eINSTANCE.createBslDerivedPropertySource());
        child.getContextDef().getProperties().add(column);
        var platform = new org.eclipse.emf.ecore.resource.impl.ResourceImpl(URI.createURI("platform:/plugin/Fixture/formTypes"));
        platform.getContents().add(child);
        var parent = McoreFactory.eINSTANCE.createProperty();
        parent.setName("Parent");
        parent.setNameRu("Родитель");
        parent.setReadable(true);
        parent.setEnvironments(Environments.ALL);
        var parentTypes = McoreFactory.eINSTANCE.createTypeContainerRef();
        Type parentType = type("ValueTreeRow");
        parentType.setNameRu("СтрокаДерева");
        parentTypes.getTypes().add(parentType);
        parent.setTypeContainer(parentTypes);
        child.getContextDef().getProperties().add(parent);
        installTypeServices(resource, type("FormDataCollection"), child);
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(member, Environments.ALL, List.of(child)) != null)
            throw new AssertionError("Состав элемента без подтверждения нельзя считать полным");

        // Маркер ставит расчёт типа по ссылке на конкретный реквизит формы.
        var marker = Class.forName("tormozit.BslDocCommentTypeMerge$DocumentedCollectionElement").getDeclaredConstructor();
        marker.setAccessible(true);
        child.eAdapters().add((org.eclipse.emf.common.notify.Adapter)marker.newInstance());
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(member, Environments.ALL, List.of(child)) == null)
            throw new AssertionError("Проверка пропустила отсутствующую колонку: " + typeName);
        verifyRequestedEdit(resource, member, replacement, label);
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(member, Environments.ALL,
            List.of(child, type(typeName))) != null)
            throw new AssertionError("Проверка считает открытую альтернативу полной");
        if (confirmedDynamicProperty(member) != null)
            throw new AssertionError("После потери полноты осталась замена: " + typeName);
        member.setName("Зашифрован");
        if (DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(member, Environments.ALL, List.of(child)) != null)
            throw new AssertionError("Проверка выдала замечание для существующей колонки: " + typeName);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void verifyRequestedEdit(XtextResource resource, DynamicFeatureAccess access, String expected, String label)
        throws Exception
    {
        INode node = NodeModelUtils.findNodesForFeature(access, BslPackage.Literals.FEATURE_ACCESS__NAME).get(0);
        var document = new org.eclipse.jface.text.Document(resource.getParseResult().getRootNode().getText());
        var issue = issue("Неизвестное динамическое свойство", ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY,
            node.getOffset(), node.getLength());
        var kind = (Class<? extends Enum>)Class.forName("tormozit.BslModuleSpellCheckHook$UnknownNameKind");
        var type = Class.forName("tormozit.BslModuleSpellCheckHook");
        var request = type.getDeclaredMethod("unknownNameEdit", kind, Issue.class,
            org.eclipse.jface.text.IDocument.class, XtextResource.class);
        request.setAccessible(true);
        var edit = request.invoke(null, Enum.valueOf(kind, "DYNAMIC_PROPERTY"), issue, document, resource);
        if (edit == null)
            throw new AssertionError("Запрос исправлений не нашёл замену для " + access.getName());
        if (label != null)
        {
            var title = edit.getClass().getDeclaredMethod("title");
            title.setAccessible(true);
            String expectedTitle = "Заменить на " + label;
            Object actualTitle = title.invoke(edit);
            if (!expectedTitle.equals(actualTitle))
                throw new AssertionError("Ожидалось „" + expectedTitle + "“, получено „" + actualTitle + "“");
        }
        var apply = edit.getClass().getDeclaredMethod("applyTo", org.eclipse.jface.text.IDocument.class);
        apply.setAccessible(true);
        if (!Boolean.TRUE.equals(apply.invoke(edit, document))
            || !expected.equals(document.get(node.getOffset(), expected.length()))
            || !Boolean.FALSE.equals(apply.invoke(edit, document)))
            throw new AssertionError("Замена должна изменить только исходное имя и отклонить повторное применение");
    }

    private static Object confirmedDynamicProperty(DynamicFeatureAccess access) throws Exception
    {
        var read = DynamicFeatureAccessComputerHook.class.getDeclaredMethod("confirmedDynamicProperty", DynamicFeatureAccess.class);
        read.setAccessible(true);
        return read.invoke(null, access);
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
                        case "М_Элемент", "СтрокаТаблицы" -> List.of(row);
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

    /** Два ключа структуры и принимающая её процедура из сценария УправлениеДоступомСлужебный. */
    private static final class UnknownLiteralBenchmark
    {
        private static final String KNOWN_KEY = "ЕстьОграничениеПоПользователям";
        private static final String ADDED_KEY = "Мукак";
        private static final String CALLEE = "ДобавитьСвойствоВерсииВедущиеРоли";
        private static final String NESTED_CALLEE = "ДобавитьЭлементВерсии";
        private static final int TYPE_COUNT = 24;
        private static final int NESTED_PARAMETER_PASSES = 2;
        private static final int TEXT_PARAMETER_PASSES = 2;
        private static final String SOURCE = """
            Процедура ПараметрыОграниченияПоСтруктуреОграничения()
                Контекст.Вставить("ЕстьОграничениеПоПользователям");
                Контекст.Вставить("Мукак");
                ДобавитьСвойствоВерсииВедущиеРоли(Контекст);
            КонецПроцедуры

            Процедура ДобавитьСвойствоВерсииВедущиеРоли(Контекст)
                Если Не ЗначениеЗаполнено(Контекст.ВедущиеРоли) Тогда
                    Возврат;
                КонецЕсли;
                СписокЗначений = Новый СписокЗначений;
                Для Каждого КлючИЗначение Из Контекст.ВедущиеРоли Цикл
                    СписокЗначений.Добавить(КлючИЗначение.Ключ);
                КонецЦикла;
                СписокЗначений.СортироватьПоПредставлению();
                ДобавитьЭлементВерсии(Контекст, "ВедущиеРоли", СписокЗначений.ВыгрузитьЗначения());
            КонецПроцедуры

            Процедура ДобавитьЭлементВерсии(Контекст, ИмяПоля, Значение)
            КонецПроцедуры

            """;

        private final List<String> expectedKeys = new ArrayList<>(List.of(KNOWN_KEY, "ВедущиеРоли"));
        private final Type string = type("String");
        private final Type number = type("Number");
        private final XtextResource resource = new XtextResource();
        private final Module module;
        private final List<StringLiteral> literals;

        UnknownLiteralBenchmark(boolean compositionUse) throws Exception
        {
            this(compositionUse, false);
        }

        private UnknownLiteralBenchmark(boolean compositionUse, boolean nested) throws Exception
        {
            for (int i = 0; i < 32; i++)
                expectedKeys.add("Ключ" + i);
            String source = compositionUse ? SOURCE.replace("СписокЗначений = Новый СписокЗначений;",
                "ЗаполнитьЗначенияСвойств(Контекст, Источник);\n    СписокЗначений = Новый СписокЗначений;") : SOURCE;
            var parsed = parser().parse(new StringReader(source));
            module = (Module)parsed.getRootASTElement();
            resource.setURI(URI.createURI(compositionUse ? "platform:/resource/LiteralBenchmark/ModuleWithCompositionUse.bsl"
                : "platform:/resource/LiteralBenchmark/Module.bsl"));
            resource.setParseResult(parsed);
            resource.getContents().add(module);
            module.setEnvironments(Environments.ALL);
            Method caller = module.allMethods().get(0);
            Method callee = module.allMethods().stream().filter(method -> CALLEE.equals(method.getName())).findFirst().orElseThrow();
            caller.setEnvironments(Environments.ALL);
            callee.setEnvironments(Environments.ALL);

            Type structure = type("Structure");
            structure.setNameRu("Структура");
            installPlatformStructure(structure);
            var insert = McoreFactory.eINSTANCE.createMethod();
            insert.setName("Insert");
            insert.setNameRu("Вставить");
            var params = McoreFactory.eINSTANCE.createParamSet();
            var key = McoreFactory.eINSTANCE.createParameter();
            key.setName("Key");
            key.setNameRu("Ключ");
            params.getParams().add(key);
            insert.getParamSet().add(params);
            structure.getContextDef().getMethods().add(insert);

            var inputs = new ArrayList<StringLiteral>();
            for (var nodes = caller.eAllContents(); nodes.hasNext();)
            {
                EObject node = nodes.next();
                if (node instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess access)
                    bind(access, insert);
                else if (node instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess access
                    && CALLEE.equals(access.getName()))
                    bind(access, callee);
                else if (node instanceof StringLiteral literal)
                    inputs.add(literal);
            }
            literals = List.of(literal(inputs, KNOWN_KEY), literal(inputs, ADDED_KEY));

            Method typedMethod = callee;
            if (nested)
            {
                typedMethod = method(NESTED_CALLEE);
                typedMethod.setEnvironments(Environments.ALL);
                for (var nodes = callee.eAllContents(); nodes.hasNext();)
                    if (nodes.next() instanceof Invocation call
                        && call.getMethodAccess() instanceof StaticFeatureAccess access
                        && NESTED_CALLEE.equals(access.getName()))
                        bind(access, typedMethod);
            }
            var formal = typedMethod.getFormalParams().get(0);
            var provider = new VariableTypeStateProvider();
            var state = new VariableTypeState(formal, Environments.ALL, NodeModelUtils.getNode(formal).getOffset(),
                NodeModelUtils.getNode(typedMethod));
            for (int i = 0; i < TYPE_COUNT; i++)
            {
                Type variant = type("Structure");
                Type value = i % 2 == 0 ? string : number;
                for (String name : expectedKeys)
                {
                    var property = McoreFactory.eINSTANCE.createProperty();
                    property.setName(name);
                    var types = McoreFactory.eINSTANCE.createTypeContainerRef();
                    types.getTypes().add(value);
                    property.setTypeContainer(types);
                    variant.getContextDef().getProperties().add(property);
                }
                state.addType(variant);
            }
            provider.addState(state);
            var collector = new VariableTypeStateProviderCollector();
            collector.add(TypeSystemMode.LIGHT, provider);
            formal.setTypeStateProvider(collector);
        }

        private Method method(String name)
        {
            return module.allMethods().stream().filter(candidate -> name.equals(candidate.getName())).findFirst().orElseThrow();
        }

        private static void bind(FeatureAccess access, EObject feature)
        {
            var entry = BslFactory.eINSTANCE.createFeatureEntry();
            entry.setFeature(feature);
            entry.setEnvironments(Environments.ALL);
            if (access instanceof StaticFeatureAccess local)
                local.getFeatureEntries().add(entry);
            else if (access instanceof DynamicFeatureAccess dynamic)
                dynamic.getFeatureEntries().add(entry);
            else
                throw new AssertionError("Неподдерживаемый вид вызова: " + access.eClass().getName());
        }

        private static void installPlatformStructure(Type structure) throws Exception
        {
            var registry = IEObjectProvider.Registry.INSTANCE;
            var providers = registry.getClass().getDeclaredField("providerByClass");
            providers.setAccessible(true);
            var provider = (IEObjectProvider)Proxy.newProxyInstance(IEObjectProvider.class.getClassLoader(),
                new Class<?>[] {IEObjectProvider.class}, (proxy, method, args) -> switch (method.getName())
                {
                    case "getEClass" -> McorePackage.Literals.TYPE_ITEM;
                    case "getProxy" -> "Structure".equals(args[0]) ? structure : null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            providers.set(registry, Map.of(McorePackage.Literals.TYPE_ITEM, Map.of(Version.LATEST, provider)));
        }

        private void verifyKeysAndTypes() throws Exception
        {
            var analyze = BslLiteralValues.class.getDeclaredMethod("analyzeLiteral", XtextResource.class,
                StringLiteral.class, String.class, BooleanSupplier.class, BslLiteralValues.Pass.class);
            analyze.setAccessible(true);
            BooleanSupplier canceled = () -> false;
            try (var validation = BslLiteralValues.validationPass(module, canceled))
            {
                seedRussian(validation.pass(), resource);
                for (StringLiteral literal : literals)
                {
                    Object analysis = analyze.invoke(null, resource, literal, "", canceled, validation.pass());
                    var values = analysis.getClass().getDeclaredField("values");
                    values.setAccessible(true);
                    var types = analysis.getClass().getDeclaredField("valueTypes");
                    types.setAccessible(true);
                    var actual = new ArrayList<>(((Map<?, ?>)values.get(analysis)).values());
                    if (!expectedKeys.equals(actual))
                        throw new AssertionError("Порядок ключей или их состав изменился. Получено " + actual);
                    var actualTypes = (Map<?, ?>)types.get(analysis);
                    if (actualTypes.size() != expectedKeys.size())
                        throw new AssertionError("У типов и ключей разный состав имён.");
                    for (String key : expectedKeys)
                        if (!List.of(string, number).equals(actualTypes.get(key.toLowerCase(java.util.Locale.ROOT))))
                            throw new AssertionError("Изменились порядок или состав типов ключа «" + key + "».");
                }
                validation.complete();
            }
        }

        void run(Path output, int warmup, int samples) throws Exception
        {
            // Журнал копится в памяти, чтобы запись на диск не приходилась на измеряемые проходы.
            var timer = Global.class.getDeclaredField("tempLogTimer");
            timer.setAccessible(true);
            timer.set(null, new Timer("UnknownLiteralBenchmarkLog", true));
            try
            {
                new UnknownLiteralBenchmark(true).verifyKeysAndTypes();
                verifyKeysAndTypes();
                var nested = new UnknownLiteralBenchmark(false, true);
                for (int pass = 0; pass < NESTED_PARAMETER_PASSES; pass++)
                    nested.verifyKeysAndTypes();
                verifyTextParameters();
                verifyStructureInsertFilter();
                BooleanSupplier canceled = () -> false;
                for (int iteration = 0; iteration < warmup + samples; iteration++)
                {
                    try (var validation = BslLiteralValues.validationPass(module, canceled))
                    {
                        seedRussian(validation.pass(), resource);
                        for (StringLiteral literal : literals)
                            if (!BslLiteralValues.unknownLiteralParts(literal, canceled, validation.pass()).isEmpty())
                                throw new AssertionError("Анализ ключей неполной структуры выдал замечание.");
                        validation.complete();
                    }
                }
            }
            finally
            {
                Global.stopTempLogFlusher();
            }
            var phases = Files.readAllLines(output.resolve("bsl-literal-validation-phases.log"));
            var forwarding = Files.readAllLines(output.resolve("bsl-literal-forwarding.log"));
            int textPassStart = 2 + NESTED_PARAMETER_PASSES;
            int filterPass = textPassStart + TEXT_PARAMETER_PASSES;
            int verificationPasses = filterPass + 1;
            if (phases.size() != verificationPasses + warmup + samples || forwarding.size() != phases.size())
                throw new AssertionError("Неполный журнал замеров.");
            verifyParameterVisits(forwarding.get(0), true, 1);
            verifyParameterVisits(forwarding.get(1), false, 1);
            for (String line : forwarding.subList(2, textPassStart))
                verifyParameterVisits(line, false, 2);
            verifyTextParameterLogs(forwarding.subList(textPassStart, filterPass));
            String filterPhases = phases.get(filterPass);
            if (filterPhases.contains(" structureInsertReceiverSkips=")
                && (metric(filterPhases, "structureInsertReceiverSkips") != 2
                    || metric(filterPhases, "expressionTypeContextCalls") != 2
                    || metric(filterPhases, "refinedStructureWritesCalls") != 0))
                throw new AssertionError("Для вставки вычислился состав структуры. " + filterPhases);
            for (String line : forwarding.subList(verificationPasses, forwarding.size()))
                verifyParameterVisits(line, false, 1);
            List<String> measured = phases.subList(verificationPasses + warmup, phases.size());
            System.out.printf("BENCHMARK passes=%d totalUs=%d formalKeysUs=%d output=%s%n", samples,
                median(measured, "totalUs"), median(measured, "expressionFormalKeysWallUs"), output);
        }

        private static void verifyStructureInsertFilter() throws Exception
        {
            String source = """
                Процедура ПроверитьОтбор(Контекст, Таблица)
                    Контекст.Вставить("Код", Истина);
                    Контекст.Вставить("Мукак", Истина);
                    Таблица.НайтиСтроки(Контекст);
                КонецПроцедуры
                """;
            var parsed = parser().parse(new StringReader(source));
            var resource = new XtextResource();
            resource.setURI(URI.createURI("platform:/resource/LiteralBenchmark/StructureInsertFilter.bsl"));
            resource.setParseResult(parsed);
            Module module = (Module)parsed.getRootASTElement();
            resource.getContents().add(module);
            module.setEnvironments(Environments.ALL);
            Method procedure = module.allMethods().get(0);
            procedure.setEnvironments(Environments.ALL);

            Type structure = type("Structure");
            structure.setNameRu("Структура");
            var insert = McoreFactory.eINSTANCE.createMethod();
            insert.setName("Insert");
            insert.setNameRu("Вставить");
            var parameters = McoreFactory.eINSTANCE.createParamSet();
            var key = McoreFactory.eINSTANCE.createParameter();
            key.setName("Key");
            key.setNameRu("Ключ");
            parameters.getParams().add(key);
            insert.getParamSet().add(parameters);
            structure.getContextDef().getMethods().add(insert);
            Type table = type("ValueTable");
            Type row = type("ValueTableRow");
            var column = McoreFactory.eINSTANCE.createProperty();
            column.setName("Код");
            row.getContextDef().getProperties().add(column);
            var rows = McoreFactory.eINSTANCE.createTypeContainerRef();
            rows.getTypes().add(row);
            table.setCollectionElementTypes(rows);

            var literals = new ArrayList<StringLiteral>();
            for (var nodes = procedure.eAllContents(); nodes.hasNext();)
            {
                EObject node = nodes.next();
                if (node instanceof StringLiteral literal)
                    literals.add(literal);
                else if (node instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                {
                    if ("НайтиСтроки".equals(access.getName()))
                        access.getSource().getTypes().add(table);
                    else
                    {
                        bind(access, insert);
                        access.getSource().getTypes().add(structure);
                    }
                }
            }
            var analyze = BslLiteralValues.class.getDeclaredMethod("analyzeLiteral", XtextResource.class,
                StringLiteral.class, String.class, BooleanSupplier.class, BslLiteralValues.Pass.class);
            analyze.setAccessible(true);
            BooleanSupplier canceled = () -> false;
            try (var validation = BslLiteralValues.validationPass(module, canceled))
            {
                seedRussian(validation.pass(), resource);
                for (StringLiteral literal : literals)
                {
                    Object analysis = analyze.invoke(null, resource, literal, "", canceled, validation.pass());
                    var values = analysis.getClass().getDeclaredField("values");
                    values.setAccessible(true);
                    List<?> actual = new ArrayList<>(((Map<?, ?>)values.get(analysis)).values());
                    Global.tempLog("bsl-structure-insert-filter-test",
                        "literal=" + NodeModelUtils.getNode(literal).getText().strip() + " names=" + actual);
                    if (!List.of("Код").equals(actual))
                        throw new AssertionError("Имена ключей для вставки должны браться из колонок таблицы.");
                }
                validation.complete();
            }
        }

        private void verifyParameterVisits(String line, boolean compositionUse, int depth)
        {
            boolean optimized = line.contains(" literalParameterReuses=") || line.contains(" structureParameterReuses=");
            int analyzedLiterals = optimized && !compositionUse ? 1 : literals.size();
            if (metric(line, "parameters") != analyzedLiterals * depth
                || metric(line, "formalKeyStructureTypes") != analyzedLiterals * TYPE_COUNT)
                throw new AssertionError("Неверное число заходов в процедуру. " + line);
            if (optimized && (parameterMetric(line, "Reuses") != (compositionUse ? 0 : 1)
                || parameterMetric(line, compositionUse ? "Restrictions" : "Unrestricted") != depth))
                throw new AssertionError("Неверный результат анализа ограничения состава. " + line);
        }

        private static void verifyTextParameters() throws Exception
        {
            String source = """
                Процедура ПроверитьЛитералы()
                    ИгнорироватьИмя("СвободноеИмя");
                    ПрочитатьПоле("ИмяПоля");
                    ПрочитатьПоле("ДругоеИмяПоля");
                    ОтобратьСтроки("НеСтруктура");
                КонецПроцедуры

                Процедура ИгнорироватьИмя(Имя) Экспорт
                    Копия = Имя;
                    Текст = СтрЗаменить("Шаблон", "Фрагмент", Копия);
                    Запрос = Новый Запрос;
                    Запрос.УстановитьПараметр("ИмяПараметра", Копия);
                КонецПроцедуры

                Процедура ПрочитатьПоле(Имя) Экспорт
                    Значение = Объект[Имя];
                КонецПроцедуры

                Процедура ОтобратьСтроки(Отбор) Экспорт
                    Таблица.ОтборСтрок = Отбор;
                КонецПроцедуры
                """;
            IParseResult parsed = parser().parse(new StringReader(source));
            var module = (Module)parsed.getRootASTElement();
            var resource = new XtextResource(URI.createURI("platform:/resource/LiteralBenchmark/TextParameter.bsl"));
            resource.setParseResult(parsed);
            resource.getContents().add(module);
            module.setEnvironments(Environments.ALL);
            var methods = new java.util.HashMap<String, Method>();
            module.allMethods().forEach(method -> methods.put(method.getName(), method));
            var replace = nativeMethod("StrReplace", "СтрЗаменить", "Строка", "ПодстрокаПоиска", "ПодстрокаЗамены");
            var setParameter = nativeMethod("SetParameter", "УстановитьПараметр", "ИмяПараметра", "Значение");
            var query = type("Query");
            query.getContextDef().getMethods().add(setParameter);
            for (var nodes = methods.get("ИгнорироватьИмя").eAllContents(); nodes.hasNext();)
                if (nodes.next() instanceof Invocation call)
                {
                    if (call.getMethodAccess() instanceof StaticFeatureAccess access
                        && "СтрЗаменить".equals(access.getName()))
                        bind(access, replace);
                    else if (call.getMethodAccess() instanceof DynamicFeatureAccess access
                        && "УстановитьПараметр".equals(access.getName()))
                        bind(access, setParameter);
                }
            var inputs = new ArrayList<StringLiteral>();
            for (var nodes = methods.get("ПроверитьЛитералы").eAllContents(); nodes.hasNext();)
            {
                EObject node = nodes.next();
                if (node instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess access)
                    bind(access, methods.get(access.getName()));
                else if (node instanceof StringLiteral literal)
                    inputs.add(literal);
            }
            BooleanSupplier canceled = () -> false;
            var flagsField = BslLiteralValues.class.getDeclaredField("exportLiteralFlags");
            flagsField.setAccessible(true);
            var invalidate = BslLiteralValues.class.getDeclaredMethod("invalidateExportLiteralFlags");
            invalidate.setAccessible(true);
            var read = flagsField.getType().getDeclaredMethod("read", URI.class, String.class, int.class);
            read.setAccessible(true);
            for (int pass = 0; pass < TEXT_PARAMETER_PASSES; pass++)
            {
                try (var validation = BslLiteralValues.validationPass(module, canceled))
                {
                    seedRussian(validation.pass(), resource);
                    for (StringLiteral literal : inputs)
                        if (!BslLiteralValues.unknownLiteralParts(literal, canceled, validation.pass()).isEmpty())
                            throw new AssertionError("Для незаданного состава объекта появилось замечание.");
                    validation.complete();
                }
                Object saved = flagsField.get(null);
                var ignored = methods.get("ИгнорироватьИмя");
                var readField = methods.get("ПрочитатьПоле");
                var filterRows = methods.get("ОтобратьСтроки");
                URI ignoredUri = org.eclipse.emf.ecore.util.EcoreUtil.getURI(ignored);
                URI readUri = org.eclipse.emf.ecore.util.EcoreUtil.getURI(readField);
                URI filterUri = org.eclipse.emf.ecore.util.EcoreUtil.getURI(filterRows);
                if (!Byte.valueOf((byte)1).equals(read.invoke(saved, ignoredUri, ignored.getName(), 0))
                    || !Byte.valueOf((byte)2).equals(read.invoke(saved, readUri, readField.getName(), 0))
                    || !Byte.valueOf((byte)2).equals(read.invoke(saved, filterUri, filterRows.getName(), 0)))
                    throw new AssertionError("Экспортный флаг зависит от вида переданного литерала.");
                invalidate.invoke(null);
                if (!Byte.valueOf((byte)0).equals(read.invoke(saved, readUri, readField.getName(), 0))
                    || !Byte.valueOf((byte)0).equals(read.invoke(flagsField.get(null), ignoredUri, ignored.getName(), 0)))
                    throw new AssertionError("После правки доступен устаревший экспортный флаг.");
            }
        }

        private static com._1c.g5.v8.dt.mcore.Method nativeMethod(String name, String russian, String... names)
        {
            var method = McoreFactory.eINSTANCE.createMethod();
            method.setName(name);
            method.setNameRu(russian);
            var params = McoreFactory.eINSTANCE.createParamSet();
            for (String parameterName : names)
            {
                var parameter = McoreFactory.eINSTANCE.createParameter();
                parameter.setName(parameterName);
                parameter.setNameRu(parameterName);
                params.getParams().add(parameter);
            }
            method.getParamSet().add(params);
            return method;
        }

        private static void verifyTextParameterLogs(List<String> rows)
        {
            for (String row : rows)
                if (metric(row, "parameters") != 4 || row.contains(" literalParameterFlagHits=")
                    && (parameterMetric(row, "Unrestricted") != 1 || parameterMetric(row, "Restrictions") != 2
                        || parameterMetric(row, "Reuses") != 0 || parameterMetric(row, "FlagHits") != 1
                        || metric(row, "literalCapabilityChecks") != 3))
                    throw new AssertionError("Ограничения строковых параметров применены неверно. " + row);
        }

        private static long parameterMetric(String row, String name)
        {
            return metric(row, (row.contains(" literalParameterReuses=") ? "literalParameter" : "structureParameter") + name);
        }

        private static long median(List<String> rows, String name)
        {
            long[] times = rows.stream().mapToLong(line -> metric(line, name)).sorted().toArray();
            int middle = times.length / 2;
            return times.length % 2 == 0 ? (times[middle - 1] + times[middle]) / 2 : times[middle];
        }

        private static long metric(String row, String name)
        {
            var matcher = Pattern.compile("(?:^| )" + name + "=(\\d+)(?: |$)").matcher(row);
            if (!matcher.find())
                throw new AssertionError("В журнале отсутствует показатель " + name);
            return Long.parseLong(matcher.group(1));
        }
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
