package tormozit;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.layout.TreeColumnLayout;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TreePath;
import org.eclipse.jface.viewers.TreeSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSource;
import org.eclipse.swt.dnd.DragSourceAdapter;
import org.eclipse.swt.dnd.DragSourceEvent;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Sash;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandImageService;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.forms.editor.IFormPage;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.navigator.CommonViewer;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmEditingContext;
import com._1c.g5.v8.dt.core.platform.IConfigurationProject;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.common.localization.FeatureNameLocalizationProvider;
import com._1c.g5.v8.dt.md.ui.aef.components.StandardObjectsTreeComponent;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.shared.MdUiSharedImages;
import com._1c.g5.v8.dt.form.copypaste.FormElementTransfer;
import com._1c.g5.v8.dt.form.model.AbstractDataPath;
import com._1c.g5.v8.dt.form.model.DataItem;
import com._1c.g5.v8.dt.form.model.DataPathReferredObject;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormItem;
import com._1c.g5.v8.dt.metadata.mdclass.AbstractForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicFeature;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTabularSection;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.FunctionalOption;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.ui.dialog.ListItemSelectionDialog;
import com._1c.g5.v8.dt.ui.commands.ShowPropertiesHandler;
import com._1c.g5.v8.dt.ui.util.OpenHelper;

/**
 * Доработки деревьев ({@code DtTreeView}) в редакторах объектов метаданных.
 * <p>
 * Сейчас доработка одна — текущая строка не должна уезжать на верхнюю видимую при промахе
 * программного выделения. Двойной клик по проблеме реквизита в панели проблем даёт штатную
 * цепочку {@code BmMarkerUiHandler.showMarker} → {@code OpenHelper.openEditor} →
 * {@code DtGranularEditor.gotoSelection}, в которой в дерево уходят ДВА выделения: сперва сам
 * реквизит (строка есть — выделяется верно), затем объект маркера, например
 * {@code TypeDescription} для проверки составных типов. Строки для него в дереве нет, маппер
 * отдаёт пустую {@code TreeItemViewModel}, {@code DtTreeView} пытается выделить её в JFace,
 * элемент не находится — и выделение становится пустым. Штатный
 * {@code DtTreeView$SelectionListener} трактует это как «пользователь снял выделение» и выделяет
 * {@code tree.getTopItem()}, то есть верхнюю ВИДИМУЮ строку. Пользователь видит, как активной
 * становится посторонняя строка.
 * <p>
 * Перехват: штатный слушатель выделения снимается с {@code TreeViewer} и вызывается из нашей
 * обёртки. Пустое выделение, пришедшее из программного применения события (в стеке есть кадр
 * {@code DtTreeView}), штатному слушателю не отдаётся — вместо этого восстанавливается прежняя
 * строка. Пустое выделение от действий пользователя обрабатывается штатно.
 * <p>
 * Почему не «доводка» (выделить нужную строку после того, как штатная цепочка отработает):
 * промах приходит примерно через 170 мс после верного выделения, и повторное выделение было бы
 * видно пользователю как скачок текущей строки туда и обратно.
 */
public final class MdEditorTreeHook
    implements IStartup
{
    /** Ключ, под которым {@code DtTreeView} кладёт свой {@code TreeViewer} в данные контрола. */
    private static final String DT_TREE_VIEWER_KEY =
        "com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView.treeViewer"; //$NON-NLS-1$

    private static final String STOCK_LISTENER_CLASS =
        "com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView$SelectionListener"; //$NON-NLS-1$

    /** Кадр стека, по которому видно, что выделение применяет сам {@code DtTreeView}. */
    private static final String DT_TREE_VIEW_CLASS =
        "com._1c.g5.v8.dt.ui.aef.swt.views.DtTreeView"; //$NON-NLS-1$

    private static final String DROP_MARKER = "tormozit.mdEditorAttributesDrop"; //$NON-NLS-1$

    private static final String DRAG_MARKER = "tormozit.mdEditorAttributesDrag"; //$NON-NLS-1$

    private static final String FORM_COLUMNS_KEY = "tormozit.mdEditorFormColumns"; //$NON-NLS-1$

    private static final String TYPE_COLUMN_MARKER = "tormozit.mdEditorTypeColumn"; //$NON-NLS-1$

    private static final String TYPE_COLUMN_DOUBLE_CLICK_MARKER =
        "tormozit.mdEditorTypeColumnDoubleClick"; //$NON-NLS-1$

    private static final String CHILD_COUNT_ENABLED_MARKER = "tormozit.mdEditorChildCountEnabled"; //$NON-NLS-1$

    private static final String FORM_COLUMNS_SIGNATURE_KEY =
        "tormozit.mdEditorFormColumnsSignature"; //$NON-NLS-1$

    private static final String FORM_COLUMN_MARKER = "tormozit.mdEditorFormColumn"; //$NON-NLS-1$

    private static final String FORM_NAME_COLUMN_MARKER =
        "tormozit.mdEditorFormNameColumn"; //$NON-NLS-1$

    private static final String FORM_FILLER_COLUMN_MARKER =
        "tormozit.mdEditorFormFillerColumn"; //$NON-NLS-1$

    private static final String NATIVE_STRETCH_REMOVED_MARKER =
        "tormozit.mdEditorNativeStretchRemoved"; //$NON-NLS-1$

    private static final String NATIVE_STRETCH_LISTENER_CLASS =
        "com._1c.g5.v8.dt.common.ui.ControlWithColumnUtils$1"; //$NON-NLS-1$

    private static final String FORM_COLUMNS_GUARD_MARKER =
        "tormozit.mdEditorFormColumnsGuard"; //$NON-NLS-1$

    private static final String FORM_COLUMNS_RECHECK_MARKER =
        "tormozit.mdEditorFormColumnsRecheck"; //$NON-NLS-1$

    private static final String FORM_COLUMNS_CLASSIFIED_MARKER =
        "tormozit.mdEditorFormColumnsClassified"; //$NON-NLS-1$

    private static final String FORM_COLUMN_DOUBLE_CLICK_MARKER =
        "tormozit.mdEditorFormColumnDoubleClick"; //$NON-NLS-1$

    private static final String FOCUS_MARKER = "tormozit.mdEditorSelectionFocus"; //$NON-NLS-1$

    private static final String MODEL_ADD_OBSERVER_KEY =
        "tormozit.mdEditorModelAddObserver"; //$NON-NLS-1$

    private static final String FO_PANEL_GUARD_MARKER = "tormozit.mdEditorFoPanelGuard"; //$NON-NLS-1$

    private static final String FO_PANEL_RECHECK_MARKER = "tormozit.mdEditorFoPanelRecheck"; //$NON-NLS-1$

    private static final String FO_COUNT_COLUMN_MARKER = "tormozit.mdEditorFoCountColumn"; //$NON-NLS-1$

    private static final String FO_COUNT_INDEX_KEY = "tormozit.mdEditorFoCountIndex"; //$NON-NLS-1$

    private static final String FO_COUNT_JOB_KEY = "tormozit.mdEditorFoCountJob"; //$NON-NLS-1$

    private static final String FO_PICKER_SETTINGS_SECTION = "MdEditorTreeHook.foPickerDialog"; //$NON-NLS-1$

    private static final String PROPERTY_SHEET_VIEW_ID = "org.eclipse.ui.views.PropertySheet"; //$NON-NLS-1$

    /** Штатная команда EDT «Показать свойства» — тот же id, что и её accelerator в dt-ui: Alt+Shift+Enter. */
    private static final String SHOW_PROPERTIES_COMMAND_ID = "com._1c.g5.v8.dt.ui.commands.showProperties"; //$NON-NLS-1$

    private static final String FO_PANEL_MARKER = "tormozit.mdEditorFoPanelInstalled"; //$NON-NLS-1$

    private static final String FO_PANEL_TABLE_KEY = "tormozit.mdEditorFoPanelTable"; //$NON-NLS-1$

    private static final String FO_PANEL_TITLE_KEY = "tormozit.mdEditorFoPanelTitle"; //$NON-NLS-1$

    private static final int FO_PANEL_HEIGHT = 110;

    private static final int FO_PANEL_MIN_HEIGHT = 60;

    private static final int FO_PANEL_MAX_HEIGHT = 400;

    private static final String FO_PANEL_SETTINGS_SECTION = "MdEditorTreeHook.foPanel"; //$NON-NLS-1$

    private static final String FO_PANEL_HEIGHT_KEY = "height"; //$NON-NLS-1$

    private static final String PASTE_COMMAND_ID = "org.eclipse.ui.edit.paste"; //$NON-NLS-1$

    private static final String NAVIGATOR_UI_BUNDLE = "com._1c.g5.v8.dt.navigator.ui"; //$NON-NLS-1$

    private static final String NAVIGATOR_DROP_ASSISTANT =
        "com._1c.g5.v8.dt.internal.navigator.ui.NavigatorDropAssistant"; //$NON-NLS-1$

    private static final String DT_TREE_VIEW_INTERNAL =
        "com/_1c/g5/v8/dt/ui/aef/swt/views/DtTreeView"; //$NON-NLS-1$

    private static final String TREE_REFRESH_CALLBACK =
        "(Lorg/eclipse/swt/widgets/Composite;Lcom/_1c/g5/aef2/standard/viewModels/TreeViewModel;" //$NON-NLS-1$
        + "Lcom/_1c/g5/v8/dt/ui/aef/events/TreeRefreshEvent;)V"; //$NON-NLS-1$

    private static final String DT_TABLE_VIEW_CLASS =
        "com._1c.g5.v8.dt.ui.aef.swt.views.DtTableView"; //$NON-NLS-1$

    private static final String CHARACTERISTICS_COMPONENT_CLASS =
        "com._1c.g5.v8.dt.internal.md.ui.editors.pages.characteristics.CharacteristicsTableComponent"; //$NON-NLS-1$

    private static final String DT_TREE_VIEW_PROVIDER_INTERNAL =
        "com/_1c/g5/v8/dt/ui/aef/swt/views/DtTreeViewProvider"; //$NON-NLS-1$

    private static final String MODEL_OBJECT_COPY_SUPPORT_INTERNAL =
        "com/_1c/g5/v8/dt/internal/md/copy/ModelObjectCopySupport"; //$NON-NLS-1$

    private static final String COPY_CONTAINED_DESCRIPTOR =
        "(Ljava/util/List;Lorg/eclipse/emf/ecore/EObject;Lorg/eclipse/emf/ecore/EReference;" //$NON-NLS-1$
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)Ljava/util/List;"; //$NON-NLS-1$

    private static final String COPY_TOP_DESCRIPTOR =
        "(Ljava/util/List;Lorg/eclipse/core/resources/IProject;" //$NON-NLS-1$
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)Ljava/util/List;"; //$NON-NLS-1$

    private static final AtomicBoolean weavingHookInstalled = new AtomicBoolean();

    private static final AtomicBoolean pasteCommandHookInstalled = new AtomicBoolean();

    /** Страницы редактора создаются не сразу — повторяем обход контролов. */
    private static final int[] RETRY_DELAYS = { 0, 150, 400, 900, 1800, 3500 };

    /** События активации приходят пачкой — обход контролов повторяем не чаще раза в секунду. */
    private static final long RESCHEDULE_PAUSE_MS = 1000;

    private static final Map<IEditorPart, Long> lastScheduled = new WeakHashMap<>();

    /** Только деревья «Данные»: штатный провайдер используется и в других редакторах. */
    private static final Map<Object, WeakReference<Tree>> dataTreeProviders = new WeakHashMap<>();

    private static final FeatureNameLocalizationProvider featureNames =
        new FeatureNameLocalizationProvider();

    /** Дерево, из которого началась команда или перетаскивание; нужно после закрытия progress. */
    private static volatile TreeViewer pendingSelectionViewer;

    private static volatile PasteSnapshot pendingPaste;

    /** Регистрируется из {@link Activator#start(BundleContext)} до загрузки {@code DtTreeView}. */
    static void installWeavingHook()
    {
        if (!weavingHookInstalled.compareAndSet(false, true))
            return;
        org.osgi.framework.Bundle bundle = FrameworkUtil.getBundle(MdEditorTreeHook.class);
        BundleContext context = bundle != null ? bundle.getBundleContext() : null;
        if (context != null)
            context.registerService(WeavingHook.class, new TreeStyleWeavingHook(), null);
    }

    /** Вызов из обработчика полного обновления DtTreeView. */
    public static void refreshDtTree(TreeViewer viewer)
    {
        if (XdtoTreeRefresh.isPackageTree(viewer))
            XdtoTreeRefresh.schedule(viewer);
        else
            viewer.refresh();
    }

    private static final class XdtoTreeRefresh
    {
        private static final String KEY = "tormozit.xdtoTreeRefresh.pending"; //$NON-NLS-1$
        private static final String PACKAGE_PROVIDER =
            "com._1c.g5.v8.dt.xdto.ui.aef.models.PackageTreeContentProvider"; //$NON-NLS-1$
        private static final int DELAY_MS = 250;

        private static boolean isPackageTree(TreeViewer viewer)
        {
            // DtTreeViewProvider оборачивает AefTreeContentProvider с исходным провайдером страницы.
            Object aef = Global.getField(viewer.getContentProvider(), "contentProvider"); //$NON-NLS-1$
            Object source = Global.getField(aef, "sourceContentProvider"); //$NON-NLS-1$
            return source != null && PACKAGE_PROVIDER.equals(source.getClass().getName());
        }

        private static void schedule(TreeViewer viewer)
        {
            Tree tree = viewer.getTree();
            if (tree.isDisposed() || tree.getData(KEY) != null)
                return;
            tree.setData(KEY, Boolean.TRUE);
            tree.getDisplay().timerExec(DELAY_MS, () ->
            {
                if (tree.isDisposed())
                    return;
                tree.setData(KEY, null);
                if (isPackageTree(viewer))
                    viewer.refresh();
            });
        }
    }

    /** Вызывается непосредственно перед возвратом результата штатного {@code copyAndAttach}. */
    public static void afterCopied(List<?> copied)
    {
        List<EObject> objects = new ArrayList<>();
        if (copied != null)
            for (Object value : copied)
                if (value instanceof EObject object)
                    objects.add(object);
        if (objects.isEmpty())
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> selectCopiedObjects(objects, 0));
    }

    /**
     * Вызывается из инструментированного конструктора {@code TreeViewer}. Стиль меняется
     * только при создании дерева активного редактора объекта метаданных.
     */
    public static int metadataEditorTreeStyle(Composite parent, int style)
    {
        if (!PlatformUI.isWorkbenchRunning())
        {
            return style;
        }
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null ? window.getActivePage() : null;
        boolean metadataEditor = page != null && page.getActiveEditor() instanceof DtGranularEditor<?>;
        int result = metadataEditor ? (style & ~SWT.SINGLE) | SWT.MULTI : style;
        return result;
    }

    /** Дополняет штатную подпись числом прямых потомков, сохраняя стили EDT. */
    public static StyledString withDataTreeChildCount(Object provider, Object element, StyledString styled)
    {
        WeakReference<Tree> reference = dataTreeProviders.get(provider);
        Tree tree = reference == null ? null : reference.get();
        if (tree == null || tree.isDisposed() || styled == null
            || !Boolean.TRUE.equals(tree.getData(CHILD_COUNT_ENABLED_MARKER))
            || !(provider instanceof ITreeContentProvider content) || !content.hasChildren(element))
            return styled;
        Object[] children = content.getChildren(element);
        if (children != null && children.length > 0)
            styled.append(" " + children.length, StyledString.QUALIFIER_STYLER); //$NON-NLS-1$
        return styled;
    }

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() -> {
            Display.getDefault().addFilter(SWT.KeyDown, MdEditorTreeHook::watchPaste);
            Display.getDefault().addFilter(SWT.Selection, MdEditorTreeHook::watchPasteMenu);
            IWorkbench workbench = PlatformUI.getWorkbench();
            if (workbench == null)
                return;
            installPasteCommandObserver(workbench);
            for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
                hookWindow(window);
            workbench.addWindowListener(new IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow window) { hookWindow(window); }
                @Override public void windowActivated(IWorkbenchWindow window) {}
                @Override public void windowDeactivated(IWorkbenchWindow window) {}
                @Override public void windowClosed(IWorkbenchWindow window) {}
            });
        });
    }

    /** Наблюдение за настоящей командой Eclipse Paste, независимо от клавиатуры и меню SWT. */
    private static void installPasteCommandObserver(IWorkbench workbench)
    {
        if (!pasteCommandHookInstalled.compareAndSet(false, true))
            return;
        ICommandService service = workbench.getService(ICommandService.class);
        Command command = service != null ? service.getCommand(PASTE_COMMAND_ID) : null;
        if (command == null)
            return;
        command.addExecutionListener(new IExecutionListener()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event)
            {
                Control focus = Display.getDefault().getFocusControl();
                TreeViewer viewer = focus instanceof Tree tree ? viewerOf(tree) : null;
                pendingPaste = viewer != null
                    ? new PasteSnapshot(viewer, visibleObjects(viewer.getTree())) : null;
            }

            @Override
            public void postExecuteSuccess(String commandId, Object returnValue)
            {
                PasteSnapshot snapshot = pendingPaste;
                pendingPaste = null;
                if (snapshot != null)
                    selectAddedObject(snapshot.viewer, snapshot.before, 0);
            }

            @Override
            public void postExecuteFailure(String commandId, ExecutionException exception)
            {
                pendingPaste = null;
            }

            @Override
            public void notHandled(String commandId, NotHandledException exception)
            {
                pendingPaste = null;
            }
        });
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null)
            return;
        for (IWorkbenchPage page : window.getPages())
            if (page != null)
                for (org.eclipse.ui.IEditorReference ref : page.getEditorReferences())
                    scheduleInstall(ref != null ? ref.getEditor(false) : null);
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref) { scheduleInstall(editorOf(ref)); }
            @Override public void partActivated(IWorkbenchPartReference ref) { scheduleInstall(editorOf(ref)); }
            @Override public void partVisible(IWorkbenchPartReference ref) { scheduleInstall(editorOf(ref)); }
            @Override public void partInputChanged(IWorkbenchPartReference ref) { scheduleInstall(editorOf(ref)); }
            @Override public void partBroughtToTop(IWorkbenchPartReference ref) {}
            @Override public void partClosed(IWorkbenchPartReference ref) {}
            @Override public void partDeactivated(IWorkbenchPartReference ref) {}
            @Override public void partHidden(IWorkbenchPartReference ref) {}
        });
    }

    private static IEditorPart editorOf(IWorkbenchPartReference ref)
    {
        IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
        return part instanceof IEditorPart editor ? editor : null;
    }

    private static void scheduleInstall(IEditorPart editor)
    {
        if (editor == null)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        long now = System.currentTimeMillis();
        Long previous = lastScheduled.get(editor);
        if (previous == null && editor instanceof DtGranularEditor<?> granular
            && FormDataProcessorAttributeTransfer.isProcessor(granular.getModel()))
            granular.addPageChangedListener(event -> display.asyncExec(() -> install(granular)));
        if (previous != null && now - previous.longValue() < RESCHEDULE_PAUSE_MS)
            return;
        lastScheduled.put(editor, Long.valueOf(now));
        // Как у дерева формы: готовые контролы подключаем до первой отрисовки.
        install(editor);
        for (int delay : RETRY_DELAYS)
            display.timerExec(delay, () -> install(editor));
    }

    private static void install(IEditorPart editor)
    {
        Object container = Global.invoke(editor, "getContainer"); //$NON-NLS-1$
        if (!(container instanceof Composite composite) || composite.isDisposed())
            return;
        OpeningSelection.apply(editor);
        installInChildren(composite, 0);
    }

    /** Начальное выделение реквизита или табличной части применяется до отложенной навигации EDT. */
    private static final class OpeningSelection
    {
        private static final String APPLIED = "tormozit.mdEditorOpeningSelection"; //$NON-NLS-1$

        static void apply(IEditorPart part)
        {
            if (!(part instanceof DtGranularEditor<?> editor))
                return;
            var page = editor.getActivePageInstance();
            if (page == null || page.getId() == null || !page.getId().endsWith(".pages.data")) //$NON-NLS-1$
                return;
            Control control = page.getPartControl();
            if (!(control instanceof Composite root) || root.isDisposed()
                || Boolean.TRUE.equals(root.getData(APPLIED)))
                return;
            ISelection selection = editor.getEditorInput().getSelection();
            if (!(selection instanceof IStructuredSelection structured)
                || !(structured.getFirstElement() instanceof EObject object))
                return;
            for (EObject target = object; target != null && target != editor.getModel();
                target = target.eContainer())
            {
                if (target instanceof BasicFeature || target instanceof BasicTabularSection)
                {
                    if (select(root, target))
                        root.setData(APPLIED, Boolean.TRUE);
                    return;
                }
            }
        }

        private static boolean select(Composite parent, EObject target)
        {
            if (parent.getData(DT_TREE_VIEWER_KEY) instanceof TreeViewer viewer)
            {
                Tree tree = viewer.getTree();
                List<Object> rows = new ArrayList<>();
                collectObjectRows(tree, tree.getItems(), List.of(target), rows);
                if (!rows.isEmpty())
                {
                    // Поздняя попытка не должна отменять выбор другого реквизита или табличной части пользователем.
                    for (TreeItem item : tree.getSelection())
                    {
                        EObject current = elementObject(tree, item.getData());
                        if ((current instanceof BasicFeature || current instanceof BasicTabularSection)
                            && !MdEditorAttributeMenuHook.sameObject(current, target))
                            return true;
                    }
                    Object row = rows.get(0);
                    if (target instanceof BasicTabularSection)
                        viewer.setExpandedState(row, true);
                    StructuredSelection desired = new StructuredSelection(row);
                    if (!desired.equals(viewer.getSelection()))
                        viewer.setSelection(desired, true);
                    return true;
                }
            }
            for (Control child : parent.getChildren())
                if (child instanceof Composite composite && select(composite, target))
                    return true;
            return false;
        }
    }

    private static void installInChildren(Composite composite, int depth)
    {
        if (composite.isDisposed() || depth > 25)
            return;
        if (composite.getData(DT_TREE_VIEWER_KEY) instanceof TreeViewer viewer)
            installOnViewer(viewer);
        for (Control child : composite.getChildren())
            if (child instanceof Composite childComposite)
                installInChildren(childComposite, depth + 1);
    }

    /**
     * Ставится заново, если {@code DtTreeView} перепривязался к тому же дереву и добавил свой
     * слушатель снова: признаком служит не отметка на виджете, а наличие штатного слушателя в
     * списке.
     */
    private static void installOnViewer(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return;
        if (!Boolean.TRUE.equals(tree.getData(FOCUS_MARKER)))
        {
            tree.addListener(SWT.FocusIn, event -> pendingSelectionViewer = viewer);
            tree.setData(FOCUS_MARKER, Boolean.TRUE);
        }
        if (MdEditorAttributeMenuHook.isDataPageAttributesTree(tree))
        {
            DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
            if (editor != null && FormDataProcessorAttributeTransfer.isProcessor(editor.getModel())
                && !isStandardAttributesTree(tree)
                && tree.getData(PROCESSOR_ATTRIBUTE_EDITOR) == null)
            {
                tree.setData(PROCESSOR_ATTRIBUTE_EDITOR, editor);
                FormDataProcessorAttributeTransfer.installProcessorPaste(tree, editor);
            }
            installAttributeDrag(viewer);
            installAttributeDrop(viewer);
            installFormColumns(viewer);
            installChildCounts(viewer);
            installTypeColumn(viewer);
            installModelAddObserver(viewer);
            installFunctionalOptionsPanel(viewer);
        }
        ISelectionChangedListener stock = findListener(viewer, STOCK_LISTENER_CLASS);
        if (stock == null)
            return;
        ISelectionChangedListener previous = findListener(viewer, KeepSelectionListener.class.getName());
        if (previous != null)
            viewer.removeSelectionChangedListener(previous);
        viewer.removeSelectionChangedListener(stock);
        viewer.addSelectionChangedListener(new KeepSelectionListener(viewer, stock));
    }

    private static final String ATTR_FILTER_MARKER = "tormozit.mdEditorAttrFilterInstalled"; //$NON-NLS-1$

    /**
     * Многословный фильтр над деревом реквизитов вкладки «Данные» (на вкладке «Функц. опции»
     * такой штатный). Строка остаётся видимой, если совпала она сама или кто-то из потомков
     * (иначе найденный реквизит табличной части негде показать). Поле стоит над деревом, ширина
     * compact, история запросов переживает закрытие редактора.
     */
    private static void installAttributesFilter(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (Boolean.TRUE.equals(tree.getData(ATTR_FILTER_MARKER)))
            return;
        Composite parent = tree.getParent();
        if (parent == null || parent.isDisposed() || !(parent.getLayout() instanceof GridLayout gridLayout))
            return;
        tree.setData(ATTR_FILTER_MARKER, Boolean.TRUE);
        FilterInputBox[] filter = new FilterInputBox[1];
        filter[0] = FilterInputBox.forMdAttributes(parent, () -> applyAttributesFilter(viewer, filter[0].getText()));
        Control box = filter[0].widget();
        if (box.getLayoutData() instanceof GridData data)
            data.horizontalSpan = gridLayout.numColumns;
        box.moveAbove(tree);
        FilterInputBoxListNavigation.installTreeNavigation(box, tree, () -> pressEnterOnTree(tree));
        tree.addDisposeListener(event ->
        {
            if (!box.isDisposed())
                box.dispose();
        });
        parent.layout(true, true);
    }

    /**
     * Enter из поля фильтра — то же, что Enter в самом дереве: штатный {@code DtTreeView} реагирует
     * на {@code KeyDown} с кодом Enter (открывает элемент), а не на {@code DefaultSelection}.
     */
    static boolean pressEnterOnTree(Tree tree)
    {
        if (tree.isDisposed() || tree.getItemCount() == 0)
            return false;
        if (tree.getSelectionCount() == 0)
        {
            TreeItem first = tree.getItem(0);
            tree.setSelection(first);
            tree.showItem(first);
            Event selected = new Event();
            selected.widget = tree;
            selected.item = first;
            tree.notifyListeners(SWT.Selection, selected);
        }
        Event key = new Event();
        key.widget = tree;
        key.keyCode = SWT.CR;
        key.character = SWT.CR;
        tree.notifyListeners(SWT.KeyDown, key);
        return true;
    }

    private static void applyAttributesFilter(TreeViewer viewer, String pattern)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed())
            return;
        SmartMatcher matcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
        // Текущую строку запоминаем до refresh: фильтр может её скрыть, а после очистки она должна вернуться.
        ISelection before = viewer.getSelection();
        CellLabelHighlightWrapper highlight = installAttributesHighlight(viewer);
        if (highlight != null)
            highlight.setHighlightPattern(pattern);
        for (ViewerFilter existing : viewer.getFilters())
            if (existing instanceof AttributesFilter)
                viewer.removeFilter(existing);
        if (!matcher.isEmpty)
            viewer.addFilter(new AttributesFilter(matcher));
        viewer.refresh();
        if (!matcher.isEmpty)
            viewer.expandAll();
        if (!before.isEmpty())
            viewer.setSelection(before, true);
        if (!matcher.isEmpty)
            FilterInputBoxListNavigation.selectFirstRowIfSelectionLost(tree);
        else
            tree.showSelection();
    }

    /** Оборачивает провайдер колонки 0 для окраски вхождений фильтра (один раз на дерево). */
    private static CellLabelHighlightWrapper installAttributesHighlight(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed() || tree.getColumnCount() == 0)
            return null;
        if (!(Global.invoke(viewer, "getViewerColumn", Integer.valueOf(0)) instanceof TreeViewerColumn column)) //$NON-NLS-1$
            return null;
        Object current = Global.invoke(column, "getLabelProvider"); //$NON-NLS-1$
        if (current instanceof CellLabelHighlightWrapper existing)
            return existing;
        if (!(current instanceof CellLabelProvider provider))
            return null;
        CellLabelHighlightWrapper wrapper = new CellLabelHighlightWrapper(provider);
        SmartMatchHighlight.enableColorsOnSelection(wrapper);
        column.setLabelProvider(wrapper);
        return wrapper;
    }

    private static final class AttributesFilter
        extends ViewerFilter
    {
        private final SmartMatcher matcher;

        AttributesFilter(SmartMatcher matcher)
        {
            this.matcher = matcher;
        }

        @Override
        public boolean select(Viewer viewer, Object parentElement, Object element)
        {
            return matches((TreeViewer)viewer, element, 0);
        }

        private boolean matches(TreeViewer viewer, Object element, int depth)
        {
            if (element == null || depth > 16)
                return false;
            if (viewer.getLabelProvider() instanceof ILabelProvider labels && matcher.matches(labels.getText(element)))
                return true;
            if (!(viewer.getContentProvider() instanceof ITreeContentProvider content))
                return false;
            for (Object child : content.getChildren(element))
                if (matches(viewer, child, depth + 1))
                    return true;
            return false;
        }
    }

    private static void installChildCounts(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (!hasClassifiableRow(tree) || isStandardAttributesTree(tree))
        {
            tree.setData(CHILD_COUNT_ENABLED_MARKER, Boolean.FALSE);
            return;
        }
        tree.setData(CHILD_COUNT_ENABLED_MARKER, Boolean.TRUE);
        Object provider = viewer.getContentProvider();
        if (provider != null && !dataTreeProviders.containsKey(provider))
        {
            dataTreeProviders.put(provider, new WeakReference<>(tree));
            viewer.refresh();
        }
    }

    /** Узкая колонка с типом свойства данных и штатной иконкой типа EDT. */
    private static void installTypeColumn(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (!hasClassifiableRow(tree) || isStandardAttributesTree(tree))
            return;
        for (TreeColumn existing : tree.getColumns())
            if (Boolean.TRUE.equals(existing.getData(TYPE_COLUMN_MARKER)))
                return;
        if (tree.getColumnCount() == 0)
            new TreeColumn(tree, SWT.LEFT);
        TreeColumn name = tree.getColumn(0);
        setFixedColumnWidth(tree, name, AttributesColumnWidthStore.loadName(tree));
        installNameColumnWidthPersistence(name);

        TreeViewerColumn typeColumn = new TreeViewerColumn(viewer, SWT.LEFT, 1);
        TreeColumn column = typeColumn.getColumn();
        column.setData(TYPE_COLUMN_MARKER, Boolean.TRUE);
        column.setText("Тип"); //$NON-NLS-1$
        column.setToolTipText(TooltipText.wrap(tree,
            "Тип значения реквизита" + Global.pluginSignForTooltip())); //$NON-NLS-1$
        column.setMoveable(true);
        setFixedColumnWidth(tree, column, AttributesColumnWidthStore.loadType());
        installTypeColumnWidthPersistence(column);
        ValueTypeColumnMenu.useRootMenu(tree);
        typeColumn.setLabelProvider(new ValueTypeColumnLabelProvider(tree,
            element -> {
                EObject object = elementObject(tree, element);
                return object instanceof BasicFeature feature ? feature.getType() : null;
            }, element -> elementObject(tree, element), null)
        {
            @Override
            public void update(ViewerCell cell)
            {
                if (!ColumnVisibilityMenu.isHidden(cell))
                    super.update(cell);
            }

            // Подсказку JFace в этом дереве включает сама EDT (DtTreeView.configureTree →
            // ColumnViewerToolTipSupport.enableFor). Она находит ячейку только в выделенной строке:
            // с непустым текстом показывает там вторую подсказку поверх нативной и оставляет дереву
            // setToolTipText(""), из-за чего нативная подсказка обрезанной ячейки молчит в остальных
            // строках. С null она сама сбрасывает текст подсказки дерева и не мешает нативной.
            @Override
            public String getToolTipText(Object element)
            {
                return null;
            }
        });
        ColumnVisibilityMenu.forTree(tree, "MdAttributes").refreshOnShow(() -> viewer.refresh()) //$NON-NLS-1$
            .add(column, "type", "Тип"); //$NON-NLS-1$ //$NON-NLS-2$
        installTypeColumnDoubleClick(tree, viewer);
        tree.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(tree);
        disableNativeColumnStretch(tree);
        tree.getParent().layout(true, true);
    }

    /** Двойной щелчок по «Тип» открывает панель и активирует одноимённое свойство строки. */
    private static void installTypeColumnDoubleClick(Tree tree, TreeViewer viewer)
    {
        if (Boolean.TRUE.equals(tree.getData(TYPE_COLUMN_DOUBLE_CLICK_MARKER)))
            return;
        tree.addListener(SWT.MouseDoubleClick, event ->
        {
            if (event.button != 1)
                return;
            int index = FormTreeInteraction.columnAtX(tree, event.x);
            if (index < 0 || !Boolean.TRUE.equals(tree.getColumn(index).getData(TYPE_COLUMN_MARKER)))
                return;
            TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
            EObject object = row != null ? elementObject(tree, row.getData()) : null;
            if (!(object instanceof BasicFeature) || row.getData() == null)
                return;
            DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
            if (editor == null || editor.getSite() == null)
                return;
            viewer.setSelection(new StructuredSelection(row.getData()), false);
            ShowPropertiesHandler.run(editor.getSite());
            List<String> labels = new ArrayList<>(2);
            EStructuralFeature feature = object.eClass().getEStructuralFeature("type"); //$NON-NLS-1$
            String localized = feature != null ? featureNames.getString(feature) : null;
            if (localized != null && !localized.isBlank())
                labels.add(localized);
            if (!labels.contains("Тип")) //$NON-NLS-1$
                labels.add("Тип"); //$NON-NLS-1$
            FormEditorHook.focusPropertyField(editor.getSite().getPage(), labels);
        });
        tree.setData(TYPE_COLUMN_DOUBLE_CLICK_MARKER, Boolean.TRUE);
    }

    /** Колонки явно назначенных основных форм на вкладке «Данные». */
    private static void installFormColumns(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (!MdEditorAttributeMenuHook.isDataPageAttributesTree(tree))
            return;
        installFormColumnsGuard(viewer);
        if (!hasClassifiableRow(tree))
            return;
        if (isStandardAttributesTree(tree))
        {
            tree.setData(FORM_COLUMNS_CLASSIFIED_MARKER, Boolean.TRUE);
            removeFormColumns(tree);
            return;
        }
        tree.setData(FORM_COLUMNS_CLASSIFIED_MARKER, Boolean.TRUE);
        DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
        EObject owner = editor != null ? editor.getModel() : null;
        if (owner == null)
            return;
        List<FormColumn> forms = mainForms(owner);
        String signature = formColumnsSignature(forms);
        if (signature.equals(tree.getData(FORM_COLUMNS_SIGNATURE_KEY)))
        {
            if (tree.getData(FORM_COLUMNS_KEY) instanceof List<?> installed)
                for (Object value : installed)
                    if (value instanceof FormColumn form)
                        form.attach(viewer);
            FormTreeInteraction.install(tree, viewer);
            disableNativeColumnStretch(tree);
            if (tree.getColumnCount() > 0)
                installNameColumnWidthPersistence(tree.getColumn(0));
            return;
        }

        for (TreeColumn column : tree.getColumns())
            if (Boolean.TRUE.equals(column.getData(FORM_COLUMN_MARKER)))
                column.dispose();
        if (forms.isEmpty())
        {
            tree.setData(FORM_COLUMNS_KEY, List.of());
            tree.setData(FORM_COLUMNS_SIGNATURE_KEY, signature);
            return;
        }

        TreeColumn name;
        if (tree.getColumnCount() == 0)
        {
            name = new TreeColumn(tree, SWT.LEFT);
            name.setData(FORM_NAME_COLUMN_MARKER, Boolean.TRUE);
        }
        else
        {
            // Штатный DtTreeView создаёт единственную стартовую колонку сам, ДО нас, и регистрирует
            // для неё в TreeColumnLayout родителя ColumnWeightData (растягивать на всю ширину) — без
            // явной перерегистрации на ColumnPixelData любой наш setWidth() был бы переписан обратно
            // при первом же layout() (issue: колонка «Реквизиты» всегда 100% ширины панели).
            name = tree.getColumn(0);
        }
        setFixedColumnWidth(tree, name, AttributesColumnWidthStore.loadName(tree));
        installNameColumnWidthPersistence(name);

        for (FormColumn form : forms)
        {
            TreeViewerColumn viewerColumn = new TreeViewerColumn(viewer, SWT.CENTER);
            TreeColumn column = viewerColumn.getColumn();
            form.column = column;
            column.setData(FORM_COLUMN_MARKER, Boolean.TRUE);
            column.setText(form.title());
            column.setToolTipText(TooltipText.wrap(tree,
                "Наличие реквизита на основной форме «" + form.title() //$NON-NLS-1$
                    + "». Двойной клик открывает элемент формы.")); //$NON-NLS-1$
            column.setMoveable(true);
            setFixedColumnWidth(tree, column, 90);
            ColumnVisibilityMenu.forTree(tree, "MdAttributes").refreshOnShow(() -> viewer.refresh()) //$NON-NLS-1$
                .add(column, "form." + form.title(), "forms", "<Формы>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            viewerColumn.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public void update(ViewerCell cell)
                {
                    if (!ColumnVisibilityMenu.isHidden(cell))
                        super.update(cell);
                }

                @Override
                public String getText(Object element)
                {
                    EObject object = elementObject(tree, element);
                    return MdEditorAttributeMenuHook.isDataMember(object)
                        ? form.textFor(object, viewer) : ""; //$NON-NLS-1$
                }
            });
        }
        // Свободное место справа остаётся пустым местом панели, а не растягивает видимые колонки:
        // штатный com._1c.g5.v8.dt.common.ui.ControlWithColumnUtils.addStretchLastColumn (слушатель
        // SWT.Resize, вешается на дерево ещё в DtTreeView.createColumns) иначе сам находит «последнюю
        // resizable колонку с шириной больше 0» и растягивает её — без затычки на эту роль попадала бы
        // видимая колонка формы; сам штатный слушатель снимается отдельно (disableNativeColumnStretch).
        // Ширина 0 (не 1): слушатель уже снят, а лишний 1px давал вторую линию сетки сразу после
        // границы последней видимой колонки — визуально «двойная» разделительная линия.
        TreeViewerColumn fillerViewerColumn = new TreeViewerColumn(viewer, SWT.LEFT);
        TreeColumn filler = fillerViewerColumn.getColumn();
        filler.setData(FORM_COLUMN_MARKER, Boolean.TRUE);
        filler.setData(FORM_FILLER_COLUMN_MARKER, Boolean.TRUE);
        filler.setMoveable(false);
        setFixedColumnWidth(tree, filler, 0);
        // Голая TreeColumn без своего label provider'а показала бы в ячейках toString() элемента
        // JFace-модели (issue: "com._1c.g5.aef2...TreeItemViewModel..." в каждой строке) — у затычки
        // должен быть пустой provider, как у остальных наших колонок.
        fillerViewerColumn.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ""; //$NON-NLS-1$
            }
        });
        tree.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(tree);
        tree.setData(FORM_COLUMNS_KEY, forms);
        tree.setData(FORM_COLUMNS_SIGNATURE_KEY, signature);
        for (FormColumn form : forms)
            form.attach(viewer);
        installFormColumnDoubleClick(tree);
        FormTreeInteraction.install(tree, viewer);
        disableNativeColumnStretch(tree);
        Composite parent = tree.getParent();
        if (parent != null && !parent.isDisposed())
            parent.layout(true, true);
    }

    /**
     * Задать колонке фиксированную ширину в пикселях, переживающую {@code layout()} родителя. Голого
     * {@link TreeColumn#setWidth} недостаточно для колонки, которой уже управляет {@link TreeColumnLayout}
     * родительской панели (штатная стартовая колонка {@code DtTreeView} зарегистрирована в нём с
     * {@code ColumnWeightData} — растягивать на всю ширину клиентской области; без перерегистрации на
     * {@link ColumnPixelData} эта ширина восстанавливается при первом же {@code layout()}).
     */
    private static void setFixedColumnWidth(Tree tree, TreeColumn column, int width)
    {
        column.setWidth(width);
        Composite host = tree.getParent();
        if (host != null && !host.isDisposed() && host.getLayout() instanceof TreeColumnLayout layout)
            layout.setColumnData(column, new ColumnPixelData(width, true, false));
    }

    /** Метка «слушатель ресайза для сохранения ширины уже стоит» — на самой колонке, идемпотентно. */
    private static final String NAME_COLUMN_WIDTH_LISTENER_MARKER =
        "tormozit.mdEditorNameColumnWidthListener"; //$NON-NLS-1$

    /** Запоминает ширину колонки-дерева («Реквизиты»), которую пользователь потянул мышью. */
    private static void installNameColumnWidthPersistence(TreeColumn name)
    {
        if (name == null || name.isDisposed()
            || Boolean.TRUE.equals(name.getData(NAME_COLUMN_WIDTH_LISTENER_MARKER)))
            return;
        name.setData(NAME_COLUMN_WIDTH_LISTENER_MARKER, Boolean.TRUE);
        name.addListener(SWT.Resize, event -> AttributesColumnWidthStore.saveName(name.getWidth()));
    }

    private static final String TYPE_COLUMN_WIDTH_LISTENER_MARKER =
        "tormozit.mdEditorTypeColumnWidthListener"; //$NON-NLS-1$

    /** Запоминает ширину колонки «Тип», которую пользователь потянул мышью. */
    private static void installTypeColumnWidthPersistence(TreeColumn column)
    {
        if (column == null || column.isDisposed()
            || Boolean.TRUE.equals(column.getData(TYPE_COLUMN_WIDTH_LISTENER_MARKER)))
            return;
        column.setData(TYPE_COLUMN_WIDTH_LISTENER_MARKER, Boolean.TRUE);
        column.addListener(SWT.Resize, event -> AttributesColumnWidthStore.saveType(ColumnVisibilityMenu.savedWidth(column)));
    }

    /** Ширины колонок «Реквизиты» и «Тип» на вкладке «Данные» — между сеансами EDT. */
    private static final class AttributesColumnWidthStore
    {
        private static final String PREF_NAME_WIDTH = "tormozit.mdEditor.attributesNameColumn.width"; //$NON-NLS-1$
        private static final String PREF_TYPE_WIDTH = "tormozit.mdEditor.attributesTypeColumn.width"; //$NON-NLS-1$
        /** Ширина колонки «Реквизиты» по умолчанию — 50 символов текущего шрифта дерева. */
        private static final int DEFAULT_WIDTH_CHARS = 50;
        private static final int FALLBACK_WIDTH_PX = 300;
        private static final int MIN_NAME_WIDTH = 100;
        private static final int MAX_NAME_WIDTH = 1000;
        private static final int DEFAULT_TYPE_WIDTH = 96;
        private static final int MIN_TYPE_WIDTH = 40;
        private static final int MAX_TYPE_WIDTH = 1000;

        private static ScopedPreferenceStore prefs;

        private AttributesColumnWidthStore()
        {
        }

        /** @param control контрол, чьим шрифтом мерить 50 символов по умолчанию (обычно само дерево). */
        static int loadName(Control control)
        {
            ScopedPreferenceStore store = prefs();
            if (store == null || !store.contains(PREF_NAME_WIDTH))
                return clampName(defaultWidth(control));
            return clampName(store.getInt(PREF_NAME_WIDTH));
        }

        static int loadType()
        {
            ScopedPreferenceStore store = prefs();
            return store == null || !store.contains(PREF_TYPE_WIDTH)
                ? DEFAULT_TYPE_WIDTH : clampType(store.getInt(PREF_TYPE_WIDTH));
        }

        private static int defaultWidth(Control control)
        {
            if (control == null || control.isDisposed())
                return FALLBACK_WIDTH_PX;
            GC gc = new GC(control);
            try
            {
                int charWidth = gc.textExtent("00").x / 2; //$NON-NLS-1$
                return DEFAULT_WIDTH_CHARS * charWidth;
            }
            finally
            {
                gc.dispose();
            }
        }

        static void saveName(int width)
        {
            save(PREF_NAME_WIDTH, clampName(width));
        }

        static void saveType(int width)
        {
            save(PREF_TYPE_WIDTH, clampType(width));
        }

        private static void save(String key, int width)
        {
            ScopedPreferenceStore store = prefs();
            if (store == null)
                return;
            store.setValue(key, width);
            try
            {
                store.save();
            }
            catch (Exception ignored)
            {
                // настройки необязательны
            }
        }

        private static int clampName(int width)
        {
            if (width < MIN_NAME_WIDTH)
                return MIN_NAME_WIDTH;
            if (width > MAX_NAME_WIDTH)
                return MAX_NAME_WIDTH;
            return width;
        }

        private static int clampType(int width)
        {
            if (width < MIN_TYPE_WIDTH)
                return MIN_TYPE_WIDTH;
            if (width > MAX_TYPE_WIDTH)
                return MAX_TYPE_WIDTH;
            return width;
        }

        private static ScopedPreferenceStore prefs()
        {
            if (prefs != null)
                return prefs;
            try
            {
                String pluginId = FrameworkUtil.getBundle(AttributesColumnWidthStore.class).getSymbolicName();
                prefs = new ScopedPreferenceStore(InstanceScope.INSTANCE, pluginId);
            }
            catch (RuntimeException ignored)
            {
                return null;
            }
            return prefs;
        }
    }

    /**
     * Снимает штатный {@code SWT.Resize}-слушатель {@code ControlWithColumnUtils.addStretchLastColumn}
     * (вешается на дерево ещё в {@code DtTreeView.createColumns}, до наших колонок): он растягивает
     * «последнюю resizable колонку с шириной больше 0» на весь остаток при каждом ресайзе. Ширины у
     * плагина статичные (см. {@link #setFixedColumnWidth}), лишнее место после затычки остаётся
     * пустым местом панели — без него нативный слушатель забирал этот остаток себе, дёргая то одну,
     * то другую видимую колонку формы (issue: перетаскивание границы колонки роняло их ширины).
     */
    private static void disableNativeColumnStretch(Tree tree)
    {
        if (Boolean.TRUE.equals(tree.getData(NATIVE_STRETCH_REMOVED_MARKER)))
            return;
        tree.setData(NATIVE_STRETCH_REMOVED_MARKER, Boolean.TRUE);
        for (Listener listener : tree.getListeners(SWT.Resize))
            if (NATIVE_STRETCH_LISTENER_CLASS.equals(listener.getClass().getName()))
                tree.removeListener(SWT.Resize, listener);
    }

    /** Отдельное дерево стандартных реквизитов на вкладке «Данные». */
    static boolean isStandardAttributesTree(Tree tree)
    {
        DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
        IFormPage page = editor != null ? editor.getActivePageInstance() : null;
        Object root = page != null ? Global.getField(page, "pageComponent") : null; //$NON-NLS-1$
        if (isStandardAttributesComponentTree(root, tree, 0))
            return true;
        for (TreeItem item : tree.getItems())
            if (containsStandardAttribute(tree, item))
                return true;
        return false;
    }

    /**
     * Тип секции определяем по компоненту EDT, а не только по строкам: у обработки и
     * отчёта корни стандартного дерева — табличные части, а реквизиты могут быть ленивыми.
     */
    private static boolean isStandardAttributesComponentTree(Object component, Tree tree, int depth)
    {
        if (component == null || depth > 20)
            return false;
        if (component instanceof StandardObjectsTreeComponent)
        {
            Object scene = Global.invoke(component, "getScene"); //$NON-NLS-1$
            for (Object nativeControl : AefFieldFocus.editorNativeControls(scene, component))
            {
                // LwtDtTreeView оборачивает SWT Composite в SwtLightControl.
                Object swtControl = nativeControl instanceof Control ? nativeControl
                    : Global.invoke(nativeControl, "getSwtControl"); //$NON-NLS-1$
                Control control = swtControl instanceof Control swt && !swt.isDisposed() ? swt : null;
                if (control != null)
                    for (Control current = tree; current != null; current = current.getParent())
                        if (current == control)
                            return true;
            }
            return false;
        }
        for (Object child : AefFieldFocus.childComponents(component))
            if (isStandardAttributesComponentTree(child, tree, depth + 1))
                return true;
        return false;
    }

    private static boolean containsStandardAttribute(Tree tree, TreeItem item)
    {
        Object data = item.getData();
        if (data != null && data.getClass().getName().contains("StandardAttribute")) //$NON-NLS-1$
            return true;
        EObject object = elementObject(tree, data);
        if (object != null && object.eClass().getName().contains("StandardAttribute")) //$NON-NLS-1$
            return true;
        for (TreeItem child : item.getItems())
            if (containsStandardAttribute(tree, child))
                return true;
        return false;
    }

    /** Не создаём колонки до появления первой строки ленивого дерева. */
    private static boolean hasClassifiableRow(Tree tree)
    {
        for (TreeItem item : tree.getItems())
            if (hasClassifiableRow(tree, item))
                return true;
        return false;
    }

    private static boolean hasClassifiableRow(Tree tree, TreeItem item)
    {
        Object data = item.getData();
        if (data != null && (elementObject(tree, data) != null
            || data.getClass().getName().contains("Attribute"))) //$NON-NLS-1$
            return true;
        for (TreeItem child : item.getItems())
            if (hasClassifiableRow(tree, child))
                return true;
        return false;
    }

    /** Перепроверяет тип дерева, когда ленивый viewer впервые отрисовал содержательную строку. */
    private static void installFormColumnsGuard(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (Boolean.TRUE.equals(tree.getData(FORM_COLUMNS_GUARD_MARKER)))
            return;
        tree.setData(FORM_COLUMNS_GUARD_MARKER, Boolean.TRUE);
        tree.addListener(SWT.PaintItem, event ->
        {
            if (Boolean.TRUE.equals(tree.getData(FORM_COLUMNS_CLASSIFIED_MARKER))
                || Boolean.TRUE.equals(tree.getData(FORM_COLUMNS_RECHECK_MARKER)))
                return;
            tree.setData(FORM_COLUMNS_RECHECK_MARKER, Boolean.TRUE);
            tree.getDisplay().asyncExec(() ->
            {
                if (tree.isDisposed())
                    return;
                tree.setData(FORM_COLUMNS_RECHECK_MARKER, null);
                installFormColumns(viewer);
                installChildCounts(viewer);
                installTypeColumn(viewer);
            });
        });
    }

    /**
     * Колонка «ФО» в дереве реквизитов вкладки «Данные» — число функциональных опций,
     * в состав которых входит реквизит (как на вкладке «Функц. опции», см.
     * {@code MdEditorFunctionalOptionsCountHook}). В дерево «Стандартные реквизиты» не
     * встраивается.
     */
    private static void installFunctionalOptionsPanel(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (!MdEditorAttributeMenuHook.isDataPageAttributesTree(tree))
            return;
        installFoColumnGuard(viewer);
        if (!hasClassifiableRow(tree) || isStandardAttributesTree(tree))
            return;
        DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
        if (editor == null)
            return;
        installFunctionalOptionsCountColumn(viewer, tree, editor);
        installIncludedOptionsList(viewer, tree, editor);
        // Фильтр — только там, где есть панель ФО: не над деревом «Стандартные реквизиты».
        installAttributesFilter(viewer);
    }

    /**
     * Под деревом реквизитов — список функциональных опций, в состав которых УЖЕ включён
     * выделенный элемент (или сам объект метаданных, если выделение не подходит — тот же
     * запасной вариант, что и у колонки «ФО», см. {@link #functionalOptionsTargetFor}). Без
     * фильтра (в оригинале на вкладке «Функц. опции» он есть, здесь не нужен). «Изменить»
     * открывает выбранную опцию; «Удалить» исключает текущий элемент из её состава (не удаляет
     * саму опцию). Контекстное меню и горячие клавиши (Свойства, Сфокусировать в Навигаторе,
     * Найти ссылки на объект и т.п.) — штатные объектные команды EDT, полученные регистрацией
     * списка как поставщика выделения страницы, а не переписанные вручную.
     */
    private static void installIncludedOptionsList(TreeViewer viewer, Tree tree, DtGranularEditor<?> editor)
    {
        if (Boolean.TRUE.equals(tree.getData(FO_PANEL_MARKER)))
            return;
        Composite parent = tree.getParent();
        if (parent == null || parent.isDisposed())
            return;
        Layout layout = parent.getLayout();
        if (!(layout instanceof GridLayout gridLayout))
        {
            tree.setData(FO_PANEL_MARKER, Boolean.TRUE);
            return;
        }
        tree.setData(FO_PANEL_MARKER, Boolean.TRUE);

        Sash sash = new Sash(parent, SWT.HORIZONTAL);
        sash.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, gridLayout.numColumns, 1));
        sash.setToolTipText(TooltipText.wrap(sash,
            "Перетащите, чтобы изменить высоту панели функциональных опций." //$NON-NLS-1$
                + Global.pluginSignForTooltip()));

        Composite panel = new Composite(parent, SWT.NONE);
        GridData panelData = new GridData(SWT.FILL, SWT.FILL, true, false, gridLayout.numColumns, 1);
        panelData.heightHint = loadFoPanelHeight();
        panel.setLayoutData(panelData);
        sash.addListener(SWT.Selection, event ->
        {
            if (event.detail == SWT.DRAG)
                return;
            int diff = event.y - sash.getBounds().y;
            int newHeight = Math.max(FO_PANEL_MIN_HEIGHT, Math.min(FO_PANEL_MAX_HEIGHT, panelData.heightHint - diff));
            if (newHeight == panelData.heightHint)
                return;
            panelData.heightHint = newHeight;
            saveFoPanelHeight(newHeight);
            parent.layout(true, true);
        });
        GridLayout panelLayout = new GridLayout(1, false);
        panelLayout.marginWidth = 0;
        panelLayout.marginHeight = 1;
        panelLayout.verticalSpacing = 2;
        panel.setLayout(panelLayout);

        Table table = new Table(panel, SWT.BORDER | SWT.V_SCROLL | SWT.MULTI);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        table.setHeaderVisible(false);
        ThemeAwareColors.applyGridLines(table);
        CopyCommandSupport.wireCopyOverride(table);
        table.addListener(SWT.MouseDoubleClick, event -> openSelectedFunctionalOption(editor, table, viewer));
        table.addListener(SWT.KeyDown, event ->
        {
            if (event.keyCode == SWT.DEL)
                unassignSelectedOption(editor, table, tree, viewer);
            else if ((event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR) && event.stateMask == 0)
                openSelectedFunctionalOption(editor, table, viewer);
        });
        installShowPropertiesHandlerOverride(table, editor);

        Composite header = new Composite(panel, SWT.NONE);
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout headerLayout = new GridLayout(4, false);
        headerLayout.marginWidth = 0;
        headerLayout.marginHeight = 0;
        header.setLayout(headerLayout);
        header.moveAbove(table);

        Label icon = new Label(header, SWT.NONE);
        icon.setImage(foSectionImage());

        Label title = new Label(header, SWT.NONE);
        title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        title.setToolTipText(TooltipText.wrap(title,
            "Функциональные опции, в состав которых уже включён выделенный в дереве элемент" //$NON-NLS-1$
                + " (или сам объект метаданных, если выделение не подходит)." //$NON-NLS-1$
                + Global.pluginSignForTooltip()));

        Button editButton = new Button(header, SWT.PUSH);
        editButton.setText("Изменить"); //$NON-NLS-1$
        editButton.setToolTipText(TooltipText.wrap(editButton,
            "Выбрать функциональные опции для текущего элемента." //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        editButton.addListener(SWT.Selection, event -> openFunctionalOptionsPicker(editor, tree, viewer, table));

        Button deleteButton = new Button(header, SWT.PUSH);
        deleteButton.setText("Удалить"); //$NON-NLS-1$
        deleteButton.setToolTipText(TooltipText.wrap(deleteButton,
            "Исключить выделенный в дереве элемент из состава выбранных функциональных опций" //$NON-NLS-1$
                + ". Клавиша Delete делает то же самое." //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        deleteButton.addListener(SWT.Selection, event -> unassignSelectedOption(editor, table, tree, viewer));

        installFoPanelObjectCommands(table, editor, tree, viewer);

        tree.setData(FO_PANEL_TABLE_KEY, table);
        tree.setData(FO_PANEL_TITLE_KEY, title);
        viewer.addSelectionChangedListener(event -> updateIncludedOptionsList(tree, viewer, editor));
        tree.addListener(SWT.FocusIn, event -> updateIncludedOptionsList(tree, viewer, editor));
        tree.addDisposeListener(event ->
        {
            if (!sash.isDisposed())
                sash.dispose();
            if (!panel.isDisposed())
                panel.dispose();
        });

        parent.layout(true, true);
        updateIncludedOptionsList(tree, viewer, editor);
    }

    /** Та же картинка, что у пункта меню «Функциональные опции» на этой же вкладке. */
    private static Image foSectionImage()
    {
        try
        {
            Image image = MdUiSharedImages.getImage(MdUiSharedImages.OBJS_FUNCTIONAL_OPTION);
            return image != null && !image.isDisposed() ? image : null;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    /**
     * Попытка получить контекстное меню «бесплатно» через {@code registerContextMenu} провалилась:
     * подтягивается меню общего охвата {@code popup:org.eclipse.ui.popup.any} (Групповая
     * разработка / Сравнить / Заменить на / Вывести список — команды для объектов конфигурации
     * вообще), а не то более узкое меню списка, что видно на скриншоте оригинала. Поэтому пункты
     * меню — вручную, но только те, для которых нашлось подтверждённое действие:
     * <ul>
     *   <li>«Перейти в редактор объекта» — открыть саму функциональную опцию;</li>
     *   <li>«Удалить» — исключить текущий элемент из её состава (саму опцию не удаляет);</li>
     *   <li>«Сфокусировать в Навигаторе» — {@link NavigatorReveal#revealAndActivateIfHidden},
     *       тот же путь, что и у штатной команды {@code com._1c.g5.v8.dt.ui.commands.focusNavigator}
     *       (см. {@code ProjectStructureViewHook});</li>
     *   <li>«Свойства» — панель «Свойства» по текущему выделению списка; Alt+Shift+Enter и
     *       пиктограмма — те же, что у штатной команды EDT {@code showProperties}.</li>
     * </ul>
     * «Добавить в расширение» и «Найти ссылки на объект» из оригинала не перенесены: не нашёл
     * подтверждённого id этих команд в разобранных бандлах, гадать не стал.
     */
    private static void installFoPanelObjectCommands(Table table, DtGranularEditor<?> editor, Tree tree,
        TreeViewer viewer)
    {
        Menu menu = new Menu(table);
        table.setMenu(menu);
        menu.addMenuListener(new MenuAdapter()
        {
            @Override
            public void menuShown(MenuEvent event)
            {
                for (MenuItem item : menu.getItems())
                    item.dispose();
                fillFoPanelMenu(menu, table, editor, tree, viewer);
            }
        });
    }

    private static void fillFoPanelMenu(Menu menu, Table table, DtGranularEditor<?> editor, Tree tree,
        TreeViewer viewer)
    {
        boolean hasSelection = table.getSelectionCount() > 0;

        MenuItem open = new MenuItem(menu, SWT.PUSH);
        open.setText("Перейти в редактор объекта"); //$NON-NLS-1$
        open.setEnabled(hasSelection);
        open.addListener(SWT.Selection, event -> openSelectedFunctionalOption(editor, table, viewer));

        MenuItem delete = new MenuItem(menu, SWT.PUSH);
        delete.setText("Удалить"); //$NON-NLS-1$
        delete.setEnabled(hasSelection);
        delete.addListener(SWT.Selection, event -> unassignSelectedOption(editor, table, tree, viewer));

        new MenuItem(menu, SWT.SEPARATOR);

        MenuItem reveal = new MenuItem(menu, SWT.PUSH);
        reveal.setText("Сфокусировать в Навигаторе"); //$NON-NLS-1$
        reveal.setEnabled(hasSelection);
        reveal.addListener(SWT.Selection, event -> revealSelectedOption(table));

        MenuItem properties = new MenuItem(menu, SWT.PUSH);
        // MenuItem.setAccelerator ничего не даёт для всплывающего (POP_UP) меню — таблицу
        // акселераторов Windows строит только Decorations.createAccelerators() и только для
        // пунктов, висящих на menuBar шелла (см. .tmp/bundles/swt-src/.../Decorations.java).
        // Подсказка клавиши — только текстом; саму клавишу обрабатывает не KeyDown (Alt+Enter —
        // WM_SYSKEYDOWN, который до фокусного контрола не доходит вовсе: перехватывается
        // диспетчером горячих клавиш Eclipse раньше — см. installShowPropertiesHandlerOverride),
        // а переопределение обработчика штатной команды showProperties.
        properties.setText("Свойства\tAlt+Shift+Enter"); //$NON-NLS-1$
        Image propertiesIcon = showPropertiesIcon();
        if (propertiesIcon != null)
            properties.setImage(propertiesIcon);
        properties.setEnabled(hasSelection);
        properties.addListener(SWT.Selection, event -> bringFoPanelPropertiesToFront(editor, table));
    }

    private static void revealSelectedOption(Table table)
    {
        TableItem[] selection = table.getSelection();
        if (selection.length > 0 && selection[0].getData() instanceof FunctionalOption option)
            NavigatorReveal.revealAndActivateIfHidden(option);
    }

    /**
     * Панель «Свойства» подписана на {@link ISelectionProvider}, зарегистрированный в
     * {@code editor.getSite()} при активации редактора, и не замечает подмену этого провайдера
     * на другой объект — только {@code setSelection} на уже отслеживаемом. Поэтому выделение
     * опции толкается в штатный провайдер страницы (как для «Глобальные команды», issue541),
     * а не через отдельный {@link ISelectionProvider} для таблицы ФО.
     */
    private static void bringFoPanelPropertiesToFront(DtGranularEditor<?> editor, Table table)
    {
        if (editor.getSite() == null)
            return;
        List<FunctionalOption> selected = new ArrayList<>();
        for (TableItem item : table.getSelection())
            if (item.getData() instanceof FunctionalOption option)
                selected.add(option);
        if (selected.isEmpty())
            return;
        ISelectionProvider provider = editor.getSite().getSelectionProvider();
        if (provider != null)
            provider.setSelection(new StructuredSelection(selected));
        IWorkbenchPage page = editor.getSite().getPage();
        if (page == null)
            return;
        IViewPart view = page.findView(PROPERTY_SHEET_VIEW_ID);
        if (view == null)
        {
            try
            {
                view = page.showView(PROPERTY_SHEET_VIEW_ID, null, IWorkbenchPage.VIEW_VISIBLE);
            }
            catch (PartInitException e)
            {
                Global.logError("MdEditorTreeFo", "showView PropertySheet", e); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
        }
        page.bringToTop(view);
    }

    /**
     * Alt+Shift+Enter — реальная привязка штатной команды EDT {@link #SHOW_PROPERTIES_COMMAND_ID}
     * (dt-ui: {@code M3+M2+CR}, т.е. Alt+Shift+Enter), а не наша клавиша: диспетчер горячих
     * клавиш Eclipse ({@code WorkbenchKeyboard}) перехватывает WM_SYSKEYDOWN и по совпадению с
     * этой привязкой вызывает ТЕКУЩИЙ обработчик команды раньше, чем событие вообще доходит до
     * {@code SWT.KeyDown} фокусного контрола (подтверждено безусловным логом: приходят только
     * KeyDown для самих Alt/Shift, Enter не долетает вовсе ни до таблицы, ни до display-фильтра).
     * Обойти это можно только тем же путём, каким сама EDT слушает эту клавишу — переопределить
     * обработчик команды локально для {@code editor.getSite()} на время фокуса в таблице ФО
     * ({@link IHandlerService#activateHandler}, тот же приём, что и для Ctrl+C в
     * {@code StacktracesViewInteractionHook.tryInstallCopy}). Вне фокуса таблицы обработчик
     * деактивируется — Alt+Shift+Enter в остальной части редактора продолжает работать штатно.
     */
    private static void installShowPropertiesHandlerOverride(Table table, DtGranularEditor<?> editor)
    {
        if (editor.getSite() == null)
            return;
        IHandlerService handlerService = editor.getSite().getService(IHandlerService.class);
        if (handlerService == null)
            return;
        IHandlerActivation[] activation = new IHandlerActivation[1];
        table.addListener(SWT.FocusIn, event -> activation[0] =
            handlerService.activateHandler(SHOW_PROPERTIES_COMMAND_ID, new AbstractHandler()
            {
                @Override
                public Object execute(ExecutionEvent event)
                {
                    bringFoPanelPropertiesToFront(editor, table);
                    return null;
                }
            }));
        table.addListener(SWT.FocusOut, event ->
        {
            if (activation[0] != null)
            {
                handlerService.deactivateHandler(activation[0]);
                activation[0] = null;
            }
        });
        table.addListener(SWT.Dispose, event ->
        {
            if (activation[0] != null)
                handlerService.deactivateHandler(activation[0]);
        });
    }

    private static Image showPropertiesIconCache;

    /**
     * Та же пиктограмма, что у штатной команды EDT {@link #SHOW_PROPERTIES_COMMAND_ID}
     * (Alt+Shift+Enter). Меню пересоздаётся при каждом показе ({@code menuShown}) — картинка
     * кэшируется статически один раз, а не через {@code ImageDescriptor.createImage()} на каждый
     * показ (иначе не освобождаемая утечка {@code Image}).
     */
    private static Image showPropertiesIcon()
    {
        if (showPropertiesIconCache != null)
            return !showPropertiesIconCache.isDisposed() ? showPropertiesIconCache : null;
        try
        {
            ICommandImageService imageService = PlatformUI.getWorkbench().getService(ICommandImageService.class);
            ImageDescriptor descriptor =
                imageService != null ? imageService.getImageDescriptor(SHOW_PROPERTIES_COMMAND_ID) : null;
            showPropertiesIconCache = descriptor != null ? descriptor.createImage() : null;
            return showPropertiesIconCache;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    private static void updateIncludedOptionsList(Tree tree, TreeViewer viewer, DtGranularEditor<?> editor)
    {
        if (tree.isDisposed())
            return;
        Label title = tree.getData(FO_PANEL_TITLE_KEY) instanceof Label l ? l : null;
        Table table = tree.getData(FO_PANEL_TABLE_KEY) instanceof Table t ? t : null;
        if (title == null || table == null || title.isDisposed() || table.isDisposed())
            return;
        MdObject target = resolveFunctionalOptionsTarget(viewer, editor);
        table.removeAll();
        if (target == null)
        {
            title.setText("Функциональные опции"); //$NON-NLS-1$
            return;
        }
        title.setText("Функциональные опции: " + foDisplayName(target)); //$NON-NLS-1$
        Configuration configuration = foConfigurationOf(editor);
        if (configuration == null)
            return;
        for (FunctionalOption option : configuration.getFunctionalOptions())
        {
            if (option == null || !option.getContent().contains(target))
                continue;
            TableItem item = new TableItem(table, SWT.NONE);
            item.setText(foDisplayName(option));
            item.setData(option);
        }
    }

    /**
     * Цель для колонки «ФО» и для списка внизу — общая: реквизит/табличная часть и т.п., если
     * выделен именно он, иначе сам объект метаданных. Одна и та же функция для обоих мест —
     * иначе число в колонке и состав списка разойдутся на строках-«не реквизитах».
     */
    private static MdObject functionalOptionsTargetFor(EObject object, DtGranularEditor<?> editor)
    {
        if (object instanceof MdObject member && MdEditorAttributeMenuHook.isDataMember(object))
            return member;
        return editor.getModel() instanceof MdObject owner ? owner : null;
    }

    /**
     * По выделению JFace-вьювера, не по сырому {@code Tree.getSelection()}: у этого дерева
     * (обёртка {@code DtTreeView}) нативное SWT-выделение при клике по строке не всегда успевает
     * обновиться к моменту срабатывания {@code SWT.Selection} — вьювер синхронизирован надёжнее
     * (тот же канал использует {@code KeepSelectionListener} рядом).
     */
    private static MdObject resolveFunctionalOptionsTarget(TreeViewer viewer, DtGranularEditor<?> editor)
    {
        Object selected = viewer.getStructuredSelection().getFirstElement();
        EObject resolved = selected != null ? elementObject(viewer.getTree(), selected) : null;
        return functionalOptionsTargetFor(resolved, editor);
    }

    /**
     * Открывает выбранную функциональную опцию и сразу выделяет в её «Составе» текущий элемент —
     * ту же строку, что активна в дереве реквизитов родительского окна.
     */
    private static void openSelectedFunctionalOption(DtGranularEditor<?> editor, Table table, TreeViewer viewer)
    {
        TableItem[] selection = table.getSelection();
        if (selection.length == 0 || !(selection[0].getData() instanceof FunctionalOption option))
            return;
        IWorkbenchPage page = editor.getSite() != null ? editor.getSite().getPage() : null;
        if (page == null)
            return;
        MdObject target = resolveFunctionalOptionsTarget(viewer, editor);
        IEditorPart opened;
        try
        {
            opened = new OpenHelper(page).openEditor(option);
        }
        catch (RuntimeException e)
        {
            Global.logError("MdEditorTreeFo", "openSelectedFunctionalOption", e); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (target != null && opened instanceof DtGranularEditor<?> foEditor)
            scheduleRevealInFunctionalOptionEditor(foEditor, target, 0);
    }

    private static void scheduleRevealInFunctionalOptionEditor(DtGranularEditor<?> foEditor, MdObject target,
        int attempt)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed() || attempt >= 40)
            return;
        display.timerExec(attempt == 0 ? 0 : 100, () ->
        {
            if (!revealInFunctionalOptionEditor(foEditor, target))
                scheduleRevealInFunctionalOptionEditor(foEditor, target, attempt + 1);
        });
    }

    /** «Состав» ({@code editors.functionalOption.pages.content}) — то же дерево, что у левой части вкладки «Функц. опции» объекта, только у самой опции. */
    private static boolean revealInFunctionalOptionEditor(DtGranularEditor<?> foEditor, MdObject target)
    {
        IFormPage page = findFormPage(foEditor, MdEditorTreeHook::isFunctionalOptionContentPage);
        if (page == null)
            return false;
        foEditor.setActivePage(page.getId());
        IFormPage active = foEditor.getActivePageInstance();
        if (!isFunctionalOptionContentPage(active))
            return false;
        Object root = Global.getField(active, "pageComponent"); //$NON-NLS-1$
        Object component = findFunctionalOptionContentComponent(root, 0);
        if (component == null)
            return false;
        try
        {
            return Global.invokeVoid(component, "setSelection", List.of(target)); //$NON-NLS-1$
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private static boolean isFunctionalOptionContentPage(IFormPage page)
    {
        if (page == null)
            return false;
        if ("editors.functionalOption.pages.content".equals(page.getId())) //$NON-NLS-1$
            return true;
        return page.getClass().getName().contains("FunctionalOptionEditorContentPage"); //$NON-NLS-1$
    }

    private static Object findFunctionalOptionContentComponent(Object component, int depth)
    {
        if (component == null || depth > 20)
            return null;
        if (component.getClass().getName().contains("FunctionalOptionEditorContentPageComponent")) //$NON-NLS-1$
            return component;
        for (Object child : AefFieldFocus.childComponents(component))
        {
            Object found = findFunctionalOptionContentComponent(child, depth + 1);
            if (found != null)
                return found;
        }
        return null;
    }

    private static IFormPage findFormPage(DtGranularEditor<?> editor, Predicate<IFormPage> match)
    {
        Object pagesObj = Global.getField(editor, "pages"); //$NON-NLS-1$
        if (!(pagesObj instanceof List<?> pages))
            return null;
        for (Object pageObj : pages)
            if (pageObj instanceof IFormPage page && match.test(page))
                return page;
        return null;
    }

    /** «Удалить» в панели — исключает текущий элемент из состава опции, саму опцию не трогает. */
    /** «Удалить» и клавиша Delete — исключают ВСЕ выделенные опции из состава текущего элемента. */
    private static void unassignSelectedOption(DtGranularEditor<?> editor, Table table, Tree tree,
        TreeViewer viewer)
    {
        TableItem[] selection = table.getSelection();
        if (selection.length == 0)
            return;
        List<FunctionalOption> toRemove = new ArrayList<>();
        for (TableItem item : selection)
            if (item.getData() instanceof FunctionalOption option)
                toRemove.add(option);
        if (toRemove.isEmpty())
            return;
        MdObject target = resolveFunctionalOptionsTarget(viewer, editor);
        if (target == null)
            return;
        IBmEditingContext editingContext = editor.getEditingContext();
        if (editingContext == null)
            return;
        try
        {
            editingContext.execute(new AbstractBmTask<Void>("Комфорт: функциональная опция") //$NON-NLS-1$
            {
                @Override
                public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    if (!(transaction.toTransactionObject(target) instanceof MdObject txTarget))
                        return null;
                    for (FunctionalOption option : toRemove)
                    {
                        if (transaction.toTransactionObject(option) instanceof FunctionalOption txOption)
                            txOption.getContent().remove(txTarget);
                    }
                    return null;
                }
            });
        }
        catch (RuntimeException e)
        {
            Global.logError("MdEditorTreeFo", "unassignSelectedOption", e); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        updateIncludedOptionsList(tree, viewer, editor);
        refreshFunctionalOptionsCount(tree, viewer, editor);
    }

    /**
     * «Изменить» в панели — тот же штатный диалог EDT «Выбор объектов»
     * ({@link ListItemSelectionDialog}), что и в панели «Свойства» для функциональных опций (см.
     * javadoc {@link ListItemSelectionDialogFilterHook}): фильтр с историей, подсветка совпадений
     * и тулбар «отметить все / снять все» достаются бесплатно — тот хук патчит любой показанный
     * экземпляр этого класса, отдельно ничего строить не нужно. Пометки — функциональные опции,
     * в состав которых уже входит текущий элемент; изменения после «ОК» — одной BM-транзакцией.
     */
    private static void openFunctionalOptionsPicker(DtGranularEditor<?> editor, Tree tree, TreeViewer viewer,
        Table panelTable)
    {
        MdObject target = resolveFunctionalOptionsTarget(viewer, editor);
        if (target == null)
            return;
        Configuration configuration = foConfigurationOf(editor);
        if (configuration == null)
            return;
        List<FunctionalOption> options = new ArrayList<>(configuration.getFunctionalOptions());
        options.sort(Comparator.comparing(MdEditorTreeHook::foDisplayName, String.CASE_INSENSITIVE_ORDER));
        List<FunctionalOption> initiallyChecked = new ArrayList<>();
        for (FunctionalOption option : options)
            if (option.getContent().contains(target))
                initiallyChecked.add(option);
        TableItem[] panelSelection = panelTable.getSelection();
        FunctionalOption activeInParent = panelSelection.length > 0
            && panelSelection[0].getData() instanceof FunctionalOption selected ? selected : null;

        ILabelProvider labelProvider = new LabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return element instanceof FunctionalOption option ? foDisplayName(option) : super.getText(element);
            }
        };
        ListItemSelectionDialog dialog = new ListItemSelectionDialog(tree.getShell(), options,
            new StructuredSelection(initiallyChecked), labelProvider, ArrayContentProvider.getInstance(),
            "Выбор объектов", true, true) //$NON-NLS-1$
        {
            @Override
            protected IDialogSettings getDialogBoundsSettings()
            {
                return foPickerDialogSettings();
            }

            @Override
            protected int getDialogBoundsStrategy()
            {
                return DIALOG_PERSISTSIZE | DIALOG_PERSISTLOCATION;
            }

            @Override
            protected Control createDialogArea(Composite parent)
            {
                Control area = super.createDialogArea(parent);
                if (activeInParent != null && elementsTableViewer != null)
                    elementsTableViewer.setSelection(new StructuredSelection(activeInParent), false);
                return area;
            }
        };
        if (dialog.open() != Window.OK)
            return;
        Set<FunctionalOption> checked = new HashSet<>();
        for (Object element : dialog.getResult())
            if (element instanceof FunctionalOption option)
                checked.add(option);

        List<FunctionalOption> toAdd = new ArrayList<>();
        List<FunctionalOption> toRemove = new ArrayList<>();
        for (FunctionalOption option : options)
        {
            boolean was = initiallyChecked.contains(option);
            boolean now = checked.contains(option);
            if (now && !was)
                toAdd.add(option);
            else if (!now && was)
                toRemove.add(option);
        }
        if (toAdd.isEmpty() && toRemove.isEmpty())
            return;

        IBmEditingContext editingContext = editor.getEditingContext();
        if (editingContext == null)
            return;
        try
        {
            editingContext.execute(new AbstractBmTask<Void>("Комфорт: функциональные опции") //$NON-NLS-1$
            {
                @Override
                public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    if (!(transaction.toTransactionObject(target) instanceof MdObject txTarget))
                        return null;
                    for (FunctionalOption option : toAdd)
                    {
                        if (transaction.toTransactionObject(option) instanceof FunctionalOption txOption
                            && !txOption.getContent().contains(txTarget))
                            txOption.getContent().add(txTarget);
                    }
                    for (FunctionalOption option : toRemove)
                    {
                        if (transaction.toTransactionObject(option) instanceof FunctionalOption txOption)
                            txOption.getContent().remove(txTarget);
                    }
                    return null;
                }
            });
        }
        catch (RuntimeException e)
        {
            Global.logError("MdEditorTreeFo", "openFunctionalOptionsPicker", e); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        updateIncludedOptionsList(tree, viewer, editor);
        refreshFunctionalOptionsCount(tree, viewer, editor);
    }

    private static String foDisplayName(EObject object)
    {
        Object nameRu = Global.invoke(object, "getNameRu"); //$NON-NLS-1$
        if (nameRu instanceof String ru && !ru.isBlank())
            return ru;
        Object name = Global.invoke(object, "getName"); //$NON-NLS-1$
        return name instanceof String text && !text.isBlank() ? text : object.eClass().getName();
    }

    /** Перепроверяет тип дерева, когда ленивый viewer впервые отрисовал содержательную строку. */
    private static void installFoColumnGuard(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (Boolean.TRUE.equals(tree.getData(FO_PANEL_GUARD_MARKER)))
            return;
        tree.setData(FO_PANEL_GUARD_MARKER, Boolean.TRUE);
        tree.addListener(SWT.PaintItem, event ->
        {
            if (Boolean.TRUE.equals(tree.getData(FO_COUNT_COLUMN_MARKER))
                || Boolean.TRUE.equals(tree.getData(FO_PANEL_RECHECK_MARKER)))
                return;
            tree.setData(FO_PANEL_RECHECK_MARKER, Boolean.TRUE);
            tree.getDisplay().asyncExec(() ->
            {
                if (tree.isDisposed())
                    return;
                tree.setData(FO_PANEL_RECHECK_MARKER, null);
                installFunctionalOptionsPanel(viewer);
            });
        });
    }

    /** Колонка «ФО» — число функциональных опций, в состав которых входит реквизит. */
    private static void installFunctionalOptionsCountColumn(TreeViewer viewer, Tree tree,
        DtGranularEditor<?> editor)
    {
        if (Boolean.TRUE.equals(tree.getData(FO_COUNT_COLUMN_MARKER)))
            return;
        tree.setData(FO_COUNT_COLUMN_MARKER, Boolean.TRUE);
        TreeColumn name = tree.getColumnCount() == 0 ? new TreeColumn(tree, SWT.LEFT) : tree.getColumn(0);
        setFixedColumnWidth(tree, name, AttributesColumnWidthStore.loadName(tree));
        installNameColumnWidthPersistence(name);

        TreeViewerColumn column = new TreeViewerColumn(viewer, SWT.RIGHT,
            tree.getColumnCount() > 1 && Boolean.TRUE.equals(tree.getColumn(1).getData(TYPE_COLUMN_MARKER))
                ? 2 : 1);
        TreeColumn swtColumn = column.getColumn();
        swtColumn.setData(FO_COUNT_COLUMN_MARKER, Boolean.TRUE);
//        swtColumn.setText("ФО"); //$NON-NLS-1$
        swtColumn.setImage(foSectionImage());
        swtColumn.setToolTipText(TooltipText.wrap(tree,
            "Число функциональных опций, в состав которых входит свойство данных, либо сам объект." //$NON-NLS-1$
                + " Опции редактируются в таблице снизу." //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        setFixedColumnWidth(tree, swtColumn, ColumnWidthFit.headerIconColumnWidth());
        swtColumn.setResizable(false);
        swtColumn.setMoveable(false);
        ColumnVisibilityMenu.forTree(tree, "MdAttributes").refreshOnShow(() -> viewer.refresh()) //$NON-NLS-1$
            .add(swtColumn, "functionalOptions", "Функциональные опции"); //$NON-NLS-1$ //$NON-NLS-2$
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public void update(ViewerCell cell)
            {
                if (!ColumnVisibilityMenu.isHidden(cell))
                    super.update(cell);
            }

            @Override
            public String getText(Object element)
            {
                Integer count = functionalOptionsCountFor(tree, editor, element);
                return count == null ? "" : count.toString(); //$NON-NLS-1$
            }

            @Override
            public Color getForeground(Object element)
            {
                Integer count = functionalOptionsCountFor(tree, editor, element);
                return count != null && count.intValue() == 0
                    ? tree.getDisplay().getSystemColor(SWT.COLOR_DARK_GRAY) : null;
            }
        });
        tree.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(tree);
        disableNativeColumnStretch(tree);
        ColumnVisibilityMenu.onVisibilityChanged(swtColumn, visible -> {
            if (visible)
                refreshFunctionalOptionsCount(tree, viewer, editor);
            else if (tree.getData(FO_COUNT_JOB_KEY) instanceof Job previous)
                previous.cancel();
        });
        tree.addListener(SWT.FocusIn, event -> refreshFunctionalOptionsCount(tree, viewer, editor));
        refreshFunctionalOptionsCount(tree, viewer, editor);
    }

    /** Как {@code MdEditorFunctionalOptionsCountHook.countForElement} — та же цель, что у панели. */
    private static Integer functionalOptionsCountFor(Tree tree, DtGranularEditor<?> editor, Object element)
    {
        EObject object = elementObject(tree, element);
        MdObject target = functionalOptionsTargetFor(object, editor);
        return target == null ? null : functionalOptionsCount(tree, target);
    }

    /** Как в {@code MdEditorFunctionalOptionsCountHook}: счёт в фоне, применение — через asyncExec. */
    private static void refreshFunctionalOptionsCount(Tree tree, TreeViewer viewer, DtGranularEditor<?> editor)
    {
        if (tree.isDisposed())
            return;
        for (TreeColumn column : tree.getColumns())
            if (Boolean.TRUE.equals(column.getData(FO_COUNT_COLUMN_MARKER))
                && ColumnVisibilityMenu.isHidden(column))
                return;
        if (tree.getData(FO_COUNT_JOB_KEY) instanceof Job previous)
            previous.cancel();
        Configuration configuration = foConfigurationOf(editor);
        Job job = new Job("Комфорт: число функциональных опций") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                if (monitor.isCanceled())
                    return Status.CANCEL_STATUS;
                Map<EObject, Integer> counts = computeFunctionalOptionsCounts(configuration, monitor);
                Display display = Display.getDefault();
                if (display == null || display.isDisposed())
                    return Status.CANCEL_STATUS;
                display.asyncExec(() ->
                {
                    if (monitor.isCanceled() || tree.isDisposed())
                        return;
                    tree.setData(FO_COUNT_INDEX_KEY, counts);
                    if (!viewer.getTree().isDisposed())
                        viewer.refresh();
                });
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.setPriority(Job.DECORATE);
        tree.setData(FO_COUNT_JOB_KEY, job);
        job.schedule();
    }

    private static Map<EObject, Integer> computeFunctionalOptionsCounts(Configuration configuration,
        IProgressMonitor monitor)
    {
        Map<EObject, Integer> counts = new HashMap<>();
        if (configuration != null)
        {
            for (FunctionalOption option : configuration.getFunctionalOptions())
            {
                if (monitor.isCanceled())
                    break;
                if (option == null)
                    continue;
                for (MdObject item : option.getContent())
                {
                    if (monitor.isCanceled())
                        return counts;
                    if (item != null)
                        counts.merge(item, Integer.valueOf(1), Integer::sum);
                }
            }
        }
        return counts;
    }

    private static Integer functionalOptionsCount(Tree tree, EObject object)
    {
        if (!(tree.getData(FO_COUNT_INDEX_KEY) instanceof Map<?, ?> map))
            return null;
        Object value = map.get(object);
        return value instanceof Integer count ? count : Integer.valueOf(0);
    }

    private static Configuration foConfigurationOf(DtGranularEditor<?> editor)
    {
        EObject model = editor != null ? editor.getModel() : null;
        for (EObject current = model; current != null; current = current.eContainer())
        {
            if (current instanceof Configuration configuration)
                return configuration;
        }
        if (!(model instanceof MdObject mdObject))
            return null;
        IV8ProjectManager projectManager =
            (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        if (projectManager == null)
            return null;
        IV8Project project = projectManager.getProject(mdObject);
        if (project instanceof IConfigurationProject configurationProject)
            return configurationProject.getConfiguration();
        Object configuration = Global.invoke(project, "getConfiguration"); //$NON-NLS-1$
        return configuration instanceof Configuration conf ? conf : null;
    }

    private static IDialogSettings foPickerDialogSettings()
    {
        IDialogSettings top = Activator.getDefault().getDialogSettings();
        IDialogSettings section = top.getSection(FO_PICKER_SETTINGS_SECTION);
        if (section == null)
            section = top.addNewSection(FO_PICKER_SETTINGS_SECTION);
        return section;
    }

    private static IDialogSettings foPanelSettings()
    {
        IDialogSettings top = Activator.getDefault().getDialogSettings();
        IDialogSettings section = top.getSection(FO_PANEL_SETTINGS_SECTION);
        if (section == null)
            section = top.addNewSection(FO_PANEL_SETTINGS_SECTION);
        return section;
    }

    private static int loadFoPanelHeight()
    {
        String stored = foPanelSettings().get(FO_PANEL_HEIGHT_KEY);
        if (stored == null)
            return FO_PANEL_HEIGHT;
        try
        {
            return Math.max(FO_PANEL_MIN_HEIGHT, Math.min(FO_PANEL_MAX_HEIGHT, Integer.parseInt(stored)));
        }
        catch (NumberFormatException e)
        {
            return FO_PANEL_HEIGHT;
        }
    }

    private static void saveFoPanelHeight(int height)
    {
        foPanelSettings().put(FO_PANEL_HEIGHT_KEY, height);
    }

    private static void removeFormColumns(Tree tree)
    {
        for (TreeColumn column : tree.getColumns())
            if (Boolean.TRUE.equals(column.getData(FORM_COLUMN_MARKER))
                || Boolean.TRUE.equals(column.getData(FORM_NAME_COLUMN_MARKER)))
                column.dispose();
        tree.setData(FORM_COLUMNS_KEY, null);
        tree.setData(FORM_COLUMNS_SIGNATURE_KEY, null);
        tree.setHeaderVisible(false);
    }

    private static List<FormColumn> mainForms(EObject owner)
    {
        List<FormColumn> result = new ArrayList<>();
        Set<String> seenForms = new LinkedHashSet<>();
        for (EStructuralFeature feature : owner.eClass().getEAllStructuralFeatures())
        {
            String name = feature.getName();
            if (!(feature instanceof EReference) || feature.isMany() || name == null
                || !name.startsWith("default") || !name.endsWith("Form")) //$NON-NLS-1$ //$NON-NLS-2$
                continue;
            Object value = owner.eGet(feature, true);
            if (value instanceof BasicForm basicForm)
            {
                String formKey = objectKey(basicForm);
                if (formKey != null && !seenForms.add(formKey))
                {
                    continue;
                }
                FormColumn column = FormColumn.create(feature, basicForm);
                if (column != null)
                    result.add(column);
            }
        }
        return result;
    }

    private static String formColumnsSignature(List<FormColumn> forms)
    {
        StringBuilder result = new StringBuilder();
        for (FormColumn form : forms)
            result.append(form.feature.getName()).append('=').append(EcoreUtil.getURI(form.basicForm))
                .append(';');
        return result.toString();
    }

    private static void installModelAddObserver(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        DtGranularEditor<?> editor = MdEditorAttributeMenuHook.editorOf(tree);
        EObject owner = editor != null ? editor.getModel() : null;
        if (owner == null)
            return;
        if (tree.getData(MODEL_ADD_OBSERVER_KEY) instanceof ModelAddObserver existing)
        {
            if (MdEditorAttributeMenuHook.sameObject(existing.owner, owner))
                return;
            existing.dispose();
        }
        ModelAddObserver observer = new ModelAddObserver(owner, viewer);
        owner.eAdapters().add(observer);
        tree.setData(MODEL_ADD_OBSERVER_KEY, observer);
        tree.addDisposeListener(event -> observer.dispose());
    }

    private static void installFormColumnDoubleClick(Tree tree)
    {
        if (Boolean.TRUE.equals(tree.getData(FORM_COLUMN_DOUBLE_CLICK_MARKER)))
            return;
        tree.addListener(SWT.MouseDoubleClick, event ->
        {
            if (!(tree.getData(FORM_COLUMNS_KEY) instanceof List<?> raw))
                return;
            TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
            EObject object = row != null ? elementObject(tree, row.getData()) : null;
            int clickedColumn = FormTreeInteraction.columnAtX(tree, event.x);
            if (row == null || object == null)
                return;
            for (Object value : raw)
            {
                if (!(value instanceof FormColumn form) || form.column == null
                    || form.column.isDisposed())
                    continue;
                int index = tree.indexOf(form.column);
                if (index < 0 || clickedColumn != index)
                    continue;
                IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
                IWorkbenchPage page = window != null ? window.getActivePage() : null;
                if (page != null)
                    FormEditorHook.openFormAttributeAndGoTo(page, form.basicForm, object);
                return;
            }
        });
        tree.setData(FORM_COLUMN_DOUBLE_CLICK_MARKER, Boolean.TRUE);
    }

    private static final String PROCESSOR_ATTRIBUTE_EDITOR = "tormozit.processorAttributeEditor"; //$NON-NLS-1$

    /**
     * Редактор объекта использует тот же {@code DtTreeView}, что и навигатор, но не подключает
     * {@code NavigatorDropAssistant}. Берём его экземпляр из Guice-инжектора EDT: в нём уже
     * находятся штатные сервисы копирования и разрешения целевой коллекции.
     */
    private static void installAttributeDrop(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (Boolean.TRUE.equals(tree.getData(DROP_MARKER)))
            return;
        DropTarget target = ensureDropTarget(tree);
        if (target == null)
            return;
        ensureLocalSelectionTransfer(target);
        if (tree.getData(PROCESSOR_ATTRIBUTE_EDITOR) != null)
        {
            Transfer[] transfers = target.getTransfer();
            Transfer[] extended = Arrays.copyOf(transfers, transfers.length + 1);
            extended[transfers.length] = FormElementTransfer.getInstance();
            target.setTransfer(extended);
        }
        target.addDropListener(new DropTargetAdapter()
        {
            @Override
            public void dragEnter(DropTargetEvent event)
            {
                updateDropDetail(event, tree);
            }

            @Override
            public void dragOperationChanged(DropTargetEvent event)
            {
                updateDropDetail(event, tree);
            }

            @Override
            public void dragOver(DropTargetEvent event)
            {
                updateDropDetail(event, tree);
            }

            @Override
            public void dropAccept(DropTargetEvent event)
            {
                updateDropDetail(event, tree);
            }

            @Override
            public void drop(DropTargetEvent event)
            {
                if (FormDataProcessorAttributeTransfer.isFormDrop(event))
                {
                    if (tree.getData(PROCESSOR_ATTRIBUTE_EDITOR) instanceof DtGranularEditor<?> editor)
                    {
                        Set<String> before = visibleObjects(tree);
                        if (FormDataProcessorAttributeTransfer.dropOnProcessor(event, editor))
                            selectAddedObject(viewer, before, 0);
                    }
                    return;
                }
                // SWT на Windows оставляет MOVE даже при Ctrl в некоторых внутренних деревьях
                // EDT. Перед передачей штатному assistant ещё раз берём фактическое состояние
                // клавиши, чтобы handleDrop получил именно выбранную пользователем операцию.
                updateDropDetail(event, tree);
                EObject targetObject = dropTargetObject(tree, event);
                Object assistant = navigatorDropAssistant();
                if (targetObject == null || assistant == null
                    || !(event.data instanceof TreeSelection source))
                    return;
                pendingSelectionViewer = viewer;
                Set<String> before = visibleObjects(tree);
                try
                {
                    Method handleDrop = assistant.getClass().getMethod("handleDrop", //$NON-NLS-1$
                        Class.forName("org.eclipse.ui.navigator.CommonDropAdapter"), //$NON-NLS-1$
                        DropTargetEvent.class, Object.class);
                    handleDrop.invoke(assistant, null, event, targetObject);
                    selectAddedObject(viewer, before, 0);
                }
                catch (ReflectiveOperationException e)
                {
                    // штатный assistant недоступен — перетаскивание не выполняется
                }
            }
        });
        tree.setData(DROP_MARKER, Boolean.TRUE);
    }

    /** Редактор сам не создаёт {@link DragSource}, поэтому перетаскивание из него не начинается. */
    private static void installAttributeDrag(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (Boolean.TRUE.equals(tree.getData(DRAG_MARKER)))
            return;
        DragSource source = ensureDragSource(tree);
        if (source == null)
            return;
        ensureLocalSelectionTransfer(source);
        source.addDragListener(new DragSourceAdapter()
        {
            @Override
            public void dragStart(DragSourceEvent event)
            {
                TreeSelection selection = metadataSelection(tree);
                event.doit = !selection.isEmpty();
                if (!event.doit)
                    return;
                pendingSelectionViewer = viewer;
                LocalSelectionTransfer.getTransfer().setSelection(selection);
            }

            @Override
            public void dragSetData(DragSourceEvent event)
            {
                if (LocalSelectionTransfer.getTransfer().isSupportedType(event.dataType))
                    event.data = LocalSelectionTransfer.getTransfer().getSelection();
            }

            @Override
            public void dragFinished(DragSourceEvent event)
            {
                LocalSelectionTransfer.getTransfer().setSelection(null);
            }
        });
        tree.setData(DRAG_MARKER, Boolean.TRUE);
    }

    private static TreeSelection metadataSelection(Tree tree)
    {
        List<TreePath> paths = new ArrayList<>();
        for (TreeItem item : tree.getSelection())
        {
            EObject object = elementObject(tree, item.getData());
            if (object != null)
                paths.add(new TreePath(new Object[] { object }));
        }
        return paths.isEmpty() ? TreeSelection.EMPTY
            : new TreeSelection(paths.toArray(new TreePath[0]));
    }

    private static void updateDropDetail(DropTargetEvent event, Tree tree)
    {
        if (FormDataProcessorAttributeTransfer.isFormDrop(event))
        {
            FormDataProcessorAttributeTransfer.updateProcessorDrop(event,
                tree.getData(PROCESSOR_ATTRIBUTE_EDITOR) instanceof DtGranularEditor<?>);
            return;
        }
        Object source = LocalSelectionTransfer.getTransfer().getSelection();
        EObject target = dropTargetObject(tree, event);
        if (!(source instanceof TreeSelection selection) || target == null)
        {
            event.detail = DND.DROP_NONE;
            return;
        }
        preferLocalSelectionDataType(event);
        boolean canMove = canMove(selection, target);
        boolean ctrl = KeyStateProbe.isCtrlPressed();
        if (ctrl && (event.operations & DND.DROP_COPY) != 0)
            event.detail = DND.DROP_COPY;
        else if (event.detail == DND.DROP_MOVE && canMove)
            event.detail = DND.DROP_MOVE;
        else if (event.detail == DND.DROP_COPY && (event.operations & DND.DROP_COPY) != 0)
            event.detail = DND.DROP_COPY;
        else if (canMove && (event.operations & DND.DROP_MOVE) != 0)
            event.detail = DND.DROP_MOVE;
        else
            event.detail = (event.operations & DND.DROP_COPY) != 0 ? DND.DROP_COPY : DND.DROP_NONE;
    }

    private static boolean canMove(TreeSelection selection, EObject target)
    {
        if (selection.size() != 1 || selection.getFirstElement() == null)
            return false;
        Object value = selection.getFirstElement();
        if (!(value instanceof EObject source) || source.eContainer() == null
            || target.eContainer() == null)
            return false;
        return MdEditorAttributeMenuHook.sameObject(source.eContainer(), target.eContainer())
            && source.eContainingFeature() == target.eContainingFeature();
    }

    private static EObject dropTargetObject(Tree tree, DropTargetEvent event)
    {
        TreeItem item = tree.getItem(tree.toControl(event.x, event.y));
        return item == null ? null : elementObject(tree, item.getData());
    }

    private static EObject elementObject(Tree tree, Object element)
    {
        EObject mapped = MdEditorAttributeMenuHook.mapViewModelToEObject(tree, element);
        return mapped != null ? mapped : NavigatorElementModels.resolveEObject(element);
    }

    private static Object navigatorDropAssistant()
    {
        try
        {
            org.osgi.framework.Bundle bundle = Platform.getBundle(NAVIGATOR_UI_BUNDLE);
            if (bundle == null)
                return null;
            Class<?> pluginClass = bundle.loadClass("com._1c.g5.v8.dt.navigator.ui.NavigatorUiPlugin"); //$NON-NLS-1$
            Object plugin = pluginClass.getMethod("getDefault").invoke(null); //$NON-NLS-1$
            Object injector = pluginClass.getMethod("getInjector").invoke(plugin); //$NON-NLS-1$
            Class<?> assistantClass = bundle.loadClass(NAVIGATOR_DROP_ASSISTANT);
            return injector instanceof com.google.inject.Injector guice
                ? guice.getInstance(assistantClass) : null;
        }
        catch (ReflectiveOperationException e)
        {
            return null;
        }
    }

    private static DropTarget ensureDropTarget(Tree tree)
    {
        Object existing = tree.getData(DND.DROP_TARGET_KEY);
        if (existing instanceof DropTarget target)
            return target;
        try
        {
            return new DropTarget(tree, DND.DROP_COPY | DND.DROP_MOVE | DND.DROP_DEFAULT);
        }
        catch (RuntimeException | SWTError e)
        {
            return null;
        }
    }

    private static DragSource ensureDragSource(Tree tree)
    {
        Object existing = tree.getData(DND.DRAG_SOURCE_KEY);
        if (existing instanceof DragSource source)
            return source;
        try
        {
            return new DragSource(tree, DND.DROP_COPY | DND.DROP_MOVE);
        }
        catch (RuntimeException | SWTError e)
        {
            return null;
        }
    }

    private static void ensureLocalSelectionTransfer(DropTarget target)
    {
        Transfer local = LocalSelectionTransfer.getTransfer();
        Transfer[] current = target.getTransfer();
        if (current != null)
        {
            for (Transfer transfer : current)
                if (transfer == local)
                    return;
            Transfer[] expanded = new Transfer[current.length + 1];
            System.arraycopy(current, 0, expanded, 0, current.length);
            expanded[current.length] = local;
            target.setTransfer(expanded);
        }
        else
            target.setTransfer(new Transfer[] { local });
    }

    private static void ensureLocalSelectionTransfer(DragSource source)
    {
        Transfer local = LocalSelectionTransfer.getTransfer();
        Transfer[] current = source.getTransfer();
        if (current != null)
        {
            for (Transfer transfer : current)
                if (transfer == local)
                    return;
            Transfer[] expanded = new Transfer[current.length + 1];
            System.arraycopy(current, 0, expanded, 0, current.length);
            expanded[current.length] = local;
            source.setTransfer(expanded);
        }
        else
            source.setTransfer(new Transfer[] { local });
    }

    private static void preferLocalSelectionDataType(DropTargetEvent event)
    {
        Transfer local = LocalSelectionTransfer.getTransfer();
        if (event.currentDataType != null && local.isSupportedType(event.currentDataType))
            return;
        if (event.dataTypes == null)
            return;
        for (TransferData type : event.dataTypes)
            if (local.isSupportedType(type))
            {
                event.currentDataType = type;
                return;
            }
    }

    private static Set<String> visibleObjects(Tree tree)
    {
        Set<String> result = new java.util.HashSet<>();
        collectVisibleObjects(tree, tree.getItems(), result);
        return result;
    }

    private static void collectVisibleObjects(Tree tree, TreeItem[] items, Set<String> result)
    {
        for (TreeItem item : items)
        {
            String key = objectKey(elementObject(tree, item.getData()));
            if (key != null)
                result.add(key);
            collectVisibleObjects(tree, item.getItems(), result);
        }
    }

    private static void selectAddedObject(TreeViewer viewer, Set<String> before, int attempt)
    {
        Display display = viewer.getTree().getDisplay();
        display.timerExec(attempt == 0 ? 100 : 250, () ->
        {
            try
            {
                Tree tree = viewer.getTree();
                if (tree.isDisposed())
                    return;
                TreeItem[] added = findAddedItems(tree, tree.getItems(), before);
                if (added.length > 0)
                {
                    Object[] elements = new Object[added.length];
                    for (int i = 0; i < added.length; i++)
                        elements[i] = added[i].getData();
                    viewer.setSelection(new StructuredSelection(elements), true);
                    tree.showSelection();
                    return;
                }
                if (attempt < 8)
                    selectAddedObject(viewer, before, attempt + 1);
            }
            catch (RuntimeException e)
            {
            }
        });
    }

    /** Ctrl+V обрабатывает штатная команда после фильтра; снимок дерева берём до неё. */
    private static void watchPaste(org.eclipse.swt.widgets.Event event)
    {
        if ((event.stateMask & SWT.CTRL) == 0 || (event.keyCode != 'v' && event.keyCode != 'V'))
            return;
        watchPasteOnFocus(event.display != null ? event.display.getFocusControl() : null);
    }

    /** Контекстное меню EDT вызывает Paste напрямую, минуя ожидаемый нами {@code SWT.KeyDown}. */
    private static void watchPasteMenu(org.eclipse.swt.widgets.Event event)
    {
        if (!(event.widget instanceof MenuItem item) || !"Вставить".equals(plainMenuText(item))) //$NON-NLS-1$
            return;
        watchPasteOnFocus(event.display != null ? event.display.getFocusControl() : null);
    }

    private static String plainMenuText(MenuItem item)
    {
        String text = item.getText();
        int tab = text.indexOf('\t');
        return tab >= 0 ? text.substring(0, tab) : text;
    }

    private static void watchPasteOnFocus(Control focus)
    {
        if (!(focus instanceof Tree tree))
            return;
        TreeViewer viewer = viewerOf(tree);
        if (viewer != null)
        {
            pendingSelectionViewer = viewer;
            selectAddedObject(viewer, visibleObjects(tree), 0);
        }
    }

    private static void selectCopiedObjects(List<EObject> objects, int attempt)
    {
        TreeViewer viewer = focusedViewer();
        if (viewer == null)
            viewer = pendingSelectionViewer;
        if (viewer != null && selectObjects(viewer, objects))
        {
            pendingSelectionViewer = null;
            return;
        }
        if (attempt < 20)
            Display.getDefault().timerExec(150, () -> selectCopiedObjects(objects, attempt + 1));
    }

    private static TreeViewer focusedViewer()
    {
        Control focus = Display.getDefault().getFocusControl();
        return focus instanceof Tree tree ? viewerOf(tree) : null;
    }

    private static boolean selectObjects(TreeViewer viewer, List<EObject> objects)
    {
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed())
            return false;
        if (viewer instanceof CommonViewer)
        {
            viewer.setSelection(new StructuredSelection(objects), true);
            if (tree.getSelectionCount() == objects.size())
            {
                tree.showSelection();
                return true;
            }
        }
        List<Object> rows = new ArrayList<>();
        collectObjectRows(tree, tree.getItems(), objects, rows);
        if (rows.size() != objects.size())
            return false;
        viewer.setSelection(new StructuredSelection(rows), true);
        tree.showSelection();
        return tree.getSelectionCount() == rows.size();
    }

    private static void collectObjectRows(Tree tree, TreeItem[] items, List<EObject> objects,
        List<Object> rows)
    {
        for (TreeItem item : items)
        {
            EObject rowObject = elementObject(tree, item.getData());
            for (EObject object : objects)
                if (MdEditorAttributeMenuHook.sameObject(rowObject, object))
                {
                    rows.add(item.getData());
                    break;
                }
            collectObjectRows(tree, item.getItems(), objects, rows);
        }
    }

    private static TreeViewer viewerOf(Tree tree)
    {
        for (Control control = tree; control != null; control = control.getParent())
            if (control.getData(DT_TREE_VIEWER_KEY) instanceof TreeViewer viewer)
                return viewer;
        if (!PlatformUI.isWorkbenchRunning())
            return null;
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
            for (IWorkbenchPage page : window.getPages())
                for (IViewReference reference : page.getViewReferences())
                {
                    IViewPart view = reference.getView(false);
                    Object commonViewer = view != null ? Global.invoke(view, "getCommonViewer") : null; //$NON-NLS-1$
                    if (commonViewer instanceof CommonViewer viewer && viewer.getTree() == tree)
                        return viewer;
                }
        return null;
    }

    private static String objectKey(EObject object)
    {
        if (object == null)
            return null;
        try
        {
            return EcoreUtil.getURI(object).toString();
        }
        catch (RuntimeException e)
        {
            return object.eClass().getName() + '@' + System.identityHashCode(object);
        }
    }

    private static TreeItem[] findAddedItems(Tree tree, TreeItem[] items, Set<String> before)
    {
        java.util.ArrayList<TreeItem> result = new java.util.ArrayList<>();
        collectAddedItems(tree, items, before, result);
        return result.toArray(new TreeItem[0]);
    }

    private static void collectAddedItems(Tree tree, TreeItem[] items, Set<String> before,
        java.util.List<TreeItem> result)
    {
        for (TreeItem item : items)
        {
            String key = objectKey(elementObject(tree, item.getData()));
            if (key != null && !before.contains(key))
                result.add(item);
            collectAddedItems(tree, item.getItems(), before, result);
        }
    }

    private static ISelectionChangedListener findListener(TreeViewer viewer, String className)
    {
        Object listenerList = Global.getField(viewer, "selectionChangedListeners"); //$NON-NLS-1$
        Object raw = listenerList != null ? Global.invoke(listenerList, "getListeners") : null; //$NON-NLS-1$
        if (!(raw instanceof Object[] listeners))
            return null;
        for (Object listener : listeners)
            if (listener instanceof ISelectionChangedListener selectionListener
                && className.equals(listener.getClass().getName()))
                return selectionListener;
        return null;
    }

    private static final class PasteSnapshot
    {
        private final TreeViewer viewer;
        private final Set<String> before;

        private PasteSnapshot(TreeViewer viewer, Set<String> before)
        {
            this.viewer = viewer;
            this.before = before;
        }
    }

    /** Выделение добавленного объекта без зависимости от уже загруженного сервиса копирования EDT. */
    private static final class ModelAddObserver extends EContentAdapter
    {
        private final EObject owner;
        private final TreeViewer viewer;
        private final Display display;
        private final Set<EObject> pending = new LinkedHashSet<>();
        private boolean scheduled;
        private boolean disposed;

        private ModelAddObserver(EObject owner, TreeViewer viewer)
        {
            this.owner = owner;
            this.viewer = viewer;
            this.display = viewer.getTree().getDisplay();
        }

        @Override
        public void notifyChanged(Notification notification)
        {
            super.notifyChanged(notification);
            if (disposed || notification == null || notification.isTouch())
                return;
            int eventType = notification.getEventType();
            if (eventType != Notification.ADD && eventType != Notification.ADD_MANY)
                return;
            List<EObject> added = new ArrayList<>();
            Object value = notification.getNewValue();
            if (value instanceof EObject object)
                added.add(object);
            else if (value instanceof Collection<?> collection)
                for (Object item : collection)
                    if (item instanceof EObject object)
                        added.add(object);
            if (added.isEmpty())
                return;
            synchronized (this)
            {
                pending.addAll(added);
                if (scheduled)
                    return;
                scheduled = true;
            }
            display.asyncExec(() -> display.timerExec(120, this::flush));
        }

        private void flush()
        {
            List<EObject> candidates;
            synchronized (this)
            {
                candidates = new ArrayList<>(pending);
                pending.clear();
                scheduled = false;
            }
            selectVisibleAdded(candidates, 0);
        }

        private void selectVisibleAdded(List<EObject> candidates, int attempt)
        {
            Tree tree = viewer.getTree();
            if (disposed || tree == null || tree.isDisposed())
                return;
            List<Object> rows = new ArrayList<>();
            collectObjectRows(tree, tree.getItems(), candidates, rows);
            if (!rows.isEmpty())
            {
                viewer.setSelection(new StructuredSelection(rows), true);
                tree.showSelection();
                return;
            }
            if (attempt < 20)
                display.timerExec(150, () -> selectVisibleAdded(candidates, attempt + 1));
        }

        private void dispose()
        {
            disposed = true;
            if (owner.eAdapters().contains(this))
                owner.eAdapters().remove(this);
            synchronized (this)
            {
                pending.clear();
                scheduled = false;
            }
        }
    }

    /**
     * Обёртка штатного {@code DtTreeView$SelectionListener}: пустое выделение, пришедшее от
     * программного применения события, не пропускается — вместо подстановки верхней видимой
     * строки возвращается прежняя.
     */
    private static final class KeepSelectionListener
        implements ISelectionChangedListener
    {
        private final TreeViewer viewer;
        private final ISelectionChangedListener stock;
        private ISelection lastNonEmpty;
        private boolean restoring;
        private boolean forwardingEmpty;

        KeepSelectionListener(TreeViewer viewer, ISelectionChangedListener stock)
        {
            this.viewer = viewer;
            this.stock = stock;
        }

        @Override
        public void selectionChanged(SelectionChangedEvent event)
        {
            ISelection selection = event != null ? event.getSelection() : null;
            if (selection != null && !selection.isEmpty())
            {
                lastNonEmpty = selection;
                restoring = false;
                stock.selectionChanged(event);
                return;
            }
            // Повторный промах при восстановлении (строка устарела после обновления дерева) —
            // отдаём штатному, иначе выделение зациклится.
            if (restoring || lastNonEmpty == null || !appliedByTreeView())
            {
                // Штатный на пустое выделение сам выделяет верхнюю строку; если и она не
                // выделилась (скрыта фильтром), пустое выделение приходит снова из-под него же —
                // без этой отметки восстановление и штатный вызывали друг друга до переполнения стека.
                if (forwardingEmpty)
                    return;
                restoring = false;
                forwardingEmpty = true;
                try
                {
                    stock.selectionChanged(event);
                }
                finally
                {
                    forwardingEmpty = false;
                }
                return;
            }
            restoring = true;
            try
            {
                viewer.setSelection(lastNonEmpty, false);
            }
            finally
            {
                restoring = false;
            }
            if (viewer.getSelection().isEmpty())
            {
                stock.selectionChanged(event);
                return;
            }
        }

        /**
         * Пустое выделение пришло из применения события дерева ({@code DtTreeView}), а не от
         * действий пользователя: у пользовательского клика в стеке только рассылка SWT/JFace.
         */
        private static boolean appliedByTreeView()
        {
            for (StackTraceElement frame : new Throwable().getStackTrace())
                if (frame.getClassName().startsWith(DT_TREE_VIEW_CLASS))
                    return true;
            return false;
        }
    }

    /** Одна основная форма и фоновый кеш видимых ячеек её колонки. */
    private static final class FormColumn
    {
        private static final int BATCH_SIZE = 50;

        private static final int SCHEDULE_DELAY_MS = 100;

        private static final CellResult ABSENT = new CellResult(null);

        private final EStructuralFeature feature;
        private final BasicForm basicForm;
        private final Map<EObject, CellResult> resolved = new WeakHashMap<>();
        private final LinkedHashSet<EObject> pending = new LinkedHashSet<>();
        private TreeColumn column;
        private TreeViewer viewer;
        private Job job;
        private boolean scheduled;
        private boolean paintHooked;
        private volatile boolean visible = true;
        private volatile long visibilityVersion;

        private FormColumn(EStructuralFeature feature, BasicForm basicForm)
        {
            this.feature = feature;
            this.basicForm = basicForm;
        }

        static FormColumn create(EStructuralFeature feature, BasicForm basicForm)
        {
            return new FormColumn(feature, basicForm);
        }

        String title()
        {
            String name = basicForm.getName();
            return name == null || name.isBlank() ? feature.getName() : name;
        }

        void attach(TreeViewer newViewer)
        {
            viewer = newViewer;
            Tree tree = newViewer != null ? newViewer.getTree() : null;
            if (paintHooked || tree == null || tree.isDisposed())
                return;
            paintHooked = true;
            ColumnVisibilityMenu.onVisibilityChanged(column, this::visibilityChanged);
            column.addListener(SWT.Dispose, event -> visibilityChanged(false));
            tree.addListener(SWT.PaintItem, event ->
            {
                if (!(event.item instanceof TreeItem row) || column == null || column.isDisposed()
                    || !visible || event.index != tree.indexOf(column))
                    return;
                EObject object = elementObject(tree, row.getData());
                if (MdEditorAttributeMenuHook.isDataMember(object))
                    request(object, newViewer);
            });
        }

        /**
         * Провайдер возвращает только готовый результат. JFace может запросить подпись
         * и для строки ниже области прокрутки, поэтому запуск расчёта идёт из {@code SWT.PaintItem}.
         */
        String textFor(EObject object, TreeViewer requestingViewer)
        {
            if (object == null)
                return ""; //$NON-NLS-1$
            CellResult result;
            synchronized (this)
            {
                viewer = requestingViewer;
                result = resolved.get(object);
            }
            if (result == null)
                return ""; //$NON-NLS-1$
            return result.item != null ? "+" : "-"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private void visibilityChanged(boolean shown)
        {
            visibilityVersion++;
            visible = shown;
            if (!shown)
            {
                Job previous;
                synchronized (this)
                {
                    pending.clear();
                    scheduled = false;
                    previous = job;
                }
                if (previous != null)
                    previous.cancel();
            }
        }

        private void request(EObject object, TreeViewer requestingViewer)
        {
            if (object == null || !visible)
                return;
            boolean start = false;
            synchronized (this)
            {
                viewer = requestingViewer;
                if (!resolved.containsKey(object) && pending.add(object))
                {
                    start = !scheduled;
                    if (start)
                        scheduled = true;
                }
            }
            if (start)
                job().schedule(SCHEDULE_DELAY_MS);
        }

        private Job job()
        {
            synchronized (this)
            {
                if (job == null)
                {
                    job = new Job("Комфорт: связи реквизитов с основной формой") //$NON-NLS-1$
                    {
                        @Override
                        protected IStatus run(IProgressMonitor monitor)
                        {
                            runBatch(monitor);
                            return Status.OK_STATUS;
                        }
                    };
                    job.setSystem(true);
                    job.setPriority(Job.DECORATE);
                }
                return job;
            }
        }

        private void runBatch(IProgressMonitor monitor)
        {
            long version = visibilityVersion;
            if (!visible || monitor.isCanceled())
                return;
            List<EObject> batch = new ArrayList<>(BATCH_SIZE);
            synchronized (this)
            {
                for (EObject object : pending)
                {
                    batch.add(object);
                    if (batch.size() >= BATCH_SIZE)
                        break;
                }
                pending.removeAll(batch);
            }
            Map<EObject, CellResult> computed = compute(batch, monitor);
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() -> {
                if (!monitor.isCanceled() && version == visibilityVersion)
                    apply(batch, computed);
            });
        }

        private Map<EObject, CellResult> compute(List<EObject> batch, IProgressMonitor monitor)
        {
            Map<EObject, CellResult> result = new HashMap<>();
            for (EObject object : batch)
                result.put(object, ABSENT);
            try
            {
                if (!visible || monitor.isCanceled())
                    return result;
                AbstractForm resolvedForm = basicForm.getForm();
                if (resolvedForm != null && resolvedForm.eIsProxy())
                    resolvedForm = (AbstractForm)EcoreUtil.resolve(resolvedForm, basicForm);
                if (!(resolvedForm instanceof Form form))
                    return result;
                TreeIterator<EObject> contents = form.eAllContents();
                while (visible && contents.hasNext() && (monitor == null || !monitor.isCanceled()))
                {
                    EObject value = contents.next();
                    if (!(value instanceof DataItem item))
                        continue;
                    AbstractDataPath path = item.getDataPath();
                    if (path == null)
                        continue;
                    for (DataPathReferredObject referred : path.getObjects())
                    {
                        EObject referredObject = referred != null ? referred.getObject() : null;
                        if (referredObject == null)
                            continue;
                        EObject metadataObject = FormEditorHook.resolveMetadataFormReference(referredObject);
                        for (EObject object : batch)
                            if (result.get(object) == ABSENT
                                && MdEditorAttributeMenuHook.sameObject(metadataObject, object))
                                result.put(object, new CellResult(item));
                    }
                }
            }
            catch (RuntimeException | LinkageError ignored)
            {
            }
            return result;
        }

        private void apply(List<EObject> batch, Map<EObject, CellResult> computed)
        {
            if (!visible)
                return;
            TreeViewer currentViewer;
            boolean again;
            synchronized (this)
            {
                resolved.putAll(computed);
                scheduled = false;
                currentViewer = viewer;
                again = !pending.isEmpty();
                if (again)
                    scheduled = true;
            }
            if (currentViewer != null && currentViewer.getControl() != null
                && !currentViewer.getControl().isDisposed())
                updateRows(currentViewer, currentViewer.getTree().getItems(), batch);
            if (again)
                job().schedule(SCHEDULE_DELAY_MS);
        }

        private static void updateRows(TreeViewer viewer, TreeItem[] rows, List<EObject> objects)
        {
            for (TreeItem row : rows)
            {
                EObject rowObject = elementObject(viewer.getTree(), row.getData());
                if (rowObject != null)
                    for (EObject object : objects)
                        if (MdEditorAttributeMenuHook.sameObject(rowObject, object))
                        {
                            viewer.update(row.getData(), null);
                            break;
                        }
                if (row.getExpanded())
                    updateRows(viewer, row.getItems(), objects);
            }
        }
    }

    private static final class CellResult
    {
        private final FormItem item;

        private CellResult(FormItem item)
        {
            this.item = item;
        }
    }

    /** Множественный выбор в деревьях МД и таблице характеристик, сопровождение копирования. */
    private static final class TreeStyleWeavingHook
        implements WeavingHook
    {
        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING)
                return;
            boolean treeView = DT_TREE_VIEW_INTERNAL.replace('/', '.').equals(wovenClass.getClassName());
            boolean tableView = DT_TABLE_VIEW_CLASS.equals(wovenClass.getClassName());
            boolean characteristics = CHARACTERISTICS_COMPONENT_CLASS.equals(wovenClass.getClassName());
            boolean copySupport = MODEL_OBJECT_COPY_SUPPORT_INTERNAL.replace('/', '.')
                .equals(wovenClass.getClassName());
            boolean treeProvider = DT_TREE_VIEW_PROVIDER_INTERNAL.replace('/', '.')
                .equals(wovenClass.getClassName());
            if (!treeView && !tableView && !characteristics && !copySupport && !treeProvider)
                return;
            try
            {
                byte[] transformed = treeView ? transformTreeStyle(wovenClass.getBytes())
                    : tableView ? transformCharacteristicsTableStyle(wovenClass.getBytes())
                        : characteristics ? transformCharacteristicsSelection(wovenClass.getBytes())
                            : copySupport ? transformCopyResult(wovenClass.getBytes())
                                : transformTreeProvider(wovenClass.getBytes());
                if (transformed == null)
                    return;
                wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                wovenClass.setBytes(transformed);
            }
            catch (Throwable ignored)
            {
            }
        }
    }

    /** Передаёт все выбранные характеристики в штатный провайдер выделения страницы. */
    private static byte[] transformCharacteristicsSelection(byte[] source)
    {
        ClassReader reader = new ClassReader(source);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean selectionTouched = new AtomicBoolean();
        AtomicBoolean changeTouched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                boolean selection = "queueNavigatorObjectSelectionEvent".equals(name) //$NON-NLS-1$
                    && "()V".equals(descriptor); //$NON-NLS-1$
                boolean event = "processEvent".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/aef2/events/IEvent;)V".equals(descriptor); //$NON-NLS-1$
                if (!selection && !event)
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method,
                        String methodDescriptor, boolean isInterface)
                    {
                        if (selection && opcode == Opcodes.INVOKESPECIAL
                            && "com/_1c/g5/v8/dt/ui/aef/events/NavigatorObjectSelectionEvent".equals(owner) //$NON-NLS-1$
                            && "<init>".equals(method) && "([Ljava/lang/Object;)V".equals(methodDescriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorAttributeMenuHook", //$NON-NLS-1$
                                "characteristicsSelection", "([Ljava/lang/Object;)[Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$
                            selectionTouched.set(true);
                        }
                        super.visitMethodInsn(opcode, owner, method, methodDescriptor, isInterface);
                        if (event && opcode == Opcodes.INVOKESTATIC && "java/util/Objects".equals(owner) //$NON-NLS-1$
                            && "equals".equals(method) //$NON-NLS-1$
                            && "(Ljava/lang/Object;Ljava/lang/Object;)Z".equals(methodDescriptor)) //$NON-NLS-1$
                        {
                            // Первая строка может остаться прежней при добавлении/снятии выделения Ctrl.
                            // Дополнительно сравниваем весь набор, не создавая повторных событий.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorAttributeMenuHook", //$NON-NLS-1$
                                "characteristicsSelectionUnchanged", "(Z)Z", false); //$NON-NLS-1$ //$NON-NLS-2$
                            changeTouched.set(true);
                        }
                    }
                };
            }
        }, 0);
        return selectionTouched.get() && changeTouched.get() ? writer.toByteArray() : null;
    }

    /** DtTableView.createTable: стиль меняется только для модели таблицы характеристик. */
    private static byte[] transformCharacteristicsTableStyle(byte[] source)
    {
        ClassReader reader = new ClassReader(source);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"createTable".equals(name) //$NON-NLS-1$
                    || !descriptor.equals("(Lorg/eclipse/swt/widgets/Composite;" //$NON-NLS-1$
                        + "Lcom/_1c/g5/aef2/standard/viewModels/TableViewModel;)" //$NON-NLS-1$
                        + "Lorg/eclipse/jface/viewers/TableViewer;")) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method,
                        String methodDescriptor, boolean isInterface)
                    {
                        if (opcode == Opcodes.INVOKESPECIAL
                            && "org/eclipse/jface/viewers/TableViewer".equals(owner) //$NON-NLS-1$
                            && "<init>".equals(method) //$NON-NLS-1$
                            && "(Lorg/eclipse/swt/widgets/Composite;I)V".equals(methodDescriptor)) //$NON-NLS-1$
                        {
                            super.visitVarInsn(Opcodes.ALOAD, 2);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "tormozit/MdEditorAttributeMenuHook", "characteristicsTableStyle", //$NON-NLS-1$ //$NON-NLS-2$
                                "(ILjava/lang/Object;)I", false); //$NON-NLS-1$
                            touched.set(true);
                        }
                        super.visitMethodInsn(opcode, owner, method, methodDescriptor, isInterface);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static byte[] transformTreeProvider(byte[] source)
    {
        ClassReader reader = new ClassReader(source);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"getStyledText".equals(name) //$NON-NLS-1$
                    || !"(Ljava/lang/Object;)Lorg/eclipse/jface/viewers/StyledString;".equals(descriptor)) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN)
                        {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorTreeHook", //$NON-NLS-1$
                                "withDataTreeChildCount", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;Lorg/eclipse/jface/viewers/StyledString;)" //$NON-NLS-1$
                                    + "Lorg/eclipse/jface/viewers/StyledString;", false); //$NON-NLS-1$
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static byte[] transformCopyResult(byte[] source)
    {
        ClassReader reader = new ClassReader(source);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"copyAndAttach".equals(name) //$NON-NLS-1$
                    || (!COPY_CONTAINED_DESCRIPTOR.equals(descriptor)
                        && !COPY_TOP_DESCRIPTOR.equals(descriptor)))
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN)
                        {
                            super.visitInsn(Opcodes.DUP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorTreeHook", //$NON-NLS-1$
                                "afterCopied", "(Ljava/util/List;)V", false); //$NON-NLS-1$ //$NON-NLS-2$
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static byte[] transformTreeStyle(byte[] source)
    {
        ClassReader reader = new ClassReader(source);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
        {
            @Override
            protected String getCommonSuperClass(String type1, String type2)
            {
                return "java/lang/Object"; //$NON-NLS-1$
            }
        };
        AtomicBoolean touched = new AtomicBoolean();
        AtomicBoolean refreshTouched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.startsWith("lambda$") && TREE_REFRESH_CALLBACK.equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && "org/eclipse/jface/viewers/TreeViewer".equals(owner) //$NON-NLS-1$
                                && "refresh".equals(method) && "()V".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorTreeHook", //$NON-NLS-1$
                                    "refreshDtTree", "(Lorg/eclipse/jface/viewers/TreeViewer;)V", false); //$NON-NLS-1$ //$NON-NLS-2$
                                refreshTouched.set(true);
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, itf);
                        }
                    };
                if (!"creareTreeViewer".equals(name) //$NON-NLS-1$
                    || !"(Lorg/eclipse/swt/widgets/Composite;)Lorg/eclipse/jface/viewers/TreeViewer;".equals(descriptor)) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    private boolean parentOnStack;

                    @Override
                    public void visitVarInsn(int opcode, int varIndex)
                    {
                        super.visitVarInsn(opcode, varIndex);
                        if (opcode == Opcodes.ALOAD && varIndex == 1)
                        {
                            super.visitInsn(Opcodes.DUP);
                            parentOnStack = true;
                        }
                    }

                    @Override
                    public void visitIntInsn(int opcode, int operand)
                    {
                        super.visitIntInsn(opcode, operand);
                        if (parentOnStack && opcode == Opcodes.SIPUSH && operand == 2820)
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MdEditorTreeHook", //$NON-NLS-1$
                                "metadataEditorTreeStyle", "(Lorg/eclipse/swt/widgets/Composite;I)I", false); //$NON-NLS-1$ //$NON-NLS-2$
                            touched.set(true);
                            parentOnStack = false;
                        }
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);
        return touched.get() || refreshTouched.get() ? writer.toByteArray() : null;
    }
}
