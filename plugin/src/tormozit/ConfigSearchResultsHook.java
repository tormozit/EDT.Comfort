package tormozit;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.osgi.framework.Bundle;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.ltk.core.refactoring.NullChange;
import org.eclipse.ltk.core.refactoring.TextEditBasedChange;
import org.eclipse.text.edits.MultiTextEdit;
import org.eclipse.text.edits.TextEdit;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.StyledString.Styler;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.search.ui.IQueryListener;
import org.eclipse.search.ui.ISearchQuery;
import org.eclipse.search.ui.ISearchResult;
import org.eclipse.search.ui.ISearchResultPage;
import org.eclipse.search.ui.ISearchResultViewPart;
import org.eclipse.search.ui.NewSearchUI;
import org.eclipse.swt.graphics.TextStyle;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.common.Functions;
import com._1c.g5.v8.dt.common.localization.LocalizationManager;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchema;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaCalculatedField;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaDataSetLink;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaParameter;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaTemplateDescription;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaTotalField;
import com._1c.g5.v8.dt.dcs.model.schema.DataSet;
import com._1c.g5.v8.dt.dcs.model.schema.DataSetField;
import com._1c.g5.v8.dt.dcs.model.schema.NestedDataCompositionSchema;
import com._1c.g5.v8.dt.dcs.model.settings.SettingsVariant;
import com._1c.g5.v8.dt.form.model.AbstractFormAttribute;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormCommand;
import com._1c.g5.v8.dt.form.model.FormField;
import com._1c.g5.v8.dt.form.model.FormItem;
import com._1c.g5.v8.dt.form.model.FormParameter;
import com._1c.g5.v8.dt.mcore.Help;
import com._1c.g5.v8.dt.mcore.HelpPage;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.TypeDescription;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.moxel.Cell;
import com._1c.g5.v8.dt.moxel.Row;
import com._1c.g5.v8.dt.moxel.SpreadsheetDocument;
import com._1c.g5.v8.dt.dcs.ui.DataCompositionSchemaEditor;
import com._1c.g5.v8.dt.dcs.ui.EditorPage;
import com._1c.g5.v8.dt.dcs.ui.settings.Settings;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorEmbeddedEditorPage;
import com._1c.g5.v8.dt.md.ui.editor.base.EditorPageDescriptor;
import com._1c.g5.v8.dt.md.ui.editor.base.IEditorPagesRegistry;
import com._1c.g5.v8.dt.metadata.mdclass.BasicFeature;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.ExchangePlan;
import com._1c.g5.v8.dt.metadata.mdclass.ExchangePlanContentItem;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.Subsystem;
import com._1c.g5.v8.dt.ui.editor.DtEditorSelectionProcessingPolicy;
import com._1c.g5.v8.dt.ui.editor.input.DtEditorInputFactory;
import com._1c.g5.v8.dt.ui.editor.input.IDtEditorInput;
import com._1c.g5.v8.dt.ui.util.OpenHelper;
import com._1c.g5.v8.dt.search.core.BmObjectMatch;
import com._1c.g5.v8.dt.search.core.refs.BmReferenceMatch;
import com._1c.g5.v8.dt.search.core.refs.BslReferenceMatch;
import com._1c.g5.v8.dt.search.core.ISearchResultCollector;
import com._1c.g5.v8.dt.search.core.Match;
import com._1c.g5.v8.dt.search.core.text.TextSearchFileMatch;
import com._1c.g5.v8.dt.search.core.text.TextSearchModelMatch;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.ScrollBar;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.texteditor.ITextEditor;

/**
 * Доработка панели глобального поиска по метаданным (см. также {@link FileSearchResultsHook} для поиска по файлам).
 *
 * <p>Issue #79 (п.4): при выборе в панели глобального поиска ({@code org.eclipse.search.ui.views.SearchView},
 * страница {@code com._1c.g5.v8.dt.internal.search.ui.page.ConfigurationSearchViewPage}) узла-группы
 * (объект с несколькими дочерними модулями/подобъектами) в правой таблице должны отображаться
 * вхождения ВСЕХ потомков, а не только собственные вхождения выбранного узла.
 *
 * <p>Штатная логика: {@code TreeSearchViewPageLayout} вешает на левый {@code TreeViewer}
 * {@code addPostSelectionChangedListener}, который на каждое изменение выбора вызывает
 * {@code TreeSearchViewTablePartModel.changeSource(selection.toArray())}; внутри для каждого
 * выбранного {@code MatchTreeItem} берётся только {@code item.getTableItems()} — собственные
 * вхождения узла, без рекурсии по {@code item.getChildren()}.
 *
 * <p>Хук добавляет свой {@code addPostSelectionChangedListener} на тот же {@code TreeViewer}
 * (регистрируется позже штатного — срабатывает после него) и при обнаружении среди выбранных
 * элементов узла с непустыми потомками — перекрывает результат: рекурсивно собирает вхождения
 * всех потомков и повторно вызывает {@code changeSource(...)} с полным списком. Одновременно
 * строится карта «вхождение → путь» (конкатенация подписей узлов от корня), используемая
 * колонкой «Путь», добавляемой в правую таблицу.
 *
 * <p>Все внутренние 1С-классы ({@code ConfigurationSearchViewPage}, {@code TreeSearchViewPageLayout},
 * {@code MatchTreeItem}, {@code TreeSearchViewTablePartModel}) — из закрытого пакета
 * {@code com._1c.g5.v8.dt.internal.search.ui.*}, поэтому весь доступ — только через
 * {@link Global#getField}/{@link Global#invoke} (см. журнал: Параметры → Комфорт → «Вести журнал»).
 * 
 * <p>Включение: Параметры → Комфорт → «Улучшать списки» ({@link ComfortSettings#PREF_REPLACE_LIST_FILTERS}).
 */
public final class ConfigSearchResultsHook implements IStartup
{
    private static final String SEARCH_VIEW_ID = "org.eclipse.search.ui.views.SearchView"; //$NON-NLS-1$
    private static final String PAGE_CLASS_MARKER = "ConfigurationSearchViewPage"; //$NON-NLS-1$
    private static final String SETTINGS_SECTION = "ConfigSearchResults"; //$NON-NLS-1$
    /** Второстепенные данные (положение разделителя, порядок/ширина колонок таблицы вхождений) — в
     * {@link IDialogSettings}, сохраняются при закрытии/пересоздании панели, а не живьём. */
    private static final String KEY_SASH_LEFT = "sashLeft"; //$NON-NLS-1$
    private static final String KEY_SASH_RIGHT = "sashRight"; //$NON-NLS-1$
    private static final String KEY_COL_ORDER = "matchColumnOrder"; //$NON-NLS-1$
    private static final String KEY_COL_PATH_WIDTH = "matchColPathWidth"; //$NON-NLS-1$
    private static final String KEY_COL_PROPERTY_WIDTH = "matchColPropertyWidth"; //$NON-NLS-1$
    private static final String KEY_COL_LINE_WIDTH = "matchColLineWidth"; //$NON-NLS-1$
    private static final String KEY_COL_PARENT_WIDTH = "matchColParentWidth"; //$NON-NLS-1$
    private static final String KEY_COL_PARENT_TYPE_WIDTH = "matchColParentTypeWidth"; //$NON-NLS-1$
    private static final String KEY_COL_SYNTAX_WIDTH = "matchColSyntaxWidth"; //$NON-NLS-1$
    private static final String KEY_COL_SUITABLE_WIDTH = "matchColSuitableWidth"; //$NON-NLS-1$
    private static final String KEY_COL_MATCH_WIDTH = "matchColMatchWidth"; //$NON-NLS-1$
    private static final String KEY_COL_TEXT_WIDTH = "matchColTextWidth"; //$NON-NLS-1$
    private static final String KEY_COL_REPLACED_WIDTH = "matchColReplacedWidth"; //$NON-NLS-1$
    /** Колонка «Заменено» (issue #800): значок в шапке, в ячейке — пометка. */
    private static final String REPLACED_MARK = "✓"; //$NON-NLS-1$
    private static final String REPLACED_ICON_BUNDLE = "org.eclipse.ltk.ui.refactoring"; //$NON-NLS-1$
    private static final String REPLACED_ICON_PATH = "icons/full/obj16/change.png"; //$NON-NLS-1$
    private static final String REPLACED_ICON_KEY = "tormozit.configSearch.replacedIcon"; //$NON-NLS-1$
    /** Был ли при закрытии активен режим заполнения по ширине (см. {@link FormTableColumnState}). */
    private static final String KEY_COL_FILL_MODE = "matchColFillMode"; //$NON-NLS-1$

    /**
     * Временно (по просьбе пользователя, на время тестирования нашей таблицы вхождений
     * {@link #cachedMatchTableViewer}) — штатная таблица {@code treeLayout.tableViewer} не
     * патчится (агрегация/колонка "Путь"/копирование) и визуально скрыта
     * ({@code outer.setMaximizedControl}), чтобы не расходовать память на её ({@code changeSource})
     * дублирующее заполнение при больших выборках. Дерево и наша таблица работают как обычно.
     * Включить обратно — {@code true}.
     */
    private static final boolean NATIVE_TABLE_ENABLED = false;

    private static final String HOOKED_KEY = "tormozit.searchAggregationHooked"; //$NON-NLS-1$
    private static final String INPUT_WATCH_HOOKED_KEY = "tormozit.searchTreeInputWatchHooked"; //$NON-NLS-1$
    private static final String TREE_COUNT_LABEL_HOOKED_KEY = "tormozit.searchTreeCountLabelHooked"; //$NON-NLS-1$
    /** Как {@code Messages.IMatchItem_Total_matches_count_pattern__0} в search.ui. */
    private static final String MATCH_COUNT_SUFFIX_PATTERN = " ({0} соответствий)"; //$NON-NLS-1$

    // -----------------------------------------------------------------------
    // IStartup
    // -----------------------------------------------------------------------

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() -> {
            IWorkbench wb = PlatformUI.getWorkbench();
            if (wb == null)
                return;
            for (IWorkbenchWindow window : wb.getWorkbenchWindows())
                hookWindow(window);
            wb.addWindowListener(new org.eclipse.ui.IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w) { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w)   {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w)      {}
            });

            // Основной триггер: каждый выполненный/завершённый поиск. В отличие от событий
            // активации/открытия панели срабатывает надёжно даже, когда панель уже была
            // открыта до выполнения нового поиска и не получила ни одного part-события.
            NewSearchUI.addQueryListener(new IQueryListener()
            {
                @Override public void queryAdded(ISearchQuery query)
                {
                    removeSuppressionMatches(query.getSearchResult());
                    // История/повторный показ без Dispose панели — сначала зафиксировать текущие ширины.
                    saveMatchColumnStateOnUiThread();
                    onQueryEvent("queryAdded"); //$NON-NLS-1$
                }
                @Override public void queryRemoved(ISearchQuery query)
                {
                    log("onQueryEvent: queryRemoved " + (query != null ? query.getClass().getSimpleName() : "null")); //$NON-NLS-1$ //$NON-NLS-2$
                }
                @Override public void queryStarting(ISearchQuery query)
                {
                    onSearchStarting();
                    ConfigIndexAnalysis.queryStarting(query);
                }
                @Override public void queryFinished(ISearchQuery query)
                {
                    removeSuppressionMatches(query.getSearchResult());
                    onSearchFinished(); onQueryEvent("queryFinished"); //$NON-NLS-1$
                }
            });
        });
    }

    private static final class ConfigIndexAnalysis
    {
        private static final String KEY = "tormozit.configSearch.indexAnalysis";
        private final IndexFreshness freshness;
        private ISearchQuery query;

        private ConfigIndexAnalysis(Composite host, GridLayout layout)
        {
            freshness = IndexFreshness.installInSearchResults(host, layout);
        }

        private static void queryStarting(ISearchQuery query)
        {
            if (!ConfigSearchReplace.isTextSearchResult(query.getSearchResult()))
                return;
            int revision = IndexFreshness.repairRevision();
            Display display = Display.getDefault();
            display.asyncExec(() -> attachWhenVisible(display, query, revision, 0));
        }

        private static void attachWhenVisible(Display display, ISearchQuery query, int revision, int attempt)
        {
            if (display.isDisposed())
                return;
            IViewPart view = findSearchViewPart();
            SearchViewViewers viewers = resolveViewers(view);
            if (viewers == null || viewers.tree.getInput() != query.getSearchResult())
            {
                if (attempt < 40)
                    display.timerExec(50, () -> attachWhenVisible(display, query, revision, attempt + 1));
                return;
            }
            if (!(view instanceof ISearchResultViewPart results)
                || !(Global.getField(view, "fPageContent") instanceof Composite host)
                || host.isDisposed() || !(host.getLayout() instanceof GridLayout layout))
                return;
            ConfigIndexAnalysis analysis = host.getData(KEY) instanceof ConfigIndexAnalysis existing
                ? existing : new ConfigIndexAnalysis(host, layout);
            host.setData(KEY, analysis);
            if (analysis.query == query)
                return;
            analysis.query = query;
            ISearchResultPage page = results.getActivePage();
            java.util.function.BooleanSupplier isCurrent = () -> !host.isDisposed()
                && !viewers.tree.getTree().isDisposed() && results.getActivePage() == page
                && viewers.tree.getInput() == query.getSearchResult();
            analysis.freshness.watchSearch(revision, isCurrent,
                count -> repeatQuery(display, results, query, isCurrent, count, true));
        }

        private static void repeatQuery(Display display, ISearchResultViewPart view, ISearchQuery query,
            java.util.function.BooleanSupplier isCurrent, int updated, boolean cancelCurrentRun)
        {
            if (!isCurrent.getAsBoolean() || !query.canRerun() || !query.canRunInBackground())
                return;
            if (NewSearchUI.isQueryRunning(query))
            {
                if (cancelCurrentRun)
                    NewSearchUI.cancelQuery(query);
                display.timerExec(50, () -> repeatQuery(display, view, query, isCurrent, updated, false));
                return;
            }
            NewSearchUI.runQueryInBackground(query, view);
            ToastNotification.show("Поиск по конфигурации",
                "Поиск перезапущен после обновления устаревших элементов индекса: " + updated);
        }
    }

    private static String describeQuery(ISearchQuery query)
    {
        if (query == null)
            return "null"; //$NON-NLS-1$
        return query.getClass().getName() + "@" + System.identityHashCode(query) //$NON-NLS-1$
            + " result=" + (query.getSearchResult() != null //$NON-NLS-1$
                ? query.getSearchResult().getClass().getName() + "@" + System.identityHashCode(query.getSearchResult()) //$NON-NLS-1$
                : "null"); //$NON-NLS-1$
    }

    private static void onQueryEvent(String source)
    {
        log("onQueryEvent: " + source); //$NON-NLS-1$
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> {
            IViewPart view = findSearchViewPart();
            if (view != null)
                schedulePatch(view, 0);
            else
                log("onQueryEvent: search view part не найден"); //$NON-NLS-1$
        });
    }

    /** Пока идёт поиск — удерживаем первую строку дерева и обновляем агрегированную таблицу. */
    private static volatile boolean searchQueryRunning;
    /** После старта поиска блокируем штатный спуск к терминальному узлу (в т.ч. в конце). */
    private static volatile boolean guardFirstRootSelection;
    /**
     * Счётчик «поколения» поиска: увеличивается в {@link #onSearchStarting()}. Отложенные
     * (asyncExec/timerExec) продолжения — {@code restoreTableSelection}, диагностика
     * {@code panelHealth} — захватывают текущее значение при планировании и сверяют его при
     * срабатывании; если за это время стартовал новый поиск, продолжение — гонка с устаревшими
     * данными (старые ключи/узлы/виджеты могли быть уже пересозданы) и должно молча выйти,
     * а не пытаться применить результат к новому состоянию панели.
     */
    private static volatile int searchGeneration;

    private static final Map<Object, SearchResultState> RESULT_STATES = new java.util.WeakHashMap<>();
    private static final Map<String, FormTableInteraction.ColumnState> RESULT_COLUMN_STATES = new LinkedHashMap<>();
    private static String activeResultColumnType;
    private static boolean resultColumnsPending;
    private static int matchColumnMask = 255;
    private static boolean changingMatchColumns;

    private static String matchOrderKey()
    {
        return KEY_COL_ORDER + "." + matchColumnMask; //$NON-NLS-1$
    }

    private static IDialogSettings matchSortSettings()
    {
        IDialogSettings root = dialogSettings();
        String key = "columns." + matchColumnMask; //$NON-NLS-1$
        IDialogSettings settings = root.getSection(key);
        return settings != null ? settings : root.addNewSection(key);
    }

    /**
     * Колонки в порядке создания ({@link #createMatchColumns}) и их биты в {@link #matchColumnMask}.
     * «Заменено» добавлена позже — бит 256 при месте перед «Текстом», чтобы маски прежних наборов
     * колонок (ключи сохранённых порядка и ширин) не изменились.
     */
    private static final int[] MATCH_COLUMN_BITS = {1, 2, 4, 8, 16, 32, 64, 256, 512, 128};

    private static String[] allMatchWidthKeys()
    {
        return new String[] {KEY_COL_PATH_WIDTH, KEY_COL_PROPERTY_WIDTH, KEY_COL_LINE_WIDTH,
            KEY_COL_PARENT_WIDTH, KEY_COL_PARENT_TYPE_WIDTH, KEY_COL_SYNTAX_WIDTH,
            KEY_COL_SUITABLE_WIDTH, KEY_COL_REPLACED_WIDTH, KEY_COL_MATCH_WIDTH, KEY_COL_TEXT_WIDTH};
    }

    private static TableColumn[] allMatchColumns()
    {
        return new TableColumn[] {cachedMatchPathColumn, cachedMatchPropertyColumn, cachedMatchLineColumn,
            cachedMatchParentColumn, cachedMatchParentTypeColumn, cachedMatchSyntaxColumn,
            cachedMatchSuitableColumn, cachedMatchReplacedColumn, cachedMatchFragmentColumn, cachedMatchTextColumn};
    }

    private static String matchColumnKey(TableColumn column)
    {
        if (column == null)
            return null;
        TableColumn[] columns = allMatchColumns();
        String[] keys = allMatchWidthKeys();
        for (int i = 0; i < columns.length; i++)
            if (columns[i] == column)
                return keys[i];
        return null;
    }

    private static int matchColumnIndex(String key)
    {
        if (key == null || cachedMatchTableViewer == null)
            return -1;
        Table table = cachedMatchTableViewer.getTable();
        for (int i = 0; i < table.getColumnCount(); i++)
            if (key.equals(matchColumnKey(table.getColumn(i))))
                return i;
        return -1;
    }

    private static String[] matchWidthKeys()
    {
        List<String> visible = new ArrayList<>();
        String[] keys = allMatchWidthKeys();
        for (int i = 0; i < keys.length; i++)
            if ((matchColumnMask & MATCH_COLUMN_BITS[i]) != 0)
                visible.add(keys[i]);
        return visible.toArray(String[]::new);
    }

    private static int defaultMatchWidth(String key)
    {
        return switch (key)
        {
            case KEY_COL_PATH_WIDTH -> MATCH_PATH_COLUMN_WIDTH;
            case KEY_COL_MATCH_WIDTH -> 180;
            case KEY_COL_PROPERTY_WIDTH -> 140;
            case KEY_COL_LINE_WIDTH -> 60;
            case KEY_COL_PARENT_WIDTH -> MATCH_PARENT_COLUMN_WIDTH;
            case KEY_COL_PARENT_TYPE_WIDTH -> MATCH_PARENT_TYPE_COLUMN_WIDTH;
            case KEY_COL_SYNTAX_WIDTH -> MATCH_SYNTAX_COLUMN_WIDTH;
            case KEY_COL_SUITABLE_WIDTH -> MATCH_SUITABLE_COLUMN_WIDTH;
            case KEY_COL_REPLACED_WIDTH -> ColumnWidthFit.headerIconColumnWidth();
            default -> MATCH_TEXT_COLUMN_WIDTH;
        };
    }

    private static void configureMatchColumnInteraction(FormTableInteraction interaction)
    {
        interaction.setOwnerDrawColumns(cachedMatchTextColumn, cachedMatchSyntaxColumn);
        String sign = Global.pluginSignForTooltip();
        interaction.setHeaderTooltipExtra(cachedMatchPathColumn, "Полное имя объекта метаданных" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchPropertyColumn,
            "Для вхождений в BSL-модуле — модуль и метод" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchLineColumn, "Номер строки вхождения" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchFragmentColumn,
            "Конкретный найденный фрагмент по шаблону" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchTextColumn, "Строка исходного текста с вхождением" + sign); //$NON-NLS-1$
        BslOccurrenceContextResolver.applyColumnHeaderTooltips(interaction, cachedMatchParentColumn,
            cachedMatchParentTypeColumn, cachedMatchSyntaxColumn);
        interaction.setHeaderTooltipExtra(cachedMatchSuitableColumn,
            BslOccurrenceContextResolver.TIP_SUITABLE + sign);
        interaction.setHeaderTooltipExtra(cachedMatchReplacedColumn,
            "Заменено. Текст вхождения заменён, в колонке «Текст» — строка после замены" + sign); //$NON-NLS-1$
    }

    /** Маски EDT используют * и ?, как и штатный отбор «Слово целиком». */
    static boolean hasSearchWildcards(String pattern)
    {
        return pattern != null && (pattern.indexOf('*') >= 0 || pattern.indexOf('?') >= 0);
    }

    private static boolean hasDynamicSearchPattern(Object result)
    {
        if (!ConfigSearchReplace.isTextSearchResult(result))
            return false;
        Object query = Global.invoke(result, "getQuery"); //$NON-NLS-1$
        Object input = query != null ? Global.getField(query, "searchInput") : null; //$NON-NLS-1$
        return ConfigSearchDialogHook.isRegularExpressionInput(input)
            || input != null && Global.invoke(input, "getSearchString") instanceof String pattern //$NON-NLS-1$
                && hasSearchWildcards(pattern);
    }

    /** Диапазон готового результата; повторно шаблон не вычисляем. */
    static String searchMatchFragment(String text, int offset, int length)
    {
        if (text == null || offset < 0 || length < 0 || offset > text.length()
            || length > text.length() - offset)
            return ""; //$NON-NLS-1$
        return text.substring(offset, offset + length);
    }

    private static void ensureMatchColumns(TableViewer viewer, boolean references, boolean suitable,
        boolean path, boolean replaced, boolean dynamicPattern, List<MatchRow> rows)
    {
        boolean text = rows.isEmpty() || rows.stream().anyMatch(row -> row.text != null && !row.text.isBlank()
            || row.tableItem != null && isDeferredCalculationItem(row.tableItem));
        int mask = 2 | 4 | 32 | (path ? 1 : 0) | (references ? 8 | 16 : 0)
            | (references && suitable ? 64 : 0) | (text ? 128 : 0) | (replaced ? 256 : 0) | (dynamicPattern ? 512 : 0);
        if (mask == matchColumnMask || changingMatchColumns || cachedMatchTableInteraction == null)
            return;
        FormTableInteraction interaction = cachedMatchTableInteraction;
        Table table = viewer.getTable();
        int active = interaction.activeColumn();
        String activeKey = active >= 0 && active < table.getColumnCount()
            ? matchColumnKey(table.getColumn(active)) : null;
        int sort = interaction.headerSortColumnIndex();
        String sortKey = sort >= 0 ? matchColumnKey(table.getColumn(sort)) : null;
        boolean ascending = interaction.isHeaderSortAscending();
        Map<String, String> filters = new LinkedHashMap<>();
        for (int i = 0; i < table.getColumnCount(); i++)
            if (interaction.isColumnFiltered(i))
                filters.put(matchColumnKey(table.getColumn(i)), interaction.columnFilterValue(i));
        saveMatchColumnState();
        changingMatchColumns = true;
        table.setRedraw(false);
        try
        {
            // SWT обновляет все строки при удалении каждой колонки. Строки всё равно
            // будут заменены вызывающим кодом, поэтому сначала очищаем вход viewer.
            if (table.getItemCount() > 0)
                viewer.setInput(Collections.emptyList());
            interaction.clearAllFilters();
            for (TableColumn column : table.getColumns())
                column.dispose();
            createMatchColumns(viewer, mask);
            configureMatchColumnInteraction(interaction);
            interaction.notifyColumnsChanged();
            FormTableColumnState.loadOrder(dialogSettings(), matchOrderKey(), table);
            interaction.setHeaderSortSettings(matchSortSettings());
            int newSort = matchColumnIndex(sortKey);
            if (newSort >= 0)
                interaction.restoreHeaderSort(newSort, ascending);
            for (Map.Entry<String, String> filter : filters.entrySet())
            {
                int column = matchColumnIndex(filter.getKey());
                if (column >= 0)
                    interaction.applyColumnFilterValue(column, filter.getValue());
            }
            interaction.restoreActiveColumn(matchColumnIndex(activeKey));
        }
        finally
        {
            table.setRedraw(true);
            changingMatchColumns = false;
        }
    }

    private static void createMatchColumns(TableViewer matchViewer, int mask)
    {
        matchColumnMask = mask;
        IDialogSettings matchSettings = dialogSettings();
        TableViewerColumn pathCol = null;
        if ((mask & 1) != 0)
        {
            pathCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            pathCol.getColumn().setText("Путь"); //$NON-NLS-1$
            pathCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_PATH_WIDTH, MATCH_PATH_COLUMN_WIDTH, 1));
            cachedMatchPathColumn = pathCol.getColumn();
            pathCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    if (element instanceof MatchRow row)
                        return row.path != null ? row.path : ""; //$NON-NLS-1$
                    return ""; //$NON-NLS-1$
                }
            });
        }
        TableViewerColumn propertyCol = null;
        if ((mask & 2) != 0)
        {
            propertyCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            propertyCol.getColumn().setText("Свойство"); //$NON-NLS-1$
            propertyCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_PROPERTY_WIDTH, 140, 1));
            propertyCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return element instanceof MatchRow row ? matchPropertyDisplayText(row) : ""; //$NON-NLS-1$
                }
            });
        }
        TableViewerColumn lineCol = null;
        if ((mask & 4) != 0)
        {
            lineCol = new TableViewerColumn(matchViewer, SWT.RIGHT);
            lineCol.getColumn().setText("Строка"); //$NON-NLS-1$
            lineCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_LINE_WIDTH, 60, 1));
            lineCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    if (element instanceof MatchRow row)
                        return row.lineNumber > 0 ? String.valueOf(row.lineNumber) : ""; //$NON-NLS-1$
                    return ""; //$NON-NLS-1$
                }
            });
        }
        TableViewerColumn parentCol = null;
        if ((mask & 8) != 0)
        {
            parentCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            parentCol.getColumn().setText(BslOccurrenceContextResolver.COL_PARENT);
            parentCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_PARENT_WIDTH, MATCH_PARENT_COLUMN_WIDTH, 1));
            parentCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return element instanceof MatchRow row && row.parent != null ? row.parent : ""; //$NON-NLS-1$
                }
            });
        }
        TableViewerColumn parentTypeCol = null;
        if ((mask & 16) != 0)
        {
            parentTypeCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            parentTypeCol.getColumn().setText(MATCH_PARENT_TYPE_TITLE);
            parentTypeCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_PARENT_TYPE_WIDTH,
                    MATCH_PARENT_TYPE_COLUMN_WIDTH, 1));
            parentTypeCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    if (!(element instanceof MatchRow row) || !row.needsContext())
                        return ""; //$NON-NLS-1$
                    return row.parentType != null ? BslOccurrenceContextResolver.parentTypeLabel(row.parentType)
                        : MATCH_UNKNOWN_TYPE;
                }

                @Override
                public Color getForeground(Object element)
                {
                    return matchSuitableForeground(element, matchViewer);
                }
            });
        }
        TableViewerColumn syntaxCol = null;
        if ((mask & 32) != 0)
        {
            syntaxCol = BslOccurrenceContextResolver.addCategoryColumn(matchViewer, null,
                element -> element instanceof MatchRow row ? row.syntaxKind : ""); //$NON-NLS-1$
        }
        TableViewerColumn suitableCol = null;
        if ((mask & 64) != 0)
        {
            suitableCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            suitableCol.getColumn().setText(BslOccurrenceContextResolver.COL_SUITABLE);
            suitableCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_SUITABLE_WIDTH, MATCH_SUITABLE_COLUMN_WIDTH, 1));
            suitableCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    // «Тип родителя» ещё не вычислен — как и он сам, показываем «?» (кроме литералов/
                    // комментариев, где suitable уже проставлен быстрым проходом).
                    return element instanceof MatchRow row ? matchSuitableCellValue(row) : ""; //$NON-NLS-1$
                }

                @Override
                public Color getForeground(Object element)
                {
                    return matchSuitableForeground(element, matchViewer);
                }
            });
        }
        TableViewerColumn replacedCol = null;
        if ((mask & 256) != 0)
        {
            // В шапке только значок (как колонка «Пользовательский» проверки орфографии); без значка — текст.
            Image icon = replacedIcon(matchViewer.getTable().getDisplay());
            replacedCol = new TableViewerColumn(matchViewer, SWT.CENTER);
            if (icon != null)
            {
                // Фиксированная ширина вне авто-пересчёта (как «К»); запас — чтобы значок шапки не обрезался.
                FormTableInteraction.applyIconColumn(replacedCol.getColumn(), null,
                    defaultMatchWidth(KEY_COL_REPLACED_WIDTH) - ColumnWidthFit.iconColumnWidth());
                replacedCol.getColumn().setImage(icon);
            }
            else
            {
                replacedCol.getColumn().setText("Заменено"); //$NON-NLS-1$
                replacedCol.getColumn().setWidth(MATCH_SUITABLE_COLUMN_WIDTH);
            }
            // Со значком в шапке одной колонки Windows рисует значок и в шапке первой колонки;
            // повторная установка пустой картинки снимает у остальных признак значка.
            if (icon != null)
                for (TableColumn column : matchViewer.getTable().getColumns())
                    if (column != replacedCol.getColumn() && column.getImage() == null)
                        column.setImage(null);
            replacedCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return element instanceof MatchRow row && row.replaced ? REPLACED_MARK : ""; //$NON-NLS-1$
                }
            });
        }
        TableViewerColumn fragmentCol = null;
        if ((mask & 512) != 0)
        {
            fragmentCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            fragmentCol.getColumn().setText("Совпадение"); //$NON-NLS-1$
            fragmentCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_MATCH_WIDTH, 180, 1));
            fragmentCol.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return element instanceof MatchRow row ? row.matchedText : ""; //$NON-NLS-1$
                }
            });
        }
        cachedMatchFragmentColumn = fragmentCol != null ? fragmentCol.getColumn() : null;
        TableViewerColumn textCol = null;
        if ((mask & 128) != 0)
        {
            textCol = new TableViewerColumn(matchViewer, SWT.LEFT);
            textCol.getColumn().setText("Текст"); //$NON-NLS-1$
            textCol.getColumn().setWidth(
                FormTableColumnState.readWidth(matchSettings, KEY_COL_TEXT_WIDTH, MATCH_TEXT_COLUMN_WIDTH, 1));
            textCol.setLabelProvider(new SelectionAwareStyledCellLabelProvider(new IStyledLabelProvider()
            {
                @Override
                public StyledString getStyledText(Object element)
                {
                    if (!(element instanceof MatchRow row) || row.styledText == null)
                        return new StyledString(""); //$NON-NLS-1$
                    // Синтетические полнотекстовые строки: подсветку кладём здесь, в UI-потоке, ТЕМИ ЖЕ
                    // стилями, что и родные строки (extractMatchStyledText) — иначе цвет вхождения разный.
                    if (row.tableItem == null && row.directHlStart >= 0 && row.directHlLen > 0)
                    {
                        String text = row.styledText.getString();
                        int relOff = row.directHlStart;
                        int relEnd = relOff + row.directHlLen;
                        if (relEnd <= text.length())
                        {
                            StyledString s = new StyledString();
                            if (relOff > 0)
                                s.append(text.substring(0, relOff), SmartMatchHighlight.plainStyler());
                            s.append(text.substring(relOff, relEnd), MATCH_TEXT_STYLER);
                            if (relEnd < text.length())
                                s.append(text.substring(relEnd), SmartMatchHighlight.plainStyler());
                            return s;
                        }
                    }
                    return row.styledText;
                }

                @Override
                public Image getImage(Object element) { return null; }

                @Override
                public void addListener(ILabelProviderListener listener) {}

                @Override
                public void dispose() {}

                @Override
                public boolean isLabelProperty(Object element, String property) { return false; }

                @Override
                public void removeListener(ILabelProviderListener listener) {}
            }, () -> !matchTableBulkUpdate));
        }
        cachedMatchPathColumn = pathCol != null ? pathCol.getColumn() : null;
        cachedMatchPropertyColumn = propertyCol != null ? propertyCol.getColumn() : null;
        cachedMatchLineColumn = lineCol != null ? lineCol.getColumn() : null;
        cachedMatchParentColumn = parentCol != null ? parentCol.getColumn() : null;
        cachedMatchParentTypeColumn = parentTypeCol != null ? parentTypeCol.getColumn() : null;
        cachedMatchSyntaxColumn = syntaxCol != null ? syntaxCol.getColumn() : null;
        cachedMatchSuitableColumn = suitableCol != null ? suitableCol.getColumn() : null;
        cachedMatchReplacedColumn = replacedCol != null ? replacedCol.getColumn() : null;
        cachedMatchTextColumn = textCol != null ? textCol.getColumn() : null;
    }

    /**
     * Штатный значок изменения LTK (как в предпросмотре рефакторинга) для шапки «Заменено»; один на
     * дисплей. Общий с {@link FileSearchResultsHook}.
     */
    static Image replacedIcon(Display display)
    {
        if (display.getData(REPLACED_ICON_KEY) instanceof Image cached && !cached.isDisposed())
            return cached;
        org.osgi.framework.Bundle bundle = org.eclipse.core.runtime.Platform.getBundle(REPLACED_ICON_BUNDLE);
        java.net.URL url = bundle != null ? bundle.getEntry(REPLACED_ICON_PATH) : null;
        Image image = url != null
            ? org.eclipse.jface.resource.ImageDescriptor.createFromURL(url).createImage(false, display) : null;
        if (image == null)
            return null;
        display.setData(REPLACED_ICON_KEY, image);
        display.disposeExec(() ->
        {
            if (!image.isDisposed())
                image.dispose();
        });
        return image;
    }

    private static void restoreResultColumns(Object input)
    {
        FormTableInteraction interaction = cachedMatchTableInteraction;
        TableViewer viewer = cachedMatchTableViewer;
        if (input == null || interaction == null || viewer == null || viewer.getTable().isDisposed())
            return;
        FormTableInteraction.ColumnState state = RESULT_COLUMN_STATES.get(resultColumnType(input) + ":" + matchColumnMask); //$NON-NLS-1$
        if (state != null)
            updateMatchTableInBulk(viewer, () -> interaction.restoreColumnState(state, false));
        else
        {
            IDialogSettings settings = dialogSettings();
            Table table = viewer.getTable();
            FormTableColumnState.loadOrder(settings, matchOrderKey(), table);
            String[] keys = matchWidthKeys();
            int[] widths = new int[keys.length];
            for (int i = 0; i < keys.length; i++)
                widths[i] = keys[i].equals(KEY_COL_SYNTAX_WIDTH) ? MATCH_SYNTAX_COLUMN_WIDTH
                    : keys[i].equals(KEY_COL_REPLACED_WIDTH) ? defaultMatchWidth(keys[i])
                    : FormTableColumnState.readWidth(settings, keys[i], defaultMatchWidth(keys[i]), 1);
            interaction.restoreColumnWidths(widths,
                !FormTableColumnState.hasSavedColumnWidths(settings, KEY_COL_FILL_MODE, keys));
        }
        interaction.setHeaderSortSettings(matchSortSettings());
        resultColumnsPending = false;
    }

    private static final class SearchResultState
    {
        final List<List<String>> treePaths;
        final List<MatchRow> rows;
        final String activeColumnKey;

        SearchResultState(TreeViewer tree, TableViewer table, FormTableInteraction interaction)
        {
            treePaths = new ArrayList<>();
            for (Object node : tree.getStructuredSelection().toList())
            {
                List<String> path = new ArrayList<>();
                for (Object cur = node; cur != null; cur = Global.invoke(cur, "getParent")) //$NON-NLS-1$
                    path.add(0, extractLabel(cur));
                treePaths.add(path);
            }
            rows = new ArrayList<>();
            for (Object row : table.getStructuredSelection().toList())
                if (row instanceof MatchRow match)
                    rows.add(match);
            int active = interaction.activeColumn();
            activeColumnKey = active >= 0 && active < table.getTable().getColumnCount()
                ? matchColumnKey(table.getTable().getColumn(active)) : null;
        }
    }

    private static String resultColumnType(Object input)
    {
        Object query = input instanceof ISearchResult result ? result.getQuery() : null;
        Object searchInput = query != null ? Global.getField(query, "searchInput") : null; //$NON-NLS-1$
        return searchInput != null ? searchInput.getClass().getName() : input.getClass().getName();
    }

    private static void saveSearchResultState(TreeViewer tree, Object input)
    {
        TableViewer table = cachedMatchTableViewer;
        FormTableInteraction interaction = cachedMatchTableInteraction;
        if (input == null || table == null || table.getTable().isDisposed() || interaction == null)
            return;
        RESULT_STATES.put(input, new SearchResultState(tree, table, interaction));
        RESULT_COLUMN_STATES.put(resultColumnType(input) + ":" + matchColumnMask, interaction.captureColumnState());
        saveMatchColumnState();
    }

    private static void restoreSearchResultState(TreeViewer tree, Object input, SearchResultState state, int gen)
    {
        if (tree.getTree().isDisposed() || tree.getInput() != input || searchGeneration != gen)
            return;
        List<Object> nodes = new ArrayList<>();
        ITreeContentProvider provider = (ITreeContentProvider) tree.getContentProvider();
        for (List<String> path : state.treePaths)
        {
            Object[] children = provider.getElements(input);
            Object found = null;
            for (String label : path)
            {
                found = null;
                for (Object child : children)
                    if (label.equals(extractLabel(child)))
                    {
                        found = child;
                        break;
                    }
                if (found == null)
                    break;
                children = provider.getChildren(found);
            }
            if (found != null)
                nodes.add(found);
        }
        if (nodes.isEmpty())
        {
            guardFirstRootSelection = true;
            startFirstRootWatch(0);
            return;
        }
        tree.setSelection(new StructuredSelection(nodes), true);
        syncMatchTableToTree(tree);
        TableViewer table = cachedMatchTableViewer;
        FormTableInteraction interaction = cachedMatchTableInteraction;
        if (table == null || table.getTable().isDisposed() || interaction == null)
            return;
        restoreResultColumns(input);
        restoreSearchRows(tree, input, state, gen, 0);
    }

    private static void restoreSearchRows(TreeViewer tree, Object input, SearchResultState state, int gen, int attempt)
    {
        TableViewer viewer = cachedMatchTableViewer;
        if (tree.getTree().isDisposed() || tree.getInput() != input || searchGeneration != gen
            || viewer == null || viewer.getTable().isDisposed())
            return;
        List<Object> selected = new ArrayList<>();
        for (TableItem item : viewer.getTable().getItems())
            if (item.getData() instanceof MatchRow row)
                for (MatchRow saved : state.rows)
                {
                    Object match = row.tableItem != null ? Global.invoke(row.tableItem, "getData") : null; //$NON-NLS-1$
                    boolean same = row.tableItem != null && saved.tableItem != null
                        ? row.tableItem == saved.tableItem || match != null
                            && match == Global.invoke(saved.tableItem, "getData") //$NON-NLS-1$
                        : row.tableItem == null && saved.tableItem == null && row.directOffset == saved.directOffset
                            && java.util.Objects.equals(row.file, saved.file);
                    if (same)
                    {
                        selected.add(row);
                        break;
                    }
                }
        viewer.setSelection(new StructuredSelection(selected), true);
        cachedMatchTableInteraction.restoreActiveColumn(matchColumnIndex(state.activeColumnKey));
        if (selected.size() < state.rows.size() && attempt < 60)
        {
            List<Object> context = new ArrayList<>(tree.getStructuredSelection().toList());
            tree.getTree().getDisplay().timerExec(80,
                () -> {
                    if (!tree.getTree().isDisposed() && !viewer.getTable().isDisposed()
                        && context.equals(tree.getStructuredSelection().toList())
                        && selected.equals(viewer.getStructuredSelection().toList()))
                        restoreSearchRows(tree, input, state, gen, attempt + 1);
                });
        }
    }

    private static final class SearchViewViewers
    {
        final TreeViewer tree;
        final TableViewer table;

        SearchViewViewers(TreeViewer tree, TableViewer table)
        {
            this.tree = tree;
            this.table = table;
        }
    }

    // -----------------------------------------------------------------------
    // Таблица мультивыбора вхождений (открытие + "Создать остановки отладчика")
    // -----------------------------------------------------------------------

    /**
     * Штатная правая таблица ({@code treeLayout.tableViewer}) создаётся 1С со стилем
     * {@code SWT.SINGLE} (декомпиляция {@code TreeSearchViewPageLayout.createViewer()}: маска стиля
     * {@code 268503808} — VIRTUAL|FULL_SELECTION|BORDER|V_SCROLL|H_SCROLL, бита MULTI нет), а стиль
     * SWT-виджета нельзя сменить после создания. Дерево слева, наоборот, создано с MULTI
     * (маска {@code 2818} = BORDER|V_SCROLL|H_SCROLL|MULTI) — мультивыбор УЗЛОВ уже работает,
     * но нужен мультивыбор конкретных СТРОК (нескольких вхождений внутри одного узла или из разных
     * узлов). Поэтому — третья (своя, SWT.MULTI) панель справа: {@code pageContainer}
     * (FillLayout, единственный штатный потомок — внутренний SashForm{@code treePart|tablePart})
     * оборачивается в новый внешний SashForm, где старый (нетронутый, без единой правки) внутренний
     * SashForm — слева, наша таблица — справа. Штатная агрегация/восстановление выделения/сортировка
     * (см. {@link #installAggregationListener}) не затрагиваются — работают как раньше со своей
     * (штатной, однострочно-выбираемой) таблицей; наша — полноценная ДОПОЛНИТЕЛЬНАЯ таблица вхождений
     * (показ + открытие двойным кликом/Enter + копирование), а не только источник для точек останова —
     * это лишь одна из команд над этим списком.
     */
    private static final String MATCH_PANE_HOOKED_KEY = "tormozit.searchAggregationMatchPaneHooked"; //$NON-NLS-1$

    private static TableViewer cachedMatchTableViewer;
    /**
     * Элементы штатной таблицы, по которым последний раз построена таблица вхождений
     * ({@link #refreshMatchTable}); сверка с ними — в {@link #onTreeRefreshed}. Только UI-поток.
     */
    private static List<Object> lastSyncedTableItems;
    private static Object lastSyncedSearchResult;
    private static List<Object> lastSyncedTreeSelection;
    /** Синхронизация таблицы вхождений по обновлению дерева уже запланирована. Только UI-поток. */
    private static boolean treeRefreshSyncPending;
    private static TableColumn cachedMatchPathColumn;
    private static TableColumn cachedMatchPropertyColumn;
    private static TableColumn cachedMatchLineColumn;
    private static TableColumn cachedMatchParentColumn;
    private static TableColumn cachedMatchParentTypeColumn;
    private static TableColumn cachedMatchSyntaxColumn;
    private static TableColumn cachedMatchSuitableColumn;
    private static TableColumn cachedMatchReplacedColumn;
    private static TableColumn cachedMatchFragmentColumn;
    private static TableColumn cachedMatchTextColumn;
    private static FormTableInteraction cachedMatchTableInteraction;
    private static IToolBarManager cachedMatchToolBar;
    private static IAction cachedMatchSuitableOnlyAction;
    private static ActionContributionItem cachedMatchSuitableOnlyItem;
    private static boolean matchSuitableActionAdded;
    private static final String MATCH_SUITABLE_ONLY_ID = "tormozit.configSearch.suitableOnly"; //$NON-NLS-1$
    /** Заголовок колонки «Тип родителя» — к нему дописывается счётчик прогресса фонового расчёта. */
    private static final String MATCH_PARENT_TYPE_TITLE = BslOccurrenceContextResolver.COL_PARENT_TYPE;
    private static final String MATCH_UNKNOWN_TYPE = "?"; //$NON-NLS-1$
    private static final int MATCH_PATH_COLUMN_WIDTH = 220;
    private static final int MATCH_TEXT_COLUMN_WIDTH = 280;
    private static final int MATCH_PARENT_COLUMN_WIDTH = 160;
    private static final int MATCH_PARENT_TYPE_COLUMN_WIDTH = 200;
    private static final int MATCH_SYNTAX_COLUMN_WIDTH = ColumnWidthFit.iconColumnWidth();
    private static final int MATCH_SUITABLE_COLUMN_WIDTH = 80;

    // Отложенное довычисление «Текст» для BslResourceMatchTreeTableItem (IMatchItemDeferredCalculation) —
    // штатный элемент результатов "Найти ссылки на объект" по BSL-модулям изначально отдаёт заглушку
    // "<Pending>" в getDecoratedText(), пока не вызван его calculate() (резолв EMF-ресурса модуля и
    // текста строки через Xtext node model — декомпиляция search-ui, .tmp/bundles/search-ui). Штатная
    // таблица результатов вызывает calculate() сама (предположительно лениво при отрисовке); наша
    // таблица строится через reflection-снимок и раньше никогда calculate() не вызывала — колонка
    // "Текст" оставалась с "<Pending>" навсегда. Довычисляем только для строк, видимых в данный момент
    // в НАШЕЙ таблице (по согласованию с пользователем — не для всех строк сразу), фоновым Job,
    // последовательно (calculate() трогает общий EMF ResourceSet — не распараллеливаем).
    private static final Map<Object, Boolean> deferredCalcScheduled = new IdentityHashMap<>();
    /** Очередь и {@link #deferredCalcWorkerActive} — всегда вместе, под этим замком (см. {@link #enqueueDeferredCalculations}). */
    private static final Object DEFERRED_CALC_LOCK = new Object();
    private static final java.util.ArrayDeque<MatchRow> deferredCalcQueue = new java.util.ArrayDeque<>();
    private static boolean deferredCalcWorkerActive;

    /**
     * Простое имя искомого объекта (последний сегмент из заголовка запроса, например
     * "ВажностьПроблемыУчета" из "Перечисление.ВажностьПроблемыУчета") — для подсветки его
     * вхождений в колонке "Текст" структурных совпадений ("Найти ссылки на объект"), у которых,
     * в отличие от текстового поиска, НЕТ готового диапазона вхождения от 1С (см.
     * {@link #highlightSearchedObjectOccurrences}). Обновляется в {@link #refreshMatchTable} —
     * дёшево, пересчитывается на каждое изменение выбора в дереве результатов.
     */
    private static volatile String cachedSearchedObjectSimpleName;

    /**
     * Разобранное полное имя искомого объекта (из кавычек в заголовке запроса) — для колонки
     * «Подходит» ({@link BslOccurrenceContextResolver#parseSought}). {@code null} — заголовок не
     * полное имя объекта метаданных; тогда колонка «Подходит» скрыта.
     */
    private static volatile BslOccurrenceContextResolver.Sought cachedSought;

    private static boolean matchTableBulkUpdate;
    private static Color matchTableBulkTextColor;
    private static final Styler MATCH_TEXT_STYLER = new Styler()
    {
        @Override
        public void applyStyles(TextStyle textStyle)
        {
            Color color = matchTableBulkTextColor;
            if (color == null || color.isDisposed())
            {
                TableViewer viewer = cachedMatchTableViewer;
                color = SmartMatchHighlight.textOnlyForeground(viewer != null ? viewer.getTable() : null);
                if (matchTableBulkUpdate)
                    matchTableBulkTextColor = color;
            }
            textStyle.foreground = color;
        }
    };

    private static void updateMatchTableInBulk(TableViewer viewer, Runnable update)
    {
        if (matchTableBulkUpdate)
        {
            update.run();
            return;
        }
        Table table = viewer.getTable();
        // TableItem.setText сам запрашивает границы каждой ячейки, даже если наш
        // провайдер не вызывает redraw. JFace при setInput выключает рисование,
        // а при refresh(false) — нет. SWT восстанавливает его и обновляет таблицу целиком.
        table.setRedraw(false);
        matchTableBulkUpdate = true;
        try
        {
            update.run();
        }
        finally
        {
            matchTableBulkUpdate = false;
            matchTableBulkTextColor = null;
            if (!table.isDisposed())
                table.setRedraw(true);
        }
    }

    private record ModuleMatchLocation(String path, String segment)
    {
    }

    private static final class MatchTableViewer extends TableViewer
    {
        MatchTableViewer(Composite parent)
        {
            super(parent, SWT.MULTI | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL | SWT.BORDER);
            setUseHashlookup(true);
        }

        void updateMethodCell(MatchRow row, int column)
        {
            if (findItem(row) instanceof TableItem item && item.getData() == row)
                item.setText(column, matchPropertyDisplayText(row));
        }
    }

    private static final class MatchRow implements OccurrenceContextResolveJob.Target
    {
        final String path;
        final String property;
        /**
         * Номер строки вхождения (1-based), {@code 0} — неизвестен. Для {@code TextSearchFileMatch} —
         * сразу из {@code getLineNumber()}; для {@code BslReferenceMatch} («Найти ссылки на объект»
         * внутри модуля) появляется только после штатного {@code calculate()} элемента таблицы
         * (см. {@link #applyDeferredCalcResult}) — поэтому не final.
         */
        long lineNumber;
        /** Не final — обновляется после фонового {@code calculate()} для отложенных BSL-совпадений. */
        String text;
        /** С подсветкой вхождения (стили штатного {@code getDecoratedText()}/{@code getStyledText()}). */
        StyledString styledText;
        /** Не final — для {@code BslReferenceMatch} модуль определяется по URI ссылки (не из Match). */
        IFile file;
        /** Исходный элемент таблицы (IMatchItem) — нужен для открытия через {@code handleOpen}. */
        final Object tableItem;
        /**
         * Последний сегмент полного имени модуля («МодульОбъекта», «МодульМенеджера», имя общего
         * модуля/формы) — префикс значения в колонке «Свойство» для вхождений в BSL-модулях.
         */
        final String moduleKindSegment;
        /**
         * Значение колонки «Свойство» для вхождения в BSL-модуле: «МодульОбъекта.ПриЗаписи» либо
         * «&lt;вне метода&gt;». {@code null} — ещё не вычислено (см. {@link #scheduleMatchMethodResolution}),
         * до вычисления показывается штатное {@link #property}. {@code volatile} — заполняется фоновым Job.
         */
        volatile String methodProperty;

        /**
         * URI источника ссылки ({@code BslReferenceMatch.getSourceURI()} — с фрагментом на исходный
         * EObject вхождения), ссылка и её индекс в списке — для колонок «Родитель»/«Тип
         * родителя»/«Категория» ({@link BslOccurrenceContextResolver}). {@code null} —
         * вхождение не {@code BslReferenceMatch}, колонки контекста пусты.
         */
        final URI sourceUri;
        final EReference sourceReference;
        final int sourceIndexInList;
        /**
         * Колонки контекста BSL-вхождения. {@code null} — ещё не вычислено (фоновый Job,
         * см. {@link #scheduleMatchContextResolution}); для {@link #parentType} {@code ""} —
         * вычислить не удалось (в ячейке «?»).
         */
        volatile String parent;
        volatile String syntaxKind;
        volatile String parentType;
        /**
         * Колонка «Подходит»: {@code "Да"}/{@code "Нет"} — совместимость «Тип родителя» с искомым,
         * {@code "?"} — «Тип родителя» ещё не вычислен, {@code ""}/{@code null} — судить не о чем.
         */
        volatile String suitable;
        /** Модельное смещение вхождения — для запроса «типа родителя» у ИР (литералы); {@code -1} — нет. */
        volatile int contextOffset = -1;
        volatile int contextLength;
        /**
         * Прямые координаты полнотекстового вхождения в модуле; {@code -1} — координаты
         * берутся из {@code sourceUri} индексированной ссылки.
         */
        volatile int directOffset = -1;
        volatile int directLength;
        /** Поиск по конфигурации: нужна категория, без дорогого вычисления типа родителя. */
        boolean categoryOnly;
        /** Диапазон подсветки полнотекстового вхождения внутри {@code styledText}. */
        volatile int directHlStart = -1;
        volatile int directHlLen;
        /** Текст вхождения заменён ({@link ConfigSearchReplace}): в «Тексте» — строка после замены. */
        boolean replaced;
        String matchedText = ""; //$NON-NLS-1$

        MatchRow(String path, String property, long lineNumber, StyledString styledText, IFile file,
                Object tableItem, String moduleKindSegment, URI sourceUri, EReference sourceReference,
                int sourceIndexInList)
        {
            this.path = path;
            this.property = property;
            this.lineNumber = lineNumber;
            this.styledText = styledText;
            this.text = styledText != null ? styledText.getString() : ""; //$NON-NLS-1$
            this.file = file;
            this.tableItem = tableItem;
            this.moduleKindSegment = moduleKindSegment;
            this.sourceUri = sourceUri;
            this.sourceReference = sourceReference;
            this.sourceIndexInList = sourceIndexInList;
        }

        /** Нужны ли этой строке колонки контекста BSL-вхождения (есть позиция вхождения и модуль). */
        @Override
        public boolean needsContext()
        {
            return file != null && BslModuleMethodResolver.isBslModule(file)
                && (sourceUri != null || directOffset >= 0);
        }

        // ---- OccurrenceContextResolveJob.Target: панель пользуется только проходом ИР ----
        // Быстрый проход и «Тип родителя» по модели у панели свои (scheduleMatchContextResolution),
        // а очередь ИР — общая с мастером рефакторинга, чтобы логика была одна на оба списка.

        @Override
        public IFile file()
        {
            return file;
        }

        @Override
        public int[] resolveRegion()
        {
            return resolvedRegion();
        }

        @Override
        public int[] resolvedRegion()
        {
            return contextOffset >= 0 ? new int[] {contextOffset, contextLength} : null;
        }

        @Override
        public void applyFast(OccurrenceContextResolveJob.FastContext context)
        {
            // Быстрый проход панели свой — движок его для этих строк не выполняет.
        }

        @Override
        public void applyParentType(String type)
        {
            if (type == null || type.isBlank())
                return;
            parentType = type;
            String verdict = BslOccurrenceContextResolver.suitabilityByType(cachedSought, type);
            if (verdict != null && !verdict.isBlank()
                && !BslOccurrenceContextResolver.SUITABLE_UNKNOWN.equals(verdict))
                suitable = verdict;
        }

        @Override
        public String occurrenceLineText()
        {
            return text;
        }

        @Override
        public int occurrenceHighlightStart()
        {
            return directHlStart;
        }

        @Override
        public int occurrenceHighlightLength()
        {
            return directHlLen;
        }
    }

    private static EObject resolveSearchDrag(IStructuredSelection sel)
    {
        if (sel == null || sel.isEmpty())
            return null;
        Object first = sel.getFirstElement();
        if (first instanceof MatchRow row)
            return resolveMatchRow(row);
        List<Object> items = new ArrayList<>();
        collectTableItemsRecursively(first, items);
        if (items.isEmpty())
            return null;
        Object tableItem = items.get(0);
        Object match = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
        IFile file = match instanceof TextSearchFileMatch fm ? fm.getFile() : null;
        if (file != null)
        {
            EObject byFile = GitChangedFileMenuHook.resolveEObject(file);
            if (byFile != null)
                return byFile;
        }
        return resolvePathToEObject(formatPathForTableItem(tableItem, null), file);
    }

    private static EObject resolveMatchRow(MatchRow row)
    {
        if (row == null)
            return null;
        if (row.file != null)
        {
            EObject byFile = GitChangedFileMenuHook.resolveEObject(row.file);
            if (byFile != null)
                return byFile;
        }
        return resolvePathToEObject(row.path, row.file);
    }

    private static EObject resolvePathToEObject(String path, IFile file)
    {
        if (path == null || path.isBlank())
            return null;
        IProject project = file != null ? file.getProject() : null;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null ? window.getActivePage() : null;
        if (project == null && page != null)
            project = ActiveProjectTracker.resolveContextProject(page);
        if (project == null || page == null)
            return null;
        return GoToDefinition.resolveEObjectForFullName(path, page, project);
    }

    private static void installMatchTableSplitPane(IViewPart view, Object activePage, Object treeLayout,
            TreeViewer treeViewer)
    {
        Object pageContainerObj = Global.invoke(treeLayout, "getPageContainer"); //$NON-NLS-1$
        if (!(pageContainerObj instanceof Composite pageContainer) || pageContainer.isDisposed())
        {
            log("installMatchTableSplitPane: pageContainer недоступен"); //$NON-NLS-1$
            return;
        }
        if (pageContainer.getData(MATCH_PANE_HOOKED_KEY) != null)
            return; // уже установлена для этого экземпляра страницы

        if (treeViewer.getInput() != null)
            activeResultColumnType = resultColumnType(treeViewer.getInput());

        Control[] children = pageContainer.getChildren();
        if (children.length != 1)
        {
            log("installMatchTableSplitPane: неожиданное число потомков pageContainer=" + children.length); //$NON-NLS-1$
            return;
        }
        Control nativeSplit = children[0];

        SashForm outer = new SashForm(pageContainer, SWT.HORIZONTAL);
        nativeSplit.setParent(outer);

        // FormTableInteraction (подсветка заголовка колонки) требует, чтобы прямой родитель Table
        // либо использовал TableColumnLayout, либо не имел layout вообще (resolveOverlayRoot()) —
        // SashForm со своим layout не подходит (см. эталон "tableStack" в RecentPlacesView.java).
        Composite matchTableStack = new Composite(outer, SWT.NONE);
        matchTableStack.setLayout(null);

        TableViewer matchViewer = new MatchTableViewer(matchTableStack);
        Table matchTable = matchViewer.getTable();
        matchTable.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(matchTable);
        matchTableStack.addControlListener(new org.eclipse.swt.events.ControlAdapter()
        {
            @Override
            public void controlResized(org.eclipse.swt.events.ControlEvent e)
            {
                if (!matchTable.isDisposed())
                    matchTable.setBounds(matchTableStack.getClientArea());
            }
        });
        installMatchSuitableAction(activePage, matchViewer);
        // Второстепенные данные — сохраняем при закрытии/пересоздании панели, не живьём на резайз.
        outer.addDisposeListener(e ->
        {
            int[] w = outer.getWeights();
            if (w.length == 2)
            {
                IDialogSettings settings = dialogSettings();
                settings.put(KEY_SASH_LEFT, w[0]);
                settings.put(KEY_SASH_RIGHT, w[1]);
            }
        });
        matchViewer.setContentProvider(org.eclipse.jface.viewers.ArrayContentProvider.getInstance());

        IDialogSettings matchSettings = dialogSettings();
        createMatchColumns(matchViewer, 255);

        matchViewer.setComparator(new org.eclipse.jface.viewers.ViewerComparator()
        {
            @Override
            public int compare(org.eclipse.jface.viewers.Viewer viewer, Object e1, Object e2)
            {
                return compareMatchRowsByPath(e1, e2);
            }
        });

        IDialogSettings sashSettings = dialogSettings();
        outer.setWeights(new int[] {
            FormTableColumnState.readWidth(sashSettings, KEY_SASH_LEFT, 40, 1),
            FormTableColumnState.readWidth(sashSettings, KEY_SASH_RIGHT, 60, 1)
        });
        if (!NATIVE_TABLE_ENABLED && nativeSplit instanceof SashForm nativeSashForm)
        {
            // Прячем ТОЛЬКО штатную таблицу (tablePart) внутри штатной SashForm treePart|tablePart —
            // дерево (treePart) остаётся видимым и рабочим, оно нужно для выбора строк в НАШУ таблицу.
            Object treePartObj = Global.getField(treeLayout, "treePart"); //$NON-NLS-1$
            if (treePartObj instanceof Control treePart && !treePart.isDisposed())
                nativeSashForm.setMaximizedControl(treePart);
            else
                log("installMatchTableSplitPane: treePart недоступен, штатная таблица не скрыта"); //$NON-NLS-1$
        }
        FormTableColumnState.loadOrder(matchSettings, matchOrderKey(), matchTable);
        FormTableInteraction interaction = new FormTableInteraction(matchTable, matchViewer);
        configureMatchColumnInteraction(interaction);
        // false — таблица всегда открывается в режиме заполнения по ширине: сохранённые ширины
        // применены выше как стартовые пропорции, дальше колонки авто-пересчитываются под ширину
        // таблицы (в т.ч. при перетаскивании разделителя SashForm). Ручной ресайз колонки в сессии
        // при этом работает как обычно.
        interaction.install(false);
        // Сортировка по заголовку: «<колонка>, Путь, Свойство, Строка».
        interaction.setSortTieBreaker(ConfigSearchResultsHook::compareMatchRowsByPath);
        interaction.enableHeaderSort(matchSortSettings());
        // Подсказки заголовков — через FormTableInteraction: если заголовок обрезан, первой строкой
        // подсказки идёт полный текст заголовка, затем описание (setToolTipText напрямую это правило
        // нарушает).
        String sign = Global.pluginSignForTooltip();
        interaction.setHeaderTooltipExtra(cachedMatchPathColumn, "Полное имя объекта метаданных" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchPropertyColumn,
            "Для вхождений в BSL-модуле — модуль и метод" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchLineColumn, "Номер строки вхождения" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchFragmentColumn,
            "Конкретный найденный фрагмент по шаблону" + sign); //$NON-NLS-1$
        interaction.setHeaderTooltipExtra(cachedMatchTextColumn, "Строка исходного текста с вхождением" + sign); //$NON-NLS-1$
        // Колонки «Родитель»/«Тип родителя»/«Категория» — общие с табличным режимом
        // рефакторинга, заголовки и подсказки в едином источнике.
        BslOccurrenceContextResolver.applyColumnHeaderTooltips(interaction, cachedMatchParentColumn,
            cachedMatchParentTypeColumn, cachedMatchSyntaxColumn);
        interaction.setHeaderTooltipExtra(cachedMatchSuitableColumn,
            BslOccurrenceContextResolver.TIP_SUITABLE + sign);
        // Второстепенные данные — при закрытии панели; при повторном поиске — явно в
        // {@link #saveMatchColumnStateOnUiThread} (Dispose не срабатывает, панель остаётся открытой).
        outer.addDisposeListener(e -> saveMatchColumnState());

        // Скролл/resize открывают новые строки — довычисляем "<Pending>" и для них
        // (см. scheduleVisibleDeferredCalculations).
        matchTable.addListener(SWT.Resize, e -> {
            scheduleVisibleDeferredCalculations(matchViewer);
            scheduleVisibleLiteralIrTypes(matchViewer);
        });
        ScrollBar matchVBar = matchTable.getVerticalBar();
        if (matchVBar != null)
            matchVBar.addListener(SWT.Selection, e -> {
                scheduleVisibleDeferredCalculations(matchViewer);
                scheduleVisibleLiteralIrTypes(matchViewer);
            });
        // Перерисовка покрывает и программную прокрутку, и изменение порядка строк.
        matchTable.addListener(SWT.Paint, e -> updateMatchContextViewport(matchViewer));

        cachedMatchTableViewer = matchViewer;
        cachedMatchTableInteraction = interaction;
        pageContainer.setData(MATCH_PANE_HOOKED_KEY, Boolean.TRUE);
        matchTable.addDisposeListener(e -> {
            if (cachedMatchTableViewer == matchViewer)
            {
                cancelMatchMethodResolution();
                cancelMatchContextResolution();
                BslOccurrenceContextResolver.clearCaches();
                cachedMatchTableViewer = null;
                lastSyncedTableItems = null;
                lastSyncedSearchResult = null;
                lastSyncedTreeSelection = null;
                cachedMatchFragmentColumn = null;
                cachedMatchTextColumn = null;
                cachedMatchPathColumn = null;
                cachedMatchPropertyColumn = null;
                cachedMatchLineColumn = null;
                cachedMatchParentColumn = null;
                cachedMatchParentTypeColumn = null;
                cachedMatchSyntaxColumn = null;
                cachedMatchSuitableColumn = null;
                cachedMatchReplacedColumn = null;
                cachedMatchTableInteraction = null;
            }
        });

        installMatchTableOpenSupport(matchViewer, activePage, view.getSite().getPage());
        installReplaceMenus(matchViewer, treeViewer);
        NavigatorRevealDropHook.installViewerDrag(matchViewer, ConfigSearchResultsHook::resolveSearchDrag);
        NavigatorRevealDropHook.installViewerDrag(treeViewer, ConfigSearchResultsHook::resolveSearchDrag);

        treeViewer.addPostSelectionChangedListener(event -> {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            refreshMatchTable(treeViewer, matchViewer);
        });
        refreshMatchTable(treeViewer, matchViewer);

        pageContainer.layout(true, true);
        log("installMatchTableSplitPane: OK"); //$NON-NLS-1$
    }

    private static final String REPLACE_MENU_HOOKED_KEY = "tormozit.configSearchReplaceMenu"; //$NON-NLS-1$

    /**
     * Замена выполнена или отменена ({@link ConfigSearchReplace}): пересобрать таблицу вхождений,
     * если она показывает этот результат, — колонка «Заменено» и текст после замены. UI-поток.
     */
    static void onMatchesReplaced(Object searchResult)
    {
        IViewPart view = findSearchViewPart();
        SearchViewViewers viewers = view != null ? resolveViewers(view) : null;
        if (viewers == null || viewers.tree.getInput() != searchResult)
            return;
        // Подписи узлов: счётчик вхождений без заменённых.
        viewers.tree.refresh(true);
        syncMatchTableToTree(viewers.tree);
        // Штатный заголовок заново (после отмены число должно вернуться), затем без заменённых.
        ((ISearchResultViewPart) view).updateLabel();
        applyReplacedHeaderCount(view, searchResult);
    }

    /**
     * Число в заголовке панели «Поиск» («Поиск "…" - N совпадений») без заменённых вхождений: они
     * остаются в результате, штатный счётчик их учитывает. Меняется последнее число текста, если оно
     * равно штатному счётчику (повторный вызов число уже не найдёт). Склонение не правится.
     */
    private static void applyReplacedHeaderCount(IViewPart view, Object searchResult)
    {
        int replaced = ConfigSearchReplace.replacedCount(searchResult);
        if (replaced <= 0 || !(Global.getField(view, "fDescription") instanceof Link link) || link.isDisposed()) //$NON-NLS-1$
            return;
        String text = link.getText();
        java.util.regex.Matcher number = java.util.regex.Pattern.compile("\\d+").matcher(text); //$NON-NLS-1$
        int start = -1;
        int end = -1;
        while (number.find())
        {
            start = number.start();
            end = number.end();
        }
        if (start < 0)
            return;
        long shown = Long.parseLong(text.substring(start, end));
        boolean stock = Global.invoke(searchResult, "getMatchCount") instanceof Long total && total.longValue() == shown //$NON-NLS-1$
            || Global.invoke(searchResult, "getDisplayedMatchCount") instanceof Long displayed && displayed.longValue() == shown; //$NON-NLS-1$
        if (stock)
            link.setText(text.substring(0, start) + Math.max(0, shown - replaced) + text.substring(end));
    }

    /**
     * Команды замены (issue #800): своё контекстное меню таблицы вхождений и подменю «Комфорт»
     * штатного меню дерева результатов. Только у текстового поиска — у «Найти ссылки» их нет.
     */
    private static void installReplaceMenus(TableViewer matchViewer, TreeViewer treeViewer)
    {
        Table table = matchViewer.getTable();
        Menu tableMenu = new Menu(table);
        table.setMenu(tableMenu);
        tableMenu.addListener(SWT.Show, e ->
        {
            for (MenuItem item : tableMenu.getItems())
                item.dispose();
            Object result = treeViewer.getInput();
            if (!ConfigSearchReplace.isTextSearchResult(result))
                return;
            List<Match> selected = new ArrayList<>();
            for (TableItem item : table.getSelection())
                if (item.getData() instanceof MatchRow row && row.tableItem != null
                    && Global.invoke(row.tableItem, "getData") instanceof Match match //$NON-NLS-1$
                    && ConfigSearchReplace.isReplaceable(match))
                    selected.add(match);
            addReplaceItems(tableMenu, false, table.getShell(), result, selected);
        });

        Menu treeMenu = treeViewer.getTree().getMenu();
        if (treeMenu == null || treeMenu.getData(REPLACE_MENU_HOOKED_KEY) != null)
            return;
        treeMenu.setData(REPLACE_MENU_HOOKED_KEY, Boolean.TRUE);
        treeMenu.addListener(SWT.Show, e -> hookReplaceComfortSubmenu(treeMenu, treeViewer));
    }

    private static void hookReplaceComfortSubmenu(Menu contextMenu, TreeViewer treeViewer)
    {
        MenuItem anchor = ComfortSubmenuHelper.findAnchorAfterEditGroup(contextMenu);
        Menu comfortSub = ComfortSubmenuHelper.findOrCreateComfortSubmenu(contextMenu, contextMenu.getShell(), anchor);
        if (comfortSub == null || comfortSub.isDisposed() || comfortSub.getData(REPLACE_MENU_HOOKED_KEY) != null)
            return;
        comfortSub.setData(REPLACE_MENU_HOOKED_KEY, Boolean.TRUE);
        List<MenuItem> added = new ArrayList<>(2);
        comfortSub.addListener(SWT.Show, e ->
        {
            Object result = treeViewer.getInput();
            if (!ConfigSearchReplace.isTextSearchResult(result))
                return;
            Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            List<Match> selected = new ArrayList<>();
            List<Object> tableItems = new ArrayList<>();
            for (Object node : treeViewer.getStructuredSelection().toList())
                collectTableItemsRecursively(node, tableItems);
            for (Object tableItem : tableItems)
                if (Global.invoke(tableItem, "getData") instanceof Match match //$NON-NLS-1$
                    && ConfigSearchReplace.isReplaceable(match) && seen.add(match))
                    selected.add(match);
            added.addAll(addReplaceItems(comfortSub, true, comfortSub.getShell(), result, selected));
        });
        comfortSub.addListener(SWT.Hide, e ->
        {
            List<MenuItem> snapshot = new ArrayList<>(added);
            added.clear();
            // после Selection: пункт, выбранный в меню, получает событие позже Hide
            comfortSub.getDisplay().asyncExec(() ->
            {
                for (MenuItem item : snapshot)
                    if (!item.isDisposed())
                        item.dispose();
            });
        });
    }

    private static List<MenuItem> addReplaceItems(Menu menu, boolean comfortSubmenu, Shell shell, Object result,
        List<Match> selected)
    {
        MenuItem selectedItem = addReplaceItem(menu, comfortSubmenu, "Заменить выделенные…", selected.isEmpty()
            ? "Недоступно: не выделено ни одного вхождения." : "Заменить текст выделенных вхождений.",
            () -> ConfigSearchReplace.open(shell, result, selected, false));
        selectedItem.setEnabled(!selected.isEmpty());
        MenuItem allItem = addReplaceItem(menu, comfortSubmenu, "Заменить все…",
            "Заменить текст всех найденных вхождений.",
            () -> ConfigSearchReplace.open(shell, result, ConfigSearchReplace.resultMatches(result), true));
        return List.of(selectedItem, allItem);
    }

    private static MenuItem addReplaceItem(Menu menu, boolean comfortSubmenu, String text, String tooltip,
        Runnable action)
    {
        MenuItem item;
        if (comfortSubmenu)
            item = ComfortSubmenuHelper.createSortedMenuItem(menu, SWT.PUSH, text);
        else
        {
            item = new MenuItem(menu, SWT.PUSH);
            item.setText(text);
        }
        ComfortSubmenuHelper.setMenuItemTooltip(item, tooltip);
        item.addListener(SWT.Selection, e -> action.run());
        return item;
    }

    /** Порядок вхождений «Путь, Свойство, Строка» — по умолчанию и при равенстве по колонке сортировки. */
    private static int compareMatchRowsByPath(Object e1, Object e2)
    {
        if (!(e1 instanceof MatchRow r1) || !(e2 instanceof MatchRow r2))
            return 0;
        int cmp = compareStrings(r1.path, r2.path);
        if (cmp != 0) return cmp;
        cmp = compareStrings(matchPropertyDisplayText(r1), matchPropertyDisplayText(r2));
        if (cmp != 0) return cmp;
        return Long.compare(r1.lineNumber, r2.lineNumber);
    }

    private static int compareStrings(String a, String b)
    {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        return String.CASE_INSENSITIVE_ORDER.compare(a, b);
    }

    /** @return число собранных вхождений (для {@link #scheduleFinalAggregationReapplyAttempt}), -1 если таблица недоступна. */
    private static int syncMatchTableToTree(TreeViewer treeViewer)
    {
        return syncMatchTableToTree(treeViewer, false);
    }

    private static int syncMatchTableToTree(TreeViewer treeViewer, boolean onlyChanged)
    {
        TableViewer matchViewer = cachedMatchTableViewer;
        return matchViewer != null ? refreshMatchTable(treeViewer, matchViewer, onlyChanged) : -1;
    }

    private static int refreshMatchTable(TreeViewer treeViewer, TableViewer matchViewer)
    {
        return refreshMatchTable(treeViewer, matchViewer, false);
    }

    private static int refreshMatchTable(TreeViewer treeViewer, TableViewer matchViewer, boolean onlyChanged)
    {
        if (matchViewer.getTable() == null || matchViewer.getTable().isDisposed())
            return -1;
        cachedSearchedObjectSimpleName = extractSearchedObjectSimpleName(treeViewer);
        cachedSought = platformMemberTarget(treeViewer);
        if (cachedSought == null)
            cachedSought = BslOccurrenceContextResolver.parseSought(extractSearchedObjectQualifiedName(treeViewer));
        List<Object> selectedNodes = treeViewer.getStructuredSelection().toList();
        List<Object> tableItems = new ArrayList<>();
        for (Object node : selectedNodes)
            collectTableItemsRecursively(node, tableItems);
        boolean referenceSearch = isReferenceSearchResult(treeViewer);
        Object searchResult = treeViewer.getInput();
        if (onlyChanged && searchResult == lastSyncedSearchResult && selectedNodes.equals(lastSyncedTreeSelection)
            && lastSyncedTableItems != null && sameElements(lastSyncedTableItems, tableItems))
            return tableItems.size();
        lastSyncedSearchResult = searchResult;
        lastSyncedTreeSelection = selectedNodes;
        lastSyncedTableItems = tableItems;
        boolean platformSearch = cachedSought != null && cachedSought.isPlatformMember();

        Map<IFile, ModuleMatchLocation> locations = new LinkedHashMap<>();
        List<MatchRow> rows = new ArrayList<>(tableItems.size());
        for (Object tableItem : tableItems)
        {
            Object match = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
            IFile file = null;
            long lineNumber = 0;
            if (match instanceof TextSearchFileMatch fm)
            {
                file = fm.getFile();
                lineNumber = fm.getLineNumber();
            }
            else
            {
                // «Найти ссылки на объект» внутри BSL-модуля (BslReferenceMatch): у Match нет ни
                // файла, ни строки. Файл берём из URI ссылки сразу; строка появляется в самом
                // элементе таблицы только после его calculate() (см. applyDeferredCalcResult) —
                // если он уже вычислен (переоткрытие того же результата), читаем сразу.
                file = bslReferenceMatchFile(match);
                Long calculatedLine = calculatedItemLine(tableItem);
                if (calculatedLine != null)
                    lineNumber = calculatedLine;
            }
            ModuleMatchLocation location = platformSearch && match instanceof TextSearchFileMatch fm
                ? locations.computeIfAbsent(fm.getFile(),
                    module -> new ModuleMatchLocation(formatPathForTableItem(tableItem, null), moduleKindSegment(tableItem, module)))
                : new ModuleMatchLocation(formatPathForTableItem(tableItem, null), moduleKindSegment(tableItem, file));
            String path = location.path();
            // BslReferenceMatch: у Match нет файла, и formatPathForTableItem падает на BM-топ
            // (Обработка.ЗагрузкаКурсовВалют вместо …Форма.ПодборВалютИзКлассификатора). Файл ссылки
            // известен — берём путь модуля по нему, но только когда он уточняет вложенный объект
            // (форму/макет), а не просто дописывает вид модуля (…МодульОбъекта) — как preferFileFullName.
            if (match instanceof BslReferenceMatch && file != null)
            {
                String fromFile = GetRef.stripLowValueModuleSuffix(canonicalizeMdPath(modulePathFromFile(file)));
                if (fromFile != null && !fromFile.isEmpty() && preferFileFullName(fromFile, path))
                    path = fromFile;
            }
            String segment = location.segment();
            URI sourceUri = null;
            EReference sourceReference = null;
            int sourceIndexInList = -1;
            if (match instanceof BslReferenceMatch ref)
            {
                sourceUri = ref.getSourceURI();
                sourceReference = ref.getReference();
                sourceIndexInList = ref.getIndexInList();
            }
            MatchRow row = new MatchRow(path, extractPropertyText(tableItem), lineNumber,
                extractMatchStyledText(tableItem), file, tableItem, segment, sourceUri, sourceReference,
                sourceIndexInList);
            if (match instanceof TextSearchFileMatch fm)
            {
                row.directOffset = fm.getFileOffset();
                row.directLength = fm.getTextLength();
                row.categoryOnly = !referenceSearch;
            }
            if (match instanceof TextSearchFileMatch fm)
                row.matchedText = searchMatchFragment(fm.getText(), fm.getTextOffset(), fm.getTextLength());
            else if (match instanceof TextSearchModelMatch mm)
                row.matchedText = searchMatchFragment(mm.getText(), mm.getTextOffset(), mm.getTextLength());
            ConfigSearchReplace.ReplacedText replacedText = ConfigSearchReplace.replacedText(searchResult, match);
            if (replacedText != null)
            {
                row.replaced = true;
                row.styledText = matchStyledText(replacedText.text(), replacedText.offset(), replacedText.length());
                row.text = row.styledText.getString();
            }
            // Значение из кэша резолвера — сразу, без чтения файла: при потоковом обновлении списка
            // во время поиска строки пересоздаются постоянно, без этого ячейка мигала бы «пусто → имя».
            if (file != null && lineNumber > 0)
            {
                String cached = BslModuleMethodResolver.cachedMethodAtLine(file, (int) lineNumber);
                if (cached != null)
                    row.methodProperty = formatMethodProperty(cached, segment);
            }
            rows.add(row);
        }
        // Смена входа дерева сбрасывает выделение. До выбора следующего узла
        // пустое выделение не определяет, нужна ли колонка «Путь».
        boolean showPath = selectedNodes.isEmpty() ? (matchColumnMask & 1) != 0 : !isTerminalTreeSelection(selectedNodes);
        ensureMatchColumns(matchViewer, referenceSearch, cachedSought != null, showPath,
            ConfigSearchReplace.hasReplaced(searchResult), hasDynamicSearchPattern(searchResult), rows);
        // Если корень уже выбран, сортировку и ширины можно применить на пустой таблице,
        // до первой отрисовки большого результата.
        boolean layoutBeforeRows = resultColumnsPending && showPath && !rows.isEmpty()
            && matchViewer.getTable().getItemCount() == 0;
        if (layoutBeforeRows)
            restoreResultColumns(searchResult);
        updateMatchTableInBulk(matchViewer, () -> matchViewer.setInput(rows));
        scheduleMatchMethodResolution(matchViewer, rows);
        scheduleMatchContextResolution(matchViewer, rows);
        // «Найти ссылки» видит только индексированные ссылки — литералы/комментарии мимо. Догоняем
        // их полнотекстовым проходом самого рефакторинга (мастер переименования делает так же).
        applyFullTextAugmentation(treeViewer, matchViewer, rows);

        updateMatchSuitableOnly();

        scheduleVisibleDeferredCalculations(matchViewer);
        return tableItems.size();
    }

    /**
     * {@code true} — результаты команды «Найти ссылки на объект»
     * ({@code FindReferencesSearchInput}), а не текстового поиска по конфигурации
     * ({@code TextSearchInput}). Оба класса — внутренние для бандла search-ui и не экспортированы,
     * поэтому проверка по простому имени класса (как в {@link #isDeferredCalculationItem}).
     */
    private static boolean isReferenceSearchResult(TreeViewer treeViewer)
    {
        if (platformMemberTarget(treeViewer) != null)
            return true;
        Object searchResult = treeViewer.getInput();
        if (searchResult == null)
            return false;
        Object query = Global.invoke(searchResult, "getQuery"); //$NON-NLS-1$
        if (query == null)
            return false;
        Object searchInput = Global.getField(query, "searchInput"); //$NON-NLS-1$
        return searchInput != null
            && "FindReferencesSearchInput".equals(searchInput.getClass().getSimpleName()); //$NON-NLS-1$
    }

    private static BslOccurrenceContextResolver.Sought platformMemberTarget(TreeViewer treeViewer)
    {
        return treeViewer.getInput() instanceof ISearchResult result
            ? ConfigSearchDialogHook.platformMemberTarget(result.getQuery()) : null;
    }

    /**
     * Сохранить порядок/ширины колонок таблицы вхождений и флаг fill-mode.
     * Вызывать с UI-потока. Отсутствующие колонки не перезаписывают сохранённые ширины.
     */
    private static void saveMatchColumnState()
    {
        TableViewer matchViewer = cachedMatchTableViewer;
        if (matchViewer == null)
            return;
        Table matchTable = matchViewer.getTable();
        if (matchTable == null || matchTable.isDisposed())
            return;
        FormTableInteraction interaction = cachedMatchTableInteraction;
        boolean fillMode = interaction != null && interaction.isColumnsExactFill();
        int pathWidth = columnWidthOrZero(cachedMatchPathColumn);
        int propertyWidth = columnWidthOrZero(cachedMatchPropertyColumn);
        int lineWidth = columnWidthOrZero(cachedMatchLineColumn);
        int parentWidth = columnWidthOrZero(cachedMatchParentColumn);
        int parentTypeWidth = columnWidthOrZero(cachedMatchParentTypeColumn);
        int syntaxWidth = columnWidthOrZero(cachedMatchSyntaxColumn);
        int suitableWidth = columnWidthOrZero(cachedMatchSuitableColumn);
        int textWidth = columnWidthOrZero(cachedMatchTextColumn);
        FormTableColumnState.saveOrderAndWidths(dialogSettings(), matchOrderKey(),
            KEY_COL_FILL_MODE, fillMode,
            new String[] { KEY_COL_PATH_WIDTH, KEY_COL_PROPERTY_WIDTH, KEY_COL_LINE_WIDTH,
                KEY_COL_PARENT_WIDTH, KEY_COL_PARENT_TYPE_WIDTH, KEY_COL_SYNTAX_WIDTH, KEY_COL_SUITABLE_WIDTH,
                KEY_COL_TEXT_WIDTH },
            new int[] { pathWidth, propertyWidth, lineWidth, parentWidth, parentTypeWidth, syntaxWidth,
                suitableWidth, textWidth }, matchTable);
    }

    /** Как {@link #saveMatchColumnState()}, но безопасно из любого потока (query listener). */
    private static void saveMatchColumnStateOnUiThread()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        if (display.getThread() == Thread.currentThread())
            saveMatchColumnState();
        else
            display.syncExec(ConfigSearchResultsHook::saveMatchColumnState);
    }

    private static int columnWidthOrZero(TableColumn column)
    {
        return column != null && !column.isDisposed() ? column.getWidth() : 0;
    }

    /**
     * Простое имя искомого объекта из заголовка запроса ({@code ISearchQuery.getLabel()} —
     * штатный API, для {@code FindReferencesSearchInput} это ровно {@code ISearchInput.getLabel()},
     * т.е. чистое имя объекта без счётчика совпадений). Заголовок обычно вида
     * {@code Ссылки на "Перечисление.ВажностьПроблемыУчета"} — берём содержимое кавычек, если
     * они есть, иначе весь label целиком; затем — последний сегмент после точки (само совпадение
     * в тексте БСЛ обычно идёт с другим префиксом типа: "ПеречислениеСсылка."/"Перечисления." —
     * общий у них только последний сегмент).
     */
    private static String extractSearchedObjectSimpleName(TreeViewer treeViewer)
    {
        Object input = treeViewer.getInput();
        if (!(input instanceof ISearchResult searchResult))
            return null;
        ISearchQuery query = searchResult.getQuery();
        String label = query != null ? query.getLabel() : null;
        if (label == null || label.isBlank())
            return null;
        String qualified = extractSearchedObjectQualifiedName(label);
        if (qualified == null)
            return null;
        int dot = qualified.lastIndexOf('.');
        return dot >= 0 && dot + 1 < qualified.length() ? qualified.substring(dot + 1) : qualified;
    }

    /**
     * Полное имя искомого объекта из заголовка запроса ({@code Ссылки на "Справочник.Валюты"} →
     * {@code Справочник.Валюты}) — содержимое первых кавычек, иначе весь label. Для колонки
     * «Подходит» ({@link BslOccurrenceContextResolver#parseSought}).
     */
    private static String extractSearchedObjectQualifiedName(TreeViewer treeViewer)
    {
        Object input = treeViewer.getInput();
        if (!(input instanceof ISearchResult searchResult))
            return null;
        ISearchQuery query = searchResult.getQuery();
        String label = query != null ? query.getLabel() : null;
        return label == null || label.isBlank() ? null : extractSearchedObjectQualifiedName(label);
    }

    private static String extractSearchedObjectQualifiedName(String label)
    {
        int start = label.indexOf('"');
        int end = start >= 0 ? label.indexOf('"', start + 1) : -1;
        return (start >= 0 && end > start) ? label.substring(start + 1, end) : label;
    }

    /**
     * {@code true}, если {@code tableItem} реализует внутренний
     * {@code com._1c.g5.v8.dt.internal.search.ui.provider.IMatchItemDeferredCalculation}
     * (проверка по простому имени интерфейса — тип не экспортирован бандлом search-ui,
     * доступен только рефлексией, как и остальной обход {@code IMatchItem} в этом классе).
     */
    private static boolean isDeferredCalculationItem(Object tableItem)
    {
        if (tableItem == null)
            return false;
        for (Class<?> c = tableItem.getClass(); c != null; c = c.getSuperclass())
            for (Class<?> iface : c.getInterfaces())
                if ("IMatchItemDeferredCalculation".equals(iface.getSimpleName())) //$NON-NLS-1$
                    return true;
        return false;
    }

    /**
     * Ставит в очередь фонового довычисления только те строки, что сейчас реально видны в
     * {@code matchViewer} (плюс небольшой запас на неполную последнюю строку) — не весь список
     * результатов сразу. Повторные вызовы (скролл/resize/обновление таблицы) добавляют только новые
     * видимые элементы — уже поставленные или уже вычисленные повторно не планируются
     * ({@link #deferredCalcScheduled}).
     */
    private static void scheduleVisibleDeferredCalculations(TableViewer matchViewer)
    {
        Table table = matchViewer.getTable();
        if (table == null || table.isDisposed())
            return;
        int itemCount = table.getItemCount();
        int itemHeight = table.getItemHeight();
        if (itemCount == 0 || itemHeight <= 0)
            return;
        int top = table.getTopIndex();
        int visibleRows = table.getClientArea().height / itemHeight + 1;
        int last = Math.min(itemCount - 1, top + visibleRows);
        List<MatchRow> newlyQueued = new ArrayList<>();
        for (int i = top; i <= last; i++)
        {
            Object data = table.getItem(i).getData();
            if (!(data instanceof MatchRow row) || row.tableItem == null)
                continue;
            if (deferredCalcScheduled.containsKey(row.tableItem))
                continue;
            if (!isDeferredCalculationItem(row.tableItem))
                continue;
            if (Boolean.TRUE.equals(Global.invoke(row.tableItem, "isCalculated"))) //$NON-NLS-1$
                continue;
            deferredCalcScheduled.put(row.tableItem, Boolean.TRUE);
            newlyQueued.add(row);
        }
        if (!newlyQueued.isEmpty())
            enqueueDeferredCalculations(matchViewer, newlyQueued);
    }

    /**
     * Добавляет строки в очередь и, если фоновый воркер сейчас не работает, запускает новый —
     * добавление в очередь и переключение {@link #deferredCalcWorkerActive} выполняются под одним
     * замком с {@link #drainDeferredCalcQueue}, иначе возможна гонка «воркер как раз опустошил очередь
     * и уже помечает себя неактивным, а мы в этот момент решаем, что он ещё активен, и не
     * перезапускаем» — новые элементы застряли бы в очереди до следующего скролла/обновления.
     */
    private static void enqueueDeferredCalculations(TableViewer matchViewer, List<MatchRow> rows)
    {
        boolean startWorker;
        synchronized (DEFERRED_CALC_LOCK)
        {
            deferredCalcQueue.addAll(rows);
            startWorker = !deferredCalcWorkerActive;
            if (startWorker)
                deferredCalcWorkerActive = true;
        }
        if (startWorker)
            startDeferredCalcWorker(matchViewer);
    }

    /**
     * Фоновый Job, вычисляющий очередь по одному элементу (последовательно — {@code calculate()}
     * трогает общий EMF ResourceSet штатного поиска, распараллеливать не будем) и после каждого
     * элемента точечно обновляющий его строку в таблице через {@link #applyDeferredCalcResult}.
     */
    private static void startDeferredCalcWorker(TableViewer matchViewer)
    {
        Job job = new Job("Комфорт: довычисление результатов поиска") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                while (true)
                {
                    MatchRow row = drainDeferredCalcQueue();
                    if (row == null)
                        return Status.OK_STATUS;
                    if (monitor.isCanceled())
                    {
                        synchronized (DEFERRED_CALC_LOCK) { deferredCalcWorkerActive = false; }
                        return Status.CANCEL_STATUS;
                    }
                    try
                    {
                        Global.invoke(row.tableItem, "calculate"); //$NON-NLS-1$
                    }
                    catch (Exception e)
                    {
                        log("startDeferredCalcWorker: calculate() упал: " + e); //$NON-NLS-1$
                    }
                    Display display = Display.getDefault();
                    if (display != null && !display.isDisposed())
                        display.asyncExec(() -> applyDeferredCalcResult(matchViewer, row));
                }
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    /** Атомарно: снять голову очереди, а если она пуста — тут же пометить воркер неактивным. */
    private static MatchRow drainDeferredCalcQueue()
    {
        synchronized (DEFERRED_CALC_LOCK)
        {
            MatchRow row = deferredCalcQueue.poll();
            if (row == null)
                deferredCalcWorkerActive = false;
            return row;
        }
    }

    /** Перечитывает текст строки после {@code calculate()} и точечно обновляет её ячейку. */
    private static void applyDeferredCalcResult(TableViewer matchViewer, MatchRow row)
    {
        Table table = matchViewer.getTable();
        if (table == null || table.isDisposed())
            return;
        StyledString styled = extractMatchStyledText(row.tableItem);
        row.styledText = styled;
        row.text = styled != null ? styled.getString() : ""; //$NON-NLS-1$

        // calculate() у BSL-элемента «Найти ссылки» проставляет номер строки вхождения в сам элемент
        // таблицы (MatchTreeTableItem.lineNumber). До него колонки «Строка»/«Свойство» пусты —
        // теперь дочитываем строку (и файл модуля, если ещё не известен) и до-разрешаем имя метода.
        boolean gainedLocation = false;
        if (row.lineNumber <= 0)
        {
            Long line = calculatedItemLine(row.tableItem);
            if (line != null)
            {
                row.lineNumber = line;
                gainedLocation = true;
            }
        }
        if (row.file == null)
        {
            IFile file = bslReferenceMatchFile(Global.invoke(row.tableItem, "getData")); //$NON-NLS-1$
            if (file != null)
            {
                row.file = file;
                gainedLocation = true;
            }
        }
        matchViewer.update(row, null);

        if (gainedLocation && row.methodProperty == null && row.file != null && row.lineNumber > 0
            && matchViewer.getInput() instanceof List<?> input)
        {
            @SuppressWarnings("unchecked")
            List<MatchRow> rows = (List<MatchRow>) input;
            scheduleMatchMethodResolution(matchViewer, rows);
        }
    }

    /**
     * Номер строки (1-based), вычисленный штатным {@code calculate()} и сохранённый в самом элементе
     * таблицы ({@code MatchTreeTableItem.lineNumber} — приватное поле, объявлено декомпиляцией
     * {@code com._1c.g5.v8.dt.search.ui}). {@code null}, пока {@code calculate()} не отработал.
     */
    private static Long calculatedItemLine(Object tableItem)
    {
        for (Class<?> c = tableItem == null ? null : tableItem.getClass(); c != null; c = c.getSuperclass())
        {
            try
            {
                java.lang.reflect.Field f = c.getDeclaredField("lineNumber"); //$NON-NLS-1$
                f.setAccessible(true);
                Object v = f.get(tableItem);
                return v instanceof Long l && l > 0 ? l : null;
            }
            catch (NoSuchFieldException e)
            {
                // поле объявлено в суперклассе — продолжаем подъём
            }
            catch (Exception e)
            {
                return null;
            }
        }
        return null;
    }

    /**
     * IFile BSL-модуля для {@code BslReferenceMatch} («Найти ссылки на объект» внутри модуля):
     * у {@code Match} нет {@code getFile()}, но есть URI источника ссылки. {@code null} для прочих
     * типов {@code Match} и когда URI не {@code platform:/resource}.
     */
    private static IFile bslReferenceMatchFile(Object match)
    {
        if (!(match instanceof BslReferenceMatch ref))
            return null;
        try
        {
            URI uri = ref.getSourceURI();
            if (uri == null)
                uri = ref.getContainerURI();
            if (uri == null)
                return null;
            uri = uri.trimFragment();
            if (!uri.isPlatformResource())
                return null;
            String platformPath = uri.toPlatformString(true);
            if (platformPath == null || platformPath.isEmpty())
                return null;
            IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(new Path(platformPath));
            return file != null && file.exists() ? file : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    // =====================================================================================
    // Колонка «Свойство»: имя метода для вхождений в BSL-модулях («МодульОбъекта.ПриЗаписи»)
    // =====================================================================================
    //
    // Разбор — лёгкий лексический скан ({@link BslModuleMethodResolver}, без Xtext/EMF), поэтому,
    // в отличие от отложенного {@code calculate()} выше, вычисляем НЕ только видимые строки, а все
    // (модули, попавшие в видимую область, — первыми), чтобы по колонке можно было уверенно
    // сортировать и отбирать. Стоимость определяется числом различных модулей: текст каждого
    // читается и разбирается один раз, результат по строке кэшируется в резолвере.

    private static final String OUTSIDE_METHOD_LABEL = "<вне метода>"; //$NON-NLS-1$
    private static final Object METHOD_RESOLVE_LOCK = new Object();
    private static Job methodResolveJob;
    /** Поколение: {@link #refreshMatchTable} перестраивает строки — результаты старого Job отбрасываем. */
    private static long methodResolveGeneration;

    /** Отображаемое значение колонки «Свойство» (метод модуля, если вычислен; иначе штатное). */
    private static String matchPropertyDisplayText(MatchRow row)
    {
        if (row == null)
            return ""; //$NON-NLS-1$
        if (row.file != null && row.lineNumber > 0 && BslModuleMethodResolver.isBslModule(row.file))
        {
            String method = row.methodProperty;
            if (method != null)
                return method;
        }
        return row.property != null ? row.property : ""; //$NON-NLS-1$
    }

    /**
     * Последний сегмент полного имени модуля вхождения («МодульОбъекта», «МодульМенеджера», имя
     * общего модуля). Для модуля формы полное имя оканчивается на {@code .Форма} — приводим к
     * {@code .Форма.Модуль} ({@link GetRef#toSetTextModuleName}), т.е. сегмент «Модуль», а не «Форма».
     */
    private static String moduleKindSegment(Object tableItem, IFile fallbackFile)
    {
        String modulePath = modulePathFromTableItem(tableItem);
        if ((modulePath == null || modulePath.isEmpty()) && fallbackFile != null)
            modulePath = modulePathFromFile(fallbackFile);
        if (modulePath == null || modulePath.isEmpty())
            return null;
        modulePath = GetRef.toSetTextModuleName(modulePath);
        int dot = modulePath.lastIndexOf('.');
        return dot >= 0 && dot < modulePath.length() - 1 ? modulePath.substring(dot + 1) : modulePath;
    }

    /**
     * «МодульОбъекта.ПриЗаписи» из имени метода и сегмента модуля; для пустого имени —
     * «МодульОбъекта.&lt;вне метода&gt;» (тот же префикс модуля, что и у обычных строк).
     */
    private static String formatMethodProperty(String bareMethodName, String moduleKindSegment)
    {
        String tail = bareMethodName == null || bareMethodName.isEmpty() ? OUTSIDE_METHOD_LABEL : bareMethodName;
        return moduleKindSegment != null && !moduleKindSegment.isEmpty()
            ? moduleKindSegment + "." + tail : tail; //$NON-NLS-1$
    }

    private static boolean isCurrentMethodResolveGeneration(long generation)
    {
        synchronized (METHOD_RESOLVE_LOCK)
        {
            return generation == methodResolveGeneration;
        }
    }

    static void cancelMatchMethodResolution()
    {
        synchronized (METHOD_RESOLVE_LOCK)
        {
            methodResolveGeneration++;
            if (methodResolveJob != null)
            {
                methodResolveJob.cancel();
                methodResolveJob = null;
            }
        }
    }

    private static void scheduleMatchMethodResolution(TableViewer matchViewer, List<MatchRow> rows)
    {
        LinkedHashMap<IFile, List<MatchRow>> byFile = new LinkedHashMap<>();
        for (MatchRow row : rows)
        {
            if (row.methodProperty != null || row.file == null || row.lineNumber <= 0)
                continue;
            if (!BslModuleMethodResolver.isBslModule(row.file))
                continue;
            byFile.computeIfAbsent(row.file, f -> new ArrayList<>()).add(row);
        }
        if (byFile.isEmpty())
        {
            cancelMatchMethodResolution();
            return;
        }

        List<IFile> ordered = orderModulesVisibleFirst(matchViewer, byFile.keySet());
        synchronized (METHOD_RESOLVE_LOCK)
        {
            methodResolveGeneration++;
            long generation = methodResolveGeneration;
            if (methodResolveJob != null)
                methodResolveJob.cancel();
            methodResolveJob = startMatchMethodResolveJob(matchViewer, byFile, ordered, generation);
        }
    }

    /** Файлы с ещё не разрешёнными строками, видимые в таблице — первыми (UI-поток). */
    private static List<IFile> orderModulesVisibleFirst(TableViewer matchViewer, Set<IFile> files)
    {
        LinkedHashSet<IFile> ordered = new LinkedHashSet<>();
        for (MatchRow row : OccurrenceContextResolveJob.visibleRows(matchViewer.getTable(), MatchRow.class))
            if (row.file != null && files.contains(row.file))
                ordered.add(row.file);
        ordered.addAll(files);
        return new ArrayList<>(ordered);
    }

    private static Job startMatchMethodResolveJob(TableViewer matchViewer,
            Map<IFile, List<MatchRow>> byFile, List<IFile> ordered, long generation)
    {
        MethodCellUpdates updates = new MethodCellUpdates((MatchTableViewer) matchViewer, generation);
        Job job = new Job("Комфорт: имена методов для колонки «Свойство»") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                for (IFile file : ordered)
                {
                    if (monitor.isCanceled() || !isCurrentMethodResolveGeneration(generation))
                        return Status.CANCEL_STATUS;
                    List<MatchRow> fileRows = byFile.get(file);
                    if (fileRows == null || fileRows.isEmpty())
                        continue;
                    LinkedHashSet<Integer> lines = new LinkedHashSet<>();
                    for (MatchRow row : fileRows)
                        lines.add((int) row.lineNumber);
                    Map<Integer, String> perLine;
                    try
                    {
                        perLine = BslModuleMethodResolver.methodsAtLines(file, lines);
                    }
                    catch (Exception e)
                    {
                        log("scheduleMatchMethodResolution: " + e); //$NON-NLS-1$
                        continue;
                    }
                    if (perLine == null)
                        continue; // файл не прочитан — оставляем плейсхолдер, повторим при следующем поиске
                    for (MatchRow row : fileRows)
                        row.methodProperty = formatMethodProperty(perLine.get((int) row.lineNumber),
                            row.moduleKindSegment);
                    updates.add(fileRows);
                }
                updates.finish();
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
        return job;
    }

    private static void runOnUi(Runnable runnable)
    {
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(runnable);
    }

    private static final class MethodCellUpdates
    {
        private static final long UI_BUDGET_NS = 8_000_000L;
        private final MatchTableViewer viewer;
        private final long generation;
        private final ConcurrentLinkedQueue<MatchRow> pending = new ConcurrentLinkedQueue<>();
        private final AtomicBoolean scheduled = new AtomicBoolean();
        private volatile boolean finished;

        MethodCellUpdates(MatchTableViewer viewer, long generation)
        {
            this.viewer = viewer;
            this.generation = generation;
        }

        void add(List<MatchRow> rows)
        {
            pending.addAll(rows);
            schedule();
        }

        void finish()
        {
            finished = true;
            schedule();
        }

        private void schedule()
        {
            if (scheduled.compareAndSet(false, true))
                runOnUi(this::publish);
        }

        private void publish()
        {
            Table table = viewer.getTable();
            if (!isCurrentMethodResolveGeneration(generation) || table.isDisposed())
                return;
            TableColumn propertyColumn = cachedMatchPropertyColumn;
            int column = propertyColumn != null && !propertyColumn.isDisposed() ? table.indexOf(propertyColumn) : -1;
            long started = System.nanoTime();
            for (MatchRow row; (row = pending.poll()) != null;)
            {
                if (column >= 0)
                    viewer.updateMethodCell(row, column);
                if (System.nanoTime() - started >= UI_BUDGET_NS)
                    break;
            }
            if (finished && pending.isEmpty())
            {
                resortMatchTable(viewer);
                return;
            }
            if (!pending.isEmpty())
            {
                table.getDisplay().timerExec(1, this::publish);
                return;
            }
            scheduled.set(false);
            // Фоновый поток мог добавить последнюю порцию, пока публикация была помечена активной.
            if (finished || !pending.isEmpty())
                schedule();
        }
    }

    // =====================================================================================
    // Колонки «Родитель», «Тип родителя», «Категория» для вхождений-ссылок BSL
    // ({@code BslReferenceMatch} команды «Найти ссылки»)
    // =====================================================================================
    //
    // Разбор — {@link BslOccurrenceContextResolver}: «Родитель» и «Категория» лексические,
    // «Тип родителя» поднимает модель BSL. У {@code BslReferenceMatch} смещения вхождения в элементе
    // таблицы нет — оно берётся из URI источника ссылки ({@code MatchRow.sourceUri}). Всё вычисляется
    // одним фоновым Job (модель нужна уже для смещения). Строки видимой области считаются первыми.
    // Прогресс виден счётчиком в заголовке колонки «Тип родителя».

    /** Через сколько посчитанных строк обновлять счётчик в заголовке колонки «Тип родителя». */
    private static final int PARENT_TYPE_PROGRESS_STEP = 5;

    private static final Object CONTEXT_RESOLVE_LOCK = new Object();
    private static Job contextResolveJob;
    private static volatile MatchContextQueue contextResolveQueue;
    /**
     * Проход «Тип родителя через ИР» — общий движок с мастером рефакторинга
     * (см. {@link #matchIrEngine(TableViewer)}), своей очереди у панели нет.
     */
    private static OccurrenceContextResolveJob matchIrEngine;
    private static Table matchIrEngineTable;
    /** Поколение: {@link #refreshMatchTable} пересобирает строки — результаты старого Job отбрасываем. */
    private static long contextResolveGeneration;

    private static boolean isCurrentContextResolveGeneration(long generation)
    {
        synchronized (CONTEXT_RESOLVE_LOCK)
        {
            return generation == contextResolveGeneration;
        }
    }

    static void cancelMatchContextResolution()
    {
        synchronized (CONTEXT_RESOLVE_LOCK)
        {
            contextResolveGeneration++;
            if (contextResolveJob != null)
            {
                contextResolveJob.cancel();
                contextResolveJob = null;
            }
            contextResolveQueue = null;
            if (matchIrEngine != null)
                matchIrEngine.cancel();
        }
    }

    /**
     * Тёмно-зелёный цвет текста для колонок «Тип родителя»/«Подходит» «подходящей» строки — общий
     * с табличным режимом мастера рефакторинга ({@link BslOccurrenceContextResolver#suitableTextColor}).
     */
    /**
     * Кнопка-отбор «Только подходящие (N)» в тулбаре панели результатов поиска (тот же тулбар, куда
     * штатно попадают кнопки представления) — по образцу {@code BslReferenceSearchTableHook}.
     */
    private static void installMatchSuitableAction(Object activePage, TableViewer matchViewer)
    {
        if (!(Global.invoke(activePage, "getSite") instanceof org.eclipse.ui.part.IPageSite site)) //$NON-NLS-1$
            return;
        org.eclipse.ui.IActionBars bars = site.getActionBars();
        if (bars == null || bars.getToolBarManager() == null)
            return;
        cachedMatchToolBar = bars.getToolBarManager();
        matchSuitableActionAdded = false;
        Action suitableOnly = new Action("Только подходящие (0)", IAction.AS_CHECK_BOX) //$NON-NLS-1$
        {
            @Override
            public void run()
            {
                setMatchSuitableFilterActive(isChecked());
                updateMatchSuitableOnly();
            }
        };
        suitableOnly.setId(MATCH_SUITABLE_ONLY_ID);
        suitableOnly.setToolTipText(TooltipText.wrap(matchViewer.getTable(),
            "Скрыть вхождения с «Подходит» = «Нет» (строки «?» остаются — тип ещё не вычислен)" //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        cachedMatchSuitableOnlyAction = suitableOnly;
        cachedMatchSuitableOnlyItem = new ActionContributionItem(suitableOnly);
        cachedMatchSuitableOnlyItem.setMode(ActionContributionItem.MODE_FORCE_TEXT);
        updateMatchSuitableOnly();
    }

    /**
     * Добавляет/убирает кнопку «Только подходящие» в тулбаре (только для результатов «Найти ссылки» с
     * разобранным искомым), обновляет её подпись/счётчик/состояние.
     */
    private static void updateMatchSuitableOnly()
    {
        if (cachedMatchSuitableOnlyAction == null || cachedMatchToolBar == null)
            return;
        boolean available = cachedSought != null && cachedMatchTableViewer != null
            && cachedMatchTableViewer.getInput() instanceof List<?>;
        if (available && !matchSuitableActionAdded)
        {
            ToolBarContributionSupport.prepend(cachedMatchToolBar, cachedMatchSuitableOnlyItem,
                new Separator(MATCH_SUITABLE_ONLY_ID + ".sep")); //$NON-NLS-1$
            matchSuitableActionAdded = true;
        }
        else if (!available && matchSuitableActionAdded)
        {
            cachedMatchToolBar.remove(MATCH_SUITABLE_ONLY_ID);
            cachedMatchToolBar.remove(MATCH_SUITABLE_ONLY_ID + ".sep"); //$NON-NLS-1$
            matchSuitableActionAdded = false;
        }
        if (available)
        {
            int n = 0;
            for (Object row : (List<?>) cachedMatchTableViewer.getInput())
                if (row instanceof MatchRow r && BslOccurrenceContextResolver.isSuitableYes(r.suitable))
                    n++;
            cachedMatchSuitableOnlyAction.setText("Только подходящие (" + n + ")"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean filtered = isMatchSuitableFilterActive();
            if (cachedMatchSuitableOnlyAction.isChecked() != filtered)
                cachedMatchSuitableOnlyAction.setChecked(filtered);
        }
        cachedMatchToolBar.update(true);
        if (cachedMatchSuitableOnlyItem != null)
            cachedMatchSuitableOnlyItem.update();
    }

    /**
     * Отбор «Только подходящие» в таблице вхождений — отдельный {@link org.eclipse.jface.viewers.ViewerFilter}:
     * скрывает только «Подходит» = «Нет», строки «?» (тип родителя ещё не вычислен) остаются.
     */
    private static org.eclipse.jface.viewers.ViewerFilter matchSuitableFilter;

    private static void setMatchSuitableFilterActive(boolean active)
    {
        if (cachedMatchTableViewer == null || cachedMatchTableViewer.getTable().isDisposed())
            return;
        if (active)
        {
            if (matchSuitableFilter == null)
                matchSuitableFilter = new org.eclipse.jface.viewers.ViewerFilter()
                {
                    @Override
                    public boolean select(Viewer v, Object parent, Object element)
                    {
                        return !(element instanceof MatchRow row)
                            || !BslOccurrenceContextResolver.SUITABLE_NO.equals(matchSuitableCellValue(row));
                    }
                };
            if (!isMatchSuitableFilterActive())
                cachedMatchTableViewer.addFilter(matchSuitableFilter);
        }
        else if (matchSuitableFilter != null && isMatchSuitableFilterActive())
        {
            cachedMatchTableViewer.removeFilter(matchSuitableFilter);
        }
    }

    private static boolean isMatchSuitableFilterActive()
    {
        if (matchSuitableFilter == null || cachedMatchTableViewer == null
            || cachedMatchTableViewer.getTable().isDisposed())
            return false;
        for (org.eclipse.jface.viewers.ViewerFilter f : cachedMatchTableViewer.getFilters())
            if (f == matchSuitableFilter)
                return true;
        return false;
    }

    /** Значение колонки «Подходит» для строки — как его показывает {@code suitableCol}. */
    private static String matchSuitableCellValue(MatchRow row)
    {
        if (row == null || !row.needsContext() || cachedSought == null)
            return ""; //$NON-NLS-1$
        return row.suitable != null ? row.suitable : BslOccurrenceContextResolver.SUITABLE_UNKNOWN;
    }

    private static Color matchSuitableForeground(Object element, TableViewer matchViewer)
    {
        if (!(element instanceof MatchRow row) || !BslOccurrenceContextResolver.isSuitableYes(row.suitable))
            return null;
        Table table = matchViewer != null ? matchViewer.getTable() : null;
        return BslOccurrenceContextResolver.suitableTextColor(table != null ? table.getDisplay() : null);
    }

    // ================= Полнотекстовый догон ссылок (код мастера переименования) =================

    private static final String SEARCH_CORE_BUNDLE = "com._1c.g5.v8.dt.search.core"; //$NON-NLS-1$
    private static final String BSL_BM_UI_SUPPLIER =
        "com._1c.g5.v8.dt.bsl.bm.ui.refactoring.BslTextSearchRefactoringSupplier"; //$NON-NLS-1$
    private static volatile boolean fullTextAugmentRunning;
    private static Job fullTextAugmentJob;
    private static Object fullTextAugmentResult;
    /** Результат, в который уже опубликован полнотекстовый проход. */
    private static Object fullTextRowsResult;
    private static String fullTextRowsKey;
    private static int fullTextRowsGeneration = -1;

    /** Индикатор общего заголовка панели: все штатные виды поиска и полнотекстовый проход. */
    private static final class SearchViewProgress
    {
        private static final String KEY = "tormozit.searchViewProgress"; //$NON-NLS-1$
        private final IViewPart view;
        private final Composite content;
        private WaitSpinner spinner;

        SearchViewProgress(IViewPart view, Composite content)
        {
            this.view = view;
            this.content = content;
        }

        void tick()
        {
            if (content.isDisposed())
                return;
            update();
            content.getDisplay().timerExec(100, this::tick);
        }

        void update()
        {
            Object result = Global.getField(view, "fCurrentSearch"); //$NON-NLS-1$
            boolean running = result instanceof ISearchResult search
                && (NewSearchUI.isQueryRunning(search.getQuery())
                    || fullTextAugmentRunning && fullTextAugmentResult == result);
            if (Global.getField(view, "fCancelAction") instanceof IAction action) //$NON-NLS-1$
                action.setEnabled(running);
            if ((spinner == null || spinner.isDisposed()) && running
                && Global.getField(view, "fDescription") instanceof Link link && !link.isDisposed()) //$NON-NLS-1$
                spinner = WaitSpinner.attach(link, "Поиск ещё выполняется, результаты могут быть неполными"); //$NON-NLS-1$
            if (spinner != null && !spinner.isDisposed())
                spinner.setActive(running);
        }
    }

    private static boolean installSearchViewProgress(IViewPart view)
    {
        if (!(Global.getField(view, "fPageContent") instanceof Composite content) || content.isDisposed()) //$NON-NLS-1$
            return false;
        if (!(content.getData(SearchViewProgress.KEY) instanceof SearchViewProgress))
        {
            SearchViewProgress progress = new SearchViewProgress(view, content);
            content.setData(SearchViewProgress.KEY, progress);
            progress.tick();
        }
        return true;
    }

    private static void updateSearchViewProgress(IViewPart view)
    {
        if (view != null && Global.getField(view, "fPageContent") instanceof Composite content //$NON-NLS-1$
            && !content.isDisposed() && content.getData(SearchViewProgress.KEY) instanceof SearchViewProgress progress)
            progress.update();
    }

    /** Отмена отдельного полнотекстового прохода штатной кнопкой панели. */
    private static final class FullTextSearchProgress
    {
        private final IViewPart view;
        private final TreeViewer treeViewer;
        private final Object searchResult;
        private final Job job;
        private final int generation;
        private final IAction cancelAction;
        private final Listener stopListener;
        private final Listener disposeListener;

        FullTextSearchProgress(TreeViewer treeViewer, Object searchResult, Job job,
            String qualifiedName, int generation)
        {
            this.view = findSearchViewPart();
            this.treeViewer = treeViewer;
            this.searchResult = searchResult;
            this.job = job;
            this.generation = generation;
            this.cancelAction = view != null && Global.getField(view, "fCancelAction") instanceof IAction action //$NON-NLS-1$
                ? action : null;
            disposeListener = event -> job.cancel();
            stopListener = event -> {
                if (isCurrentResult() && event.widget != null
                    && event.widget.getData() instanceof ActionContributionItem item
                    && item.getAction() == cancelAction)
                {
                    // Остановка не должна снова запускать тот же проход при обновлении таблицы.
                    fullTextRowsResult = searchResult;
                    fullTextRowsKey = qualifiedName;
                    fullTextRowsGeneration = generation;
                    job.cancel();
                    event.type = SWT.None;
                }
            };
        }

        private boolean isCurrentResult()
        {
            return view != null && Global.getField(view, "fCurrentSearch") == searchResult; //$NON-NLS-1$
        }

        void start()
        {
            Display display = treeViewer.getTree().getDisplay();
            display.addFilter(SWT.Selection, stopListener);
            treeViewer.getTree().addListener(SWT.Dispose, disposeListener);
            job.addJobChangeListener(new JobChangeAdapter()
            {
                @Override
                public void done(IJobChangeEvent event)
                {
                    runOnUi(() -> finish(display));
                }
            });
            if (view != null)
            {
                installSearchViewProgress(view);
                updateSearchViewProgress(view);
            }
        }

        private void finish(Display display)
        {
            display.removeFilter(SWT.Selection, stopListener);
            if (fullTextAugmentJob == job)
            {
                fullTextAugmentJob = null;
                fullTextAugmentResult = null;
                fullTextAugmentRunning = false;
            }
            if (treeViewer.getTree().isDisposed() || view == null)
                return;
            treeViewer.getTree().removeListener(SWT.Dispose, disposeListener);
            updateSearchViewProgress(view);
            if (treeViewer.getInput() != searchResult || searchGeneration != generation)
                syncMatchTableToTree(treeViewer);
        }
    }

    /**
     * Полнотекстовые вхождения добавляются в штатный результат EDT через ISearchResultCollector.
     * Дерево, таблица, фильтры и счётчики используют одну модель совпадений.
     */
    private static void applyFullTextAugmentation(TreeViewer treeViewer, TableViewer matchViewer,
        List<MatchRow> rows)
    {
        if (searchQueryRunning || platformMemberTarget(treeViewer) != null || !isReferenceSearchResult(treeViewer))
            return;
        String qualifiedName = extractSearchedObjectQualifiedName(treeViewer);
        if (qualifiedName == null || qualifiedName.isBlank())
            return;
        Object searchResult = treeViewer.getInput();
        if (!(searchResult instanceof ISearchResultCollector collector))
            return;
        if (searchResult == fullTextRowsResult && qualifiedName.equals(fullTextRowsKey)
            && searchGeneration == fullTextRowsGeneration)
            return;
        if (fullTextAugmentRunning)
            return;
        IProject project = fullTextSearchProject(treeViewer, rows);
        if (project == null)
            return;
        String simpleName = new Path(qualifiedName.replace('.', '/')).lastSegment();
        int generation = searchGeneration;
        // Все штатные совпадения результата, а не строки таблицы: таблица показывает только
        // выделенный узел дерева, и до выделения она пуста — сверять дубли было бы не с чем.
        List<Object> nativeMatches = allMatchesOf(searchResult);
        fullTextAugmentRunning = true;
        Job job = new Job("Комфорт: полнотекстовые вхождения ссылок") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                try
                {
                    List<MatchRow> extra = collectFullTextRows(project, qualifiedName, simpleName,
                        new java.util.HashSet<>(), monitor);
                    if (monitor.isCanceled())
                        return Status.CANCEL_STATUS;
                    var manager = (IBmModelManager)
                        Global.getServiceByClass(IBmModelManager.class);
                    var model = manager != null ? manager.getModel(project) : null;
                    if (model == null)
                        throw new IllegalStateException("Не найдена модель проекта " + project.getName());
                    List<Match> matches = new ArrayList<>();
                    java.util.Set<String> offsets = new java.util.HashSet<>();
                    // Области штатных ссылок из индекса (BslReferenceMatch): ни смещения, ни номера
                    // строки у них нет — область узла ссылки в модуле вычисляем.
                    Map<String, List<int[]>> nativeRegions = new java.util.HashMap<>();
                    for (Object match : nativeMatches)
                    {
                        if (monitor.isCanceled())
                            return Status.CANCEL_STATUS;
                        if (match instanceof TextSearchFileMatch fileMatch)
                        {
                            if (fileMatch.getFile() != null)
                                offsets.add(fileMatch.getFile().getFullPath() + "@" + fileMatch.getFileOffset());
                            continue;
                        }
                        if (!(match instanceof BslReferenceMatch ref))
                            continue;
                        IFile file = bslReferenceMatchFile(ref);
                        int[] region = file != null && ref.getSourceURI() != null
                            ? BslOccurrenceContextResolver.referenceNodeRegion(file, ref.getSourceURI(),
                                ref.getReference(), ref.getIndexInList())
                            : null;
                        if (region != null)
                            nativeRegions.computeIfAbsent(file.getFullPath().toString(), k -> new ArrayList<>())
                                .add(region);
                    }
                    for (MatchRow row : extra)
                    {
                        if (monitor.isCanceled())
                            return Status.CANCEL_STATUS;
                        boolean byRegion = insideAnyRegion(
                            nativeRegions.get(row.file.getFullPath().toString()), row.directOffset);
                        if (byRegion)
                            continue;
                        if (!offsets.add(row.file.getFullPath() + "@" + row.directOffset))
                            continue;
                        matches.add(new TextSearchFileMatch(model, row.file, row.text,
                            Math.max(0, row.directHlStart), row.directLength, row.directOffset, row.lineNumber));
                    }
                    runOnUi(() -> {
                        if (monitor.isCanceled() || matchViewer.getTable().isDisposed() || treeViewer.getTree().isDisposed()
                            || treeViewer.getInput() != searchResult || searchGeneration != generation)
                        {
                            if (!treeViewer.getTree().isDisposed())
                                syncMatchTableToTree(treeViewer);
                            return;
                        }
                        // До события Added: обновление дерева не должно запустить тот же проход снова.
                        fullTextRowsResult = searchResult;
                        fullTextRowsKey = qualifiedName;
                        fullTextRowsGeneration = generation;
                        try
                        {
                            collector.addMatches(matches);
                        }
                        catch (RuntimeException | LinkageError error)
                        {
                            fullTextRowsResult = null;
                            return;
                        }
                        startFirstRootWatch(0);
                    });
                }
                catch (Exception | LinkageError e)
                {
                    return monitor.isCanceled() ? Status.CANCEL_STATUS : Status.OK_STATUS;
                }
                return Status.OK_STATUS;
            }
        };
        fullTextAugmentJob = job;
        fullTextAugmentResult = searchResult;
        new FullTextSearchProgress(treeViewer, searchResult, job, qualifiedName, generation).start();
        job.setSystem(true);
        job.schedule();
    }

    /** Все совпадения результата поиска EDT — по всем его элементам, независимо от выделения в дереве. */
    private static List<Object> allMatchesOf(Object searchResult)
    {
        List<Object> all = new ArrayList<>();
        if (!(Global.invoke(searchResult, "getElements") instanceof Iterable<?> elements)) //$NON-NLS-1$
            return all;
        for (Object element : elements)
        {
            if (Global.invoke(searchResult, "getMatches", element) instanceof Iterable<?> matches) //$NON-NLS-1$
            {
                for (Object match : matches)
                    all.add(match);
            }
        }
        return all;
    }

    /** Смещение попадает в одну из областей {@code [начало, начало + длина)} штатных ссылок. */
    private static boolean insideAnyRegion(List<int[]> regions, int offset)
    {
        if (regions == null || offset < 0)
            return false;
        for (int[] region : regions)
        {
            if (offset >= region[0] && offset < region[0] + Math.max(region[1], 1))
                return true;
        }
        return false;
    }

    private static IProject fullTextSearchProject(TreeViewer treeViewer, List<MatchRow> rows)
    {
        for (MatchRow r : rows)
            if (r.file != null && r.file.getProject() != null)
                return r.file.getProject();
        Object query = Global.invoke(treeViewer.getInput(), "getQuery"); //$NON-NLS-1$
        Object input = query != null ? Global.getField(query, "searchInput") : null; //$NON-NLS-1$
        Object p = input != null ? Global.invoke(input, "getProject") : null; //$NON-NLS-1$
        return p instanceof IProject ip ? ip : null;
    }

    /**
     * Полностью повторяет полнотекстовый проход мастера переименования: {@code TextSearchRefactoringParticipant}
     * (та же цепочка getSearchStrings → TextSearcher → filterSearchResult → createChanges со ВСЕЙ его
     * фильтрацией — граница слова, валидация комментариев и т.п.), затем координаты вхождений берутся
     * из полученных {@code Change}.
     */
    private static List<MatchRow> collectFullTextRows(IProject project, String qualifiedName, String simpleName,
        java.util.Set<String> existingKeys, IProgressMonitor monitor) throws Exception
    {
        List<MatchRow> result = new ArrayList<>();
        Bundle searchCore = Platform.getBundle(SEARCH_CORE_BUNDLE);
        Bundle bslBmUi = Platform.getBundle("com._1c.g5.v8.dt.bsl.bm.ui"); //$NON-NLS-1$
        if (searchCore == null || bslBmUi == null)
            return result;
        IV8ProjectManager pm = (IV8ProjectManager) Global.getServiceByClass(IV8ProjectManager.class);
        IV8Project v8 = pm != null ? pm.getProject(project) : null;
        EObject target = v8 != null ? GoToDefinition.resolveEObjectByQualifiedName(qualifiedName, v8) : null;
        if (target == null)
            return result;
        Object rsp = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(URI.createURI("comfort.bsl")); //$NON-NLS-1$
        Object supplier = rsp != null
            ? Global.invoke(rsp, "get", bslBmUi.loadClass(BSL_BM_UI_SUPPLIER)) : null; //$NON-NLS-1$
        Object factory = rsp != null ? Global.invoke(rsp, "get", searchCore.loadClass( //$NON-NLS-1$
            "com._1c.g5.v8.dt.search.core.refactoring.TextSearchRefactoringParticipantFactory")) : null; //$NON-NLS-1$
        if (supplier == null || factory == null)
            return result;
        Object participant = Global.invoke(factory, "create", simpleName, target, supplier); //$NON-NLS-1$
        if (participant == null)
            return result;
        Object scope = buildFullTextScope(searchCore, participant, project);
        Object changesObj = Global.invoke(participant, "createRefactoringChange", //$NON-NLS-1$
            new NullChange(), simpleName, scope, monitor);
        if (!(changesObj instanceof java.util.Collection<?> changes))
            return result;
        List<Object> leaves = new ArrayList<>();
        for (Object c : changes)
            flattenChanges(c, leaves);
        Map<Object, String> contentCache = new java.util.HashMap<>();
        for (Object ch : leaves)
        {
            if (monitor.isCanceled())
                break;
            if (!(ch instanceof TextEditBasedChange tebc)
                || ch.getClass().getSimpleName().contains("BmObjectTextContentChange")) //$NON-NLS-1$
                continue;
            IFile file = changeFile(tebc);
            if (file == null || !BslModuleMethodResolver.isBslModule(file))
                continue;
            String content = changeContent(tebc, file, contentCache);
            if (content == null)
                continue;
            List<TextEdit> leafEdits = new ArrayList<>();
            collectLeafEdits(Global.invoke(ch, "getEdit"), leafEdits); //$NON-NLS-1$
            for (TextEdit e : leafEdits)
            {
                MatchRow row = buildFullTextRowAt(file, content, e.getOffset(), simpleName);
                if (row == null)
                    continue;
                if (!existingKeys.add(file.getFullPath() + "@" + row.directOffset)) //$NON-NLS-1$
                    continue;
                result.add(row);
            }
        }
        return result;
    }

    private static void flattenChanges(Object change, List<Object> out)
    {
        if (change == null)
            return;
        Object children = Global.invoke(change, "getChildren"); //$NON-NLS-1$
        if (children instanceof Object[] arr && arr.length > 0)
        {
            for (Object c : arr)
                flattenChanges(c, out);
            return;
        }
        out.add(change);
    }

    private static void collectLeafEdits(Object edit, List<TextEdit> out)
    {
        if (!(edit instanceof TextEdit te))
            return;
        if (te instanceof MultiTextEdit)
        {
            for (TextEdit child : te.getChildren())
                collectLeafEdits(child, out);
            return;
        }
        out.add(te);
    }

    private static IFile changeFile(Object change)
    {
        Object modified = Global.invoke(change, "getModifiedElement"); //$NON-NLS-1$
        if (modified instanceof IFile f)
            return f;
        if (Global.invoke(modified, "getFile_") instanceof IFile hf) //$NON-NLS-1$
            return hf;
        Object viaGetFile = Global.invoke(change, "getFile"); //$NON-NLS-1$
        return viaGetFile instanceof IFile f2 ? f2 : null;
    }

    private static String changeContent(Object change, IFile file, Map<Object, String> cache)
    {
        return cache.computeIfAbsent(file, f -> {
            try
            {
                Object c = Global.invoke(change, "getCurrentContent", new NullProgressMonitor()); //$NON-NLS-1$
                if (c instanceof String s && !s.isEmpty())
                    return s;
            }
            catch (RuntimeException ignored)
            {
            }
            return BslModuleMethodResolver.moduleText(file);
        });
    }

    /** Область поиска для {@code TextSearchRefactoringParticipant} — как у штатных задач сбора ссылок. */
    private static Object buildFullTextScope(Bundle bundle, Object participant, IProject project) throws Exception
    {
        Object scope = Global.newInstance(
            bundle.loadClass("com._1c.g5.v8.dt.search.core.TextSearchScopeSettings")); //$NON-NLS-1$
        Class<?> searchFor = bundle.loadClass("com._1c.g5.v8.dt.search.core.SearchFor"); //$NON-NLS-1$
        Class<?> searchIn = bundle.loadClass("com._1c.g5.v8.dt.search.core.SearchIn"); //$NON-NLS-1$
        Global.invoke(scope, "addSearchFor", //$NON-NLS-1$
            java.util.Arrays.asList(searchFor.getEnumConstants()));
        Global.invoke(scope, "addSearchIn", //$NON-NLS-1$
            java.util.Arrays.asList(searchIn.getEnumConstants()));
        Global.invoke(scope, "addSearchScope", //$NON-NLS-1$
            java.util.Arrays.asList(bundle.loadClass("com._1c.g5.v8.dt.search.core.SearchScope").getEnumConstants())); //$NON-NLS-1$
        Object projects = Global.invoke(participant, "getProjects", project); //$NON-NLS-1$
        Global.invoke(scope, "addProjects", //$NON-NLS-1$
            projects instanceof java.util.Collection ? projects : java.util.List.of(project));
        return scope;
    }

    private static boolean isIdentChar(char c)
    {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /**
     * Срезает хвостовой сегмент вида модуля ({@code МодульМенеджера}, {@code МодульОбъекта},
     * {@code Модуль}, {@code МодульФормы} …) — в колонке «Путь» нужен объект метаданных
     * ({@code Справочник.Валюты}), а не файл модуля. {@code Форма.<имя>} перед модулем формы
     * остаётся.
     */
    private static String stripModuleKindSuffix(String path)
    {
        if (path == null || path.isEmpty())
            return path;
        int dot = path.lastIndexOf('.');
        if (dot < 0)
            return path;
        String last = path.substring(dot + 1);
        return last.startsWith("Модуль") ? path.substring(0, dot) : path; //$NON-NLS-1$
    }

    /**
     * Вхождение по смещению из {@code Change} рефакторинга → синтетическая строка таблицы.
     * Рефакторинг уже отфильтровал ложные — здесь только строим строку и защищаемся от границы слова.
     */
    private static MatchRow buildFullTextRowAt(IFile file, String content, int fileOffset, String simpleName)
    {
        if (content == null || fileOffset < 0 || fileOffset >= content.length())
            return null;
        if (simpleName != null && !simpleName.isEmpty())
        {
            if (!content.regionMatches(true, fileOffset, simpleName, 0,
                Math.min(simpleName.length(), content.length() - fileOffset)))
            {
                // смещение правки может указывать не на имя (перед точкой и т.п.) — ищем имя рядом
                int at = content.indexOf(simpleName, Math.max(0, fileOffset - 2));
                if (at < 0 || at > fileOffset + simpleName.length())
                    return null;
                fileOffset = at;
            }
            int wordEnd = fileOffset + simpleName.length();
            if ((fileOffset > 0 && isIdentChar(content.charAt(fileOffset - 1)))
                || (wordEnd < content.length() && isIdentChar(content.charAt(wordEnd))))
                return null;
        }
        int hlLength = simpleName != null ? simpleName.length() : 1;
        long line = 1 + (int) content.substring(0, fileOffset).chars().filter(c -> c == '\n').count();
        int lineStart = content.lastIndexOf('\n', Math.max(fileOffset - 1, 0)) + 1;
        int lineEnd = content.indexOf('\n', fileOffset);
        if (lineEnd < 0)
            lineEnd = content.length();
        String rawLine = content.substring(lineStart, lineEnd);
        int lead = rawLine.length() - rawLine.stripLeading().length();
        String lineText = rawLine.strip();
        int hlInLine = fileOffset - lineStart - lead;
        String path = stripModuleKindSuffix(canonicalizeMdPath(modulePathFromFile(file)));
        MatchRow row = new MatchRow(path != null && !path.isEmpty() ? path : file.getName(), "", line, //$NON-NLS-1$
            new StyledString(lineText), file, null, moduleKindSegment(null, file), null, null, -1);
        row.directOffset = fileOffset;
        row.directLength = Math.max(hlLength, 0);
        row.syntaxKind = BslOccurrenceContextResolver.syntaxKind(content, fileOffset, hlLength);
        if (hlLength > 0 && hlInLine >= 0 && hlInLine + hlLength <= lineText.length())
        {
            row.directHlStart = hlInLine;
            row.directHlLen = hlLength;
        }
        return row;
    }

    /**
     * «Тип родителя» через приложение ИР для вхождений, которым модель типа не дала (строковые
     * литералы, параметры с типом только в doc-комментарии и т.п.).
     *
     * <p>Логика — <b>та же самая</b>, что в мастере рефакторинга: очередь ведёт общий движок
     * {@link OccurrenceContextResolveJob} ({@link OccurrenceContextResolveJob#startIrPassOnly}).
     * Видимые строки считаются первыми, остальные ждут прокрутки, недоступный ИР строку не теряет.
     * Своей очереди и своих флажков «уже пробовали» здесь нет — именно они и приводили к тому, что
     * строка, попавшая в проход до подключения ИР, оставалась без типа навсегда.
     */
    private static void scheduleVisibleLiteralIrTypes(TableViewer matchViewer)
    {
        if (searchQueryRunning || cachedSought == null)
            return;
        Table table = matchViewer.getTable();
        if (table == null || table.isDisposed())
            return;
        List<MatchRow> pending = new ArrayList<>();
        for (Object element : matchRowsOf(matchViewer))
        {
            // ИР зовём для ЛЮБОЙ строки, у которой модель не дала тип родителя (пусто/«?») и
            // «Подходит» ещё не «Да» — не только для литералов. Так закрываются обращения по коду с
            // параметром, типизированным doc-комментарием, и т.п.
            if (element instanceof MatchRow row && row.needsContext() && row.contextOffset >= 0
                && (row.parentType == null || row.parentType.isEmpty())
                && !BslOccurrenceContextResolver.isSuitableYes(row.suitable))
                pending.add(row);
        }
        if (pending.isEmpty())
            return;
        matchIrEngine(matchViewer).startIrPassOnly(pending);
    }

    /** Строки таблицы результатов (её вход — список {@link MatchRow}). */
    private static List<?> matchRowsOf(TableViewer matchViewer)
    {
        return matchViewer.getInput() instanceof List<?> list ? list : List.of();
    }

    /**
     * Движок прохода ИР для таблицы результатов — общий с мастером рефакторинга. Быстрый проход и
     * «Тип родителя» по модели у панели свои, поэтому движку отдаётся только проход ИР.
     */
    private static OccurrenceContextResolveJob matchIrEngine(TableViewer matchViewer)
    {
        Table table = matchViewer.getTable();
        if (matchIrEngine != null && matchIrEngineTable == table && !table.isDisposed())
            return matchIrEngine;
        OccurrenceContextResolveJob engine =
            new OccurrenceContextResolveJob(table, matchViewer, null, "", Integer.MAX_VALUE, null); //$NON-NLS-1$
        engine.setIrParentTypeResolver(BslOccurrenceContextResolver::parentTypeViaIr);
        engine.setRowsPublishedCallback(batch -> updateMatchSuitableOnly());
        engine.trackViewportScrolling();
        matchIrEngine = engine;
        matchIrEngineTable = table;
        return engine;
    }

    private static void scheduleMatchContextResolution(TableViewer matchViewer, List<MatchRow> rows)
    {
        // Во время потокового поиска строки пересобираются постоянно — модель ради каждой пересборки
        // не поднимаем; после завершения поиска расчёт запускает onSearchFinished.
        if (searchQueryRunning)
            return;
        LinkedHashMap<IFile, List<MatchRow>> byFile = new LinkedHashMap<>();
        for (MatchRow row : rows)
        {
            if (row.parent != null || !row.needsContext())
                continue;
            byFile.computeIfAbsent(row.file, f -> new ArrayList<>()).add(row);
        }
        if (byFile.isEmpty())
        {
            cancelMatchContextResolution();
            updateMatchParentTypeProgress(0, 0);
            return;
        }
        MatchContextQueue queue = new MatchContextQueue(byFile.values(),
            OccurrenceContextResolveJob.visibleRows(matchViewer.getTable(), MatchRow.class));
        synchronized (CONTEXT_RESOLVE_LOCK)
        {
            contextResolveGeneration++;
            long generation = contextResolveGeneration;
            if (contextResolveJob != null)
                contextResolveJob.cancel();
            contextResolveQueue = queue;
            contextResolveJob = startMatchContextResolveJob(matchViewer, queue, generation);
        }
    }

    private static void updateMatchContextViewport(TableViewer matchViewer)
    {
        MatchContextQueue queue = contextResolveQueue;
        if (queue != null && matchViewer == cachedMatchTableViewer)
            queue.visible = OccurrenceContextResolveJob.visibleRows(matchViewer.getTable(), MatchRow.class);
    }

    private static final class MatchContextQueue
    {
        private final LinkedHashSet<MatchRow> pending = new LinkedHashSet<>();
        private volatile List<MatchRow> visible;

        MatchContextQueue(java.util.Collection<List<MatchRow>> byFile, List<MatchRow> visible)
        {
            byFile.forEach(pending::addAll);
            this.visible = visible;
        }

        MatchRow poll()
        {
            for (MatchRow row : visible)
                if (pending.remove(row))
                    return row;
            var remaining = pending.iterator();
            if (!remaining.hasNext())
                return null;
            MatchRow row = remaining.next();
            remaining.remove();
            return row;
        }
    }

    private static Job startMatchContextResolveJob(TableViewer matchViewer, MatchContextQueue queue, long generation)
    {
        int total = queue.pending.size();
        BslOccurrenceContextResolver.Sought sought = cachedSought;
        Job job = new Job("Комфорт: контекст вхождений для колонки «Тип родителя»") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                int done = 0;
                runOnUi(() -> updateMatchParentTypeProgress(0, total));
                try
                {
                    IFile file = null;
                    String content = null;
                    List<MatchRow> updated = new ArrayList<>();
                    for (MatchRow row = queue.poll(); row != null;)
                    {
                        if (monitor.isCanceled() || !isCurrentContextResolveGeneration(generation))
                            return Status.CANCEL_STATUS;
                        if (!row.file.equals(file))
                        {
                            file = row.file;
                            content = BslModuleMethodResolver.moduleText(file);
                        }
                        resolveMatchContextRow(row, content, sought);
                        updated.add(row);
                        int doneNow = ++done;
                        MatchRow next = queue.poll();
                        List<MatchRow> visible = queue.visible;
                        if (next == null || !file.equals(next.file) || visible.contains(row) && !visible.contains(next))
                        {
                            List<MatchRow> batch = List.copyOf(updated);
                            updated.clear();
                            runOnUi(() -> applyMatchContextBatch(matchViewer, batch, doneNow, total, generation));
                        }
                        else if (doneNow % PARENT_TYPE_PROGRESS_STEP == 0)
                            runOnUi(() -> updateMatchParentTypeProgress(doneNow, total));
                        row = next;
                    }
                    return Status.OK_STATUS;
                }
                finally
                {
                    // Проход завершился (или его прервали) — счётчик в заголовке не оставляем висеть.
                    // Если проход вытеснен новым, заголовком распоряжается уже он.
                    if (isCurrentContextResolveGeneration(generation))
                        runOnUi(() -> {
                            synchronized (CONTEXT_RESOLVE_LOCK)
                            {
                                if (generation == contextResolveGeneration)
                                {
                                    contextResolveQueue = null;
                                    contextResolveJob = null;
                                    updateMatchParentTypeProgress(total, total);
                                }
                            }
                        });
                }
            }
        };
        job.setSystem(true);
        job.schedule();
        return job;
    }

    private static void resolveMatchContextRow(MatchRow row, String content, BslOccurrenceContextResolver.Sought sought)
    {
        int[] region = row.directOffset >= 0
            ? new int[] {row.directOffset, row.directLength}
            : BslOccurrenceContextResolver.referenceNodeRegion(row.file, row.sourceUri,
                row.sourceReference, row.sourceIndexInList);
        if (region == null || content == null)
        {
            row.parent = ""; //$NON-NLS-1$
            row.syntaxKind = ""; //$NON-NLS-1$
            row.parentType = ""; //$NON-NLS-1$
            row.suitable = ""; //$NON-NLS-1$
            return;
        }
        int offset = region[0];
        int length = region[1];
        row.contextOffset = offset;
        row.contextLength = length;
        row.syntaxKind = BslOccurrenceContextResolver.syntaxKind(content, offset, length);
        if (row.categoryOnly)
        {
            row.parent = ""; //$NON-NLS-1$
            row.parentType = ""; //$NON-NLS-1$
            row.suitable = ""; //$NON-NLS-1$
            return;
        }
        row.parent = BslOccurrenceContextResolver.parentText(content, offset);
        // Комментарии и строковые литералы модели не принадлежат — типа родителя у них нет.
        if (BslOccurrenceContextResolver.KIND_COMMENT.equals(row.syntaxKind)
            || BslOccurrenceContextResolver.KIND_LITERAL.equals(row.syntaxKind))
        {
            row.parentType = ""; //$NON-NLS-1$
            if (BslOccurrenceContextResolver.KIND_LITERAL.equals(row.syntaxKind))
            {
                String occName = offset >= 0 && offset + Math.max(length, 0) <= content.length()
                    ? content.substring(offset, offset + Math.max(length, 0)) : ""; //$NON-NLS-1$
                row.suitable = BslOccurrenceContextResolver.suitabilityByLiteralParent(
                    sought, row.parent, occName);
            }
            else
            {
                row.suitable = ""; //$NON-NLS-1$
            }
            return;
        }
        row.parentType = BslOccurrenceContextResolver.parentType(row.file, content, offset);
        row.suitable = BslOccurrenceContextResolver.suitabilityByType(sought, row.parentType);
    }

    private static void applyMatchContextBatch(TableViewer matchViewer, List<MatchRow> updated, int done,
            int total, long generation)
    {
        if (!isCurrentContextResolveGeneration(generation) || updated.isEmpty())
            return;
        Table table = matchViewer.getTable();
        if (table == null || table.isDisposed())
            return;
        matchViewer.update(updated.toArray(), null);
        updateMatchParentTypeProgress(done, total);
        updateMatchSuitableOnly();
        // Литеральные вхождения в поле зрения: «Тип родителя» — у подключённого ИР.
        scheduleVisibleLiteralIrTypes(matchViewer);
        // Строки создаются в порядке элементов EDT, а сортировка по «Свойству»/строке становится
        // осмысленной только когда фон дозаполнил метод/строку/тип — переупорядочиваем целиком по
        // завершении прохода (update(...,null) сам строки не переставляет).
        if (done >= total)
            resortMatchTable(matchViewer);
    }

    /** Полная пересортировка таблицы вхождений — после фонового дозаполнения колонок. */
    private static void resortMatchTable(TableViewer matchViewer)
    {
        if (searchQueryRunning)
            return;
        Table table = matchViewer.getTable();
        if (table != null && !table.isDisposed())
            updateMatchTableInBulk(matchViewer, () -> matchViewer.refresh(false));
    }

    /** Счётчик обработанных вхождений в заголовке колонки «Тип родителя» (окно поиска не модальное, но
     *  отдельного индикатора у нашей таблицы нет — как в табличном режиме рефакторинга). */
    private static void updateMatchParentTypeProgress(int done, int total)
    {
        TableColumn column = cachedMatchParentTypeColumn;
        if (column == null || column.isDisposed())
            return;
        column.setText(done >= total ? MATCH_PARENT_TYPE_TITLE
            : MATCH_PARENT_TYPE_TITLE + " (" + done + "/" + total + ")"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    /**
     * Открытие вхождения (двойной клик / Enter) — переиспользует штатную логику диспетчеризации
     * по типу {@code Match} (TextSearchModelMatch/TextSearchFileMatch/BmObjectMatch/...):
     * {@code ConfigurationSearchViewPage.handleOpen(OpenEvent)} (приватный метод; тот же, что штатно
     * вызывается для дерева и штатной таблицы через {@code OpenAndLinkWithEditorHelper.create(...)}
     * — найдено декомпиляцией). Так открытие не дублируется по типам совпадений отдельным кодом.
     */
    private static void installMatchTableOpenSupport(TableViewer matchViewer, Object activePage,
            IWorkbenchPage workbenchPage)
    {
        Table table = matchViewer.getTable();
        Runnable openSelected = () -> {
            IStructuredSelection selection = matchViewer.getStructuredSelection();
            if (selection.isEmpty())
                return;
            // Синтетическая (полнотекстовая) строка штатного tableItem не имеет — открываем сами.
            if (selection.size() == 1 && selection.getFirstElement() instanceof MatchRow synthetic
                && synthetic.tableItem == null && synthetic.directOffset >= 0 && synthetic.file != null)
            {
                openSyntheticMatch(synthetic, workbenchPage);
                return;
            }
            List<Object> tableItems = new ArrayList<>();
            for (Object element : selection.toList())
                if (element instanceof MatchRow row && row.tableItem != null)
                    tableItems.add(row.tableItem);
            if (tableItems.isEmpty())
                return;
            if (tableItems.size() == 1 && openDcsMatch(tableItems.get(0), workbenchPage))
                return;
            org.eclipse.jface.viewers.OpenEvent openEvent = new org.eclipse.jface.viewers.OpenEvent(
                matchViewer, new StructuredSelection(tableItems));
            // ConfigurationSearchViewPage имеет ДВЕ перегрузки handleOpen (OpenEvent и IMatchItem,
            // обе с 1 аргументом) — Global.invoke(name, argc) их не различает и может молча
            // (без исключения наружу) попасть не в ту, поэтому здесь — явный тип параметра.
            try
            {
                java.lang.reflect.Method m = activePage.getClass()
                    .getDeclaredMethod("handleOpen", org.eclipse.jface.viewers.OpenEvent.class); //$NON-NLS-1$
                m.setAccessible(true);
                m.invoke(activePage, openEvent);
                scheduleLeftmostScrollForOpenedMatch(workbenchPage, 0);
            }
            catch (Exception e)
            {
                log("installMatchTableOpenSupport: handleOpen failed: " + e); //$NON-NLS-1$
            }
        };

        matchViewer.addDoubleClickListener(event -> {
            if (ComfortSettings.isReplaceListFiltersEnabled())
                openSelected.run();
        });
        table.addListener(SWT.KeyDown, event -> {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            if (event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR)
                openSelected.run();
        });
    }

    /**
     * Открывает файл синтетической (полнотекстовой) строки и выделяет в нём само вхождение.
     * Смещение {@link MatchRow#directOffset} — от начала файла модуля, ровно того текста, по
     * которому вхождение и нашлось, поэтому годится для {@code selectAndReveal} без пересчёта.
     *
     * <p>Для BSL-модуля используется {@link GoToDefinition#openBslModuleAtOffset}.
     *
     * <p>Xtext-редактор после открытия ещё догоняет разбор и успевает сбросить выделение —
     * поэтому для не-модульных файлов выделяем повторно с задержкой; у granular-редактора модуля
     * это уже учтено внутри {@code openBslModuleAtOffset}.
     */
    private static void openSyntheticMatch(MatchRow row, IWorkbenchPage page)
    {
        openFileMatch(row.file, row.directOffset, row.directLength, page);
    }

    /** Открывает файл и выделяет в нём диапазон текста; не {@code private} — и для ошибок орфографии (#757). */
    static void openFileMatch(IFile file, int offset, int length, IWorkbenchPage page)
    {
        if (page == null || file == null)
            return;
        try
        {
            if ("bsl".equalsIgnoreCase(file.getFileExtension())) //$NON-NLS-1$
            {
                Shell shell = page.getWorkbenchWindow() != null ? page.getWorkbenchWindow().getShell() : null;
                if (!GoToDefinition.openBslModuleAtOffset(file, offset, length, page, shell))
                    log("openFileMatch: не удалось открыть модуль " + file.getFullPath()); //$NON-NLS-1$
                return;
            }
            IEditorPart editor = org.eclipse.ui.ide.IDE.openEditor(page, file, true);
            if (editor == null)
                return;
            Global.markNavigationLocation(editor);
            revealSyntheticMatch(editor, offset, length, 0);
        }
        catch (Exception e)
        {
            log("openSyntheticMatch: " + e); //$NON-NLS-1$
        }
    }

    private static void revealSyntheticMatch(IEditorPart editor, int offset, int length, int attempt)
    {
        ITextEditor textEditor = editor instanceof ITextEditor te ? te : editor.getAdapter(ITextEditor.class);
        if (textEditor == null || editor.getSite() == null || editor.getSite().getShell() == null
            || editor.getSite().getShell().isDisposed())
            return;
        textEditor.selectAndReveal(offset, Math.max(length, 0));
        if (attempt < 2)
            editor.getSite().getShell().getDisplay().timerExec(attempt == 0 ? 120 : 400,
                () -> revealSyntheticMatch(editor, offset, length, attempt + 1));
    }

    /**
     * Двойной клик по вхождению внутри схемы компоновки данных (СКД): открывает редактор
     * МД-объекта, содержащего схему (см. {@link GoToDefinition#openMdObjectViaOpenHelper}),
     * и переходит к найденному варианту настроек в дереве вариантов на встроенной странице
     * «Настройки» DCS-редактора; для вхождения в представлении варианта сразу выделяет
     * нужную колонку ({@code Variants.TITLE_COL_INDEX} — доступ рефлексией, пакет не экспортирован).
     *
     * <p>Переключение самой верхней вкладки редактора СКД («Наборы данных»/«Настройки»/…)
     * публичным API не управляется — {@code DataCompositionSchemaEditor} не хранит свой
     * {@code CTabFolder} в поле (найдено декомпиляцией). Если встроенный DCS-редактор
     * откроется не на вкладке «Настройки», нужный вариант в дереве вариантов всё равно уже
     * будет выделен — переключение вкладки вручную.
     *
     * @return {@code true}, если открытие/навигация обработаны здесь — штатный
     *         {@code handleOpen} для этого вхождения вызывать не нужно
     */
    private static boolean openDcsMatch(Object tableItem, IWorkbenchPage workbenchPage)
    {
        try
        {
            Object matchObj = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
            if (SuppressionReferencesSearch.openMatch(matchObj))
                return true;
            // Справочная информация: штатный handleOpen открывает владельца (журнал/справочник…),
            // а нужен MdHelpContentEditor — тот же вызов, что OpenMdHelpContentAction:
            // OpenHelper.openEditor(mdObject, helpFeature).
            if (openHelpContentMatch(matchObj, workbenchPage))
                return true;
            if (!(matchObj instanceof TextSearchModelMatch match))
            {
                // BmReferenceMatch («Найти ссылки на объект») внутри формы: штатный handleOpen
                // открывает форму, но не выделяет элемент (декомпиляция: штатно зовёт 3-arg
                // OpenHelper.openEditor(EObject, feature, ISelection) с глубоко вложенным
                // getSource() — выделение в дерево формы не форвардит). Находим ближайший
                // предок-реквизит/команду/параметр/элемент формы и открываем ПОДТВЕРЖДЁННО рабочим
                // способом — OpenHelper.openEditor(EObject), 1-arg, без feature (см.
                // GoToDefinition#openTopLevelFormElement; тот же вызов, что и у уже существующего
                // CompareConfigOpenObjectHandler.openInEditor() для дерева сравнения).
                if (matchObj instanceof BmReferenceMatch)
                {
                    EObject leaf = resolveMatchLeaf(matchObj);
                    List<String> typeTargets = compositeTypeDialogTargets(matchObj, leaf);
                    if (openMdObjectTypeDialogMatch(leaf, workbenchPage, typeTargets))
                        return true;
                    if (openContentMatch(matchObj, leaf, workbenchPage))
                        return true;
                    if (leaf != null && isInsideForm(leaf))
                    {
                        if (openFormReference(leaf, workbenchPage, resolveMatchFeature(matchObj), typeTargets))
                            return true;
                    }
                    // Обычный реквизит/измерение/ресурс объекта (не форма/СКД/табл. документ).
                    // Вложенные leaf (Синоним.ru / Подсказка.ru) — см. openNestedMdObjectMemberMatch;
                    // совпадение прямо по реквизиту (Комментарий) — штатный handleOpen + фокус поля.
                    else if (leaf != null && isInsideMdObjectMember(leaf))
                    {
                        if (openNestedMdObjectMemberMatch(leaf, workbenchPage, resolveMatchFeature(matchObj),
                            typeTargets))
                            return true;
                        try
                        {
                            workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
                        }
                        catch (Exception e)
                        {
                        }
                        PropertyFieldFocus.schedule(workbenchPage, leaf, resolveMatchFeature(matchObj),
                            typeTargets);
                    }
                }
                return false;
            }
            return openTextModelMatch(match, workbenchPage);
        }
        catch (Throwable t)
        {
            return false;
        }
        finally
        {
            PropertyFieldFocus.clearPendingMatchRange();
        }
    }

    /**
     * Открывает вхождение в свойстве модели так же, как строку результатов поиска по конфигурации:
     * сначала свои переходы ({@link #openTextModelMatch}), затем штатное открытие EDT. Для списков
     * вне панели поиска по конфигурации (ошибки орфографии, issue #757), где штатной страницы с
     * её {@code handleOpen} нет.
     */
    static void openModelMatch(TextSearchModelMatch match, IWorkbenchPage workbenchPage)
    {
        if (match == null || workbenchPage == null || openTextModelMatch(match, workbenchPage))
            return;
        try
        {
            // Ветка TextSearchModelMatch штатного ConfigurationSearchViewPage.handleOpen(IMatchItem);
            // табличный документ до неё не доходит — его открывает openTextModelMatch.
            Optional<?> matched = match.resolveMatchObject();
            if (matched.isPresent() && matched.get() instanceof EObject object)
                new OpenHelper(workbenchPage).openEditor(object, match.getFeature());
        }
        catch (Exception e)
        {
            log("openModelMatch: " + e); //$NON-NLS-1$
        }
    }

    /**
     * Свои переходы к вхождению в свойстве модели.
     *
     * @return {@code true}, если открытие обработано здесь; {@code false} — нужно штатное открытие
     *         EDT (фокус поля панели «Свойства» или выделение в поле редактора уже запланированы)
     */
    private static boolean openTextModelMatch(TextSearchModelMatch match, IWorkbenchPage workbenchPage)
    {
        try
        {
            Optional<?> matchedOpt = match.resolveMatchObject();
            if (matchedOpt.isEmpty() || !(matchedOpt.get() instanceof EObject matchedObject))
            {
                return false;
            }
            PropertyFieldFocus.setPendingMatchRange(match.getTextOffset(), match.getTextLength());
            boolean insideDcs = isInsideDataCompositionSchema(matchedObject);
            boolean insideSpreadsheet = isInsideSpreadsheetDocument(matchedObject);
            // Текст запроса динамического списка (DynamicListExtInfo.queryText) намеренно НЕ
            // обрабатывается отдельно — попытки открыть DynamicListQueryDialog (и рефлексией, и
            // через клик по реальной AEF-ссылке) не смогли надёжно дать одновременно рабочее
            // открытие/выделение И редактируемый диалог; штатная обработка EDT (return false ниже)
            // хотя бы стабильно открывает форму и выделяет реквизит.
            if (!insideDcs && !insideSpreadsheet)
            {
                // Вложенное свойство реквизита МД (Синоним.ru / Подсказка.ru / Тип.Типы…): штатный
                // handleOpen → OpenHelper.openEditor(leaf, feature) поднимается до MdObject с
                // feature=attributes и selection=leaf (не реквизит) — редактор кратко выделяет
                // реквизит, затем активирует группу «Реквизиты». Для плоских свойств самого
                // реквизита (Комментарий) leaf уже BasicFeature — штатный путь корректен.
                List<String> typeTargets = compositeTypeDialogTargets(match, matchedObject);
                if (openMdObjectTypeDialogMatch(matchedObject, workbenchPage, typeTargets))
                    return true;
                if (openContentMatch(match, matchedObject, workbenchPage))
                    return true;
                if (openNestedMdObjectMemberMatch(matchedObject, workbenchPage, match.getFeature(),
                    typeTargets))
                    return true;
                if (openChildFormPropertyMatch(matchedObject, workbenchPage, match.getFeature(),
                    typeTargets))
                    return true;
                // Передаём цель до открытия формы: первая отрисовка дерева уже с нужной строкой.
                // Штатный handleOpen после этого не нужен — он повторил бы открытие и переход.
                if (isInsideForm(matchedObject)
                    && FormEditorHook.openFormElement(workbenchPage, matchedObject) != null)
                {
                    try
                    {
                        workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
                    }
                    catch (Exception e)
                    {
                        log("openFormElement: showView failed: " + e); //$NON-NLS-1$
                    }
                    PropertyFieldFocus.schedule(workbenchPage, matchedObject, match.getFeature(), typeTargets);
                    return true;
                }
                // Сюда же попадают собственные свойства общей формы («Имя», «Синоним»): её
                // владелец — конфигурация, отдельного перехода (openChildFormPropertyMatch) для
                // неё нет, а поле панели у неё есть — см. PropertyFieldFocus.hasPanelOwner.
                boolean panelTarget = isInsideForm(matchedObject) || isInsideMdObjectMember(matchedObject)
                    || PropertyFieldFocus.hasPanelOwner(matchedObject);
                if (panelTarget)
                {
                    try
                    {
                        workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
                    }
                    catch (Exception e)
                    {
                    }
                }
                // Доводим до конкретного поля панели (см. PropertyFieldFocus) — и для реквизита
                // МД-объекта, и для элемента формы: у элемента формы свой редактор есть, но
                // свойство вроде «ПутьКДанным» правится всё равно только в панели «Свойства».
                if (panelTarget)
                    PropertyFieldFocus.schedule(workbenchPage, matchedObject, match.getFeature(),
                        typeTargets);
                else
                    scheduleEditorFieldSelection(workbenchPage, match, 0, editorSelectToken = new Object());
                return false;
            }

            // Общие макеты (и подобные объекты, где схема — корень своего BM-ресурса, eContainer()==null)
            // не имеют MdObject-владельца, достижимого через eContainer() — только через отдельный
            // BM-индекс top-object (тот же, что уже верно отдаёт колонку «Путь», см. hierarchicalPropertyPath).
            // getMetadataTopObjectId()/resolveObjectById() (базовый Match, resolveObjectById — protected,
            // отсюда рефлексия) — тот же механизм, что уже верно резолвит верхний МД-объект для колонки
            // «Путь» (см. bmTopObjectPathFromTableItem). getTopObjectId()/resolveMatchTopObject() у
            // TextSearchModelMatch — ДРУГОЙ, более локальный top (сама DataCompositionSchema, не МД-объект).
            MdObject mdObject = null;
            long metadataTopObjectId = match.getMetadataTopObjectId();
            Object resolvedTop = Global.invoke(match, "resolveObjectById", metadataTopObjectId); //$NON-NLS-1$
            if (resolvedTop instanceof Optional<?> topOpt && topOpt.isPresent()
                && topOpt.get() instanceof MdObject topMdObject)
                mdObject = topMdObject;
            if (mdObject == null)
                mdObject = GoToDefinition.findContainingMdObject(matchedObject);
            if (mdObject == null)
            {
                return false;
            }
            String fullName = GetRef.eObjectToFullName(mdObject);

            // Форма/макет объекта (в отличие от общего макета/формы или схемы-в-отчёте) — не
            // отдельный bm-топ-объект: mdObject/fullName выше указывают на ВЛАДЕЛЬЦА (напр.
            // Справочник), поэтому OpenHelper открыл бы его редактор, а не саму форму/макет.
            // Уточняем имя по URI собственного BM-ресурса вхождения (см. ownedChildFullNameFor) —
            // тот же механизм, что уже даёт верный путь в колонке «Путь».
            String ownedChildFullName = ownedChildFullNameFor(matchedObject);
            if (ownedChildFullName != null && !ownedChildFullName.equals(fullName))
            {
                fullName = ownedChildFullName;
            }

            // Устаревшие результаты поиска (после правки схемы BM пересоздаёт внутренние ID — старый
            // metadataTopObjectId выше уже ни на что не указывает): резолвим mdObject ЗАНОВО по
            // полному имени — тот же путь, что и «Перейти к определению» (GoToDefinition), не
            // зависящий от старых числовых ID. Если получилось — используем свежий объект вместо
            // потенциально мёртвой ссылки; если нет (имя само переименовано/удалено) — пробуем со
            // старым mdObject, как раньше (без регресса).
            EObject freshMdObject = null;
            try
            {
                Object bmModel = match.getModel();
                Object dtProjectObj = bmModel != null ? Global.getField(bmModel, "project") : null; //$NON-NLS-1$
                if (dtProjectObj instanceof IDtProject dtProject)
                {
                    IProject iProject = dtProject.getWorkspaceProject();
                    freshMdObject = GoToDefinition.resolveEObjectForFullName(fullName, workbenchPage, iProject);
                }
            }
            catch (Exception e)
            {
            }
            if (freshMdObject instanceof MdObject freshMd)
            {
                mdObject = freshMd;
            }

            if (insideSpreadsheet)
            {
                // Свойства ячейки правятся в панели «Свойства». Скрытая панель выделение редактора
                // не обрабатывает и при показе остаётся пустой, поэтому она поднимается заранее —
                // без активации: фокус остаётся в табличном документе. Не VIEW_VISIBLE: в одной
                // стопке с активной частью (панелью «Поиск») он панель наверх не выводит.
                try
                {
                    workbenchPage.bringToTop(
                        workbenchPage.showView(IPageLayout.ID_PROP_SHEET, null, IWorkbenchPage.VIEW_CREATE));
                }
                catch (Exception e)
                {
                    log("openTextModelMatch: showView failed: " + e); //$NON-NLS-1$
                }
            }
            boolean opened = GoToDefinition.openMdObjectViaOpenHelper(mdObject,
                fullName, workbenchPage, new StructuredSelection(matchedObject));
            Global.tempLog("dcs-cell-dialog", "open fullName=" + fullName + " opened=" + opened //$NON-NLS-1$ //$NON-NLS-2$
                + " spreadsheet=" + insideSpreadsheet + " activePart=" //$NON-NLS-1$
                + (workbenchPage.getActivePart() != null ? workbenchPage.getActivePart().getClass().getSimpleName() : null)
                + " activeEditor=" + (workbenchPage.getActiveEditor() != null //$NON-NLS-1$
                    ? workbenchPage.getActiveEditor().getTitle() : null));
            if (!opened)
                return false;

            if (insideSpreadsheet)
            {
                // Макет уже открыт в текущем редакторе: OpenHelper.activateEditor часть не активирует,
                // активной остаётся панель с результатами — и «Свойства» показывают её, а не ячейку.
                IEditorPart target = workbenchPage.getActiveEditor();
                if (target != null && workbenchPage.getActivePart() != target)
                    workbenchPage.activate(target);
                // Новый переход отменяет ожидание прежнего: иначе повторный двойной клик давал два
                // независимых выделения ячейки и две активации поля.
                moxelRevealToken = new Object();
                PropertyFieldFocus.cancel();
                scheduleMoxelCellReveal(workbenchPage, matchedObject,
                    new int[] { match.getTextOffset(), match.getTextLength() }, 0, moxelRevealToken);
            }
            else
                scheduleDcsSettingsReveal(workbenchPage, matchedObject, match, 0);
            return true;
        }
        catch (Throwable t)
        {
            Global.tempLog("dcs-cell-dialog", "openTextModelMatch failed " + t); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        finally
        {
            PropertyFieldFocus.clearPendingMatchRange();
        }
    }

    /** Метка текущего ожидания {@link #scheduleEditorFieldSelection}: новое открытие обесценивает прежнее. */
    private static volatile Object editorSelectToken;

    /**
     * Выделяет найденный фрагмент в поле AEF редактора объекта. Штатный {@code handleOpen}
     * открывает редактор и активирует поле (выделено значение целиком), поэтому поле не
     * ищется по признаку — берётся то из полей активной страницы, что в фокусе, и только если
     * его полный текст совпал с текстом вхождения ({@code match.getText()} — весь текст
     * свойства). Редактор и активация поля асинхронны — повтор по таймеру.
     */
    private static void scheduleEditorFieldSelection(IWorkbenchPage workbenchPage,
        TextSearchModelMatch match, int attempt, Object token)
    {
        String text = match.getText();
        if (text == null || match.getTextLength() <= 0 || match.getTextOffset() < 0)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(150, () -> {
            if (token != editorSelectToken)
                return;
            boolean done = false;
            try
            {
                IEditorPart editor = workbenchPage.getActiveEditor();
                Object pageInstance = editor != null
                    ? Global.invoke(editor, "getActivePageInstance") : null; //$NON-NLS-1$
                Object scene = pageInstance != null ? Global.invoke(pageInstance, "getScene") : null; //$NON-NLS-1$
                Object root = pageInstance != null ? Global.getField(pageInstance, "pageComponent") : null; //$NON-NLS-1$
                if (scene != null && root != null)
                    done = AefFieldFocus.selectRangeInFocusedField(scene, root, match.getTextOffset(),
                        match.getTextLength(), text);
            }
            catch (Throwable t)
            {
                Global.logError("ConfigSearchResults", "scheduleEditorFieldSelection", t); //$NON-NLS-1$ //$NON-NLS-2$
            }
            if (done)
            {
                // Страница может ещё раз выделить поле целиком — один повтор.
                display.timerExec(150, () -> {
                    if (token != editorSelectToken)
                        return;
                    IEditorPart editor = workbenchPage.getActiveEditor();
                    Object pageInstance = editor != null
                        ? Global.invoke(editor, "getActivePageInstance") : null; //$NON-NLS-1$
                    Object scene = pageInstance != null ? Global.invoke(pageInstance, "getScene") : null; //$NON-NLS-1$
                    Object root = pageInstance != null
                        ? Global.getField(pageInstance, "pageComponent") : null; //$NON-NLS-1$
                    if (scene != null && root != null)
                        AefFieldFocus.selectRangeInFocusedField(scene, root, match.getTextOffset(),
                            match.getTextLength(), text);
                });
                return;
            }
            if (attempt + 1 < 30)
                scheduleEditorFieldSelection(workbenchPage, match, attempt + 1, token);
        });
    }

    /** См. {@link #scheduleLeftmostScrollForOpenedMatch} — редактор активируется асинхронно. */
    private static void scheduleDcsSettingsReveal(IWorkbenchPage workbenchPage, EObject matchedObject,
            TextSearchModelMatch match, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            try
            {
                DataCompositionSchemaEditor dcsEditor =
                    findDataCompositionSchemaEditor(workbenchPage.getActiveEditor());
                if (dcsEditor == null)
                {
                    if (attempt < 10)
                        scheduleDcsSettingsReveal(workbenchPage, matchedObject, match, attempt + 1);
                    else
                        Global.tempLog("dcs-cell-dialog", "dcs editor not found activeEditor=" //$NON-NLS-1$ //$NON-NLS-2$
                            + (workbenchPage.getActiveEditor() != null
                                ? workbenchPage.getActiveEditor().getClass().getName() : null));
                    return;
                }
                Global.tempLog("dcs-cell-dialog", "reveal attempt=" + attempt + " leaf=" //$NON-NLS-1$ //$NON-NLS-2$
                    + matchedObject.eClass().getName() + " proxy=" + matchedObject.eIsProxy() //$NON-NLS-1$
                    + " container=" + (matchedObject.eContainer() != null //$NON-NLS-1$
                        ? matchedObject.eContainer().eClass().getName() : null));
                revealInDcsSettings(dcsEditor, matchedObject, match);
            }
            catch (Throwable t)
            {
                Global.tempLog("dcs-cell-dialog", "reveal failed " + t); //$NON-NLS-1$ //$NON-NLS-2$
            }
        });
    }

    private static DataCompositionSchemaEditor findDataCompositionSchemaEditor(IEditorPart activeEditor)
    {
        if (!(activeEditor instanceof DtGranularEditor<?> granularEditor))
        {
            return null;
        }
        Object activePage = granularEditor.getActivePageInstance();
        if (!(activePage instanceof DtGranularEditorEmbeddedEditorPage<?> embeddedPage))
        {
            return null;
        }
        Object embedded = embeddedPage.getEmbeddedEditor();
        return embedded instanceof DataCompositionSchemaEditor dcsEditor ? dcsEditor : null;
    }

    /**
     * Встроенный редактор табличного документа (Moxel) — тот же паттерн, что
     * {@link #findDataCompositionSchemaEditor}, но без типизированной проверки embedded-объекта:
     * {@code com._1c.g5.v8.dt.moxel.ui.editor.MoxelEditor} — в пакете {@code .ui.editor}, статус
     * экспорта не проверялся (в отличие от {@code DataCompositionSchemaEditor}), поэтому вместо
     * {@code instanceof} — сравнение id встроенной страницы
     * ({@code com._1c.g5.v8.dt.moxel.ui.TemplateEditorSpreadsheetPage.PAGE_ID},
     * найдено декомпиляцией: {@code "editors.commontemplate.pages.spreadsheet"}); дальше — только
     * рефлексия ({@code Global.invoke}), как для Variants/TableExViewer в DCS.
     */
    private static Object findMoxelEditor(IEditorPart activeEditor)
    {
        if (!(activeEditor instanceof DtGranularEditor<?> granularEditor))
        {
            return null;
        }
        Object activePage = granularEditor.getActivePageInstance();
        if (!(activePage instanceof DtGranularEditorEmbeddedEditorPage<?> embeddedPage))
        {
            return null;
        }
        Object embedded = embeddedPage.getEmbeddedEditor();
        return "editors.commontemplate.pages.spreadsheet".equals(embeddedPage.getId()) ? embedded : null; //$NON-NLS-1$
    }

    /**
     * Строка/колонка ячейки табличного документа из ключей охватывающих {@code EMap}-записей
     * ({@code SpreadsheetDocument.getRows()}/{@code Row.getCells()}) — тот же подъём, что и в
     * {@link #hierarchicalPropertyPath} для сегмента «Область(...)», только возвращает индексы,
     * а не строит текст. Индексы — «как в модели» (с нуля), см. {@link #oneBased} для отображения.
     */
    private static int[] findMoxelCellRowCol(EObject obj)
    {
        Object col = null;
        for (EObject cur = obj; cur != null; cur = cur.eContainer())
        {
            if (!(cur instanceof java.util.Map.Entry<?, ?> mapEntry))
                continue;
            Object value = mapEntry.getValue();
            if (value instanceof Cell && col == null)
                col = mapEntry.getKey();
            else if (value instanceof Row && col instanceof Number colNum)
            {
                Object rowKey = mapEntry.getKey();
                if (rowKey instanceof Number rowNum)
                    return new int[] { rowNum.intValue(), colNum.intValue() };
                return null;
            }
        }
        return null;
    }

    /**
     * Временная диагностика (issue #757): после перехода к ячейке макета панель «Свойства» пуста.
     * Пишет, какая часть активна, где фокус и что отдаёт как выделение сама часть и табличный документ.
     */
    private static void logMoxelSelection(String stage, IWorkbenchPage workbenchPage, Object moxelControl,
        int[] rowCol)
    {
        try
        {
            org.eclipse.ui.IWorkbenchPart part = workbenchPage.getActivePart();
            org.eclipse.jface.viewers.ISelectionProvider provider = part != null && part.getSite() != null
                ? part.getSite().getSelectionProvider() : null;
            Control focus = Display.getDefault().getFocusControl();
            Global.tempLog("moxel-cell-reveal", stage + " cell=" + rowCol[0] + "," + rowCol[1] //$NON-NLS-1$ //$NON-NLS-2$
                + " activePart=" + (part != null ? part.getClass().getName() : null) //$NON-NLS-1$
                + " focus=" + (focus != null ? focus.getClass().getName() : null) //$NON-NLS-1$
                + " focusIsMoxel=" + (focus == moxelControl) //$NON-NLS-1$
                + " siteProvider=" + (provider != null ? provider.getClass().getName() : null) //$NON-NLS-1$
                + " siteSelection=" + describeSelection(provider != null ? provider.getSelection() : null) //$NON-NLS-1$
                + " moxelSelection=" + describeSelection(Global.invoke(moxelControl, "getSelection"))); //$NON-NLS-1$ //$NON-NLS-2$
            // Что показывает сама панель «Свойства»: страница какой части и пустая ли она.
            org.eclipse.ui.IViewPart sheet = workbenchPage.findView(IPageLayout.ID_PROP_SHEET);
            Object sheetPage = sheet != null ? Global.invoke(sheet, "getCurrentPage") : null; //$NON-NLS-1$
            Object contributor = sheet != null ? Global.invoke(sheet, "getCurrentContributingPart") : null; //$NON-NLS-1$
            Object sheetControl = sheetPage != null ? Global.invoke(sheetPage, "getControl") : null; //$NON-NLS-1$
            Global.tempLog("moxel-cell-reveal", stage + " sheet=" + (sheet != null ? sheet.getClass().getName() : null) //$NON-NLS-1$ //$NON-NLS-2$
                + " visible=" + (sheet != null && workbenchPage.isPartVisible(sheet)) //$NON-NLS-1$
                + " pinned=" + (sheet != null ? Global.invoke(sheet, "isPinned") : null) //$NON-NLS-1$ //$NON-NLS-2$
                + " page=" + (sheetPage != null ? sheetPage.getClass().getName() : null) //$NON-NLS-1$
                + " contributor=" + (contributor != null ? contributor.getClass().getName() : null) //$NON-NLS-1$
                + " control=" + (sheetControl != null ? sheetControl.getClass().getName() : null) //$NON-NLS-1$
                + " children=" + (sheetControl instanceof Composite composite //$NON-NLS-1$
                    ? composite.getChildren().length : -1)
                + " pageSelection=" + describeSelection(sheetPage != null //$NON-NLS-1$
                    ? Global.getField(sheetPage, "selection") : null)); //$NON-NLS-1$
        }
        catch (Throwable t)
        {
            Global.tempLog("moxel-cell-reveal", stage + " failed " + t); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static String describeSelection(Object selection)
    {
        if (!(selection instanceof IStructuredSelection structured))
            return String.valueOf(selection);
        Object first = structured.getFirstElement();
        return structured.size() + ":" + (first != null ? first.getClass().getName() : null); //$NON-NLS-1$
    }

    /** См. {@link #scheduleDcsSettingsReveal} — тот же retry-паттерн, редактор активируется асинхронно. */
    /** Метка текущего ожидания {@link #scheduleMoxelCellReveal}. */
    private static volatile Object moxelRevealToken;

    private static void scheduleMoxelCellReveal(IWorkbenchPage workbenchPage, EObject matchedObject,
        int[] matchRange, int attempt, Object token)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            if (token != moxelRevealToken)
                return;
            try
            {
                Object moxelEditor = findMoxelEditor(workbenchPage.getActiveEditor());
                if (moxelEditor == null)
                {
                    if (attempt < 10)
                        scheduleMoxelCellReveal(workbenchPage, matchedObject, matchRange, attempt + 1, token);
                    else
                        {
                        }
                    return;
                }
                int[] rowCol = findMoxelCellRowCol(matchedObject);
                if (rowCol == null)
                {
                    return;
                }
                Object moxelControl = Global.invoke(moxelEditor, "getMoxelControl"); //$NON-NLS-1$
                if (moxelControl == null)
                {
                    return;
                }
                logMoxelSelection("before", workbenchPage, moxelControl, rowCol); //$NON-NLS-1$
                Global.invoke(moxelControl, "setSelectionToCellSelection", rowCol[0], rowCol[1]); //$NON-NLS-1$
                Global.invoke(moxelControl, "ensureCellVisible", rowCol[0], rowCol[1]); //$NON-NLS-1$
                logMoxelSelection("after", workbenchPage, moxelControl, rowCol); //$NON-NLS-1$
                // Вхождение в тексте самой ячейки (не рисунка в ней): поле «Текст» панели «Свойства».
                // Только после выделения ячейки — до него панель показывает свойства прежней.
                EObject textHolder = matchedObject.eContainer();
                Global.tempLog("moxel-cell-reveal", "leaf=" + matchedObject.eClass().getName() //$NON-NLS-1$ //$NON-NLS-2$
                    + " holder=" + (textHolder != null ? textHolder.eClass().getName() : null) //$NON-NLS-1$
                    + " holderFeature=" + (textHolder != null ? featureName(textHolder.eContainingFeature()) : null) //$NON-NLS-1$
                    + " owner=" + (textHolder != null && textHolder.eContainer() != null //$NON-NLS-1$
                        ? textHolder.eContainer().eClass().getName() : null));
                if (matchedObject.eContainer() != null && matchedObject.eContainer().eContainer() instanceof Cell
                    && "text".equals(featureName(matchedObject.eContainer().eContainingFeature()))) //$NON-NLS-1$
                    PropertyFieldFocus.scheduleShown(workbenchPage, "CellsProperties", "text", matchRange); //$NON-NLS-1$ //$NON-NLS-2$
                display.timerExec(500, () -> logMoxelSelection("after+500", workbenchPage, moxelControl, rowCol)); //$NON-NLS-1$
            }
            catch (Throwable t)
            {
            }
        });
    }

    /** Первый предок {@code obj} (включая сам {@code obj}) заданного типа — {@code null}, если не найден. */
    @SuppressWarnings("unchecked")
    private static <T extends EObject> T findAncestor(EObject obj, Class<T> type)
    {
        for (EObject cur = obj; cur != null; cur = cur.eContainer())
            if (type.isInstance(cur))
                return (T) cur;
        return null;
    }

    /**
     * Имя containment-feature, которым владеет объект типа {@code rowType} непосредственным потомком
     * на пути к {@code matchedObject} — то есть какое СВОЙСТВО строки таблицы реально совпало. Если
     * {@code matchedObject} сам уже искомого типа, используется {@code matchFeature} (feature
     * самого матча).
     *
     * <p>Сравнение по ТИПУ ({@code rowType.isInstance(cur)}), не по ссылке ({@code cur == rowObject}) —
     * BM отдаёт РАЗНЫЕ экземпляры на один и тот же логический объект при каждом отдельном подъёме
     * через {@code eContainer()} (подтверждено логированием {@code System.identityHashCode()}:
     * объект, найденный {@link #findAncestor}, и объект, встреченный при повторном подъёме в этом
     * же методе, — разные ссылки одного типа). Сравнение по ссылке поэтому в принципе ненадёжно;
     * по типу — надёжно, как и {@link #findAncestor} (который уже так работает).
     */
    private static String findRowFeatureName(EObject matchedObject, Class<? extends EObject> rowType,
            EStructuralFeature matchFeature)
    {
        if (rowType.isInstance(matchedObject))
            return matchFeature != null ? matchFeature.getName() : null;
        EObject prevChild = null;
        for (EObject cur = matchedObject; cur != null; cur = cur.eContainer())
        {
            if (rowType.isInstance(cur))
                return prevChild != null && prevChild.eContainingFeature() != null
                    ? prevChild.eContainingFeature().getName() : null;
            prevChild = cur;
        }
        return null;
    }

    /** Свойство → константа-индекс колонки (имя public static final int поля на КЛАССЕ СТРАНИЦЫ). */
    private static final Map<String, Map<String, String>> DCS_PAGE_COLUMN_BY_FEATURE = Map.of(
        "com._1c.g5.v8.dt.dcs.ui.calculated.CalculatedFields", Map.ofEntries( //$NON-NLS-1$
            Map.entry("dataPath", "DATA_PATH_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("expression", "EXPR_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("title", "TITLE_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("presentationExpression", "PRESENTATION_EXPR_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("valueType", "VALUE_TYPE_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("appearance", "APPEARANCE_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("inputParameters", "INPUT_PARAMETERS_COL_INDEX") //$NON-NLS-1$ //$NON-NLS-2$
        ),
        "com._1c.g5.v8.dt.dcs.ui.nested.NestedSchemas", Map.ofEntries( //$NON-NLS-1$
            Map.entry("name", "NAME_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("title", "HEADER_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("schema", "SCHEMA_COL_INDEX"), //$NON-NLS-1$ //$NON-NLS-2$
            Map.entry("settings", "SETTINGS_COL_INDEX") //$NON-NLS-1$ //$NON-NLS-2$
        )
    );

    /** См. {@link #DCS_PAGE_COLUMN_BY_FEATURE}, но для полей набора данных — константы это ЗНАЧЕНИЯ enum
     * {@code DataSetsFieldsViewerBase.FieldsColumn} (не поля страницы), см. {@link #scheduleDataSetFieldReveal}. */
    private static final Map<String, String> DATASET_FIELD_COLUMN_BY_FEATURE = Map.of(
        "dataPath", "PATH_COL_INDEX", //$NON-NLS-1$ //$NON-NLS-2$
        "title", "TITLE_COL_INDEX", //$NON-NLS-1$ //$NON-NLS-2$
        "field", "FIELD_COL_INDEX" //$NON-NLS-1$ //$NON-NLS-2$
    );

    /**
     * Свойство → буквальный индекс колонки — для страниц БЕЗ публичных констант индекса
     * (в отличие от {@link #DCS_PAGE_COLUMN_BY_FEATURE}). Индексы найдены декомпиляцией порядка
     * вызовов {@code DcsUiUtil.createColumn(...)} в соответствующих {@code createXxx(Composite)}
     * страниц (Resources/Links/Parameters) — не догадка, реальный порядок создания колонок.
     */
    private static final Map<String, Map<String, Integer>> DCS_PAGE_COLUMN_LITERAL_BY_FEATURE = Map.of(
        // Resources.createResources: Поле(Dcs_Field), Выражение(Dcs_Expression), Рассчитывать по(Dcs_Calculate_by)
        "com._1c.g5.v8.dt.dcs.ui.resources.Resources", Map.of( //$NON-NLS-1$
            "dataPath", 0, //$NON-NLS-1$
            "expression", 1 //$NON-NLS-1$
        ),
        // Links: Dcs_Link_source, Dcs_Link_target, Dcs_Source_expression, Dcs_Target_expression,
        // Dcs_Parameter, Dcs_Parameters_list, Dcs_Link_condition, Dcs_Initial_link_value, Dcs_Mandatory_link
        "com._1c.g5.v8.dt.dcs.ui.links.Links", Map.ofEntries( //$NON-NLS-1$
            Map.entry("sourceDataSet", 0), //$NON-NLS-1$
            Map.entry("destinationDataSet", 1), //$NON-NLS-1$
            Map.entry("sourceExpression", 2), //$NON-NLS-1$
            Map.entry("destinationExpression", 3), //$NON-NLS-1$
            Map.entry("parameter", 4), //$NON-NLS-1$
            Map.entry("parameterListAllowed", 5), //$NON-NLS-1$
            Map.entry("linkConditionExpression", 6), //$NON-NLS-1$
            Map.entry("startExpression", 7), //$NON-NLS-1$
            Map.entry("required", 8) //$NON-NLS-1$
        ),
        // Parameters: Dcs_Name, Dcs_Title, Dcs_Type, Dcs_Available_values, Dcs_Available_list_values,
        // Dcs_Value, Dcs_Expression, Dcs_Functional_option_parameter, Dcs_Include_available_fields,
        // Dcs_Availability_restriction, Dcs_Restrict_unfilled_values, Dcs_Usage, Dcs_Edit_parameters
        "com._1c.g5.v8.dt.dcs.ui.parameters.Parameters", Map.ofEntries( //$NON-NLS-1$
            Map.entry("name", 0), //$NON-NLS-1$
            Map.entry("title", 1), //$NON-NLS-1$
            Map.entry("valueType", 2), //$NON-NLS-1$
            Map.entry("availableValues", 3), //$NON-NLS-1$
            Map.entry("valueListAllowed", 4), //$NON-NLS-1$
            Map.entry("values", 5), //$NON-NLS-1$
            Map.entry("expression", 6), //$NON-NLS-1$
            Map.entry("functionalOptionsParameter", 7), //$NON-NLS-1$
            Map.entry("availableAsField", 8), //$NON-NLS-1$
            Map.entry("useRestriction", 9), //$NON-NLS-1$
            Map.entry("denyIncompleteValues", 10), //$NON-NLS-1$
            Map.entry("use", 11), //$NON-NLS-1$
            Map.entry("inputParameters", 12) //$NON-NLS-1$
        )
    );

    private static void revealInDcsSettings(DataCompositionSchemaEditor dcsEditor, EObject matchedObject,
            TextSearchModelMatch match)
    {
        SettingsVariant variant = findAncestor(matchedObject, SettingsVariant.class);
        if (variant != null)
        {
            revealSettingsVariant(dcsEditor, matchedObject, variant);
            return;
        }

        DataCompositionSchemaCalculatedField calcField =
            findAncestor(matchedObject, DataCompositionSchemaCalculatedField.class);
        if (calcField != null)
        {
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.calculated.CalculatedFields", //$NON-NLS-1$
                matchedObject, calcField, DataCompositionSchemaCalculatedField.class, match);
            return;
        }

        DataCompositionSchemaTotalField totalField = findAncestor(matchedObject, DataCompositionSchemaTotalField.class);
        if (totalField != null)
        {
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.resources.Resources", //$NON-NLS-1$
                matchedObject, totalField, DataCompositionSchemaTotalField.class, match);
            return;
        }

        DataCompositionSchemaDataSetLink link = findAncestor(matchedObject, DataCompositionSchemaDataSetLink.class);
        if (link != null)
        {
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.links.Links", //$NON-NLS-1$
                matchedObject, link, DataCompositionSchemaDataSetLink.class, match);
            return;
        }

        DataCompositionSchemaParameter parameter = findAncestor(matchedObject, DataCompositionSchemaParameter.class);
        if (parameter != null)
        {
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.parameters.Parameters", //$NON-NLS-1$
                matchedObject, parameter, DataCompositionSchemaParameter.class, match);
            return;
        }

        NestedDataCompositionSchema nested = findAncestor(matchedObject, NestedDataCompositionSchema.class);
        if (nested != null)
        {
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.nested.NestedSchemas", //$NON-NLS-1$
                matchedObject, nested, NestedDataCompositionSchema.class, match);
            return;
        }

        DataCompositionSchemaTemplateDescription template =
            findAncestor(matchedObject, DataCompositionSchemaTemplateDescription.class);
        if (template != null)
        {
            // Содержимое самого макета (Moxel/табличный документ) — отдельная, ещё не решённая
            // задача (см. согласование по табличным документам); здесь только строка списка макетов.
            revealSimpleTableExPage(dcsEditor, "com._1c.g5.v8.dt.dcs.ui.templates.Templates", //$NON-NLS-1$
                matchedObject, template, DataCompositionSchemaTemplateDescription.class, match);
            return;
        }

        DataSet dataSet = findAncestor(matchedObject, DataSet.class);
        if (dataSet != null)
        {
            revealDataSet(dcsEditor, matchedObject, match, dataSet);
            return;
        }

    }

    private static void revealSettingsVariant(DataCompositionSchemaEditor dcsEditor, EObject matchedObject,
            SettingsVariant variant)
    {
        Settings settingsPage = null;
        for (EditorPage page : dcsEditor.getPages())
        {
            if (page instanceof Settings s)
            {
                settingsPage = s;
                break;
            }
        }
        if (settingsPage == null)
        {
            return;
        }

        activateEditorTabFor(settingsPage);

        // com._1c.g5.v8.dt.dcs.ui.settings.variants.Variants и com._1c.g5.v8.dt.common.ui.widgets.tableex.TableExViewer
        // из НЕвыгруженных (unexported) OSGi-пакетов — "Settings" виден (пакет .settings экспортирован),
        // а вложенные .settings.variants/.widgets.tableex — нет (NoClassDefFoundError при прямом обращении
        // к типу в байткоде). Поэтому дальше — только через рефлексию (Global.invoke/getField),
        // без объявления Variants/TableExViewer как типов.
        Object variantsObj = Global.invoke(settingsPage, "getVariants"); //$NON-NLS-1$
        Object viewerObj = variantsObj != null ? Global.invoke(variantsObj, "getViewer") : null; //$NON-NLS-1$
        if (viewerObj == null)
        {
            return;
        }

        Global.invoke(viewerObj, "setSelection", //$NON-NLS-1$
            (org.eclipse.jface.viewers.ISelection) new StructuredSelection(variant), true);
        String featureName = findRowFeatureName(matchedObject, SettingsVariant.class, null);
        if ("presentation".equals(featureName)) //$NON-NLS-1$
        {
            Object titleColIndex = Global.getField(variantsObj, "TITLE_COL_INDEX"); //$NON-NLS-1$
            if (titleColIndex instanceof Integer col)
                activateGridCell(viewerObj, col.intValue());
        }
    }

    /**
     * Общий случай: страница с одной {@code TableExViewer} и {@code public getViewer()}
     * (Links/Parameters/CalculatedFields/Resources/NestedSchemas/Templates — все extends
     * {@code EditorPageBase} → {@code Composite}, см. javap). Строка — {@code rowObject}; колонка —
     * по {@link #DCS_PAGE_COLUMN_BY_FEATURE}, если для этой страницы есть карта соответствий
     * (константы найдены не для всех страниц — там, где их нет, точная колонка не активируется,
     * только строка).
     */
    private static void revealSimpleTableExPage(DataCompositionSchemaEditor dcsEditor, String pageClassName,
            EObject matchedObject, EObject rowObject, Class<? extends EObject> rowType, TextSearchModelMatch match)
    {
        EStructuralFeature matchFeature = match.getFeature();
        // Вхождение в многоязычной строке: её текст в ячейке не редактируется, только в окне по «лупе».
        DcsCellText cellText = matchedObject instanceof Map.Entry<?, ?>
            ? new DcsCellText(match.getText(), match.getTextOffset(), match.getTextLength()) : null;
        for (EditorPage page : dcsEditor.getPages())
        {
            if (!page.getClass().getName().equals(pageClassName))
                continue;
            if (page instanceof Control pageControl)
                activateEditorTabFor(pageControl);

            Object viewerObj = Global.invoke(page, "getViewer"); //$NON-NLS-1$
            if (viewerObj == null)
            {
                return;
            }
            String featureName = findRowFeatureName(matchedObject, rowType, matchFeature);

            Integer column = resolveDcsColumnIndex(page, pageClassName, featureName);
            Global.tempLog("dcs-cell-dialog", "page=" + page.getClass().getSimpleName() + " feature=" + featureName //$NON-NLS-1$ //$NON-NLS-2$
                + " column=" + column + " cellText=" + (cellText != null)); //$NON-NLS-1$ //$NON-NLS-2$
            scheduleSelectRowAndCell(viewerObj, rowObject, column, cellText, 0);
            return;
        }
        Global.tempLog("dcs-cell-dialog", "page not found " + pageClassName); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Текст многоязычной строки ячейки и диапазон вхождения в нём. */
    private record DcsCellText(String text, int offset, int length) {}

    /** См. {@link #DCS_PAGE_COLUMN_BY_FEATURE}/{@link #DCS_PAGE_COLUMN_LITERAL_BY_FEATURE}. */
    private static Integer resolveDcsColumnIndex(EditorPage page, String pageClassName, String featureName)
    {
        if (featureName == null)
            return null;
        Map<String, String> columnMap = DCS_PAGE_COLUMN_BY_FEATURE.get(pageClassName);
        String constantName = columnMap != null ? columnMap.get(featureName) : null;
        if (constantName != null)
        {
            Object colIdx = Global.getField(page, constantName);
            if (colIdx instanceof Integer col)
                return col;
            return null;
        }
        Map<String, Integer> literalMap = DCS_PAGE_COLUMN_LITERAL_BY_FEATURE.get(pageClassName);
        return literalMap != null ? literalMap.get(featureName) : null;
    }

    /**
     * {@code setSelection(...)} повторяется на КАЖДОЙ попытке (не только проверка
     * {@code getSelectionIndices()}) — содержимое таблицы страницы может появиться асинхронно
     * ПОСЛЕ переключения вкладки (найдено логированием: «Ресурсы» первое время после активации
     * вкладки не содержат ни одной строки, однократный {@code setSelection} впустую пропадает,
     * а повторный (на уже заполненной таблице) — срабатывает).
     */
    private static void scheduleSelectRowAndCell(Object viewerObj, EObject rowObject, Integer column,
        DcsCellText cellText, int attempt)
    {
        Object tableExObj = Global.invoke(viewerObj, "getTable"); //$NON-NLS-1$
        // Resources.getViewer() отдаёт не сам DataCompositionSchemaTotalField, а обёртку
        // ResourcesContentProvider$ResourceItem (поле "field") — см. декомпиляцию getElements().
        // Остальные простые страницы (CalculatedFields/Links/Parameters/NestedSchemas) отдают
        // модельные объекты напрямую, поэтому оборачивание нужно только здесь.
        Object selectionElement = rowObject;
        if (rowObject instanceof DataCompositionSchemaTotalField totalField && tableExObj != null)
        {
            Object resourceItem = findResourceItemForTotalField(tableExObj, totalField);
            if (resourceItem != null)
                selectionElement = resourceItem;
        }
        Global.invoke(viewerObj, "setSelection", //$NON-NLS-1$
            (org.eclipse.jface.viewers.ISelection) new StructuredSelection(selectionElement), true);
        Object selectionIndicesObj = tableExObj != null ? Global.invoke(tableExObj, "getSelectionIndices") : null; //$NON-NLS-1$
        if (!(selectionIndicesObj instanceof int[] selectionIndices) || selectionIndices.length == 0)
        {
            if (attempt < 15)
            {
                Display display = Display.getDefault();
                if (display != null && !display.isDisposed())
                    display.timerExec(50,
                        () -> scheduleSelectRowAndCell(viewerObj, rowObject, column, cellText, attempt + 1));
                return;
            }
            Object itemCount = tableExObj != null ? Global.invoke(tableExObj, "getItemCount") : null; //$NON-NLS-1$
            Object isDisposed = tableExObj != null ? Global.invoke(tableExObj, "isDisposed") : null; //$NON-NLS-1$
            Object inputObj = Global.invoke(viewerObj, "getInput"); //$NON-NLS-1$
            Global.tempLog("dcs-cell-dialog", "row not selected items=" + itemCount + " disposed=" + isDisposed //$NON-NLS-1$ //$NON-NLS-2$
                + " input=" + (inputObj != null ? inputObj.getClass().getSimpleName() : null) //$NON-NLS-1$
                + " element=" + selectionElement.getClass().getSimpleName()); //$NON-NLS-1$
            return;
        }
        Global.tempLog("dcs-cell-dialog", "row selected index=" + selectionIndices[0] + " attempt=" + attempt //$NON-NLS-1$ //$NON-NLS-2$
            + " column=" + column); //$NON-NLS-1$
        if (column != null)
        {
            Point cell = new Point(column.intValue(), selectionIndices[0]);
            Global.invoke(tableExObj, "setCellSelection", cell); //$NON-NLS-1$
            if (cellText != null)
                openDcsCellTextDialog(viewerObj, selectionElement, column.intValue(), cellText);
        }
    }

    /**
     * Вхождение в многоязычной строке ячейки таблицы СКД: ячейка переводится в режим
     * редактирования, и если у её редактора есть кнопка открытия («лупа»), ею открывается окно
     * «Строки на разных языках», а в нём выделяется найденный фрагмент. Сам текст в ячейке не
     * редактируется и показан только на текущем языке.
     *
     * <p>Редактор ячейки — {@code ValueCellEditor}, его контрол {@code ValueEditControl} отдаёт
     * кнопку через {@code getOpenButton()} ({@code LocalStringEditor.doActivateControls} включает
     * именно её). Оба класса из неэкспортированных пакетов — доступ рефлексией. Окно модальное,
     * поэтому нажатие отложено в {@code asyncExec}, а выделение запланировано до нажатия и
     * выполняется уже в цикле событий окна.
     */
    private static void openDcsCellTextDialog(Object viewerObj, Object element, int column, DcsCellText cellText)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()
            || !(viewerObj instanceof org.eclipse.jface.viewers.ColumnViewer viewer))
            return;
        Object token = dcsCellDialogToken = new Object();
        display.asyncExec(() -> {
            if (token != dcsCellDialogToken)
                return;
            try
            {
                viewer.editElement(element, column);
                Object cellEditor = Global.getField(viewer.getColumnViewerEditor(), "cellEditor"); //$NON-NLS-1$
                Object editControl = cellEditor != null ? Global.getField(cellEditor, "editControl") : null; //$NON-NLS-1$
                Object openButton = editControl != null ? Global.invoke(editControl, "getOpenButton") : null; //$NON-NLS-1$
                Global.tempLog("dcs-cell-dialog", "cellEditor=" //$NON-NLS-1$ //$NON-NLS-2$
                    + (cellEditor != null ? cellEditor.getClass().getName() : null)
                    + " openButton=" + (openButton != null ? openButton.getClass().getName() : null) //$NON-NLS-1$
                    + (openButton instanceof org.eclipse.swt.widgets.Button b && !b.isDisposed()
                        ? " visible=" + b.isVisible() + " enabled=" + b.isEnabled() : "") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " editorActive=" + viewer.isCellEditorActive()); //$NON-NLS-1$
                if (!(openButton instanceof org.eclipse.swt.widgets.Button button) || button.isDisposed()
                    || !button.isVisible() || !button.isEnabled())
                    return;
                Shell owner = display.getActiveShell();
                display.timerExec(200, () -> selectInOpenedTextDialog(owner, cellText, token, 0));
                button.notifyListeners(SWT.Selection, new Event());
            }
            catch (Throwable t)
            {
                Global.tempLog("dcs-cell-dialog", "failed " + t); //$NON-NLS-1$ //$NON-NLS-2$
            }
        });
    }

    /** Метка текущего открытия окна по «лупе»: новый переход отменяет прежний. */
    private static volatile Object dcsCellDialogToken;

    /** Выделяет фрагмент в поле открывшегося окна, текст которого равен тексту вхождения. */
    private static void selectInOpenedTextDialog(Shell owner, DcsCellText cellText, Object token, int attempt)
    {
        Display display = Display.getDefault();
        if (token != dcsCellDialogToken || display == null || display.isDisposed())
            return;
        Shell dialog = display.getActiveShell();
        Control field = dialog != null && dialog != owner ? findTextField(dialog, cellText.text()) : null;
        if (field == null)
        {
            if (attempt < 15)
                display.timerExec(150, () -> selectInOpenedTextDialog(owner, cellText, token, attempt + 1));
            return;
        }
        field.setFocus();
        int end = cellText.offset() + cellText.length();
        if (field instanceof StyledText styled)
        {
            styled.setSelection(cellText.offset(), end);
            styled.showSelection();
        }
        else if (field instanceof org.eclipse.swt.widgets.Text text)
        {
            text.setSelection(cellText.offset(), end);
            text.showSelection();
        }
        Global.tempLog("dcs-cell-dialog", "selected in " + field.getClass().getSimpleName() //$NON-NLS-1$ //$NON-NLS-2$
            + " attempt=" + attempt); //$NON-NLS-1$
    }

    /** Видимое поле ввода ({@code Text} / {@code StyledText}) с точно таким текстом. */
    private static Control findTextField(Composite parent, String text)
    {
        for (Control child : parent.getChildren())
        {
            if (child.isDisposed() || !child.isVisible())
                continue;
            if (child instanceof StyledText styled && text.equals(styled.getText())
                || child instanceof org.eclipse.swt.widgets.Text plain && text.equals(plain.getText()))
                return child;
            if (child instanceof Composite composite)
            {
                Control found = findTextField(composite, text);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    /**
     * Ищет {@code ResourcesContentProvider$ResourceItem}, оборачивающий {@code totalField}, среди
     * текущих строк грида ({@code TableEx.getItems()} → {@code Item.getData()} — публичный SWT API).
     * Сравнение по {@code getDataPath()} (обычная строка, стабильна в отличие от идентичности BM-
     * объектов, см. {@link #findRowFeatureName}), а не по типу/ссылке — иначе не отличить разные
     * ресурсы схемы друг от друга.
     */
    private static Object findResourceItemForTotalField(Object tableExObj, DataCompositionSchemaTotalField totalField)
    {
        Object itemsObj = Global.invoke(tableExObj, "getItems"); //$NON-NLS-1$
        if (!(itemsObj instanceof org.eclipse.swt.widgets.Item[] items))
            return null;
        String dataPath = totalField.getDataPath();
        for (org.eclipse.swt.widgets.Item item : items)
        {
            Object data = item.getData();
            if (data == null)
                continue;
            Object fieldObj = Global.getField(data, "field"); //$NON-NLS-1$
            if (fieldObj instanceof DataCompositionSchemaTotalField f
                && java.util.Objects.equals(f.getDataPath(), dataPath))
                return data;
        }
        return null;
    }

    /**
     * Вкладка «Наборы данных»: дерево наборов ({@code getDataSetsViewer()}, публичный
     * {@code TreeViewer} — обычный JFace-класс, всегда экспортирован, рефлексия не нужна) + (если
     * вхождение внутри «Поля» набора) отдельная под-панель полей, которая появляется только ПОСЛЕ
     * того, как набор данных станет выбранным (см. {@link #scheduleDataSetFieldReveal}).
     */
    private static void revealDataSet(DataCompositionSchemaEditor dcsEditor, EObject matchedObject,
            TextSearchModelMatch match, DataSet dataSet)
    {
        for (EditorPage page : dcsEditor.getPages())
        {
            if (!page.getClass().getName().equals("com._1c.g5.v8.dt.dcs.ui.datasets.DataSets")) //$NON-NLS-1$
                continue;
            if (page instanceof Control pageControl)
                activateEditorTabFor(pageControl);

            Object treeViewerObj = Global.invoke(page, "getDataSetsViewer"); //$NON-NLS-1$
            if (treeViewerObj instanceof TreeViewer treeViewer)
            {
                treeViewer.setSelection(new StructuredSelection(dataSet), true);
            }
            else
            {
            }

            DataSetField field = findAncestor(matchedObject, DataSetField.class);
            if (field != null)
                scheduleDataSetFieldReveal(page, matchedObject, match.getFeature(), field, 0);
            else if (match.getFeature() != null && "query".equals(match.getFeature().getName())) //$NON-NLS-1$
                scheduleDataSetQueryTextReveal(page, match, 0);
            return;
        }
    }

    /**
     * Текст запроса набора данных ({@code DataCompositionSchemaDataSetQuery.getQuery()}) — встроенный
     * Xtext-редактор ({@code DataSets.getQueryEditor(): org.eclipse.xtext.ui.editor.embedded.EmbeddedEditor}),
     * появляется/переключается на нужный набор асинхронно ПОСЛЕ выбора в дереве (см.
     * {@link #revealDataSet}) — повтор по таймеру, как {@link #scheduleDataSetFieldReveal}.
     * {@code EmbeddedEditor.getViewer()} — публичный {@code XtextSourceViewer extends SourceViewer}
     * (класс {@code SourceViewer} уже импортирован и используется для БСЛ-модулей в
     * {@link #scheduleLeftmostScrollForOpenedMatch} — тот же {@code getTextWidget()}).
     */
    private static void scheduleDataSetQueryTextReveal(Object dataSetsPage, TextSearchModelMatch match, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            try
            {
                Object embeddedEditor = Global.invoke(dataSetsPage, "getQueryEditor"); //$NON-NLS-1$
                if (embeddedEditor == null)
                {
                    if (attempt < 15)
                        scheduleDataSetQueryTextReveal(dataSetsPage, match, attempt + 1);
                    else
                        {
                        }
                    return;
                }
                Object viewerObj = Global.invoke(embeddedEditor, "getViewer"); //$NON-NLS-1$
                if (!(viewerObj instanceof SourceViewer sourceViewer))
                {
                    return;
                }
                StyledText widget = sourceViewer.getTextWidget();
                if (widget == null || widget.isDisposed())
                {
                    return;
                }
                int offset = match.getTextOffset();
                int length = match.getTextLength();
                if (offset < 0 || offset > widget.getCharCount())
                {
                    if (attempt < 15)
                        scheduleDataSetQueryTextReveal(dataSetsPage, match, attempt + 1);
                    else
                        {
                        }
                    return;
                }
                sourceViewer.setSelectedRange(offset, length);
                sourceViewer.revealRange(offset, length);
            }
            catch (Throwable t)
            {
            }
        });
    }

    /**
     * Под-панель «Поля» набора данных ({@code DataSets.getCurrentFieldsViewer()}) появляется/
     * обновляется асинхронно ПОСЛЕ выбора набора данных в дереве — повтор по таймеру, как
     * {@link #scheduleLeftmostScrollForOpenedMatch}. Класс под-панели/её колонок
     * ({@code DataSetsFieldsViewerBase.FieldsColumn}, вложенный enum) — из НЕэкспортированного
     * пакета {@code .datasets.fields}, поэтому его {@code Class} берём через classloader УЖЕ
     * полученного чужого экземпляра ({@code fieldsViewerBase.getClass().getClassLoader()}), а не
     * через собственный импорт — тот же приём, что и весь остальной рефлексивный доступ здесь.
     */
    private static void scheduleDataSetFieldReveal(Object dataSetsPage, EObject matchedObject,
            EStructuralFeature matchFeature, DataSetField field, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            try
            {
                Object fieldsViewerBase = Global.invoke(dataSetsPage, "getCurrentFieldsViewer"); //$NON-NLS-1$
                if (fieldsViewerBase == null)
                {
                    if (attempt < 10)
                        scheduleDataSetFieldReveal(dataSetsPage, matchedObject, matchFeature, field, attempt + 1);
                    else
                        {
                        }
                    return;
                }
                Object treeViewerObj = Global.invoke(fieldsViewerBase, "getViewer"); //$NON-NLS-1$
                if (treeViewerObj == null)
                {
                    return;
                }
                Global.invoke(treeViewerObj, "setSelection", //$NON-NLS-1$
                    (org.eclipse.jface.viewers.ISelection) new StructuredSelection(field), true);
                String featureName = findRowFeatureName(matchedObject, DataSetField.class, matchFeature);

                String enumConstantName = featureName != null ? DATASET_FIELD_COLUMN_BY_FEATURE.get(featureName) : null;
                if (enumConstantName == null)
                    return;
                Class<?> fieldsColumnEnumClass = fieldsViewerBase.getClass().getClassLoader()
                    .loadClass("com._1c.g5.v8.dt.dcs.ui.datasets.fields.DataSetsFieldsViewerBase$FieldsColumn"); //$NON-NLS-1$
                Object enumConstant = Global.invoke(fieldsColumnEnumClass, "valueOf", enumConstantName); //$NON-NLS-1$
                Object colIdxObj = Global.invoke(fieldsViewerBase, "getColumnIndex", enumConstant); //$NON-NLS-1$
                if (colIdxObj instanceof Integer col)
                    activateGridCell(treeViewerObj, col.intValue());
                else
                    {
                    }
            }
            catch (Throwable t)
            {
            }
        });
    }

    /**
     * Выделяет активную ячейку грида (не запуск inline-редактора — {@code editElement} требует
     * установленного {@code ColumnViewerEditor}, которого здесь, похоже, нет: редактирование
     * варианта настроек в этой таблице — через отдельный диалог/команду
     * ({@code VariantsEditHandler}/{@code SettingsSetTitleDialog}), не через grid-редактор;
     * вызов {@code editElement} молча ничего не делал). {@code TableEx.setCellSelection(Point)} —
     * штатный API самого грида для «активной ячейки» (аналог {@code FormTableInteraction}
     * в этом же плагине, но для чужого виджета). Работает и для {@code TableExViewer}, и для
     * {@code TableExTreeViewer} — оба отдают {@code TableEx} через {@code getTable()}.
     */
    private static void activateGridCell(Object viewerObj, int col)
    {
        scheduleActivateGridCell(viewerObj, col, 0);
    }

    /**
     * {@code getSelectionIndices()} сразу после {@code setSelection(...)} не всегда успевает
     * отразить выделение (грид/страница ещё не отрисовались — например, «Ресурсы» заполняются
     * асинхронно после переключения вкладки) — повтор по таймеру, как
     * {@link #scheduleLeftmostScrollForOpenedMatch}.
     */
    private static void scheduleActivateGridCell(Object viewerObj, int col, int attempt)
    {
        Object tableExObj = Global.invoke(viewerObj, "getTable"); //$NON-NLS-1$
        if (tableExObj == null)
        {
            return;
        }
        Object selectionIndicesObj = Global.invoke(tableExObj, "getSelectionIndices"); //$NON-NLS-1$
        if (!(selectionIndicesObj instanceof int[] selectionIndices) || selectionIndices.length == 0)
        {
            if (attempt < 10)
            {
                Display display = Display.getDefault();
                if (display != null && !display.isDisposed())
                    display.timerExec(50, () -> scheduleActivateGridCell(viewerObj, col, attempt + 1));
                return;
            }
            return;
        }
        Point cell = new Point(col, selectionIndices[0]);
        Global.invoke(tableExObj, "setCellSelection", cell); //$NON-NLS-1$
    }

    /**
     * Переключает верхнюю вкладку редактора СКД («Наборы данных»/«Настройки»/…) на ту, что
     * содержит {@code pageControl} — сам {@code DataCompositionSchemaEditor} не хранит свой
     * {@code CTabFolder} в поле (см. {@link #openDcsMatch}), поэтому ищем его обходом дерева
     * SWT-контролов вверх от страницы (публичный SWT API: {@code getParent()}/{@code getItems()}).
     */
    private static void activateEditorTabFor(Control pageControl)
    {
        if (pageControl == null || pageControl.isDisposed())
            return;
        for (Control parent = pageControl.getParent(); parent != null; parent = parent.getParent())
        {
            if (!(parent instanceof CTabFolder folder))
                continue;
            for (CTabItem item : folder.getItems())
            {
                Control itemControl = item.getControl();
                if (itemControl != pageControl && !isAncestorOf(itemControl, pageControl))
                    continue;
                folder.setSelection(item);
                Event event = new Event();
                event.item = item;
                event.widget = folder;
                folder.notifyListeners(SWT.Selection, event);
                return;
            }
            return;
        }
    }

    private static boolean isAncestorOf(Control ancestor, Control control)
    {
        if (ancestor == null)
            return false;
        for (Control cur = control; cur != null; cur = cur.getParent())
            if (cur == ancestor)
                return true;
        return false;
    }

    private static boolean isInsideDataCompositionSchema(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof DataCompositionSchema)
                return true;
        return false;
    }

    /** Управляемая форма — как и СКД, отдельный BM-ресурс ({@code eContainer()==null} у самой {@code Form}). */
    private static boolean isInsideForm(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof Form)
                return true;
        return false;
    }

    /**
     * Обычный реквизит/измерение/ресурс объекта конфигурации ({@code BasicFeature} — общий
     * интерфейс-предок {@code DbObjectAttribute} (реквизиты справочников/документов/...),
     * {@code RegisterAttribute}/{@code RegisterDimension}/{@code RegisterResource} (измерения и
     * ресурсы регистров) и т.п., подтверждено decompile/{@code javap} пакета
     * {@code com._1c.g5.v8.dt.metadata.mdclass}). Колонка «Свойство» в этом случае указывает на сам
     * реквизит/измерение/ресурс или на что-то внутри него (напр. «Ресурсы.Имя.Тип.Типы»).
     */
    private static boolean isInsideMdObjectMember(EObject leaf)
    {
        return findNearestMdObjectMember(leaf) != null;
    }

    /**
     * Ближайший к {@code leaf} (включая сам {@code leaf}) реквизит/измерение/ресурс МД-объекта.
     */
    private static EObject findNearestMdObjectMember(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof BasicFeature || isNestedMdObject(cur))
                return cur;
        return null;
    }

    /**
     * Вложенный объект метаданных без своего редактора — табличная часть, команда объекта,
     * значение перечисления и т.п. Как и реквизит, он выделяется в редакторе владельца, а его
     * свойства правятся только в панели «Свойства». Форма и макет объекта сюда не входят: у них
     * свои редакторы и свои переходы ({@link #openChildFormPropertyMatch}).
     */
    private static boolean isNestedMdObject(EObject object)
    {
        return object instanceof MdObject && object.eContainer() != null
            && !(object instanceof BasicForm) && !(object instanceof BasicTemplate);
    }

    /**
     * Вхождение в списке типов СОСТАВНОГО типа реквизита («Реквизиты.Касса.Тип.Типы»): поле «Тип»
     * панели «Свойства» показывает у такого реквизита только слово «Составной тип» — ни искомого
     * объекта, ни даже возможности его увидеть без открытия диалога «Редактирование типа данных».
     * Поэтому для этого случая вместо активации поля сразу открывается сам диалог с активной
     * строкой найденного объекта — как команда «Открыть связь» в дереве подписок (общий механизм
     * {@link TypeDescriptionDialogFlow}).
     *
     * <p>Одиночный тип сюда не попадает: там поле «Тип» само показывает нужный объект, и
     * достаточно его активировать (оверлей {@link TypeComboOverlayHook}) — открывать поверх него
     * модальный диалог было бы навязчиво.
     *
     * <p>Обязательное условие — {@code TypeDescription} является ПРЯМЫМ свойством объекта,
     * который показывает панель (реквизит/элемент формы) или редактор (сам МД-объект: определяемый
     * тип и т.п.). Иначе сюда попадали бы и вхождения вроде
     * «Элементы.Касса.ПутьКДанным.Objects.ValueType.Типы» у элемента формы (лог {@code propfocus}:
     * 31 попытка искала кнопку «…», хотя поле панели там — «Путь к данным», и в итоге не
     * активировалось вообще ничего).
     *
     * @return {@code null} — обычный случай (активация поля); иначе имена искомого типа для
     *         выделения в диалоге (пустой список — объект поиска определить не удалось, диалог
     *         просто открывается)
     */
    private static List<String> compositeTypeDialogTargets(Object matchObj, EObject leaf)
    {
        if (!(leaf instanceof TypeDescription typeDescription) || typeDescription.getTypes().size() < 2)
            return null;
        EObject owner = leaf.eContainer();
        if (owner == null
            || !(PropertyFieldFocus.isPanelMember(owner) || owner instanceof MdObject))
            return null;

        String targetName = referenceTargetName(matchObj);
        List<String> names = new ArrayList<>();
        if (targetName != null)
        {
            // Имя найденного типа берётся из самого списка типов и ОБА варианта — английский
            // («CatalogObject._ДемоКассы») и русский («СправочникОбъект._ДемоКассы»). Русский нужен
            // для дерева диалога: там группы подписаны по-русски («СправочникСсылка»,
            // «СправочникОбъект»), а без имени группы строка «_ДемоКассы» неоднозначна — тип
            // «СправочникОбъект._ДемоКассы» находился в группе «СправочникСсылка», которая в дереве
            // идёт раньше.
            for (TypeItem type : typeDescription.getTypes())
            {
                if (type == null || !isSameTypeName(type, targetName))
                    continue;
                for (String name : new String[] { type.getName(), type.getNameRu() })
                    if (name != null && !name.isBlank() && !names.contains(name))
                        names.add(name);
            }
            if (names.isEmpty())
                names.add(targetName);
        }
        return names;
    }

    /**
     * Вхождение в списке типов свойства «Тип» самого МД-объекта — определяемого типа
     * («ОпределяемыйТип.ВладелецЗначенийКлючейДоступа», колонка «Свойство» = «Тип.Типы») и
     * подобных. У такого объекта есть собственный редактор, и свойство «Тип» правится именно в
     * нём, а не в панели «Свойства», — то есть это ровно сценарий команды «Открыть связь» дерева
     * подписок ({@link EventHandlersOpenHandlerHook}), только вместо поля «Источник» поле «Тип».
     * Штатное открытие такого вхождения ничего дополнительно не делает: объект не реквизит и не
     * элемент формы, поэтому обе ветки панели «Свойства» его отбрасывают.
     *
     * @return {@code true}, если открытие обработано здесь (штатный {@code handleOpen} не нужен)
     */
    private static boolean openMdObjectTypeDialogMatch(EObject leaf, IWorkbenchPage workbenchPage,
            List<String> typeDialogTargets)
    {
        if (typeDialogTargets == null || leaf == null || workbenchPage == null)
            return false;
        if (!(leaf.eContainer() instanceof MdObject mdObject))
            return false;
        // Реквизит/измерение/ресурс — тоже MdObject (BasicFeature наследует MdObject), но своего
        // редактора у него нет: его «Тип» правится в панели «Свойства». Без этой проверки вхождение
        // «Реквизиты.Касса.Тип.Типы» уходило открывать редактор ДОКУМЕНТА и 40 попыток искало там
        // поле типа, которого нет вовсе (лог propfocus: «компонентов типа=0», «поле типа в
        // редакторе не найдено за 40 попыток»), — и не делало ничего.
        if (PropertyFieldFocus.isPanelMember(mdObject))
            return false;
        IEditorPart editor;
        try
        {
            editor = new OpenHelper(workbenchPage).openEditor(mdObject);
        }
        catch (RuntimeException e)
        {
            return false;
        }
        if (editor == null)
        {
            return false;
        }
        // Открытие вхождения обесценивает ожидание поля панели от предыдущего открытия: иначе тот
        // цикл продолжит драться за фокус уже в другом редакторе.
        PropertyFieldFocus.cancel();
        TypeDescriptionDialogFlow.openInEditor(editor, typeDialogTargets, null);
        return true;
    }

    /**
     * Вхождение в свойстве «Состав» объекта конфигурации: открывает редактор владельца, активирует
     * его страницу «Состав» и выделяет там строку найденного объекта.
     *
     * <p>Поддержаны два вида владельцев — их редакторы устроены одинаково (страница с деревом
     * {@code NavigatorTreeComponent}):
     * <ul>
     * <li>план обмена: вхождение — отдельный элемент состава ({@code ExchangePlanContentItem}),
     * объект берётся из него ({@code getMdObject()});</li>
     * <li>подсистема: состав — прямой список объектов, поэтому вхождение приходится на саму
     * подсистему, а искомый объект — цель ссылки ({@code BmReferenceMatch.getTarget()}).</li>
     * </ul>
     *
     * <p>Страницу переключает штатный {@code showEditorInput} (см. {@link #revealContentItem}), а
     * строку выделяет сам компонент дерева (см. {@link #selectContentRow}).
     *
     * @return {@code true}, если открытие обработано здесь (штатный {@code handleOpen} не нужен)
     */
    private static boolean openContentMatch(Object matchObj, EObject leaf, IWorkbenchPage workbenchPage)
    {
        if (leaf == null || workbenchPage == null)
            return false;

        MdObject owner;
        ContentKind kind;
        EStructuralFeature feature;
        String componentClass;
        MdObject target;
        EObject selectionObject;
        if (leaf instanceof ExchangePlanContentItem contentItem)
        {
            if (!(contentItem.eContainer() instanceof MdObject exchangePlan))
                return false;
            owner = exchangePlan;
            kind = ContentKind.NAVIGATOR_TREE;
            feature = MdClassPackage.Literals.EXCHANGE_PLAN__CONTENT;
            componentClass = EXCHANGE_PLAN_CONTENT_COMPONENT_CLASS;
            target = contentItem.getMdObject();
            selectionObject = contentItem;
        }
        else if (leaf instanceof Subsystem subsystem
            && resolveMatchFeature(matchObj) == MdClassPackage.Literals.SUBSYSTEM__CONTENT)
        {
            owner = subsystem;
            kind = ContentKind.NAVIGATOR_TREE;
            feature = MdClassPackage.Literals.SUBSYSTEM__CONTENT;
            componentClass = SUBSYSTEM_CONTENT_COMPONENT_CLASS;
            target = referenceTargetObject(matchObj) instanceof MdObject mdTarget ? mdTarget : null;
            selectionObject = target;
        }
        else if (isObjectRights(leaf))
        {
            owner = roleOfObjectRights(matchObj, leaf);
            if (owner == null)
                return false;
            kind = ContentKind.ROLE_RIGHTS;
            feature = MdClassPackage.Literals.ROLE__RIGHTS;
            componentClass = null;
            target = Global.invoke(leaf, "getObject") instanceof MdObject mdTarget ? mdTarget : null; //$NON-NLS-1$
            selectionObject = leaf;
        }
        else
            return false;

        if (target == null)
            return false;
        IEditorPart editor;
        try
        {
            editor = new OpenHelper(workbenchPage).openEditor(owner);
        }
        catch (RuntimeException e)
        {
            return false;
        }
        if (editor == null)
        {
            return false;
        }
        ContentTarget content = new ContentTarget(kind, feature, componentClass, target,
            selectionObject, null, null, null);
        if (kind == ContentKind.ROLE_RIGHTS)
            scheduleRoleContentReveal(editor, content);
        else
            scheduleContentReveal(editor, content, 0);
        return true;
    }

    /**
     * Собственные свойства формы объекта («Имя», «Синоним» у Обработка.Обработка1.Форма.Форма1)
     * правятся не в редакторе самой формы, а в панели «Свойства» при выделенной форме в редакторе
     * объекта-ВЛАДЕЛЬЦА: штатный {@code handleOpen} открывал бы редактор формы, где этих свойств
     * нет. Поэтому открывается редактор владельца, в нём выделяется строка нужной формы (тем же
     * способом, что и строка состава плана обмена, см. {@link #selectContentRow}), а поле свойства
     * активирует обычный цикл {@link PropertyFieldFocus}.
     *
     * <p>Общей формы это не касается: её владелец — конфигурация, свои свойства она показывает в
     * панели и без такого перехода.
     *
     * @return {@code true}, если открытие обработано здесь (штатный {@code handleOpen} не нужен)
     */
    private static boolean openChildFormPropertyMatch(EObject leaf, IWorkbenchPage workbenchPage,
            EStructuralFeature matchFeature, List<String> typeDialogTargets)
    {
        BasicForm form = nearestBasicForm(leaf);
        if (form == null || workbenchPage == null)
            return false;
        if (!(form.eContainer() instanceof MdObject owner) || owner instanceof Configuration)
            return openOwnFormPropertyInNavigator(form, leaf, workbenchPage, matchFeature, typeDialogTargets);
        EStructuralFeature formsFeature = form.eContainingFeature();
        if (formsFeature == null)
            return false;

        IEditorPart editor;
        try
        {
            editor = new OpenHelper(workbenchPage).openEditor(owner);
        }
        catch (RuntimeException e)
        {
            return false;
        }
        if (editor == null)
            return false;

        try
        {
            workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
        }
        catch (Exception e)
        {
        }
        // Порядок как у остальных переходов: цикл ожидания поля запускается ДО перехода — панель
        // подхватывает выделение асинхронно, а цикл к этому моменту уже крутится.
        PropertyFieldFocus.schedule(workbenchPage, leaf, matchFeature, typeDialogTargets);
        scheduleFormReveal(editor, owner, form, formsFeature, 0);
        return true;
    }

    /**
     * Собственные свойства общей формы («Имя» у ОбщаяФорма.Форма1). Владельца-объекта у неё нет,
     * а открыть редактор её объекта метаданных нечем: {@code OpenHelper.getFile} для
     * {@code BasicForm} берёт файл по ссылке {@code BASIC_FORM__FORM} — то есть {@code .form}
     * (декомпиляция), да и сам {@code .mdo} общей формы EDT открывает тем же редактором формы —
     * в панели тогда видна МОДЕЛЬ формы ({@code form.model.Form}), а не объект метаданных
     * (в логе: «палитра так и не показала CommonForm, в ней: Form»). Свойства объекта
     * метаданных панель показывает по выделению в навигаторе — его и делаем.
     *
     * <p>Вхождения ВНУТРИ свойств формы («Синоним» приходит как {@code LocalStringMapEntry})
     * сюда не попадают: для них штатный путь уже открывает нужный редактор — там
     * {@code getFile} берёт {@code getPlatformResource} → {@code .mdo}.
     *
     * @return {@code true}, если открытие обработано здесь
     */
    private static boolean openOwnFormPropertyInNavigator(BasicForm form, EObject leaf,
            IWorkbenchPage workbenchPage, EStructuralFeature matchFeature, List<String> typeDialogTargets)
    {
        if (leaf != form)
            return false; // вложенное свойство — штатный путь открывает редактор объекта сам
        try
        {
            workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
        }
        catch (Exception e)
        {
        }
        PropertyFieldFocus.schedule(workbenchPage, leaf, matchFeature, typeDialogTargets);
        // Именно revealAndActivate: панель «Свойства» показывает выделение АКТИВНОЙ части, и пока
        // активны результаты поиска, она остаётся пустой («палитра … в ней: empty» в логе).
        NavigatorReveal.revealAndActivate(form);
        return true;
    }

    /**
     * Редактор владельца уже показал в панели «Свойства» сам объект-владелец — значит своё
     * начальное выделение он выставил и наше выделение формы больше не перезапишет.
     */
    private static boolean ownerSelectionSettled(IEditorPart editor, MdObject owner)
    {
        IWorkbenchPage workbenchPage = editor.getSite() != null ? editor.getSite().getPage() : null;
        IViewPart view = workbenchPage != null ? PropertyFieldFocus.findPropertySheetView(workbenchPage) : null;
        Object page = view != null ? PropertyNameIdentifierHook.resolvePropertySheetPage(view) : null;
        return page != null && PropertyFieldFocus.paletteShowsObject(page, owner);
    }

    /** Ближайшая форма объекта метаданных (сам {@code leaf} тоже подходит). */
    private static BasicForm nearestBasicForm(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof BasicForm form)
                return form;
        return null;
    }

    /**
     * Ожидание готовности редактора владельца: страницы поднимаются заметно позже модели (та же
     * механика, что у {@link #scheduleContentReveal}).
     *
     * <p>Дополнительно ждём, когда редактор выставит СВОЁ выделение — сам объект-владелец
     * (в панели «Свойства» это видно как «палитра показывает Обработку»). Если выделить форму
     * раньше, редактор перезапишет выделение своим, и панель останется на владельце.
     */
    private static void scheduleFormReveal(IEditorPart editor, MdObject owner, BasicForm form,
            EStructuralFeature formsFeature, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= EXCHANGE_PLAN_MAX_ATTEMPTS)
            return;
        display.timerExec(attempt == 0 ? 0 : 150, () -> {
            // Форма из результатов поиска и форма в модели открытого редактора — разные экземпляры.
            EObject formInEditor = findFormInEditor(editor, formsFeature, form);
            if (formInEditor == null || !isRealFeaturePage(editor, formsFeature)
                || !ownerSelectionSettled(editor, owner))
            {
                scheduleFormReveal(editor, owner, form, formsFeature, attempt + 1);
                return;
            }
            ISelection selection = new StructuredSelection(formInEditor);
            Global.invokeVoid(editor, "setActiveFeature", formsFeature); //$NON-NLS-1$
            Global.invokeVoid(editor, "setActiveSelection", selection, //$NON-NLS-1$
                DtEditorSelectionProcessingPolicy.Immediate);
            Object model = Global.invoke(editor, "getModel"); //$NON-NLS-1$
            if (model instanceof EObject modelObject)
            {
                Global.invokeVoid(editor, "showEditorInput", //$NON-NLS-1$
                    DtEditorInputFactory.create(modelObject, formsFeature, selection));
            }
            scheduleFormRowSelect(editor, formInEditor, 0);
        });
    }

    /** Форма с тем же именем в модели открытого редактора владельца. */
    private static EObject findFormInEditor(IEditorPart editor, EStructuralFeature formsFeature,
            BasicForm form)
    {
        Object model = Global.invoke(editor, "getModel"); //$NON-NLS-1$
        if (!(model instanceof EObject modelObject) || modelObject.eClass() == null)
            return null;
        // Признак берётся у КЛАССА модели редактора: сам formsFeature пришёл из другого экземпляра.
        EStructuralFeature feature = modelObject.eClass().getEStructuralFeature(formsFeature.getName());
        if (feature == null)
            return null;
        Object forms = modelObject.eGet(feature);
        if (!(forms instanceof Iterable<?> iterable))
            return null;
        for (Object candidate : iterable)
        {
            if (candidate instanceof BasicForm candidateForm
                && candidateForm.getName() != null && candidateForm.getName().equals(form.getName()))
            {
                return candidateForm;
            }
        }
        return null;
    }

    /**
     * Выделение строки формы в списке форм страницы. Список наполняется после переключения
     * страницы, поэтому попытки повторяются, а после успеха выделение подтверждается — страница
     * может дозагрузить содержимое и сбросить его (та же механика, что у состава).
     */
    private static void scheduleFormRowSelect(IEditorPart editor, EObject formInEditor, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= 40)
            return;
        display.timerExec(attempt == 0 ? 0 : 150, () -> {
            if (selectFormRow(editor, formInEditor))
            {
                // Редактор дозагружается и возвращает своё выделение (панель снова показывает
                // владельца) — поэтому выделение подтверждается, пока панель не покажет форму.
                for (int delay : new int[] { 300, 800, 1500, 2500 })
                {
                    display.timerExec(delay, () -> {
                        if (!panelShowsForm(editor, formInEditor))
                            selectFormRow(editor, formInEditor);
                    });
                }
                return;
            }
            scheduleFormRowSelect(editor, formInEditor, attempt + 1);
        });
    }

    /** Панель «Свойства» показывает именно эту форму (а не владельца). */
    private static boolean panelShowsForm(IEditorPart editor, EObject formInEditor)
    {
        IWorkbenchPage workbenchPage = editor.getSite() != null ? editor.getSite().getPage() : null;
        IViewPart view = workbenchPage != null ? PropertyFieldFocus.findPropertySheetView(workbenchPage) : null;
        Object page = view != null ? PropertyNameIdentifierHook.resolvePropertySheetPage(view) : null;
        return page != null && PropertyFieldFocus.paletteShowsObject(page, formInEditor);
    }

    /**
     * Строку выделяет сам компонент списка ({@code setSelection(Collection)}) — выделение, которое
     * шлёт страница, до него не доходит (см. {@link #selectContentRow}). Класс компонента у разных
     * владельцев свой, поэтому компонент ищется не по имени класса, а по тому, что среди его
     * отображённых моделей есть наша форма.
     */
    private static boolean selectFormRow(IEditorPart editor, EObject formInEditor)
    {
        Object page = Global.invoke(editor, "getActivePageInstance"); //$NON-NLS-1$
        Object root = page != null ? Global.getField(page, "pageComponent") : null; //$NON-NLS-1$
        Object[] found = findComponentForModel(root, formInEditor, 0);
        if (found == null || !Global.invokeVoid(found[0], "setSelection", List.of(found[1]))) //$NON-NLS-1$
            return false;
        TreeViewer viewer = findContentTreeViewer(page);
        if (viewer != null && !viewer.getStructuredSelection().isEmpty())
        {
            Tree tree = viewer.getTree();
            if (tree != null && !tree.isDisposed() && tree.getSelectionCount() > 0)
                tree.showSelection();
        }
        return true;
    }

    /**
     * Компонент, среди отображённых моделей которого есть {@code target}.
     *
     * @return пара «компонент, его модель для {@code setSelection}» либо {@code null}
     */
    private static Object[] findComponentForModel(Object component, EObject target, int depth)
    {
        if (component == null || target == null || depth > 20)
            return null;
        Object mapper = Global.invoke(component, "getMapper"); //$NON-NLS-1$
        Object mappedModels = mapper != null ? Global.invoke(mapper, "getMappedModels") : null; //$NON-NLS-1$
        if (mappedModels instanceof Iterable<?> iterable)
        {
            for (Object candidate : iterable)
            {
                if (candidate == target || (candidate instanceof EObject candidateObject
                    && sameShownMdObject(candidateObject, target)))
                {
                    return new Object[] { component, candidate };
                }
            }
        }
        for (Object child : AefFieldFocus.childComponents(component))
        {
            Object[] found = findComponentForModel(child, target, depth + 1);
            if (found != null)
                return found;
        }
        return null;
    }

    /**
     * Чем на странице выделяется строка: дерево AEF-компонента (план обмена, подсистема) либо
     * секция объектов редактора роли — она не AEF, а обычный {@code TreeViewer} в
     * {@code ObjectsSection}.
     */
    private enum ContentKind
    {
        NAVIGATOR_TREE, ROLE_RIGHTS
    }

    /**
     * Куда переходить в редакторе владельца состава — см. {@link #openContentMatch}.
     * {@code rightName} задаётся только для {@link ContentKind#ROLE_RIGHTS} и только когда право
     * известно однозначно (двойной клик по проблеме права роли в панели «Проблемы конфигурации»,
     * см. {@link ProblemViewOpenTargetHook}): по нему колонка права прокручивается в видимую
     * область после выделения строки. {@code rightObject} — само право для точного поиска колонки.
     * {@code roleFilterText} задаётся при переходе из панели
     * проблем: перед выделением строки отбирает один объект в редакторе роли.
     * В остальных случаях — {@code null}.
     */
    private record ContentTarget(ContentKind kind, EStructuralFeature feature, String componentClass,
        MdObject target, EObject selectionObject, String rightName, EObject rightObject,
        String roleFilterText)
    {
    }

    /** Последний переход к правам в каждом редакторе; отменяет отложенные действия прежних событий открытия. */
    private static final Map<IEditorPart, ContentTarget> ACTIVE_ROLE_REVEALS = new java.util.WeakHashMap<>();

    private static void scheduleRoleContentReveal(IEditorPart editor, ContentTarget content)
    {
        ACTIVE_ROLE_REVEALS.put(editor, content);
        scheduleContentReveal(editor, content, 0);
    }

    private static boolean isCurrentRoleReveal(IEditorPart editor, ContentTarget content)
    {
        return content.kind() != ContentKind.ROLE_RIGHTS || ACTIVE_ROLE_REVEALS.get(editor) == content;
    }

    /**
     * Права роли на объект ({@code ObjectRights} из {@code com._1c.g5.v8.dt.rights.model}).
     * Бандл прав в {@code Require-Bundle} плагина не заявлен, поэтому проверка — по EMF-классу.
     */
    private static boolean isObjectRights(EObject leaf)
    {
        EClass eClass = leaf.eClass();
        return eClass != null && "ObjectRights".equals(eClass.getName()) //$NON-NLS-1$
            && eClass.getEPackage() != null && eClass.getEPackage().getNsURI() != null
            && eClass.getEPackage().getNsURI().contains("rights"); //$NON-NLS-1$
    }

    /**
     * Роль-владелец прав. Описание прав ({@code RoleDescription}) лежит в собственном BM-ресурсе,
     * поэтому если подъём по контейнерам до МД-объекта не удался — берём верхний объект вхождения
     * (тот же механизм, что даёт колонку «Путь»).
     */
    private static MdObject roleOfObjectRights(Object matchObj, EObject leaf)
    {
        for (EObject current = leaf.eContainer(); current != null; current = current.eContainer())
            if (current instanceof MdObject mdObject)
                return mdObject;
        return resolveMatchTopMdObject(matchObj) instanceof MdObject top ? top : null;
    }

    /** Объект, ссылки на который искали, — сам объект, а не его имя (см. {@link #referenceTargetName}). */
    private static EObject referenceTargetObject(Object matchObj)
    {
        try
        {
            if (!(matchObj instanceof BmReferenceMatch referenceMatch))
                return null;
            Optional<BmObjectMatch> target = referenceMatch.getTarget();
            if (target.isEmpty())
                return null;
            Optional<?> resolved = target.get().resolve();
            return resolved.isPresent() && resolved.get() instanceof EObject object ? object : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }
    /**
     * Ожидание готовности редактора владельца состава (~12 с при шаге 150 мс): страницы поднимаются
     * заметно позже модели, а у большой конфигурации — и позже нескольких секунд.
     */
    private static final int EXCHANGE_PLAN_MAX_ATTEMPTS = 80;

    /** Модель редактора наполняется асинхронно — ждём её так же, как поле панели «Свойства». */
    private static void scheduleContentReveal(IEditorPart editor, ContentTarget content, int attempt)
    {
        if (!isCurrentRoleReveal(editor, content))
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= EXCHANGE_PLAN_MAX_ATTEMPTS)
        {
            return;
        }
        display.timerExec(attempt == 0 ? 0 : 150, () -> {
            if (!isCurrentRoleReveal(editor, content))
                return;
            // Элемент состава плана обмена берём ИЗ МОДЕЛИ ОТКРЫТОГО РЕДАКТОРА: BM-объект из
            // результатов поиска и из редактора — разные экземпляры. У подсистемы состав — прямой
            // список объектов, отдельного элемента нет.
            EObject selectionObject = content.selectionObject() instanceof ExchangePlanContentItem
                ? findContentItem(editor, content.target()) : content.selectionObject();
            // Модель редактора доступна РАНЬШЕ его страниц: сразу после открытия редактор показывает
            // страницу загрузки, и getPageForFeatureOrDefault отдаёт её же для любого признака (лог:
            // «страница признака=DtGranularEditorProgressPage(editors.pages.loading)»). Переход,
            // сделанный в этот момент, уходит в никуда — ждём настоящую страницу признака.
            boolean pageReady = selectionObject != null && isRealFeaturePage(editor, content.feature());
            if (selectionObject == null || !pageReady)
            {
                scheduleContentReveal(editor, content, attempt + 1);
                return;
            }
            revealContentRow(editor, content, selectionObject, attempt);
        });
    }

    /** Страница загрузки редактора — не страница признака (см. {@link #scheduleContentReveal}). */
    private static final String LOADING_PAGE_ID = "editors.pages.loading"; //$NON-NLS-1$

    private static boolean isRealFeaturePage(IEditorPart editor, EStructuralFeature feature)
    {
        Object page = Global.invoke(editor, "getPageForFeatureOrDefault", feature); //$NON-NLS-1$
        return page != null && !LOADING_PAGE_ID.equals(Global.invoke(page, "getId")); //$NON-NLS-1$
    }

    /**
     * Переход к строке состава. {@code selectReveal} (он же {@code gotoSelection}) не годится:
     * прежде чем искать признак модели, он поднимается от объекта выделения вверх, пока у
     * контейнера есть свой контейнер (декомпиляция), — и для элемента состава это уводит его на
     * сам план обмена, у которого признака с планом обмена внутри, разумеется, нет; вызов проходит
     * без ошибки и без единого видимого действия (лог: «строка состава выделена», а на экране
     * ничего). Поэтому выполняется ровно то, что делает {@code gotoSelection} в удачной ветке, но
     * с уже известным признаком: {@code setActiveFeature} + {@code setActiveSelection(Immediate)} +
     * {@code showEditorInput} — последний и переключает редактор на страницу признака.
     */
    private static void revealContentRow(IEditorPart editor, ContentTarget content,
            EObject selectionObject, int attempt)
    {
        Object model = Global.invoke(editor, "getModel"); //$NON-NLS-1$
        EStructuralFeature feature = content.feature();
        ISelection selection = new StructuredSelection(selectionObject);
        Global.invokeVoid(editor, "setActiveFeature", feature); //$NON-NLS-1$
        Global.invokeVoid(editor, "setActiveSelection", selection, //$NON-NLS-1$
            DtEditorSelectionProcessingPolicy.Immediate);
        if (model instanceof EObject modelObject)
        {
            IDtEditorInput<?> input = DtEditorInputFactory.create(modelObject, feature, selection);
            Global.invokeVoid(editor, "showEditorInput", input); //$NON-NLS-1$
        }
        // Само выделение строки штатной цепочкой не доходит: страница шлёт
        // ClientSetSelectionEvent в сцену по ключу-признаку, а дерево (DtTreeView) обрабатывает
        // только TreeSetSelectionEvent — вызов «проходит», а на экране ничего. Выделяем строку
        // самим компонентом дерева, см. selectContentRow.
        if (content.kind() == ContentKind.ROLE_RIGHTS && content.roleFilterText() != null)
            scheduleRoleRightsFilter(editor, content, 0);
        else
            scheduleContentRowSelect(editor, content, 0);
    }

    /** Страница прав и её поле поиска появляются после открытия редактора. */
    private static void scheduleRoleRightsFilter(IEditorPart editor, ContentTarget content, int attempt)
    {
        if (!isCurrentRoleReveal(editor, content))
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= 40)
            return;
        display.timerExec(attempt == 0 ? 0 : 150, () -> {
            if (!isCurrentRoleReveal(editor, content))
                return;
            Object activePage = Global.invoke(editor, "getActivePageInstance"); //$NON-NLS-1$
            boolean applied = RightsEditorFilterHook.applyFilterText(activePage, content.roleFilterText());
            if (!applied)
            {
                scheduleRoleRightsFilter(editor, content, attempt + 1);
                return;
            }
            Object section = activePage != null ? Global.getField(activePage, "objectsSection") : null; //$NON-NLS-1$
            if (section != null && Global.getField(section, "viewer") instanceof TreeViewer viewer) //$NON-NLS-1$
                showRoleRightColumn(section, viewer, content.rightName(), content.rightObject());
            scheduleContentRowSelect(editor, content, 0);
        });
    }

    /**
     * Выделение строки объекта в дереве страницы «Состав». Дерево наполняется после переключения
     * страницы, поэтому попытки повторяются; после успеха выделение ещё раз подтверждается —
     * страница может дозагрузить содержимое и сбросить его.
     */
    private static void scheduleContentRowSelect(IEditorPart editor, ContentTarget content, int attempt)
    {
        if (!isCurrentRoleReveal(editor, content))
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= 40)
            return;
        display.timerExec(attempt == 0 ? 0 : 150, () -> {
            if (!isCurrentRoleReveal(editor, content))
                return;
            boolean selected = selectContentRow(editor, content);
            if (selected)
            {
                for (int delay : new int[] { 300, 800, 1500 })
                    display.timerExec(delay, () -> {
                        if (isCurrentRoleReveal(editor, content)
                            && (content.kind() != ContentKind.ROLE_RIGHTS
                                || !isRoleRightsRowSelected(editor, content)))
                            selectContentRow(editor, content);
                    });
                return;
            }
            scheduleContentRowSelect(editor, content, attempt + 1);
        });
    }

    /** Компонент дерева состава на странице «Состав» редактора плана обмена. */
    private static final String EXCHANGE_PLAN_CONTENT_COMPONENT_CLASS =
        "com._1c.g5.v8.dt.md.ui.editor.aef.descriptor.exchangeplan.ExchangePlanContentComponent"; //$NON-NLS-1$

    /** То же для подсистемы — тот же {@code NavigatorTreeComponent}, только своя страница. */
    private static final String SUBSYSTEM_CONTENT_COMPONENT_CLASS =
        "com._1c.g5.v8.dt.internal.md.ui.editors.subsystem.SubsystemEditorContentPageComponent"; //$NON-NLS-1$

    /** Ключ, под которым {@code DtTreeView} кладёт свой {@code TreeViewer} в данные контрола. */
    private static final String DT_TREE_VIEWER_KEY =
        "com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView.treeViewer"; //$NON-NLS-1$

    /**
     * Выделяет строку объекта в дереве состава ШТАТНЫМ способом самого компонента:
     * {@code DtDynamicTreeComponent.setSelection(Collection)} (public) сам переводит модель в
     * view model своим маппером и шлёт {@code TreeSetSelectionEvent} — а именно это событие
     * {@code DtTreeView.handleEventChannelEvent} и обрабатывает выделением строк
     * (декомпиляция). Выделение, которое шлёт сама страница
     * ({@code ClientSetSelectionEvent} в сцену по ключу-признаку), до дерева не доходит.
     *
     * <p>Модель для {@code setSelection} — элемент навигаторного дерева, поэтому берётся из
     * {@code getMapper().getMappedModels()}: сравнивать с объектом метаданных надёжнее, чем
     * угадывать тип обёртки. Если объект ещё не отображён (свёрнутая группа), пробуем сам
     * объект метаданных.
     *
     * @return {@code true}, если строка выделена
     */
    private static boolean selectContentRow(IEditorPart editor, ContentTarget content)
    {
        if (content.kind() == ContentKind.ROLE_RIGHTS)
            return selectRoleRightsRow(editor, content);
        Object page = Global.invoke(editor, "getActivePageInstance"); //$NON-NLS-1$
        Object root = page != null ? Global.getField(page, "pageComponent") : null; //$NON-NLS-1$
        Object component = findComponentByClass(root, content.componentClass(), 0);
        if (component == null)
            return false;

        MdObject target = content.target();
        Object mapper = Global.invoke(component, "getMapper"); //$NON-NLS-1$
        Object mappedModels = mapper != null ? Global.invoke(mapper, "getMappedModels") : null; //$NON-NLS-1$
        Object model = null;
        if (mappedModels instanceof Iterable<?> iterable)
        {
            for (Object candidate : iterable)
            {
                if (isModelFor(candidate, content.selectionObject(), target))
                {
                    model = candidate;
                    break;
                }
            }
        }
        // Объект ещё не отображён (свёрнутая группа) — пробуем сам объект метаданных.
        if (model == null)
            model = target;
        if (model == null || !Global.invokeVoid(component, "setSelection", List.of(model))) //$NON-NLS-1$
            return false;

        TreeViewer viewer = findContentTreeViewer(page);
        if (viewer == null || viewer.getStructuredSelection().isEmpty())
            return false;
        Tree tree = viewer.getTree();
        if (tree != null && !tree.isDisposed() && tree.getSelectionCount() > 0)
            tree.showSelection();
        return true;
    }

    /**
     * Строка объекта на странице «Права» редактора роли. Эта страница — не AEF: у неё своя секция
     * {@code ObjectsSection} с обычным {@code TreeViewer}, строки которого — {@code TreeViewerItem}
     * с {@code getEObject()}. Бандл прав в {@code Require-Bundle} не заявлен, поэтому доступ к
     * секции, её viewer и объекту строки — рефлексией.
     *
     * @return {@code true}, если строка выделена
     */
    private static boolean selectRoleRightsRow(IEditorPart editor, ContentTarget content)
    {
        Object page = Global.invoke(editor, "getActivePageInstance"); //$NON-NLS-1$
        Object section = page != null ? Global.getField(page, "objectsSection") : null; //$NON-NLS-1$
        if (section == null || !(Global.getField(section, "viewer") instanceof TreeViewer viewer) //$NON-NLS-1$
            || !(viewer.getContentProvider() instanceof ITreeContentProvider provider))
            return false;
        Object row = findRightsRow(provider, provider.getElements(viewer.getInput()), content.target(), 0);
        if (row == null)
            return false;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed()
            || !hasRenderedRightsRow(tree.getItems(), row, content.target()))
            return false;
        viewer.setSelection(new StructuredSelection(row), true);
        if (tree != null && !tree.isDisposed() && tree.getSelectionCount() > 0)
        {
            tree.showSelection();
            tree.setFocus();
        }
        if (content.roleFilterText() != null)
        {
            Object selected = viewer.getStructuredSelection().getFirstElement();
            Object selectedObject = Global.invoke(selected, "getEObject"); //$NON-NLS-1$
            boolean targetSelected = selectedObject instanceof EObject md
                && sameShownMdObject(md, content.target());
            if (tree == null || tree.isDisposed() || tree.getSelectionCount() == 0 || !targetSelected)
                return false;
        }
        showRoleRightColumn(section, viewer, content.rightName(), content.rightObject());
        return true;
    }

    private static boolean hasRenderedRightsRow(TreeItem[] items, Object row, MdObject target)
    {
        for (TreeItem item : items)
        {
            Object data = item.getData();
            if (data == row || Global.invoke(data, "getEObject") instanceof EObject md //$NON-NLS-1$
                && sameShownMdObject(md, target))
                return true;
            if (hasRenderedRightsRow(item.getItems(), row, target))
                return true;
        }
        return false;
    }

    private static boolean isRoleRightsRowSelected(IEditorPart editor, ContentTarget content)
    {
        Object page = Global.invoke(editor, "getActivePageInstance"); //$NON-NLS-1$
        Object section = page != null ? Global.getField(page, "objectsSection") : null; //$NON-NLS-1$
        if (!(Global.getField(section, "viewer") instanceof TreeViewer viewer)) //$NON-NLS-1$
            return false;
        Tree tree = viewer.getTree();
        Object selected = viewer.getStructuredSelection().getFirstElement();
        Object selectedObject = Global.invoke(selected, "getEObject"); //$NON-NLS-1$
        return tree != null && !tree.isDisposed() && tree.getSelectionCount() > 0
            && selectedObject instanceof EObject md && sameShownMdObject(md, content.target());
    }

    /**
     * Прокручивает колонку права {@code rightName} в видимую область (само право не выделяется —
     * дерево {@code SWT.SINGLE}). Соответствие «индекс колонки → право» {@code ObjectsSection}
     * держит в поле {@code columnRight}; сверяем по русскому и английскому имени права и по
     * тексту заголовка колонки.
     */
    private static void showRoleRightColumn(Object section, TreeViewer viewer, String rightName,
        EObject rightObject)
    {
        Tree tree = viewer != null ? viewer.getTree() : null;
        if ((rightName == null || rightName.isBlank()) && rightObject == null
            || tree == null || tree.isDisposed())
            return;
        String wanted = rightName != null ? rightName.trim() : ""; //$NON-NLS-1$
        if (!(Global.getField(section, "columnRight") instanceof Map<?, ?> columnRight)) //$NON-NLS-1$
            return;
        Integer chosenIndex = null;
        for (Map.Entry<?, ?> entry : columnRight.entrySet())
        {
            if (!(entry.getKey() instanceof Integer index) || entry.getValue() == null)
                continue;
            String nameRu = asString(Global.invoke(entry.getValue(), "getNameRu")); //$NON-NLS-1$
            String name = asString(Global.invoke(entry.getValue(), "getName")); //$NON-NLS-1$
            boolean modelMatch = sameRoleRight(entry.getValue(), rightObject);
            if (index < 0 || index >= tree.getColumnCount()
                || !modelMatch && !wanted.equalsIgnoreCase(nameRu) && !wanted.equalsIgnoreCase(name))
                continue;
            if (modelMatch)
            {
                chosenIndex = index;
                break;
            }
            if (chosenIndex == null)
                chosenIndex = index;
        }
        if (chosenIndex != null)
        {
            TreeColumn column = tree.getColumn(chosenIndex);
            if (column != null && !column.isDisposed())
            {
                tree.showColumn(column);
                FormTreeInteraction interaction = FormTreeInteraction.installHighlightOnly(tree, viewer);
                if (interaction != null)
                    interaction.activateColumn(chosenIndex);
            }
            return;
        }
    }

    private static boolean sameRoleRight(Object candidate, EObject rightObject)
    {
        if (candidate == rightObject && rightObject != null)
            return true;
        return candidate instanceof EObject right && rightObject != null
            && EcoreUtil.getURI(right).equals(EcoreUtil.getURI(rightObject));
    }

    private static String asString(Object value)
    {
        return value instanceof String s ? s : null;
    }

    private static String eClassName(EObject object)
    {
        return object == null ? "null" //$NON-NLS-1$
            : object.eClass() != null ? object.eClass().getName() : object.getClass().getName();
    }

    /**
     * Открывает редактор роли на странице «Права» и выделяет строку объекта, для которого право
     * роли задано ({@code markerObject} — {@code ObjectRight}/{@code ObjectRights} или
     * {@code RoleDescription} из
     * {@code com._1c.g5.v8.dt.rights.model}, обычно объект проблемы из панели «Проблемы
     * конфигурации»). Переиспользует ту же механику перехода, что и открытие вхождения прав роли
     * из результатов поиска по конфигурации ({@link #openContentMatch}).
     *
     * @param rightName имя права для прокрутки его колонки в видимую область либо {@code null}
     * @return {@code true}, если открытие обработано здесь
     */
    static boolean revealRoleRightsRow(IWorkbenchPage page, EObject markerObject, String rightName,
        String markerMessage)
    {
        if (page == null || markerObject == null)
            return false;
        EObject rights = markerObject;
        EObject rightObject = null;
        while (rights != null && !isObjectRights(rights))
        {
            if ("ObjectRight".equals(eClassName(rights))) //$NON-NLS-1$
                rightObject = Global.invoke(rights, "getRight") instanceof EObject right //$NON-NLS-1$
                    ? right : null;
            rights = rights.eContainer();
        }
        if (rights == null && "RoleDescription".equals(eClassName(markerObject))) //$NON-NLS-1$
        {
            String targetName = roleProblemTargetName(markerMessage, rightName);
            if (targetName == null)
                return false;
            IEditorPart roleEditor = openRoleRightsEditor(page, markerObject);
            if (roleEditor == null)
                return false;
            IProject project = Global.getActiveProject(roleEditor, false);
            EObject resolved = GoToDefinition.resolveEObjectForFullName(targetName, page, project);
            String resolvedName = resolved != null ? GetRef.eObjectToFullName(resolved) : null;
            if (!(resolved instanceof MdObject target) || !targetName.equals(resolvedName))
                return true;
            scheduleRoleContentReveal(roleEditor, new ContentTarget(ContentKind.ROLE_RIGHTS,
                MdClassPackage.Literals.ROLE__RIGHTS, null, target, markerObject, rightName, null,
                roleRightsFilterText(target)));
            return true;
        }
        if (rights == null)
            return false;
        Object targetObj = Global.invoke(rights, "getObject"); //$NON-NLS-1$
        if (targetObj instanceof EObject proxy && proxy.eIsProxy())
            targetObj = EcoreUtil.resolve(proxy, rights);
        if (!(targetObj instanceof MdObject target))
            return false;

        IEditorPart editor = openRoleRightsEditor(page, rights);
        if (editor == null)
            return false;
        scheduleRoleContentReveal(editor, new ContentTarget(ContentKind.ROLE_RIGHTS,
            MdClassPackage.Literals.ROLE__RIGHTS, null, target, rights, rightName, rightObject,
            roleRightsFilterText(target)));
        return true;
    }

    /** Имя объекта из сообщения вида «Право "имя" ... "объект"»; сверяем и имя права. */
    private static String roleProblemTargetName(String message, String rightName)
    {
        String prefix = "Право \""; //$NON-NLS-1$
        if (message == null || !message.startsWith(prefix) || !message.endsWith("\"")) //$NON-NLS-1$
            return null;
        int rightEnd = message.indexOf('"', prefix.length());
        if (rightEnd <= prefix.length())
            return null;
        String describedRight = message.substring(prefix.length(), rightEnd);
        if (rightName == null || !describedRight.equals(rightName))
            return null;
        int targetStart = message.indexOf('"', rightEnd + 1);
        if (targetStart < 0 || targetStart >= message.length() - 2)
            return null;
        String targetName = message.substring(targetStart + 1, message.length() - 1);
        return targetName.indexOf('"') < 0 ? targetName : null;
    }

    /** Ссылка МД в поиске дерева прав начинается с имени группы во множественном числе. */
    private static String roleRightsFilterText(MdObject target)
    {
        String fullName = GetRef.eObjectToFullName(target);
        if (fullName == null || fullName.isBlank())
            return null;
        int dot = fullName.indexOf('.');
        if (dot < 0)
            return fullName;
        String group = MdTypeMapping.ruSingularToGroupPlural(fullName.substring(0, dot));
        return (group != null ? group : fullName.substring(0, dot)) + fullName.substring(dot);
    }

    /**
     * Редактор роли по описанию прав. Владелец-{@code Role} у {@code RoleDescription} лежит в
     * отдельном BM-ресурсе, поэтому пробуем по очереди: найденный подъёмом по контейнерам МД-объект,
     * само описание прав, объект прав.
     */
    private static IEditorPart openRoleRightsEditor(IWorkbenchPage page, EObject rights)
    {
        for (EObject candidate : new EObject[] {roleOfObjectRights(null, rights), rights.eContainer(), rights})
        {
            if (candidate == null)
                continue;
            try
            {
                IEditorPart editor = new OpenHelper(page).openEditor(candidate);
                if (editor != null)
                    return editor;
            }
            catch (RuntimeException e)
            {
                // следующий кандидат
            }
        }
        return null;
    }

    private static Object findRightsRow(ITreeContentProvider provider, Object[] rows, MdObject target,
            int depth)
    {
        if (rows == null || target == null || depth > 4)
            return null;
        for (Object row : rows)
        {
            if (row == null)
                continue;
            if (Global.invoke(row, "getEObject") instanceof EObject rowObject //$NON-NLS-1$
                && sameShownMdObject(rowObject, target))
                return row;
            Object found = findRightsRow(provider, provider.getChildren(row), target, depth + 1);
            if (found != null)
                return found;
        }
        return null;
    }

    /** Модель строки дерева соответствует элементу состава либо его объекту метаданных. */
    private static boolean isModelFor(Object candidate, EObject contentObject, MdObject target)
    {
        if (candidate == contentObject || candidate == target)
            return true;
        if (candidate instanceof EObject candidateObject)
            return (contentObject != null && sameShownMdObject(candidateObject, contentObject))
                || (target != null && sameShownMdObject(candidateObject, target));
        return false;
    }

    private static Object findComponentByClass(Object component, String className, int depth)
    {
        if (component == null || depth > 20)
            return null;
        if (className.equals(component.getClass().getName()))
            return component;
        for (Object child : AefFieldFocus.childComponents(component))
        {
            Object found = findComponentByClass(child, className, depth + 1);
            if (found != null)
                return found;
        }
        return null;
    }

    /**
     * {@code TreeViewer} дерева состава: {@code DtTreeView} кладёт его в данные созданного
     * контрола под {@link #DT_TREE_VIEWER_KEY} (декомпиляция) — надёжнее, чем угадывать по вёрстке.
     */
    private static TreeViewer findContentTreeViewer(Object page)
    {
        Object control = page != null ? Global.invoke(page, "getPartControl") : null; //$NON-NLS-1$
        return control instanceof Composite composite && !composite.isDisposed()
            ? findTreeViewerInData(composite, 0) : null;
    }

    private static TreeViewer findTreeViewerInData(Composite composite, int depth)
    {
        if (composite.isDisposed() || depth > 20)
            return null;
        if (composite.getData(DT_TREE_VIEWER_KEY) instanceof TreeViewer viewer)
            return viewer;
        for (Control child : composite.getChildren())
        {
            if (child instanceof Composite childComposite)
            {
                TreeViewer found = findTreeViewerInData(childComposite, depth + 1);
                if (found != null)
                    return found;
            }
        }
        return null;
    }


    private static ExchangePlanContentItem findContentItem(IEditorPart editor, MdObject target)
    {
        Object model = Global.invoke(editor, "getModel"); //$NON-NLS-1$
        if (!(model instanceof ExchangePlan exchangePlan))
            return null;
        for (ExchangePlanContentItem item : exchangePlan.getContent())
        {
            if (item != null && sameShownMdObject(item.getMdObject(), target))
                return item;
        }
        return null;
    }

    /** Один и тот же объект метаданных из разных резолвов: BM-идентификатор, затем EMF-URI. */
    private static boolean sameShownMdObject(EObject a, EObject b)
    {
        if (a == null || b == null)
            return false;
        if (sameBmObject(a, b))
            return true;
        try
        {
            URI uriA = EcoreUtil.getURI(a);
            return uriA != null && uriA.equals(EcoreUtil.getURI(b));
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /** Тип из списка — это и есть найденный объект (сравнение по обоим вариантам имени). */
    private static boolean isSameTypeName(TypeItem type, String targetName)
    {
        for (String name : new String[] { type.getName(), type.getNameRu() })
        {
            if (name == null || name.isBlank())
                continue;
            if (name.equalsIgnoreCase(targetName))
                return true;
        }
        return false;
    }

    /**
     * Имя объекта, ссылки на который искали ({@code BmReferenceMatch.getTarget()} — второй
     * BM-объект вхождения, в отличие от {@code getSource()}, где ссылка найдена).
     *
     * @return {@code null} для поиска другого вида (текстовый поиск цели не имеет)
     */
    private static String referenceTargetName(Object matchObj)
    {
        try
        {
            if (!(matchObj instanceof BmReferenceMatch referenceMatch))
                return null;
            Optional<BmObjectMatch> target = referenceMatch.getTarget();
            if (target.isEmpty())
                return null;
            Optional<?> resolved = target.get().resolve();
            if (resolved.isEmpty() || !(resolved.get() instanceof EObject targetObject))
                return null;
            Object name = Global.invoke(targetObject, "getName"); //$NON-NLS-1$
            return name instanceof String text && !text.isBlank() ? text : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Переход к элементу формы и его свойству из результатов поиска и мастера удаления. */
    private static boolean openFormReference(EObject leaf, IWorkbenchPage page,
        EStructuralFeature feature, List<String> typeTargets)
    {
        EObject formChild = findNearestFormChild(leaf);
        if (formChild == null || !GoToDefinition.openTopLevelFormElement(formChild, page))
            return false;
        try
        {
            page.showView(IPageLayout.ID_PROP_SHEET);
        }
        catch (Exception e)
        {
        }
        PropertyFieldFocus.schedule(page, leaf, feature, typeTargets);
        return true;
    }

    /**
     * Вхождение внутри реквизита МД, но не в самом реквизите (Синоним.ru, Подсказка.ru, Тип.Типы…):
     * открывает ближайший {@code BasicFeature} через 1-arg {@code OpenHelper.openEditor} (как
     * {@link GoToDefinition#openTopLevelFormElement}) и фокусирует поле панели «Свойства».
     * Штатный {@code handleOpen} здесь не вызываем — иначе OpenHelper поднимает selection=leaf до
     * MdObject с feature={@code attributes} и редактор активирует группу «Реквизиты».
     *
     * <p>Порядок как у рабочего плоского случая (Комментарий): сначала {@code showView} +
     * {@link PropertyFieldFocus#schedule}, затем {@code openEditor} — панель подхватывает
     * выделение асинхронно, а цикл ожидания уже крутится. Если планировать фокус после
     * {@code openEditor}, палитра часто ещё не переключена на реквизит.
     *
     * @return {@code true}, если открытие обработано здесь (штатный {@code handleOpen} не нужен)
     */
    static void openMetadataReferenceProperty(EObject object, EStructuralFeature feature)
    {
        IWorkbenchPage page = Global.getActivePage();
        if (page == null || object == null || feature == null)
            return;
        if (openNestedMdObjectMemberMatch(object, page, feature, null))
            return;
        Global.tempLog("broken-links-project", "open property uri=" + EcoreUtil.getURI(object)
            + " class=" + object.eClass().getName() + " feature=" + feature.getName());
        if (openChildFormPropertyMatch(object, page, feature, null))
            return;
        if (isInsideForm(object) && FormEditorHook.openFormElement(page, object) != null)
        {
            try
            {
                page.showView(IPageLayout.ID_PROP_SHEET);
                PropertyFieldFocus.schedule(page, object, feature, null);
            }
            catch (Exception error)
            {
                Global.tempLog("broken-links-project", "open form property failed " + error);
            }
            return;
        }
        if (openEditorPageOfProperty(page, object, feature))
            return;
        try
        {
            page.showView(IPageLayout.ID_PROP_SHEET);
            PropertyFieldFocus.schedule(page, object, feature, null);
            if (new OpenHelper(page).openEditor(object) == null)
                PropertyFieldFocus.cancel();
        }
        catch (Exception error)
        {
            PropertyFieldFocus.cancel();
            Global.tempLog("broken-links-project", "open property failed uri=" + EcoreUtil.getURI(object)
                + " feature=" + feature.getName() + " error=" + error);
        }
    }

    /**
     * Открывает редактор объекта на странице, которой EDT сопоставила свойство
     * ({@code EditorPageDescriptor.getFeatures()}): «Состав» функциональной опции, «Владельцы»
     * справочника. Для свойства вложенной записи состава страница ищется по свойству владельца,
     * которое эту запись содержит.
     *
     * @return {@code false}, если у свойства нет своей страницы — его показывает панель «Свойства»
     */
    private static boolean openEditorPageOfProperty(IWorkbenchPage workbenchPage, EObject object,
            EStructuralFeature feature)
    {
        try
        {
            EObject top = EcoreUtil.getRootContainer(object);
            OpenHelper helper = new OpenHelper(workbenchPage);
            var input = helper.getEditorInput(top, null, null);
            String editorId = input != null ? helper.getEditorId(input) : null;
            if (editorId == null)
                return false;
            // Тот же реестр, которым DtGranularEditor.addPages наполняет редактор.
            List<EditorPageDescriptor> pages = IEditorPagesRegistry.INSTANCE.getEditorPages(editorId, top);
            String pageId = null;
            EObject owner = object;
            for (EStructuralFeature property = feature; pageId == null && owner != null && property != null;
                property = owner.eContainingFeature(), owner = owner.eContainer())
                for (EditorPageDescriptor descriptor : pages)
                    if (descriptor.getFeatures().contains(property))
                    {
                        pageId = descriptor.getPageId();
                        break;
                    }
            if (pageId == null)
                return false;
            IEditorPart editor = helper.openEditor(top);
            Global.tempLog("broken-links-project", "open page uri=" + EcoreUtil.getURI(object)
                + " feature=" + feature.getName() + " page=" + pageId
                + " editor=" + (editor != null ? editor.getClass().getName() : null));
            if (!(editor instanceof DtGranularEditor<?> granular))
                return false;
            activateEditorPage(granular, pageId, feature, 0);
            return true;
        }
        catch (Exception error)
        {
            Global.tempLog("broken-links-project", "open page failed uri=" + EcoreUtil.getURI(object)
                + " feature=" + feature.getName() + " error=" + error);
            return false;
        }
    }

    /**
     * Только что открытый редактор показывает страницу загрузки и добавляет свои страницы позже —
     * до этого {@code setActivePage} возвращает {@code null}. Повтор до ~4 с.
     *
     * <p>Ожидание относится только к появлению страницы. Когда страница уже выбрана, а поля свойства
     * на ней нет (свойство вложенного объекта правится в панели «Свойства»), повторять нечего:
     * каждая попытка заново активирует страницу и обходит её сцену в потоке интерфейса. На
     * достройку сцены свежей страницы даётся {@link #PAGE_FIELD_ATTEMPTS} попытки.
     */
    private static void activateEditorPage(DtGranularEditor<?> editor, String pageId,
        EStructuralFeature feature, int attempt)
    {
        activateEditorPage(editor, pageId, feature, attempt, 0);
    }

    private static final int PAGE_FIELD_ATTEMPTS = 3;

    private static void activateEditorPage(DtGranularEditor<?> editor, String pageId,
        EStructuralFeature feature, int attempt, int fieldAttempt)
    {
        boolean selected = editor.setActivePage(pageId) != null;
        boolean focused = false;
        if (selected)
        {
            Object pageInstance = Global.invoke(editor, "getActivePageInstance");
            Object scene = pageInstance != null ? Global.invoke(pageInstance, "getScene") : null;
            Object field = scene != null ? PropertyFieldFocus.findFieldComponent(scene, List.of(feature)) : null;
            focused = field != null && AefFieldFocus.focusComponent(scene, field);
        }
        Global.tempLog("broken-links-project", "focus editor page=" + pageId + " feature=" + feature.getName()
            + " selected=" + selected + " focused=" + focused + " attempt=" + attempt);
        int fieldAttempts = selected ? fieldAttempt + 1 : 0;
        if (focused || attempt >= 40 || fieldAttempts >= PAGE_FIELD_ATTEMPTS)
        {
            Global.tempLog("broken-links-project", "activate page=" + pageId + " selected=" + selected
                + " attempt=" + attempt + " fieldAttempts=" + fieldAttempts);
            return;
        }
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            if (editor.getSite() != null && editor.getSite().getPage() != null
                && editor.getSite().getPage().findEditor(editor.getEditorInput()) == editor)
                activateEditorPage(editor, pageId, feature, attempt + 1, fieldAttempts);
        });
    }

    private static boolean openNestedMdObjectMemberMatch(EObject leaf, IWorkbenchPage workbenchPage,
            EStructuralFeature matchFeature, List<String> typeDialogTargets)
    {
        EObject member = findNearestMdObjectMember(leaf);
        if (member == null || member == leaf)
            return false;
        try
        {
            workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
        }
        catch (Exception e)
        {
        }
        // Ждём палитру ДО openEditor — тот же порядок, что showView+schedule → handleOpen
        // для «Комментарий»; иначе первые попытки фокуса идут в ещё старую палитру.
        PropertyFieldFocus.schedule(workbenchPage, leaf, matchFeature, typeDialogTargets);
        try
        {
            if (new OpenHelper(workbenchPage).openEditor(member) == null)
            {
                PropertyFieldFocus.cancel();
                return false;
            }
        }
        catch (RuntimeException e)
        {
            PropertyFieldFocus.cancel();
            return false;
        }
        return true;
    }

    private static String describeEObject(EObject obj)
    {
        if (obj == null)
            return "null"; //$NON-NLS-1$
        String name = null;
        try
        {
            Object n = Global.invoke(obj, "getName"); //$NON-NLS-1$
            if (n != null)
                name = String.valueOf(n);
        }
        catch (Exception e)
        {
        }
        return obj.eClass().getName() + (name != null ? "(" + name + ")" : "") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "@" + Integer.toHexString(System.identityHashCode(obj)); //$NON-NLS-1$
    }

    private static String featureName(EStructuralFeature feature)
    {
        return feature != null ? feature.getName() : "null"; //$NON-NLS-1$
    }

    /**
     * Ближайший к {@code leaf} (включая сам {@code leaf}) предок-реквизит/команда/параметр/элемент
     * формы ({@code AbstractFormAttribute}/{@code FormCommand}/{@code FormParameter}/{@code FormField}).
     * Имена элементов формы уникальны во ВСЁМ дереве формы (в отличие от более ранней версии,
     * искавшей элемент на фиксированной "глубине" — вложенность {@code FormField} может быть любой,
     * а самый внутренний элемент однозначно идентифицирует место вхождения). См.
     * {@link GoToDefinition#openTopLevelFormElement}.
     */
    private static EObject findNearestFormChild(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof FormField || cur instanceof AbstractFormAttribute
                || cur instanceof FormCommand || cur instanceof FormParameter)
                return cur;
        return null;
    }

    /** Табличный документ (Moxel) — как и СКД/форма, отдельный BM-ресурс. */
    private static boolean isInsideSpreadsheetDocument(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof SpreadsheetDocument)
                return true;
        return false;
    }

    /**
     * Открывает редактор справочной информации ({@code MdHelpContentEditor}) вместо редактора
     * объекта-владельца. Тот же вызов, что {@code OpenMdHelpContentAction}:
     * {@code OpenHelper.openEditor(mdObject, helpFeature)} — маршрутизация через
     * {@code objectEditorInformation feature="help"} в {@code md.help.ui}.
     *
     * @return {@code true}, если совпадение — справочная информация и редактор открыт
     */
    private static boolean openHelpContentMatch(Object matchObj, IWorkbenchPage workbenchPage)
    {
        if (matchObj == null || workbenchPage == null)
            return false;
        try
        {
            MdObject mdObject = null;
            TextSearchFileMatch fileMatch = null;
            if (matchObj instanceof TextSearchFileMatch fm)
            {
                if (!isHelpContentFile(fm.getFile()))
                    return false;
                fileMatch = fm;
                // BM-топ для справки формы — документ/справочник, а путь HTML задаёт саму форму.
                EObject fileOwner = GitChangedFileMenuHook.resolveEObject(fm.getFile());
                if (fileOwner instanceof MdObject md)
                    mdObject = md;
                else
                {
                    // Для справки конфигурации файловый резолвер не возвращает объект.
                    // BM-топ допустим лишь при совпадении полного имени с владельцем файла.
                    MdObject top = resolveMatchTopAsMdObject(matchObj);
                    String fileFullName = GetRef.pathToFullName(fm.getFile().getProjectRelativePath().toString());
                    if (top != null && fileFullName != null
                        && fileFullName.equals(GetRef.eObjectToFullName(top)))
                        mdObject = top;
                }
            }
            else
            {
                EObject leaf = resolveMatchLeaf(matchObj);
                if (leaf == null || !isInsideHelp(leaf))
                    return false;
                mdObject = GoToDefinition.findContainingMdObject(leaf);
            }
            IEditorPart editor = openMdHelpEditor(mdObject, workbenchPage);
            if (editor == null)
                return false;
            if (fileMatch != null)
                scheduleRevealInHelpEditor(workbenchPage, editor,
                    fileMatch.getFileOffset(), Math.max(fileMatch.getTextLength(), 1), 0);
            return true;
        }
        catch (Exception e)
        {
            log("openHelpContentMatch: " + e); //$NON-NLS-1$
            return false;
        }
    }

    /** Файл справочной информации: {@code …/Help/<lang>.html}. */
    private static boolean isHelpContentFile(IFile file)
    {
        if (file == null)
            return false;
        IPath path = file.getProjectRelativePath();
        if (path == null || path.segmentCount() < 2)
            return false;
        if (!"html".equalsIgnoreCase(path.getFileExtension())) //$NON-NLS-1$
            return false;
        return "Help".equalsIgnoreCase(path.segment(path.segmentCount() - 2)); //$NON-NLS-1$
    }

    private static boolean isInsideHelp(EObject leaf)
    {
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            if (cur instanceof Help || cur instanceof HelpPage)
                return true;
        return false;
    }

    private static MdObject resolveMatchTopAsMdObject(Object match)
    {
        EObject top = resolveMatchTopMdObject(match);
        return top instanceof MdObject md ? md : null;
    }

    /**
     * Как {@code OpenMdHelpContentAction.run()}: feature типа {@code Help} + 2-arg
     * {@link OpenHelper#openEditor(EObject, EStructuralFeature)}.
     *
     * @return открытый редактор или {@code null}
     */
    private static IEditorPart openMdHelpEditor(MdObject mdObject, IWorkbenchPage workbenchPage)
    {
        if (mdObject == null)
            return null;
        EReference helpFeature = findHelpFeature(mdObject.eClass());
        if (helpFeature == null)
            return null;
        try
        {
            return new OpenHelper(workbenchPage).openEditor(mdObject, helpFeature);
        }
        catch (RuntimeException e)
        {
            log("openMdHelpEditor: " + e.getMessage()); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Переключает {@code HtmlMultiPageEditor} на вкладку исходника HTML и выделяет вхождение
     * ({@code selectAndReveal}) — как {@code FileSearchResultsHook.revealMatchInEditor}.
     * Редактор/страницы поднимаются асинхронно — повтор до готовности {@code ITextEditor}.
     */
    private static void scheduleRevealInHelpEditor(IWorkbenchPage workbenchPage, IEditorPart opened,
            int offset, int length, int attempt)
    {
        if (workbenchPage == null || offset < 0)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        int delay = attempt == 0 ? 50 : 100;
        display.timerExec(delay, () -> {
            if (display.isDisposed())
                return;
            IEditorPart editor = opened;
            if (editor == null || editor.getSite() == null)
                editor = workbenchPage.getActiveEditor();
            ITextEditor textEditor = resolveHelpTextEditor(editor);
            if (textEditor == null)
            {
                if (attempt < 15)
                    scheduleRevealInHelpEditor(workbenchPage, opened, offset, length, attempt + 1);
                return;
            }
            activateHelpHtmlSourcePage(editor, textEditor);
            try
            {
                textEditor.selectAndReveal(offset, length);
                Object widgetObj = textEditor.getAdapter(Control.class);
                if (widgetObj instanceof StyledText widget)
                    SearchMatchScrollSupport.applyLeftmost(widget, offset, offset + Math.max(0, length));
            }
            catch (Exception e)
            {
                if (attempt < 15)
                    scheduleRevealInHelpEditor(workbenchPage, opened, offset, length, attempt + 1);
                else
                    log("scheduleRevealInHelpEditor: " + e.getMessage()); //$NON-NLS-1$
            }
        });
    }

    /** {@code HtmlMultiPageEditor.getAdapter(ITextEditor)} → встроенный {@code StructuredTextEditor}. */
    private static ITextEditor resolveHelpTextEditor(IEditorPart editor)
    {
        if (editor == null)
            return null;
        ITextEditor adapted = editor.getAdapter(ITextEditor.class);
        if (adapted != null)
            return adapted;
        return TextEditor.resolveTextEditor(editor);
    }

    /** Вкладки: WYSIWYG → HTML (StructuredTextEditor) → Preview — активируем страницу исходника. */
    private static void activateHelpHtmlSourcePage(IEditorPart multiPage, ITextEditor textEditor)
    {
        if (multiPage == null || textEditor == null)
            return;
        Object countObj = Global.invoke(multiPage, "getPageCount"); //$NON-NLS-1$
        if (!(countObj instanceof Integer count))
            return;
        for (int i = 0; i < count; i++)
        {
            Object page = Global.invoke(multiPage, "getEditor", Integer.valueOf(i)); //$NON-NLS-1$
            if (page == textEditor)
            {
                Global.invoke(multiPage, "setActivePage", Integer.valueOf(i)); //$NON-NLS-1$
                return;
            }
        }
    }

    /** Как {@code MdHelpUtil.findHelpFeature}: ссылка на {@link McorePackage.Literals#HELP}. */
    private static EReference findHelpFeature(EClass eClass)
    {
        if (eClass == null)
            return null;
        EClass helpClass = McorePackage.Literals.HELP;
        for (EReference ref : eClass.getEAllReferences())
        {
            if (ref.getEType() == helpClass)
                return ref;
        }
        return null;
    }

    /**
     * После {@code handleOpen} штатное горизонтальное позиционирование модуля не гарантирует
     * видимость начала строки (левая часть часто важнее правой — конец длинной строки без контекста
     * малополезен). Догоняем открывшийся BSL-редактор и подкручиваем по горизонтали к самой левой
     * позиции, при которой вхождение (текущее выделение) всё ещё целиком видно.
     *
     * <p>Редактор становится активным не мгновенно (открытие/активация части — асинхронный процесс
     * workbench) — повтор каждые 100мс до 10 раз, как и {@link #scheduleFinalAggregationReapplyAttempt}.
     */
    private static void scheduleLeftmostScrollForOpenedMatch(IWorkbenchPage workbenchPage, int attempt)
    {
        if (workbenchPage == null)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            IEditorPart activeEditor = workbenchPage.getActiveEditor();
            BslXtextEditor bslEditor = GetRef.getActiveBslEditor(activeEditor);
            if (bslEditor == null)
            {
                if (attempt < 10)
                    scheduleLeftmostScrollForOpenedMatch(workbenchPage, attempt + 1);
                return;
            }
            ISourceViewer viewer = bslEditor.getInternalSourceViewer();
            if (!(viewer instanceof SourceViewer sourceViewer))
            {
                if (attempt < 10)
                    scheduleLeftmostScrollForOpenedMatch(workbenchPage, attempt + 1);
                return;
            }
            StyledText widget = sourceViewer.getTextWidget();
            if (widget == null || widget.isDisposed())
                return;
            Point selection = widget.getSelectionRange(); // x=начало, y=длина
            if (selection == null)
                return;
            SearchMatchScrollSupport.applyLeftmost(widget, selection.x, selection.x + Math.max(0, selection.y));
        });
    }

    /**
     * Переключение на уже готовый (ранее выполненный) поиск из выпадающей истории панели поиска
     * НЕ порождает {@code queryStarting}/{@code queryFinished} ({@link IQueryListener}) — штатный
     * {@code SearchView} лишь подменяет {@code ISearchResult} через
     * {@code AbstractTextSearchViewPage.setInput(ISearchResult, Object)}, которая вызывает
     * {@code fViewer.setInput(search)} на дереве (декомпиляция/исходники search-ui,
     * {@code .tmp/bundles/search-ui-source/org/eclipse/search/ui/text/AbstractTextSearchViewPage.java}).
     * Поэтому наш watch первой корневой строки ({@link #startFirstRootWatch}), запускаемый из
     * {@link #onSearchStarting}/{@link #onSearchFinished}, для этого случая не срабатывал — корень
     * не выделялся, наша таблица вхождений оставалась пустой.
     *
     * <p>Ловим смену input напрямую на {@code TreeViewer} — оборачиваем штатный
     * {@code ITreeContentProvider} прозрачным делегатом, который форвардит все вызовы оригиналу и
     * дополнительно реагирует на {@code inputChanged(viewer, oldInput, newInput)} (см.
     * {@link #installTreeInputChangeWatch}). Это единственная универсальная точка: она срабатывает
     * как при переключении из истории, так и при обычном старте нового поиска — во втором случае
     * {@code guardFirstRootSelection}/{@code searchQueryRunning} уже выставлены {@code onSearchStarting}
     * (тот вызывается раньше — по {@code queryStarting}, до фактической подмены input на странице),
     * поэтому здесь достаточно проверить, что оба флага ещё не взведены, чтобы не дублировать запуск.
     */
    private static void onTreeInputChanged()
    {
        if (guardFirstRootSelection || searchQueryRunning)
            return; // уже обрабатывается обычным стартом поиска (onSearchStarting)
        guardFirstRootSelection = true;
        searchGeneration++;
        SAVED_TABLE_SELECTION_BY_VIEWER.clear();
        log("onTreeInputChanged: watch first root (переключение поиска из истории), gen=" + searchGeneration); //$NON-NLS-1$
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> startFirstRootWatch(0));
    }

    /** См. {@link #onTreeInputChanged}. Устанавливается один раз на {@code TreeViewer} (флаг на {@code Tree}). */
    private static void installTreeInputChangeWatch(TreeViewer treeViewer)
    {
        Tree tree = treeViewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getData(INPUT_WATCH_HOOKED_KEY) != null)
            return;
        Object contentProviderObj = treeViewer.getContentProvider();
        if (!(contentProviderObj instanceof ITreeContentProvider original))
        {
            log("installTreeInputChangeWatch: contentProvider не ITreeContentProvider: " + contentProviderObj); //$NON-NLS-1$
            return;
        }
        treeViewer.setContentProvider(new ITreeContentProvider()
        {
            @Override
            public Object[] getElements(Object inputElement)
            {
                Object[] elements = original.getElements(inputElement);
                onTreeRefreshed(treeViewer);
                return elements;
            }

            @Override
            public Object[] getChildren(Object parentElement) { return original.getChildren(parentElement); }

            @Override
            public Object getParent(Object element) { return original.getParent(element); }

            @Override
            public boolean hasChildren(Object element) { return original.hasChildren(element); }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput, Object newInput)
            {
                if (newInput != oldInput)
                    saveSearchResultState(treeViewer, oldInput);
                if (newInput != null)
                {
                    activeResultColumnType = resultColumnType(newInput);
                    resultColumnsPending = true;
                }
                else if (!searchQueryRunning && newInput != oldInput)
                {
                    searchGeneration++;
                    guardFirstRootSelection = false;
                }
                original.inputChanged(viewer, oldInput, newInput);
                if (newInput != null && newInput != oldInput)
                {
                    SearchResultState state = RESULT_STATES.get(newInput);
                    if (state != null && !searchQueryRunning)
                    {
                        guardFirstRootSelection = false;
                        int gen = ++searchGeneration;
                        SAVED_TABLE_SELECTION_BY_VIEWER.clear();
                        tree.getDisplay().asyncExec(() -> restoreSearchResultState(treeViewer, newInput, state, gen));
                    }
                    else
                    {
                        onTreeInputChanged();
                    }
                }
            }

            @Override
            public void dispose() { original.dispose(); }
        });
        tree.setData(INPUT_WATCH_HOOKED_KEY, Boolean.TRUE);
        log("installTreeInputChangeWatch: OK"); //$NON-NLS-1$
    }

    /**
     * Дерево результатов перечитало корневые элементы — значит, штатная страница применила очередную
     * порцию вхождений: {@code SearchViewUpdateManager.ChangeElementsJob} →
     * {@code SearchResultTreeContentProvider.elementsChanged} → {@code TreeViewer.refresh()}
     * (декомпиляция search-ui, {@code .tmp/bundles/search-ui}). Это задание откладывается на 300 мс,
     * поэтому последняя порция попадает в дерево уже ПОСЛЕ {@code queryFinished} и могла прийти позже
     * нашей последней синхронизации по таймеру ({@link #scheduleFinalAggregationReapplyAttempt}) —
     * таблица вхождений тогда оставалась с первой порцией при полном дереве.
     *
     * <p>Синхронизируем по самому событию: после обновления дерева заново собираем вхождения
     * выделенных узлов и перестраиваем таблицу, только если их состав изменился (обновление дерева
     * по другим поводам строки и выделение таблицы не трогает).
     */
    private static void onTreeRefreshed(TreeViewer treeViewer)
    {
        if (treeRefreshSyncPending || Display.getCurrent() == null
            || !ComfortSettings.isReplaceListFiltersEnabled())
            return;
        Tree tree = treeViewer.getTree();
        if (tree == null || tree.isDisposed())
            return;
        treeRefreshSyncPending = true;
        // Не сразу: вызов идёт изнутри refresh(), выделение дерева восстанавливается после него.
        tree.getDisplay().asyncExec(() -> {
            treeRefreshSyncPending = false;
            if (tree.isDisposed())
                return;
            TableViewer matchViewer = cachedMatchTableViewer;
            if (matchViewer == null || matchViewer.getTable() == null || matchViewer.getTable().isDisposed())
                return;
            List<Object> tableItems = new ArrayList<>();
            for (Object node : treeViewer.getStructuredSelection().toList())
                collectTableItemsRecursively(node, tableItems);
            List<Object> synced = lastSyncedTableItems;
            if (synced != null && sameElements(synced, tableItems))
                return;
            refreshMatchTable(treeViewer, matchViewer);
        });
    }

    private static boolean sameElements(List<Object> a, List<Object> b)
    {
        if (a.size() != b.size())
            return false;
        for (int i = 0; i < a.size(); i++)
        {
            if (a.get(i) != b.get(i))
                return false;
        }
        return true;
    }

    private static void onSearchStarting()
    {
        searchQueryRunning = true;
        guardFirstRootSelection = true;
        searchGeneration++;
        SAVED_TABLE_SELECTION_BY_VIEWER.clear();
        log("onSearchStarting: watch first root, gen=" + searchGeneration); //$NON-NLS-1$
        // Панель не закрывается — Dispose не вызовется; сохранить ширины до прихода новых результатов
        // (иначе refreshMatchTable/ensureMatchColumns подтянет устаревшие значения из settings).
        saveMatchColumnStateOnUiThread();
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> {
            if (fullTextAugmentJob != null)
                fullTextAugmentJob.cancel();
            IViewPart view = findSearchViewPart();
            if (view != null)
                schedulePatch(view, 0);
            startFirstRootWatch(0);
        });
    }

    private static void onSearchFinished()
    {
        searchQueryRunning = false;
        log("onSearchFinished: continue first root watch"); //$NON-NLS-1$
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        // #165 триггерится двойным кликом по строке результата, не завершением поиска —
        // автофикс только в open/panelHealth/watchdog, здесь не лечим.
        display.asyncExec(() -> {
            SearchViewViewers viewers = resolveViewers(findSearchViewPart());
            startFirstRootWatch(0);
            // Полнотекстовый проход нужен и при нуле штатных совпадений: в пустом дереве
            // сторож первого узла не вызовет обновление таблицы.
            if (viewers == null)
                return;
            if (platformMemberTarget(viewers.tree) == null)
            {
                syncMatchTableToTree(viewers.tree);
                return;
            }
            TableViewer matchViewer = cachedMatchTableViewer;
            Object previousRows = matchViewer != null ? matchViewer.getInput() : null;
            syncMatchTableToTree(viewers.tree, true);
            if (matchViewer == null || matchViewer.getTable().isDisposed() || matchViewer.getInput() != previousRows
                || !(previousRows instanceof List<?> rows))
                return;
            synchronized (CONTEXT_RESOLVE_LOCK)
            {
                if (contextResolveJob != null)
                    return;
            }
            // Состав строк уже актуален. После завершения поиска остаётся запустить
            // расчёт контекста, который был отложен во время поступления результатов.
            @SuppressWarnings("unchecked")
            List<MatchRow> matchRows = (List<MatchRow>) rows;
            scheduleMatchContextResolution(matchViewer, matchRows);
        });
    }

    /**
     * {@code true}, если текущий поиск реально охватывает больше одного проекта — тогда
     * второй/третий корень дерева результатов (отдельный проект) может появиться значительно
     * позже первого, и включать {@link TreeExpander#notifyContentLoaded} по первому же
     * появившемуся корню преждевременно.
     * <p>
     * Реальный набор проектов запроса — {@code SearchQuery.searchInput} (внутренний, не
     * экспортируется, поэтому через рефлексию) → {@code TextSearchInput.getProjects()}. Дерево не
     * входит в белый список виртуальных ({@code TreeSearchViewPageLayout.createViewer()}: маска
     * {@code 2818} = BORDER|V_SCROLL|H_SCROLL|MULTI, без VIRTUAL), поэтому единственная реальная
     * точка риска — этот вызов из {@code startFirstRootWatch}.
     */
    private static boolean searchCoversMultipleProjects(TreeViewer treeViewer)
    {
        Object searchResult = treeViewer.getInput();
        if (searchResult == null)
            return false;
        Object query = Global.invoke(searchResult, "getQuery"); //$NON-NLS-1$
        if (query == null)
            return false;
        Object searchInput = Global.getField(query, "searchInput"); //$NON-NLS-1$
        if (searchInput == null)
            return false;
        Object projects = Global.invoke(searchInput, "getProjects"); //$NON-NLS-1$
        boolean multi = projects instanceof java.util.Set<?> set && set.size() > 1;
        log("searchCoversMultipleProjects: " + multi //$NON-NLS-1$
            + (projects instanceof java.util.Set<?> set2 ? " (" + set2.size() + ")" : "")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return multi;
    }

    /**
     * Пока идёт поиск — как только в дереве появляется первая строка, выбираем её
     * и периодически обновляем агрегированную таблицу (прирост результатов в реальном времени).
     */
    private static void startFirstRootWatch(int attempt)
    {
        int gen = searchGeneration;
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        if (!searchQueryRunning && !guardFirstRootSelection)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        int delay = attempt == 0 ? 0 : 80;
        display.timerExec(delay, () -> {
            if (gen != searchGeneration)
                return;
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            if (!searchQueryRunning && !guardFirstRootSelection)
                return;

            SearchViewViewers viewers = resolveViewers(findSearchViewPart());
            if (viewers == null)
            {
                if (searchQueryRunning || attempt < 300)
                    startFirstRootWatch(attempt + 1);
                return;
            }

            Object firstRoot = getFirstRootTreeElement(viewers.tree);
            if (firstRoot == null)
            {
                if (searchQueryRunning || attempt < 300)
                    startFirstRootWatch(attempt + 1);
                return;
            }

            Object current = viewers.tree.getStructuredSelection().getFirstElement();
            if (!firstRoot.equals(current))
            {
                log("watchFirstRoot: " + current + " -> " + firstRoot); //$NON-NLS-1$ //$NON-NLS-2$
                viewers.tree.setSelection(new StructuredSelection(firstRoot), true);
                showFirstTreeItem(viewers.tree);
                // reveal у setSelection выше уже развернул путь до терминального узла, с которого
                // редиректим — сбрасываем и разворачиваем заново по своим правилам. Если поиск идёт
                // больше чем по одному проекту, второй/третий корень (проект) может появиться
                // заметно позже первого — тогда «единственный корень» был бы преждевременным.
                TreeExpander.resetExpansionAfterReveal(viewers.tree,
                    !searchCoversMultipleProjects(viewers.tree));
            }
            else
            {
                // Надёжный сигнал «результаты реально загружены» — собственный ретрай TreeExpander
                // (3 с) при установке хука может не успеть, если поиск идёт дольше. Здесь выделение
                // уже верное (редирект выше не потребовался), reveal не разворачивал ничего лишнего —
                // просто применяем правила поверх текущего состояния.
                if (!searchCoversMultipleProjects(viewers.tree))
                    TreeExpander.notifyContentLoaded(viewers.tree);
            }
            applyAggregationIfNeeded(viewers.tree, viewers.table,
                Collections.singletonList(firstRoot), Collections.emptyList(), "watchLoop"); //$NON-NLS-1$
            syncMatchTableToTree(viewers.tree, true);
            if (resultColumnsPending)
                restoreResultColumns(viewers.tree.getInput());

            if (searchQueryRunning)
            {
                startFirstRootWatch(attempt + 1);
                return;
            }
            if (!guardFirstRootSelection)
                return;
            if (firstRoot.equals(viewers.tree.getStructuredSelection().getFirstElement()))
            {
                guardFirstRootSelection = false;
                scheduleFinalAggregationReapply(viewers.tree, viewers.table, firstRoot);
            }
            else if (attempt < 60)
                startFirstRootWatch(attempt + 1);
            else
            {
                guardFirstRootSelection = false;
                scheduleFinalAggregationReapply(viewers.tree, viewers.table, firstRoot);
            }
        });
    }

    /**
     * Временный фикс (баг: таблица иногда остаётся с узкими (нерекурсивными) результатами
     * штатного {@code changeSource}, хотя наш {@code applyAggregationIfNeeded} логирует успешный
     * вызов). Гипотеза: {@code changeSource} — асинхронная фоновая задача модели; штатный листенер
     * реагирует на САМОЕ ПЕРВОЕ (настоящее) событие выбора и запускает СВОЙ {@code changeSource}
     * (узкий) одновременно с нашим (широким, рекурсивным) — если штатная фоновая задача завершится
     * позже наших (мы вызываем агрегацию до 7+ раз за то же окно из {@code startFirstRootWatch}),
     * она может перезаписать таблицу узким результатом уже ПОСЛЕ того, как наш код отработал и
     * залогировал успех. Лечим не причину (внутренняя модель EDT нам недоступна), а следствие:
     * ещё один, финальный вызов агрегации с задержкой — чтобы наш результат гарантированно был
     * последним, даже если штатная (асинхронная) задача была медленнее. Задержка обязательна:
     * попытка убрать её через {@code asyncExec} (выполнение сразу после текущего цикла обработки
     * событий) вызвала регресс — штатный {@code changeSource} успевает сработать ПОЗЖЕ нашего
     * немедленного повтора и перебивает результат узким списком. 100мс — компромисс между 300мс
     * (эмпирически подтверждённые 10/10, но заметнее мигание) и 50мс (заметно короче, но
     * недостаточно — штатная задача иногда не успевает, гонка проигрывается); это подстраховка
     * (fallback) на время, пока не появится точный сигнал завершения штатной асинхронной задачи
     * (см. обсуждение — вариант с {@code IJobChangeListener}, требует согласования и проверки перед
     * реализацией).
     * Видимый побочный эффект (кратковременное мигание) остаётся, целенаправленно устранён не был
     * — попытка условной проверки «уже верно» (без задержки убрать лишний повтор) тоже вызвала
     * регресс (см. историю правок), а {@code setRedraw} для маскировки перерисовки запрещён.
     */
    private static void scheduleFinalAggregationReapply(TreeViewer treeViewer, TableViewer tableViewer,
            Object node)
    {
        scheduleFinalAggregationReapplyAttempt(treeViewer, tableViewer, node, 0);
    }

    /**
     * Узел дерева (getTableItems()/getChildren()) может ещё догружаться асинхронно уже ПОСЛЕ того,
     * как сам узел выбран и стабилен (issue: гонка со временем загрузки модели узла, а не с порядком
     * наших вызовов — подтверждено логом {@code guardFirstRoot}: тот же самый объект узла в одном
     * прогоне поиска давал 12 вхождений, а в другом — насовсем застревал на 2, потому что единственный
     * фиксированный отложенный вызов срабатывал раньше догрузки). Поэтому — не один вызов, а повтор
     * каждые 100мс до 10 раз, пока результат не станет непустым (штатное заполнение узла — одноразовое,
     * непустого результата достаточно, чтобы понять, что оно уже случилось).
     */
    private static void scheduleFinalAggregationReapplyAttempt(TreeViewer treeViewer, TableViewer tableViewer,
            Object node, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(100, () -> {
            if (treeViewer.getTree() == null || treeViewer.getTree().isDisposed())
                return;
            if (tableViewer.getTable() == null || tableViewer.getTable().isDisposed())
                return;
            Object current = treeViewer.getStructuredSelection().getFirstElement();
            if (!node.equals(current))
                return; // пользователь уже кликнул на что-то другое — не мешаем
            applyAggregationIfNeeded(treeViewer, tableViewer,
                Collections.singletonList(node), copySavedSelection(tableViewer), "finalReapply"); //$NON-NLS-1$
            int count = syncMatchTableToTree(treeViewer, true);
            if (attempt < 10 && count <= 0)
                scheduleFinalAggregationReapplyAttempt(treeViewer, tableViewer, node, attempt + 1);
        });
    }

    private static SearchViewViewers resolveViewers(IViewPart view)
    {
        if (!(view instanceof ISearchResultViewPart))
            return null;
        ISearchResultPage activePage = ((ISearchResultViewPart) view).getActivePage();
        if (activePage == null || !activePage.getClass().getName().contains(PAGE_CLASS_MARKER))
            return null;
        Object treeLayout = Global.getField(activePage, "treeLayout"); //$NON-NLS-1$
        if (treeLayout == null)
            return null;
        Object viewerObj = Global.invoke(treeLayout, "getViewer"); //$NON-NLS-1$
        Object tableViewerObj = Global.getField(treeLayout, "tableViewer"); //$NON-NLS-1$
        if (!(viewerObj instanceof TreeViewer) || !(tableViewerObj instanceof TableViewer))
            return null;
        TreeViewer treeViewer = (TreeViewer) viewerObj;
        if (treeViewer.getTree() == null || treeViewer.getTree().isDisposed())
            return null;
        return new SearchViewViewers(treeViewer, (TableViewer) tableViewerObj);
    }

    /**
     * Строки для тулбарной команды {@link CreateDebuggerBreakpoints}: явно выбранные строки
     * в своей (SWT.MULTI) таблице вхождений {@link #cachedMatchTableViewer} — если ничего не выбрано
     * специально, все строки текущего выбора дерева (таблица уже синхронизирована с ним, см.
     * {@link #refreshMatchTable}). Только вхождения с файлом и номером строки (BSL-модули,
     * {@link TextSearchFileMatch}) становятся целями — остальные (ссылки/свойства модели без
     * номера строки) просто пропускаются. {@code null}, если эта страница сейчас не активна
     * (тулбар общий на панель — тогда пробуют другие хуки).
     */
    static List<CreateDebuggerBreakpoints.Target> currentBreakpointTargets(IViewPart view)
    {
        SearchViewViewers viewers = resolveViewers(view); // также проверяет, что эта страница активна
        if (viewers == null)
            return null;

        TableViewer matchViewer = cachedMatchTableViewer;
        Table matchTable = matchViewer != null ? matchViewer.getTable() : null;
        if (matchTable == null || matchTable.isDisposed())
            return null;

        // Явно выбранные строки — если нет, берём все строки текущего выбора дерева
        // (таблица уже отфильтрована/синхронизирована с ним через refreshMatchTable).
        TableItem[] items = matchTable.getSelectionCount() > 0 ? matchTable.getSelection() : matchTable.getItems();

        List<CreateDebuggerBreakpoints.Target> targets = new ArrayList<>();
        for (TableItem item : items)
        {
            if (item != null && item.getData() instanceof MatchRow row
                && row.file != null && row.lineNumber > 0)
                targets.add(new CreateDebuggerBreakpoints.Target(row.file, (int) row.lineNumber));
        }
        return targets;
    }

    @SuppressWarnings("unchecked")
    private static void collectTableItemsRecursively(Object node, List<Object> out)
    {
        Object ownItems = Global.invoke(node, "getTableItems"); //$NON-NLS-1$
        if (ownItems instanceof List<?> list)
            out.addAll((List<Object>) list);

        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        if (children instanceof List<?> childList)
        {
            for (Object child : (List<Object>) childList)
                collectTableItemsRecursively(child, out);
        }
    }

    private static void showFirstTreeItem(TreeViewer treeViewer)
    {
        Tree tree = treeViewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getItemCount() <= 0)
            return;
        TreeItem firstItem = tree.getItem(0);
        if (firstItem != null && !firstItem.isDisposed())
            tree.showItem(firstItem);
    }

    private static IViewPart findSearchViewPart()
    {
        IWorkbench wb = PlatformUI.getWorkbench();
        if (wb == null) return null;
        for (IWorkbenchWindow window : wb.getWorkbenchWindows())
        {
            IWorkbenchPage page = window.getActivePage();
            if (page == null) continue;
            IViewReference ref = page.findViewReference(SEARCH_VIEW_ID);
            if (ref != null)
            {
                IViewPart view = ref.getView(false);
                if (view != null)
                    return view;
            }
        }
        return null;
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null) return;
        for (IWorkbenchPage page : window.getPages())
        {
            if (page == null) continue;
            for (IViewReference ref : page.getViewReferences())
            {
                IViewPart view = ref.getView(false);
                if (isSearchView(view))
                    schedulePatch((IViewPart) view, 0);
            }
        }
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref)    { tryFromRef(ref); }
            @Override public void partVisible(IWorkbenchPartReference ref)   { tryFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref) { tryFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference r)       {}
            @Override public void partDeactivated(IWorkbenchPartReference r)  {}
            @Override public void partHidden(IWorkbenchPartReference r)       {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}

            private void tryFromRef(IWorkbenchPartReference ref)
            {
                IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
                if (isSearchView(part))
                    schedulePatch((IViewPart) part, 0);
            }
        });
    }

    private static boolean isSearchView(Object part)
    {
        if (!(part instanceof IViewPart)) return false;
        IViewPart vp = (IViewPart) part;
        return vp.getViewSite() != null && SEARCH_VIEW_ID.equals(vp.getViewSite().getId());
    }

    // -----------------------------------------------------------------------
    // Патч с повторными попытками (активная страница появляется не сразу
    // и может смениться, если пользователь переключил вид поиска)
    // -----------------------------------------------------------------------

    private static void schedulePatch(IViewPart view, int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        int delay = attempt == 0 ? 0 : 150;
        display.timerExec(delay, () -> {
            if (display.isDisposed())
                return;
            // Общий заголовок панели относится ко всем страницам, независимо от замены списков.
            if (!installSearchViewProgress(view))
            {
                if (attempt < 40)
                    schedulePatch(view, attempt + 1);
                return;
            }
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return; // настройка выключена, пока ждали появления страницы
            if (!tryPatch(view) && attempt < 40)
                schedulePatch(view, attempt + 1);
        });
    }

    private static Object getFirstRootTreeElement(TreeViewer treeViewer)
    {
        Tree tree = treeViewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getItemCount() <= 0)
            return null;
        TreeItem first = tree.getItem(0);
        if (first == null || first.isDisposed())
            return null;
        return first.getData();
    }

    /**
     * Плагин оставляет у панели результатов поиска только иерархический (древовидный) вид. Плоский
     * режим («список») не даёт правой таблицы вхождений и прочих доработок, пользы не несёт —
     * по решению пользователя 06.09.2026. Здесь: (1) если панель осталась в плоском режиме,
     * возвращаем её в древовидный ({@code ConfigurationSearchViewPage.setLayout(true)}); (2) убираем
     * из выпадающего меню панели пункты «Показать как список» / «Показать в виде дерева»
     * ({@code SearchViewMenuManager$SetLayoutAction}, группа {@code group.viewerSetup}). В контекстное
     * меню и тулбар эти пункты штатно не попадают.
     */
    private static void suppressLayoutToggle(IViewPart view, Object activePage)
    {
        try
        {
            if (Boolean.FALSE.equals(Global.invoke(activePage, "getLayout"))) //$NON-NLS-1$
                Global.invoke(activePage, "setLayout", Boolean.TRUE); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            log("suppressLayoutToggle: setLayout: " + e); //$NON-NLS-1$
        }
        try
        {
            var site = view.getViewSite();
            var bars = site != null ? site.getActionBars() : null;
            var menu = bars != null ? bars.getMenuManager() : null;
            if (menu == null)
                return;
            boolean removed = false;
            for (var item : menu.getItems())
            {
                if (item instanceof ActionContributionItem aci && aci.getAction() != null
                    && aci.getAction().getClass().getName().endsWith("$SetLayoutAction")) //$NON-NLS-1$
                {
                    menu.remove(item);
                    removed = true;
                }
            }
            if (removed)
                menu.update(true);
        }
        catch (Exception e)
        {
            log("suppressLayoutToggle: menu: " + e); //$NON-NLS-1$
        }
    }

    private static boolean tryPatch(IViewPart view)
    {
        try
        {
            if (!(view instanceof ISearchResultViewPart))
                return false;
            ISearchResultPage activePage = ((ISearchResultViewPart) view).getActivePage();
            if (activePage == null)
            {
                log("tryPatch: activePage=null"); //$NON-NLS-1$
                return false;
            }
            if (!activePage.getClass().getName().contains(PAGE_CLASS_MARKER))
                return true; // другой вид страницы результатов (не конфигурационный поиск) — не наш случай

            suppressLayoutToggle(view, activePage);

            Object treeLayout = Global.getField(activePage, "treeLayout"); //$NON-NLS-1$
            if (treeLayout == null)
            {
                log("tryPatch: treeLayout=null (страница ещё не создала createControl)"); //$NON-NLS-1$
                return false;
            }

            Object viewerObj = Global.invoke(treeLayout, "getViewer"); //$NON-NLS-1$
            if (!(viewerObj instanceof TreeViewer))
            {
                log("tryPatch: getViewer() не вернул TreeViewer: " + viewerObj); //$NON-NLS-1$
                return false;
            }
            TreeViewer treeViewer = (TreeViewer) viewerObj;
            if (treeViewer.getTree() == null || treeViewer.getTree().isDisposed())
                return false;
            applyReplacedHeaderCount(view, treeViewer.getInput());

            Object tableViewerObj = Global.getField(treeLayout, "tableViewer"); //$NON-NLS-1$
            if (!(tableViewerObj instanceof TableViewer))
            {
                log("tryPatch: tableViewer=null/не TableViewer"); //$NON-NLS-1$
                return false;
            }
            TableViewer tableViewer = (TableViewer) tableViewerObj;

            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return true; // фича выключена настройкой

            installTreeMatchCountLabelProvider(treeViewer);

            if (treeViewer.getTree().getData(HOOKED_KEY) != null)
                return true; // фича уже установлена для этого дерева

            if (NATIVE_TABLE_ENABLED)
            {
                installAggregationListener(treeViewer, tableViewer);
                installPathColumn(tableViewer);
                installTableCopyHandler(treeViewer, tableViewer);
            }
            TreeExpander.installWhitelisted(
                    TreeExpander.Target.SEARCH_CONFIG, treeViewer);
            installMatchTableSplitPane(view, activePage, treeLayout, treeViewer);
            CreateDebuggerBreakpoints.installToolbarAction(view);
            installTreeInputChangeWatch(treeViewer);

            treeViewer.getTree().setData(HOOKED_KEY, Boolean.TRUE);
            log("tryPatch: PATCH OK для " + activePage.getClass().getName()); //$NON-NLS-1$
            return true;
        }
        catch (Exception e)
        {
            log("tryPatch EXCEPTION: " + e); //$NON-NLS-1$
            return false;
        }
    }

    // -----------------------------------------------------------------------
    // Агрегация вхождений потомков
    // -----------------------------------------------------------------------

    /** Карта «вхождение (MatchTreeTableItem) → путь», используется {@link #installPathColumn}. */
    private static final Map<Object, Map<Object, String>> PATH_MAPS_BY_TABLE_VIEWER =
            new IdentityHashMap<>();

    /** Колонка «Путь» каждого {@code TableViewer} — для показа/скрытия по состоянию агрегации. */
    private static final Map<TableViewer, TableColumn> PATH_COLUMN_BY_TABLE_VIEWER =
            new IdentityHashMap<>();

    /** {@code DeferredContentProvider} таблицы — для смены порядка сортировки. */
    private static final Map<TableViewer, Object> DEFERRED_PROVIDER_BY_TABLE_VIEWER =
            new IdentityHashMap<>();

    /** Ключ строки таблицы для восстановления выделения: путь узла + колонка «Свойство». */
    private static final class TableRowKey
    {
        final String path;
        final String property;

        TableRowKey(String path, String property)
        {
            this.path = path != null ? path : ""; //$NON-NLS-1$
            this.property = property != null ? property : ""; //$NON-NLS-1$
        }

        boolean matches(TableRowKey other)
        {
            if (other == null || !property.equals(other.property))
                return false;
            if (path.equals(other.path))
                return true;
            return pathsEqual(path, other.path);
        }

        @Override
        public String toString()
        {
            return "{" + path + " | " + property + "}"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
    }

    /** Выделение таблицы по ключам path+property. */
    private static final Map<TableViewer, List<TableRowKey>> SAVED_TABLE_SELECTION_BY_VIEWER =
            new IdentityHashMap<>();

    private static final String RESTORING_SELECTION_KEY = "tormozit.searchAggregationRestoring"; //$NON-NLS-1$
    private static final String COPY_HOOKED_KEY = "tormozit.searchAggregationCopyHooked"; //$NON-NLS-1$

    private static final int PATH_COLUMN_WIDTH = 130;

    private static void installAggregationListener(TreeViewer treeViewer, TableViewer tableViewer)
    {
        // Основной кэш — при клике по строке таблицы (без смены узла дерева).
        tableViewer.addSelectionChangedListener(event -> {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            if (Boolean.TRUE.equals(tableViewer.getData(RESTORING_SELECTION_KEY)))
                return;
            try
            {
                saveTableSelection(treeViewer, tableViewer, treeViewer.getStructuredSelection().toList(), "table"); //$NON-NLS-1$
            }
            catch (Exception e)
            {
                // Раньше здесь не было try/catch: необработанное исключение из SWT
                // SelectionChanged-листенера могло "дозвучать" в цепочке событий двойного клика
                // (issue: панель результатов поиска иногда опустошается после открытия объекта).
                log("tableViewer.selectionChanged EXCEPTION: " + e); //$NON-NLS-1$
            }
        });

        treeViewer.addPostSelectionChangedListener(event -> {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return; // выключено в настройках — не вмешиваемся в штатное поведение
            try
            {
                IStructuredSelection selection = event.getStructuredSelection();
                List<Object> selectedNodes = selection.toList();

                // EDT при появлении результатов спускается к первому терминальному узлу.
                if (guardFirstRootSelection)
                {
                    Object firstRoot = getFirstRootTreeElement(treeViewer);
                    if (firstRoot == null)
                        return;
                    Object current = selectedNodes.isEmpty() ? null : selectedNodes.get(0);
                    if (!firstRoot.equals(current))
                    {
                        log("redirectToFirstRoot: " + current + " -> " + firstRoot); //$NON-NLS-1$ //$NON-NLS-2$
                        treeViewer.setSelection(new StructuredSelection(firstRoot), true);
                        showFirstTreeItem(treeViewer);
                        // reveal у setSelection выше уже развернул путь до терминального узла,
                        // с которого редиректим — сбрасываем и разворачиваем заново по своим правилам.
                        TreeExpander.resetExpansionAfterReveal(treeViewer,
                            !searchCoversMultipleProjects(treeViewer));
                        // ВАЖНО: programmatic setSelection() не порождает новое post-selection
                        // событие (JFace фича — post-selection реагирует только на реальные SWT.Selection
                        // от мыши/клавиатуры), поэтому applyAggregationIfNeeded нужно вызвать явно здесь —
                        // иначе таблица остаётся с тем, что штатный код успел наложить по терминальному
                        // узлу ДО этого редиректа, при живом (уже правильном) выделении узла-проекта
                        // в дереве. Раньше на это надеялся только параллельный таймер startFirstRootWatch,
                        // который не всегда успевал/уже был выключен к этому моменту.
                        applyAggregationIfNeeded(treeViewer, tableViewer,
                            Collections.singletonList(firstRoot), copySavedSelection(tableViewer),
                            "redirectToFirstRoot"); //$NON-NLS-1$
                        syncMatchTableToTree(treeViewer);
                        return;
                    }
                }

                if (applyAggregationIfNeeded(treeViewer, tableViewer, selectedNodes,
                        copySavedSelection(tableViewer), "postListener")) //$NON-NLS-1$
                {
                    syncMatchTableToTree(treeViewer);
                    return;
                }
                syncMatchTableToTree(treeViewer);

                applyTableSortOrder(tableViewer, false);
                hidePathColumn(tableViewer);
                List<TableRowKey> previousSelection = copySavedSelection(tableViewer);
                if (!previousSelection.isEmpty())
                    scheduleRestoreTableSelection(treeViewer, tableViewer, selectedNodes, previousSelection, true);
            }
            catch (Exception e)
            {
                log("aggregation listener EXCEPTION: " + e); //$NON-NLS-1$
            }
        });
    }

    /**
     * @return {@code true}, если выбран групповой узел и выполнена агрегация
     */
    private static boolean applyAggregationIfNeeded(TreeViewer treeViewer, TableViewer tableViewer,
            List<Object> selectedNodes, List<TableRowKey> previousSelection, String source)
    {
        if (!NATIVE_TABLE_ENABLED)
            return false; // штатная таблица временно отключена — см. javadoc NATIVE_TABLE_ENABLED

        boolean needsAggregation = false;
        for (Object o : selectedNodes)
        {
            if (hasChildren(o))
            {
                needsAggregation = true;
                break;
            }
        }
        if (!needsAggregation)
            return false;

        Set<Object> nodesForChangeSource = new LinkedHashSet<>();
        Map<Object, String> pathByItem = new IdentityHashMap<>();
        for (Object node : selectedNodes)
            collectRecursively(node, nodesForChangeSource, pathByItem);

        PATH_MAPS_BY_TABLE_VIEWER.put(tableViewer, pathByItem);
        applyTableSortOrder(tableViewer, true);

        Object model = tableViewer.getInput();
        if (model == null)
        {
            log("aggregation: tableViewer.getInput()==null"); //$NON-NLS-1$
            return true;
        }

        log("aggregation: cachedSelection=" + describeRowKeys(previousSelection) //$NON-NLS-1$
            + " liveBeforeChangeSource=" + describeTableSelectionState(tableViewer)); //$NON-NLS-1$

        Object[] items = nodesForChangeSource.toArray();
        Global.invoke(model, "changeSource", (Object) items); //$NON-NLS-1$
        showPathColumn(tableViewer);
        scheduleRestoreTableSelection(treeViewer, tableViewer, selectedNodes, previousSelection, false);

        log("aggregation: nodes=" + items.length + " paths=" + pathByItem.size() //$NON-NLS-1$ //$NON-NLS-2$
            + " for " + selectedNodes.size() + " selected node(s)" //$NON-NLS-1$ //$NON-NLS-2$
            + " restoreKeys=" + previousSelection.size()); //$NON-NLS-1$
        return true;
    }

    private static List<TableRowKey> copySavedSelection(TableViewer tableViewer)
    {
        List<TableRowKey> saved = SAVED_TABLE_SELECTION_BY_VIEWER.get(tableViewer);
        if (saved == null || saved.isEmpty())
            return Collections.emptyList();
        return new ArrayList<>(saved);
    }

    private static void saveTableSelection(TreeViewer treeViewer, TableViewer tableViewer,
            List<Object> contextNodes, String source)
    {
        List<Object> elements = captureTableSelection(tableViewer);
        if (elements.isEmpty())
        {
            log("saveSelection(" + source + "): пусто " + describeTableSelectionState(tableViewer)); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }

        List<Object> treeContext = treeViewer.getStructuredSelection().toList();
        if (isTerminalTreeSelection(treeContext)
            && !isTableReadyForRestore(tableViewer, treeContext, true))
        {
            log("saveSelection(" + source + "): таблица ещё не соответствует узлу дерева " //$NON-NLS-1$ //$NON-NLS-2$
                + describeTableSelectionState(tableViewer));
            return;
        }

        List<TableRowKey> keys = new ArrayList<>();
        for (Object element : elements)
        {
            TableRowKey key = rowKeyForElement(treeViewer, tableViewer, element);
            if (key != null && !key.property.isEmpty() && !key.path.isEmpty())
                keys.add(key);
        }
        if (keys.isEmpty())
        {
            log("saveSelection(" + source + "): ключи пусты " + describeTableSelectionState(tableViewer)); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }

        SAVED_TABLE_SELECTION_BY_VIEWER.put(tableViewer, keys);
        log("saveSelection(" + source + "): " + describeRowKeys(keys) //$NON-NLS-1$ //$NON-NLS-2$
            + " " + describeTableSelectionState(tableViewer)); //$NON-NLS-1$
    }

    private static TableRowKey rowKeyForElement(TreeViewer treeViewer, TableViewer tableViewer, Object element)
    {
        if (element == null)
            return null;
        return new TableRowKey(
            pathForTableItem(treeViewer, tableViewer, element),
            extractPropertyText(element));
    }

    private static String pathForTableItem(TreeViewer treeViewer, TableViewer tableViewer, Object tableItem)
    {
        Map<Object, String> pathMap = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
        if (pathMap != null)
        {
            String cached = pathMap.get(tableItem);
            if (cached != null)
                return cached;
        }
        Object owner = findOwningTreeNode(treeViewer, tableItem);
        if (owner != null)
            return formatPathForTableItem(tableItem, owner);
        return ""; //$NON-NLS-1$
    }

    private static boolean pathsEqual(String a, String b)
    {
        if (a == null || b == null)
            return false;
        if (a.equals(b))
            return true;
        String na = canonicalizeMdPath(a);
        String nb = canonicalizeMdPath(b);
        if (!na.isEmpty() && na.equals(nb))
            return true;
        return pathsCompatible(na, nb);
    }

    /** Модульный путь длиннее пути узла формы или наоборот — одна и та же ветка. */
    private static boolean pathsCompatible(String a, String b)
    {
        if (a == null || b == null || a.isEmpty() || b.isEmpty())
            return false;
        return a.startsWith(b + ".") || b.startsWith(a + "."); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String nodePathForSelection(List<Object> selectedNodes)
    {
        if (selectedNodes == null || selectedNodes.size() != 1)
            return ""; //$NON-NLS-1$
        return buildCanonicalPathFromNode(selectedNodes.get(0));
    }

    /** Таблица показывает строки текущего узла, а не предыдущий состав (DeferredContentProvider догрузил). */
    private static boolean isTableReadyForRestore(TableViewer tableViewer, List<Object> contextNodes,
            boolean terminal)
    {
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed() || contextNodes == null || contextNodes.isEmpty())
            return true;

        int tableCount = table.getItemCount();
        if (tableCount == 0)
            return false;

        if (terminal)
            return isTerminalTableContentReady(table, contextNodes.get(0), tableCount);

        Map<Object, String> pathMap = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
        if (pathMap == null || pathMap.isEmpty())
            return tableCount == 0;

        int belong = 0;
        int foreign = 0;
        for (TableItem item : table.getItems())
        {
            Object data = item.getData();
            if (data == null)
                continue;
            if (pathMap.containsKey(data))
                belong++;
            else
                foreign++;
        }
        if (foreign > 0)
            return false;
        return belong > 0;
    }

    private static boolean isTerminalTableContentReady(Table table, Object terminalNode, int tableCount)
    {
        Object items = Global.invoke(terminalNode, "getTableItems"); //$NON-NLS-1$
        if (!(items instanceof List<?> expectedItems))
            return false;
        if (expectedItems.isEmpty())
            return tableCount == 0;

        int belong = 0;
        int foreign = 0;
        for (TableItem item : table.getItems())
        {
            Object data = item.getData();
            if (data == null)
                continue;
            if (expectedItems.contains(data))
                belong++;
            else
                foreign++;
        }
        if (foreign > 0)
            return false;
        return belong > 0;
    }

    private static boolean rowBelongsToCurrentContext(TableViewer tableViewer, List<Object> contextNodes,
            Object row, boolean terminal)
    {
        if (row == null || contextNodes == null || contextNodes.isEmpty())
            return false;
        if (terminal)
        {
            if (contextNodes.size() != 1)
                return false;
            Object items = Global.invoke(contextNodes.get(0), "getTableItems"); //$NON-NLS-1$
            return items instanceof List<?> list && list.contains(row);
        }
        Map<Object, String> pathMap = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
        return pathMap != null && pathMap.containsKey(row);
    }

    /** Не вызывать синхронно сразу после {@code changeSource} — таблица ещё со старыми строками. */
    private static void scheduleRestoreTableSelection(TreeViewer treeViewer, TableViewer tableViewer,
            List<Object> contextNodes, List<TableRowKey> previousKeys, boolean terminal)
    {
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed())
            return;
        int gen = searchGeneration; // см. Javadoc searchGeneration — снимок «поколения» на момент планирования
        table.getDisplay().asyncExec(
            () -> restoreTableSelection(treeViewer, tableViewer, contextNodes, previousKeys, terminal, 0, gen));
    }

    private static int expectedTableItemCount(List<Object> selectedNodes)
    {
        int expected = 0;
        for (Object node : selectedNodes)
        {
            Object items = Global.invoke(node, "getTableItems"); //$NON-NLS-1$
            if (items instanceof List<?> list)
                expected += list.size();
        }
        return expected;
    }

    private static boolean isTerminalTreeSelection(List<Object> selectedNodes)
    {
        return selectedNodes != null && selectedNodes.size() == 1 && !hasChildren(selectedNodes.get(0));
    }

    private static String normalizePath(String path)
    {
        if (path == null || path.isEmpty())
            return ""; //$NON-NLS-1$
        return path.replaceAll("\\s*\\(\\d+\\s+соответств[^)]*\\)", "").trim(); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String buildCanonicalPathFromNode(Object node)
    {
        return buildCanonicalMdPathFromNode(node);
    }

    /**
     * MD-путь из цепочки узлов дерева поиска: типы в ед.ч., пары «Тип.Имя».
     */
    private static String buildCanonicalMdPathFromNode(Object node)
    {
        List<String> labels = new ArrayList<>();
        for (Object cur = node; cur != null; cur = Global.invoke(cur, "getParent")) //$NON-NLS-1$
        {
            String label = stripColonFragment(normalizePath(extractLabel(cur)));
            if (!label.isEmpty())
                labels.add(0, label);
        }
        if (labels.isEmpty())
            return ""; //$NON-NLS-1$
        if (labels.size() > 1 && !labels.get(0).contains(".") && !isMdTypeSegment(labels.get(0))) //$NON-NLS-1$
            labels.remove(0);

        String deepest = labels.get(labels.size() - 1);
        if (deepest.contains(".")) //$NON-NLS-1$
            return canonicalizeMdPath(trimPathDisplaySuffix(deepest));

        StringBuilder path = new StringBuilder();
        for (int i = 0; i < labels.size(); )
        {
            String segment = labels.get(i);
            String typeRu = toSingularRuType(segment);
            if (typeRu != null && i + 1 < labels.size())
            {
                if (path.length() > 0)
                    path.append('.');
                path.append(typeRu).append('.').append(labels.get(i + 1));
                i += 2;
            }
            else if (segment.contains(".")) //$NON-NLS-1$
            {
                return canonicalizeMdPath(trimPathDisplaySuffix(segment));
            }
            else
            {
                i++;
            }
        }
        return canonicalizeMdPath(trimPathDisplaySuffix(path.toString()));
    }

    private static boolean isMdTypeSegment(String segment)
    {
        return toSingularRuType(segment) != null;
    }

    private static String toSingularRuType(String segment)
    {
        if (segment == null || segment.isEmpty())
            return null;
        String ru = MdTypeMapping.anyToRu(segment);
        if (ru != null)
            return ru;
        ru = MdTypeMapping.ruPluralToRu(segment);
        if (ru != null)
            return ru;
        return MdTypeMapping.treeGroupLabelToRu(segment);
    }

    /** Единый MD-путь для колонки «Путь» и сравнения ключей. */
    private static String canonicalizeMdPath(String path)
    {
        if (path == null || path.isEmpty())
            return ""; //$NON-NLS-1$
        path = stripColonFragment(trimPathDisplaySuffix(normalizePath(path)));
        if (path.isEmpty())
            return ""; //$NON-NLS-1$

        String[] parts = path.split("\\.", -1); //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        for (String part : parts)
        {
            if (part.isEmpty())
                continue;
            String typeRu = toSingularRuType(part);
            if (typeRu != null)
                part = typeRu;
            if (sb.length() > 0)
                sb.append('.');
            sb.append(part);
        }
        return sb.toString();
    }

    /** Путь для колонки «Путь» — короткий MD-путь без дублирования колонки «Свойство». */
    private static String formatPathForTableItem(Object tableItem, Object ownerNode)
    {
        String source;
        String fileFullName = fullNameFromTableItemFile(tableItem);
        String bmPath = bmTopObjectPathFromTableItem(tableItem);
        String path;
        // Файл → полное имя МД, как FileSearchResultsHook.resolveMdPath — но только когда
        // оно уточняет вложенный объект (Форма/Макет/…), а не суффикс модуля того же топа.
        if (preferFileFullName(fileFullName, bmPath))
        {
            path = fileFullName;
            source = "fileFullName"; //$NON-NLS-1$
        }
        else if (bmPath != null && !bmPath.isEmpty())
        {
            path = bmPath;
            source = "bmObject"; //$NON-NLS-1$
        }
        else
        {
            path = modulePathFromTableItem(tableItem);
            if (path != null && !path.isEmpty())
                source = "module"; //$NON-NLS-1$
            else
            {
                path = mdPathFromTableItemFile(tableItem);
                if (path != null && !path.isEmpty())
                    source = "mdFile"; //$NON-NLS-1$
                else
                {
                    path = buildCanonicalMdPathFromNode(ownerNode);
                    source = "ownerNode"; //$NON-NLS-1$
                    logObjectApiOnce("ownerNode", ownerNode); //$NON-NLS-1$
                }
            }
        }
        // fileFullName уже приведён GetRef.resolveFullNameOrNull к имени без вида модуля,
        // bmPath — полное имя МД-объекта без вида модуля. Повторный срез срезал бы у формы
        // с именем «Форма» само имя: …Форма.Форма → …Форма → … (реально видимое обрезание пути).
        String result = canonicalizeMdPath(path);
        if ("module".equals(source)) //$NON-NLS-1$
            result = GetRef.stripLowValueModuleSuffix(result);
        if (result == null || result.isEmpty())
        {
            log("formatPathForTableItem: EMPTY source=" + source //$NON-NLS-1$
                + " ownerLabel=" + extractLabel(ownerNode)); //$NON-NLS-1$
        }
        return result != null ? result : ""; //$NON-NLS-1$
    }

    /**
     * Полное имя МД по {@code Match.getFile()} — тот же резолв, что колонка «Путь»
     * в результатах поиска по файлам ({@link GetRef#resolveFullNameOrNull}).
     */
    private static String fullNameFromTableItemFile(Object tableItem)
    {
        String rel = projectRelativePathFromTableItem(tableItem);
        if (rel == null || rel.isEmpty())
            return null;
        return GetRef.resolveFullNameOrNull(rel);
    }

    /**
     * {@code true}, если файловый путь задаёт вложенный МД-объект относительно BM-топа
     * ({@code Справочник.Валюты} → {@code Справочник.Валюты.Форма.ФормаЭлемента}), а не только
     * вид модуля того же объекта ({@code …МодульОбъекта}/{@code …МодульМенеджера}).
     */
    private static boolean preferFileFullName(String fileFullName, String bmPath)
    {
        if (fileFullName == null || fileFullName.isEmpty())
            return false;
        if (bmPath == null || bmPath.isEmpty())
            return true;
        // Оба аргумента уже без вида модуля: fileFullName — из resolveFullNameOrNull, bmPath —
        // из eObjectToFullName/ownedChildFullNameFor. Повторный срез превратил бы
        // «…Форма.Форма» в «…Форма» и проверка вложенности ниже не прошла бы.
        String fileCanon = canonicalizeMdPath(fileFullName);
        String bmCanon = canonicalizeMdPath(bmPath);
        if (fileCanon == null || fileCanon.isEmpty())
            return false;
        if (bmCanon == null || bmCanon.isEmpty())
            return true;
        if (fileCanon.equals(bmCanon))
            return true;
        if (!fileCanon.startsWith(bmCanon + ".")) //$NON-NLS-1$
            return fileCanon.length() > bmCanon.length();
        String rest = fileCanon.substring(bmCanon.length() + 1);
        return rest.indexOf('.') > 0;
    }

    /** Убирает суффикс {@code :...} (номер строки штатной подписи) из MD-пути. */
    private static String stripColonFragment(String value)
    {
        if (value == null || value.isEmpty())
            return ""; //$NON-NLS-1$
        int colon = value.indexOf(':');
        if (colon > 0)
            return value.substring(0, colon).trim();
        return value.trim();
    }

    private static String trimPathDisplaySuffix(String value)
    {
        if (value == null || value.isEmpty())
            return value != null ? value : ""; //$NON-NLS-1$
        while (value.endsWith(".") || value.endsWith(":")) //$NON-NLS-1$ //$NON-NLS-2$
            value = value.substring(0, value.length() - 1);
        return value;
    }

    private static String modulePathFromTableItem(Object tableItem)
    {
        String path = projectRelativePathFromTableItem(tableItem);
        if (path == null || path.isEmpty())
            return null;
        GetRef.ModuleRef ref = GetRef.pathToModuleRef(path);
        return ref != null ? ref.modulePath : null;
    }

    /**
     * Полное имя модуля из его файла — запасной путь для {@code BslReferenceMatch}, у которого
     * {@code Match.getFile()} возвращает {@code null} (файл модуля определяется по URI ссылки,
     * см. {@link #bslReferenceMatchFile}).
     */
    private static String modulePathFromFile(IFile file)
    {
        try
        {
            IPath rel = file.getProjectRelativePath();
            if (rel == null)
                return null;
            GetRef.ModuleRef ref = GetRef.pathToModuleRef(rel.toString());
            return ref != null ? ref.modulePath : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Путь через верхний BM-объект совпадения — тот же механизм, что и штатный двойной клик по строке
     * поиска для открытия редактора объекта. Надёжнее и проще, чем парсинг подписей дерева:
     * работает для любого типа {@code Match} (не только {@code TextSearchModelMatch}) и даёт
     * точное полное имя верхнего MD-объекта без каких-либо таблиц соответствия.
     *
     * <p>{@code com._1c.g5.v8.dt.search.core.Match} (базовый класс всех совпадений поиска) хранит
     * {@code long getMetadataTopObjectId()} (публичный) и {@code protected Optional<IBmObject> resolveObjectById(long)}.
     * {@code IBmObject extends EObject} — полученный объект можно напрямую отдать в уже существующий
     * {@link GetRef#eObjectToFullName(EObject)} (тот же код, что используется для навигатора/редакторов).
     * Оба метода найдены декомпиляцией {@code com._1c.g5.v8.dt.search.core_*.jar} и {@code com._1c.g5.v8.bm.core_*.jar}
     * из {@code C:\VC\EDT-plugin-WS\.metadata\.plugins\org.eclipse.pde.core\.bundle_pool\plugins}.
     *
     * <p>Может вернуть {@code null}, если BM-модель уже диспозирована/транзакция неактивна —
     * тогда {@link #formatPathForTableItem} падает в файловые/{@code ownerNode}-стратегии.
     */
    private static String bmTopObjectPathFromTableItem(Object tableItem)
    {
        try
        {
            Object match = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
            if (match == null)
                return null;
            Object topIdObj = Global.invoke(match, "getMetadataTopObjectId"); //$NON-NLS-1$
            if (!(topIdObj instanceof Long topId) || topId < 0) // IBmObject.BM_NULL_ID == -1
                return null;
            Object optObj = Global.invoke(match, "resolveObjectById", topId); //$NON-NLS-1$
            if (!(optObj instanceof java.util.Optional<?> opt) || opt.isEmpty())
                return null;
            Object bmObject = opt.get();
            if (!(bmObject instanceof EObject))
                return null;
            String path = GetRef.eObjectToFullName((EObject) bmObject);
            return appendOwnedChildSegmentIfMissing(path, match);
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * Формы/макеты, принадлежащие объекту метаданных (Справочник.Форма.Список1 и т.п.), не являются
     * отдельным bm-топ-объектом с точки зрения {@code getMetadataTopObjectId()} — у вхождения внутри
     * них он резолвится к объекту-владельцу (напр. Справочнику), поэтому базовый путь не содержит
     * сегмент самой формы/макета. Однако собственный BM-ресурс формы/макета (корень {@code eContainer()}
     * цепочки от найденного вхождения) имеет URI вида {@code bm://Конфигурация/Catalog.Справочник1.Form.ФормаСписка.Form}
     * / {@code bm://Конфигурация/Catalog.Справочник1.Template.СхемаКомпоновки.Template} — содержит
     * полный путь включая тип+имя формы/макета, с одним лишним хвостовым сегментом-маркером вида
     * ({@code .Form}/{@code .Template}), дублирующим тип последней пары. Убрав этот хвост и прогнав
     * через {@link MdTypeMapping#bmFqnToRuFullName(String)} (тот же маппер, что и для остального пути),
     * получаем полный путь. Найдено логированием фактических {@code eResource().getURI()} в разных
     * случаях (формы, макеты объекта, общие макеты/формы, СКД).
     */
    /**
     * Резолвит "найденный объект" вхождения (BM/EMF-объект, где сработало совпадение) единообразно
     * для разных подклассов {@code Match} — панель «Поиск» (текстовый поиск, {@link TextSearchModelMatch})
     * и «Найти ссылки на объект» ({@link BmReferenceMatch}, где источник ссылки — {@code getSource()})
     * дают РАЗНЫЕ подклассы, но обе задачи (колонки «Путь»/«Свойство») по сути одна и та же —
     * определить, ГДЕ внутри модели (в т.ч. внутри формы/СКД/табл. документа) лежит вхождение.
     */
    private static EObject resolveMatchLeaf(Object match)
    {
        try
        {
            if (match instanceof TextSearchModelMatch tsm)
            {
                Optional<?> opt = tsm.resolveMatchObject();
                return opt.isPresent() && opt.get() instanceof EObject eObj ? eObj : null;
            }
            if (match instanceof BmReferenceMatch brm)
            {
                Optional<?> opt = brm.getSource().resolve();
                return opt.isPresent() && opt.get() instanceof EObject eObj ? eObj : null;
            }
            if (match instanceof BmObjectMatch bom)
            {
                Optional<?> opt = bom.resolve();
                return opt.isPresent() && opt.get() instanceof EObject eObj ? eObj : null;
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /** Feature вхождения — см. {@link #resolveMatchLeaf}, тот же разнобой подклассов {@code Match}. */
    private static EStructuralFeature resolveMatchFeature(Object match)
    {
        if (match instanceof TextSearchModelMatch tsm)
            return tsm.getFeature();
        if (match instanceof BmReferenceMatch brm)
            return brm.getFeature();
        return null;
    }

    /**
     * МД-объект-владелец вхождения ({@code getMetadataTopObjectId()} + {@code resolveObjectById()} —
     * оба метода объявлены на базовом {@code Match}, {@code resolveObjectById} — protected, отсюда
     * рефлексия; тот же механизм, что уже верно резолвит колонку «Путь», см.
     * {@link #bmTopObjectPathFromTableItem}), работает единообразно для ЛЮБОГО подкласса {@code Match}.
     */
    private static EObject resolveMatchTopMdObject(Object match)
    {
        try
        {
            Object topIdObj = Global.invoke(match, "getMetadataTopObjectId"); //$NON-NLS-1$
            if (!(topIdObj instanceof Long topId) || topId < 0)
                return null;
            Object optObj = Global.invoke(match, "resolveObjectById", topId); //$NON-NLS-1$
            if (!(optObj instanceof Optional<?> opt) || opt.isEmpty())
                return null;
            return opt.get() instanceof EObject eObj ? eObj : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * BM-объекты, полученные РАЗНЫМИ резолвами (напр. {@code eContainer()} у одного и тот же
     * логический объект через {@link #resolveMatchTopMdObject}), — РАЗНЫЕ Java-инстансы ({@code !=}),
     * даже когда представляют один и тот же объект БД (нестабильность идентичности BM-объектов,
     * многократно всплывавшая в этой сессии). {@code bmGetId()} — стабильный идентификатор в рамках
     * одной транзакции, в отличие от ссылочной идентичности. Без этого сравнения обход в
     * {@link #hierarchicalPropertyPath} не останавливался на объекте-владельце (полученном ЭТИМ,
     * а не {@code eContainer()}, путём) и добавлял лишний ведущий сегмент с его именем.
     */
    static boolean sameBmObject(EObject a, EObject b)
    {
        if (a == b)
            return true;
        if (a instanceof com._1c.g5.v8.bm.core.IBmObject ba && b instanceof com._1c.g5.v8.bm.core.IBmObject bb)
            return ba.bmGetId() == bb.bmGetId();
        return false;
    }

    private static String appendOwnedChildSegmentIfMissing(String path, Object match)
    {
        if (path == null || path.isEmpty())
            return path;
        try
        {
            EObject leaf = resolveMatchLeaf(match);
            if (leaf == null)
                return path;
            String childFullName = ownedChildFullNameFor(leaf);
            return childFullName != null ? childFullName : path;
        }
        catch (Exception e)
        {
            return path;
        }
    }

    /**
     * Полное имя формы/макета объекта (напр. {@code Справочник.Справочник1.Форма.ФормаСписка}) по
     * URI собственного BM-ресурса найденного вхождения — см. {@link #appendOwnedChildSegmentIfMissing}.
     * Используется и для колонки «Путь», и для навигации ({@link #openDcsMatch}), т.к. для таких
     * вложенных объектов {@code getMetadataTopObjectId()} резолвится к владельцу, а не к форме/макету.
     *
     * @return полное русское имя формы/макета, или {@code null}, если вхождение не в таком объекте
     *         (обычный МД-объект, общий макет/форма — там владелец и так резолвится верно)
     */
    private static String ownedChildFullNameFor(EObject leaf)
    {
        EObject root = leaf;
        for (EObject cur = leaf; cur != null; cur = cur.eContainer())
            root = cur;
        Resource resource = root.eResource();
        if (resource == null)
            return null;
        URI uri = resource.getURI();
        if (uri == null || !"bm".equals(uri.scheme())) //$NON-NLS-1$
            return null;
        String uriPath = uri.path();
        if (uriPath == null)
            return null;
        if (uriPath.startsWith("/")) //$NON-NLS-1$
            uriPath = uriPath.substring(1);
        String[] parts = uriPath.split("\\."); //$NON-NLS-1$
        if (parts.length >= 5 && parts[parts.length - 1].equals(parts[parts.length - 3]))
            uriPath = uriPath.substring(0, uriPath.length() - parts[parts.length - 1].length() - 1);
        return MdTypeMapping.bmFqnToRuFullName(uriPath);
    }

    private static final Set<String> LOGGED_API_CLASSES = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /**
     * Разовая диагностика (по разу на класс): вызывает все публичные нуль-арг методы объекта
     * (getX()/isX()) и логирует имя + тип/значение результата. Оставлено на случай новых
     * непокрытых типов совпадений в будущем; основной путь теперь —
     * {@link #bmTopObjectPathFromTableItem}.
     */
    private static void logObjectApiOnce(String label, Object obj)
    {
        if (obj == null)
            return;
        Class<?> cls = obj.getClass();
        String key = label + ":" + cls.getName(); //$NON-NLS-1$
        if (!LOGGED_API_CLASSES.add(key))
            return;
        StringBuilder sb = new StringBuilder();
        sb.append("API ").append(label).append(" class=").append(cls.getName()); //$NON-NLS-1$ //$NON-NLS-2$
        for (Class<?> c = cls; c != null; c = c.getSuperclass())
        {
            for (java.lang.reflect.Method m : c.getDeclaredMethods())
            {
                if (m.getParameterCount() != 0)
                    continue;
                String name = m.getName();
                if (!(name.startsWith("get") || name.startsWith("is"))) //$NON-NLS-1$ //$NON-NLS-2$
                    continue;
                if (name.equals("getClass")) //$NON-NLS-1$
                    continue;
                if (!java.lang.reflect.Modifier.isPublic(m.getModifiers()))
                    continue;
                sb.append("\n  ").append(name).append("(): ").append(m.getReturnType().getName()); //$NON-NLS-1$ //$NON-NLS-2$
                try
                {
                    m.setAccessible(true);
                    Object value = m.invoke(obj);
                    if (value == null)
                        sb.append(" = null"); //$NON-NLS-1$
                    else if (value instanceof String || value instanceof Number || value instanceof Boolean)
                        sb.append(" = ").append(value); //$NON-NLS-1$
                    else
                        sb.append(" -> ").append(value.getClass().getName()) //$NON-NLS-1$
                          .append(" toString=").append(String.valueOf(value)); //$NON-NLS-1$
                }
                catch (Exception e)
                {
                    sb.append(" [ошибка вызова: ").append(e).append(']'); //$NON-NLS-1$
                }
            }
        }
        log(sb.toString());
    }

    private static String projectRelativePathFromTableItem(Object tableItem)
    {
        try
        {
            Object match = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
            if (match == null)
                return null;
            Object file = Global.invoke(match, "getFile"); //$NON-NLS-1$
            if (file == null)
                return null; // матчи внутри бизнес-модели (реквизиты/команды формы и т.п.) без файла — ожидаемо,
                            // путь для них строится через bmTopObjectPathFromTableItem/ownerNode (см. formatPathForTableItem)
            Object relPath = Global.invoke(file, "getProjectRelativePath"); //$NON-NLS-1$
            if (relPath == null)
                return null;
            Object pathStr = Global.invoke(relPath, "toString"); //$NON-NLS-1$
            return pathStr instanceof String ? (String) pathStr : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /** Путь из {@code Match.getFile()} — модуль или полное имя МД (форма, макет…). */
    private static String mdPathFromTableItemFile(Object tableItem)
    {
        try
        {
            String path = projectRelativePathFromTableItem(tableItem);
            if (path == null || path.isEmpty())
                return null;
            GetRef.ModuleRef ref = GetRef.pathToModuleRef(path);
            if (ref != null && ref.modulePath != null && !ref.modulePath.isEmpty())
                return ref.modulePath;
            return GetRef.pathToFullName(path);
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private static String extractPropertyText(Object tableItem)
    {
        String hierarchicalPath = hierarchicalPropertyPath(tableItem);
        if (hierarchicalPath != null && !hierarchicalPath.isEmpty())
            return hierarchicalPath;
        try
        {
            Object styled = Global.invoke(tableItem, "getPropertyText"); //$NON-NLS-1$
            if (styled instanceof StyledString)
                return stripLineNumberSuffix(((StyledString) styled).getString());
        }
        catch (Exception ignored) {}
        return ""; //$NON-NLS-1$
    }

    /** Убирает хвостовой {@code :123} — номер строки уже в колонке «Строка». */
    private static String stripLineNumberSuffix(String value)
    {
        if (value == null || value.isEmpty())
            return ""; //$NON-NLS-1$
        int colon = value.lastIndexOf(':');
        if (colon <= 0 || colon >= value.length() - 1)
            return value.trim();
        String after = value.substring(colon + 1).trim();
        if (after.isEmpty())
            return value.trim();
        for (int i = 0; i < after.length(); i++)
        {
            if (!Character.isDigit(after.charAt(i)))
                return value.trim();
        }
        return value.substring(0, colon).trim();
    }

    /** Технические обёртки EMF, не показываемые отдельным сегментом пути (одна голая ссылка без смысловой нагрузки). */
    private static final Set<String> DCS_FEATURE_SKIP =
        Set.of("template", "localValue"); //$NON-NLS-1$ //$NON-NLS-2$

    /**
     * Русская подпись feature — не своя таблица переводов, а штатный механизм платформы
     * ({@code com._1c.g5.v8.dt.common.Functions.featureToLabel()}, тот же {@code Function<EStructuralFeature,String>},
     * которым сама панель поиска строит {@code IMatchItem.getPropertyText()} — см. декомпиляцию
     * {@code TreeTableItemFactory.getPropertyDescription(EObject, EStructuralFeature)}).
     * Пробелы убираются — по требованию пользователя сегменты пути идут без пробелов
     * («Макет.ВариантыНастроек.Основной.Представление.ru»).
     *
     * <p>Для Moxel (табличный документ) {@code featureToLabel()} ничего не находит — декомпиляция
     * показала, что он ищет строку по ключу {@code nsURI|EClass|feature} в реестре
     * {@code LocalizationManager}, а бандл {@code com._1c.g5.v8.dt.moxel.ui} регистрирует переводы
     * НЕ для реальных EMF-классов Moxel, а для отдельной descriptor-модели панели свойств
     * ({@code CellsProperties} и т.п., см. {@code moxel.ui/plugin.xml},
     * {@code objectDescriptors}/{@code localization.bundles}) — те же самые русские строки 1С
     * ("Текст", "Параметр" и т.п.), но под другим именем EClass. Поэтому для Moxel —
     * {@link #moxelFeatureLabel}, тоже через {@code LocalizationManager}, просто с ключом по
     * descriptor-классу, а не по самодельной таблице переводов.
     */
    private static String dcsFeatureLabel(EStructuralFeature feature)
    {
        String label = rawFeatureLabel(feature);
        return label != null ? toCamelCase(label) : null;
    }

    /**
     * Подпись feature КАК ЕСТЬ, без склейки слов {@link #toCamelCase} — именно в таком виде
     * («Вычисляемые поля», а не «ВычисляемыеПоля») подпись показывает панель «Свойства», поэтому
     * для поиска поля в панели ({@link PropertyFieldFocus}) нужен этот вариант, а не
     * {@link #dcsFeatureLabel} (тот собирает сегменты пути, где пробелы недопустимы).
     */
    /** Подпись признака для фокуса поля панели «Свойства» ({@link PropertyFieldFocus}). */
    static String featureLabelForFocus(EStructuralFeature feature)
    {
        return rawFeatureLabel(feature);
    }

    private static String rawFeatureLabel(EStructuralFeature feature)
    {
        if (feature == null)
            return null;
        if (DCS_FEATURE_SKIP.contains(feature.getName()))
            return null;
        // Moxel-соответствие — ПЕРВЫМ: Functions.featureToLabel() никогда не возвращает null/пусто —
        // при неудачном поиске в реестре локализации он сам подставляет StringUtils.nameToText(name)
        // (например "text" → "Text"), поэтому проверка "label == null" после его вызова никогда не
        // сработала бы как признак «перевода нет» (найдено логированием: 0 вызовов moxelFeatureLabel).
        String label = moxelFeatureLabel(feature);
        if (label == null || label.isBlank())
        {
            try
            {
                label = Functions.featureToLabel().apply(feature);
            }
            catch (Exception e)
            {
                label = null;
            }
        }
        if (label == null || label.isBlank())
            label = feature.getName();
        return label;
    }

    /**
     * Ключ реестра {@code LocalizationManager}: {@code feature-names|<nsURI>|<descriptor-EClass>|<feature>}
     * (см. декомпиляцию {@code FeatureNameLocalizationProvider.getKey}). {@code nsURI} и соответствие
     * «реальный EClass → descriptor-EClass» — из {@code com._1c.g5.v8.dt.moxel.ui/plugin.xml}
     * ({@code objectDescriptors}), не догадка. Расширять список по мере необходимости (сейчас нужен
     * только {@code Cell→CellsProperties} для «Текст»/«Параметр» ячейки).
     */
    private static final String MOXEL_FEATURE_NAMES_KEY_PREFIX =
        "feature-names|http://g5.1c.ru/v8/dt/moxel/content|"; //$NON-NLS-1$
    private static final Map<String, String> MOXEL_DESCRIPTOR_CLASS_BY_ECLASS = Map.of(
        "Cell", "CellsProperties" //$NON-NLS-1$ //$NON-NLS-2$
    );

    private static String moxelFeatureLabel(EStructuralFeature feature)
    {
        String eClassName = feature.getEContainingClass().getName();
        String descriptorClass = MOXEL_DESCRIPTOR_CLASS_BY_ECLASS.get(eClassName);
        if (descriptorClass == null)
            return null;
        try
        {
            String key = MOXEL_FEATURE_NAMES_KEY_PREFIX + descriptorClass + "|" + feature.getName(); //$NON-NLS-1$
            String value = LocalizationManager.getInstance().getString(key);
            return value;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * «Вычисляемые поля» → «ВычисляемыеПоля» (не просто удаление пробелов — второе и следующие
     * слова обычной русской фразы начинаются со строчной буквы, при склейке без капитализации
     * граница слов исчезает: «Вычисляемыеполя»).
     */
    private static String toCamelCase(String phrase)
    {
        StringBuilder sb = new StringBuilder(phrase.length());
        for (String word : phrase.split("\\s+")) //$NON-NLS-1$
        {
            if (word.isEmpty())
                continue;
            sb.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1)
                sb.append(word.substring(1));
        }
        return sb.toString();
    }

    /** EMap-ключ (с нуля) → видимый номер строки/колонки табличного документа (с единицы). */
    private static String oneBased(Object key)
    {
        return key instanceof Number n ? String.valueOf(n.intValue() + 1) : String.valueOf(key);
    }

    private static String dcsElementName(EObject node)
    {
        Object name = Global.invoke(node, "getName"); //$NON-NLS-1$
        return (name instanceof String s && !s.isBlank()) ? s : null;
    }

    private static final String SUPPRESSION_MODEL_URI = "http://g5.1c.ru/v8/dt/check/suppress/model"; //$NON-NLS-1$

    /** Удаляем настройки подавления из обычного поиска, включая штатные счётчики. */
    private static void removeSuppressionMatches(ISearchResult result)
    {
        if (result == null || SuppressionReferencesSearch.isResult(result)
            || !"com._1c.g5.v8.dt.internal.search.ui.SearchResult" //$NON-NLS-1$
            .equals(result.getClass().getName()))
            return;
        List<Object> unwanted = new ArrayList<>();
        Object elements = Global.invoke(result, "getElements"); //$NON-NLS-1$
        if (elements instanceof Iterable<?> items)
        {
            for (Object element : items)
            {
                Object matches = Global.invoke(result, "getMatches", element); //$NON-NLS-1$
                if (!(matches instanceof Iterable<?> occurrences))
                    continue;
                for (Object match : occurrences)
                {
                    EStructuralFeature feature = resolveMatchFeature(match);
                    if (feature != null
                        && SUPPRESSION_MODEL_URI.equals(feature.getEContainingClass().getEPackage().getNsURI()))
                        unwanted.add(match);
                }
            }
        }
        if (!unwanted.isEmpty())
            Global.invokeVoid(result, "removeMatches", unwanted); //$NON-NLS-1$
    }

    /**
     * Полный путь до найденного вхождения внутри модели МД-объекта — не только внутри схемы
     * компоновки данных (СКД), управляемой формы (Form) или табличного документа (Moxel/
     * SpreadsheetDocument), но и для обычных вложенных реквизитов/элементов метаданных — например
     * «Макет.ВариантыНастроек.Основной.Представление.ru», «Элементы.Поле1.Заголовок.ru» (без
     * промежуточных контейнеров — имена элементов формы уникальны во всём дереве формы),
     * «Область(3,2).Текст.ru»/«Область(4,1).Параметр» или «Реквизиты.Валюта2.Типы» (без пробелов
     * внутри сегментов) — вместо штатной короткой подписи {@code IMatchItem.getPropertyText()}
     * (см. {@link #extractPropertyText}). Алгоритм не специфичен для СКД: обход
     * {@code eContainer()}/{@code eContainingFeature()} через штатный {@link Functions#featureToLabel()}
     * — общая EMF-инфраструктура, работает для любой поддерживаемой модели (проверка типа match —
     * только чтобы не трогать вхождения БСЛ-модулей/файлов, для которых нет смысла).
     *
     * <p>Терминальный сегмент: если найденный объект — запись {@code EMap} (например, конкретная
     * локаль в {@code LocalString.getContent()}/{@code Titled.getTitle()}), путь оканчивается её
     * ключом (кодом локали); иначе — подписью features самого найденного объекта.
     *
     * <p>Для остальных типов вхождений (BSL-модуль, файловый поиск и т.п.) возвращает {@code null} —
     * вызывающий код ({@link #extractPropertyText}) откатывается на старое поведение.
     */
    private static String hierarchicalPropertyPath(Object tableItem)
    {
        try
        {
            Object matchObj = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
            String suppressionProperty = SuppressionReferencesSearch.propertyText(matchObj);
            if (suppressionProperty != null)
                return suppressionProperty;
            if (!(matchObj instanceof TextSearchModelMatch) && !(matchObj instanceof BmReferenceMatch))
                return null;

            EObject leaf = resolveMatchLeaf(matchObj);
            if (leaf == null)
                return null;

            // Границей обхода вверх служит МД-объект-владелец (getMetadataTopObjectId(), тот же,
            // что уже верно резолвит колонку «Путь» — см. bmTopObjectPathFromTableItem) — единый
            // механизм для ЛЮБОГО вложенного вхождения, не только DCS/формы/табл. документа: для
            // обычного реквизита объекта (напр. Реквизиты.Валюта2.Типы) обход останавливается на
            // самом объекте-владельце (Справочнике), а для вхождений внутри формы/СКД/табл. документа
            // не мешает — они всё равно root СВОЕГО отдельного BM-ресурса (eContainer()==null),
            // так что обход останавливается там раньше, до Справочника, независимо от top.
            EObject top = resolveMatchTopMdObject(matchObj);

            return metadataPropertyPath(leaf, resolveMatchFeature(matchObj), top);
        }
        catch (Exception e)
        {
            log("hierarchicalPropertyPath: " + e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Полный путь вхождения — колонки «Путь» и «Свойство» одной строкой (подпись правки в
     * {@link ConfigSearchReplace}). Для модуля — путь модуля. {@code null} — путь определить не удалось.
     */
    static String matchDisplayPath(Object match)
    {
        try
        {
            if (match instanceof TextSearchFileMatch fileMatch)
            {
                String module = fileMatch.getFile() != null ? modulePathFromFile(fileMatch.getFile()) : null;
                String path = module != null ? canonicalizeMdPath(module) : ""; //$NON-NLS-1$
                return path.isEmpty() ? null : path;
            }
            EObject top = resolveMatchTopMdObject(match);
            String path = top != null ? appendOwnedChildSegmentIfMissing(GetRef.eObjectToFullName(top), match) : null;
            EObject leaf = resolveMatchLeaf(match);
            String property = leaf != null ? metadataPropertyPath(leaf, resolveMatchFeature(match), top) : null;
            if (path == null || path.isEmpty())
                return property;
            return property != null && !property.isEmpty() ? path + "." + property : path; //$NON-NLS-1$
        }
        catch (Exception e)
        {
            log("matchDisplayPath: " + e); //$NON-NLS-1$
            return null;
        }
    }

    /** Общий путь свойства для штатного поиска и поиска битых ссылок. */
    static String metadataPropertyPath(EObject leaf, EStructuralFeature feature, EObject top)
    {
        try
        {
            List<String> terminal = new ArrayList<>();
            EObject walkStart;
            if (leaf instanceof java.util.Map.Entry<?, ?> entry)
            {
                // Для DCS Presentation (LocalStringMapEntry -> LocalString -> Presentation -> ...)
                // сегмент "Заголовок"/"Представление" даёт containingFeature обёртки Presentation при
                // проходе цикла ниже (её feature — не "content"). Но title-подобные EMap<String,String>
                // без обёртки (FormCommand/FormAttribute/FormField.getTitle()) хранятся ПРЯМО на
                // объекте — там нет такой обёртки, и без этой ветки терялся сегмент "Заголовок"
                // (было "КомандыФормы.Команда2.ru" вместо "КомандыФормы.Команда2.Заголовок.ru").
                EStructuralFeature entryFeature = leaf.eContainingFeature();
                if (entryFeature != null && !"content".equals(entryFeature.getName())) //$NON-NLS-1$
                {
                    String entryFeatureLabel = dcsFeatureLabel(entryFeature);
                    if (entryFeatureLabel != null)
                        terminal.add(entryFeatureLabel);
                }
                Object key = entry.getKey();
                if (key != null)
                    terminal.add(String.valueOf(key));
                walkStart = leaf.eContainer();
            }
            else
            {
                String featureLabel = dcsFeatureLabel(feature);
                if (featureLabel != null)
                    terminal.add(featureLabel);
                walkStart = leaf;
            }

            LinkedList<String> path = new LinkedList<>();
            Object pendingCellColumn = null;
            // Элементы формы (FormField) могут быть вложены рекурсивно (напр. колонка Код внутри
            // поля-таблицы Список — оба хранятся через одну и ту же containment-feature "items",
            // FormItemContainer.getItems()) — но имена элементов формы уникальны во ВСЁМ дереве
            // формы, поэтому промежуточные контейнеры (Список) в пути не нужны: "Элементы.Код",
            // а не "Элементы.Список.Элементы.Код". formItemNameEmitted отслеживает, что имя
            // самого внутреннего (ближайшего к вхождению) элемента уже добавлено — остальные имена
            // и повторные метки "Элементы" в этой же цепочке пропускаются.
            boolean formItemNameEmitted = false;
            for (EObject node = walkStart; node != null && !sameBmObject(node, top); node = node.eContainer())
            {
                // Табличный документ (Moxel): Cell/Row — сами по себе не EMF containment-узлы с
                // осмысленным именем/подписью, а лишь ЗНАЧЕНИЯ записей EMap
                // (SpreadsheetDocument.getRows()/Row.getCells(), ключи — номер строки/колонки).
                // Один сегмент "Область(строка,колонка)" собирается из ДВУХ ключей этих EMap-записей
                // вместо generic-меток по containment-feature.
                if (node instanceof Cell || node instanceof Row)
                    continue;
                if (node instanceof java.util.Map.Entry<?, ?> mapEntry)
                {
                    Object value = mapEntry.getValue();
                    if (value instanceof Cell)
                    {
                        pendingCellColumn = mapEntry.getKey();
                        continue;
                    }
                    if (value instanceof Row && pendingCellColumn != null)
                    {
                        // EMap-ключи (SpreadsheetDocument.getRows()/Row.getCells()) — с нуля,
                        // видимые номера строки/колонки в редакторе — с единицы.
                        path.addFirst("Область(" + oneBased(mapEntry.getKey()) + "," //$NON-NLS-1$ //$NON-NLS-2$
                            + oneBased(pendingCellColumn) + ")"); //$NON-NLS-1$
                        continue;
                    }
                }

                EStructuralFeature containingFeature = node.eContainingFeature();
                // ВАЖНО: без instanceof FormField — контейнер "Список" (таблица, тип Table)
                // содержит колонки ТОЖЕ через "items" (FormItemContainer), но САМ Table НЕ
                // реализует FormField (проверено декомпиляцией TableImpl) — проверка типа узла
                // ошибочно исключала таблицы-контейнеры из дедупликации, оставляя "Список" в пути.
                boolean isNestedFormItem = containingFeature != null
                    && "items".equals(containingFeature.getName()); //$NON-NLS-1$

                String name = dcsElementName(node);
                if (name != null && (!isNestedFormItem || !formItemNameEmitted))
                {
                    path.addFirst(name);
                    if (isNestedFormItem)
                        formItemNameEmitted = true;
                }
                String label = dcsFeatureLabel(containingFeature);
                if (label != null && (!isNestedFormItem || path.isEmpty() || !label.equals(path.getFirst())))
                    path.addFirst(label);
            }
            path.addAll(terminal);
            return path.isEmpty() ? null : String.join(".", path); //$NON-NLS-1$
        }
        catch (Exception error)
        {
            Global.tempLog("broken-links-project", "property path failed uri=" + EcoreUtil.getURI(leaf)
                + " feature=" + feature + " error=" + error);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Object findOwningTreeNode(TreeViewer treeViewer, Object tableItem)
    {
        Object input = treeViewer.getInput();
        if (input == null || tableItem == null)
            return null;
        if (input instanceof Object[])
        {
            for (Object root : (Object[]) input)
            {
                Object found = findOwningTreeNodeRec(root, tableItem);
                if (found != null)
                    return found;
            }
            return null;
        }
        return findOwningTreeNodeRec(input, tableItem);
    }

    @SuppressWarnings("unchecked")
    private static Object findOwningTreeNodeRec(Object node, Object tableItem)
    {
        if (node == null)
            return null;

        Object ownItems = Global.invoke(node, "getTableItems"); //$NON-NLS-1$
        if (ownItems instanceof List<?>)
        {
            for (Object item : (List<Object>) ownItems)
            {
                if (item == tableItem || (item != null && item.equals(tableItem)))
                    return node;
            }
        }

        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        if (children instanceof List<?>)
        {
            for (Object child : (List<Object>) children)
            {
                Object found = findOwningTreeNodeRec(child, tableItem);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    /** Читает выделение из TableViewer; если пусто — из SWT {@link Table#getSelection()}. */
    private static List<Object> captureTableSelection(TableViewer tableViewer)
    {
        List<Object> fromViewer = tableViewer.getStructuredSelection().toList();
        if (!fromViewer.isEmpty())
            return new ArrayList<>(fromViewer);
        return captureSwtTableSelection(tableViewer);
    }

    private static List<Object> captureSwtTableSelection(TableViewer tableViewer)
    {
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed())
            return Collections.emptyList();

        List<Object> fromSwt = new ArrayList<>();
        for (TableItem item : table.getSelection())
        {
            Object data = item.getData();
            if (data != null)
                fromSwt.add(data);
        }
        return fromSwt;
    }

    /**
     * Нетерминальный узел: ищем строку по полному ключу path+property.
     * Терминальный узел: сначала path сохранённого ключа = path узла, затем ищем property в таблице.
     */
    private static List<Object> findRowsToRestore(TreeViewer treeViewer, TableViewer tableViewer,
            List<Object> selectedNodes, List<TableRowKey> wanted, boolean terminal)
    {
        if (wanted == null || wanted.isEmpty())
            return Collections.emptyList();

        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed())
            return Collections.emptyList();

        if (terminal)
            return findRowsForTerminal(table, selectedNodes, wanted);

        List<Object> found = new ArrayList<>();
        for (TableRowKey key : wanted)
        {
            for (TableItem item : table.getItems())
            {
                Object data = item.getData();
                if (data == null)
                    continue;
                TableRowKey candidate = rowKeyForElement(treeViewer, tableViewer, data);
                if (key.matches(candidate) && rowBelongsToCurrentContext(tableViewer, selectedNodes, data, false))
                {
                    found.add(data);
                    break;
                }
            }
        }
        return found;
    }

    private static List<Object> findRowsForTerminal(Table table, List<Object> selectedNodes, List<TableRowKey> wanted)
    {
        if (selectedNodes.size() != 1)
            return Collections.emptyList();

        List<Object> found = new ArrayList<>();
        for (TableRowKey key : wanted)
        {
            for (TableItem item : table.getItems())
            {
                Object data = item.getData();
                if (data == null)
                    continue;
                if (key.property.equals(extractPropertyText(data))
                    && rowBelongsToCurrentContext(null, selectedNodes, data, true))
                {
                    found.add(data);
                    break;
                }
            }
        }
        return found;
    }

    /**
     * Рекурсивно обходит дерево от {@code node} вниз, собирая в {@code nodesOut} все узлы
     * (листовые и групповые с непустым {@code getTableItems()}), которые нужно передать
     * в {@code changeSource(Object[])} — он сам для каждого такого узла вызовет {@code getTableItems()}.
     * Одновременно самостоятельно читаем {@code getTableItems()} тех же узлов для построения
     * карты {@code pathByItem} (путь — конкатенация подписей узлов от корня выбора до владельца).
     */
    @SuppressWarnings("unchecked")
    private static void collectRecursively(Object node,
            Set<Object> nodesOut, Map<Object, String> pathByItem)
    {
        Object ownItems = Global.invoke(node, "getTableItems"); //$NON-NLS-1$
        if (ownItems instanceof List<?> && !((List<?>) ownItems).isEmpty())
        {
            nodesOut.add(node); // changeSource сам вызовет node.getTableItems()
            for (Object tableItem : (List<Object>) ownItems)
                pathByItem.put(tableItem, formatPathForTableItem(tableItem, node));
        }

        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        if (children instanceof List<?>)
        {
            for (Object child : (List<Object>) children)
                collectRecursively(child, nodesOut, pathByItem);
        }
    }

    private static String extractLabel(Object matchTreeItem)
    {
        try
        {
            Object styled = Global.invoke(matchTreeItem, "getStyledText"); //$NON-NLS-1$
            if (styled instanceof StyledString)
                return ((StyledString) styled).getString();
        }
        catch (Exception ignored) {}
        return ""; //$NON-NLS-1$
    }

    /** Временная диагностика: краткое описание узла дерева для логов (метка + hasChildren). */
    private static String describeNodeForLog(Object node)
    {
        if (node == null)
            return "null"; //$NON-NLS-1$
        return "'" + extractLabel(node) + "'@" + System.identityHashCode(node) //$NON-NLS-1$ //$NON-NLS-2$
            + " hasChildren=" + hasChildren(node); //$NON-NLS-1$
    }

    private static String describeNodesForLog(List<Object> nodes)
    {
        if (nodes == null || nodes.isEmpty())
            return "[]"; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder("["); //$NON-NLS-1$
        for (int i = 0; i < nodes.size(); i++)
        {
            if (i > 0)
                sb.append(", "); //$NON-NLS-1$
            sb.append(describeNodeForLog(nodes.get(i)));
        }
        return sb.append(']').toString();
    }

    // -----------------------------------------------------------------------
    // Колонка «Путь»
    // -----------------------------------------------------------------------

    private static void installPathColumn(TableViewer tableViewer)
    {
        Table table = tableViewer.getTable();
        int[] orderBefore = table.getColumnOrder(); // типично [0,1,2] = иконка/Свойство/Текст

        TableViewerColumn column = new TableViewerColumn(tableViewer, SWT.LEFT);
        TableColumn swtColumn = column.getColumn();
        swtColumn.setText("Путь"); //$NON-NLS-1$
        swtColumn.setToolTipText(TooltipText.wrap(table, "Путь" + Global.pluginSignForTooltip())); //$NON-NLS-1$
        swtColumn.setResizable(true);
        swtColumn.setMoveable(false);
        swtColumn.setWidth(PATH_COLUMN_WIDTH);

        // ВАЖНО: обычный CellLabelProvider рисуется нативной отрисовкой Table (Windows custom draw);
        // в тёмной теме для строки под курсором (выделенной) это иногда даёт невидимый текст
        // (не тот цвет переднего плана, что у выделения). Соседние штатные колонки «Свойство»/«Текст»
        // используют owner-draw через (Delegating)StyledCellLabelProvider — там такого не бывает,
        // т.к. цвет текста берётся из GC в PaintItem, а не из нативной отрисовки строки.
        // Поэтому колонку «Путь» тоже делаем owner-draw через StyledString.
        column.setLabelProvider(new DelegatingStyledCellLabelProvider(new IStyledLabelProvider()
        {
            @Override
            public StyledString getStyledText(Object element)
            {
                Map<Object, String> pathByItem = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
                String path = pathByItem != null ? pathByItem.get(element) : null;
                return new StyledString(path != null ? path : ""); //$NON-NLS-1$
            }

            @Override
            public Image getImage(Object element) { return null; }

            @Override
            public void addListener(ILabelProviderListener listener) {}

            @Override
            public void dispose() {}

            @Override
            public boolean isLabelProperty(Object element, String property) { return false; }

            @Override
            public void removeListener(ILabelProviderListener listener) {}
        }));

        String cleanupKey = "tormozit.configSearchPathColumnCleanup"; //$NON-NLS-1$
        if (!Boolean.TRUE.equals(table.getData(cleanupKey)))
        {
            table.setData(cleanupKey, Boolean.TRUE);
            table.addDisposeListener(e -> {
                PATH_MAPS_BY_TABLE_VIEWER.remove(tableViewer);
                PATH_COLUMN_BY_TABLE_VIEWER.remove(tableViewer);
                DEFERRED_PROVIDER_BY_TABLE_VIEWER.remove(tableViewer);
                SAVED_TABLE_SELECTION_BY_VIEWER.remove(tableViewer);
            });
        }

        PATH_COLUMN_BY_TABLE_VIEWER.put(tableViewer, swtColumn);

        // Новая колонка физически добавляется последней — переставляем визуально перед «Свойство»
        // (вторая в штатном порядке после иконки): новый порядок — иконка, Путь, Свойство, Текст.
        int newColumnIndex = table.getColumnCount() - 1; // физический индекс добавленной колонки
        try
        {
            int[] newOrder = new int[orderBefore.length + 1];
            newOrder[0] = orderBefore[0];       // иконка — первой
            newOrder[1] = newColumnIndex;         // «Путь» — второй, перед «Свойством»
            for (int i = 1; i < orderBefore.length; i++)
                newOrder[i + 1] = orderBefore[i];
            table.setColumnOrder(newOrder);
        }
        catch (Exception e)
        {
            log("installPathColumn: не удалось переставить колонку перед «Свойством»: " + e); //$NON-NLS-1$
        }
    }

    private static void installTableCopyHandler(TreeViewer treeViewer, TableViewer tableViewer)
    {
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed() || table.getData(COPY_HOOKED_KEY) != null)
            return;
        table.setData(COPY_HOOKED_KEY, Boolean.TRUE);
        table.addListener(SWT.KeyDown, event -> {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return;
            if ((event.stateMask & (SWT.MOD1 | SWT.CTRL)) == 0)
                return;
            if (event.keyCode != 'c' && event.keyCode != 'C')
                return;
            if (copySelectedTableRowsToClipboard(treeViewer, tableViewer))
                event.doit = false;
        });
    }

    private static boolean copySelectedTableRowsToClipboard(TreeViewer treeViewer, TableViewer tableViewer)
    {
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed())
            return false;
        TableItem[] selected = table.getSelection();
        if (selected == null || selected.length == 0)
            return false;

        StringBuilder clipboard = new StringBuilder();
        int[] columnOrder = table.getColumnOrder();
        for (TableItem item : selected)
        {
            if (item == null || item.isDisposed())
                continue;
            Object element = item.getData();
            if (clipboard.length() > 0)
                clipboard.append('\n');
            boolean firstCol = true;
            for (int col : columnOrder)
            {
                TableColumn column = table.getColumn(col);
                if (column == null || column.isDisposed() || column.getWidth() <= 0)
                    continue;
                if (column.getText() == null || column.getText().isEmpty())
                    continue; // иконка
                if (!firstCol)
                    clipboard.append('\t');
                firstCol = false;
                clipboard.append(cellTextForCopy(treeViewer, tableViewer, element, item, col, table));
            }
        }
        if (clipboard.length() == 0)
            return false;
        Clipboard cb = new Clipboard(table.getDisplay());
        try
        {
            cb.setContents(
                new Object[] { clipboard.toString() },
                new Transfer[] { TextTransfer.getInstance() });
        }
        finally
        {
            cb.dispose();
        }
        return true;
    }

    private static String cellTextForCopy(TreeViewer treeViewer, TableViewer tableViewer, Object element,
            TableItem item, int columnIndex, Table table)
    {
        TableColumn pathColumn = PATH_COLUMN_BY_TABLE_VIEWER.get(tableViewer);
        if (pathColumn != null && table.getColumn(columnIndex) == pathColumn && element != null)
        {
            Map<Object, String> pathByItem = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
            if (pathByItem != null)
            {
                String path = pathByItem.get(element);
                if (path != null)
                    return path;
            }
            Object owner = findOwningTreeNode(treeViewer, element);
            if (owner != null)
                return formatPathForTableItem(element, owner);
        }

        String text = item.getText(columnIndex);
        if (text != null && !text.isEmpty())
            return text;

        if (element == null)
            return ""; //$NON-NLS-1$
        TableColumn column = table.getColumn(columnIndex);
        String header = column != null ? column.getText() : ""; //$NON-NLS-1$
        if ("Свойство".equals(header)) //$NON-NLS-1$
            return extractPropertyText(element);
        return extractMatchText(element);
    }

    private static String extractMatchText(Object tableItem)
    {
        StyledString styled = extractMatchStyledText(tableItem);
        return styled != null ? styled.getString() : ""; //$NON-NLS-1$
    }

    /**
     * Как {@link #extractMatchText}, но с подсветкой вхождения — тем же стилем, что и в панели
     * текстового поиска ({@link SmartMatchHighlight#textOnlyStyler}, цвет фильтра из настроек
     * плагина — не штатные стили 1С — для единообразия подсветки между обоими режимами поиска).
     * {@code TextSearchFileMatch} и {@code TextSearchModelMatch} имеют одинаковые по сигнатуре
     * {@code getText()}/{@code getTextOffset()}/{@code getTextLength()} (смещение/длина вхождения
     * в тексте) — читаются рефлексией единообразно для обоих типов. Для типов без текста вхождения
     * (напр. {@code BmObjectMatch}) — обычный текст без подсветки (штатный {@code getDecoratedText()}/
     * {@code getStyledText()}, но без его стилей).
     */
    private static StyledString extractMatchStyledText(Object tableItem)
    {
        Object match = Global.invoke(tableItem, "getData"); //$NON-NLS-1$
        Object textObj = match != null ? Global.invoke(match, "getText") : null; //$NON-NLS-1$
        if (!(textObj instanceof String text))
        {
            StyledString plain = plainMatchStyledText(tableItem);
            return plain != null ? highlightSearchedObjectOccurrences(plain.getString()) : null;
        }

        Object offObj = Global.invoke(match, "getTextOffset"); //$NON-NLS-1$
        Object lenObj = Global.invoke(match, "getTextLength"); //$NON-NLS-1$
        if (!(offObj instanceof Integer off) || !(lenObj instanceof Integer len)
            || len <= 0 || off < 0 || off > text.length())
            return new StyledString(text);
        return matchStyledText(text, off.intValue(), len.intValue());
    }

    /**
     * Строка текста с подсвеченным фрагментом {@code off..off+len} — для вхождения и для текста после
     * замены ({@link ConfigSearchReplace.ReplacedText}; пустая замена — {@code len == 0}, без подсветки).
     */
    private static StyledString matchStyledText(String text, int off, int len)
    {
        off = Math.max(0, Math.min(off, text.length()));
        int end = Math.min(off + Math.max(len, 0), text.length());

        // Многострочный текст (например запрос СКД/динамического списка) — match.getText() отдаёт
        // ВЕСЬ текст целиком, а не одну строку (как для БСЛ, где вхождение уже приходит построчно) —
        // SWT-ячейка таблицы показывает только первую строку, остальное обрезается визуально. Поэтому
        // вырезаем именно ту строку, где реально произошло совпадение, а не весь текст с начала.
        int lineStart = text.lastIndexOf('\n', Math.max(off - 1, 0)) + 1; //$NON-NLS-1$
        int lineEndNl = text.indexOf('\n', end); //$NON-NLS-1$
        int lineEnd = lineEndNl < 0 ? text.length() : lineEndNl;
        while (lineEnd > lineStart && text.charAt(lineEnd - 1) == '\r')
            lineEnd--;
        String rawLine = text.substring(lineStart, lineEnd);
        int leadWs = 0;
        while (leadWs < rawLine.length() && Character.isWhitespace(rawLine.charAt(leadWs)))
            leadWs++;
        int trailWs = 0;
        while (trailWs < rawLine.length() - leadWs && Character.isWhitespace(rawLine.charAt(rawLine.length() - 1 - trailWs)))
            trailWs++;
        String line = rawLine.substring(leadWs, rawLine.length() - trailWs);
        int relOff = off - lineStart - leadWs;
        int relEnd = relOff + (end - off);
        relOff = Math.max(0, Math.min(relOff, line.length()));
        relEnd = Math.max(relOff, Math.min(relEnd, line.length()));

        StyledString ss = new StyledString();
        // plainStyler(), а не без стиля вообще — иначе у "голого" куска текста нет ни одного
        // StyleRange (см. SmartMatchHighlight.plainStyler()).
        if (relOff > 0)
            ss.append(line.substring(0, relOff), SmartMatchHighlight.plainStyler());
        if (relEnd > relOff)
            ss.append(line.substring(relOff, relEnd), MATCH_TEXT_STYLER);
        if (relEnd < line.length())
            ss.append(line.substring(relEnd), SmartMatchHighlight.plainStyler());
        return ss;
    }

    /** Текст без подсветки — из штатного {@code getDecoratedText()}/{@code getStyledText()}, без его стилей. */
    private static StyledString plainMatchStyledText(Object tableItem)
    {
        try
        {
            Object styled = Global.invoke(tableItem, "getDecoratedText"); //$NON-NLS-1$
            if (styled == null)
                styled = Global.invoke(tableItem, "getStyledText"); //$NON-NLS-1$
            if (styled instanceof StyledString ss)
                return new StyledString(ss.getString());
        }
        catch (Exception ignored) {}
        return null;
    }

    /**
     * Подсвечивает вхождения {@link #cachedSearchedObjectSimpleName} в тексте структурных
     * совпадений ("Найти ссылки на объект" — {@code BmReferenceMatch}/{@code BslReferenceMatch}),
     * у которых, в отличие от текстового поиска, НЕТ готового диапазона от 1С: у {@code calculate()}
     * в {@code BslResourceMatchTreeTableItem} offset/length всегда {@code OptionalInt.empty()}
     * (декомпиляция search-ui). Подсвечиваем ВСЕ непересекающиеся вхождения простого имени —
     * по согласованию с пользователем, раз штатного диапазона нет.
     */
    private static StyledString highlightSearchedObjectOccurrences(String text)
    {
        if (text == null)
            return new StyledString(""); //$NON-NLS-1$
        String name = cachedSearchedObjectSimpleName;
        if (name == null || name.isEmpty())
            return new StyledString(text);
        StyledString ss = new StyledString();
        int pos = 0;
        int idx;
        while ((idx = text.indexOf(name, pos)) >= 0)
        {
            if (idx > pos)
                ss.append(text.substring(pos, idx), SmartMatchHighlight.plainStyler());
            ss.append(text.substring(idx, idx + name.length()), MATCH_TEXT_STYLER);
            pos = idx + name.length();
        }
        if (pos < text.length())
            ss.append(text.substring(pos), SmartMatchHighlight.plainStyler());
        return ss;
    }

    private static void showPathColumn(TableViewer tableViewer)
    {
        TableColumn column = PATH_COLUMN_BY_TABLE_VIEWER.get(tableViewer);
        if (column == null || column.isDisposed())
            installPathColumn(tableViewer);
    }

    private static void hidePathColumn(TableViewer tableViewer)
    {
        TableColumn column = PATH_COLUMN_BY_TABLE_VIEWER.get(tableViewer);
        if (column != null && !column.isDisposed())
            column.dispose();
        PATH_COLUMN_BY_TABLE_VIEWER.remove(tableViewer);
    }

    /**
     * Штатный {@code DeferredContentProvider} сортирует по {@code Comparable} строки
     * ({@code MatchTreeTableItem}: группа свойства, затем «Свойство»). При агрегации
     * нужен порядок «Путь, Свойство».
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyTableSortOrder(TableViewer tableViewer, boolean pathThenProperty)
    {
        Object provider = tableViewer.getContentProvider();
        if (provider == null || !provider.getClass().getName().contains("DeferredContentProvider")) //$NON-NLS-1$
            return;
        DEFERRED_PROVIDER_BY_TABLE_VIEWER.put(tableViewer, provider);
        Comparator order = pathThenProperty
            ? (a, b) -> compareRowsByPathProperty(tableViewer, a, b)
            : Comparator.naturalOrder();
        Global.invoke(provider, "setSortOrder", order); //$NON-NLS-1$
    }

    private static int compareRowsByPathProperty(TableViewer tableViewer, Object a, Object b)
    {
        Map<Object, String> pathByItem = PATH_MAPS_BY_TABLE_VIEWER.get(tableViewer);
        String pathA = pathByItem != null ? pathByItem.get(a) : null;
        String pathB = pathByItem != null ? pathByItem.get(b) : null;
        if (pathA == null)
            pathA = ""; //$NON-NLS-1$
        if (pathB == null)
            pathB = ""; //$NON-NLS-1$
        int cmp = normalizePath(pathA).compareToIgnoreCase(normalizePath(pathB));
        if (cmp != 0)
            return cmp;
        cmp = extractPropertyText(a).compareToIgnoreCase(extractPropertyText(b));
        if (cmp != 0)
            return cmp;
        if (a instanceof Comparable<?> ca && b instanceof Comparable<?> cb)
        {
            try
            {
                return ((Comparable<Object>) ca).compareTo(b);
            }
            catch (ClassCastException ignored)
            {
                return 0;
            }
        }
        return 0;
    }

    /**
     * Повторно пытается выделить те же строки, что были выделены до {@code changeSource(...)} —
     * содержимое таблицы перестраивается асинхронно в фоновом задании модели, поэтому сразу
     * после {@code changeSource} нужных строк в таблице ещё нет — повторяем попытку с задержкой.
     */
    private static void restoreTableSelection(TreeViewer treeViewer, TableViewer tableViewer,
            List<Object> contextNodes, List<TableRowKey> previousKeys, boolean terminal, int attempt, int gen)
    {
        if (gen != searchGeneration)
        {
            // Пока ждали (timerExec-цепочка), стартовал новый поиск — ключи/узлы этого вызова
            // относятся к прежнему поколению результатов. Молча выходим, не трогая уже
            // пересозданные виджеты/модель новой панели (см. Javadoc searchGeneration).
            if (attempt == 0)
                log("restoreTableSelection: skip — устарело (новый поиск), gen=" + gen //$NON-NLS-1$
                    + " current=" + searchGeneration); //$NON-NLS-1$
            return;
        }
        if (previousKeys == null || previousKeys.isEmpty())
        {
            if (attempt == 0)
                log("restoreTableSelection: skip — ключи пусты"); //$NON-NLS-1$
            return;
        }
        Table table = tableViewer.getTable();
        if (table == null || table.isDisposed())
            return;

        if (!isTableReadyForRestore(tableViewer, contextNodes, terminal))
        {
            if (attempt >= 40)
                return;
            table.getDisplay().timerExec(100,
                () -> restoreTableSelection(treeViewer, tableViewer, contextNodes, previousKeys, terminal, attempt + 1, gen));
            return;
        }

        List<Object> matched = findRowsToRestore(treeViewer, tableViewer, contextNodes, previousKeys, terminal);

        if (attempt == 0)
        {
            log("restoreTableSelection: " + (terminal ? "terminal" : "aggregation") //$NON-NLS-1$ //$NON-NLS-2$
                + " keys=" + describeRowKeys(previousKeys) //$NON-NLS-1$
                + " matched=" + matched.size() //$NON-NLS-1$
                + " " + describeTableSelectionState(tableViewer)); //$NON-NLS-1$
        }

        if (!matched.isEmpty())
        {
            tableViewer.setData(RESTORING_SELECTION_KEY, Boolean.TRUE);
            try
            {
                tableViewer.setSelection(new org.eclipse.jface.viewers.StructuredSelection(matched), true);
            }
            finally
            {
                tableViewer.setData(RESTORING_SELECTION_KEY, null);
            }
            if (!tableViewer.getStructuredSelection().isEmpty())
            {
                if (attempt == 0)
                    log("restoreTableSelection: OK matched=" + matched.size()); //$NON-NLS-1$
                return;
            }
        }

        if (attempt >= 20)
        {
            log("restoreTableSelection: FAIL keys=" + describeRowKeys(previousKeys) //$NON-NLS-1$
                + " matched=" + matched.size() //$NON-NLS-1$
                + " " + describeTableSelectionState(tableViewer)); //$NON-NLS-1$
            return;
        }
        table.getDisplay().timerExec(100,
            () -> restoreTableSelection(treeViewer, tableViewer, contextNodes, previousKeys, terminal, attempt + 1, gen));
    }

    private static boolean hasChildren(Object node)
    {
        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        return children instanceof List<?> && !((List<?>) children).isEmpty();
    }

    // -----------------------------------------------------------------------
    // Счётчик результатов на всех узлах дерева поиска
    // -----------------------------------------------------------------------

    private static void installTreeMatchCountLabelProvider(TreeViewer treeViewer)
    {
        Tree tree = treeViewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getData(TREE_COUNT_LABEL_HOOKED_KEY) != null)
            return;

        IBaseLabelProvider rawLp = treeViewer.getLabelProvider();
        IStyledLabelProvider innerStyled = null;
        if (rawLp instanceof DelegatingStyledCellLabelProvider)
            innerStyled = ((DelegatingStyledCellLabelProvider) rawLp).getStyledStringProvider();
        else if (rawLp instanceof IStyledLabelProvider)
            innerStyled = (IStyledLabelProvider) rawLp;

        if (innerStyled instanceof MatchTreeCountLabelWrapper)
        {
            tree.setData(TREE_COUNT_LABEL_HOOKED_KEY, Boolean.TRUE);
            return;
        }

        MatchTreeCountLabelWrapper wrapper = new MatchTreeCountLabelWrapper(innerStyled);
        if (innerStyled != null && rawLp instanceof DelegatingStyledCellLabelProvider)
            injectTreeStyledStringProvider((DelegatingStyledCellLabelProvider) rawLp, wrapper);
        else
            treeViewer.setLabelProvider(new DelegatingStyledCellLabelProvider(wrapper));

        tree.setData(TREE_COUNT_LABEL_HOOKED_KEY, Boolean.TRUE);
        log("installTreeMatchCountLabelProvider: OK"); //$NON-NLS-1$
    }

    private static void injectTreeStyledStringProvider(DelegatingStyledCellLabelProvider provider,
            IStyledLabelProvider smartProvider)
    {
        Class<?> cls = provider.getClass();
        while (cls != null)
        {
            for (java.lang.reflect.Field field : cls.getDeclaredFields())
            {
                if (!IStyledLabelProvider.class.isAssignableFrom(field.getType()))
                    continue;
                try
                {
                    field.setAccessible(true);
                    field.set(provider, smartProvider);
                    return;
                }
                catch (Exception ignored)
                {
                }
            }
            cls = cls.getSuperclass();
        }
        log("injectTreeStyledStringProvider: field not found"); //$NON-NLS-1$
    }

    private static boolean isMatchTreeItem(Object element)
    {
        if (element == null
            || !element.getClass().getName().startsWith("com._1c.g5.v8.dt.internal.search.ui")) //$NON-NLS-1$
            return false;
        // Любой узел дерева поиска, у которого есть дети или свои вхождения — в т.ч. корень проекта
        // и групповые узлы («Общие», …), которым штатно счётчик не дописывается.
        return Global.invoke(element, "getChildren") instanceof List //$NON-NLS-1$
            || Global.invoke(element, "getTableItems") instanceof List; //$NON-NLS-1$
    }

    private static long countMatchItemsRecursively(Object node)
    {
        if (node == null)
            return 0;
        long count = 0;
        Object ownItems = Global.invoke(node, "getTableItems"); //$NON-NLS-1$
        // Заменённые вхождения остаются в списке, но в счётчик не входят (issue #800).
        if (ownItems instanceof List<?> list)
            for (Object item : list)
                if (!ConfigSearchReplace.isReplaced(Global.invoke(item, "getData"))) //$NON-NLS-1$
                    count++;
        Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
        if (children instanceof List<?> childList)
        {
            for (Object child : childList)
                count += countMatchItemsRecursively(child);
        }
        return count;
    }

    private static long parseMatchCountFromLabel(String label)
    {
        if (label == null || label.isEmpty())
            return -1;
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("\\(\\s*(\\d+)\\s+соответ") //$NON-NLS-1$
            .matcher(label);
        if (!m.find())
            return -1;
        try
        {
            return Long.parseLong(m.group(1));
        }
        catch (NumberFormatException e)
        {
            return -1;
        }
    }

    private static String extractBaseTreeText(Object node)
    {
        Object text = Global.getField(node, "text"); //$NON-NLS-1$
        if (text instanceof String s && !s.isEmpty())
            return s;
        return normalizePath(extractLabel(node));
    }

    private static StyledString styledTextWithTotalCount(Object node, long totalCount)
    {
        try
        {
            Object styled = Global.invoke(node, "getStyledText", totalCount); //$NON-NLS-1$
            if (styled instanceof StyledString)
                return (StyledString) styled;
        }
        catch (Exception ignored)
        {
        }
        StyledString result = new StyledString(extractBaseTreeText(node));
        if (totalCount > 0)
        {
            result.append(
                MessageFormat.format(MATCH_COUNT_SUFFIX_PATTERN, Long.valueOf(totalCount)),
                StyledString.COUNTER_STYLER);
        }
        return result;
    }

    private static final class MatchTreeCountLabelWrapper extends LabelProvider implements IStyledLabelProvider
    {
        private final IStyledLabelProvider delegate;

        MatchTreeCountLabelWrapper(IStyledLabelProvider delegate)
        {
            this.delegate = delegate;
        }

        @Override
        public StyledString getStyledText(Object element)
        {
            if (!isMatchTreeItem(element))
                return delegate != null ? delegate.getStyledText(element) : new StyledString(""); //$NON-NLS-1$

            long totalCount = countMatchItemsRecursively(element);
            if (totalCount <= 0)
            {
                StyledString plain = delegate != null ? delegate.getStyledText(element) : null;
                return plain != null ? plain : new StyledString(extractBaseTreeText(element));
            }

            if (delegate != null)
            {
                StyledString delegateStyled = delegate.getStyledText(element);
                if (delegateStyled != null)
                {
                    long shownCount = parseMatchCountFromLabel(delegateStyled.getString());
                    if (shownCount == totalCount)
                        return delegateStyled;
                }
            }

            StyledString fixed = styledTextWithTotalCount(element, totalCount);
            return fixed;
        }

        @Override
        public org.eclipse.swt.graphics.Image getImage(Object element)
        {
            return delegate != null ? delegate.getImage(element) : null;
        }

        @Override
        public void dispose()
        {
            if (delegate != null)
                delegate.dispose();
            super.dispose();
        }
    }

    private static String describeRowKeys(List<TableRowKey> keys)
    {
        if (keys == null || keys.isEmpty())
            return "[]"; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder("["); //$NON-NLS-1$
        int limit = Math.min(keys.size(), 3);
        for (int i = 0; i < limit; i++)
        {
            if (i > 0)
                sb.append(", "); //$NON-NLS-1$
            sb.append(keys.get(i));
        }
        if (keys.size() > limit)
            sb.append(", ...+").append(keys.size() - limit); //$NON-NLS-1$
        sb.append("] size=").append(keys.size()); //$NON-NLS-1$
        return sb.toString();
    }

    private static String describeTableSelectionState(TableViewer tableViewer)
    {
        Table table = tableViewer.getTable();
        int itemCount = table == null || table.isDisposed() ? -1 : table.getItemCount();
        int swtSelCount = table == null || table.isDisposed() ? -1 : table.getSelectionCount();
        int viewerSelCount = tableViewer.getStructuredSelection().size();
        return "{tableItems=" + itemCount + " viewerSel=" + viewerSelCount + " swtSel=" + swtSelCount + "}"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    }

    // -----------------------------------------------------------------------
    // Логирование
    // -----------------------------------------------------------------------

    private static void log(String message)
    {
        Global.log("ConfigSearchResults", message); //$NON-NLS-1$
    }

    private static IDialogSettings dialogSettings()
    {
        IDialogSettings top = Activator.getDefault().getDialogSettings();
        IDialogSettings section = top.getSection(SETTINGS_SECTION);
        if (section == null)
            section = top.addNewSection(SETTINGS_SECTION);
        // Старый раздел оставляем текстовому поиску, чтобы сохранить прежние настройки.
        if (activeResultColumnType != null && !activeResultColumnType.endsWith(".TextSearchInput")) //$NON-NLS-1$
        {
            IDialogSettings typed = section.getSection(activeResultColumnType);
            if (typed == null)
                typed = section.addNewSection(activeResultColumnType);
            return typed;
        }
        return section;
    }

    public ConfigSearchResultsHook() {}

    /**
     * Активация конкретного поля в панели «Свойства» после открытия вхождения, найденного в
     * реквизите/измерении/ресурсе МД-объекта (см. {@link #isInsideMdObjectMember}). Такие дочерние
     * объекты не имеют собственного редактора — их свойства правятся ТОЛЬКО в панели «Свойства»,
     * поэтому после {@code handleOpen} (открыл редактор владельца и выделил сам реквизит) остаётся
     * поставить курсор в то поле, на которое указывает колонка «Свойство» результата поиска:
     * для «Ресурсы.ВажностьПроблемы.Тип.Типы» — в поле «Тип».
     *
     * <p>Панель — AEF2-сцена ({@code com._1c.g5.properties.ui.PropertySheetPage}: {@code getScene()},
     * {@code getPaletteModel()}), её бандлы в {@code Require-Bundle} плагина не заявлены, поэтому
     * весь доступ — рефлексией через {@link Global#invoke}/{@link Global#getField}, как и в
     * {@code PropertySheetControlInterop}.
     *
     * <p>Фокус ставится штатным механизмом AEF, а не «руками» по SWT-контролу:
     * {@code StandardComponent.setFocus()} (public, без аргументов) кладёт в очередь сцены
     * {@code FocusEvent(первый viewModel)}, который {@code com._1c.g5.aef2.views.View} и отрабатывает
     * (подтверждено {@code javap -c} по {@code com._1c.g5.aef2.standard_16.1.100}). Это одинаково
     * работает и для LWT-, и для SWT-рендерера панели — в отличие от {@code Control.setFocus()},
     * который для LWT-полей бесполезен (они рисуются на общем canvas и не являются SWT-контролами).
     *
     * <p>Поле ищется по EMF-признаку, а не по подписи («Тип») — подписи не уникальны. Источник
     * связи «компонент → признак» — карта {@code componentToDefinitionMap} построителя палитры
     * (см. {@link #findFieldComponent}).
     */
    /**
     * Активация поля панели «Свойства». Package-visible: второй потребитель —
     * {@link ProblemViewOpenTargetHook} (ошибки битых ссылок на картинки).
     * При появлении третьего потребителя — вынести в {@code PropertyFieldFocus.java}.
     */
    static final class PropertyFieldFocus
    {
        /** Панель наполняется асинхронно (MdPropertySheetPage ведёт свой прогресс) — ждём до ~6с. */
        private static final int MAX_ATTEMPTS = 40;
        private static final int RETRY_DELAY_MS = 150;
        /**
         * Сколько последних попыток отдаются штатному AEF-пути, если наш оверлей поля «Тип» так и
         * не присоединился (см. {@link #tryFocus}). До этого — только оверлей: он присоединяется
         * асинхронно и в норме успевает.
         */
        private static final int OVERLAY_FALLBACK_ATTEMPTS = 8;

        /**
         * Моменты проверки, что ввод остался в активированном поле, мс от активации. Панель
         * «Свойства» доводит свою загрузку асинхронно и уводит ввод обратно уже ПОСЛЕ того, как
         * поле найдено и активировано (в логе это выглядит как успешная активация без результата
         * на экране) — проверок ограниченное число, и каждая возвращает фокус, только если он
         * действительно сбит.
         */
        private static final int[] FOCUS_RECHECK_DELAYS = { 200, 500, 1000, 1800 };

        /**
         * Метка текущего цикла ожидания. Каждое новое открытие вхождения обесценивает предыдущий
         * цикл: без этого циклы от нескольких открытий подряд работают ПАРАЛЛЕЛЬНО (в логе видно по
         * перемешанным номерам попыток) и дерутся за фокус — старый цикл продолжает ставить фокус
         * уже после того, как панель переключилась на другой объект.
         */
        private static volatile Object activeToken;

        /** Диапазон вхождения {offset, length} для следующего {@link #schedule}, см. {@link #setPendingMatchRange}. */
        private static volatile int[] pendingMatchRange;
        /** Диапазон вхождения текущего цикла ожидания. */
        private static volatile int[] matchRange;

        private PropertyFieldFocus() {}

        /** Обесценить текущий цикл ожидания (открытие сорвалось / заменено). */
        static void cancel()
        {
            activeToken = new Object();
            PropertySheetActivePropertyHook.Activation.cancel();
        }

        /**
         * Свойство, которое активируется не обычным полем панели: диалог «Редактирование типа
         * данных» либо наш оверлей поля «Тип». Для них остаётся прежний цикл {@link #retry};
         * обычные поля активирует единая точка — {@link PropertySheetActivePropertyHook.Activation}.
         */
        private static boolean needsOwnActivation(List<EStructuralFeature> chain, List<String> typeDialogTargets)
        {
            return typeDialogTargets != null
                || TypeComboOverlayHook.coversProperty(featureLabelForFocus(chain.get(0)));
        }

        /**
         * Запуск ожидания и активации поля.
         *
         * @param leaf найденный объект (может быть как сам реквизит, так и вложенный в него объект)
         * @param matchFeature признак вхождения; для вложенного пути вроде
         *        «ПутьКДанным.Сегменты» поле панели — первый уровень цепочки, не последний сегмент
         */
        static void schedule(IWorkbenchPage workbenchPage, EObject leaf, EStructuralFeature matchFeature)
        {
            schedule(workbenchPage, leaf, matchFeature, null);
        }

        /**
         * @param typeDialogTargets не {@code null} — вместо активации поля открыть диалог
         *        «Редактирование типа данных» и выделить в нём эти типы (составной тип, см.
         *        {@link ConfigSearchResultsHook#compositeTypeDialogTargets})
         */
        static void schedule(IWorkbenchPage workbenchPage, EObject leaf, EStructuralFeature matchFeature,
                List<String> typeDialogTargets)
        {
            if (workbenchPage == null || leaf == null)
            {
                return;
            }
            EObject member = nearestMember(leaf);
            List<EStructuralFeature> chain = featureChainTopDown(leaf, matchFeature);
            if (member == null || chain.isEmpty())
            {
                return;
            }
            Object token = new Object();
            activeToken = token;
            matchRange = pendingMatchRange;
            if (needsOwnActivation(chain, typeDialogTargets))
            {
                PropertySheetActivePropertyHook.Activation.cancel();
                retry(workbenchPage, member, chain, typeDialogTargets, 0, token);
                return;
            }
            PropertySheetActivePropertyHook.Activation.request(workbenchPage,
                (page, scene) -> paletteShowsObject(page, member) ? findFieldComponent(scene, chain) : null,
                pendingMatchRange);
        }

        /**
         * Диапазон найденного вхождения внутри текста поля — следующий {@link #schedule} выделит
         * его в поле вместо выделения поля целиком. Ставится перед открытием вхождения и
         * снимается вызывающим ({@code clearMatchRange}) после него: переходы из других мест
         * (проблемы, дерево формы) диапазона не имеют.
         */
        static void setPendingMatchRange(int offset, int length)
        {
            pendingMatchRange = offset >= 0 && length > 0 ? new int[] { offset, length } : null;
        }

        static void clearPendingMatchRange()
        {
            pendingMatchRange = null;
        }

        /**
         * Прямой фокус: объект палитры и признак уже известны (маркер проверки и т.п.),
         * без вычисления {@link #nearestMember}/{@link #featureChainTopDown}.
         */
        static void scheduleExact(IWorkbenchPage workbenchPage, EObject member, EStructuralFeature feature)
        {
            if (workbenchPage == null || member == null || feature == null)
            {
                return;
            }
            Object token = new Object();
            activeToken = token;
            matchRange = null;
            List<EStructuralFeature> chain = List.of(feature);
            if (needsOwnActivation(chain, null))
            {
                PropertySheetActivePropertyHook.Activation.cancel();
                retry(workbenchPage, member, chain, null, 0, token);
                return;
            }
            PropertySheetActivePropertyHook.Activation.request(workbenchPage,
                (page, scene) -> paletteShowsObject(page, member) ? findFieldComponent(scene, chain) : null, null);
        }

        /**
         * Фокус в поле объекта, экземпляр которого заранее неизвестен: панель показывает не объект
         * модели, а собственный объект свойств редактора (у табличного документа —
         * {@code CellsProperties} выделенных ячеек). Объект панели узнаётся по имени класса модели.
         *
         * @param shownClassName имя {@code EClass} объекта, который должна показать панель
         * @param featureName имя его свойства, поле которого нужно активировать
         * @param range диапазон {offset, length} для выделения в поле; {@code null} — не выделять
         */
        static void scheduleShown(IWorkbenchPage workbenchPage, String shownClassName, String featureName,
            int[] range)
        {
            if (workbenchPage == null)
                return;
            // Прежний цикл ожидания (диалог типа, оверлей) обесценивается: поле активирует единая точка.
            activeToken = new Object();
            PropertySheetActivePropertyHook.Activation.request(workbenchPage,
                (page, scene) -> locateShown(page, scene, shownClassName, featureName), range);
        }

        /** Поле свойства объекта панели, найденного по имени класса модели; {@code null} — ещё не показан. */
        private static Object locateShown(Object page, Object scene, String shownClassName, String featureName)
        {
            Object paletteModel = Global.invoke(page, "getPaletteModel"); //$NON-NLS-1$
            Object objects = paletteModel != null ? Global.invoke(paletteModel, "getObjects") : null; //$NON-NLS-1$
            EStructuralFeature feature = null;
            if (objects instanceof Iterable)
                for (Object shown : (Iterable<?>)objects)
                    if (shown instanceof EObject object && shownClassName.equals(object.eClass().getName()))
                        feature = object.eClass().getEStructuralFeature(featureName);
            if (feature == null)
                return null;
            Object byFeature = findFieldComponent(scene, List.of(feature));
            if (byFeature != null)
                return byFeature;
            // Поле без пути свойства: описатель задаёт его элементом с подписью свойства
            // (CellsPropertiesDescriptor: element(featureToLabel(text), MultilanguageComponent)).
            // Таких элементов два — простой и форматированный текст; показан один из них.
            List<Object> candidates = new ArrayList<>();
            findLabeledComponents(Global.invoke(scene, "getComponent"), //$NON-NLS-1$
                Functions.featureToLabel().apply(feature), 0, candidates);
            for (Object candidate : candidates)
                if (!AefFieldFocus.editorNativeControls(scene, candidate).isEmpty())
                    return candidate;
            return null;
        }

        /**
         * Компоненты-редакторы, определение которых — элемент со строковым идентификатором или
         * подписью {@code label} ({@code IStringIdFieldDefinition} / {@code ILabeledDefinition}).
         */
        private static void findLabeledComponents(Object component, String label, int depth, List<Object> out)
        {
            if (component == null || label == null || depth > 32)
                return;
            Object map = Global.getField(component, "componentToDefinitionMap"); //$NON-NLS-1$
            if (map instanceof Map)
                for (Map.Entry<?, ?> entry : ((Map<?, ?>)map).entrySet())
                {
                    Object candidate = entry.getKey();
                    Object definition = entry.getValue();
                    if (candidate == null || definition == null
                        || candidate.getClass().getName().contains("LabelComponent")) //$NON-NLS-1$
                        continue;
                    if (label.equals(Global.invoke(definition, "getStringId")) //$NON-NLS-1$
                        || label.equals(Global.invoke(definition, "getLabel"))) //$NON-NLS-1$
                        out.add(candidate);
                }
            for (Object child : childComponents(component))
                findLabeledComponents(child, label, depth + 1, out);
        }

        /**
         * Объект, чьи свойства покажет панель: реквизит МД ({@code BasicFeature}), элемент формы
         * ({@link FormItem} — группа/кнопка/поле/декорация), команда/реквизит/параметр формы.
         * {@code FormItem} нужен для картинок на {@code PopupGroupExtInfo}: палитра показывает
         * группу, а не ExtInfo. {@link AbstractFormAttribute} — не только реквизит верхнего
         * уровня, но и вложенная колонка: её строка в дереве реквизитов тоже показывает свойства
         * (без неё цикл ожидания искал цепочку признаков {@code additionalColumns.columns} и не
         * находил поле панели).
         */
        private static boolean isPanelMember(EObject obj)
        {
            return obj instanceof BasicFeature || obj instanceof FormItem || obj instanceof AbstractFormAttribute
                || obj instanceof FormCommand || obj instanceof FormParameter || isNestedMdObject(obj);
        }

        private static EObject nearestMember(EObject leaf)
        {
            for (EObject cur = leaf; cur != null; cur = cur.eContainer())
                if (isPanelOwner(cur))
                    return cur;
            return null;
        }

        /**
         * Объект, свойства которого показывает панель. Кроме реквизитов и элементов формы это и
         * САМА форма — причём в двух видах: модель формы ({@code form.model.Form}, открытый
         * редактор формы) и форма метаданных ({@code BasicForm} — {@code CommonForm},
         * {@code DataProcessorForm} и т.п., как её отдаёт поиск). Её «Имя» и «Синоним» правятся
         * в той же панели, но {@link #isPanelMember} про них не знает — он отвечает на другой
         * вопрос, «открывать ли редактор владельца», — и такие переходы оставались без
         * активации поля (в логе: «объект панели=null, цепочка=forms.synonym.value»).
         */
        private static boolean isPanelOwner(EObject obj)
        {
            return isPanelMember(obj) || obj instanceof Form || obj instanceof BasicForm;
        }

        /** Есть объект, свойства которого показывает панель, — значит поле имеет смысл ждать. */
        static boolean hasPanelOwner(EObject obj)
        {
            return nearestMember(obj) != null;
        }

        /**
         * Признаки от объекта панели к вхождению, сверху вниз. Панель «Свойства» показывает
         * только первый уровень: для «Элементы.ИсторияСтатусовТаблица.ДанныеКартинкиСтроки.Сегменты»
         * цепочка {@code [rowPictureDataPath, segments]}, поле панели — {@code ДанныеКартинкиСтроки}.
         * Для «Ресурсы.ВажностьПроблемы.Тип.Типы» — {@code [type, types]}, поле — «Тип».
         * Если вхождение прямо в объекте панели (Имя/Комментарий) — один признак вхождения.
         */
        private static List<EStructuralFeature> featureChainTopDown(EObject leaf,
                EStructuralFeature matchFeature)
        {
            List<EStructuralFeature> nested = new ArrayList<>();
            for (EObject cur = leaf; cur != null && !isPanelOwner(cur); cur = cur.eContainer())
            {
                EStructuralFeature containing = cur.eContainingFeature();
                if (containing != null)
                    nested.add(containing);
            }
            Collections.reverse(nested);
            List<EStructuralFeature> chain = new ArrayList<>(nested);
            if (matchFeature != null && (chain.isEmpty() || chain.get(chain.size() - 1) != matchFeature))
                chain.add(matchFeature);
            return chain;
        }

        private static String describeFeatureChain(List<EStructuralFeature> chain)
        {
            if (chain == null || chain.isEmpty())
                return "empty"; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            for (EStructuralFeature feature : chain)
            {
                if (sb.length() > 0)
                    sb.append('.');
                sb.append(featureName(feature));
            }
            return sb.toString();
        }

        private static void retry(IWorkbenchPage workbenchPage, EObject member,
                List<EStructuralFeature> chain, List<String> typeDialogTargets, int attempt, Object token)
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(RETRY_DELAY_MS, () -> {
                if (token != activeToken)
                {
                    return;
                }
                try
                {
                    if (tryFocus(workbenchPage, member, chain, typeDialogTargets, attempt, token))
                    {
                        // Панель дозаполняется и после успешной активации, отбирая ввод в поле
                        // «Имя» — поэтому активация ещё некоторое время повторяется. Для
                        // составного типа удержания нет: повтор открыл бы диалог заново.
                        if (typeDialogTargets == null)
                        {
                            AefFieldFocus.holdActivation(() -> token == activeToken
                                && tryFocus(workbenchPage, member, chain, null, attempt, token));
                        }
                        return;
                    }
                }
                catch (Throwable t)
                {
                    Global.logError("ConfigSearchResults", "PropertyFieldFocus.tryFocus", t); //$NON-NLS-1$ //$NON-NLS-2$
                }
                if (attempt + 1 < MAX_ATTEMPTS)
                    retry(workbenchPage, member, chain, typeDialogTargets, attempt + 1, token);
            });
        }

        private static boolean tryFocus(IWorkbenchPage workbenchPage, EObject member,
                List<EStructuralFeature> chain, List<String> typeDialogTargets, int attempt, Object token)
        {
            IViewPart view = findPropertySheetView(workbenchPage);
            Object page = view != null ? PropertyNameIdentifierHook.resolvePropertySheetPage(view) : null;
            if (page == null)
            {
                return false;
            }
            // Панель ещё может показывать ПРЕДЫДУЩИЙ объект — тогда нужное поле найдётся, но не то.
            if (!paletteShowsObject(page, member))
            {
                return false;
            }

            Object scene = Global.invoke(page, "getScene"); //$NON-NLS-1$
            if (scene == null)
            {
                return false;
            }

            // Составной тип: активировать нечего (поле показывает только «Составной тип») — сразу
            // открываем диалог «Редактирование типа данных» с найденным объектом.
            if (typeDialogTargets != null)
                return openTypeDialog(view, scene, chain, typeDialogTargets, attempt, token);

            // Поле «Тип» в панели «Свойства» перекрыто нашим же SWT-оверлеем (TypeComboOverlayHook):
            // видимый ввод — его Text, а штатный LightCombo под ним только визуально закрыт.
            // Для таких свойств штатный AEF-путь НЕ годится и не является запасным на РАННИХ
            // попытках: он поставил бы фокус в невидимый контрол под оверлеем — причём успешно и на
            // первой же попытке, прекратив ожидание раньше, чем оверлей вообще успеет
            // присоединиться. Но и «либо оверлей, либо ничего» тоже неверно: если оверлей так и не
            // появился (диагностика TypeComboOverlayHook знает случаи, когда присоединение
            // откладывается или срывается), лучше активировать штатный контрол, чем не активировать
            // ничего — поэтому на последних попытках управление уходит в штатный путь ниже.
            String label = chain.isEmpty() ? null : featureLabelForFocus(chain.get(0));
            if (TypeComboOverlayHook.coversProperty(label))
            {
                boolean overlayFocused = TypeComboOverlayHook.focusPropertyOverlay(view, label);
                if (overlayFocused)
                {
                    scheduleOverlayFocusRecheck(view, label, 0, token);
                    return true;
                }
                if (attempt < MAX_ATTEMPTS - OVERLAY_FALLBACK_ATTEMPTS)
                    return false;
            }

            Object fieldComponent = findFieldComponent(scene, chain);
            if (fieldComponent == null)
            {
                return false;
            }
            boolean focused = focusFieldComponent(scene, fieldComponent);
            if (focused)
                selectMatchInField(scene, fieldComponent, token);
            return focused;
        }

        /**
         * Выделяет в активированном поле найденный фрагмент. Панель дообновляет поле после
         * получения фокуса и может сбросить выделение, поэтому оно выставляется сразу и ещё раз
         * с небольшой задержкой (пока цикл ожидания не сменился другим переходом).
         */
        private static void selectMatchInField(Object scene, Object fieldComponent, Object token)
        {
            int[] range = matchRange;
            if (range == null)
                return;
            AefFieldFocus.selectRangeInFocusedField(scene, fieldComponent, range[0], range[1]);
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(150, () -> {
                if (token == activeToken)
                    AefFieldFocus.selectRangeInFocusedField(scene, fieldComponent, range[0], range[1]);
            });
        }

        /**
         * Открывает диалог «Редактирование типа данных» поля «Тип» панели «Свойства» и выделяет в
         * нём строку найденного объекта (общий механизм {@link TypeDescriptionDialogFlow}).
         *
         * @return {@code true}, если диалог запрошен (ожидание закончено); {@code false} — поле
         *         типа ещё не отрисовано, нужна следующая попытка
         */
        private static boolean openTypeDialog(IViewPart view, Object scene,
                List<EStructuralFeature> chain, List<String> targets, int attempt, Object token)
        {
            Object fieldComponent = findFieldComponent(scene, chain);
            Object typeComponent = fieldComponent != null
                ? TypeDescriptionDialogFlow.findComponentWithSelectButton(fieldComponent) : null;
            if (typeComponent == null)
            {
                // Компонент поля панели ищется по EMF-признаку (findFieldComponent), и это основной
                // путь. Запасной — единственное поле типа во всей сцене: у реквизита/измерения/
                // ресурса оно одно, а сам признак связи «компонент → определение» может ещё не быть
                // заполнен в момент попытки.
                typeComponent = TypeDescriptionDialogFlow
                    .findComponentWithSelectButton(Global.invoke(scene, "getComponent")); //$NON-NLS-1$
            }
            if (typeComponent == null)
            {
                return false;
            }
            // После закрытия диалога ввод остаётся там, где его оставил диалог — возвращаем его в
            // поле «Тип» панели, как «Открыть связь» возвращает его в поле «Источник».
            Object field = typeComponent;
            String label = chain.isEmpty() ? null : featureLabelForFocus(chain.get(0));
            return TypeDescriptionDialogFlow.open(typeComponent, targets,
                () -> focusPanelTypeField(view, scene, field, label, token));
        }

        /**
         * Активация поля «Тип» панели «Свойства»: сначала наш оверлей (если он накрывает поле —
         * видимый ввод именно его), иначе штатный контрол компонента.
         */
        private static void focusPanelTypeField(IViewPart view, Object scene, Object component,
                String label, Object token)
        {
            boolean focused = TypeComboOverlayHook.coversProperty(label)
                && TypeComboOverlayHook.focusPropertyOverlay(view, label);
            if (focused)
            {
                scheduleOverlayFocusRecheck(view, label, 0, token);
            }
            else
            {
                focused = AefFieldFocus.focusComponent(scene, component);
            }
        }

        /**
         * Проверки, что ввод остался в поле-оверлее «Тип» (см. {@link #FOCUS_RECHECK_DELAYS}).
         * Если пользователь тем временем ушёл в другое окно (или открылся диалог), ввод не
         * отбирается — проверка просто прекращается.
         */
        private static void scheduleOverlayFocusRecheck(IViewPart view, String label, int attempt,
                Object token)
        {
            if (attempt >= FOCUS_RECHECK_DELAYS.length)
                return;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(FOCUS_RECHECK_DELAYS[attempt], () -> {
                if (token != activeToken || view.getSite() == null)
                    return;
                Shell viewShell = view.getSite().getShell();
                Shell activeShell = display.getActiveShell();
                if (viewShell == null || viewShell.isDisposed() || activeShell != viewShell)
                    return;
                if (!TypeComboOverlayHook.isPropertyOverlayFocused(view, label))
                {
                    boolean refocused = TypeComboOverlayHook.focusPropertyOverlay(view, label);
                }
                scheduleOverlayFocusRecheck(view, label, attempt + 1, token);
            });
        }

        private static String describePaletteObjects(Object page)
        {
            Object paletteModel = Global.invoke(page, "getPaletteModel"); //$NON-NLS-1$
            Object objects = paletteModel != null ? Global.invoke(paletteModel, "getObjects") : null; //$NON-NLS-1$
            if (!(objects instanceof Iterable<?> iterable))
                return "none"; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (Object obj : iterable)
            {
                if (n > 0)
                    sb.append(',');
                sb.append(obj instanceof EObject eObj ? describeEObject(eObj) : String.valueOf(obj));
                if (++n >= 3)
                {
                    sb.append(",…"); //$NON-NLS-1$
                    break;
                }
            }
            return n == 0 ? "empty" : sb.toString(); //$NON-NLS-1$
        }

        /**
         * View панели «Свойства». Первая версия искала только по {@code Global.PROPERTIES_SHEET_ID}
         * ({@code org.eclipse.ui.views.properties.PropertySheet}), тогда как панель показывается по
         * ДРУГОМУ id — {@code IPageLayout.ID_PROP_SHEET} ({@code org.eclipse.ui.views.PropertySheet}),
         * и всегда получала {@code null} (лог {@code propfocus}: {@code page=<null>}). Проверка
         * самого признака «это панель свойств» — общая с остальными хуками панели
         * ({@code PropertyNameIdentifierHook.isPropertySheetView}), чтобы id не расходились.
         */
        static IViewPart findPropertySheetView(IWorkbenchPage workbenchPage)
        {
            for (IViewReference ref : workbenchPage.getViewReferences())
            {
                IViewPart view = ref.getView(false);
                if (PropertyNameIdentifierHook.isPropertySheetView(view))
                    return view;
            }
            return null;
        }

        /**
         * Панель уже переключилась на нужный объект. {@code PropertyPaletteModel.getObjects()} —
         * показываемые объекты; сравнение — {@link ConfigSearchResultsHook#sameBmObject} (BM-объект
         * из результатов поиска и из редактора — разные Java-инстансы с одним {@code bmGetId()}).
         */
        static boolean paletteShowsObject(Object page, EObject member)
        {
            Object paletteModel = Global.invoke(page, "getPaletteModel"); //$NON-NLS-1$
            Object objects = paletteModel != null ? Global.invoke(paletteModel, "getObjects") : null; //$NON-NLS-1$
            if (!(objects instanceof Iterable))
                return false;
            for (Object obj : (Iterable<?>)objects)
                if (obj instanceof EObject eObj && sameShownObject(eObj, member))
                    return true;
            return false;
        }

        /**
         * {@link ConfigSearchResultsHook#sameBmObject} сравнивает по {@code bmGetId()} и работает
         * только для {@code IBmObject} (МД-объекты и их реквизиты), иначе скатывается к сравнению
         * ссылок. Элемент формы — вложенный EObject внутри BM-ресурса формы, и объект из результатов
         * поиска с объектом, выделенным в редакторе, — разные инстансы: {@code ==} не сработает.
         * Поэтому запасной вариант — сравнение EMF-URI (ресурс + фрагмент), одинакового у обоих.
         */
        private static boolean sameShownObject(EObject a, EObject b)
        {
            if (sameBmObject(a, b))
                return true;
            try
            {
                URI uriA = EcoreUtil.getURI(a);
                return uriA != null && uriA.equals(EcoreUtil.getURI(b));
            }
            catch (Exception e)
            {
                return false;
            }
        }

        /**
         * Компонент-редактор поля по EMF-признаку. Связь «компонент → определение поля» хранит НЕ
         * сам компонент, а построивший его {@code DefinitionDrivenComponent} — в приватном поле
         * {@code componentToDefinitionMap} ({@code Map<IComponent, IDefinition>}); у самого
         * {@code FieldComponent} методов {@code getFieldDefinition()}/{@code getDefinition()} нет
         * вовсе. Обход ищет узлы с этой картой (палитра — дерево {@code SectionDefinitionComponent},
         * по одному на секцию свойств) и сверяет {@code IFieldDefinition.getFeaturePaths()} с
         * цепочкой поиска СВЕРХУ ВНИЗ: путь определения должен быть префиксом цепочки.
         * Для «ДанныеКартинкиСтроки.Сегменты» поле панели — {@code rowPictureDataPath}, а не
         * вложенные {@code segments}.
         *
         * <p>Каждое поле панели присутствует в карте ДВУМЯ записями с одним и тем же определением —
         * редактор ({@code DtTextComponent}, {@code MultilanguageComponent},
         * {@code TypeDescriptionComponent}, …) и {@code LabelComponent} (подпись, фокуса не имеет и
         * поэтому исключается).
         */
        private static Object findFieldComponent(Object scene, List<EStructuralFeature> chain)
        {
            List<String> names = new ArrayList<>(chain.size());
            for (EStructuralFeature feature : chain)
                if (feature != null && feature.getName() != null)
                    names.add(feature.getName());
            if (names.isEmpty())
                return null;
            int[] bestLen = { 0 };
            Object[] best = { null };
            findInTree(Global.invoke(scene, "getComponent"), names, 0, best, bestLen); //$NON-NLS-1$
            return best[0];
        }

        private static void findInTree(Object component, List<String> chain, int depth,
                Object[] best, int[] bestLen)
        {
            if (component == null || depth > 32)
                return;
            Object map = Global.getField(component, "componentToDefinitionMap"); //$NON-NLS-1$
            if (map instanceof Map)
            {
                for (Map.Entry<?, ?> entry : ((Map<?, ?>)map).entrySet())
                {
                    Object candidate = entry.getKey();
                    if (candidate == null
                        || candidate.getClass().getName().contains("LabelComponent")) //$NON-NLS-1$
                        continue;
                    int len = definitionPrefixLen(entry.getValue(), chain);
                    if (len > bestLen[0])
                    {
                        bestLen[0] = len;
                        best[0] = candidate;
                    }
                }
            }
            for (Object child : childComponents(component))
                findInTree(child, chain, depth + 1, best, bestLen);
        }

        /**
         * Насколько путь определения совпадает с цепочкой поиска сверху вниз.
         * Полный путь определения должен быть префиксом цепочки: {@code [rowPictureDataPath]}
         * подходит к {@code [rowPictureDataPath, segments]}, а последний сегмент {@code segments}
         * сам по себе поле панели не ищет.
         */
        private static int definitionPrefixLen(Object definition, List<String> chain)
        {
            int best = 0;
            for (List<String> path : featurePathsOfDefinition(definition))
            {
                if (path.isEmpty() || path.size() > chain.size())
                    continue;
                int n = 0;
                while (n < path.size() && path.get(n).equals(chain.get(n)))
                    n++;
                if (n == path.size() && n > best)
                    best = n;
            }
            // scheduleExact с одним признаком: определение поля может быть вложенным
            // (например [extInfo, picture]), а цепочка — только [picture].
            if (best == 0 && chain.size() == 1)
            {
                String name = chain.get(0);
                for (List<String> path : featurePathsOfDefinition(definition))
                    if (path.contains(name))
                        return 1;
            }
            return best;
        }

        /**
         * Дочерние компоненты: обычные {@code getComponents()} плюс {@code getDefinitionComponent()} —
         * {@code PropertyPaletteComponent} держит построитель палитры в отдельном поле, и в
         * {@code getComponents()} он не обязан попадать.
         */
        private static List<Object> childComponents(Object component)
        {
            return AefFieldFocus.childComponents(component);
        }

        /**
         * Пути EMF-признаков определения поля ({@code IFieldDefinition.getFeaturePaths()} →
         * {@code FeaturePath[]}) — каждый путь как список имён признаков, СВЕРХУ ВНИЗ
         * (первый сегмент — свойство объекта панели).
         */
        private static List<List<String>> featurePathsOfDefinition(Object definition)
        {
            List<List<String>> out = new ArrayList<>();
            Object paths = definition != null ? Global.invoke(definition, "getFeaturePaths") : null; //$NON-NLS-1$
            if (paths instanceof Object[] arr)
                for (Object path : arr)
                    addFeaturePath(path, out);
            else if (paths instanceof Iterable)
                for (Object path : (Iterable<?>)paths)
                    addFeaturePath(path, out);
            return out;
        }

        private static void addFeaturePath(Object featurePath, List<List<String>> out)
        {
            Object features = featurePath != null ? Global.invoke(featurePath, "getFeaturePath") : null; //$NON-NLS-1$
            if (!(features instanceof EStructuralFeature[] arr))
                return;
            List<String> names = new ArrayList<>(arr.length);
            for (EStructuralFeature f : arr)
                if (f != null)
                    names.add(f.getName());
            if (!names.isEmpty())
                out.add(names);
        }

        /**
         * Фокус ставится ПРЯМО на нативный контрол представления, а не через
         * {@code StandardComponent.setFocus()}. Причина (декомпиляция, подтверждена логом
         * {@code propfocus}: {@code setFocus done, but focus NOT confirmed for DataPathComponent}):
         * {@code setFocus()} шлёт {@code FocusEvent(Iterables.getFirst(getViewModels()))}, а
         * {@code LwtView.handleFocusEvent} реагирует, только если viewModel события совпал с
         * viewModel САМОГО представления. У составного поля (текст + кнопки «...»/«x», как у
         * «Путь к данным») первый viewModel — контейнерный, его представление фокус не принимает,
         * и событие уходит в никуда.
         *
         * <p>Поэтому перебираются нативные контролы всех представлений компонента и его потомков
         * (подписи пропускаются) до первого, у которого фокус ПОДТВЕРДИЛСЯ: у LWT это
         * {@code ILightControl.setFocus(FocusSource)}/{@code isFocused()} (LWT-поля рисуются на
         * общем canvas и SWT-фокуса не имеют), у SWT-рендерера — обычные
         * {@code Control.setFocus()}/{@code isFocusControl()}.
         */
        private static boolean focusFieldComponent(Object scene, Object fieldComponent)
        {
            return AefFieldFocus.focusComponent(scene, fieldComponent);
        }

    }
}
