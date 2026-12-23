package tormozit;

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.lcore.ui.editor.CustomTextEditorActionContributor;

/** Контекстное меню штатного поля текущего метода в строке состояния EDT. */
public final class CurrentMethodStatusLineHook implements IStartup
{
    private static final String COPY_ITEM = "tormozit.currentMethodStatus.copy"; //$NON-NLS-1$
    private static final String OWN_MENU = "tormozit.currentMethodStatus.menu"; //$NON-NLS-1$

    @Override
    public void earlyStartup()
    {
        Display display = Display.getDefault();
        display.asyncExec(() -> display.addFilter(SWT.MenuDetect, CurrentMethodStatusLineHook::onMenuDetect));
    }

    private static void onMenuDetect(Event event)
    {
        // StatusLineManager помечает созданные контролы их вкладом; разделитель поля — обычный Label.
        if (!event.doit || !(event.widget instanceof CLabel label)
            || !(label.getData() instanceof IContributionItem item)
            || !CustomTextEditorActionContributor.CURRENT_MODEL_ITEM_FIELD_ID.equals(item.getId()))
            return;

        String reference = methodReference(label);
        Menu menu = label.getMenu();
        if (reference == null)
        {
            if (menu != null && menu.getData(COPY_ITEM) instanceof MenuItem copy && !copy.isDisposed())
            {
                copy.setData(null);
                copy.setEnabled(false);
            }
            if (menu != null && Boolean.TRUE.equals(menu.getData(OWN_MENU)))
                event.doit = false;
            return;
        }

        if (menu == null)
        {
            menu = new Menu(label);
            menu.setData(OWN_MENU, Boolean.TRUE);
            label.setMenu(menu);
            Menu ownedMenu = menu;
            label.addDisposeListener(disposeEvent -> ownedMenu.dispose());
        }

        MenuItem copy;
        if (menu.getData(COPY_ITEM) instanceof MenuItem existing && !existing.isDisposed())
        {
            copy = existing;
        }
        else
        {
            copy = new MenuItem(menu, SWT.PUSH);
            copy.setText("Копировать ссылку"); //$NON-NLS-1$
            ComfortSubmenuHelper.setMenuItemTooltip(copy, "Копировать ссылку на объявление метода"); //$NON-NLS-1$
            copy.addListener(SWT.Selection, selection -> {
                if (copy.getData() instanceof String selectedReference)
                    GetRef.copyMethodRef(selectedReference, copy.getParent().getShell());
            });
            menu.setData(COPY_ITEM, copy);
        }
        copy.setData(reference);
        copy.setEnabled(true);
    }

    private static String methodReference(CLabel label)
    {
        // Подсказка этого поля содержит полную сигнатуру, даже если EDT сократила надпись.
        String signature = label.getToolTipText();
        int parameters = signature == null ? -1 : signature.indexOf('(');
        String method = parameters > 0 ? signature.substring(0, parameters) : ""; //$NON-NLS-1$

        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null && window.getShell() == label.getShell()
            ? window.getActivePage() : null;
        BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActiveEditor());
        String reference = GetRef.buildMethodRef(editor, method);
        Global.tempLog("current-method-status-menu", //$NON-NLS-1$
            "format=method method=" + method + " bslEditor=" + (editor != null) + " referenceFound=" + (reference != null)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return reference;
    }
}
