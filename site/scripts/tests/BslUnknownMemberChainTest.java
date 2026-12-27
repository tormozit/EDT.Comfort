import java.io.StringReader;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.xtext.parser.IParser;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.validation.BslJavaValidator;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.google.inject.Guice;

/** Матрица решений штатного валидатора EDT на разных результатах разрешения цепочки. */
public final class BslUnknownMemberChainTest
{
    private static final Environments CLIENT = new Environments(Environment.MNG_CLIENT);
    private static final String UNKNOWN = "ТабличнаяЧасть92";

    public static void main(String[] args) throws Exception
    {
        IParser parser = parser();
        var exhaustive = BslJavaValidator.class.getDeclaredField("exhaustiveValidation");
        exhaustive.setAccessible(true);
        exhaustive.setBoolean(null, false);
        verify(parser, "DynamicList", false, End.UNRESOLVED, Middle.ABSENT, List.of());
        exhaustive.setBoolean(null, true);
        for (String type : List.of("DynamicList", "Array", "Structure"))
        {
            List<String> unknown = "Structure".equals(type) ? List.of() : List.of(UNKNOWN);
            verify(parser, type, false, End.UNRESOLVED, Middle.ABSENT, unknown);
            verify(parser, type, true, End.UNRESOLVED, Middle.ABSENT, unknown);
            verify(parser, type, true, End.UNRESOLVED, Middle.PROPERTY_WITHOUT_TYPE, List.of());
            verify(parser, type, true, End.RESOLVED, Middle.ABSENT, List.of());
            verify(parser, type, true, End.RESOLVED, Middle.DERIVED_PLACEHOLDER, unknown);
        }
        verify(parser, "DynamicList", false, End.RESOLVED, Middle.ABSENT, List.of());
        if (args.length > 1)
            verifyPlatformTemplates(Path.of(args[1]), args.length > 2 ? Integer.parseInt(args[2]) : 559,
                args.length > 3 ? Path.of(args[3]) : null, args.length > 4 ? Path.of(args[4]) : null);
    }

    private static void verifyPlatformTemplates(Path docBundle, int expectedRows, Path baseBundle, Path irReference)
        throws Exception
    {
        var index = Class.forName("tormozit.PlatformMemberTemplates");
        var sourceType = Class.forName("tormozit.PlatformMemberTemplates$ArticleSource");
        var read = index.getDeclaredMethod("read", java.io.InputStream.class, sourceType);
        read.setAccessible(true);
        try (var bundle = new ZipFile(docBundle.toFile()); var tree = bundle.getInputStream(bundle.getEntry("satree.xml"));
            var base = baseBundle == null ? null : new ZipFile(baseBundle.toFile()))
        {
            Object articles = Proxy.newProxyInstance(sourceType.getClassLoader(), new Class<?>[] {sourceType},
                (proxy, method, args) ->
                {
                    String entry = "nl/ru/html/" + ((String)args[0]).replace(' ', '_');
                    var item = bundle.getEntry(entry);
                    if (item != null)
                        return bundle.getInputStream(item);
                    item = base == null ? null : base.getEntry(entry);
                    return item != null ? base.getInputStream(item) : null;
                });
            Object table = read.invoke(null, tree, articles);
            var allows = table.getClass().getDeclaredMethod("allows", String.class, String.class);
            allows.setAccessible(true);
            for (String name : List.of("DynamicList", "FileDialog", "ReportBuilder", "DataCompositionSettings"))
                if (Boolean.TRUE.equals(allows.invoke(table, name, UNKNOWN)))
                    throw new AssertionError(name + " допускает " + UNKNOWN);
            for (String name : List.of("Structure", "Структура", "SpreadsheetDocumentTemplateParameters",
                "ПараметрыМакетаТабличногоДокумента"))
                if (!Boolean.TRUE.equals(allows.invoke(table, name, "Артикул")))
                    throw new AssertionError(name + " не допускает параметр Артикул");
            var rows = table.getClass().getDeclaredMethod("rows");
            rows.setAccessible(true);
            int actual = (Integer)rows.invoke(table);
            System.out.printf("%s: %d строк; проверка шаблонов свойств прошла%n", docBundle.getFileName(), actual);
            if (irReference != null)
                verifyIrParity(table, irReference);
            if (expectedRows != 0 && actual != expectedRows)
            {
                throw new AssertionError("Ожидалось " + expectedRows + " строк, получено " + actual);
            }
            if (baseBundle != null)
                verifyTemplateArticlePaths(table, bundle, baseBundle);
        }
    }

    private static void verifyIrParity(Object table, Path reference) throws Exception
    {
        String header = "{\"S\",\"ТаблицаШаблоновКонтекстов\"}";
        String export = Files.readString(reference);
        int offset = export.indexOf(header);
        if (offset < 0)
            throw new AssertionError("В выгрузке ИР отсутствует ТаблицаШаблоновКонтекстов");
        String data = export.substring(offset + header.length());
        var count = Pattern.compile("\\{1,(\\d+),\\s*\\{2,").matcher(data);
        if (!count.find())
            throw new AssertionError("Не найден заголовок строк таблицы ИР");
        int total = Integer.parseInt(count.group(1));
        String cell = "\\{\"([SNB])\",(?:\"((?:\"\"|[^\"])*)\"|(-?\\d+))\\}";
        var serializedRows = Pattern.compile("(?m)^\\{2,\\d+,\\d+,\\s*((?:" + cell + ",\\s*){7,9})")
            .matcher(data.substring(count.end() - 3));
        Pattern property = Pattern.compile(cell);
        var expected = new HashMap<MemberKey, Integer>();
        for (int i = 0; i < total; i++)
        {
            if (!serializedRows.find())
                throw new AssertionError("Не удалось прочитать строку ИР " + (i + 1));
            var cells = property.matcher(serializedRows.group(1));
            var values = new ArrayList<String>();
            while (cells.find())
                values.add(cells.group(2) != null ? cells.group(2).replace("\"\"", "\"") : cells.group(3));
            if ("0".equals(values.get(6)))
            {
                String kind = values.size() > 7 && "ИмяТипа".equals(values.get(7)) ? "Имя типа" : values.get(4);
                expected.merge(MemberKey.of(values.get(0), values.get(1), kind), 1, Integer::sum);
            }
        }
        var entries = table.getClass().getDeclaredMethod("entries");
        entries.setAccessible(true);
        var actual = new HashMap<MemberKey, Integer>();
        for (Object row : (List<?>)entries.invoke(table))
        {
            var owner = row.getClass().getDeclaredMethod("ownerRu");
            var template = row.getClass().getDeclaredMethod("nameRu");
            var kind = row.getClass().getDeclaredMethod("kindLabel");
            owner.setAccessible(true);
            template.setAccessible(true);
            kind.setAccessible(true);
            actual.merge(MemberKey.of((String)owner.invoke(row), (String)template.invoke(row),
                (String)kind.invoke(row)), 1, Integer::sum);
        }
        int missing = printDifference("Пропущено", expected, actual);
        int extra = printDifference("Лишнее", actual, expected);
        int expectedCount = expected.values().stream().mapToInt(Integer::intValue).sum();
        int actualCount = actual.values().stream().mapToInt(Integer::intValue).sum();
        System.out.printf("ИР: %d строк BSL; Комфорт: %d; пропущено: %d; лишних: %d; отличие: %.2f%%%n",
            expectedCount, actualCount, missing, extra, 100.0 * (missing + extra) / expectedCount);
        if (expectedCount == 0 || 100L * (missing + extra) > expectedCount)
            throw new AssertionError("Отклонение состава шаблонов BSL превышает 1%");
    }

    private static int printDifference(String label, Map<MemberKey, Integer> included, Map<MemberKey, Integer> other)
    {
        int count = 0;
        for (var item : included.entrySet())
        {
            int difference = item.getValue() - other.getOrDefault(item.getKey(), 0);
            if (difference > 0)
            {
                System.out.printf("%s (%d): %s%n", label, difference, item.getKey());
                count += difference;
            }
        }
        return count;
    }

    private record MemberKey(String owner, String template, String kind)
    {
        static MemberKey of(String owner, String template, String kind)
        {
            return new MemberKey(normalize(owner), normalize(template), normalize(kind));
        }

        private static String normalize(String value)
        {
            return value.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        }
    }

    private static void verifyTemplateArticlePaths(Object table, ZipFile version, Path baseBundle) throws Exception
    {
        var entries = table.getClass().getDeclaredMethod("entries");
        entries.setAccessible(true);
        int checked = 0;
        try (var base = new ZipFile(baseBundle.toFile()))
        {
            for (Object row : (List<?>)entries.invoke(table))
            {
                var path = row.getClass().getDeclaredMethod("path");
                path.setAccessible(true);
                String page = (String)path.invoke(row);
                if (!page.startsWith("SyntaxHelperContext/objects/"))
                    throw new AssertionError("В список BSL попал посторонний раздел: " + page);
                for (String language : List.of("ru", "en"))
                {
                    // PlatformDocLoader.normalizeHtmlPath использует имена файлов с подчёркиваниями.
                    String entry = "nl/" + language + "/html/" + page.replace(' ', '_');
                    if (version.getEntry(entry) == null && base.getEntry(entry) == null)
                        throw new AssertionError("Не найдена статья " + entry);
                    checked++;
                }
            }
        }
        System.out.println("Проверено путей к статьям: " + checked);
    }

    private enum End { UNRESOLVED, RESOLVED }
    private enum Middle { ABSENT, PROPERTY_WITHOUT_TYPE, DERIVED_PLACEHOLDER }

    private static void verify(IParser parser, String type, boolean chain, End end, Middle middle, List<String> expected)
        throws Exception
    {
        String expression = "Форма.Список." + UNKNOWN + (chain ? ".Выгрузить()" : "");
        var parsed = parser.parse(new StringReader("""
            Процедура Проверить()
                Форма = ПолучитьФорму("Справочник.Справочник1.ФормаСписка");
                Результат = %s;
            КонецПроцедуры
            """.formatted(expression)));
        var module = (Module)parsed.getRootASTElement();
        module.setEnvironments(CLIENT);
        module.allMethods().forEach(method -> method.setEnvironments(CLIENT));
        DynamicFeatureAccess property = null;
        DynamicFeatureAccess outer = null;
        for (var nodes = module.eAllContents(); nodes.hasNext();)
            if (nodes.next() instanceof DynamicFeatureAccess access)
            {
                if (UNKNOWN.equals(access.getName()))
                    property = access;
                if ((chain ? "Выгрузить" : UNKNOWN).equals(access.getName()))
                    outer = access;
            }
        if (property == null || outer == null)
            throw new AssertionError(expression);

        var model = McoreFactory.eINSTANCE;
        Type form = model.createType();
        form.setName("ClientApplicationForm");
        Type receiver = model.createType();
        receiver.setName(type);
        var types = new TypesComputer()
        {
            @Override
            public List<TypeItem> computeTypes(EObject object, Environments environments)
            {
                if (object instanceof StaticFeatureAccess access && "Форма".equals(access.getName()))
                    return List.of(form);
                if (object instanceof DynamicFeatureAccess access && "Список".equals(access.getName()))
                    return List.of(receiver);
                return List.of();
            }
        };
        if (middle != Middle.ABSENT)
        {
            FeatureEntry entry = BslFactory.eINSTANCE.createFeatureEntry();
            entry.setFeature(middle == Middle.DERIVED_PLACEHOLDER ? model.createDerivedProperty()
                : model.createProperty());
            property.getFeatureEntries().add(entry);
        }
        if (end == End.RESOLVED)
        {
            FeatureEntry entry = BslFactory.eINSTANCE.createFeatureEntry();
            entry.setFeature(chain ? model.createMethod() : model.createProperty());
            outer.getFeatureEntries().add(entry);
        }
        var resolver = new DynamicFeatureAccessComputer()
        {
            @Override
            public List<FeatureEntry> getLastObject(DynamicFeatureAccess access, Environments environments,
                boolean allowMock)
            {
                return access.getFeatureEntries();
            }
        };
        var preferences = Proxy.newProxyInstance(IBslPreferences.class.getClassLoader(),
            new Class<?>[] {IBslPreferences.class}, (proxy, method, arguments) -> CLIENT);
        var validator = new RecordingValidator();
        setField(validator, "computerTypes", types);
        setField(validator, "dynamicComputer", resolver);
        setField(validator, "bslPreferences", preferences);
        validator.checkDynamicFeatureAccessForUnknownLeftPart(outer);
        System.out.printf("%s chain=%s end=%s middle=%s warnings=%s%n", type, chain, end, middle, validator.warnings);
        if (!expected.equals(validator.warnings))
            throw new AssertionError("Ожидалось " + expected + ", получено " + validator.warnings);
    }

    private static void setField(BslJavaValidator validator, String name, Object value) throws Exception
    {
        var field = BslJavaValidator.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(validator, value);
    }

    private static final class RecordingValidator extends BslJavaValidator
    {
        private final List<String> warnings = new ArrayList<>();

        @Override
        protected void warning(String message, EObject source, EStructuralFeature feature, int index, String code,
            String... issueData)
        {
            if ("unknown-method-property".equals(code) && source instanceof DynamicFeatureAccess access)
                warnings.add(access.getName());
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
