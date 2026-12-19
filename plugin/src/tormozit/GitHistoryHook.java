package tormozit;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.ListenerList;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.egit.core.RepositoryCache;
import org.eclipse.egit.core.RepositoryUtil;
import org.eclipse.egit.core.project.RepositoryMapping;
import org.eclipse.jgit.diff.DiffAlgorithm;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.diff.RawText;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.lib.AbbreviatedObjectId;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.revwalk.filter.AndRevFilter;
import org.eclipse.jgit.revwalk.filter.RevFilter;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuCreator;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledCellLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ViewerColumn;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchCommandConstants;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.part.IPageSite;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

/**
 * Колонки «Файл»/«Тип»/«Путь»/«Статус» и многословный фильтр ({@link SmartMatcher}, AND по словам)
 * в таблице файлов коммита панели «История Git»
 * ({@code org.eclipse.egit.ui.internal.history.GitHistoryPage} → {@code CommitFileDiffViewer}).
 *
 * <p>Таблица файлов коммита — штатный {@code CommitFileDiffViewer} (extends {@code TableViewer}),
 * элементы — {@code FileDiff}. Таблица создаётся без заголовков и явных колонок
 * ({@code SWT.HIDE_SELECTION}), {@link org.eclipse.egit.ui.internal.history.FileDiffLabelProvider}
 * показывает {@code FileDiff.getPath()} (repo-относительный путь).
 *
 * <p>Патч добавляет:
 * <ul>
 *   <li>Заголовки + 4 колонки: «Файл» (repo-путь, штатная иконка), «Тип» (расширение), «Путь»
 *       (полное имя метаданных через {@link GetRef#resolveFullNameOrNull}) и «Статус»
 *       (Добавлен/Изменён/Удалён/Переименован/Скопирован — {@code FileDiff.getChange()},
 *       по образцу колонки «Статус» в панели «Индексирование Git», см. {@code GitStagingFilterHook}).</li>
 *   <li>Сортировка по клику на заголовок колонки (как в {@link GitStagingFilterHook}):
 *       повторный клик меняет направление; индикатор в шапке.</li>
 *   <li>{@link FormTableInteraction}: выбор ячейки, подсветка активной колонки,
 *       копирование текста ячейки (Ctrl+C / меню).</li>
 *   <li>Поле фильтра {@link FilterInputBox} ({@code SearchBox} с лупой) над таблицей
 *       (re-parent через wrapper → tableStack → columnHost)
 *       с подсказкой {@link FilterInputBox#FLAT_FILTER_TOOLTIP} и историей
 *       (штатный EDT {@code SearchBox}).</li>
 *   <li>Фильтр по склейке {@code resolveFullNameOrNull(path) + ";" + FileDiff.getPath()}
 *       ({@code null} → пустая строка) с подсветкой совпадений
 *       ({@link SmartMatchHighlight}).</li>
 *   <li>История запросов в штатном поле «Найти» ({@code FindToolbar#patternField}):
 *       кнопка ▾ и Ctrl+↓ ({@link FilterHistoryUi}), отдельно от фильтра файлов.</li>
 *   <li>Если при открытии страница пуста и нет {@code GitHistoryPage} (связь с
 *       редактором выключена, штатный {@code GenericHistoryView} не восстанавливает
 *       вход), показывается история последнего репозитория или репозитория активного
 *       проекта — иначе панель остаётся пустой без кнопок Git, в том числе без
 *       подменю выбора репозитория. Уже показанную другую страницу (локальная
 *       история) не подменяем.</li>
 * </ul>
 *
 * <p>Колонки и фильтр файлов: Параметры → Комфорт → «Улучшать списки»
 * ({@link ComfortSettings#PREF_REPLACE_LIST_FILTERS}). История поиска коммитов
 * и восстановление страницы Git ставятся всегда. Логирование: Параметры → Комфорт
 * → «Вести журнал».
 */
public final class GitHistoryHook implements IStartup
{
    private static final String TEAM_HISTORY_VIEW_ID = "org.eclipse.team.ui.GenericHistoryView"; //$NON-NLS-1$
    private static final String PATCHED_KEY = "tormozit.gitHistoryFileColumnsPatched"; //$NON-NLS-1$
    private static final String SEARCH_HISTORY_PATCHED_KEY =
        "tormozit.gitHistorySearchHistoryPatched"; //$NON-NLS-1$
    private static final String SEARCH_HISTORY_WRAP_KEY =
        "tormozit.gitHistorySearchHistoryWrap"; //$NON-NLS-1$
    private static final String FIND_TOOLBAR_CLASS =
        "org.eclipse.egit.ui.internal.history.FindToolbar"; //$NON-NLS-1$
    private static final String GIT_HISTORY_PAGE_CLASS =
        "org.eclipse.egit.ui.internal.history.GitHistoryPage"; //$NON-NLS-1$
    private static final String GIT_HISTORY_PAGE_SOURCE_CLASS =
        "org.eclipse.egit.ui.internal.history.GitHistoryPageSource"; //$NON-NLS-1$
    private static final String HISTORY_PAGE_INPUT_CLASS =
        "org.eclipse.egit.ui.internal.history.HistoryPageInput"; //$NON-NLS-1$
    private static final String SEARCH_HISTORY_SCOPE_ID = "gitHistoryCommitSearch"; //$NON-NLS-1$
    private static final String SEARCH_HISTORY_BUTTON_TOOLTIP =
        "История поиска коммитов (или Ctrl+↓ в поле)"; //$NON-NLS-1$

    /** Окна, на которые уже повешен part-listener переустановки ▾. */
    private static final Set<IWorkbenchWindow> searchHistoryWindows =
        Collections.newSetFromMap(new IdentityHashMap<>());
    private static int findToolbarRescanGen;
    private static boolean restoringGitHistoryPage;
    private static final String SORT_STATE_KEY = "tormozit.gitHistorySortState"; //$NON-NLS-1$
    private static final String SETTINGS_SECTION = "GitHistoryFileColumns"; //$NON-NLS-1$
    private static final String KEY_LAST_REPO = "lastRepoGitDir"; //$NON-NLS-1$
    private static final String REPOSITORY_MEMORY_KEY = "tormozit.gitHistoryRepositoryMemory";
    private static final String REPOSITORY_LOG = "git-history-repository";
    // --- Память текущего коммита на репозиторий (#1119) ---
    private static final String KEY_LAST_COMMIT_PREFIX = "lastCommit."; //$NON-NLS-1$
    private static final String COMMIT_MEMORY_KEY = "tormozit.gitHistoryCommitMemory";
    /** Предел попыток дочитывания, чтобы не зациклиться на отсутствующем коммите. */
    private static final int COMMIT_RESTORE_MAX_ATTEMPTS = 64;
    private static final int COMMIT_RESTORE_RETRY_MS = 200;
    /** Второстепенные данные (положение разделителя) — в {@link IDialogSettings}, сохраняются при
     * закрытии/пересоздании панели, а не живьём при каждом драге. */
    private static final String KEY_SASH_LEFT = "sashLeft"; //$NON-NLS-1$
    private static final String KEY_SASH_RIGHT = "sashRight"; //$NON-NLS-1$
    private static final String KEY_COL_ORDER = "columnOrder"; //$NON-NLS-1$
    private static final String KEY_COL_FILL_MODE = "colFillMode"; //$NON-NLS-1$
    private static final String KEY_COL_FILE_WIDTH = "colFileWidth"; //$NON-NLS-1$
    private static final String KEY_COL_TYPE_WIDTH = "colTypeWidth"; //$NON-NLS-1$
    private static final String KEY_COL_PATH_WIDTH = "colPathWidth"; //$NON-NLS-1$
    private static final String KEY_COL_STATUS_WIDTH = "colStatusWidth"; //$NON-NLS-1$

    private static final String COLUMN_LOGICAL_KEY = "tormozit.gitHistoryColumnLogical"; //$NON-NLS-1$
    private static final int COL_FILE = 0;
    private static final int COL_TYPE = 1;
    private static final int COL_PATH = 2;
    private static final int COL_STATUS = 3;

    private static final String EGIT_UI_PLUGIN_ID = "org.eclipse.egit.ui"; //$NON-NLS-1$

    private static final String EGIT_PREF_COLUMN_AUTHOR = "HistoryView_ColumnAuthorShow"; //$NON-NLS-1$
    private static final String EGIT_PREF_COLUMN_AUTHOR_DATE = "HistoryView_ColumnAuthorDateShow"; //$NON-NLS-1$
    private static final String EGIT_PREF_COLUMN_COMMITTER = "HistoryView_ColumnCommitterShow"; //$NON-NLS-1$
    private static final String EGIT_PREF_COLUMN_COMMITTER_DATE = "HistoryView_ColumnCommitterDateShow"; //$NON-NLS-1$
    private static final String EGIT_PREF_RELATIVE_DATE = "resourcehistory_show_relative_date"; //$NON-NLS-1$

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() ->
        {
            bootstrapCommitListPrefsOnce();
            installSearchHistory(Display.getDefault());
            IWorkbench wb = PlatformUI.getWorkbench();
            if (wb == null)
                return;
            for (IWorkbenchWindow window : wb.getWorkbenchWindows())
                hookWindow(window);
            wb.addWindowListener(new org.eclipse.ui.IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w) { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w) {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w) {}
            });
            Debug.log("earlyStartup: installed"); //$NON-NLS-1$
        });
    }

    /**
     * Однократно: видимы «Автор» и «Дата фиксации»; скрыты «Коммитер» и
     * «Дата изменения автором»; «Относительные даты» выключены.
     * Дальше выбор пользователя не перезаписываем.
     */
    private static void bootstrapCommitListPrefsOnce()
    {
        if (ComfortSettings.isGitHistoryBootstrapped())
            return;
        try
        {
            IPreferenceStore egit = new ScopedPreferenceStore(
                InstanceScope.INSTANCE, EGIT_UI_PLUGIN_ID);
            egit.setValue(EGIT_PREF_COLUMN_AUTHOR, true);
            egit.setValue(EGIT_PREF_COLUMN_AUTHOR_DATE, false);
            egit.setValue(EGIT_PREF_COLUMN_COMMITTER, false);
            egit.setValue(EGIT_PREF_COLUMN_COMMITTER_DATE, true);
            egit.setValue(EGIT_PREF_RELATIVE_DATE, false);
            if (egit instanceof ScopedPreferenceStore scoped)
                scoped.save();
            ComfortSettings.setGitHistoryBootstrapped(true);
            Debug.log("bootstrapCommitListPrefsOnce: applied"); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            Debug.log("bootstrapCommitListPrefsOnce EXCEPTION: " + e); //$NON-NLS-1$
        }
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        for (IWorkbenchPage page : window.getPages())
        {
            for (IViewReference ref : page.getViewReferences())
            {
                IViewPart view = ref.getView(false);
                if (isHistoryView(view))
                    schedulePatch(view, 0);
            }
        }
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref) { tryFromRef(ref); }
            @Override public void partVisible(IWorkbenchPartReference ref) { tryFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref) { tryFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference r) {}
            @Override public void partDeactivated(IWorkbenchPartReference r) {}
            @Override public void partHidden(IWorkbenchPartReference r) {}
            @Override public void partInputChanged(IWorkbenchPartReference ref) { tryFromRef(ref); }

            private void tryFromRef(IWorkbenchPartReference ref)
            {
                IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
                if (isHistoryView(part))
                    schedulePatch((IViewPart) part, 0);
            }
        });
    }

    private static boolean isHistoryView(Object part)
    {
        if (!(part instanceof IViewPart view))
            return false;
        String id = view.getSite().getId();
        return TEAM_HISTORY_VIEW_ID.equals(id)
            || "org.eclipse.egit.ui.HistoryView".equals(id); //$NON-NLS-1$
    }

    private static void schedulePatch(IViewPart view, int attempt)
    {
        Display display = Display.getDefault();
        int delay = attempt == 0 ? 0 : 150;
        display.timerExec(delay, () ->
        {
            if (isHistoryView(view))
            {
                FileSaveHistoryView.hookStockHistoryTitle(view, display);
                ChangeSearchMode.installFoundMenu(view);
            }
            boolean pageReady = ensureGitHistoryPage(view);
            Object historyPage = Global.call(view, "getHistoryPage"); //$NON-NLS-1$
            if (isGitHistoryPage(historyPage))
                ChangeSearchMode.installDiffSupport(historyPage);
            boolean colsReady = !ComfortSettings.isReplaceListFiltersEnabled()
                || tryPatch(view, attempt);
            if ((!pageReady || !colsReady) && attempt < 20)
                schedulePatch(view, attempt + 1);
            else if (attempt >= 20)
                Debug.log("tryPatch GIVE UP after 20 attempts pageReady=" //$NON-NLS-1$
                    + pageReady + " colsReady=" + colsReady); //$NON-NLS-1$
        });
    }

    // -----------------------------------------------------------------------
    // tryPatch — основная логика патчинга
    // -----------------------------------------------------------------------

    private static boolean tryPatch(IViewPart view, int attempt)
    {
        try
        {
            if (!ComfortSettings.isReplaceListFiltersEnabled())
                return true;

            Object historyPage = Global.call(view, "getHistoryPage"); //$NON-NLS-1$
            if (historyPage == null)
            {
                Debug.log("tryPatch: getHistoryPage() returned null"); //$NON-NLS-1$
                return false;
            }
            if (!isGitHistoryPage(historyPage))
            {
                Debug.log("tryPatch: skip non-git page=" + historyPage.getClass().getName()); //$NON-NLS-1$
                return true;
            }

            Debug.log("tryPatch: historyPage=" + historyPage.getClass().getName()); //$NON-NLS-1$

            // GenericHistoryView может содержить несколько GitHistoryPage (разные репо).
            // Патчим только активную.
            if (!isGenericHistoryView(view))
                return false;

            Object fileViewerObj = Global.getField(historyPage, "fileViewer"); //$NON-NLS-1$
            if (!(fileViewerObj instanceof TableViewer fileViewer))
            {
                Debug.log("tryPatch: fileViewer=" //$NON-NLS-1$
                    + (fileViewerObj == null ? "null" : fileViewerObj.getClass().getName())); //$NON-NLS-1$
                return false;
            }

            Table table = fileViewer.getTable();
            if (table == null || table.isDisposed())
                return false;

            boolean patched = Boolean.TRUE.equals(table.getData(PATCHED_KEY));
            if (patched)
            {
                Debug.logColumnsIfChanged(table, "partEvent"); //$NON-NLS-1$
                rememberLastRepo(historyPage);
                return true;
            }

            Composite originalParent = table.getParent();
            if (historyControlOf(table) == null)
            {
                // Повторы schedulePatch идут до 20 раз — пишем один раз на таблицу.
                if (Debug.isEnabled() && table.getData(Debug.STRUCTURE_LOGGED_KEY) == null)
                {
                    table.setData(Debug.STRUCTURE_LOGGED_KEY, Boolean.TRUE);
                    Debug.log("[!] structure not ready: " + Debug.parentChain(table)); //$NON-NLS-1$
                }
                return false;
            }
            if (Debug.isEnabled())
            {
                Debug.log("install table=" + System.identityHashCode(table) //$NON-NLS-1$
                    + " attempt=" + attempt + " items=" + table.getItemCount() //$NON-NLS-1$ //$NON-NLS-2$
                    + " lp=" + describe(fileViewer.getLabelProvider()) //$NON-NLS-1$
                    + " egit=" + Debug.bundleVersion(historyPage) //$NON-NLS-1$
                    + " columns=" + Debug.columnsSnapshot(table) //$NON-NLS-1$
                    + " chain=" + Debug.parentChain(table)); //$NON-NLS-1$
            }

            // Флаг — до создания колонок: без него любой сбой ниже (и повтор schedulePatch или
            // событие части) снова добавлял 4 колонки на ту же таблицу, а FormTableInteraction
            // прошлых проходов на каждый setWidth перерисовывал все строки — зависание (#599).
            table.setData(PATCHED_KEY, Boolean.TRUE);

            // Сохраняем оригинальный FileDiffLabelProvider до замены (не оборачиваем свою обёртку).
            CellLabelProvider origLabelProvider = null;
            IBaseLabelProvider currentLp = fileViewer.getLabelProvider();
            if (currentLp instanceof GitHistoryFileLabelProvider own)
                origLabelProvider = own.origProvider;
            else if (currentLp instanceof CellLabelProvider clp)
                origLabelProvider = clp;

            TableColumn[] cols = installColumns(table);
            try
            {
                installFilterComposite(fileViewer, table, origLabelProvider, cols[0], cols[1], cols[2], cols[3]);
            }
            catch (RuntimeException e)
            {
                Debug.log("[!] install failed table=" + System.identityHashCode(table) //$NON-NLS-1$
                    + " reparented=" + (table.getParent() != originalParent) + " " + Debug.shortStack(e)); //$NON-NLS-1$ //$NON-NLS-2$
                // Таблица ещё на прежнем месте — убираем колонки этого прохода, вид остаётся штатным.
                // Флаг не снимаем: повтор на той же таблице опаснее, чем отсутствие доработки.
                if (table.getParent() == originalParent)
                {
                    for (TableColumn col : cols)
                    {
                        if (!col.isDisposed())
                            col.dispose();
                    }
                }
                throw e;
            }
            rememberLastRepo(historyPage);

            Debug.logColumnsIfChanged(table, "installed"); //$NON-NLS-1$
            return true;
        }
        catch (Exception e)
        {
            Debug.log("[!] tryPatch attempt=" + attempt + " " + Debug.shortStack(e)); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
    }

    /**
     * {@code historyControl} — дед родителя таблицы файлов ({@code revInfoSplit → graphDetailSplit →
     * historyControl}); {@code null}, если цепочка ещё не собрана или отличается.
     */
    private static Composite historyControlOf(Table table)
    {
        Composite revInfoSplit = table.getParent();
        if (revInfoSplit == null || revInfoSplit.isDisposed())
            return null;
        Composite graphDetailSplit = revInfoSplit.getParent();
        if (graphDetailSplit == null || graphDetailSplit.isDisposed())
            return null;
        Composite historyControl = graphDetailSplit.getParent();
        if (historyControl == null || historyControl.isDisposed())
            return null;
        return historyControl;
    }

    /**
     * Новый экземпляр штатного {@code FileDiffLabelProvider(RGB)} с тем же приглушённым цветом.
     * Не удалось — {@code orig} (прежнее поведение; ошибка — в журнал «Комфорт»).
     */
    private static CellLabelProvider ownFileDiffLabelProvider(CellLabelProvider orig)
    {
        if (orig == null)
            return null;
        Object dimmed = Global.getField(orig, "dimmedForegroundColor"); //$NON-NLS-1$
        Object copy = dimmed instanceof Color c && !c.isDisposed()
            ? Global.newInstance(orig.getClass(), c.getRGB())
            : null;
        if (!(copy instanceof CellLabelProvider))
            Debug.log("[!] own FileDiffLabelProvider not created, using stock orig=" + describe(orig) //$NON-NLS-1$
                + " dimmed=" + describe(dimmed)); //$NON-NLS-1$
        return copy instanceof CellLabelProvider clp ? clp : orig;
    }

    private static String describe(Object o)
    {
        return o == null ? "null" : o.getClass().getSimpleName() + "@" + System.identityHashCode(o); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isGenericHistoryView(IViewPart view)
    {
        return view != null && TEAM_HISTORY_VIEW_ID.equals(view.getSite().getId());
    }

    /**
     * Штатный {@code GenericHistoryView} без связи с редактором не создаёт
     * {@code GitHistoryPage} (нет bootstrap-входа) — пустая страница без кнопок Git,
     * в том числе без подменю выбора репозитория. Показываем историю последнего
     * репозитория или репозитория активного проекта.
     * Уже показанную другую страницу (локальная история и т.п.) не трогаем:
     * клик по строке активирует панель и не должен переключать её в Git.
     *
     * @return {@code true}, если восстанавливать нечего (Git уже есть, другая
     *         страница на месте, или это не панель истории); {@code false} —
     *         повторить позже (панель ещё пуста, репозитории не готовы)
     */
    private static boolean ensureGitHistoryPage(IViewPart view)
    {
        if (!isHistoryView(view))
            return true;
        Object page = Global.call(view, "getHistoryPage"); //$NON-NLS-1$
        Global.tempLog(REPOSITORY_LOG, "ensure page=" + describe(page));
        if (isGitHistoryPage(page))
        {
            installRepositoryMemory(view, page);
            installCommitMemory(page);
            rememberLastRepo(page);
            return true;
        }
        // GenericHistoryView создаёт непустой объект штатной пустой страницы:
        // GenericHistoryViewDefaultPage.getInput() всегда возвращает null (подтверждено в бандле).
        if (page != null && !"org.eclipse.team.internal.ui.history.GenericHistoryViewDefaultPage"
            .equals(page.getClass().getName()))
        {
            Debug.log("ensureGitHistoryPage: skip existing page=" + page.getClass().getName()); //$NON-NLS-1$
            return true;
        }
        if (restoringGitHistoryPage)
            return false;
        Repository repo = resolveRepoToShow(view);
        if (repo == null)
        {
            Debug.log("ensureGitHistoryPage: no repository yet"); //$NON-NLS-1$
            return false;
        }
        Object input = historyPageInput(repo);
        Object pageSource = gitHistoryPageSource();
        if (input == null || pageSource == null)
            return false;
        restoringGitHistoryPage = true;
        try
        {
            Object shown = Global.invoke(view, "showHistoryPageFor", //$NON-NLS-1$
                input, Boolean.TRUE, Boolean.TRUE, pageSource);
            boolean ok = isGitHistoryPage(shown);
            Debug.log("ensureGitHistoryPage: repo=" + repo.getDirectory() //$NON-NLS-1$
                + " shown=" + (shown == null ? "null" : shown.getClass().getSimpleName()) //$NON-NLS-1$ //$NON-NLS-2$
                + " ok=" + ok); //$NON-NLS-1$
            if (ok)
            {
                installRepositoryMemory(view, shown);
                installCommitMemory(shown);
                rememberLastRepo(shown);
            }
            Global.tempLog(REPOSITORY_LOG, "restore repository=" + repo.getDirectory() + " ok=" + ok);
            return ok;
        }
        catch (Exception e)
        {
            Global.tempLogException(REPOSITORY_LOG, "restore failed", e);
            Debug.log("ensureGitHistoryPage EXCEPTION: " + e); //$NON-NLS-1$
            return false;
        }
        finally
        {
            restoringGitHistoryPage = false;
        }
    }

    /**
     * {@code true} для штатной EGit-страницы истории и её наследников. 1С:EDT показывает
     * для ресурсов, открытых через {@code IDtEditorInput} (вкладка «Форма» редактора формы
     * и т.п.), свой подкласс {@code com._1c.g5.v8.dt.team.ui.history.HistoryPageSource$1
     * extends GitHistoryPage} — тонкую обёртку с тем же полем {@code fileViewer}. Точное
     * сравнение класса такую страницу пропускало, и патч к таблице файлов не подключался
     * (подтверждено декомпиляцией бандла {@code com._1c.g5.v8.dt.team.ui}).
     */
    private static boolean isGitHistoryPage(Object page)
    {
        for (Class<?> c = page != null ? page.getClass() : null; c != null; c = c.getSuperclass())
            if (GIT_HISTORY_PAGE_CLASS.equals(c.getName()))
                return true;
        return false;
    }

    private static Object gitHistoryPageSource()
    {
        try
        {
            return Class.forName(GIT_HISTORY_PAGE_SOURCE_CLASS).getField("INSTANCE").get(null); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            Debug.log("gitHistoryPageSource: " + e); //$NON-NLS-1$
            return null;
        }
    }

    private static Object historyPageInput(Repository repo)
    {
        try
        {
            return Class.forName(HISTORY_PAGE_INPUT_CLASS)
                .getConstructor(Repository.class)
                .newInstance(repo);
        }
        catch (Exception e)
        {
            Debug.log("historyPageInput: " + e); //$NON-NLS-1$
            return null;
        }
    }

    /** Событие GitHistoryPage.Repository и методы HistoryPage подтверждены в целевых бандлах. */
    private static void installRepositoryMemory(IViewPart view, Object page)
    {
        Object widget = Global.call(page, "getControl");
        if (!(widget instanceof Control control) || control.isDisposed()
            || control.getData(REPOSITORY_MEMORY_KEY) != null)
            return;
        IPropertyChangeListener listener = event ->
        {
            if (!"GitHistoryPage.Repository".equals(event.getProperty()))
                return;
            Global.tempLog(REPOSITORY_LOG, "repository changed new=" + event.getNewValue());
            Runnable remember = () ->
            {
                // У панели могут быть неактивные страницы других репозиториев.
                if (!control.isDisposed() && Global.call(view, "getHistoryPage") == page)
                    rememberLastRepo(page);
            };
            Display display = control.getDisplay();
            if (Display.getCurrent() == display)
                remember.run();
            else if (!display.isDisposed())
                display.asyncExec(remember);
        };
        try
        {
            page.getClass().getMethod("addPropertyChangeListener", IPropertyChangeListener.class)
                .invoke(page, listener);
            control.setData(REPOSITORY_MEMORY_KEY, listener);
            control.addDisposeListener(event ->
            {
                try
                {
                    page.getClass().getMethod("removePropertyChangeListener", IPropertyChangeListener.class)
                        .invoke(page, listener);
                }
                catch (Exception error) { Global.tempLogException(REPOSITORY_LOG, "remove listener failed", error); }
            });
            Global.tempLog(REPOSITORY_LOG, "listener installed page=" + describe(page));
        }
        catch (Exception error) { Global.tempLogException(REPOSITORY_LOG, "install listener failed", error); }
    }

    // -----------------------------------------------------------------------
    // Память текущего коммита на репозиторий (#1119)
    // -----------------------------------------------------------------------

    /**
     * Один раз на страницу: слушаем выбор в списке коммитов и смену репозитория.
     * Выбранный коммит запоминаем по {@code lastCommit.<gitDir>} в {@link IDialogSettings};
     * при смене репозитория/создании страницы восстанавливаем сохранённый.
     *
     * НЕПРОВЕРЕННЫЕ ДОПУЩЕНИЯ (#1119):
     * 1) {@code getSelectionProvider()} → {@link TableViewer}; элементы {@code SWTCommit} → {@link RevCommit}.
     * 2) {@code GitHistoryPage.Repository} приходит раньше транзитной автовыбора нового репо.
     * 3) Коммит помечен «найден» только если реально присутствует в таблице (сравнение по SHA).
     * 4) Дочитывание через public {@code loadItem(int)} + {@code GenerateHistoryJob.hasMore}.
     * 5) Ключ репозитория — {@code Repository.getDirectory().getAbsolutePath()}.
     */
    private static void installCommitMemory(Object page)
    {
        try
        {
            Object controlObj = Global.call(page, "getControl");
            if (!(controlObj instanceof Control c) || c.isDisposed())
                return;
            if (c.getData(COMMIT_MEMORY_KEY) != null)
                return;
            TableViewer viewer = commitViewer(page);
            if (viewer == null)
                return;
            CommitMemory memory = new CommitMemory(page, c);
            c.setData(COMMIT_MEMORY_KEY, memory);
            viewer.addSelectionChangedListener(memory.selectionListener);
            Table table = viewer.getTable();
            if (table != null)
            {
                table.addListener(SWT.MouseDown, memory.userIntent);
                table.addListener(SWT.KeyDown, memory.userIntent);
            }
            page.getClass().getMethod("addPropertyChangeListener", IPropertyChangeListener.class)
                .invoke(page, memory.repoListener);
            c.addDisposeListener(event ->
            {
                try
                {
                    page.getClass().getMethod("removePropertyChangeListener", IPropertyChangeListener.class)
                        .invoke(page, memory.repoListener);
                }
                catch (Exception error) { }
            });
            // Страница могла создаться/загрузиться раньше нас, событие Repository уже прошло.
            scheduleRestore(memory, currentRepo(page));
        }
        catch (Exception error) { }
    }

    private static final class CommitMemory
    {
        final Object page;
        final Control control;
        final ISelectionChangedListener selectionListener = this::onSelectionChanged;
        final org.eclipse.swt.widgets.Listener userIntent = event -> cancelRestore(this);
        final IPropertyChangeListener repoListener = this::onRepoChanged;
        volatile boolean restoring;
        volatile int restoreGen;
        volatile String restoringSha;

        CommitMemory(Object page, Control control)
        {
            this.page = page;
            this.control = control;
        }

        private void onSelectionChanged(SelectionChangedEvent event)
        {
            if (restoring)
                return; // наша программная восстановление/транзитная автовыбора во время восстановления
            storeSelection(this, event.getSelection());
        }

        private void onRepoChanged(org.eclipse.jface.util.PropertyChangeEvent event)
        {
            if (!"GitHistoryPage.Repository".equals(event.getProperty()))
                return;
            Object newRepo = event.getNewValue();
            if (!(newRepo instanceof Repository))
                return;
            scheduleRestore(this, (Repository) newRepo);
        }
    }

    private static void scheduleRestore(CommitMemory memory, Repository repo)
    {
        if (memory.control.isDisposed())
            return;
        // Отменяем любое предыдущее ожидающее восстановление на этой странице.
        cancelRestore(memory);
        String key = repoKey(repo);
        if (key == null)
            return;
        // Читаем сохранённое СИНХРОННО ДО транзитных событий выбора EGit после смены репозитория.
        String sha = readStoredCommit(key);
        if (sha == null)
            return;
        memory.restoring = true;
        memory.restoringSha = sha;
        int gen = ++memory.restoreGen;
        Display display = memory.control.getDisplay();
        Runnable task = () -> attemptRestore(memory, gen, key, sha, 0, -1);
        if (display != null && !display.isDisposed())
            display.asyncExec(task);
        else
            task.run();
    }

    private static void attemptRestore(CommitMemory memory, int gen, String key, String sha,
        int attempt, int lastCount)
    {
        try
        {
            if (memory.control.isDisposed())
                return;
            if (!memory.restoring || gen != memory.restoreGen)
                return;
            String currentKey = repoKey(currentRepo(memory.page));
            if (currentKey == null || !key.equals(currentKey))
            {
                cancelRestore(memory);
                return;
            }
            TableViewer viewer = commitViewer(memory.page);
            if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed())
            {
                if (attempt >= COMMIT_RESTORE_MAX_ATTEMPTS)
                {
                    memory.restoring = false;
                    memory.restoringSha = null;
                    return;
                }
                retryRestore(memory, gen, key, sha, attempt + 1, lastCount);
                return;
            }
            Table table = viewer.getTable();
            int count = table != null ? table.getItemCount() : 0;

            Object element = findElementBySha(viewer, sha);
            if (element != null)
            {
                if (!isSingleSelectedSha(viewer, sha))
                    setSingleSelection(memory, viewer, element);
                writeStoredCommit(key, sha); // подтверждённый коммит всё равно храним
                memory.restoring = false;
                memory.restoringSha = null;
                return;
            }

            boolean hasMore = isJobHasMore(memory.page);
            boolean canConclude = count > 0 && !hasMore;
            if (canConclude || attempt >= COMMIT_RESTORE_MAX_ATTEMPTS)
            {
                if (canConclude)
                    removeStoredCommitIfSame(key, sha); // коммита больше нет в истории — чистим
                memory.restoring = false;
                memory.restoringSha = null;
                return;
            }

            // Безопасное дочитывание (НИКОГДА не зовём loadCommit для неизвестного коммита —
            // иначе EGit-GenerateHistoryJob может перезапускаться без конца).
            if (count != lastCount)
            {
                int request = count; // loadNextBatch(n): n+128 > size; n > nextLoadHint
                Global.invokeVoid(memory.page, "loadItem", request);
            }
            retryRestore(memory, gen, key, sha, attempt + 1, count);
        }
        catch (Exception error)
        {
            memory.restoring = false;
            memory.restoringSha = null;
        }
    }

    private static void retryRestore(CommitMemory memory, int gen, String key, String sha,
        int attempt, int lastCount)
    {
        Display display = memory.control.getDisplay();
        Runnable task = () -> attemptRestore(memory, gen, key, sha, attempt, lastCount);
        if (display != null && !display.isDisposed())
            display.timerExec(COMMIT_RESTORE_RETRY_MS, task);
    }

    private static void cancelRestore(CommitMemory memory)
    {
        memory.restoreGen++;
        memory.restoring = false;
        memory.restoringSha = null;
    }

    private static void setSingleSelection(CommitMemory memory, TableViewer viewer, Object element)
    {
        boolean was = memory.restoring;
        memory.restoring = true;
        try
        {
            viewer.setSelection(new StructuredSelection(element), true);
        }
        finally
        {
            memory.restoring = was;
        }
    }

    private static void storeSelection(CommitMemory memory, org.eclipse.jface.viewers.ISelection selection)
    {
        try
        {
            if (!(selection instanceof IStructuredSelection sel))
                return;
            RevCommit commit = adaptToRevCommit(sel.getFirstElement());
            if (commit == null || commit.getId() == null)
                return;
            String key = repoKey(currentRepo(memory.page));
            if (key == null)
                return;
            String sha = commit.getId().name();
            if (memory.restoring)
                return;
            writeStoredCommit(key, sha);
        }
        catch (Exception error) { }
    }

    private static RevCommit adaptToRevCommit(Object element)
    {
        if (element == null)
            return null;
        if (element instanceof RevCommit revCommit)
            return revCommit;
        Object adapted = Adapters.adapt(element, RevCommit.class);
        return adapted instanceof RevCommit revCommit ? revCommit : null;
    }

    private static Object findElementBySha(TableViewer viewer, String sha)
    {
        int count = viewer.getTable() != null ? viewer.getTable().getItemCount() : 0;
        for (int i = 0; i < count; i++)
        {
            Object element = viewer.getElementAt(i);
            RevCommit commit = adaptToRevCommit(element);
            if (commit != null && commit.getId() != null && sha.equals(commit.getId().name()))
                return element;
        }
        return null;
    }

    private static boolean isSingleSelectedSha(TableViewer viewer, String sha)
    {
        IStructuredSelection selection = viewer.getStructuredSelection();
        if (selection == null || selection.size() != 1)
            return false;
        RevCommit commit = adaptToRevCommit(selection.getFirstElement());
        return commit != null && commit.getId() != null && sha.equals(commit.getId().name());
    }

    private static boolean isJobHasMore(Object page)
    {
        Object job = Global.getField(page, "job");
        if (job == null)
            return false;
        Object hasMore = Global.getField(job, "hasMore");
        // Не умеем прочитать поле — считаем, что может быть больше (не зачищаем преждевременно).
        if (hasMore instanceof Boolean b)
            return b.booleanValue();
        return true;
    }

    private static TableViewer commitViewer(Object page)
    {
        Object provider = Global.call(page, "getSelectionProvider");
        if (provider instanceof TableViewer tv)
            return tv;
        Object table = Global.getField(Global.getField(page, "graph"), "table");
        return table instanceof TableViewer tv ? tv : null;
    }

    private static Repository currentRepo(Object page)
    {
        Object repo = Global.getField(page, "currentRepo");
        return repo instanceof Repository r ? r : null;
    }

    private static String repoKey(Object repoObj)
    {
        if (!(repoObj instanceof Repository repo))
            return null;
        File directory = repo.getDirectory();
        if (directory == null)
            return null;
        return directory.getAbsolutePath();
    }

    private static String readStoredCommit(String repoKey)
    {
        String value = dialogSettings().get(KEY_LAST_COMMIT_PREFIX + repoKey);
        return value == null || value.isBlank() ? null : value;
    }

    private static void writeStoredCommit(String repoKey, String sha)
    {
        if (repoKey == null || sha == null)
            return;
        dialogSettings().put(KEY_LAST_COMMIT_PREFIX + repoKey, sha);
    }

    private static void removeStoredCommitIfSame(String repoKey, String sha)
    {
        if (repoKey == null || sha == null)
            return;
        String key = KEY_LAST_COMMIT_PREFIX + repoKey;
        IDialogSettings settings = dialogSettings();
        if (sha.equals(settings.get(key)))
        {
            settings.put(key, (String) null); // null удаляет ключ
        }
    }

    private static void rememberLastRepo(Object historyPage)
    {
        Object repoObj = Global.getField(historyPage, "currentRepo"); //$NON-NLS-1$
        if (!(repoObj instanceof Repository repo) || repo.getDirectory() == null)
            return;
        dialogSettings().put(KEY_LAST_REPO, repo.getDirectory().getAbsolutePath());
    }

    private static Repository resolveRepoToShow(IViewPart view)
    {
        List<String> configured = RepositoryUtil.INSTANCE.getConfiguredRepositories();
        List<File> directories = new ArrayList<>();
        if (configured != null)
            for (String path : configured)
            {
                String absolute = RepositoryUtil.INSTANCE.getAbsoluteRepositoryPath(path);
                File directory = new File(absolute != null && !absolute.isBlank() ? absolute : path);
                if (directory.isDirectory() && !directories.contains(directory))
                    directories.add(directory);
            }
        if (directories.size() == 1)
            return repoFromGitDir(directories.get(0).getAbsolutePath());

        String lastPath = dialogSettings().get(KEY_LAST_REPO);
        if (lastPath != null && directories.contains(new File(lastPath)))
        {
            Repository last = repoFromGitDir(lastPath);
            if (last != null)
                return last;
        }

        IProject project = Global.getActiveProject(view, false);
        if (project != null)
        {
            RepositoryMapping mapping = RepositoryMapping.getMapping(project);
            if (mapping != null && mapping.getRepository() != null)
                return mapping.getRepository();
        }

        for (File directory : directories)
        {
            Repository repo = repoFromGitDir(directory.getAbsolutePath());
            if (repo != null)
                return repo;
        }
        return null;
    }

    private static Repository repoFromGitDir(String path)
    {
        if (path == null || path.isBlank())
            return null;
        String absolute = RepositoryUtil.INSTANCE.getAbsoluteRepositoryPath(path);
        File dir = new File(absolute != null && !absolute.isBlank() ? absolute : path);
        Repository cached = RepositoryCache.INSTANCE.getRepository(dir);
        if (cached != null)
            return cached;
        try
        {
            if (dir.isDirectory())
                return RepositoryCache.INSTANCE.lookupRepository(dir);
        }
        catch (IOException e)
        {
            Debug.log("repoFromGitDir: " + dir + " → " + e); //$NON-NLS-1$ //$NON-NLS-2$
        }
        return null;
    }

    // -----------------------------------------------------------------------
    // Режим «Найдено в изменениях файлов»
    // -----------------------------------------------------------------------

    /** F3 / Shift+F3 в области отличий; {@code false} — {@code text} не область отличий панели. */
    static boolean findNextInDiff(StyledText text, boolean forward)
    {
        return ChangeSearchMode.findNextInDiff(text, forward);
    }

    /**
     * Ctrl+F3 / Ctrl+Shift+F3 в {@code text}; {@code true} — это область отличий в режиме
     * результатов поиска с выделенным вхождением, переход выполнен, быстрый поиск не нужен.
     */
    static boolean fastSearchInDiff(StyledText text, boolean forward)
    {
        return ChangeSearchMode.fastSearch(text, forward);
    }

    /** Показать в панели «История Git» коммиты, найденные поиском по изменениям файлов. */
    static void showChangeSearch(GitChangeSearch.Session session)
    {
        IWorkbenchPage workbenchPage = Global.getActivePage();
        if (workbenchPage == null || session == null)
            return;
        try
        {
            IViewPart view = workbenchPage.showView(TEAM_HISTORY_VIEW_ID);
            Object input = historyPageInput(session.repository());
            Object pageSource = gitHistoryPageSource();
            Object shown = null;
            if (input != null && pageSource != null)
            {
                restoringGitHistoryPage = true;
                try
                {
                    shown = Global.invoke(view, "showHistoryPageFor", //$NON-NLS-1$
                        input, Boolean.TRUE, Boolean.TRUE, pageSource);
                }
                finally
                {
                    restoringGitHistoryPage = false;
                }
            }
            if (!isGitHistoryPage(shown) || !ChangeSearchMode.enter(view, shown, session))
                ToastNotification.show(ChangeSearchMode.TITLE,
                    "Не удалось показать результаты в панели «История Git»", 5000);
        }
        catch (Exception e)
        {
            Debug.log("[!] change search: show failed " + Debug.shortStack(e)); //$NON-NLS-1$
            ToastNotification.show(ChangeSearchMode.TITLE, "Ошибка показа результатов: " + e.getMessage(), 5000);
        }
    }

    /**
     * Режим страницы «История Git»: показаны только коммиты, найденные {@link GitChangeSearch},
     * в списке файлов коммита — только файлы с совпадением, в области отличий окрашены вхождения.
     *
     * <p>Таблицу коммитов строит штатное задание {@code GenerateHistoryJob} своим обходом истории;
     * перед его запуском ({@code aboutToRun}, нить задания, обход ещё не начат) в обход добавляется
     * фильтр по найденным коммитам. Пока git ищет, страница раз в секунду перестраивается штатным
     * {@code initAndStartRevWalk(true)}. Файлы с совпадением передаются штатному механизму «интересных путей»
     * {@code CommitFileDiffViewer} — так же перед запуском его задания загрузки.
     */
    private static final class ChangeSearchMode
    {
        static final String TITLE = "Поиск в изменениях файлов";
        private static final String GENERATE_JOB =
            "org.eclipse.egit.ui.internal.history.GenerateHistoryJob"; //$NON-NLS-1$
        private static final String FILE_LOADER_JOB =
            "org.eclipse.egit.ui.internal.history.CommitFileDiffViewer$FileDiffLoader"; //$NON-NLS-1$
        private static final String FILE_UPDATE_JOB =
            "org.eclipse.egit.ui.internal.history.CommitFileDiffViewer$UpdateJob"; //$NON-NLS-1$
        private static final String DIFF_SUPPORT_KEY = "tormozit.gitChangeSearchDiffSupport"; //$NON-NLS-1$
        private static final String DIFF_PAGE_KEY = "tormozit.gitChangeSearchDiffPage"; //$NON-NLS-1$
        private static final String FILE_CLICK_KEY = "tormozit.gitChangeSearchFileClick"; //$NON-NLS-1$
        private static final String MENU_ITEM_KEY = "tormozit.gitChangeSearchMenuItem"; //$NON-NLS-1$
        /** Меньше периода автоповтора клавиши, больше разрыва между двумя доставками одного нажатия. */
        private static final int FIND_NEXT_REPEAT_MS = 25;
        private static long lastFindNextMs;
        /** После Ctrl+F3 в области отличий; сбрасывается сменой её документа. */
        private static boolean bufferSearchInDiff;
        private static final String FOUND_MENU_ID = "tormozit.gitChangeSearchFound"; //$NON-NLS-1$
        /**
         * Отказ от оформления темой Eclipse ({@code AbstractCSSSWTEngineImpl.isStylable}): иначе
         * тёмная тема перекрашивает полосу в свой фон, и индикатор режима пропадает.
         */
        private static final String CSS_DISABLED_KEY = "org.eclipse.e4.ui.css.disabled"; //$NON-NLS-1$
        private static final int REFRESH_MS = 1000;
        private static final String STOCK_COMMIT_LISTENER =
            "org.eclipse.egit.ui.internal.history.GitHistoryPage$5"; //$NON-NLS-1$
        /** Как у штатного автовыбора «интересных» файлов ({@code INTERESTING_AUTOSELECT_LIMIT}). */
        private static final int AUTOSELECT_LIMIT = 100;

        /** Страница {@code GitHistoryPage} → её режим; читается и из нитей заданий. */
        private static final Map<Object, ChangeSearchMode> MODES =
            Collections.synchronizedMap(new IdentityHashMap<>());
        /** Обходы, в которые фильтр уже добавлен: задание перезапускается на каждую пачку строк. */
        private static final Set<Object> filteredWalks =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
        private static final JobChangeAdapter JOB_LISTENER = new JobChangeAdapter()
        {
            @Override
            public void aboutToRun(IJobChangeEvent event)
            {
                try
                {
                    onAboutToRun(event.getJob());
                }
                catch (RuntimeException e)
                {
                    Debug.log("[!] change search: aboutToRun failed " + Debug.shortStack(e)); //$NON-NLS-1$
                }
            }

            @Override
            public void done(IJobChangeEvent event)
            {
                Job job = event.getJob();
                if (!FILE_UPDATE_JOB.equals(job.getClass().getName()))
                    return;
                ChangeSearchMode mode = byFileViewer(Global.getField(job, "this$0")); //$NON-NLS-1$
                Display display = Display.getDefault();
                if (mode != null && event.getResult() != null && event.getResult().isOK())
                {
                    mode.loadedInterestingOnly = Global.getField(mode.fileViewer, "showInterestingOnly"); //$NON-NLS-1$
                    mode.loadedInput = Global.getField(mode.fileViewer, "realInput"); //$NON-NLS-1$
                }
                if (mode != null && !display.isDisposed())
                    display.asyncExec(mode::selectFoundFiles);
            }
        };

        private final Object page;
        private final TableViewer fileViewer;
        private final Composite historyControl;
        private volatile GitChangeSearch.Session session;
        private volatile boolean allFiles;
        private Composite banner;
        private Label bannerText;
        private Link bannerLinks;
        private Object stockInterestingOnly;
        private int shownVersion = -1;
        private boolean ticking;
        /** Ввод списка файлов, по которому список уже загружен, и режим «только найденные» той загрузки. */
        private volatile Object loadedInput;
        private volatile Object loadedInterestingOnly;
        private boolean failureShown;
        private Pattern pattern;
        private GitChangeSearch.Session patternSession;

        private ChangeSearchMode(Object page, TableViewer fileViewer, Composite historyControl)
        {
            this.page = page;
            this.fileViewer = fileViewer;
            this.historyControl = historyControl;
        }

        /** @return {@code false}, если страница устроена не так, как ожидается */
        static boolean enter(IViewPart view, Object page, GitChangeSearch.Session session)
        {
            ChangeSearchMode mode = MODES.get(page);
            if (mode == null)
            {
                if (!(Global.getField(page, "fileViewer") instanceof TableViewer fileViewer) //$NON-NLS-1$
                    || !(Global.getField(page, "historyControl") instanceof Composite historyControl) //$NON-NLS-1$
                    || !(Global.getField(page, "graphDetailSplit") instanceof Control split) //$NON-NLS-1$
                    || historyControl.isDisposed() || !(historyControl.getLayout() instanceof GridLayout))
                {
                    Debug.log("[!] change search: unexpected page structure page=" + describe(page)); //$NON-NLS-1$
                    return false;
                }
                // с колонками списка файлов разделитель лежит не прямо в historyControl, а в нашем
                // горизонтальном SashForm (installFilterComposite) — полоса встаёт над ним
                Control anchor = split;
                while (anchor != null && anchor.getParent() != historyControl)
                    anchor = anchor.getParent();
                if (anchor == null)
                {
                    Debug.log("[!] change search: split is outside historyControl children=" //$NON-NLS-1$
                        + historyControl.getChildren().length);
                    return false;
                }
                mode = new ChangeSearchMode(page, fileViewer, historyControl);
                mode.createBanner(anchor);
                mode.stockInterestingOnly = Global.getField(fileViewer, "showInterestingOnly"); //$NON-NLS-1$
                if (MODES.isEmpty())
                    Job.getJobManager().addJobChangeListener(JOB_LISTENER);
                MODES.put(page, mode);
                ChangeSearchMode created = mode;
                historyControl.addDisposeListener(e -> created.forget());
                if (!installDiffSupport(page))
                    Debug.log("[!] change search: diff viewer not found"); //$NON-NLS-1$
                installFileClickFocus(page, fileViewer.getTable());
                installSameCommitGuard(page);
                Global.invokeVoid(fileViewer, "setShowInterestingOnly", Boolean.TRUE); //$NON-NLS-1$
            }
            installFoundMenu(view);
            mode.show(session);
            return true;
        }

        /**
         * В режиме щелчок по файлу отдаёт фокус тексту изменений: дальше F3 идёт по вхождениям.
         * Только простой щелчок — выбор стрелками и щелчки с Ctrl/Shift (несколько файлов)
         * оставляют фокус в списке.
         */
        private static void installFileClickFocus(Object page, Table files)
        {
            if (files.getData(FILE_CLICK_KEY) != null)
                return;
            files.setData(FILE_CLICK_KEY, Boolean.TRUE);
            files.addListener(SWT.MouseUp, event ->
            {
                if (event.button != 1 || (event.stateMask & (SWT.MOD1 | SWT.MOD2)) != 0
                    || MODES.get(page) == null || files.getItem(new Point(event.x, event.y)) == null)
                    return;
                // после штатной обработки выбора строки
                files.getDisplay().asyncExec(() ->
                {
                    SourceViewer viewer = diffViewer(page);
                    if (viewer != null && MODES.get(page) != null && files.isFocusControl())
                        viewer.getTextWidget().setFocus();
                });
            });
        }

        private void show(GitChangeSearch.Session shown)
        {
            session = shown;
            shownVersion = -1;
            failureShown = false;
            if (allFiles)
                setAllFiles(false);
            invalidateDiff();
            if (!ticking)
                tick();
        }

        private boolean isActive()
        {
            return !historyControl.isDisposed() && MODES.get(page) == this;
        }

        /** Перестроить таблицу коммитов, если git нашёл новые; повторять, пока идёт поиск. */
        private void tick()
        {
            ticking = false;
            if (!isActive())
                return;
            GitChangeSearch.Session current = session;
            // состояние читается раньше счётчика: после завершения счётчик уже окончательный
            boolean running = current.isRunning();
            int version = current.version();
            if (version != shownVersion)
            {
                shownVersion = version;
                if (!restartWalk())
                    Debug.log("[!] change search: walk not restarted"); //$NON-NLS-1$
            }
            updateBanner();
            if (running)
            {
                ticking = true;
                historyControl.getDisplay().timerExec(REFRESH_MS, this::tick);
            }
            else if (current.state() == GitChangeSearch.State.FAILED && !failureShown)
            {
                failureShown = true;
                ToastNotification.show(TITLE, current.error() == null || current.error().isBlank()
                    ? "git завершился с ошибкой" : current.error(), 8000);
            }
        }

        /**
         * Построить таблицу коммитов заново. Штатный {@code refresh()} не годится: без смены ветви,
         * путей или настроек он оставляет прежний обход ({@code initAndStartRevWalk(false, …)}).
         * {@code initAndStartRevWalk(true)} — то же, чем сама страница отвечает на смену настроек.
         */
        private boolean restartWalk()
        {
            try
            {
                return Global.invokeVoid(page, "initAndStartRevWalk", Boolean.TRUE); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                Debug.log("[!] change search: restart failed " + Debug.shortStack(e)); //$NON-NLS-1$
                return false;
            }
        }

        // ---- полоса режима ----

        private void createBanner(Control split)
        {
            Display display = historyControl.getDisplay();
            boolean dark = ThemeAwareColors.isDarkTheme();
            Color background = new Color(display, dark ? new RGB(232, 170, 0) : new RGB(255, 221, 87));
            Color foreground = display.getSystemColor(SWT.COLOR_BLACK);

            banner = new Composite(historyControl, SWT.NONE);
            banner.setData(CSS_DISABLED_KEY, Boolean.TRUE);
            banner.moveAbove(split);
            banner.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            banner.setBackgroundMode(SWT.INHERIT_FORCE);
            banner.setBackground(background);
            banner.addDisposeListener(e -> background.dispose());
            GridLayout layout = new GridLayout(2, false);
            layout.marginHeight = 3;
            layout.marginWidth = 6;
            layout.horizontalSpacing = 12;
            banner.setLayout(layout);

            bannerText = new Label(banner, SWT.NONE);
            bannerText.setData(CSS_DISABLED_KEY, Boolean.TRUE);
            bannerText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            bannerText.setForeground(foreground);
            bannerText.setFont(JFaceResources.getFontRegistry().getBold(JFaceResources.DEFAULT_FONT));

            bannerLinks = new Link(banner, SWT.NONE);
            bannerLinks.setData(CSS_DISABLED_KEY, Boolean.TRUE);
            bannerLinks.setLayoutData(new GridData(SWT.END, SWT.CENTER, false, false));
            bannerLinks.setForeground(foreground);
            bannerLinks.addListener(SWT.Selection, e ->
            {
                if ("stop".equals(e.text)) //$NON-NLS-1$
                {
                    session.stop();
                    updateBanner();
                }
                else if ("files".equals(e.text)) //$NON-NLS-1$
                    setAllFiles(!allFiles);
                else if ("close".equals(e.text)) //$NON-NLS-1$
                    exit();
            });
            historyControl.layout(true, true);
        }

        private void updateBanner()
        {
            if (banner == null || banner.isDisposed())
                return;
            GitChangeSearch.Session current = session;
            String state = switch (current.state())
            {
                case RUNNING -> ", идёт поиск…";
                case STOPPED -> ", поиск остановлен";
                case FAILED -> ", поиск прерван ошибкой";
                default -> ""; //$NON-NLS-1$
            };
            String text = "Найдено в изменениях файлов: " + current.label()
                + " — коммитов: " + current.commitCount() + state;
            String links = (current.isRunning() ? "<a href=\"stop\">Остановить</a>   " : "") //$NON-NLS-2$
                + "<a href=\"files\">" + (allFiles ? "Только найденные файлы" : "Все файлы коммита") + "</a>   " //$NON-NLS-1$ //$NON-NLS-4$
                + "<a href=\"close\">Закрыть</a>";
            boolean relayout = !links.equals(bannerLinks.getText());
            // «&» в надписи — признак клавиши доступа, табуляция рвёт строку
            String label = text.replace("&", "&&").replace('\t', ' '); //$NON-NLS-1$ //$NON-NLS-2$
            if (!label.equals(bannerText.getText()))
            {
                bannerText.setText(label);
                GitChangeSearch.Query query = current.query();
                bannerText.setToolTipText(TooltipText.wrap(bannerText,
                    "Показаны только коммиты репозитория «" + current.repositoryName()
                        + "», в изменениях файлов которых найден текст " + current.label()
                        + (query.regex() ? ", регулярное выражение" : "") //$NON-NLS-2$
                        + (query.caseSensitive() ? ", с учётом регистра" : "") //$NON-NLS-2$
                        + (query.allBranches() ? ", все ветви" : ", текущая ветвь")
                        + ". Обычная история — по ссылке «Закрыть»" + Global.pluginSignForTooltip()));
            }
            if (relayout)
            {
                bannerLinks.setText(links);
                banner.layout(true, true);
            }
        }

        private void setAllFiles(boolean all)
        {
            allFiles = all;
            Global.invokeVoid(fileViewer, "setShowInterestingOnly", Boolean.valueOf(!all)); //$NON-NLS-1$
            updateBanner();
        }

        private void exit()
        {
            forget();
            if (historyControl.isDisposed())
                return;
            if (banner != null && !banner.isDisposed())
                banner.dispose();
            historyControl.layout(true, true);
            if (stockInterestingOnly instanceof Boolean stock)
                Global.invokeVoid(fileViewer, "setShowInterestingOnly", stock); //$NON-NLS-1$
            invalidateDiff();
            restartWalk();
        }

        private void forget()
        {
            if (MODES.remove(page) != null && MODES.isEmpty())
                Job.getJobManager().removeJobChangeListener(JOB_LISTENER);
        }

        // ---- штатные задания страницы ----

        private static void onAboutToRun(Job job)
        {
            String name = job.getClass().getName();
            if (GENERATE_JOB.equals(name))
            {
                ChangeSearchMode mode = MODES.get(Global.getField(job, "page")); //$NON-NLS-1$
                if (mode != null && Global.getField(job, "walk") instanceof RevWalk walk) //$NON-NLS-1$
                    mode.filterWalk(walk);
            }
            else if (FILE_LOADER_JOB.equals(name))
            {
                Object input = Global.getField(job, "input"); //$NON-NLS-1$
                ChangeSearchMode mode = input != null ? byFileInput(input) : null;
                if (mode == null)
                    return;
                // После каждого перестроения обхода страница при включённом «Следовать за
                // переименованиями» зовёт fileViewer.setInterestingPaths (GitHistoryPage$8 →
                // updateInterestingPathsOfFileViewer), а тот безусловно загружает список файлов
                // заново: выбор файлов сбрасывается, текст отличий строится снова. Список по этому
                // же вводу в том же режиме уже загружен — повторную загрузку отменяем.
                boolean repeated = input == mode.loadedInput
                    && Objects.equals(mode.loadedInterestingOnly, Global.getField(mode.fileViewer, "showInterestingOnly")); //$NON-NLS-1$
                if (repeated)
                {
                    job.cancel();
                    return;
                }
                mode.markFoundFiles(job, input);
            }
        }

        private static List<ChangeSearchMode> modes()
        {
            synchronized (MODES)
            {
                return new ArrayList<>(MODES.values());
            }
        }

        private static ChangeSearchMode byFileInput(Object input)
        {
            for (ChangeSearchMode mode : modes())
            {
                if (Global.getField(mode.fileViewer, "realInput") == input) //$NON-NLS-1$
                    return mode;
            }
            return null;
        }

        private static ChangeSearchMode byFileViewer(Object viewer)
        {
            for (ChangeSearchMode mode : modes())
            {
                if (mode.fileViewer == viewer)
                    return mode;
            }
            return null;
        }

        /** Оставить в обходе истории только найденные коммиты. */
        private void filterWalk(RevWalk walk)
        {
            if (!filteredWalks.add(walk))
                return;
            RevFilter stock = walk.getRevFilter();
            RevFilter own = new FoundCommitFilter(this);
            try
            {
                walk.setRevFilter(stock == null || stock == RevFilter.ALL ? own : AndRevFilter.create(stock, own));
            }
            catch (IllegalStateException e)
            {
                Debug.log("[!] change search: walk already started " + Debug.shortStack(e)); //$NON-NLS-1$
            }
        }

        /**
         * Передать штатной загрузке списка файлов пути с совпадением: она пометит их, а таблица
         * оставит только помеченные. Остальные файлы коммита (их могут быть тысячи) в список не
         * попадают, отличия по ним не строятся.
         */
        private void markFoundFiles(Job loader, Object input)
        {
            if (!(Global.call(input, "getCommit") instanceof RevCommit commit)) //$NON-NLS-1$
                return;
            Set<String> found = session.paths(commit);
            if (found.isEmpty())
                return;
            List<String> paths = new ArrayList<>(found);
            Global.invokeVoid(input, "setInterestingPaths", paths); //$NON-NLS-1$
            Object filter = Global.invoke(fileViewer, "toFilter", paths); //$NON-NLS-1$
            if (filter == null || !Global.setFieldForce(loader, "filter", filter)) //$NON-NLS-1$
                Debug.log("[!] change search: found files not marked commit=" + commit.name()); //$NON-NLS-1$
        }

        /** Выделить найденные файлы — штатная панель строит отличия только по выделенным. */
        private void selectFoundFiles()
        {
            if (!isActive() || fileViewer.getControl().isDisposed() || !fileViewer.getSelection().isEmpty()
                || !(fileViewer.getInput() instanceof Object[] diffs))
                return;
            Object commit = Global.call(Global.getField(fileViewer, "realInput"), "getCommit"); //$NON-NLS-1$ //$NON-NLS-2$
            Set<String> found = commit instanceof RevCommit revCommit ? session.paths(revCommit) : Set.of();
            List<Object> selection = new ArrayList<>();
            for (Object diff : diffs)
            {
                if (selection.size() < AUTOSELECT_LIMIT && found.contains(Global.call(diff, "getPath"))) //$NON-NLS-1$
                    selection.add(diff);
            }
            if (!selection.isEmpty())
                fileViewer.setSelection(new StructuredSelection(selection), true);
        }

        /**
         * Не перезагружать показанный коммит при перестроении обхода. Штатный слушатель выделения
         * таблицы коммитов ({@code GitHistoryPage$5}) пропускает повторную загрузку, только если
         * выделен тот же объект, что уже показан ({@code first == commentViewer.getInput()}).
         * Новый обход создаёт для того же коммита новый объект — и слушатель заново ставит
         * сообщение коммита, список файлов и отличия: текст мигает, позиция в нём сбрасывается.
         * Обёртка сравнивает коммиты по идентификатору и в режиме такой вызов не пропускает дальше.
         */
        private static void installSameCommitGuard(Object page)
        {
            Object table = Global.getField(Global.getField(page, "graph"), "table"); //$NON-NLS-1$ //$NON-NLS-2$
            Object comment = Global.call(Global.getField(page, "commitAndDiff"), "getCommitViewer"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!(table instanceof TableViewer commits) || !(comment instanceof Viewer commentViewer)
                || !(Global.getField(commits, "postSelectionChangedListeners") instanceof ListenerList<?> listeners)) //$NON-NLS-1$
            {
                Debug.log("[!] change search: commit table or its listeners not found"); //$NON-NLS-1$
                return;
            }
            ISelectionChangedListener stock = null;
            for (Object listener : listeners.getListeners())
            {
                if (listener instanceof SameCommitGuard)
                    return;
                if (STOCK_COMMIT_LISTENER.equals(listener.getClass().getName()))
                    stock = (ISelectionChangedListener)listener;
            }
            if (stock == null)
            {
                Debug.log("[!] change search: stock commit selection listener not found"); //$NON-NLS-1$
                return;
            }
            commits.removePostSelectionChangedListener(stock);
            commits.addPostSelectionChangedListener(new SameCommitGuard(page, stock, commentViewer));
        }

        private static final class SameCommitGuard implements ISelectionChangedListener
        {
            private final Object page;
            private final ISelectionChangedListener stock;
            private final Viewer commentViewer;

            SameCommitGuard(Object page, ISelectionChangedListener stock, Viewer commentViewer)
            {
                this.page = page;
                this.stock = stock;
                this.commentViewer = commentViewer;
            }

            @Override
            public void selectionChanged(SelectionChangedEvent event)
            {
                if (MODES.get(page) != null && event.getSelection() instanceof IStructuredSelection selection
                    && selection.size() == 1)
                {
                    Object first = selection.getFirstElement();
                    Object shown = commentViewer.getInput();
                    // RevCommit.equals сравнивает идентификаторы коммитов
                    if (first != shown && first instanceof RevCommit && first.equals(shown))
                        return;
                }
                stock.selectionChanged(event);
            }
        }

        private static final class FoundCommitFilter extends RevFilter
        {
            private final ChangeSearchMode mode;

            FoundCommitFilter(ChangeSearchMode mode)
            {
                this.mode = mode;
            }

            @Override
            public boolean include(RevWalk walker, RevCommit commit)
            {
                return mode.session.contains(commit);
            }

            @Override
            public RevFilter clone()
            {
                return this;
            }

            @Override
            public boolean requiresCommitBody()
            {
                return false;
            }

            @Override
            public String toString()
            {
                return "COMFORT_CHANGE_SEARCH"; //$NON-NLS-1$
            }
        }

        // ---- область отличий: подсветка вхождений и переходы ----

        private static SourceViewer diffViewer(Object page)
        {
            Object viewer = Global.call(Global.getField(page, "commitAndDiff"), "getDiffViewer"); //$NON-NLS-1$ //$NON-NLS-2$
            return viewer instanceof SourceViewer source && source.getTextWidget() != null
                && !source.getTextWidget().isDisposed() ? source : null;
        }

        /**
         * Слушатели ставятся один раз на страницу и сами смотрят, включён ли режим. Клавиши поиска
         * (F3 / Shift+F3 / Ctrl+F3) работают и без режима.
         *
         * @return {@code false}, если области отличий у страницы ещё нет
         */
        static boolean installDiffSupport(Object page)
        {
            SourceViewer viewer = diffViewer(page);
            if (viewer == null)
                return false;
            StyledText text = viewer.getTextWidget();
            if (text.getData(DIFF_SUPPORT_KEY) != null)
            {
                // сайт страницы мог быть не готов при первой установке, а штатный обработчик —
                // подставлен заново: повторные вызовы (смена страницы/активация) донастраивают Ctrl+F
                installFindReplace(page, viewer);
                return true;
            }
            text.setData(DIFF_SUPPORT_KEY, viewer);
            text.setData(DIFF_PAGE_KEY, page);
            GitDiffMethods.install(viewer, GitHistoryHook::diffSections,
                () -> diffMethodsHost(page, text), "history", //$NON-NLS-1$
                offset -> openFullCompare(page, viewer, offset));
            // StyledText обрабатывает клавиши во внутреннем слушателе KeyDown — перехват до него
            text.addVerifyKeyListener(event ->
            {
                if (event.keyCode != SWT.F3 || (event.stateMask & SWT.MOD1) != 0)
                    return;
                findNextInDiff(text, (event.stateMask & SWT.MOD2) == 0);
                event.doit = false;
            });
            installFindReplace(page, viewer);
            viewer.addTextPresentationListener(presentation ->
            {
                ChangeSearchMode mode = MODES.get(page);
                if (mode != null)
                    mode.highlight(viewer, presentation);
            });
            viewer.addTextInputListener(new ITextInputListener()
            {
                @Override
                public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput)
                {
                }

                @Override
                public void inputDocumentChanged(IDocument oldInput, IDocument newInput)
                {
                    bufferSearchInDiff = false;
                    // после штатной установки документа: она сама ставит каретку в начало
                    text.getDisplay().asyncExec(() ->
                    {
                        ChangeSearchMode mode = MODES.get(page);
                        if (mode != null && !text.isDisposed())
                            mode.goToOccurrence(viewer, 0);
                    });
                }
            });
            Menu menu = text.getMenu();
            if (menu == null)
            {
                Debug.log("[!] change search: diff viewer has no context menu"); //$NON-NLS-1$
                return true;
            }
            menu.addMenuListener(new MenuAdapter()
            {
                @Override
                public void menuShown(MenuEvent event)
                {
                    for (MenuItem item : menu.getItems())
                    {
                        if (item.getData(MENU_ITEM_KEY) != null)
                            item.dispose();
                    }
                    ChangeSearchMode mode = MODES.get(page);
                    if (mode == null)
                        return;
                    new MenuItem(menu, SWT.SEPARATOR).setData(MENU_ITEM_KEY, Boolean.TRUE);
                    addOccurrenceItem(menu, "Следующее вхождение",
                        "Перейти к следующему вхождению искомого текста в изменениях", () -> mode.goToOccurrence(viewer, 1));
                    addOccurrenceItem(menu, "Предыдущее вхождение",
                        "Перейти к предыдущему вхождению искомого текста в изменениях", () -> mode.goToOccurrence(viewer, -1));
                }
            });
            return true;
        }

        /** Метка нашего обработчика Find: по ней повторная установка видит, что уже стоит. */
        private abstract static class FindWrapper extends Action
        {
        }

        /**
         * Ctrl+F в области отличий — штатный диалог «Найти/Заменить», как в редакторе. Команда
         * {@code org.eclipse.ui.edit.findReplace} на странице занята штатной кнопкой панели поиска
         * коммитов ({@code GitHistoryPageActions.findAction}, глобальный обработчик
         * {@code ActionFactory.FIND} в {@code IPageSite.getActionBars()}), а до клавиши в самом
         * тексте Ctrl+F не доходит — подменяем этот обработчик: при фокусе в области отличий
         * открываем диалог, иначе выполняем штатное действие. Вызывается повторно: если сайт
         * страницы был не готов или штатный обработчик подставлен заново, ставим свой снова.
         */
        private static void installFindReplace(Object page, SourceViewer viewer)
        {
            if (!(Global.call(page, "getSite") instanceof IPageSite site)) //$NON-NLS-1$
                return;
            IActionBars bars = site.getActionBars();
            StyledText text = viewer.getTextWidget();
            IAction original = bars.getGlobalActionHandler(ActionFactory.FIND.getId());
            if (original instanceof FindWrapper)
                return;
            IAction wrapper = new FindWrapper()
            {
                @Override
                public void run()
                {
                    if (!text.isDisposed() && text.isFocusControl())
                    {
                        GitDiffMethods.openFindReplace(viewer);
                        // дальше F3 ищет строку диалога, а не вхождения режима результатов поиска
                        bufferSearchInDiff = true;
                        return;
                    }
                    if (original == null || !original.isEnabled())
                        return;
                    // кнопка панели поиска коммитов — с пометкой; ActionHandler переключал её сам
                    if (original.getStyle() == IAction.AS_CHECK_BOX || original.getStyle() == IAction.AS_RADIO_BUTTON)
                        original.setChecked(!original.isChecked());
                    original.run();
                }
            };
            wrapper.setActionDefinitionId(IWorkbenchCommandConstants.EDIT_FIND_AND_REPLACE);
            bars.setGlobalActionHandler(ActionFactory.FIND.getId(), wrapper);
            bars.updateActionBars();
        }

        /**
         * «Найти далее / ранее» (F3 / Shift+F3) в области отличий. В режиме результатов поиска —
         * по вхождениям искомого текста; после Ctrl+F3 в этом же тексте и вне режима — по строке
         * диалога «Найти/Заменить», как в редакторе.
         *
         * @return {@code false}, если {@code text} — не область отличий «Истории Git»
         */
        static boolean findNextInDiff(StyledText text, boolean forward)
        {
            if (text == null || text.isDisposed() || !(text.getData(DIFF_SUPPORT_KEY) instanceof SourceViewer viewer))
                return false;
            // одно нажатие F3 приходит дважды — командой «Найти далее» и клавишей в сам текст
            // (лог: два вызова с разницей в 3 мс); на двух вхождениях двойной шаг возвращал на место
            long now = System.currentTimeMillis();
            if (now - lastFindNextMs < FIND_NEXT_REPEAT_MS)
                return true;
            lastFindNextMs = now;
            ChangeSearchMode mode = MODES.get(text.getData(DIFF_PAGE_KEY));
            boolean byFound = mode != null && !bufferSearchInDiff;
            if (byFound)
                mode.goToOccurrence(viewer, forward ? 1 : -1);
            else
                TextEditorFastSearchHandler.executeFindNextFromBuffer(text, forward);
            return true;
        }

        /**
         * Ctrl+F3 / Ctrl+Shift+F3 в области отличий. Если выделено вхождение, найденное режимом
         * (на нём курсор стоит сразу после выбора файла), — переход к следующему или предыдущему
         * вхождению режима: быстрый поиск искал бы выделенный текст по флажкам диалога
         * «Найти/Заменить» (регистр, «Слово целиком») и на единственном таком написании стоял бы
         * на месте. Иначе — обычный быстрый поиск, и дальше F3 ищет его слово, а не найденное режимом.
         *
         * @return {@code true}, если переход выполнен здесь
         */
        static boolean fastSearch(StyledText text, boolean forward)
        {
            if (text == null || text.isDisposed() || !(text.getData(DIFF_SUPPORT_KEY) instanceof SourceViewer viewer))
                return false;
            ChangeSearchMode mode = MODES.get(text.getData(DIFF_PAGE_KEY));
            Pattern pattern = mode != null ? mode.pattern() : null;
            String selected = text.getSelectionText();
            boolean onFound = pattern != null && !selected.isEmpty() && pattern.matcher(selected).matches();
            if (!onFound)
            {
                bufferSearchInDiff = true;
                return false;
            }
            bufferSearchInDiff = false;
            mode.goToOccurrence(viewer, forward ? 1 : -1);
            return true;
        }

        private static void addOccurrenceItem(Menu menu, String text, String tooltip, Runnable action)
        {
            MenuItem item = new MenuItem(menu, SWT.PUSH);
            item.setData(MENU_ITEM_KEY, Boolean.TRUE);
            item.setText(text);
            ComfortSubmenuHelper.setMenuItemTooltip(item, tooltip);
            item.addListener(SWT.Selection, e -> action.run());
        }

        private void invalidateDiff()
        {
            SourceViewer viewer = diffViewer(page);
            if (viewer != null)
                viewer.invalidateTextPresentation();
        }

        private Pattern pattern()
        {
            GitChangeSearch.Session current = session;
            if (patternSession != current)
            {
                patternSession = current;
                pattern = current.query().highlightPattern();
            }
            return pattern;
        }

        /** Строка изменения: «+»/«-» в начале, кроме заголовков файлов «+++ »/«--- ». */
        private static boolean isChangeLine(String line)
        {
            if (line.length() < 2)
                return false;
            char first = line.charAt(0);
            return (first == '+' || first == '-') && !line.startsWith("+++ ") && !line.startsWith("--- "); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /**
         * Вхождения искомого в строках изменений со строки {@code fromLine} по {@code toLine};
         * строка обрезки текста — тоже вхождение, целиком.
         */
        private List<int[]> occurrences(IDocument document, int fromLine, int toLine)
        {
            List<int[]> result = new ArrayList<>();
            Pattern search = pattern();
            if (search == null || document == null)
                return result;
            try
            {
                for (int lineIndex = fromLine; lineIndex <= toLine; lineIndex++)
                {
                    IRegion region = document.getLineInformation(lineIndex);
                    String line = document.get(region.getOffset(), region.getLength());
                    if (GitDiffMethods.isTruncationLine(line))
                    {
                        // искомое может стоять в отброшенном хвосте — строка обрезки заменяет его вхождения
                        result.add(new int[] { region.getOffset(), region.getLength() });
                        continue;
                    }
                    if (!isChangeLine(line))
                        continue;
                    Matcher matcher = search.matcher(line);
                    matcher.region(1, line.length());
                    while (matcher.find())
                    {
                        if (matcher.end() == matcher.start())
                            break;
                        result.add(new int[] { region.getOffset() + matcher.start(), matcher.end() - matcher.start() });
                    }
                }
            }
            catch (BadLocationException e)
            {
                // документ сменился во время обхода
            }
            return result;
        }

        private void highlight(SourceViewer viewer, TextPresentation presentation)
        {
            IDocument document = viewer.getDocument();
            IRegion extent = presentation.getExtent();
            if (document == null || extent == null || extent.getLength() == 0)
                return;
            try
            {
                int from = document.getLineOfOffset(extent.getOffset());
                int to = document.getLineOfOffset(extent.getOffset() + extent.getLength() - 1);
                Display display = viewer.getTextWidget().getDisplay();
                // чёрное на жёлтом читается поверх зелёного и красного фона строк в обеих темах
                Color background = new Color(display, ThemeAwareColors.isDarkTheme()
                    ? new RGB(232, 170, 0) : new RGB(255, 222, 60));
                Color foreground = display.getSystemColor(SWT.COLOR_BLACK);
                int extentEnd = extent.getOffset() + extent.getLength();
                for (int[] occurrence : occurrences(document, from, to))
                {
                    if (occurrence[0] >= extent.getOffset() && occurrence[0] + occurrence[1] <= extentEnd)
                        presentation.mergeStyleRange(
                            new StyleRange(occurrence[0], occurrence[1], foreground, background));
                }
            }
            catch (BadLocationException e)
            {
                // документ сменился во время раскраски
            }
        }

        /**
         * @param direction {@code 0} — первое вхождение, {@code 1} — следующее за выделением,
         *                  {@code -1} — предыдущее; за краем — по кругу
         */
        private void goToOccurrence(SourceViewer viewer, int direction)
        {
            IDocument document = viewer.getDocument();
            if (document == null || document.getNumberOfLines() == 0)
                return;
            List<int[]> all = occurrences(document, 0, document.getNumberOfLines() - 1);
            if (all.isEmpty())
                return;
            Point selected = viewer.getSelectedRange();
            int[] target = null;
            if (direction > 0)
            {
                for (int[] occurrence : all)
                {
                    if (occurrence[0] >= selected.x + Math.max(selected.y, 1))
                    {
                        target = occurrence;
                        break;
                    }
                }
            }
            else if (direction < 0)
            {
                for (int[] occurrence : all)
                {
                    if (occurrence[0] < selected.x)
                        target = occurrence;
                }
                if (target == null)
                    target = all.get(all.size() - 1);
            }
            if (target == null)
                target = all.get(0);
            viewer.setSelectedRange(target[0], target[1]);
            viewer.revealRange(target[0], target[1]);
        }

        // ---- «Найденное»: кнопка с выпадающим списком на панели инструментов, как в панели «Поиск» ----

        static void installFoundMenu(IViewPart view)
        {
            IToolBarManager toolBar = view.getViewSite().getActionBars().getToolBarManager();
            if (toolBar.find(FOUND_MENU_ID) != null)
                return;
            Action found = new Action("Найденное", IAction.AS_DROP_DOWN_MENU)
            {
                /** Щелчок по самой кнопке — последний поиск. */
                @Override
                public void run()
                {
                    List<GitChangeSearch.Session> sessions = GitChangeSearch.sessions();
                    if (sessions.isEmpty())
                        ToastNotification.show(TITLE, "Поисков ещё не было. Искать: окно «Поиск» → вкладка "
                            + "«Поиск в Git» → область «Изменения файлов»", 6000);
                    else
                        showChangeSearch(sessions.get(0));
                }
            };
            found.setId(FOUND_MENU_ID);
            // тот же значок, что у списка прошлых поисков панели «Поиск»
            found.setImageDescriptor(AbstractUIPlugin.imageDescriptorFromPlugin(
                "org.eclipse.search", "icons/full/elcl16/search_history.png")); //$NON-NLS-1$ //$NON-NLS-2$
            found.setToolTipText("Найденное в изменениях файлов: поиски этого сеанса" + Global.pluginSignForTooltip());
            found.setMenuCreator(new IMenuCreator()
            {
                private MenuManager manager;

                @Override
                public Menu getMenu(Control parent)
                {
                    dispose();
                    manager = new MenuManager();
                    fillFoundMenu(manager, view);
                    return manager.createContextMenu(parent);
                }

                @Override
                public Menu getMenu(Menu parent)
                {
                    return null;
                }

                @Override
                public void dispose()
                {
                    if (manager != null)
                    {
                        manager.dispose();
                        manager = null;
                    }
                }
            });
            toolBar.add(found);
            view.getViewSite().getActionBars().updateActionBars();
        }

        private static void fillFoundMenu(IMenuManager manager, IViewPart view)
        {
            ChangeSearchMode mode = MODES.get(Global.call(view, "getHistoryPage")); //$NON-NLS-1$
            GitChangeSearch.Session shown = mode != null ? mode.session : null;
            List<GitChangeSearch.Session> sessions = GitChangeSearch.sessions();
            if (sessions.isEmpty())
            {
                Action none = new Action("Поисков в изменениях файлов ещё не было")
                {
                };
                none.setEnabled(false);
                manager.add(none);
                return;
            }
            for (GitChangeSearch.Session session : sessions)
            {
                String text = session.label() + " — " + session.repositoryName()
                    + " (" + session.commitCount() + (session.isRunning() ? ", идёт поиск" : "") + ")"; //$NON-NLS-1$ //$NON-NLS-3$ //$NON-NLS-4$
                // «@» и табуляцию в тексте пункта JFace принимает за начало сочетания клавиш
                Action open = new Action(text.replace("&", "&&").replace('\t', ' ') //$NON-NLS-1$ //$NON-NLS-2$
                    + (text.indexOf('@') >= 0 ? "@" : ""), //$NON-NLS-1$ //$NON-NLS-2$
                    IAction.AS_RADIO_BUTTON)
                {
                    @Override
                    public void run()
                    {
                        if (isChecked())
                            showChangeSearch(session);
                    }
                };
                open.setChecked(session == shown);
                manager.add(open);
            }
            manager.add(new Separator());
            manager.add(new Action("Очистить")
            {
                @Override
                public void run()
                {
                    GitChangeSearch.clearSessions(shown);
                }
            });
        }
    }

    // -----------------------------------------------------------------------
    // Методы модулей в области отличий (GitDiffMethods)
    // -----------------------------------------------------------------------

    private static final int MAX_MODULE_BYTES = 20 * 1024 * 1024;

    /** Тексты файлов в документе области отличий: области файлов штатного {@code DiffDocument}. */
    private static List<GitDiffMethods.Section> diffSections(IDocument document)
    {
        List<GitDiffMethods.Section> sections = new ArrayList<>();
        if (!(Global.invoke(document, "getFileRegions") instanceof Object[] fileRegions)) //$NON-NLS-1$
            return sections;
        for (Object fileRegion : fileRegions)
        {
            if (!(fileRegion instanceof IRegion region))
                continue;
            Object diff = Global.call(fileRegion, "getDiff"); //$NON-NLS-1$
            if (!(Global.call(diff, "getPath") instanceof String path) //$NON-NLS-1$
                || !(Global.getField(diff, "diffEntry") instanceof DiffEntry entry) //$NON-NLS-1$
                || !(Global.call(diff, "getRepository") instanceof Repository repository) //$NON-NLS-1$
                || entry.getNewId() == null)
                continue;
            ObjectId blob = entry.getNewId().toObjectId();
            if (blob == null || ObjectId.zeroId().equals(blob))
                continue; // файл удалён — версии в коммите нет
            sections.add(new GitDiffMethods.Section(region.getOffset(), region.getLength(), path,
                () -> blobText(repository, blob)));
        }
        return sections;
    }

    /**
     * Полное сравнение файла коммита, на котором текст отличий обрезан, — тем же штатным
     * {@code DiffViewer.showTwoWayFileDiff(FileDiff)}, что и команда сравнения из списка файлов.
     * Текст обрезается на файле, который выводился последним.
     */
    private static void openFullCompare(Object page, SourceViewer viewer, int truncationOffset)
    {
        Object found = null;
        if (Global.invoke(viewer.getDocument(), "getFileRegions") instanceof Object[] fileRegions) //$NON-NLS-1$
        {
            for (Object fileRegion : fileRegions)
            {
                if (fileRegion instanceof IRegion region && region.getOffset() <= truncationOffset)
                    found = Global.call(fileRegion, "getDiff"); //$NON-NLS-1$
            }
        }
        if (found == null)
            return;
        Object diff = found;
        Runnable open = () ->
        {
            try
            {
                Global.invoke(viewer.getClass(), "showTwoWayFileDiff", diff); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                Debug.log("[!] change search: full compare failed " + Debug.shortStack(e)); //$NON-NLS-1$
            }
        };
        // в режиме результатов поиска сравнение открывается на первом вхождении искомого
        ChangeSearchMode mode = ChangeSearchMode.MODES.get(page);
        Pattern pattern = mode != null ? mode.pattern() : null;
        if (pattern == null || !(Global.getField(diff, "diffEntry") instanceof DiffEntry entry) //$NON-NLS-1$
            || !(Global.call(diff, "getRepository") instanceof Repository repository)) //$NON-NLS-1$
        {
            open.run();
            return;
        }
        GitChangeSearch.Query query = mode.session.query();
        Display display = viewer.getTextWidget().getDisplay();
        Job job = new Job("Поиск вхождения для сравнения")
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                ChangedOccurrence occurrence = firstChangedOccurrence(repository, entry, pattern);
                if (!display.isDisposed())
                    display.asyncExec(() ->
                    {
                        if (occurrence != null)
                        {
                            CompareEditorCurrentLinesHook.setPendingTextReveal(occurrence.line(),
                                occurrence.text(), occurrence.column(), occurrence.length());
                            // F3 / Shift+F3 в сравнении продолжают поиск того же текста
                            if (!query.regex())
                                TextEditorFastSearchHandler.publishSearchTarget(query.text());
                        }
                        open.run();
                    });
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    /** Вхождение искомого в изменённой строке: номер строки (с нуля) в своей версии файла и её текст. */
    private record ChangedOccurrence(int line, String text, int column, int length)
    {
    }

    /**
     * Первое вхождение в добавленной или удалённой строке файла коммита. Версии сравниваются
     * заново, целиком: в тексте области отличий этой строки нет, он обрезан.
     */
    private static ChangedOccurrence firstChangedOccurrence(Repository repository, DiffEntry entry, Pattern pattern)
    {
        try
        {
            RawText before = rawText(repository, entry.getOldId());
            RawText after = rawText(repository, entry.getNewId());
            if (before == null || after == null)
                return null;
            for (Edit edit : DiffAlgorithm.getAlgorithm(DiffAlgorithm.SupportedAlgorithm.HISTOGRAM)
                .diff(RawTextComparator.DEFAULT, before, after))
            {
                for (int line = edit.getBeginB(); line < edit.getEndB(); line++)
                {
                    ChangedOccurrence occurrence = occurrenceIn(after.getString(line), line, pattern);
                    if (occurrence != null)
                        return occurrence;
                }
                for (int line = edit.getBeginA(); line < edit.getEndA(); line++)
                {
                    ChangedOccurrence occurrence = occurrenceIn(before.getString(line), line, pattern);
                    if (occurrence != null)
                        return occurrence;
                }
            }
        }
        catch (IOException | RuntimeException e)
        {
            Debug.log("[!] change search: occurrence search failed " + Debug.shortStack(e)); //$NON-NLS-1$
        }
        return null;
    }

    private static ChangedOccurrence occurrenceIn(String text, int line, Pattern pattern)
    {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() && matcher.end() > matcher.start()
            ? new ChangedOccurrence(line, text, matcher.start(), matcher.end() - matcher.start()) : null;
    }

    /** Версия файла; пустой текст, если версии нет (файл добавлен или удалён); {@code null} — слишком велика. */
    private static RawText rawText(Repository repository, AbbreviatedObjectId id) throws IOException
    {
        ObjectId blob = id != null ? id.toObjectId() : null;
        if (blob == null || ObjectId.zeroId().equals(blob))
            return RawText.EMPTY_TEXT;
        ObjectLoader loader = repository.open(blob, Constants.OBJ_BLOB);
        return loader.getSize() > MAX_MODULE_BYTES ? null : new RawText(loader.getCachedBytes(MAX_MODULE_BYTES));
    }

    /** Версия файла из коммита; {@code null}, если её не прочитать или она слишком велика. */
    private static String blobText(Repository repository, ObjectId blob)
    {
        try
        {
            ObjectLoader loader = repository.open(blob, Constants.OBJ_BLOB);
            return loader.getSize() > MAX_MODULE_BYTES ? null
                : new String(loader.getCachedBytes(MAX_MODULE_BYTES), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            return null;
        }
    }

    /**
     * Место списка методов — справа от области отличий в штатном разделителе {@code revInfoSplit}.
     * Только когда список файлов коммита из него уже вынесен ({@code installFilterComposite}):
     * штатная страница при закрытии запоминает веса разделителя и ждёт ровно две части — с тремя
     * положение её разделителя перестало бы запоминаться.
     */
    private static GitDiffMethods.Host diffMethodsHost(Object page, StyledText text)
    {
        Control area = text;
        while (area != null && !(area instanceof org.eclipse.swt.custom.ScrolledComposite))
            area = area.getParent();
        if (area == null || !(area.getParent() instanceof SashForm sash))
        {
            Debug.log("[!] methods list: diff area is not in a sash"); //$NON-NLS-1$
            return null;
        }
        if (Global.getField(page, "fileViewer") instanceof TableViewer files //$NON-NLS-1$
            && files.getTable().getParent() == sash)
            return null;
        return new GitDiffMethods.Host(sash, area);
    }

    // -----------------------------------------------------------------------
    // Колонки
    // -----------------------------------------------------------------------

    /** @return [0]=«Файл», [1]=«Тип», [2]=«Путь», [3]=«Статус» */
    private static TableColumn[] installColumns(Table table)
    {
        // Реальные ширины/порядок/режим заполнения выставляются и персистятся в installFilterComposite
        // (см. columnLayout.setColumnData) — здесь только временные значения до реального layout.
        TableColumn fileCol = new TableColumn(table, SWT.LEFT, 0);
        fileCol.setText("Файл"); //$NON-NLS-1$
        fileCol.setToolTipText("Путь к файлу в репозитории" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        fileCol.setResizable(true);
        fileCol.setMoveable(true);
        fileCol.setWidth(300);
        fileCol.setData(COLUMN_LOGICAL_KEY, Integer.valueOf(COL_FILE));

        TableColumn typeCol = new TableColumn(table, SWT.LEFT, 1);
        typeCol.setText("Тип"); //$NON-NLS-1$
        typeCol.setToolTipText("Расширение файла" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        typeCol.setResizable(true);
        typeCol.setMoveable(true);
        typeCol.setWidth(60);
        typeCol.setData(COLUMN_LOGICAL_KEY, Integer.valueOf(COL_TYPE));

        TableColumn pathCol = new TableColumn(table, SWT.LEFT, 2);
        pathCol.setText("Путь"); //$NON-NLS-1$
        pathCol.setToolTipText("Полное имя объекта метаданных" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        pathCol.setResizable(true);
        pathCol.setMoveable(true);
        pathCol.setWidth(250);
        pathCol.setData(COLUMN_LOGICAL_KEY, Integer.valueOf(COL_PATH));

        TableColumn statusCol = new TableColumn(table, SWT.LEFT, 3);
        statusCol.setText("Статус"); //$NON-NLS-1$
        statusCol.setToolTipText(TooltipText.wrap(table, "Статус изменения файла в коммите" + Global.pluginSignForTooltip() //$NON-NLS-1$
            + ".\n+ добавлен или скопирован\n- удалён\n/ переименован\nпусто — изменён")); //$NON-NLS-1$
        statusCol.setResizable(true);
        statusCol.setMoveable(true);
        statusCol.setWidth(24);
        statusCol.setData(COLUMN_LOGICAL_KEY, Integer.valueOf(COL_STATUS));

        table.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(table);
        return new TableColumn[] { fileCol, typeCol, pathCol, statusCol };
    }

    // -----------------------------------------------------------------------
    // Сортировка по клику на заголовок
    // -----------------------------------------------------------------------

    /** Состояние сортировки на одну таблицу (повторный клик — смена направления). */
    private static final class SortState
    {
        int logical = -1;
        boolean ascending = true;
    }

    /**
     * Клик по заголовку: сортировка по логической колонке (не по visual index после reorder).
     * Выделение сохраняем по значениям «Файл» — без {@link TableViewer#setSelection}
     * (VIRTUAL+hashlookup сбрасывает).
     */
    private static void installColumnSort(TableViewer viewer, Table table, TableColumn[] cols,
        FormTableInteraction[] interactionRef)
    {
        SortState state = new SortState();
        table.setData(SORT_STATE_KEY, state);
        for (TableColumn col : cols)
        {
            col.addListener(SWT.Selection, e ->
            {
                Object data = col.getData(COLUMN_LOGICAL_KEY);
                if (!(data instanceof Integer logicalObj))
                    return;
                sortBy(viewer, table, state, logicalObj.intValue(), col, interactionRef);
            });
        }
    }

    private static void sortBy(TableViewer viewer, Table table, SortState state, int logical,
        TableColumn column, FormTableInteraction[] interactionRef)
    {
        if (viewer == null || table == null || table.isDisposed() || column == null || column.isDisposed())
            return;
        state.ascending = state.logical == logical ? !state.ascending : true;
        state.logical = logical;
        applySortState(viewer, table, state, interactionRef, true);
        Debug.log("sortBy logical=" + logical + " ascending=" + state.ascending); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Повторно применяет уже выбранную пользователем сортировку (без смены направления).
     * Нужно после смены коммита: EGit подставляет новый набор {@code FileDiff}, и без
     * повторного {@code setComparator} список снова идёт в штатном порядке.
     */
    private static void applySortState(TableViewer viewer, Table table, SortState state,
        FormTableInteraction[] interactionRef, boolean restoreSelection)
    {
        if (viewer == null || table == null || table.isDisposed() || state == null || state.logical < 0)
            return;
        TableColumn column = columnByLogical(table, state.logical);
        if (column == null || column.isDisposed())
            return;
        String[] savedFiles = restoreSelection ? captureSelectedFileColumnValues(table) : new String[0];
        final int sortLogical = state.logical;
        final boolean ascending = state.ascending;
        viewer.setComparator(new ViewerComparator()
        {
            @Override
            public int compare(Viewer v, Object e1, Object e2)
            {
                int cmp = String.CASE_INSENSITIVE_ORDER.compare(
                    sortKey(e1, sortLogical), sortKey(e2, sortLogical));
                return ascending ? cmp : -cmp;
            }
        });
        table.setSortColumn(column);
        table.setSortDirection(ascending ? SWT.UP : SWT.DOWN);
        if (restoreSelection)
            selectRowsByFileColumnValues(table, savedFiles);
        FormTableInteraction interaction = interactionRef != null ? interactionRef[0] : null;
        if (interaction != null)
            interaction.resyncSelectionTheme();
    }

    private static TableColumn columnByLogical(Table table, int logical)
    {
        if (table == null || table.isDisposed())
            return null;
        for (TableColumn col : table.getColumns())
        {
            if (col == null || col.isDisposed())
                continue;
            Object data = col.getData(COLUMN_LOGICAL_KEY);
            if (data instanceof Integer value && value.intValue() == logical)
                return col;
        }
        return null;
    }

    /** Ключ сортировки — тот же текст, что в колонке / filterTextResolver. */
    private static String sortKey(Object element, int logical)
    {
        Object pathObj = Global.call(element, "getPath"); //$NON-NLS-1$
        String path = pathObj instanceof String s ? s : ""; //$NON-NLS-1$
        return switch (logical)
        {
            case COL_TYPE -> extensionOf(path);
            case COL_PATH -> GetRef.gitPathColumnText(path);
            case COL_STATUS -> statusText(element);
            default -> path;
        };
    }

    private static String[] captureSelectedFileColumnValues(Table table)
    {
        if (table == null || table.isDisposed())
            return new String[0];
        TableItem[] sel = table.getSelection();
        if (sel == null || sel.length == 0)
            return new String[0];
        ArrayList<String> paths = new ArrayList<>(sel.length);
        for (TableItem item : sel)
        {
            if (item == null || item.isDisposed())
                continue;
            String file = captureFileColumnValueFromItem(item);
            if (file != null && !file.isEmpty())
                paths.add(file);
        }
        return paths.toArray(new String[0]);
    }

    private static String captureFileColumnValueFromItem(TableItem item)
    {
        // Материализация VIRTUAL, затем путь из модели (не getText(0) — после reorder индекс
        // визуальной колонки ≠ «Файл»).
        Object data = item.getData();
        String fromModel = fileColumnValueOf(data);
        if (fromModel != null && !fromModel.isEmpty())
            return fromModel;
        String fileCol = item.getText(0);
        return fileCol != null && !fileCol.isEmpty() ? fileCol : null;
    }

    private static void selectRowsByFileColumnValues(Table table, String[] fileColumnValues)
    {
        if (fileColumnValues == null || fileColumnValues.length == 0
            || table == null || table.isDisposed())
            return;
        LinkedHashSet<String> want = new LinkedHashSet<>();
        for (String v : fileColumnValues)
        {
            if (v != null && !v.isEmpty())
                want.add(v);
        }
        if (want.isEmpty())
            return;
        int count = table.getItemCount();
        ArrayList<Integer> indices = new ArrayList<>(want.size());
        for (int i = 0; i < count && indices.size() < want.size(); i++)
        {
            TableItem item = table.getItem(i);
            if (item == null || item.isDisposed())
                continue;
            String col0 = captureFileColumnValueFromItem(item);
            if (col0 != null && want.contains(col0))
                indices.add(Integer.valueOf(i));
        }
        if (indices.isEmpty())
            return;
        int[] idx = new int[indices.size()];
        for (int i = 0; i < indices.size(); i++)
            idx[i] = indices.get(i).intValue();
        table.setSelection(idx);
        table.showSelection();
        TableItem[] selItems = table.getSelection();
        Event sel = new Event();
        sel.type = SWT.Selection;
        sel.widget = table;
        if (selItems.length > 0)
            sel.item = selItems[0];
        table.notifyListeners(SWT.Selection, sel);
    }

    /**
     * После смены коммита EGit заново заполняет таблицу и (при отборе «Все изменения
     * ресурса») выделяет связанные файлы. Сортировку по шапке нужно поставить снова,
     * а первую выделенную строку — показать в видимой области: штатный reveal
     * проигрывает гонке с асинхронной загрузкой diff.
     */
    private static void installCommitSwitchHooks(TableViewer viewer, Table table,
        FormTableInteraction[] interactionRef)
    {
        final Object[] lastInput = { new Object() };
        final boolean[] awaitingEgitSelect = { false };
        viewer.addPostSelectionChangedListener(event ->
        {
            if (table.isDisposed())
                return;
            Object input = viewer.getInput();
            if (input != lastInput[0])
            {
                lastInput[0] = input;
                awaitingEgitSelect[0] = true;
                Debug.logColumnsIfChanged(table, "commitSwitch"); //$NON-NLS-1$
                Object data = table.getData(SORT_STATE_KEY);
                if (data instanceof SortState state)
                    applySortState(viewer, table, state, interactionRef, false);
                scheduleRevealFirstSelected(table);
                return;
            }
            if (awaitingEgitSelect[0] && table.getSelectionCount() > 0)
            {
                awaitingEgitSelect[0] = false;
                scheduleRevealFirstSelected(table);
            }
        });
    }

    private static void scheduleRevealFirstSelected(Table table)
    {
        if (table == null || table.isDisposed())
            return;
        Display display = table.getDisplay();
        Runnable reveal = () -> revealFirstSelectedRow(table);
        display.asyncExec(reveal);
        display.timerExec(50, reveal);
        display.timerExec(200, reveal);
        display.timerExec(600, reveal);
        display.timerExec(1200, reveal);
    }

    private static void revealFirstSelectedRow(Table table)
    {
        if (table == null || table.isDisposed())
            return;
        int[] sel = table.getSelectionIndices();
        if (sel == null || sel.length == 0)
            return;
        int first = sel[0];
        for (int i = 1; i < sel.length; i++)
        {
            if (sel[i] < first)
                first = sel[i];
        }
        if (first < 0 || first >= table.getItemCount())
            return;
        TableItem item = table.getItem(first);
        if (item != null && !item.isDisposed())
            table.showItem(item);
    }

    // -----------------------------------------------------------------------
    // Фильтр + re-parent таблицы
    // -----------------------------------------------------------------------

    private static void installFilterComposite(TableViewer fileViewer, Table table,
        CellLabelProvider origLabelProvider, TableColumn fileCol, TableColumn typeCol, TableColumn pathCol,
        TableColumn statusCol)
    {
        // Структура проверена в tryPatch (historyControlOf) до создания колонок.
        Composite revInfoSplit = table.getParent();
        Composite graphDetailSplit = revInfoSplit.getParent();
        Composite historyControl = graphDetailSplit.getParent();

        // Аргументы Debug.log вычисляются и при выключенном журнале — getLayout() может быть null.
        Debug.log("revInfoSplit=" + revInfoSplit.getClass().getSimpleName()
            + " children=" + childrenStr(revInfoSplit));
        Debug.log("graphDetailSplit=" + graphDetailSplit.getClass().getSimpleName()
            + " layout=" + describe(historyControl.getLayout())
            + " children=" + childrenStr(graphDetailSplit));
        Debug.log("historyControl layout=" + describe(historyControl.getLayout())
            + " children=" + childrenStr(historyControl));

        // --- Новый горизонтальный SashForm: graphDetailSplit | wrapper ---
        SashForm horizontalSplit =
            new SashForm(historyControl, SWT.HORIZONTAL);

        // graphDetailSplit (VERTICAL: graph + revInfoSplit с commitAndDiff) — влево.
        graphDetailSplit.setParent(horizontalSplit);
        graphDetailSplit.setLayoutData(null);

        Debug.log("after graphDetailSplit reparent: historyControl children="
            + childrenStr(historyControl) + " hSplit children=" + childrenStr(horizontalSplit));

        // Wrapper (фильтр + tableStack) — вправо, на всю высоту панели.
        Composite wrapper = new Composite(horizontalSplit, SWT.NONE);
        wrapper.setLayout(new GridLayout(1, false));

        // Фильтр + подсветка (объявляем до SearchBox — callback замыкает на них).
        GitHistoryFileFilter filter = new GitHistoryFileFilter();
        fileViewer.addFilter(filter);

        // setLabelProvider освобождает прежний провайдер (ColumnViewer.internalDisposeLabelProvider,
        // после refresh) — штатный FileDiffLabelProvider уничтожает свой LocalResourceManager вместе
        // с картинками, уже выданными строкам: «Graphic is disposed» при отрисовке (#599).
        // Поэтому обёртка владеет СВОИМ экземпляром, а штатный освобождается, как и положено.
        GitHistoryFileLabelProvider labelProvider =
            new GitHistoryFileLabelProvider(ownFileDiffLabelProvider(origLabelProvider));
        fileViewer.setLabelProvider(labelProvider);

        final FormTableInteraction[] interactionRef = new FormTableInteraction[1];

        // EDT SearchBox: лупа + clear + история (SWT.SEARCH на Win32 лупу не даёт).
        final FilterInputBox[] filterBoxRef = new FilterInputBox[1];
        // Последний реально применённый текст — для FocusOut-догона (SearchBox глотает delayed).
        final String[] lastAppliedFilter = { "" }; //$NON-NLS-1$
        final Runnable[] applyFilterRef = new Runnable[1];
        applyFilterRef[0] = () ->
        {
            FilterInputBox box = filterBoxRef[0];
            if (box == null || box.isDisposed())
                return;
            String text = box.getText();
            if (text == null)
                text = ""; //$NON-NLS-1$
            // Ключ = значение колонки «Файл» (col 0) текущей строки — до перезаполнения.
            String savedFile = captureFileColumnValue(table);
            Debug.log("filterApply savedFile=" + savedFile //$NON-NLS-1$
                + " selIdxBefore=" + (table.isDisposed() ? -2 : table.getSelectionIndex()) //$NON-NLS-1$
                + " filterText=[" + text + "]" //$NON-NLS-1$ //$NON-NLS-2$
                + " lastApplied=[" + lastAppliedFilter[0] + "]"); //$NON-NLS-1$ //$NON-NLS-2$
            filter.setPattern(text);
            labelProvider.setHighlightPattern(text);
            lastAppliedFilter[0] = text;
            // Сброс до refresh: иначе SWT оставляет старый индекс → «другой» файл.
            table.deselectAll();
            fileViewer.setSelection(StructuredSelection.EMPTY);
            refreshWithRedrawOff(fileViewer);
            Debug.log("filterApply afterRefresh itemCount=" //$NON-NLS-1$
                + (table.isDisposed() ? -2 : table.getItemCount())); //$NON-NLS-1$
            // После перезаполнения — строка с тем же значением колонки «Файл».
            if (savedFile != null && !savedFile.isEmpty())
                selectRowByFileColumnValue(table, savedFile);
            // Прежний файл отфильтрован (не нашёлся) — переносим выделение на первую видимую строку.
            FilterInputBoxListNavigation.selectFirstRowIfSelectionLost(table);
            FormTableInteraction interaction = interactionRef[0];
            if (interaction != null)
                interaction.resyncSelectionTheme();
        };
        filterBoxRef[0] = FilterInputBox.forGitHistory(wrapper, () -> applyFilterRef[0].run());
        FilterInputBox filterBox = filterBoxRef[0];
        filterBox.widget().addListener(SWT.Traverse, e ->
        {
            if (e.detail == SWT.TRAVERSE_ESCAPE)
            {
                filterBox.setText(""); //$NON-NLS-1$
                applyFilterRef[0].run();
                e.doit = false;
            }
        });
        // SearchBox.focusLost снимает ValueChangeListener на время displayMessage —
        // отложенный поиск после clear/X теряется. Догоняем расхождение поле ↔ фильтр.
        filterBox.widget().addListener(SWT.FocusOut, e ->
        {
            String text = filterBox.getText();
            if (text == null)
                text = ""; //$NON-NLS-1$
            if (text.equals(lastAppliedFilter[0]))
                return;
            Debug.log("filterFocusOut forceApply field=[" + text //$NON-NLS-1$
                + "] lastApplied=[" + lastAppliedFilter[0] + "]"); //$NON-NLS-1$ //$NON-NLS-2$
            applyFilterRef[0].run();
        });

        Control filterKeys = filterBox.inputControl();
        if (filterKeys == null)
            filterKeys = filterBox.widget();
        FilterInputBoxListNavigation.installTableNavigation(filterKeys, table, null);

        // Эталон: tableStack (null) → columnHost (TableColumnLayout) → table.
        Composite tableStack = new Composite(wrapper, SWT.NONE);
        tableStack.setLayout(null);
        tableStack.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Composite columnHost = new Composite(tableStack, SWT.NONE);
        TableColumnLayout columnLayout = new TableColumnLayout(true);
        columnHost.setLayout(columnLayout);

        table.setParent(columnHost);
        table.setLayoutData(null);

        IDialogSettings columnSettings = dialogSettings();
        int fileWidth = FormTableColumnState.readWidth(columnSettings, KEY_COL_FILE_WIDTH, 300, 1);
        int typeWidth = FormTableColumnState.readWidth(columnSettings, KEY_COL_TYPE_WIDTH, 60, 1);
        int pathWidth = FormTableColumnState.readWidth(columnSettings, KEY_COL_PATH_WIDTH, 250, 1);
        int statusWidth = FormTableColumnState.readWidth(columnSettings, KEY_COL_STATUS_WIDTH, 24, 1);
        columnLayout.setColumnData(fileCol, new ColumnPixelData(fileWidth, true, true));
        columnLayout.setColumnData(typeCol, new ColumnPixelData(typeWidth, true, true));
        columnLayout.setColumnData(pathCol, new ColumnPixelData(pathWidth, true, true));
        columnLayout.setColumnData(statusCol, new ColumnPixelData(statusWidth, true, true));

        FormTableInteraction interaction =
            new FormTableInteraction(table, fileViewer, (item, col) ->
            {
                if (item == null || item.isDisposed() || col < 0)
                    return ""; //$NON-NLS-1$
                String text = item.getText(col);
                return text != null ? text : ""; //$NON-NLS-1$
            });
        interaction.setOwnerDrawColumns(fileCol, typeCol, pathCol, statusCol);
        interaction.setNormalCellBackground((control, item, column) -> column == control.indexOf(statusCol)
            ? labelProvider.statusColors.background(control, item.getText(column)) : null);
        interaction.setColumnReorderEnabled(true);
        // «Статус» — узкая колонка из символов: авто-заполнение её ширину не трогает.
        interaction.setFixedWidthColumns(i -> i == COL_STATUS);
        // Отбор/«Различные значения колонки» работают по ЭЛЕМЕНТУ модели (FileDiff), а не по
        // TableItem — тот же расчёт, что и в GitHistoryFileLabelProvider.update() для колонок
        // «Тип»/«Путь» (там же — только пишется в ViewerCell, а не возвращается строкой). Без
        // этого резолвера FormTableInteraction тихо падал на fallback через
        // fileViewer.getLabelProvider(col): т.к. все 3 колонки — «сырые» TableColumn без
        // TableViewerColumn, JFace для ЛЮБОГО col возвращает один и тот же общий
        // GitHistoryFileLabelProvider, чей однопараметрический getText(element) всегда отдаёт
        // текст колонки «Файл» — отбор/группировка по «Тип»/«Путь» тогда фактически шли по «Файл».
        interaction.setFilterTextResolver((element, col) ->
        {
            if (col == 0)
                return labelProvider.getText(element);
            Object pathObj = Global.call(element, "getPath"); //$NON-NLS-1$
            String path = pathObj instanceof String s ? s : ""; //$NON-NLS-1$
            if (col == 1)
                return extensionOf(path);
            if (col == 2)
                return GetRef.gitPathColumnText(path);
            if (col == 3)
                return statusText(element);
            return ""; //$NON-NLS-1$
        });
        FormTableColumnState.loadOrder(columnSettings, KEY_COL_ORDER, table);
        boolean hasSavedColumnWidths = FormTableColumnState.hasSavedColumnWidths(columnSettings, KEY_COL_FILL_MODE,
            KEY_COL_FILE_WIDTH, KEY_COL_TYPE_WIDTH, KEY_COL_PATH_WIDTH, KEY_COL_STATUS_WIDTH);
        interaction.install(hasSavedColumnWidths);
        interactionRef[0] = interaction;
        ColumnVisibilityMenu visibility = ColumnVisibilityMenu.forTable(table, "GitHistory", interaction) //$NON-NLS-1$
            .refreshOnShow(() -> fileViewer.refresh());
        visibility.add(typeCol, "type", "Тип"); //$NON-NLS-1$ //$NON-NLS-2$
        visibility.add(pathCol, "path", "Путь"); //$NON-NLS-1$ //$NON-NLS-2$
        visibility.add(statusCol, "status", "Статус"); //$NON-NLS-1$ //$NON-NLS-2$
        installColumnSort(fileViewer, table, new TableColumn[] { fileCol, typeCol, pathCol, statusCol },
            interactionRef);
        installCommitSwitchHooks(fileViewer, table, interactionRef);
        table.addDisposeListener(e ->
        {
            boolean fillMode = interaction.isColumnsExactFill();
            FormTableColumnState.saveOrderAndWidths(dialogSettings(), KEY_COL_ORDER, KEY_COL_FILL_MODE, fillMode,
                new String[] { KEY_COL_FILE_WIDTH, KEY_COL_TYPE_WIDTH, KEY_COL_PATH_WIDTH, KEY_COL_STATUS_WIDTH },
                new int[] { fileCol.getWidth(), ColumnVisibilityMenu.savedWidth(typeCol),
                    ColumnVisibilityMenu.savedWidth(pathCol), ColumnVisibilityMenu.savedWidth(statusCol) }, table);
        });

        horizontalSplit.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        IDialogSettings sashSettings = dialogSettings();
        int leftW = FormTableColumnState.readWidth(sashSettings, KEY_SASH_LEFT, 50, 1);
        int rightW = FormTableColumnState.readWidth(sashSettings, KEY_SASH_RIGHT, 50, 1);
        Debug.log("sashLoad left=" + leftW + " right=" + rightW); //$NON-NLS-1$ //$NON-NLS-2$
        horizontalSplit.setWeights(new int[] { leftW, rightW });
        installSashWeightPersistence(horizontalSplit);

        Debug.log("before layout: hSplit=" + horizontalSplit
            + " visible=" + horizontalSplit.getVisible()
            + " hSplit.children=" + childrenStr(horizontalSplit)
            + " hSplit.bounds=" + horizontalSplit.getBounds());
        Debug.log("graphDetailSplit in hSplit: visible=" + graphDetailSplit.getVisible()
            + " bounds=" + graphDetailSplit.getBounds()
            + " childCount=" + graphDetailSplit.getChildren().length);
        Debug.log("wrapper in hSplit: visible=" + wrapper.getVisible()
            + " bounds=" + wrapper.getBounds());

        historyControl.layout(true, true);
        historyControl.redraw();

        Debug.log("after layout: hSplit.bounds=" + horizontalSplit.getBounds()
            + " hSplit.visible=" + horizontalSplit.getVisible()
            + " weights=" + java.util.Arrays.toString(horizontalSplit.getWeights())); //$NON-NLS-1$
        Debug.log("graphDetailSplit bounds=" + graphDetailSplit.getBounds()
            + " visible=" + graphDetailSplit.getVisible());
        Debug.log("wrapper bounds=" + wrapper.getBounds()
            + " visible=" + wrapper.getVisible());
        Debug.log("historyControl bounds=" + historyControl.getBounds()
            + " children=" + childrenStr(historyControl));

        table.setData(PATCHED_KEY, Boolean.TRUE);
    }

    /**
     * Значение колонки «Файл» (индекс 0) у текущей выделенной строки.
     * Для VIRTUAL сначала материализуем item ({@code getData}), затем {@code getText(0)}.
     */
    private static String captureFileColumnValue(Table table)
    {
        if (table == null || table.isDisposed())
            return null;
        int idx = table.getSelectionIndex();
        if (idx < 0)
            return null;
        TableItem item = table.getItem(idx);
        if (item == null || item.isDisposed())
            return null;
        // Материализация VIRTUAL → текст колонки 0 = FileDiff.getPath().
        return captureFileColumnValueFromItem(item);
    }

    /** Текст колонки «Файл» для элемента ({@code FileDiff.getPath()}). */
    private static String fileColumnValueOf(Object fileDiff)
    {
        Object pathObj = Global.call(fileDiff, "getPath"); //$NON-NLS-1$
        return pathObj instanceof String s && !s.isEmpty() ? s : null;
    }

    /**
     * После перезаполнения списка: найти строку с тем же значением колонки «Файл»
     * и сделать её текущей. Без {@link TableViewer#setSelection} (VIRTUAL+hashlookup
     * сбрасывает выделение) — только SWT-таблица + событие Selection.
     */
    private static void selectRowByFileColumnValue(Table table, String fileColumnValue)
    {
        if (fileColumnValue == null || fileColumnValue.isEmpty()
            || table == null || table.isDisposed())
            return;
        int count = table.getItemCount();
        int found = -1;
        for (int i = 0; i < count; i++)
        {
            TableItem item = table.getItem(i);
            if (item == null || item.isDisposed())
                continue;
            Object data = item.getData();
            String col0 = item.getText(0);
            if (col0 == null || col0.isEmpty())
                col0 = fileColumnValueOf(data);
            if (fileColumnValue.equals(col0))
            {
                found = i;
                break;
            }
        }
        if (found < 0)
        {
            Debug.log("selectRowByFileColumnValue MISS file=" + fileColumnValue //$NON-NLS-1$
                + " itemCount=" + count); //$NON-NLS-1$
            return;
        }
        table.setSelection(found);
        table.showSelection();
        TableItem[] selItems = table.getSelection();
        Event sel = new Event();
        sel.type = SWT.Selection;
        sel.widget = table;
        if (selItems.length > 0)
            sel.item = selItems[0];
        table.notifyListeners(SWT.Selection, sel);
        int gotIdx = table.getSelectionIndex();
        String gotFile = gotIdx >= 0 ? captureFileColumnValue(table) : null;
        Debug.log("selectRowByFileColumnValue OK file=" + fileColumnValue //$NON-NLS-1$
            + " wantIdx=" + found //$NON-NLS-1$
            + " idx=" + gotIdx //$NON-NLS-1$
            + " gotFile=" + gotFile //$NON-NLS-1$
            + " match=" + fileColumnValue.equals(gotFile)); //$NON-NLS-1$
    }

    /** Второстепенные данные — сохраняем при закрытии/пересоздании панели, не живьём на резайз. */
    private static void installSashWeightPersistence(SashForm sashForm)
    {
        sashForm.addDisposeListener(e ->
        {
            int[] w = sashForm.getWeights();
            if (w.length == 2 && w[0] > 0 && w[1] > 0)
            {
                IDialogSettings settings = dialogSettings();
                settings.put(KEY_SASH_LEFT, w[0]);
                settings.put(KEY_SASH_RIGHT, w[1]);
                Debug.log("sashSave left=" + w[0] + " right=" + w[1]); //$NON-NLS-1$ //$NON-NLS-2$
            }
        });
    }

    private static void refreshWithRedrawOff(TableViewer viewer)
    {
        Table table = viewer.getTable();
        if (table == null || table.isDisposed())
            return;
        table.setRedraw(false);
        try
        {
            viewer.refresh();
        }
        finally
        {
            table.setRedraw(true);
        }
    }

    // -----------------------------------------------------------------------
    // Склейка «Путь + ; + Файл» для фильтра
    // -----------------------------------------------------------------------

    private static String matchText(Object element)
    {
        Object pathObj = Global.call(element, "getPath"); //$NON-NLS-1$
        if (!(pathObj instanceof String path) || path.isEmpty())
            return ""; //$NON-NLS-1$
        String fullName = GetRef.resolveFullNameOrNull(path);
        return (fullName != null ? fullName : "") + ";" + path; //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String fileNameOf(String path)
    {
        int idx = path.lastIndexOf('/');
        return idx >= 0 ? path.substring(idx + 1) : path;
    }

    /** Расширение файла (без точки) по пути; пусто, если точки нет. */
    private static String extensionOf(String path)
    {
        String name = fileNameOf(path);
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1) : ""; //$NON-NLS-1$
    }

    /**
     * Текст статуса по {@code FileDiff.getChange()} ({@code org.eclipse.jgit.diff.DiffEntry.ChangeType} —
     * получен рефлексией, как и остальные поля {@code FileDiff}, без прямой compile-зависимости от
     * внутреннего API egit-ui).
     */
    private static String statusText(Object fileDiff)
    {
        Object change = Global.call(fileDiff, "getChange"); //$NON-NLS-1$
        if (change == null)
            return ""; //$NON-NLS-1$
        return switch (change.toString())
        {
            case "ADD", "COPY" -> ChangeStatusColors.ADDED; //$NON-NLS-1$ //$NON-NLS-2$
            case "DELETE" -> ChangeStatusColors.REMOVED; //$NON-NLS-1$
            case "RENAME" -> ChangeStatusColors.RENAMED; //$NON-NLS-1$
            default -> ""; //$NON-NLS-1$
        };
    }

    // -----------------------------------------------------------------------
    // ViewerFilter
    // -----------------------------------------------------------------------

    private static final class GitHistoryFileFilter extends ViewerFilter
    {
        private SmartMatcher matcher = new SmartMatcher(""); //$NON-NLS-1$

        void setPattern(String pattern)
        {
            matcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
        }

        boolean isEmpty()
        {
            return matcher.isEmpty;
        }

        @Override
        public boolean select(org.eclipse.jface.viewers.Viewer viewer,
            Object parentElement, Object element)
        {
            if (matcher.isEmpty)
                return true;
            String text = matchText(element);
            return !text.isEmpty() && matcher.matches(text);
        }
    }

    // -----------------------------------------------------------------------
    // Multi-column CellLabelProvider + подсветка
    // -----------------------------------------------------------------------

    /**
     * Multi-column label provider: column 0 — оригинальный
     * {@code FileDiffLabelProvider} (иконки, dimmed foreground, tooltip rename),
     * column 1 — расширение, column 2 — {@link GetRef#gitPathColumnText},
     * column 3 — статус. Подсветка совпадений {@link SmartMatchHighlight}
     * только в колонках «Файл»/«Тип»/«Путь» (не в «Статус»).
     */
    private static final class GitHistoryFileLabelProvider
        extends StyledCellLabelProvider
        implements SmartLabelHighlight, ILabelProvider
    {
        private final CellLabelProvider origProvider;
        private SmartMatcher highlightMatcher = new SmartMatcher(""); //$NON-NLS-1$
        private final ChangeStatusColors statusColors = new ChangeStatusColors();
        private final LocalResourceManager dimmedColors = new LocalResourceManager(JFaceResources.getResources());

        GitHistoryFileLabelProvider(CellLabelProvider origProvider)
        {
            super(COLORS_ON_SELECTION);
            this.origProvider = origProvider;
        }

        @Override
        public void initialize(ColumnViewer viewer, ViewerColumn column)
        {
            super.initialize(viewer, column);
            if (origProvider != null)
                Global.invoke(origProvider, "initialize", viewer, column); //$NON-NLS-1$
        }

        @Override
        public void setHighlightPattern(String pattern)
        {
            highlightMatcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
        }

        @Override
        public void update(ViewerCell cell)
        {
            if (cell == null || ColumnVisibilityMenu.isHidden(cell))
                return;
            int col = cell.getColumnIndex();
            if (col == 0 && origProvider != null)
            {
                origProvider.update(cell);
            }
            else if (col == 1)
            {
                Object element = cell.getElement();
                Object pathObj = Global.call(element, "getPath"); //$NON-NLS-1$
                String path = pathObj instanceof String s ? s : ""; //$NON-NLS-1$
                cell.setText(extensionOf(path));
                copyFileColumnStyle(cell, element);
            }
            else if (col == 2)
            {
                Object element = cell.getElement();
                Object pathObj = Global.call(element, "getPath"); //$NON-NLS-1$
                String path = pathObj instanceof String s ? s : ""; //$NON-NLS-1$
                cell.setText(GetRef.gitPathColumnText(path));
                // Как у штатной колонки «Файл»: dimmed foreground для unmarked FileDiff.
                copyFileColumnStyle(cell, element);
            }
            else if (col == 3)
            {
                Object element = cell.getElement();
                String status = statusText(element);
                cell.setText(status);
                copyFileColumnStyle(cell, element);
            }

            applyDimmedForeground(cell);

            // Всегда вызываем appendMatchRanges — иначе при очистке фильтра
            // старые StyleRange (SWT переиспользует TableItem) остаются висеть.
            // В «Статус» (col 3) подсветку не делаем: там фиксированные метки, не текст фильтра.
            String text = cell.getText();
            List<SmartMatcher.HighlightRange> ranges = col != 3
                && !highlightMatcher.isEmpty
                && text != null && !text.isEmpty()
                && highlightMatcher.matches(matchText(cell.getElement()))
                    ? highlightMatcher.getHighlightRanges(text)
                    : List.of();
            SmartMatchHighlight.appendMatchRanges(cell, ranges);
            if (col == 3)
                statusColors.apply(cell);
        }

        /**
         * FileDiffLabelProvider.getForeground возвращает цвет только для непомеченных файлов.
         * В тёмной теме оставляем 60% обычного текста и 40% фона: сильнее приглушаем
         * непомеченные файлы, сохраняя более светлый цвет, чем штатный тёмно-серый.
         */
        private void applyDimmedForeground(ViewerCell cell)
        {
            Control control = cell.getControl();
            Color source = origProvider instanceof ColumnLabelProvider clp
                ? clp.getForeground(cell.getElement()) : null;
            boolean dark = ListSelectionThemeColors.isDarkList(control);
            if (dark && source != null)
            {
                RGB foreground = control.getForeground().getRGB();
                RGB background = ListSelectionThemeColors.listBackgroundRgb(control);
                RGB target = new RGB(
                    (foreground.red * 3 + background.red * 2) / 5,
                    (foreground.green * 3 + background.green * 2) / 5,
                    (foreground.blue * 3 + background.blue * 2) / 5);
                cell.setForeground(dimmedColors.createColor(target));
            }
        }

        /** Копирует foreground/background/font штатного {@code FileDiffLabelProvider}. */
        private void copyFileColumnStyle(ViewerCell cell, Object element)
        {
            if (origProvider instanceof ColumnLabelProvider clp)
            {
                cell.setForeground(clp.getForeground(element));
                cell.setBackground(clp.getBackground(element));
                cell.setFont(clp.getFont(element));
                return;
            }
            Object fg = Global.invoke(origProvider, "getForeground", element); //$NON-NLS-1$
            cell.setForeground(fg instanceof Color c ? c : null);
            Object bg = Global.invoke(origProvider, "getBackground", element); //$NON-NLS-1$
            cell.setBackground(bg instanceof Color c ? c : null);
        }

        @Override
        public String getText(Object element)
        {
            if (origProvider instanceof ILabelProvider ilp)
                return ilp.getText(element);
            Object text = Global.invoke(origProvider, "getText", element); //$NON-NLS-1$
            return text instanceof String s ? s : ""; //$NON-NLS-1$
        }

        @Override
        public Image getImage(Object element)
        {
            if (origProvider instanceof ILabelProvider ilp)
                return ilp.getImage(element);
            Object img = Global.invoke(origProvider, "getImage", element); //$NON-NLS-1$
            return img instanceof Image i ? i : null;
        }

        @Override
        public String getToolTipText(Object element)
        {
            Object tip = Global.invoke(origProvider, "getToolTipText", element); //$NON-NLS-1$
            return tip instanceof String s ? s : null;
        }

        @Override
        public void addListener(ILabelProviderListener listener)
        {
            if (origProvider instanceof ILabelProvider ilp)
                ilp.addListener(listener);
        }

        @Override
        public void removeListener(ILabelProviderListener listener)
        {
            if (origProvider instanceof ILabelProvider ilp)
                ilp.removeListener(listener);
        }

        @Override
        public boolean isLabelProperty(Object element, String property)
        {
            if (origProvider instanceof ILabelProvider ilp)
                return ilp.isLabelProperty(element, property);
            return false;
        }

        @Override
        public void dispose()
        {
            super.dispose();
            dimmedColors.dispose();
            statusColors.dispose();
            if (origProvider != null)
                origProvider.dispose();
        }
    }

    // -----------------------------------------------------------------------
    // Логи
    // -----------------------------------------------------------------------

    private static String childrenStr(Composite c)
    {
        if (c == null || c.isDisposed())
            return "null"; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder("["); //$NON-NLS-1$
        for (int i = 0; i < c.getChildren().length; i++)
        {
            if (i > 0)
                sb.append(", "); //$NON-NLS-1$
            org.eclipse.swt.widgets.Control ch = c.getChildren()[i];
            sb.append(ch.getClass().getSimpleName());
            sb.append(ch.getVisible() ? "(vis)" : "(hid)"); //$NON-NLS-1$ //$NON-NLS-2$
            sb.append(ch.getBounds());
        }
        return sb.append("]").toString(); //$NON-NLS-1$
    }

    // -----------------------------------------------------------------------
    // История запросов в поле «Найти» (FindToolbar)
    // -----------------------------------------------------------------------

    /**
     * Панель поиска создаётся при первом показе и пересоздаётся при скрытии
     * ({@code HistorySearchBar.isDynamic()}). Ctrl+↓ — через {@code Display.addFilter}:
     * у {@code FindToolbar} свой {@code KeyListener} на голую стрелку вниз.
     * Кнопка ▾ живёт в той же колонке, что и поле ({@code [поле][▾]|тулбар}),
     * иначе третья колонка GridLayout обрезается шириной CoolBar.
     * Смена активной части (клик в редакторе) вызывает {@code updateActionBars}
     * и пересоздание dynamic-вклада — патч повторяем с задержкой.
     */
    private static void installSearchHistory(Display display)
    {
        if (display == null || display.isDisposed())
            return;

        Listener appear = event ->
        {
            if (!(event.widget instanceof Control control) || control.isDisposed())
                return;
            Composite toolbar = locateFindToolbar(control);
            if (toolbar != null)
                tryPatchFindToolbar(toolbar);
        };
        display.addFilter(SWT.Show, appear);
        display.addFilter(SWT.Activate, appear);

        display.addFilter(SWT.KeyDown, event ->
        {
            if (!(event.widget instanceof Text text) || text.isDisposed())
                return;
            if (!Boolean.TRUE.equals(text.getData(SEARCH_HISTORY_PATCHED_KEY)))
                return;
            if (event.keyCode != SWT.ARROW_DOWN || (event.stateMask & SWT.CTRL) == 0)
                return;
            event.doit = false;
            FilterHistoryUi.openPopup(text, text, SEARCH_HISTORY_SCOPE_ID);
        });

        IWorkbench wb = PlatformUI.getWorkbench();
        if (wb == null)
            return;
        for (IWorkbenchWindow window : wb.getWorkbenchWindows())
            hookSearchHistoryWindow(window);
        wb.addWindowListener(new org.eclipse.ui.IWindowListener()
        {
            @Override public void windowOpened(IWorkbenchWindow w) { hookSearchHistoryWindow(w); }
            @Override public void windowActivated(IWorkbenchWindow w) {}
            @Override public void windowDeactivated(IWorkbenchWindow w) {}
            @Override public void windowClosed(IWorkbenchWindow w)
            {
                if (w != null)
                    searchHistoryWindows.remove(w);
            }
        });
    }

    private static void hookSearchHistoryWindow(IWorkbenchWindow window)
    {
        if (window == null || !searchHistoryWindows.add(window))
            return;
        Shell shell = window.getShell();
        if (shell != null && !shell.isDisposed())
            scanFindToolbar(shell);
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partActivated(IWorkbenchPartReference ref) { scheduleFindToolbarRescan(); }
            @Override public void partDeactivated(IWorkbenchPartReference ref) { scheduleFindToolbarRescan(); }
            @Override public void partBroughtToTop(IWorkbenchPartReference ref) { scheduleFindToolbarRescan(); }
            @Override public void partVisible(IWorkbenchPartReference ref) { scheduleFindToolbarRescan(); }
            @Override public void partOpened(IWorkbenchPartReference ref) { scheduleFindToolbarRescan(); }
            @Override public void partClosed(IWorkbenchPartReference r) {}
            @Override public void partHidden(IWorkbenchPartReference r) {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        });
    }

    /**
     * {@code HistorySearchBar.isDynamic()} — после {@code updateActionBars}
     * createControl ещё не успел вернуть новый FindToolbar.
     */
    private static void scheduleFindToolbarRescan()
    {
        int gen = ++findToolbarRescanGen;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(50, () ->
        {
            if (gen == findToolbarRescanGen)
                rescanFindToolbars();
        });
        display.timerExec(200, () ->
        {
            if (gen == findToolbarRescanGen)
                rescanFindToolbars();
        });
    }

    private static void rescanFindToolbars()
    {
        IWorkbench wb = PlatformUI.getWorkbench();
        if (wb == null)
            return;
        for (IWorkbenchWindow window : wb.getWorkbenchWindows())
        {
            if (window == null)
                continue;
            for (IWorkbenchPage page : window.getPages())
            {
                for (IViewReference ref : page.getViewReferences())
                {
                    IViewPart view = ref.getView(false);
                    if (isHistoryView(view))
                        tryPatchFindFromView(view);
                }
            }
        }
    }

    private static void tryPatchFindFromView(IViewPart view)
    {
        if (view == null)
            return;
        try
        {
            Object historyPage = Global.call(view, "getHistoryPage"); //$NON-NLS-1$
            Object searchBar = historyPage != null ? Global.getField(historyPage, "searchBar") : null; //$NON-NLS-1$
            Object toolbar = searchBar != null ? Global.getField(searchBar, "toolbar") : null; //$NON-NLS-1$
            if (toolbar instanceof Composite findToolbar && !findToolbar.isDisposed())
                tryPatchFindToolbar(findToolbar);
        }
        catch (Exception ignored)
        {
            // страница ещё не создана
        }
        try
        {
            Object bars = view.getViewSite().getActionBars();
            Object manager = Global.call(bars, "getToolBarManager"); //$NON-NLS-1$
            Object control = Global.call(manager, "getControl"); //$NON-NLS-1$
            if (control instanceof Control root && !root.isDisposed())
                scanFindToolbar(root);
        }
        catch (Exception ignored)
        {
            // тулбар ещё не создан
        }
    }

    private static void scanFindToolbar(Control root)
    {
        if (root == null || root.isDisposed())
            return;
        if (isFindToolbar(root))
            tryPatchFindToolbar((Composite) root);
        if (root instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
                scanFindToolbar(child);
        }
    }

    private static Composite findFindToolbar(Control start)
    {
        for (Control current = start; current != null; current = current.getParent())
        {
            if (isFindToolbar(current))
                return (Composite) current;
        }
        return null;
    }

    /**
     * Show/Activate часто приходит на родительский {@code ToolBar} после
     * {@code isDynamic()} recreate — вверх по родителям FindToolbar не видно.
     */
    private static Composite locateFindToolbar(Control start)
    {
        Composite found = findFindToolbar(start);
        if (found != null)
            return found;
        if (start instanceof ToolBar || start.getClass().getSimpleName().contains("CoolBar"))
            return findFindToolbarInTree(start, 0);
        return null;
    }

    private static Composite findFindToolbarInTree(Control root, int depth)
    {
        if (root == null || root.isDisposed() || depth > 4)
            return null;
        if (isFindToolbar(root))
            return (Composite) root;
        if (root instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
            {
                Composite found = findFindToolbarInTree(child, depth + 1);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static boolean isFindToolbar(Control control)
    {
        return control instanceof Composite
            && FIND_TOOLBAR_CLASS.equals(control.getClass().getName());
    }

    private static void tryPatchFindToolbar(Composite findToolbar)
    {
        if (findToolbar == null || findToolbar.isDisposed())
            return;
        Object field = Global.getField(findToolbar, "patternField"); //$NON-NLS-1$
        if (!(field instanceof Text text) || text.isDisposed())
            return;

        if (!Boolean.TRUE.equals(text.getData(SEARCH_HISTORY_PATCHED_KEY)))
        {
            text.setData(SEARCH_HISTORY_PATCHED_KEY, Boolean.TRUE);
            FilterHistoryUi.wireKeyboard(text, SEARCH_HISTORY_SCOPE_ID);
            text.addListener(SWT.DefaultSelection, e ->
            {
                if (e.detail == SWT.ICON_CANCEL)
                    return;
                FilterHistoryStore.remember(SEARCH_HISTORY_SCOPE_ID, text.getText());
            });
        }

        Composite wrap = wrapOf(text);
        if (wrap != null)
        {
            if (!hasHistoryLabel(wrap))
                restoreHistoryButton(wrap, text);
            findToolbar.layout(true, true);
            Composite parent = findToolbar.getParent();
            if (parent != null && !parent.isDisposed())
                parent.layout(true, true);
            return;
        }
        if (text.getParent() != findToolbar)
            return;
        if (Boolean.TRUE.equals(text.getData(SEARCH_HISTORY_WRAP_KEY)))
            return;
        wrapPatternField(text, findToolbar);
    }

    private static Composite wrapOf(Text text)
    {
        Composite parent = text.getParent();
        if (parent == null || parent.isDisposed())
            return null;
        if (Boolean.TRUE.equals(parent.getData(SEARCH_HISTORY_WRAP_KEY)))
            return parent;
        return null;
    }

    private static boolean hasHistoryLabel(Composite wrap)
    {
        if (wrap == null || wrap.isDisposed())
            return false;
        for (Control child : wrap.getChildren())
        {
            if (child instanceof Label && !child.isDisposed())
                return true;
            if (child instanceof Composite composite)
            {
                for (Control nested : composite.getChildren())
                {
                    if (nested instanceof Label && !nested.isDisposed())
                        return true;
                }
            }
        }
        return false;
    }

    private static void restoreHistoryButton(Composite wrap, Text text)
    {
        Composite buttonsRow = null;
        for (Control child : wrap.getChildren())
        {
            if (child instanceof Composite composite && child != text)
            {
                buttonsRow = composite;
                break;
            }
        }
        if (buttonsRow == null)
            buttonsRow = FilterHistoryUi.createButtonsRow(wrap);
        FilterHistoryUi.addHistoryButton(buttonsRow, text, SEARCH_HISTORY_SCOPE_ID,
            SEARCH_HISTORY_BUTTON_TOOLTIP + Global.pluginSignForTooltip());
    }

    /**
     * Ряд {@code [поле][▾]} занимает первую колонку FindToolbar — штатный
     * {@code GridLayout} на 2 колонки не трогаем (CoolBar считает ширину
     * вклада до нашего патча и обрезает лишнюю колонку).
     */
    private static void wrapPatternField(Text text, Composite findToolbar)
    {
        text.setData(SEARCH_HISTORY_WRAP_KEY, Boolean.TRUE);
        Control after = siblingAfter(text);
        Object layoutData = text.getLayoutData();

        Composite row = new Composite(findToolbar, SWT.NONE);
        row.setData(SEARCH_HISTORY_WRAP_KEY, Boolean.TRUE);
        GridLayout rowLayout = new GridLayout(1, false);
        rowLayout.marginWidth = 0;
        rowLayout.marginHeight = 0;
        rowLayout.horizontalSpacing = 2;
        row.setLayout(rowLayout);
        if (layoutData != null)
            row.setLayoutData(layoutData);
        else
            row.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        text.setParent(row);
        text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        if (after != null && !after.isDisposed())
            row.moveAbove(after);

        Composite buttonsRow = FilterHistoryUi.createButtonsRow(row);
        FilterHistoryUi.addHistoryButton(buttonsRow, text, SEARCH_HISTORY_SCOPE_ID,
            SEARCH_HISTORY_BUTTON_TOOLTIP + Global.pluginSignForTooltip());
        findToolbar.layout(true, true);
        Composite parent = findToolbar.getParent();
        if (parent != null && !parent.isDisposed())
            parent.layout(true, true);
    }

    private static Control siblingAfter(Control control)
    {
        Composite parent = control.getParent();
        if (parent == null || parent.isDisposed())
            return null;
        Control[] children = parent.getChildren();
        for (int i = 0; i < children.length; i++)
        {
            if (children[i] == control)
                return i + 1 < children.length ? children[i + 1] : null;
        }
        return null;
    }

    private static IDialogSettings dialogSettings()
    {
        IDialogSettings top = Activator.getDefault().getDialogSettings();
        IDialogSettings section = top.getSection(SETTINGS_SECTION);
        if (section == null)
            section = top.addNewSection(SETTINGS_SECTION);
        return section;
    }

    private static final class Debug
    {
        private static final String TAG = "GitHistoryFileColumns"; //$NON-NLS-1$

        /** Структура окна уже записана для этой таблицы (не повторять на каждой попытке). */
        static final String STRUCTURE_LOGGED_KEY = "tormozit.gitHistoryStructureLogged"; //$NON-NLS-1$

        /** Число колонок таблицы на момент последней записи — журнал только при изменении. */
        private static final String COLUMN_COUNT_LOGGED_KEY = "tormozit.gitHistoryColumnCountLogged"; //$NON-NLS-1$

        private Debug() {}

        static boolean isEnabled()
        {
            return Global.isLogEnabled();
        }

        static void log(String msg)
        {
            if (isEnabled())
                Global.log(TAG, msg);
        }

        /**
         * Колонки таблицы в журнал, только если их число изменилось с прошлой записи (#599: у
         * пользователя десятки узких колонок с картинкой в шапке — чьи и когда появляются).
         */
        static void logColumnsIfChanged(Table table, String where)
        {
            if (!isEnabled() || table == null || table.isDisposed())
                return;
            int count = table.getColumnCount();
            Object logged = table.getData(COLUMN_COUNT_LOGGED_KEY);
            if (logged instanceof Integer i && i.intValue() == count)
                return;
            table.setData(COLUMN_COUNT_LOGGED_KEY, Integer.valueOf(count));
            log((count > 4 ? "[!] " : "") + "columns " + where + " table=" + System.identityHashCode(table) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                + " was=" + logged + " " + columnsSnapshot(table)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** {@code n=<число> [текст|img|ширина|L<логический номер нашей колонки>] …} в порядке показа. */
        static String columnsSnapshot(Table table)
        {
            TableColumn[] cols = table.getColumns();
            StringBuilder sb = new StringBuilder("n=").append(cols.length); //$NON-NLS-1$
            int[] order = table.getColumnOrder();
            int shown = Math.min(order.length, 12);
            for (int k = 0; k < shown; k++)
            {
                TableColumn c = cols[order[k]];
                sb.append(" [").append(order[k]).append(':').append(c.getText()); //$NON-NLS-1$
                if (c.getImage() != null)
                    sb.append("|img"); //$NON-NLS-1$
                sb.append('|').append(c.getWidth());
                Object logical = c.getData(COLUMN_LOGICAL_KEY);
                if (logical != null)
                    sb.append("|L").append(logical); //$NON-NLS-1$
                sb.append(']');
            }
            if (order.length > shown)
                sb.append(" …"); //$NON-NLS-1$
            return sb.toString();
        }

        /** Классы и layout родителей таблицы до 4 уровней — сверка устройства окна в версии EDT пользователя. */
        static String parentChain(Control control)
        {
            StringBuilder sb = new StringBuilder();
            Composite p = control.getParent();
            for (int i = 0; i < 4 && p != null; i++, p = p.getParent())
            {
                if (i > 0)
                    sb.append(" < "); //$NON-NLS-1$
                sb.append(p.getClass().getSimpleName()).append('/').append(describe(p.getLayout()))
                    .append("#").append(p.getChildren().length); //$NON-NLS-1$
            }
            return sb.toString();
        }

        static String bundleVersion(Object o)
        {
            org.osgi.framework.Bundle b = org.osgi.framework.FrameworkUtil.getBundle(o.getClass());
            return b != null ? b.getSymbolicName() + "_" + b.getVersion() : "?"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Исключение и первые кадры стека (свои и штатные) — одной строкой. */
        static String shortStack(Throwable t)
        {
            StringBuilder sb = new StringBuilder(String.valueOf(t));
            StackTraceElement[] st = t.getStackTrace();
            for (int i = 0; i < Math.min(st.length, 6); i++)
                sb.append(" @ ").append(st[i]); //$NON-NLS-1$
            return sb.toString();
        }
    }
}
