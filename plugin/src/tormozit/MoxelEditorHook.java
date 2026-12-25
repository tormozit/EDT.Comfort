package tormozit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.Region;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.ActiveShellExpression;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.forms.editor.IFormPage;
import org.eclipse.ui.IPartListener2;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.PageChangedEvent;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.Version;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.dt.core.operations.model.IEditingContext;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorEmbeddedEditorPage;
import com._1c.g5.v8.dt.moxel.Columns;
import com._1c.g5.v8.dt.moxel.Drawing;
import com._1c.g5.v8.dt.moxel.MoxelFactory;
import com._1c.g5.v8.dt.moxel.NamedItem;
import com._1c.g5.v8.dt.moxel.NamedItemDrawing;
import com._1c.g5.v8.dt.moxel.SpreadsheetDocument;
import com._1c.g5.v8.dt.moxel.ViewSettings;
import com._1c.g5.v8.dt.moxel.content.impl.TablePropertiesImpl;
import com._1c.g5.v8.dt.moxel.content.BaseFormattingCellProperties;
import com._1c.g5.v8.dt.moxel.content.ContentPackage;
import com._1c.g5.v8.dt.moxel.sheet.CellsSelection;
import com._1c.g5.v8.dt.moxel.sheet.Selection;
import com._1c.g5.v8.dt.moxel.sheet.SheetAccessor;
import com._1c.g5.v8.dt.moxel.sheet.TableSelection;
import com._1c.g5.v8.dt.moxel.ui.editor.HeaderArea;
import com._1c.g5.v8.dt.moxel.ui.editor.MoxelControl;
import com._1c.g5.v8.dt.moxel.ui.editor.MoxelEditor;
import com._1c.g5.v8.dt.moxel.ui.editor.MoxelViewer;
import com._1c.g5.v8.dt.ui.IMultiSelection;
import com._1c.g5.v8.dt.ui.MultiSelection;


/**
 * Добавляет кнопку «Редактор ИР» в редактор табличного документа (макет .xmxl/.mxl).
 * Логика намеренно сделана «по месту»: берём файл из embedded-редактора и открываем его в ИР.
 */
public class MoxelEditorHook implements IStartup
{
    /** До первой загрузки классов EDT, как остальные хуки из Activator.start. */
    public static void installWeavingHooks()
    {
        ColorResetSupport.install();
        FixedTableScrollSupport.install();
        DetachedSheetProjectSupport.install();
        NamedAreasDialogHook.install();
    }

    /** Переход к именованному рисунку по идентификатору, который хранит макет. */
    public static boolean selectNamedDrawing(NamedItem item, MoxelControl control)
    {
        if (!(item instanceof NamedItemDrawing namedDrawing))
            return false;
        int id = namedDrawing.getDrawingId();
        List<Drawing> drawings = control.getSheet().getAllDrawings();
        Global.tempLog("moxel-named-drawing", "select id=" + id + " count=" + drawings.size()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        for (Drawing drawing : drawings)
        {
            if (drawing.getDrawingId() == id)
            {
                control.replaceSelectionToDrawing(drawing);
                control.ensureSelectionVisible();
                Global.tempLog("moxel-named-drawing", "selected id=" + id); //$NON-NLS-1$ //$NON-NLS-2$
                return true;
            }
        }
        Global.tempLog("moxel-named-drawing", "missing id=" + id); //$NON-NLS-1$ //$NON-NLS-2$
        MessageDialog.openWarning(control.getDisplay().getActiveShell(), Global.withPluginWindowTitle("Имена"), //$NON-NLS-1$
            "Рисунок, связанный с выбранным именем, отсутствует в макете."); //$NON-NLS-1$
        return true;
    }

    /**
     * Проект для документа вне BM (#1015, окно {@link SpreadsheetMergeWindow}): штатный
     * {@code SheetAccessor} ищет проект только через BM-движок документа. Регистрировать до
     * {@code MoxelControl.setDocument}; запись слабая — живёт, пока жив документ.
     */
    static void registerDetachedSheetProject(SpreadsheetDocument document, IDtProject dtProject)
    {
        DetachedSheetProjectSupport.register(document, dtProject);
    }

    private static final String SPREADSHEET_PAGE_ID = "editors.commontemplate.pages.spreadsheet"; //$NON-NLS-1$
    private static final String MENU_TEXT = "Редактор ИР"; //$NON-NLS-1$
    private static final String HOOK_MARKER = "tormozit.tabdocMenuHooked"; //$NON-NLS-1$

    private final Map<IWorkbenchWindow, IPartListener2> partListeners = new HashMap<>();
    private final Set<DtGranularEditor<?>> pageChangeHookedEditors =
        java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<Control> menuDetectHookedControls =
        java.util.Collections.newSetFromMap(new WeakHashMap<>());

    @Override
    public void earlyStartup()
    {
        installWeavingHooks();
        Display.getDefault().asyncExec(() ->
        {
            PasteCacheRepair.install();
            FixTableSettingsOffer.install();
            InplaceCutSupport.install(Display.getDefault());
            SelectionRepaint.install(Display.getDefault());
            PlatformUI.getWorkbench().addWindowListener(new org.eclipse.ui.IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w)     { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w)   {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w)      {}
            });

//            // Даём EDT время завершить BuildMarkersJob перед обходом уже открытых редакторов.
//            Display.getDefault().timerExec(3000, () ->
//            {
                for (IWorkbenchWindow w : PlatformUI.getWorkbench().getWorkbenchWindows())
                    hookWindow(w);
//            });
        });
    }

    private void hookWindow(IWorkbenchWindow window)
    {
        if (window == null || partListeners.containsKey(window))
            return;

        IPartListener2 listener = new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                Display.getDefault().asyncExec(() -> hookGranularEditorPart(ref.getPart(false)));
            }

            @Override public void partActivated(IWorkbenchPartReference r)
            {
                Display.getDefault().asyncExec(() -> hookGranularEditorPart(r.getPart(false)));
            }

            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference r)       {}
            @Override public void partDeactivated(IWorkbenchPartReference r)  {}
            @Override public void partHidden(IWorkbenchPartReference r)       {}
            @Override public void partVisible(IWorkbenchPartReference r)      {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        };

        partListeners.put(window, listener);
        window.getPartService().addPartListener(listener);

        if (window.getActivePage() != null)
            // Не getEditors(): он создаёт все восстановленные вкладки, а проект при старте ещё не поднят.
            for (org.eclipse.ui.IEditorReference ref : window.getActivePage().getEditorReferences())
            {
                IEditorPart ed = ref.getEditor(false);
                if (ed != null)
                    hookGranularEditorPart(ed);
            }
    }

    private void hookGranularEditorPart(Object part)
    {
        if (!(part instanceof DtGranularEditor<?>)) return;
        DtGranularEditor<?> editor = (DtGranularEditor<?>) part;
        applyPatchToGranularEditor(editor);
        if (pageChangeHookedEditors.add(editor))
        {
            editor.addPageChangedListener(new IPageChangedListener()
            {
                @Override
                public void pageChanged(PageChangedEvent event)
                {
                    Display.getDefault().asyncExec(() -> applyPatchToGranularEditor(editor));
                }
            });
        }
    }

    private void applyPatchToGranularEditor(DtGranularEditor<?> editor)
    {
        org.eclipse.ui.forms.editor.IFormPage activePage = editor.getActivePageInstance();
        if (activePage instanceof DtGranularEditorEmbeddedEditorPage<?>)
            applyPatchToEditorPage(editor, (DtGranularEditorEmbeddedEditorPage<?>) activePage);
    }

    private void applyPatchToEditorPage(DtGranularEditor<?> granularEditor, DtGranularEditorEmbeddedEditorPage<?> page)
    {
        IEditorPart embeddedEditor = page.getEmbeddedEditor();
        if (!(embeddedEditor instanceof MoxelEditor))
            return;
        MoxelEditor moxelEditor = (MoxelEditor) embeddedEditor;
        if (SPREADSHEET_PAGE_ID.equals(page.getId()))
            SpreadsheetPositionMemory.install(granularEditor, moxelEditor);
        Control partControl = page.getPartControl();
        if (!(partControl instanceof Composite))
            return;
        Display.getDefault().asyncExec(() -> attachMenuByMenuDetect((Composite) partControl, granularEditor, moxelEditor));
    }

    /**
     * Устраняет гонки: вместо поиска "контрола с меню" заранее, подписываемся на SWT.MenuDetect.
     * Тогда мы всегда получаем фактический Control, по которому открывают контекстное меню,
     * и можем навесить MenuAdapter на его Menu в момент, когда Menu уже готово.
     */
    private void attachMenuByMenuDetect(Composite container, DtGranularEditor<?> granularEditor, MoxelEditor moxelEditor)
    {
        if (container == null || container.isDisposed())
            return;

        attachMenuDetectRecursively(container, granularEditor, moxelEditor);
    }

    private void attachMenuDetectRecursively(Composite container, DtGranularEditor<?> granularEditor, MoxelEditor moxelEditor)
    {
        for (Control child : container.getChildren())
        {
            hookMenuDetectOnControl(child, granularEditor, moxelEditor);
            if (child instanceof Composite)
                attachMenuDetectRecursively((Composite) child, granularEditor, moxelEditor);
        }
        hookMenuDetectOnControl(container, granularEditor, moxelEditor);
    }

    private void hookMenuDetectOnControl(Control control, DtGranularEditor<?> granularEditor, MoxelEditor moxelEditor)
    {
        if (control == null || control.isDisposed())
            return;
        if (!menuDetectHookedControls.add(control))
            return;

        Listener l = new Listener()
        {
            @Override
            public void handleEvent(Event event)
            {
                if (!(event.widget instanceof Control))
                    return;
                Control w = (Control) event.widget;
                Menu menu = w.getMenu();
                if (menu == null || menu.isDisposed())
                    return;

                if (Boolean.TRUE.equals(menu.getData(HOOK_MARKER)))
                    return;
                menu.setData(HOOK_MARKER, Boolean.TRUE);

                MenuAdapter adapter = buildMenuListener(granularEditor, moxelEditor);
                menu.addMenuListener(adapter);
                w.addDisposeListener(e ->
                {
                    if (!menu.isDisposed())
                        menu.removeMenuListener(adapter);
                });
            }
        };

        control.addListener(SWT.MenuDetect, l);
        control.addDisposeListener(e ->
        {
            try { control.removeListener(SWT.MenuDetect, l); }
            catch (Exception ignored) {}
        });
    }

    private static MenuAdapter buildMenuListener(DtGranularEditor<?> granularEditor, MoxelEditor moxelEditor)
    {
        return new MenuAdapter()
        {
            private final List<MenuItem> addedItems = new ArrayList<>(2);

            @Override
            public void menuShown(MenuEvent e)
            {
                Menu menu = (Menu) e.widget;
                if (menu == null || menu.isDisposed())
                    return;

                MenuItem item = new MenuItem(menu, SWT.PUSH);
                item.setText(MENU_TEXT);
                ComfortSubmenuHelper.setMenuItemTooltip(item, "Открыть табличный документ в редакторе ИР"); //$NON-NLS-1$
                item.addSelectionListener(new SelectionAdapter()
                {
                    @Override
                    public void widgetSelected(SelectionEvent e)
                    {
                        openInIr(granularEditor, moxelEditor);
                    }
                });
                addedItems.add(item);
            }

            @Override
            public void menuHidden(MenuEvent e)
            {
                Display display = ((Menu) e.widget).getDisplay();
                List<MenuItem> toDispose = new ArrayList<>(addedItems);
                addedItems.clear();
                display.asyncExec(() ->
                {
                    for (MenuItem mi : toDispose)
                        if (!mi.isDisposed()) mi.dispose();
                });
            }
        };
    }
    private static MoxelControl getMoxelControl(MoxelEditor moxelEditor)
    {
        if (moxelEditor == null) return null;
        MoxelViewer viewer = moxelEditor.getInternalViewer();
        return viewer != null ? viewer.getMoxelControl() : null;
    }

    /**
     * Запоминает выделение ячеек табличного документа макета (#1011) и восстанавливает его при
     * повторном открытии, как позицию каретки в модуле. Хранение между сеансами — {@link EditorMemoryStore},
     * ключ — файл макета. Документ в контрол попадает лениво, поэтому восстановление идёт повторами.
     */
    private static final class SpreadsheetPositionMemory
    {
        private static final char SEP = '\t';
        private static final int RETRY_MS = 100;
        private static final int MAX_ATTEMPTS = 100;

        private static final EditorMemoryStore STORE = new EditorMemoryStore("spreadsheetPosition.entries", 300); //$NON-NLS-1$

        private static final java.util.Set<MoxelEditor> HOOKED =
            java.util.Collections.newSetFromMap(new WeakHashMap<>());

        static void install(DtGranularEditor<?> host, MoxelEditor editor)
        {
            if (host.getEditorInput() == null || !(host.getEditorInput().getAdapter(IFile.class) instanceof IFile file)
                || !HOOKED.add(editor))
                return;
            new Session(file.getFullPath().toString(), editor).start();
        }

        private static final class Session
        {
            private final String key;
            private final MoxelEditor editor;
            private int[] saved;
            private boolean restoring;
            private boolean listening;

            Session(String key, MoxelEditor editor)
            {
                this.key = key;
                this.editor = editor;
            }

            void start()
            {
                String raw = STORE.load(key);
                if (raw != null)
                {
                    String[] parts = raw.split(String.valueOf(SEP), -1);
                    try
                    {
                        if (parts.length == 4)
                            saved = new int[] { Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                                Integer.parseInt(parts[2]), Integer.parseInt(parts[3]) };
                    }
                    catch (NumberFormatException ignored)
                    {
                        saved = null;
                    }
                }
                restoring = saved != null;
                // Сразу, без очереди: через asyncExec контрол успевает отрисовать выделение по умолчанию.
                attach(0);
            }

            private void attach(int attempt)
            {
                MoxelControl control = getMoxelControl(editor);
                SheetAccessor sheet = null;
                try
                {
                    sheet = control == null || control.isDisposed() ? null : control.getSheet();
                }
                catch (RuntimeException ignored)
                {
                    // Документ ещё не передан контролу.
                }
                if (sheet == null)
                {
                    if (control != null && control.isDisposed())
                        return;
                    if (attempt < MAX_ATTEMPTS)
                        Display.getDefault().timerExec(RETRY_MS, () -> attach(attempt + 1));
                    else
                        restoring = false;
                    return;
                }
                if (!listening)
                {
                    listening = true;
                    control.addSelectionChangedListener(event -> remember(control));
                    control.addDisposeListener(event -> STORE.flush());
                    control.addListener(SWT.FocusOut, event -> STORE.flush());
                }
                if (restoring)
                {
                    try
                    {
                        control.replaceAllSelection(new CellsSelection(sheet, saved[0], saved[1], saved[2], saved[3]));
                        control.ensureSelectionVisible();
                    }
                    catch (RuntimeException e)
                    {
                        // Восстановление не удалось — остаётся выделение по умолчанию.
                    }
                    restoring = false;
                }
            }

            private void remember(MoxelControl control)
            {
                Selection tail = control.getTailSelection();
                if (restoring || !(tail instanceof CellsSelection cells))
                    return;
                Rectangle r = cells.getNormalizedPosition();
                STORE.updateMemory(key, r.x + "" + SEP + r.y + SEP + r.width + SEP + r.height); //$NON-NLS-1$
            }
        }
    }

    /** Снимок выделения ячеек до selectAll/copy. */
    private static final class SavedCellsSelection
    {
        final SheetAccessor sheet;
        final int x, y, width, height;

        SavedCellsSelection(CellsSelection selection)
        {
            sheet = selection.getSheet();
            Rectangle r = selection.getNormalizedPosition();
            x = r.x;
            y = r.y;
            width = r.width;
            height = r.height;
        }

        CellsSelection restore()
        {
            return new CellsSelection(sheet, x, y, width, height);
        }
    }

    private static SavedCellsSelection captureCellsSelection(MoxelEditor moxelEditor)
    {
        MoxelControl control = getMoxelControl(moxelEditor);
        if (control == null) return null;
        Selection tailSelection = control.getTailSelection();
        if (!(tailSelection instanceof CellsSelection)) return null;
        return new SavedCellsSelection((CellsSelection) tailSelection);
    }

    private static void restoreCellsSelection(MoxelEditor moxelEditor, SavedCellsSelection saved)
    {
        if (saved == null) return;
        MoxelControl control = getMoxelControl(moxelEditor);
        if (control == null || control.isDisposed()) return;
        try
        {
            control.replaceAllSelection(saved.restore());
        }
        catch (Exception e)
        {
            Global.log("MoxelEditorHook.restoreCellsSelection: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static String getCurrentRegionName(MoxelEditor moxelEditor)
    {
        MoxelControl control = getMoxelControl(moxelEditor);
        if (control == null) return null;
        Selection tailSelection = control.getTailSelection();
        if (!(tailSelection instanceof CellsSelection)) return null;
        Rectangle r = ((CellsSelection) tailSelection).getNormalizedPosition();
        int r1 = r.y + 1, c1 = r.x + 1;
        int r2 = r.y + r.height + 1, c2 = r.x + r.width + 1;
        return "R" + r1 + "C" + c1 + ":R" + r2 + "C" + c2; //$NON-NLS-1$
    }
    private static void openInIr(DtGranularEditor<?> granularEditor, MoxelEditor embeddedEditor)
    {
        try
        {
            Object bmModel = Global.getField(granularEditor, "bmModel"); //$NON-NLS-1$
            IDtProject dtProject = (IDtProject) Global.getField(bmModel, "project"); //$NON-NLS-1$
            IRSession irSession = IRApplication.getSession(dtProject, true);
            if (irSession == null || irSession.executor == null)
                return;
            String currentRegionName = getCurrentRegionName(embeddedEditor);
            if (!copyToClipboardViaCommands(embeddedEditor))
            {
                ToastNotification.show("Редактор ИР", "Не удалось скопировать табличный документ в буфер обмена."); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            String fullObjectName = GetRef.getRefFromEditor(granularEditor);
            irSession.executor.submit(() ->
            {
                try
                {
                    Object irClient = irSession.getModule("ирКлиент"); //$NON-NLS-1$
                    irSession.showWindow();
//                    Функция ОткрытьТабличныйДокументЛкс(ТабличныйДокумент = Неопределено, Знач Заголовок = "", Знач ТолькоПросмотр = Ложь, Знач КлючУникальности = Неопределено, ВставитьВсеИзБуфера = Ложь,
//                        Знач Модально = Ложь, Знач ИмяТекущейОбласти = Неопределено, Знач КлючИсточника = "") Экспорт
                    ComBridge.invoke(irClient, "ОткрытьТабличныйДокументЛкс", null, fullObjectName, false, fullObjectName, true, false, currentRegionName, fullObjectName);
                }
                catch (Exception e)
                {
                    Global.log("Ошибка вызова ИР: " + e.getMessage()); //$NON-NLS-1$
                }
            });
        }
        catch (Exception e)
        {
            Global.log("MoxelEditorHook: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    /**
     * Возвращает {@link MoxelEditor} активной или страницы табличного макета.
     */
    public static MoxelEditor findMoxelEditor(DtGranularEditor<?> editor)
    {
        if (editor == null) return null;
        IFormPage activePage = editor.getActivePageInstance();
        MoxelEditor moxel = moxelFromPage(activePage);
        if (moxel != null) return moxel;
        IFormPage spreadsheetPage = editor.findPage(SPREADSHEET_PAGE_ID);
        return moxelFromPage(spreadsheetPage);
    }

    private static MoxelEditor moxelFromPage(IFormPage page)
    {
        if (!(page instanceof DtGranularEditorEmbeddedEditorPage<?>)) return null;
        IEditorPart embedded = ((DtGranularEditorEmbeddedEditorPage<?>) page).getEmbeddedEditor();
        return embedded instanceof MoxelEditor ? (MoxelEditor) embedded : null;
    }

    /**
     * Вставляет табличный документ из системного буфера (ИР кладёт его туда перед вызовом).
     * Использует штатные команды EDT: {@code selectAll} + {@code paste}.
     */
    public static boolean importTabularDocumentFromIrClipboard(MoxelEditor editor, Shell shell)
    {
        if (editor == null) return false;
        Display display = shell != null && !shell.isDisposed()
            ? shell.getDisplay() : Display.getDefault();
        if (display == null || display.isDisposed()) return false;

        final boolean[] ok = new boolean[] { false };
        display.syncExec(() ->
        {
            SavedCellsSelection savedSelection = captureCellsSelection(editor);
            try
            {
                if (!pasteToMoxelViaCommands(editor))
                {
                    ToastNotification.show("Редактор ИР",
                        "Не удалось вставить табличный документ из буфера обмена.", 5000); //$NON-NLS-1$
                    return;
                }
                ok[0] = true;
            }
            finally
            {
                restoreCellsSelection(editor, savedSelection);
            }
        });
        return ok[0];
    }

    private static boolean copyToClipboardViaCommands(MoxelEditor editor)
    {
        return runMoxelEditCommands(editor,
            "org.eclipse.ui.edit.selectAll", //$NON-NLS-1$
            "org.eclipse.ui.edit.copy"); //$NON-NLS-1$
    }

    private static boolean pasteToMoxelViaCommands(MoxelEditor editor)
    {
        return runMoxelEditCommands(editor,
            "org.eclipse.ui.edit.selectAll", //$NON-NLS-1$
            "org.eclipse.ui.edit.paste"); //$NON-NLS-1$
    }

    private static boolean runMoxelEditCommands(MoxelEditor editor, String... commandIds)
    {
        if (editor == null || editor.getSite() == null || commandIds.length == 0) return false;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) return false;

        final boolean[] ok = new boolean[] { false };
        display.syncExec(() ->
        {
            SavedCellsSelection saved = captureCellsSelection(editor);
            try
            {
                editor.setFocus();
                IHandlerService hs = editor.getSite().getService(IHandlerService.class);
                if (hs == null) return;
                for (String commandId : commandIds)
                    hs.executeCommand(commandId, null);
                ok[0] = true;
            }
            catch (Exception ignored)
            {
                ok[0] = false;
            }
            finally
            {
                restoreCellsSelection(editor, saved);
            }
        });
        return ok[0];
    }

    /**
     * Вырезание текста редактора ячейки (issue 690). MoxelControl.startInplaceEdit создаёт
     * Text непосредственно внутри MoxelControl, а штатный CutCommandHandler активен только
     * вне inplace-редактирования (moxel.nonInplaceEdit в plugin.xml EDT).
     * Команда нужна и для Win32-акселератора, который может не дать SWT.KeyDown;
     * фильтр клавиши обслуживает Shift+Delete, когда оно дошло до виджета.
     */
    private static final class InplaceCutSupport implements Listener
    {
        private static final String CUT_COMMAND = "org.eclipse.ui.edit.cut"; //$NON-NLS-1$

        private final IHandlerService handlerService;
        private Text target;
        private IHandlerActivation activation;

        private InplaceCutSupport(IHandlerService handlerService)
        {
            this.handlerService = handlerService;
        }

        static void install(Display display)
        {
            IHandlerService service = PlatformUI.getWorkbench().getService(IHandlerService.class);
            if (service == null)
                return;
            InplaceCutSupport support = new InplaceCutSupport(service);
            display.addFilter(SWT.FocusIn, support);
            display.addFilter(SWT.FocusOut, support);
            display.addFilter(SWT.KeyDown, support);
            support.activate(display.getFocusControl());
        }

        private static boolean isCellEditor(Control control)
        {
            return control instanceof Text && !control.isDisposed()
                && control.getParent() instanceof MoxelControl moxel && moxel.isInplaceEdit();
        }

        @Override
        public void handleEvent(Event event)
        {
            if (event.type == SWT.FocusIn)
            {
                activate(event.widget instanceof Control control ? control : null);
            }
            else if (event.type == SWT.FocusOut && event.widget == target)
            {
                deactivate();
            }
            else if (event.type == SWT.KeyDown && event.widget == target)
            {
                if (event.keyCode == SWT.DEL && (event.stateMask & SWT.MODIFIER_MASK) == SWT.SHIFT)
                {
                    cut();
                    event.doit = false;
                    event.type = SWT.None;
                }
            }
        }

        private void activate(Control control)
        {
            if (control == target)
                return;
            deactivate();
            if (!isCellEditor(control))
                return;
            target = (Text) control;
            Text editor = target;
            editor.addDisposeListener(e ->
            {
                if (target == editor)
                    deactivate();
            });
            activation = handlerService.activateHandler(CUT_COMMAND, new AbstractHandler()
            {
                @Override
                public boolean isEnabled()
                {
                    return isCellEditor(target) && target.isFocusControl() && target.getEditable();
                }

                @Override
                public Object execute(ExecutionEvent event)
                {
                    cut();
                    return null;
                }
            }, new ActiveShellExpression(editor.getShell()));
        }

        private void deactivate()
        {
            if (activation != null)
            {
                handlerService.deactivateHandler(activation);
            }
            activation = null;
            target = null;
        }

        private void cut()
        {
            Text editor = target;
            if (!isCellEditor(editor) || !editor.isFocusControl() || !editor.getEditable())
                return;
            editor.cut();
        }
    }

    /**
     * Ускорение перехода по ячейкам (только Windows), по флажку «Ускорить перерисовку
     * табличного документа» ({@link ComfortSettings#isMoxelFastCellNavigationEnabled()}; по умолчанию
     * включён). При смене выделения EDT помечает к перерисовке
     * шапку столбцов и шапку строк целиком плюс прямоугольник выделения
     * ({@link MoxelControl#invalidateSelection()}). Windows отдаёт в событие отрисовки один
     * охватывающий прямоугольник — полоса сверху и полоса слева дают весь контрол, и макет рисуется
     * целиком (сотни мс), хотя сама отрисовка EDT ограничена прямоугольником события.
     *
     * <p>Здесь та же область перерисовывается частями. До обработки ввода (фильтр) просим EDT
     * пометить текущее выделение и запоминаем помеченное без шапок — это старое место рамки. После
     * обработки (слушатель контрола, добавлен позже слушателей EDT) берём помеченную область,
     * снимаем пометку целиком и синхронно рисуем по отдельности: старое место, новое место и
     * участки шапок напротив них. Геометрию выделения считает только EDT.
     *
     * <p>Не вмешиваемся (остаётся штатная перерисовка), если до ввода уже была помеченная область
     * или если после ввода помечено больше половины контрола (прокрутка, смена размеров). Флаг
     * {@code SWT.NO_MERGE_PAINTS} для той же цели не подошёл: рамка выделения перестала двигаться.
     */
    private static final class SelectionRepaint implements Listener
    {
        private static final String AFTER_HOOKED = "tormozit.moxelSelectionRepaintHooked"; //$NON-NLS-1$

        private MoxelControl pendingControl;
        private Region pendingOld;

        /** Только из UI-потока. */
        static void install(Display display)
        {
            if (!"win32".equals(SWT.getPlatform())) //$NON-NLS-1$
                return;
            SelectionRepaint repaint = new SelectionRepaint();
            display.addFilter(SWT.KeyDown, repaint);
            display.addFilter(SWT.MouseDown, repaint);
        }

        /** Фильтр: до слушателей EDT. */
        @Override
        public void handleEvent(Event event)
        {
            if (!(event.widget instanceof MoxelControl))
                return;
            try
            {
                before((MoxelControl) event.widget);
            }
            catch (RuntimeException | LinkageError e)
            {
                clearPending();
            }
        }

        private void clearPending()
        {
            if (pendingOld != null && !pendingOld.isDisposed())
                pendingOld.dispose();
            pendingOld = null;
            pendingControl = null;
        }

        private void before(MoxelControl control)
        {
            clearPending();
            if (control.isDisposed() || !ComfortSettings.isMoxelFastCellNavigationEnabled())
                return;
            if (control.getData(AFTER_HOOKED) == null)
            {
                control.setData(AFTER_HOOKED, Boolean.TRUE);
                Listener after = e -> after(control);
                control.addListener(SWT.KeyDown, after);
                control.addListener(SWT.MouseDown, after);
            }
            Region old = Win32.updateRegion(control);
            boolean alreadyDirty = !old.isEmpty();
            old.dispose();
            if (alreadyDirty)
                return;
            control.invalidateSelection();
            old = Win32.updateRegion(control);
            for (Rectangle header : headerRects(control))
                old.subtract(header);
            pendingControl = control;
            pendingOld = old;
        }

        /** Слушатель контрола: после слушателей EDT. */
        private void after(MoxelControl control)
        {
            Region old = pendingOld;
            if (pendingControl != control || old == null)
                return;
            pendingControl = null;
            pendingOld = null;
            Region all = null;
            try
            {
                if (control.isDisposed())
                    return;
                all = Win32.updateRegion(control);
                if (all.isEmpty())
                    return;
                List<Rectangle> headers = headerRects(control);
                for (Rectangle header : headers)
                    all.subtract(header);
                Rectangle oldPlace = old.getBounds();
                all.subtract(old);
                Rectangle newPlace = all.getBounds();
                Rectangle client = control.getClientArea();
                long limit = (long) client.width * client.height / 2;
                if ((long) oldPlace.width * oldPlace.height > limit || (long) newPlace.width * newPlace.height > limit)
                    return;
                List<Rectangle> pieces = new ArrayList<>();
                addPiece(pieces, oldPlace, 1);
                addPiece(pieces, newPlace, 1);
                // Расширение на 1 px нужно только рамке ячейки. Его проекция на шапки
                // создаёт лишние полосы на всю высоту/ширину соседней шапки.
                for (Rectangle cell : new Rectangle[] { oldPlace, newPlace })
                {
                    if (cell.width <= 0 || cell.height <= 0)
                        continue;
                    for (Rectangle header : headers)
                    {
                        addPiece(pieces, header.intersection(new Rectangle(cell.x, header.y, cell.width, header.height)), 0);
                        addPiece(pieces, header.intersection(new Rectangle(header.x, cell.y, header.width, cell.height)), 0);
                    }
                }
                Win32.validateAll(control);
                for (Rectangle piece : pieces)
                {
                    if (control.isDisposed())
                        return;
                    control.redraw(piece.x, piece.y, piece.width, piece.height, false);
                    control.update();
                }
            }
            catch (RuntimeException | LinkageError e)
            {
                if (!control.isDisposed())
                    control.redraw();
            }
            finally
            {
                if (all != null)
                    all.dispose();
                old.dispose();
            }
        }

        private static void addPiece(List<Rectangle> pieces, Rectangle rect, int inflate)
        {
            if (rect == null || rect.width <= 0 || rect.height <= 0)
                return;
            Rectangle piece = new Rectangle(rect.x - inflate, rect.y - inflate,
                rect.width + 2 * inflate, rect.height + 2 * inflate);
            // При переходе по строкам обе ячейки проецируются в одну шапку столбца;
            // при переходе по столбцам — в одну шапку строки. Рисуем такой участок один раз.
            if (!pieces.contains(piece))
                pieces.add(piece);
        }

        /** Области шапок строк и столбцов в координатах контрола; пусто, если поле EDT недоступно. */
        private static List<Rectangle> headerRects(MoxelControl control)
        {
            List<Rectangle> result = new ArrayList<>();
            Object areas = Global.getField(control, "headerAreas"); //$NON-NLS-1$
            if (!(areas instanceof List<?>))
                return result;
            for (Object area : (List<?>) areas)
            {
                if (!(area instanceof HeaderArea))
                    continue;
                Rectangle r = ((HeaderArea) area).getDevicePosition();
                if (r != null && r.width > 0 && r.height > 0)
                    result.add(new Rectangle(r.x, r.y, r.width, r.height));
            }
            return result;
        }

        /** Вызовы Win32 — в отдельном классе, чтобы не грузить {@code OS} на других платформах. */
        private static final class Win32
        {
            /** Помеченная к перерисовке область контрола; вызывающий освобождает. */
            static Region updateRegion(Control control)
            {
                Region region = new Region(control.getDisplay());
                org.eclipse.swt.internal.win32.OS.GetUpdateRgn(control.handle, region.handle, false);
                return region;
            }

            static void validateAll(Control control)
            {
                org.eclipse.swt.internal.win32.OS.ValidateRect(control.handle, null);
            }
        }
    }

    /** NamedAreasDialog использует drawingId - 1 как индекс списка рисунков. */
    private static final class NamedAreasDialogHook implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.moxel.ui.editor.dialogs.NamedAreasDialog"; //$NON-NLS-1$
        private static final String NAMED_ITEM = "com/_1c/g5/v8/dt/moxel/NamedItem"; //$NON-NLS-1$
        private static final String CONTROL_DESC = "Lcom/_1c/g5/v8/dt/moxel/ui/editor/MoxelControl;"; //$NON-NLS-1$
        private static final AtomicBoolean installed = new AtomicBoolean();

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            Bundle bundle = FrameworkUtil.getBundle(MoxelEditorHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context != null)
                context.registerService(WeavingHook.class, new NamedAreasDialogHook(), null);
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (!TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(wovenClass.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] namedItemReads = { 0 };
                int[] drawingIdReads = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"goToCurrentSelection".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String desc, boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                if (opcode == Opcodes.INVOKEINTERFACE && (NAMED_ITEM + "Drawing").equals(owner) //$NON-NLS-1$
                                    && "getDrawingId".equals(method) && "()I".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                                    drawingIdReads[0]++;
                                if (opcode == Opcodes.INVOKEVIRTUAL
                                    && "com/_1c/g5/v8/dt/moxel/sheet/NamedItemInfo".equals(owner) //$NON-NLS-1$
                                    && "getNamedItem".equals(method) && ("()L" + NAMED_ITEM + ";").equals(desc) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                    && ++namedItemReads[0] == 1)
                                    emitDrawingSelection(mv);
                            }
                        };
                    }
                }, 0);
                if (namedItemReads[0] == 4 && drawingIdReads[0] == 1)
                {
                    wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                    wovenClass.setBytes(writer.toByteArray());
                }
                else
                    Global.tempLog("moxel-named-drawing", "Dialog bytecode does not match"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError e)
            {
                Global.tempLog("moxel-named-drawing", "Cannot weave dialog: " + e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void emitDrawingSelection(MethodVisitor mv)
        {
            // Первый getNamedItem уже проверил выделение в диалоге. Оставляем его результат для EDT.
            Label useOriginal = new Label();
            mv.visitInsn(Opcodes.DUP);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'), "control", CONTROL_DESC); //$NON-NLS-1$
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/MoxelEditorHook", "selectNamedDrawing", //$NON-NLS-1$ //$NON-NLS-2$
                "(L" + NAMED_ITEM + ";" + CONTROL_DESC + ")Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitJumpInsn(Opcodes.IFEQ, useOriginal);
            mv.visitInsn(Opcodes.POP);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(useOriginal);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { NAMED_ITEM });
        }
    }

    /** Сохранение прокрутки при изменении ячеек с фиксацией таблицы (issue 796). */
    private static final class FixedTableScrollSupport implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.moxel.ui.editor.MoxelControl"; //$NON-NLS-1$
        private static final String OWNER = TARGET.replace('.', '/');
        private static final String KEEP_SCROLL = "comfort$positionViewPortsAfterChange"; //$NON-NLS-1$
        private static final AtomicBoolean installed = new AtomicBoolean();

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            Bundle bundle = FrameworkUtil.getBundle(MoxelEditorHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context != null)
                context.registerService(WeavingHook.class, new FixedTableScrollSupport(), null);
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (!TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                byte[] patched = transform(wovenClass.getBytes());
                if (patched != null)
                    wovenClass.setBytes(patched);
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Класс другой версии EDT — остаётся штатное поведение.
            }
        }

        /**
         * EDT 2025/2026: SheetAccessor.onChange ставит needUpdatePositions. В doPaint штатный
         * positionViewPorts сбрасывает четыре области на точку фиксации. Для этого вызова
         * копируем метод без setViewPortsSheetPositions: correctViewPortsSheetPositions
         * пересчитывает размеры от текущего begin каждой области. То же в onResize: при изменении
         * размера контрола (например, высоты поля) штатный метод тоже возвращал прокрутку в начало.
         * Первичная раскладка, изменение фиксации и масштаба используют исходный метод.
         */
        private static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] patched = { 0, 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean paint = "doPaint".equals(name) //$NON-NLS-1$
                        && "(Lorg/eclipse/swt/events/PaintEvent;)V".equals(descriptor); //$NON-NLS-1$
                    boolean resize = "onResize".equals(name) //$NON-NLS-1$
                        && "(Lorg/eclipse/swt/events/ControlEvent;)V".equals(descriptor); //$NON-NLS-1$
                    if (!paint && !resize)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String desc, boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && OWNER.equals(owner)
                                && "positionViewPorts".equals(method) && "()V".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                method = KEEP_SCROLL;
                                patched[0]++;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                }
            }, 0);
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    if (!"positionViewPorts".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return null;
                    MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE, KEEP_SCROLL,
                        descriptor, signature, exceptions);
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String desc, boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && OWNER.equals(owner)
                                && "setViewPortsSheetPositions".equals(method) && "()V".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitInsn(Opcodes.POP);
                                patched[1]++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                }
            }, 0);
            return patched[0] == 2 && patched[1] == 1 ? writer.toByteArray() : null;
        }
    }

    /**
     * Проект документа вне BM для {@code SheetAccessor} (#1015). Штатный приватный
     * {@code getV8Project(EObject)} находит проект только через BM-движок объекта; у документа,
     * загруженного из XML в собственный набор ресурсов, движка нет, и {@code MoxelControl.setDocument}
     * падает в {@code getDefaultViewMode}. Метод переименовывается, а на его месте — прямолинейный
     * (без ветвлений, кадры стека не нужны) вызов {@link BiFunction} из {@code System.getProperties()}
     * с результатом штатного метода: для документов, зарегистрированных окном объединения,
     * штатный {@code null} заменяется проектом сравнения, для остальных возвращается как есть.
     *
     * <p>Отрисовка: приватный {@code MoxelControl.onPaint} зовёт {@code doPaint} только внутри
     * {@code getBmModel().executeReadonlyTask}, а без BM-модели молча ничего не рисует. Для
     * зарегистрированных документов {@code onPaint} вызывает {@code doPaint} напрямую (документ —
     * обычный EMF, транзакция ему не нужна), для остальных — исходный метод.
     * Сигнатуры проверены в moxel 17 (EDT 2025.2) и 23 (EDT 2026.1).
     */
    private static final class DetachedSheetProjectSupport implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.moxel.sheet.SheetAccessor"; //$NON-NLS-1$
        private static final String OWNER = TARGET.replace('.', '/');
        private static final String CONTROL_TARGET = "com._1c.g5.v8.dt.moxel.ui.editor.MoxelControl"; //$NON-NLS-1$
        private static final String CONTROL_OWNER = CONTROL_TARGET.replace('.', '/');
        private static final String PAINT_DESCRIPTOR = "(Lorg/eclipse/swt/events/PaintEvent;)V"; //$NON-NLS-1$
        private static final String PAINT_STOCK = "comfort$onPaintStock"; //$NON-NLS-1$
        private static final String PROP_DETACHED_CONTROL = "tormozit.moxel.detachedSheetControl"; //$NON-NLS-1$
        private static final String METHOD = "getV8Project"; //$NON-NLS-1$
        private static final String DESCRIPTOR =
            "(Lorg/eclipse/emf/ecore/EObject;)Lcom/_1c/g5/v8/dt/core/platform/IV8Project;"; //$NON-NLS-1$
        private static final String STOCK = "comfort$getV8ProjectStock"; //$NON-NLS-1$
        private static final String PROP_RESOLVE = "tormozit.moxel.detachedSheetProject"; //$NON-NLS-1$
        private static final AtomicBoolean installed = new AtomicBoolean();
        private static final Map<EObject, IDtProject> PROJECTS =
            java.util.Collections.synchronizedMap(new WeakHashMap<>());

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            System.getProperties().put(PROP_RESOLVE,
                (BiFunction<Object, Object, Object>) DetachedSheetProjectSupport::resolve);
            System.getProperties().put(PROP_DETACHED_CONTROL,
                (java.util.function.Predicate<Object>) DetachedSheetProjectSupport::isDetachedControl);
            Bundle bundle = FrameworkUtil.getBundle(MoxelEditorHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context != null)
                context.registerService(WeavingHook.class, new DetachedSheetProjectSupport(), null);
        }

        static void register(SpreadsheetDocument document, IDtProject dtProject)
        {
            if (document != null && dtProject != null)
                PROJECTS.put(document, dtProject);
        }

        /** Вызывается вплетённым кодом: {@code stock} — результат штатного метода. */
        private static Object resolve(Object stock, Object object)
        {
            IDtProject dtProject = object instanceof EObject eObject ? PROJECTS.get(eObject) : null;
            if (dtProject == null)
                return stock;
            Object result = stock;
            if (stock == null)
            {
                try
                {
                    Object manager = Global.getServiceByClass(IV8ProjectManager.class);
                    result = manager instanceof IV8ProjectManager projects ? projects.getProject(dtProject) : null;
                }
                catch (RuntimeException | LinkageError e)
                {
                }
            }
            return result;
        }

        /**
         * Вызывается вплетённым {@code onPaint} на каждой отрисовке любого {@code MoxelControl}:
         * только поиск в слабом реестре, без вывода (путь отрисовки).
         */
        private static boolean isDetachedControl(Object control)
        {
            if (PROJECTS.isEmpty() || !(control instanceof MoxelControl moxel))
                return false;
            SheetAccessor sheet = moxel.getSheet();
            SpreadsheetDocument document = sheet != null ? sheet.getDocument() : null;
            return document != null && PROJECTS.containsKey(document);
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (CONTROL_TARGET.equals(wovenClass.getClassName()))
            {
                weaveControl(wovenClass);
                return;
            }
            if (!TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(wovenClass.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        if (!METHOD.equals(name) || !DESCRIPTOR.equals(descriptor)
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return super.visitMethod(access, name, descriptor, signature, exceptions);
                        patched[0]++;
                        emitWrapper(super.visitMethod(access, name, descriptor, signature, exceptions));
                        int stockAccess = (access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
                        return super.visitMethod(stockAccess, STOCK, descriptor, signature, exceptions);
                    }
                }, 0);
                // Без логирования: вывод при определении чужого класса ломает саму подмену;
                // срабатывание видно по строкам resolve во временном логе.
                if (patched[0] == 1)
                    wovenClass.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError e)
            {
                // Класс другой версии EDT — остаётся штатное поведение.
            }
        }

        /** {@code onPaint} → обёртка; исходный метод сохраняется под {@link #PAINT_STOCK}. */
        private static void weaveControl(WovenClass wovenClass)
        {
            try
            {
                ClassReader reader = new ClassReader(wovenClass.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        if (!"onPaint".equals(name) || !PAINT_DESCRIPTOR.equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return super.visitMethod(access, name, descriptor, signature, exceptions);
                        patched[0]++;
                        emitPaintWrapper(super.visitMethod(access, name, descriptor, signature, exceptions));
                        int stockAccess = (access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
                        return super.visitMethod(stockAccess, PAINT_STOCK, descriptor, signature, exceptions);
                    }
                }, 0);
                if (patched[0] == 1)
                    wovenClass.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError e)
            {
                // Класс другой версии EDT — остаётся штатная отрисовка.
            }
        }

        /**
         * <pre>
         * if (((Predicate) System.getProperties().get(PROP)).test(this)) { doPaint(event); return; }
         * PAINT_STOCK(event);
         * </pre>
         * Локальные на ветвлении те же, что на входе ({@code this}, {@code event}) — кадр {@code F_SAME}.
         */
        private static void emitPaintWrapper(MethodVisitor mv)
        {
            mv.visitCode();
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(PROP_DETACHED_CONTROL);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
            Label stock = new Label();
            mv.visitJumpInsn(Opcodes.IFEQ, stock);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, CONTROL_OWNER, "doPaint", PAINT_DESCRIPTOR, false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(stock);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, CONTROL_OWNER, PAINT_STOCK, PAINT_DESCRIPTOR, false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        /**
         * {@code return (IV8Project) ((BiFunction) System.getProperties().get(PROP))
         *     .apply(this.STOCK(object), object);}
         */
        private static void emitWrapper(MethodVisitor mv)
        {
            mv.visitCode();
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(PROP_RESOLVE);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, OWNER, STOCK, DESCRIPTOR, false);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/core/platform/IV8Project"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /**
     * Очистка смешанного цвета (issue 689, EDT 2025/2026).
     * ColorComponent вызывает model.set(null) и scene.commit(this), но EmfValue.getChange()
     * возвращает NO_CHANGE для null → null. У смешанного выделения цвет уже null и unset,
     * поэтому штатный CellsPropertiesAdapter не получает уведомление о явной очистке.
     * После commit выполняем тот же eSet, что EmfValue.SetValueChange.apply(), только для
     * unset-цвета агрегата выделения. Адаптер EDT применяет форматирование через OperationsHelper
     * с сохранением штатной отмены. Для обычного цвета остаётся штатный commit.
     */
    private static final class ColorResetSupport implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.md.ui.aef.components.ColorComponent"; //$NON-NLS-1$
        private static final String COLOR_MODEL = "com._1c.g5.v8.dt.moxel.internal.ui.properties.models.EmfMoxelColorModel"; //$NON-NLS-1$
        private static final String PROP_RESET = "tormozit.moxel.clearMixedColor"; //$NON-NLS-1$
        private static final AtomicBoolean installed = new AtomicBoolean();

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            System.getProperties().put(PROP_RESET, (Consumer<Object>) ColorResetSupport::clearMixedColor);
            Bundle bundle = FrameworkUtil.getBundle(MoxelEditorHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context != null)
                context.registerService(WeavingHook.class, new ColorResetSupport(), null);
        }

        private static void clearMixedColor(Object model)
        {
            if (model == null || !COLOR_MODEL.equals(model.getClass().getName()))
                return;
            try
            {
                Object object = Global.invoke(model, "getObject"); //$NON-NLS-1$
                Object property = Global.invoke(model, "getProperty"); //$NON-NLS-1$
                if (!(object instanceof BaseFormattingCellProperties)
                    || !(object instanceof EObject aggregate) || !(property instanceof EStructuralFeature feature))
                    return;
                boolean color = feature == ContentPackage.Literals.BASE_FORMATTING_CELL_PROPERTIES__TEXT_COLOR
                    || feature == ContentPackage.Literals.BASE_FORMATTING_CELL_PROPERTIES__BACK_COLOR
                    || feature == ContentPackage.Literals.BASE_FORMATTING_CELL_PROPERTIES__BORDER_COLOR
                    || feature == ContentPackage.Literals.BASE_FORMATTING_CELL_PROPERTIES__PATTERN_COLOR;
                if (!color)
                    return;
                boolean isSet = aggregate.eIsSet(feature);
                Object current = aggregate.eGet(feature);
                if (!isSet && current == null)
                    aggregate.eSet(feature, null);
            }
            catch (RuntimeException | LinkageError e)
            {
                // Агрегат выделения уже недоступен — штатная обработка кнопки завершена.
            }
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (!TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(wovenClass.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"handleButtonClicked".equals(name) //$NON-NLS-1$
                            || !"(Lcom/_1c/g5/aef2/viewModels/IViewModel;)V".equals(descriptor)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String desc, boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                if (opcode == Opcodes.INVOKEINTERFACE
                                    && "com/_1c/g5/aef2/scenes/IScene".equals(owner) //$NON-NLS-1$
                                    && "commit".equals(method) //$NON-NLS-1$
                                    && "(Lcom/_1c/g5/aef2/components/IComponent;)V".equals(desc)) //$NON-NLS-1$
                                {
                                    emitClearCallback(mv);
                                    patched[0]++;
                                }
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1)
                    wovenClass.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError e)
            {
                // При несовместимом классе EDT оставляем штатный обработчик.
            }
        }

        /** Без зависимости бандла EDT от Комфорта, по принятому паттерну System.getProperties. */
        private static void emitClearCallback(MethodVisitor mv)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(PROP_RESET);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Consumer"); //$NON-NLS-1$
            Label skip = new Label();
            Label end = new Label();
            mv.visitJumpInsn(Opcodes.IFEQ, skip);
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET.replace('.', '/'), "getModel", //$NON-NLS-1$
                "()Lcom/_1c/g5/aef2/models/IModel;", false); //$NON-NLS-1$
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.GOTO, end);
            mv.visitLabel(skip);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
            mv.visitInsn(Opcodes.POP);
            mv.visitLabel(end);
            // Обе ветви приходят с пустым стеком; локальные исходного метода не меняются.
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
        }
    }

    /**
     * Обход ошибки EDT (issue 691). После вставки целого табличного документа {@link MoxelControl}
     * продолжает держать объекты модели, которые вставка заменила либо создала в откатанной транзакции,
     * и падает на каждой перерисовке («Object is removed» / «connected to a rolled back transaction»):
     * <ul>
     * <li>{@code ViewParameters.fixedColumnColumns} — вставка удаляет все столбцы документа и создаёт новые,
     * а в контроле остаётся удалённый объект — отрисовка падает, а сохранение записывает его в настройки
     * документа и падает с «Failed to persist reference value». Если объекта столбцов контрола больше нет
     * среди столбцов документа (сравнение по {@link IBmObject#bmGetId()}), подставляем актуальные столбцы
     * документа. Проверенные тупики: штатный {@link MoxelControl#refreshViewParameters()} читает из
     * настроек отображения документа объект-пустышку (вставка не обновляет и эту ссылку); сравнение по
     * {@code getColumnsId()} не работает — у удалённых и новых столбцов он одинаковый, а чтение удалённого
     * объекта не всегда даёт исключение;</li>
     * <li>{@code SheetAccessor.formatCache} / {@code formatsMap} — штатного сброса без удаления форматов
     * из модели нет, чистим поля напрямую; оба кэша ленивые и наполняются из модели заново.</li>
     * </ul>
     * То же делают отмена и повтор вставки (они снова подменяют столбцы и форматы), поэтому слушаем и их;
     * перед ними кэш форматов сбрасывается заранее: они читают форматы уже по ходу команды.
     * Слушаем команду, а не клавишу (см. правило про Ctrl+буква).
     */
    private static final class PasteCacheRepair implements IExecutionListener
    {
        private static final String PASTE_COMMAND = "org.eclipse.ui.edit.paste"; //$NON-NLS-1$
        private static final String UNDO_COMMAND = "org.eclipse.ui.edit.undo"; //$NON-NLS-1$
        private static final String REDO_COMMAND = "org.eclipse.ui.edit.redo"; //$NON-NLS-1$

        private MoxelEditor target;
        /** До вставки закреплённые столбцы контрола были основными столбцами документа. */
        private boolean fixedWasMain;
        /** Идентификатор закреплённых столбцов контрола до вставки (для неосновных столбцов). */
        private UUID fixedColumnsId;

        /**
         * {@code true} только для бандла moxel старой EDT (major {@code < 18}, EDT 2025.2). В EDT 2026.1
         * вставка работает правильно — там слушатель не ставится вовсе, чтобы ничего не задеть.
         */
        private static boolean isAffectedEdt()
        {
            Bundle moxel = Platform.getBundle("com._1c.g5.v8.dt.moxel"); //$NON-NLS-1$
            Version version = moxel != null ? moxel.getVersion() : null;
            return version != null && version.getMajor() < 18;
        }

        static void install()
        {
            if (!isAffectedEdt())
                return;
            ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commandService == null)
                return;
            commandService.addExecutionListener(new PasteCacheRepair());
        }

        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            if (!isWatched(commandId)) return;
            target = activeMoxelEditor();
            fixedWasMain = false;
            fixedColumnsId = null;
            MoxelControl control = getMoxelControl(target);
            if (control != null)
            {
                try
                {
                    Columns fixed = control.getFixedColumnColumns();
                    fixedWasMain = sameBmObject(fixed, control.getSheet().getDocument().getColumns());
                    if (fixed != null)
                        fixedColumnsId = readInTask(control, fixed::getColumnsId);
                }
                catch (RuntimeException e)
                {
                    // Столбцы контрола не прочитаны — чинить будет нечего.
                }
            }
            // Отмена и повтор читают форматы уже по ходу команды, сразу после изменения модели:
            // кэш к этому моменту должен быть пуст, иначе сама команда падает с «Object is removed».
            if (control != null && !PASTE_COMMAND.equals(commandId))
                clearFormatCache(control.getSheet());
        }

        /** Команды, после которых нужно починить кэши контрола. */
        private static boolean isWatched(String commandId)
        {
            return PASTE_COMMAND.equals(commandId) || UNDO_COMMAND.equals(commandId)
                || REDO_COMMAND.equals(commandId);
        }

        /** Сбрасывает ленивые кэши форматов {@link SheetAccessor}. */
        private static void clearFormatCache(SheetAccessor sheet)
        {
            Object formatCache = Global.getField(sheet, "formatCache"); //$NON-NLS-1$
            if (formatCache instanceof Map<?, ?>)
                ((Map<?, ?>) formatCache).clear();
            if (Global.getField(sheet, "formatsMap") != null) //$NON-NLS-1$
                Global.setFieldForce(sheet, "formatsMap", null); //$NON-NLS-1$
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            finish(commandId);
        }

        @Override
        public void postExecuteFailure(String commandId, ExecutionException exception)
        {
            finish(commandId);
        }

        @Override
        public void notHandled(String commandId, NotHandledException exception)
        {
            finish(commandId);
        }

        private void finish(String commandId)
        {
            if (!isWatched(commandId)) return;
            MoxelEditor editor = target;
            boolean wasMain = fixedWasMain;
            UUID columnsId = fixedColumnsId;
            target = null;
            fixedWasMain = false;
            fixedColumnsId = null;
            if (editor == null) return;
            repair(editor, wasMain, columnsId);
            // Операция вставки могла завершиться (или откатиться) позже самой команды.
            Display display = Display.getCurrent();
            if (display != null)
                display.asyncExec(() -> repair(editor, wasMain, columnsId));
        }

        /** Один и тот же объект модели BM (экземпляры Java вне и внутри транзакции различаются). */
        private static boolean sameBmObject(Object first, Object second)
        {
            return first instanceof IBmObject && second instanceof IBmObject
                && ((IBmObject) first).bmGetId() == ((IBmObject) second).bmGetId();
        }

        /**
         * Если объекта закреплённых столбцов контрола больше нет среди столбцов документа, подставляет
         * актуальные. Пишем в поле контрола, а не через {@link MoxelControl#setFixedColumnColumns}: тот
         * сразу меняет модель вне транзакции. В настройки документа живой объект запишет штатное сохранение.
         */
        private static void restoreFixedColumns(MoxelControl control, boolean wasMain, UUID columnsId)
        {
            try
            {
                Columns current = control.getFixedColumnColumns();
                if (current == null)
                    return;
                SpreadsheetDocument document = control.getSheet().getDocument();
                List<Columns> all = new ArrayList<>(document.getAllColumns());
                for (Columns each : all)
                    if (sameBmObject(current, each))
                        return;
                Columns fresh = null;
                if (!wasMain && columnsId != null)
                    for (Columns each : all)
                        if (columnsId.equals(each.getColumnsId()))
                        {
                            fresh = each;
                            break;
                        }
                if (fresh == null)
                    fresh = document.getColumns();
                if (fresh == null)
                    return;
                Object viewParameters = Global.getField(control, "viewParameters"); //$NON-NLS-1$
                if (viewParameters == null)
                    return;
                Global.setFieldForce(viewParameters, "fixedColumnColumns", fresh); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                // Столбцы документа недоступны — оставляем контрол как есть.
            }
        }

        private static <T> T readInTask(MoxelControl control, Supplier<T> reader)
        {
            IEditingContext context = control.getEditingContext();
            if (context == null) return reader.get();
            return context.executeReadonlyTask(new AbstractBmTask<T>("comfort.moxelPaste691") //$NON-NLS-1$
            {
                @Override
                public T execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    return reader.get();
                }
            }, new NullProgressMonitor());
        }

        private static MoxelEditor activeMoxelEditor()
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null || window.getActivePage() == null) return null;
            IEditorPart editor = window.getActivePage().getActiveEditor();
            if (editor instanceof MoxelEditor) return (MoxelEditor) editor;
            if (editor instanceof DtGranularEditor<?>)
                return moxelFromPage(((DtGranularEditor<?>) editor).getActivePageInstance());
            return null;
        }

        private static void repair(MoxelEditor editor, boolean wasMain, UUID columnsId)
        {
            MoxelControl control = getMoxelControl(editor);
            if (control == null || control.isDisposed())
                return;
            restoreFixedColumns(control, wasMain, columnsId);
            clearFormatCache(control.getSheet());
            control.redraw();
        }

    }

    /** Неблокирующее предложение сохранять фиксацию таблицы вместе с документом (issue 739). */
    private static final class FixTableSettingsOffer implements IExecutionListener
    {
        private static final String COMMAND = "com._1c.g5.v8.dt.moxel.ui.editor.commands.fixTable"; //$NON-NLS-1$
        private static final String TITLE = "Зафиксировать таблицу"; //$NON-NLS-1$
        private final Map<MoxelControl, Shell> offers = new WeakHashMap<>();
        private MoxelControl target;

        static void install()
        {
            ICommandService service = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (service != null)
                service.addExecutionListener(new FixTableSettingsOffer());
        }

        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            if (!COMMAND.equals(commandId)) return;
            target = getMoxelControl(PasteCacheRepair.activeMoxelEditor());
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            if (!COMMAND.equals(commandId)) return;
            MoxelControl control = target;
            target = null;
            if (control == null || control.isDisposed()) return;
            try
            {
                boolean fixed = control.getFixedRow() != 0
                    || (control.getFixedColumn() != 0 && control.getFixedColumnColumns() != null);
                boolean saving = PasteCacheRepair.readInTask(control,
                    () -> control.getSheet().getDocument().isSaveViewSettings());
                if (!fixed || saving)
                {
                    Shell old = offers.remove(control);
                    if (old != null && !old.isDisposed()) old.dispose();
                    return;
                }
                Shell old = offers.get(control);
                if (old != null && !old.isDisposed()) return;
                SheetAccessor sheet = control.getSheet();
                Shell offer = ToastNotification.show(TITLE,
                    "Фиксация таблицы не сохранится после закрытия документа. Включить «Сохранять настройки»?", //$NON-NLS-1$
                    10_000, () -> enableSaving(control, sheet), "Включить сохранение настроек"); //$NON-NLS-1$
                if (offer != null && !offer.isDisposed())
                {
                    offers.put(control, offer);
                    offer.addDisposeListener(e -> offers.remove(control, offer));
                    control.addDisposeListener(e ->
                    {
                        if (!offer.isDisposed()) offer.dispose();
                    });
                }
            }
            catch (RuntimeException e)
            {
                // Предложение не должно мешать штатной команде фиксации.
            }
        }

        private static void enableSaving(MoxelControl control, SheetAccessor sheet)
        {
            if (control.isDisposed() || control.getSheet() != sheet) return;
            IEditingContext context = control.getEditingContext();
            if (context == null) return;
            try
            {
                context.execute(new AbstractBmTask<Void>("Сохранять настройки") //$NON-NLS-1$
                {
                    @Override
                    public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        SpreadsheetDocument document = transaction.toTransactionObject(sheet.getDocument());
                        if (document.isSaveViewSettings()) return null;
                        // Как MoxelEditor.updateViewSettings: переносим текущее представление,
                        // иначе уведомление модели может восстановить прежнюю фиксацию.
                        ViewSettings settings = document.getViewSettings();
                        if (settings == null)
                        {
                            settings = MoxelFactory.eINSTANCE.createViewSettings();
                            document.setViewSettings(settings);
                        }
                        settings.setFixedRow(control.getFixedRow());
                        settings.setFixedColumn(control.getFixedColumn());
                        Columns columns = control.getFixedColumnColumns();
                        settings.setFixedColumnColumns(columns != null
                            ? transaction.toTransactionObject(columns) : null);
                        settings.setFixationPointRow(control.getFixationPointRow());
                        settings.setFixationPointColumn(control.getFixationPointColumn());
                        settings.setTopFixationPointRow(control.getTopFixationPointRow());
                        settings.setTopFixationPointColumn(control.getTopFixationPointColumn());
                        settings.setShowComments(control.getShowComments());
                        settings.setShowGrid(control.getShowGrid());
                        settings.setShowHeaders(control.getShowHeaders());
                        settings.setShowGroups(control.getShowGroups());
                        settings.setShowNames(control.getShowNamedCells());
                        settings.setShowNamedRowsAndColumns(control.getShowNamedRowsColumns());
                        settings.setBlackAndWhite(control.getBlackWhiteMode());
                        document.setSaveViewSettings(true);
                        return null;
                    }
                }, new NullProgressMonitor());
                sheet.notifyChange(java.util.Collections.emptyList());
            }
            catch (RuntimeException e)
            {
                ToastNotification.show(TITLE, "Не удалось включить сохранение настроек документа"); //$NON-NLS-1$
            }
        }

        @Override
        public void postExecuteFailure(String commandId, ExecutionException exception)
        {
            if (!COMMAND.equals(commandId)) return;
            target = null;
        }

        @Override
        public void notHandled(String commandId, NotHandledException exception)
        {
            if (!COMMAND.equals(commandId)) return;
            target = null;
        }
    }

}
