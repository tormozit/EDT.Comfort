package tormozit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.TextLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.*;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;

public final class ToastNotification
{
    // =======================================================================
    // НАСТРОЙКИ АНИМАЦИИ И ВНЕШНЕГО ВИДА
    // =======================================================================
    private static final int SLIDE_IN_DURATION_MS = 500;
    private static final int FADE_OUT_DURATION_MS = 2000;
    private static final int ANIMATION_STEP_MS    = 30;
    /** Интервал опроса курсора для липкого тоста без наведения (∞ → отсчёт). */
    private static final int CURSOR_POLL_MS       = 500;
    /** Стандартное время показа до начала затухания. */
    private static final int DEFAULT_DURATION_MS  = 4000;

    private static final int WIDTH          = 400;
    private static final int PADDING        = 10;
    private static final int GAP_BETWEEN    = 2;  // зазор между тостами
    private static final int EDGE_GAP       = 2;  // отступ от правого края и от таскбара
    private static final int MIN_TOP_MARGIN = 10; // запас от верха экрана до начала нового слоя

    /** Единая дельта размера шрифта относительно системного (pt). 0 = без изменений. */
    private static final int FONT_SIZE_DELTA = 1;

    private static final int MAX_MESSAGE_LINES = 3;
    private static final String ELLIPSIS = "..."; //$NON-NLS-1$
    private static final String COUNTDOWN_INFINITY = "∞";
    private static final int BLOCKING_MODAL = SWT.APPLICATION_MODAL | SWT.SYSTEM_MODAL;

    // =======================================================================
    // РЕЕСТР АКТИВНЫХ ТОСТОВ (читается/пишется только из display-потока)
    // =======================================================================
    private static final List<ToastEntry> activeToasts = new CopyOnWriteArrayList<>();
    private static boolean modalAdoptFilterInstalled;
    private static boolean adoptingToasts;

    private static final class ToastEntry
    {
        final Shell shell;
        final int   y;
        final int   height;
        final String title;
        final String message;
        final int durationMs;
        final Runnable action;
        final String actionLabel;
        final boolean fullMessage;
        /** Липкий тост (∞): автоскрытие только после наведения на сам тост. */
        final boolean stickyUntilToastHover;

        ToastEntry(Shell s, int y, int h, String title, String message, int durationMs,
            Runnable action, String actionLabel, boolean stickyUntilToastHover, boolean fullMessage)
        {
            shell = s;
            this.y = y;
            height = h;
            this.title = title;
            this.message = message;
            this.durationMs = durationMs;
            this.action = action;
            this.actionLabel = actionLabel;
            this.stickyUntilToastHover = stickyUntilToastHover;
            this.fullMessage = fullMessage;
        }
    }

    private ToastNotification() {}

    // =======================================================================
    // ПУБЛИЧНЫЙ API
    // =======================================================================

    public static Shell show(String title, String message)
    {
        return show(title, message, DEFAULT_DURATION_MS, null, null);
    }

    /** Показывает ограниченный вызывающим кодом список целиком в теле уведомления. */
    public static Shell showFullMessage(String title, String message)
    {
        return show(title, message, DEFAULT_DURATION_MS, null, null, null, false, false, true);
    }

    public static Shell show(String title, String message, int durationMs)
    {
        return show(title, message, durationMs, null, null);
    }
    
    public static Shell show(String title, String message, int durationMs, Runnable action)
    {
        return show(title, message, durationMs, action,
            action != null ? "Выполнить" : null); //$NON-NLS-1$
    }

    /**
     * Показывает всплывающее уведомление.
     * <p>Тосты стекуются снизу вверх (от верхней границы таскбара).
     * Новый тост выезжает снизу вверх в свою ячейку, не перекрывая таскбар
     * и тосты текущего слоя. При нехватке места начинается новый слой —
     * тосты снова идут от таскбара, перекрывая тосты предыдущего слоя.
     *
     * @param title       заголовок (null = не отображать)
     * @param message     основной текст
     * @param durationMs  время показа в мс до начала затухания;
     *                    {@code <= 0} — «липкий» тост (∞ слева от крестика): автоскрытие
     *                    после первого движения указателя (или наведения на тост для
     *                    {@link #showStickyUntilToastHover}); при старте отсчёта — стандартное
     *                    время; наведение на тост сбрасывает таймер; после ухода — затухание
     * @param actionLabel текст гиперссылки «Выполнить» (null = не отображать)
     * @param action      действие при клике на гиперссылку; произвольные параметры
     *                    передаются через замыкание лямбды (null = не отображать)
     */
    public static Shell show(String title, String message, int durationMs, Runnable action, String actionLabel)
    {
        return show(title, message, durationMs, action, actionLabel, null, false, false);
    }

    /**
     * Липкий тост ({@code durationMs <= 0}): автоскрытие только после наведения
     * указателя на само уведомление (для сообщений об ошибках).
     */
    public static Shell showStickyUntilToastHover(String title, String message, Runnable action,
        String actionLabel)
    {
        return show(title, message, 0, action, actionLabel, null, false, true);
    }

    /**
     * @param inputParentShell явный владелец; {@code null} — текущее APPLICATION/SYSTEM_MODAL
     *        окно (не workbench). Нужен именно потомок модалки: иначе SWT
     *        {@code Shell.WM_NCHITTEST} даёт {@code HTNOWHERE} и клик не доходит до SWT.
     */
    public static Shell show(String title, String message, int durationMs, Runnable action,
        String actionLabel, Shell inputParentShell)
    {
        return show(title, message, durationMs, action, actionLabel, inputParentShell, false, false);
    }

    private static Shell show(String title, String message, int durationMs, Runnable action,
        String actionLabel, Shell inputParentShell, boolean skipSlide)
    {
        return show(title, message, durationMs, action, actionLabel, inputParentShell, skipSlide,
            false);
    }

    private static Shell show(String title, String message, int durationMs, Runnable action,
        String actionLabel, Shell inputParentShell, boolean skipSlide,
        boolean stickyUntilToastHover)
    {
        return show(title, message, durationMs, action, actionLabel, inputParentShell, skipSlide,
            stickyUntilToastHover, false);
    }

    private static Shell show(String title, String message, int durationMs, Runnable action,
        String actionLabel, Shell inputParentShell, boolean skipSlide,
        boolean stickyUntilToastHover, boolean fullMessage)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) return null;
        Shell[] holder = new Shell[1];
        if (!skipSlide)
            logNotification(title, message);

        display.syncExec(() ->
        {
            ensureModalAdoptFilter(display);
            Shell parent = inputParentShell;
            if (parent == null || parent.isDisposed())
                parent = findBlockingModal(display);
            boolean inputChild = parent != null && !parent.isDisposed();
            Shell shell = inputChild
                ? new Shell(parent, SWT.NO_TRIM | SWT.ON_TOP | SWT.NO_FOCUS)
                : new Shell(display, SWT.NO_TRIM | SWT.ON_TOP | SWT.NO_FOCUS);
            holder[0] = shell;
            if (inputChild)
            {
                // Владелец бывает коротким окном хода операции («Состояние» при «Применить»):
                // его закрытие уничтожает и тост, поэтому живой тост показываем заново.
                Shell owner = parent;
                Listener ownerClosed = e ->
                {
                    if (!shell.isDisposed())
                        display.asyncExec(() -> show(title, message, durationMs, action, actionLabel, null, true,
                            stickyUntilToastHover, fullMessage));
                };
                owner.addListener(SWT.Dispose, ownerClosed);
                shell.addDisposeListener(e ->
                {
                    if (!owner.isDisposed())
                        owner.removeListener(SWT.Dispose, ownerClosed);
                });
            }

            Color bgColor     = display.getSystemColor(SWT.COLOR_INFO_BACKGROUND);
            Color fgColor     = display.getSystemColor(SWT.COLOR_INFO_FOREGROUND);
            Color borderColor = new Color(display, 192, 192, 192);
            shell.addDisposeListener(e -> borderColor.dispose());

            GridLayout layout      = new GridLayout(1, false);
            layout.marginWidth     = PADDING;
            layout.marginHeight    = PADDING;
            layout.verticalSpacing = 0;
            shell.setLayout(layout);
            shell.setBackground(bgColor);

            // --- Клик по фону → копируемый диалог ---
            // Определяем заранее — нужен при создании виджетов
            Listener clickListener = e ->
            {
                if (!shell.isDisposed())
                {
                    shell.dispose();
                    display.asyncExec(() -> openCopyableDialog(title, message, action, actionLabel));
                }
            };

            // --- Заголовок + отсчёт слева от × ---
            Label countdownLbl;
            Composite header = new Composite(shell, SWT.NONE);
            {
                boolean sticky = durationMs <= 0;
                GridLayout hl    = new GridLayout(3, false);
                hl.marginWidth   = 0;
                hl.marginHeight  = 0;
                hl.verticalSpacing = 0;
                hl.horizontalSpacing = 4;
                header.setLayout(hl);
                header.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
                header.setBackground(bgColor);
                header.addListener(SWT.MouseDown, clickListener);

                if (title != null && !title.isEmpty())
                {
                    Label titleLbl = new Label(header, SWT.WRAP);
                    titleLbl.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
                    titleLbl.setText(title);
                    titleLbl.setBackground(bgColor);
                    titleLbl.setForeground(fgColor);
                    titleLbl.setFont(makeBoldFont(titleLbl, display));
                    titleLbl.addListener(SWT.MouseDown, clickListener);
                }
                else
                {
                    new Label(header, SWT.NONE).setLayoutData(
                        new GridData(SWT.FILL, SWT.CENTER, true, false));
                }

                Color mutedColor = mixColors(display, fgColor, bgColor, 40);
                shell.addDisposeListener(e -> mutedColor.dispose());
                countdownLbl = new Label(header, SWT.RIGHT);
                countdownLbl.setBackground(bgColor);
                countdownLbl.setForeground(mutedColor);
                countdownLbl.setFont(makeCountdownFont(countdownLbl, display));
                countdownLbl.setText(sticky
                    ? COUNTDOWN_INFINITY
                    : Integer.toString((durationMs + 999) / 1000));
                GridData cd = new GridData(SWT.RIGHT, SWT.CENTER, false, false);
                GC gc = new GC(countdownLbl);
                try
                {
                    cd.widthHint = Math.max(
                        gc.stringExtent(COUNTDOWN_INFINITY).x,
                        gc.stringExtent("99").x);
                }
                finally
                {
                    gc.dispose();
                }
                countdownLbl.setLayoutData(cd);
                countdownLbl.addListener(SWT.MouseDown, clickListener);

                ToolBar toolBar = new ToolBar(header, SWT.FLAT | SWT.RIGHT);
                toolBar.setBackground(shell.getBackground());
                toolBar.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

                ToolItem closeItem = new ToolItem(toolBar, SWT.PUSH);
                closeItem.setText("✕");
                closeItem.addListener(SWT.Selection, e ->
                { if (!shell.isDisposed()) shell.dispose(); });
            }

            // --- Сообщение (в тосте — не более MAX_MESSAGE_LINES строк) ---
            if (message != null && !message.isEmpty())
            {
                Label msgLbl = new Label(shell, SWT.WRAP);
                GridData gd  = new GridData(SWT.FILL, SWT.TOP, true, false);
                int textWidth = WIDTH - 2 * PADDING;
                gd.widthHint = textWidth;
                msgLbl.setLayoutData(gd);
                msgLbl.setBackground(bgColor);
                msgLbl.setForeground(fgColor);
                msgLbl.setFont(makeRegularFont(msgLbl, display));
                msgLbl.setText(fullMessage ? message : truncateToMaxLines(message, msgLbl.getFont(), textWidth, display));
                msgLbl.addListener(SWT.MouseDown, clickListener);
            }

            // --- Гиперссылка «Выполнить» (опционально) ---
            if (actionLabel != null && !actionLabel.isEmpty() && action != null)
            {
                Link actionLink = new Link(shell, SWT.NONE);
                actionLink.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, true, false));
                actionLink.setText("<a>" + actionLabel + "</a>"); //$NON-NLS-1$ //$NON-NLS-2$
                actionLink.setBackground(bgColor);
                actionLink.addListener(SWT.Selection, e ->
                {
                    if (!shell.isDisposed()) shell.dispose();
                    display.asyncExec(action::run);
                });
            }

            // --- Рамка (рисуется поверх содержимого) ---
            shell.addPaintListener(e ->
            {
                Point sz = shell.getSize();
                e.gc.setForeground(borderColor);
                e.gc.setLineWidth(1);
                e.gc.drawRectangle(0, 0, sz.x - 1, sz.y - 1);
            });

            shell.pack();
            Point size = shell.getSize();
            if (size.x < WIDTH) shell.setSize(WIDTH, size.y);
            final Point finalSize = shell.getSize();

            // --- Вычисляем позицию с учётом уже активных тостов ---
            Rectangle ca = display.getPrimaryMonitor().getClientArea();
            int targetX  = ca.x + ca.width  - finalSize.x - EDGE_GAP;
            int targetY  = findSlotTopY(ca, finalSize.y);

            // Регистрируем ДО показа, чтобы следующие тосты учитывали нашу позицию
            ToastEntry entry = new ToastEntry(shell, targetY, finalSize.y,
                title, message, durationMs, action, actionLabel, stickyUntilToastHover, fullMessage);
            activeToasts.add(entry);
            shell.addDisposeListener(e -> activeToasts.remove(entry));

            if (skipSlide)
            {
                applyToastLocation(shell, targetX, targetY);
                shell.setAlpha(255);
                shell.setVisible(true);
            }
            else
            {
                int startY = targetY + finalSize.y;
                applyToastLocation(shell, targetX, startY);
                shell.setAlpha(0);
                shell.setVisible(true);
                int slideSteps = Math.max(1, SLIDE_IN_DURATION_MS / ANIMATION_STEP_MS);
                for (int i = 0; i <= slideSteps; i++)
                {
                    final int step = i;
                    display.timerExec(step * ANIMATION_STEP_MS, () ->
                    {
                        if (!shell.isDisposed())
                        {
                            int y = startY + (targetY - startY) * step / slideSteps;
                            applyToastLocation(shell, targetX, y);
                            shell.setAlpha(255 * step / slideSteps);
                        }
                    });
                }
            }
            WinWindowActivator.ensureToastClickable(shell);
            installAutoHide(display, shell, durationMs, skipSlide, countdownLbl,
                stickyUntilToastHover);
        });

        return holder[0];
    }

    public static void close(Shell shell)
    {
        if (shell == null) return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) return;
        if (display.getThread() == Thread.currentThread())
        {
            if (!shell.isDisposed()) shell.dispose();
        }
        else
        {
            display.asyncExec(() -> { if (!shell.isDisposed()) shell.dispose(); });
        }
    }

    /** Закрыть все активные тосты (preShutdown). Вызывать с UI-потока. */
    public static void closeAllActive()
    {
        for (ToastEntry entry : activeToasts)
        {
            if (entry == null || entry.shell == null)
                continue;
            if (!entry.shell.isDisposed())
                entry.shell.dispose();
        }
        activeToasts.clear();
    }

    /**
     * Автоскрытие: при {@code durationMs > 0} — сразу; при {@code <= 0} — после
     * первого движения указателя (или наведения на тост, если
     * {@code stickyUntilToastHover}) знак ∞ сменяется секундами; наведение на тост
     * сбрасывает таймер; после ухода указателя с тоста — затухание.
     */
    private static void installAutoHide(Display display, Shell shell, int durationMs,
        boolean skipSlide, Label countdownLbl, boolean stickyUntilToastHover)
    {
        final int hideDurationMs = durationMs > 0 ? durationMs : DEFAULT_DURATION_MS;
        final boolean[] stickyUntilHover = { durationMs <= 0 };
        final boolean dismissOnAnyMouseMove = durationMs <= 0 && !stickyUntilToastHover;
        final boolean[] armed = { false };
        final boolean[] everHovered = { false };
        final boolean[] isHovered = { false };
        final boolean[] isFading = { false };
        final boolean[] loopStarted = { false };
        final int[] currentAlpha = { 255 };
        final int[] remainingMs = { hideDurationMs };

        // Временная диагностика: события наведения могут расходиться с положением указателя.
        // Пишем жизненный цикл, события и коррекции состояния.
        final String diagnosticId = Integer.toHexString(System.identityHashCode(shell));
        final long diagnosticStarted = System.nanoTime();
        final boolean[] hoverMismatchLogged = { false };
        Global.tempLog("toast-hover", "install id=" + diagnosticId
            + " durationMs=" + durationMs + " skipSlide=" + skipSlide
            + " stickyUntilToastHover=" + stickyUntilToastHover
            + " bounds=" + shell.getBounds() + " cursor=" + display.getCursorLocation());
        shell.addDisposeListener(e -> Global.tempLog("toast-hover", "dispose id=" + diagnosticId
            + " ageMs=" + (System.nanoTime() - diagnosticStarted) / 1_000_000
            + " hovered=" + isHovered[0] + " remainingMs=" + remainingMs[0]
            + " loopStarted=" + loopStarted[0] + " mismatch=" + hoverMismatchLogged[0]));

        Runnable switchStickyToTimed = () ->
        {
            if (!stickyUntilHover[0])
                return;
            stickyUntilHover[0] = false;
            remainingMs[0] = hideDurationMs;
            refreshCountdown(countdownLbl, false, remainingMs[0]);
        };

        Runnable[] loop = new Runnable[1];
        loop[0] = () ->
        {
            if (shell.isDisposed())
                return;

            Point cursor = display.getCursorLocation();
            Rectangle bounds = shell.getBounds();
            boolean pointerInside = bounds.contains(cursor);
            if (isHovered[0] && !pointerInside)
            {
                hoverMismatchLogged[0] = true;
                Global.tempLog("toast-hover", "hover-outside id=" + diagnosticId
                    + " ageMs=" + (System.nanoTime() - diagnosticStarted) / 1_000_000
                    + " hovered=" + isHovered[0] + " remainingMs=" + remainingMs[0]
                    + " bounds=" + bounds + " cursor=" + cursor);
                isHovered[0] = false;
            }
            if (pointerInside)
            {
                everHovered[0] = true;
                switchStickyToTimed.run();
                if (isFading[0] || currentAlpha[0] < 255)
                {
                    shell.setAlpha(255);
                    currentAlpha[0] = 255;
                    isFading[0] = false;
                }
                remainingMs[0] = hideDurationMs;
                refreshCountdown(countdownLbl, false, remainingMs[0]);
                display.timerExec(100, loop[0]);
                return;
            }

            if (stickyUntilHover[0])
            {
                refreshCountdown(countdownLbl, true, 0);
                display.timerExec(100, loop[0]);
                return;
            }

            if (remainingMs[0] > 0)
            {
                remainingMs[0] -= 100;
                refreshCountdown(countdownLbl, false, remainingMs[0]);
                display.timerExec(100, loop[0]);
            }
            else
            {
                refreshCountdown(countdownLbl, false, 0);
                isFading[0] = true;
                int decrement = Math.max(1, 255 * ANIMATION_STEP_MS / FADE_OUT_DURATION_MS);
                currentAlpha[0] = Math.max(0, currentAlpha[0] - decrement);
                shell.setAlpha(currentAlpha[0]);
                if (currentAlpha[0] > 0)
                    display.timerExec(ANIMATION_STEP_MS, loop[0]);
                else
                    shell.dispose();
            }
        };

        final boolean[] cursorPollEnabled = { false };
        Runnable stopCursorPoll = () -> cursorPollEnabled[0] = false;
        shell.addDisposeListener(e -> stopCursorPoll.run());

        Runnable startTimedHide = () ->
        {
            if (shell.isDisposed() || loopStarted[0])
                return;
            stopCursorPoll.run();
            everHovered[0] = true;
            switchStickyToTimed.run();
            loopStarted[0] = true;
            display.timerExec(100, loop[0]);
        };

        Listener hoverListener = e ->
        {
            if (shell.isDisposed())
                return;
            Point cursor = display.getCursorLocation();
            Rectangle bounds = shell.getBounds();
            boolean pointerInside = bounds.contains(cursor);
            Global.tempLog("toast-hover", "event id=" + diagnosticId
                + " ageMs=" + (System.nanoTime() - diagnosticStarted) / 1_000_000
                + " type=" + (e.type == SWT.MouseEnter ? "enter" : "exit")
                + " widget=" + e.widget.getClass().getSimpleName()
                + " hoveredBefore=" + isHovered[0]
                + " bounds=" + bounds + " cursor=" + cursor + " pointerInside=" + pointerInside);
            isHovered[0] = pointerInside;
            if (e.type == SWT.MouseEnter && pointerInside && (!stickyUntilToastHover || armed[0]))
                startTimedHide.run();
        };
        addHoverListeners(shell, hoverListener);

        int startDelay = skipSlide ? 50 : SLIDE_IN_DURATION_MS + 50;
        if (!stickyUntilHover[0])
        {
            loopStarted[0] = true;
            display.timerExec(startDelay, loop[0]);
            return;
        }
        if (dismissOnAnyMouseMove)
        {
            // Display.addFilter(MouseMove) не видит движения, когда EDT без фокуса ОС
            // (типичный случай «липкого» тоста). Сверяем экранные координаты курсора.
            display.timerExec(startDelay, () ->
            {
                if (shell.isDisposed())
                    return;
                final Point[] lastCursor = { display.getCursorLocation() };
                Runnable[] pollCursor = new Runnable[1];
                pollCursor[0] = () ->
                {
                    if (!cursorPollEnabled[0] || shell.isDisposed() || loopStarted[0])
                        return;
                    Point cur = display.getCursorLocation();
                    if (cur.x != lastCursor[0].x || cur.y != lastCursor[0].y)
                    {
                        startTimedHide.run();
                        return;
                    }
                    display.timerExec(CURSOR_POLL_MS, pollCursor[0]);
                };
                cursorPollEnabled[0] = true;
                display.timerExec(CURSOR_POLL_MS, pollCursor[0]);
            });
            return;
        }
        display.timerExec(startDelay, () ->
        {
            if (shell.isDisposed())
                return;
            armed[0] = true;
            if (!shell.getBounds().contains(display.getCursorLocation()))
                return;
            isHovered[0] = true;
            startTimedHide.run();
        });
    }

    private static void addHoverListeners(Control control, Listener listener)
    {
        control.addListener(SWT.MouseEnter, listener);
        control.addListener(SWT.MouseExit, listener);
        if (control instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
                addHoverListeners(child, listener);
        }
    }

    /** Едва заметный отсчёт слева от крестика: ∞ пока тост бесконечный, иначе секунды. */
    private static void refreshCountdown(Label label, boolean infinite, int remainingMs)
    {
        if (label == null || label.isDisposed())
            return;
        String text;
        if (infinite)
            text = COUNTDOWN_INFINITY;
        else if (remainingMs > 0)
            text = Integer.toString((remainingMs + 999) / 1000);
        else
            text = "";
        if (!text.equals(label.getText()))
            label.setText(text);
    }

    private static Color mixColors(Display display, Color fg, Color bg, int fgPercent)
    {
        int bgPercent = 100 - fgPercent;
        return new Color(display,
            (fg.getRed() * fgPercent + bg.getRed() * bgPercent) / 100,
            (fg.getGreen() * fgPercent + bg.getGreen() * bgPercent) / 100,
            (fg.getBlue() * fgPercent + bg.getBlue() * bgPercent) / 100);
    }

    private static void logNotification(String title, String message)
    {
        String text = formatNotificationText(title, message);
        if (!text.isBlank())
            Global.log("Уведомление", text); //$NON-NLS-1$
    }

    private static String formatNotificationText(String title, String message)
    {
        boolean hasTitle = title != null && !title.isEmpty();
        boolean hasMessage = message != null && !message.isEmpty();
        if (hasTitle && hasMessage)
            return title + ": " + message; //$NON-NLS-1$
        if (hasTitle)
            return title;
        if (hasMessage)
            return message;
        return ""; //$NON-NLS-1$
    }

    /**
     * SWT {@code APPLICATION_MODAL} делает {@code Shell.WM_NCHITTEST=HTNOWHERE}
     * для любого окна, которое не потомок модалки. Пересоздаём тост как owned-окно
     * модалки и включаем HWND через {@link WinWindowActivator#ensureToastClickable}.
     */
    private static void ensureModalAdoptFilter(Display display)
    {
        if (modalAdoptFilterInstalled || display == null || display.isDisposed())
            return;
        modalAdoptFilterInstalled = true;
        display.addFilter(SWT.Show, e ->
        {
            if (!(e.widget instanceof Shell modal) || !isBlockingModal(modal))
                return;
            display.asyncExec(() -> adoptActiveToasts(modal));
        });
    }

    private static void adoptActiveToasts(Shell modal)
    {
        if (adoptingToasts || modal == null || modal.isDisposed() || !isBlockingModal(modal))
            return;
        if (!modal.getVisible())
            return;
        List<ToastEntry> toAdopt = new ArrayList<>();
        for (ToastEntry entry : activeToasts)
        {
            if (entry.shell == null || entry.shell.isDisposed())
                continue;
            if (isOwnedBy(entry.shell, modal))
            {
                WinWindowActivator.ensureToastClickable(entry.shell);
                continue;
            }
            toAdopt.add(entry);
        }
        if (toAdopt.isEmpty())
            return;
        adoptingToasts = true;
        try
        {
            List<ToastEntry> recipes = new ArrayList<>(toAdopt);
            for (ToastEntry entry : toAdopt)
            {
                if (!entry.shell.isDisposed())
                    entry.shell.dispose();
            }
            for (ToastEntry entry : recipes)
            {
                show(entry.title, entry.message, entry.durationMs, entry.action,
                    entry.actionLabel, modal, true, entry.stickyUntilToastHover, entry.fullMessage);
            }
        }
        finally
        {
            adoptingToasts = false;
        }
    }

    private static boolean isBlockingModal(Shell shell)
    {
        return shell != null && !shell.isDisposed()
            && (shell.getStyle() & BLOCKING_MODAL) != 0;
    }

    private static Shell findBlockingModal(Display display)
    {
        Shell active = display.getActiveShell();
        if (isBlockingModal(active) && active.getVisible())
            return active;
        Shell best = null;
        int bestDepth = -1;
        for (Shell shell : display.getShells())
        {
            if (!isBlockingModal(shell) || !shell.getVisible())
                continue;
            int depth = ownershipDepth(shell);
            if (depth >= bestDepth)
            {
                bestDepth = depth;
                best = shell;
            }
        }
        return best;
    }

    private static int ownershipDepth(Shell shell)
    {
        int depth = 0;
        Control current = shell.getParent();
        while (current != null)
        {
            depth++;
            current = current.getParent();
        }
        return depth;
    }

    private static boolean isOwnedBy(Shell shell, Shell ancestor)
    {
        Control current = shell;
        while (current != null)
        {
            if (current == ancestor)
                return true;
            current = current.getParent();
        }
        return false;
    }

    // =======================================================================
    // АЛГОРИТМ РАЗМЕЩЕНИЯ: стек снизу вверх, при переполнении — новый слой
    // =======================================================================

    private static int findSlotTopY(Rectangle clientArea, int toastHeight)
    {
        int clientBottom = clientArea.y + clientArea.height - EDGE_GAP;
        int minTopY      = clientArea.y + MIN_TOP_MARGIN;

        List<int[]> slots = activeToasts.stream()
            .filter(e -> !e.shell.isDisposed())
            .map(e -> new int[]{ e.y, e.y + e.height })
            .sorted(Comparator.<int[], Integer>comparing(s -> s[1]).reversed())
            .collect(Collectors.toList());

        int candidateBottom = clientBottom;

        for (int[] slot : slots)
        {
            if (candidateBottom - toastHeight < slot[1] + GAP_BETWEEN)
                candidateBottom = slot[0] - GAP_BETWEEN;
        }

        int candidateTop = candidateBottom - toastHeight;

        if (candidateTop < minTopY)
            candidateTop = clientBottom - toastHeight;

        return candidateTop;
    }

    /**
     * Координаты всегда экранные — {@link Shell} даже с родительским shell остаётся
     * отдельным окном (owned, не child-контрол). Пересчёт относительно родителя сдвигал
     * тост на позицию модального окна — тост уезжал в середину экрана.
     */
    private static void applyToastLocation(Shell shell, int screenX, int screenY)
    {
        shell.setLocation(screenX, screenY);
    }

    // =======================================================================
    // ОБРЕЗКА ТЕКСТА СООБЩЕНИЯ
    // =======================================================================

    private static String truncateToMaxLines(String text, Font font, int width, Display display)
    {
        if (text == null || text.isEmpty())
            return text;

        TextLayout layout = new TextLayout(display);
        try
        {
            layout.setFont(font);
            layout.setText(text);
            layout.setWidth(width);

            if (layout.getLineCount() <= MAX_MESSAGE_LINES)
                return text;

            int lo = 0;
            int hi = text.length();
            String best = ELLIPSIS;

            while (lo <= hi)
            {
                int mid = (lo + hi) / 2;
                String candidate = text.substring(0, mid).stripTrailing() + ELLIPSIS;
                layout.setText(candidate);
                if (layout.getLineCount() <= MAX_MESSAGE_LINES)
                {
                    best = candidate;
                    lo = mid + 1;
                }
                else
                {
                    hi = mid - 1;
                }
            }
            return best;
        }
        finally
        {
            layout.dispose();
        }
    }

    // =======================================================================
    // ШРИФТЫ
    // =======================================================================

    private static Font makeBoldFont(Control control, Display display)
    {
        FontData[] fd = control.getFont().getFontData();
        fd[0].setStyle(SWT.BOLD);
        fd[0].setHeight(fd[0].getHeight() + FONT_SIZE_DELTA);
        Font f = new Font(display, fd);
        control.addDisposeListener(e -> f.dispose());
        return f;
    }

    private static Font makeRegularFont(Control control, Display display)
    {
        FontData[] fd = control.getFont().getFontData();
        fd[0].setHeight(fd[0].getHeight() + FONT_SIZE_DELTA);
        Font f = new Font(display, fd);
        control.addDisposeListener(e -> f.dispose());
        return f;
    }

    private static Font makeCountdownFont(Control control, Display display)
    {
        FontData[] fd = control.getFont().getFontData();
        fd[0].setHeight(Math.max(6, fd[0].getHeight() - 1));
        Font f = new Font(display, fd);
        control.addDisposeListener(e -> f.dispose());
        return f;
    }

    // =======================================================================
    // ДИАЛОГ ПРОСМОТРА ТЕКСТА УВЕДОМЛЕНИЯ (открывается по клику на тост)
    // =======================================================================

    private static void openCopyableDialog(String title, String message, Runnable action, String actionLabel)
    {
        Display display = Display.getDefault();
        Shell dialog = new Shell(display, SWT.DIALOG_TRIM | SWT.RESIZE | SWT.APPLICATION_MODAL);
        dialog.setText(Global.withPluginWindowTitle(title != null && !title.isEmpty() ? title : "Текст уведомления")); //$NON-NLS-1$
        dialog.setLayout(new GridLayout(1, false));

        // SWT.WRAP вместо SWT.H_SCROLL — текст переносится по словам,
        // горизонтальная полоса прокрутки не нужна.
        Text textWidget = new Text(dialog,
            SWT.MULTI | SWT.READ_ONLY | SWT.BORDER | SWT.V_SCROLL | SWT.WRAP);
        textWidget.setText(message != null ? message : ""); //$NON-NLS-1$
        GridData gd   = new GridData(SWT.FILL, SWT.FILL, true, true);
        gd.widthHint  = 480;
        gd.heightHint = 220;
        textWidget.setLayoutData(gd);
        wireTextCopy(textWidget);

        if (actionLabel != null && !actionLabel.isEmpty() && action != null)
        {
            Link actionLink = new Link(dialog, SWT.NONE);
            actionLink.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, true, false));
            actionLink.setText("<a>" + actionLabel + "</a>"); //$NON-NLS-1$ //$NON-NLS-2$
            actionLink.addListener(SWT.Selection, e ->
            {
                if (!dialog.isDisposed())
                    dialog.dispose();
                display.asyncExec(action::run);
            });
        }

        Button btnClose = new Button(dialog, SWT.PUSH);
        btnClose.setText("Закрыть"); //$NON-NLS-1$
        btnClose.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));
        btnClose.addListener(SWT.Selection, e -> dialog.dispose());

        dialog.pack();
        Rectangle screen = display.getPrimaryMonitor().getBounds();
        Rectangle db     = dialog.getBounds();
        dialog.setLocation(screen.x + (screen.width  - db.width)  / 2,
                           screen.y + (screen.height - db.height) / 2);
        dialog.open();
    }

    /** Text, для которого сейчас нужно перехватывать команду Copy (см. {@link #wireTextCopy}). */
    private static volatile Text copyTargetText;
    private static boolean copyExecutionListenerInstalled;

    /**
     * Ctrl+C в READ_ONLY {@link Text} на Windows не порождает {@code SWT.KeyDown} —
     * тот же архитектурный потолок, что и для {@code KeyBindingToastHook}/Ctrl+Shift+F и
     * {@code PreferenceSearchFilterAugmenter.wireTreeCopy}: нативная Win32-трансляция
     * акселератора съедает клавишу раньше, чем до неё доходит SWT. Перехват — через
     * {@code ICommandService.addExecutionListener} на команде {@code org.eclipse.ui.edit.copy}.
     */
    private static void wireTextCopy(Text text)
    {
        copyTargetText = text;
        text.addDisposeListener(e ->
        {
            if (copyTargetText == text)
                copyTargetText = null;
        });
        installCopyExecutionListener();
    }

    private static void installCopyExecutionListener()
    {
        if (copyExecutionListenerInstalled || PlatformUI.getWorkbench() == null)
            return;
        ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commandService == null)
            return;
        commandService.addExecutionListener(new IExecutionListener()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event)
            {
            }

            @Override
            public void postExecuteSuccess(String commandId, Object returnValue)
            {
                // Выполняется ПОСЛЕ штатного обработчика edit.copy — если тот для READ_ONLY
                // Text затирает буфер (лог сессии подтвердил ровно это), наша запись здесь
                // останется последней. См. handlePossibleTextCopy.
                handlePossibleTextCopy(commandId);
            }

            @Override
            public void notHandled(String commandId, NotHandledException exception)
            {
                handlePossibleTextCopy(commandId);
            }

            @Override
            public void postExecuteFailure(String commandId, ExecutionException exception)
            {
                handlePossibleTextCopy(commandId);
            }
        });
        copyExecutionListenerInstalled = true;
    }

    private static void handlePossibleTextCopy(String commandId)
    {
        Text text = copyTargetText;
        if (text == null || text.isDisposed() || text.getDisplay().getFocusControl() != text)
            return;
        if (!"org.eclipse.ui.edit.copy".equals(commandId)) //$NON-NLS-1$
            return;
        String sel = text.getSelectionText();
        if (sel == null || sel.isEmpty())
            return;
        Clipboard clipboard = new Clipboard(text.getDisplay());
        try
        {
            clipboard.setContents(new Object[]{ sel }, new Transfer[]{ TextTransfer.getInstance() });
        }
        finally
        {
            clipboard.dispose();
        }
    }
}
