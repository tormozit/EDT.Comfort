package tormozit;

import java.lang.reflect.Field;

import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.contentmergeviewer.ContentMergeViewer;
import org.eclipse.compare.contentmergeviewer.TextMergeViewer;
import org.eclipse.compare.internal.ComparePreferencePage;
import org.eclipse.compare.internal.CompareUIPlugin;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;

/**
 * Синхронизация панели «Текущая строка» ({@link CompareCurrentLinesPanel}, две строки —
 * индексы {@code 0}=левая, {@code 1}=правая) с парой панелей двустороннего сравнения.
 * Клик в поле текста ставит текущую строку соседнего поля на сопоставленную
 * (см. {@link CompareLineRangeMatcher#revealMatchedLine}).
 *
 * <p>Общая логика для {@link PasteWithCompareActions} (свой диалог, панели —
 * {@code fLeft}/{@code fRight} штатного {@code TextMergeViewer}) и
 * {@link CompareEditorCurrentLinesHook} (чужой редактор сравнения Git / локальной истории, тот же
 * {@code TextMergeViewer}, но встроенный реактивно).
 *
 * <p>«Поменять местами» ({@link CompareConfiguration#MIRRORED}) запоминается в preference
 * и может быть уже включено при открытии. Семантические подписи (левый/правый input)
 * задаёт вызывающий; визуальный порядок (верх=слева, низ=справа) выставляется по
 * {@link CompareConfiguration#isMirrored()} сразу и отложенно — штатный swap/refresh
 * часто отрабатывает после нашего первого attach.
 */
public final class TwoSideCurrentLinesSync
{
    private static final String HOOK_MARKER_KEY = "tormozit.twoSideCurrentLinesHooked"; //$NON-NLS-1$
    private static final String MIRRORED_LISTENER_KEY = "tormozit.twoSideMirroredLabelListener"; //$NON-NLS-1$
    private static final String PALETTE_MARKER_KEY = "tormozit.compareViewerPalettes"; //$NON-NLS-1$
    private static final String ADDITION_PALETTE_FIELD = "additionPalette"; //$NON-NLS-1$
    private static final String DELETION_PALETTE_FIELD = "deletionPalette"; //$NON-NLS-1$
    private static final int[] MIRROR_APPLY_DELAYS_MS = { 0, 50, 150, 400 };
    private static volatile boolean swapGuardInstalled;

    private TwoSideCurrentLinesSync()
    {
    }

    /** Вешает слушатели каретки/правки на обе панели и сразу выполняет первую синхронизацию. */
    public static void hook(CompareCurrentLinesPanel panel, StyledText leftText, StyledText rightText)
    {
        hookStyledText(leftText, panel, leftText, rightText);
        hookStyledText(rightText, panel, leftText, rightText);

        StyledText initialSource = leftText != null ? leftText : rightText;
        if (initialSource != null)
            sync(initialSource, panel, leftText, rightText, false);
    }

    /**
     * Как {@link #hook(CompareCurrentLinesPanel, StyledText, StyledText)}, плюс подписи
     * панели/шапки с учётом {@code MIRRORED} (в т.ч. уже включённого при открытии).
     *
     * @param semanticLeft  подпись семантического левого input (до зеркала)
     * @param semanticRight подпись семантического правого input (до зеркала)
     */
    public static void hook(CompareCurrentLinesPanel panel, StyledText leftText, StyledText rightText,
        TextMergeViewer viewer, CompareConfiguration config, String semanticLeft, String semanticRight)
    {
        ThemeAwareColors.refreshCompareMarkerColors();
        installSwapGuard();
        /*
         * Единая визуальная схема: блок только слева — удаление (красное), только справа —
         * добавление (зелёное), независимо от MIRRORED. В TextMergeViewer выбор addition/deletion
         * палитр зависит от MIRRORED (getColorPalette), поэтому палитры переключаются в applyNow
         * вместе с подписями; здесь выравниваем только нашу панель «Текущая строка».
         */
        if (panel != null)
            panel.setSideAlignedDiffColors(false);
        hook(panel, leftText, rightText);
        hookMirroredLabelRefresh(panel, leftText, rightText, viewer, config, semanticLeft, semanticRight);
        if (panel != null)
            CompareMethodHeader.install(panel.getControl(), viewer, leftText, "fLeftLabel", //$NON-NLS-1$
                rightText, "fRightLabel", null, null); //$NON-NLS-1$
    }

    /**
     * Визуальная подпись стороны: при {@code mirrored} семантические стороны меняются местами.
     */
    public static String visualSideLabel(String semanticLeft, String semanticRight, boolean mirrored,
        boolean left)
    {
        if (mirrored)
            return left ? semanticRight : semanticLeft;
        return left ? semanticLeft : semanticRight;
    }

    /**
     * Выставляет подписи панели и шапки вьюера по текущему {@code isMirrored()}
     * из семантических (незеркальных) подписей сторон.
     */
    public static void applyMirroredLabels(CompareCurrentLinesPanel panel, TextMergeViewer viewer,
        String semanticLeft, String semanticRight, boolean mirrored)
    {
        if (panel == null)
            return;
        Control panelControl = panel.getControl();
        if (panelControl == null || panelControl.isDisposed())
            return;

        String visualLeft = visualSideLabel(semanticLeft, semanticRight, mirrored, true);
        String visualRight = visualSideLabel(semanticLeft, semanticRight, mirrored, false);
        if (visualLeft != null)
            panel.setLabelText(0, visualLeft);
        if (visualRight != null)
            panel.setLabelText(1, visualRight);

        if (viewer != null)
            CompareMethodHeader.applyTwoWay(viewer, visualLeft, visualRight);
    }

    private static void hookMirroredLabelRefresh(CompareCurrentLinesPanel panel, StyledText leftText,
        StyledText rightText, TextMergeViewer viewer, CompareConfiguration config,
        String semanticLeft, String semanticRight)
    {
        if (panel == null || viewer == null || config == null)
            return;
        Control panelControl = panel.getControl();
        if (panelControl == null || panelControl.isDisposed())
            return;

        Object previous = panelControl.getData(MIRRORED_LISTENER_KEY);
        if (previous instanceof Object[] prev && prev.length == 2
            && prev[0] instanceof CompareConfiguration oldConfig
            && prev[1] instanceof IPropertyChangeListener oldListener)
        {
            oldConfig.removePropertyChangeListener(oldListener);
        }

        final String semLeft = semanticLeft != null ? semanticLeft : ""; //$NON-NLS-1$
        final String semRight = semanticRight != null ? semanticRight : ""; //$NON-NLS-1$

        Runnable applyNow = () ->
        {
            if (panelControl.isDisposed())
                return;
            boolean mirrored = config.isMirrored();
            StructureToggleController.applyMirrored(viewer, mirrored);
            applySideAlignedTextPalette(viewer, mirrored);
            applyMirroredLabels(panel, viewer, semLeft, semRight, mirrored);
            StyledText source = leftText != null && !leftText.isDisposed() ? leftText
                : rightText != null && !rightText.isDisposed() ? rightText : null;
            if (source != null)
                sync(source, panel, leftText, rightText, false);
        };

        /* Сразу — на случай, если MIRRORED уже из preference; плюс отложенно после refresh. */
        applyNow.run();
        scheduleMirrorApplies(panelControl, applyNow);

        IPropertyChangeListener listener = event ->
        {
            if (!CompareConfiguration.MIRRORED.equals(event.getProperty()))
                return;
            Display display = Display.getCurrent();
            if (display == null)
                display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(applyNow);
        };
        config.addPropertyChangeListener(listener);
        panelControl.setData(MIRRORED_LISTENER_KEY, new Object[] { config, listener });
        panelControl.addDisposeListener(e ->
        {
            config.removePropertyChangeListener(listener);
            if (!panelControl.isDisposed())
                panelControl.setData(MIRRORED_LISTENER_KEY, null);
        });
    }

    /**
     * «Поменять местами…» пишет {@code SWAPPED} в общий preference store. Уведомление получают
     * все {@code ContentMergeViewer}, в том числе уже уничтоженные: у них
     * {@code SourceViewer.getTextWidget()} равен {@code null}, и штатный
     * {@code ContributorInfo.setDocument} падает. Оборачиваем такие слушатели до выполнения
     * команды и не даём им обновлять содержимое.
     */
    static void installSwapGuard()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        if (Display.getCurrent() != display)
        {
            display.asyncExec(TwoSideCurrentLinesSync::installSwapGuard);
            return;
        }
        if (!swapGuardInstalled)
        {
            swapGuardInstalled = true;
            Listener beforeCommand = event -> guardSwapListeners();
            display.addFilter(SWT.MouseDown, beforeCommand);
            display.addFilter(SWT.KeyDown, beforeCommand);
            display.addFilter(SWT.Selection, beforeCommand);
        }
        guardSwapListeners();
    }

    private static void guardSwapListeners()
    {
        CompareUIPlugin plugin = CompareUIPlugin.getDefault();
        if (plugin == null)
            return;
        IPreferenceStore store = plugin.getPreferenceStore();
        if (store == null)
            return;
        Object raw = Global.invoke(store, "getListeners"); //$NON-NLS-1$
        if (!(raw instanceof Object[] listeners))
            return;
        for (Object listener : listeners)
        {
            if (!(listener instanceof IPropertyChangeListener preferenceListener)
                || listener instanceof GuardedSwapListener)
                continue;
            ContentMergeViewer viewer = capturedViewer(listener);
            if (viewer == null)
                continue;
            store.removePropertyChangeListener(preferenceListener);
            store.addPropertyChangeListener(new GuardedSwapListener(viewer, preferenceListener));
        }
    }

    private static ContentMergeViewer capturedViewer(Object listener)
    {
        for (Class<?> type = listener.getClass(); type != null && type != Object.class; type = type.getSuperclass())
        {
            Field[] fields;
            try
            {
                fields = type.getDeclaredFields();
            }
            catch (Throwable ignored)
            {
                continue;
            }
            for (Field field : fields)
            {
                if (!ContentMergeViewer.class.isAssignableFrom(field.getType()))
                    continue;
                try
                {
                    field.setAccessible(true);
                    if (field.get(listener) instanceof ContentMergeViewer viewer)
                        return viewer;
                }
                catch (Throwable ignored)
                {
                    // другое синтетическое поле лямбды
                }
            }
        }
        return null;
    }

    private static boolean canApplySwap(ContentMergeViewer viewer)
    {
        Control control = viewer.getControl();
        if (control == null || control.isDisposed())
            return false;
        return sideReady(viewer, "fLeft") && sideReady(viewer, "fRight"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean sideReady(ContentMergeViewer viewer, String field)
    {
        if (Global.getField(viewer, field) == null)
            return false;
        Object widget = Global.invoke(MergeViewerReflection.extractSourceViewer(viewer, field), "getTextWidget"); //$NON-NLS-1$
        return widget instanceof StyledText text && !text.isDisposed();
    }

    private static final class GuardedSwapListener implements IPropertyChangeListener
    {
        private final ContentMergeViewer viewer;
        private final IPropertyChangeListener delegate;

        private GuardedSwapListener(ContentMergeViewer viewer, IPropertyChangeListener delegate)
        {
            this.viewer = viewer;
            this.delegate = delegate;
        }

        @Override
        public void propertyChange(PropertyChangeEvent event)
        {
            if (ComparePreferencePage.SWAPPED.equals(event.getProperty()) && !canApplySwap(viewer))
            {
                if (Global.invoke(viewer, "getCompareConfiguration") instanceof CompareConfiguration config) //$NON-NLS-1$
                    config.setProperty(CompareConfiguration.MIRRORED, event.getNewValue());
                return;
            }
            delegate.propertyChange(event);
        }
    }

    /**
     * Метки на линейке и заливка блоков {@code TextMergeViewer} берутся из палитр
     * {@code additionPalette}/{@code deletionPalette}. Штатный {@code getColorPalette()} в
     * незеркальном режиме отдаёт {@code additionPalette} для блока справа и {@code deletionPalette}
     * для блока слева; в зеркальном — наоборот. Поэтому для схемы «слева удаление / справа
     * добавление» палитры меняются местами только при {@code mirrored == false}.
     */
    private static void applySideAlignedTextPalette(TextMergeViewer viewer, boolean mirrored)
    {
        if (viewer == null)
            return;
        Control control = viewer.getControl();
        if (control == null || control.isDisposed())
            return;

        Object addition = Global.getField(viewer, ADDITION_PALETTE_FIELD);
        Object deletion = Global.getField(viewer, DELETION_PALETTE_FIELD);
        if (addition == null || deletion == null)
            return;

        Object[] original = control.getData(PALETTE_MARKER_KEY) instanceof Object[] saved ? saved : null;
        if (original == null || (addition != original[0] && addition != original[1])
            || (deletion != original[0] && deletion != original[1]))
        {
            // Палитры создал/пересоздал updateColors — запоминаем исходную пару заново.
            original = new Object[] { addition, deletion };
            control.setData(PALETTE_MARKER_KEY, original);
        }
        Object targetAddition = mirrored ? original[0] : original[1];
        Object targetDeletion = mirrored ? original[1] : original[0];
        boolean changed = addition != targetAddition || deletion != targetDeletion;
        if (changed)
        {
            Global.setField(viewer, ADDITION_PALETTE_FIELD, targetAddition);
            Global.setField(viewer, DELETION_PALETTE_FIELD, targetDeletion);
        }

        StyledText leftText = MergeViewerReflection.extractStyledText(viewer, "fLeft"); //$NON-NLS-1$
        StyledText rightText = MergeViewerReflection.extractStyledText(viewer, "fRight"); //$NON-NLS-1$
        if (leftText == null || leftText.isDisposed() || rightText == null || rightText.isDisposed())
            return;
        viewer.invalidateTextPresentation();
        Global.invokeVoid(viewer, "invalidateLines"); //$NON-NLS-1$
        Global.invokeVoid(viewer, "refreshBirdsEyeView"); //$NON-NLS-1$
        leftText.redraw();
        rightText.redraw();
    }

    private static void scheduleMirrorApplies(Control panelControl, Runnable applyNow)
    {
        Display display = panelControl.getDisplay();
        if (display == null || display.isDisposed())
            return;
        for (int delayMs : MIRROR_APPLY_DELAYS_MS)
        {
            int delay = delayMs;
            Runnable tick = () ->
            {
                if (panelControl.isDisposed())
                    return;
                applyNow.run();
            };
            if (delay <= 0)
                display.asyncExec(tick);
            else
                display.timerExec(delay, tick);
        }
    }

    private static void hookStyledText(StyledText styledText, CompareCurrentLinesPanel panel,
        StyledText leftText, StyledText rightText)
    {
        if (styledText == null || styledText.isDisposed())
            return;
        if (Boolean.TRUE.equals(styledText.getData(HOOK_MARKER_KEY)))
            return;
        styledText.setData(HOOK_MARKER_KEY, Boolean.TRUE);

        styledText.addCaretListener(e -> sync(styledText, panel, leftText, rightText, false));
        styledText.addListener(SWT.Modify, e -> sync(styledText, panel, leftText, rightText, false));
        styledText.addListener(SWT.MouseUp, e ->
        {
            if (e.button == 1)
                sync(styledText, panel, leftText, rightText, true);
        });
    }

    /**
     * Обновляет обе панели «Текущая строка» одновременно: строка стороны, где сдвинулась
     * каретка ({@code source}), и сопоставленная ей строка другой стороны (через
     * {@link CompareLineRangeMatcher} по всему тексту); если строка не сопоставлена —
     * другая сторона показывает пустоту.
     *
     * @param revealOthers при клике — поставить ту же сопоставленную строку текущей
     *                     в соседнем поле текста (каретка источника и фокус не меняются)
     */
    private static void sync(StyledText source, CompareCurrentLinesPanel panel,
        StyledText leftText, StyledText rightText, boolean revealOthers)
    {
        if (CompareLineRangeMatcher.isActivating())
            return;
        if (leftText == null || leftText.isDisposed() || rightText == null || rightText.isDisposed())
            return;

        try
        {
            boolean sourceIsLeft = source == leftText;
            StyledText otherText = sourceIsLeft ? rightText : leftText;

            int sourceLine = CompareLineRangeMatcher.lineAtCaret(source);
            String sourceLineText = CompareLineRangeMatcher.lineOrEmpty(source, sourceLine);

            int matchedOtherLine = CompareLineRangeMatcher.findMatchedLine(source, sourceLine, otherText);
            String otherLineText = matchedOtherLine >= 0
                ? CompareLineRangeMatcher.lineOrEmpty(otherText, matchedOtherLine)
                : null;

            String leftLineText = sourceIsLeft ? sourceLineText : otherLineText;
            String rightLineText = sourceIsLeft ? otherLineText : sourceLineText;

            if (leftLineText == null || rightLineText == null)
            {
                panel.renderPlain(0, leftLineText);
                panel.renderPlain(1, rightLineText);
                panel.resetScroll();
                return;
            }

            CompareCurrentLineDiff.AlignedResult aligned = panel.renderPair(0, 1, leftLineText, rightLineText);
            panel.scrollToFirstDifference(panel.getRow(1), aligned.rightTypes);
            if (revealOthers && matchedOtherLine >= 0)
                CompareLineRangeMatcher.revealMatchedLine(source, otherText, matchedOtherLine);
        }
        catch (Exception e)
        {
            // Виджет мог измениться во время пересчёта (см. CompareLineRangeMatcher.findMatchedLine) — не крашим UI.
        }
    }
}
