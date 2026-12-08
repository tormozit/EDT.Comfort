package tormozit;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListenerWithChecks;
import org.eclipse.core.commands.IHandler;
import org.eclipse.core.commands.IHandler2;
import org.eclipse.core.commands.NotEnabledException;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.common.NotDefinedException;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.expressions.EvaluationContext;
import org.eclipse.core.expressions.IEvaluationContext;
import org.eclipse.core.resources.IProject;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.ISources;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.navigator.CommonNavigator;

import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.ScheduledJob;

/** Дополняет контекстное меню навигатора и упрощает единственную команду «Создать». */
public final class NavigatorMenuHook implements IStartup
{
    private static final String HOOK_MARKER = "tormozit.navigatorMenuHook"; //$NON-NLS-1$
    private static final String NEW_MENU_ID = "new.menu"; //$NON-NLS-1$
    private static final String COMPARE_COMMAND_ID =
        "com._1c.g5.v8.dt.compare.ui.openCompareWizard"; //$NON-NLS-1$
    private static final String SELECTION_ORDER = "tormozit.navigatorProjectSelectionOrder"; //$NON-NLS-1$
    private static final String SHOW_IN_COMPARISONS_ITEM = "tormozit.showInComparisonsItem"; //$NON-NLS-1$
    private static final String COMPARE_EDITOR_ID = "com._1c.g5.v8.dt.compare.ui.editor"; //$NON-NLS-1$
    private static boolean compareListenerInstalled;
    private static IHandler nativeCompareHandler;

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() ->
        {
            IWorkbench workbench = PlatformUI.getWorkbench();
            installCompareSelectionOrder(workbench);
            NavigatorCompareMergeSingleHandler.installParseBslModuleStructureMemory();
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

    private static void hookWindow(IWorkbenchWindow window)
    {
        for (IWorkbenchPage page : window.getPages())
            for (IViewReference reference : page.getViewReferences())
                tryHook(reference.getView(false));
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference reference) { tryHook(reference.getPart(false)); }
            @Override public void partVisible(IWorkbenchPartReference reference) { tryHook(reference.getPart(false)); }
            @Override public void partActivated(IWorkbenchPartReference reference) { tryHook(reference.getPart(false)); }
            @Override public void partBroughtToTop(IWorkbenchPartReference reference) {}
            @Override public void partClosed(IWorkbenchPartReference reference) {}
            @Override public void partDeactivated(IWorkbenchPartReference reference) {}
            @Override public void partHidden(IWorkbenchPartReference reference) {}
            @Override public void partInputChanged(IWorkbenchPartReference reference) {}
        });
    }

    private static void tryHook(IWorkbenchPart part)
    {
        if (!Global.isNavigatorPart(part) || !(part instanceof CommonNavigator navigator))
            return;
        var viewer = navigator.getCommonViewer();
        var tree = viewer.getTree();
        if (tree.getData(SELECTION_ORDER) == null)
        {
            ProjectSelectionOrder order = new ProjectSelectionOrder();
            tree.setData(SELECTION_ORDER, order);
            order.update(viewer.getStructuredSelection());
            viewer.addSelectionChangedListener(event ->
            {
                if (event.getSelection() instanceof IStructuredSelection selection)
                    order.update(selection);
            });
        }
        Menu menu = tree.getMenu();
        if (menu == null || menu.isDisposed() || Boolean.TRUE.equals(menu.getData(HOOK_MARKER)))
            return;
        // Слушатель JFace уже зарегистрирован: к этому моменту EDT наполнила меню
        // для текущего выделения, включая доступность действий создания.
        menu.addListener(SWT.Show, event ->
        {
            flattenSingleCreate(menu);
            fillShowInComparisons(menu, viewer.getStructuredSelection());
            OpenHandlerMenu.fill(menu, viewer.getStructuredSelection());
            OpenTemplatePreviewMenu.fill(menu, viewer.getStructuredSelection());
        });
        menu.setData(HOOK_MARKER, Boolean.TRUE);
    }

    /** Переход к процедуре из свойства-обработчика: метод HTTP-сервиса, регламентное задание. */
    private static final class OpenHandlerMenu
    {
        private static final String ITEM_KEY = "tormozit.mdHandlerOpen"; //$NON-NLS-1$

        static void fill(Menu menu, IStructuredSelection selection)
        {
            if (menu.getData(ITEM_KEY) instanceof MenuItem previous && !previous.isDisposed())
                previous.dispose();
            menu.setData(ITEM_KEY, null);
            if (selection.size() != 1)
                return;
            EObject object = NavigatorElementModels.resolveEObject(selection.getFirstElement());
            if (object == null || !MdHandlerOpenHandler.isSupported(object))
                return;
            MenuItem item = new MenuItem(menu, SWT.PUSH, insertIndex(menu));
            item.setText(MdHandlerOpenHandler.ITEM_TEXT);
            Image icon = MdHandlerOpenHandler.icon();
            if (icon != null)
                item.setImage(icon);
            ComfortSubmenuHelper.setMenuItemTooltip(item, object instanceof ScheduledJob
                ? "Перейти к процедуре из свойства «Имя метода» регламентного задания" //$NON-NLS-1$
                : "Перейти к функции-обработчику метода HTTP-сервиса"); //$NON-NLS-1$
            item.setEnabled(MdHandlerOpenHandler.hasHandler(object));
            item.addListener(SWT.Selection, event -> MdHandlerOpenHandler.open(object));
            menu.setData(ITEM_KEY, item);
        }

        /** После «Создать», как штатное «Открыть модуль» у сервиса. */
        private static int insertIndex(Menu menu)
        {
            MenuItem[] items = menu.getItems();
            for (int i = 0; i < items.length; i++)
            {
                if (items[i].getData() instanceof IContributionItem contribution
                    && NEW_MENU_ID.equals(contribution.getId()))
                {
                    int index = i + 1;
                    while (index < items.length && (items[index].getStyle() & SWT.SEPARATOR) != 0)
                        index++;
                    return index;
                }
            }
            return 0;
        }
    }

    /** «Открыть готовый текст» у текстового макета (#868): редактор макета на вкладке «Готовый текст». */
    private static final class OpenTemplatePreviewMenu
    {
        private static final String ITEM_KEY = "tormozit.textTemplatePreviewOpen"; //$NON-NLS-1$

        static void fill(Menu menu, IStructuredSelection selection)
        {
            if (menu.getData(ITEM_KEY) instanceof MenuItem previous && !previous.isDisposed())
                previous.dispose();
            menu.setData(ITEM_KEY, null);
            if (selection.size() != 1)
                return;
            EObject object = NavigatorElementModels.resolveEObject(selection.getFirstElement());
            if (!TextTemplateFormatPagesHook.isTextTemplate(object))
                return;
            BasicTemplate template = (BasicTemplate)object;
            FormattedTextEditor.Format format =TextTemplateFormatPagesHook.formatOf(template);
            // Формат не определён (файл не найден) — даём открыть: редактор сам скажет, есть ли готовый текст.
            boolean available = format == null || format.hasPreview();
            MenuItem item = new MenuItem(menu, SWT.PUSH, OpenHandlerMenu.insertIndex(menu));
            item.setText(TextTemplateFormatPagesHook.OPEN_PREVIEW_TEXT);
            ComfortSubmenuHelper.setMenuItemTooltip(item, available
                ? "Открыть макет на вкладке «Готовый текст» — оформленный документ Markdown или HTML" //$NON-NLS-1$
                : "Недоступно: у формата «" + format.title + "» нет готового текста. " //$NON-NLS-1$ //$NON-NLS-2$
                    + "Готовый текст есть у Markdown и HTML — формат выбирается на вкладке «Сырой текст»."); //$NON-NLS-1$
            item.setEnabled(available);
            item.addListener(SWT.Selection, event -> TextTemplateFormatPagesHook.openPreview(template));
            menu.setData(ITEM_KEY, item);
        }
    }

    private static void fillShowInComparisons(Menu menu, IStructuredSelection selection)
    {
        if (menu.getData(SHOW_IN_COMPARISONS_ITEM) instanceof MenuItem previous && !previous.isDisposed())
            previous.dispose();
        menu.setData(SHOW_IN_COMPARISONS_ITEM, null);
        if (selection.size() != 1)
            return;
        String fullName = GetRef.fullNameFromNavigatorElement(selection.getFirstElement());
        if (fullName == null || fullName.isBlank())
            return;
        String fqn = MdTypeMapping.anyFullNameToBmFqn(fullName);
        if (fqn == null || fqn.isBlank())
            return;

        Menu comfortSub = ComfortSubmenuHelper.findOrCreateNavigatorComfortSubmenu(menu, menu.getShell());
        if (comfortSub == null || comfortSub.isDisposed())
            return;
        MenuItem item = ComfortSubmenuHelper.createSortedMenuItem(comfortSub, SWT.PUSH,
            "Показать в сравнениях"); //$NON-NLS-1$
        item.setImage(ComfortSubmenuHelper.pluginImage("com._1c.g5.v8.dt.compare.ui", //$NON-NLS-1$
            "icons/etool16/compare_with.png")); //$NON-NLS-1$
        ComfortSubmenuHelper.setMenuItemTooltip(item,
            "Выделить объект во всех открытых редакторах сравнения конфигураций"); //$NON-NLS-1$
        item.setEnabled(!openComparisons().isEmpty());
        item.addListener(SWT.Selection, event -> showInComparisons(fqn));
        menu.setData(SHOW_IN_COMPARISONS_ITEM, item);
    }

    private static List<IEditorReference> openComparisons()
    {
        List<IEditorReference> editors = new ArrayList<>();
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
            for (IWorkbenchPage page : window.getPages())
                for (IEditorReference reference : page.getEditorReferences())
                    if (COMPARE_EDITOR_ID.equals(reference.getId()))
                        editors.add(reference);
        return editors;
    }

    private static void showInComparisons(String fqn)
    {
        List<IEditorReference> editors = openComparisons();
        int[] revealed = { 0 };
        CompareConfigSelectionListener.withoutNavigatorReveal(() ->
        {
            for (IEditorReference reference : editors)
            {
                try
                {
                    IEditorPart editor = reference.getEditor(true);
                    boolean found = CompareConfigMenuHook.revealObjectInTree(editor, fqn, revealed[0] == 0);
                    if (found)
                        revealed[0]++;
                }
                catch (RuntimeException e)
                {
                    // Недоступный редактор не мешает показу объекта в остальных сравнениях.
                }
            }
        });
        if (revealed[0] == 0)
            ToastNotification.show("Показать в сравнениях", //$NON-NLS-1$
                "Объект не найден в открытых сравнениях или его строка недоступна", 4000); //$NON-NLS-1$
    }

    /** Порядок добавления проектов в выделение, независимо от сортировки дерева SWT. */
    private static final class ProjectSelectionOrder
    {
        private final List<IProject> projects = new ArrayList<>();

        void update(IStructuredSelection selection)
        {
            List<IProject> selected = new ArrayList<>();
            for (Object element : selection.toList())
                if (element instanceof IProject project)
                    selected.add(project);
            projects.removeIf(project -> !selected.contains(project));
            for (IProject project : selected)
                if (!projects.contains(project))
                    projects.add(project);
        }

        IStructuredSelection ordered(IStructuredSelection selection)
        {
            if (selection.size() < 2 || selection.size() > 3
                || selection.size() != projects.size()
                || !projects.containsAll(selection.toList()))
                return null;
            return new StructuredSelection(new ArrayList<>(projects));
        }
    }

    private static void installCompareSelectionOrder(IWorkbench workbench)
    {
        if (compareListenerInstalled)
            return;
        ICommandService service = workbench.getService(ICommandService.class);
        if (service == null)
            return;
        service.addExecutionListener(new IExecutionListenerWithChecks()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event)
            {
                if (!COMPARE_COMMAND_ID.equals(commandId))
                    return;
                if (!(HandlerUtil.getActivePart(event) instanceof CommonNavigator navigator)
                    || !Global.isNavigatorPart(navigator)
                    || !(event.getApplicationContext() instanceof IEvaluationContext context))
                    return;
                NavigatorCompareMergeSingleHandler.captureModuleMethod(event);
                Object data = navigator.getCommonViewer().getTree().getData(SELECTION_ORDER);
                if (!(data instanceof ProjectSelectionOrder order))
                    return;
                IStructuredSelection selection = order.ordered(HandlerUtil.getCurrentStructuredSelection(event));
                if (selection == null)
                    return;
                Command command = event.getCommand();
                if (command.getHandler() == null || command.getHandler() instanceof OrderedCompareHandler)
                    return;
                command.setHandler(new OrderedCompareHandler(command, context, selection));
            }

            private void restore(String commandId)
            {
                if (COMPARE_COMMAND_ID.equals(commandId)
                    && service.getCommand(commandId).getHandler() instanceof OrderedCompareHandler handler)
                    handler.restore();
            }

            private void finish(String commandId)
            {
                restore(commandId);
                if (COMPARE_COMMAND_ID.equals(commandId))
                    NavigatorCompareMergeSingleHandler.discardPendingMethod();
            }

            @Override public void postExecuteSuccess(String commandId, Object result) { finish(commandId); }
            @Override public void postExecuteFailure(String commandId, ExecutionException error) { finish(commandId); }
            @Override public void notHandled(String commandId, NotHandledException error) { finish(commandId); }
            @Override public void notEnabled(String commandId, NotEnabledException error) { finish(commandId); }
            @Override public void notDefined(String commandId, NotDefinedException error) { finish(commandId); }
        });
        compareListenerInstalled = true;
    }

    private static IHandler nativeCompareHandler() throws ExecutionException
    {
        if (nativeCompareHandler != null)
            return nativeCompareHandler;
        // Ровно тот defaultHandler и Guice-фабрика, которые объявлены самой EDT.
        // Command.getHandler() возвращает e4-прослойку, теряющую наш контекст.
        for (IConfigurationElement element : Platform.getExtensionRegistry()
            .getConfigurationElementsFor("org.eclipse.ui.commands")) //$NON-NLS-1$
        {
            if (!"command".equals(element.getName()) //$NON-NLS-1$
                || !COMPARE_COMMAND_ID.equals(element.getAttribute("id"))) //$NON-NLS-1$
                continue;
            try
            {
                Object handler = element.createExecutableExtension("defaultHandler"); //$NON-NLS-1$
                if (handler instanceof IHandler nativeHandler)
                {
                    nativeCompareHandler = nativeHandler;
                    return nativeHandler;
                }
            }
            catch (CoreException error)
            {
                throw new ExecutionException("Не удалось получить обработчик сравнения EDT", error); //$NON-NLS-1$
            }
        }
        throw new ExecutionException("Не найден обработчик сравнения EDT"); //$NON-NLS-1$
    }

    /** Подменяет контекст одного вызова, сохраняя штатный мастер EDT. */
    private static final class OrderedCompareHandler extends AbstractHandler
    {
        private final Command command;
        private final IHandler original;
        private final IEvaluationContext context;
        private final IStructuredSelection selection;

        OrderedCompareHandler(Command command, IEvaluationContext context, IStructuredSelection selection)
        {
            this.command = command;
            this.original = command.getHandler();
            this.context = context;
            this.selection = selection;
        }

        @Override public boolean isEnabled() { return original.isEnabled(); }
        @Override public boolean isHandled() { return original.isHandled(); }

        @Override
        public void setEnabled(Object evaluationContext)
        {
            if (original instanceof IHandler2 handler)
                handler.setEnabled(evaluationContext);
        }

        @Override
        public Object execute(ExecutionEvent event) throws ExecutionException
        {
            // Восстанавливаем до модального мастера: вложенные команды обычные.
            restore();
            IEvaluationContext orderedContext = new EvaluationContext(context, selection);
            orderedContext.addVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME, selection);
            try
            {
                IHandler handler = nativeCompareHandler();
                return handler.execute(new ExecutionEvent(command, event.getParameters(),
                    event.getTrigger(), orderedContext));
            }
            catch (Exception error)
            {
                throw new ExecutionException("Не удалось открыть сравнение проектов", error); //$NON-NLS-1$
            }
        }

        void restore()
        {
            if (command.getHandler() == this)
                command.setHandler(original);
        }
    }

    private static void flattenSingleCreate(Menu menu)
    {
        for (MenuItem item : menu.getItems())
        {
            if (!(item.getData() instanceof MenuManager submenu)
                || !NEW_MENU_ID.equals(submenu.getId())
                || !(submenu.getParent() instanceof IMenuManager parent))
                continue;

            // NewActionProvider.fillContextMenu заполняет модель сразу; разделители
            // и маркеры групп не являются вариантами создания.
            IContributionItem only = null;
            for (IContributionItem child : submenu.getItems())
            {
                if (!child.isVisible() || child.isSeparator() || child.isGroupMarker())
                    continue;
                if (only != null)
                    return;
                only = child;
            }
            if (!(only instanceof ActionContributionItem actionItem)
                || actionItem.getAction().getStyle() != IAction.AS_PUSH_BUTTON)
                return;

            // Новый contribution использует то же действие EDT. Сам исходный
            // contribution переносить нельзя: он владеет виджетом подменю.
            submenu.updateAll(true);
            ImageData imageData = null;
            if (actionItem.getWidget() instanceof MenuItem original)
            {
                Image image = original.getImage();
                if (image != null && !image.isDisposed())
                    imageData = image.getImageData();
            }
            ActionContributionItem direct = new SingleCreateContribution(
                actionItem.getAction(), submenu.getMenuText(), imageData);
            parent.insertBefore(NEW_MENU_ID, direct);
            parent.remove(submenu);
            // Меняем только этот SWT-пункт. parent.update удалил бы пункты,
            // добавленные другими хуками прямо в SWT-меню (включая «Комфорт»).
            direct.fill(menu, menu.indexOf(item));
            item.dispose();
            submenu.dispose();
            return;
        }
    }

    /** Сохраняет подпись «Создать» и штатное действие, включая обработку событий JFace. */
    private static final class SingleCreateContribution extends ActionContributionItem
    {
        private final String menuText;
        private final ImageData imageData;
        private Image preservedImage;

        SingleCreateContribution(IAction action, String menuText, ImageData imageData)
        {
            super(action);
            this.menuText = menuText;
            this.imageData = imageData;
            setId(NEW_MENU_ID);
        }

        @Override
        public void update(String propertyName)
        {
            super.update(propertyName);
            if (getWidget() instanceof MenuItem item && !item.isDisposed())
            {
                if (imageData != null)
                {
                    if (preservedImage == null || preservedImage.isDisposed())
                    {
                        Image image = new Image(item.getDisplay(), imageData);
                        preservedImage = image;
                        item.addListener(SWT.Dispose, event -> image.dispose());
                    }
                    // Копия не зависит от ресурса уничтожаемого подменю.
                    item.setImage(preservedImage);
                }
                // Акселератор штатного действия остаётся виден справа от подписи.
                String text = item.getText();
                int tab = text.indexOf('\t');
                item.setText(menuText + (tab < 0 ? "" : text.substring(tab))); //$NON-NLS-1$
                ComfortSubmenuHelper.setMenuItemTooltip(item,
                    "Создать: " + getAction().getText().replace("&", "")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
        }
    }
}
