package tormozit;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.IBaseLabelProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.ICheckStateProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledCellLabelProvider;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.ui.ActiveShellExpression;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.eclipse.ui.handlers.IHandlerService;

import org.eclipse.core.resources.IProject;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.common.ui.controls.search.SearchBox;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.ui.util.OpenHelper;

import org.eclipse.jface.viewers.StyledString;

/**
 * Перехватчик окон с деревом и полем поиска: Quick Outline, «Редактирование типа данных» (SelectTypeDialog).
 */
public class SmartOutlineHook implements IStartup {

    @Override
    public void earlyStartup() {
        Display.getDefault().asyncExec(() -> {
//          Activator.getDefault().getInjector().injectMembers(this); // Слишком рано?
            install(Display.getDefault());
            BslOutlineEventsSupport.installOutlinePageListener();
        });
    }
    
    private static final String PATCHED_KEY = "tormozit.outlinePatched";
    private static final String TYPE_COPY_HOOK_KEY = "tormozit.typeCopyHook"; //$NON-NLS-1$
    private static final String TYPE_COPY_VIEWER_KEY = "tormozit.typeCopyViewer"; //$NON-NLS-1$
    private static final String TYPE_COPY_LP_KEY = "tormozit.typeCopyLabelProvider"; //$NON-NLS-1$
    private static final String CLEAR_BUTTON_KEY = "tormozit.outlineClearButton"; //$NON-NLS-1$
    private static final String HEADER_BUTTON_KEY = "tormozit.outlineHeaderButton"; //$NON-NLS-1$
    private static final String OUTLINE_COMFORT_HEADER_KEY = "tormozit.outlineComfortHeader"; //$NON-NLS-1$
    private static final String OUTLINE_MENU_LAYOUT_KEY = "tormozit.outlineMenuBarOriginalLayout"; //$NON-NLS-1$
    private static final String CLEAR_INSTALLED_KEY = "tormozit.outlineClearInstalled"; //$NON-NLS-1$
    private static final String LAST_PATTERN_KEY = "tormozit.outlineLastPattern"; //$NON-NLS-1$
    private static final String PENDING_CLEAR_SELECTION_KEY = "tormozit.outlinePendingClearSelection"; //$NON-NLS-1$
    private static final String OUTLINE_RECENT_ON_OPEN_KEY = "tormozit.outlineRecentOnOpen"; //$NON-NLS-1$
    private static final String TYPE_MARKED_CHECKBOX_KEY = "tormozit.typeMarkedCheckbox"; //$NON-NLS-1$
    private static final String LOG_TAG_IR_BEST_TYPE = "IrBestType"; //$NON-NLS-1$

    /** Число пометок, показанное в подписи флажка «Только помеченные (N)» (данные самого флажка). */
    private static final String MARKED_COUNT_KEY = "tormozit.markedCount"; //$NON-NLS-1$
    private static final String OBJECT_PICKER_HOOK_KEY = "tormozit.objectPickerDialogHook"; //$NON-NLS-1$
    private static final String TYPE_TREE_MENU_KEY = "tormozit.typeTreeContextMenu"; //$NON-NLS-1$
    /** Заголовок {@code SelectTypeDialog_title} / {@code TypeDescriptionDialogComponent_DialogTitle}. */
    private static final String SELECT_TYPE_DIALOG_TITLE =
            "Редактирование типа данных"; //$NON-NLS-1$

    public static void install(Display display) {
        if (display == null || display.isDisposed()) return;

        Listener listener = new Listener() {
            @Override
            public void handleEvent(Event event) {
                if (!(event.widget instanceof Shell)) return;

                Shell shell = (Shell) event.widget;
                if (shell.isDisposed())
                    return;
                if (shell.getData(PATCHED_KEY) != null) return;

                String title = shell.getText();
                if (!mightBeSmartFilterShell(shell, title))
                    return;

                schedulePatchAttempt(display, shell, 0);
            }
        };

        display.addFilter(SWT.Activate, listener);
        display.addFilter(SWT.Show, listener);
    }

    private static void schedulePatchAttempt(Display display, Shell shell, int attempt)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
            return;
        }
        if (shell.isDisposed() || shell.getData(PATCHED_KEY) != null)
            return;
        int delay = attempt == 0 ? 0 : 80;
        display.timerExec(delay, () -> {
            if (shell.isDisposed() || shell.getData(PATCHED_KEY) != null)
                return;
            tryInstallOutlineHeaderButtons(shell);
            if (tryPatchOutline(shell, attempt))
                return;
            if (attempt < 12)
                schedulePatchAttempt(display, shell, attempt + 1);
        });
    }

    /** @return {@code true}, если патч применён */
    private static boolean tryPatchOutline(Shell shell, int attempt) {
        if (shell.getData(PATCHED_KEY) != null)
            return true;

        Object dialog = findDialog(shell);
        String dialogName = dialog != null ? dialog.getClass().getName() : "";
        String shellTitle = shell.getText();

        Control filterControl = findFilterControl(shell, dialog);
        Tree treeWidget = findTreeWidget(shell);

        if (filterControl == null || treeWidget == null)
        {
            return false;
        }

        TreeViewer viewer = findTreeViewer(treeWidget, shell, dialog);
        if (viewer == null || viewer.getContentProvider() == null)
        {
            return false;
        }

        String lpName = viewer.getLabelProvider() != null ? viewer.getLabelProvider().getClass().getName() : "";
        String cpName = viewer.getContentProvider().getClass().getName();
        String shellName = shell.getClass().getName();

        if (!isSmartFilterTarget(shell, shellTitle, lpName, cpName, shellName, dialogName))
        {
            return false;
        }

        shell.setData(PATCHED_KEY, Boolean.TRUE);

        disableSearchBoxesInShell(shell, shell, viewer);

        applySmartSearch(viewer, filterControl, shellTitle, dialogName, dialog, shell);
        return true;
    }

    private static boolean mightBeSmartFilterShell(Shell shell, String title)
    {
        if (shell.getClass().getName().contains("WorkbenchWindow") //$NON-NLS-1$
                && (title == null || !title.contains(SELECT_TYPE_DIALOG_TITLE)))
            return false;
        if (findTreeWidget(shell) == null)
            return false;
        if (title != null && (title.contains(SELECT_TYPE_DIALOG_TITLE) || title.contains("типа данных"))) //$NON-NLS-1$
            return true;
        Object data = shell.getData();
        if (data != null) {
            String n = data.getClass().getName();
            if (n.contains("Outline") || n.contains("SelectTypeDialog") || n.contains("TypeDescriptionDialog") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    || n.contains("LwtDialogRenderer") || n.contains("aef2.lwt")) //$NON-NLS-4$ //$NON-NLS-5$
                return true;
        }
        if (title != null && title.toLowerCase().contains("outline")) //$NON-NLS-1$
            return true;
        return findFilterControl(shell, findDialog(shell)) != null;
    }

    private static boolean isSmartFilterTarget(Shell shell, String shellTitle, String lpName, String cpName,
            String shellName, String dialogName)
    {
        if (lpName.contains("Outline") || cpName.contains("Outline") //$NON-NLS-1$ //$NON-NLS-2$
                || shellName.contains("Outline") || dialogName.contains("Outline")) //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        if (dialogName.contains("SelectTypeDialog") || dialogName.contains("TypeDescriptionDialog")) //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        if (dialogName.contains("LwtDialogRenderer") || dialogName.contains("LwtDialog")) //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        if (shellTitle != null && shellTitle.contains(SELECT_TYPE_DIALOG_TITLE))
            return true;
        if (lpName.contains("TypeInfo") || cpName.contains("TypeInfo") //$NON-NLS-1$ //$NON-NLS-2$
                || lpName.contains("SelectType") || cpName.contains("SelectType")) //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        for (ViewerFilter f : findViewerFilters(shell))
        {
            if (f.getClass().getName().contains("SelectTypeDialogFilter")) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    private static ViewerFilter[] findViewerFilters(Shell shell)
    {
        Tree tree = findTreeWidget(shell);
        if (tree == null)
            return new ViewerFilter[0];
        TreeViewer viewer = findTreeViewer(tree, shell, findDialog(shell));
        return viewer != null ? viewer.getFilters() : new ViewerFilter[0];
    }

    private static Object findDialog(Shell shell)
    {
        Object data = shell.getData();
        if (data != null)
            return data;
        Object win = shell.getData("org.eclipse.jface.window.Window"); //$NON-NLS-1$
        if (win != null)
            return win;
        Tree tree = findTreeWidget(shell);
        if (tree == null)
            return null;
        int[] events = { SWT.Selection, SWT.Expand, SWT.Collapse, SWT.Modify };
        for (int eventType : events) {
            for (Listener listener : tree.getListeners(eventType)) {
                Object outer = Global.getField(listener, "this$0"); //$NON-NLS-1$
                if (outer != null) {
                    String n = outer.getClass().getName();
                    if (n.contains("SelectTypeDialog") || n.contains("TypeDescriptionDialog")) //$NON-NLS-1$ //$NON-NLS-2$
                        return outer;
                }
            }
        }
        return null;
    }

    private static Object findSearchBox(Object dialog)
    {
        return dialog != null ? Global.getField(dialog, "searchBox") : null; //$NON-NLS-1$
    }

    /** Отключаем авто-поиск SearchBox; {@code DtTreeView$SearchListener} сохраняем для подсветки. */
    private static void disableSearchBoxesInShell(Composite root, Shell shell, TreeViewer viewer)
    {
        if (root == null || root.isDisposed())
            return;
        for (Control child : root.getChildren())
        {
            if (child.getClass().getName().contains("SearchBox")) //$NON-NLS-1$
            {
                Object listener = Global.getField(child, "searchListener"); //$NON-NLS-1$
                if (listener != null && listener.getClass().getName().contains("DtTreeView$SearchListener")) //$NON-NLS-1$
                    storeAefSearchListener(shell, viewer, listener);
                Global.invoke(child, "setSearchListener", (Object) null); //$NON-NLS-1$
                Global.invoke(child, "setRunSearchOnTextChange", Boolean.FALSE); //$NON-NLS-1$
            }
            if (child instanceof Composite)
                disableSearchBoxesInShell((Composite) child, shell, viewer);
        }
    }

    private static void storeAefSearchListener(Shell shell, TreeViewer viewer, Object listener)
    {
        if (shell != null)
            shell.setData(AefTreeItemHighlight.SAVED_LISTENER_KEY, listener);
        if (viewer != null)
        {
            Control control = viewer.getControl();
            if (control != null)
                control.setData(AefTreeItemHighlight.SAVED_LISTENER_KEY, listener);
        }
    }

    private static TreeViewer findTreeViewer(Tree treeWidget, Shell shell, Object dialog)
    {
        TreeViewer viewer = findTreeViewerInParents(treeWidget, shell);
        if (viewer != null)
            return viewer;
        if (dialog == null)
            dialog = findDialog(shell);
        if (dialog != null)
        {
            for (String fieldName : new String[] { "treeViewer", "viewer", "fTreeViewer", "outlineViewer" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            {
                Object v = Global.getField(dialog, fieldName);
                if (v instanceof TreeViewer)
                    return (TreeViewer) v;
            }
            Object v = Global.invoke(dialog, "getTreeViewer"); //$NON-NLS-1$
            if (v instanceof TreeViewer)
                return (TreeViewer) v;
        }
        for (int eventType : new int[] { SWT.Selection, SWT.Expand, SWT.Collapse })
        {
            for (Listener listener : treeWidget.getListeners(eventType))
            {
                Object outer = Global.getField(listener, "this$0"); //$NON-NLS-1$
                if (outer instanceof TreeViewer)
                    return (TreeViewer) outer;
                Object v = Global.getField(listener, "viewer"); //$NON-NLS-1$
                if (v instanceof TreeViewer)
                    return (TreeViewer) v;
                v = Global.getField(listener, "treeViewer"); //$NON-NLS-1$
                if (v instanceof TreeViewer)
                    return (TreeViewer) v;
            }
        }
        return null;
    }

    private static TreeViewer findTreeViewerInParents(Tree treeWidget, Shell shell)
    {
        Composite parent = treeWidget.getParent();
        while (parent != null)
        {
            TreeViewer fromDt = treeViewerOnDtTreeView(parent);
            if (fromDt != null)
                return fromDt;
            Object viewer = Global.invoke(parent, "getTreeViewer"); //$NON-NLS-1$
            if (viewer instanceof TreeViewer)
                return (TreeViewer) viewer;
            viewer = Global.invoke(parent, "getViewer"); //$NON-NLS-1$
            if (viewer instanceof TreeViewer)
                return (TreeViewer) viewer;
            for (String fieldName : new String[] { "treeViewer", "viewer", "fTreeViewer", "bslTreeViewer" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            {
                Object fViewer = Global.getField(parent, fieldName);
                if (fViewer instanceof TreeViewer)
                    return (TreeViewer) fViewer;
            }
            if (parent == shell)
                break;
            parent = parent.getParent();
        }
        return null;
    }

    private static TreeViewer treeViewerOnDtTreeView(Composite composite)
    {
        if (composite == null || !composite.getClass().getName().contains("DtTreeView")) //$NON-NLS-1$
            return null;
        String key = dtTreeViewerDataKey();
        if (key == null)
            return null;
        Object data = composite.getData(key);
        return data instanceof TreeViewer ? (TreeViewer) data : null;
    }

    private static String dtTreeViewerDataKey()
    {
        try
        {
            Class<?> c = Class.forName("com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView"); //$NON-NLS-1$
            java.lang.reflect.Field f = c.getDeclaredField("TREE_VIEWER_KEY"); //$NON-NLS-1$
            f.setAccessible(true);
            Object key = f.get(null);
            if (key instanceof String)
                return (String) key;
        }
        catch (Exception ignored) {}
        return null;
    }

    private static void applySmartSearch(TreeViewer viewer, Control filterControl, String shellTitle,
            String dialogName, Object dialog, Shell patchedShell)
    {
        // Один refresh вместо refresh на каждый фильтр (большая схема модуля).
        if (viewer.getFilters().length > 0)
            viewer.setFilters(new ViewerFilter[0]);

        IBaseLabelProvider rawLp = resolveNativeLabelProvider(viewer, dialog, viewer.getLabelProvider());
        restoreCheckStateProvider(viewer, dialog);

        boolean bslQuickOutline = dialogName != null && dialogName.contains("BslQuickOutlinePopup"); //$NON-NLS-1$
        IBaseLabelProvider labelSourceForFilter = rawLp;
        if (bslQuickOutline)
        {
            IBaseLabelProvider bslInner = BslOutlineEventsSupport.getBslOutlineInnerLabelProvider(dialog);
            if (bslInner != null)
                labelSourceForFilter = bslInner;
        }
        ILabelProvider innerFilterLp = createLabelProviderAdapter(labelSourceForFilter);
        BslOutlineEventsSupport.FlatSubscriptionHandlerLabelProvider flatFilterLp = null;
        if (bslQuickOutline)
            flatFilterLp = BslOutlineEventsSupport.createFlatSubscriptionHandlerLabelProvider(
                    innerFilterLp, labelSourceForFilter);
        ILabelProvider baseLp = flatFilterLp != null ? flatFilterLp : innerFilterLp;

        boolean typeTree = isTypeTreeDialog(shellTitle, dialogName);
        SmartOutlineFilter smartFilter = new SmartOutlineFilter(baseLp, typeTree, typeTree);
        if (flatFilterLp != null)
            flatFilterLp.bindFilter(smartFilter);
        if (!typeTree)
            smartFilter.setFlattenWhenFiltered(true);
        else
        {
            // Штатное поведение EDT для этого диалога — дерево свёрнуто при открытии; принудительное
            // раскрытие всего верхнего уровня (~1200 узлов) было основной причиной подвисания
            // viewer.refresh(true) на каждое нажатие клавиши.
            smartFilter.setExpandTopLevelByDefault(false);
            // Снимок ДО того, как мы вообще начали трогать viewer (addFilter ещё не вызван ниже) —
            // это то, что нативный код уже раскрыл сам (например, путь к текущему выбранному типу).
            smartFilter.captureInitialExpandedElements(viewer);
        }
        smartFilter.setPattern(getFilterPattern(filterControl));

        wrapContentProviderForFlatOutline(viewer, smartFilter, baseLp, typeTree);

        BslOutlineEventsSupport.SubscriptionFlatLabels subscriptionFlatLabels = null;
        if (bslQuickOutline)
        {
            BslOutlineEventsSupport.showEventsInQuickOutline(dialog, viewer);
            subscriptionFlatLabels = BslOutlineEventsSupport.createSubscriptionFlatLabels();
            if (flatFilterLp != null)
                flatFilterLp.bindSubscriptionFlatLabels(subscriptionFlatLabels);
        }

        SmartOutlineFlatContentProvider flatContentProvider = null;
        Object outlineCp = viewer.getContentProvider();
        if (outlineCp instanceof SmartOutlineFlatContentProvider)
        {
            flatContentProvider = (SmartOutlineFlatContentProvider) outlineCp;
            if (bslQuickOutline)
            {
                flatContentProvider.bindFlatLabelContext(subscriptionFlatLabels, labelSourceForFilter,
                        innerFilterLp, viewer, dialog);
            }
            flatContentProvider.rebuildLeafIndex(viewer.getInput());
            if (bslQuickOutline && subscriptionFlatLabels != null)
            {
                BslOutlineEventsSupport.enrichSubscriptionFlatLabels(subscriptionFlatLabels, viewer, dialog,
                        flatContentProvider.getIndexedLeaves(), labelSourceForFilter);
            }
        }
        if (flatContentProvider != null && !typeTree)
            smartFilter.bindFlatContentProvider(flatContentProvider);

        IStyledLabelProvider innerStyledLp = null;
        if (rawLp instanceof DelegatingStyledCellLabelProvider) {
            innerStyledLp = ((DelegatingStyledCellLabelProvider) rawLp).getStyledStringProvider();
        } else if (rawLp instanceof IStyledLabelProvider) {
            innerStyledLp = (IStyledLabelProvider) rawLp;
        }
        if (bslQuickOutline && innerStyledLp == null)
        {
            IBaseLabelProvider bslInner = BslOutlineEventsSupport.getBslOutlineInnerLabelProvider(dialog);
            if (bslInner instanceof IStyledLabelProvider)
                innerStyledLp = (IStyledLabelProvider) bslInner;
        }

        final SmartOutlineFlatContentProvider flatContentProviderRef = flatContentProvider;
        final SmartLabelHighlight highlightControl = installHighlightProvider(viewer, rawLp, baseLp,
                innerStyledLp, getFilterPattern(filterControl), dialogName, dialog, smartFilter,
                labelSourceForFilter, subscriptionFlatLabels);
        final boolean aefTree = highlightControl instanceof AefTreeItemHighlight;
        if (flatContentProviderRef == null || typeTree)
            viewer.addFilter(smartFilter);
        if (aefTree)
        {
            AefTreeItemHighlight aef = (AefTreeItemHighlight) highlightControl;
            aef.bindContext(smartFilter);
            aef.apply(viewer, patchedShell);
        }

        // --- Замена поля фильтра для диалогов выбора типа ---
        final Control fc;
        final FilterInputBox[] typeFilterBoxRef = new FilterInputBox[1];
        
        if (typeTree && filterControl != null) {
            // Находим штатный SearchBox (Composite) в иерархии
            Control searchBoxComposite = filterControl;
            while (searchBoxComposite != null && !searchBoxComposite.isDisposed()
                    && !(searchBoxComposite instanceof com._1c.g5.v8.dt.common.ui.controls.search.SearchBox)) {
                searchBoxComposite = searchBoxComposite.getParent();
            }
            
            if (searchBoxComposite != null && !searchBoxComposite.isDisposed()) {
                Composite parent = searchBoxComposite.getParent();
                Object layoutData = searchBoxComposite.getLayoutData();
                Control sibling = siblingBelow(searchBoxComposite);
                
                // Удаляем штатный SearchBox
                searchBoxComposite.dispose();
                
                // Горизонтальная строка: [FilterInputBox] [флажок]
                Composite filterRow = new Composite(parent, SWT.NONE);
                filterRow.setLayout(new GridLayout(2, false));
                filterRow.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

                // Создаем наш FilterInputBox БЕЗ onSearch — фильтрация через ModifyListener
                FilterInputBox newBox = FilterInputBox.forSelectType(filterRow, null);
                if (newBox != null) {
                    typeFilterBoxRef[0] = newBox;
                    SearchBox newSearchBox = newBox.widget();
                    GridData searchGd = new GridData(SWT.FILL, SWT.CENTER, true, false);
                    newSearchBox.setLayoutData(searchGd);
                    if (sibling != null && !sibling.isDisposed())
                        filterRow.moveAbove(sibling);
                    parent.layout(true, true);
                    
                    fc = newBox.inputControl();
                    newBox.scheduleFocusWhenReady();
                } else {
                    fc = filterControl;
                }

                // --- Флажок «Только помеченные» в filterRow справа от SearchBox ---
                installOnlyMarkedCheckbox(patchedShell, viewer, smartFilter,
                        highlightControl, aefTree, filterRow);
                installTypeNamesButton(patchedShell, filterRow);
                installIrBestTypeButton(patchedShell, viewer, filterRow);
            } else {
                fc = filterControl;
            }
        } else {
            fc = filterControl;
        }

        // ПРИОРИТЕТ 1: Рейтинг Имени (от большего к меньшему). setComparator вызывает refresh()
        // (см. StructuredViewer) — это последний рендер при открытии окна, поэтому он должен идти
        // ПОСЛЕ installOnlyMarkedCheckbox: иначе флажок «Только помеченные» (setMarkedOnly) был бы
        // установлен уже после этого рендера, его результат «затирался» и дерево открывалось
        // без фильтра, хотя флажок стоял (гонка при открытии).
        viewer.setComparator(new SmartOutlineComparator(smartFilter.getNamePremiumCache(), smartFilter.getParamPremiumCache(), baseLp, flatContentProvider, smartFilter));

        // Раскрытость дерева при открытии окна мы не трогаем вообще: нативный диалог сам
        // открывается в нужном состоянии — свёрнут, кроме пути к уже выбранному типу (который
        // штатно раскрыт и виден). applyTreeExpansion здесь вызывать не нужно и вредно: при
        // expandTopLevelByDefault=false (см. ниже) на пустом фильтре он либо ничего не делает,
        // либо схлопывает то, что нативный код уже правильно раскрыл для показа выбора.

        // Контейнер для хранения ссылки на текущую отложенную задачу (дебаунс)
        final Runnable[] pendingFilterTask = new Runnable[1];
        // Отдельный, более длинный дебаунс для дорогого раскрытия дерева типов — см.
        // scheduleTreeExpansion.
        final Runnable[] pendingExpandTask = new Runnable[1];
        // То же для нативной AEF-подсветки (самый тяжёлый шаг) — см. scheduleAefHighlight.
        final Runnable[] pendingAefTask = new Runnable[1];
        // Последний замер стоимости каждого шага — под адаптивный дебаунс (adaptiveDebounceMs):
        // на маленькой базе быстро, на большой сам растягивается пропорционально нагрузке.
        final long[] lastExpandCostMs = { 0 };
        final long[] lastAefCostMs = { 0 };
        final long[] lastFilterCostMs = { 0 };

        addFilterModifyListener(fc, new ModifyListener() {
            @Override
            public void modifyText(ModifyEvent e) {
                String pattern = getFilterPattern(fc);
//                if (typeFilterBoxRef[0] != null && !pattern.isEmpty()) {
//                    typeFilterBoxRef[0].remember(pattern);
//                }

                // При вводе текста — снимаем «Только помеченные»
                if (!pattern.isEmpty()) {
                    Object btnObj = patchedShell.getData(TYPE_MARKED_CHECKBOX_KEY);
                    if (btnObj instanceof Button btn && btn.getSelection()) {
                        btn.setSelection(false);
                        smartFilter.setMarkedOnly(false);
                    }
                }

                Display display = fc.getDisplay();

                // ОПТИМИЗАЦИЯ 2: Дебаунс. Отменяем прошлый таймер
                if (pendingFilterTask[0] != null) {
                    display.timerExec(-1, pendingFilterTask[0]);
                }

                pendingFilterTask[0] = new Runnable() {
                    @Override
                    public void run() {
                        executeSmartFilterUpdate(viewer, smartFilter, highlightControl,
                                flatContentProviderRef, bslQuickOutline, aefTree, typeTree,
                                pattern, patchedShell, dialog, fc, pendingExpandTask, pendingAefTask,
                                lastExpandCostMs, lastAefCostMs, lastFilterCostMs);
                    }
                };

                // Один символ фильтра почти ничего не сужает (совпадает почти со всем деревом
                // типов), но именно на нём случаются самые дорогие пересчёты — а пользователь,
                // как правило, тут же печатает следующий символ. Даём такому состоянию большую
                // фору: если следующий символ придёт раньше TYPE_TREE_SINGLE_CHAR_DEBOUNCE_MS,
                // эта задача будет отменена (см. timerExec(-1, ...) выше) и ни разу не выполнится.
                int delay;
                if (typeTree && pattern.trim().length() == 1)
                    // length()==0 (очистка фильтра) сюда не попадает намеренно — очистка должна
                    // отрабатывать быстро, а не с той же большой задержкой.
                    delay = TYPE_TREE_SINGLE_CHAR_DEBOUNCE_MS;
                else if (typeTree)
                    delay = adaptiveFilterDebounceMs(lastFilterCostMs[0]);
                else
                    delay = 150;
                display.timerExec(delay, pendingFilterTask[0]);
            }
        });

        fc.addDisposeListener(e -> {
            if (pendingFilterTask[0] != null && !fc.getDisplay().isDisposed()) {
                fc.getDisplay().timerExec(-1, pendingFilterTask[0]);
            }
            if (pendingExpandTask[0] != null && !fc.getDisplay().isDisposed()) {
                fc.getDisplay().timerExec(-1, pendingExpandTask[0]);
            }
            if (pendingAefTask[0] != null && !fc.getDisplay().isDisposed()) {
                fc.getDisplay().timerExec(-1, pendingAefTask[0]);
            }
        });

        // Навигация и Enter
        if (typeTree) {
            fc.addListener(SWT.Traverse, event -> {
                if (event.detail == SWT.TRAVERSE_RETURN) {
                    event.doit = false;
                    event.detail = SWT.TRAVERSE_NONE;
                    
                    Tree tree = viewer.getTree();
                    if (tree == null || tree.isDisposed()) return;
                    
                    // Если ничего не выделено — выделяем первый видимый элемент
                    if (tree.getSelectionCount() == 0) {
                        keepOrSelectFirstVisibleItem(viewer, smartFilter);
                    }
                    
                    // Переводим фокус в дерево
                    tree.setFocus();
                    tree.showSelection();
                    if (resolveTypeDescriptionModel(patchedShell) != null)
                        performTreeDoubleClick(viewer);
                }
            });
            FilterInputBoxListNavigation.installTreeNavigation(fc, viewer.getTree(), null);
            installTypeCopySupport(patchedShell, viewer, baseLp);
        } else {
            FilterInputBoxListNavigation.installTreeNavigation(fc, viewer.getTree(),
                    () -> {
                        if (tryActivateEventFromFilter(viewer, dialog))
                            return true;
                        recordOutlineOpenSelection(viewer, baseLp);
                        return false;
                    });
        }

        if (!typeTree)
        {
            installQuickOutlineHeaderButtons(fc, viewer, patchedShell, dialog, dialogName);
            installOutlineRecentPlacesOnOpen(viewer, baseLp);
            if (bslQuickOutline)
                centerInitialOutlineSelection(viewer);
        }

        if (bslQuickOutline)
            BslOutlineEventsSupport.installEventHandlerActivation(viewer, dialog, fc);

        if (!typeTree)
            BslSideHintOutlineInstall.installIfBsl(viewer, dialog, dialogName);
    }
    
    /**
     * По замерам обход дерева при широком фильтре занимает сотни мс — на каждое отдельное
     * нажатие клавиши это ощущается как подвисание ввода, даже
     * с потолком {@code SmartOutlineFilter.MAX_AUTO_EXPAND}. Раскрытие — не то, что нужно видеть
     * на КАЖДОМ промежуточном состоянии набора текста, поэтому раскрываем только когда ввод
     * реально остановился (отдельный, более длинный дебаунс, независимый от дебаунса самой
     * фильтрации — та должна оставаться отзывчивой).
     *
     * Интервал — АДАПТИВНЫЙ (см. {@link #adaptiveDebounceMs}), а не фиксированная константа:
     * подобранное на маленькой тестовой базе число здесь не годится — на конфигурации на порядок
     * крупнее и раскрытие, и нативная AEF-подсветка (см. {@link #scheduleAefHighlight}) сами по
     * себе кратно дороже, а дебаунс должен растягиваться вместе с реальной стоимостью, не раньше.
     */
    private static final int EXPAND_DEBOUNCE_MIN_MS = 400;
    private static final int EXPAND_DEBOUNCE_MAX_MS = 3000;
    private static final int EXPAND_DEBOUNCE_MULTIPLIER = 3;

    /** Однобуквенный (или короче) фильтр на дереве типов почти не сужает список, но именно на
     * нём случаются самые дорогие пересчёты — отдельная большая задержка, независимая от
     * адаптивного дебаунса выше (тот подстраивается под уже измеренную стоимость, а тут стоимость
     * ещё не измерена — первый символ вообще). */
    private static final int TYPE_TREE_SINGLE_CHAR_DEBOUNCE_MS = 1000;

    /** Базовый дебаунс самой фильтрации (список должен обновляться быстро) — растягивается
     * заметно меньше и в более узких пределах, чем раскрытие/AEF-подсветка (см. выше). */
    private static final int FILTER_DEBOUNCE_MIN_MS = 150;
    private static final int FILTER_DEBOUNCE_MAX_MS = 800;
    private static final int FILTER_DEBOUNCE_MULTIPLIER = 2;

    private static int adaptiveDebounceMs(long lastElapsedMs)
    {
        return adaptiveDebounceMs(lastElapsedMs, EXPAND_DEBOUNCE_MIN_MS, EXPAND_DEBOUNCE_MAX_MS,
                EXPAND_DEBOUNCE_MULTIPLIER);
    }

    private static int adaptiveFilterDebounceMs(long lastElapsedMs)
    {
        return adaptiveDebounceMs(lastElapsedMs, FILTER_DEBOUNCE_MIN_MS, FILTER_DEBOUNCE_MAX_MS,
                FILTER_DEBOUNCE_MULTIPLIER);
    }

    private static int adaptiveDebounceMs(long lastElapsedMs, int minMs, int maxMs, int multiplier)
    {
        long target = lastElapsedMs * multiplier;
        if (target < minMs)
            return minMs;
        if (target > maxMs)
            return maxMs;
        return (int) target;
    }

    private static void scheduleTreeExpansion(SmartOutlineFilter smartFilter, TreeViewer viewer,
            Runnable[] pendingExpandTask, long[] lastExpandCostMs)
    {
        Control control = viewer.getControl();
        if (control == null || control.isDisposed())
            return;
        Display display = control.getDisplay();
        if (pendingExpandTask[0] != null)
            display.timerExec(-1, pendingExpandTask[0]);
        pendingExpandTask[0] = () -> {
            if (control.isDisposed())
                return;
            long start = System.nanoTime();
            smartFilter.applyTreeExpansion(viewer);
            lastExpandCostMs[0] = (System.nanoTime() - start) / 1_000_000L;
        };
        display.timerExec(adaptiveDebounceMs(lastExpandCostMs[0]), pendingExpandTask[0]);
    }

    /**
     * {@code AefTreeItemHighlight.apply} (нативный {@code performSearch} + repaint) — самый
     * тяжёлый шаг на каждое нажатие клавиши. Красная подсветка, как и раскрытие дерева, не
     * обязана поспевать за КАЖДЫМ промежуточным символом — откладываем тем же приёмом, с тем же
     * адаптивным интервалом.
     */
    private static void scheduleAefHighlight(AefTreeItemHighlight aef, TreeViewer viewer, Shell patchedShell,
            Runnable[] pendingAefTask, long[] lastAefCostMs)
    {
        Control control = viewer.getControl();
        if (control == null || control.isDisposed())
            return;
        Display display = control.getDisplay();
        if (pendingAefTask[0] != null)
            display.timerExec(-1, pendingAefTask[0]);
        pendingAefTask[0] = () -> {
            if (control.isDisposed())
                return;
            long start = System.nanoTime();
            aef.apply(viewer, patchedShell);
            lastAefCostMs[0] = (System.nanoTime() - start) / 1_000_000L;
        };
        display.timerExec(adaptiveDebounceMs(lastAefCostMs[0]), pendingAefTask[0]);
    }

    private static void executeSmartFilterUpdate(TreeViewer viewer, SmartOutlineFilter smartFilter,
            SmartLabelHighlight highlightControl, SmartOutlineFlatContentProvider flatContentProvider,
            boolean bslQuickOutline, boolean aefTree, boolean typeTree,
            String pattern, Shell patchedShell, Object dialog, Control filterControl,
            Runnable[] pendingExpandTask, Runnable[] pendingAefTask,
            long[] lastExpandCostMs, long[] lastAefCostMs, long[] lastFilterCostMs) {
        
        Control control = viewer.getControl();
        if (control == null || control.isDisposed()) return;
        
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed()) return;
        
        BslSideHintOutlineInstall.cancelPendingHintUpdate(tree);
        tree.setData(BslSideHintOutlineInstall.SUPPRESS_SELECTION_KEY, Boolean.TRUE);
        tree.setRedraw(false);
        try {
            String lastPattern = tree.getData(LAST_PATTERN_KEY) instanceof String
                ? (String) tree.getData(LAST_PATTERN_KEY) : ""; //$NON-NLS-1$

            // Паттерн реально не изменился — делать нечего. Без этой проверки паразитное
            // modifyText с тем же (например, пустым) текстом — а такое бывает при создании/замене
            // поля фильтра на FilterInputBox — заново прогоняло бы refresh/раскрытие/AEF-подсветку
            // и МОГЛО СХЛОПНУТЬ то, что пользователь только что раскрыл вручную (раскрытие при
            // пустом паттерне теперь осмысленно возвращает дерево к снимку на момент открытия —
            // см. SmartOutlineFilter.applyTreeExpansion/initialExpandedElements).
            if (pattern.equals(lastPattern))
                return;

            boolean clearingFilter = pattern.isEmpty() && !lastPattern.isEmpty();
            IStructuredSelection pendingSelection = takePendingClearSelection(filterControl);
            if (pendingSelection == null && clearingFilter
                && viewer.getSelection() instanceof IStructuredSelection)
                pendingSelection = (IStructuredSelection) viewer.getSelection();
            final IStructuredSelection savedSelection = pendingSelection;

            // 1. Очищаем кэши и задаем новый текст поиска
            smartFilter.refreshPattern(pattern);

            // 2. Паттерн подсветки (styled label — при refresh; AEF — после refresh)
            if (highlightControl != null)
                highlightControl.setHighlightPattern(pattern);

            // 3. Обновляем только видимые элементы — плоский список уже пересобран в content provider
            long refreshStart = System.nanoTime();
            viewer.refresh(true);
            if (typeTree)
                lastFilterCostMs[0] = (System.nanoTime() - refreshStart) / 1_000_000L;

            if (typeTree)
                scheduleTreeExpansion(smartFilter, viewer, pendingExpandTask, lastExpandCostMs);

            if (highlightControl instanceof AefTreeItemHighlight)
                scheduleAefHighlight((AefTreeItemHighlight) highlightControl, viewer, patchedShell,
                        pendingAefTask, lastAefCostMs);

            // 4. Выделение: при очистке — прежняя строка, при фильтре — первая видимая
            if (clearingFilter)
                restoreOutlineSelection(viewer, smartFilter, savedSelection);
            else if (!pattern.isEmpty() && !aefTree)
                keepOrSelectFirstVisibleItem(viewer, smartFilter);

            tree.setData(LAST_PATTERN_KEY, pattern);
        } finally {
            tree.setData(BslSideHintOutlineInstall.SUPPRESS_SELECTION_KEY, null);
            tree.setRedraw(true);
        }
        if (bslQuickOutline)
            BslSideHintOutlineInstall.refreshAfterFilter(viewer, dialog);
    }
    
    private static Control siblingBelow(Control control)
    {
        Composite parent = control.getParent();
        if (parent == null)
            return null;
        Control[] children = parent.getChildren();
        for (int i = 0; i < children.length; i++)
        {
            if (children[i] == control && i + 1 < children.length)
                return children[i + 1];
        }
        return null;
    }
    
    /** Имитирует двойной клик по текущей выделенной строке дерева. */
    private static void performTreeDoubleClick(TreeViewer viewer) {
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed()) return;
        TreeItem[] selection = tree.getSelection();
        if (selection.length == 0) return;
        TreeItem item = selection[0];
        Event event = new Event();
        event.type = SWT.MouseDoubleClick;
        event.widget = tree;
        event.item = item;
        event.button = 1;
        event.count = 2;
        tree.notifyListeners(SWT.MouseDoubleClick, event);
    }

    private static void wrapContentProviderForFlatOutline(TreeViewer viewer, SmartOutlineFilter smartFilter,
                                                          ILabelProvider baseLp, boolean typeTree)
    {
        if (typeTree || viewer == null)
            return;
        Object cp = viewer.getContentProvider();
        if (!(cp instanceof ITreeContentProvider))
            return;
        if (cp instanceof SmartOutlineFlatContentProvider)
            return;
        viewer.setContentProvider(new SmartOutlineFlatContentProvider((ITreeContentProvider) cp, smartFilter, baseLp));
    }

    /** Enter / двойной клик в схеме модуля — запись в «Последние места» (не при смене выделения). */
    private static void installOutlineRecentPlacesOnOpen(TreeViewer viewer, ILabelProvider baseLp)
    {
        if (viewer == null)
            return;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return;
        if (Boolean.TRUE.equals(tree.getData(OUTLINE_RECENT_ON_OPEN_KEY)))
            return;
        tree.setData(OUTLINE_RECENT_ON_OPEN_KEY, Boolean.TRUE);
        tree.addListener(SWT.DefaultSelection, event -> recordOutlineOpenSelection(viewer, baseLp));
    }

    /** Помещает выбранный при открытии метод ближе к середине видимой области. */
    private static void centerInitialOutlineSelection(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        tree.getDisplay().asyncExec(() -> {
            if (tree.isDisposed() || tree.getSelectionCount() == 0)
                return;
            TreeItem selected = tree.getSelection()[0];
            if (selected.isDisposed())
                return;
            int rowsAbove = Math.max(0, tree.getClientArea().height / Math.max(1, tree.getItemHeight()) / 2);
            TreeItem top = selected;
            for (int i = 0; i < rowsAbove; i++)
            {
                TreeItem previous = previousVisibleOutlineItem(top);
                if (previous == null)
                    break;
                top = previous;
            }
            tree.setTopItem(top);
        });
    }

    private static TreeItem previousVisibleOutlineItem(TreeItem item)
    {
        TreeItem parent = item.getParentItem();
        TreeItem[] siblings = parent == null ? item.getParent().getItems() : parent.getItems();
        int index = parent == null ? item.getParent().indexOf(item) : parent.indexOf(item);
        if (index == 0)
            return parent;
        TreeItem previous = siblings[index - 1];
        while (previous.getExpanded() && previous.getItemCount() > 0)
            previous = previous.getItem(previous.getItemCount() - 1);
        return previous;
    }

    private static void recordOutlineOpenSelection(TreeViewer viewer, ILabelProvider baseLp)
    {
        if (viewer == null)
            return;
        if (!(viewer.getSelection() instanceof IStructuredSelection sel))
            return;
        if (sel.isEmpty())
            return;
        RecentPlacesTracker.recordOutlineSelection(viewer, sel.getFirstElement(), baseLp);
    }

    /** Иконка ✕ из {@code SearchBox} в плагине {@code com._1c.g5.v8.dt.common.ui}. */
    private static Image loadClearImage()
    {
        try
        {
            // Загружаем через ImageDescriptor из того же OSGi-bundle, что и SearchBox
            Class<?> sbCls = Class.forName(
                    "com._1c.g5.v8.dt.common.ui.controls.search.SearchBox"); //$NON-NLS-1$
            java.net.URL url = sbCls.getResource("icons/clear.png"); //$NON-NLS-1$
            if (url != null)
                return ImageDescriptor.createFromURL(url).createImage(false);
        }
        catch (Exception ignored) {}
        return null;
    }

    private static void tryInstallOutlineHeaderButtons(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return;
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        Object dialog = findDialog(shell);
        if (dialog == null)
            return;
        String dialogName = dialog.getClass().getName();
        String shellTitle = shell.getText();
        if (!mightBeSmartFilterShell(shell, shellTitle))
            return;
        if (isTypeTreeDialog(shellTitle, dialogName))
            return;
        Control filterControl = findFilterControl(shell, dialog);
        if (filterControl == null || Boolean.TRUE.equals(filterControl.getData(CLEAR_INSTALLED_KEY)))
            return;
        if (resolveOutlineToolBar(dialog, filterControl) == null)
            return;
        Tree tree = findTreeWidget(shell);
        TreeViewer viewer = tree != null ? findTreeViewer(tree, shell, dialog) : null;
        installQuickOutlineHeaderButtons(filterControl, viewer, shell, dialog, dialogName);
    }

    private static void installQuickOutlineHeaderButtons(Control filterControl, TreeViewer viewer, Shell shell,
            Object dialog, String dialogName)
    {
        if (filterControl == null || filterControl.isDisposed())
            return;
        if (Boolean.TRUE.equals(filterControl.getData(CLEAR_INSTALLED_KEY)))
            return;

        Composite parent = filterControl.getParent();
        if (parent == null || parent.isDisposed())
            return;

        ToolBar menuBar = resolveOutlineToolBar(dialog, filterControl);
        if (menuBar != null)
        {
            Composite headerRow = resolveOutlineHeaderRow(filterControl, menuBar);
            if (headerRow == null)
                return;
            if (hasOutlineComfortToolBar(headerRow))
            {
                filterControl.setData(CLEAR_INSTALLED_KEY, Boolean.TRUE);
                return;
            }
            installQuickOutlineHeaderComfortToolBar(filterControl, viewer, shell, dialog, dialogName, menuBar,
                    headerRow);
            return;
        }

        Composite headerRow = filterControl.getParent();
        if (headerRow == null || headerRow.isDisposed() || !isOutlineHeaderRow(headerRow, filterControl))
            return;
        installQuickOutlineHeaderButtonsFallback(filterControl, viewer, shell, dialog, dialogName, headerRow);
    }

    /** Отдельный тулбар слева от штатного ▼ ({@link DebugInspectorHook} — не в menuBar: на нём MouseDown → showDialogMenu). */
    private static void installQuickOutlineHeaderComfortToolBar(Control filterControl, TreeViewer viewer, Shell shell,
            Object dialog, String dialogName, ToolBar menuBar, Composite titleArea)
    {
        if (titleArea == null || titleArea.isDisposed())
            return;

        stripComfortItemsFromMenuBar(menuBar);

        boolean bslQuickOutline = dialogName != null && dialogName.contains("BslQuickOutlinePopup"); //$NON-NLS-1$
        Color titleBg = titleArea.getBackground();
        Object menuBarLayout = menuBar.getLayoutData();

        ToolBar comfortBar = new ToolBar(titleArea, SWT.FLAT | SWT.LEFT);
        markOutlineComfortHeader(comfortBar);
        comfortBar.setBackground(titleBg);
        comfortBar.setLayoutData(outlineComfortToolBarGridData());

        Image clearImg = loadClearImage();
        ToolItem clearItem = new ToolItem(comfortBar, SWT.PUSH);
        if (clearImg != null)
        {
            clearItem.setImage(clearImg);
            clearItem.setToolTipText("Очистить фильтр" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            comfortBar.addDisposeListener(e -> clearImg.dispose());
        }
        else
        {
            clearItem.setText("✕"); //$NON-NLS-1$
            clearItem.setToolTipText("Очистить фильтр" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        }

        ToolItem commonItem = null;
        ToolItem detailedItem = null;
        if (bslQuickOutline)
        {
            commonItem = new ToolItem(comfortBar, SWT.PUSH);
            commonItem.setText("Общие ИР"); //$NON-NLS-1$
            commonItem.setToolTipText("Список общих методов в ИР" + Global.pluginSignForTooltip()); //$NON-NLS-1$

            detailedItem = new ToolItem(comfortBar, SWT.PUSH);
            detailedItem.setText("Подробно ИР"); //$NON-NLS-1$
            detailedItem.setToolTipText("Список методов модуля в ИР" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        }

        filterControl.setData(CLEAR_INSTALLED_KEY, Boolean.TRUE);
        comfortBar.setData(CLEAR_BUTTON_KEY, clearItem);
        clearItem.addListener(SWT.Selection, e -> {
            if (viewer != null && viewer.getSelection() instanceof IStructuredSelection)
                filterControl.setData(PENDING_CLEAR_SELECTION_KEY, viewer.getSelection());
            setFilterText(filterControl, ""); //$NON-NLS-1$
            if (!filterControl.isDisposed())
                filterControl.forceFocus();
        });

        if (commonItem != null)
            commonItem.addListener(SWT.Selection, e -> runIrCommandAndCloseOutline(filterControl, dialog, shell, false));
        if (detailedItem != null)
            detailedItem.addListener(SWT.Selection, e -> runIrCommandAndCloseOutline(filterControl, dialog, shell, true));

        if (menuBar.getParent() == titleArea)
            comfortBar.moveAbove(menuBar);

        applyOutlineMenuBarGridData(menuBar, menuBarLayout);

        if (titleArea.getLayout() instanceof GridLayout gridLayout && gridLayout.numColumns > 1)
            gridLayout.numColumns = Math.max(gridLayout.numColumns, bslQuickOutline ? 4 : 3);

        titleArea.layout(true, true);
    }

    /**
     * Строка заголовка: наименьший общий предок поля фильтра и ▼-toolbar, где оба — прямые дети.
     * Не путать с телом диалога (SashForm / Tree / таблица в том же GridLayout).
     */
    private static Composite resolveOutlineHeaderRow(Control filterControl, ToolBar menuBar)
    {
        if (filterControl == null || filterControl.isDisposed()
                || menuBar == null || menuBar.isDisposed())
            return null;

        Composite lca = lowestCommonDirectParent(filterControl, menuBar);
        if (lca != null && isOutlineHeaderRow(lca, filterControl))
            return lca;

        Composite menuParent = menuBar.getParent();
        if (menuParent != null && !menuParent.isDisposed()
                && containsControl(menuParent, filterControl)
                && isOutlineHeaderRow(menuParent, filterControl))
            return menuParent;

        return null;
    }

    private static Composite lowestCommonDirectParent(Control first, Control second)
    {
        if (first == null || second == null || first.isDisposed() || second.isDisposed())
            return null;
        for (Composite parent = first.getParent(); parent != null && !parent.isDisposed(); parent = parent.getParent())
        {
            if (isDirectChild(parent, second))
                return parent;
        }
        return null;
    }

    private static boolean isDirectChild(Composite parent, Control child)
    {
        if (parent == null || child == null || parent.isDisposed() || child.isDisposed())
            return false;
        for (Control candidate : parent.getChildren())
        {
            if (candidate == child)
                return true;
        }
        return false;
    }

    private static boolean containsControl(Composite composite, Control control)
    {
        if (composite == null || control == null || composite.isDisposed() || control.isDisposed())
            return false;
        for (Composite parent = control.getParent(); parent != null && !parent.isDisposed(); parent = parent.getParent())
        {
            if (parent == composite)
                return true;
            if (parent instanceof Shell)
                break;
        }
        return false;
    }

    private static boolean isOutlineHeaderRow(Composite row, Control filterControl)
    {
        if (row == null || row.isDisposed() || filterControl == null || filterControl.isDisposed())
            return false;
        if (!containsControl(row, filterControl))
            return false;
        for (Control child : row.getChildren())
        {
            if (isOutlineContentControl(child))
                return false;
        }
        return true;
    }

    private static boolean isOutlineContentControl(Control control)
    {
        if (control == null || control.isDisposed())
            return false;
        if (control instanceof Tree || control instanceof SashForm || control instanceof Table)
            return true;
        if (control instanceof CTabFolder || control instanceof ScrolledComposite)
            return true;
        return control.getClass().getName().contains("DtTreeView"); //$NON-NLS-1$
    }

    private static boolean hasOutlineComfortToolBar(Composite titleArea)
    {
        if (titleArea == null || titleArea.isDisposed())
            return false;
        for (Control child : titleArea.getChildren())
        {
            if (isOutlineComfortHeader(child))
                return true;
        }
        return false;
    }

    private static void markOutlineComfortHeader(Control control)
    {
        control.setData(OUTLINE_COMFORT_HEADER_KEY, Boolean.TRUE);
    }

    private static boolean isOutlineComfortHeader(Control control)
    {
        return control != null && !control.isDisposed()
            && Boolean.TRUE.equals(control.getData(OUTLINE_COMFORT_HEADER_KEY));
    }

    private static GridData outlineComfortToolBarGridData()
    {
        return new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
    }

    private static void stripComfortItemsFromMenuBar(ToolBar menuBar)
    {
        if (menuBar == null || menuBar.isDisposed())
            return;
        for (ToolItem item : menuBar.getItems())
        {
            if (item.isDisposed())
                continue;
            if (Boolean.TRUE.equals(item.getData(HEADER_BUTTON_KEY)))
                item.dispose();
        }
    }

    private static void saveOutlineMenuBarLayout(ToolBar menuBar, Object menuBarLayout)
    {
        if (menuBar == null || menuBar.isDisposed() || menuBarLayout == null)
            return;
        if (menuBar.getData(OUTLINE_MENU_LAYOUT_KEY) == null)
            menuBar.setData(OUTLINE_MENU_LAYOUT_KEY, menuBarLayout);
    }

    private static void applyOutlineMenuBarGridData(ToolBar menuBar, Object originalLayout)
    {
        if (menuBar == null || menuBar.isDisposed())
            return;
        Object layoutSource = originalLayout;
        if (layoutSource == null)
            layoutSource = menuBar.getData(OUTLINE_MENU_LAYOUT_KEY);
        saveOutlineMenuBarLayout(menuBar, layoutSource);
        GridData gd = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
        if (layoutSource instanceof GridData src)
            gd.verticalIndent = src.verticalIndent;
        else if (menuBar.getLayoutData() instanceof GridData current)
            gd.verticalIndent = current.verticalIndent;
        gd.widthHint = computeToolBarContentWidth(menuBar);
        menuBar.setLayoutData(gd);
    }

    private static void installQuickOutlineHeaderButtonsFallback(Control filterControl, TreeViewer viewer, Shell shell,
            Object dialog, String dialogName, Composite parent)
    {
        boolean bslQuickOutline = dialogName != null && dialogName.contains("BslQuickOutlinePopup"); //$NON-NLS-1$
        int extraButtons = bslQuickOutline ? 2 : 0;

        Image clearImg = loadClearImage();
        Button clear = new Button(parent, SWT.PUSH);
        clear.setData("org.eclipse.e4.ui.css.id", "tormozit-clear-button"); //$NON-NLS-1$ //$NON-NLS-2$
        if (clearImg != null)
        {
            clear.setImage(clearImg);
            clear.setToolTipText("Очистить фильтр" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            clear.addDisposeListener(e -> clearImg.dispose());
        }
        else
        {
            clear.setText("✕"); //$NON-NLS-1$
            clear.setToolTipText("Очистить фильтр" + Global.pluginSignForTooltip()); //$NON-NLS-1$
        }
        configureOutlineHeaderButton(clear);

        Button commonBtn = null;
        Button detailedBtn = null;
        if (bslQuickOutline)
        {
            commonBtn = new Button(parent, SWT.PUSH);
            commonBtn.setText("Общие ИР"); //$NON-NLS-1$
            commonBtn.setToolTipText("Список общих методов в ИР" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            configureOutlineHeaderButton(commonBtn);

            detailedBtn = new Button(parent, SWT.PUSH);
            detailedBtn.setText("Подробно ИР"); //$NON-NLS-1$
            detailedBtn.setToolTipText("Список методов модуля в ИР" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            configureOutlineHeaderButton(detailedBtn);
        }

        org.eclipse.swt.widgets.Layout layout = parent.getLayout();
        if (layout instanceof GridLayout gridLayout && gridLayout.numColumns > 1)
        {
            Object ld = filterControl.getLayoutData();
            GridData filterGd = ld instanceof GridData ? (GridData) ld : null;
            reserveHeaderColumns(filterGd, gridLayout, 1 + extraButtons);
        }
        else if (!(layout instanceof RowLayout) && layout instanceof GridLayout)
        {
            parent.setLayout(new RowLayout(SWT.HORIZONTAL));
        }

        clear.pack();
        if (commonBtn != null)
            commonBtn.pack();
        if (detailedBtn != null)
            detailedBtn.pack();

        Control viewMenuControl = findViewMenuControl(parent, filterControl);
        if (viewMenuControl != null && !viewMenuControl.isDisposed())
        {
            if (detailedBtn != null && !detailedBtn.isDisposed())
                detailedBtn.moveAbove(viewMenuControl);
            if (commonBtn != null && !commonBtn.isDisposed())
                commonBtn.moveAbove(detailedBtn != null ? detailedBtn : viewMenuControl);
            clear.moveAbove(commonBtn != null ? commonBtn : viewMenuControl);
        }

        filterControl.setData(CLEAR_INSTALLED_KEY, Boolean.TRUE);
        parent.setData(CLEAR_BUTTON_KEY, clear);
        clear.addListener(SWT.Selection, e -> {
            if (viewer != null && viewer.getSelection() instanceof IStructuredSelection)
                filterControl.setData(PENDING_CLEAR_SELECTION_KEY, viewer.getSelection());
            setFilterText(filterControl, ""); //$NON-NLS-1$
            if (!filterControl.isDisposed())
                filterControl.forceFocus();
        });

        if (commonBtn != null)
            commonBtn.addListener(SWT.Selection, e -> runIrCommandAndCloseOutline(filterControl, dialog, shell, false));
        if (detailedBtn != null)
            detailedBtn.addListener(SWT.Selection, e -> runIrCommandAndCloseOutline(filterControl, dialog, shell, true));

        parent.layout(true, true);
        if (shell != null && !shell.isDisposed())
            shell.layout(true, true);
    }

    /**
     * Команды «Общие ИР» / «Подробно ИР» открывают отдельное окно, поэтому попап быстрой схемы модуля
     * закрываем сразу. Текст фильтра и редактор читаем до закрытия — после dispose они недоступны.
     */
    private static void runIrCommandAndCloseOutline(Control filterControl, Object dialog, Shell shell,
            boolean onlyThisModule)
    {
        Display display = filterControl != null && !filterControl.isDisposed()
            ? filterControl.getDisplay() : Display.getDefault();
        String pattern = getFilterPattern(filterControl);
        BslXtextEditor editor = IrMethodListHandler.resolveBslEditor(dialog);
        closeQuickOutlinePopup(dialog, shell);
        display.asyncExec(() -> {
            if (onlyThisModule)
                IrMethodListHandler.openModuleMethods(editor, pattern);
            else
                IrMethodListHandler.openCommonMethods(editor, pattern);
        });
    }

    private static void closeQuickOutlinePopup(Object dialog, Shell shell)
    {
        Shell popupShell = shell;
        if (dialog != null)
        {
            if (popupShell == null || popupShell.isDisposed())
            {
                Object candidate = Global.invoke(dialog, "getShell"); //$NON-NLS-1$
                if (candidate instanceof Shell resolved)
                    popupShell = resolved;
            }
            try
            {
                Global.invoke(dialog, "dispose"); //$NON-NLS-1$
            }
            catch (RuntimeException ignored)
            {
                // штатный dispose может зависеть от состояния попапа — закроем shell напрямую ниже
            }
        }
        if (popupShell != null && !popupShell.isDisposed())
            popupShell.dispose();
    }

    private static ToolBar resolveOutlineToolBar(Object dialog, Control filterControl)
    {
        ToolBar candidate = null;
        if (dialog != null)
        {
            Object bar = Global.getField(dialog, "toolBar"); //$NON-NLS-1$
            if (bar instanceof ToolBar toolBar && !toolBar.isDisposed())
                candidate = toolBar;
        }
        if (candidate == null && filterControl != null && !filterControl.isDisposed())
        {
            Composite parent = filterControl.getParent();
            if (parent != null && !parent.isDisposed())
            {
                Control found = findViewMenuControl(parent, filterControl);
                if (found instanceof ToolBar toolBar && !toolBar.isDisposed())
                    candidate = toolBar;
            }
        }
        if (candidate == null)
            return null;
        if (resolveOutlineHeaderRow(filterControl, candidate) == null)
            return null;
        return candidate;
    }

    private static int computeToolBarContentWidth(ToolBar toolBar)
    {
        if (toolBar == null || toolBar.isDisposed())
            return SWT.DEFAULT;
        toolBar.pack();
        Point size = toolBar.getSize();
        if (size.x > 0)
            return size.x;
        int width = 0;
        for (ToolItem item : toolBar.getItems())
        {
            if (item.isDisposed())
                continue;
            Rectangle bounds = item.getBounds();
            if (bounds.width > 0)
                width += bounds.width;
        }
        return width > 0 ? width : SWT.DEFAULT;
    }

    private static void configureOutlineHeaderButton(Button button)
    {
        button.addListener(SWT.MouseDown, e -> e.doit = false);
        button.setData("__noFocus", Boolean.TRUE); //$NON-NLS-1$
        button.setData(HEADER_BUTTON_KEY, Boolean.TRUE);
        button.setLayoutData(new GridData(SWT.NONE, SWT.CENTER, false, false));
    }

    private static void reserveHeaderColumns(GridData filterGd, GridLayout gl, int columns)
    {
        for (int i = 0; i < columns; i++)
        {
            if (filterGd != null && filterGd.horizontalSpan > 1)
                filterGd.horizontalSpan--;
            gl.numColumns = Math.max(gl.numColumns + 1, 2);
        }
    }

    /** Штатная кнопка ▼ меню окна PopupDialog — sibling поля фильтра в строке заголовка. */
    private static Control findViewMenuControl(Composite parent, Control filterControl)
    {
        if (parent == null || parent.isDisposed())
            return null;
        Control fallback = null;
        for (Control child : parent.getChildren())
        {
            if (child == filterControl || child.isDisposed())
                continue;
            if (Boolean.TRUE.equals(child.getData(HEADER_BUTTON_KEY)))
                continue;
            if (isOutlineComfortHeader(child))
                continue;
            if (child instanceof ToolBar)
                return child;
            if (fallback == null)
                fallback = child;
        }
        return fallback;
    }

    private static IStructuredSelection takePendingClearSelection(Control filterControl)
    {
        if (filterControl == null)
            return null;
        Object pending = filterControl.getData(PENDING_CLEAR_SELECTION_KEY);
        filterControl.setData(PENDING_CLEAR_SELECTION_KEY, null);
        return pending instanceof IStructuredSelection ? (IStructuredSelection) pending : null;
    }

    private static void restoreOutlineSelection(TreeViewer viewer, SmartOutlineFilter smartFilter,
                                                IStructuredSelection selection)
    {
        if (viewer == null || selection == null || selection.isEmpty())
            return;
        Object element = selection.getFirstElement();
        Set<Object> toExpand = new LinkedHashSet<>();
        if (smartFilter.isExpandTopLevelByDefault())
            smartFilter.collectTopLevelExpansion(viewer, toExpand);
        addAncestorChain(viewer, element, toExpand);
        if (!toExpand.isEmpty())
            viewer.setExpandedElements(toExpand.toArray());
        viewer.setSelection(new StructuredSelection(element), true);
    }

    private static void addAncestorChain(TreeViewer viewer, Object element, Set<Object> toExpand)
    {
        if (viewer == null || element == null || toExpand == null)
            return;
        Object cp = viewer.getContentProvider();
        if (!(cp instanceof ITreeContentProvider))
            return;
        ITreeContentProvider tcp = (ITreeContentProvider) cp;
        Object parent = tcp.getParent(element);
        boolean found = false;
        while (parent != null)
        {
            toExpand.add(parent);
            found = true;
            parent = tcp.getParent(parent);
        }
        if (found)
            return;
        // getParent() у некоторых нативных ITreeContentProvider (например, дерево типов —
        // StaticTreeContentProvider) не реализован и всегда возвращает null (обнаружено по
        // временному логу: ancestorsAdded=0 для заведомо не корневого элемента). Резервный путь —
        // ищем элемент сверху вниз через getChildren(), раз getParent() снизу вверх не работает.
        Object input = viewer.getInput();
        if (input == null)
            return;
        for (Object root : tcp.getElements(input))
        {
            if (findPathTo(tcp, root, element, toExpand))
                break;
        }
    }

    private static boolean findPathTo(ITreeContentProvider cp, Object node, Object target, Set<Object> toExpand)
    {
        if (node == null)
            return false;
        if (node.equals(target))
            return true;
        if (!cp.hasChildren(node))
            return false;
        for (Object child : cp.getChildren(node))
        {
            if (findPathTo(cp, child, target, toExpand))
            {
                toExpand.add(node);
                return true;
            }
        }
        return false;
    }

    private static void setFilterText(Control filterControl, String text)
    {
        if (filterControl instanceof Text)
            ((Text) filterControl).setText(text);
        else if (filterControl instanceof StyledText)
            ((StyledText) filterControl).setText(text);
    }

    private static String getFilterPattern(Control filterControl)
    {
        if (filterControl == null || filterControl.isDisposed())
            return ""; //$NON-NLS-1$
        if (filterControl instanceof Text)
            return ((Text) filterControl).getText();
        if (filterControl instanceof StyledText)
            return ((StyledText) filterControl).getText();
        return ""; //$NON-NLS-1$
    }

    private static void addFilterModifyListener(Control filterControl, ModifyListener listener)
    {
        if (filterControl instanceof Text)
            ((Text) filterControl).addModifyListener(listener);
        else if (filterControl instanceof StyledText)
            ((StyledText) filterControl).addModifyListener(listener);
    }
    private static void keepOrSelectFirstVisibleItem(TreeViewer viewer, SmartOutlineFilter smartFilter)
    {
        if (viewer == null)
            return;
        if (isCurrentSelectionStillVisible(viewer))
        {
            Tree tree = viewer.getTree();
            if (tree != null && !tree.isDisposed())
            {
                TreeItem[] selection = tree.getSelection();
                if (selection != null && selection.length > 0 && !selection[0].isDisposed())
                    tree.showItem(selection[0]);
            }
            return;
        }
        selectFirstVisibleItem(viewer, smartFilter);
    }

    private static boolean isCurrentSelectionStillVisible(TreeViewer viewer)
    {
        if (viewer == null)
            return false;
        if (!(viewer.getSelection() instanceof IStructuredSelection sel) || sel.isEmpty())
            return false;
        Object element = sel.getFirstElement();
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return false;
        return findTreeItemForElement(tree.getItems(), element) != null;
    }

    private static TreeItem findTreeItemForElement(TreeItem[] items, Object element)
    {
        if (items == null || element == null)
            return null;
        for (TreeItem item : items)
        {
            if (item == null || item.isDisposed())
                continue;
            if (element.equals(item.getData()))
                return item;
            TreeItem nested = findTreeItemForElement(item.getItems(), element);
            if (nested != null)
                return nested;
        }
        return null;
    }

    private static void selectFirstVisibleItem(TreeViewer viewer, SmartOutlineFilter smartFilter) {
        if (viewer == null)
            return;
        Control control = viewer.getControl();
        if (control == null || control.isDisposed() || !(control instanceof Tree))
            return;
        Tree tree = (Tree) control;
        if (tree.getItemCount() <= 0)
            return;
        try
        {
            TreeItem first = tree.getItem(0);
            if (first == null || first.isDisposed())
                return;
            TreeItem terminal = first;
            if (smartFilter == null || !smartFilter.isFlattenWhenFiltered() || !smartFilter.isFiltering())
                terminal = getFirstTerminalItem(first);
            if (terminal == null || terminal.isDisposed())
                return;
            Object element = terminal.getData();
            if (element != null)
                viewer.setSelection(new StructuredSelection(element), true);
            else
                tree.setSelection(terminal);
            tree.showItem(terminal);
        }
        catch (RuntimeException ignored) {}
    }
    
    private static TreeItem getFirstTerminalItem(TreeItem item) {
        if (item == null) return null;
        TreeItem[] children = item.getItems();
        if (children.length == 0) return item;
        return getFirstTerminalItem(children[0]);
    }
    
    private static IBaseLabelProvider resolveNativeLabelProvider(TreeViewer viewer, Object dialog,
            IBaseLabelProvider viewerLp)
    {
        if (viewerLp instanceof StyledCellLabelProvider)
            return viewerLp;
        if (treeUsesAefViewModels(viewer))
            return viewerLp;

        Object[] roots = { dialog, viewer };
        for (Object root : roots)
        {
            if (root == null)
                continue;
            for (String field : new String[] { "treeComponent", "treeViewer", "fTreeViewer" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            {
                Object comp = Global.getField(root, field);
                if (comp == null)
                    continue;
                Object lp = Global.invoke(comp, "getLabelProvider"); //$NON-NLS-1$
                if (lp instanceof StyledCellLabelProvider)
                    return (IBaseLabelProvider) lp;
            }
        }
        return viewerLp;
    }

    private static void restoreCheckStateProvider(TreeViewer viewer, Object dialog)
    {
        if (viewer == null || dialog == null)
            return;
        for (String field : new String[] { "treeComponent", "treeViewer" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Object comp = Global.getField(dialog, field);
            if (comp == null)
                continue;
            Object csp = Global.invoke(comp, "getCheckStateProvider"); //$NON-NLS-1$
            if (csp instanceof ICheckStateProvider)
            {
                ICheckStateProvider checkState = (ICheckStateProvider) csp;
                if (viewer instanceof CheckboxTreeViewer)
                    ((CheckboxTreeViewer) viewer).setCheckStateProvider(checkState);
                else
                    Global.invoke(viewer, "setCheckStateProvider", checkState); //$NON-NLS-1$
                return;
            }
        }
    }

    private static boolean isAefRenderedTree(TreeViewer viewer, String dialogName, IBaseLabelProvider rawLp)
    {
        if (dialogName != null && (dialogName.contains("LwtDialog") || dialogName.contains("aef2"))) //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        if (rawLp != null && LabelProvider.class.getName().equals(rawLp.getClass().getName()))
            return treeUsesAefViewModels(viewer);
        return false;
    }

    private static boolean treeUsesAefViewModels(TreeViewer viewer)
    {
        Object cp = viewer.getContentProvider();
        if (!(cp instanceof org.eclipse.jface.viewers.ITreeContentProvider))
            return false;
        org.eclipse.jface.viewers.ITreeContentProvider tcp =
                (org.eclipse.jface.viewers.ITreeContentProvider) cp;
        Object[] roots = tcp.getElements(viewer.getInput());
        if (roots == null || roots.length == 0)
            return false;
        return AefTreeItemHighlight.isAefTreeItem(roots[0]);
    }

    private static boolean tryActivateEventFromFilter(TreeViewer viewer, Object dialog)
    {
        return BslOutlineEventsSupport.tryActivateSelectedEvent(viewer, dialog);
    }

    private static SmartLabelHighlight installHighlightProvider(TreeViewer viewer, IBaseLabelProvider rawLp,
            ILabelProvider baseLp, IStyledLabelProvider innerStyledLp, String initialPattern, String dialogName,
            Object dialog, SmartOutlineFilter smartFilter, IBaseLabelProvider bslLabelSourceForFlat,
            BslOutlineEventsSupport.SubscriptionFlatLabels subscriptionFlatLabels)
    {
        boolean bslQuickOutline = dialogName != null && dialogName.contains("BslQuickOutlinePopup"); //$NON-NLS-1$
        if (bslQuickOutline && innerStyledLp != null && rawLp instanceof DelegatingStyledCellLabelProvider)
        {
            IStyledLabelProvider styledForTree = new BslFlatSubscriptionStyledLabelWrapper(innerStyledLp,
                    smartFilter, bslLabelSourceForFlat, subscriptionFlatLabels);
            SmartOutlineLabelProvider smartLabelProvider = new SmartOutlineLabelProvider(styledForTree, baseLp);
            smartLabelProvider.setTextOverride(BslOutlineEventsSupport.outlineTextOverrides(dialog));
            smartLabelProvider.setHighlightPattern(initialPattern);
            injectStyledStringProvider((DelegatingStyledCellLabelProvider) rawLp, smartLabelProvider);
            SmartMatchHighlight.enableColorsOnSelection((DelegatingStyledCellLabelProvider) rawLp);
            return smartLabelProvider;
        }
        if (bslQuickOutline && dialog != null)
        {
            StyledCellLabelProvider rebuilt =
                    BslOutlineEventsSupport.rebuildBslQuickOutlineLabelProvider(dialog);
            StyledCellLabelProvider styledBase = rebuilt;
            if (styledBase == null && rawLp instanceof StyledCellLabelProvider)
                styledBase = (StyledCellLabelProvider) rawLp;
            if (styledBase != null)
            {
                SmartStyledCellLabelWrapper wrapper = new SmartStyledCellLabelWrapper(styledBase);
                wrapper.setTextOverride(BslOutlineEventsSupport.outlineTextOverrides(dialog));
                wrapper.setHighlightPattern(initialPattern);
                if (smartFilter != null && bslLabelSourceForFlat != null)
                    wrapper.setBslFlatSubscriptionLabels(smartFilter, bslLabelSourceForFlat, subscriptionFlatLabels);
                viewer.setLabelProvider(wrapper);
                return wrapper;
            }
        }

        if (isAefRenderedTree(viewer, dialogName, rawLp))
            return new AefTreeItemHighlight(initialPattern);

        if (rawLp instanceof StyledCellLabelProvider && !(rawLp instanceof SmartStyledCellLabelWrapper))
        {
            SmartStyledCellLabelWrapper wrapper = new SmartStyledCellLabelWrapper((StyledCellLabelProvider) rawLp);
            wrapper.setHighlightPattern(initialPattern);
            viewer.setLabelProvider(wrapper);
            return wrapper;
        }

        SmartOutlineLabelProvider smartLabelProvider = innerStyledLp != null
                ? new SmartOutlineLabelProvider(innerStyledLp, null)
                : new SmartOutlineLabelProvider(null, baseLp);
        if (bslQuickOutline)
            smartLabelProvider.setTextOverride(BslOutlineEventsSupport.outlineTextOverrides(dialog));
        smartLabelProvider.setHighlightPattern(initialPattern);

        if (innerStyledLp != null && rawLp instanceof DelegatingStyledCellLabelProvider)
        {
            injectStyledStringProvider((DelegatingStyledCellLabelProvider) rawLp, smartLabelProvider);
            SmartMatchHighlight.enableColorsOnSelection((DelegatingStyledCellLabelProvider) rawLp);
        }
        else
            viewer.setLabelProvider(new SelectionAwareStyledCellLabelProvider(smartLabelProvider));
        return smartLabelProvider;
    }

    private static boolean isTypeTreeDialog(String shellTitle, String dialogName)
    {
        if (shellTitle != null && shellTitle.contains(SELECT_TYPE_DIALOG_TITLE))
            return true;
        return dialogName.contains("SelectTypeDialog") || dialogName.contains("TypeDescriptionDialog") //$NON-NLS-1$ //$NON-NLS-2$
                || dialogName.contains("LwtDialog"); //$NON-NLS-1$
    }

    /**
     * Устанавливает флажок «Только помеченные» в указанном композите
     * (горизонтальная строка рядом с полем фильтра).
     * Фильтр работает через {@link SmartOutlineFilter#setMarkedOnly(boolean)}.
     */
    private static void installOnlyMarkedCheckbox(Shell patchedShell, TreeViewer viewer,
            SmartOutlineFilter smartFilter, SmartLabelHighlight highlightControl,
            boolean aefTree, Composite buttonParent)
    {
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return;
        if (buttonParent == null || buttonParent.isDisposed())
            return;

        Button onlyMarkedBtn = new Button(buttonParent, SWT.CHECK);
        onlyMarkedBtn.setText("Только помеченные"); //$NON-NLS-1$
        onlyMarkedBtn.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));

        patchedShell.setData(TYPE_MARKED_CHECKBOX_KEY, onlyMarkedBtn);

        // Применение состояния флажка к дереву: общее для ручного переключения и для
        // принудительного снятия, когда пометок не осталось.
        Runnable applyMarkedOnly = () -> {
            smartFilter.setMarkedOnly(onlyMarkedBtn.getSelection());

            Control control = viewer.getControl();
            if (control != null && !control.isDisposed()) {
                tree.setRedraw(false);
                try {
                    viewer.refresh(true);
                    smartFilter.applyTreeExpansion(viewer);
                    if (highlightControl instanceof AefTreeItemHighlight)
                        ((AefTreeItemHighlight) highlightControl).apply(viewer, patchedShell);
                    keepOrSelectFirstVisibleItem(viewer, smartFilter);
                } finally {
                    if (!tree.isDisposed())
                        tree.setRedraw(true);
                }
                keepSelectionVisible(viewer);
            }
        };

        Object multiItems = resolveMultiItems(patchedShell);
        updateOnlyMarkedButtonText(onlyMarkedBtn, multiItems, buttonParent, viewer, applyMarkedOnly);
        if (multiItems != null)
        {
            Global.addGenericListener(multiItems, "addListListener", //$NON-NLS-1$
                "com._1c.g5.aef2.models.list.IListListener", //$NON-NLS-1$
                () -> onlyMarkedBtn.getDisplay().asyncExec(
                    () -> updateOnlyMarkedButtonText(onlyMarkedBtn, multiItems, buttonParent, viewer,
                        applyMarkedOnly)));
            installSingleTypeDoubleClick(patchedShell, viewer);
            installTypeTreeContextMenu(patchedShell, viewer);
        }
        else
            installObjectPickerExtras(patchedShell, viewer, onlyMarkedBtn, buttonParent, applyMarkedOnly);

        // Состояние флажка не запоминается между открытиями: при открытии он включён, только если
        // помеченных несколько — их и показываем. При одной пометке (частый случай простого типа)
        // и тем более при пустом списке отбор скрыл бы всё остальное без пользы.
        boolean initial = markedCount(onlyMarkedBtn) > 1;
        onlyMarkedBtn.setSelection(initial);
        smartFilter.setMarkedOnly(initial);
        // Фильтр применяется при открытии диалога (setComparator → refresh) уже после того,
        // как строка выбрана — без этого выбранная строка уезжает за пределы видимой области.
        keepSelectionVisible(viewer);

        final boolean[] userTouched = { false };
        onlyMarkedBtn.addListener(SWT.Selection, e -> {
            userTouched[0] = true;
            applyMarkedOnly.run();
        });

        // Дерево пикера объектов заполняется отложенно, и на этом шаге пометок ещё может не быть
        // видно. Пересчитываем после отрисовки, пока пользователь сам не тронул флажок.
        onlyMarkedBtn.getDisplay().asyncExec(() -> {
            if (onlyMarkedBtn.isDisposed() || userTouched[0])
                return;
            boolean several = markedCount(onlyMarkedBtn) > 1;
            if (several == onlyMarkedBtn.getSelection())
                return;
            onlyMarkedBtn.setSelection(several);
            applyMarkedOnly.run();
        });

        buttonParent.layout(true, true);
    }

    /**
     * Кнопка «Имена типов» слева от «ОК» диалога «Редактирование типа данных» (#1009): имена всех
     * помеченных типов через запятую — в буфер обмена, с тостом.
     *
     * @param fallbackParent куда положить кнопку, если «ОК» не найдена (строка фильтра)
     */
    private static void installTypeNamesButton(Shell shell, Composite fallbackParent)
    {
        Button ok = shell.getDefaultButton();
        if (ok == null || ok.isDisposed())
            ok = findButtonRecursive(shell, "OK"); //$NON-NLS-1$
        Composite buttonParent = ok != null && !ok.isDisposed() ? ok.getParent() : fallbackParent;
        if (buttonParent == null || buttonParent.isDisposed())
            return;
        if (buttonParent.getLayout() instanceof GridLayout grid)
            grid.numColumns++;
        Button button = new Button(buttonParent, SWT.PUSH);
        button.setText("Имена типов"); //$NON-NLS-1$
        GridData gd = new GridData(ok != null ? SWT.FILL : SWT.BEGINNING, SWT.CENTER, false, false);
        if (ok != null && ok.getLayoutData() instanceof GridData okGd)
            gd.widthHint = Math.max(okGd.widthHint, button.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x);
        button.setLayoutData(gd);
        if (ok != null)
            button.moveAbove(ok);
        button.setToolTipText(TooltipText.wrap(button,
            "Скопировать в буфер обмена имена помеченных типов через запятую" + Global.pluginSignForTooltip())); //$NON-NLS-1$
        button.addListener(SWT.Selection, e ->
        {
            Object multiItems = resolveMultiItems(shell);
            java.util.List<String> names = new java.util.ArrayList<>();
            if (multiItems instanceof java.util.List<?> list)
            {
                // Порядок как в диалоге и ячейках: приоритет категории, затем имя (#768).
                java.util.List<Object> sorted = new java.util.ArrayList<>(list);
                java.util.Map<Object, TypeDescriptionPresentationHook.TypeOrder> orders = new java.util.IdentityHashMap<>();
                boolean sortable = true;
                for (Object item : sorted)
                {
                    TypeDescriptionPresentationHook.TypeOrder order = item instanceof com._1c.g5.v8.dt.mcore.TypeItem ti
                        ? TypeDescriptionPresentationHook.assistOrder(ti) : null;
                    if (order == null)
                    {
                        sortable = false;
                        break;
                    }
                    orders.put(item, order);
                }
                if (sortable)
                    sorted.sort((a, b) -> orders.get(a).compareTo(orders.get(b)));
                for (Object item : sorted)
                {
                    if (item == null)
                        continue;
                    // Русское имя («СправочникСсылка.Справочник1»); getName() отдаёт английское.
                    Object name = Global.invoke(item, "getNameRu"); //$NON-NLS-1$
                    if (!(name instanceof String s) || s.isBlank())
                        name = Global.invoke(item, "getName"); //$NON-NLS-1$
                    if (name instanceof String s2 && !s2.isBlank())
                        names.add(s2.strip());
                }
            }
            if (names.isEmpty())
            {
                ToastNotification.show("Имена типов", "Нет помеченных типов", 3000); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            String text = String.join(", ", names); //$NON-NLS-1$
            Clipboard clipboard = new Clipboard(shell.getDisplay());
            try
            {
                clipboard.setContents(new Object[] { text }, new Transfer[] { TextTransfer.getInstance() });
            }
            finally
            {
                clipboard.dispose();
            }
            ToastNotification.show("Скопировано", text, 4000); //$NON-NLS-1$
        });
        int need = buttonParent.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x - availableRowWidth(buttonParent);
        if (need > 0 && buttonParent.getSize().x > 0)
        {
            Point size = shell.getSize();
            shell.setSize(size.x + need, size.y);
        }
        shell.layout(true, true);
    }

    /**
     * Кнопка «Лучший тип» слева от «ОК» диалога «Редактирование типа данных» —
     * только если есть кому подбирать ({@link TypeByNameAdvisor#availableSource}: объект
     * метаданных с именем реквизита, правила имён, иначе 1С:Напарник в сети). Подбирает тип по имени владельца свойства
     * ({@code ITypeDescriptionModel.getParent()}, обычно реквизит) тем же способом, что и
     * автоподбор типа в «Новый реквизит», и помечает его в дереве: без составного типа —
     * заменяет пометку, с составным — добавляет к помеченным.
     *
     * @param fallbackParent куда положить кнопку, если «ОК» не найдена (строка фильтра)
     */
    private static void installIrBestTypeButton(Shell shell, TreeViewer viewer, Composite fallbackParent)
    {
        Object model = resolveTypeDescriptionModel(shell);
        if (model == null)
            return;
        IDtProject dtProject = resolveIrDtProject(model);
        String ownerName = typeOwnerName(model);
        String source = TypeByNameAdvisor.availableSource(dtProject, model, ownerName);
        // Вычисленный (эффективный) тип владельца и есть лучший: подбирать по имени не нужно.
        // Тип параметра команды: лучший — ссылка на объект, которому команда принадлежит.
        String commandOwnerType = TypeByNameAdvisor.commandOwnerRefTypeName(model);
        java.util.List<String> effectiveTypes = commandOwnerType != null ? java.util.List.of(commandOwnerType)
            : ownerEffectiveTypes(model);
        if (source == null && effectiveTypes.isEmpty())
            return;

        Button ok = shell.getDefaultButton();
        if (ok == null || ok.isDisposed())
            ok = findButtonRecursive(shell, "OK"); //$NON-NLS-1$
        Composite buttonParent = ok != null && !ok.isDisposed() ? ok.getParent() : fallbackParent;
        if (buttonParent == null || buttonParent.isDisposed())
            return;

        // Штатная панель кнопок: +1 колонка, ширина новой кнопки — как у «ОК» (сама панель не
        // растягивается, см. makeColumnsEqualWidth).
        if (buttonParent.getLayout() instanceof GridLayout grid)
            grid.numColumns++;
        Button button = new Button(buttonParent, SWT.PUSH);
        button.setText("Лучший тип"); //$NON-NLS-1$
        GridData gd = new GridData(ok != null ? SWT.FILL : SWT.BEGINNING, SWT.CENTER, false, false);
        if (ok != null && ok.getLayoutData() instanceof GridData okGd)
            gd.widthHint = Math.max(okGd.widthHint, button.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x);
        button.setLayoutData(gd);
        if (ok != null)
            button.moveAbove(ok);
        boolean hasName = ownerName != null || !effectiveTypes.isEmpty();
        button.setEnabled(hasName);
        button.setToolTipText(TooltipText.wrap(button,
            (!hasName ? "Недоступно: не удалось определить имя владельца типа" //$NON-NLS-1$
                : commandOwnerType != null ? "Пометить тип ссылки объекта, которому принадлежит команда" //$NON-NLS-1$
                : !effectiveTypes.isEmpty() ? "Пометить вычисленный тип" //$NON-NLS-1$
                : TypeByNameAdvisor.SOURCE_EXACT_NAME.equals(source)
                    ? "Пометить тип объекта метаданных, имя которого совпадает с именем реквизита" //$NON-NLS-1$
                    : "Пометить тип, подобранный по имени реквизита") //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        // Помечается только по кнопке (mark); при открытии строка лучшего типа лишь становится текущей.
        java.util.function.Consumer<Boolean> suggest = mark ->
        {
            if (!effectiveTypes.isEmpty())
            {
                // Вычисленные типы — готовый лучший ответ, без ИР и Напарника.
                Object first = null;
                for (String typeName : effectiveTypes)
                {
                    Object matched = mark ? applyIrBestType(model, typeName)
                        : TypeByNameAdvisor.findTypeItem(model, typeName);
                    if (first == null)
                        first = matched;
                }
                if (first == null)
                    return;
                if (mark)
                    refreshTypeDialogTree(shell);
                Object revealed = first;
                shell.getDisplay().asyncExec(() -> revealBestType(shell, viewer, model, revealed));
                return;
            }
            TypeByNameAdvisor.suggest(dtProject, model, ownerName, () -> !shell.isDisposed(), result ->
            {
                Object matched = mark ? applyIrBestType(model, result) : TypeByNameAdvisor.findTypeItem(model, result);
                if (matched == null)
                    return;
                if (mark)
                    refreshTypeDialogTree(shell);
                shell.getDisplay().asyncExec(() -> revealBestType(shell, viewer, model, matched));
            });
        };
        button.addListener(SWT.Selection, e -> suggest.accept(Boolean.TRUE));
        // Тип ещё не выбран — сразу при открытии делаем лучший тип текущей строкой, не дожидаясь кнопки.
        if (hasName)
            shell.getDisplay().asyncExec(() ->
            {
                Object multiItems = Global.invoke(model, "getMultiItems"); //$NON-NLS-1$
                if (!shell.isDisposed() && multiItems != null && multiItemsSize(multiItems) == 0)
                    suggest.accept(Boolean.FALSE);
            });

        // Панель кнопок стала шире — дорастить окно, только если она больше не помещается в
        // строку родителя. Сравнивать с шириной самой панели нельзя: штатная панель JFace прижата
        // вправо и шириной равна своим кнопкам, поэтому любая новая кнопка «не помещалась» бы и
        // окно расширялось при каждом открытии, хотя свободного места в строке хватало.
        int need = buttonParent.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x
            - availableRowWidth(buttonParent);
        if (need > 0 && buttonParent.getSize().x > 0)
        {
            Point size = shell.getSize();
            shell.setSize(size.x + need, size.y);
        }
        shell.layout(true, true);
    }

    /**
     * Ширина, которую родитель может отдать контролу в строке: клиентская область родителя за
     * вычетом полей его {@link GridLayout}.
     */
    private static int availableRowWidth(Control control)
    {
        Composite parent = control.getParent();
        if (parent == null || parent.isDisposed())
            return control.getSize().x;
        int width = parent.getClientArea().width;
        if (parent.getLayout() instanceof GridLayout grid)
            width -= 2 * grid.marginWidth + grid.marginLeft + grid.marginRight;
        return width;
    }

    /** Проект с ИР — по проекту самой модели типа, иначе активный. */
    private static IDtProject resolveIrDtProject(Object model)
    {
        Object v8project = Global.invoke(model, "getV8project"); //$NON-NLS-1$
        Object wsProject = v8project != null ? Global.invoke(v8project, "getProject") : null; //$NON-NLS-1$
        IProject project = wsProject instanceof IProject p ? p
            : Global.getActiveProject((org.eclipse.ui.IWorkbenchPage) null, false);
        return project != null ? Global.getDtProjectFromWorkspaceProject(project) : null;
    }

    /** Вычисленные типы владельца типа (поле схемы компоновки), см. {@link DcsComputedValueTypes#effectiveTypes}. */
    private static java.util.List<String> ownerEffectiveTypes(Object model)
    {
        for (String getter : new String[] { "getParent", "getParentContext" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Object owner = Global.invoke(model, getter);
            Object realOwner = SelectTypeDialogHook.holderOwner(owner);
            java.util.List<String> types = DcsComputedValueTypes.effectiveTypes(realOwner != null ? realOwner : owner);
            if (!types.isEmpty())
                return types;
        }
        return java.util.List.of();
    }

    /** Имя объекта-владельца свойства типа ({@code getParent()}, затем {@code getParentContext()}). */
    private static String typeOwnerName(Object model)
    {
        for (String getter : new String[] { "getParent", "getParentContext" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Object owner = Global.invoke(model, getter);
            // Общий диалог редактора компоновки держит значение в служебном объекте — настоящий
            // владелец (поле, параметр, ресурс...) запомнен в SelectTypeDialogHook.
            Object realOwner = SelectTypeDialogHook.holderOwner(owner);
            if (realOwner != null)
                owner = realOwner;
            if (owner == null)
                continue;
            // У объектов компоновки имени может не быть: у поля набора — «Поле» и «Путь», у вычисляемого поля и ресурса — «Путь».
            for (String nameGetter : new String[] { "getName", "getField", "getDataPath" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            {
                if (Global.invoke(owner, nameGetter) instanceof String s && !s.isBlank())
                    return s;
            }
            Global.tempLog("best-type-owner", getter + ": имени нет, класс=" + owner.getClass().getName()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        return null;
    }

    /**
     * Перерисовка дерева типов после пометки из кода: диалог на изменение {@code multiItems}
     * дерево не обновляет (его {@code IListListener} обновляет только статус и квалификаторы),
     * пометки пересчитываются только по {@code TreeRefreshEvent} — так же, как делает сам диалог
     * при переключении «Составной тип» ({@code TypeDescriptionDialogComponent$1.valueChanged}).
     */
    private static void refreshTypeDialogTree(Shell shell)
    {
        try
        {
            Object component = resolveTypeDescriptionComponent(shell);
            Object treeComponent = component != null ? Global.getField(component, "treeComponent") : null; //$NON-NLS-1$
            if (treeComponent == null)
                return;
            ClassLoader loader = component.getClass().getClassLoader();
            Class<?> itemClass = Class.forName("com._1c.g5.aef2.standard.viewModels.TreeItemViewModel", false, loader); //$NON-NLS-1$
            Class<?> eventClass = Class.forName("com._1c.g5.v8.dt.ui.aef.events.TreeRefreshEvent", true, loader); //$NON-NLS-1$
            Object emptyItems = java.lang.reflect.Array.newInstance(itemClass, 0);
            Object event = eventClass.getConstructor(emptyItems.getClass()).newInstance(emptyItems);
            Global.invokeVoid(treeComponent, "queueEvent", event); //$NON-NLS-1$
        }
        catch (Exception e)
        {
            Global.logError(LOG_TAG_IR_BEST_TYPE, "refreshTypeDialogTree", e); //$NON-NLS-1$
        }
    }

    /**
     * Сворачивает всё дерево типов, раскрывает только путь к {@code typeItem} и делает его строку
     * текущей. Строки дерева — {@code TreeItemViewModel}; {@code TypeItem} переводится в строку
     * штатным маппером компонента дерева ({@code mapModelToView}, как в
     * {@code InternalTypeDescriptionDialogTreeComponent.createViewModels}).
     */
    private static void revealBestType(Shell shell, TreeViewer viewer, Object model, Object typeItem)
    {
        try
        {
            if (shell.isDisposed() || viewer == null || viewer.getTree() == null || viewer.getTree().isDisposed())
                return;
            Object component = resolveTypeDescriptionComponent(shell);
            Object treeComponent = component != null ? Global.getField(component, "treeComponent") : null; //$NON-NLS-1$
            Object mapper = treeComponent != null ? Global.invoke(treeComponent, "getMapper") : null; //$NON-NLS-1$
            Object row = mapper != null ? Global.invoke(mapper, "mapModelToView", typeItem) : null; //$NON-NLS-1$
            if (row == null)
                return;

            Object selectedItem = Global.invoke(model, "getSelectedItem"); //$NON-NLS-1$
            if (selectedItem != null)
                Global.invokeVoid(selectedItem, "set", typeItem); //$NON-NLS-1$

            Tree tree = viewer.getTree();
            tree.setRedraw(false);
            try
            {
                viewer.collapseAll();
                Set<Object> toExpand = new LinkedHashSet<>();
                addAncestorChain(viewer, row, toExpand);
                if (!toExpand.isEmpty())
                    viewer.setExpandedElements(toExpand.toArray());
                viewer.setSelection(new StructuredSelection(row), true);
            }
            finally
            {
                if (!tree.isDisposed())
                    tree.setRedraw(true);
            }
            tree.setFocus();
            keepSelectionVisible(viewer);
        }
        catch (Exception e)
        {
            Global.logError(LOG_TAG_IR_BEST_TYPE, "revealBestType", e); //$NON-NLS-1$
        }
    }

    /** @return помеченный {@code TypeItem} (в т. ч. уже помеченный ранее) или {@code null}. */
    private static Object applyIrBestType(Object model, String irResult)
    {
        try
        {
            Object matched = TypeByNameAdvisor.findTypeItem(model, irResult);
            Object multiItems = Global.invoke(model, "getMultiItems"); //$NON-NLS-1$
            if (matched == null || !(multiItems instanceof java.util.List<?>))
            {
                Global.log(LOG_TAG_IR_BEST_TYPE, "подобранный тип не сопоставлен: «" + irResult + "»"); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            Object composite = Global.invoke(model, "getCompositeType"); //$NON-NLS-1$
            Object compositeValue = composite != null ? Global.invoke(composite, "get") : null; //$NON-NLS-1$
            @SuppressWarnings("unchecked")
            java.util.List<Object> list = (java.util.List<Object>) multiItems;
            if (Boolean.TRUE.equals(compositeValue))
            {
                // Пометка в дереве сравнивается по имени типа, не по экземпляру TypeItem.
                Object matchedName = Global.invoke(matched, "getName"); //$NON-NLS-1$
                for (Object item : list)
                {
                    if (item != null && java.util.Objects.equals(matchedName, Global.invoke(item, "getName"))) //$NON-NLS-1$
                        return matched;
                }
                list.add(matched);
            }
            else
                Global.invokeVoid(list, "fill", java.util.List.of(matched)); //$NON-NLS-1$
            Global.log(LOG_TAG_IR_BEST_TYPE, "тип подобран через ИР: " + irResult); //$NON-NLS-1$
            return matched;
        }
        catch (Exception e)
        {
            Global.logError(LOG_TAG_IR_BEST_TYPE, "applyIrBestType", e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Держит выбранную строку в видимой области после перефильтрации: сам по себе
     * {@code refresh()} сохраняет выбор, но прокрутку не восстанавливает, и строка уезжает.
     * {@code asyncExec} — чтобы прокрутка отработала после отложенного рендера дерева.
     */
    private static void keepSelectionVisible(TreeViewer viewer)
    {
        if (viewer == null)
            return;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return;
        tree.getDisplay().asyncExec(() -> {
            if (tree.isDisposed() || tree.getSelectionCount() == 0)
                return;
            tree.showSelection();
        });
    }

    /**
     * Достаёт {@code ITypeDescriptionDialogModel} диалога «Редактирование типа данных». По
     * декомпиляции {@code TypeDescriptionDialogComponent} (см. {@code .tmp/bsl-factory/.../type/
     * TypeDescriptionDialogComponent.class}) сам компонент диалога лежит в
     * {@code dialog.val$dialogViewModel.eventChannel} (то же поле уже видно в раннем логе
     * {@code selectType-marked.log}: {@code val$dialogViewModel : IDialogViewModel =
     * DialogViewModelImpl=...(eventChannel: TypeDescriptionDialogComponent@...)}).
     */
    private static Object resolveTypeDescriptionModel(Shell shell)
    {
        Object eventChannel = resolveTypeDescriptionComponent(shell);
        return eventChannel != null ? Global.invoke(eventChannel, "getModel") : null; //$NON-NLS-1$
    }

    /** {@code TypeDescriptionDialogComponent} — компонент диалога «Редактирование типа данных». */
    private static Object resolveTypeDescriptionComponent(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return null;
        Object dialog = findDialog(shell);
        if (dialog == null)
            return null;
        Object dialogViewModel = Global.getField(dialog, "val$dialogViewModel"); //$NON-NLS-1$
        return dialogViewModel != null ? Global.getField(dialogViewModel, "eventChannel") : null; //$NON-NLS-1$
    }

    /**
     * Список помеченных типов ({@code ITypeDescriptionDialogModel.getMultiItems()}, реализует
     * {@code java.util.List}) — источник числа в тексте флажка «Только помеченные (N)».
     */
    private static Object resolveMultiItems(Shell shell)
    {
        Object model = resolveTypeDescriptionModel(shell);
        return model != null ? Global.invoke(model, "getMultiItems") : null; //$NON-NLS-1$
    }

    /** Последнее посчитанное число пометок для флажка «Только помеченные (N)». */
    private static int markedCount(Button button)
    {
        Object count = button != null && !button.isDisposed() ? button.getData(MARKED_COUNT_KEY) : null;
        return count instanceof Integer ? ((Integer)count).intValue() : 0;
    }

    private static int multiItemsSize(Object multiItems)
    {
        Object size = multiItems != null ? Global.invoke(multiItems, "size") : null; //$NON-NLS-1$
        return size instanceof Integer ? (Integer) size : 0;
    }

    /**
     * Обновляет подпись флажка «Только помеченные (N)» и его доступность: при пустом наборе
     * пометок фильтровать нечем — флажок недоступен (причина — в подсказке), а уже включённый
     * снимается вместе с фильтром, иначе дерево осталось бы пустым без объяснения.
     *
     * @param applyMarkedOnly применение состояния флажка к дереву; может быть {@code null},
     *            если перерисовка на этом шаге не нужна.
     */
    private static void updateOnlyMarkedButtonText(Button button, Object multiItems, Composite buttonParent,
            TreeViewer viewer, Runnable applyMarkedOnly)
    {
        if (button == null || button.isDisposed())
            return;
        int count = multiItems != null ? multiItemsSize(multiItems) : countCheckedInTree(viewer);
        button.setText("Только помеченные (" + count + ")"); //$NON-NLS-1$ //$NON-NLS-2$
        button.setData(MARKED_COUNT_KEY, Integer.valueOf(count));

        boolean hasMarked = count > 0;
        button.setEnabled(hasMarked);
        button.setToolTipText(TooltipText.wrap(button,
            (hasMarked ? "Показать только элементы с установленным флажком" //$NON-NLS-1$
                : "Недоступно: ни один элемент не помечен") //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        if (!hasMarked && button.getSelection())
        {
            button.setSelection(false);
            if (applyMarkedOnly != null)
                applyMarkedOnly.run();
        }

        if (buttonParent != null && !buttonParent.isDisposed())
            buttonParent.layout(true, true);
    }

    /**
     * Диалог «Выбор объектов» (AEF Lwt): число пометок в подписи флажка и двойной
     * клик при пустом наборе пометок — пометить текущую строку и закрыть по OK.
     */
    private static void installObjectPickerExtras(Shell shell, TreeViewer viewer, Button onlyMarkedBtn,
            Composite buttonParent, Runnable applyMarkedOnly)
    {
        Tree tree = viewer != null ? viewer.getTree() : null;
        if (shell == null || shell.isDisposed() || tree == null || tree.isDisposed())
            return;
        if (Boolean.TRUE.equals(tree.getData(OBJECT_PICKER_HOOK_KEY)))
            return;
        tree.setData(OBJECT_PICKER_HOOK_KEY, Boolean.TRUE);

        Runnable refreshCount = () ->
        {
            if (onlyMarkedBtn == null || onlyMarkedBtn.isDisposed())
                return;
            updateOnlyMarkedButtonText(onlyMarkedBtn, null, buttonParent, viewer, applyMarkedOnly);
        };
        Listener recount = event ->
        {
            Display display = tree.getDisplay();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(refreshCount);
        };
        tree.addListener(SWT.MouseUp, recount);
        tree.addListener(SWT.KeyUp, recount);
        refreshCount.run();
        // Дерево пикера заполняется отложенно: на момент установки флажка строк ещё может не быть,
        // и первый подсчёт даёт 0. Повторяем после отрисовки, иначе подпись и доступность флажка
        // остались бы «нет помеченных» до первого клика по дереву.
        tree.getDisplay().asyncExec(refreshCount);

        tree.addListener(SWT.MouseDoubleClick, event ->
        {
            if (countCheckedInTree(viewer) > 0)
                return;
            markCurrentRowAndOk(shell, viewer);
        });
    }

    /**
     * «Редактирование типа данных» при выключенном флажке «Составной тип»: двойной клик по строке
     * ставит на ней пометку (заменяя прежнюю) и закрывает окно по OK. Флажок читается в момент
     * клика — пользователь может переключать его при открытом окне. В режиме просмотра
     * двойной клик открывает объект метаданных выбранного типа, оставляя окно открытым.
     */
    private static void installSingleTypeDoubleClick(Shell shell, TreeViewer viewer)
    {
        Tree tree = viewer != null ? viewer.getTree() : null;
        if (shell == null || shell.isDisposed() || tree == null || tree.isDisposed())
            return;
        installSingleTypeTitleHint(shell);
        tree.addListener(SWT.Traverse, event ->
        {
            if (event.detail != SWT.TRAVERSE_RETURN)
                return;
            event.doit = false;
            event.detail = SWT.TRAVERSE_NONE;
            performTreeDoubleClick(viewer);
        });
        tree.addListener(SWT.MouseDoubleClick, event ->
        {
            Object model = resolveTypeDescriptionModel(shell);
            if (model != null && Boolean.FALSE.equals(Global.invoke(model, "isEditable"))) //$NON-NLS-1$
            {
                MdObject producer = selectedTypeProducer(shell, tree);
                if (producer != null)
                    new OpenHelper().openEditor(producer);
                return;
            }
            Object composite = model != null ? Global.invoke(model, "getCompositeType") : null; //$NON-NLS-1$
            Object value = composite != null ? Global.invoke(composite, "get") : null; //$NON-NLS-1$
            if (!Boolean.FALSE.equals(value) || tree.getSelectionCount() == 0)
                return;
            Object element = tree.getSelection()[0].getData();
            if (element == null || !isCheckablePickerElement(element))
                return;
            if (SmartOutlineFilter.isElementChecked(element))
            {
                pressDialogOk(shell);
                return;
            }
            markCurrentRowAndOk(shell, viewer);
        });
    }

    /**
     * «Открыть объект» и «Показать в навигаторе» в контекстном меню дерева типов окна
     * «Редактирование типа данных» (issue #624). Объект — производитель типа выбранной строки
     * (для одиночного типа — {@code MdTypeUtil.getTypeProducer}, для набора — объект-владелец);
     * у строк-групп и типов платформы его нет — пункты
     * недоступны. Строка дерева ({@code TreeItemViewModel}) переводится в {@code TypeItem}
     * штатным маппером компонента дерева, как в {@link #revealBestType}.
     */
    private static void installTypeTreeContextMenu(Shell shell, TreeViewer viewer)
    {
        Tree tree = viewer != null ? viewer.getTree() : null;
        if (shell == null || shell.isDisposed() || tree == null || tree.isDisposed())
            return;
        if (Boolean.TRUE.equals(tree.getData(TYPE_TREE_MENU_KEY)))
            return;
        tree.setData(TYPE_TREE_MENU_KEY, Boolean.TRUE);

        Menu menu = tree.getMenu();
        if (menu == null || menu.isDisposed())
        {
            menu = new Menu(tree);
            tree.setMenu(menu);
        }
        else if (menu.getItemCount() > 0)
            new MenuItem(menu, SWT.SEPARATOR);

        MenuItem open = new MenuItem(menu, SWT.PUSH);
        open.setText("Открыть объект"); //$NON-NLS-1$
        ComfortSubmenuHelper.setMenuItemTooltip(open, "Открыть редактор объекта выбранного типа, не закрывая окно"); //$NON-NLS-1$
        MenuItem reveal = new MenuItem(menu, SWT.PUSH);
        reveal.setText("Показать в навигаторе"); //$NON-NLS-1$
        ComfortSubmenuHelper.setMenuItemTooltip(reveal, "Показать объект выбранного типа в навигаторе, не закрывая окно"); //$NON-NLS-1$

        menu.addListener(SWT.Show, e ->
        {
            boolean has = selectedTypeProducer(shell, tree) != null;
            open.setEnabled(has);
            reveal.setEnabled(has);
        });
        open.addListener(SWT.Selection, e ->
        {
            MdObject producer = selectedTypeProducer(shell, tree);
            if (producer != null)
                new OpenHelper().openEditor(producer);
        });
        reveal.addListener(SWT.Selection, e ->
            NavigatorReveal.revealAndActivateIfHidden(selectedTypeProducer(shell, tree)));
    }

    /** Объект метаданных, произведший тип выбранной строки дерева; {@code null} — такого нет. */
    private static MdObject selectedTypeProducer(Shell shell, Tree tree)
    {
        try
        {
            if (tree.isDisposed() || tree.getSelectionCount() == 0)
                return null;
            Object row = tree.getSelection()[0].getData();
            Object component = resolveTypeDescriptionComponent(shell);
            Object treeComponent = component != null ? Global.getField(component, "treeComponent") : null; //$NON-NLS-1$
            Object mapper = treeComponent != null ? Global.invoke(treeComponent, "getMapper") : null; //$NON-NLS-1$
            Object model = row != null && mapper != null ? Global.invoke(mapper, "mapViewToModel", row) : null; //$NON-NLS-1$
            MdObject producer = null;
            if (model instanceof TypeItem typeItem)
            {
                producer = MdTypeUtil.getTypeProducer(typeItem);
                // MdTypeUtil.getTypeProducer принимает только обёртку MdType; у TypeSet
                // обёртка MdTypeSet. EDT ищет владельца такого набора через EcoreUtil2.
                if (producer == null && typeItem instanceof TypeSet)
                    producer = org.eclipse.xtext.EcoreUtil2.getContainerOfType(typeItem, MdObject.class);
            }
            return producer;
        }
        catch (Exception | LinkageError e)
        {
            Global.logError(LOG_TAG_IR_BEST_TYPE, "selectedTypeProducer", e); //$NON-NLS-1$
            return null;
        }
    }

    /** Подсказка в заголовке окна, пока флажок «Составной тип данных» снят. */
    private static void installSingleTypeTitleHint(Shell shell)
    {
        Object model = resolveTypeDescriptionModel(shell);
        Object composite = model != null ? Global.invoke(model, "getCompositeType") : null; //$NON-NLS-1$
        if (composite == null)
            return;
        final String hint = " (двойной клик)"; //$NON-NLS-1$
        final String baseTitle = shell.getText();
        Runnable update = () ->
        {
            if (shell.isDisposed())
                return;
            Object value = Global.invoke(composite, "get"); //$NON-NLS-1$
            shell.setText(Boolean.FALSE.equals(value) ? baseTitle + hint : baseTitle);
        };
        update.run();
        Global.addGenericListener(composite, "addValueListener", //$NON-NLS-1$
            "com._1c.g5.aef2.models.value.IValueListener", //$NON-NLS-1$
            () -> shell.getDisplay().asyncExec(update));
    }

    private static int countCheckedInTree(TreeViewer viewer)
    {
        if (viewer == null)
            return 0;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return 0;
        return countCheckedItems(tree.getItems());
    }

    private static int countCheckedItems(TreeItem[] items)
    {
        if (items == null)
            return 0;
        int count = 0;
        for (TreeItem item : items)
        {
            if (item == null || item.isDisposed())
                continue;
            if (SmartOutlineFilter.isElementChecked(item.getData()))
                count++;
            count += countCheckedItems(item.getItems());
        }
        return count;
    }

    private static void markCurrentRowAndOk(Shell shell, TreeViewer viewer)
    {
        if (shell == null || shell.isDisposed() || viewer == null)
            return;
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getSelectionCount() == 0)
            return;
        Object element = tree.getSelection()[0].getData();
        if (element == null || SmartOutlineFilter.isElementChecked(element))
            return;
        if (!isCheckablePickerElement(element))
            return;
        Object dtTreeView = findDtTreeView(tree);
        if (dtTreeView == null || !invokeIfArgMatches(dtTreeView, "handleTreeItemSelection", element)) //$NON-NLS-1$
            return;
        Display display = tree.getDisplay();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> pressDialogOk(shell));
    }

    private static boolean isCheckablePickerElement(Object element)
    {
        Object editable = Global.invoke(element, "isEditable"); //$NON-NLS-1$
        if (Boolean.FALSE.equals(editable))
            return false;
        Object state = Global.invoke(element, "getCheckState"); //$NON-NLS-1$
        if (state == null)
            return false;
        String name = state instanceof Enum ? ((Enum<?>) state).name() : String.valueOf(state);
        return !"NO_CHECK".equals(name); //$NON-NLS-1$
    }

    private static Object findDtTreeView(Tree tree)
    {
        if (tree == null || tree.isDisposed())
            return null;
        int[] types = { SWT.MouseDown, SWT.MouseDoubleClick, SWT.KeyDown };
        for (int type : types)
        {
            for (Listener listener : tree.getListeners(type))
            {
                Object inner = Global.unwrapTypedListener(listener);
                Object outer = inner != null ? Global.getField(inner, "this$0") : null; //$NON-NLS-1$
                if (outer == null)
                    continue;
                String name = outer.getClass().getName();
                if (name.contains("DtTreeView") && !name.contains("$")) //$NON-NLS-1$ //$NON-NLS-2$
                    return outer;
            }
        }
        return null;
    }

    private static boolean invokeIfArgMatches(Object target, String methodName, Object arg)
    {
        if (target == null || methodName == null || arg == null)
            return false;
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass())
        {
            for (java.lang.reflect.Method method : type.getDeclaredMethods())
            {
                if (!methodName.equals(method.getName()) || method.getParameterCount() != 1)
                    continue;
                if (!method.getParameterTypes()[0].isInstance(arg))
                    continue;
                try
                {
                    method.setAccessible(true);
                    method.invoke(target, arg);
                    return true;
                }
                catch (ReflectiveOperationException e)
                {
                    return false;
                }
            }
        }
        return false;
    }

    private static void pressDialogOk(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return;
        Button def = shell.getDefaultButton();
        if (def != null && !def.isDisposed() && def.isEnabled())
        {
            def.notifyListeners(SWT.Selection, new Event());
            return;
        }
        Button ok = findButtonRecursive(shell, "OK"); //$NON-NLS-1$
        if (ok != null && !ok.isDisposed() && ok.isEnabled())
            ok.notifyListeners(SWT.Selection, new Event());
    }

    private static Button findButtonRecursive(Composite root, String text)
    {
        if (root == null || root.isDisposed() || text == null)
            return null;
        for (Control child : root.getChildren())
        {
            if (child instanceof Button button && text.equals(button.getText()))
                return button;
            if (child instanceof Composite composite)
            {
                Button nested = findButtonRecursive(composite, text);
                if (nested != null)
                    return nested;
            }
        }
        return null;
    }

    /** Текст выбранного типа для {@link GetRef} и Ctrl+C в диалоге выбора типа. */
    public static String getRefFromTypeDialog(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return null;
        Object dialog = shell.getData();
        String dialogName = dialog != null ? dialog.getClass().getName() : ""; //$NON-NLS-1$
        if (!isTypeTreeDialog(shell.getText(), dialogName))
            return null;
        Object viewerObj = shell.getData(TYPE_COPY_VIEWER_KEY);
        if (!(viewerObj instanceof TreeViewer))
            return null;
        Object lpObj = shell.getData(TYPE_COPY_LP_KEY);
        if (!(lpObj instanceof ILabelProvider))
            return null;
        IStructuredSelection sel = ((TreeViewer) viewerObj).getStructuredSelection();
        if (sel.isEmpty())
            return null;
        String text = SmartTreeElementLabels.resolve(sel.getFirstElement(), (ILabelProvider) lpObj);
        return text != null && !text.isBlank() ? text.strip() : null;
    }

    private static void installTypeCopySupport(Shell shell, TreeViewer viewer, ILabelProvider labelProvider)
    {
        if (Boolean.TRUE.equals(shell.getData(TYPE_COPY_HOOK_KEY)))
            return;
        shell.setData(TYPE_COPY_VIEWER_KEY, viewer);
        shell.setData(TYPE_COPY_LP_KEY, labelProvider);
        IHandlerService handlerService = PlatformUI.getWorkbench().getService(IHandlerService.class);
        if (handlerService == null)
            return;
        AbstractHandler handler = new AbstractHandler()
        {
            @Override
            public Object execute(ExecutionEvent event)
            {
                copySelectedTypeToClipboard(shell);
                return null;
            }
        };
        IHandlerActivation activation = handlerService.activateHandler(
                "org.eclipse.ui.edit.copy", handler, new ActiveShellExpression(shell)); //$NON-NLS-1$
        shell.setData(TYPE_COPY_HOOK_KEY, Boolean.TRUE);
        shell.addDisposeListener(e -> handlerService.deactivateHandler(activation));
    }

    private static void copySelectedTypeToClipboard(Shell shell)
    {
        String text = getRefFromTypeDialog(shell);
        if (text == null || text.isEmpty())
            return;
        Clipboard clipboard = new Clipboard(shell.getDisplay());
        try
        {
            clipboard.setContents(
                    new Object[] { text },
                    new Transfer[] { TextTransfer.getInstance() });
        }
        finally
        {
            clipboard.dispose();
        }
        ToastNotification.show("Скопировано", text, 4000); //$NON-NLS-1$
    }

    private static ILabelProvider createLabelProviderAdapter(IBaseLabelProvider rawLp) {
        return new ILabelProvider() {
            @Override
            public String getText(Object element) {
                return SmartTreeElementLabels.resolve(element, rawLp);
            }

            @Override
            public org.eclipse.swt.graphics.Image getImage(Object element) {
                if (rawLp instanceof ILabelProvider) {
                    return ((ILabelProvider) rawLp).getImage(element);
                }
                Object img = Global.invoke(rawLp, "getImage", element);
                if (img instanceof org.eclipse.swt.graphics.Image) return (org.eclipse.swt.graphics.Image) img;
                return null;
            }

            @Override public void addListener(org.eclipse.jface.viewers.ILabelProviderListener l) { if (rawLp != null) rawLp.addListener(l); }
            @Override public void dispose() { if (rawLp != null) rawLp.dispose(); }
            @Override public boolean isLabelProperty(Object e, String p) { return rawLp != null && rawLp.isLabelProperty(e, p); }
            @Override public void removeListener(org.eclipse.jface.viewers.ILabelProviderListener l) { if (rawLp != null) rawLp.removeListener(l); }
        };
    }
    
    private static void injectStyledStringProvider(DelegatingStyledCellLabelProvider provider, IStyledLabelProvider smartProvider) {
        Class<?> cls = provider.getClass();
        while (cls != null) {
            for (java.lang.reflect.Field field : cls.getDeclaredFields()) {
                if (IStyledLabelProvider.class.isAssignableFrom(field.getType())) {
                    try {
                        field.setAccessible(true);
                        field.set(provider, smartProvider);
                        return;
                    } catch (Exception ignored) {}
                }
            }
            cls = cls.getSuperclass();
        }
    }
    
    private static Control findFilterControl(Composite parent, Object dialog)
    {
        if (dialog == null && parent instanceof Shell)
            dialog = findDialog((Shell) parent);
        if (dialog != null)
        {
            StyledText fromDialog = styledTextFromSearchBox(findSearchBox(dialog));
            if (fromDialog != null)
                return fromDialog;
        }

        StyledText styled = findStyledTextWidget(parent);
        if (styled != null)
            return styled;

        Text text = findTextWidget(parent);
        return text;
    }

    private static Text findTextWidget(Composite parent) {
        for (Control control : parent.getChildren()) {
            if (control instanceof Text) return (Text) control;
            if (control instanceof Composite) {
                Text result = findTextWidget((Composite) control);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static StyledText findStyledTextWidget(Composite parent)
    {
        for (Control control : parent.getChildren()) {
            if (control instanceof StyledText)
                return (StyledText) control;
            if (control.getClass().getName().contains("SearchBox")) //$NON-NLS-1$
            {
                StyledText text = styledTextFromSearchBox(control);
                if (text != null)
                    return text;
            }
            if (control instanceof Composite) {
                StyledText result = findStyledTextWidget((Composite) control);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static StyledText styledTextFromSearchBox(Object searchBox)
    {
        if (searchBox == null)
            return null;
        for (String field : new String[] { "text", "searchText", "styledText" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        {
            Object text = Global.getField(searchBox, field);
            if (text instanceof StyledText)
                return (StyledText) text;
        }
        return null;
    }

    private static Tree findTreeWidget(Composite parent) {
        for (Control control : parent.getChildren()) {
            if (control instanceof Tree) return (Tree) control;
            if (control instanceof Composite) {
                Tree result = findTreeWidget((Composite) control);
                if (result != null) return result;
            }
        }
        return null;
    }

    /**
     * Обёртка над штатным {@code BslOutlineLabelProvider} внутри {@code DelegatingStyledCellLabelProvider}

     * Quick Outline — здесь реально рисуется текст ячеек.
     */
    private static final class BslFlatSubscriptionStyledLabelWrapper extends LabelProvider implements IStyledLabelProvider
    {

        private final IStyledLabelProvider delegate;
        private final SmartOutlineFilter filter;
        private final IBaseLabelProvider labelSource;
        private final BslOutlineEventsSupport.SubscriptionFlatLabels flatLabels;
        BslFlatSubscriptionStyledLabelWrapper(IStyledLabelProvider delegate, SmartOutlineFilter filter,
                IBaseLabelProvider labelSource, BslOutlineEventsSupport.SubscriptionFlatLabels flatLabels)
        {

            this.delegate = delegate;
            this.filter = filter;
            this.labelSource = labelSource;
            this.flatLabels = flatLabels;
        }

        @Override
        public StyledString getStyledText(Object element)
        {

            StyledString styled = delegate != null ? delegate.getStyledText(element) : null;
            String text = styled != null ? styled.getString() : ""; //$NON-NLS-1$
            if (filter != null && filter.isFlattenWhenFiltered() && filter.isFiltering())
            {

                String flat = BslOutlineEventsSupport.resolveFlatDisplayLabel(element, labelSource, flatLabels);
                if (flat != null)
                    text = flat;
            }

            else if (flatLabels != null)
            {

                String tree = BslOutlineEventsSupport.resolveTreeSubscriptionHandlerLabel(element, labelSource, flatLabels);
                if (tree != null)
                    text = tree;
            }

            if (styled != null && text.equals(styled.getString()))
                return styled;
            return new StyledString(text != null ? text : ""); //$NON-NLS-1$
        }

        @Override
        public Image getImage(Object element)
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

}
