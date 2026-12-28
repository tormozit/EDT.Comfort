package tormozit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

/**
 * Единственный источник правды для маппинга имён типов метаданных 1С
 * во всех формах написания.
 */
public final class MdTypeMapping
{
    private MdTypeMapping() {}

    // =========================================================================
    // Шесть производных маппингов  RU / EN ед.ч. / EN мн.ч. (папка EDT)
    // =========================================================================

    static final Map<String, String> RU_TO_EN_SING        = new LinkedHashMap<>();
    static final Map<String, String> EN_SING_TO_RU        = new LinkedHashMap<>();
    static final Map<String, String> RU_TO_FOLDER         = new LinkedHashMap<>();
    static final Map<String, String> EN_SING_TO_FOLDER    = new LinkedHashMap<>();
    static final Map<String, String> FOLDER_TO_RU         = new LinkedHashMap<>();
    static final Map<String, String> FOLDER_TO_EN_SING    = new LinkedHashMap<>();

    /**
     * RU ед.ч. → RU мн.ч.  «Справочник» → «Справочники».
     * Используется в {@link #ruToRuPlural} для построения имён менеджеров
     * (например {@code ПрямоеИмяМодуляИзПолного} в ИР).
     */
    private static final Map<String, String> RU_TO_RU_PLURAL = new LinkedHashMap<>();

    /** RU мн.ч. → RU ед.ч. для offline-резолва прямых имён менеджеров. */
    private static final Map<String, String> RU_PLURAL_TO_RU = new LinkedHashMap<>();

    /** Инверсия {@link #TREE_GROUP_LABEL_TO_RU}: RU ед.ч. → подпись группы (с пробелами, как в EDT). */
    private static final Map<String, String> RU_TO_GROUP_LABEL = new LinkedHashMap<>();

    /**
     * RU мн.ч. для дочерних типов без своей папки верхнего уровня (форма, макет, команда…) —
     * их нет ни в {@link #RU_TO_RU_PLURAL} (только «крупные» типы), ни в {@link #TREE_GROUP_LABEL_TO_RU}
     * (только группы в дереве поиска). Используется декоратором папок-групп внутри объекта
     * ({@code MdObjectUsageDecorator}), например «Forms» → «Формы».
     */
    private static final Map<String, String> SUB_OBJECT_RU_PLURAL = new LinkedHashMap<>();

    /**
     * Подписи узлов-групп в дереве панели глобального поиска ({@code ConfigurationSearchViewPage})
     * → RU ед.ч. типа МД. В отличие от {@link #RU_PLURAL_TO_RU} (без пробелов, для имён менеджеров
     * вида {@code РегистрыСведений.Имя}), здесь — человекочитаемые подписи с пробелами, ровно как
     * их показывает EDT в дереве поиска (например «Общие формы», «Планы обмена»).
     * Используется в {@link ConfigSearchResultsHook#toSingularRuType} для построения колонки «Путь»
     * по узлам дерева, когда совпадение не привязано к файлу (матчи внутри бизнес-модели формы и т.п.).
     */
    private static final Map<String, String> TREE_GROUP_LABEL_TO_RU = new LinkedHashMap<>();

    /**
     * Системные подписи во мн.ч. (навигатор, шапка редактора, папки EDT) → ед.ч.
     * Собирается в конце статического блока из остальных таблиц.
     */
    private static final Map<String, String> SYSTEM_LABEL_TO_SINGULAR = new LinkedHashMap<>();

    /** EN ед.ч. типа под-объекта → имя EMF-коллекции (attributes, forms…). */
    private static final Map<String, String> SUB_OBJECT_TO_EMF_FEATURE = new LinkedHashMap<>();

    /**
     * Все написания имён типов МД одним набором, без учёта регистра: RU ед.ч. (включая алиасы),
     * RU мн.ч., EN ед.ч., EN мн.ч. (папка EDT) и мн.ч. под-объектов. Нужен там, где по одному
     * слову перед точкой надо понять, что это тип метаданных, а не произвольный идентификатор
     * («Справочник.Номенклатура» — полное имя, «Товар.Номенклатура» — обращение к реквизиту).
     * Собирается в конце статического блока из остальных таблиц.
     */
    private static final Set<String> MD_TYPE_TOKENS = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    // =========================================================================
    // Единая таблица: (RU ед.ч., EN ед.ч., EN мн.ч./папка)
    // =========================================================================

    static
    {
        add("Справочник",                   "Catalog",                      "Catalogs");
        add("Документ",                     "Document",                     "Documents");
        add("Перечисление",                 "Enum",                         "Enums");
        add("ПланОбмена",                   "ExchangePlan",                 "ExchangePlans");
        add("Обработка",                    "DataProcessor",                "DataProcessors");
        add("Отчет",                        "Report",                       "Reports");
        add("БизнесПроцесс",                "BusinessProcess",              "BusinessProcesses");
        add("Задача",                       "Task",                         "Tasks");
        add("Последовательность",           "Sequence",                     "Sequences");

        add("РегистрСведений",              "InformationRegister",          "InformationRegisters");
        add("РегистрНакопления",            "AccumulationRegister",         "AccumulationRegisters");
        add("РегистрБухгалтерии",           "AccountingRegister",           "AccountingRegisters");
        add("РегистрРасчета",               "CalculationRegister",          "CalculationRegisters");

        add("ПланВидовХарактеристик",       "ChartOfCharacteristicTypes",   "ChartsOfCharacteristicTypes");
        add("ПланСчетов",                   "ChartOfAccounts",              "ChartsOfAccounts");
        add("ПланВидовРасчета",             "ChartOfCalculationTypes",      "ChartsOfCalculationTypes");

        add("ОбщийМодуль",                  "CommonModule",                 "CommonModules");
        add("ОбщаяФорма",                   "CommonForm",                   "CommonForms");
        add("ОбщийМакет",                   "CommonTemplate",               "CommonTemplates");
        add("ОбщаяКартинка",                "CommonPicture",                "CommonPictures");
        add("ОбщаяКоманда",                 "CommonCommand",                "CommonCommands");
        add("ОбщийРеквизит",                "CommonAttribute",              "CommonAttributes");

        add("Константа",                    "Constant",                     "Constants");
        add("ОпределяемыйТип",              "DefinedType",                  "DefinedTypes");
        add("ПодпискаНаСобытие",            "EventSubscription",            "EventSubscriptions");
        add("РегламентноеЗадание",          "ScheduledJob",                 "ScheduledJobs");
        add("ФункциональнаяОпция",          "FunctionalOption",             "FunctionalOptions");
        add("ПараметрФункциональнойОпции",  "FunctionalOptionsParameter",   "FunctionalOptionsParameters");
        add("Роль",                         "Role",                         "Roles");
        add("Подсистема",                   "Subsystem",                    "Subsystems");
        add("ЯзыкКонфигурации",             "Language",                     "Languages");
        add("ЖурналДокументов",             "DocumentJournal",              "DocumentJournals");
        add("КритерийОтбора",               "FilterCriterion",              "FilterCriteria");
        add("ХранилищеНастроек",            "SettingsStorage",              "SettingsStorages");
        add("ПараметрСеанса",               "SessionParameter",             "SessionParameters");
        add("ГруппаКоманд",                 "CommandGroup",                 "CommandGroups");
        add("Бот",                          "Bot",                          "Bots");

        add("ВнешнийИсточникДанных",        "ExternalDataSource",           "ExternalDataSources");
        add("ВнешняяОбработка",             "ExternalDataProcessor",        "ExternalDataProcessors");
        add("ВнешнийОтчет",                 "ExternalReport",               "ExternalReports");
        add("ПакетXDTO",                    "XDTOPackage",                  "XDTOPackages");
        add("WebСервис",                    "WebService",                   "WebServices");
        add("HTTPСервис",                   "HTTPService",                  "HTTPServices");
        add("WSСсылка",                     "WSReference",                  "WSReferences");
        add("IntegrationService",           "IntegrationService",           "IntegrationServices");
        add("ЭлементСтиля",                 "StyleItem",                    "StyleItems");
        add("Стиль",                        "Style",                        "Styles");
        add("Интерфейс",                    "Interface",                    "Interfaces");
        addAlias("СтильОформления", "ЭлементСтиля");
        
        // Дочерние
        add("Форма", "Form", "Forms");
        add("Команда", "Command", "Commands");
        add("Макет", "Template", "Templates");
        add("Элемент", "Item", "Items");
        add("Справка", "Help", "Help");

        addAlias("ОбщийМодульПовторногоИспользования", "ОбщийМодуль");

        // ── Вложенные типы без папки ─────────────────────────────────────────
        add("Конфигурация",                     "Configuration",                null);
        add("МодульУправляемогоПриложения",     "ManagedApplicationModule",     null);
        add("МодульОбычногоПриложения",         "OrdinaryApplicationModule",    null);
        add("МодульВнешнегоСоединения",         "ExternalConnectionModule",     null);
        add("МодульОбъекта",                    "ObjectModule",                 null);
        add("МодульНабораЗаписей",              "RecordSetModule",              null);
        add("МодульМенеджера",                  "ManagerModule",                null);
        add("МодульМенеджераЗначения",          "ValueManagerModule",           null);
        add("МодульКоманды",                    "CommandModule",                null);
        add("МодульСеанса",                     "SessionModule",                null);
        add("Модуль",                           "Module",                       null);
        add("Форма",                            "Form",                         null);
        add("Команда",                          "Command",                      null);

        // ── Под-объекты (BM FQN) ─────────────────────────────────────────────
        add("Макет",               "Template",        null);
        add("ТабличнаяЧасть",      "TabularSection",  "TabularSections");
        add("Реквизит",            "Attribute",       "Attributes");
        add("Графа",               "Column",          null);
        add("Измерение",           "Dimension",       null);
        add("Ресурс",              "Resource",        null);
        add("Перерасчет",          "Recalculation",   null);
        add("ПризнакУчета",        "AccountingFlag",  null);
        add("ЗначениеПеречисления", "EnumValue",       null);

        SUB_OBJECT_TO_EMF_FEATURE.put("Attribute",      "attributes");
        SUB_OBJECT_TO_EMF_FEATURE.put("Column",         "columns");
        SUB_OBJECT_TO_EMF_FEATURE.put("TabularSection", "tabularSections");
        SUB_OBJECT_TO_EMF_FEATURE.put("Form",           "forms");
        SUB_OBJECT_TO_EMF_FEATURE.put("Template",       "templates");
        SUB_OBJECT_TO_EMF_FEATURE.put("Command",        "commands");
        SUB_OBJECT_TO_EMF_FEATURE.put("Dimension",      "dimensions");
        SUB_OBJECT_TO_EMF_FEATURE.put("Resource",       "resources");
        SUB_OBJECT_TO_EMF_FEATURE.put("EnumValue",      "enumValues");

        // ── RU ед.ч. → RU мн.ч. для менеджеров ─────────────────────────────
        // Используется в ПрямоеИмяМодуляИзПолного: МодульМенеджера → «Справочники.Валюты»
        RU_TO_RU_PLURAL.put("Справочник",             "Справочники");
        RU_TO_RU_PLURAL.put("Документ",               "Документы");
        RU_TO_RU_PLURAL.put("Перечисление",           "Перечисления");
        RU_TO_RU_PLURAL.put("ПланОбмена",             "ПланыОбмена");
        RU_TO_RU_PLURAL.put("ПланВидовХарактеристик", "ПланыВидовХарактеристик");
        RU_TO_RU_PLURAL.put("ПланСчетов",             "ПланыСчетов");
        RU_TO_RU_PLURAL.put("ПланВидовРасчета",       "ПланыВидовРасчета");
        RU_TO_RU_PLURAL.put("РегистрСведений",        "РегистрыСведений");
        RU_TO_RU_PLURAL.put("РегистрНакопления",      "РегистрыНакопления");
        RU_TO_RU_PLURAL.put("РегистрБухгалтерии",     "РегистрыБухгалтерии");
        RU_TO_RU_PLURAL.put("РегистрРасчета",         "РегистрыРасчета");
        RU_TO_RU_PLURAL.put("БизнесПроцесс",          "БизнесПроцессы");
        RU_TO_RU_PLURAL.put("Задача",                 "Задачи");
        RU_TO_RU_PLURAL.put("Обработка",              "Обработки");
        RU_TO_RU_PLURAL.put("Отчет",                  "Отчеты");

        for (Map.Entry<String, String> entry : RU_TO_RU_PLURAL.entrySet())
            RU_PLURAL_TO_RU.put(entry.getValue(), entry.getKey());

        SUB_OBJECT_RU_PLURAL.put("Команда",              "Команды"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Форма",                "Формы"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Макет",                "Макеты"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("ТабличнаяЧасть",       "ТабличныеЧасти"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Реквизит",             "Реквизиты"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Измерение",            "Измерения"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Ресурс",               "Ресурсы"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Перерасчет",           "Перерасчеты"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("ПризнакУчета",         "ПризнакиУчета"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("ЗначениеПеречисления", "ЗначенияПеречисления"); //$NON-NLS-1$ //$NON-NLS-2$
        SUB_OBJECT_RU_PLURAL.put("Элемент",              "Элементы"); //$NON-NLS-1$ //$NON-NLS-2$

        // ── Подписи узлов-групп в дереве поиска (с пробелами, как в UI EDT) ─────────────────
        // Подтверждено логом: «Общие формы», «Регистры сведений», «Документы», «Планы обмена».
        // Остальные — по аналогии (штатные русские названия веток EDT); если какая-то ветка
        // в конкретной версии EDT называется иначе — смотри лог «buildCanonicalMdPathFromNode: labels=...»
        // и добавь/поправь соответствующую строку ниже.
        TREE_GROUP_LABEL_TO_RU.put("Общие модули",                       "ОбщийМодуль");
        TREE_GROUP_LABEL_TO_RU.put("Общие формы",                        "ОбщаяФорма");
        TREE_GROUP_LABEL_TO_RU.put("Общие макеты",                       "ОбщийМакет");
        TREE_GROUP_LABEL_TO_RU.put("Общие картинки",                     "ОбщаяКартинка");
        TREE_GROUP_LABEL_TO_RU.put("Общие команды",                      "ОбщаяКоманда");
        TREE_GROUP_LABEL_TO_RU.put("Общие реквизиты",                    "ОбщийРеквизит");
        TREE_GROUP_LABEL_TO_RU.put("Роли",                               "Роль");
        TREE_GROUP_LABEL_TO_RU.put("Подсистемы",                         "Подсистема");
        TREE_GROUP_LABEL_TO_RU.put("Функциональные опции",               "ФункциональнаяОпция");
        TREE_GROUP_LABEL_TO_RU.put("Параметры функциональных опций",     "ПараметрФункциональнойОпции");
        TREE_GROUP_LABEL_TO_RU.put("Определяемые типы",                  "ОпределяемыйТип");
        TREE_GROUP_LABEL_TO_RU.put("Хранилища настроек",                 "ХранилищеНастроек");
        TREE_GROUP_LABEL_TO_RU.put("Параметры сеанса",                   "ПараметрСеанса");
        TREE_GROUP_LABEL_TO_RU.put("Языки",                              "ЯзыкКонфигурации");
        TREE_GROUP_LABEL_TO_RU.put("Подписки на события",                "ПодпискаНаСобытие");
        TREE_GROUP_LABEL_TO_RU.put("Регламентные задания",               "РегламентноеЗадание");
        TREE_GROUP_LABEL_TO_RU.put("Группы команд",                      "ГруппаКоманд");
        TREE_GROUP_LABEL_TO_RU.put("Боты",                               "Бот");
        TREE_GROUP_LABEL_TO_RU.put("Справочники",                        "Справочник");
        TREE_GROUP_LABEL_TO_RU.put("Документы",                          "Документ");
        TREE_GROUP_LABEL_TO_RU.put("Перечисления",                       "Перечисление");
        TREE_GROUP_LABEL_TO_RU.put("Планы обмена",                       "ПланОбмена");
        TREE_GROUP_LABEL_TO_RU.put("Обработки",                          "Обработка");
        TREE_GROUP_LABEL_TO_RU.put("Отчеты",                             "Отчет");
        TREE_GROUP_LABEL_TO_RU.put("Бизнес-процессы",                    "БизнесПроцесс");
        TREE_GROUP_LABEL_TO_RU.put("Задачи",                             "Задача");
        TREE_GROUP_LABEL_TO_RU.put("Последовательности",                 "Последовательность");
        TREE_GROUP_LABEL_TO_RU.put("Регистры сведений",                  "РегистрСведений");
        TREE_GROUP_LABEL_TO_RU.put("Регистры накопления",                "РегистрНакопления");
        TREE_GROUP_LABEL_TO_RU.put("Регистры бухгалтерии",               "РегистрБухгалтерии");
        TREE_GROUP_LABEL_TO_RU.put("Регистры расчета",                   "РегистрРасчета");
        TREE_GROUP_LABEL_TO_RU.put("Планы видов характеристик",          "ПланВидовХарактеристик");
        TREE_GROUP_LABEL_TO_RU.put("Планы счетов",                       "ПланСчетов");
        TREE_GROUP_LABEL_TO_RU.put("Планы видов расчета",                "ПланВидовРасчета");
        TREE_GROUP_LABEL_TO_RU.put("Журналы документов",                 "ЖурналДокументов");
        TREE_GROUP_LABEL_TO_RU.put("Критерии отбора",                    "КритерийОтбора");
        TREE_GROUP_LABEL_TO_RU.put("XDTO-пакеты",                        "ПакетXDTO");
        TREE_GROUP_LABEL_TO_RU.put("Web-сервисы",                        "WebСервис");
        TREE_GROUP_LABEL_TO_RU.put("HTTP-сервисы",                       "HTTPСервис");
        TREE_GROUP_LABEL_TO_RU.put("WS-ссылки",                          "WSСсылка");
        TREE_GROUP_LABEL_TO_RU.put("Элементы стиля",                     "ЭлементСтиля");
        TREE_GROUP_LABEL_TO_RU.put("Стили",                              "Стиль");
        TREE_GROUP_LABEL_TO_RU.put("Интерфейсы",                         "Интерфейс");
        TREE_GROUP_LABEL_TO_RU.put("Внешние источники данных",           "ВнешнийИсточникДанных");
        TREE_GROUP_LABEL_TO_RU.put("Внешние обработки",                  "ВнешняяОбработка");
        TREE_GROUP_LABEL_TO_RU.put("Внешние отчеты",                     "ВнешнийОтчет");
        TREE_GROUP_LABEL_TO_RU.put("Константы",                          "Константа");

        for (Map.Entry<String, String> entry : TREE_GROUP_LABEL_TO_RU.entrySet())
            RU_TO_GROUP_LABEL.put(entry.getValue(), entry.getKey());

        SYSTEM_LABEL_TO_SINGULAR.putAll(TREE_GROUP_LABEL_TO_RU);
        SYSTEM_LABEL_TO_SINGULAR.putAll(RU_PLURAL_TO_RU);
        for (Map.Entry<String, String> entry : SUB_OBJECT_RU_PLURAL.entrySet())
            SYSTEM_LABEL_TO_SINGULAR.put(entry.getValue(), entry.getKey());
        SYSTEM_LABEL_TO_SINGULAR.putAll(FOLDER_TO_EN_SING);

        MD_TYPE_TOKENS.addAll(RU_TO_EN_SING.keySet());
        MD_TYPE_TOKENS.addAll(RU_PLURAL_TO_RU.keySet());
        MD_TYPE_TOKENS.addAll(EN_SING_TO_RU.keySet());
        MD_TYPE_TOKENS.addAll(FOLDER_TO_RU.keySet());
        MD_TYPE_TOKENS.addAll(SUB_OBJECT_RU_PLURAL.values());
    }

    // =========================================================================
    // Методы поиска по одному имени типа
    // =========================================================================

    public static String ruToEnSing(String ru)             { return RU_TO_EN_SING.get(ru); }
    public static String enSingToRu(String enSing)         { return EN_SING_TO_RU.get(enSing); }
    public static String ruToFolder(String ru)             { return RU_TO_FOLDER.get(ru); }
    public static String enSingToFolder(String enSing)     { return EN_SING_TO_FOLDER.get(enSing); }
    public static String folderToRu(String folder)         { return FOLDER_TO_RU.get(folder); }
    public static String folderToEnSing(String folder)     { return FOLDER_TO_EN_SING.get(folder); }

    /**
     * «Справочник» → «Справочники».
     * Используется при формировании «прямого имени» менеджера объекта
     * (аналог {@code ирОбщий.ИмяТипаМДМножественноеИзЕдинЛкс} в ИР).
     *
     * @return RU мн.ч., или {@code null} если тип не известен
     */
    public static String ruToRuPlural(String ruSingular)   
    { 
        return RU_TO_RU_PLURAL.get(ruSingular); 
    }

    /**
     * «Справочники» → «Справочник». Обратное к {@link #ruToRuPlural}.
     */
    public static String ruPluralToRu(String ruPlural)
    {
        return RU_PLURAL_TO_RU.get(ruPlural);
    }

    /** Имена менеджеров во множественном числе («Справочники», «Документы», …). */
    public static java.util.Set<String> managerPluralNames()
    {
        return java.util.Collections.unmodifiableSet(RU_PLURAL_TO_RU.keySet());
    }

    /**
     * Подпись узла-группы в дереве панели поиска («Общие формы», «Планы обмена» — с пробелами,
     * как показывает EDT) → RU ед.ч. типа МД. См. {@link #TREE_GROUP_LABEL_TO_RU}.
     */
    public static String treeGroupLabelToRu(String label)
    {
        return TREE_GROUP_LABEL_TO_RU.get(label);
    }

    /**
     * Системное слово во множественном числе («Справочники», «Формы», «Catalogs») →
     * единственное («Справочник», «Форма», «Catalog»). Имена объектов и прочие
     * подписи, которых нет в таблицах типов, не трогает ({@code null}).
     */
    public static String systemLabelToSingular(String label)
    {
        if (label == null || label.isBlank())
            return null;
        return SYSTEM_LABEL_TO_SINGULAR.get(label.strip());
    }

    /**
     * RU ед.ч. типа МД → отображаемое RU мн.ч. для декорации папок-групп в дереве
     * (например, {@code MdObjectUsageDecorator}: «Tasks» → «Задача» → «Задачи»).
     * Порядок поиска: подпись группы дерева поиска (с пробелами, как в EDT) →
     * «менеджерское» мн.ч. ({@link #RU_TO_RU_PLURAL}) → мн.ч. дочерних типов без
     * своей папки ({@link #SUB_OBJECT_RU_PLURAL}).
     *
     * @return RU мн.ч., или {@code null}, если тип неизвестен
     */
    public static String ruSingularToGroupPlural(String ruSingular)
    {
        if (ruSingular == null)
            return null;
        String fromTreeLabel = RU_TO_GROUP_LABEL.get(ruSingular);
        if (fromTreeLabel != null)
            return fromTreeLabel;
        String fromManager = RU_TO_RU_PLURAL.get(ruSingular);
        if (fromManager != null)
            return fromManager;
        return SUB_OBJECT_RU_PLURAL.get(ruSingular);
    }

    /**
     * Имя папки EDT ({@code Catalogs}, {@code Forms}…) → отображаемое RU мн.ч. для декоратора
     * и фильтра «Структуры проекта» (например «Catalogs» → «Справочники»).
     *
     * @return RU мн.ч., или {@code null}, если папка не из таблицы типов МД
     */
    public static String folderToGroupPlural(String folderName)
    {
        String ru = folderToRu(folderName);
        if (ru == null)
            return null;
        String plural = ruSingularToGroupPlural(ru);
        return plural != null ? plural : ru;
    }

    /**
     * Первый сегмент точечной ссылки — известный корневой тип МД (ед.ч.)?
     * Например «Справочник», «Документ»; не «Справочники», не «ДлительныеОперации».
     */
    public static boolean isKnownMdRootType(String segment)
    {
        if (segment == null || segment.isBlank())
            return false;
        String ru = anyToRu(segment.strip());
        return ru != null && RU_TO_FOLDER.containsKey(ru);
    }

    /**
     * Слово — имя типа метаданных в любом написании (RU ед./мн. ч., EN ед./мн. ч.), без учёта
     * регистра? В отличие от {@link #isKnownMdRootType} сюда попадают и формы мн. ч.
     * («Справочники», «Catalogs»), и типы под-объектов («Реквизит», «Формы»), — то есть всё,
     * что может стоять перед точкой в полном имени объекта. См. {@link #MD_TYPE_TOKENS}.
     */
    public static boolean isMdTypeToken(String token)
    {
        return token != null && !token.isEmpty() && MD_TYPE_TOKENS.contains(token);
    }

    // =========================================================================
    // Нормализация из любой формы
    // =========================================================================

    public static String anyToRu(String type)
    {
        if (type == null) return null;
        if (RU_TO_EN_SING.containsKey(type)) return type;
        String r = EN_SING_TO_RU.get(type); if (r != null) return r;
        return FOLDER_TO_RU.get(type);
    }

    /**
     * Русское имя класса метаданных (BM/EMF, например {@code Catalog}, {@code CommonModule})
     * в отображаемое русское ({@code Справочник}, {@code ОбщийМодуль}). В отличие от
     * {@link #anyToRu}, при неизвестном типе возвращает исходную строку без изменений —
     * нужно, чтобы секционный фильтр ({@link SmartMatcher#matchesTree}) мог сопоставлять
     * русский текст фильтра с внутренним путём объекта (например {@code primary.getQualifiedName()}
     * в {@link ComfortNavigatorSearchEngine} или {@code description} в {@code OpenMdObjectItemsFilter}),
     * у которого первый (а иногда и промежуточные) сегмент — английское имя класса.
     */
    public static String ru(String enOrRu)
    {
        if (enOrRu == null)
            return null;
        String ru = anyToRu(enOrRu);
        return ru != null ? ru : enOrRu;
    }

    /** Переводит каждый {@code '.'}-сегмент строки по отдельности; сегменты вне словаря не трогает. */
    public static String translateDottedToRu(String dotted)
    {
        if (dotted == null || dotted.isEmpty())
            return dotted;
        StringBuilder result = new StringBuilder();
        // Пустые сегменты сохраняют точки, в том числе многоточие в подписях EDT.
        String[] parts = dotted.split("\\.", -1); //$NON-NLS-1$
        for (int i = 0; i < parts.length; i++)
        {
            if (i > 0) result.append('.');
            result.append(ru(parts[i]));
        }
        return result.toString();
    }

    /** Русское представление типа конкретного общего модуля с исходным именем модуля. */
    static String commonModuleTypeName(String typeName, String russianName)
    {
        String module = commonModuleTypeName(typeName);
        return module != null ? module : commonModuleTypeName(russianName);
    }

    private static String commonModuleTypeName(String typeName)
    {
        String prefix = "CommonModule"; //$NON-NLS-1$
        if (typeName == null)
            return null;
        if (typeName.startsWith(prefix + '.'))
            return ru(prefix) + typeName.substring(prefix.length());
        return typeName.startsWith("ОбщийМодуль.") ? typeName : null; //$NON-NLS-1$
    }

    /** Имя типа для русской диагностики. У конкретного общего модуля берём полное имя из модели. */
    public static String diagnosticTypeDisplayName(TypeItem type)
    {
        String name = McoreUtil.getTypeName(type);
        String russian = McoreUtil.getTypeNameRu(type);
        String module = commonModuleTypeName(name, russian);
        return module != null ? module : russian;
    }

    /** Первый тип, отличный от «Неопределено», и многоточие при наличии других имён типов. */
    public static String diagnosticTypeName(Iterable<?> types)
    {
        String firstName = null;
        String definedName = null;
        boolean multiple = false;
        for (Object candidate : types)
        {
            String name;
            String displayName;
            if (candidate instanceof TypeItem type)
            {
                name = McoreUtil.getTypeName(type);
                displayName = diagnosticTypeDisplayName(type);
            }
            else if (candidate instanceof String text)
            {
                name = text;
                displayName = commonModuleTypeName(text);
            }
            else
                continue;
            if (commonModuleTypeName(displayName) == null)
                displayName = translateDottedToRu(displayName == null || displayName.isBlank() ? name : displayName);
            if (displayName == null || displayName.isBlank())
                continue;
            if (firstName == null)
                firstName = displayName;
            else if (!firstName.equalsIgnoreCase(displayName))
                multiple = true;
            if (definedName == null && !"Undefined".equalsIgnoreCase(name) && !"Неопределено".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                definedName = displayName;
            if (definedName != null && multiple)
                return definedName + "..."; //$NON-NLS-1$
        }
        String selected = definedName != null ? definedName : firstName;
        return multiple ? selected + "..." : selected; //$NON-NLS-1$
    }

    public static String anyToEnSing(String type)
    {
        if (type == null) return null;
        if (EN_SING_TO_RU.containsKey(type)) return type;
        String e = RU_TO_EN_SING.get(type); if (e != null) return e;
        return FOLDER_TO_EN_SING.get(type);
    }

    public static String anyToFolder(String type)
    {
        if (type == null) return null;
        if (FOLDER_TO_RU.containsKey(type)) return type;
        String f = RU_TO_FOLDER.get(type); if (f != null) return f;
        return EN_SING_TO_FOLDER.get(type);
    }

    /**
     * Тип под-объекта (RU или EN) → имя EMF-коллекции родителя.
     * «Реквизит» / «Attribute» → {@code attributes}, «Форма» / «Form» → {@code forms} и т.д.
     */
    public static String subObjectTypeToEmfFeature(String categoryType)
    {
        if (categoryType == null) return null;
        String en = anyToEnSing(categoryType);
        return en != null ? SUB_OBJECT_TO_EMF_FEATURE.get(en) : null;
    }

    /** Число точек в полном имени — аналог {@code СтрЧислоВхождений(…, ".")} в RDT. */
    public static int countDots(String fullName)
    {
        if (fullName == null || fullName.isEmpty())
            return 0;
        int count = 0;
        for (int i = 0; i < fullName.length(); i++)
            if (fullName.charAt(i) == '.')
                count++;
        return count;
    }

    /** Первый сегмент полного имени — аналог {@code ПервыйФрагментЛкс}. */
    public static String firstSegment(String fullName)
    {
        if (fullName == null)
            return null;
        int dot = fullName.indexOf('.');
        return dot < 0 ? fullName : fullName.substring(0, dot);
    }

    /**
     * Крупный объект МД — «Тип.Имя» (тип с папкой EDT: справочник, регистр, план обмена…).
     * Дочерние объекты (реквизит, форма, модуль, значение перечисления…) → владелец.
     * Путь вида «Общие.ПланОбмена.Имя» → «ПланОбмена.Имя».
     */
    public static String toOwnerMdObjectRef(String fullName)
    {
        if (fullName == null || fullName.isBlank())
            return null;
        String trimmed = fullName.trim();
        String[] parts = trimmed.split("\\.", -1); //$NON-NLS-1$
        if (parts.length < 2)
            return trimmed;
        int rootIdx = indexOfRootMdTypeSegment(parts);
        if (rootIdx < 0 || rootIdx + 1 >= parts.length)
            return trimmed;
        return parts[rootIdx] + "." + parts[rootIdx + 1]; //$NON-NLS-1$
    }

    /** Полное имя уже является крупным объектом МД (не реквизит/форма/модуль…). */
    public static boolean isRootMdObjectRef(String fullName)
    {
        if (fullName == null || fullName.isBlank())
            return false;
        String owner = toOwnerMdObjectRef(fullName);
        return owner != null && owner.equals(fullName.trim());
    }

    private static int indexOfRootMdTypeSegment(String[] parts)
    {
        for (int i = 0; i < parts.length - 1; i++)
        {
            String ru = anyToRu(parts[i]);
            if (ru != null && RU_TO_FOLDER.containsKey(ru))
                return i;
        }
        return -1;
    }

    private static final Set<String> REFERENCE_TYPES_WITH_PREDEFINED = Set.of(
        "Справочник",                   //$NON-NLS-1$
        "Документ",                     //$NON-NLS-1$
        "ПланВидовХарактеристик",       //$NON-NLS-1$
        "ПланСчетов",                   //$NON-NLS-1$
        "ПланВидовРасчета",             //$NON-NLS-1$
        "ПланОбмена",                   //$NON-NLS-1$
        "БизнесПроцесс",                //$NON-NLS-1$
        "Задача",                       //$NON-NLS-1$
        "Catalog",                      //$NON-NLS-1$
        "Document",                     //$NON-NLS-1$
        "ChartOfCharacteristicTypes",   //$NON-NLS-1$
        "ChartOfAccounts",              //$NON-NLS-1$
        "ChartOfCalculationTypes",      //$NON-NLS-1$
        "ExchangePlan",                 //$NON-NLS-1$
        "BusinessProcess",              //$NON-NLS-1$
        "Task");                        //$NON-NLS-1$

    /** Порт {@code ЛиКорневойТипОбъектаСПредопределеннымЛкс} для нормализации 3-сегментных ссылок. */
    public static boolean isReferenceTypeWithPredefined(String rootType)
    {
        if (rootType == null || rootType.isEmpty())
            return false;
        if (REFERENCE_TYPES_WITH_PREDEFINED.contains(rootType))
            return true;
        String ru = anyToRu(rootType);
        if (ru != null && REFERENCE_TYPES_WITH_PREDEFINED.contains(ru))
            return true;
        String en = anyToEnSing(rootType);
        return en != null && REFERENCE_TYPES_WITH_PREDEFINED.contains(en);
    }

    // =========================================================================
    // Операции с полным именем («Тип.Имя» или «Папка/Имя»)
    // =========================================================================

    public static String toRuFullName(String fullName)
    {
        Parsed p = parse(fullName); if (p == null) return null;
        String ru = anyToRu(p.type); return ru == null ? null : ru + "." + p.name;
    }

    public static String toEnSingFullName(String fullName)
    {
        Parsed p = parse(fullName); if (p == null) return null;
        String en = anyToEnSing(p.type); return en == null ? null : en + "." + p.name;
    }

    public static String toFolderPath(String fullName)        { return toFolderPath(fullName, '/'); }
    public static String toFolderPath(String fullName, char sep)
    {
        Parsed p = parse(fullName); if (p == null) return null;
        String f = anyToFolder(p.type); return f == null ? null : f + sep + p.name;
    }

    public static String pathToRuFullName(String path)
    {
        Parsed p = parse(path); if (p == null) return null;
        String ru = anyToRu(p.type); return ru == null ? null : ru + "." + p.name;
    }

    public static String pathToEnSingFullName(String path)
    {
        Parsed p = parse(path); if (p == null) return null;
        String en = anyToEnSing(p.type); return en == null ? null : en + "." + p.name;
    }

    // =========================================================================
    // BM URI FQN → полное русское имя
    // =========================================================================

    /**
     * Конвертирует FQN из BM URI в полное русское имя.
     * <pre>
     *   "Catalog.Валюты"                        → "Справочник.Валюты"
     *   "Catalog.Валюты.Template.Классификатор" → "Справочник.Валюты.Макет.Классификатор"
     * </pre>
     */
    public static String bmFqnToRuFullName(String fqn)
    {
        if (fqn == null || fqn.isBlank()) return null;
        String[] parts = fqn.split("\\.", -1);
        if (parts.length < 2) return null;
        String typeRu = anyToRu(parts[0]);
        if (typeRu == null) return null;
        StringBuilder sb = new StringBuilder(typeRu).append('.').append(parts[1]);
        for (int i = 2; i + 1 < parts.length; i += 2)
        {
            String subTypeRu = anyToRu(parts[i]);
            if (subTypeRu != null) sb.append('.').append(subTypeRu).append('.').append(parts[i + 1]);
        }
        return sb.toString();
    }

    // =========================================================================
    // Типы модулей: имя файла .bsl → русское имя типа модуля
    // =========================================================================

    /**
     * Имя файла BSL (без пути) → русское имя типа модуля.
     * <pre>
     *   "ObjectModule.bsl"    → "МодульОбъекта"
     *   "ManagerModule.bsl"   → "МодульМенеджера"
     *   "RecordSetModule.bsl" → "МодульНабораЗаписей"
     *   "Module.bsl"          → "Модуль"
     * </pre>
     */
    private static final java.util.Map<String, String> BSL_FILENAME_TO_MODULE_RU
            = new java.util.LinkedHashMap<>();

    /**
     * Суффиксы русского пути, которые обозначают тип модуля или формы
     * (последний сегмент полного имени объекта МД).
     */
    private static final java.util.Set<String> MODULE_TYPE_SUFFIXES_SET
            = new java.util.HashSet<>();

    static
    {
        BSL_FILENAME_TO_MODULE_RU.put("ObjectModule.bsl",                 "МодульОбъекта");
        BSL_FILENAME_TO_MODULE_RU.put("ManagerModule.bsl",                "МодульМенеджера");
        BSL_FILENAME_TO_MODULE_RU.put("RecordSetModule.bsl",              "МодульНабораЗаписей");
        BSL_FILENAME_TO_MODULE_RU.put("Module.bsl",                       "Модуль");
        BSL_FILENAME_TO_MODULE_RU.put("ManagedApplicationModule.bsl",     "МодульУправляемогоПриложения");
        BSL_FILENAME_TO_MODULE_RU.put("OrdinaryApplicationModule.bsl",    "МодульОбычногоПриложения");
        BSL_FILENAME_TO_MODULE_RU.put("ExternalConnectionModule.bsl",     "МодульВнешнегоСоединения");
        BSL_FILENAME_TO_MODULE_RU.put("SessionModule.bsl",                "МодульСеанса");
        BSL_FILENAME_TO_MODULE_RU.put("ValueManagerModule.bsl",           "МодульМенеджераЗначения");
        BSL_FILENAME_TO_MODULE_RU.put("CommandModule.bsl",                "МодульКоманды");

        MODULE_TYPE_SUFFIXES_SET.add("МодульОбъекта");
        MODULE_TYPE_SUFFIXES_SET.add("МодульМенеджера");
        MODULE_TYPE_SUFFIXES_SET.add("МодульНабораЗаписей");
        MODULE_TYPE_SUFFIXES_SET.add("МодульМенеджераЗначения");
        MODULE_TYPE_SUFFIXES_SET.add("МодульКоманды");
        MODULE_TYPE_SUFFIXES_SET.add("МодульСеанса");
        MODULE_TYPE_SUFFIXES_SET.add("МодульУправляемогоПриложения");
        MODULE_TYPE_SUFFIXES_SET.add("МодульОбычногоПриложения");
        MODULE_TYPE_SUFFIXES_SET.add("МодульВнешнегоСоединения");
        MODULE_TYPE_SUFFIXES_SET.add("Модуль");
        MODULE_TYPE_SUFFIXES_SET.add("Форма");
    }

    /**
     * Имя файла BSL → русское имя типа модуля.
     * @return например {@code "МодульОбъекта"}, или {@code null} если неизвестен
     */
    public static String bslFilenameToModuleRu(String filename)
    {
        return BSL_FILENAME_TO_MODULE_RU.get(filename);
    }

    /** Модуль самой конфигурации: имя ссылки не содержит типа и имени объекта МД. */
    public static boolean isConfigurationModule(String moduleTypeRu)
    {
        if (moduleTypeRu == null)
            return false;
        return switch (moduleTypeRu)
        {
            case "МодульУправляемогоПриложения", "МодульОбычногоПриложения", //$NON-NLS-1$ //$NON-NLS-2$
                    "МодульВнешнегоСоединения", "МодульСеанса" -> true; //$NON-NLS-1$ //$NON-NLS-2$
            default -> false;
        };
    }

    /**
     * Является ли строка суффиксом-типом модуля (или формы) в полном пути МД.
     * Например {@code "МодульМенеджера"}, {@code "Форма"} — {@code true}.
     */
    public static boolean isModuleTypeSuffix(String suffix)
    {
        return MODULE_TYPE_SUFFIXES_SET.contains(suffix);
    }

    /**
     * Преобразует полное имя модуля в «прямое» имя для документирующих ссылок.
     * Точный порт функции {@code ирОбщий.ПрямоеИмяМодуляИзПолного} из приложения ИР.
     *
     * <pre>
     *   "Справочник.Валюты.МодульОбъекта"    → "СправочникОбъект.Валюты"
     *   "Справочник.Валюты.МодульМенеджера"  → "Справочники.Валюты"
     *   "Обработка.Код.МодульКоманды"        → "Обработка.Код"
     *   "ОбщийМодуль.МойМодуль"              → "МойМодуль"
     *   "ОбщийМодуль.МойМодуль.Модуль"       → "МойМодуль"
     * </pre>
     *
     * @return прямое имя модуля, или пустая строка если не определяется
     */
    public static String directModuleName(String modulePath)
    {
        if (modulePath == null || modulePath.isBlank()) return "";

        String[] arr = modulePath.split("\\.", -1);
        if (arr.length == 1) return ""; // внешний модуль

        java.util.List<String> parts = new java.util.ArrayList<>(java.util.Arrays.asList(arr));
        int last = parts.size() - 1;

        if (last >= 1 && "Форма".equals(parts.get(last)))
        {
            parts.remove(last);
        }
        else if ("МодульОбъекта".equals(parts.get(last)))
        {
            parts.remove(last);
            parts.set(0, parts.get(0) + "Объект");
        }
        else if ("МодульКоманды".equals(parts.get(last)))
        {
            parts.remove(last);
        }
        else if ("МодульМенеджера".equals(parts.get(last)))
        {
            parts.remove(last);
            String ruPlural = ruToRuPlural(parts.get(0));
            if (ruPlural != null) parts.set(0, ruPlural);
        }
        else if ("ОбщийМодуль".equals(parts.get(0)))
        {
            parts.remove(0);
        }

        // Убрать завершающий "Модуль" (общий финальный шаг)
        if (!parts.isEmpty() && "Модуль".equals(parts.get(parts.size() - 1)))
            parts.remove(parts.size() - 1);

        return String.join(".", parts);
    }

    // =========================================================================
    // Совместимость
    // =========================================================================

    public static Map<String, String> getRuToFolderMap()
    {
        return Collections.unmodifiableMap(RU_TO_FOLDER);
    }

    // =========================================================================
    // Регистрация
    // =========================================================================

    private static void add(String ru, String enSing, String enPlur)
    {
        RU_TO_EN_SING.put(ru, enSing);
        EN_SING_TO_RU.put(enSing, ru);
        if (enPlur != null)
        {
            RU_TO_FOLDER.put(ru, enPlur);
            EN_SING_TO_FOLDER.put(enSing, enPlur);
            FOLDER_TO_RU.put(enPlur, ru);
            FOLDER_TO_EN_SING.put(enPlur, enSing);
        }
    }

    private static void addAlias(String ruAlias, String ruCanonical)
    {
        String enSing = RU_TO_EN_SING.get(ruCanonical);
        String folder = RU_TO_FOLDER.get(ruCanonical);
        if (enSing != null) RU_TO_EN_SING.put(ruAlias, enSing);
        if (folder != null) RU_TO_FOLDER.put(ruAlias, folder);
    }

    // =========================================================================
    // Разбор строки «Тип.Имя» или «Папка/Имя»
    // =========================================================================

    private static final class Parsed { final String type, name; Parsed(String t, String n) { type=t; name=n; } }

    private static Parsed parse(String s)
    {
        if (s == null || s.isBlank()) return null;
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (c == '.' || c == '/' || c == '\\')
            {
                String type = s.substring(0, i), name = s.substring(i + 1);
                return (type.isBlank() || name.isBlank()) ? null : new Parsed(type, name);
            }
        }
        return null;
    }

    public static String ruToEnSingRequired(String ru)
    {
        return RU_TO_EN_SING.get(ru);
    }

    /**
     * Конвертирует полное имя (RU или EN) в FQN BM URI.
     * Обратная операция к {@link #bmFqnToRuFullName}.
     * Русские сегменты переводит в EN ед.ч., английские пропускает как есть.
     * <pre>
     *   "Справочник.Валюты"                        → "Catalog.Валюты"
     *   "Catalog.Валюты"                           → "Catalog.Валюты"
     *   "Справочник.Валюты.Макет.Классификатор"    → "Catalog.Валюты.Template.Классификатор"
     *   "Catalog.Валюты.Template.Классификатор"    → "Catalog.Валюты.Template.Классификатор"
     *   "Справочник.Валюты.МодульОбъекта"           → "Catalog.Валюты.ObjectModule"
     *   "Document.Заказ.Command.Провести"          → "Document.Заказ.Command.Провести"
     * </pre>
     *
     * @return FQN BM URI, или {@code null} если не удалось разобрать
     */
    public static String anyFullNameToBmFqn(String fullName)
    {
        if (fullName == null || fullName.isBlank()) return null;
        String[] parts = fullName.split("\\.", -1);
        if (parts.length < 2) return null;

        // Первый сегмент: определяем язык и нормализуем в EN ед.ч.
        String typeEn = anyToEnSing(parts[0]);
        if (typeEn == null) return null;
        StringBuilder sb = new StringBuilder(typeEn).append('.').append(parts[1]);

        // Последующие пары: тип под-объекта + имя
        for (int i = 2; i + 1 < parts.length; i += 2)
        {
            String subTypeEn = anyToEnSing(parts[i]);
            if (subTypeEn != null)
            {
                sb.append('.').append(subTypeEn).append('.').append(parts[i + 1]);
            }
        }
        return sb.toString();
    }
}
