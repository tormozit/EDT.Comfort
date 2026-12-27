package tormozit;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;

/** Шаблоны членов из указателя синтакс-помощника выбранной версии платформы. */
final class PlatformMemberTemplates
{
    private static final String DOC_BUNDLE = "com._1c.g5.v8.dt.platform.doc"; //$NON-NLS-1$
    private static final String TREE = "satree.xml"; //$NON-NLS-1$
    private static final String OBJECTS = "SyntaxHelperContext/objects/"; //$NON-NLS-1$
    private static final Pattern PLACEHOLDER = Pattern.compile("<[^<>]+>"); //$NON-NLS-1$
    private static final Pattern PROPERTY_ID = Pattern.compile("A(\\d+)$"); //$NON-NLS-1$
    private static final Pattern METADATA_COLLECTION_TYPE = Pattern.compile(
        "<div class=\"types\">(?:(?!</div>).)*?/MetadataObjectCollection\\.html", Pattern.DOTALL); //$NON-NLS-1$
    private static final String TABULAR_SECTION = "<Имя табличной части>"; //$NON-NLS-1$
    private static final String METADATA_ITEM = "<Имя объекта описания метаданного>"; //$NON-NLS-1$
    private static final Map<Version, Table> CACHE = new ConcurrentHashMap<>();
    private static final Table UNAVAILABLE = new Table(List.of(), Map.of());

    private PlatformMemberTemplates()
    {
    }

    static boolean allowsUnknown(Type type, EObject context, String member)
    {
        Table table = table(version(context));
        if (table == UNAVAILABLE)
            return true;
        if (type.eIsProxy() || type.getContextDef() == null)
            return true;
        if (EcoreUtil.getURI(type).isPlatformPlugin()
            && (table.allows(type.getName(), member) || table.allows(type.getNameRu(), member)))
            return true;
        // У вычисленной копии учитываются только шаблоны, реально оставшиеся в её контексте.
        return type.getContextDef().allProperties().stream().anyMatch(property -> matchesDeclaration(table, property, member));
    }

    static boolean allowsUnknown(String typeName, EObject context, String member)
    {
        Table table = table(version(context));
        return table == UNAVAILABLE || table.allows(typeName, member);
    }

    private static boolean matchesDeclaration(Table table, Property property, String member)
    {
        if (!(property.eContainer() instanceof ContextDef context) || !(context.eContainer() instanceof Type owner))
            return false;
        return table.matches(owner.getName(), property, member) || table.matches(owner.getNameRu(), property, member);
    }

    private static Version version(EObject context)
    {
        if (context != null && context.eResource() instanceof XtextResource resource
            && resource.getResourceServiceProvider() != null)
        {
            IRuntimeVersionSupport versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
            if (versions != null)
                return versions.getRuntimeVersionOrDefault(resource, Version.LATEST);
        }
        return Version.LATEST;
    }

    private static Table table(Version version)
    {
        return CACHE.computeIfAbsent(version, PlatformMemberTemplates::load);
    }

    static List<Row> documentedMembers(Version version) throws IOException
    {
        Table table = table(version);
        if (table == UNAVAILABLE)
            throw new IOException("Недоступен указатель синтакс-помощника для версии " + version);
        return table.entries();
    }

    private static Table load(Version version)
    {
        String bundleName = DOC_BUNDLE + "_v" + version.getMajor() + "_" + version.getMinor() + "_" + version.getMicro(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        var bundle = Platform.getBundle(bundleName);
        URL tree = bundle == null ? null : bundle.getEntry(TREE);
        if (tree == null && Version.LATEST.equals(version))
        {
            bundle = Platform.getBundle(DOC_BUNDLE);
            tree = bundle == null ? null : bundle.getEntry(TREE);
        }
        if (tree == null)
            return UNAVAILABLE;
        var versionBundle = bundle;
        var baseBundle = Platform.getBundle(DOC_BUNDLE);
        try (InputStream input = tree.openStream())
        {
            return read(input, path ->
            {
                String entry = "nl/ru/html/" + path.replace(' ', '_'); //$NON-NLS-1$
                URL article = versionBundle.getEntry(entry);
                if (article == null && baseBundle != null)
                    article = baseBundle.getEntry(entry);
                return article == null ? null : article.openStream();
            });
        }
        catch (IOException | XMLStreamException error)
        {
            return UNAVAILABLE;
        }
    }

    @FunctionalInterface
    interface ArticleSource
    {
        InputStream open(String path) throws IOException;
    }

    static Table read(InputStream input, ArticleSource articles) throws IOException, XMLStreamException
    {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty("javax.xml.stream.isSupportingExternalEntities", false); //$NON-NLS-1$
        XMLStreamReader reader = factory.createXMLStreamReader(input);
        Deque<Owner> owners = new ArrayDeque<>();
        var catalog = new Catalog(articles);
        try
        {
            while (reader.hasNext())
            {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && "node".equals(reader.getLocalName())) //$NON-NLS-1$
                {
                    String path = attribute(reader, "v8uri"); //$NON-NLS-1$
                    String russian = normalizePlaceholders(attribute(reader, "ru-name")); //$NON-NLS-1$
                    String english = attribute(reader, "en-name"); //$NON-NLS-1$
                    String platformName = attribute(reader, "en-element"); //$NON-NLS-1$
                    Owner parent = owners.peek();
                    Kind kind = kind(path);
                    if (parent != null && kind != null)
                        catalog.addMember(parent, russian, english, platformName, kind, path,
                            propertyCode(attribute(reader, "id"))); //$NON-NLS-1$
                    boolean contextPage = path.startsWith(OBJECTS) && kind == null;
                    if (contextPage)
                    {
                        Owner type = new Owner(contextName(russian, path), english,
                            platformName.isEmpty() ? english : platformName, path);
                        catalog.addType(type);
                        owners.push(type);
                    }
                    else
                        owners.push(parent == null ? new Owner("", "", "", path) : parent); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
                else if (event == XMLStreamConstants.END_ELEMENT && "node".equals(reader.getLocalName())) //$NON-NLS-1$
                    owners.pop();
            }
        }
        finally
        {
            reader.close();
        }
        return catalog.finish();
    }

    /** Имена в индексе ИР после СкорректироватьЭлементыСтруктуры. */
    private static String normalizePlaceholders(String name)
    {
        return name.replace("<Имя журнала>", "<Имя журнала документов>") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<Имя критерия>", "<Имя критерия отбора>") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<Имя WS-ссылки>", "<Имя WS-Ссылки>") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<Имя значения>", "<Имя значения перечисления>") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<ИмяПеречисления>", "<Имя перечисления>") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<Имя внешнего источника данных>", "<Имя внешнего источника>"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String contextName(String name, String path)
    {
        return switch (name)
        {
            case "Глобальный контекст" -> "Глобальный"; //$NON-NLS-1$ //$NON-NLS-2$
            case "ВнешнийОтчет" -> "ВнешнийОтчетОбъект.<Имя внешнего отчета>"; //$NON-NLS-1$ //$NON-NLS-2$
            case "ВнешняяОбработка" -> "ВнешняяОбработкаОбъект.<Имя внешней обработки>"; //$NON-NLS-1$ //$NON-NLS-2$
            case "Расширение элементов формы" -> "РасширениеЭлементовУправленияРасположенныхВФорме"; //$NON-NLS-1$ //$NON-NLS-2$
            case "Расширение" -> path.endsWith("/Extension for controls located in a table box.html") //$NON-NLS-1$ //$NON-NLS-2$
                ? "РасширениеЭлементовУправленияРасположенныхВТабличномПоле" : name; //$NON-NLS-1$
            default -> name.indexOf('.') >= 0 ? name : name.replaceAll("[\\s,:\\-]+", ""); //$NON-NLS-1$ //$NON-NLS-2$
        };
    }

    private static Kind kind(String path)
    {
        if (!path.startsWith(OBJECTS))
            return null;
        for (Kind kind : Kind.values())
            if (kind.path != null && path.contains(kind.path))
                return kind;
        return null;
    }

    private static void addTypeNames(Map<String, Row> typeNames, String russian, String english, String path)
    {
        var parameters = PLACEHOLDER.matcher(russian);
        var translated = PLACEHOLDER.matcher(english);
        while (parameters.find())
        {
            boolean hasTranslation = translated.find();
            if (parameters.start() == 0 || russian.charAt(parameters.start() - 1) != '.'
                || parameters.end() < russian.length() && russian.charAt(parameters.end()) != '.')
                continue;
            String owner = russian.substring(0, parameters.start() - 1);
            String name = parameters.group();
            String ownerEn = hasTranslation ? english.substring(0, translated.start()).replaceFirst("\\.\\s*$", "").strip() : ""; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            Row row = new Row(owner, ownerEn, name, hasTranslation ? translated.group() : "", Kind.TYPE_NAME, path); //$NON-NLS-1$
            String key = owner + '\t' + name;
            if (parameters.end() == russian.length())
                typeNames.put(key, row);
            else
                typeNames.putIfAbsent(key, row);
        }
    }

    private static String attribute(XMLStreamReader reader, String name)
    {
        return java.util.Objects.toString(reader.getAttributeValue(null, name), ""); //$NON-NLS-1$
    }

    private static int propertyCode(String id)
    {
        var suffix = PROPERTY_ID.matcher(id);
        return suffix.find() ? Integer.parseInt(suffix.group(1)) : 0;
    }

    private static Pattern namePattern(String spelling)
    {
        var placeholders = PLACEHOLDER.matcher(spelling);
        if (!placeholders.find())
            return null;
        StringBuilder pattern = new StringBuilder();
        int start = 0;
        do
        {
            pattern.append(Pattern.quote(spelling.substring(start, placeholders.start())));
            pattern.append("[\\p{L}\\p{N}_]+"); //$NON-NLS-1$
            start = placeholders.end();
        }
        while (placeholders.find());
        pattern.append(Pattern.quote(spelling.substring(start)));
        return Pattern.compile(pattern.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static void add(Map<String, List<Template>> properties, String owner, Template template)
    {
        if (!owner.isEmpty())
            properties.computeIfAbsent(key(owner), name -> new ArrayList<>()).add(template);
    }

    private static String key(String name)
    {
        return name == null ? "" : name.toLowerCase(Locale.ROOT); //$NON-NLS-1$
    }

    private static final class Catalog
    {
        private final ArticleSource articles;
        private final Map<String, Owner> types = new LinkedHashMap<>();
        private final Map<String, List<Template>> properties = new HashMap<>();
        private final List<Row> rows = new ArrayList<>();
        private final Map<String, Row> typeNames = new LinkedHashMap<>();
        private final Map<RowKey, Row> inferred = new LinkedHashMap<>();

        Catalog(ArticleSource articles)
        {
            this.articles = articles;
        }

        void addType(Owner type)
        {
            types.putIfAbsent(type.russian(), type);
            addTypeNames(typeNames, type.russian(), type.english(), type.path());
        }

        void addMember(Owner owner, String russian, String english, String platformName, Kind kind, String path,
            int code) throws IOException
        {
            if (PLACEHOLDER.matcher(russian).find() || PLACEHOLDER.matcher(english).find())
            {
                rows.add(new Row(owner.russian(), owner.english(), russian, english, kind, path));
                if (kind == Kind.PROPERTY)
                {
                    register(owner, russian, english, platformName, code);
                    if (TABULAR_SECTION.equals(russian))
                        addTabularSection(owner, path);
                }
            }
            if (!russian.startsWith("<")) //$NON-NLS-1$
            {
                int lastDot = owner.russian().lastIndexOf('.');
                int previousDot = owner.russian().lastIndexOf('.', lastDot - 1);
                if (previousDot >= 0
                    && PLACEHOLDER.matcher(owner.russian().substring(previousDot + 1, lastDot)).matches()
                    && PLACEHOLDER.matcher(owner.russian().substring(lastDot + 1)).matches())
                    inferProperty(new Owner(owner.russian().substring(0, lastDot), "", "", owner.path()), //$NON-NLS-1$ //$NON-NLS-2$
                        owner.russian().substring(lastDot + 1), ""); //$NON-NLS-1$
                if (kind == Kind.PROPERTY && owner.russian().startsWith("ОбъектМетаданных") //$NON-NLS-1$
                    && !"РолиОграниченияАвтономнойКонфигурации".equals(russian) && returnsMetadataCollection(path)) //$NON-NLS-1$
                {
                    String collection = switch (russian)
                    {
                        case "ОбщиеФормы" -> "Формы"; //$NON-NLS-1$ //$NON-NLS-2$
                        case "ОбщиеМакеты" -> "Макеты"; //$NON-NLS-1$ //$NON-NLS-2$
                        default -> russian;
                    };
                    inferProperty(new Owner("КоллекцияМетаданных" + collection, "", "", path), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        METADATA_ITEM, "<Metadata object name>"); //$NON-NLS-1$
                }
            }
        }

        private boolean returnsMetadataCollection(String path) throws IOException
        {
            try (InputStream page = articles.open(path))
            {
                return page != null && METADATA_COLLECTION_TYPE.matcher(
                    new String(page.readAllBytes(), StandardCharsets.UTF_8)).find();
            }
        }

        private void addTabularSection(Owner owner, String path)
        {
            int dot = owner.russian().indexOf('.');
            String marker = "Объект"; //$NON-NLS-1$
            if (dot < marker.length() || !owner.russian().substring(0, dot).endsWith(marker))
                return;
            String root = owner.russian().substring(0, dot - marker.length());
            String parameters = owner.russian().substring(dot) + "." + TABULAR_SECTION; //$NON-NLS-1$
            String section = root + "ТабличнаяЧасть" + parameters; //$NON-NLS-1$
            String row = root + "ТабличнаяЧастьСтрока" + parameters; //$NON-NLS-1$
            addTypeNames(typeNames, section, "", path); //$NON-NLS-1$
            addTypeNames(typeNames, row, "", path); //$NON-NLS-1$
            inferProperty(new Owner(row, "", "", path), "<Имя реквизита>", "<Attribute name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        }

        private void addExplicitIrRules()
        {
            // ИР дополняет описания этих коллекций собственными правилами, если тип есть в данной версии.
            inferForType("КомандыФормы", "<Имя команды>", "<Command name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("СтраницыПанели", "<Имя страницы>", "<Page name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("ПоляНастройки", "<Имя поля>", "<Field name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("НаборыДанныхСхемыКомпоновкиДанных", "<Имя элемента>", "<Item name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("НаборыДанныхМакетаКомпоновкиДанных", "<Имя элемента>", "<Item name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("ПараметрыСхемыКомпоновкиДанных", "<Имя элемента>", "<Item name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("НастройкаОтбора", "<Имя элемента отбора>", "<Filter item name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("ВариантыНастроекКомпоновкиДанных", "<Имя варианта>", "<Variant name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("ОписанияСтандартныхРеквизитов", "<Имя стандартного реквизита>", "<Standard attribute name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            inferForType("СписокПолей", "<Имя поля>", "<Field name>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        private void inferForType(String owner, String russian, String english)
        {
            Owner type = types.get(owner);
            if (type != null)
                inferProperty(type, russian, english);
        }

        private void inferProperty(Owner owner, String russian, String english)
        {
            RowKey key = new RowKey(owner.russian(), russian, Kind.PROPERTY);
            if (inferred.putIfAbsent(key, new Row(owner.russian(), owner.english(), russian, english, Kind.PROPERTY,
                owner.path())) == null)
                register(owner, russian, english, "", 0); //$NON-NLS-1$
        }

        private void register(Owner owner, String russian, String english, String platformName, int code)
        {
            Template template = new Template(platformName, code, namePattern(russian), namePattern(english));
            add(properties, owner.russian(), template);
            if (!owner.russian().equals(owner.platformName()))
                add(properties, owner.platformName(), template);
        }

        Table finish()
        {
            addExplicitIrRules();
            for (Row row : rows)
                inferred.remove(new RowKey(row.ownerRu(), row.nameRu(), row.kind()));
            rows.addAll(inferred.values());
            rows.addAll(typeNames.values());
            properties.replaceAll((owner, templates) -> List.copyOf(templates));
            return new Table(List.copyOf(rows), Map.copyOf(properties));
        }
    }

    record Table(List<Row> entries, Map<String, List<Template>> byOwner)
    {
        int rows()
        {
            return entries.size();
        }

        boolean allows(String owner, String member)
        {
            return byOwner.getOrDefault(key(owner), List.of()).stream().anyMatch(template -> template.allows(member));
        }

        private boolean matches(String owner, Property property, String member)
        {
            return byOwner.getOrDefault(key(owner), List.of()).stream().anyMatch(template ->
                !template.platformName().isEmpty() && template.platformName().equals(property.getName())
                    && (template.code() == 0 || template.code() == property.getCode()) && template.allows(member));
        }
    }

    private record Owner(String russian, String english, String platformName, String path)
    {
    }

    private record RowKey(String context, String template, Kind kind)
    {
    }

    enum Kind
    {
        PROPERTY("/properties/", "Свойство"),
        METHOD("/methods/", "Метод"),
        EVENT("/events/", "Событие"),
        FIELD("/fields/", "Поле"),
        PARAMETER("/params/", "Параметр"),
        FORM_PARAMETER("/formparams/", "Параметр формы"),
        CONSTRUCTOR("/ctors/", "Конструктор"),
        TYPE_NAME(null, "Имя типа");

        private final String path;
        private final String label;

        Kind(String path, String label)
        {
            this.path = path;
            this.label = label;
        }
    }

    record Row(String ownerRu, String ownerEn, String nameRu, String nameEn, Kind kind, String path)
    {
        String context(String language) { return localized(ownerRu, ownerEn, language); }

        String name(String language) { return localized(nameRu, nameEn, language); }

        String kindLabel() { return kind.label; }

        private static String localized(String russian, String english, String language)
        {
            return russian.isBlank() || "en".equals(language) && !english.isBlank() ? english : russian; //$NON-NLS-1$
        }
    }

    private record Template(String platformName, int code, Pattern russian, Pattern english)
    {
        boolean allows(String name)
        {
            return name == null || russian != null && russian.matcher(name).matches()
                || english != null && english.matcher(name).matches();
        }
    }
}
