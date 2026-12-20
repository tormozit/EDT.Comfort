package tormozit;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.INavigationHistory;
import org.eclipse.ui.INavigationLocation;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.ui.editor.CustomTextSelectionNavigationLocation;
import com._1c.g5.v8.dt.ui.editor.input.DtEditorProxyInput;
import com._1c.g5.v8.dt.ui.editor.input.IDtEditorInput;

/**
 * Восстанавливает позицию в модуле внутри редактора объекта и устраняет дубли редакторов
 * после перезапуска (<a href="https://github.com/tormozit/EDT.Comfort/issues/829">issue 829</a>).
 *
 * <p>После перезапуска записи истории хранят вход-заглушку {@link DtEditorProxyInput}, как и
 * лениво восстановленные вкладки. Когда вкладка достраивается до настоящего входа
 * ({@code CommonModuleEditorInput} и т.п.), запись по заглушке перестаёт совпадать с ней:
 * {@code DtEditorInput.equals} требует одинакового класса. Тогда
 * {@code NavigationHistoryEntry.restoreLocation} открывает второй редактор, а
 * {@code DtEditorInputNavigationLocation.restoreLocation} не находит свой ({@code findEditor})
 * и падает с NPE.
 *
 * <p>Лечение — перед командой истории заменить в записях заглушку на вход уже открытого
 * редактора того же объекта (то же поле, которое Eclipse читает при восстановлении).
 */
public final class NavigationHistoryHook implements IStartup
{
    private static final Set<String> HISTORY_COMMAND_IDS = Set.of(
        "org.eclipse.ui.navigate.backwardHistory", //$NON-NLS-1$
        "org.eclipse.ui.navigate.forwardHistory"); //$NON-NLS-1$
    private static final String BSL_EDITOR_ID = "com._1c.g5.v8.dt.bsl.Bsl"; //$NON-NLS-1$
    private static final String RESTORE_BSL = "tormozit.navigationHistory.restoreBsl"; //$NON-NLS-1$

    @Override
    public void earlyStartup()
    {
        System.getProperties().put(RESTORE_BSL, (Predicate<Object>)NavigationHistoryHook::restoreBslLocation);
        Display.getDefault().asyncExec(this::install);
    }

    /**
     * Вызывается до открытия редактора по идентификатору из записи истории.
     * Штатная позиция BSL умеет находить вложенный редактор по входу редактора объекта.
     */
    private static boolean restoreBslLocation(Object entry)
    {
        try
        {
            Object info = historyField(entry, "editorInfo").get(entry); //$NON-NLS-1$
            if (!BSL_EDITOR_ID.equals(historyField(info, "editorID").get(info))) //$NON-NLS-1$
                return false;
            if (!(historyField(info, "editorInput").get(info) instanceof IFileEditorInput input)) //$NON-NLS-1$
                return false;

            Field locationField = historyField(entry, "location"); //$NON-NLS-1$
            Object location = locationField.get(entry);
            Field mementoField = historyField(entry, "locationMemento"); //$NON-NLS-1$
            IMemento memento = (IMemento)mementoField.get(entry);
            IWorkbenchPage page = (IWorkbenchPage)historyField(entry, "page").get(entry); //$NON-NLS-1$
            if (location != null && !(location instanceof CustomTextSelectionNavigationLocation))
                return false;

            var moduleEditor = GoToDefinition.openBslModuleGranularEditor(input.getFile());
            IEditorPart owner = page.getActiveEditor();
            if (!(moduleEditor instanceof BslXtextEditor bsl) || owner == bsl
                || GetRef.getActiveBslEditor(owner) != bsl
                || !(bsl.getEditorInput() instanceof IFileEditorInput moduleInput)
                || !input.getFile().equals(moduleInput.getFile()))
                return false;

            if (location != null || memento != null)
            {
                INavigationLocation position = location == null ? bsl.createEmptyNavigationLocation()
                    : (INavigationLocation)location;
                position.setInput(owner.getEditorInput());
                try
                {
                    if (memento != null)
                        position.restoreState(memento);
                    position.restoreLocation();
                }
                finally
                {
                    position.setInput(input);
                }
                locationField.set(entry, position);
                mementoField.set(entry, null);
            }
            return true;
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return false;
        }
    }

    private static Field historyField(Object target, String name) throws ReflectiveOperationException
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private void install()
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commandService == null)
            return;
        commandService.addExecutionListener(new IExecutionListener()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event)
            {
                if (HISTORY_COMMAND_IDS.contains(commandId))
                    replaceProxyInputs();
            }

            @Override
            public void postExecuteSuccess(String commandId, Object returnValue)
            {
            }

            @Override
            public void notHandled(String commandId, NotHandledException exception)
            {
            }

            @Override
            public void postExecuteFailure(String commandId, ExecutionException exception)
            {
            }
        });
    }

    private static void replaceProxyInputs()
    {
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window == null ? null : window.getActivePage();
            INavigationHistory history = page == null ? null : page.getNavigationHistory();
            if (history == null
                || !"org.eclipse.ui.internal.NavigationHistory".equals(history.getClass().getName())) //$NON-NLS-1$
                return;
            Field editorsField = history.getClass().getDeclaredField("editors"); //$NON-NLS-1$
            editorsField.setAccessible(true);
            List<?> infos = (List<?>)editorsField.get(history);
            Field idField = null;
            Field inputField = null;
            for (Object info : infos)
            {
                if (idField == null)
                {
                    idField = info.getClass().getDeclaredField("editorID"); //$NON-NLS-1$
                    inputField = info.getClass().getDeclaredField("editorInput"); //$NON-NLS-1$
                    idField.setAccessible(true);
                    inputField.setAccessible(true);
                }
                if (!(inputField.get(info) instanceof DtEditorProxyInput proxy))
                    continue;
                IEditorInput real = findOpenInput(page, (String)idField.get(info), proxy);
                if (real != null)
                    inputField.set(info, real);
            }
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            // При несовместимости платформы остаётся штатная история.
        }
    }

    /** Вход уже созданного (не ленивого) редактора с тем же id и тем же объектом метаданных. */
    private static IEditorInput findOpenInput(IWorkbenchPage page, String editorId, DtEditorProxyInput proxy)
    {
        String uri = modelUri(proxy);
        if (uri == null)
            return null;
        for (IEditorReference ref : page.getEditorReferences())
        {
            if (!ref.getId().equals(editorId) || ref.getPart(false) == null)
                continue;
            try
            {
                IEditorInput input = ref.getEditorInput();
                if (input instanceof IDtEditorInput<?> dt && !(input instanceof DtEditorProxyInput)
                    && uri.equals(modelUri(dt)))
                    return input;
            }
            catch (org.eclipse.ui.PartInitException e)
            {
                // Пропускаем редактор, вход которого не восстановился.
            }
        }
        return null;
    }

    private static String modelUri(IDtEditorInput<?> input)
    {
        EObject model = input.getModel();
        return model == null ? null : EcoreUtil.getURI(model).toString();
    }
}
