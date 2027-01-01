package tormozit;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ProjectScope;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

/**
 * Общие настройки плагина Comfort (не только content assist).
 */
public final class ComfortSettings
{
    /** Имя проектного файла .settings/comfort.prefs; не связано с id бандла. */
    public static final String PROJECT_PREFERENCE_QUALIFIER = "comfort"; //$NON-NLS-1$

    /**
     * Переносит прежний .settings/tormozit.prefs без перезаписи уже новых значений.
     * Старый файл очищается только после успешного сохранения нового.
     */
    public static synchronized IEclipsePreferences projectPreferences(IProject project) throws BackingStoreException
    {
        ProjectScope scope = new ProjectScope(project);
        IEclipsePreferences current = scope.getNode(PROJECT_PREFERENCE_QUALIFIER);
        IEclipsePreferences legacy = scope.getNode(Activator.PLUGIN_ID);
        if (legacy.keys().length == 0 && legacy.childrenNames().length == 0)
            return current;
        copyMissingProjectPreferences(legacy, current);
        current.flush();
        legacy.clear();
        for (String child : legacy.childrenNames())
            legacy.node(child).removeNode();
        legacy.flush();
        return current;
    }

    private static void copyMissingProjectPreferences(Preferences source, Preferences target)
            throws BackingStoreException
    {
        for (String key : source.keys())
            if (target.get(key, null) == null)
                target.put(key, source.get(key, "")); //$NON-NLS-1$
        for (String child : source.childrenNames())
            copyMissingProjectPreferences(source.node(child), target.node(child));
    }

    /**
     * Ключ булевой настройки «Улучшать списки» (имя ключа исторически осталось прежним).
     * Управляет заменой фильтров по подстроке в списках (навигатор, список баз, панель
     * «Индексирование Git» — {@link GitStagingFilterHook} — и т.д.), а также доработками панели
     * глобального поиска ({@link ConfigSearchResultsHook}, issue #79) и поиска по файлам
     * ({@link FileSearchResultsHook}).
     */
    public static final String PREF_REPLACE_LIST_FILTERS = "comfort.replaceListFilters"; //$NON-NLS-1$

    /**
     * Ключ: заслонка обновлений панели «Проблемы конфигурации».
     * Включена — список не перестраивается, пока не изменились проблемы текущей области.
     * Выключена — каждое изменение маркеров проекта сразу идёт в панель, как в EDT.
     */
    public static final String PREF_PROBLEM_VIEW_UPDATE_GATE = "comfort.problemView.updateGate"; //$NON-NLS-1$

    /** Заслонка обновлений панели проблем выключена по умолчанию. */
    public static final boolean DEFAULT_PROBLEM_VIEW_UPDATE_GATE = false;

    /** Ключ: общий отладочный журнал ({@link GlobalLogView}). */
    public static final String PREF_DEBUG_LOG = "comfort.debugLog"; //$NON-NLS-1$

    /**
     * Ключ: запись стеков при зависаниях UI ({@link UiStallSampler}). Не переживает перезапуск
     * и сам выключается через минуту — при старте плагина сбрасывается.
     */
    public static final String PREF_RECORD_STALL_STACKS = "comfort.recordStallStacks"; //$NON-NLS-1$

    /** Ключ: автопрокрутка журнала к последней строке ({@link GlobalLogView}). */
    public static final String PREF_LOG_AUTOSCROLL = "comfort.log.autoscroll"; //$NON-NLS-1$

    /** Устаревший ключ; читается при миграции настроек. */
    private static final String PREF_CONTENT_ASSIST_LOG_LEGACY = "comfort.contentAssistLog"; //$NON-NLS-1$

    /** Время последней проверки обновления (мс с эпохи). */
    public static final String PREF_LAST_UPDATE_CHECK_MS = "comfort.update.lastCheckMs"; //$NON-NLS-1$

    /** Кэш: актуальная версия на сайте обновления. */
    public static final String PREF_LATEST_VERSION = "comfort.update.latestVersion"; //$NON-NLS-1$

    /** Кэш: дата публикации актуальной версии. */
    public static final String PREF_LATEST_VERSION_DATE = "comfort.update.latestVersionDate"; //$NON-NLS-1$

    /** Версия, о которой уже показано уведомление. */
    public static final String PREF_LAST_NOTIFIED_VERSION = "comfort.update.lastNotifiedVersion"; //$NON-NLS-1$

    /** Значение «Заменять фильтры в списках» по умолчанию. */
    public static final boolean DEFAULT_REPLACE_LIST_FILTERS = true;

    /**
     * Ключ: включена ли динамическая группировка общих модулей в навигаторе по имени/суффиксу
     * (issue #117). Чисто визуально, ничего не хранится — см. {@link CommonModuleGrouping}.
     */
    public static final String PREF_GROUP_COMMON_MODULES_ENABLED = "comfort.navigator.groupCommonModules.enabled"; //$NON-NLS-1$

    /**
     * Ключ: набор 1 комбинируемых суффиксов (через запятую). Элементы могут идти цепочкой
     * в любом количестве; см. {@link CommonModuleGrouping}.
     */
    public static final String PREF_GROUP_COMMON_MODULES_SUFFIXES_1 =
            "comfort.navigator.groupCommonModules.suffixes1"; //$NON-NLS-1$

    /**
     * Ключ: набор 2 комбинируемых суффиксов (через запятую). Не более одного элемента из набора
     * в хвосте имени, в любой позиции относительно элементов набора 1.
     */
    public static final String PREF_GROUP_COMMON_MODULES_SUFFIXES_2 =
            "comfort.navigator.groupCommonModules.suffixes2"; //$NON-NLS-1$

    /** Группировка общих модулей выключена по умолчанию (opt-in). */
    public static final boolean DEFAULT_GROUP_COMMON_MODULES_ENABLED = false;

    /** Набор 1 по умолчанию — контекстные/режимные суффиксы соглашения 1С. */
    public static final String DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_1 =
            "Клиент,Сервер,ПовтИсп,ВызовСервера,Вызова,Кэш,Глобальный"; //$NON-NLS-1$

    /** Набор 2 по умолчанию — роль модуля в семействе (не более одного в хвосте). */
    public static final String DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_2 =
            "Переопределяемый,Изменяемый,Служебный,Локализация"; //$NON-NLS-1$

    /**
     * Ключ: алфавитный порядок непосредственных детей верхнего узла «Общие» конфигурации
     * в навигаторе (Общие модули, Общие реквизиты, Роли и т.п.; issue #550), вместо
     * захардкоженного в EDT порядка. Подчинён {@link #PREF_REPLACE_LIST_FILTERS} —
     * см. {@link CommonNodeAlphabeticSorter}.
     */
    public static final String PREF_ALPHABETIC_COMMON_NODE_ENABLED =
            "comfort.navigator.alphabeticCommonNode.enabled"; //$NON-NLS-1$

    /** Алфавитный порядок узла «Общие» выключен по умолчанию (opt-in). */
    public static final boolean DEFAULT_ALPHABETIC_COMMON_NODE_ENABLED = false;

    /** Ключ: алфавитный порядок методов в деревьях сравнения и объединения модулей (#1033). */
    public static final String PREF_ALPHABETIC_METHODS_ENABLED =
            "comfort.compare.alphabeticMethods.enabled"; //$NON-NLS-1$

    public static final boolean DEFAULT_ALPHABETIC_METHODS_ENABLED = false;

    /**
     * Ключ: вкладки редактора объекта метаданных списком слева,
     * если вкладок больше 10 ({@link MdEditorTabsHook}).
     */
    public static final String PREF_MD_EDITOR_VERTICAL_TABS = "comfort.mdEditor.verticalTabs"; //$NON-NLS-1$

    /**
     * Ключ: запоминаемый проект в поле «Проект» окна «Экспортировать параметры»
     * ({@code ComfortPreferencesExportPage}).
     */
    public static final String PREF_PREFERENCES_EXPORT_LAST_PROJECT = "comfort.preferencesExport.lastProject"; //$NON-NLS-1$

    /**
     * Ключ: запоминаемые пометки списка «Проекты приёмники» окна «Импортировать параметры»
     * ({@code ComfortPreferencesImportPage}) — имена проектов через запятую.
     */
    public static final String PREF_PREFERENCES_IMPORT_TARGET_PROJECTS = "comfort.preferencesImport.targetProjects"; //$NON-NLS-1$

    /**
     * Ключ: запоминаемое положение перетаскиваемого разделителя между списком «Проекты
     * приёмники» и деревом категорий в окне «Импортировать параметры» — вес верхней части
     * (0–100, {@code SashForm.getWeights()}/{@code setWeights()} нормализует сами).
     */
    public static final String PREF_PREFERENCES_IMPORT_SASH_WEIGHT = "comfort.preferencesImport.sashWeight"; //$NON-NLS-1$

    public static final int DEFAULT_PREFERENCES_IMPORT_SASH_WEIGHT = 30;

    /**
     * Ключи: запоминаемые пометки категорий (id через запятую) и флажка «Экспортировать/
     * импортировать всё» в окнах «Экспортировать/импортировать параметры»
     * ({@code ComfortPreferencesExportPage}/{@code ComfortPreferencesImportPage}).
     */
    public static final String PREF_PREFERENCES_EXPORT_CHECKED_CATEGORIES = "comfort.preferencesExport.checkedCategories"; //$NON-NLS-1$

    public static final String PREF_PREFERENCES_EXPORT_TRANSFER_ALL = "comfort.preferencesExport.transferAll"; //$NON-NLS-1$

    public static final String PREF_PREFERENCES_IMPORT_CHECKED_CATEGORIES = "comfort.preferencesImport.checkedCategories"; //$NON-NLS-1$

    public static final String PREF_PREFERENCES_IMPORT_TRANSFER_ALL = "comfort.preferencesImport.transferAll"; //$NON-NLS-1$

    /** Вертикальные вкладки выключены по умолчанию. */
    public static final boolean DEFAULT_MD_EDITOR_VERTICAL_TABS = false;

    /**
     * Ключ: цвет подсветки вхождений smart-фильтра (хранятся RGB светлой темы, строка "R,G,B").
     * В тёмной теме при отображении пересчитывается формулой {@link SmartMatchHighlight}.
     */
    public static final String PREF_FILTER_MATCH_COLOR = "comfort.filterMatch.color"; //$NON-NLS-1$

    /** Цвет фильтра по умолчанию — RGB(150,0,0) в координатах светлой темы. */
    public static final String DEFAULT_FILTER_MATCH_COLOR = "150,0,0"; //$NON-NLS-1$

    /** «Вести журнал» выключен по умолчанию. */
    public static final boolean DEFAULT_DEBUG_LOG = false;

    /** Автопрокрутка журнала включена по умолчанию. */
    public static final boolean DEFAULT_LOG_AUTOSCROLL = true;

    /** Префикс ключа «Авто» (автоподключение ИР) per infobase UUID. */
    public static final String PREF_IR_AUTO_CONNECT_PREFIX = "comfort.ir.autoConnect."; //$NON-NLS-1$

    /** Автоподключение ИР выключено по умолчанию. */
    public static final boolean DEFAULT_IR_AUTO_CONNECT = false;

    /** Префикс ключа «Динамическое автообновление ИР» per infobase UUID. */
    public static final String PREF_IR_DYNAMIC_AUTO_UPDATE_PREFIX = "comfort.ir.dynamicAutoUpdate."; //$NON-NLS-1$

    /** Динамическое автообновление включено по умолчанию. */
    public static final boolean DEFAULT_IR_DYNAMIC_AUTO_UPDATE = true;

    /** Ключ: закрытие независимого окна инспектора (F9) при клике вне окна. */
    public static final String PREF_DEBUG_INSPECTOR_AUTO_CLOSE = "comfort.debug.inspectorAutoClose"; //$NON-NLS-1$

    /** Закрытие независимого инспектора включено по умолчанию. */
    public static final boolean DEFAULT_DEBUG_INSPECTOR_AUTO_CLOSE = true;

    /** Ключ: автоматические доработки штатных окон отладки (инспектор, «Переменные»). */
    public static final String PREF_IMPROVE_DEBUGGER_WINDOWS = "comfort.debug.improveWindows"; //$NON-NLS-1$

    /** Автодоработки отладчика включены по умолчанию. */
    public static final boolean DEFAULT_IMPROVE_DEBUGGER_WINDOWS = true;

    // ---- Platform runtime installations ----

    /**
     * Ключ: подавлять требование ЕДТ по минимальной сборке платформы в рамках каждого
     * релиза (см. {@link PlatformMinBuildRequirementHook}). Совместимость по релизам
     * платформы (major.minor) не отключается — только требование сборки внутри уже
     * поддерживаемого релиза.
     */
    public static final String PREF_SUPPRESS_MIN_PLATFORM_BUILD = "comfort.platform.suppressMinBuild"; //$NON-NLS-1$

    /** Подавление требования минимальной сборки выключено по умолчанию. */
    public static final boolean DEFAULT_SUPPRESS_MIN_PLATFORM_BUILD = false;

    // ---- Контроль ссылок метаданных в ключевых операциях ----

    /**
     * Ключ: проверять битые ссылки метаданных и достижимость файлов в операциях Git (фиксация,
     * замена на HEAD-ревизию, удаление файла — {@link GitStagingViewHook}) и сравнения конфигураций
     * (запуск сравнения — {@link MdReachability}, объединение — {@link CompareConfigMenuHook}).
     */
    public static final String PREF_CONTROL_MD_REFERENCES = "comfort.metadata.controlReferencesInKeyOperations"; //$NON-NLS-1$

    /** Контроль ссылок метаданных в ключевых операциях включён по умолчанию. */
    public static final boolean DEFAULT_CONTROL_MD_REFERENCES = true;

    // ---- Вопрос о проблемах конфигурации перед запуском клиента ----

    /**
     * Ключ: минимальная критичность проблемы, о которой спрашивают перед запуском клиента
     * (см. {@link LaunchSaveDirtyEditorsHook}). Значение — имя элемента
     * {@code MarkerSeverity}; учитываются эта критичность и все более серьёзные.
     */
    public static final String PREF_LAUNCH_ERRORS_MIN_SEVERITY = "comfort.launch.errorsMinSeverity"; //$NON-NLS-1$

    /** По умолчанию спрашиваем о проблемах критичности «Критическая» и серьёзнее. */
    public static final String DEFAULT_LAUNCH_ERRORS_MIN_SEVERITY = "CRITICAL"; //$NON-NLS-1$

    // ---- Server call highlighting ----

    /** Ключ: включена ли подсветка серверных вызовов в редакторе BSL. */
    public static final String PREF_SERVER_CALL_HIGHLIGHTING_ENABLED = "comfort.serverCallHighlighting.enabled"; //$NON-NLS-1$

    /**
     * Ключ: цвет подсветки серверных вызовов (RGB светлой темы, строка "R,G,B").
     * В тёмной теме при отображении — {@link SmartMatchHighlight#toEffectiveRgb}.
     */
    public static final String PREF_SERVER_CALL_HIGHLIGHTING_COLOR = "comfort.serverCallHighlighting.color"; //$NON-NLS-1$

    /**
     * Ключ: цвет серверных вызовов "с контекстом" (&НаСервере); хранение/пересчёт как у
     * {@link #PREF_SERVER_CALL_HIGHLIGHTING_COLOR}.
     */
    public static final String PREF_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR =
        "comfort.serverCallHighlighting.contextColor"; //$NON-NLS-1$

    /** Подсветка серверных вызовов включена по умолчанию. */
    public static final boolean DEFAULT_SERVER_CALL_HIGHLIGHTING_ENABLED = true;

    /** Цвет серверных вызовов по умолчанию — тёмно-красный RGB(150,0,0). */
    public static final String DEFAULT_SERVER_CALL_HIGHLIGHTING_COLOR = "150,0,0"; //$NON-NLS-1$

    /** Цвет серверных вызовов "с контекстом" по умолчанию — красный RGB(200,0,0). */
    public static final String DEFAULT_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR = "200,0,0"; //$NON-NLS-1$

    // ---- Implicit variable highlighting ----

    /** Ключ: включена ли подсветка создаваемых переменных. */
    public static final String PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED =
        "comfort.implicitVariableHighlighting.enabled"; //$NON-NLS-1$

    /**
     * Ключ: цвет подсветки создаваемых переменных (RGB светлой темы, строка "R,G,B").
     * В тёмной теме при отображении — {@link ThemeAwareColors#toEffectiveRgb}.
     */
    public static final String PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR =
        "comfort.implicitVariableHighlighting.color"; //$NON-NLS-1$

    /** Подсветка создаваемых переменных включена по умолчанию. */
    public static final boolean DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED = true;

    /** Цвет создаваемых переменных по умолчанию — RGB(0,80,80). */
    public static final String DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR = "0,80,80"; //$NON-NLS-1$

    // ---- Query text highlighting in string literals ----

    /** Ключ: синтаксическая раскраска текстов запросов в строковых литералах модуля. */
    public static final String PREF_QUERY_LITERAL_HIGHLIGHTING_ENABLED =
        "comfort.queryLiteralHighlighting.enabled"; //$NON-NLS-1$

    /** Раскраска запросов в литералах включена по умолчанию. */
    public static final boolean DEFAULT_QUERY_LITERAL_HIGHLIGHTING_ENABLED = true;

    /** Полный комментарий без описаний, полученных из имён. */
    public static final String PREF_ECONOMICAL_METHOD_COMMENT = "comfort.methodComment.economical"; //$NON-NLS-1$
    public static final boolean DEFAULT_ECONOMICAL_METHOD_COMMENT = true;

    public static final String PREF_OPENING_VALIDATION_MIN_LINES = "comfort.openingValidation.minLines"; //$NON-NLS-1$
    public static final int DEFAULT_OPENING_VALIDATION_MIN_LINES = 10_000;

    public static final String PREF_SAVE_VALIDATION_MAX_RELATED_METHODS = "comfort.saveValidation.maxRelatedMethods"; //$NON-NLS-1$
    public static final int DEFAULT_SAVE_VALIDATION_MAX_RELATED_METHODS = 50;
    public static final String PREF_SAVE_VALIDATION_MAX_RELATED_MODULES = "comfort.saveValidation.maxRelatedModules"; //$NON-NLS-1$
    public static final int DEFAULT_SAVE_VALIDATION_MAX_RELATED_MODULES = 10;
    public static final String PREF_AUTOMATIC_VALIDATION_PROBLEM_NOTIFICATION =
        "comfort.automaticValidation.problemNotification"; //$NON-NLS-1$
    public static final boolean DEFAULT_AUTOMATIC_VALIDATION_PROBLEM_NOTIFICATION = true;

    // ---- Bracket content hint ----

    /** Ключ: включён ли показ содержимого открывающей конструкции у закрывающей. */
    public static final String PREF_BRACKET_CONTENT_HINT_ENABLED = "comfort.bracketContentHint.enabled"; //$NON-NLS-1$

    /** Ключ: минимальное число видимых строк между конструкциями для показа подсказки. */
    public static final String PREF_BRACKET_CONTENT_HINT_MIN_LINES = "comfort.bracketContentHint.minLines"; //$NON-NLS-1$

    /** Показ подсказки выключен по умолчанию. */
    public static final boolean DEFAULT_BRACKET_CONTENT_HINT_ENABLED = false;

    /** Минимальное число строк по умолчанию — 50. */
    public static final int DEFAULT_BRACKET_CONTENT_HINT_MIN_LINES = 50;

    /** Уведомлять о завершении ответа в чате без фокуса ввода. */
    public static final String PREF_NAPARNIK_REPLY_NOTIFICATION = "comfort.naparnik.replyNotification"; //$NON-NLS-1$
    public static final boolean DEFAULT_NAPARNIK_REPLY_NOTIFICATION = true;

    // ---- Naparnik row in content assist ----

    /** Ключ: строка с предложением 1С:Напарника наверху списка автодополнения. */
    public static final String PREF_NAPARNIK_ASSIST_ROW_ENABLED = "comfort.naparnikAssistRow.enabled"; //$NON-NLS-1$

    /** По умолчанию выключено: каждое открытие списка — запрос к серверу Напарника. */
    public static final boolean DEFAULT_NAPARNIK_ASSIST_ROW_ENABLED = false;

    /** Ключ: в подписи метода в списке автодополнения вместо имён параметров — их число (issue #877). */
    public static final String PREF_COLLAPSE_ASSIST_PARAMS = "comfort.assist.collapseParams"; //$NON-NLS-1$

    public static final boolean DEFAULT_COLLAPSE_ASSIST_PARAMS = true;

    /** Ключ: пауза перед обновлением боковой подсказки списка автодополнения при смене строки, мс. */
    public static final String PREF_ASSIST_SIDE_HINT_DELAY = "comfort.assist.sideHintDelay"; //$NON-NLS-1$

    /** Пауза боковой подсказки по умолчанию — 300 мс (штатно в EDT 500 мс). */
    public static final int DEFAULT_ASSIST_SIDE_HINT_DELAY = 300;

    /** Наибольшая допустимая пауза боковой подсказки, мс. */
    public static final int MAX_ASSIST_SIDE_HINT_DELAY = 1000;

    // ---- Compile context status field ----

    /** Ключ: ширина индикатора условий компиляции в строке состояния, в символах; 0 — не показывать. */
    public static final String PREF_COMPILE_CONTEXT_STATUS_WIDTH = "comfort.compileContextStatus.width"; //$NON-NLS-1$

    /** Ширина индикатора условий компиляции по умолчанию — 20 символов. */
    public static final int DEFAULT_COMPILE_CONTEXT_STATUS_WIDTH = 20;

    // ---- Auto-collapsed regions ----

    /** Ключ: имена областей (#Область), сворачиваемых при открытии модуля, через запятую. */
    public static final String PREF_AUTO_COLLAPSE_REGIONS = "comfort.autoCollapseRegions"; //$NON-NLS-1$

    /** По умолчанию ничего не сворачивается. */
    public static final String DEFAULT_AUTO_COLLAPSE_REGIONS = ""; //$NON-NLS-1$

    public static final String PREF_FOLD_BATCH_QUERIES = "comfort.folding.batchQueries"; //$NON-NLS-1$
    public static final String PREF_FOLD_TEXT_LITERALS = "comfort.folding.textLiterals"; //$NON-NLS-1$
    public static final String PREF_FOLD_TEXT_LITERALS_INITIALLY = "comfort.folding.textLiteralsInitially"; //$NON-NLS-1$
    static final int LARGE_TEXT_LITERAL_MIN_LINES = 20;

    /** Новые группы включены по умолчанию, но не сворачиваются автоматически. */
    public static boolean isLiteralFoldingEnabled(String key)
    {
        ComfortSettings settings = instance;
        return settings == null || settings.preferenceStore.getBoolean(key);
    }

    public static boolean isTextLiteralInitiallyFolded()
    {
        ComfortSettings settings = instance;
        return settings != null && settings.preferenceStore.getBoolean(PREF_FOLD_TEXT_LITERALS_INITIALLY);
    }

    // ---- Indent guides (направляющие отступов) ----

    /** Префикс ключей направляющих отступов. */
    public static final String PREF_INDENT_GUIDE_KEY = "comfort.indentGuide."; //$NON-NLS-1$

    /** Суффикс ключа цвета для тёмной темы. */
    public static final String PREF_INDENT_GUIDE_DARK_SUFFIX = ".dark"; //$NON-NLS-1$

    /** Ключ: включены ли направляющие отступов. */
    public static final String PREF_INDENT_GUIDE_ENABLED = PREF_INDENT_GUIDE_KEY + "enabled"; //$NON-NLS-1$

    /** Ключ: прозрачность линии (0–255). */
    public static final String PREF_INDENT_GUIDE_LINE_ALPHA = PREF_INDENT_GUIDE_KEY + "lineAlpha"; //$NON-NLS-1$

    /** Ключ: стиль линии SWT (LINE_SOLID …). */
    public static final String PREF_INDENT_GUIDE_LINE_STYLE = PREF_INDENT_GUIDE_KEY + "lineStyle"; //$NON-NLS-1$

    /** Ключ: толщина линии в пикселях. */
    public static final String PREF_INDENT_GUIDE_LINE_WIDTH = PREF_INDENT_GUIDE_KEY + "lineWidth"; //$NON-NLS-1$

    /** Ключ: горизонтальный сдвиг линии в пикселях. */
    public static final String PREF_INDENT_GUIDE_LINE_SHIFT = PREF_INDENT_GUIDE_KEY + "lineShift"; //$NON-NLS-1$

    /** Ключ: цвет линии в светлой теме (RGB «r,g,b»). */
    public static final String PREF_INDENT_GUIDE_LINE_COLOR = PREF_INDENT_GUIDE_KEY + "lineColor"; //$NON-NLS-1$

    /** Ключ: цвет линии в тёмной теме. */
    public static final String PREF_INDENT_GUIDE_LINE_COLOR_DARK =
        PREF_INDENT_GUIDE_LINE_COLOR + PREF_INDENT_GUIDE_DARK_SUFFIX;

    /** Ключ: рисовать направляющую на первой колонке. */
    public static final String PREF_INDENT_GUIDE_DRAW_LEAD_EDGE =
        PREF_INDENT_GUIDE_KEY + "drawLeadEdge"; //$NON-NLS-1$

    /** Ключ: рисовать направляющие на пустых строках. */
    public static final String PREF_INDENT_GUIDE_DRAW_BLANK_LINE =
        PREF_INDENT_GUIDE_KEY + "drawBlankLine"; //$NON-NLS-1$

    /** Ключ: рисовать в теле блочных комментариев C-стиля. */
    public static final String PREF_INDENT_GUIDE_DRAW_COMMENT_BLOCK =
        PREF_INDENT_GUIDE_KEY + "drawCommentBlock"; //$NON-NLS-1$

    /**
     * Ключ: исключённые content type id через «|»
     * (неотмеченные в дереве на странице настроек).
     */
    public static final String PREF_INDENT_GUIDE_CONTENT_TYPES =
        PREF_INDENT_GUIDE_KEY + "contentTypes"; //$NON-NLS-1$

    /** Направляющие включены по умолчанию. */
    public static final boolean DEFAULT_INDENT_GUIDE_ENABLED = true;

    /** Прозрачность по умолчанию. */
    public static final int DEFAULT_INDENT_GUIDE_LINE_ALPHA = 50;

    /** Стиль линии по умолчанию — сплошная. */
    public static final int DEFAULT_INDENT_GUIDE_LINE_STYLE = org.eclipse.swt.SWT.LINE_SOLID;

    /** Толщина по умолчанию. */
    public static final int DEFAULT_INDENT_GUIDE_LINE_WIDTH = 1;

    /** Сдвиг по умолчанию. */
    public static final int DEFAULT_INDENT_GUIDE_LINE_SHIFT = 2;

    /** Цвет в светлой теме по умолчанию. */
    public static final String DEFAULT_INDENT_GUIDE_LINE_COLOR = "0,0,0"; //$NON-NLS-1$

    /** Цвет в тёмной теме по умолчанию. */
    public static final String DEFAULT_INDENT_GUIDE_LINE_COLOR_DARK = "192,192,192"; //$NON-NLS-1$

    /** Первая колонка выключена по умолчанию. */
    public static final boolean DEFAULT_INDENT_GUIDE_DRAW_LEAD_EDGE = false;

    /** Пустые строки включены по умолчанию. */
    public static final boolean DEFAULT_INDENT_GUIDE_DRAW_BLANK_LINE = true;

    /** Блочные комментарии выключены по умолчанию. */
    public static final boolean DEFAULT_INDENT_GUIDE_DRAW_COMMENT_BLOCK = false;

    /** Исключений по типам содержимого по умолчанию нет. */
    public static final String DEFAULT_INDENT_GUIDE_CONTENT_TYPES = ""; //$NON-NLS-1$

    // ---- Ctrl+клик в текстовых полях ----

    /**
     * Ключ: Ctrl+клик выделяет слово под курсором, если оно ещё не выделено
     * (см. {@link TextEditorCtrlClickSelectWordHook}).
     */
    public static final String PREF_CTRL_CLICK_SELECT_WORD = "comfort.editor.ctrlClickSelectWord"; //$NON-NLS-1$

    /** Выделение слова по Ctrl+клику включено по умолчанию. */
    public static final boolean DEFAULT_CTRL_CLICK_SELECT_WORD = true;

    /**
     * Ключ: ускоренный переход по ячейкам табличного документа — перерисовка только старого и
     * нового места выделения (см. {@code MoxelEditorHook.SelectionRepaint}).
     */
    public static final String PREF_MOXEL_FAST_CELL_NAVIGATION = "comfort.moxel.fastCellNavigation"; //$NON-NLS-1$

    /** Ускоренный переход по ячейкам включён по умолчанию. */
    public static final boolean DEFAULT_MOXEL_FAST_CELL_NAVIGATION = true;

    /** Однократное включение после обновления; последующий выбор пользователя сохраняется. */
    private static final String PREF_MOXEL_FAST_CELL_NAVIGATION_ENABLED_ONCE =
        "comfort.moxel.fastCellNavigation.enabledOnce.v1"; //$NON-NLS-1$

    // ---- Hover hints (подсказки при наведении) ----

    /** Ключ: показывать ли всплывающие подсказки при удержании мыши на слове в модуле и XML. */
    public static final String PREF_ENABLE_HOVER_HINTS = "comfort.enableHoverHints"; //$NON-NLS-1$

    /** Подсказки при наведении включены по умолчанию. */
    public static final boolean DEFAULT_ENABLE_HOVER_HINTS = true;

    /**
     * Ключ: однократный bootstrap настроек списка коммитов EGit History
     * (видимы Автор и Дата фиксации; скрыты Коммитер и Дата изменения автором;
     * относительные даты выключены).
     * После {@code true} плагин не перезаписывает выбор пользователя.
     * Суффикс {@code v2} — повторный one-shot после смены колонки персоны
     * (раньше скрывался Автор вместо Коммитера).
     */
    public static final String PREF_GIT_HISTORY_BOOTSTRAPPED =
        "comfort.gitHistory.commitListBootstrapped.v2"; //$NON-NLS-1$

    /** По умолчанию bootstrap списка коммитов ещё не выполнялся. */
    public static final boolean DEFAULT_GIT_HISTORY_BOOTSTRAPPED = false;

    // ---- Compare current lines panel ----

    /** Ключ: показ панели «Текущая строка» под окнами сравнения текста ({@link CompareCurrentLinesPanel}). */
    public static final String PREF_COMPARE_CURRENT_LINES_VISIBLE = "comfort.compare.currentLinesVisible"; //$NON-NLS-1$

    /** Панель «Текущая строка» показывается по умолчанию. */
    public static final boolean DEFAULT_COMPARE_CURRENT_LINES_VISIBLE = true;

    /** Ключ: показ панели «Структура» в попарном {@code CompareDialog} ({@link CompareDialogCurrentLinesHook}). */
    public static final String PREF_COMPARE_STRUCTURE_VISIBLE = "comfort.compare.structureVisible"; //$NON-NLS-1$

    /** Панель «Структура» выключена по умолчанию. */
    public static final boolean DEFAULT_COMPARE_STRUCTURE_VISIBLE = false;

    /** Ключ: табличный режим списка проверок на странице «Проверки» ({@link ValidationChecksFilterHook}). */
    public static final String PREF_VALIDATION_CHECKS_TABLE_MODE = "comfort.validationChecks.tableMode"; //$NON-NLS-1$

    /** По умолчанию проверки показываются деревом, как в EDT. */
    public static final boolean DEFAULT_VALIDATION_CHECKS_TABLE_MODE = false;

    /**
     * Ключ: табличный режим страницы «Вносимые изменения» мастера рефакторинга
     * ({@link RefactoringPreviewHook}).
     */
    public static final String PREF_REFACTORING_PREVIEW_TABLE_MODE = "comfort.refactoringPreview.tableMode"; //$NON-NLS-1$

    /** По умолчанию изменения показываются таблицей: в дереве вхождения приходится раскрывать по одному. */
    public static final boolean DEFAULT_REFACTORING_PREVIEW_TABLE_MODE = true;

    // ---- Spell checking ----

    /**
     * Ключ: пути к словарям Hunspell/MySpell для {@link ComfortSpellingEngine}
     * (без расширения, каждый путь даёт пару {@code .aff}/{@code .dic}), через {@code ;}.
     */
    public static final String PREF_SPELLING_DICT_BASE_PATHS = "comfort.spelling.dictBasePaths"; //$NON-NLS-1$

    /**
     * Пути к словарям по умолчанию (относительные пути внутри бандла плагина,
     * без расширения: пара {@code .aff}/{@code .dic}).
     */
    public static final String DEFAULT_SPELLING_DICT_BASE_PATHS =
        "dictionaries/hunspell/russian-aot-ieyo;" //$NON-NLS-1$
            + "dictionaries/hunspell/en_US"; //$NON-NLS-1$

    /**
     * Код locale виртуального словаря Comfort в Platform dictionary.
     * Подпись в UI — {@link #SPELLING_PLATFORM_DICT_LABEL}; проверка — Hunspell RU+EN.
     */
    public static final String SPELLING_PLATFORM_LOCALE = "ru_RU"; //$NON-NLS-1$

    /** Подпись пункта Platform dictionary (вместо штатного {@code Locale.getDisplayName}). */
    public static final String SPELLING_PLATFORM_DICT_LABEL = "Русский/Английский (Комфорт-HUNSPELL)"; //$NON-NLS-1$

    /**
     * Ключ: однократный bootstrap Platform dictionary (Default engine + locale ru_RU).
     * После {@code true} плагин не перезаписывает выбор пользователя.
     */
    public static final String PREF_SPELLING_BOOTSTRAPPED = "comfort.spelling.platformDictBootstrapped"; //$NON-NLS-1$

    /** По умолчанию bootstrap ещё не выполнялся. */
    public static final boolean DEFAULT_SPELLING_BOOTSTRAPPED = false;

    /**
     * Ключ: однократно выключили JDT {@code spelling_ignore_mixed}
     * (чтобы CamelCase дробился по сегментам). После {@code true} выбор пользователя
     * не перезаписываем.
     */
    public static final String PREF_SPELLING_IGNORE_MIXED_BOOTSTRAPPED =
        "comfort.spelling.ignoreMixedBootstrapped"; //$NON-NLS-1$

    /** По умолчанию one-shot для ignore mixed ещё не выполнялся. */
    public static final boolean DEFAULT_SPELLING_IGNORE_MIXED_BOOTSTRAPPED = false;

    /**
     * Ключ: однократно выключили JDT {@code spelling_ignore_digits}
     * (чтобы цифры были разделителями сегментов). После {@code true} выбор пользователя
     * не перезаписываем.
     */
    public static final String PREF_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED =
        "comfort.spelling.ignoreDigitsBootstrapped"; //$NON-NLS-1$

    /** По умолчанию one-shot для ignore digits ещё не выполнялся. */
    public static final boolean DEFAULT_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED = false;

    /**
     * Ключ: проверять орфографию идентификаторов (и строковых литералов) в видимой
     * области модуля BSL. Выкл. — только «обычные» слова в комментариях.
     */
    public static final String PREF_SPELLING_CHECK_IDENTIFIERS_VISIBLE =
        "comfort.spelling.checkIdentifiersVisible"; //$NON-NLS-1$

    /** По умолчанию проверка идентификаторов выключена (меньше шума). */
    public static final boolean DEFAULT_SPELLING_CHECK_IDENTIFIERS_VISIBLE = false;

    /**
     * Ключ: не помечать как ошибку CamelCase-сокращения, если каждый сегмент
     * является префиксом слова из словаря ({@code ФизЛицо} → {@code ФизическоеЛицо}).
     */
    public static final String PREF_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS =
        "comfort.spelling.ignoreCamelCaseAbbreviations"; //$NON-NLS-1$

    /** По умолчанию сокращения игнорируются. */
    public static final boolean DEFAULT_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS = true;

    /**
     * Ключ: в диалоге «Добавить в словарь» писать в проектный morph-dic
     * ({@code .comfort/spelling-comfort-project.dic}), а не в общий.
     */
    public static final String PREF_SPELLING_ADD_TO_PROJECT_DICTIONARY =
        "comfort.spelling.addToProjectDictionary"; //$NON-NLS-1$

    /** По умолчанию — общий пользовательский словарь. */
    public static final boolean DEFAULT_SPELLING_ADD_TO_PROJECT_DICTIONARY = false;

    /**
     * Абсолютный путь к общему morph-словарю Comfort.
     * Пусто — файл по умолчанию в stateLocation плагина.
     */
    public static final String PREF_SPELLING_COMMON_MORPH_PATH =
        "comfort.spelling.commonMorphDictionaryPath"; //$NON-NLS-1$

    public static final String DEFAULT_SPELLING_COMMON_MORPH_PATH = ""; //$NON-NLS-1$

    private static ComfortSettings instance;

    private final ScopedPreferenceStore preferenceStore;

    private ComfortSettings(String pluginId)
    {
        preferenceStore = new ScopedPreferenceStore(InstanceScope.INSTANCE, pluginId);
        preferenceStore.addPropertyChangeListener(event ->
        {
        });
    }

    public static synchronized ComfortSettings init(String pluginId)
    {
        if (instance == null)
        {
            instance = new ComfortSettings(pluginId);
            instance.enableMoxelFastCellNavigationOnce();
        }
        return instance;
    }

    public static ComfortSettings getInstance()
    {
        return instance;
    }

    public ScopedPreferenceStore getPreferenceStore()
    {
        return preferenceStore;
    }

    /**
     * {@code IPreferenceStore.setValue()} у {@link ScopedPreferenceStore} без {@code save()}
     * не переживает перезапуск EDT — обновляет только значение в памяти. Использовать вместо
     * голого {@code getPreferenceStore().setValue(...)} для всего, что должно запоминаться
     * между сеансами (а не только в рамках текущего).
     */
    public static void setAndSave(String key, String value)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(key, value);
        saveQuietly(settings.preferenceStore, key);
    }

    /** См. {@link #setAndSave(String, String)}. */
    public static void setAndSave(String key, boolean value)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(key, value);
        saveQuietly(settings.preferenceStore, key);
    }

    /** См. {@link #setAndSave(String, String)}. */
    public static void setAndSave(String key, int value)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(key, value);
        saveQuietly(settings.preferenceStore, key);
    }

    private static void saveQuietly(ScopedPreferenceStore store, String key)
    {
        try
        {
            store.save();
        }
        catch (java.io.IOException e)
        {
        }
    }

    /** Читает актуальное значение из хранилища (без кэша). */
    public static boolean isReplaceListFiltersEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_REPLACE_LIST_FILTERS;
        return settings.preferenceStore.getBoolean(PREF_REPLACE_LIST_FILTERS);
    }

    /**
     * Заслонка обновлений панели «Проблемы конфигурации»: не перестраивать список
     * на чужие изменения маркеров. Тумблер тулбара панели.
     */
    public static boolean isProblemViewUpdateGateEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_PROBLEM_VIEW_UPDATE_GATE;
        return settings.preferenceStore.getBoolean(PREF_PROBLEM_VIEW_UPDATE_GATE);
    }

    /** Однократно отключает тихий режим при первом открытии панели после обновления. */
    static boolean resetProblemViewUpdateGateOnFirstOpen()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return false;
        String migrationKey = "comfort.problemView.updateGate.disabledOnFirstOpen.v1"; //$NON-NLS-1$
        if (settings.preferenceStore.getBoolean(migrationKey))
            return false;
        settings.preferenceStore.setValue(PREF_PROBLEM_VIEW_UPDATE_GATE, false);
        settings.preferenceStore.setValue(migrationKey, true);
        saveQuietly(settings.preferenceStore, migrationKey);
        return true;
    }

    public static void setProblemViewUpdateGateEnabled(boolean enabled)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_PROBLEM_VIEW_UPDATE_GATE, enabled);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (problemView.updateGate): " + ex); //$NON-NLS-1$
        }
    }

    /** Читает актуальное значение из хранилища (без кэша). */
    public static boolean isGroupCommonModulesEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_GROUP_COMMON_MODULES_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_GROUP_COMMON_MODULES_ENABLED);
    }

    /** Читает актуальное значение из хранилища (без кэша). */
    public static boolean isAlphabeticCommonNodeEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_ALPHABETIC_COMMON_NODE_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_ALPHABETIC_COMMON_NODE_ENABLED);
    }

    /** Читает актуальное значение из хранилища (без кэша). */
    public static boolean isAlphabeticMethodsEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_ALPHABETIC_METHODS_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_ALPHABETIC_METHODS_ENABLED);
    }

    /** Вкладки редактора объекта метаданных списком слева. */
    public static boolean isMdEditorVerticalTabsEnabled()
    {
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null)
            return DEFAULT_MD_EDITOR_VERTICAL_TABS;
        return settings.getPreferenceStore().getBoolean(PREF_MD_EDITOR_VERTICAL_TABS);
    }

    /** Набор 1 комбинируемых суффиксов группировки общих модулей. */
    public static List<String> getGroupCommonModulesSuffixes1()
    {
        return parseSuffixList(PREF_GROUP_COMMON_MODULES_SUFFIXES_1, DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_1);
    }

    /** Набор 2 комбинируемых суффиксов группировки общих модулей (не более одного в хвосте). */
    public static List<String> getGroupCommonModulesSuffixes2()
    {
        return parseSuffixList(PREF_GROUP_COMMON_MODULES_SUFFIXES_2, DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_2);
    }

    /** Разбирает список суффиксов из хранилища (через запятую, с обрезкой пробелов). */
    private static List<String> parseSuffixList(String prefKey, String defaultValue)
    {
        ComfortSettings settings = instance;
        String raw = settings != null
                ? settings.preferenceStore.getString(prefKey)
                : defaultValue;
        if (raw == null || raw.isBlank())
            raw = defaultValue;
        List<String> result = new ArrayList<>();
        for (String part : raw.split(",")) //$NON-NLS-1$
        {
            String trimmed = part.trim();
            if (!trimmed.isEmpty())
                result.add(trimmed);
        }
        return result;
    }

    /**
     * Цвет подсветки фильтра в координатах светлой темы (как в store).
     * Для показа пользователю в текущей теме — {@link SmartMatchHighlight#toEffectiveRgb(RGB)}.
     */
    public static RGB getFilterMatchLightRgb()
    {
        return ThemeAwareColors.sanitizeStoredLightRgb(
            parseRgb(getFilterMatchColorString(), DEFAULT_FILTER_MATCH_COLOR));
    }

    /** Цвет фильтра из store (строка "R,G,B"), светлая тема. */
    public static String getFilterMatchColorString()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_FILTER_MATCH_COLOR;
        String value = settings.preferenceStore.getString(PREF_FILTER_MATCH_COLOR);
        if (value == null || value.isBlank())
            return DEFAULT_FILTER_MATCH_COLOR;
        return value;
    }

    static RGB parseRgb(String value, String fallback)
    {
        String raw = value;
        if (raw == null || raw.isBlank())
            raw = fallback;
        try
        {
            String[] parts = raw.split(","); //$NON-NLS-1$
            return new RGB(
                clampByte(Integer.parseInt(parts[0].trim())),
                clampByte(Integer.parseInt(parts[1].trim())),
                clampByte(Integer.parseInt(parts[2].trim())));
        }
        catch (Exception e)
        {
            try
            {
                String[] parts = fallback.split(","); //$NON-NLS-1$
                return new RGB(
                    Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
            }
            catch (Exception ignored)
            {
                return new RGB(150, 0, 0);
            }
        }
    }

    private static int clampByte(int value)
    {
        return Math.max(0, Math.min(255, value));
    }

    /** Автопатч инспектора и префикс длинных строк в штатных деревьях (не команды меню). */
    public static boolean isImproveDebuggerWindowsEnabled()
    {
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null)
            return DEFAULT_IMPROVE_DEBUGGER_WINDOWS;
        return settings.getPreferenceStore().getBoolean(PREF_IMPROVE_DEBUGGER_WINDOWS);
    }

    /** Подавлять требование ЕДТ по минимальной сборке платформы в рамках релиза. */
    public static boolean isSuppressMinPlatformBuildEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SUPPRESS_MIN_PLATFORM_BUILD;
        return settings.preferenceStore.getBoolean(PREF_SUPPRESS_MIN_PLATFORM_BUILD);
    }

    /** Проверять битые ссылки метаданных и достижимость файлов в операциях Git и сравнения конфигураций. */
    public static boolean isControlMdReferencesEnabled()
    {
        ComfortSettings settings = instance;
        boolean enabled = settings == null ? DEFAULT_CONTROL_MD_REFERENCES
            : settings.preferenceStore.getBoolean(PREF_CONTROL_MD_REFERENCES);
        return enabled;
    }

    public static boolean isDebugLogEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_DEBUG_LOG;
        var store = settings.preferenceStore;
        if (store.contains(PREF_DEBUG_LOG))
            return store.getBoolean(PREF_DEBUG_LOG);
        if (store.contains(PREF_CONTENT_ASSIST_LOG_LEGACY))
            return store.getBoolean(PREF_CONTENT_ASSIST_LOG_LEGACY);
        return DEFAULT_DEBUG_LOG;
    }

    public static boolean isRecordStallStacks()
    {
        ComfortSettings settings = instance;
        return settings != null && settings.preferenceStore.getBoolean(PREF_RECORD_STALL_STACKS);
    }

    public static void setRecordStallStacks(boolean enabled)
    {
        setAndSave(PREF_RECORD_STALL_STACKS, enabled);
    }

    public static boolean isLogAutoscroll()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_LOG_AUTOSCROLL;
        return settings.preferenceStore.getBoolean(PREF_LOG_AUTOSCROLL);
    }

    public static void setLogAutoscroll(boolean enabled)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_LOG_AUTOSCROLL, enabled);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (logAutoscroll): " + ex); //$NON-NLS-1$
        }
    }

    /** Показывать ли панель «Текущая строка» — общая настройка на все окна сравнения. */
    public static boolean isCompareCurrentLinesVisible()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_COMPARE_CURRENT_LINES_VISIBLE;
        return settings.preferenceStore.getBoolean(PREF_COMPARE_CURRENT_LINES_VISIBLE);
    }

    /** Сохранить состояние переключателя «Текущая строка» — запоминается между запусками EDT. */
    public static void setCompareCurrentLinesVisible(boolean visible)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_COMPARE_CURRENT_LINES_VISIBLE, visible);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (compareCurrentLinesVisible): " + ex); //$NON-NLS-1$
        }
    }

    /** Показывать ли панель «Структура» в попарном {@code CompareDialog} — запоминается между запусками EDT. */
    public static boolean isCompareStructureVisible()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_COMPARE_STRUCTURE_VISIBLE;
        return settings.preferenceStore.getBoolean(PREF_COMPARE_STRUCTURE_VISIBLE);
    }

    /** Сохранить состояние переключателя «Структура» в попарном {@code CompareDialog}. */
    public static void setCompareStructureVisible(boolean visible)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_COMPARE_STRUCTURE_VISIBLE, visible);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (compareStructureVisible): " + ex); //$NON-NLS-1$
        }
    }

    /** Показывать ли проверки таблицей вместо дерева на странице «Проверки» — запоминается между запусками EDT. */
    public static boolean isValidationChecksTableMode()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_VALIDATION_CHECKS_TABLE_MODE;
        return settings.preferenceStore.getBoolean(PREF_VALIDATION_CHECKS_TABLE_MODE);
    }

    /** Сохранить состояние кнопки табличного режима на странице «Проверки». */
    public static void setValidationChecksTableMode(boolean tableMode)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_VALIDATION_CHECKS_TABLE_MODE, tableMode);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (validationChecksTableMode): " + ex); //$NON-NLS-1$
        }
    }

    /**
     * Показывать ли изменения таблицей вместо дерева на странице «Вносимые изменения» мастера
     * рефакторинга — запоминается между запусками EDT.
     */
    public static boolean isRefactoringPreviewTableMode()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_REFACTORING_PREVIEW_TABLE_MODE;
        // Пока пользователь не переключал режим сам, значения в хранилище нет, а getBoolean вернул бы
        // false — поэтому отсутствие ключа отдаём как значение по умолчанию.
        if (!settings.preferenceStore.contains(PREF_REFACTORING_PREVIEW_TABLE_MODE))
            return DEFAULT_REFACTORING_PREVIEW_TABLE_MODE;
        return settings.preferenceStore.getBoolean(PREF_REFACTORING_PREVIEW_TABLE_MODE);
    }

    /** Сохранить состояние кнопки табличного режима на странице «Вносимые изменения». */
    public static void setRefactoringPreviewTableMode(boolean tableMode)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_REFACTORING_PREVIEW_TABLE_MODE, tableMode);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (refactoringPreviewTableMode): " + ex); //$NON-NLS-1$
        }
    }

    private static final String PREF_COMPARE_STRUCTURE_HEIGHT_PREFIX = "comfort.compare.structureHeight."; //$NON-NLS-1$

    /**
     * Высота панели «Структура» (px), отдельно для каждого вида окна сравнения ({@code contextId} —
     * например {@code "2way"}/{@code "git"}/{@code "paste"}/{@code "3way"}, см. использующие хуки).
     * {@code defaultValue}, если для этого вида окна ещё ничего не сохранено.
     */
    public static int getCompareStructureHeight(String contextId, int defaultValue)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return defaultValue;
        int value = settings.preferenceStore.getInt(PREF_COMPARE_STRUCTURE_HEIGHT_PREFIX + contextId);
        return value > 0 ? value : defaultValue;
    }

    /** Сохранить высоту панели «Структура» для конкретного вида окна сравнения (см. {@link #getCompareStructureHeight}). */
    public static void setCompareStructureHeight(String contextId, int height)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_COMPARE_STRUCTURE_HEIGHT_PREFIX + contextId, height);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (compareStructureHeight): " + ex); //$NON-NLS-1$
        }
    }

    public static String dynamicAutoUpdatePrefKey(String infobaseUuid)
    {
        return PREF_IR_DYNAMIC_AUTO_UPDATE_PREFIX + infobaseUuid;
    }

    public static String autoConnectPrefKey(String infobaseUuid)
    {
        return PREF_IR_AUTO_CONNECT_PREFIX + infobaseUuid;
    }

    public static boolean isAutoConnect(String infobaseUuid)
    {
        return getPerInfobaseBoolean(PREF_IR_AUTO_CONNECT_PREFIX, infobaseUuid, DEFAULT_IR_AUTO_CONNECT);
    }

    public static void setAutoConnect(String infobaseUuid, boolean enabled)
    {
        setPerInfobaseBoolean(PREF_IR_AUTO_CONNECT_PREFIX, infobaseUuid, enabled);
    }

    /** Читает настройку динамического автообновления для UUID инфобазы (по умолчанию {@link #DEFAULT_IR_DYNAMIC_AUTO_UPDATE}). */
    public static boolean isDynamicAutoUpdate(String infobaseUuid)
    {
        return getPerInfobaseBoolean(PREF_IR_DYNAMIC_AUTO_UPDATE_PREFIX, infobaseUuid,
            DEFAULT_IR_DYNAMIC_AUTO_UPDATE);
    }

    public static void setDynamicAutoUpdate(String infobaseUuid, boolean enabled)
    {
        setPerInfobaseBoolean(PREF_IR_DYNAMIC_AUTO_UPDATE_PREFIX, infobaseUuid, enabled);
    }

    public static boolean isDebugInspectorAutoClose()
    {
        IPreferenceStore store = inspectorPreferenceStore();
        if (store == null)
            return DEFAULT_DEBUG_INSPECTOR_AUTO_CLOSE;
        if (!preferenceStoreContains(store, PREF_DEBUG_INSPECTOR_AUTO_CLOSE))
        {
            ComfortSettings settings = instance;
            if (settings != null
                && preferenceStoreContains(settings.preferenceStore, PREF_DEBUG_INSPECTOR_AUTO_CLOSE))
            {
                boolean legacy = settings.preferenceStore.getBoolean(PREF_DEBUG_INSPECTOR_AUTO_CLOSE);
                setDebugInspectorAutoClose(legacy);
                return legacy;
            }
            return DEFAULT_DEBUG_INSPECTOR_AUTO_CLOSE;
        }
        return store.getBoolean(PREF_DEBUG_INSPECTOR_AUTO_CLOSE);
    }

    public static void setDebugInspectorAutoClose(boolean enabled)
    {
        saveInspectorBoolean(PREF_DEBUG_INSPECTOR_AUTO_CLOSE, enabled, "inspectorAutoClose"); //$NON-NLS-1$
    }

    /** Bootstrap настроек списка коммитов EGit History уже выполнен. */
    public static boolean isGitHistoryBootstrapped()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_GIT_HISTORY_BOOTSTRAPPED;
        return settings.preferenceStore.getBoolean(PREF_GIT_HISTORY_BOOTSTRAPPED);
    }

    /** Отметить, что однократный bootstrap списка коммитов выполнен. */
    public static void setGitHistoryBootstrapped(boolean bootstrapped)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_GIT_HISTORY_BOOTSTRAPPED, bootstrapped);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (gitHistoryBootstrapped): " + ex); //$NON-NLS-1$
        }
    }

    private static boolean getInspectorBoolean(String key, boolean defaultValue)
    {
        IPreferenceStore store = inspectorPreferenceStore();
        if (store == null)
            return defaultValue;
        if (!preferenceStoreContains(store, key))
            return defaultValue;
        return store.getBoolean(key);
    }

    private static void saveInspectorBoolean(String key, boolean enabled, String logLabel)
    {
        IPreferenceStore store = inspectorPreferenceStore();
        if (store == null)
            return;
        store.setValue(key, enabled);
        if (store instanceof ScopedPreferenceStore scoped)
        {
            try
            {
                scoped.save();
            }
            catch (Exception ex)
            {
                Global.log("ComfortSettings save error (" + logLabel + "): " + ex); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    private static IPreferenceStore inspectorPreferenceStore()
    {
        return debuggerEnhancementPreferenceStore();
    }

    private static IPreferenceStore debuggerEnhancementPreferenceStore()
    {
        Activator activator = Activator.getDefault();
        if (activator != null)
            return activator.getPreferenceStore();
        ComfortSettings settings = instance;
        return settings != null ? settings.preferenceStore : null;
    }

    private static boolean preferenceStoreContains(IPreferenceStore store, String key)
    {
        if (store instanceof ScopedPreferenceStore scoped)
            return scoped.contains(key);
        return store.getString(key) != null;
    }

    // ---- Вопрос о проблемах конфигурации перед запуском клиента ----

    /** @return имя элемента {@code MarkerSeverity} — минимальная учитываемая критичность */
    public static String getLaunchErrorsMinSeverity()
    {
        ComfortSettings settings = instance;
        String value = settings == null ? null
            : settings.preferenceStore.getString(PREF_LAUNCH_ERRORS_MIN_SEVERITY);
        return value == null || value.isBlank() ? DEFAULT_LAUNCH_ERRORS_MIN_SEVERITY : value;
    }

    /** @param severityName имя элемента {@code MarkerSeverity} */
    public static void saveLaunchErrorsMinSeverity(String severityName)
    {
        ComfortSettings settings = instance;
        if (settings == null || severityName == null || severityName.isBlank())
            return;
        settings.preferenceStore.setValue(PREF_LAUNCH_ERRORS_MIN_SEVERITY, severityName);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (launchErrorsMinSeverity): " + ex); //$NON-NLS-1$
        }
    }

    // ---- Server call highlighting accessors ----

    /** Подсветка серверных вызовов включена. */
    public static boolean isServerCallHighlightingEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SERVER_CALL_HIGHLIGHTING_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_SERVER_CALL_HIGHLIGHTING_ENABLED);
    }

    /** Цвет подсветки серверных вызовов (строка "R,G,B"). */
    public static String getServerCallHighlightingColor()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SERVER_CALL_HIGHLIGHTING_COLOR;
        return settings.preferenceStore.getString(PREF_SERVER_CALL_HIGHLIGHTING_COLOR);
    }

    /** Цвет подсветки серверных вызовов "с контекстом" (строка "R,G,B"). */
    public static String getServerCallContextHighlightingColor()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR;
        return settings.preferenceStore.getString(PREF_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR);
    }

    // ---- Implicit variable highlighting accessors ----

    /** Раскраска текстов запросов в строковых литералах включена. */
    public static boolean isQueryLiteralHighlightingEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_QUERY_LITERAL_HIGHLIGHTING_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_QUERY_LITERAL_HIGHLIGHTING_ENABLED);
    }

    public static boolean isEconomicalMethodCommentEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_ECONOMICAL_METHOD_COMMENT;
        return settings.preferenceStore.getBoolean(PREF_ECONOMICAL_METHOD_COMMENT);
    }

    /** Подсветка создаваемых переменных включена. */
    public static boolean isImplicitVariableHighlightingEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED);
    }

    /** Цвет подсветки создаваемых переменных (строка "R,G,B"). */
    public static String getImplicitVariableHighlightingColor()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR;
        return settings.preferenceStore.getString(PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR);
    }

    // ---- Bracket content hint accessors ----

    /** Показ содержимого открывающей конструкции у закрывающей включён. */
    public static boolean isBracketContentHintEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_BRACKET_CONTENT_HINT_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_BRACKET_CONTENT_HINT_ENABLED);
    }

    public static boolean isNaparnikAssistRowEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_NAPARNIK_ASSIST_ROW_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_NAPARNIK_ASSIST_ROW_ENABLED);
    }

    public static boolean isCollapseAssistParamsEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_COLLAPSE_ASSIST_PARAMS;
        return settings.preferenceStore.getBoolean(PREF_COLLAPSE_ASSIST_PARAMS);
    }

    // ---- Auto-collapsed regions accessors ----

    /** Имена областей для автосворачивания (в нижнем регистре, без пустых). */
    public static java.util.Set<String> getAutoCollapseRegionNames()
    {
        ComfortSettings settings = instance;
        String raw = settings == null
            ? DEFAULT_AUTO_COLLAPSE_REGIONS
            : settings.preferenceStore.getString(PREF_AUTO_COLLAPSE_REGIONS);
        java.util.Set<String> names = new java.util.HashSet<>();
        for (String part : raw.split("[,;]")) //$NON-NLS-1$
        {
            String name = part.trim();
            if (!name.isEmpty())
                names.add(name.toLowerCase(java.util.Locale.ROOT));
        }
        return names;
    }

    // ---- Indent guides accessors ----

    /** Направляющие отступов включены. */
    public static boolean isIndentGuideEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_INDENT_GUIDE_ENABLED;
        return settings.preferenceStore.getBoolean(PREF_INDENT_GUIDE_ENABLED);
    }

    /** Ключ цвета линии для текущей темы (светлая или тёмная). */
    public static String indentGuideLineColorKey()
    {
        return ThemeAwareColors.isDarkTheme()
            ? PREF_INDENT_GUIDE_LINE_COLOR_DARK
            : PREF_INDENT_GUIDE_LINE_COLOR;
    }

    /** Свойство относится к настройкам направляющих отступов. */
    public static boolean isIndentGuideProperty(String property)
    {
        return property != null && property.startsWith(PREF_INDENT_GUIDE_KEY);
    }

    /** Записывает значения по умолчанию направляющих отступов в store. */
    public static void applyIndentGuideDefaults(IPreferenceStore store)
    {
        if (store == null)
            return;
        store.setDefault(PREF_INDENT_GUIDE_ENABLED, DEFAULT_INDENT_GUIDE_ENABLED);
        store.setDefault(PREF_INDENT_GUIDE_LINE_ALPHA, DEFAULT_INDENT_GUIDE_LINE_ALPHA);
        store.setDefault(PREF_INDENT_GUIDE_LINE_STYLE, DEFAULT_INDENT_GUIDE_LINE_STYLE);
        store.setDefault(PREF_INDENT_GUIDE_LINE_WIDTH, DEFAULT_INDENT_GUIDE_LINE_WIDTH);
        store.setDefault(PREF_INDENT_GUIDE_LINE_SHIFT, DEFAULT_INDENT_GUIDE_LINE_SHIFT);
        store.setDefault(PREF_INDENT_GUIDE_LINE_COLOR, DEFAULT_INDENT_GUIDE_LINE_COLOR);
        store.setDefault(PREF_INDENT_GUIDE_LINE_COLOR_DARK, DEFAULT_INDENT_GUIDE_LINE_COLOR_DARK);
        store.setDefault(PREF_INDENT_GUIDE_DRAW_LEAD_EDGE, DEFAULT_INDENT_GUIDE_DRAW_LEAD_EDGE);
        store.setDefault(PREF_INDENT_GUIDE_DRAW_BLANK_LINE, DEFAULT_INDENT_GUIDE_DRAW_BLANK_LINE);
        store.setDefault(PREF_INDENT_GUIDE_DRAW_COMMENT_BLOCK, DEFAULT_INDENT_GUIDE_DRAW_COMMENT_BLOCK);
        store.setDefault(PREF_INDENT_GUIDE_CONTENT_TYPES, DEFAULT_INDENT_GUIDE_CONTENT_TYPES);
    }

    // ---- Ctrl+click accessors ----

    /** Ctrl+клик выделяет слово под курсором, если оно ещё не выделено. */
    public static boolean isCtrlClickSelectWordEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_CTRL_CLICK_SELECT_WORD;
        return settings.preferenceStore.getBoolean(PREF_CTRL_CLICK_SELECT_WORD);
    }

    /** Включает ускорение один раз в каждом рабочем пространстве, включая прежнее явное отключение. */
    private void enableMoxelFastCellNavigationOnce()
    {
        if (preferenceStore.getBoolean(PREF_MOXEL_FAST_CELL_NAVIGATION_ENABLED_ONCE))
            return;
        preferenceStore.setValue(PREF_MOXEL_FAST_CELL_NAVIGATION, true);
        preferenceStore.setValue(PREF_MOXEL_FAST_CELL_NAVIGATION_ENABLED_ONCE, true);
        saveQuietly(preferenceStore, PREF_MOXEL_FAST_CELL_NAVIGATION_ENABLED_ONCE);
    }

    /** Ускоренный переход по ячейкам табличного документа. */
    public static boolean isMoxelFastCellNavigationEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_MOXEL_FAST_CELL_NAVIGATION;
        return settings.preferenceStore.getBoolean(PREF_MOXEL_FAST_CELL_NAVIGATION);
    }

    // ---- Spell checking accessors ----

    /** Пути к словарям Hunspell/MySpell (без расширения), заданные в настройках. */
    public static String[] getSpellingDictionaryBasePaths()
    {
        ComfortSettings settings = instance;
        String value = settings == null
            ? DEFAULT_SPELLING_DICT_BASE_PATHS
            : settings.preferenceStore.getString(PREF_SPELLING_DICT_BASE_PATHS);
        return value.split(";"); //$NON-NLS-1$
    }

    /** Bootstrap орфографии уже выполнен (выбор движка дальше только у пользователя). */
    public static boolean isSpellingBootstrapped()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_BOOTSTRAPPED;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_BOOTSTRAPPED);
    }

    /** Отметить, что однократный bootstrap орфографии выполнен. */
    public static void setSpellingBootstrapped(boolean bootstrapped)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_SPELLING_BOOTSTRAPPED, bootstrapped);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (spellingBootstrapped): " + ex); //$NON-NLS-1$
        }
    }

    /** One-shot «выключить ignore mixed» уже выполнен. */
    public static boolean isSpellingIgnoreMixedBootstrapped()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_IGNORE_MIXED_BOOTSTRAPPED;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_IGNORE_MIXED_BOOTSTRAPPED);
    }

    /** Отметить, что one-shot ignore mixed выполнен. */
    public static void setSpellingIgnoreMixedBootstrapped(boolean bootstrapped)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_SPELLING_IGNORE_MIXED_BOOTSTRAPPED, bootstrapped);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (ignoreMixedBootstrapped): " + ex); //$NON-NLS-1$
        }
    }

    /** One-shot «выключить ignore digits» уже выполнен. */
    public static boolean isSpellingIgnoreDigitsBootstrapped()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED);
    }

    /** Отметить, что one-shot ignore digits выполнен. */
    public static void setSpellingIgnoreDigitsBootstrapped(boolean bootstrapped)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED, bootstrapped);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (ignoreDigitsBootstrapped): " + ex); //$NON-NLS-1$
        }
    }

    /**
     * Проверять орфографию в идентификаторах / строковых литералах видимой области модуля.
     * Если {@code false} — не проверяем IDENT/STRING (кроме литералов {@code НСтр()}) и слова
     * в комментариях с заглавной не на первой позиции (простая эвристика «похоже на идентификатор»).
     */
    public static boolean isSpellingCheckIdentifiersVisible()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_CHECK_IDENTIFIERS_VISIBLE;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_CHECK_IDENTIFIERS_VISIBLE);
    }

    /**
     * Не помечать как ошибку CamelCase-сокращения, если каждый сегмент
     * (кроме последнего) является префиксом слова из словаря.
     */
    public static boolean isSpellingIgnoreCamelCaseAbbreviations()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS);
    }

    /** Запомнить выбор флажка «Игнорировать сокращения в CamelCase». */
    public static void setSpellingIgnoreCamelCaseAbbreviations(boolean ignore)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS, ignore);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (ignoreCamelCaseAbbreviations): " + ex); //$NON-NLS-1$
        }
    }

    /** Писать новые слова из UI в проектный словарь (запоминается в диалоге). */
    public static boolean isSpellingAddToProjectDictionary()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_ADD_TO_PROJECT_DICTIONARY;
        return settings.preferenceStore.getBoolean(PREF_SPELLING_ADD_TO_PROJECT_DICTIONARY);
    }

    /** Запомнить выбор флажка «Словарь в проекте». */
    public static void setSpellingAddToProjectDictionary(boolean addToProject)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_SPELLING_ADD_TO_PROJECT_DICTIONARY, addToProject);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (addToProjectDictionary): " + ex); //$NON-NLS-1$
        }
    }

    /** Путь к общему morph-словарю Comfort; пусто — default в stateLocation. */
    public static String getSpellingCommonMorphDictionaryPath()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SPELLING_COMMON_MORPH_PATH;
        String value = settings.preferenceStore.getString(PREF_SPELLING_COMMON_MORPH_PATH);
        return value != null ? value.trim() : DEFAULT_SPELLING_COMMON_MORPH_PATH;
    }

    /** Сохранить путь к общему morph-словарю (пусто = default). */
    public static void setSpellingCommonMorphDictionaryPath(String path)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        String value = path != null ? path.trim() : ""; //$NON-NLS-1$
        settings.preferenceStore.setValue(PREF_SPELLING_COMMON_MORPH_PATH, value);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (commonMorphPath): " + ex); //$NON-NLS-1$
        }
    }

    /** Минимальное число видимых строк между конструкциями для показа подсказки. */
    public static int getBracketContentHintMinLines()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_BRACKET_CONTENT_HINT_MIN_LINES;
        return settings.preferenceStore.getInt(PREF_BRACKET_CONTENT_HINT_MIN_LINES);
    }

    static int getOpeningValidationMinLines()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_OPENING_VALIDATION_MIN_LINES;
        return Math.max(0, settings.preferenceStore.getInt(PREF_OPENING_VALIDATION_MIN_LINES));
    }

    static boolean isAutomaticValidationProblemNotificationEnabled()
    {
        ComfortSettings settings = instance;
        return settings == null ? DEFAULT_AUTOMATIC_VALIDATION_PROBLEM_NOTIFICATION
            : settings.preferenceStore.getBoolean(PREF_AUTOMATIC_VALIDATION_PROBLEM_NOTIFICATION);
    }

    static int getSaveValidationMaxRelatedModules()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SAVE_VALIDATION_MAX_RELATED_MODULES;
        return Math.max(0, settings.preferenceStore.getInt(PREF_SAVE_VALIDATION_MAX_RELATED_MODULES));
    }

    static int getSaveValidationMaxRelatedMethods()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_SAVE_VALIDATION_MAX_RELATED_METHODS;
        return Math.max(0, settings.preferenceStore.getInt(PREF_SAVE_VALIDATION_MAX_RELATED_METHODS));
    }

    /** Пауза перед обновлением боковой подсказки списка автодополнения при смене строки, мс. */
    public static int getAssistSideHintDelay()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_ASSIST_SIDE_HINT_DELAY;
        return Math.min(MAX_ASSIST_SIDE_HINT_DELAY,
            Math.max(0, settings.preferenceStore.getInt(PREF_ASSIST_SIDE_HINT_DELAY)));
    }

    /** Ширина индикатора условий компиляции в строке состояния, в символах; 0 — индикатор выключен. */
    public static int getCompileContextStatusWidth()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_COMPILE_CONTEXT_STATUS_WIDTH;
        return settings.preferenceStore.getInt(PREF_COMPILE_CONTEXT_STATUS_WIDTH);
    }

    /**
     * Показывать ли подсказки при удержании мыши на слове в модуле и в редакторе XML
     * (штатный doc-hover, ИР-обогащение).
     */
    public static boolean isHoverHintsEnabled()
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return DEFAULT_ENABLE_HOVER_HINTS;
        return settings.preferenceStore.getBoolean(PREF_ENABLE_HOVER_HINTS);
    }

    /** Запомнить выбор флажка «Подсказки при наведении». */
    public static void setHoverHintsEnabled(boolean enabled)
    {
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(PREF_ENABLE_HOVER_HINTS, enabled);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (enableHoverHints): " + ex); //$NON-NLS-1$
        }
    }

    private static boolean getPerInfobaseBoolean(String prefPrefix, String infobaseUuid, boolean defaultValue)
    {
        if (infobaseUuid == null || infobaseUuid.isEmpty())
            return defaultValue;
        ComfortSettings settings = instance;
        if (settings == null)
            return defaultValue;
        var store = settings.preferenceStore;
        String key = prefPrefix + infobaseUuid;
        if (!store.contains(key))
            return defaultValue;
        return store.getBoolean(key);
    }

    private static void setPerInfobaseBoolean(String prefPrefix, String infobaseUuid, boolean enabled)
    {
        if (infobaseUuid == null || infobaseUuid.isEmpty())
            return;
        ComfortSettings settings = instance;
        if (settings == null)
            return;
        settings.preferenceStore.setValue(prefPrefix + infobaseUuid, enabled);
        try
        {
            settings.preferenceStore.save();
        }
        catch (Exception ex)
        {
            Global.log("ComfortSettings save error (" + prefPrefix + "): " + ex); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }
}
