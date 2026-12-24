package tormozit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.internal.text.html.HTMLPrinter;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.bsl.ui.hover.BslEObjectHoverProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPage;
import com._1c.g5.v8.dt.platform.doc.PlatformDocProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com.google.inject.Injector;

/**
 * Мост к панели «Синтакс-помощник» (вид {@code BslInfoView} бандла {@code com._1c.g5.v8.dt.bsl.ui}).
 *
 * <p><b>Почему рефлексия и почему не {@code Class.forName}.</b> Все нужные классы лежат во
 * внутренних пакетах {@code com._1c.g5.v8.dt.internal.bsl.ui.*}; наружу пакеты не экспортируются,
 * и {@code Class.forName} из нашего бандла падает с {@code ClassNotFoundException}. Классы грузятся
 * загрузчиком самого бандла — {@code Platform.getBundle(...).loadClass(...)}: он ограничения
 * экспорта не проверяет.
 *
 * <p><b>Устройство панели.</b> Она состоит из двух частей: сверху панель навигации
 * ({@code SyntaxAssistNavigationPanel} — оглавление, поиск, закладки), снизу панель описания
 * ({@code SyntaxAssistDescriptionPanel} со своим браузером). {@link #showSearch(String)} работает
 * только с верхней (переключает вкладку на «Поиск» и запускает поиск), {@link #openViewPage(Object)}
 * — только с нижней. Поэтому их можно вызывать вместе: они не перебивают друг друга.
 *
 * <p>Потребители: {@link SyntaxAssistOpenElementHandler} (команда редактора модуля) и
 * {@code PropertySheetActivePropertyHook} (пункт «Синтакс-помощник» панели «Свойства»).
 */
public final class BslSyntaxAssist
{
    private static final String BSL_UI_BUNDLE = "com._1c.g5.v8.dt.bsl.ui"; //$NON-NLS-1$
    private static final String BSL_ACTIVATOR =
        "com._1c.g5.v8.dt.bsl.ui.internal.BslActivator"; //$NON-NLS-1$
    private static final String DOC_PROVIDER =
        "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"; //$NON-NLS-1$
    private static final String VIEW_PAGE =
        "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.IBslDocumentationViewPage"; //$NON-NLS-1$
    private static final String PAGE_DESCRIPTOR =
        "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.description.DocumentationPageDescriptor"; //$NON-NLS-1$
    private static final String GROUP_DESCRIPTOR =
        "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.description.DocumentationPageGroupDescriptor"; //$NON-NLS-1$
    private static final String LANGUAGE_PROVIDER =
        "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistLanguageProvider"; //$NON-NLS-1$
    private static final String VIEW_UTIL =
        "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistViewUtil"; //$NON-NLS-1$
    private static final String DOC_UTIL =
        "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationUtil"; //$NON-NLS-1$
    private static final String VIRTUAL_TYPE_DOCS = "SyntaxHelperContext/objects/comfort/"; //$NON-NLS-1$

    /** Идентификатор вида панели «Синтакс-помощник». */
    public static final String VIEW_ID = "com._1c.g5.v8.dt.bsl.ui.view.BslInfoView"; //$NON-NLS-1$

    /** {@code BslDocumentationProvider} — Guice-синглтон, ищется один раз. */
    private static Object docProviderCache;

    private BslSyntaxAssist() {}

    /** Класс из внутреннего пакета {@code com._1c.g5.v8.dt.bsl.ui} — только его же загрузчиком. */
    public static Class<?> bslUiClass(String name)
    {
        return bundleClass(BSL_UI_BUNDLE, name);
    }

    /** Класс из внутреннего пакета чужого бандла — только его же загрузчиком. */
    public static Class<?> bundleClass(String bundleId, String name)
    {
        try
        {
            Bundle bundle = Platform.getBundle(bundleId);
            return bundle != null ? bundle.loadClass(name) : null;
        }
        catch (ClassNotFoundException e)
        {
            return null;
        }
    }

    /**
     * {@code BslDocumentationProvider} из Guice-инжектора языка BSL — того же, из которого его
     * берёт сама панель «Синтакс-помощник». У {@code BslActivator.getInjector} есть параметр языка
     * (безаргументного {@code getInjector()} в этой версии EDT нет).
     *
     * <p>Сам инжектор приводится к {@link Injector} (пакет {@code com.google.inject} нашему бандлу
     * доступен), а не вызывается рефлексией: {@code InjectorImpl} лежит во внутреннем пакете Guice,
     * и рефлексивный вызов по нему может молча не пройти. Если инжектор языка почему-либо
     * недоступен, тот же экземпляр берётся из Xtext-реестра сервисов по любому BSL-URI.
     */
    public static Object documentationProvider()
    {
        Object cached = docProviderCache;
        if (cached != null)
            return cached;
        Object provider = injected(DOC_PROVIDER);
        if (provider == null)
        {
            Class<?> providerClass = bslUiClass(DOC_PROVIDER);
            provider = providerClass != null ? providerFromXtextRegistry(providerClass) : null;
        }
        docProviderCache = provider;
        return provider;
    }

    /** Язык документации, выбранный в самой панели; при неудаче — язык среды. */
    public static String language()
    {
        Object provider = languageProvider();
        Object language = provider != null ? Global.invoke(provider, "getLanguage") : null; //$NON-NLS-1$
        if (language instanceof String text && !text.isBlank())
            return text;
        return Locale.getDefault().getLanguage();
    }

    /** Штатный UI-сервис языка, с заполненными зависимостями Guice. */
    static Object languageProvider()
    {
        return injected(LANGUAGE_PROVIDER);
    }

    /** Экземпляр из Guice-инжектора языка BSL по имени класса. */
    static Object injected(String className)
    {
        try
        {
            Class<?> targetClass = bslUiClass(className);
            Class<?> activatorClass = bslUiClass(BSL_ACTIVATOR);
            if (targetClass == null || activatorClass == null)
                return null;
            Object activator = activatorClass.getMethod("getInstance").invoke(null); //$NON-NLS-1$
            Object language = activatorClass.getField("COM__1C_G5_V8_DT_BSL_BSL").get(null); //$NON-NLS-1$
            Object injector = activator != null
                ? activatorClass.getMethod("getInjector", String.class).invoke(activator, language) //$NON-NLS-1$
                : null;
            return injector instanceof Injector guice ? guice.getInstance(targetClass) : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Запасной путь: тот же Guice-экземпляр через реестр сервисов Xtext по BSL-URI. */
    private static Object providerFromXtextRegistry(Class<?> providerClass)
    {
        IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(URI.createURI("comfort.bsl")); //$NON-NLS-1$
        return rsp != null ? rsp.get(providerClass) : null;
    }

    /**
     * Группа страниц документации для элемента модели — то, чем EDT описывает рассчитанную роль
     * слова ({@code BslDocumentationPageGroup}). Ноль страниц — роль не определилась, больше одной
     * — роль неоднозначна.
     *
     * <p>Собирается долго (читает документацию платформы) — вызывать не из потока UI.
     */
    public static Object viewDocumentationPages(EObject element)
    {
        try
        {
            Object provider = documentationProvider();
            if (provider == null || element == null)
                return null;
            return provider.getClass()
                .getMethod("getViewDocumentationPages", EObject.class, String.class) //$NON-NLS-1$
                .invoke(provider, element, language());
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Страницы группы; пустой список — если группы нет. */
    public static List<?> pagesOf(Object group)
    {
        Object pages = group != null ? Global.invoke(group, "getPages") : null; //$NON-NLS-1$
        return pages instanceof List<?> list ? list : List.of();
    }

    /**
     * Статья типа по его имени — по ссылке, которую EDT строит для типа в подсказках:
     * {@code getReferenceByTypeName} → {@code linkToPlatformDocPathAndVersion} →
     * {@code getDocByPlatformDocPath}. Так открываются и типы-объекты, и элементы языка
     * ({@code Строка}, {@code Число}), у которых коды начинаются с 100000.
     *
     * <p>Пусто — тип не разрешился или статьи нет. Читает документацию платформы — вызывать не из
     * потока UI.
     */
    static List<?> typeNamePages(String typeName, EObject context)
    {
        if (typeName == null || typeName.isBlank() || context == null)
            return List.of();
        try
        {
            Object provider = documentationProvider();
            PlatformArticleLink article = typeArticle(provider, typeName, context);
            if (article == null)
                return List.of();
            Object page = Global.invoke(provider, "getDocByPlatformDocPath", article.path(), article.version(), //$NON-NLS-1$
                language());
            return page != null ? List.of(page) : List.of();
        }
        catch (RuntimeException | LinkageError error)
        {
            return List.of();
        }
    }

    private static PlatformArticleLink typeArticle(Object provider, String typeName, EObject context)
    {
        if (provider == null || context == null)
            return null;
        Object version = Global.invoke(provider, "getVersion", context); //$NON-NLS-1$
        String href = virtualTypeHref(typeName, version);
        if (href == null)
        {
            Object reference = Global.invoke(provider, "getReferenceByTypeName", typeName, //$NON-NLS-1$
                context.eResource(), Boolean.TRUE, version, Boolean.FALSE);
            if (Global.invoke(reference, "getHref") instanceof String link) //$NON-NLS-1$
                href = link;
        }
        return platformArticleLink(href);
    }

    /** Два раздела статьи типа для наведения и боковой подсказки в {@code Тип("…")}. */
    static String typeLiteralHover(String name, IDocument document)
    {
        if (name == null || name.isBlank() || !(document instanceof IXtextDocument xtext))
            return null;
        Object documentation = documentationProvider();
        PlatformArticleLink article = ContentAssistSessionReloader.readOnlyPeekAst(xtext, resource ->
            typeArticle(documentation, name, BslNodeLookup.rootAst(resource)));
        String locale = language();
        if (article == null || !(injected(PlatformDocProvider.class.getName()) instanceof PlatformDocProvider provider))
            return null;
        PlatformDocPage page;
        try
        {
            page = provider.loadPage(article.path(), article.version(), locale);
        }
        catch (IOException ignored)
        {
            return null;
        }
        String description = page.getValue(PlatformDocPage.DESCRIPTION);
        String availability = page.getValue("availability"); //$NON-NLS-1$
        boolean russian = "ru".equals(locale); //$NON-NLS-1$
        String sections = typeSection(russian ? "Описание" : "Description", description) //$NON-NLS-1$ //$NON-NLS-2$
            + typeSection(russian ? "Доступность" : "Availability", availability); //$NON-NLS-1$ //$NON-NLS-2$
        return sections.isEmpty() ? null : IrBslHoverHtml.wrapForAssistBrowser(sections);
    }

    private static String typeSection(String title, String content)
    {
        return content == null || content.isBlank() ? "" //$NON-NLS-1$
            : "<div><b>" + title + "</b>: " + content + "</div>"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    record PlatformArticleLink(String path, Version version) {}

    static PlatformArticleLink platformArticleLink(String href)
    {
        if (href == null || href.isBlank())
            return null;
        Object pair = Global.invoke(bslUiClass(DOC_UTIL), "linkToPlatformDocPathAndVersion", href); //$NON-NLS-1$
        Object path = Global.invoke(pair, "getFirst"); //$NON-NLS-1$
        Object version = Global.invoke(pair, "getSecond"); //$NON-NLS-1$
        return path instanceof String value && !value.isBlank() && version instanceof Version platformVersion
            ? new PlatformArticleLink(value, platformVersion) : null;
    }

    static String virtualTypeName(String name)
    {
        if (name == null)
            return null;
        return switch (name.toLowerCase(java.util.Locale.ROOT))
        {
            case "anyref", "любаяссылка" -> "AnyRef"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            case "anyobject", "ссылочныйобъект" -> BslReferenceObjectType.NAME; //$NON-NLS-1$ //$NON-NLS-2$
            case "anymanager", "ссылочныйменеджер" -> BslReferenceObjectType.MANAGER_NAME; //$NON-NLS-1$ //$NON-NLS-2$
            case "domnode", "узелdom" -> "DOMNode"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            case "htmlnode", "узелhtml" -> "HTMLNode"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            case "metadataobject", "объектметаданных" -> "MetadataObject"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            default -> null;
        };
    }

    private static String virtualTypeHref(String name, Object version)
    {
        String type = virtualTypeName(name);
        if (type == null || version == null)
            return null;
        Object href = Global.invoke(bslUiClass(DOC_UTIL), "constructPlatformLink", //$NON-NLS-1$
            VIRTUAL_TYPE_DOCS + type + ".html", version); //$NON-NLS-1$
        return href instanceof String link && !link.isBlank() ? link : null;
    }

    /** Штатная ссылка BSL. Для её создания достаточно версии готовой модели, статью читаем при открытии. */
    static String virtualTypeLink(String name, EObject context)
    {
        String href = virtualTypeHref(name, context == null ? null
            : Global.invoke(documentationProvider(), "getVersion", context)); //$NON-NLS-1$
        return href == null ? null : "<a href=\"" + HTMLPrinter.convertToHTMLContent(href) + "\">" //$NON-NLS-1$ //$NON-NLS-2$
            + HTMLPrinter.convertToHTMLContent(name) + "</a>"; //$NON-NLS-1$
    }

    static IInformationControlCreator virtualTypeHoverCreator(boolean presenter)
    {
        Object service = injected(BslEObjectHoverProvider.class.getName());
        IInformationControlCreator creator = service instanceof BslEObjectHoverProvider hover
            ? presenter ? hover.getInformationPresenterControlCreator() : hover.getHoverControlCreator()
            : null;
        return creator;
    }

    /** Одно описание EDT для наведения на имя типа в комментарии и для строки автодополнения. */
    static Object virtualTypeHover(String name, IDocument document)
    {
        if (virtualTypeName(name) == null || !(document instanceof IXtextDocument xtext))
            return null;
        Object provider = documentationProvider();
        if (provider == null)
            return null;
        Object version = ContentAssistSessionReloader.readOnlyPeekAst(xtext, resource -> {
            EObject root = resource == null ? null : BslNodeLookup.rootAst(resource);
            return root == null ? null : Global.invoke(provider, "getVersion", root); //$NON-NLS-1$
        });
        String href = virtualTypeHref(name, version);
        Object group = href == null ? null : Global.invoke(provider, "getHoverDocumentationPages", href, language()); //$NON-NLS-1$
        List<?> pages = pagesOf(group);
        if (pages.isEmpty() || pages.get(0).getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
            return null;
        return hoverBrowserInput(group, null);
    }

    /** Пустая группа оставляет EDT-контрол для фонового описания свойства. */
    static Object hoverBrowserInput(Object group, String searchQuery)
    {
        try
        {
            var input = bslUiClass("com._1c.g5.v8.dt.bsl.ui.hover.BslHoverBrowserInput"); //$NON-NLS-1$
            var groupType = bslUiClass("com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.BslDocumentationPageGroup"); //$NON-NLS-1$
            if (input == null || groupType == null)
                return null;
            Object pages = group != null ? group : groupType.getConstructor(List.class, String.class)
                .newInstance(List.of(), searchQuery);
            return input.getConstructor(input, groupType, int.class).newInstance(null, pages, 0);
        }
        catch (ReflectiveOperationException | LinkageError failure)
        {
            return null;
        }
    }

    static String virtualTypeInComment(IDocument document, int offset)
    {
        if (!SmartContentAssistProcessor.isCommentAssistContext(document, offset))
            return null;
        String word = wordAt(document, offset);
        return virtualTypeName(word) == null ? null : word;
    }

    static String wordAt(IDocument document, int offset)
    {
        if (document == null)
            return null;
        try
        {
            var line = document.getLineInformationOfOffset(offset);
            String text = document.get(line.getOffset(), line.getLength());
            int position = Math.max(0, Math.min(offset - line.getOffset(), text.length()));
            int start = position;
            int end = position;
            while (start > 0 && isWordChar(text.charAt(start - 1)))
                start--;
            while (end < text.length() && isWordChar(text.charAt(end)))
                end++;
            return start < end ? text.substring(start, end) : null;
        }
        catch (BadLocationException e)
        {
            return null;
        }
    }

    private static boolean isWordChar(char symbol)
    {
        return Character.isLetterOrDigit(symbol) || symbol == '_';
    }

    /** Статьи QL берутся только из раздела языка запросов, а не из документации строки BSL. */
    static List<?> queryKeywordPages(EObject context, String keyword)
    {
        Object provider = documentationProvider();
        Object version = context == null || provider == null ? null : Global.invoke(provider, "getVersion", context); //$NON-NLS-1$
        return queryKeywordPages(provider, version, keyword);
    }

    /** То же для окон языка запросов: контекста модуля нет, версия платформы — по проекту. */
    static List<?> queryKeywordPages(IProject project, String keyword)
    {
        Object provider = documentationProvider();
        Object version = null;
        try
        {
            if (project != null && provider != null
                && Global.getField(provider, "versionSupport") instanceof IRuntimeVersionSupport support) //$NON-NLS-1$
                version = support.getRuntimeVersion(project);
        }
        catch (RuntimeException | LinkageError error)
        {
            // Версия не определилась — статей нет, поиск всё равно запустится.
        }
        return queryKeywordPages(provider, version, keyword);
    }

    private static List<?> queryKeywordPages(Object provider, Object version, String keyword)
    {
        List<Object> pages = new ArrayList<>();
        try
        {
            Object platform = Global.getField(provider, "platformDocumentationProvider"); //$NON-NLS-1$
            Object tree = version == null ? null : Global.invoke(platform, "getTree", version); //$NON-NLS-1$
            Object root = Global.invoke(tree, "getNode", "SyntaxHelperQueries/root.html"); //$NON-NLS-1$ //$NON-NLS-2$
            List<String> paths = new ArrayList<>();
            String path = switch (keyword.toUpperCase(Locale.ROOT))
            {
                // У этих конструкций заголовок статьи не совпадает с именем в запросе.
                case "ЗНАЧЕНИЕ", "VALUE" -> "ShqueryUsingPredefinedConfigurationData"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ДАТАВРЕМЯ", "DATETIME" -> "LitDate"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ТИП", "TYPE" -> "LitType"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                // В английском оглавлении: ROW и AUTORECORDNUMBER, в синтаксисе — эти имена.
                case "STRING" -> "STRING"; //$NON-NLS-1$ //$NON-NLS-2$
                case "RECORDAUTONUMBER" -> "RECORDAUTONUMBER"; //$NON-NLS-1$ //$NON-NLS-2$
                case "КАК", "AS" -> "KeyWordsAS"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ИЗ", "FROM" -> "FromStatement"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ГДЕ", "WHERE" -> "WhereStatement"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ПОМЕСТИТЬ", "INTO" -> "INTO"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "СГРУППИРОВАТЬ", "GROUP" -> "GROUPStatement"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ИМЕЮЩИЕ", "HAVING" -> "aggregate_function_values_restrictions.html"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "УПОРЯДОЧИТЬ", "ORDER" -> "ORDERBYSection"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ОБЪЕДИНИТЬ", "UNION", "ВСЕ", "ALL" -> "UNIONSection"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                case "ИНДЕКСИРОВАТЬ", "INDEX" -> "INDEXBY"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ИТОГИ", "TOTALS" -> "query_totals.html"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ОБЩИЕ", "OVERALL" -> "overall_totals.html"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ДЛЯ", "FOR", "ИЗМЕНЕНИЯ", "UPDATE" -> "FORUPDATEStatement"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                case "СОЕДИНЕНИЕ", "JOIN", "ВНЕШНЕЕ", "OUTER" -> "JOIN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                case "ВНУТРЕННЕЕ", "INNER" -> "INNERJOIN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ЛЕВОЕ", "LEFT" -> "LEFTJOIN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ПРАВОЕ", "RIGHT" -> "RIGHTJOIN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ПОЛНОЕ", "FULL" -> "FULLJOIN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ВЫБОР", "CASE", "КОГДА", "WHEN", "ТОГДА", "THEN", "ИНАЧЕ", "ELSE", "КОНЕЦ", "END" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$ //$NON-NLS-9$ //$NON-NLS-10$
                    -> "query_select.html"; //$NON-NLS-1$
                case "ВЫРАЗИТЬ", "CAST" -> "query_cast.html"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "И", "AND", "ИЛИ", "OR", "НЕ", "NOT" -> "OperationLogCompare"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$
                case "В", "IN" -> "CompareB"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ЕСТЬ", "IS" -> "IS_NULL"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ПОДОБНО", "LIKE", "СПЕЦСИМВОЛ", "ESCAPE" -> "LIKE"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                case "МЕЖДУ", "BETWEEN" -> "BETWEEN"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                case "ССЫЛКА", "REFS" -> "REFS"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                default -> null;
            };
            if (path != null)
                paths.add("SyntaxHelperQueries/" + path); //$NON-NLS-1$
            else
                collectQueryKeywordPaths(root, keyword, paths);
            for (String found : paths)
            {
                Object page = Global.invoke(provider, "getDocByPlatformDocPath", found, version, language()); //$NON-NLS-1$
                if (page != null)
                    pages.add(page);
            }
        }
        catch (RuntimeException | LinkageError error)
        {
        }
        return pages;
    }

    private static void collectQueryKeywordPaths(Object node, String keyword, List<String> paths)
    {
        if (node == null)
            return;
        Object path = Global.invoke(node, "getPath"); //$NON-NLS-1$
        if (path instanceof String text && text.startsWith("SyntaxHelperQueries/") //$NON-NLS-1$
            && (keyword.equalsIgnoreCase((String) Global.invoke(node, "getName", "ru")) //$NON-NLS-1$ //$NON-NLS-2$
                || keyword.equalsIgnoreCase((String) Global.invoke(node, "getName", "en")))) //$NON-NLS-1$ //$NON-NLS-2$
            paths.add(text);
        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        if (children instanceof Collection<?> collection)
            for (Object child : collection)
                collectQueryKeywordPaths(child, keyword, paths);
    }

    /** Поисковый запрос, который EDT сопоставил группе; может быть {@code null}. */
    public static String searchQueryOf(Object group)
    {
        Object query = group != null ? Global.invoke(group, "getSearchQuery") : null; //$NON-NLS-1$
        return query instanceof String text ? text : null;
    }

    /** Показывает панель и возвращает её ({@code SyntaxAssistView}); {@code null} — не открылась. */
    public static Object showView()
    {
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            // Из модального окна запроса активного окна среды нет — берём первое.
            if (window == null && PlatformUI.getWorkbench().getWorkbenchWindows().length > 0)
                window = PlatformUI.getWorkbench().getWorkbenchWindows()[0];
            IWorkbenchPage page = window != null ? window.getActivePage() : null;
            if (page != null)
                page.showView(VIEW_ID);
            Class<?> utilClass = bslUiClass(VIEW_UTIL);
            return utilClass != null
                ? utilClass.getMethod("showOrGetShowedView").invoke(null) : null; //$NON-NLS-1$
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Поиск в верхней части панели (вкладка «Поиск» панели навигации). */
    public static void showSearch(String query)
    {
        if (query == null || query.isBlank())
            return;
        try
        {
            Class<?> utilClass = bslUiClass(VIEW_UTIL);
            if (utilClass != null)
                utilClass.getMethod("showSearch", String.class).invoke(null, query); //$NON-NLS-1$
        }
        catch (Exception e)
        {
        }
    }

    /**
     * Загружает готовую страницу ({@code IBslDocumentationViewPage}) в нижнюю часть панели.
     *
     * @return {@code true}, если страница отдана браузеру панели описания.
     */
    public static boolean openViewPage(Object viewPage)
    {
        Object descriptor = pageDescriptor(viewPage);
        return descriptor != null && openDescriptor(descriptor);
    }

    /** Дескриптор одной страницы для браузера панели описания. */
    public static Object pageDescriptor(Object viewPage)
    {
        try
        {
            Object docProvider = documentationProvider();
            Class<?> descriptorClass = bslUiClass(PAGE_DESCRIPTOR);
            if (viewPage == null || docProvider == null || descriptorClass == null)
                return null;
            return descriptorClass.getConstructor(bslUiClass(VIEW_PAGE), bslUiClass(DOC_PROVIDER))
                .newInstance(viewPage, docProvider);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Дескриптор группы страниц — та самая страница EDT «Неоднозначность» / «Ничего не найдено»
     * со списком найденных ролей.
     */
    public static Object pageGroupDescriptor(List<?> pages, String searchQuery)
    {
        try
        {
            Object docProvider = documentationProvider();
            Class<?> descriptorClass = bslUiClass(GROUP_DESCRIPTOR);
            if (docProvider == null || descriptorClass == null)
                return null;
            return descriptorClass
                .getConstructor(List.class, bslUiClass(DOC_PROVIDER), String.class)
                .newInstance(pages, docProvider, searchQuery);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Открывает дескриптор в браузере нижней части панели. */
    public static boolean openDescriptor(Object descriptor)
    {
        return openDescriptor(showView(), descriptor);
    }

    /** Загружает статью рядом с панелью результатов, сохраняя фокус на списке. */
    static boolean openPlatformArticle(IWorkbenchPage workbenchPage, String path, Version version, String language,
        List<String> typeNames)
    {
        Object page = Global.invoke(documentationProvider(), "getDocByPlatformDocPath", path, version, language); //$NON-NLS-1$
        Object descriptor = pageDescriptor(page);
        if (descriptor == null)
            return false;
        try
        {
            Object view = workbenchPage.showView(VIEW_ID, null, IWorkbenchPage.VIEW_VISIBLE);
            Object browser = descriptionBrowser(view);
            if (browser == null)
                return false;
            SyntaxAssistHook.registerTypeHighlights(browser, descriptor, typeNames);
            return Global.invokeVoid(browser, "openPage", descriptor); //$NON-NLS-1$
        }
        catch (PartInitException error)
        {
            return false;
        }
    }

    private static boolean openDescriptor(Object view, Object descriptor)
    {
        Object browser = descriptionBrowser(view);
        if (browser == null || descriptor == null)
            return false;
        return Global.invokeVoid(browser, "openPage", descriptor); //$NON-NLS-1$
    }

    private static Object descriptionBrowser(Object view)
    {
        Object panel = view != null ? Global.invoke(view, "getDescriptionPanel") : null; //$NON-NLS-1$
        return panel != null ? Global.invoke(panel, "getBrowser") : null; //$NON-NLS-1$
    }

    /**
     * Элемент модели по смещению в документе модуля — то же, чем EDT определяет роль слова
     * (переменная, метод объекта, тип и т.п.). Смещение — <b>модельное</b> (из
     * {@code ITextViewer.getSelectedRange()}), не виджетное.
     *
     * <p>Внутри читает документ, поэтому вызывать не из потока UI.
     */
    public static EObject elementAt(IXtextDocument xtextDocument, int offset)
    {
        try
        {
            Class<?> utilClass = bslUiClass(DOC_UTIL);
            if (utilClass == null || xtextDocument == null)
                return null;
            Object element = utilClass
                .getMethod("getEObjectByXtextDocumentAndOffset", IXtextDocument.class, int.class) //$NON-NLS-1$
                .invoke(null, xtextDocument, offset);
            return element instanceof EObject eObject ? eObject : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
