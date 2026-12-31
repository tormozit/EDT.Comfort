package tormozit;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.contentassist.ContentAssistEvent;
import org.eclipse.jface.text.contentassist.ContentAssistant;
import org.eclipse.jface.text.contentassist.ICompletionListener;
import org.eclipse.jface.text.contentassist.ICompletionListenerExtension2;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.ColumnViewerEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationStrategy;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TableViewerEditor;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;

import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMockMethod;
import com._1c.g5.v8.dt.bsl.model.DeclareStatement;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.ExplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.ImplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.form.model.FormVisualEntity;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.Ctor;
import com._1c.g5.v8.dt.mcore.DuallyNamedElement;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.AbstractForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;

/**
 * Премии слов списка автодополнения без ИР — перенос из ИР ({@code ирКлсПолеТекстаПрограммы}):
 * ожидаемый тип ({@code РассчитатьОжидаемыйТипВыражения}, {@code ТаблицаОжидаемыхТиповПараметраМетода},
 * {@code ПрименитьОжидаемыйТипВТаблицеСлов}, {@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов}), частота
 * членов в тексте метода и статистика выбора слов ({@code ПоднятьРейтингиСловИзТаблицыВесов}). Премия —
 * второй ключ сортировки после рейтинга фильтра ({@link SmartContentAssistProcessor#compareProposals}), в
 * единицах {@code МножительРейтинга} ИР. Слово с премией, при которой ИР разрешает автооткрытие
 * ({@code мСтрокаЛучшегоСлова}), разрешает автооткрытие при любом триггере ({@link #hasAutoOpenWord}).
 *
 * <p>Снимок премий один на контекст: документ, начало выражения у каретки и текст перед ним. Модель
 * читается один раз ({@link ContentAssistSessionReloader#readOnlyForContentAssist}) и только в
 * фоновом потоке; в UI-потоке снимок лишь читается, а если его нет — считается фоновым заданием,
 * после которого открытое окно списка обновляется.
 *
 * <p>Слова, которых нет у EDT (генераторы кода, конструкции, копии строк выше, {@code Новый Тип},
 * {@code Тип("…")}, {@code Метаданные.СвойстваОбъектов.…}), добавляет {@link AddedWords} — строками
 * {@link BslAddedWordProposal} ({@link #withAddedWords}).
 *
 * <p>Из строковых и ссылочных литералов перенесена премия имени типа в {@code ТипЗнч(Х) = Тип("…")}.
 * Остальные премии литералов (в том числе имена событий {@code УстановитьДействие}) не перенесены.
 */
final class BslExpectedTypePremiums
{
    private static final String LOG = "expected-type"; //$NON-NLS-1$
    /** Синтетический ключ премии автооткрытия после «Перейти »: метки есть в методе. */
    private static final String GOTO_LABEL_AUTO_OPEN_KEY = "~goto"; //$NON-NLS-1$
    private static volatile long foreignParameterRevision;
    /** {@code КонстантаМаксСловПроверятьДляОжидаемогоТипа}. */
    private static final int MAX_WORDS_FOR_TYPE = 200;
    private static final int MAX_TYPES_TO_CHECK = 3;
    private static final int PRECEDING_TEXT_LENGTH = 200;
    /** {@code МаксДлинаМалых} нечёткого поиска ИР. */
    private static final int FUZZY_SMALL_LENGTH = 8;
    /** Сверок нечёткого поиска с ИР на один контекст. */
    /** {@code ИмяПеременнойВозвращаемогоЗначения}: «Возврат» ИР читает как присваивание этой переменной. */
    private static final String RETURN_VARIABLE = "Воз073"; //$NON-NLS-1$
    private static final String GLOBAL_CONTEXT = "Глобальный"; //$NON-NLS-1$
    /** ИР {@code ТипКонтекстаСтатистики}: место имени типа без родителя («Новый …», «Тип("…")», тип в комментарии). */
    private static final String TYPE_NAME_CONTEXT = "<ИмяТипа>"; //$NON-NLS-1$
    /** {@code ЯзыкПрограммы} ИР в статистике выбора: модуль и язык запросов. */
    private static final int MODULE_LANGUAGE = 0;
    private static final int QUERY_LANGUAGE = 1;
    private static final String UNDEFINED = "Неопределено"; //$NON-NLS-1$
    private static final String BOOLEAN = "Булево"; //$NON-NLS-1$
    private static final String NUMBER = "Число"; //$NON-NLS-1$
    private static final String STRING = "Строка"; //$NON-NLS-1$
    private static final String STRUCTURE = "Структура"; //$NON-NLS-1$
    private static final String FILL_PROPERTY_VALUES = "ЗаполнитьЗначенияСвойств"; //$NON-NLS-1$
    /** {@code шПростоеВыражениеПрограммы} — без скобок вызова и индекса. */
    private static final String SIMPLE_EXPRESSION = "[\\p{L}_][\\p{L}\\p{N}_]*(?:\\.[\\p{L}_][\\p{L}\\p{N}_]*)*"; //$NON-NLS-1$
    private static final Pattern IDENTIFIER = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*"); //$NON-NLS-1$
    private static final Pattern LOOP_ITERATOR = Pattern.compile(
        "(?iu)Для\\s+Каждого\\s+([\\p{L}_][\\p{L}\\p{N}_]*)\\s+Из\\s+[^\\r\\n]+\\s+Цикл$"); //$NON-NLS-1$
    private static final Pattern LOOP_ITERATOR_PREFIX = Pattern.compile(
        "(?iu)(?:^|[;\\h\\r\\n])Для\\h+Каждого\\h+\\z"); //$NON-NLS-1$
    private static final Pattern LOOP_ITERATOR_SUFFIX = Pattern.compile(
        "(?iu)\\h+Из\\h+([\\p{L}_].*?)\\h+Цикл(?=\\h|;|$)"); //$NON-NLS-1$
    private static final Pattern LOOP_COLLECTION_TOKEN = Pattern.compile(IDENTIFIER.pattern() + "|[()\\[\\]]"); //$NON-NLS-1$
    private static final Pattern TYPE_OF = Pattern.compile(
        "(?iu)(?:^|[^\\p{L}\\p{N}_.])ТипЗнч\\s*\\(\\s*(" + SIMPLE_EXPRESSION + ")\\s*\\)\\s*(?:=|<>)$"); //$NON-NLS-1$ //$NON-NLS-2$
    /** Сегмент имени типа в сравнении с ТипЗнч; группа 2 — уже пройденные уровни имени. */
    private static final Pattern TYPE_LITERAL = Pattern.compile(
        "(?iu)(?:^|[^\\p{L}\\p{N}_.])(?:ТипЗнч|TypeOf)\\s*\\(\\s*(" + SIMPLE_EXPRESSION //$NON-NLS-1$
            + ")\\s*\\)\\s*(?:=|<>)\\s*(?:Тип|Type)\\s*\\(\\s*\"([\\p{L}\\p{N}_.]*)$"); //$NON-NLS-1$
    private static final Set<String> UNLIKE_FORBIDDEN_TYPES = Set.of("неопределено", "булево", "строка", "число", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "дата", "null", "массив", "списокзначений", "структура", "таблицазначений", "строкатаблицызначений", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$
        "данныеформыструктура", "данныеформыколлекция", "данныеформыэлементколлекции"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    /** Типы, для которых ИР не ищет менеджер перечисления ({@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов}). */
    private static final Set<String> ENUM_RETRY_EXCLUDED = Set.of("строка", "число", "булево", "массив", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "структура"); //$NON-NLS-1$
    private static final Set<String> PRIMITIVE_TYPES = Set.of("неопределено", "булево", "строка", "число", "дата", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
        "null"); //$NON-NLS-1$
    /**
     * Корневые типы с предопределёнными значениями или метассылками ({@code ЛиКорневойТипОбъектаСПредопределеннымЛкс},
     * {@code ЛиТипТаблицыМетассылкиЛкс}) и их менеджеры глобального контекста.
     */
    private static final Map<String, String> ROOT_TYPE_MANAGERS = Map.of(
        "справочник", "Справочники", //$NON-NLS-1$ //$NON-NLS-2$
        "плансчетов", "ПланыСчетов", //$NON-NLS-1$ //$NON-NLS-2$
        "планвидовхарактеристик", "ПланыВидовХарактеристик", //$NON-NLS-1$ //$NON-NLS-2$
        "планвидоврасчета", "ПланыВидовРасчета", //$NON-NLS-1$ //$NON-NLS-2$
        "перечисление", "Перечисления"); //$NON-NLS-1$ //$NON-NLS-2$
    /** Системное свойство «текущего» элемента → коллекция, из которой его выбирают (ИР, стр. 18211). */
    private static final Map<String, String> CURRENT_ITEM_COLLECTIONS = Map.of(
        "текущаяобласть@табличныйдокумент", "Области", //$NON-NLS-1$ //$NON-NLS-2$
        "текущаяколонка@табличноеполе", "Колонки", //$NON-NLS-1$ //$NON-NLS-2$
        "текущаястраница@панель", "Страницы", //$NON-NLS-1$ //$NON-NLS-2$
        "текущаястраница@расширениегруппыформыдлястраниц", "ПодчиненныеЭлементы", //$NON-NLS-1$ //$NON-NLS-2$
        "текущаястраница@группаформы", "ПодчиненныеЭлементы", //$NON-NLS-1$ //$NON-NLS-2$
        "текущийэлемент@таблицаформы", "ПодчиненныеЭлементы", //$NON-NLS-1$ //$NON-NLS-2$
        "текущийэлемент@форма", "ЭлементыФормы", //$NON-NLS-1$ //$NON-NLS-2$
        "текущийэлемент@формаклиентскогоприложения", "Элементы"); //$NON-NLS-1$ //$NON-NLS-2$
    /** Коллекции, у которых индекс — ещё и имя (ИР: тип есть в {@code ТаблицаШаблоновКонтекстов}). */
    private static final Set<String> NAMED_INDEX_TYPES = Set.of("структура", "фиксированнаяструктура", //$NON-NLS-1$ //$NON-NLS-2$
        "строкатаблицызначений", "строкадеревазначений", "данныеформыструктура", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "данныеформыэлементколлекции", "данныеформыэлементдерева", "формаклиентскогоприложения"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

    /**
     * Место списка: начало выражения ({@code Объект.} входит), родитель до точки и текст перед выражением.
     *
     * @param caret    каретка при расчёте (на месте не сравнивается)
     * @param selected выделенный текст на начало сессии автодополнения ({@code ВыделенныйТекст} ИР)
     */
    private record Context(IDocument document, int start, int anchor, String parent, String preceding,
        int precedingStart, int caret, String selected, LoopCollection loopCollection)
    {
        boolean sameAs(Context other)
        {
            return other != null && document == other.document && start == other.start
                && parent.equals(other.parent) && preceding.equals(other.preceding) && selected.equals(other.selected)
                && java.util.Objects.equals(loopCollection, other.loopCollection);
        }

        /** Для показа готовых имён, пока модель догоняет ввод перед выражением коллекции. */
        boolean sameIteratorSite(Context other)
        {
            return loopCollection != null && other != null && other.loopCollection != null
                && document == other.document && anchor == other.anchor && preceding.equals(other.preceding)
                && loopCollection.text().equals(other.loopCollection.text());
        }
    }

    private record LoopCollection(int offset, String text, String lastFragment)
    {
    }

    /** Выделение в редакторе на начало сессии автодополнения. */
    private record Selection(IDocument document, int offset, String text)
    {
    }

    private static volatile Selection assistSelection;

    /**
     * Результат {@code РассчитатьОжидаемыйТипВыражения}.
     *
     * @param systemEnum     среди ожидаемых типов есть системное перечисление
     * @param systemProperty приёмник — системное свойство: {@code имя@тип владельца} в нижнем регистре
     */
    private record Expectation(List<String> types, String receiver, String token, String callMethod,
        int parameterIndex, boolean systemEnum, String systemProperty, boolean formalParameter, List<TypeItem> typeItems,
        List<String> matchingTypes, Boolean booleanDefault, String formalParameterName)
    {
        /** Только «Неопределено» — ожидаемый тип неизвестен; смешанный набор сохраняется целиком. */
        Expectation
        {
            if (types != null && types.size() == 1 && (UNDEFINED.equalsIgnoreCase(types.get(0))
                || "Undefined".equalsIgnoreCase(types.get(0)))) //$NON-NLS-1$
            {
                types = new ArrayList<>();
                matchingTypes = List.of();
                typeItems = List.of();
            }
        }

        Expectation(List<String> types, String receiver, String token, String callMethod, int parameterIndex,
            boolean systemEnum, String systemProperty, boolean formalParameter, List<TypeItem> typeItems)
        {
            this(types, receiver, token, callMethod, parameterIndex, systemEnum, systemProperty, formalParameter,
                typeItems, typeItems.isEmpty() ? List.copyOf(types) : matchingTypeNames(typeItems), null, ""); //$NON-NLS-1$
        }

        Expectation(List<String> types, String receiver, String token, String callMethod, int parameterIndex,
            boolean systemEnum, String systemProperty, boolean formalParameter)
        {
            this(types, receiver, token, callMethod, parameterIndex, systemEnum, systemProperty, formalParameter,
                List.of());
        }

        /** Ожидание не из формального параметра вызова. */
        Expectation(List<String> types, String receiver, String token, String callMethod, int parameterIndex,
            boolean systemEnum, String systemProperty)
        {
            this(types, receiver, token, callMethod, parameterIndex, systemEnum, systemProperty, false);
        }
    }

    /**
     * Всё, что читается из модели для места списка.
     *
     * @param statisticsContext {@code ТипКонтекстаСтатистики}: {@value #GLOBAL_CONTEXT} или тип родителя
     * @param frequencies       частота членов родителя в тексте метода: {@code m:}/{@code p:} + имя
     */
    /**
     * @param predefinedTypes значения, которые EDT предлагает для ожидаемого типа без типа в строке: имя
     *                        значения системного перечисления или приставка {@code Объект.} предопределённого
     *                        значения (в нижнем регистре) → тип
     */
    private record Scene(Expectation expectation, String statisticsContext, boolean insideExpression,
        Map<String, Integer> frequencies, String receiverLine, String expectedTypeText, Map<String, String> predefinedTypes,
        Facts facts, List<String> literalTypes, List<String> parentDisplayTypes, Map<String, String> memberNames,
        Map<String, List<String>> memberTypes, Set<String> rowColumns, String legacyStatisticsContext, String specializedParentLabel)
    {
        /** Типы приёмника без слишком широких ({@link #BROAD_TYPES}), в нижнем регистре. */
        Set<String> strongReceiverTypes()
        {
            Set<String> result = new HashSet<>();
            if (expectation == null)
                return result;
            List<String> types = expectation.matchingTypes();
            if (types.isEmpty())
            {
                String byName = typeFromReceiverName(expectation);
                types = byName != null && !byName.isEmpty() ? List.of(byName) : List.of();
            }
            for (String type : types)
            {
                if (!BROAD_TYPES.contains(lower(type)))
                    result.add(lower(type));
            }
            return result;
        }
    }

    /** Типы, совместимые почти со всем: совпадение по ним не считается сильным. */
    private static final Set<String> BROAD_TYPES = Set.of("неопределено", "undefined", "null", "произвольный", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "arbitrary", "?"); //$NON-NLS-1$ //$NON-NLS-2$

    /**
     * Сильно ли тип строки списка ({@code <А, Б>} или {@code А}) совместим с типом приёмника места: есть общий
     * тип, кроме слишком широких. Без слов ИР — при них список оформляет ИР.
     */
    static boolean isStrongReceiverType(ICompletionProposal proposal, String typeText)
    {
        if (typeText == null || typeText.isBlank())
            return false;
        // Литерал запроса: снимка модуля нет, ожидаемый тип — у самой строки списка.
        List<String> queryTypes = BslQueryLiteralSupport.expectedTypesOf(proposal);
        Set<String> receiver;
        if (queryTypes != null)
        {
            receiver = new HashSet<>();
            for (String type : queryTypes)
                receiver.add(lower(type));
        }
        else
        {
            Snapshot snapshot = active;
            if (snapshot == null)
                return false;
            receiver = snapshot.scene().strongReceiverTypes();
            SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
            if (processor != null && processor.hasIrProposalsForCurrentContext())
                return false;
        }
        if (receiver.isEmpty())
            return false;
        for (String type : splitTypeText(typeText))
        {
            for (String expected : receiver)
            {
                if (!BROAD_TYPES.contains(lower(type)) && compatibleType(type, expected))
                    return true;
            }
        }
        return false;
    }

    /** Строка таблицы слов: имя, типы (через запятую в ИР), метод ли, переменная ли. */
    private record Word(String key, String name, List<String> types, boolean method, boolean local)
    {
        boolean hasType(String typeName)
        {
            for (String type : types)
            {
                if (compatibleType(type, typeName)
                    // Варианты формы ИР: расширения формы совместимы с «Форма…»
                    || lower(type).startsWith("расширениеформы") && lower(typeName).startsWith("форма")) //$NON-NLS-1$ //$NON-NLS-2$
                    return true;
            }
            return false;
        }

        /** Тип менеджера системного перечисления {@code typeName}: {@code Перечисление<Тип>} (и {@code …Менеджер}). */
        boolean hasEnumManagerType(String typeName)
        {
            String manager = lower("Перечисление" + typeName); //$NON-NLS-1$
            for (String type : types)
            {
                String compact = lower(type).replace(" ", ""); //$NON-NLS-1$ //$NON-NLS-2$
                if (compact.equals(manager) || compact.equals(manager + "менеджер") //$NON-NLS-1$
                    || compact.endsWith("." + manager)) //$NON-NLS-1$
                    return true;
            }
            return false;
        }
    }

    /** Премии слов и слова, дающие право на автооткрытие ({@code ВключатьАвтоОткрытие} ИР). */
    record Premiums(Map<String, Integer> values, Set<String> autoOpen)
    {
        static Premiums empty()
        {
            return new Premiums(new HashMap<>(), new HashSet<>());
        }
    }

    /** @param added слова, которых нет у EDT ({@link AddedWords}) */
    private record Snapshot(Context context, Scene scene, IProject project, Map<String, List<String>> variableTypes,
        Premiums premiums, Set<String> evaluated, List<BslAddedWordProposal> added,
        Set<ICompletionProposal> knownProposals, Map<ICompletionProposal, Boolean> assignmentAllowed)
    {
        /** Только ссылки: getDisplayString может запускать дорогое построение StyledString EDT. */
        boolean covers(ICompletionProposal[] list)
        {
            for (ICompletionProposal proposal : list)
            {
                ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
                if (!(raw instanceof BslAddedWordProposal) && !knownProposals.contains(raw))
                    return false;
            }
            return true;
        }
    }

    private static Set<ICompletionProposal> proposalIdentities(ICompletionProposal[] list, Snapshot previous)
    {
        Set<ICompletionProposal> result = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        if (previous != null)
            result.addAll(previous.knownProposals());
        for (ICompletionProposal proposal : list)
            result.add(SmartContentAssistProcessor.unwrapProposal(proposal));
        return Collections.unmodifiableSet(result);
    }

    /**
     * Сведения модели для новых слов и первой половины {@code ПрименитьОжидаемыйТипВТаблицеСлов}
     * ({@link AddedWords}); читаются вместе со снимком.
     *
     * @param bodyStartLine        {@code мНомерПервойСтрокиТелаМетода} (с 0); {@code -1} — вне метода
     * @param parentTypes          типы родителя ({@code мСтруктураТипаКонтекста}), первый — главный
     * @param parentCollection     у главного типа родителя есть тип элемента коллекции
     * @param parentIndexed        у главного типа родителя числовой индекс ({@code ЕстьЧисловойИндекс})
     * @param parentSystemEnum     родитель — системное перечисление
     * @param constructorTypes     ожидаемые типы с конструктором {@code Новый} (в нижнем регистре)
     * @param nestedTypes          {@code ИменаВложенныхТипов}: типы {@code Х} у {@code ТипЗнч(Х) =} либо
     *                             типы результата вызова для параметра типа {@code Тип}
     * @param objectPropertyEnums  перечисления {@code Метаданные.СвойстваОбъектов} (в нижнем регистре)
     * @param formClient           модуль формы, метод на клиенте ({@code КлиентУправляемоеПриложение})
     * @param structureConstructor аргумент {@code Новый Структура(…)}
     * @param locals               переменные метода и модуля ({@code АнализаторСПолнойТаблицейСловМетода})
     * @param receiverProperties   свойства объекта слева от {@code =} ({@code ИмяЛевогоОбъекта})
     * @param selectionExpression  выделение точно совпадает с выражением AST (без внешних пробелов)
     * @param selectionTypes       типы выделенного выражения
     * @param queryTotals          родитель — {@code РезультатЗапроса}: колонки {@code ИТОГИ ПО} его запроса
     *                             ({@code Построитель.Измерения} ИР); {@code null} — текст запроса не определён
     * @param betweenMethods       место вне метода ({@code ЛиМеждуМетодами})
     * @param moduleType           вид модуля; {@code null} — не определён
     * @param commonModuleGroups   слова {@code База_} групп общих модулей глобального контекста
     *                             ({@link CommonModuleAssistGroups}); после точки — пусто
     * @param methodParameters    имена параметров текущего метода в порядке объявления
     * @param tempTableColumns     родитель — {@code Колонки} временной таблицы менеджера ({@code М.Таблицы["Вт"]}): её
     *                             колонки (метаданные {@code ВременнаяТаблицаЗапроса} ИР); {@code null} — не определены
     * @param queryAllowed         контекст допускает создание запроса (условие флагов компиляции ИР)
     * @param loopElementTypes     типы элемента коллекции в объявлении итератора
     */
    private record Facts(int bodyStartLine, List<String> parentTypes, boolean parentCollection, boolean parentIndexed,
        boolean parentSystemEnum, Set<String> constructorTypes, List<String> nestedTypes,
        Set<String> objectPropertyEnums, boolean formClient, boolean structureConstructor, List<Local> locals,
        List<Local> receiverProperties, boolean selectionExpression, List<String> selectionTypes,
        List<String> queryTotals, boolean betweenMethods,
        ModuleType moduleType, Map<String, String> commonModuleGroups, List<String> methodParameters,
        List<String> tempTableColumns, boolean queryAllowed, List<String> loopElementTypes)
    {
    }

    /**
     * Переменная или свойство для генераторов.
     *
     * @param visible переменная определена до текущей инструкции / свойство доступно для записи
     */
    private record Local(String name, List<String> types, boolean visible)
    {
    }

    /** Последний посчитанный снимок. */
    private static volatile Snapshot current;
    /** Снимок места, для которого список сортируется сейчас; {@code null} — премий нет (ещё считаются). */
    private static volatile Snapshot active;
    /** Место последнего запроса. */
    private static volatile Context requested;
    private static volatile Context pending;
    private static final ThreadLocal<InitialContextRead> INITIAL_CONTEXT_READ = new ThreadLocal<>();
    private static volatile Snapshot initialSnapshot;

    private record InitialContext(Context context, Scene scene) {}

    private static final class InitialContextRead
    {
        InitialContext captured;
    }

    private BslExpectedTypePremiums()
    {
    }

    /** Премия слова для текущего места; {@code 0} — нет. */
    static int premiumOf(ICompletionProposal proposal)
    {
        // ИР: генератор списка свойств ниже обычных слов, в том числе внутри литералов.
        if (proposal != null && "<СписокВсехСвойств>".equals(SmartContentAssistProcessor.filterMatchName(proposal))) //$NON-NLS-1$
            return -1;
        Integer queryPremium = BslQueryLiteralSupport.premiumOf(proposal);
        if (queryPremium != null)
            return queryPremium.intValue();
        // ИР: значения литерала при ручном вызове — повышенный рейтинг (ДобавитьПростыеСловаВТаблицу).
        int literal = BslLiteralValues.raisedPremiumOf(proposal);
        // Отдельное «Знач» выше шаблона «Знач …», в том числе до готовности снимка премий.
        if (BslCompletionTemplates.isByValueKeyword(proposal))
            literal++;
        Map<String, Integer> values = rankingPremiums();
        if (values.isEmpty() || proposal == null)
            return literal;
        Integer premium = values.get(lower(SmartContentAssistProcessor.filterMatchName(proposal)));
        return literal + (premium != null ? premium.intValue() : 0);
    }

    /** Есть ли у текущего места строка ожидаемого типа для боковой подсказки (без слов ИР). */
    static boolean hasReceiverLine()
    {
        Snapshot snapshot = active;
        if (snapshot == null || snapshot.scene().receiverLine() == null)
            return false;
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        return processor == null || !processor.hasIrProposalsForCurrentContext();
    }

    /** Есть ли для текущего места хоть одна премия. */
    static boolean hasPremiums()
    {
        return !rankingPremiums().isEmpty();
    }

    private static Map<String, Integer> rankingPremiums()
    {
        Context context = requested;
        Snapshot snapshot = active;
        if (snapshot != null && snapshot.context().sameAs(context))
            return snapshot.premiums().values();
        return Map.of();
    }

    /**
     * Список {@code raw} со словами, которые расчёт премий места добавил сам ({@link BslAddedWordProposal}), — в
     * конце; слова другого места убираются. При словах ИР слова добавляет ИР.
     */
    static ICompletionProposal[] withAddedWords(ICompletionProposal[] raw)
    {
        return withAddedWords(raw, active);
    }

    private static ICompletionProposal[] withAddedWords(ICompletionProposal[] raw, Snapshot snapshot)
    {
        if (raw == null)
            return null;
        // Полный набор значений уже собран провайдером литерала. В кэше могут остаться слова
        // общего контекста, добавленные при предыдущей обработке списка.
        if (Arrays.stream(raw).anyMatch(BslLiteralValues::hasCompleteValues))
        {
            return Arrays.stream(raw)
                .filter(proposal -> !(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal)
                    || BslLiteralValues.hasCompleteValues(proposal))
                .toArray(ICompletionProposal[]::new);
        }
        if (snapshot == null)
            return raw;
        List<BslAddedWordProposal> added = snapshot.added();
        Set<String> stockNames = new HashSet<>();
        for (ICompletionProposal proposal : raw)
            if (!(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal word)
                || word.isFormModuleMember() || word.isRowColumn())
                stockNames.add(lower(SmartContentAssistProcessor.filterMatchName(proposal)));
        added = added.stream().filter(word -> !(word.isGhostMember() || word.isRowColumn())
            || !stockNames.contains(lower(word.getWord()))).toList();
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        // В ИР разбор предыдущей инструкции отделён условием мЯзыкПрограммы = 0.
        // Список QL не должен получать слова из общего снимка предыдущего места BSL.
        boolean query = containsQueryProposals(raw);
        if (query || processor != null && processor.hasIrProposalsForCurrentContext())
            added = List.of();
        Set<String> replacements = new HashSet<>();
        for (BslAddedWordProposal proposal : added)
            replacements.add(lower(proposal.getWord()));
        boolean changed = false;
        Set<ICompletionProposal> present = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (ICompletionProposal proposal : raw)
        {
            if (proposal instanceof BslAddedWordProposal word)
            {
                if (word.isSuppliedByLiteralProvider() || word.isFormModuleMember() || word.isRowColumn()
                    || keepProvisionalMember(word, stockNames, replacements, query))
                {
                    continue;
                }
                if (added.contains(proposal))
                    present.add(proposal);
                else
                    changed = true;
            }
        }
        if (!changed && present.size() == added.size())
            return raw;
        List<ICompletionProposal> result = new ArrayList<>(raw.length + added.size());
        for (ICompletionProposal proposal : raw)
        {
            if (!(proposal instanceof BslAddedWordProposal word) || word.isSuppliedByLiteralProvider()
                || word.isFormModuleMember() || word.isRowColumn()
                || keepProvisionalMember(word, stockNames, replacements, query)
                || present.contains(proposal))
                result.add(proposal);
        }
        for (BslAddedWordProposal proposal : added)
        {
            if (!present.contains(proposal))
                result.add(proposal);
        }
        return result.toArray(new ICompletionProposal[result.size()]);
    }

    private static boolean keepProvisionalMember(BslAddedWordProposal word, Set<String> stock,
        Set<String> replacements, boolean query)
    {
        String key = lower(word.getWord());
        return !query && word.isGhostMember() && !stock.contains(key) && !replacements.contains(key);
    }

    /** В объявлении переменной EDT может не вернуть ни одного штатного слова. */
    static ICompletionProposal[] loopIteratorProposals(IDocument document, int caret, ICompletionProposal[] empty)
    {
        if (!(document instanceof IXtextDocument xtext) || caret < 0)
            return empty;
        Context context = initialContextAt(document, caret);
        if (context == null || context.loopCollection() == null)
            return empty;
        ensure(document, caret, empty);
        Snapshot snapshot = active;
        List<BslAddedWordProposal> proposals;
        if (snapshot != null && context.sameIteratorSite(snapshot.context()))
            proposals = snapshot.added();
        else
        {
            Scene ready = ContentAssistSessionReloader.readOnlyPeekAst(xtext,
                resource -> resource != null ? scene(resource, context, empty, false) : null);
            if (ready == null)
                return empty;
            Map<String, BslAddedWordProposal> added = new LinkedHashMap<>();
            premiums(context, ready, null, empty, Map.of(), added, false);
            proposals = List.copyOf(added.values());
        }
        SmartCodeMatcher matcher = new SmartCodeMatcher(SmartContentAssistProcessor.computeIdentifierFilter(document, caret));
        return proposals.stream()
            .filter(word -> matcher.isEmpty || matcher.computeNamePremium(word.getWord()) > 0)
            .sorted(Comparator.comparingInt((BslAddedWordProposal word) -> matcher.computeNamePremium(word.getWord()))
                .reversed())
            .toArray(ICompletionProposal[]::new);
    }

    /**
     * Есть ли у места {@code caret} слово с премией, при которой ИР открывает список сам. Только
     * чтение готового снимка: без него — {@code false}.
     */
    static boolean hasAutoOpenWord(IDocument document, int caret)
    {
        Boolean queryDecision = BslQueryLiteralSupport.autoOpenAt(document, caret);
        if (queryDecision != null)
            return queryDecision.booleanValue();
        Snapshot snapshot = current;
        if (snapshot == null || document == null || caret < 0)
            return false;
        try
        {
            Context context = contextAt(document, caret);
            return context != null && snapshot.context().sameAs(context) && !snapshot.premiums().autoOpen().isEmpty();
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /**
     * Полные типы родителя из готового фонового снимка, включая примитивные типы без членов.
     * {@code null} — снимок места ещё не готов; пустой список — типы не определены.
     */
    static List<String> parentTypeNamesAt(IDocument document, int caret)
    {
        Snapshot snapshot = current;
        try
        {
            Context context = document != null && caret >= 0 ? contextAt(document, caret) : null;
            if (snapshot == null || !snapshot.context().sameAs(context))
                return null;
            return snapshot.scene().parentDisplayTypes();
        }
        catch (Exception error)
        {
            return null;
        }
    }

    /** Готовый ожидаемый тип места для подписи окна; без чтения модели из UI. */
    static String expectedTypeTextAt(IDocument document, int caret)
    {
        String query = BslQueryLiteralSupport.expectedTypeTextAt(document, caret);
        if (query != null)
            return query;
        Snapshot snapshot = current;
        try
        {
            Context context = document != null && caret >= 0 ? contextAt(document, caret) : null;
            return snapshot != null && snapshot.context().sameAs(context) ? snapshot.scene().expectedTypeText() : ""; //$NON-NLS-1$
        }
        catch (Exception error)
        {
            return ""; //$NON-NLS-1$
        }
    }

    /**
     * Общая перенесённая логика премий ИР для списка QL: ожидаемый тип и статистика выбора языка запросов;
     * вызывается только в фоне.
     */
    static Premiums queryPremiums(IDocument document, int anchor, List<String> expectedTypes,
        String receiver, String parent, String parentTypes, IProject project, ICompletionProposal[] proposals)
    {
        // EDT уже возвращает типы полей и предложений в одном представлении.
        List<String> queryTypes = expectedTypes;
        Context context = new Context(document, anchor, anchor, parent, "", 0, anchor, "", null); //$NON-NLS-1$ //$NON-NLS-2$
        Expectation expectation = new Expectation(queryTypes, receiver, "=", "", -1, false, null); //$NON-NLS-1$ //$NON-NLS-2$
        Premiums result = Premiums.empty();
        Map<String, Word> words = words(proposals, Map.of(), Map.of(), null);
        typePremiums(result, context, expectation, words, null, QUERY_LANGUAGE);
        // ЗагрузитьСтатистикуВыбораВТаблицуСлов; «внутри выражения» в запросе не различается
        String statisticsContext = queryStatisticsContext(parent, parentTypes);
        if (!GLOBAL_CONTEXT.equals(statisticsContext))
            weightPremiums(result, words, ChoiceStatistics.weights(project, statisticsContext, QUERY_LANGUAGE),
                words.size(), !parent.isEmpty());
        if (parent.isEmpty())
            weightPremiums(result, words, ChoiceStatistics.weights(project, GLOBAL_CONTEXT, QUERY_LANGUAGE),
                words.size(), false);
        return new Premiums(Map.copyOf(result.values()), Set.copyOf(result.autoOpen()));
    }

    /**
     * {@code ТипКонтекстаСтатистики} для языка запросов: без родителя — {@value #GLOBAL_CONTEXT}; родитель с
     * известным типом — первый тип; без типа ({@code Справочник.}) — текст родителя.
     */
    static String queryStatisticsContext(String parent, String parentTypes)
    {
        if (parent == null || parent.isEmpty())
            return GLOBAL_CONTEXT;
        if (parentTypes != null && !parentTypes.isBlank())
        {
            String first = parentTypes.split(",")[0].trim(); //$NON-NLS-1$
            if (!first.isEmpty())
                return first;
        }
        return parent;
    }

    /** Возвращает в работу готовый снимок или запускает расчёт премий для текущего места. */
    static void ensure(IDocument document, int caret, ICompletionProposal[] list)
    {
        ensure(document, caret, list, false);
    }

    static void ensure(IDocument document, int caret, ICompletionProposal[] list, boolean deferExpectedType)
    {
        if (!(document instanceof IXtextDocument) || caret < 0 || list == null)
            return;
        Context context;
        try
        {
            context = containsQueryProposals(list) ? null : contextAt(document, caret);
        }
        catch (Exception e)
        {
            return;
        }
        if (context == null)
        {
            requested = null;
            active = null;
            return;
        }
        if (list.length == 0 && context.selected().isEmpty() && context.loopCollection() == null)
            return;
        requested = context;
        Snapshot snapshot = current;
        boolean deferred = deferExpectedType || Display.getCurrent() != null;
        if (snapshot != null && snapshot.context().sameAs(context))
        {
            if (deferred)
            {
                boolean covered = snapshot.covers(list);
                active = snapshot;
                // Восстановленный полный список может содержать тысячи новых строк.
                // UI только читает снимок; их премии считает существующий фоновый Job.
                if (!covered)
                    schedule(context, snapshot.project(), list.clone(), snapshot);
                return;
            }
            publish(extend(snapshot, list));
            return;
        }
        Snapshot initial = initialSnapshot;
        boolean initialReady = initial != null && initial.context().sameAs(context);
        // Сдвиг коллекции влияет на чтение AST, но готовые имена вставляются по живой каретке.
        boolean reuseIteratorNames = snapshot != null && context.sameIteratorSite(snapshot.context());
        active = reuseIteratorNames ? snapshot : initialReady ? initial : null;
        IProject project = initialReady && initial.project() != null ? initial.project() : activeProject();
        if (deferred)
        {
            schedule(context, project, list.clone());
            return;
        }
        Snapshot computed = compute(context, project, list);
        publish(computed);
        if (computed != null && active == computed)
            refreshPublishedContext(computed);
    }

    /** Новый снимок становится текущим, а действующим — если место с тех пор не сменилось. */
    private static void publish(Snapshot computed)
    {
        if (computed == null || !computed.context().sameAs(requested))
            return;
        current = computed;
        active = computed;
    }

    private static void refreshPublishedContext(Snapshot computed)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> {
            Snapshot snapshot = active;
            if (snapshot == null || snapshot.scene() != computed.scene() || !snapshot.context().sameAs(requested))
                return;
            ContentAssistSessionReloader.refreshContextPremiums(computed.context().document());
            ContentAssistSessionReloader.onContextPremiumsReady(computed.context().document());
        });
    }

    /** Общий расчёт чужого модуля готов: перечитать ожидание и обновить уже открытый список. UI-поток. */
    static void foreignParameterTypesReady()
    {
        foreignParameterRevision++;
        current = null;
        active = null;
        pending = null;
        Context context = requested;
        var reloader = ContentAssistSessionReloader.forDocument(context != null ? context.document() : null);
        var assistant = reloader != null ? reloader.getAssistant() : null;
        ITextViewer viewer = reloader != null ? reloader.getViewer() : null;
        if (assistant == null || viewer == null || !ContentAssistPopupSync.isPopupVisible(assistant))
            return;
        List<ICompletionProposal> proposals = ContentAssistPopupSync.computedProposals(assistant);
        if (proposals != null)
            ensure(viewer.getDocument(), SmartContentAssistProcessor.resolveWidgetCaret(viewer),
                proposals.toArray(new ICompletionProposal[0]));
    }

    private static IProject activeProject()
    {
        return projectOf(ContentAssistSessionReloader.getActiveReloader());
    }

    static IProject projectOf(ContentAssistSessionReloader reloader)
    {
        BslXtextEditor editor = reloader != null ? reloader.getBslEditor() : null;
        IFile file = editor != null && editor.getEditorInput() != null
            ? editor.getEditorInput().getAdapter(IFile.class) : null;
        return file != null ? file.getProject() : null;
    }

    static void beginInitialContextRead()
    {
        INITIAL_CONTEXT_READ.set(new InitialContextRead());
    }

    static void endInitialContextRead()
    {
        INITIAL_CONTEXT_READ.remove();
    }

    /** Базовые данные читаются внутри штатной фабрики контекста EDT, под уже взятой блокировкой. */
    static void rememberInitialContext(IDocument document, int caret, XtextResource resource)
    {
        InitialContextRead read = INITIAL_CONTEXT_READ.get();
        if (read == null)
            return;
        read.captured = null;
        long started = System.nanoTime();
        boolean insideRead = BslXtextDocumentHook.isInsideAssistRead();
        boolean ready = false;
        var previous = READ_RESOURCE.get();
        try
        {
            if (!insideRead)
                return;
            Context context = initialContextAt(document, caret);
            if (context == null || !(BslNodeLookup.rootAst(resource) instanceof Module))
                return;
            READ_RESOURCE.set(resource);
            read.captured = new InitialContext(context, scene(resource, context, new ICompletionProposal[0], false));
            ready = true;
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException failure)
        {
        }
        finally
        {
            if (previous == null)
                READ_RESOURCE.remove();
            else
                READ_RESOURCE.set(previous);
        }
    }

    /** Ранжирование штатных вариантов и добавление базовых слов, после освобождения чтения EDT. */
    static List<BslAddedWordProposal> prepareInitialPremiums(IDocument document, int caret, ICompletionProposal[] list,
        IProject project)
    {
        long started = System.nanoTime();
        Context context = initialContextAt(document, caret);
        InitialContextRead read = INITIAL_CONTEXT_READ.get();
        InitialContext initial = read != null ? read.captured : null;
        boolean known = initial != null && initial.context().sameAs(context);
        Premiums result = Premiums.empty();
        Map<String, BslAddedWordProposal> added = new LinkedHashMap<>();
        try
        {
            if (known)
            {
                result = premiums(context, initial.scene(), project, list, Map.of(), added, false);
                List<BslAddedWordProposal> addedWords = List.copyOf(added.values());
                initialSnapshot = new Snapshot(context, initial.scene(), project, Map.of(), result, Set.of(),
                    addedWords, Set.of(), Map.of());
                return addedWords;
            }
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException failure)
        {
        }
        return List.of();
    }

    static boolean hasInitialRowColumns(IDocument document, int caret)
    {
        InitialContextRead read = INITIAL_CONTEXT_READ.get();
        InitialContext initial = read == null ? null : read.captured;
        return initial != null && !initial.scene().rowColumns().isEmpty()
            && initial.context().sameAs(initialContextAt(document, caret));
    }

    private static Context initialContextAt(IDocument document, int caret)
    {
        try
        {
            Context context = contextAt(document, caret);
            if (context != null && context.selected().isEmpty()
                && !SmartContentAssistProcessor.isCommentAssistContext(document, caret)
                && !SmartContentAssistProcessor.isStringLiteralAssistContext(document, caret))
                return context;
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /** Язык определяется и по самим предложениям: активный просмотрщик может ещё указывать на другое место. */
    private static boolean containsQueryProposals(ICompletionProposal[] list)
    {
        for (ICompletionProposal proposal : list)
            if (BslQueryLiteralSupport.expectedTypesOf(proposal) != null)
                return true;
        return false;
    }

    private static Context contextAt(IDocument document, int caret) throws Exception
    {
        // Для языка запросов премии считаются отдельно в queryPremiums; конструкции BSL здесь не нужны.
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
        ITextViewer viewer = ContentAssistSessionReloader.getActiveViewer();
        boolean queryEditor = reloader != null && reloader.getFacade() != null
            && reloader.getFacade().isQueryMode() && viewer != null && viewer.getDocument() == document;
        boolean queryLiteral = BslQueryLiteralSupport.segmentKeyAt(document, caret) >= 0;
        if (queryEditor || queryLiteral)
            return null;
        // Выделение, на котором открыт список: место — его начало
        String selected = ""; //$NON-NLS-1$
        Selection selection = assistSelection;
        if (selection != null && selection.document() == document && caret >= selection.offset()
            && caret <= selection.offset() + selection.text().length()
            && selection.offset() + selection.text().length() <= document.getLength()
            && document.get(selection.offset(), selection.text().length()).equals(selection.text()))
        {
            selected = selection.text();
            caret = selection.offset();
        }
        if (selected.isEmpty() && SmartContentAssistProcessor.isStringLiteralAssistContext(document, caret))
        {
            int quote = BslAssistSourceHeuristics.literalCallOpenQuote(document, caret);
            int anchor = quote + 1;
            if (quote >= 0)
            {
                for (int pos = quote + 1; pos < caret; pos++)
                    if (document.getChar(pos) == '.')
                        anchor = pos + 1;
            }
            int precedingStart = Math.max(0, anchor - PRECEDING_TEXT_LENGTH);
            String preceding = quote >= 0 ? document.get(precedingStart, anchor - precedingStart) : ""; //$NON-NLS-1$
            boolean supported = TYPE_LITERAL.matcher(preceding).find();
            return supported ? new Context(document, anchor, anchor, "", preceding, precedingStart, caret, "", null) //$NON-NLS-1$ //$NON-NLS-2$
                : null;
        }
        return contextAt(document, caret, selected);
    }

    private static Context contextAt(IDocument document, int caret, String selected) throws Exception
    {
        int anchor = caret - SmartContentAssistProcessor.computeIdentifierFilter(document, caret).length();
        int start = anchor;
        while (start > 0 && document.getChar(start - 1) == '.')
        {
            int before = start - 1;
            int pos = before;
            if (pos > 0 && (document.getChar(pos - 1) == ')' || document.getChar(pos - 1) == ']'))
                pos = skipBrackets(document, pos - 1);
            while (pos > 0 && SmartContentAssistProcessor.isFilterChar(document.getChar(pos - 1)))
                pos--;
            if (pos >= before)
                break;
            start = pos;
        }
        String parent = start < anchor ? document.get(start, anchor - 1 - start) : ""; //$NON-NLS-1$
        int precedingStart = Math.max(0, start - PRECEDING_TEXT_LENGTH);
        String preceding = document.get(precedingStart, start - precedingStart);
        LoopCollection loop = parent.isEmpty() && selected.isEmpty() && LOOP_ITERATOR_PREFIX.matcher(preceding).find()
            && !SmartContentAssistProcessor.isCommentAssistContext(document, caret)
            ? loopCollection(document, anchor) : null;
        return new Context(document, start, anchor, parent, preceding, precedingStart, caret, selected, loop);
    }

    /** Коллекция справа от имени итератора, в том числе пока имя отсутствует и заголовок не разобран EDT. */
    private static LoopCollection loopCollection(IDocument document, int anchor) throws BadLocationException
    {
        IRegion line = document.getLineInformationOfOffset(anchor);
        int lineEnd = line.getOffset() + line.getLength();
        int afterWord = anchor;
        while (afterWord < lineEnd && SmartContentAssistProcessor.isFilterChar(document.getChar(afterWord)))
            afterWord++;
        String tail = document.get(afterWord, lineEnd - afterWord);
        String code = withoutCommentsAndStrings(tail);
        Matcher suffix = LOOP_ITERATOR_SUFFIX.matcher(code);
        if (!suffix.lookingAt())
            return null;
        int start = suffix.start(1);
        int end = suffix.end(1);
        String expression = tail.substring(start, end);
        Matcher tokens = LOOP_COLLECTION_TOKEN.matcher(code.substring(start, end));
        String fragment = ""; //$NON-NLS-1$
        int depth = 0;
        while (tokens.find())
        {
            String token = tokens.group();
            char first = token.charAt(0);
            if (first == '(' || first == '[')
                depth++;
            else if (first == ')' || first == ']')
                depth--;
            else if (depth == 0)
                fragment = token + (expression.substring(tokens.end()).stripLeading().startsWith("(") ? "(" : ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
        return fragment.isEmpty() || depth != 0 ? null : new LoopCollection(afterWord + start, expression, fragment);
    }

    /** Подбор имени для штатного мастера; контекст берётся из его выделения, без кэша автодополнения. */
    static String suggestExtractedVariableName(XtextResource resource, IDocument document,
        org.eclipse.jface.text.ITextSelection selection) throws Exception
    {
        if (selection.getLength() <= 0 || selection.getText() == null || selection.getText().isBlank())
            return null;
        Context context = contextAt(document, selection.getOffset(), selection.getText());
        ICompletionProposal[] list = new ICompletionProposal[0];
        Scene scene = scene(resource, context, list);
        if (scene.facts() == null || !scene.facts().selectionExpression())
            return null;
        AddedWords adder = new AddedWords(Premiums.empty(), new HashMap<>(), new HashMap<>(), context,
            scene, list);
        return adder.variableName(context.selected(), scene.expectation() != null
            ? scene.expectation().types() : List.of());
    }

    /** {@code ВыделенныйТекст} на начало сессии автодополнения (UI-поток). */
    private static void captureAssistSelection(ITextViewer viewer)
    {
        IDocument document = viewer != null ? viewer.getDocument() : null;
        Point range = viewer != null ? viewer.getSelectedRange() : null;
        Selection selection = null;
        if (document != null && range != null && range.y > 0)
        {
            try
            {
                selection = new Selection(document, range.x, document.get(range.x, range.y));
            }
            catch (Exception e)
            {
                selection = null;
            }
        }
        assistSelection = selection;
    }

    /** Только перенесённые генераторы для выделения; штатный список EDT для их расчёта не нужен. */
    static ICompletionProposal[] forSelection(ITextViewer viewer)
    {
        captureAssistSelection(viewer);
        Selection selection = assistSelection;
        if (selection == null)
            return new ICompletionProposal[0];
        ensure(selection.document(), selection.offset(), new ICompletionProposal[0]);
        Snapshot snapshot = active;
        ICompletionProposal[] result = snapshot != null && snapshot.context().sameAs(requested)
            ? snapshot.added().toArray(new ICompletionProposal[0]) : new ICompletionProposal[0];
        return result;
    }

    /** Начало скобочной группы, закрытой в {@code close}; при несбалансированных скобках — {@code close + 1}. */
    private static int skipBrackets(IDocument document, int close) throws Exception
    {
        int depth = 0;
        for (int pos = close; pos >= 0; pos--)
        {
            char c = document.getChar(pos);
            if (c == ')' || c == ']')
                depth++;
            else if ((c == '(' || c == '[') && --depth == 0)
                return pos;
        }
        return close + 1;
    }

    private static void schedule(Context context, IProject project, ICompletionProposal[] list)
    {
        schedule(context, project, list, null);
    }

    private static void schedule(Context context, IProject project, ICompletionProposal[] list, Snapshot extensionBase)
    {
        if (context.sameAs(pending))
            return;
        pending = context;
        long revision = foreignParameterRevision;
        Job job = new Job("Комфорт: ожидаемый тип") //$NON-NLS-1$
        {
            private int retries;

            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                boolean retry = false;
                try
                {
                    if (monitor.isCanceled() || !context.sameAs(requested) || revision != foreignParameterRevision)
                        return Status.CANCEL_STATUS;
                    Snapshot latest = current;
                    Snapshot basis = extensionBase != null && latest != null
                        && latest.context().sameAs(context) ? latest : extensionBase;
                    IProgressMonitor readMonitor = new org.eclipse.core.runtime.NullProgressMonitor()
                    {
                        @Override
                        public boolean isCanceled()
                        {
                            return super.isCanceled() || monitor.isCanceled()
                                || !context.sameAs(requested) || revision != foreignParameterRevision;
                        }
                    };
                    Snapshot computed = basis == null ? compute(context, project, list, readMonitor)
                        : extend(basis, list);
                    // Готовая модель может появиться только после нескольких коротких синхронизаций EDT.
                    retry = readMonitor.isCanceled() && !monitor.isCanceled()
                        && context.sameAs(requested) && revision == foreignParameterRevision && retries < 10;
                    SmartContentAssistProcessor.uiBlockLog("expectedType.background", //$NON-NLS-1$
                        "caret=" + context.caret() + " ready=" + (computed != null) //$NON-NLS-1$ //$NON-NLS-2$
                            + " canceled=" + readMonitor.isCanceled() + " retry=" + retry); //$NON-NLS-1$ //$NON-NLS-2$
                    if (retry)
                    {
                        retries++;
                        schedule(100);
                        return Status.OK_STATUS;
                    }
                    if (computed == null)
                        return Status.OK_STATUS;
                    if (readMonitor.isCanceled())
                        return Status.CANCEL_STATUS;
                    publish(computed);
                    if (active == computed && (basis == null || computed.premiums() != basis.premiums()))
                        refreshPublishedContext(computed);
                }
                finally
                {
                    if (!retry && pending == context)
                        pending = null;
                }
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.setPriority(Job.DECORATE);
        job.schedule();
    }

    /**
     * Слова, которых в снимке ещё не было (другой срез списка того же места), — без нового чтения модели.
     *
     * @return снимок с этими словами (или прежний, если новых нет)
     */
    private static Snapshot extend(Snapshot snapshot, ICompletionProposal[] list)
    {
        if (snapshot.covers(list))
            return snapshot;
        boolean unseen = false;
        for (ICompletionProposal proposal : list)
        {
            String key = lower(SmartContentAssistProcessor.filterMatchName(proposal));
            if (!key.isEmpty() && !snapshot.evaluated().contains(key))
            {
                unseen = true;
                break;
            }
        }
        if (!unseen)
            return new Snapshot(snapshot.context(), snapshot.scene(), snapshot.project(), snapshot.variableTypes(),
                snapshot.premiums(), snapshot.evaluated(), snapshot.added(),
                proposalIdentities(list, snapshot), snapshot.assignmentAllowed());
        // Новые слова среза не нужны: они уже в снимке (премии считаются и для них)
        Premiums added = premiums(snapshot.context(), snapshot.scene(), snapshot.project(), list,
            snapshot.variableTypes(), new LinkedHashMap<>());
        Map<String, Integer> merged = new HashMap<>(snapshot.premiums().values());
        added.values().forEach(merged::putIfAbsent);
        Set<String> autoOpen = new HashSet<>(snapshot.premiums().autoOpen());
        autoOpen.addAll(added.autoOpen());
        Set<String> evaluated = new HashSet<>(snapshot.evaluated());
        for (ICompletionProposal proposal : list)
            evaluated.add(lower(SmartContentAssistProcessor.filterMatchName(proposal)));
        Snapshot extended = new Snapshot(snapshot.context(), snapshot.scene(), snapshot.project(),
            snapshot.variableTypes(), new Premiums(merged, autoOpen), evaluated, snapshot.added(),
            proposalIdentities(list, snapshot), snapshot.assignmentAllowed());
        return extended;
    }

    private static Snapshot compute(Context context, IProject project, ICompletionProposal[] list)
    {
        return compute(context, project, list, null);
    }

    private static Snapshot compute(Context context, IProject project, ICompletionProposal[] list,
        IProgressMonitor monitor)
    {
        long parameterRevision = foreignParameterRevision;
        Scene[] scene = new Scene[1];
        Map<String, List<String>> variableTypes = new HashMap<>();
        Map<ICompletionProposal, Boolean> assignmentAllowed = new java.util.IdentityHashMap<>();
        Boolean read;
        try (BslStructureInsertCommentTypes.InteractiveTypesScope ignored = Display.getCurrent() != null ? null
            : BslStructureInsertCommentTypes.interactiveTypes(
                () -> !context.sameAs(requested) || monitor != null && monitor.isCanceled()))
        {
            IXtextDocument document = (IXtextDocument)context.document();
            org.eclipse.xtext.util.concurrent.IUnitOfWork<Boolean, XtextResource> work =
                resource -> BslNodeLookup.read(state -> BslInvocationTypeRules.readWithRootTypes(state, () ->
                {
                    if (resource == null)
                        return Boolean.FALSE;
                    READ_RESOURCE.set(resource);
                    try
                    {
                        scene[0] = scene(resource, context, list);
                        if (scene[0].expectation() != null)
                            collectVariableTypes(resource, context, list, variableTypes);
                        prepareAssignmentDecisions(context, list, resource, assignmentAllowed);
                    }
                    finally
                    {
                        READ_RESOURCE.remove();
                    }
                    return Boolean.TRUE;
                }), resource);
            read = monitor == null ? ContentAssistSessionReloader.readOnlyForContentAssist(document, work)
                : BslNodeLookup.compute(monitor, () ->
                    ContentAssistSessionReloader.readOnlyPeekAstLowPriority(document, monitor, resource ->
                    {
                        boolean ready = ContentAssistSessionReloader.isAssistModelReadyUpTo(
                            document, resource, context.caret());
                        SmartContentAssistProcessor.uiBlockLog("expectedType.peek", //$NON-NLS-1$
                            "caret=" + context.caret() + " modelReady=" + ready); //$NON-NLS-1$ //$NON-NLS-2$
                        if (!ready)
                        {
                            monitor.setCanceled(true);
                            return Boolean.FALSE;
                        }
                        return work.exec(resource);
                    }));
        }
        catch (BslStructureInsertCommentTypes.ExpressionTypesPending busy)
        {
            if (monitor != null)
                monitor.setCanceled(true);
            return null;
        }
        catch (RuntimeException e)
        {
            return null;
        }
        if (!Boolean.TRUE.equals(read) || scene[0] == null)
            return null;
        Map<String, BslAddedWordProposal> added = new LinkedHashMap<>();
        Premiums premiums = premiums(context, scene[0], project, list, variableTypes, added);
        Set<String> evaluated = new HashSet<>();
        for (ICompletionProposal proposal : list)
            evaluated.add(lower(SmartContentAssistProcessor.filterMatchName(proposal)));
        // Старый расчёт не должен затереть снимок, уже перечитанный после готовности чужого модуля.
        if (parameterRevision != foreignParameterRevision)
            return null;
        return new Snapshot(context, scene[0], project, variableTypes, premiums, evaluated,
            List.copyOf(added.values()), proposalIdentities(list, null),
            Collections.unmodifiableMap(assignmentAllowed));
    }

    private static Scene scene(XtextResource resource, Context context, ICompletionProposal[] list)
    {
        return scene(resource, context, list, true);
    }

    private static Scene scene(XtextResource resource, Context context, ICompletionProposal[] list, boolean detailed)
    {
        // Оперативный проход читает только уже проставленные типы. Вычислитель EDT и обход тел — в полном снимке.
        if (!detailed)
            READY_TYPES_ONLY.set(Boolean.TRUE);
        try
        {
            return buildScene(resource, context, list, detailed);
        }
        finally
        {
            if (!detailed)
                READY_TYPES_ONLY.remove();
        }
    }

    private static Scene buildScene(XtextResource resource, Context context, ICompletionProposal[] list, boolean detailed)
    {
        Matcher literal = TYPE_LITERAL.matcher(context.preceding());
        if (literal.find())
        {
            // ИР: РассчитатьОжидаемыйТипВыражения — ветка мЭтоТекстовыйЛитерал / Тип(;
            // РассчитатьИмяОжидаемогоТипа(ЛиВложенныйТип=Истина) → ИменаВложенныхТипов.
            int start = context.precedingStart() + literal.start(1);
            List<TypeItem> items = expressionTypeItems(resource, start, start + literal.group(1).length());
            List<String> names = typeNames(items);
            List<String> aliases = new ArrayList<>(names);
            for (TypeItem item : items)
            {
                Type type = resolveType(resource, item);
                if (type != null && type.getName() != null && !containsIgnoreCase(aliases, type.getName()))
                    aliases.add(type.getName());
            }
            // Здесь строки списка — имена типов, а не значения/конструкции встроенного языка.
            // ИменаВложенныхТипов не проходят фильтр Expectation: «Неопределено» тоже имя типа.
            return new Scene(null, literalStatisticsContext(literal.group(2)), true, Collections.emptyMap(), null,
                String.join(", ", names), //$NON-NLS-1$
                Collections.emptyMap(), null, aliases, List.of(), Map.of(), Map.of(), Set.of(), null, null);
        }
        if (context.loopCollection() != null)
            return new Scene(null, null, false, Map.of(), null, "", Map.of(), //$NON-NLS-1$
                facts(resource, context, null, null, List.of(), detailed), List.of(), List.of(), Map.of(), Map.of(),
                Set.of(), null, null);
        ParamHintHtmlModifier.CallSiteInfo site = contextCallSite(resource, context);
        Expectation expectation = expectation(resource, context, site, list);
        Expression parent = context.parent().isEmpty() ? null : SmartContentAssistProcessor.ReceiverTypeLabel
            .receiverInResource(resource, context.anchor() - 1, context.caret());
        if (parent == null && !context.parent().isEmpty())
            parent = findExpression(resource, context.start(), context.anchor() - 1);
        List<TypeItem> parentTypes = detailed ? expressionTypeItems(parent) : readyExpressionTypes(parent);
        String statisticsContext = statisticsContext(resource, context, parentTypes, detailed);
        String legacyStatisticsContext = statisticsContext != null && !statisticsContext.startsWith("Форма.") //$NON-NLS-1$
            && !context.parent().isEmpty() ? formStatisticsContext(resource,
                parent, context.anchor() - 1, detailed) : null;
        boolean insideExpression = insideExpression(context, site);
        // В комментарии слово — не выражение, приёмника у него нет.
        // После точки проверяем саму точку: каретка может стоять на границе комментария.
        int partitionOffset = context.parent().isEmpty() ? context.caret() : context.anchor() - 1;
        boolean comment = SmartContentAssistProcessor.isCommentAssistContext(context.document(), partitionOffset);
        boolean typeName = endsWithWord(stripEnd(context.preceding()), "Новый"); //$NON-NLS-1$
        // ИР: ТипЯзыка = "ИмяТипа" (после «Новый») и ЛиИмяТипаВнутриКомментария → «<ИмяТипа>»
        if (context.parent().isEmpty() && (typeName || comment && isTypeNameInComment(context)))
            statisticsContext = TYPE_NAME_CONTEXT;
        Map<String, String> memberNames = new LinkedHashMap<>();
        Map<String, Integer> frequencies = comment || typeName || context.parent().isEmpty()
            ? Collections.emptyMap() : memberFrequencies(resource, context, list, memberNames);
        excludeKnownProcedures(resource, parentTypes, memberNames);
        Map<String, List<String>> columnTypes = new LinkedHashMap<>();
        if (!comment && Display.getCurrent() == null)
        {
            var row = BslStructureInsertCommentTypes.readyRowColumns(parent, parentTypes);
            for (String name : row.obsolete())
                memberNames.remove("p:" + name); //$NON-NLS-1$
            for (var column : row.columns())
            {
                String key = "p:" + lower(column.name()); //$NON-NLS-1$
                memberNames.putIfAbsent(key, column.name());
                columnTypes.put(key, column.displayTypes(resource));
            }
        }
        Map<String, List<String>> memberTypes = new LinkedHashMap<>(columnTypes);
        if (detailed && memberNames.size() > columnTypes.size())
        {
            Map<String, String> unconfirmed = new LinkedHashMap<>(memberNames);
            unconfirmed.keySet().removeAll(columnTypes.keySet());
            memberTypes.putAll(collectMemberTypes(resource, context, unconfirmed, list));
        }
        List<TypeItem> receiverItems = receiverTypeItems(expectation, resource);
        String receiverLine = comment ? null : receiverTypeLine(expectation, receiverItems, resource, context);
        String expectedTypeText = receiverItems.isEmpty()
                ? receiverTypes(expectation).isEmpty() ? "" //$NON-NLS-1$
                    : "<" + String.join(" | ", receiverTypes(expectation)) + ">" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                : FunctionReturnTypes.typeSetText(receiverItems, receiverItems != expectation.typeItems());
        Map<String, String> predefined = predefinedTypes(resource, expectation, list);
        Facts facts = facts(resource, context, expectation, site, parentTypes, detailed);
        List<String> parentDisplayTypes = displayTypeNames(parentTypes, resource);
        Set<String> specializedParents = new LinkedHashSet<>();
        for (TypeItem item : parentTypes)
        {
            String form = BslFormTypePresentation.text(item);
            if (form != null)
                specializedParents.add(form);
        }
        if (specializedParents.isEmpty())
            for (TypeItem item : FormItemTypes.displayTypes(parentTypes))
                if (FormItemTypes.isPresentationExtension(item))
                    specializedParents.add(FunctionReturnTypes.typeName(item));
        String specializedParentLabel = specializedParents.size() == 1 ? specializedParents.iterator().next() : null;
        return new Scene(expectation, statisticsContext, insideExpression, frequencies, receiverLine, expectedTypeText,
            predefined, facts, List.of(), parentDisplayTypes, memberNames, memberTypes, columnTypes.keySet(), legacyStatisticsContext,
            specializedParentLabel);
    }

    private static List<TypeItem> readyExpressionTypes(Expression expression)
    {
        if (expression == null)
            return List.of();
        List<TypeItem> types = BslStructureInsertCommentTypes.readyExpressionTypes(expression,
            BslLiteralValues.memberValidationEnvironments(expression));
        return types == null ? List.of() : types;
    }
    /** Оперативный проход: не звать вычислитель типов и не обходить тела модуля. */
    private static final ThreadLocal<Boolean> READY_TYPES_ONLY = new ThreadLocal<>();

    private static boolean readyTypesOnly()
    {
        return Boolean.TRUE.equals(READY_TYPES_ONLY.get());
    }

    /** Приставка ключа {@link Scene#predefinedTypes} для предопределённых значений ссылочного типа. */
    private static final String PREDEFINED_PREFIX_KEY = "prefix:"; //$NON-NLS-1$

    /**
     * Типы значений, которые EDT предлагает для ожидаемого типа строками без типа: значения системного
     * перечисления — свойства его менеджера (свойство глобального контекста с именем типа), предопределённые
     * значения ссылки — строки {@code Объект.Значение}.
     */
    private static Map<String, String> predefinedTypes(XtextResource resource, Expectation expectation,
        ICompletionProposal[] list)
    {
        Map<String, String> result = new HashMap<>();
        if (expectation == null)
            return result;
        for (String type : expectation.types())
        {
            int dot = type.indexOf('.');
            if (dot > 0)
            {
                if (type.substring(0, dot).endsWith("Ссылка")) //$NON-NLS-1$
                    result.put(PREDEFINED_PREFIX_KEY + lower(type.substring(dot + 1)) + ".", type); //$NON-NLS-1$
                continue;
            }
            for (ICompletionProposal proposal : list)
            {
                if (!type.equalsIgnoreCase(SmartContentAssistProcessor.filterMatchName(proposal))
                    || !(proposalInfo(proposal) instanceof Property manager) || manager.eIsProxy())
                    continue;
                for (TypeItem item : manager.getTypes())
                {
                    Type managerType = resolveType(resource, item);
                    ContextDef def = managerType != null ? managerType.getContextDef() : null;
                    if (def == null)
                        continue;
                    for (Property value : def.getProperties())
                    {
                        if (value.getNameRu() != null)
                            result.putIfAbsent(lower(value.getNameRu()), type);
                        if (value.getName() != null)
                            result.putIfAbsent(lower(value.getName()), type);
                    }
                }
                break;
            }
        }
        return result;
    }

    /**
     * Тип строки значения, которую EDT создала для ожидаемого типа без типа в подписи ({@link #predefinedTypes});
     * {@code null} — строка не такая или место другое.
     */
    static String predefinedValueTypeInContext(ICompletionProposal proposal)
    {
        Snapshot snapshot = active;
        return snapshot != null ? predefinedTypeIn(proposal, snapshot.scene().predefinedTypes()) : null;
    }

    private static String predefinedTypeIn(ICompletionProposal proposal, Map<String, String> types)
    {
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        if (types == null || types.isEmpty() || raw == null || proposalInfo(raw) != null)
            return null;
        String className = raw.getClass().getName();
        if (!className.endsWith("$PredefinedValueCompletionProposal") //$NON-NLS-1$
            && !className.endsWith("$SegmentableCompletionProposal")) //$NON-NLS-1$
            return null;
        String name = lower(SmartContentAssistProcessor.parseProposalListName(raw.getDisplayString()));
        String type = types.get(name);
        if (type != null)
            return type;
        for (Map.Entry<String, String> entry : types.entrySet())
        {
            if (entry.getKey().startsWith(PREDEFINED_PREFIX_KEY)
                && name.startsWith(entry.getKey().substring(PREDEFINED_PREFIX_KEY.length())))
                return entry.getValue();
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------
    // РассчитатьОжидаемыйТипВыражения
    // ------------------------------------------------------------------------------------------

    private static Expectation expectation(XtextResource resource, Context context,
        ParamHintHtmlModifier.CallSiteInfo site, ICompletionProposal[] list)
    {
        String preceding = stripEnd(context.preceding());
        // После «Новый» — список типов, его ранжирует EDT.
        if (preceding.isEmpty() || endsWithWord(preceding, "Новый")) //$NON-NLS-1$
            return null;
        // Хвост из цифр перед контекстом ИР отрезает
        int digits = preceding.length();
        while (digits > 0 && Character.isDigit(preceding.charAt(digits - 1)))
            digits--;
        if (digits < preceding.length())
            preceding = stripEnd(preceding.substring(0, digits));
        if (preceding.isEmpty())
            return null;
        List<TypeItem> types = new ArrayList<>();
        String receiver = ""; //$NON-NLS-1$
        String callMethod = ""; //$NON-NLS-1$
        int parameterIndex = -1;
        String systemProperty = null;
        Boolean booleanDefault = null;
        String formalParameterName = ""; //$NON-NLS-1$
        // «Возврат» ИР читает как присваивание переменной результата метода.
        if (endsWithWord(preceding, "Возврат") || endsWithWord(preceding, "Return")) //$NON-NLS-1$ //$NON-NLS-2$
        {
            types.addAll(returnTypes(resource, context.start()));
            return new Expectation(typeNames(types), RETURN_VARIABLE, "=", "", -1, hasSystemEnum(types), null); //$NON-NLS-1$ //$NON-NLS-2$
        }
        String token = preceding.endsWith("<>") ? "<>" : preceding.substring(preceding.length() - 1); //$NON-NLS-1$ //$NON-NLS-2$
        if (site != null)
        {
            parameterIndex = ParamHintHtmlModifier.paramNumberLikeEdt(site, context.start());
            CallExpectation call = site.owner instanceof Invocation invocation
                ? invocationExpectation(resource, invocation, parameterIndex, list, context.start())
                : site.owner instanceof OperatorStyleCreator creator
                    ? constructorExpectation(resource, creator, parameterIndex, context.start()) : null;
            if (call != null)
            {
                types.addAll(call.types());
                receiver = call.receiver();
                callMethod = call.method();
                booleanDefault = call.booleanDefault();
                formalParameterName = call.formalParameterName();
            }
        }
        // Ожидание от параметра вызова, пока его не перебил приёмник слева от оператора
        boolean formalParameter = site != null;
        switch (token)
        {
            case "=": //$NON-NLS-1$
            case "<>": //$NON-NLS-1$
            case ">": //$NON-NLS-1$
            case "<": //$NON-NLS-1$
            case "-": //$NON-NLS-1$
            {
                Matcher typeOf = TYPE_OF.matcher(preceding);
                if (typeOf.find() && !"-".equals(token)) //$NON-NLS-1$
                {
                    // ТипЗнч(Х) = — ожидается Тип; вложенные типы ИР нужны только для новых слов
                    receiver = ""; //$NON-NLS-1$
                    types.clear();
                    String typeName = platformTypeName("Тип"); //$NON-NLS-1$
                    return new Expectation(new ArrayList<>(List.of(typeName != null ? typeName : "Тип")), receiver, //$NON-NLS-1$
                        token, callMethod, parameterIndex, false, null);
                }
                int exprEnd = context.precedingStart()
                    + stripEnd(preceding.substring(0, preceding.length() - token.length())).length();
                Expression leftExpression = findExpressionEndingAt(resource, exprEnd);
                ICompositeNode leftNode = leftExpression != null ? NodeModelUtils.findActualNodeFor(leftExpression) : null;
                int exprStart = leftNode != null ? leftNode.getOffset() : -1;
                if (leftExpression != null)
                    receiver = expressionText(leftExpression);
                else
                {
                    // Неполный AST: сохраняем прежний разбор простых имён и свойств.
                    Matcher matcher = receiverMatcher(token, preceding);
                    if (matcher != null)
                    {
                        receiver = matcher.group(1);
                        exprStart = context.precedingStart() + matcher.start(1);
                        exprEnd = exprStart + receiver.length();
                    }
                }
                if (exprStart >= 0)
                {
                    formalParameter = false;
                    types = comparisonReceiverTypes(resource, leftExpression, exprStart, exprEnd, receiver);
                    systemProperty = systemProperty(resource, exprStart, exprEnd, receiver);
                    if ("-".equals(token)) //$NON-NLS-1$
                    {
                        receiver = ""; //$NON-NLS-1$
                        List<String> names = typeNames(types);
                        if (containsIgnoreCase(names, "Дата")) //$NON-NLS-1$
                        {
                            names.add(NUMBER);
                            return new Expectation(names, receiver, token, callMethod, parameterIndex, false, null);
                        }
                    }
                }
                break;
            }
            case "*": //$NON-NLS-1$
            case "/": //$NON-NLS-1$
            case "%": //$NON-NLS-1$
                return new Expectation(new ArrayList<>(List.of(NUMBER)), receiver, token, callMethod, parameterIndex,
                    false, null);
            case "[": //$NON-NLS-1$
            {
                Matcher matcher = receiverMatcher(token, preceding);
                if (matcher != null)
                {
                    int exprStart = context.precedingStart() + matcher.start(1);
                    List<TypeItem> collection = expressionTypeItems(resource, exprStart,
                        exprStart + matcher.group(1).length());
                    // Сборка частых имен ключевого свойства коллекции — для нечёткого подбора приёмника
                    return new Expectation(typeNames(indexTypes(resource, collection)), matcher.group(1) + ".ИмяКлючИндекс", //$NON-NLS-1$
                        token, callMethod, parameterIndex, false, null);
                }
                break;
            }
            default:
            {
                // При вводе новой первой инструкции цикла даем приоритет итератору цикла
                String lastLine = preceding.substring(preceding.lastIndexOf('\n') + 1).trim();
                Matcher matcher = LOOP_ITERATOR.matcher(lastLine);
                if (matcher.find() && site == null)
                    receiver = matcher.group(1);
                break;
            }
        }
        List<String> names = typeNames(types);
        if (names.isEmpty() && receiver.isEmpty())
            return null;
        return new Expectation(names, receiver, token, callMethod, parameterIndex, hasSystemEnum(types),
            systemProperty, formalParameter, List.copyOf(types),
            types.isEmpty() ? List.copyOf(names) : matchingTypeNames(types), formalParameter ? booleanDefault : null,
            formalParameter ? formalParameterName : ""); //$NON-NLS-1$
    }

    /** Тип ключа {@code коллекция[}: ключ соответствия, Число по ЕстьЧисловойИндекс, Строка для доступа по имени. */
    private static List<TypeItem> indexTypes(XtextResource resource, List<TypeItem> collection)
    {
        List<TypeItem> result = new ArrayList<>();
        for (TypeItem item : collection)
        {
            String name = lower(typeName(item));
            if (name.endsWith("соответствие")) //$NON-NLS-1$
            {
                result.addAll(propertyTypes(resource, elementTypes(resource, List.of(item)), "Ключ")); //$NON-NLS-1$
                continue;
            }
            Type type = resolveType(resource, item);
            Boolean numericIndex = BslNumericIndexTypes.allows(type, resource);
            if (Boolean.TRUE.equals(numericIndex))
                addTypeByName(result, NUMBER);
            if (NAMED_INDEX_TYPES.contains(name))
                addTypeByName(result, STRING);
        }
        return result;
    }

    private static Matcher receiverMatcher(String token, String preceding)
    {
        Matcher matcher = Pattern.compile("(?:^|[\\s(,])(" + SIMPLE_EXPRESSION + ")\\s*" //$NON-NLS-1$ //$NON-NLS-2$
            + Pattern.quote(token) + "$").matcher(preceding); //$NON-NLS-1$
        return matcher.find() ? matcher : null;
    }

    /** Ожидание в аргументе вызова: типы параметра, приёмник (имя параметра или ключа) и имя метода. */
    private record CallExpectation(List<TypeItem> types, String receiver, String method, Boolean booleanDefault,
        String formalParameterName)
    {
        CallExpectation(List<TypeItem> types, String receiver, String method)
        {
            this(types, receiver, method, null, ""); //$NON-NLS-1$
        }

        CallExpectation(List<TypeItem> types, String formalParameterName, String method, Boolean booleanDefault)
        {
            this(types, formalParameterName, method, booleanDefault, formalParameterName);
        }
    }

    /** {@code ТаблицаОжидаемыхТиповПараметраМетода} для вызова метода. */
    private static CallExpectation invocationExpectation(XtextResource resource, Invocation invocation, int index,
        ICompletionProposal[] list, int offset)
    {
        if (index < 0)
            return null;
        FeatureAccess access = invocation.getMethodAccess();
        String methodName = access != null && access.getName() != null ? access.getName() : ""; //$NON-NLS-1$
        List<Expression> args = invocation.getParams();
        Expression source = access instanceof DynamicFeatureAccess dynamic ? dynamic.getSource() : null;
        List<TypeItem> sourceTypes = expressionTypeItems(source);
        List<TypeItem> types = new ArrayList<>();
        CallExpectation formal = parameterExpectation(resource, invocation, index, types);
        String receiver = formal != null ? formal.receiver() : ""; //$NON-NLS-1$
        // ЭлементБлокировкиДанных.УстановитьЗначение("Поле", Значение): тип поля пространства блокировки.
        if (index == 1 && !args.isEmpty() && source != null
            && ("УстановитьЗначение".equalsIgnoreCase(methodName) || "SetValue".equalsIgnoreCase(methodName)) //$NON-NLS-1$ //$NON-NLS-2$
            && containsIgnoreCase(typeNames(sourceTypes), "ЭлементБлокировкиДанных")) //$NON-NLS-1$
        {
            String field = literalText(args.get(0));
            if (IDENTIFIER.matcher(field).matches())
                return new CallExpectation(BslLiteralValues.dataLockFieldTypes(resource, sourceTypes, field, types),
                    field, methodName);
        }
        if (FILL_PROPERTY_VALUES.equalsIgnoreCase(methodName) && index == 1 && !args.isEmpty() && args.get(0) != null)
        {
            types.clear();
            List<TypeItem> firstTypes = expressionTypeItems(args.get(0));
            if (!containsIgnoreCase(typeNames(firstTypes), STRUCTURE))
            {
                types.addAll(firstTypes);
                addTypeByName(types, STRUCTURE);
            }
            return new CallExpectation(types, expressionText(args.get(0)), methodName);
        }
        if (index == 1 && !args.isEmpty())
        {
            Expression query = BslQueryResultTypes.queryParameterReceiver(invocation);
            boolean insertParameter = "Вставить".equalsIgnoreCase(methodName) && source != null //$NON-NLS-1$
                && lower(expressionText(source)).endsWith("параметры"); //$NON-NLS-1$
            if (query != null || insertParameter)
            {
                String parameter = literalText(args.get(0));
                if (IDENTIFIER.matcher(parameter).matches())
                {
                    List<TypeItem> queryTypes = BslQueryResultTypes.queryParameterTypes(invocation, parameter);
                    if (!queryTypes.isEmpty() || insertParameter
                        || query == source && containsIgnoreCase(typeNames(sourceTypes), "Запрос")) //$NON-NLS-1$
                        return new CallExpectation(new ArrayList<>(queryTypes), parameter, methodName);
                }
            }
        }
        // ТаблицаЗначений/ТабличнаяЧасть.Найти(Значение, "Колонка")
        if ("Найти".equalsIgnoreCase(methodName) && index == 0 && args.size() > 1 && isTableType(sourceTypes)) //$NON-NLS-1$
        {
            String column = literalText(args.get(1));
            if (IDENTIFIER.matcher(column).matches())
                return new CallExpectation(propertyTypes(resource, elementTypes(resource, sourceTypes), column), column,
                    methodName);
        }
        // Структура.Вставить("Ключ", Значение)
        if ("Вставить".equalsIgnoreCase(methodName) && index >= 1 && !args.isEmpty() //$NON-NLS-1$
            && containsIgnoreCase(typeNames(sourceTypes), STRUCTURE))
        {
            String key = literalText(args.get(0));
            if (IDENTIFIER.matcher(key).matches())
            {
                List<TypeItem> owners = new ArrayList<>(sourceTypes);
                owners.addAll(variableTypesAtMethodEnd(resource, source));
                List<TypeItem> keyTypes = propertyTypes(resource, owners, key);
                if (keyTypes.isEmpty())
                    keyTypes = new ArrayList<>(BslLiteralValues.structureKeyTypes(resource, invocation, args, key));
                return new CallExpectation(keyTypes, key, methodName);
            }
        }
        // Массив.Добавить(Значение): тип элемента
        if ("Добавить".equalsIgnoreCase(methodName) && index == 0 && containsIgnoreCase(typeNames(sourceTypes), "Массив")) //$NON-NLS-1$ //$NON-NLS-2$
        {
            List<TypeItem> elements = elementTypes(resource, sourceTypes);
            if (!elements.isEmpty())
                return new CallExpectation(elements, receiver, methodName, null);
        }
        // БСП: ВыполнитьФункцию/ВыполнитьПроцедуру("Модуль.Метод", П1, …)
        if (("ВыполнитьФункцию".equalsIgnoreCase(methodName) || "ВыполнитьПроцедуру".equalsIgnoreCase(methodName)) //$NON-NLS-1$ //$NON-NLS-2$
            && !isPlatformMethod(access) && args.size() > 1 && index > 1)
        {
            CallExpectation target = executedMethodExpectation(resource, literalText(args.get(1)), index - 2, list,
                offset);
            if (target != null)
                return new CallExpectation(target.types(), target.receiver(), methodName, target.booleanDefault());
        }
        return new CallExpectation(types, receiver, methodName, formal != null ? formal.booleanDefault() : null);
    }

    /** {@code ТаблицаОжидаемыхТиповПараметраМетода} для конструктора {@code Новый Тип(…)}. */
    private static CallExpectation constructorExpectation(XtextResource resource, OperatorStyleCreator creator,
        int index, int offset)
    {
        if (index < 0)
            return null;
        Type type = resolveType(resource, creator.getType());
        if (type == null)
            return null;
        String typeName = typeName(type);
        List<Expression> args = creator.getParams();
        if ((STRUCTURE.equalsIgnoreCase(typeName) || "ФиксированнаяСтруктура".equalsIgnoreCase(typeName)) //$NON-NLS-1$
            && index >= 1 && !args.isEmpty())
        {
            String[] keys = literalText(args.get(0)).split(","); //$NON-NLS-1$
            if (index - 1 < keys.length)
            {
                String key = keys[index - 1].trim();
                if (IDENTIFIER.matcher(key).matches())
                {
                    List<TypeItem> keyTypes = propertyTypes(resource, constructedVariableTypes(resource, creator), key);
                    // Тип ключа из места передачи структуры (колонка отбора и т. п.) — как в списке литерала ключей.
                    if (keyTypes.isEmpty())
                        keyTypes = new ArrayList<>(BslLiteralValues.structureKeyTypes(resource, creator, args, key));
                    return new CallExpectation(keyTypes, key, typeName);
                }
            }
        }
        List<List<Parameter>> variants = new ArrayList<>();
        for (Ctor ctor : Global.typeConstructors(type))
            variants.add(ctor.getParams());
        Parameter parameter = chooseParameter(resource, variants, args, index, offset);
        if (parameter == null)
            return new CallExpectation(new ArrayList<>(), "", typeName); //$NON-NLS-1$
        return new CallExpectation(new ArrayList<>(parameter.getType()), parameterName(parameter), typeName, null);
    }

    /**
     * {@code ИмяПараметраВызоваМетода}: типы параметра {@code index} в {@code types}; результат —
     * приёмник и значение по умолчанию. Вариант синтаксиса подбирается по типам уже введённых аргументов.
     */
    private static CallExpectation parameterExpectation(XtextResource resource, Invocation invocation, int index,
        List<TypeItem> types)
    {
        for (FeatureEntry entry : featureEntries(invocation.getMethodAccess()))
        {
            EObject feature = entry != null ? entry.getFeature() : null;
            if (feature instanceof com._1c.g5.v8.dt.mcore.Method method && !feature.eIsProxy())
            {
                List<List<Parameter>> variants = new ArrayList<>();
                for (ParamSet set : method.getParamSet())
                    variants.add(set.getParams());
                Parameter parameter = chooseParameter(resource, variants, invocation.getParams(), index, -1);
                if (parameter != null)
                {
                    types.addAll(parameter.getType());
                    // Временная сигнатура EDT содержит Param1 и т. п. Имя есть в объявлении метода.
                    boolean mock = method instanceof BslContextDefMockMethod;
                    if (method instanceof BslContextDefMethod exported)
                        rememberHoverReceiverTarget(exported.getSourceUri(), resource.getURI());
                    var source = mock || types.isEmpty()
                        ? ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(method) : null;
                    FormalParam formal = source != null && source.getFormalParams().size() > index
                        ? source.getFormalParams().get(index) : null;
                    if (types.isEmpty() && formal != null)
                        types.addAll(formalParameterTypes(source, formal));
                    String name = mock ? nullToEmpty(formal != null ? formal.getName() : null) : parameterName(parameter);
                    return new CallExpectation(types, name, "", //$NON-NLS-1$
                        containsIgnoreCase(typeNames(types), BOOLEAN)
                            ? ParamHintHtmlModifier.booleanParameterDefault(method, index, name) : null);
                }
            }
            else if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method method && !feature.eIsProxy()
                && method.getFormalParams().size() > index)
            {
                FormalParam parameter = method.getFormalParams().get(index);
                types.addAll(formalParameterTypes(method, parameter));
                String name = nullToEmpty(parameter.getName());
                return new CallExpectation(types, name, "", //$NON-NLS-1$
                    containsIgnoreCase(typeNames(types), BOOLEAN)
                        ? ParamHintHtmlModifier.booleanParameterDefault(method, index, name) : null);
            }
        }
        return null;
    }

    /**
     * {@code ПодобратьВариантСинтаксисаМетодаПоТипамПараметров}: вариант, у которого тип одного из уже
     * введённых аргументов совпал с типом параметра; не подобран — последний вариант с таким параметром
     * (как цикл по вариантам в ИР).
     */
    private static Parameter chooseParameter(XtextResource resource, List<List<Parameter>> variants,
        List<Expression> args, int index, int offset)
    {
        List<List<Parameter>> withIndex = new ArrayList<>();
        for (List<Parameter> variant : variants)
        {
            if (variant.size() > index)
                withIndex.add(variant);
        }
        if (withIndex.isEmpty())
            return null;
        if (withIndex.size() > 1)
        {
            for (int i = 0; i < Math.min(args.size(), index); i++)
            {
                Expression arg = args.get(i);
                if (arg == null)
                    continue;
                List<String> actual = typeNames(expressionTypeItems(arg));
                if (actual.isEmpty())
                    continue;
                for (List<Parameter> variant : withIndex)
                {
                    for (String formal : typeNames(variant.get(i).getType()))
                    {
                        if (containsIgnoreCase(actual, formal))
                            return variant.get(index);
                    }
                }
            }
        }
        return withIndex.get(withIndex.size() - 1).get(index);
    }

    /** БСП: параметр метода, вызываемого по имени {@code Модуль.Метод} (или метода этого модуля). */
    private static CallExpectation executedMethodExpectation(XtextResource resource, String fullName, int index,
        ICompletionProposal[] list, int offset)
    {
        if (fullName.isEmpty() || index < 0)
            return null;
        int dot = fullName.lastIndexOf('.');
        String methodName = dot >= 0 ? fullName.substring(dot + 1) : fullName;
        if (dot < 0)
        {
            Module module = !resource.getContents().isEmpty() && resource.getContents().get(0) instanceof Module m
                ? m : null;
            if (module == null)
                return null;
            for (com._1c.g5.v8.dt.bsl.model.Method method : module.allMethods())
            {
                if (methodName.equalsIgnoreCase(method.getName()) && method.getFormalParams().size() > index)
                {
                    FormalParam parameter = method.getFormalParams().get(index);
                    return new CallExpectation(formalParameterTypes(method, parameter),
                        nullToEmpty(parameter.getName()), methodName,
                        ParamHintHtmlModifier.booleanParameterDefault(method, index, parameter.getName()));
                }
            }
            return null;
        }
        String moduleName = fullName.substring(0, dot);
        for (ICompletionProposal proposal : list)
        {
            if (!moduleName.equalsIgnoreCase(SmartContentAssistProcessor.filterMatchName(proposal)))
                continue;
            ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
            if (!(raw instanceof ConfigurableCompletionProposal configurable)
                || !(Global.getField(configurable, "additionalProposalInfo") instanceof Property property)) //$NON-NLS-1$
                continue;
            for (TypeItem item : property.getTypes())
            {
                Type type = resolveType(resource, item);
                ContextDef def = type != null ? type.getContextDef() : null;
                if (def == null)
                    continue;
                for (com._1c.g5.v8.dt.mcore.Method method : def.allMethods())
                {
                    if (!methodName.equalsIgnoreCase(method.getName()) && !methodName.equalsIgnoreCase(method.getNameRu()))
                        continue;
                    List<List<Parameter>> variants = new ArrayList<>();
                    for (ParamSet set : method.getParamSet())
                        variants.add(set.getParams());
                    Parameter parameter = chooseParameter(resource, variants, List.of(), index, offset);
                    if (parameter != null)
                        return new CallExpectation(new ArrayList<>(parameter.getType()), parameterName(parameter),
                            methodName, containsIgnoreCase(typeNames(parameter.getType()), BOOLEAN)
                                ? ParamHintHtmlModifier.booleanParameterDefault(method, index, parameterName(parameter))
                                : null);
                }
            }
        }
        return null;
    }

    private static boolean isPlatformMethod(FeatureAccess access)
    {
        for (FeatureEntry entry : featureEntries(access))
        {
            EObject feature = entry != null ? entry.getFeature() : null;
            if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method || feature instanceof BslContextDefMethod)
                return false;
        }
        return true;
    }

    private static List<FeatureEntry> featureEntries(FeatureAccess access)
    {
        if (access instanceof StaticFeatureAccess staticAccess)
            return staticAccess.getFeatureEntries();
        if (access instanceof DynamicFeatureAccess dynamic)
            return dynamic.getFeatureEntries();
        return List.of();
    }

    private static String parameterName(Parameter parameter)
    {
        String name = parameter.getNameRu();
        return name != null && !name.isEmpty() ? name : nullToEmpty(parameter.getName());
    }

    /** Сравнение со свойством конкретного объекта метаданных использует объявление свойства у этого объекта. */
    private static List<TypeItem> comparisonReceiverTypes(XtextResource resource, Expression expression,
        int start, int end, String text)
    {
        Expression left = expression != null ? expression : findExpression(resource, start, end);
        if (left instanceof DynamicFeatureAccess access && access.getSource() != null)
        {
            List<TypeItem> owners = expressionTypeItems(access.getSource());
            List<TypeItem> declared = concreteMetadataPropertyTypes(resource, owners, access.getName());
            if (!declared.isEmpty())
                return declared;
        }
        return expressionTypeItems(resource, start, end);
    }

    /**
     * У именованного элемента коллекции EDT создаёт PropertyType со ссылкой на тип элемента платформы.
     * Берём свойство из его собственного контекста: при разборе цепочки по абстрактному MetadataObject
     * одноимённые свойства разных видов объектов могут попасть в один набор.
     */
    private static List<TypeItem> concreteMetadataPropertyTypes(XtextResource resource, List<TypeItem> owners,
        String member)
    {
        if (owners.size() != 1 || member == null)
            return List.of();
        Type type = resolveType(resource, owners.get(0));
        if (type instanceof com._1c.g5.v8.dt.bsl.model.PropertyType)
            type = resolveType(resource, type.getParentType());
        if (type == null || type.getContextDef() == null || "MetadataObject".equals(type.getName())) //$NON-NLS-1$
            return List.of();
        // Сначала проверяем собственное объявление, затем принадлежность иерархии объектов метаданных.
        for (Property property : type.getContextDef().getProperties())
        {
            if (!member.equalsIgnoreCase(property.getName()) && !member.equalsIgnoreCase(property.getNameRu()))
                continue;
            for (Type parent = resolveType(resource, type.getParentType()); parent != null;
                parent = resolveType(resource, parent.getParentType()))
            {
                if ("MetadataObject".equals(parent.getName())) //$NON-NLS-1$
                    return new ArrayList<>(property.getTypes());
            }
        }
        return List.of();
    }

    /** Типы выражения в {@code [start, end)} берутся по его узлу AST. */
    private static List<TypeItem> expressionTypeItems(XtextResource resource, int start, int end)
    {
        return expressionTypeItems(findExpression(resource, start, end));
    }

    /** Первый список читает готовые типы, фоновое уточнение может заполнить кэш снимка. */
    private static List<TypeItem> expressionTypeItems(Expression expression)
    {
        return readyTypesOnly() || Display.getCurrent() != null ? readyExpressionTypes(expression)
            : BslStructureInsertCommentTypes.editorExpressionTypes(expression);
    }

    /** Типы переменной выражения {@code expression} в конце её метода (для ключей структуры). */
    private static List<TypeItem> variableTypesAtMethodEnd(XtextResource resource, Expression expression)
    {
        if (!(expression instanceof StaticFeatureAccess access))
            return List.of();
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (entry != null && entry.getFeature() instanceof Variable variable)
            {
                com._1c.g5.v8.dt.bsl.model.Method method = EcoreUtil2.getContainerOfType(variable,
                    com._1c.g5.v8.dt.bsl.model.Method.class);
                ICompositeNode node = method != null ? NodeModelUtils.findActualNodeFor(method) : null;
                if (node != null)
                    return variableTypeItemsAt(variable, node.getEndOffset() - 1, method.environments());
            }
        }
        return List.of();
    }

    /** {@code ПеременнаяКонструктора}: типы переменной, которой присваивается {@code Новый Структура(…)}. */
    private static List<TypeItem> constructedVariableTypes(XtextResource resource, OperatorStyleCreator creator)
    {
        List<TypeItem> result = new ArrayList<>(expressionTypeItems(creator));
        SimpleStatement statement = EcoreUtil2.getContainerOfType(creator, SimpleStatement.class);
        if (statement != null && statement.getRight() == creator && statement.getLeft() != null)
            result.addAll(variableTypesAtMethodEnd(resource, statement.getLeft()));
        return result;
    }

    /** Типы свойства {@code name} у типов {@code owners}. */
    private static List<TypeItem> propertyTypes(XtextResource resource, List<TypeItem> owners, String name)
    {
        List<TypeItem> result = new ArrayList<>();
        for (TypeItem owner : owners)
        {
            Type type = resolveType(resource, owner);
            ContextDef def = type != null ? type.getContextDef() : null;
            if (def == null)
                continue;
            for (Property property : def.allProperties())
            {
                if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                    result.addAll(property.getTypes());
            }
        }
        return result;
    }

    /** Типы элементов коллекций {@code owners}. */
    private static List<TypeItem> elementTypes(XtextResource resource, List<TypeItem> owners)
    {
        List<TypeItem> result = new ArrayList<>();
        for (TypeItem owner : owners)
        {
            Type type = resolveType(resource, owner);
            TypeContainer elements = type != null ? type.getCollectionElementTypes() : null;
            if (elements != null)
                result.addAll(elements.allTypes());
        }
        return result;
    }

    private static boolean isTableType(List<TypeItem> types)
    {
        for (String name : typeNames(types))
        {
            String lowered = lower(name);
            if (lowered.contains("таблицазначений") || lowered.contains("табличнаячасть")) //$NON-NLS-1$ //$NON-NLS-2$
                return true;
        }
        return false;
    }

    private static boolean hasSystemEnum(List<TypeItem> types)
    {
        for (TypeItem item : types)
        {
            EObject loaded = item != null && item.eIsProxy() && READ_RESOURCE.get() != null
                ? ForeignModuleModel.resolveForHint(item, READ_RESOURCE.get()) : item;
            if (loaded instanceof Type type && !type.eIsProxy() && type.isSysEnum())
                return true;
        }
        return false;
    }

    private static Type resolveType(XtextResource resource, TypeItem item)
    {
        if (item == null)
            return null;
        EObject resolved = ForeignModuleModel.resolveForHint(item, resource);
        return resolved instanceof Type type && !type.eIsProxy() ? type : null;
    }

    /** Типы результата функции у «Возврат»: типы выражений остальных её «Возврат». */
    private static List<TypeItem> returnTypes(XtextResource resource, int offset)
    {
        List<TypeItem> result = new ArrayList<>();
        com._1c.g5.v8.dt.bsl.model.Method method = methodAt(resource, offset);
        if (!(method instanceof com._1c.g5.v8.dt.bsl.model.Function))
            return result;
        for (ReturnStatement statement : EcoreUtil2.getAllContentsOfType(method, ReturnStatement.class))
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(statement);
            if (node != null && node.getOffset() <= offset && offset <= node.getEndOffset())
                continue;
            if (statement.getExpression() != null)
                result.addAll(statement.getExpression().getTypes());
        }
        return result;
    }

    /**
     * Приёмник — системное свойство ({@code ЛиСистемноеСлово}): {@code имя@тип владельца} в нижнем
     * регистре; иначе {@code null}.
     */
    private static String systemProperty(XtextResource resource, int start, int end, String text)
    {
        Expression expression = findExpression(resource, start, end);
        if (!(expression instanceof FeatureAccess access))
            return null;
        String name = lastFragment(text);
        for (FeatureEntry entry : featureEntries(access))
        {
            EObject feature = entry != null ? entry.getFeature() : null;
            if (!(feature instanceof Property property) || feature.eIsProxy())
                continue;
            Type owner = EcoreUtil2.getContainerOfType(property, Type.class);
            if (owner != null)
                return lower(name) + "@" + lower(typeName(owner)); //$NON-NLS-1$
        }
        return null;
    }

    private static Environments environmentsOf(XtextResource resource, EObject variable)
    {
        com._1c.g5.v8.dt.bsl.model.Method method = EcoreUtil2.getContainerOfType(variable,
            com._1c.g5.v8.dt.bsl.model.Method.class);
        return method != null ? method.environments() : moduleEnvironments(resource);
    }

    private static Environments moduleEnvironments(XtextResource resource)
    {
        return !resource.getContents().isEmpty() && resource.getContents().get(0) instanceof Module module
            ? module.environments() : null;
    }

    private static com._1c.g5.v8.dt.bsl.model.Method methodAt(XtextResource resource, int offset)
    {
        if (resource.getParseResult() == null)
            return null;
        INode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
        if (leaf == null && offset > 0)
            leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset - 1);
        EObject semantic = leaf != null ? leaf.getSemanticElement() : null;
        return semantic != null ? EcoreUtil2.getContainerOfType(semantic, com._1c.g5.v8.dt.bsl.model.Method.class)
            : null;
    }

    /** Переменная с именем {@code name} метода, в котором стоит {@code offset}, или модуля. */
    private static Variable findVariable(XtextResource resource, String name, int offset)
    {
        EObject container = methodAt(resource, offset);
        if (container == null && !resource.getContents().isEmpty())
            container = resource.getContents().get(0);
        if (container == null)
            return null;
        for (var contents = container.eAllContents(); contents.hasNext();)
        {
            EObject candidate = contents.next();
            if (candidate instanceof Variable variable && name.equalsIgnoreCase(variable.getName()))
                return variable;
        }
        return null;
    }

    /** Полное выражение перед оператором: вызов, литерал, скобки или составное выражение. */
    private static Expression findExpressionEndingAt(XtextResource resource, int end)
    {
        Expression result = null;
        if (resource.getParseResult() == null || end <= 0)
            return null;
        INode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), end - 1);
        int start = end;
        for (INode node = leaf; node != null; node = node.getParent())
        {
            if (node.getSemanticElement() instanceof Expression expression)
            {
                ICompositeNode actual = NodeModelUtils.findActualNodeFor(expression);
                if (actual != null && actual.getEndOffset() == end && actual.getOffset() < start)
                {
                    result = expression;
                    start = actual.getOffset();
                }
            }
        }
        return result;
    }

    private static Expression findExpression(XtextResource resource, int start, int end)
    {
        if (resource.getParseResult() == null || end <= start)
            return null;
        INode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), end - 1);
        for (INode node = leaf; node != null; node = node.getParent())
        {
            if (node.getOffset() < start)
                break;
            if (node.getSemanticElement() instanceof Expression expression)
            {
                ICompositeNode actual = NodeModelUtils.findActualNodeFor(expression);
                if (actual != null && actual.getOffset() == start && actual.getEndOffset() == end)
                    return expression;
            }
        }
        return null;
    }

    private static String expressionText(Expression expression)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(expression);
        String text = node != null ? NodeModelUtils.getTokenText(node) : null;
        return text != null ? text.trim() : ""; //$NON-NLS-1$
    }

    /** {@code ТекстИзВстроенногоЯзыкаЛкс}: значение строкового литерала; не литерал — пусто. */
    private static String literalText(Expression expression)
    {
        String text = expression != null ? expressionText(expression) : ""; //$NON-NLS-1$
        if (text.length() < 2 || text.charAt(0) != '"' || text.charAt(text.length() - 1) != '"')
            return ""; //$NON-NLS-1$
        return text.substring(1, text.length() - 1).replace("\"\"", "\"").trim(); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Тип параметра вызова — из актуального комментария, как в BslCommentUiUtils$2 EDT.
     * Без описания — NORMAL после объявления параметра, как в той же штатной подсказке.
     * getVariableTypesAtOffset предпочитает LIGHT даже при наличии NORMAL.
     * Один путь для подсказки при наведении и боковой подсказки списка.
     */
    private static List<TypeItem> formalParameterTypes(com._1c.g5.v8.dt.bsl.model.Method method,
        FormalParam parameter)
    {
        if (method.eResource() != null)
            rememberHoverReceiverTarget(method.eResource().getURI(), null);
        ICompositeNode node = NodeModelUtils.findActualNodeFor(parameter);
        List<TypeItem> documented = readyTypesOnly() ? null : BslMethodParameterTypes.fromComment(method, parameter);
        if (documented != null && !documented.isEmpty())
            return documented;
        var foreign = ParamHintHtmlModifier.expectedParameterTypes(method, parameter.getName());
        if (foreign != null && !foreign.isEmpty())
        {
            List<TypeItem> result = new ArrayList<>();
            for (var type : foreign)
            {
                if (type.uri() != null)
                {
                    var proxy = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createType();
                    ((org.eclipse.emf.ecore.InternalEObject)proxy).eSetProxyURI(type.uri());
                    result.add(proxy);
                }
                else if (type.name() != null)
                    addTypeByName(result, type.name());
            }
            return result;
        }
        try
        {
            // BslCommentUiUtils$2: getVariableTypesAfterModelObject(param, param).
            // Этот API читает NORMAL в getTotalEndOffset(), а не LIGHT в getEndOffset().
            List<TypeItem> normal = node != null
                ? TypeSystemUtil.getVariableTypesAfterModelObject(parameter, parameter) : List.of();
            return node != null ? new ArrayList<>(BslStructureInsertCommentTypes.arrayVariableTypes(normal, parameter,
                node.getTotalEndOffset(), method.environments())) : new ArrayList<>();
        }
        catch (RuntimeException error)
        {
            return new ArrayList<>();
        }
    }

    /** Готовый тип переменной в точке — тем же вызовом, что боковая подсказка EDT. */
    private static List<TypeItem> variableTypeItemsAt(Variable variable, int offset, Environments environments)
    {
        if (environments == null)
            return new ArrayList<>();
        try
        {
            List<TypeItem> types = TypeSystemUtil.getVariableTypesAtOffset(variable, offset, environments);
            return new ArrayList<>(BslStructureInsertCommentTypes.arrayVariableTypes(types, variable, offset,
                environments));
        }
        catch (RuntimeException e)
        {
            return new ArrayList<>();
        }
    }

    /** Известную процедуру поставляет только EDT: её отсутствие не делает метод неизвестным. */
    private static void excludeKnownProcedures(XtextResource resource, List<TypeItem> parentTypes,
        Map<String, String> names)
    {
        if (names.isEmpty())
            return;
        Set<String> procedures = new HashSet<>();
        Set<String> functions = new HashSet<>();
        for (TypeItem item : parentTypes)
        {
            Type type = resolveType(resource, item);
            ContextDef def = type != null && !type.eIsProxy() ? type.getContextDef() : null;
            if (def == null || def.eIsProxy())
                continue;
            for (com._1c.g5.v8.dt.mcore.Method method : def.allMethods())
            {
                if (method.eIsProxy())
                    continue;
                Set<String> target = method.isRetVal() ? functions : procedures;
                if (method.getName() != null)
                    target.add("m:" + lower(method.getName())); //$NON-NLS-1$
                if (method.getNameRu() != null)
                    target.add("m:" + lower(method.getNameRu())); //$NON-NLS-1$
            }
        }
        // У другого возможного типа родителя одноимённый метод может возвращать значение.
        procedures.removeAll(functions);
        Set<String> excluded = new LinkedHashSet<>(names.keySet());
        excluded.retainAll(procedures);
        names.keySet().removeAll(excluded);
    }

    /** Типы добавленных членов: тот же вычислитель выражений и состояния переменных, что у слов EDT. */
    private static Map<String, List<String>> collectMemberTypes(XtextResource resource, Context context,
        Map<String, String> names, ICompletionProposal[] list)
    {
        Map<String, List<String>> result = new LinkedHashMap<>();
        // Базовый список публикуется без типов; модель здесь читает только фоновая задача полного снимка.
        if (Display.getCurrent() != null)
            return result;
        var method = methodAt(resource, context.start());
        if (method == null)
            return result;
        Set<String> stock = new HashSet<>();
        for (ICompletionProposal proposal : list)
            if (!(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal))
                stock.add(lower(SmartContentAssistProcessor.filterMatchName(proposal)));
        for (FeatureAccess access : EcoreUtil2.getAllContentsOfType(method, FeatureAccess.class))
        {
            String name = access.getName();
            if (name == null || stock.contains(lower(name)))
                continue;
            boolean call = access.eContainer() instanceof Invocation invocation
                && invocation.getMethodAccess() == access;
            String key = (call ? "m:" : "p:") + lower(name); //$NON-NLS-1$ //$NON-NLS-2$
            if (!names.containsKey(key)
                || !expressionText(access).equalsIgnoreCase(context.parent() + "." + name)) //$NON-NLS-1$
                continue;
            ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
            if (node == null || node.getOffset() <= context.anchor() && node.getEndOffset() >= context.caret())
                continue;
            Expression value = call ? (Invocation)access.eContainer() : access;
            // Для неизвестного свойства EDT не хранит тип слева от '='. Выводим его из значения справа.
            if (!call && access.eContainer() instanceof SimpleStatement statement
                && statement.getLeft() == access && statement.getRight() != null)
                value = statement.getRight();
            ICompositeNode valueNode = NodeModelUtils.findActualNodeFor(value);
            if (valueNode == null)
                continue;
            try
            {
                List<String> types = typeNames(expressionTypeItems(value));
                List<String> merged = result.computeIfAbsent(key, ignored -> new ArrayList<>());
                for (String type : types)
                    if (!containsIgnoreCase(merged, type))
                        merged.add(type);
            }
            catch (RuntimeException error)
            {
                // Тип этого обращения пока недоступен; остальные члены продолжаем рассчитывать.
            }
        }
        return result;
    }

    /** Типы переменных списка (строки EDT с {@code FantomVariableOccurrence}) в точке списка. */
    private static void collectVariableTypes(XtextResource resource, Context context, ICompletionProposal[] list,
        Map<String, List<String>> result)
    {
        for (ICompletionProposal proposal : list)
        {
            ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
            if (!(raw instanceof ConfigurableCompletionProposal configurable))
                continue;
            FunctionReturnTypes.VariableTarget target = FunctionReturnTypes.variableTargetOf(
                Global.getField(configurable, "additionalProposalInfo")); //$NON-NLS-1$
            if (target == null || target.fragment() == null)
                continue;
            String key = lower(target.name());
            if (result.containsKey(key))
                continue;
            EObject object = resource.getEObject(target.fragment());
            if (!(object instanceof Variable variable))
                continue;
            result.put(key, matchingTypeNames(variableTypeItemsAt(variable, context.start(), environmentsOf(resource, variable))));
        }
    }

    // ------------------------------------------------------------------------------------------
    // Сведения модели для новых слов
    // ------------------------------------------------------------------------------------------

    /** {@link Facts} места, включая имена переменных для генератора запроса после {@code Новый}. */
    private static Facts facts(XtextResource resource, Context context, Expectation expectation,
        ParamHintHtmlModifier.CallSiteInfo site, List<TypeItem> parentItems, boolean detailed)
    {
        Expression selectionExpression = selectedExpression(resource, context);
        String preceding = stripEnd(context.preceding());
        IDocument document = context.document();
        EObject root = BslNodeLookup.rootAst(resource);
        Module module = root instanceof Module m ? m : null;
        com._1c.g5.v8.dt.bsl.model.Method method = methodAt(resource, context.start());
        if (context.loopCollection() != null)
            return new Facts(-1, List.of(), false, false, false, Set.of(), List.of(), Set.of(), false, false,
                locals(resource, module, method, context.start(), false, false), List.of(), false, List.of(), null,
                method == null, module != null ? module.getModuleType() : null, Map.of(), List.of(), null, false,
                loopElementTypes(resource, context.loopCollection()));
        Environments environments = method != null ? method.environments() : module != null ? module.environments() : null;
        boolean queryAllowed = environments != null
            && (!environments.contains(Environment.MNG_CLIENT) || environments.contains(Environment.CLIENT));
        // После «Новый» нужны только занятые имена, остальные премии здесь не рассчитываются.
        if (endsWithWord(preceding, "Новый")) //$NON-NLS-1$
            return new Facts(-1, List.of(), false, false, false, Set.of(), List.of(), Set.of(), false, false,
                locals(resource, module, method, context.start(), false), List.of(), selectionExpression != null,
                List.of(), null, method == null,
                module != null ? module.getModuleType() : null, Map.of(), List.of(), null, queryAllowed, List.of());
        Type parentType = parentItems.isEmpty() ? null : resolveType(resource, parentItems.get(0));
        String parentName = parentType != null ? lower(typeName(parentType)) : ""; //$NON-NLS-1$
        TypeContainer elements = parentType != null ? parentType.getCollectionElementTypes() : null;
        // Единый с автопроверкой признак ЕстьЧисловойИндекс из ИР (#892).
        boolean parentIndexed = Boolean.TRUE.equals(BslNumericIndexTypes.allows(parentType, resource));
        boolean parentSystemEnum = parentType != null && (parentType.isSysEnum()
            || parentName.startsWith("перечисление") && parentName.indexOf('.') < 0); //$NON-NLS-1$
        Set<String> constructorTypes = new HashSet<>();
        Set<String> objectPropertyEnums = new HashSet<>();
        if (expectation != null)
        {
            for (String name : receiverTypes(expectation))
            {
                String clean = firstFragment(firstFragment(name, '('), '[');
                // ЕстьКонструктор
                if (!Global.typeConstructors(platformType(resource, clean)).isEmpty())
                    constructorTypes.add(lower(clean));
            }
            // ИР проверяет таблицу перечислимых свойств МД независимо от isSysEnum:
            // например, ВидИерархии у свойства справочника не помечен системным перечислением.
            objectPropertyEnums.addAll(objectPropertyEnums(resource));
        }
        List<String> nestedTypes = new ArrayList<>();
        Matcher typeOf = TYPE_OF.matcher(preceding);
        if (typeOf.find())
        {
            int start = context.precedingStart() + typeOf.start(1);
            int end = start + typeOf.group(1).length();
            nestedTypes.addAll(typeNames(detailed ? expressionTypeItems(resource, start, end)
                : readyExpressionTypes(findExpression(resource, start, end))));
        }
        else if (context.parent().isEmpty()
            && !SmartContentAssistProcessor.isStringLiteralAssistContext(document, context.caret()))
        {
            // ИР: РассчитатьОжидаемыйТипВыражения берёт типы результата вызова, если параметр принимает Тип.
            FeatureAccess access = site != null && site.owner instanceof Invocation invocation
                ? invocation.getMethodAccess() : null;
            List<String> expected = expectation != null ? expectation.types() : List.of();
            if (expectation != null && expectation.formalParameter() && containsIgnoreCase(expected, "Тип")) //$NON-NLS-1$
                nestedTypes.addAll(typeNames(BslLiteralValues.typeArgumentReturnTypes(access)));
        }
        boolean formClient = module != null && module.getModuleType() == ModuleType.FORM_MODULE
            && method != null && environments != null && environments.contains(Environment.MNG_CLIENT);
        boolean structureConstructor = site != null && site.owner instanceof OperatorStyleCreator creator
            && STRUCTURE.equalsIgnoreCase(typeName(resolveType(resource, creator.getType())));
        // Типы переменных нужны только <ЗаполнитьСвойства> (строка из одного «Родитель.»)
        boolean fillProperties = false;
        try
        {
            int lineOffset = document.getLineInformationOfOffset(context.anchor()).getOffset();
            fillProperties = !context.parent().isEmpty()
                && document.get(lineOffset, context.anchor() - lineOffset).strip().equals(context.parent() + "."); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            fillProperties = false;
        }
        List<Local> locals = locals(resource, module, method, context.start(), detailed && fillProperties);
        List<Local> receiverProperties = new ArrayList<>();
        if (expectation != null && "=".equals(expectation.token()) && expectation.receiver().indexOf('.') > 0 //$NON-NLS-1$
            && !context.parent().isEmpty())
            receiverProperties = receiverProperties(resource, context, expectation);
        List<String> selectionTypes = new ArrayList<>();
        if (selectionExpression != null)
        {
            String text = context.selected();
            int lead = text.length() - text.stripLeading().length();
            int start = context.caret() + lead;
            String trimmed = text.strip();
            selectionTypes.addAll(typeNames(expressionTypeItems(resource, start, start + trimmed.length())));
        }
        List<String> queryTotals = detailed && "РезультатЗапроса".equals(typeName(parentType)) //$NON-NLS-1$
            ? BslQueryResultTypes.totalColumnsOf(findExpression(resource, context.start(), context.anchor() - 1))
            : null;
        List<String> tempTableColumns = detailed && "КолонкиВременнойТаблицыЗапроса".equals(typeName(parentType)) //$NON-NLS-1$
            ? BslTempTableSessions.columnNames(findExpression(resource, context.start(), context.anchor() - 1),
                org.eclipse.xtext.util.CancelIndicator.NullImpl)
            : null;
        List<String> methodParameters = new ArrayList<>();
        if (method != null)
            for (FormalParam parameter : method.getFormalParams())
                methodParameters.add(parameter.getName());
        return new Facts(method != null ? bodyStartLine(document, method) : -1, typeNames(parentItems),
            elements != null && !elements.allTypes().isEmpty(), parentIndexed, parentSystemEnum, constructorTypes,
            nestedTypes, objectPropertyEnums, formClient, structureConstructor, locals, receiverProperties,
            selectionExpression != null, selectionTypes, queryTotals, method == null,
            module != null ? module.getModuleType() : null,
            context.parent().isEmpty() ? CommonModuleAssistGroups.groupWords(resource, context.start()) : Map.of(),
            methodParameters, tempTableColumns, queryAllowed, List.of());
    }

    /** ИР берёт тип элемента у первого найденного типа коллекции. */
    private static List<String> loopElementTypes(XtextResource resource, LoopCollection loop)
    {
        if (loop == null)
            return List.of();
        int end = loop.offset() + loop.text().length();
        boolean readyOnly = readyTypesOnly();
        List<TypeItem> types = readyOnly ? readyExpressionTypes(findExpression(resource, loop.offset(), end))
            : expressionTypeItems(resource, loop.offset(), end);
        Type collection = types.isEmpty() ? null
            : readyOnly ? (types.get(0) instanceof Type type ? type : null) : resolveType(resource, types.get(0));
        TypeContainer elements = collection == null ? null : collection.getCollectionElementTypes();
        return elements == null ? List.of() : readyOnly
            ? typeNames(elements.allTypes().stream().filter(item -> item != null && !item.eIsProxy()).toList())
            : typeNames(elements.allTypes());
    }

    /** Выделение выражения, а не инструкции: границы без внешних пробелов должны совпасть с узлом AST. */
    private static Expression selectedExpression(XtextResource resource, Context context)
    {
        String selected = context.selected();
        if (selected.isBlank())
            return null;
        int start = context.caret() + selected.length() - selected.stripLeading().length();
        int end = context.caret() + selected.stripTrailing().length();
        return findExpression(resource, start, end);
    }

    /** {@code мНомерПервойСтрокиТелаМетода}: строка после закрывающей скобки параметров (с 0); {@code -1} — нет. */
    private static int bodyStartLine(IDocument document, com._1c.g5.v8.dt.bsl.model.Method method)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
        if (node == null)
            return -1;
        try
        {
            int from = node.getOffset();
            List<FormalParam> params = method.getFormalParams();
            ICompositeNode last = params.isEmpty() ? null : NodeModelUtils.findActualNodeFor(params.get(params.size() - 1));
            if (last != null)
                from = last.getEndOffset();
            else
            {
                int open = document.get(node.getOffset(), node.getLength()).indexOf('(');
                if (open >= 0)
                    from = node.getOffset() + open + 1;
            }
            int close = document.get(from, node.getEndOffset() - from).indexOf(')');
            return close >= 0 ? document.getLineOfOffset(from + close) + 1 : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    /**
     * Переменные метода (параметры, {@code Перем}, неявные) и модуля; {@code visible} — определена до
     * {@code offset}. Типы — в точке {@code offset}, только при {@code withTypes} и для видимых.
     */
    private static List<Local> locals(XtextResource resource, Module module, com._1c.g5.v8.dt.bsl.model.Method method,
        int offset, boolean withTypes)
    {
        return locals(resource, module, method, offset, withTypes, true);
    }

    private static List<Local> locals(XtextResource resource, Module module, com._1c.g5.v8.dt.bsl.model.Method method,
        int offset, boolean withTypes, boolean checkVisibility)
    {
        List<Local> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<Variable> variables = new ArrayList<>();
        Map<Variable, Boolean> visible = new java.util.IdentityHashMap<>();
        if (method != null)
        {
            for (FormalParam param : method.getFormalParams())
                visible.put(param, Boolean.TRUE);
            variables.addAll(method.getFormalParams());
            for (DeclareStatement statement : method.allDeclareStatements())
            {
                for (ExplicitVariable variable : statement.getVariables())
                {
                    variables.add(variable);
                    visible.put(variable, Boolean.TRUE);
                }
            }
            // Неявная переменная видна, если её первое обращение — до места
            Map<Variable, Integer> firstAccess = new java.util.IdentityHashMap<>();
            if (checkVisibility)
            {
                for (StaticFeatureAccess access : EcoreUtil2.getAllContentsOfType(method, StaticFeatureAccess.class))
                {
                    ImplicitVariable variable = access.getImplicitVariable();
                    ICompositeNode node = variable != null ? NodeModelUtils.findActualNodeFor(access) : null;
                    if (node != null)
                        firstAccess.merge(variable, Integer.valueOf(node.getOffset()), Math::min);
                }
            }
            for (ImplicitVariable variable : method.getImplicitVariables())
            {
                variables.add(variable);
                Integer first = firstAccess.get(variable);
                visible.put(variable, Boolean.valueOf(first != null && first.intValue() < offset));
            }
        }
        if (module != null)
        {
            for (DeclareStatement statement : module.getDeclareStatements())
            {
                for (ExplicitVariable variable : statement.getVariables())
                {
                    variables.add(variable);
                    visible.put(variable, Boolean.TRUE);
                }
            }
        }
        for (Variable variable : variables)
        {
            String name = variable.getName();
            if (name == null || name.isEmpty() || !seen.add(lower(name)))
                continue;
            boolean isVisible = Boolean.TRUE.equals(visible.get(variable));
            List<String> types = withTypes && isVisible
                ? typeNames(variableTypeItemsAt(variable, offset, environmentsOf(resource, variable))) : List.of();
            result.add(new Local(name, types, isVisible));
        }
        return result;
    }

    /**
     * ИР: {@code ПодобратьПараметрыВызоваМетода}/{@code ПроверитьДобавитьСквознойПараметр}.
     * Только одноимённое доступное свойство; неизвестный тип не запрещает подстановку.
     * Возвращает null, если ни одного параметра не подобрано.
     */
    static List<String> pickCallArguments(IDocument document, int offset, ICompletionProposal proposal)
    {
        if (!(document instanceof IXtextDocument xtextDocument))
            return null;
        Object info = proposalInfo(proposal);
        ParamSet signature = SmartContentAssistProcessor.paramSetSignatureOf(proposal);
        if (signature == null && !(info instanceof com._1c.g5.v8.dt.bsl.model.Method)
            && !(info instanceof BslContextDefMethod))
            return null;
        return ContentAssistSessionReloader.readOnlyPeekAst(xtextDocument, resource ->
        {
            boolean ready = ContentAssistSessionReloader.isAssistModelReadyUpTo(document, resource, offset);
            ContentAssistSessionReloader.logAssistTiming(document, "pickCallArguments", System.nanoTime(), //$NON-NLS-1$
                "offset=" + offset + " ready=" + ready); //$NON-NLS-1$ //$NON-NLS-2$
            if (!ready || resource.getContents().isEmpty()
                || !(resource.getContents().get(0) instanceof Module module))
                return null;
            var method = methodAt(resource, offset);
            List<String> names = new ArrayList<>();
            List<List<String>> types = new ArrayList<>();
            int required = 0;
            if (signature != null)
            {
                // Контекстные ПолучитьФорму/ОткрытьФорму ИР оставляет без подбора.
                String name = SmartContentAssistProcessor.parseProposalListName(proposal.getDisplayString());
                if (module.getModuleType() == ModuleType.FORM_MODULE
                    && ("ПолучитьФорму".equalsIgnoreCase(name) || "ОткрытьФорму".equalsIgnoreCase(name)
                        || "GetForm".equalsIgnoreCase(name) || "OpenForm".equalsIgnoreCase(name)))
                    return null;
                required = Math.max(0, signature.getMinParams());
                var source = signature.eContainer() instanceof com._1c.g5.v8.dt.mcore.Method target
                    ? ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(target) : null;
                for (Parameter parameter : signature.getParams())
                {
                    names.add(parameterName(parameter));
                    List<TypeItem> items = new ArrayList<>(parameter.getType());
                    int index = names.size() - 1;
                    if (items.isEmpty() && source != null && source.getFormalParams().size() > index)
                        items.addAll(formalParameterTypes(source, source.getFormalParams().get(index)));
                    types.add(callTypeNames(resource, items));
                }
            }
            else
            {
                // Экспортный образ другого модуля — BslContextDefMethod, а не Method.
                // Исходный метод разрешаем тем же путём, что подсказка параметров EDT.
                var target = info instanceof EObject object
                    ? ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(object) : null;
                if (target == null || target.eIsProxy())
                    return null;
                for (FormalParam parameter : target.getFormalParams())
                {
                    names.add(parameter.getName());
                    types.add(callTypeNames(resource, formalParameterTypes(target, parameter)));
                    if (parameter.getDefaultValue() == null)
                        required = names.size();
                }
            }
            Map<String, Local> candidates = new LinkedHashMap<>();
            Set<String> localNames = new HashSet<>();
            // Сначала локальные: они затеняют переменные модуля и свойства контекста.
            for (Local local : locals(resource, module, method, offset, false))
                if (local.visible())
                {
                    candidates.putIfAbsent(lower(local.name()), local);
                    localNames.add(lower(local.name()));
                }
            var contexts = resource.getResourceServiceProvider().get(
                com._1c.g5.v8.dt.bsl.contextdef.IBslModuleContextDefService.class);
            ContextDef context = contexts != null ? contexts.getContextDef(module) : null;
            List<ContextDef> contextDefs = new ArrayList<>();
            if (context != null)
                contextDefs.add(context);
            if (module.getOwner() != null
                && Global.invoke(module.getOwner(), "getFormContext") instanceof ContextDef formContext) //$NON-NLS-1$
                contextDefs.add(formContext);
            Environments environments = method != null ? method.environments() : module.environments();
            for (ContextDef contextDef : contextDefs)
                for (Property property : contextDef.allProperties())
                {
                    if (!property.isReadable() || environments != null
                        && !property.environments().containsAny(environments))
                        continue;
                    if (property.getName() != null)
                        candidates.putIfAbsent(lower(property.getName()),
                            new Local(property.getName(), callTypeNames(resource, property.getTypes()), true));
                    if (property.getNameRu() != null && !property.getNameRu().isEmpty())
                        candidates.putIfAbsent(lower(property.getNameRu()),
                            new Local(property.getNameRu(), callTypeNames(resource, property.getTypes()), true));
                }
            List<String> arguments = new ArrayList<>();
            boolean matched = false;
            for (int i = 0; i < names.size(); i++)
            {
                String name = names.get(i);
                Local candidate = candidates.get(lower(name));
                List<String> actualTypes = candidate != null ? candidate.types() : List.of();
                Variable variable = candidate != null && localNames.contains(lower(candidate.name()))
                    ? findVariable(resource, candidate.name(), offset) : null;
                if (variable == null && localNames.contains(lower(name)))
                    for (DeclareStatement statement : module.getDeclareStatements())
                        for (ExplicitVariable declared : statement.getVariables())
                            if (name.equalsIgnoreCase(declared.getName()))
                                variable = declared;
                if (variable != null)
                {
                    actualTypes = callTypeNames(resource,
                        variableTypeItemsAt(variable, offset, environmentsOf(resource, variable)));
                    // У формального параметра EDT показывает также типы его описания.
                    // Состояние в точке может содержать только выведенное «Число»,
                    // хотя комментарий объявляет «ФормаКлиентскогоПриложения».
                    if (variable instanceof FormalParam formal
                        && formal.eContainer() instanceof com._1c.g5.v8.dt.bsl.model.Method owner)
                    {
                        List<TypeItem> declaredItems = formalParameterTypes(owner, formal);
                        List<String> declaredTypes = callTypeNames(resource, declaredItems);
                        for (String type : declaredTypes)
                            if (!containsIgnoreCase(actualTypes, type))
                                actualTypes.add(type);
                    }
                }
                List<String> expectedTypes = types.get(i);
                boolean compatible = actualTypes.isEmpty() || expectedTypes.isEmpty()
                    || actualTypes.stream().anyMatch(type -> containsIgnoreCase(expectedTypes, type));
                String argument = candidate != null && compatible ? candidate.name() : ""; //$NON-NLS-1$
                if (candidate == null && module.getModuleType() == ModuleType.FORM_MODULE
                    && "ЭтаФорма".equalsIgnoreCase(name))
                    argument = "ЭтаФорма"; //$NON-NLS-1$
                matched |= !argument.isEmpty();
                arguments.add(argument);
            }
            while (arguments.size() > required && arguments.get(arguments.size() - 1).isEmpty())
                arguments.remove(arguments.size() - 1);
            return matched ? arguments : null;
        });
    }

    /** Как в расчёте списка: ссылки на типы разрешаются в ресурсе текущего модуля. */
    private static List<String> callTypeNames(XtextResource resource, List<TypeItem> items)
    {
        var previous = READ_RESOURCE.get();
        READ_RESOURCE.set(resource);
        try
        {
            return typeNames(items);
        }
        finally
        {
            if (previous == null)
                READ_RESOURCE.remove();
            else
                READ_RESOURCE.set(previous);
        }
    }

    /** Свойства объекта {@code ИмяЛевогоОбъекта} приёмника {@code Объект.Свойство =}; {@code visible} — запись разрешена. */
    private static List<Local> receiverProperties(XtextResource resource, Context context, Expectation expectation)
    {
        List<Local> result = new ArrayList<>();
        String preceding = stripEnd(context.preceding());
        String token = expectation.token();
        if (!preceding.endsWith(token))
            return result;
        String before = stripEnd(preceding.substring(0, preceding.length() - token.length()));
        String receiver = expectation.receiver();
        if (!before.endsWith(receiver))
            return result;
        String object = firstFragment(receiver, '.');
        int start = context.precedingStart() + before.length() - receiver.length();
        List<TypeItem> types = expressionTypeItems(resource, start, start + object.length());
        Type type = types.isEmpty() ? null : resolveType(resource, types.get(0));
        ContextDef def = type != null ? type.getContextDef() : null;
        if (def == null)
            return result;
        Set<String> seen = new HashSet<>();
        for (Property property : def.allProperties())
        {
            String name = property.getNameRu() != null && !property.getNameRu().isEmpty() ? property.getNameRu()
                : property.getName();
            if (name != null && seen.add(lower(name)))
                result.add(new Local(name, typeNames(property.getTypes()), property.isWritable()));
        }
        return result;
    }

    /** {@code ПеречислимыеСвойстваОбъектовМетаданных}: перечисления {@code Метаданные.СвойстваОбъектов}. */
    private static Set<String> objectPropertyEnums(XtextResource resource)
    {
        Set<String> result = new HashSet<>();
        Type configuration = platformType(resource, "ОбъектМетаданныхКонфигурация"); //$NON-NLS-1$
        if (configuration != null)
        {
            for (TypeItem item : propertyTypes(resource, List.of(configuration), "СвойстваОбъектов")) //$NON-NLS-1$
            {
                Type type = resolveType(resource, item);
                ContextDef def = type != null ? type.getContextDef() : null;
                if (def == null)
                    continue;
                for (Property property : def.allProperties())
                {
                    if (property.getNameRu() != null)
                        result.add(lower(property.getNameRu()));
                    if (property.getName() != null)
                        result.add(lower(property.getName()));
                }
            }
        }
        return result;
    }

    /** Платформенный тип по имени (версия платформы проекта); {@code null} — нет. */
    private static Type platformType(XtextResource resource, String name)
    {
        if (name == null || name.isEmpty())
            return null;
        try
        {
            IRuntimeVersionSupport versions = resource.getResourceServiceProvider() != null
                ? resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class) : null;
            Version version = versions != null && !resource.getContents().isEmpty()
                ? versions.getRuntimeVersionOrDefault(resource.getContents().get(0), Version.LATEST) : Version.LATEST;
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            var description = provider != null ? provider.getEObjectDescription(name) : null;
            EObject object = description != null ? description.getEObjectOrProxy() : null;
            if (object != null && object.eIsProxy())
                object = ForeignModuleModel.resolveForHint(object, resource);
            return object instanceof Type type && !type.eIsProxy() ? type : null;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------
    // Контекст статистики, «внутри выражения», частота членов
    // ------------------------------------------------------------------------------------------

    /** {@code ТипКонтекстаСтатистики}: без родителя — {@value #GLOBAL_CONTEXT}, иначе тип родителя. */
    private static String statisticsContext(XtextResource resource, Context context, List<TypeItem> parentTypes,
        boolean detailed)
    {
        if (context.parent().isEmpty())
            return GLOBAL_CONTEXT;
        // У Метаданные EDT не всегда вычисляет тип незавершённого выражения.
        // Путь сохраняет коллекцию и конкретный объект, а корень общий для проектов.
        String[] path = context.parent().split("\\."); //$NON-NLS-1$
        if (path[0].equalsIgnoreCase("Метаданные") || path[0].equalsIgnoreCase("Metadata")) //$NON-NLS-1$ //$NON-NLS-2$
        {
            path[0] = "Метаданные"; //$NON-NLS-1$
            if (path.length > 1)
            {
                String collection = MdTypeMapping.folderToGroupPlural(path[1]);
                if (collection != null)
                    path[1] = collection;
            }
            return String.join(".", path); //$NON-NLS-1$
        }
        Expression parent = findExpression(resource, context.start(), context.anchor() - 1);
        String itemType = formItemStatisticsContext(parent);
        if (itemType != null)
            return itemType;
        // У обычного значения (в том числе в реквизите формы) состав штатных членов общий.
        for (String name : typeNames(parentTypes))
        {
            if (UNDEFINED.equalsIgnoreCase(name))
                continue;
            PlatformChoiceMembers members = platformChoiceMembers(name);
            if (members != null && members.dynamicProperties() && !members.formCollection())
                return name;
        }
        String form = formStatisticsContext(resource, parent, context.anchor() - 1, detailed);
        if (form != null)
            return form;
        List<String> names = typeNames(parentTypes);
        if (names.isEmpty())
            return null;
        String name = names.get(0);
        // Конкретный тип с метаданными — полностью, иначе до пробела
        return name.indexOf('.') >= 0 || name.indexOf('[') >= 0 ? name : firstFragment(name, ' ');
    }

    /**
     * ИР {@code ТипКонтекстаСтатистики} при {@code ТипЯзыка = "ИмяТипа"} в «Тип("…")»: родитель
     * ({@code мРодительскийКонтекст}), без него — {@value #TYPE_NAME_CONTEXT}.
     */
    private static String literalStatisticsContext(String prefix)
    {
        String parent = prefix.endsWith(".") ? prefix.substring(0, prefix.length() - 1) : prefix; //$NON-NLS-1$
        return parent.isEmpty() ? TYPE_NAME_CONTEXT : parent;
    }

    /**
     * ИР {@code ЛиИмяТипаВнутриКомментария}: строка до слова делится по «//» ровно на две части — код и пустой
     * комментарий за ним либо комментарий без кода с одним «-» (строка параметра в описании).
     */
    private static boolean isTypeNameInComment(Context context)
    {
        try
        {
            IDocument document = context.document();
            int lineStart = document.getLineOffset(document.getLineOfOffset(context.start()));
            String[] fragments = document.get(lineStart, context.start() - lineStart).split("//", -1); //$NON-NLS-1$
            if (fragments.length != 2)
                return false;
            if (!fragments[0].isBlank() && fragments[1].isBlank())
                return true;
            return fragments[0].isBlank() && fragments[1].indexOf('-') >= 0
                && fragments[1].indexOf('-') == fragments[1].lastIndexOf('-');
        }
        catch (BadLocationException e)
        {
            return false;
        }
    }

    /** DerivedProperty элемента хранит ссылку на FormVisualEntity — это связь модели EDT, не имя в тексте. */
    private static String formItemStatisticsContext(Expression expression)
    {
        if (!(expression instanceof FeatureAccess access))
            return null;
        for (FeatureEntry entry : featureEntries(access))
        {
            if (!(entry.getFeature() instanceof DerivedProperty property)
                || !(property.getSource() instanceof FormVisualEntity item) || item.eIsProxy())
                continue;
            List<Type> types = PropertySheetPlatformPropertyResolver.formItemPlatformTypes(item);
            if (types.isEmpty())
                continue;
            String name = typeName(types.get(types.size() - 1));
            if (name.isEmpty())
                continue;
            Set<String> properties = new HashSet<>();
            Set<String> methods = new HashSet<>();
            for (Type type : types)
            {
                PlatformChoiceMembers members = platformChoiceMembers(typeName(type));
                if (members != null)
                {
                    properties.addAll(members.properties());
                    methods.addAll(members.methods());
                }
            }
            synchronized (BslExpectedTypePremiums.class)
            {
                // Расширение дополняет базовый тип: его ключ включает также базовые члены.
                PLATFORM_CHOICE_MEMBERS.put(lower(name), new PlatformChoiceMembers(Set.copyOf(properties),
                    Set.copyOf(methods), true, false));
            }
            return name;
        }
        return null;
    }

    /** Конкретная форма и путь свойств от неё, независимо от имени переменной формы. */
    private static String formStatisticsContext(XtextResource resource, Expression expression, int offset,
        boolean detailed)
    {
        if (expression == null)
            return null;
        Set<ContextDef> visited = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (TypeItem item : detailed ? expressionTypeItems(expression) : readyExpressionTypes(expression))
        {
            Type type = resolveType(resource, item);
            AbstractForm form = type != null ? statisticsForm(type.getContextDef(), visited) : null;
            String key = formStatisticsKey(form);
            if (key != null)
                return key;
        }
        if (expression instanceof DynamicFeatureAccess access)
        {
            String source = formStatisticsContext(resource, access.getSource(), offset, detailed);
            if (source == null)
                return null;
            for (FeatureEntry entry : access.getFeatureEntries())
                if (entry.getFeature() instanceof Property property && !property.eIsProxy())
                    return source + '.' + statisticsPropertyName(property);
        }
        else if (expression instanceof StaticFeatureAccess access)
        {
            Module module = resource.getContents().isEmpty() ? null
                : resource.getContents().get(0) instanceof Module found ? found : null;
            if (module != null && module.getOwner() instanceof AbstractForm form && !form.eIsProxy()
                && form.getFormContext() != null)
            {
                for (FeatureEntry entry : access.getFeatureEntries())
                    if (entry.getFeature() instanceof Property property
                        && form.getFormContext().allProperties().contains(property))
                    {
                        String key = formStatisticsKey(form);
                        if (key != null)
                            return key + '.' + statisticsPropertyName(property);
                    }
            }
        }
        return null;
    }

    private static String statisticsPropertyName(Property property)
    {
        return property.getNameRu() != null && !property.getNameRu().isEmpty()
            ? property.getNameRu() : property.getName();
    }

    private static AbstractForm statisticsForm(ContextDef context, Set<ContextDef> visited)
    {
        if (context == null || context.eIsProxy() || !visited.add(context))
            return null;
        if (context.eContainer() instanceof AbstractForm form)
            return form;
        for (ContextDef ref : context.getRefContextDefs())
        {
            AbstractForm form = statisticsForm(ref, visited);
            if (form != null)
                return form;
        }
        return null;
    }

    private static String formStatisticsKey(AbstractForm form)
    {
        BasicForm md = form != null && !form.eIsProxy() ? form.getMdForm() : null;
        if (md == null || md.eIsProxy() || md.getName() == null)
            return null;
        if (md.eContainer() instanceof MdObject owner && !"Configuration".equals(owner.eClass().getName())) //$NON-NLS-1$
            return "Форма." + MdTypeMapping.anyToRu(owner.eClass().getName()) + '.' + owner.getName() //$NON-NLS-1$
                + ".Форма." + md.getName(); //$NON-NLS-1$
        return "Форма.ОбщаяФорма." + md.getName(); //$NON-NLS-1$
    }

    private static ParamHintHtmlModifier.CallSiteInfo contextCallSite(XtextResource resource, Context context)
    {
        ParamHintHtmlModifier.CallSiteInfo site = ParamHintHtmlModifier.findCallSiteAt(resource, context.start());
        return site != null && site.contains(context.start()) ? site : null;
    }

    /** {@code ЛиВнутриВыражения} для встроенного языка. */
    private static boolean insideExpression(Context context, ParamHintHtmlModifier.CallSiteInfo site)
    {
        String preceding = context.preceding();
        String line = preceding.substring(preceding.lastIndexOf('\n') + 1);
        int comment = line.indexOf("//"); //$NON-NLS-1$
        if (comment >= 0)
            return false;
        String trimmed = stripEnd(line);
        if (trimmed.trim().startsWith("#")) //$NON-NLS-1$
            return false;
        char previous = trimmed.isEmpty() ? 0 : trimmed.charAt(trimmed.length() - 1);
        return previous == '(' || previous == ',' || previous == '+' || previous == '-' || previous == '='
            || site != null
            || !trimmed.trim().isEmpty()
            || endsWithWord(trimmed, "Если") || endsWithWord(trimmed, "Пока"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Частота {@code Родитель.Член} в тексте метода ({@code ЗаполнитьТаблицуСловИзТекста} с родительским
     * контекстом), без комментариев и строк. Текущее вхождение вычитается только для слова из текста.
     */
    private static Map<String, Integer> memberFrequencies(XtextResource resource, Context context,
        ICompletionProposal[] list, Map<String, String> names)
    {
        Map<String, Integer> result = new HashMap<>();
        com._1c.g5.v8.dt.bsl.model.Method method = methodAt(resource, context.start());
        ICompositeNode node = method != null ? NodeModelUtils.findActualNodeFor(method) : null;
        if (node == null)
            return result;
        String text;
        try
        {
            text = context.document().get(node.getOffset(), node.getLength());
        }
        catch (Exception e)
        {
            return result;
        }
        String clean = withoutCommentsAndStrings(text);
        Matcher matcher = Pattern.compile("(?<![\\p{L}\\p{N}_.])" + Pattern.quote(context.parent()) //$NON-NLS-1$
            + "\\.([\\p{L}_][\\p{L}\\p{N}_]*)(\\s*\\()?", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(clean); //$NON-NLS-1$
        while (matcher.find())
        {
            String key = (matcher.group(2) != null ? "m:" : "p:") + lower(matcher.group(1)); //$NON-NLS-1$ //$NON-NLS-2$
            result.merge(key, 1, Integer::sum);
            names.putIfAbsent(key, matcher.group(1));
        }
        // ИР вычитает текущее вхождение только у строк с определением «Статистический».
        try
        {
            IDocument document = context.document();
            int end = context.anchor();
            while (end < document.getLength() && SmartContentAssistProcessor.isFilterChar(document.getChar(end)))
                end++;
            if (end > context.anchor())
            {
                int next = end;
                while (next < document.getLength() && Character.isWhitespace(document.getChar(next)))
                    next++;
                boolean currentIsMethod = next < document.getLength() && document.getChar(next) == '(';
                String name = document.get(context.anchor(), end - context.anchor());
                String key = (currentIsMethod ? "m:" : "p:") + lower(name); //$NON-NLS-1$ //$NON-NLS-2$
                if (result.containsKey(key) && Arrays.stream(list).noneMatch(proposal ->
                    !(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal)
                        && name.equalsIgnoreCase(SmartContentAssistProcessor.filterMatchName(proposal))
                        && currentIsMethod == IrBslExpressionHtmlSupport.KIND_METHOD.equals(
                            BslCompletionSideHintResolver.resolveElementKind(proposal))))
                {
                    result.computeIfPresent(key,
                        (k, count) -> count.intValue() > 1 ? Integer.valueOf(count.intValue() - 1) : null);
                }
            }
        }
        catch (Exception ignored)
        {
            // частота без поправки
        }
        names.keySet().retainAll(result.keySet());
        return result;
    }

    /** Комментарии, строковые литералы и {@code Новый Имя} заменяются пробелами (длина сохраняется). */
    static String withoutCommentsAndStrings(String text)
    {
        StringBuilder result = new StringBuilder(text);
        int i = 0;
        while (i < text.length())
        {
            char c = text.charAt(i);
            if (c == '/' && i + 1 < text.length() && text.charAt(i + 1) == '/')
            {
                while (i < text.length() && text.charAt(i) != '\n')
                    result.setCharAt(i++, ' ');
            }
            else if (c == '"')
            {
                result.setCharAt(i++, ' ');
                while (i < text.length())
                {
                    char s = text.charAt(i);
                    result.setCharAt(i, s == '\n' ? '\n' : ' ');
                    i++;
                    if (s == '"')
                    {
                        if (i < text.length() && text.charAt(i) == '"')
                        {
                            result.setCharAt(i++, ' ');
                            continue;
                        }
                        break;
                    }
                }
            }
            else
                i++;
        }
        Matcher creator = Pattern.compile("(?iu)(?:Новый|New)\\s+[\\p{L}_][\\p{L}\\p{N}_]*").matcher(result); //$NON-NLS-1$
        while (creator.find())
        {
            for (int k = creator.start(); k < creator.end(); k++)
                result.setCharAt(k, ' ');
        }
        return result.toString();
    }

    // ------------------------------------------------------------------------------------------
    // ПрименитьОжидаемыйТипВТаблицеСлов, частота, статистика выбора
    // ------------------------------------------------------------------------------------------

    /** @param added новые слова места ({@link AddedWords}) по ключу — заполняется */
    private static Premiums premiums(Context context, Scene scene, IProject project, ICompletionProposal[] list,
        Map<String, List<String>> variableTypes, Map<String, BslAddedWordProposal> added)
    {
        return premiums(context, scene, project, list, variableTypes, added, true);
    }

    private static Premiums premiums(Context context, Scene scene, IProject project, ICompletionProposal[] list,
        Map<String, List<String>> variableTypes, Map<String, BslAddedWordProposal> added, boolean detailed)
    {
        Premiums result = Premiums.empty();
        Matcher literal = TYPE_LITERAL.matcher(context.preceding());
        if (literal.find())
        {
            // ИР: ПрименитьОжидаемыйТипВТаблицеСлов, ТипЯзыка="ИмяТипа":
            // ИменаВложенныхТипов, отрезание «(…» и стандартная премия 3.
            String prefix = literal.group(2);
            Set<String> expected = new HashSet<>();
            for (String name : scene.literalTypes())
            {
                String type = firstFragment(name, '(');
                if (startsWithIgnoreCase(type, prefix))
                    expected.add(lower(firstFragment(type.substring(prefix.length()), '.')));
            }
            for (ICompletionProposal proposal : list)
            {
                String key = lower(SmartContentAssistProcessor.filterMatchName(proposal));
                if (expected.contains(key))
                {
                    result.values().put(key, Integer.valueOf(3));
                    result.autoOpen().add(key);
                }
            }
            // ИР: ТипЯзыка = "ИмяТипа" — статистика родителя или «<ИмяТипа>», с автооткрытием
            Map<String, Word> literalWords = words(list, variableTypes, scene.predefinedTypes(), scene.statisticsContext());
            weightPremiums(result, literalWords, ChoiceStatistics.weights(project, scene.statisticsContext(),
                MODULE_LANGUAGE), literalWords.size(), true);
            return result;
        }
        // Типы строк списка уже есть в предложениях: это не чтение модели и нужно до первого показа.
        Map<String, Word> words = words(list, variableTypes, scene.predefinedTypes(), scene.statisticsContext());
        // После «Перейти » автооткрытие даёт только наличие меток: обычные слова места
        // (статистика, даже ключевые слова) не должны открывать список без меток.
        if (SmartContentAssistProcessor.isGotoLabelPosition(context.document(), context.caret()))
        {
            // Наличие меток берём из модели, а не из переданного списка: премия
            // вычисляется и до того, как в список добавлены предложения меток.
            boolean hasLabels = detailed && SmartContentAssistProcessor.hasMethodLabels(
                context.document(), context.caret());
            for (ICompletionProposal proposal : list)
            {
                ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
                if (!(raw instanceof BslAddedWordProposal))
                    continue;
                String key = lower(SmartContentAssistProcessor.filterMatchName(raw));
                if (!key.startsWith("~")) //$NON-NLS-1$
                    continue;
                result.values().put(key, Integer.valueOf(10));
            }
            if (hasLabels)
                result.autoOpen().add(GOTO_LABEL_AUTO_OPEN_KEY);
            return result;
        }
        // ИР: ЗаполнитьЛокальныеСвойстваИМетодыПоТексту → ЗаполнитьТаблицуСловИзТекста.
        // Частота уже собрана по всему методу, без строк, комментариев и текущего вхождения слова из текста.
        for (Map.Entry<String, String> member : scene.memberNames().entrySet())
        {
            String key = member.getKey().substring(2);
            boolean column = scene.rowColumns().contains(member.getKey());
            if (words.containsKey(key) && (!column || Arrays.stream(list).anyMatch(proposal ->
                !(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal)
                    && key.equals(lower(SmartContentAssistProcessor.filterMatchName(proposal))))))
                continue;
            boolean method = member.getKey().startsWith("m:"); //$NON-NLS-1$
            List<String> types = scene.memberTypes().getOrDefault(member.getKey(), List.of());
            words.put(key, new Word(key, member.getValue(), types, method, false));
            added.put(key, column ? BslAddedWordProposal.rowColumn(member.getValue(), types)
                : BslAddedWordProposal.ghostMember(member.getValue(), method, types));
        }
        AddedWords adder = scene.facts() != null ? new AddedWords(result, words, added, context, scene, list)
            : null;
        if (adder != null && context.loopCollection() != null)
        {
            adder.loopIteratorNames();
            return result;
        }
        // ИР: ИмяТипа с конструктором. Контекст статистики тот же, что и при записи выбора.
        if (TYPE_NAME_CONTEXT.equals(scene.statisticsContext())
            && endsWithWord(stripEnd(context.preceding()), "Новый")) //$NON-NLS-1$
        {
            if (adder != null)
                adder.queryTemplate();
            // ИР: контекст не локальный — только «<ИмяТипа>», без «Глобальный»
            Map<String, Integer> weights = ChoiceStatistics.weights(project, scene.statisticsContext(), MODULE_LANGUAGE);
            weightPremiums(result, words, weights, words.size(), true);
            return result;
        }
        if (adder != null)
        {
            adder.surroundingConstructions();
            adder.commonModuleGroups();
            // Применяется редко, а по типу (возвращает Тип) поднимается высоко — штраф (решение пользователя)
            add(result, words, "изxmlтипа", -1, false); //$NON-NLS-1$
        }
        // Оператор «Новый» изначально выше равных по фильтру слов: без премии его место решал порядок
        // списка EDT, разный на разных путях расчёта, и слово тонуло среди «Новый…()» (решение пользователя)
        add(result, words, "новый", 1, false); //$NON-NLS-1$
        boolean byType = adder == null || adder.run();
        if (scene.expectation() != null && byType)
            typePremiums(result, context, scene.expectation(), words, adder, MODULE_LANGUAGE);
        if (!context.parent().isEmpty())
            weightPremiums(result, words, scene.frequencies(), words.size(), true);
        if (scene.statisticsContext() != null)
        {
            if (detailed)
                ChoiceStatistics.migrateFormContext(project, scene.legacyStatisticsContext(), scene.statisticsContext());
            if (!GLOBAL_CONTEXT.equals(scene.statisticsContext()))
            {
                Map<String, Integer> weights = ChoiceStatistics.weights(project, scene.statisticsContext(), MODULE_LANGUAGE);
                Map<String, Map<String, Integer>> sharedWeights = new HashMap<>();
                for (ICompletionProposal proposal : list)
                {
                    String sharedContext = statisticsContextForChoice(scene.statisticsContext(), proposal);
                    if (sharedContext.equals(scene.statisticsContext()))
                        continue;
                    Map<String, Integer> shared = sharedWeights.computeIfAbsent(sharedContext, key -> {
                        if (detailed)
                            ChoiceStatistics.migrateFormContext(project, scene.statisticsContext(), key);
                        return ChoiceStatistics.weights(project, key, MODULE_LANGUAGE);
                    });
                    String word = lower(SmartContentAssistProcessor.filterMatchName(proposal));
                    for (String prefix : List.of("m:", "p:")) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        weights.remove(prefix + word);
                        Integer count = shared.get(prefix + word);
                        if (count != null)
                            weights.put(prefix + word, count);
                    }
                }
                weightPremiums(result, words, weights, words.size(), !context.parent().isEmpty());
            }
            if (context.parent().isEmpty())
                weightPremiums(result, words, ChoiceStatistics.weights(project, GLOBAL_CONTEXT, MODULE_LANGUAGE),
                    words.size(), false);
        }
        return result;
    }

    /**
     * {@code ПоднятьРейтингиСловИзТаблицыВесов}: +1 словам, чья доля в сумме весов не меньше
     * {@code max(0.01, min(0.5, 4 / число слов))}. Ключи весов — {@code m:}/{@code p:} + имя.
     */
    private static void weightPremiums(Premiums result, Map<String, Word> words, Map<String, Integer> weights,
        int wordCount, boolean autoOpen)
    {
        if (weights.isEmpty())
            return;
        long total = 0;
        int absent = 0;
        for (Map.Entry<String, Integer> weight : weights.entrySet())
        {
            total += weight.getValue().intValue();
            if (!words.containsKey(weight.getKey().substring(2)))
                absent++;
        }
        if (total <= 0)
            return;
        // Слова, найденные в тексте, ИР добавляет в таблицу — они входят в общее число
        double share = Math.max(0.01, Math.min(0.5, 4.0 / Math.max(1, wordCount + absent)));
        for (Map.Entry<String, Integer> weight : weights.entrySet())
        {
            if (weight.getValue().intValue() / (double)total < share)
                continue;
            Word word = words.get(weight.getKey().substring(2));
            if (word != null && word.method() == weight.getKey().startsWith("m:")) //$NON-NLS-1$
                add(result, words, word.key(), 1, autoOpen);
        }
    }

    /**
     * Тип приёмника по его имени ({@code ИмяТипаИзИмениПеременнойЛкс}), когда тип не известен, а приёмник —
     * простое имя слева от {@code =}: {@code null} — подбор не нужен; пусто — не подобрался.
     */
    private static String typeFromReceiverName(Expectation expectation)
    {
        String lastWord = lastFragment(expectation.receiver());
        String expectedType = String.join(", ", expectation.types()); //$NON-NLS-1$
        if (!(expectedType.isEmpty() || UNDEFINED.equalsIgnoreCase(expectedType)
            || "Произвольный".equalsIgnoreCase(expectedType)) //$NON-NLS-1$
            || !"=".equals(expectation.token()) || !IDENTIFIER.matcher(lastWord).matches() //$NON-NLS-1$
            || expectation.receiver().indexOf('(') >= 0)
            return null;
        String byName = TypeNameFromVariableName.resolve(lastWord, false, true, false, NAME_CATALOG);
        return byName != null ? byName : ""; //$NON-NLS-1$
    }

    /**
     * Боковая подсказка списка: первой строкой — ожидаемый тип и, если известно, имя формального параметра.
     * При словах ИР подсказку строит ИР.
     */
    static Object withReceiverType(Object info)
    {
        Snapshot snapshot = active;
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        if (snapshot == null || processor != null && processor.hasIrProposalsForCurrentContext())
            return info;
        String line = snapshot.scene().receiverLine();
        if (line == null)
            return info;
        // Меню у ссылок на типы — как у типов EDT в подсказке при наведении
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
        BslXtextEditor editor = reloader != null ? reloader.getBslEditor() : null;
        if (editor != null)
            line = MetadataTypeMenu.decorate(line, editor.getInternalSourceViewer(), editor);
        // У строки нет описания EDT — документ боковой панели собирается так же, как для описания ИР
        if (info == null)
            return IrBslHoverHtml.mergeHtml("", line); //$NON-NLS-1$
        boolean browserInput = IrBslHoverHtml.isBslBrowserInput(info);
        String html = browserInput ? IrBslHoverHtml.readDisplayHtml(info) : info instanceof String text ? text : null;
        if (html == null)
            return info;
        if (!browserInput && !IrBslHoverHtml.isFullHtmlDocument(html))
            return html.contains(RECEIVER_TYPE_CLASS) ? info : IrBslHoverHtml.mergeHtml("", line + html); //$NON-NLS-1$
        String result = prependReceiverType(html, line);
        if (result.equals(html))
            return info;
        return browserInput ? IrBslHoverHtml.withHtml(info, result) : result;
    }

    private static final Map<Object, HoverReceiver> HOVER_RECEIVERS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Set<URI>> HOVER_RECEIVER_TARGETS = new ThreadLocal<>();

    private static void rememberHoverReceiverTarget(URI uri, URI context)
    {
        Set<URI> targets = HOVER_RECEIVER_TARGETS.get();
        if (targets == null || uri == null)
            return;
        if (uri.isRelative() && context != null)
            uri = uri.resolve(context);
        if (ForeignModuleModel.isBslResource(uri))
            targets.add(uri.trimFragment());
    }

    private static final class HoverReceiver
    {
        final WeakReference<ITextViewer> viewer;
        final WeakReference<BslXtextEditor> editor;
        final WeakReference<IXtextDocument> document;
        final Set<URI> targets = ConcurrentHashMap.newKeySet();
        final long stamp;
        final Object index;
        final int wordEnd;
        volatile String line;

        HoverReceiver(Object input, ITextViewer viewer, BslXtextEditor editor, IXtextDocument document, int wordEnd)
        {
            this.viewer = new WeakReference<>(viewer);
            this.editor = new WeakReference<>(editor);
            this.document = new WeakReference<>(document);
            this.wordEnd = wordEnd;
            stamp = ((IDocumentExtension4)document).getModificationStamp();
            index = Global.invoke(input, "getIndex"); //$NON-NLS-1$
        }

        boolean isCurrent(Object input, IXtextDocument currentDocument)
        {
            return currentDocument != null && HOVER_RECEIVERS.get(input) == this
                && ((IDocumentExtension4)currentDocument).getModificationStamp() == stamp
                && Objects.equals(index, Global.invoke(input, "getIndex")); //$NON-NLS-1$
        }

        synchronized boolean read(Object input)
        {
            IXtextDocument currentDocument = document.get();
            ITextViewer currentViewer = viewer.get();
            BslXtextEditor currentEditor = editor.get();
            if (!isCurrent(input, currentDocument) || currentViewer == null || currentEditor == null
                || currentViewer.getDocument() != currentDocument)
                return false;
            String next = receiverTypeLineAt(currentDocument, wordEnd, targets);
            if (next == null)
                return false;
            next = MetadataTypeMenu.decorate(next, currentViewer, currentEditor);
            if (!isCurrent(input, currentDocument) || Objects.equals(next, line))
                return false;
            line = next;
            return true;
        }

        void refresh(Object input)
        {
            Job job = Job.create("Комфорт: приемник выражения", monitor -> { //$NON-NLS-1$
                boolean changed = !monitor.isCanceled() && read(input);
                Display display = Display.getDefault();
                if (changed && display != null && !display.isDisposed())
                    display.asyncExec(() -> {
                        if (isCurrent(input, document.get()))
                            IrBslHoverHtml.refreshExpressionDetails(input);
                    });
                return Status.OK_STATUS;
            });
            job.setSystem(true);
            job.schedule();
        }
    }

    static void requestHoverReceiverType(Object input, ITextViewer viewer, BslXtextEditor editor, int wordEnd)
    {
        if (!IrBslHoverHtml.isBslBrowserInput(input) || !(viewer.getDocument() instanceof IXtextDocument document)
            || !(document instanceof IDocumentExtension4))
            return;
        HoverReceiver receiver = new HoverReceiver(input, viewer, editor, document, wordEnd);
        HOVER_RECEIVERS.put(input, receiver);
        if (Display.getCurrent() == null)
            receiver.read(input);
        else
            receiver.refresh(input);
    }

    static void hoverReceiverTargetReady(URI uri)
    {
        Map<Object, HoverReceiver> receivers;
        synchronized (HOVER_RECEIVERS)
        {
            receivers = new LinkedHashMap<>(HOVER_RECEIVERS);
        }
        URI target = uri.trimFragment();
        for (var entry : receivers.entrySet())
        {
            HoverReceiver receiver = entry.getValue();
            if (receiver.targets.contains(target) && receiver.isCurrent(entry.getKey(), receiver.document.get()))
                receiver.refresh(entry.getKey());
        }
    }

    static String withHoverReceiverType(Object input, String html)
    {
        HoverReceiver receiver = HOVER_RECEIVERS.get(input);
        if (receiver == null || receiver.line == null || !receiver.isCurrent(input, receiver.document.get()))
            return html;
        String base = html != null ? html : IrBslHoverHtml.readHtml(input);
        return MetadataTypeMenu.style(prependReceiverType(base, receiver.line));
    }

    /** Ожидаемые типы для готового предложения замены свойства. Модель уже прочитана вызывающим кодом. */
    static String expectedTypeForReplacement(XtextResource resource, IDocument document, int wordEnd)
        throws Exception
    {
        Expectation expected = readyWordExpectation(resource, document, wordEnd);
        if (expected == null)
            return null;
        List<TypeItem> items = expected.typeItems().stream()
            .filter(type -> !"Arbitrary".equals(McoreUtil.getTypeName(type))).toList(); //$NON-NLS-1$
        String type = MdTypeMapping.diagnosticTypeName(items);
        return type != null ? type : MdTypeMapping.diagnosticTypeName(expected.types().stream()
            .filter(name -> !Set.of("произвольный", "arbitrary", "?").contains(lower(name))).toList()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    static String propertyTypeForComment(XtextResource resource, IDocument document, int wordEnd,
        DynamicFeatureAccess property, boolean calculateAssignment) throws Exception
    {
        if (property.eContainer() instanceof SimpleStatement statement && statement.getLeft() == property)
        {
            Expression value = statement.getRight();
            if (value == null)
                return null;
            String type = firstCommentType(typeNames(readyExpressionTypes(value)));
            if (type == null)
                type = firstCommentType(typeNames(value.getTypes()));
            if (type != null || !calculateAssignment || resource.getResourceServiceProvider() == null)
                return type;
            var computer = resource.getResourceServiceProvider().get(TypesComputer.class);
            return computer == null ? null : firstCommentType(typeNames(
                computer.computeTypes(value, BslLiteralValues.memberValidationEnvironments(value))));
        }
        Expectation expected = readyWordExpectation(resource, document, wordEnd);
        return expected == null ? null : firstCommentType(expected.types());
    }

    private static String firstCommentType(List<String> types)
    {
        for (String type : types)
            if (type != null && !type.isBlank()
                && !Set.of("неопределено", "undefined", "произвольный", "arbitrary", "?").contains(lower(type)))
                return MdTypeMapping.translateDottedToRu(type);
        return null;
    }

    private static Expectation readyWordExpectation(XtextResource resource, IDocument document, int wordEnd)
        throws Exception
    {
        Context context = contextAt(document, wordEnd, ""); //$NON-NLS-1$
        var previousResource = READ_RESOURCE.get();
        var previousReadyOnly = READY_TYPES_ONLY.get();
        READ_RESOURCE.set(resource);
        READY_TYPES_ONLY.set(Boolean.TRUE);
        try
        {
            return expectation(resource, context, contextCallSite(resource, context), new ICompletionProposal[0]);
        }
        finally
        {
            if (previousReadyOnly == null)
                READY_TYPES_ONLY.remove();
            else
                READY_TYPES_ONLY.set(previousReadyOnly);
            if (previousResource == null)
                READ_RESOURCE.remove();
            else
                READ_RESOURCE.set(previousResource);
        }
    }

    /**
     * Та же строка для подсказки при наведении: место — слово, кончающееся в {@code wordEnd}, как будто его
     * набирают. Читает модель — только вне UI-потока (подсказка считается в фоне); иначе {@code null}.
     */
    private static String receiverTypeLineAt(IDocument document, int wordEnd, Set<URI> targets)
    {
        try
        {
            if (!(document instanceof IXtextDocument xtextDocument) || wordEnd < 0 || Display.getCurrent() != null
                || SmartContentAssistProcessor.isCommentAssistContext(document, wordEnd))
                return null;
            Context context = contextAt(document, wordEnd);
            if (context == null)
                return null;
            // Описание только читает типы: readOnlyForContentAssist заново запускает проверку (issue 985).
            return ContentAssistSessionReloader.readOnlyPeekAst(xtextDocument, resource ->
            {
                if (resource == null)
                    return null;
                ParamHintHtmlModifier.CallSiteInfo site = contextCallSite(resource, context);
                READ_RESOURCE.set(resource);
                READY_TYPES_ONLY.set(Boolean.TRUE);
                HOVER_RECEIVER_TARGETS.set(targets);
                try
                {
                    Expectation expected = expectation(resource, context, site, new ICompletionProposal[0]);
                    return receiverTypeLine(expected, receiverTypeItems(expected, resource), resource, context);
                }
                finally
                {
                    READY_TYPES_ONLY.remove();
                    READ_RESOURCE.remove();
                    HOVER_RECEIVER_TARGETS.remove();
                }
            });
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * Строка {@code Приемник: ИмяПараметра <ИмяТипа>} или {@code Приемник: <ИмяТипа>}.
     * Если тип неизвестен, выводит известное имя параметра. Типы — ссылками EDT ({@link #edtTypesHtml}).
     * Только под чтением модели {@code resource}.
     */
    private static String receiverTypeLine(Expectation expectation, List<TypeItem> items, XtextResource resource,
        Context context)
    {
        if (expectation == null)
            return null;
        List<String> types = receiverTypes(expectation);
        String name = expectation.formalParameterName();
        if (types.isEmpty() && name.isBlank())
            return null;
        String typesHtml = ""; //$NON-NLS-1$
        if (!types.isEmpty())
        {
            typesHtml = items.isEmpty() ? edtTypesHtml(resource, types)
                : typeItemsHtml(resource, items, items != expectation.typeItems());
            if (typesHtml == null)
                typesHtml = escapeHtml("<" + String.join(" | ", types) + ">"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
        String parameter = name.isBlank() ? "" : ParamHintHtmlModifier.linkToParameterHint(escapeHtml(name), //$NON-NLS-1$
            context.document(), context.start());
        String separator = parameter.isEmpty() || typesHtml.isEmpty() ? "" : " "; //$NON-NLS-1$ //$NON-NLS-2$
        return "<div class=\"" + RECEIVER_TYPE_CLASS + "\"><b>Приемник</b>: " + parameter //$NON-NLS-1$ //$NON-NLS-2$
            + separator + typesHtml + "</div>"; //$NON-NLS-1$
    }

    /** Для параметра запроса коллекции дополняют список отдельных значений. */
    private static List<TypeItem> receiverTypeItems(Expectation expectation, XtextResource resource)
    {
        if (expectation == null)
            return List.of();
        List<TypeItem> items = expectation.typeItems();
        if (!("УстановитьПараметр".equalsIgnoreCase(expectation.callMethod()) //$NON-NLS-1$
            || "SetParameter".equalsIgnoreCase(expectation.callMethod())) //$NON-NLS-1$
            || items.stream().noneMatch(item -> queryParameterTypeGroup(item) != 0))
            return items;
        int[] order = TypeDescriptionPresentationHook.displayOrder(items, BslNodeLookup.rootAst(resource));
        List<TypeItem> sorted = new ArrayList<>(items.size());
        if (order == null)
            sorted.addAll(items);
        else
            for (int index : order)
                sorted.add(items.get(index));
        sorted.sort(Comparator.comparingInt(BslExpectedTypePremiums::queryParameterTypeGroup));
        return sorted;
    }

    private static int queryParameterTypeGroup(TypeItem item)
    {
        String name = McoreUtil.getTypeName(item);
        if ("Array".equals(name)) //$NON-NLS-1$
            return 1;
        if ("ValueList".equals(name)) //$NON-NLS-1$
            return 2;
        return 0;
    }

    /** Общий набор ожидаемых типов для HTML и подписи окна. */
    private static List<String> receiverTypes(Expectation expectation)
    {
        if (expectation == null)
            return List.of();
        if (!expectation.types().isEmpty())
            return expectation.types();
        String byName = typeFromReceiverName(expectation);
        return byName != null && !byName.isEmpty() ? List.of(byName) : List.of();
    }

    /**
     * Типы ссылками на их страницы — тем же путём, что EDT строит строку типов своих подсказок:
     * {@code BslDocumentationProvider.getReferenceByTypeName} → {@code PageUtil.generatePrefixTypesString}.
     * {@code null} — EDT ссылок не дала.
     */
    private static String edtTypesHtml(XtextResource resource, List<String> typeNames)
    {
        try
        {
            var services = resource.getResourceServiceProvider();
            Class<?> providerClass = Class.forName(
                "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"); //$NON-NLS-1$
            Object provider = services != null ? services.get(providerClass) : null;
            if (provider == null)
                return null;
            IRuntimeVersionSupport versions = services.get(IRuntimeVersionSupport.class);
            Version version = versions != null && !resource.getContents().isEmpty()
                ? versions.getRuntimeVersionOrDefault(resource.getContents().get(0), Version.LATEST) : Version.LATEST;
            java.lang.reflect.Method byName = providerClass.getMethod("getReferenceByTypeName", String.class, //$NON-NLS-1$
                org.eclipse.emf.ecore.resource.Resource.class, boolean.class, Version.class, boolean.class);
            List<Object> references = new ArrayList<>();
            for (String name : typeNames)
            {
                // Имена типов — русские, как у EDT при русском языке элементов
                Object reference = byName.invoke(provider, name, resource, Boolean.TRUE, version, Boolean.FALSE);
                if (reference != null)
                    references.add(reference);
            }
            if (references.size() != typeNames.size())
                return null;
            Class<?> pageUtil = Class.forName("com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PageUtil", true, //$NON-NLS-1$
                providerClass.getClassLoader());
            java.lang.reflect.Method prefix = pageUtil.getDeclaredMethod("generatePrefixTypesString", List.class); //$NON-NLS-1$
            prefix.setAccessible(true);
            return prefix.invoke(null, references) instanceof String html && !html.isBlank() ? html : null;
        }
        catch (Exception | LinkageError e)
        {
            return null;
        }
    }

    /** Типы ссылками EDT ({@link #edtTypesHtml}); без ссылок — текстом. {@code null} — типов нет. */
    static String typeItemsHtml(XtextResource resource, List<TypeItem> items)
    {
        return typeItemsHtml(resource, items, false);
    }

    private static String typeItemsHtml(XtextResource resource, List<TypeItem> items, boolean preserveOrder)
    {
        List<String> names = typeNames(items);
        if (names.isEmpty())
            return null;
        try
        {
            Object provider = BslSyntaxAssist.documentationProvider();
            var versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
            Version version = resource.getContents().isEmpty() ? Version.LATEST
                : versions.getRuntimeVersionOrDefault(resource.getContents().get(0), Version.LATEST);
            List<Object> references = new ArrayList<>();
            Set<String> seenNames = new HashSet<>();
            for (TypeItem item : items)
            {
                // Разные экземпляры одного типа (например, «Массив из Строка» из разных присваиваний) — одна ссылка
                String itemName = typeName(item);
                if (!itemName.isEmpty() && !seenNames.add(itemName.toLowerCase(Locale.ROOT)))
                    continue;
                TypeItem resolved = (TypeItem)ForeignModuleModel.resolveForHint(item, resource);
                Object reference = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                    resolved, resource, Boolean.TRUE, version, Boolean.FALSE);
                if (reference == null)
                    return escapeHtml(FunctionReturnTypes.typeSetText(items, preserveOrder));
                references.add(reference);
            }
            Class<?> pageUtil = Class.forName(
                "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PageUtil", true, //$NON-NLS-1$
                provider.getClass().getClassLoader());
            var render = pageUtil.getDeclaredMethod("generatePrefixTypesString", List.class); //$NON-NLS-1$
            render.setAccessible(true);
            return (String)render.invoke(null, references);
        }
        catch (Exception | LinkageError failure)
        {
            return escapeHtml(FunctionReturnTypes.typeSetText(items, preserveOrder));
        }
    }

    /** Строка {@code line} первой в теле подсказки; уже есть или {@code line == null} — как было. */
    static String prependReceiverType(String html, String line)
    {
        if (html == null || line == null || html.contains(RECEIVER_TYPE_CLASS))
            return html;
        int body = html.toLowerCase(Locale.ROOT).indexOf("<body"); //$NON-NLS-1$
        int bodyEnd = body >= 0 ? html.indexOf('>', body) : -1;
        return bodyEnd >= 0 ? html.substring(0, bodyEnd + 1) + line + html.substring(bodyEnd + 1) : line + html;
    }

    private static final String RECEIVER_TYPE_CLASS = "comfort-receiver-type"; //$NON-NLS-1$

    private static String escapeHtml(String text)
    {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
    }

    /** @param adder новые слова встроенного языка; {@code null} — слова не добавляются */
    private static void typePremiums(Premiums result, Context context, Expectation expectation,
        Map<String, Word> words, AddedWords adder, int language)
    {
        String parent = context.parent();
        boolean noParent = parent.isEmpty();
        String token = expectation.token();
        String receiver = expectation.receiver();
        String lastWord = lastFragment(receiver);
        String lastLower = lower(lastWord);
        boolean receiverIsMethod = receiver.indexOf('(') >= 0;
        boolean comparison = "=".equals(token) || "<>".equals(token); //$NON-NLS-1$ //$NON-NLS-2$
        boolean currentRowAssignment = comparison && "текущаястрока".equals(lastLower); //$NON-NLS-1$
        String byName = typeFromReceiverName(expectation);
        List<String> allTypes = byName == null ? new ArrayList<>(expectation.types())
            // чтобы нестрогий подбор сработал
            : new ArrayList<>(byName.isEmpty() ? List.of() : List.of(byName));
        List<String> matchingTypes = (byName == null ? expectation.matchingTypes() : allTypes).stream()
            .filter(type -> !"Произвольный".equalsIgnoreCase(type) && !"?".equals(type)).toList(); //$NON-NLS-1$ //$NON-NLS-2$
        allTypes.removeIf(type -> "Произвольный".equalsIgnoreCase(type) || "?".equals(type)); //$NON-NLS-1$ //$NON-NLS-2$
        List<String> trimmed = new ArrayList<>(allTypes);
        trimmed.removeIf(UNDEFINED::equalsIgnoreCase);
        // Нужно для конструктора ИсточникДоступныхНастроекКомпоновкиДанных
        for (String unlikely : new String[] { STRING, "Массив", "СписокЗначений" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            if (trimmed.size() > 1)
                trimmed.removeIf(unlikely::equalsIgnoreCase);
        }
        if (FILL_PROPERTY_VALUES.equalsIgnoreCase(expectation.callMethod()) && trimmed.size() > 1)
            trimmed.removeIf(STRUCTURE::equalsIgnoreCase);
        trimmed = new ArrayList<>(new LinkedHashSet<>(trimmed));
        boolean currentElement = expectation.systemProperty() != null
            && expectation.systemProperty().startsWith("текущийэлемент@"); //$NON-NLS-1$
        // Несколько типов — главного нет (кроме системного «ТекущийЭлемент»)
        String mainType = trimmed.size() == 1 || trimmed.size() > 1 && currentElement
            ? firstFragment(trimmed.get(0), '(') : ""; //$NON-NLS-1$
        String dbTable = mainType.replace("Ссылка.", "."); //$NON-NLS-1$ //$NON-NLS-2$

        if (currentRowAssignment)
            add(result, words, "получитьидентификатор", 1, false); //$NON-NLS-1$
        if (noParent)
        {
            // для Ф=Ф+1
            if ("=".equals(token) && !receiver.isEmpty() && !receiverIsMethod //$NON-NLS-1$
                && (NUMBER.equalsIgnoreCase(mainType) || STRING.equalsIgnoreCase(mainType)))
                add(result, words, lower(receiver), 1, false);
            if (comparison)
            {
                boolean raiseUndefined = !"Тип".equalsIgnoreCase(mainType) && "<>".equals(token) //$NON-NLS-1$ //$NON-NLS-2$
                    || currentRowAssignment;
                if (!raiseUndefined && IDENTIFIER.matcher(receiver).matches())
                {
                    Word known = words.get(lower(receiver));
                    raiseUndefined = known == null || known.method();
                }
                if (raiseUndefined)
                    add(result, words, lower(UNDEFINED), 2, false);
            }
        }
        // мСтрокаЛучшегоСлова сбрасывается — автооткрытие дают только премии ниже
        String collection = expectation.systemProperty() != null
            ? CURRENT_ITEM_COLLECTIONS.get(expectation.systemProperty()) : null;
        if (collection != null && (noParent || startsWithIgnoreCase(receiver, parent)))
        {
            List<String> fragments = new ArrayList<>(List.of(receiver.split("\\."))); //$NON-NLS-1$
            fragments.set(fragments.size() - 1, collection);
            int level = noParent ? 0 : 1 + countOf(parent, '.');
            if (level < fragments.size())
                add(result, words, lower(fragments.get(level)), 3, true);
            return;
        }
        // ИР: наличие имени в контексте ПеречислимыеСвойстваОбъектовМетаданных.
        Set<String> enumerations = adder != null ? adder.facts.objectPropertyEnums() : Set.of();
        boolean enumerableProperty = enumerations.contains(lower(dbTable));
        if (enumerableProperty && (!noParent || adder != null))
        {
            int level = countOf(parent, '.');
            if (noParent)
                adder.addTyped("Метаданные.СвойстваОбъектов." + dbTable, 3, true, false); //$NON-NLS-1$
            else if (level == 0)
                add(result, words, "свойстваобъектов", 3, true); //$NON-NLS-1$
            else if (level == 1)
                add(result, words, lower(dbTable), 3, true);
        }
        else
        {
            String rootType = lower(firstFragment(dbTable, '.'));
            String manager = ROOT_TYPE_MANAGERS.get(rootType);
            if (manager != null && dbTable.indexOf('.') > 0
                && (noParent || rootType.startsWith(lower(parent)) || lower(manager).startsWith(lower(parent))))
            {
                if (noParent)
                {
                    // ИР: корневой менеджер метаданных премируется только во встроенном языке.
                    if (language == MODULE_LANGUAGE)
                        add(result, words, lower(manager), 2, false);
                }
                else if (parent.indexOf('.') < 0)
                    add(result, words, lower(lastFragment(dbTable)), 3, true);
            }
        }
        if (noParent && containsIgnoreCase(allTypes, UNDEFINED))
            add(result, words, lower(UNDEFINED), allTypes.size() > 1 ? 3 : 1, allTypes.size() > 1);
        if (noParent && containsIgnoreCase(allTypes, BOOLEAN) && !receiverIsMethod)
        {
            Boolean booleanDefault = expectation.booleanDefault();
            // Явно обычно передают противоположное тому, что можно получить пропуском аргумента.
            boolean falsePreferred = booleanDefault != null ? booleanDefault.booleanValue()
                : lastLower.equals("видимость") || lastLower.equals("доступность") //$NON-NLS-1$ //$NON-NLS-2$
                    || lastLower.equals("стандартнаяобработка"); //$NON-NLS-1$
            add(result, words, "ложь", falsePreferred ? 5 : 3, true); //$NON-NLS-1$
            boolean truePreferred = booleanDefault != null ? !booleanDefault.booleanValue()
                : lastLower.equals("загрузка") || lastLower.equals("использование") //$NON-NLS-1$ //$NON-NLS-2$
                    || lastLower.equals("отказ"); //$NON-NLS-1$
            add(result, words, "истина", truePreferred ? 5 : 3, true); //$NON-NLS-1$
        }
        // По совпадению слова и типа
        String receiverParent = withoutLastFragment(receiver);
        boolean receiverIsSource = !IDENTIFIER.matcher(lastWord).matches()
            || FILL_PROPERTY_VALUES.equalsIgnoreCase(expectation.callMethod()) && expectation.parameterIndex() == 1
            || comparison && (receiverParent.equalsIgnoreCase(parent)
                || noParent && ("ЭтотОбъект".equalsIgnoreCase(receiverParent) //$NON-NLS-1$
                    || "ЭтаФорма".equalsIgnoreCase(receiverParent))); //$NON-NLS-1$
        if (!receiverIsSource)
        {
            Word named = words.get(lastLower);
            if (named != null && (mainType.isEmpty() || named.hasType(mainType)))
                add(result, words, named.key(), 4, true);
        }
        // Защита от пары Найти()-СтрНайти()
        if (!(receiverIsMethod && "найти".equals(lastLower) && noParent)) //$NON-NLS-1$
        {
            String except = receiverIsSource ? lastWord : ""; //$NON-NLS-1$
            boolean strict = false;
            int checked = 0;
            for (String type : matchingTypes)
            {
                String typeName = firstFragment(type, '(');
                List<Word> candidates = new ArrayList<>();
                if (UNDEFINED.equalsIgnoreCase(typeName))
                {
                    if (strict)
                        continue;
                    candidates.addAll(words.values());
                }
                else
                {
                    // Защита от пары Строка-Строка()-XMLСтрока()
                    boolean propertiesOnly = "строка".equals(lastLower) && noParent //$NON-NLS-1$
                        && STRING.equalsIgnoreCase(typeName);
                    for (Word word : words.values())
                    {
                        if (word.hasType(typeName) && !(propertiesOnly && word.method()))
                            candidates.add(word);
                    }
                    // Менеджер перечисления премируется и при наличии предложенных EDT значений этого типа.
                    List<Word> managers = new ArrayList<>();
                    if (language == MODULE_LANGUAGE && typeName.indexOf('.') < 0
                        && !ENUM_RETRY_EXCLUDED.contains(lower(typeName)))
                    {
                        for (Word word : words.values())
                        {
                            if (word.hasEnumManagerType(typeName))
                                managers.add(word);
                        }
                        markBestWord(result, words, managers, except, lastWord,
                            UNLIKE_FORBIDDEN_TYPES.contains(lower(typeName)), noParent);
                    }
                }
                markBestWord(result, words, candidates, except, lastWord,
                    UNLIKE_FORBIDDEN_TYPES.contains(lower(typeName)), noParent);
                strict = true;
                if (++checked == MAX_TYPES_TO_CHECK)
                    break;
            }
        }
        if (adder != null && !mainType.isEmpty() && !PRIMITIVE_TYPES.contains(lower(mainType)) && noParent
            && !FILL_PROPERTY_VALUES.equalsIgnoreCase(expectation.callMethod()))
            adder.typedValues(allTypes, mainType, dbTable);
        List<String> rankingTypes = matchingTypes.stream()
            .filter(type -> !BROAD_TYPES.contains(lower(type)))
            .filter(type -> !PRIMITIVE_TYPES.contains(lower(type)) || BOOLEAN.equalsIgnoreCase(type)).toList();
        if (!rankingTypes.isEmpty())
        {
            List<Word> pool = new ArrayList<>();
            for (Word word : words.values())
            {
                // Ограничиваем число совпадений, а не весь словарь модуля: иначе методы
                // подходящего типа теряли премию при любом списке длиннее 200 слов.
                if (rankingTypes.stream().anyMatch(type -> (!BOOLEAN.equalsIgnoreCase(type) || word.local())
                    && word.hasType(type))
                    && (!receiverIsSource || !word.key().equals(lastLower)))
                    pool.add(word);
            }
            if (pool.size() < MAX_WORDS_FOR_TYPE)
            {
                for (Word word : pool)
                    add(result, words, word.key(), 2, false);
            }
        }
    }

    /**
     * {@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов} для ключа по типу: лучшее слово среди
     * {@code candidates} получает +3 — первое подходящее либо, при имени приёмника, самое похожее на него.
     */
    private static void markBestWord(Premiums result, Map<String, Word> words, List<Word> candidates, String except,
        String fuzzyWord, boolean forbidUnlike, boolean noParent)
    {
        // Уже набранная премия (в том числе штраф редкого слова) — до выбора: при равной порядок списка
        List<Word> ordered = new ArrayList<>(candidates);
        ordered.sort(Comparator.comparingInt(
            (Word word) -> result.values().getOrDefault(word.key(), Integer.valueOf(0)).intValue()).reversed());
        Word best = bestWord(ordered, words.size(), except, fuzzyWord, forbidUnlike, noParent);
        if (best != null)
            add(result, words, best.key(), 3, true);
    }

    /**
     * Лучшее слово {@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов} среди {@code candidates} из набора
     * {@code setSize} слов; {@code null} — нет.
     */
    private static Word bestWord(List<Word> candidates, int setSize, String except, String fuzzyWord,
        boolean forbidUnlike, boolean noParent)
    {
        List<Word> found = new ArrayList<>(candidates);
        if (!found.isEmpty())
        {
            Word first = found.get(0);
            if (!except.isEmpty() && first.name().equalsIgnoreCase(except) && !first.method()
                && found.size() != setSize
                || first.method() && noParent && (first.name().equals("ПолучитьОбщуюФорму") //$NON-NLS-1$
                    || first.name().equals("Строка") || first.name().equals("Число") //$NON-NLS-1$ //$NON-NLS-2$
                    || first.name().equals("Дата"))) //$NON-NLS-1$
                found.remove(0);
        }
        if (found.isEmpty())
            return null;
        Word best = forbidUnlike ? null : found.get(0);
        if (!fuzzyWord.isEmpty() && (best == null || found.size() > 1) && found.size() < MAX_WORDS_FOR_TYPE)
        {
            Word fuzzy = fuzzyBest(found, except, fuzzyWord);
            if (fuzzy != null)
                best = fuzzy;
        }
        return best;
    }

    /** Нечёткая часть {@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов} (уровни непохожести ИР). */
    private static Word fuzzyBest(List<Word> found, String except, String fuzzyWord)
    {
        String fuzzyLower = lower(fuzzyWord);
        boolean longFuzzy = fuzzyWord.length() >= FUZZY_SMALL_LENGTH;
        List<String> names = new ArrayList<>(found.size());
        for (Word word : found)
        {
            // Если заменить на пустоту, то нечеткий поиск сдвинет индексы в результате
            names.add(!except.isEmpty() && word.name().equalsIgnoreCase(except) ? "цйъффчъэ" : word.key()); //$NON-NLS-1$
        }
        int maxLevel;
        if (found.size() > MAX_WORDS_FOR_TYPE * 0.7)
            maxLevel = 1;
        else if (found.size() > MAX_WORDS_FOR_TYPE * 0.4 || fuzzyWord.length() < 6)
            maxLevel = 2;
        else
            maxLevel = 3;
        for (int level = 1; level <= maxLevel; level++)
        {
            int bigDifference = 20 * (3 - level) + 30;
            int smallDifference = 20 * (3 - level) + 50;
            int minSmall = fuzzyWord.length() < FUZZY_SMALL_LENGTH ? smallDifference : bigDifference;
            int minBig = fuzzyWord.length() < FUZZY_SMALL_LENGTH ? bigDifference : smallDifference;
            List<Integer> indices = FuzzyStringSearch.stringSearch(fuzzyLower, names, FUZZY_SMALL_LENGTH, minSmall,
                minBig);
            for (Integer index : indices)
            {
                Word word = found.get(index.intValue());
                if (word.types().isEmpty() && !word.local())
                    continue;
                boolean shortWord = word.name().length() < FUZZY_SMALL_LENGTH;
                if (longFuzzy && !shortWord
                    // Защита от Дата-Ждать
                    || longFuzzy && shortWord && fuzzyWord.contains(left(word.name(), 3))
                    || !longFuzzy && !shortWord && word.name().contains(left(fuzzyWord, 3)))
                    return word;
            }
        }
        if (fuzzyWord.length() > 3)
        {
            // совпадение по началу слова, затем по концу
            for (int i = 0; i < names.size(); i++)
            {
                if (names.get(i).startsWith(fuzzyLower))
                    return usable(found.get(i));
            }
            for (int i = 0; i < names.size(); i++)
            {
                if (names.get(i).endsWith(fuzzyLower))
                    return usable(found.get(i));
            }
        }
        return null;
    }

    private static Word usable(Word word)
    {
        return word.types().isEmpty() && !word.local() ? null : word;
    }

    // ------------------------------------------------------------------------------------------
    // Первая половина ПрименитьОжидаемыйТипВТаблицеСлов и новые слова
    // ------------------------------------------------------------------------------------------

    /**
     * Встроенный язык: первая половина {@code ПрименитьОжидаемыйТипВТаблицеСлов} (до
     * {@code мСтрокаЛучшегоСлова = Неопределено}) — строки выше, конструкции, слова-генераторы — и слова, которых
     * нет у EDT ({@code ДобавитьВТаблицуСлов}, {@code УстановитьРейтингСлову} с добавлением), с текстом вставки
     * ({@code ВставитьВыбранноеСлово}). {@code ПостроительЗапроса.Измерения} ИР заменяют колонки {@code ИТОГИ ПО}
     * схемы запроса ({@link BslQueryResultTypes#totalColumnsOf}). Не перенесено: язык запросов, текстовые литералы,
     * функция-конструктор ({@code см.}).
     */
    private static final class AddedWords
    {
        private static final Pattern PREVIOUS_STATEMENT = Pattern.compile(
            "^(?:(Для\\s+Каждого|Возврат|Если|ИначеЕсли|И|Или|Пока|If|ElseIf|And|Or|While)\\s+)?((" //$NON-NLS-1$
                + SIMPLE_EXPRESSION + ")(?:\\s*(\\(|<>|=|\\.|из)\\s*([^\\n\\r]+))?)\\s*(?://)?", //$NON-NLS-1$
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        private static final Pattern PREVIOUS_CONDITION = Pattern.compile(
            "^(?:Если|ИначеЕсли)\\s+((" + SIMPLE_EXPRESSION + ")\\s*=\\s*([^\\n\\r]+))\\s*(?://)?", //$NON-NLS-1$ //$NON-NLS-2$
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        /** Слово {@code ИначеЕсли  Тогда}: двойной пробел — чтобы быть главнее копии. */
        private static final String ELSE_IF_THEN = "ИначеЕсли  Тогда"; //$NON-NLS-1$
        private static final String CONTINUATION_CHARS = "(,-+<>/|"; //$NON-NLS-1$
        private static final List<String> INSIDE_EXPRESSION_KEYWORDS = List.of("возврат", "если", "тогда", "иначе", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            "конецесли", "для", "каждого", "цикл", "конеццикла"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
        /** Однословные имена типов метаданных ({@code ОписаниеТипаМетаданныхЛкс}) — первое слово имени отбрасывается. */
        private static final Set<String> METADATA_TYPE_WORDS = Set.of("справочник", "документ", "перечисление", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            "задача", "константа", "отчет", "обработка", "последовательность", "перерасчет"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$

        private final Premiums result;
        private final Map<String, Word> words;
        private final Map<String, BslAddedWordProposal> added;
        private final Map<String, ICompletionProposal> proposals = new HashMap<>();
        private final Context context;
        private final Scene scene;
        final Facts facts;
        private final Expectation expectation;
        private final ICompletionProposal[] list;
        private final IDocument document;
        private final String parent;
        /** {@code ВыражениеПриемник}. */
        private final String receiver;
        /** {@code ПредшествующийТокен}. */
        private final String token;
        /** {@code ПредшествующийТекст}. */
        private final String precedingText;
        /** В исходном списке есть свойство ({@code ТаблицаСлов.Найти(Свойство, "ТипСлова")}). */
        private final boolean hasProperty;
        private int line = -1;
        private int lineOffset;
        /** {@code мТекущаяСтрокаНачало} без набранного начала слова. */
        private String lineBeforeWord = ""; //$NON-NLS-1$
        /** {@code НепечатноеНачало}. */
        private String indent = ""; //$NON-NLS-1$
        /** {@code мТекущаяСтрокаКонец} за словом. */
        private String lineAfterWord = ""; //$NON-NLS-1$

        AddedWords(Premiums result, Map<String, Word> words, Map<String, BslAddedWordProposal> added, Context context,
            Scene scene, ICompletionProposal[] list)
        {
            this.result = result;
            this.words = words;
            this.added = added;
            this.context = context;
            this.scene = scene;
            this.facts = scene.facts();
            this.expectation = scene.expectation();
            this.list = list;
            this.document = context.document();
            this.parent = context.parent();
            this.receiver = expectation != null ? expectation.receiver() : ""; //$NON-NLS-1$
            this.precedingText = stripEnd(context.preceding());
            this.token = expectation != null ? expectation.token() : tokenOf(precedingText);
            boolean property = false;
            for (ICompletionProposal proposal : list)
                proposals.putIfAbsent(lower(SmartContentAssistProcessor.filterMatchName(proposal)), proposal);
            for (Word word : words.values())
                property |= !word.method();
            this.hasProperty = property;
            try
            {
                line = document.getLineOfOffset(context.anchor());
                IRegion info = document.getLineInformation(line);
                lineOffset = info.getOffset();
                lineBeforeWord = document.get(lineOffset, context.anchor() - lineOffset);
                indent = leadingWhitespace(lineBeforeWord);
                int lineEnd = info.getOffset() + info.getLength();
                int end = context.anchor();
                while (end < lineEnd && SmartContentAssistProcessor.isFilterChar(document.getChar(end)))
                    end++;
                lineAfterWord = document.get(end, lineEnd - end);
            }
            catch (Exception e)
            {
                line = -1;
            }
        }

        /** @return считать ли дальше премии по ожидаемому типу (вторая половина) */
        boolean run()
        {
            if (line < 0)
                return true;
            queryTemplate();
            String selected = context.selected();
            boolean insideExpression = scene.insideExpression();
            boolean singleExpression = !insideExpression && lineAfterWord.isBlank();
            List<String> types = expectation != null ? expectation.types() : List.of();
            String lastWord = firstFragment(receiver.substring(receiver.lastIndexOf('.') + 1), '(');
            String lastLower = lower(lastWord);
            boolean comparison = "=".equals(token) || "<>".equals(token); //$NON-NLS-1$ //$NON-NLS-2$
            if (!selected.isBlank() || parent.isEmpty() && expectation != null && expectation.formalParameter()
                && !receiver.isEmpty() && !types.isEmpty()
                && facts.constructorTypes().contains(lower(firstFragment(types.get(0), '('))))
            {
                if (selected.isBlank() || facts.selectionExpression())
                    createVariable(selected, types);
                if (!selected.isBlank())
                    return false;
            }
            // ИР: локальный контекст, вне литерала, параметры текущего метода (не вызываемого).
            if (parent.isEmpty() && facts.methodParameters().size() > 1)
                generator("<СписокПараметров>", -1, String.join(", ", facts.methodParameters()), //$NON-NLS-1$ //$NON-NLS-2$
                    BslAddedWordProposal.Absorb.CONTEXT, -1, false, false);
            List<String> parentTypes = facts.parentTypes();
            boolean checkType = singleExpression && !parent.isEmpty()
                && !lower(parentTypes.isEmpty() ? "" : parentTypes.get(0)).startsWith("общиймодуль") //$NON-NLS-1$ //$NON-NLS-2$
                && (parentTypes.size() > 2 || parentTypes.size() > 1
                    && !containsIgnoreCase(parentTypes, UNDEFINED));
            if (checkType)
                checkType();
            boolean firstWordOfLine = lineBeforeWord.isBlank();
            int premiumShort = firstWordOfLine ? 2 : 3;
            int premiumLong = firstWordOfLine ? 3 : 2;
            // ПредСтрока: содержит выражения, может быть уровнем выше, принадлежит текущему блоку
            int bodyStart = facts.bodyStartLine();
            String previous = null;
            String previous2 = null;
            for (int counter = 1; counter <= 10; counter++)
            {
                int number = line - counter;
                if (number < 0 || bodyStart >= 0 && number < bodyStart)
                    break;
                String text = lineText(number);
                if (hasExpressions(text))
                {
                    if (previous == null)
                        previous = text;
                    else
                    {
                        previous2 = text;
                        break;
                    }
                }
            }
            // ПредСтрокаУровня: отступ как у текущей — нужна для конструкций
            String levelLine = null;
            for (int counter = 1; counter <= 100; counter++)
            {
                int number = line - counter;
                if (number < 0)
                    break;
                String text = lineText(number);
                if (text.isBlank())
                    continue;
                String lineIndent = leadingWhitespace(text);
                if (lineIndent.length() < indent.length())
                    break;
                if (lineIndent.equals(indent))
                {
                    levelLine = text;
                    if (bodyStart >= 0 && number >= bodyStart && hasExpressions(text))
                        previous = text;
                    break;
                }
            }
            String previousTrim = stripEnd(firstFragmentText(nullToEmpty(previous), "//")).stripLeading(); //$NON-NLS-1$
            String previousLower = lower(previousTrim);
            String operator = null;
            String previousFirst = null;
            String previousExpression = null;
            boolean previousMethod = false;
            String previousVariable = null;
            int copyShort = premiumShort;
            int copyLong = premiumLong;
            // При вводе новой инструкции даем приоритет переменной, с которой начинается предшествующая инструкция
            Matcher statement = PREVIOUS_STATEMENT.matcher(previousTrim);
            if (statement.find())
            {
                previousFirst = statement.group(1);
                operator = statement.group(4);
                // Строка выше начинается с И/ИЛИ — копия её остатка
                if (operator != null && operator.equals(copyOperator(lower(nullToEmpty(previousFirst)))))
                    copyRest(previousFirst, statement.group(2), operator, copyLong, copyShort);
                previousExpression = statement.group(3);
                previousMethod = "(".equals(operator); //$NON-NLS-1$
                if (previousMethod && previousExpression.indexOf('.') < 0)
                    previousExpression = null;
                else
                    previousVariable = firstFragment(previousExpression, '.');
            }
            String parentType = facts.parentTypes().isEmpty() ? "" : facts.parentTypes().get(0); //$NON-NLS-1$
            String parentLower = lower(parentType);
            if (previousExpression != null && startsWithIgnoreCase(previousTrim, previousExpression + " = ") //$NON-NLS-1$
                && previousLower.contains(".найтистроки(")) //$NON-NLS-1$
                copyRest(null, "Если " + previousExpression + ".Количество() Тогда", "", 3, 3); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            else if ("Массив".equals(parentType) && endsWithIgnoreCase(precedingText, "если") //$NON-NLS-1$ //$NON-NLS-2$
                && (parent.contains(".Найти") //$NON-NLS-1$
                    || startsWithIgnoreCase(previousTrim, parent + " = ") && previousTrim.contains(".Найти"))) //$NON-NLS-1$ //$NON-NLS-2$
                rate("Количество", 2, BslAddedWordProposal.Kind.METHOD, true, false); //$NON-NLS-1$
            if (previousExpression != null && previousLower.startsWith("пока ") //$NON-NLS-1$
                && (previousLower.contains(".количество() цикл") || previousLower.contains(".количество() >"))) //$NON-NLS-1$ //$NON-NLS-2$
                copyRest(null, withoutLastMarker(previousExpression, ".Количество") + ".Удалить(0<?>);", "", 3, 3); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (previousExpression != null && "=".equals(operator) && nullToEmpty(previousFirst).isBlank() //$NON-NLS-1$
                && previousLower.contains(".найти(")) //$NON-NLS-1$
                copyRest(null, "Если " + previousExpression + " = Неопределено Тогда", "", 3, 3); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (previousExpression != null
                && previousLower.equals("если " + lower(previousExpression) + " = неопределено тогда")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                String between = textBetween(nullToEmpty(previous2), previousExpression + " = ", ".Найти(", false); //$NON-NLS-1$ //$NON-NLS-2$
                String collection = between != null ? between.stripLeading() : ""; //$NON-NLS-1$
                // Наличие метода не проверяется ради скорости (как в ИР)
                if (!collection.isEmpty())
                    copyRest(null, previousExpression + " = " + collection + ".Добавить();", "", 3, 3); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            if (previousExpression != null && startsWithIgnoreCase(previousTrim, previousExpression + " = ") //$NON-NLS-1$
                && previousLower.contains(".найтистроки(")) //$NON-NLS-1$
                copyRest(null, "Для Каждого <?> Из " + previousExpression + " Цикл", "", 3, 3); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            // «Если Элемент.ТекущиеДанные …» после «Процедура …ПриАктивизацииСтроки(Элемент)» в ИР не срабатывает:
            // первое слово строки выше там не бывает «Процедура»
            if (!parent.isEmpty() && "[".equals(token) && endsWithIgnoreCase(precedingText, parent + "[")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (isPlatformMethod("вграница")) //$NON-NLS-1$
                    add(result, words, "вграница", 2, true); //$NON-NLS-1$
                else if (isPlatformMethod("количество")) //$NON-NLS-1$
                    add(result, words, "количество", 2, true); //$NON-NLS-1$
            }
            if (singleExpression && !parent.isEmpty() && lineBeforeWord.strip().equals(parent + ".") && hasProperty //$NON-NLS-1$
                && parent.indexOf('(') < 0 && !parentLower.startsWith("перечисление")) //$NON-NLS-1$
            {
                boolean created = startsWithIgnoreCase(previousLower, lower(parent + " = Новый")) //$NON-NLS-1$
                    || startsWithIgnoreCase(previousLower, lower(parent + " =")) && previousLower.contains(".добавить("); //$NON-NLS-1$ //$NON-NLS-2$
                fillProperties(created ? 0 : -1);
            }
            if (!parent.isEmpty())
            {
                if (receiver.indexOf('.') > 0 && receiver.indexOf('(') < 0 && !receiver.endsWith("]") //$NON-NLS-1$
                    && parent.indexOf('(') < 0 && "=".equals(token) && hasProperty //$NON-NLS-1$
                    && !parentLower.startsWith("общиймодуль") && !facts.parentSystemEnum()) //$NON-NLS-1$
                    matchProperties(1);
                if (singleExpression && facts.parentCollection() && isMethod("количество") && isMethod("удалить")) //$NON-NLS-1$ //$NON-NLS-2$
                    deleteSelected(-1);
                if (singleExpression && (facts.parentCollection() && !"ВыборкаИзРезультатаЗапроса".equals(parentType) //$NON-NLS-1$
                    || "ТабличныйДокумент".equals(parentType) || "ТекстовыйДокумент".equals(parentType) //$NON-NLS-1$ //$NON-NLS-2$
                    || "РезультатЗапроса".equals(parentType) && facts.queryTotals() != null)) //$NON-NLS-1$
                    iterate(parentLower.startsWith("строка") ? -1 : 0, parentType); //$NON-NLS-1$
                if (facts.parentIndexed() && !"ВыборкаИзРезультатаЗапроса".equals(parentType) && parent.indexOf('(') < 0) //$NON-NLS-1$
                    lastElement(hasProjectMember() ? -1 : 0);
                if ("СтрокаТаблицыЗначений".equals(parentType) || "СтрокаДереваЗначений".equals(parentType)) //$NON-NLS-1$ //$NON-NLS-2$
                    removeFromCollection(-1, parentType);
                if (isEnumManager(parentLower, "направлениесортировки") //$NON-NLS-1$
                    || isEnumManager(parentLower, "направлениесортировкикомпоновкиданных")) //$NON-NLS-1$
                    add(result, words, "убыв", 3, true); //$NON-NLS-1$
                if (facts.parentCollection() && isMethod("найтистроки")) //$NON-NLS-1$
                    findOrAddRow(-1);
            }
            // Виртуальный документирующий метод менеджера ИР — для закомментированного «//!…докДобавить(…)» (issue 889)
            if (!parent.isEmpty() && "МенеджерВременныхТаблиц".equals(parentType)) //$NON-NLS-1$
                rate("докДобавить", 0, BslAddedWordProposal.Kind.METHOD, false, false); //$NON-NLS-1$
            // Колонки временной таблицы менеджера — метаданные ВременнаяТаблицаЗапроса ИР (issue 889)
            if (facts.tempTableColumns() != null)
                for (String column : facts.tempTableColumns())
                    rate(column, 0, BslAddedWordProposal.Kind.PROPERTY, false, false);
            if (singleExpression && "Структура".equals(parentType) && hasProperty) //$NON-NLS-1$
                createVariablesFromStructure(0);
            if (parent.isEmpty() && lastLower.contains("разделител")) //$NON-NLS-1$
                add(result, words, "символы", 2, false); //$NON-NLS-1$
            if (levelLine != null)
            {
                String levelFirst = lower(firstFragmentText(levelLine, " ").stripLeading()); //$NON-NLS-1$
                if ("если".equals(levelFirst) || "иначеесли".equals(levelFirst)) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    Matcher condition = PREVIOUS_CONDITION.matcher(levelLine.stripLeading());
                    if (condition.find())
                    {
                        previousExpression = condition.group(2);
                        previousVariable = firstFragment(previousExpression, '.');
                        copyShort = 3;
                        copyLong = 3;
                        copyRest("ИначеЕсли", condition.group(1), "=", copyLong, copyShort); //$NON-NLS-1$ //$NON-NLS-2$
                    }
                }
                if (firstWordOfLine)
                {
                    if (in(levelFirst, "если", "иначеесли", "иначе", "тогда")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                        construction("КонецЕсли", 4); //$NON-NLS-1$
                    if (in(levelFirst, "если", "иначеесли", "тогда")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    {
                        construction("ИначеЕсли", premiumShort); //$NON-NLS-1$
                        construction(ELSE_IF_THEN, premiumLong);
                        construction("Иначе", 3); //$NON-NLS-1$
                    }
                    if (in(levelFirst, "#если", "#иначеесли", "#иначе")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        construction("#КонецЕсли", 4); //$NON-NLS-1$
                    if (in(levelFirst, "пока", "для", "цикл")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        construction("КонецЦикла", 3); //$NON-NLS-1$
                    if ("попытка".equals(levelFirst)) //$NON-NLS-1$
                        construction("Исключение", 3); //$NON-NLS-1$
                    if ("исключение".equals(levelFirst)) //$NON-NLS-1$
                        construction("КонецПопытки", 3); //$NON-NLS-1$
                    if ("функция".equals(levelFirst)) //$NON-NLS-1$
                        construction("КонецФункции", 3); //$NON-NLS-1$
                    if ("процедура".equals(levelFirst)) //$NON-NLS-1$
                        construction("КонецПроцедуры", 3); //$NON-NLS-1$
                    if (!result.autoOpen().isEmpty())
                        return false;
                }
            }
            if (insideExpression)
            {
                for (String keyword : INSIDE_EXPRESSION_KEYWORDS)
                    addKeyword(keyword, -1);
            }
            else if (levelLine == null)
                addKeyword("конецесли", -1); //$NON-NLS-1$
            if (previousExpression != null && (!comparison || !receiver.equals(previousVariable)))
            {
                BslAddedWordProposal.Kind kind = BslAddedWordProposal.Kind.PROPERTY;
                boolean premium = false;
                String next = null;
                if (parent.isEmpty() && firstWordOfLine)
                {
                    premium = previousVariable != null && !previousVariable.isEmpty();
                    next = previousVariable;
                    if (!previousExpression.equals(previousVariable))
                    {
                        BslAddedWordProposal.Kind expressionKind = previousExpression.indexOf(' ') >= 0
                            ? BslAddedWordProposal.Kind.CONSTRUCTION
                            : previousMethod ? BslAddedWordProposal.Kind.METHOD : BslAddedWordProposal.Kind.PROPERTY;
                        rate(previousExpression, copyLong, expressionKind, false, true);
                    }
                }
                else if (startsWithIgnoreCase(previousExpression, parent + ".") //$NON-NLS-1$
                    && startsWithIgnoreCase(lineBeforeWord.stripLeading(), parent))
                {
                    int index = countOf(parent, '.') + 1;
                    String[] fragments = previousExpression.split("\\.", -1); //$NON-NLS-1$
                    if (index < fragments.length)
                    {
                        next = fragments[index];
                        if (line + 1 > 2)
                            premium = startsWithIgnoreCase(nullToEmpty(previous2).stripLeading(), parent + "." + next); //$NON-NLS-1$
                        if (!premium)
                            premium = previousTrim.indexOf('=') < 0 && previousTrim.indexOf('"') >= 0;
                        if (premium && previousMethod && index == fragments.length - 1)
                            kind = BslAddedWordProposal.Kind.METHOD;
                    }
                }
                if (premium && next != null)
                    rate(next, copyShort, kind, false, true);
            }
            if (types.isEmpty() && receiver.isEmpty() && previousExpression == null)
                return false;
            // мСтрокаЛучшегоСлова = Неопределено: автооткрытие дают только премии по ожидаемому типу
            result.autoOpen().clear();
            return true;
        }

        // ---- Конструкции заполнения таблицы слов ({@code ЗаполнитьТаблицуСлов}) ---------------------------

        /**
         * Конструкции в начале пустой строки и при выделении целых строк (окружающие конструкции):
         * {@code ЗаполнитьТаблицуСлов} ИР, блок «Если <?>  Тогда» … «Процедура КонецПроцедуры».
         */
        /**
         * Слова {@code База_} групп общих модулей глобального контекста ({@code СхемаКоллекции.Вставить(Ключ + "_")}
         * ветки {@code ОбщиеМодули} ИР) — без премии.
         */
        void commonModuleGroups()
        {
            if (line < 0 || SmartContentAssistProcessor.isCommentAssistContext(document, context.caret()))
                return;
            for (Map.Entry<String, String> group : facts.commonModuleGroups().entrySet())
            {
                String name = group.getKey();
                String key = lower(name);
                String prefix = name.substring(0, name.length() - 1);
                ICompletionProposal rankingMember = null;
                for (ICompletionProposal proposal : list)
                {
                    if (startsWithIgnoreCase(SmartContentAssistProcessor.filterMatchName(proposal), prefix))
                    {
                        rankingMember = proposal;
                        break;
                    }
                }
                if (!proposals.containsKey(key))
                    added.putIfAbsent(key, new BslAddedWordProposal(name, BslAddedWordProposal.Kind.PROPERTY, name,
                        BslAddedWordProposal.Absorb.WORD, -1, "", null, false, false, true) //$NON-NLS-1$
                            .withAdditionalInfo(group.getValue()).withRankingMember(rankingMember));
            }
        }

        void surroundingConstructions()
        {
            boolean comment = SmartContentAssistProcessor.isCommentAssistContext(document, context.caret());
            String selected = context.selected();
            // СокрЛ(мТекущаяСтрокаНачало) = мНачалоКонтекста И ПустаяСтрока(мТекущаяСтрокаКонец)
            // Зонд расчёта может стоять перед уже набранным словом: мТекущаяСтрокаКонец — после слова,
            // а не после context.caret(). Этот остаток рассчитан в конструкторе от конца идентификатора.
            boolean emptyLine = selected.isEmpty() && parent.isEmpty() && !scene.insideExpression()
                && lineBeforeWord.isBlank() && lineAfterWord.isBlank();
            // мНачальнаяСтрока < мКонечнаяСтрока И мНачальнаяКолонка = 1 И мКонечнаяКолонка = 1
            boolean wholeLines = !selected.isEmpty() && context.caret() == lineOffset
                && selected.indexOf('\n') >= 0 && selected.endsWith("\n"); //$NON-NLS-1$
            if (line < 0 || comment)
                return;
            if (!emptyLine && !wholeLines)
                return;
            boolean between = facts.betweenMethods();
            if (!between)
            {
                addKeyword("если", -1); //$NON-NLS-1$
                addKeyword("для", -1); //$NON-NLS-1$
                // Второй пробел — для вывода на первую позицию при сортировке
                construction("Если <?>  Тогда", wholeLines ? 2 : 1, false); //$NON-NLS-1$
                construction("Если <?> = Неопределено Тогда", 1, false); //$NON-NLS-1$
                construction("Если Не ЗначениеЗаполнено(<?>) Тогда", 1, false); //$NON-NLS-1$
                construction("Если ТипЗнч(<?>) = Тип(\"\") Тогда", 1, false); //$NON-NLS-1$
                construction("Пока Цикл", 1, false); //$NON-NLS-1$
                construction("Попытка Исключение", 1, false); //$NON-NLS-1$
                construction("Для Каждого  Из <?> Цикл", 1, false); //$NON-NLS-1$
                construction("Для По", 1, false); //$NON-NLS-1$
                construction("НачатьТранзакцию Попытка", 1, false); //$NON-NLS-1$
            }
            // СокрЛП(мОригинальныйТекст) = мКонтекст: в модуле нет ничего, кроме вводимого слова
            int multiplier = document.get().strip().equals(currentWord()) ? 2 : 0;
            construction("#Если КонецЕсли", multiplier, false); //$NON-NLS-1$
            construction("#Область КонецОбласти", multiplier, false); //$NON-NLS-1$
            if (!wholeLines && !directivesAvailable())
            {
                construction("Функция КонецФункции", between ? 2 : 0, false); //$NON-NLS-1$
                construction("Процедура КонецПроцедуры", between ? 2 : 0, false); //$NON-NLS-1$
            }
        }

        /** {@code мКонтекст} без родителя: слово у каретки целиком. */
        private String currentWord()
        {
            try
            {
                int end = context.anchor();
                while (end < document.getLength() && SmartContentAssistProcessor.isFilterChar(document.getChar(end)))
                    end++;
                return document.get(context.anchor(), end - context.anchor());
            }
            catch (Exception e)
            {
                return ""; //$NON-NLS-1$
            }
        }

        /** {@code ЛиВМодулеДоступныДирективыКомпиляции}: модули форм и команд. */
        private boolean directivesAvailable()
        {
            return facts.moduleType() == ModuleType.FORM_MODULE || facts.moduleType() == ModuleType.COMMAND_MODULE;
        }

        private void construction(String name, int multiplier, boolean autoOpen)
        {
            rate(name, multiplier, BslAddedWordProposal.Kind.CONSTRUCTION, autoOpen, false);
        }

        // ---- Слова второй половины ({@code мПлатформа.ДобавитьВТаблицуСлов}) -------------------------

        /**
         * {@code Новый <Тип>}, {@code Тип("<Тип>")}, значение перечисления — при ожидаемом сложном типе без
         * родителя. Из корневых типов с предопределёнными ИР здесь берёт только перечисление (условие проверяет
         * {@code ТипСлова}, а не тип таблицы).
         */
        void typedValues(List<String> allTypes, String mainType, String dbTable)
        {
            for (String type : allTypes)
            {
                String name = firstFragment(type, '[');
                if (!facts.constructorTypes().contains(lower(firstFragment(name, '('))) || facts.structureConstructor())
                    continue;
                if ("ОписаниеТипов".equals(name)) //$NON-NLS-1$
                {
                    for (String primitive : new String[] { STRING, NUMBER, BOOLEAN })
                        addTyped("Новый " + name + "(\"" + primitive + "\")", 3, false, false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
                String word = "Новый " + name; //$NON-NLS-1$
                if (STRUCTURE.equals(name) && expectation.formalParameter())
                    addTyped(word, 3, false, false, word + "(\"<?>\")", true); //$NON-NLS-1$
                else
                    addTyped(word, 3, false, false);
            }
            List<String> nested = facts.nestedTypes();
            if (!nested.isEmpty() && nested.size() < 10)
            {
                Set<String> seen = new HashSet<>();
                for (String type : nested)
                {
                    if ("Произвольный".equals(type) || UNDEFINED.equals(type) || !seen.add(lower(type))) //$NON-NLS-1$
                        continue;
                    addTyped("Тип(\"" + type + "\")", 3, false, type.indexOf('.') >= 0); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
            if ("перечисление".equals(lower(firstFragment(dbTable, '.'))) && dbTable.indexOf('.') > 0) //$NON-NLS-1$
            {
                String word = facts.formClient() ? "ПредопределенноеЗначение(\"" + dbTable + ".<?>\")" //$NON-NLS-1$ //$NON-NLS-2$
                    : "Перечисления." + lastFragment(dbTable) + ".<?>"; //$NON-NLS-1$ //$NON-NLS-2$
                addTyped(word, 2, true, true);
            }
        }

        /** Слово {@code name} с рейтингом {@code rating}; нет в списке — добавляется с текстом вставки {@code name}. */
        void addTyped(String name, int rating, boolean autoOpen, boolean projectWord)
        {
            addTyped(name, rating, autoOpen, projectWord, name, false);
        }

        private void addTyped(String name, int rating, boolean autoOpen, boolean projectWord, String template,
            boolean reopen)
        {
            String key = lower(name);
            if (!words.containsKey(key))
            {
                words.put(key, new Word(key, name, List.of(), false, false));
                added.put(key, new BslAddedWordProposal(name, BslAddedWordProposal.Kind.CONSTRUCTION, template,
                    BslAddedWordProposal.Absorb.WORD, -1, "", null, reopen, false, projectWord).asValueExpression()); //$NON-NLS-1$
            }
            add(result, words, key, rating, autoOpen);
        }

        // ---- УстановитьРейтингСлову ------------------------------------------------------------------

        /** {@code УстановитьРейтингСлову} с добавлением: слова нет — добавляется со вставкой {@code ВставитьВыбранноеСлово}. */
        private void rate(String name, int multiplier, BslAddedWordProposal.Kind kind, boolean autoOpen,
            boolean statistical)
        {
            if (name == null || name.isBlank())
                return;
            String key = lower(name);
            if (!words.containsKey(key))
            {
                words.put(key, new Word(key, name, List.of(), kind == BslAddedWordProposal.Kind.METHOD, false));
                added.put(key, newWord(name, kind, statistical));
            }
            add(result, words, key, multiplier, autoOpen);
        }

        private void construction(String name, int multiplier)
        {
            rate(name, multiplier, BslAddedWordProposal.Kind.CONSTRUCTION, true, false);
        }

        /** Премия ключевому слову EDT (без добавления). */
        private void addKeyword(String key, int multiplier)
        {
            ICompletionProposal proposal = proposals.get(key);
            if (proposal != null && SmartContentAssistProcessor.isKeywordProposal(proposal))
                add(result, words, key, multiplier, false);
        }

        /** Текст вставки нового слова — ветки {@code ВставитьВыбранноеСлово} для слов, которые добавляет ИР. */
        private BslAddedWordProposal newWord(String name, BslAddedWordProposal.Kind kind, boolean statistical)
        {
            BslAddedWordProposal special = constructionWord(name);
            if (special != null)
                return special;
            if (startsWithIgnoreCase(name, "Если ")) //$NON-NLS-1$
                return surround(name.replace("  ", " "), "КонецЕсли;", statistical); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (startsWithIgnoreCase(name, "Для Каждого ")) //$NON-NLS-1$
                return surround(name, "КонецЦикла;", statistical); //$NON-NLS-1$
            String template = name;
            if (ELSE_IF_THEN.equals(name))
                template = "ИначеЕсли <?> Тогда"; //$NON-NLS-1$
            else if (kind == BslAddedWordProposal.Kind.METHOD)
                template = name + "(<?>)"; //$NON-NLS-1$
            else if (kind == BslAddedWordProposal.Kind.CONSTRUCTION
                && in(lower(name), "продолжить", "прервать", "конецесли", "конеццикла", "конецпопытки")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                template = name + ";"; //$NON-NLS-1$
            return new BslAddedWordProposal(name, kind, template, BslAddedWordProposal.Absorb.WORD, -1, "", null, //$NON-NLS-1$
                false, statistical, false);
        }

        /**
         * Вставка слов-конструкций со своей веткой {@code ВставитьВыбранноеСлово}; {@code null} — у слова её нет.
         * {@code <%!%>} — тело (выделенный текст или каретка).
         */
        private BslAddedWordProposal constructionWord(String name)
        {
            switch (name)
            {
                case "Пока Цикл": //$NON-NLS-1$
                    return surroundWord(name, "Пока <?> Цикл", "КонецЦикла;"); //$NON-NLS-1$ //$NON-NLS-2$
                case "Для По": //$NON-NLS-1$
                    return surroundWord(name, "Для " + newVariableName("Счетчик") + " = 1 По <?> Цикл", "КонецЦикла;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                case "Попытка Исключение": //$NON-NLS-1$
                    return surroundWord(name, "Попытка \n<%!%>\nИсключение\n\t\nКонецПопытки;", ""); //$NON-NLS-1$ //$NON-NLS-2$
                case "НачатьТранзакцию Попытка": //$NON-NLS-1$
                    return surroundWord(name, "НачатьТранзакцию();\nПопытка\n<%!%>\n\tЗафиксироватьТранзакцию();\n" //$NON-NLS-1$
                        + "Исключение\n\tОтменитьТранзакцию();\n\tЕсли ТранзакцияАктивна() Тогда\n\t\tВызватьИсключение;\n" //$NON-NLS-1$
                        + "\tКонецЕсли; \n\tСообщить(ОписаниеОшибки());\nКонецПопытки;", ""); //$NON-NLS-1$ //$NON-NLS-2$
                case "#Если КонецЕсли": //$NON-NLS-1$
                {
                    String template;
                    boolean blockStart;
                    try
                    {
                        blockStart = document.get(0, lineOffset).isBlank();
                    }
                    catch (Exception e)
                    {
                        blockStart = false;
                    }
                    if (facts.moduleType() == ModuleType.MANAGER_MODULE && blockStart)
                        template = "#Если Сервер Или ТолстыйКлиентОбычноеПриложение Или ВнешнееСоединение Тогда\n\n<%!%>\n\n#КонецЕсли"; //$NON-NLS-1$
                    else if (facts.betweenMethods())
                        template = "#Если <?> Тогда\n\n<%!%>\n\n#КонецЕсли"; //$NON-NLS-1$
                    else
                        template = "#Если <?> Тогда\n<%!%>\n#КонецЕсли"; //$NON-NLS-1$
                    return surroundWord(name, template, ""); //$NON-NLS-1$
                }
                case "#Область КонецОбласти": //$NON-NLS-1$
                    return surroundWord(name, facts.betweenMethods() ? "#Область <?>\n \n<%!%>\n\n#КонецОбласти" //$NON-NLS-1$
                        : "#Область <?>\n<%!%>\t\n#КонецОбласти", ""); //$NON-NLS-1$ //$NON-NLS-2$
                case "Функция КонецФункции": //$NON-NLS-1$
                    return new BslAddedWordProposal(name, BslAddedWordProposal.Kind.CONSTRUCTION,
                        "Функция <?>() Экспорт\n\tВозврат ;\nКонецФункции", BslAddedWordProposal.Absorb.WORD, -1, "", //$NON-NLS-1$ //$NON-NLS-2$
                        null, false, false, false);
                case "Процедура КонецПроцедуры": //$NON-NLS-1$
                    return new BslAddedWordProposal(name, BslAddedWordProposal.Kind.CONSTRUCTION,
                        "Процедура <?>() Экспорт\nКонецПроцедуры", BslAddedWordProposal.Absorb.WORD, -1, "", //$NON-NLS-1$ //$NON-NLS-2$
                        null, false, false, false);
                default:
                    return null;
            }
        }

        /** Слово {@code word} с вставкой {@code ВставитьОкружающуюКонструкцию} по шаблону {@code template}. */
        private BslAddedWordProposal surroundWord(String word, String template, String closing)
        {
            return new BslAddedWordProposal(word, BslAddedWordProposal.Kind.CONSTRUCTION, template,
                BslAddedWordProposal.Absorb.LINE, -1, "", closing, false, false, false); //$NON-NLS-1$
        }

        /** {@code ВставитьОкружающуюКонструкцию}: заголовок {@code header} и закрывающая строка. */
        private BslAddedWordProposal surround(String header, String closing, boolean statistical)
        {
            return new BslAddedWordProposal(header, BslAddedWordProposal.Kind.CONSTRUCTION, header,
                BslAddedWordProposal.Absorb.LINE, -1, "", closing, false, statistical, false); //$NON-NLS-1$
        }

        /** {@code СловоГенераторЗапрос}: начало инструкции либо список типов после {@code Новый}. */
        private void queryTemplate()
        {
            if (line < 0 || !parent.isEmpty()
                || SmartContentAssistProcessor.isCommentAssistContext(document, context.caret()))
                return;
            boolean afterNew = endsWithWord(precedingText, "Новый"); //$NON-NLS-1$
            if (afterNew)
            {
                // Штатный список типов учитывает доступность Запроса в текущем контексте.
                if (!proposals.containsKey("запрос") && !proposals.containsKey("query")) //$NON-NLS-1$ //$NON-NLS-2$
                    return;
            }
            else if (!facts.queryAllowed() || facts.betweenMethods() || scene.insideExpression()
                || !lineBeforeWord.isBlank() || !lineAfterWord.isBlank() || !context.selected().isEmpty())
                return;
            String beforeNew = afterNew
                ? stripEnd(precedingText.substring(0, precedingText.length() - "Новый".length())) : ""; //$NON-NLS-1$ //$NON-NLS-2$
            Matcher assignment = afterNew ? receiverMatcher("=", beforeNew) : null; //$NON-NLS-1$
            String query = assignment != null ? assignment.group(1) : newVariableName("Запрос"); //$NON-NLS-1$
            String resultName = newVariableName("РезультатЗапроса"); //$NON-NLS-1$
            String template = query + " = Новый Запрос;\n" + query + ".Текст = \"<?>\";\n" //$NON-NLS-1$ //$NON-NLS-2$
                + resultName + " = " + query + ".Выполнить();"; //$NON-NLS-1$ //$NON-NLS-2$
            generator("Запрос_Текст_Выполнить", 1, template, BslAddedWordProposal.Absorb.LINE_CONTENT, //$NON-NLS-1$
                -1, false, false);
        }

        /** Слово-генератор: всегда добавляется ({@code ДобавитьВТаблицуСлов}) с готовым текстом вставки. */
        private void generator(String name, int multiplier, String template, BslAddedWordProposal.Absorb absorb,
            int absorbOffset, boolean reopen, boolean statistical)
        {
            String key = lower(name);
            String absorbText = ""; //$NON-NLS-1$
            int offset = absorbOffset;
            if (absorb == BslAddedWordProposal.Absorb.CONTEXT)
                offset = context.start();
            if (offset >= 0)
            {
                try
                {
                    absorbText = document.get(offset, context.anchor() - offset);
                }
                catch (Exception e)
                {
                    offset = -1;
                }
            }
            words.putIfAbsent(key, new Word(key, name, List.of(), false, false));
            added.put(key, new BslAddedWordProposal(name, BslAddedWordProposal.Kind.CONSTRUCTION, template, absorb,
                offset, absorbText, null, reopen, statistical, false));
            add(result, words, key, multiplier, false);
        }

        /**
         * {@code ДобавитьОстатокПредстрокиВТаблицуСлов}: остаток предлагаемой строки от начала слова — новое слово
         * (копия), его первый фрагмент — премия. {@code copyOperator} — правая часть сравнения: последний фрагмент
         * текстового литерала заменяется кареткой.
         */
        private void copyRest(String firstWord, String proposed, String copyOperator, int premiumLong, int premiumShort)
        {
            String currentLower = lower(lineBeforeWord);
            String firstLower;
            String pattern;
            String first = nullToEmpty(firstWord);
            if (first.isEmpty())
            {
                firstLower = indent;
                pattern = firstLower;
            }
            else
            {
                first = first + " "; //$NON-NLS-1$
                firstLower = lower(first);
                pattern = indent + firstLower;
            }
            int startLength = Math.max(0, currentLower.length() - pattern.length());
            if (!left(pattern, currentLower.length()).equals(left(currentLower, pattern.length()))
                || !left(textAfterFirst(currentLower, firstLower), startLength).equals(left(lower(proposed), startLength)))
                return;
            String full = indent + first + proposed;
            String rest = lineBeforeWord.length() < full.length() ? full.substring(lineBeforeWord.length()) : ""; //$NON-NLS-1$
            if (!lineAfterWord.isBlank() && endsWithIgnoreCase(rest, lineAfterWord))
                rest = rest.substring(0, rest.length() - lineAfterWord.length());
            if (!copyOperator.isEmpty())
            {
                String quoted = textBetween(textAfterFirst(rest, copyOperator), "\"", "\"", true); //$NON-NLS-1$ //$NON-NLS-2$
                if (quoted != null && !quoted.isEmpty())
                {
                    if (quoted.indexOf('.') >= 0)
                        rest = rest.replace(quoted.substring(quoted.lastIndexOf('.') + 1), "<?>\""); //$NON-NLS-1$
                    else
                        rest = rest.replace(quoted, "\"<?>\""); //$NON-NLS-1$
                }
            }
            if (rest.isBlank())
                return;
            rate(rest, premiumLong, BslAddedWordProposal.Kind.CONSTRUCTION, false, true);
            String firstFragment = rest;
            if (!copyOperator.isEmpty())
                firstFragment = firstFragmentText(firstFragment, copyOperator);
            add(result, words, lower(stripEnd(firstFragment(firstFragment, '.'))), premiumShort, false);
        }

        // ---- Слова-генераторы ------------------------------------------------------------------------

        /** ИР: проверка одного из нескольких типов родителя, каретка — внутри имени типа. */
        private void checkType()
        {
            String name = "<ПроверитьТип>"; //$NON-NLS-1$
            String key = lower(name);
            String header = "Если ТипЗнч(" + parent + ") = Тип(\"<?>\") Тогда"; //$NON-NLS-1$ //$NON-NLS-2$
            words.putIfAbsent(key, new Word(key, name, List.of(), false, false));
            added.put(key, new BslAddedWordProposal(name, BslAddedWordProposal.Kind.CONSTRUCTION, header,
                BslAddedWordProposal.Absorb.LINE, -1, "", "КонецЕсли;", true, false, false)); //$NON-NLS-1$ //$NON-NLS-2$
            add(result, words, key, 0, false);
        }

        /** {@code <СоздатьПеременную>}: выделение — штатное извлечение EDT; без выделения — создание по ожидаемому типу. */
        private void createVariable(String selected, List<String> types)
        {
            if (!selected.isBlank())
            {
                String key = lower("<СоздатьПеременную>"); //$NON-NLS-1$
                words.putIfAbsent(key, new Word(key, "<СоздатьПеременную>", List.of(), false, false)); //$NON-NLS-1$
                added.put(key, BslAddedWordProposal.extractLocalVariable(context.caret(), selected));
                add(result, words, key, context.caret() > lineOffset ? 2 : 0, false);
                return;
            }
            String name = variableName(selected, types);
            String assignment;
            if (selected.isEmpty() && !types.isEmpty())
            {
                String type = firstFragment(types.get(0), '(');
                assignment = name + " = Новый " + type + ("ОписаниеОповещения".equals(type) ? "(, ЭтотОбъект)" : ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            }
            else
                assignment = name + " = " + selected; //$NON-NLS-1$
            // Начало инструкции: строки продолжения выше (И/ИЛИ, операторы на стыке строк)
            List<String> lines = new ArrayList<>();
            int number = line;
            String current = lineBeforeWord + name;
            String currentTrim = current.stripLeading();
            String above = number > 0 ? stripEnd(lineText(number - 1)) : ""; //$NON-NLS-1$
            while (startsWithIgnoreCase(currentTrim, "Или ") || startsWithIgnoreCase(currentTrim, "И ") //$NON-NLS-1$ //$NON-NLS-2$
                || !currentTrim.isEmpty() && CONTINUATION_CHARS.indexOf(currentTrim.charAt(0)) >= 0
                || !above.isEmpty() && CONTINUATION_CHARS.indexOf(above.charAt(above.length() - 1)) >= 0)
            {
                number--;
                if (number < 0)
                {
                    number = 0;
                    break;
                }
                lines.add(0, current);
                current = lineText(number);
                currentTrim = current.stripLeading();
                above = number > 0 ? stripEnd(lineText(number - 1)) : ""; //$NON-NLS-1$
            }
            lines.add(0, current);
            String text = leadingWhitespace(current) + assignment + ";\n" + String.join("\n", lines); //$NON-NLS-1$ //$NON-NLS-2$
            int from;
            try
            {
                from = document.getLineOffset(number);
            }
            catch (Exception e)
            {
                return;
            }
            generator("<СоздатьПеременную>", context.caret() > lineOffset ? 2 : 0, text, //$NON-NLS-1$
                BslAddedWordProposal.Absorb.FROM_OFFSET, from, false, true);
        }

        private String variableName(String selected, List<String> types)
        {
            String base = lastFragment(receiver);
            if (RETURN_VARIABLE.equals(base))
                base = "Результат"; //$NON-NLS-1$
            boolean fullArgument = expectation != null && expectation.parameterIndex() >= 0
                && (selected.isEmpty() || isWholeArgument());
            if (base.isEmpty() || fullArgument || IDENTIFIER.matcher(receiver).matches() && "=".equals(token)) //$NON-NLS-1$
            {
                List<String> variants = new ArrayList<>();
                Set<String> taken = takenNames();
                if (fullArgument)
                    nameVariantsFromTypes(variants, types, taken);
                if (variants.isEmpty())
                    nameVariantsFromTypes(variants, facts.selectionTypes(), taken);
                // ПоследнийФрагментЛкс(…, , Ложь): без точки — пусто
                String lastName = selected.indexOf('.') >= 0 ? selected.substring(selected.lastIndexOf('.') + 1) : ""; //$NON-NLS-1$
                if (!containsAny(selected, "-+*/><=")) //$NON-NLS-1$
                    nameVariantsFromWord(variants, lastName, "", taken); //$NON-NLS-1$
                if (!variants.isEmpty() && PRIMITIVE_TYPES.contains(lower(variants.get(0))))
                    variants.remove(0);
                if (!variants.isEmpty())
                    base = variants.get(0);
            }
            else
                base = base.replace("(", "").replace(")", ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            String name = newVariableName(base);
            return name;
        }

        /** Выделение — весь аргумент вызова ({@code ВыделенныйТекст = мФактическиеПараметры[…]}). */
        private boolean isWholeArgument()
        {
            String after = ""; //$NON-NLS-1$
            try
            {
                int end = context.caret() + context.selected().length();
                IRegion info = document.getLineInformationOfOffset(end);
                after = document.get(end, info.getOffset() + info.getLength() - end).stripLeading();
            }
            catch (Exception e)
            {
                return false;
            }
            return (precedingText.endsWith("(") || precedingText.endsWith(",")) //$NON-NLS-1$ //$NON-NLS-2$
                && (after.startsWith(")") || after.startsWith(",")); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private void loopIteratorNames()
        {
            List<String> variants = new ArrayList<>();
            List<String> types = facts.loopElementTypes();
            nameVariantsFromTypes(variants, types, Set.of());
            nameVariantsFromWord(variants, context.loopCollection().lastFragment(), "Элемент", Set.of()); //$NON-NLS-1$
            Set<String> taken = takenNames();
            Set<String> bases = new HashSet<>();
            for (String variant : variants)
            {
                // В ИР пробелы между частями имени склеиваются, первая буква всегда заглавная.
                String base = variant.substring(0, 1).toUpperCase(Locale.ROOT)
                    + variant.substring(1).replace("_", ""); //$NON-NLS-1$ //$NON-NLS-2$
                if (!bases.add(lower(base)))
                    continue;
                String name = newVariableName(base, taken);
                String key = lower(name);
                taken.add(key);
                words.put(key, new Word(key, name, types, false, true));
                added.put(key, BslAddedWordProposal.loopIterator(name, types));
                add(result, words, key, 3, false);
            }
        }

        /**
         * {@code ДобавитьВариантыИмениНовойПеременнойИзТипа}: варианты даёт единственный непримитивный тип,
         * в том числе платформенный ({@code ТаблицаЗначений} → {@code Таблица}).
         */
        private void nameVariantsFromTypes(List<String> variants, List<String> types, Set<String> taken)
        {
            if (types.size() != 1 || PRIMITIVE_TYPES.contains(lower(types.get(0))))
                return;
            String first = firstFragment(types.get(0), '.');
            if (endsWithIgnoreCase(first, "ТабличнаяЧастьСтрока")) //$NON-NLS-1$
                first = "СтрокаТаблицы"; //$NON-NLS-1$
            else if (endsWithIgnoreCase(first, "Значений")) //$NON-NLS-1$
                first = first.replace("Значений", ""); //$NON-NLS-1$ //$NON-NLS-2$
            nameVariantsFromWord(variants, first, "", taken); //$NON-NLS-1$
        }

        /** {@code ДобавитьВариантыИмениНовойПеременнойИзСлова}. */
        private void nameVariantsFromWord(List<String> variants, String expression, String postfix, Set<String> taken)
        {
            String clean = firstFragment(expression, '(');
            boolean method = !clean.equals(expression);
            clean = firstFragmentText(firstFragment(clean, '['), "Лкс"); //$NON-NLS-1$
            if (clean.isEmpty())
                return;
            List<String> parts = new ArrayList<>(List.of(Global.representationFromIdentifier(clean).split(" ", -1))); //$NON-NLS-1$
            if (method && TypeNameFromVariableName.isVerb(parts.get(0))
                || parts.size() > 1 && METADATA_TYPE_WORDS.contains(lower(parts.get(0))))
                parts.remove(0);
            String variant = ""; //$NON-NLS-1$
            while (!parts.isEmpty())
            {
                String only = parts.get(0);
                if (parts.size() == 1 && (BOOLEAN.equals(only) || "Произвольный".equals(only) //$NON-NLS-1$
                    || "новый".equalsIgnoreCase(only))) //$NON-NLS-1$
                    break;
                if (parts.size() < 4 && (parts.get(parts.size() - 1).length() > 2 || variant.isEmpty()))
                {
                    variant = Global.identifierFromRepresentation(String.join(" ", parts)) + postfix; //$NON-NLS-1$
                    if (variant.length() > 2 && !taken.contains(lower(variant)) && !variants.contains(variant))
                        variants.add(variant);
                }
                parts.remove(parts.size() - 1);
            }
        }

        /** {@code НовоеИмяПеременной}: {@code Имя}, {@code Имя1}, … — не занятое переменной. */
        private String newVariableName(String base)
        {
            return newVariableName(base, takenNames());
        }

        private static String newVariableName(String base, Set<String> taken)
        {
            String name = Global.identifierFromRepresentation(base == null || base.isBlank() ? "Переменная" : base); //$NON-NLS-1$
            for (int index = 0;; index++)
            {
                String candidate = index == 0 ? name : name + index;
                if (!taken.contains(lower(candidate)))
                    return candidate;
            }
        }

        private Set<String> takenNames()
        {
            Set<String> taken = new HashSet<>();
            for (Local local : facts.locals())
                taken.add(lower(local.name()));
            if (parent.isEmpty() && !endsWithWord(precedingText, "Новый")) //$NON-NLS-1$
            {
                for (Word word : words.values())
                {
                    if (!word.method())
                        taken.add(word.key());
                }
            }
            return taken;
        }

        /** {@code <ЗаполнитьСвойства>}: {@code Родитель.Свойство = <переменная>;} по свойствам для записи. */
        private void fillProperties(int rating)
        {
            List<Local> lefts = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (ICompletionProposal proposal : list)
            {
                if (!(proposalInfo(proposal) instanceof Property property) || property.eIsProxy() || !property.isWritable())
                    continue;
                String name = SmartContentAssistProcessor.filterMatchName(proposal);
                Word word = words.get(lower(name));
                if (!name.isEmpty() && seen.add(lower(name)))
                    lefts.add(new Local(name, word != null ? word.types() : List.of(), true));
            }
            if (lefts.isEmpty())
                return;
            List<Word> rights = new ArrayList<>();
            for (Local local : facts.locals())
            {
                if (local.visible())
                    rights.add(new Word(lower(local.name()), local.name(), local.types(), false, true));
            }
            List<String> lines = new ArrayList<>();
            for (Local left : ordered(lefts))
                lines.add(lineBeforeWord + left.name() + " = " + pickRight(left, rights) + ";"); //$NON-NLS-1$ //$NON-NLS-2$
            generator("<ЗаполнитьСвойства>", rating, String.join("\n", lines), BslAddedWordProposal.Absorb.LINE, -1, //$NON-NLS-1$ //$NON-NLS-2$
                false, false);
        }

        /**
         * {@code <СопоставитьСвойства>}: {@code Объект.Свойство = Родитель.Свойство} по свойствам объекта слева от
         * {@code =} с подобранными справа. В логическом выражении — через {@code И}; начало строки заменяется целиком.
         */
        private void matchProperties(int rating)
        {
            boolean logical = !receiver.isEmpty() && !startsWithIgnoreCase(lineBeforeWord.stripLeading(), receiver);
            String partBefore = firstFragmentText(lineBeforeWord, receiver);
            String templateIndent = indent;
            String lineEnd = ""; //$NON-NLS-1$
            if (logical)
            {
                if (!stripEnd(partBefore).endsWith("И")) //$NON-NLS-1$
                    templateIndent = templateIndent + "\t"; //$NON-NLS-1$
                templateIndent = templateIndent + "И "; //$NON-NLS-1$
            }
            else
                lineEnd = ";"; //$NON-NLS-1$
            List<Local> lefts = new ArrayList<>();
            for (Local property : facts.receiverProperties())
            {
                if (logical || property.visible())
                    lefts.add(property);
            }
            List<Word> rights = new ArrayList<>();
            for (Word word : words.values())
            {
                if (!word.method() && !added.containsKey(word.key()))
                    rights.add(new Word(word.key(), word.name(), word.types(), false, true));
            }
            String object = firstFragment(receiver, '.');
            List<String> lines = new ArrayList<>();
            for (Local left : ordered(lefts))
            {
                String right = pickRight(left, rights);
                if (!right.isEmpty())
                    lines.add(templateIndent + object + "." + left.name() + " = " + parent + "." + right + lineEnd); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            if (lines.isEmpty())
                return;
            generator("<СопоставитьСвойства>", rating, String.join("\n", lines), BslAddedWordProposal.Absorb.LINE, //$NON-NLS-1$ //$NON-NLS-2$
                -1, false, false);
        }

        /** По имени, первым — свойство с именем последнего фрагмента приёмника. */
        private List<Local> ordered(List<Local> locals)
        {
            List<Local> result = new ArrayList<>(locals);
            result.sort(Comparator.comparing(Local::name, String.CASE_INSENSITIVE_ORDER));
            String first = lastFragment(receiver);
            for (int i = 0; i < result.size(); i++)
            {
                if (result.get(i).name().equals(first))
                {
                    result.add(0, result.remove(i));
                    break;
                }
            }
            return result;
        }

        /**
         * Правая часть для свойства {@code left}: {@code ОбозначитьСловоСОжидаемымТипомВТаблицеСлов} с запретом
         * непохожих слов — по типу свойства, самое похожее по имени; без типа — пусто.
         */
        private String pickRight(Local left, List<Word> rights)
        {
            if (left.types().isEmpty())
                return ""; //$NON-NLS-1$
            String type = left.types().get(0);
            List<Word> typed = new ArrayList<>();
            for (Word right : rights)
            {
                if (right.hasType(type))
                    typed.add(right);
            }
            Word best = bestWord(typed, rights.size(), "", left.name(), true, false); //$NON-NLS-1$
            return best != null ? best.name() : ""; //$NON-NLS-1$
        }

        /** {@code <УдалитьВыбранныеЭлементы>}. */
        private void deleteSelected(int rating)
        {
            String element = newVariableName("Элемент"); //$NON-NLS-1$
            String text;
            // «Индекс» не подходит для массива
            if (isMethod("найти")) //$NON-NLS-1$
            {
                String index = newVariableName("Индекс"); //$NON-NLS-1$
                text = "Для " + index + " = 1 - " + parent + ".Количество() По 0 Цикл // Обратный обход\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + "\t" + element + " = " + parent + "[-" + index + "];\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                    + "\tЕсли <?> Тогда\n" //$NON-NLS-1$
                    + "\t\t" + parent + ".Удалить(-" + index + ");\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + "\tКонецЕсли;\n" //$NON-NLS-1$
                    + "КонецЦикла;"; //$NON-NLS-1$
            }
            else
            {
                text = "МассивДляУдаления = Новый Массив; \n" //$NON-NLS-1$
                    + "Для Каждого " + element + " Из " + parent + " Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + "\tЕсли <?> Тогда\n" //$NON-NLS-1$
                    + "\t\tМассивДляУдаления.Удалить(" + element + ");\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\tКонецЕсли;\n" //$NON-NLS-1$
                    + "КонецЦикла;\n" //$NON-NLS-1$
                    + "Для Каждого " + element + " Из МассивДляУдаления Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\t" + parent + ".Удалить(" + element + ");\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + "КонецЦикла;"; //$NON-NLS-1$
            }
            generator("<УдалитьВыбранныеЭлементы>", rating, text, BslAddedWordProposal.Absorb.CONTEXT, -1, false, false); //$NON-NLS-1$
        }

        /** {@code <ОбойтиЭлементы>}. */
        private void iterate(int rating, String parentType)
        {
            String text;
            boolean reopen = false;
            if ("РезультатЗапроса".equals(parentType) && facts.queryTotals() != null) //$NON-NLS-1$
                text = queryResultTraversal(facts.queryTotals());
            else if ("ТабличныйДокумент".equals(parentType)) //$NON-NLS-1$
                text = "Для НомерСтроки = 1 По " + parent + ".ВысотаТаблицы Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\tДля НомерКолонки = 1 По " + parent + ".ШиринаТаблицы Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\t\tЯчейка = " + parent + ".Область(НомерСтроки, НомерКолонки);\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\t\t<?>\n" //$NON-NLS-1$
                    + "\tКонецЦикла;\n" //$NON-NLS-1$
                    + "КонецЦикла;"; //$NON-NLS-1$
            else if ("ТекстовыйДокумент".equals(parentType)) //$NON-NLS-1$
                text = "Для НомерСтроки = 1 По " + parent + ".КоличествоСтрок() Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "\tСтрока = " + parent + ".ПолучитьСтроку(НомерСтроки);\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + "КонецЦикла;"; //$NON-NLS-1$
            else
            {
                text = "Для Каждого <?> Из " + parent + " Цикл\nКонецЦикла;"; //$NON-NLS-1$ //$NON-NLS-2$
                reopen = true;
            }
            generator("<ОбойтиЭлементы>", rating, text, BslAddedWordProposal.Absorb.CONTEXT, -1, reopen, false); //$NON-NLS-1$
        }

        /**
         * Обход результата запроса по группировкам итогов: уровень на каждую колонку {@code ИТОГИ ПО}, последний —
         * детальные записи. Отступ вложенных уровней — табуляции (отступ строки добавляет вставка, как форматирование ИР).
         */
        private String queryResultTraversal(List<String> totals)
        {
            String result = NESTED_SELECTION;
            String previousName = parent;
            for (int level = 0; level <= totals.size(); level++)
            {
                String grouping;
                String name;
                if (level == totals.size())
                {
                    grouping = ""; //$NON-NLS-1$
                    name = "ВыборкаДетальные"; //$NON-NLS-1$
                }
                else
                {
                    String column = titleCase(totals.get(level));
                    name = "Выборка" + column; //$NON-NLS-1$
                    grouping = "\"" + column + "\""; //$NON-NLS-1$ //$NON-NLS-2$
                }
                String shift = "\t".repeat(level); //$NON-NLS-1$
                String levelText = name + " = " + previousName + ".Выбрать(ОбходРезультатаЗапроса.ПоГруппировкам, " //$NON-NLS-1$ //$NON-NLS-2$
                    + grouping + ");\n" //$NON-NLS-1$
                    + shift + "Пока " + name + ".Следующий() Цикл\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + shift + "\t" + NESTED_SELECTION + "\n" //$NON-NLS-1$ //$NON-NLS-2$
                    + shift + "КонецЦикла;"; //$NON-NLS-1$
                result = result.replace(NESTED_SELECTION, levelText);
                previousName = name;
            }
            return result.replace(NESTED_SELECTION, "<?>"); //$NON-NLS-1$
        }

        private static final String NESTED_SELECTION = "<ВложеннаяВыборка>"; //$NON-NLS-1$

        /** {@code ТРег}: первая буква каждого слова прописная, остальные строчные. */
        private static String titleCase(String text)
        {
            StringBuilder result = new StringBuilder(text.length());
            boolean wordStart = true;
            for (int i = 0; i < text.length(); i++)
            {
                char c = text.charAt(i);
                result.append(wordStart ? Character.toUpperCase(c) : Character.toLowerCase(c));
                wordStart = !Character.isLetterOrDigit(c);
            }
            return result.toString();
        }

        /** {@code <ПоследнийЭлемент>}. */
        private void lastElement(int rating)
        {
            boolean bound = words.containsKey("вграница"); //$NON-NLS-1$
            String text = parent + "[" + parent + "." + (bound ? "ВГраница()" : "Количество() - 1") + "]"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
            generator("<ПоследнийЭлемент>", rating, text, BslAddedWordProposal.Absorb.CONTEXT, -1, false, false); //$NON-NLS-1$
        }

        /** {@code <УдалитьИзКоллекции>}: {@code ТипЗначения} строки слова — тип строки контекста (родителя). */
        private void removeFromCollection(int rating, String parentType)
        {
            String text = "СтрокаДереваЗначений".equals(parentType) //$NON-NLS-1$
                ? parent + ".Родитель.Строки.Удалить(" + parent + ");" //$NON-NLS-1$ //$NON-NLS-2$
                : parent + ".Владелец().Удалить(" + parent + ");"; //$NON-NLS-1$ //$NON-NLS-2$
            generator("<УдалитьИзКоллекции>", rating, text, BslAddedWordProposal.Absorb.CONTEXT, -1, false, false); //$NON-NLS-1$
        }

        /** {@code <НайтиДобавитьСтроку>}. */
        private void findOrAddRow(int rating)
        {
            String filter = newVariableName("Отбор"); //$NON-NLS-1$
            String found = newVariableName("Найденные"); //$NON-NLS-1$
            String row = newVariableName("Строка"); //$NON-NLS-1$
            String text = filter + " = Новый Структура(\"<?>\", );\n" //$NON-NLS-1$
                + found + " = " + parent + ".НайтиСтроки(" + filter + ");\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "Если " + found + ".Количество() > 0 Тогда\n" //$NON-NLS-1$ //$NON-NLS-2$
                + "\t" + row + " = " + found + "[0];\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "Иначе\n" //$NON-NLS-1$
                + "\t" + row + " = " + parent + ".Добавить();\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "\tЗаполнитьЗначенияСвойств(" + row + ", " + filter + ");\n" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "КонецЕсли;\n"; //$NON-NLS-1$
            generator("<НайтиДобавитьСтроку>", rating, text, BslAddedWordProposal.Absorb.CONTEXT, -1, true, false); //$NON-NLS-1$
        }

        /** {@code <СоздатьПеременные>}: переменная на каждый ключ структуры. */
        private void createVariablesFromStructure(int rating)
        {
            List<String> keys = new ArrayList<>();
            for (Word word : words.values())
            {
                if (!word.method() && !added.containsKey(word.key()))
                    keys.add(word.name());
            }
            keys.sort(String.CASE_INSENSITIVE_ORDER);
            List<String> lines = new ArrayList<>();
            for (String key : keys)
                lines.add(key + " = " + parent + "." + key + ";"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            generator("<СоздатьПеременные>", rating, String.join("\n", lines), BslAddedWordProposal.Absorb.CONTEXT, -1, //$NON-NLS-1$ //$NON-NLS-2$
                false, false);
        }

        // ---- Вспомогательное -------------------------------------------------------------------------

        private boolean isMethod(String key)
        {
            Word word = words.get(key);
            return word != null && word.method() && !added.containsKey(key);
        }

        /** Метод платформы ({@code Определение = Предопределенный}). */
        private boolean isPlatformMethod(String key)
        {
            ICompletionProposal proposal = proposals.get(key);
            return isMethod(key) && proposal != null
                && proposalInfo(proposal) instanceof com._1c.g5.v8.dt.mcore.Method method
                && BslModuleSpellCheckHook.isPlatformElement(method);
        }

        /** В списке есть слово метаданных ({@code Определение = "Метаданные"}). */
        private boolean hasProjectMember()
        {
            for (ICompletionProposal proposal : list)
            {
                if (proposalInfo(proposal) instanceof EObject element && !BslModuleSpellCheckHook.isPlatformElement(element))
                    return true;
            }
            return false;
        }

        private String lineText(int number)
        {
            try
            {
                IRegion info = document.getLineInformation(number);
                return document.get(info.getOffset(), info.getLength());
            }
            catch (Exception e)
            {
                return ""; //$NON-NLS-1$
            }
        }

        /** {@code ЛиСтрокаКодаСВыражениями} встроенного языка. */
        private static boolean hasExpressions(String text)
        {
            String clean = lower(text.stripLeading());
            return !clean.equals("если ложь") && !clean.equals("если истина") && !clean.equals("исключение") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                && !clean.equals("попытка") && !clean.equals("конеццикла;") && !clean.equals("конецесли;") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                && !clean.equals("конецпопытки;") && !left(clean, 2).equals("//") //$NON-NLS-1$ //$NON-NLS-2$
                // Как в ИР: два символа сравниваются с одним — отсекается только строка «#»
                && !left(clean, 2).equals("#"); //$NON-NLS-1$
        }

        /** {@code КопируемыйОператорСравненияДляБулеваОператора}. */
        private static String copyOperator(String firstWordLower)
        {
            if ("или".equals(firstWordLower)) //$NON-NLS-1$
                return "="; //$NON-NLS-1$
            if ("и".equals(firstWordLower)) //$NON-NLS-1$
                return "<>"; //$NON-NLS-1$
            return ""; //$NON-NLS-1$
        }

        /** {@code ПредшествующийТокен} по тексту перед выражением (хвост из цифр отрезается). */
        private static String tokenOf(String preceding)
        {
            int end = preceding.length();
            while (end > 0 && Character.isDigit(preceding.charAt(end - 1)))
                end--;
            String text = stripEnd(preceding.substring(0, end));
            if (text.endsWith("<>") || text.endsWith("//")) //$NON-NLS-1$ //$NON-NLS-2$
                return text.substring(text.length() - 2);
            return text.isEmpty() ? "" : text.substring(text.length() - 1); //$NON-NLS-1$
        }

        private static boolean isEnumManager(String typeLower, String enumLower)
        {
            String compact = typeLower.replace(" ", ""); //$NON-NLS-1$ //$NON-NLS-2$
            return compact.equals(enumLower) || compact.equals("перечисление" + enumLower) //$NON-NLS-1$
                || compact.equals("перечисление" + enumLower + "менеджер"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static boolean in(String value, String... options)
        {
            for (String option : options)
            {
                if (option.equals(value))
                    return true;
            }
            return false;
        }

        private static boolean containsAny(String text, String chars)
        {
            for (int i = 0; i < chars.length(); i++)
            {
                if (text.indexOf(chars.charAt(i)) >= 0)
                    return true;
            }
            return false;
        }

        private static String leadingWhitespace(String text)
        {
            int i = 0;
            while (i < text.length() && Character.isWhitespace(text.charAt(i)))
                i++;
            return text.substring(0, i);
        }

        /** {@code ПервыйФрагментЛкс(Текст, Разделитель)}: до первого вхождения или весь текст. */
        private static String firstFragmentText(String text, String separator)
        {
            int index = separator.isEmpty() ? -1 : text.indexOf(separator);
            return index >= 0 ? text.substring(0, index) : text;
        }

        /** {@code ТекстБезПервогоФрагментаЛкс}: после первого вхождения; нет — пусто. */
        private static String textAfterFirst(String text, String separator)
        {
            if (separator.isEmpty())
                return text;
            int index = text.indexOf(separator);
            return index >= 0 ? text.substring(index + separator.length()) : ""; //$NON-NLS-1$
        }

        /** {@code ТекстБезПоследнегоФрагментаЛкс(Текст, Маркер)}: до последнего вхождения; нет — пусто. */
        private static String withoutLastMarker(String text, String marker)
        {
            int index = text.lastIndexOf(marker);
            return index >= 0 ? text.substring(0, index) : ""; //$NON-NLS-1$
        }

        /** {@code ТекстМеждуМаркерамиЛкс(…, Ложь, ВключатьМаркеры)}: нет любого маркера — {@code null}. */
        private static String textBetween(String text, String start, String end, boolean includeMarkers)
        {
            int startIndex = text.indexOf(start);
            if (startIndex < 0)
                return null;
            String rest = text.substring(startIndex + start.length());
            int endIndex = rest.indexOf(end);
            if (endIndex < 0)
                return null;
            return includeMarkers ? start + rest.substring(0, endIndex + end.length()) : rest.substring(0, endIndex);
        }

        private static boolean endsWithIgnoreCase(String text, String suffix)
        {
            return text.length() >= suffix.length()
                && text.regionMatches(true, text.length() - suffix.length(), suffix, 0, suffix.length());
        }
    }

    /** Слова списка по имени в нижнем регистре; первое вхождение имени побеждает. */
    private static Map<String, Word> words(ICompletionProposal[] list, Map<String, List<String>> variableTypes,
        Map<String, String> predefinedTypes, String statisticsContext)
    {
        Map<String, Word> words = new LinkedHashMap<>();
        for (ICompletionProposal proposal : list)
        {
            if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal added
                && added.isGhostMember())
                continue;
            String name = SmartContentAssistProcessor.filterMatchName(proposal);
            String key = lower(name);
            if (key.isEmpty() || words.containsKey(key))
                continue;
            List<String> local = variableTypes.get(key);
            boolean method = isChoiceMethod(statisticsContext, proposal);
            // Значения, которые EDT подставила под ожидаемый тип места, — слова этого места, как локальные
            boolean placeValue = predefinedTypeIn(proposal, predefinedTypes) != null;
            List<String> types = local != null ? local : proposalTypes(proposal, predefinedTypes);
            words.put(key, new Word(key, name, types, method, local != null || placeValue));
        }
        return words;
    }

    /** Типы строки списка: свойство и метод платформы — из модели, остальное — из подписи строки. */
    private static List<String> proposalTypes(ICompletionProposal proposal, Map<String, String> predefinedTypes)
    {
        if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal added
            && added.isGhostMember())
            return added.getInferredTypes();
        String contextType = predefinedTypeIn(proposal, predefinedTypes);
        if (contextType != null)
            return new ArrayList<>(List.of(contextType));
        Object info = proposalInfo(proposal);
        if (info instanceof Property property && !property.eIsProxy())
            return matchingTypeNames(property.getTypes());
        if (info instanceof com._1c.g5.v8.dt.mcore.Method method && !method.eIsProxy()
            && !method.getRetValType().isEmpty())
            return matchingTypeNames(method.getRetValType());
        String predefinedType = SmartCompletionProposal.predefinedValueType(proposal);
        if (predefinedType != null)
            return new ArrayList<>(List.of(predefinedType));
        return displayTypes(proposal.getDisplayString());
    }

    /** Условия ветки «Левая часть присвоения» из ИР, включая доступность свойства для записи. */
    static boolean canInsertAssignment(IDocument document, int caret, ICompletionProposal proposal)
        throws Exception
    {
        long started = System.nanoTime();
        String source = "context";
        boolean allowed = false;
        try
        {
            Context context = contextAt(document, caret);
            if (context == null || insideExpression(context, null)
                || SmartContentAssistProcessor.isCommentAssistContext(document, caret)
                || SmartContentAssistProcessor.isStringLiteralAssistContext(document, caret))
                return false;
            if (proposal instanceof BslAddedWordProposal added)
            {
                source = "added-word";
                allowed = added.isGhostMember() && !added.isMethod()
                    && assignmentValueType(added.getInferredTypes());
                return allowed;
            }
            Snapshot snapshot = active;
            if (snapshot == null || !snapshot.context().sameAs(context))
            {
                source = "snapshot-missing";
                return false;
            }
            Boolean ready = snapshot.assignmentAllowed().get(SmartContentAssistProcessor.unwrapProposal(proposal));
            source = ready == null ? "proposal-not-prepared" : "snapshot";
            allowed = Boolean.TRUE.equals(ready);
            return allowed;
        }
        finally
        {
        }
    }

    /** Решения для вставки готовятся в уже открытом фоновом чтении, вместе с премиями. */
    private static void prepareAssignmentDecisions(Context context, ICompletionProposal[] list,
        XtextResource resource, Map<ICompletionProposal, Boolean> result)
    {
        long started = System.nanoTime();
        try
        {
            if (Display.getCurrent() != null || insideExpression(context, null)
                || SmartContentAssistProcessor.isCommentAssistContext(context.document(), context.caret())
                || SmartContentAssistProcessor.isStringLiteralAssistContext(context.document(), context.caret()))
                return;
            for (ICompletionProposal proposal : list)
            {
                if (!context.sameAs(requested))
                    return;
                ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
                result.put(raw, assignmentAllowedInModel(context, raw, resource));
            }
        }
        finally
        {
        }
    }

    private static boolean assignmentAllowedInModel(Context context, ICompletionProposal proposal,
        XtextResource resource)
    {
        int caret = context.caret();
        Object info = statisticsFeature(proposalInfo(proposal));
        FunctionReturnTypes.VariableTarget target = FunctionReturnTypes.variableTargetOf(info);
        if (resource == null)
            return false;
        Object feature = target != null && target.fragment() != null
            && resource.getURI().trimFragment().equals(target.module())
                ? resource.getEObject(target.fragment()) : info;
        List<TypeItem> types;
        if (feature instanceof Property property && !property.eIsProxy())
        {
            if (!property.isWritable())
                return false;
            types = new ArrayList<>(property.getTypes());
        }
        else if (feature instanceof Variable variable && !variable.eIsProxy())
            types = variableTypeItemsAt(variable, caret, environmentsOf(resource, variable));
        else
            return false;
        List<String> names = matchingTypeNames(types);
        if (names.size() == 1 && "Неопределено".equalsIgnoreCase(names.get(0))) //$NON-NLS-1$
        {
            List<TypeItem> parents = context.parent().isEmpty() ? List.of()
                : expressionTypeItems(resource, context.start(), context.anchor() - 1);
            Set<String> dynamicRows = Set.of("строкатаблицызначений", "строкадеревазначений", //$NON-NLS-1$ //$NON-NLS-2$
                "данныеформыэлементдерева", "данныеформыэлементколлекции", //$NON-NLS-1$ //$NON-NLS-2$
                "данныеформыструктура", "данныеформыструктурасколлекцией"); //$NON-NLS-1$ //$NON-NLS-2$
            if (matchingTypeNames(parents).stream().noneMatch(name -> dynamicRows.contains(lower(name))))
                return false;
        }
        if (assignmentValueType(names))
            return true;
        for (TypeItem item : types)
        {
            Type type = resolveType(resource, item);
            if (type != null && type.isSysEnum())
                return true;
        }
        return false;
    }

    private static boolean assignmentValueType(List<String> types)
    {
        for (String type : types)
        {
            String name = lower(type);
            if (PRIMITIVE_TYPES.contains(name) || name.contains("ссылка.")) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    private static Object proposalInfo(ICompletionProposal proposal)
    {
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        return raw instanceof ConfigurableCompletionProposal configurable
            ? Global.getField(configurable, "additionalProposalInfo") : null; //$NON-NLS-1$
    }

    /** {@code Имя(…) : <А, Б> ~ Родитель} → {@code [А, Б]}; {@code ?} отбрасывается. */
    private static List<String> displayTypes(String display)
    {
        List<String> types = new ArrayList<>();
        if (display == null)
            return types;
        int owner = display.indexOf(" ~ "); //$NON-NLS-1$
        String head = owner >= 0 ? display.substring(0, owner) : display;
        int colon = head.lastIndexOf(" : "); //$NON-NLS-1$
        if (colon < 0 || head.lastIndexOf(')') > colon)
            return types;
        return splitTypeText(head.substring(colon + 3));
    }

    /** Внешние типы разделены «|»; запятые после «из» относятся к элементам коллекции. */
    private static List<String> splitTypeText(String text)
    {
        List<String> types = new ArrayList<>();
        text = text.trim();
        if (text.startsWith("<") && text.endsWith(">")) //$NON-NLS-1$ //$NON-NLS-2$
            text = text.substring(1, text.length() - 1);
        String separator = text.contains(" из ") || text.indexOf('|') >= 0 ? "\\|" : ","; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        for (String part : text.split(separator))
        {
            String type = part.trim();
            if (!type.isEmpty() && !FunctionReturnTypes.UNKNOWN.equals(type))
                types.add(type);
        }
        return types;
    }

    /** Обобщённый приёмник принимает типизированную коллекцию, обратное совпадение не доказано. */
    private static boolean compatibleType(String actual, String expected)
    {
        actual = lower(actual.trim());
        expected = lower(expected.trim());
        if (actual.equals(expected))
            return true;
        int actualElements = actual.indexOf(" из "); //$NON-NLS-1$
        int expectedElements = expected.indexOf(" из "); //$NON-NLS-1$
        if (actualElements < 0)
            return false;
        String expectedCollection = expectedElements < 0 ? expected : expected.substring(0, expectedElements);
        if (!actual.substring(0, actualElements).equals(expectedCollection))
            return false;
        if (expectedElements < 0)
            return true;
        List<String> accepted = List.of(expected.substring(expectedElements + 4).split(",\\s*")); //$NON-NLS-1$
        for (String element : actual.substring(actualElements + 4).split(",\\s*")) //$NON-NLS-1$
        {
            if (accepted.stream().noneMatch(type -> compatibleType(element, type)))
                return false;
        }
        return true;
    }

    /** Имена с элементами коллекций вычисляются при чтении модели, до оформления списка в UI. */
    private static List<String> matchingTypeNames(List<TypeItem> items)
    {
        List<String> names = new ArrayList<>();
        for (TypeItem item : items)
        {
            String name = FunctionReturnTypes.typeName(item);
            if (name != null && !name.isEmpty() && !containsIgnoreCase(names, name))
                names.add(name);
        }
        return List.copyOf(names);
    }

    /**
     * Ресурс модуля на время чтения модели: через него загружаются ссылки на типы, ещё не загруженные
     * (типы параметров платформенных методов ссылаются на платформенные типы другого ресурса).
     */
    private static final ThreadLocal<org.eclipse.emf.ecore.resource.Resource> READ_RESOURCE = new ThreadLocal<>();

    private static String typeName(TypeItem item)
    {
        if (item != null && item.eIsProxy() && READ_RESOURCE.get() != null)
        {
            EObject resolved = ForeignModuleModel.resolveForHint(item, READ_RESOURCE.get());
            if (resolved instanceof TypeItem loaded)
                item = loaded;
        }
        if (item == null || item.eIsProxy())
            return ""; //$NON-NLS-1$
        EObject object = item;
        String name = object instanceof DuallyNamedElement dually && dually.getNameRu() != null
            && !dually.getNameRu().isEmpty() ? dually.getNameRu() : item.getName();
        return name != null ? SmartContentAssistProcessor.localizeAssistTypeSegment(name) : ""; //$NON-NLS-1$
    }

    /** Порядок только для показа: общий с подсказками и полями типа, без смены главного типа в Facts. */
    static List<String> displayTypeNames(List<TypeItem> items, XtextResource resource)
    {
        EObject root = BslNodeLookup.rootAst(resource);
        int[] order = items.size() >= 2 && root != null
            ? TypeDescriptionPresentationHook.displayOrder(items, root) : null;
        List<TypeItem> ordered = items;
        if (order != null)
        {
            ordered = new ArrayList<>(items.size());
            for (int index : order)
                ordered.add(items.get(index));
        }
        List<String> names = new ArrayList<>();
        for (TypeItem item : ordered)
        {
            // Только подпись: Facts и сравнение типов по-прежнему используют базовые имена.
            String name = FunctionReturnTypes.typeName(item);
            if (name != null && !name.isEmpty() && !containsIgnoreCase(names, name))
                names.add(name);
        }
        return names;
    }

    private static List<String> typeNames(List<TypeItem> items)
    {
        List<String> names = new ArrayList<>();
        if (items == null)
            return names;
        for (TypeItem item : items)
        {
            String name = typeName(item);
            if (!name.isEmpty() && !containsIgnoreCase(names, name))
                names.add(name);
        }
        return names;
    }

    /** Тип по имени — в список ожидаемых типов (дальше типы сравниваются только по именам). */
    private static void addTypeByName(List<TypeItem> types, String name)
    {
        types.add(namedType(name));
    }

    private static TypeItem namedType(String name)
    {
        Type type = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createType();
        type.setName(name);
        type.setNameRu(name);
        return type;
    }

    /** Правила имён без метаданных: платформенный тип с тем же именем, что у переменной. */
    private static final TypeNameFromVariableName.Catalog NAME_CATALOG = new TypeNameFromVariableName.Catalog(null,
        null, BslExpectedTypePremiums::platformTypeName);

    private static String platformTypeName(String name)
    {
        try
        {
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM,
                Version.LATEST);
            return provider != null && provider.getEObjectDescription(name) != null ? name : null;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------
    // Статистика выбора слов
    // ------------------------------------------------------------------------------------------

    private static final Map<ContentAssistant, ChoiceListener> CHOICE_LISTENERS = new WeakHashMap<>();

    /** Запись выбора слов окна {@code assistant} в статистику (UI-поток). */
    static void installChoiceListener(ContentAssistant assistant)
    {
        if (assistant == null || CHOICE_LISTENERS.containsKey(assistant))
            return;
        ChoiceListener listener = new ChoiceListener();
        CHOICE_LISTENERS.put(assistant, listener);
        assistant.addCompletionListener(listener);
    }

    static void uninstallChoiceListener(ContentAssistant assistant)
    {
        ChoiceListener listener = assistant != null ? CHOICE_LISTENERS.remove(assistant) : null;
        if (listener != null)
            assistant.removeCompletionListener(listener);
    }

    /** {@code ОбновитьСтатистикуВыбораВСтрокеСлова} при вставке слова из списка. */
    private static final class ChoiceListener implements ICompletionListener, ICompletionListenerExtension2
    {
        @Override
        public void assistSessionStarted(ContentAssistEvent event)
        {
            captureAssistSelection(ContentAssistSessionReloader.getActiveViewer());
        }

        @Override
        public void assistSessionEnded(ContentAssistEvent event)
        {
        }

        @Override
        public void selectionChanged(ICompletionProposal proposal, boolean smartToggle)
        {
        }

        @Override
        public void applied(ICompletionProposal proposal)
        {
            try
            {
                BslQueryLiteralSupport.QueryChoice query = proposal != null ? BslQueryLiteralSupport.choiceOf(proposal) : null;
                if (query != null)
                {
                    recordQueryChoice(proposal, query);
                    return;
                }
                Snapshot snapshot = active;
                if (snapshot == null || snapshot.scene().statisticsContext() == null || proposal == null)
                    return;
                // ИР ОбновитьСтатистикуВыбораВСтрокеСлова: выбор внутри комментария не учитывается
                if (SmartContentAssistProcessor.isCommentAssistContext(snapshot.context().document(),
                    snapshot.context().caret()))
                {
                    return;
                }
                // Копии строк и <СоздатьПеременную> в статистику не идут. Генератор после «Новый»
                // относится к списку имён типов, остальные конструкции — к глобальному контексту.
                if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof BslAddedWordProposal word)
                {
                    if (word.isStatistical() || word.isProjectWord() && snapshot.project() == null)
                        return;
                    String context = snapshot.scene().statisticsContext();
                    if (!TYPE_NAME_CONTEXT.equals(context))
                        context = GLOBAL_CONTEXT;
                    ChoiceStatistics.record(word.isProjectWord() ? snapshot.project() : null, context,
                        word.getWord(), word.isMethod(), choiceWithoutValue(word, null, context, word.getWord(), false),
                        MODULE_LANGUAGE);
                    return;
                }
                Object info = proposalInfo(proposal);
                // Локальные переменные в статистику не идут
                if (FunctionReturnTypes.variableTargetOf(info) != null)
                    return;
                String word = SmartContentAssistProcessor.filterMatchName(proposal);
                if (word.isEmpty())
                    return;
                // Конструкции и литералы — в глобальный контекст
                String context = statisticsContextForChoice(snapshot.scene().statisticsContext(), proposal);
                boolean method = isChoiceMethod(context, proposal);
                Object feature = statisticsFeature(info);
                PlatformChoiceMembers members = platformChoiceMembers(context);
                List<String> parentTypes = snapshot.scene().facts() != null ? snapshot.scene().facts().parentTypes() : List.of();
                PlatformChoiceMembers parentMembers = members != null || parentTypes.isEmpty() ? members
                    : platformChoiceMembers(parentTypes.get(0));
                boolean dynamic = isDynamicChoice(parentMembers, word, method)
                    && !(context.startsWith("Форма.") && parentMembers.formCollection()); //$NON-NLS-1$
                boolean projectWord = isProjectChoice(context, word, method, members,
                    isKnownPlatformChoice(context, word, method)
                        || isPlatformWord(proposal, feature, snapshot.scene().predefinedTypes()));
                if (dynamic)
                    return;
                // Без проекта слову проекта места нет: в таблицу рабочей области оно не пишется
                if (projectWord && snapshot.project() == null)
                    return;
                boolean typeLiteral = TYPE_LITERAL.matcher(snapshot.context().preceding()).find();
                boolean withoutValue = choiceWithoutValue(proposal, feature, context, word, typeLiteral);
                ChoiceStatistics.record(projectWord ? snapshot.project() : null, context, word, method, withoutValue,
                    MODULE_LANGUAGE);
            }
            catch (RuntimeException e)
            {
            }
        }

        /** Слово языка запросов: своя таблица языка, деление на платформу и проект — {@link BslQueryLiteralSupport#choiceOf}. */
        private static void recordQueryChoice(ICompletionProposal proposal, BslQueryLiteralSupport.QueryChoice query)
        {
            String word = SmartContentAssistProcessor.filterMatchName(proposal);
            if (word.isEmpty())
                return;
            boolean method = IrBslExpressionHtmlSupport.KIND_METHOD.equals(
                BslCompletionSideHintResolver.resolveElementKind(proposal));
            boolean projectWord = query.context().indexOf('.') >= 0 || !query.platformWord();
            if (projectWord && query.project() == null)
                return;
            // Без значения — ключевые слова: слово платформы, не функция
            ChoiceStatistics.record(projectWord ? query.project() : null, query.context(), word, method,
                query.platformWord() && !method, QUERY_LANGUAGE);
        }
    }

    /** После «Новый» варианты «Тип» и «Тип(…)» обозначают одно имя типа. */
    private static boolean isChoiceMethod(String context, ICompletionProposal proposal)
    {
        return !TYPE_NAME_CONTEXT.equals(context) && IrBslExpressionHtmlSupport.KIND_METHOD.equals(
            BslCompletionSideHintResolver.resolveElementKind(proposal));
    }

    /** Признак слова для статистики. Не зависит от того, удалось ли определить тип результата. */
    private static boolean choiceWithoutValue(ICompletionProposal proposal, Object feature, String context, String word,
        boolean typeLiteral)
    {
        if (typeLiteral || TYPE_NAME_CONTEXT.equals(context))
            return true;
        if (isBslValueLiteral(word))
            return false;
        if (proposal instanceof BslAddedWordProposal added)
            return added.isWithoutValue();
        if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method method && !method.eIsProxy())
            return !(method instanceof com._1c.g5.v8.dt.bsl.model.Function);
        if (feature instanceof com._1c.g5.v8.dt.mcore.Method method && !method.eIsProxy())
            return !method.isRetVal();
        return SmartContentAssistProcessor.isKeywordProposal(proposal);
    }

    private static boolean isBslValueLiteral(String word)
    {
        return switch (lower(word))
        {
            case "неопределено", "undefined", "null", "истина", "true", "ложь", "false" -> true; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$
            default -> false;
        };
    }

    /** Обёртки EDT сохраняют исходный элемент; сами обёртки не принадлежат описанию платформы. */
    private static Object statisticsFeature(Object info)
    {
        if (info instanceof FeatureEntry entry)
            return statisticsFeature(entry.getFeature());
        if (info instanceof ParamSet set)
            return statisticsFeature(set.eContainer());
        if (info instanceof ProposalElement element)
        {
            for (EObject item : element.getList())
            {
                Object feature = statisticsFeature(item);
                if (feature instanceof Property || feature instanceof com._1c.g5.v8.dt.mcore.Method
                    || feature instanceof com._1c.g5.v8.dt.bsl.model.Method)
                    return feature;
            }
        }
        return info;
    }

    /** У составных проектных контекстов стандартные члены принадлежат общему типу платформы. */
    private static String statisticsContextForChoice(String context, ICompletionProposal proposal)
    {
        if (context == null || context.indexOf('.') < 0)
            return context;
        Object info = statisticsFeature(proposalInfo(proposal));
        if (!(info instanceof EObject feature) || feature.eIsProxy()
            || !BslModuleSpellCheckHook.isPlatformElement(feature)
            || feature instanceof Property property && property.isDependsOnMetadata())
            return context;
        Type owner = EcoreUtil2.getContainerOfType(feature, Type.class);
        String name = owner != null ? typeName(owner) : null;
        return name != null && platformChoiceMembers(name) != null ? name : context;
    }

    /** Только имена: модель платформы не переносится из фонового расчёта в UI. */
    private record PlatformChoiceMembers(Set<String> properties, Set<String> methods, boolean dynamicProperties,
        boolean formCollection)
    {
        boolean contains(String word, boolean method)
        {
            return (method ? methods : properties).contains(lower(word));
        }
    }

    private static final Map<String, PlatformChoiceMembers> PLATFORM_CHOICE_MEMBERS = new HashMap<>();

    private static synchronized PlatformChoiceMembers platformChoiceMembers(String context)
    {
        if (context == null || context.indexOf('.') >= 0 || GLOBAL_CONTEXT.equals(context)
            || TYPE_NAME_CONTEXT.equals(context))
            return null;
        String name = firstFragment(firstFragment(context, ' '), '[');
        String key = lower(name);
        PlatformChoiceMembers cached = PLATFORM_CHOICE_MEMBERS.get(key);
        if (cached != null)
            return cached;
        IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, Version.LATEST);
        var description = provider != null ? provider.getEObjectDescription(name) : null;
        if (description == null)
            return null;
        EObject resolved = EcoreUtil.resolve(description.getEObjectOrProxy(), new ResourceSetImpl());
        if (!(resolved instanceof Type type) || type.eIsProxy() || type.getContextDef() == null)
            return null;
        Set<String> properties = new HashSet<>();
        Set<String> methods = new HashSet<>();
        for (Property property : type.getContextDef().allProperties())
        {
            // В описании EDT у FieldName пропущен dependsOnMetadata, но это шаблон поля выборки.
            if (!property.isDependsOnMetadata()
                && !("QueryResultSelection".equals(type.getName()) && "FieldName".equals(property.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                properties.add(lower(nullToEmpty(property.getName())));
                properties.add(lower(nullToEmpty(property.getNameRu())));
            }
        }
        for (com._1c.g5.v8.dt.mcore.Method method : type.getContextDef().allMethods())
        {
            methods.add(lower(nullToEmpty(method.getName())));
            methods.add(lower(nullToEmpty(method.getNameRu())));
        }
        // Имена объектов конфигурации поставляет EDT по метаданным. Остальные свойства сверх
        // описания платформы — поля конкретного значения (включая FieldName без dependsOnMetadata).
        boolean metadata = DynamicFeatureAccessComputer.DynamicPropertyTypeNameMapper.INSTANCE
            .getDynamicPropertyTypeNameMapping().containsKey(type.getName());
        boolean formCollection = Set.of("FormAllItems", "FormItems", "FormCommands").contains(type.getName()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        PlatformChoiceMembers result = new PlatformChoiceMembers(Set.copyOf(properties), Set.copyOf(methods), !metadata,
            formCollection);
        PLATFORM_CHOICE_MEMBERS.put(key, result);
        return result;
    }

    private static boolean isDynamicChoice(PlatformChoiceMembers members, String word, boolean method)
    {
        return !method && members != null && members.dynamicProperties() && !members.contains(word, false);
    }

    private static boolean isProjectChoice(String context, String word, boolean method, PlatformChoiceMembers members,
        boolean platformWord)
    {
        return !"Метаданные".equals(context) && (context.indexOf('.') >= 0 //$NON-NLS-1$
            || !(members != null && members.contains(word, method)) && !platformWord);
    }

    /** Проверяется и для новых выборов, и для ранее сохранённых строк без объекта предложения EDT. */
    private static boolean isKnownPlatformChoice(String context, String word, boolean method)
    {
        if (TYPE_NAME_CONTEXT.equals(context))
            return !method && (platformTypeName(word) != null || MdTypeMapping.isKnownMdRootType(word));
        if (GLOBAL_CONTEXT.equals(context))
        {
            // Имена типов (в том числе шаблонных и наборов типов) EDT предлагает без типа значения.
            if (!method && (platformTypeName(word) != null || MdTypeMapping.isKnownMdRootType(word)))
                return true;
            IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(
                method ? McorePackage.Literals.METHOD : McorePackage.Literals.PROPERTY, Version.LATEST);
            return provider != null && provider.getEObjectDescription(word) != null;
        }
        if ("Метаданные".equals(context)) //$NON-NLS-1$
            return true;
        PlatformChoiceMembers members = platformChoiceMembers(context);
        return members != null && members.contains(word, method);
    }

    /**
     * Слово описано в платформе: элемент описания платформы, ключевое слово, шаблон или значение системного
     * перечисления. Остальное (метаданные, методы модулей, колонки, предопределённые значения) — слово проекта.
     */
    private static boolean isPlatformWord(ICompletionProposal proposal, Object info, Map<String, String> predefinedTypes)
    {
        if (info instanceof EObject element)
            return BslModuleSpellCheckHook.isPlatformElement(element);
        if (info != null)
            return false;
        if (SmartContentAssistProcessor.isKeywordProposal(proposal)
            || SmartContentAssistProcessor.isTemplateProposal(proposal))
            return true;
        String valueType = predefinedTypeIn(proposal, predefinedTypes);
        if (valueType == null)
            valueType = SmartCompletionProposal.predefinedValueType(proposal);
        return valueType != null && valueType.indexOf('.') < 0;
    }

    /**
     * Статистика выбора слов: платформенная (на рабочую область, в каталоге состояния плагина) и
     * проектная (слова метаданных проекта, в рабочем каталоге проекта). Ключ строки — контекст, слово,
     * метод ли, без значения ли и язык ({@code ЯзыкПрограммы} ИР); вес — число выборов.
     */
    private static final class ChoiceStatistics
    {
        private static final String FILE_NAME = "assist-choice-statistics.tsv"; //$NON-NLS-1$
        private static final String FORMAT_MARKER = "# comfort-choice-statistics: 3"; //$NON-NLS-1$
        private static final long SAVE_DELAY_MS = 2000L;
        /**
         * Файл → строки {@code контекст\tслово\tметод\tбезЗначения[\tязык] → вес}; язык модуля не пишется
         * (строки до появления языка — модуль).
         */
        private static final Map<File, Map<String, Integer>> TABLES = new HashMap<>();
        private static final Set<File> DIRTY = new HashSet<>();
        private static Job saveJob;

        /**
         * Веса слов контекста и языка по обеим таблицам: ключ {@code m:}/{@code p:} + имя.
         * «Без значения» описывает выбранное слово. Допустимость слова в текущем месте определяет список предложений.
         */
        static synchronized Map<String, Integer> weights(IProject project, String context, int language)
        {
            Map<String, Integer> result = new HashMap<>();
            boolean typeNames = TYPE_NAME_CONTEXT.equalsIgnoreCase(context);
            for (File file : new File[] { platformFile(), projectFile(project) })
            {
                if (file == null)
                    continue;
                for (Map.Entry<String, Integer> row : table(file).entrySet())
                {
                    String[] parts = row.getKey().split("\t", -1); //$NON-NLS-1$
                    if (parts.length < 4 || !parts[0].equalsIgnoreCase(context) || language(parts) != language)
                        continue;
                    // У старых записей конструктор со скобками мог сохраниться как метод.
                    boolean method = !typeNames && "1".equals(parts[2]); //$NON-NLS-1$
                    result.merge((method ? "m:" : "p:") + lower(parts[1]), row.getValue(), Integer::sum); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
            return result;
        }

        static synchronized void record(IProject project, String context, String word, boolean method,
            boolean withoutValue, int language)
        {
            File file = project != null ? projectFile(project) : platformFile();
            if (file == null)
                return;
            table(file).merge(key(context, word, method, withoutValue, language), 1, Integer::sum);
            DIRTY.add(file);
            scheduleSave();
        }

        /** Тип конкретного элемента уже установлен по модели; переносим только подтверждённые штатные члены. */
        static synchronized void migrateFormContext(IProject project, String previousContext, String context)
        {
            if (previousContext == null || previousContext.equals(context))
                return;
            File source = projectFile(project);
            File target = platformFile();
            PlatformChoiceMembers members = platformChoiceMembers(context);
            if (source == null || target == null || members == null)
                return;
            Map<String, Integer> sourceRows = table(source);
            int moved = 0;
            for (var iterator = sourceRows.entrySet().iterator(); iterator.hasNext();)
            {
                Map.Entry<String, Integer> row = iterator.next();
                String[] parts = row.getKey().split("\t", -1); //$NON-NLS-1$
                if (parts.length < 4 || language(parts) != MODULE_LANGUAGE
                    || !parts[0].equalsIgnoreCase(previousContext) || !members.contains(parts[1], "1".equals(parts[2]))) //$NON-NLS-1$
                    continue;
                String key = context + row.getKey().substring(row.getKey().indexOf('\t'));
                table(target).merge(key, row.getValue(), Integer::sum);
                iterator.remove();
                moved++;
            }
            if (moved > 0)
            {
                DIRTY.add(source);
                DIRTY.add(target);
                scheduleSave();
            }
        }

        private static String key(String context, String word, boolean method, boolean withoutValue, int language)
        {
            String key = context + '\t' + word + '\t' + (method ? '1' : '0') + '\t' + (withoutValue ? '1' : '0');
            return language == MODULE_LANGUAGE ? key : key + '\t' + language;
        }

        private static int language(String[] parts)
        {
            try
            {
                return parts.length > 4 ? Integer.parseInt(parts[4]) : MODULE_LANGUAGE;
            }
            catch (NumberFormatException e)
            {
                return -1;
            }
        }

        /** Файл таблицы: {@code project == null} — платформенная (рабочая область), иначе проектная. */
        static File file(IProject project)
        {
            return project != null ? projectFile(project) : platformFile();
        }

        /** Строки таблицы {@code file} по убыванию веса. */
        static synchronized List<ChoiceRow> rows(File file)
        {
            List<ChoiceRow> result = new ArrayList<>();
            if (file == null || !file.isFile() && !TABLES.containsKey(file))
                return result;
            for (Map.Entry<String, Integer> row : table(file).entrySet())
            {
                String[] parts = row.getKey().split("\t", -1); //$NON-NLS-1$
                if (parts.length < 4)
                    continue;
                result.add(new ChoiceRow(parts[0], parts[1], "1".equals(parts[2]), "1".equals(parts[3]), //$NON-NLS-1$ //$NON-NLS-2$
                    language(parts), row.getValue().intValue()));
            }
            result.sort(Comparator.comparingInt(ChoiceRow::count).reversed());
            return result;
        }

        /** Число выборов строки; {@code count <= 0} — строка удаляется. */
        static synchronized void setCount(File file, ChoiceRow row, int count)
        {
            if (file == null)
                return;
            String key = key(row.context(), row.word(), row.method(), row.withoutValue(), row.language());
            if (count > 0)
                table(file).put(key, Integer.valueOf(count));
            else
                table(file).remove(key);
            DIRTY.add(file);
            scheduleSave();
        }

        static synchronized void reset(File file)
        {
            if (file == null)
                return;
            table(file).clear();
            DIRTY.add(file);
            scheduleSave();
        }

        private static File platformFile()
        {
            Activator activator = Activator.getDefault();
            IPath location = activator != null ? activator.getStateLocation() : null;
            return location != null ? location.append(FILE_NAME).toFile() : null;
        }

        private static File projectFile(IProject project)
        {
            if (project == null || !project.isAccessible())
                return null;
            IPath location = project.getWorkingLocation(Activator.PLUGIN_ID);
            return location != null ? location.append(FILE_NAME).toFile() : null;
        }

        private static Map<String, Integer> table(File file)
        {
            Map<String, Integer> rows = TABLES.get(file);
            if (rows == null)
            {
                // Миграция проекта может загрузить таблицу рабочей области: computeIfAbsent
                // запрещает такую вложенную модификацию той же HashMap.
                rows = load(file);
                TABLES.put(file, rows);
            }
            return rows;
        }

        private static Map<String, Integer> load(File file)
        {
            Map<String, Integer> rows = new HashMap<>();
            if (!file.isFile())
                return rows;
            boolean migrated = false;
            boolean literalsChanged = false;
            try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8))
            {
                String line;
                while ((line = reader.readLine()) != null)
                {
                    if (FORMAT_MARKER.equals(line))
                    {
                        migrated = true;
                        continue;
                    }
                    int tab = line.lastIndexOf('\t');
                    if (tab <= 0)
                        continue;
                    try
                    {
                        int count = Integer.parseInt(line.substring(tab + 1));
                        String savedKey = line.substring(0, tab);
                        String normalizedKey = normalizeValueLiteralKey(savedKey);
                        literalsChanged |= !normalizedKey.equals(savedKey);
                        rows.merge(normalizedKey, count, Integer::sum);
                    }
                    catch (NumberFormatException ignored)
                    {
                        // испорченная строка пропускается
                    }
                }
            }
            catch (IOException e)
            {
                Global.logError(LOG, "загрузка статистики выбора " + file, e); //$NON-NLS-1$
                return rows;
            }
            if (!migrated)
            {
                int previousSize = rows.size();
                rows.keySet().removeIf(key -> {
                    String[] parts = key.split("\t", -1); //$NON-NLS-1$
                    return parts.length >= 4 && language(parts) == MODULE_LANGUAGE
                        && isDynamicChoice(platformChoiceMembers(parts[0]), parts[1], "1".equals(parts[2])); //$NON-NLS-1$
                });
                int removed = previousSize - rows.size();
                File platform = platformFile();
                int moved = 0;
                if (platform != null && !platform.equals(file))
                {
                    for (var iterator = rows.entrySet().iterator(); iterator.hasNext();)
                    {
                        Map.Entry<String, Integer> row = iterator.next();
                        String[] parts = row.getKey().split("\t", -1); //$NON-NLS-1$
                        if (parts.length >= 4 && language(parts) == MODULE_LANGUAGE
                            && isKnownPlatformChoice(parts[0], parts[1], "1".equals(parts[2]))) //$NON-NLS-1$
                        {
                            table(platform).merge(row.getKey(), row.getValue(), Integer::sum);
                            iterator.remove();
                            DIRTY.add(platform);
                            moved++;
                        }
                    }
                }
                DIRTY.add(file);
                scheduleSave();
            }
            if (literalsChanged)
            {
                DIRTY.add(file);
                scheduleSave();
            }
            return rows;
        }

        /** Исправляем старые строки только для однозначных литералов BSL. */
        private static String normalizeValueLiteralKey(String savedKey)
        {
            String[] parts = savedKey.split("\\t", -1); //$NON-NLS-1$
            if (parts.length >= 4 && language(parts) == MODULE_LANGUAGE && GLOBAL_CONTEXT.equalsIgnoreCase(parts[0])
                && "0".equals(parts[2]) && "1".equals(parts[3]) && isBslValueLiteral(parts[1])) //$NON-NLS-1$ //$NON-NLS-2$
            {
                return key(parts[0], parts[1], false, false, MODULE_LANGUAGE);
            }
            return savedKey;
        }

        private static void scheduleSave()
        {
            if (saveJob == null)
            {
                saveJob = new Job("Комфорт: статистика выбора слов") //$NON-NLS-1$
                {
                    @Override
                    protected IStatus run(IProgressMonitor monitor)
                    {
                        save();
                        return Status.OK_STATUS;
                    }
                };
                saveJob.setSystem(true);
            }
            saveJob.schedule(SAVE_DELAY_MS);
        }

        private static synchronized void save()
        {
            for (File file : DIRTY)
            {
                Map<String, Integer> rows = TABLES.get(file);
                if (rows == null)
                    continue;
                try
                {
                    file.getParentFile().mkdirs();
                    try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8))
                    {
                        writer.write(FORMAT_MARKER + '\n');
                        for (Map.Entry<String, Integer> row : rows.entrySet())
                            writer.write(row.getKey() + '\t' + row.getValue() + '\n');
                    }
                }
                catch (IOException e)
                {
                    Global.logError(LOG, "сохранение статистики выбора " + file, e); //$NON-NLS-1$
                }
            }
            DIRTY.clear();
        }
    }

    /** Строка статистики выбора слов: контекст, слово, признаки, язык, вес. */
    private record ChoiceRow(String context, String word, boolean method, boolean withoutValue, int language,
        int count)
    {
        /** Та же строка таблицы (без учёта веса). */
        boolean sameKey(ChoiceRow other)
        {
            return context.equals(other.context) && word.equals(other.word) && method == other.method
                && withoutValue == other.withoutValue && language == other.language;
        }
    }

    /**
     * Окно «Статистика выбора слов автодополнения»: {@code project == null} — часть рабочей области (ссылка
     * на странице «Редактор кода»), иначе — часть проекта (ссылка в свойствах проекта → «Комфорт»).
     */
    static void openChoiceStatistics(Shell parent, IProject project)
    {
        new ChoiceStatisticsDialog(parent, project).open();
    }

    private static final class ChoiceStatisticsDialog extends Dialog
    {
        private static final String SETTINGS_SECTION = "AssistChoiceStatisticsDialog"; //$NON-NLS-1$
        private static final String KEY_COL_ORDER = "columnOrder"; //$NON-NLS-1$
        private static final String KEY_COL_FILL_MODE = "colFillMode"; //$NON-NLS-1$
        private static final int RESET_ID = IDialogConstants.CLIENT_ID + 1;
        private static final int DELETE_ID = IDialogConstants.CLIENT_ID + 2;
        private static final int CONTEXT_COLUMN = 1;
        private static final int COUNT_COLUMN = 5;
        private static final String[] HEADERS = { "Язык", "Контекст", "Слово", "Метод", "Без значения", "Выборов" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        private static final int[] DEFAULT_WIDTHS = { 70, 200, 220, 60, 90, 70 };
        private static final String[] WIDTH_KEYS = { "colLanguage", "colContext", "colWord", "colMethod", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            "colWithoutValue", "colCount" }; //$NON-NLS-1$ //$NON-NLS-2$

        private final IProject project;
        private final File file;
        private TableViewer viewer;
        private Table table;
        private TableColumn[] columns;
        private FormTableInteraction interaction;
        private Text fileText;

        ChoiceStatisticsDialog(Shell parentShell, IProject project)
        {
            super(parentShell);
            setShellStyle(getShellStyle() | SWT.RESIZE);
            this.project = project;
            this.file = ChoiceStatistics.file(project);
        }

        @Override
        protected void configureShell(Shell newShell)
        {
            super.configureShell(newShell);
            String title = project != null
                ? "Статистика выбора слов автодополнения проекта «" + project.getName() + "»" //$NON-NLS-1$ //$NON-NLS-2$
                : "Статистика выбора слов автодополнения рабочей области"; //$NON-NLS-1$
            newShell.setText(Global.withPluginWindowTitle(title));
        }

        @Override
        protected Point getInitialSize()
        {
            return dialogSettings().get("DIALOG_WIDTH") == null ? new Point(800, 520) : super.getInitialSize(); //$NON-NLS-1$
        }

        @Override
        protected IDialogSettings getDialogBoundsSettings()
        {
            return dialogSettings();
        }

        @Override
        protected Control createDialogArea(Composite parent)
        {
            Composite area = (Composite)super.createDialogArea(parent);
            area.setLayout(new GridLayout(1, false));

            fileText = new Text(area, SWT.BORDER | SWT.READ_ONLY);
            fileText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            fileText.setToolTipText(TooltipText.wrap(fileText, project != null
                ? "Файл статистики слов метаданных проекта" //$NON-NLS-1$
                : "Файл статистики слов платформы (общий для всех проектов рабочей области)")); //$NON-NLS-1$

            Composite tableHost = new Composite(area, SWT.NONE);
            tableHost.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
            TableColumnLayout tableLayout = new TableColumnLayout();
            tableHost.setLayout(tableLayout);
            viewer = new TableViewer(tableHost, SWT.FULL_SELECTION | SWT.MULTI | SWT.BORDER);
            table = viewer.getTable();
            table.setHeaderVisible(true);
            ThemeAwareColors.applyGridLines(table);

            IDialogSettings settings = dialogSettings();
            boolean hasSavedWidths = FormTableColumnState.hasSavedColumnWidths(settings, KEY_COL_FILL_MODE, WIDTH_KEYS);
            columns = new TableColumn[HEADERS.length];
            for (int i = 0; i < HEADERS.length; i++)
            {
                int index = i;
                TableViewerColumn viewerColumn = new TableViewerColumn(viewer, i == HEADERS.length - 1 ? SWT.RIGHT : SWT.NONE);
                columns[i] = viewerColumn.getColumn();
                columns[i].setText(HEADERS[i]);
                viewerColumn.setLabelProvider(new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        return element instanceof ChoiceRow row ? cellText(row, index) : ""; //$NON-NLS-1$
                    }
                });
                tableLayout.setColumnData(columns[i], new ColumnPixelData(
                    FormTableColumnState.readWidth(settings, WIDTH_KEYS[i], DEFAULT_WIDTHS[i], 40), true, true));
                if (i == COUNT_COLUMN)
                    viewerColumn.setEditingSupport(new CountEditingSupport());
            }
            viewer.setContentProvider(ArrayContentProvider.getInstance());
            // Редактор ячейки — только по команде (двойной щелчок, F2, Enter), не по одиночному щелчку
            TableViewerEditor.create(viewer, new ColumnViewerEditorActivationStrategy(viewer)
            {
                @Override
                protected boolean isEditorActivationEvent(ColumnViewerEditorActivationEvent event)
                {
                    return event.eventType == ColumnViewerEditorActivationEvent.PROGRAMMATIC;
                }
            }, ColumnViewerEditor.DEFAULT);

            interaction = new FormTableInteraction(table, viewer,
                (item, column) -> item.getData() instanceof ChoiceRow row ? cellText(row, column) : ""); //$NON-NLS-1$
            FormTableColumnState.loadOrder(settings, KEY_COL_ORDER, table);
            interaction.install(hasSavedWidths);
            interaction.setHeaderTooltipExtra(columns[COUNT_COLUMN],
                "Изменить — двойной щелчок, F2 или Enter. 0 удаляет строку."); //$NON-NLS-1$
            interaction.setColumnSortComparator(columns[CONTEXT_COLUMN],
                Comparator.comparing((Object element) -> ((ChoiceRow)element).context(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(element -> ((ChoiceRow)element).word(), String.CASE_INSENSITIVE_ORDER));
            interaction.enableHeaderSort();
            interaction.restoreHeaderSort(CONTEXT_COLUMN, true);
            reload(null);

            table.addListener(SWT.MouseDoubleClick, event ->
            {
                if (interaction.activeColumn() == COUNT_COLUMN)
                    editActiveCount();
            });
            table.addListener(SWT.KeyDown, event ->
            {
                if (event.keyCode == SWT.DEL && event.stateMask == 0)
                {
                    deleteSelected();
                    event.doit = false;
                }
                else if ((event.keyCode == SWT.F2 || event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR)
                    && event.stateMask == 0)
                {
                    editActiveCount();
                    event.doit = false;
                }
            });
            table.addListener(SWT.Selection, event -> updateButtons());
            return area;
        }

        /** Перечитать таблицу и выделить строку {@code keep} (по ключу, вес мог измениться). */
        private void reload(ChoiceRow keep)
        {
            List<ChoiceRow> rows = ChoiceStatistics.rows(file);
            viewer.setInput(rows);
            fileText.setText(file == null ? "Файл статистики недоступен" //$NON-NLS-1$
                : rows.isEmpty() ? file.getAbsolutePath() + " — статистика пуста" //$NON-NLS-1$
                : file.getAbsolutePath());
            if (keep != null)
            {
                for (ChoiceRow row : rows)
                {
                    if (row.sameKey(keep))
                    {
                        viewer.setSelection(new StructuredSelection(row), true);
                        break;
                    }
                }
            }
            updateButtons();
        }

        private void updateButtons()
        {
            Button resetButton = getButton(RESET_ID);
            if (resetButton != null)
                resetButton.setEnabled(table.getItemCount() > 0);
            Button deleteButton = getButton(DELETE_ID);
            if (deleteButton != null)
                deleteButton.setEnabled(!viewer.getStructuredSelection().isEmpty());
        }

        private void editActiveCount()
        {
            TableItem item = interaction.selectedItem();
            if (item != null && !item.isDisposed() && item.getData() instanceof ChoiceRow row)
                viewer.editElement(row, COUNT_COLUMN);
        }

        private void deleteSelected()
        {
            List<ChoiceRow> selected = new ArrayList<>();
            for (Object element : viewer.getStructuredSelection().toList())
            {
                if (element instanceof ChoiceRow row)
                    selected.add(row);
            }
            if (selected.isEmpty())
                return;
            // Строка, которая встанет на место удалённых
            int index = table.getSelectionIndex();
            for (ChoiceRow row : selected)
                ChoiceStatistics.setCount(file, row, 0);
            reload(null);
            int count = table.getItemCount();
            if (count > 0)
            {
                Object next = table.getItem(Math.min(Math.max(index, 0), count - 1)).getData();
                viewer.setSelection(new StructuredSelection(next), true);
                updateButtons();
            }
        }

        /** Правка колонки «Выборов»: целое число, 0 — удалить строку. */
        private final class CountEditingSupport extends EditingSupport
        {
            private final TextCellEditor editor;

            CountEditingSupport()
            {
                super(viewer);
                editor = new TextCellEditor(table, SWT.RIGHT);
                editor.setValidator(value -> value instanceof String text && text.trim().matches("\\d{1,9}") //$NON-NLS-1$
                    ? null : "Нужно целое неотрицательное число"); //$NON-NLS-1$
            }

            @Override
            protected CellEditor getCellEditor(Object element)
            {
                return editor;
            }

            @Override
            protected boolean canEdit(Object element)
            {
                return element instanceof ChoiceRow;
            }

            @Override
            protected Object getValue(Object element)
            {
                return element instanceof ChoiceRow row ? Integer.toString(row.count()) : ""; //$NON-NLS-1$
            }

            @Override
            protected void setValue(Object element, Object value)
            {
                if (!(element instanceof ChoiceRow row) || !(value instanceof String text))
                    return;
                int count = Integer.parseInt(text.trim());
                if (count == row.count())
                    return;
                ChoiceStatistics.setCount(file, row, count);
                table.getDisplay().asyncExec(() ->
                {
                    if (!table.isDisposed())
                        reload(count > 0 ? row : null);
                });
            }
        }

        private static String cellText(ChoiceRow row, int column)
        {
            return switch (column)
            {
                case 0 -> row.language() == QUERY_LANGUAGE ? "Запрос" : "Модуль"; //$NON-NLS-1$ //$NON-NLS-2$
                case 1 -> row.context();
                case 2 -> row.word();
                case 3 -> row.method() ? "✓" : ""; //$NON-NLS-1$ //$NON-NLS-2$
                case 4 -> row.withoutValue() ? "✓" : ""; //$NON-NLS-1$ //$NON-NLS-2$
                default -> Integer.toString(row.count());
            };
        }

        @Override
        protected void createButtonsForButtonBar(Composite parent)
        {
            Button resetButton = createButton(parent, RESET_ID, "Сбросить", false); //$NON-NLS-1$
            resetButton.setToolTipText(TooltipText.wrap(resetButton, project != null
                ? "Удалить статистику выбора слов этого проекта" //$NON-NLS-1$
                : "Удалить статистику выбора слов рабочей области. Статистика проектов не меняется.")); //$NON-NLS-1$
            resetButton.setEnabled(table.getItemCount() > 0);
            Button deleteButton = createButton(parent, DELETE_ID, "Удалить", false); //$NON-NLS-1$
            deleteButton.setToolTipText(TooltipText.wrap(deleteButton, "Удалить выделенные строки (Delete)")); //$NON-NLS-1$
            deleteButton.setEnabled(false);
            createButton(parent, IDialogConstants.CLOSE_ID, "Закрыть", false); //$NON-NLS-1$
        }

        @Override
        protected void buttonPressed(int buttonId)
        {
            if (buttonId == IDialogConstants.CLOSE_ID)
                close();
            else if (buttonId == RESET_ID)
            {
                if (MessageDialog.openQuestion(getShell(), Global.withPluginWindowTitle("Сброс статистики"), //$NON-NLS-1$
                    "Удалить всю статистику выбора слов в этой таблице? Порядок слов в списке автодополнения " //$NON-NLS-1$
                        + "перестанет учитывать прошлые выборы.")) //$NON-NLS-1$
                {
                    ChoiceStatistics.reset(file);
                    reload(null);
                }
            }
            else if (buttonId == DELETE_ID)
                deleteSelected();
            else
                super.buttonPressed(buttonId);
        }

        @Override
        public boolean close()
        {
            if (table != null && !table.isDisposed())
                FormTableColumnState.saveOrderAndWidths(dialogSettings(), KEY_COL_ORDER, KEY_COL_FILL_MODE,
                    interaction != null && interaction.isColumnsExactFill(), WIDTH_KEYS, columns, table);
            return super.close();
        }

        private static IDialogSettings dialogSettings()
        {
            IDialogSettings top = Activator.getDefault().getDialogSettings();
            IDialogSettings section = top.getSection(SETTINGS_SECTION);
            return section != null ? section : top.addNewSection(SETTINGS_SECTION);
        }
    }

    /**
     * {@code УстановитьРейтингВСтрокеСлова}: премия прибавляется; слово, которого нет в списке, не
     * учитывается. {@code autoOpen} — {@code ВключатьАвтоОткрытие} ИР.
     */
    private static void add(Premiums result, Map<String, Word> words, String key, int multiplier, boolean autoOpen)
    {
        if (key == null || key.isEmpty() || !words.containsKey(key))
            return;
        result.values().merge(key, Integer.valueOf(multiplier), Integer::sum);
        if (autoOpen && multiplier > 0)
            result.autoOpen().add(key);
    }

    private static boolean containsIgnoreCase(List<String> values, String value)
    {
        for (String item : values)
        {
            if (item.equalsIgnoreCase(value))
                return true;
        }
        return false;
    }

    private static boolean startsWithIgnoreCase(String text, String prefix)
    {
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static int countOf(String text, char c)
    {
        int count = 0;
        for (int i = 0; i < text.length(); i++)
        {
            if (text.charAt(i) == c)
                count++;
        }
        return count;
    }

    private static boolean endsWithWord(String text, String word)
    {
        if (text.length() < word.length() || !text.regionMatches(true, text.length() - word.length(), word, 0,
            word.length()))
            return false;
        int before = text.length() - word.length() - 1;
        return before < 0 || !SmartContentAssistProcessor.isFilterChar(text.charAt(before));
    }

    private static String lastFragment(String expression)
    {
        int dot = expression.lastIndexOf('.');
        return firstFragment(dot >= 0 ? expression.substring(dot + 1) : expression, '(');
    }

    private static String withoutLastFragment(String expression)
    {
        int dot = expression.lastIndexOf('.');
        return dot >= 0 ? expression.substring(0, dot) : ""; //$NON-NLS-1$
    }

    private static String firstFragment(String text, char separator)
    {
        int index = text.indexOf(separator);
        return index >= 0 ? text.substring(0, index) : text;
    }

    private static String stripEnd(String text)
    {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1)))
            end--;
        return text.substring(0, end);
    }

    private static String left(String text, int length)
    {
        return text.length() <= length ? text : text.substring(0, length);
    }

    private static String nullToEmpty(String text)
    {
        return text != null ? text : ""; //$NON-NLS-1$
    }

    private static String lower(String text)
    {
        return text != null ? text.toLowerCase(Locale.ROOT) : ""; //$NON-NLS-1$
    }
}
