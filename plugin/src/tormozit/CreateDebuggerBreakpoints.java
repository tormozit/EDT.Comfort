package tormozit;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.IBreakpointManager;
import org.eclipse.debug.core.model.IBreakpoint;
import org.eclipse.debug.core.model.IWatchExpression;
import org.eclipse.debug.ui.DebugUITools;
import org.eclipse.debug.ui.IDebugUIConstants;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.debug.core.model.IBslStackFrame;
import com._1c.g5.v8.dt.debug.core.model.IBslVariable;
import com._1c.g5.v8.dt.debug.core.model.breakpoints.IBslBreakpointFactory;
import com._1c.g5.v8.dt.debug.core.model.breakpoints.IBslLineBreakpoint;
import com._1c.g5.v8.dt.debug.core.model.values.BslValueType;
import com._1c.g5.v8.dt.debug.core.model.values.IBslPrimitiveValue;
import com._1c.g5.v8.dt.debug.core.model.values.IBslValue;

/**
 * Команда "Создать остановки отладчика" тулбара панели "Результаты поиска" — и заодно точка
 * координации между двумя независимыми хуками этой панели, {@link FileSearchResultsHook}
 * (текстовый поиск) и {@link ConfigSearchResultsHook} (поиск по конфигурации), там, где обоим
 * нужен единственный владелец общего ресурса панели:
 * <ul>
 * <li>{@link #installToolbarAction} — общая кнопка тулбара (идемпотентно, сработает только первый
 * вызов); оба хука предоставляют {@code currentBreakpointTargets(IViewPart)}, возвращающий
 * {@code null}, если их страница результатов сейчас не активна.</li>
 * </ul>
 */
final class CreateDebuggerBreakpoints
{
    static final String ADD_CONDITION = "Добавить условие останова"; //$NON-NLS-1$
    private static final Pattern PROPERTY_PATH =
        Pattern.compile("[\\p{L}_][\\p{L}\\p{Nd}_]*(?:\\.[\\p{L}_][\\p{L}\\p{Nd}_]*)*"); //$NON-NLS-1$
    private static final String TOOLBAR_ACTION_ID = "tormozit.createDebuggerBreakpoints";
    /** Как {@code com._1c.g5.v8.dt.internal.debug.core.model.breakpoints.BslLineBreakpoint.getModelIdentifier()}. */
    private static final String BSL_DEBUG_MODEL_ID = "com._1c.g5.v8.dt.debug";

    private CreateDebuggerBreakpoints() {}

    record Target(IFile file, int lineNumber) {}

    static void installToolbarAction(IViewPart view)
    {
        if (view == null || view.getViewSite() == null)
            return;
        IActionBars bars = view.getViewSite().getActionBars();
        if (bars == null)
            return;
        IToolBarManager toolBar = bars.getToolBarManager();
        if (toolBar.find(TOOLBAR_ACTION_ID) != null)
            return;

        IAction action = new Action("Создать остановки отладчика")
        {
            @Override
            public void run()
            {
                if (!ComfortSettings.isReplaceListFiltersEnabled())
                    return;
                List<Target> fileSearchTargets = FileSearchResultsHook.currentBreakpointTargets(view);
                List<Target> configSearchTargets = fileSearchTargets == null
                    ? ConfigSearchResultsHook.currentBreakpointTargets(view) : null;
                List<Target> targets = fileSearchTargets != null ? fileSearchTargets : configSearchTargets;
                if (targets == null || targets.isEmpty())
                {
                    ToastNotification.show("Точки останова", //$NON-NLS-1$
                        "Среди выделенного нет строк модулей (с номером строки) — нечего добавлять."); //$NON-NLS-1$
                    return;
                }
                Shell shell = view.getSite().getShell();
                createForTargets(targets, shell);
            }
        };
        action.setId(TOOLBAR_ACTION_ID);
        action.setImageDescriptor(DebugUITools.getImageDescriptor(IDebugUIConstants.IMG_OBJS_BREAKPOINT));
        action.setToolTipText("Создает одинаковые точки останова для всех выделенных строк модулей"
            + Global.pluginSignForTooltip());
        ToolBarContributionSupport.prepend(toolBar, new ActionContributionItem(action),
            new Separator(TOOLBAR_ACTION_ID + ".sep")); //$NON-NLS-1$
        bars.updateActionBars();
    }

    static void createForTargets(List<Target> targets, Shell shell)
    {
        List<Target> valid = dedupe(targets);
        if (valid.isEmpty())
        {
            ToastNotification.show("Точки останова", //$NON-NLS-1$
                "Среди выделенного нет строк BSL-модулей — нечего добавлять " //$NON-NLS-1$
                + "(макеты/шаблоны и прочие не-BSL файлы пропускаются)."); //$NON-NLS-1$
            return;
        }

        IBslBreakpointFactory factory = resolveFactory();
        if (factory == null)
            return;

        Target sampleTarget = valid.get(0);
        IBslLineBreakpoint sample;
        boolean sampleIsNew;
        try
        {
            List<IBslLineBreakpoint> sampleCreated = new ArrayList<>(1);
            sample = createOrReuse(factory, sampleTarget, sampleCreated);
            sampleIsNew = !sampleCreated.isEmpty();
            registerNewlyCreated(sampleCreated);
        }
        catch (Exception e)
        {
            log("createForTargets: sample create failed: " + e);
            return;
        }

        // Точка регистрируется ДО открытия диалога (без этого не работает страница свойств) —
        // на "Отмена" (или если страницу вообще не удалось открыть) её нужно убрать, если она была
        // только что создана нами (переиспользованную существующую точку — не трогать).
        PreferenceDialog dialog = PreferencesUtil.createPropertyDialogOn(shell, sample, null, null, null);
        if (dialog == null)
        {
            deleteIfNew(sample, sampleIsNew);
            return;
        }
        int result = dialog.open();
        if (result != Window.OK)
        {
            deleteIfNew(sample, sampleIsNew);
            return;
        }

        // Точки создаются по одной (нужен CoreException на каждую отдельно), но регистрируются
        // в IBreakpointManager ОДНИМ пакетным addBreakpoints() — по одной (addBreakpoint в цикле)
        // панель "Точки останова" не пересортировывает список полностью на каждой вставке.
        List<IBslLineBreakpoint> newlyCreated = new ArrayList<>();
        List<IBslLineBreakpoint> created = new ArrayList<>();
        created.add(sample);
        for (int i = 1; i < valid.size(); i++)
        {
            Target target = valid.get(i);
            try
            {
                IBslLineBreakpoint bp = createOrReuse(factory, target, newlyCreated);
                if (bp != sample)
                    copySettings(sample, bp);
                created.add(bp);
            }
            catch (CoreException e)
            {
                log("createForTargets: apply failed for " + target.file() + ":" + target.lineNumber() + " " + e);
            }
        }
        registerNewlyCreated(newlyCreated);

        revealInBreakpointsView(created);
    }

    static void addInspectorCondition(Object element, Tree tree)
    {
        try
        {
            if (element instanceof IBslVariable variable)
            {
                IBslValue value = variable.getValue();
                String expression = value != null && value.getPath() != null ? variable.toWatchExpression() : null;
                addInspectorCondition(tree, variable.getStackFrame(), expression, value);
            }
            else if (element instanceof IWatchExpression watch && watch.isEnabled() && !watch.isPending()
                && !watch.hasErrors() && watch.getValue() instanceof IBslValue value)
            {
                addInspectorCondition(tree, value.getStackFrame(), watch.getExpressionText(), value);
            }
            else
            {
                ToastNotification.show(ADD_CONDITION, "Значение выбранного выражения недоступно."); //$NON-NLS-1$
            }
        }
        catch (CoreException | RuntimeException e)
        {
            ToastNotification.show(ADD_CONDITION, "Не удалось прочитать значение: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static void addInspectorCondition(Tree tree, IBslStackFrame frame, String expression, IBslValue value)
        throws CoreException
    {
        var source = frame != null ? frame.getSource() : null;
        int line = frame != null ? frame.getLineNumber() : -1;
        boolean suspended = frame != null && frame.isSuspended();
        if (!suspended || source == null || !source.isPlatformResource() || line < 1)
        {
            ToastNotification.show(ADD_CONDITION, "Строка модуля для точки останова недоступна."); //$NON-NLS-1$
            return;
        }
        IFile file = ResourcesPlugin.getWorkspace().getRoot()
            .getFile(Path.fromPortableString(source.trimFragment().toPlatformString(true)));
        if (!file.exists())
        {
            ToastNotification.show(ADD_CONDITION, "Файл модуля для точки останова недоступен."); //$NON-NLS-1$
            return;
        }
        if (expression == null || expression.isBlank() || value == null || value.isUnreadable() || value.isPending())
        {
            ToastNotification.show(ADD_CONDITION, "Выражение или его значение недоступно."); //$NON-NLS-1$
            return;
        }
        Target target = new Target(file, line);
        String expressionText = expression.strip();
        if (value.getType() == BslValueType.STRING)
        {
            DebugDetailPaneFullTextSupport.fetchFullText(value, text ->
            {
                if (tree.isDisposed())
                    return;
                if (text == null)
                {
                    ToastNotification.show(ADD_CONDITION, "Не удалось получить полный текст значения."); //$NON-NLS-1$
                    return;
                }
                openInspectorCondition(tree, frame, target,
                    comparisonOperand(expressionText) + " = " + conditionString(text)); //$NON-NLS-1$
            });
            return;
        }
        openInspectorCondition(tree, frame, target, buildCondition(expressionText, value));
    }

    private static void openInspectorCondition(Tree tree, IBslStackFrame frame, Target target, String condition)
    {
        if (tree.isDisposed())
            return;
        try
        {
            if (!frame.isSuspended() || frame.getLineNumber() != target.lineNumber())
            {
                ToastNotification.show(ADD_CONDITION, "Место остановки отладки изменилось."); //$NON-NLS-1$
                return;
            }
        }
        catch (CoreException e)
        {
            ToastNotification.show(ADD_CONDITION, "Строка модуля для точки останова недоступна."); //$NON-NLS-1$
            return;
        }
        DebugInspectorTreeEnhancement.runWithModalGuard(tree,
            () -> editCondition(target.file(), target.lineNumber(), tree.getShell(), condition));
    }

    private static String buildCondition(String expression, IBslValue value) throws CoreException
    {
        if (value.getType() == BslValueType.NULL)
            return comparisonOperand(expression) + " = Null"; //$NON-NLS-1$
        if (value.getType() == BslValueType.UNDEDINED)
            return comparisonOperand(expression) + " = Неопределено"; //$NON-NLS-1$
        if (value instanceof IBslPrimitiveValue primitive)
        {
            Object raw = primitive.getPrimitiveValue();
            if (raw instanceof Boolean bool)
                    return comparisonOperand(expression) + (bool ? " = Истина" : " = Ложь"); //$NON-NLS-1$ //$NON-NLS-2$
            if (raw instanceof BigDecimal number)
                    return comparisonOperand(expression) + " = " + number.toPlainString(); //$NON-NLS-1$
        }
        // Как в ИР: для остальных типов сравниваем строковое представление.
        return "Строка(" + expression + closingParenthesis(expression) + " = " //$NON-NLS-1$ //$NON-NLS-2$
            + conditionString(value.getValueString());
    }

    private static String comparisonOperand(String expression)
    {
        return PROPERTY_PATH.matcher(expression).matches() ? expression : '(' + expression + closingParenthesis(expression);
    }

    private static String closingParenthesis(String expression)
    {
        // Закрывающая скобка должна быть за пределами комментария в последней строке.
        return expression.indexOf("//", expression.lastIndexOf('\n') + 1) >= 0 ? "\n)" : ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static String conditionString(String text)
    {
        // Символ сохраняет в точности состав перевода строки (в том числе CRLF).
        return '"' + text.replace("\"", "\"\"").replace("\r", "\" + Символ(13) + \"") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            .replace("\n", "\" + Символ(10) + \"") + '"'; //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static void editCondition(IFile file, int line, Shell shell, String condition)
    {
        IBslLineBreakpoint created = null;
        boolean saved = false;
        try
        {
            IBslLineBreakpoint breakpoint = findExisting(file, line);
            if (breakpoint == null)
            {
                IBslBreakpointFactory factory = resolveFactory();
                if (factory == null)
                    throw new IllegalStateException("Служба создания точек останова EDT недоступна."); //$NON-NLS-1$
                created = factory.createLineBreakpoint(file, line);
                DebugPlugin.getDefault().getBreakpointManager().addBreakpoint(created);
                breakpoint = created;
            }
            PreferenceDialog dialog = PreferencesUtil.createPropertyDialogOn(shell, breakpoint, null, null, null);
            if (dialog == null)
                throw new IllegalStateException("Свойства точки останова недоступны."); //$NON-NLS-1$
            try
            {
                if (!BreakpointPropertiesHook.insertCondition(dialog.getShell(), breakpoint, condition))
                    throw new IllegalStateException("Не удалось заполнить поле условия точки останова."); //$NON-NLS-1$
                saved = dialog.open() == Window.OK;
            }
            finally
            {
                if (dialog.getShell() != null && !dialog.getShell().isDisposed())
                    dialog.close();
            }
        }
        catch (CoreException | RuntimeException e)
        {
            ToastNotification.show(ADD_CONDITION, e.getMessage());
        }
        finally
        {
            if (created != null && !saved)
            {
                try
                {
                    created.delete();
                }
                catch (CoreException e)
                {
                    ToastNotification.show(ADD_CONDITION,
                        "Не удалось удалить несохранённую точку останова."); //$NON-NLS-1$
                }
            }
        }
    }

    private static void registerNewlyCreated(List<IBslLineBreakpoint> newlyCreated)
    {
        if (newlyCreated.isEmpty())
            return;
        try
        {
            DebugPlugin.getDefault().getBreakpointManager()
                .addBreakpoints(newlyCreated.toArray(new IBreakpoint[0]));
        }
        catch (CoreException e)
        {
            log("registerNewlyCreated: " + e);
        }
    }

    /** Удаляет только что созданный (не переиспользованный) сэмпл при отмене/неудаче диалога свойств. */
    private static void deleteIfNew(IBslLineBreakpoint breakpoint, boolean isNew)
    {
        if (!isNew)
            return;
        try
        {
            breakpoint.delete();
        }
        catch (CoreException e)
        {
            log("deleteIfNew: " + e);
        }
    }

    /** Открывает панель "Точки останова", очищает там выделение и выделяет все созданные/применённые точки. */
    static void revealInBreakpointsView(List<? extends IBreakpoint> breakpoints)
    {
        try
        {
            IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            if (page == null)
                return;
            IViewPart breakpointsView = page.showView(IDebugUIConstants.ID_BREAKPOINT_VIEW);
            ISelectionProvider selectionProvider = breakpointsView.getSite().getSelectionProvider();
            if (selectionProvider == null)
                return;
            selectionProvider.setSelection(StructuredSelection.EMPTY);
            // Панель могла ещё не отразить только что созданные точки (обновление по маркерам —
            // асинхронное), поэтому сразу после showView() выделение может не применится — повторяем.
            trySelectInBreakpointsView(selectionProvider, breakpoints, 0);
        }
        catch (PartInitException e)
        {
            log("revealInBreakpointsView: " + e);
        }
    }

    private static void trySelectInBreakpointsView(ISelectionProvider selectionProvider,
        List<? extends IBreakpoint> breakpoints, int attempt)
    {
        StructuredSelection selection = new StructuredSelection(breakpoints);
        selectionProvider.setSelection(selection);
        if (selection.equals(selectionProvider.getSelection()) || attempt >= 20)
            return;
        org.eclipse.swt.widgets.Display display = org.eclipse.swt.widgets.Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(50, () -> trySelectInBreakpointsView(selectionProvider, breakpoints, attempt + 1));
    }

    private static List<Target> dedupe(List<Target> targets)
    {
        List<Target> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Target t : targets)
        {
            if (t == null || t.file() == null || t.lineNumber() <= 0)
                continue;
            // Точка останова BSL имеет смысл только для .bsl-модуля — для остальных файлов
            // (макеты .mxlx, шаблоны и т.п., где номер строки — это строка внутри их собственного
            // XML/иного формата, а не BSL-кода) BslBreakpointFactory её создать не может: 1С внутри
            // ищет BSL-модуль для файла и падает ("Compute breakpoint method signature") —
            // подтверждено логом (Target с .mxlx первым в списке).
            if (!"bsl".equalsIgnoreCase(t.file().getFileExtension())) //$NON-NLS-1$
                continue;
            String key = t.file().getFullPath() + "#" + t.lineNumber();
            if (seen.add(key))
                result.add(t);
        }
        return result;
    }

    static IBslBreakpointFactory resolveFactory()
    {
        try
        {
            Bundle bundle = Platform.getBundle("com._1c.g5.v8.dt.debug.core");
            if (bundle == null)
                return null;
            Class<?> pluginCls = bundle.loadClass("com._1c.g5.v8.dt.internal.debug.core.DebugCorePlugin");
            Object plugin = Global.invoke(pluginCls, "getDefault");
            Object injectorObj = Global.invoke(plugin, "getInjector");
            if (!(injectorObj instanceof com.google.inject.Injector injector))
                return null;
            // Injector.getInstance() имеет 2 одноаргументных перегрузки (Class<T> и Key<T>) —
            // Global.invoke(name, argc) не различает их и может молча (без исключения наружу)
            // попасть на getInstance(Key), поэтому здесь — типизированный вызов, а не Global.invoke.
            return injector.getInstance(IBslBreakpointFactory.class);
        }
        catch (Exception e)
        {
            log("resolveFactory: " + e);
            return null;
        }
    }

    /**
     * Создаёт точку останова, но НЕ регистрирует её в {@code IBreakpointManager} — только собирает
     * в {@code newlyCreatedOut} (для пакетного {@link #registerNewlyCreated}). Существующую (уже
     * зарегистрированную) точку в {@code newlyCreatedOut} не добавляет — повторная регистрация не
     * нужна. {@code BslBreakpointFactory.createLineBreakpoint()} создаёт маркер, но НЕ регистрирует
     * его в {@code IBreakpointManager} сама (это отдельный шаг у штатного {@code BslLineBreakpointAdapter}) —
     * без явного {@code addBreakpoint(s)} точка видна в редакторе (маркер есть), но не в панели
     * "Точки останова".
     */
    private static IBslLineBreakpoint createOrReuse(IBslBreakpointFactory factory, Target target,
        List<IBslLineBreakpoint> newlyCreatedOut) throws CoreException
    {
        IBslLineBreakpoint existing = findExisting(target.file(), target.lineNumber());
        if (existing != null)
            return existing;
        IBslLineBreakpoint created = factory.createLineBreakpoint(target.file(), target.lineNumber());
        newlyCreatedOut.add(created);
        return created;
    }

    private static IBslLineBreakpoint findExisting(IFile file, int lineNumber)
    {
        IBreakpointManager manager = DebugPlugin.getDefault().getBreakpointManager();
        for (IBreakpoint bp : manager.getBreakpoints(BSL_DEBUG_MODEL_ID))
        {
            if (!(bp instanceof IBslLineBreakpoint lineBp))
                continue;
            try
            {
                if (!file.equals(bp.getMarker().getResource()))
                    continue;
                if (lineBp.getLineNumber() == lineNumber)
                    return lineBp;
            }
            catch (CoreException ignored) {}
        }
        return null;
    }

    private static void copySettings(IBslLineBreakpoint from, IBslLineBreakpoint to) throws CoreException
    {
        to.setEnabled(from.isEnabled());
        to.setHitCount(from.getHitCount());
        to.setHitCondition(from.getHitCondition());
        if (from.isConditionalBreakpoint())
            to.setCondition(from.getCondition());
        to.setExpressionForEvaluation(from.getExpressionForEvaluation());
        to.setPutStackTrace(from.isPutStackTrace());
        to.setPutHitCount(from.isPutHitCount());
        to.setContinueExecution(from.getContinueExecution());
        to.setDescription(from.getDescription());
        to.setParentMethodToBreakOn(from.getParentMethodToBreakOn());
    }

    private static void log(String message)
    {
        Global.log("CreateDebuggerBreakpoints", message);
    }
}
