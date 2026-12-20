package tormozit;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceProxy;
import org.eclipse.core.resources.IResourceProxyVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.IWizardContainer;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IStartup;

import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerIndex;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;

/**
 * Мастер «Новый общий модуль» ({@code CommonModuleWizard}): после «Готово» ищет по модулям
 * проекта неявное создание переменной с введённым именем и запускает проверку
 * {@link ComfortCheckIds#STATIC_ACCESS_VARIABLE} только по модулям с такими строками.
 * По окончании сообщает, сколько конфликтов найдено. Панель «Проблемы конфигурации»
 * открывается только если конфликты есть: отбор по этой проверке и по подстроке имени.
 *
 * <p>Искомая строка — необязательные пробелы в начале, затем либо имя модуля отдельным
 * идентификатором и «=», либо «Для каждого», имя отдельным идентификатором и пробел.
 * Так отсекаются вхождения внутри более длинного имени и код правее другого оператора.
 */
public final class NewCommonModuleWizardHook implements IStartup
{
    private static final String SESSION_KEY = "tormozit.newCommonModuleWizard"; //$NON-NLS-1$

    private static final String WIZARD_CLASS = "com._1c.g5.v8.dt.md.ui.wizards.CommonModuleWizard"; //$NON-NLS-1$

    private static final String TOAST_TITLE = "Новый общий модуль"; //$NON-NLS-1$

    private static final String CHECK_TITLE = "Доступ к переменной / свойству"; //$NON-NLS-1$

    /** Сколько ждать появления модуля в модели, пока EDT дописывает его после «Готово». */
    private static final long MODULE_WAIT_MS = 60_000L;

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() -> install(Display.getDefault()));
    }

    private static void install(Display display)
    {
        if (display == null || display.isDisposed())
            return;
        Listener listener = event ->
        {
            if (!(event.widget instanceof Shell shell) || shell.isDisposed())
                return;
            if (shell.getData(SESSION_KEY) != null || !(shell.getData() instanceof IWizardContainer container))
                return;
            IWizardPage page = container.getCurrentPage();
            IWizard wizard = page != null ? page.getWizard() : null;
            if (wizard == null)
                return;
            if (!isCommonModuleWizard(wizard))
            {
                shell.setData(SESSION_KEY, Boolean.FALSE);
                return;
            }
            shell.setData(SESSION_KEY, Boolean.TRUE);
            if (container instanceof Window window)
                shell.addListener(SWT.Dispose, e -> onClosed(window, wizard));
        };
        display.addFilter(SWT.Activate, listener);
        display.addFilter(SWT.Show, listener);
    }

    private static boolean isCommonModuleWizard(IWizard wizard)
    {
        for (Class<?> type = wizard.getClass(); type != null; type = type.getSuperclass())
            if (WIZARD_CLASS.equals(type.getName()))
                return true;
        return false;
    }

    private static void onClosed(Window window, IWizard wizard)
    {
        if (window.getReturnCode() != Window.OK)
            return;
        try
        {
            Object context = Global.invoke(wizard, "getContext"); //$NON-NLS-1$
            Object model = Global.invoke(context, "getModel"); //$NON-NLS-1$
            String name = model instanceof MdObject md && md.getName() != null ? md.getName().trim() : ""; //$NON-NLS-1$
            Object v8 = Global.invoke(context, "getV8project"); //$NON-NLS-1$
            IProject project = v8 instanceof IV8Project iv8 ? iv8.getProject() : null;
            if (name.isEmpty() || project == null || !project.isAccessible())
                return;
            schedule(project, name);
        }
        catch (RuntimeException e)
        {
            Global.logError("NewCommonModule", "onClosed", e); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static void schedule(IProject project, String moduleName)
    {
        Job job = Job.create("Поиск переменных «" + moduleName + "»", monitor -> //$NON-NLS-1$ //$NON-NLS-2$
        {
            monitor.beginTask("Поиск переменных «" + moduleName + "»", IProgressMonitor.UNKNOWN); //$NON-NLS-1$ //$NON-NLS-2$
            try
            {
                run(project, moduleName, monitor);
            }
            catch (RuntimeException e)
            {
                toast("Поиск переменных прерван: " + e.getClass().getSimpleName()); //$NON-NLS-1$
            }
            finally
            {
                monitor.done();
            }
            return org.eclipse.core.runtime.Status.OK_STATUS;
        });
        job.schedule();
    }

    private static void run(IProject project, String moduleName, IProgressMonitor monitor)
    {
        List<IFile> files = findAssignments(project, moduleName, monitor);
        if (monitor.isCanceled())
            return;
        if (files.isEmpty())
        {
            toast("Неявного создания переменных с именем «" + moduleName + "» нового общего модуля не найдено"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (!waitForModule(project, moduleName, monitor))
        {
            toast("Общий модуль «" + moduleName + "» ещё не попал в модель проекта, проверка не запущена"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        boolean[] enabled = { false };
        CheckUid uid = variableCheck(project, enabled);
        if (uid == null)
        {
            toast("Проверка «" + CHECK_TITLE + "» недоступна"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (!enabled[0])
        {
            toast("Проверка «" + CHECK_TITLE + "» выключена. Включите её в списке «Проверки», " //$NON-NLS-1$ //$NON-NLS-2$
                + "чтобы найти конфликты имени «" + moduleName + "»."); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        boolean done = ComfortCheckRecompute.recomputeModuleChecks(project, files,
            Set.of(ComfortCheckIds.STATIC_ACCESS_VARIABLE), null);
        if (!done)
        {
            if (!monitor.isCanceled())
                toast("Не удалось запустить проверку «" + CHECK_TITLE + "» для найденных модулей"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        Integer conflicts = conflictCount(project, uid, moduleName);
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(() ->
            {
                notifyCheckFinished(moduleName, conflicts);
                if (conflicts != null && conflicts.intValue() > 0)
                    ProblemViewHook.showForCheckAndText(uid, project, moduleName);
            });
    }

    /**
     * Число конфликтов этой проверки с подстрокой имени — тот же отбор, что у панели.
     * {@code null} — маркеры прочитать не удалось.
     */
    private static Integer conflictCount(IProject project, CheckUid uid, String moduleName)
    {
        IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        if (markers == null || repository == null)
            return null;
        String code = repository.getShortUid(uid, project);
        if (code == null)
            code = uid.getCheckId();
        MarkerFilter filter = MarkerFilter.createProjectFilter(project);
        filter.addValue(MarkerIndex.CHECK_ID, code);
        filter.setSearchPattern(ProblemViewHook.problemSearchPattern(moduleName));
        int count = 0;
        try (Stream<Marker> stream = markers.createReader(project).markers(filter))
        {
            for (Marker marker : (Iterable<Marker>)stream::iterator)
                if (marker != null)
                    count++;
        }
        catch (RuntimeException ignored)
        {
            return null;
        }
        return Integer.valueOf(count);
    }

    private static void notifyCheckFinished(String moduleName, Integer conflicts)
    {
        if (conflicts == null)
        {
            toast("Проверка «" + CHECK_TITLE + "» завершена. Сколько конфликтов найдено, прочитать не удалось."); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (conflicts.intValue() == 0)
        {
            toast("Проверка «" + CHECK_TITLE + "» завершена. Конфликтов имени «" //$NON-NLS-1$ //$NON-NLS-2$
                + moduleName + "» не найдено."); //$NON-NLS-1$
            return;
        }
        toast("Проверка «" + CHECK_TITLE + "» завершена. Конфликтов имени «" //$NON-NLS-1$ //$NON-NLS-2$
            + moduleName + "»: " + conflicts + "."); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static List<IFile> findAssignments(IProject project, String moduleName, IProgressMonitor monitor)
    {
        List<IFile> files = new ArrayList<>();
        String ownFolder = ("/CommonModules/" + moduleName + "/").toLowerCase(Locale.ROOT); //$NON-NLS-1$ //$NON-NLS-2$
        try
        {
            project.accept(new IResourceProxyVisitor()
            {
                @Override
                public boolean visit(IResourceProxy proxy) throws CoreException
                {
                    if (monitor.isCanceled())
                        return false;
                    if (proxy.getType() != IResource.FILE)
                        return true;
                    String fileName = proxy.getName();
                    if (fileName.length() < 5 || !fileName.regionMatches(true, fileName.length() - 4, ".bsl", 0, 4)) //$NON-NLS-1$
                        return true;
                    String path = proxy.requestFullPath().toString();
                    if (path.toLowerCase(Locale.ROOT).contains(ownFolder))
                        return true;
                    if (proxy.requestResource() instanceof IFile file && assignsName(file, moduleName))
                        files.add(file);
                    return true;
                }
            }, IResource.NONE);
        }
        catch (CoreException ignored)
        {
            return files;
        }
        return files;
    }

    /** В файле есть присвоение имени в начале строки или «Для каждого Имя ». */
    private static boolean assignsName(IFile file, String moduleName)
    {
        Charset charset = StandardCharsets.UTF_8;
        try
        {
            String name = file.getCharset();
            if (name != null)
                charset = Charset.forName(name);
        }
        catch (CoreException | IllegalArgumentException ignored)
        {
            charset = StandardCharsets.UTF_8;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getContents(), charset)))
        {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null)
            {
                if (first)
                {
                    first = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF')
                        line = line.substring(1);
                }
                if (assignsAtLineStart(line, moduleName) || forEachAtLineStart(line, moduleName))
                    return true;
            }
        }
        catch (Exception ignored)
        {
            return false;
        }
        return false;
    }

    private static boolean assignsAtLineStart(String line, String moduleName)
    {
        int index = 0;
        int length = line.length();
        while (index < length && isSpace(line.charAt(index)))
            index++;
        int nameLength = moduleName.length();
        if (index + nameLength > length || !line.regionMatches(true, index, moduleName, 0, nameLength))
            return false;
        int after = index + nameLength;
        if (after < length)
        {
            char next = line.charAt(after);
            if (Character.isLetterOrDigit(next) || next == '_')
                return false;
        }
        while (after < length && isSpace(line.charAt(after)))
            after++;
        return after < length && line.charAt(after) == '=';
    }

    /** «Для каждого Имя » в начале строки. Имя — отдельный идентификатор, после него пробел. */
    private static boolean forEachAtLineStart(String line, String moduleName)
    {
        int index = 0;
        int length = line.length();
        while (index < length && isSpace(line.charAt(index)))
            index++;
        String prefix = "Для каждого"; //$NON-NLS-1$
        if (index + prefix.length() > length || !line.regionMatches(true, index, prefix, 0, prefix.length()))
            return false;
        int after = index + prefix.length();
        if (after >= length || !isSpace(line.charAt(after)))
            return false;
        while (after < length && isSpace(line.charAt(after)))
            after++;
        int nameLength = moduleName.length();
        if (after + nameLength > length || !line.regionMatches(true, after, moduleName, 0, nameLength))
            return false;
        int nameEnd = after + nameLength;
        if (nameEnd < length)
        {
            char next = line.charAt(nameEnd);
            if (Character.isLetterOrDigit(next) || next == '_')
                return false;
        }
        return nameEnd < length && isSpace(line.charAt(nameEnd));
    }

    private static boolean isSpace(char character)
    {
        return character == ' ' || character == '\t' || character == '\u00A0';
    }

    private static boolean waitForModule(IProject project, String moduleName, IProgressMonitor monitor)
    {
        IBmModelManager models = Global.getOsgiService(IBmModelManager.class);
        if (models == null)
            return false;
        String fqn = "CommonModule." + moduleName; //$NON-NLS-1$
        long deadline = System.currentTimeMillis() + MODULE_WAIT_MS;
        while (!monitor.isCanceled() && System.currentTimeMillis() < deadline)
        {
            try
            {
                Object model = models.getModel(project);
                Object engine = Global.invoke(model, "getEngine"); //$NON-NLS-1$
                if (Global.invoke(engine, "getTopObjectByFqn", fqn) != null) //$NON-NLS-1$
                    return true;
            }
            catch (RuntimeException ignored)
            {
                // Модель ещё дописывает модуль.
            }
            try
            {
                Thread.sleep(300);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    /** {@code enabled[0]} — проверка есть в профиле и включена. */
    private static CheckUid variableCheck(IProject project, boolean[] enabled)
    {
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        if (repository == null)
            return null;
        Set<CheckUid> uids = repository.toUid(ComfortCheckIds.STATIC_ACCESS_VARIABLE, project);
        if (uids == null || uids.isEmpty())
            return null;
        CheckUid any = null;
        for (CheckUid uid : uids)
        {
            if (any == null)
                any = uid;
            var settings = repository.getSettings(uid, project);
            if (settings != null && settings.isEnabled())
            {
                enabled[0] = true;
                return uid;
            }
        }
        return any;
    }

    private static void toast(String message)
    {
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(() -> ToastNotification.show(TOAST_TITLE, message, 8_000));
    }
}
