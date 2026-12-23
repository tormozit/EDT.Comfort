package tormozit;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuCreator;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com._1c.g5.v8.dt.common.ui.controls.search.SearchBox;
import com._1c.g5.v8.dt.platform.doc.IFullTextSearchResult;
import com._1c.g5.v8.dt.platform.doc.IFullTextSearchResults;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPage;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPageKind;
import com._1c.g5.v8.dt.platform.doc.PlatformDocProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTree;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNode;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeId;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeShortId;
import com._1c.g5.v8.dt.platform.services.core.runtimes.IRuntimeInstallationManager;
import com._1c.g5.v8.dt.platform.services.model.RuntimeInstallation;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.wiring.ServiceAccess;
import com._1c.g5.wiring.ServiceProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Доработки панели «Синтакс-помощник» ({@code SyntaxAssistView} бандла
 * {@code com._1c.g5.v8.dt.bsl.ui}).
 *
 * <p><b>1. Фильтр «Содержание».</b> Многословный фильтр ({@link SmartMatcher}, плоское И по
 * словам) с раскраской совпадений.
 *
 * <p>Штатное поведение (декомпиляция {@code SyntaxAssistContentsPanel}): поле поиска — уже
 * {@link SearchBox} ({@code ContextSearchBox}), но матчинг делает
 * {@code ContentsViewerFilter} через регэксп с подстановками {@code *}/{@code ?}; история —
 * голый {@code InMemorySearchHistory} (теряется при закрытии EDT); поиск стартует от
 * 2 символов. Штатный фильтр ищет подстроку ещё и в тексте справки узла — наш фильтр,
 * как во всех остальных местах плагина, матчит по видимой подписи узла.
 *
 * <p>Что делает эта часть. Штатный {@code ContentsViewerFilter} НЕ трогается — он всегда висит на
 * дереве, но без {@code setSearchString} остаётся в состоянии «any» и всё пропускает; вместо
 * него добавляется свой {@link ViewerFilter}. Тяжёлый обход дерева (дерево справки большое)
 * выполняется ВНЕ UI-потока: фоновый {@link Job} идёт от корня по
 * {@code PlatformDocTreeNode.getChildren()} (чистые данные, как у штатного content provider'а)
 * с подписями через штатный label provider ({@code getText()} = {@code node.getName(lang)},
 * без SWT), строит множество видимых узлов (совпавшие + все их предки до корня); по готовности
 * множество атомарно подменяется в фильтре, и только тогда UI-поток делает refresh и раскрытие.
 * {@code select()} — только lookup в готовом множестве, O(1). Пока новый запрос считается,
 * дерево остаётся на предыдущем результате; повторный ввод отменяет текущий job (дебаунс 150 мс).
 * Смена версии/языка справки (change listener {@code ContentsStore}) переперезапускает расчёт
 * для активного текста; результат устаревшего job отбрасывается по номеру поколения и тождеству
 * input'а. Раскраска вхождений — {@link SmartOutlineLabelProvider} поверх штатного плоского
 * label provider'а в обёртке {@link SelectionAwareStyledCellLabelProvider}
 * ({@code COLORS_ON_SELECTION}, иначе цвет пропадает на выделенной строке). Раскрытие дерева —
 * как в штатном {@code search(String)}: {@code refresh()}, отмена и перезапуск штатного же
 * {@code expandManager} ({@code asyncExpandAll}/{@code asyncCollapseAll}); приватный флаг
 * {@code notChangeExpandManagerSelection} вокруг refresh не воспроизводится (влияет только на
 * запоминание выделения между асинхронными раскрытиями). {@code SearchBox} получает
 * персистентную историю ({@link FilterInputBox#attachHistory} /
 * {@link FilterInputBox.Scope#SYNTAX_CONTENTS}) и порог длины запроса 0; клавиши навигации из
 * поля пробрасываются в дерево ({@link FilterInputBoxListNavigation#installTreeNavigation}:
 * стрелки/PageUp/PageDown двигают выделение дерева, Enter открывает страницу как двойной
 * щелчок, Ctrl+↓ — история).
 *
 * <p><b>2. Стиль ссылок страницы «Поиск» ({@link LinkStyle}).</b> Подчёркивание
 * ссылок-результатов — только при наведении, как у заголовков страниц самого EDT
 * ({@code a.title-link} в {@code css/view.css}).
 *
 * <p><b>3. История поиска страницы «Поиск» ({@link SearchHistory}).</b> Поле
 * полнотекстового поиска получает персистентную историю вместо штатной
 * {@code InMemorySearchHistory} — переживает закрытие панели и перезапуск EDT.
 *
 * <p><b>4. Состояние закрытой панели ({@link NavigationState}).</b> В пределах
 * текущего сеанса EDT восстанавливаются статья, ветвящаяся история переходов,
 * вкладка навигации, результаты поиска и позиция дерева содержания.
 */
public final class SyntaxAssistHook implements IStartup
{
    private static final String TAG = "SyntaxAssistHook"; //$NON-NLS-1$

    private static final String VIEW_ID = "com._1c.g5.v8.dt.bsl.ui.view.BslInfoView"; //$NON-NLS-1$

    private static final String PATCHED_KEY = "tormozit.syntaxAssistContentsFilterPatched"; //$NON-NLS-1$

    private static final String COPY_WIRED_KEY = "tormozit.syntaxAssistContentsCopyWired"; //$NON-NLS-1$

    private static final String COPY_LOG = "syntax-assist-contents-copy"; //$NON-NLS-1$

    private static final int MAX_ATTEMPTS = 40;

    private static final int RETRY_MS = 100;

    /** Дебаунс набора текста перед запуском фонового обхода дерева. */
    private static final int SEARCH_DEBOUNCE_MS = 150;

    /** Как в штатном search(String): шаг порции асинхронного раскрытия/сворачивания. */
    private static final int EXPAND_STEP = 100;

    static void installSearchResultOrder()
    {
        System.getProperties().put(SearchResultOrder.CALLBACK, (Function<Object[], Object>)SearchResultOrder::promote);
    }

    static void uninstallSearchResultOrder()
    {
        System.getProperties().remove(SearchResultOrder.CALLBACK);
        SearchResultOrder.lastIndex = null;
    }

    static boolean tryCopyPageLink(IWorkbenchPart part)
    {
        if (!(part instanceof IViewPart view) || !VIEW_ID.equals(view.getViewSite().getId()))
            return false;
        Object description = Global.invoke(view, "getDescriptionPanel"); //$NON-NLS-1$
        PageLinks.copy(view, Global.invoke(description, "getBrowser"), view.getViewSite().getShell()); //$NON-NLS-1$
        return true;
    }

    @Override
    public void earlyStartup()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        NavigationState.loadFromWorkspace();
        display.asyncExec(() ->
        {
            IWorkbench workbench = PlatformUI.getWorkbench();
            workbench.addWindowListener(new org.eclipse.ui.IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w)       { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w)    {}
                @Override public void windowDeactivated(IWorkbenchWindow w)  {}
                @Override public void windowClosed(IWorkbenchWindow w)       { NavigationState.SAVED.remove(w); }
            });
            for (IWorkbenchWindow w : workbench.getWorkbenchWindows())
                hookWindow(w);
        });
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null)
            return;

        for (IWorkbenchPage page : window.getPages())
        {
            if (page == null)
                continue;
            for (IViewReference ref : page.getViewReferences())
                patchFromRef(ref);
        }

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref)     { patchFromRef(ref); }
            @Override public void partVisible(IWorkbenchPartReference ref)    { patchFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref)  { patchFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference ref)
            {
                if (VIEW_ID.equals(ref.getId()))
                    NavigationState.close(ref.getPart(false));
            }
            @Override public void partDeactivated(IWorkbenchPartReference r)  {}
            @Override public void partHidden(IWorkbenchPartReference r)       {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        });
    }

    private static void patchFromRef(IWorkbenchPartReference ref)
    {
        IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
        if (!(part instanceof IViewPart viewPart) || !VIEW_ID.equals(viewPart.getViewSite().getId()))
            return;
        // Синхронно: команда открытия статьи после showView должна иметь приоритет
        // над восстановлением предыдущего состояния панели.
        NavigationState.install(viewPart);
        scheduleTryPatch(viewPart, 0);
    }

    private static void scheduleTryPatch(IViewPart view, int attempt)
    {
        if (view == null || attempt >= MAX_ATTEMPTS)
        {
            return;
        }
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;

        Runnable task = () ->
        {
            boolean ready = NavigationState.install(view);
            if (tryPatch(view) && ready)
            {
                // Панель описания/поиска и их браузер/поле создаются в том же
                // createPartControl, но не зависят от дерева содержания — свои retry-циклы.
                LinkStyle.scheduleInstall(view, 0);
                SearchHistory.scheduleInstall(view, 0);
                BrowserMenu.scheduleInstall(view, 0);
                return;
            }
            scheduleTryPatch(view, attempt + 1);
        };
        if (attempt == 0)
            display.asyncExec(task);
        else
            display.timerExec(RETRY_MS, task);
    }

    /** @return {@code true}, если делать больше нечего (пропатчено, отключено или недоступно). */
    private static boolean tryPatch(IViewPart view)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return true;
        try
        {
            Object navigationPanel = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
            Object panel = navigationPanel != null
                ? Global.invoke(navigationPanel, "getContentsPanel") : null; //$NON-NLS-1$
            if (panel == null)
                return false;

            Object viewerObj = Global.getField(panel, "viewer"); //$NON-NLS-1$
            Object searchBoxObj = Global.getField(panel, "searchBox"); //$NON-NLS-1$
            Object expandManager = Global.getField(panel, "expandManager"); //$NON-NLS-1$
            if (!(viewerObj instanceof TreeViewer viewer))
                return false;

            Tree tree = viewer.getTree();
            if (tree == null || tree.isDisposed())
                return false;
            if (!Boolean.TRUE.equals(tree.getData(COPY_WIRED_KEY)))
            {
                CopyCommandSupport.wireCopyOverride(tree);
                tree.setData(COPY_WIRED_KEY, Boolean.TRUE);
                Global.tempLog(COPY_LOG, "copy command registered for contents tree"); //$NON-NLS-1$
                tree.addListener(SWT.FocusIn, e ->
                    Global.tempLog(COPY_LOG, "contents tree focused, selection=" + tree.getSelectionCount())); //$NON-NLS-1$
            }

            if (!(searchBoxObj instanceof SearchBox searchBox) || searchBox.isDisposed() || expandManager == null)
                return false;
            if (Boolean.TRUE.equals(tree.getData(PATCHED_KEY)))
                return true;

            IBaseLabelProvider rawLp = viewer.getLabelProvider();
            if (rawLp instanceof SelectionAwareStyledCellLabelProvider)
            {
                // Обёртка уже стоит (патч из предыдущего захода без пометки) — не трогаем.
                tree.setData(PATCHED_KEY, Boolean.TRUE);
                return true;
            }
            if (!(rawLp instanceof ILabelProvider plainLabels))
            {
                return true;
            }

            SmartOutlineLabelProvider smartLp = new SmartOutlineLabelProvider(null, plainLabels);
            viewer.setLabelProvider(new SelectionAwareStyledCellLabelProvider(smartLp));

            ContentsFilter filter = new ContentsFilter();
            filter.setMatchLabels(plainLabels);
            viewer.addFilter(filter);

            // Состояние поиска одного пропатченного дерева: поколение гасит гонки
            // «набор текста → фоновый расчёт», holder хранит текущий job для отмены.
            final int[] applyGeneration = { 0 };
            AtomicReference<Job> runningJob = new AtomicReference<>();

            // Смена версии/языка справки пересобирает дерево — пересчитать фильтр
            // по активному тексту, иначе старое множество не содержит новые узлы.
            Object store = Global.getField(panel, "contentsStore"); //$NON-NLS-1$
            Runnable storeReapply = () ->
            {
                if (searchBox.isDisposed())
                    return;
                String text = searchBox.getText();
                if (text != null && !text.trim().isEmpty())
                    scheduleApply(searchBox, viewer, filter, smartLp, expandManager,
                        applyGeneration, runningJob);
            };
            Global.invokeVoid(store, "addChangeListener", storeReapply); //$NON-NLS-1$

            tree.addDisposeListener(e ->
            {
                Job current = runningJob.getAndSet(null);
                if (current != null)
                    current.cancel();
                Global.invokeVoid(store, "removeChangeListener", storeReapply); //$NON-NLS-1$
            });

            searchBox.setToolTipText(TooltipText.wrap(searchBox,
                FilterInputBox.FLAT_FILTER_TOOLTIP + "\nCtrl+↓ — история запросов.")); //$NON-NLS-1$
            searchBox.setMinimumSearchTextLength(0);
            searchBox.setJobScheduleDelay(0);
            FilterInputBox.attachHistory(searchBox, FilterInputBox.Scope.SYNTAX_CONTENTS);
            searchBox.setSearchListener(new SearchBox.ISearchListener()
            {
                @Override
                public void performSearch(String text, IProgressMonitor monitor)
                {
                    // История / Enter. Живой ввод — SWT.Modify: Job SearchBox при
                    // restart=true глотает последний символ (см. ModuleMergeStructureFilterHook).
                    scheduleApply(searchBox, viewer, filter, smartLp, expandManager,
                        applyGeneration, runningJob);
                }
            });
            searchBox.setRunSearchOnTextChange(false);
            searchBox.addModifyListener(e ->
            {
                if (searchBox.isDisposed())
                    return;
                scheduleApply(searchBox, viewer, filter, smartLp, expandManager,
                    applyGeneration, runningJob);
            });
            FilterInputBoxListNavigation.installTreeNavigation(searchBox, tree);

            String initial = searchBox.getText();
            if (initial != null && !initial.isEmpty())
                scheduleApply(searchBox, viewer, filter, smartLp, expandManager,
                    applyGeneration, runningJob);

            tree.setData(PATCHED_KEY, Boolean.TRUE);
            Debug.log("tryPatch PATCH OK"); //$NON-NLS-1$
            return true;
        }
        catch (Exception e)
        {
            Global.logError(TAG, "tryPatch", e); //$NON-NLS-1$
            return true;
        }
    }

    /** Переходы по сквозной истории и доступ к журналу статей. */
    private static final class HistoryMenu implements IMenuCreator
    {
        private static final String DIALOG_CLASS =
            "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.description.HistoryDialog"; //$NON-NLS-1$
        private static final int MAX_ENTRIES = 9;

        private final IMenuCreator delegate;
        private final Object browser;
        private final Object languageProvider;
        private final NavigationTrail trail;
        private final int direction;

        private HistoryMenu(IMenuCreator delegate, Object browser, NavigationTrail trail, int direction)
        {
            this.delegate = delegate;
            this.browser = browser;
            this.trail = trail;
            this.direction = direction;
            languageProvider = Global.getField(delegate, "languageProvider"); //$NON-NLS-1$
        }

        static void install(Object description, Object browser, ToolBar bar)
        {
            Object back = Global.getField(description, "previousPageActionWithDropDown"); //$NON-NLS-1$
            Object forward = Global.getField(description, "nextPageActionWithDropDown"); //$NON-NLS-1$
            if (!(back instanceof IAction previous) || !(forward instanceof IAction next)
                || previous.getMenuCreator() == null || next.getMenuCreator() == null)
                return;

            PageLoadTimes times = PageLoadTimes.find(browser);
            if (times == null)
                return;
            NavigationTrail trail = times.trail;
            HistoryMenu backMenu = new HistoryMenu(previous.getMenuCreator(), browser, trail, -1);
            HistoryMenu forwardMenu = new HistoryMenu(next.getMenuCreator(), browser, trail, 1);
            previous.setMenuCreator(backMenu);
            next.setMenuCreator(forwardMenu);
            int backIndex = backMenu.installButton(bar, previous);
            int forwardIndex = forwardMenu.installButton(bar, next);
            int navigationEnd = Math.max(backIndex, forwardIndex);
            int journalIndex = navigationEnd >= 0 ? navigationEnd + 1 : bar.getItemCount();
            ToolItem journal = backMenu.installJournalButton(bar, journalIndex);
            Global.tempLog("syntax-assist-journal", "toolbar: back=" + backIndex + ", forward=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + forwardIndex + ", journal=" + bar.indexOf(journal)); //$NON-NLS-1$

            Display display = bar.getDisplay();
            Runnable update = () ->
            {
                if (!display.isDisposed())
                    display.asyncExec(() ->
                    {
                        if (bar.isDisposed())
                            return;
                        Object current = Global.invoke(browser, "getHistoryNode"); //$NON-NLS-1$
                        previous.setEnabled(!trail.neighbors(-1, 1).isEmpty());
                        next.setEnabled(!trail.neighbors(1, 1).isEmpty());
                        journal.setEnabled(current != null);
                    });
            };
            String listenerType =
                "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.browser.ISyntaxAssistBrowserListener"; //$NON-NLS-1$
            Global.addGenericListener(browser, "addHistoryNodeChangedListener", listenerType, update); //$NON-NLS-1$
            Global.addGenericListener(browser, "addShowedPageChangedListener", listenerType, update); //$NON-NLS-1$
            update.run();
        }

        private ToolItem installJournalButton(ToolBar bar, int index)
        {
            ToolItem button = new ToolItem(bar, SWT.PUSH, index);
            URL resource = Activator.getDefault().getBundle().getEntry("/icons/obj16/recent_places.png"); //$NON-NLS-1$
            Image icon = resource == null ? null : ImageDescriptor.createFromURL(resource).createImage(false, bar.getDisplay());
            if (icon != null)
            {
                button.setImage(icon);
                button.addDisposeListener(e -> icon.dispose());
            }
            else
                button.setImage(Global.comfortIcon());
            Global.tempLog("syntax-assist-journal", "icon resource=" + resource + ", loaded=" + (icon != null)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            button.setToolTipText(TooltipText.wrap(bar, "Журнал переходов" + Global.pluginSignForTooltip())); //$NON-NLS-1$
            button.addListener(SWT.Selection, e ->
            {
                if (!openJournal())
                    ToastNotification.show("Журнал", "Не удалось открыть журнал синтакс-помощника.", 8000); //$NON-NLS-1$ //$NON-NLS-2$
            });
            return button;
        }

        private int installButton(ToolBar bar, IAction action)
        {
            for (ToolItem button : bar.getItems())
            {
                if (!(button.getData() instanceof ActionContributionItem contribution)
                    || contribution.getAction() != action)
                    continue;
                Listener[] stock = button.getListeners(SWT.Selection);
                for (Listener listener : stock)
                    button.removeListener(SWT.Selection, listener);
                button.addListener(SWT.Selection, event ->
                {
                    if (event.detail == SWT.ARROW)
                    {
                        for (Listener listener : stock)
                            listener.handleEvent(event);
                        return;
                    }

                    List<NavigationTrail.Target> targets = trail.neighbors(direction, 1);
                    if (!targets.isEmpty())
                        openEntry(targets.get(0));
                });
                return bar.indexOf(button);
            }
            return -1;
        }

        @Override
        public Menu getMenu(Control parent)
        {
            return prepareMenu(delegate.getMenu(parent));
        }

        @Override
        public Menu getMenu(Menu parent)
        {
            return prepareMenu(delegate.getMenu(parent));
        }

        @Override
        public void dispose()
        {
            delegate.dispose();
        }

        private Menu prepareMenu(Menu menu)
        {
            if (menu == null)
                return null;

            for (MenuItem item : menu.getItems())
                item.dispose();
            if (Global.invoke(languageProvider, "getLanguage") instanceof String language) //$NON-NLS-1$
                addEntries(menu, language);
            return menu;
        }

        private void addEntries(Menu menu, String language)
        {
            HistoryTitles titles = new HistoryTitles(language);
            for (NavigationTrail.Target target : trail.neighbors(direction, MAX_ENTRIES))
            {
                Object descriptor = Global.invoke(target.node(), "getPageDescriptor"); //$NON-NLS-1$
                Object title = Global.invoke(descriptor, "getTitle", language); //$NON-NLS-1$
                MenuItem item = new MenuItem(menu, SWT.PUSH);
                item.setData(target.node());
                item.setText(titles.format(descriptor, Objects.toString(title, ""))); //$NON-NLS-1$
                Listener select = event -> openEntry(target);
                item.addListener(SWT.Selection, select);
                item.addListener(SWT.DefaultSelection, select);
            }
        }

        private void openEntry(NavigationTrail.Target target)
        {
            trail.request(target);
            boolean opened = false;
            try
            {
                opened = Global.invokeVoid(browser, "openHistoryNode", target.node()); //$NON-NLS-1$
            }
            finally
            {
                if (!opened)
                    trail.cancel(target);
            }
        }

        private boolean openJournal()
        {
            if (!(Global.invoke(browser, "getControl") instanceof Control control) || control.isDisposed()) //$NON-NLS-1$
                return true;
            Class<?> type = BslSyntaxAssist.bslUiClass(DIALOG_CLASS);
            if (!(Global.newInstance(type, control.getShell(), browser, languageProvider) instanceof Dialog dialog))
                return false;
            dialog.create();
            if (Global.getField(dialog, "treeViewer") instanceof TreeViewer viewer //$NON-NLS-1$
                && viewer.getLabelProvider() instanceof ILabelProvider labels)
            {
                Object selected = viewer.getStructuredSelection().getFirstElement();
                Map<Object, JournalVisit> articles = visits(browser);
                String language = Objects.toString(Global.invoke(languageProvider, "getLanguage"), BslSyntaxAssist.language()); //$NON-NLS-1$
                HistoryTitles titles = new HistoryTitles(language);
                Map<Object, String> rows = new LinkedHashMap<>();
                List<JournalVisit> ordered = articles.values().stream()
                    .sorted(Comparator.comparingLong(JournalVisit::loadedAt).reversed()).toList();
                for (JournalVisit article : ordered)
                {
                    Object node = article.node();
                    Object descriptor = Global.invoke(node, "getPageDescriptor"); //$NON-NLS-1$
                    rows.put(node, titles.format(descriptor, Objects.toString(labels.getText(node), ""))); //$NON-NLS-1$
                }
                JournalVisit selectedVisit = selected == null ? null : articles.get(articleKey(selected));
                new JournalFilter(dialog, viewer, rows, selectedVisit == null ? null : selectedVisit.node());
            }
            dialog.open();
            return true;
        }

        private static Map<Object, JournalVisit> visits(Object browser)
        {
            Object current = Global.invoke(browser, "getHistoryNode"); //$NON-NLS-1$
            if (current == null)
                return Map.of();
            Object root = current;
            Object previous;
            while ((previous = Global.invoke(root, "getPrevious")) != null) //$NON-NLS-1$
                root = previous;
            PageLoadTimes times = PageLoadTimes.find(browser);
            Map<Object, JournalVisit> grouped = new LinkedHashMap<>();
            Deque<Object> pending = new ArrayDeque<>();
            pending.add(root);
            int visits = 0;
            while (!pending.isEmpty())
            {
                Object node = pending.removeFirst();
                visits++;
                Object key = articleKey(node);
                long loaded = times == null ? 0L : times.loadedAt(node);
                JournalVisit old = grouped.get(key);
                if (old == null || loaded > old.loadedAt() || (loaded == old.loadedAt() && node == current))
                    grouped.put(key, new JournalVisit(node, loaded));
                if (Global.invoke(node, "getNexts") instanceof List<?> children) //$NON-NLS-1$
                    pending.addAll(children);
            }
            Global.tempLog("syntax-assist-journal", "articles=" + grouped.size() + ", entries=" + visits); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return grouped;
        }

        private record JournalVisit(Object node, long loadedAt) {}

        private static final class HistoryTitles
        {
            private final String language;
            private final PlatformDocProvider provider;
            private final Map<Version, PlatformDocTree> trees = new HashMap<>();

            HistoryTitles(String language)
            {
                this.language = language;
                Object service = BslSyntaxAssist.injected(PlatformDocProvider.class.getName());
                provider = service instanceof PlatformDocProvider docs ? docs : null;
            }

            String format(Object descriptor, String title)
            {
                String name = displayTitle(title);
                Object link = Global.invoke(descriptor, "getLink"); //$NON-NLS-1$
                BslSyntaxAssist.PlatformArticleLink article = link instanceof String href
                    ? BslSyntaxAssist.platformArticleLink(href) : null;
                Object nodeId = Global.invoke(descriptor, "getNodeId"); //$NON-NLS-1$
                PlatformDocTreeNodeId id = nodeId instanceof PlatformDocTreeNodeId platformId ? platformId : null;
                Version version = article != null ? article.version()
                    : id == null ? null : PlatformDocTreeNodeId.versionFromCode(id.getVersion());
                if (version != null && provider != null)
                {
                    PlatformDocTree tree = trees.computeIfAbsent(version, provider::getTree);
                    PlatformDocTreeNode node = id != null ? tree.getNode(id.toShortId())
                        : article == null ? null : tree.getNode(article.path());
                    if (node != null && node.getId() != null
                        && node.getId().getSubObjectType() != PlatformDocTreeNodeId.UNKNOWN)
                    {
                        PlatformDocTreeNode owner = node.getParent();
                        while (owner != null && owner.getId() == null)
                            owner = owner.getParent();
                        if (owner != null)
                        {
                            String ownerName = owner.getName(language);
                            String elementName = owner.getElementName("ru".equals(language)); //$NON-NLS-1$
                            String memberName = node.getName(language);
                            String label = memberTitle(name, ownerName, elementName, memberName);
                            if (!Objects.equals(ownerName, elementName))
                                Global.tempLog("syntax-assist-history-titles", "owner=" + ownerName //$NON-NLS-1$ //$NON-NLS-2$
                                    + ", element=" + elementName + ", member=" + memberName //$NON-NLS-1$ //$NON-NLS-2$
                                    + ", title=" + name + ", label=" + label); //$NON-NLS-1$ //$NON-NLS-2$
                            return label;
                        }
                    }
                }
                return name;
            }

            private static String memberTitle(String title, String ownerName, String elementName, String memberName)
            {
                if (ownerName == null || ownerName.isBlank())
                    ownerName = elementName;
                if (ownerName == null || ownerName.isBlank())
                    return title;

                String prefix = displayTitle(ownerName) + "."; //$NON-NLS-1$
                if (title.startsWith(prefix))
                    return title;

                if (elementName != null && !elementName.isBlank() && title.startsWith(elementName + ".")) //$NON-NLS-1$
                    title = title.substring(elementName.length() + 1);
                else if (memberName != null && !memberName.isBlank() && title.endsWith("." + displayTitle(memberName))) //$NON-NLS-1$
                    return title;
                return title.isBlank() ? displayTitle(ownerName) : prefix + title;
            }
        }

        private static final class JournalFilter extends ViewerFilter
        {
            private final TreeViewer viewer;
            private final Map<Object, String> rows;
            private final FilterInputBox input;
            private SmartMatcher matcher = new SmartMatcher(""); //$NON-NLS-1$
            private String query = ""; //$NON-NLS-1$
            private Object remembered;
            private boolean refreshing;

            JournalFilter(Dialog dialog, TreeViewer viewer, Map<Object, String> rows, Object selected)
            {
                this.viewer = viewer;
                this.rows = rows;
                Tree tree = viewer.getTree();
                CopyCommandSupport.wireCopyOverride(tree);
                Global.tempLog("syntax-assist-journal", "copy command registered for journal list"); //$NON-NLS-1$ //$NON-NLS-2$
                Composite parent = tree.getParent();
                FilterInputBox.Options options = new FilterInputBox.Options();
                options.scope = FilterInputBox.Scope.SYNTAX_JOURNAL;
                options.message = "Фильтр по названию статьи"; //$NON-NLS-1$
                input = FilterInputBox.create(parent, options, this::refresh);
                SearchBox box = input.widget();
                box.moveAbove(tree);
                box.setRunSearchOnTextChange(false);
                box.addModifyListener(e -> refresh());

                remembered = selected;
                viewer.setContentProvider(new ITreeContentProvider()
                {
                    @Override
                    public Object[] getElements(Object element) { return rows.keySet().toArray(); }

                    @Override
                    public Object[] getChildren(Object element) { return new Object[0]; }

                    @Override
                    public Object getParent(Object element) { return null; }

                    @Override
                    public boolean hasChildren(Object element) { return false; }
                });
                viewer.setLabelProvider(new SelectionAwareStyledCellLabelProvider(new JournalLabels()));
                viewer.addFilter(this);
                if (selected != null)
                    viewer.setSelection(new StructuredSelection(selected), true);
                viewer.addSelectionChangedListener(e ->
                {
                    if (!refreshing && !e.getStructuredSelection().isEmpty())
                        remembered = e.getStructuredSelection().getFirstElement();
                });
                tree.addListener(SWT.MouseDown, e -> handleRowClick(dialog, e));
                tree.addListener(SWT.MouseDoubleClick, e -> handleRowClick(dialog, e));
                FilterInputBoxListNavigation.installTreeNavigation(input.inputControl(), tree, () ->
                    !viewer.getStructuredSelection().isEmpty() && Global.invokeVoid(dialog, "okPressed")); //$NON-NLS-1$
                parent.layout();
                input.scheduleFocusWhenReady();
            }

            private void handleRowClick(Dialog dialog, Event event)
            {
                Tree tree = viewer.getTree();
                if (event.button != 1 || !tree.getClientArea().contains(event.x, event.y)
                    || tree.getItem(new Point(event.x, event.y)) != null)
                    return;

                TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
                Object article = row == null ? null : row.getData();
                Global.tempLog("syntax-assist-journal", "row click: count=" + event.count //$NON-NLS-1$ //$NON-NLS-2$
                    + ", event=" + event.type + ", x=" + event.x + ", y=" + event.y //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + ", resolved=" + (article != null)); //$NON-NLS-1$
                if (article == null)
                    return;

                viewer.setSelection(new StructuredSelection(article), false);
                tree.setFocus();
                if (event.type == SWT.MouseDoubleClick)
                    Global.invokeVoid(dialog, "okPressed"); //$NON-NLS-1$
            }

            @Override
            public boolean select(Viewer source, Object parent, Object element)
            {
                String title = rows.get(element);
                return title != null && matcher.matches(title);
            }

            private void refresh()
            {
                Tree tree = viewer.getTree();
                if (tree.isDisposed() || query.equals(input.getText()))
                    return;

                query = input.getText();
                matcher = new SmartMatcher(query);
                refreshing = true;
                try
                {
                    viewer.refresh(true);
                    if (remembered != null && select(viewer, viewer.getInput(), remembered))
                        viewer.setSelection(new StructuredSelection(remembered), true);
                    else if (tree.getItemCount() > 0)
                        viewer.setSelection(new StructuredSelection(tree.getItem(0).getData()), true);
                }
                finally
                {
                    refreshing = false;
                }
            }

            private final class JournalLabels extends LabelProvider implements IStyledLabelProvider
            {
                @Override
                public StyledString getStyledText(Object element)
                {
                    String title = rows.get(element);
                    if (title == null)
                        return new StyledString();
                    StyledString text = new StyledString(title);
                    SmartMatchHighlight.applyRanges(text, matcher.getHighlightRanges(title), viewer.getTree());
                    return text;
                }
            }
        }

        private static String displayTitle(String title)
        {
            return title.replace("&lt;", "<").replace("&gt;", ">"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        }

        private static Object articleKey(Object node)
        {
            if (node == null)
                return null;
            Object descriptor = Global.invoke(node, "getPageDescriptor"); //$NON-NLS-1$
            return Objects.requireNonNullElse(PageLoadTimes.pageKey(descriptor), node);
        }
    }

    /** Хронология успешных показов. Узлы браузера EDT используются только как цели открытия. */
    private static final class NavigationTrail
    {
        private static final String LOG = "syntax-assist-navigation-history"; //$NON-NLS-1$
        private final List<Object> nodes = new ArrayList<>();
        private int cursor = -1;
        private Target pending;

        private record Target(int index, Object node) {}

        private record SavedTrail(int[] indexes, int cursor) {}

        private record Snapshot(List<Object> nodes, int cursor)
        {
            SavedTrail encode(Map<Object, Integer> indexes)
            {
                int[] saved = new int[nodes.size()];
                for (int i = 0; i < nodes.size(); i++)
                    saved[i] = indexes.get(nodes.get(i));
                return new SavedTrail(saved, cursor);
            }
        }

        synchronized List<Target> neighbors(int direction, int limit)
        {
            if (cursor < 0)
                return List.of();
            Set<Object> articles = new HashSet<>();
            articles.add(HistoryMenu.articleKey(nodes.get(cursor)));
            List<Target> targets = new ArrayList<>();
            for (int i = cursor + direction; i >= 0 && i < nodes.size() && targets.size() < limit; i += direction)
            {
                Object node = nodes.get(i);
                if (articles.add(HistoryMenu.articleKey(node)))
                    targets.add(new Target(i, node));
            }
            return targets;
        }

        synchronized void request(Target target)
        {
            pending = target;
        }

        synchronized void cancel(Target target)
        {
            if (pending == target)
                pending = null;
        }

        synchronized void shown(Object node)
        {
            Target target = pending;
            pending = null;
            if (target != null && target.node() == node)
            {
                cursor = target.index();
                Global.tempLog(LOG, "navigation: cursor=" + cursor + ", size=" + nodes.size()); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (cursor >= 0 && nodes.get(cursor) == node)
                return;
            // После открытия новой статьи «Назад» сначала ведёт к статье, с которой пришли.
            if (cursor >= 0 && cursor < nodes.size() - 1 && nodes.get(cursor) != nodes.get(nodes.size() - 1))
                nodes.add(nodes.get(cursor));
            nodes.add(node);
            cursor = nodes.size() - 1;
            Global.tempLog(LOG, "visit: cursor=" + cursor + ", size=" + nodes.size()); //$NON-NLS-1$ //$NON-NLS-2$
        }

        synchronized Snapshot snapshot()
        {
            return new Snapshot(List.copyOf(nodes), cursor);
        }

        synchronized void restore(List<Object> restored, int current, SavedTrail saved, long[] lastLoaded)
        {
            nodes.clear();
            pending = null;
            cursor = -1;
            if (saved != null && saved.indexes().length > 0)
            {
                int[] indexes = saved.indexes();
                for (int i = 0; i < indexes.length; i++)
                {
                    int index = indexes[i];
                    if (index < 0 || index >= restored.size())
                        continue;
                    if (i == saved.cursor())
                        cursor = nodes.size();
                    nodes.add(restored.get(index));
                }
            }
            else
            {
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < restored.size(); i++)
                    order.add(i);
                order.sort(Comparator.comparingLong(i -> lastLoaded[i]));
                for (int index : order)
                    nodes.add(restored.get(index));
            }
            Object currentNode = restored.get(current);
            if (cursor < 0 || nodes.get(cursor) != currentNode)
                cursor = nodes.lastIndexOf(currentNode);
            if (cursor < 0)
            {
                nodes.add(currentNode);
                cursor = nodes.size() - 1;
            }
            Global.tempLog(LOG, "restore: saved=" + (saved != null) + ", cursor=" + cursor //$NON-NLS-1$ //$NON-NLS-2$
                + ", size=" + nodes.size()); //$NON-NLS-1$
        }
    }

    private static final class PageLoadTimes
    {
        private static final String KEY = "tormozit.syntaxAssistPageLoadTimes"; //$NON-NLS-1$
        private final Map<Object, Long> lastLoads = Collections.synchronizedMap(new WeakHashMap<>());
        private final NavigationTrail trail = new NavigationTrail();

        static void install(Object browser, String listenerType, Runnable checkpoint)
        {
            if (!(Global.invoke(browser, "getControl") instanceof Control control) || control.isDisposed()) //$NON-NLS-1$
                return;
            PageLoadTimes times = new PageLoadTimes();
            control.setData(KEY, times);
            Object shown = Global.getField(browser, "showedHistoryNode"); //$NON-NLS-1$
            if (shown != null)
                times.trail.shown(shown);
            Global.addGenericListener(browser, "addShowedPageChangedListener", listenerType, () -> //$NON-NLS-1$
            {
                Object node = Global.getField(browser, "showedHistoryNode"); //$NON-NLS-1$
                if (node != null)
                {
                    times.lastLoads.put(node, System.currentTimeMillis());
                    times.trail.shown(node);
                }
                checkpoint.run();
            });
        }

        static PageLoadTimes find(Object browser)
        {
            return Global.invoke(browser, "getControl") instanceof Control control && !control.isDisposed() //$NON-NLS-1$
                && control.getData(KEY) instanceof PageLoadTimes times ? times : null;
        }

        long loadedAt(Object node)
        {
            return lastLoads.getOrDefault(node, 0L);
        }

        static Object pageKey(Object descriptor)
        {
            Object link = Global.invoke(descriptor, "getLink"); //$NON-NLS-1$
            return link instanceof String url && !url.isBlank() ? url : descriptor;
        }
    }

    private static final class PageLinks
    {
        private static final String BOOKMARKS_KEY = "tormozit.syntaxAssistBookmarkLinks"; //$NON-NLS-1$
        private static final String COPY_LABEL = "Копировать ссылку"; //$NON-NLS-1$

        static void installButton(IViewPart view, Object browser, ToolBar bar)
        {
            ToolItem button = new ToolItem(bar, SWT.PUSH);
            button.setImage(PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_TOOL_COPY));
            button.setToolTipText(TooltipText.wrap(bar, COPY_LABEL + Global.pluginSignForTooltip()));
            button.addListener(SWT.Selection, e -> copy(view, browser, bar.getShell()));
        }

        static void copy(IViewPart view, Object browser, Shell shell)
        {
            Object descriptor = Global.invoke(browser, "getPageDescriptor"); //$NON-NLS-1$
            Object link = Global.invoke(descriptor, "getLink"); //$NON-NLS-1$
            String language = BslSyntaxAssist.language();
            PlatformDocTree tree = documentationTree(Global.getField(view, "contentsStore")); //$NON-NLS-1$
            Object id = Global.invoke(descriptor, "getNodeId"); //$NON-NLS-1$
            PlatformDocTreeNode node = tree != null && id instanceof PlatformDocTreeNodeId article
                ? tree.getNode(article.toShortId()) : null;
            if (node == null && tree != null)
                node = bookmarkNode(tree, link);
            Object title = link instanceof String ? Global.invoke(descriptor, "getTitle", language) : null; //$NON-NLS-1$
            String ref = format(tree, node, language, title instanceof String text ? text : null);
            if (ref == null || ref.isBlank())
            {
                ToastNotification.show(COPY_LABEL, "Откройте статью синтакс-помощника."); //$NON-NLS-1$
                return;
            }
            GetRef.setClipboardText(ref, shell);
            ToastNotification.show("Скопирована ссылка", ref, 6000); //$NON-NLS-1$
        }

        static boolean installBookmarks(IViewPart view)
        {
            Object navigation = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
            Object panel = Global.invoke(navigation, "getBookmarksPanel"); //$NON-NLS-1$
            if (!(Global.getField(panel, "viewer") instanceof TreeViewer viewer)) //$NON-NLS-1$
                return false;
            Tree widget = viewer.getTree();
            if (widget.isDisposed() || widget.getData(BOOKMARKS_KEY) != null)
                return true;

            CopyCommandSupport.wireCopyOverride(widget);
            Object store = Global.getField(view, "contentsStore"); //$NON-NLS-1$
            if (viewer.getLabelProvider() instanceof ColumnLabelProvider original)
            {
                viewer.setLabelProvider(new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        String name = original.getText(element);
                        PlatformDocTree tree = documentationTree(store);
                        Object link = Global.invoke(element, "getLink"); //$NON-NLS-1$
                        PlatformDocTreeNode node = tree == null ? null : bookmarkNode(tree, link);
                        return bookmarkLabel(tree, node, name);
                    }

                    @Override
                    public Image getImage(Object element)
                    {
                        return original.getImage(element);
                    }
                });
                Display display = widget.getDisplay();
                Runnable refresh = () -> display.asyncExec(() ->
                {
                    if (!widget.isDisposed())
                        viewer.refresh();
                });
                Global.invokeVoid(store, "addChangeListener", refresh); //$NON-NLS-1$
                widget.addDisposeListener(e -> Global.invokeVoid(store, "removeChangeListener", refresh)); //$NON-NLS-1$
            }
            widget.setData(BOOKMARKS_KEY, Boolean.TRUE);
            return true;
        }

        private static PlatformDocTree documentationTree(Object store)
        {
            Object tree = Global.invoke(store, "getDocumentationTree"); //$NON-NLS-1$
            return tree instanceof PlatformDocTree documentation ? documentation : null;
        }

        private static PlatformDocTreeNode bookmarkNode(PlatformDocTree tree, Object link)
        {
            BslSyntaxAssist.PlatformArticleLink article = link instanceof String href
                ? BslSyntaxAssist.platformArticleLink(href) : null;
            return article == null ? null : tree.getNode(article.path());
        }

        private static String bookmarkLabel(PlatformDocTree tree, PlatformDocTreeNode node, String name)
        {
            if (node == null || name == null)
                return name;
            if (name.equals(node.getName("ru")) || name.equals(node.getElementName(true))) //$NON-NLS-1$
                return format(tree, node, "ru", name); //$NON-NLS-1$
            if (name.equals(node.getName("en")) || name.equals(node.getElementName(false))) //$NON-NLS-1$
                return format(tree, node, "en", name); //$NON-NLS-1$
            return name;
        }

        private static String format(PlatformDocTree tree, PlatformDocTreeNode node, String language, String title)
        {
            PlatformDocTreeNodeId id = node == null ? null : node.getId();
            if (id == null)
                return title;
            if (id.getObjectType() != PlatformDocTreeNodeId.OBJECT
                || !(isTypeMember(id) || id.getSubObjectType() == PlatformDocTreeNodeId.EVENT))
                return title != null && !title.isBlank() ? title : node.getName(language);

            String nodeTitle = node.getName(language);
            if (ArticleNames.templateBase(nodeTitle) != null)
                return nodeTitle;
            PlatformDocTreeNode owner = tree.getNode(PlatformDocTreeNodeShortId.fromType(id.getObjectCode()));
            String ownerName = owner == null || owner.getId() == null ? null : ArticleNames.from(owner).inLanguage(language);
            String memberName = ArticleNames.from(node).inLanguage(language);
            return ownerName != null && !ownerName.isBlank() && memberName != null && !memberName.isBlank()
                ? ownerName + "." + memberName : title; //$NON-NLS-1$
        }
    }

    private static final class SearchResultOrder
    {
        private static final String CALLBACK = "tormozit.syntaxAssist.searchResultOrder"; //$NON-NLS-1$
        private static final Pattern WHITESPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS); //$NON-NLS-1$
        private static final int BATCH_SIZE = 64;

        private static volatile ArticleLinkIndex lastIndex;

        static Object promote(Object[] args)
        {
            IFullTextSearchResults results = (IFullTextSearchResults)args[0];
            Object descriptor = args[1];
            IProgressMonitor monitor = (IProgressMonitor)args[2];
            String query = (String)Global.getField(descriptor, "query"); //$NON-NLS-1$
            try
            {
                String language = (String)Global.getField(descriptor, "queryLanguage"); //$NON-NLS-1$
                PlatformDocProvider provider = (PlatformDocProvider)Global.getField(descriptor, "platformDocProvider"); //$NON-NLS-1$
                Version version = (Version)Global.getField(descriptor, "version"); //$NON-NLS-1$
                if (query == null || language == null || provider == null || version == null || results == null)
                    return results;
                String key = normalize(query);
                int count = results.getCount();
                PlatformDocTree tree = count == 0 || key.isEmpty() ? null : provider.getTree(version);
                Set<String> paths = tree == null ? Set.of() : exactPaths(tree, language, key, monitor);
                for (int offset = 0; !paths.isEmpty() && offset < count; offset += BATCH_SIZE)
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    int size = Math.min(BATCH_SIZE, count - offset);
                    var batch = results.listResults(offset, size);
                    if (batch == null)
                        batch = results.doSearch(offset, size, monitor);
                    for (int index = 0; index < batch.size(); index++)
                    {
                        IFullTextSearchResult article = batch.get(index);
                        PlatformDocTreeNode node = article.getPath() == null ? null : tree.getNode(article.getPath());
                        if (node == null || !paths.contains(node.getPath()))
                            continue;
                        int rank = offset + index;
                        return rank == 0 ? results : new RankedResults(results, article, rank);
                    }
                }
            }
            catch (OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException ignored)
            {
                return results;
            }
            return results;
        }

        private static Set<String> exactPaths(PlatformDocTree tree, String language, String query, IProgressMonitor monitor)
        {
            ArticleLinkIndex index = lastIndex;
            if (index == null || index.tree().get() != tree || !language.equals(index.language()))
            {
                Map<String, Set<String>> paths = new HashMap<>();
                Deque<PlatformDocTreeNode> pending = new ArrayDeque<>();
                pending.add(tree.getRootNode());
                while (!pending.isEmpty())
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    PlatformDocTreeNode node = pending.removeFirst();
                    pending.addAll(node.getChildren());
                    if (node.getPath() == null)
                        continue;
                    String link = PageLinks.format(tree, node, language, node.getName(language));
                    if (link != null && !link.isBlank())
                        paths.computeIfAbsent(normalize(link), key -> new HashSet<>()).add(node.getPath());
                }
                index = new ArticleLinkIndex(new WeakReference<>(tree), language, paths);
                lastIndex = index;
            }
            return index.paths().getOrDefault(query, Set.of());
        }

        private static String normalize(String text)
        {
            return WHITESPACE.matcher(text).replaceAll(" ").strip().toLowerCase(Locale.ROOT); //$NON-NLS-1$
        }

        private record ArticleLinkIndex(WeakReference<PlatformDocTree> tree, String language, Map<String, Set<String>> paths) {}

        private record RankedResults(IFullTextSearchResults original, IFullTextSearchResult promoted, int rank)
            implements IFullTextSearchResults
        {
            @Override
            public int getCount()
            {
                return original.getCount();
            }

            @Override
            public Collection<String> getHighlightTerms()
            {
                return original.getHighlightTerms();
            }

            @Override
            public List<? extends IFullTextSearchResult> listResults(int offset, int count)
            {
                return page(offset, count, original::listResults);
            }

            @Override
            public List<? extends IFullTextSearchResult> doSearch(int offset, int count, IProgressMonitor monitor)
            {
                return page(offset, count, (start, size) -> original.doSearch(start, size, monitor));
            }

            private List<? extends IFullTextSearchResult> page(int offset, int count,
                BiFunction<Integer, Integer, List<? extends IFullTextSearchResult>> read)
            {
                if (count == 0)
                    return List.of();
                if (offset > rank)
                    return read.apply(offset, count);

                // Первая запись берётся с позиции rank, перед ней в исходном списке остался сдвинутый на одну позицию диапазон.
                List<IFullTextSearchResult> page = new ArrayList<>(count);
                if (offset == 0)
                    page.add(promoted);
                int start = Math.max(0, offset - 1);
                int before = Math.min(rank - start, count - page.size());
                if (before > 0)
                {
                    var items = read.apply(start, before);
                    if (items == null)
                        return null;
                    page.addAll(items);
                }
                if (page.size() < count)
                {
                    var items = read.apply(rank + 1, count - page.size());
                    if (items == null)
                        return null;
                    page.addAll(items);
                }
                return page;
            }
        }
    }

    private static final class BrowserMenu
    {
        private static final String KEY = "tormozit.syntaxAssistBrowserMenu"; //$NON-NLS-1$
        private static final String LOG = "syntax-assist-browser-menu"; //$NON-NLS-1$
        private static final String FIND_IN_PLATFORM = "Найти в платформе"; //$NON-NLS-1$

        static Version selectedVersion(IViewPart view)
        {
            Object store = Global.getField(view, "contentsStore"); //$NON-NLS-1$
            Object value = Global.invoke(store, "getVersion"); //$NON-NLS-1$
            return value instanceof Version version ? version : null;
        }

        static void scheduleInstall(IViewPart view, int attempt)
        {
            if (!install(view) && attempt + 1 < MAX_ATTEMPTS)
                Display.getCurrent().timerExec(RETRY_MS, () -> scheduleInstall(view, attempt + 1));
        }

        private static boolean install(IViewPart view)
        {
            Object description = Global.invoke(view, "getDescriptionPanel"); //$NON-NLS-1$
            Object browser = Global.invoke(description, "getBrowser"); //$NON-NLS-1$
            Object toolbar = Global.getField(description, "toolBar"); //$NON-NLS-1$
            if (!(toolbar instanceof ToolBar bar) || bar.isDisposed() || browser == null)
            {
                return toolbar instanceof ToolBar closedBar && closedBar.isDisposed();
            }
            if (bar.getData(KEY) != null)
                return PageLinks.installBookmarks(view);

            HistoryMenu.install(description, browser, bar);
            PageLinks.installButton(view, browser, bar);

            ToolItem button = new ToolItem(bar, SWT.DROP_DOWN);
            button.setImage(Global.comfortIcon());
            button.setToolTipText(TooltipText.wrap(bar,
                "Команды синтакс-помощника" + Global.pluginSignForTooltip())); //$NON-NLS-1$

            Menu menu = new Menu(bar.getShell(), SWT.POP_UP);
            menu.setData(ComfortSubmenuHelper.SUBMENU_MARKER, Boolean.TRUE);
            MenuItem changes = ComfortSubmenuHelper.createSortedMenuItem(menu, SWT.PUSH, PlatformChanges.TITLE);
            ComfortSubmenuHelper.setMenuItemTooltip(changes,
                "История изменений платформы по версиям до текущей (из файла \\docs\\ru\\V8Update.htm)"); //$NON-NLS-1$
            changes.addListener(SWT.Selection, e -> PlatformChanges.open(view, bar.getShell()));
            MenuItem modules = ComfortSubmenuHelper.createSortedMenuItem(menu, SWT.PUSH, ModuleSearch.TITLE);
            bindSearch(modules, bar, view, browser,
                "Найти выделенный текст или имя элемента открытой статьи по конфигурациям всех проектов", //$NON-NLS-1$
                ModuleSearch::start);
            MenuItem find = ComfortSubmenuHelper.createSortedMenuItem(menu, SWT.PUSH, FIND_IN_PLATFORM);
            PlatformValueTypeSearch platformSearch = new PlatformValueTypeSearch(view, bar);
            bindSearch(find, bar, view, browser,
                "Найти имя типа в типах параметров, свойств и возвращаемых значений. " //$NON-NLS-1$
                    + "Для другого текста искать по статьям синтакс-помощника.", platformSearch::start); //$NON-NLS-1$
            button.addListener(SWT.Selection, e ->
            {
                Rectangle bounds = button.getBounds();
                Point point = bar.toDisplay(bounds.x, bounds.y + bounds.height);
                menu.setLocation(point);
                menu.setVisible(true);
            });
            bar.addDisposeListener(e -> menu.dispose());
            bar.setData(KEY, button);
            bar.getParent().layout(true);
            return PageLinks.installBookmarks(view);
        }

        private static void bindSearch(MenuItem item, ToolBar bar, IViewPart view, Object browser, String tooltip,
            Consumer<SearchFragment> search)
        {
            ComfortSubmenuHelper.setMenuItemTooltip(item, tooltip);
            String title = item.getText();
            item.addListener(SWT.Selection, e -> bar.getDisplay().asyncExec(() ->
            {
                if (bar.isDisposed())
                    return;
                SearchFragment fragment = searchFragment(view, bar.getShell(), browser, title);
                if (fragment != null)
                {
                    search.accept(fragment);
                }
            }));
        }

        private static SearchFragment searchFragment(IViewPart view, Shell shell, Object browser, String title)
        {
            Object clipboard = Global.invoke(browser, "getClipboardManager"); //$NON-NLS-1$
            Object selection = Global.invoke(clipboard, "getSelectionText"); //$NON-NLS-1$
            if (selection instanceof String text && !text.isBlank())
                return SearchFragment.literal(text);
            SearchFragment article = currentArticleFragment(view, browser);
            if (article != null)
                return article;
            InputDialog dialog = new InputDialog(shell, Global.withPluginWindowTitle(title),
                "Введите слово или фразу для поиска.", "", //$NON-NLS-1$ //$NON-NLS-2$
                value -> value.isBlank() ? "Введите текст поиска." : null); //$NON-NLS-1$
            return dialog.open() == Window.OK ? SearchFragment.literal(dialog.getValue().strip()) : null;
        }

        private static SearchFragment currentArticleFragment(IViewPart view, Object browser)
        {
            String language = BslSyntaxAssist.language();
            Object descriptor = Global.invoke(browser, "getPageDescriptor"); //$NON-NLS-1$
            Object id = Global.invoke(descriptor, "getNodeId"); //$NON-NLS-1$
            Object store = Global.getField(view, "contentsStore"); //$NON-NLS-1$
            Object documentation = Global.invoke(store, "getDocumentationTree"); //$NON-NLS-1$
            if (id instanceof PlatformDocTreeNodeId article && documentation instanceof PlatformDocTree tree)
            {
                PlatformDocTreeNode node = tree.getNode(article.toShortId());
                if (node != null)
                {
                    ArticleNames names = ArticleNames.from(node);
                    String name = names.inLanguage(language);
                    if (name != null && !name.isBlank())
                    {
                        ArticleNames receiverType = null;
                        if (isTypeMember(article))
                        {
                            PlatformDocTreeNode owner = tree.getNode(PlatformDocTreeNodeShortId.fromType(article.getObjectCode()));
                            if (owner != null)
                                receiverType = ArticleNames.from(owner);
                        }
                        return new SearchFragment(name.strip(), article, names.template(), receiverType);
                    }
                }
            }
            Object title = Global.invoke(descriptor, "getTitle", language); //$NON-NLS-1$
            if (!(title instanceof String text) || text.isBlank())
                return null;
            String base = ArticleNames.templateBase(text);
            return new SearchFragment((base != null ? base : text).strip(), null, base != null, null);
        }

        private static void findInPlatform(IViewPart view, String query)
        {
            // Штатная команда также раскрывает панель навигации, если был показан только браузер.
            BslSyntaxAssist.showSearch(query);
            Object navigation = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
            Object searchPanel = Global.invoke(navigation, "getSearchPanel"); //$NON-NLS-1$
            Object searchBox = Global.getField(searchPanel, "fullTextSearchBox"); //$NON-NLS-1$
            boolean searched = Integer.valueOf(1).equals(Global.invoke(navigation, "getSelectedTab")) //$NON-NLS-1$
                && searchBox instanceof SearchBox box && query.equals(box.getText());
            if (!searched)
                ToastNotification.show(FIND_IN_PLATFORM, "Не удалось запустить поиск в синтакс-помощнике.", 8000); //$NON-NLS-1$
        }

        private static final class PlatformValueTypeSearch
        {
            private static final String LOG = PlatformTypeSearchResult.LOG;
            // Идентификаторы объявлений типов в HTML EDT, в том числе в отдельных вариантах синтаксиса.
            private static final Pattern TYPE_FIELD = Pattern.compile(
                "<(?:a|span)\\b[^>]*\\bid=\"((?:(?<parameter>(?:sv-\\d+-)?parameter-(?<index>\\d+))-)?type-\\d+)\""); //$NON-NLS-1$
            private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>"); //$NON-NLS-1$
            private static final Pattern PRIMITIVE_TYPE =
                Pattern.compile("SyntaxHelperLanguage/def_(?:Null|Undefined|Number|String|Date|Boolean|Type)(?:\\.html)?"); //$NON-NLS-1$
            // Справка поставляется в бандлах EDT. JVM может освободить индекс при нехватке памяти.
            private static volatile SoftReference<DocumentationIndex> lastIndex = new SoftReference<>(null);

            private final IViewPart view;
            private final ToolBar bar;
            private Job activeSearch;
            private PlatformTypeSearchResult activeResult;

            PlatformValueTypeSearch(IViewPart view, ToolBar bar)
            {
                this.view = view;
                this.bar = bar;
                bar.addDisposeListener(e -> cancelSearch());
            }

            private void cancelSearch()
            {
                if (activeSearch != null)
                {
                    activeSearch.cancel();
                    activeSearch = null;
                }
                if (activeResult != null)
                {
                    activeResult.cancel();
                    activeResult = null;
                }
            }

            void start(SearchFragment fragment)
            {
                cancelSearch();
                Object store = Global.getField(view, "contentsStore"); //$NON-NLS-1$
                Object docProvider = Global.invoke(store, "getDocProvider"); //$NON-NLS-1$
                Object documentation = Global.invoke(store, "getDocumentationTree"); //$NON-NLS-1$
                Version version = selectedVersion(view);
                if (!(docProvider instanceof PlatformDocProvider provider) || !(documentation instanceof PlatformDocTree tree)
                    || version == null)
                {
                    Global.tempLog(LOG, "search unavailable: provider=" + (docProvider != null) //$NON-NLS-1$
                        + ", tree=" + (documentation != null) + ", version=" + version); //$NON-NLS-1$ //$NON-NLS-2$
                    findInPlatform(view, fragment.text());
                    return;
                }
                String language = BslSyntaxAssist.language();
                Display display = bar.getDisplay();
                activeSearch = Job.create(FIND_IN_PLATFORM, monitor ->
                {
                    Job job = Job.getJobManager().currentJob();
                    Runnable showResult;
                    try
                    {
                        List<PlatformDocTreeNode> nodes = documentationNodes(tree, monitor);
                        ArticleNames names = findType(provider, version, language, nodes, fragment);
                        Global.tempLog(LOG, "query=" + fragment.text() + ", version=" + version //$NON-NLS-1$ //$NON-NLS-2$
                            + ", language=" + language + ", type=" + names); //$NON-NLS-1$ //$NON-NLS-2$
                        if (names == null)
                            showResult = () -> findInPlatform(view, fragment.text());
                        else
                        {
                            List<String> typeNames = java.util.stream.Stream.of(names.russian(), names.english())
                                .filter(name -> name != null && !name.isBlank()).map(name -> name.toLowerCase(Locale.ROOT))
                                .distinct().toList();
                            PlatformTypeSearchResult searchResult = new PlatformTypeSearchResult(fragment.text(),
                                version, language, typeNames,
                                (searchMonitor, accept) -> findMatches(provider, version, language, nodes, typeNames, searchMonitor, accept));
                            showResult = () ->
                            {
                                activeResult = searchResult;
                                searchResult.show();
                            };
                        }
                    }
                    catch (OperationCanceledException error)
                    {
                        return Status.CANCEL_STATUS;
                    }
                    catch (IOException | RuntimeException | LinkageError error)
                    {
                        Global.tempLog(LOG, error.toString());
                        showResult = () -> ToastNotification.show(FIND_IN_PLATFORM,
                            "Не удалось прочитать статьи синтакс-помощника.", 8000); //$NON-NLS-1$
                    }
                    Runnable result = showResult;
                    display.asyncExec(() ->
                    {
                        if (!bar.isDisposed() && activeSearch == job)
                        {
                            activeSearch = null;
                            if (!monitor.isCanceled() && version.equals(selectedVersion(view)))
                                result.run();
                        }
                    });
                    return Status.OK_STATUS;
                });
                activeSearch.setUser(true);
                activeSearch.schedule();
            }

            private static List<PlatformDocTreeNode> documentationNodes(PlatformDocTree tree, IProgressMonitor monitor)
            {
                List<PlatformDocTreeNode> nodes = new ArrayList<>();
                Deque<PlatformDocTreeNode> pending = new ArrayDeque<>();
                pending.add(tree.getRootNode());
                while (!pending.isEmpty())
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    PlatformDocTreeNode node = pending.removeFirst();
                    pending.addAll(node.getChildren());
                    if (node.getId() != null && node.getPath() != null && !Boolean.TRUE.equals(node.getIsCatalog()))
                        nodes.add(node);
                }
                return nodes;
            }

            private static ArticleNames findType(PlatformDocProvider provider, Version version, String language,
                List<PlatformDocTreeNode> nodes, SearchFragment fragment) throws IOException
            {
                String text = fragment.text().strip();
                PlatformDocTreeNodeShortId article = fragment.article() == null ? null : fragment.article().toShortId();
                for (PlatformDocTreeNode node : nodes)
                {
                    PlatformDocTreeNodeId id = node.getId();
                    if (article != null && !id.toShortId().equals(article))
                        continue;
                    boolean primitive = id.getObjectType() == PlatformDocTreeNodeId.SHLANG
                        && PRIMITIVE_TYPE.matcher(node.getPath()).matches();
                    if (!primitive && (id.getObjectType() != PlatformDocTreeNodeId.OBJECT
                        || id.getSubObjectType() != PlatformDocTreeNodeId.UNKNOWN))
                        continue;
                    ArticleNames names = ArticleNames.from(node);
                    if (article == null && !text.equalsIgnoreCase(names.russian()) && !text.equalsIgnoreCase(names.english()))
                        continue;
                    if (primitive)
                        return names;
                    try
                    {
                        PlatformDocPageKind kind = provider.loadPage(node.getPath(), version, language).getKind();
                        if (kind == PlatformDocPageKind.TYPE || kind == PlatformDocPageKind.ENUM)
                            return names;
                    }
                    catch (FileNotFoundException error)
                    {
                        Global.tempLog(LOG, "type article missing: " + node.getPath()); //$NON-NLS-1$
                    }
                }
                return null;
            }

            private static void findMatches(PlatformDocProvider provider, Version version, String language,
                List<PlatformDocTreeNode> nodes, List<String> queries, IProgressMonitor monitor,
                Consumer<PlatformTypeSearchResult.Entry> accept) throws IOException
            {
                Global.tempLog(LOG, "whole-word type search: names=" + queries); //$NON-NLS-1$
                DocumentationIndex index = lastIndex.get();
                if (index != null && index.provider() == provider && index.version().equals(version)
                    && index.language().equals(language))
                {
                    Global.tempLog(LOG, "type index hit: articles=" + index.articles().size()); //$NON-NLS-1$
                    for (IndexedArticle article : index.articles())
                    {
                        if (monitor.isCanceled())
                            throw new OperationCanceledException();
                        collectMatch(article, queries, accept);
                    }
                    return;
                }

                List<IndexedArticle> articles = new ArrayList<>();
                Set<String> visited = new HashSet<>();
                int missing = 0;
                String firstMissing = null;
                for (PlatformDocTreeNode node : nodes)
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    String path = node.getPath();
                    char kind = node.getId().getSubObjectType();
                    if ((kind != PlatformDocTreeNodeId.ATTRIBUTE && kind != PlatformDocTreeNodeId.METHOD
                        && kind != PlatformDocTreeNodeId.CONSTRUCTOR && kind != PlatformDocTreeNodeId.EVENT
                        && kind != PlatformDocTreeNodeId.FORM_PARAMETER && kind != PlatformDocTreeNodeId.QUERY_TABLE_PARAMETER)
                        || !visited.add(path))
                        continue;
                    try
                    {
                        IndexedArticle article = indexArticle(provider.loadPage(path, version, language), node, language);
                        if (article != null)
                        {
                            articles.add(article);
                            collectMatch(article, queries, accept);
                        }
                    }
                    catch (FileNotFoundException error)
                    {
                        if (missing++ == 0)
                            firstMissing = path;
                    }
                }
                Global.tempLog(LOG, "articles=" + visited.size() + ", missing=" + missing //$NON-NLS-1$ //$NON-NLS-2$
                    + ", firstMissing=" + firstMissing + ", indexed=" + articles.size()); //$NON-NLS-1$ //$NON-NLS-2$
                if (missing > 0 && missing == visited.size())
                    throw new IOException("No documentation pages for " + version + " (" + language + ")"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                if (missing == 0 && !monitor.isCanceled())
                    lastIndex = new SoftReference<>(new DocumentationIndex(provider, version, language, List.copyOf(articles)));
            }

            private static IndexedArticle indexArticle(PlatformDocPage page, PlatformDocTreeNode node, String language)
            {
                PlatformDocPageKind kind = page.getKind();
                switch (kind)
                {
                case PROPERTY, FUNCTION, PROCEDURE, CONSTRUCTOR, EVENT, FORM_PARAMETER, QUERY_TABLE_PARAMETER:
                    break;
                default:
                    return null;
                }
                String content = page.getValue("content"); //$NON-NLS-1$
                if (content == null)
                    return null;
                List<DeclaredType> types = new ArrayList<>();
                Matcher fields = TYPE_FIELD.matcher(content);
                while (fields.find())
                {
                    String value = page.getValue(fields.group(1));
                    if (value == null)
                        continue;
                    String type = plainText(value).toLowerCase(Locale.ROOT);
                    String parameterId = fields.group("parameter"); //$NON-NLS-1$
                    String parameterName = null;
                    if (parameterId != null)
                    {
                        String name = page.getValue(parameterId);
                        parameterName = name == null ? "" : plainText(name).strip(); //$NON-NLS-1$
                        if (parameterName.isEmpty())
                        {
                            Global.tempLog(LOG, "parameter name missing: " + parameterId + ", title=" //$NON-NLS-1$ //$NON-NLS-2$
                                + page.getValue(PlatformDocPage.TITLE));
                            parameterName = "№ " + (Integer.parseInt(fields.group("index")) + 1); //$NON-NLS-1$ //$NON-NLS-2$
                        }
                    }
                    types.add(new DeclaredType(type, parameterName));
                }
                return types.isEmpty() ? null : new IndexedArticle(resultLabel(node, language), node.getPath(), kind, List.copyOf(types));
            }

            private static String plainText(String value)
            {
                return value.indexOf('<') < 0 ? value : HTML_TAG.matcher(value).replaceAll(""); //$NON-NLS-1$
            }

            private static boolean containsTypeName(String type, List<String> queries)
            {
                for (String query : queries)
                {
                    for (int start = type.indexOf(query); start >= 0; start = type.indexOf(query, start + 1))
                    {
                        if (IdentifierSelectionSupport.isWholeWordMatch(type, start, start + query.length()))
                            return true;
                    }
                }
                return false;
            }

            private static void collectMatch(IndexedArticle article, List<String> queries, Consumer<PlatformTypeSearchResult.Entry> accept)
            {
                boolean returnType = false;
                Set<String> parameters = null;
                for (DeclaredType field : article.types())
                {
                    if (!containsTypeName(field.type(), queries))
                        continue;
                    switch (article.kind())
                    {
                    case PROPERTY:
                        accept.accept(article.entry("", true, false)); //$NON-NLS-1$
                        return;
                    case FORM_PARAMETER, QUERY_TABLE_PARAMETER:
                        accept.accept(article.entry("", false, true)); //$NON-NLS-1$
                        return;
                    default:
                        if (field.parameterName() == null)
                            returnType = true;
                        else
                        {
                            if (parameters == null)
                                parameters = new LinkedHashSet<>();
                            parameters.add(field.parameterName());
                        }
                    }
                }
                if (returnType || parameters != null)
                    accept.accept(article.entry(parameters == null ? "" : String.join(", ", parameters), returnType, parameters != null)); //$NON-NLS-1$ //$NON-NLS-2$
            }

            private static String resultLabel(PlatformDocTreeNode node, String language)
            {
                String title = node.getName(language);
                if (title == null || title.isBlank())
                    title = node.getName("ru".equals(language) ? "en" : "ru"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                PlatformDocTreeNode parent = node.getParent();
                while (parent != null && parent.getId() == null)
                    parent = parent.getParent();
                String owner = parent == null ? null : parent.getName(language);
                if (title == null || title.isBlank())
                    return node.getPath();
                return owner == null || owner.isBlank() ? title : owner + "." + title; //$NON-NLS-1$
            }

            private record DeclaredType(String type, String parameterName) {}

            private record IndexedArticle(String name, String path, PlatformDocPageKind kind, List<DeclaredType> types)
            {
                PlatformTypeSearchResult.Entry entry(String parameterNames, boolean matchesValue, boolean matchesParameter)
                {
                    return new PlatformTypeSearchResult.Entry(name, path, kind, parameterNames, matchesValue, matchesParameter);
                }
            }

            private record DocumentationIndex(PlatformDocProvider provider, Version version, String language, List<IndexedArticle> articles) {}
        }
    }

    private static boolean isTypeMember(PlatformDocTreeNodeId article)
    {
        return article != null && article.getObjectType() == PlatformDocTreeNodeId.OBJECT
            && (article.getSubObjectType() == PlatformDocTreeNodeId.METHOD
                || article.getSubObjectType() == PlatformDocTreeNodeId.ATTRIBUTE);
    }

    private record SearchFragment(String text, PlatformDocTreeNodeId article, boolean template, ArticleNames receiverType)
    {
        static SearchFragment literal(String text)
        {
            return new SearchFragment(text, null, false, null);
        }
    }

    private record ArticleNames(String russian, String english, boolean template)
    {
        private static final Pattern TEMPLATE_TITLE = Pattern.compile("^(.+?)\\.<[^<>]+>$"); //$NON-NLS-1$

        static String templateBase(String title)
        {
            if (title == null)
                return null;
            Matcher template = TEMPLATE_TITLE.matcher(title);
            return template.matches() ? template.group(1) : null;
        }

        static ArticleNames from(PlatformDocTreeNode node)
        {
            String ruTitle = node.getName("ru"); //$NON-NLS-1$
            String enTitle = node.getName("en"); //$NON-NLS-1$
            String ru = templateBase(ruTitle);
            String en = templateBase(enTitle);
            if (ru != null || en != null)
                return new ArticleNames(ru, en, true);
            if (node.getId().getObjectType() == PlatformDocTreeNodeId.SHLANG)
                return new ArticleNames(ruTitle, enTitle, false);
            return new ArticleNames(node.getElementName(true), node.getElementName(false), false);
        }

        String inLanguage(String language)
        {
            boolean russianPreferred = "ru".equals(language); //$NON-NLS-1$
            String name = russianPreferred ? russian : english;
            return name != null && !name.isBlank() ? name : russianPreferred ? english : russian;
        }
    }

    /** Перенос списка изменений из ирСинтаксПомощник на основе локального V8Update.htm. */
    private static final class PlatformChanges extends HTMLEditorKit.ParserCallback
    {
        private static final String TITLE = "История изменений"; //$NON-NLS-1$
        private static final String LOG = "syntax-assist-platform-changes"; //$NON-NLS-1$
        private static final String ENTERPRISE_PLATFORM =
            "com._1c.g5.v8.dt.platform.services.core.runtimeType.EnterprisePlatform"; //$NON-NLS-1$
        private static final Pattern VERSION_IN_TITLE = Pattern.compile("\\b\\d+(?:\\.\\d+){2,3}\\b"); //$NON-NLS-1$

        private final List<Change> changes = new ArrayList<>();
        private final List<String> cells = new ArrayList<>();
        private final List<String> links = new ArrayList<>();
        private String section = ""; //$NON-NLS-1$
        private String heading = ""; //$NON-NLS-1$
        private String anchor;
        private String version;
        private StringBuilder headingText;
        private StringBuilder cellText;
        private boolean headerRow;
        private int columnCount;
        private int tableDepth;
        private Change previous;

        static void open(IViewPart view, Shell parent)
        {
            Version version = BrowserMenu.selectedVersion(view);
            if (version == null)
            {
                ToastNotification.show(TITLE, "Выберите версию платформы в синтакс-помощнике.", 8000); //$NON-NLS-1$
                return;
            }
            Display display = parent.getDisplay();
            Job.create(TITLE, monitor ->
            {
                try
                {
                    ReleaseNotes source = findReleaseNotes(version);
                    if (source == null)
                        throw new IOException("Файл V8Update.htm для версии " + version + " не найден."); //$NON-NLS-1$ //$NON-NLS-2$
                    PlatformChanges parser = new PlatformChanges();
                    try (var reader = Files.newBufferedReader(source.file(), StandardCharsets.UTF_8))
                    {
                        new ParserDelegator().parse(reader, parser, true);
                    }
                    if (parser.changes.isEmpty())
                        throw new IOException("В файле V8Update.htm не найдены таблицы изменений."); //$NON-NLS-1$
                    List<ChangeRow> rows = parser.changes.stream().map(change -> toRow(source, change)).toList();
                    display.asyncExec(() ->
                    {
                        if (!parent.isDisposed())
                            new ChangesWindow(parent, source.build(), rows).open();
                    });
                    return Status.OK_STATUS;
                }
                catch (IOException | RuntimeException | LinkageError error)
                {
                    display.asyncExec(() ->
                    {
                        if (!parent.isDisposed())
                            ToastNotification.show(TITLE, error.getMessage(), 8000);
                    });
                    return Status.OK_STATUS;
                }
            }).schedule();
        }

        private record ReleaseNotes(Path file, String build)
        {
            String webUrl()
            {
                String release = build.replace('.', '_');
                return "https://dl03.1c.ru/content/Platform/" + release + "/1cv8upd_" + release + ".htm"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
        }

        private static ReleaseNotes findReleaseNotes(Version version)
        {
            IRuntimeInstallationManager manager = ServiceAccess.get(IRuntimeInstallationManager.class,
                ServiceProperties.named(ENTERPRISE_PLATFORM));
            if (manager == null)
                return null;
            for (RuntimeInstallation installation : manager.getAllRegistered().stream()
                .filter(item -> version.equals(item.getVersion()))
                .sorted(Comparator.comparingInt(RuntimeInstallation::getBuild).reversed().thenComparing(RuntimeInstallation::getName))
                .toList())
            {
                java.net.URI location = installation.getLocation();
                if (location == null || !"file".equalsIgnoreCase(location.getScheme())) //$NON-NLS-1$
                    continue;
                Path root = Path.of(location);
                if (root.getFileName() != null && "bin".equalsIgnoreCase(root.getFileName().toString())) //$NON-NLS-1$
                    root = root.getParent();
                Path file = root.resolve("docs/ru/V8Update.htm"); //$NON-NLS-1$
                if (Files.isRegularFile(file))
                    return new ReleaseNotes(file, installation.getVersionWithBuild());
            }
            return null;
        }

        @Override
        public void handleStartTag(HTML.Tag tag, MutableAttributeSet attributes, int position)
        {
            if (tag == HTML.Tag.TABLE)
            {
                if (tableDepth++ == 0)
                {
                    section = heading;
                    columnCount = 0;
                    previous = null;
                }
                return;
            }
            if (tableDepth == 0 && isHeading(tag))
                headingText = new StringBuilder();
            if (tableDepth != 1)
                return;
            if (tag == HTML.Tag.TR)
            {
                cells.clear();
                links.clear();
                anchor = null;
                headerRow = false;
                Object title = attributes.getAttribute(HTML.Attribute.TITLE);
                Matcher matcher = VERSION_IN_TITLE.matcher(title == null ? "" : title.toString()); //$NON-NLS-1$
                version = matcher.find() ? matcher.group() : ""; //$NON-NLS-1$
            }
            if (tag == HTML.Tag.TH || tag == HTML.Tag.TD)
            {
                headerRow |= tag == HTML.Tag.TH;
                cellText = new StringBuilder();
            }
            if (tag == HTML.Tag.A && cellText != null)
            {
                Object name = attributes.getAttribute(HTML.Attribute.NAME);
                Object href = attributes.getAttribute(HTML.Attribute.HREF);
                if (cells.isEmpty() && anchor == null && name != null)
                    anchor = name.toString();
                if (href != null)
                    links.add(href.toString());
            }
        }

        @Override
        public void handleEndTag(HTML.Tag tag, int position)
        {
            if (tag == HTML.Tag.TABLE)
            {
                tableDepth--;
                return;
            }
            if (tableDepth == 0 && headingText != null && isHeading(tag))
            {
                String text = headingText.toString().strip();
                if (!text.isEmpty())
                    heading = text;
                headingText = null;
            }
            if (tableDepth != 1)
                return;
            if (tag == HTML.Tag.P && cellText != null)
                cellText.append(' ');
            if ((tag == HTML.Tag.TH || tag == HTML.Tag.TD) && cellText != null)
            {
                cells.add(cellText.toString().strip());
                cellText = null;
            }
            if (tag == HTML.Tag.TR)
                finishRow();
        }

        @Override
        public void handleSimpleTag(HTML.Tag tag, MutableAttributeSet attributes, int position)
        {
            if (tag == HTML.Tag.BR && cellText != null)
                cellText.append(' ');
        }

        @Override
        public void handleText(char[] text, int position)
        {
            StringBuilder output = tableDepth == 0 ? headingText : cellText;
            if (output != null)
                output.append(text);
        }

        private static boolean isHeading(HTML.Tag tag)
        {
            return tag == HTML.Tag.H1 || tag == HTML.Tag.H2 || tag == HTML.Tag.H3 || tag == HTML.Tag.H4
                || tag == HTML.Tag.H5 || tag == HTML.Tag.H6 || tag == HTML.Tag.P;
        }

        private void finishRow()
        {
            if (headerRow)
            {
                columnCount = cells.size();
                previous = null;
            }
            else if (cells.size() == columnCount && columnCount == 4)
            {
                previous = new Change(section, cells.get(0), version, anchor, cells.get(1), cells.get(2), cells.get(3));
                changes.add(previous);
            }
            else if (cells.size() == columnCount && columnCount == 3)
            {
                previous = new Change(section, section, version, null, cells.get(2), cells.get(1), cells.get(0));
                changes.add(previous);
            }
            else if (previous != null && !cells.isEmpty())
            {
                previous.notes.add(String.join(" ", cells).strip()); //$NON-NLS-1$
                previous.links.addAll(links);
            }
        }

        private static final class Change
        {
            final String section;
            final String feature;
            final String version;
            final String anchor;
            final String after;
            final String before;
            final String effect;
            final List<String> notes = new ArrayList<>();
            final List<String> links = new ArrayList<>();

            Change(String section, String feature, String version, String anchor, String after, String before, String effect)
            {
                this.section = section;
                this.feature = feature;
                this.version = version;
                this.anchor = anchor;
                this.after = after;
                this.before = before;
                this.effect = effect;
            }
        }

        private enum ChangeColumn
        {
            SECTION("Раздел", "sectionCompact", 80, true), //$NON-NLS-1$ //$NON-NLS-2$
            FEATURE("Функциональность", "featureCompact", 95, true), //$NON-NLS-1$ //$NON-NLS-2$
            VERSION("Версия", "versionCompact", 45, true), //$NON-NLS-1$ //$NON-NLS-2$
            LOCAL_LINK("Ссылка локальная", "localLink", 82, true), //$NON-NLS-1$ //$NON-NLS-2$
            WEB_LINK("Ссылка веб", "webLink", 75, true), //$NON-NLS-1$ //$NON-NLS-2$
            AFTER("Как стало", "after", 235, false), //$NON-NLS-1$ //$NON-NLS-2$
            BEFORE("Как было", "before", 190, false), //$NON-NLS-1$ //$NON-NLS-2$
            EFFECT("Результат изменения", "effect", 185, false), //$NON-NLS-1$ //$NON-NLS-2$
            NOTES("Примечание", "notesCompact", 80, true), //$NON-NLS-1$ //$NON-NLS-2$
            DOCUMENTATION_LINKS("Ссылки", "linksCompact", 65, true); //$NON-NLS-1$ //$NON-NLS-2$

            final String header;
            final String widthKey;
            final int defaultWidth;
            final boolean compact;

            ChangeColumn(String header, String widthKey, int defaultWidth, boolean compact)
            {
                this.header = header;
                this.widthKey = widthKey;
                this.defaultWidth = defaultWidth;
                this.compact = compact;
            }

            boolean containsLinks()
            {
                return this == LOCAL_LINK || this == WEB_LINK || this == DOCUMENTATION_LINKS;
            }
        }

        private record ChangeRow(List<String> cells, String filterText) {}

        private static ChangeRow toRow(ReleaseNotes source, Change change)
        {
            String localLink = ""; //$NON-NLS-1$
            String webLink = ""; //$NON-NLS-1$
            if (change.anchor != null && !change.anchor.isBlank())
            {
                String fragment = "#" + java.net.URLEncoder.encode(change.anchor, StandardCharsets.UTF_8) //$NON-NLS-1$
                    .replace("+", "%20"); //$NON-NLS-1$ //$NON-NLS-2$
                localLink = source.file().toUri().toASCIIString() + fragment;
                webLink = source.webUrl() + fragment;
            }
            List<String> documentationLinks = new ArrayList<>();
            java.net.URI base = java.net.URI.create(source.webUrl());
            for (String link : change.links)
            {
                try
                {
                    java.net.URI target = base.resolve(link);
                    if ("https".equalsIgnoreCase(target.getScheme()) || "http".equalsIgnoreCase(target.getScheme())) //$NON-NLS-1$ //$NON-NLS-2$
                        documentationLinks.add(target.toASCIIString());
                }
                catch (IllegalArgumentException error)
                {
                }
            }
            List<String> cells = List.of(change.section, change.feature, change.version, localLink, webLink,
                change.after, change.before, change.effect, String.join("\n", change.notes), //$NON-NLS-1$
                String.join("\n", documentationLinks)); //$NON-NLS-1$
            return new ChangeRow(cells, String.join("\n", cells)); //$NON-NLS-1$
        }

        private static final class ChangesWindow extends Window
        {
            private static final String SETTINGS = "platformChanges"; //$NON-NLS-1$
            private static final String ORDER = "columnOrderWithSourceLinks"; //$NON-NLS-1$
            private static final ChangeColumn[] COLUMNS = ChangeColumn.values();
            private static final String[] WIDTH_KEYS = java.util.Arrays.stream(COLUMNS)
                .map(column -> column.widthKey).toArray(String[]::new);

            private final String build;
            private final List<ChangeRow> rows;
            private final IDialogSettings settings;
            private FilterInputBox filter;
            private TableViewer viewer;
            private Table table;
            private StyledText details;
            private FormTableInteraction interaction;
            private ChangeRow rememberedRow;
            private boolean applyingFilter;
            private int sortColumn = -1;
            private boolean ascending = true;
            private int filterGeneration;
            private Job filterJob;
            private FilterRequest requested;
            private VisibleChanges visible = new VisibleChanges(new VisibleChange[0], Map.of());

            private record FilterRequest(String text, int column, boolean ascending) {}

            private record VisibleChange(ChangeRow row, List<List<SmartMatcher.HighlightRange>> highlights)
            {
                List<SmartMatcher.HighlightRange> highlights(int column)
                {
                    return highlights.isEmpty() ? List.of() : highlights.get(column);
                }
            }

            private record VisibleChanges(VisibleChange[] rows, Map<ChangeRow, Integer> indices) {}

            ChangesWindow(Shell parent, String build, List<ChangeRow> rows)
            {
                super(parent);
                setShellStyle(SWT.SHELL_TRIM);
                this.build = build;
                this.rows = rows;
                IDialogSettings root = Activator.getDefault().getDialogSettings();
                IDialogSettings existing = root.getSection(SETTINGS);
                settings = existing != null ? existing : root.addNewSection(SETTINGS);
            }

            @Override
            protected void configureShell(Shell shell)
            {
                super.configureShell(shell);
                shell.setText(Global.withPluginWindowTitle(TITLE + " " + build)); //$NON-NLS-1$
            }

            @Override
            protected FillLayout getLayout()
            {
                return new FillLayout();
            }

            @Override
            protected Point getInitialSize()
            {
                Rectangle area = getShell().getMonitor().getClientArea();
                return new Point(area.width * 4 / 5, area.height * 4 / 5);
            }

            @Override
            protected Control createContents(Composite parent)
            {
                Composite content = new Composite(parent, SWT.NONE);
                content.setLayout(new GridLayout());
                FilterInputBox.Options options = new FilterInputBox.Options();
                options.scope = FilterInputBox.Scope.PLATFORM_CHANGES;
                filter = FilterInputBox.create(content, options, this::scheduleFilter);
                SearchBox searchBox = filter.widget();
                searchBox.setRunSearchOnTextChange(false);
                searchBox.addModifyListener(e -> scheduleFilter());

                Composite tableStack = new Composite(content, SWT.NONE);
                tableStack.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
                Composite columnHost = new Composite(tableStack, SWT.NONE);
                TableColumnLayout layout = new TableColumnLayout();
                columnHost.setLayout(layout);
                viewer = new TableViewer(columnHost, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE
                    | SWT.H_SCROLL | SWT.V_SCROLL | SWT.VIRTUAL);
                table = viewer.getTable();
                table.setHeaderVisible(true);
                ThemeAwareColors.applyGridLines(table);

                for (int i = 0; i < COLUMNS.length; i++)
                {
                    int index = i;
                    ChangeColumn definition = COLUMNS[i];
                    TableViewerColumn viewerColumn = new TableViewerColumn(viewer, SWT.NONE);
                    TableColumn column = viewerColumn.getColumn();
                    column.setText(definition.header);
                    int width = FormTableColumnState.readWidth(settings, definition.widthKey, definition.defaultWidth, 45);
                    layout.setColumnData(column, new ColumnPixelData(width, true, true));
                    viewerColumn.setLabelProvider(new SelectionAwareStyledCellLabelProvider(new ChangeLabel(i)));
                    column.addListener(SWT.Selection, e ->
                    {
                        ascending = sortColumn != index || !ascending;
                        sortColumn = index;
                        table.setSortColumn(column);
                        table.setSortDirection(ascending ? SWT.UP : SWT.DOWN);
                        scheduleFilter();
                    });
                }
                viewer.setContentProvider(ArrayContentProvider.getInstance());

                interaction = new FormTableInteraction(table, viewer, (item, index) ->
                    item.getData() instanceof VisibleChange row ? row.row().cells().get(index) : ""); //$NON-NLS-1$
                TableColumn[] columns = table.getColumns();
                FormTableColumnState.loadOrder(settings, ORDER, table);
                interaction.setFixedWidthColumns(index -> COLUMNS[index].compact);
                interaction.setOwnerDrawColumns(columns);
                boolean savedWidths = java.util.Arrays.stream(WIDTH_KEYS).anyMatch(key -> settings.get(key) != null);
                interaction.install(savedWidths);
                for (ChangeColumn definition : COLUMNS)
                    if (definition.containsLinks())
                        interaction.setHeaderTooltipExtra(columns[definition.ordinal()],
                            "Открыть ссылку двойным щелчком или клавишей Enter"); //$NON-NLS-1$

                details = new StyledText(content, SWT.BORDER | SWT.READ_ONLY | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
                GridData detailLayout = new GridData(SWT.FILL, SWT.FILL, true, false);
                detailLayout.heightHint = details.getLineHeight() * 4;
                details.setLayoutData(detailLayout);
                viewer.addSelectionChangedListener(e ->
                {
                    if (!applyingFilter && e.getStructuredSelection().getFirstElement() instanceof VisibleChange row)
                        rememberedRow = row.row();
                    updateDetails();
                });
                table.addListener(SWT.MouseDown, e -> updateDetails());
                table.addListener(SWT.KeyDown, e -> updateDetails());
                table.addListener(SWT.DefaultSelection, e -> openLinks());
                table.addDisposeListener(e ->
                {
                    if (filterJob != null)
                        filterJob.cancel();
                });
                FilterInputBoxListNavigation.installTableNavigation(filter.inputControl(), table, null, true);
                scheduleFilter();
                filter.scheduleFocusWhenReady();
                getShell().addListener(SWT.Show, e -> table.getDisplay().asyncExec(() ->
                {
                    if (table.isDisposed())
                        return;
                    String geometry = "build=" + build + " shell=" + getShell().getClientArea() //$NON-NLS-1$ //$NON-NLS-2$
                        + " content=" + content.getBounds() + " stack=" + tableStack.getBounds() //$NON-NLS-1$ //$NON-NLS-2$
                        + " table=" + table.getBounds() + " restoredWidths=" + savedWidths //$NON-NLS-1$ //$NON-NLS-2$
                        + " widths=" + columnWidths(); //$NON-NLS-1$
                    CompletableFuture.runAsync(() -> {});
                }));
                return content;
            }

            @Override
            public boolean close()
            {
                if (table != null && !table.isDisposed())
                {
                    FormTableColumnState.saveOrderAndWidths(settings, ORDER, WIDTH_KEYS, table.getColumns(), table);
                    String widths = columnWidths();
                    CompletableFuture.runAsync(() -> {}); //$NON-NLS-1$
                }
                return super.close();
            }

            private String columnWidths()
            {
                return java.util.Arrays.toString(java.util.Arrays.stream(table.getColumns()).mapToInt(TableColumn::getWidth).toArray());
            }

            private void scheduleFilter()
            {
                if (table == null || table.isDisposed())
                    return;
                FilterRequest request = new FilterRequest(filter.getText().strip(), sortColumn, ascending);
                if (request.equals(requested))
                    return;
                boolean opening = requested == null;
                requested = request;
                int generation = ++filterGeneration;
                if (filterJob != null)
                    filterJob.cancel();
                Display display = table.getDisplay();
                filterJob = Job.create(TITLE, monitor ->
                {
                    long started = System.nanoTime();
                    VisibleChanges result = computeVisible(rows, request, monitor);
                    if (monitor.isCanceled())
                        return Status.CANCEL_STATUS;
                    display.asyncExec(() -> showFiltered(result, generation));
                    return Status.OK_STATUS;
                });
                filterJob.setSystem(true);
                filterJob.schedule(opening ? 0 : SEARCH_DEBOUNCE_MS);
            }

            /**
             * Модель для виртуальной таблицы. Отбор, сортировка, диапазоны подсветки
             * и индекс восстановления выделения считаются одним фоновым заданием.
             */
            private static VisibleChanges computeVisible(List<ChangeRow> rows, FilterRequest request, IProgressMonitor monitor)
            {
                SmartMatcher matcher = new SmartMatcher(request.text());
                List<VisibleChange> filtered = new ArrayList<>();
                for (ChangeRow row : rows)
                {
                    checkCanceled(monitor);
                    if (!matcher.matches(row.filterText()))
                        continue;
                    List<List<SmartMatcher.HighlightRange>> highlights = matcher.isEmpty ? List.of()
                        : row.cells().stream().map(matcher::getHighlightRanges).toList();
                    filtered.add(new VisibleChange(row, highlights));
                }
                if (request.column() >= 0)
                    filtered.sort((left, right) ->
                    {
                        checkCanceled(monitor);
                        int column = request.column();
                        String first = left.row().cells().get(column);
                        String second = right.row().cells().get(column);
                        return request.ascending() ? first.compareToIgnoreCase(second) : second.compareToIgnoreCase(first);
                    });
                Map<ChangeRow, Integer> indices = new IdentityHashMap<>();
                for (int i = 0; i < filtered.size(); i++)
                {
                    checkCanceled(monitor);
                    indices.put(filtered.get(i).row(), i);
                }
                return new VisibleChanges(filtered.toArray(VisibleChange[]::new), indices);
            }

            private static void checkCanceled(IProgressMonitor monitor)
            {
                if (monitor.isCanceled())
                    throw new OperationCanceledException();
            }

            private void showFiltered(VisibleChanges result, int generation)
            {
                if (table.isDisposed() || generation != filterGeneration)
                    return;
                long started = System.nanoTime();
                filterJob = null;
                visible = result;
                applyingFilter = true;
                try
                {
                    table.deselectAll();
                    viewer.setInput(result.rows());
                    Integer index = result.indices().get(rememberedRow);
                    if (index != null)
                    {
                        interaction.selectCell(table.getItem(index), Math.max(0, interaction.activeColumn()));
                        table.showSelection();
                    }
                }
                finally
                {
                    applyingFilter = false;
                }
                updateDetails();
                long elapsed = (System.nanoTime() - started) / 1_000L;
                CompletableFuture.runAsync(() -> {}); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }

            private void updateDetails()
            {
                int index = table.getSelectionIndex();
                int column = interaction.activeColumn();
                StyledString styled = index >= 0 && index < visible.rows().length && column >= 0
                    ? styled(visible.rows()[index], column, details) : new StyledString();
                if (!styled.getString().equals(details.getText()))
                    details.setText(styled.getString());
                details.setStyleRanges(styled.getStyleRanges());
            }

            private void openLinks()
            {
                int index = table.getSelectionIndex();
                int column = interaction.activeColumn();
                if (column < 0 || !COLUMNS[column].containsLinks() || index < 0 || index >= visible.rows().length)
                    return;
                List<String> links = visible.rows()[index].row().cells().get(column).lines().toList();
                if (links.isEmpty())
                    return;
                if (links.size() == 1)
                {
                    openLink(links.get(0));
                    return;
                }
                Menu menu = new Menu(getShell(), SWT.POP_UP);
                for (String link : links)
                {
                    MenuItem item = new MenuItem(menu, SWT.PUSH);
                    item.setText(link);
                    item.addListener(SWT.Selection, e -> openLink(link));
                }
                menu.addListener(SWT.Hide, e -> table.getDisplay().asyncExec(() ->
                {
                    if (!menu.isDisposed())
                        menu.dispose();
                }));
                menu.setLocation(table.getDisplay().getCursorLocation());
                menu.setVisible(true);
            }

            private void openLink(String url)
            {
                if (!"win32".equals(SWT.getPlatform()) || !url.startsWith("file:")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    Program.launch(url);
                    return;
                }

                // Program.launch отдаёт file: в ShellExecuteEx. Ассоциация файла при таком запуске
                // может потерять #якорь. Program.execute передаёт целый URL командой обработчика HTM.
                Shell shell = getShell();
                Display display = shell.getDisplay();
                CompletableFuture.runAsync(() ->
                {
                    boolean opened = false;
                    try
                    {
                        Program browser = Program.findProgram(".htm"); //$NON-NLS-1$
                        opened = browser != null && browser.execute(url);
                    }
                    catch (RuntimeException | LinkageError error)
                    {
                    }
                    if (!opened && !display.isDisposed())
                        display.asyncExec(() ->
                        {
                            if (!shell.isDisposed())
                                ToastNotification.show(TITLE, "Не удалось открыть локальную ссылку в браузере.", 8000); //$NON-NLS-1$
                        });
                });
            }

            private static StyledString styled(VisibleChange row, int column, Control control)
            {
                StyledString text = new StyledString(row.row().cells().get(column));
                SmartMatchHighlight.applyRanges(text, row.highlights(column), control);
                return text;
            }

            private final class ChangeLabel extends LabelProvider implements IStyledLabelProvider
            {
                private final int index;

                ChangeLabel(int index)
                {
                    this.index = index;
                }

                @Override
                public StyledString getStyledText(Object element)
                {
                    return styled((VisibleChange)element, index, table);
                }
            }
        }
    }

    private static final class ModuleSearch
    {
        private static final String TITLE = "Найти в модулях"; //$NON-NLS-1$

        static void start(SearchFragment fragment)
        {
            try
            {
                if (isTypeMember(fragment.article()))
                {
                    ArticleNames type = fragment.receiverType();
                    String typeName = type != null ? type.inLanguage(BslSyntaxAssist.language()) : null;
                    if (typeName == null || typeName.isBlank())
                        throw new IllegalStateException("Не удалось определить тип для «" + fragment.text() + "».");
                    String qualifiedName = typeName + "." + fragment.text(); //$NON-NLS-1$
                    ConfigSearchDialogHook.searchPlatformMember(fragment.text(), qualifiedName, type.inLanguage("ru")); //$NON-NLS-1$
                }
                else
                    ConfigSearchDialogHook.searchAllProjects(fragment.text(), fragment.article() != null || fragment.template());
            }
            catch (Exception | LinkageError error)
            {
                ToastNotification.show(TITLE, "Не удалось запустить поиск в модулях.", 8000); //$NON-NLS-1$
            }
        }
    }

    private static void scheduleApply(SearchBox searchBox, TreeViewer viewer, ContentsFilter filter,
        SmartOutlineLabelProvider smartLp, Object expandManager, int[] applyGeneration,
        AtomicReference<Job> runningJob)
    {
        if (searchBox == null || searchBox.isDisposed())
            return;
        Display display = searchBox.getDisplay();
        if (display == null || display.isDisposed())
            return;

        // Спусковой призрак SearchBox (фокус/очистка) иногда перезапускает пустой
        // запрос, когда фильтр уже снят: повторный asyncCollapseAll сворачивал узлы,
        // развернутые пользователем вручную. Такой вызов — заведомый no-op.
        String requestText = searchBox.getText();
        boolean emptyRequest = requestText == null || requestText.trim().isEmpty();
        if (emptyRequest && !filter.isActive())
            return;

        int generation = ++applyGeneration[0];
        display.timerExec(SEARCH_DEBOUNCE_MS, () ->
        {
            if (searchBox.isDisposed() || generation != applyGeneration[0])
                return;
            startCompute(searchBox, viewer, filter, smartLp, expandManager,
                applyGeneration, generation, runningJob);
        });
    }

    /**
     * Пустой запрос снимает фильтр сразу в UI (быстрый путь); непустой — запускает фоновый
     * {@link Job}: обход дерева вне UI-потока, построение множества видимых узлов, затем
     * атомарная подмена множества и обновление UI.
     */
    private static void startCompute(SearchBox searchBox, TreeViewer viewer, ContentsFilter filter,
        SmartOutlineLabelProvider smartLp, Object expandManager, int[] applyGeneration,
        int generation, AtomicReference<Job> runningJob)
    {
        String pattern = searchBox.getText().trim();

        Job previous = runningJob.getAndSet(null);
        if (previous != null)
            previous.cancel();

        if (pattern.isEmpty())
        {
            finalizeUi(viewer, filter, smartLp, expandManager, pattern, null, applyGeneration, generation);
            return;
        }

        Object input = viewer.getInput();
        ITreeContentProvider tcp = viewer.getContentProvider() instanceof ITreeContentProvider provider
            ? provider : null;
        ILabelProvider labels = filter.matchLabels();
        SmartMatcher matcher = new SmartMatcher(pattern);

        if (input == null || tcp == null || labels == null)
        {
            finalizeUi(viewer, filter, smartLp, expandManager, pattern, null, applyGeneration, generation);
            return;
        }

        final Job[] jobHolder = new Job[1];
        jobHolder[0] = Job.create("Комфорт: фильтр содержания синтакс-помощника", monitor -> //$NON-NLS-1$
        {
            Set<Object> visible = computeVisible(input, tcp, labels, matcher, monitor);
            if (monitor.isCanceled() || visible == null)
                return Status.CANCEL_STATUS;

            Display display = viewer.getControl() != null && !viewer.getControl().isDisposed()
                ? viewer.getControl().getDisplay() : null;
            if (display == null || display.isDisposed())
                return Status.CANCEL_STATUS;
            display.asyncExec(() ->
            {
                if (viewer.getControl().isDisposed() || generation != applyGeneration[0])
                    return;
                runningJob.compareAndSet(jobHolder[0], null);
                if (viewer.getInput() != input)
                {
                    // Дерево пересобрано (смена версии/языка справки): множество из старых
                    // узлов бесполезно — пересчитать по актуальному input'у.
                    scheduleApply(searchBox, viewer, filter, smartLp, expandManager,
                        applyGeneration, runningJob);
                    return;
                }
                finalizeUi(viewer, filter, smartLp, expandManager, pattern, visible,
                    applyGeneration, generation);
            });
            return Status.OK_STATUS;
        });
        jobHolder[0].setSystem(true);
        jobHolder[0].setPriority(Job.DECORATE);
        runningJob.set(jobHolder[0]);
        jobHolder[0].schedule();
    }

    /**
     * Обход дерева вне UI-потока. Возвращает множество видимых узлов: совпавшие по подписи
     * плюс все их предки до корня. Отмена проверяется порциями; циклы страхуются реестром
     * посещённых узлов.
     */
    private static Set<Object> computeVisible(Object root, ITreeContentProvider tcp,
        ILabelProvider labels, SmartMatcher matcher, IProgressMonitor monitor)
    {
        Set<Object> visible = Collections.newSetFromMap(new IdentityHashMap<>());
        Map<Object, Boolean> visited = new IdentityHashMap<>();
        Deque<Object> stack = new ArrayDeque<>();
        stack.push(root);
        int sinceCancelCheck = 0;

        while (!stack.isEmpty())
        {
            if (++sinceCancelCheck >= 256)
            {
                sinceCancelCheck = 0;
                if (monitor.isCanceled())
                    return null;
            }

            Object element = stack.pop();
            Boolean seen = visited.put(element, Boolean.TRUE);
            if (seen != null)
                continue;

            String text = labels.getText(element);
            if (text != null && !text.isEmpty() && matcher.matches(text))
                addWithAncestors(visible, tcp, element);

            Object[] children = tcp.getChildren(element);
            if (children != null)
                for (Object child : children)
                    if (child != null && !visited.containsKey(child))
                        stack.push(child);
        }
        return visible;
    }

    /** Узел и все его предки до корня становятся видимыми; предки уже во множестве — стоп. */
    private static void addWithAncestors(Set<Object> visible, ITreeContentProvider tcp, Object element)
    {
        Object current = element;
        while (current != null && visible.add(current))
            current = tcp.getParent(current);
    }

    /**
     * Применение готового результата в UI: подмена множества, паттерн подсветки, refresh,
     * перезапуск асинхронного раскрытия/сворачивания — порядок как в штатном search(String).
     */
    private static void finalizeUi(TreeViewer viewer, ContentsFilter filter,
        SmartOutlineLabelProvider smartLp, Object expandManager, String pattern,
        Set<Object> visible, int[] applyGeneration, int generation)
    {
        try
        {
            if (viewer.getControl() == null || viewer.getControl().isDisposed()
                || generation != applyGeneration[0])
                return;

            boolean filtering = visible != null;
            filter.setVisible(filtering ? visible : null);
            smartLp.setHighlightPattern(pattern);

            viewer.refresh();

            Global.invokeVoid(expandManager, "cancel"); //$NON-NLS-1$
            Global.invokeVoid(expandManager, filtering ? "asyncExpandAll" : "asyncCollapseAll", //$NON-NLS-1$ //$NON-NLS-2$
                EXPAND_STEP);
        }
        catch (RuntimeException e)
        {
            Global.logError(TAG, "finalizeUi", e); //$NON-NLS-1$
        }
    }

    /**
     * Узел виден, если он есть в готовом множестве (считается в фоне, см.
     * {@link #computeVisible}); пустой фильтр пропускает всё. Никакого обхода поддеревьев
     * в UI-потоке.
     */
    private static final class ContentsFilter extends ViewerFilter
    {
        /** Подписи для матчинга — штатный label provider (getText() без SWT). */
        private volatile ILabelProvider matchLabels;

        /** Видимые узлы последнего завершённого расчёта; {@code null} — фильтр неактивен. */
        private volatile Set<Object> visible;

        void setVisible(Set<Object> newVisible)
        {
            visible = newVisible;
        }

        boolean isActive()
        {
            return visible != null;
        }

        ILabelProvider matchLabels()
        {
            return matchLabels;
        }

        void setMatchLabels(ILabelProvider labels)
        {
            matchLabels = labels;
        }

        @Override
        public boolean select(Viewer viewer, Object parentElement, Object element)
        {
            Set<Object> currentVisible = visible;
            if (currentVisible == null)
                return true;
            return currentVisible.contains(element);
        }
    }

    /**
     * Подчёркивание ссылок панели «Синтакс-помощник» — только при наведении, единообразно
     * во всех браузерах панели (описание страниц и результаты поиска).
     *
     * <p><b>Почему.</b> Страницы — HTML во встроенном браузере (JavaFX WebView): ссылки
     * строятся как обычные {@code <a href>} без класса, а в {@code view.css} для {@code a}
     * заданы только цвета — подчёркивание остаётся браузерным умолчанием. В настройках EDT
     * управляется только цвет ссылок, не {@code text-decoration}. Подчёркивания подряд идущих
     * ссылок в тексте (особенно в результатах поиска) сливаются в сплошную линию.
     *
     * <p><b>Механика.</b> У панели «Синтакс-помощник» ДВА независимых экземпляра
     * {@code SyntaxAssistBrowser} (декомпиляция bsl.ui): {@code SyntaxAssistDescriptionPanel
     * .getBrowser()} — страницы описаний, и {@code SyntaxAssistSearchPanel
     * .getSearchResultsBrowser()} — только {@code SearchResultsPageDescriptor} (своя фабрика,
     * свой список слушателей). Хук ставится на оба, независимо. После успешной загрузки
     * страницы (SUCCEEDED штатного load worker'а, FX-поток) браузер обновляет
     * {@code showedHistoryNode} и оповещает слушателей {@code addShowedPageChangedListener}.
     * Наш слушатель (Proxy по внутреннему интерфейсу {@code ISyntaxAssistBrowserListener} —
     * пакеты не экспортируются, поэтому только так) на каждый показ страницы, независимо от
     * типа дескриптора, вставляет в документ {@code <style>} c
     * {@code a:not(.title-link) { text-decoration: none }} (и подчёркиванием при
     * {@code :hover}/{@code :active}) — единый стиль что для описаний, что для результатов
     * поиска. Вставка идемпотентна (проверка по id элемента), повторные загрузки страницы
     * (обновление, история) безопасны. Скрипт исполняется package-private
     * {@code executeScript} — через {@link Global#invoke}.
     *
     * <p><b>Границы.</b> Заголовки страниц ({@code .title-link}) не трогаются — их правило
     * подчёркивания-при-наведении уже задано штатным {@code view.css}.
     */
    private static final class LinkStyle
    {
        private static final String LISTENER_CLASS =
            "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.browser.ISyntaxAssistBrowserListener"; //$NON-NLS-1$
        private static final String HIGHLIGHT_COLOR =
            "com._1c.g5.v8.dt.bsl.ui.SYNTAX_ASSIST_EXTERNAL_HIGHLIGHT_COLOR"; //$NON-NLS-1$
        private static final String HIGHLIGHT_LOG = "syntax-assist-type-highlight"; //$NON-NLS-1$
        private static final Map<Object, List<String>> ARTICLE_TYPE_NAMES =
            Collections.synchronizedMap(new WeakHashMap<>());
        private static final String TYPE_HIGHLIGHT_SCRIPT = """
            ({
                apply(names, color) {
                    if (!window.CSS || !CSS.highlights || typeof Highlight !== 'function') return -1;
                    const key = 'comfort-platform-type';
                    const observerKey = 'comfortPlatformTypeHighlightObserver';
                    if (document[observerKey]) {
                        document[observerKey].disconnect();
                        delete document[observerKey];
                    }
                    CSS.highlights.delete(key);
                    if (!names || !document.body) return 0;

                    const patterns = names.split('\\n').map(name =>
                        new RegExp(name.replace(/[.*+?^$(){}|[\\]\\\\]/g, '\\\\$&'), 'gi'));
                    const count = this.paint(key, patterns, color);
                    if (count) {
                        // Штатный поиск по странице меняет текстовые узлы при окраске найденного.
                        const observer = new MutationObserver(() => this.paint(key, patterns, color));
                        observer.observe(document.body, { childList: true, characterData: true, subtree: true });
                        document[observerKey] = observer;
                    }
                    return count;
                },
                paint(key, patterns, color) {
                    const highlight = new Highlight();
                    // Те же границы, что у IdentifierSelectionSupport: буквы, цифры и подчёркивание.
                    const identifier = /^[\\p{L}\\p{Nd}_]$/u;
                    function positionAt(nodes, offset) {
                        for (const node of nodes) {
                            if (offset <= node.length) return [node, offset];
                            offset -= node.length;
                        }
                    }

                    // TypeGroupContent.toViewHtml формирует этот блок с подписью «Тип:».
                    for (const field of document.querySelectorAll('.typegroup-refs')) {
                        const text = field.textContent;
                        const typesStart = text.indexOf(':') + 1;
                        const nodes = [];
                        const walker = document.createTreeWalker(field, NodeFilter.SHOW_TEXT);
                        for (let node = walker.nextNode(); node; node = walker.nextNode()) nodes.push(node);
                        for (const pattern of patterns) {
                            for (const match of text.matchAll(pattern)) {
                                const start = match.index;
                                const end = start + match[0].length;
                                if (start < typesStart ||
                                    (identifier.test(text.charAt(start)) && identifier.test(text.charAt(start - 1))) ||
                                    (identifier.test(text.charAt(end - 1)) && identifier.test(text.charAt(end)))) continue;
                                const range = document.createRange();
                                range.setStart(...positionAt(nodes, start));
                                range.setEnd(...positionAt(nodes, end));
                                highlight.add(range);
                            }
                        }
                    }

                    if (highlight.size) {
                        let style = document.getElementById(key);
                        if (!style) {
                            style = document.createElement('style');
                            style.id = key;
                            document.head.appendChild(style);
                        }
                        style.textContent = '::highlight(' + key + ') { background-color: ' + color + '; }';
                        CSS.highlights.set(key, highlight);
                    } else {
                        CSS.highlights.delete(key);
                    }
                    return highlight.size;
                }
            })
            """; //$NON-NLS-1$

        /** id вставляемого элемента {@code <style>} — идемпотентность повторных загрузок. */
        private static final String STYLE_ID = "comfort-syntax-assist-links"; //$NON-NLS-1$

        /**
         * Подчёркивание ссылок результатов поиска — только при наведении/нажатии; состояние
         * покоя — без подчёркивания. Симметрично правилам {@code a.title-link} из EDT.
         */
        private static final String STYLE_SCRIPT = "(function(){" //$NON-NLS-1$
            + "var d=document;"
            + "if(!d.head)return 'no-head';"
            + "if(d.getElementById('" + STYLE_ID + "'))return 'already';"
            + "var s=d.createElement('style');"
            + "s.id='" + STYLE_ID + "';"
            + "s.appendChild(d.createTextNode("
            + "'a:not(.title-link):link,a:not(.title-link):visited{text-decoration:none}'"
            + "+'a:not(.title-link):hover,a:not(.title-link):active{text-decoration:underline}'));"
            + "d.head.appendChild(s);"
            + "return 'ok';})()"; //$NON-NLS-1$

        private static final Set<Object> HOOKED_BROWSERS = Collections.newSetFromMap(new IdentityHashMap<>());

        private LinkStyle() {}

        /**
         * Своё подключение с retry — оба браузера панели создаются в том же
         * {@code createPartControl}, но не зависят от дерева содержания.
         */
        static void scheduleInstall(IViewPart view, int attempt)
        {
            if (view == null || attempt >= MAX_ATTEMPTS)
            {
                return;
            }
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            Runnable task = () ->
            {
                if (!tryInstall(view))
                    scheduleInstall(view, attempt + 1);
            };
            if (attempt == 0)
                display.asyncExec(task);
            else
                display.timerExec(RETRY_MS, task);
        }

        /** @return {@code true}, если делать больше нечего (оба браузера подключены/недоступны). */
        private static boolean tryInstall(IViewPart view)
        {
            Class<?> listenerClass = BslSyntaxAssist.bslUiClass(LISTENER_CLASS);
            if (listenerClass == null)
                return true;

            Object descriptionPanel = Global.invoke(view, "getDescriptionPanel"); //$NON-NLS-1$
            Object descriptionBrowser = descriptionPanel != null
                ? Global.invoke(descriptionPanel, "getBrowser") : null; //$NON-NLS-1$

            Object navigationPanel = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
            Object searchPanel = navigationPanel != null
                ? Global.invoke(navigationPanel, "getSearchPanel") : null; //$NON-NLS-1$
            Object searchBrowser = searchPanel != null
                ? Global.invoke(searchPanel, "getSearchResultsBrowser") : null; //$NON-NLS-1$

            boolean descriptionReady = descriptionBrowser == null || hookBrowser(descriptionBrowser, listenerClass);
            boolean searchReady = searchBrowser == null || hookBrowser(searchBrowser, listenerClass);
            // Оба браузера появляются в одном createPartControl — если хотя бы один ещё
            // не создан, повторяем позже, чтобы не подключить только один и забыть про второй.
            return descriptionBrowser != null && searchBrowser != null && descriptionReady && searchReady;
        }

        /** @return {@code true}, если браузер подключён (сейчас или ранее) либо подключение невозможно. */
        private static boolean hookBrowser(Object browser, Class<?> listenerClass)
        {
            if (!HOOKED_BROWSERS.add(browser))
                return true;
            try
            {
                Object listener = listenerProxy(browser, listenerClass);
                if (listener == null)
                {
                    HOOKED_BROWSERS.remove(browser);
                    return true;
                }
                if (!Global.invokeVoid(browser, "addShowedPageChangedListener", listener)) //$NON-NLS-1$
                {
                    HOOKED_BROWSERS.remove(browser);
                    return true;
                }

                Control control = (Control)Global.invoke(browser, "getControl"); //$NON-NLS-1$
                if (control != null)
                {
                    control.addDisposeListener(e ->
                    {
                        HOOKED_BROWSERS.remove(browser);
                        Global.invokeVoid(browser, "removeShowedPageChangedListener", listener); //$NON-NLS-1$
                    });
                }
                return true;
            }
            catch (RuntimeException e)
            {
                HOOKED_BROWSERS.remove(browser);
                Global.logError(TAG, "link-style: установка", e); //$NON-NLS-1$
                return true;
            }
        }

        /** Proxy внутреннего интерфейса {@code ISyntaxAssistBrowserListener} (один метод). */
        private static Object listenerProxy(Object browser, Class<?> listenerClass)
        {
            ClassLoader loader = listenerClass.getClassLoader();
            if (loader == null)
                return null;
            // Цвет читаем в SWT-потоке установки; notifyListener вызывается в FX-потоке.
            String availabilityColor = PlatformWordAvailability.recentColor();
            RGB rgb = JFaceResources.getColorRegistry().getRGB(HIGHLIGHT_COLOR);
            String highlightColor = rgb == null ? "#ffff00" : String.format("#%02x%02x%02x", rgb.red, rgb.green, rgb.blue); //$NON-NLS-1$ //$NON-NLS-2$
            return Proxy.newProxyInstance(loader, new Class<?>[] { listenerClass },
                (proxy, method, args) ->
                {
                    try
                    {
                        String name = method.getName();
                        if ("notifyListener".equals(name)) //$NON-NLS-1$
                        {
                            onShowedPage(browser, availabilityColor);
                            updateTypeHighlights(browser, highlightColor);
                            return null;
                        }
                        if ("hashCode".equals(name) && (args == null || args.length == 0)) //$NON-NLS-1$
                            return Integer.valueOf(System.identityHashCode(proxy));
                        if ("equals".equals(name) && args != null && args.length == 1) //$NON-NLS-1$
                            return Boolean.valueOf(proxy == args[0]);
                        if ("toString".equals(name) && (args == null || args.length == 0)) //$NON-NLS-1$
                            return "SyntaxAssistHook.LinkStyle listener"; //$NON-NLS-1$
                        return null;
                    }
                    catch (RuntimeException e)
                    {
                        Global.logError(TAG, "link-style: слушатель", e); //$NON-NLS-1$
                        return null;
                    }
                });
        }

        private static void updateTypeHighlights(Object browser, String color)
        {
            Object descriptor = Global.invoke(browser, "getPageDescriptor"); //$NON-NLS-1$
            List<String> names = ARTICLE_TYPE_NAMES.getOrDefault(descriptor, List.of());
            try
            {
                Object matches = Global.invoke(browser, "callJsMethod", TYPE_HIGHLIGHT_SCRIPT, "apply", //$NON-NLS-1$ //$NON-NLS-2$
                    new Object[] { String.join("\n", names), color }); //$NON-NLS-1$
                if (!names.isEmpty())
                    Global.tempLog(HIGHLIGHT_LOG, "shown=" + System.identityHashCode(descriptor) + ", names=" + names //$NON-NLS-1$ //$NON-NLS-2$
                        + ", rendered type matches=" + matches); //$NON-NLS-1$
            }
            catch (RuntimeException error)
            {
                Global.tempLog(HIGHLIGHT_LOG, error.toString());
            }
        }

        /**
         * Вызов в FX-потоке после показа ЛЮБОЙ страницы этого браузера: {@code showedHistoryNode}
         * уже обновлён штатным слушателем (он добавлен раньше нашего), {@code executeScript}
         * из FX-потока легален.
         */
        private static void onShowedPage(Object browser, String availabilityColor)
        {
            try
            {
                Global.invoke(browser, "executeScript", STYLE_SCRIPT); //$NON-NLS-1$
                PlatformWordAvailability.styleSyntaxPage(browser, availabilityColor);
            }
            catch (RuntimeException e)
            {
                // Ошибки JS (JSException) и пр. — не ломаем страницу, просто фиксируем.
                Global.logError(TAG, "link-style: скрипт", e); //$NON-NLS-1$
            }
        }
    }

    static void registerTypeHighlights(Object browser, Object descriptor, List<String> names)
    {
        Class<?> listenerClass = BslSyntaxAssist.bslUiClass(LinkStyle.LISTENER_CLASS);
        if (listenerClass != null)
            LinkStyle.hookBrowser(browser, listenerClass);
        boolean hooked = LinkStyle.HOOKED_BROWSERS.contains(browser);
        if (hooked)
            LinkStyle.ARTICLE_TYPE_NAMES.put(descriptor, names);
        Global.tempLog(LinkStyle.HIGHLIGHT_LOG, "open=" + System.identityHashCode(descriptor) + ", names=" + names //$NON-NLS-1$ //$NON-NLS-2$
            + ", hooked=" + hooked); //$NON-NLS-1$
    }

    /**
     * Персистентная история поля полнотекстового поиска страницы «Поиск»
     * ({@code SyntaxAssistSearchPanel.fullTextSearchBox}).
     *
     * <p>Штатно поле получает {@code new InMemorySearchHistory()} (декомпиляция
     * конструктора {@code SyntaxAssistSearchPanel}) — история живёт только пока жив
     * экземпляр панели (закрытие/переоткрытие view, перезапуск EDT — история пустая).
     * Поле создаётся штатно с {@code GridDataFactory.fillDefaults().grab(true, false)}
     * (на всю ширину строки с кнопкой «Открыть поиск») — используется
     * {@link FilterInputBox#attachHistoryKeepLayout}, компакт-ширина не навязывается
     * (как для страницы «Валидация», см. {@link FilterInputBox.Scope#VALIDATION_CHECKS}).
     * Слушатель поиска штатный, не подменяется — меняется только источник истории.
     */
    private static final class SearchHistory
    {
        private static final Set<Object> HOOKED_BOXES = Collections.newSetFromMap(new IdentityHashMap<>());

        private SearchHistory() {}

        static void scheduleInstall(IViewPart view, int attempt)
        {
            if (view == null || attempt >= MAX_ATTEMPTS)
            {
                return;
            }
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            Runnable task = () ->
            {
                if (!tryInstall(view))
                    scheduleInstall(view, attempt + 1);
            };
            if (attempt == 0)
                display.asyncExec(task);
            else
                display.timerExec(RETRY_MS, task);
        }

        /** @return {@code true}, если делать больше нечего (подключено или среда не подходит). */
        private static boolean tryInstall(IViewPart view)
        {
            try
            {
                Object navigationPanel = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
                Object searchPanel = navigationPanel != null
                    ? Global.invoke(navigationPanel, "getSearchPanel") : null; //$NON-NLS-1$
                Object searchBoxObj = searchPanel != null
                    ? Global.getField(searchPanel, "fullTextSearchBox") : null; //$NON-NLS-1$
                if (!(searchBoxObj instanceof SearchBox searchBox) || searchBox.isDisposed())
                    return false;
                if (!HOOKED_BOXES.add(searchBox))
                    return true;

                FilterInputBox.attachHistoryKeepLayout(searchBox, FilterInputBox.Scope.SYNTAX_SEARCH);
                searchBox.addDisposeListener(e -> HOOKED_BOXES.remove(searchBox));
                return true;
            }
            catch (RuntimeException e)
            {
                Global.logError(TAG, "search-history: установка", e); //$NON-NLS-1$
                return true;
            }
        }
    }

    /**
     * Состояние закрытой панели в пределах окна и текущего сеанса EDT (issue 737).
     * API и поля проверены по SyntaxAssistBrowser/HistoryNode/ContentsStore в бандле bsl.ui.
     * Снимок не удерживает SWT/FX-контролы: дескрипторы результатов поиска сохраняются
     * как аргументы конструктора, а при восстановлении получают новый targetBrowser
     * и highlightersStore. История сохраняет все ветви и lastVisitedNext.
     */
    private static final class NavigationState
    {
        private static final String KEY = "tormozit.syntaxAssistNavigationState"; //$NON-NLS-1$
        private static final String LOG = "syntax-assist-navigation"; //$NON-NLS-1$
        private static final String BROWSER_PACKAGE = "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.browser."; //$NON-NLS-1$
        private static final Map<IWorkbenchWindow, NavigationState> SAVED = new IdentityHashMap<>();
        private static final ObjectMapper JSON = new ObjectMapper();
        private static volatile StoredState workspaceState;
        private static StoredState writtenState;
        private static Map<StoredPage, Object> loadedPages = Map.of();

        private TreePosition tree;
        private Integer tab;
        private String query;
        private BrowserHistory descriptionHistory;
        private BrowserHistory searchHistory;

        private static final class ClosingSnapshot
        {
            private final Control root;
            private final Display display;
            private final Runnable capture;
            private final AtomicBoolean queued = new AtomicBoolean();
            private boolean saved;

            ClosingSnapshot(Control root, Runnable capture)
            {
                this.root = root;
                display = root.getDisplay();
                this.capture = capture;
            }

            void changed()
            {
                // Уведомления браузера могут приходить из JavaFX.
                if (display.isDisposed() || !queued.compareAndSet(false, true))
                    return;
                display.asyncExec(() ->
                {
                    queued.set(false);
                    if (!saved && !root.isDisposed())
                    {
                        display.timerExec(-1, capture);
                        display.timerExec(250, capture);
                    }
                });
            }

            void save()
            {
                if (!saved)
                {
                    display.timerExec(-1, capture);
                    capture.run();
                    saved = true;
                }
            }
        }

        private static Path workspaceFile()
        {
            return Activator.getDefault().getStateLocation().append("syntax-assist-navigation.json").toFile().toPath(); //$NON-NLS-1$
        }

        static void loadFromWorkspace()
        {
            try
            {
                Path file = workspaceFile();
                boolean exists = Files.isRegularFile(file);
                Global.tempLog(LOG, "read file=" + file + " exists=" + exists); //$NON-NLS-1$ //$NON-NLS-2$
                if (exists)
                {
                    StoredState state = JSON.readValue(file.toFile(), StoredState.class);
                    Map<StoredPage, Object> pages = new IdentityHashMap<>();
                    state.description().loadDocumentation(pages);
                    state.search().loadDocumentation(pages);
                    loadedPages = pages;
                    writtenState = workspaceState = state;
                    Global.tempLog(LOG, "read " + state.historyCounts()); //$NON-NLS-1$
                }
            }
            catch (IOException | RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "read workspace navigation state", error); //$NON-NLS-1$
            }
        }

        private static synchronized void writeWorkspaceState()
        {
            StoredState state = workspaceState;
            if (state == writtenState)
                return;
            try
            {
                Path file = workspaceFile();
                Path pending = file.resolveSibling("syntax-assist-navigation.json.new"); //$NON-NLS-1$
                Files.createDirectories(file.getParent());
                JSON.writeValue(pending.toFile(), state);
                try
                {
                    Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }
                catch (AtomicMoveNotSupportedException e)
                {
                    Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
                }
                writtenState = state;
                Global.tempLog(LOG, "wrote " + state.historyCounts()); //$NON-NLS-1$
            }
            catch (IOException | RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "write workspace navigation state", error); //$NON-NLS-1$
            }
        }

        static void close(IWorkbenchPart view)
        {
            Object rootObject = Global.getField(view, "sashForm"); //$NON-NLS-1$
            if (rootObject instanceof Control root && !root.isDisposed()
                && root.getData(KEY) instanceof ClosingSnapshot snapshot)
            {
                snapshot.save();
            }
        }

        static boolean install(IViewPart view)
        {
            try
            {
                Object rootObject = Global.getField(view, "sashForm"); //$NON-NLS-1$
                if (rootObject instanceof Control root && (root.isDisposed() || root.getData(KEY) != null))
                    return true;
                Object navigation = Global.invoke(view, "getNavigationPanel"); //$NON-NLS-1$
                Object contents = Global.invoke(navigation, "getContentsPanel"); //$NON-NLS-1$
                Object search = Global.invoke(navigation, "getSearchPanel"); //$NON-NLS-1$
                Object description = Global.invoke(view, "getDescriptionPanel"); //$NON-NLS-1$
                Object browser = Global.invoke(description, "getBrowser"); //$NON-NLS-1$
                Object searchBrowser = Global.invoke(search, "getSearchResultsBrowser"); //$NON-NLS-1$
                Object viewerObject = Global.getField(contents, "viewer"); //$NON-NLS-1$
                if (!(rootObject instanceof Control root) || root.isDisposed()
                    || !(viewerObject instanceof TreeViewer viewer) || viewer.getTree().isDisposed()
                    || browser == null || searchBrowser == null)
                {
                    return false;
                }

                IWorkbenchWindow window = view.getViewSite().getWorkbenchWindow();
                ClosingSnapshot snapshot = new ClosingSnapshot(root, () ->
                {
                    NavigationState state = capture(navigation, contents, search, browser, searchBrowser, viewer,
                        SAVED.get(window));
                    SAVED.put(window, state);
                    restorePart("checkpoint", () -> //$NON-NLS-1$
                    {
                        workspaceState = StoredState.capture(state);
                        CompletableFuture.runAsync(NavigationState::writeWorkspaceState);
                    });
                });
                root.setData(KEY, snapshot);
                // Eclipse посылает partClosed до SWT.Dispose. Снимок на SWT.Dispose также покрывает
                // уничтожение виджета без partClosed.
                root.addDisposeListener(e -> snapshot.save());
                String listenerType = BROWSER_PACKAGE + "ISyntaxAssistBrowserListener"; //$NON-NLS-1$
                PageLoadTimes.install(browser, listenerType, snapshot::changed);
                NavigationState state = SAVED.get(window);
                if (state == null && workspaceState != null)
                    state = workspaceState.restore(contents);
                if (state != null)
                {
                    SAVED.put(window, state);
                    state.restore(navigation, contents, search, browser, searchBrowser, viewer);
                }
                watchChanges(snapshot, navigation, search, browser, searchBrowser, viewer);
                return true;
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "install navigation state", error); //$NON-NLS-1$
                return false;
            }
        }

        private static void watchChanges(ClosingSnapshot snapshot, Object navigation, Object search,
            Object browser, Object searchBrowser, TreeViewer viewer)
        {
            String listenerType = BROWSER_PACKAGE + "ISyntaxAssistBrowserListener"; //$NON-NLS-1$
            Global.addGenericListener(browser, "addHistoryNodeChangedListener", listenerType, snapshot::changed); //$NON-NLS-1$
            Global.addGenericListener(searchBrowser, "addHistoryNodeChangedListener", listenerType, snapshot::changed); //$NON-NLS-1$
            Global.addGenericListener(searchBrowser, "addShowedPageChangedListener", listenerType, snapshot::changed); //$NON-NLS-1$
            Tree tree = viewer.getTree();
            for (int type : new int[] {SWT.Selection, SWT.Expand, SWT.Collapse, SWT.MouseWheel, SWT.KeyUp})
                tree.addListener(type, event -> snapshot.changed());
            if (tree.getVerticalBar() != null)
                tree.getVerticalBar().addListener(SWT.Selection, event -> snapshot.changed());
            searchBox(search).addModifyListener(event -> snapshot.changed());
            CTabFolder folder = (CTabFolder)Global.getField(navigation, "tabFolder"); //$NON-NLS-1$
            folder.addListener(SWT.Selection, event -> snapshot.changed());
            Object store = Global.invoke(Global.invoke(navigation, "getContentsPanel"), "getContentsStore"); //$NON-NLS-1$ //$NON-NLS-2$
            Runnable versionListener = snapshot::changed;
            boolean version = Global.invokeVoid(store, "addVersionListener", versionListener); //$NON-NLS-1$
            if (version)
                tree.addDisposeListener(event -> Global.invokeVoid(store, "removeVersionListener", versionListener)); //$NON-NLS-1$
        }

        private static NavigationState capture(Object navigation, Object contents, Object search,
            Object browser, Object searchBrowser, TreeViewer viewer, NavigationState previous)
        {
            NavigationState state = new NavigationState();
            state.tree = capturePart("tree", () -> TreePosition.capture(contents, viewer), //$NON-NLS-1$
                previous != null ? previous.tree : null);
            state.tab = capturePart("tab", () -> (Integer)Global.invoke(navigation, "getSelectedTab"), //$NON-NLS-1$ //$NON-NLS-2$
                previous != null ? previous.tab : null);
            state.query = capturePart("query", () -> searchBox(search).getText(), previous != null ? previous.query : null); //$NON-NLS-1$
            state.descriptionHistory = captureHistory("description", browser, //$NON-NLS-1$
                previous == null ? null : previous.descriptionHistory);
            state.searchHistory = captureHistory("search", searchBrowser, previous == null ? null : previous.searchHistory); //$NON-NLS-1$
            return state;
        }

        private static BrowserHistory captureHistory(String name, Object browser, BrowserHistory previous)
        {
            BrowserHistory history = capturePart(name, () -> BrowserHistory.capture(browser, name), previous);
            return history == null ? previous : history;
        }

        private static <T> T capturePart(String name, Supplier<T> capture, T previous)
        {
            try
            {
                return capture.get();
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "capture or decode " + name, error); //$NON-NLS-1$
                return previous;
            }
        }

        private static int pageCount(BrowserHistory history)
        {
            return history != null ? history.pages().size() : 0;
        }

        private static SearchBox searchBox(Object search)
        {
            return (SearchBox)Global.getField(search, "fullTextSearchBox"); //$NON-NLS-1$
        }

        private void restore(Object navigation, Object contents, Object search, Object browser,
            Object searchBrowser, TreeViewer viewer)
        {
            Object highlighters = Global.getField(search, "highlightersStore"); //$NON-NLS-1$
            restorePart("tree", () -> //$NON-NLS-1$
            {
                if (tree != null)
                    tree.restore(contents, viewer);
            });
            restorePart("query", () -> //$NON-NLS-1$
            {
                if (query != null && !query.isEmpty() && Global.invoke(searchBrowser, "getHistoryNode") == null) //$NON-NLS-1$
                    restoreQuery(searchBox(search), query);
            });
            restoreBrowser("description", descriptionHistory, browser, browser, highlighters); //$NON-NLS-1$
            restoreBrowser("search", searchHistory, searchBrowser, browser, highlighters); //$NON-NLS-1$
            restorePart("tab", () -> //$NON-NLS-1$
            {
                if (tab == null)
                    return;
                Global.invokeVoid(navigation, "setSelectedTab", tab); //$NON-NLS-1$
                // Штатный обработчик Selection включает подсветку и обновляет previousTab.
                CTabFolder folder = (CTabFolder)Global.getField(navigation, "tabFolder"); //$NON-NLS-1$
                Event event = new Event();
                event.item = folder.getSelection();
                folder.notifyListeners(SWT.Selection, event);
            });
        }

        private static void restorePart(String name, Runnable restore)
        {
            try
            {
                restore.run();
            }
            catch (RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "restore " + name, error); //$NON-NLS-1$
            }
        }

        private static void restoreBrowser(String name, BrowserHistory history, Object browser,
            Object targetBrowser, Object highlighters)
        {
            boolean hasPage = Global.invoke(browser, "getHistoryNode") != null; //$NON-NLS-1$
            Global.tempLog(LOG, "restore " + name + " pages=" + pageCount(history) + " alreadyOpened=" + hasPage); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (history == null || hasPage)
                return;
            try
            {
                history.restore(browser, targetBrowser, highlighters);
            }
            catch (ReflectiveOperationException | RuntimeException | LinkageError error)
            {
                Global.tempLogException(LOG, "restore browser " + name, error); //$NON-NLS-1$
            }
        }

        private static void restoreQuery(SearchBox box, String query)
        {
            boolean runOnChange = Boolean.TRUE.equals(Global.getField(box, "runSearchOnTextChange")); //$NON-NLS-1$
            box.setRunSearchOnTextChange(false);
            // SearchBox.setText запускает поиск даже при runSearchOnTextChange=false
            // (флаг settingText). Возвращаем текст через API StyledText без этого флага.
            try
            {
                Global.invokeVoid(box, "hideMessage"); //$NON-NLS-1$
                box.replaceTextRange(0, box.getCharCount(), query);
            }
            finally { box.setRunSearchOnTextChange(runOnChange); }
        }

        private record TreePosition(String version, NodePosition selection, NodePosition top, List<NodePosition> expanded)
        {
            static TreePosition capture(Object contents, TreeViewer viewer)
            {
                Object store = Global.invoke(contents, "getContentsStore"); //$NON-NLS-1$
                TreeItem topItem = viewer.getTree().getTopItem();
                List<NodePosition> expanded = new ArrayList<>();
                for (Object node : viewer.getExpandedElements())
                    expanded.add(NodePosition.capture(node));
                return new TreePosition(versionText(Global.invoke(store, "getVersion")), //$NON-NLS-1$
                    NodePosition.capture(viewer.getStructuredSelection().getFirstElement()),
                    NodePosition.capture(topItem != null ? topItem.getData() : null), expanded);
            }

            void restore(Object contents, TreeViewer viewer)
            {
                Object store = Global.invoke(contents, "getContentsStore"); //$NON-NLS-1$
                Version savedVersion = parseVersion(version);
                if (savedVersion != null && !savedVersion.equals(Global.invoke(store, "getVersion"))) //$NON-NLS-1$
                    Global.invokeVoid(store, "setVersion", savedVersion); //$NON-NLS-1$
                Object docTree = Global.invoke(store, "getDocumentationTree"); //$NON-NLS-1$
                Object root = viewer.getInput();
                List<Object> nodes = new ArrayList<>();
                for (NodePosition position : expanded)
                {
                    Object node = position.resolve(docTree, root);
                    if (node != null)
                        nodes.add(node);
                }
                viewer.setExpandedElements(nodes.toArray());
                Object selected = selection.resolve(docTree, root);
                if (selected != null)
                    Global.invokeVoid(contents, "setSelection", selected); //$NON-NLS-1$
                Object topNode = top.resolve(docTree, root);
                if (topNode != null)
                    restoreTop(viewer.getTree(), root, topNode);
            }

            private static void restoreTop(Tree tree, Object root, Object topNode)
            {
                Deque<Object> path = new ArrayDeque<>();
                for (Object node = topNode; node != null && node != root; node = Global.invoke(node, "getParent")) //$NON-NLS-1$
                    path.addFirst(node);
                TreeItem[] items = tree.getItems();
                TreeItem topItem = null;
                for (Object node : path)
                {
                    topItem = null;
                    for (TreeItem item : items)
                        if (item.getData() == node)
                        {
                            topItem = item;
                            break;
                        }
                    if (topItem == null)
                        return;
                    items = topItem.getItems();
                }
                if (topItem == null)
                    return;
                TreeItem target = topItem;
                if (tree.getClientArea().height > tree.getHeaderHeight())
                    setTopItem(tree, target);
                else
                {
                    tree.addListener(SWT.Resize, new Listener()
                    {
                        @Override public void handleEvent(Event event)
                        {
                            if (tree.getClientArea().height <= tree.getHeaderHeight())
                                return;
                            tree.removeListener(SWT.Resize, this);
                            if (!target.isDisposed())
                                setTopItem(tree, target);
                        }
                    });
                }
            }

            private static void setTopItem(Tree tree, TreeItem target)
            {
                tree.setTopItem(target);
            }
        }

        /** Идентификатор для статей; маршрут от корня — для групп без идентификатора. */
        private record NodePosition(String id, int[] route)
        {
            static NodePosition capture(Object node)
            {
                Object fullId = Global.invoke(node, "getId"); //$NON-NLS-1$
                if (fullId instanceof PlatformDocTreeNodeId id)
                {
                    String encoded = id.toString();
                    try
                    {
                        if (id.equals(new PlatformDocTreeNodeId(encoded)))
                            return new NodePosition(encoded, null);
                    }
                    catch (IllegalArgumentException error)
                    {
                    }
                }
                List<Integer> reverse = new ArrayList<>();
                Object current = node;
                while (current != null)
                {
                    Object parent = Global.invoke(current, "getParent"); //$NON-NLS-1$
                    if (parent == null)
                        break;
                    Object children = Global.invoke(parent, "getChildren"); //$NON-NLS-1$
                    if (!(children instanceof Collection<?> collection))
                        return new NodePosition(null, null);
                    int index = new ArrayList<>(collection).indexOf(current);
                    if (index < 0)
                        return new NodePosition(null, null);
                    reverse.add(index);
                    current = parent;
                }
                int[] route = node != null ? new int[reverse.size()] : null;
                if (route != null)
                    for (int i = 0; i < route.length; i++)
                        route[i] = reverse.get(route.length - 1 - i);
                return new NodePosition(null, route);
            }

            Object resolve(Object tree, Object root)
            {
                if (id != null)
                    return Global.invoke(tree, "getNode", new PlatformDocTreeNodeId(id).toShortId()); //$NON-NLS-1$
                if (route == null)
                    return null;
                Object node = root;
                for (int index : route)
                {
                    Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
                    if (!(children instanceof Collection<?> collection) || index < 0 || index >= collection.size())
                        return null;
                    node = new ArrayList<>(collection).get(index);
                }
                return node;
            }
        }

        private static String versionText(Object version)
        {
            return version != null ? version.toString() : null;
        }

        private static Version parseVersion(String version)
        {
            return version != null ? Version.parseVersion(version) : null;
        }

        private record StoredState(TreePosition tree, Integer tab, String query, StoredHistory description,
            StoredHistory search)
        {
            String historyCounts()
            {
                return "description=" + description.pageCount() + " search=" + search.pageCount(); //$NON-NLS-1$ //$NON-NLS-2$
            }

            static StoredState capture(NavigationState state)
            {
                return new StoredState(state.tree, state.tab, state.query, StoredHistory.capture(state.descriptionHistory),
                    StoredHistory.capture(state.searchHistory));
            }

            NavigationState restore(Object contents)
            {
                NavigationState state = new NavigationState();
                state.tree = tree;
                state.tab = tab;
                state.query = query;
                Object store = Global.invoke(contents, "getContentsStore"); //$NON-NLS-1$
                Object platform = Global.invoke(store, "getDocProvider"); //$NON-NLS-1$
                state.descriptionHistory = capturePart("decode description", () -> description.restore(platform), null); //$NON-NLS-1$
                state.searchHistory = capturePart("decode search", () -> search.restore(platform), null); //$NON-NLS-1$
                return state;
            }
        }

        private record StoredHistory(List<StoredPage> pages, int[] parents, int[] next, int current, long[] lastLoaded,
            NavigationTrail.SavedTrail trail)
        {
            long pageCount()
            {
                return pages.stream().filter(Objects::nonNull).count();
            }

            static StoredHistory capture(BrowserHistory history)
            {
                if (history == null)
                    return new StoredHistory(List.of(), new int[0], new int[0], -1, new long[0], null);
                List<StoredPage> pages = new ArrayList<>();
                for (SavedPage page : history.pages())
                    pages.add(capturePart("encode history page", () -> StoredPage.capture(page), null)); //$NON-NLS-1$
                return new StoredHistory(pages, history.parents(), history.next(), history.current(), history.lastLoaded(),
                    history.trail());
            }

            void loadDocumentation(Map<StoredPage, Object> loaded)
            {
                for (StoredPage page : pages)
                    if (page != null && (page.group() != null || page.link() != null))
                        restorePart("load documentation page", () -> loaded.put(page, page.loadDocumentation())); //$NON-NLS-1$
            }

            BrowserHistory restore(Object platform)
            {
                if (current < 0)
                    return null;
                Class<?> nodeClass = BslSyntaxAssist.bslUiClass(BROWSER_PACKAGE + "SyntaxAssistBrowserHistoryNode"); //$NON-NLS-1$
                Object provider = BslSyntaxAssist.documentationProvider();
                if (nodeClass == null || provider == null)
                    return null;

                int[] indexes = new int[pages.size()];
                int[] restoredParents = new int[pages.size()];
                int[] restoredNext = new int[pages.size()];
                long[] restoredLoads = new long[pages.size()];
                boolean[] retained = new boolean[pages.size()];
                Arrays.fill(restoredNext, -1);
                List<SavedPage> restored = new ArrayList<>();
                for (int i = 0; i < pages.size(); i++)
                {
                    StoredPage page = pages.get(i);
                    SavedPage decoded = page == null ? null
                        : capturePart("decode history page", () -> page.restore(provider, platform), null); //$NON-NLS-1$
                    int parent = parents[i] >= 0 ? indexes[parents[i]] : -1;
                    if (decoded == null)
                    {
                        indexes[i] = parent;
                        continue;
                    }
                    indexes[i] = restored.size();
                    retained[i] = true;
                    restoredParents[restored.size()] = parents[i] >= 0 && parent < 0 && !restored.isEmpty() ? 0 : parent;
                    if (lastLoaded != null && i < lastLoaded.length)
                        restoredLoads[restored.size()] = lastLoaded[i];
                    restored.add(decoded);
                }
                for (int i = 0; i < pages.size(); i++)
                {
                    int target = next[i];
                    while (target > i && indexes[target] == indexes[i])
                        target = next[target];
                    if (target >= 0 && indexes[i] >= 0 && indexes[target] >= 0
                        && restoredParents[indexes[target]] == indexes[i])
                        restoredNext[indexes[i]] = indexes[target];
                }
                if (restored.isEmpty())
                    return null;
                return new BrowserHistory(nodeClass, restored, restoredParents, restoredNext, Math.max(0, indexes[current]),
                    restoredLoads, restoreTrail(indexes, retained));
            }

            private NavigationTrail.SavedTrail restoreTrail(int[] indexes, boolean[] retained)
            {
                if (trail == null)
                    return null;
                int[] original = trail.indexes();
                int[] restored = new int[original.length];
                int count = 0;
                int cursor = -1;
                for (int i = 0; i < original.length; i++)
                {
                    int oldIndex = original[i];
                    if (oldIndex < 0 || oldIndex >= retained.length || !retained[oldIndex])
                        continue;
                    if (i == trail.cursor())
                        cursor = count;
                    restored[count++] = indexes[oldIndex];
                }
                return new NavigationTrail.SavedTrail(Arrays.copyOf(restored, count), cursor);
            }
        }

        private record StoredPage(String link, List<String> group, String query, String language,
            String version, int number, int size, String blankPageTitle)
        {
            static StoredPage capture(SavedPage saved)
            {
                if (saved.searchClass() != null)
                {
                    Object[] args = saved.arguments();
                    return new StoredPage(null, null, (String)args[0], (String)args[7], versionText(args[8]),
                        (Integer)args[1], (Integer)args[2], null);
                }
                Object descriptor = saved.descriptor();
                if ("DocumentationPageGroupDescriptor".equals(descriptor.getClass().getSimpleName())) //$NON-NLS-1$
                {
                    List<String> links = new ArrayList<>();
                    for (Object page : (List<?>)Global.getField(descriptor, "pages")) //$NON-NLS-1$
                        if (Global.invoke(page, "getLink") instanceof String link) //$NON-NLS-1$
                            links.add(link);
                    return new StoredPage(null, links, (String)Global.getField(descriptor, "searchQuery"), //$NON-NLS-1$
                        BslSyntaxAssist.language(), null, 0, 0, null);
                }
                if (Global.invoke(descriptor, "getLink") instanceof String link && !link.isBlank()) //$NON-NLS-1$
                    return new StoredPage(link, null, null, BslSyntaxAssist.language(),
                        versionText(Global.getField(descriptor, "rawVersion")), 0, 0, null); //$NON-NLS-1$
                if ("SimplePageDescriptor".equals(descriptor.getClass().getSimpleName()) //$NON-NLS-1$
                    && "".equals(Global.getField(descriptor, "html")) //$NON-NLS-1$ //$NON-NLS-2$
                    && Global.getField(descriptor, "title") instanceof String title) //$NON-NLS-1$
                    return new StoredPage(null, null, null, null, null, 0, 0, title);
                return null;
            }

            Object loadDocumentation()
            {
                Object provider = BslSyntaxAssist.documentationProvider();
                if (link != null)
                {
                    Object page = version == null
                        ? Global.invoke(provider, "getViewDocumentationPage", link, language) //$NON-NLS-1$
                        : Global.invoke(provider, "getAnotherVersionPage", link, parseVersion(version), language); //$NON-NLS-1$
                    Object descriptor = BslSyntaxAssist.pageDescriptor(page);
                    return descriptor;
                }
                List<Object> docs = new ArrayList<>();
                for (String item : group)
                {
                    Object page = Global.invoke(provider, "getViewDocumentationPage", item, language); //$NON-NLS-1$
                    if (page != null)
                        docs.add(page);
                }
                return BslSyntaxAssist.pageGroupDescriptor(docs, query);
            }

            SavedPage restore(Object provider, Object platform)
            {
                String prefix = "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist."; //$NON-NLS-1$
                Object loaded = loadedPages.get(this);
                if (loaded != null)
                    return new SavedPage(loaded, null, null);
                if (group != null)
                    return null;
                if (blankPageTitle != null)
                {
                    Class<?> type = BslSyntaxAssist.bslUiClass(BROWSER_PACKAGE + "SimplePageDescriptor"); //$NON-NLS-1$
                    Object descriptor = Global.newInstance(type, "", blankPageTitle); //$NON-NLS-1$
                    if (descriptor == null)
                        throw new IllegalStateException("Не удалось создать дескриптор пустой страницы поиска");
                    return new SavedPage(descriptor, null, null);
                }
                if (link != null)
                {
                    Class<?> type = BslSyntaxAssist.bslUiClass(prefix + "description.DocumentationPageDescriptor"); //$NON-NLS-1$
                    Object descriptor = Global.newInstance(type, link, provider);
                    if (descriptor == null)
                        throw new IllegalStateException("Не удалось создать дескриптор сохранённой статьи");
                    if (version != null)
                        Global.invokeVoid(descriptor, "tryClearToReload", parseVersion(version)); //$NON-NLS-1$
                    return new SavedPage(descriptor, null, null);
                }
                Class<?> type = BslSyntaxAssist.bslUiClass(prefix + "navigation.search.SearchResultsPageDescriptor"); //$NON-NLS-1$
                if (type == null || platform == null)
                    throw new IllegalStateException("Не удалось создать дескриптор сохранённого поиска");
                return new SavedPage(null, type, new Object[] {query, number, size, null, provider, null,
                    platform, language, parseVersion(version)});
            }
        }

        private record BrowserHistory(Class<?> nodeClass, List<SavedPage> pages,
            int[] parents, int[] next, int current, long[] lastLoaded, NavigationTrail.SavedTrail trail)
        {
            static BrowserHistory capture(Object browser, String name)
            {
                Object current = Global.invoke(browser, "getHistoryNode"); //$NON-NLS-1$
                if (current == null)
                {
                    Global.tempLog(LOG, "capture " + name + " current page unavailable"); //$NON-NLS-1$ //$NON-NLS-2$
                    return null;
                }
                List<Object> nodes = new ArrayList<>();
                Map<Object, Integer> indexes = new IdentityHashMap<>();
                includeBranch(current, nodes, indexes);
                int currentTreeSize = nodes.size();
                PageLoadTimes times = PageLoadTimes.find(browser);
                NavigationTrail.Snapshot visits = times == null ? null : times.trail.snapshot();
                // При прерванном восстановлении текущая страница EDT может получить новый корень.
                // Журнал при этом ещё содержит узлы предыдущего дерева.
                if (visits != null)
                    for (Object visited : visits.nodes())
                        includeBranch(visited, nodes, indexes);
                Global.tempLog(LOG, "capture " + name + " currentTree=" + currentTreeSize + " additionalNodes=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + (nodes.size() - currentTreeSize) + " trail=" + (visits == null ? 0 : visits.nodes().size())); //$NON-NLS-1$
                List<SavedPage> pages = new ArrayList<>();
                int[] parents = new int[nodes.size()];
                int[] next = new int[nodes.size()];
                long[] lastLoaded = new long[nodes.size()];
                for (int i = 0; i < nodes.size(); i++)
                {
                    Object node = nodes.get(i);
                    Object descriptor = Global.invoke(node, "getPageDescriptor"); //$NON-NLS-1$
                    pages.add(SavedPage.capture(descriptor));
                    lastLoaded[i] = times == null ? 0L : times.loadedAt(node);
                    parents[i] = indexes.getOrDefault(Global.invoke(node, "getPrevious"), -1); //$NON-NLS-1$
                    next[i] = indexes.getOrDefault(Global.invoke(node, "getLastVisitedNext"), -1); //$NON-NLS-1$
                }
                return new BrowserHistory(current.getClass(), pages, parents, next, indexes.get(current), lastLoaded,
                    visits == null ? null : visits.encode(indexes));
            }

            private static void includeBranch(Object node, List<Object> nodes, Map<Object, Integer> indexes)
            {
                if (indexes.containsKey(node))
                    return;
                int start = nodes.size();
                Deque<Object> missing = new ArrayDeque<>();
                for (Object ancestor = node; ancestor != null && !indexes.containsKey(ancestor);
                    ancestor = Global.invoke(ancestor, "getPrevious")) //$NON-NLS-1$
                    missing.addFirst(ancestor);
                // Запрошенная страница попадает в nexts только после загрузки.
                for (Object ancestor : missing)
                {
                    indexes.put(ancestor, nodes.size());
                    nodes.add(ancestor);
                }
                for (int i = start; i < nodes.size(); i++)
                {
                    Object children = Global.invoke(nodes.get(i), "getNexts"); //$NON-NLS-1$
                    if (children instanceof List<?> list)
                        for (Object child : list)
                            if (!indexes.containsKey(child))
                            {
                                indexes.put(child, nodes.size());
                                nodes.add(child);
                            }
                }
            }

            void restore(Object browser, Object targetBrowser, Object highlighters) throws ReflectiveOperationException
            {
                if (current < 0)
                    return;
                Class<?> descriptorClass = BslSyntaxAssist.bslUiClass(
                    "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.browser.ISyntaxAssistBrowserPageDescriptor"); //$NON-NLS-1$
                Constructor<?> constructor = nodeClass.getConstructor(descriptorClass, nodeClass);
                List<Object> nodes = new ArrayList<>();
                PageLoadTimes times = PageLoadTimes.find(browser);
                for (int i = 0; i < pages.size(); i++)
                {
                    Object parent = parents[i] >= 0 ? nodes.get(parents[i]) : null;
                    Object descriptor = pages.get(i).restore(targetBrowser, highlighters);
                    Object node = constructor.newInstance(descriptor, parent);
                    nodes.add(node);
                    if (times != null && lastLoaded[i] > 0)
                        times.lastLoads.put(node, lastLoaded[i]);
                    if (parent != null && !Global.invokeVoid(parent, "add", node)) //$NON-NLS-1$
                        throw new IllegalStateException("Не удалось восстановить дочернюю страницу истории");
                }
                for (int i = 0; i < nodes.size(); i++)
                    if (next[i] >= 0 && !Global.setFieldForce(nodes.get(i), "lastVisitedNext", nodes.get(next[i]))) //$NON-NLS-1$
                        throw new IllegalStateException("Не удалось восстановить ветвь истории");
                if (times != null)
                    times.trail.restore(nodes, current, trail, lastLoaded);
                if (!Global.invokeVoid(browser, "openHistoryNode", nodes.get(current))) //$NON-NLS-1$
                    throw new IllegalStateException("Не удалось открыть сохранённую страницу");
            }
        }

        private record SavedPage(Object descriptor, Class<?> searchClass, Object[] arguments)
        {
            static SavedPage capture(Object descriptor)
            {
                String name = descriptor.getClass().getSimpleName();
                if ("SearchResultsPageDescriptor".equals(name)) //$NON-NLS-1$
                    return new SavedPage(null, descriptor.getClass(), new Object[] {
                        Global.getField(descriptor, "query"), Global.getField(descriptor, "pageNumber"), //$NON-NLS-1$ //$NON-NLS-2$
                        Global.getField(descriptor, "pageSize"), null, Global.getField(descriptor, "docProvider"), //$NON-NLS-1$ //$NON-NLS-2$
                        null, Global.getField(descriptor, "platformDocProvider"), //$NON-NLS-1$
                        Global.getField(descriptor, "queryLanguage"), Global.getField(descriptor, "version") }); //$NON-NLS-1$ //$NON-NLS-2$
                // Эти три штатных дескриптора содержат только данные и провайдер документации.
                if (!"DocumentationPageDescriptor".equals(name) && !"DocumentationPageGroupDescriptor".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
                    && !"SimplePageDescriptor".equals(name)) //$NON-NLS-1$
                    throw new IllegalStateException("Неизвестный дескриптор: " + descriptor.getClass().getName());
                return new SavedPage(descriptor, null, null);
            }

            Object restore(Object targetBrowser, Object highlighters) throws ReflectiveOperationException
            {
                if (searchClass == null)
                    return descriptor;
                Object[] args = arguments.clone();
                args[3] = targetBrowser;
                args[5] = highlighters;
                // Единственный публичный конструктор SearchResultsPageDescriptor проверен в JAR.
                for (Constructor<?> constructor : searchClass.getConstructors())
                    if (constructor.getParameterCount() == args.length)
                        return constructor.newInstance(args);
                throw new NoSuchMethodException(searchClass.getName());
            }
        }
    }

    private static final class Debug
    {
        private Debug() {}

        static void log(String msg)
        {
            if (Global.isLogEnabled())
                Global.log(TAG, msg);
        }
    }
}
