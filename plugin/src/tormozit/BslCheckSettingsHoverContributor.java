package tormozit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.ui.PlatformUI;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.ContributionManager;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuCreator;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.bsl.ui.hover.IBslHoverContributor;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerIndex;
import com._1c.g5.v8.dt.validation.marker.PlainEObjectMarker;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerReader;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;

/**
 * Кнопка «Открыть настройку проверки» в подсказке предупреждения в редакторе
 * модуля — в тулбаре подсказки, рядом со штатной кнопкой EDT «Открыть
 * проверку...» ({@code CheckDescriptionHoverContributor} бандла
 * {@code com._1c.g5.v8.dt.ui.validation}). Открывает страницу «Проверки»
 * параметров проекта с выделенной строкой проверки — как двойной щелчок в
 * колонке «Код проверки» панели (см. {@link ProblemViewHook}). Штатный дропдаун
 * «Открыть проверку...» заменяется кнопкой без меню: обе кнопки работают с
 * проверкой текущей страницы подсказки.
 *
 * <p>Регистрируется extension point'ом EDT
 * {@code com._1c.g5.v8.dt.bsl.ui.bslHoverContributor}. Предупреждения проверок
 * приходят в подсказку как {@link XtextAnnotation} с кодом {@code SU...}
 * (короткий код проверки в пределах проекта). Для внутренних диагностик BSL
 * используется исходный код из каталога страницы «Проверки», для живой отметки
 * ошибки запроса в литерале ({@link BslQueryLiteralSupport}) — {@code bsl-ql-hub}.
 *
 * <p>Отдельный файл, а не вложенный класс: точка входа из {@code plugin.xml}.
 */
public final class BslCheckSettingsHoverContributor implements IBslHoverContributor
{
    /** Префикс кодов проблем проверок конфигурации в модуле (короткий UID вида {@code SU47}). */
    private static final String CHECK_ISSUE_PREFIX = "SU"; //$NON-NLS-1$

    private static final String ACTION_TEXT = "Открыть настройку проверки"; //$NON-NLS-1$
    private static final String DESCRIPTION_TEXT = "Открыть описание проверки"; //$NON-NLS-1$
    private static final String EDT_DESCRIPTION_DROPDOWN_CLASS = "CheckDescriptionHoverContributor$ToolbarDropdownAction"; //$NON-NLS-1$

    private static final String ICON_BUNDLE = "com._1c.g5.v8.dt.ui"; //$NON-NLS-1$
    private static final String ICON_PATH = "icons/etool16/show_properties.png"; //$NON-NLS-1$

    private static volatile ImageDescriptor iconDescriptor;

    @Override
    public void fillToolBar(IToolBarManager manager, Collection<Annotation> annotations)
    {
        if (manager == null || annotations == null || annotations.isEmpty())
            return;
        Set<String> codes = collectCheckCodes(annotations);
        IProject project = resolveProject(annotations);
        if (project == null && annotations.stream().anyMatch(a -> a instanceof XtextAnnotation
            || BslQueryLiteralSupport.isLiveQueryAnnotation(a)))
            project = Global.getActiveProject(Global.getActivePage(), false);
        if (project == null)
            return;
        // Ошибка без кода проверки (например, синтаксическая) тоже есть в панели «Проблемы».
        if (!codes.isEmpty())
            addToToolBar(manager, new OpenCheckSettingsAction(new ArrayList<>(codes), annotations, project));
        // Живая отметка запроса бывает и без маркера хаба в «Проблемах» — искать там нечего.
        if (!annotations.stream().allMatch(BslQueryLiteralSupport::isLiveQueryAnnotation))
            addToToolBar(manager, new FindInProblemsAction(annotations, project));
        if (!codes.isEmpty())
            replaceDescriptionDropdown(manager, annotations);
        Debug.log("fillToolBar: " + codes); //$NON-NLS-1$
    }

    /**
     * Штатный дропдаун EDT «Открыть проверку...» ({@code CheckDescriptionHoverContributor$ToolbarDropdownAction},
     * пункты — {@code ValidationPreferencesAction} с полем {@code shortCheckUid}) заменяется
     * кнопкой без меню, открывающей описание проверки текущей страницы подсказки.
     */
    private static void replaceDescriptionDropdown(IToolBarManager manager, Collection<Annotation> annotations)
    {
        if (!(manager instanceof ContributionManager contributionManager))
            return;
        IContributionItem[] items = contributionManager.getItems();
        for (int i = 0; i < items.length; i++)
        {
            if (!(items[i] instanceof ActionContributionItem item)
                || !(item.getAction() instanceof IMenuCreator)
                || !item.getAction().getClass().getName().endsWith(EDT_DESCRIPTION_DROPDOWN_CLASS))
                continue;
            Map<String, IAction> byCode = new LinkedHashMap<>();
            if (Global.getField(item.getAction(), "items") instanceof List<?> inner) //$NON-NLS-1$
            {
                for (Object o : inner)
                {
                    IAction action = o instanceof ActionContributionItem aci ? aci.getAction() : null;
                    if (action != null && Global.getField(action, "shortCheckUid") instanceof String code) //$NON-NLS-1$
                        byCode.putIfAbsent(code, action);
                }
            }
            if (byCode.isEmpty())
            {
                Debug.log("replaceDescriptionDropdown: нет пунктов"); //$NON-NLS-1$
                return;
            }
            contributionManager.remove(item);
            contributionManager.insert(i, new ActionContributionItem(
                new OpenCheckDescriptionAction(byCode, annotations, item.getAction().getImageDescriptor())));
            return;
        }
    }

    /**
     * Код проверки текущей страницы подсказки. {@code pageKnown=false} — страницу
     * определить не удалось (тогда кнопки берут первую проверку).
     */
    private record CurrentPage(boolean pageKnown, String code)
    {
        static CurrentPage resolve(Collection<Annotation> annotations)
        {
            Annotation current = BslModuleSpellCheckHook.currentAnnotationHoverAnnotation(annotations);
            return new CurrentPage(current != null, checkCode(current));
        }

        boolean isCheck()
        {
            return !pageKnown || code != null;
        }
    }

    /** Открыть описание проверки текущей страницы — вместо штатного дропдауна EDT. */
    private static final class OpenCheckDescriptionAction extends Action
    {
        private final Map<String, IAction> byCode;
        private final Collection<Annotation> annotations;

        OpenCheckDescriptionAction(Map<String, IAction> byCode, Collection<Annotation> annotations,
            ImageDescriptor image)
        {
            super(DESCRIPTION_TEXT, AS_PUSH_BUTTON);
            this.byCode = byCode;
            this.annotations = new ArrayList<>(annotations);
            if (image != null)
                setImageDescriptor(image);
            CurrentPage page = CurrentPage.resolve(annotations);
            IAction target = page.code() != null ? byCode.get(page.code()) : null;
            boolean enabled = page.isCheck() && (!page.pageKnown() || target != null);
            setEnabled(enabled);
            String text = target != null ? target.getText() : DESCRIPTION_TEXT;
            setToolTipText(TooltipText.wrap(Display.getCurrent(), null, (enabled
                ? text
                : DESCRIPTION_TEXT + ".\nНедоступно: на текущей странице подсказки не проверка конфигурации") //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        }

        @Override
        public void run()
        {
            CurrentPage page = CurrentPage.resolve(annotations);
            Debug.log("description run: current=" + page.code() + " codes=" + byCode.keySet()); //$NON-NLS-1$ //$NON-NLS-2$
            IAction target = page.pageKnown()
                ? (page.code() != null ? byCode.get(page.code()) : null)
                : byCode.values().iterator().next();
            if (target != null)
                target.run();
        }
    }

    /**
     * Короткий UID проверки EDT или код внутренней диагностики из каталога. Живая отметка
     * ошибки запроса в литерале относится к проверке {@code bsl-ql-hub}.
     */
    private static String checkCode(Annotation annotation)
    {
        if (BslQueryLiteralSupport.isLiveQueryAnnotation(annotation))
            return BslQueryLiteralSupport.HUB_CHECK_ID;
        if (!(annotation instanceof XtextAnnotation xtext) || xtext.getUriToProblem() == null)
            return null;
        String code = xtext.getIssueCode();
        return code != null && !code.isBlank()
            && (code.startsWith(CHECK_ISSUE_PREFIX) || ValidationChecksFilterHook.isInternalBslCheckCode(code))
            ? code : null;
    }

    /**
     * Вставляет кнопку непосредственно перед штатным дропдауном EDT «Открыть
     * проверку...» (единственный {@link IMenuCreator} в этом тулбаре), а без него —
     * в начало: кнопки настроек и описания проверки должны стоять рядом, а не по
     * разным концам тулбара после кнопок навигации и синтакс-помощника.
     */
    private static void addToToolBar(IToolBarManager manager, IAction action)
    {
        IContributionItem contribution = new ActionContributionItem(action);
        if (manager instanceof ContributionManager contributionManager)
        {
            IContributionItem[] items = contributionManager.getItems();
            for (int i = 0; i < items.length; i++)
            {
                if (items[i] instanceof ActionContributionItem item
                    && item.getAction() instanceof IMenuCreator)
                {
                    contributionManager.insert(i, contribution);
                    return;
                }
            }
            contributionManager.insert(0, contribution);
            return;
        }
        manager.add(contribution);
    }

    /** Уникальные коды проверок и внутренних диагностик, в порядке появления. */
    private static Set<String> collectCheckCodes(Collection<Annotation> annotations)
    {
        Set<String> codes = new LinkedHashSet<>();
        for (Annotation annotation : annotations)
        {
            String code = checkCode(annotation);
            if (code != null)
                codes.add(code);
        }
        return codes;
    }

    private static IProject resolveProject(Collection<Annotation> annotations)
    {
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        if (lookup == null)
            return null;
        for (Annotation annotation : annotations)
        {
            if (!(annotation instanceof XtextAnnotation xtext))
                continue;
            URI uri = xtext.getUriToProblem();
            if (uri == null)
                continue;
            IProject project = lookup.getProject(uri);
            if (project != null)
                return project;
        }
        return null;
    }

    private static ImageDescriptor iconDescriptor()
    {
        ImageDescriptor descriptor = iconDescriptor;
        if (descriptor == null)
        {
            try
            {
                Bundle bundle = Platform.getBundle(ICON_BUNDLE);
                if (bundle != null)
                {
                    descriptor = ImageDescriptor.createFromURL(bundle.getEntry(ICON_PATH));
                    iconDescriptor = descriptor;
                }
            }
            catch (RuntimeException e)
            {
                descriptor = null;
            }
        }
        return descriptor;
    }

    /**
     * Как {@code ValidationPreferencesAction.Mode.OPEN_PREFERENCES} EDT: страница
     * «Проверки» параметров проекта с выделенной строкой проверки.
     *
     * <p>Если в точке наведения несколько проверок, открывается та, чью страницу
     * («◀ n/m ▶») подсказка показывает в момент нажатия — без списка выбора. На
     * странице без проверки (например, орфография) кнопка недоступна.
     */
    private static final class OpenCheckSettingsAction extends Action
    {
        private final IProject project;
        private final List<String> codes;
        private final Collection<Annotation> annotations;

        OpenCheckSettingsAction(List<String> codes, Collection<Annotation> annotations, IProject project)
        {
            super(ACTION_TEXT, AS_PUSH_BUTTON);
            this.codes = codes;
            this.annotations = new ArrayList<>(annotations);
            this.project = project;
            ImageDescriptor descriptor = iconDescriptor();
            if (descriptor != null)
                setImageDescriptor(descriptor);
            // Тулбар перезаполняется при каждом листании страниц — доступность по текущей странице.
            boolean enabled = CurrentPage.resolve(annotations).isCheck();
            setEnabled(enabled);
            setToolTipText(TooltipText.wrap(Display.getCurrent(), null, (enabled
                ? "Открыть настройку этой проверки на странице «Проверки» параметров проекта" //$NON-NLS-1$
                : "Открыть настройку проверки.\nНедоступно: на текущей странице подсказки не проверка конфигурации") //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        }

        @Override
        public void run()
        {
            CurrentPage page = CurrentPage.resolve(annotations);
            Debug.log("run: current=" + page.code() + " codes=" + codes); //$NON-NLS-1$ //$NON-NLS-2$
            // Страница определена, но это не проверка — открывать нечего.
            if (!page.isCheck())
                return;
            String code = page.code() != null ? page.code() : codes.get(0);
            Shell shell = Display.getCurrent() != null ? Display.getCurrent().getActiveShell() : null;
            ProblemViewHook.openCheckSettings(shell, project, code);
        }
    }

    /**
     * «Найти в панели «Проблемы»» (issue 1013): находит маркер проблемы текущей страницы
     * подсказки и выделяет его в панели. При разных схемах URI редактора и индекса
     * сопоставляет предупреждение по модулю и смещению.
     */
    private static final class FindInProblemsAction extends Action
    {
        private static final String TEXT = "Найти в панели «Проблемы»"; //$NON-NLS-1$
        private static final String NOTIFICATION_TITLE = "Найти в панели";
        private static final String MISSING_MARKER = "Для этой проблемы редактора нет маркера в панели «Проблемы»";

        private record ProblemLocation(String code, URI uri, Integer offset, String text) {}

        private record ModuleCheck(IFile file, String checkId) {}

        private record MarkerMatch(Marker marker, boolean ambiguous)
        {
            boolean present()
            {
                return marker != null || ambiguous;
            }
        }

        private final IProject project;
        private final Collection<Annotation> annotations;

        FindInProblemsAction(Collection<Annotation> annotations, IProject project)
        {
            super(TEXT, AS_PUSH_BUTTON);
            this.annotations = new ArrayList<>(annotations);
            this.project = project;
            var descriptor = PlatformUI.getWorkbench().getViewRegistry().find(ProblemViewMarkers.PROBLEM_VIEW_ID);
            if (descriptor != null && descriptor.getImageDescriptor() != null)
                setImageDescriptor(descriptor.getImageDescriptor());
            boolean enabled = currentProblem() != null;
            setEnabled(enabled);
            setToolTipText(TooltipText.wrap(Display.getCurrent(), null, (enabled
                ? "Найти эту проблему в панели «Проблемы» и выделить её" //$NON-NLS-1$
                : "Найти в панели «Проблемы».\nНедоступно: на текущей странице подсказки нет проблемы") //$NON-NLS-1$
                + Global.pluginSignForTooltip()));
        }

        /** Проблема текущей страницы подсказки; без определённой страницы — первая. */
        private XtextAnnotation currentProblem()
        {
            Annotation current = BslModuleSpellCheckHook.currentAnnotationHoverAnnotation(annotations);
            if (current == null)
            {
                for (Annotation annotation : annotations)
                {
                    if (annotation instanceof XtextAnnotation)
                    {
                        current = annotation;
                        break;
                    }
                }
            }
            return current instanceof XtextAnnotation xtext ? xtext : null;
        }

        @Override
        public void run()
        {
            XtextAnnotation xtext = currentProblem();
            if (xtext != null)
                search(new ProblemLocation(checkCode(xtext), xtext.getUriToProblem(),
                    xtext.getIssue().getOffset(), xtext.getText()), null);
        }

        private void search(ProblemLocation problem, ModuleCheck check)
        {
            Display display = Display.getCurrent();
            Job job = Job.create(check == null ? "Поиск проблемы в панели" : "Проверка модуля для поиска проблемы",
                monitor ->
            {
                IMarkerManagerV2 manager = Global.getOsgiService(IMarkerManagerV2.class);
                if (manager == null || problem.uri() == null || problem.text() == null)
                {
                    if (!display.isDisposed())
                        display.asyncExec(() -> ToastNotification.show(NOTIFICATION_TITLE,
                            "Не удалось выполнить поиск проблемы", 8_000));
                    return;
                }
                if (check != null)
                {
                    boolean completed = ComfortCheckRecompute.recomputeModuleChecks(project, List.of(check.file()),
                        Set.of(check.checkId()), null);
                    Global.tempLog("find-problem-in-view", "recheck module=" + check.file().getFullPath()
                        + " check=" + check.checkId() + " completed=" + completed);
                    if (monitor.isCanceled() || display.isDisposed())
                        return;
                    if (!completed)
                    {
                        display.asyncExec(() -> ToastNotification.show(NOTIFICATION_TITLE,
                            "Не удалось завершить проверку модуля", 8_000));
                        return;
                    }
                    // Результаты проверок публикуются в индексе отдельной пачкой.
                    manager.commit(List.of(project));
                }
                MarkerMatch visible = findMarker(manager.createReader(project), problem);
                // Читатель панели применяет общие отборы. Пропущенный им маркер может быть в индексе.
                MarkerMatch unfiltered = visible.present() ? visible
                    : findMarker(manager.createReader(List.of(project), true), problem);
                ModuleCheck available = check == null && !unfiltered.present() ? availableCheck(problem) : null;
                Global.tempLog("find-problem-in-view", "code=" + problem.code() + " uri=" + problem.uri()
                    + " offset=" + problem.offset() + " visible=" + visible.present()
                    + " indexed=" + unfiltered.present() + " offerCheck=" + (available != null)
                    + " afterCheck=" + (check != null));
                if (monitor.isCanceled() || display.isDisposed())
                    return;
                display.asyncExec(() ->
                {
                    if (visible.marker() != null)
                        ProblemViewHook.revealMarker(visible.marker());
                    else if (unfiltered.ambiguous())
                        ToastNotification.show(NOTIFICATION_TITLE, "Найдено несколько подходящих проблем", 8_000);
                    else if (unfiltered.present())
                        ToastNotification.show(NOTIFICATION_TITLE, "Проблема скрыта общим отбором маркеров", 8_000);
                    else if (available != null)
                        ToastNotification.show(NOTIFICATION_TITLE, MISSING_MARKER, 10_000,
                            () -> search(problem, available), "Повторить эту проверку в модуле");
                    else
                        ToastNotification.show(NOTIFICATION_TITLE, MISSING_MARKER, 8_000);
                });
            });
            job.schedule();
        }

        private ModuleCheck availableCheck(ProblemLocation problem)
        {
            IFile file = ForeignModuleModel.fileOf(problem.uri().trimFragment());
            ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
            if (file == null || !file.isAccessible() || !project.equals(file.getProject())
                || repository == null || problem.code() == null)
                return null;
            var uid = repository.getUidForShortUid(problem.code(), project);
            if (uid == null || !repository.getLanguageChecks().contains(uid))
                return null;
            var settings = repository.getSettings(uid, project);
            return settings != null && settings.isEnabled() ? new ModuleCheck(file, uid.getCheckId()) : null;
        }

        private MarkerMatch findMarker(IMarkerReader reader, ProblemLocation problem)
        {
            URI module = problem.uri().trimFragment();
            String problemUri = problem.uri().toString();
            Integer offset = problem.offset();
            Marker byLocation = null;
            boolean ambiguousLocation = false;
            MarkerFilter filter = MarkerFilter.createProjectFilter(project);
            if (problem.code() != null)
                filter.addValue(MarkerIndex.CHECK_ID, problem.code());
            try (Stream<Marker> stream = reader.markers(filter))
            {
                for (Marker marker : (Iterable<Marker>)stream::iterator)
                {
                    if (!problem.text().equals(marker.getMessage()))
                        continue;
                    Integer markerOffset = StandardExtraInfo.TEXT_OFFSET.get(marker);
                    boolean sameOffset = offset != null && offset.equals(markerOffset);
                    if (problemUri.equals(StandardExtraInfo.TEXT_URI_TO_PROBLEM.get(marker))
                        && (sameOffset || offset == null || markerOffset == null))
                        return new MarkerMatch(marker, false);
                    if (sameOffset && inModule(marker, module))
                    {
                        ambiguousLocation |= byLocation != null;
                        byLocation = marker;
                    }
                }
            }
            return new MarkerMatch(ambiguousLocation ? null : byLocation, ambiguousLocation);
        }

        private boolean inModule(Marker marker, URI module)
        {
            // У сохранённого BSL-маркера адрес узла может быть #RU#, а URI файла хранится отдельно.
            if (marker instanceof PlainEObjectMarker plain && plain.getURI() != null
                && plain.getURI().isPlatformResource() && module.isPlatformResource())
                return module.toPlatformString(true).equals(plain.getURI().trimFragment().toPlatformString(true));
            return ProblemIndicatorSupport.inModule(marker, module);
        }
    }

    private static final class Debug
    {
        private static final String TAG = "ProblemView"; //$NON-NLS-1$

        private Debug() {}

        static void log(String msg)
        {
            if (Global.isLogEnabled())
                Global.log(TAG, msg);
        }
    }
}
