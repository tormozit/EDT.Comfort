package tormozit;

import java.text.Collator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import org.eclipse.core.commands.ParameterizedCommand;
import org.eclipse.jface.bindings.Binding;
import org.eclipse.jface.bindings.TriggerSequence;
import org.eclipse.jface.bindings.keys.KeySequence;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.navigator.CommonViewer;
import org.eclipse.ui.internal.keys.BindingService;
import org.eclipse.ui.keys.IBindingService;
import org.eclipse.ui.plugin.AbstractUIPlugin;

/**
 * Общее подменю «Комфорт» в контекстных menю (find-or-create, без дубликатов).
 */
final class ComfortSubmenuHelper
{
    static final String SUBMENU_TEXT = "Комфорт"; //$NON-NLS-1$
    static final String SUBMENU_MARKER = "tormozit.comfortSubmenu"; //$NON-NLS-1$
    static final String FIRST_ITEM_MARKER = "tormozit.comfortFirstItem"; //$NON-NLS-1$
    private static final String ROOT_COMMANDS_MARKER = "tormozit.comfortRootCommands"; //$NON-NLS-1$
    private static final String TOOLTIP_POSITION_MARKER = "tormozit.menuTooltipPosition"; //$NON-NLS-1$
    private static final String MENU_SORT_TEXT = "tormozit.comfort.menuSortText"; //$NON-NLS-1$

    /** Ключ данных подменю: выделение внешнего меню (см. {@link #fillExternalMenu}). */
    private static final String EXTERNAL_SELECTION_KEY = "tormozit.comfortSubmenu.selection"; //$NON-NLS-1$

    private static final String DEFAULT_SCHEME_ID =
            "org.eclipse.ui.defaultAcceleratorConfiguration"; //$NON-NLS-1$

    /**
     * Наполнители подменю «Комфорт» для меню, показывающих объекты метаданных вне дерева
     * навигатора. Регистрируются хуками навигатора; см. {@link #fillExternalMenu}.
     */
    private static final List<NavigatorMenuFiller> EXTERNAL_FILLERS = new CopyOnWriteArrayList<>();

    private ComfortSubmenuHelper() {}

    static Image viewImage(String viewId)
    {
        return menuImage(viewId, () -> {
            var view = PlatformUI.getWorkbench().getViewRegistry().find(viewId);
            return view != null ? view.getImageDescriptor() : null;
        });
    }

    static Image pluginImage(String pluginId, String path)
    {
        return menuImage(pluginId + ':' + path, () -> AbstractUIPlugin.imageDescriptorFromPlugin(pluginId, path));
    }

    private static Image menuImage(String key, Supplier<ImageDescriptor> descriptorSupplier)
    {
        var images = Activator.getDefault().getImageRegistry();
        if (images.getDescriptor(key) == null)
        {
            ImageDescriptor descriptor = descriptorSupplier.get();
            if (descriptor != null)
                images.put(key, descriptor);
        }
        return images.get(key);
    }

    /**
     * Наполнитель подменю «Комфорт» для стороннего меню.
     *
     * <p>Регистрируют только те хуки, чьи пункты осмысленны для объекта самого по себе.
     * Пункты, работающие с деревом навигатора (свернуть/развернуть узлы и т.п.),
     * не регистрируются — вне дерева им нечего делать.
     */
    interface NavigatorMenuFiller
    {
        void fill(NavigatorMenuContext context);
    }

    /** Что наполнять и для чего: меню, выделенные объекты и панель «Навигатор». */
    static final class NavigatorMenuContext
    {
        private final Menu menu;

        private final IViewPart navigator;

        private final IStructuredSelection selection;

        NavigatorMenuContext(Menu menu, IViewPart navigator, IStructuredSelection selection)
        {
            this.menu = menu;
            this.navigator = navigator;
            this.selection = selection;
        }

        Menu menu()
        {
            return menu;
        }

        IViewPart navigator()
        {
            return navigator;
        }

        /**
         * Выделение, для которого строится меню. Это <em>не</em> выделение дерева навигатора:
         * объект может быть скрыт фильтром, и тогда в дереве выделения нет вовсе.
         */
        IStructuredSelection selection()
        {
            return selection;
        }
    }

    /** Регистрация наполнителя; повторные вызовы одного хука безопасны — список без дублей. */
    static void addExternalMenuFiller(NavigatorMenuFiller filler)
    {
        if (filler != null && !EXTERNAL_FILLERS.contains(filler))
            EXTERNAL_FILLERS.add(filler);
    }

    /**
     * Наполняет подменю «Комфорт» стороннего меню теми же пунктами, что и в навигаторе.
     *
     * <p>Меню навигатора этот путь не использует: там каждый хук по-прежнему сам слушает
     * своё меню, поэтому дублей не возникает.
     *
     * <p>Выделение запоминается на самом подменю: наполнители читают его не сейчас, а когда
     * пользователь раскроет «Комфорт», — см. {@link #menuSelection}.
     */
    static void fillExternalMenu(Menu menu, IViewPart navigator, IStructuredSelection selection)
    {
        if (menu == null || menu.isDisposed() || selection == null || selection.isEmpty())
            return;

        // Подменю создаётся заранее, чтобы записать в него выделение: наполнители найдут
        // это же подменю (find-or-create) и прочитают выделение при его раскрытии.
        Menu comfortSub = findOrCreateComfortSubmenu(menu, menu.getShell());
        if (comfortSub == null || comfortSub.isDisposed())
            return;
        comfortSub.setData(EXTERNAL_SELECTION_KEY, selection);

        NavigatorMenuContext context = new NavigatorMenuContext(menu, navigator, selection);
        for (NavigatorMenuFiller filler : EXTERNAL_FILLERS)
        {
            try
            {
                filler.fill(context);
            }
            catch (Exception e)
            {
                Global.logError("ComfortSubmenuHelper", "external menu filler", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /**
     * Выделение, для которого строится подменю «Комфорт».
     *
     * <p>В меню навигатора это выделение дерева, как и раньше. Во внешнем меню строка объекта
     * в дереве может отсутствовать (скрыта фильтром), поэтому используется выделение,
     * записанное в {@link #fillExternalMenu}.
     */
    static ISelection menuSelection(Menu comfortSub, CommonViewer viewer)
    {
        Object external = comfortSub == null || comfortSub.isDisposed()
            ? null : comfortSub.getData(EXTERNAL_SELECTION_KEY);
        if (external instanceof IStructuredSelection selection)
            return selection;
        return viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed()
            ? StructuredSelection.EMPTY : viewer.getSelection();
    }

    /**
     * Текст пункта SWT-меню с колонкой сочетания клавиш ({@code label\tCtrl+…}).
     * Берёт effective-привязку из {@link IBindingService} для активного контекста.
     */
    static String menuItemTextWithKeyBinding(String label, String commandId)
    {
        return menuItemTextWithKeyBinding(label, commandId, null);
    }

    /**
     * То же с fallback по {@code contextId}, если active-bindings пусты
     * (например модальный «Редактор запроса»).
     */
    static String menuItemTextWithKeyBinding(String label, String commandId, String contextId)
    {
        if (label == null || commandId == null || commandId.isEmpty())
            return label;

        for (TriggerSequence sequence : resolveKeySequences(commandId, contextId))
        {
            if (sequence == null)
                continue;
            String formatted = sequence.format();
            if (formatted != null && !formatted.isEmpty())
                return label + '\t' + formatted;
        }
        return label;
    }

    /**
     * Текст {@link org.eclipse.swt.widgets.ToolItem} с сочетанием клавиш через пробел
     * ({@code label F2}) — таб в toolbar на Windows не даёт колонку.
     */
    static String toolbarItemTextWithKeyBinding(String label, String commandId)
    {
        return toolbarItemTextWithKeyBinding(label, commandId, null);
    }

    static String toolbarItemTextWithKeyBinding(String label, String commandId, String contextId)
    {
        if (label == null || commandId == null || commandId.isEmpty())
            return label;

        for (TriggerSequence sequence : resolveKeySequences(commandId, contextId))
        {
            if (sequence == null)
                continue;
            String formatted = sequence.format();
            if (formatted != null && !formatted.isEmpty())
                return label + ' ' + formatted;
        }
        return label;
    }

    static TriggerSequence[] resolveKeySequences(String commandId, String contextId)
    {
        Set<TriggerSequence> result = new LinkedHashSet<>();
        try
        {
            IBindingService bindingService =
                PlatformUI.getWorkbench().getService(IBindingService.class);
            if (bindingService != null)
            {
                TriggerSequence[] active = bindingService.getActiveBindingsFor(commandId);
                if (active != null)
                {
                    for (TriggerSequence sequence : active)
                    {
                        if (sequence != null)
                            result.add(sequence);
                    }
                }
            }

            if (contextId != null && !contextId.isBlank())
            {
                BindingService internal = resolveBindingServiceInternal(bindingService);
                if (internal != null)
                    collectConfiguredSequences(internal, commandId, contextId, result);
            }
        }
        catch (Exception ignored)
        {
        }
        return result.toArray(new TriggerSequence[0]);
    }

    private static BindingService resolveBindingServiceInternal(IBindingService bindingService)
    {
        if (bindingService instanceof BindingService internal)
            return internal;
        try
        {
            IBindingService service =
                PlatformUI.getWorkbench().getService(IBindingService.class);
            if (service instanceof BindingService internal)
                return internal;
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static void collectConfiguredSequences(
            BindingService bindingService,
            String commandId,
            String contextId,
            Set<TriggerSequence> result)
    {
        String activeScheme = bindingService.getActiveScheme() != null
            ? bindingService.getActiveScheme().getId()
            : DEFAULT_SCHEME_ID;
        String platform = bindingService.getPlatform();
        String locale = bindingService.getLocale();

        for (Binding binding : bindingService.getBindings())
        {
            if (binding == null)
                continue;
            String schemeId = binding.getSchemeId();
            if (!activeScheme.equals(schemeId) && !DEFAULT_SCHEME_ID.equals(schemeId))
                continue;
            if (!contextId.equals(binding.getContextId()))
                continue;

            ParameterizedCommand pc = binding.getParameterizedCommand();
            if (pc == null || !commandId.equals(pc.getId()))
                continue;
            if (!matchesPlatformLocale(binding, platform, locale))
                continue;

            TriggerSequence trigger = binding.getTriggerSequence();
            if (trigger != null)
                result.add(trigger);
        }
    }

    private static boolean matchesPlatformLocale(Binding binding, String platform, String locale)
    {
        String bindingPlatform = binding.getPlatform();
        if (bindingPlatform != null && !bindingPlatform.isBlank() && !bindingPlatform.equals(platform))
            return false;
        String bindingLocale = binding.getLocale();
        return bindingLocale == null || bindingLocale.isBlank() || bindingLocale.equals(locale);
    }

    /**
     * Ищет пункт «Open With» / «Open with» / «Открыть с помощью» (CASCADE) в меню навигатора.
     */
    static MenuItem findOpenWithCascade(Menu menu)
    {
        if (menu == null || menu.isDisposed())
            return null;
        for (MenuItem item : menu.getItems())
        {
            if (item.isDisposed() || (item.getStyle() & SWT.CASCADE) == 0)
                continue;
            String text = item.getText();
            if (text == null)
                continue;
            String normalized = text.replace("&", "").trim(); //$NON-NLS-1$ //$NON-NLS-2$
            if (normalized.equalsIgnoreCase("Open With") //$NON-NLS-1$
                    || normalized.equalsIgnoreCase("Open with") //$NON-NLS-1$
                    || normalized.equalsIgnoreCase("Открыть с помощью")) //$NON-NLS-1$
                return item;
        }
        return null;
    }

    /**
     * Возвращает anchor-элемент, после которого следует вставлять подменю «Комфорт» —
     * последний пункт группы edit (перед вторым разделителем после «Open With»).
     * Если определить позицию не удалось, возвращает {@code null} (вставка в конец).
     */
    static MenuItem findAnchorAfterEditGroup(Menu menu)
    {
        MenuItem openWith = findOpenWithCascade(menu);
        if (openWith == null || openWith.isDisposed())
            return null;
        MenuItem[] items = menu.getItems();
        int startIndex = menu.indexOf(openWith);
        if (startIndex < 0)
            return null;
        int separatorCount = 0;
        for (int i = startIndex + 1; i < items.length; i++)
        {
            if (items[i].isDisposed())
                continue;
            if ((items[i].getStyle() & SWT.SEPARATOR) != 0)
            {
                separatorCount++;
                if (separatorCount == 2)
                    return i > 0 ? items[i - 1] : null;
            }
        }
        return null;
    }

    static Menu findOrCreateComfortSubmenu(Menu parentMenu, Shell shell)
    {
        return findOrCreateComfortSubmenu(parentMenu, shell, null);
    }

    /**
     * Подменю навигатора всегда завершает контекстное меню отдельной группой.
     * Сохраняем экземпляр Menu: на нём уже зарегистрированы наполнители других хуков.
     */
    static Menu findOrCreateNavigatorComfortSubmenu(Menu parentMenu, Shell shell)
    {
        Menu sub = findOrCreateComfortSubmenu(parentMenu, shell);
        if (sub == null || sub.isDisposed() || sub == parentMenu)
            return sub;
        MenuItem root = sub.getParentItem();
        if (root == null || root.isDisposed())
            return sub;

        final String separatorMarker = "tormozit.navigatorComfortSeparator"; //$NON-NLS-1$
        // Удаляем только свой разделитель, если он остался на прежнем месте.
        for (MenuItem item : parentMenu.getItems())
            if (Boolean.TRUE.equals(item.getData(separatorMarker)))
                item.dispose();

        if (parentMenu.indexOf(root) != parentMenu.getItemCount() - 1)
        {
            root.setMenu(null);
            root.dispose();
            root = new MenuItem(parentMenu, SWT.CASCADE);
            root.setText(SUBMENU_TEXT);
            Image icon = Global.comfortIcon();
            if (icon != null)
                root.setImage(icon);
            root.setData(SUBMENU_MARKER, Boolean.TRUE);
            root.setMenu(sub);
        }
        int index = parentMenu.indexOf(root);
        if (index > 0 && (parentMenu.getItem(index - 1).getStyle() & SWT.SEPARATOR) == 0)
        {
            MenuItem separator = new MenuItem(parentMenu, SWT.SEPARATOR, index);
            separator.setData(separatorMarker, Boolean.TRUE);
        }
        return sub;
    }

    /** Все команды меню добавлены плагином: размещаем их в корне без каскадного пункта. */
    static void useRootForComfortCommands(Menu menu)
    {
        if (menu == null || menu.isDisposed())
            return;
        menu.setData(ROOT_COMMANDS_MARKER, Boolean.TRUE);
        // Корень меню не является подменю «Комфорт»: подпись в подсказках сохраняется.
        // Меню могло получить каскадный пункт до подключения страницы; следующие наполнители уже используют корень.
        for (MenuItem item : menu.getItems())
            if ((item.getStyle() & SWT.CASCADE) != 0 && Boolean.TRUE.equals(item.getData(SUBMENU_MARKER)))
            {
                Menu sub = item.getMenu();
                if (sub != null && !sub.isDisposed())
                    sub.dispose();
                item.dispose();
            }
        TreeCollapseOthers.ensureComfortMenuItem(menu);
        OutputListCommand.ensureComfortMenuItem(menu);
    }

    /**
     * Находит существующее подменю «Комфорт» в {@code parentMenu}, ничего не создавая.
     * Используется там, где новый пункт должен попадать в уже имеющееся подменю «Комфорт»
     * (например, в контекстном меню {@code BSLEditor}), но не должен провоцировать его
     * создание в меню, где подменю не предусмотрено (обычные текстовые поля и т.п.).
     */
    static Menu findExistingComfortSubmenu(Menu parentMenu)
    {
        if (parentMenu == null || parentMenu.isDisposed())
            return null;
        if (Boolean.TRUE.equals(parentMenu.getData(ROOT_COMMANDS_MARKER)))
            return parentMenu;
        for (MenuItem item : parentMenu.getItems())
        {
            if (item.isDisposed())
                continue;
            if (SUBMENU_TEXT.equals(item.getText()) && (item.getStyle() & SWT.CASCADE) != 0)
            {
                Menu sub = item.getMenu();
                if (sub != null && !sub.isDisposed())
                    return sub;
            }
            if (Boolean.TRUE.equals(item.getData(SUBMENU_MARKER)))
            {
                Menu sub = item.getMenu();
                if (sub != null && !sub.isDisposed())
                    return sub;
            }
        }
        return null;
    }

    /**
     * Находит существующее подменю «Комфорт» в {@code parentMenu} либо создаёт новое.
     * Если {@code anchor} не {@code null} и подменю не найдено, новый пункт вставляется
     * сразу после {@code anchor} (в противном случае — в конец).
     */
    static Menu findOrCreateComfortSubmenu(Menu parentMenu, Shell shell, MenuItem anchor)
    {
        if (parentMenu == null || parentMenu.isDisposed())
            return null;

        Menu existing = findExistingComfortSubmenu(parentMenu);
        if (existing != null)
        {
            TreeCollapseOthers.ensureComfortMenuItem(existing);
            OutputListCommand.ensureComfortMenuItem(existing);
            return existing;
        }

        int index = anchor != null && !anchor.isDisposed() && anchor.getParent() == parentMenu
            ? parentMenu.indexOf(anchor) + 1
            : -1;
        MenuItem comfortRoot = index >= 0
            ? new MenuItem(parentMenu, SWT.CASCADE, index)
            : new MenuItem(parentMenu, SWT.CASCADE);
        comfortRoot.setText(SUBMENU_TEXT);
        Image comfortIcon = Global.comfortIcon();
        if (comfortIcon != null)
            comfortRoot.setImage(comfortIcon);
        comfortRoot.setData(SUBMENU_MARKER, Boolean.TRUE);
        Menu comfortSub = new Menu(shell != null && !shell.isDisposed() ? shell : parentMenu.getShell(), SWT.DROP_DOWN);
        comfortRoot.setMenu(comfortSub);
        TreeCollapseOthers.ensureComfortMenuItem(comfortSub);
        OutputListCommand.ensureComfortMenuItem(comfortSub);
        // «Вывести список» мог лечь в корень, пока подменю ещё не было.
        OutputListCommand.moveRootItemToComfortSubmenu(parentMenu, comfortSub);
        return comfortSub;
    }

    private static final Collator RU_COLLATOR = createRuCollator();

    private static Collator createRuCollator()
    {
        Collator collator = Collator.getInstance(new Locale("ru")); //$NON-NLS-1$
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }

    /**
     * Создаёт пункт меню и сразу вставляет его в позицию, сохраняющую алфавитный порядок
     * пунктов подменю «Комфорт» (по видимой части текста, без колонки сочетания клавиш
     * после {@code \t}). Разделители ({@code SWT.SEPARATOR}) делят меню на независимо
     * сортируемые группы — новый пункт вставляется внутрь группы, к которой относится
     * последний элемент меню на момент вызова.
     *
     * <p><b>Используйте этот метод (а не {@code new MenuItem(comfortSub, ...)}) для всех
     * пунктов подменю «Комфорт»</b> — так порядок команд остаётся отсортированным
     * автоматически, в том числе для пунктов, добавляемых другими хуками в то же меню.
     * Текст пункта должен быть известен на момент создания (если он зависит от условия,
     * вычислите итоговую строку до вызова, а не через последующий {@code setText}).
     */
    static MenuItem createSortedMenuItem(Menu menu, int style, String text)
    {
        return createSortedMenuItem(menu, style, text, text);
    }

    /** Помещает связанную команду после основной с тем же ключом сортировки. */
    static MenuItem createSortedMenuItem(Menu menu, int style, String text, String sortText)
    {
        int index = findSortedInsertIndex(menu, sortText);
        MenuItem item = index >= 0 ? new MenuItem(menu, style, index) : new MenuItem(menu, style);
        item.setText(text);
        if (!text.equals(sortText))
            item.setData(MENU_SORT_TEXT, sortText);
        return item;
    }

    /**
     * Единственная точка решения про суффикс « (Комфорт)» в подсказке пункта контекстного меню.
     * Вызывать её вместо {@code item.setToolTipText(text + Global.pluginSignForTooltip())}: сам
     * пункт уже знает, где он лежит, — если внутри подменю «Комфорт», об авторстве говорит имя
     * подменю и суффикс не добавляется; в штатном меню (в т.ч. когда та же команда продублирована
     * в его корне) — добавляется. Текст всегда переносится через {@link TooltipText#wrap}.
     *
     * <p>{@code item} к моменту вызова уже создан в своём {@link Menu} (иначе никак), а пункт-каскад
     * «Комфорт» помечен маркером в {@link #findOrCreateComfortSubmenu} — проверка ниже надёжна.
     */
    static void setMenuItemTooltip(MenuItem item, String text)
    {
        if (item == null || item.isDisposed() || text == null || text.isEmpty())
            return;
        String full = isInsideComfortSubmenu(item) ? text : text + Global.pluginSignForTooltip();
        item.setToolTipText(TooltipText.wrap(item.getDisplay(), null, full));
        if ("win32".equals(SWT.getPlatform()) //$NON-NLS-1$
                && !Boolean.TRUE.equals(item.getData(TOOLTIP_POSITION_MARKER)))
        {
            item.setData(TOOLTIP_POSITION_MARKER, Boolean.TRUE);
            item.addListener(SWT.Arm, event -> updateTooltipPosition(item));
        }
    }

    /**
     * SWT Win32 3.124.200: Menu.wmTimer берёт прямоугольник по MenuItem.index,
     * записанному конструктором. Вставки перед пунктом это поле не обновляют.
     * SWT.Arm приходит до таймера подсказки, когда меню уже полностью заполнено.
     * Подтверждено Menu/MenuItem/Control в .tmp/bundles/swt-src и swt-win32.
     */
    private static void updateTooltipPosition(MenuItem item)
    {
        int actualIndex = item.getParent().indexOf(item);
        Object previousIndex = Global.getField(item, "index"); //$NON-NLS-1$
        boolean updated = false;
        if (actualIndex >= 0 && previousIndex instanceof Integer storedIndex)
        {
            if (storedIndex != actualIndex)
                Global.setField(item, "index", actualIndex); //$NON-NLS-1$
            updated = Integer.valueOf(actualIndex).equals(Global.getField(item, "index")); //$NON-NLS-1$
        }
        Global.tempLog("menu-tooltip-position", "arm text=" + item.getText() //$NON-NLS-1$ //$NON-NLS-2$
            + " storedIndex=" + previousIndex + " actualIndex=" + actualIndex //$NON-NLS-1$ //$NON-NLS-2$
            + " updated=" + updated); //$NON-NLS-1$
    }

    /** Лежит ли пункт (на любой глубине вложенности) в подменю «Комфорт». */
    static boolean isInsideComfortSubmenu(MenuItem item)
    {
        Menu menu = item == null || item.isDisposed() ? null : item.getParent();
        while (menu != null && !menu.isDisposed())
        {
            // Меню, явно помеченное как «Комфорт» (напр. выпадающее меню одноимённой кнопки тулбара,
            // не являющееся каскадным пунктом) — см. FilterBySubsystemsDialogHook.
            if (Boolean.TRUE.equals(menu.getData(SUBMENU_MARKER)))
                return true;
            MenuItem cascade = menu.getParentItem();
            if (cascade == null || cascade.isDisposed())
                return false;
            if (Boolean.TRUE.equals(cascade.getData(SUBMENU_MARKER)) || SUBMENU_TEXT.equals(cascade.getText()))
                return true;
            menu = cascade.getParent();
        }
        return false;
    }

    private static int findSortedInsertIndex(Menu menu, String text)
    {
        if (menu == null || menu.isDisposed())
            return -1;
        String key = sortKey(text);
        MenuItem[] items = menu.getItems();

        int groupStart = 0;
        for (int i = 0; i < items.length; i++)
        {
            if (!items[i].isDisposed() && (items[i].getStyle() & SWT.SEPARATOR) != 0)
                groupStart = i + 1;
        }

        for (int i = groupStart; i < items.length; i++)
        {
            if (items[i].isDisposed() || (items[i].getStyle() & SWT.SEPARATOR) != 0
                || Boolean.TRUE.equals(items[i].getData(FIRST_ITEM_MARKER)))
                continue;
            Object sortText = items[i].getData(MENU_SORT_TEXT);
            String itemText = sortText instanceof String override ? override : items[i].getText();
            if (RU_COLLATOR.compare(key, sortKey(itemText)) < 0)
                return i;
        }
        return items.length;
    }

    private static String sortKey(String text)
    {
        if (text == null)
            return ""; //$NON-NLS-1$
        int tab = text.indexOf('\t');
        return (tab >= 0 ? text.substring(0, tab) : text).replace("&", "").trim(); //$NON-NLS-1$ //$NON-NLS-2$
    }
}

