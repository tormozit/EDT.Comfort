package tormozit;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.ParameterizedCommand;
import org.eclipse.core.expressions.EvaluationContext;
import org.eclipse.core.expressions.IEvaluationContext;
import org.eclipse.core.expressions.PropertyTester;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.ISources;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.handlers.IHandlerService;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.compare.core.ComparisonProcessStatus;
import com._1c.g5.v8.dt.compare.core.IComparisonSession;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;

/**
 * «Сравнить/объединить» при выделении одного объекта навигатора: подбирает
 * одноимённый объект в другом проекте и вызывает штатную команду EDT.
 */
public final class NavigatorCompareMergeSingleHandler extends AbstractHandler
{
    private static final String NATIVE_COMMAND_ID = "com._1c.g5.v8.dt.compare.ui.openCompareWizard"; //$NON-NLS-1$
    private static final String COMPARE_EDITOR_ID = "com._1c.g5.v8.dt.compare.ui.editor"; //$NON-NLS-1$
    private static final String PARSE_BSL_PREFERENCE = "com._1c.g5.v8.dt.compare.ui.parseBslModuleStructure"; //$NON-NLS-1$
    private static final String SETUP_DIALOG_SUFFIX = "ObjectDescriptionSetupComparisonDialog"; //$NON-NLS-1$
    private static final String SETUP_DIALOG_HOOK = "tormozit.parseBslModuleStructureMemory"; //$NON-NLS-1$
    private static final int REVEAL_ATTEMPTS = 40;
    private static final int REVEAL_RETRY_MILLIS = 250;
    private static final long SESSION_WAIT_MILLIS = 30 * 60_000L;
    private static final long SESSION_POLL_MILLIS = 200L;

    /** Редакторы сравнения, уже открытые в момент команды: метод выделяется только в новом. */
    private static final Set<IEditorPart> editorsBeforeCommand =
        java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private static volatile ModuleMethodTarget pendingMethod;

    private static final String CHOOSE_PROJECT_TITLE = "Выберите проект объекта сравнения"; //$NON-NLS-1$
    private static final String CHOOSE_PROJECT_MESSAGE =
            "Выберите проект с одноимённым объектом:"; //$NON-NLS-1$

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException
    {
        MdObject source = selectedMdObject(menuSelection(event));
        if (source == null)
            return null;
        List<Peer> peers = findPeers(source);
        if (peers.isEmpty())
            return null;
        Peer peer = peers.size() == 1
                ? peers.get(0)
                : choosePeer(HandlerUtil.getActiveShell(event), peers);
        if (peer == null)
            return null;
        openNativeCompare(source, peer.object, HandlerUtil.getActiveShell(event));
        return null;
    }

    private static List<Peer> findPeers(MdObject source)
    {
        List<Peer> peers = new ArrayList<>();
        if (source == null)
            return peers;
        String fullName = fullNameOf(source);
        if (fullName == null)
            return peers;
        IV8ProjectManager manager = Global.getOsgiService(IV8ProjectManager.class);
        if (manager == null)
            return peers;
        IV8Project sourceProject = manager.getProject(source);
        IProject sourceWs = sourceProject != null ? sourceProject.getProject() : null;
        for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects())
        {
            if (project == null || !project.isOpen() || project.equals(sourceWs))
                continue;
            IV8Project v8 = manager.getProject(project);
            if (v8 == null)
                continue;
            EObject resolved = GoToDefinition.resolveEObjectByQualifiedName(fullName, v8);
            if (resolved instanceof MdObject md && resolved != source)
                peers.add(new Peer(md, project));
        }
        peers.sort((a, b) -> a.project.getName().compareToIgnoreCase(b.project.getName()));
        return peers;
    }

    private static String fullNameOf(MdObject object)
    {
        String fromRef = GetRef.eObjectToFullName(object);
        if (fromRef != null && !fromRef.isBlank())
            return fromRef;
        if (object instanceof IBmObject bm && !(object instanceof BasicForm))
        {
            String fqn = bm.bmGetFqn();
            if (fqn != null && !fqn.isBlank())
                return fqn;
        }
        return null;
    }

    private static MdObject selectedMdObject(IStructuredSelection selection)
    {
        if (selection == null || selection.size() != 1)
            return null;
        Object first = selection.getFirstElement();
        if (first instanceof MdObject md)
            return md;
        EObject resolved = NavigatorElementModels.resolveEObject(first);
        return resolved instanceof MdObject md ? md : null;
    }

    private static IStructuredSelection menuSelection(ExecutionEvent event)
    {
        ISelection selection = HandlerUtil.getActiveMenuSelection(event);
        if (selection instanceof IStructuredSelection structured && !structured.isEmpty())
            return structured;
        return HandlerUtil.getCurrentStructuredSelection(event);
    }

    private static Peer choosePeer(Shell shell, List<Peer> peers)
    {
        ElementListSelectionDialog dialog = new ElementListSelectionDialog(shell, new LabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return element instanceof Peer peer ? peer.project.getName() : String.valueOf(element);
            }
        });
        dialog.setTitle(Global.withPluginWindowTitle(CHOOSE_PROJECT_TITLE));
        dialog.setMessage(CHOOSE_PROJECT_MESSAGE);
        dialog.setElements(peers.toArray());
        dialog.setInitialSelections(new Object[] { peers.get(0) });
        if (dialog.open() != Window.OK)
            return null;
        Object[] selected = dialog.getResult();
        return selected != null && selected.length > 0 && selected[0] instanceof Peer peer
                ? peer : null;
    }

    private static void openNativeCompare(MdObject source, MdObject peer, Shell shell)
    {
        IHandlerService handlers = PlatformUI.getWorkbench().getService(IHandlerService.class);
        ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (handlers == null || commands == null)
            return;
        Command command = commands.getCommand(NATIVE_COMMAND_ID);
        if (command == null || !command.isDefined())
            return;
        IStructuredSelection pair = new StructuredSelection(new Object[] { source, peer });
        IEvaluationContext context = new EvaluationContext(handlers.getCurrentState(), pair);
        context.addVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME, pair);
        if (shell != null)
            context.addVariable(ISources.ACTIVE_SHELL_NAME, shell);
        try
        {
            handlers.executeCommandInContext(new ParameterizedCommand(command, null), null, context);
        }
        catch (Exception e)
        {
            Global.log("NavigatorCompareMergeSingle: " + e); //$NON-NLS-1$
        }
    }

    /**
     * Видимость пункта меню: в другом проекте есть объект с тем же полным именем.
     */
    public static final class HasPeerInOtherProjectTester extends PropertyTester
    {
        @Override
        public boolean test(Object receiver, String property, Object[] args, Object expectedValue)
        {
            MdObject source = receiver instanceof MdObject md
                    ? md
                    : (NavigatorElementModels.resolveEObject(receiver) instanceof MdObject md
                            ? md : null);
            return source != null && !findPeers(source).isEmpty();
        }
    }

    private static final class Peer
    {
        private final MdObject object;
        private final IProject project;

        private Peer(MdObject object, IProject project)
        {
            this.object = object;
            this.project = project;
        }
    }

    /**
     * Диалог «Сравнить и объединить объекты» читает флажок «Сравнивать модули с учетом
     * структуры» из настройки {@code com._1c.g5.v8.dt.compare.ui.parseBslModuleStructure}
     * и не записывает её. Сохраняем значение при закрытии окна.
     */
    static void installParseBslModuleStructureMemory()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.addFilter(SWT.Show, event ->
        {
            if (!(event.widget instanceof Shell shell) || shell.isDisposed())
                return;
            Object dialog = shell.getData();
            if (dialog == null || !dialog.getClass().getName().endsWith(SETUP_DIALOG_SUFFIX))
                return;
            if (Boolean.TRUE.equals(shell.getData(SETUP_DIALOG_HOOK)))
                return;
            shell.setData(SETUP_DIALOG_HOOK, Boolean.TRUE);
            // «Сравнить» и «Отмена» идут в Window.close() → shell.dispose(), без SWT.Close.
            shell.addListener(SWT.Dispose, dispose -> saveParseBslModuleStructure(dialog));
        });
    }

    private static void saveParseBslModuleStructure(Object dialog)
    {
        try
        {
            Object value = Global.call(dialog, "isParseBslModuleStructure"); //$NON-NLS-1$
            if (!(value instanceof Boolean parseBsl))
                return;
            Bundle bundle = Platform.getBundle("com._1c.g5.v8.dt.compare.ui"); //$NON-NLS-1$
            if (bundle == null)
                return;
            Class<?> pluginClass = bundle.loadClass("com._1c.g5.v8.dt.internal.compare.ui.CompareUiPlugin"); //$NON-NLS-1$
            Object plugin = Global.invoke(pluginClass, "getDefault"); //$NON-NLS-1$
            Object store = plugin != null ? Global.invoke(plugin, "getPreferenceStore") : null; //$NON-NLS-1$
            if (!(store instanceof IPreferenceStore preferences))
                return;
            preferences.setValue(PARSE_BSL_PREFERENCE, parseBsl.booleanValue());
            if (preferences instanceof IPersistentPreferenceStore persistent && persistent.needsSaving())
                persistent.save();
        }
        catch (Exception ignored)
        {
            // Сбой записи настройки не должен мешать закрытию диалога.
        }
    }

    /**
     * До мастера сравнения: если активен редактор модуля выделенного объекта и каретка
     * в методе, запомнить метод — после открытия сравнения выделить его в дереве.
     */
    static void captureModuleMethod(ExecutionEvent event)
    {
        pendingMethod = null;
        editorsBeforeCommand.clear();
        rememberOpenCompareEditors();
        IStructuredSelection selection = HandlerUtil.getCurrentStructuredSelection(event);
        List<String> objectFqns = fqnsOf(selection);
        IEditorPart active = HandlerUtil.getActiveEditor(event);
        BslXtextEditor bsl = GetRef.getActiveBslEditor(active);
        ModuleMethodTarget target = bsl == null ? null : moduleMethodTarget(bsl, objectFqns);
        pendingMethod = target;
    }

    /**
     * Команда завершилась. Если редактор сравнения уже открылся, переход к методу забран
     * в {@link #onCompareEditorOpened}. Иначе (отмена диалога) отложенный метод снимается
     * после текущей очереди событий — открытие редактора из этой же команды успевает раньше.
     */
    static void discardPendingMethod()
    {
        ModuleMethodTarget target = pendingMethod;
        if (target == null)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
        {
            pendingMethod = null;
            return;
        }
        display.asyncExec(() ->
        {
            if (pendingMethod == target)
                pendingMethod = null;
        });
    }

    /** Новый редактор сравнения, открытый этой командой, получает отложенный метод. */
    static void onCompareEditorOpened(IEditorPart editor)
    {
        ModuleMethodTarget target = pendingMethod;
        if (target == null || editor == null || editorsBeforeCommand.contains(editor))
            return;
        pendingMethod = null;
        scheduleReveal(editor, target);
    }

    private static void rememberOpenCompareEditors()
    {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window == null)
            return;
        for (IWorkbenchPage page : window.getPages())
            for (IEditorReference reference : page.getEditorReferences())
                if (COMPARE_EDITOR_ID.equals(reference.getId()))
                {
                    IEditorPart editor = reference.getEditor(false);
                    if (editor != null)
                        editorsBeforeCommand.add(editor);
                }
    }

    private static void scheduleReveal(IEditorPart editor, ModuleMethodTarget target)
    {
        Job job = new Job("Сравнение: переход к методу модуля") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                long deadline = System.currentTimeMillis() + SESSION_WAIT_MILLIS;
                while (System.currentTimeMillis() < deadline)
                {
                    if (editor.getSite() == null || editor.getSite().getShell() == null
                        || editor.getSite().getShell().isDisposed())
                        return Status.CANCEL_STATUS;
                    IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
                    if (session != null)
                    {
                        ComparisonProcessStatus status = session.getStatus();
                        if (status == ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                            break;
                        if (status == ComparisonProcessStatus.COMPARISON_MERGE_PROCESS_CANCELLED)
                            return Status.CANCEL_STATUS;
                    }
                    try
                    {
                        Thread.sleep(SESSION_POLL_MILLIS);
                    }
                    catch (InterruptedException interrupted)
                    {
                        return Status.CANCEL_STATUS;
                    }
                }
                Display display = editor.getSite().getShell().getDisplay();
                display.asyncExec(() -> revealAttempt(editor, target, 1));
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    private static void revealAttempt(IEditorPart editor, ModuleMethodTarget target, int attempt)
    {
        if (editor.getSite() == null || editor.getSite().getShell() == null
            || editor.getSite().getShell().isDisposed())
            return;
        boolean focus = editor.getSite().getPage() != null
            && editor.getSite().getPage().getActiveEditor() == editor;
        int result = CompareConfigMenuHook.revealModuleMethod(editor, target.objectFqn, target.moduleStem,
            target.methodName, focus);
        if (result > 0 || result < 0 || attempt >= REVEAL_ATTEMPTS)
            return;
        editor.getSite().getShell().getDisplay().timerExec(REVEAL_RETRY_MILLIS,
            () -> revealAttempt(editor, target, attempt + 1));
    }

    private static ModuleMethodTarget moduleMethodTarget(BslXtextEditor editor, List<String> objectFqns)
    {
        if (objectFqns.isEmpty() || editor.getEditorInput() == null)
            return null;
        IFile file = editor.getEditorInput().getAdapter(IFile.class);
        if (file == null)
            return null;
        GetRef.ModuleRef moduleRef = GetRef.pathToModuleRef(file.getProjectRelativePath().toString());
        if (moduleRef == null || moduleRef.modulePath == null)
            return null;
        String ownerFqn = MdTypeMapping.anyFullNameToBmFqn(moduleRef.modulePath);
        if (ownerFqn == null || !objectFqns.contains(ownerFqn))
            return null;
        String methodName = methodAtCaret(editor);
        if (methodName == null || methodName.isBlank())
            return null;
        String fileName = file.getName();
        int dot = fileName.lastIndexOf('.');
        String stem = dot > 0 ? fileName.substring(0, dot) : fileName;
        return new ModuleMethodTarget(ownerFqn, stem, methodName);
    }

    private static String methodAtCaret(BslXtextEditor editor)
    {
        var viewer = editor.getInternalSourceViewer();
        if (viewer == null || viewer.getDocument() == null || viewer.getSelectionProvider() == null)
            return null;
        IDocument document = viewer.getDocument();
        if (!(viewer.getSelectionProvider().getSelection() instanceof ITextSelection text))
            return null;
        return GetRef.findEnclosingMethodName(document, text.getStartLine() + 1);
    }

    private static List<String> fqnsOf(IStructuredSelection selection)
    {
        List<String> fqns = new ArrayList<>();
        if (selection == null)
            return fqns;
        for (Object element : selection.toList())
        {
            MdObject object = null;
            if (element instanceof MdObject md)
                object = md;
            else if (NavigatorElementModels.resolveEObject(element) instanceof MdObject resolved)
                object = resolved;
            String fqn = bmFqn(object);
            if (fqn != null && !fqns.contains(fqn))
                fqns.add(fqn);
        }
        return fqns;
    }

    private static String bmFqn(MdObject object)
    {
        if (object == null)
            return null;
        String fullName = fullNameOf(object);
        if (fullName == null)
            return null;
        String fqn = MdTypeMapping.anyFullNameToBmFqn(fullName);
        return fqn != null ? fqn : fullName;
    }

    private static final class ModuleMethodTarget
    {
        private final String objectFqn;
        private final String moduleStem;
        private final String methodName;

        private ModuleMethodTarget(String objectFqn, String moduleStem, String methodName)
        {
            this.objectFqn = objectFqn;
            this.moduleStem = moduleStem;
            this.methodName = methodName;
        }

        @Override
        public String toString()
        {
            return objectFqn + " " + moduleStem + " " + methodName; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }
}
