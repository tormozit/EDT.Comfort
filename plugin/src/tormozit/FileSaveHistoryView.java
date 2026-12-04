package tormozit;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.dialogs.IPageChangeProvider;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.resource.ImageRegistry;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.team.internal.ui.history.GenericHistoryView;
import org.eclipse.team.internal.ui.history.LocalHistoryPage;
import org.eclipse.team.ui.history.IHistoryPageSite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartConstants;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.SubActionBars;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.ui.part.IPageSite;
import org.eclipse.ui.part.PageSite;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.IViewDescriptor;

import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.form.ui.editor.FormEditor;
import com._1c.g5.v8.dt.form.ui.editor.FormEditorPage;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;

/** Штатная локальная история Eclipse в отдельной панели. */
public final class FileSaveHistoryView extends ViewPart
{
    private static final String VIEW_ID = "tormozit.FileSaveHistoryView"; //$NON-NLS-1$
    private static final String TITLE = "История сохранений"; //$NON-NLS-1$
    private static final String LINK_WITH_EDITOR = "linkWithEditor"; //$NON-NLS-1$
    private static final String FORM_FILE_NAME = "Form.form"; //$NON-NLS-1$
    private static final Set<GenericHistoryView> STOCK_VIEWS = Collections.newSetFromMap(new WeakHashMap<>());

    private final StackLayout layout = new StackLayout();
    private Composite host;
    private HistoryPage historyPage;
    private boolean linkWithEditor;
    private IEditorPart linkedEditor;
    private IWorkbenchPartReference linkedEditorReference;
    private final IPageChangedListener editorPageListener = event -> updateFromLinkedEditor();
    private final IPartListener2 editorListener = new IPartListener2()
    {
        @Override
        public void partActivated(IWorkbenchPartReference ref)
        {
            if (ref.getPart(false) instanceof IEditorPart editor)
                followEditor(editor);
        }

        @Override
        public void partInputChanged(IWorkbenchPartReference ref)
        {
            if (ref == linkedEditorReference)
                updateFromLinkedEditor();
        }

        @Override
        public void partClosed(IWorkbenchPartReference ref)
        {
            if (ref == linkedEditorReference)
                followEditor(null);
        }
    };

    static void hookStockHistoryTitle(IViewPart view, Display display)
    {
        if (view instanceof GenericHistoryView history && STOCK_VIEWS.add(history))
        {
            StockHistoryTitle title = new StockHistoryTitle(history, display);
            history.addPropertyListener(title);
            title.schedule();
        }
    }

    static void addEditorMenuItem(Menu menu, IEditorPart editor, List<MenuItem> items)
    {
        IFile file = editorFile(editor);
        if (file != null && file.isAccessible())
            items.add(addMenuItem(menu, () -> open(editor.getSite().getPage(), file)));
    }

    private static IFile editorFile(IEditorPart editor)
    {
        IEditorInput input = editor == null ? null : editor.getEditorInput();
        return input == null ? null : input.getAdapter(IFile.class);
    }

    static void addNavigatorMenuItem(Menu menu, IStructuredSelection selection, List<MenuItem> items)
    {
        if (selection.size() != 1)
            return;
        Object element = selection.getFirstElement();
        Set<IFile> files = new LinkedHashSet<>();
        try
        {
            addAccessibleFile(files, NavigatorElementModels.adapt(element, IFile.class));
            if (!(element instanceof IFile))
            {
                EObject model = NavigatorElementModels.resolveEObject(element);
                IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
                if (lookup != null && model != null)
                {
                    if (model instanceof CommonModule commonModule && commonModule.getModule() != null)
                        addAccessibleFile(files, lookup.getPlatformResource(commonModule.getModule()));
                    addAccessibleFile(files, lookup.getPlatformResource(model));
                }
            }
        }
        catch (RuntimeException ignored)
        {
            // Команда остаётся доступной для файлов, которые уже удалось определить.
        }
        if (files.isEmpty())
            return;

        items.add(addMenuItem(menu, () ->
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return;
            IFile file = files.size() == 1 ? files.iterator().next() : chooseFile(window, files);
            if (file != null)
                open(window.getActivePage(), file);
        }));
    }

    private static void addAccessibleFile(Set<IFile> files, IFile file)
    {
        if (file != null && file.isAccessible())
            files.add(file);
    }

    private static IFile chooseFile(IWorkbenchWindow window, Set<IFile> files)
    {
        ElementListSelectionDialog dialog = new ElementListSelectionDialog(window.getShell(), new LabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((IFile) element).getProjectRelativePath().toPortableString();
            }
        });
        dialog.setTitle(Global.withPluginWindowTitle(TITLE));
        dialog.setMessage("Выберите файл, историю которого нужно показать");
        dialog.setElements(files.toArray(IFile[]::new));
        return dialog.open() == Window.OK ? (IFile) dialog.getFirstResult() : null;
    }

    private static MenuItem addMenuItem(Menu menu, Runnable action)
    {
        MenuItem item = ComfortSubmenuHelper.createSortedMenuItem(menu, SWT.PUSH, "Показать историю сохранений");
        ImageRegistry images = Activator.getDefault().getImageRegistry();
        if (images.getDescriptor(VIEW_ID) == null)
        {
            IViewDescriptor view = PlatformUI.getWorkbench().getViewRegistry().find(VIEW_ID);
            if (view != null)
                images.put(VIEW_ID, view.getImageDescriptor());
        }
        item.setImage(images.get(VIEW_ID));
        ComfortSubmenuHelper.setMenuItemTooltip(item, "Открыть предыдущие версии файла в панели «История сохранений»");
        item.addListener(SWT.Selection, event -> action.run());
        return item;
    }

    private static void open(IWorkbenchPage workbenchPage, IFile file)
    {
        if (workbenchPage == null || !file.isAccessible())
        {
            ToastNotification.show(TITLE, "Файл недоступен.");
            return;
        }
        try
        {
            FileSaveHistoryView view = (FileSaveHistoryView) workbenchPage.showView(
                VIEW_ID, null, IWorkbenchPage.VIEW_VISIBLE);
            view.showFile(file);
            workbenchPage.activate(view);
        }
        catch (PartInitException | RuntimeException | LinkageError ignored)
        {
            ToastNotification.show(TITLE, "Не удалось открыть историю сохранений файла.");
        }
    }

    @Override
    public void init(IViewSite site, IMemento memento) throws PartInitException
    {
        super.init(site, memento);
        linkWithEditor = memento != null && Boolean.TRUE.equals(memento.getBoolean(LINK_WITH_EDITOR));
    }

    @Override
    public void saveState(IMemento memento)
    {
        super.saveState(memento);
        memento.putBoolean(LINK_WITH_EDITOR, linkWithEditor);
    }

    @Override
    public void createPartControl(Composite parent)
    {
        host = parent;
        host.setLayout(layout);
        Label hint = new Label(host, SWT.WRAP);
        hint.setText("В меню «Комфорт» файла выберите «Показать историю сохранений».");
        layout.topControl = hint;

        Action linkAction = new Action("Связать с редактором", Action.AS_CHECK_BOX)
        {
            @Override
            public void run()
            {
                linkWithEditor = isChecked();
                updateEditorSubscription();
            }
        };
        ISharedImages images = PlatformUI.getWorkbench().getSharedImages();
        linkAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_ELCL_SYNCED));
        linkAction.setChecked(linkWithEditor);
        linkAction.setToolTipText(TooltipText.wrap(parent, "Показывать историю сохранений файла активного редактора"));
        getViewSite().getActionBars().getToolBarManager().add(linkAction);
        getViewSite().getActionBars().updateActionBars();
        if (linkWithEditor)
            updateEditorSubscription();
    }

    private void updateEditorSubscription()
    {
        IWorkbenchPage page = getViewSite().getPage();
        if (linkWithEditor)
        {
            page.addPartListener(editorListener);
            followEditor(page.getActiveEditor());
        }
        else
        {
            page.removePartListener(editorListener);
            followEditor(null);
        }
    }

    private void followEditor(IEditorPart editor)
    {
        if (editor != linkedEditor)
        {
            if (linkedEditor instanceof IPageChangeProvider previous)
                previous.removePageChangedListener(editorPageListener);
            linkedEditor = editor;
            linkedEditorReference = editor == null ? null : getViewSite().getPage().getReference(editor);
            if (linkedEditor instanceof IPageChangeProvider current)
                current.addPageChangedListener(editorPageListener);
        }
        updateFromLinkedEditor();
    }

    private void updateFromLinkedEditor()
    {
        if (linkedEditor == null || host == null || host.isDisposed())
            return;
        try
        {
            IFile file;
            if (linkedEditor instanceof FormEditor formEditor
                && formEditor.getActivePageInstance() instanceof FormEditorPage formPage)
                file = formFile(formPage);
            else
            {
                IEditorPart embedded = TextEditor.resolveTextEditor(linkedEditor);
                file = editorFile(embedded);
                if (file == null && embedded != linkedEditor)
                    file = editorFile(linkedEditor);
            }
            if (file != null && file.isAccessible() && (historyPage == null || !file.equals(historyPage.getInput())))
                showFile(file);
        }
        catch (RuntimeException | LinkageError ignored)
        {
            // При недоступном файле панель сохраняет ранее открытую историю.
        }
    }

    private static IFile formFile(FormEditorPage page)
    {
        EObject model = page.getModel();
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        IFile modelFile = null;
        IFile resourceFile = null;
        if (lookup != null && model != null && !model.eIsProxy())
        {
            modelFile = lookup.getPlatformResource(model);
            if ((modelFile == null || !FORM_FILE_NAME.equals(modelFile.getName())) && model.eResource() != null)
                resourceFile = lookup.getPlatformResource(model.eResource());
        }
        if (modelFile != null && FORM_FILE_NAME.equals(modelFile.getName()))
            return modelFile;
        return resourceFile != null && FORM_FILE_NAME.equals(resourceFile.getName()) ? resourceFile : null;
    }

    private void showFile(IFile file)
    {
        if (historyPage != null && file.equals(historyPage.getInput()))
        {
            historyPage.refresh();
            return;
        }

        HistoryPage next = new HistoryPage(getViewSite());
        try
        {
            next.createControl(host);
            next.setClickAction(true);
            if (!next.setInput(file))
                throw new IllegalStateException("Local history rejected " + file.getFullPath()); //$NON-NLS-1$
        }
        catch (RuntimeException | LinkageError e)
        {
            next.dispose();
            throw e;
        }

        // Фоновое чтение прежнего файла привязано к его странице и её виджету.
        // Уничтожаем страницу при смене файла, чтобы её результаты не попали в новый список.
        Control previous = layout.topControl;
        if (historyPage != null)
            historyPage.dispose();
        else
            previous.dispose();
        historyPage = next;
        next.site.activateContributions();
        setContentDescription(file.getFullPath().toPortableString());
        layout.topControl = next.getControl();
        host.layout();
    }

    @Override
    public void setFocus()
    {
        if (historyPage != null)
            historyPage.setFocus();
    }

    @Override
    public void dispose()
    {
        if (linkWithEditor)
        {
            getViewSite().getPage().removePartListener(editorListener);
            followEditor(null);
        }
        if (historyPage != null)
            historyPage.dispose();
        super.dispose();
    }

    private static final class StockHistoryTitle implements IPropertyListener
    {
        private final GenericHistoryView view;
        private final Display display;
        private boolean scheduled;

        StockHistoryTitle(GenericHistoryView view, Display display)
        {
            this.view = view;
            this.display = display;
        }

        @Override
        public void propertyChanged(Object source, int propertyId)
        {
            if (propertyId == IWorkbenchPartConstants.PROP_CONTENT_DESCRIPTION)
                schedule();
        }

        void schedule()
        {
            if (scheduled || display.isDisposed())
                return;
            // Eclipse присваивает заголовок во время создания или смены страницы.
            scheduled = true;
            display.asyncExec(this::update);
        }

        private void update()
        {
            try
            {
                if (!(view.getHistoryPage() instanceof LocalHistoryPage page)
                    || page.getControl() == null || page.getControl().isDisposed())
                    return;
                String path = page.getDescription();
                if (path != null && !path.equals(view.getContentDescription()))
                    Global.invokeVoid(view, "setContentDescription", path); //$NON-NLS-1$
            }
            catch (RuntimeException ignored)
            {
                // Штатная панель сама выставляет заголовок.
            }
            finally
            {
                scheduled = false;
            }
        }
    }

    private static final class HistoryPage extends LocalHistoryPage
    {
        private final HistorySite site;

        HistoryPage(IViewSite viewSite)
        {
            site = new HistorySite(viewSite);
            init(site);
            setSite(site);
        }

        @Override
        public void dispose()
        {
            super.dispose();
            Control control = getControl();
            if (control != null && !control.isDisposed())
                control.dispose();
            site.release();
        }
    }

    private static final class HistorySite extends PageSite implements IHistoryPageSite
    {
        HistorySite(IViewSite site)
        {
            super(site);
        }

        void activateContributions()
        {
            activate();
            ((SubActionBars) getActionBars()).activate();
            getActionBars().updateActionBars();
        }

        @Override
        public IPageSite getWorkbenchPageSite()
        {
            return this;
        }

        @Override
        public IWorkbenchPart getPart()
        {
            // Сравнение использует PageSite. Меню страницы живёт вместе с её деревом,
            // без повторной регистрации расширителей меню в панели при смене файла.
            return null;
        }

        @Override
        public void setFocus()
        {
            // Фокус передаёт FileSaveHistoryView.
        }

        @Override
        public boolean isModal()
        {
            return false;
        }

        @Override
        public IToolBarManager getToolBarManager()
        {
            return getActionBars().getToolBarManager();
        }

        void release()
        {
            deactivate();
            dispose();
        }
    }
}
