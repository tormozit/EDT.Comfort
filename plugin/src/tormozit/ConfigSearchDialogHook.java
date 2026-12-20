package tormozit;

import java.lang.instrument.ClassFileTransformer;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.core.databinding.Binding;
import org.eclipse.core.databinding.DataBindingContext;
import org.eclipse.core.databinding.UpdateValueStrategy;
import org.eclipse.core.databinding.conversion.IConverter;
import org.eclipse.core.databinding.validation.IValidator;
import org.eclipse.core.databinding.validation.ValidationStatus;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.egit.core.RepositoryUtil;
import org.eclipse.egit.core.project.RepositoryMapping;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.databinding.swt.ISWTObservableValue;
import org.eclipse.search.ui.ISearchQuery;
import org.eclipse.search.ui.NewSearchUI;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider;
import com._1c.g5.v8.dt.md.IExternalPropertyManagerRegistry;
import com._1c.g5.v8.dt.metadata.IExternalPropertyManager;
import com._1c.g5.v8.dt.search.core.ISearchResultCollector;
import com._1c.g5.v8.dt.search.core.Match;
import com._1c.g5.v8.dt.search.core.SearchFor;
import com._1c.g5.v8.dt.search.core.SearchIn;
import com._1c.g5.v8.dt.search.core.TextSearchScopeSettings;
import com._1c.g5.v8.dt.search.core.text.TextSearchFileMatch;
import com._1c.g5.v8.dt.search.core.text.TextSearchModelMatch;
import com.google.inject.Injector;

public class ConfigSearchDialogHook implements IStartup
{
    private static final String SETTINGS_SECTION = "TormozitConfigurationSearchSettings";
    private static final Map<ISearchQuery, BslOccurrenceContextResolver.Sought> PLATFORM_MEMBER_QUERIES =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final String KEY_WHOLE_WORD = "wholeWord";
    private static final String KEY_REGULAR_EXPRESSION = "regularExpression";
    private static final String KEY_SHELL_WIDTH = "shell.width";
    private static final String KEY_SHELL_HEIGHT = "shell.height";
    private static final String KEY_PROJECTS_TABLE_WIDTH = "projectsTable.width";
    private static final String KEY_PROJECTS_TABLE_HEIGHT = "projectsTable.height";
    private static final String KEY_OBJECT_TYPES_TABLE_WIDTH = "objectTypesTable.width";
    private static final String KEY_OBJECT_TYPES_TABLE_HEIGHT = "objectTypesTable.height";
    private static final String HELD_SIZE_KEY = "tormozit.configSearchHeldSize";
    private static final String WIDTH_FITTED_KEY = "tormozit.configSearchWidthFitted";
    /** Размер списка при расчёте необходимого размера окна — вместо запомненного фактического. */
    private static final int MIN_TABLE_WIDTH = 100;
    private static final int MIN_TABLE_HEIGHT = 100;
    private static final String SEARCH_DIALOG_CLASS ="org.eclipse.search.internal.ui.SearchDialog";
    private static final String PAGE_CLASS = "com._1c.g5.v8.dt.internal.search.ui.dialog.ConfigurationSearchDialogPage";
    private static final String HOOKED_KEY = "tormozit.configSearchHooked";
    private static final String LISTENER_KEY = "tormozit.configSearchListener";
    private static final String SIZE_MEMORY_KEY = "tormozit.configSearchSizeMemory";
    private static final String OBJECT_TYPES_COUNT_KEY = "tormozit.configSearchObjectTypesCount";
    private static final String SEARCH_IN_COUNT_KEY = "tormozit.configSearchSearchInCount";
    private static final String GROUP_NORMAL_FONT_KEY = "tormozit.configSearchGroupNormalFont";
    private static final String GROUP_BOLD_FONT_KEY = "tormozit.configSearchGroupBoldFont";
    private static final String SEARCH_IN_TITLE_RU = "Искать в";
    private static final String SEARCH_IN_TITLE_EN = "Search In";
    private static final String OBJECT_TYPES_TITLE_RU ="среди типов объектов";
    private static final String OBJECT_TYPES_TITLE_EN = "within object types";
    private static final String PROJECTS_TITLE_RU = "среди проектов";
    private static final String PROJECTS_TITLE_EN = "within projects";
    private static final Pattern TITLE_COUNT_SUFFIX = Pattern.compile(" \\(\\d+\\)$");

    /** Регистрируется из Activator.start до первой загрузки поискового класса EDT. */
    public static void installWeavingHook()
    {
        SearchPageFilter.install();
        ChoiceParameterSearchPatch.install();
    }

    @Override
    public void earlyStartup()
    {
        ChoiceParameterSearchPatch.installFallback();
        SearchPageFilter.installFallback();
        Display.getDefault().asyncExec(() -> {
            Display.getDefault().addFilter(SWT.Show, event ->
            {
                if (!(event.widget instanceof Shell))
                    return;
                Shell shell = (Shell) event.widget;
                Object dialog = findSearchDialog(shell);
                if (dialog == null)
                    return;

                installShellSizeMemory(shell);

                if (shell.getData(LISTENER_KEY) == null)
                {
                    shell.setData(LISTENER_KEY, Boolean.TRUE);
                    addPageChangeListener(dialog, shell);
                }

                // синхронно, до показа окна: правки после первого кадра дают видимую перерисовку
                if (!tryPatchNow(shell, dialog))
                    schedulePatch(shell, dialog, 0);
                fitHeldSize(shell, false);
            });
        });
    }

    private static Object findSearchDialog(Shell shell)
    {
        Object dialog = shell.getData();
        if (dialog != null && SEARCH_DIALOG_CLASS.equals(dialog.getClass().getName()))
            return dialog;
        dialog = shell.getData("org.eclipse.jface.window.Window");
        if (dialog != null && SEARCH_DIALOG_CLASS.equals(dialog.getClass().getName()))
            return dialog;
        return null;
    }

    private static void addPageChangeListener(Object dialog, Shell shell)
    {
        try
        {
            Class<?> listenerClass = Class.forName(
                "org.eclipse.jface.dialogs.IPageChangedListener");
            Object listener = Proxy.newProxyInstance(
                ConfigSearchDialogHook.class.getClassLoader(),
                new Class[] { listenerClass },
                (proxy, method, args) -> {
                    // синхронно, пока кадр не нарисован: штатное окно успело расшириться под новую
                    // страницу, и отложенный возврат размера виден как «расширение на несколько кадров»
                    restoreShellSize(shell);
                    if (!tryPatchNow(shell, dialog))
                        schedulePatch(shell, dialog, 0);
                    fitHeldSize(shell, false);
                    scheduleRestoreShellSize(shell);
                    return null;
                });
            dialog.getClass().getMethod("addPageChangedListener", listenerClass)
                .invoke(dialog, listener);
        }
        catch (Exception e)
        {
            log("addPageChangeListener error: " + e);
        }
    }

    private static void schedulePatch(Shell shell, Object dialog, int attempt)
    {
        if (shell == null || shell.isDisposed())
            return;
        Display.getDefault().timerExec(attempt == 0 ? 0 : 200, () ->
        {
            if (shell.isDisposed())
                return;
            if (!tryPatchNow(shell, dialog) && attempt < 100)
                schedulePatch(shell, dialog, attempt + 1);
        });
    }

    /**
     * Доработать страницу сразу, если она уже создана. Вызов из обработчика {@code SWT.Show} —
     * до первого кадра, иначе перерисовка после правок видна пользователю.
     *
     * @return {@code false}, если страница ещё не готова (нужна повторная попытка)
     */
    private static boolean tryPatchNow(Shell shell, Object dialog)
    {
        Object page = getSelectedPage(dialog);
        ReplaceButtonPatch.sync(dialog, page);
        if (page != null && GitSearchPagePatch.PAGE_CLASS.equals(page.getClass().getName()))
            return GitSearchPagePatch.patch(shell, dialog, page);
        if (page == null || !PAGE_CLASS.equals(page.getClass().getName())
            || Global.getField(page, "searchExecutorProvider") == null)
            return false;
        patchPage(shell, page);
        return true;
    }

    private static Object getSelectedPage(Object dialog)
    {
        try
        {
            return dialog.getClass().getMethod("getSelectedPage").invoke(dialog);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static void patchPage(Shell shell, Object page)
    {
        if (shell.getData(HOOKED_KEY) != null)
            return;
        shell.setData(HOOKED_KEY, Boolean.TRUE);

        Button btnCase = findCaseSensitiveButton(shell);
        Composite parent = btnCase != null ? btnCase.getParent()
            : (Composite) Global.invoke(page, "getControl");

        if (parent == null)
        {
            log("cannot determine parent composite, aborting");
            return;
        }

        IDialogSettings settings = getDialogSettings();
        Button cbWholeWord = RegexSearch.nativeWholeWordButton(page);
        Composite options = parent;

        if (btnCase != null && cbWholeWord == null)
        {
            Composite vGroup = new Composite(parent, SWT.NONE);
            GridLayout vLayout = new GridLayout(1, false);
            vLayout.marginWidth = 0;
            vLayout.marginHeight = 0;
            vLayout.verticalSpacing = 0;
            vGroup.setLayout(vLayout);

            GridData caseGd = (GridData) btnCase.getLayoutData();
            GridData vGd;
            if (caseGd != null)
            {
                vGd = new GridData(caseGd.horizontalAlignment, caseGd.verticalAlignment,
                    caseGd.grabExcessHorizontalSpace, caseGd.grabExcessVerticalSpace);
                vGd.horizontalIndent = caseGd.horizontalIndent;
                vGd.horizontalSpan = caseGd.horizontalSpan;
                vGd.verticalSpan = caseGd.verticalSpan;
                vGd.widthHint = caseGd.widthHint;
                vGd.heightHint = caseGd.heightHint;
                vGd.exclude = caseGd.exclude;
            }
            else
            {
                vGd = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
            }
            vGroup.setLayoutData(vGd);

            vGroup.moveBelow(btnCase);

            btnCase.setParent(vGroup);
            btnCase.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
            options = vGroup;
        }
        if (cbWholeWord == null)
        {
            cbWholeWord = new Button(options, SWT.CHECK);
            cbWholeWord.setText("Слово целиком");
            cbWholeWord.setToolTipText(TooltipText.wrap(cbWholeWord,
                "Искать только целые слова, а не подстроки" + Global.pluginSignForTooltip()));
            cbWholeWord.setSelection(settings.getBoolean(KEY_WHOLE_WORD));
            cbWholeWord.setLayoutData(
                new GridData(GridData.BEGINNING, GridData.CENTER, false, false));
            Button legacyWholeWord = cbWholeWord;
            cbWholeWord.addListener(SWT.Selection,
                e -> settings.put(KEY_WHOLE_WORD, legacyWholeWord.getSelection()));
        }
        RegexSearch.install(page, options, cbWholeWord, settings);
        parent.layout(true, true);
        restoreScopeTableSizes(page);
        installObjectTypesCountLabel(page);
        installSearchInCountTitle(page);
        SearchScopeGroup.patch(shell, page);
        NStrCategory.patchLabels(page);
        IndexFreshness.install(page);
        fitHeldSize(shell, true);
        scheduleRestoreShellSize(shell);

        patchExecutor(page);
    }

    private static Button findCaseSensitiveButton(Shell shell)
    {
        return Global.findControl(shell, Button.class, btn ->
        {
            if ((btn.getStyle() & SWT.CHECK) == 0)
                return false;
            String text = btn.getText();
            return text != null
                && (text.contains("регистр") || text.toLowerCase().contains("case"));
        });
    }

    /** Запоминание размеров окна «Поиск» между открытиями и после смены вкладки. */
    private static void installShellSizeMemory(Shell shell)
    {
        if (Boolean.TRUE.equals(shell.getData(SIZE_MEMORY_KEY)))
            return;
        shell.setData(SIZE_MEMORY_KEY, Boolean.TRUE);

        Point[] lastSize = { null };
        // Смена вкладки: штатный SearchDialog.turnToPage расширяет окно под страницу (resizeDialogIfNeeded),
        // создаёт страницу (десятки мс) и лишь потом шлёт pageChanged — окно стояло расширенным несколько
        // кадров. Возвращаем размер в самом событии Resize, перерисовку держим выключенной до конца обработки.
        Display display = shell.getDisplay();
        boolean[] tabSwitch = { false, false }; // [0] идёт смена вкладки, [1] возврат размера уже идёт
        Listener tabSwitchFilter = e ->
        {
            if (!(e.widget instanceof CTabFolder folder) || folder.isDisposed() || shell.isDisposed()
                || folder.getShell() != shell)
                return;
            tabSwitch[0] = true;
            shell.setRedraw(false);
            display.asyncExec(() -> {
                tabSwitch[0] = false;
                if (!shell.isDisposed())
                    shell.setRedraw(true);
            });
        };
        display.addFilter(SWT.Selection, tabSwitchFilter);
        shell.addDisposeListener(e -> display.removeFilter(SWT.Selection, tabSwitchFilter));
        shell.addListener(SWT.Resize, e ->
        {
            if (!tabSwitch[0] || tabSwitch[1])
                return;
            tabSwitch[1] = true;
            try
            {
                restoreShellSize(shell);
            }
            finally
            {
                tabSwitch[1] = false;
            }
        });
        shell.addListener(SWT.Resize, e ->
        {
            if (shell.getMaximized() || shell.getMinimized())
                return;
            Point size = shell.getSize();
            if (size.x > 0 && size.y > 0)
                lastSize[0] = size;
        });
        shell.addDisposeListener(e -> {
            saveShellSize(lastSize[0]);
            saveScopeTableSizes(shell);
        });

        restoreShellSize(shell);
        scheduleRestoreShellSize(shell);
    }

    private static void scheduleRestoreShellSize(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return;
        Display display = shell.getDisplay();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> restoreShellSize(shell));
        display.timerExec(50, () -> restoreShellSize(shell));
    }

    private static void restoreShellSize(Shell shell)
    {
        if (shell == null || shell.isDisposed() || shell.getMaximized())
            return;
        Point held = heldShellSize(shell);
        if (held == null)
            return;

        Point current = shell.getSize();
        if (current.x == held.x && current.y == held.y)
            return;
        // Только размер — x/y не трогаем. Пересчёт «центра» сдвигал окно при смене вкладки.
        shell.setSize(held.x, held.y);
    }

    /**
     * Размер, удерживаемый окном в этом его открытии: изначально запомненный с прошлого закрытия,
     * затем поднимается до необходимого показанным вкладкам ({@link #fitHeldSize}).
     *
     * @return {@code null}, если запомненного размера нет
     */
    private static Point heldShellSize(Shell shell)
    {
        if (shell.getData(HELD_SIZE_KEY) instanceof Point held)
            return held;
        IDialogSettings settings = getDialogSettings();
        if (settings.get(KEY_SHELL_WIDTH) == null || settings.get(KEY_SHELL_HEIGHT) == null)
            return null;

        int width;
        int height;
        try
        {
            width = settings.getInt(KEY_SHELL_WIDTH);
            height = settings.getInt(KEY_SHELL_HEIGHT);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
        if (width <= 0 || height <= 0)
            return null;
        Point held = new Point(width, height);
        shell.setData(HELD_SIZE_KEY, held);
        return held;
    }

    /**
     * Поднять удерживаемый размер окна до необходимого выбранной вкладке. Запомненный размер один
     * на все вкладки: закрытое маленьким на «Поиске в Git» окно обрезало бы «Поиск в конфигурациях».
     * Делается один раз на вкладку за открытие окна.
     *
     * @param force пересчитать и для уже учтённой вкладки (после нашей доработки страницы)
     */
    private static void fitHeldSize(Shell shell, boolean force)
    {
        if (shell == null || shell.isDisposed() || shell.getMaximized())
            return;
        CTabFolder folder = Global.findControl(shell, CTabFolder.class, f -> true);
        CTabItem selected = folder != null && !folder.isDisposed() ? folder.getSelection() : null;
        Control pageControl = selected != null ? selected.getControl() : null;
        if (pageControl == null || pageControl.isDisposed()
            || (!force && selected.getData(WIDTH_FITTED_KEY) != null))
            return;
        Point held = heldShellSize(shell);
        org.eclipse.swt.graphics.Rectangle area = folder.getClientArea();
        if (held == null || area.width <= 0 || area.height <= 0)
            return;
        selected.setData(WIDTH_FITTED_KEY, Boolean.TRUE);

        // Запомненные размеры списков (applyStoredTableSize) — прошлый фактический размер, а не
        // необходимый: с ними нужный размер равнялся бы прошлому размеру окна плюс обрамление списков.
        Map<GridData, Point> tableHints = new HashMap<>();
        if (pageControl instanceof Composite root)
            collectTableSizeHints(root, tableHints);
        Point preferred;
        try
        {
            for (GridData data : tableHints.keySet())
            {
                data.widthHint = Math.min(data.widthHint, MIN_TABLE_WIDTH);
                data.heightHint = Math.min(data.heightHint, MIN_TABLE_HEIGHT);
            }
            preferred = pageControl.computeSize(SWT.DEFAULT, SWT.DEFAULT, true);
        }
        finally
        {
            tableHints.forEach((data, hint) -> {
                data.widthHint = hint.x;
                data.heightHint = hint.y;
            });
        }
        // кэш раскладки посчитан с временными размерами — пересчитать с настоящими
        if (!tableHints.isEmpty())
            pageControl.computeSize(SWT.DEFAULT, SWT.DEFAULT, true);

        // обрамление — разница между окном и клиентской областью папки вкладок
        Point shellSize = shell.getSize();
        int requiredWidth = shellSize.x - area.width + preferred.x;
        int requiredHeight = shellSize.y - area.height + preferred.y;
        if (requiredWidth <= held.x && requiredHeight <= held.y)
            return;
        held.x = Math.max(held.x, requiredWidth);
        held.y = Math.max(held.y, requiredHeight);
        restoreShellSize(shell);
    }

    private static void collectTableSizeHints(Composite root, Map<GridData, Point> hints)
    {
        for (Control child : root.getChildren())
        {
            if (child instanceof Table)
            {
                if (child.getLayoutData() instanceof GridData data
                    && (data.widthHint > MIN_TABLE_WIDTH || data.heightHint > MIN_TABLE_HEIGHT))
                    hints.put(data, new Point(data.widthHint, data.heightHint));
            }
            else if (child instanceof Composite composite)
                collectTableSizeHints(composite, hints);
        }
    }

    private static void saveShellSize(Point size)
    {
        if (size == null || size.x <= 0 || size.y <= 0)
            return;
        IDialogSettings settings = getDialogSettings();
        settings.put(KEY_SHELL_WIDTH, size.x);
        settings.put(KEY_SHELL_HEIGHT, size.y);
    }

    private static void restoreScopeTableSizes(Object page)
    {
        Control pageControl = (Control) Global.invoke(page, "getControl");
        if (!(pageControl instanceof Composite root) || root.isDisposed())
            return;

        applyStoredTableSize(findScopeTable(root, PROJECTS_TITLE_RU, PROJECTS_TITLE_EN),
            KEY_PROJECTS_TABLE_WIDTH, KEY_PROJECTS_TABLE_HEIGHT);
        applyStoredTableSize(findScopeTable(root, OBJECT_TYPES_TITLE_RU, OBJECT_TYPES_TITLE_EN),
            KEY_OBJECT_TYPES_TABLE_WIDTH, KEY_OBJECT_TYPES_TABLE_HEIGHT);
        root.layout(true, true);
    }

    private static void saveScopeTableSizes(Shell shell)
    {
        Object dialog = findSearchDialog(shell);
        if (dialog == null)
            return;
        Object page = getSelectedPage(dialog);
        if (page == null || !PAGE_CLASS.equals(page.getClass().getName()))
            page = findConfigurationSearchPage(shell);
        if (page == null)
            return;

        Control pageControl = (Control) Global.invoke(page, "getControl");
        if (!(pageControl instanceof Composite root))
            return;

        saveTableSize(findScopeTable(root, PROJECTS_TITLE_RU, PROJECTS_TITLE_EN),
            KEY_PROJECTS_TABLE_WIDTH, KEY_PROJECTS_TABLE_HEIGHT);
        saveTableSize(findScopeTable(root, OBJECT_TYPES_TITLE_RU, OBJECT_TYPES_TITLE_EN),
            KEY_OBJECT_TYPES_TABLE_WIDTH, KEY_OBJECT_TYPES_TABLE_HEIGHT);
    }

    private static Object findConfigurationSearchPage(Shell shell)
    {
        Object dialog = findSearchDialog(shell);
        if (dialog == null)
            return null;
        try
        {
            Object descriptors = Global.getField(dialog, "fDescriptors");
            if (!(descriptors instanceof List<?> list))
                return null;
            for (Object descriptor : list)
            {
                Object pg = Global.invoke(descriptor, "getPage");
                if (pg != null && PAGE_CLASS.equals(pg.getClass().getName()))
                    return pg;
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static Table findScopeTable(Composite root, String ruTitle, String enTitle)
    {
        Label label = Global.findControl(root, Label.class,
            lbl -> isScopeListTitle(lbl.getText(), ruTitle, enTitle));
        if (label == null || label.isDisposed())
            return null;
        Composite parent = label.getParent();
        if (parent == null || parent.isDisposed())
            return null;
        for (Control child : parent.getChildren())
        {
            if (child instanceof Table table && !table.isDisposed()
                    && (table.getStyle() & SWT.CHECK) != 0)
                return table;
        }
        return null;
    }

    private static boolean isScopeListTitle(String text, String ruTitle, String enTitle)
    {
        if (text == null)
            return false;
        String base = stripCountSuffix(text).trim();
        return ruTitle.equalsIgnoreCase(base) || enTitle.equalsIgnoreCase(base);
    }

    private static String stripCountSuffix(String text)
    {
        if (text == null)
            return "";
        Matcher matcher = TITLE_COUNT_SUFFIX.matcher(text);
        return matcher.find() ? text.substring(0, matcher.start()) : text;
    }

    private static void applyStoredTableSize(Table table, String widthKey, String heightKey)
    {
        if (table == null || table.isDisposed())
            return;
        IDialogSettings settings = getDialogSettings();
        if (settings.get(widthKey) == null || settings.get(heightKey) == null)
            return;

        int width;
        int height;
        try
        {
            width = settings.getInt(widthKey);
            height = settings.getInt(heightKey);
        }
        catch (NumberFormatException e)
        {
            return;
        }
        if (width <= 0 || height <= 0)
            return;

        Object layoutData = table.getLayoutData();
        if (!(layoutData instanceof GridData gd))
            return;
        gd.widthHint = width;
        gd.heightHint = height;
    }

    private static void saveTableSize(Table table, String widthKey, String heightKey)
    {
        if (table == null || table.isDisposed())
            return;
        Point size = table.getSize();
        if (size.x <= 0 || size.y <= 0)
            return;
        IDialogSettings settings = getDialogSettings();
        settings.put(widthKey, size.x);
        settings.put(heightKey, size.y);
    }

    /** Счётчик помеченных типов объектов в заголовке списка «среди типов объектов». */
    private static void installObjectTypesCountLabel(Object page)
    {
        Control pageControl = (Control) Global.invoke(page, "getControl");
        if (!(pageControl instanceof Composite root) || root.isDisposed())
            return;
        if (Boolean.TRUE.equals(root.getData(OBJECT_TYPES_COUNT_KEY)))
            return;

        Label titleLabel = Global.findControl(root, Label.class,
            lbl -> isScopeListTitle(lbl.getText(), OBJECT_TYPES_TITLE_RU, OBJECT_TYPES_TITLE_EN));
        Table typesTable = findScopeTable(root, OBJECT_TYPES_TITLE_RU, OBJECT_TYPES_TITLE_EN);
        if (titleLabel == null || typesTable == null)
            return;

        String strippedTitle = stripCountSuffix(titleLabel.getText()).trim();
        final String baseTitle = strippedTitle.isEmpty() ? OBJECT_TYPES_TITLE_RU : strippedTitle;
        final Button customScopeRadio = SearchScopeGroup.findScopeRadio(root,
            "Пользовательская область", "Custom scope", "Выбранные группы");

        // список «среди проектов»: счётчика в заголовке нет, только жирный шрифт
        final Label projectsLabel = Global.findControl(root, Label.class,
            lbl -> isScopeListTitle(lbl.getText(), PROJECTS_TITLE_RU, PROJECTS_TITLE_EN));
        final Table projectsTable = findScopeTable(root, PROJECTS_TITLE_RU, PROJECTS_TITLE_EN);
        final Button workspaceRadio = SearchScopeGroup.findScopeRadio(root,
            "Рабочая область", "Workspace", "Все объекты");
        Group scopeGroupFound = null;
        for (Composite c = workspaceRadio != null ? workspaceRadio.getParent() : null;
            c != null && c != root; c = c.getParent())
        {
            if (c instanceof Group g)
            {
                scopeGroupFound = g;
                break;
            }
        }
        final Group scopeGroup = scopeGroupFound;

        // Ручная правка списков проектов/типов имеет смысл только в области «Выбранные группы»:
        // при активном нашем варианте области переключаемся на неё (штатный обработчик радио
        // сам обновит модель, а наш снимет отметки дополнительных вариантов).
        final Object searchData = Global.getField(page, "searchData"); //$NON-NLS-1$
        final Object projectSet = searchData != null
            ? Global.invoke(searchData, "getSearchProjectScope") : null; //$NON-NLS-1$
        final Object typeSet = searchData != null
            ? Global.invoke(searchData, "getSearchTypeScope") : null; //$NON-NLS-1$
        // Снимок пометок после последней правки пользователем. Штатный performAction вне области
        // «Выбранные группы» очищает оба списка и сохраняет их пустыми — при закрытии окна
        // возвращаем пометки из снимка, иначе они теряются при следующем открытии.
        final List<Object> projectSnapshot = new ArrayList<>();
        final List<Object> typeSnapshot = new ArrayList<>();
        final Runnable takeSnapshot = () -> {
            if (projectSet instanceof java.util.Collection<?> c)
            {
                projectSnapshot.clear();
                projectSnapshot.addAll(c);
            }
            if (typeSet instanceof java.util.Collection<?> c)
            {
                typeSnapshot.clear();
                typeSnapshot.addAll(c);
            }
        };
        takeSnapshot.run();
        root.addDisposeListener(e -> {
            if (SearchScopeGroup.mode() == SearchScopeGroup.ScopeMode.NONE)
                return;
            try
            {
                if (projectSet instanceof java.util.Collection<?> c && !projectSnapshot.isEmpty())
                {
                    c.clear();
                    @SuppressWarnings("unchecked")
                    java.util.Collection<Object> target = (java.util.Collection<Object>) c;
                    target.addAll(projectSnapshot);
                }
                if (typeSet instanceof java.util.Collection<?> c && !typeSnapshot.isEmpty())
                {
                    c.clear();
                    @SuppressWarnings("unchecked")
                    java.util.Collection<Object> target = (java.util.Collection<Object>) c;
                    target.addAll(typeSnapshot);
                }
                Global.invoke(searchData, "save", Global.invoke(page, "getDialogSettings")); //$NON-NLS-1$ //$NON-NLS-2$
                Global.tempLog("searchScopeRestore", "restored projects=" + projectSnapshot.size() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " types=" + typeSnapshot.size()); //$NON-NLS-1$
            }
            catch (RuntimeException ex)
            {
                Global.tempLog("searchScopeRestore", "failed: " + ex); //$NON-NLS-1$ //$NON-NLS-2$
            }
        });

        Runnable switchToCustomScope = () -> {
            takeSnapshot.run();
            if (customScopeRadio == null || customScopeRadio.isDisposed()
                || !customScopeRadio.isEnabled()
                || SearchScopeGroup.mode() == SearchScopeGroup.ScopeMode.NONE)
                return;
            for (Control sibling : customScopeRadio.getParent().getChildren())
            {
                if (sibling instanceof Button b && (b.getStyle() & SWT.RADIO) != 0)
                    b.setSelection(b == customScopeRadio);
            }
            customScopeRadio.notifyListeners(SWT.Selection, new Event());
        };
        Listener checkListener = e -> {
            if (e.detail == SWT.CHECK && e.display != null)
                e.display.asyncExec(switchToCustomScope);
        };

        Runnable refresh = () -> {
            if (titleLabel.isDisposed() || typesTable.isDisposed())
                return;
            // списки действуют только при области «Выбранные группы»
            boolean customScope = customScopeRadio == null || customScopeRadio.isDisposed()
                || customScopeRadio.getSelection();
            int checked = typesTable.getItemCount() > 0 ? countCheckedItems(typesTable) : 0;
            titleLabel.setText(baseTitle + " (" + checked + ")");
            setGroupTitleBold(titleLabel, checked > 0 && customScope);
            if (projectsLabel != null && projectsTable != null && !projectsLabel.isDisposed()
                && !projectsTable.isDisposed())
                setGroupTitleBold(projectsLabel, customScope && countCheckedItems(projectsTable) > 0);
            // «Область поиска» выделена, если выбран не первый вариант («Все объекты»)
            if (scopeGroup != null && !scopeGroup.isDisposed() && workspaceRadio != null
                && !workspaceRadio.isDisposed())
                setGroupTitleBold(scopeGroup, !workspaceRadio.getSelection());
        };
        if (projectsTable != null && projectsLabel != null)
        {
            projectsTable.addListener(SWT.Selection, e -> refresh.run());
            projectsTable.addListener(SWT.Selection, checkListener);
            Composite projectsSection = projectsLabel.getParent();
            if (projectsSection != null && !projectsSection.isDisposed())
            {
                for (Control child : projectsSection.getChildren())
                {
                    if (child instanceof org.eclipse.swt.widgets.ToolBar toolbar)
                    {
                        for (org.eclipse.swt.widgets.ToolItem item : toolbar.getItems())
                            item.addListener(SWT.Selection, e -> {
                                projectsSection.getDisplay().asyncExec(refresh);
                                projectsSection.getDisplay().asyncExec(switchToCustomScope);
                            });
                    }
                }
            }
        }
        if (customScopeRadio != null)
        {
            // радио области (в т.ч. добавляемые позже нашими вариантами) меняют выбор после своего
            // события — штатная привязка и наш fixVisual отрабатывают отложенно
            Composite radioRow = customScopeRadio.getParent();
            radioRow.setData(SearchScopeGroup.REFRESH_KEY, refresh);
            Display display = root.getDisplay();
            Listener radioFilter = e -> {
                if (e.widget instanceof Button b && b.getParent() == radioRow)
                {
                    display.asyncExec(refresh);
                    display.timerExec(100, refresh);
                }
            };
            display.addFilter(SWT.Selection, radioFilter);
            root.addDisposeListener(e -> display.removeFilter(SWT.Selection, radioFilter));
            display.timerExec(200, refresh);
        }

        typesTable.addListener(SWT.Selection, e -> refresh.run());
        typesTable.addListener(SWT.Selection, checkListener);
        Composite section = titleLabel.getParent();
        if (section != null && !section.isDisposed())
        {
            for (Control child : section.getChildren())
            {
                if (child instanceof org.eclipse.swt.widgets.ToolBar toolbar)
                {
                    for (org.eclipse.swt.widgets.ToolItem item : toolbar.getItems())
                        item.addListener(SWT.Selection, e -> {
                            section.getDisplay().asyncExec(refresh);
                            section.getDisplay().asyncExec(switchToCustomScope);
                        });
                }
            }
        }
        addSearchTypeScopeListener(page, typesTable, refresh);
        root.setData(OBJECT_TYPES_COUNT_KEY, Boolean.TRUE);
        refresh.run();
        root.getDisplay().timerExec(100, refresh);
    }

    private static void addSearchTypeScopeListener(Object page, Table typesTable, Runnable refresh)
    {
        Object searchData = Global.getField(page, "searchData");
        if (searchData == null)
            return;
        Object typeScope = Global.invoke(searchData, "getSearchTypeScope");
        if (typeScope == null)
            return;
        try
        {
            Class<?> listenerClass = Class.forName(
                "org.eclipse.core.databinding.observable.set.ISetChangeListener");
            Object listener = Proxy.newProxyInstance(
                ConfigSearchDialogHook.class.getClassLoader(),
                new Class[] { listenerClass },
                (proxy, method, args) -> {
                    if ("handleSetChange".equals(method.getName()) && typesTable != null
                            && !typesTable.isDisposed())
                        typesTable.getDisplay().asyncExec(refresh);
                    return null;
                });
            typeScope.getClass().getMethod("addSetChangeListener", listenerClass)
                .invoke(typeScope, listener);
        }
        catch (Exception e)
        {
            log("addSearchTypeScopeListener error: " + e);
        }
    }

    /** Счётчик включённых пометок в заголовке группы «Искать в». */
    private static void installSearchInCountTitle(Object page)
    {
        Control pageControl = (Control) Global.invoke(page, "getControl");
        if (!(pageControl instanceof Composite root) || root.isDisposed())
            return;
        Group group = Global.findControl(root, Group.class,
            g -> isScopeListTitle(g.getText(), SEARCH_IN_TITLE_RU, SEARCH_IN_TITLE_EN));
        if (group == null || Boolean.TRUE.equals(group.getData(SEARCH_IN_COUNT_KEY)))
            return;
        group.setData(SEARCH_IN_COUNT_KEY, Boolean.TRUE);

        // группа «Искать для» — родитель пометки категории «Языковые элементы»
        Button languageButton = NStrCategory.findCategory(page, root, SearchFor.LANGUAGE_ELEMENTS);
        final Group searchForGroup = languageButton != null && languageButton.getParent() instanceof Group g
            ? g : null;

        final String baseTitle = stripCountSuffix(group.getText()).trim();
        final String searchForBaseTitle =
            searchForGroup != null ? stripCountSuffix(searchForGroup.getText()).trim() : ""; //$NON-NLS-1$
        Runnable refresh = () -> {
            if (group.isDisposed())
                return;
            int checked = countCheckedButtons(group);
            String title = baseTitle + " (" + checked + ")";
            if (!title.equals(group.getText()))
                group.setText(title);
            setGroupTitleBold(group, checked > 0);
            if (searchForGroup != null && !searchForGroup.isDisposed())
            {
                int checkedFor = countCheckedButtons(searchForGroup);
                String titleFor = searchForBaseTitle + " (" + checkedFor + ")";
                if (!titleFor.equals(searchForGroup.getText()))
                    searchForGroup.setText(titleFor);
                setGroupTitleBold(searchForGroup, checkedFor > 0);
            }
        };

        for (Control child : group.getChildren())
        {
            if (child instanceof Button button && (button.getStyle() & SWT.CHECK) != 0)
                button.addListener(SWT.Selection, e -> refresh.run());
        }
        if (searchForGroup != null)
        {
            for (Control child : searchForGroup.getChildren())
            {
                if (child instanceof Button button && (button.getStyle() & SWT.CHECK) != 0)
                    button.addListener(SWT.Selection, e -> refresh.run());
            }
        }
        // Пометки меняет и сама EDT (подстановка прошлого запроса из истории) — без события Selection.
        Object searchData = Global.getField(page, "searchData");
        Object searchIn = searchData != null ? Global.invoke(searchData, "getSearchIn") : null;
        if (searchIn instanceof Map<?, ?> searchInMap)
            addSearchInCheckAllButtons(root, group, searchInMap, refresh);
        if (searchIn != null)
        {
            try
            {
                // интерфейс — загрузчиком самой модели: пакет databinding плагину не виден
                Class<?> listenerClass = Class.forName(
                    "org.eclipse.core.databinding.observable.map.IMapChangeListener", true,
                    searchIn.getClass().getClassLoader());
                Object listener = Proxy.newProxyInstance(
                    listenerClass.getClassLoader(),
                    new Class[] { listenerClass },
                    (proxy, method, args) -> {
                        // список слушателей сравнивает их через equals/hashCode: null здесь = NPE
                        switch (method.getName())
                        {
                        case "equals": //$NON-NLS-1$
                            return Boolean.valueOf(proxy == args[0]);
                        case "hashCode": //$NON-NLS-1$
                            return Integer.valueOf(System.identityHashCode(proxy));
                        case "toString": //$NON-NLS-1$
                            return "ConfigSearchDialogHook.searchInListener"; //$NON-NLS-1$
                        case "handleMapChange": //$NON-NLS-1$
                            if (!group.isDisposed())
                                group.getDisplay().asyncExec(refresh);
                            return null;
                        default:
                            return null;
                        }
                    });
                searchIn.getClass().getMethod("addMapChangeListener", listenerClass)
                    .invoke(searchIn, listener);
            }
            catch (Exception e)
            {
                log("installSearchInCountTitle error: " + e + " cause=" + e.getCause());
            }
        }
        refresh.run();
        root.getDisplay().timerExec(100, refresh);
    }

    private static int countCheckedButtons(Group group)
    {
        int checked = 0;
        for (Control child : group.getChildren())
        {
            if (child instanceof Button button && (button.getStyle() & SWT.CHECK) != 0
                && button.getSelection())
                checked++;
        }
        return checked;
    }

    /** Заголовок группы жирным, пока в ней включена хотя бы одна пометка. Шрифт группы создаётся один раз. */
    private static void setGroupTitleBold(Control group, boolean bold)
    {
        Font normal = (Font) group.getData(GROUP_NORMAL_FONT_KEY);
        if (normal == null)
        {
            normal = group.getFont();
            group.setData(GROUP_NORMAL_FONT_KEY, normal);
            org.eclipse.jface.resource.FontDescriptor boldDescriptor =
                org.eclipse.jface.resource.FontDescriptor.createFrom(normal).setStyle(SWT.BOLD);
            Font boldFont = boldDescriptor.createFont(group.getDisplay());
            group.setData(GROUP_BOLD_FONT_KEY, boldFont);
            group.addListener(SWT.Dispose, e -> boldFont.dispose());
        }
        Font target = bold ? (Font) group.getData(GROUP_BOLD_FONT_KEY) : (Font) group.getData(GROUP_NORMAL_FONT_KEY);
        if (target != group.getFont())
        {
            group.setFont(target);
            // жирный шрифт группы наследуют её флажки — возвращаем им обычный
            if (group instanceof Composite composite)
            {
                for (Control child : composite.getChildren())
                    child.setFont(group.getData(GROUP_NORMAL_FONT_KEY) instanceof Font f ? f : child.getFont());
            }
            group.getParent().layout(true, true);
        }
    }

    /**
     * Кнопки «установить / снять все флажки» в группе «Искать в». Меняется модель диалога
     * ({@code ConfigurationSearchData.getSearchIn()}), флажки обновляет штатная привязка —
     * {@code Button.setSelection} события не шлёт, и модель осталась бы прежней.
     */
    private static void addSearchInCheckAllButtons(Composite root, Group group, Map<?, ?> searchIn,
        Runnable refreshCount)
    {
        // значки — как у штатных кнопок над списками «среди проектов» / «среди типов объектов»
        ToolBar stock = Global.findControl(root, ToolBar.class, bar -> bar.getItemCount() == 2);
        // кнопки — в начале последней колонки последней строки (под её флажками)
        if (group.getLayout() instanceof GridLayout grid && grid.numColumns > 0)
        {
            int cells = group.getChildren().length;
            for (int filler = grid.numColumns - 1 - cells % grid.numColumns; filler > 0; filler--)
                new Label(group, SWT.NONE);
        }
        ToolBar toolBar = new ToolBar(group, SWT.FLAT | SWT.HORIZONTAL);
        addSearchInCheckAllItem(toolBar, searchIn, true, "Установить все флажки",
            stock != null ? stock.getItem(0).getImage() : null, "Все", refreshCount);
        addSearchInCheckAllItem(toolBar, searchIn, false, "Снять все флажки",
            stock != null ? stock.getItem(1).getImage() : null, "Ничего", refreshCount);

        toolBar.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
        root.layout(true, true);
    }

    @SuppressWarnings("unchecked")
    private static void addSearchInCheckAllItem(ToolBar toolBar, Map<?, ?> searchIn, boolean check,
        String tooltip, Image image, String fallbackText, Runnable refreshCount)
    {
        ToolItem item = new ToolItem(toolBar, SWT.PUSH);
        if (image != null && !image.isDisposed())
            item.setImage(image);
        else
            item.setText(fallbackText);
        item.setToolTipText(TooltipText.wrap(toolBar, tooltip + Global.pluginSignForTooltip()));
        item.addListener(SWT.Selection, e -> {
            for (SearchIn value : SearchIn.values())
                ((Map<Object, Object>) searchIn).put(value, Boolean.valueOf(check));
            toolBar.getDisplay().asyncExec(refreshCount);
        });
    }

    private static int countCheckedItems(Table table)
    {
        int count = 0;
        for (int i = 0; i < table.getItemCount(); i++)
            if (table.getItem(i).getChecked())
                count++;
        return count;
    }

    /**
     * Доработка группы «Область поиска» страницы поиска по конфигурации (issue #420):
     * <ul>
     *   <li>«Рабочая область» → «Все объекты»;</li>
     *   <li>«Пользовательская область» → «Выбранные группы»;</li>
     *   <li>добавлены варианты «Отобранное в навигаторе» (объекты, видимые в навигаторе с учётом
     *       активного отбора — фильтр по подсистемам / по набору) и «Активные наборы» (объекты
     *       активных наборов всех проектов). Они не привязаны к штатному {@code UiSearchScope}
     *       (поиск идёт по всей рабочей области), результаты ограничиваются владеющими объектами
     *       отбора на уровне сборщика (см. {@link ConfigSearchDialogHook#wrapExecutor}) —
     *       отсекаются вхождения и в дереве, и в таблице панели.</li>
     * </ul>
     */
    private static final class SearchScopeGroup
    {
        private static final String PATCHED_KEY = "tormozit.searchScopeGroupPatched"; //$NON-NLS-1$
        private static final String SCOPE_MODE_KEY = "comfortScopeMode"; //$NON-NLS-1$
        private static final String REFRESH_KEY = "tormozit.searchScopeGroupRefresh"; //$NON-NLS-1$

        enum ScopeMode
        {
            NONE, NAVIGATOR, ACTIVE_SETS, CURRENT_OBJECT
        }

        /** Режим отбора Комфорт для следующего поиска (окно модальное — состояние стабильно). */
        private static volatile ScopeMode currentMode = ScopeMode.NONE;
        /**
         * Снимок владеющих ссылок по проектам (ключ {@code ""} — объединение). {@code null} —
         * ограничения нет (режим NONE или «Отобранное в навигаторе» без активного отбора).
         */
        private static volatile Map<String, List<String>> currentRefs;
        /** Текущий объект фиксируется при открытии окна, до смены области поиска. */
        private static Map<String, List<String>> currentObjectRefs = Map.of();

        private SearchScopeGroup()
        {
        }

        static ScopeMode mode()
        {
            return currentMode;
        }

        static Map<String, List<String>> refs()
        {
            return currentRefs;
        }

        static void patch(Shell shell, Object page)
        {
            Object control = Global.invoke(page, "getControl"); //$NON-NLS-1$
            if (!(control instanceof Composite pageControl) || pageControl.isDisposed())
                return;
            Button workspace = findScopeRadio(pageControl, "Рабочая область", "Workspace");
            Button custom = findScopeRadio(pageControl, "Пользовательская область", "Custom scope");
            if (workspace == null || custom == null)
                return;
            Composite radioRow = workspace.getParent();
            if (radioRow == null || radioRow.isDisposed()
                || Boolean.TRUE.equals(radioRow.getData(PATCHED_KEY)))
                return;
            radioRow.setData(PATCHED_KEY, Boolean.TRUE);

            workspace.setText("Все объекты");
            custom.setText("Выбранные группы");

            currentObjectRefs = captureCurrentObject();
            Button navigator = addRadio(radioRow, "Отобранное в навигаторе");
            Button activeSets = addRadio(radioRow, "Активные наборы");
            Button currentObject = addRadio(radioRow, "Текущий объект");
            currentObject.setEnabled(!currentObjectRefs.isEmpty());
            // все варианты области — в одну строку (было 3 колонки под штатные радио)
            if (radioRow.getLayout() instanceof GridLayout grid)
            {
                int radios = 0;
                for (Control child : radioRow.getChildren())
                {
                    if (child instanceof Button b && (b.getStyle() & SWT.RADIO) != 0)
                        radios++;
                }
                grid.numColumns = Math.max(grid.numColumns, radios);
            }
            Object searchData = Global.getField(page, "searchData"); //$NON-NLS-1$
            Button[] nativeRadios = {workspace, custom,
                findScopeRadio(pageControl, "Содержащие проекты", "Enclosing projects")};

            Button[] comfortRadios = {navigator, activeSets, currentObject};
            for (Button nativeRadio : nativeRadios)
            {
                if (nativeRadio == null)
                    continue;
                nativeRadio.addListener(SWT.Selection, e -> {
                    if (nativeRadio.getSelection())
                    {
                        for (Button comfortRadio : comfortRadios)
                            comfortRadio.setSelection(false);
                        setMode(ScopeMode.NONE);
                        getDialogSettings().put(SCOPE_MODE_KEY, ScopeMode.NONE.name());
                    }
                });
            }
            navigator.addListener(SWT.Selection,
                e -> onComfortScope(navigator.getSelection(), navigator, comfortRadios, nativeRadios,
                    searchData, ScopeMode.NAVIGATOR));
            activeSets.addListener(SWT.Selection,
                e -> onComfortScope(activeSets.getSelection(), activeSets, comfortRadios, nativeRadios,
                    searchData, ScopeMode.ACTIVE_SETS));

            currentObject.addListener(SWT.Selection,
                e -> onComfortScope(currentObject.getSelection(), currentObject, comfortRadios,
                    nativeRadios, searchData, ScopeMode.CURRENT_OBJECT));
            setTooltip(currentObject,
                "Искать в текущем объекте навигатора или редактора и во всех его подчинённых объектах"
                    + Global.pluginSignForTooltip()
                    + "\nТекущий объект: " + (currentObjectRefs.isEmpty() ? "не определён"
                        : currentObjectRefs.values().iterator().next().get(0)));
            setTooltip(workspace, "Искать во всех проектах рабочей области");
            setTooltip(nativeRadios[2],
                "Искать в проектах, содержащих текущий объект или открытый редактор");
            setTooltip(custom,
                "Искать в проектах и типах объектов, отмеченных в списках «среди проектов» и "
                    + "«среди типов объектов»");
            setTooltip(navigator,
                "Искать только в объектах, отфильтрованных в навигаторе. Вложенные элементы "
                    + "расширяют область до формы или объекта. Если отбор не включён — "
                    + "область не ограничивается" + Global.pluginSignForTooltip());
            setTooltip(activeSets, activeSetsTooltip());

            setMode(ScopeMode.NONE);
            Composite top = radioRow.getParent();
            if (top != null && !top.isDisposed())
                top.layout(true, true);
            restoreSavedMode(comfortRadios, nativeRadios, searchData);
        }

        /** Восстановить выбранную ранее дополнительную область поиска. */
        private static void restoreSavedMode(Button[] comfortRadios,
            Button[] nativeRadios, Object searchData)
        {
            String saved = getDialogSettings().get(SCOPE_MODE_KEY);
            ScopeMode mode;
            try
            {
                mode = saved != null ? ScopeMode.valueOf(saved) : ScopeMode.NONE;
            }
            catch (IllegalArgumentException e)
            {
                mode = ScopeMode.NONE;
            }
            if (mode == ScopeMode.NONE)
                return;
            Button self = switch (mode)
            {
                case NAVIGATOR -> comfortRadios[0];
                case ACTIVE_SETS -> comfortRadios[1];
                case CURRENT_OBJECT -> comfortRadios[2];
                default -> throw new IllegalStateException(mode.name());
            };
            if (!self.isEnabled())
                return;
            final ScopeMode target = mode;
            self.getDisplay().asyncExec(
                () -> onComfortScope(true, self, comfortRadios, nativeRadios, searchData, target));
        }

        private static void onComfortScope(boolean selected, Button self, Button[] comfortRadios,
            Button[] nativeRadios, Object searchData, ScopeMode mode)
        {
            if (!selected || self.isDisposed() || !self.isEnabled())
                return;
            getDialogSettings().put(SCOPE_MODE_KEY, mode.name());
            broadenNativeScope(searchData);
            for (Button comfortRadio : comfortRadios)
                if (comfortRadio != self && !comfortRadio.isDisposed())
                    comfortRadio.setSelection(false);
            // Штатная привязка после смены модели снова отметит нативное радио —
            // снимаем отметки и оставляем только наше уже после её отработки.
            Runnable fixVisual = () -> {
                if (self.isDisposed())
                    return;
                for (Button nativeRadio : nativeRadios)
                {
                    if (nativeRadio != null && !nativeRadio.isDisposed())
                        nativeRadio.setSelection(false);
                }
                for (Button comfortRadio : comfortRadios)
                    if (comfortRadio != self && !comfortRadio.isDisposed())
                        comfortRadio.setSelection(false);
                self.setSelection(true);
                // Программное восстановление отметок не посылает SWT.Selection.
                // Обновляем оформление после окончательного выбора нашего варианта.
                if (self.getParent().getData(REFRESH_KEY) instanceof Runnable refresh)
                    refresh.run();
            };
            self.getDisplay().asyncExec(fixVisual);
            self.getDisplay().timerExec(60, fixVisual);
            setMode(mode);
        }

        /**
         * Наши варианты области не относятся к штатному {@code UiSearchScope}: ставим модель в
         * {@code WORKSPACE} (валидное значение — привязка не «откатывает» на прежнее), чтобы
         * {@code performAction} искал по всей рабочей области. Списки проектов/типов не трогаем —
         * пометки пользователя переживают смену области. Ограничение результатов — наше, на
         * уровне сборщика.
         */
        private static void broadenNativeScope(Object searchData)
        {
            if (searchData == null)
                return;
            Object scope = Global.invoke(searchData, "getSearchScope"); //$NON-NLS-1$
            Object workspaceValue = enumConstant(
                "com._1c.g5.v8.dt.internal.search.ui.dialog.UiSearchScope", "WORKSPACE"); //$NON-NLS-1$ //$NON-NLS-2$
            if (scope != null && workspaceValue != null)
                Global.invoke(scope, "setValue", new Object[] {workspaceValue}); //$NON-NLS-1$
        }

        private static Object enumConstant(String className, String name)
        {
            try
            {
                Object[] constants = Class.forName(className).getEnumConstants();
                if (constants != null)
                {
                    for (Object constant : constants)
                    {
                        if (name.equals(((Enum<?>) constant).name()))
                            return constant;
                    }
                }
            }
            catch (Exception e)
            {
                log("enumConstant " + className + "#" + name + ": " + e);
            }
            return null;
        }

        private static Button addRadio(Composite radioRow, String text)
        {
            Button button = new Button(radioRow, SWT.RADIO);
            button.setText(text);
            button.setFont(radioRow.getFont());
            return button;
        }

        private static void setTooltip(Button button, String text)
        {
            if (button != null && !button.isDisposed())
                button.setToolTipText(TooltipText.wrap(button, text));
        }

        /** Подсказка «Активные наборы»: активный набор каждого открытого проекта на своей строке. */
        private static String activeSetsTooltip()
        {
            return ObjectSetsAddTargetState.getInstance().withActiveSetsLines(
                "Искать только в объектах активных наборов проектов и их подобъектах"
                    + Global.pluginSignForTooltip());
        }

        private static Button findScopeRadio(Composite root, String... texts)
        {
            return Global.findControl(root, Button.class, button ->
            {
                if ((button.getStyle() & SWT.RADIO) == 0)
                    return false;
                String label = button.getText() != null ? button.getText().trim() : "";
                for (String text : texts)
                {
                    if (text.equalsIgnoreCase(label))
                        return true;
                }
                return false;
            });
        }

        private static void setMode(ScopeMode mode)
        {
            currentMode = mode;
            currentRefs = mode == ScopeMode.NONE ? null : buildRefs(mode);
        }

        private static Map<String, List<String>> captureCurrentObject()
        {
            IWorkbenchPage page = Global.getActivePage();
            if (page == null || page.getActivePart() == null)
                return Map.of();
            String ref = GetRef.getRefFromPart(page.getActivePart());
            IProject project = Global.getActiveProject(page.getActivePart(), false);
            if (ref == null || ref.isBlank() || project == null)
                return Map.of();
            // Открытый модуль представляет объект-владелец вместе с его подчинёнными.
            return Map.of(project.getName(), List.of(GetRef.stripLowValueModuleSuffix(ref)));
        }

        private static Map<String, List<String>> buildRefs(ScopeMode mode)
        {
            if (mode == ScopeMode.CURRENT_OBJECT)
                return currentObjectRefs;
            if (mode == ScopeMode.NAVIGATOR)
                return ObjectSetSubsystemsFilterBridge.visibleOwnerRefsByProject(true);
            Map<String, List<String>> result = new HashMap<>();
            java.util.LinkedHashSet<String> union = new java.util.LinkedHashSet<>();
            for (String project : ObjectSetsAddTargetState.getInstance().projectsWithAddTarget())
            {
                List<String> refs = ObjectSetsItems.addTargetOwnerRefs(project);
                if (refs != null && !refs.isEmpty())
                {
                    result.put(project, refs);
                    union.addAll(refs);
                }
            }
            result.put("", new ArrayList<>(union)); //$NON-NLS-1$
            return result;
        }
    }

    /**
     * Доработки вкладки «Поиск в Git»: штатный поиск EGit просматривает только реквизиты
     * коммитов, тексты изменений — нет.
     * <ul>
     *   <li>Область «Изменения файлов» с полем маски имени файла — поиск внешним git
     *       ({@link GitChangeSearch}), результат показывает панель «История Git».</li>
     *   <li>Ссылка «Поиск в текстах изменений ИР» — есть, только если активный проект подключён
     *       к Git.</li>
     * </ul>
     */
    /**
     * Кнопка «Заменить…» на вкладке «Поиск в конфигурации» (issue #800). Штатная кнопка
     * {@code SearchDialog} есть всегда, но видна только у страниц с {@code IReplacePage} — страница
     * EDT его не реализует. Показываем её на нашей вкладке; штатные слушатели снимаются и
     * вызываются из нашего на остальных вкладках (там нажатие ведёт в {@code performReplace}).
     */
    private static final class ReplaceButtonPatch
    {
        /** {@code SearchDialog.REPLACE_ID}: {@code SEARCH_ID + 1}, {@code SEARCH_ID = CLIENT_ID + 1}. */
        private static final int REPLACE_ID = IDialogConstants.CLIENT_ID + 2;
        private static final String INTERCEPTED_KEY = "tormozit.configSearchReplaceButton"; //$NON-NLS-1$
        private static final String TOOLTIP = "Найти вхождения и заменить их текст с предпросмотром изменений";

        private ReplaceButtonPatch()
        {
        }

        static void sync(Object dialog, Object page)
        {
            if (!(Global.invoke(dialog, "getButton", Integer.valueOf(REPLACE_ID)) instanceof Button replace) //$NON-NLS-1$
                || replace.isDisposed())
                return;
            boolean ours = page != null && PAGE_CLASS.equals(page.getClass().getName());
            if (ours && replace.getData(INTERCEPTED_KEY) == null)
                intercept(dialog, replace);
            if (ours)
            {
                replace.setVisible(true);
                replace.setToolTipText(TooltipText.wrap(replace, TOOLTIP + Global.pluginSignForTooltip()));
            }
            else if (replace.getData(INTERCEPTED_KEY) != null)
                replace.setToolTipText(null); // видимость на чужой вкладке уже выставила штатная turnToPage
        }

        private static void intercept(Object dialog, Button replace)
        {
            replace.setData(INTERCEPTED_KEY, Boolean.TRUE);
            Listener[] stock = replace.getListeners(SWT.Selection);
            for (Listener listener : stock)
                replace.removeListener(SWT.Selection, listener);
            replace.addListener(SWT.Selection, event ->
            {
                Object page = getSelectedPage(dialog);
                if (page == null || !PAGE_CLASS.equals(page.getClass().getName()))
                {
                    for (Listener listener : stock)
                        listener.handleEvent(event);
                    return;
                }
                if (ConfigSearchReplace.searchAndReplace(page))
                    Global.invoke(dialog, "close"); //$NON-NLS-1$
            });
        }
    }

    private static final class GitSearchPagePatch
    {
        static final String PAGE_CLASS = "org.eclipse.egit.ui.internal.search.CommitSearchPage"; //$NON-NLS-1$
        private static final String PATCHED_KEY = "tormozit.gitSearchIrLink"; //$NON-NLS-1$
        private static final String AREA_KEY = "tormozit.gitChangeSearchArea"; //$NON-NLS-1$
        private static final String BUTTON_KEY = "tormozit.gitChangeSearchButton"; //$NON-NLS-1$
        private static final String KEY_ENABLED = "gitChangeSearch.enabled"; //$NON-NLS-1$
        private static final String KEY_MASKS = "gitChangeSearch.masks"; //$NON-NLS-1$
        private static final String KEY_MASK = "gitChangeSearch.mask"; //$NON-NLS-1$
        private static final int MASK_HISTORY_SIZE = 10;
        /** Штатные флажки группы «Область» — область «Изменения файлов» им альтернативна. */
        private static final String[] SCOPE_FIELDS = { "searchMessageButton", "searchAuthorButton", //$NON-NLS-1$ //$NON-NLS-2$
            "searchCommitterButton", "searchCommitButton", "searchTreeButton", "searchParentsButton" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

        private GitSearchPagePatch()
        {
        }

        /** @return {@code false}, если страница ещё не создана (нужна повторная попытка) */
        static boolean patch(Shell shell, Object dialog, Object page)
        {
            if (!(Global.getField(page, "patternCombo") instanceof Combo combo) || combo.isDisposed()) //$NON-NLS-1$
                return false;
            // последний флажок первой строки группы «Область» — ссылка встаёт справа от него
            if (!(Global.getField(page, "searchCommitterButton") instanceof Button anchor) //$NON-NLS-1$
                || anchor.isDisposed())
                return false;
            Composite group = anchor.getParent();
            if (group.getData(PATCHED_KEY) != null)
            {
                // повторный показ страницы: штатная проверка уже пересчитала доступность «Найти»
                if (shell.getData(AREA_KEY) instanceof ChangesArea area)
                    area.applyOkStatus();
                return true;
            }
            group.setData(PATCHED_KEY, Boolean.TRUE);

            IWorkbenchPage workbenchPage = Global.getActivePage();
            IProject project = Global.getActiveProject(
                workbenchPage != null ? workbenchPage.getActivePart() : null, false);
            if (!(group.getLayout() instanceof GridLayout grid))
                return true;
            if (IrGitFragmentSearchHandler.isGitProject(project))
                addIrLink(group, grid, anchor, combo, project);

            RepositoryMapping mapping = project != null ? RepositoryMapping.getMapping(project) : null;
            ChangesArea area = new ChangesArea(shell, dialog, page, combo,
                mapping != null ? mapping.getRepository() : null);
            area.create(group, grid.numColumns);
            shell.setData(AREA_KEY, area);
            interceptSearchButton(shell, dialog);
            group.getParent().layout(true, true);
            return true;
        }

        /**
         * Кнопка «Найти» общая для всех вкладок: её штатные слушатели снимаются и вызываются из
         * нашего, если область «Изменения файлов» не включена или открыта другая вкладка.
         */
        private static void interceptSearchButton(Shell shell, Object dialog)
        {
            Object found = Global.invoke(dialog, "getButton", Integer.valueOf(0)); //$NON-NLS-1$
            Button search = found instanceof Button button ? button : shell.getDefaultButton();
            if (search == null || search.isDisposed() || search.getData(BUTTON_KEY) != null)
            {
                log("git search: search button not intercepted"); //$NON-NLS-1$
                return;
            }
            search.setData(BUTTON_KEY, Boolean.TRUE);
            Listener[] stock = search.getListeners(SWT.Selection);
            for (Listener listener : stock)
                search.removeListener(SWT.Selection, listener);
            search.addListener(SWT.Selection, event ->
            {
                Object page = getSelectedPage(dialog);
                if (shell.getData(AREA_KEY) instanceof ChangesArea area && area.page == page && area.isOn())
                {
                    area.launch();
                    return;
                }
                for (Listener listener : stock)
                    listener.handleEvent(event);
            });
        }

        /** Область «Изменения файлов»: флажок, поле маски имени файла и запуск поиска. */
        private static final class ChangesArea
        {
            private final Shell shell;
            private final Object dialog;
            final Object page;
            private final Combo patternCombo;
            /** Репозиторий активного проекта: режим работает с одним репозиторием. */
            private final Repository repository;
            private final List<Button> scopeButtons = new ArrayList<>();
            private final List<Boolean> scopeSelection = new ArrayList<>();
            private Button flag;
            private Label maskLabel;
            private Combo maskCombo;

            ChangesArea(Shell shell, Object dialog, Object page, Combo patternCombo, Repository repository)
            {
                this.shell = shell;
                this.dialog = dialog;
                this.page = page;
                this.patternCombo = patternCombo;
                this.repository = repository;
                for (String field : SCOPE_FIELDS)
                {
                    if (Global.getField(page, field) instanceof Button button && !button.isDisposed())
                        scopeButtons.add(button);
                }
            }

            boolean isOn()
            {
                return flag != null && !flag.isDisposed() && flag.getSelection();
            }

            void create(Composite group, int columns)
            {
                Composite row = new Composite(group, SWT.NONE);
                row.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, columns, 1));
                GridLayout rowLayout = new GridLayout(2, false);
                rowLayout.marginWidth = 0;
                rowLayout.marginHeight = 0;
                rowLayout.horizontalSpacing = 20;
                row.setLayout(rowLayout);

                flag = new Button(row, SWT.CHECK);
                flag.setFont(group.getFont());
                String repositoryName = repository != null
                    ? RepositoryUtil.INSTANCE.getRepositoryName(repository) : null;
                flag.setText(repositoryName != null
                    ? "Изменения файлов (репозиторий «" + repositoryName + "»)"
                    : "Изменения файлов");
                String flagTip = repositoryName != null
                    ? "Искать текст в изменениях файлов коммитов репозитория активного проекта. "
                        + "Найденные коммиты показывает панель «История Git». Остальные области и "
                        + "список репозиториев при этом не используются. Нужен установленный Git"
                    : "Активный проект не подключён к Git — искать в изменениях файлов негде";
                flag.setToolTipText(TooltipText.wrap(flag, flagTip + Global.pluginSignForTooltip()));
                flag.setEnabled(repository != null);
                if (repository == null) // недоступный флажок свою подсказку не показывает
                    row.setToolTipText(flag.getToolTipText());

                Composite maskHost = new Composite(row, SWT.NONE);
                maskHost.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
                GridLayout maskLayout = new GridLayout(2, false);
                maskLayout.marginWidth = 0;
                maskLayout.marginHeight = 0;
                maskHost.setLayout(maskLayout);
                maskLabel = new Label(maskHost, SWT.NONE);
                maskLabel.setFont(group.getFont());
                maskLabel.setText("Маска имени файла:");
                maskCombo = new Combo(maskHost, SWT.DROP_DOWN | SWT.BORDER);
                maskCombo.setFont(group.getFont());
                GridData maskData = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
                maskData.widthHint = 220;
                maskCombo.setLayoutData(maskData);
                String[] masks = getDialogSettings().getArray(KEY_MASKS);
                if (masks != null)
                    maskCombo.setItems(masks);
                // значение последнего поиска; пустое тоже запоминается — поиск был по всем файлам
                String lastMask = getDialogSettings().get(KEY_MASK);
                if (lastMask != null)
                    maskCombo.setText(lastMask);
                String maskTip = TooltipText.wrap(maskCombo,
                    "Искать только в файлах, путь которых подходит под маску. Несколько масок — "
                        + "через «|», например: *.bsl|Справочники. Маска без «*» ищется как часть пути. "
                        + "Пусто — во всех файлах. Доступно для области «Изменения файлов»"
                        + Global.pluginSignForTooltip());
                maskLabel.setToolTipText(maskTip);
                maskCombo.setToolTipText(maskTip);
                maskHost.setToolTipText(maskTip); // для недоступного поля

                flag.addListener(SWT.Selection, e -> applyMode(flag.getSelection()));
                // штатные слушатели этих же полей срабатывают раньше и гасят «Найти» из-за пустой области
                Listener recheck = e -> applyOkStatus();
                patternCombo.addListener(SWT.Modify, recheck);
                patternCombo.addListener(SWT.Selection, recheck);
                for (String field : new String[] { "isRegExButton", "isCaseSensitiveButton" }) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    if (Global.getField(page, field) instanceof Button button && !button.isDisposed())
                        button.addListener(SWT.Selection, recheck);
                }

                if (Global.getField(page, "isRegExButton") instanceof Button regex && !regex.isDisposed()) //$NON-NLS-1$
                {
                    // состав проверен прогоном git log -G на Git для Windows
                    String stock = regex.getToolTipText();
                    regex.setToolTipText(TooltipText.wrap(regex,
                        (stock == null || stock.isBlank() ? "" : stock + "\n\n") //$NON-NLS-1$ //$NON-NLS-2$
                            + "Для области «Изменения файлов» выражение разбирает сам Git, а не Java — "
                            + "расширенный синтаксис POSIX.\n"
                            + "Работают: группы и варианты (а|б), повторы {1,2}, [0-9], \\w, \\s, \\b, ^ и $.\n"
                            + "Не работают: \\d (пишите [0-9]) и (?i).\n"
                            + "Русская буква для Git — два символа: точка «.» ей не соответствует, диапазоны "
                            + "вида [а-я] ненадёжны, регистр русских букв учитывается всегда, даже без "
                            + "пометки «С учётом регистра».\n"
                            + "Подсветка найденного использует синтаксис Java и на таких выражениях может "
                            + "расходиться с найденным" + Global.pluginSignForTooltip()));
                }

                maskLabel.setEnabled(false);
                maskCombo.setEnabled(false);
                if (repository != null && getDialogSettings().getBoolean(KEY_ENABLED))
                {
                    flag.setSelection(true);
                    applyMode(true);
                }
            }

            private void applyMode(boolean on)
            {
                for (int i = 0; i < scopeButtons.size(); i++)
                {
                    Button button = scopeButtons.get(i);
                    if (button.isDisposed())
                        continue;
                    if (on)
                    {
                        while (scopeSelection.size() <= i)
                            scopeSelection.add(Boolean.FALSE);
                        scopeSelection.set(i, Boolean.valueOf(button.getSelection()));
                        button.setSelection(false);
                    }
                    else if (i < scopeSelection.size())
                        button.setSelection(scopeSelection.get(i).booleanValue());
                    button.setEnabled(!on);
                }
                // режим работает с одним репозиторием — активного проекта
                if (Global.getField(page, "repositoryGroup") instanceof Composite repositories //$NON-NLS-1$
                    && !repositories.isDisposed())
                {
                    for (Control child : repositories.getChildren())
                        child.setEnabled(!on);
                }
                maskLabel.setEnabled(on);
                maskCombo.setEnabled(on);
                getDialogSettings().put(KEY_ENABLED, on);
                applyOkStatus();
            }

            /** Доступность «Найти»: штатная проверка требует штатную область и репозитории из списка. */
            void applyOkStatus()
            {
                if (flag == null || flag.isDisposed())
                    return;
                if (!flag.getSelection())
                {
                    Global.invoke(page, "updateOKStatus"); //$NON-NLS-1$
                    return;
                }
                String problem = ""; //$NON-NLS-1$
                boolean ok = !patternCombo.getText().isEmpty();
                if (ok && Global.getField(page, "isRegExButton") instanceof Button regex //$NON-NLS-1$
                    && regex.getSelection())
                {
                    try
                    {
                        Pattern.compile(patternCombo.getText());
                    }
                    catch (java.util.regex.PatternSyntaxException e)
                    {
                        ok = false;
                        problem = e.getDescription();
                    }
                }
                Global.invoke(page, "statusMessage", Boolean.valueOf(!problem.isEmpty()), problem); //$NON-NLS-1$
                Global.invoke(Global.invoke(page, "getContainer"), //$NON-NLS-1$
                    "setPerformActionEnabled", Boolean.valueOf(ok)); //$NON-NLS-1$
            }

            void launch()
            {
                String mask = maskCombo.getText().trim();
                getDialogSettings().put(KEY_MASK, mask);
                rememberMask(mask);
                GitChangeSearch.Query query = new GitChangeSearch.Query(patternCombo.getText(), mask,
                    isChecked("isCaseSensitiveButton"), isChecked("isRegExButton"), //$NON-NLS-1$ //$NON-NLS-2$
                    isChecked("searchAllBranchesButton")); //$NON-NLS-1$
                Display display = shell.getDisplay();
                rememberText(query.text());
                Global.call(dialog, "close"); //$NON-NLS-1$
                GitChangeSearch.Session session = GitChangeSearch.start(repository, query);
                display.asyncExec(() -> GitHistoryHook.showChangeSearch(session));
            }

            /**
             * Искомый текст — в историю штатного поля «Содержит текст». Её пополняет только штатный
             * {@code newQuery()} (вызывается из {@code performAction}, который мы обходим), а на диск
             * пишет {@code dispose()} страницы. Запись берёт состояние флажков — на время вызова
             * возвращаем штатным областям их прежние пометки: выбор такой записи из истории вне
             * нашего режима иначе снял бы все области.
             */
            private void rememberText(String text)
            {
                for (int i = 0; i < scopeButtons.size() && i < scopeSelection.size(); i++)
                {
                    if (!scopeButtons.get(i).isDisposed())
                        scopeButtons.get(i).setSelection(scopeSelection.get(i).booleanValue());
                }
                try
                {
                    // без повторов: штатный код дописывает запись в начало, не убирая прежнюю с тем же текстом
                    if (Global.getField(page, "fPreviousSearchPatterns") instanceof List<?> previous) //$NON-NLS-1$
                        previous.removeIf(settings -> text.equals(Global.call(settings, "getTextPattern"))); //$NON-NLS-1$
                    Global.invoke(page, "newQuery"); //$NON-NLS-1$
                }
                catch (RuntimeException e)
                {
                    log("git search: text history failed: " + e); //$NON-NLS-1$
                }
            }

            private boolean isChecked(String field)
            {
                return Global.getField(page, field) instanceof Button button && !button.isDisposed()
                    && button.getSelection();
            }

            private static void rememberMask(String mask)
            {
                if (mask.isEmpty())
                    return;
                List<String> masks = new ArrayList<>();
                masks.add(mask);
                String[] previous = getDialogSettings().getArray(KEY_MASKS);
                if (previous != null)
                {
                    for (String item : previous)
                    {
                        if (!item.equals(mask) && masks.size() < MASK_HISTORY_SIZE)
                            masks.add(item);
                    }
                }
                getDialogSettings().put(KEY_MASKS, masks.toArray(new String[0]));
            }
        }

        private static void addIrLink(Composite group, GridLayout grid, Button anchor, Combo combo, IProject project)
        {
            // отдельная колонка справа от флажков, на высоту обеих их строк
            grid.numColumns++;
            Link link = new Link(group, SWT.NONE);
            link.setFont(group.getFont());
            link.setText("<a>Поиск в текстах изменений ИР</a>");
            link.setToolTipText(TooltipText.wrap(link,
                "Искать текст из поля «Содержит текст» в текстах изменений истории Git проекта «"
                    + project.getName() + "» через приложение ИР. Штатный поиск просматривает только "
                    + "реквизиты коммитов" + Global.pluginSignForTooltip()));
            link.moveBelow(anchor);
            GridData data = new GridData(SWT.BEGINNING, SWT.CENTER, false, false, 1, 2);
            data.horizontalIndent = 20;
            link.setLayoutData(data);
            link.addListener(SWT.Selection,
                e -> IrGitFragmentSearchHandler.findText(project, combo.getText()));
        }
    }

    /** Штатный запрос по всем проектам со своим состоянием диалога. */
    static void searchAllProjects(String text, boolean wholeWord) throws Exception
    {
        startConfigurationSearch(text, wholeWord, null, null);
    }

    static void searchPlatformMember(String member, String qualifiedName, String receiverType)
        throws Exception
    {
        startConfigurationSearch(member, true, "Ссылки на \"" + qualifiedName + "\"", //$NON-NLS-1$ //$NON-NLS-2$
            BslOccurrenceContextResolver.platformMemberSought(receiverType));
    }

    static BslOccurrenceContextResolver.Sought platformMemberTarget(ISearchQuery query)
    {
        return PLATFORM_MEMBER_QUERIES.get(query);
    }

    private static void startConfigurationSearch(String text, boolean wholeWord, String resultLabel,
        BslOccurrenceContextResolver.Sought target) throws Exception
    {
        String base = "com._1c.g5.v8.dt.internal.search.ui."; //$NON-NLS-1$
        Bundle bundle = org.eclipse.core.runtime.Platform.getBundle("com._1c.g5.v8.dt.search.ui"); //$NON-NLS-1$
        if (bundle == null)
            throw new IllegalStateException("Поиск по конфигурации недоступен.");
        Class<?> pluginClass = bundle.loadClass(base + "SearchUIPlugin"); //$NON-NLS-1$
        Object plugin = pluginClass.getMethod("getDefault").invoke(null); //$NON-NLS-1$
        Injector injector = (Injector)pluginClass.getMethod("getInjector").invoke(plugin); //$NON-NLS-1$
        Class<?> storeClass = bundle.loadClass(base + "dialog.ConfigurationSearchDialogStore"); //$NON-NLS-1$
        DataBindingContext context = new DataBindingContext(DisplayRealm.getRealm(Display.getCurrent()));
        Object input;
        try
        {
            Object store = storeClass.getConstructor(DataBindingContext.class, IDialogSettings.class,
                IV8ProjectManager.class).newInstance(context, new DialogSettings(SETTINGS_SECTION),
                    injector.getInstance(IV8ProjectManager.class));
            setSearchValue(store, "getSearchText", text); //$NON-NLS-1$
            Object nativeWholeWord = Global.invoke(store, "getWholeWordValue"); //$NON-NLS-1$
            if (nativeWholeWord != null && !Global.invokeVoid(nativeWholeWord, "setValue", wholeWord)) //$NON-NLS-1$
                throw new IllegalStateException("Не удалось задать режим «Слово целиком».");
            enableSearchCategories(store, "getSearchFor", SearchFor.values(), null); //$NON-NLS-1$
            enableSearchCategories(store, "getSearchIn", SearchIn.values(), target != null ? SearchIn.MODULES : null); //$NON-NLS-1$
            if (!Global.invokeVoid(store, "setAllSearchTypeScope", true) //$NON-NLS-1$
                || !Global.invokeVoid(store, "setAllSearchProjectScope", true)) //$NON-NLS-1$
                throw new IllegalStateException("Не удалось задать область поиска.");
            Class<?> inputClass = bundle.loadClass(base + "text.TextSearchInput"); //$NON-NLS-1$
            input = inputClass.getConstructor(storeClass).newInstance(store);
        }
        finally
        {
            context.dispose();
        }

        Object executor = injector.getInstance(bundle.loadClass(base + "text.TextSearchQueryExecutor")); //$NON-NLS-1$
        Class<?> queryClass = bundle.loadClass(base + "SearchQuery"); //$NON-NLS-1$
        Class<?> inputInterface = bundle.loadClass(base + "ISearchInput"); //$NON-NLS-1$
        ISearchQuery query = (ISearchQuery)injector.getInstance(queryClass);
        Object displayInput = resultLabel == null ? input
            : Proxy.newProxyInstance(inputInterface.getClassLoader(), new Class<?>[] {inputInterface},
                (proxy, method, args) -> "getLabel".equals(method.getName()) ? resultLabel : method.invoke(input, args)); //$NON-NLS-1$
        queryClass.getMethod("init", inputInterface, //$NON-NLS-1$
            bundle.loadClass(base + "ISearchQueryExecutor")) //$NON-NLS-1$
            .invoke(query, displayInput, wrapExecutor(executor, false, wholeWord, null, target != null ? input : null));
        if (target != null)
            PLATFORM_MEMBER_QUERIES.put(query, target);
        NewSearchUI.runQueryInBackground(query);
    }

    private static void setSearchValue(Object store, String getter, Object value)
    {
        if (!Global.invokeVoid(Global.invoke(store, getter), "setValue", value)) //$NON-NLS-1$
            throw new IllegalStateException("Не удалось задать текст поиска.");
    }

    @SuppressWarnings("unchecked")
    private static <T extends Enum<T>> void enableSearchCategories(Object store, String getter, T[] categories, T only)
    {
        Map<T, Boolean> options = (Map<T, Boolean>)Global.invoke(store, getter);
        for (T category : categories)
            options.put(category, only == null || category == only);
    }

    private static void patchExecutor(Object page)
    {
        Object origExecProvider = Global.getField(page, "searchExecutorProvider");
        if (origExecProvider == null)
        {
            log("searchExecutorProvider is null");
            return;
        }
        try
        {
            Object proxyProvider = createExecutorProviderProxy(origExecProvider);
            Global.setFieldForce(page, "searchExecutorProvider", proxyProvider);
            log("executor provider patched");
        }
        catch (Exception e)
        {
            log("patchExecutor error: " + e);
        }
    }

    private static Object createExecutorProviderProxy(Object origExecProvider) throws Exception
    {
        ClassLoader cl = ConfigSearchDialogHook.class.getClassLoader();

        Class<?> providerInterface = null;
        for (String cn : new String[] {
            "com.google.inject.Provider",
            "javax.inject.Provider",
            "jakarta.inject.Provider"
        }) {
            try { providerInterface = Class.forName(cn); break; } catch (Exception ignored) {}
        }
        if (providerInterface == null)
        {
            log("cannot find Provider interface");
            return origExecProvider;
        }

        return Proxy.newProxyInstance(cl, new Class[] { providerInterface },
            (proxy, method, args) ->
            {
                if ("get".equals(method.getName()))
                {
                    Object executor = method.invoke(origExecProvider, args);
                    if (executor == null)
                        return null;
                    return wrapExecutor(executor, getDialogSettings().getBoolean(KEY_REGULAR_EXPRESSION),
                        getDialogSettings().getBoolean(KEY_WHOLE_WORD), SearchScopeGroup.refs(), null);
                }
                return method.invoke(origExecProvider, args);
            });
    }

    private static Object wrapExecutor(Object executor, boolean regularExpression, boolean legacyWholeWord,
        Map<String, List<String>> scopeRefs, Object searchInput)
    {
        // Провайдер вызывается при создании запроса в UI: повторный поиск сохраняет его режим,
        // даже если в другом окне пользователь уже изменил флажки.
        ClassLoader cl = executor.getClass().getClassLoader();
        final ClassLoader executorCL = cl != null ? cl
            : ConfigSearchDialogHook.class.getClassLoader();
        Class<?>[] interfaces = executor.getClass().getInterfaces();
        if (interfaces == null || interfaces.length == 0)
            return executor;
        return Proxy.newProxyInstance(executorCL, interfaces,
            (proxy, method, args) ->
            {
                if ("run".equals(method.getName()) && args != null && args.length == 3)
                {
                    if (searchInput != null)
                        args[0] = searchInput;
                    Object input = args[0];
                    boolean wholeWord = !(Global.invoke(input, "isWholeWord") instanceof Boolean) && legacyWholeWord;
                    NStrCategory nstr = NStrCategory.forInput(input);
                    try
                    {
                        String wordFilter = null;
                        boolean caseSensitive = false;
                        if (!regularExpression && (wholeWord || scopeRefs != null))
                        {
                            String sq = (String) Global.invoke(input, "getSearchString");
                            boolean wildcards = sq != null && (sq.contains("?") || sq.contains("*"));
                            wordFilter = wholeWord && sq != null && !wildcards ? sq : null;
                            caseSensitive =
                                Boolean.TRUE.equals(Global.invoke(input, "isCaseSensitive"));
                        }
                        if (wordFilter != null || scopeRefs != null || nstr != null)
                            args[1] = createFilteredCollector(
                                args[1], wordFilter, caseSensitive, scopeRefs, nstr, executorCL);
                        if (regularExpression)
                        {
                            RegexSearch.run(executor, input, (ISearchResultCollector) args[1],
                                (IProgressMonitor) args[2]);
                            return null;
                        }
                        return method.invoke(executor, args);
                    }
                    finally
                    {
                        if (nstr != null)
                            nstr.restore(input);
                    }
                }
                return method.invoke(executor, args);
            });
    }

    private static Object createFilteredCollector(Object origCollector, String searchString,
        boolean caseSensitive, Map<String, List<String>> scopeRefs, NStrCategory nstr, ClassLoader cl)
        throws Exception
    {
        Class<?> iface = Class.forName(
            "com._1c.g5.v8.dt.search.core.ISearchResultCollector");
        ClassLoader ifaceCL = iface.getClassLoader();
        if (ifaceCL == null)
            ifaceCL = cl;
        SearchSetMembership membership = scopeRefs != null ? new SearchSetMembership(scopeRefs,
            (SearchScopeGroup.mode() == SearchScopeGroup.ScopeMode.CURRENT_OBJECT
                || SearchScopeGroup.mode() == SearchScopeGroup.ScopeMode.NAVIGATOR)) : null;
        return Proxy.newProxyInstance(ifaceCL, new Class[] { iface },
            (proxy, method, args) ->
            {
                if ("addMatch".equals(method.getName()) && args != null && args.length == 1)
                {
                    if (accept(args[0], searchString, caseSensitive, membership, nstr))
                        return method.invoke(origCollector, args);
                    return null;
                }
                if ("addMatches".equals(method.getName()) && args != null && args.length == 1)
                {
                    Collection<?> matches = (Collection<?>) args[0];
                    List<Object> filtered = new ArrayList<>();
                    for (Object m : matches)
                        if (accept(m, searchString, caseSensitive, membership, nstr))
                            filtered.add(m);
                    if (filtered.size() == matches.size())
                        return method.invoke(origCollector, args);
                    return method.invoke(origCollector, new Object[] { filtered });
                }
                return method.invoke(origCollector, args);
            });
    }

    /** Режим принадлежит запросу, а не текущему состоянию флажка в другом окне поиска. */
    static boolean isRegularExpressionInput(Object input)
    {
        synchronized (RegexSearch.INPUTS)
        {
            return RegexSearch.INPUTS.containsKey(input);
        }
    }

    /**
     * Регулярные выражения Java (#1046). Файлы читаются целиком, без полнотекстового индекса;
     * свойства модели обходит штатный TextModelSearcher, затем их полный текст проверяет Matcher.
     * Сигнатуры и предикаты проверены в search.core 12.3.100.v202605050943 и 14.0.0.v202610211527.
     */
    private static final class RegexSearch
    {
        private static final Map<Object, Boolean> INPUTS = new WeakHashMap<>();
        private static final Pattern FULL_TEXT = Pattern.compile("\\A[\\s\\S]*\\z");

        private RegexSearch() {}

        /** В EDT 2026 флажок уже штатный: определяем его по привязке к getWholeWordValue(). */
        static Button nativeWholeWordButton(Object page)
        {
            Object store = Global.getField(page, "searchData");
            Object value = Global.invoke(store, "getWholeWordValue");
            Object support = Global.getField(page, "bindingSupport");
            if (value != null && Global.invoke(support, "getDBContext") instanceof DataBindingContext context)
                for (Object candidate : context.getBindings())
                    if (candidate instanceof Binding binding && binding.getModel() == value
                        && binding.getTarget() instanceof ISWTObservableValue<?> target
                        && target.getWidget() instanceof Button button)
                        return button;
            return null;
        }

        @SuppressWarnings("unchecked")
        static void install(Object page, Composite parent, Button wholeWord, IDialogSettings settings)
        {
            Button button = new Button(parent, SWT.CHECK);
            button.moveAbove(wholeWord);
            button.setText("Регулярное выражение");
            button.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
            button.setSelection(settings.getBoolean(KEY_REGULAR_EXPRESSION));
            button.setToolTipText(TooltipText.wrap(button,
                "Искать по регулярному выражению Java в полных текстах файлов и свойствах объектов. "
                    + "Поддерживаются границы слов, проверки соседнего текста и многострочные совпадения. "
                    + "Поиск может занимать больше времени" + Global.pluginSignForTooltip()));
            try
            {
                Object support = Global.getField(page, "bindingSupport");
                if (!(Global.invoke(support, "getDBContext") instanceof DataBindingContext context))
                    throw new IllegalStateException("Нет контекста привязки строки поиска");
                Object store = Global.getField(page, "searchData");
                Runnable updateWholeWord = () -> wholeWord.setEnabled(!button.getSelection());
                Object enabled = Global.invoke(store, "getWholeWordEnable");
                for (Object candidate : context.getBindings())
                    if (candidate instanceof Binding binding && enabled != null && binding.getModel() == enabled
                        && binding.getTarget() instanceof ISWTObservableValue<?> target
                        && target.getWidget() == wholeWord
                        && Global.getField(binding, "modelToTarget") instanceof UpdateValueStrategy<?, ?> raw)
                    {
                        UpdateValueStrategy<Boolean, Boolean> strategy = (UpdateValueStrategy<Boolean, Boolean>) raw;
                        strategy.setConverter(IConverter.create(Boolean.class, Boolean.class,
                            value -> Boolean.TRUE.equals(value) && !button.getSelection()));
                        updateWholeWord = binding::updateModelToTarget;
                        break;
                    }
                Runnable refreshWholeWord = updateWholeWord;
                Object searchText = Global.invoke(store, "getSearchText");
                for (Object candidate : context.getBindings())
                {
                    if (!(candidate instanceof Binding binding) || binding.getModel() != searchText
                        || !(binding.getTarget() instanceof ISWTObservableValue<?> target)
                        || !(target.getWidget() instanceof Combo combo)
                        || !(Global.getField(binding, "targetToModel") instanceof UpdateValueStrategy<?, ?> raw))
                        continue;
                    UpdateValueStrategy<Object, Object> strategy = (UpdateValueStrategy<Object, Object>) raw;
                    IValidator<Object> stock = (IValidator<Object>) Global.getField(strategy, "afterGetValidator");
                    strategy.setAfterGetValidator(value -> {
                        if (!button.getSelection())
                            return stock != null ? stock.validate(value) : ValidationStatus.ok();
                        try
                        {
                            compile(String.valueOf(value), true);
                            return ValidationStatus.ok();
                        }
                        catch (PatternSyntaxException e)
                        {
                            return ValidationStatus.error("Ошибка регулярного выражения: " + e.getDescription()
                                + (e.getIndex() >= 0 ? " (позиция " + (e.getIndex() + 1) + ")" : ""));
                        }
                    });
                    button.addListener(SWT.Selection, event -> {
                        settings.put(KEY_REGULAR_EXPRESSION, button.getSelection());
                        refreshWholeWord.run();
                        binding.updateTargetToModel();
                    });
                    refreshWholeWord.run();
                    binding.updateTargetToModel();
                    return;
                }
                throw new IllegalStateException("Не найдена привязка строки поиска");
            }
            catch (RuntimeException e)
            {
                settings.put(KEY_REGULAR_EXPRESSION, false);
                button.setSelection(false);
                button.setEnabled(false);
                wholeWord.setEnabled(true);
            }
        }

        private static Pattern compile(String expression, boolean caseSensitive)
        {
            return Pattern.compile(expression, Pattern.MULTILINE
                | (caseSensitive ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        }

        static void run(Object executor, Object input, ISearchResultCollector target,
            IProgressMonitor monitor) throws Exception
        {
            synchronized (INPUTS)
            {
                INPUTS.put(input, Boolean.TRUE);
            }
            String expression = (String) required(input, "getSearchString");
            Pattern pattern = compile(expression, Boolean.TRUE.equals(required(input, "isCaseSensitive")));
            TextSearchScopeSettings scope = new TextSearchScopeSettings()
                .addSearchFor(inputSet(input, "getSearchFors"))
                .addSearchIn(inputSet(input, "getSearchIns"))
                .addSearchScope(inputSet(input, "getSearchScopes"))
                .addDtProjects(inputSet(input, "getProjects"));
            IBmModelManager models = (IBmModelManager) Global.getField(executor, "bmModelManager");
            IExternalPropertyManagerRegistry registry =
                (IExternalPropertyManagerRegistry) Global.getField(executor, "managerRegistry");
            if (models == null || registry == null)
                throw new IllegalStateException("Не доступны службы поиска по модели EDT");
            ISearchResultCollector collector = new ISearchResultCollector()
            {
                @Override
                public void addMatch(Match match)
                {
                    checkCanceled(monitor);
                    target.addMatch(match);
                }

                @Override
                public void addMatches(Collection<Match> matches)
                {
                    for (Match match : matches)
                        addMatch(match);
                }
            };
            for (IProject project : scope.getProjects())
            {
                checkCanceled(monitor);
                IBmModel model = models.getModel(project);
                if (model == null)
                    throw new IllegalStateException("Нет модели проекта " + project.getName());
                monitor.subTask("Поиск по регулярному выражению: " + project.getName());
                searchFiles(project, model, scope, pattern, collector, monitor);
                searchModel(executor, model, registry.getExternalPropertyManager(model), scope, pattern,
                    collector, monitor);
            }
        }

        private static void searchFiles(IProject project, IBmModel model, TextSearchScopeSettings scope,
            Pattern pattern, ISearchResultCollector collector, IProgressMonitor monitor)
            throws Exception
        {
            if (!scope.getSearchFors().isEmpty() && !scope.getSearchFors().contains(SearchFor.LANGUAGE_ELEMENTS))
                return;
            Class<?> contextClass = coreClass("text.TextSearchFileContextProvider");
            Object context = contextClass.getField("INSTANCE").get(null);
            Method searchIn = contextClass.getMethod("getFileSearchIn", IFile.class);
            Method searchScope = contextClass.getMethod("getFileSearchScopes", IFile.class);
            List<IFile> files = new ArrayList<>();
            var source = project.getFolder("src");
            if (!source.isAccessible())
                throw new IllegalStateException("Нет каталога исходников " + source.getFullPath());
            source.accept(resource -> {
                checkCanceled(monitor);
                if (resource instanceof IFile file)
                {
                    String extension = file.getFileExtension();
                    if ("bsl".equalsIgnoreCase(extension) || "html".equalsIgnoreCase(extension)
                        || "txt".equalsIgnoreCase(extension))
                        files.add(file);
                }
                return true;
            });
            for (IFile file : files)
            {
                checkCanceled(monitor);
                Object in = searchIn.invoke(context, file);
                Object type = searchScope.invoke(context, file);
                if (!scope.getSearchIns().isEmpty() && !scope.getSearchIns().contains(in)
                    || !scope.getSearchScopes().isEmpty() && !scope.getSearchScopes().contains(type))
                    continue;
                String text;
                try (var stream = file.getContents(true))
                {
                    text = new String(stream.readAllBytes(), java.nio.charset.Charset.forName(file.getCharset(true)));
                }
                org.eclipse.jface.text.Document document = new org.eclipse.jface.text.Document(text);
                Matcher matcher = pattern.matcher(new CancelableText(text, monitor));
                while (matcher.find())
                {
                    checkCanceled(monitor);
                    int line = document.getLineOfOffset(matcher.start());
                    int start = document.getLineOffset(line);
                    int lastLine = document.getLineOfOffset(matcher.end());
                    org.eclipse.jface.text.IRegion end = document.getLineInformation(lastLine);
                    String excerpt = text.substring(start, Math.max(matcher.end(), end.getOffset() + end.getLength()));
                    collector.addMatch(new TextSearchFileMatch(model, file, excerpt, matcher.start() - start,
                        matcher.end() - matcher.start(), matcher.start(), line + 1L));
                }
            }
        }

        private static void searchModel(Object executor, IBmModel model, IExternalPropertyManager external,
            TextSearchScopeSettings scope, Pattern pattern, ISearchResultCollector collector,
            IProgressMonitor monitor) throws Exception
        {
            Predicate<EClass> types = classPredicate("SearchInPredicatesProvider", scope.getSearchIns())
                .and(classPredicate("SearchScopePredicatesProvider", scope.getSearchScopes()));
            var excludedField = Class.forName("com._1c.g5.v8.dt.search.core.TextSearcher",
                true, Match.class.getClassLoader()).getDeclaredField("EXCLUDED_ECLASSES");
            excludedField.setAccessible(true);
            Collection<?> excluded = (Collection<?>) excludedField.get(null);
            Map<Long, EClass> ids = model.executeReadonlyTask(new AbstractBmTask<Map<Long, EClass>>("comfort.regex.ids")
            {
                @Override
                public Map<Long, EClass> execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
                {
                    Map<Long, EClass> result = new java.util.LinkedHashMap<>();
                    var classes = transaction.getTopObjectEClasses();
                    while (classes.hasNext())
                    {
                        checkCanceled(monitor);
                        EClass type = classes.next();
                        if (excluded.contains(type.getName()) || !types.test(type))
                            continue;
                        var objects = transaction.getTopObjectIdsByEClass(type);
                        while (objects.hasNext())
                        {
                            checkCanceled(monitor);
                            result.put(objects.next(), type);
                        }
                    }
                    return result;
                }
            }, true);
            if (ids == null)
                throw new IllegalStateException("Не получены объекты модели для поиска");
            Class<?> taskClass = Class.forName(
                "com._1c.g5.v8.dt.search.core.TextSearcher$ExecuteTextModelSearcher",
                true, Match.class.getClassLoader());
            Constructor<?> constructor;
            boolean lazyImport;
            try
            {
                constructor = taskClass.getDeclaredConstructor(long.class, EClass.class, IBmModel.class,
                    Pattern.class, Set.class, Set.class, Set.class, IExternalPropertyManager.class,
                    IDerivedDataManagerProvider.class, ISearchResultCollector.class);
                lazyImport = true;
            }
            catch (NoSuchMethodException oldEdt)
            {
                constructor = taskClass.getDeclaredConstructor(long.class, IBmModel.class, Pattern.class,
                    Set.class, Set.class, Set.class, IExternalPropertyManager.class, ISearchResultCollector.class);
                lazyImport = false;
            }
            constructor.setAccessible(true);
            Object derived = Global.getField(executor, "derivedDataManagerProvider");
            if (lazyImport && derived == null)
                throw new IllegalStateException("Не доступна служба загрузки табличных документов EDT");
            // Штатный обход выбирает свойства по категориям, типам и «Искать в». Получаем каждое
            // значение целиком: пользовательский Matcher работает с отменяемым CharSequence.
            ISearchResultCollector properties = new ISearchResultCollector()
            {
                @Override
                public void addMatch(Match match)
                {
                    checkCanceled(monitor);
                    if (!(match instanceof TextSearchModelMatch property))
                        throw new IllegalStateException("Неожиданный результат обхода свойств " + match);
                    String text = property.getText();
                    Matcher matcher = pattern.matcher(new CancelableText(text, monitor));
                    while (matcher.find())
                    {
                        checkCanceled(monitor);
                        collector.addMatch(new TextSearchModelMatch(model, text, property.getTopObjectId(),
                            property.getObjectId(), property.getFeature(), matcher.start(), matcher.end() - matcher.start()));
                    }
                }

                @Override
                public void addMatches(Collection<Match> matches)
                {
                    for (Match match : matches)
                        addMatch(match);
                }
            };
            for (Map.Entry<Long, EClass> entry : ids.entrySet())
            {
                checkCanceled(monitor);
                long id = entry.getKey();
                try
                {
                    Runnable task = (Runnable) (lazyImport
                        ? constructor.newInstance(id, entry.getValue(), model, FULL_TEXT, scope.getSearchFors(),
                            scope.getSearchIns(), scope.getSearchScopes(), external, derived, properties)
                        : constructor.newInstance(id, model, FULL_TEXT, scope.getSearchFors(),
                            scope.getSearchIns(), scope.getSearchScopes(), external, properties));
                    task.run();
                    checkCanceled(monitor);
                }
                catch (InvocationTargetException e)
                {
                    throw new IllegalStateException("Не удалось создать поиск в объекте " + id, e.getCause());
                }
            }
        }

        @SuppressWarnings("unchecked")
        private static Predicate<EClass> classPredicate(String provider, Collection<?> values) throws Exception
        {
            return (Predicate<EClass>) coreClass(provider).getMethod("getEClassPredicate", Collection.class)
                .invoke(null, values);
        }

        private static Class<?> coreClass(String name) throws ClassNotFoundException
        {
            return Class.forName("com._1c.g5.v8.dt.internal.search.core." + name,
                true, Match.class.getClassLoader());
        }

        @SuppressWarnings("unchecked")
        private static <T> Set<T> inputSet(Object input, String method)
        {
            return (Set<T>) required(input, method);
        }

        private static Object required(Object input, String method)
        {
            Object result = Global.invoke(input, method);
            if (result == null)
                throw new IllegalStateException("Нет параметра поиска " + method);
            return result;
        }

        private static void checkCanceled(IProgressMonitor monitor)
        {
            if (monitor.isCanceled() || Thread.currentThread().isInterrupted())
                throw new OperationCanceledException();
        }

        /** Позволяет отменить и длительный backtracking внутри одного Matcher.find(). */
        private static final class CancelableText implements CharSequence
        {
            private final String text;
            private final IProgressMonitor monitor;

            CancelableText(String text, IProgressMonitor monitor)
            {
                this.text = text;
                this.monitor = monitor;
            }

            @Override
            public int length() { return text.length(); }

            @Override
            public char charAt(int index)
            {
                checkCanceled(monitor);
                return text.charAt(index);
            }

            @Override
            public CharSequence subSequence(int start, int end)
            {
                return new CancelableText(text.substring(start, end), monitor);
            }

            @Override
            public String toString() { return text; }
        }
    }

    /**
     * Лежит ли смещение текста модуля внутри литерала-аргумента {@code НСтр()} — то же правило,
     * по которому поиск относит вхождение к «Строкам пользовательского интерфейса».
     */
    static boolean isInsideNStrLiteral(String content, int offset)
    {
        return NStrCategory.isNStrLiteral(content, offset);
    }

    private static boolean accept(Object match, String searchString, boolean caseSensitive,
        SearchSetMembership membership, NStrCategory nstr) throws Exception
    {
        boolean wholeWord = searchString == null || isWholeWordMatch(match, searchString, caseSensitive);
        boolean nstrOk = nstr == null || nstr.allows(match);
        boolean member = membership == null || membership.allows(match);
        if (!wholeWord)
            return false;
        if (!nstrOk)
            return false;
        if (!member)
            return false;
        return true;
    }

    /**
     * Строковые литералы — аргументы {@code НСтр()} в модулях относятся к категории «Строки
     * пользовательского интерфейса», а не «Языковые элементы» (issue #454).
     *
     * <p>Штатный индекс категорий внутри модуля не различает: каждая строка любого файла записана
     * с {@code searchFor = LANGUAGE_ELEMENTS} ({@code BaseTextSearchIndex.indexFile}), а категория
     * «Строки пользовательского интерфейса» модули не просматривает вовсе. Поэтому:
     * <ul>
     *   <li>отмечены только «Языковые элементы» — из результатов убираются вхождения внутри
     *       литералов {@code НСтр()};</li>
     *   <li>отмечены только «Строки пользовательского интерфейса» — на время поиска в запрос
     *       добавляется {@code LANGUAGE_ELEMENTS} (иначе модули не попадут в выборку), а сборщик
     *       оставляет из файлов только литералы {@code НСтр()}, из модели — только реквизиты,
     *       проходящие штатный предикат исходного набора категорий;</li>
     *   <li>отмечены обе либо ни одна из двух — поиск не меняется.</li>
     * </ul>
     * Принадлежность литералу — лексически по тексту модуля (согласовано): Xtext-разбор каждого
     * модуля с вхождениями замедлил бы поиск в разы.
     *
     * <p>Так же между категориями перенесены служебные строки метаданных (issue #757): штатно к
     * «Строкам пользовательского интерфейса» отнесены маски, имена и выражения внешних источников
     * данных, имена предопределённых элементов — пользователь их не видит. Они ищутся по пометке
     * «Языковые элементы»; в «Строках пользовательского интерфейса» остаются тексты из
     * {@link UserTextSpellCheck#isUserText}. Для этого в запрос на время поиска добавляется вторая
     * категория пары, а сборщик оставляет реквизиты своей.
     */
    private static final class NStrCategory
    {
        private static final String INPUT_CLASS =
            "com._1c.g5.v8.dt.internal.search.ui.text.TextSearchInput"; //$NON-NLS-1$
        private static final String INPUT_FIELD = "searchFors"; //$NON-NLS-1$
        private static final String PREDICATES_CLASS =
            "com._1c.g5.v8.dt.internal.search.core.SearchForPredicatesProvider"; //$NON-NLS-1$
        private static final String LABELS_CLASS = "com._1c.g5.v8.dt.search.ui.SearchLabels"; //$NON-NLS-1$

        /** {@code true} — из модулей нужны только литералы НСтр(); {@code false} — всё, кроме них. */
        private final boolean onlyNStr;
        /** Исходный набор категорий, подменённый на время поиска; {@code null} — не подменялся. */
        private final Object originalSearchFors;
        /** Штатный предикат реквизитов исходного набора категорий; {@code null} — набор не подменялся. */
        private final Predicate<EAttribute> originalAttributes;
        /** Штатный предикат реквизитов одной категории «Строки пользовательского интерфейса». */
        private final Predicate<EAttribute> uiStringsAttributes;

        private NStrCategory(boolean onlyNStr, Object originalSearchFors,
            Predicate<EAttribute> originalAttributes, Predicate<EAttribute> uiStringsAttributes)
        {
            this.onlyNStr = onlyNStr;
            this.originalSearchFors = originalSearchFors;
            this.originalAttributes = originalAttributes;
            this.uiStringsAttributes = uiStringsAttributes;
        }

        /** @return {@code null}, если для этого поиска разделять литералы НСтр() не требуется */
        static NStrCategory forInput(Object input)
        {
            if (input == null || !INPUT_CLASS.equals(input.getClass().getName()))
                return null;
            if (!(Global.getField(input, INPUT_FIELD) instanceof Set<?> searchFors))
                return null;
            boolean language = searchFors.contains(SearchFor.LANGUAGE_ELEMENTS);
            boolean uiStrings = searchFors.contains(SearchFor.UI_STRINGS);
            if (language == uiStrings)
                return null;
            // Без предикатов или подмены набора остаётся прежнее деление: только по литералам НСтр().
            NStrCategory literalsOnly = language ? new NStrCategory(false, null, null, null) : null;
            Predicate<EAttribute> attributes = attributePredicate(searchFors);
            Predicate<EAttribute> uiStringsOnly = attributePredicate(Set.of(SearchFor.UI_STRINGS));
            if (attributes == null || uiStringsOnly == null)
                return literalsOnly;
            Set<Object> broadened = new HashSet<>(searchFors);
            broadened.add(language ? SearchFor.UI_STRINGS : SearchFor.LANGUAGE_ELEMENTS);
            if (!Global.setFieldForce(input, INPUT_FIELD, broadened))
                return literalsOnly;
            return new NStrCategory(uiStrings, searchFors, attributes, uiStringsOnly);
        }

        /** Вернуть исходный набор категорий — запрос можно выполнить повторно («Искать снова»). */
        void restore(Object input)
        {
            if (originalSearchFors != null)
                Global.setFieldForce(input, INPUT_FIELD, originalSearchFors);
        }

        boolean allows(Object match)
        {
            if (match instanceof TextSearchFileMatch fileMatch)
            {
                Boolean inside = insideNStr(fileMatch);
                return inside == null ? !onlyNStr : inside.booleanValue() == onlyNStr;
            }
            if (originalAttributes != null && match instanceof TextSearchModelMatch modelMatch
                && modelMatch.getFeature() instanceof EAttribute attribute)
            {
                boolean service = uiStringsAttributes.test(attribute) && !UserTextSpellCheck.isUserText(attribute);
                return onlyNStr ? originalAttributes.test(attribute) && !service
                    : originalAttributes.test(attribute) || service;
            }
            return true;
        }

        @SuppressWarnings("unchecked")
        private static Predicate<EAttribute> attributePredicate(Set<?> searchFors)
        {
            try
            {
                Class<?> provider = Class.forName(PREDICATES_CLASS, true, Match.class.getClassLoader());
                return (Predicate<EAttribute>) provider
                    .getMethod("getEAttributeSearchForPredicate", Collection.class) //$NON-NLS-1$
                    .invoke(null, searchFors);
            }
            catch (Exception e)
            {
                log("NStrCategory.attributePredicate: " + e);
                return null;
            }
        }

        /** @return {@code null} — не модуль либо позицию вхождения в тексте определить не удалось */
        private static Boolean insideNStr(TextSearchFileMatch match)
        {
            String content = BslModuleMethodResolver.moduleText(match.getFile());
            if (content == null)
                return null;
            int offset = locate(content, match);
            if (offset < 0)
                return null;
            return Boolean.valueOf(isNStrLiteral(content, offset));
        }

        /** Смещение вхождения в {@code content}, сверенное с текстом самого вхождения. */
        private static int locate(String content, TextSearchFileMatch match)
        {
            String line = match.getText();
            int inLine = match.getTextOffset();
            int length = match.getTextLength();
            if (line == null || inLine < 0 || length <= 0 || inLine + length > line.length())
                return -1;
            int fileOffset = match.getFileOffset();
            if (fileOffset >= 0 && content.regionMatches(fileOffset, line, inLine, length))
                return fileOffset;

            long lineNumber = match.getLineNumber();
            int lineStart = 0;
            for (long current = 1; current < lineNumber; current++)
            {
                int eol = content.indexOf('\n', lineStart);
                if (eol < 0)
                    return -1;
                lineStart = eol + 1;
            }
            int byLine = lineStart + inLine;
            return content.regionMatches(byLine, line, inLine, length) ? byLine : -1;
        }

        private static boolean isNStrLiteral(String content, int offset)
        {
            int openQuote = literalOpenQuote(content, offset);
            if (openQuote < 0)
                return false;
            int paren = skipBlankBack(content, openQuote);
            if (paren == 0 || content.charAt(paren - 1) != '(')
                return false;
            int nameEnd = skipBlankBack(content, paren - 1);
            int nameStart = nameEnd;
            while (nameStart > 0 && isIdentifierChar(content.charAt(nameStart - 1)))
                nameStart--;
            String name = content.substring(nameStart, nameEnd);
            if (!"НСтр".equalsIgnoreCase(name) && !"NStr".equalsIgnoreCase(name)) //$NON-NLS-1$
                return false;
            int before = skipBlankBack(content, nameStart);
            return before == 0 || content.charAt(before - 1) != '.';
        }

        /**
         * Смещение открывающей кавычки литерала, внутри которого лежит {@code offset}, либо
         * {@code -1}. Многострочный литерал: строки продолжения начинаются с {@code |}, между
         * ними допустимы строки-комментарии; {@code ""} внутри литерала — экранированная кавычка.
         */
        private static int literalOpenQuote(String content, int offset)
        {
            int length = content.length();
            int start = lineStart(content, offset);
            while (start > 0 && isContinuationOrComment(content, start))
                start = lineStart(content, previousLineEnd(content, start));

            boolean inside = false;
            int openQuote = -1;
            int pos = start;
            while (pos < offset)
            {
                char c = content.charAt(pos);
                if (!inside)
                {
                    if (c == '"')
                    {
                        inside = true;
                        openQuote = pos;
                    }
                    else if (c == '/' && pos + 1 < length && content.charAt(pos + 1) == '/')
                    {
                        pos = lineEnd(content, pos);
                        continue;
                    }
                }
                else if (c == '"')
                {
                    if (pos + 1 < length && content.charAt(pos + 1) == '"')
                    {
                        pos += 2;
                        continue;
                    }
                    inside = false;
                }
                else if (c == '\n')
                {
                    int next = skipInlineBlank(content, pos + 1);
                    if (next < length && content.charAt(next) == '|')
                    {
                        pos = next + 1;
                        continue;
                    }
                    if (next + 1 < length && content.charAt(next) == '/' && content.charAt(next + 1) == '/')
                    {
                        pos = lineEnd(content, next);
                        if (pos >= offset)
                            return -1;
                        continue;
                    }
                    inside = false;
                }
                pos++;
            }
            return inside ? openQuote : -1;
        }

        private static boolean isContinuationOrComment(String content, int lineStart)
        {
            int pos = skipInlineBlank(content, lineStart);
            if (pos >= content.length())
                return false;
            char c = content.charAt(pos);
            return c == '|'
                || c == '/' && pos + 1 < content.length() && content.charAt(pos + 1) == '/';
        }

        private static int lineStart(String content, int offset)
        {
            int pos = Math.min(offset, content.length());
            while (pos > 0 && content.charAt(pos - 1) != '\n')
                pos--;
            return pos;
        }

        /** Позиция внутри предыдущей строки (перед её разделителем) для строки с началом {@code lineStart}. */
        private static int previousLineEnd(String content, int lineStart)
        {
            int pos = lineStart - 1;
            if (pos > 0 && content.charAt(pos - 1) == '\r')
                pos--;
            return pos;
        }

        private static int lineEnd(String content, int offset)
        {
            int pos = offset;
            while (pos < content.length() && content.charAt(pos) != '\n')
                pos++;
            return pos;
        }

        private static int skipInlineBlank(String content, int offset)
        {
            int pos = offset;
            while (pos < content.length() && (content.charAt(pos) == ' ' || content.charAt(pos) == '\t'))
                pos++;
            return pos;
        }

        private static int skipBlankBack(String content, int offset)
        {
            int pos = offset;
            while (pos > 0 && Character.isWhitespace(content.charAt(pos - 1)))
                pos--;
            return pos;
        }

        private static boolean isIdentifierChar(char c)
        {
            return Character.isLetterOrDigit(c) || c == '_';
        }

        /** Надпись и подсказки пометок категорий в группе «Искать». */
        static void patchLabels(Object page)
        {
            Object control = Global.invoke(page, "getControl"); //$NON-NLS-1$
            if (!(control instanceof Composite pageControl) || pageControl.isDisposed())
                return;
            Button language = findCategory(page, pageControl, SearchFor.LANGUAGE_ELEMENTS);
            Button uiStrings = findCategory(page, pageControl, SearchFor.UI_STRINGS);
            Button comments = findCategory(page, pageControl, SearchFor.COMMENTS);
            if (language == null || uiStrings == null)
                return;
            String uiStringsLabel = uiStrings.getText();
            language.setText("Языковые элементы кроме НСтр()");
            if (comments != null)
            {
                comments.setText("Комментарии метаданных");
                comments.setToolTipText(TooltipText.wrap(comments,
                    "Свойство «Комментарий» объектов метаданных, реквизитов, команд и параметров "
                        + "форм" + Global.pluginSignForTooltip()));
            }
            language.setToolTipText(TooltipText.wrap(language,
                "Имена и другие служебные строки объектов метаданных (в том числе маски, имена и "
                    + "выражения внешних источников данных, имена предопределённых элементов), "
                    + "тексты модулей и макетов. "
                    + "Строковые литералы внутри НСтр() сюда не входят — они ищутся по пометке «"
                    + uiStringsLabel + "»" + Global.pluginSignForTooltip()));
            uiStrings.setToolTipText(TooltipText.wrap(uiStrings,
                "Синонимы, заголовки, подсказки и другие тексты, которые видит пользователь, "
                    + "наименования предопределённых элементов, "
                    + "а также строковые литералы внутри НСтр() в модулях"
                    + Global.pluginSignForTooltip()));
            pageControl.layout(true, true);
        }

        static Button findCategory(Object page, Composite pageControl, SearchFor category)
        {
            String label;
            try
            {
                label = (String) Class.forName(LABELS_CLASS, true, page.getClass().getClassLoader())
                    .getMethod("getSearchForText", SearchFor.class) //$NON-NLS-1$
                    .invoke(null, category);
            }
            catch (Exception e)
            {
                log("NStrCategory.findCategory " + category + ": " + e);
                return null;
            }
            if (label == null)
                return null;
            return Global.findControl(pageControl, Button.class,
                button -> (button.getStyle() & SWT.CHECK) != 0 && label.equals(button.getText()));
        }
    }

    /**
     * Проверка принадлежности вхождения объектам отбора («Активные наборы» / «Отобранное в
     * навигаторе», issue #419). {@code refsByProject} — снимок владеющих ссылок по проектам,
     * сделанный при выборе варианта. Решение по владеющему объекту метаданных кэшируется по его
     * bm-id. Работает на фоновом потоке поиска.
     */
    private static final class SearchSetMembership
    {
        private final Map<Long, Boolean> byTopObject = new HashMap<>();
        private final Map<String, List<String>> refsByProject;

        private final boolean detailedScope;

        SearchSetMembership(Map<String, List<String>> refsByProject, boolean detailedScope)
        {
            this.detailedScope = detailedScope;
            this.refsByProject = refsByProject != null ? refsByProject : Map.of();
        }

        boolean allows(Object matchObj)
        {
            if (!(matchObj instanceof Match match))
                return true;
            try
            {
                if (match instanceof TextSearchFileMatch fileMatch)
                {
                    IFile file = fileMatch.getFile();
                    if (file == null || file.getProject() == null)
                        return true;
                    String rel = file.getProjectRelativePath().toString();
                    String full = GetRef.isConfigurationRootPath(rel) ? null
                        : GetRef.pathToFullName(rel);
                    return inSet(file.getProject().getName(), full);
                }
                long topId = 0;
                try
                {
                    // Для подобъекта нельзя кэшировать решение на весь корневой объект:
                    // соседние реквизиты и формы не входят в его область.
                    topId = detailedScope && match instanceof TextSearchModelMatch modelMatch
                        ? modelMatch.getObjectId() : match.getMetadataTopObjectId();
                }
                catch (RuntimeException ignored)
                {
                    // у вхождения нет parent-provider — резолвим по собственному объекту
                }
                if (topId != 0)
                {
                    Boolean cached = byTopObject.get(topId);
                    if (cached != null)
                        return cached;
                }
                String[] pf = resolve(match, topId);
                boolean result = inSet(pf[0], pf[1]);
                if (topId != 0)
                    byTopObject.put(topId, result);
                return result;
            }
            catch (RuntimeException e)
            {
                log("membership error: " + e);
                return true;
            }
        }

        private boolean inSet(String projectName, String fullName)
        {
            List<String> refs = projectName != null ? refsByProject.get(projectName) : null;
            if ((refs == null || refs.isEmpty()) && refsByProject.containsKey(""))
                refs = refsByProject.get(""); //$NON-NLS-1$
            return refs != null && !refs.isEmpty()
                && ObjectSetsItems.isUnderAnyOwnerRef(refs, fullName);
        }

        private static String[] resolve(Match match, long topId)
        {
            IBmModel model = match.getModel();
            if (model == null)
                return new String[] { null, null };
            final long id = topId != 0 ? topId : idOf(match);
            if (id == 0)
                return new String[] { null, null };
            // Переиспользуем текущую транзакцию поиска, если она есть (как Match.resolveObjectById),
            // иначе — собственная readonly-задача.
            Object engine = Global.invoke(model, "getEngine");
            Object current = engine != null ? Global.invoke(engine, "getCurrentTransaction") : null;
            if (current instanceof IBmTransaction transaction)
                return fromTransaction(transaction, id);
            String[] result = model.executeReadonlyTask(
                new AbstractBmTask<String[]>("comfort.searchSetFilter") //$NON-NLS-1$
                {
                    @Override
                    public String[] execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        return fromTransaction(transaction, id);
                    }
                }, true);
            return result != null ? result : new String[] { null, null };
        }

        private static String[] fromTransaction(IBmTransaction transaction, long id)
        {
            IBmObject object = transaction.getObjectById(id);
            if (!(object instanceof EObject eObject))
                return new String[] { null, null };
            return new String[] { projectNameOf(eObject), GetRef.eObjectToFullName(eObject) };
        }

        private static long idOf(Match match)
        {
            Object value = Global.invoke(match, "getTopObjectId");
            if (!(value instanceof Long))
                value = Global.invoke(match, "getObjectId");
            if (!(value instanceof Long))
            {
                Object source = Global.invoke(match, "getSource");
                if (source != null)
                    value = Global.invoke(source, "getObjectId");
            }
            return value instanceof Long ? (Long) value : 0L;
        }

        private static String projectNameOf(EObject eObject)
        {
            try
            {
                IV8ProjectManager manager = Global.getOsgiService(IV8ProjectManager.class);
                if (manager == null)
                    return null;
                IV8Project project = manager.getProject(eObject);
                if (project != null && project.getProject() != null)
                    return project.getProject().getName();
            }
            catch (RuntimeException ignored)
            {
                // не удалось определить проект — вхождение не отсекаем
            }
            return null;
        }
    }

    private static boolean isWholeWordMatch(Object match, String searchWord,
        boolean caseSensitive) throws Exception
    {
        if (match == null || searchWord == null)
            return true;
        String cn = match.getClass().getName();
        if (!cn.startsWith("com._1c.g5.v8.dt.search.core.text.TextSearch"))
            return true;

        String fullText = (String) Global.invoke(match, "getText");
        if (fullText == null)
            return true;

        int offset = (Integer) Global.invoke(match, "getTextOffset");
        int length = (Integer) Global.invoke(match, "getTextLength");

        if (offset < 0 || length <= 0 || offset + length > fullText.length())
            return true;

        String matched = fullText.substring(offset, offset + length);
        if (!caseSensitive)
        {
            matched = matched.toLowerCase(Locale.ROOT);
            searchWord = searchWord.toLowerCase(Locale.ROOT);
        }
        if (!matched.equals(searchWord))
            return false;

        return IdentifierSelectionSupport.isWholeWordMatch(fullText, offset, offset + length);
    }

    private static IDialogSettings getDialogSettings()
    {
        IDialogSettings top = Activator.getDefault().getDialogSettings();
        IDialogSettings section = top.getSection(SETTINGS_SECTION);
        if (section == null)
            section = top.addNewSection(SETTINGS_SECTION);
        return section;
    }

    private static void log(String msg)
    {
        if (Global.isLogEnabled())
            Global.log("ConfigSearchHook", msg);
        Activator.getDefault().getLog().log(
            new Status(Status.INFO, "tormozit.comfort", "ConfigurationSearchHook: " + msg));
    }

    /** Фильтрует Java Search и Plug-in Search до создания страниц и при настройке вкладок. */
    private static final class SearchPageFilter implements WeavingHook, ClassFileTransformer
    {
        private static final String JAVA_SEARCH_ID = "org.eclipse.jdt.ui.JavaSearchPage"; //$NON-NLS-1$
        private static final String PLUGIN_SEARCH_ID = "org.eclipse.pde.internal.ui.search.SearchPage"; //$NON-NLS-1$
        private static final String DIALOG_INTERNAL = SEARCH_DIALOG_CLASS.replace('.', '/');
        private static volatile boolean woven;

        private static void install()
        {
            Bundle bundle = FrameworkUtil.getBundle(ConfigSearchDialogHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context != null)
                context.registerService(WeavingHook.class, new SearchPageFilter(), null);
        }

        private static void installFallback()
        {
            if (woven)
                return;
            BslDocCommentDescriptionFix.registerExtraTransformer(new SearchPageFilter(), SEARCH_DIALOG_CLASS);
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING
                || !SEARCH_DIALOG_CLASS.equals(wovenClass.getClassName()))
                return;
            byte[] changed = tryPatch(wovenClass.getBytes());
            if (changed != null)
                wovenClass.setBytes(changed);
        }

        @Override
        public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
            ProtectionDomain protectionDomain, byte[] classfileBuffer)
        {
            return DIALOG_INTERNAL.equals(className) ? tryPatch(classfileBuffer) : null;
        }

        private static byte[] tryPatch(byte[] original)
        {
            try
            {
                byte[] changed = patch(original);
                if (changed != null)
                    woven = true;
                return changed;
            }
            catch (RuntimeException ignored)
            {
                return null;
            }
        }

        private static byte[] patch(byte[] original)
        {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean changed = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"filterByActivities".equals(name) //$NON-NLS-1$
                        || !"(Ljava/util/List;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private boolean alreadyPatched;

                        @Override
                        public void visitLdcInsn(Object value)
                        {
                            alreadyPatched |= PLUGIN_SEARCH_ID.equals(value);
                            super.visitLdcInsn(value);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String desc, boolean isInterface)
                        {
                            if (!alreadyPatched && opcode == Opcodes.INVOKESTATIC
                                && "org/eclipse/ui/activities/WorkbenchActivityHelper".equals(owner) //$NON-NLS-1$
                                && "filterItem".equals(method) && "(Ljava/lang/Object;)Z".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                // Сравнить ID с обеими страницами, затем учесть штатный фильтр.
                                super.visitInsn(Opcodes.DUP);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                                    "org/eclipse/search/internal/ui/SearchPageDescriptor", "getId", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/lang/String;", false); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                compareId(JAVA_SEARCH_ID);
                                super.visitInsn(Opcodes.SWAP);
                                compareId(PLUGIN_SEARCH_ID);
                                super.visitInsn(Opcodes.IOR);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                super.visitInsn(Opcodes.IOR);
                                changed.set(true);
                            }
                            else
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }

                        private void compareId(String pageId)
                        {
                            super.visitLdcInsn(pageId);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                        }
                    };
                }
            }, 0);
            return changed.get() ? writer.toByteArray() : null;
        }
    }

    /** Добавляет имя параметра выбора к полям, просматриваемым штатным поиском элементов языка. */
    private static final class ChoiceParameterSearchPatch
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.internal.search.core.SearchForPredicatesProvider"; //$NON-NLS-1$
        private static final String TARGET_INTERNAL = TARGET.replace('.', '/');
        private static final String ATTRIBUTE_OWNER =
            "com/_1c/g5/v8/dt/metadata/common/CommonPackage$Literals"; //$NON-NLS-1$
        private static final String ATTRIBUTE_NAME = "CHOICE_PARAMETER__NAME"; //$NON-NLS-1$
        private static final String ATTRIBUTE_DESC = "Lorg/eclipse/emf/ecore/EAttribute;"; //$NON-NLS-1$
        private static final String PREDICATE_DESC = "(Lorg/eclipse/emf/ecore/EAttribute;)Z"; //$NON-NLS-1$

        private static final AtomicBoolean installed = new AtomicBoolean();
        private static volatile boolean woven;

        private ChoiceParameterSearchPatch() {}

        static void install()
        {
            if (!installed.compareAndSet(false, true))
                return;
            Bundle bundle = FrameworkUtil.getBundle(ConfigSearchDialogHook.class);
            BundleContext context = bundle != null ? bundle.getBundleContext() : null;
            if (context == null)
                return;
            context.registerService(WeavingHook.class, new SearchWeavingHook(), null);
        }

        static void installFallback()
        {
            install();
            if (woven)
                return;
            BslDocCommentDescriptionFix.registerExtraTransformer(new SearchTransformer(), TARGET);
        }

        private static byte[] transform(byte[] original)
        {
            ClassReader reader = new ClassReader(original);
            AtomicBoolean found = new AtomicBoolean();
            AtomicBoolean alreadyPatched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    if (!"lambda$1".equals(name) || !PREDICATE_DESC.equals(descriptor)) //$NON-NLS-1$
                        return null;
                    found.set(true);
                    return new MethodVisitor(Opcodes.ASM9)
                    {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field,
                            String fieldDescriptor)
                        {
                            if (opcode == Opcodes.GETSTATIC && ATTRIBUTE_OWNER.equals(owner)
                                && ATTRIBUTE_NAME.equals(field))
                                alreadyPatched.set(true);
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (!found.get() || alreadyPatched.get())
                return null;

            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
            {
                @Override
                protected String getCommonSuperClass(String type1, String type2)
                {
                    return "java/lang/Object"; //$NON-NLS-1$
                }
            };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature,
                        exceptions);
                    if (!"lambda$1".equals(name) || !PREDICATE_DESC.equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            org.objectweb.asm.Label originalCode = new org.objectweb.asm.Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETSTATIC, ATTRIBUTE_OWNER,
                                ATTRIBUTE_NAME, ATTRIBUTE_DESC);
                            super.visitJumpInsn(Opcodes.IF_ACMPNE, originalCode);
                            super.visitInsn(Opcodes.ICONST_1);
                            super.visitInsn(Opcodes.IRETURN);
                            super.visitLabel(originalCode);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return writer.toByteArray();
        }

        private static final class SearchWeavingHook implements WeavingHook
        {
            @Override
            public void weave(WovenClass wovenClass)
            {
                if (wovenClass.getState() != WovenClass.TRANSFORMING
                    || !TARGET.equals(wovenClass.getClassName()))
                    return;
                try
                {
                    byte[] changed = transform(wovenClass.getBytes());
                    if (changed != null)
                    {
                        wovenClass.setBytes(changed);
                        woven = true;
                    }
                }
                catch (Throwable t)
                {
                    // Сбой подмены не должен мешать загрузке класса.
                }
            }
        }

        private static final class SearchTransformer implements ClassFileTransformer
        {
            @Override
            public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                ProtectionDomain protectionDomain, byte[] classfileBuffer)
            {
                if (!TARGET_INTERNAL.equals(className))
                    return null;
                try
                {
                    byte[] changed = ChoiceParameterSearchPatch.transform(classfileBuffer);
                    if (changed != null)
                        woven = true;
                    return changed;
                }
                catch (Throwable t)
                {
                    return null;
                }
            }
        }
    }
}
