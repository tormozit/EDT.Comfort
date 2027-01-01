package tormozit;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.DoublePredicate;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.index.LeafReaderContext;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.DoubleValues;
import org.apache.lucene.search.DoubleValuesSource;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.MatchAllDocsQuery;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.WildcardQuery;
import org.apache.lucene.util.BytesRef;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.State;
import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ICoreRunnable;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.common.util.URI;
import org.eclipse.e4.ui.model.application.MApplication;
import org.eclipse.e4.ui.model.application.descriptor.basic.MPartDescriptor;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.model.application.ui.menu.MHandledToolItem;
import org.eclipse.e4.ui.model.application.ui.menu.MToolBar;
import org.eclipse.e4.ui.model.application.ui.menu.MToolBarElement;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IOpenListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.XMLMemento;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.handlers.RegistryToggleState;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IWorkspaceOrchestrator;
import com._1c.g5.v8.dt.core.platform.IWorkspaceOrchestratorListener;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.common.ui.controls.search.SearchBox;
import com._1c.g5.v8.dt.md.IExternalPropertyManagerRegistry;
import com._1c.g5.v8.dt.md.MdUtil;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.derived.IDerivedDataManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.validation.marker.DelayedMarkerUpdateListener;
import com._1c.g5.v8.dt.validation.marker.IMarkerInfo;
import com._1c.g5.v8.dt.validation.marker.IMarkerManager;
import com._1c.g5.v8.dt.validation.marker.IMarkerUpdateListener;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerIndex;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;
import com._1c.g5.v8.dt.validation.marker.MarkersChangedEvent;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerReader;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsManager;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Панель проблем конфигурации ({@code com._1c.g5.v8.dt.ui.problemView}), issue 401.
 *
 * <ul>
 * <li><b>Заголовок.</b> «Ошибки конфигурации» → «Проблемы конфигурации»: панель
 * показывает не только ошибки, но и предупреждения, а «ошибка конфигурации» —
 * это отдельный вид проблемы (он же отдельный флажок в «Настройках отбора», см.
 * {@link ProblemFiltersDialogHook}).</li>
 * <li><b>Подсказка строки итогов.</b> Штатная надпись «Ошибок / Предупреждений»
 * считает по критичности (группы дерева), а не по типу строки. Подсказка
 * объясняет это: тип «Прочая ошибка» (красный крестик) при критичности
 * «Значительная» попадает в предупреждения.</li>
 * <li><b>Тип «Прочая ошибка».</b> Штатное имя {@code IssueType.ERROR} совпадает
 * с критичностью «Ошибки конфигурации». В дереве и подсказке строки тип
 * показывается как «Прочая ошибка». В окне отбора отдельного флажка этого типа
 * нет: он привязан к «Показывать ошибки конфигурации», у которого своя подсказка
 * ({@link ProblemFiltersDialogHook}).</li>
 * <li><b>Двойной щелчок в колонке «Код проверки»</b> открывает настройку этой
 * проверки на странице «Проверки» параметров проекта — вместо перехода к самой
 * проблеме, который остаётся на всех остальных колонках. Штатное открытие
 * редактора для этой колонки подавляется, иначе поверх настроек открывался бы
 * ещё и редактор объекта.</li>
 * </ul>
 *
 * <p><b>Все доработки поведения панели подчиняются флажку</b> Параметры → Комфорт →
 * «Улучшать списки» ({@link ComfortSettings#PREF_REPLACE_LIST_FILTERS}): имя панели,
 * заслонка обновлений (тумблер «Фильтр обновлений» в тулбаре панели), подпись «Область: …»,
 * подсказка строки итогов, имя типа
 * «Прочая ошибка», индикатор неполноты списка слева от итогов,
 * открытие настройки проверки двойным щелчком и свои области отбора ({@link ProblemViewComfortScope}). Флажок
 * читается в момент срабатывания, а его переключение обрабатывается сразу
 * ({@link #listenReplaceListFilters}) — перезапуск EDT не нужен. Команды, добавленные
 * плагином в меню и тулбар панели, флажку не подчиняются: это не изменение штатного
 * поведения, а отдельные команды.</p>
 *
 * <p>То же открытие настройки ({@link #openCheckSettings}) переиспользуют команда
 * «Открыть настройку проверки» в тулбаре и контекстном меню панели
 * ({@code ProblemViewOpenCheckSettingsHandler}) и кнопка в подсказке предупреждения
 * в редакторе модуля ({@code BslCheckSettingsHoverContributor}).</p>
 *
 * <p>Отдельный файл, а не вложенный класс: точка входа из {@code plugin.xml}.
 */
public final class ProblemViewHook implements IStartup
{
    /** Страница «Проверки» в свойствах проекта ({@code ValidationPreferencePage.PROPERTIES_PAGE_ID}). */
    private static final String CHECKS_PAGE_ID = "com.e1c.g5.v8.dt.checks.properties"; //$NON-NLS-1$
    private static final String CODE_COLUMN_TITLE = "Код проверки"; //$NON-NLS-1$
    private static final String VIEW_TITLE = "Проблемы конфигурации"; //$NON-NLS-1$
    private static final String SUPPRESS_ISSUE_COMMAND_ID =
        "com._1c.g5.v8.dt.ui.command.suppressIssue"; //$NON-NLS-1$

    private static final String SCOPE_LABEL_KEY = "tormozit.problemViewScopeLabel"; //$NON-NLS-1$
    private static final String STATS_TOOLTIP_KEY = "tormozit.problemViewStatsTooltip"; //$NON-NLS-1$
    private static final String OPEN_OVERRIDE_KEY = "tormozit.problemViewOpenOverride"; //$NON-NLS-1$
    /** Отделяет дописанный отбор от штатных итогов — он же признак «уже дописано». */
    private static final String SCOPE_SEPARATOR = "   │   "; //$NON-NLS-1$
    private static final int SCOPE_REFRESH_MS = 300;

    /** Заслонки обновления по панелям — см. {@link #installResultChangeGate(IViewPart)}. */
    private static final Map<IViewPart, ResultChangeGate> gates = new WeakHashMap<>();
    private static final String MESSAGES_CLASS = "com._1c.g5.v8.dt.internal.ui.validation.Messages"; //$NON-NLS-1$
    private static final String PLUGIN_CLASS =
        "com._1c.g5.v8.dt.internal.ui.validation.V8UiValidationPlugin"; //$NON-NLS-1$
    private static final String CHANGE_LISTENER_CLASS =
        "com._1c.g5.v8.dt.internal.ui.validation.AbstractSetting$ChangeListener"; //$NON-NLS-1$
    /**
     * Своё короткое название вместо штатного {@code Messages.Scope} («Область
     * возникновения»): к значению режима дописывается ещё и полное имя объекта,
     * и длинный штатный заголовок в одной строке с итогами уже мешает.
     */
    private static final String SCOPE_TITLE = "Область"; //$NON-NLS-1$
    /**
     * Подсказка штатной надписи «Ошибок / Предупреждений»: счётчики идут по
     * критичности (группы дерева), а не по типу строки.
     */
    private static final String STATS_TOOLTIP =
        "Счётчики считают по критичности (группы в дереве), а не по типу проблемы.\n" //$NON-NLS-1$
            + "«Ошибок» — только группа «Ошибки конфигурации»: синтаксис, разбор, сборка метаданных.\n" //$NON-NLS-1$
            + "«Предупреждений» — остальные группы: блокирующие, критические, значительные, незначительные, тривиальные.\n"; //$NON-NLS-1$ 
    /** Режимы {@code ProblemFilters.Scope}, у которых есть конкретный источник отбора. */
    private static final String SCOPE_CURRENT_OBJECT = "CURRENT_OBJECT"; //$NON-NLS-1$
    private static final String SCOPE_CURRENT_ELEMENT = "CURRENT_ELEMENT"; //$NON-NLS-1$
    private static final String SCOPE_CURRENT_PROJECT = "CURRENT_PROJECT"; //$NON-NLS-1$
    private static final String SCOPE_SUBSYSTEM_FILTER = "SUBSYSTEM_FILTER"; //$NON-NLS-1$
    /** Режим без отбора по области — им же подписывается включённое «Показывать все». */
    private static final String SCOPE_ALL = "ALL"; //$NON-NLS-1$

    private static final String SCOPE_SELECTION_CLASS =
        "com._1c.g5.v8.dt.internal.ui.validation.ScopeSelection"; //$NON-NLS-1$
    private static final String SCOPE_ENUM_CLASS =
        "com._1c.g5.v8.dt.internal.ui.validation.ProblemFilters$Scope"; //$NON-NLS-1$
    /** Штатная команда радио «Области возникновения» (тулбар-пулдаун / меню панели). */
    private static final String NATIVE_SCOPE_COMMAND_ID =
        "com._1c.g5.v8.dt.ui.command.filtersScopeRadio"; //$NON-NLS-1$
    /** Команда включения/выключения фильтра по подсистемам в навигаторе. */
    private static final String NAVIGATOR_SUBSYSTEMS_FILTER_COMMAND_ID =
        "com._1c.g5.v8.dt.navigator.ui.filterBySubsystems"; //$NON-NLS-1$
    /** Период «дешёвой» перепроверки, что панель не сбросила нашу синтетическую область. */
    private static final int COMFORT_REASSERT_MS = 3000;

    /** Установлен ли уже {@link #installComfortScope} для панели. */
    private static final Map<IViewPart, Boolean> comfortInstalled = new WeakHashMap<>();
    /** Синтетическая {@code ScopeSelection}, наложенная нами на панель (для сверки). */
    private static final Map<IViewPart, Object> comfortSyntheticSelection = new WeakHashMap<>();
    /** Имя штатной области ({@code CURRENT_ELEMENT}/{@code CURRENT_PROJECT}/{@code ALL}), которую мы выставили. */
    private static final Map<IViewPart, String> comfortAppliedScope = new WeakHashMap<>();
    /** Проект, под который наложена область (для сверки со сменой активного проекта). */
    private static final Map<IViewPart, IProject> comfortAppliedProject = new WeakHashMap<>();
    /**
     * Панель показывает весь проект: область «Отобранное в навигаторе» и «Активный набор»
     * не возвращают сужение, пока пользователь сам не сменит область или не закроет панель.
     */
    private static volatile boolean holdProjectScope;
    /** Штатные имена панели по {@code MPart} / {@code MPartDescriptor} — см. {@link #stockLabel}. */
    private static final Map<Object, String> stockLabels = new WeakHashMap<>();
    /** Окна, где уже стоит слушатель частей: активация окна (закрытие каждого всплывающего окна) не добавляет новый. */
    private static final Map<IWorkbenchWindow, Boolean> hookedWindows = new WeakHashMap<>();

    private static volatile boolean installed;

    /** Регистрируется до загрузки панели: поле создаётся до первого layout и кадра. */
    public static void installWeavingHook()
    {
        ProblemSearch.install();
        CheckSelectorCreation.install();
    }

    /** Штатные отборы Lucene пересекаются с проверкой исходного текста сохранённого маркера. */
    private static final class ProblemSearch
    {
        private static final String QUERY_CALLBACK = "tormozit.problemView.searchQuery"; //$NON-NLS-1$
        private static final String QUERY_STATUS = QUERY_CALLBACK
            + ".status.com._1c.g5.v8.dt.internal.validation.marker.QueryBuilder"; //$NON-NLS-1$
        private static final String VIEW_STATUS = QUERY_CALLBACK
            + ".status.com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyProblemView"; //$NON-NLS-1$
        private static final String SEARCH_KEY = "tormozit.problemView.descriptionSearch"; //$NON-NLS-1$
        private static final String PREFIX = "\u0001"; //$NON-NLS-1$
        private static final String TEXT_FIELD = "_text"; //$NON-NLS-1$
        private static final String DATA_FIELD = "_data"; //$NON-NLS-1$
        private static final String WORD_CHAR = "[\\p{L}\\p{M}\\p{N}\\p{Pc}]"; //$NON-NLS-1$
        private static final Pattern INDEX_LITERAL = Pattern.compile("[a-zа-яё0-9]+"); //$NON-NLS-1$
        // StandardAnalyzer разрезает длинное слово: искомый фрагмент может пересечь границу токенов.
        private static final Query LONG_TOKEN = new WildcardQuery(
            new Term(TEXT_FIELD, "?".repeat(StandardAnalyzer.DEFAULT_MAX_TOKEN_LENGTH))); //$NON-NLS-1$
        private static final DoublePredicate MATCH = score -> score == 1;
        private static final Function<String, IProject> PROJECT =
            name -> ResourcesPlugin.getWorkspace().getRoot().getProject(name);
        private final String raw;
        private final List<Fragment> fragments;

        private record Fragment(String literal, Pattern expression) {}

        private ProblemSearch(String pattern)
        {
            raw = pattern;
            fragments = SmartMatcher.parseFlat(pattern).stream().map(ProblemSearch::fragment).toList();
        }

        static void install()
        {
            System.getProperties().put(QUERY_CALLBACK,
                (BiFunction<String, MethodHandles.Lookup, Query>) ProblemSearch::createQuery);
            System.getProperties().put("tormozit.problemView.searchPattern", //$NON-NLS-1$
                (Function<String, String>) ProblemViewHook::problemSearchPattern);
        }

        static boolean available()
        {
            return queryAvailable() && "applied".equals(System.getProperty(VIEW_STATUS)); //$NON-NLS-1$
        }

        static boolean queryAvailable()
        {
            return "applied".equals(System.getProperty(QUERY_STATUS)); //$NON-NLS-1$
        }

        private static Fragment fragment(SmartMatcher.Frag part)
        {
            String text = part.text();
            boolean leadingStar = text.length() > 1 && text.startsWith("*"); //$NON-NLS-1$
            boolean trailingStar = text.length() > (leadingStar ? 2 : 1) && text.endsWith("*"); //$NON-NLS-1$
            int start = leadingStar ? 1 : 0;
            int end = text.length() - (trailingStar ? 1 : 0);
            String literal = lower(text.substring(start, end));
            String expression = Pattern.quote(literal);
            if (part.anchored())
                expression = "\\A" + expression; //$NON-NLS-1$
            if (leadingStar && !trailingStar)
                expression += "(?!" + WORD_CHAR + ")"; //$NON-NLS-1$ //$NON-NLS-2$
            if (trailingStar && !leadingStar)
                expression = "(?<!" + WORD_CHAR + ")" + expression; //$NON-NLS-1$ //$NON-NLS-2$
            return new Fragment(literal, Pattern.compile(expression));
        }

        private static String lower(String text)
        {
            // StandardAnalyzer приводит к нижнему регистру по кодовым точкам.
            StringBuilder result = new StringBuilder(text.length());
            text.codePoints().map(Character::toLowerCase).forEach(result::appendCodePoint);
            return result.toString();
        }

        private boolean matches(String description)
        {
            if (description == null)
                return false;
            String text = lower(descriptionText(description));
            return fragments.stream().allMatch(fragment -> fragment.expression().matcher(text).find());
        }

        private static Query createQuery(String pattern, MethodHandles.Lookup lookup)
        {
            if (pattern == null || !pattern.startsWith(PREFIX))
                return null;
            ProblemSearch search = new ProblemSearch(pattern.substring(PREFIX.length()));
            try
            {
                if (search.fragments.isEmpty())
                    return new MatchAllDocsQuery();
                Class<?> encoder = lookup.findClass(
                    "com._1c.g5.v8.dt.internal.validation.marker.MarkerEncoder"); //$NON-NLS-1$
                MethodHandle decode = lookup.findStatic(encoder, "decode", //$NON-NLS-1$
                    MethodType.methodType(Marker.class, DataInputStream.class, Function.class));
                // Тип из бандла Lucene Queries разрешается в том же wiring, что и у QueryBuilder.
                Class<?> functionQuery = lookup.findClass("org.apache.lucene.queries.function.FunctionMatchQuery"); //$NON-NLS-1$
                MethodHandle constructor = lookup.findConstructor(functionQuery,
                    MethodType.methodType(void.class, DoubleValuesSource.class, DoublePredicate.class));
                Query exact = (Query)constructor.invoke(new DescriptionMatches(search, decode), MATCH);
                BooleanQuery.Builder query = new BooleanQuery.Builder();
                int minTermLength = Integer.getInteger("e1c.dt.marker.minTermLength", 3); //$NON-NLS-1$
                var candidates = search.fragments.stream().map(Fragment::literal).distinct()
                    .filter(word -> word.length() >= minTermLength && INDEX_LITERAL.matcher(word).matches()).toList();
                if (!candidates.isEmpty() && minTermLength <= StandardAnalyzer.DEFAULT_MAX_TOKEN_LENGTH)
                {
                    BooleanQuery.Builder indexed = new BooleanQuery.Builder();
                    for (String word : candidates)
                        indexed.add(new WildcardQuery(new Term(TEXT_FIELD, "*" + word + "*")), //$NON-NLS-1$ //$NON-NLS-2$
                            BooleanClause.Occur.FILTER);
                    Query possible = new BooleanQuery.Builder().add(indexed.build(), BooleanClause.Occur.SHOULD)
                        .add(LONG_TOKEN, BooleanClause.Occur.SHOULD).build();
                    query.add(possible, BooleanClause.Occur.FILTER);
                }
                query.add(exact, BooleanClause.Occur.FILTER);
                return query.build();
            }
            catch (Throwable error)
            {
                if (error instanceof Error fatal && !(error instanceof LinkageError))
                    throw fatal;
                return null;
            }
        }

        private static final class DescriptionMatches extends DoubleValuesSource
        {
            private final ProblemSearch search;
            private final MethodHandle decode;

            DescriptionMatches(ProblemSearch search, MethodHandle decode)
            {
                this.search = search;
                this.decode = decode;
            }

            @Override
            public DoubleValues getValues(LeafReaderContext leaf, DoubleValues scores) throws IOException
            {
                StoredFields fields = leaf.reader().storedFields();
                return new DoubleValues()
                {
                    @Override
                    public boolean advanceExact(int doc) throws IOException
                    {
                        BytesRef data = fields.document(doc, Set.of(DATA_FIELD)).getBinaryValue(DATA_FIELD);
                        if (data == null)
                            return false;
                        try (var input = new DataInputStream(new ByteArrayInputStream(data.bytes, data.offset, data.length)))
                        {
                            Marker marker = (Marker)decode.invokeExact(input, PROJECT);
                            return search.matches(marker.getMessage());
                        }
                        catch (Error error)
                        {
                            throw error;
                        }
                        catch (Throwable error)
                        {
                            throw new IOException(error);
                        }
                    }

                    @Override
                    public double doubleValue()
                    {
                        return 1;
                    }
                };
            }

            @Override
            public boolean needsScores()
            {
                return false;
            }

            @Override
            public boolean isCacheable(LeafReaderContext context)
            {
                return false;
            }

            @Override
            public DoubleValuesSource rewrite(IndexSearcher searcher)
            {
                return this;
            }

            @Override
            public boolean equals(Object other)
            {
                return this == other;
            }

            @Override
            public int hashCode()
            {
                return System.identityHashCode(this);
            }

            @Override
            public String toString()
            {
                return "Problem description"; //$NON-NLS-1$
            }
        }

        private static String descriptionText(String text)
        {
            return text.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' '); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private void highlight(StyledString styled, Tree tree)
        {
            String text = lower(styled.getString());
            StyledString.Styler styler = SmartMatchHighlight.styler(tree);
            for (Fragment fragment : fragments)
            {
                Matcher match = fragment.expression().matcher(text);
                while (match.find())
                    if (match.end() > match.start())
                        styled.setStyle(match.start(), match.end() - match.start(), styler);
            }
        }

        static void configureField(SearchBox search)
        {
            boolean enabled = available() && ComfortSettings.isReplaceListFiltersEnabled();
            search.setMinimumSearchTextLength(enabled ? 1 : Integer.getInteger("e1c.dt.marker.ui.minSearchLength", 3)); //$NON-NLS-1$
            String tooltip = enabled
                ? "Поиск в описании. Введите части слов через пробел. Все фрагменты должны встретиться в любом порядке.\n" //$NON-NLS-1$
                    + "DOM найдёт «ЭлементDOM» и «ЭлементDOMApi». *DOM ищет конец слова, DOM* — начало.\n" //$NON-NLS-1$
                    + "Пример. «свойство *DOM» найдёт описание со словом, оканчивающимся на DOM, и фрагментом «свойство».\n" //$NON-NLS-1$
                    + "Двойные кавычки группируют фразу. Enter — поиск, Ctrl+↓ — история запросов." //$NON-NLS-1$
                : "Введите начало слова. Например, «Элемент» найдёт «ЭлементDOM».\n" //$NON-NLS-1$
                    + "Несколько начал слов вводите через пробел в том же порядке, что и в описании."; //$NON-NLS-1$
            search.setToolTipText(TooltipText.wrap(search, tooltip + Global.pluginSignForTooltip()));
        }
    }

    /** Один текстовый отбор для панели и счётчика мастера общего модуля. */
    static String problemSearchPattern(String text)
    {
        if (text == null || text.isBlank())
            return text;
        boolean enabled = ProblemSearch.queryAvailable() && ComfortSettings.isReplaceListFiltersEnabled();
        return enabled ? ProblemSearch.PREFIX + text : text;
    }

    private static final class CheckSelectorCreation implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyProblemView"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.problemView.created"; //$NON-NLS-1$
        private static final String DEFER_UPDATE_CALLBACK = "tormozit.problemView.deferUpdate"; //$NON-NLS-1$
        private static final String LABEL_PROVIDER_CALLBACK = "tormozit.problemView.setLabelProvider"; //$NON-NLS-1$
        private static boolean registered;

        static synchronized void install()
        {
            if (registered)
                return;
            Bundle bundle = FrameworkUtil.getBundle(ProblemViewHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context == null)
                return;
            System.getProperties().put(CALLBACK, (java.util.function.Consumer<Object>) part ->
            {
                if (part instanceof IViewPart view)
                {
                    try
                    {
                        UpdateWaitIndicator.install(view);
                    }
                    catch (RuntimeException error)
                    {
                    }
                }
            });
            System.getProperties().put(DEFER_UPDATE_CALLBACK,
                (java.util.function.BiPredicate<Object, IllegalStateException>) UpdateWaitIndicator::deferModelUpdate);
            System.getProperties().put(LABEL_PROVIDER_CALLBACK,
                (java.util.function.BiConsumer<TreeViewerColumn, CellLabelProvider>) ProblemViewHook::setColumnLabelProvider);
            context.registerService(WeavingHook.class, new CheckSelectorCreation(), null);
            registered = true;
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (!TARGET.equals(woven.getClassName()) || woven.getState() != WovenClass.TRANSFORMING)
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
            }
            catch (RuntimeException error)
            {
            }
        }

        private static byte[] transform(byte[] original)
        {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if ("update".equals(name) && "(Lorg/eclipse/core/runtime/IProgressMonitor;Z)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return deferUpdateOnInactiveModel(method, reader.getClassName(), touched);
                    if ("initColumns".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return installStyledColumnProvider(method, touched);
                    if (!"createPartControl".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/swt/widgets/Composite;)V".equals(descriptor)) //$NON-NLS-1$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                // Мост через JDK Consumer — существующий паттерн репозитория.
                                // У EDT нет зависимости от бандла Комфорт; кадры стека не меняются.
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                touched[0] = true;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /** Выбираем провайдер до регистрации JFace, пока исходный ещё не владеет ресурсами колонки. */
        private static MethodVisitor installStyledColumnProvider(MethodVisitor method, boolean[] touched)
        {
            return new MethodVisitor(Opcodes.ASM9, method)
            {
                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                {
                    if (opcode != Opcodes.INVOKEVIRTUAL || !"org/eclipse/jface/viewers/TreeViewerColumn".equals(owner) //$NON-NLS-1$
                        || !"setLabelProvider".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/jface/viewers/CellLabelProvider;)V".equals(descriptor)) //$NON-NLS-1$
                    {
                        super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                        return;
                    }
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                        "()Ljava/util/Properties;", false); //$NON-NLS-1$
                    super.visitLdcInsn(LABEL_PROVIDER_CALLBACK);
                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                        "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiConsumer"); //$NON-NLS-1$
                    // Переставляем callback перед парой (колонка, исходный провайдер).
                    super.visitInsn(Opcodes.DUP_X2);
                    super.visitInsn(Opcodes.POP);
                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                        "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                    touched[0] = true;
                }
            };
        }

        /** Если отбор ещё нельзя построить, прерываем задачу до изменения дерева и итогов. */
        private static MethodVisitor deferUpdateOnInactiveModel(MethodVisitor method, String viewClass, boolean[] touched)
        {
            return new MethodVisitor(Opcodes.ASM9, method)
            {
                private static final String ERROR = "java/lang/IllegalStateException"; //$NON-NLS-1$
                private org.objectweb.asm.Label deferred;

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                {
                    if (deferred != null || !viewClass.equals(owner) || !"buildTreeFilter".equals(name) //$NON-NLS-1$
                        || !"()Lcom/_1c/g5/v8/dt/validation/marker/MarkerFilter;".equals(descriptor)) //$NON-NLS-1$
                    {
                        super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                        return;
                    }
                    var start = new org.objectweb.asm.Label();
                    var end = new org.objectweb.asm.Label();
                    deferred = new org.objectweb.asm.Label();
                    super.visitTryCatchBlock(start, end, deferred, ERROR);
                    super.visitLabel(start);
                    super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                    super.visitLabel(end);
                    touched[0] = true;
                }

                @Override
                public void visitMaxs(int maxStack, int maxLocals)
                {
                    if (deferred != null)
                    {
                        Object[] locals = { viewClass };
                        Object[] stack = { ERROR };
                        var rethrow = new org.objectweb.asm.Label();
                        super.visitLabel(deferred);
                        super.visitFrame(Opcodes.F_NEW, locals.length, locals, stack.length, stack);
                        super.visitInsn(Opcodes.DUP);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                            "()Ljava/util/Properties;", false); //$NON-NLS-1$
                        super.visitLdcInsn(DEFER_UPDATE_CALLBACK);
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                            "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                        super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiPredicate"); //$NON-NLS-1$
                        super.visitInsn(Opcodes.SWAP);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitInsn(Opcodes.SWAP);
                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                            "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                        super.visitJumpInsn(Opcodes.IFEQ, rethrow);
                        super.visitInsn(Opcodes.POP);
                        super.visitInsn(Opcodes.RETURN);
                        super.visitLabel(rethrow);
                        super.visitFrame(Opcodes.F_NEW, locals.length, locals, stack.length, stack);
                        super.visitInsn(Opcodes.ATHROW);
                    }
                    super.visitMaxs(maxStack, maxLocals);
                }
            };
        }
    }

    @Override
    public void earlyStartup()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(ProblemViewHook::install);
    }

    private static void install()
    {
        if (installed)
            return;
        installed = true;

        IWorkbench workbench = PlatformUI.getWorkbench();
        applyDescriptorTitle(workbench);
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
            hookWindow(window);
        workbench.addWindowListener(new IWindowListener()
        {
            @Override
            public void windowOpened(IWorkbenchWindow window)
            {
                hookWindow(window);
            }

            @Override
            public void windowActivated(IWorkbenchWindow window)
            {
                hookWindow(window);
            }

            @Override
            public void windowDeactivated(IWorkbenchWindow window)
            {
            }

            @Override
            public void windowClosed(IWorkbenchWindow window)
            {
            }
        });

        listenReplaceListFilters(workbench);
        SuppressionNotification.install(workbench);
        syncUpdateGateCommandState(ComfortSettings.isProblemViewUpdateGateEnabled());

        Debug.log("install: installed"); //$NON-NLS-1$
    }

    /**
     * Переключили «Улучшать списки» — привести панель в соответствие сразу, не
     * дожидаясь перезапуска EDT: имя вернуть штатное (или переименовать заново) и
     * снять нашу область отбора. Подпись «Область: …», подсказка итогов, заслонка
     * обновлений и индикатор неполноты списка читают флажок при каждом срабатывании и
     * подстраиваются сами.
     */
    private static void listenReplaceListFilters(IWorkbench workbench)
    {
        ComfortSettings settings = ComfortSettings.getInstance();
        if (settings == null)
            return;
        settings.getPreferenceStore().addPropertyChangeListener(event ->
        {
            if (!ComfortSettings.PREF_REPLACE_LIST_FILTERS.equals(event.getProperty()))
                return;
            Display.getDefault().asyncExec(() ->
            {
                applyDescriptorTitle(workbench);
                for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
                {
                    for (IWorkbenchPage page : window.getPages())
                    {
                        for (IViewReference ref : page.getViewReferences())
                        {
                            IViewPart view = ref.getView(false);
                            if (view == null || !isProblemView(view))
                                continue;
                            applyTitle(view);
                            ClassLoader loader = view.getClass().getClassLoader();
                            Object filters = problemFilters(loader);
                            if (filters != null)
                                applyComfortScope(view, filters, loader);
                            Label status = UpdateWaitIndicator.statusLabel(view);
                            UpdateWaitIndicator.apply(view, status);
                            applyStatsTooltip(status);
                            if (view.getAdapter(TreeViewer.class) instanceof TreeViewer viewer)
                            {
                                SearchBox search = UpdateWaitIndicator.findProblemSearchBox(viewer.getTree().getParent());
                                if (search != null)
                                {
                                    ProblemSearch.configureField(search);
                                    if (!search.getText().isBlank() && Global.getField(view, "updateListener") //$NON-NLS-1$
                                        instanceof DelayedMarkerUpdateListener listener)
                                        listener.scheduleUpdateJob(true);
                                }
                                viewer.refresh();
                            }
                        }
                    }
                }
            });
        });
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null || hookedWindows.put(window, Boolean.TRUE) != null)
            return;
        for (IWorkbenchPage page : window.getPages())
        {
            for (IViewReference ref : page.getViewReferences())
                applyTitle(ref.getView(false));
        }
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                applyTitle(partOf(ref));
            }

            @Override
            public void partVisible(IWorkbenchPartReference ref)
            {
                applyTitle(partOf(ref));
            }
        });
    }

    private static IWorkbenchPart partOf(IWorkbenchPartReference ref)
    {
        return ref != null ? ref.getPart(false) : null;
    }

    /**
     * То же имя — в списке окна «Показать панель» (и в быстром доступе).
     *
     * <p>Вкладка открытой панели берёт имя из {@code MPart} (см. {@link #applyTitle}), а список
     * представлений строится не по открытым панелям, а по дескрипторам модели e4
     * ({@code MApplication.getDescriptors()}, {@code ShowViewDialog}). Пока переименован только
     * {@code MPart}, в списке остаётся штатное «Ошибки конфигурации» — одна и та же панель
     * называется по-разному в двух местах интерфейса.
     *
     * <p>Дескрипторы собираются из реестра расширений при каждом запуске, поэтому подпись
     * ставится заново на старте и никуда не сохраняется.
     */
    private static void applyDescriptorTitle(IWorkbench workbench)
    {
        MApplication application = workbench.getService(MApplication.class);
        if (application == null)
            return;
        boolean enabled = ComfortSettings.isReplaceListFiltersEnabled();
        for (MPartDescriptor descriptor : application.getDescriptors())
        {
            if (!ProblemViewMarkers.PROBLEM_VIEW_ID.equals(descriptor.getElementId()))
                continue;
            String wanted = enabled ? VIEW_TITLE : stockLabel(descriptor, descriptor.getLabel());
            if (wanted != null && !wanted.equals(descriptor.getLabel()))
            {
                descriptor.setLabel(wanted);
                Debug.log("applyDescriptorTitle: " + wanted); //$NON-NLS-1$
            }
        }
    }

    /**
     * Штатное имя панели, запомненное до первого переименования: при выключенном
     * «Улучшать списки» имя надо вернуть, а взять его больше неоткуда — в модели e4
     * уже стоит наше.
     *
     * @param owner {@code MPart} панели или её {@code MPartDescriptor}
     * @param current текущее имя (наше или ещё штатное)
     * @return штатное имя или {@code null}, если оно ни разу не наблюдалось
     */
    private static String stockLabel(Object owner, String current)
    {
        synchronized (stockLabels)
        {
            if (current != null && !VIEW_TITLE.equals(current))
                stockLabels.put(owner, current);
            return stockLabels.get(owner);
        }
    }

    /**
     * Имя панели живёт в модели e4, а не в самом {@code IViewPart}: штатный
     * {@code setPartName} у чужой панели недоступен, зато {@code MPart.setLabel}
     * меняет и заголовок вкладки, и подпись в списке представлений.
     */
    private static void applyTitle(IWorkbenchPart part)
    {
        if (!(part instanceof IViewPart view) || !isProblemView(view))
            return;
        if (ComfortSettings.resetProblemViewUpdateGateOnFirstOpen())
            syncUpdateGateCommandState(false);
        Object mpart = view.getSite().getService(MPart.class);
        if (mpart instanceof MPart model)
        {
            String wanted = ComfortSettings.isReplaceListFiltersEnabled()
                ? VIEW_TITLE : stockLabel(model, model.getLabel());
            if (wanted != null && !wanted.equals(model.getLabel()))
            {
                model.setLabel(wanted);
                Debug.log("applyTitle: " + wanted); //$NON-NLS-1$
            }
        }
        showSuppressIssueToolbarButton(view);
        Display.getDefault().asyncExec(() -> showSuppressIssueToolbarButton(view));
        CreationDateSorting.enable(view);
        SelectionKeeper.install(view);
        installResultChangeGate(view);
        installScopeLabel(view);
        installOpenOverride(view);
        installComfortScope(view);
        UpdateWaitIndicator.install(view);
        refreshComfortScope(view);
    }

    /** Открывает панель с точным отбором по коду проверки (issue 750). */
    static void showForCheck(CheckUid uid, IProject project)
    {
        if (uid == null)
            return;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null ? window.getActivePage() : null;
        if (page == null)
            return;
        try
        {
            // Инициализируем метаданные проекта, из настроек которого вызвана команда.
            // Выбор хранит CheckUid; внутренние коды получаем для всех проектов отдельно.
            ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
            if (project != null && checks == null && !ValidationChecksFilterHook.isInternalBslCheckUid(uid))
                throw new IllegalStateException("Служба проверок недоступна"); //$NON-NLS-1$
            if (project != null && !ValidationChecksFilterHook.isInternalBslCheckUid(uid))
                checks.getShortUid(uid, project);
            IViewPart view = page.showView(ProblemViewMarkers.PROBLEM_VIEW_ID);
            UpdateWaitIndicator.install(view);
            // partOpened может прийти до создания контролов; после showView поля уже готовы.
            UpdateWaitIndicator.wrapMarkerManager(view);
            UpdateWaitIndicator.setCheckCode(view, uid);
        }
        catch (PartInitException | RuntimeException e)
        {
            ToastNotification.show("Найти проблемы", "Не удалось установить отбор: " + e.getMessage(), 8_000); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    static void showAutomaticModuleChecks(IProject project, IFile module)
    {
        IWorkbenchPage page = Global.getActivePage();
        if (page == null || !project.isAccessible())
            return;
        try
        {
            IViewPart view = page.showView(ProblemViewMarkers.PROBLEM_VIEW_ID);
            ClassLoader loader = view.getClass().getClassLoader();
            Object filters = problemFilters(loader);
            Object selection;
            if (module == null)
                selection = newProjectScopeSelection(loader, project);
            else
            {
                Set<EObject> objects = new LinkedHashSet<>();
                for (String id : ComfortCheckRecompute.moduleMarkerIds(module))
                {
                    // «Текущий элемент» преобразует URI объекта без фрагмента в OBJECT_ID.
                    var target = com._1c.g5.v8.dt.bsl.model.BslFactory.eINSTANCE.createModule();
                    ((InternalEObject)target).eSetProxyURI(URI.createURI(id));
                    objects.add(target);
                }
                selection = newObjectsScopeSelection(loader, Map.of(project, objects), project);
            }
            if (filters == null || selection == null)
                throw new IllegalStateException("Отбор панели недоступен");
            ProblemViewComfortScope.setMode(ProblemViewComfortScope.Mode.NONE);
            clearComfortScope(view, filters, loader);
            UpdateWaitIndicator.clearCheckCodeForReset(view);
            Global.setField(view, "scopeSelection", selection); //$NON-NLS-1$
            forceComfortScope(filters, loader, module == null ? SCOPE_CURRENT_PROJECT : SCOPE_CURRENT_ELEMENT);
            CreationDateSorting.sortNewestFirst(view);
            Global.invokeVoid(filters, "update"); //$NON-NLS-1$
            Global.tempLog("bsl-partial-validation-notification", "panel project=" + project.getName()
                + " module=" + module + " filter=" + ProblemViewMarkers.currentFilter(view));
        }
        catch (Exception | LinkageError failure)
        {
            Global.tempLogException("bsl-partial-validation-notification", "panel project=" + project.getName(), failure);
            ToastNotification.show("Автопроверка модулей", "Не удалось настроить панель проблем.", 5_000);
        }
    }

    /**
     * Панель «Проблемы конфигурации» по проекту: отбор по проверке и поиск по подстроке.
     * Область — весь проект, чтобы проблемы других модулей не скрывал «Текущий объект».
     */
    static void showForCheckAndText(CheckUid uid, IProject project, String text)
    {
        if (uid == null || project == null)
            return;
        Display display = Display.getDefault();
        // Мастер выделяет созданный модуль в следующих asyncExec — область ставим после этого.
        display.asyncExec(() -> display.asyncExec(() ->
        {
            holdProjectScope = true;
            showForCheck(uid, project);
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window != null ? window.getActivePage() : null;
            IViewPart view = page != null ? page.findView(ProblemViewMarkers.PROBLEM_VIEW_ID) : null;
            if (view == null)
            {
                holdProjectScope = false;
                return;
            }
            widenScopeToProject(view, project);
            try
            {
                UpdateWaitIndicator.setCheckCode(view, uid);
            }
            catch (RuntimeException e)
            {
                ToastNotification.show("Новый общий модуль", //$NON-NLS-1$
                    "Не удалось установить отбор: " + e.getMessage(), 8_000); //$NON-NLS-1$
            }
            applyProblemSearch(view, text);
        }));
    }

    /** Область «Текущий проект» для {@code project}. «Показывать все» не трогает — оно шире. */
    private static void widenScopeToProject(IViewPart view, IProject project)
    {
        ClassLoader loader = view.getClass().getClassLoader();
        Object filters = problemFilters(loader);
        if (filters == null)
            return;
        if (Boolean.TRUE.equals(Global.invoke(filters, "isShowAll"))) //$NON-NLS-1$
            return;
        Object selection = newProjectScopeSelection(loader, project);
        if (selection != null)
            Global.setField(view, "scopeSelection", selection); //$NON-NLS-1$
        forceComfortScope(filters, loader, SCOPE_CURRENT_PROJECT);
        Global.invoke(filters, "update"); //$NON-NLS-1$
    }

    private static void applyProblemSearch(IViewPart view, String text)
    {
        if (text == null || text.isBlank())
            return;
        TreeViewer viewer = view.getAdapter(TreeViewer.class);
        if (viewer != null && viewer.getTree() != null && !viewer.getTree().isDisposed())
        {
            SearchBox search = UpdateWaitIndicator.findProblemSearchBox(viewer.getTree().getParent());
            if (search != null && !search.isDisposed())
                search.setText(text);
        }
        Global.invokeVoid(view, "search", text); //$NON-NLS-1$
    }

    /**
     * Показывает панель и выделяет в ней проблему (кнопка подсказки маркера в модуле, issue 1013).
     * Строку ищет то же восстановление текущей строки, что и после перестроения списка.
     */
    static void revealMarker(Marker marker)
    {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null ? window.getActivePage() : null;
        if (page == null || marker == null)
            return;
        try
        {
            IViewPart view = page.showView(ProblemViewMarkers.PROBLEM_VIEW_ID);
            SelectionKeeper.install(view);
            SelectionKeeper.reveal(view, marker, 0);
        }
        catch (PartInitException | RuntimeException e)
        {
            ToastNotification.show("Найти в панели", "Не удалось показать проблему: " + e.getMessage(), 8_000); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    /** Выбранный вид проверки для ручного запуска в текущей области панели. */
    static CheckUid selectedCheck(IViewPart view)
    {
        UpdateWaitIndicator.State state = UpdateWaitIndicator.stateOf(view);
        return state != null ? state.checkUid : null;
    }

    /** Точный отбор нужен и потребителям currentFilter(), который EDT строит заново. */
    static MarkerFilter withCheckCode(IWorkbenchPart part, MarkerFilter filter)
    {
        UpdateWaitIndicator.State state = part instanceof IViewPart view ? UpdateWaitIndicator.stateOf(view) : null;
        String checkId = state != null ? state.checkId : null;
        return checkId != null ? UpdateWaitIndicator.applyCheckCode(filter, state.checkCodes) : filter;
    }

    /**
     * EDT прячет штатную кнопку «Подавить ошибку» через visibleWhen по выделению.
     * Из-за этого меняется высота области списка при выборе и снятии выбора.
     * Кнопка остаётся на месте, а доступность команды по-прежнему определяет EDT.
     */
    private static void showSuppressIssueToolbarButton(IViewPart view)
    {
        if (view.getSite() == null)
            return;
        Object part = view.getSite().getService(MPart.class);
        if (!(part instanceof MPart model))
            return;
        MToolBar toolbar = model.getToolbar();
        if (toolbar == null)
            return;
        for (MToolBarElement element : toolbar.getChildren())
        {
            if (!(element instanceof MHandledToolItem item) || item.getCommand() == null
                || !SUPPRESS_ISSUE_COMMAND_ID.equals(item.getCommand().getElementId()))
                continue;
            if (item.getVisibleWhen() != null)
                item.setVisibleWhen(null);
            if (!item.isVisible())
                item.setVisible(true);
        }
    }

    /**
     * Панель обновляется, только когда изменился её собственный результат.
     *
     * <p>Штатно панель слушает изменения маркеров <b>всего проекта</b>
     * ({@code LazyProblemView.updateListener} у {@code IMarkerManagerV2}) и на каждое такое
     * событие перестраивает дерево и переписывает надпись с итогами. Пока по конфигурации идёт
     * проверка, коммиттер маркеров рассылает событие примерно раз в полторы секунды, и панель
     * моргает целиком, даже если под текущим отбором ничего не поменялось: дерево перерисовывается,
     * а надпись на миг теряет дописанное «Область: …».
     *
     * <p>Штатный слушатель подменяется обёрткой, и решение принимается <b>по отбору панели, а не
     * по её содержимому</b>: {@link MarkerChangeTap} знает, какие объекты попали в текущую пачку
     * коммита маркеров, и событие не передаётся только тогда, когда ни один из них не входит в
     * отбор панели. В область входят и пути {@code *.bsl} выбранных объектов: коммиттер
     * помечает uncommitted путь файла, а штатный отбор «Текущий элемент» часто отдаёт только
     * числовой {@code bmGetId} формы. Проверка стоит O(размера отбора), хранилище маркеров
     * не читается.
     *
     * <p>Сомнение всегда в пользу обновления: наблюдатель пачки не установлен, пачку не удалось
     * разобрать, отбор не снят или в нём нет объектов — событие проходит, то есть остаётся штатное
     * поведение.
     *
     * <p><b>Чего здесь больше нет и почему.</b> Прежняя редакция сверяла отпечаток результата
     * (количество и сумма хэшей маркеров под отбором). Отпечаток требовал чтения хранилища,
     * зависел от асинхронного снимка отбора и на области «Текущий элемент» всегда давал «0:0» —
     * то есть не отвечал на нужный вопрос. Отсюда росли костыли: перепроверки через 2 и 5 секунд
     * (событие могло прийти раньше публикации изменений) и аварийный клапан на минуту без
     * обновлений. Инцидент 08.09.2026: после сохранения модуля отпечаток «0:0» под отбором с
     * модулем сравнили с «0:0» под отбором без модуля, событие проглотили вместе с
     * перепроверками, и панель показала проблемы только после ручного переключения области.
     *
     * <p><b>Диагностика</b> (Журнал Комфорт, флажок «Вести журнал»): установка заслонки и
     * наблюдателя пачки, каждое решение с причиной, проекты события, сколько событий подряд не
     * передано, снятый отбор (отдельно помечается отбор «ВСЕГДА ЛОЖЬ» — его строит
     * {@code buildTreeFilter}, когда область ни во что не разрешилась).
     */
    private static void installResultChangeGate(IViewPart view)
    {
        try
        {
            if (gates.containsKey(view))
                return;
            Object manager = Global.getField(view, "markerManager"); //$NON-NLS-1$
            Object listener = Global.getField(view, "updateListener"); //$NON-NLS-1$
            if (!(manager instanceof IMarkerManagerV2 markerManager)
                || !(listener instanceof IMarkerUpdateListener stock))
            {
                String msg = "заслонка обновлений: поля панели не найдены — markerManager=" //$NON-NLS-1$
                    + className(manager) + ", updateListener=" + className(listener) //$NON-NLS-1$
                    + " (панель обновляется штатно)"; //$NON-NLS-1$
                Debug.log(msg);
                return;
            }
            logMarkerManagers(markerManager);
            MarkerChangeTap.get().install(markerManager);
            ResultChangeGate gate = new ResultChangeGate(view, stock);
            gates.put(view, gate);
            markerManager.removeListener(stock);
            markerManager.addListener(gate);
            gate.refreshFilterSnapshot();
            syncUpdateGateCommandState(ComfortSettings.isProblemViewUpdateGateEnabled());
            String installed = "заслонка обновлений: установлена на " + view.getClass().getName() //$NON-NLS-1$
                + ", штатный слушатель " + stock.getClass().getName() //$NON-NLS-1$
                + ", менеджер " + identity(markerManager) //$NON-NLS-1$
                + ", тумблер=" + ComfortSettings.isProblemViewUpdateGateEnabled(); //$NON-NLS-1$
            Debug.log(installed);
        }
        catch (RuntimeException e)
        {
            Debug.log("заслонка обновлений: не установлена — " + e); //$NON-NLS-1$
        }
    }

    /**
     * Тумблер тулбара: выключить заслонку — перечитать дерево по текущему отбору.
     * Включить — следующее событие снова идёт через сверку.
     */
    static void applyUpdateGateEnabled(boolean enabled)
    {
        ComfortSettings.setProblemViewUpdateGateEnabled(enabled);
        syncUpdateGateCommandState(enabled);
        if (enabled)
            return;
        for (ResultChangeGate gate : new java.util.ArrayList<>(gates.values()))
            gate.releaseHeldEvents();
    }

    static void syncUpdateGateCommandState(boolean enabled)
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commandService == null)
            return;
        Command command = commandService.getCommand(ProblemViewUpdateGateHandler.COMMAND_ID);
        if (command == null)
            return;
        State state = command.getState(RegistryToggleState.STATE_ID);
        if (state != null)
            state.setValue(Boolean.valueOf(enabled));
        commandService.refreshElements(ProblemViewUpdateGateHandler.COMMAND_ID, null);
    }

    private static volatile boolean markerManagersLogged;

    /** Однократно записывает, совпадает ли менеджер маркеров панели с сервисом EDT. */
    private static void logMarkerManagers(Object viewManager)
    {
        if (markerManagersLogged)
            return;
        markerManagersLogged = true;
        try
        {
            IMarkerManagerV2 serviceV2 = Global.getOsgiService(IMarkerManagerV2.class);
            IMarkerManager serviceV1 = Global.getOsgiService(IMarkerManager.class);
            String probe = "наблюдатель маркеров: менеджер панели " + identity(viewManager) //$NON-NLS-1$
                + ", сервис IMarkerManagerV2 " + identity(serviceV2) //$NON-NLS-1$
                + (serviceV2 == viewManager ? " (тот же экземпляр)" : " (ДРУГОЙ экземпляр)") //$NON-NLS-1$ //$NON-NLS-2$
                + ", сервис IMarkerManager " + identity(serviceV1); //$NON-NLS-1$
            Debug.log(probe);
        }
        catch (RuntimeException | LinkageError e)
        {
            Global.logError(Debug.TAG, "наблюдатель маркеров: не удалось сравнить менеджеры", e); //$NON-NLS-1$
        }
    }

    /** Класс и хэш объекта для журнала: по хэшу видно, один это экземпляр или разные. */
    private static String identity(Object value)
    {
        return value == null ? "нет" //$NON-NLS-1$
            : value.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(value)); //$NON-NLS-1$
    }

    /**
     * Что именно изменилось в текущей пачке коммита маркеров — сведения, которых нет в самом
     * событии ({@code MarkersChangedEvent} несёт только список проектов).
     *
     * <p><b>Откуда берутся.</b> Рассылает события {@code Committer}
     * ({@code com._1c.g5.v8.dt.internal.validation.marker}) — один на менеджер маркеров. Он копит
     * записи в очереди {@code records} и раз в такт (1500 мс, {@code e1c.dt.marker.commitIntervalMs})
     * забирает их через {@code poll()}, коммитит и рассылает событие. Самих маркеров в записи нет
     * ({@code commitLater} кладёт {@code COMMIT} с {@code markers = null}), но есть хранилище
     * проекта {@code ProjectMarkerStorage}, а у него — набор идентификаторов объектов, которые
     * уходят в этот коммит ({@code markUncommitted}, публичный {@code isUncommitted}).
     *
     * <p><b>Как вклиниваемся.</b> Обёртка очереди подключает наблюдение за наборами
     * {@code uncommittedIds} до помещения записи в очередь: {@code commitLater()} вызывает
     * {@code markUncommitted()} уже после {@code offer()}. Добавленные идентификаторы сохраняем
     * отдельно до сверки события; штатный {@code commit()} может очистить наборы раньше
     * {@code poll()}. Штатные операции наборов и очереди остаются у их исходных экземпляров.
     * При сверке сравниваем сохранённые идентификаторы с отбором, маркеры из индекса не читаем.
     *
     * <p><b>Почему так, а не отпечатком.</b> Отпечаток (количество и сумма хэшей маркеров под
     * отбором) требовал чтения хранилища, зависел от снимка отбора и не отвечал на нужный вопрос:
     * под отбором «Текущий элемент» он всегда выходил «0:0» и не менялся ни при появлении, ни при
     * исчезновении проблем модуля. На нём панель и застревала со старым списком.
     *
     * <p>Сомнение всегда в пользу обновления: если пачку не удалось разобрать, отбор не снят или
     * в нём нет объектов — событие проходит.
     */
    private static final class MarkerChangeTap
    {
        /** Класс отправителя событий; поле с его экземпляром ищем по имени класса. */
        private static final String COMMITTER_CLASS_SUFFIX = ".Committer"; //$NON-NLS-1$

        private static final String RECORDS_FIELD = "records"; //$NON-NLS-1$

        private static final String RECORD_STORAGE_FIELD = "storage"; //$NON-NLS-1$

        private static final String GET_PROJECT_NAME_METHOD = "getProjectName"; //$NON-NLS-1$

        /** Идентификаторы объектов отбора: больше — считаем отбор слишком широким и не решаем. */
        private static final int MAX_SCOPE_IDS = 200;

        /** Сколько последних снимков отбора учитывать — см. {@link #setScope}. */
        private static final int SCOPE_HISTORY = 3;

        /** Последние снимки отбора; область наблюдателя — их объединение. */
        private final java.util.ArrayDeque<Snapshot> scopeHistory = new java.util.ArrayDeque<>();

        /**
         * Путь модуля ({@code Module.bsl}) и числовой {@code bmGetId} одной формы
         * приходят в отборе вместе, а в следующем снимке путь часто пропадает.
         * Коммиттер при этом помечает uncommitted именно путь — без этой связи
         * {@code isUncommitted(Long)} даёт false и панель пропускает обновление.
         *
         * <p>Связи «числовой id ↔ путь модуля» из последних снимков отбора. Без ограничения эта карта
         * росла весь сеанс: по дампу 30.11.2026 под {@code MarkerChangeTap} — 190 МБ. Отбор панели
         * ограничен {@link #MAX_SCOPE_IDS}, так что последних 1024 пар с запасом хватает для связи
         * id и пути в соседних снимках. Доступ — только под {@code scopeHistory}.
         */
        private static final int RELATED_IDS_MAX = 1024;

        /** Максимум связанных id в одном множестве; как у {@link #MAX_SCOPE_IDS}. */
        private static final int RELATED_PER_ID_MAX = MAX_SCOPE_IDS;

        private final java.util.Map<Object, java.util.Set<Object>> relatedIds =
            new java.util.LinkedHashMap<>(256, 0.75f, true)
            {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<Object, java.util.Set<Object>> eldest)
                {
                    return size() > RELATED_IDS_MAX;
                }
            };

        private static final MarkerChangeTap INSTANCE = new MarkerChangeTap();

        /** Идентификаторы объектов из отбора панели; пусто — решать не по чему. */
        private volatile Object[] scopeIds = new Object[0];

        /**
         * Проекты отбора панели. Идентификаторы объектов ({@code bmGetId}) уникальны только внутри
         * проекта, поэтому запись чужого проекта с тем же числом дала бы ложное «наше» и лишнее
         * обновление; пусто — проект не ограничиваем.
         */
        private volatile java.util.Set<String> scopeProjects = java.util.Set.of();

        /** Наблюдатели хранилищ не удерживают закрытые проекты. */
        private final Map<Object, StorageJournal> storageJournals = new java.util.WeakHashMap<>();

        /** Копия id привязана к записи, а не ко всему хранилищу или интервалу таймера. */
        private final Map<Object, CommitChange> recordChanges = new java.util.WeakHashMap<>();

        /** Данные одного решения забираются вместе, без разрыва между счётчиками и флагами. */
        private final Object batchLock = new Object();

        private final Set<CommitChange> batchChanges = new java.util.LinkedHashSet<>();

        private int inspected;

        /** Пачку разобрать не удалось — что изменилось, неизвестно. */
        private boolean unknown;

        private volatile boolean installed;

        static MarkerChangeTap get()
        {
            return INSTANCE;
        }

        /** Подменяет очередь коммиттера обёрткой. Повторные вызовы дёшевы. */
        synchronized void install(Object markerManager)
        {
            if (installed)
                return;
            try
            {
                // Панель держит службу через прокси peaberry — у него нет ни полей, ни коммиттера
                Object owner = Global.unwrapServiceProxy(markerManager);
                Object committer = fieldByClassSuffix(owner, COMMITTER_CLASS_SUFFIX);
                if (committer == null)
                {
                    // Экземпляр панели и экземпляр службы могут быть разными, коммиттер — один
                    Object service = Global.unwrapServiceProxy(Global.getOsgiService(IMarkerManagerV2.class));
                    if (service != null && service != owner)
                    {
                        committer = fieldByClassSuffix(service, COMMITTER_CLASS_SUFFIX);
                        if (committer != null)
                            owner = service;
                    }
                }
                if (committer == null)
                {
                    String msg = "наблюдатель пачки: коммиттер не найден ни у " + className(markerManager) //$NON-NLS-1$
                        + ", ни у службы из реестра"; //$NON-NLS-1$
                    Debug.log(msg);
                    return;
                }
                Debug.log("наблюдатель пачки: коммиттер найден у " + className(owner)); //$NON-NLS-1$
                Object queue = Global.getField(committer, RECORDS_FIELD);
                if (!(queue instanceof java.util.Queue<?> raw))
                {
                    String msg = "наблюдатель пачки: поле " + RECORDS_FIELD + " не очередь"; //$NON-NLS-1$ //$NON-NLS-2$
                    Debug.log(msg);
                    return;
                }
                if (raw instanceof ObservingQueue)
                {
                    installed = true;
                    return;
                }
                @SuppressWarnings("unchecked")
                java.util.Queue<Object> delegate = (java.util.Queue<Object>)raw;
                java.lang.reflect.Field field = findField(committer.getClass(), RECORDS_FIELD);
                if (field == null)
                    return;
                field.setAccessible(true);
                field.set(committer, new ObservingQueue(delegate));
                for (Object record : delegate)
                    watchStorage(Global.getField(record, RECORD_STORAGE_FIELD));
                installed = true;
                Debug.log("наблюдатель пачки: очередь коммиттера подменена"); //$NON-NLS-1$
            }
            catch (Exception | LinkageError e)
            {
                Debug.log("наблюдатель пачки: не установлен — " + e); //$NON-NLS-1$
            }
        }

        /**
         * Повторная попытка установки: при открытии панели служба маркеров может быть ещё не
         * поднята, а другого случая вклиниться потом не представится.
         */
        void ensureInstalled()
        {
            if (!installed)
                install(Global.getOsgiService(IMarkerManagerV2.class));
        }

        /**
         * Идентификаторы объектов из отбора панели — по ним и спрашиваем хранилище.
         *
         * <p>Берётся <b>объединение последних {@value #SCOPE_HISTORY} снимков</b>, а не только
         * последний. Панель отдаёт свой отбор то полным, то усечённым: сразу после доставки
         * события она ещё перестраивается, текущий элемент не доразрешён, и из отбора пропадает
         * модуль ({@code OBJECT_ID + путь Module.bsl} → только {@code OBJECT_ID}). Решать по
         * такому снимку нельзя: коммиттер помечает uncommitted путь файла, {@code isUncommitted}
         * по числовому id даёт false, и панель пропускает обновление (журнал 10.09.2026).
         * Число и путь из одного снимка запоминаются и подставляются, пока число ещё в
         * объединении. Объединение смещает ошибку в безопасную сторону — в худшем случае
         * лишнее обновление.
         *
         * <p>Отбор «Текущий элемент» часто содержит только {@code Long} формы, а коммиттер
         * помечает путь {@code Module.bsl}. Связь из снимка тогда пустая: панель эти два
         * идентификатора в одном фильтре не отдаёт. Пути модулей выбранных объектов
         * дописываются из {@code scopeSelection} — тот же файл, что в {@code uncommittedIds}.
         */
        void setScope(MarkerFilter filter, java.util.Set<Object> extraIds)
        {
            java.util.LinkedHashSet<Object> ids = new java.util.LinkedHashSet<>();
            for (MarkerIndex index : new MarkerIndex[] { MarkerIndex.OBJECT_ID, MarkerIndex.TOP_OBJECT_ID })
            {
                java.util.Set<Object> values = filter.getValues(index);
                if (values == null)
                    continue;
                for (Object value : values)
                {
                    // -1 приходит из отбора «ВСЕГДА ЛОЖЬ»: такого объекта нет, совпасть не с чем
                    if (!Long.valueOf(-1L).equals(value))
                        ids.add(value);
                }
            }
            if (extraIds != null)
                ids.addAll(extraIds);
            // Проекты — из той же истории, что и идентификаторы: иначе идентификаторы прошлого
            // снимка остались бы в области, а проект уже не совпал бы, и изменения были бы
            // отброшены как чужие
            Snapshot snapshot = new Snapshot(ids, projectNames(filter));
            synchronized (scopeHistory)
            {
                scopeHistory.addLast(snapshot);
                while (scopeHistory.size() > SCOPE_HISTORY)
                    scopeHistory.removeFirst();
                java.util.LinkedHashSet<Object> unionIds = new java.util.LinkedHashSet<>();
                java.util.LinkedHashSet<String> unionProjects = new java.util.LinkedHashSet<>();
                for (Snapshot item : scopeHistory)
                {
                    unionIds.addAll(item.ids());
                    unionProjects.addAll(item.projects());
                }
                rememberRelations(ids);
                java.util.LinkedHashSet<Object> expanded = new java.util.LinkedHashSet<>(unionIds);
                for (Object id : unionIds)
                {
                    java.util.Set<Object> related = relatedIds.get(id);
                    if (related != null)
                        expanded.addAll(related);
                }
                int unionSize = expanded.size();
                scopeIds = unionSize > MAX_SCOPE_IDS ? new Object[0] : expanded.toArray();
                scopeProjects = unionProjects;
            }
        }

        /** Запоминает, какие пути модуля шли в одном снимке с какими числовыми id. */
        private void rememberRelations(java.util.Set<Object> snapshotIds)
        {
            java.util.ArrayList<Object> numbers = new java.util.ArrayList<>();
            java.util.ArrayList<Object> paths = new java.util.ArrayList<>();
            for (Object id : snapshotIds)
            {
                if (id instanceof String)
                    paths.add(id);
                else if (id instanceof Long || id instanceof Integer)
                    numbers.add(id);
            }
            if (numbers.isEmpty() || paths.isEmpty())
                return;
            for (Object number : numbers)
                addRelated(number, paths);
            for (Object path : paths)
                addRelated(path, numbers);
        }

        private void addRelated(Object key, java.util.Collection<?> related)
        {
            java.util.Set<Object> set = relatedIds.computeIfAbsent(key, ignored -> new java.util.LinkedHashSet<>());
            set.addAll(related);
            while (set.size() > RELATED_PER_ID_MAX)
            {
                java.util.Iterator<Object> it = set.iterator();
                if (!it.hasNext())
                    break;
                it.next();
                it.remove();
            }
        }

        /** Снимок отбора панели: объекты и проекты снимаются и учитываются вместе. */
        private record Snapshot(java.util.Set<Object> ids, java.util.Set<String> projects)
        {
        }

        /** Забирает решение по накопленной пачке и начинает копить заново. */
        Verdict take()
        {
            int records;
            boolean lost;
            Set<CommitChange> captured;
            synchronized (batchLock)
            {
                records = inspected;
                inspected = 0;
                lost = unknown;
                unknown = false;
                captured = new java.util.LinkedHashSet<>(batchChanges);
                batchChanges.clear();
            }
            Object[] ids = scopeIds;
            Set<String> projects = scopeProjects;
            boolean sawHit = false;
            for (CommitChange change : captured)
            {
                Set<Object> changes = change.ids;
                boolean ownProject = projects.isEmpty() || projects.contains(change.project);
                if (!ownProject)
                    continue;
                if (changes == null || changes.isEmpty())
                {
                    lost = true;
                    continue;
                }
                if (changes.contains(Long.valueOf(-1L)))
                    sawHit = true; // EDT помечает -1 изменения, относящиеся ко всему проекту.
                for (Object id : ids)
                    sawHit |= changes.contains(id);
            }
            clearCommitChanges(captured);

            if (!installed)
                return finishTake(false, false, "наблюдатель пачки не установлен"); //$NON-NLS-1$
            if (lost)
                return finishTake(false, sawHit, "в пачке есть общее уведомление или нет сведений об объектах"); //$NON-NLS-1$
            if (ids.length == 0)
                return finishTake(false, false, "в отборе панели нет объектов — решать не по чему"); //$NON-NLS-1$
            if (records == 0)
                return finishTake(false, false, "пачка пуста — сведений об изменениях нет"); //$NON-NLS-1$
            if (sawHit)
                return finishTake(false, true, "в пачке есть объект из отбора панели"); //$NON-NLS-1$
            return finishTake(true, false, "ни одна из " + records //$NON-NLS-1$
                + " записей пачки не тронула объекты отбора: " + previewIds(ids)); //$NON-NLS-1$
        }

        private static Verdict finishTake(boolean skip, boolean touched, String reason)
        {
            return new Verdict(skip, touched, reason);
        }

        private static void clearCommitChanges(Set<CommitChange> changes)
        {
            if (changes == null)
                return;
            int cleared = 0;
            for (CommitChange change : changes)
            {
                if (change != null)
                {
                    if (change.ids != null)
                        cleared++;
                    change.ids = null;
                }
            }
        }

        /** Область не анализируется: не удерживать копии id до будущего включения отбора. */
        void discard()
        {
            synchronized (batchLock)
            {
                clearCommitChanges(batchChanges);
                batchChanges.clear();
                inspected = 0;
                unknown = false;
            }
            synchronized (storageJournals)
            {
                for (StorageJournal journal : storageJournals.values())
                    journal.nextCommit.remove();
            }
            synchronized (recordChanges)
            {
                clearCommitChanges(new java.util.LinkedHashSet<>(recordChanges.values()));
                recordChanges.clear();
            }
        }

        /**
         * Пути {@code *.bsl} выбранных в панели объектов. Коммиттер помечает
         * uncommitted именно их, а отбор панели — числовой {@code bmGetId}.
         */
        static java.util.Set<Object> modulePathsOf(IViewPart view)
        {
            java.util.LinkedHashSet<Object> paths = new java.util.LinkedHashSet<>();
            java.util.LinkedHashSet<Object> numbers = new java.util.LinkedHashSet<>();
            Object selection = Global.getField(view, "scopeSelection"); //$NON-NLS-1$
            Object objects = selection == null ? null : Global.invoke(selection, "getSelectedObjects"); //$NON-NLS-1$
            if (objects instanceof Map<?, ?> byProject)
            {
                for (Object perProject : byProject.values())
                {
                    if (!(perProject instanceof Collection<?> items))
                        continue;
                    for (Object item : items)
                    {
                        if (item instanceof IBmObject bm)
                            numbers.add(Long.valueOf(bm.bmGetId()));
                        if (item instanceof EObject object)
                            addBslPaths(NavigatorResourceResolver.resolve(object), paths);
                    }
                }
            }
            UpdateWaitIndicator.rememberLiveModuleIds(view, numbers, paths);
            return paths;
        }

        private static void addBslPaths(IResource resource, java.util.Set<Object> paths)
        {
            if (resource instanceof IFile file)
            {
                if ("bsl".equalsIgnoreCase(file.getFileExtension())) //$NON-NLS-1$
                    paths.add(file.getFullPath().toString());
                resource = file.getParent();
            }
            if (!(resource instanceof IContainer folder) || !folder.isAccessible())
                return;
            try
            {
                folder.accept(member ->
                {
                    if (member instanceof IFile file && "bsl".equalsIgnoreCase(file.getFileExtension())) //$NON-NLS-1$
                        paths.add(file.getFullPath().toString());
                    return paths.size() < MAX_SCOPE_IDS;
                });
            }
            catch (CoreException ignored)
            {
                // без путей заслонка не узнает модуль — останется только числовой id
            }
        }

        /** Имена проектов отбора: в значениях {@code PROJECT} лежат сами {@link IProject}. */
        private static java.util.Set<String> projectNames(MarkerFilter filter)
        {
            java.util.Set<Object> values = filter.getValues(MarkerIndex.PROJECT);
            if (values == null || values.isEmpty())
                return java.util.Set.of();
            java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
            for (Object value : values)
            {
                if (value instanceof IProject project)
                    names.add(project.getName());
            }
            return names;
        }

        /**
         * Идентификаторы отбора для журнала: по ним видно, в той ли форме они, что и в хранилище
         * (у одного и того же модуля это либо число {@code bmGetId}, либо путь к файлу).
         */
        private static String previewIds(Object[] ids)
        {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < ids.length && i < 8; i++)
                text.append(i == 0 ? "" : ", ").append(describeId(ids[i])); //$NON-NLS-1$ //$NON-NLS-2$
            if (ids.length > 8)
                text.append(", … всего ").append(ids.length); //$NON-NLS-1$
            return text.toString();
        }

        private static String describeId(Object id)
        {
            if (id == null)
                return "null"; //$NON-NLS-1$
            return id.getClass().getSimpleName() + ":" + id; //$NON-NLS-1$
        }

        /**
         * Подключает сохранение идентификаторов до markUncommitted(). В EDT оба элемента
         * uncommittedIds создаются в конструкторе как Set и затем только читаются/очищаются.
         * Наблюдатель сохраняет addAll даже при повторном добавлении уже существующих id.
         */
        private StorageJournal watchStorage(Object storage)
        {
            if (storage == null)
                return null;
            synchronized (storageJournals)
            {
                StorageJournal existing = storageJournals.get(storage);
                if (existing != null)
                    return existing;
                Object raw = Global.getField(storage, "uncommittedIds"); //$NON-NLS-1$
                Object name = Global.invoke(storage, GET_PROJECT_NAME_METHOD);
                if (!(raw instanceof Set<?>[] stores) || !(name instanceof String project))
                    return null;
                for (Set<?> store : stores)
                    if (store == null)
                        return null;
                StorageJournal journal = new StorageJournal(project);
                for (int i = 0; i < stores.length; i++)
                {
                    @SuppressWarnings("unchecked")
                    Set<Object> delegate = (Set<Object>)stores[i];
                    stores[i] = new ObservingIds(delegate, journal);
                }
                storageJournals.put(storage, journal);
                return journal;
            }
        }

        /**
         * commitLater() в том же потоке после offer(COMMIT) вызывает markUncommitted(),
         * который делает addAll(ids). Контекст потока связывает эти два вызова, даже если
         * коммиттер успеет забрать запись до addAll. CHECK_DUPLICATES приходит уже после них.
         */
        private void prepareRecord(Object record)
        {
            Object storage = Global.getField(record, RECORD_STORAGE_FIELD);
            StorageJournal journal = watchStorage(storage);
            Object rawType = Global.getField(record, "type"); //$NON-NLS-1$
            if (journal != null && rawType instanceof Enum<?> type && "COMMIT".equals(type.name())) //$NON-NLS-1$
            {
                CommitChange change = new CommitChange(journal.project);
                synchronized (recordChanges)
                {
                    recordChanges.put(record, change);
                }
                journal.nextCommit.set(change);
            }
        }

        /** Осматривает тип записи; идентификаторы берём из журнала добавлений, а не после clear(). */
        private void inspect(Object record)
        {
            try
            {
                Object storage = Global.getField(record, RECORD_STORAGE_FIELD);
                Object recordType = Global.getField(record, "type"); //$NON-NLS-1$
                // Этот тип записи нужен только штатной диагностике дубликатов. Он не
                // коммитит маркеры и не добавляет проект в событие обновления.
                if (recordType instanceof Enum<?> type && "CHECK_DUPLICATES".equals(type.name())) //$NON-NLS-1$
                    return;
                Object project = storage == null ? null : Global.invoke(storage, GET_PROJECT_NAME_METHOD);
                CommitChange change;
                synchronized (recordChanges)
                {
                    change = recordChanges.remove(record);
                }
                synchronized (batchLock)
                {
                    inspected++;
                    if (!(project instanceof String name))
                    {
                        unknown = true;
                        return;
                    }
                    if (change != null)
                        batchChanges.add(change);
                    if (!scopeProjects.isEmpty() && !scopeProjects.contains(name))
                        return;
                    if (change == null)
                    {
                        // NOTIFY сообщает только о проекте. Для COMMIT без подключённого
                        // наблюдателя (например, уже стоявшего в очереди) данных тоже нет.
                        unknown = true;
                    }
                }
            }
            catch (Exception | LinkageError e)
            {
                synchronized (batchLock)
                {
                    unknown = true;
                }
                Debug.log("наблюдатель пачки: запись не разобрана — " + e); //$NON-NLS-1$
            }
        }

        /** Полная копия идентификаторов одной записи COMMIT, не зависящая от clear(). */
        private static final class CommitChange
        {
            final String project;

            volatile Set<Object> ids;

            CommitChange(String project)
            {
                this.project = project;
            }
        }

        /** Контекст производителя записи; не смешивает параллельные проверки разных потоков. */
        private static final class StorageJournal
        {
            final String project;

            final ThreadLocal<CommitChange> nextCommit = new ThreadLocal<>();

            StorageJournal(String project)
            {
                this.project = project;
            }

            void remember(Collection<?> ids)
            {
                CommitChange change = nextCommit.get();
                nextCommit.remove();
                if (change != null)
                    change.ids = java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(ids));
            }
        }

        /** Все штатные операции идут в исходный concurrent Set; добавления ещё и запоминаются. */
        private static final class ObservingIds extends java.util.AbstractSet<Object>
        {
            private final Set<Object> delegate;

            private final StorageJournal journal;

            ObservingIds(Set<Object> delegate, StorageJournal journal)
            {
                this.delegate = delegate;
                this.journal = journal;
            }

            @Override
            public boolean add(Object id)
            {
                boolean result = delegate.add(id);
                journal.remember(java.util.Collections.singleton(id));
                return result;
            }

            @Override
            public boolean addAll(Collection<?> ids)
            {
                boolean result = delegate.addAll(ids);
                journal.remember(ids);
                return result;
            }

            @Override
            public boolean contains(Object id)
            {
                return delegate.contains(id);
            }

            @Override
            public boolean remove(Object id)
            {
                return delegate.remove(id);
            }

            @Override
            public void clear()
            {
                delegate.clear();
            }

            @Override
            public java.util.Iterator<Object> iterator()
            {
                return delegate.iterator();
            }

            @Override
            public int size()
            {
                return delegate.size();
            }
        }

        /** Первое поле объекта, тип которого оканчивается на {@code suffix}. */
        private static Object fieldByClassSuffix(Object owner, String suffix)
            throws ReflectiveOperationException
        {
            for (Class<?> type = owner.getClass(); type != null && type != Object.class; type =
                type.getSuperclass())
            {
                for (java.lang.reflect.Field field : type.getDeclaredFields())
                {
                    if (!field.getType().getName().endsWith(suffix))
                        continue;
                    field.setAccessible(true);
                    Object value = field.get(owner);
                    if (value != null)
                        return value;
                }
            }
            return null;
        }

        private static java.lang.reflect.Field findField(Class<?> type, String name)
        {
            for (Class<?> current = type; current != null && current != Object.class; current =
                current.getSuperclass())
            {
                try
                {
                    return current.getDeclaredField(name);
                }
                catch (NoSuchFieldException ignored)
                {
                    // ищем дальше по иерархии
                }
            }
            return null;
        }

        /** Решение по пачке: передавать событие панели или нет. */
        private record Verdict(boolean skip, boolean touched, String reason)
        {
        }

        /**
         * Очередь записей коммиттера: работает как исходная, но на выдаче записи успевает
         * осмотреть её. Коммиттер разбирает очередь только через {@code poll()}.
         */
        private static final class ObservingQueue
            extends java.util.AbstractQueue<Object>
        {
            private final java.util.Queue<Object> delegate;

            ObservingQueue(java.util.Queue<Object> delegate)
            {
                this.delegate = delegate;
            }

            @Override
            public boolean offer(Object record)
            {
                try
                {
                    INSTANCE.prepareRecord(record);
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    // Не мешаем штатной очереди при недоступности наблюдателя.
                }
                return delegate.offer(record);
            }

            @Override
            public Object poll()
            {
                Object record = delegate.poll();
                if (record != null)
                    INSTANCE.inspect(record);
                return record;
            }

            @Override
            public Object peek()
            {
                return delegate.peek();
            }

            @Override
            public java.util.Iterator<Object> iterator()
            {
                return delegate.iterator();
            }

            @Override
            public int size()
            {
                return delegate.size();
            }
        }
    }

    /** См. {@link #installResultChangeGate(IViewPart)}. */
    private static final class ResultChangeGate implements IMarkerUpdateListener
    {
        /** Пауза перед решением: события коммиттера идут пачками, решать на каждое незачем. */
        private static final int EVALUATE_DELAY_MS = 100;

        /** Как часто спрашивать, закончились ли проверки текущего проекта. */
        private static final int SOURCE_IDLE_POLL_MS = 400;

        /**
         * Сколько ждём {@code isIdle()} проекта. Конвейер производных данных может навсегда
         * остаться «занятым» (сегмент активен, очередь пуста — дамп 20.11.2026 09:35:57),
         * и тогда индикатор не гаснет никогда.
         */
        private static final long SOURCE_BUSY_MAX_MS = 60_000L;

        /**
         * После {@code isIdle()} ещё один такт: следующая пачка маркеров часто
         * приходит через ~1 с. Не держим спиннер десятки секунд на индекс Lucene.
         */
        private static final int SOURCE_IDLE_SETTLE_MS = 400;

        /** Сколько символов описания отбора писать в журнал. */
        private static final int FILTER_LOG_LIMIT = 400;

        private final IViewPart view;

        private final IMarkerUpdateListener stock;

        /** Отбор панели, снятый в UI-потоке: в потоке события его строить нельзя. */
        private volatile MarkerFilter filterSnapshot;

        /** При отборе по подсистемам не определяем принадлежность изменённых объектов. */
        private volatile boolean subsystemFilterActive = true;

        /** «Показывать все» снимает отбор по области, поэтому анализировать принадлежность нельзя. */
        private volatile boolean showAllActive = true;

        /** В этих областях события объединяем, но не делим на «свои» и «чужие». */
        private boolean skipOwnershipAnalysis()
        {
            return showAllActive || subsystemFilterActive
                || ProblemViewComfortScope.mode() != ProblemViewComfortScope.Mode.NONE;
        }

        /**
         * Последнее событие, ожидающее сверки. Сверка его забирает: иначе поле остаётся
         * заполненным навсегда и каждое следующее событие выглядит как вытеснившее несверенное.
         */
        private final java.util.concurrent.atomic.AtomicReference<MarkersChangedEvent> pending =
            new java.util.concurrent.atomic.AtomicReference<>();

        /** Диагностика: описание снятого отбора и когда он снят. */
        private volatile String filterDescription = "нет"; //$NON-NLS-1$

        private volatile long filterSnapshotAt;

        /** Диагностика: сколько событий подряд не дошло до панели. */
        private volatile int swallowedInRow;

        /** Диагностика: сколько всего событий пришло и сколько дошло до панели. */
        private volatile int eventCount;

        private volatile int passedCount;

        /** Диагностика: когда событие последний раз доходило до панели. */
        private volatile long lastPassedAt;

        /** Решение принимается в своей задаче: событие приходит в потоке коммиттера маркеров. */
        private final Job evaluateJob;

        /** Спиннер, пока проверки ещё считают объекты текущей области. */
        private final Job sourceIdleJob;

        /** Когда {@code isIdle()} стал true; 0 — сейчас не idle. */
        private volatile long sourceIdleSince;

        ResultChangeGate(IViewPart view, IMarkerUpdateListener stock)
        {
            this.view = view;
            this.stock = stock;
            // Приведение обязательно: Job.create перегружен под ICoreRunnable и IJobFunction,
            // а лямбда без результата подходит обеим
            this.evaluateJob = Job.create("Комфорт: сверка результата панели проблем", //$NON-NLS-1$
                (ICoreRunnable)monitor -> evaluate());
            this.evaluateJob.setSystem(true);
            this.sourceIdleJob = Job.create("Комфорт: ожидание расчёта проверок панели проблем", //$NON-NLS-1$
                (ICoreRunnable)monitor -> retryWhenSourceIdle());
            this.sourceIdleJob.setSystem(true);
        }

        @Override
        public void handleMarkersChanged(MarkersChangedEvent event)
        {
            if (!ComfortSettings.isReplaceListFiltersEnabled()
                || !ComfortSettings.isProblemViewUpdateGateEnabled())
            {
                MarkerChangeTap.get().discard();
                stock.handleMarkersChanged(event);
                return;
            }
            // Считать отпечаток прямо здесь нельзя: это поток коммиттера маркеров, он в этот
            // момент держит хранилище — читать его отсюда и задерживать коммит одинаково плохо
            eventCount++;
            MarkersChangedEvent previous = pending.getAndSet(event);
            if (previous != null)
            {
                // Пачка схлопывается в одну сверку: проекты вытесненного события в отпечаток
                // уже не попадут, и его изменения до панели могут не дойти вовсе
                Debug.log("заслонка обновлений: событие " + eventCount //$NON-NLS-1$
                    + " вытеснило несверенное предыдущее (проекты " //$NON-NLS-1$
                    + changedProjectNames(previous) + ")"); //$NON-NLS-1$
            }
            evaluateJob.cancel();
            evaluateJob.schedule(EVALUATE_DELAY_MS);
        }

        /**
         * Решение по событию: обновлять панель или нет.
         *
         * <p>Ничего не читает из хранилища маркеров коммиттера. Всё, что нужно для отсечения
         * чужих объектов, уже известно {@link MarkerChangeTap}. Если ни один из них не входит в
         * отбор панели — список от этой пачки не изменится, и обновлять нечего. Своё — сразу
         * панели. Спиннер горит, пока проверки этой области ещё считают: список неполный.
         * Индекс Lucene по таймауту не ждём.
         */
        private void evaluate()
        {
            MarkersChangedEvent event = pending.getAndSet(null);
            if (event == null)
                return;
            try
            {
                if (skipOwnershipAnalysis())
                {
                    MarkerChangeTap.get().discard();
                    applySourceWait(!isSourceIdle(event, filterSnapshot));
                    deliver(event, "без анализа «свой/чужой»"); //$NON-NLS-1$
                    return;
                }
                MarkerChangeTap.get().ensureInstalled();
                MarkerChangeTap.Verdict verdict = MarkerChangeTap.get().take();
                if (verdict.skip())
                {
                    swallowedInRow++;
                    // Изменения не касаются объектов отбора — списку меняться не с чего, ждать
                    // нечего. Раньше индикатор снимался только по общему isIdle() проекта, и на
                    // расширенной проверке всей конфигурации он висел минутами при полном списке
                    applySourceWait(false);
                    String msg ="заслонка обновлений: событие " + eventCount + " (проекты " //$NON-NLS-1$ //$NON-NLS-2$
                        + changedProjectNames(event) + ") не передано — " + verdict.reason() //$NON-NLS-1$
                        + ", подряд не передано " + swallowedInRow //$NON-NLS-1$
                        + ", отбор снят " + sinceText(filterSnapshotAt) + ": " + filterDescription; //$NON-NLS-1$
                    Debug.log(msg);
                    return;
                }
                boolean sourceIdle = isSourceIdle(event, filterSnapshot);
                applySourceWait(!sourceIdle);
                deliver(event, verdict.reason());
            }
            catch (Throwable t)
            {
                // Ошибка здесь означает, что событие до панели не дошло и уже не дойдёт:
                // повторного события про это изменение маркеров не будет
                Global.logError(Debug.TAG, "заслонка обновлений: решение сорвалось, событие " //$NON-NLS-1$
                    + eventCount + " потеряно", t); //$NON-NLS-1$
                throw t;
            }
        }

        private boolean isSourceIdle(MarkersChangedEvent event, MarkerFilter snapshot)
        {
            try
            {
                IProject project = firstChangedProject(event);
                if (project == null && snapshot != null)
                {
                    Set<Object> values = snapshot.getValues(MarkerIndex.PROJECT);
                    if (values != null)
                    {
                        for (Object value : values)
                        {
                            if (value instanceof IProject found)
                            {
                                project = found;
                                break;
                            }
                        }
                    }
                }
                if (project == null)
                    return true;
                IDerivedDataManagerProvider provider =
                    Global.getOsgiService(IDerivedDataManagerProvider.class);
                IDerivedDataManager manager = provider != null ? provider.get(project) : null;
                return manager == null || manager.isIdle();
            }
            catch (RuntimeException | LinkageError ignored)
            {
                return true;
            }
        }

        private static IProject firstChangedProject(MarkersChangedEvent event)
        {
            Collection<IProject> changed = event != null ? event.getChangedProjects() : null;
            if (changed == null)
                return null;
            for (IProject project : changed)
            {
                if (project != null && project.isAccessible())
                    return project;
            }
            return null;
        }

        private void applySourceWait(boolean busy)
        {
            if (busy)
                sourceIdleSince = 0;
            UpdateWaitIndicator.setWaitingForIndex(view, busy);
            if (busy)
                sourceIdleJob.schedule(SOURCE_IDLE_POLL_MS);
            else
                sourceIdleJob.cancel();
        }

        private void retryWhenSourceIdle()
        {
            if (view.getSite() == null)
            {
                UpdateWaitIndicator.setWaitingForIndex(view, false);
                return;
            }
            if (!isSourceIdle(null, filterSnapshot))
            {
                UpdateWaitIndicator.State waitState = UpdateWaitIndicator.stateOf(view);
                long busyMs = waitState != null && waitState.waitingSince != 0
                    ? System.currentTimeMillis() - waitState.waitingSince : 0;
                if (busyMs > SOURCE_BUSY_MAX_MS)
                {
                    UpdateWaitIndicator.setWaitingForIndex(view, false);
                    return;
                }
                sourceIdleSince = 0;
                sourceIdleJob.schedule(SOURCE_IDLE_POLL_MS);
                return;
            }
            long now = System.currentTimeMillis();
            if (sourceIdleSince == 0)
                sourceIdleSince = now;
            long waited = now - sourceIdleSince;
            if (waited < SOURCE_IDLE_SETTLE_MS)
            {
                sourceIdleJob.schedule(SOURCE_IDLE_POLL_MS);
                return;
            }
            UpdateWaitIndicator.setWaitingForIndex(view, false);
        }

        /** Тумблер выключили: перечитать дерево, включая уже отброшенные события. */
        synchronized void releaseHeldEvents()
        {
            if (view.getSite() == null)
                return;
            evaluateJob.cancel();
            sourceIdleJob.cancel();
            UpdateWaitIndicator.setWaitingForIndex(view, false);
            MarkersChangedEvent held = pending.getAndSet(null);
            if (stock instanceof DelayedMarkerUpdateListener listener)
            {
                // Так EDT обновляет панель при смене её отбора: новая задача заново читает
                // маркеры по getMarkerFilter(), даже если отложенного события уже нет.
                listener.scheduleUpdateJob(true);
                refreshFilterSnapshot();
                Debug.log("заслонка обновлений: тумблер выключен, дерево перечитывается по отбору"); //$NON-NLS-1$
            }
            else if (held != null)
            {
                deliver(held, "тумблер «Фильтр обновлений» выключен"); //$NON-NLS-1$
            }
        }

        /** Передаёт событие штатному слушателю панели. */
        private synchronized void deliver(MarkersChangedEvent event, String reason)
        {
            swallowedInRow = 0;
            passedCount++;
            lastPassedAt = System.currentTimeMillis();
            String msg = "заслонка обновлений: событие " + eventCount + " (проекты " //$NON-NLS-1$ //$NON-NLS-2$
                + changedProjectNames(event) + ") передано панели, всего передано " //$NON-NLS-1$
                + passedCount + " из " + eventCount + " — " + reason; //$NON-NLS-1$ //$NON-NLS-2$
            Debug.log(msg);
            stock.handleMarkersChanged(event);
            // Отбор мог измениться вместе с результатом (например, сменился текущий объект)
            refreshFilterSnapshot();
        }

        /** Снимает текущий отбор панели в UI-потоке — там его строить безопасно. */
        void refreshFilterSnapshot()
        {
            Display.getDefault().asyncExec(() ->
            {
                try
                {
                    if (view.getSite() == null)
                        return;
                    Object filters = problemFilters(view.getClass().getClassLoader());
                    showAllActive = filters == null
                        || Boolean.TRUE.equals(Global.invoke(filters, "isShowAll")); //$NON-NLS-1$
                    subsystemFilterActive = filters == null
                        || (SCOPE_SUBSYSTEM_FILTER.equals(scopeName(Global.invoke(filters, "getScope"))) //$NON-NLS-1$
                            && !showAllActive);
                    Object filter = Global.invoke(view, "getMarkerFilter"); //$NON-NLS-1$
                    if (filter instanceof MarkerFilter markerFilter)
                    {
                        filterSnapshot = markerFilter;
                        filterSnapshotAt = System.currentTimeMillis();
                        MarkerChangeTap.get().setScope(markerFilter, MarkerChangeTap.modulePathsOf(view));
                        String description = describeFilter(markerFilter);
                        if (!description.equals(filterDescription))
                        {
                            String msg = "заслонка обновлений: отбор панели снят заново — " + description //$NON-NLS-1$
                                + " (был " + filterDescription + ")"; //$NON-NLS-1$ //$NON-NLS-2$
                            Debug.log(msg);
                        }
                        filterDescription = description;
                    }
                    else
                    {
                        Debug.log("заслонка обновлений: панель вернула не отбор — " + className(filter)); //$NON-NLS-1$
                    }
                }
                catch (RuntimeException e)
                {
                    Global.logError(Debug.TAG, "заслонка обновлений: отбор панели не снят", e); //$NON-NLS-1$
                    filterSnapshot = null;
                    filterDescription = "нет"; //$NON-NLS-1$
                }
            });
        }

        /**
         * Описание отбора для журнала. Отдельно помечается отбор «всегда ложь»: его строит
         * {@code LazyProblemView.buildTreeFilter}, когда область отбора ни во что не
         * разрешилась, и под ним маркеров всегда ноль — то есть отпечаток застывает.
         */
        private static String describeFilter(MarkerFilter filter)
        {
            String text = String.valueOf(filter);
            if (text.equals(alwaysFalseDescription()))
                return "ВСЕГДА ЛОЖЬ (" + text + ")"; //$NON-NLS-1$ //$NON-NLS-2$
            return text.length() > FILTER_LOG_LIMIT ? text.substring(0, FILTER_LOG_LIMIT) + "…" : text; //$NON-NLS-1$
        }

        private static String alwaysFalseDescription()
        {
            String known = alwaysFalseDescription;
            if (known == null)
            {
                known = String.valueOf(MarkerFilter.createAlwaysFalseFilter());
                alwaysFalseDescription = known;
            }
            return known;
        }

        private static volatile String alwaysFalseDescription;

        private static String changedProjectNames(MarkersChangedEvent event)
        {
            Collection<IProject> changed = event != null ? event.getChangedProjects() : null;
            if (changed == null || changed.isEmpty())
                return "нет (отпечаток посчитается по пустому набору проектов)"; //$NON-NLS-1$
            return changed.stream().map(IProject::getName).collect(Collectors.joining(", ")); //$NON-NLS-1$
        }

        private static String sinceText(long moment)
        {
            if (moment == 0L)
                return "ни разу"; //$NON-NLS-1$
            return (System.currentTimeMillis() - moment) + " мс назад"; //$NON-NLS-1$
        }
    }

    /**
     * Подпись «Область: …» в строке над деревом, сразу за итогами по видам
     * проблем (issue 401). Для режимов «Текущий проект», «Текущий объект» и
     * «Текущий элемент» дописывается ещё и сам источник отбора (имя проекта,
     * полное имя объекта или элемента) — иначе непонятно, чей это список.
     *
     * <p>При включённом «Показывать все» отбор по области не применяется вовсе,
     * поэтому подпись показывает «Все проекты», а не выбранный в настройках режим.
     *
     * <p>Область возникновения — самый «дорогой» отбор панели: он один способен
     * убрать из списка почти всё. Штатно он виден только внутри окна «Настройки
     * отбора», поэтому пустой список легко принять за отсутствие проблем.
     *
     * <p>Текст дописывается в саму штатную надпись с итогами. Панель переписывает
     * её при каждом обновлении маркеров и о своих записях никак не сообщает
     * ({@code Label} события смены текста не шлёт), поэтому дополнение
     * восстанавливается по таймеру: сравнивается только строка, и лишь при
     * расхождении вызывается {@code setText}. На ту же надпись ставится
     * {@link #applyStatsTooltip подсказка} про «Ошибок / Предупреждений».
     */
    private static void installScopeLabel(IViewPart view)
    {
        Object statusObj = Global.getField(view, "statusLabel"); //$NON-NLS-1$
        if (!(statusObj instanceof Label status) || status.isDisposed())
        {
            Debug.log("installScopeLabel: statusLabel not found"); //$NON-NLS-1$
            return;
        }
        if (Boolean.TRUE.equals(status.getData(SCOPE_LABEL_KEY)))
            return;
        status.setData(SCOPE_LABEL_KEY, Boolean.TRUE);

        ClassLoader loader = view.getClass().getClassLoader();
        Object filters = problemFilters(loader);
        appendScope(view, status, filters, loader);
        applyStatsTooltip(status);
        listenScopeChanges(view, status, filters, loader);
        keepScopeAppended(view, status, filters, loader);
        Debug.log("installScopeLabel: installed"); //$NON-NLS-1$
    }

    /**
     * Подсказка штатной надписи с итогами: что в «Ошибок», что в «Предупреждений».
     * Снимается вместе с флажком «Улучшать списки». Текст ставится один раз —
     * повторный {@code setToolTipText} сбросил бы уже показанную подсказку.
     */
    private static void applyStatsTooltip(Label status)
    {
        if (status == null || status.isDisposed())
            return;
        boolean enable = ComfortSettings.isReplaceListFiltersEnabled();
        boolean applied = Boolean.TRUE.equals(status.getData(STATS_TOOLTIP_KEY));
        if (enable == applied)
            return;
        status.setToolTipText(enable
            ? TooltipText.wrap(status, STATS_TOOLTIP + Global.pluginSignForTooltip())
            : null);
        status.setData(STATS_TOOLTIP_KEY, enable ? Boolean.TRUE : null);
    }

    private static void setColumnLabelProvider(TreeViewerColumn column, CellLabelProvider original)
    {
        CellLabelProvider provider = original;
        if (original instanceof DelegatingStyledCellLabelProvider styled
            && column.getViewer() instanceof TreeViewer viewer)
            provider = new TypeRenameLabelProvider(styled, viewer, column.getColumn());
        column.setLabelProvider(provider);
    }

    private static IssueType issueTypeOf(Object element, ClassLoader loader)
    {
        if (element == null || loader == null)
            return null;
        try
        {
            Class<?> lazy = loader.loadClass(
                "com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyTreeNode"); //$NON-NLS-1$
            Object node = lazy.isInstance(element) ? element : Adapters.adapt(element, lazy);
            if (node != null)
            {
                Object marker = Global.invoke(node, "getMarker"); //$NON-NLS-1$
                if (marker instanceof Marker m)
                    return issueTypeOfMarker(m, loader);
                Object group = Global.invoke(node, "getGroup"); //$NON-NLS-1$
                Object id = group != null ? Global.invoke(group, "getId") : null; //$NON-NLS-1$
                if (id instanceof IssueType type)
                    return type;
            }
            if (element instanceof Marker marker)
                return issueTypeOfMarker(marker, loader);
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /**
     * «Положение» маркера модуля и запроса СКД/динамического списка: «ИмяМетодаИлиТаблицы: НомерСтроки» по
     * якорю, который {@code Activator.MarkerCreationDates} пишет в маркер при проверке. Маркер без якоря —
     * штатная подпись. Сортировку колонки не меняет: штатный {@code LocationField} сравнивает номер строки.
     *
     * <p>Подставляется функцией {@link #CALLBACK} в вызовы {@code Marker.getLocation()} штатных
     * {@code MarkerTreeElementLabelProvider} и {@code LocationField} (вплетение раннего бандла
     * {@code LocationCellTextWeaving}): один источник для ячейки, подсказки, копирования и экспорта.
     */
    static final class AnchorLocation
    {
        static final String FIELD_CLASS = "com._1c.g5.v8.dt.internal.ui.validation.LocationField"; //$NON-NLS-1$

        private static final String CALLBACK = "tormozit.problemView.locationText"; //$NON-NLS-1$

        private AnchorLocation() {}

        static void start()
        {
            System.getProperties().put(CALLBACK,
                (java.util.function.BiFunction<Object, Object, Object>)AnchorLocation::apply);
        }

        static void stop()
        {
            // Уже преобразованный класс продолжает обращаться к функции после остановки бандла.
            System.getProperties().put(CALLBACK,
                (java.util.function.BiFunction<Object, Object, Object>)(marker, text) -> text);
        }

        private static Object apply(Object marker, Object text)
        {
            try
            {
                String anchored = marker instanceof Marker m ? text(m) : null;
                return anchored != null ? anchored : text;
            }
            catch (RuntimeException e)
            {
                return text;
            }
        }

        /** Текст ячейки или {@code null} — оставить штатный. */
        static String text(Marker marker)
        {
            if (marker == null || marker.getExtraInfo() == null)
                return null;
            String anchor = marker.getExtraInfo().get(Activator.MARKER_ANCHOR);
            int colon = anchor != null ? anchor.indexOf(':') : -1;
            if (colon < 0)
                return null;
            String kind = anchor.substring(0, colon);
            String name;
            String line;
            switch (kind)
            {
                case "m" -> { //$NON-NLS-1$
                    int last = anchor.lastIndexOf(':');
                    name = last > colon ? anchor.substring(colon + 1, last) : null;
                    line = textLine(marker);
                }
                case "head", "gap", "tail" -> { //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    name = "<вне метода>"; //$NON-NLS-1$
                    line = textLine(marker);
                }
                case "t" -> { //$NON-NLS-1$
                    int last = anchor.lastIndexOf(':');
                    name = last > colon ? anchor.substring(colon + 1, last) : null;
                    // Повторное создание таблицы с тем же именем — суффикс «#n» только для ключа.
                    int hash = name != null ? name.lastIndexOf('#') : -1;
                    if (hash > 0)
                        name = name.substring(0, hash);
                    line = marker.getExtraInfo().get(Activator.MARKER_QUERY_LINE);
                }
                default -> {
                    return null;
                }
            }
            // Маркер хаба без ПОМЕСТИТЬ выше ошибки — якорь «head:» без строки модуля.
            if ("head".equals(kind) && line == null) //$NON-NLS-1$
            {
                name = "<до временных таблиц>"; //$NON-NLS-1$
                line = marker.getExtraInfo().get(Activator.MARKER_QUERY_LINE);
            }
            if (name == null || name.isEmpty() || line == null || line.isEmpty())
                return null;
            return name + ": " + line; //$NON-NLS-1$
        }

        private static String textLine(Marker marker)
        {
            int line = marker.getExtraInfo().getIntOrDefault(StandardExtraInfo.TEXT_LINE, -1);
            return line > 0 ? String.valueOf(line) : null;
        }
    }

    private static IssueType issueTypeOfMarker(Marker marker, ClassLoader loader)
    {
        if (marker.getSeverity() == MarkerSeverity.ERRORS)
            return null;
        try
        {
            Class<?> helper = loader.loadClass("com._1c.g5.v8.dt.internal.ui.validation.UIHelper"); //$NON-NLS-1$
            Object type = Global.invoke(helper, "getIssueType", marker); //$NON-NLS-1$
            return type instanceof IssueType t ? t : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * Подмена штатного имени {@link IssueType#ERROR} в тексте ячейки и подсказке;
     * в колонке «Создано» у строки группы — {@link GroupCreationDate}.
     * JFace ведёт жизненный цикл провайдера и рисует ячейки штатным owner-draw.
     */
    private static final class TypeRenameLabelProvider extends SelectionAwareStyledCellLabelProvider
    {
        private final ClassLoader loader;
        private final TreeViewer viewer;
        private final TreeColumn column;
        private final DelegatingStyledCellLabelProvider original;

        private TypeRenameLabelProvider(DelegatingStyledCellLabelProvider original, TreeViewer viewer, TreeColumn column)
        {
            super(original.getStyledStringProvider());
            this.original = original;
            this.loader = original.getStyledStringProvider().getClass().getClassLoader();
            this.viewer = viewer;
            this.column = column;
        }

        @Override
        public void update(ViewerCell cell)
        {
            try
            {
                super.update(cell);
                Object element = cell.getElement();
                cell.setFont(original.getFont(element));
                cell.setForeground(original.getForeground(element));
                cell.setBackground(original.getBackground(element));
            }
            catch (RuntimeException | LinkageError error)
            {
                // Поломка ячейки уже повторялась: одна строка на вид ошибки, без повтора на каждую строку.
                String field = fieldName();
                UpdateWaitIndicator.noteLabelFailure(cell, CreationDateSorting.FIELD_CLASS.equals(field),
                    AnchorLocation.FIELD_CLASS.equals(field), isDescription(field), error);
                throw error;
            }
        }

        @Override
        protected StyledString getStyledText(Object element)
        {
            StyledString styled = super.getStyledText(element);
            String field = fieldName();
            if (CreationDateSorting.FIELD_CLASS.equals(field))
            {
                String max = GroupCreationDate.text(viewer, loader, element);
                return max == null ? styled : new StyledString(max);
            }
            // Текст «Положение» подменяет вплетение в Marker.getLocation() (AnchorLocation); имя типа здесь не заменять.
            if (AnchorLocation.FIELD_CLASS.equals(field))
                return styled;
            String text = styled.getString();
            String rewritten = rewrite(element, text);
            if (isDescription(field))
                rewritten = ProblemSearch.descriptionText(rewritten);
            StyledString result = text.equals(rewritten) ? styled : new StyledString(rewritten);
            Tree tree = viewer.getTree();
            if (isDescription(field) && ComfortSettings.isReplaceListFiltersEnabled()
                && Global.getField(viewer.getInput(), "treeFilter") instanceof MarkerFilter filter //$NON-NLS-1$
                && filter.getSearchPattern() != null && filter.getSearchPattern().startsWith(ProblemSearch.PREFIX)
                && Global.invoke(element, "getMarker") instanceof Marker) //$NON-NLS-1$
            {
                String raw = filter.getSearchPattern().substring(ProblemSearch.PREFIX.length());
                ProblemSearch search;
                if (tree.getData(ProblemSearch.SEARCH_KEY) instanceof ProblemSearch cached && cached.raw.equals(raw))
                    search = cached;
                else
                {
                    search = new ProblemSearch(raw);
                    tree.setData(ProblemSearch.SEARCH_KEY, search);
                }
                result = new StyledString().append(result);
                search.highlight(result, tree);
            }
            return result;
        }

        private String fieldName()
        {
            // EDT записывает MarkerField после регистрации провайдера в initColumns.
            Object field = column.isDisposed() ? null : column.getData();
            return field == null ? "" : field.getClass().getName(); //$NON-NLS-1$
        }

        private static boolean isDescription(String field)
        {
            return "com._1c.g5.v8.dt.internal.ui.validation.TitleField".equals(field); //$NON-NLS-1$
        }

        @Override
        public String getToolTipText(Object element)
        {
            String tip = original.getToolTipText(element);
            return AnchorLocation.FIELD_CLASS.equals(fieldName()) ? tip : rewrite(element, tip);
        }

        @Override
        public void addListener(ILabelProviderListener listener)
        {
            super.addListener(listener);
            original.getStyledStringProvider().addListener(listener);
        }

        @Override
        public void removeListener(ILabelProviderListener listener)
        {
            super.removeListener(listener);
            original.getStyledStringProvider().removeListener(listener);
        }

        @Override
        public boolean isLabelProperty(Object element, String property)
        {
            return original.isLabelProperty(element, property);
        }

        private String rewrite(Object element, String text)
        {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return text;
            return ValidationChecksFilterHook.replaceDisplayedType(issueTypeOf(element, loader), text);
        }

    }

    /**
     * Колонка «Создано» в строке группы — самая поздняя дата создания среди проблем группы.
     * Штатный {@code MarkerTreeElementLabelProvider} пишет дату только в строке проблемы.
     *
     * <p>Проблемы группы берутся тем же запросом, которым {@code LazyTreeNode.loadedChildren}
     * грузит листья: {@code createReader(getSubtreeProject()).markers(getTreeFilter(),
     * buildGroupFilter())}. Читатель — из {@code V8UiValidationPlugin.getMarkerManager()}, как у
     * самого узла, поэтому учитывается и отбор по проверке. Расчёт в фоне, по одной группе;
     * до готовности в ячейке прежнее значение или пусто. После каждого обновления списка
     * видимые группы пересчитываются.
     */
    private static final class GroupCreationDate
    {
        private static final String KEY = "tormozit.problemViewGroupCreationDate"; //$NON-NLS-1$
        private static final String NODE_CLASS =
            "com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyTreeNode"; //$NON-NLS-1$
        private static final long NONE = Long.MIN_VALUE;

        /** Формат штатного {@code CreationDateField}; только UI-поток. */
        private static final java.text.DateFormat FORMAT =
            java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT);

        private static final java.util.concurrent.ConcurrentLinkedQueue<Request> queue =
            new java.util.concurrent.ConcurrentLinkedQueue<>();

        private static final Job job = createJob();

        /** Состояние дерева панели; только UI-поток. */
        private static final class State
        {
            Object root;
            int generation;
            /** Узлы — по идентичности: {@code LazyTreeNode.equals} сравнивает путь, не экземпляр. */
            final Map<Object, Entry> entries = new java.util.IdentityHashMap<>();
        }

        private static final class Entry
        {
            long max = NONE;
            int generation = -1;
            boolean pending;
        }

        private record Request(TreeViewer viewer, State state, Object node, Entry entry, int generation,
            ClassLoader loader)
        {
        }

        private GroupCreationDate() {}

        /** Текст ячейки для строки группы или {@code null} — оставить штатный. */
        static String text(TreeViewer viewer, ClassLoader loader, Object element)
        {
            if (!isGroupNode(loader, element))
                return null;
            State state = stateOf(viewer);
            if (state == null)
                return null;
            Entry entry = state.entries.computeIfAbsent(element, key -> new Entry());
            if (entry.generation != state.generation && !entry.pending)
            {
                entry.pending = true;
                queue.add(new Request(viewer, state, element, entry, state.generation, loader));
                job.schedule();
            }
            return entry.max == NONE ? null : FORMAT.format(new java.util.Date(entry.max));
        }

        /** Список обновился — состав групп мог измениться; пересчитать видимые. */
        static void invalidate(IViewPart view)
        {
            if (!(view.getAdapter(TreeViewer.class) instanceof TreeViewer viewer)
                || viewer.getTree().isDisposed() || !(viewer.getTree().getData(KEY) instanceof State state))
                return;
            state.generation++;
            relabel(viewer);
        }

        /** Перерисовать ячейки видимых строк групп (раскрытые ветви). */
        static void relabel(TreeViewer viewer)
        {
            Tree tree = viewer.getTree();
            if (tree == null || tree.isDisposed())
                return;
            List<Object> groups = new java.util.ArrayList<>();
            collectGroups(tree.getItems(), groups);
            for (Object node : groups)
                viewer.update(node, null);
        }

        private static void collectGroups(TreeItem[] items, List<Object> out)
        {
            for (TreeItem item : items)
            {
                Object data = item.getData();
                if (data == null || markerOf(data) != null)
                    continue;
                out.add(data);
                if (item.getExpanded())
                    collectGroups(item.getItems(), out);
            }
        }

        private static State stateOf(TreeViewer viewer)
        {
            Tree tree = viewer.getTree();
            if (tree == null || tree.isDisposed())
                return null;
            State state = tree.getData(KEY) instanceof State existing ? existing : null;
            if (state == null)
            {
                state = new State();
                tree.setData(KEY, state);
            }
            Object root = viewer.getInput();
            if (state.root != root)
            {
                // Новый корень — все узлы новые; старые не держим.
                state.root = root;
                state.entries.clear();
            }
            return state;
        }

        private static boolean isGroupNode(ClassLoader loader, Object element)
        {
            if (element == null || loader == null)
                return false;
            try
            {
                if (!loader.loadClass(NODE_CLASS).isInstance(element))
                    return false;
            }
            catch (ClassNotFoundException | LinkageError e)
            {
                return false;
            }
            if (Global.invoke(element, "getMarker") != null) //$NON-NLS-1$
                return false;
            Object group = Global.invoke(element, "getGroup"); //$NON-NLS-1$
            if (group == null && Global.invoke(element, "getProject") == null) //$NON-NLS-1$
                return false;
            // «Ещё N…» при ограничении числа строк — не группа проблем.
            if (SelectionKeeper.isLimitPlaceholder(group))
                return false;
            return Global.invoke(element, "getSubtreeMarkers") instanceof Integer count && count > 0; //$NON-NLS-1$
        }

        private static Job createJob()
        {
            ICoreRunnable drain = monitor ->
            {
                for (Request request; (request = queue.poll()) != null && !monitor.isCanceled();)
                    compute(request);
            };
            Job created = Job.create("Комфорт: даты создания групп проблем", drain); //$NON-NLS-1$
            created.setSystem(true);
            return created;
        }

        private static void compute(Request request)
        {
            long max = NONE;
            Object node = request.node();
            try
            {
                Object manager = request.loader().loadClass(PLUGIN_CLASS)
                    .getMethod("getMarkerManager").invoke(null); //$NON-NLS-1$
                if (!(manager instanceof IMarkerManagerV2 markers))
                    throw new IllegalStateException("markerManager=" + manager); //$NON-NLS-1$
                Object project = Global.invoke(node, "getSubtreeProject"); //$NON-NLS-1$
                if (!(Global.invoke(node, "getTreeFilter") instanceof MarkerFilter treeFilter) //$NON-NLS-1$
                    || !(Global.invoke(node, "buildGroupFilter") instanceof MarkerFilter groupFilter)) //$NON-NLS-1$
                    throw new IllegalStateException("filters not found"); //$NON-NLS-1$
                IMarkerReader reader = markers.createReader(project instanceof IProject p ? p : null);
                try (java.util.stream.Stream<Marker> stream = reader.markers(treeFilter, groupFilter))
                {
                    max = stream.mapToLong(Marker::getCreatedAt).max().orElse(NONE);
                }
            }
            catch (Exception | LinkageError e)
            {
                Debug.log("GroupCreationDate.compute: " + e); //$NON-NLS-1$
            }
            long result = max;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                Entry entry = request.entry();
                entry.pending = false;
                entry.generation = request.generation();
                entry.max = result;
                TreeViewer viewer = request.viewer();
                if (viewer.getTree().isDisposed() || viewer.getInput() != request.state().root)
                    return;
                // Если пока считали список обновился, перерисовка запустит новый расчёт.
                viewer.update(node, null);
            });
        }
    }

    /**
     * Двойной щелчок в колонке «Код проверки» открывает настройку проверки, а
     * не редактор объекта проблемы (issue 401).
     *
     * <p>Штатное открытие делает {@code OpenAndLinkWithEditorHelper$InternalListener},
     * зарегистрированный у {@code TreeViewer} панели как {@link IOpenListener}
     * (срабатывает по {@code SWT.DefaultSelection}, не по {@code MouseDoubleClick} —
     * поэтому фильтром {@code Display} его не перехватить). Снимаем этот listener
     * штатным {@code removeOpenListener} и ставим свой: для колонки «Код проверки» —
     * настройка проверки, для остальных колонок — делегирование снятому listener'у.
     * При переходе к одному BSL-маркеру редактор готовит контекст в фоне, а позицию
     * по-прежнему задаёт штатный обработчик. «Связь с редактором» живёт в отдельном
     * {@code selectionChanged} того же объекта и не затрагивается.
     */
    private static void installOpenOverride(IViewPart view)
    {
        if (!(view.getAdapter(TreeViewer.class) instanceof TreeViewer viewer))
            return;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed() || Boolean.TRUE.equals(tree.getData(OPEN_OVERRIDE_KEY)))
            return;

        IOpenListener stock = findStockOpenListener(viewer);
        if (stock == null)
        {
            Debug.log("installOpenOverride: stock open listener not found"); //$NON-NLS-1$
            return;
        }
        tree.setData(OPEN_OVERRIDE_KEY, Boolean.TRUE);

        int[] lastColumn = { -1 };
        tree.addListener(SWT.MouseDown, ev -> lastColumn[0] = columnIndexAt(tree, ev.x, ev.y));
        // Навигация клавишами уводит от «колонки последнего клика» — тогда Enter
        // должен открывать объект штатно.
        tree.addListener(SWT.KeyDown, ev -> lastColumn[0] = -1);

        viewer.removeOpenListener(stock);
        viewer.addOpenListener(event ->
        {
            int index = lastColumn[0];
            Marker marker = ComfortSettings.isReplaceListFiltersEnabled()
                ? firstMarker(event.getSelection()) : null;
            if (marker != null && index >= 0 && index < tree.getColumnCount()
                && CODE_COLUMN_TITLE.equals(columnTitle(tree, index)))
            {
                openCheckSettings(tree.getShell(), marker);
                return;
            }
            if (marker != null && ProblemViewOpenTargetHook.openConfigurationMarker(marker))
                return;
            IStructuredSelection selection = viewer.getStructuredSelection();
            Marker selected = selection.size() == 1 ? markerOf(selection.getFirstElement()) : null;
            if (selected != null && ProblemIndicatorSupport.BSL_EDITOR_SOURCE.equals(selected.getSourceType()))
            {
                Global.tempLog("problem-view-bsl-open", "open uri=" //$NON-NLS-1$ //$NON-NLS-2$
                    + selected.getExtraInfo().get(StandardExtraInfo.TEXT_URI_TO_PROBLEM));
                DtGranularEditorHook.openModuleInBackground(() ->
                {
                    stock.open(event);
                    return null;
                });
                return;
            }
            stock.open(event);
        });
        tree.addDisposeListener(e -> tree.setData(OPEN_OVERRIDE_KEY, null));
        Debug.log("installOpenOverride: installed"); //$NON-NLS-1$
    }

    private static IOpenListener findStockOpenListener(TreeViewer viewer)
    {
        Object listenerList = Global.getField(viewer, "openListeners"); //$NON-NLS-1$
        Object raw = listenerList != null ? Global.invoke(listenerList, "getListeners") : null; //$NON-NLS-1$
        if (!(raw instanceof Object[] listeners))
            return null;
        for (Object listener : listeners)
        {
            if (listener instanceof IOpenListener open
                && "org.eclipse.ui.OpenAndLinkWithEditorHelper$InternalListener".equals(listener.getClass().getName())) //$NON-NLS-1$
                return open;
        }
        return null;
    }

    private static int columnIndexAt(Tree tree, int x, int y)
    {
        TreeItem item = tree.getItem(new Point(x, y));
        if (item == null)
            return -1;
        for (int i = 0; i < tree.getColumnCount(); i++)
        {
            if (item.getBounds(i).contains(x, y))
                return i;
        }
        return -1;
    }

    private static String columnTitle(Tree tree, int index)
    {
        TreeColumn column = tree.getColumn(index);
        return column != null ? column.getText() : null;
    }

    private static Marker firstMarker(ISelection selection)
    {
        if (!(selection instanceof IStructuredSelection structured))
            return null;
        return markerOf(structured.getFirstElement());
    }

    /** Дописывает отбор к штатным итогам, заменяя ранее дописанное. */
    private static void appendScope(IViewPart view, Label status, Object filters, ClassLoader loader)
    {
        if (status.isDisposed())
            return;
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
            // Флажок «Улучшать списки» снят — вернуть штатные итоги без дописанного отбора
            int appended = status.getText().indexOf(SCOPE_SEPARATOR);
            if (appended >= 0)
                status.setText(status.getText().substring(0, appended));
            return;
        }
        String suffix = scopeSuffix(view, filters, loader);
        if (suffix == null)
            return;
        String text = status.getText();
        int appended = text.indexOf(SCOPE_SEPARATOR);
        String wanted = (appended >= 0 ? text.substring(0, appended) : text) + suffix;
        if (wanted.equals(text))
            return;
        status.setText(wanted);
        // Смена подписи означает и смену отбора (например, выбрали другой объект):
        // отпечаток результата надо считать уже по новому отбору
        ResultChangeGate gate = gates.get(view);
        if (gate != null)
            gate.refreshFilterSnapshot();
    }

    private static String scopeSuffix(IViewPart view, Object filters, ClassLoader loader)
    {
        // Наши варианты области не относятся к штатному enum: под ними панель
        // работает в режиме «Текущий элемент»/«Текущий проект», но показывать надо
        // выбранный вариант — с именем проекта (и набора).
        String comfortLabel = ComfortSettings.isReplaceListFiltersEnabled() ? comfortScopeLabel(view) : null;
        if (comfortLabel != null && !Boolean.TRUE.equals(Global.invoke(filters, "isShowAll"))) //$NON-NLS-1$
            return SCOPE_SEPARATOR + SCOPE_TITLE + ": " + comfortLabel; //$NON-NLS-1$

        // При «Показывать все» панель полностью пропускает отбор по области
        // (LazyProblemView: isShowAll() -> область не применяется), поэтому
        // выбранный в настройках режим показывать нельзя — он ничего не отбирает.
        boolean showAll = Boolean.TRUE.equals(Global.invoke(filters, "isShowAll")); //$NON-NLS-1$
        String scopeName = showAll ? SCOPE_ALL : scopeName(Global.invoke(filters, "getScope")); //$NON-NLS-1$
        if (scopeName == null)
            return null;
        String value = message(loader, scopeField(scopeName));
        if (value == null)
        {
            Debug.log("scopeSuffix: no message for " + scopeName); //$NON-NLS-1$
            return null;
        }
        String detail = scopeDetail(view, scopeName);
        return SCOPE_SEPARATOR + SCOPE_TITLE + ": " + value //$NON-NLS-1$
            + (detail != null ? ": " + detail : ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Источник отбора для режимов «Текущий проект» / «Текущий объект» /
     * «Текущий элемент»: панель строит его из своих {@code scopeSelection} +
     * {@code scopeSelectionManager} ({@code LazyProblemView.getCurrentSelectedObjectIds}),
     * оттуда же берём и подпись.
     *
     * <ul>
     * <li>«Текущий проект» — имена выделенных проектов;</li>
     * <li>«Текущий объект» — выделенный элемент поднят до объекта МД верхнего
     * уровня (как в самом отборе);</li>
     * <li>«Текущий элемент» — сам выделенный элемент, без подъёма.</li>
     * </ul>
     *
     * @return имена через запятую или {@code null}, если источник не определён
     */
    private static String scopeDetail(IViewPart view, String scopeName)
    {
        Object selection = Global.getField(view, "scopeSelection"); //$NON-NLS-1$
        if (selection == null)
            return null;
        if (SCOPE_CURRENT_PROJECT.equals(scopeName))
            return join(projectNames(selection));
        if (!SCOPE_CURRENT_OBJECT.equals(scopeName) && !SCOPE_CURRENT_ELEMENT.equals(scopeName))
            return null;

        Object manager = Global.getField(view, "scopeSelectionManager"); //$NON-NLS-1$
        boolean liftToTopObject = SCOPE_CURRENT_OBJECT.equals(scopeName);
        Object objects = Global.invoke(selection, "getSelectedObjects"); //$NON-NLS-1$
        if (!(objects instanceof Map<?, ?> byProject))
            return null;

        Set<String> names = new LinkedHashSet<>();
        for (Object perProject : byProject.values())
        {
            if (!(perProject instanceof Collection<?> items))
                continue;
            for (Object item : items)
                add(names, fullNameOfScopeObject(manager, item, liftToTopObject));
        }
        return join(names);
    }

    /**
     * Пересекается ли текущая область панели с проверенным набором: проектом целиком
     * ({@code topIds == null}) или объектами с этими идентификаторами top-объектов.
     * <p>
     * Источник областей «Текущий проект/объект/элемент» — последнее выделение в редакторе или
     * навигаторе ({@code scopeSelection}), области Комфорта — активный проект. Области без
     * источника («Все», «Показывать все», отбор по подсистемам) пересекаются с любым набором:
     * сменой активной части их не поправить.
     */
    static boolean scopeIntersectsChecked(IViewPart view, IProject project, Set<Object> topIds)
    {
        ClassLoader loader = view.getClass().getClassLoader();
        Object filters = problemFilters(loader);
        Object selection = Global.getField(view, "scopeSelection"); //$NON-NLS-1$
        if (filters == null || selection == null || project == null
            || Boolean.TRUE.equals(Global.invoke(filters, "isShowAll"))) //$NON-NLS-1$
            return true;
        if (ProblemViewComfortScope.mode() != ProblemViewComfortScope.Mode.NONE
            && ComfortSettings.isReplaceListFiltersEnabled())
        {
            IProject applied = comfortAppliedProject.get(view);
            return applied == null || applied.equals(project);
        }
        String scopeName = scopeName(Global.invoke(filters, "getScope")); //$NON-NLS-1$
        boolean byProject = SCOPE_CURRENT_PROJECT.equals(scopeName);
        if (!byProject && !SCOPE_CURRENT_OBJECT.equals(scopeName) && !SCOPE_CURRENT_ELEMENT.equals(scopeName))
            return true;
        if (!projectNames(selection).contains(project.getName()))
            return false;
        if (byProject || topIds == null)
            return true;
        Collection<?> items = Global.invoke(selection, "getSelectedObjects") instanceof Map<?, ?> byProjectMap //$NON-NLS-1$
            && byProjectMap.get(project) instanceof Collection<?> objects ? objects : List.of();
        // Выделен сам узел проекта — панель показывает весь проект
        if (items.isEmpty())
            return true;
        for (Object item : items)
        {
            if (item instanceof IBmObject bmObject)
            {
                IBmObject top = bmObject.bmGetTopObject();
                if (topIds.contains(Long.valueOf((top != null ? top : bmObject).bmGetId())))
                    return true;
            }
        }
        return false;
    }

    /**
     * Проекты отбора: как в штатном {@code ScopeSelectionManager.getCurrentProject} —
     * и явно выделенные проекты, и проекты выделенных объектов (при выделении
     * объекта список проектов пуст, а отбор всё равно работает).
     */
    private static Set<String> projectNames(Object selection)
    {
        Set<String> names = new LinkedHashSet<>();
        addProjectNames(names, Global.invoke(selection, "getSelectedProjects")); //$NON-NLS-1$
        if (Global.invoke(selection, "getSelectedObjects") instanceof Map<?, ?> byProject) //$NON-NLS-1$
            addProjectNames(names, byProject.keySet());
        return names;
    }

    private static void addProjectNames(Set<String> names, Object projects)
    {
        if (!(projects instanceof Collection<?> items))
            return;
        for (Object project : items)
        {
            if (project instanceof IProject resource)
                add(names, resource.getName());
        }
    }

    private static String fullNameOfScopeObject(Object manager, Object item, boolean liftToTopObject)
    {
        if (!(item instanceof EObject object))
            return null;
        // Подпись обновляется по таймеру: исключение из чужого резолва оборвало бы цепочку тиков.
        try
        {
            if (com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage.Literals.CONFIGURATION.isSuperTypeOf(object.eClass()))
                return "<Конфигурация>";
            Object top = liftToTopObject && manager != null
                ? Global.invoke(manager, "getTopMdObject", object) //$NON-NLS-1$
                : null;
            EObject target = top instanceof EObject topObject ? topObject : object;
            if (com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage.Literals.CONFIGURATION.isSuperTypeOf(target.eClass()))
                return "<Конфигурация>";
            return GetRef.eObjectToFullName(target);
        }
        catch (Exception e)
        {
            Debug.log("fullNameOfScopeObject: " + e); //$NON-NLS-1$
            return null;
        }
    }

    private static void add(Set<String> names, String name)
    {
        if (name != null && !name.isBlank())
            names.add(name);
    }

    private static String join(Set<String> names)
    {
        return names.isEmpty() ? null : String.join(", ", names); //$NON-NLS-1$
    }

    private static void keepScopeAppended(IViewPart view, Label status, Object filters, ClassLoader loader)
    {
        Display display = status.getDisplay();
        Runnable[] tick = new Runnable[1];
        tick[0] = () ->
        {
            if (status.isDisposed())
                return;
            UpdateWaitIndicator.apply(view, status);
            appendScope(view, status, filters, loader);
            applyStatsTooltip(status);
            display.timerExec(SCOPE_REFRESH_MS, tick[0]);
        };
        display.timerExec(SCOPE_REFRESH_MS, tick[0]);
    }

    private static String scopeName(Object scope)
    {
        return scope instanceof Enum<?> constant ? constant.name() : null;
    }

    /**
     * Подпись нашей области над деревом: «Отобранное в проекте &lt;Проект&gt; навигатора»
     * либо «Набор «&lt;Набор&gt;» проекта &lt;Проект&gt;» (+ « пуст», если набор без
     * объектов). Проект — из фактически наложенной области ({@link #comfortAppliedProject}),
     * а если её нет (набор пуст) — активный проект страницы.
     */
    private static String comfortScopeLabel(IViewPart view)
    {
        ProblemViewComfortScope.Mode mode = ProblemViewComfortScope.mode();
        IProject project = comfortAppliedProject.get(view);
        String projectName = project != null ? project.getName() : null;
        if (mode == ProblemViewComfortScope.Mode.NAVIGATOR)
        {
            return projectName != null
                ? "Отобранное в проекте " + projectName + " навигатора" //$NON-NLS-1$ //$NON-NLS-2$
                : ProblemViewComfortScope.NAVIGATOR_LABEL;
        }
        if (mode == ProblemViewComfortScope.Mode.ACTIVE_SETS)
        {
            boolean empty = project == null; // область по объектам не наложена → набор пуст
            if (projectName == null && view.getSite() != null)
            {
                IProject active = ActiveProjectTracker.resolveContextProject(view.getSite().getPage());
                projectName = active != null ? active.getName() : null;
            }
            if (projectName == null)
                return empty ? "Активный набор проекта пуст" : ProblemViewComfortScope.ACTIVE_SETS_LABEL; //$NON-NLS-1$
            ObjectSets.SetDef set = activeSet(projectName);
            String setPart = set != null ? "Набор " + ObjectSets.quotedName(set) : "Активный набор"; //$NON-NLS-1$ //$NON-NLS-2$
            boolean suffixEmpty = empty && (set == null || !set.isDefaultSet());
            return setPart + " проекта " + projectName + (suffixEmpty ? " пуст" : ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
        return null;
    }

    private static ObjectSets.SetDef activeSet(String projectName)
    {
        try
        {
            return ObjectSetsAddTargetState.getInstance().getAddTargetSet(projectName);
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    /** Имя поля {@code Messages} с названием режима: {@code CURRENT_PROJECT} → {@code Scope_current_project}. */
    private static String scopeField(String constantName)
    {
        if ("ALL".equals(constantName)) //$NON-NLS-1$
            return "Scope_All"; //$NON-NLS-1$
        if ("SUBSYSTEM_FILTER".equals(constantName)) //$NON-NLS-1$
            return "Scope_subsystems_filter"; //$NON-NLS-1$
        return "Scope_" + constantName.toLowerCase(); //$NON-NLS-1$
    }

    /**
     * Отбор живёт в {@code ProblemFilters} — том же объекте, на который подписана
     * сама панель, поэтому подпись меняется вместе со списком. Пакет
     * {@code internal} наружу не экспортирован, так что слушателя подставляем
     * динамическим прокси (см. правило про неэкспортированные супертипы).
     */
    private static void listenScopeChanges(IViewPart view, Label status, Object filters, ClassLoader loader)
    {
        if (filters == null)
            return;
        try
        {
            Class<?> listenerType = loader.loadClass(CHANGE_LISTENER_CLASS);
            Display display = status.getDisplay();
            InvocationHandler handler = (proxy, method, args) ->
            {
                if ("accept".equals(method.getName())) //$NON-NLS-1$
                    display.asyncExec(() ->
                    {
                        appendScope(view, status, filters, loader);
                        // «Показывать все» может смениться при той же подписи области.
                        ResultChangeGate gate = gates.get(view);
                        if (gate != null)
                            gate.refreshFilterSnapshot();
                    });
                return defaultProxyResult(method, args, proxy);
            };
            Object listener = Proxy.newProxyInstance(loader, new Class<?>[] { listenerType }, handler);
            Global.invoke(filters, "addChangeListener", listener); //$NON-NLS-1$
            status.addDisposeListener(event -> Global.invoke(filters, "removeChangeListener", listener)); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            Debug.log("listenScopeChanges: " + e); //$NON-NLS-1$
        }
    }

    private static Object defaultProxyResult(java.lang.reflect.Method method, Object[] args, Object proxy)
    {
        return switch (method.getName())
        {
            case "equals" -> proxy == (args != null && args.length > 0 ? args[0] : null); //$NON-NLS-1$
            case "hashCode" -> System.identityHashCode(proxy); //$NON-NLS-1$
            case "toString" -> "ProblemViewHook.scopeListener"; //$NON-NLS-1$ //$NON-NLS-2$
            default -> null;
        };
    }

    private static Object problemFilters(ClassLoader loader)
    {
        try
        {
            return loader.loadClass(PLUGIN_CLASS).getMethod("getProblemFilters").invoke(null); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            Debug.log("problemFilters: " + e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Сортировка по колонке «Создано» (issue 1010). Штатный {@code CreationDateField} уже
     * умеет сравнивать строки по {@code Marker.getCreatedAt()}, но создаётся с
     * {@code setCanSorted(false)}, и клик по шапке игнорируется. Флажок включаем на
     * общем экземпляре поля в {@code ProblemSettings}.
     *
     * <p>Сохранённую сортировку {@code ProblemSettings.load} к этому моменту уже сбросила
     * на умолчание (несортируемое поле отвергается), поэтому выбор «Создано» один раз
     * перечитываем из того же XML в настройках бандла ({@code ownerId + ".Settings"}).
     */
    private static final class CreationDateSorting
    {
        private static final String FIELD_CLASS =
            "com._1c.g5.v8.dt.internal.ui.validation.CreationDateField"; //$NON-NLS-1$
        private static final String SORTING_FIELD_KEY = "sortingField"; //$NON-NLS-1$
        private static volatile boolean enabled;

        private CreationDateSorting() {}

        static void enable(IViewPart view)
        {
            if (enabled)
                return;
            try
            {
                Class<?> pluginClass = view.getClass().getClassLoader().loadClass(PLUGIN_CLASS);
                Object settings = pluginClass.getMethod("getProblemSettings").invoke(null); //$NON-NLS-1$
                Object field = creationDateField(settings);
                if (field == null)
                    return;
                enabled = true;
                if (Boolean.TRUE.equals(Global.invoke(field, "canBeSorted"))) //$NON-NLS-1$
                    return;
                Global.invoke(field, "setCanSorted", Boolean.TRUE); //$NON-NLS-1$
                String saved = savedSortingField(pluginClass, settings);
                if (FIELD_CLASS.equals(saved) && Global.invoke(settings, "getSortingField") != field) //$NON-NLS-1$
                {
                    Global.invoke(settings, "setSortingField", field); //$NON-NLS-1$
                    Global.invoke(settings, "update"); //$NON-NLS-1$
                }
            }
            catch (Exception | LinkageError e)
            {
                // Внутреннее API EDT изменилось — колонка просто остаётся несортируемой.
            }
        }

        private static Object creationDateField(Object settings)
        {
            if (!(Global.invoke(settings, "getAllFields") instanceof Collection<?> fields)) //$NON-NLS-1$
                return null;
            for (Object field : fields)
            {
                if (field != null && FIELD_CLASS.equals(field.getClass().getName()))
                    return field;
            }
            return null;
        }

        static void sortNewestFirst(IViewPart view) throws ReflectiveOperationException
        {
            enable(view);
            Class<?> plugin = view.getClass().getClassLoader().loadClass(PLUGIN_CLASS);
            Object settings = plugin.getMethod("getProblemSettings").invoke(null); //$NON-NLS-1$
            Object field = creationDateField(settings);
            if (field == null)
                throw new IllegalStateException("Колонка «Создано» недоступна");
            if (Global.invoke(settings, "getColumnSettings") instanceof List<?> columns) //$NON-NLS-1$
            {
                for (int i = 0; i < columns.size(); i++)
                {
                    Object column = columns.get(i);
                    if (Global.invoke(column, "getField") == field //$NON-NLS-1$
                        && !Boolean.TRUE.equals(Global.invoke(column, "isEnabled"))) //$NON-NLS-1$
                    {
                        var enabledColumns = new java.util.ArrayList<Object>(columns);
                        enabledColumns.set(i, withEnabled(column, true));
                        Global.invokeVoid(settings, "setColumnSettings", enabledColumns); //$NON-NLS-1$
                        break;
                    }
                }
            }
            Global.invokeVoid(settings, "setSortingField", field); //$NON-NLS-1$
            Global.invokeVoid(settings, "setReverseSortingOrder", Boolean.TRUE); //$NON-NLS-1$
            Global.invokeVoid(settings, "update"); //$NON-NLS-1$
            if (Global.invoke(settings, "getSortingField") != field //$NON-NLS-1$
                || !Boolean.TRUE.equals(Global.invoke(settings, "isEffectiveReverseSortingOrder"))) //$NON-NLS-1$
                throw new IllegalStateException("Не удалось отсортировать проблемы по дате создания");
        }

        private static Object withEnabled(Object original, boolean enabled) throws ReflectiveOperationException
        {
            Object copy = original.getClass().getConstructor(original.getClass()).newInstance(original);
            Global.invokeVoid(copy, "setEnabled", enabled); //$NON-NLS-1$
            return copy;
        }

        /** Идентификатор поля сортировки, как его записал штатный {@code ProblemSettings.save}. */
        private static String savedSortingField(Class<?> pluginClass, Object settings) throws Exception
        {
            Object plugin = pluginClass.getMethod("getDefault").invoke(null); //$NON-NLS-1$
            Object owner = Global.getField(settings, "ownerId"); //$NON-NLS-1$
            if (!(Global.invoke(plugin, "getPreferenceStore") instanceof IPreferenceStore store) //$NON-NLS-1$
                || !(Global.invoke(settings, "getRootTag") instanceof String root)) //$NON-NLS-1$
                return null;
            String xml = store.getString(owner + "." + root); //$NON-NLS-1$
            if (xml == null || xml.isEmpty())
                return null;
            return XMLMemento.createReadRoot(new StringReader(xml)).getString(SORTING_FIELD_KEY);
        }
    }

    /**
     * Текущая строка переживает полное перестроение списка (issue 1010): щелчок по шапке
     * колонки (сортировка), набор колонок, группировку, любой отбор — область, критичность,
     * тип, «Показывать все», строку поиска, отбор по проверке.
     *
     * <p>В этих случаях панель строит дерево заново: новый корень и {@code setInput}, все узлы
     * пересоздаются, выделение теряется. Штатное восстановление строки
     * ({@code getSelectedPaths} → {@code LazyTreeNodeContentProvider.loadAllPaths} →
     * {@code expandToLevel(node, 0)} + {@code setSelection}) есть только в частичном обновлении.
     *
     * <p>Источников перестроения много, поэтому строку не снимаем в момент каждого из них, а
     * помним последнюю выбранную пользователем (слушатель выделения) и восстанавливаем после
     * каждого задания обновления, сменившего корень ({@link UpdateWaitIndicator}, окончание
     * задания). Строку, скрытую отбором, заменяет ближайшая видимая группа, но цель остаётся
     * прежней и возвращается, когда отбор снова её покажет.
     */
    private static final class SelectionKeeper
    {
        private static final String KEY = "tormozit.problemViewSelectionKeeper"; //$NON-NLS-1$

        /** Последняя выбранная пользователем строка панели. */
        private static final class Target
        {
            /** Корень, для которого цель уже восстановлена (или в котором выбрана). */
            Object root;
            /** Проблемы выделенных строк; пусто — выделены только группы. */
            List<Object> markers = List.of();
            /** Пути выделенных строк — для групп ({@code getSelectedPaths}). */
            List<?> paths = List.of();
            /** Выделение, поставленное нами вместо скрытой строки: не перезаписывает цель. */
            List<?> substitute = List.of();
            /** Своё {@code setSelection} — не принимать его за выбор пользователя. */
            boolean restoring;
        }

        private SelectionKeeper() {}

        static void install(IViewPart view)
        {
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            Tree tree = viewer != null ? viewer.getTree() : null;
            if (tree == null || tree.isDisposed() || tree.getData(KEY) != null)
                return;
            Target target = new Target();
            target.root = viewer.getInput();
            tree.setData(KEY, target);
            viewer.addSelectionChangedListener(event -> remember(view, viewer, target,
                event.getStructuredSelection().toList()));
        }

        private static void remember(IViewPart view, TreeViewer viewer, Target target, List<?> selected)
        {
            if (target.restoring)
                return;
            if (selected.isEmpty())
            {
                // Пустое выделение при новом корне — это перестроение, а не снятие выделения.
                if (viewer.getInput() == target.root)
                    forget(target);
                return;
            }
            if (selected.equals(target.substitute))
                return;
            List<Object> markers = new java.util.ArrayList<>();
            for (Object node : selected)
            {
                Object marker = Global.invoke(node, "getMarker"); //$NON-NLS-1$
                if (marker != null)
                    markers.add(marker);
            }
            target.markers = markers;
            target.paths = Global.invoke(view, "getSelectedPaths") instanceof List<?> paths ? paths : List.of(); //$NON-NLS-1$
            target.substitute = List.of();
            target.root = viewer.getInput();
        }

        /**
         * Явная просьба выделить проблему: делаем её целью и ищем в дереве. Если список ещё
         * строится (панель только открыта), ждём корень; если корень сменится — цель вернёт
         * {@link #afterUpdate}.
         */
        static void reveal(IViewPart view, Marker marker, int attempt)
        {
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            Target target = targetOf(viewer);
            Object provider = Global.getField(view, "contentProvider"); //$NON-NLS-1$
            if (viewer == null || viewer.getTree().isDisposed())
                return;
            if (target == null || viewer.getInput() == null || provider == null)
            {
                if (attempt < 30)
                    Display.getDefault().timerExec(100, () -> reveal(view, marker, attempt + 1));
                return;
            }
            tryReveal(view, viewer, target, marker, (found, node) ->
            {
                if (!found && !offerFullGroup(view, viewer, target, marker, node))
                    offerResetFilters(view, viewer, target, marker);
            });
            viewer.getTree().setFocus();
        }

        private static void tryReveal(IViewPart view, TreeViewer viewer, Target target, Object marker,
            BiConsumer<Boolean, Object> result)
        {
            target.markers = List.of(marker);
            target.paths = List.of();
            target.substitute = List.copyOf(viewer.getStructuredSelection().toList());
            target.root = viewer.getInput();
            restoreMarkers(view, viewer, target, result);
        }

        /**
         * После снятия отборов список перестраивается заданием, окончание которого мы не
         * видим, а пустое выделение нового корня стирает цель ({@link #remember}) — поэтому
         * повторяем поиск, пока строка не найдётся.
         */
        private static void retryReveal(IViewPart view, Object marker, int left)
        {
            Display.getDefault().timerExec(400, () ->
            {
                TreeViewer viewer = view.getAdapter(TreeViewer.class);
                Target target = targetOf(viewer);
                if (target == null || viewer.getInput() == null)
                    return;
                tryReveal(view, viewer, target, marker, (found, node) ->
                {
                    if (!found && left > 0)
                        retryReveal(view, marker, left - 1);
                    else if (!found && marker instanceof Marker problem)
                        offerFullGroup(view, viewer, target, problem, node);
                });
            });
        }

        static boolean isLimitPlaceholder(Object group)
        {
            return group != null && group.getClass().getName().endsWith("$LimitPlaceholderGroup"); //$NON-NLS-1$
        }

        /** Проверяем, действительно ли строка попала за пределы лимита EDT в этой ветви. */
        private static boolean offerFullGroup(IViewPart view, TreeViewer viewer, Target target, Marker marker, Object node)
        {
            if (!(Global.invoke(node, "getChildrenWithoutLoading") instanceof List<?> visible) || visible.isEmpty() //$NON-NLS-1$
                || !isLimitPlaceholder(Global.invoke(visible.get(visible.size() - 1), "getGroup"))) //$NON-NLS-1$
                return false;
            Object root = viewer.getInput();
            Display display = viewer.getTree().getDisplay();
            ClassLoader loader = view.getClass().getClassLoader();
            Job job = Job.create("Поиск проблемы за пределами ограничения строк", monitor ->
            {
                List<?> all = fullGroup(loader, node, marker, visible.size() - 1);
                if (monitor.isCanceled() || display.isDisposed())
                    return;
                display.asyncExec(() ->
                {
                    if (viewer.getTree().isDisposed() || viewer.getInput() != root
                        || !target.markers.equals(List.of(marker))
                        || Global.invoke(node, "getChildrenWithoutLoading") != visible) //$NON-NLS-1$
                        return;
                    if (all.isEmpty())
                    {
                        offerResetFilters(view, viewer, target, marker);
                        return;
                    }
                    ToastNotification.show("Найти в панели",
                        "Из-за ограничения вывода в группе показано строк: " + (visible.size() - 1)
                            + ". Искомая проблема находится за пределами этого списка.",
                        10_000, () -> showFullGroup(view, viewer, root, node, visible, all, marker),
                        "Показать все строки группы (" + all.size() + ")");
                });
            });
            job.schedule();
            return true;
        }

        /**
         * Как LazyTreeNode.loadAndGetChildren, с его сортировкой и отборами.
         * Берём весь результат loadedChildren до применения лимита и помечаем дубликаты штатным методом.
         */
        private static List<?> fullGroup(ClassLoader loader, Object node, Marker marker, int limit)
        {
            String trace = "marker=" + marker.getMarkerId() + " limit=" + limit;
            try
            {
                Object manager = loader.loadClass(PLUGIN_CLASS).getMethod("getMarkerManager").invoke(null); //$NON-NLS-1$
                Object project = Global.invoke(node, "getSubtreeProject"); //$NON-NLS-1$
                if (!(manager instanceof IMarkerManagerV2 markers)
                    || !(Global.invoke(node, "getTreeFilter") instanceof MarkerFilter treeFilter) //$NON-NLS-1$
                    || !(Global.invoke(node, "buildGroupFilter") instanceof MarkerFilter groupFilter)) //$NON-NLS-1$
                    throw new IllegalStateException("Tree marker reader or filters are unavailable");
                IMarkerReader reader = markers.createReader(project instanceof IProject p ? p : null);
                if (!(Global.invoke(node, "loadedChildren", reader) instanceof Stream<?> children)) //$NON-NLS-1$
                    throw new IllegalStateException("Group rows are unavailable");
                List<?> rows;
                try (children)
                {
                    rows = children.filter(Objects::nonNull).collect(Collectors.toCollection(java.util.ArrayList::new));
                }
                int index = matchingChild(rows, marker, markerGroups(loader, marker));
                Global.tempLog("find-problem-in-view", trace + " rows=" + rows.size() + " index=" + index);
                if (index < limit)
                    return List.of();
                if (!marker.equals(Global.invoke(rows.get(index), "getMarker"))) //$NON-NLS-1$
                {
                    try (Stream<Marker> group = reader.markers(treeFilter, groupFilter))
                    {
                        boolean present = group.anyMatch(marker::equals);
                        Global.tempLog("find-problem-in-view", trace + " inGroup=" + present);
                        if (!present)
                            return List.of();
                    }
                }
                Object tagged = Global.invoke(loader.loadClass(GroupCreationDate.NODE_CLASS), "tagDuplicates", rows); //$NON-NLS-1$
                if (tagged instanceof List<?> full)
                    return full;
                throw new IllegalStateException("Cannot tag duplicate group rows");
            }
            catch (Exception | LinkageError e)
            {
                Global.tempLog("find-problem-in-view", trace + " loadFailed=" + e);
                return List.of();
            }
        }

        @SuppressWarnings("unchecked")
        private static void showFullGroup(IViewPart view, TreeViewer viewer, Object root, Object node,
            List<?> visible, List<?> all, Marker marker)
        {
            if (viewer.getTree().isDisposed())
                return;
            if (viewer.getInput() != root || Global.invoke(node, "getChildrenWithoutLoading") != visible) //$NON-NLS-1$
            {
                reveal(view, marker, 0);
                return;
            }
            Object cache = Global.getField(node, "children"); //$NON-NLS-1$
            boolean installed = cache instanceof AtomicReference<?> children
                && ((AtomicReference<List<?>>)children).compareAndSet(visible, all);
            Global.tempLog("find-problem-in-view", "marker=" + marker.getMarkerId() + " showRows=" + all.size()
                + " installed=" + installed);
            if (!installed)
            {
                ToastNotification.show("Найти в панели", "Не удалось показать все строки группы", 8_000);
                return;
            }

            Global.invoke(node, "hintExposedChildren", all.size()); //$NON-NLS-1$
            viewer.setChildCount(node, 0);
            viewer.setChildCount(node, all.size());
            if (node != root)
                viewer.setExpandedState(node, true);
            reveal(view, marker, 0);
        }

        /**
         * Строка не нашлась в дереве: если панель отобрана подстрокой поиска или проверкой,
         * предлагаем снять эти отборы. Цель остаётся прежней, поэтому после перестроения
         * списка {@link #afterUpdate} сама выделит строку.
         */
        private static void offerResetFilters(IViewPart view, TreeViewer viewer, Target target, Object marker)
        {
            UpdateWaitIndicator.State state = UpdateWaitIndicator.stateOf(view);
            boolean check = state != null && state.checkId != null;
            boolean text = Global.getField(view, "searchPattern") instanceof String pattern //$NON-NLS-1$
                && !pattern.isBlank();
            if (!check && !text)
            {
                ToastNotification.show("Найти в панели", //$NON-NLS-1$
                    "Проблема не найдена в хранимом списке. Возможно он устарел, т.к. частичные проверки редактора не сохраняют в него.", 8_000); //$NON-NLS-1$
                return;
            }
            ToastNotification.show("Найти в панели", //$NON-NLS-1$
                "Проблема скрыта отбором панели «Проблемы»", 10_000, //$NON-NLS-1$
                () ->
                {
                    try
                    {
                        if (text)
                        {
                            SearchBox search = UpdateWaitIndicator.findProblemSearchBox(viewer.getTree().getParent());
                            if (search != null && !search.isDisposed())
                                search.setText(""); //$NON-NLS-1$
                            Global.invokeVoid(view, "search", ""); //$NON-NLS-1$ //$NON-NLS-2$
                        }
                        if (check)
                            UpdateWaitIndicator.setCheckCode(view, null);
                    }
                    catch (RuntimeException e)
                    {
                        // Отбор не снялся — повтор поиска ниже всё равно покажет итог.
                    }
                    retryReveal(view, marker, 10);
                }, "Снять отборы"); //$NON-NLS-1$
        }

        private static void forget(Target target)
        {
            target.markers = List.of();
            target.paths = List.of();
            target.substitute = List.of();
        }

        private static Target targetOf(TreeViewer viewer)
        {
            Tree tree = viewer != null ? viewer.getTree() : null;
            return tree != null && !tree.isDisposed() && tree.getData(KEY) instanceof Target target ? target : null;
        }

        /**
         * Перезагрузка того же корня (отбор по проверке): новый корень не появляется, поэтому
         * {@link #afterUpdate} её не замечает — строку возвращаем сразу после перезагрузки.
         */
        static void reloadRoot(IViewPart view, Runnable reload)
        {
            Target target = targetOf(view.getAdapter(TreeViewer.class));
            if (target == null)
            {
                reload.run();
                return;
            }
            target.restoring = true;
            try
            {
                reload.run();
            }
            finally
            {
                target.restoring = false;
            }
            target.root = null;
            afterUpdate(view);
        }

        /** Окончание задания обновления панели: если корень сменился — вернуть строку. */
        static void afterUpdate(IViewPart view)
        {
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            Target target = targetOf(viewer);
            if (target == null)
                return;
            Object root = viewer.getInput();
            if (root == null || root == target.root)
                return;
            target.root = root;
            List<?> current = viewer.getStructuredSelection().toList();
            // Пользователь уже выбрал строку в новом списке — его выбор важнее.
            if (!current.isEmpty() && !current.equals(target.substitute))
                return;
            if (!target.markers.isEmpty())
                restoreMarkers(view, viewer, target);
            else if (!target.paths.isEmpty())
                restore(view, viewer, target);
        }

        /**
         * Выделенные проблемы ищем по маркеру, а не по старому пути: при смене группировки у
         * той же проблемы другие группы-предки, и штатный {@code LazyTreeNode.equals} (он
         * сравнивает и родителя) старый путь в новом дереве не находит. Спускаемся от корня,
         * на каждом уровне выбирая узел самого маркера, его проекта или группы, которую для
         * маркера даёт одна из текущих группировок ({@code MarkerGroupping.createGroup}).
         */
        private static void restoreMarkers(IViewPart view, TreeViewer viewer, Target target)
        {
            restoreMarkers(view, viewer, target, null);
        }

        /** {@code result} получает {@code true}, если все проблемы найдены в дереве, а не заменены группой. */
        private static void restoreMarkers(IViewPart view, TreeViewer viewer, Target target,
            BiConsumer<Boolean, Object> result)
        {
            Object provider = Global.getField(view, "contentProvider"); //$NON-NLS-1$
            Object root = viewer.getInput();
            ClassLoader loader = view.getClass().getClassLoader();
            if (provider == null || root == null)
                return;
            List<Object> markers = target.markers;
            Object[] found = new Object[markers.size()];
            boolean[] hidden = { false };
            int[] pending = { markers.size() };
            for (int i = 0; i < markers.size(); i++)
            {
                int index = i;
                Object marker = markers.get(i);
                List<Object> groups = markerGroups(loader, marker);
                descend(provider, loader, root, marker, groups, node ->
                {
                    found[index] = node;
                    if (!marker.equals(Global.invoke(node, "getMarker"))) //$NON-NLS-1$
                        hidden[0] = true;
                    if (--pending[0] > 0)
                        return;
                    // Пока искали, список успели перестроить ещё раз — восстановит следующее задание.
                    if (viewer.getInput() != root)
                        return;
                    List<Object> nodes = new java.util.ArrayList<>();
                    for (Object item : found)
                    {
                        if (item != null && item != root && !nodes.contains(item))
                            nodes.add(item);
                    }
                    selectNodes(viewer, target, nodes, hidden[0]);
                    if (result != null)
                        result.accept(!hidden[0], found[0]);
                });
            }
        }

        /** Группы маркера по всем текущим группировкам панели. */
        private static List<Object> markerGroups(ClassLoader loader, Object marker)
        {
            List<Object> groups = new java.util.ArrayList<>();
            try
            {
                Object settings = loader.loadClass(PLUGIN_CLASS).getMethod("getProblemSettings").invoke(null); //$NON-NLS-1$
                if (Global.invoke(settings, "getGrouppings") instanceof List<?> grouppings) //$NON-NLS-1$
                {
                    for (Object groupping : grouppings)
                    {
                        Object group = Global.invoke(groupping, "createGroup", marker); //$NON-NLS-1$
                        if (group != null)
                            groups.add(group);
                    }
                }
            }
            catch (Exception | LinkageError e)
            {
                // Без групп поиск остановится на проекте — строка не восстановится, но и не сломает список.
            }
            return groups;
        }

        /**
         * Один уровень спуска: подгрузить потомков {@code node} и перейти к подходящему.
         * {@code done} получает узел маркера или, если дальше пути нет, последний найденный предок.
         */
        private static void descend(Object provider, ClassLoader loader, Object node, Object marker,
            List<Object> groups, java.util.function.Consumer<Object> done)
        {
            Object consumer = childrenConsumer(loader, children ->
            {
                int index = matchingChild(children, marker, groups);
                if (index < 0)
                {
                    done.accept(node);
                    return;
                }
                // Ленивый узел отдаёт потомков порциями — открыть порцию с найденным, как loadPath.
                Global.invoke(node, "hintExposedChildren", index + exposedChunk(provider)); //$NON-NLS-1$
                Object child = children.get(index);
                if (marker.equals(Global.invoke(child, "getMarker"))) //$NON-NLS-1$
                    done.accept(child);
                else
                    descend(provider, loader, child, marker, groups, done);
            });
            if (consumer == null || !Global.invokeVoid(provider, "withLoadedChildren", node, consumer)) //$NON-NLS-1$
                done.accept(node);
        }

        private static int matchingChild(List<?> children, Object marker, List<Object> groups)
        {
            if (children == null)
                return -1;
            Object project = Global.invoke(marker, "getProject"); //$NON-NLS-1$
            for (int i = 0; i < children.size(); i++)
            {
                Object child = children.get(i);
                Object childMarker = Global.invoke(child, "getMarker"); //$NON-NLS-1$
                if (childMarker != null)
                {
                    if (marker.equals(childMarker))
                        return i;
                    continue;
                }
                Object group = Global.invoke(child, "getGroup"); //$NON-NLS-1$
                if (group != null ? groups.contains(group)
                    : project != null && project.equals(Global.invoke(child, "getProject"))) //$NON-NLS-1$
                    return i;
            }
            return -1;
        }

        /** {@code LazyTreeNodeContentProvider.ChildrenConsumer} — интерфейс неэкспортированного пакета. */
        private static Object childrenConsumer(ClassLoader loader, java.util.function.Consumer<List<?>> body)
        {
            try
            {
                Class<?> type = loader.loadClass(
                    "com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyTreeNodeContentProvider$ChildrenConsumer"); //$NON-NLS-1$
                return Proxy.newProxyInstance(loader, new Class<?>[] { type }, (proxy, method, args) ->
                {
                    if (!"accept".equals(method.getName())) //$NON-NLS-1$
                        return defaultProxyResult(method, args, proxy);
                    List<?> children = args[0] instanceof List<?> list ? list : null;
                    Display display = Display.getDefault();
                    if (Display.getCurrent() != null)
                        body.accept(children);
                    else if (!display.isDisposed())
                        display.asyncExec(() -> body.accept(children));
                    return null;
                });
            }
            catch (Exception | LinkageError e)
            {
                return null;
            }
        }

        private static int exposedChunk(Object provider)
        {
            try
            {
                Field field = provider.getClass().getDeclaredField("EXPOSED_CHILDREN_CHUNK"); //$NON-NLS-1$
                field.setAccessible(true);
                return field.getInt(null);
            }
            catch (Exception e)
            {
                return 1;
            }
        }

        /**
         * Выделить найденное. {@code hidden} — хотя бы одна строка скрыта отбором и заменена
         * группой: такое выделение запоминается как замена и цель не перезаписывает.
         */
        private static void selectNodes(TreeViewer viewer, Target target, List<?> nodes, boolean hidden)
        {
            if (nodes.isEmpty() || viewer.getTree().isDisposed())
                return;
            List<?> current = viewer.getStructuredSelection().toList();
            if (!current.isEmpty() && !current.equals(target.substitute))
                return;
            target.substitute = hidden ? List.copyOf(nodes) : List.of();
            target.restoring = true;
            try
            {
                for (Object node : nodes)
                    viewer.expandToLevel(node, 0);
                viewer.setSelection(new StructuredSelection(nodes), true);
            }
            finally
            {
                target.restoring = false;
            }
        }

        /** Выделены только группы — штатный путь по сохранённым путям. */
        private static void restore(IViewPart view, TreeViewer viewer, Target target)
        {
            Object provider = Global.getField(view, "contentProvider"); //$NON-NLS-1$
            Object root = viewer.getInput();
            List<?> paths = target.paths;
            java.util.function.Consumer<List<?>> select = nodes ->
            {
                if (nodes == null || viewer.getTree().isDisposed() || viewer.getInput() != root)
                    return;
                boolean hidden = false;
                for (int i = 0; i < nodes.size() && i < paths.size(); i++)
                {
                    if (paths.get(i) instanceof List<?> path && !path.isEmpty()
                        && !path.get(path.size() - 1).equals(nodes.get(i)))
                        hidden = true;
                }
                List<Object> visible = new java.util.ArrayList<>();
                for (Object node : nodes)
                {
                    if (node != null && node != root && !visible.contains(node))
                        visible.add(node);
                }
                selectNodes(viewer, target, visible, hidden);
            };
            Global.invoke(provider, "loadAllPaths", paths, (java.util.function.Consumer<List<?>>)nodes -> //$NON-NLS-1$
            {
                Display display = viewer.getTree().getDisplay();
                if (Display.getCurrent() != null)
                    select.accept(nodes);
                else if (!display.isDisposed())
                    display.asyncExec(() -> select.accept(nodes));
            });
        }
    }

    /** Локализованная строка EDT из неэкспортированного {@code Messages}. */
    private static String message(ClassLoader loader, String fieldName)
    {
        try
        {
            Field field = loader.loadClass(MESSAGES_CLASS).getDeclaredField(fieldName);
            field.setAccessible(true);
            Object value = field.get(null);
            return value instanceof String text && !text.isBlank() ? text.trim() : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static boolean isProblemView(IViewPart view)
    {
        return view != null && ProblemViewMarkers.PROBLEM_VIEW_ID.equals(view.getViewSite().getId());
    }

    // === Области отбора «Отобранное в проекте навигатора» / «Активный набор проекта» (issue 462) ===
    //
    // Радио добавляет ProblemFiltersDialogHook, режим хранит ProblemViewComfortScope. Здесь:
    // синтетическая ScopeSelection из объектов области + перевод штатной «Области возникновения»
    // в CURRENT_ELEMENT (по ней панель отбирает маркеры по конкретным объектам и их потомкам).

    private static void installComfortScope(IViewPart view)
    {
        synchronized (comfortInstalled)
        {
            if (comfortInstalled.containsKey(view))
                return;
            comfortInstalled.put(view, Boolean.TRUE);
        }
        ClassLoader loader = view.getClass().getClassLoader();
        Object filters = problemFilters(loader);
        if (filters == null)
        {
            Debug.log("installComfortScope: no ProblemFilters"); //$NON-NLS-1$
            return;
        }

        installComfortGlobalListeners();

        // Смена активного проекта страницы — пересобрать нашу область (её проект =
        // активный проект). Это не «каждый клик»: слушатель срабатывает только на
        // реальную смену контекстного проекта, потому потока обновлений нет.
        IWorkbenchPage page = view.getSite().getPage();
        ActiveProjectTracker.bootstrapPage(page);
        ActiveProjectTracker.ContextProjectListener projectListener = (p, previous, current) ->
        {
            if (!java.util.Objects.equals(previous, current) && view.getSite() != null
                && ProblemViewComfortScope.mode() != ProblemViewComfortScope.Mode.NONE)
            {
                Display.getDefault().asyncExec(() -> applyComfortScope(view, filters, loader));
            }
        };
        ActiveProjectTracker.addListener(page, projectListener);

        // При восстановлении панели контекст проекта ещё может загружаться.
        // Изменение готовности не меняет активный IProject, поэтому слушателя
        // ActiveProjectTracker недостаточно: пересчитываем область по событию EDT.
        IWorkspaceOrchestrator orchestrator = Global.getOsgiService(IWorkspaceOrchestrator.class);
        Map<Object, Boolean> projectReadiness = java.util.Collections.synchronizedMap(new WeakHashMap<>());
        IWorkspaceOrchestratorListener readyListener = event ->
        {
            if (!event.isStateChanged())
                return;
            boolean started = orchestrator.isStarted(event.getProject());
            IProject workspaceProject = event.getProject().getWorkspaceProject();
            boolean ready = started && !event.isProjectClosing();
            Boolean previous = projectReadiness.put(workspaceProject != null ? workspaceProject : event.getProject(), ready);
            // У события может не быть связанного IProject рабочей области.
            // Такие события не участвуют в выборе активного проекта панели.
            if (workspaceProject == null)
                return;
            // Состояния конвейера меняются и при обычных операциях готового проекта.
            // Область пересчитываем только на переходе в готовность, включая перезапуск.
            if (!ready || Boolean.TRUE.equals(previous))
                return;
            Display.getDefault().asyncExec(() ->
            {
                if (view.getSite() == null || view.getSite().getPage() == null
                    || ProblemViewComfortScope.mode() == ProblemViewComfortScope.Mode.NONE)
                    return;
                IProject active = ActiveProjectTracker.resolveContextProject(page);
                if (workspaceProject.equals(active))
                    applyComfortScope(view, filters, loader);
            });
        };
        if (orchestrator != null)
            orchestrator.addListener(readyListener);

        // Метку установки снять при закрытии панели (иначе следующий её экземпляр
        // не переустановит хук).
        if (view.getAdapter(TreeViewer.class) instanceof TreeViewer viewer
            && viewer.getTree() != null && !viewer.getTree().isDisposed())
        {
            viewer.getTree().addDisposeListener(e ->
            {
                ActiveProjectTracker.removeListener(page, projectListener);
                if (orchestrator != null)
                    orchestrator.removeListener(readyListener);
                synchronized (comfortInstalled)
                {
                    comfortInstalled.remove(view);
                }
                comfortSyntheticSelection.remove(view);
                comfortAppliedScope.remove(view);
                comfortAppliedProject.remove(view);
                holdProjectScope = false;
            });
        }

        startComfortReassertTicker(view, filters, loader);
    }

    private static volatile boolean comfortGlobalListeners;

    /**
     * Слушатели наборов — один раз на процесс: панель проблем — синглтон, набор
     * объектов у режимов общий, поэтому на изменение наборов пересобираем область
     * во всех открытых панелях.
     */
    private static void installComfortGlobalListeners()
    {
        if (comfortGlobalListeners)
            return;
        comfortGlobalListeners = true;
        Runnable rebuildAll = () -> Display.getDefault().asyncExec(ProblemViewHook::rebuildComfortScopeEverywhere);
        try
        {
            ObjectSets.getInstance().addChangeListener(rebuildAll);
            ObjectSetsAddTargetState.getInstance().addListener(rebuildAll);
        }
        catch (RuntimeException e)
        {
            Debug.log("installComfortGlobalListeners: " + e); //$NON-NLS-1$
        }
        ProblemViewComfortScope.addListener(
            () -> Display.getDefault().asyncExec(() ->
            {
                holdProjectScope = false;
                rebuildComfortScopeEverywhere();
            }));

        // Выбор штатного радио «Области возникновения» (в диалоге его перехватывает
        // ProblemFiltersDialogHook, а вот пулдаун/меню панели идут прямо через команду)
        // — сбрасывает наш режим.
        ICommandService commandService = PlatformUI.isWorkbenchRunning()
            ? PlatformUI.getWorkbench().getService(ICommandService.class) : null;
        if (commandService != null)
        {
            commandService.addExecutionListener(new IExecutionListener()
            {
                @Override public void postExecuteSuccess(String commandId, Object returnValue)
                {
                    if (NATIVE_SCOPE_COMMAND_ID.equals(commandId))
                    {
                        holdProjectScope = false;
                        ProblemViewComfortScope.setMode(ProblemViewComfortScope.Mode.NONE);
                    }
                    else if (NAVIGATOR_SUBSYSTEMS_FILTER_COMMAND_ID.equals(commandId)
                        && ProblemViewComfortScope.mode() == ProblemViewComfortScope.Mode.NAVIGATOR)
                    {
                        // Фильтр по подсистемам в навигаторе применяется асинхронно.
                        Display.getDefault().timerExec(400, () ->
                        {
                            holdProjectScope = false;
                            rebuildComfortScopeEverywhere();
                        });
                    }
                }

                @Override public void preExecute(String commandId, org.eclipse.core.commands.ExecutionEvent event) {}
                @Override public void postExecuteFailure(String commandId, ExecutionException exception) {}
                @Override public void notHandled(String commandId, NotHandledException exception) {}
            });
        }
    }

    private static void rebuildComfortScopeEverywhere()
    {
        java.util.List<IViewPart> views;
        synchronized (comfortInstalled)
        {
            views = new java.util.ArrayList<>(comfortInstalled.keySet());
        }
        for (IViewPart view : views)
        {
            if (view.getSite() == null)
                continue;
            ClassLoader loader = view.getClass().getClassLoader();
            Object filters = problemFilters(loader);
            if (filters != null)
                applyComfortScope(view, filters, loader);
        }
    }

    /**
     * Вызывается на каждый показ панели: если режим активен — восстановить нашу
     * область, если панель её сбросила. Дешёвая сверка, без пересборки на каждый
     * показ (полная пересборка — только на смену режима/наборов).
     */
    private static void refreshComfortScope(IViewPart view)
    {
        if (view.getSite() == null || ProblemViewComfortScope.mode() == ProblemViewComfortScope.Mode.NONE)
            return;
        ClassLoader loader = view.getClass().getClassLoader();
        Object filters = problemFilters(loader);
        if (filters != null)
            reassertComfortScope(view, filters, loader);
    }

    /**
     * Полное наложение: разрешить объекты области в фоне (открывает BM-транзакции),
     * затем в UI-потоке подменить {@code scopeSelection} и обновить панель.
     */
    private static void applyComfortScope(IViewPart view, Object filters, ClassLoader loader)
    {
        if (holdProjectScope || view.getSite() == null)
            return;
        ProblemViewComfortScope.Mode mode = ProblemViewComfortScope.mode();
        if (mode == ProblemViewComfortScope.Mode.NONE || !ComfortSettings.isReplaceListFiltersEnabled())
        {
            clearComfortScope(view, filters, loader);
            return;
        }
        IWorkbenchPage page = view.getSite().getPage();
        // Панель отбирает по одному проекту (getCurrentProject), поэтому область
        // ограничивается активным проектом.
        IProject active = ActiveProjectTracker.resolveContextProject(page);
        IWorkspaceOrchestrator orchestrator = Global.getOsgiService(IWorkspaceOrchestrator.class);
        boolean started = active == null || orchestrator == null || orchestrator.isStarted(active);
        // Отсутствующая при загрузке модель не означает пустой отбор.
        // Повторное применение закажет readyListener после запуска контекста EDT.
        if (!started)
            return;
        Map<String, List<String>> refs = ProblemViewComfortScope.collectRefs();

        // Нечем сузить: «Отобранное в проекте навигатора» без активного отбора —
        // это весь проект навигатора; «Активный набор проекта» без набора — без
        // ограничения. Так режим никогда не «залипает» на текущем выделении.
        IProject fallbackProject =
            mode == ProblemViewComfortScope.Mode.NAVIGATOR ? active : null;

        Job job = Job.create("Комфорт: область панели проблем", (ICoreRunnable)monitor -> //$NON-NLS-1$
        {
            Map<IProject, Set<EObject>> data =
                refs.isEmpty() ? Map.of() : resolveComfortScopeObjects(page, refs, active);
            Display.getDefault().asyncExec(
                () -> injectComfortScope(view, filters, loader, data, fallbackProject));
        });
        job.setSystem(true);
        job.schedule();
    }

    /** Разрешение владеющих ссылок в {@link EObject} метаданных активного проекта. */
    private static Map<IProject, Set<EObject>> resolveComfortScopeObjects(
        IWorkbenchPage page, Map<String, List<String>> refs, IProject preferred)
    {
        Map<IProject, Set<EObject>> result = new LinkedHashMap<>();
        // Ровно один проект: активный, если он есть среди отобранных, иначе первый.
        String chosen = chooseComfortScopeProject(refs, preferred);
        for (Map.Entry<String, List<String>> entry : refs.entrySet())
        {
            String projectName = entry.getKey();
            if (projectName == null || !projectName.equals(chosen))
                continue;
            IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
            if (project == null || !project.isOpen())
                continue;
            Set<EObject> objects = new LinkedHashSet<>();
            for (String ref : entry.getValue())
            {
                EObject eObject = null;
                try
                {
                    eObject = GoToDefinition.resolveEObjectForFullName(ref, page, project);
                }
                catch (RuntimeException e)
                {
                    Debug.log("resolveComfortScopeObjects: " + ref + ": " + e); //$NON-NLS-1$ //$NON-NLS-2$
                }
                if (eObject != null)
                    objects.add(eObject);
            }
            if (!objects.isEmpty())
                result.put(project, objects);
        }
        return result;
    }

    /**
     * Проект, по объектам которого сужаем: только активный, и только если отбор
     * навигатора его затрагивает. Иначе {@code null} — {@link #injectComfortScope}
     * возьмёт весь активный проект ({@code CURRENT_PROJECT}).
     */
    private static String chooseComfortScopeProject(Map<String, List<String>> refs, IProject preferred)
    {
        String preferredName = preferred != null ? preferred.getName() : null;
        return preferredName != null && refs.containsKey(preferredName) ? preferredName : null;
    }

    private static void injectComfortScope(IViewPart view, Object filters, ClassLoader loader,
        Map<IProject, Set<EObject>> data, IProject fallbackProject)
    {
        if (view.getSite() == null || ProblemViewComfortScope.mode() == ProblemViewComfortScope.Mode.NONE
            || !ComfortSettings.isReplaceListFiltersEnabled())
            return;

        Object selection;
        String scopeName;
        IProject scopeProject;
        if (!data.isEmpty())
        {
            selection = newObjectsScopeSelection(loader, data, null);
            scopeName = SCOPE_CURRENT_ELEMENT;
            scopeProject = data.keySet().iterator().next();
        }
        else if (fallbackProject != null)
        {
            selection = newProjectScopeSelection(loader, fallbackProject);
            scopeName = SCOPE_CURRENT_PROJECT;
            scopeProject = fallbackProject;
        }
        else
        {
            // «Активный набор проекта» без набора — без ограничения по области.
            selection = newProjectScopeSelection(loader, null);
            scopeName = SCOPE_ALL;
            scopeProject = null;
        }
        if (selection == null)
            return;

        comfortSyntheticSelection.put(view, selection);
        comfortAppliedScope.put(view, scopeName);
        if (scopeProject != null)
            comfortAppliedProject.put(view, scopeProject);
        else
            comfortAppliedProject.remove(view);
        Global.setField(view, "scopeSelection", selection); //$NON-NLS-1$
        forceComfortScope(filters, loader, scopeName);
        // Пока наша область активна, панель не должна перестраивать scopeSelection на
        // каждое выделение в навигаторе/редакторе — снимаем её слушатель выделения.
        setPanelSelectionTracking(view, false);
        Global.invoke(filters, "update"); //$NON-NLS-1$
    }

    /**
     * Тихая сверка (тикер): если поле {@code scopeSelection} или область кто-то
     * подменил — вернуть наши <b>без</b> {@code update()}: содержимое не менялось.
     */
    private static void reassertComfortScope(IViewPart view, Object filters, ClassLoader loader)
    {
        if (holdProjectScope)
            return;
        if (view.getSite() == null || ProblemViewComfortScope.mode() == ProblemViewComfortScope.Mode.NONE
            || !ComfortSettings.isReplaceListFiltersEnabled())
        {
            clearComfortScope(view, filters, loader);
            return;
        }
        Object synthetic = comfortSyntheticSelection.get(view);
        String scopeName = comfortAppliedScope.get(view);
        if (synthetic == null || scopeName == null)
        {
            applyComfortScope(view, filters, loader);
            return;
        }
        // Активный проект сменился — область относится к другому проекту, пересобрать.
        IProject appliedProject = comfortAppliedProject.get(view);
        if (appliedProject != null && view.getSite().getPage() != null
            && !appliedProject.equals(ActiveProjectTracker.resolveContextProject(view.getSite().getPage())))
        {
            applyComfortScope(view, filters, loader);
            return;
        }
        setPanelSelectionTracking(view, false);
        if (Global.getField(view, "scopeSelection") != synthetic) //$NON-NLS-1$
            Global.setField(view, "scopeSelection", synthetic); //$NON-NLS-1$
        if (!scopeName.equals(scopeName(Global.invoke(filters, "getScope")))) //$NON-NLS-1$
            forceComfortScope(filters, loader, scopeName);
    }

    /**
     * Слушатель выделения самой панели ({@code LazyProblemView implements ISelectionListener},
     * регистрируется через {@code ISelectionService.addPostSelectionListener}).
     */
    private static void setPanelSelectionTracking(IViewPart view, boolean enabled)
    {
        if (!(view instanceof ISelectionListener listener) || view.getSite() == null)
            return;
        IWorkbenchWindow window = view.getSite().getWorkbenchWindow();
        ISelectionService service = window != null ? window.getSelectionService() : null;
        if (service == null)
            return;
        try
        {
            if (enabled)
                service.addPostSelectionListener(listener);
            else
                service.removePostSelectionListener(listener);
        }
        catch (RuntimeException e)
        {
            Debug.log("setPanelSelectionTracking: " + e); //$NON-NLS-1$
        }
    }

    private static void clearComfortScope(IViewPart view, Object filters, ClassLoader loader)
    {
        String applied = comfortAppliedScope.remove(view);
        comfortAppliedProject.remove(view);
        if (comfortSyntheticSelection.remove(view) == null)
            return;
        setPanelSelectionTracking(view, true);
        // NONE означает переход к штатному отбору. Выбранная область может совпадать
        // со штатной областью, которую использовал Комфорт, например CURRENT_ELEMENT.
        // Сброс нужен при отключении улучшений списков, пока выбран режим Комфорта.
        ProblemViewComfortScope.Mode mode = ProblemViewComfortScope.mode();
        String currentScope = scopeName(Global.invoke(filters, "getScope")); //$NON-NLS-1$
        boolean resetScope = mode != ProblemViewComfortScope.Mode.NONE
            && applied != null && applied.equals(currentScope);
        Object all = resetScope ? scopeConstant(loader, SCOPE_ALL) : null;
        if (all != null)
        {
            Global.invokeVoid(filters, "setScope", all); //$NON-NLS-1$
            Global.invokeVoid(filters, "setShowAll", Boolean.TRUE); //$NON-NLS-1$
        }
        Object manager = Global.getField(view, "scopeSelectionManager"); //$NON-NLS-1$
        Object fresh = manager != null
            ? Global.invoke(manager, "getScopeFromNavigatorSelection", view.getSite()) : null; //$NON-NLS-1$
        if (fresh == null)
            fresh = newProjectScopeSelection(loader, null);
        if (fresh != null)
            Global.setField(view, "scopeSelection", fresh); //$NON-NLS-1$
        Global.invoke(filters, "update"); //$NON-NLS-1$
    }

    /** Синтетическая область с объектами по проектам ({@code CURRENT_ELEMENT}). */
    private static Object newObjectsScopeSelection(ClassLoader loader, Map<IProject, Set<EObject>> data, IProject project)
    {
        Object selection = newProjectScopeSelection(loader, project);
        if (selection != null && data != null && !data.isEmpty()
            && Global.invoke(selection, "getSelectedObjects") instanceof Map<?, ?> mapObj) //$NON-NLS-1$
        {
            @SuppressWarnings("unchecked")
            Map<IProject, Set<EObject>> map = (Map<IProject, Set<EObject>>)mapObj;
            map.putAll(data);
        }
        return selection;
    }

    /** Синтетическая область с одним проектом ({@code CURRENT_PROJECT}); {@code null} — пустая. */
    private static Object newProjectScopeSelection(ClassLoader loader, IProject project)
    {
        Object selection = newEmptyScopeSelection(loader);
        if (selection != null && project != null
            && Global.invoke(selection, "getSelectedProjects") instanceof java.util.Set<?> setObj) //$NON-NLS-1$
        {
            @SuppressWarnings("unchecked")
            java.util.Set<IProject> set = (java.util.Set<IProject>)setObj;
            set.add(project);
        }
        return selection;
    }

    private static Object newEmptyScopeSelection(ClassLoader loader)
    {
        try
        {
            return loader.loadClass(SCOPE_SELECTION_CLASS).getDeclaredConstructor().newInstance();
        }
        catch (ReflectiveOperationException e)
        {
            Debug.log("newEmptyScopeSelection: " + e); //$NON-NLS-1$
            return null;
        }
    }

    private static void forceComfortScope(Object filters, ClassLoader loader, String scopeName)
    {
        Object scope = scopeConstant(loader, scopeName);
        if (scope == null)
            return;
        // Всегда showAll=false: наши режимы оставляют отбор по критичности/типу, а
        // сама область при SCOPE_ALL просто ничего не сужает.
        if (Boolean.TRUE.equals(Global.invoke(filters, "isShowAll"))) //$NON-NLS-1$
            Global.invokeVoid(filters, "setShowAll", Boolean.FALSE); //$NON-NLS-1$
        if (Global.invoke(filters, "getScope") != scope) //$NON-NLS-1$
            Global.invokeVoid(filters, "setScope", scope); //$NON-NLS-1$
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Object scopeConstant(ClassLoader loader, String name)
    {
        try
        {
            return Enum.valueOf((Class)loader.loadClass(SCOPE_ENUM_CLASS), name);
        }
        catch (ReflectiveOperationException | IllegalArgumentException e)
        {
            Debug.log("scopeConstant: " + name + ": " + e); //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        }
    }

    private static void startComfortReassertTicker(IViewPart view, Object filters, ClassLoader loader)
    {
        Display display = Display.getDefault();
        Runnable[] tick = new Runnable[1];
        tick[0] = () ->
        {
            if (view.getSite() == null || view.getSite().getPage() == null)
                return;
            if (ProblemViewComfortScope.mode() != ProblemViewComfortScope.Mode.NONE
                && view.getSite().getPage().isPartVisible(view))
            {
                reassertComfortScope(view, filters, loader);
            }
            display.timerExec(COMFORT_REASSERT_MS, tick[0]);
        };
        display.timerExec(COMFORT_REASSERT_MS, tick[0]);
    }

    /**
     * Код проверки может быть обычным ({@code undefined-variable}) или коротким
     * в пределах проекта ({@code SU47}). Все команды открытия передают его в
     * {@link ValidationChecksFilterHook}, который разрешает полный {@link CheckUid}
     * и назначает текущую строку после создания списка. Штатный {@code applyData}
     * не получает цель, чтобы не было второго назначения строки.
     */
    static void openCheckSettings(Shell shell, Marker marker)
    {
        if (marker == null)
            return;
        openCheckSettings(shell, marker.getProject(), marker.getCheckId());
    }

    /** То же по проекту и коду проверки — без маркера (подсказка редактора модуля). */
    static void openCheckSettings(Shell shell, IProject project, String code)
    {
        if (code == null || code.isBlank() || project == null)
        {
            Debug.log("openCheckSettings: no check id or project"); //$NON-NLS-1$
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put(ValidationChecksFilterHook.OPEN_CHECK_DATA_KEY, code);
        Debug.log("openCheckSettings: " + code); //$NON-NLS-1$
        Shell target = normalizeParentShell(shell != null ? shell : Display.getDefault().getActiveShell());
        CheckSettingsWindowGuard.log("before-create code=" + code, target);
        PreferenceDialog dialog =
            PreferencesUtil.createPropertyDialogOn(target, project, CHECKS_PAGE_ID, null, data);
        if (dialog == null)
        {
            CheckSettingsWindowGuard.log("create-returned-null", target);
            return;
        }
        openPropertyDialog(dialog, target);
    }

    /**
     * Открывает окно параметров проекта и держит его на экране: EDT умеет отдать
     * модальному окну координаты за пределами рабочего стола (наблюдалось
     * {@code y=-807} при рабочем столе до {@code y=1040}), и тогда окна не видно,
     * а главное окно заблокировано модальностью — снаружи это «ЕДТ не отвечает»
     * без индикатора. Исправление координат — в {@link CheckSettingsWindowGuard}.
     */
    private static void openPropertyDialog(PreferenceDialog dialog, Shell target)
    {
        CheckSettingsWindowGuard.guard(dialog);
        dialog.open();
        CheckSettingsWindowGuard.log("open-returned", target);
    }

    /**
     * Держит модальное окно параметров проекта на экране.
     * <p>
     * Наблюдалось 20.11.2026 (окно «Свойства для АФВ»): окно существует и крутит свой
     * модальный цикл, но его координаты — за верхней границей рабочего стола
     * ({@code t=-807, b=-202}). Главное окно при этом заблокировано модальностью, самого
     * окна не видно — снаружи это «ЕДТ не отвечает» без индикатора. Поэтому сразу после
     * показа окно проверяется: если его заголовок недостижим (окно за пределами
     * мониторов), оно возвращается на монитор владельца и активируется.
     * <p>
     * Диагностика безусловная: что было и что исправлено — в
     * {@code .tmp/temp-logs/check-settings-window.log}.
     */
    private static final class CheckSettingsWindowGuard
    {
        /** Первая проверка — когда окно уже показано и модальный цикл начал крутиться. */
        private static final int FIRST_CHECK_MS = 250;
        /** Повторная: координаты может переставить и сама EDT уже после показа. */
        private static final int LATE_CHECK_MS = 1500;
        /** Точка в заголовке окна, по которой проверяем достижимость окна мышью. */
        private static final int TITLE_PROBE_X = 20;
        private static final int TITLE_PROBE_Y = 5;

        static void guard(PreferenceDialog dialog)
        {
            if (dialog == null)
                return;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            log("guard dialog=" + Integer.toHexString(System.identityHashCode(dialog)), dialog.getShell());
            display.timerExec(FIRST_CHECK_MS, () -> ensureOnScreen(dialog));
            display.timerExec(LATE_CHECK_MS, () -> ensureOnScreen(dialog));
        }

        /**
         * Один проход: показать окно и вернуть его в пределы рабочего стола, если надо.
         * Если заголовок уже достижим, окно не двигаем — не переставляем то, что пользователь
         * поставил сам; трогаем только невидимое или уехавшее за экран.
         */
        static void ensureOnScreen(PreferenceDialog dialog)
        {
            Shell shell = dialog == null ? null : dialog.getShell();
            if (shell == null || shell.isDisposed())
                return;
            Display display = shell.getDisplay();
            if (display == null || display.isDisposed())
                return;
            Rectangle bounds = shell.getBounds();
            if (!shell.isVisible() && (bounds.width <= 0 || bounds.height <= 0))
            {
                // Окно ещё не показано (createShell/openShell не доехали) — не трогаем его.
                log("not-open-yet", shell);
                return;
            }
            Monitor monitor = monitorFor(shell);
            Rectangle area = monitor.getClientArea();
            boolean onScreen = titleReachable(display, bounds);
            boolean active = display.getActiveShell() == shell;
            StringBuilder text = new StringBuilder("check bounds=").append(bounds)
                .append(" area=").append(area).append(" titleReachable=").append(onScreen)
                .append(" visible=").append(shell.isVisible()).append(" active=").append(active);
            if (onScreen && shell.isVisible())
            {
                // Модальное окно может остаться за главным окном: тогда его тоже не видно.
                if (display.getActiveShell() != null && !active)
                {
                    shell.forceActive();
                    text.append(" -> activated");
                }
                log(text.toString(), shell);
                return;
            }
            Rectangle fixed = placeInside(bounds, area);
            shell.setMinimized(false);
            if (!fixed.equals(bounds))
                shell.setBounds(fixed);
            if (!shell.isVisible())
                shell.setVisible(true);
            shell.forceActive();
            text.append(" -> fixed=").append(fixed);
            log(text.toString(), shell);
        }

        /** Монитор владельца окна; владелец уничтожен — монитор, ближайший к самому окну. */
        private static Monitor monitorFor(Shell shell)
        {
            Shell owner = shell.getParent() instanceof Shell parent && !parent.isDisposed() ? parent : null;
            return owner != null ? owner.getMonitor() : shell.getMonitor();
        }

        /** Верхняя полоса окна (за неё тянут мышью) попадает в рабочий стол какого-то монитора. */
        static boolean titleReachable(Display display, Rectangle bounds)
        {
            if (bounds.width <= 0 || bounds.height <= 0)
                return false;
            int x = bounds.x + Math.min(TITLE_PROBE_X, Math.max(1, bounds.width / 2));
            int y = bounds.y + TITLE_PROBE_Y;
            for (Monitor monitor : display.getMonitors())
                if (monitor.getClientArea().contains(x, y))
                    return true;
            return false;
        }

        /**
         * Координаты окна внутри рабочего стола: окно целиком за пределами — по центру монитора,
         * иначе сдвиг к ближайшей границе с сохранением размера (размер урезается по монитору).
         */
        private static Rectangle placeInside(Rectangle bounds, Rectangle area)
        {
            int width = Math.min(Math.max(bounds.width, 1), area.width);
            int height = Math.min(Math.max(bounds.height, 1), area.height);
            boolean outside = bounds.width <= 0 || bounds.height <= 0
                || bounds.x + bounds.width <= area.x || bounds.x >= area.x + area.width
                || bounds.y + bounds.height <= area.y || bounds.y >= area.y + area.height;
            if (outside)
                return new Rectangle(area.x + Math.max(0, (area.width - width) / 2),
                    area.y + Math.max(0, (area.height - height) / 2), width, height);
            int x = Math.min(Math.max(bounds.x, area.x), area.x + Math.max(0, area.width - width));
            int y = Math.min(Math.max(bounds.y, area.y), area.y + Math.max(0, area.height - height));
            return new Rectangle(x, y, width, height);
        }

        static void log(String phase, Shell shell)
        {
            Display display = Display.getCurrent();
            StringBuilder text = new StringBuilder(phase).append(" target=").append(describe(shell));
            if (display != null && !display.isDisposed())
            {
                text.append(" active=").append(describe(display.getActiveShell()));
                for (Shell other : display.getShells())
                    text.append(" shell=").append(describe(other));
                for (Monitor monitor : display.getMonitors())
                    text.append(" monitor=").append(monitor.getClientArea());
            }
        }

        private static String describe(Shell shell)
        {
            if (shell == null)
                return "null";
            String id = Integer.toHexString(System.identityHashCode(shell));
            if (shell.isDisposed())
                return id + "{disposed}";
            Shell parent = shell.getParent() instanceof Shell owner ? owner : null;
            return id + "{title=" + shell.getText() + ", bounds=" + shell.getBounds()
                + ", visible=" + shell.getVisible() + ", enabled=" + shell.getEnabled()
                + ", minimized=" + shell.getMinimized() + ", style=" + shell.getStyle()
                + ", parent=" + (parent == null ? "null"
                    : Integer.toHexString(System.identityHashCode(parent))) + "}";
        }
    }

    /** Открывает страницу параметров проекта с идентификатором {@code pageId}. */
    static void openProjectPage(Shell shell, IProject project, String pageId)
    {
        if (project == null)
            return;
        Shell target = normalizeParentShell(shell != null ? shell : Display.getDefault().getActiveShell());
        CheckSettingsWindowGuard.log("project-page " + pageId, target);
        PreferenceDialog dialog = PreferencesUtil.createPropertyDialogOn(target, project, pageId, null, null);
        if (dialog != null)
            openPropertyDialog(dialog, target);
    }

    /**
     * Родитель окна параметров — только полноценное окно, не всплывающая подсказка.
     * <p>
     * Подсказка предупреждения в редакторе модуля ({@code BslCheckSettingsHoverContributor})
     * зовёт открытие из своего {@code Shell} без рамки ({@code SWT.ON_TOP} / без
     * {@link SWT#TITLE}), и он же в этот момент активный. Подсказка закрывается сразу по
     * нажатию кнопки, поэтому к моменту закрытия окна параметров владелец уже уничтожен:
     * Windows активировать некого и переводит фокус на другое приложение. Поднимаемся по
     * цепочке владельцев до окна с рамкой, а если такого нет — берём окно EDT.
     * <p>
     * Окно за пределами экрана владельцем не берём: подсказка и другие служебные окна могут
     * стоять вне рабочего стола, и окно, построенное относительно такого владельца, тоже
     * окажется за экраном (20.11.2026: «Свойства для АФВ» с {@code t=-807}).
     */
    private static Shell normalizeParentShell(Shell shell)
    {
        Shell current = shell;
        while (current != null && !current.isDisposed())
        {
            if ((current.getStyle() & SWT.TITLE) != 0 && (current.getStyle() & SWT.ON_TOP) == 0
                && isShellOnScreen(current))
                return current;
            current = current.getParent() instanceof Shell parent ? parent : null;
        }
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        return window != null ? window.getShell() : shell;
    }

    /** Окно реально на экране: его заголовок достижим мышью. */
    private static boolean isShellOnScreen(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return false;
        Display display = shell.getDisplay();
        return display != null && !display.isDisposed()
            && CheckSettingsWindowGuard.titleReachable(display, shell.getBounds());
    }

    /**
     * Пока штатные Job обновления и загрузки списка ещё работают, надпись
     * «0 элементов» вводит в заблуждение: {@code LazyProblemView.update} сначала
     * ставит в очередь UI очистку дерева, потом на том же Job ждёт
     * {@code IMarkerReader.getMarkerInfo} (индекс Lucene), и только после ответа
     * пишет итоги. Если итог пока ноль, штатный текст — {@code MarkerStats_0_items}.
     *
     * <p>На области «Текущий элемент» Job иногда строит отбор только из числового
     * id объекта, без пути {@code Module.bsl}. Маркеры висят на файле модуля, запрос
     * даёт 0, дерево очищается. В тот же объект фильтра, который уже ушёл в
     * {@code updateViewer}, возвращаем пути модуля с последнего ненулевого запроса
     * по тем же id — и индекс, и дерево видят полный отбор. Повтор
     * {@code selectionChanged} здесь не помогает: он тоже даёт усечённый отбор.
     * Повтор с редактора оставляем только для отбора «всегда ложь».
     *
     * <p>Пока проверки ещё считают объекты текущей области ({@code isIdle()} ложь)
     * или штатный Job грузит список, слева от итогов крутится индикатор:
     * список неполный. Итоги в шапке — штатные, как у списка: пустое дерево
     * не подписываем прошлым «Ошибок: N».
     */
    private static final class UpdateWaitIndicator
    {
        /** Прежний текстовый суффикс — снимаем, если ещё остался в шапке. */
        private static final String WAIT_TEXT = "Обновление…"; //$NON-NLS-1$

        private static final String WAIT_SUFFIX = ", " + WAIT_TEXT; //$NON-NLS-1$

        private static final String LAZY_MESSAGES =
            "com._1c.g5.v8.dt.internal.ui.validation.lazytree.Messages"; //$NON-NLS-1$

        private static final String STATS_MESSAGES =
            "com._1c.g5.v8.dt.internal.ui.validation.Messages"; //$NON-NLS-1$

        private static final String MARKER_STATS =
            "com._1c.g5.v8.dt.internal.ui.validation.MarkerStats"; //$NON-NLS-1$

        /** Редкие отказы панели в temp-logs. Обычные старты задач сюда не пишутся. */

        /** Как часто повторять ту же поломку, пока она не прошла. */
        private static final long HEALTH_REPEAT_MS = 10 * 60_000L;

        /** Сколько листьев с маркером смотреть, прежде чем решить, что текст ячеек пустой. */
        private static final int HEALTH_SAMPLE_CAP = 40;

        private static final Map<String, Boolean> labelFailures = new ConcurrentHashMap<>();

        private static volatile boolean healthProbeQueued;

        private static volatile boolean healthProbeFailed;

        private static int consecutiveBroken;

        private static String activeBreak;

        private static long activeBreakLoggedAt;

        private static int activeBreakRepeats;

        /**
         * Сколько задача обновления панели может идти, прежде чем считаем её зависшей.
         * <p>
         * {@code LazyProblemView.update} ждёт {@code CountDownLatch}, который не придёт, если
         * загрузка детей узла упала: {@code LazyTreeNodeContentProvider} не уведомляет ожидающих
         * потребителей при ошибке задачи (20.11.2026 09:32:56 — NPE «resolvedDataCache is null»
         * в {@code Marker.getLocation} для узла «Значительные»). Такая задача не завершается
         * никогда, а пока она жива, EDT не создаёт следующую: панель перестаёт обновляться.
         */
        private static final long STUCK_JOB_MS = 60_000L;

        private static final long WATCHDOG_PERIOD_MS = 5_000L;

        /** Не больше стольких отмен за окно: повторяющийся сбой не должен давать цикл. */
        private static final int STUCK_CANCEL_LIMIT = 5;

        private static final long STUCK_CANCEL_WINDOW_MS = 10 * 60_000L;

        private static final Map<IViewPart, State> views = new WeakHashMap<>();

        /**
         * Задача → когда началась: пока задача в наборе, список считается неполным.
         * {@code done} у зависшей задачи не приходит, поэтому набор чистит сторож.
         */
        private static final Map<Job, Long> tracked = new ConcurrentHashMap<>();

        /** Только диагностика; не участвует в отменах и управлении индикатором. */
        private static final Map<Job, Long> diagnosticStarted = new ConcurrentHashMap<>();

        private static final java.util.concurrent.atomic.AtomicInteger stuckCancels =
            new java.util.concurrent.atomic.AtomicInteger();

        private static volatile long stuckWindowStart;

        private static volatile boolean watchdogInstalled;

        private static volatile boolean jobListenerInstalled;

        private static volatile String updateJobName;

        private static volatile String loadJobName;

        private static volatile String loadNodeJobName;

        private static volatile String zeroItemsText;

        private static final ThreadLocal<Boolean> PEEKING = new ThreadLocal<>();

        private UpdateWaitIndicator() {}

        static void install(IViewPart view)
        {
            if (view.getSite() == null)
                return;
            State existing;
            synchronized (views)
            {
                existing = views.get(view);
                if (existing == null)
                    views.put(view, new State());
            }
            if (existing != null)
            {
                // Ранний partOpened мог прийти до контролов. Вызов из конца
                // createPartControl подключает поле синхронно, без ожидания таймера.
                installCheckSelector(view, existing);
                return;
            }
            rememberJobNames(view.getClass().getClassLoader());
            wrapMarkerManager(view);
            installCheckCodeReset(view);
            installJobListener();
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            Tree tree = viewer != null ? viewer.getTree() : null;
            if (tree != null && !tree.isDisposed())
            {
                installCheckSelector(view, stateOf(view));
                tree.addDisposeListener(e ->
                {
                    State disposed;
                    synchronized (views)
                    {
                        disposed = views.remove(view);
                    }
                    if (disposed != null && disposed.spinner != null)
                        disposed.spinner.setActive(false);
                });
            }
            apply(view, statusLabel(view));
        }

        static void apply(IViewPart view, Label status)
        {
            if (status == null || status.isDisposed())
                return;
            State state;
            synchronized (views)
            {
                state = views.get(view);
            }
            if (state == null)
                return;
            applyRootCheckCode(view, state, false);
            boolean waiting = ComfortSettings.isReplaceListFiltersEnabled()
                && (state.waitingForIndex || !tracked.isEmpty());
            String original = status.getText();
            String base = stripSuffix(original);
            String stats = stripWaitSuffix(base);
            String wantedBase = null;
            if (!waiting)
            {
                String stock = stockStatusText(view);
                if (base.endsWith(WAIT_SUFFIX) || WAIT_TEXT.equals(base))
                    wantedBase = stock;
                else if (isRealStats(stats) && !isRealStats(stock) && !stock.isBlank())
                    wantedBase = stock;
            }
            if (wantedBase != null && !wantedBase.equals(base))
            {
                int scopeAt = original.indexOf(SCOPE_SEPARATOR);
                String extra = scopeAt >= 0 ? original.substring(scopeAt) : ""; //$NON-NLS-1$
                status.setText(wantedBase + extra);
            }
            applySpinner(status, state, waiting);
        }

        private static void applyAll()
        {
            applyAll(false);
        }

        private static void applyAll(boolean updateFinished)
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                List<IViewPart> snapshot;
                synchronized (views)
                {
                    snapshot = List.copyOf(views.keySet());
                }
                for (IViewPart view : snapshot)
                {
                    State state = stateOf(view);
                    if (updateFinished && state != null)
                        applyRootCheckCode(view, state, true);
                    if (updateFinished)
                    {
                        SelectionKeeper.afterUpdate(view);
                        GroupCreationDate.invalidate(view);
                    }
                    apply(view, statusLabel(view));
                }
            });
        }

        private static void applySpinner(Label status, State state, boolean waiting)
        {
            if (!waiting && state.spinner == null)
                return;
            if (state.spinner == null || state.spinner.isDisposed())
                state.spinner = WaitSpinner.attach(status, "Список проблем ещё обновляется"); //$NON-NLS-1$
            if (state.spinner != null)
                state.spinner.setActive(waiting);
        }

        private static Label statusLabel(IViewPart view)
        {
            Object statusObj = Global.getField(view, "statusLabel"); //$NON-NLS-1$
            return statusObj instanceof Label status && !status.isDisposed() ? status : null;
        }

        private static String stripSuffix(String text)
        {
            if (text == null)
                return ""; //$NON-NLS-1$
            int appended = text.indexOf(SCOPE_SEPARATOR);
            return appended >= 0 ? text.substring(0, appended) : text;
        }

        private static String stripWaitSuffix(String text)
        {
            if (text == null || text.isEmpty())
                return ""; //$NON-NLS-1$
            if (WAIT_TEXT.equals(text))
                return ""; //$NON-NLS-1$
            if (text.endsWith(WAIT_SUFFIX))
                return text.substring(0, text.length() - WAIT_SUFFIX.length());
            return text;
        }

        private static boolean isRealStats(String text)
        {
            if (text == null || text.isBlank())
                return false;
            if (WAIT_TEXT.equals(text) || text.endsWith(WAIT_SUFFIX))
                return false;
            String zero = zeroItemsText;
            return zero == null || !zero.equals(text);
        }

        private static String stockStatusText(IViewPart view)
        {
            Object info = Global.invoke(view, "getEstimatedMarkerInfo"); //$NON-NLS-1$
            try
            {
                Class<?> statsClass = view.getClass().getClassLoader().loadClass(MARKER_STATS);
                Object stats = Global.invoke(statsClass, "of", info); //$NON-NLS-1$
                Object text = stats != null ? Global.invoke(stats, "getStatusText") : null; //$NON-NLS-1$
                if (text instanceof String s && !s.isBlank())
                    return s;
            }
            catch (Exception ignored)
            {
            }
            String zero = zeroItemsText;
            return zero != null ? zero : ""; //$NON-NLS-1$
        }

        private static void rememberJobNames(ClassLoader loader)
        {
            if (updateJobName != null)
                return;
            try
            {
                Class<?> lazy = loader.loadClass(LAZY_MESSAGES);
                updateJobName = stringField(lazy, "LazyProblemView_UpdateJobName"); //$NON-NLS-1$
                loadJobName = stringField(lazy, "LazyTreeNodeContentProvider_LoadMarkersJobName"); //$NON-NLS-1$
                loadNodeJobName = stringField(lazy, "LazyTreeNodeContentProvider_LoadNodeMarkersJobName"); //$NON-NLS-1$
                Class<?> stats = loader.loadClass(STATS_MESSAGES);
                zeroItemsText = stringField(stats, "MarkerStats_0_items"); //$NON-NLS-1$
            }
            catch (Exception ignored)
            {
            }
        }

        private static String stringField(Class<?> type, String name)
        {
            try
            {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                Object value = field.get(null);
                return value instanceof String s ? s : null;
            }
            catch (Exception ignored)
            {
                return null;
            }
        }

        private static boolean isTrackedJob(Job job)
        {
            if (job == null)
                return false;
            String name = job.getName();
            if (name == null || name.isBlank())
                return false;
            return name.equals(updateJobName) || name.equals(loadJobName);
        }

        private static void installJobListener()
        {
            if (jobListenerInstalled)
                return;
            jobListenerInstalled = true;
            Job.getJobManager().addJobChangeListener(new JobChangeAdapter()
            {
                @Override
                public void aboutToRun(IJobChangeEvent event)
                {
                    Job job = event.getJob();
                    if (isDiagnosticJob(job))
                        diagnosticStarted.put(job, System.currentTimeMillis());
                    if (!isTrackedJob(job))
                        return;
                    tracked.put(job, System.currentTimeMillis());
                    applyAll();
                }

                @Override
                public void done(IJobChangeEvent event)
                {
                    Job job = event.getJob();
                    if (isDiagnosticJob(job))
                    {
                        Long started = diagnosticStarted.remove(job);
                        var result = event.getResult();
                        // Успешные задачи не пишем: их сотни за сессию, а нужен редкий отказ.
                        if (result != null && !result.isOK())
                        {
                            recordHealth("задача не успешна name=\"" + job.getName() //$NON-NLS-1$
                                + "\" elapsedMs=" + (started == null ? -1 : System.currentTimeMillis() - started) //$NON-NLS-1$
                                + " severity=" + result.getSeverity() //$NON-NLS-1$
                                + " message=" + oneLine(result.getMessage(), 160)); //$NON-NLS-1$
                            if (result.getException() != null)
                            {
                                logPendingLoads();
                            }
                        }
                    }
                    if (job == null || tracked.remove(job) == null)
                        return;
                    // update() ждёт окончания UI-обновления корня через CountDownLatch.
                    // Его done — точка, где пересозданный корень уже можно переотобрать.
                    applyAll(job.getName().equals(updateJobName));
                }
            });
            installWatchdog();
        }

        /** Задачи загрузки веток учитываются, чтобы не принять обычное ожидание за пустые ячейки. */
        private static boolean isDiagnosticJob(Job job)
        {
            if (isTrackedJob(job))
                return true;
            String template = loadNodeJobName;
            if (job == null || template == null)
                return false;
            int argument = template.indexOf("{0}"); //$NON-NLS-1$
            return argument >= 0 && job.getName().startsWith(template.substring(0, argument))
                && job.getName().endsWith(template.substring(argument + 3));
        }

        /** Только наблюдение: очередь читается под тем же монитором, что в EDT. */
        private static void logPendingLoads()
        {
            long now = System.currentTimeMillis();
            for (Map.Entry<Job, Long> entry : diagnosticStarted.entrySet())
                {} //$NON-NLS-1$
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                List<IViewPart> snapshot;
                synchronized (views)
                {
                    snapshot = List.copyOf(views.keySet());
                }
                for (IViewPart view : snapshot)
                {
                    TreeViewer viewer = view.getAdapter(TreeViewer.class);
                    if (viewer == null || viewer.getTree().isDisposed())
                        continue;
                    Tree tree = viewer.getTree();
                    TreeItem[] selected = tree.getSelection();
                    Object provider = Global.getField(view, "contentProvider"); //$NON-NLS-1$
                    Object pending = Global.getField(provider, "consumers"); //$NON-NLS-1$
                    if (!(pending instanceof Map<?, ?> consumers))
                        continue;
                    synchronized (consumers)
                    {
                        for (Map.Entry<?, ?> entry : consumers.entrySet())
                        {
                            Object children = Global.invoke(entry.getKey(), "getChildrenWithoutLoading"); //$NON-NLS-1$
                        }
                    }
                }
            });
        }

        /**
         * Сторож зависших задач обновления панели. Пишет всегда, без флага журнала: событие
         * редкое и нужно только при разборе зависаний.
         */
        private static void installWatchdog()
        {
            if (watchdogInstalled)
                return;
            watchdogInstalled = true;
            java.util.Timer timer = new java.util.Timer("Комфорт: сторож обновления панели проблем", true); //$NON-NLS-1$
            timer.schedule(new java.util.TimerTask()
            {
                @Override
                public void run()
                {
                    checkStuckJobs();
                }
            }, WATCHDOG_PERIOD_MS, WATCHDOG_PERIOD_MS);
        }

        private static void checkStuckJobs()
        {
            try
            {
                scheduleHealthProbe();
                boolean changed = false;
                long now = System.currentTimeMillis();
                diagnosticStarted.keySet().removeIf(job -> job.getState() == Job.NONE);
                for (Map.Entry<Job, Long> entry : tracked.entrySet())
                {
                    Job job = entry.getKey();
                    if (job.getState() == Job.NONE)
                    {
                        // done опоздал или потерялся: задача уже не держит список
                        tracked.remove(job);
                        changed = true;
                        continue;
                    }
                    long running = now - entry.getValue();
                    if (running < STUCK_JOB_MS)
                        continue;
                    boolean update = updateJobName != null && updateJobName.equals(job.getName());
                    String details = describeJob(job, running);
                    logPendingLoads();
                    tracked.remove(job);
                    changed = true;
                    if (!update)
                    {
                        // Загрузку детей отменять нельзя: update() ждёт именно её потребителя,
                        // а сама загрузка ещё может дочитать. Держать из-за неё индикатор незачем.
                        continue;
                    }
                    if (!reserveStuckCancel(now))
                    {
                        continue;
                    }
                    // Отмена — единственный способ разбудить update(): он ждёт CountDownLatch,
                    // который не придёт. После done DelayedMarkerUpdateListener по отложенному
                    // флагу сам закажет новую задачу, и раскрытая ветка перезагрузится.
                    job.cancel();
                    requestRefresh();
                }
                if (changed)
                    applyAll();
            }
            catch (Throwable t)
            {
            }
        }

        /**
         * Заказывает панели обновление после отмены: {@code update()} не дошёл до конца, и без
         * этого раскрытая ветка осталась бы пустой до следующего события маркеров.
         */
        private static void requestRefresh()
        {
            List<IViewPart> snapshot;
            synchronized (views)
            {
                snapshot = List.copyOf(views.keySet());
            }
            for (IViewPart view : snapshot)
            {
                if (view.getSite() == null)
                    continue;
                Object listener = Global.getField(view, "updateListener"); //$NON-NLS-1$
                if (!(listener instanceof DelayedMarkerUpdateListener delayed))
                    continue;
                try
                {
                    // Не reset: обновление переиспользует дерево и зовёт viewer.refresh(),
                    // а тот заново запрашивает детей у видимых узлов — включая раскрытую
                    // ветку, на загрузке которой упала штатная задача. Reset пересоздал бы
                    // корень, свернул дерево и оставил бы ветку незапрошенной до раскрытия.
                    delayed.scheduleUpdateJob(false);
                }
                catch (RuntimeException e)
                {
                }
            }
        }

        private static boolean reserveStuckCancel(long now)
        {
            synchronized (stuckCancels)
            {
                if (stuckWindowStart == 0 || now - stuckWindowStart > STUCK_CANCEL_WINDOW_MS)
                {
                    stuckWindowStart = now;
                    stuckCancels.set(0);
                }
                return stuckCancels.incrementAndGet() <= STUCK_CANCEL_LIMIT;
            }
        }

        /**
         * Пустые ячейки при уже подставленном маркере и очередь загрузки, которую никто не снимает.
         * Пишется редко, только в этой сессии: обычное обновление списка сюда не попадает.
         */
        private static void scheduleHealthProbe()
        {
            if (healthProbeQueued)
                return;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            healthProbeQueued = true;
            display.asyncExec(() ->
            {
                healthProbeQueued = false;
                try
                {
                    sampleTreeHealth();
                }
                catch (RuntimeException | LinkageError error)
                {
                    if (!healthProbeFailed)
                    {
                        healthProbeFailed = true;
                        recordHealth("снимок дерева не снят: " + error); //$NON-NLS-1$
                    }
                }
            });
        }

        private static void sampleTreeHealth()
        {
            List<IViewPart> snapshot;
            synchronized (views)
            {
                snapshot = List.copyOf(views.keySet());
            }
            boolean loadBusy = loadInProgress();
            long busyMs = longestDiagnosticMs();
            // Пока задача только началась, пустые строки — ещё не заполненный список, не поломка.
            if (busyMs >= 0 && busyMs < 15_000L)
            {
                consecutiveBroken = 0;
                return;
            }
            boolean broken = false;
            String signature = null;
            String detail = null;
            for (IViewPart view : snapshot)
            {
                if (!(view.getAdapter(TreeViewer.class) instanceof TreeViewer viewer))
                    continue;
                Tree tree = viewer.getTree();
                if (tree.isDisposed() || !tree.isVisible())
                    continue;
                int[] counts = new int[3];
                TreeItem[] sample = new TreeItem[1];
                int[] seen = new int[1];
                collectHealth(tree.getItems(), counts, sample, seen);
                int consumers = consumerCount(view);
                int leaves = counts[0];
                int empty = counts[1];
                boolean emptyCells = leaves >= 3 && empty * 4 >= leaves * 3;
                boolean consumersStuck = consumers > 0 && !loadBusy;
                if (!emptyCells && !consumersStuck)
                    continue;
                if (loadBusy && !emptyCells)
                    continue;
                broken = true;
                String kind = emptyCells ? "пустые ячейки" : "очередь загрузки не снята"; //$NON-NLS-1$ //$NON-NLS-2$
                signature = kind + " leaves=" + leaves + " empty=" + empty + " consumers=" + consumers; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                detail = signature + " groups=" + counts[2] //$NON-NLS-1$
                    + " status=" + oneLine(statusText(view), 120) //$NON-NLS-1$
                    + " " + sampleLeaf(sample[0]) //$NON-NLS-1$
                    + " " + consumerSummary(view); //$NON-NLS-1$
                break;
            }
            if (loadBusy && !broken)
            {
                consecutiveBroken = 0;
                return;
            }
            if (!broken)
            {
                consecutiveBroken = 0;
                if (activeBreak != null)
                {
                    recordHealth("снова нормально, было: " + activeBreak); //$NON-NLS-1$
                    activeBreak = null;
                    activeBreakRepeats = 0;
                }
                return;
            }
            consecutiveBroken++;
            // Один кадр пустых строк бывает, пока список ещё грузится. Два подряд — уже поломка.
            if (consecutiveBroken < 2)
                return;
            long now = System.currentTimeMillis();
            if (signature.equals(activeBreak))
            {
                activeBreakRepeats++;
                if (now - activeBreakLoggedAt < HEALTH_REPEAT_MS)
                    return;
                detail = detail + " repeats=" + activeBreakRepeats; //$NON-NLS-1$
                activeBreakRepeats = 0;
            }
            else
                activeBreakRepeats = 0;
            activeBreak = signature;
            activeBreakLoggedAt = now;
            recordHealth(detail);
        }

        private static void collectHealth(TreeItem[] items, int[] counts, TreeItem[] sample, int[] seen)
        {
            if (items == null)
                return;
            for (TreeItem item : items)
            {
                if (item.isDisposed() || seen[0] >= HEALTH_SAMPLE_CAP)
                    return;
                seen[0]++;
                Object data = item.getData();
                if (markerOf(data) != null)
                {
                    counts[0]++;
                    if (isBlank(item.getText(0)))
                    {
                        counts[1]++;
                        if (sample[0] == null)
                            sample[0] = item;
                    }
                }
                else if (data != null)
                    counts[2]++;
                if (item.getExpanded() && item.getItemCount() > 0)
                    collectHealth(item.getItems(), counts, sample, seen);
            }
        }

        private static boolean loadInProgress()
        {
            return longestDiagnosticMs() >= 0;
        }

        private static long longestDiagnosticMs()
        {
            long now = System.currentTimeMillis();
            long longest = -1;
            for (Map.Entry<Job, Long> entry : diagnosticStarted.entrySet())
            {
                if (entry.getKey().getState() == Job.NONE)
                    continue;
                longest = Math.max(longest, now - entry.getValue());
            }
            return longest;
        }

        private static int consumerCount(IViewPart view)
        {
            Object pending = Global.getField(Global.getField(view, "contentProvider"), "consumers"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!(pending instanceof Map<?, ?> consumers))
                return 0;
            synchronized (consumers)
            {
                return consumers.size();
            }
        }

        private static String consumerSummary(IViewPart view)
        {
            Object pending = Global.getField(Global.getField(view, "contentProvider"), "consumers"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!(pending instanceof Map<?, ?> consumers))
                return "nodes=-"; //$NON-NLS-1$
            StringBuilder text = new StringBuilder("nodes="); //$NON-NLS-1$
            int shown = 0;
            synchronized (consumers)
            {
                for (Object node : consumers.keySet())
                {
                    if (shown >= 3)
                        break;
                    if (shown > 0)
                        text.append(';');
                    text.append(oneLine(String.valueOf(Global.invoke(node, "getDescription")), 60)); //$NON-NLS-1$
                    shown++;
                }
                if (consumers.size() > shown)
                    text.append(";+").append(consumers.size() - shown); //$NON-NLS-1$
            }
            return text.toString();
        }

        private static String sampleLeaf(TreeItem item)
        {
            if (item == null || item.isDisposed())
                return "sample=-"; //$NON-NLS-1$
            Marker marker = markerOf(item.getData());
            String project = ""; //$NON-NLS-1$
            String check = ""; //$NON-NLS-1$
            String message = ""; //$NON-NLS-1$
            if (marker != null)
            {
                IProject markerProject = marker.getProject();
                project = markerProject != null ? markerProject.getName() : ""; //$NON-NLS-1$
                check = marker.getCheckId();
                message = marker.getMessage();
            }
            Tree tree = item.getParent();
            StringBuilder cells = new StringBuilder("cells="); //$NON-NLS-1$
            int columns = Math.max(1, tree.getColumnCount());
            for (int i = 0; i < columns && i < 6; i++)
            {
                if (i > 0)
                    cells.append(',');
                String text = item.getText(i);
                cells.append(isBlank(text) ? "0" : Integer.toString(text.length())); //$NON-NLS-1$
            }
            return "project=" + oneLine(project, 40) //$NON-NLS-1$
                + " check=" + oneLine(check, 40) //$NON-NLS-1$
                + " message=" + oneLine(message, 80) //$NON-NLS-1$
                + " " + cells; //$NON-NLS-1$
        }

        private static String statusText(IViewPart view)
        {
            Label status = statusLabel(view);
            return status == null ? "" : status.getText(); //$NON-NLS-1$
        }

        private static boolean isBlank(String text)
        {
            return text == null || text.isBlank();
        }

        private static String oneLine(String text, int limit)
        {
            if (text == null)
                return ""; //$NON-NLS-1$
            String flat = text.replace('\r', ' ').replace('\n', ' ');
            return flat.length() <= limit ? flat : flat.substring(0, limit);
        }

        /** Ошибка подписи ячейки. Один раз на вид ошибки: иначе каждая строка дерева даст свою. */
        static void noteLabelFailure(ViewerCell cell, boolean creationDate, boolean location, boolean description,
            Throwable error)
        {
            String kind = creationDate ? "created" : location ? "location" : description ? "description" : "other"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            String message = error == null ? "" : String.valueOf(error.getMessage()); //$NON-NLS-1$
            String key = (error == null ? "null" : error.getClass().getName()) + "|" + message + "|" + kind; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (labelFailures.size() > 40 || labelFailures.putIfAbsent(key, Boolean.TRUE) != null)
                return;
            String element = cell == null ? "" : String.valueOf(cell.getElement()); //$NON-NLS-1$
            recordHealth("подпись ячейки column=" + kind + " error=" + error //$NON-NLS-1$ //$NON-NLS-2$
                + " element=" + oneLine(element, 120)); //$NON-NLS-1$
        }

        private static void recordHealth(String text)
        {
        }

        private static String describeJob(Job job, long runningMs)
        {
            StringBuilder text = new StringBuilder(" name=\"").append(job.getName()).append('"') //$NON-NLS-1$
                .append(" class=").append(job.getClass().getName()) //$NON-NLS-1$
                .append(" id=").append(Integer.toHexString(System.identityHashCode(job))) //$NON-NLS-1$
                .append(" state=").append(job.getState()) //$NON-NLS-1$
                .append(" runningMs=").append(runningMs); //$NON-NLS-1$
            Thread thread = job.getThread();
            if (thread == null)
                return text.toString();
            text.append(" thread=").append(thread.getName()); //$NON-NLS-1$
            java.lang.management.ThreadInfo info = java.lang.management.ManagementFactory.getThreadMXBean()
                .getThreadInfo(thread.getId(), 24);
            if (info != null)
                for (StackTraceElement element : info.getStackTrace())
                    text.append("\n        at ").append(element); //$NON-NLS-1$
            return text.toString();
        }

        private static String compactJob(Job job)
        {
            return " id=" + Integer.toHexString(System.identityHashCode(job)) + " name=\"" //$NON-NLS-1$ //$NON-NLS-2$
                + job.getName() + "\" state=" + job.getState(); //$NON-NLS-1$
        }

        private static void wrapMarkerManager(IViewPart view)
        {
            Object manager = Global.getField(view, "markerManager"); //$NON-NLS-1$
            if (!(manager instanceof IMarkerManagerV2 origin))
                return;
            if (!(Proxy.isProxyClass(origin.getClass())
                && Proxy.getInvocationHandler(origin) instanceof ManagerTap))
            {
                IMarkerManagerV2 wrapped = (IMarkerManagerV2)Proxy.newProxyInstance(
                    IMarkerManagerV2.class.getClassLoader(),
                    new Class<?>[] { IMarkerManagerV2.class },
                    new ManagerTap(origin, view));
                boolean installed = Global.setFieldForce(view, "markerManager", wrapped); //$NON-NLS-1$
                if (!installed)
                    return;
            }
            // Менеджер и текущий читатель имеют независимый жизненный цикл:
            // уже обёрнутый менеджер не означает, что поле markerReader тоже обёрнуто.
            Object current = Global.getField(view, "markerReader"); //$NON-NLS-1$
            if (current instanceof IMarkerReader reader
                && !(Proxy.isProxyClass(reader.getClass())
                    && Proxy.getInvocationHandler(reader) instanceof ReaderTap))
            {
                IMarkerReader wrappedReader = (IMarkerReader)Proxy.newProxyInstance(
                    IMarkerReader.class.getClassLoader(),
                    new Class<?>[] { IMarkerReader.class },
                    new ReaderTap(reader, view));
                Global.setFieldForce(view, "markerReader", wrappedReader); //$NON-NLS-1$
            }
        }

        /** Штатное «Показывать все» снимает также отбор, установленный нашей командой. */
        private static void installCheckCodeReset(IViewPart view)
        {
            ICommandService commands = view.getSite().getService(ICommandService.class);
            IExecutionListener listener = new IExecutionListener()
            {
                @Override public void preExecute(String commandId, ExecutionEvent event)
                {
                    if (NATIVE_SCOPE_COMMAND_ID.equals(commandId)
                        && SCOPE_ALL.equals(event.getParameter("org.eclipse.ui.commands.radioStateParameter"))) //$NON-NLS-1$
                        clearCheckCodeForReset(view);
                }
                @Override public void postExecuteSuccess(String commandId, Object result) {}
                @Override public void postExecuteFailure(String commandId, ExecutionException error) {}
                @Override public void notHandled(String commandId, NotHandledException error) {}
            };
            if (commands != null)
                commands.addExecutionListener(listener);
            ClassLoader loader = view.getClass().getClassLoader();
            Object filters = problemFilters(loader);
            Object filterListener = null;
            State state = stateOf(view);
            if (state != null)
                state.checkCodeShowAll = Boolean.TRUE.equals(Global.invoke(filters, "isShowAll")); //$NON-NLS-1$
            try
            {
                Class<?> listenerType = loader.loadClass(CHANGE_LISTENER_CLASS);
                filterListener = Proxy.newProxyInstance(loader, new Class<?>[] { listenerType },
                    (proxy, method, args) ->
                    {
                        if ("accept".equals(method.getName())) //$NON-NLS-1$
                            Display.getDefault().asyncExec(() ->
                            {
                                State current = stateOf(view);
                                if (current == null)
                                    return;
                                boolean showAll = Boolean.TRUE.equals(Global.invoke(filters, "isShowAll")); //$NON-NLS-1$
                                boolean reset = showAll && !current.checkCodeShowAll;
                                current.checkCodeShowAll = showAll;
                                if (reset)
                                    clearCheckCodeForReset(view);
                            });
                        return defaultProxyResult(method, args, proxy);
                    });
                Global.invokeVoid(filters, "addChangeListener", filterListener); //$NON-NLS-1$
            }
            catch (ClassNotFoundException e)
            {
            }
            Object installedFilterListener = filterListener;
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            if (viewer != null)
                viewer.getTree().addDisposeListener(event ->
                {
                    if (commands != null)
                        commands.removeExecutionListener(listener);
                    if (installedFilterListener != null)
                        Global.invokeVoid(filters, "removeChangeListener", installedFilterListener); //$NON-NLS-1$
                });
        }

        private static void clearCheckCodeForReset(IViewPart view)
        {
            State state = stateOf(view);
            if (state != null && state.checkId != null)
                setCheckCode(view, null);
        }

        private static final class State
        {
            volatile boolean retryingEmpty;

            volatile boolean retriedEmpty;

            boolean retryingInactiveModel;

            volatile boolean waitingForIndex;

            /** Когда проверки области стали не idle; 0 — ожидания нет. */
            volatile long waitingSince;

            volatile Set<Object> lastGoodObjectIds = Set.of();

            volatile Set<String> lastGoodProjects = Set.of();

            volatile Set<Object> liveModulePaths = Set.of();

            volatile Set<Object> liveNumericIds = Set.of();

            WaitSpinner spinner;

            volatile String checkId;
            volatile CheckUid checkUid;
            volatile Map<IProject, String> checkCodes = Map.of();

            CCombo checkSelector;

            Canvas clearCheckCode;
            org.eclipse.swt.graphics.Color checkTextColor;
            org.eclipse.swt.graphics.Color checkMessageColor;

            List<CheckChoice> checkChoices = List.of();

            Object checkCodeRoot;

            MarkerFilter checkCodeRootSource;

            String checkCodeRootApplied;

            boolean checkCodeShowAll;
        }

        private record CheckChoice(CheckUid uid, String label) {}

        /** Отбор по проверке всегда виден рядом со штатным поиском и имеет свой сброс. */
        private static void installCheckSelector(IViewPart view, State state)
        {
            if (state == null || state.checkSelector != null && !state.checkSelector.isDisposed())
                return;
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            if (viewer == null || viewer.getTree().isDisposed())
                return;
            SearchBox search = findProblemSearchBox(viewer.getTree().getParent());
            if (search == null || !(search.getParent().getLayout() instanceof GridLayout layout))
                return;
            FilterInputBox.attachHistory(search, FilterInputBox.Scope.PROBLEMS);
            ProblemSearch.configureField(search);

            Composite header = search.getParent();
            Label status = statusLabel(view);
            if (status == null || status.getParent() != header)
                return;
            // Итоги, поиск и выбор проверки — одна строка; сброс внутри поля.
            layout.numColumns = 4;
            layout.makeColumnsEqualWidth = false;
            if (status.getLayoutData() instanceof GridData data)
            {
                data.horizontalSpan = 1;
                data.grabExcessHorizontalSpace = true;
                data.widthHint = 450;
            }
            if (search.getLayoutData() instanceof GridData data)
            {
                data.horizontalSpan = 1;
                data.grabExcessHorizontalSpace = false;
                data.widthHint = 200;
                data.minimumWidth = 100;
            }
            Label label = new Label(header, SWT.NONE);
            label.setText("Проверка:"); //$NON-NLS-1$
            CCombo selector = new CCombo(header, SWT.BORDER | SWT.FLAT | SWT.READ_ONLY);
            // SearchBox использует курсив для приглашения «Поиск…».
            // Шрифт значений и списка берём у строки панели, а не у приглашения.
            selector.setFont(header.getFont());
            selector.setBackground(search.getBackground());
            // Цвет SearchBox при пустом поиске — цвет приглашения, не значения.
            selector.setForeground(header.getForeground());
            // Берём обычный цвет текста, а не серый цвет приглашения SearchBox.
            if (Global.getField(search, "textColor") instanceof org.eclipse.swt.graphics.Color color) //$NON-NLS-1$
                selector.setForeground(color);
            state.checkTextColor = selector.getForeground();
            state.checkMessageColor = Global.getField(search, "messageColor") instanceof org.eclipse.swt.graphics.Color color //$NON-NLS-1$
                ? color : state.checkTextColor;
            GridData selectorData = new GridData(SWT.FILL, SWT.FILL, false, false);
            selectorData.widthHint = 240;
            selector.setLayoutData(selectorData);
            selector.setToolTipText(TooltipText.wrap(selector,
                "Отбор по проверке. «Все проверки» снимает этот отбор." + Global.pluginSignForTooltip())); //$NON-NLS-1$
            Canvas clear = new Canvas(selector, SWT.DOUBLE_BUFFERED);
            clear.setBackground(search.getBackground());
            clear.addPaintListener(event ->
            {
                paintSearchButton(clear, search, event.gc,
                    state.checkUid != null ? "clearButtonImage" : "disabledClearButtonImage"); //$NON-NLS-1$ //$NON-NLS-2$
            });
            clear.setToolTipText(TooltipText.wrap(clear,
                "Снять отбор по проверке" + Global.pluginSignForTooltip())); //$NON-NLS-1$
            state.checkSelector = selector;
            state.clearCheckCode = clear;
            installCheckSelectorInteraction(view, state, search);
            selector.addListener(SWT.Selection, event ->
            {
                int selected = selector.getSelectionIndex();
                CheckUid uid = selected > 0 && selected <= state.checkChoices.size()
                    ? state.checkChoices.get(selected - 1).uid() : null;
                setCheckCodeFromSelector(view, uid);
            });
            clear.addListener(SWT.MouseUp, event ->
            {
                if (event.button == 1)
                {
                    setCheckCodeFromSelector(view, null);
                }
            });
            selector.add("Все проверки"); //$NON-NLS-1$
            updateCheckSelectorValue(state);
            header.requestLayout();
        }

        /** Поля text/arrow/list/popup и порядок Resize подтверждены в исходнике SWT CCombo. */
        private static void installCheckSelectorInteraction(IViewPart view, State state, SearchBox search)
        {
            CCombo selector = state.checkSelector;
            // Нативный Button стрелки CCombo имеет собственную палитру Windows.
            // Его поведение остаётся, а видимая кнопка рисует тот же ресурс, что SearchBox.
            Canvas arrowFace = new Canvas(selector, SWT.DOUBLE_BUFFERED);
            arrowFace.setBackground(search.getBackground());
            arrowFace.setToolTipText(TooltipText.wrap(arrowFace,
                "Выбрать проверку" + Global.pluginSignForTooltip())); //$NON-NLS-1$
            arrowFace.addPaintListener(event ->
            {
                if (Boolean.TRUE.equals(arrowFace.getData("hot")) || selector.isFocusControl()) //$NON-NLS-1$
                {
                    Object painter = Global.getField(search, "borderPainter"); //$NON-NLS-1$
                    if (Global.invoke(painter, "getBorderColor") instanceof org.eclipse.swt.graphics.Color color) //$NON-NLS-1$
                    {
                        event.gc.setBackground(color);
                        var area = arrowFace.getClientArea();
                        event.gc.fillRectangle(0, 1, area.width, Math.max(0, area.height - 1));
                    }
                }
                paintSearchButton(arrowFace, search, event.gc, "downArrowImage"); //$NON-NLS-1$
            });
            arrowFace.addListener(SWT.MouseEnter, event ->
            {
                arrowFace.setData("hot", Boolean.TRUE); //$NON-NLS-1$
                arrowFace.redraw();
            });
            arrowFace.addListener(SWT.MouseExit, event ->
            {
                arrowFace.setData("hot", null); //$NON-NLS-1$
                arrowFace.redraw();
            });
            selector.addListener(SWT.FocusIn, event -> arrowFace.redraw());
            selector.addListener(SWT.FocusOut, event -> arrowFace.redraw());
            arrowFace.addListener(SWT.MouseUp, event ->
            {
                if (event.button != 1)
                    return;
                boolean opening = !selector.getListVisible();
                if (opening)
                    refreshCheckChoices(view, state);
                selector.setFocus();
                selector.setListVisible(opening);
            });
            Runnable positionClear = () ->
            {
                if (selector.isDisposed())
                    return;
                Object text = Global.getField(selector, "text"); //$NON-NLS-1$
                Object arrow = Global.getField(selector, "arrow"); //$NON-NLS-1$
                if (text instanceof Control field && arrow instanceof Control button)
                {
                    int height = selector.getClientArea().height;
                    Object size = Global.getField(search, "buttonSize"); //$NON-NLS-1$
                    int buttonWidth = size instanceof Integer width ? width : button.getBounds().width;
                    int arrowX = Math.max(0, selector.getClientArea().width - buttonWidth);
                    button.setBounds(arrowX, 0, buttonWidth, height);
                    arrowFace.setBounds(button.getBounds());
                    arrowFace.moveAbove(null);
                    int x = Math.max(0, arrowX - buttonWidth);
                    field.setBounds(0, 0, x, height);
                    state.clearCheckCode.setBounds(x, 0, buttonWidth, height);
                    state.clearCheckCode.moveAbove(null);
                }
            };
            // Штатный Resize CCombo уже разложил text/arrow; оставляем место крестика.
            selector.addListener(SWT.Resize, event -> positionClear.run());
            positionClear.run();
            org.eclipse.swt.widgets.Listener hover = event ->
            {
                if (event.widget != Global.getField(selector, "list") //$NON-NLS-1$
                    || !(event.widget instanceof org.eclipse.swt.widgets.List list))
                    return;
                var area = list.getClientArea();
                int index = event.x >= 0 && event.x < area.width && event.y >= 0 && event.y < area.height
                    ? list.getTopIndex() + event.y / list.getItemHeight() : -1;
                if (index >= 0 && index < list.getItemCount())
                    list.setSelection(index);
                // setSelection не посылает Selection: наведение не меняет отбор.
            };
            org.eclipse.swt.widgets.Listener commit = event ->
            {
                if (event.widget != Global.getField(selector, "list") //$NON-NLS-1$
                    || !(event.widget instanceof org.eclipse.swt.widgets.List list)
                    || !(event.type == SWT.MouseUp && event.button == 1
                        || event.type == SWT.KeyDown && event.character == SWT.CR))
                    return;
                int index = list.getSelectionIndex();
                CheckUid uid = index > 0 && index <= state.checkChoices.size()
                    ? state.checkChoices.get(index - 1).uid() : null;
                // После подсветки наведением Windows не посылает Selection при
                // клике в ту же строку. Подтверждаем её до штатного закрытия popup.
                if (index >= 0 && !java.util.Objects.equals(uid, state.checkUid))
                {
                    org.eclipse.swt.widgets.Event selection = new org.eclipse.swt.widgets.Event();
                    selection.time = event.time;
                    selection.stateMask = event.stateMask;
                    list.notifyListeners(SWT.Selection, selection);
                }
            };
            org.eclipse.swt.widgets.Listener closed = event ->
            {
                if (event.widget != Global.getField(selector, "popup")) //$NON-NLS-1$
                    return;
                updateCheckSelectorValue(state);
            };
            org.eclipse.swt.widgets.Listener opening = event ->
            {
                if (selector.getListVisible())
                    return;
                boolean arrow = event.type == SWT.Selection
                    && event.widget == Global.getField(selector, "arrow"); //$NON-NLS-1$
                boolean text = event.widget == Global.getField(selector, "text") //$NON-NLS-1$
                    && (event.type == SWT.MouseDown && event.button == 1
                        || event.type == SWT.KeyDown && (event.stateMask & SWT.ALT) != 0
                            && (event.keyCode == SWT.ARROW_UP || event.keyCode == SWT.ARROW_DOWN));
                if (arrow || text)
                    refreshCheckChoices(view, state);
            };
            Display display = selector.getDisplay();
            display.addFilter(SWT.MouseMove, hover);
            display.addFilter(SWT.MouseUp, commit);
            display.addFilter(SWT.KeyDown, commit);
            display.addFilter(SWT.Hide, closed);
            // До dropDown(): список и его размеры готовы к первому кадру popup.
            display.addFilter(SWT.Selection, opening);
            display.addFilter(SWT.MouseDown, opening);
            display.addFilter(SWT.KeyDown, opening);
            selector.addDisposeListener(event ->
            {
                display.removeFilter(SWT.MouseMove, hover);
                display.removeFilter(SWT.MouseUp, commit);
                display.removeFilter(SWT.KeyDown, commit);
                display.removeFilter(SWT.Hide, closed);
                display.removeFilter(SWT.Selection, opening);
                display.removeFilter(SWT.MouseDown, opening);
                display.removeFilter(SWT.KeyDown, opening);
            });
        }

        /** Ресурсы принадлежат SearchBox: повторно используем их, не создаём и не освобождаем. */
        private static void paintSearchButton(Canvas button, SearchBox search,
            org.eclipse.swt.graphics.GC gc, String imageField)
        {
            if (Global.getField(search, imageField) instanceof org.eclipse.swt.graphics.Image image
                && !image.isDisposed())
            {
                var area = button.getClientArea();
                var bounds = image.getBounds();
                gc.drawImage(image, (area.width - bounds.width) / 2, (area.height - bounds.height) / 2);
            }
        }

        private static SearchBox findProblemSearchBox(Composite parent)
        {
            for (Control child : parent.getChildren())
            {
                if (child instanceof SearchBox search)
                    return search;
                if (child instanceof Composite nested)
                {
                    SearchBox found = findProblemSearchBox(nested);
                    if (found != null)
                        return found;
                }
            }
            return null;
        }

        /** Считаем только перед раскрытием и без нашего отбора по выбранной проверке. */
        private static void refreshCheckChoices(IViewPart view, State state)
        {
            if (state.checkSelector == null || state.checkSelector.isDisposed())
                return;
            ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
            List<CheckChoice> choices = new java.util.ArrayList<>();
            try
            {
                if (checks == null)
                    throw new IllegalStateException("Служба проверок недоступна"); //$NON-NLS-1$
                Object result = Global.invoke(view, "getMarkerFilter"); //$NON-NLS-1$
                Object readerValue = Global.getField(view, "markerReader"); //$NON-NLS-1$
                if (!(result instanceof MarkerFilter filter) || !(readerValue instanceof IMarkerReader reader))
                    throw new IllegalStateException("Панель проблем ещё не готова"); //$NON-NLS-1$
                if (Proxy.isProxyClass(reader.getClass())
                    && Proxy.getInvocationHandler(reader) instanceof ReaderTap tap)
                    reader = tap.origin;
                restoreModulePaths(view, filter);
                var descriptions = checks.getChecksWithDescriptions();
                Map<CheckUid, Long> counts = new LinkedHashMap<>();
                Set<Object> projects = filter.getValues(MarkerIndex.PROJECT);
                for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects())
                {
                    if (!project.isOpen() || !projects.isEmpty() && !projects.contains(project))
                        continue;
                    MarkerFilter projectFilter = forCheckCountProject(filter, project);
                    int groupLimit = Math.max(1, descriptions.size() + 1);
                    var groups = reader.getGroupInfos(MarkerIndex.CHECK_ID, groupLimit, projectFilter);
                    while (groups.size() == groupLimit)
                    {
                        groupLimit = Math.multiplyExact(groupLimit, 2);
                        groups = reader.getGroupInfos(MarkerIndex.CHECK_ID, groupLimit, projectFilter);
                    }
                    for (var group : groups)
                    {
                        String code = group.getRepresentative().getCheckId();
                        CheckUid uid = code != null ? checks.getUidForShortUid(code, project) : null;
                        var internal = ValidationChecksFilterHook.getInternalBslCheck(code);
                        if (uid == null && internal != null)
                            uid = internal.getId();
                        if (uid != null && group.getSize() > 0)
                            counts.merge(uid, (long)group.getSize(), Long::sum);
                    }
                }
                counts.forEach((uid, count) ->
                {
                    var description = descriptions.get(uid);
                    var internal = ValidationChecksFilterHook.getInternalBslCheck(uid.getCheckId());
                    String title = description != null ? description.getTitle()
                        : internal != null ? internal.getTitle() : uid.getCheckId();
                    choices.add(new CheckChoice(uid, title + " [" + uid.getCheckId() + "] — " + count)); //$NON-NLS-1$ //$NON-NLS-2$
                });
            }
            catch (RuntimeException error)
            {
                ToastNotification.show("Отбор по проверке", "Не удалось посчитать проблемы: " + error.getMessage(), 8_000); //$NON-NLS-1$ //$NON-NLS-2$
            }
            choices.sort(java.util.Comparator.comparing(CheckChoice::label, String.CASE_INSENSITIVE_ORDER));
            boolean changed = !state.checkChoices.equals(choices) || state.checkSelector.getItemCount() == 0;
            if (changed)
            {
                state.checkChoices = List.copyOf(choices);
                state.checkSelector.removeAll();
                state.checkSelector.add("Все проверки"); //$NON-NLS-1$
                for (CheckChoice choice : choices)
                    state.checkSelector.add(choice.label());
            }
            updateCheckSelectorValue(state);
        }

        private static MarkerFilter forCheckCountProject(MarkerFilter source, IProject project)
        {
            MarkerFilter filter = MarkerFilter.createProjectFilter(project).setSearchPattern(source.getSearchPattern());
            for (MarkerIndex index : source.getIndexes())
            {
                if (index != MarkerIndex.PROJECT)
                    for (Object value : source.getValues(index))
                        filter.addValue(index, value);
                source.getConditions(index).getValues().forEach((value, dependent) ->
                {
                    if (index != MarkerIndex.PROJECT || project.equals(value))
                        dependent.indexes().forEach(dependentIndex ->
                        {
                            for (Object dependentValue : dependent.getValues(dependentIndex))
                                filter.addCondition(index, value, dependentIndex, dependentValue);
                        });
                });
            }
            return filter;
        }

        /** Обновление закрытого поля не запускает подсчёт и не добавляет нулевые строки в список. */
        private static void updateCheckSelectorValue(State state)
        {
            if (state.checkSelector == null || state.checkSelector.isDisposed())
                return;
            int selected = state.checkUid == null ? 0 : -1;
            for (int i = 0; i < state.checkChoices.size(); i++)
            {
                CheckChoice choice = state.checkChoices.get(i);
                if (choice.uid().equals(state.checkUid))
                    selected = i + 1;
            }
            if (selected >= 0)
                state.checkSelector.select(selected);
            else
            {
                state.checkSelector.deselectAll();
                ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
                var description = checks != null ? checks.getChecksWithDescriptions().get(state.checkUid) : null;
                var internal = ValidationChecksFilterHook.getInternalBslCheck(state.checkUid.getCheckId());
                String title = description != null ? description.getTitle()
                    : internal != null ? internal.getTitle() : state.checkUid.getCheckId();
                state.checkSelector.setText(title + " [" + state.checkUid.getCheckId() + "]"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            // Меняем только закрытое поле: строки выпадающего списка остаются обычного цвета.
            if (Global.getField(state.checkSelector, "text") instanceof Control field) //$NON-NLS-1$
                field.setForeground(state.checkUid == null ? state.checkMessageColor : state.checkTextColor);
            state.clearCheckCode.setEnabled(state.checkId != null);
            // Canvas не меняет нарисованное изображение при setEnabled(): обновляем явно.
            state.clearCheckCode.redraw();
        }

        private static void setCheckCodeFromSelector(IViewPart view, CheckUid code)
        {
            try
            {
                setCheckCode(view, code);
            }
            catch (RuntimeException error)
            {
                ToastNotification.show("Отбор по проверке", error.getMessage(), 8_000); //$NON-NLS-1$
            }
        }

        /**
         * LazyTreeNode получает свой читатель напрямую из V8UiValidationPlugin,
         * в обход markerReader панели. Его отбор берётся из RootNode.treeFilter.
         * Поле и unload() подтверждены в LazyProblemView$RootNode / LazyTreeNode.
         */
        private static void applyRootCheckCode(IViewPart view, State state, boolean force)
        {
            TreeViewer viewer = view.getAdapter(TreeViewer.class);
            Object root = viewer != null ? viewer.getInput() : null;
            if (viewer == null || viewer.getTree().isDisposed() || root == null
                || Global.getField(root, "this$0") != view) //$NON-NLS-1$
                return;
            if (root != state.checkCodeRoot)
            {
                Object source = Global.getField(root, "treeFilter"); //$NON-NLS-1$
                if (!(source instanceof MarkerFilter filter))
                    return;
                state.checkCodeRoot = root;
                state.checkCodeRootSource = filter;
                state.checkCodeRootApplied = null;
            }
            String checkId = state.checkId;
            if (java.util.Objects.equals(checkId, state.checkCodeRootApplied)
                && (!force || checkId == null))
                return;
            MarkerFilter wanted = checkId != null ? applyCheckCode(state.checkCodeRootSource, state.checkCodes)
                : state.checkCodeRootSource;
            boolean installed = Global.setFieldForce(root, "treeFilter", wanted); //$NON-NLS-1$
            if (!installed)
                return;
            // Сохраняем исходный фильтр отдельно: смена A → B и снятие отбора
            // не пересекаются с кодом, ранее установленным в этом же корне.
            state.checkCodeRootApplied = checkId;
            SelectionKeeper.reloadRoot(view, () ->
            {
                boolean unloaded = Global.invokeVoid(root, "unload"); //$NON-NLS-1$
                if (unloaded)
                {
                    // Штатный LazyTreeNodeContentProvider сбрасывает виртуальные строки
                    // через setHasChildren(false), затем заново запрашивает их число.
                    // refresh() сохраняет старые TreeItem и их уже загруженные узлы.
                    viewer.setHasChildren(root, false);
                    boolean hasChildren = Boolean.TRUE.equals(Global.invoke(root, "hasChildren")); //$NON-NLS-1$
                    viewer.setHasChildren(root, hasChildren);
                }
            });
        }

        static void setCheckCode(IViewPart view, CheckUid uid)
        {
            String checkId = uid != null ? uid.toString() : null;
            State state = stateOf(view);
            if (state == null)
                throw new IllegalStateException("Панель проблем ещё не готова"); //$NON-NLS-1$
            installCheckSelector(view, state);
            if (checkId != null && (state.checkSelector == null || state.checkSelector.isDisposed()))
                throw new IllegalStateException("Поле отбора по проверке недоступно"); //$NON-NLS-1$
            // Снятие отбора не должно зависеть от подключения читателя:
            // обёртка читает checkId при каждом запросе, null снимает ограничение сразу.
            if (checkId == null)
            {
                state.checkId = null;
                state.checkUid = null;
                state.checkCodes = Map.of();
            }
            else
                wrapMarkerManager(view);
            Object reader = Global.getField(view, "markerReader"); //$NON-NLS-1$
            if (checkId != null && (reader == null || !Proxy.isProxyClass(reader.getClass())
                || !(Proxy.getInvocationHandler(reader) instanceof ReaderTap)))
                throw new IllegalStateException("Отбор панели проблем не подключён"); //$NON-NLS-1$
            Object updateListener = Global.getField(view, "updateListener"); //$NON-NLS-1$
            if (checkId != null && !(updateListener instanceof DelayedMarkerUpdateListener))
                throw new IllegalStateException("Не удалось обновить панель проблем"); //$NON-NLS-1$
            Map<IProject, String> checkCodes = new LinkedHashMap<>();
            if (uid != null)
            {
                if (ValidationChecksFilterHook.isInternalBslCheckUid(uid))
                {
                    // Внутренний код одинаков во всех проектах; короткого UID в репозитории EDT нет.
                    for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects())
                        checkCodes.put(project, uid.getCheckId());
                }
                else
                {
                    ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
                    if (checks == null)
                        throw new IllegalStateException("Служба проверок недоступна"); //$NON-NLS-1$
                    checks.getShortUid(uid).forEach((project, code) ->
                        checkCodes.put(project.getWorkspaceProject(), code));
                }
            }
            boolean mappingChanged = !state.checkCodes.equals(checkCodes);
            state.checkCodes = Map.copyOf(checkCodes);
            state.checkUid = uid;
            state.checkId = checkId;
            applyRootCheckCode(view, state, mappingChanged);
            updateCheckSelectorValue(state);
            if (updateListener instanceof DelayedMarkerUpdateListener listener)
                listener.scheduleUpdateJob(true);
        }

        /** Тот же фильтр используется для итогов и всех уровней дерева. */
        private static void applyCheckCode(IViewPart view, Object[] args)
        {
            State state = stateOf(view);
            String checkId = state != null ? state.checkId : null;
            if (checkId == null || args == null)
                return;
            for (int index = 0; index < args.length; index++)
            {
                if (args[index] instanceof MarkerFilter filter)
                    args[index] = applyCheckCode(filter, state.checkCodes);
                else if (args[index] instanceof MarkerFilter[] filters)
                {
                    MarkerFilter[] narrowed = filters.clone();
                    for (int position = 0; position < narrowed.length; position++)
                        narrowed[position] = applyCheckCode(narrowed[position], state.checkCodes);
                    args[index] = narrowed;
                }
            }
        }

        private static MarkerFilter applyCheckCode(MarkerFilter filter, Map<IProject, String> projectCodes)
        {
            if (filter == null)
                return null;
            Set<Object> codes = filter.getValues(MarkerIndex.CHECK_ID);
            Set<Object> projects = filter.getValues(MarkerIndex.PROJECT);
            // Фильтры EDT живут в узлах и отложенных запросах дерева. Нельзя добавлять
            // в них код на месте: прежний код останется после смены/снятия нашего отбора.
            MarkerFilter narrowed = new MarkerFilter().setSearchPattern(filter.getSearchPattern());
            for (MarkerIndex index : filter.getIndexes())
            {
                if (index != MarkerIndex.CHECK_ID)
                    for (Object value : filter.getValues(index))
                        narrowed.addValue(index, value);
                MarkerFilter.Conditions conditions = filter.getConditions(index);
                conditions.getValues().forEach((value, dependent) ->
                {
                    if (index != MarkerIndex.CHECK_ID)
                        dependent.indexes().forEach(dependentIndex ->
                        {
                            for (Object dependentValue : dependent.getValues(dependentIndex))
                                narrowed.addCondition(index, value, dependentIndex, dependentValue);
                        });
                });
            }
            // ShortUid — локальный код проекта, а не идентификатор проверки.
            // Условие связывает каждый код с его проектом: совпавший SUxx другого
            // проекта не подмешивает чужую проверку. API и пары подтверждены в QueryBuilder.
            boolean matched = false;
            for (Map.Entry<IProject, String> entry : projectCodes.entrySet())
            {
                IProject project = entry.getKey();
                String code = entry.getValue();
                if ((!codes.isEmpty() && !codes.contains(code))
                    || (!projects.isEmpty() && !projects.contains(project)))
                    continue;
                var dependent = filter.getConditions(MarkerIndex.CHECK_ID).getValues().get(code);
                if (dependent != null && !dependent.getValues(MarkerIndex.PROJECT).isEmpty()
                    && !dependent.getValues(MarkerIndex.PROJECT).contains(project))
                    continue;
                narrowed.addCondition(MarkerIndex.CHECK_ID, code, MarkerIndex.PROJECT, project);
                matched = true;
            }
            return matched ? narrowed : MarkerFilter.createAlwaysFalseFilter();
        }

        static void setWaitingForIndex(IViewPart view, boolean waiting)
        {
            State state = stateOf(view);
            if (state == null)
                return;
            if (state.waitingForIndex == waiting)
            {
                if (waiting)
                    applyAll();
                return;
            }
            state.waitingForIndex = waiting;
            state.waitingSince = waiting ? System.currentTimeMillis() : 0;
            applyAll();
        }

        static void rememberLiveModuleIds(IViewPart view, Set<Object> numbers, Set<Object> paths)
        {
            State state = stateOf(view);
            if (state == null)
                return;
            state.liveNumericIds = numbers == null ? Set.of() : Set.copyOf(numbers);
            state.liveModulePaths = paths == null ? Set.of() : Set.copyOf(paths);
        }

        private static State stateOf(IViewPart view)
        {
            synchronized (views)
            {
                return views.get(view);
            }
        }

        private static MarkerFilter unwrapFilter(Object arg)
        {
            if (arg instanceof MarkerFilter filter)
                return filter;
            if (arg instanceof MarkerFilter[] filters)
                return filters.length > 0 ? filters[0] : null;
            return null;
        }

        private static boolean hasResourcePath(Set<Object> ids)
        {
            if (ids == null)
                return false;
            for (Object id : ids)
            {
                if (id instanceof String)
                    return true;
            }
            return false;
        }

        private static Set<Object> numericIds(Set<Object> ids)
        {
            LinkedHashSet<Object> numbers = new LinkedHashSet<>();
            if (ids == null)
                return numbers;
            for (Object id : ids)
            {
                if (id instanceof Long || id instanceof Integer)
                    numbers.add(id);
            }
            return numbers;
        }

        private static Set<String> projectNames(Set<Object> values)
        {
            LinkedHashSet<String> names = new LinkedHashSet<>();
            if (values == null)
                return names;
            for (Object value : values)
            {
                if (value instanceof IProject project)
                    names.add(project.getName());
                else if (value != null)
                    names.add(String.valueOf(value));
            }
            return names;
        }

        private static boolean argsContainMarkerFilter(Object[] args)
        {
            if (args == null)
                return false;
            for (Object arg : args)
            {
                if (arg instanceof MarkerFilter || arg instanceof MarkerFilter[])
                    return true;
            }
            return false;
        }

        /**
         * Журнал 08.09.2026: полный отбор {@code OBJECT_ID=id + путь Module.bsl} даёт
         * маркеры, усечённый {@code OBJECT_ID=id} — ноль. {@code updateViewer} уже
         * держит тот же экземпляр фильтра: добавляем недостающие пути в него до
         * запроса индекса. Нужно и для {@code markers}/{@code getGroupInfos}: иначе
         * шапка считает 1, а дерево пустое.
         */
        private static void restoreModulePaths(IViewPart view, Object[] args)
        {
            if (args == null)
                return;
            for (Object arg : args)
            {
                if (arg instanceof MarkerFilter[] filters)
                {
                    for (MarkerFilter filter : filters)
                        restoreModulePaths(view, filter);
                }
                else
                    restoreModulePaths(view, unwrapFilter(arg));
            }
        }

        private static void restoreModulePaths(IViewPart view, MarkerFilter filter)
        {
            if (!ComfortSettings.isReplaceListFiltersEnabled() || filter == null)
                return;
            if (String.valueOf(filter).equals(ResultChangeGate.alwaysFalseDescription()))
                return;
            State state = stateOf(view);
            if (state == null)
                return;
            Set<Object> current = filter.getValues(MarkerIndex.OBJECT_ID);
            if (current == null || current.isEmpty() || hasResourcePath(current))
                return;
            Set<Object> last = state.lastGoodObjectIds;
            Set<Object> live = state.liveModulePaths;
            if (live == null)
                live = Set.of();
            if (!hasResourcePath(last) && !hasResourcePath(live))
                return;
            Set<Object> currentIds = numericIds(current);
            Set<Object> lastIds = numericIds(last);
            Set<Object> liveIds = state.liveNumericIds;
            if (liveIds == null)
                liveIds = Set.of();
            boolean sameLast = !currentIds.isEmpty() && !lastIds.isEmpty() && lastIds.containsAll(currentIds);
            boolean sameLive = hasResourcePath(live);
            if (sameLive && !liveIds.isEmpty())
            {
                sameLive = false;
                for (Object id : currentIds)
                {
                    if (liveIds.contains(id))
                    {
                        sameLive = true;
                        break;
                    }
                }
            }
            if (!sameLast && !sameLive)
                return;
            Set<Object> source = sameLast && hasResourcePath(last) ? last : live;
            Set<String> lastProjects = state.lastGoodProjects;
            Set<String> currentProjects = projectNames(filter.getValues(MarkerIndex.PROJECT));
            if (sameLast && !lastProjects.isEmpty() && !currentProjects.isEmpty())
            {
                boolean sameProject = false;
                for (String name : currentProjects)
                {
                    if (lastProjects.contains(name))
                    {
                        sameProject = true;
                        break;
                    }
                }
                if (!sameProject)
                    return;
            }
            for (Object id : source)
            {
                if (!current.contains(id))
                    filter.addValue(MarkerIndex.OBJECT_ID, id);
            }
        }

        private static void rememberGoodFilter(IViewPart view, Object filterArg, boolean empty)
        {
            if (Boolean.TRUE.equals(PEEKING.get()))
                return;
            if (empty)
                return;
            State state = stateOf(view);
            MarkerFilter filter = unwrapFilter(filterArg);
            if (state == null || filter == null)
                return;
            Set<Object> ids = filter.getValues(MarkerIndex.OBJECT_ID);
            if (!hasResourcePath(ids))
                return;
            state.lastGoodObjectIds = Set.copyOf(ids);
            state.lastGoodProjects = Set.copyOf(projectNames(filter.getValues(MarkerIndex.PROJECT)));
        }

        /**
         * {@code getMarkerInfo} вернул 0 за нули миллисекунд — Job сейчас запишет
         * «0 элементов» как готовый итог. По журналу это часто отбор, который ещё
         * не снялся; клик в модуле тогда заново вызывает {@code selectionChanged} и
         * список появляется. Делаем то же без клика, один раз.
         */
        private static void onEmptyMarkerInfo(IViewPart view, Object filterArg, boolean empty)
        {
            if (Boolean.TRUE.equals(PEEKING.get()))
                return;
            State state = stateOf(view);
            if (state == null)
                return;
            if (!empty)
            {
                if (state.retryingEmpty || state.retriedEmpty)
                {
                    state.retryingEmpty = false;
                    state.retriedEmpty = false;
                    applyAll();
                }
                return;
            }
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            MarkerFilter filter = unwrapFilter(filterArg);
            boolean alwaysFalse = filter != null
                && String.valueOf(filter).equals(ResultChangeGate.alwaysFalseDescription());
            if (!alwaysFalse)
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
                return;
            }
            if (state.retriedEmpty)
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
                applyAll();
                return;
            }
            state.retryingEmpty = true;
            state.retriedEmpty = true;
            applyAll();
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
                return;
            }
            display.asyncExec(() -> retryWhenModelsActive(view, state, display, 0));
        }

        private static final int MODEL_WAIT_MAX_ATTEMPTS = 60;

        private static final int MODEL_WAIT_STEP_MS = 1000;

        private static boolean deferModelUpdate(Object part, IllegalStateException error)
        {
            String prefix = "External property manager associated with model '"; //$NON-NLS-1$
            String suffix = "' is not active"; //$NON-NLS-1$
            String message = error.getMessage();
            StackTraceElement[] frames = error.getStackTrace();
            boolean inactive = message != null && message.startsWith(prefix) && message.endsWith(suffix)
                && message.length() > prefix.length() + suffix.length() && frames.length > 0
                && "com._1c.g5.v8.dt.internal.md.ExternalPropertyManagerRegistry".equals(frames[0].getClassName()) //$NON-NLS-1$
                && "getExternalPropertyManager".equals(frames[0].getMethodName()); //$NON-NLS-1$
            if (!inactive || !(part instanceof IViewPart view))
                return false;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return false;
            String modelId = message.substring(prefix.length(), message.length() - suffix.length());
            display.asyncExec(() ->
            {
                State state = stateOf(view);
                if (state != null && !state.retryingInactiveModel)
                {
                    state.retryingInactiveModel = true;
                    retryModelUpdate(view, state, display, modelId, 0);
                }
            });
            return true;
        }

        private static void retryModelUpdate(IViewPart view, State state, Display display, String modelId, int attempt)
        {
            if (stateOf(view) != state || view.getSite() == null)
                return;
            boolean ready = isExternalPropertyManagerActive(modelId);
            if (!ready && attempt < MODEL_WAIT_MAX_ATTEMPTS)
            {
                display.timerExec(MODEL_WAIT_STEP_MS, () -> retryModelUpdate(view, state, display, modelId, attempt + 1));
                return;
            }
            state.retryingInactiveModel = false;
            if (!ready)
                return;
            Object listener = Global.getField(view, "updateListener"); //$NON-NLS-1$
            if (listener instanceof DelayedMarkerUpdateListener delayed)
                delayed.scheduleUpdateJob(true);
        }

        private static boolean isExternalPropertyManagerActive(String modelId)
        {
            IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
            IExternalPropertyManagerRegistry registry = Global.getOsgiService(IExternalPropertyManagerRegistry.class);
            if (models == null || registry == null)
                return false;
            try
            {
                var project = models.getDtProject(modelId);
                var model = project != null ? models.getModel(project) : null;
                return model != null && !model.isDisposed() && registry.getExternalPropertyManager(model) != null;
            }
            catch (IllegalStateException e)
            {
                return false;
            }
        }

        /**
         * Повтор на старте EDT: пока модель проекта не активна, штатное обновление панели
         * («Обновление ошибок конфигурации») падает на {@code ExternalPropertyManagerRegistry}
         * («External property manager … is not active»). Ждём активации моделей, не дольше
         * {@link #MODEL_WAIT_MAX_ATTEMPTS} шагов.
         */
        private static void retryWhenModelsActive(IViewPart view, State state, Display display, int attempt)
        {
            if (display.isDisposed() || view.getSite() == null)
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
                return;
            }
            String inactive = firstInactiveModelProject();
            if (inactive != null && attempt < MODEL_WAIT_MAX_ATTEMPTS)
            {
                display.timerExec(MODEL_WAIT_STEP_MS, () -> retryWhenModelsActive(view, state, display, attempt + 1));
                return;
            }
            retryFromEditor(view, state);
        }

        /** Имя первого проекта, чья модель ещё не активна; {@code null} — все активны. */
        private static String firstInactiveModelProject()
        {
            try
            {
                IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
                IExternalPropertyManagerRegistry registry =
                    Global.getOsgiService(IExternalPropertyManagerRegistry.class);
                if (models == null || registry == null)
                    return null;
                for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects())
                {
                    if (!project.isOpen() || !(project.hasNature("com._1c.g5.v8.dt.core.V8ConfigurationNature") //$NON-NLS-1$
                        || project.hasNature("com._1c.g5.v8.dt.core.V8ExtensionNature") //$NON-NLS-1$
                        || project.hasNature("com._1c.g5.v8.dt.core.V8ExternalObjectsNature"))) //$NON-NLS-1$
                        continue;
                    var model = models.getModel(project);
                    if (model == null)
                        return project.getName();
                    try
                    {
                        registry.getExternalPropertyManager(model);
                    }
                    catch (IllegalStateException e)
                    {
                        return project.getName();
                    }
                }
            }
            catch (RuntimeException | CoreException e)
            {
                // проба не удалась — считаем модели готовыми, повтор идёт как раньше
            }
            return null;
        }

        private static void retryFromEditor(IViewPart view, State state)
        {
            if (view.getSite() == null)
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
                return;
            }
            try
            {
                IEditorPart editor = view.getSite().getPage().getActiveEditor();
                if (editor != null)
                {
                    ISelection selection = null;
                    if (editor.getSite() != null && editor.getSite().getSelectionProvider() != null)
                        selection = editor.getSite().getSelectionProvider().getSelection();
                    Global.invoke(view, "selectionChanged", editor, selection); //$NON-NLS-1$
                }
                Object listener = Global.getField(view, "updateListener"); //$NON-NLS-1$
                if (listener == null)
                {
                    state.retryingEmpty = false;
                    state.retriedEmpty = false;
                    return;
                }
                Global.invoke(listener, "scheduleUpdateJob", Boolean.TRUE); //$NON-NLS-1$
            }
            catch (RuntimeException ignored)
            {
                state.retryingEmpty = false;
                state.retriedEmpty = false;
            }
        }

        private static final class ManagerTap implements InvocationHandler
        {
            private final IMarkerManagerV2 origin;

            private final IViewPart view;

            ManagerTap(IMarkerManagerV2 origin, IViewPart view)
            {
                this.origin = origin;
                this.view = view;
            }

            @Override
            public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args)
                throws Throwable
            {
                if (method.getDeclaringClass() == Object.class)
                    return method.invoke(origin, args);
                try
                {
                    Object result = method.invoke(origin, args == null ? new Object[0] : args);
                    if (result instanceof IMarkerReader reader
                        && !(Proxy.isProxyClass(reader.getClass())
                            && Proxy.getInvocationHandler(reader) instanceof ReaderTap))
                    {
                        return Proxy.newProxyInstance(IMarkerReader.class.getClassLoader(),
                            new Class<?>[] { IMarkerReader.class }, new ReaderTap(reader, view));
                    }
                    return result;
                }
                catch (InvocationTargetException e)
                {
                    Throwable cause = e.getCause();
                    if (cause instanceof RuntimeException runtime)
                        throw runtime;
                    if (cause instanceof Error error)
                        throw error;
                    throw e;
                }
            }
        }

        private static final class ReaderTap implements InvocationHandler
        {
            private final IMarkerReader origin;

            private final IViewPart view;

            ReaderTap(IMarkerReader origin, IViewPart view)
            {
                this.origin = origin;
                this.view = view;
            }

            @Override
            public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args)
                throws Throwable
            {
                if (method.getDeclaringClass() == Object.class)
                    return method.invoke(origin, args);
                try
                {
                    if (argsContainMarkerFilter(args))
                    {
                        restoreModulePaths(view, args);
                        applyCheckCode(view, args);
                    }
                    Object result = method.invoke(origin, args == null ? new Object[0] : args);
                    if ("getMarkerInfo".equals(method.getName()) && result instanceof IMarkerInfo info) //$NON-NLS-1$
                    {
                        Object filterArg = args != null && args.length > 0 ? args[0] : null;
                        boolean empty = info.getTotalCount() == 0;
                        rememberGoodFilter(view, filterArg, empty);
                        onEmptyMarkerInfo(view, filterArg, empty);
                    }
                    return result;
                }
                catch (InvocationTargetException e)
                {
                    Throwable cause = e.getCause();
                    if (cause instanceof RuntimeException runtime)
                        throw runtime;
                    if (cause instanceof Error error)
                        throw error;
                    throw e;
                }
            }
        }
    }

    private static Marker markerOf(Object element)
    {
        if (element instanceof Marker marker)
            return marker;
        Object marker = Global.invoke(element, "getMarker"); //$NON-NLS-1$
        return marker instanceof Marker m ? m : null;
    }

    /** Переход из результатов поиска ссылок на проверку. */
    static void openSuppressionSettings(IProject project, String targetFqn, String containmentFqn, CheckUid uid)
    {
        SuppressionNotification.openDialog(project, targetFqn, containmentFqn, uid);
    }

    /** Уведомление о модельных подавлениях, которые не видны сразу в тексте модуля. */
    private static final class SuppressionNotification implements IExecutionListener
    {
        private List<Marker> pending = List.of();

        static void install(IWorkbench workbench)
        {
            ICommandService commands = workbench.getService(ICommandService.class);
            if (commands != null)
                commands.addExecutionListener(new SuppressionNotification());
        }

        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            if (!SUPPRESS_ISSUE_COMMAND_ID.equals(commandId))
                return;
            pending = List.of();
            IWorkbenchPart part = HandlerUtil.getActivePart(event);
            java.util.stream.Stream<?> selected = ProblemViewMarkers.selectedMarkers(part);
            if (selected != null)
                pending = selected.filter(Marker.class::isInstance).map(Marker.class::cast)
                    .filter(com._1c.g5.v8.dt.validation.marker.BmObjectMarker.class::isInstance)
                    .toList();
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            if (!SUPPRESS_ISSUE_COMMAND_ID.equals(commandId))
                return;
            List<Marker> markers = pending;
            pending = List.of();
            if (markers.isEmpty())
                return;
            ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
            if (checks == null)
                return;
            for (Marker marker : markers)
            {
                try
                {
                    IProject project = marker.getProject();
                    CheckUid uid = project != null
                        ? checks.getUidForShortUid(marker.getCheckId(), project) : null;
                    if (uid == null)
                        continue;
                    String targetFqn = marker.provideObject((java.util.function.Function<EObject, String>)
                        object -> object instanceof IBmObject bm && bm.bmGetTopObject() != null
                            ? bm.bmGetTopObject().bmGetFqn() : null);
                    String containmentFqn = marker.provideObject((java.util.function.Function<EObject, String>)
                        object -> object instanceof IBmObject bm ? containmentFqn(bm) : null);
                    if (targetFqn != null)
                        notifyWhenApplied(marker, project, targetFqn, containmentFqn, uid, 0);
                }
                catch (RuntimeException e)
                {
                }
            }
        }

        private static void notifyWhenApplied(Marker marker, IProject project, String targetFqn,
            String containmentFqn, CheckUid uid, int attempt)
        {
            Display.getDefault().timerExec(attempt == 0 ? 0 : 100, () ->
            {
                Boolean applied = Boolean.FALSE;
                try
                {
                    ISuppressSettingsManager suppressions = Global.getOsgiService(ISuppressSettingsManager.class);
                    if (suppressions != null)
                        applied = marker.provideObject((java.util.function.Function<EObject, Boolean>) object ->
                            suppressions.isSuppressed(object, uid.getCheckId(), uid.getContributorId()));
                }
                catch (RuntimeException e)
                {
                }
                if (Boolean.TRUE.equals(applied))
                    show(marker.getMessage(), project, targetFqn, containmentFqn, uid);
                else if (attempt < 20)
                    notifyWhenApplied(marker, project, targetFqn, containmentFqn, uid, attempt + 1);
            });
        }

        private static String containmentFqn(IBmObject object)
        {
            try
            {
                Bundle bundle = Platform.getBundle("com.e1c.g5.v8.dt.check.suppress"); //$NON-NLS-1$
                Class<?> util = bundle.loadClass("com.e1c.g5.v8.dt.check.suppress.util.SuppressUtil"); //$NON-NLS-1$
                return (String)util.getMethod("getContainmentFqnByTarget", IBmObject.class) //$NON-NLS-1$
                    .invoke(null, object);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                return null;
            }
        }

        private static void show(String problem, IProject project, String targetFqn,
            String containmentFqn, CheckUid uid)
        {
            String objectName = MdTypeMapping.bmFqnToRuFullName(targetFqn);
            String message = "Подавлена проверка: " + problem + "\nОбъект: " //$NON-NLS-1$ //$NON-NLS-2$
                + (objectName != null ? objectName : targetFqn);
            ToastNotification.show("Подавление проверки", message, 5_000, //$NON-NLS-1$
                () -> openDialog(project, targetFqn, containmentFqn, uid),
                "Открыть подавление"); //$NON-NLS-1$
        }

        private static void openDialog(IProject project, String targetFqn, String containmentFqn,
            CheckUid uid)
        {
            try
            {
                IV8ProjectManager projects = Global.getOsgiService(IV8ProjectManager.class);
                IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
                ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
                IV8Project v8Project = projects != null ? projects.getProject(project) : null;
                if (v8Project == null || models == null || checks == null)
                    throw new IllegalStateException("Службы EDT недоступны"); //$NON-NLS-1$
                EObject target = "Configuration".equals(targetFqn) //$NON-NLS-1$
                    && v8Project instanceof com._1c.g5.v8.dt.core.platform.IConfigurationProject configurationProject
                        ? configurationProject.getConfiguration()
                        : GoToDefinition.resolveEObjectByQualifiedName(targetFqn, v8Project);
                if (!(target instanceof MdObject))
                    throw new IllegalStateException("Объект настройки не найден: " + targetFqn); //$NON-NLS-1$
                EStructuralFeature feature = target.eClass().getEAllStructuralFeatures().stream()
                    .filter(MdUtil::isSuppressSettingsFeature).findFirst().orElse(null);
                if (feature == null)
                    throw new IllegalStateException("Свойство подавлений не найдено: " + targetFqn); //$NON-NLS-1$
                IWorkbenchPage editorPage = activateOpenEditor(project, targetFqn);
                Bundle ui = Platform.getBundle("com.e1c.g5.v8.dt.check.suppress.ui"); //$NON-NLS-1$
                Bundle mdUi = Platform.getBundle("com._1c.g5.v8.dt.md.ui"); //$NON-NLS-1$
                if (ui == null || mdUi == null)
                    throw new IllegalStateException("Бандл диалога подавлений недоступен"); //$NON-NLS-1$
                Object model = Global.newInstance(ui.loadClass(
                    "com.e1c.g5.v8.dt.check.suppress.ui.internal.aef.models.BmSuppressionSettingsLinkModel"), //$NON-NLS-1$
                    target, feature, v8Project, models, checks);
                if (model == null)
                    throw new IllegalStateException("Модель диалога подавлений не создана"); //$NON-NLS-1$
                Object component = Global.newInstance(ui.loadClass(
                    "com.e1c.g5.v8.dt.check.suppress.ui.internal.aef.components.SuppressionSettingsDialogComponent"), //$NON-NLS-1$
                    model);
                Object engine = createEngine(mdUi);
                if (component == null || engine == null)
                    throw new IllegalStateException("Компонент диалога подавлений не создан"); //$NON-NLS-1$
                installEngineDisposal(mdUi, component, engine, () ->
                {
                    if (editorPage != null)
                        ConfigSearchResultsHook.PropertyFieldFocus.scheduleExact(editorPage, target, feature);
                });
                Object scene = Global.invoke(engine, "showDialog", component, model); //$NON-NLS-1$
                if (scene == null)
                {
                    Global.invokeVoid(engine, "dispose"); //$NON-NLS-1$
                    throw new IllegalStateException("EDT не создала сцену диалога"); //$NON-NLS-1$
                }
                selectSuppression(component, model, uid, containmentFqn, 0);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                ToastNotification.show("Подавление проверки", //$NON-NLS-1$
                    "Не удалось открыть настройку подавления: " + e.getMessage(), 8_000); //$NON-NLS-1$
            }
        }

        /** Показывает свойство только через уже открытый редактор объекта того же проекта. */
        private static IWorkbenchPage activateOpenEditor(IProject project, String targetFqn)
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return null;
            for (IWorkbenchPage page : window.getPages())
            {
                for (IEditorReference ref : page.getEditorReferences())
                {
                    IEditorPart editor = ref.getEditor(false);
                    if (!(editor instanceof DtGranularEditor<?>)
                        || !project.equals(Global.getActiveProject(editor, false)))
                        continue;
                    IFile editorFile = editor.getEditorInput().getAdapter(IFile.class);
                    String editorRef = editorFile != null
                        ? GoToDefinition.fullNameFromFile(editorFile) : null;
                    if (editorRef == null)
                        editorRef = GetRef.getRefFromEditor(editor);
                    String editorFqn = editorRef != null
                        ? MdTypeMapping.anyFullNameToBmFqn(editorRef) : null;
                    if (editorFqn == null || !targetFqn.equalsIgnoreCase(editorFqn))
                        continue;
                    try
                    {
                        page.activate(editor);
                        page.showView(IPageLayout.ID_PROP_SHEET);
                        return page;
                    }
                    catch (PartInitException | RuntimeException e)
                    {
                        return null;
                    }
                }
            }
            return null;
        }

        private static void installEngineDisposal(Bundle bundle, Object component, Object engine,
            Runnable afterClose)
            throws ReflectiveOperationException
        {
            Class<?> listenerClass = bundle.loadClass("com._1c.g5.aef2.events.IEventChannelListener"); //$NON-NLS-1$
            InvocationHandler handler = (proxy, method, args) ->
            {
                if ("eventReceived".equals(method.getName()) && args != null && args.length == 1) //$NON-NLS-1$
                {
                    String eventName = args[0].getClass().getSimpleName();
                    if ("CommitEvent".equals(eventName) || "DiscardEvent".equals(eventName)) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        Global.invokeVoid(engine, "dispose"); //$NON-NLS-1$
                        Display.getDefault().asyncExec(afterClose);
                    }
                }
                return null;
            };
            Object listener = Proxy.newProxyInstance(listenerClass.getClassLoader(),
                new Class<?>[] { listenerClass }, handler);
            Global.invokeVoid(component, "addListener", listener); //$NON-NLS-1$
        }

        private static Object createEngine(Bundle bundle) throws ReflectiveOperationException
        {
            Object engine = Global.invoke(bundle.loadClass("com._1c.g5.aef2.engines.EngineFactory"), //$NON-NLS-1$
                "createEngine", "Comfort.SuppressionDialog"); //$NON-NLS-1$ //$NON-NLS-2$
            if (engine == null)
                return null;
            registerRenderer(bundle, engine, "com._1c.g5.v8.dt.md.ui.aef.swt.MdSwtRenderer", //$NON-NLS-1$
                "com._1c.g5.aef2.swt.renderers.SwtRenderingParameters"); //$NON-NLS-1$
            registerRenderer(bundle, engine, "com._1c.g5.v8.dt.ui.aef.swt.SwtMdDialogRenderer", //$NON-NLS-1$
                "com._1c.g5.aef2.swt.renderers.SwtDialogRenderingParameters"); //$NON-NLS-1$
            registerRenderer(bundle, engine, "com._1c.g5.v8.dt.md.ui.aef.lwt.MdLwtRenderer", //$NON-NLS-1$
                "com._1c.g5.aef2.lwt.LwtRenderingParameters"); //$NON-NLS-1$
            registerRenderer(bundle, engine, "com._1c.g5.v8.dt.ui.aef.lwt.LwtMdDialogRenderer", //$NON-NLS-1$
                "com._1c.g5.aef2.lwt.LwtDialogRenderingParameters"); //$NON-NLS-1$
            Object heavy = Global.invoke(bundle.loadClass("com._1c.g5.aef2.utils.Aef2Utils"), //$NON-NLS-1$
                "areHeavyControlsPreferred"); //$NON-NLS-1$
            Class<?> dialogRenderer = bundle.loadClass(Boolean.TRUE.equals(heavy)
                ? "com._1c.g5.v8.dt.ui.aef.swt.SwtMdDialogRenderer" //$NON-NLS-1$
                : "com._1c.g5.v8.dt.ui.aef.lwt.LwtMdDialogRenderer"); //$NON-NLS-1$
            Global.invoke(engine, "setDialogRenderer", dialogRenderer); //$NON-NLS-1$
            return engine;
        }

        private static void registerRenderer(Bundle bundle, Object engine, String renderer,
            String parameters) throws ReflectiveOperationException
        {
            Global.invoke(engine, "registerRenderer", bundle.loadClass(renderer), //$NON-NLS-1$
                bundle.loadClass(parameters));
        }

        private static void selectSuppression(Object component, Object model, CheckUid uid,
            String containmentFqn, int attempt)
        {
            Display.getDefault().timerExec(attempt == 0 ? 0 : 100, () ->
            {
                Object tree = Global.getField(component, "treeComponent"); //$NON-NLS-1$
                Object provider = Global.invoke(model, "getSuppressionsProvider"); //$NON-NLS-1$
                String fqn = containmentFqn != null ? containmentFqn
                    : (String)Global.invoke(model, "getSuppressTopObjectFqn"); //$NON-NLS-1$
                Object entry = suppressionEntry(provider, fqn, uid);
                SuppressionSelection selection = new SuppressionSelection(false, false);
                if (tree != null && entry != null)
                {
                    Global.invokeVoid(model, "setSelection", entry); //$NON-NLS-1$
                    Global.invokeVoid(tree, "setSelection", List.of(entry)); //$NON-NLS-1$
                    selection = selectNativeSuppression(tree, entry);
                }
                if ((!selection.selected() || !selection.focused()) && attempt < 30)
                    selectSuppression(component, model, uid, containmentFqn, attempt + 1);
                else if (!selection.selected())
                    ToastNotification.show("Подавление проверки", //$NON-NLS-1$
                        "Диалог открыт, но строку проверки не удалось выделить", 8_000); //$NON-NLS-1$
            });
        }

        /** Выделяем отображаемую модель и проверяем реальное выделение SWT, а не постановку события AEF в очередь. */
        private record SuppressionSelection(boolean selected, boolean focused) {}

        private static SuppressionSelection selectNativeSuppression(Object tree, Object entry)
        {
            Object mapper = Global.invoke(tree, "getMapper"); //$NON-NLS-1$
            Object viewModel = Global.invoke(mapper, "mapModelToView", entry); //$NON-NLS-1$
            if (viewModel == null)
            {
                return new SuppressionSelection(false, false);
            }
            Object treeViewModel = Global.invoke(tree, "getControlViewModel"); //$NON-NLS-1$
            Object scene = Global.invoke(tree, "getScene"); //$NON-NLS-1$
            Object dialogRenderer = Global.invoke(scene, "getRenderer"); //$NON-NLS-1$
            // SwtDialogRenderer и LwtDialogRenderer делегируют нативные элементы contentRenderer.
            Object renderer = Global.getField(dialogRenderer, "contentRenderer"); //$NON-NLS-1$
            Object views = Global.getField(renderer, "viewModelToView"); //$NON-NLS-1$
            Object view = views instanceof Map<?, ?> map ? map.get(treeViewModel) : null;
            Object nativeControl = Global.invoke(view, "getNativeControl"); //$NON-NLS-1$
            Object swtControl = nativeControl instanceof Control ? nativeControl
                : Global.invoke(nativeControl, "getSwtControl"); //$NON-NLS-1$
            TreeViewer viewer = swtControl instanceof Composite composite ? suppressionTreeViewer(composite) : null;
            if (viewer != null && !viewer.getTree().isDisposed())
            {
                viewer.expandToLevel(viewModel, 0);
                viewer.setSelection(new org.eclipse.jface.viewers.StructuredSelection(viewModel), true);
                viewer.getTree().showSelection();
                boolean focused = viewer.getTree().setFocus();
                boolean selected = viewer.getStructuredSelection().getFirstElement() == viewModel;
                return new SuppressionSelection(selected, focused);
            }
            return new SuppressionSelection(false, false);
        }

        /** Ищем viewer только внутри нативного контрола компонента дерева этого диалога. */
        private static TreeViewer suppressionTreeViewer(Composite composite)
        {
            if (composite.isDisposed())
                return null;
            if (composite.getData("com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView.treeViewer") instanceof TreeViewer viewer) //$NON-NLS-1$
                return viewer;
            for (Control child : composite.getChildren())
                if (child instanceof Composite nested)
                {
                    TreeViewer viewer = suppressionTreeViewer(nested);
                    if (viewer != null)
                        return viewer;
                }
            return null;
        }

        private static Object suppressionEntry(Object provider, String fqn, CheckUid uid)
        {
            if (provider == null || fqn == null)
                return null;
            try
            {
                java.lang.reflect.Method method = provider.getClass().getMethod("getSuppressions", String.class); //$NON-NLS-1$
                method.setAccessible(true);
                Object entries = method.invoke(provider, fqn);
                return entries instanceof Map<?, ?> map ? map.get(uid) : null;
            }
            catch (ReflectiveOperationException e)
            {
                return null;
            }
        }

        @Override public void postExecuteFailure(String commandId, ExecutionException exception) { pending = List.of(); }
        @Override public void notHandled(String commandId, NotHandledException exception) { pending = List.of(); }
    }

    /** Имя класса объекта для журнала. */
    private static String className(Object value)
    {
        return value == null ? "нет" : value.getClass().getName(); //$NON-NLS-1$
    }

    private static final class Debug
    {
        static final String TAG = "ProblemView"; //$NON-NLS-1$

        private Debug() {}

        static void log(String msg)
        {
            if (Global.isLogEnabled())
                Global.log(TAG, msg);
        }
    }
}
