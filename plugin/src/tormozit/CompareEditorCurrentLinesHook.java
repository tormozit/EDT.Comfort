package tormozit;

import org.eclipse.compare.CompareEditorInput;
import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.CompareViewerPane;
import org.eclipse.compare.CompareViewerSwitchingPane;
import org.eclipse.compare.ITypedElement;
import org.eclipse.compare.contentmergeviewer.TextMergeViewer;
import org.eclipse.compare.internal.CompareUIPlugin;
import org.eclipse.compare.internal.ViewerDescriptor;
import org.eclipse.compare.structuremergeviewer.ICompareInput;
import org.eclipse.core.resources.IFile;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.workbench.modeling.EPartService;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ISynchronizable;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.source.AnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IPerspectiveListener2;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com._1c.g5.v8.dt.core.platform.IDtProject;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Панель «Текущая строка» (см. {@link CompareCurrentLinesPanel}) и остальные доработки
 * сравнения текстов (переключение на вариант «Сравнение встроенного языка», «Структура»,
 * «Сравнить ИР», «Показать в модуле», подсветка вхождений, «Последние места») в редакторах
 * сравнения EGit:
 * <ul>
 *   <li>{@code GitCompareFileRevisionEditorInput} — рабочая копия/индекс с ревизией
 *   (Staging, «Сравнить с HEAD» и т.п.);</li>
 *   <li>{@code GitCompareEditorInput} — две ревизии / рабочее дерево с коммитом
 *   (список файлов коммита, «Сравнить с предыдущей»).</li>
 * </ul>
 * и в редакторе сравнения с локальной историей:
 * <ul>
 *   <li>{@code org.eclipse.team.internal.ui.history.CompareFileRevisionEditorInput} —
 *   «Сравнить текущую с локальной» / «Сравнить друг с другом» в панели «История»
 *   (см. {@code CompareRevisionAction}). Стороны — {@code LocalResourceTypedElement}
 *   (рабочая копия, подпись «Локальный: …») и {@code FileRevisionTypedElement}
 *   (подпись «Локальная история: имя дата»), поэтому вся логика подписей/резолва файла
 *   работает без изменений: «Локальный: …» распознаётся как рабочая копия, а сравнение
 *   двух ревизий локальной истории — как сравнение без рабочей копии.</li>
 * </ul>
 * и в запасном сравнении из тултипа маркера Quick Diff
 * ({@code QuickDiffHook.ReferenceCompareInput} — текущий документ с референсом last saved),
 * а также в предпросмотре изменений «Напарника» ({@code DiffCompareEditorInput}).
 *
 * <p>Это не наш редактор — встраиваем панель в уже существующее дерево виджетов после
 * открытия, а не через переопределение {@code createContents} (как в
 * {@link PasteWithCompareActions}). Классы входов лежат во внутренних пакетах
 * бандлов EGit, Eclipse Team и «Напарника» — детектируем по имени класса, без компилируемой
 * зависимости.
 *
 * <p>Внутри — стандартный {@link TextMergeViewer} (те же {@code fLeft}/{@code fRight}, что
 * и в «Вставить со сравнением»), поэтому синхронизация — тот же {@link TwoSideCurrentLinesSync}.
 */
public final class CompareEditorCurrentLinesHook
{
    private static final String INPUT_FILE_REVISION = "GitCompareFileRevisionEditorInput"; //$NON-NLS-1$
    /** Точное окончание FQCN — не путать с {@code GitCompareFileRevisionEditorInput}. */
    private static final String INPUT_GIT_COMPARE_SUFFIX = ".GitCompareEditorInput"; //$NON-NLS-1$
    /**
     * Сравнение с локальной историей (штатный {@code org.eclipse.team}); точное окончание FQCN —
     * у EGit-класса перед этим именем идёт {@code Git}, поэтому проверки не пересекаются.
     */
    private static final String INPUT_LOCAL_HISTORY_SUFFIX = ".CompareFileRevisionEditorInput"; //$NON-NLS-1$
    private static final String INPUT_NAPARNIK_PREVIEW = "com.e1c.edt.ai.ui.DiffCompareEditorInput"; //$NON-NLS-1$

    private static final String PANEL_ATTACHED_KEY = "tormozit.compareEditorCurrentLinesAttached"; //$NON-NLS-1$

    private static final String SUFFIX_WORKING = " (рабочий)"; //$NON-NLS-1$
    private static final String SUFFIX_MAIN = " (основной)"; //$NON-NLS-1$
    private static final String SUFFIX_PREVIOUS = " (предыдущий)"; //$NON-NLS-1$
    /**
     * Подпись пустой стороны при add/delete в сравнении коммитов
     * (у EGit CLabel пустой — иначе суффикс некуда повесить).
     */
    private static final String EMPTY_SIDE_LABEL = "<Отсутствует>"; //$NON-NLS-1$

    private static final int MAX_FAST_ATTEMPTS = 40;
    private static final int FAST_RETRY_DELAY_MS = 50;
    private static final int MAX_SLOW_ATTEMPTS = 120;
    private static final int SLOW_RETRY_DELAY_MS = 500;

    private static final int ATTACH_WAIT = 0;
    private static final int ATTACH_DONE = 1;

    /**
     * Ожидающие восстановления каретки после {@link #showInModule} — ключ: редактор сравнения,
     * значение: куда её вернуть. Заполняется в {@code showInModule}, снимается и применяется
     * в {@code partActivated} того же редактора (см. там подробное объяснение таймингов).
     * {@link java.util.WeakHashMap} — не удерживает закрытый редактор, если реактивации не было.
     */
    private static final java.util.Map<IEditorPart, PendingCaretRestore> pendingCaretRestores =
        new java.util.WeakHashMap<>();

    private record PendingCaretRestore(StyledText widget, int offset)
    {
    }

    /**
     * {@code tryHandleEditor} вызывается для одного и того же редактора несколько раз (начальный
     * обход открытых редакторов + {@code partOpened} + {@code partActivated}) — без дедупликации
     * это запускает НЕСКОЛЬКО независимых цепочек {@code scheduleAttach} для одного
     * {@code editorInput}. Раньше это было безвредно ({@code PANEL_ATTACHED_KEY} идемпотентен),
     * но после добавления {@code switchToBslViewerIfNeeded} (пересоздаёт viewer) одна цепочка
     * успевает вызвать {@code attach()} на viewer, который вот-вот пересоздаст другая — из-за
     * этого терялся {@link #pendingLineReveal} (подтверждено логом {@code blame-compare-reveal}:
     * {@code attach()} вызывается раньше переключения варианта, а не после).
     */
    private static final java.util.Set<CompareEditorInput> scheduledEditorInputs =
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private CompareEditorCurrentLinesHook()
    {
    }

    public static void install()
    {
        IWorkbench wb = PlatformUI.getWorkbench();
        for (IWorkbenchWindow w : wb.getWorkbenchWindows())
            hookWindow(w);

        wb.addWindowListener(new IWindowListener()
        {
            @Override public void windowOpened(IWorkbenchWindow w)     { hookWindow(w); }
            @Override public void windowActivated(IWorkbenchWindow w)   {}
            @Override public void windowDeactivated(IWorkbenchWindow w) {}
            @Override public void windowClosed(IWorkbenchWindow w)      {}
        });
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        IWorkbenchPage page = window.getActivePage();
        if (page != null)
            for (IEditorReference ref : page.getEditorReferences())
            {
                IEditorPart ed = ref.getEditor(false);
                if (ed != null)
                    tryHandleEditor(ed);
            }

        CloseActivationRestore closeRestore = new CloseActivationRestore();
        window.getPartService().addPartListener(closeRestore);
        window.addPerspectiveListener(closeRestore);

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                if (!(ref instanceof IEditorReference))
                    return;
                IEditorPart ed = ((IEditorReference) ref).getEditor(false);
                if (ed != null)
                    tryHandleEditor(ed);
            }
            @Override
            public void partActivated(IWorkbenchPartReference ref)
            {
                if (!(ref instanceof IEditorReference))
                    return;
                IEditorPart ed = ((IEditorReference) ref).getEditor(false);
                if (ed == null)
                    return;
                restorePendingCaret(ed);
                /*
                 * Повторная попытка: при partOpened редактор/вьюер ещё могут быть не готовы;
                 * у GitCompareEditorInput сначала дерево структуры, TextMergeViewer — после
                 * выбора файла. PANEL_ATTACHED_KEY делает повтор идемпотентным.
                 */
                tryHandleEditor(ed);
            }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference r)       {}
            @Override public void partDeactivated(IWorkbenchPartReference r)  {}
            @Override public void partHidden(IWorkbenchPartReference r)       {}
            @Override public void partVisible(IWorkbenchPartReference r)      {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        });
    }

    private static void tryHandleEditor(IEditorPart editor)
    {
        Object input = editor.getEditorInput();
        if (!(input instanceof CompareEditorInput editorInput))
            return;
        if (!isSupportedCompareInput(editorInput))
            return;
        if (!scheduledEditorInputs.add(editorInput))
            return; // уже запланировано другим вызовом (partOpened/partActivated/начальный обход)
        // Готовый вьюер дополняем сразу, до возврата из partOpened/partActivated.
        if (tryAttach(editorInput, editor) == ATTACH_WAIT)
            scheduleAttach(editorInput, editor, 0, false);
    }

    private static boolean isSupportedCompareInput(CompareEditorInput input)
    {
        String name = input.getClass().getName();
        return name.contains(INPUT_FILE_REVISION) || name.endsWith(INPUT_GIT_COMPARE_SUFFIX)
            || name.endsWith(INPUT_LOCAL_HISTORY_SUFFIX)
            || name.endsWith("$ReferenceCompareInput") || isNaparnikPreview(input); //$NON-NLS-1$
    }

    private static boolean isNaparnikPreview(CompareEditorInput input)
    {
        return INPUT_NAPARNIK_PREVIEW.equals(input.getClass().getName());
    }

    /** Раннее вплетение уже переставило стороны: подписи «основной/предыдущий» выставлены им. */
    @SuppressWarnings("unchecked")
    private static boolean isEarlyNormalized(CompareEditorInput input)
    {
        Object marker = System.getProperties().get("tormozit.compare.sideOrder.isNormalized"); //$NON-NLS-1$
        if (!(marker instanceof java.util.function.Predicate<?>))
            return false;
        try
        {
            java.util.function.Predicate<Object> predicate = (java.util.function.Predicate<Object>) marker;
            return predicate.test(input);
        }
        catch (Throwable ignored)
        {
            return false;
        }
    }

    /**
     * Сравнение коммита с предыдущим (не Local/Index):
     * <ul>
     *   <li>{@code GitCompareEditorInput} с обеими {@code leftVersion}/{@code rightVersion};</li>
     *   <li>{@code GitCompareFileRevisionEditorInput} с двумя {@code FileRevisionTypedElement};</li>
     *   <li>то же input, но одна сторона пустая (файл добавлен/удалён в коммите) —
     *   ровно один {@code getLeftRevision}/{@code getRightRevision} не null;
     *   в заголовке EGit тогда «… и Текущая».</li>
     * </ul>
     */
    private static boolean isTwoCommitRevisionCompare(CompareEditorInput input, String leftLabel,
        String rightLabel)
    {
        if (input == null)
            return false;
        if (isEarlyNormalized(input))
            return false;

        String name = input.getClass().getName();
        if (name.endsWith(INPUT_GIT_COMPARE_SUFFIX))
        {
            Object left = Global.getField(input, "leftVersion"); //$NON-NLS-1$
            Object right = Global.getField(input, "rightVersion"); //$NON-NLS-1$
            return left instanceof String ls && !ls.isBlank()
                && right instanceof String rs && !rs.isBlank();
        }

        if (!name.contains(INPUT_FILE_REVISION))
            return false;

        Object leftRev = Global.invoke(input, "getLeftRevision"); //$NON-NLS-1$
        Object rightRev = Global.invoke(input, "getRightRevision"); //$NON-NLS-1$
        if (leftRev == null && rightRev == null)
            return false;

        /*
         * Index тоже FileRevisionTypedElement — отсекаем по подписи стороны
         * («Index: …», «Локальный: …»). Пустая подпись у отсутствующей стороны
         * (add/delete) — норма, не Local/Index.
         */
        if (isLocalOrIndexLabel(leftLabel) || isLocalOrIndexLabel(rightLabel))
            return false;

        if (leftRev != null && rightRev != null)
            return true;

        /*
         * Add/delete: ровно одна ревизия. Присутствующая сторона должна иметь
         * ревизионную подпись (не Local/Index — уже проверено), отсутствующая — пустая.
         */
        String presentLabel = leftRev != null ? leftLabel : rightLabel;
        String absentLabel = leftRev != null ? rightLabel : leftLabel;
        if (presentLabel == null || presentLabel.isBlank())
            return false;
        return absentLabel == null || absentLabel.isBlank();
    }

    private static boolean isLocalOrIndexLabel(String label)
    {
        if (label == null || label.isBlank())
            return false;
        return label.startsWith("Локальный") //$NON-NLS-1$
            || label.startsWith("Local:") //$NON-NLS-1$
            || label.startsWith("Index:") //$NON-NLS-1$
            || label.startsWith("Индекс:"); //$NON-NLS-1$
    }

    private static void scheduleAttach(CompareEditorInput editorInput, IEditorPart editor, int attempt,
        boolean slow)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        int max = slow ? MAX_SLOW_ATTEMPTS : MAX_FAST_ATTEMPTS;
        int delay = slow ? SLOW_RETRY_DELAY_MS : (attempt == 0 ? 100 : FAST_RETRY_DELAY_MS);
        if (attempt >= max)
        {
            if (!slow)
                scheduleAttach(editorInput, editor, 0, true);
            return;
        }
        display.timerExec(delay, () ->
        {
            if (editor.getSite() == null || editor.getSite().getPage() == null)
                return;
            int result = tryAttach(editorInput, editor);
            if (result == ATTACH_WAIT)
                scheduleAttach(editorInput, editor, attempt + 1, slow);
        });
    }

    /**
     * @return {@link #ATTACH_DONE} — успех/уже прикреплено;
     *         {@link #ATTACH_WAIT} — ещё не готово, нужна повторная попытка.
     */
    private static int tryAttach(CompareEditorInput editorInput, IEditorPart editor)
    {
        Object paneObj = Global.getField(editorInput, "fContentInputPane"); //$NON-NLS-1$
        if (!(paneObj instanceof CompareViewerSwitchingPane pane) || pane.isDisposed())
            return ATTACH_WAIT;

        if (Boolean.TRUE.equals(pane.getData(PANEL_ATTACHED_KEY)))
            return ATTACH_DONE;

        Viewer viewer = pane.getViewer();
        if (viewer == null)
            return ATTACH_WAIT;
        if (!(viewer instanceof TextMergeViewer mergeViewer))
        {
            /*
             * GitCompareEditorInput часто сначала показывает DiffTreeViewer (структура),
             * TextMergeViewer появляется после выбора файла — не сдаёмся.
             */
            return ATTACH_WAIT;
        }

        Control viewerControl = viewer.getControl();
        if (viewerControl == null || viewerControl.isDisposed())
            return ATTACH_WAIT;
        if (viewerControl.getParent() != pane)
            return ATTACH_WAIT;

        /*
         * Для BSL — сразу переключаем вариант "Сравнение встроенного языка" (пункт выпадающего
         * меню, см. switchToBslViewerIfNeeded), иначе по умолчанию открывается plain-текстовое
         * сравнение. Переключение уничтожает и пересоздаёт этот же viewer/control (тот же
         * механизм, что штатная смена варианта пользователем — см. комментарий в attach() про
         * wrapper.addDisposeListener). Повторно читаем pane сразу после переключения,
         * чтобы дополнить новый вьюер до первой отрисовки; если он ещё не готов, ждём.
         */
        if (switchToBslViewerIfNeeded(editorInput, pane, mergeViewer))
            return tryAttach(editorInput, editor);

        attach(pane, viewerControl, editorInput, mergeViewer, editor);
        return ATTACH_DONE;
    }

    private static final String BSL_VIEWER_APPLIED_KEY = "tormozit.compareEditorBslViewerApplied"; //$NON-NLS-1$
    /** id из {@code plugin.xml} бандла {@code com._1c.g5.v8.dt.bsl.ui} — см. {@code PasteWithCompareActions}. */
    private static final String BSL_XTEXT_VIEWER_ID =
        "com._1c.g5.v8.dt.bsl.Bsl.compare.contentMergeViewers"; //$NON-NLS-1$

    /**
     * Один раз на попап (маркер {@link #BSL_VIEWER_APPLIED_KEY}) — по просьбе пользователя,
     * сравнение BSL-файла, открытое из редактора модуля (в т.ч. из blame-попапа —
     * https://github.com/1C-Company/1c-edt-issues/issues/1952), должно сразу открываться в
     * варианте "Сравнение встроенного языка", а не в текстовом по умолчанию.
     *
     * <p>Точная копия того, что делает штатный пункт выпадающего меню варианта сравнения (см.
     * декомпилированный {@code CompareContentViewerSwitchingPane$6.widgetSelected} —
     * {@code .tmp/bundles/compare-core/CompareContentViewerSwitchingPane$6.javap-c.txt}):
     * {@code pane.fSelectedViewerDescriptor = vd; pane.setInput(oldViewer.getInput());} —
     * {@code fSelectedViewerDescriptor} приватное, отсюда рефлексия.
     *
     * @return true, если переключение запущено (вызывающий код должен повторно прочитать
     *         вьюер из pane, а не продолжать attach() на уже устаревшем viewer)
     */
    private static boolean switchToBslViewerIfNeeded(CompareEditorInput editorInput,
        CompareViewerSwitchingPane pane, TextMergeViewer viewer)
    {
        if (Boolean.TRUE.equals(pane.getData(BSL_VIEWER_APPLIED_KEY)))
            return false;
        pane.setData(BSL_VIEWER_APPLIED_KEY, Boolean.TRUE);

        ITypedElement left = resolveTypedElement(editorInput, true);
        ITypedElement right = resolveTypedElement(editorInput, false);
        if (!StructureToggleController.isBslCompare(left, right))
            return false;

        try
        {
            CompareUIPlugin plugin = CompareUIPlugin.getDefault();
            if (plugin == null)
                return false;
            Object input = viewer.getInput();
            ViewerDescriptor[] descriptors =
                plugin.findContentViewerDescriptor(viewer, input, editorInput.getCompareConfiguration());
            if (descriptors == null || descriptors.length == 0)
                return false;
            ViewerDescriptor preferred = findViewerDescriptorById(descriptors, BSL_XTEXT_VIEWER_ID);
            if (preferred == null)
                return false;
            Global.setField(pane, "fSelectedViewerDescriptor", preferred); //$NON-NLS-1$
            pane.setInput(input);
            return true;
        }
        catch (Exception e)
        {
            Global.log("CompareEditorCurrentLinesHook.switchToBslViewerIfNeeded: " + e); //$NON-NLS-1$
            return false;
        }
    }

    private static ViewerDescriptor findViewerDescriptorById(ViewerDescriptor[] descriptors, String viewerId)
    {
        for (ViewerDescriptor descriptor : descriptors)
        {
            Object config = Global.getField(descriptor, "fConfiguration"); //$NON-NLS-1$
            if (config == null)
                continue;
            Object id = Global.invoke(config, "getAttribute", "id"); //$NON-NLS-1$ //$NON-NLS-2$
            if (viewerId.equals(id))
                return descriptor;
        }
        return null;
    }

    /**
     * Строка, на которую нужно перейти в следующем двухпанельном сравнении, открытом
     * {@link BlameHyperlinkOpenFixHook} (ссылка «Открыть двухпанельное сравнение» из
     * blame-попапа — https://github.com/1C-Company/1c-edt-issues/issues/1952). {@code lineNo} —
     * 0-based номер строки в СТАРОЙ (если {@code oldSide}) либо НОВОЙ версии файла (тот же
     * номер, что и у соответствующей штатной ссылки {@code OpenLink}, см.
     * {@code BlameHyperlinkOpenFixHook.resolvePendingReveal}) — вторая сторона находится через
     * {@link CompareLineRangeMatcher#findMatchedLine}.
     */
    record PendingLineReveal(int lineNo, boolean oldSide, long createdAtMs, String lineText, int column, int length)
    {
    }

    private static final long PENDING_LINE_REVEAL_TTL_MS = 5000;
    private static volatile PendingLineReveal pendingLineReveal;

    static void setPendingLineReveal(int lineNo, boolean oldSide)
    {
        pendingLineReveal = new PendingLineReveal(lineNo, oldSide, System.currentTimeMillis(), null, 0, 0);
    }

    /**
     * Переход к фрагменту строки в следующем открытом сравнении, когда неизвестно, слева или
     * справа окажется нужная версия файла: сторона определяется по тексту строки
     * {@code lineNo} (с нуля). Фрагмент {@code column}/{@code length} в ней выделяется.
     */
    static void setPendingTextReveal(int lineNo, String lineText, int column, int length)
    {
        pendingLineReveal = new PendingLineReveal(lineNo, true, System.currentTimeMillis(),
            stripLineEnd(lineText), column, length);
    }

    private static String stripLineEnd(String line)
    {
        return line != null && line.endsWith("\r") ? line.substring(0, line.length() - 1) : line; //$NON-NLS-1$
    }

    /** Сторона, в которой строка {@code lineNo} совпадает с ожидаемым текстом; {@code null} — пока ни одна. */
    private static StyledText sideWithLine(PendingLineReveal reveal, StyledText first, StyledText second)
    {
        for (StyledText side : new StyledText[] { first, second })
        {
            if (side.getLineCount() > reveal.lineNo()
                && reveal.lineText().equals(stripLineEnd(side.getLine(reveal.lineNo()))))
                return side;
        }
        return null;
    }

    /** Разовое потребление — следующий {@code attach()}, что бы он ни открыл, и не позже. */
    private static PendingLineReveal takePendingLineReveal()
    {
        PendingLineReveal reveal = pendingLineReveal;
        pendingLineReveal = null;
        if (reveal == null || System.currentTimeMillis() - reveal.createdAtMs() > PENDING_LINE_REVEAL_TTL_MS)
            return null;
        return reveal;
    }

    private static final int PENDING_LINE_REVEAL_MAX_ATTEMPTS = 40;
    private static final int PENDING_LINE_REVEAL_RETRY_DELAY_MS = 50;

    private static void applyPendingLineRevealIfAny(StyledText leftText, StyledText rightText, boolean mirrored)
    {
        if (pendingLineReveal == null || leftText == null || leftText.isDisposed()
            || rightText == null || rightText.isDisposed())
            return;
        scheduleApplyPendingLineReveal(leftText, rightText, mirrored, 0);
    }

    /**
     * Содержимое сторон подгружается асинхронно (та же гонка, что и в
     * {@code StructureToggleController.createToggleAction} — "реальный текст документа может ещё
     * не быть загружен") — ждём, пока в известной стороне реально появится строка с нужным
     * номером, иначе {@link #activateLine} молча обрежет её до последней имеющейся (строка 0 при
     * ещё пустом тексте).
     * <p>
     * {@code leftText}/{@code rightText} — физические виджеты (fLeft/fRight), а {@link PendingLineReveal}
     * хранит МОДЕЛЬНУЮ сторону. При {@code mirrored} (см. {@code MirroredMergeViewerContentProvider} в
     * {@link #applyHeaderLabels}) fLeft показывает модельно-правое содержимое и наоборот — без поправки
     * переход попадал не в рабочую копию, а в противоположную сторону.
     */
    private static void scheduleApplyPendingLineReveal(StyledText leftText, StyledText rightText, boolean mirrored,
        int attempt)
    {
        if (leftText.isDisposed() || rightText.isDisposed())
            return;
        PendingLineReveal reveal = pendingLineReveal;
        if (reveal == null)
            return;
        StyledText modelLeftText = mirrored ? rightText : leftText;
        StyledText modelRightText = mirrored ? leftText : rightText;
        StyledText knownText = reveal.oldSide() ? modelLeftText : modelRightText;
        StyledText byText = reveal.lineText() != null ? sideWithLine(reveal, modelLeftText, modelRightText) : null;
        if (byText != null)
            knownText = byText;
        if ((reveal.lineText() != null ? byText == null : knownText.getLineCount() <= reveal.lineNo())
            && attempt < PENDING_LINE_REVEAL_MAX_ATTEMPTS)
        {
            Display display = knownText.getDisplay();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(PENDING_LINE_REVEAL_RETRY_DELAY_MS,
                () -> scheduleApplyPendingLineReveal(leftText, rightText, mirrored, attempt + 1));
            return;
        }
        takePendingLineReveal();
        StyledText otherText = knownText == modelLeftText ? modelRightText : modelLeftText;
        int knownLine = Math.max(0, Math.min(reveal.lineNo(), Math.max(0, knownText.getLineCount() - 1)));
        activateLine(knownText, knownLine);
        if (byText != null && reveal.length() > 0
            && reveal.column() + reveal.length() <= knownText.getLine(knownLine).length())
        {
            knownText.setSelectionRange(knownText.getOffsetAtLine(knownLine) + reveal.column(), reveal.length());
            keepSelectionThroughFocus(knownText, knownText.getOffsetAtLine(knownLine) + reveal.column(), reveal.length());
        }
        int matchedLine = CompareLineRangeMatcher.findMatchedLine(knownText, knownLine, otherText);
        if (matchedLine >= 0)
            activateLine(otherText, matchedLine);
    }

    /**
     * Выделение фрагмента ставится, пока сторона сравнения ещё без фокуса; при получении фокуса
     * редактор сравнения сворачивает его до каретки, не двигая её (подтверждено логом: до фокуса
     * {@code {start, length}}, после — {@code {start + length, 0}}, событий каретки нет).
     * Возвращаем выделение один раз — после обработчиков получения фокуса и только если каретка
     * осталась в конце фрагмента, то есть пользователь её не трогал.
     */
    private static void keepSelectionThroughFocus(StyledText text, int start, int length)
    {
        Listener[] holder = new Listener[1];
        Runnable restore = () ->
        {
            if (text.isDisposed())
                return;
            Point selection = text.getSelectionRange();
            if (selection.y == 0 && text.getCaretOffset() == start + length && start + length <= text.getCharCount())
                text.setSelectionRange(start, length);
        };
        holder[0] = event ->
        {
            text.removeListener(SWT.FocusIn, holder[0]);
            text.getDisplay().asyncExec(restore);
            // сворачивание может прийти и позже первого прохода очереди событий
            text.getDisplay().timerExec(300, restore);
        };
        if (text.isFocusControl())
            holder[0].handleEvent(null);
        else
        {
            text.addListener(SWT.FocusIn, holder[0]);
            text.getDisplay().timerExec(10_000, () ->
            {
                if (!text.isDisposed())
                    text.removeListener(SWT.FocusIn, holder[0]);
            });
        }
    }

    private static void activateLine(StyledText text, int line)
    {
        if (text == null || text.isDisposed() || line < 0 || line >= text.getLineCount())
            return;
        int offset = text.getOffsetAtLine(line);
        text.setSelectionRange(offset, 0);
        int visibleLines = Math.max(1, text.getClientArea().height / Math.max(1, text.getLineHeight()));
        text.setTopIndex(Math.max(0, line - visibleLines / 3));
    }

    private static void attach(CompareViewerSwitchingPane pane, Control viewerControl,
        CompareEditorInput editorInput, TextMergeViewer viewer, IEditorPart editor)
    {
        if (pane.isDisposed())
            return;
        if (Boolean.TRUE.equals(pane.getData(PANEL_ATTACHED_KEY)))
            return;
        pane.setData(PANEL_ATTACHED_KEY, Boolean.TRUE);

        /*
         * Шапка режима сравнения: у Xtext-просмотрщика BSL заголовок нелокализован
         * («Bsl Compare»). Здесь мы приходим уже после setInput панели, поэтому правка через
         * CompareViewerTitle.localizePaneTitle (не только данные control'а). Вызов попадает
         * и на смену варианта пользователем — attach() переигрывается по dispose wrapper'а.
         */
        CompareViewerTitle.localizePaneTitle(pane, viewerControl);

        /*
         * fContentInputPane (ViewForm) держит control вьюера напрямую в своей content-области
         * (setContent(fViewer.getControl())). Оборачиваем: переносим control вьюера в свой
         * composite вместе с панелью «Текущая строка» и подставляем этот composite как
         * новое содержимое ViewForm — без вмешательства в Splitter снаружи.
         */
        Composite wrapper = new Composite(pane, SWT.NONE);
        GridLayout wrapperLayout = new GridLayout(1, false);
        wrapperLayout.marginWidth = 0;
        wrapperLayout.marginHeight = 0;
        wrapper.setLayout(wrapperLayout);

        viewerControl.setParent(wrapper);
        viewerControl.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        CompareConfiguration config = editorInput.getCompareConfiguration();
        /*
         * Семантические подписи (левый/правый input). CLabel при attach часто ещё
         * до применения запомненного MIRRORED — не считать их визуальными.
         */
        String rawLeftLabel = resolveSemanticSideLabel(viewer, config, true);
        String rawRightLabel = resolveSemanticSideLabel(viewer, config, false);
        boolean twoCommitRev = isTwoCommitRevisionCompare(editorInput, rawLeftLabel, rawRightLabel);
        String leftLabel = markSideLabel(rawLeftLabel, twoCommitRev, true);
        String rightLabel = markSideLabel(rawRightLabel, twoCommitRev, false);
        /*
         * Сразу и после layout/async: штатный updateHeader (и EDT при смене варианта
         * сравнения) перечитывает подписи из CompareConfiguration / LabelProvider и
         * затирает наш CLabel.setText — поэтому пишем и в config, и в CLabel, и
         * повторяем после отложенных обновлений шапки. CLabel — в визуальном порядке
         * (см. isMirrored в applyHeaderLabels).
         */
        applyHeaderLabels(config, viewer, leftLabel, rightLabel);

        CompareCurrentLinesPanel panel = CompareCurrentLinesPanel.create(wrapper,
            labelOrDefault(leftLabel, "Слева:"), labelOrDefault(rightLabel, "Справа:")); //$NON-NLS-1$ //$NON-NLS-2$
        panel.getControl().setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false));

        pane.setContent(wrapper);
        pane.layout(true, true);
        applyHeaderLabels(config, viewer, leftLabel, rightLabel);
        scheduleHeaderLabelRefresh(config, viewer, leftLabel, rightLabel);

        StyledText leftText = MergeViewerReflection.extractStyledText(viewer, "fLeft"); //$NON-NLS-1$
        StyledText rightText = MergeViewerReflection.extractStyledText(viewer, "fRight"); //$NON-NLS-1$
        if (!restoreSavedPosition(pane, viewer) && !isNaparnikPreview(editorInput))
            applyPendingLineRevealIfAny(leftText, rightText, config != null && config.isMirrored());
        SourceViewer leftViewer = MergeViewerReflection.extractSourceViewer(viewer, "fLeft"); //$NON-NLS-1$
        SourceViewer rightViewer = MergeViewerReflection.extractSourceViewer(viewer, "fRight"); //$NON-NLS-1$
        trackPosition(pane, leftViewer, leftText, rightText);
        trackSwapPosition(pane, viewer, config, leftViewer, rightViewer);
        registerModuleLineRefSides(editorInput, leftText, rightText);

        String irSyntaxVariant = IrCompareValuesHandler.syntaxVariantFor(resolveCompareType(editorInput));
        final String semLeft = leftLabel;
        final String semRight = rightLabel;
        panel.setCompareInIrSupplier(() ->
        {
            boolean mirrored = config != null && config.isMirrored();
            String liveLeft = TwoSideCurrentLinesSync.visualSideLabel(semLeft, semRight, mirrored, true);
            String liveRight = TwoSideCurrentLinesSync.visualSideLabel(semLeft, semRight, mirrored, false);
            String title = labelOrDefault(liveLeft, "Слева") + " / " //$NON-NLS-1$ //$NON-NLS-2$
                + labelOrDefault(liveRight, "Справа"); //$NON-NLS-1$
            return supplyFullTextsForIr(leftText, rightText, title, liveLeft, liveRight, irSyntaxVariant,
                resolveTypedElementFile(editorInput, true),
                resolveTypedElementFile(editorInput, false));
        });

        /*
         * «Показать в модуле» ведёт только в рабочую копию (реальный файл в workspace) —
         * определяем сторону по исходной подписи EGit («Локальный: ...») ДО добавления суффикса,
         * и резолвим её IFile через workspace-резолв стороны сравнения.
         */
        boolean leftIsWorkingCopy = isLocalWorkingCopyLabel(rawLeftLabel);
        boolean rightIsWorkingCopy = isLocalWorkingCopyLabel(rawRightLabel);
        StyledText workingCopyText = leftIsWorkingCopy ? leftText : rightIsWorkingCopy ? rightText : null;
        IFile workingCopyFile = leftIsWorkingCopy ? resolveTypedElementFile(editorInput, true)
            : rightIsWorkingCopy ? resolveTypedElementFile(editorInput, false)
            : null;

        StructureToggleController structureController =
            new StructureToggleController(wrapper, viewerControl, leftText, rightText, leftLabel, rightLabel,
                "git"); //$NON-NLS-1$
        structureController.setSourceViewers(MergeViewerReflection.extractSourceViewer(viewer, "fLeft"), //$NON-NLS-1$
            MergeViewerReflection.extractSourceViewer(viewer, "fRight")); //$NON-NLS-1$
        addCompareInIrToolbarAction(pane, panel, editorInput, workingCopyFile, workingCopyText, editor,
            viewer, config, rawLeftLabel, leftLabel, rightLabel, structureController);

        TwoSideCurrentLinesSync.hook(panel, leftText, rightText, viewer, config, leftLabel, rightLabel);
        CompareWhitespaceSupport.installTwoWay(viewer);

        /*
         * Переключатель варианта сравнения («Сравнение текста»/«с учётом семантики»/
         * «встроенного языка», выпадающее меню в левом верхнем углу) пересоздаёт вьюер —
         * механизм переключения считает содержимым pane именно то, что мы туда положили
         * через setContent(wrapper), и при смене варианта уничтожает ЭТОТ control целиком
         * (наш wrapper, включая панель «Текущая строка» и добавленные кнопки тулбара), подставляя
         * новый вьюер напрямую. Переприсоединяемся с нуля при уничтожении wrapper.
         */
        wrapper.addDisposeListener(e ->
        {
            if (!pane.isDisposed())
                pane.setData(PANEL_ATTACHED_KEY, null);
            scheduleAttach(editorInput, editor, 0, false);
        });
    }

    private static final String SAVED_POSITION_KEY = "tormozit.compareEditorSavedPosition"; //$NON-NLS-1$
    private static final String SWAP_POSITION_KEY = "tormozit.compareEditorSwapPosition"; //$NON-NLS-1$
    private static final String SWAP_POSITION_LISTENER_KEY = "tormozit.compareEditorSwapPositionListener"; //$NON-NLS-1$

    /** Позиция в поле текста одной стороны на момент смены варианта сравнения или сторон. */
    private record SidePosition(int line, int column, int topIndex, boolean focused)
    {
        static SidePosition capture(StyledText text)
        {
            if (text == null || text.isDisposed() || text.getCharCount() == 0)
                return null;
            try
            {
                int caret = text.getCaretOffset();
                int line = text.getLineAtOffset(caret);
                return new SidePosition(line, caret - text.getOffsetAtLine(line), text.getTopIndex(),
                    text.isFocusControl());
            }
            catch (Exception e)
            {
                return null;
            }
        }
    }

    private record SavedPosition(SidePosition left, SidePosition right)
    {
    }

    private record SwapPositionListener(CompareConfiguration configuration, IPropertyChangeListener listener)
    {
    }

    /**
     * Запоминает позицию обеих сторон перед тем, как вьюер лишится текста. При смене варианта
     * сравнения {@code CompareViewerSwitchingPane.setViewer} сначала зовёт
     * {@code fViewer.setInput(null)} и только потом уничтожает содержимое панели — к Dispose
     * поля текста уже пусты, поэтому позиция снимается в уведомлении о предстоящей смене
     * документа. Слушатель только на левой стороне: её документ меняется первым
     * ({@code TextMergeViewer.updateContent}), а к смене документа правой та уже
     * сброшена в начало — снимать её позже нельзя.
     */
    private static void trackPosition(CompareViewerSwitchingPane pane, SourceViewer leftViewer,
        StyledText leftText, StyledText rightText)
    {
        if (leftViewer == null)
            return;
        leftViewer.addTextInputListener(new ITextInputListener()
        {
            @Override
            public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput)
            {
                if (pane.getData(SWAP_POSITION_KEY) != null)
                {
                    // #region agent log — промежуточные документы обмена не должны заменить исходную позицию
                    Global.tempLog("compare-position", "capture skipped: swap restore pending"); //$NON-NLS-1$ //$NON-NLS-2$
                    // #endregion
                    return;
                }
                SidePosition left = SidePosition.capture(leftText);
                SidePosition right = SidePosition.capture(rightText);
                // #region agent log — позиция сторон перед сменой документа вьюера
                Global.tempLog("compare-position", "capture left=" + left + " right=" + right //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " newInput=" + (newInput != null)); //$NON-NLS-1$
                // #endregion
                if ((left != null || right != null) && !pane.isDisposed())
                    pane.setData(SAVED_POSITION_KEY, new SavedPosition(left, right));
            }

            @Override
            public void inputDocumentChanged(IDocument oldInput, IDocument newInput)
            {
            }
        });
    }

    /**
     * Сохраняет позиции при команде «Поменять местами». Слушатель {@code MIRRORED} вызывается
     * до смены content provider, то есть до подмены документов. После обмена старая правая
     * позиция относится уже к левому полю, а старая левая — к правому.
     */
    private static void trackSwapPosition(CompareViewerSwitchingPane pane, TextMergeViewer viewer,
        CompareConfiguration config, SourceViewer leftViewer, SourceViewer rightViewer)
    {
        if (config == null || leftViewer == null || rightViewer == null)
            return;
        if (pane.getData(SWAP_POSITION_LISTENER_KEY) instanceof SwapPositionListener previous)
            previous.configuration().removePropertyChangeListener(previous.listener());
        pane.setData(SWAP_POSITION_KEY, null);

        StyledText leftText = leftViewer.getTextWidget();
        StyledText rightText = rightViewer.getTextWidget();
        if (leftText == null || rightText == null || leftText.isDisposed() || rightText.isDisposed())
            return;
        IPropertyChangeListener listener = event ->
        {
            if (!CompareConfiguration.MIRRORED.equals(event.getProperty()) || pane.isDisposed()
                || leftText.isDisposed() || rightText.isDisposed())
                return;
            SidePosition oldLeft = SidePosition.capture(leftText);
            SidePosition oldRight = SidePosition.capture(rightText);
            if (oldLeft == null && oldRight == null)
                return;
            SavedPosition swapped = new SavedPosition(oldRight, oldLeft);
            pane.setData(SAVED_POSITION_KEY, null);
            pane.setData(SWAP_POSITION_KEY, swapped);
            // #region agent log — исходные стороны и ожидаемое отображение позиций после MIRRORED
            Global.tempLog("compare-position", "swap capture mirrored=" + event.getNewValue() //$NON-NLS-1$ //$NON-NLS-2$
                + " oldLeft=" + oldLeft + " oldRight=" + oldRight + " expected=" + swapped //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " leftLines=" + leftText.getLineCount() + " rightLines=" + rightText.getLineCount()); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            /*
             * После MIRRORED ContentMergeViewer синхронно меняет provider и выбирает первое
             * различие. Таймер пропускает также async-синхронизацию «Текущей строки», а проверка
             * стека в restoreSwappedPosition не даёт применить позицию внутри вложенного цикла
             * расчёта различий.
             */
            leftText.getDisplay().timerExec(PENDING_LINE_REVEAL_RETRY_DELAY_MS,
                () -> restoreSwappedPosition(pane, viewer, leftViewer, rightViewer, swapped, 0));
        };
        config.addPropertyChangeListener(listener);
        pane.setData(SWAP_POSITION_LISTENER_KEY, new SwapPositionListener(config, listener));
        Control viewerControl = viewer.getControl();
        if (viewerControl != null)
            viewerControl.addDisposeListener(e -> config.removePropertyChangeListener(listener));
    }

    private static void restoreSwappedPosition(CompareViewerSwitchingPane pane, TextMergeViewer viewer,
        SourceViewer leftViewer, SourceViewer rightViewer, SavedPosition saved, int attempt)
    {
        if (pane.isDisposed() || pane.getViewer() != viewer || pane.getData(SWAP_POSITION_KEY) != saved)
        {
            // #region agent log
            Global.tempLog("compare-position", "swap restore skipped: viewer or request changed"); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            return;
        }
        StyledText leftText = leftViewer.getTextWidget();
        StyledText rightText = rightViewer.getTextWidget();
        if (leftText == null || leftText.isDisposed() || rightText == null || rightText.isDisposed())
            return;
        boolean inputBeingSet = isPaneInputBeingSet();
        boolean contentRefreshing = isCompareContentBeingRefreshed();
        boolean textMissing = !hasLine(leftText, saved.left()) || !hasLine(rightText, saved.right());
        if (inputBeingSet || contentRefreshing || (textMissing && attempt < PENDING_LINE_REVEAL_MAX_ATTEMPTS))
        {
            int nextAttempt = inputBeingSet || contentRefreshing ? attempt : attempt + 1;
            // #region agent log — безусловная диагностика ожидания окончания обмена документов
            Global.tempLog("compare-position", "swap wait attempt=" + attempt //$NON-NLS-1$ //$NON-NLS-2$
                + " inputBeingSet=" + inputBeingSet + " contentRefreshing=" + contentRefreshing //$NON-NLS-1$ //$NON-NLS-2$
                + " textMissing=" + textMissing + " leftLines=" + leftText.getLineCount() //$NON-NLS-1$ //$NON-NLS-2$
                + " rightLines=" + rightText.getLineCount()); //$NON-NLS-1$
            // #endregion
            leftText.getDisplay().timerExec(PENDING_LINE_REVEAL_RETRY_DELAY_MS,
                () -> restoreSwappedPosition(pane, viewer, leftViewer, rightViewer, saved, nextAttempt));
            return;
        }
        /*
         * setDocument(document) при обмене оставляет BSL SourceViewer без annotation model.
         * Возвращаем её до восстановления каретки: BslOccurrenceMarker реагирует на неё
         * отложенным заданием и разыменовывает модель без проверки на null.
         */
        ensureSwapAnnotationModel(leftViewer, "left"); //$NON-NLS-1$
        ensureSwapAnnotationModel(rightViewer, "right"); //$NON-NLS-1$
        pane.setData(SWAP_POSITION_KEY, null);
        // #region agent log
        Global.tempLog("compare-position", "swap restore attempt=" + attempt + " expected=" + saved //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " leftLines=" + leftText.getLineCount() + " rightLines=" + rightText.getLineCount()); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        applySavedPosition(saved, leftViewer, rightViewer, attempt);
    }

    /**
     * Восстанавливает только визуальную модель аннотаций по той же схеме, что
     * {@code SourceViewer.setDocument(document, annotationModel)}, но без повторного
     * {@code TextViewer.setDocument}: последний сбрасывает Xtext dirty-state и ломает
     * последующие обмен и закрытие вложенного редактора сравнения.
     */
    private static void ensureSwapAnnotationModel(SourceViewer viewer, String side)
    {
        if (viewer == null)
            return;
        StyledText text = viewer.getTextWidget();
        IDocument document = viewer.getDocument();
        // #region agent log — безусловная диагностика модели до восстановления каретки
        Global.tempLog("compare-position", "swap annotation before side=" + side //$NON-NLS-1$ //$NON-NLS-2$
            + " " + annotationModelState(viewer)); //$NON-NLS-1$
        // #endregion
        if (text == null || text.isDisposed())
            return;
        text.getDisplay().timerExec(600, () ->
        {
            if (!text.isDisposed())
                Global.tempLog("compare-position", "swap annotation +600ms side=" + side //$NON-NLS-1$ //$NON-NLS-2$
                    + " " + annotationModelState(viewer)); //$NON-NLS-1$
        });
        if (document == null || viewer.getAnnotationModel() != null)
            return;
        try
        {
            if (!Global.invokeVoid(viewer, "disposeVisualAnnotationModel")) //$NON-NLS-1$
            {
                Global.tempLog("compare-position", "swap annotation dispose unavailable side=" + side); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            IAnnotationModel annotationModel = new AnnotationModel();
            if (!(Global.invoke(viewer, "createVisualAnnotationModel", annotationModel) //$NON-NLS-1$
                instanceof IAnnotationModel visualModel))
            {
                Global.tempLog("compare-position", "swap annotation factory unavailable side=" + side); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (annotationModel instanceof ISynchronizable modelSync
                && visualModel instanceof ISynchronizable visualSync)
                visualSync.setLockObject(modelSync.getLockObject());
            if (!Global.setFieldForce(viewer, "fVisualAnnotationModel", visualModel)) //$NON-NLS-1$
            {
                Global.tempLog("compare-position", "swap annotation field unavailable side=" + side); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            visualModel.connect(document);
            Object verticalRuler = Global.getField(viewer, "fVerticalRuler"); //$NON-NLS-1$
            if (verticalRuler != null)
                Global.invoke(verticalRuler, "setModel", visualModel); //$NON-NLS-1$
            Object overviewRuler = Global.getField(viewer, "fOverviewRuler"); //$NON-NLS-1$
            if (overviewRuler != null)
                Global.invoke(overviewRuler, "setModel", visualModel); //$NON-NLS-1$
        }
        catch (RuntimeException e)
        {
            Global.tempLogException("compare-position", "swap annotation attach failed side=" + side, e); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        Global.tempLog("compare-position", "swap annotation attached side=" + side //$NON-NLS-1$ //$NON-NLS-2$
            + " " + annotationModelState(viewer)); //$NON-NLS-1$
    }

    private static String annotationModelState(SourceViewer viewer)
    {
        var model = viewer.getAnnotationModel();
        var visualModel = Global.getField(viewer, "fVisualAnnotationModel"); //$NON-NLS-1$
        var document = viewer.getDocument();
        return "model=" + (model == null ? "null" : model.getClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
            + "/visual=" + (visualModel == null ? "null" : visualModel.getClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
            + "/doc=" + (document == null ? "null" : Integer.toHexString(System.identityHashCode(document))); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Возвращает позицию, запомненную перед сменой варианта сравнения: текст сторон тот же,
     * но вьюер пересоздан и каретка в его полях стоит в начале.
     *
     * @return {@code true}, если позиция была запомнена
     */
    private static boolean restoreSavedPosition(CompareViewerSwitchingPane pane, TextMergeViewer viewer)
    {
        if (!(pane.getData(SAVED_POSITION_KEY) instanceof SavedPosition saved))
            return false;
        pane.setData(SAVED_POSITION_KEY, null);
        // #region agent log
        Global.tempLog("compare-position", "restore " + saved); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        applySavedPosition(saved, MergeViewerReflection.extractSourceViewer(viewer, "fLeft"), //$NON-NLS-1$
            MergeViewerReflection.extractSourceViewer(viewer, "fRight"), 0); //$NON-NLS-1$
        return true;
    }

    /**
     * Переприсоединение идёт по таймеру, а он срабатывает и внутри ещё не завершённого
     * {@code CompareViewerSwitchingPane.setInput}: расчёт различий большого модуля крутит
     * вложенный цикл событий, и после него {@code TextMergeViewer.updateContent} ставит каретку
     * на первое различие ({@code selectFirstDiff}) — поверх уже восстановленной позиции.
     * Поэтому ждём, пока {@code setInput} уйдёт из стека UI-потока.
     */
    private static void applySavedPosition(SavedPosition saved, SourceViewer leftViewer, SourceViewer rightViewer,
        int attempt)
    {
        StyledText leftText = leftViewer != null ? leftViewer.getTextWidget() : null;
        StyledText rightText = rightViewer != null ? rightViewer.getTextWidget() : null;
        if (leftText == null || leftText.isDisposed() || rightText == null || rightText.isDisposed())
            return;
        boolean inputBeingSet = isPaneInputBeingSet();
        boolean textMissing = !hasLine(leftText, saved.left()) || !hasLine(rightText, saved.right());
        if (inputBeingSet || (textMissing && attempt < PENDING_LINE_REVEAL_MAX_ATTEMPTS))
        {
            int nextAttempt = inputBeingSet ? attempt : attempt + 1;
            leftText.getDisplay().timerExec(PENDING_LINE_REVEAL_RETRY_DELAY_MS,
                () -> applySavedPosition(saved, leftViewer, rightViewer, nextAttempt));
            return;
        }
        boolean rightIsPrimary = saved.left() == null || (saved.right() != null && saved.right().focused());
        SourceViewer primary = rightIsPrimary ? rightViewer : leftViewer;
        SourceViewer secondary = rightIsPrimary ? leftViewer : rightViewer;
        SidePosition primaryPosition = rightIsPrimary ? saved.right() : saved.left();
        SidePosition secondaryPosition = rightIsPrimary ? saved.left() : saved.right();
        if (secondaryPosition != null)
        {
            setCaret(secondary.getTextWidget(), secondaryPosition);
            secondary.getTextWidget().setTopIndex(secondaryPosition.topIndex());
        }
        setCaret(primary.getTextWidget(), primaryPosition);
        // Через вьюер: он уведомляет слушателей прокрутки, и TextMergeViewer подтягивает
        // общую полосу прокрутки и соседнюю сторону.
        primary.setTopIndex(primaryPosition.topIndex());
        if (primaryPosition.focused())
            primary.getTextWidget().setFocus();
        // #region agent log
        Global.tempLog("compare-position", "applied attempt=" + attempt //$NON-NLS-1$ //$NON-NLS-2$
            + " left caret=" + leftText.getCaretOffset() + " top=" + leftText.getTopIndex() //$NON-NLS-1$ //$NON-NLS-2$
            + " right caret=" + rightText.getCaretOffset() + " top=" + rightText.getTopIndex()); //$NON-NLS-1$ //$NON-NLS-2$
        logPositionAfterRestore(leftText, "left"); //$NON-NLS-1$
        logPositionAfterRestore(rightText, "right"); //$NON-NLS-1$
        // #endregion
    }

    private static boolean hasLine(StyledText text, SidePosition position)
    {
        return position == null || text.getLineCount() > position.line();
    }

    private static void setCaret(StyledText text, SidePosition position)
    {
        int line = Math.min(position.line(), text.getLineCount() - 1);
        int column = Math.min(position.column(), text.getLine(line).length());
        text.setSelectionRange(text.getOffsetAtLine(line) + column, 0);
    }

    /** Выполняется ли сейчас (ниже по стеку UI-потока) {@code CompareViewerSwitchingPane.setInput}. */
    private static boolean isPaneInputBeingSet()
    {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace())
        {
            if ("setInput".equals(frame.getMethodName()) //$NON-NLS-1$
                && CompareViewerSwitchingPane.class.getName().equals(frame.getClassName()))
                return true;
        }
        return false;
    }

    /**
     * Выполняется ли штатный refresh, в конце которого {@code TextMergeViewer.updateContent}
     * выберет первое различие. При большом тексте расчёт различий крутит вложенный цикл событий,
     * поэтому одного отложенного вызова недостаточно.
     */
    private static boolean isCompareContentBeingRefreshed()
    {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace())
        {
            if ("internalRefresh".equals(frame.getMethodName()) //$NON-NLS-1$
                && "org.eclipse.compare.contentmergeviewer.ContentMergeViewer".equals(frame.getClassName())) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    // #region agent log
    /** Временная диагностика: кто и когда сбивает каретку/прокрутку стороны после восстановления позиции. */
    private static void logPositionAfterRestore(StyledText text, String side)
    {
        String topic = "compare-position"; //$NON-NLS-1$
        org.eclipse.swt.custom.CaretListener caretListener = event ->
        {
            StringBuilder stack = new StringBuilder();
            StackTraceElement[] frames = Thread.currentThread().getStackTrace();
            for (int i = 2; i < Math.min(frames.length, 26); i++)
                stack.append(" <- ").append(frames[i].getClassName()).append('.') //$NON-NLS-1$
                    .append(frames[i].getMethodName()).append(':').append(frames[i].getLineNumber());
            Global.tempLog(topic, side + " caretMoved=" + event.caretOffset + " top=" + text.getTopIndex() + stack); //$NON-NLS-1$ //$NON-NLS-2$
        };
        text.addCaretListener(caretListener);
        for (int delayMs : new int[] { 0, 50, 150, 400, 1000, 2000, 3000 })
        {
            text.getDisplay().timerExec(delayMs, () ->
            {
                if (text.isDisposed())
                {
                    Global.tempLog(topic, side + " +" + delayMs + "ms disposed"); //$NON-NLS-1$ //$NON-NLS-2$
                    return;
                }
                Global.tempLog(topic, side + " +" + delayMs + "ms caret=" + text.getCaretOffset() //$NON-NLS-1$ //$NON-NLS-2$
                    + " line=" + text.getLineAtOffset(text.getCaretOffset()) + " top=" + text.getTopIndex() //$NON-NLS-1$ //$NON-NLS-2$
                    + " lines=" + text.getLineCount() + " focus=" + text.isFocusControl() //$NON-NLS-1$ //$NON-NLS-2$
                    + " visible=" + text.isVisible() + " size=" + text.getSize()); //$NON-NLS-1$ //$NON-NLS-2$
                if (delayMs == 3000)
                    text.removeCaretListener(caretListener);
            });
        }
    }
    // #endregion

    /**
     * Семантическая подпись стороны (левый/правый input), без учёта визуального
     * {@code MIRRORED}. Сначала {@link CompareConfiguration}, иначе CLabel
     * (на раннем attach шапка ещё не зеркалена).
     */
    private static String resolveSemanticSideLabel(TextMergeViewer viewer, CompareConfiguration config,
        boolean left)
    {
        if (config != null)
        {
            String fromConfig = left ? config.getLeftLabel(null) : config.getRightLabel(null);
            if (fromConfig != null && !fromConfig.isBlank())
                return fromConfig;
        }
        return MergeViewerReflection.extractLabelText(viewer,
            left ? "fLeftLabel" : "fRightLabel"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String markSideLabel(String label, boolean twoCommitRevision, boolean left)
    {
        if (twoCommitRevision)
        {
            /*
             * Add/delete: у отсутствующей стороны CLabel пустой — подставляем
             * {@link #EMPTY_SIDE_LABEL}, иначе суффикс некуда повесить и панель
             * показывает просто «Справа:» / «Слева:».
             */
            String base = label != null && !label.isBlank() ? label : EMPTY_SIDE_LABEL;
            return appendSuffixOnce(base, left ? SUFFIX_MAIN : SUFFIX_PREVIOUS);
        }
        return markWorkingCopyLabel(label);
    }

    private static boolean isLocalWorkingCopyLabel(String label)
    {
        return label != null && label.startsWith("Локальный"); //$NON-NLS-1$
    }

    /**
     * EGit подписывает сторону сравнения с копией рабочего каталога как «Локальный: ИмяФайла» —
     * добавляем суффикс, чтобы было явно видно, какая сторона рабочая.
     */
    private static String markWorkingCopyLabel(String label)
    {
        if (!isLocalWorkingCopyLabel(label))
            return label;
        return appendSuffixOnce(label, SUFFIX_WORKING);
    }

    private static String appendSuffixOnce(String label, String suffix)
    {
        if (label == null)
            return null;
        if (label.endsWith(suffix))
            return label;
        return label + suffix;
    }

    /**
     * Пишет помеченные подписи в {@link CompareConfiguration} и прямо в
     * {@code ContentMergeViewer.fLeftLabel}/{@code fRightLabel}.
     * <p>
     * Только config недостаточно при {@code GitCompareLabelProvider} (он перекрывает
     * fallback в {@code updateHeader}). Только CLabel недостаточно, если позже
     * вызывается {@code updateHeader} без наших значений в config — шапка откатывается
     * (типичный случай «Локальный: …» без «(рабочий)» после attach).
     */
    private static void applyHeaderLabels(CompareConfiguration config, TextMergeViewer viewer,
        String leftLabel, String rightLabel)
    {
        if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed())
            return;
        if (config != null)
        {
            if (leftLabel != null)
                config.setLeftLabel(leftLabel);
            if (rightLabel != null)
                config.setRightLabel(rightLabel);
        }
        /*
         * Config хранит семантические стороны; при MIRRORED ContentMergeViewer показывает
         * их через MirroredMergeViewerContentProvider. Прямая запись в CLabel должна
         * учитывать зеркало, иначе отложенный refresh после swap откатит шапку.
         */
        boolean mirrored = config != null && config.isMirrored();
        String visualLeft = mirrored ? rightLabel : leftLabel;
        String visualRight = mirrored ? leftLabel : rightLabel;
        CompareMethodHeader.applyTwoWay(viewer, visualLeft, visualRight);
    }

    /**
     * Повторная установка шапки после отложенного {@code updateHeader} Eclipse/EDT
     * (layout, смена input, пересчёт вкладок сравнения).
     */
    private static void scheduleHeaderLabelRefresh(CompareConfiguration config, TextMergeViewer viewer,
        String leftLabel, String rightLabel)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> applyHeaderLabels(config, viewer, leftLabel, rightLabel));
        display.timerExec(100, () -> applyHeaderLabels(config, viewer, leftLabel, rightLabel));
        display.timerExec(500, () -> applyHeaderLabels(config, viewer, leftLabel, rightLabel));
    }

    /**
     * Добавляет «Сравнить таблично ИР» (для {@code .mxlx}), «Сравнить ИР» и прочие кнопки
     * в левый край верхней командной панели просмотрщика сравнения —
     * тот же {@link IToolBarManager}, что уже содержит штатные кнопки навигации по различиям
     * ({@code CompareViewerPane.getToolBarManager}), а не в свою панель снизу.
     *
     * <p>{@code IToolBarManager} не даёт прямого «добавить в начало» без ID существующего
     * элемента (который у части штатных элементов может быть не задан) — пересобираем список:
     * наш пункт первым, затем то, что уже было.
     */
    private static void addCompareInIrToolbarAction(CompareViewerPane pane, CompareCurrentLinesPanel panel,
        CompareEditorInput editorInput, IFile workingCopyFile, StyledText workingCopyText, IEditorPart editor,
        TextMergeViewer viewer, CompareConfiguration config, String rawLeftLabel, String leftLabel,
        String rightLabel, StructureToggleController structureController)
    {
        IToolBarManager toolBarManager = CompareViewerPane.getToolBarManager(pane);
        if (toolBarManager == null)
            return;

        IContributionItem[] existingItems = toolBarManager.getItems();
        toolBarManager.removeAll();

        ITypedElement left = resolveTypedElement(editorInput, true);
        ITypedElement right = resolveTypedElement(editorInput, false);

        /*
         * НЕ placeToggleButtonAtViewFormTopLeft (как в 3-way) — CompareViewerPane.setText()
         * декомпилирован: делает getTopLeft() и БЕЗУСЛОВНЫЙ checkcast на CLabel (см.
         * .tmp/bundles/ecompare/CompareViewerPane.javap-c.txt). Если topLeft подменить своей
         * обёрткой, любой последующий вызов pane.setText(...)/setImage(...) (заголовок
         * обновляется при смене входа) кидает ClassCastException — что и снесло штатный тулбар
         * при реальном тесте. Первым в toolBarManager — компромисс (дальше от заголовка, зато
         * не ломает pane).
         */
        if (StructureToggleController.isBslCompare(left, right))
            toolBarManager.add(structureController.createToggleAction());

        if (CompareTabularDocumentsInIr.isMxlxTypedElement(left)
            || CompareTabularDocumentsInIr.isMxlxTypedElement(right)
            || isMxlxFile(workingCopyFile)
            || isMxlxFile(resolveTypedElementFile(editorInput, false)))
        {
            boolean leftIsWorking = isLocalWorkingCopyLabel(rawLeftLabel);
            boolean rightIsWorking = isLocalWorkingCopyLabel(rightLabel);
            boolean leftIsPrevious = rawLeftLabel != null && rawLeftLabel.endsWith(SUFFIX_PREVIOUS);
            // Git: рабочая копия новее; при ранней перестановке слева предыдущий коммит.
            final boolean semanticLeftIsNewer = !leftIsPrevious && (leftIsWorking || !rightIsWorking);
            Action tabularAction = new Action(CompareTabularDocumentsInIr.MENU_LABEL)
            {
                @Override
                public void run()
                {
                    boolean mirrored = config != null && config.isMirrored();
                    ITypedElement uiLeft = mirrored ? right : left;
                    ITypedElement uiRight = mirrored ? left : right;
                    String liveLeft = TwoSideCurrentLinesSync.visualSideLabel(leftLabel, rightLabel, mirrored,
                        true);
                    String liveRight = TwoSideCurrentLinesSync.visualSideLabel(leftLabel, rightLabel, mirrored,
                        false);
                    boolean uiLeftIsNewer = mirrored ? !semanticLeftIsNewer : semanticLeftIsNewer;
                    runTabularCompare(editorInput, uiLeft, uiRight, liveLeft, liveRight, uiLeftIsNewer);
                }
            };
            tabularAction.setToolTipText(
                CompareTabularDocumentsInIr.TOOLTIP + Global.pluginSignForTooltip());
            toolBarManager.add(tabularAction);
        }

        Action compareInIrAction = new Action(IrCompareValuesHandler.MENU_LABEL)
        {
            @Override
            public void run()
            {
                panel.triggerCompareInIr();
            }
        };
        compareInIrAction.setToolTipText(IrCompareValuesHandler.TOOLTIP + Global.pluginSignForTooltip());
        toolBarManager.add(compareInIrAction);

        Action showInModuleAction = new Action(ShowInModuleHandler.MENU_LABEL)
        {
            @Override
            public void run()
            {
                showInModule(pane, workingCopyFile, workingCopyText, editor);
            }
        };
        ImageDescriptor showInModuleIcon = ShowInModuleHandler.iconDescriptor();
        if (showInModuleIcon != null)
        {
            showInModuleAction.setImageDescriptor(showInModuleIcon);
            showInModuleAction.setText(""); //$NON-NLS-1$
        }
        showInModuleAction.setToolTipText(
            ShowInModuleHandler.MENU_LABEL + " — " + ShowInModuleHandler.TOOLTIP + Global.pluginSignForTooltip()); //$NON-NLS-1$
        showInModuleAction.setEnabled(workingCopyFile != null && workingCopyText != null);
        toolBarManager.add(showInModuleAction);

        toolBarManager.add(panel.createVisibilityToggleAction());
        toolBarManager.add(OccurrencesToggleHook.createToggleAction());
        toolBarManager.add(new Separator());
        for (IContributionItem item : existingItems)
        {
            // Кнопка вхождений от прошлой сборки — иначе в панели два переключателя
            if (!OccurrencesToggleHook.isStaleToggleItem(item))
                toolBarManager.add(item);
        }

        toolBarManager.update(true);

        /*
         * Переключатель вхождений — именно через IToolBarManager, а не «сырым» ToolItem
         * универсального скана шеллов: этот тулбар принадлежит ToolBarManager, и его
         * update(true) чужие ToolItem не сохраняет — кнопка от скана и терялась,
         * и дублировалась. Шелл помечаем обслуженным, ранее добавленное сканом убираем.
         */
        if (!pane.isDisposed())
        {
            Shell shell = pane.getShell();
            OccurrencesToggleHook.markShellHandled(shell);
            OccurrencesToggleHook.removeDialogItems(shell);

            /*
             * Кнопка «Показать в модуле» добавлена — с этого момента отслеживаем окно
             * для «Последних мест» (см. CompareRecentPlacesTracker): редактор сравнения
             * длительно активен → текущий метод модуля рабочей копии (или сам модуль,
             * если каретка вне метода). Только у рабочей копии есть реальный файл —
             * тем же правилом живёт и сама кнопка. Метод — по каретке фокусной панели;
             * если фокус в панели без файла, строка мапится в панель рабочей копии.
             */
            CompareRecentPlacesTracker.track(shell, () -> {
                if (workingCopyFile == null || workingCopyText == null || workingCopyText.isDisposed())
                    return null;
                if (!isActiveEditor(editor))
                    return null;
                StyledText leftPane = MergeViewerReflection.extractStyledText(viewer, "fLeft"); //$NON-NLS-1$
                StyledText rightPane = MergeViewerReflection.extractStyledText(viewer, "fRight"); //$NON-NLS-1$
                return CompareRecentPlacesTracker.forTwoSides(workingCopyFile, workingCopyText,
                    workingCopyText == leftPane ? rightPane : leftPane);
            });
        }
    }

    /** Редактор сравнения ещё открыт и активен (в одном окне может быть несколько таких вкладок). */
    private static boolean isActiveEditor(IEditorPart editor)
    {
        try
        {
            return editor != null && editor.getEditorSite().getPage().getActiveEditor() == editor;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private static boolean isMxlxFile(IFile file)
    {
        return file != null && CompareTabularDocumentsInIr.isMxlxFileName(file.getName());
    }

    private static void runTabularCompare(CompareEditorInput editorInput, ITypedElement left,
        ITypedElement right, String leftLabel, String rightLabel, boolean uiLeftIsNewer)
    {
        Path pathLeft = CompareTabularDocumentsInIr.resolveSideFile(left, "left"); //$NON-NLS-1$
        Path pathRight = CompareTabularDocumentsInIr.resolveSideFile(right, "right"); //$NON-NLS-1$
        IFile fileLeft = CompareTabularDocumentsInIr.resolveWorkspaceFile(left);
        IFile fileRight = CompareTabularDocumentsInIr.resolveWorkspaceFile(right);
        if (fileLeft == null)
            fileLeft = resolveTypedElementFile(editorInput, true);
        if (fileRight == null)
            fileRight = resolveTypedElementFile(editorInput, false);
        IDtProject dtProject = IrCompareValuesHandler.resolveDtProjectForCompare(fileLeft, fileRight);
        CompareTabularDocumentsInIr.runCompareTwoSide(dtProject, pathLeft, pathRight,
            leftLabel, rightLabel, uiLeftIsNewer, true);
    }

    /**
     * Регистрирует панели сравнения в {@link CompareModuleLineRef}, чтобы глобальная команда
     * «Копировать ссылку» из панели давала ссылку на строку модуля, а не на модуль целиком.
     * Обе стороны — один и тот же модуль; если файл одной стороны не резолвится, берём файл
     * другой. Для не-модульного сравнения путь не резолвится в {@code ModuleRef} — команда
     * тогда просто отработает штатно.
     */
    private static void registerModuleLineRefSides(CompareEditorInput editorInput, StyledText leftText,
        StyledText rightText)
    {
        IFile leftFile = resolveTypedElementFile(editorInput, true);
        IFile rightFile = resolveTypedElementFile(editorInput, false);
        IFile anyFile = leftFile != null ? leftFile : rightFile;
        if (anyFile == null)
            return;
        CompareModuleLineRef.registerSide(leftText, leftFile != null ? leftFile : anyFile);
        CompareModuleLineRef.registerSide(rightText, rightFile != null ? rightFile : anyFile);
    }

    private static ITypedElement resolveTypedElement(CompareEditorInput editorInput, boolean left)
    {
        Object result = editorInput.getCompareResult();
        if (!(result instanceof ICompareInput compareInput))
            return null;
        return left ? compareInput.getLeft() : compareInput.getRight();
    }

    /**
     * Не модальное окно (обычная вкладка редактора) — без подтверждения закрытия,
     * сразу открываем реальный редактор рабочей копии на текущей строке.
     */
    private static void showInModule(CompareViewerPane pane, IFile workingCopyFile, StyledText workingCopyText,
        IEditorPart editor)
    {
        if (workingCopyFile == null || workingCopyText == null || workingCopyText.isDisposed())
            return;
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window != null ? window.getActivePage() : null;
            if (page == null)
                return;
            int line1Based = CompareLineRangeMatcher.lineAtCaret(workingCopyText) + 1;
            Shell shell = pane.isDisposed() ? null : pane.getShell();

            /*
             * Стектрейс краша (Eclipse, не наш код): org.eclipse.compare.contentmergeviewer
             * .TextMergeViewer планирует отложенный UIJob-пересчёт подсветки различий, который
             * срабатывает именно при повторной активации вкладки сравнения (не сразу после
             * открытия модуля) — содержимое левой панели к этому моменту пересинхронизировано,
             * а каретка виджета осталась на старом смещении — StyledText.setCaretLocations падает
             * с «Index out of bounds» при попытке перерисовать каретку в недействительной позиции.
             * Патчить сам TextMergeViewer нельзя (платформенный код) — убираем триггер: сбрасываем
             * каретку в заведомо валидную позицию (0) сейчас, а возвращаем её обратно не по
             * таймеру (непредсказуемо относительно момента реактивации — так и не сработало), а
             * из {@code partActivated} этого же редактора, когда вкладка сравнения ДЕЙСТВИТЕЛЬНО
             * активируется — см. {@link #restorePendingCaret}.
             */
            int originalCaretOffset = workingCopyText.getCaretOffset();
            if (workingCopyText.getCharCount() > 0)
                workingCopyText.setCaretOffset(0);
            pendingCaretRestores.put(editor, new PendingCaretRestore(workingCopyText, originalCaretOffset));

            ShowInModuleHandler.openBslModule(workingCopyFile, line1Based, page, shell);
        }
        catch (Exception e)
        {
            ToastNotification.show(ShowInModuleHandler.MENU_LABEL,
                "Ошибка перехода в модуль: " + e, 6000); //$NON-NLS-1$
        }
    }

    /**
     * Вызывается из {@code partActivated} для КАЖДОГО редактора при активации — если для этого
     * редактора есть отложенное восстановление каретки, планируем его на два шага позже в
     * очереди событий ({@code asyncExec} внутри {@code asyncExec}), чтобы почти наверняка
     * оказаться ПОСЛЕ отложенного {@code UIJob}-пересчёта Eclipse (обычно однократный
     * {@code asyncExec} от момента реактивации) — см. подробности в {@link #showInModule}.
     * Точной гарантии порядка платформа не даёт, но так надёжнее фиксированной задержки.
     */
    private static void restorePendingCaret(IEditorPart editor)
    {
        PendingCaretRestore pending = pendingCaretRestores.remove(editor);
        if (pending == null || pending.widget().isDisposed())
            return;
        Display display = pending.widget().getDisplay();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> display.asyncExec(() ->
        {
            if (pending.widget().isDisposed())
                return;
            int safeOffset = Math.min(pending.offset(), pending.widget().getCharCount());
            pending.widget().setCaretOffset(Math.max(0, safeOffset));
        }));
    }

    /**
     * Файл стороны сравнения в workspace: {@link IResourceProvider} / EGit-ревизия
     * ({@code getGitPath}+work tree), иначе {@code locations}/{@code getAdapter(IFile)}
     * у {@code GitCompareEditorInput} (список файлов коммита через CompareUtils).
     */
    private static IFile resolveTypedElementFile(CompareEditorInput editorInput, boolean left)
    {
        Object result = editorInput != null ? editorInput.getCompareResult() : null;
        ITypedElement element = null;
        if (result instanceof ICompareInput compareInput)
            element = left ? compareInput.getLeft() : compareInput.getRight();
        IFile fromElement = CompareTabularDocumentsInIr.resolveWorkspaceFile(element);
        if (fromElement != null)
            return fromElement;
        return resolveWorkspaceFileFromCompareEditorInput(editorInput);
    }

    /**
     * {@code GitCompareEditorInput}/{@code AbstractGitCompareEditorInput}: поле {@code locations}
     * или {@code getAdapter(IFile)} — абсолютный путь рабочей копии того же файла.
     */
    private static IFile resolveWorkspaceFileFromCompareEditorInput(CompareEditorInput editorInput)
    {
        if (editorInput == null)
            return null;
        IFile adapted = editorInput.getAdapter(IFile.class);
        if (adapted != null)
            return adapted;
        Object locations = Global.getField(editorInput, "locations"); //$NON-NLS-1$
        if (locations instanceof Object[] arr)
        {
            for (Object loc : arr)
            {
                if (!(loc instanceof org.eclipse.core.runtime.IPath eclipsePath))
                    continue;
                IFile file = CompareTabularDocumentsInIr.findWorkspaceFileByAbsolutePath(
                    eclipsePath.toFile().toPath());
                if (file != null)
                    return file;
            }
        }
        Object gitPaths = Global.getField(editorInput, "gitPaths"); //$NON-NLS-1$
        Object repository = Global.call(editorInput, "getRepository"); //$NON-NLS-1$
        Object workTreeObj = repository != null ? Global.call(repository, "getWorkTree") : null; //$NON-NLS-1$
        if (workTreeObj instanceof java.io.File workTree && gitPaths instanceof Iterable<?> paths)
        {
            for (Object gp : paths)
            {
                if (!(gp instanceof String gitPath) || gitPath.isBlank())
                    continue;
                Path abs = workTree.toPath().resolve(gitPath.replace('/', java.io.File.separatorChar));
                IFile file = CompareTabularDocumentsInIr.findWorkspaceFileByAbsolutePath(abs);
                if (file != null)
                    return file;
            }
        }
        return null;
    }

    /** Полные тексты обеих сторон (не текущей строки) — для кнопки «Сравнить ИР». */
    private static CompareCurrentLinesPanel.FullTextPair supplyFullTextsForIr(
        StyledText leftText, StyledText rightText, String title, String leftLabel, String rightLabel,
        String syntaxVariant, IFile leftFile, IFile rightFile)
    {
        if (leftText == null || leftText.isDisposed() || rightText == null || rightText.isDisposed())
            return null;
        return new CompareCurrentLinesPanel.FullTextPair(leftText.getText(), rightText.getText(), title,
            leftLabel, rightLabel, syntaxVariant,
            CompareLineRangeMatcher.lineAtCaret(leftText), CompareLineRangeMatcher.lineAtCaret(rightText),
            leftFile, rightFile);
    }

    /**
     * Тип сравниваемого содержимого (расширение файла) — тот же
     * {@link ITypedElement#getType()}, что Eclipse Compare уже использует для выбора
     * merge-вьюера (см. {@link TextEditor#QL_COMPARE_EXTENSION} и соседние константы —
     * тот же принцип для собственного диалога сравнения).
     */
    private static String resolveCompareType(CompareEditorInput editorInput)
    {
        Object result = editorInput.getCompareResult();
        if (!(result instanceof ICompareInput compareInput))
            return null;
        ITypedElement left = compareInput.getLeft();
        if (left != null && left.getType() != null)
            return left.getType();
        ITypedElement right = compareInput.getRight();
        return right != null ? right.getType() : null;
    }

    private static String labelOrDefault(String text, String fallback)
    {
        return text != null && !text.isBlank() ? text : fallback;
    }

    /**
     * Закрытие активного редактора сравнения возвращает активность той части, что была активна
     * до его открытия (обычно «История» или навигатор), а не соседнему редактору (#618).
     *
     * <p>Штатно {@code PartServiceImpl.hidePart} выбирает кандидата на активацию в самом начале,
     * и для редактора в области редакторов ({@code PartActivationHistory.getNextActivationCandidate})
     * первым берёт соседний редактор той же стопки. Его активация синхронно переключает ввод
     * «Истории» со связью с редактором — отбор перескакивает на проект соседнего редактора.
     * Исправить это после закрытия нельзя («История» перезагрузится дважды и потеряет выделенный
     * коммит), поэтому прежнюю часть активируем ДО {@code hidePart}: закрываемый редактор тогда уже
     * не активен и кандидат не ищется.
     *
     * <p>Пути закрытия:
     * <ul>
     *   <li>Ctrl+W, «Файл → Закрыть», {@code closeEditor} — {@code WorkbenchPage.closeEditors}
     *   сообщает слушателям перспективы {@link IWorkbenchPage#CHANGE_EDITOR_CLOSE} до {@code hidePart};</li>
     *   <li>крестик и средняя кнопка на вкладке — {@code StackRenderer.closePart} берёт
     *   {@link EPartService} из контекста самой части; туда кладём прокси, который перед
     *   {@code hidePart} этой части активирует прежнюю;</li>
     *   <li>«Закрыть» из меню вкладки берёт сервис из контекста родителя — остаётся штатным.</li>
     * </ul>
     *
     * <p>Прежняя часть — активная перед первой активацией редактора сравнения. Если она закрыта
     * или не видна, поведение штатное.
     */
    private static final class CloseActivationRestore implements IPartListener2, IPerspectiveListener2
    {
        private final Map<IEditorPart, IWorkbenchPartReference> predecessors = new WeakHashMap<>();
        private IWorkbenchPartReference lastActive;

        @Override
        public void partActivated(IWorkbenchPartReference ref)
        {
            IWorkbenchPart part = ref.getPart(false);
            if (part instanceof IEditorPart ed && ed.getEditorInput() instanceof CompareEditorInput
                && !predecessors.containsKey(ed))
            {
                predecessors.put(ed, lastActive);
                installPartServiceProxy(ed);
            }
            lastActive = ref;
        }

        @Override
        public void partClosed(IWorkbenchPartReference ref)
        {
            IWorkbenchPart part = ref.getPart(false);
            if (part instanceof IEditorPart ed)
                predecessors.remove(ed);
            if (lastActive == ref)
                lastActive = null;
        }

        @Override
        public void perspectiveChanged(IWorkbenchPage page, IPerspectiveDescriptor perspective,
            IWorkbenchPartReference partRef, String changeId)
        {
            if (!IWorkbenchPage.CHANGE_EDITOR_CLOSE.equals(changeId) || partRef == null)
                return;
            if (partRef.getPart(false) instanceof IEditorPart ed && predecessors.containsKey(ed))
                activatePredecessor(ed);
        }

        /** Прокси {@link EPartService} в контексте части: перед её {@code hidePart} — {@link #activatePredecessor}. */
        private void installPartServiceProxy(IEditorPart ed)
        {
            MPart mpart = ed.getSite().getService(MPart.class);
            if (mpart == null)
                return;
            IEclipseContext ctx = mpart.getContext();
            if (ctx == null)
                return;
            EPartService original = ctx.get(EPartService.class);
            if (original == null || Proxy.isProxyClass(original.getClass()))
                return;
            EPartService proxy = (EPartService) Proxy.newProxyInstance(EPartService.class.getClassLoader(),
                new Class<?>[] { EPartService.class }, (p, method, args) ->
                {
                    if ("hidePart".equals(method.getName()) && args != null && args.length > 0 //$NON-NLS-1$
                        && args[0] == mpart)
                        activatePredecessor(ed);
                    try
                    {
                        return method.invoke(original, args);
                    }
                    catch (InvocationTargetException e)
                    {
                        throw e.getCause();
                    }
                });
            ctx.set(EPartService.class, proxy);
        }

        private void activatePredecessor(IEditorPart ed)
        {
            IWorkbenchPage page = ed.getSite().getPage();
            if (page.getActivePart() != ed)
                return; // неактивный редактор закрывается без смены активности
            IWorkbenchPartReference prev = predecessors.get(ed);
            IWorkbenchPart prevPart = prev != null ? prev.getPart(false) : null;
            if (prevPart != null && prevPart != ed && page.getReference(prevPart) != null
                && page.isPartVisible(prevPart))
                page.activate(prevPart);
        }

        @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
        @Override public void partDeactivated(IWorkbenchPartReference r)  {}
        @Override public void partOpened(IWorkbenchPartReference r)       {}
        @Override public void partHidden(IWorkbenchPartReference r)       {}
        @Override public void partVisible(IWorkbenchPartReference r)      {}
        @Override public void partInputChanged(IWorkbenchPartReference r) {}
        @Override public void perspectiveActivated(IWorkbenchPage page, IPerspectiveDescriptor perspective) {}
        @Override public void perspectiveChanged(IWorkbenchPage page, IPerspectiveDescriptor perspective,
            String changeId) {}
    }

}
