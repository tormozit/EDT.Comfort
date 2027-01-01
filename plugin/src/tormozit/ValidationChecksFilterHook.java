package tormozit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.text.Collator;
import java.util.function.Function;
import java.util.function.Predicate;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.BundleContext;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import org.eclipse.core.databinding.observable.IObservable;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.core.resources.IProject;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.preference.IPreferencePage;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.CheckboxTableViewer;
import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.ICheckStateProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.browser.ProgressListener;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Sash;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPropertyPage;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.eclipse.ui.editors.text.EditorsUI;
import org.eclipse.ui.texteditor.AnnotationPreference;

import com._1c.g5.v8.dt.common.localization.LocalizedEnumProvider;
import com._1c.g5.v8.dt.common.ui.controls.search.SearchBox;
import com._1c.g5.v8.dt.ui.DtUiUtil;
import com._1c.g5.v8.dt.ui.V8UiSharedImages;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;
import com._1c.g5.v8.dt.ui.validation.ChecksViewerControl;
import com._1c.g5.v8.dt.ui.validation.ChecksViewerProvider;
import com._1c.g5.v8.dt.ui.validation.IChecksTreeNode;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com.e1c.g5.v8.dt.check.settings.ICheckSettings;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.INamedElement;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

/**
 * Многословный фильтр ({@link SmartMatcher}, AND по словам) на странице «Валидация»
 * (Свойства проекта / Параметры → V8 → Валидация,
 * {@code com._1c.g5.v8.dt.internal.ui.validation.ValidationPreferencePage}).
 *
 * <p>Разведка декомпиляцией показала: поле поиска там уже штатный
 * {@link SearchBox} (не голый {@code Text}), но матчинг по тексту делает не
 * {@code ViewerFilter}, а отдельный {@code CheckFilter} (predicate,
 * {@code com._1c.g5.v8.dt.common.StringUtils.fuzzyMatch} — нечёткая подстрока)
 * прямо внутри content-провайдера дерева ({@code ChecksTreeProvider}). Пакет
 * {@code internal.ui.validation} не экспортирован — {@code CheckFilter}/
 * {@code ChecksTreeViewer}/страница недоступны для прямого импорта, только
 * рефлексия; {@code ChecksViewerControl}/{@code IChecksTreeNode}
 * (пакет {@code com._1c.g5.v8.dt.ui.validation}) экспортированы и используются
 * напрямую.
 *
 * <p>Согласовано с пользователем: поверх штатного дерева добавляется
 * собственный {@link ViewerFilter} на {@link SmartMatcher}, а штатный
 * {@code CheckFilter} не трогается вовсе — вместо него {@code SearchBox}
 * получает свою персистентную историю ({@link FilterInputBox#attachHistoryKeepLayout}
 * / {@link FilterInputBox.Scope#VALIDATION_CHECKS} — обязательно, см. правило
 * «Подключение фильтра» в AGENTS.md: голая {@code InMemorySearchHistory} теряет
 * историю при закрытии диалога; compact-ширину не ставим — штатное поле
 * тянется в строке с тулбаром), поэтому {@code CheckFilter.getActivePattern()}
 * остаётся пустым навсегда и его текстовый матчинг (fuzzy) становится
 * безусловно {@code true} ({@code testSearchWithoutId} — байткод подтверждает
 * short-circuit на пустом паттерне). Это исключает риск
 * порчи истории поиска (которую до правки хранил тот же {@code CheckFilter}
 * как {@code ISearchHistory}) — вариант с принудительным сбросом его паттерна
 * после каждого поиска отвергнут именно из-за этого риска.
 *
 * <p>Узел дерева виден, если под {@link SmartMatcher#matches(String)}
 * попадает его собственный заголовок ({@link IChecksTreeNode#getValue()}.
 * {@code getTitle()}) или заголовок любого потомка — правило одинаково для
 * категорий и отдельных проверок.
 *
 * <p>Тот же {@link ValidationSearchFilter} чинит переключатели отбора
 * (критичность, тип, включённые/выключенные, изменённые/неизменённые), которые
 * в EDT не работают вовсе — баг
 * <a href="https://github.com/1C-Company/1c-edt-issues/issues/2314">2314</a>,
 * разбор причины см. в javadoc самого фильтра.
 *
 * <p>Подсветка совпадений: у страницы уже есть штатная подсветка
 * ({@code SearchStyledLabelProviderDelegate} на единственной колонке дерева),
 * но она тоже читает паттерн из {@code ISearchHistory}, переданного в
 * конструктор {@code ChecksTreeViewer} (тот же {@code CheckFilter}) —
 * захваченного ОДИН РАЗ при создании дерева, до нашего патча. Подмена
 * {@code searchBox.setHistory(...)} на неё не влияет (другой объект), поэтому
 * своя подсветка через {@link CellLabelHighlightWrapper} на колонке 0
 * {@code checksViewer} — отдельно от {@link ValidationSearchFilter}.
 *
 * <p>Ctrl+C на дереве проверок и полях страницы (идентификатор {@code StyledText},
 * параметры проверки, …) — через {@link CopyCommandSupport}: в диалоге свойств
 * Win32-акселератор Copy съедает клавишу до SWT. Поля параметров пересоздаются
 * при смене строки — донастраиваем копирование лениво по {@code FocusIn}.
 */
public final class ValidationChecksFilterHook implements IStartup
{
    private static final String PAGE_CLASS_NAME =
        "com._1c.g5.v8.dt.internal.ui.validation.ValidationPreferencePage"; //$NON-NLS-1$
    /** Новое название страницы (issue 401): «Валидация» → «Проверки». */
    static final String PAGE_TITLE = "Проверки"; //$NON-NLS-1$
    /** Цель открытия для нашего хука; штатный applyData EDT этот ключ не обрабатывает. */
    static final String OPEN_CHECK_DATA_KEY = "tormozit.validationCheckToOpen"; //$NON-NLS-1$
    private static final String OPEN_COLUMN_FILTER_DATA_KEY = "tormozit.validationColumnFilterToOpen"; //$NON-NLS-1$

    private record CheckColumnFilter(int column, String value) {}
    private static final String RECOMPUTE_MENU_KEY = "tormozit.checkRecomputeMenuOwner";
    private static final String PATCHED_KEY = "tormozit.validationChecksFilterPatched"; //$NON-NLS-1$
    private static final String PAGE_COPY_ROOT_KEY = "tormozit.validationPageCopyRoot"; //$NON-NLS-1$
    private static final String COPY_WIRED_KEY = "tormozit.validationCopyWired"; //$NON-NLS-1$
    private static final String COMPACT_ROW_KEY = "tormozit.validationSettingsRowCompact"; //$NON-NLS-1$
    private static final int MAX_ATTEMPTS = 30;
    private static final int RETRY_MS = 100;
    /** Колонки-иконки таблицы («Тип», «Критичность») идут первыми и ширины не сохраняют. */
    private static final int ICON_COLUMN_COUNT = 2;
    /** Минимальная ширина полей правой панели — она и определяет, насколько её можно сузить. */
    private static final int NARROW_FIELD_WIDTH = 60;
    /** Предпочтительная ширина области «список проверок + панель настроек» (см. {@link #relaxBodyMinimumWidth}). */
    private static final int BODY_WIDTH_HINT = 300;
    /** Страница «Аннотации» окна «Параметры» — та же, что открывает линейка обзора. */
    private static final String ANNOTATIONS_PAGE_ID = "org.eclipse.ui.editors.preferencePages.Annotations"; //$NON-NLS-1$
    /** Критичность, показанная значком аннотации, — по ней открываются её настройки. */
    private static final String MODULE_SEVERITY_KEY = "tormozit.moduleSeverity"; //$NON-NLS-1$
    /** Служба, знающая соответствие критичности и вида аннотации (см. {@link #moduleAnnotation}). */
    private static final String CHECK_EXECUTOR_CLASS = "com.e1c.g5.v8.dt.internal.check.ICheckExecutor"; //$NON-NLS-1$

    private static final Map<IssueSeverity, ModuleAnnotation> MODULE_ANNOTATIONS =
        new EnumMap<>(IssueSeverity.class);
    private static Object checkExecutorService;
    private static boolean checkExecutorResolved;
    private static final String EXCLUDED_NAMES_FRAGMENT = "исключаемых имен объектов"; //$NON-NLS-1$
    private static final String EXCLUDED_NAMES_SHORT = "исключаемых объектов"; //$NON-NLS-1$
    /** Название типа {@code IssueType.WARNING} в местах, которые перехватывает плагин (issue 401). */
    static final String OTHER_WARNING_TYPE_TITLE = "Прочее предупреждение"; //$NON-NLS-1$
    /**
     * Название типа {@code IssueType.ERROR}: штатное «Ошибка конфигурации» совпадает
     * с критичностью {@code MarkerSeverity.ERRORS} и с флажком отбора языковых/сборочных
     * ошибок. «Прочая ошибка» — в пару к {@link #OTHER_WARNING_TYPE_TITLE}.
     */
    static final String OTHER_ERROR_TYPE_TITLE = "Прочая ошибка"; //$NON-NLS-1$

    private static final WeakHashMap<Shell, Boolean> pendingWiring = new WeakHashMap<>();
    private static final Map<Display, Image> OTHER_WARNING_ICONS = new WeakHashMap<>();
    private static final Map<Display, Image> TABLE_MODE_ICONS = new WeakHashMap<>();
    private static boolean lazyCopyFilterInstalled;

    /** Регистрируется до загрузки штатного дерева проверок. */
    static void installWeavingHook(BundleContext context)
    {
        context.registerService(WeavingHook.class, new ChecksTreeStyleHook(), null);
    }

    private static final class ChecksTreeStyleHook implements WeavingHook
    {
        @Override
        public void weave(WovenClass type)
        {
            if (type.getState() != WovenClass.TRANSFORMING
                || !"com._1c.g5.v8.dt.internal.ui.validation.ChecksTreeViewer".equals(type.getClassName()))
                return;
            // EDT передаёт SWT.CHECK в CheckboxTreeViewer(Composite, int),
            // а SWT при отсутствии MULTI добавляет SINGLE. Меняем стиль до создания Tree.
            ClassReader reader = new ClassReader(type.getBytes());
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            boolean[] changed = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"<init>".equals(name))
                        return visitor;
                    return new MethodVisitor(Opcodes.ASM9, visitor)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKESPECIAL && "<init>".equals(method)
                                && "org/eclipse/jface/viewers/CheckboxTreeViewer".equals(owner)
                                && "(Lorg/eclipse/swt/widgets/Composite;I)V".equals(desc))
                            {
                                super.visitLdcInsn(~SWT.SINGLE);
                                super.visitInsn(Opcodes.IAND);
                                super.visitLdcInsn(SWT.MULTI);
                                super.visitInsn(Opcodes.IOR);
                                changed[0] = true;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                }
            }, 0);
            if (changed[0])
                type.setBytes(writer.toByteArray());
        }
    }
    /** Сколько страниц проверок сейчас открыто — ограничивает патч меню отбора (см. {@link #patchTypeMenu}). */
    private static int openPages;

    @Override
    public void earlyStartup()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> install(display));
    }

    private static void install(Display display)
    {
        if (display == null || display.isDisposed())
            return;

        Listener listener = event ->
        {
            if (event.widget instanceof Menu menu)
            {
                if (!ComfortSettings.isReplaceListFiltersEnabled())
                    return;
                patchTypeMenu(menu);
                patchCheckReferencesMenu(menu);
                return;
            }
            if (!(event.widget instanceof Shell shell) || shell.isDisposed())
                return;
            PreferenceDialog dialog = findPreferenceDialog(shell);
            if (dialog == null)
                return;
            scheduleWireOnce(display, shell, dialog);
        };

        display.addFilter(SWT.Show, listener);
        display.addFilter(SWT.Activate, listener);
        display.addFilter(SWT.MouseEnter, ValidationChecksFilterHook::patchParameterTooltip);
        Debug.log("install: installed"); //$NON-NLS-1$
    }

    /** Подпись параметра {@code onlyOpenModules} проверок Комфорта ({@code OpenModulesOnly.TITLE} бандла проверок). */
    private static final String OPEN_MODULES_ONLY_TITLE = "Только в редакторах"; //$NON-NLS-1$

    private static final String OPEN_MODULES_ONLY_TOOLTIP =
        "Проверять только модули и объекты, открытые в редакторах. "
            + "Не действует в команде «Запустить проверки» на странице проверок.";

    private static final String EXCLUDED_QUERY_TEXTS_TITLE = "Шаблон исключаемых текстов";
    private static final String EXCLUDED_QUERY_TEXTS_TOOLTIP =
        "Пропускать проверку запроса, если в его тексте есть совпадение с этим регулярным выражением. "
            + "Пустое значение отключает исключение по шаблону.";

    /**
     * Подписи параметров {@code checkOnSyntaxErrors} и {@code showInternalCheckResults} делегирующих
     * проверок языка запросов ({@code BaseQlDelegatingCheck}: {@code bsl-ql-hub}, {@code dcs-ql-hub},
     * {@code form-ql-hub}) — штатные, без своей подсказки.
     */
    private static final Map<String, String> PARAMETER_TOOLTIPS = Map.of(
        "Проверять запрос если в нем синтаксические ошибки", //$NON-NLS-1$
        "Проверять запрос внутренними проверками языка запросов, даже если в нём есть синтаксические ошибки. "
            + "Если флажок снят, у запроса с синтаксическими ошибками выводятся только они. "
            + "Вместе с флажком «Показывать результаты внутренних проверок» синтаксические ошибки "
            + "попадают в список проблем дважды.",
        "Показывать результаты внутренних проверок", //$NON-NLS-1$
        "Выводить в список проблем ошибки и предупреждения внутренних проверок языка запросов — "
            + "те же, что отмечаются в редакторе запроса. Если флажок снят, выводятся только ошибки "
            + "разбора текста запроса.",
        OPEN_MODULES_ONLY_TITLE, OPEN_MODULES_ONLY_TOOLTIP);

    /**
     * EDT пересоздаёт элементы параметров при смене проверки. Подсказки ставим при наведении.
     */
    private static void patchParameterTooltip(Event event)
    {
        if (openPages <= 0 || !(event.widget instanceof Control control) || control.isDisposed())
            return;
        String text;
        if (control instanceof Button button && (button.getStyle() & SWT.CHECK) != 0)
            text = PARAMETER_TOOLTIPS.get(button.getText());
        else if (control instanceof Label label && EXCLUDED_QUERY_TEXTS_TITLE.equals(label.getText()))
            text = EXCLUDED_QUERY_TEXTS_TOOLTIP;
        else
            return;
        if (text == null)
            return;
        String tooltip = TooltipText.wrap(control, text + Global.pluginSignForTooltip());
        if (!tooltip.equals(control.getToolTipText()))
            control.setToolTipText(tooltip);
    }

    /**
     * Подменю «Тип» в меню отбора над списком проверок: «Предупреждение» →
     * «Прочее предупреждение», «Ошибка конфигурации» → «Прочая ошибка» (issue 401).
     *
     * <p>Меню строится заново на каждый показ (штатный {@code CheckFilterMenuProvider}
     * пересоздаёт {@code MenuManager} в {@code Action.run}), поэтому ловим показ,
     * а не создание. Чтобы не задеть чужие меню EDT, требуем два признака сразу:
     * страница проверок сейчас открыта и в этом же меню есть пункты других типов
     * проблем. Названия сравниваем с {@code LocalizedEnumProvider}, а не с
     * жёсткой строкой — на другом языке интерфейса тоже сработает.
     */
    private static void patchTypeMenu(Menu menu)
    {
        if (openPages <= 0 || menu.isDisposed())
            return;

        String warningTitle = LocalizedEnumProvider.getLocalizedString(IssueType.WARNING);
        String errorTitle = LocalizedEnumProvider.getLocalizedString(IssueType.ERROR);
        String spellingTitle = LocalizedEnumProvider.getLocalizedString(IssueType.SPELLING);
        String codeStyleTitle = LocalizedEnumProvider.getLocalizedString(IssueType.CODE_STYLE);
        MenuItem warningItem = null;
        MenuItem errorItem = null;
        boolean otherTypesPresent = false;
        for (MenuItem item : menu.getItems())
        {
            String text = item.getText();
            if (text == null)
                continue;
            if (text.equals(warningTitle))
                warningItem = item;
            else if (text.equals(errorTitle))
                errorItem = item;
            else if (text.equals(spellingTitle) || text.equals(codeStyleTitle))
                otherTypesPresent = true;
        }
        if (!otherTypesPresent)
            return;
        if (warningItem != null)
        {
            warningItem.setText(OTHER_WARNING_TYPE_TITLE);
            Image icon = typeImage(menu.getDisplay(), IssueType.WARNING);
            if (icon != null)
                warningItem.setImage(icon);
        }
        if (errorItem != null)
            errorItem.setText(OTHER_ERROR_TYPE_TITLE);
    }

    /** Переход из окна отбора проблем к проверкам выбранного типа (issue 811). */
    static void openForType(Shell shell, IProject project, IssueType type)
    {
        if (type != null)
            openForColumn(shell, project, new CheckColumnFilter(0, localizedType(type)));
    }

    /** null означает пустую критичность, как в информационных строках BSL. */
    static void openForSeverity(Shell shell, IProject project, IssueSeverity severity)
    {
        openForColumn(shell, project, new CheckColumnFilter(1, localizedSeverity(severity)));
    }

    private static void openForColumn(Shell shell, IProject project, CheckColumnFilter filter)
    {
        if (project == null)
            return;
        PreferenceDialog dialog = PreferencesUtil.createPropertyDialogOn(shell, project,
            "com.e1c.g5.v8.dt.checks.properties", null, Map.of(OPEN_COLUMN_FILTER_DATA_KEY, filter)); //$NON-NLS-1$
        if (dialog != null)
            dialog.open();
    }

    /** Часть флажка «Показывать ошибки конфигурации», соответствующая MarkerSeverity.ERRORS. */
    static int internalBslErrorCheckCount()
    {
        return (int)InternalBslChecks.ENTRIES.values().stream().filter(InternalBslChecks.Entry::canReportError).count();
    }

    private static PreferenceDialog findPreferenceDialog(Shell shell)
    {
        Shell current = shell;
        while (current != null && !current.isDisposed())
        {
            if (current.getData() instanceof PreferenceDialog dialog)
                return dialog;
            current = current.getParent() instanceof Shell parent ? parent : null;
        }
        return null;
    }

    private static void scheduleWireOnce(Display display, Shell shell, PreferenceDialog dialog)
    {
        synchronized (pendingWiring)
        {
            if (Boolean.TRUE.equals(pendingWiring.get(shell)))
                return;
            pendingWiring.put(shell, Boolean.TRUE);
        }

        IPageChangedListener pageListener = event -> tryPatchSelected(event.getSelectedPage(), dialog);
        dialog.addPageChangedListener(pageListener);
        scheduleRetry(display, shell, dialog, 0);
    }

    private static void scheduleRetry(Display display, Shell shell, PreferenceDialog dialog, int attempt)
    {
        if (shell.isDisposed())
            return;
        if (tryPatchSelected(dialog.getSelectedPage(), dialog) || attempt >= MAX_ATTEMPTS)
            return;
        display.timerExec(RETRY_MS, () -> scheduleRetry(display, shell, dialog, attempt + 1));
    }

    /** @return {@code true}, если для текущей выбранной страницы больше нечего делать (не наша страница или уже пропатчена). */
    private static boolean tryPatchSelected(Object selected, PreferenceDialog dialog)
    {
        if (!(selected instanceof IPreferencePage page) || !PAGE_CLASS_NAME.equals(page.getClass().getName()))
            return true;
        return tryPatch(page, dialog);
    }

    private static boolean tryPatch(IPreferencePage page, PreferenceDialog dialog)
    {
        try
        {
            Object controlObj = Global.getField(page, "checksViewerControl"); //$NON-NLS-1$
            if (!(controlObj instanceof ChecksViewerControl control))
            {
                Debug.log("tryPatch WAIT: checksViewerControl=" //$NON-NLS-1$
                    + (controlObj == null ? "null" : controlObj.getClass().getName())); //$NON-NLS-1$
                return false;
            }

            Object treeViewerObj = Global.getField(control, "checksViewer"); //$NON-NLS-1$
            if (!(treeViewerObj instanceof TreeViewer treeViewer) || treeViewer.getControl().isDisposed())
            {
                Debug.log("tryPatch WAIT: checksViewer not ready"); //$NON-NLS-1$
                return false;
            }
            // Назначение строки при открытии не зависит от замены фильтров:
            // команды передают цель только сюда, а не в штатный applyData EDT.
            InternalBslChecks.install(control, treeViewer);
            installBuiltinCheckDescriptions(control, page.getControl(), treeViewer);
            if (!ComfortSettings.isReplaceListFiltersEnabled())
            {
                InternalBslChecks.installDetails(control);
                ChecksSelectionMemory.install(control, treeViewer, dialog);
                CheckDescriptionRefresh.install(page);
                return true;
            }
            if (Boolean.TRUE.equals(treeViewer.getControl().getData(PATCHED_KEY)))
                return true;

            Control pageControl = page.getControl();
            SearchBox searchBox = pageControl != null ? findSearchBox(pageControl) : null;
            if (searchBox == null)
            {
                Debug.log("tryPatch WAIT: searchBox not found"); //$NON-NLS-1$
                return false;
            }

            ValidationSearchFilter filter = new ValidationSearchFilter(resolveCheckFilter(control), control.getChecksViewerProvider().getProject());
            filter.captureInitialExpanded(treeViewer);
            treeViewer.addFilter(filter);
            CellLabelHighlightWrapper highlight = installHighlight(treeViewer);

            // Персистентная история (см. правило «Подключение фильтра» в AGENTS.md) —
            // штатный CheckFilter (см. javadoc класса) больше не получает savePattern()
            // и его activePattern остаётся пустым.
            // Compact 300 px здесь слишком узкий: штатно SearchBox тянется
            // в строке с тулбаром (fillDefaults + minSize 100 + grab).
            relaxBodyMinimumWidth(treeViewer);
            ChecksTablePane tablePane = ChecksTablePane.install(control, treeViewer, filter, pageControl);
            Control descriptionViewer = findCheckViewer(pageControl);
            if (descriptionViewer != null)
                descriptionViewer.setData("tormozit.prepareReplacementNavigation", (Runnable)() -> { //$NON-NLS-1$
                    searchBox.setText(""); //$NON-NLS-1$
                    applySearch(treeViewer, filter, highlight, ""); //$NON-NLS-1$
                    if (tablePane != null)
                        tablePane.setTableMode(false);
                });
            registerCheckReferencesMenu(control, treeViewer.getTree(), () ->
                treeViewer.getStructuredSelection().getFirstElement() instanceof IChecksTreeNode node
                    ? node.getValue() : null);
            TreeExpander.installWhitelisted(TreeExpander.Target.VALIDATION_CHECKS, treeViewer);
            installAutoExpandOnReset(treeViewer, filter);

            FilterInputBox.attachHistoryKeepLayout(searchBox, FilterInputBox.Scope.VALIDATION_CHECKS);
            searchBox.setSearchListener((text, monitor) -> applySearch(treeViewer, filter, highlight, text));
            searchBox.setToolTipText(FilterInputBox.FLAT_FILTER_TOOLTIP);

            if (pageControl != null)
            {
                pageControl.setData(PAGE_COPY_ROOT_KEY, Boolean.TRUE);
                wirePageCopy(pageControl);
                installLazyCopyFilter(treeViewer.getControl().getDisplay());
            }

            applyPageTitle(page, dialog);
            compactSettingsRow(control);
            InternalBslChecks.installDetails(control);
            ChecksSelectionMemory.install(control, treeViewer, dialog);
            CheckDescriptionRefresh.install(page);

            Object pageData = Global.getField(dialog, "pageData"); //$NON-NLS-1$
            if (pageData instanceof Map<?, ?> data
                && data.get(OPEN_COLUMN_FILTER_DATA_KEY) instanceof CheckColumnFilter requested)
            {
                if (tablePane != null)
                    tablePane.openColumn(requested);
            }

            openPages++;
            treeViewer.getControl().addDisposeListener(event -> openPages--);
            treeViewer.getControl().setData(PATCHED_KEY, Boolean.TRUE);
            return true;
        }
        catch (Exception e)
        {
            Debug.log("tryPatch failed: " + e); //$NON-NLS-1$
            return false;
        }
    }

    private static final Map<Control, CheckReferencesMenu> CHECK_REFERENCES_MENUS = new WeakHashMap<>();

    private record CheckReferencesMenu(ChecksViewerControl control,
        java.util.function.Supplier<INamedElement> selection) {}

    private static void registerCheckReferencesMenu(ChecksViewerControl control, Control widget,
        java.util.function.Supplier<INamedElement> selection)
    {
        CHECK_REFERENCES_MENUS.put(widget, new CheckReferencesMenu(control, selection));
        widget.addDisposeListener(event -> CHECK_REFERENCES_MENUS.remove(widget));
        if (widget.getMenu() == null)
            widget.setMenu(new Menu(widget));
        ComfortSubmenuHelper.useRootForComfortCommands(widget.getMenu());
    }

    private static void patchCheckReferencesMenu(Menu menu)
    {
        for (Map.Entry<Control, CheckReferencesMenu> entry : CHECK_REFERENCES_MENUS.entrySet())
        {
            if (entry.getKey().isDisposed() || entry.getKey().getMenu() != menu)
                continue;
            CheckReferencesMenu context = entry.getValue();
            // EDT может заменить меню после регистрации контрола; помечаем актуальное меню при каждом показе.
            ComfortSubmenuHelper.useRootForComfortCommands(menu);
            String marker = "tormozit.checkReferences"; //$NON-NLS-1$
            MenuItem item = null;
            for (MenuItem candidate : menu.getItems())
                if (Boolean.TRUE.equals(candidate.getData(marker)))
                    item = candidate;
            if (item == null)
            {
                item = new MenuItem(menu, SWT.PUSH, 0);
                item.setData(marker, Boolean.TRUE);
                item.setData(ComfortSubmenuHelper.FIRST_ITEM_MARKER, Boolean.TRUE);
                item.setText("Найти ссылки"); //$NON-NLS-1$
                ComfortSubmenuHelper.setMenuItemTooltip(item,
                    "Найти эту проверку в настройках подавления проверок текущего проекта"); //$NON-NLS-1$
                item.addListener(SWT.Selection, event ->
                {
                    INamedElement settings = context.selection().get();
                    CheckUid uid = settings != null ? settings.getId() : null;
                    if (uid != null)
                        SuppressionReferencesSearch.findReferences(
                            context.control().getChecksViewerProvider().getProject(), uid);
                });
            }
            INamedElement selected = context.selection().get();
            item.setEnabled(selected instanceof ICheckSettings && selected.getId() != null
                && context.control().getChecksViewerProvider().getProject() != null);
            String problemsMarker = "tormozit.checkProblems"; //$NON-NLS-1$
            MenuItem problemsItem = null;
            for (MenuItem candidate : menu.getItems())
                if (Boolean.TRUE.equals(candidate.getData(problemsMarker)))
                    problemsItem = candidate;
            if (problemsItem == null)
            {
                problemsItem = new MenuItem(menu, SWT.PUSH, 0);
                problemsItem.setData(problemsMarker, Boolean.TRUE);
                problemsItem.setData(ComfortSubmenuHelper.FIRST_ITEM_MARKER, Boolean.TRUE);
                problemsItem.setText("Найти проблемы"); //$NON-NLS-1$
                ComfortSubmenuHelper.setMenuItemTooltip(problemsItem,
                    "Открыть панель проблем конфигурации и установить отбор по коду этой проверки"); //$NON-NLS-1$
                problemsItem.addListener(SWT.Selection, event ->
                {
                    INamedElement settings = context.selection().get();
                    if (settings != null && settings.getId() != null)
                        ProblemViewHook.showForCheck(settings.getId(),
                            context.control().getChecksViewerProvider().getProject());
                });
            }
            problemsItem.setEnabled(selected != null && selected.getId() != null
                && (selected instanceof ICheckSettings || isInternalBslCheckUid(selected.getId())));
            if (entry.getKey().getData(RECOMPUTE_MENU_KEY) instanceof ChecksTablePane pane)
                pane.patchRecomputeMenu(menu);
            return;
        }
    }

    /** Описания встроенных проверок в правой панели страницы «Валидация». */
    private static void installBuiltinCheckDescriptions(ChecksViewerControl control, Control pageControl,
        TreeViewer treeViewer)
    {
        if (pageControl == null)
            return;
        Control checkViewer = findCheckViewer(pageControl);
        if (checkViewer == null)
            return;
        if (Boolean.TRUE.equals(checkViewer.getData("tormozit.builtinCheckDescriptions"))) //$NON-NLS-1$
            return;
        checkViewer.setData("tormozit.builtinCheckDescriptions", Boolean.TRUE); //$NON-NLS-1$
        Browser browser = checkViewer instanceof Composite composite ? CheckDescriptionRefresh.findBrowser(composite) : null;
        if (browser != null)
            browser.setData("tormozit.checkReplacementLink", //$NON-NLS-1$
                new BrowserFunction(browser, "comfortOpenReplacementCheck") //$NON-NLS-1$
                {
                    @Override
                    public Object function(Object[] arguments)
                    {
                        if (arguments.length == 1 && arguments[0] instanceof String checkId)
                            browser.getDisplay().asyncExec(() -> {
                                if (treeViewer.getControl().isDisposed())
                                    return;
                                ChecksViewerProvider provider = control.getChecksViewerProvider();
                                Set<CheckUid> uids = provider.getCheckRepository()
                                    .getCheckUidForCheckId(checkId, provider.getProject());
                                if (uids.size() == 1)
                                {
                                    Global.invokeVoid(resolveCheckFilter(control), "setShowAll"); //$NON-NLS-1$
                                    Object prepare = checkViewer.getData("tormozit.prepareReplacementNavigation"); //$NON-NLS-1$
                                    if (prepare instanceof Runnable action)
                                        action.run();
                                    else
                                    {
                                        SearchBox search = findSearchBox(pageControl);
                                        if (search != null)
                                            search.setText(""); //$NON-NLS-1$
                                    }
                                    Object nativeProvider = Global.invoke(provider, "getChecksTreeProvider"); //$NON-NLS-1$
                                    Global.invokeVoid(nativeProvider, "clearFilterCache"); //$NON-NLS-1$
                                    treeViewer.refresh();
                                    ChecksSelectionMemory.select(treeViewer, uids.iterator().next());
                                }
                            });
                        return null;
                    }
                });
        Runnable update = () -> {
            Object selected = control.getSelectedCheckObjects().getValue();
            if (!(selected instanceof IChecksTreeNode node)
                || !(node.getValue() instanceof ICheckSettings settings)
                || settings.getId() == null)
                return;
            String description = builtinCheckDescription(settings, control.getChecksViewerProvider());
            if (description == null)
                return;

            ICheckSettings described = (ICheckSettings)Proxy.newProxyInstance(
                ICheckSettings.class.getClassLoader(), new Class<?>[] { ICheckSettings.class },
                (proxy, method, args) -> {
                    if ("getDescription".equals(method.getName())) //$NON-NLS-1$
                        return description;
                    try
                    {
                        return method.invoke(settings, args);
                    }
                    catch (InvocationTargetException e)
                    {
                        throw e.getCause();
                    }
                });
            Global.invoke(checkViewer, "setCheck", control.getChecksViewerProvider().getProject(), //$NON-NLS-1$
                described);
        };
        Object[] previousSelection = { null };
        Runnable updateSelection = () -> {
            Object selected = control.getSelectedCheckObjects().getValue();
            Object key = selected instanceof IChecksTreeNode node
                && node.getValue() instanceof ICheckSettings settings ? settings.getId() : selected;
            boolean changed = !java.util.Objects.equals(previousSelection[0], key);
            previousSelection[0] = key;
            update.run();
            // Штатный setCheck и наше дополнение описания уже заменили HTML.
            // Старый диапазон DOM может охватить весь новый текст и запустить его перетаскивание.
            if (changed)
                CheckDescriptionRefresh.clearSelection(browser);
        };
        control.getSelectedCheckObjects().addChangeListener(event -> updateSelection.run());
        updateSelection.run();
    }

    private static String builtinCheckDescription(ICheckSettings settings, ChecksViewerProvider provider)
    {
        String checkId = settings.getId().getCheckId();
        String original = settings.getDescription();
        String featureAccessDescription = builtinFeatureAccessDescription(checkId);
        // LegacyCheckAdapter подставляет название проверки, если описание отсутствует.
        String description = featureAccessDescription != null
            && (original == null || original.isBlank() || original.equals(settings.getTitle()))
                ? featureAccessDescription : original;
        List<String> replacements = ComfortCheckIds.BUILTIN_REPLACEMENTS.get(checkId);
        if (replacements != null)
        {
            List<String> links = new ArrayList<>();
            for (String replacement : replacements)
            {
                Set<CheckUid> uids = provider.getCheckRepository()
                    .getCheckUidForCheckId(replacement, provider.getProject());
                for (CheckUid uid : uids)
                {
                    ICheckSettings target = provider.getCheckRepository().getSettings(uid, provider.getProject());
                    if (target != null)
                        links.add("<a href=\"#\" onclick=\"comfortOpenReplacementCheck('" + replacement //$NON-NLS-1$
                            + "');return false;\">" + escapeCheckTitle(target.getTitle()) + "</a>"); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
            String note = links.isEmpty() ? "" : "<p>Динамически замещается " //$NON-NLS-1$ //$NON-NLS-2$
                + (links.size() == 1 ? "проверкой" : "проверками") + " Комфорта: " //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "</p><ul><li>" + String.join("</li><li>", links) + "</li></ul>"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return (description == null ? "" : description) + note; //$NON-NLS-1$
        }
        if (ComfortCheckIds.BUILTIN_DYNAMIC_UNKNOWN_LEFT_PART.equals(checkId))
        {
            return description
                + "<p>Свойства, состав которых формируется во время выполнения, проверяет «Неизвестное динамическое свойство»." //$NON-NLS-1$
                + " Реквизиты, элементы и команды формы проверяются отдельно.</p>"; //$NON-NLS-1$
        }
        if (featureAccessDescription != null)
            return description;

        boolean critical = "reference-value-resolving".equals(checkId); //$NON-NLS-1$
        if (!critical && !"reference-value-resolving-non-critical".equals(checkId)) //$NON-NLS-1$
            return null;
        var bundle = org.eclipse.core.runtime.Platform.getBundle("com.e1c.g5.v8.dt.md.check"); //$NON-NLS-1$
        if (bundle == null)
            return null;
        // Область и условия подтверждены по байткоду проверок версий 1.0.700 и 1.0.701.
        // На непроверенных версиях сохраняем штатное описание.
        var version = bundle.getVersion();
        if (version.getMajor() != 1 || version.getMinor() != 0
            || (version.getMicro() != 700 && version.getMicro() != 701))
            return null;
        return original
            + "<p>Проверяются только ссылочные значения свойства «Значение заполнения» стандартных реквизитов.</p>"; //$NON-NLS-1$
    }

    private static String builtinFeatureAccessDescription(String checkId)
    {
        return switch (checkId)
        {
            case "bsl-legacy-check-static-feature-access" -> //$NON-NLS-1$
                "<p>Проверяет обращение к имени без точки. Проверяет допустимость вызова и его параметры," //$NON-NLS-1$
                    + " использование имени как переменной или обработчика события, чтение и запись свойства," //$NON-NLS-1$
                    + " а также устаревание и доступность в режиме совместимости.</p>"; //$NON-NLS-1$
            case "bsl-legacy-check-dynamic-feature-access" -> //$NON-NLS-1$
                "<p>Проверяет найденный член в конце цепочки обращений после точки." //$NON-NLS-1$
                    + " Проверяет параметры вызова, использование возвращаемого значения, возможность записи в свойство," //$NON-NLS-1$
                    + " устаревание и доступность в режиме совместимости." //$NON-NLS-1$
                    + " Сообщает, если свойство или метод найден только в части окружений.</p>"; //$NON-NLS-1$
            case "bsl-legacy-check-static-feature-access-for-unknown-left-part" -> //$NON-NLS-1$
                "<p>Ищет неразрешённое свойство или метод в цепочке, начинающейся с имени без точки," //$NON-NLS-1$
                    + " например с переменной объекта метаданных или имени менеджера." //$NON-NLS-1$
                    + " Проверка помечает звено цепочки, на котором не удалось разрешить обращение.</p>"; //$NON-NLS-1$
            case ComfortCheckIds.BUILTIN_DYNAMIC_UNKNOWN_LEFT_PART ->
                "<p>Начинает с последнего обращения после точки и ищет неразрешённое свойство или метод." //$NON-NLS-1$
                    + " Может пометить предыдущее звено цепочки, даже если последнее разрешилось.</p>"; //$NON-NLS-1$
            default -> null;
        };
    }

    private static String escapeCheckTitle(String title)
    {
        return title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
            .replace("\"", "&quot;"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Описание проверки (HTML) рисуется через {@code Browser.execute("document.body.innerHTML = …")}.
     * Пока начальный документ браузера не загружен, {@code execute} молча ничего не делает, поэтому
     * проверка, выбранная при открытии страницы (цель команды, {@link ChecksSelectionMemory}, штатный
     * {@code applyData}), остаётся без описания. Повторяем отрисовку по загрузке документа и разово
     * в очереди UI — документ мог загрузиться до установки слушателя.
     *
     * <p>Не звать {@code create()} на диалоге из {@link PreferencesUtil#createPropertyDialogOn}: он уже
     * создан, повторный {@code create()} теряет страницу вместе с отбором по проекту.
     */
    private static final class CheckDescriptionRefresh
    {
        private static final String INSTALLED_KEY = "tormozit.checkDescriptionRefresh"; //$NON-NLS-1$

        static void install(IPreferencePage page)
        {
            Control pageControl = page.getControl();
            Control checkViewer = pageControl != null ? findCheckViewer(pageControl) : null;
            Browser browser = checkViewer instanceof Composite composite ? findBrowser(composite) : null;
            if (browser == null)
            {
                Debug.log("CheckDescriptionRefresh: no browser on checks page"); //$NON-NLS-1$
                return;
            }
            if (Boolean.TRUE.equals(browser.getData(INSTALLED_KEY)))
                return;
            browser.setData(INSTALLED_KEY, Boolean.TRUE);
            browser.setData("tormozit.checkDescriptionPreferencesLink", //$NON-NLS-1$
                new BrowserFunction(browser, "comfortOpenBslPreferences") //$NON-NLS-1$
                {
                    @Override
                    public Object function(Object[] arguments)
                    {
                        browser.getDisplay().asyncExec(() ->
                        {
                            if (browser.isDisposed())
                                return;
                            PreferenceDialog preferences = PreferencesUtil.createPreferenceDialogOn(
                                browser.getShell(), "com._1c.g5.v8.dt.bsl.Bsl", null, null); //$NON-NLS-1$
                            if (preferences != null)
                                preferences.open();
                        });
                        return null;
                    }
                });
            browser.setData("tormozit.checkDescriptionProjectPreferencesLink", //$NON-NLS-1$
                new BrowserFunction(browser, "comfortOpenProjectPreferences") //$NON-NLS-1$
                {
                    @Override
                    public Object function(Object[] arguments)
                    {
                        browser.getDisplay().asyncExec(() ->
                        {
                            if (browser.isDisposed())
                                return;
                            IProject project = page instanceof IWorkbenchPropertyPage propertyPage
                                && propertyPage.getElement() != null
                                    ? propertyPage.getElement().getAdapter(IProject.class) : null;
                            if (project == null)
                                project = Global.getActiveProject((IWorkbenchPage)null, true);
                            if (project == null)
                                return;
                            PreferenceDialog preferences = PreferencesUtil.createPropertyDialogOn(
                                browser.getShell(), project, "tormozit.ComfortPropertyPage", null, null); //$NON-NLS-1$
                            if (preferences != null)
                                preferences.open();
                        });
                        return null;
                    }
                });
            Runnable refresh = () -> {
                if (!browser.isDisposed())
                    Global.invokeVoid(checkViewer, "updateHtmlContent"); //$NON-NLS-1$
            };
            browser.addProgressListener(ProgressListener.completedAdapter(e -> refresh.run()));
            browser.getDisplay().asyncExec(refresh);
        }

        private static void clearSelection(Browser browser)
        {
            if (browser == null || browser.isDisposed())
                return;
            browser.execute("""
                (function () {
                    if (window.getSelection) {
                        window.getSelection().removeAllRanges();
                    } else if (document.selection) {
                        document.selection.empty();
                    }
                })();
                """); //$NON-NLS-1$
        }

        private static Browser findBrowser(Composite parent)
        {
            for (Control child : parent.getChildren())
            {
                if (child instanceof Browser browser)
                    return browser;
                if (child instanceof Composite composite)
                {
                    Browser found = findBrowser(composite);
                    if (found != null)
                        return found;
                }
            }
            return null;
        }
    }

    private static Control findCheckViewer(Control root)
    {
        if ("com._1c.g5.v8.dt.internal.ui.validation.checkview.CheckViewer" //$NON-NLS-1$
            .equals(root.getClass().getName()))
            return root;
        if (root instanceof Composite composite)
            for (Control child : composite.getChildren())
            {
                Control found = findCheckViewer(child);
                if (found != null)
                    return found;
            }
        return null;
    }

    /**
     * Заголовок страницы «Валидация» → «Проверки» (issue 401). Имя узла в дереве
     * окна «Параметры» меняет {@link PreferenceSearchFilterAugmenter}; здесь —
     * надпись над самой страницей. {@code PreferenceDialog.updateTitle()} —
     * protected, поэтому через {@link Global#invoke}.
     */
    private static void applyPageTitle(IPreferencePage page, PreferenceDialog dialog)
    {
        if (PAGE_TITLE.equals(page.getTitle()))
            return;
        page.setTitle(PAGE_TITLE);
        if (dialog != null)
            Global.invoke(dialog, "updateTitle"); //$NON-NLS-1$
    }

    /**
     * Панель параметров текущей проверки: критичность — на отдельную строку
     * (issue 401).
     *
     * <p>Штатно {@code ChecksViewerPreferencesControl.createCheckSettingsArea}
     * кладёт в одну строку из пяти колонок «иконка типа | иконка критичности |
     * код | выпадающий список критичности | сброс». Список критичности задаёт
     * большую минимальную ширину, из-за чего правую часть {@code SashForm} не
     * сузить. Переносим список на вторую строку — панель становится уже,
     * состав и поведение контролов не меняются (правится только раскладка).
     *
     * <p>Контролы ищем по типам, а не по индексам: строка содержит ровно один
     * {@code Combo} и ровно один {@code Button}. Если вёрстка EDT изменится
     * (другое число колонок или контролов) — тихо ничего не делаем.
     */
    private static void compactSettingsRow(ChecksViewerControl control)
    {
        Object idTxtObj = Global.getField(control, "idTxt"); //$NON-NLS-1$
        if (!(idTxtObj instanceof StyledText idTxt) || idTxt.isDisposed())
        {
            return;
        }

        Composite row = idTxt.getParent();
        if (row == null || row.isDisposed() || Boolean.TRUE.equals(row.getData(COMPACT_ROW_KEY)))
            return;
        if (!(row.getLayout() instanceof GridLayout layout) || layout.numColumns != 5)
        {
            return;
        }

        Combo severityCombo = null;
        Control resetButton = null;
        Label typeLabel = null;
        Label severityLabel = null;
        int comboCount = 0;
        int buttonCount = 0;
        for (Control child : row.getChildren())
        {
            if (child instanceof Combo combo)
            {
                severityCombo = combo;
                comboCount++;
            }
            else if (child instanceof Button button)
            {
                resetButton = button;
                buttonCount++;
            }
            else if (child instanceof Label label)
            {
                // Первый Label строки — иконка типа, второй — критичности.
                if (typeLabel == null)
                    typeLabel = label;
                else if (severityLabel == null)
                    severityLabel = label;
            }
        }
        if (severityCombo == null || resetButton == null || severityLabel == null || comboCount != 1
            || buttonCount != 1)
        {
            return;
        }

        // Строка 1: значок типа | код | сброс. Строка 2: значок критичности |
        // значок этой же критичности в редакторе модуля | список критичности.
        layout.numColumns = 4;
        idTxt.moveBelow(typeLabel);
        resetButton.moveBelow(idTxt);
        severityLabel.moveBelow(resetButton);
        Label moduleSeverityLabel = new Label(row, SWT.NONE);
        moduleSeverityLabel.moveBelow(severityLabel);
        severityCombo.moveBelow(moduleSeverityLabel);

        if (idTxt.getLayoutData() instanceof GridData idData)
            idData.horizontalSpan = 2;
        moduleSeverityLabel.setLayoutData(new GridData(SWT.CENTER, SWT.CENTER, false, false));
        GridData comboData = new GridData(SWT.FILL, SWT.CENTER, true, false);
        comboData.horizontalSpan = 2;
        comboData.widthHint = NARROW_FIELD_WIDTH;
        severityCombo.setLayoutData(comboData);

        // Поле кода без подсказки ширины требует место под весь идентификатор
        // («xdto-package-extension-package-namespace-features-state» и подобные) —
        // это и держало правую панель широкой. Растягиваться оно по-прежнему
        // растягивается, но больше не диктует минимальную ширину.
        applyNarrowWidth(idTxt);

        installModuleSeverityIcon(moduleSeverityLabel, severityCombo);

        row.setData(COMPACT_ROW_KEY, Boolean.TRUE);
        row.layout(true, true);
        // Приватный метод самого ChecksViewerPreferencesControl — пересчитывает
        // размеры внешнего ScrolledForm после смены раскладки.
        Global.invoke(control, "reflowParent", idTxt); //$NON-NLS-1$
        installTypeLabelPatch(control, typeLabel, row.getParent());
    }

    /**
     * Параметры проверки (они пересоздаются при каждой смене выбранной строки):
     * поля ввода не должны требовать место под всё своё содержимое, а подпись
     * «Шаблон исключаемых имён объектов» укорачиваем — слово «имён» в ней лишнее,
     * а ширину панели она задаёт целиком (issue 401).
     */
    private static void compactOptions(Composite optionsGroup)
    {
        if (optionsGroup == null || optionsGroup.isDisposed())
            return;
        for (Control child : optionsGroup.getChildren())
        {
            if (child instanceof Label label)
            {
                String text = label.getText();
                if (text != null && text.contains(EXCLUDED_NAMES_FRAGMENT))
                    label.setText(text.replace(EXCLUDED_NAMES_FRAGMENT, EXCLUDED_NAMES_SHORT));
            }
            else if (child instanceof Text || child instanceof StyledText || child instanceof Combo)
            {
                applyNarrowWidth(child);
            }
            if (child instanceof Composite composite)
                compactOptions(composite);
        }
        optionsGroup.layout(true, true);
    }

    /**
     * Значок «как эта критичность выглядит в редакторе модуля» рядом со списком
     * критичности (issue 423).
     *
     * <p>В модуле проблема показывается не значком критичности, а значком
     * серьёзности: «Значительная» и выше — ошибкой, «Незначительная» —
     * предупреждением, «Тривиальная» — информацией (см.
     * {@link #moduleSeverityImage}). По списку критичности этого не видно, и
     * связь между настройкой и тем, что потом появится в модуле, приходится
     * держать в голове.
     *
     * <p>Значок следует и за выбором другой проверки, и за сменой значения в
     * самом списке: критичность читаем из списка, а не из настроек проверки, —
     * тогда не важно, успел ли штатный обработчик записать новое значение.
     */
    private static void installModuleSeverityIcon(Label moduleSeverityLabel, Combo severityCombo)
    {
        Listener update = event -> applyModuleSeverity(moduleSeverityLabel, severityCombo);
        severityCombo.addListener(SWT.Selection, update);
        severityCombo.addListener(SWT.Modify, update);
        wireModuleAnnotationSettings(moduleSeverityLabel);
        applyModuleSeverity(moduleSeverityLabel, severityCombo);
    }

    private static void applyModuleSeverity(Label moduleSeverityLabel, Combo severityCombo)
    {
        if (moduleSeverityLabel.isDisposed() || severityCombo.isDisposed())
            return;
        setModuleSeverityIcon(moduleSeverityLabel, severityByTitle(severityCombo.getText()));
    }

    /**
     * Значок аннотации: картинка, подсказка и критичность, по которой открываются
     * настройки аннотации ({@link #wireModuleAnnotationSettings}).
     */
    static void setModuleSeverityIcon(Label icon, IssueSeverity severity)
    {
        icon.setData(MODULE_SEVERITY_KEY, severity);
        icon.setImage(severity != null ? moduleSeverityImage(severity) : null);
        icon.setToolTipText(severity == null ? null : TooltipText.wrap(icon, moduleSeverityTooltip(severity)));
    }

    /**
     * Щелчок по значку открывает настройку этой аннотации — так же, как команда
     * «Параметры...» контекстного меню линейки обзора в редакторе модуля.
     */
    static void wireModuleAnnotationSettings(Label icon)
    {
        icon.setCursor(icon.getDisplay().getSystemCursor(SWT.CURSOR_HAND));
        icon.addListener(SWT.MouseUp, event ->
        {
            if (event.button != 1 || icon.isDisposed())
                return;
            if (icon.getData(MODULE_SEVERITY_KEY) instanceof IssueSeverity severity)
                openModuleAnnotationSettings(icon.getShell(), severity);
            else if (icon.getData(MODULE_SEVERITY_KEY) instanceof ModuleAnnotation annotation)
            {
                openModuleAnnotationSettings(icon.getShell(), annotation);
            }
        });
    }

    /**
     * Открывает страницу «Аннотации» на строке этой аннотации.
     *
     * <p>Так же, как {@code AbstractDecoratedTextEditor.overviewRulerContextMenu‑
     * AboutToShow}: страница получает параметром метку аннотации
     * ({@code AnnotationPreference.getPreferenceLabel()}), и штатный
     * {@code applyData} выбирает по ней строку списка.
     *
     * <p>Тип аннотации — штатный: маркеры проблем BSL наследуют
     * {@code org.eclipse.core.resources.problemmarker}, а тому в
     * {@code org.eclipse.ui.editors} сопоставлены
     * {@code org.eclipse.ui.workbench.texteditor.error/warning/info}.
     */
    private static void openModuleAnnotationSettings(Shell shell, IssueSeverity severity)
    {
        openModuleAnnotationSettings(shell, moduleAnnotation(severity));
    }

    private static void openModuleAnnotationSettings(Shell shell, ModuleAnnotation annotation)
    {
        String annotationType = switch (annotation)
        {
            case ERROR -> "org.eclipse.ui.workbench.texteditor.error"; //$NON-NLS-1$
            case WARNING -> "org.eclipse.ui.workbench.texteditor.warning"; //$NON-NLS-1$
            case INFO -> "org.eclipse.ui.workbench.texteditor.info"; //$NON-NLS-1$
        };
        AnnotationPreference preference =
            EditorsUI.getAnnotationPreferenceLookup().getAnnotationPreference(annotationType);
        if (preference == null)
        {
            Debug.log("openModuleAnnotationSettings: no preference for " + annotationType); //$NON-NLS-1$
            return;
        }
        PreferencesUtil
            .createPreferenceDialogOn(shell, ANNOTATIONS_PAGE_ID, new String[] { ANNOTATIONS_PAGE_ID },
                preference.getPreferenceLabel())
            .open();
    }

    private static IssueSeverity severityByTitle(String title)
    {
        if (title == null || title.isBlank())
            return null;
        for (IssueSeverity severity : IssueSeverity.values())
        {
            if (title.equals(localizedSeverity(severity)))
                return severity;
        }
        return null;
    }

    /** Вид проблемы в редакторе модуля — то, во что превращается критичность проверки. */
    enum ModuleAnnotation
    {
        ERROR, WARNING, INFO
    }

    /**
     * Соответствие критичности проверки и вида аннотации в редакторе модуля.
     *
     * <p>Спрашиваем сам EDT — {@code CheckExecutor.toDiagnosticSeverity}, тот же
     * метод, по которому проблема и попадает в модуль. Если в EDT соответствие
     * изменят, здесь оно изменится вместе с ним. Метод приватный, поэтому
     * вызывается рефлексией на службе {@code ICheckExecutor}; результат
     * кэшируется — за сеанс он не меняется.
     *
     * <p>{@link #fallbackAnnotation} — на случай, когда службу получить не
     * удалось: значок должен остаться осмысленным, а не пропасть.
     */
    static ModuleAnnotation moduleAnnotation(IssueSeverity severity)
    {
        ModuleAnnotation cached = MODULE_ANNOTATIONS.get(severity);
        if (cached != null)
            return cached;
        Object executor = checkExecutor();
        Object diagnostic = executor != null ? Global.invoke(executor, "toDiagnosticSeverity", severity) : null; //$NON-NLS-1$
        ModuleAnnotation annotation;
        if (diagnostic instanceof Integer value)
        {
            annotation = value.intValue() >= Diagnostic.ERROR ? ModuleAnnotation.ERROR
                : value.intValue() >= Diagnostic.WARNING ? ModuleAnnotation.WARNING : ModuleAnnotation.INFO;
        }
        else
        {
            annotation = fallbackAnnotation(severity);
            Debug.log("moduleAnnotation: fallback for " + severity); //$NON-NLS-1$
        }
        MODULE_ANNOTATIONS.put(severity, annotation);
        return annotation;
    }

    /** Соответствие на момент EDT 2025.2 — если штатный метод недоступен. */
    private static ModuleAnnotation fallbackAnnotation(IssueSeverity severity)
    {
        return switch (severity)
        {
            case BLOCKER, CRITICAL, MAJOR -> ModuleAnnotation.ERROR;
            case MINOR -> ModuleAnnotation.WARNING;
            case TRIVIAL -> ModuleAnnotation.INFO;
        };
    }

    private static Object checkExecutor()
    {
        if (checkExecutorResolved)
            return checkExecutorService;
        checkExecutorResolved = true;
        try
        {
            // Пакет службы наружу не экспортирован, поэтому класс грузим
            // загрузчиком её же бандла — через доступный из него ICheckRepository.
            Class<?> serviceType = ICheckRepository.class.getClassLoader().loadClass(CHECK_EXECUTOR_CLASS);
            checkExecutorService = Global.getOsgiService(serviceType);
        }
        catch (Exception e)
        {
            Debug.log("checkExecutor: " + e); //$NON-NLS-1$
        }
        return checkExecutorService;
    }

    /** Значок проблемы в редакторе модуля — см. {@link #moduleAnnotation}. */
    static Image moduleSeverityImage(IssueSeverity severity)
    {
        String path = switch (moduleAnnotation(severity))
        {
            case ERROR -> "/icons/markers16/error.png"; //$NON-NLS-1$
            case WARNING -> "/icons/markers16/warning.gif"; //$NON-NLS-1$
            case INFO -> "/icons/markers16/info.gif"; //$NON-NLS-1$
        };
        return V8UiSharedImages.getImage(path);
    }

    /**
     * @return критичность проверки, соответствующая критичности маркера, или
     * {@code null} для {@code ERRORS}/{@code NONE} — у них нет своей проверки, а
     * значит и вида в редакторе модуля
     */
    static IssueSeverity issueSeverityOf(MarkerSeverity marker)
    {
        if (marker == null)
            return null;
        for (IssueSeverity severity : IssueSeverity.values())
        {
            if (toMarkerSeverity(severity) == marker)
                return severity;
        }
        return null;
    }

    /** Подсказка значка: чем эта критичность обернётся в редакторе модуля. */
    static String moduleSeverityTooltip(IssueSeverity severity)
    {
        return moduleAnnotationTooltip(moduleAnnotation(severity));
    }

    private static String moduleAnnotationTooltip(ModuleAnnotation type)
    {
        String annotation = switch (type)
        {
            case ERROR -> "Ошибка"; //$NON-NLS-1$
            case WARNING -> "Предупреждение"; //$NON-NLS-1$
            case INFO -> "Информация"; //$NON-NLS-1$
        };
        return "Аннотация в редакторе модуля: " + annotation //$NON-NLS-1$
            + ".\nЩелчок открывает её настройку в окне «Параметры»."; //$NON-NLS-1$
    }

    /** Минимальная ширина поля: растягиваться не мешает, но и не требует места под весь текст. */
    private static void applyNarrowWidth(Control control)
    {
        if (control == null || control.isDisposed() || !(control.getLayoutData() instanceof GridData data))
            return;
        data.widthHint = NARROW_FIELD_WIDTH;
        data.minimumWidth = NARROW_FIELD_WIDTH;
    }

    /**
     * Иконка и подсказка типа в панели параметров проверки: штатные имена
     * {@link IssueType#WARNING} и {@link IssueType#ERROR} подменяются
     * ({@link #localizedType}), у предупреждения ещё и нейтральная иконка.
     *
     * <p>Штатный обработчик выбора проверки перезаписывает и то, и другое,
     * поэтому подписываемся на тот же источник ({@code getSelectedCheckObjects()})
     * и правим уже после него — наш слушатель добавлен позже штатного.
     */
    private static void installTypeLabelPatch(ChecksViewerControl control, Label typeLabel, Composite optionsGroup)
    {
        Object selectedCheck = Global.invoke(control, "getSelectedCheckObjects"); //$NON-NLS-1$
        if (!(selectedCheck instanceof IObservableValue<?> observable))
        {
            return;
        }
        observable.addChangeListener(event ->
        {
            applyTypeLabel(typeLabel, observable.getValue());
            // Параметры пересозданы под новую проверку — сужаем их заново.
            compactOptions(optionsGroup);
        });
        applyTypeLabel(typeLabel, observable.getValue());
        compactOptions(optionsGroup);
    }

    private static void applyTypeLabel(Label typeLabel, Object selected)
    {
        if (typeLabel == null || typeLabel.isDisposed() || !(selected instanceof IChecksTreeNode node))
            return;
        IssueType single = null;
        for (ICheckSettings settings : node.getVisibleChecks())
        {
            IssueType type = settings.getType();
            if (single != null && single != type)
                return;
            single = type;
        }
        if (single == null)
            return;
        Image icon = typeImage(typeLabel.getDisplay(), single);
        if (icon != null)
            typeLabel.setImage(icon);
        typeLabel.setToolTipText(TooltipText.wrap(typeLabel, "Тип: " + localizedType(single))); //$NON-NLS-1$
    }

    /**
     * Возврат дерева в начальное (полностью свёрнутое) состояние — кнопка
     * «Свернуть все» и «Восстановить значения по умолчанию» — должен заново
     * применять авторазворачивание {@link TreeExpander} (цепочки единственных
     * потомков и единственный корень), иначе пользователь остаётся с голым
     * списком категорий.
     *
     * <p>Ловим это по общему признаку, а не по конкретным кнопкам: обе команды
     * пересчитывают дерево, а после них не остаётся ни одного развёрнутого узла.
     * Фильтрация по тексту (там дерево разворачивается целиком) под условие не
     * попадает. Сам разворот — асинхронно: сигнал приходит изнутри пересчёта.
     */
    private static void installAutoExpandOnReset(TreeViewer treeViewer, ValidationSearchFilter filter)
    {
        filter.addTreeRefreshListener(() ->
        {
            Tree tree = treeViewer.getTree();
            if (tree == null || tree.isDisposed())
                return;
            tree.getDisplay().asyncExec(() ->
            {
                if (tree.isDisposed())
                    return;
                Object[] expanded = treeViewer.getExpandedElements();
                if (expanded != null && expanded.length > 0)
                    return;
                TreeExpander.notifyContentLoaded(treeViewer);
            });
        });
    }

    /**
     * Штатный {@code CheckFilter} страницы — состояние переключателей отбора
     * (критичность, тип, включённые/выключенные, изменённые/неизменённые).
     * Тип {@code CheckFilter} лежит в неэкспортированном пакете
     * {@code internal.ui.validation}, поэтому и сам геттер зовём рефлексией, и
     * дальше работаем с {@code Object} (см. {@link CheckFilterState}).
     */
    private static Object resolveCheckFilter(ChecksViewerControl control)
    {
        ChecksViewerProvider provider = control.getChecksViewerProvider();
        if (provider == null)
            return null;
        Object checkFilter = Global.invoke(provider, "getCheckFilter"); //$NON-NLS-1$
        return checkFilter;
    }

    /** {@code performSearch} у {@link SearchBox} может прийти не с UI-потока — как и в штатном коде, оборачиваем в {@code BusyIndicator.showWhile}. */
    /** Табличный режим обновляется сам — по пересчёту дерева ({@link ValidationSearchFilter#setTreeRefreshListener}). */
    private static void applySearch(TreeViewer treeViewer, ValidationSearchFilter filter,
        CellLabelHighlightWrapper highlight, String text)
    {
        Display display = treeViewer.getControl().getDisplay();
        if (display == null || display.isDisposed())
            return;
        BusyIndicator.showWhile(display, () ->
        {
            if (treeViewer.getControl().isDisposed())
                return;
            boolean wasFiltering = filter.isFiltering();
            // При очистке фильтра refresh + restoreInitialExpanded теряют/прячут
            // текущую строку — сохраняем выделение до refresh (как InfobasesViewHook /
            // SmartOutlineHook) и восстанавливаем с reveal после свёртки.
            IStructuredSelection savedSelection = null;
            if (wasFiltering && treeViewer.getSelection() instanceof IStructuredSelection ss
                && !ss.isEmpty())
                savedSelection = ss;
            filter.setPattern(text);
            if (highlight != null)
                highlight.setHighlightPattern(text);
            treeViewer.getControl().setRedraw(false);
            try
            {
                treeViewer.refresh();
                if (filter.isFiltering())
                    treeViewer.expandAll();
                else if (wasFiltering)
                {
                    filter.restoreInitialExpanded(treeViewer);
                    if (savedSelection != null)
                    {
                        // После свёртки виджеты потомков уничтожены — без
                        // раскрытия предков setSelection не найдёт строку.
                        expandAncestors(treeViewer, savedSelection.getFirstElement());
                        treeViewer.setSelection(savedSelection, true);
                    }
                }
            }
            finally
            {
                treeViewer.getControl().setRedraw(true);
            }
        });
    }

    /** Коды внутренних диагностик, для которых на странице «Проверки» есть строка просмотра. */
    static boolean isInternalBslCheckCode(String code)
    {
        return code != null && InternalBslChecks.CODES.contains(code);
    }

    /** Общий каталог для страницы «Проверки» и отбора панели «Проблемы». */
    static INamedElement getInternalBslCheck(String code)
    {
        return code != null ? InternalBslChecks.ENTRIES.get(code) : null;
    }

    static boolean isInternalBslCheckUid(CheckUid uid)
    {
        return uid != null && InternalBslChecks.CONTRIBUTOR.equals(uid.getContributorId())
            && isInternalBslCheckCode(uid.getCheckId());
    }

    /** Информационные узлы: не ICheckSettings, поэтому EDT не сохраняет их в профили проверок. */
    private static final class InternalBslChecks implements ITreeContentProvider
    {
        private static final String CONTRIBUTOR = "tormozit.internal-bsl-information"; //$NON-NLS-1$
        private static final String TITLE = "Внутренние проверки BSL"; //$NON-NLS-1$
        private static final CheckUid ROOT = new CheckUid("internal-bsl", CONTRIBUTOR); //$NON-NLS-1$
        private final ITreeContentProvider delegate;
        private final IChecksTreeNode root;
        private final Map<Object, Object[]> children = new IdentityHashMap<>();
        private final Map<Object, Object> parents = new IdentityHashMap<>();

        private InternalBslChecks(ITreeContentProvider delegate, Object nativeProvider) throws ReflectiveOperationException
        {
            this.delegate = delegate;
            Class<?> nodeClass = Class.forName(nativeProvider.getClass().getName() + "$ChecksTreeNode", //$NON-NLS-1$
                true, nativeProvider.getClass().getClassLoader());
            var constructor = nodeClass.getConstructor(nativeProvider.getClass());
            root = (IChecksTreeNode)constructor.newInstance(nativeProvider);
            Global.setField(root, "value", new Entry(null, TITLE, "?")); //$NON-NLS-1$
            Global.setField(root, "children", new ArrayList<>()); //$NON-NLS-1$
            List<Object> leaves = new ArrayList<>();
            for (String line : CATALOG.strip().split("\n")) //$NON-NLS-1$
            {
                String[] fields = line.strip().split("\\|", 3); //$NON-NLS-1$
                Entry entry = new Entry(fields[0], fields[1], fields[2]);
                IChecksTreeNode leaf = (IChecksTreeNode)constructor.newInstance(nativeProvider);
                Global.setField(leaf, "value", entry); //$NON-NLS-1$
                Global.setField(leaf, "parent", root); //$NON-NLS-1$
                Global.setField(leaf, "children", new ArrayList<>()); //$NON-NLS-1$
                leaves.add(leaf);
                children.put(leaf, new Object[0]);
                parents.put(leaf, root);
            }
            Collator collator = Collator.getInstance(Locale.forLanguageTag("ru")); //$NON-NLS-1$
            leaves.sort((left, right) -> collator.compare(
                ((IChecksTreeNode)left).getValue().getTitle(), ((IChecksTreeNode)right).getValue().getTitle()));
            // Родное getChecks() видит только ICheckSettings: здесь коллекция пуста.
            Global.setField(root, "children", leaves); //$NON-NLS-1$
            children.put(root, leaves.toArray());
        }

        static void install(ChecksViewerControl control, TreeViewer viewer) throws ReflectiveOperationException
        {
            if (viewer.getContentProvider() instanceof InternalBslChecks
                || !(viewer.getContentProvider() instanceof ITreeContentProvider provider))
                return;
            Object nativeProvider = Global.invoke(control.getChecksViewerProvider(), "getChecksTreeProvider"); //$NON-NLS-1$
            InternalBslChecks content = new InternalBslChecks(provider, nativeProvider);
            viewer.setContentProvider(content);
            Object columnObj = Global.invoke(viewer, "getViewerColumn", Integer.valueOf(0)); //$NON-NLS-1$
            if (columnObj instanceof TreeViewerColumn column
                && Global.invoke(column, "getLabelProvider") instanceof CellLabelProvider labels) //$NON-NLS-1$
                column.setLabelProvider(new InternalLabels(labels, viewer));
            if (viewer instanceof CheckboxTreeViewer checks && nativeProvider instanceof ICheckStateProvider state)
                checks.setCheckStateProvider(new ICheckStateProvider()
                {
                    @Override public boolean isChecked(Object element)
                    {
                        return !content.children.containsKey(element) && state.isChecked(element);
                    }
                    @Override public boolean isGrayed(Object element)
                    {
                        return content.children.containsKey(element) || state.isGrayed(element);
                    }
                });
            // Фильтр Display отрабатывает раньше штатного переключения пометки,
            // в том числе по пробелу и двойному клику. Информационные строки
            // не должны даже помечать страницу изменённой.
            Tree tree = viewer.getTree();
            Display display = tree.getDisplay();
            Listener readOnly = event -> {
                if (event.widget != tree)
                    return;
                if (event.type == SWT.Selection && event.detail == SWT.CHECK
                    && event.item instanceof TreeItem item && content.children.containsKey(item.getData()))
                {
                    item.setChecked(false);
                    event.type = SWT.NONE;
                    viewer.setSelection(new StructuredSelection(item.getData()), true);
                }
                else if ((event.type == SWT.KeyDown && event.keyCode == ' '
                    || event.type == SWT.MouseDoubleClick) && !viewer.getStructuredSelection().isEmpty()
                    && viewer.getStructuredSelection().toList().stream().allMatch(content.children::containsKey))
                {
                    event.doit = false;
                    event.type = SWT.NONE;
                }
            };
            int[] eventTypes = { SWT.Selection, SWT.KeyDown, SWT.MouseDoubleClick };
            for (int eventType : eventTypes)
                display.addFilter(eventType, readOnly);
            tree.addDisposeListener(event -> {
                for (int eventType : eventTypes)
                    display.removeFilter(eventType, readOnly);
            });
            viewer.refresh();
        }

        @Override
        public Object[] getElements(Object input)
        {
            Object[] original = delegate.getElements(input);
            Object[] result = Arrays.copyOf(original, original.length + 1);
            result[original.length] = root;
            return result;
        }

        @Override
        public Object[] getChildren(Object element)
        {
            Object[] own = children.get(element);
            return own != null ? own : delegate.getChildren(element);
        }

        @Override
        public Object getParent(Object element)
        {
            return element == root ? null : parents.containsKey(element) ? parents.get(element) : delegate.getParent(element);
        }

        @Override
        public boolean hasChildren(Object element)
        {
            Object[] own = children.get(element);
            return own != null ? own.length > 0 : delegate.hasChildren(element);
        }

        @Override public void inputChanged(Viewer viewer, Object oldInput, Object newInput)
        {
            delegate.inputChanged(viewer, oldInput, newInput);
        }

        @Override public void dispose()
        {
            delegate.dispose();
        }

        /** Отдельные поля просмотра: штатный updateMainDetails скрывает все поля для INamedElement. */
        static void installDetails(ChecksViewerControl control)
        {
            if (!(Global.getField(control, "idTxt") instanceof StyledText nativeCode)
                || nativeCode.isDisposed() || nativeCode.getData("tormozit.internalDetails") != null)
                return;
            Composite nativeRow = nativeCode.getParent();
            Composite details = new Composite(nativeRow.getParent(), SWT.NONE);
            details.moveAbove(nativeRow);
            GridLayout layout = new GridLayout(4, false);
            layout.marginWidth = 0;
            layout.marginHeight = 0;
            details.setLayout(layout);
            details.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
            nativeCode.setData("tormozit.internalDetails", details);
            Composite problemTypes = new Composite(details, SWT.NONE);
            GridLayout typeLayout = new GridLayout(1, false);
            typeLayout.marginWidth = 0;
            typeLayout.marginHeight = 0;
            problemTypes.setLayout(typeLayout);
            problemTypes.setLayoutData(new GridData(SWT.CENTER, SWT.CENTER, false, false));
            StyledText code = new StyledText(details, SWT.BORDER | SWT.READ_ONLY | SWT.SINGLE);
            code.setFont(nativeCode.getFont());
            GridData codeData = new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1);
            codeData.widthHint = NARROW_FIELD_WIDTH;
            codeData.minimumWidth = NARROW_FIELD_WIDTH;
            code.setLayoutData(codeData);
            CopyCommandSupport.wireCopyOverride(code);
            // Место штатной кнопки сброса; у внутренних проверок нет изменяемых настроек.
            new Label(details, SWT.NONE).setLayoutData(new GridData(16, SWT.DEFAULT));
            new Label(details, SWT.NONE).setLayoutData(new GridData(16, SWT.DEFAULT));
            Composite annotations = new Composite(details, SWT.NONE);
            GridLayout annotationLayout = new GridLayout(2, false);
            annotationLayout.marginWidth = 0;
            annotationLayout.marginHeight = 0;
            annotations.setLayout(annotationLayout);
            annotations.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 3, 1));
            Runnable update = () -> {
                if (details.isDisposed())
                    return;
                Object selected = control.getSelectedCheckObjects().getValue();
                Entry entry = selected instanceof IChecksTreeNode node && node.getValue() instanceof Entry value
                    && value.code != null ? value : null;
                visible(details, entry != null);
                visible(nativeRow, entry == null);
                if (entry != null)
                {
                    code.setText(entry.code);
                    for (Control child : problemTypes.getChildren())
                        child.dispose();
                    for (Control child : annotations.getChildren())
                        child.dispose();
                    String kinds = entry.kinds;
                    if (kinds.equals("?"))
                    {
                        Label unknownType = new Label(problemTypes, SWT.NONE);
                        unknownType.setImage(PlatformUI.getWorkbench().getSharedImages().getImage(ISharedImages.IMG_OBJS_INFO_TSK));
                        unknownType.setLayoutData(new GridData(16, SWT.DEFAULT));
                        unknownType.setToolTipText(TooltipText.wrap(unknownType, "Тип проблемы: нет данных"));
                        new Label(annotations, SWT.NONE).setText("Нет данных");
                    }
                    else
                    {
                        for (String kind : kinds.split(","))
                        {
                            boolean error = kind.equals("ERROR");
                            IssueType type = error ? IssueType.ERROR : IssueType.WARNING;
                            Label typeIcon = new Label(problemTypes, SWT.NONE);
                            typeIcon.setImage(typeImage(details.getDisplay(), type));
                            typeIcon.setLayoutData(new GridData(16, SWT.DEFAULT));
                            typeIcon.setToolTipText(TooltipText.wrap(typeIcon, "Тип: " + localizedType(type)));
                            Label annotationIcon = new Label(annotations, SWT.NONE);
                            annotationIcon.setImage(V8UiSharedImages.getImage(error
                                ? "/icons/markers16/error.png" : "/icons/markers16/warning.gif"));
                            ModuleAnnotation annotation = error ? ModuleAnnotation.ERROR : ModuleAnnotation.WARNING;
                            annotationIcon.setData(MODULE_SEVERITY_KEY, annotation);
                            annotationIcon.setLayoutData(new GridData(16, SWT.DEFAULT));
                            annotationIcon.setToolTipText(TooltipText.wrap(annotationIcon, moduleAnnotationTooltip(annotation)));
                            wireModuleAnnotationSettings(annotationIcon);
                            new Label(annotations, SWT.NONE).setText(error ? "Ошибка" : "Предупреждение");
                        }
                    }
                }
                // Состав вложенных областей изменился: requestLayout родителя не сбрасывает
                // кэш GridData у их детей. Полный layout пересчитывает обе области и строку
                // аннотации, даже если предыдущая проверка имела другой набор значков.
                details.getParent().layout(true, true);
                Global.invoke(control, "reflowParent", nativeCode);
            };
            // Подписка после штатных слушателей и compactSettingsRow: одна смена выбранного узла
            // сначала обновляет EDT, затем переключает панели, без отложенных назначений строки.
            control.getSelectedCheckObjects().addChangeListener(event -> update.run());
            update.run();
        }

        private static void visible(Control control, boolean value)
        {
            control.setVisible(value);
            if (control.getLayoutData() instanceof GridData data)
                data.exclude = !value;
        }

        private static Image image(Object element)
        {
            if (!(element instanceof IChecksTreeNode node) || !(node.getValue() instanceof Entry entry))
                return null;
            return PlatformUI.getWorkbench().getSharedImages().getImage(entry.code == null
                ? ISharedImages.IMG_OBJ_FOLDER : ISharedImages.IMG_OBJS_INFO_TSK);
        }

        /** Иконки информационных узлов; штатная отрисовка остальных проверок сохраняется. */
        private static final class InternalLabels extends CellLabelProvider implements ILabelProvider
        {
            private final CellLabelProvider delegate;
            private final TreeViewer viewer;

            InternalLabels(CellLabelProvider delegate, TreeViewer viewer)
            {
                this.delegate = delegate;
                this.viewer = viewer;
            }

            @Override public void update(ViewerCell cell)
            {
                delegate.update(cell);
                Image image = InternalBslChecks.image(cell.getElement());
                if (image != null)
                    cell.setImage(image);
            }

            @Override public String getText(Object element)
            {
                if (delegate instanceof ILabelProvider labels)
                    return labels.getText(element);
                Object text = Global.invoke(delegate, "getText", element); //$NON-NLS-1$
                return text instanceof String value ? value : ""; //$NON-NLS-1$
            }

            @Override public Image getImage(Object element)
            {
                Image image = InternalBslChecks.image(element);
                if (image != null)
                    return image;
                if (delegate instanceof ILabelProvider labels)
                    return labels.getImage(element);
                Object original = Global.invoke(delegate, "getImage", element); //$NON-NLS-1$
                return original instanceof Image value ? value : null;
            }

            @Override public String getToolTipText(Object element)
            {
                Tree tree = viewer.getTree();
                if (tree.isDisposed())
                    return null;
                ViewerCell cell = viewer.getCell(tree.toControl(tree.getDisplay().getCursorLocation()));
                if (cell == null || cell.getElement() != element || !(cell.getItem() instanceof TreeItem item))
                    return null;
                String text = cell.getText();
                if (text == null || text.isEmpty())
                    return null;
                Rectangle textBounds = item.getTextBounds(cell.getColumnIndex());
                Rectangle cellBounds = cell.getBounds();
                Rectangle client = tree.getClientArea();
                int right = Math.min(cellBounds.x + cellBounds.width, client.x + client.width);
                GC gc = new GC(tree);
                try
                {
                    gc.setFont(item.getFont(cell.getColumnIndex()));
                    int fullWidth = gc.textExtent(text).x;
                    boolean clipped = textBounds.x < client.x
                        || fullWidth > Math.min(textBounds.width, Math.max(0, right - textBounds.x));
                    return clipped ? TooltipText.wrap(tree, text) : null;
                }
                finally
                {
                    gc.dispose();
                }
            }

            @Override public void dispose()
            {
                delegate.dispose();
                super.dispose();
            }
        }

        /** Код и описание; аннотации подтверждены вызовами error/warning в валидаторе и линкере EDT.
         * «?» — в текущем валидаторе тип для этого кода не найден. */
        private static final String CATALOG = """
            undefined-variable|Переменная не определена в доступном контексте модуля.|ERROR
            undefined-function-or-procedure|Процедура или функция не определена в доступном контексте.|ERROR
            undefined-function|Функция не определена в доступном контексте.|ERROR
            undefined-type|Тип не определён в доступном контексте.|ERROR
            undefined-label|Метка перехода не определена.|ERROR
            wrong-grammar-order|Нарушен порядок разделов и объявлений модуля.|ERROR
            unreachable-statement|Оператор недостижим при выполнении программы.|WARNING
            wrong-string-literal-content|Недопустимое содержимое строкового литерала.|WARNING
            unknown-pragma|Неизвестная директива компиляции.|ERROR,WARNING
            not-allowed-pragma|Директива компиляции недопустима в этом месте.|ERROR,WARNING
            not-allowed-pragma-common-module|Директива компиляции недопустима для общего модуля.|ERROR,WARNING
            wrong-number-literal|Неверный формат числового литерала.|ERROR
            expression-not-collection|Выражение обхода не является коллекцией.|WARNING
            type-not-used-in-operator-new|Тип не поддерживает создание оператором «Новый».|WARNING
            operator-[]-not-supported|Тип выражения не поддерживает обращение по индексу.|WARNING
            variable-already-defined|Переменная с таким именем уже объявлена.|ERROR
            unused-local-variable|Объявленная локальная переменная не используется.|?
            variable-not-initialized|Значение переменной используется до её инициализации.|?
            variable-never-initialized|Переменная используется, но ей не присваивается значение.|?
            global-element-with-the-same-name|Имя объявления совпадает с именем элемента глобального контекста.|WARNING
            function-should-return-value|Функция должна возвращать значение.|WARNING
            assign-form-attribute-with-arbitrary-type|Недопустимое присваивание реквизиту формы произвольного типа.|WARNING
            assign-form-attribute|Недопустимый тип значения при присваивании реквизиту формы.|ERROR,WARNING
            property-not-writable|Свойство недоступно для записи.|ERROR
            wrong-type-expression|Тип выражения не соответствует ожидаемому.|WARNING
            label-already-defined|Метка с таким именем уже объявлена.|ERROR
            method-already-defined|Процедура или функция с таким именем уже объявлена.|ERROR
            exported-local-variable|Локальная переменная не может быть экспортной.|ERROR
            unused-method|Процедура или функция не используется.|?
            empty-method|Тело процедуры или функции пустое.|?
            wrong-number-constructor-parameters|Количество параметров конструктора не соответствует его сигнатуре.|ERROR
            type-not-defined|Тип не определён.|ERROR
            break-without-loop|Оператор «Прервать» используется вне цикла.|ERROR
            continue-without-loop|Оператор «Продолжить» используется вне цикла.|ERROR
            return-without-method|Оператор «Возврат» используется вне процедуры или функции.|ERROR
            return-without-expression|Возврат из функции не содержит выражения.|ERROR
            procedure-return-value|Процедура не может возвращать значение.|ERROR
            raise-operator-without-expression|Оператор «ВызватьИсключение» без аргумента недопустим в этом месте.|ERROR
            wrong-goto-label|Переход ссылается на недоступную или неизвестную метку.|ERROR
            expression-not-event|Выражение не является событием.|ERROR
            handler-not-method|Обработчик события должен быть методом.|ERROR
            handler-not-function|Обработчик события должен быть функцией.|ERROR
            handler-wrong-number-parameters|Количество параметров обработчика не соответствует событию.|ERROR
            unreachable-code|Код недостижим при выполнении программы.|ERROR
            code-never-compiled|Код не компилируется ни в одном из доступных контекстов.|ERROR
            only-mehtods-in-module|В этом модуле разрешены только процедуры и функции.|ERROR
            parameter-already-defined|Формальный параметр с таким именем уже объявлен.|ERROR
            many-actual-parameters|В вызов передано слишком много параметров.|ERROR
            not-enough-parameters|В вызов передано недостаточно параметров.|ERROR
            procedure-call-as-function|Вызов процедуры используется как выражение, возвращающее значение.|ERROR
            wrong-event-handler|Неверное описание обработчика события.|ERROR
            property-not-readable|Свойство недоступно для чтения.|ERROR
            illegal-date-format|Неверный формат литерала даты.|ERROR
            return-value-different-environment|Типы возвращаемого значения относятся к разным контекстам выполнения.|WARNING
            expression-preprocessor-line-left|Перед директивой препроцессора в той же строке находится выражение.|ERROR
            expression-preprocessor-line-right|После директивы препроцессора в той же строке находится выражение.|ERROR
            one-line-preprocessor-expression|Выражение препроцессора должно занимать одну строку.|ERROR
            new-line-before-preprocessor-part|Недопустимый перенос строки перед частью директивы препроцессора.|ERROR
            no-context-directive-for-variables|Директива «БезКонтекста» недопустима для переменной.|ERROR
            invalid-access-system-enum-value|Недопустимое обращение к значению системного перечисления.|?
            annotation-symbols-declare-statements|Аннотация недопустима для этого объявления.|ERROR
            expected-method-annotation|В аннотации ожидается имя метода.|ERROR
            repeated-annotation-symbol|Аннотация указана повторно.|WARNING
            annotation-symbols-function|Аннотация недопустима для функции.|ERROR
            annotation-symbols-around-with-another|Аннотация «Вместо» несовместима с другой указанной аннотацией.|ERROR
            invalid-variable-name|Недопустимое имя переменной.|ERROR
            transfer-object-between-client-server|Тип объекта не поддерживает передачу между клиентом и сервером.|WARNING
            access-metadata-object-enumerated-properties-through-system-enums|К свойству метаданных рекомендуется обращаться через системное перечисление.|WARNING
            environments-method-not-set|Для метода не определён контекст выполнения.|WARNING
            duplicate-method-extension-module|В модуле расширения повторяется имя метода.|ERROR
            unknown-adoptable-method|Расширяемый метод не найден.|ERROR
            not-use-annotation-form-event-handlers|Недопустимая аннотация обработчика события формы или сигнатура расширяющего метода.|ERROR
            another-method-with-the-same-annotation-for-adoptable-method|Для расширяемого метода уже есть метод с такой аннотацией.|ERROR
            adoptable-method-not-annotated-as-after-around-same-time|Расширяющий метод нельзя одновременно помечать аннотациями «После» и «Вместо».|ERROR
            adoptable-method-not-annotated-as-before-around-same-time|Расширяющий метод нельзя одновременно помечать аннотациями «Перед» и «Вместо».|ERROR
            unknown-operator|Неизвестный оператор.|ERROR
            object-not-accessible-concrete-compatiblity-mode|Объект недоступен в выбранном режиме совместимости.|ERROR
            object-deprecated|Используется устаревший объект.|WARNING
            built-in-function-used-in-expression|Недопустимое использование встроенной функции в выражении.|ERROR
            unknown-method-property|Метод или свойство не найдено в доступном контексте.|WARNING
            preprocessor-instruction-not-allowed|Инструкция препроцессора недопустима в этом контексте.|ERROR
            preprocessor-instructions-delete-insert-cannot-nested|Инструкции препроцессора «Удаление» и «Вставка» нельзя вкладывать друг в друга.|ERROR
            method-text-has-differences-base-method|Текст метода отличается от текста метода основной конфигурации.|ERROR
            record-manager-used-subordinate-recorder|Менеджер записи используется для регистра, подчинённого регистратору.|WARNING
            async-methods-available-since|Асинхронные методы недоступны в выбранной версии платформы.|ERROR
            async-methods-available-client-context|Асинхронные методы доступны только в клиентском контексте.|ERROR
            await-expression-allowed-async-methods|Оператор «Ждать» допустим только в асинхронном методе.|ERROR
            mobile-standalone-server-available-since|Мобильный автономный сервер недоступен в выбранной версии платформы.|ERROR
            operator-raise(,,,,)-available-since|Расширенная форма оператора «ВызватьИсключение» недоступна в выбранной версии платформы.|ERROR
            unsupported-operator|Оператор не поддерживается в этом контексте.|ERROR
            """;

        private static final Map<String, Entry> ENTRIES = CATALOG.lines()
            .map(line -> line.split("\\|", 3)) //$NON-NLS-1$
            .collect(java.util.stream.Collectors.toUnmodifiableMap(fields -> fields[0],
                fields -> new Entry(fields[0], fields[1], fields[2])));
        private static final Set<String> CODES = ENTRIES.keySet();

        private record Entry(String code, String text, String kinds) implements INamedElement
        {
            boolean canReportError()
            {
                return Arrays.asList(kinds.split(",")).contains("ERROR"); //$NON-NLS-1$ //$NON-NLS-2$
            }

            @Override public CheckUid getId() { return code != null ? new CheckUid(code, CONTRIBUTOR) : ROOT; }
            @Override public CheckUid getParentId() { return code != null ? ROOT : INamedElement.ROOT_ID; }
            @Override public String getTitle() { return text; }
            @Override public String getDescription()
            {
                return "<h3>" + escape(text) + "</h3>" //$NON-NLS-1$ //$NON-NLS-2$
                    + "<p>Внутренние неотключаемые проверки анализатора встроенного языка (BSL) в EDT.</p>"; //$NON-NLS-1$
            }
            private static String escape(String text)
            {
                return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
            }
        }
    }

    /** Последняя проверка проекта сохраняется между открытиями окна и запусками EDT. */
    private static final class ChecksSelectionMemory
    {
        private static final String SETTINGS_SECTION = "validationChecksSelection"; //$NON-NLS-1$
        private static final String KEY_CHECK_ID = "checkId"; //$NON-NLS-1$
        private static final String KEY_CONTRIBUTOR_ID = "contributorId"; //$NON-NLS-1$
        private static final String INSTALLED_KEY = "tormozit.validationChecksSelectionInstalled"; //$NON-NLS-1$

        static void install(ChecksViewerControl control, TreeViewer viewer, PreferenceDialog dialog)
        {
            if (Boolean.TRUE.equals(viewer.getControl().getData(INSTALLED_KEY)))
                return;
            IDialogSettings settings = projectSettings(control);
            if (settings == null)
                return;
            viewer.getControl().setData(INSTALLED_KEY, Boolean.TRUE);
            viewer.addSelectionChangedListener(event -> remember(control,
                viewer.getStructuredSelection().getFirstElement()));

            // Все сценарии открытия только передают цель. Назначение строки
            // происходит здесь, один раз, после создания списка.
            CheckUid uid = selectionOnOpen(control, viewer, dialog, settings);
            if (uid != null)
                select(viewer, uid);
        }

        private static CheckUid selectionOnOpen(ChecksViewerControl control, TreeViewer viewer,
            PreferenceDialog dialog, IDialogSettings settings)
        {
            // FilteredPreferenceDialog хранит данные перехода в pageData.
            // Собственный ключ не запускает параллельный выбор в applyData EDT.
            Object pageData = Global.getField(dialog, "pageData"); //$NON-NLS-1$
            if (pageData instanceof Map<?, ?> data
                && data.get(OPEN_CHECK_DATA_KEY) instanceof String code)
            {
                ChecksViewerProvider checks = control.getChecksViewerProvider();
                ICheckRepository repository = checks.getCheckRepository();
                CheckUid requested = repository.getUidForShortUid(code, checks.getProject());
                // Маркеры и подсказки могут передать обычный checkId (например,
                // undefined-variable), а команды подавления — короткий код SU47.
                // toUid разрешает обычный код; неоднозначный результат не выбираем.
                if (requested == null)
                {
                    Set<CheckUid> candidates = repository.toUid(code, checks.getProject());
                    if (candidates.size() == 1)
                        requested = candidates.iterator().next();
                }
                if (requested == null && viewer.getContentProvider() instanceof InternalBslChecks content)
                {
                    CheckUid internal = new CheckUid(code, InternalBslChecks.CONTRIBUTOR);
                    if (find(content, content.getElements(viewer.getInput()), internal) != null)
                        requested = internal;
                }
                return requested;
            }

            // Сохранить приоритет выбора, который уже сделал внешний код EDT.
            Object selected = viewer.getStructuredSelection().getFirstElement();
            if (selected instanceof IChecksTreeNode node
                && (node.getValue() instanceof ICheckSettings || node.getValue() instanceof InternalBslChecks.Entry))
                return node.getValue().getId();
            String checkId = settings.get(KEY_CHECK_ID);
            String contributorId = settings.get(KEY_CONTRIBUTOR_ID);
            return checkId != null && contributorId != null ? new CheckUid(checkId, contributorId) : null;
        }

        private static void select(TreeViewer viewer, CheckUid uid)
        {
            if (!(viewer.getContentProvider() instanceof ITreeContentProvider provider))
                return;
            Object node = find(provider, provider.getElements(viewer.getInput()), uid);
            if (node != null)
            {
                expandAncestors(viewer, node);
                viewer.setSelection(new StructuredSelection(node), true);
            }
        }

        static void remember(ChecksViewerControl control, Object element)
        {
            if (!(element instanceof IChecksTreeNode node)
                || !(node.getValue() instanceof ICheckSettings || node.getValue() instanceof InternalBslChecks.Entry)
                || node.getValue().getId() == null)
                return;
            IDialogSettings settings = projectSettings(control);
            if (settings == null)
                return;
            settings.put(KEY_CHECK_ID, node.getValue().getId().getCheckId());
            settings.put(KEY_CONTRIBUTOR_ID, node.getValue().getId().getContributorId());
        }

        private static IDialogSettings projectSettings(ChecksViewerControl control)
        {
            ChecksViewerProvider provider = control.getChecksViewerProvider();
            if (provider == null || provider.getProject() == null)
                return null;
            IDialogSettings root = Activator.getDefault().getDialogSettings();
            IDialogSettings section = root.getSection(SETTINGS_SECTION);
            if (section == null)
                section = root.addNewSection(SETTINGS_SECTION);
            String projectName = provider.getProject().getName();
            IDialogSettings project = section.getSection(projectName);
            return project != null ? project : section.addNewSection(projectName);
        }

        private static Object find(ITreeContentProvider provider, Object[] elements, CheckUid uid)
        {
            for (Object element : elements)
            {
                if (element instanceof IChecksTreeNode node
                    && node.getValue() != null && uid.equals(node.getValue().getId()))
                    return element;
                Object found = find(provider, provider.getChildren(element), uid);
                if (found != null)
                    return found;
            }
            return null;
        }
    }

    /** Раскрывает цепочку родителей элемента через {@link ITreeContentProvider#getParent}. */
    private static void expandAncestors(TreeViewer viewer, Object element)
    {
        if (element == null
            || !(viewer.getContentProvider() instanceof ITreeContentProvider tcp))
            return;
        Object parent = tcp.getParent(element);
        while (parent != null)
        {
            viewer.setExpandedState(parent, true);
            parent = tcp.getParent(parent);
        }
    }

    /**
     * Список проверок и панель настроек текущей проверки не должны задавать
     * минимальную ширину всей страницы (issue 401).
     *
     * <p>Штатно {@code SashForm} с этими двумя частями объявлен без ограничения
     * ширины, поэтому его предпочтительная ширина складывается из содержимого
     * панели настроек — а она зависит от выбранной проверки: код проверки,
     * список критичности, описание, поля параметров. Стоит выбрать проверку
     * (например открыть страницу двойным щелчком по коду в панели проблем), и
     * страница начинает требовать больше ширины, чем есть в окне: содержимое
     * обрезается, часть строки с полем фильтра и тулбаром уходит за правый край.
     *
     * <p>Обе части и так растягиваются по доступной ширине, поэтому задаём
     * скромную предпочтительную ширину — {@link #BODY_WIDTH_HINT}. Что именно
     * лежит в панели настроек, на минимальную ширину страницы больше не влияет,
     * причём для любой проверки.
     */
    private static void relaxBodyMinimumWidth(TreeViewer treeViewer)
    {
        Control tree = treeViewer.getControl();
        Composite body = tree != null && !tree.isDisposed() ? tree.getParent() : null;
        if (!(body instanceof SashForm) || !(body.getLayoutData() instanceof GridData data))
        {
            return;
        }
        data.widthHint = BODY_WIDTH_HINT;
        data.minimumWidth = BODY_WIDTH_HINT;
    }

    private static SearchBox findSearchBox(Control control)
    {
        if (control instanceof SearchBox searchBox)
            return searchBox;
        if (control instanceof Composite composite)
            for (Control child : composite.getChildren())
            {
                SearchBox found = findSearchBox(child);
                if (found != null)
                    return found;
            }
        return null;
    }

    /**
     * Ctrl+C на дереве и текстовых полях страницы (см. javadoc класса).
     * Обход {@code page.getControl()} покрывает дерево и постоянные поля
     * ({@code idTxt} и т.п.); поля параметров проверки пересоздаются при смене
     * строки — их донастраивает {@link #installLazyCopyFilter}.
     */
    private static void wirePageCopy(Control control)
    {
        if (control == null || control.isDisposed())
            return;
        if (isCopyableControl(control) && !Boolean.TRUE.equals(control.getData(COPY_WIRED_KEY)))
        {
            control.setData(COPY_WIRED_KEY, Boolean.TRUE);
            CopyCommandSupport.wireCopyOverride(control);
        }
        if (control instanceof Composite composite)
            for (Control child : composite.getChildren())
                wirePageCopy(child);
    }

    private static void installLazyCopyFilter(Display display)
    {
        if (lazyCopyFilterInstalled || display == null || display.isDisposed())
            return;
        display.addFilter(SWT.FocusIn, event ->
        {
            if (!(event.widget instanceof Control focus) || focus.isDisposed())
                return;
            if (!isCopyableControl(focus) || Boolean.TRUE.equals(focus.getData(COPY_WIRED_KEY)))
                return;
            if (!isUnderValidationCopyRoot(focus))
                return;
            focus.setData(COPY_WIRED_KEY, Boolean.TRUE);
            CopyCommandSupport.wireCopyOverride(focus);
        });
        lazyCopyFilterInstalled = true;
    }

    private static boolean isCopyableControl(Control control)
    {
        return control instanceof Tree
            || control instanceof Text
            || control instanceof StyledText
            || control instanceof Combo;
    }

    private static boolean isUnderValidationCopyRoot(Control control)
    {
        for (Control c = control; c != null && !c.isDisposed(); c = c.getParent())
        {
            if (Boolean.TRUE.equals(c.getData(PAGE_COPY_ROOT_KEY)))
                return true;
        }
        return false;
    }

    /** Оборачивает label provider колонки 0 {@code checksViewer} в {@link CellLabelHighlightWrapper} (если ещё не обёрнут). */
    private static CellLabelHighlightWrapper installHighlight(TreeViewer viewer)
    {
        Tree tree = viewer.getTree();
        if (tree == null || tree.isDisposed() || tree.getColumnCount() == 0)
            return null;

        Object columnObj = Global.invoke(viewer, "getViewerColumn", Integer.valueOf(0)); //$NON-NLS-1$
        if (!(columnObj instanceof TreeViewerColumn column))
            return null;

        Object lpObj = Global.invoke(column, "getLabelProvider"); //$NON-NLS-1$
        if (lpObj instanceof CellLabelHighlightWrapper existing)
            return existing;
        if (!(lpObj instanceof CellLabelProvider lp))
            return null;

        CellLabelHighlightWrapper wrapper = new CellLabelHighlightWrapper(lp);
        column.setLabelProvider(wrapper);
        return wrapper;
    }

    /**
     * Отбирает узлы дерева проверок по двум независимым критериям.
     *
     * <p><b>Текст.</b> Узел виден, если под {@link SmartMatcher#matches(String)}
     * попадает его заголовок или заголовок любого потомка (правило одинаково для
     * категорий и отдельных проверок — {@link IChecksTreeNode#getValue()} есть
     * у обоих).
     *
     * <p><b>Переключатели отбора</b> (критичность, тип, включённые/выключенные,
     * изменённые/неизменённые) — обход бага EDT
     * <a href="https://github.com/1C-Company/1c-edt-issues/issues/2314">2314</a>:
     * штатно они не работают вообще. Причина (декомпиляция): состав дерева даёт
     * {@code ChecksTreeProvider}, фильтруя узлы по {@code IChecksTreeNode.isVisible()}
     * {@code == isMatched() || hasMatchedParent() || hasMathedChildren()}; для
     * узла-категории {@code isMatched()} сводится к {@code CheckFilter.testCategory()}
     * → {@code testSearchWithoutId()}, который при пустой строке поиска всегда
     * {@code true} (критичность/тип/включённость для категорий не проверяются
     * вовсе). Значит каждая корневая категория «совпала», у любой проверки-листа
     * {@code hasMatchedParent() == true}, и переключатели не влияют ни на что.
     *
     * <p>Чиним, не трогая EDT: состояние переключателей читаем у самого
     * {@code CheckFilter} ({@link CheckFilterState}) и применяем его здесь с
     * правильной семантикой — лист проходит по своим настройкам, категория видна,
     * только если под ней остался хотя бы один прошедший потомок. Штатный
     * {@code applyFilter} после смены переключателя делает
     * {@code checksViewer.refresh(true)}, поэтому пересчёт запускается сам.
     */
    private static final class ValidationSearchFilter extends ViewerFilter
    {
        private final Object checkFilter;
        private final CheckResultState results;
        private SmartMatcher matcher = new SmartMatcher(""); //$NON-NLS-1$
        /** Результат {@link #isVisible} (текст + отбор). */
        private final Map<Object, Boolean> subtreeMemo = new IdentityHashMap<>();
        /** Результат {@link #acceptsAnyCheck} (только отбор, без текста). */
        private final Map<Object, Boolean> acceptsMemo = new IdentityHashMap<>();
        private CheckFilterState state = CheckFilterState.PASS_ALL;
        private Object[] initialExpanded = new Object[0];
        private final List<Runnable> treeRefreshListeners = new ArrayList<>();

        ValidationSearchFilter(Object checkFilter, IProject project)
        {
            this.checkFilter = checkFilter;
            results = new CheckResultState(project);
        }

        void setPattern(String pattern)
        {
            matcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
            subtreeMemo.clear();
        }

        boolean isFiltering()
        {
            return !matcher.isEmpty;
        }

        SmartMatcher currentMatcher()
        {
            return matcher;
        }

        /**
         * Тот же критерий видимости, что и у дерева — чтобы табличный режим
         * ({@link ChecksTablePane}) показывал ровно тот же набор проверок.
         * {@code viewer} нужен только для обхода потомков, поэтому передаётся
         * дерево даже при отборе строк таблицы.
         */
        boolean accepts(Viewer viewer, Object element)
        {
            return isVisible(viewer, element);
        }

        void captureInitialExpanded(TreeViewer viewer)
        {
            Object[] current = viewer.getExpandedElements();
            initialExpanded = current != null ? current : new Object[0];
        }

        void restoreInitialExpanded(TreeViewer viewer)
        {
            viewer.setExpandedElements(initialExpanded);
        }

        /**
         * Начало нового пересчёта дерева: корневой уровень дерево строит первым,
         * а штатный {@code applyFilter} после смены переключателя отбора делает
         * {@code refresh(true)}. Здесь же перечитываем состояние переключателей —
         * другого события о нём EDT не даёт.
         */
        @Override
        public Object[] filter(Viewer viewer, Object parent, Object[] elements)
        {
            if (viewer instanceof TreeViewer treeViewer && parent != null && parent == treeViewer.getInput())
            {
                invalidate();
                // Любой пересчёт дерева (кнопки «Отметить все»/«Снять все»,
                // «Свернуть все», «Восстановить значения по умолчанию», смена
                // профиля настроек) означает, что данные или состояние дерева
                // изменились. Другого события EDT не даёт.
                for (Runnable listener : treeRefreshListeners)
                    listener.run();
            }
            return super.filter(viewer, parent, elements);
        }

        void addTreeRefreshListener(Runnable listener)
        {
            treeRefreshListeners.add(listener);
        }

        /**
         * Сбрасывает кэш видимости и перечитывает переключатели отбора. Кэш живёт
         * ровно один проход по дереву: он зависит не только от переключателей, но
         * и от самих настроек проверок (пометка «включена», отличие от значений по
         * умолчанию), которые пользователь меняет прямо на странице.
         */
        void invalidate()
        {
            subtreeMemo.clear();
            acceptsMemo.clear();
            results.refresh();
            CheckFilterState fresh = CheckFilterState.read(checkFilter);
            if (!fresh.equals(state))
            {
                state = fresh;
            }
        }

        @Override
        public boolean select(Viewer viewer, Object parentElement, Object element)
        {
            return isVisible(viewer, element);
        }

        /**
         * Лист виден, когда проходит отбор и (при непустом фильтре) совпадает по
         * тексту. Категория видна, когда виден хотя бы один потомок — либо когда
         * по тексту совпала она сама и под ней есть хотя бы одна прошедшая отбор
         * проверка (штатное поведение поиска: совпавшая категория показывается
         * целиком).
         */
        private boolean isVisible(Viewer viewer, Object element)
        {
            Boolean memo = subtreeMemo.get(element);
            if (memo != null)
                return memo.booleanValue();

            boolean result;
            ICheckSettings settings = settingsOf(element);
            if (element instanceof IChecksTreeNode node && node.getValue() instanceof InternalBslChecks.Entry entry
                && entry.code != null)
                result = !results.onlyStale
                    && (matcher.isEmpty || matcher.matches(entry.getTitle()) || matcher.matches(entry.code));
            else if (settings != null)
            {
                String text = titleOf(element);
                String checkId = settings.getId() != null ? settings.getId().getCheckId() : null;
                result = results.accepts(settings) && state.accepts(settings) && (matcher.isEmpty
                    || (text != null && matcher.matches(text))
                    || (checkId != null && matcher.matches(checkId)));
            }
            else
            {
                result = anyChild(viewer, element, child -> isVisible(viewer, child));
                if (!result && !matcher.isEmpty)
                {
                    String text = titleOf(element);
                    result = text != null && matcher.matches(text) && acceptsAnyCheck(viewer, element);
                }
            }
            subtreeMemo.put(element, result);
            return result;
        }

        /** Есть ли под узлом хотя бы одна проверка, проходящая отбор (без учёта текста). */
        private boolean acceptsAnyCheck(Viewer viewer, Object element)
        {
            Boolean memo = acceptsMemo.get(element);
            if (memo != null)
                return memo.booleanValue();

            ICheckSettings settings = settingsOf(element);
            boolean result = element instanceof IChecksTreeNode node
                && node.getValue() instanceof InternalBslChecks.Entry entry && entry.code != null && !results.onlyStale
                || (settings != null
                ? results.accepts(settings) && state.accepts(settings)
                : anyChild(viewer, element, child -> acceptsAnyCheck(viewer, child)));
            acceptsMemo.put(element, result);
            return result;
        }

        private static boolean anyChild(Viewer viewer, Object element, Predicate<Object> predicate)
        {
            if (!(viewer instanceof TreeViewer treeViewer)
                || !(treeViewer.getContentProvider() instanceof ITreeContentProvider tcp))
                return false;
            for (Object child : tcp.getChildren(element))
            {
                if (predicate.test(child))
                    return true;
            }
            return false;
        }

        private static ICheckSettings settingsOf(Object element)
        {
            return element instanceof IChecksTreeNode node && node.getValue() instanceof ICheckSettings settings
                ? settings
                : null;
        }

        private static String titleOf(Object element)
        {
            if (!(element instanceof IChecksTreeNode node))
                return null;
            INamedElement value = node.getValue();
            String title = value != null ? value.getTitle() : null;
            return title != null && !title.isEmpty() ? title : null;
        }
    }

    /**
     * Название типа проблемы. {@link IssueType#WARNING} — «Прочее предупреждение»,
     * {@link IssueType#ERROR} — «Прочая ошибка»: штатные имена совпадают с
     * критичностью и со счётчиком шапки панели. Остальные типы — как в EDT.
     */
    static String localizedType(IssueType type)
    {
        if (type == null)
            return ""; //$NON-NLS-1$
        if (type == IssueType.WARNING)
            return OTHER_WARNING_TYPE_TITLE;
        if (type == IssueType.ERROR)
            return OTHER_ERROR_TYPE_TITLE;
        return LocalizedEnumProvider.getLocalizedString(type);
    }

    /**
     * Подменяет штатное имя типа в уже собранной подписи (группа дерева, подсказка
     * строки). Только если {@code type} — тот тип, чьё имя мы меняем: иначе
     * «Ошибки конфигурации» критичности {@code ERRORS} совпало бы с множественным
     * именем {@link IssueType#ERROR}.
     */
    static String replaceDisplayedType(IssueType type, String text)
    {
        if (type == null || text == null || text.isEmpty())
            return text;
        String displayed = localizedType(type);
        String stock = LocalizedEnumProvider.getLocalizedString(type);
        if (displayed.equals(stock))
            return text;
        String result = text;
        String plural = LocalizedEnumProvider.getLocalizedString(type, true);
        if (plural != null && !plural.isEmpty() && !plural.equals(stock))
            result = result.replace(plural, displayed);
        if (stock != null && !stock.isEmpty())
            result = result.replace(stock, displayed);
        return result;
    }

    /** Название критичности. В UI EDT оно берётся от {@link MarkerSeverity}, а не от {@link IssueSeverity}. */
    static String localizedSeverity(IssueSeverity severity)
    {
        MarkerSeverity marker = toMarkerSeverity(severity);
        return marker != null ? LocalizedEnumProvider.getLocalizedString(marker) : ""; //$NON-NLS-1$
    }

    /**
     * Иконка типа проблемы. Пути повторяют внутренний {@code UIHelper.getImageId(IssueType)}
     * (пакет не экспортирован), сами картинки берём штатным {@link V8UiSharedImages}.
     *
     * <p>Для {@link IssueType#WARNING} — собственная нейтральная иконка: штатная
     * {@code warning.gif} совпадает с маркером критичности «Незначительная» в
     * модуле, из-за чего тип и критичность выглядят одинаково (issue 401).
     */
    static Image typeImage(Display display, IssueType type)
    {
        if (type == null)
            return null;
        if (type == IssueType.WARNING)
            return otherWarningIcon(display);
        String path = switch (type)
        {
            case ERROR -> "/icons/markers16/error.png"; //$NON-NLS-1$
            case SECURITY -> "/icons/markers16/security.png"; //$NON-NLS-1$
            case PERFORMANCE -> "/icons/markers16/perfomance.png"; //$NON-NLS-1$
            case PORTABILITY -> "/icons/markers16/cross-platform.png"; //$NON-NLS-1$
            case LIBRARY_DEVELOPMENT_AND_USAGE -> "/icons/markers16/libraries.png"; //$NON-NLS-1$
            case CODE_STYLE -> "/icons/markers16/naming-standards.png"; //$NON-NLS-1$
            case UI_STYLE -> "/icons/markers16/interface.png"; //$NON-NLS-1$
            case SPELLING -> "/icons/markers16/spell-check.png"; //$NON-NLS-1$
            case CRITICAL_DATA_INTEGRITY -> "/icons/markers16/blocker.png"; //$NON-NLS-1$
            default -> null;
        };
        return path != null ? V8UiSharedImages.getImage(path) : null;
    }

    /** Иконка критичности — та же, что рисует EDT в дереве проверок и в панели проблем. */
    static Image severityImage(IssueSeverity severity)
    {
        MarkerSeverity marker = toMarkerSeverity(severity);
        return marker != null ? DtUiUtil.getImageByMarkerSeverity(marker) : null;
    }

    /** Повторяет внутренний {@code UIHelper.convert(IssueSeverity)}. */
    private static MarkerSeverity toMarkerSeverity(IssueSeverity severity)
    {
        if (severity == null)
            return null;
        return switch (severity)
        {
            case BLOCKER -> MarkerSeverity.BLOCKER;
            case CRITICAL -> MarkerSeverity.CRITICAL;
            case MAJOR -> MarkerSeverity.MAJOR;
            case MINOR -> MarkerSeverity.MINOR;
            case TRIVIAL -> MarkerSeverity.TRIVIAL;
            default -> null;
        };
    }

    /**
     * Иконка типа «Прочее предупреждение»: нейтральный кружок с восклицательным
     * знаком — намеренно не треугольник и не восьмиугольник, чтобы не совпадать
     * ни с одним маркером критичности. Рисуем системными цветами (сама подходит
     * и к светлой, и к тёмной теме), кэш — на {@link Display}, как у
     * {@code ColumnFilterMenuBuilder.filterGlyph}.
     */
    private static Image otherWarningIcon(Display display)
    {
        if (display == null || display.isDisposed())
            return null;
        Image cached = OTHER_WARNING_ICONS.get(display);
        if (cached != null && !cached.isDisposed())
            return cached;

        int size = 16;
        Image image = new Image(display, size, size);
        GC gc = new GC(image);
        try
        {
            gc.setAdvanced(true);
            gc.setAntialias(SWT.ON);
            gc.setBackground(display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND));
            gc.fillRectangle(0, 0, size, size);
            gc.setBackground(display.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND));
            gc.fillOval(2, 2, size - 5, size - 5);
            gc.setBackground(display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND));
            gc.fillRectangle(size / 2 - 1, 4, 2, 5);
            gc.fillRectangle(size / 2 - 1, 10, 2, 2);
        }
        finally
        {
            gc.dispose();
        }
        OTHER_WARNING_ICONS.put(display, image);
        display.disposeExec(() ->
        {
            OTHER_WARNING_ICONS.remove(display);
            if (!image.isDisposed())
                image.dispose();
        });
        return image;
    }

    /** Иконка кнопки табличного режима: контур таблицы с разлиновкой, системными цветами. */
    private static Image tableModeIcon(Display display)
    {
        if (display == null || display.isDisposed())
            return null;
        Image cached = TABLE_MODE_ICONS.get(display);
        if (cached != null && !cached.isDisposed())
            return cached;

        int size = 16;
        Image image = new Image(display, size, size);
        GC gc = new GC(image);
        try
        {
            gc.setAdvanced(true);
            gc.setBackground(display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND));
            gc.fillRectangle(0, 0, size, size);
            gc.setForeground(display.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND));
            gc.drawRectangle(2, 3, size - 6, size - 7);
            gc.drawLine(2, 6, size - 4, 6);
            gc.drawLine(2, 9, size - 4, 9);
            gc.drawLine(6, 3, 6, size - 4);
        }
        finally
        {
            gc.dispose();
        }
        TABLE_MODE_ICONS.put(display, image);
        display.disposeExec(() ->
        {
            TABLE_MODE_ICONS.remove(display);
            if (!image.isDisposed())
                image.dispose();
        });
        return image;
    }

    private static final class CheckResultState
    {
        private static final String BRIDGE = "tormozit.checkRecompute.event.results";
        final IProject project;
        volatile Map<String, String> flags = Map.of();
        boolean onlyStale;

        CheckResultState(IProject project)
        {
            this.project = project;
            refresh();
        }

        static String key(CheckUid uid)
        {
            return uid.getContributorId() + "\t" + uid.getCheckId();
        }

        boolean isStale(ICheckSettings settings)
        {
            return settings != null && flags.containsKey(key(settings.getId()));
        }

        boolean accepts(ICheckSettings settings)
        {
            return !onlyStale || isStale(settings);
        }

        @SuppressWarnings("unchecked")
        boolean refresh()
        {
            Object bridge = System.getProperties().get(BRIDGE);
            Map<String, String> next = bridge instanceof Function<?, ?> function && project != null
                ? (Map<String, String>) ((Function<Object[], Object>) function).apply(
                    new Object[] { "snapshot", String.valueOf(project) }) : Map.of();
            boolean changed = !next.equals(flags);
            flags = next;
            return changed;
        }

        @SuppressWarnings("unchecked")
        void complete(Map<String, String> tokens)
        {
            Object bridge = System.getProperties().get(BRIDGE);
            if (bridge instanceof Function<?, ?> function)
                ((Function<Object[], Object>) function).apply(
                    new Object[] { "complete", String.valueOf(project), tokens });
        }
    }

    /**
     * Табличный режим списка проверок (issue 401): та же выборка, что в дереве,
     * но плоским списком с колонками «Тип», «Критичность», «Проверка» и «Раздел»
     * — их видно сразу, по ним можно сортировать и отбирать.
     *
     * <p>Переключает режим кнопка в штатном тулбаре над списком (не вкладки —
     * они съедали бы строку по высоте). Состояние кнопки запоминается между
     * запусками EDT ({@link ComfortSettings#isValidationChecksTableMode}).
     *
     * <p>Дерево и таблица живут в одном {@code Composite} с {@link TopControlStack}
     * на месте штатного дерева, поэтому поле поиска и меню отбора (они выше по
     * вёрстке) остаются общими для обоих режимов.
     *
     * <p>Состав строк определяет тот же {@link ValidationSearchFilter}, что
     * фильтрует дерево, — режимы всегда показывают одно и то же. Пометки
     * включения проверок переключаются штатным {@code ChecksTreeViewer.setItemChecked},
     * то есть через тот же код EDT, что и клик в дереве (он же ставит
     * {@code dirty} и {@code ICheckSettings.setEnabled}).
     *
     * <p>Таблица — {@code SWT.MULTI} (issue 467): множественное выделение строк
     * обеспечивает сам {@link FormTableInteraction} (уже умеет это для таблиц с
     * {@code CheckboxTableViewer}, ср. {@code RefactoringPreviewHook}), с
     * деревом синхронизируются все выделенные строки. Пункт
     * контекстного меню «Установить критичность» ({@link #installSeverityMenu})
     * применяет критичность разом ко всем выделенным.
     *
     * <p>Синхронизация выделения с деревом ({@link #syncSelectionToTree}) —
     * тяжёлая (пересборка панели параметров текущей проверки), поэтому запускается
     * через {@code asyncExec}, а не прямо в обработчике {@code SWT.Selection}: иначе
     * она заслоняла собой перерисовку подсветки выделенной строки (issue 467,
     * «медленно обновляется подсветка текущей строки»).
     */
    /**
     * То же, что {@link StackLayout}, но предпочтительный размер берётся только
     * у текущего верхнего контрола.
     *
     * <p>Штатный {@code StackLayout} в {@code computeSize} возвращает максимум по
     * ВСЕМ детям — в том числе по скрытой таблице. Таблица через
     * {@code TableColumnLayout} требует сумму фиксированных ширин своих колонок,
     * и эта ширина становилась предпочтительной шириной всей страницы «Проверки»,
     * хотя таблица выключена и не видна. Страница окна «Параметры» лежит в
     * {@code ScrolledComposite}: её раскладывали по этой завышенной ширине, затем
     * содержимое сжимали до видимой области, а строку «поле фильтра + тулбар»
     * заново не пересчитывали. Строка оставалась шире родителя, поле поиска
     * занимало всю видимую ширину, а тулбар со всеми кнопками оказывался за
     * правой границей — в модели он есть и {@code isVisible() == true}, на экране
     * его нет.
     */
    private static final class TopControlStack extends Layout
    {
        Control topControl;

        @Override
        protected Point computeSize(Composite composite, int wHint, int hHint, boolean flushCache)
        {
            Point size = topControl == null || topControl.isDisposed() ? new Point(0, 0)
                : topControl.computeSize(wHint, hHint, flushCache);
            if (wHint != SWT.DEFAULT)
                size.x = wHint;
            if (hHint != SWT.DEFAULT)
                size.y = hHint;
            return size;
        }

        @Override
        protected void layout(Composite composite, boolean flushCache)
        {
            Rectangle client = composite.getClientArea();
            for (Control child : composite.getChildren())
            {
                child.setVisible(child == topControl);
                if (child == topControl)
                    child.setBounds(client);
            }
        }
    }

    private static final class ChecksTablePane
    {
        private static final String SETTINGS_SECTION = "tormozit.validationChecksTable"; //$NON-NLS-1$
        private static final String KEY_COL_ORDER = "columnOrder"; //$NON-NLS-1$
        /** Положение разделителя «список проверок | настройки текущей проверки». */
        private static final String KEY_SASH_WEIGHTS = "sashWeights"; //$NON-NLS-1$

        private static final String KEY_COL_TITLE_WIDTH = "titleWidth"; //$NON-NLS-1$
        private static final String KEY_COL_CATEGORY_WIDTH = "categoryWidth"; //$NON-NLS-1$

        private static final int DEFAULT_TITLE_WIDTH = 420;
        private static final int DEFAULT_CATEGORY_WIDTH = 220;
        private static final int MIN_COLUMN_WIDTH = 40;

        private final ChecksViewerControl control;
        private final TreeViewer treeViewer;
        private final ValidationSearchFilter filter;
        private final Composite stack;
        private final TopControlStack stackLayout;
        private final Composite tableHost;
        private final Table table;
        private final CheckboxTableViewer viewer;
        private final List<CheckRow> rows = new ArrayList<>();

        private final CellLabels labels = new CellLabels();
        private FormTableInteraction interaction;
        private ToolItem toggleItem;
        private ToolItem staleItem;
        private ToolItem recomputeItem;
        private boolean recomputing;
        private final List<IChecksTreeNode> staleSelection = new ArrayList<>();
        private boolean tableMode;
        private boolean syncing;
        private boolean reloadScheduled;

        private ChecksTablePane(ChecksViewerControl control, TreeViewer treeViewer, ValidationSearchFilter filter,
            Composite stack, TopControlStack stackLayout, Composite tableHost, Table table, CheckboxTableViewer viewer)
        {
            this.control = control;
            this.treeViewer = treeViewer;
            this.filter = filter;
            this.stack = stack;
            this.stackLayout = stackLayout;
            this.tableHost = tableHost;
            this.table = table;
            this.viewer = viewer;
        }

        /**
         * @return {@code null}, если вёрстка страницы не та, которую мы знаем —
         * тогда страница просто остаётся штатной (только с деревом).
         */
        static ChecksTablePane install(ChecksViewerControl control, TreeViewer treeViewer,
            ValidationSearchFilter filter, Control pageControl)
        {
            Tree tree = treeViewer.getTree();
            if (tree == null || tree.isDisposed() || !(tree.getParent() instanceof SashForm body))
            {
                return null;
            }

            Control rightPane = null;
            for (Control child : body.getChildren())
            {
                if (child != tree && !(child instanceof Sash))
                {
                    rightPane = child;
                    break;
                }
            }

            int[] weights = savedSashWeights();
            if (weights == null)
                weights = body.getWeights();
            Composite stack = new Composite(body, SWT.NONE);
            TopControlStack stackLayout = new TopControlStack();
            stack.setLayout(stackLayout);
            if (!tree.setParent(stack))
            {
                stack.dispose();
                return null;
            }
            if (rightPane != null)
                stack.moveAbove(rightPane);

            // tableHost с layout(null) + columnHost с TableColumnLayout — раскладка,
            // которую ожидает FormTableInteraction для overlay заголовка колонок.
            Composite tableHost = new Composite(stack, SWT.NONE);
            tableHost.setLayout(null);
            Composite columnHost = new Composite(tableHost, SWT.NONE);
            TableColumnLayout columnLayout = new TableColumnLayout();
            columnHost.setLayout(columnLayout);

            // CheckboxTableViewer, а не TableViewer: пометки строк должен восстанавливать
            // сам JFace по ICheckStateProvider. Иначе любое обновление содержимого
            // (отбор по значению ячейки, сортировка, refresh) пересоздаёт TableItem'ы,
            // и проставленные вручную пометки пропадают, хотя проверки остаются включёнными.
            CheckboxTableViewer viewer = new CheckboxTableViewer(new Table(columnHost, SWT.CHECK
                | SWT.FULL_SELECTION | SWT.MULTI));
            Table table = viewer.getTable();
            table.setHeaderVisible(true);
            ThemeAwareColors.applyGridLines(table);

            ChecksTablePane pane =
                new ChecksTablePane(control, treeViewer, filter, stack, stackLayout, tableHost, table, viewer);
            pane.createColumns(columnLayout);

            stackLayout.topControl = tree;
            stack.layout();
            if (weights != null && weights.length == body.getWeights().length)
                body.setWeights(weights);
            body.layout(true, true);
            body.addDisposeListener(event -> saveSashWeights(body));

            pane.wireListeners();
            pane.installToggle(pageControl);
            pane.installResultControls(pageControl);
            pane.setTableMode(ComfortSettings.isValidationChecksTableMode());
            return pane;
        }

        private void createColumns(TableColumnLayout columnLayout)
        {
            IDialogSettings settings = dialogSettings();

            TableViewerColumn typeColumn = new TableViewerColumn(viewer, SWT.NONE);
            typeColumn.getColumn().setToolTipText("Тип проблемы"); //$NON-NLS-1$
            typeColumn.setLabelProvider(labels.forType());
            FormTableInteraction.applyCheckIconColumn(typeColumn.getColumn(), columnLayout);

            TableViewerColumn severityColumn = new TableViewerColumn(viewer, SWT.NONE);
            severityColumn.getColumn().setToolTipText("Критичность"); //$NON-NLS-1$
            severityColumn.setLabelProvider(labels.forSeverity());
            FormTableInteraction.applyIconColumn(severityColumn.getColumn(), columnLayout);

            TableColumn titleColumn = addTextColumn(columnLayout, settings, "Проверка", labels.forTitle(), //$NON-NLS-1$
                KEY_COL_TITLE_WIDTH, DEFAULT_TITLE_WIDTH);
            TableColumn categoryColumn = addTextColumn(columnLayout, settings, "Раздел", //$NON-NLS-1$
                labels.forCategory(), KEY_COL_CATEGORY_WIDTH, DEFAULT_CATEGORY_WIDTH);

            TableViewerColumn staleColumn = new TableViewerColumn(viewer, SWT.CENTER);
            staleColumn.getColumn().setText("Результаты неактуальны");
            staleColumn.getColumn().setToolTipText(TooltipText.wrap(table,
                "Проверка добавлена или обновлена; результаты ожидают перепроверки всего проекта"
                    + Global.pluginSignForTooltip()));
            columnLayout.setColumnData(staleColumn.getColumn(), new ColumnPixelData(FormTableColumnState.readWidth(settings, "staleWidth", 190, MIN_COLUMN_WIDTH), true, true));
            staleColumn.getColumn().addListener(SWT.Resize,
                event -> settings.put("staleWidth", staleColumn.getColumn().getWidth()));
            staleColumn.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return element instanceof CheckRow row && row.settings != null
                        ? (filter.results.isStale(row.settings) ? "☑" : "☐") : "";
                }
            });

            viewer.setContentProvider(ArrayContentProvider.getInstance());
            viewer.setCheckStateProvider(new ICheckStateProvider()
            {
                @Override
                public boolean isChecked(Object element)
                {
                    return element instanceof CheckRow row && row.settings != null && row.settings.isEnabled();
                }

                @Override
                public boolean isGrayed(Object element)
                {
                    return element instanceof CheckRow row && row.settings == null;
                }
            });
            viewer.setInput(rows);

            interaction = new FormTableInteraction(table, viewer,
                (item, col) -> resultCellText(item != null ? item.getData() : null, col));
            interaction.setFilterTextResolver((element, column) -> column == 4
                ? resultCellText(element, column) : cellFilterText(element, column));
            interaction.setOwnerDrawColumns(titleColumn, categoryColumn);
            String savedOrder = settings.get(KEY_COL_ORDER);
            if (savedOrder != null && savedOrder.split(",").length == 4)
                settings.put(KEY_COL_ORDER, savedOrder + ",4");
            FormTableColumnState.loadOrder(settings, KEY_COL_ORDER, table);
            boolean hasSavedWidths = settings.get(KEY_COL_TITLE_WIDTH) != null
                || settings.get(KEY_COL_CATEGORY_WIDTH) != null;
            interaction.install(hasSavedWidths);
            interaction.enableHeaderSort(settings);
            installSeverityMenu();
            registerCheckReferencesMenu(control, table, () ->
                viewer.getStructuredSelection().getFirstElement() instanceof CheckRow row ? row.node.getValue() : null);
        }

        /**
         * Пункт контекстного меню «Установить критичность» — применяет выбранную
         * критичность сразу ко всем отмеченным строкам таблицы (issue 467).
         *
         * <p>Меню создаём заранее (до первого показа): штатный
         * {@code FormTableInteraction.ensureCopyMenu()} добавляет «Копировать» и
         * пересборщик пунктов отбора в уже существующее меню таблицы, если оно
         * есть, — своих пунктов не трогает.
         */
        private void installSeverityMenu()
        {
            Menu menu = new Menu(table);
            table.setMenu(menu);

            MenuItem severityItem = new MenuItem(menu, SWT.CASCADE);
            severityItem.setText("Установить критичность"); //$NON-NLS-1$
            Menu severityMenu = new Menu(severityItem);
            severityItem.setMenu(severityMenu);
            for (IssueSeverity severity : IssueSeverity.values())
            {
                MenuItem item = new MenuItem(severityMenu, SWT.PUSH);
                item.setText(localizedSeverity(severity));
                item.setImage(severityImage(severity));
                item.addListener(SWT.Selection, event -> applySeverityToSelection(severity));
            }
            new MenuItem(menu, SWT.SEPARATOR);
            menu.addListener(SWT.Show,
                event -> severityItem.setEnabled(viewer.getStructuredSelection().toList().stream()
                    .anyMatch(element -> element instanceof CheckRow row && row.settings != null)));
        }

        /** Применяет критичность ко всем проверкам из текущего выделения строк таблицы. */
        private void applySeverityToSelection(IssueSeverity severity)
        {
            IStructuredSelection selection = viewer.getStructuredSelection();
            if (selection.isEmpty())
                return;
            for (Object element : selection.toList())
            {
                if (element instanceof CheckRow row && row.settings != null)
                    row.settings.setSeverity(severity);
            }
            // Как и штатный список критичности в панели справа (см. javadoc
            // класса, lambda severity-комбо): просто refresh, без setDirty —
            // штатный код тоже его не выставляет при смене критичности.
            treeViewer.refresh();
            viewer.refresh();
        }

        private TableColumn addTextColumn(TableColumnLayout columnLayout, IDialogSettings settings, String title,
            IStyledLabelProvider labelProvider, String widthKey, int defaultWidth)
        {
            TableViewerColumn column = new TableViewerColumn(viewer, SWT.NONE);
            column.getColumn().setText(title);
            // Только SelectionAwareStyledCellLabelProvider: у штатного
            // DelegatingStyledCellLabelProvider нет способа передать COLORS_ON_SELECTION,
            // и подсветка вхождений фильтра пропадала бы на выделенной строке.
            column.setLabelProvider(new SelectionAwareStyledCellLabelProvider(labelProvider));
            columnLayout.setColumnData(column.getColumn(), new ColumnPixelData(
                FormTableColumnState.readWidth(settings, widthKey, defaultWidth, MIN_COLUMN_WIDTH), true, true));
            return column.getColumn();
        }

        private void wireListeners()
        {
            table.addListener(SWT.Selection, event ->
            {
                if (event.detail == SWT.CHECK)
                    toggleCheck(event.item);
                else
                {
                    // Синхронизация с деревом пересобирает панель параметров
                    // текущей проверки (issue 401) — тяжёлая работа на UI-потоке.
                    // Выполненная прямо в обработчике SWT.Selection, она заслоняет
                    // собой перерисовку подсветки строки: нативное выделение уже
                    // выставлено, но закрашивается только после того, как этот
                    // обработчик отработает целиком (issue 467, «медленно
                    // обновляется подсветка текущей строки»). asyncExec отдаёт
                    // управление в цикл событий — подсветка успевает
                    // перерисоваться до начала тяжёлой синхронизации.
                    table.getDisplay().asyncExec(this::syncSelectionToTree);
                }
            });
            // JFace сообщает и о выборе мышью/клавиатурой, и о выборе через
            // FormTableInteraction. Сохранить до отложенной синхронизации с деревом.
            viewer.addSelectionChangedListener(event ->
            {
                if (viewer.getStructuredSelection().getFirstElement() instanceof CheckRow row)
                    ChecksSelectionMemory.remember(control, row.node);
            });
            treeViewer.addSelectionChangedListener(event -> syncSelectionFromTree());

            // Смена критичности выпадающим списком справа меняет иконку строки.
            Object selectedCheck = Global.invoke(control, "getSelectedCheckObjects"); //$NON-NLS-1$
            if (selectedCheck instanceof IObservable observable)
                observable.addChangeListener(event -> refreshRows());

            filter.addTreeRefreshListener(this::scheduleReload);

            table.addDisposeListener(event -> saveColumnLayout());
        }

        /**
         * Пометка проверки переключается штатным {@code ChecksTreeViewer.setItemChecked}
         * — тем же кодом, что и клик в дереве: он ставит {@code ICheckSettings.setEnabled}
         * всем проверкам узла и помечает страницу изменённой.
         */
        private void toggleCheck(Widget item)
        {
            if (!(item instanceof TableItem tableItem) || !(tableItem.getData() instanceof CheckRow row))
                return;
            if (row.settings == null)
            {
                tableItem.setChecked(false);
                return;
            }
            Global.invoke(treeViewer, "setItemChecked", row.node, Boolean.valueOf(tableItem.getChecked())); //$NON-NLS-1$
            // При отборе «только включённые»/«только выключенные» строка после
            // переключения перестаёт проходить отбор — тогда пересобираем состав,
            // иначе достаточно перерисовать (пометка уже стоит).
            filter.invalidate();
            if (!filter.accepts(treeViewer, row.node))
                reload();
        }

        private void syncSelectionToTree()
        {
            if (table.isDisposed() || syncing || !tableMode)
                return;
            List<IChecksTreeNode> selected = new ArrayList<>();
            for (Object element : viewer.getStructuredSelection().toList())
                if (element instanceof CheckRow row)
                    selected.add(row.node);
            if (selected.isEmpty())
                return;
            syncing = true;
            try
            {
                // Без раскрытия категории у проверки нет TreeItem, setSelection
                // не находит элемент и выделение остаётся пустым — тогда панель
                // параметров справа (она следует за выбором дерева) не обновляется.
                for (IChecksTreeNode node : selected)
                    expandAncestors(treeViewer, node);
                treeViewer.setSelection(new StructuredSelection(selected), true);
            }
            finally
            {
                syncing = false;
            }
        }

        private void syncSelectionFromTree()
        {
            // В режиме дерева искать строку незачем: при включении табличного
            // режима состав пересобирается и выделение проставляется в reload().
            if (syncing || !tableMode || table.isDisposed())
                return;
            List<?> selected = treeViewer.getStructuredSelection().toList();
            List<CheckRow> targets = new ArrayList<>();
            for (CheckRow row : rows)
            {
                if (selected.contains(row.node))
                    targets.add(row);
            }
            if (targets.isEmpty())
                return;
            syncing = true;
            try
            {
                viewer.setSelection(new StructuredSelection(targets), true);
                if (interaction != null)
                    interaction.revealSelection();
            }
            finally
            {
                syncing = false;
            }
        }

        /** Кнопка табличного режима — в штатном тулбаре над списком (справа от поля поиска). */
        private void installToggle(Control pageControl)
        {
            ToolBar toolBar = pageControl != null ? findToolBar(pageControl) : null;
            if (toolBar == null || toolBar.isDisposed())
            {
                return;
            }
            ToolItem item = new ToolItem(toolBar, SWT.CHECK);
            item.setImage(tableModeIcon(toolBar.getDisplay()));
            item.setToolTipText(TooltipText.wrap(toolBar,
                "Табличный режим: проверки плоским списком с колонками «Тип», «Критичность» и «Раздел»" //$NON-NLS-1$
                    + Global.pluginSignForTooltip()));
            item.addListener(SWT.Selection, event ->
            {
                applyMode(item.getSelection());
                ComfortSettings.setValidationChecksTableMode(item.getSelection());
            });
            requestToolBarLayout(toolBar);
            toggleItem = item;
        }

        private String resultCellText(Object element, int column)
        {
            if (column == 4)
                return element instanceof CheckRow row && row.settings != null
                    ? (filter.results.isStale(row.settings) ? "Да" : "Нет") : "";
            return cellText(element, column);
        }

        private void installResultControls(Control pageControl)
        {
            ToolBar bar = pageControl != null ? findToolBar(pageControl) : null;
            if (bar == null || bar.isDisposed())
                return;
            staleItem = new ToolItem(bar, SWT.CHECK);
            staleItem.setToolTipText(TooltipText.wrap(bar,
                "Показать только проверки с пометкой «Результаты неактуальны»"
                    + Global.pluginSignForTooltip()));
            staleItem.addListener(SWT.Selection, event ->
            {
                if (staleItem.getSelection())
                {
                    staleSelection.clear();
                    if (tableMode)
                        for (Object element : viewer.getStructuredSelection().toList())
                            if (element instanceof CheckRow row)
                                staleSelection.add(row.node);
                    if (!tableMode)
                        for (Object element : treeViewer.getStructuredSelection().toList())
                            if (element instanceof IChecksTreeNode node)
                                staleSelection.add(node);
                }
                filter.results.onlyStale = staleItem.getSelection();
                treeViewer.refresh();
                reload();
                if (!filter.results.onlyStale && !staleSelection.isEmpty())
                {
                    for (IChecksTreeNode node : staleSelection)
                        expandAncestors(treeViewer, node);
                    treeViewer.setSelection(new StructuredSelection(staleSelection), true);
                    restoreSelection(staleSelection);
                }
            });
            recomputeItem = new ToolItem(bar, SWT.PUSH);
            recomputeItem.setImage(ComfortCheckRecompute.icon());
            recomputeItem.setToolTipText(TooltipText.wrap(bar,
                "Запустить проверки всего проекта только выбранными проверками. "
                    + "Флажок «Только в редакторах» не действует" + Global.pluginSignForTooltip()));
            recomputeItem.addListener(SWT.Selection, event -> recomputeSelection());
            installRecomputeMenu(table);
            installRecomputeMenu(treeViewer.getTree());
            viewer.addSelectionChangedListener(event -> updateResultActions());
            treeViewer.addSelectionChangedListener(event -> updateResultActions());
            updateResultActions();
            // Состояние может измениться при открытии другого проекта/другой страницы.
            Runnable poll = new Runnable()
            {
                @Override
                public void run()
                {
                    if (table.isDisposed())
                        return;
                    if (filter.results.refresh())
                    {
                        treeViewer.refresh();
                        reload();
                    }
                    table.getDisplay().timerExec(1000, this);
                }
            };
            table.getDisplay().timerExec(1000, poll);
        }

        private void installRecomputeMenu(Control widget)
        {
            widget.setData(RECOMPUTE_MENU_KEY, this);
            if (widget.getMenu() == null)
                widget.setMenu(new Menu(widget));
        }

        /** EDT пересоздаёт контекстное меню; дополняем актуальный экземпляр при каждом показе. */
        private void patchRecomputeMenu(Menu menu)
        {
            MenuItem item = null;
            for (MenuItem candidate : menu.getItems())
                if (Boolean.TRUE.equals(candidate.getData(RECOMPUTE_MENU_KEY)))
                    item = candidate;
            if (item == null)
            {
                item = new MenuItem(menu, SWT.PUSH);
                item.setData(RECOMPUTE_MENU_KEY, Boolean.TRUE);
                item.setText("Запустить проверки");
                item.setImage(ComfortCheckRecompute.icon());
                ComfortSubmenuHelper.setMenuItemTooltip(item,
                    "Запустить проверки всего проекта только выбранными проверками. "
                        + "Флажок «Только в редакторах» не действует");
                item.addListener(SWT.Selection, event -> recomputeSelection());
            }
            Set<CheckUid> selected = selectedChecks();
            item.setEnabled(!recomputing && !selected.isEmpty() && filter.results.project != null);
        }

        private Set<CheckUid> selectedChecks()
        {
            Set<CheckUid> checks = new java.util.LinkedHashSet<>();
            IStructuredSelection selection = tableMode ? viewer.getStructuredSelection()
                : treeViewer.getStructuredSelection();
            for (Object element : selection.toList())
            {
                ICheckSettings settings = element instanceof CheckRow row ? row.settings
                    : ValidationSearchFilter.settingsOf(element);
                if (settings != null)
                    checks.add(settings.getId());
            }
            return checks;
        }

        private void updateResultActions()
        {
            if (staleItem != null && !staleItem.isDisposed())
            {
                ICheckRepository repository = control.getChecksViewerProvider().getCheckRepository();
                IProject project = filter.results.project;
                long count = project != null ? repository.getCheckUids().entrySet().stream()
                    .filter(entry -> project.equals(entry.getKey().getWorkspaceProject()))
                    .flatMap(entry -> entry.getValue().stream())
                    .filter(uid -> filter.results.flags.containsKey(CheckResultState.key(uid))).count() : 0;
                staleItem.setText("Только неактуальные (" + count + ")");
                staleItem.getParent().requestLayout();
            }
            if (recomputeItem != null && !recomputeItem.isDisposed())
                recomputeItem.setEnabled(!recomputing && !selectedChecks().isEmpty()
                    && filter.results.project != null);
        }

        private void recomputeSelection()
        {
            Set<CheckUid> selected = selectedChecks();
            IProject project = filter.results.project;
            if (recomputing || selected.isEmpty() || project == null || !project.isAccessible())
                return;
            var scheduler = Global.getOsgiService(com.e1c.g5.v8.dt.check.ICheckScheduler.class);
            var provider = Global.getOsgiService(com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider.class);
            var manager = provider != null ? provider.get(project) : null;
            if (scheduler == null || manager == null)
            {
                org.eclipse.jface.dialogs.MessageDialog.openError(table.getShell(), "Запустить проверки",
                    "Планировщик проверок недоступен для проекта.");
                return;
            }
            ICheckRepository repository = control.getChecksViewerProvider().getCheckRepository();
            for (CheckUid uid : selected)
            {
                String id = uid.getCheckId();
                Set<CheckUid> resolved = id == null || id.isBlank() ? Set.of() : repository.toUid(id, project);
                // Контексты принимают коды, поэтому каждый код должен охватывать только выбранные SU.
                if (!resolved.contains(uid) || !selected.containsAll(resolved))
                {
                    org.eclipse.jface.dialogs.MessageDialog.openError(table.getShell(), "Запустить проверки",
                        "Не удалось определить код выбранной проверки: " + uid.getCheckId());
                    return;
                }
            }
            for (CheckUid uid : selected)
            {
                ICheckSettings settings = repository.getSettings(uid, project);
                if (settings == null || !settings.isEnabled())
                {
                    org.eclipse.jface.dialogs.MessageDialog.openInformation(table.getShell(), "Запустить проверки",
                        "Для перепроверки включите выбранные проверки и примените настройки проекта.");
                    return;
                }
            }
            filter.results.refresh();
            Map<String, String> tokens = new java.util.HashMap<>();
            for (CheckUid uid : selected)
            {
                String key = CheckResultState.key(uid);
                if (filter.results.flags.containsKey(key))
                    tokens.put(key, filter.results.flags.get(key));
            }
            recomputing = true;
            updateResultActions();
            MassiveChecksExemptionHook.openManualWindow(project);
            MassiveChecksExemptionHook.openAllModulesWindow(project);
            Display display = table.getDisplay();
            org.eclipse.core.runtime.jobs.Job.create("Перепроверка выбранных проверок: " + project.getName(), monitor ->
            {
                try
                {
                    var notifyCompletion = ComfortCheckRecompute.selectedProjectCompletion(project, selected);
                    ComfortCheckRecompute.scheduleSelectedProjectChecks(project, selected, repository, scheduler, manager, monitor);
                    long deadline = System.currentTimeMillis() + 60 * 60_000L;
                    boolean completed = false;
                    long endMs = 0;
                    while (!monitor.isCanceled() && System.currentTimeMillis() < deadline)
                    {
                        MassiveChecksExemptionHook.openManualWindow(project);
                        MassiveChecksExemptionHook.openAllModulesWindow(project);
                        if (!manager.waitAllComputations(1000))
                            continue;
                        endMs = System.currentTimeMillis();
                        Thread.sleep(3000);
                        if (manager.isIdle())
                        {
                            completed = !monitor.isCanceled();
                            break;
                        }
                    }
                    if (!completed)
                    {
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    }
                    filter.results.complete(tokens);
                    if (!monitor.isCanceled())
                        notifyCompletion.accept(endMs);
                    return org.eclipse.core.runtime.Status.OK_STATUS;
                }
                catch (org.eclipse.core.runtime.OperationCanceledException error)
                {
                    return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                }
                catch (InterruptedException error)
                {
                    Thread.currentThread().interrupt();
                    return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                }
                catch (Exception error)
                {
                    return new org.eclipse.core.runtime.Status(org.eclipse.core.runtime.IStatus.ERROR,
                        "tormozit.comfort", "Не удалось завершить перепроверку выбранных проверок", error);
                }
                finally
                {
                    MassiveChecksExemptionHook.closeAllModulesWindow(project);
                    if (!display.isDisposed())
                        display.asyncExec(() ->
                    {
                        recomputing = false;
                        if (!table.isDisposed())
                        {
                            treeViewer.refresh();
                            reload();
                            updateResultActions();
                        }
                    });
                }
            }).schedule();
        }

        /**
         * Тулбар и поле фильтра лежат в одной строке, и на момент патча страница
         * ещё не разложена — в логе все её родители нулевого размера. Раскладку
         * поэтому только ЗАПРАШИВАЕМ: SWT выполнит её сам в общем проходе, когда
         * размеры уже настоящие.
         *
         * <p>Ручной {@code layout(true, true)} вверх по родителям (и тем более
         * {@code pack()}) здесь вредит: выполненный при нулевых размерах, он
         * ломал раскладку строки — тулбар со всеми кнопками временами пропадал
         * целиком.
         */
        private static void requestToolBarLayout(ToolBar toolBar)
        {
            toolBar.requestLayout();
        }

        private static ToolBar findToolBar(Control control)
        {
            if (control instanceof ToolBar toolBar)
                return toolBar;
            if (control instanceof Composite composite)
            {
                for (Control child : composite.getChildren())
                {
                    ToolBar found = findToolBar(child);
                    if (found != null)
                        return found;
                }
            }
            return null;
        }

        void openColumn(CheckColumnFilter requested)
        {
            setTableMode(true);
            ComfortSettings.setValidationChecksTableMode(true);
            interaction.applyColumnFilterValue(requested.column(), requested.value());
            if (viewer.getStructuredSelection().isEmpty() && viewer.getElementAt(0) != null)
                viewer.setSelection(new StructuredSelection(viewer.getElementAt(0)), true);
            // Программный выбор не посылает SWT.Selection, который обычно
            // переносит текущую строку в дерево EDT и обновляет правую панель.
            syncSelectionToTree();
        }

        void setTableMode(boolean value)
        {
            applyMode(value);
            if (toggleItem != null && !toggleItem.isDisposed())
                toggleItem.setSelection(value);
        }

        private void applyMode(boolean value)
        {
            if (stack.isDisposed())
                return;
            if (tableMode && !value)
                syncSelectionToTree();
            tableMode = value;
            if (value)
            {
                reload();
                syncSelectionFromTree();
            }
            stackLayout.topControl = value ? tableHost : treeViewer.getTree();
            stack.layout();
            updateResultActions();
        }

        /**
         * Пересборка после того, как дерево закончит свой пересчёт: сигнал приходит
         * из {@code ViewerFilter.filter()}, то есть в середине {@code refresh}
         * дерева — обновлять таблицу прямо там нельзя. Флаг гасит пачку сигналов
         * от одного {@code refresh} (фильтр вызывается на каждом уровне).
         */
        private void scheduleReload()
        {
            if (reloadScheduled || table.isDisposed() || !tableMode)
                return;
            reloadScheduled = true;
            table.getDisplay().asyncExec(() ->
            {
                reloadScheduled = false;
                if (!table.isDisposed() && tableMode)
                    reload();
            });
        }

        /**
         * Пересобирает строки по тем же правилам, по которым отбирается дерево.
         *
         * <p>Строки — новые объекты {@link CheckRow} (см. {@link #collect}), поэтому
         * штатное сохранение выделения у {@link CheckboxTableViewer} (оно ищет
         * прежние элементы по {@code equals}/identity) не срабатывает — выделение
         * пропадало бы при любом пересчёте, в т.ч. после группового «Установить
         * критичность» (issue 467: тот же {@code refresh()} дерева, что обновляет
         * иконки в нём, попутно взводит {@link #scheduleReload} через
         * {@link ValidationSearchFilter#addTreeRefreshListener}). Восстанавливаем
         * выделение по узлам дерева ({@link IChecksTreeNode} — стабильные объекты,
         * см. {@link #syncSelectionToTree}), а не по прежним {@code CheckRow}.
         *
         * <p>Если ни одна из прежде выделенных строк не сохранилась (например, они
         * перестали проходить отбор), выделение подтягиваем от дерева — как раньше.
         */
        void reload()
        {
            if (table.isDisposed() || !(treeViewer.getContentProvider() instanceof ITreeContentProvider tcp))
                return;
            filter.invalidate();
            List<IChecksTreeNode> selectedNodes = new ArrayList<>();
            for (Object element : viewer.getStructuredSelection().toList())
            {
                if (element instanceof CheckRow row)
                    selectedNodes.add(row.node);
            }
            rows.clear();
            for (Object root : tcp.getElements(treeViewer.getInput()))
                collect(tcp, root, null);
            labels.setMatcher(filter.currentMatcher());
            updateResultActions();
            viewer.refresh();
            if (!restoreSelection(selectedNodes))
                syncSelectionFromTree();
        }

        /** @return {@code true}, если хотя бы одна из строк с этими узлами дерева нашлась среди новых {@link #rows}. */
        private boolean restoreSelection(List<IChecksTreeNode> nodes)
        {
            if (nodes.isEmpty() || table.isDisposed())
                return false;
            List<CheckRow> matched = new ArrayList<>();
            for (CheckRow row : rows)
            {
                if (nodes.contains(row.node))
                    matched.add(row);
            }
            if (matched.isEmpty())
                return false;
            viewer.setSelection(new StructuredSelection(matched), true);
            if (interaction != null)
                interaction.revealSelection();
            return true;
        }

        /** Обновляет уже собранные строки (значки, пометки), не пересобирая состав. */
        private void refreshRows()
        {
            if (table.isDisposed() || !tableMode)
                return;
            viewer.refresh();
        }

        private void collect(ITreeContentProvider tcp, Object element, String categoryTitle)
        {
            if (element instanceof IChecksTreeNode node && node.getValue() instanceof InternalBslChecks.Entry entry
                && entry.code != null)
            {
                if (filter.accepts(treeViewer, element))
                    rows.add(new CheckRow(node, null, categoryTitle));
                return;
            }
            ICheckSettings settings = ValidationSearchFilter.settingsOf(element);
            if (settings != null)
            {
                if (element instanceof IChecksTreeNode node && filter.accepts(treeViewer, element))
                    rows.add(new CheckRow(node, settings, categoryTitle));
                return;
            }
            String title = ValidationSearchFilter.titleOf(element);
            for (Object child : tcp.getChildren(element))
                collect(tcp, child, title != null ? title : categoryTitle);
        }


        private void saveColumnLayout()
        {
            if (table.isDisposed())
                return;
            IDialogSettings settings = dialogSettings();
            FormTableColumnState.saveOrder(settings, KEY_COL_ORDER, table);
            String[] widthKeys = {KEY_COL_TITLE_WIDTH, KEY_COL_CATEGORY_WIDTH};
            TableColumn[] columns = table.getColumns();
            for (int i = 0; i < widthKeys.length; i++)
            {
                int index = ICON_COLUMN_COUNT + i;
                if (index < columns.length)
                    settings.put(widthKeys[i], columns[index].getWidth());
            }
        }

        /**
         * Штатный флажок включает и IssueType.ERROR, и MarkerSeverity.ERRORS.
         * BmAwareResourceValidatorListener преобразует BSL Severity.ERROR в ERRORS;
         * WARNING/INFO сюда не относятся. Коды с ERROR,WARNING могут выдавать оба вида.
         */
        private static String cellFilterText(Object element, int column)
        {
            if (column == 0 && element instanceof CheckRow row
                && row.node.getValue() instanceof InternalBslChecks.Entry entry && entry.canReportError())
                return localizedType(IssueType.ERROR);
            return cellText(element, column);
        }

        static String cellText(Object element, int column)
        {
            if (!(element instanceof CheckRow row))
                return ""; //$NON-NLS-1$
            return switch (column)
            {
                case 0 -> row.settings != null ? localizedType(row.settings.getType()) : ""; //$NON-NLS-1$
                case 1 -> row.settings != null ? localizedSeverity(row.settings.getSeverity()) : ""; //$NON-NLS-1$
                case 2 -> row.title();
                case 3 -> row.category != null ? row.category : ""; //$NON-NLS-1$
                default -> ""; //$NON-NLS-1$
            };
        }

        /**
         * Положение разделителя между списком проверок и панелью настроек
         * текущей проверки — между открытиями окна «Параметры» и между запусками
         * EDT (issue 401). Штатно оно каждый раз возвращается к исходному, хотя
         * удобная ширина панели настроек у каждого своя.
         *
         * @return {@code null}, если сохранённого положения нет или оно испорчено —
         * тогда остаётся штатное
         */
        private static int[] savedSashWeights()
        {
            String value = dialogSettings().get(KEY_SASH_WEIGHTS);
            if (value == null || value.isBlank())
                return null;
            String[] parts = value.split(","); //$NON-NLS-1$
            int[] weights = new int[parts.length];
            for (int i = 0; i < parts.length; i++)
            {
                try
                {
                    weights[i] = Integer.parseInt(parts[i].trim());
                }
                catch (NumberFormatException e)
                {
                    return null;
                }
                if (weights[i] <= 0)
                    return null;
            }
            return weights;
        }

        private static void saveSashWeights(SashForm body)
        {
            if (body.isDisposed())
                return;
            int[] weights = body.getWeights();
            if (weights == null || weights.length == 0)
                return;
            StringBuilder value = new StringBuilder();
            for (int i = 0; i < weights.length; i++)
            {
                if (i > 0)
                    value.append(',');
                value.append(weights[i]);
            }
            dialogSettings().put(KEY_SASH_WEIGHTS, value.toString());
        }

        private static IDialogSettings dialogSettings()
        {
            IDialogSettings root = Activator.getDefault().getDialogSettings();
            IDialogSettings section = root.getSection(SETTINGS_SECTION);
            return section != null ? section : root.addNewSection(SETTINGS_SECTION);
        }

        /** Строка таблицы: узел дерева и его данные, вычисленные один раз при сборке. */
        private static final class CheckRow
        {
            final IChecksTreeNode node;
            final ICheckSettings settings;
            final String category;

            CheckRow(IChecksTreeNode node, ICheckSettings settings, String category)
            {
                this.node = node;
                this.settings = settings;
                this.category = category;
            }

            String title()
            {
                String title = node.getValue().getTitle();
                return title != null ? title : ""; //$NON-NLS-1$
            }
        }

        /** Провайдеры ячеек: иконки типа/критичности и текст с подсветкой вхождений фильтра. */
        private final class CellLabels
        {
            private SmartMatcher matcher = new SmartMatcher(""); //$NON-NLS-1$

            void setMatcher(SmartMatcher value)
            {
                matcher = value;
            }

            CellLabelProvider forType()
            {
                return new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        return ""; //$NON-NLS-1$
                    }

                    @Override
                    public Image getImage(Object element)
                    {
                        if (!(element instanceof CheckRow row))
                            return null;
                        return row.settings != null ? typeImage(table.getDisplay(), row.settings.getType())
                            : InternalBslChecks.image(row.node);
                    }

                    @Override
                    public String getToolTipText(Object element)
                    {
                        return element instanceof CheckRow row && row.settings != null ? localizedType(row.settings.getType()) : null;
                    }
                };
            }

            CellLabelProvider forSeverity()
            {
                return new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        return ""; //$NON-NLS-1$
                    }

                    @Override
                    public Image getImage(Object element)
                    {
                        return element instanceof CheckRow row && row.settings != null ? severityImage(row.settings.getSeverity()) : null;
                    }

                    @Override
                    public String getToolTipText(Object element)
                    {
                        return element instanceof CheckRow row && row.settings != null ? localizedSeverity(row.settings.getSeverity()) : null;
                    }
                };
            }


            IStyledLabelProvider forTitle()
            {
                return styled(CheckRow::title);
            }

            IStyledLabelProvider forCategory()
            {
                return styled(row -> row.category != null ? row.category : ""); //$NON-NLS-1$
            }

            private IStyledLabelProvider styled(Function<CheckRow, String> text)
            {
                return new StyledTextLabelProvider(text);
            }

            private final class StyledTextLabelProvider extends LabelProvider implements IStyledLabelProvider
            {
                private final Function<CheckRow, String> text;

                StyledTextLabelProvider(Function<CheckRow, String> text)
                {
                    this.text = text;
                }

                @Override
                public StyledString getStyledText(Object element)
                {
                    if (!(element instanceof CheckRow row))
                        return new StyledString();
                    String value = text.apply(row);
                    StyledString styled = new StyledString(value != null ? value : ""); //$NON-NLS-1$
                    if (!matcher.isEmpty && value != null)
                        SmartMatchHighlight.applyRanges(styled, matcher.getHighlightRanges(value), table);
                    return styled;
                }
            }
        }
    }

    /**
     * Снимок состояния переключателей отбора штатного {@code CheckFilter}
     * (неэкспортированный {@code internal.ui.validation}, поэтому только через
     * {@link Global#invoke}; сами геттеры публичны и принимают экспортированные
     * {@link IssueSeverity}/{@link IssueType}).
     *
     * <p>Снимается один раз на пересчёт дерева, дальше {@link #accepts} работает
     * на массивах — рефлексии на каждый узел нет. При неудаче рефлексии флаг
     * считается разрешающим: сломанная разведка не должна прятать проверки.
     */
    private static final class CheckFilterState
    {
        static final CheckFilterState PASS_ALL = new CheckFilterState(null, null, true, true, true, true);

        private final boolean[] severity;
        private final boolean[] type;
        private final boolean showDefault;
        private final boolean showChanged;
        private final boolean showEnabled;
        private final boolean showDisabled;

        private CheckFilterState(boolean[] severity, boolean[] type, boolean showDefault, boolean showChanged,
            boolean showEnabled, boolean showDisabled)
        {
            this.severity = severity;
            this.type = type;
            this.showDefault = showDefault;
            this.showChanged = showChanged;
            this.showEnabled = showEnabled;
            this.showDisabled = showDisabled;
        }

        static CheckFilterState read(Object checkFilter)
        {
            if (checkFilter == null)
                return PASS_ALL;

            boolean[] severity = new boolean[IssueSeverity.values().length];
            for (IssueSeverity value : IssueSeverity.values())
                severity[value.ordinal()] = flag(checkFilter, "isSeverityEnabled", value); //$NON-NLS-1$

            boolean[] type = new boolean[IssueType.values().length];
            for (IssueType value : IssueType.values())
                type[value.ordinal()] = flag(checkFilter, "isTypeEnabled", value); //$NON-NLS-1$

            return new CheckFilterState(severity, type,
                flag(checkFilter, "isShowDefault"), //$NON-NLS-1$
                flag(checkFilter, "isShowChanged"), //$NON-NLS-1$
                flag(checkFilter, "isShowEnabled"), //$NON-NLS-1$
                flag(checkFilter, "isShowDisabled")); //$NON-NLS-1$
        }

        private static boolean flag(Object target, String method, Object... args)
        {
            Object result = Global.invoke(target, method, args);
            return !(result instanceof Boolean value) || value.booleanValue();
        }

        boolean accepts(ICheckSettings settings)
        {
            IssueSeverity checkSeverity = settings.getSeverity();
            if (severity != null && checkSeverity != null && !severity[checkSeverity.ordinal()])
                return false;
            IssueType checkType = settings.getType();
            if (type != null && checkType != null && !type[checkType.ordinal()])
                return false;
            if (!(settings.isDefault() ? showDefault : showChanged))
                return false;
            return settings.isEnabled() ? showEnabled : showDisabled;
        }

        @Override
        public boolean equals(Object obj)
        {
            return obj instanceof CheckFilterState other
                && Arrays.equals(severity, other.severity)
                && Arrays.equals(type, other.type)
                && showDefault == other.showDefault
                && showChanged == other.showChanged
                && showEnabled == other.showEnabled
                && showDisabled == other.showDisabled;
        }

        @Override
        public int hashCode()
        {
            return Arrays.hashCode(severity) * 31 + Arrays.hashCode(type);
        }

        @Override
        public String toString()
        {
            return "severity=" + Arrays.toString(severity) + ", type=" + Arrays.toString(type) //$NON-NLS-1$ //$NON-NLS-2$
                + ", default=" + showDefault + ", changed=" + showChanged //$NON-NLS-1$ //$NON-NLS-2$
                + ", enabled=" + showEnabled + ", disabled=" + showDisabled; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static final class Debug
    {
        private static final String TAG = "ValidationChecksFilter"; //$NON-NLS-1$

        private Debug() {}

        static void log(String msg)
        {
            if (Global.isLogEnabled())
                Global.log(TAG, msg);
        }
    }
}
