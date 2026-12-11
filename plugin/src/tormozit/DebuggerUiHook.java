package tormozit;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.IStateListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.IDebugEventSetListener;
import org.eclipse.debug.core.model.IDebugElement;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.ui.AbstractDebugView;
import org.eclipse.debug.ui.DebugUITools;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.common.ui.text.AtPainter;
import com._1c.g5.v8.dt.debug.core.model.IBslStackFrame;
import com._1c.g5.v8.dt.debug.core.model.IRuntimeDebugClientTarget;
import com._1c.g5.v8.dt.debug.core.model.IRuntimeDebugTargetThread;

/**
 * Панель «Отладка»: признак невидимых строк описания ошибки в строке потока (issue 276).
 * <p>
 * Строку потока рисует EDT: {@code RuntimeDebugTargetThread.getName()} = презентация типа предмета
 * отладки + {@code [пользователь]} + {@code (суффикс)}. Суффикс EDT заполняет один раз, при
 * остановке по ошибке ({@code RuntimeDebugClientTarget.handleSuspensionByException}), причём только
 * верхней частью описания ({@code RuntimeException.getMessage()}); продолжение («по причине: …»)
 * лежит в цепочке {@code GenericException.getInner()/getDescr()} и в модели потока не сохраняется —
 * поэтому текст берётся в момент обработки события остановки, а не из модели.
 * <p>
 * Перехват: поток событий отладчика идёт через поле {@code eventProcessor} диспетчера
 * ({@code RuntimeEventDispatchJob}), объявленное интерфейсом
 * {@code IRuntimeEventProcessor} — подменяем его на {@link Proxy} с тем же интерфейсом, который всё
 * делегирует как есть, а после обработки остановки по ошибке дописывает потоку суффикс
 * «первая строка{@value #HIDDEN_LINES_MARK}», если ниже первой строки есть ещё текст. Однострочное
 * описание не трогаем — тогда ничего не скрыто.
 * <p>
 * Полное описание в модели EDT хранить негде, поэтому держим его сами (по потоку) и отдаём в панели
 * «Отладка»: подсказка при наведении на строку потока, копирование в буфер по Ctrl+C /
 * «Копировать» и окно с полным описанием по двойному клику. Для остальных строк дерева
 * копирование остаётся штатным.
 */
public final class DebuggerUiHook implements IStartup
{
    /** Признак невидимых строк описания ошибки (как в панели «Трассировки стеков»). */
static final String HIDDEN_LINES_MARK = " ..."; //$NON-NLS-1$
private static final String PROCESSOR_IFACE =
            "com._1c.g5.v8.dt.debug.core.model.IRuntimeEventProcessor"; //$NON-NLS-1$
    private static final String SUSPENSION_METHOD = "handleSuspensionByException"; //$NON-NLS-1$
    private static final String SHOW_ERROR_METHOD = "handleShowErrorRequest"; //$NON-NLS-1$
    private static final String REASON_SEPARATOR = "по причине:"; //$NON-NLS-1$
    private static final int INNER_LIMIT = 16;

    private static final String DEBUG_VIEW_ID = "org.eclipse.debug.ui.DebugView"; //$NON-NLS-1$
    private static final String VIEW_HOOKED_KEY = "tormozit.comfort.debugErrorSuffix.hooked"; //$NON-NLS-1$
    private static final String COPY_COMMAND_KEY = "tormozit.comfort.debugErrorSuffix.copyCommand"; //$NON-NLS-1$
    private static final String STOCK_STEP_TIMING = "tormozit.debugStep.stockTiming";

    /** Полное описание ошибки по потоку: в модели EDT его хранить негде. */
    private static final Map<Object, String> FULL_TEXTS = Collections.synchronizedMap(new WeakHashMap<>());

    private static volatile boolean installed;

    @Override
    public void earlyStartup()
    {
        if (installed)
            return;
        installed = true;
        System.getProperties().put(STOCK_STEP_TIMING, (Consumer<String>) phase -> stepLog("stock." + phase));
        System.getProperties().put(STOCK_STEP_TIMING + ".result", (BiConsumer<String, Object>) (phase, value) ->
            stepLog("stock." + phase + ".result "
                + (value instanceof Optional<?> optional ? "present=" + optional.isPresent() : "added=" + value)));
        stepLog("stock.weaving registered=" + System.getProperty(STOCK_STEP_TIMING + ".registered", "false")
            + " BslSourceDisplay=" + System.getProperty(STOCK_STEP_TIMING + ".BslSourceDisplay", "pending")
            + " InlineDebuggerService=" + System.getProperty(STOCK_STEP_TIMING + ".InlineDebuggerService", "pending")
            + " AtPainter=" + System.getProperty(STOCK_STEP_TIMING + ".AtPainter", "pending"));
        IDebugEventSetListener listener = events -> {
            for (DebugEvent event : events)
            {
                if (event.getSource() instanceof IDebugTarget target)
                    wrapEventProcessor(target);
            }
        };
        DebugPlugin.getDefault().addDebugEventListener(listener);
        // earlyStartup идёт не в потоке UI: обход панелей трогает SWT и падал Invalid thread access,
        // обрывая запуск остальных хуков плагина (все они в одном расширении org.eclipse.ui.startup).
        Display display = Display.getDefault();
        InlineDebugUpdate inline = new InlineDebugUpdate(display);
        System.getProperties().put(STOCK_STEP_TIMING + ".deferred",
            (BiFunction<String, Object[], Object>) inline::dispatch);
        display.asyncExec(() ->
        {
            inline.install();
            new StepTrace(display, inline).install();
            installViewHooks();
        });
    }

    static void stepLog(String message)
    {
        Global.tempLog("debug-step", "ns=" + System.nanoTime() + " thread="
            + Thread.currentThread().getName() + " tid=" + Thread.currentThread().getId() + " " + message);
    }

    static long stepElapsedMs(long started)
    {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
    }

    private static final class InlineDebugUpdate
    {
        private static final long QUIET_MS = 150;
        private static final String INLINE_COMMAND = "com._1c.g5.v8.dt.debug.ui.commands.inlineDebugging";
        private static final String TOGGLE_STATE = "org.eclipse.ui.commands.toggleState";

        private final Display display;
        private final Object queueLock = new Object();
        private final Map<AtPainter, PaintedValues> painted = new WeakHashMap<>();
        private final Runnable flushTask = this::flush;
        private volatile boolean enabled;
        private Runnable content;
        private Render render;
        private long deadline;
        private long requestGeneration;
        private boolean queued;
        private ISourceViewer renderViewer;
        private StyledText changedText;
        private WeakReference<IBslStackFrame> lastFrame = new WeakReference<>(null);

        InlineDebugUpdate(Display display)
        {
            this.display = display;
        }

        void install()
        {
            ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
            var toggle = commands != null ? commands.getCommand(INLINE_COMMAND).getState(TOGGLE_STATE) : null;
            if (toggle != null)
            {
                enabled = Boolean.TRUE.equals(toggle.getValue());
                IStateListener listener = (state, previous) ->
                {
                    enabled = Boolean.TRUE.equals(state.getValue());
                    advance(enabled ? "enabled" : "disabled", false);
                };
                toggle.addListener(listener);
                display.disposeExec(() -> toggle.removeListener(listener));
            }
            display.disposeExec(this::dispose);
            stepLog("inline.toggleListener installed=" + (toggle != null) + " enabled=" + enabled);
        }

        @SuppressWarnings("unchecked")
        Object dispatch(String phase, Object[] args)
        {
            switch (phase)
            {
                case "events" -> filter((DebugEvent[]) args[0], (Consumer<DebugEvent[]>) args[1]);
                case "render" -> enqueueRender((BslXtextEditor) args[0], (IBslStackFrame) args[1], (Runnable) args[2]);
                case "redraw" -> onRedraw((AtPainter) args[0], args[1], Boolean.TRUE.equals(args[2]),
                    (StyledText) args[3], (Runnable) args[4]);
                case "widgetLine" -> { return widgetLine((AtPainter) args[0], (Integer) args[1]); }
                case "modelOffset" -> { return modelOffset((AtPainter) args[0], (Integer) args[1]); }
                case "modelSelection" ->
                {
                    AtPainter painter = (AtPainter) args[0];
                    Point selection = (Point) args[1];
                    int start = modelOffset(painter, selection.x);
                    int end = modelOffset(painter, selection.y);
                    return end >= start ? new Point(start, end) : selection;
                }
                case "paintBegin" -> beginPaint((AtPainter) args[0], (PaintEvent) args[1],
                    (StyledText) args[2], (Map<?, ?>) args[3], (IDocument) args[4]);
                case "paintCaretResolved" ->
                {
                    PaintTrace trace = paintTrace((AtPainter) args[0]);
                    if (trace != null)
                        trace.caretResolved = true;
                }
                case "paintLineChecked" ->
                {
                    AtPainter painter = (AtPainter) args[0];
                    PaintTrace trace = paintTrace(painter);
                    if (trace != null)
                    {
                        int line = (Integer) args[1];
                        trace.checkLine(line, widgetLine(painter, line));
                    }
                }
                case "paintDraw" -> recordDraw((AtPainter) args[0], (GC) args[1], (Integer) args[2],
                    (Integer) args[3], (Integer) args[4], (Integer) args[5]);
                case "paintEnd" -> endPaint((AtPainter) args[0]);
                case "foreground" ->
                {
                    Color color = (Color) args[0];
                    PaintedValues values = painted.get(args[1]);
                    return values == null || values.fresh.contains(args[2]) ? color
                        : DebugVariablePresentationHook.mutedDebugValueColor(color, ((StyledText) args[3]).getBackground());
                }
                default -> throw new IllegalArgumentException(phase);
            }
            return null;
        }

        private void filter(DebugEvent[] events, Consumer<DebugEvent[]> nativeListener)
        {
            if (!enabled)
            {
                nativeListener.accept(events);
                return;
            }
            ArrayList<DebugEvent> immediate = new ArrayList<>(events.length);
            DebugEvent refresh = null;
            for (DebugEvent event : events)
            {
                if (event.getKind() == DebugEvent.CHANGE && event.getDetail() == DebugEvent.CONTENT)
                    refresh = event;
                else
                    immediate.add(event);
            }
            if (refresh == null)
            {
                nativeListener.accept(events);
                return;
            }
            if (!immediate.isEmpty())
                nativeListener.accept(immediate.toArray(DebugEvent[]::new));
            DebugEvent latest = refresh;
            synchronized (queueLock)
            {
                content = () -> nativeListener.accept(new DebugEvent[] {latest});
                armLocked();
            }
            stepLog("inline.deferContent count=" + (events.length - immediate.size()));
        }

        private void enqueueRender(BslXtextEditor editor, IBslStackFrame frame, Runnable work)
        {
            if (!enabled)
                return;
            if (Display.getCurrent() == display && DebugUITools.getDebugContext() != frame)
            {
                stepLog("inline.skipUnselected frame=" + System.identityHashCode(frame));
                return;
            }
            synchronized (queueLock)
            {
                render = new Render(editor, frame, work);
                armLocked();
            }
            stepLog("inline.deferRender frame=" + System.identityHashCode(frame));
        }

        void advance(String cause, boolean stale)
        {
            long generation;
            synchronized (queueLock)
            {
                generation = ++requestGeneration;
                render = null;
                content = null;
                deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(QUIET_MS);
            }
            stepLog("inline.advance cause=" + cause + " generation=" + generation + " stale=" + stale);
            if (stale && !display.isDisposed())
            {
                if (Display.getCurrent() == display)
                    markStale();
                else
                    display.asyncExec(this::markStale);
            }
        }

        private void dispose()
        {
            synchronized (queueLock)
            {
                content = null;
                render = null;
            }
            painted.clear();
        }

        private void armLocked()
        {
            if (queued || display.isDisposed())
                return;
            queued = true;
            long earliest = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(QUIET_MS);
            if (deadline < earliest)
                deadline = earliest;
            display.asyncExec(flushTask);
        }

        private void flush()
        {
            Runnable deferredContent;
            Render update;
            long generation;
            synchronized (queueLock)
            {
                long waitNs = deadline - System.nanoTime();
                if (waitNs > 0)
                {
                    display.timerExec((int) Math.max(1, TimeUnit.NANOSECONDS.toMillis(waitNs)), flushTask);
                    return;
                }
                queued = false;
                deferredContent = content;
                update = render;
                generation = requestGeneration;
                content = null;
                render = null;
            }
            Object selected = DebugUITools.getDebugContext();
            boolean ready = enabled && selected instanceof IBslStackFrame frame
                && frame.isSuspended() && !frame.isTerminated();
            stepLog("inline.flush generation=" + generation + " ready=" + ready
                + " content=" + (deferredContent != null) + " render=" + (update != null));
            if (!ready || !isCurrent(generation))
                return;
            if (update != null && update.frame == selected)
                apply(update);
            else if (deferredContent != null)
                deferredContent.run();
        }

        private boolean isCurrent(long generation)
        {
            synchronized (queueLock)
            {
                return generation == requestGeneration;
            }
        }

        private void apply(Render update)
        {
            var viewer = update.editor.getInternalSourceViewer();
            StyledText text = viewer != null ? viewer.getTextWidget() : null;
            if (text == null || text.isDisposed())
                return;
            if (lastFrame.get() != update.frame)
                markStale();
            lastFrame = new WeakReference<>(update.frame);
            long started = System.nanoTime();
            renderViewer = viewer;
            try
            {
                update.work.run();
            }
            finally
            {
                renderViewer = null;
                StyledText changed = changedText;
                changedText = null;
                if (changed != null && !changed.isDisposed())
                    display.asyncExec(() -> invalidateText(changed));
                stepLog("inline.renderDone ms=" + stepElapsedMs(started) + " repaint=" + (changed != null));
            }
        }

        private void markStale()
        {
            lastFrame.clear();
            for (PaintedValues values : painted.values())
            {
                if (values.fresh.isEmpty())
                    continue;
                values.fresh.clear();
                StyledText text = values.text.get();
                if (text != null && !text.isDisposed())
                    display.asyncExec(() -> invalidateText(text));
            }
        }

        private void onRedraw(AtPainter painter, Object line, boolean added, StyledText text, Runnable nativeRedraw)
        {
            if (renderViewer == null)
            {
                nativeRedraw.run();
                return;
            }
            if (added)
                painted.computeIfAbsent(painter, ignored -> new PaintedValues(text, renderViewer)).fresh.add(line);
            changedText = text;
        }

        private static void invalidateText(StyledText text)
        {
            if (text.isDisposed())
                return;
            var area = text.getClientArea();
            stepLog("inline.redrawRequest widget=" + System.identityHashCode(text) + " area=" + area);
            text.redraw(area.x, area.y, area.width, area.height, false);
        }

        private void beginPaint(AtPainter painter, PaintEvent event, StyledText text, Map<?, ?> labels, IDocument document)
        {
            PaintedValues values = painted.get(painter);
            if (values != null)
                values.paint = new PaintTrace(event, text, painter.isEnabled(), labels.size(), document);
        }

        private void recordDraw(AtPainter painter, GC gc, int line, int x, int y, int chars)
        {
            PaintTrace trace = paintTrace(painter);
            if (trace != null)
                trace.record(gc, line, x, y, chars);
        }

        private PaintTrace paintTrace(AtPainter painter)
        {
            PaintedValues values = painted.get(painter);
            return values != null ? values.paint : null;
        }

        private int widgetLine(AtPainter painter, int modelLine)
        {
            PaintedValues values = painted.get(painter);
            if (values == null || !(values.viewer.get() instanceof ITextViewerExtension5 mapping))
                return modelLine;
            PaintTrace trace = values.paint;
            if (trace != null && trace.lastMappedModelLine == modelLine)
                return trace.lastMappedWidgetLine;
            int widgetLine = mapping.modelLine2WidgetLine(modelLine);
            // Скрытая строка может сопоставляться с заголовком свёртки. Штатный painter пропускает индекс за концом.
            if (widgetLine < 0 || mapping.widgetLine2ModelLine(widgetLine) != modelLine)
                widgetLine = Integer.MAX_VALUE;
            if (trace != null)
            {
                trace.lastMappedModelLine = modelLine;
                trace.lastMappedWidgetLine = widgetLine;
            }
            return widgetLine;
        }

        private int modelOffset(AtPainter painter, int widgetOffset)
        {
            PaintedValues values = painted.get(painter);
            if (values != null && values.viewer.get() instanceof ITextViewerExtension5 mapping)
            {
                int modelOffset = mapping.widgetOffset2ModelOffset(widgetOffset);
                if (modelOffset >= 0)
                    return modelOffset;
            }
            return widgetOffset;
        }

        private void endPaint(AtPainter painter)
        {
            PaintedValues values = painted.get(painter);
            if (values != null && values.paint != null)
            {
                stepLog("inline.paint painter=" + System.identityHashCode(painter) + " " + values.paint.summary());
                values.paint = null;
            }
        }

        private record Render(BslXtextEditor editor, IBslStackFrame frame, Runnable work) { }

        /** Одна строка на Paint. Координаты относятся к началу подписи, без повторного измерения текста. */
        private static final class PaintTrace
        {
            private final long started = System.nanoTime();
            private final int widget;
            private final boolean enabled;
            private final boolean visible;
            private final int labels;
            private final int widgetLines;
            private final int documentLines;
            private final int documentChars;
            private final int widgetCaret;
            private final Rectangle client;
            private final Rectangle clip;
            private boolean caretResolved;
            private int linesChecked;
            private int outsideWidgetLines;
            private int hiddenByProjection;
            private int firstLine = Integer.MAX_VALUE;
            private int lastLine = -1;
            private int firstWidgetLine = Integer.MAX_VALUE;
            private int lastWidgetLine = -1;
            private int lastMappedModelLine = -1;
            private int lastMappedWidgetLine;
            private int draws;
            private int empty;
            private int clientOrigins;
            private int clippedOrigins;
            private int left;
            private int right;
            private int outsideY;
            private String first = "";
            private String firstInClip = "";

            PaintTrace(PaintEvent event, StyledText text, boolean enabled, int labels, IDocument document)
            {
                widget = System.identityHashCode(text);
                this.enabled = enabled;
                visible = text.isVisible();
                this.labels = labels;
                widgetLines = text.getLineCount();
                widgetCaret = text.getCaretOffset();
                documentLines = document != null ? document.getNumberOfLines() : -1;
                documentChars = document != null ? document.getLength() : -1;
                client = text.getClientArea();
                clip = event.gc != null ? event.gc.getClipping() : null;
            }

            void checkLine(int line, int widgetLine)
            {
                linesChecked++;
                if (widgetLine >= widgetLines)
                    outsideWidgetLines++;
                if (widgetLine == Integer.MAX_VALUE)
                    hiddenByProjection++;
                else
                {
                    firstWidgetLine = Math.min(firstWidgetLine, widgetLine);
                    lastWidgetLine = Math.max(lastWidgetLine, widgetLine);
                }
                firstLine = Math.min(firstLine, line);
                lastLine = Math.max(lastLine, line);
            }

            void record(GC gc, int line, int x, int y, int chars)
            {
                if (draws++ == 0)
                    first = location(line, x, y, chars);
                if (chars == 0)
                    empty++;
                if (x < client.x)
                    left++;
                else if (x >= client.x + client.width)
                    right++;
                if (y < client.y || y >= client.y + client.height)
                    outsideY++;
                if (client.contains(x, y))
                    clientOrigins++;
                if (clip != null && clip.contains(x, y) && clippedOrigins++ == 0)
                    firstInClip = location(line, x, y, chars) + " fg=" + gc.getForeground().getRGB()
                        + " bg=" + gc.getBackground().getRGB() + " alpha=" + gc.getAlpha();
            }

            String summary()
            {
                return "widget=" + widget + " visible=" + visible + " enabled=" + enabled + " labels=" + labels
                    + " widgetLines=" + widgetLines + " documentLines=" + documentLines + " documentChars="
                    + documentChars + " widgetCaret=" + widgetCaret + " caretResolved=" + caretResolved
                    + " linesChecked=" + linesChecked + " outsideWidgetLines=" + outsideWidgetLines
                    + " hiddenByProjection=" + hiddenByProjection
                    + " labelLines=" + (linesChecked == 0 ? "-" : (firstLine + 1) + ".." + (lastLine + 1))
                    + " mappedWidgetLines=" + (lastWidgetLine < 0 ? "-" : (firstWidgetLine + 1) + ".." + (lastWidgetLine + 1))
                    + " client=" + client + " clip=" + clip + " draws=" + draws + " empty=" + empty
                    + " originsInClient=" + clientOrigins + " originsInClip=" + clippedOrigins + " left=" + left
                    + " right=" + right + " outsideY=" + outsideY + " first=[" + first + "] firstInClip=["
                    + firstInClip + "] ms=" + stepElapsedMs(started);
            }

            private static String location(int line, int x, int y, int chars)
            {
                return "modelLine=" + (line + 1) + " x=" + x + " y=" + y + " chars=" + chars;
            }
        }

        private static final class PaintedValues
        {
            final WeakReference<StyledText> text;
            final WeakReference<ISourceViewer> viewer;
            final Set<Object> fresh = new HashSet<>();
            PaintTrace paint;

            PaintedValues(StyledText text, ISourceViewer viewer)
            {
                this.text = new WeakReference<>(text);
                this.viewer = new WeakReference<>(viewer);
            }
        }
    }

    /** Временная диагностика команд, событий модели и стеков потоков при шаге. */
    private static final class StepTrace implements IExecutionListener
    {
        private static final Set<String> COMMANDS = Set.of("org.eclipse.debug.ui.commands.StepInto",
            "org.eclipse.debug.ui.commands.StepOver", "org.eclipse.debug.ui.commands.StepReturn");
        private static final long SAMPLE_INTERVAL_MS = 500;
        private static final int SAMPLES = 10;
        private static final int STACK_DEPTH = 64;

        private final Display display;
        private final InlineDebugUpdate inline;
        private final long uiThreadId;
        private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        private final AtomicLong probe = new AtomicLong();

        StepTrace(Display display, InlineDebugUpdate inline)
        {
            this.display = display;
            this.inline = inline;
            this.uiThreadId = display.getThread().getId();
        }

        void install()
        {
            ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commands != null)
                commands.addExecutionListener(this);
            DebugPlugin.getDefault().addDebugEventListener(this::debugEvents);
            stepLog("installed commandListener=" + (commands != null));
        }

        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            if (COMMANDS.contains(commandId))
            {
                stepLog("command.begin " + commandId);
                inline.advance("command", true);
                watchThreads();
            }
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            if (COMMANDS.contains(commandId))
                stepLog("command.end " + commandId);
        }

        @Override
        public void postExecuteFailure(String commandId, ExecutionException exception)
        {
            if (COMMANDS.contains(commandId))
                stepLog("command.failed " + commandId + " error=" + exception.getClass().getName());
        }

        @Override
        public void notHandled(String commandId, NotHandledException exception)
        {
            if (COMMANDS.contains(commandId))
                stepLog("command.notHandled " + commandId);
        }

        private void debugEvents(DebugEvent[] events)
        {
            for (DebugEvent event : events)
            {
                Object source = event.getSource();
                if (event.getKind() == DebugEvent.CHANGE && event.getDetail() == DebugEvent.CONTENT
                    && source instanceof IDebugElement)
                    stepLog("event.content source=" + source.getClass().getName() + "@" + System.identityHashCode(source));
                if (!(source instanceof IRuntimeDebugClientTarget || source instanceof IRuntimeDebugTargetThread))
                    continue;
                if (event.getKind() == DebugEvent.TERMINATE)
                {
                    inline.advance("terminate", true);
                    continue;
                }
                if (event.getKind() != DebugEvent.RESUME && event.getKind() != DebugEvent.SUSPEND)
                    continue;
                boolean suspended = event.getKind() == DebugEvent.SUSPEND;
                if (!suspended)
                    inline.advance("resume", true);
                String detail = switch (event.getDetail())
                {
                    case DebugEvent.STEP_INTO -> "STEP_INTO";
                    case DebugEvent.STEP_OVER -> "STEP_OVER";
                    case DebugEvent.STEP_RETURN -> "STEP_RETURN";
                    case DebugEvent.STEP_END -> "STEP_END";
                    default -> Integer.toString(event.getDetail());
                };
                String subject = source.getClass().getSimpleName() + "@" + System.identityHashCode(source);
                stepLog("event." + (suspended ? "suspend" : "resume") + " detail=" + detail + " source=" + subject);
                watchThreads();
                if (suspended && !display.isDisposed())
                {
                    long queued = System.nanoTime();
                    display.asyncExec(() -> stepLog("ui.afterSuspend source=" + subject
                        + " queueMs=" + stepElapsedMs(queued)));
                }
            }
        }

        private void watchThreads()
        {
            scheduleSample(probe.incrementAndGet(), 1);
        }

        private void scheduleSample(long id, int sample)
        {
            CompletableFuture.delayedExecutor(SAMPLE_INTERVAL_MS, TimeUnit.MILLISECONDS).execute(() ->
            {
                if (probe.get() != id || display.isDisposed())
                    return;
                sampleThreads(id, sample);
                if (sample < SAMPLES)
                    scheduleSample(id, sample + 1);
            });
        }

        private void sampleThreads(long id, int sample)
        {
            long started = System.nanoTime();
            ThreadInfo[] snapshot = threads.dumpAllThreads(false, false, STACK_DEPTH);
            String label = "probe=" + id + " sample=" + sample;
            stepLog("threads.sample " + label + " snapshotMs=" + stepElapsedMs(started));
            Set<Long> lockOwners = new HashSet<>();
            for (ThreadInfo thread : snapshot)
            {
                boolean ui = thread.getThreadId() == uiThreadId;
                if (!ui && Arrays.stream(thread.getStackTrace()).noneMatch(StepTrace::inDebugSourcePath))
                    continue;
                logThread(label, ui ? "ui" : "debugWorker", thread);
                if (thread.getLockOwnerId() >= 0)
                    lockOwners.add(thread.getLockOwnerId());
            }
            for (ThreadInfo thread : snapshot)
                if (lockOwners.contains(thread.getThreadId()))
                    logThread(label, "lockOwner", thread);
        }

        private static boolean inDebugSourcePath(StackTraceElement frame)
        {
            String type = frame.getClassName();
            return type.contains(".BslSourceDisplay") || type.endsWith(".BslModuleLocator")
                || (type.endsWith(".RuntimeDebugClientTarget")
                    && (frame.getMethodName().startsWith("step") || "handleCallStackFormed".equals(frame.getMethodName())));
        }

        private static void logThread(String label, String role, ThreadInfo thread)
        {
            String stack = Arrays.stream(thread.getStackTrace()).map(StackTraceElement::toString)
                .collect(Collectors.joining(" <- "));
            stepLog(role + ".sample " + label + " sampledThread=" + thread.getThreadName()
                + " tid=" + thread.getThreadId() + " state=" + thread.getThreadState()
                + " lock=" + thread.getLockInfo() + " ownerTid=" + thread.getLockOwnerId() + " stack=" + stack);
        }
    }

    // -----------------------------------------------------------------------
    // Панель «Отладка»: подсказка и копирование полного описания
    // -----------------------------------------------------------------------

    private static void installViewHooks()
    {
        try
        {
            installViewHooksInUi();
        }
        catch (Exception e)
        {
        }
    }

    private static void installViewHooksInUi()
    {
        IWorkbench workbench = PlatformUI.getWorkbench();
        if (workbench == null)
            return;
        workbench.addWindowListener(new IWindowListener()
        {
            @Override
            public void windowOpened(IWorkbenchWindow window)
            {
                hookWindow(window);
            }

            @Override
            public void windowClosed(IWorkbenchWindow window)
            {
            }

            @Override
            public void windowActivated(IWorkbenchWindow window)
            {
                hookWindow(window);
            }

            @Override
            public void windowDeactivated(IWorkbenchWindow window)
            {
            }
        });
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
            hookWindow(window);
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null)
            return;
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                hookDebugView(ref.getPart(false));
            }

            @Override
            public void partVisible(IWorkbenchPartReference ref)
            {
                hookDebugView(ref.getPart(false));
            }
        });
        IWorkbenchPage page = window.getActivePage();
        if (page == null)
            return;
        for (IViewReference ref : page.getViewReferences())
        {
            if (ref != null)
                hookDebugView(ref.getPart(false));
        }
    }

    private static void hookDebugView(IWorkbenchPart part)
    {
        if (!(part instanceof AbstractDebugView view))
            return;
        if (!DEBUG_VIEW_ID.equals(view.getViewSite().getId()))
            return;
        Viewer viewer = view.getViewer();
        if (viewer == null || !(viewer.getControl() instanceof Tree tree) || tree.isDisposed())
            return;
        installCopyHandler(view);
        DebugViewHook.installSuffixPainting(tree);
        DebugViewHook.installSessionMenu(tree);
        DebugViewHook.installStackVisibility(viewer);
        if (Boolean.TRUE.equals(tree.getData(VIEW_HOOKED_KEY)))
            return;
        tree.setData(VIEW_HOOKED_KEY, Boolean.TRUE);
        // Подсказка нативного дерева: многострочный текст показывается целиком. Текст ставим
        // заранее, при смене строки под курсором, — на SWT.MouseHover Windows уже показывает
        // подсказку с прежним текстом.
        TreeItem[] hovered = new TreeItem[1];
        tree.addListener(SWT.MouseMove, event -> {
            TreeItem item = tree.getItem(new Point(event.x, event.y));
            if (item == hovered[0])
                return;
            hovered[0] = item;
            tree.setToolTipText(item == null || item.isDisposed() ? null : fullText(item.getData()));
        });
        tree.addListener(SWT.MouseExit, event -> {
            hovered[0] = null;
            tree.setToolTipText(null);
        });
        // Штатное действие копирования панель может переустановить позже — проверяем и при выборе.
        tree.addListener(SWT.Selection, event -> installCopyHandler(view));
        tree.addListener(SWT.MouseDoubleClick, event -> {
            TreeItem item = tree.getItem(new Point(event.x, event.y));
            String full = item == null || item.isDisposed() ? null : fullText(item.getData());
            if (full != null)
                ErrorDescriptionWindow.open(tree.getShell(), full);
        });
    }

    /**
     * Копирование: у панели «Отладка» есть штатное действие Edit → «Копировать» (копирует метки
     * выделенных строк, то есть у потока — обрезанную строку с признаком). Подменяем обработчик
     * действия у панели ({@link IActionBars#setGlobalActionHandler}) — для строки потока с
     * известным полным описанием кладём в буфер его, для остальных строк отдаём штатному действию.
     */
    private static void installCopyHandler(AbstractDebugView view)
    {
        IActionBars bars = view.getViewSite().getActionBars();
        if (bars == null)
        {
            return;
        }
        String copyId = ActionFactory.COPY.getId();
        IAction current = bars.getGlobalActionHandler(copyId);
        if (current instanceof FullTextCopyAction)
            return;
        FullTextCopyAction action = new FullTextCopyAction(view, current);
        bars.setGlobalActionHandler(copyId, action);
        bars.updateActionBars();

        // Штатное «Копировать» панели — вклад в контекстное меню с definitionId
        // org.eclipse.ui.edit.copy; он может обрабатывать команду мимо global action handler,
        // поэтому дополнительно активируем свой обработчик команды у самой панели.
        if (Boolean.TRUE.equals(view.getViewer().getControl().getData(COPY_COMMAND_KEY)))
            return;
        IHandlerService handlerService = view.getViewSite().getService(IHandlerService.class);
        if (handlerService == null)
            return;
        view.getViewer().getControl().setData(COPY_COMMAND_KEY, Boolean.TRUE);
        handlerService.activateHandler(copyId, new AbstractHandler()
        {
            @Override
            public Object execute(ExecutionEvent event)
            {
                IAction handler = bars.getGlobalActionHandler(copyId);
                if (handler instanceof FullTextCopyAction ours)
                    ours.run();
                else
                    action.run();
                return null;
            }
        });
    }

    /**
     * Полное описание ошибки для элемента дерева. Отдаём только пока у потока стоит суффикс с
     * описанием: после продолжения выполнения EDT его стирает, и старое описание уже не про
     * текущее состояние. Признак « ...» при этом не требуется — описание может быть и однострочным.
     */
    static String fullText(Object element)
    {
        if (element == null)
            return null;
        String full = FULL_TEXTS.get(element);
        if (full == null)
            return null;
        Object suffix = Global.getField(element, "nameSuffix"); //$NON-NLS-1$
        return suffix instanceof String text && !text.isBlank() ? full : null;
    }

    private static final class FullTextCopyAction extends Action
    {
        private final AbstractDebugView view;
        private final IAction stock;

        FullTextCopyAction(AbstractDebugView view, IAction stock)
        {
            this.view = view;
            this.stock = stock;
            if (stock != null)
            {
                setText(stock.getText());
                setToolTipText(stock.getToolTipText());
                setImageDescriptor(stock.getImageDescriptor());
                setActionDefinitionId(stock.getActionDefinitionId());
            }
        }

        @Override
        public void run()
        {
            String full = selectedFullText();
            if (full == null)
            {
                if (stock != null)
                    stock.run();
                else
                    copyToClipboard(selectedLabels());
                return;
            }
            copyToClipboard(full);
        }

        private String selectedFullText()
        {
            TreeItem[] selection = selection();
            return selection.length == 1 ? fullText(selection[0].getData()) : null;
        }

        /** Запасной вариант, если штатного действия копирования у панели нет. */
        private String selectedLabels()
        {
            StringBuilder text = new StringBuilder();
            for (TreeItem item : selection())
            {
                if (item.isDisposed())
                    continue;
                if (text.length() > 0)
                    text.append(System.lineSeparator());
                text.append(item.getText());
            }
            return text.toString();
        }

        private TreeItem[] selection()
        {
            Viewer viewer = view.getViewer();
            if (viewer == null || !(viewer.getControl() instanceof Tree tree) || tree.isDisposed())
                return new TreeItem[0];
            return tree.getSelection();
        }

        private void copyToClipboard(String text)
        {
            if (text == null || text.isEmpty())
                return;
            Clipboard clipboard = new Clipboard(view.getViewer().getControl().getDisplay());
            try
            {
                clipboard.setContents(new Object[] { text }, new Transfer[] { TextTransfer.getInstance() });
            }
            finally
            {
                clipboard.dispose();
            }
        }
    }

    /**
     * Подмена {@code eventProcessor} у диспетчера событий предмета отладки. Диспетчер стартует до
     * события создания предмета отладки, но проверяем на каждом событии — сеансов и предметов
     * отладки может добавляться сколько угодно, а повторная обёртка отсекается по
     * {@link Proxy#isProxyClass(Class)}.
     */
    private static void wrapEventProcessor(IDebugTarget target)
    {
        try
        {
            Object dispatcher = Global.getField(target, "eventDispatcher"); //$NON-NLS-1$
            if (dispatcher == null)
                return;
            Object processor = Global.getField(dispatcher, "eventProcessor"); //$NON-NLS-1$
            if (processor == null || Proxy.isProxyClass(processor.getClass()))
                return;
            Class<?> iface = processor.getClass().getClassLoader().loadClass(PROCESSOR_IFACE);
            if (!iface.isInstance(processor))
                return;
            Object proxy = Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] { iface },
                    new EventProcessorInterceptor(processor, System.identityHashCode(target)));
            boolean ok = Global.setFieldForce(dispatcher, "eventProcessor", proxy); //$NON-NLS-1$
            stepLog("runtime.hook target=" + System.identityHashCode(target) + " installed=" + ok);
        }
        catch (Exception e)
        {
        }
    }

    /** Делегирование всех событий отладчика + дополнение суффикса имени потока после остановки. */
    private static final class EventProcessorInterceptor implements InvocationHandler
    {
        private final Object delegate;
        private final int targetId;

        EventProcessorInterceptor(Object delegate, int targetId)
        {
            this.delegate = delegate;
            this.targetId = targetId;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
        {
            // Все ошибки компиляции приходят одним запросом, а EDT на каждую открывает диалог (#1001).
            if (SHOW_ERROR_METHOD.equals(method.getName()) && args != null && args.length == 3)
                args[2] = DebugRequestsHook.firstShownError(args[2]);
            String name = method.getName();
            boolean trace = "handleCallStackFormed".equals(name) || name.startsWith("handleSuspension");
            long started = System.nanoTime();
            if (trace)
                stepLog("runtime.begin method=" + name + " target=" + targetId);
            Object result;
            try
            {
                result = method.invoke(delegate, args);
            }
            catch (InvocationTargetException e)
            {
                throw e.getCause() != null ? e.getCause() : e;
            }
            finally
            {
                if (trace)
                    stepLog("runtime.end method=" + name + " target=" + targetId + " ms=" + stepElapsedMs(started));
            }
            // Только после штатной обработки: EDT там сам ставит суффикс, иначе он затрёт наш.
            if (SUSPENSION_METHOD.equals(method.getName()) && args != null && args.length >= 2)
                applyHiddenLinesMark(args[0], args[1]);
            return result;
        }

        private void applyHiddenLinesMark(Object debugTargetId, Object exception)
        {
            try
            {
                String full = fullExceptionText(exception);
                if (full == null || full.isBlank())
                    return;

                String head = BreakpointListHook.firstLine(full);
                if (head.isEmpty())
                    return;
                String suffix = hasHiddenLines(full) ? head + HIDDEN_LINES_MARK : head;

                Object thread = Global.invoke(delegate, "getThread", debugTargetId); //$NON-NLS-1$
                if (thread == null)
                {
                    return;
                }
                Object current = Global.getField(thread, "nameSuffix"); //$NON-NLS-1$
                FULL_TEXTS.put(thread, full);
                if (suffix.equals(current))
                    return;

                boolean applied = Global.invokeVoid(thread, "setNameSuffix", suffix); //$NON-NLS-1$
                if (!applied)
                    return;
                DebugPlugin.getDefault().fireDebugEventSet(
                        new DebugEvent[] { new DebugEvent(thread, DebugEvent.CHANGE, DebugEvent.STATE) });
            }
            catch (Exception e)
            {
            }
        }
    }

    /**
     * Полное описание ошибки: текст исключения и вся цепочка вложенных причин
     * ({@code GenericException.getInner()}).
     * <p>
     * Полнота зависит от протокола отладки: по TCP платформа отдаёт причину текстом, а по HTTP
     * обрезает её на стороне сервера отладки — у вложенного исключения пустой {@code descr}, и
     * продолжения «по причине: …» нет ни в одном текстовом поле (то же обрезание видно и в
     * конфигураторе по HTTP). Это ограничение платформы, а не потеря текста здесь.
     */
    private static String fullExceptionText(Object exception)
    {
        StringBuilder text = new StringBuilder();
        Object current = exception;
        for (int depth = 0; current != null && depth < INNER_LIMIT; depth++)
        {
            String part = exceptionPart(current);
            if (part != null && !part.isBlank())
            {
                if (text.length() > 0)
                    text.append('\n').append(REASON_SEPARATOR).append('\n');
                text.append(part.strip());
            }
            current = Global.invoke(current, "getInner"); //$NON-NLS-1$
        }
        return text.toString();
    }

    /** Текст одного исключения: у ошибки времени выполнения — сообщение, иначе — описание. */
    private static String exceptionPart(Object exception)
    {
        Object message = Global.invoke(exception, "getMessage"); //$NON-NLS-1$
        if (message instanceof String text && !text.isBlank())
            return text;
        Object descr = Global.invoke(exception, "getDescr"); //$NON-NLS-1$
        return descr instanceof String text ? text : null;
    }

    /** Есть ли непустой текст ниже первой строки. */
    private static boolean hasHiddenLines(String text)
    {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n').strip(); //$NON-NLS-1$ //$NON-NLS-2$
        int nl = normalized.indexOf('\n');
        return nl >= 0 && !normalized.substring(nl + 1).isBlank();
    }
}
