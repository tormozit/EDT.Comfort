package tormozit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.ui.workbench.modeling.ESelectionService;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceColors;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProviderChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.ui.IDecoratorManager;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartConstants;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionContext;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.forms.IManagedForm;
import org.eclipse.ui.forms.editor.IFormPage;
import org.eclipse.ui.forms.widgets.Form;
import org.eclipse.ui.forms.widgets.ScrolledForm;
import org.eclipse.ui.menus.CommandContributionItem;
import org.eclipse.ui.menus.CommandContributionItemParameter;
import org.eclipse.ui.navigator.CommonNavigator;
import org.eclipse.ui.navigator.CommonViewer;
import org.eclipse.ui.navigator.ICommonMenuConstants;
import org.eclipse.ui.navigator.NavigatorActionService;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.eclipse.ui.services.IServiceLocator;

import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.Subsystem;

/**
 * Имя объекта метаданных в заголовке страницы редактора ({@link DtGranularEditor})
 * становится гиперссылкой, открывающей контекстное меню навигатора для строки этого
 * объекта.
 *
 * <p>Заголовок страницы («БСП.Справочник._ДемоКассы.Основные») — это заголовок формы
 * Eclipse Forms: {@code DtGranularEditorPage.createFormContentInternal} вызывает
 * {@code ScrolledForm.setText(getPageTitle())}. Комфорт приводит штатный путь
 * («Справочники → … → Основные») к полному имени: спереди — имя проекта редактора,
 * дальше полное имя объекта из модели редактора (системные слова в единственном числе,
 * имена объектов без изменений — форма «Команды» не превращается в «Команда»), сегменты
 * через точку; имя текущей страницы (последнее звено) не меняется.
 * Область заголовка ({@code TitleRegion})
 * всегда содержит два контрола — {@code Label} и {@code StyledText}, видим ровно один;
 * переключение — {@link Form#setTitleTextSelectable(boolean)}. Ссылку можно оформить только на
 * {@code StyledText} ({@code Label} не поддерживает стили части текста), поэтому хук
 * включает выделяемый заголовок. Побочный эффект — текст заголовка можно выделять мышью.
 *
 * <p>Ссылкой становится сегмент заголовка, точно совпадающий с именем модели редактора,
 * — то есть имя самого объекта, а не тип и не название текущей страницы. Поэтому
 * положение ссылки не зависит от того, какая страница открыта. В редакторе формы или
 * макета то же для имени объекта-владельца ({@code Справочник.Валюты.Форма.…} —
 * кликабельны и {@code Валюты}, и имя формы). В редакторе вложенной подсистемы
 * то же для каждой родительской подсистемы
 * ({@code Подсистема.Продажи.Подсистема.Заказы} — кликабельны и {@code Продажи}, и {@code Заказы}).
 *
 * <p>Меню — не копия, а само меню навигатора: панель «Навигатор» делается активной частью,
 * объект выделяется в дереве ({@code selectReveal}), затем показывается {@link Menu} дерева.
 * Активация обязательна — видимость части пунктов привязана к активной части, и при активном
 * редакторе меню получается короче настоящего. После закрытия меню навигатор остаётся
 * активной частью: возврат активации в редактор по таймеру отбирал её у навигатора,
 * если пользователь уже кликнул в нём, и урезал его следующие контекстные меню.
 */
public final class MdEditorTitleNavigatorMenuHook implements IStartup
{
    private static final String TAG = "MdEditorTitleNavigatorMenuHook"; //$NON-NLS-1$

    /** Ключ пометки шапки формы: ссылка уже встроена. */
    private static final String KEY_INSTALLED = "tormozit.mdTitleNavigatorMenu"; //$NON-NLS-1$

    /** Внутренние классы {@code DtGranularEditor} — среди них слушатель декоратора ({@code $5}). */
    private static final String GRANULAR_EDITOR_CLASS =
        "com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor$"; //$NON-NLS-1$

    /** Меню навигатора EDT — расположение вкладов {@code org.eclipse.ui.menus}. */
    private static final String NAVIGATOR_POPUP_ID = "com._1c.g5.v8.dt.navigator.ui.navigator.popup"; //$NON-NLS-1$

    /** Идентификатор подменю «Ссылки» в объявлении вклада {@code com._1c.g5.v8.dt.search.ui}. */
    private static final String REFERENCES_SUBMENU_ID = "referencesSubMenu"; //$NON-NLS-1$

    private static final String MENUS_EXTENSION_POINT = "org.eclipse.ui.menus"; //$NON-NLS-1$

    private static final String TAG_MENU = "menu"; //$NON-NLS-1$

    private static final String TAG_COMMAND = "command"; //$NON-NLS-1$

    private static final String ATTR_ID = "id"; //$NON-NLS-1$

    private static final String ATTR_LABEL = "label"; //$NON-NLS-1$

    private static final String ATTR_ICON = "icon"; //$NON-NLS-1$

    private static final String ATTR_MNEMONIC = "mnemonic"; //$NON-NLS-1$

    private static final String ATTR_COMMAND_ID = "commandId"; //$NON-NLS-1$

    private static final String ATTR_LOCATION_URI = "locationURI"; //$NON-NLS-1$

    /** Пауза перед снятием подмены выделения — чтобы выбранный пункт успел отработать, мс. */
    private static final int SPOOF_RESTORE_DELAY_MS = 300;

    /** Редакторы, к которым уже подключён слушатель смены страницы. */
    private final Set<DtGranularEditor<?>> hookedEditors =
        Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Последняя живая картинка с уголком на вкладке воркбенча. Широковещательный
     * пустой ответ индекса её не заменяет; целевое снятие декорации — сбрасывает.
     */
    private static final Map<IEditorPart, Image> HELD_WORKBENCH_OVERLAY = new WeakHashMap<>();

    // =========================================================================
    // IStartup
    // =========================================================================

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() ->
        {
            IWorkbench workbench = PlatformUI.getWorkbench();
            workbench.addWindowListener(new IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w)      { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w)   {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w)      {}
            });

            for (IWorkbenchWindow w : workbench.getWorkbenchWindows())
                hookWindow(w);
        });
    }

    // =========================================================================
    // Подключение к окну / редактору
    // =========================================================================

    private void hookWindow(IWorkbenchWindow window)
    {
        IWorkbenchPage page = window.getActivePage();
        if (page != null)
        {
            for (IEditorReference ref : page.getEditorReferences())
            {
                IEditorPart editor = ref.getEditor(false);
                if (editor instanceof DtGranularEditor<?> granular)
                    hookEditor(granular);
            }
        }

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref)      { hookFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref)   { hookFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference r)  { hookFromRef(r); }
            @Override public void partClosed(IWorkbenchPartReference r)        {}
            @Override public void partDeactivated(IWorkbenchPartReference r)   {}
            @Override public void partHidden(IWorkbenchPartReference r)        {}
            @Override public void partVisible(IWorkbenchPartReference r)       {}
            @Override public void partInputChanged(IWorkbenchPartReference r)  {}

            private void hookFromRef(IWorkbenchPartReference ref)
            {
                if (!(ref instanceof IEditorReference editorRef))
                    return;
                IWorkbenchPart part = editorRef.getPart(false);
                if (part instanceof DtGranularEditor<?> granular)
                    hookEditor(granular);
            }
        });
    }

    private void hookEditor(DtGranularEditor<?> editor)
    {
        try
        {
            if (hookedEditors.add(editor))
            {
                // Страницы создаются лениво — встраиваемся в каждую при её первом показе
                editor.addPageChangedListener(event -> installOnActivePage(editor));
            }
            throttleDecoratorTitleRefire();
            installOnActivePage(editor);
        }
        catch (Exception e)
        {
            Global.logError(TAG, "hook editor", e); //$NON-NLS-1$
        }
    }

    private void installOnActivePage(DtGranularEditor<?> editor)
    {
        try
        {
            if (!(editor.getModel() instanceof MdObject mdObject))
                return;
            IFormPage page = editor.getActivePageInstance();
            if (page == null)
                return;
            IManagedForm managedForm = page.getManagedForm();
            if (managedForm == null)
                return;
            ScrolledForm scrolledForm = managedForm.getForm();
            if (scrolledForm == null || scrolledForm.isDisposed())
                return;

            applyPageTitleFormat(scrolledForm, mdObject, editor);
            install(scrolledForm.getForm(), mdObject, editor);
        }
        catch (Exception e)
        {
            Global.logError(TAG, "install on active page", e); //$NON-NLS-1$
        }
    }

    // =========================================================================
    // Встраивание ссылки в заголовок формы
    // =========================================================================

    private static void install(Form form, MdObject mdObject, IEditorPart editor)
    {
        if (form == null || form.isDisposed())
            return;
        Composite head = form.getHead();
        if (head == null || head.isDisposed())
            return;
        Control titleRegion = findTitleRegion(head);
        if (titleRegion == null)
            return;
        if (head.getData(KEY_INSTALLED) != null)
            return;

        // Стиль части текста поддерживает только StyledText-вариант заголовка
        form.setTitleTextSelectable(true);

        StyledText titleText = findTitleText(titleRegion);
        if (titleText == null)
            return;

        head.setData(KEY_INSTALLED, Boolean.TRUE);
        // Win32: Ctrl+C забирает global Copy редактора (дерево вкладки), не StyledText.
        CopyCommandSupport.wireCopyOverride(titleText);
        new TitleObjectLink(form, titleText, mdObject, editor);
    }

    /**
     * Штатный заголовок EDT — «Справочники → Валюты → Формы → …». Комфорт приводит
     * его к полному имени с именем проекта спереди: «БСП.Справочник.Валюты.Форма.…».
     */
    private static void applyPageTitleFormat(ScrolledForm scrolledForm, MdObject mdObject,
        IEditorPart editor)
    {
        if (scrolledForm == null || scrolledForm.isDisposed())
            return;
        String text = scrolledForm.getText();
        String formatted = formatPageTitle(text, mdObject, editor);
        if (formatted != null && !formatted.equals(text))
            scrolledForm.setText(formatted);
    }

    /**
     * Сегменты штатного пути (разделитель {@code →}) → полное имя МД через точку.
     * Префикс берётся из полного имени модели ({@link GetRef#eObjectToFullName}):
     * имена объектов не склоняются, даже когда совпали с системным словом
     * (форма «Команды» — не группа «Команды»). Последнее звено — имя страницы EDT
     * (вкладки), его не трогаем: «Функциональные опции» это заголовок страницы,
     * а не тип МД «ФункциональнаяОпция». Если полное имя модели недоступно или
     * число сегментов не сходится — конвертация системных слов по одному, кроме
     * сегмента, равного имени объекта. Спереди добавляется имя проекта ({@code editor}),
     * если его удалось определить. Уже отформатированный заголовок (без стрелки) не меняет.
     */
    /** Заголовок штатной страницы макета EDT. */
    private static final String TEMPLATE_PAGE_TITLE = "Макет"; //$NON-NLS-1$

    private static String formatPageTitle(String title, MdObject mdObject, IEditorPart editor)
    {
        if (title == null || title.isEmpty() || title.indexOf('→') < 0)
            return title;

        String[] parts = title.split("\\s*→\\s*", -1); //$NON-NLS-1$
        if (parts.length < 2)
            return title;

        int lastNonEmpty = -1;
        for (int i = 0; i < parts.length; i++)
        {
            if (!parts[i].strip().isEmpty())
                lastNonEmpty = i;
        }
        if (lastNonEmpty < 1)
            return title;

        String pageName = parts[lastNonEmpty].strip();
        // Вкладка текстового макета с панелью формата подписана «Сырой текст» (TextTemplateFormatPagesHook, #868).
        if (TextTemplateFormatPagesHook.isTextTemplate(mdObject) && TEMPLATE_PAGE_TITLE.equals(pageName))
        {
            pageName = TextTemplateFormatPagesHook.RAW_PAGE_TITLE;
            parts[lastNonEmpty] = pageName;
        }
        String projectPrefix = projectNamePrefix(editor);

        String configTitle = formatConfigurationPageTitle(parts, lastNonEmpty, mdObject);
        if (configTitle != null)
            return projectPrefix + configTitle;

        String fullName = mdObject == null ? null : GetRef.eObjectToFullName(mdObject);
        if (fullName != null && !fullName.isBlank())
        {
            int prefixSegments = 0;
            for (int i = 0; i < lastNonEmpty; i++)
            {
                if (!parts[i].strip().isEmpty())
                    prefixSegments++;
            }
            if (prefixSegments == fullName.split("\\.", -1).length) //$NON-NLS-1$
                return projectPrefix + fullName + '.' + pageName;
        }

        String objectName = mdObject == null ? null : mdObject.getName();
        StringBuilder formatted = new StringBuilder();
        for (int i = projectRootedPathStart(parts, lastNonEmpty, editor); i < parts.length; i++)
        {
            String segment = parts[i].strip();
            if (segment.isEmpty())
                continue;
            if (formatted.length() > 0)
                formatted.append('.');
            if (i != lastNonEmpty && !segment.equals(objectName))
            {
                String singular = MdTypeMapping.systemLabelToSingular(segment);
                formatted.append(singular != null ? singular : segment);
            }
            else
                formatted.append(segment);
        }
        return formatted.length() == 0 ? title : projectPrefix + formatted;
    }

    /**
     * Начало пути объекта без корня рабочей области и проекта. У объектов внешних
     * обработок и отчётов штатный путь, как и у конфигурации, начинается от корня:
     * «Рабочая область → ВнешнийОтчет → Отчеты → Анализ → Основные». Имя проекта и так
     * стоит спереди заголовка, поэтому корень и проект отбрасываются.
     *
     * <p>Проект узнаётся по имени во втором сегменте; первый сегмент при этом не должен
     * быть системным словом — иначе это обычный путь «Справочники → Валюты → …»
     * объекта, названного как проект.
     *
     * @return индекс первого сегмента пути объекта; {@code 0}, если путь не от корня
     */
    private static int projectRootedPathStart(String[] parts, int lastNonEmpty, IEditorPart editor)
    {
        IProject project = Global.getActiveProject(editor, false);
        String projectName = project == null ? null : project.getName();
        if (projectName == null || projectName.isBlank() || lastNonEmpty < 3)
            return 0;
        String root = parts[0].strip();
        if (root.isEmpty() || MdTypeMapping.systemLabelToSingular(root) != null)
            return 0;
        return projectName.equals(parts[1].strip()) ? 2 : 0;
    }

    /** Имя проекта редактора с точкой-разделителем, либо пустая строка, если оно недоступно. */
    private static String projectNamePrefix(IEditorPart editor)
    {
        IProject project = Global.getActiveProject(editor, false);
        String name = project == null ? null : project.getName();
        return name == null || name.isBlank() ? "" : name + '.'; //$NON-NLS-1$
    }

    /**
     * Заголовок страницы самой конфигурации: отбрасывает сегменты пути до имени
     * конфигурации — «Рабочая область → Конфигурация → Конфигурация → Модуль приложения»
     * превращается в «Конфигурация.Модуль приложения».
     *
     * <p>У конфигурации, в отличие от прочих объектов, штатный путь
     * ({@code LabelUtil.getPath}) начинается от корня рабочей области и проекта. Полного
     * имени модели у неё нет ({@link GetRef#eObjectToFullName} возвращает {@code null}
     * для односегментного FQN), поэтому обрезка идёт по имени объекта: берём
     * <b>последний</b> сегмент пути, равный имени конфигурации — имя проекта часто
     * совпадает с именем конфигурации, и первое совпадение указало бы на проект.
     *
     * @return готовый заголовок, или {@code null}, если это не конфигурация либо
     *         обрезать нечего (тогда работает общий разбор)
     */
    private static String formatConfigurationPageTitle(String[] parts, int lastNonEmpty,
        MdObject mdObject)
    {
        if (!(mdObject instanceof Configuration))
            return null;

        String objectName = mdObject.getName();
        if (objectName == null || objectName.isBlank())
            return null;

        int nameIndex = -1;
        for (int i = 0; i < lastNonEmpty; i++)
        {
            if (objectName.equals(parts[i].strip()))
                nameIndex = i;
        }
        if (nameIndex < 1)
            return null;

        StringBuilder formatted = new StringBuilder();
        for (int i = nameIndex; i <= lastNonEmpty; i++)
        {
            String segment = parts[i].strip();
            if (segment.isEmpty())
                continue;
            if (formatted.length() > 0)
                formatted.append('.');
            formatted.append(segment);
        }
        return formatted.length() == 0 ? null : formatted.toString();
    }

    /**
     * Гасит перевыпуск {@code PROP_TITLE} по каждому событию декоратора, если не изменились
     * ни заголовок, ни картинка вкладки.
     *
     * <p>Декоратор EDT рассылает {@code labelProviderChanged} часто. Слушатель
     * {@code DtGranularEditor$5} на событие с моделью объекта в {@code getElements()} зовёт
     * {@code firePropertyChange(PROP_TITLE)}, EDT переписывает заголовок формы **тем же текстом**,
     * а {@code TitleRegion.setText} безусловно делает {@code layout()} и {@code redraw()} — то есть
     * перерисовывается вся область части, включая линейку номеров.
     *
     * <p>Декоратор проблем шлёт событие <b>без</b> элементов, и {@code $5} его игнорирует.
     * Картинка вкладки воркбенча при этом уже другая ({@code getTitleImage} с уголком), но без
     * {@code PROP_TITLE} Eclipse её не подхватывает. Обёртка сравнивает и текст, и картинку:
     * тот же заголовок и та же картинка — событие гасится; сменилась картинка — сами шлём
     * {@code PROP_TITLE}. Снятие уголка по широковещательному событию (без элементов) не
     * проталкиваем: после записи индекс на миг пустой, штатный {@code $5} такое событие
     * игнорирует, а мы бы сняли индикатор с верхней вкладки насовсем.
     */
    private static void throttleDecoratorTitleRefire()
    {
        try
        {
            IDecoratorManager manager = PlatformUI.getWorkbench().getDecoratorManager();
            Object listeners = Global.getField(manager, "listeners"); //$NON-NLS-1$
            Object array = Global.invoke(listeners, "getListeners"); //$NON-NLS-1$
            if (!(array instanceof Object[] all))
                return;
            for (Object candidate : all)
            {
                if (!(candidate instanceof ILabelProviderListener listener)
                    || candidate instanceof TitleRefireThrottle)
                    continue;
                if (!candidate.getClass().getName().startsWith(GRANULAR_EDITOR_CLASS))
                    continue;
                Object owner = Global.getField(candidate, "this$0"); //$NON-NLS-1$
                if (!(owner instanceof IEditorPart editor))
                    continue;
                manager.removeListener(listener);
                manager.addListener(new TitleRefireThrottle(listener, editor));
            }
        }
        catch (Exception ignored)
        {
        }
    }

    /** См. {@link #throttleDecoratorTitleRefire()}. */
    private static final class TitleRefireThrottle implements ILabelProviderListener
    {
        private final ILabelProviderListener delegate;

        private final IEditorPart editor;

        private String lastTitle;

        private Image lastImage;

        TitleRefireThrottle(ILabelProviderListener delegate, IEditorPart editor)
        {
            this.delegate = delegate;
            this.editor = editor;
        }

        @Override
        public void labelProviderChanged(LabelProviderChangedEvent event)
        {
            Display display = Display.getCurrent();
            if (display == null)
            {
                display = Display.getDefault();
                if (display == null || display.isDisposed())
                    return;
                display.asyncExec(() -> handleDecoratorEvent(event));
                return;
            }
            handleDecoratorEvent(event);
        }

        private void handleDecoratorEvent(LabelProviderChangedEvent event)
        {
            if (editor.getSite() == null)
            {
                return;
            }
            // Подсказка формы читает BM. При закрытии EDT деактивация проекта держит новые
            // транзакции, и UI-поток встал бы в ожидание (issue 530); обновлять вкладку незачем.
            if (PlatformUI.getWorkbench().isClosing())
            {
                return;
            }
            String nowTitle;
            Image nowImage;
            try
            {
                nowTitle = editor.getTitle() + ' ' + editor.getTitleToolTip();
                nowImage = editor.getTitleImage();
            }
            catch (RuntimeException ex)
            {
                return;
            }
            boolean titleChanged = lastTitle == null || !nowTitle.equals(lastTitle);
            boolean imageChanged = lastImage != nowImage;
            boolean drop = isTransientOverlayDrop(editor, lastImage, nowImage);
            boolean targeted = eventTargetsEditor(event, editor);
            boolean liveOverlay = isLiveProblemOverlay(editor, nowImage);
            if (!titleChanged && !imageChanged)
            {
                if (liveOverlay)
                {
                    rememberWorkbenchOverlay(editor, nowImage);
                    EditorTabIconDiagHook.applyLiveProblemOverlay(editor, nowImage);
                }
                else if (targeted)
                {
                    // Событие готового результата относится к нашему BM-объекту: пустой результат
                    // тоже проталкиваем, даже если getTitleImage уже отдавал его до уведомления.
                    clearWorkbenchOverlay(editor);
                    EditorTabIconDiagHook.applyWorkbenchTabImage(editor, nowImage);
                }
                return;
            }
            if (imageChanged && drop && !targeted)
            {
                if (MdEditorTabsHook.innerTabsShowProblemOverlay(editor))
                {
                    rememberWorkbenchOverlay(editor, lastImage);
                    if (titleChanged)
                    {
                        lastTitle = nowTitle;
                        delegate.labelProviderChanged(event);
                    }
                    return;
                }
                clearWorkbenchOverlay(editor);
                lastTitle = nowTitle;
                lastImage = nowImage;
                EditorTabIconDiagHook.applyWorkbenchTabImage(editor, nowImage);
                if (titleChanged)
                    delegate.labelProviderChanged(event);
                return;
            }
            if (imageChanged && drop && targeted)
                clearWorkbenchOverlay(editor);
            else if (liveOverlay)
                rememberWorkbenchOverlay(editor, nowImage);
            lastTitle = nowTitle;
            lastImage = nowImage;
            if (titleChanged)
                delegate.labelProviderChanged(event);
            if (imageChanged)
                Global.invokeVoid(editor, "firePropertyChange", //$NON-NLS-1$
                    Integer.valueOf(IWorkbenchPartConstants.PROP_TITLE));
            if (liveOverlay)
            {
                EditorTabIconDiagHook.applyLiveProblemOverlay(editor, nowImage);
            }
        }
    }

    static Image heldWorkbenchOverlay(IEditorPart editor)
    {
        return editor == null ? null : HELD_WORKBENCH_OVERLAY.get(editor);
    }

    private static void rememberWorkbenchOverlay(IEditorPart editor, Image overlay)
    {
        if (editor == null || overlay == null)
            return;
        try
        {
            if (overlay.isDisposed())
                return;
        }
        catch (RuntimeException ignored)
        {
            return;
        }
        HELD_WORKBENCH_OVERLAY.put(editor, overlay);
    }

    private static void clearWorkbenchOverlay(IEditorPart editor)
    {
        if (editor != null)
        {
            HELD_WORKBENCH_OVERLAY.remove(editor);
        }
    }

    /**
     * {@code getTitleImage} вернул базовую иконку, а в поле {@code titleImage} ещё лежит
     * прежняя с уголком: декоратор снял наложение, поле обновляется только когда картинка
     * с уголком появляется. Широковещательное событие так и выглядит после записи модуля.
     */
    static boolean isTransientOverlayDrop(IEditorPart editor, Image previous, Image now)
    {
        if (editor == null || previous == null || now == null || previous == now)
            return false;
        if (!(editor instanceof DtGranularEditor<?>))
            return false;
        Object stored = Global.getField(editor, "titleImage"); //$NON-NLS-1$
        if (!(stored instanceof Image decorated) || decorated.isDisposed())
            return false;
        return now != decorated;
    }

    /** {@code getTitleImage} сейчас вернул картинку с уголком, не устаревшее поле. */
    static boolean isLiveProblemOverlay(IEditorPart editor, Image now)
    {
        if (now == null || !(editor instanceof DtGranularEditor<?>))
            return false;
        Object stored = Global.getField(editor, "titleImage"); //$NON-NLS-1$
        return stored instanceof Image decorated && !decorated.isDisposed() && now == decorated;
    }

    private static boolean eventTargetsEditor(LabelProviderChangedEvent event, IEditorPart editor)
    {
        if (event == null || !(editor instanceof DtGranularEditor<?> granular))
            return false;
        Object[] elements = event.getElements();
        if (elements == null || elements.length == 0)
            return false;
        EObject model = granular.getModel();
        if (model == null)
            return false;
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        for (Object element : elements)
        {
            if (element == model)
                return true;
            if (model instanceof IBmObject modelBm && element instanceof IBmObject elementBm
                && element instanceof EObject object && lookup != null
                && modelBm.bmGetId() >= 0 && modelBm.bmGetId() == elementBm.bmGetId())
            {
                IProject project = lookup.getProject(model);
                if (project != null && project.equals(lookup.getProject(object)))
                    return true;
            }
        }
        return false;
    }

    /** Область заголовка формы — {@code org.eclipse.ui.internal.forms.widgets.TitleRegion}. */
    private static Control findTitleRegion(Composite head)
    {
        return FormHeaderTitleText.findTitleRegion(head);
    }

    /** Выделяемый вариант текста заголовка внутри области заголовка. */
    private static StyledText findTitleText(Control titleRegion)
    {
        return FormHeaderTitleText.findTitleText(titleRegion);
    }

    // =========================================================================
    // Ссылка на имени объекта
    // =========================================================================

    /**
     * Оформляет имя объекта, владельца формы/макета и родительских подсистем в заголовке
     * как гиперссылку и открывает по щелчку меню навигатора.
     */
    private static final class TitleObjectLink
    {
        private final StyledText titleText;

        private final Form form;

        /** Редактор, которому возвращается фокус после закрытия меню. */
        private final IEditorPart editor;

        /** Объект редактора — источник полного имени для {@link #formatPageTitle}. */
        private final MdObject mdObject;

        /** Ссылки в заголовке: объект редактора, его владелец и родительские подсистемы. */
        private final LinkedName[] names;

        /** Нажатие левой кнопки пришлось на имя — ждём отпускания на том же имени. */
        private LinkedName pressedName;

        /** Смесь цвета гиперссылки с цветом текста заголовка; свой ресурс, dispose при уничтожении. */
        private Color linkColor;

        /** Идёт запись отформатированного заголовка — не входить в {@link #applyLinkStyle} рекурсивно. */
        private boolean applyingTitle;

        TitleObjectLink(Form form, StyledText titleText, MdObject mdObject, IEditorPart editor)
        {
            this.form = form;
            this.titleText = titleText;
            this.editor = editor;
            this.mdObject = mdObject;
            this.names = linkedNames(mdObject, editor);

            applyLinkStyle();

            // EDT переустанавливает заголовок при обновлении модели — стиль надо вернуть
            titleText.addListener(SWT.Dispose, event ->
            {
                disposeOwnMenus();
                disposeLinkColor();
            });
            titleText.addListener(SWT.Modify, event -> applyLinkStyle());
            titleText.addListener(SWT.MouseMove, event -> updateHover(event.x, event.y));
            titleText.addListener(SWT.MouseExit, event -> updateHover(-1, -1));
            // Меню показывается по MouseUp, а не по MouseDown: menu.setVisible(true)
            // запускает вложенный цикл событий, и MouseUp уходит в меню — StyledText
            // остаётся в режиме протягивания выделения, будто кнопка всё ещё нажата.
            titleText.addListener(SWT.MouseDown, event ->
                pressedName = event.button == 1 ? nameAt(event.x, event.y) : null);
            titleText.addListener(SWT.MouseUp, event ->
            {
                // Непустое выделение — пользователь выделял текст заголовка, а не щёлкал ссылку
                LinkedName clicked = pressedName;
                pressedName = null;
                boolean click = clicked != null && event.button == 1
                    && titleText.getSelectionCount() == 0
                    && nameAt(event.x, event.y) == clicked;
                if (click)
                    openNavigatorMenu(clicked);
            });
        }

        private static LinkedName[] linkedNames(MdObject mdObject, IEditorPart editor)
        {
            List<LinkedName> links = new ArrayList<>();
            for (MdObject parent : ancestorSubsystems(mdObject, editor))
                links.add(new LinkedName(parent, true));
            MdObject owner = findOwnerMdObject(mdObject, editor);
            if (owner != null && owner != mdObject && !alreadyLinked(links, owner))
                links.add(new LinkedName(owner, true));
            links.add(new LinkedName(mdObject, false));
            return links.toArray(LinkedName[]::new);
        }

        private static boolean alreadyLinked(List<LinkedName> links, MdObject mdObject)
        {
            for (LinkedName link : links)
            {
                if (link.mdObject == mdObject)
                    return true;
            }
            return false;
        }

        /**
         * Красит имена объектов цветом гиперссылки. Диапазоны именно заменяются, а не
         * добавляются: иначе после смены текста остаётся стиль от прошлого заголовка.
         */
        private void applyLinkStyle()
        {
            if (titleText.isDisposed() || applyingTitle)
                return;

            String text = titleText.getText();
            String formatted = formatPageTitle(text, mdObject, editor);
            if (formatted != null && !formatted.equals(text))
            {
                applyingTitle = true;
                try
                {
                    if (form != null && !form.isDisposed())
                        form.setText(formatted);
                    else
                        titleText.setText(formatted);
                }
                finally
                {
                    applyingTitle = false;
                }
                text = titleText.getText();
            }

            locateNames(text);
            List<StyleRange> ranges = new ArrayList<>();
            for (LinkedName name : names)
            {
                if (name.start < 0)
                    continue;
                // Без подчёркивания: имена объектов часто начинаются с «_» («_ДемоКассы»),
                // и линия ссылки сливается с самим символом подчёркивания в имени.
                ranges.add(new StyleRange(name.start, name.length, linkForeground(), null));
            }
            ranges.sort((left, right) -> Integer.compare(left.start, right.start));
            titleText.setStyleRanges(ranges.toArray(StyleRange[]::new));
        }

        /**
         * Цвет гиперссылки, сдвинутый на 30% к цвету текста заголовка — ссылка остаётся
         * отличимой, но не спорит с шапкой.
         * <p>
         * JFace отдаёт тёмно-синий цвет ссылки в координатах светлой темы независимо от темы EDT,
         * поэтому в тёмной теме он сливается с тёмной шапкой. Приводим его к текущей теме через
         * {@link ThemeAwareColors#toEffectiveRgb(RGB)} (тон сохраняется) и уже
         * потом смешиваем с цветом текста заголовка.
         */
        private Color linkForeground()
        {
            Color hyperlink = JFaceColors.getHyperlinkText(titleText.getDisplay());
            Color base = titleText.getForeground();
            if (hyperlink == null || hyperlink.isDisposed())
                return base;
            if (base == null || base.isDisposed())
                return hyperlink;
            RGB themed = ThemeAwareColors.toEffectiveRgb(hyperlink.getRGB());
            RGB desired = blendTowards(themed, base.getRGB(), 0.30);
            if (linkColor != null && !linkColor.isDisposed() && linkColor.getRGB().equals(desired))
                return linkColor;
            disposeLinkColor();
            linkColor = new Color(titleText.getDisplay(), desired);
            return linkColor;
        }

        /** {@code amount} = 0 — {@code from}, 1 — {@code to}. */
        private static RGB blendTowards(RGB from, RGB to, double amount)
        {
            int r = (int) Math.round(from.red + (to.red - from.red) * amount);
            int g = (int) Math.round(from.green + (to.green - from.green) * amount);
            int b = (int) Math.round(from.blue + (to.blue - from.blue) * amount);
            return new RGB(clampChannel(r), clampChannel(g), clampChannel(b));
        }

        private static int clampChannel(int value)
        {
            if (value < 0)
                return 0;
            if (value > 255)
                return 255;
            return value;
        }

        private void disposeLinkColor()
        {
            if (linkColor == null || linkColor.isDisposed())
            {
                linkColor = null;
                return;
            }
            linkColor.dispose();
            linkColor = null;
        }

        /**
         * Имя редактируемого объекта — самое правое вхождение (оно ближе к концу пути).
         * Владелец и родительские подсистемы — слева направо, каждое следующее имя не
         * пересекает уже занятый диапазон. Так два одинаковых имени (форма названа как
         * справочник, вложенная подсистема названа как родитель) попадают на разные сегменты.
         * Сегмент имени проекта в начале заголовка пропускается.
         */
        private void locateNames(String title)
        {
            for (LinkedName name : names)
            {
                name.start = -1;
                name.length = 0;
            }
            int searchFrom = titleSearchFrom(title);
            LinkedName self = selfName();
            if (self != null)
            {
                String objectName = self.mdObject.getName();
                self.start = findNameStart(title, objectName, true, searchFrom);
                self.length = self.start < 0 || objectName == null ? 0 : objectName.length();
            }
            for (LinkedName name : names)
            {
                if (!name.owner)
                    continue;
                String objectName = name.mdObject.getName();
                name.start = findNameStart(title, objectName, false, searchFrom);
                name.length = name.start < 0 || objectName == null ? 0 : objectName.length();
            }
        }

        /** Длина префикса «ИмяПроекта.» в начале уже отформатированного заголовка. */
        private int titleSearchFrom(String title)
        {
            String prefix = projectNamePrefix(editor);
            if (prefix.isEmpty() || title == null || !title.startsWith(prefix))
                return 0;
            return prefix.length();
        }

        private LinkedName selfName()
        {
            for (LinkedName name : names)
            {
                if (!name.owner)
                    return name;
            }
            return names.length == 0 ? null : names[0];
        }

        /**
         * Начало сегмента заголовка, точно совпадающего с именем объекта. Соседние символы
         * не должны быть частью имени — иначе «Валюты» нашлось бы внутри «ВалютыСписок».
         *
         * @param last {@code true} — последнее подходящее вхождение, {@code false} — первое
         * @param searchFrom с этого смещения (префикс проекта не кликабелен)
         * @return {@code -1}, если такого сегмента нет
         */
        private int findNameStart(String title, String name, boolean last, int searchFrom)
        {
            if (title == null || name == null || name.isEmpty())
                return -1;

            int from = Math.max(0, searchFrom);
            int found = -1;
            while (true)
            {
                int index = title.indexOf(name, from);
                if (index < 0)
                    return found;

                boolean leftFree = index == 0 || !isNameChar(title.charAt(index - 1));
                int after = index + name.length();
                boolean rightFree = after >= title.length() || !isNameChar(title.charAt(after));
                if (leftFree && rightFree && !overlapsAssigned(index, name.length()))
                {
                    if (!last)
                        return index;
                    found = index;
                }

                from = index + 1;
            }
        }

        private boolean overlapsAssigned(int index, int length)
        {
            int after = index + length;
            for (LinkedName name : names)
            {
                if (name.start >= 0 && name.length > 0
                    && index < name.start + name.length && after > name.start)
                    return true;
            }
            return false;
        }

        private static boolean isNameChar(char c)
        {
            return Character.isLetterOrDigit(c) || c == '_';
        }

        /** Курсор и подсказка меняются, только когда указатель над именем объекта. */
        private void updateHover(int x, int y)
        {
            if (titleText.isDisposed())
                return;

            boolean onName = nameAt(x, y) != null;
            titleText.setCursor(titleText.getDisplay()
                .getSystemCursor(onName ? SWT.CURSOR_HAND : SWT.CURSOR_IBEAM));
            titleText.setToolTipText(onName
                ? "Меню объекта, как в навигаторе" + Global.pluginSignForTooltip() //$NON-NLS-1$
                : null);
        }

        private LinkedName nameAt(int x, int y)
        {
            if (titleText.isDisposed())
                return null;
            int offset;
            try
            {
                offset = titleText.getOffsetAtPoint(new Point(x, y));
            }
            catch (IllegalArgumentException e)
            {
                return null; // точка вне текста
            }
            for (LinkedName name : names)
            {
                if (name.start >= 0 && offset >= name.start && offset < name.start + name.length)
                    return name;
            }
            return null;
        }

        /**
         * Выделяет объект в навигаторе и показывает меню его дерева под именем объекта.
         * Панель «Навигатор» не активируется — фокус остаётся в редакторе.
         */
        private void openNavigatorMenu(LinkedName name)
        {
            try
            {
                CommonNavigator navigator = activateNavigator();
                if (navigator == null)
                    return;
                if (!(Global.invoke(navigator, "getCommonViewer") instanceof CommonViewer viewer) //$NON-NLS-1$
                    || viewer.getTree() == null || viewer.getTree().isDisposed())
                {
                    return;
                }

                navigator.selectReveal(new StructuredSelection(name.mdObject));

                if (isObjectRevealed(viewer, name.mdObject))
                {
                    showNavigatorMenu(navigator, viewer, name);
                    return;
                }

                // Строка скрыта фильтром навигатора — выделить её нельзя (SWT-элемента нет),
                // а без выделения штатное меню строится «ни для чего». Собираем своё из тех же
                // источников, но с нашим выделением.
                showOwnMenu(navigator, name);
            }
            catch (Exception e)
            {
                Global.logError(TAG, "open navigator menu", e); //$NON-NLS-1$
            }
        }

        /**
         * Нашлась ли строка объекта в дереве навигатора.
         *
         * <p>Сравнение по URI, а не по ссылке: навигатор и редактор держат разные экземпляры
         * одного объекта, поэтому сравнение по ссылке здесь всегда даёт {@code false}.
         */
        private static boolean isObjectRevealed(CommonViewer viewer, MdObject mdObject)
        {
            Object selected = viewer.getStructuredSelection().getFirstElement();
            return selected instanceof EObject eObject
                && EcoreUtil.getURI(eObject).equals(EcoreUtil.getURI(mdObject));
        }

        /** Штатное меню дерева навигатора — объект в дереве выделен, подменять нечего. */
        private void showNavigatorMenu(CommonNavigator navigator, CommonViewer viewer, LinkedName name)
        {
            Menu menu = viewer.getTree().getMenu();
            if (menu == null || menu.isDisposed())
                return;
            menu.setLocation(menuLocation(name));
            menu.setVisible(true);
        }

        /**
         * Своё меню — когда строка объекта скрыта фильтром навигатора.
         *
         * <p>Наполняется из тех же двух источников, что и штатное меню, и обоими штатными
         * средствами CNF:
         * <ul>
         * <li>{@link NavigatorActionService#fillContextMenu} с нашим {@link ActionContext} —
         * точки вставки меню и пункты провайдеров действий («Открыть», «Open With»,
         * «Справочная информация»);</li>
         * <li>{@link NavigatorActionService#prepareMenuForPlatformContributions} — регистрация
         * меню с нашим провайдером выделения. Именно она создаёт {@code PopupMenuExtender},
         * а тот выставляет {@code activeMenuSelection}. Без неё вклады
         * {@code org.eclipse.ui.menus} с внешними {@code count}/{@code iterate} отсеиваются:
         * эти проверки идут по переменной по умолчанию, которая иначе не определена — так
         * терялось подменю «Ссылки» ({@code ?endof=group.search}).</li>
         * </ul>
         *
         * <p>Меню создаётся один раз на редактор и переиспользуется: регистрация добавляет
         * extender в сайт навигатора, и делать это на каждый щелчок нельзя. Содержимое
         * пересобирается при каждом показе ({@code setRemoveAllWhenShown}).
         */
        private void showOwnMenu(CommonNavigator navigator, LinkedName name)
        {
            IStructuredSelection selection = new StructuredSelection(menuObject(name));
            SelectionSpoof spoof = SelectionSpoof.apply(navigator, selection);

            if (name.ownMenu == null || name.ownMenu.isDisposed())
                createOwnMenu(navigator, selection, name);
            if (name.ownMenu == null)
                return;

            restoreSpoofOnClose(name.ownMenu, spoof);
            name.ownMenu.setLocation(menuLocation(name));
            name.ownMenu.setVisible(true);
        }

        /**
         * Объект, который кладётся в выделение своего меню.
         *
         * <p>Экземпляр из редактора не годится: проверки доступности пунктов
         * ({@code com._1c.g5.v8.dt.md.ui.isAvailable} →
         * {@code NavigatorObjectsAvailability.isAvailable}) начинают с
         * {@code isAlive(eObject)} — {@code ((IBmObject) o).bmGetEngine().isActive()} — и
         * резолвят проект через {@code IV8ProjectManager.getProject(EObject)}. Поэтому берётся
         * экземпляр из BM-модели проекта, то есть тот же, которым оперирует навигатор. Именно
         * на этих проверках отсеивались «Ссылки», «Открыть модуль объекта» и прочие
         * «модульные» пункты.
         *
         * @return BM-экземпляр объекта, а если его не удалось получить — экземпляр редактора
         */
        private MdObject menuObject(LinkedName name)
        {
            if (name.bmObject != null)
                return name.bmObject;

            name.bmObject = name.mdObject;
            try
            {
                IProject project = Global.getActiveProject(editor, false);
                IV8ProjectManager projectManager = Global.getOsgiService(IV8ProjectManager.class);
                IV8Project v8Project = project == null || projectManager == null
                    ? null : projectManager.getProject(project);
                String fullName = GetRef.eObjectToFullName(name.mdObject);
                if (v8Project != null && fullName != null
                    && GoToDefinition.resolveEObjectByQualifiedName(fullName, v8Project) instanceof MdObject resolved)
                {
                    name.bmObject = resolved;
                }
            }
            catch (Exception e)
            {
                Global.logError(TAG, "resolve BM instance", e); //$NON-NLS-1$
            }
            return name.bmObject;
        }

        private void createOwnMenu(CommonNavigator navigator, IStructuredSelection selection, LinkedName name)
        {
            try
            {
                NavigatorActionService actionService = navigator.getNavigatorActionService();

                MenuManager manager = new MenuManager(NAVIGATOR_POPUP_ID, NAVIGATOR_POPUP_ID);
                manager.setRemoveAllWhenShown(true);
                manager.addMenuListener(menu ->
                {
                    // fillContextMenu сам добавляет точки вставки меню навигатора
                    // (customInsertionPoints дескриптора viewer'а либо DEFAULT_GROUPS),
                    // поэтому свой список групп не нужен — он бы ещё и разошёлся с EDT.
                    actionService.setContext(new ActionContext(selection));
                    actionService.fillContextMenu(menu);
                    addSkippedCommands(menu, navigator.getSite());
                });
                registerOwnMenu(navigator, manager, new FixedSelectionProvider(selection));

                name.ownManager = manager;
                name.ownMenu = manager.createContextMenu(titleText);

                // Подменю «Комфорт» добавляется SWT-пунктами, а менеджер меню создан с
                // setRemoveAllWhenShown: при показе он очищает меню и строит заново. Поэтому
                // наполняем в своём SWT.Show — он добавлен после слушателя менеджера, то есть
                // отработает уже по готовому меню. Пункты, работающие с деревом навигатора
                // («Свернуть все другие»), сюда не попадают: они не регистрируются как внешние.
                name.ownMenu.addListener(SWT.Show, event ->
                    ComfortSubmenuHelper.fillExternalMenu(name.ownMenu, navigator, selection));
            }
            catch (Exception e)
            {
                Global.logError(TAG, "create own menu", e); //$NON-NLS-1$
            }
        }

        /**
         * Регистрирует своё меню для вкладов платформы, не трогая модель меню навигатора.
         *
         * <p>{@code PopupMenuExtender} ищет e4-модель всплывающего меню части по идентификатору
         * и, найдя, заново привязывает её к менеджеру, который регистрируется. Штатная
         * {@link NavigatorActionService#prepareMenuForPlatformContributions} регистрирует по
         * идентификатору навигатора — то есть перепривязывала к нашему менеджеру
         * <b>общую</b> модель, и штатное меню навигатора после этого теряло вклады
         * ({@code org.eclipse.ui.menus}: «Создать», «Добавить в расширение», «Переместить …»).
         *
         * <p>Поэтому первая регистрация идёт под собственным уникальным идентификатором
         * (своя модель), а идентификатор навигатора добавляется второй регистрацией с тем же
         * менеджером и провайдером: {@code PartSite} в этом случае лишь добавляет к найденному
         * экстендеру тег {@code popup:<id>}, и вклады навигатора применяются к нашей модели.
         */
        private static void registerOwnMenu(CommonNavigator navigator, MenuManager manager,
            ISelectionProvider provider)
        {
            String ownId = NAVIGATOR_POPUP_ID + ".titleLink." + System.identityHashCode(manager); //$NON-NLS-1$
            navigator.getSite().registerContextMenu(ownId, manager, provider);
            navigator.getSite().registerContextMenu(NAVIGATOR_POPUP_ID, manager, provider);
        }

        /**
         * Добавляет команды, которые платформа в наше меню не приносит.
         *
         * <p>Их вклады объявлены с условием
         * {@code <test args="objectModule" property="com._1c.g5.v8.dt.md.ui.isAvailable"/>},
         * и оно даёт {@code false} даже при выставленных {@code selection} /
         * {@code activeMenuSelection} и живом объекте из BM-модели проекта. Поэтому нужные
         * команды добавляются напрямую, по объявлению вклада: их видимость определяем мы,
         * а не чужой тестер.
         *
         * <p>Сама команда при этом штатная: выполняется с активной частью «Навигатор» и нашим
         * выделением, как если бы её вызвали из меню навигатора.
         */
        private void addSkippedCommands(IMenuManager menu, IServiceLocator services)
        {
            IConfigurationElement declaration = findReferencesSubMenu();
            if (declaration == null)
                return;

            MenuManager references =
                new MenuManager(label(declaration), declaration.getAttribute(ATTR_ID));
            for (IConfigurationElement command : declaration.getChildren(TAG_COMMAND))
            {
                String commandId = command.getAttribute(ATTR_COMMAND_ID);
                if (commandId == null || !isCommandDefined(commandId))
                    continue;

                CommandContributionItemParameter parameter = new CommandContributionItemParameter(
                    services, null, commandId, CommandContributionItem.STYLE_PUSH);
                parameter.label = label(command);
                parameter.mnemonic = command.getAttribute(ATTR_MNEMONIC);
                parameter.icon = icon(command);
                references.add(new CommandContributionItem(parameter));
            }

            if (references.isEmpty())
                return;
            menu.appendToGroup(ICommonMenuConstants.GROUP_SEARCH, references);
        }

        /**
         * Объявление подменю «Ссылки» в реестре расширений — источник подписи, мнемоники,
         * иконки и состава команд.
         *
         * <p>Берётся именно объявление, а не свои строки: {@link IConfigurationElement#getAttribute}
         * возвращает уже переведённое значение {@code %ключа}, поэтому подпись совпадает
         * с меню навигатора при любом языке интерфейса.
         */
        private static IConfigurationElement findReferencesSubMenu()
        {
            for (IConfigurationElement contribution : Platform.getExtensionRegistry()
                .getConfigurationElementsFor(MENUS_EXTENSION_POINT))
            {
                String uri = contribution.getAttribute(ATTR_LOCATION_URI);
                if (uri == null || !uri.contains(NAVIGATOR_POPUP_ID))
                    continue;
                for (IConfigurationElement child : contribution.getChildren(TAG_MENU))
                {
                    if (REFERENCES_SUBMENU_ID.equals(child.getAttribute(ATTR_ID)))
                        return child;
                }
            }
            return null;
        }

        /** Переведённая подпись объявления; ведущие пробелы в {@code label} EDT здесь лишние. */
        private static String label(IConfigurationElement element)
        {
            String label = element.getAttribute(ATTR_LABEL);
            return label == null ? "" : label.trim(); //$NON-NLS-1$
        }

        private static ImageDescriptor icon(IConfigurationElement element)
        {
            String path = element.getAttribute(ATTR_ICON);
            if (path == null)
                return null;
            return AbstractUIPlugin.imageDescriptorFromPlugin(
                element.getContributor().getName(), path);
        }

        private static boolean isCommandDefined(String commandId)
        {
            ICommandService commandService =
                PlatformUI.getWorkbench().getService(ICommandService.class);
            return commandService != null && commandService.getCommand(commandId).isDefined();
        }

        /**
         * Снимает подмену выделения после закрытия своего меню.
         *
         * <p>{@code SWT.Hide} приходит раньше {@code Selection} выбранного пункта, поэтому
         * снятие откладывается таймером: иначе команда выполнилась бы уже при
         * восстановленном (пустом) выделении — ровно тот контекст, ради подмены которого всё
         * и делается. Фокус в редактор не возвращается: навигатор остаётся активной частью,
         * а возврат по таймеру отбирал у него активацию и урезал его следующие меню.
         */
        private static void restoreSpoofOnClose(Menu menu, SelectionSpoof spoof)
        {
            Listener[] onHide = new Listener[1];
            onHide[0] = event ->
            {
                menu.removeListener(SWT.Hide, onHide[0]);
                menu.getDisplay().timerExec(SPOOF_RESTORE_DELAY_MS, spoof::restore);
            };
            menu.addListener(SWT.Hide, onHide[0]);
        }

        /** Свои меню живут вместе с редактором — освобождаются при уничтожении заголовка. */
        private void disposeOwnMenus()
        {
            for (LinkedName name : names)
                disposeOwnMenu(name);
        }

        private static void disposeOwnMenu(LinkedName name)
        {
            if (name.ownManager == null)
                return;
            try
            {
                name.ownManager.dispose();
            }
            catch (Exception e)
            {
                Global.logError(TAG, "dispose own menu", e); //$NON-NLS-1$
            }
            name.ownManager = null;
            name.ownMenu = null;
        }

        /** Точка под именем объекта в экранных координатах. */
        private Point menuLocation(LinkedName name)
        {
            int start = name.start < 0 ? 0 : name.start;
            Point at = titleText.getLocationAtOffset(start);
            return titleText.toDisplay(at.x, at.y + titleText.getLineHeight());
        }

        /**
         * Родительские подсистемы вложенной подсистемы, снаружи внутрь.
         * Подчинённая подсистема — отдельный объект верхнего уровня BM, контейнером
         * родителя не является: цепочка берётся из полного имени
         * ({@code Подсистема.Продажи.Подсистема.Заказы} → {@code Подсистема.Продажи}),
         * а если имя не разрешается — из {@link Subsystem#getParentSubsystem()}.
         */
        private static List<MdObject> ancestorSubsystems(MdObject child, IEditorPart editor)
        {
            if (!(child instanceof Subsystem subsystem))
                return List.of();

            List<MdObject> nearestFirst = parentsViaFullName(child, editor);
            if (nearestFirst.isEmpty())
                nearestFirst = parentsViaReference(subsystem);
            Collections.reverse(nearestFirst);
            return nearestFirst;
        }

        /**
         * Ближайший родитель первым:
         * {@code Подсистема.А.Подсистема.Б.Подсистема.В} → Б, затем А.
         */
        private static List<MdObject> parentsViaFullName(MdObject child, IEditorPart editor)
        {
            List<MdObject> nearestFirst = new ArrayList<>();
            String parentName = parentSubsystemFullName(GetRef.eObjectToFullName(child));
            while (parentName != null)
            {
                MdObject resolved = resolveMdObjectByFullName(parentName, editor);
                if (resolved == null)
                    break;
                nearestFirst.add(resolved);
                parentName = parentSubsystemFullName(parentName);
            }
            return nearestFirst;
        }

        /** Ближайший родитель первым. Обрыв при цикле и после 32 уровней. */
        private static List<MdObject> parentsViaReference(Subsystem subsystem)
        {
            List<MdObject> nearestFirst = new ArrayList<>();
            try
            {
                Subsystem parent = subsystem.getParentSubsystem();
                for (int guard = 0; parent != null && guard < 32; guard++)
                {
                    if (parent == subsystem || nearestFirst.contains(parent))
                        break;
                    String name = parent.getName();
                    if (name != null && !name.isEmpty())
                        nearestFirst.add(parent);
                    parent = parent.getParentSubsystem();
                }
            }
            catch (RuntimeException e)
            {
                Global.logError(TAG, "parent subsystem", e); //$NON-NLS-1$
            }
            return nearestFirst;
        }

        /**
         * Полное имя родительской подсистемы.
         * {@code Подсистема.Продажи.Подсистема.Заказы} → {@code Подсистема.Продажи}.
         * У подсистемы верхнего уровня родителя-подсистемы нет — {@code null}.
         */
        private static String parentSubsystemFullName(String fullName)
        {
            if (fullName == null || fullName.isEmpty())
                return null;
            int nameDot = fullName.lastIndexOf('.');
            if (nameDot <= 0)
                return null;
            int typeDot = fullName.lastIndexOf('.', nameDot - 1);
            if (typeDot < 0)
                return null;
            String type = fullName.substring(typeDot + 1, nameDot);
            if (!"Подсистема".equals(type)) //$NON-NLS-1$
                return null;
            return fullName.substring(0, typeDot);
        }

        /**
         * Владелец формы или макета — объект метаданных, в котором они лежат
         * ({@code Справочник.Валюты} для {@code Справочник.Валюты.Форма.ФормаСписка}).
         * Общие форма и макет принадлежат конфигурации — для них {@code null}.
         */
        private static MdObject findOwnerMdObject(MdObject child, IEditorPart editor)
        {
            MdObject owner = ownerFromContainer(child);
            if (owner != null)
                return isNestedFormOrTemplate(child) ? owner : null;
            if (!isNestedFormOrTemplate(child))
                return null;
            return resolveOwnerByFullName(child, editor);
        }

        private static boolean isNestedFormOrTemplate(MdObject child)
        {
            if (child instanceof BasicForm || child instanceof BasicTemplate)
            {
                for (EObject current = child.eContainer(); current != null; current = current.eContainer())
                {
                    if (current instanceof Configuration)
                        return false;
                    if (current instanceof MdObject)
                        return true;
                }
            }
            return ownerFullName(GetRef.eObjectToFullName(child)) != null;
        }

        private static MdObject ownerFromContainer(MdObject child)
        {
            for (EObject current = child.eContainer(); current != null; current = current.eContainer())
            {
                if (current instanceof Configuration)
                    return null;
                if (current instanceof MdObject owner)
                {
                    String name = owner.getName();
                    if (name != null && !name.isEmpty())
                        return owner;
                }
            }
            return null;
        }

        private static MdObject resolveOwnerByFullName(MdObject child, IEditorPart editor)
        {
            return resolveMdObjectByFullName(ownerFullName(GetRef.eObjectToFullName(child)), editor);
        }

        private static MdObject resolveMdObjectByFullName(String fullName, IEditorPart editor)
        {
            if (fullName == null)
                return null;
            try
            {
                IProject project = Global.getActiveProject(editor, false);
                IV8ProjectManager projectManager = Global.getOsgiService(IV8ProjectManager.class);
                IV8Project v8Project = project == null || projectManager == null
                    ? null : projectManager.getProject(project);
                if (v8Project != null
                    && GoToDefinition.resolveEObjectByQualifiedName(fullName, v8Project) instanceof MdObject resolved)
                {
                    return resolved;
                }
            }
            catch (Exception e)
            {
                Global.logError(TAG, "resolve MdObject " + fullName, e); //$NON-NLS-1$
            }
            return null;
        }

        /**
         * Полное имя владельца вложенной формы или макета:
         * {@code Справочник.Валюты.Форма.ФормаСписка} → {@code Справочник.Валюты}.
         */
        private static String ownerFullName(String fullName)
        {
            if (fullName == null || fullName.isEmpty())
                return null;
            int lastDot = fullName.lastIndexOf('.');
            if (lastDot <= 0)
                return null;
            String withoutObjectName = fullName.substring(0, lastDot);
            int typeDot = withoutObjectName.lastIndexOf('.');
            if (typeDot <= 0)
                return null;
            String nestedType = withoutObjectName.substring(typeDot + 1);
            if (!"Форма".equals(nestedType) && !"Макет".equals(nestedType)) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            return withoutObjectName.substring(0, typeDot);
        }

        /** Имя в заголовке, ведущее в меню навигатора для конкретного объекта. */
        private static final class LinkedName
        {
            final MdObject mdObject;

            /** {@code true} — владелец формы/макета, {@code false} — объект редактора. */
            final boolean owner;

            int start = -1;

            int length;

            MdObject bmObject;

            MenuManager ownManager;

            Menu ownMenu;

            LinkedName(MdObject mdObject, boolean owner)
            {
                this.mdObject = mdObject;
                this.owner = owner;
            }
        }

        /**
         * Временная подмена выделения активной части, пока показывается своё меню.
         *
         * <p>Нужна, когда строка объекта скрыта фильтром навигатора: выделить её в дереве
         * нельзя (SWT-элемента просто нет), а условия видимости вкладов проверяют выделение.
         * Дерево при этом не трогается — ни снятия фильтра, ни перестроения, ни визуальных
         * побочек.
         *
         * <p>Подменяется выделение активной части через {@link ESelectionService} — источник
         * переменной {@code selection}. Проверено логом: при пустом {@code selection} в меню
         * остаются только «Создать», «Импорт», «Обновить» и подобные. Переменную
         * {@code activeMenuSelection} подменять не нужно: её выставляет
         * {@code PopupMenuExtender}, который создаётся при регистрации нашего меню
         * (см. {@link #createOwnMenu}) и уже получает наш провайдер выделения.
         */
        private static final class SelectionSpoof
        {
            private ESelectionService selectionService;

            private Object previousSelection;

            private boolean selectionReplaced;

            static SelectionSpoof apply(CommonNavigator navigator, IStructuredSelection selection)
            {
                SelectionSpoof spoof = new SelectionSpoof();
                Object object = selection.getFirstElement();
                spoof.selectionService = navigator.getSite().getService(ESelectionService.class);
                if (spoof.selectionService == null || object == null)
                    return spoof;

                spoof.previousSelection = spoof.selectionService.getSelection();
                spoof.selectionService.setSelection(object);
                spoof.selectionReplaced = true;
                return spoof;
            }

            void restore()
            {
                if (!selectionReplaced)
                    return;
                selectionService.setSelection(previousSelection);
                selectionReplaced = false;
            }
        }

        /** Провайдер с неизменным выделением — подставляется вместо провайдера навигатора. */
        private static final class FixedSelectionProvider implements ISelectionProvider
        {
            private final IStructuredSelection selection;

            FixedSelectionProvider(IStructuredSelection selection)
            {
                this.selection = selection;
            }

            @Override
            public ISelection getSelection()
            {
                return selection;
            }

            // Слушатели не нужны: провайдер живёт только на время показа меню и выделение
            // никогда не меняет. Исключения бросать нельзя — на него могут подписаться.
            @Override public void addSelectionChangedListener(ISelectionChangedListener listener)    {}
            @Override public void removeSelectionChangedListener(ISelectionChangedListener listener) {}
            @Override public void setSelection(ISelection newSelection)                              {}
        }

        /**
         * Панель «Навигатор», сделанная активной частью.
         *
         * <p>Активация обязательна: видимость пунктов меню («Найти подписки на события»,
         * «Конструкторы», «Стандартные реквизиты», «Удалить», «Свойства» и др.) привязана
         * к активной части, и при активном редакторе такие вклады отсеиваются — меню
         * получается короче настоящего меню навигатора. Скрытая панель при этом
         * показывается: без неё активация невозможна.
         */
        private static CommonNavigator activateNavigator()
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return null;
            IWorkbenchPage page = window.getActivePage();
            if (page == null)
                return null;

            IViewPart view = page.findView(Global.NAVIGATOR_VIEW_ID);
            try
            {
                // showView и активирует, и делает панель видимой, если она была скрыта
                view = page.showView(Global.NAVIGATOR_VIEW_ID);
            }
            catch (Exception e)
            {
                Global.logError(TAG, "show navigator view", e); //$NON-NLS-1$
                if (view == null)
                    return null;
            }
            return view instanceof CommonNavigator navigator ? navigator : null;
        }
    }
}
