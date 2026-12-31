package tormozit;

import org.eclipse.core.runtime.ListenerList;
import org.eclipse.jface.text.AbstractDocument;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.IViewportListener;
import org.eclipse.jface.text.TextViewer;
import org.eclipse.jface.text.link.LinkedModeModel;
import org.eclipse.jface.text.link.LinkedModeUI;
import org.eclipse.jface.text.link.ProposalPosition;
import org.eclipse.jface.text.contentassist.ContentAssistant;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.ContentAssistEvent;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.jface.text.contentassist.ICompletionListener;
import org.eclipse.jface.text.contentassist.ICompletionListenerExtension;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContentAssistProcessor;
import org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext;
import org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor;
import org.eclipse.xtext.ui.editor.contentassist.PrefixMatcher;
import org.eclipse.xtext.GrammarUtil;
import org.eclipse.xtext.RuleCall;
import org.eclipse.jface.text.source.AnnotationModelEvent;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CaretEvent;
import org.eclipse.swt.custom.CaretListener;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.custom.VerifyKeyListener;
import org.eclipse.swt.events.VerifyEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartSite;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.impl.NodeModelBuilder;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;

import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.impl.DynamicFeatureAccessImpl;
import com._1c.g5.v8.dt.bsl.model.impl.StaticFeatureAccessImpl;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.resource.BslResolveCrossReferencesJob;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.FantomVariableOccurrence;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.impl.SimpleStatementImpl;
import com._1c.g5.v8.dt.bsl.services.BslGrammarAccess;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.core.platform.IDtProject;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Сессия assist: prepend к {@code fFilterRunnable} для {@link SmartFilterTracker},
 * Ctrl+Space → переключатель фильтра.
 */
public final class ContentAssistSessionReloader
{
    private static final String DATA_KEY = "ContentAssistSessionReloader.installed"; //$NON-NLS-1$
    /** Eclipse command Ctrl+Space в редакторе (обходит Display filter). */
    static final String CONTENT_ASSIST_PROPOSALS_COMMAND =
        "org.eclipse.ui.edit.text.contentAssist.proposals"; //$NON-NLS-1$

    private static final ThreadLocal<Boolean> LITERAL_REPEAT_FROM_COMMAND = new ThreadLocal<>();
    private static volatile long lastLiteralToggleMs;
    private static final AtomicInteger contentAssistCommandListenerRefs = new AtomicInteger();
    private static IExecutionListener contentAssistCommandListener;
    private static final IdentityHashMap<SourceViewer, ContentAssistSessionReloader> INSTALLED =
        new IdentityHashMap<>();
    private boolean pendingAutoOpen = false;
    /**
     * Модельный офсет каретки сразу после набранной «.», если вплотную за ней уже стоит
     * слово; иначе {@code -1}. Сбрасывается любой следующей правкой текста и Ctrl+Space.
     */
    private int dotBeforeWordCaret = -1;

    private static final ThreadLocal<ContentAssistant> ACTIVE_ASSISTANT = new ThreadLocal<>();
    private static final ThreadLocal<SourceViewer> ACTIVE_VIEWER = new ThreadLocal<>();
    private static final ThreadLocal<SmartContentAssistProcessor> ACTIVE_PROCESSOR =
        new ThreadLocal<>();
    private static final ThreadLocal<ContentAssistSessionReloader> ACTIVE_RELOADER =
        new ThreadLocal<>();

    /** Текущая сессия assist (не ThreadLocal — {@code AdditionalInfoController} с фонового потока). */
    private static volatile ContentAssistSessionReloader openSessionReloader;

    private final SourceViewer viewer;
    private final ContentAssistant assistant;
    private final SmartContentAssistProcessor processor;
    private final TextEditorFacade facade;
    private final BslXtextEditor bslEditor;
    private final CtrlSpaceFilter ctrlSpaceFilter;
    private final String displayFilterKey;
    private Listener styledTextKeyListener;
    private boolean ctrlSpaceFilterInstalled;
    private boolean styledTextKeyListenerInstalled;
    private final ICompletionListener completionListener;
    private final AtomicInteger irFetchGeneration = new AtomicInteger();
    private final AtomicInteger wordsTableDebounceGen = new AtomicInteger();
    private final List<Runnable> pendingAfterWordsTable = new ArrayList<>();
    private CaretListener sessionCaretListener;
    private volatile boolean wordsTableReady;
    private volatile int wordsTableCaret = -1;
    /** Контекст assist в ИР открыт ({@code КончитьОбработкуКоманды} ещё не вызывали). */
    private volatile boolean irAssistCommandOpen;
    /** Ключ активированной строки assist (для отмены COM при смене активации). */
    private volatile String activeIrDisplayKey;
    /** Время последней активации строки assist (мс). */
    private volatile long irSelectionEpochMs;
    private volatile IrBslCompletionSupport.Snapshot irCompletionSnapshot;
    private final AtomicInteger repinScheduleId = new AtomicInteger();
    private final ConcurrentHashMap<String, String> irMergedHtmlByDisplay = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, IrBslCompletionSupport.ActivationDescription>
        irActivationByKey = new ConcurrentHashMap<>();
    private final Set<String> pendingIrActivationKeys = ConcurrentHashMap.newKeySet();
    private volatile IInformationControlCreator assistBrowserCreator;
    /** Ключ ИР-строки, для которой уже обновлена боковая подсказка (анти-шторм). */
    private volatile String irSideHintPublishedKey;
    private volatile boolean pendingPopupRefresh;
    private volatile boolean pendingPopupRefreshIsIr;
    private long irWordsRequestStartedAtMs;
    /** Каретка ручного Ctrl+Space (popup был закрыт). */
    private volatile int manualIrAssistCaret = -1;
    /** Ожидаем отложенное открытие popup только с ИР. */
    private volatile boolean manualIrAssistPending;
    /** ИР ответил для каретки (в т.ч. пустым). */
    private volatile int irWordsResolvedForCaret = -1;
    /** Popup уже открыт координатором dual-source (ручной Ctrl+Space). */
    private volatile boolean manualDualPopupOpened;
    /**
     * {@link #tryBeginManualDualAssist} уже внутри {@code showPossibleCompletions}:
     * вложенный {@code compute} не должен начинать сессию заново (иначе рекурсия
     * {@code compute → tryBegin → showProposals → compute}).
     */
    private volatile boolean manualDualAssistOpening;
    /** COM-запрос таблицы слов уже отправлен для {@link #wordsTableCaret}. */
    private volatile boolean wordsTableFetchInFlight;
    /** H54: порядковый номер fetch words table (диагностика гонки callback). */
    private volatile int wordsTableFetchDiagSeq;
    /** Счётчик literal-open для H30 (fix10). */
    private volatile int literalOpenGen;
    private volatile long literalOpenStartedAtMs = -1;
    /** Browser creator уже применён в open-path literal (fix10). */
    private volatile boolean literalBrowserPrimed;
    /** {@code finishDeferredLiteralPopupSetup}: pin отложен после {@code selected()}. */
    private volatile boolean literalFinishPinPending;
    /** {@code false} от {@link #beginLiteralOpenTracking} до конца finish-path (fix10d). */
    private volatile boolean literalOpenSetupComplete;
    /** Snapshot ИР уже применён для caret (дедуп onWordsTablePrepared). */
    private volatile int irSnapshotAppliedCaret = -1;
    private volatile int irSnapshotAppliedIrCount = -1;
    /** Смена IR-only → merged full list — принудительный replace popup. */
    private volatile int irMergeGeneration;
    private volatile boolean irMergeGenerationBumpPending;
    /**
     * Флаг: сессия assist только что завершилась (assistSessionEnded уже вызван,
     * но proposal.apply() ещё не завершился). documentChanged, которое придёт
     * синхронно в этом же event-цикле, — это вставка proposal, а не ручной ввод.
     * asyncExec сбросит флаг после обработки текущего SWT-события.
     */
    private volatile boolean suppressDocumentAutoOpenAfterSession;
    /**
     * Место запроса автооткрытия, ожидающего расчёта премии контекста.
     */
    private int contextPremiumAutoOpenCaret = -1;
    /**
     * Закрытие окна из‑за устаревшего префикса: {@code assistSessionEnded} не должен
     * глушить автооткрытие на следующей букве (подавление нужно только после apply).
     */
    private volatile boolean skipAutoOpenSuppressForStaleClose;
    /**
     * Штатный {@code BslDocumentListener} на время apply: если {@code DataEvent.doIt}
     * упадёт до {@code addDocumentListener}, listener останется снятым — запомнили
     * экземпляр в aboutToBeChanged, чтобы вернуть на документ.
     */
    private volatile IDocumentListener pendingBslDocumentListener;
    /**
     * После insert: objects отфильтрованы (нет штатного ParametersHover) —
     * {@code executeCommand(InvocationParametersHover)}, если каретка внутри {@code ()}.
     */
    private volatile boolean pendingShowParamHintAfterInsert;
    private volatile int pendingParamHintDesiredCaret = -1;
    /** Набор параметров вставленного пункта — для подсказки до готовности модели. */
    private volatile org.eclipse.emf.ecore.EObject pendingParamHintSignature;
    private List<?> pendingParamHintPages = List.of();
    /**
     * Ввод {@code (} или {@code ,} — открыть подсказку параметров метода,
     * если она не открыта (багфикс штатной логики).
     */
    /** Идёт опрос готовности AST для показа подсказки параметров. */
    private volatile boolean paramHintPollActive;
    /** Позиция каретки для идущего опроса: её обновляют более поздние триггеры. */
    private volatile int paramHintPollDesired = -1;
    private volatile boolean pendingParamHintOnChar;
    private volatile int pendingParamHintOnCharCaret = -1;
    /**
     * {@code '('} — только скобка самого вызова, не группировка в выражении;
     * {@code ','} — внутри скобок вызова; {@code 0} — после вставки proposal.
     */
    private volatile char pendingParamHintKind;
    /** Последняя выделенная строка popup — для сдвига каретки после пробела у {@code =}. */
    private ICompletionProposal lastAssistSelection;
    private InsertedReceiver insertedReceiver;
    private AssistPriority popupValidationPriority;
    /** Поколение отложенного param hint — отмена повторного timerExec. */
    private final AtomicInteger paramHintPostGen = new AtomicInteger();
    /** Ссылка меняется только на UI; done публикует результат фонового чтения. */
    private ParamHintPreparation paramHintPreparation;

    private static final class ParamHintPreparation
    {
        final IXtextDocument document;
        final int generation;
        final int caret;
        final long stamp;
        final ParamHintHtmlModifier.PreparedParamHint hint;
        org.eclipse.core.runtime.jobs.Job job;
        volatile boolean done;
        String ast;
        /** Разбор, по которому считана подсказка, ещё не догнал текст документа. */
        volatile boolean modelStale;
        boolean used;

        ParamHintPreparation(IXtextDocument document, int generation, int caret, long stamp,
            ParamHintHtmlModifier.PreparedParamHint hint)
        {
            this.document = document;
            this.generation = generation;
            this.caret = caret;
            this.stamp = stamp;
            this.hint = hint;
        }
    }
    /** Автооткрытие assist (порт ИР ПриНажатииКлавишиАвтодополнение). */
    private volatile boolean completionAutoOpenPending;
    private volatile int completionAutoOpenCaret = -1;
    private volatile boolean completionAutoOpenEdtOpened;
    private volatile boolean completionAutoOpenIrScheduled;
    private final AtomicInteger completionAutoOpenScheduleGen = new AtomicInteger();
    private final AtomicInteger completionAutoOpenSeq = new AtomicInteger();
    private volatile int completionAutoOpenActiveSeq;
    private final VerifyKeyListener emptyProposalKeyListener = this::onEmptyProposalKey;
    private VerifyKeyListener completionAutoOpenVerifyListener;
    private IDocumentListener completionAutoOpenDocumentListener;
    private volatile boolean completionAutoOpenAwaitingLogged;
    private InputJumpProbe inputJumpProbe;
    /** Ворота показа: готовый список ждёт в них правильный скелет текста. */
    private final BackgroundShowGate showGate = new BackgroundShowGate(this);

    private static final int WORDS_TABLE_DEBOUNCE_MS = 200;
    /** Задержка flush pending recompute после literal-open (fix10). */
    private static final int LITERAL_OPEN_FLUSH_GUARD_MS = 200;
    /** Последний stamp документа при caret-событии (отличить ввод от стрелок). */
    private long lastCaretDocumentStamp = -1;
    /** Один timerExec на flush в guard-окне literal-open (не asyncExec-шторм). */
    private final AtomicInteger literalFlushTimerGen = new AtomicInteger();
    private volatile boolean literalFlushTimerActive;

    public static void install(SourceViewer viewer, ContentAssistant assistant,
                               SmartContentAssistProcessor processor, TextEditorFacade facade)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        Widget w = viewer.getTextWidget();
        if (!(w instanceof Control)) return;
        Control control = (Control) w;
        if (INSTALLED.containsKey(viewer))
            return;

        ContentAssistSessionReloader reloader =
            new ContentAssistSessionReloader(viewer, assistant, processor, facade);
        INSTALLED.put(viewer, reloader);
        control.setData(DATA_KEY, Boolean.TRUE);
        control.addDisposeListener(e -> releaseDisposedViewer(viewer, assistant));
        reloader.logInstallDiagnostics(viewer);
        ContentAssistDebug.log("install completionListener"); //$NON-NLS-1$
    }

    /** Снятие listener и флага (после {@link ContentAssistPatcher} → native assist). */
    public static void uninstall(SourceViewer viewer, ContentAssistant assistant)
    {
        ContentAssistSessionReloader reloader = INSTALLED.remove(viewer);
        if (reloader != null)
            reloader.detach();
        Widget widget = viewer != null ? viewer.getTextWidget() : null;
        if (widget instanceof Control control && !control.isDisposed())
            control.setData(DATA_KEY, null);
    }

    /** Виджет уже уничтожен: снять релоадер и отпустить документ в истории переходов. */
    private static void releaseDisposedViewer(SourceViewer viewer, ContentAssistant assistant)
    {
        IDocument document = viewer != null ? viewer.getDocument() : null;
        uninstall(viewer, assistant);
        if (document != null && !ContentAssistManager.openEditorHolds(document))
            ContentAssistManager.releaseNavigationDocument(document);
    }

    /** Отмена отложенных timerExec/param-hint перед закрытием EDT. */
    public static void prepareShutdown()
    {
        for (ContentAssistSessionReloader reloader :
                new java.util.ArrayList<>(INSTALLED.values()))
        {
            if (reloader != null)
                reloader.prepareShutdownInstance();
        }
    }

    private void prepareShutdownInstance()
    {
        paramHintPostGen.incrementAndGet();
        literalFlushTimerGen.incrementAndGet();
        literalFlushTimerActive = false;
        cancelCompletionAutoOpenTimers(completionAutoOpenActiveSeq, "shutdown"); //$NON-NLS-1$
        if (viewer == null)
            return;
        ContentAssistPopupSync.cancelSessionPopupSync(viewer);
        ContentAssistPopupSync.cancelFilterBarSetup(viewer);
        ContentAssistPopupSync.cancelCaretRecompute(viewer);
        if (assistant != null)
            ContentAssistPopupSync.hideProposalPopup(assistant);
    }

    private ContentAssistSessionReloader(SourceViewer viewer, ContentAssistant assistant,
                                         SmartContentAssistProcessor processor,
                                         TextEditorFacade facade)
    {
        this.viewer = viewer;
        this.assistant = assistant;
        this.processor = processor;
        this.facade = facade;
        this.bslEditor = facade instanceof BslTextEditorFacade bf ? bf.getBslEditor() : null;
        this.ctrlSpaceFilter = new CtrlSpaceFilter();
        this.displayFilterKey = "tormozit.ctrlSpaceFilter." + System.identityHashCode(viewer); //$NON-NLS-1$
        IInformationControlCreator installBrowserCreator =
            BslCompletionSideHintResolver.resolveAssistBrowserCreator(viewer);
        if (installBrowserCreator == null && bslEditor != null)
            installBrowserCreator =
                BslCompletionSideHintResolver.resolveAssistBrowserCreatorFromEditor(bslEditor);
        if (installBrowserCreator == null && bslEditor != null)
            installBrowserCreator = BslCompletionSideHintResolver
                .resolveAssistBrowserCreatorCold(bslEditor, viewer, processor).creator;
        if (installBrowserCreator == null && bslEditor != null)
            installBrowserCreator = BslCompletionSideHintResolver.primeRspHoverCreator(
                viewer, -1, bslEditor);
        if (installBrowserCreator != null)
        {
            this.assistBrowserCreator = installBrowserCreator;
            if (bslEditor != null)
                BslCompletionSideHintResolver.rememberEditorBrowserCreator(bslEditor, installBrowserCreator);
        }
this.completionListener = new CompletionListenerAdapter() {
            @Override
            public void assistSessionStarted(ContentAssistEvent event)
            {
                assistSessionStartedImpl(event);
            }

            private void assistSessionStartedImpl(ContentAssistEvent event)
            {
                ContentAssistDebug.resetValidateStats();
                SmartAssistFilterState.reset();
                ContentAssistPopupSync.applySideHintDelay(assistant);
                int caret = ContentAssistPopupSync.syncSessionOffsets(assistant, viewer);
                IDocument startDoc = viewer != null ? viewer.getDocument() : null;
                if (popupValidationPriority == null && supportsAssistSnapshot(startDoc))
                    popupValidationPriority = AssistPriority.beginValidationHold(startDoc);
                ContentAssistPopupSync.syncEqualsSpacePad(assistant, startDoc, caret);
                boolean inLiteral = caret >= 0
                    && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
                if (!event.isAutoActivated && inLiteral && !manualIrAssistPending
                    && !completionAutoOpenPending && !completionAutoOpenIrScheduled
                    && !processor.isIrOnlyManualMode()
                    && ComfortSettings.isReplaceListFiltersEnabled()
                    && IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) != null)
                {
tryBeginManualDualAssist(caret);
                }
                boolean inMember = false;
                if (caret >= 0 && !inLiteral && viewer.getDocument() != null)
                {
                    inMember = SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(
                        viewer.getDocument(), caret) >= 0;
                }
                if (!event.isAutoActivated && inMember
                    && ComfortSettings.isReplaceListFiltersEnabled()
                    && IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) != null)
                {
                    ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
}
                boolean literalManualSession = manualIrAssistPending && caret >= 0 && inLiteral;
                boolean manualDualSession = !event.isAutoActivated && caret >= 0
                    && caret == manualIrAssistCaret;
                boolean preserveLiteralIr = literalManualSession
                    || processor.isIrOnlyManualMode();
                boolean preserveAutoOpen = completionAutoOpenPending || completionAutoOpenEdtOpened;
                if (!manualDualSession && !preserveLiteralIr && !preserveAutoOpen)
                {
                    if (!processor.hasReadyFullListCacheForCaret(viewer, caret))
                        processor.invalidateCache();
                }
                ContentAssistPopupSync.clearSyncState();
                ContentAssistDebug.log("assistSessionStarted auto=" + event.isAutoActivated //$NON-NLS-1$
                    + " processor=" + processorName(event.processor)); //$NON-NLS-1$
                ACTIVE_ASSISTANT.set(assistant);
                ACTIVE_VIEWER.set(viewer);
                ACTIVE_PROCESSOR.set(processor);
                ACTIVE_RELOADER.set(ContentAssistSessionReloader.this);
                openSessionReloader = ContentAssistSessionReloader.this;
                boolean preserveWordsTable = caret >= 0 && wordsTableReady
                    && (caret == wordsTableCaret
                        || (manualIrAssistPending && wordsTableCaret == manualIrAssistCaret)
                        || (preserveAutoOpen && wordsTableCaret == completionAutoOpenCaret));
                int openGen = -1;
                if (inLiteral)
                {
                    if (literalOpenStartedAtMs < 0)
                        openGen = beginLiteralOpenTracking();
                    else
                        openGen = literalOpenGen;
                }
lastCaretDocumentStamp = -1;
                synchronized (pendingAfterWordsTable)
                {
                    pendingAfterWordsTable.clear();
                }

                if (viewer.getDocument() != null && caret >= 0)
                {
                    SmartFilterTracker.setCurrentFilter(
                        SmartContentAssistProcessor.computeIdentifierFilter(
                            viewer.getDocument(), caret));
                }

                boolean comfortListFilter = ComfortSettings.isReplaceListFiltersEnabled();
                if (!comfortListFilter)
                {
                    ContentAssistPopupSync.uninstallFilterTrackerPrepend(assistant);
                    SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
                }
                else
                {
                    SmartContentAssistProcessor.primeAssistContext(viewer, caret);
                    processor.onAssistSessionContextReady(viewer, caret);
                    ContentAssistPopupSync.installFilterTrackerPrepend(assistant, viewer);
                    installSessionCaretListener();
                    boolean autoOpenIrPending = completionAutoOpenIrScheduled
                        && caret == completionAutoOpenCaret;
                    if (!preserveWordsTable && !isWordsTableFetchInFlightForCaret(caret)
                        && !autoOpenIrPending && !processor.isIrOnlyManualMode())
                        scheduleWordsTablePreparation(caret);
                    if (autoOpenIrPending)
                    {
                        ContentAssistDebug.debugModeLog("H12", "assistSessionStarted", //$NON-NLS-1$ //$NON-NLS-2$
                            "skipDuplicateIrFetch", //$NON-NLS-1$
                            "{\"caret\":" + caret + ",\"autoOpenCaret\":" + completionAutoOpenCaret //$NON-NLS-1$ //$NON-NLS-2$
                                + ",\"build\":\"" + ContentAssistDebug.LITERAL_ASSIST_BUILD + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
                    }
                }

                if (comfortListFilter)
                {
                    // irOnly (литерал / старый auto): полный sync пропущен — только панель.
                    // Member-access auto с ИР идёт через memberEdtFirst (не irOnly) →
                    // scheduleSessionPopupSync → inplaceCollapse (сохраняет DataEvent).
                    boolean skipPopupSync = processor.isIrOnlyManualMode()
                        || (manualIrAssistPending && inLiteral && wordsTableReady);
                    if (!skipPopupSync)
                        ContentAssistPopupSync.scheduleSessionPopupSync(assistant, viewer, processor);
                    else
                        ContentAssistPopupSync.scheduleFilterBarSetup(assistant, viewer, processor);
                }
            }

            @Override
            public void assistSessionRestarted(ContentAssistEvent event)
            {
                // Перезапуск при перефильтрации синхронизирует окно, но не переключает фильтр.
                ContentAssistPopupSync.syncSessionOffsets(assistant, viewer);
            }

            @Override
            public void assistSessionEnded(ContentAssistEvent event)
            {
                assistSessionEndedImpl(event);
            }

            private void assistSessionEndedImpl(ContentAssistEvent event)
            {
                closePopupValidationPriority();
                viewer.removeVerifyKeyListener(emptyProposalKeyListener);
                boolean manualAwait = isManualIrAssistAwaitingWords();
                boolean closingStalePopup = ContentAssistPopupSync.isClosingStalePopup(assistant);
                boolean preserveOnEnd = closingStalePopup || manualAwait || isCompletionAutoOpenAwaitingIr();
                boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
                int endCaret = ContentAssistPopupSync.syncSessionOffsets(assistant, viewer);
                Display restoreDisplay = viewer != null && viewer.getTextWidget() != null
                    ? viewer.getTextWidget().getDisplay() : Display.getCurrent();
                if (restoreDisplay != null && !restoreDisplay.isDisposed())
                    restoreDisplay.asyncExec(ContentAssistPopupSync::restoreEqualsSpacePads);
                else
                    ContentAssistPopupSync.restoreEqualsSpacePads();
boolean inLiteral = endCaret >= 0
                    && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, endCaret);
                if (!inLiteral && !preserveOnEnd
                    && ContentAssistPopupSync.hasAssistBrowserSidePanel(assistant))
                {
                    IInformationControlCreator browserCreator = resolveFreshAssistBrowserCreator(endCaret);
                    if (browserCreator != null)
                    {
                        rememberAssistBrowserCreator(browserCreator);
                        BslCompletionSideHintResolver.rememberEditorBrowserCreator(
                            bslEditor, browserCreator);
                    }
                }
                if (!preserveOnEnd)
                {
                    finishIrAssistCommandProcessing();
                    cancelIrEvaluationIfConnected();
                }
                uninstallSessionCaretListener();
                ContentAssistPopupSync.cancelCaretRecompute(viewer);
                ContentAssistPopupSync.cancelSessionPopupSync(viewer);

                // proposal.apply() выполняется после assistSessionEnded — подавляем
                // авто-открытие, которое иначе сработало бы на вставленный текст.
                // Закрытие из‑за устаревшего префикса — не apply: следующая буква должна
                // снова открыть окно.
                if (closingStalePopup || skipAutoOpenSuppressForStaleClose)
                {
                    skipAutoOpenSuppressForStaleClose = false;
                    suppressDocumentAutoOpenAfterSession = false;
                }
                else
                {
                    suppressDocumentAutoOpenAfterSession = true;
                    Control suppressWidget = (Control) viewer.getTextWidget();
                    if (suppressWidget != null && !suppressWidget.isDisposed())
                    {
                        Display suppressDisplay = suppressWidget.getDisplay();
                        if (suppressDisplay != null && !suppressDisplay.isDisposed())
                        {
                            suppressDisplay.asyncExec(
                                () -> suppressDocumentAutoOpenAfterSession = false);
                        }
                    }
                }

                if (!preserveOnEnd)
                {
                    clearManualIrAssistState();
                    clearCompletionAutoOpenState("sessionEnd", completionAutoOpenActiveSeq); //$NON-NLS-1$
                    cancelCompletionAutoOpenTimers(completionAutoOpenActiveSeq, "sessionEnd"); //$NON-NLS-1$
                    manualDualPopupOpened = false;
                }

                ACTIVE_ASSISTANT.remove();
                ACTIVE_VIEWER.remove();
                ACTIVE_PROCESSOR.remove();
                ACTIVE_RELOADER.remove();
                if (openSessionReloader == ContentAssistSessionReloader.this)
                    openSessionReloader = null;
                if (!preserveOnEnd)
                {
                    wordsTableReady = false;
                    wordsTableCaret = -1;
                    pendingPopupRefresh = false;
                    pendingPopupRefreshIsIr = false;
                    irWordsRequestStartedAtMs = 0;
                    irAssistCommandOpen = false;
                    activeIrDisplayKey = null;
                    irCompletionSnapshot = null;
                    clearIrSideHintCaches();
                    clearLiteralOpenState();
                    synchronized (pendingAfterWordsTable)
                    {
                        pendingAfterWordsTable.clear();
                    }
                }

                ContentAssistPopupSync.uninstallFilterTrackerPrepend(assistant);
                ContentAssistPopupSync.clearPendingFilterToggleSelection();
                ContentAssistPopupSync.clearSyncState();
                ContentAssistDebug.log("assistSessionEnded processor=" //$NON-NLS-1$
                    + processorName(event.processor));
                if (!preserveOnEnd)
                    processor.invalidateCache();
                if (!closingStalePopup)
                    processor.exitIrOnlyManualMode();
                SmartFilterTracker.setCurrentFilter("");
                SmartAssistFilterState.reset();
                SmartContentAssistProcessor.clearLastComputeCaret();
                SmartContentAssistProcessor.clearValidateMatcherCache();
            }

            @Override
            public void selectionChanged(
                org.eclipse.jface.text.contentassist.ICompletionProposal proposal,
                boolean smartToggle)
            {
                lastAssistSelection = proposal;
                // JFace ставит свой слушатель при показе окна; уведомление о выборе
                // позволяет поставить наш перед ним, как в NaparnikAssistRow.
                if (SmartContentAssistProcessor.isEmptyPlaceholderProposal(proposal))
                    viewer.prependVerifyKeyListener(emptyProposalKeyListener);
                else
                    viewer.removeVerifyKeyListener(emptyProposalKeyListener);
                IDocument padDoc = viewer != null ? viewer.getDocument() : null;
                ContentAssistPopupSync.syncEqualsSpacePad(assistant, padDoc, modelCaretOffset());
                if (proposal == null)
                    return;
                org.eclipse.jface.text.contentassist.ICompletionProposal raw =
                    SmartContentAssistProcessor.unwrapProposal(proposal);
                if (!(raw instanceof IrCompletionProposal))
                {
                    clearIrSideHintPublishedKey();
                    return;
                }
                String cacheKey = BslCompletionSideHintResolver.resolveIrCacheKey(proposal);
                if (cacheKey == null || cacheKey.isEmpty())
                    return;
                if (cacheKey.equals(activeIrDisplayKey))
                    return;
                clearIrSideHintPublishedKey();
                cancelIrEvaluationIfConnected();
            }
        };
        assistant.addCompletionListener(completionListener);
        installCtrlSpaceFilter();
        installStyledTextKeyListener();
        installCompletionAutoOpenVerifyListener();
        installCompletionAutoOpenDocumentListener();
        installInputJumpProbe();
        installContentAssistCommandListener();
    }

    /** «Нет вариантов» закрывается по Enter без применения сохранённой каретки JFace. */
    private void onEmptyProposalKey(VerifyEvent event)
    {
        if (!event.doit || (event.character != '\r' && event.character != '\n')
            || !ContentAssistPopupSync.isPopupVisible(assistant)
            || !SmartContentAssistProcessor.isEmptyPlaceholderProposal(lastAssistSelection))
            return;
        event.doit = false;
        ContentAssistPopupSync.hideProposalPopup(assistant);
    }

    private void logInstallDiagnostics(SourceViewer sourceViewer)
    {
        Widget textWidget = viewer.getTextWidget();
}

    private void logInstallCreatorDiagnostics(SourceViewer sourceViewer, boolean installCreatorOk)
    {
}

    private void detach()
    {
        closePopupValidationPriority();
        if (openSessionReloader == this)
            openSessionReloader = null;
        if (ACTIVE_RELOADER.get() == this)
            ACTIVE_RELOADER.remove();
        if (ACTIVE_VIEWER.get() == viewer)
            ACTIVE_VIEWER.remove();
        if (ACTIVE_ASSISTANT.get() == assistant)
            ACTIVE_ASSISTANT.remove();
        if (ACTIVE_PROCESSOR.get() == processor)
            ACTIVE_PROCESSOR.remove();
        finishIrAssistCommandProcessing();
        cancelIrEvaluationIfConnected();
        uninstallCtrlSpaceFilter();
        uninstallStyledTextKeyListener();
        showGate.dispose();
        uninstallInputJumpProbe();
        uninstallCompletionAutoOpenVerifyListener();
        uninstallCompletionAutoOpenDocumentListener();
        uninstallSessionCaretListener();
        uninstallContentAssistCommandListener();
        if (viewer != null)
        {
            ContentAssistPopupSync.cancelCaretRecompute(viewer);
            ContentAssistPopupSync.cancelSessionPopupSync(viewer);
            ContentAssistPopupSync.cancelFilterBarSetup(viewer);
            viewer.removeVerifyKeyListener(emptyProposalKeyListener);
            NaparnikAssistRow.uninstall(viewer);
        }
        if (assistant != null)
        {
            ContentAssistPopupSync.uninstallFilterTrackerPrepend(assistant);
            BslExpectedTypePremiums.uninstallChoiceListener(assistant);
            assistant.removeCompletionListener(completionListener);
        }
    }

    private void cancelIrEvaluationIfConnected()
    {
        IRSession session = IrBslExpressionHtmlSupport.resolveConnectedSession(facade);
        if (session != null)
            IRSession.cancelActiveEvaluation(session);
    }

    private void finishIrAssistCommandProcessing()
    {
        IRSession session = IrBslExpressionHtmlSupport.resolveConnectedSession(facade);
        if (session == null || session.executor == null || session.executor.isShutdown())
            return;
        session.executor.submit(() -> IrBslCompletionSupport.finishAssistCommandProcessing(session));
    }

    private void installSessionCaretListener()
    {
        if (sessionCaretListener != null)
            return;
        if (!(viewer.getTextWidget() instanceof StyledText))
            return;
        StyledText text = (StyledText) viewer.getTextWidget();
        sessionCaretListener = this::onSessionCaretMoved;
        text.addCaretListener(sessionCaretListener);
    }

    private void uninstallSessionCaretListener()
    {
        if (sessionCaretListener == null)
            return;
        if (viewer.getTextWidget() instanceof StyledText)
        {
            StyledText text = (StyledText) viewer.getTextWidget();
            if (!text.isDisposed())
                text.removeCaretListener(sessionCaretListener);
        }
        sessionCaretListener = null;
    }

    private void installInputJumpProbe()
    {
        if (inputJumpProbe != null)
            return;
        if (!(viewer.getTextWidget() instanceof StyledText))
            return;
        StyledText text = (StyledText) viewer.getTextWidget();
        if (text.isDisposed())
            return;
        inputJumpProbe = new InputJumpProbe(this);
        inputJumpProbe.install(text);
    }

    private void uninstallInputJumpProbe()
    {
        if (inputJumpProbe == null)
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        inputJumpProbe.uninstall(text);
        inputJumpProbe = null;
    }

    private void onSessionCaretMoved(CaretEvent event)
    {
        onSessionCaretMovedImpl(event);
    }

    private void onSessionCaretMovedImpl(CaretEvent event)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        int caret = event.caretOffset;
        if (caret < 0)
            return;
        long docStamp = -1;
        IDocument doc = viewer.getDocument();
        if (doc instanceof IDocumentExtension4 ext4)
            docStamp = ext4.getModificationStamp();
        boolean typingMovedCaret = docStamp >= 0 && docStamp != lastCaretDocumentStamp;
        if (docStamp >= 0)
            lastCaretDocumentStamp = docStamp;
        SmartContentAssistProcessor.primeFilterTrackerOnly(viewer, caret);
        if (!ContentAssistPopupSync.isPopupVisible(assistant))
            return;
        // Закрытие «каретка встала перед (» — только для навигации (Ctrl+←/→, клик),
        // ради чего проверку и добавляли (issue 75). При наборе имени метода перед уже
        // существующей скобкой — «запрос.Выпо|(1);» — условие истинно на каждой букве
        // и гасило окно автодополнения.
        if (!typingMovedCaret && ContentAssistPopupSync.shouldClosePopupAtCaret(viewer, caret))
        {
            ContentAssistPopupSync.hideProposalPopup(assistant);
            return;
        }
        scheduleWordsTablePreparationDebounced(caret);
        if (typingMovedCaret)
            return;
        ContentAssistPopupSync.scheduleRecomputeOnCaretChange(assistant, viewer, processor);
    }

    private void scheduleWordsTablePreparationDebounced(int caret)
    {
        if (caret < 0)
            return;
        int gen = wordsTableDebounceGen.incrementAndGet();
        Control c = (Control) viewer.getTextWidget();
        if (c == null || c.isDisposed())
            return;
        Display display = c.getDisplay();
        if (display == null || display.isDisposed())
            return;
        display.timerExec(WORDS_TABLE_DEBOUNCE_MS, () -> {
            if (gen != wordsTableDebounceGen.get())
                return;
            if (!ContentAssistPopupSync.isPopupVisible(assistant))
                return;
            StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
            if (text == null || text.isDisposed())
                return;
            int liveCaret = modelCaretOffset();
            if (liveCaret < 0)
                return;
            if (wordsTableReady && liveCaret == wordsTableCaret)
                return;
            if (shouldSkipLiteralIrRefetch(liveCaret))
                return;
            scheduleWordsTablePreparation(liveCaret);
        });
    }

    private boolean shouldSkipLiteralIrRefetch(int caret)
    {
        if (!ContentAssistPopupSync.isPopupVisible(assistant))
            return false;
        if (completionAutoOpenPending || manualIrAssistPending)
            return false;
        if (!SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret))
            return false;
        return processor.isIrWordsResolvedForLiteralCaret(viewer, caret);
    }

    private void installCtrlSpaceFilter()
    {
        Control c = (Control) viewer.getTextWidget();
        if (c == null || c.isDisposed())
            return;
        Display display = c.getDisplay();
        if (display == null || display.isDisposed())
            return;
        if (display.getData(displayFilterKey) != null)
        {
            ctrlSpaceFilterInstalled = true;
            return;
        }
        display.addFilter(SWT.KeyDown, ctrlSpaceFilter);
        display.setData(displayFilterKey, ctrlSpaceFilter);
        ctrlSpaceFilterInstalled = true;
}

    private void uninstallCtrlSpaceFilter()
    {
        ctrlSpaceFilterInstalled = false;
        Display display = null;
        Widget widget = viewer == null ? null : viewer.getTextWidget();
        if (widget instanceof Control control && !control.isDisposed())
            display = control.getDisplay();
        if (display == null || display.isDisposed())
            display = Display.getCurrent();
        if (display == null || display.isDisposed())
            display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        Listener installed = (Listener) display.getData(displayFilterKey);
        if (installed != null)
            display.removeFilter(SWT.KeyDown, installed);
        else if (ctrlSpaceFilter != null)
            display.removeFilter(SWT.KeyDown, ctrlSpaceFilter);
        display.setData(displayFilterKey, null);
    }

    /**
     * Закрытый редактор больше не держит модель модуля: снимаются релоадер, фильтр
     * {@link Display} и слушатели автодополнения. Виджет уже уничтожен — фильтр всё равно
     * снимается, иначе он остаётся корнем кучи.
     *
     * @return документы снятых viewer-ов, чтобы вызывающий отпустил историю переходов
     */
    static List<IDocument> releaseClosedPart(IWorkbenchPart part)
    {
        if (part == null)
            return List.of();
        Control root = editorControl(part);
        List<SourceViewer> drop = new ArrayList<>();
        for (Map.Entry<SourceViewer, ContentAssistSessionReloader> entry
                : new ArrayList<>(INSTALLED.entrySet()))
        {
            if (holdsClosedPart(entry.getValue(), part, root))
                drop.add(entry.getKey());
        }
        List<IDocument> documents = new ArrayList<>();
        for (SourceViewer viewer : drop)
        {
            ContentAssistSessionReloader reloader = INSTALLED.get(viewer);
            IDocument document = viewer.getDocument();
            if (document != null)
                documents.add(document);
            ContentAssistant assistant = reloader == null ? null : reloader.assistant;
            uninstall(viewer, assistant);
        }
        return documents;
    }

    /** Документ ещё обслуживается живым релоадером (другой открытый редактор). */
    static boolean holdsDocument(IDocument document)
    {
        if (document == null)
            return false;
        for (ContentAssistSessionReloader reloader : INSTALLED.values())
        {
            if (reloader.viewer != null && reloader.viewer.getDocument() == document)
                return true;
        }
        return false;
    }

    private static boolean holdsClosedPart(ContentAssistSessionReloader reloader,
                                           IWorkbenchPart part, Control root)
    {
        if (reloader.bslEditor == part)
            return true;
        StyledText text = reloader.viewer != null
            && reloader.viewer.getTextWidget() instanceof StyledText widget ? widget : null;
        if (text != null && text.isDisposed())
            return true;
        return root != null && text != null && !text.isDisposed() && isInside(text, root);
    }

    private static Control editorControl(IWorkbenchPart part)
    {
        Object container = Global.getField(part, "container"); //$NON-NLS-1$
        if (container instanceof Control control && !control.isDisposed())
            return control;
        return null;
    }

    private static boolean isInside(Control control, Control root)
    {
        for (Control cursor = control; cursor != null && !cursor.isDisposed(); cursor = cursor.getParent())
            if (cursor == root)
                return true;
        return false;
    }

    private void installStyledTextKeyListener()
    {
        if (styledTextKeyListener != null)
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        if (text == null || text.isDisposed())
            return;
        styledTextKeyListener = this::onStyledTextKeyDown;
        text.addListener(SWT.KeyDown, styledTextKeyListener);
        styledTextKeyListenerInstalled = true;
    }

    private void uninstallStyledTextKeyListener()
    {
        styledTextKeyListenerInstalled = false;
        if (styledTextKeyListener == null)
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        if (text != null && !text.isDisposed())
            text.removeListener(SWT.KeyDown, styledTextKeyListener);
        styledTextKeyListener = null;
    }

    private void installCompletionAutoOpenVerifyListener()
    {
        if (completionAutoOpenVerifyListener != null)
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        if (text == null || text.isDisposed())
        {
            return;
        }
        completionAutoOpenVerifyListener = this::onVerifyKeyForCompletionAutoOpen;
        text.addVerifyKeyListener(completionAutoOpenVerifyListener);
    }

    private void uninstallCompletionAutoOpenVerifyListener()
    {
        if (completionAutoOpenVerifyListener == null)
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        if (text != null && !text.isDisposed())
            text.removeVerifyKeyListener(completionAutoOpenVerifyListener);
        completionAutoOpenVerifyListener = null;
    }

    private void installCompletionAutoOpenDocumentListener()
    {
        if (completionAutoOpenDocumentListener != null)
            return;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null)
        {
            return;
        }
        completionAutoOpenDocumentListener = new IDocumentListener() {
            @Override
            public void documentAboutToBeChanged(DocumentEvent event)
            {
                prepareStockLinkedModeBeforeAssistInsert(event);
                // До изменения: удаляемый текст ещё виден, по нему отличаем набор имени после
                // точки от правки в другом месте модуля.
                if (processor != null)
                    processor.dropListCachesOnEditOutsideName(event);
                if (inputJumpProbe != null)
                    inputJumpProbe.aboutToChange(event);
            }

            @Override
            public void documentChanged(DocumentEvent event)
            {
                logAssistTiming(event.getDocument(), "edit", System.nanoTime(), //$NON-NLS-1$
                    "offset=" + event.getOffset() + " removed=" + event.getLength() //$NON-NLS-1$ //$NON-NLS-2$
                        + " inserted=" + (event.getText() == null ? 0 : event.getText().length()) //$NON-NLS-1$
                        + " stamp=" + modificationStamp(event.getDocument())); //$NON-NLS-1$
                noteDocumentChangedForValidation(event);
                rememberInsertedReceiver(event);
                if (inputJumpProbe != null)
                    inputJumpProbe.documentChanged(event);
                resetAssistFilterPrefixOnNonFilterChar(event);
                scheduleEnsureBslDocumentListenerAfterAssistInsert(event);
                maybeShowParamHintOnChar();
                onDocumentChangedForCompletionAutoOpen(event);
                closePopupIfMemberContextGone(event);
                kickPopupFilterIfVisible();
            }
        };
        doc.addDocumentListener(completionAutoOpenDocumentListener);
        installAssistSyncValidationRestart();
        OrphanUnderlineRepair.install(viewer);
    }

    /**
     * Ввод при открытом окне: перефильтровку списка планирует JFace через
     * {@code Display.asyncExec}, и на большом модуле она ждёт очередь секундами (замер
     * 12.09.2026: буква «й» обновила список через 10 с). Запускаем ту же перефильтровку
     * таймером, не дожидаясь очереди.
     */
    private void kickPopupFilterIfVisible()
    {
        if (!ContentAssistPopupSync.isPopupVisible(assistant))
            return;
        if (Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get())
            || Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get()))
            return;
        ContentAssistPopupSync.kickPopupFilter(assistant, viewer);
    }

    /**
     * До штатного {@code BslDocumentListener.documentChanged} → {@code DataEvent.doIt}:
     * убрать из {@code objects} EObject без {@link IResourceServiceProvider} (NPE в
     * {@code BslCommentUiUtils.parseTemplateComment}), чтобы {@code LinkedModeUI.enter()}
     * отработал штатно. Запомнить listener на случай throw до re-add.
     */
    private void prepareStockLinkedModeBeforeAssistInsert(DocumentEvent event)
    {
        pendingBslDocumentListener = null;
        pendingShowParamHintAfterInsert = false;
        pendingParamHintDesiredCaret = -1;
        pendingParamHintSignature = null;
        pendingParamHintPages = List.of();
        if (event == null || event.getDocument() == null || event.getText() == null)
            return;
        String text = event.getText();
        boolean hasParen = text.indexOf('(') >= 0;
        boolean insertInProgress = isAssistProposalInsertInProgress();
        boolean irApply = Boolean.TRUE.equals(
            SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get());
        if (hasParen && text.length() > 1)
        {
            IDocument doc = event.getDocument();
            ICompletionProposal applying = SmartCompletionProposal.proposalBeingApplied(doc);
            Global.tempLog("bsl-insert-caret", "insert doc=" + System.identityHashCode(doc) //$NON-NLS-1$ //$NON-NLS-2$
                + " offset=" + event.getOffset() + " length=" + text.length() + " assist=" + insertInProgress //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " ir=" + irApply + " proposal=" + (applying == null ? "none" : applying.getClass().getName())); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
        if (text.length() > 1)
            scheduleEqualsSpacePadAfterInsert(event);
        if (!insertInProgress && !hasParen)
            return;
        if (!insertInProgress)
        {
            return;
        }
        // ИР-вставка: не трогать EDT DataEvent/LinkedMode (ключ Структура() после trim).
        if (irApply)
        {
            boolean replaceParent = Boolean.TRUE.equals(
                SmartCompletionProposal.IR_REPLACE_PARENT_APPLY.get());
            if (replaceParent && hasParen)
            {
                int open = text.indexOf('(');
                pendingShowParamHintAfterInsert = true;
                pendingParamHintDesiredCaret = open >= 0 ? event.getOffset() + open + 1 : -1;
                scheduleParamHintAfterInsert();
            }
            return;
        }
        if (text.isEmpty() || !hasParen)
            return;
        IDocument doc = event.getDocument();
        int desiredCaret = event.getOffset() + text.indexOf('(') + 1;
        ICompletionProposal applying = SmartCompletionProposal.proposalBeingApplied(doc);
        pendingParamHintSignature = ParamHintHtmlModifier.insertionSignature(applying);
        DataEventDiag before = readDataEventDiag(findBslDocumentListener(doc), text);
        SmartContentAssistProcessor.ensureCtorDataEventForInsert(event);
        IDocumentListener bslListener = findBslDocumentListener(doc);
        if (bslListener == null)
        {
            if (ParamHintHtmlModifier.hasInsertionParameters(pendingParamHintSignature))
                scheduleParamHintForExistingCall(desiredCaret);
            Global.tempLog("bsl-insert-caret", "prepare doc=" + System.identityHashCode(doc) //$NON-NLS-1$ //$NON-NLS-2$
                + " offset=" + event.getOffset() + " listener=missing before=" + before); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        pendingBslDocumentListener = bslListener;
        clearProposalPositionChoices(bslListener, text);
        sanitizeDataEventObjectsWithoutRsp(bslListener, text);
        DataEventDiag after = readDataEventDiag(bslListener, text);
        Global.tempLog("bsl-insert-caret", "prepare doc=" + System.identityHashCode(doc) //$NON-NLS-1$ //$NON-NLS-2$
            + " offset=" + event.getOffset() + " desired=" + desiredCaret //$NON-NLS-1$ //$NON-NLS-2$
            + " before=" + before + " after=" + after); //$NON-NLS-1$ //$NON-NLS-2$
        if (!after.hasKey)
        {
            // Для пункта EDT не завела DataEvent под текст вставки (в карте только чужая
            // запись) — штатной LinkedMode-подсказки не будет. Показываем свою, если у
            // сигнатуры пункта есть параметры (без параметров — не показывать, issue 557).
            ICompletionProposal selected = lastAssistSelection;
            if (selected == null)
                selected = ContentAssistPopupSync.peekSelectedProposal(assistant);
            if (pendingParamHintSignature == null)
                pendingParamHintSignature = ParamHintHtmlModifier.insertionSignature(selected);
            if (ParamHintHtmlModifier.hasInsertionParameters(pendingParamHintSignature))
                scheduleParamHintForExistingCall(desiredCaret);
        }
        // Штатный ParametersHover строится из objects; если все отфильтрованы
        // (прикладной метод / bm:// без RSP) — подсказку параметров откроем сами.
        // В поле кода BSL нашу подсказку показываем сразу после вставки метода, не
        // дожидаясь первой запятой: автоподсказка LinkedMode живёт без каретного
        // слушателя и на запятой гаснет, после чего показ ждёт готовности AST (в логе
        // 21:55:20 — 512 мс) и пользователь видит дыру. Наша встаёт один раз, дальше
        // параметры переключает штатный CustomCaretListener, мгновенно.
        // allInfo — список LinkedPosition, которые сам EDT формирует под редактируемые
        // параметры вызова (BslProposalProvider$DataEvent.doIt заводит слушателя только
        // при allInfo непустом). Пуст — значит редактировать нечего (вызов без параметров,
        // напр. ТекущаяДата()) — своей подсказкой это не подменять, иначе показывается
        // виртуальный параметр там, где параметров нет вовсе (issue 557).
        if (after.allInfoSize > 0)
        {
            pendingShowParamHintAfterInsert = true;
            pendingParamHintDesiredCaret = desiredCaret;
        }
        // Штатную автоподсказку LinkedMode снимаем не здесь, а только после того, как
        // показана наша (см. runInvocationParametersHoverCommand): иначе при любом
        // промахе нашего показа пользователь остаётся вообще без подсказки — так и вышло
        // с вводом «(» (лог 00:59:15: dropped → poll.skip caretMismatch → пусто).
        scheduleDropLinkedModeHintAfterDoIt(doc, event.getOffset(), text);
    }

    /** Подсказка параметров после вставки, для которой штатный DataEvent не поднимается. */
    void scheduleParamHintForExistingCall(int desiredCaret)
    {
        pendingShowParamHintAfterInsert = true;
        pendingParamHintDesiredCaret = desiredCaret;
        pendingParamHintKind = 0;
        if (pendingParamHintSignature == null && viewer != null)
            pendingParamHintSignature = ParamHintHtmlModifier.insertionSignature(
                SmartCompletionProposal.proposalBeingApplied(viewer.getDocument()));
        scheduleParamHintAfterInsert();
    }

    private void scheduleParamHintAfterInsert()
    {
        if (!pendingShowParamHintAfterInsert || pendingParamHintDesiredCaret < 0)
            return;
        StyledText widget = viewer != null ? viewer.getTextWidget() : null;
        Display display = widget != null && !widget.isDisposed() ? widget.getDisplay() : null;
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(this::maybeShowParamHintAfterInsert);
    }

    /**
     * Подавить popup локальных переменных: {@code ProposalPosition.getChoices()} → пустой массив.
     * Штатный {@code BslSelectionChangedListener} иначе открывает список choices рядом с
     * {@code ParametersHoverInfoControl}.
     *
     * @return число очищенных ProposalPosition
     */
    private static int clearProposalPositionChoices(IDocumentListener bslListener,
        String replacementText)
    {
        if (bslListener == null || replacementText == null)
            return 0;
        try
        {
            Field mapField = bslListener.getClass().getDeclaredField("map"); //$NON-NLS-1$
            mapField.setAccessible(true);
            Object mapObj = mapField.get(bslListener);
            if (!(mapObj instanceof Map<?, ?> map))
                return 0;
            Object dataEvent = map.get(replacementText);
            if (dataEvent == null)
                return 0;
            Field allInfoField = dataEvent.getClass().getDeclaredField("allInfo"); //$NON-NLS-1$
            allInfoField.setAccessible(true);
            Object allInfoObj = allInfoField.get(dataEvent);
            if (!(allInfoObj instanceof List<?> allInfo) || allInfo.isEmpty())
                return 0;
            Field proposalsField = ProposalPosition.class.getDeclaredField("fProposals"); //$NON-NLS-1$
            proposalsField.setAccessible(true);
            int cleared = 0;
            ICompletionProposal[] empty = new ICompletionProposal[0];
            for (Object pos : allInfo)
            {
                if (!(pos instanceof ProposalPosition position))
                    continue;
                if (BslTypeCatalog.suppressDeferredConstructorChoices(position))
                {
                    cleared++;
                    continue;
                }
                Object current = proposalsField.get(pos);
                if (current instanceof ICompletionProposal[] arr && arr.length == 0)
                    continue;
                proposalsField.set(pos, empty);
                cleared++;
            }
            return cleared;
        }
        catch (Exception ex)
        {
            ContentAssistDebug.debugModeLog("H-INSERT", "clearProposalChoices", "error", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                "{\"ex\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(ex)) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
            return 0;
        }
    }

    /**
     * Ввод {@code (} или {@code ,}: открыть подсказку параметров метода,
     * если она не открыта (аналогично {@link #maybeShowParamHintAfterInsert}).
     * {@code (} — только скобка самого вызова, не группировка в выражении.
     */
    private void maybeShowParamHintOnChar()
    {
        if (!pendingParamHintOnChar)
            return;
        pendingParamHintOnChar = false;
        int caret = pendingParamHintOnCharCaret;
        pendingParamHintOnCharCaret = -1;
        boolean applyInProgress =
            Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get());
        boolean hoverVisible = isParamHoverShellVisible() || isParamHoverInfoControlVisible();
        // В модуле видимая подсказка с CustomCaretListener сама переключает параметр —
        // новый показ и «починка» геометрии на каждый символ не нужны (вспышки).
        boolean hoverBlocks = hoverVisible && !isExpressionFieldViewer();
        if (caret < 0 || applyInProgress || suppressDocumentAutoOpenAfterSession || hoverBlocks)
        {
            pendingParamHintKind = 0;
            return;
        }
        pendingShowParamHintAfterInsert = true;
        pendingParamHintDesiredCaret = caret;
        // Если LinkedMode успел показать свою — снимаем: показываем только нашу.
        forceRemoveLinkedModeParamHintListeners();
        maybeShowParamHintAfterInsert();
    }

    /**
     * Для прикладных методов (objects отфильтрованы) штатный ParametersHover из LinkedMode
     * не поднимается. Ждём AST ({@code Invocation} у каретки), затем один
     * {@code executeCommand(InvocationParametersHover)}.
     */
    private void maybeShowParamHintAfterInsert()
    {
        boolean pending = pendingShowParamHintAfterInsert;
        int desired = pendingParamHintDesiredCaret;
        int modelCaret = modelCaretOffset();
        if (!pending)
        {
            return;
        }
        pendingShowParamHintAfterInsert = false;
        pendingParamHintDesiredCaret = -1;
        final char hintKind = pendingParamHintKind;
        pendingParamHintKind = 0;
        org.eclipse.emf.ecore.EObject insertedSignature = pendingParamHintSignature;
        pendingParamHintSignature = null;
        List<?> insertedPages = pendingParamHintPages;
        pendingParamHintPages = List.of();
        if (desired < 0)
        {
            return;
        }
        // LinkedMode-автоподсказку снимаем синхронно до опроса: иначе первый тик
        // видит чужое окно и раньше выходил (см. poll.dismissHover).
        forceRemoveLinkedModeParamHintListeners();
        if (isParamHoverShellVisible() || isParamHoverInfoControlVisible())
            ParamHintHtmlModifier.dismissAllVisible();
        // Каретка ещё после «)» — подвинем до старта опроса (не ждать async1).
        if (modelCaret != desired && viewer != null)
        {
            IDocument hintDoc = viewer.getDocument();
            int insertEnd = -1;
            try
            {
                if (hintDoc != null && desired > 0 && desired <= hintDoc.getLength()
                    && hintDoc.getChar(desired - 1) == '(')
                {
                    int close = desired;
                    while (close < hintDoc.getLength() && hintDoc.getChar(close) != ')')
                        close++;
                    if (close < hintDoc.getLength())
                        insertEnd = close + 1;
                }
            }
            catch (Exception ignored)
            {
            }
            // Только после вставки предложения (hintKind == 0). При наборе «(» или «,»
            // мы здесь внутри уведомления об изменении документа: у поля выражения
            // (инспектор, точка останова) документ виджета — ProjectionDocument, он ещё
            // не обновлён, и setSelectedRange падает с IllegalArgumentException
            // (Index out of bounds), унося с собой весь показ подсказки — подсказка по
            // «,» гасла и не возвращалась, по «(» не открывалась вовсе. Каретка виджета
            // догоняет набранный символ сама, к началу опроса (см. подстройку каретки
            // в pollAstReadyThenShowParamHint).
            if (hintKind == 0 && (isExpressionFieldViewer() || modelCaret == insertEnd))
            {
                try
                {
                    viewer.setSelectedRange(desired, 0);
                    modelCaret = modelCaretOffset();
                }
                catch (RuntimeException ex)
                {
                }
            }
        }
        StyledText widget = viewer != null ? viewer.getTextWidget() : null;
        Display display = widget != null && !widget.isDisposed() ? widget.getDisplay() : null;
        if (display == null || display.isDisposed())
        {
            return;
        }
        boolean fromCompletion = hintKind == 0 && modelCaret == desired && !isExpressionFieldViewer();
        boolean shown = false;
        if (fromCompletion)
        {
            long started = System.nanoTime();
            shown = ParamHintHtmlModifier.showProvisionalParamHint(viewer, desired - 1, insertedPages);
            logAssistTiming(viewer.getDocument(), "paramHintFromInsert", System.nanoTime(), //$NON-NLS-1$
                "caret=" + modelCaret + " target=" + desired + " signature=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + (insertedSignature == null ? "none" : insertedSignature.eClass().getName()) //$NON-NLS-1$
                    + " pages=" + insertedPages.size() + " shown=" + shown //$NON-NLS-1$ //$NON-NLS-2$
                    + " elapsedNs=" + (System.nanoTime() - started)); //$NON-NLS-1$
        }
        // Опрос уже идёт (например, начатый при вставке метода) — не начинаем новый:
        // инкремент поколения убил бы предыдущий, и ожидание готовности AST началось бы
        // заново. Достаточно передать ему новую позицию каретки (лог 22:00:59: запятая
        // обнуляла опрос вставки и добавляла ещё 532 мс).
        if (paramHintPollActive)
        {
            paramHintPollDesired = desired;
            return;
        }
        final int desiredCaret = desired;
        paramHintPollDesired = desired;
        paramHintPollActive = true;
        final int gen = paramHintPostGen.incrementAndGet();
        if (fromCompletion && !shown && insertedSignature != null)
            loadInsertionParamHint(insertedSignature, desiredCaret, gen, display);
        final long startedMs = System.currentTimeMillis();
        display.timerExec(0,
            () -> pollAstReadyThenShowParamHint(desiredCaret, gen, 0, startedMs, 0L, hintKind));
    }

    private void loadInsertionParamHint(EObject signature, int caret, int generation, Display display)
    {
        IDocument doc = viewer.getDocument();
        long stamp = paramHintDocumentStamp(doc);
        var hint = ParamHintHtmlModifier.captureParamHint(viewer);
        if (hint == null)
            return;
        org.eclipse.core.runtime.jobs.Job job = org.eclipse.core.runtime.jobs.Job.createSystem(
            "Комфорт: описание параметров выбранного пункта", monitor -> { //$NON-NLS-1$
                try
                {
                    List<?> pages = hint.readInsertionPages(signature);
                    logAssistTiming(doc, "paramHintInsertionPages", System.nanoTime(), //$NON-NLS-1$
                        "caret=" + caret + " pages=" + pages.size()); //$NON-NLS-1$ //$NON-NLS-2$
                    if (!pages.isEmpty() && !display.isDisposed())
                        display.asyncExec(() -> {
                            if (generation == paramHintPostGen.get() && viewer.getDocument() == doc
                                && paramHintDocumentStamp(doc) == stamp && modelCaretOffset() == caret
                                && !isAnyParamHintShellVisible() && !isParamHoverInfoControlVisible())
                                ParamHintHtmlModifier.showProvisionalParamHint(viewer, caret - 1, pages);
                        });
                }
                catch (RuntimeException | LinkageError failure)
                {
                    Global.tempLogException("bsl-insert-caret", "insert documentation", failure); //$NON-NLS-1$ //$NON-NLS-2$
                }
            });
        job.setPriority(org.eclipse.core.runtime.jobs.Job.INTERACTIVE);
        job.schedule();
    }

    private static final int PARAM_HINT_AST_POLL_MS = 20;
    /**
     * Штатный показ после {@code ,} на огромном модуле сам запускает linking.
     * Первый проход часто пустой; повтор — когда модель уже досчитана.
     */
    private static final int PARAM_HINT_AST_TIMEOUT_MS = 2500;
    /** Ожидание модели, пока видна предварительная подсказка по сигнатуре пункта. */
    private static final int PARAM_HINT_PROVISIONAL_TIMEOUT_MS = 30_000;
    /** Пауза между повторными показами, чтобы не долбить readOnly каждые 20 мс. */
    private static final int PARAM_HINT_RETRY_MS = 200;

    /**
     * Ждём {@code resolveObject} (им EDT собирает подсказку), не
     * {@code getFeatureEntries}. Если окна нет — повтор до таймаута.
     * {@code hintKind}: {@code '('} — только скобка самого вызова; {@code ','} —
     * внутри скобок вызова; {@code 0} — после вставки proposal (как раньше).
     */
    private void pollAstReadyThenShowParamHint(int desiredCaretStart, int gen, int attempt,
        long startedMs, long lastExecMs, char hintKind)
    {
        if (gen != paramHintPostGen.get())
        {
            paramHintPollActive = false;
            return;
        }
        if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument doc))
            return;
        StyledText widget = viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return;
        int desired = paramHintPollDesired >= 0 ? paramHintPollDesired : desiredCaretStart;
        int live = modelCaretOffset();
        if (live >= 0 && Math.abs(live - desired) <= 1)
            desired = live;
        final int caret = desired;
        long stamp = paramHintDocumentStamp(doc);
        ParamHintPreparation prepared = paramHintPreparation;
        boolean matches = prepared != null && prepared.document == doc && prepared.generation == gen
            && prepared.caret == caret && prepared.stamp == stamp;
        if (!matches || prepared.used)
        {
            if (prepared != null && !prepared.done)
            {
                prepared.job.cancel();
                deferParamHintForModel(caret, gen, attempt, startedMs, lastExecMs, hintKind);
                return;
            }
            ParamHintHtmlModifier.PreparedParamHint hint = ParamHintHtmlModifier.captureParamHint(viewer);
            if (hint == null)
            {
                paramHintPollActive = false;
                paramHintPollDesired = -1;
                return;
            }
            ParamHintPreparation request = new ParamHintPreparation(doc, gen, caret, stamp, hint);
            request.job = org.eclipse.core.runtime.jobs.Job.create("Комфорт: подготовка подсказки параметров", monitor -> { //$NON-NLS-1$
                java.util.function.BooleanSupplier obsolete = () -> monitor.isCanceled()
                    || gen != paramHintPostGen.get() || paramHintDocumentStamp(doc) != request.stamp;
                try
                {
                    readOnlyPeekAstLowPriority(doc, monitor, resource -> {
                        if (resource == null || obsolete.getAsBoolean())
                            return null;
                        request.modelStale = isParseBehindDocument(resource, doc);
                        if (!request.modelStale && !obsolete.getAsBoolean())
                        {
                            request.ast = describeInvocationAt(caret, doc, resource);
                            request.hint.compute(resource, caret);
                        }
                        return null;
                    });
                    return org.eclipse.core.runtime.Status.OK_STATUS;
                }
                catch (Exception e)
                {
                    return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                }
                finally
                {
                    logAssistTiming(doc, "paramHintSnapshot", System.nanoTime(), "caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                        + " stale=" + request.modelStale + " ready=" + request.hint.isReady() //$NON-NLS-1$ //$NON-NLS-2$
                        + " canceled=" + monitor.isCanceled()); //$NON-NLS-1$
                    request.done = true;
                }
            });
            request.job.setSystem(true);
            request.job.setPriority(org.eclipse.core.runtime.jobs.Job.INTERACTIVE);
            request.job.addJobChangeListener(new org.eclipse.core.runtime.jobs.JobChangeAdapter()
            {
                @Override
                public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    // Отмена ещё не запущенного задания не входит в run/finally.
                    request.done = true;
                }
            });
            paramHintPreparation = prepared = request;
            request.job.schedule(matches ? PARAM_HINT_RETRY_MS : 0);
        }
        if (!prepared.done)
        {
            if (System.currentTimeMillis() - startedMs >= PARAM_HINT_AST_TIMEOUT_MS)
                prepared.job.cancel();
            deferParamHintForModel(caret, gen, attempt, startedMs, lastExecMs, hintKind);
            return;
        }
        if (prepared.ast == null || !prepared.hint.isReady())
        {
            prepared.used = true;
            deferParamHintForModel(caret, gen, attempt, startedMs, lastExecMs, hintKind);
            return;
        }
        pollAstReadyThenShowParamHintInternal(caret, gen, attempt, startedMs, lastExecMs, hintKind, prepared);
    }

    private static long paramHintDocumentStamp(IDocument doc)
    {
        return doc instanceof IDocumentExtension4 stamped ? stamped.getModificationStamp() : doc.getLength();
    }

    /** Попытаться удержать готовую модель, не вставая в очередь за разбором. */
    private static boolean tryBeginAssistSnapshotHold(org.eclipse.core.runtime.jobs.Job sync)
    {
        if (sync == null)
            return false;
        org.eclipse.core.runtime.jobs.ISchedulingRule rule = syncHoldRule(sync);
        synchronized (rule)
        {
            if (sync.getRule() != rule)
            {
                if (sync.getState() != org.eclipse.core.runtime.jobs.Job.NONE)
                    return false;
                try
                {
                    sync.setRule(rule);
                }
                catch (RuntimeException e)
                {
                    // EDT успела поставить задание между проверкой состояния и setRule.
                    return false;
                }
            }
        }
        org.eclipse.core.runtime.jobs.IJobManager manager = org.eclipse.core.runtime.jobs.Job.getJobManager();
        org.eclipse.core.runtime.NullProgressMonitor noWait = new org.eclipse.core.runtime.NullProgressMonitor();
        noWait.setCanceled(true);
        try
        {
            // Проверено в ImplicitJobs.begin/ThreadJob.joinRun: свободное правило
            // берётся сразу; при конфликте отмена проверяется до начала ожидания.
            manager.beginRule(rule, noWait);
            traceHoldAcquired(System.nanoTime(), "snapshot", sync); //$NON-NLS-1$
            return true;
        }
        catch (org.eclipse.core.runtime.OperationCanceledException e)
        {
            // ImplicitJobs.begin регистрирует ThreadJob и при отмене (finally).
            // Снять незавершённый beginRule нужно и в этом случае.
            manager.endRule(rule);
            return false;
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    private void deferParamHintForModel(int desiredCaret, int gen, int attempt, long startedMs,
        long lastExecMs, char hintKind)
    {
        long waitMs = System.currentTimeMillis() - startedMs;
        // Предварительная подсказка уже видна — модель ждём дольше: проверка EDT держит документ
        // секундами, а без замены подсказка останется без уточнения.
        boolean expired = ParamHintHtmlModifier.isProvisionalParamHintVisible()
            ? waitMs >= PARAM_HINT_PROVISIONAL_TIMEOUT_MS : waitMs >= PARAM_HINT_AST_TIMEOUT_MS;
        StyledText st = viewer != null ? viewer.getTextWidget() : null;
        if (expired || st == null || st.isDisposed())
        {
            paramHintPollActive = false;
            paramHintPollDesired = -1;
            return;
        }
        st.getDisplay().timerExec(PARAM_HINT_AST_POLL_MS,
            () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs, lastExecMs, hintKind));
    }

    private void pollAstReadyThenShowParamHintInternal(int desiredCaretStart, int gen, int attempt,
        long startedMs, long lastExecMs, char hintKind, ParamHintPreparation prepared)
    {
        if (gen != paramHintPostGen.get())
        {
            paramHintPollActive = false;
            return;
        }
        // Позиция могла уехать, пока ждали AST (пользователь набрал запятую): берём
        // актуальную, а не ту, с которой опрос начинался.
        int desiredResolved = paramHintPollDesired >= 0 ? paramHintPollDesired : desiredCaretStart;
        StyledText st = viewer != null ? viewer.getTextWidget() : null;
        Display display = st != null && !st.isDisposed() ? st.getDisplay() : null;
        if (display == null || display.isDisposed())
            return;
        int caret = modelCaretOffset();
        long waitMs = System.currentTimeMillis() - startedMs;
        if (caret >= 0 && caret != desiredResolved && Math.abs(caret - desiredResolved) <= 1)
        {
            // Позицию мы вычисляем в слушателе документа (модельная, сразу после
            // вставленного символа), а каретка виджета к этому моменту ещё не сдвинулась —
            // отсюда расхождение ровно в один символ, из-за которого показ по «(» ждал
            // до таймаута и не срабатывал (лог 00:59:18: caret=281 desired=282).
            desiredResolved = caret;
            paramHintPollDesired = caret;
        }
        final int desiredCaret = desiredResolved;
        if (caret != desiredCaret)
        {
            if (waitMs < PARAM_HINT_AST_TIMEOUT_MS)
            {
                display.timerExec(PARAM_HINT_AST_POLL_MS,
                    () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                        lastExecMs, hintKind));
                return;
            }
            paramHintPollActive = false;
            paramHintPollDesired = -1;
            return;
        }
        // Чужую/криво позиционированную подсказку (в т.ч. в навигаторе) снимаем всегда:
        // isParamHoverShellVisible специально игнорирует окна дальше 600px от каретки,
        // поэтому «вспышка в навигаторе» для опроса была невидима и открывалась вторая.
        // Предварительную подсказку по сигнатуре пункта держим до замены подсказкой по модели.
        if ((isAnyParamHintShellVisible() || isParamHoverInfoControlVisible())
            && !ParamHintHtmlModifier.isProvisionalParamHintVisible())
        {
            removeLinkedModeParamHintListeners();
            ParamHintHtmlModifier.dismissAllVisible();
        }
        // После автооткрытого списка shell попапа ещё активен / фокус не в StyledText —
        // штатный computeLocation тогда сажает окно у левого края монитора (навигатор).
        // Ручной Ctrl+Space этой гонки почти не даёт. Ждём фокус, закрытие попапа и
        // согласованные display-координаты каретки.
        if (hintKind == 0)
        {
            boolean assistOpen = ContentAssistPopupSync.isPopupVisible(assistant);
            boolean focused = st.isFocusControl();
            boolean caretReady = ParamHintHtmlModifier.isCaretDisplayReady(st);
            if ((assistOpen || !focused || !caretReady) && waitMs < PARAM_HINT_AST_TIMEOUT_MS)
            {
                if (!focused)
                    st.setFocus();
                display.timerExec(PARAM_HINT_AST_POLL_MS,
                    () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                        lastExecMs, hintKind));
                return;
            }
        }
        String astAt = prepared.ast;
        boolean ownOpen = isOwnCallOpenParen(astAt, desiredCaret);
        boolean callCovers = astHasCallNode(astAt) && nodeEndCoversCaret(astAt, desiredCaret);
        boolean astReady = isAstDescriptionReady(astAt)
            && (hintKind == '(' ? ownOpen : nodeEndCoversCaret(astAt, desiredCaret));
        if (hintKind == '(' && ownOpen && isQueryOperatorOpenParen(desiredCaret))
            astReady = true;
        if (prepared.modelStale)
            astReady = false;
        // Разбор может догнать документ без изменения его stamp. Повторный опрос
        // обязан подготовить новый ответ, а не ждать с тем же отрицательным AST.
        if (!astReady || (hintKind == ',' && !callCovers))
            prepared.used = true;
        waitMs = System.currentTimeMillis() - startedMs;
        if (hintKind == '(' && !ownOpen)
        {
            if (waitMs < PARAM_HINT_AST_TIMEOUT_MS)
            {
                display.timerExec(PARAM_HINT_AST_POLL_MS,
                    () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                        lastExecMs, hintKind));
                return;
            }
            paramHintPollActive = false;
            paramHintPollDesired = -1;
            return;
        }
        if (hintKind == ',' && !callCovers)
        {
            if (waitMs < PARAM_HINT_AST_TIMEOUT_MS)
            {
                display.timerExec(PARAM_HINT_AST_POLL_MS,
                    () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                        lastExecMs, hintKind));
                return;
            }
            paramHintPollActive = false;
            paramHintPollDesired = -1;
            return;
        }
        if (!astReady && waitMs < PARAM_HINT_AST_TIMEOUT_MS)
        {
            display.timerExec(PARAM_HINT_AST_POLL_MS,
                () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                    lastExecMs, hintKind));
            return;
        }
        long now = System.currentTimeMillis();
        boolean retryWait = lastExecMs > 0 && now - lastExecMs < PARAM_HINT_RETRY_MS
            && waitMs < PARAM_HINT_AST_TIMEOUT_MS;
        if (retryWait)
        {
            display.timerExec(PARAM_HINT_RETRY_MS,
                () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                    lastExecMs, hintKind));
            return;
        }
        prepared.used = true;
        runInvocationParametersHoverCommand(desiredCaret, gen, prepared);
        if (isParamHoverShellVisible() || isParamHoverInfoControlVisible())
        {
            paramHintPollActive = false;
            paramHintPollDesired = -1;
            return;
        }
        // Открылось у левого края / гигант — сжать и подвинуть, не мигать dismiss.
        Shell far = findParamHintShell(false);
        if (far != null && !far.isDisposed())
        {
            ParamHintHtmlModifier.ensureParamHintShellGeometry(far, st);
            if (isParamHoverShellVisible())
            {
                paramHintPollActive = false;
                paramHintPollDesired = -1;
                return;
            }
        }
        waitMs = System.currentTimeMillis() - startedMs;
        if (waitMs >= PARAM_HINT_AST_TIMEOUT_MS)
        {
            paramHintPollActive = false;
            paramHintPollDesired = -1;
        }
        if (waitMs < PARAM_HINT_AST_TIMEOUT_MS)
        {
            display.timerExec(PARAM_HINT_RETRY_MS,
                () -> pollAstReadyThenShowParamHint(desiredCaret, gen, attempt + 1, startedMs,
                    System.currentTimeMillis(), hintKind));
        }
    }

    private static boolean isAstDescriptionReady(String ast)
    {
        if (ast == null || ast.isEmpty() || ast.startsWith("none") || ast.startsWith("err") //$NON-NLS-1$ //$NON-NLS-2$
            || ast.startsWith("noXtext") || ast.startsWith("resourceNull")) //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        if (ast.indexOf("Invocation") < 0 && ast.indexOf("OperatorStyleCreator") < 0) //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        int resolved = astSuffixInt(ast, "|resolved:"); //$NON-NLS-1$
        if (resolved >= 0)
            return resolved > 0;
        int entries = astSuffixInt(ast, "|entries:"); //$NON-NLS-1$
        return entries != 0;
    }

    /** Текст корневого узла разбора не совпадает с документом — AST отстаёт от ввода. */
    private static boolean isParseBehindDocument(XtextResource resource, IDocument doc)
    {
        org.eclipse.xtext.parser.IParseResult parse = resource.getParseResult();
        ICompositeNode root = parse != null ? parse.getRootNode() : null;
        if (root == null)
            return true;
        return root.getTotalLength() != doc.getLength() || !root.getText().equals(doc.get());
    }

    private static boolean astHasCallNode(String ast)
    {
        if (ast == null || ast.isEmpty() || ast.startsWith("none") || ast.startsWith("err") //$NON-NLS-1$ //$NON-NLS-2$
            || ast.startsWith("noXtext") || ast.startsWith("resourceNull")) //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        return ast.indexOf("Invocation") >= 0 || ast.indexOf("OperatorStyleCreator") >= 0; //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Скобка, которую только что ввели, — открывающая скобка этого вызова, не группировка. */
    private boolean isOwnCallOpenParen(String ast, int caretAfter)
    {
        int open = astSuffixInt(ast, "|open:"); //$NON-NLS-1$
        if (open >= 0 && open == caretAfter - 1)
            return true;
        // Смещение «своей» скобки узловая модель отдаёт не всегда (в логе 01:09:46 —
        // open:-1 при разобранном Invocation), и показ по «(» тогда ждал до таймаута.
        // Тот же факт проверяем прямо: в AST у каретки есть узел вызова, а перед кареткой
        // стоит «(». Для группирующей скобки узла вызова у каретки не будет.
        if (astHasCallNode(ast) && isOpenParenBefore(caretAfter))
            return true;
        return isQueryOperatorOpenParen(caretAfter);
    }

    private boolean isOpenParenBefore(int caret)
    {
        IDocument document = viewer != null ? viewer.getDocument() : null;
        if (document == null || caret <= 0 || caret > document.getLength())
            return false;
        try
        {
            return document.getChar(caret - 1) == '(';
        }
        catch (BadLocationException e)
        {
            return false;
        }
    }

    /** Оператор {@code ?()} — параметров три, в AST это не {@code Invocation}. */
    private boolean isQueryOperatorOpenParen(int caretAfter)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caretAfter < 2)
            return false;
        try
        {
            int open = caretAfter - 1;
            if (doc.getChar(open) != '(')
                return false;
            int i = open - 1;
            while (i >= 0 && Character.isWhitespace(doc.getChar(i)))
                i--;
            return i >= 0 && doc.getChar(i) == '?';
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    private static int firstOpenParenFrom(IDocument doc, int from)
    {
        if (doc == null || from < 0)
            return -1;
        try
        {
            int len = doc.getLength();
            int p = from;
            while (p < len)
            {
                char c = doc.getChar(p);
                if (c == '(')
                    return p;
                if (!Character.isWhitespace(c))
                    break;
                p++;
            }
        }
        catch (Exception ignored)
        {
        }
        return -1;
    }

    /** Как {@code inInvocationParameters}: каретка строго левее конца узла вызова. */
    private static boolean nodeEndCoversCaret(String ast, int caret)
    {
        int nodeEnd = astSuffixInt(ast, "|nodeEnd:"); //$NON-NLS-1$
        if (nodeEnd < 0)
            return true;
        return caret < nodeEnd;
    }

    private static int astSuffixInt(String ast, String mark)
    {
        int i = ast.lastIndexOf(mark);
        if (i < 0)
            return -1;
        int from = i + mark.length();
        int to = from;
        while (to < ast.length())
        {
            char ch = ast.charAt(to);
            if (ch < '0' || ch > '9')
                break;
            to++;
        }
        if (to == from)
            return -1;
        try
        {
            return Integer.parseInt(ast.substring(from, to));
        }
        catch (NumberFormatException ignored)
        {
            return -1;
        }
    }

    /** Цепочка EObject от каретки. */
    private static String describeInvocationAt(int caret, IXtextDocument xdoc, XtextResource resource)
    {
        // Только в фоновом задании, внутри того же чтения ресурса, что и ParameterInfo.
        try
        {
            if (resource == null)
                return "resourceNull"; //$NON-NLS-1$
            EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
            EObject obj = BslNodeLookup.containedAt(helper, resource, caret);
            if (obj == null && caret > 0)
                obj = BslNodeLookup.containedAt(helper, resource, caret - 1);
            if (obj == null)
                return "none"; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            boolean foundCall = false;
            int entries = 0;
            int resolved = 0;
            int nodeEnd = 0;
            int openParen = -1;
            int depth = 0;
            IResourceServiceProvider rsp = resource.getURI() != null
                ? IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                    resource.getURI())
                : null;
            DynamicFeatureAccessComputer computer = rsp != null
                ? rsp.get(DynamicFeatureAccessComputer.class) : null;
            for (EObject cur = obj; cur != null && depth < 12; cur = cur.eContainer(), depth++)
            {
                String name = cur.eClass() != null ? cur.eClass().getName() : "?"; //$NON-NLS-1$
                if (sb.length() > 0)
                    sb.append('>');
                sb.append(name);
                if ("Invocation".equals(name)) //$NON-NLS-1$
                {
                    boolean innermost = !foundCall;
                    foundCall = true;
                    ICompositeNode node = NodeModelUtils.findActualNodeFor(cur);
                    if (node != null)
                        nodeEnd = Math.max(nodeEnd, node.getTotalEndOffset());
                    Object access = Global.invoke(cur, "getMethodAccess"); //$NON-NLS-1$
                    if (innermost && access instanceof EObject acc)
                    {
                        ICompositeNode accNode = NodeModelUtils.findActualNodeFor(acc);
                        if (accNode != null)
                            openParen = firstOpenParenFrom(xdoc, accNode.getTotalEndOffset());
                    }
                    Object list = access != null
                        ? Global.invoke(access, "getFeatureEntries") : null; //$NON-NLS-1$
                    if (list instanceof List<?> feat && !feat.isEmpty())
                        entries = feat.size();
                    if (computer != null && access instanceof FeatureAccess fa)
                    {
                        Environmental env = EcoreUtil2.getContainerOfType(fa,
                            Environmental.class);
                        if (env != null)
                        {
                            List<?> resolvedList = computer.resolveObject(fa,
                                env.environments());
                            if (resolvedList != null)
                                resolved = Math.max(resolved, resolvedList.size());
                        }
                    }
                }
                else if ("OperatorStyleCreator".equals(name)) //$NON-NLS-1$
                {
                    boolean innermost = !foundCall;
                    foundCall = true;
                    ICompositeNode node = NodeModelUtils.findActualNodeFor(cur);
                    if (node != null)
                        nodeEnd = Math.max(nodeEnd, node.getTotalEndOffset());
                    Object type = Global.invoke(cur, "getType"); //$NON-NLS-1$
                    if (innermost && type instanceof EObject typeObj)
                    {
                        ICompositeNode typeNode = NodeModelUtils.findActualNodeFor(typeObj);
                        if (typeNode != null)
                            openParen = firstOpenParenFrom(xdoc, typeNode.getTotalEndOffset());
                    }
                    if (type != null)
                    {
                        entries = Math.max(entries, 1);
                        resolved = Math.max(resolved, 1);
                    }
                }
            }
            if (!foundCall)
                return "none:" + sb; //$NON-NLS-1$
            return sb.append("|entries:").append(entries) //$NON-NLS-1$
                .append("|resolved:").append(resolved) //$NON-NLS-1$
                .append("|nodeEnd:").append(nodeEnd) //$NON-NLS-1$
                .append("|open:").append(openParen).toString(); //$NON-NLS-1$
        }
        catch (Exception ex)
        {
            return "err:" + String.valueOf(ex); //$NON-NLS-1$
        }
    }

    /** Видимый shell подсказки параметров рядом с кареткой (probe по handler врёт). */
    private boolean isParamHoverShellVisible()
    {
        return findParamHintShell(true) != null;
    }

    /**
     * Любой видимый shell подсказки параметров, в том числе далеко от каретки
     * (вспышка в навигаторе после автооткрытого списка).
     */
    private boolean isAnyParamHintShellVisible()
    {
        return findParamHintShell(false) != null;
    }

    /**
     * @param nearCaretOnly {@code true} — только окна в радиусе 600px от каретки
     */
    private Shell findParamHintShell(boolean nearCaretOnly)
    {
        try
        {
            StyledText st = viewer != null ? viewer.getTextWidget() : null;
            if (st == null || st.isDisposed())
                return null;
            Display display = st.getDisplay();
            if (display == null || display.isDisposed())
                return null;
            Shell editorShell = st.getShell();
            Point caretDisp = null;
            if (nearCaretOnly)
            {
                try
                {
                    caretDisp = st.toDisplay(st.getLocationAtOffset(st.getCaretOffset()));
                }
                catch (Exception ignored)
                {
                    return null;
                }
            }
            for (Shell shell : display.getShells())
            {
                if (shell == null || shell.isDisposed() || !shell.isVisible())
                    continue;
                if (shell == editorShell)
                    continue;
                Point size = shell.getSize();
                if (size.x < 50 || size.y < 20)
                    continue;
                if (nearCaretOnly && caretDisp != null)
                {
                    Point loc = shell.getLocation();
                    if (Math.abs(loc.x - caretDisp.x) > 600 || Math.abs(loc.y - caretDisp.y) > 600)
                        continue;
                }
                if (hasBrowserDescendant(shell))
                    return shell;
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static boolean hasBrowserDescendant(Control root)
    {
        if (root == null || root.isDisposed())
            return false;
        if (root.getClass().getName().contains("Browser")) //$NON-NLS-1$
            return true;
        if (root instanceof org.eclipse.swt.widgets.Composite composite)
        {
            for (Control child : composite.getChildren())
            {
                if (hasBrowserDescendant(child))
                    return true;
            }
        }
        return false;
    }

    /**
     * Снимает автоподсказку параметров, которую EDT показывает из LinkedMode
     * ({@code BslSelectionChangedListener}). Она принципиально хуже командной: следит за
     * позициями LinkedMode, а не за кареткой, поэтому не подсвечивает текущий параметр,
     * не закрывается при уходе каретки из вызова и гаснет при вводе запятой. Её
     * собственный метод {@code removeListenersDispose} и закрывает окно, и снимает
     * слушателей — зовём его, а показ делаем своим путём.
     */
    private void dropLinkedModeParamHint()
    {
        StyledText text = viewer != null && viewer.getTextWidget() instanceof StyledText st ? st : null;
        Display display = text != null && !text.isDisposed() ? text.getDisplay() : null;
        if (display == null || display.isDisposed())
            return;
        // Слушателя EDT создаёт по ходу вставки — снимаем следующим тактом.
        display.asyncExec(() -> removeLinkedModeParamHintListeners());
    }

    /** Снятие без проверки «наша уже показана»: зовём непосредственно перед своим показом. */
    private void forceRemoveLinkedModeParamHintListeners()
    {
        removeLinkedModeParamHintListeners(true);
    }

    private void removeLinkedModeParamHintListeners()
    {
        removeLinkedModeParamHintListeners(false);
    }

    private void removeLinkedModeParamHintListeners(boolean force)
    {
        try
        {
            // Снимаем штатную подсказку LinkedMode только когда наша уже на экране.
            // Иначе любой промах нашего показа оставляет пользователя вообще без
            // подсказки — так сломался ввод «(» (лог 00:59:15: dropped → poll.skip
            // caretMismatch → пусто).
            if (!force && !ParamHintHtmlModifier.isHandlerParamHintVisible())
            {
                return;
            }
            if (!(Global.getField(viewer, "fTextListeners") instanceof java.util.List<?> listeners)) //$NON-NLS-1$
                return;
            for (Object listener : new java.util.ArrayList<>(listeners))
            {
                if (listener == null
                    || !listener.getClass().getName().endsWith("BslSelectionChangedListener")) //$NON-NLS-1$
                    continue;
                Global.invoke(listener, "removeListenersDispose"); //$NON-NLS-1$
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /** Поле кода BSL в диалоге (инспектор, точка останова): {@link BslExpressionField}. */
    private boolean isExpressionFieldViewer()
    {
        StyledText text = viewer != null && viewer.getTextWidget() instanceof StyledText st ? st : null;
        return BslExpressionField.isFieldWidget(text)
            || DebugInspectorHook.isInspectExpressionViewer(viewer);
    }

    private void runInvocationParametersHoverCommand(int desiredCaret, int gen,
        ParamHintPreparation prepared)
    {
        if (gen != paramHintPostGen.get())
            return;
        StyledText st = viewer != null ? viewer.getTextWidget() : null;
        if (st == null || st.isDisposed())
            return;
        int caret = modelCaretOffset();
        if (caret != desiredCaret)
        {
            return;
        }
        if (isAnyParamHintShellVisible() || isParamHoverInfoControlVisible())
        {
            // Рядом с кареткой уже наша/нормальная — не дублируем.
            // Далеко (навигатор) или поле выражения — сносим и открываем заново.
            // Предварительная (по сигнатуре пункта) — не дубль: её заменяет подсказка по модели.
            if (!isExpressionFieldViewer() && isParamHoverShellVisible()
                && !ParamHintHtmlModifier.isProvisionalParamHintVisible())
            {
                paramHintPostGen.incrementAndGet();
                return;
            }
            removeLinkedModeParamHintListeners();
            // Предварительную не закрываем: показ ниже уточнит её в том же окне.
            if (!ParamHintHtmlModifier.isProvisionalParamHintVisible())
                ParamHintHtmlModifier.dismissAllVisible();
        }
        try
        {
            boolean inspect = isExpressionFieldViewer();
            if (!inspect)
            {
                IWorkbenchPartSite site = facade != null ? facade.getSite() : null;
                if (site != null && site.getPage() != null)
                {
                    if (bslEditor != null)
                        site.getPage().activate(bslEditor);
                    else
                        site.getPage().activate(site.getPart());
                }
            }
            if (!st.isFocusControl())
                st.setFocus();
            // Любые чужие окна (LinkedMode / промах с координатами в навигаторе) —
            // до нашей команды, иначе получим два shell.
            // Слушателя LinkedMode-подсказки снимаем здесь же и безусловно: показ уже
            // решён, а если снимать после показа, пользователь видит мигание — сначала
            // чужое окно, потом наше (жалоба 13.09.2026 про «каждое второе открытие»).
            forceRemoveLinkedModeParamHintListeners();
            if (!ParamHintHtmlModifier.isProvisionalParamHintVisible())
                ParamHintHtmlModifier.dismissAllVisible();
            // Активация редактора/фокус выше могли вызвать вложенные события UI.
            if (gen != paramHintPostGen.get() || viewer.getDocument() != prepared.document
                || paramHintDocumentStamp(prepared.document) != prepared.stamp
                || modelCaretOffset() != prepared.caret)
            {
                return;
            }
            boolean popupShown = prepared.hint.show(viewer) || isParamHoverShellVisible();
            // Пересчёт положения после загрузки содержимого — для любого пути показа,
            // включая штатную команду: иначе окно остаётся снизу от каретки, потому что
            // в момент расчёта Browser пуст и высота почти нулевая.
            if (popupShown)
                ParamHintHtmlModifier.repositionShownParamHint();
            Shell shown = findParamHintShell(false);
            // Границы только что показанной подсказки считает EDT, и правую она ставит
            // НА закрывающую скобку — каретка перед «)» уже вне [first, last).
            if (shown != null && viewer != null)
                ParamHintHtmlModifier.includeClosingParen(viewer.getTextWidget(),
                    viewer.getDocument());
            if (shown != null && !shown.isDisposed())
            {
                ParamHintHtmlModifier.ensureParamHintShellGeometry(shown, st);
                if (findParamHintShell(true) != null)
                    popupShown = true;
            }
            if (popupShown)
                paramHintPostGen.incrementAndGet();
        }
        catch (Exception ignored)
        {
        }
    }

    /** Штатная команда BSL: Ctrl+Shift+Space — подсказка параметров вызова. */
    private static final String INVOCATION_PARAMETERS_HOVER_COMMAND =
        "com._1c.g5.v8.dt.bsl.ui.hover.InvocationParametersHover"; //$NON-NLS-1$

    /**
     * {@code infoControl != null} только если EDT вызвал {@code showControlInfo}.
     * Реальный handler — через e4 {@code lookUpHandler} / ключ {@code handler::id}.
     */
    private static boolean isParamHoverInfoControlVisible()
    {
        try
        {
            org.eclipse.core.commands.IHandler handler = resolveInvocationParametersHoverHandler();
            if (handler == null)
                return false;
            Field infoField = null;
            Class<?> cls = handler.getClass();
            while (cls != null && infoField == null)
            {
                try
                {
                    infoField = cls.getDeclaredField("infoControl"); //$NON-NLS-1$
                }
                catch (NoSuchFieldException ignored)
                {
                    cls = cls.getSuperclass();
                }
            }
            if (infoField == null)
                return false;
            infoField.setAccessible(true);
            return infoField.get(handler) != null;
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    private static org.eclipse.core.commands.IHandler resolveInvocationParametersHoverHandler()
    {
        try
        {
            Object context = null;
            org.eclipse.ui.IWorkbenchWindow window =
                PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window != null)
            {
                context = window.getService(Class.forName(
                    "org.eclipse.e4.core.contexts.IEclipseContext")); //$NON-NLS-1$
            }
            if (context == null && window != null && window.getActivePage() != null)
            {
                org.eclipse.ui.IWorkbenchPart part = window.getActivePage().getActivePart();
                if (part != null && part.getSite() != null)
                {
                    context = part.getSite().getService(Class.forName(
                        "org.eclipse.e4.core.contexts.IEclipseContext")); //$NON-NLS-1$
                }
            }
            if (context != null)
            {
                Class<?> impl = Class.forName(
                    "org.eclipse.e4.core.commands.internal.HandlerServiceImpl"); //$NON-NLS-1$
                java.lang.reflect.Method lookUp = impl.getMethod("lookUpHandler", //$NON-NLS-1$
                    Class.forName("org.eclipse.e4.core.contexts.IEclipseContext"), //$NON-NLS-1$
                    String.class);
                Object h = lookUp.invoke(null, context, INVOCATION_PARAMETERS_HOVER_COMMAND);
                if (h instanceof org.eclipse.core.commands.IHandler)
                    return (org.eclipse.core.commands.IHandler) h;
                java.lang.reflect.Method get =
                    context.getClass().getMethod("get", String.class); //$NON-NLS-1$
                Object direct = get.invoke(context,
                    "handler::" + INVOCATION_PARAMETERS_HOVER_COMMAND); //$NON-NLS-1$
                if (direct instanceof org.eclipse.core.commands.IHandler)
                    return (org.eclipse.core.commands.IHandler) direct;
            }
        }
        catch (Exception ignored)
        {
        }
        try
        {
            ICommandService commands =
                PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commands == null)
                return null;
            org.eclipse.core.commands.Command command =
                commands.getCommand(INVOCATION_PARAMETERS_HOVER_COMMAND);
            return command != null ? command.getHandler() : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * Сразу после всех {@code documentChanged} (включая {@code DataEvent.doIt}), до JFace
     * {@code getSelection}/{@code setSelectedRange} в insertProposal: если ждём своего показа
     * подсказки параметров — запомнить сигнатуру выбранного конструктора и снять подсказку
     * LinkedMode вместе с чужими окнами подсказки.
     */
    private void scheduleDropLinkedModeHintAfterDoIt(IDocument doc, int insertOffset, String text)
    {
        if (!(doc instanceof IDocumentExtension ext) || completionAutoOpenDocumentListener == null)
            return;
        final String inserted = text;
        final int offset = insertOffset;
        try
        {
            ext.registerPostNotificationReplace(completionAutoOpenDocumentListener, (d, owner) ->
            {
                // LinkedMode уже вошёл в documentChanged и повесил BslSelectionChangedListener.
                // Его showPage часто срабатывает, пока ещё жив shell автооткрытого списка
                // (activeShell = popup) — подсказка рисуется у левого края / в навигаторе.
                // Сносим синхронно до возврата в цикл сообщений, иначе мелькнет кадр.
                if (pendingShowParamHintAfterInsert)
                {
                    ICompletionProposal selected = lastAssistSelection;
                    if (selected == null)
                        selected = ContentAssistPopupSync.peekSelectedProposal(assistant);
                    ParamHintHtmlModifier.rememberSelectedConstructorSignature(selected, d,
                        pendingParamHintDesiredCaret);
                    if (pendingParamHintSignature == null)
                        pendingParamHintSignature = ParamHintHtmlModifier.insertionSignature(selected);
                    pendingParamHintPages = stockInsertionParamHintPages(d, pendingParamHintDesiredCaret);
                    forceRemoveLinkedModeParamHintListeners();
                    ParamHintHtmlModifier.dismissAllVisible();
                }
                restoreCaretInsideCallParens("postDoIt", d, offset, inserted); //$NON-NLS-1$
            });
        }
        catch (Exception ex)
        {
            ContentAssistDebug.debugModeLog("H-INSERT", "postDoItDiag", "registerError", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                "{\"ex\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(ex)) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private List<?> stockInsertionParamHintPages(IDocument doc, int caret)
    {
        LinkedModeModel model = caret >= 0 ? LinkedModeModel.getModel(doc, caret) : null;
        if (model != null && Global.getField(viewer, "fTextListeners") instanceof List<?> listeners) //$NON-NLS-1$
        {
            for (Object listener : listeners)
            {
                if (listener != null && listener.getClass().getName().endsWith("BslSelectionChangedListener") //$NON-NLS-1$
                    && Global.getField(listener, "model") == model //$NON-NLS-1$
                    && Global.getField(listener, "pages") instanceof List<?> pages && !pages.isEmpty()) //$NON-NLS-1$
                    return new ArrayList<>(pages);
            }
        }
        return List.of();
    }

    /**
     * Запасной пробел после {@code =} для вставок без {@code ()}, если {@code apply}
     * не дописал его в {@code initialReplacementContent}. Для методов/конструкторов
     * второй {@code replace} срывает LinkedMode — пробел ставится до apply.
     */
    private void scheduleEqualsSpacePadAfterInsert(DocumentEvent event)
    {
        IDocument doc = event.getDocument();
        String text = event.getText();
        int offset = event.getOffset();
        if (!SmartCompletionProposal.needsSpaceAfterEquals(doc, offset, text))
            return;
        if (text.indexOf('(') >= 0)
            return;
        if (!(doc instanceof IDocumentExtension ext) || completionAutoOpenDocumentListener == null)
            return;
        try
        {
            ext.registerPostNotificationReplace(completionAutoOpenDocumentListener, (d, owner) ->
            {
                try
                {
                    d.replace(offset, 0, " "); //$NON-NLS-1$
                    boolean linked = LinkedModeModel.hasInstalledModel(d);
                    ICompletionProposal selected = lastAssistSelection;
                    if (selected == null)
                        selected = ContentAssistPopupSync.peekSelectedProposal(assistant);
                    ICompletionProposal raw =
                        SmartContentAssistProcessor.unwrapProposal(selected);
                    if (!linked
                        && raw instanceof org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal cp)
                        cp.shiftOffset(1);
                    if (!linked && pendingParamHintDesiredCaret >= 0)
                        pendingParamHintDesiredCaret++;
                }
                catch (Exception ignored)
                {
                }
            });
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * После вставки вызова вернуть каретку внутрь {@code ()}, если JFace/LinkedMode увели её
     * за {@code )}. Восстанавливает только в фазах {@code async*}; {@code postDoIt} — лишь
     * отладочная запись {@code H-INSERT}.
     */
    private void restoreCaretInsideCallParens(String phase, IDocument doc, int insertOffset, String text)
    {
        try
        {
            StyledText st = viewer != null ? viewer.getTextWidget() : null;
            int caret = st != null && !st.isDisposed() ? st.getCaretOffset() : -1;
            int modelCaret = modelCaretOffset();
            boolean hasModel = doc != null && LinkedModeModel.hasInstalledModel(doc);
            boolean bslPresent = findBslDocumentListener(doc) != null;
            IDocumentListener bsl = findBslDocumentListener(doc);
            DataEventDiag mapDiag = bsl != null ? readDataEventDiag(bsl, text) : DataEventDiag.missing();
            int open = text != null ? text.indexOf('(') : -1;
            int desired = open >= 0 ? insertOffset + open + 1 : -1;
            int insertEnd = text != null ? insertOffset + text.length() : -1;
            ContentAssistDebug.debugModeLog("H-INSERT", "linkedModeDiag", phase, //$NON-NLS-1$ //$NON-NLS-2$
                "{\"caret\":" + caret //$NON-NLS-1$
                    + ",\"desired\":" + desired //$NON-NLS-1$
                    + ",\"insertEnd\":" + insertEnd //$NON-NLS-1$
                    + ",\"hasModel\":" + hasModel //$NON-NLS-1$
                    + ",\"bslPresent\":" + bslPresent //$NON-NLS-1$
                    + ",\"mapSize\":" + mapDiag.mapSize //$NON-NLS-1$
                    + ",\"hasKey\":" + mapDiag.hasKey //$NON-NLS-1$
                    + ",\"posStart\":" + mapDiag.posStart //$NON-NLS-1$
                    + ",\"length\":" + mapDiag.length //$NON-NLS-1$
                    + ",\"allInfo\":" + mapDiag.allInfoSize //$NON-NLS-1$
                    + ",\"objects\":" + mapDiag.objectsSize //$NON-NLS-1$
                    + ",\"text\":\"" + ContentAssistDebug.jsonEscapeForLog(
                        text != null && text.length() > 80 ? text.substring(0, 80) : text) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean expressionField = isExpressionFieldViewer();
            boolean inspect = DebugInspectorHook.isInspectExpressionViewer(viewer);
            // После вставки proposal часто ставит каретку после «)», desired — внутри «()».
            // Без restore опрос подсказки ждёт совпадения и падает с caretMismatch.
            // Раньше только поля выражений; то же бывает в модуле, когда LinkedMode
            // не вошёл или JFace переставил каретку после doIt.
            // allInfo пуст (или ключа вовсе нет, как у NoLinkModelCompletionProposal
            // без параметров, напр. ТекущаяДата()) — редактировать нечего, каретку внутрь
            // скобок не тащим, иначе штатное «после )» подменяется на «внутри ()» даже
            // без единого параметра (issue 557).
            boolean needRestore = ("async0".equals(phase) || "async1".equals(phase) //$NON-NLS-1$ //$NON-NLS-2$
                || "async10".equals(phase)) //$NON-NLS-1$
                && desired >= 0 && modelCaret != desired && viewer != null
                && mapDiag.allInfoSize > 0
                && (expressionField || pendingShowParamHintAfterInsert
                    || insertEnd >= 0 && modelCaret == insertEnd);
            boolean modelAtArgument = hasModel && desired >= 0 && LinkedModeModel.getModel(doc, desired) != null;
            Global.tempLog("bsl-insert-caret", phase + " doc=" + System.identityHashCode(doc) //$NON-NLS-1$ //$NON-NLS-2$
                + " offset=" + insertOffset + " caret=" + modelCaret + " desired=" + desired + " end=" + insertEnd //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                + " listener=" + bslPresent + " dataEvent=" + mapDiag + " linked=" + hasModel //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " linkedAtArgument=" + modelAtArgument + " restore=" + needRestore); //$NON-NLS-1$ //$NON-NLS-2$
            if (needRestore)
            {
                viewer.setSelectedRange(desired, 0);
                if (hasModel && inspect)
                    bindInspectLinkedModeUi(doc, desired);
            }
        }
        catch (Exception ignored)
        {
        }
    }

    private void bindInspectLinkedModeUi(IDocument doc, int desired)
    {
        if (viewer == null || doc == null || desired < 0)
            return;
        try
        {
            LinkedModeModel model = LinkedModeModel.getModel(doc, desired);
            if (model == null)
                return;
            new LinkedModeUI(model, viewer).enter();
        }
        catch (RuntimeException ignored)
        {
        }
    }

    /**
     * Наш listener часто раньше {@code BslDocumentListener} в списке — sync
     * {@code documentChanged} ещё до {@code doIt}. Проверяем re-add после всех listeners.
     */
    private void scheduleEnsureBslDocumentListenerAfterAssistInsert(DocumentEvent event)
    {
        if (pendingBslDocumentListener == null)
            return;
        if (event == null || event.getDocument() == null)
            return;
        if (!isAssistProposalInsertInProgress())
        {
            pendingBslDocumentListener = null;
            return;
        }
        final IDocument doc = event.getDocument();
        final IDocumentListener remembered = pendingBslDocumentListener;
        final String text = event.getText();
        final int offset = event.getOffset();
        StyledText widget = viewer != null ? viewer.getTextWidget() : null;
        Display display = widget != null && !widget.isDisposed() ? widget.getDisplay() : null;
        if (display == null || display.isDisposed())
        {
            ensureBslDocumentListenerReadded(doc, remembered, offset, text);
            return;
        }
        display.asyncExec(() -> ensureBslDocumentListenerReadded(doc, remembered, offset, text));
        display.timerExec(1, () -> restoreCaretInsideCallParens("async1", doc, offset, text)); //$NON-NLS-1$
        display.timerExec(10, () -> restoreCaretInsideCallParens("async10", doc, offset, text)); //$NON-NLS-1$
    }

    /**
     * Если {@code DataEvent.doIt} упал, штатный listener остаётся снятым с документа —
     * следующие вставки без LinkedMode. Вернуть его.
     */
    private void ensureBslDocumentListenerReadded(IDocument doc, IDocumentListener remembered,
        int insertOffset, String text)
    {
        if (remembered == null || doc == null)
            return;
        if (pendingBslDocumentListener == remembered)
            pendingBslDocumentListener = null;
        boolean present = findBslDocumentListener(doc) != null;
        if (!present)
        {
            try
            {
                doc.addDocumentListener(remembered);
            }
            catch (Exception ex)
            {
                ContentAssistDebug.debugModeLog("H-INSERT", "ensureBslListener", "error", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    "{\"ex\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(ex)) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
        restoreCaretInsideCallParens("async0", doc, insertOffset, text); //$NON-NLS-1$
        maybeShowParamHintAfterInsert();
    }

    /**
     * Закрывает окно автодополнения, когда member-access контекст исчез — например, набранный
     * после точки фрагмент удалили вместе с самой точкой.
     *
     * <p>Замер 05.09.2026: после такого удаления процессор не вызывается вообще (ни
     * {@code computeCompletionProposals}, ни {@code computeForPopupRefresh}), поэтому список
     * никто не переоценивает и окно остаётся с членами прежнего типа. Единственное место,
     * куда изменение документа доходит гарантированно, — этот слушатель.
     */
    private void closePopupIfMemberContextGone(DocumentEvent event)
    {
        try
        {
            if (event == null || isAssistProposalInsertInProgress())
                return;
            ContentAssistant assistant = getActiveAssistant();
            if (assistant == null || !ContentAssistPopupSync.isPopupVisible(assistant))
                return;
            SmartContentAssistProcessor processor = ACTIVE_PROCESSOR.get();
            if (processor == null)
                return;
            IDocument doc = event.getDocument();
            // Каретку берём из самого события: виджет в этот момент ещё не сдвинулся.
            String inserted = event.getText();
            int caret = event.getOffset() + (inserted == null ? 0 : inserted.length());
            if (!processor.isMemberAccessContextGone(doc, caret))
                return;
            ContentAssistPopupSync.hideProposalPopup(assistant);
        }
        catch (Exception e)
        {
            // закрытие popup — вспомогательное действие, сбой глушим молча
        }
    }

    private boolean isAssistProposalInsertInProgress()
    {
        return suppressDocumentAutoOpenAfterSession
            || Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get());
    }

    /**
     * Идёт ли прямо сейчас вставка предложения.
     *
     * <p>Точная замена запрету «окно автодополнения открыто» там, где запрет введён ради
     * сохранности {@code BslDocumentListener.DataEvent} (LinkedMode: каретка внутри
     * {@code Метод()}). Открытое окно — это почти всё время работы со списком, а вставка —
     * доли секунды; запрещать расчёт на всё время окна значит не считать его никогда.
     */
    static boolean isProposalInsertInProgressGlobally()
    {
        ContentAssistSessionReloader reloader = getActiveReloader();
        if (reloader != null && reloader.isAssistProposalInsertInProgress())
            return true;
        return Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get())
            || Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get());
    }

    /**
     * Чтение AST без переподсветки модуля. Штатный {@code IXtextDocument.readOnly}
     * после работы вызывает {@code notifyModelListenersOnUiThread}; на файле
     * ~590 тыс. символов это ~3.7 с на каждый проход (три прохода при {@code ,} → ~11 с).
     * {@code BslXtextDocument.readOnlyForContentAssist} ту же модель читает без notify,
     * но отменяет текущую validation job. После чтения заново планируем штатное обновление
     * аннотаций: иначе старый маркер остаётся до следующей правки документа.
     */
    static <T> T readOnlyForContentAssist(IXtextDocument doc, IUnitOfWork<T, XtextResource> work)
    {
        IUnitOfWork<T, XtextResource> queryWork = withQueryCalculationScope(work);
        // Без удержания перепарсинга штатное чтение идёт одновременно с ним
        // (withModelSyncHeld): так упало «Unhandled event loop exception: StackOverflowError»
        // из подсказки параметров сразу после вставки УстановитьТекстЗапроса(Текст)
        // (лог 15.10.2026 09:25:38).
        // На UI идущий или поставленный разбор не ждём (замер 15.10.2026 09:41: опрос
        // подсказки параметров стоял в beginRule 4,3 с) — попытку пропускаем, вызывающий
        // повторит или обойдётся без ответа.
        if (Display.getCurrent() != null && isModelSyncBusy(doc))
        {
            SmartContentAssistProcessor.uiBlockLog("modelSync.uiSkip", "read"); //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        }
        long stamp = modificationStamp(doc);
        boolean restartNeeded = !isValidatedAndIdle(doc);
        Object result = withModelSyncHeld(doc, null,
            () -> invokeBslRead(doc, "readOnlyForContentAssist", queryWork)); //$NON-NLS-1$
        if (result != BSL_READ_MISSING)
        {
            restartValidationAfterAssistRead(doc, stamp, restartNeeded);
            @SuppressWarnings("unchecked")
            T typed = (T) result;
            return typed;
        }
        return doc == null || queryWork == null ? null : doc.readOnly(queryWork);
    }

    /** Предел ожидания проверки фоновым читателем: дольше ждать нечего, читаем как раньше. */
    private static final long VALIDATION_WAIT_CAP_MS = 10_000;
    /** Шаг ожидания: между шагами проверяем отмену монитора и начало расчёта подсказки. */
    private static final long VALIDATION_WAIT_STEP_MS = 50;

    /**
     * Фоновое чтение не снимает идущую проверку. Модуль ~629 КБ проверяется 3–7 с,
     * и каждое снятие выбрасывает уже сделанную работу (замер 06.11.2026: 60 снятий
     * за 74 минуты, около 118 с выброшенного счёта). Штатное {@code readOnlyForContentAssist}
     * снимает проверку само, поэтому сначала ждём её завершения — так же, как ждём
     * догоняющий разбор модели. Подсказка важнее подсветки: началась — ожидание бросаем.
     */
    private static void awaitIdleValidation(IXtextDocument doc,
                                            org.eclipse.core.runtime.IProgressMonitor monitor)
    {
        if (doc == null)
            return;
        Object candidate = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
        if (!(candidate instanceof org.eclipse.core.runtime.jobs.Job job))
            return;
        long started = System.nanoTime();
        while (job.getState() != org.eclipse.core.runtime.jobs.Job.NONE)
        {
            if (monitor != null && monitor.isCanceled())
            {
                break;
            }
            if (AssistPriority.isPending(doc))
            {
                break;
            }
            if ((System.nanoTime() - started) / 1_000_000L >= VALIDATION_WAIT_CAP_MS)
            {
                break;
            }
            try
            {
                job.join(VALIDATION_WAIT_STEP_MS, null);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                break;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException e)
            {
                break;
            }
        }
    }

    /** Защищённый фоновый читатель уступает подсказкам, не отменяя собственный монитор вложенным assist. */
    static <T> T readOnlyLowPriority(IXtextDocument doc, org.eclipse.core.runtime.IProgressMonitor monitor,
        IUnitOfWork<T, XtextResource> work)
    {
        return readOnlyLowPriority(doc, monitor, withQueryCalculationScope(work), false);
    }

    /** Тот же порядок блокировок для досчёта по уже готовому AST, без смены штатного способа чтения. */
    static <T> T readOnlyPeekAstLowPriority(IXtextDocument doc, org.eclipse.core.runtime.IProgressMonitor monitor,
        IUnitOfWork<T, XtextResource> work)
    {
        return readOnlyLowPriority(doc, monitor, withQueryCalculationScope(work), true);
    }

    private static <T> T readOnlyLowPriority(IXtextDocument doc, org.eclipse.core.runtime.IProgressMonitor monitor,
        IUnitOfWork<T, XtextResource> work, boolean peekOnly)
    {
        if (!peekOnly)
            awaitIdleValidation(doc, monitor);
        boolean invoked = false;
        boolean restartNeeded = true;
        long stamp = -1;
        try
        {
            org.eclipse.core.runtime.jobs.Job sync = assistSyncJob(doc);
            Object resource = Global.getField(doc, "resource"); //$NON-NLS-1$
            if (sync == null || resource == null || !attachHoldRule(sync, monitor::isCanceled))
            {
                monitor.setCanceled(true);
                return null;
            }
            Object lock = resource instanceof org.eclipse.xtext.resource.ISynchronizable synchronizable
                ? synchronizable.getLock() : resource;
            // Пока монитор занят, правило НЕ держим: иначе отменённый читатель блокирует
            // синхронизацию всё время ожидания чужого чтения (лог: 7486 мс).
            synchronized (lock)
            {
                if (monitor.isCanceled() || AssistPriority.isPending(doc)
                    || Global.getField(doc, "resource") != resource) //$NON-NLS-1$
                {
                    monitor.setCanceled(true);
                    return null;
                }
                try
                {
                    // Отменённый монитор разрешает свободное правило, но немедленно
                    // прерывает ожидание занятого. Это проверено на JobManager Eclipse.
                    var noWait = new org.eclipse.core.runtime.NullProgressMonitor();
                    noWait.setCanceled(true);
                    org.eclipse.core.runtime.jobs.Job.getJobManager().beginRule(syncHoldRule(sync), noWait);
                }
                catch (org.eclipse.core.runtime.OperationCanceledException busy)
                {
                    releaseCanceledHold("low", sync); //$NON-NLS-1$
                    monitor.setCanceled(true);
                    return null;
                }
                traceHoldAcquired(System.nanoTime(), "low", sync); //$NON-NLS-1$
                LOW_PRIORITY_HOLDERS.add(monitor);
                try
                {
                    if (AssistPriority.isPending(doc))
                        monitor.setCanceled(true);
                    if (monitor.isCanceled())
                        return null;
                    invoked = true;
                    if (!peekOnly)
                    {
                        restartNeeded = !isValidatedAndIdle(doc);
                        stamp = modificationStamp(doc);
                    }
                    Object result = invokeBslRead(doc,
                        peekOnly ? "readOnlyDataModelWithoutSync" : "readOnlyForContentAssist", work); //$NON-NLS-1$ //$NON-NLS-2$
                    if (result == BSL_READ_MISSING)
                    {
                        return null;
                    }
                    @SuppressWarnings("unchecked")
                    T typed = (T) result;
                    return typed;
                }
                finally
                {
                    endLowPriorityHold(monitor);
                }
            }
        }
        finally
        {
            // Штатное чтение снимает идущую проверку и глушит постановку на время чтения: проверку
            // ставим заново, если она могла пострадать. Простаивающая проверка, уже прошедшая
            // по этому тексту, не тронута — повтор только удвоил бы её.
            if (invoked && !peekOnly)
                restartValidationAfterAssistRead(doc, stamp, restartNeeded);
        }
    }

    private static void restartValidationAfterAssistRead(IDocument doc, long stamp, boolean restartNeeded)
    {
        boolean changed = stamp == -1 || modificationStamp(doc) != stamp;
        if ((restartNeeded || changed) && !AssistPriority.deferMissedValidation(doc, "read")) //$NON-NLS-1$
            Global.invokeVoid(doc, "checkAndUpdateAnnotations"); //$NON-NLS-1$
    }

    /**
     * Проверка документа простаивает и после последней правки завершилась успешно. Без сведений
     * о правках (документ не меняли с открытия) — {@code false}: судить не по чему.
     */
    private static boolean isValidatedAndIdle(IDocument doc)
    {
        return isValidatedAndIdle(doc, Long.MIN_VALUE);
    }

    private static boolean isValidatedAndIdle(IDocument doc, long requestedAt)
    {
        if (!(Global.invoke(doc, "getValidationJob") instanceof org.eclipse.core.runtime.jobs.Job job) //$NON-NLS-1$
            || job.getState() != org.eclipse.core.runtime.jobs.Job.NONE)
            return false;
        ValidationWatch watch = VALIDATION_WATCHES.get(doc);
        if (watch == null)
            return false;
        long validatedAt = watch.validatedAt;
        return validatedAt != 0 && validatedAt >= watch.changedAt && validatedAt >= requestedAt;
    }

    private static long modificationStamp(IDocument doc)
    {
        return doc instanceof org.eclipse.jface.text.IDocumentExtension4 extension
            ? extension.getModificationStamp() : -1;
    }

    /** Разрешение открытого документа действует и при синхронном переходе в чужие модули. */
    private static <T> IUnitOfWork<T, XtextResource> withQueryCalculationScope(IUnitOfWork<T, XtextResource> work)
    {
        if (work == null)
            return null;
        return resource ->
        {
            boolean owner = BslQueryResultTypes.beginOpenModuleCalculation(
                BslNodeLookup.rootAst(resource));
            try
            {
                return work.exec(resource);
            }
            finally
            {
                BslQueryResultTypes.endOpenModuleCalculation(owner);
            }
        };
    }

    /** Семейство штатного задания, догоняющего модель до текста для автодополнения. */
    private static final String ASSIST_SYNC_JOB_FAMILY =
        "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocument$ContentAssistResourceSync"; //$NON-NLS-1$

    /**
     * Штатное задание документа, догоняющее модель до текста
     * ({@code BslXtextDocument.stateAccess.contentAssistSyncJob}); {@code null} — не BSL-документ.
     */
    private static org.eclipse.core.runtime.jobs.Job assistSyncJob(IDocument doc)
    {
        Object locker = Global.getField(doc, "stateAccess"); //$NON-NLS-1$
        return Global.getField(locker, "contentAssistSyncJob") //$NON-NLS-1$
            instanceof org.eclipse.core.runtime.jobs.Job job ? job : null;
    }

    /**
     * Удержание догоняющего разбора EDT на время штатного расчёта.
     *
     * <p>{@code readOnlyForContentAssist}, увидев, что модель отстала от текста, ставит
     * задание {@code ContentAssistResourceSync} и тут же, без замка, считает по той же
     * модели: перепарсинг и расчёт идут одновременно — {@code ConcurrentModificationException}
     * в {@code TypesComputer}/{@code CreatorTreeState}, потом испорченные прокси и бесконечная
     * рекурсия {@code BslLazyUriEncoder} → «Переполнение стека» (лог 15.10.2026 08:59).
     * Ждать разбор перед расчётом нельзя: на большом модуле он идёт ~4 с (лог 09:30).
     * Поэтому расчёт идёт по текущей модели, как у самой EDT, а заданию разбора дано это
     * правило: поставленное во время расчёта, оно стартует только после него.
     */
    private static final java.util.Map<org.eclipse.core.runtime.jobs.Job,
        org.eclipse.core.runtime.jobs.ISchedulingRule> MODEL_SYNC_RULES = new java.util.WeakHashMap<>();

    /** Чужой документ не должен ждать разбора или вычисления типов этого документа. */
    private static org.eclipse.core.runtime.jobs.ISchedulingRule syncHoldRule(org.eclipse.core.runtime.jobs.Job job)
    {
        synchronized (MODEL_SYNC_RULES)
        {
            return MODEL_SYNC_RULES.computeIfAbsent(job, key -> new ModelSyncRule(System.identityHashCode(key)));
        }
    }

    private static final class ModelSyncRule implements org.eclipse.core.runtime.jobs.ISchedulingRule
    {
        private final int jobId;

        ModelSyncRule(int jobId)
        {
            this.jobId = jobId;
        }

        @Override
        public boolean contains(org.eclipse.core.runtime.jobs.ISchedulingRule rule)
        {
            return rule == this;
        }

        @Override
        public boolean isConflicting(org.eclipse.core.runtime.jobs.ISchedulingRule rule)
        {
            return rule == this;
        }

        @Override
        public String toString()
        {
            return "ComfortAssistSyncHold[" + jobId + "]"; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    /** Шаг ожидания идущего разбора: между шагами спрашиваем {@code abort}. */
    private static final long MODEL_SYNC_JOIN_STEP_MS = 100;

    /** Разбор EDT сейчас идёт: прервать его нельзя, только дождаться. */
    static boolean isModelSyncRunning(IDocument doc)
    {
        org.eclipse.core.runtime.jobs.Job job = assistSyncJob(doc);
        return job != null && job.getState() == org.eclipse.core.runtime.jobs.Job.RUNNING;
    }

    // #region agent log
    /**
     * Временная диагностика: состояние модели в момент штатного расчёта — совпадает ли разбор
     * с текстом, разобран ли только метод и готово ли локальное разрешение ссылок, в каком
     * состоянии задание разбора. Ровно то, чего ждёт штатный readOnlyForContentAssist.
     */
    static String describeModelState(IDocument doc)
    {
        try
        {
            org.eclipse.core.runtime.jobs.Job job = assistSyncJob(doc);
            Object resource = Global.getField(doc, "resource"); //$NON-NLS-1$
            String textMatch = "?"; //$NON-NLS-1$
            if (resource instanceof XtextResource xtext)
            {
                org.eclipse.xtext.parser.IParseResult parse = xtext.getParseResult();
                ICompositeNode root = parse != null ? parse.getRootNode() : null;
                textMatch = root == null ? "noRoot" //$NON-NLS-1$
                    : String.valueOf(root.getText().equals(doc.get()));
            }
            return "textMatch=" + textMatch //$NON-NLS-1$
                + " onlyMethodReparse=" + Global.invoke(resource, "isOnlyMethodReparse") //$NON-NLS-1$ //$NON-NLS-2$
                + " localResolved=" + Global.invoke(resource, "isLocalResolveCrossReference") //$NON-NLS-1$ //$NON-NLS-2$
                + " syncJob=" + (job == null ? "null" : String.valueOf(job.getState())); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (Throwable t)
        {
            return "err=" + t; //$NON-NLS-1$
        }
    }

    // #endregion

    /** Сколько ждать разрешения ссылок после совпавшего разбора, прежде чем считать без него. */
    private static final long LOCAL_RESOLVE_GRACE_MS = 1500;
    /** Потолок ожидания готовности модели: выход раньше — по устареванию запроса. */
    private static final long MODEL_READY_CAP_MS = 15_000;

    private static final String ASSIST_READ_SNAPSHOT = "tormozit.bslXtextDoc.assistReadSnapshot"; //$NON-NLS-1$
    private static final String ASSIST_MODEL_BUSY = "tormozit.bslXtextDoc.assistModelBusy"; //$NON-NLS-1$
    private static final String ASSIST_LOCAL_NAMES = "tormozit.bslXtextDoc.assistLocalNames"; //$NON-NLS-1$
    private static final String OUTLINE_LINK_JOB =
        "org.eclipse.handly.ui.outline.SourceElementLinkingHelper$LinkToOutlineJob"; //$NON-NLS-1$
    private static final String ASSIST_MEMBER_CONTEXT = "tormozit.bslXtextDoc.assistMemberContext"; //$NON-NLS-1$
    private static final String DOC_LOCKER_PATCH = "tormozit.bslXtextDoc.lockerPatch"; //$NON-NLS-1$
    private static final ThreadLocal<AssistSnapshot> ASSIST_SNAPSHOT = new ThreadLocal<>();
    private static final ThreadLocal<Integer> CONSTRUCTOR_PROBE = new ThreadLocal<>();
    private static final Map<IXtextDocument, LocalNames> LAST_LOCAL_NAMES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private record LocalNames(int offset, String method, int methodStart, List<String> names)
    {
        boolean matches(Method scope, int probe)
        {
            var node = scope == null ? null : NodeModelUtils.getNode(scope);
            return java.util.Objects.equals(method, scope == null ? "" : scope.getName()) //$NON-NLS-1$
                && (methodStart >= 0 ? node != null && node.getOffset() == methodStart : offset == probe);
        }
    }

    private static final java.util.regex.Pattern WORD_LINE_PREFIX = java.util.regex.Pattern.compile(
        "[ \\t]*(?:[\\p{L}_][\\p{L}\\p{N}_]*[ \\t]*=[ \\t]*)?"); //$NON-NLS-1$


    private static boolean localNamesReady(XtextResource resource)
    {
        return Boolean.TRUE.equals(Global.invoke(resource, "isLocalResolveCrossReference")); //$NON-NLS-1$
    }

    private static void completePreviousLocalNames(Object[] args)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (snapshot == null || !snapshot.wordProbe() || !snapshot.validatedPrefix()
            || !Boolean.TRUE.equals(args[2]))
            return;
        ContentAssistContext context = (ContentAssistContext) args[3];
        EObject model = context.getCurrentModel();
        if (model == null || !(model.eResource() instanceof BslResource resource))
            return;
        boolean localReady = localNamesReady(resource);
        logAssistTiming(snapshot.document(), "assistLocalNames", System.nanoTime(), "probe=" + snapshot.offset() //$NON-NLS-1$ //$NON-NLS-2$
            + " context=" + context.getOffset() + " localReady=" + localReady); //$NON-NLS-1$ //$NON-NLS-2$
        if (context.getOffset() != snapshot.offset() || !context.getPrefix().isEmpty())
            return;
        Method method = EcoreUtil2.getContainerOfType(model, Method.class);
        String scope = method == null ? "" : method.getName(); //$NON-NLS-1$
        var methodNode = method == null ? null : NodeModelUtils.getNode(method);
        Map<String, String> current = new LinkedHashMap<>();
        for (Object candidate : (Collection<?>) args[1])
        {
            if (candidate instanceof Variable variable && variable.getName() != null)
                current.putIfAbsent(variable.getName().toLowerCase(Locale.ROOT), variable.getName());
        }
        if (localReady)
        {
            LAST_LOCAL_NAMES.put(snapshot.document(),
                new LocalNames(snapshot.offset(), scope, methodNode == null ? -1 : methodNode.getOffset(),
                    List.copyOf(current.values())));
            return;
        }
        LocalNames previous = LAST_LOCAL_NAMES.get(snapshot.document());
        if (previous == null || !previous.matches(method, snapshot.offset()))
            throw new AssistSnapshotChanged();
        Object provider = args[0];
        Object image = Global.invoke(provider, "getDeclareVariablePropImg", false); //$NON-NLS-1$
        Object priorities = Global.invoke(provider, "getPriorityHelper"); //$NON-NLS-1$
        int restored = 0;
        for (String name : previous.names())
        {
            if (!current.containsKey(name.toLowerCase(Locale.ROOT))
                && Global.invoke(provider, "createSimpleProposals", name, image, context, args[4]) //$NON-NLS-1$
                    instanceof ICompletionProposal proposal)
            {
                Global.invoke(priorities, "adjustDeclareElementPriority", proposal, context.getPrefix(), 150); //$NON-NLS-1$
                restored++;
            }
        }
        logAssistTiming(snapshot.document(), "assistPreviousLocalNames", System.nanoTime(), //$NON-NLS-1$
            "offset=" + snapshot.offset() + " current=" + current.size() + " previous=" + previous.names().size() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " restored=" + restored); //$NON-NLS-1$
    }

    private record AssistSnapshot(IXtextDocument document, int offset,
        java.util.function.BooleanSupplier abort, VirtualMemberAccess virtualAccess, boolean wordProbe,
        boolean validatedPrefix)
    {
        AssistSnapshot(IXtextDocument document, int offset, java.util.function.BooleanSupplier abort)
        {
            this(document, offset, abort, null, false, false);
        }

        boolean matches(XtextResource resource)
        {
            if (abort != null && abort.getAsBoolean() || !(resource instanceof BslResource bsl))
                return false;
            boolean selectedMember = virtualAccess != null && virtualAccess.inserted != null;
            boolean ordinaryWord = wordProbe && validatedPrefix;
            var parse = resource.getParseResult();
            if (parse == null || parse.getRootNode() == null)
                return false;
            if (!selectedMember && !localNamesReady(resource))
            {
                LocalNames previous = ordinaryWord ? LAST_LOCAL_NAMES.get(document) : null;
                if (previous == null)
                    return false;
                String live = document.get();
                if (offset > live.length())
                    return false;
                Method scope = modelTextMatchesUpTo(document, resource, offset)
                    ? methodOnLine(parse.getRootNode(), lineStart(live, offset))
                    : wordSnapshotMethod(document, resource, offset);
                if (!(previous.methodStart() < 0 && previous.offset() == offset || previous.matches(scope, offset)))
                    return false;
            }
            if (virtualAccess != null)
                return resource == virtualAccess.eResource() && parse == virtualAccess.parse
                    && virtualAccess.matchesText(parse.getRootNode().getText(), document.get(), offset);
            if (validatedPrefix && CONSTRUCTOR_PROBE.get() != null
                && constructorMethod(document, resource, CONSTRUCTOR_PROBE.get()) != null)
                return true;
            if (validatedPrefix)
            {
                if (!modelTextMatchesUpTo(document, resource, offset))
                    return ordinaryWord && wordSnapshotMethod(document, resource, offset) != null;
                if (ordinaryWord || bsl.isLinkedBatch())
                    return true;
                return hasParsedMemberReceiver(resource, parse.getRootNode());
            }
            if (!bsl.isLinkedBatch())
                return false;
            ICompositeNode root = parse.getRootNode();
            String model = root.getText();
            String live = document.get();
            if (matchesText(model, live, offset))
                return true;
            return wordProbe && matchesWordProbe(root, model, live, offset);
        }

        private boolean hasParsedMemberReceiver(XtextResource resource, ICompositeNode root)
        {
            int dot = offset - 1;
            String text = root.getText();
            Expression receiver = dot > 0 && dot < text.length() && text.charAt(dot) == '.'
                ? SmartContentAssistProcessor.ReceiverTypeLabel.receiverInResource(resource, dot, offset) : null;
            logAssistTiming(document, "memberSnapshotScope", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                + " batchLinked=false receiver=" + (receiver == null ? "-" : receiver.getClass().getSimpleName())); //$NON-NLS-1$ //$NON-NLS-2$
            // Список членов рассчитывает тип своего получателя в штатном BslProposalProvider.
            return receiver != null;
        }

        private static boolean matchesVirtualDot(String model, String live, int offset)
        {
            int dot = offset - 1;
            if (dot <= 0 || offset > live.length() || live.charAt(dot) != '.'
                || !model.regionMatches(0, live, 0, dot) || filterEnd(model, dot) != dot)
                return false;
            int suffix = filterEnd(live, offset);
            int modelSuffix = dot < model.length() && model.charAt(dot) == '.' ? filterEnd(model, offset) : dot;
            return model.length() - modelSuffix == live.length() - suffix
                && model.regionMatches(modelSuffix, live, suffix, live.length() - suffix);
        }

        private static boolean matchesText(String model, String live, int offset)
        {
            if (offset == Integer.MAX_VALUE)
                return model.equals(live);
            if (offset < 0 || offset > live.length() || !model.regionMatches(0, live, 0, offset))
                return false;
            int modelEnd = filterEnd(model, offset);
            int liveEnd = filterEnd(live, offset);
            // Снимок может отставать только на набираемый префикс. Изменения остального
            // текста могут изменить область видимости или типы, в том числе после каретки.
            return model.length() - modelEnd == live.length() - liveEnd
                && model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd)
                && (offset > 0 && live.charAt(offset - 1) == '.'
                    || modelEnd <= liveEnd && model.regionMatches(offset, live, offset, modelEnd - offset));
        }

        private static boolean matchesWordProbe(ICompositeNode root, String model, String live, int offset)
        {
            if (offset < 0 || offset >= live.length() || !model.regionMatches(0, live, 0, offset))
                return false;
            int liveEnd = filterEnd(live, offset);
            if (liveEnd == offset)
                return false;
            var leaf = BslNodeLookup.leafAt(root, offset);
            EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
            while (semantic != null && !(semantic instanceof SimpleStatement))
                semantic = semantic.eContainer();
            if (!(semantic instanceof SimpleStatement statement) || statement.getRight() != null)
                return false;
            Expression expression = statement.getLeft();
            var node = NodeModelUtils.getNode(expression);
            if (node == null || node.getOffset() != offset)
                return false;
            // После удаления старого «Имя.Член» и начала ввода слова позиция штатного
            // словаря та же. Допускаем только чтение простой цепочки без вызовов и присваивания.
            while (expression instanceof DynamicFeatureAccess access)
                expression = access.getSource();
            int modelEnd = node.getEndOffset();
            return expression instanceof StaticFeatureAccess
                && model.length() - modelEnd == live.length() - liveEnd
                && model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd);
        }

        private static int filterEnd(String text, int offset)
        {
            while (offset < text.length()
                && (Character.isLetterOrDigit(text.charAt(offset)) || text.charAt(offset) == '_'))
                offset++;
            return offset;
        }
    }

    private static final java.util.regex.Pattern CONSTRUCTOR_LINE_PREFIX = java.util.regex.Pattern.compile(
        "[ \\t]*(?:[\\p{L}_][\\p{L}\\p{N}_]*[ \\t]*=[ \\t]*)?(?:Новый|New)[ \\t]+", //$NON-NLS-1$
        java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

    private static int lineStart(String text, int offset)
    {
        return Math.max(text.lastIndexOf('\n', offset - 1), text.lastIndexOf('\r', offset - 1)) + 1;
    }

    private static int lineEnd(String text, int offset)
    {
        while (offset < text.length() && text.charAt(offset) != '\n' && text.charAt(offset) != '\r')
            offset++;
        return offset;
    }

    private static Method methodOnLine(ICompositeNode root, int start)
    {
        var leaf = BslNodeLookup.leafAt(root, start);
        for (org.eclipse.xtext.nodemodel.INode node = leaf; node != null; node = node.getParent())
        {
            if (node.getSemanticElement() instanceof Method method)
                return method;
        }
        return null;
    }

    private static Method wordSnapshotMethod(IDocument doc, XtextResource resource, int offset)
    {
        var root = resource.getParseResult().getRootNode();
        String live = doc.get();
        if (offset <= 0 || offset > live.length())
            return null;
        int start = lineStart(live, offset);
        int liveEnd = lineEnd(live, offset);
        int wordEnd = AssistSnapshot.filterEnd(live, offset);
        String model = root.getText();
        String prefix = live.substring(start, offset);
        if (!WORD_LINE_PREFIX.matcher(prefix).matches() || wordEnd == offset && prefix.indexOf('=') < 0)
            return null;
        String suffix = live.substring(wordEnd, liveEnd).strip();
        if (!suffix.isEmpty() && !suffix.equals(";")) //$NON-NLS-1$
            return null;
        int modelEnd = model.length() - (live.length() - liveEnd);
        if (modelEnd < 0 || !model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd))
            return null;
        if (start < model.length() && modelEnd >= start && lineEnd(model, start) == modelEnd
            && model.regionMatches(0, live, 0, start))
            return methodOnLine(root, start);
        Method scope = modelEnd == 0 ? null : methodOnLine(root, modelEnd - 1);
        var methodNode = scope == null ? null : NodeModelUtils.getNode(scope);
        var firstStatement = scope == null || scope.getStatements().isEmpty()
            ? null : NodeModelUtils.getNode(scope.getStatements().get(0));
        boolean sameBody = methodNode != null && firstStatement != null
            && wordEditStaysInMethodBody(model, modelEnd, live, offset, firstStatement.getOffset(),
                methodNode.getEndOffset());
        logAssistTiming(doc, "wordSnapshotMethodBody", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " modelEnd=" + modelEnd + " method=" + (scope == null ? "-" : scope.getName()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " sameBody=" + sameBody); //$NON-NLS-1$
        return sameBody ? scope : null;
    }

    private static final java.util.regex.Pattern WORD_SCOPE_BOUNDARY = java.util.regex.Pattern.compile(
        "[#&]|(?<![\\p{L}\\p{N}_])(?:Процедура|Функция|КонецПроцедуры|КонецФункции" //$NON-NLS-1$
            + "|Procedure|Function|EndProcedure|EndFunction)(?![\\p{L}\\p{N}_])", //$NON-NLS-1$
        java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

    /** Хвост после текущей строки уже совпал. Заголовок и объявления до тела тоже должны совпасть. */
    private static boolean wordEditStaysInMethodBody(String model, int modelEnd, String live, int offset,
        int bodyStart, int methodEnd)
    {
        if (bodyStart > Math.min(modelEnd, offset) || modelEnd >= methodEnd
            || !model.regionMatches(0, live, 0, bodyStart))
            return false;
        int firstChanged = bodyStart;
        while (firstChanged < modelEnd && firstChanged < offset
            && model.charAt(firstChanged) == live.charAt(firstChanged))
            firstChanged++;
        // Сканируем и конец строки до пробы: правка могла зацепить границу или директиву посередине токена.
        firstChanged = Math.max(bodyStart, lineStart(live, firstChanged));
        return !WORD_SCOPE_BOUNDARY.matcher(model).region(firstChanged, modelEnd).find()
            && !WORD_SCOPE_BOUNDARY.matcher(live).region(firstChanged, offset).find();
    }

    static ContentAssistContext[] ensureWordSnapshotContext(ITextViewer viewer, int offset,
        XtextResource resource, ContentAssistContext[] contexts)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (snapshot == null || !snapshot.wordProbe() || !snapshot.validatedPrefix()
            || snapshot.document() != viewer.getDocument() || snapshot.offset() != offset
            || modelTextMatchesUpTo(snapshot.document(), resource, offset))
            return contexts;
        Method method = wordSnapshotMethod(snapshot.document(), resource, offset);
        if (method == null)
            throw new AssistSnapshotChanged();
        var original = contexts == null ? new ContentAssistContext[0] : contexts;
        for (var context : original)
        {
            if (context.getOffset() == offset && context.getPrefix().isEmpty()
                && EcoreUtil2.getContainerOfType(context.getCurrentModel(), Method.class) == method
                && hasWordRule(context))
            {
                logAssistTiming(snapshot.document(), "wordSnapshotLiveSyntax", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                    + " contexts=" + original.length + " nativeScope=true supplemented=false" //$NON-NLS-1$ //$NON-NLS-2$
                    + " acceptedContext=" + Integer.toHexString(System.identityHashCode(context)) //$NON-NLS-1$
                    + " method=" + method.getName()); //$NON-NLS-1$
                return contexts;
            }
        }

        // Для простого слова или правой части присваивания Primary -> FeatureResolving
        // запускает штатный словарь EDT. Сохраняем остальные правила, найденные в живом тексте.
        var services = resource.getResourceServiceProvider();
        var grammar = services == null ? null : services.get(BslGrammarAccess.class);
        var builder = services == null ? null : services.get(ContentAssistContext.Builder.class);
        var node = NodeModelUtils.getNode(method);
        boolean supplemented = node != null && grammar != null && builder != null;
        logAssistTiming(snapshot.document(), "wordSnapshotLiveSyntax", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " contexts=" + original.length + " nativeScope=false supplemented=" + supplemented); //$NON-NLS-1$ //$NON-NLS-2$
        if (!supplemented)
            throw new AssistSnapshotChanged();
        var parse = resource.getParseResult();
        var statement = new VirtualStatement(method);
        attachVirtualNode(statement, node, parse.getRootNode().getText());
        int end = SmartContentAssistProcessor.computeIdentifierWordEnd(snapshot.document(), offset);
        builder.setRootModel(parse.getRootASTElement()).setRootNode(parse.getRootNode())
            .setCurrentNode(NodeModelUtils.getNode(statement)).setLastCompleteNode(node)
            .setCurrentModel(statement).setPreviousModel(statement)
            .setResource(resource).setViewer(viewer).setOffset(offset)
            .setPrefix("").setSelectedText("").setReplaceRegion(new Region(offset, end - offset)) //$NON-NLS-1$ //$NON-NLS-2$
            .setMatcher(original.length == 0 ? new PrefixMatcher.IgnoreCase() : original[0].getMatcher());
        builder.accept(grammar.getPrimaryAccess().getFeatureResolvingParserRuleCall_1());
        var result = new ArrayList<ContentAssistContext>(original.length + 1);
        result.add(builder.toContext());
        for (var context : original)
        {
            if (hasWordRule(context))
            {
                // Убираем только словарь с неверной привязкой к модели, сохраняя остальные
                // элементы грамматики этого контекста с их исходными параметрами.
                var remaining = services.get(ContentAssistContext.Builder.class);
                remaining.setRootModel(context.getRootModel()).setRootNode(context.getRootNode())
                    .setCurrentNode(context.getCurrentNode()).setLastCompleteNode(context.getLastCompleteNode())
                    .setCurrentModel(context.getCurrentModel()).setPreviousModel(context.getPreviousModel())
                    .setResource(context.getResource()).setViewer(context.getViewer()).setOffset(context.getOffset())
                    .setPrefix(context.getPrefix()).setSelectedText(context.getSelectedText())
                    .setReplaceRegion(context.getReplaceRegion()).setMatcher(context.getMatcher());
                for (var element : context.getFirstSetGrammarElements())
                    if (!isWordRule(element))
                        remaining.accept(element);
                result.add(remaining.toContext());
            }
            else
                result.add(context);
        }
        return result.toArray(ContentAssistContext[]::new);
    }

    private static boolean hasWordRule(ContentAssistContext context)
    {
        return context.getFirstSetGrammarElements().stream().anyMatch(ContentAssistSessionReloader::isWordRule);
    }

    private static boolean isWordRule(org.eclipse.xtext.AbstractElement element)
    {
        return element instanceof RuleCall call && call.getRule() != null
            && "FeatureResolving".equals(call.getRule().getName()); //$NON-NLS-1$
    }

    private static Method constructorMethod(IDocument doc, XtextResource resource, int typeStart)
    {
        var parse = resource.getParseResult();
        if (parse == null || parse.getRootNode() == null)
            return null;
        var root = parse.getRootNode();
        String live = doc.get();
        String model = root.getText();
        if (typeStart <= 0 || typeStart > live.length())
            return null;
        int start = lineStart(live, typeStart);
        int liveEnd = lineEnd(live, typeStart);
        int modelEnd = lineEnd(model, start);
        if (!CONSTRUCTOR_LINE_PREFIX.matcher(live.substring(start, typeStart)).matches()
            || !model.regionMatches(0, live, 0, start)
            || model.length() - modelEnd != live.length() - liveEnd
            || !model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd)
            || !live.substring(AssistSnapshot.filterEnd(live, typeStart), liveEnd).strip().matches(";?")) //$NON-NLS-1$
            return null;
        return methodOnLine(root, start);
    }

    private static final class VirtualStatement extends SimpleStatementImpl
    {
        private final Method method;

        VirtualStatement(Method method)
        {
            this.method = method;
        }

        @Override public EObject eContainer() { return method; }
        @Override public InternalEObject eInternalContainer() { return (InternalEObject) method; }
        @Override public Resource eResource() { return method.eResource(); }
    }

    static <T> T tryComputeConstructorSnapshot(IXtextDocument doc, int offset, int typeStart,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<T> body)
    {
        CONSTRUCTOR_PROBE.set(typeStart);
        try
        {
            return tryComputeOnReadyAssistSnapshot(doc, offset, false, abort, body);
        }
        finally
        {
            CONSTRUCTOR_PROBE.remove();
        }
    }

    static ContentAssistContext[] ensureConstructorContext(ITextViewer viewer, int offset,
        XtextResource resource, ContentAssistContext[] contexts)
    {
        Integer typeStart = CONSTRUCTOR_PROBE.get();
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (typeStart == null || snapshot == null || snapshot.document() != viewer.getDocument()
            || snapshot.offset() != offset)
            return contexts;
        Method method = constructorMethod(snapshot.document(), resource, typeStart);
        var services = resource.getResourceServiceProvider();
        var builder = services == null ? null : services.get(ContentAssistContext.Builder.class);
        var grammar = services == null ? null : services.get(BslGrammarAccess.class);
        var node = method == null ? null : NodeModelUtils.getNode(method);
        logAssistTiming(snapshot.document(), "constructorSnapshot", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " typeStart=" + typeStart + " method=" + (method == null ? "-" : method.getName()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " ready=" + (node != null && builder != null && grammar != null)); //$NON-NLS-1$
        if (node == null || builder == null || grammar == null)
            return contexts;
        var parse = resource.getParseResult();
        var statement = new VirtualStatement(method);
        attachVirtualNode(statement, node, parse.getRootNode().getText());
        var current = NodeModelUtils.getNode(statement);
        int end = SmartContentAssistProcessor.computeIdentifierWordEnd(snapshot.document(), typeStart);
        builder.setRootModel(parse.getRootASTElement()).setRootNode(parse.getRootNode())
            .setCurrentNode(current).setLastCompleteNode(node)
            .setCurrentModel(statement).setPreviousModel(statement)
            .setResource(resource).setViewer(viewer).setOffset(offset)
            .setPrefix("").setSelectedText("").setReplaceRegion(new Region(typeStart, end - typeStart)) //$NON-NLS-1$ //$NON-NLS-2$
            .setMatcher(contexts != null && contexts.length != 0 ? contexts[0].getMatcher()
                : new PrefixMatcher.IgnoreCase());
        builder.accept(grammar.getCreatorAccess().getTypeAssignment_1_1_1());
        return new ContentAssistContext[] { builder.toContext() };
    }

    /** Повторяем проверку под монитором ресурса и блокировкой чтения EDT. */
    private static boolean canReadAssistSnapshot(Object locker)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (snapshot == null || Global.getField(locker, "this$0") != snapshot.document()) //$NON-NLS-1$
            return false;
        boolean ready = Global.getField(snapshot.document(), "resource") instanceof XtextResource resource //$NON-NLS-1$
            && snapshot.matches(resource);
        logAssistTiming(snapshot.document(), "snapshotRead", System.nanoTime(), //$NON-NLS-1$
            "end=" + snapshot.offset() + " ready=" + ready + " wordProbe=" + snapshot.wordProbe() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " validatedPrefix=" + snapshot.validatedPrefix()); //$NON-NLS-1$
        if (!ready && isRetryableAssistSnapshot(snapshot))
            throw new AssistSnapshotChanged();
        return ready;
    }

    private static boolean isRetryableAssistSnapshot(AssistSnapshot snapshot)
    {
        return snapshot.offset() == Integer.MAX_VALUE || snapshot.virtualAccess() != null || snapshot.validatedPrefix();
    }

    private static void retryBusyAssistSnapshot(Object locker)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (snapshot != null && isRetryableAssistSnapshot(snapshot)
            && Global.getField(locker, "this$0") == snapshot.document()) //$NON-NLS-1$
            throw new AssistSnapshotChanged();
    }

    /**
     * Узел для одного вызова complete_ExtName. Получатель остаётся в исходном дереве:
     * установка containment-ссылки setSource сняла бы его с родителя.
     */
    private static final class VirtualMemberAccess extends DynamicFeatureAccessImpl
    {
        private final Expression receiver;
        private final Expression position;
        private final org.eclipse.xtext.parser.IParseResult parse;
        private final InsertedReceiver inserted;
        private final int anchorStart;
        private final int modelReceiverEnd;
        private boolean contextUsed;
        private boolean contextSupplied;
        private int accepted;

        VirtualMemberAccess(Expression receiver, Expression position, org.eclipse.xtext.parser.IParseResult parse,
            ICompositeNode receiverNode, String modelText, InsertedReceiver inserted, int anchorStart, int modelReceiverEnd)
        {
            this.receiver = receiver;
            this.position = position;
            this.parse = parse;
            this.inserted = inserted;
            this.anchorStart = anchorStart;
            this.modelReceiverEnd = modelReceiverEnd;

            // EDT сравнивает диапазон узла с правой частью присваивания для выбора ожидаемого типа.
            attachVirtualNode(this, receiverNode, modelText);
        }

        boolean matchesText(String modelText, String live, int offset)
        {
            return inserted == null ? AssistSnapshot.matchesVirtualDot(modelText, live, offset)
                : inserted.matches(modelText, live, anchorStart, modelReceiverEnd, offset);
        }

        @Override public Expression getSource() { return receiver; }
        @Override public EObject eContainer() { return position.eContainer(); }
        @Override public InternalEObject eInternalContainer() { return ((InternalEObject)position).eInternalContainer(); }
        @Override public EStructuralFeature eContainingFeature() { return position.eContainingFeature(); }
        @Override public EReference eContainmentFeature() { return position.eContainmentFeature(); }
        @Override public Resource eResource() { return position.eResource(); }
    }

    private static void attachVirtualNode(EObject target, ICompositeNode node, String modelText)
    {
        var builder = new NodeModelBuilder();
        var root = builder.newRootNode(modelText);
        var copy = builder.newCompositeNode(node.getGrammarElement(), 0, root);
        builder.newLeafNode(node.getOffset(), node.getLength(), node.getGrammarElement(), false, null, copy);
        builder.associateWithSemanticElement(copy, target);
    }

    private static final class VirtualReceiverAccess extends StaticFeatureAccessImpl
    {
        private final Expression position;

        VirtualReceiverAccess(Expression position, ICompositeNode node, String modelText, InsertedReceiver inserted)
        {
            this.position = position;
            setName(inserted.name());
            for (EObject feature : inserted.features())
            {
                var entry = BslFactory.eINSTANCE.createFeatureEntry();
                entry.setFeature(feature);
                getFeatureEntries().add(entry);
            }
            attachVirtualNode(this, node, modelText);
        }

        @Override public EObject eContainer() { return position.eContainer(); }
        @Override public InternalEObject eInternalContainer() { return ((InternalEObject)position).eInternalContainer(); }
        @Override public EStructuralFeature eContainingFeature() { return position.eContainingFeature(); }
        @Override public EReference eContainmentFeature() { return position.eContainmentFeature(); }
        @Override public Resource eResource() { return position.eResource(); }
    }

    static record InsertedReceiver(int start, String name, List<? extends EObject> features, int dot,
        InsertedReceiver parent, int replacementStart)
    {
        InsertedReceiver(int start, String name, List<? extends EObject> features, int dot, InsertedReceiver parent)
        {
            this(start, name, features, dot, parent, start);
        }

        boolean matches(String model, String live, int anchorStart, int modelEnd, int offset)
        {
            if (dot < 0 || dot + 1 != offset || offset > live.length() || live.charAt(dot) != '.'
                || !model.regionMatches(0, live, 0, anchorStart))
                return false;
            for (InsertedReceiver part = this; part != null && part.replacementStart() >= anchorStart; part = part.parent())
                if (!live.regionMatches(part.start(), part.name(), 0, part.name().length())
                    || live.charAt(part.dot()) != '.')
                    return false;
            int liveEnd = AssistSnapshot.filterEnd(live, offset);
            return model.length() - modelEnd == live.length() - liveEnd
                && model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd);
        }

        boolean editsMemberFilter(DocumentEvent event)
        {
            if (dot < 0 || event.getOffset() <= dot)
                return false;
            String text = event.getText();
            if (text != null && AssistSnapshot.filterEnd(text, 0) != text.length())
                return false;
            try
            {
                for (int i = dot + 1; i < event.getOffset(); i++)
                    if (!SmartContentAssistProcessor.isFilterChar(event.getDocument().getChar(i)))
                        return false;
                return true;
            }
            catch (BadLocationException e)
            {
                return false;
            }
        }
    }

    private void rememberInsertedReceiver(DocumentEvent event)
    {
        InsertedReceiver previous = insertedReceiver;
        insertedReceiver = null;
        String text = event.getText();
        if (previous != null && previous.dot() < 0 && ".".equals(text) && event.getLength() == 0 //$NON-NLS-1$
            && event.getOffset() == previous.start() + previous.name().length())
        {
            insertedReceiver = new InsertedReceiver(previous.start(), previous.name(), previous.features(),
                event.getOffset(), previous.parent(), previous.replacementStart());
            return;
        }
        ICompletionProposal applying = SmartCompletionProposal.proposalBeingApplied(event.getDocument());
        if (applying == null)
        {
            if (previous != null && previous.dot() == event.getOffset() && event.getLength() == 1
                && (text == null || text.isEmpty()))
            {
                insertedReceiver = new InsertedReceiver(previous.start(), previous.name(), previous.features(),
                    -1, previous.parent(), previous.replacementStart());
                logAssistTiming(event.getDocument(), "insertedReceiver", System.nanoTime(), //$NON-NLS-1$
                    "dotRemoved=" + event.getOffset() + " start=" + previous.start()); //$NON-NLS-1$ //$NON-NLS-2$
            }
            else if (previous != null && previous.editsMemberFilter(event))
                insertedReceiver = previous;
            return;
        }
        ICompletionProposal proposal = SmartContentAssistProcessor.unwrapProposal(applying);
        if (text == null || text.isEmpty()
            || !(proposal instanceof org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal configurable)
            || configurable.getReplacementOffset() != event.getOffset())
        {
            logAssistTiming(event.getDocument(), "insertedReceiverApply", System.nanoTime(), //$NON-NLS-1$
                "start=" + event.getOffset() + " outcome=noReplacement"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        // Форматирование вставки может добавить пробел после знака присваивания.
        int nameStart = 0;
        while (nameStart < text.length() && (text.charAt(nameStart) == ' ' || text.charAt(nameStart) == '\t'))
            nameStart++;
        int nameEnd = AssistSnapshot.filterEnd(text, nameStart);
        if (nameEnd == nameStart || nameEnd != text.length() && !text.substring(nameEnd).equals(".")) //$NON-NLS-1$
        {
            logAssistTiming(event.getDocument(), "insertedReceiverApply", System.nanoTime(), //$NON-NLS-1$
                "start=" + event.getOffset() + " outcome=notMemberName"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        String name = text.substring(nameStart, nameEnd);
        Object info = Global.getField(configurable, "additionalProposalInfo"); //$NON-NLS-1$
        List<? extends EObject> features = selectedReceiverFeatures(info, name);
        logAssistTiming(event.getDocument(), "insertedReceiverApply", System.nanoTime(), //$NON-NLS-1$
            "start=" + event.getOffset() + " info=" + (info == null ? "-" : info.getClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " features=" + features.size() + " variable=" //$NON-NLS-1$ //$NON-NLS-2$
                + (!features.isEmpty() && features.get(0) instanceof Variable));
        if (features.isEmpty())
            return;
        int dot = nameEnd < text.length() ? event.getOffset() + nameEnd : -1;
        InsertedReceiver parent = previous != null && previous.dot() >= 0
            && previous.dot() + 1 == event.getOffset() ? previous : null;
        insertedReceiver = new InsertedReceiver(event.getOffset() + nameStart, name, features, dot, parent,
            event.getOffset());
        logAssistTiming(event.getDocument(), "insertedReceiver", System.nanoTime(), //$NON-NLS-1$
            "start=" + event.getOffset() + " length=" + name.length() + " dot=" + dot //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " leadingWhitespace=" + nameStart + " continued=" + (parent != null)); //$NON-NLS-1$
    }

    private static List<? extends EObject> selectedReceiverFeatures(Object info, String name)
    {
        Object member = info instanceof ProposalElement group && group.getList().size() == 1
            ? group.getList().get(0) : info;
        if (member instanceof FantomVariableOccurrence occurrence
            && occurrence.eGet(BslPackage.Literals.FANTOM_VARIABLE_OCCURRENCE__VARIABLE, false) instanceof Variable variable
            && !variable.eIsProxy() && name.equalsIgnoreCase(variable.getName()))
            return List.of(variable);
        return selectedProperties(info, name);
    }

    private static List<Property> selectedProperties(Object info, String name)
    {
        List<?> members = info instanceof ProposalElement group ? group.getList()
            : info instanceof Property property ? List.of(property) : List.of();
        List<Property> properties = new ArrayList<>(members.size());
        for (Object member : members)
        {
            if (!(member instanceof Property property) || property.eIsProxy()
                || !name.equalsIgnoreCase(property.getName()) && !name.equalsIgnoreCase(property.getNameRu()))
                return List.of();
            if (!properties.contains(property))
                properties.add(property);
        }
        return List.copyOf(properties);
    }

    static InsertedReceiver insertedReceiverAt(ITextViewer viewer, int dot)
    {
        var reloader = viewer instanceof SourceViewer source ? forViewer(source) : null;
        InsertedReceiver inserted = reloader == null ? null : reloader.insertedReceiver;
        return inserted != null && inserted.dot() == dot ? inserted : null;
    }

    private static VirtualMemberAccess findVirtualMemberAccess(IXtextDocument doc, XtextResource resource, int offset,
        InsertedReceiver inserted, boolean localReferencesReady)
    {
        var parse = resource.getParseResult();
        if (parse == null || parse.getRootNode() == null)
            return null;
        String modelText = parse.getRootNode().getText();
        String live = doc.get();
        int dot = offset - 1;
        boolean dotMatches = AssistSnapshot.matchesVirtualDot(modelText, live, offset);
        logAssistTiming(doc, "virtualDotText", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " modelLength=" + modelText.length() + " documentLength=" + live.length() //$NON-NLS-1$ //$NON-NLS-2$
            + " beforeDot=" + (dot >= 0 && modelText.regionMatches(0, live, 0, dot)) //$NON-NLS-1$
            + " dotInSnapshot=" + (dot >= 0 && dot < modelText.length() && modelText.charAt(dot) == '.') //$NON-NLS-1$
            + " matches=" + dotMatches); //$NON-NLS-1$
        if (!localReferencesReady || !dotMatches)
            return findBoundVirtualReceiver(doc, parse, modelText, live, offset, inserted, localReferencesReady);
        var leaf = BslNodeLookup.leafAt(parse.getRootNode(), dot - 1);
        for (EObject current = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
            current != null; current = current.eContainer())
        {
            if (!(current instanceof Expression receiver))
                continue;
            Expression position = receiver;
            if (receiver.eContainer() instanceof DynamicFeatureAccess member && member.getSource() == receiver)
                position = member;
            if (!(position.eContainer() instanceof SimpleStatement))
                continue;
            var node = NodeModelUtils.getNode(receiver);
            if (node != null && node.getEndOffset() == dot
                && (receiver instanceof FeatureAccess || receiver instanceof Invocation || receiver instanceof IndexAccess))
            {
                logAssistTiming(doc, "virtualDotReceiver", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                    + " dotInSnapshot=" + (position != receiver)); //$NON-NLS-1$
                return new VirtualMemberAccess(receiver, position, parse, NodeModelUtils.findActualNodeFor(receiver),
                    modelText, null, -1, dot);
            }
            if (position == receiver)
                break;
        }
        return findBoundVirtualReceiver(doc, parse, modelText, live, offset, inserted, localReferencesReady);
    }

    private static VirtualMemberAccess findBoundVirtualReceiver(IXtextDocument doc,
        org.eclipse.xtext.parser.IParseResult parse, String model, String live, int offset,
        InsertedReceiver inserted, boolean localReferencesReady)
    {
        VirtualMemberAccess selected = findInsertedReceiverAccess(doc, parse, model, live, offset, inserted);
        if (selected != null || !localReferencesReady || offset <= 1 || offset > live.length()
            || live.charAt(offset - 1) != '.')
            return selected;
        int dot = offset - 1;
        int start = dot;
        while (start > 0 && SmartContentAssistProcessor.isFilterChar(live.charAt(start - 1)))
            start--;
        int line = lineStart(live, start);
        String prefix = live.substring(line, start);
        if (start == dot || !WORD_LINE_PREFIX.matcher(prefix).matches()
            || !model.regionMatches(0, live, 0, start))
            return null;
        int liveEnd = AssistSnapshot.filterEnd(live, offset);
        int modelEnd = model.length() - (live.length() - liveEnd);
        if (modelEnd < start || !model.regionMatches(modelEnd, live, liveEnd, live.length() - liveEnd)
            || !live.regionMatches(true, start, model, start, modelEnd - start) || modelEnd - start > dot - start)
            return null;
        String name = live.substring(start, dot);
        Method method = methodOnLine(parse.getRootNode(), start);
        var methodNode = method == null ? null : NodeModelUtils.getNode(method);
        List<Variable> matches = new ArrayList<>();
        if (method != null)
        {
            matches.addAll(method.getImplicitVariables());
            matches.addAll(method.getFormalParams());
            for (var declaration : method.getDeclareStatements())
                matches.addAll(declaration.getVariables());
            matches.removeIf(variable -> variable.eIsProxy() || !name.equalsIgnoreCase(variable.getName()));
        }
        logAssistTiming(doc, "virtualTypedLocal", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " start=" + start + " modelEnd=" + modelEnd + " bindings=" + matches.size() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " assignment=" + (prefix.indexOf('=') >= 0)); //$NON-NLS-1$
        if (methodNode == null || matches.size() != 1)
            return null;
        var statement = new VirtualStatement(method);
        var receiver = BslFactory.eINSTANCE.createStaticFeatureAccess();
        receiver.setName(name);
        var entry = BslFactory.eINSTANCE.createFeatureEntry();
        entry.setFeature(matches.get(0));
        receiver.getFeatureEntries().add(entry);
        if (prefix.indexOf('=') >= 0)
            statement.setRight(receiver);
        else
            statement.setLeft(receiver);
        var nodes = new NodeModelBuilder();
        var root = nodes.newRootNode(live);
        var node = nodes.newCompositeNode(methodNode.getGrammarElement(), 0, root);
        nodes.newLeafNode(start, dot - start, methodNode.getGrammarElement(), false, null, node);
        nodes.associateWithSemanticElement(node, receiver);
        var binding = new InsertedReceiver(start, name, List.of(matches.get(0)), dot, null);
        return new VirtualMemberAccess(receiver, receiver, parse, node, live, binding, start, modelEnd);
    }

    private static VirtualMemberAccess findInsertedReceiverAccess(IXtextDocument doc, org.eclipse.xtext.parser.IParseResult parse,
        String modelText, String live, int offset, InsertedReceiver inserted)
    {
        if (inserted == null || inserted.dot() != offset - 1 || inserted.features().stream().anyMatch(EObject::eIsProxy))
            return null;
        // AST может заканчиваться на имени перед точкой, уже имеющейся в тексте разбора.
        // Границу заменённой цепочки определяет совпадающий хвост документа, а не конец узла.
        int modelEnd = modelText.length() - (live.length() - AssistSnapshot.filterEnd(live, offset));
        int candidates = 0;
        for (InsertedReceiver anchor = inserted; anchor != null; anchor = anchor.parent())
        {
            int start = anchor.replacementStart();
            if (modelEnd <= start || !inserted.matches(modelText, live, start, modelEnd, offset))
                continue;
            int i = start;
            while (i < modelEnd && (modelText.charAt(i) == '.' || SmartContentAssistProcessor.isFilterChar(modelText.charAt(i))))
                i++;
            if (i != modelEnd)
                continue;
            candidates++;
            var leaf = BslNodeLookup.leafAt(parse.getRootNode(), start);
            EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
            var statement = semantic == null ? null : EcoreUtil2.getContainerOfType(semantic, SimpleStatement.class);
            if (statement == null)
                continue;
            boolean assignment = statement.getRight() != null;
            Expression expression = assignment ? statement.getRight() : statement.getLeft();
            if (!(expression instanceof FeatureAccess position))
                continue;
            var node = NodeModelUtils.findActualNodeFor(position);
            int positionEnd = node == null ? -1 : node.getEndOffset();
            boolean sourceNode = positionEnd > modelEnd;
            // После незавершённой точки внешний узел может захватить имя из следующей строки.
            // Для диапазона берём источник цепочки, для контекста сохраняем исходное выражение.
            // Текст до anchor и после modelEnd уже проверен в InsertedReceiver.matches.
            for (FeatureAccess part = position; node != null && node.getEndOffset() > modelEnd
                && part instanceof DynamicFeatureAccess access && access.getSource() instanceof FeatureAccess source;)
            {
                part = source;
                node = NodeModelUtils.findActualNodeFor(part);
            }
            boolean sourceMatchesBoundary = node != null && (node.getEndOffset() == modelEnd
                || node.getEndOffset() == modelEnd - 1 && modelText.charAt(modelEnd - 1) == '.');
            if (node == null || node.getOffset() > start || node.getEndOffset() < start || node.getEndOffset() > modelEnd
                || sourceNode && !sourceMatchesBoundary)
            {
                logAssistTiming(doc, "virtualSelectedMemberRange", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                    + " assignment=" + assignment + " anchor=" + start + " modelEnd=" + modelEnd //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " positionEnd=" + positionEnd + " sourceNode=" + sourceNode //$NON-NLS-1$ //$NON-NLS-2$
                    + " nodeStart=" + (node == null ? -1 : node.getOffset()) //$NON-NLS-1$
                    + " nodeEnd=" + (node == null ? -1 : node.getEndOffset())); //$NON-NLS-1$
                continue;
            }
            if (inserted.features().get(0) instanceof Variable variable)
            {
                Method scope = EcoreUtil2.getContainerOfType(position, Method.class);
                boolean sameScope = scope != null && variable.eResource() == position.eResource()
                    && EcoreUtil2.getContainerOfType(variable, Method.class) == scope;
                logAssistTiming(doc, "virtualSelectedLocal", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                    + " sameScope=" + sameScope); //$NON-NLS-1$
                if (!sameScope)
                    continue;
            }
            logAssistTiming(doc, "virtualSelectedMember", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                + " anchor=" + start + " modelEnd=" + modelEnd + " nodeEnd=" + node.getEndOffset() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " assignment=" + assignment + " positionEnd=" + positionEnd //$NON-NLS-1$ //$NON-NLS-2$
                + " sourceNode=" + sourceNode); //$NON-NLS-1$
            Expression receiver = new VirtualReceiverAccess(position, node, modelText, inserted);
            return new VirtualMemberAccess(receiver, position, parse, node, modelText, inserted, start, modelEnd);
        }
        logAssistTiming(doc, "virtualSelectedMember", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " modelEnd=" + modelEnd + " matchingTextAnchors=" + candidates); //$NON-NLS-1$ //$NON-NLS-2$
        return null;
    }

    private static Object[] assistMemberContext(Object[] arguments)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        VirtualMemberAccess access = snapshot == null ? null : snapshot.virtualAccess();
        if (access == null)
            return arguments;
        var context = (ContentAssistContext)arguments[1];
        if (snapshot.document() != context.getDocument() || context.getOffset() != snapshot.offset()
            || context.getResource() != access.eResource())
            return arguments;
        // EDT разрешает процедуры у DynamicFeatureAccess, если точка стоит вне правой
        // части присваивания. Узел исходной переменной оставлял в списке только функции.
        var adapted = context.copy().setCurrentModel(access)
            .setPrefix("").setReplaceRegion(new org.eclipse.jface.text.Region(snapshot.offset(), 0)).toContext(); //$NON-NLS-1$
        logAssistTiming(snapshot.document(), "virtualDotProposalContext", System.nanoTime(), "offset=" //$NON-NLS-1$ //$NON-NLS-2$
            + snapshot.offset() + " model=" + adapted.getCurrentModel().getClass().getSimpleName()); //$NON-NLS-1$
        access.contextUsed = true;
        var delegate = (ICompletionProposalAcceptor)arguments[2];
        arguments[0] = access;
        arguments[1] = adapted;
        arguments[2] = new ICompletionProposalAcceptor()
        {
            @Override
            public void accept(ICompletionProposal proposal)
            {
                delegate.accept(proposal);
                if (proposal != null)
                    access.accepted++;
            }

            @Override
            public boolean canAcceptMoreProposals()
            {
                return delegate.canAcceptMoreProposals();
            }
        };
        return arguments;
    }

    static ContentAssistContext[] ensureVirtualMemberContext(ITextViewer viewer, int offset,
        XtextResource resource, ContentAssistContext[] contexts)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        VirtualMemberAccess access = snapshot == null ? null : snapshot.virtualAccess();
        if (access == null || snapshot.document() != viewer.getDocument() || snapshot.offset() != offset
            || access.eResource() != resource)
            return contexts;
        // ExtName может присутствовать в старом контексте с узлами другого выражения.
        // Для виртуальной точки всегда привязываем контекст к найденному получателю.
        ICompositeNode node = NodeModelUtils.getNode(access.position);
        var grammar = GrammarUtil.getGrammar(node.getGrammarElement());
        var rule = grammar == null ? null : GrammarUtil.findRuleForName(grammar, "FeatureResolving"); //$NON-NLS-1$
        if (rule == null)
            return contexts;
        for (RuleCall call : GrammarUtil.containedRuleCalls(rule))
        {
            if (!isMemberNameRule(call))
                continue;
            var services = resource.getResourceServiceProvider();
            var builder = services == null ? null : services.get(ContentAssistContext.Builder.class);
            if (builder == null)
                return contexts;
            builder.setRootModel(access.parse.getRootASTElement()).setRootNode(access.parse.getRootNode())
                .setCurrentNode(node).setLastCompleteNode(node)
                .setCurrentModel(access.position).setPreviousModel(access.position)
                .setResource(resource).setViewer(viewer).setOffset(offset)
                .setPrefix("").setSelectedText("").setReplaceRegion(new Region(offset, 0)) //$NON-NLS-1$ //$NON-NLS-2$
                .setMatcher(contexts != null && contexts.length != 0 ? contexts[0].getMatcher()
                    : new PrefixMatcher.IgnoreCase());
            builder.accept(call);
            access.contextSupplied = true;
            logAssistTiming(snapshot.document(), "virtualDotContext", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                + " anchor=" + node.getOffset() + " originalContexts=" + (contexts == null ? 0 : contexts.length)); //$NON-NLS-1$ //$NON-NLS-2$
            return new ContentAssistContext[] { builder.toContext() };
        }
        return contexts;
    }

    private static boolean isMemberNameRule(RuleCall call)
    {
        return call.getRule() != null && "ExtName".equals(call.getRule().getName()); //$NON-NLS-1$
    }

    /** Список для точки, которой ещё нет в готовом AST. Состав и порядок формирует EDT. */
    static ICompletionProposal[] tryComputeWithVirtualMemberDot(IXtextDocument doc, int offset,
        InsertedReceiver inserted,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<ICompletionProposal[]> body,
        java.util.function.Predicate<ICompletionProposal[]> complete)
    {
        long started = System.nanoTime();
        String outcome = "unavailable"; //$NON-NLS-1$
        int accepted = 0;
        boolean contextSupplied = false;
        boolean usedSelectedBinding = false;
        try
        {
            if (!supportsAssistSnapshot(doc) || !Boolean.getBoolean(ASSIST_MEMBER_CONTEXT + ".woven")) //$NON-NLS-1$
            {
                outcome = "unsupported"; //$NON-NLS-1$
                return null;
            }
            if (abort.getAsBoolean())
            {
                outcome = "aborted"; //$NON-NLS-1$
                return null;
            }
            var sync = assistSyncJob(doc);
            if (!tryBeginAssistSnapshotHold(sync))
            {
                outcome = sync == null ? "noSyncJob" : "syncRuleBusy"; //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            try
            {
                AssistSnapshot snapshot = readOnlyPeekAst(doc, resource ->
                {
                    if (!(resource instanceof BslResource bsl))
                        return null;
                    // Приёмник из выбранной строки уже связан с Property. Для простого
                    // выражения без присваивания его тип не зависит от разрешения локальных ссылок.
                    boolean localReferencesReady = localNamesReady(resource);
                    VirtualMemberAccess access = findVirtualMemberAccess(doc, resource, offset, inserted,
                        localReferencesReady);
                    logAssistTiming(doc, "virtualDotCheck", System.nanoTime(), "modelLinked=" + bsl.isLinkedBatch() //$NON-NLS-1$ //$NON-NLS-2$
                        + " localReady=" + localReferencesReady + " receiverReady=" + (access != null) //$NON-NLS-1$ //$NON-NLS-2$
                        + " anchor=" + (access == null ? -1 : access.anchorStart)); //$NON-NLS-1$
                    return access == null ? null : new AssistSnapshot(doc, offset, abort, access, false, false);
                });
                if (snapshot == null)
                {
                    outcome = "snapshotMismatch"; //$NON-NLS-1$
                    return null;
                }
                usedSelectedBinding = snapshot.virtualAccess().inserted != null;
                ICompletionProposal[] result = computeInitialAssistSnapshot(snapshot, body);
                accepted = snapshot.virtualAccess().accepted;
                contextSupplied = snapshot.virtualAccess().contextSupplied;
                if (accepted > 0 && !abort.getAsBoolean() && complete.test(result))
                {
                    outcome = "ready"; //$NON-NLS-1$
                    return result;
                }
                outcome = result == null ? "deferred" //$NON-NLS-1$
                    : snapshot.virtualAccess().contextUsed ? "incomplete" : "noMemberContext"; //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            finally
            {
                endModelSyncHold();
            }
        }
        catch (AssistSnapshotChanged changed)
        {
            outcome = "changed"; //$NON-NLS-1$
            return null;
        }
        catch (RuntimeException | LinkageError failure)
        {
            outcome = "failed"; //$NON-NLS-1$
            Global.tempLogException("assist-virtual-dot", "offset=" + offset, failure); //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        }
        finally
        {
            long finished = System.nanoTime();
            logAssistTiming(doc, "virtualDot", finished, "end=" + offset + " outcome=" + outcome //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " contextSupplied=" + contextSupplied + " accepted=" + accepted //$NON-NLS-1$ //$NON-NLS-2$
                + " insertedReceiver=" + (inserted != null) + " usedSelectedBinding=" + usedSelectedBinding //$NON-NLS-1$ //$NON-NLS-2$
                + " elapsedNs=" + (finished - started)); //$NON-NLS-1$
        }
    }

    private static final class AssistSnapshotChanged extends RuntimeException
    {
        private static final long serialVersionUID = 1L;
    }

    static boolean supportsAssistSnapshot(IDocument doc)
    {
        return hasPeekRead(doc)
            && System.getProperty(DOC_LOCKER_PATCH, "").endsWith(" snapshot=1"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Первый список читает готовый префикс, не ставя ContentAssistResourceSync в очередь. */
    static <T> T tryComputeOnReadyAssistSnapshot(IXtextDocument doc, int offset, boolean wordProbe,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<T> body)
    {
        long started = System.nanoTime();
        String outcome = "busy"; //$NON-NLS-1$
        boolean held = false;
        try
        {
            if (abort.getAsBoolean())
            {
                outcome = "canceled"; //$NON-NLS-1$
                return null;
            }
            if (wordProbe && Global.getField(doc, "resource") instanceof BslResource resource //$NON-NLS-1$
                && BslResolveCrossReferencesJob.findJobsByResource(resource).stream().anyMatch(job ->
                    job.getState() == org.eclipse.core.runtime.jobs.Job.RUNNING
                        && Global.getField(job, "resource") == resource)) //$NON-NLS-1$
            {
                outcome = "crossReferencesBusy"; //$NON-NLS-1$
                return null;
            }
            held = tryBeginAssistSnapshotHold(assistSyncJob(doc));
            if (!held)
                return null;
            AssistSnapshot snapshot = new AssistSnapshot(doc, offset, abort, null, wordProbe, true);
            if (!Boolean.TRUE.equals(readOnlyPeekAst(doc, resource ->
            {
                // Для словаря matches проверяет подходящий контекст и доступность локальных
                // имён, включая последний снимок. Полное связывание нужно фоновой догрузке.
                boolean ready = snapshot.matches(resource);
                if (wordProbe)
                    logAssistTiming(doc, "wordSnapshotScope", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                        + " ready=" + ready + " batchLinked=" + (resource instanceof BslResource bsl && bsl.isLinkedBatch()) //$NON-NLS-1$ //$NON-NLS-2$
                        + " localReady=" + Global.invoke(resource, "isLocalResolveCrossReference")); //$NON-NLS-1$ //$NON-NLS-2$
                return ready;
            })))
            {
                outcome = "prefixPending"; //$NON-NLS-1$
                return null;
            }
            outcome = "ready"; //$NON-NLS-1$
            return computeInitialAssistSnapshot(snapshot, body);
        }
        catch (AssistSnapshotChanged changed)
        {
            outcome = "changed"; //$NON-NLS-1$
            return null;
        }
        finally
        {
            if (held)
                endModelSyncHold();
            logAssistTiming(doc, "initialSnapshot", System.nanoTime(), "offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                + " outcome=" + outcome + " elapsedNs=" + (System.nanoTime() - started)); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    /** Фоновая догрузка читает только уже синхронизированную модель. */
    static <T> T tryComputeOnCurrentAssistSnapshot(IXtextDocument doc, java.util.function.BooleanSupplier abort,
        java.util.function.Supplier<T> body)
    {
        if (!tryBeginAssistSnapshotHold(assistSyncJob(doc)))
            return null;
        try
        {
            AssistSnapshot snapshot = new AssistSnapshot(doc, Integer.MAX_VALUE, abort);
            long stamp = modificationStamp(doc);
            if (!Boolean.TRUE.equals(readOnlyPeekAst(doc, snapshot::matches)))
                return null;
            T result = computeOnAssistSnapshot(snapshot, body);
            boolean unchanged = stamp == -1 ? Boolean.TRUE.equals(readOnlyPeekAst(doc, snapshot::matches))
                : stamp == modificationStamp(doc);
            return unchanged ? result : null;
        }
        catch (AssistSnapshotChanged changed)
        {
            return null;
        }
        finally
        {
            endModelSyncHold();
        }
    }

    private static <T> T computeInitialAssistSnapshot(AssistSnapshot snapshot, java.util.function.Supplier<T> body)
    {
        IDocument doc = snapshot.document();
        try (AssistPriority priority = AssistPriority.begin(doc))
        {
            // Монитор модели освобождён по выходе из tryReadOnly. Последующая обработка
            // замечаний EDT может продолжаться параллельно с первым показом списка.
            org.eclipse.core.runtime.jobs.Job validation = priority == null ? null : priority.validation.get();
            boolean running = validation != null && validation.getState() == org.eclipse.core.runtime.jobs.Job.RUNNING;
            boolean modelReadFinished = running && BslXtextDocumentHook.validationModelReadFinished(validation);
            if (running && !modelReadFinished)
            {
                logAssistTiming(doc, "initialSnapshotValidation", System.nanoTime(), "outcome=yield modelReadFinished=false"); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            logAssistTiming(doc, "initialSnapshotValidation", System.nanoTime(), "outcome=read modelReadFinished=" //$NON-NLS-1$ //$NON-NLS-2$
                + modelReadFinished);
            return computeOnAssistSnapshot(snapshot, body);
        }
    }

    private static <T> T computeOnAssistSnapshot(AssistSnapshot snapshot, java.util.function.Supplier<T> body)
    {
        if (snapshot == null)
            return body.get();
        AssistSnapshot previous = ASSIST_SNAPSHOT.get();
        ASSIST_SNAPSHOT.set(snapshot);
        try
        {
            return body.get();
        }
        finally
        {
            if (previous == null)
                ASSIST_SNAPSHOT.remove();
            else
                ASSIST_SNAPSHOT.set(previous);
        }
    }

    /**
     * Дождаться модели, по которой штатный расчёт даст члены после точки. Замер 15.10.2026
     * 09:59: по модели без точки — только шаблон (1,2 с впустую, да ещё под удержанием,
     * которое не пускало разбор); по модели с точкой, но без разрешённых ссылок —
     * тоже только шаблон. Поэтому ждём, пока разбор не идёт, текст модели до {@code end}
     * совпадает с документом (набор после точки не мешает) и ссылки разрешены. Отставшую
     * модель догоняем штатным заданием сами; удержание при этом не берём.
     *
     * @return {@code false} — запрос устарел ({@code abort}) или вышел потолок
     */
    static boolean waitModelReadyUpTo(IDocument doc, int end, java.util.function.BooleanSupplier abort)
    {
        try (AssistPriority priority = AssistPriority.begin(doc))
        {
            return waitModelReadyUpToInternal(doc, end, abort);
        }
    }

    private static boolean waitModelReadyUpToInternal(IDocument doc, int end,
                                                      java.util.function.BooleanSupplier abort)
    {
        org.eclipse.core.runtime.jobs.Job job = assistSyncJob(doc);
        if (job == null || doc == null)
            return true;
        long t0 = System.nanoTime();
        long matchedAtNs = 0L;
        int steps = 0;
        String why = "ready"; //$NON-NLS-1$
        boolean ok = true;
        while (true)
        {
            if (abort != null && abort.getAsBoolean())
            {
                why = "aborted"; //$NON-NLS-1$
                ok = false;
                break;
            }
            long waitedMs = (System.nanoTime() - t0) / 1_000_000L;
            if (waitedMs >= MODEL_READY_CAP_MS)
            {
                why = "cap"; //$NON-NLS-1$
                ok = false;
                break;
            }
            if (job.getState() == org.eclipse.core.runtime.jobs.Job.NONE)
            {
                if (!modelTextMatchesUpTo(doc, end))
                {
                    matchedAtNs = 0L;
                    job.schedule();
                }
                else
                {
                    if (matchedAtNs == 0L)
                        matchedAtNs = System.nanoTime();
                    Object resource = Global.getField(doc, "resource"); //$NON-NLS-1$
                    boolean resolved = !Boolean.FALSE.equals(
                        Global.invoke(resource, "isLocalResolveCrossReference")); //$NON-NLS-1$
                    if (resolved)
                        break;
                    if ((System.nanoTime() - matchedAtNs) / 1_000_000L >= LOCAL_RESOLVE_GRACE_MS)
                    {
                        why = "resolveGrace"; //$NON-NLS-1$
                        break;
                    }
                }
            }
            steps++;
            boolean idle = job.getState() == org.eclipse.core.runtime.jobs.Job.NONE;
            if (idle)
            {
                // join у незапланированного задания возвращается сразу — ждём шагом сами.
                try
                {
                    Thread.sleep(MODEL_SYNC_JOIN_STEP_MS);
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                    why = "interrupted"; //$NON-NLS-1$
                    ok = false;
                    break;
                }
            }
            else if (!joinStep(job, abort))
            {
                why = "aborted"; //$NON-NLS-1$
                ok = false;
                break;
            }
        }
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        if (steps > 0 || !ok)
            SmartContentAssistProcessor.uiBlockLog("modelReady.wait", //$NON-NLS-1$
                "why=" + why + " ms=" + ms + " steps=" + steps + " end=" + end); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        return ok;
    }

    /**
     * Члены после точки: готовность текста до точки проверяем под удержанием разбора,
     * даже если синхронизация хвоста уже поставлена. Удержание сохраняем до конца body;
     * штатный расчёт выполняет собственное защищённое чтение документа.
     *
     * <p>Документ не BSL (язык запросов: «Редактор запроса», динамический список, схема
     * компоновки) не умеет {@code readOnlyDataModelWithoutSync} — это метод только
     * {@code BslXtextDocument}, и проверка через {@link #readOnlyPeekAst} не дала бы «готово»
     * никогда (issue 1003). Для него — ожидание без блокировки документа
     * ({@link #waitModelReadyUpTo}), как до введения удержания.
     */
    static <T> T withMemberModelReady(IXtextDocument doc, int end,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<T> body)
    {
        return withCompletionModelReady(doc, end, false, abort, body);
    }

    static <T> T withWordModelReady(IXtextDocument doc, int end, boolean wordProbe,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<T> body)
    {
        return withCompletionModelReady(doc, end, wordProbe, abort, body);
    }

    private static <T> T withCompletionModelReady(IXtextDocument doc, int end, boolean wordProbe,
        java.util.function.BooleanSupplier abort, java.util.function.Supplier<T> body)
    {
        if (!hasPeekRead(doc))
        {
            return waitModelReadyUpTo(doc, end, abort) ? body.get() : null;
        }
        long started = System.nanoTime();
        long[] matchedAt = { 0L };
        int[] state = { 0 };
        int attempts = 0;
        String outcome = "aborted"; //$NON-NLS-1$
        org.eclipse.core.runtime.jobs.Job job = assistSyncJob(doc);
        try (AssistPriority priority = AssistPriority.begin(doc))
        {
            boolean snapshotWoven = supportsAssistSnapshot(doc);
            AssistSnapshot snapshot = snapshotWoven ? new AssistSnapshot(doc, end, abort, null, wordProbe, false) : null;
            if (snapshot != null && tryBeginAssistSnapshotHold(job))
            {
                try
                {
                    boolean ready = Boolean.TRUE.equals(readOnlyPeekAst(doc, snapshot::matches));
                    logAssistTiming(doc, "snapshotCheck", System.nanoTime(), //$NON-NLS-1$
                        "end=" + end + " ready=" + ready + " wordProbe=" + wordProbe); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    if (ready)
                    {
                        outcome = "snapshot"; //$NON-NLS-1$
                        return computeOnAssistSnapshot(snapshot, body);
                    }
                }
                finally
                {
                    endModelSyncHold();
                }
            }
            else
                logAssistTiming(doc, "snapshotCheck", System.nanoTime(), //$NON-NLS-1$
                    "end=" + end + " ready=false snapshotWoven=" + snapshotWoven); //$NON-NLS-1$ //$NON-NLS-2$
            while (abort == null || !abort.getAsBoolean())
            {
                if ((System.nanoTime() - started) / 1_000_000L >= MODEL_READY_CAP_MS)
                {
                    outcome = "cap"; //$NON-NLS-1$
                    return null;
                }
                int attempt = ++attempts;
                long attemptStarted = System.nanoTime();
                MemberModelResult<T> result = withModelSyncHeld(doc, abort, true, () ->
                {
                    if (abort != null && abort.getAsBoolean())
                        return null;
                    long peekStarted = System.nanoTime();
                    boolean[] batchLinked = { false };
                    Boolean ready = readOnlyPeekAst(doc, resource ->
                    {
                        if (!modelTextMatchesUpTo(doc, end))
                        {
                            matchedAt[0] = 0L;
                            state[0] = 0;
                            return false;
                        }
                        if (matchedAt[0] == 0L)
                            matchedAt[0] = System.nanoTime();
                        boolean resolved = !Boolean.FALSE.equals(
                            Global.invoke(resource, "isLocalResolveCrossReference")); //$NON-NLS-1$
                        state[0] = resolved ? 2 : 1;
                        batchLinked[0] = resource instanceof BslResource && ((BslResource)resource).isLinkedBatch();
                        return resolved || (System.nanoTime() - matchedAt[0]) / 1_000_000L
                            >= LOCAL_RESOLVE_GRACE_MS;
                    });
                    SmartContentAssistProcessor.uiBlockLog("modelReady.attempt", //$NON-NLS-1$
                        "end=" + end + " attempt=" + attempt + " state=" + state[0] //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            + " ready=" + ready + " ms=" + ((System.nanoTime() - started) / 1_000_000L)); //$NON-NLS-1$ //$NON-NLS-2$
                    long checkedAt = System.nanoTime();
                    logAssistTiming(doc, "modelCheck", checkedAt, //$NON-NLS-1$
                        "end=" + end + " attempt=" + attempt + " state=" + state[0] + " ready=" + ready //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                            + " syncHoldNs=" + (peekStarted - attemptStarted) //$NON-NLS-1$
                            + " peekNs=" + (checkedAt - peekStarted)); //$NON-NLS-1$
                    if (!Boolean.TRUE.equals(ready))
                        return null;
                    // При разрешённых ссылках этот расчёт уже допущен по префиксу.
                    // Передаём ту же проверку в блокировщик EDT, чтобы он не ставил
                    // принудительную синхронизацию из-за отличий после точки зонда.
                    AssistSnapshot readSnapshot = snapshot != null && state[0] == 2 && batchLinked[0]
                        && end != Integer.MAX_VALUE
                        ? new AssistSnapshot(doc, end, abort, null, wordProbe, true) : snapshot;
                    return new MemberModelResult<>(computeOnAssistSnapshot(readSnapshot, body));
                });
                if (result != null)
                {
                    outcome = "ready"; //$NON-NLS-1$
                    return result.value();
                }
                if (abort != null && abort.getAsBoolean())
                    return null;
                if (job != null && job.getState() == org.eclipse.core.runtime.jobs.Job.NONE && state[0] == 0)
                    job.schedule();
                if (job != null && job.getState() != org.eclipse.core.runtime.jobs.Job.NONE)
                {
                    long joinStarted = System.nanoTime();
                    int jobState = job.getState();
                    boolean joined = joinStep(job, abort);
                    long joinFinished = System.nanoTime();
                    logAssistTiming(doc, "modelJoin", joinFinished, //$NON-NLS-1$
                        "end=" + end + " attempt=" + attempt + " syncJob=" + System.identityHashCode(job) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            + " jobStateBefore=" + jobState + " jobStateAfter=" + job.getState() //$NON-NLS-1$ //$NON-NLS-2$
                            + " elapsedNs=" + (joinFinished - joinStarted) + " proceed=" + joined); //$NON-NLS-1$ //$NON-NLS-2$
                    if (!joined)
                        return null;
                }
                else
                {
                    try
                    {
                        Thread.sleep(MODEL_SYNC_JOIN_STEP_MS);
                    }
                    catch (InterruptedException e)
                    {
                        Thread.currentThread().interrupt();
                        outcome = "interrupted"; //$NON-NLS-1$
                        return null;
                    }
                }
            }
            return null;
        }
        finally
        {
            long finished = System.nanoTime();
            logAssistTiming(doc, "modelDone", finished, //$NON-NLS-1$
                "end=" + end + " outcome=" + outcome + " attempts=" + attempts //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " elapsedNs=" + (finished - started)); //$NON-NLS-1$
            SmartContentAssistProcessor.uiBlockLog("modelReady.done", //$NON-NLS-1$
                "end=" + end + " outcome=" + outcome + " attempts=" + attempts //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " ms=" + ((System.nanoTime() - started) / 1_000_000L)); //$NON-NLS-1$
        }
    }

    private record MemberModelResult<T>(T value) {}

    /** Классы документов → есть ли {@code readOnlyDataModelWithoutSync} (только BSL). */
    private static final java.util.Map<Class<?>, Boolean> PEEK_READ_SUPPORT =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Умеет ли документ чтение для {@link #readOnlyPeekAst}. По методу, а не по типу
     * {@code BslXtextDocument}: ссылка на тип тянет в сборку его родителя из handly.
     */
    static boolean hasPeekRead(IDocument doc)
    {
        if (doc == null)
            return false;
        return PEEK_READ_SUPPORT.computeIfAbsent(doc.getClass(), type ->
        {
            for (Class<?> cls = type; cls != null; cls = cls.getSuperclass())
            {
                try
                {
                    cls.getDeclaredMethod("readOnlyDataModelWithoutSync", IUnitOfWork.class); //$NON-NLS-1$
                    return Boolean.TRUE;
                }
                catch (NoSuchMethodException ignored)
                {
                }
            }
            return Boolean.FALSE;
        }).booleanValue();
    }

    /** Текст модели до {@code end} совпадает с текстом документа. */
    private static boolean modelTextMatchesUpTo(IDocument doc, int end)
    {
        if (!(Global.getField(doc, "resource") instanceof XtextResource resource)) //$NON-NLS-1$
            return true;
        return modelTextMatchesUpTo(doc, resource, end);
    }

    /** Под защищённым чтением: модель уже соответствует набранному префиксу и локальные ссылки разрешены. */
    static boolean isAssistModelReadyUpTo(IDocument doc, XtextResource resource, int end)
    {
        return resource != null && modelTextMatchesUpTo(doc, resource, end)
            && !Boolean.FALSE.equals(Global.invoke(resource, "isLocalResolveCrossReference")); //$NON-NLS-1$
    }

    private static boolean modelTextMatchesUpTo(IDocument doc, XtextResource resource, int end)
    {
        org.eclipse.xtext.parser.IParseResult parse = resource.getParseResult();
        ICompositeNode root = parse != null ? parse.getRootNode() : null;
        if (root == null)
            return false;
        String model = root.getText();
        try
        {
            // Литералу нужен весь текущий разбор, включая удаление хвоста документа.
            if (end == Integer.MAX_VALUE)
                return model.equals(doc.get());
            int len = Math.min(end, doc.getLength());
            return model.length() >= len && model.regionMatches(0, doc.get(0, len), 0, len);
        }
        catch (org.eclipse.jface.text.BadLocationException | IndexOutOfBoundsException e)
        {
            // GapTextStore кидает IndexOutOfBoundsException, если длину и массив
            // прочитали в разные моменты правки. Это не совпадение текста.
            return false;
        }
    }

    /** Разбор EDT идёт или поставлен. */
    static boolean isModelSyncBusy(IDocument doc)
    {
        org.eclipse.core.runtime.jobs.Job job = assistSyncJob(doc);
        return job != null && job.getState() != org.eclipse.core.runtime.jobs.Job.NONE;
    }

    /**
     * Модель совпадает с текстом и разбор не стоит: чтение без синхронизации увидит то же,
     * что на экране, и ничего не запустит. Та же проверка текста, что в
     * {@code readOnlyForContentAssist}. Только для BSL-документа, иначе {@code false}.
     */
    static boolean isModelCurrent(IDocument doc)
    {
        return isModelCurrent(doc, false);
    }

    static boolean isModelCurrent(IDocument doc, boolean requireFullWordScope)
    {
        if (assistSyncJob(doc) == null || isModelSyncBusy(doc))
            return false;
        if (!(Global.getField(doc, "resource") instanceof XtextResource resource)) //$NON-NLS-1$
            return false;
        if (requireFullWordScope && resource instanceof BslResource bsl
            && (!bsl.isLinkedBatch() || !localNamesReady(resource)))
            return false;
        org.eclipse.xtext.parser.IParseResult parse = resource.getParseResult();
        ICompositeNode root = parse != null ? parse.getRootNode() : null;
        if (root == null)
            return false;
        try
        {
            return root.getText().equals(doc.get());
        }
        catch (IndexOutOfBoundsException e)
        {
            // См. modelTextMatchesUpTo: чтение документа попало на сдвиг разрыва.
            return false;
        }
    }

    /**
     * Мониторы второстепенных читателей модели (орфография, индекс конструкций), держащих удержание.
     * Расчёт подсказок, начиная своё удержание, отменяет их — они выходят на следующем шаге
     * и отпускают правило: второстепенная работа не задерживает подсказки.
     */
    private static final java.util.Set<org.eclipse.core.runtime.IProgressMonitor> LOW_PRIORITY_HOLDERS =
        java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Проверка уступает ещё ДО входа в монитор документа. Штатное чтение отменяет её
     * уже внутри монитора — слишком поздно, если проверка удерживает его сама.
     * Отмена кооперативная: BslValidationJob передаёт свой монитор в CancelIndicator.
     * Признак skip не меняем: им управляют EDT и ContentAssistResourceSync.
     */
    static Runnable deferCallersAndValidationForAssist(IXtextDocument document)
    {
        AssistPriority priority = AssistPriority.begin(document);
        Runnable finishCallers = BslStructureInsertCommentTypes.deferCallersForAssist(document);
        return () -> {
            try
            {
                finishCallers.run();
            }
            finally
            {
                if (priority != null)
                    priority.close();
            }
        };
    }

    private void closePopupValidationPriority()
    {
        AssistPriority priority = popupValidationPriority;
        popupValidationPriority = null;
        if (priority != null)
            priority.closeValidationHold();
    }

    /** Откладывает пересчёт вызывающих методов и проверки до конца запроса, включая повторы. */
    static void deferCallersAndValidationForAssistJob(IXtextDocument document, org.eclipse.core.runtime.jobs.Job job)
    {
        if (!supportsAssistSnapshot(document))
            return;
        AssistPriority priority = AssistPriority.beginValidationHold(document);
        Runnable finishCallers = BslStructureInsertCommentTypes.deferCallersForAssist(document);
        job.addJobChangeListener(new org.eclipse.core.runtime.jobs.JobChangeAdapter()
        {
            private final java.util.concurrent.atomic.AtomicBoolean released =
                new java.util.concurrent.atomic.AtomicBoolean();

            @Override
            public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
            {
                // Eclipse переводит повторно поставленное задание в WAITING/SLEEPING до уведомления done.
                if (job.getState() != org.eclipse.core.runtime.jobs.Job.NONE || !released.compareAndSet(false, true))
                    return;
                job.removeJobChangeListener(this);
                try
                {
                    finishCallers.run();
                }
                finally
                {
                    if (priority != null)
                        priority.closeValidationHold();
                }
            }
        });
    }

    static void deferredCallerTypesReady(IXtextDocument document)
    {
        AssistPriority state;
        synchronized (AssistPriority.STATES)
        {
            state = AssistPriority.STATES.get(document);
        }
        if (state != null)
        {
            state.resumeRequest.set(new AssistPriority.ResumeRequest(System.nanoTime(), true));
            state.resume.schedule(VALIDATION_GUARD_DELAY_MS);
        }
    }

    private static final class AssistPriority extends org.eclipse.core.runtime.jobs.JobChangeAdapter
        implements AutoCloseable
    {
        private static final Map<IDocument, AssistPriority> STATES = new java.util.WeakHashMap<>();
        private final java.lang.ref.WeakReference<IDocument> document;
        private final java.lang.ref.WeakReference<org.eclipse.core.runtime.jobs.Job> validation;
        private final AtomicInteger users = new AtomicInteger();
        private final AtomicInteger readers = new AtomicInteger();
        private final java.util.concurrent.atomic.AtomicLong validationHandoffUntil =
            new java.util.concurrent.atomic.AtomicLong(Long.MIN_VALUE);
        private final AtomicReference<ResumeRequest> resumeRequest = new AtomicReference<>();
        private final org.eclipse.core.runtime.jobs.Job resume;

        private record ResumeRequest(long requestedAt, boolean callerTypesChanged) {}

        private AssistPriority(IDocument doc, org.eclipse.core.runtime.jobs.Job job)
        {
            document = new java.lang.ref.WeakReference<>(doc);
            validation = new java.lang.ref.WeakReference<>(job);
            resume = org.eclipse.core.runtime.jobs.Job.create("Комфорт: возобновление проверки после подсказок", //$NON-NLS-1$
                (org.eclipse.core.runtime.ICoreRunnable)monitor -> resumeValidation());
            resume.setSystem(true);
            resume.setPriority(org.eclipse.core.runtime.jobs.Job.DECORATE);
            job.addJobChangeListener(this);
        }

        static AssistPriority begin(IDocument doc)
        {
            return begin(doc, true);
        }

        static AssistPriority beginValidationHold(IDocument doc)
        {
            AssistPriority priority = begin(doc, false);
            logAssistTiming(doc, "assistValidationHold", System.nanoTime(), "acquired=" + (priority != null)); //$NON-NLS-1$ //$NON-NLS-2$
            return priority;
        }

        private static AssistPriority begin(IDocument doc, boolean reader)
        {
            Object candidate = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
            if (!(candidate instanceof org.eclipse.core.runtime.jobs.Job job))
                return null;
            AssistPriority state;
            synchronized (STATES)
            {
                state = STATES.get(doc);
                if (state == null || state.validation.get() != job)
                {
                    state = new AssistPriority(doc, job);
                    STATES.put(doc, state);
                }
                state.users.incrementAndGet();
                if (reader)
                    state.readers.incrementAndGet();
            }
            state.deferValidation(job);
            if (reader)
                for (org.eclipse.core.runtime.IProgressMonitor holder : LOW_PRIORITY_HOLDERS)
                    holder.setCanceled(true);
            return state;
        }

        static boolean isPending(IDocument doc)
        {
            synchronized (STATES)
            {
                AssistPriority state = STATES.get(doc);
                return state != null && state.readers.get() > 0;
            }
        }

        private boolean blocksValidation()
        {
            return users.get() > 0 || System.nanoTime() < validationHandoffUntil.get();
        }

        static boolean hasPriorityOverOutline(IDocument doc)
        {
            synchronized (STATES)
            {
                AssistPriority state = STATES.get(doc);
                return state != null && state.blocksValidation();
            }
        }

        static boolean deferMissedValidation(IDocument doc, String source)
        {
            AssistPriority state;
            synchronized (STATES)
            {
                state = STATES.get(doc);
                if (state == null || !state.blocksValidation())
                    return false;
                state.requestInterruptedValidation();
            }
            // Последний читатель мог закрыться между проверкой users и записью запроса.
            if (state.users.get() == 0)
                state.resume.schedule(VALIDATION_GUARD_DELAY_MS);
            Global.tempLog("bsl-assist-validation-resume", "deferred source=" + source //$NON-NLS-1$ //$NON-NLS-2$
                + " module=" + (doc instanceof IXtextDocument xtext ? xtext.getResourceURI() : "-") //$NON-NLS-1$ //$NON-NLS-2$
                + " stamp=" + modificationStamp(doc)); //$NON-NLS-1$
            return true;
        }

        private void deferValidation(org.eclipse.core.runtime.jobs.Job job)
        {
            int state = job.getState();
            if (state == org.eclipse.core.runtime.jobs.Job.NONE)
                return;
            requestInterruptedValidation();
            job.cancel();
        }

        private void requestInterruptedValidation()
        {
            var request = new ResumeRequest(System.nanoTime(), false);
            resumeRequest.updateAndGet(current -> current != null && current.callerTypesChanged() ? current : request);
        }

        @Override
        public void scheduled(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
        {
            if (blocksValidation() || BslStructureInsertCommentTypes.hasDeferredCallerTypes(document.get()))
                deferValidation(event.getJob());
        }

        @Override
        public void aboutToRun(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
        {
            if (blocksValidation() || BslStructureInsertCommentTypes.hasDeferredCallerTypes(document.get()))
                deferValidation(event.getJob());
        }

        @Override
        public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
        {
            // Отмена может завершиться уже ПОСЛЕ close() и первого resumeValidation().
            // В этом случае ждём фактического выхода проверки и восстанавливаем её.
            if (users.get() == 0 && resumeRequest.get() != null)
            {
                resume.schedule(VALIDATION_GUARD_DELAY_MS);
            }
        }

        @Override
        public void close()
        {
            readers.decrementAndGet();
            releaseValidation();
        }

        void closeValidationHold()
        {
            long now = System.nanoTime();
            // JFace закрывает окно до proposal.apply(), а следующая точка приходит отдельным событием.
            validationHandoffUntil.accumulateAndGet(now + VALIDATION_GUARD_DELAY_MS * 1_000_000L, Math::max);
            logAssistTiming(document.get(), "assistValidationHold", now, "released=true"); //$NON-NLS-1$ //$NON-NLS-2$
            releaseValidation();
        }

        private void releaseValidation()
        {
            int remaining = users.decrementAndGet();
            if (remaining == 0 && resumeRequest.get() != null)
                resume.schedule(VALIDATION_GUARD_DELAY_MS);
        }

        private void resumeValidation()
        {
            ResumeRequest request = resumeRequest.get();
            if (request == null)
                return;
            IDocument doc = document.get();
            org.eclipse.core.runtime.jobs.Job job = validation.get();
            if (doc == null || job == null || Global.getField(doc, "resource") == null) //$NON-NLS-1$
            {
                return;
            }
            boolean pending = users.get() > 0;
            boolean skip = Boolean.TRUE.equals(Global.invoke(job, "isSkip")); //$NON-NLS-1$
            if (pending)
            {
                return; // последний close() снова запланирует возобновление
            }
            long handoff = validationHandoffUntil.get();
            long now = System.nanoTime();
            if (handoff > now)
            {
                resume.schedule((handoff - now + 999_999L) / 1_000_000L);
                return;
            }
            if (BslStructureInsertCommentTypes.hasDeferredCallerTypes(doc))
                return; // deferredCallerTypesReady возобновит проверку после расчёта.
            boolean busy = isModelSyncBusy(doc);
            if (skip || busy)
            {
                resume.schedule(VALIDATION_GUARD_DELAY_MS);
                return;
            }
            boolean alreadyValidated = !request.callerTypesChanged() && isValidatedAndIdle(doc, request.requestedAt());
            if (job.getState() == org.eclipse.core.runtime.jobs.Job.NONE && resumeRequest.compareAndSet(request, null))
            {
                Global.tempLog("bsl-assist-validation-resume", "module=" //$NON-NLS-1$ //$NON-NLS-2$
                    + (doc instanceof IXtextDocument xtext ? xtext.getResourceURI() : "-") //$NON-NLS-1$
                    + " stamp=" + modificationStamp(doc) + " callerTypesChanged=" + request.callerTypesChanged() //$NON-NLS-1$ //$NON-NLS-2$
                    + " alreadyValidated=" + alreadyValidated); //$NON-NLS-1$
                if (!alreadyValidated)
                    Global.invokeVoid(doc, "checkAndUpdateAnnotations"); //$NON-NLS-1$
            }
        }
    }

    /**
     * Удержание для второстепенного читателя: как {@link #beginModelSyncHold}, но его
     * отменяет любой расчёт подсказок ({@link #LOW_PRIORITY_HOLDERS}). Парный вызов —
     * {@link #endLowPriorityHold}, только если вернулось {@code TRUE}.
     */
    static Boolean beginLowPriorityHold(IDocument doc, org.eclipse.core.runtime.IProgressMonitor monitor,
                                        java.util.function.BooleanSupplier abort)
    {
        if (AssistPriority.isPending(doc))
        {
            monitor.setCanceled(true);
            return null;
        }
        Boolean held = beginModelSyncHoldInternal(assistSyncJob(doc), abort, false);
        if (Boolean.TRUE.equals(held))
        {
            LOW_PRIORITY_HOLDERS.add(monitor);
            // Подсказка могла прийти между первым isPending и регистрацией читателя.
            if (AssistPriority.isPending(doc))
                monitor.setCanceled(true);
        }
        return held;
    }

    static void endLowPriorityHold(org.eclipse.core.runtime.IProgressMonitor monitor)
    {
        LOW_PRIORITY_HOLDERS.remove(monitor);
        endModelSyncHold();
    }

    /**
     * Дать заданию разбора {@link #syncHoldRule}. {@code Job.setRule} допустим только
     * у незапланированного задания ({@code JobManager.setRule}: {@code state == NONE}),
     * поэтому при первом обращении ждём, пока оно освободится.
     */
    private static boolean attachHoldRule(org.eclipse.core.runtime.jobs.Job job,
                                          java.util.function.BooleanSupplier abort)
    {
        org.eclipse.core.runtime.jobs.ISchedulingRule rule = syncHoldRule(job);
        while (job.getRule() != rule)
        {
            synchronized (rule)
            {
                if (job.getRule() == rule)
                    return true;
                if (job.getState() == org.eclipse.core.runtime.jobs.Job.NONE)
                {
                    try
                    {
                        job.setRule(rule);
                        return true;
                    }
                    catch (RuntimeException e)
                    {
                        // Задание успели поставить между проверкой и setRule — ждём ещё.
                    }
                }
            }
            if (!joinStep(job, abort))
                return false;
        }
        return true;
    }

    /** Шаг ожидания задания. {@code false} — запрос устарел или поток прерван. */
    private static boolean joinStep(org.eclipse.core.runtime.jobs.Job job,
                                    java.util.function.BooleanSupplier abort)
    {
        if (abort != null && abort.getAsBoolean())
            return false;
        try
        {
            job.join(MODEL_SYNC_JOIN_STEP_MS, null);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return false;
        }
        catch (org.eclipse.core.runtime.OperationCanceledException e)
        {
            // join прерван — решит следующая проверка
        }
        return true;
    }

    /**
     * Выполнить штатный расчёт по текущей модели, удерживая догоняющий разбор EDT
     * ({@link #syncHoldRule}). Идущий разбор прервать нельзя — его ждём: шагами, пока
     * {@code abort} (может быть {@code null}) не скажет, что запрос устарел, иначе внутри
     * {@code beginRule}.
     *
     * @return результат {@code body} или {@code null}, если запрос устарел во время ожидания
     */
    static <T> T withModelSyncHeld(IDocument doc, java.util.function.BooleanSupplier abort,
                                   java.util.function.Supplier<T> body)
    {
        return withModelSyncHeld(doc, abort, false, body);
    }

    private static <T> T withModelSyncHeld(IDocument doc, java.util.function.BooleanSupplier abort,
        boolean queueDuringSync, java.util.function.Supplier<T> body)
    {
        AssistSnapshot snapshot = ASSIST_SNAPSHOT.get();
        if (snapshot != null && snapshot.document() == doc)
            return abort != null && abort.getAsBoolean() ? null : body.get();
        try (AssistPriority priority = AssistPriority.begin(doc))
        {
            Boolean held = beginModelSyncHoldInternal(assistSyncJob(doc), abort, true, queueDuringSync);
            if (held == null)
                return null;
            try
            {
                return body.get();
            }
            finally
            {
                if (held.booleanValue())
                    endModelSyncHold();
            }
        }
    }

    /**
     * Начать удержание разбора {@code job} ({@link #syncHoldRule}); парный вызов —
     * {@link #endModelSyncHold()}, только если вернулось {@code TRUE}. Зовётся и из
     * вплетённого в EDT {@code readOnlyForContentAssist} ({@code BslXtextDocumentHook}).
     *
     * @return {@code TRUE} — правило взято; {@code FALSE} — удерживать нечего или нельзя
     *     (считаем как раньше); {@code null} — запрос устарел во время ожидания
     */
    static Boolean beginModelSyncHold(org.eclipse.core.runtime.jobs.Job job,
                                      java.util.function.BooleanSupplier abort)
    {
        return beginModelSyncHoldInternal(job, abort, true);
    }

    private static Boolean beginModelSyncHoldInternal(org.eclipse.core.runtime.jobs.Job job,
                                                      java.util.function.BooleanSupplier abort,
                                                      boolean preemptLowPriority)
    {
        return beginModelSyncHoldInternal(job, abort, preemptLowPriority, false);
    }

    private static Boolean beginModelSyncHoldInternal(org.eclipse.core.runtime.jobs.Job job,
        java.util.function.BooleanSupplier abort, boolean preemptLowPriority, boolean queueDuringSync)
    {
        if (job == null)
            return Boolean.FALSE;
        if (preemptLowPriority)
            for (org.eclipse.core.runtime.IProgressMonitor holder : LOW_PRIORITY_HOLDERS)
                holder.setCanceled(true);
        long t0 = System.nanoTime();
        boolean ruleWasAttached = queueDuringSync && job.getRule() == syncHoldRule(job);
        boolean attached = attachHoldRule(job, abort);
        long attachedAt = System.nanoTime();
        if (queueDuringSync)
            Global.tempLog("assist-latency", "syncRuleAttach job=" + System.identityHashCode(job) //$NON-NLS-1$ //$NON-NLS-2$
                + " atNs=" + attachedAt + " thread=" + Thread.currentThread().getName() //$NON-NLS-1$ //$NON-NLS-2$
                + " alreadyAttached=" + ruleWasAttached + " attached=" + attached //$NON-NLS-1$ //$NON-NLS-2$
                + " elapsedNs=" + (attachedAt - t0)); //$NON-NLS-1$
        if (!attached)
            return abort != null ? null : Boolean.FALSE;
        if (abort != null && !queueDuringSync)
        {
            while (job.getState() == org.eclipse.core.runtime.jobs.Job.RUNNING)
            {
                if (!joinStep(job, abort))
                {
                    SmartContentAssistProcessor.uiBlockLog("modelSync.hold", //$NON-NLS-1$
                        "aborted=true waitMs=" + ((System.nanoTime() - t0) / 1_000_000L)); //$NON-NLS-1$
                    return null;
                }
            }
        }
        boolean held = false;
        long acquireStarted = attachedAt;
        long acquireFinished = 0L;
        try
        {
            // Встать в очередь на ближайшее освобождение правила, не ждать всей цепочки
            // перепарсингов фильтра. Отмена запроса по-прежнему прерывает ожидание.
            org.eclipse.core.runtime.IProgressMonitor waitMonitor = queueDuringSync && abort != null
                ? new org.eclipse.core.runtime.NullProgressMonitor()
                {
                    @Override public boolean isCanceled() { return abort.getAsBoolean(); }
                } : null;
            org.eclipse.core.runtime.jobs.ISchedulingRule rule = syncHoldRule(job);
            acquireStarted = System.nanoTime();
            org.eclipse.core.runtime.jobs.Job.getJobManager().beginRule(rule, waitMonitor);
            acquireFinished = System.nanoTime();
            held = true;
            if (queueDuringSync)
            {
                Global.tempLog("assist-latency", "syncRuleAcquire job=" + System.identityHashCode(job) //$NON-NLS-1$ //$NON-NLS-2$
                    + " atNs=" + acquireFinished + " thread=" + Thread.currentThread().getName() //$NON-NLS-1$ //$NON-NLS-2$
                    + " elapsedNs=" + (acquireFinished - attachedAt)); //$NON-NLS-1$
            }
            traceHoldAcquired(acquireFinished, preemptLowPriority ? "assist" : "low", job); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (org.eclipse.core.runtime.OperationCanceledException e)
        {
            acquireFinished = System.nanoTime();
            releaseCanceledHold(preemptLowPriority ? "assist" : "low", job); //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        }
        catch (RuntimeException e)
        {
            acquireFinished = System.nanoTime();
            // Поток уже держит чужое правило (beginRule не вкладывается в несовместимое).
            SmartContentAssistProcessor.uiBlockLogThrowable("modelSync.hold.err", e); //$NON-NLS-1$
        }
        finally
        {
            logSyncRuleTiming("acquire", System.identityHashCode(job), acquireFinished, //$NON-NLS-1$
                "startNs=" + acquireStarted + " elapsedNs=" + (acquireFinished - acquireStarted) //$NON-NLS-1$ //$NON-NLS-2$
                + " held=" + held + " queuedAssist=" + queueDuringSync); //$NON-NLS-1$ //$NON-NLS-2$
        }
        return Boolean.valueOf(held);
    }

    /** Конец удержания, начатого {@link #beginModelSyncHold} с результатом {@code TRUE}. */
    static void endModelSyncHold()
    {
        java.util.ArrayDeque<ModelHold> traces = HOLD_TRACES.get();
        ModelHold trace = traces.getLast();
        long releaseStarted = System.nanoTime();
        org.eclipse.core.runtime.jobs.Job.getJobManager().endRule(trace.rule());
        long releasedAt = System.nanoTime();
        traces.removeLast();
        if (traces.isEmpty())
            HOLD_TRACES.remove();
        logSyncRuleTiming("hold", trace.jobId(), releasedAt, //$NON-NLS-1$
            "kind=" + trace.kind() + " startNs=" + trace.started() //$NON-NLS-1$ //$NON-NLS-2$
            + " releaseStartNs=" + releaseStarted + " elapsedNs=" + (releaseStarted - trace.started())); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Снять правило после отменённого {@code beginRule}.
     *
     * <p>{@code ImplicitJobs.begin} кладёт правило в стек ThreadJob ещё до проверки
     * отмены и регистрирует задание за потоком в {@code finally}
     * ({@code ThreadJob.joinRun} бросает {@code OperationCanceledException} уже после
     * {@code push}). Поэтому «правило не взято» не значит «ничего не удерживается»:
     * без парного {@code endRule} правило остаётся за потоком до конца реального
     * задания, и оно заканчивается ошибкой
     * «Worker thread ended job: …, but still holds rule». Пока остаток висит,
     * любой следующий {@code beginRule} на этом потоке идёт вложенной веткой
     * и замок не берёт — удержание разбора молча перестаёт работать.
     */
    private static void releaseCanceledHold(String kind, org.eclipse.core.runtime.jobs.Job job)
    {
        org.eclipse.core.runtime.jobs.ISchedulingRule rule = syncHoldRule(job);
        try
        {
            org.eclipse.core.runtime.jobs.Job.getJobManager().endRule(rule);
        }
        catch (RuntimeException e)
        {
            // Незавершённого правила не было (отмена до push) — снимать нечего.
            SmartContentAssistProcessor.uiBlockLogThrowable("modelSync.hold.release.err", e); //$NON-NLS-1$
        }
        Global.tempLog("assist-sync-hold", "canceled kind=" + kind //$NON-NLS-1$ //$NON-NLS-2$
            + " rule=" + rule + " thread=" + Thread.currentThread().getName()); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private record ModelHold(int jobId, long started, org.eclipse.core.runtime.jobs.ISchedulingRule rule,
        String kind) {}

    private static final ThreadLocal<java.util.ArrayDeque<ModelHold>> HOLD_TRACES =
        ThreadLocal.withInitial(java.util.ArrayDeque::new);

    private static void traceHoldAcquired(long started, String kind, org.eclipse.core.runtime.jobs.Job job)
    {
        HOLD_TRACES.get().addLast(new ModelHold(System.identityHashCode(job), started, syncHoldRule(job), kind));
    }

    private static void logSyncRuleTiming(String phase, int jobId, long atNs, String detail)
    {
        Global.tempLog("assist-sync-rule-timing", phase + " job=" + jobId //$NON-NLS-1$ //$NON-NLS-2$
            + " atNs=" + atNs + " thread=" + Thread.currentThread().getName() + " " + detail); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static final java.util.Map<IDocument, ValidationWatch> VALIDATION_WATCHES =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static boolean assistSyncValidationRestartInstalled;

    private static final java.util.Map<IDocument, Boolean> CLOSED_EDITOR_DOCUMENTS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<org.eclipse.core.runtime.jobs.Job, Boolean> CLOSED_EDITOR_VALIDATIONS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static void editorValidationOpened(IDocument doc)
    {
        installAssistSyncValidationRestart();
        CLOSED_EDITOR_DOCUMENTS.remove(doc);
        Object job = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
        CLOSED_EDITOR_VALIDATIONS.remove(job);
    }

    /** Отмена только задания редактора; проектные проверки производных данных сюда не входят. */
    static void editorValidationClosed(IDocument doc)
    {
        CLOSED_EDITOR_DOCUMENTS.put(doc, Boolean.TRUE);
        VALIDATION_WATCHES.remove(doc);
        Object candidate = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
        if (candidate instanceof org.eclipse.core.runtime.jobs.Job job)
        {
            if (BslXtextDocumentHook.continueSavedValidationAfterClose(doc, job))
                return;
            CLOSED_EDITOR_VALIDATIONS.put(job, Boolean.TRUE);
            BackgroundJobsStatusLineHook.editorValidationClosed(job);
            job.cancel();
        }
    }

    private static boolean isEditorValidationClosed(IDocument doc)
    {
        return CLOSED_EDITOR_DOCUMENTS.containsKey(doc);
    }

    static void restartEditorValidation(IDocument doc)
    {
        if (isEditorValidationClosed(doc))
        {
            return;
        }
        Global.invokeVoid(doc, "checkAndUpdateAnnotations"); //$NON-NLS-1$
    }

    /** Когда документ последний раз правили и когда его проверка последний раз отработала. */
    private static final class ValidationWatch
    {
        volatile long changedAt;
        volatile long validatedAt;
        /** Версия текста и признак пропуска в начале текущего прогона проверки. */
        volatile long runStamp = -1;
        volatile boolean runSkip;
        org.eclipse.core.runtime.jobs.Job job;
        /** Слабая ссылка: сам объект — значение слабой карты с этим документом в ключе. */
        java.lang.ref.WeakReference<IDocument> document;
        /** Отложенная проверка сторожа уже запланирована — вторую не ставим. */
        final java.util.concurrent.atomic.AtomicBoolean guardPending =
            new java.util.concurrent.atomic.AtomicBoolean();
        /** Сколько раз сторож откладывал решение и сколько раз перезапускал после правки. */
        final java.util.concurrent.atomic.AtomicInteger guardChecks =
            new java.util.concurrent.atomic.AtomicInteger();
        final java.util.concurrent.atomic.AtomicInteger guardRestarts =
            new java.util.concurrent.atomic.AtomicInteger();
    }

    /**
     * Обход дефекта EDT: подчёркивание снятой ошибки остаётся в тексте.
     *
     * <p>Ошибки проверки рисуются стилем текста. Когда ошибку снимают, отрисовщик
     * аннотаций шлёт запрос на переоформление участка, но штатный расчёт участка молча
     * ничего не делает, если запрошенный участок упирается в конец видимого текста — так
     * бывает, когда ниже есть свёрнутый метод (минимальный тест и лог 12.10.2026;
     * воспроизводится без плагина). Стиль подчёркивания остаётся в тексте без аннотации,
     * пока участок не переоформят по другому поводу.
     *
     * <p>Переоформляем только при установленном остатке: после снятия маркера проверки
     * смотрим реальный стиль текста на его месте, и если там подчёркивание, которого нет
     * у отрисовщика, строим оформление этих строк заново. Повторный запрос слать
     * бессмысленно — он теряется там же.
     */
    private static final class OrphanUnderlineRepair
        implements org.eclipse.jface.text.source.IAnnotationModelListener,
        org.eclipse.jface.text.source.IAnnotationModelListenerExtension
    {
        /** Позиции снятых маркеров живут в документе под этой категорией и едут с правками. */
        private static final String CATEGORY = "tormozit.orphanUnderline"; //$NON-NLS-1$
        /** Пауза, чтобы отрисовщик успел снять маркер у себя и отправить свой запрос. */
        private static final int DELAY_MS = 150;

        private static final java.util.Set<Object> WATCHED_MODELS =
            java.util.Collections.synchronizedSet(
                java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

        private final java.lang.ref.WeakReference<org.eclipse.jface.text.ITextViewer> viewer;
        private final java.util.List<org.eclipse.jface.text.Position> removed = new java.util.ArrayList<>();
        private boolean scheduled;

        private OrphanUnderlineRepair(org.eclipse.jface.text.ITextViewer viewer)
        {
            this.viewer = new java.lang.ref.WeakReference<>(viewer);
        }

        static void install(org.eclipse.jface.text.ITextViewer viewer)
        {
            org.eclipse.jface.text.source.IAnnotationModel model =
                viewer instanceof org.eclipse.jface.text.source.ISourceViewer source
                    ? source.getAnnotationModel() : null;
            IDocument doc = viewer == null ? null : viewer.getDocument();
            if (model == null || doc == null || !WATCHED_MODELS.add(model))
                return;
            // Категорию заводим здесь, в UI-потоке: события модели приходят из фоновых
            if (!doc.containsPositionCategory(CATEGORY))
            {
                doc.addPositionCategory(CATEGORY);
                doc.addPositionUpdater(new org.eclipse.jface.text.DefaultPositionUpdater(CATEGORY));
            }
            model.addAnnotationModelListener(new OrphanUnderlineRepair(viewer));
        }

        private static boolean isValidationMarker(org.eclipse.jface.text.source.Annotation annotation)
        {
            String kind = annotation.getClass().getSimpleName();
            return kind.equals("XtextAnnotation") || kind.endsWith("MarkerAnnotation"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        @Override
        public void modelChanged(org.eclipse.jface.text.source.AnnotationModelEvent event)
        {
            org.eclipse.jface.text.source.Annotation[] gone = event.getRemovedAnnotations();
            if (gone.length == 0)
                return;
            org.eclipse.jface.text.ITextViewer target = viewer.get();
            IDocument doc = target == null ? null : target.getDocument();
            if (doc == null)
                return;
            // Проверка заменяет все свои маркеры разом; маркер, поставленный заново на то же
            // место, снятым не считаем
            java.util.Set<Long> kept = new java.util.HashSet<>();
            for (org.eclipse.jface.text.source.Annotation annotation : event.getAddedAnnotations())
            {
                org.eclipse.jface.text.Position position = isValidationMarker(annotation)
                    ? event.getAnnotationModel().getPosition(annotation) : null;
                if (position != null)
                    kept.add(Long.valueOf(((long)position.getOffset() << 32) | position.getLength()));
            }
            boolean arm = false;
            synchronized (removed)
            {
                for (org.eclipse.jface.text.source.Annotation annotation : gone)
                {
                    org.eclipse.jface.text.Position position = isValidationMarker(annotation)
                        ? event.getPositionOfRemovedAnnotation(annotation) : null;
                    if (position == null || position.getLength() <= 0
                        || kept.contains(Long.valueOf(((long)position.getOffset() << 32) | position.getLength())))
                        continue;
                    org.eclipse.jface.text.Position tracked =
                        new org.eclipse.jface.text.Position(position.getOffset(), position.getLength());
                    try
                    {
                        doc.addPosition(CATEGORY, tracked);
                        removed.add(tracked);
                    }
                    catch (org.eclipse.jface.text.BadLocationException
                        | org.eclipse.jface.text.BadPositionCategoryException ignored)
                    {
                        // Текст успели изменить или документ сменили — место уже не то,
                        // проверять нечего
                    }
                }
                if (!removed.isEmpty() && !scheduled)
                {
                    scheduled = true;
                    arm = true;
                }
            }
            if (!arm)
                return;
            Display display = Display.getDefault();
            display.asyncExec(() -> display.timerExec(DELAY_MS, this::repair));
        }

        @Override
        public void modelChanged(org.eclipse.jface.text.source.IAnnotationModel model)
        {
            // Событие без состава приходит парой с развёрнутым
        }

        /** UI-поток: проверить места снятых маркеров и переоформить строки с остатком. */
        private void repair()
        {
            java.util.List<org.eclipse.jface.text.Position> check;
            synchronized (removed)
            {
                check = new java.util.ArrayList<>(removed);
                removed.clear();
                scheduled = false;
            }
            org.eclipse.jface.text.ITextViewer target = viewer.get();
            StyledText widget = target == null ? null : target.getTextWidget();
            IDocument doc = target == null ? null : target.getDocument();
            try
            {
                if (widget == null || widget.isDisposed() || doc == null)
                    return;
                int from = Integer.MAX_VALUE;
                int to = -1;
                for (org.eclipse.jface.text.Position position : check)
                {
                    if (position.isDeleted() || position.getLength() <= 0
                        || !hasOrphanUnderline(target, widget, position))
                        continue;
                    from = Math.min(from, position.getOffset());
                    to = Math.max(to, position.getOffset() + position.getLength());
                }
                if (to < 0)
                    return;
                // Целыми строками: оформление строится по лексемам
                int start = doc.getLineInformationOfOffset(from).getOffset();
                org.eclipse.jface.text.IRegion lastLine = doc.getLineInformationOfOffset(Math.min(to, doc.getLength()));
                int end = lastLine.getOffset() + lastLine.getLength();
                if (!(Global.getField(target, "fPresentationReconciler") //$NON-NLS-1$
                    instanceof org.eclipse.xtext.ui.editor.XtextPresentationReconciler reconciler))
                    return;
                // createRepairDescription игнорирует переданный участок и строит оформление
                // всего документа — так же, как сама подсветка Xtext после каждой правки.
                // Строить только участок (PresentationReconciler.createPresentation) пробовали
                // 12.10.2026: оформление «охват 127+39» применялось, а остаток не убирался.
                // Не менять на частичное без прогона минимального теста.
                org.eclipse.jface.text.TextPresentation presentation =
                    reconciler.createRepairDescription(new org.eclipse.jface.text.Region(start, end - start), doc);
                if (presentation != null)
                    target.changeTextPresentation(presentation, false);
            }
            catch (org.eclipse.jface.text.BadLocationException | RuntimeException ignored)
            {
                // Редактор закрыли или текст изменили во время проверки — остаток,
                // если он есть, снимет следующее срабатывание
            }
            finally
            {
                if (doc != null)
                    for (org.eclipse.jface.text.Position position : check)
                        try
                        {
                            doc.removePosition(CATEGORY, position);
                        }
                        catch (org.eclipse.jface.text.BadPositionCategoryException ignored)
                        {
                            // Категорию убрали вместе с документом
                        }
            }
        }

        /**
         * Есть ли на месте снятого маркера подчёркивание, которого отрисовщик не знает.
         * Свои подчёркивания (стиль текста) он держит в {@code fHighlightedDecorationsMap}.
         */
        private static boolean hasOrphanUnderline(org.eclipse.jface.text.ITextViewer target,
            StyledText widget, org.eclipse.jface.text.Position position)
        {
            int widgetStart = position.getOffset();
            int widgetEnd = position.getOffset() + position.getLength();
            if (target instanceof org.eclipse.jface.text.ITextViewerExtension5 mapping)
            {
                widgetStart = mapping.modelOffset2WidgetOffset(position.getOffset());
                widgetEnd = mapping.modelOffset2WidgetOffset(position.getOffset() + position.getLength());
            }
            // Место свёрнуто — остатка не видно, трогать нечего
            if (widgetStart < 0 || widgetEnd <= widgetStart || widgetEnd > widget.getCharCount())
                return false;
            boolean underlined = false;
            for (org.eclipse.swt.custom.StyleRange style : widget.getStyleRanges(widgetStart, widgetEnd - widgetStart))
                underlined |= style.underline;
            if (!underlined)
                return false;
            Object painter = null;
            Object painters = Global.getField(Global.getField(target, "fPaintManager"), "fPainters"); //$NON-NLS-1$ //$NON-NLS-2$
            if (painters instanceof java.util.Collection<?> list)
                for (Object candidate : new java.util.ArrayList<>(list))
                    if (candidate instanceof org.eclipse.jface.text.source.AnnotationPainter)
                        painter = candidate;
            Object lock = Global.getField(painter, "fHighlightedDecorationsMapLock"); //$NON-NLS-1$
            // Не знаем, что рисует отрисовщик, — остаток не установлен, не трогаем
            if (!(Global.getField(painter, "fHighlightedDecorationsMap") //$NON-NLS-1$
                instanceof java.util.Map<?, ?> styled) || lock == null)
                return false;
            synchronized (lock)
            {
                for (Object decoration : styled.values())
                    if (Global.getField(decoration, "fPosition") //$NON-NLS-1$
                        instanceof org.eclipse.jface.text.Position drawn
                        && !drawn.isDeleted()
                        && drawn.getOffset() < position.getOffset() + position.getLength()
                        && drawn.getOffset() + drawn.getLength() > position.getOffset())
                        return false;
            }
            return true;
        }
    }

    /** Через сколько после отмены проверки сторож смотрит, чем кончилось. */
    private static final int VALIDATION_GUARD_DELAY_MS = 500;
    /** Предел перезапусков и предел отложенных проверок сторожа на одну правку текста. */
    private static final int VALIDATION_GUARD_MAX_RESTARTS = 3;
    private static final int VALIDATION_GUARD_MAX_CHECKS = 8;

    /**
     * Сторож проверки модуля. Проверка может завершиться отменой, после которой её никто
     * не перепланирует (лог 09.10.2026: 1432 пары «запланировано — отменено» подряд, последней
     * оказалась отмена) — маркер уже исправленной ошибки остаётся до следующей правки.
     *
     * <p>Экономно: слушатель отмены лишь взводит один отложенный вызов на документ, сколько бы
     * отмен ни пришло. Через {@link #VALIDATION_GUARD_DELAY_MS} сторож перезапускает проверку
     * штатным {@code checkAndUpdateAnnotations}, только если после последней правки успешной
     * проверки не было, задание простаивает, признак пропуска снят и модель догнала текст.
     * Запланированное или идущее задание не трогаем: его завершение само придёт сюда.
     */
    private static void armValidationGuard(ValidationWatch watch)
    {
        if (isEditorValidationClosed(watch.document == null ? null : watch.document.get())
            || watch.validatedAt >= watch.changedAt
            || watch.guardChecks.get() >= VALIDATION_GUARD_MAX_CHECKS
            || !watch.guardPending.compareAndSet(false, true))
            return;
        org.eclipse.core.runtime.jobs.Job guard = org.eclipse.core.runtime.jobs.Job.create(
            "Комфорт: сторож проверки модуля", //$NON-NLS-1$
            (org.eclipse.core.runtime.ICoreRunnable)monitor -> runValidationGuard(watch));
        guard.setSystem(true);
        guard.schedule(VALIDATION_GUARD_DELAY_MS);
    }

    private static void runValidationGuard(ValidationWatch watch)
    {
        watch.guardPending.set(false);
        IDocument doc = watch.document == null ? null : watch.document.get();
        if (doc == null || isEditorValidationClosed(doc) || watch.validatedAt >= watch.changedAt
            || BslStructureInsertCommentTypes.hasDeferredCallerTypes(doc))
            return;
        Object jobObject = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
        if (!(jobObject instanceof org.eclipse.core.runtime.jobs.Job job)
            || job.getState() != org.eclipse.core.runtime.jobs.Job.NONE)
            return;
        if (AssistPriority.deferMissedValidation(doc, "guard")) //$NON-NLS-1$
            return;
        watch.guardChecks.incrementAndGet();
        boolean skip = Boolean.TRUE.equals(Global.invoke(job, "isSkip")); //$NON-NLS-1$
        Object indicator = Global.invoke(doc, "getCancelIndicator"); //$NON-NLS-1$
        boolean outdated = isModelSyncBusy(doc)
            || indicator instanceof org.eclipse.xtext.util.CancelIndicator cancel && cancel.isCanceled();
        boolean restart = !skip && !outdated
            && watch.guardRestarts.get() < VALIDATION_GUARD_MAX_RESTARTS;
        if (restart)
        {
            watch.guardRestarts.incrementAndGet();
            Global.invokeVoid(doc, "checkAndUpdateAnnotations"); //$NON-NLS-1$
        }
        else if (skip || outdated)
        {
            // Чтение автодополнения ещё идёт или модель не догнала текст: EDT сейчас
            // проверку не запланирует, а события об окончании этого состояния нет.
            armValidationGuard(watch);
        }
    }

    /**
     * Обход ошибки EDT: маркер ошибки остаётся после правки, которая ошибку устранила.
     *
     * <p>Проверку модуля планирует только {@code checkAndUpdateAnnotations}, а в
     * {@code BslXtextDocument} он выходит без планирования, пока у задания проверки взведён
     * признак пропуска. {@code readOnlyForContentAssist} взводит признак, отменяет
     * {@code XtextReconciler} и, если модель отстала от текста, запускает
     * {@code ContentAssistResourceSync}. То согласует модель и зовёт
     * {@code checkAndUpdateAnnotations} при ещё взведённом признаке, а снимает его только
     * потом. Проверку после этого не запускает никто — до следующей правки текста.
     * Поэтому по завершении {@code ContentAssistResourceSync} запускаем её сами.
     */
    private static boolean skipReconcileForOutline(Object document, Object monitor)
    {
        var job = org.eclipse.core.runtime.jobs.Job.getJobManager().currentJob();
        if (job == null || !job.belongsTo(OUTLINE_LINK_JOB) || !(document instanceof IXtextDocument doc)
            || !supportsAssistSnapshot(doc))
            return false;
        if (monitor instanceof org.eclipse.core.runtime.IProgressMonitor progress && progress.isCanceled())
            throw new org.eclipse.core.runtime.OperationCanceledException();
        Object needsReconcile = Global.invoke(doc, "needsReconciling"); //$NON-NLS-1$
        if (!(needsReconcile instanceof Boolean dirty))
            return false;
        boolean assistPending = AssistPriority.hasPriorityOverOutline(doc);
        logAssistTiming(doc, "outlineReconcile", System.nanoTime(), "dirty=" + dirty //$NON-NLS-1$ //$NON-NLS-2$
            + " assistPending=" + assistPending); //$NON-NLS-1$
        if (dirty || assistPending)
        {
            // Сохраняем последнее выделение в том же задании Handly. Модель обновляет reconciler редактора.
            job.schedule(VALIDATION_GUARD_DELAY_MS);
            throw new org.eclipse.core.runtime.OperationCanceledException();
        }
        // Для уже согласованной модели ensureReconciled не должен брать монитор документа.
        return true;
    }

    private static synchronized void installAssistSyncValidationRestart()
    {
        if (assistSyncValidationRestartInstalled)
            return;
        assistSyncValidationRestartInstalled = true;
        System.getProperties().put(ASSIST_READ_SNAPSHOT,
            (java.util.function.Predicate<Object>) ContentAssistSessionReloader::canReadAssistSnapshot);
        System.getProperties().put(ASSIST_MODEL_BUSY,
            (java.util.function.Consumer<Object>) ContentAssistSessionReloader::retryBusyAssistSnapshot);
        System.getProperties().put(ASSIST_LOCAL_NAMES,
            (java.util.function.Consumer<Object[]>) ContentAssistSessionReloader::completePreviousLocalNames);
        System.getProperties().put("tormozit.outline.skipReconcile", //$NON-NLS-1$
            (java.util.function.BiPredicate<Object, Object>) ContentAssistSessionReloader::skipReconcileForOutline);
        System.getProperties().put(ASSIST_MEMBER_CONTEXT,
            (java.util.function.UnaryOperator<Object[]>) ContentAssistSessionReloader::assistMemberContext);
        org.eclipse.core.runtime.jobs.Job.getJobManager().addJobChangeListener(
            new org.eclipse.core.runtime.jobs.JobChangeAdapter()
            {
                @Override
                public void scheduled(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    if (event.getJob().belongsTo(ASSIST_SYNC_JOB_FAMILY))
                        logSyncRuleTiming("syncScheduled", System.identityHashCode(event.getJob()), System.nanoTime(), ""); //$NON-NLS-1$ //$NON-NLS-2$
                    cancelClosedValidation(event.getJob());
                }

                @Override
                public void aboutToRun(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    cancelClosedValidation(event.getJob());
                }

                @Override
                public void running(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    if (event.getJob().belongsTo(ASSIST_SYNC_JOB_FAMILY))
                        logSyncRuleTiming("syncRunning", System.identityHashCode(event.getJob()), System.nanoTime(), ""); //$NON-NLS-1$ //$NON-NLS-2$
                }

                @Override
                public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    if (event.getJob().belongsTo(ASSIST_SYNC_JOB_FAMILY))
                    {
                        logSyncRuleTiming("syncDone", System.identityHashCode(event.getJob()), System.nanoTime(), //$NON-NLS-1$
                            "severity=" + (event.getResult() == null ? "-" : event.getResult().getSeverity())); //$NON-NLS-1$ //$NON-NLS-2$
                        restartMissedValidations();
                    }
                }
            });
    }

    private static void cancelClosedValidation(org.eclipse.core.runtime.jobs.Job job)
    {
        if (CLOSED_EDITOR_VALIDATIONS.containsKey(job))
            job.cancel();
    }

    private static void noteDocumentChangedForValidation(DocumentEvent event)
    {
        IDocument doc = event == null ? null : event.getDocument();
        if (!(doc instanceof IXtextDocument) || isEditorValidationClosed(doc))
            return;
        ValidationWatch watch = VALIDATION_WATCHES.computeIfAbsent(doc, key -> new ValidationWatch());
        watch.changedAt = System.nanoTime();
        // Новая правка — новый запас сторожа
        watch.guardChecks.set(0);
        watch.guardRestarts.set(0);
        Object jobObject = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
        if (!(jobObject instanceof org.eclipse.core.runtime.jobs.Job job))
            return;
        synchronized (watch)
        {
            if (watch.job == job)
                return;
            watch.job = job;
            watch.document = new java.lang.ref.WeakReference<>(doc);
        }
        job.addJobChangeListener(new org.eclipse.core.runtime.jobs.JobChangeAdapter()
        {
            @Override
            public void running(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
            {
                IDocument watched = watch.document == null ? null : watch.document.get();
                watch.runStamp = watched == null ? -1 : modificationStamp(watched);
                watch.runSkip = Boolean.TRUE.equals(Global.invoke(event.getJob(), "isSkip")); //$NON-NLS-1$
            }

            @Override
            public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent done)
            {
                // Прогон с признаком пропуска не проверяет, а возвращает старые аннотации
                // (BslValidationJob.createIssues смотрит признак в начале). Прогон, за время
                // которого текст правили, проверил прошлую версию. Ни тот, ни другой
                // проверкой текущего текста не считаем.
                IDocument watched = watch.document == null ? null : watch.document.get();
                long stampNow = watched == null ? -1 : modificationStamp(watched);
                boolean ok = done.getResult() != null && done.getResult().isOK();
                boolean skipNow = Boolean.TRUE.equals(Global.invoke(done.getJob(), "isSkip")); //$NON-NLS-1$
                boolean sameText = watch.runStamp != -1 && watch.runStamp == stampNow;
                boolean counted = ok && !watch.runSkip && !skipNow && sameText;
                if (counted)
                    watch.validatedAt = System.nanoTime();
                else
                    armValidationGuard(watch);
            }
        });
    }

    private static void restartMissedValidations()
    {
        java.util.List<java.util.Map.Entry<IDocument, ValidationWatch>> watches;
        synchronized (VALIDATION_WATCHES)
        {
            watches = new java.util.ArrayList<>(VALIDATION_WATCHES.entrySet());
        }
        for (java.util.Map.Entry<IDocument, ValidationWatch> entry : watches)
        {
            IDocument doc = entry.getKey();
            ValidationWatch watch = entry.getValue();
            if (doc == null || watch.validatedAt >= watch.changedAt
                || BslStructureInsertCommentTypes.hasDeferredCallerTypes(doc))
                continue;
            Object jobObject = Global.invoke(doc, "getValidationJob"); //$NON-NLS-1$
            if (!(jobObject instanceof org.eclipse.core.runtime.jobs.Job job))
                continue;
            boolean idle = job.getState() == org.eclipse.core.runtime.jobs.Job.NONE;
            boolean skip = Boolean.TRUE.equals(Global.invoke(job, "isSkip")); //$NON-NLS-1$
            // Задание уже запланировано или идёт — оно отработает само
            if (idle && !skip && !AssistPriority.deferMissedValidation(doc, "sync")) //$NON-NLS-1$
                Global.invokeVoid(doc, "checkAndUpdateAnnotations"); //$NON-NLS-1$
        }
    }


    /**
     * Только заглянуть в модель: без notify и без отмены {@code XtextReconciler}.
     * {@code readOnlyForContentAssist} отменяет reconciler — после этого штатный
     * hover не находит FeatureEntry и молча не открывается. При отсутствии безопасного
     * API возвращает {@code null}, но не откатывается к отменяющему проверку чтению.
     */
    static <T> T readOnlyPeekAst(IXtextDocument doc, IUnitOfWork<T, XtextResource> work)
    {
        Object result = invokeBslRead(doc, "readOnlyDataModelWithoutSync", withQueryCalculationScope(work)); //$NON-NLS-1$
        if (result != BSL_READ_MISSING)
        {
            @SuppressWarnings("unchecked")
            T typed = (T) result;
            return typed;
        }
        return null;
    }

    private static final Object BSL_READ_MISSING = new Object();

    private static Object invokeBslRead(IXtextDocument doc, String methodName,
        IUnitOfWork<?, XtextResource> work)
    {
        if (doc == null || work == null || methodName == null)
            return BSL_READ_MISSING;
        try
        {
            java.lang.reflect.Method method = null;
            for (Class<?> cls = doc.getClass(); cls != null && method == null; cls = cls.getSuperclass())
            {
                try
                {
                    method = cls.getDeclaredMethod(methodName, IUnitOfWork.class);
                }
                catch (NoSuchMethodException ignored)
                {
                }
            }
            if (method == null)
                return BSL_READ_MISSING;
            method.setAccessible(true);
            return method.invoke(doc, work);
        }
        catch (java.lang.reflect.InvocationTargetException ex)
        {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtime)
                throw runtime;
            if (cause instanceof Error error)
                throw error;
            return BSL_READ_MISSING;
        }
        catch (Exception ignored)
        {
            return BSL_READ_MISSING;
        }
    }

    /** No-op: раньше temp-log {@code assist-ui}. */
    static void logAssistOpen(String location, String json)
    {
    }

    private static final String BSL_DOCUMENT_LISTENER_SIMPLE =
        "BslProposalProvider$BslDocumentListener"; //$NON-NLS-1$

    private static final class DataEventDiag
    {
        final boolean hasKey;
        final int mapSize;
        final int posStart;
        final int length;
        final int allInfoSize;
        final int objectsSize;

        DataEventDiag(boolean hasKey, int mapSize, int posStart, int length,
            int allInfoSize, int objectsSize)
        {
            this.hasKey = hasKey;
            this.mapSize = mapSize;
            this.posStart = posStart;
            this.length = length;
            this.allInfoSize = allInfoSize;
            this.objectsSize = objectsSize;
        }

        static DataEventDiag missing()
        {
            return new DataEventDiag(false, -1, -1, -1, -1, -1);
        }

        @Override
        public String toString()
        {
            return "[key=" + hasKey + " size=" + mapSize + " start=" + posStart + " length=" + length //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                + " positions=" + allInfoSize + " objects=" + objectsSize + ']'; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static DataEventDiag readDataEventDiag(IDocumentListener bslListener,
        String replacementText)
    {
        if (bslListener == null)
            return DataEventDiag.missing();
        try
        {
            Field mapField = bslListener.getClass().getDeclaredField("map"); //$NON-NLS-1$
            mapField.setAccessible(true);
            Object mapObj = mapField.get(bslListener);
            if (!(mapObj instanceof Map<?, ?> map))
                return DataEventDiag.missing();
            int mapSize = map.size();
            if (replacementText == null)
                return new DataEventDiag(false, mapSize, -1, -1, -1, -1);
            Object dataEvent = map.get(replacementText);
            if (dataEvent == null)
                return new DataEventDiag(false, mapSize, -1, -1, -1, -1);
            int posStart = readIntField(dataEvent, "posStart"); //$NON-NLS-1$
            int length = readIntField(dataEvent, "length"); //$NON-NLS-1$
            int allInfo = readListSizeField(dataEvent, "allInfo"); //$NON-NLS-1$
            int objects = readListSizeField(dataEvent, "objects"); //$NON-NLS-1$
            return new DataEventDiag(true, mapSize, posStart, length, allInfo, objects);
        }
        catch (Exception ex)
        {
            return DataEventDiag.missing();
        }
    }

    private static int readIntField(Object target, String name)
    {
        try
        {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            Object v = f.get(target);
            return v instanceof Integer i ? i.intValue() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    private static int readListSizeField(Object target, String name)
    {
        try
        {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            Object v = f.get(target);
            if (v == null)
                return 0;
            if (v instanceof List<?> list)
                return list.size();
            return -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    private static IDocumentListener findBslDocumentListener(IDocument doc)
    {
        if (doc == null)
            return null;
        for (IDocumentListener listener : listDocumentListeners(doc))
        {
            if (listener == null)
                continue;
            String name = listener.getClass().getName();
            if (name != null && name.endsWith(BSL_DOCUMENT_LISTENER_SIMPLE))
                return listener;
        }
        return null;
    }

    private static List<IDocumentListener> listDocumentListeners(IDocument doc)
    {
        List<IDocumentListener> result = new ArrayList<>();
        if (!(doc instanceof AbstractDocument))
            return result;
        try
        {
            Field field = AbstractDocument.class.getDeclaredField("fDocumentListeners"); //$NON-NLS-1$
            field.setAccessible(true);
            Object listObj = field.get(doc);
            if (listObj instanceof ListenerList<?> listenerList)
            {
                for (Object o : listenerList)
                {
                    if (o instanceof IDocumentListener l)
                        result.add(l);
                }
            }
            else if (listObj instanceof Iterable<?> iterable)
            {
                for (Object o : iterable)
                {
                    if (o instanceof IDocumentListener l)
                        result.add(l);
                }
            }
        }
        catch (Exception ignored)
        {
        }
        return result;
    }

    /**
     * @return число удалённых objects без RSP; {@code -1} — DataEvent не найден / ошибка.
     */
    private static int sanitizeDataEventObjectsWithoutRsp(IDocumentListener bslListener,
        String replacementText)
    {
        if (bslListener == null || replacementText == null)
            return -1;
        try
        {
            Field mapField = bslListener.getClass().getDeclaredField("map"); //$NON-NLS-1$
            mapField.setAccessible(true);
            Object mapObj = mapField.get(bslListener);
            if (!(mapObj instanceof Map<?, ?> map))
                return -1;
            Object dataEvent = map.get(replacementText);
            if (dataEvent == null)
                return -1;
            Field objectsField = dataEvent.getClass().getDeclaredField("objects"); //$NON-NLS-1$
            objectsField.setAccessible(true);
            Object objectsObj = objectsField.get(dataEvent);
            if (!(objectsObj instanceof List<?> objects) || objects.isEmpty())
                return 0;
            List<Object> kept = new ArrayList<>(objects.size());
            int filtered = 0;
            StringBuilder objectsDiag = new StringBuilder("["); //$NON-NLS-1$
            int idx = 0;
            for (Object o : objects)
            {
                if (idx > 0)
                    objectsDiag.append(',');
                if (!(o instanceof EObject eObject))
                {
                    objectsDiag.append("{\"i\":").append(idx) //$NON-NLS-1$
                        .append(",\"type\":\"nonEObject\",\"class\":\"") //$NON-NLS-1$
                        .append(ContentAssistDebug.jsonEscapeForLog(
                            o != null ? o.getClass().getName() : "null")) //$NON-NLS-1$
                        .append("\"}"); //$NON-NLS-1$
                    kept.add(o);
                    idx++;
                    continue;
                }
                ObjectRspDiag rspDiag = diagnoseObjectRsp(eObject);
                boolean keep = shouldKeepDataEventObject(rspDiag);
                if (keep && !rspDiag.hasRsp
                    && "resourceNull".equals(rspDiag.reason) //$NON-NLS-1$
                    && hasPlatformMethodChain(rspDiag.containers))
                {
                    // ParamSet платформенного Method/Type: docs через getDocByParamSet без eResource.
                    rspDiag = new ObjectRspDiag(true, rspDiag.isProxy, rspDiag.resourceNull,
                        rspDiag.eClass, rspDiag.uri, "okPlatformChain", rspDiag.containers); //$NON-NLS-1$
                }
                objectsDiag.append(rspDiag.toJson(idx));
                if (keep)
                    kept.add(eObject);
                else
                    filtered++;
                idx++;
            }
            objectsDiag.append(']');
            if (filtered == 0)
                return 0;
            objectsField.set(dataEvent, kept);
            return filtered;
        }
        catch (Exception ex)
        {
            ContentAssistDebug.debugModeLog("H-INSERT", "sanitizeDataEvent", "error", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                "{\"ex\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(ex)) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
            return -1;
        }
    }

    /**
     * Оставляем object с RSP; {@code ParamSet} с цепочкой {@code Method}/{@code Type}
     * (платформенная модель без eResource — штатный {@code getDocByParamSet});
     * {@code FakeCtor} — сигнатура выбранного конструктора из proposal (без eResource,
     * штатный hover по objects; иначе Comfort открывает InvocationParametersHover по AST
     * и теряет выбранную перегрузку, см. «Новый Структура»).
     * Выкидываем сирот ({@code containers:none}) и прочие без RSP — иначе NPE в
     * {@code parseTemplateComment} валит {@code DataEvent.doIt} до {@code LinkedModeUI.enter}.
     */
    private static boolean shouldKeepDataEventObject(ObjectRspDiag diag)
    {
        if (diag == null)
            return false;
        if (diag.hasRsp)
            return true;
        if ("ParamSet".equals(diag.eClass) && hasPlatformMethodChain(diag.containers)) //$NON-NLS-1$
            return true;
        if ("FakeCtor".equals(diag.eClass)) //$NON-NLS-1$
            return true;
        return false;
    }

    private static boolean hasPlatformMethodChain(String containers)
    {
        if (containers == null || containers.isEmpty() || "none".equals(containers)) //$NON-NLS-1$
            return false;
        // Сегменты: "Method:resourceNull|ContextDef:…|Type:…"
        // Не путать с прикладным "BslContextDefMethod:rspNull@bm://…"
        // (contains("Method:") ложно срабатывал на BslContextDefMethod).
        String[] segments = containers.split("\\|"); //$NON-NLS-1$
        for (String segment : segments)
        {
            if (segment == null || segment.isEmpty())
                continue;
            int colon = segment.indexOf(':');
            String cls = colon >= 0 ? segment.substring(0, colon) : segment;
            if ("Method".equals(cls) || "Type".equals(cls)) //$NON-NLS-1$ //$NON-NLS-2$
                return true;
        }
        return false;
    }

    private static final class ObjectRspDiag
    {
        final boolean hasRsp;
        final boolean isProxy;
        final boolean resourceNull;
        final String eClass;
        final String uri;
        final String reason;
        final String containers;

        ObjectRspDiag(boolean hasRsp, boolean isProxy, boolean resourceNull,
            String eClass, String uri, String reason)
        {
            this(hasRsp, isProxy, resourceNull, eClass, uri, reason, ""); //$NON-NLS-1$
        }

        ObjectRspDiag(boolean hasRsp, boolean isProxy, boolean resourceNull,
            String eClass, String uri, String reason, String containers)
        {
            this.hasRsp = hasRsp;
            this.isProxy = isProxy;
            this.resourceNull = resourceNull;
            this.eClass = eClass != null ? eClass : ""; //$NON-NLS-1$
            this.uri = uri != null ? uri : ""; //$NON-NLS-1$
            this.reason = reason != null ? reason : ""; //$NON-NLS-1$
            this.containers = containers != null ? containers : ""; //$NON-NLS-1$
        }

        String toJson(int index)
        {
            return "{\"i\":" + index //$NON-NLS-1$
                + ",\"hasRsp\":" + hasRsp //$NON-NLS-1$
                + ",\"proxy\":" + isProxy //$NON-NLS-1$
                + ",\"resourceNull\":" + resourceNull //$NON-NLS-1$
                + ",\"eClass\":\"" + ContentAssistDebug.jsonEscapeForLog(eClass) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"uri\":\"" + ContentAssistDebug.jsonEscapeForLog(uri) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"reason\":\"" + ContentAssistDebug.jsonEscapeForLog(reason) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"containers\":\"" + ContentAssistDebug.jsonEscapeForLog(containers) + "\"}"; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static ObjectRspDiag diagnoseObjectRsp(EObject eObject)
    {
        if (eObject == null)
            return new ObjectRspDiag(false, false, true, "", "", "nullObject"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        String eClass = eClassName(eObject);
        boolean proxy = isProxy(eObject);
        ObjectRspDiag self = diagnoseResourceRsp(eObject, eClass, proxy);
        if (self.hasRsp)
            return self;
        // ParamSet платформенных методов часто без eResource; EDT берёт docs через
        // eContainer → AbstractMethod (getDocByParamSet). Проверяем цепочку контейнеров.
        StringBuilder chain = new StringBuilder();
        try
        {
            int depth = 0;
            for (EObject cur = eObject.eContainer(); cur != null && depth < 8;
                cur = cur.eContainer(), depth++)
            {
                ObjectRspDiag via = diagnoseResourceRsp(cur, eClassName(cur), isProxy(cur));
                if (chain.length() > 0)
                    chain.append('|');
                chain.append(via.eClass).append(':').append(via.reason);
                if (!via.uri.isEmpty())
                    chain.append('@').append(shortUri(via.uri));
                if (via.hasRsp)
                {
                    return new ObjectRspDiag(true, proxy, self.resourceNull, eClass, via.uri,
                        "okViaContainer:" + via.eClass, chain.toString()); //$NON-NLS-1$
                }
            }
            if (chain.length() == 0)
                chain.append("none"); //$NON-NLS-1$
        }
        catch (Exception ex)
        {
            chain.append("ex:").append(ex.getClass().getSimpleName()); //$NON-NLS-1$
        }
        return new ObjectRspDiag(self.hasRsp, self.isProxy, self.resourceNull, self.eClass,
            self.uri, self.reason, chain.toString());
    }

    private static String shortUri(String uri)
    {
        if (uri == null || uri.isEmpty())
            return ""; //$NON-NLS-1$
        if (uri.length() <= 80)
            return uri;
        return uri.substring(0, 40) + "…" + uri.substring(uri.length() - 30); //$NON-NLS-1$
    }

    private static String eClassName(EObject eObject)
    {
        try
        {
            if (eObject != null && eObject.eClass() != null)
                return eObject.eClass().getName();
        }
        catch (Exception ignored)
        {
        }
        return ""; //$NON-NLS-1$
    }

    private static boolean isProxy(EObject eObject)
    {
        try
        {
            return eObject != null && eObject.eIsProxy();
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    private static ObjectRspDiag diagnoseResourceRsp(EObject eObject, String eClass, boolean proxy)
    {
        Resource resource = null;
        try
        {
            resource = eObject.eResource();
        }
        catch (Exception ignored)
        {
        }
        if (resource == null)
            return new ObjectRspDiag(false, proxy, true, eClass, "", "resourceNull"); //$NON-NLS-1$ //$NON-NLS-2$
        URI uri = resource.getURI();
        String uriStr = uri != null ? uri.toString() : ""; //$NON-NLS-1$
        if (uri == null)
            return new ObjectRspDiag(false, proxy, false, eClass, "", "uriNull"); //$NON-NLS-1$ //$NON-NLS-2$
        IResourceServiceProvider rsp =
            IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(uri);
        if (rsp == null)
            return new ObjectRspDiag(false, proxy, false, eClass, uriStr, "rspNull"); //$NON-NLS-1$
        return new ObjectRspDiag(true, proxy, false, eClass, uriStr, "ok"); //$NON-NLS-1$
    }

    private void uninstallCompletionAutoOpenDocumentListener()
    {
        if (completionAutoOpenDocumentListener == null)
            return;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc != null)
        {
            doc.removeDocumentListener(completionAutoOpenDocumentListener);
            VALIDATION_WATCHES.remove(doc);
        }
        completionAutoOpenDocumentListener = null;
    }

    private void onVerifyKeyForCompletionAutoOpen(VerifyEvent event)
    {
        long keyAt = System.nanoTime();
        onVerifyKeyForCompletionAutoOpenImpl(event);
        if (event.character != 0 && viewer != null)
            logAssistTiming(viewer.getDocument(), "key", keyAt, //$NON-NLS-1$
                "eventTime=" + Integer.toUnsignedString(event.time) //$NON-NLS-1$
                    + " pending=" + pendingAutoOpen + " accepted=" + event.doit); //$NON-NLS-1$ //$NON-NLS-2$
    }

    static void logAssistTiming(IDocument doc, String phase, long atNs, String detail)
    {
        Global.tempLog("assist-latency", phase + " doc=" + System.identityHashCode(doc) //$NON-NLS-1$ //$NON-NLS-2$
            + " atNs=" + atNs + " thread=" + Thread.currentThread().getName() + " " + detail); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    /**
     * Символ вне идентификатора (` `, `=`, `+`, `(` …) при открытом списке — сброс
     * префикса фильтра на каретку. Окно не закрывается и не открывается.
     * Точка — member-access, префикс не трогаем.
     */
    private void resetAssistFilterPrefixOnNonFilterChar(DocumentEvent event)
    {
        try
        {
            if (event == null || event.getLength() != 0)
                return;
            if (isAssistProposalInsertInProgress())
                return;
            if (!SmartContentAssistProcessor.shouldCloseAssistOnDocumentEvent(event))
                return;
            if (!ContentAssistPopupSync.isPopupVisible(assistant))
                return;
            String text = event.getText();
            int caret = event.getOffset() + text.length();
            boolean onlyWs = true;
            for (int i = 0; i < text.length(); i++)
            {
                char c = text.charAt(i);
                if (c != ' ' && c != '\t')
                {
                    onlyWs = false;
                    break;
                }
            }
            if (onlyWs)
            {
                ContentAssistPopupSync.keepWhitespaceBeforeCaret(assistant,
                    viewer != null ? viewer.getDocument() : null, caret);
            }
            SmartContentAssistProcessor.primeFilterTrackerOnly(viewer, caret);
            ContentAssistPopupSync.resetFilterPrefixToCaret(assistant, caret);
            if (processor != null)
            {
                ContentAssistPopupSync.beginRecomputeTrigger("prefixReset"); //$NON-NLS-1$
                ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor, caret);
            }
        }
        catch (Exception ignored)
        {
        }
    }

    private void onVerifyKeyForCompletionAutoOpenImpl(VerifyEvent event)
    {
        pendingAutoOpen = false;
        contextPremiumAutoOpenCaret = -1;
        if (event.character != 0 && inputJumpProbe != null)
            inputJumpProbe.noteTyping();
        if (suppressDocumentAutoOpenAfterSession
            && !Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get()))
        {
            suppressDocumentAutoOpenAfterSession = false;
        }
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
            return;
        }
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null || !settings.isEnabled())
        {
            return;
        }
        char inserted = event.character;
        if (inserted == 0)
        {
            return;
        }
//        int startOffset = event.start; // У клавиатурного слушателя тут 0 всегда
        int startOffset = toModelOffset(viewer.getTextWidget().getCaretOffset());
        int caretAfter = startOffset + 1;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        boolean popupWasOpen = ContentAssistPopupSync.isPopupVisible(assistant);
        String linePrefix = BslAssistSourceHeuristics.linePrefixToCaret(
            doc, caretAfter, inserted, startOffset);
        boolean inLiteral = BslAssistSourceHeuristics.isInsideStringLiteral(linePrefix);
        String branch = CompletionAutoOpenTrigger.diagnoseFetch(
            doc, inserted, startOffset, caretAfter, popupWasOpen, event.stateMask);
        if (branch != null)
            pendingAutoOpen = true;
        if ((inserted == '(' || inserted == ',') && !popupWasOpen)
        {
            boolean inComment = BslAssistSourceHeuristics.isInsideLineComment(linePrefix);
            boolean inString = inLiteral;
            boolean callParen = inserted != '('
                || BslAssistSourceHeuristics.looksLikeCallOpenParen(doc, startOffset);
            if (!inComment && !inString && callParen)
            {
                pendingParamHintOnChar = true;
                pendingParamHintOnCharCaret = caretAfter;
                pendingParamHintKind = inserted;
            }
        }
    }

    /**
     * Перевод офсета ВИДИМОГО документа (координаты {@link StyledText}) в офсет МОДЕЛЬНОГО.
     * При свёрнутых (folding) участках выше каретки {@code StyledText.getCaretOffset()} меньше
     * модельного офсета на суммарную длину свёрток, а вся логика автооткрытия
     * ({@link CompletionAutoOpenTrigger}, {@code IDocument}, {@code DocumentEvent.getOffset()})
     * работает с модельным документом. Без перевода префикс строки берётся внутри свёрнутого
     * комментария — и автодополнение молча не открывается.
     */
    private int toModelOffset(int widgetOffset)
    {
        if (widgetOffset < 0)
            return widgetOffset;
        if (viewer instanceof ITextViewerExtension5 ext5)
        {
            int mapped = ext5.widgetOffset2ModelOffset(widgetOffset);
            if (mapped >= 0)
                return mapped;
        }
        return widgetOffset;
    }

    /** Модельный офсет каретки виджета, или {@code -1} если виджета нет. */
    private int modelCaretOffset()
    {
        Control widget = viewer != null ? (Control)viewer.getTextWidget() : null;
        if (!(widget instanceof StyledText st) || st.isDisposed())
            return -1;
        return toModelOffset(st.getCaretOffset());
    }

    /** Идентификатор, начинающийся ровно с {@code offset} (справа от каретки), или пусто. */
    private static String wordRightOfCaret(IDocument doc, int offset)
    {
        if (doc == null || offset < 0)
            return ""; //$NON-NLS-1$
        try
        {
            int len = doc.getLength();
            if (offset >= len)
                return ""; //$NON-NLS-1$
            char first = doc.getChar(offset);
            if (!Character.isLetter(first) && first != '_')
                return ""; //$NON-NLS-1$
            int end = offset + 1;
            while (end < len)
            {
                char c = doc.getChar(end);
                if (!Character.isLetterOrDigit(c) && c != '_')
                    break;
                end++;
            }
            return doc.get(offset, end - offset);
        }
        catch (BadLocationException e)
        {
            return ""; //$NON-NLS-1$
        }
    }

    /**
     * «.» дописали перед готовым словом, и это слово есть в списке членов — окно не нужно
     * (перенос методов в общий модуль: к вызовам дописывается {@code Модуль.}). Уже открытое
     * окно (слова, набранные до точки) закрывается. Ручной вызов сюда не попадает:
     * Ctrl+Space сбрасывает {@link #dotBeforeWordCaret}.
     *
     * @param extra список помимо кэша процессора (слова ИР) или {@code null}
     */
    private boolean suppressPopupForDotBeforeListedWord(ICompletionProposal[] extra)
    {
        if (dotBeforeWordCaret < 0 || processor == null || viewer == null)
            return false;
        int caret = modelCaretOffset();
        if (caret != dotBeforeWordCaret)
            return false;
        IDocument doc = viewer.getDocument();
        String word = wordRightOfCaret(doc, caret);
        if (word.isEmpty())
            return false;
        if (!SmartContentAssistProcessor.containsProposalName(extra, word)
            && !processor.memberListContainsName(doc, caret, word))
            return false;
        boolean wasVisible = ContentAssistPopupSync.isPopupVisible(assistant);
        SmartContentAssistProcessor.uiBlockLog("autoOpen.skipDotBeforeListedWord", //$NON-NLS-1$
            "caret=" + caret + " word=" + word + " popup=" + wasVisible); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        if (wasVisible)
        {
            // Закрытие не из-за вставки: следующая буква должна открыть список как обычно.
            skipAutoOpenSuppressForStaleClose = true;
            ContentAssistPopupSync.hideProposalPopup(assistant);
        }
        return true;
    }

    /** См. {@link #suppressPopupForDotBeforeListedWord}; вызывать с UI перед показом членов. */
    static boolean suppressMemberPopupForDotBeforeListedWord(ITextViewer viewer)
    {
        ContentAssistSessionReloader reloader = gateHost(viewer);
        return reloader != null && reloader.suppressPopupForDotBeforeListedWord(null);
    }

    /**
     * H-INSERT: таймлайн каретки после confirm — EDT LinkedMode в documentChanged
     * vs последующий JFace {@code getSelection}/{@code setSelectedRange}.
     * Отключено: шум и таймеры на каждый insert (вкл. вместе с NDJSON).
     */
    private void scheduleInsertCaretProbe(Display display, String reason)
    {
        // no-op
    }

    private void logInsertCaretProbe(String phase)
    {
        try
        {
            org.eclipse.swt.custom.StyledText text =
                viewer != null ? viewer.getTextWidget() : null;
            int caret = text != null && !text.isDisposed() ? text.getCaretOffset() : -1;
            String around = ""; //$NON-NLS-1$
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            if (doc != null && caret >= 0)
            {
                int from = Math.max(0, caret - 16);
                int to = Math.min(doc.getLength(), caret + 16);
                around = doc.get(from, to - from);
            }
            ContentAssistDebug.debugModeLog("H-INSERT", "insertCaretProbe", phase, //$NON-NLS-1$ //$NON-NLS-2$
                "{\"caret\":" + caret //$NON-NLS-1$
                    + ",\"suppressAutoOpen\":" + suppressDocumentAutoOpenAfterSession //$NON-NLS-1$
                    + ",\"around\":\"" + ContentAssistDebug.jsonEscapeForLog(around) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (Exception ignored)
        {
        }
    }

    private void logProposalDocumentInsert(DocumentEvent event)
    {
        if (event == null || event.getText() == null)
            return;
        String text = event.getText();
        if (text.indexOf("Вставить") < 0 && !(text.indexOf('(') >= 0 && text.indexOf(')') > text.indexOf('('))) //$NON-NLS-1$
            return;
        if (text.length() > 80)
            return;
        org.eclipse.swt.custom.StyledText widget =
            viewer != null ? viewer.getTextWidget() : null;
        int caret = widget != null && !widget.isDisposed() ? widget.getCaretOffset() : -1;
        ContentAssistDebug.debugModeLog("H-INSERT", "documentChanged", "proposalText", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            "{\"offset\":" + event.getOffset() //$NON-NLS-1$
                + ",\"length\":" + event.getLength() //$NON-NLS-1$
                + ",\"text\":\"" + ContentAssistDebug.jsonEscapeForLog(text) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"caretAfterEvent\":" + caret //$NON-NLS-1$
                + ",\"pendingAutoOpen\":" + pendingAutoOpen //$NON-NLS-1$
                + ",\"suppressAutoOpen\":" + suppressDocumentAutoOpenAfterSession //$NON-NLS-1$
                + ",\"proposalApplyFlag\":" //$NON-NLS-1$
                + Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get())
                + "}"); //$NON-NLS-1$
        Display display = widget != null && !widget.isDisposed() ? widget.getDisplay() : null;
        scheduleInsertCaretProbe(display, "docChanged"); //$NON-NLS-1$
    }

    private void onDocumentChangedForCompletionAutoOpen(DocumentEvent event)
    {
        // Границы показанной подсказки параметров должны ехать вслед за правкой в любом
        // редакторе, а не только в полях диалогов: иначе набранная запятая уводит каретку
        // за lastAvailablePosition, и штатный CustomCaretListener закрывает подсказку.
        if (event != null)
            ParamHintHtmlModifier.adjustParamHintBounds(
                viewer != null ? viewer.getTextWidget() : null, event.getDocument(),
                event.getOffset(), event.getLength(), event.getText());
        onDocumentChangedForCompletionAutoOpenImpl(event);
    }

    private void onDocumentChangedForCompletionAutoOpenImpl(DocumentEvent event)
    {
        contextPremiumAutoOpenCaret = -1;
        String skipText = event == null ? null : event.getText();
        boolean proposalApply = SmartCompletionProposal.isAnyApplyInProgress();
        if (skipText != null && proposalApply && (skipText.endsWith(".") //$NON-NLS-1$
            || skipText.indexOf('"') >= 0
            || (skipText.length() >= 4
                && skipText.regionMatches(true, skipText.length() - 4, "см. ", 0, 4)))) //$NON-NLS-1$
            scheduleAutoOpenAfterProposalTrigger(event);
        dotBeforeWordCaret = -1;
        if (".".equals(skipText) && event != null && viewer != null //$NON-NLS-1$
            && !wordRightOfCaret(viewer.getDocument(), event.getOffset() + 1).isEmpty())
            dotBeforeWordCaret = event.getOffset() + 1;
        // «.» при открытом попапе слов: VerifyKey не ставит pending (popupWasOpen).
        // Без kickDoc окно остаётся со словарём (скрин 11.09.2026: «ф.» → шаблоны на «ф»).
        if (".".equals(skipText) && processor != null && event != null && !proposalApply
            && ComfortSettings.isReplaceListFiltersEnabled())
        {
            IDocument d = viewer != null ? viewer.getDocument() : null;
            int caretAfter = event.getOffset() + skipText.length();
            if (d != null
                && !SmartContentAssistProcessor.isStringLiteralAssistContext(d, caretAfter)
                && SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(
                    d, caretAfter) >= 0)
            {
                SmartContentAssistProcessor.uiBlockLog("autoOpen.doc.memberDotKick", //$NON-NLS-1$
                    "caret=" + caretAfter + " pending=" + pendingAutoOpen); //$NON-NLS-1$ //$NON-NLS-2$
                processor.kickWordListFromDocumentChange(viewer, caretAfter);
            }
        }
        if (!pendingAutoOpen || !ComfortSettings.isReplaceListFiltersEnabled())
        {
            return;
        }
        pendingAutoOpen = false;
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null || !settings.isEnabled())
        {
            return;
        }
        if (event == null || event.getText() == null)
        {
            return;
        }
        String text = event.getText();
        if (text.isEmpty())
        {
            return;
        }
        char inserted = text.charAt(0);
        if (inserted == '\r' || inserted == '\n' || inserted == '\t')
        {
            return;
        }
        // Вставка proposal через SmartCompletionProposal.apply() — игнорируем.
        if (Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get()))
        {
            return;
        }
        // Вставка необёрнутого proposal (пустой префикс — делегат не подключён).
        // Точка после apply — новый member-access, не текст вставки (лог 15:53: Форма.).
        if (suppressDocumentAutoOpenAfterSession)
        {
            if (inserted != '.')
            {
                logAssistOpen("autoOpen.skip", "{\"reason\":\"suppressAfterSession\"" //$NON-NLS-1$ //$NON-NLS-2$
                    + ",\"ch\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(inserted)) + "\"}"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            suppressDocumentAutoOpenAfterSession = false;
        }
        int insertOffset = event.getOffset();
        int caretAfter;
        if ("\"\"".equals(text)) // вставлена пара двойных кавычек — каретка между ними
        {
            caretAfter = insertOffset + 1;
        }
        else
        {
            caretAfter = insertOffset + text.length();
        }
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        boolean popupWasOpen = ContentAssistPopupSync.isPopupVisible(assistant);
        String branch = CompletionAutoOpenTrigger.diagnoseFetch(
            doc, inserted, insertOffset, caretAfter, popupWasOpen, 0);
        logAssistOpen("autoOpen.doc", "{\"ch\":\"" + ContentAssistDebug.jsonEscapeForLog(String.valueOf(inserted)) + "\"" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + ",\"caret\":" + caretAfter //$NON-NLS-1$
            + ",\"docLen\":" + (doc == null ? -1 : doc.getLength()) //$NON-NLS-1$
            + ",\"branch\":\"" + (branch == null ? "null" : branch) + "\"" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + ",\"popupWasOpen\":" + popupWasOpen //$NON-NLS-1$
            + ",\"irPending\":" + manualIrAssistPending //$NON-NLS-1$
            + ",\"autoOpenPending\":" + completionAutoOpenPending //$NON-NLS-1$
            + ",\"awaitingWords\":" + isCompletionAutoOpenAwaitingWords() + "}"); //$NON-NLS-1$ //$NON-NLS-2$
        int seq = completionAutoOpenSeq.incrementAndGet();
        completionAutoOpenActiveSeq = seq;
        completionAutoOpenAwaitingLogged = false;
        if (branch == null)
        {
            return;
        }
        if ("dot".equals(branch))
            cancelPendingOrdinaryAssist("dot"); //$NON-NLS-1$
        if ("space".equals(branch) || "symbol".equals(branch))
        {
            // Пробел и &~#: не открываем EDT-попап, ИР решает через ЗаполнитьТаблицуСлов
            boolean scheduled = !isWordsTableFetchInFlightForCaret(caretAfter)
                    && scheduleWordsTablePreparation(caretAfter, true);
            if (scheduled)
            {
                completionAutoOpenPending = true;
                completionAutoOpenCaret = caretAfter;
                completionAutoOpenIrScheduled = true;
                completionAutoOpenEdtOpened = false;
                completionAutoOpenActiveSeq = seq;
            }
            else if (IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) == null)
            {
                // Любой триггер только готовит список; разрешение показа даёт премия контекста.
                scheduleCompletionAutoOpen(caretAfter, seq);
            }
        }
        else
        {
            scheduleCompletionAutoOpen(caretAfter, seq);
        }
    }

    /** Точка, «см. » и каретка за кавычкой из предложения проходят правило ручного ввода. */
    private void scheduleAutoOpenAfterProposalTrigger(DocumentEvent event)
    {
        StyledText text = viewer != null ? viewer.getTextWidget() : null;
        if (text == null || text.isDisposed())
            return;
        IDocument doc = event.getDocument();
        int eventCaret = event.getOffset() + event.getText().length();
        boolean irApply = Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get());
        // JFace устанавливает выделение через getSelection уже после apply. До этого
        // момента не открывать новый список и не менять состояние завершаемой сессии.
        text.getDisplay().asyncExec(() ->
        {
            if (text.isDisposed() || viewer.getDocument() != doc)
            {
                return;
            }
            int caret = modelCaretOffset();
            ContentAssistSettings settings = ContentAssistSettings.getInstance();
            if (!ComfortSettings.isReplaceListFiltersEnabled() || settings == null || !settings.isEnabled())
            {
                return;
            }
            try
            {
                if (caret <= 0 || caret > doc.getLength())
                    return;
                char inserted = doc.getChar(caret - 1);
                String branch = CompletionAutoOpenTrigger.diagnoseFetch(doc, inserted, caret - 1, caret,
                    ContentAssistPopupSync.isPopupVisible(assistant), 0);
                boolean literalQuote = "quote".equals(branch) //$NON-NLS-1$
                    && caret > event.getOffset() && caret <= eventCaret;
                if (irApply && caret != eventCaret && !literalQuote)
                    return;
                if (!"dot".equals(branch) && !"commentLink".equals(branch) && !literalQuote) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    return;
                }
                pendingAutoOpen = false;
                suppressDocumentAutoOpenAfterSession = false;
                dotBeforeWordCaret = inserted != '.' || wordRightOfCaret(doc, caret).isEmpty() ? -1 : caret;
                cancelPendingOrdinaryAssist(literalQuote ? "proposalQuote" : "proposalDot"); //$NON-NLS-1$ //$NON-NLS-2$
                scheduleCompletionAutoOpen(caret, completionAutoOpenSeq.incrementAndGet());
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
            }
        });
    }

    /** Следующий {@code assistSessionEnded} — закрытие из‑за устаревшего префикса, не apply. */
    static void markSessionEndFromStalePrefixClose(SourceViewer viewer)
    {
        ContentAssistSessionReloader reloader = forViewer(viewer);
        if (reloader != null)
            reloader.skipAutoOpenSuppressForStaleClose = true;
    }

    /**
     * После закрытия врющего списка: если буква уже набрана, автооткрытие на VerifyKey
     * могло не встать ({@code popupWasOpen}).
     */
    static void requestAutoOpenAfterStalePrefixClose(SourceViewer viewer, int caret)
    {
        ContentAssistSessionReloader reloader = forViewer(viewer);
        if (reloader == null)
            return;
        reloader.suppressDocumentAutoOpenAfterSession = false;
        IDocument doc = viewer.getDocument();
        String filter = caret >= 0 && doc != null
            ? SmartContentAssistProcessor.computeIdentifierFilter(doc, caret) : ""; //$NON-NLS-1$
        if (filter.isEmpty())
            return;
        int seq = reloader.completionAutoOpenSeq.incrementAndGet();
        reloader.scheduleCompletionAutoOpen(caret, seq);
    }

    /**
     * Слово слева от каретки — только если оно начинается со служебного символа
     * ({@code #}, {@code ~}), иначе пусто (как было до правки).
     * <p>Ветки «пробел / {@code =} / буква» открываются с пустым словом и рассчитывают на
     * пустой фильтр; ветка {@code symbol} — с уже набранным символом, и при пустом фильтре
     * попап собирался по кэшированному полному списку вместо списка для этой позиции.
     */
    private String currentDocumentFilter(int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
            return ""; //$NON-NLS-1$
        String filter = SmartContentAssistProcessor.computeIdentifierFilter(doc, caret);
        if (filter.isEmpty())
            return ""; //$NON-NLS-1$
        char first = filter.charAt(0);
        return first == '#' || first == '~' ? filter : ""; //$NON-NLS-1$
    }

    private void scheduleCompletionAutoOpen(int expectedCaretAfter, int autoOpenSeq)
    {
        int gen = completionAutoOpenScheduleGen.incrementAndGet();
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        int delay = settings != null ? settings.getTimeout() : 0;
        if (processor != null)
            processor.kickWordListFromDocumentChange(viewer, expectedCaretAfter);
        Control c = (Control)viewer.getTextWidget();
        if (c == null || c.isDisposed())
        {
            return;
        }
        Display display = c.getDisplay();
        if (display == null || display.isDisposed())
        {
            return;
        }
        display.timerExec(delay, () -> fireCompletionAutoOpenTimer(expectedCaretAfter, autoOpenSeq, gen));
    }

    private void fireCompletionAutoOpenTimer(int expectedCaretAfter, int autoOpenSeq, int gen)
    {
        int genGlobal = completionAutoOpenScheduleGen.get();
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        // expectedCaretAfter пришёл из DocumentEvent — модельный офсет, поэтому и live тоже модельный
        int liveCaret = text != null && !text.isDisposed() ? toModelOffset(text.getCaretOffset()) : -1;
        boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
        if (gen != genGlobal)
        {
            logAssistOpen("autoOpen.timer.skip", "{\"reason\":\"genMismatch\",\"caret\":" + liveCaret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (text == null || text.isDisposed())
        {
            return;
        }
        if (popupVisible)
        {
            logAssistOpen("autoOpen.timer.skip", "{\"reason\":\"popupVisible\",\"caret\":" + liveCaret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (liveCaret < expectedCaretAfter)
        {
            logAssistOpen("autoOpen.timer.skip", "{\"reason\":\"caretBehind\",\"live\":" + liveCaret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"expected\":" + expectedCaretAfter + "}"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        Display display = text.getDisplay();
        if (display == null || display.isDisposed())
        {
            return;
        }
        // Уже UI-поток (timerExec). Не asyncExec: лог 22:43 — таймер в 20.285,
        // begin через asyncExec только в 41.109 за очередью подсветки.
        beginCompletionAutoOpen(liveCaret, autoOpenSeq);
    }

    private void beginCompletionAutoOpen(int caret, int autoOpenSeq)
    {
        completionAutoOpenActiveSeq = autoOpenSeq;
        if (caret < 0 || !ComfortSettings.isReplaceListFiltersEnabled())
        {
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"filtersOrCaret\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null || !settings.isEnabled())
        {
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"settingOff\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        // Список членов уже в кэше. Если ещё считается — то же решение примет публикация.
        if (suppressPopupForDotBeforeListedWord(null))
        {
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"dotBeforeListedWord\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (ContentAssistPopupSync.isPopupVisible(assistant))
        {
            if (processor != null && SmartContentAssistProcessor.sortDirectionKeyAt(
                viewer.getDocument(), caret) >= 0)
            {
                processor.scheduleLiteralArgListInBackground(viewer, caret, "sortDirections",
                    () -> ContentAssistSessionReloader.refreshPopupIfOpen(caret));
                return;
            }
            if (processor != null && isMemberAccessAtCaret(caret))
            {
                SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.memberRefresh", //$NON-NLS-1$
                    "caret=" + caret); //$NON-NLS-1$
                processor.onAssistSessionContextReady(viewer, caret);
                if (!processor.shouldDeferMemberAccessAutoOpen(viewer, caret))
                    ContentAssistSessionReloader.refreshPopupIfOpen();
                return;
            }
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"popupVisible\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int docLen = doc == null ? -1 : doc.getLength();
        boolean inLiteral = SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
        completionAutoOpenPending = true;
        completionAutoOpenCaret = caret;
        completionAutoOpenEdtOpened = false;
        completionAutoOpenIrScheduled = false;
        completionAutoOpenAwaitingLogged = false;
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, false);
        processor.onAssistSessionContextReady(viewer, caret);
        IRSession session = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer);
        boolean memberAccess = isMemberAccessAtCaret(caret);
        boolean irScheduled = false;
        if (session != null && !isWordsTableFetchInFlightForCaret(caret))
        {
            irScheduled = scheduleWordsTablePreparation(caret, true);
            if (irScheduled)
            {
                completionAutoOpenIrScheduled = true;
                logAssistOpen("autoOpen.begin", "{\"path\":\"waitIr\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                    + ",\"docLen\":" + docLen + ",\"memberAccess\":" + memberAccess //$NON-NLS-1$ //$NON-NLS-2$
                    + ",\"literal\":" + inLiteral + "}"); //$NON-NLS-1$ //$NON-NLS-2$
                SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.waitIr", //$NON-NLS-1$
                    "caret=" + caret + " docLen=" + docLen //$NON-NLS-1$ //$NON-NLS-2$
                        + " memberAccess=" + memberAccess + " literal=" + inLiteral //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        + " around=\"" + SmartContentAssistProcessor.uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
        }
        if (inLiteral)
        {
            if (session != null)
            {
                completionAutoOpenIrScheduled = true;
                logAssistOpen("autoOpen.begin", "{\"path\":\"waitIr\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                    + ",\"docLen\":" + docLen + ",\"inFlight\":true,\"literal\":true}"); //$NON-NLS-1$ //$NON-NLS-2$
                SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.waitIr", //$NON-NLS-1$
                    "caret=" + caret + " inFlight=true literal=true"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            // Литерал — аргумент вызова (Тип(""), ПолучитьФорму("") и любой другой метод):
            // список считает фон, окно — через ворота показа (issue 628). Прочие литералы
            // не трогаем: набор в них ничего не стоит.
            if (processor.scheduleLiteralArgListInBackground(viewer, caret, "autoOpen", //$NON-NLS-1$
                () -> openLiteralArgPopup(caret, autoOpenSeq)))
            {
                logAssistOpen("autoOpen.begin", "{\"path\":\"literalArgBg\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                    + ",\"docLen\":" + docLen + "}"); //$NON-NLS-1$ //$NON-NLS-2$
                completionAutoOpenPending = false;
                return;
            }
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"literalNoIr\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"docLen\":" + docLen + "}"); //$NON-NLS-1$ //$NON-NLS-2$
            SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.skipLiteralNoIr", //$NON-NLS-1$
                "caret=" + caret + " docLen=" + docLen); //$NON-NLS-1$ //$NON-NLS-2$
            completionAutoOpenPending = false;
            return;
        }
        if (memberAccess && processor.shouldDeferMemberAccessAutoOpen(viewer, caret))
        {
            logAssistOpen("autoOpen.begin", "{\"path\":\"memberDefer\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"docLen\":" + docLen + ",\"memberAccess\":true}"); //$NON-NLS-1$ //$NON-NLS-2$
            // #region agent log
            SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.memberDefer", //$NON-NLS-1$
                "caret=" + caret + " docLen=" + docLen //$NON-NLS-1$ //$NON-NLS-2$
                    + " around=\"" + SmartContentAssistProcessor.uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            completionAutoOpenPending = false;
            return;
        }
        if (!memberAccess && processor.prepareWordListAutoOpen(viewer, caret))
        {
            logAssistOpen("autoOpen.begin", "{\"path\":\"wordDefer\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"docLen\":" + docLen + ",\"memberAccess\":false}"); //$NON-NLS-1$ //$NON-NLS-2$
            completionAutoOpenPending = false;
            return;
        }
        boolean cachedOnly = cachedListOnlyForAutoOpen(viewer, caret);
        if (!cachedOnly)
        {
            logAssistOpen("autoOpen.begin.skip", "{\"reason\":\"noCache\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"docLen\":" + docLen + "}"); //$NON-NLS-1$ //$NON-NLS-2$
            SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.skipNoCache", //$NON-NLS-1$
                "caret=" + caret + " docLen=" + docLen //$NON-NLS-1$ //$NON-NLS-2$
                    + " memberAccess=" + memberAccess //$NON-NLS-1$
                    + " around=\"" + SmartContentAssistProcessor.uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
            completionAutoOpenPending = false;
            return;
        }
        logAssistOpen("autoOpen.begin", "{\"path\":\"edtCache\",\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + ",\"irScheduled\":" + irScheduled //$NON-NLS-1$
            + ",\"docLen\":" + docLen + ",\"memberAccess\":" + memberAccess + "}"); //$NON-NLS-1$ //$NON-NLS-2$
        // #region agent log
        SmartContentAssistProcessor.uiBlockLog("autoOpen.begin.edtCache", //$NON-NLS-1$
            "caret=" + caret + " docLen=" + docLen //$NON-NLS-1$ //$NON-NLS-2$
                + " memberAccess=" + memberAccess //$NON-NLS-1$
                + " irScheduled=" + irScheduled //$NON-NLS-1$
                + " around=\"" + SmartContentAssistProcessor.uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        completionAutoOpenEdtOpened = true;
        // Показ занимает UI на 60–120 мс на большом модуле. Пускаем его через ворота:
        // сначала правильный скелет текста, потом окно.
        showGate.request("autoOpen", () -> { //$NON-NLS-1$
            if (ContentAssistPopupSync.isPopupVisible(assistant))
                return;
            warmupAssistBrowserCreator(caret);
            openCompletionAutoEdtPopup(caret, autoOpenSeq, true);
        });
        if (!irScheduled)
            completionAutoOpenPending = false;
    }

    /**
     * Показ списка литерала-аргумента вызова, посчитанного в фоне (issue 628). Вызывается из
     * ворот показа, когда список уже лежит в кэше литерала: штатный литеральный путь берёт
     * его оттуда без зонда EDT на UI.
     */
    /**
     * То же для фонового списка литерала, запрошенного не из автооткрытия (смена сегмента
     * литерала при открытом окне, например точка в {@code Тип("СправочникСсылка.")}):
     * открывает окно или обновляет открытое. Вызывать из ворот показа.
     */
    static void openLiteralArgPopupFor(ITextViewer viewer)
    {
        ContentAssistSessionReloader reloader = gateHost(viewer);
        if (reloader == null)
            return;
        int caret = reloader.modelCaretOffset();
        if (caret < 0)
            return;
        reloader.openLiteralArgPopup(caret, reloader.completionAutoOpenSeq.incrementAndGet());
    }

    private void openLiteralArgPopup(int caret, int autoOpenSeq)
    {
        if (ContentAssistPopupSync.isPopupVisible(assistant))
        {
            refreshPopupIfOpen();
            return;
        }
        int live = modelCaretOffset();
        if (live < 0)
            live = caret;
        boolean cachedOnly = processor.hasReadyLiteralArgListForCaret(viewer, live);
        warmupAssistBrowserCreator(live);
        final int readyCaret = live;
        // __string остаётся штатной вне этого показа. Здесь список уже посчитан:
        // штатный processor не знает о нашем кэше и повторно блокировал UI на 0,4–2,8 с.
        boolean supplied = false;
        if (cachedOnly)
            supplied = ContentAssistPatcher.runWithProcessorForCaret(assistant, viewer,
                readyCaret, processor, () -> openCompletionAutoEdtPopup(readyCaret, autoOpenSeq, true));
        if (!supplied)
        {
            if (!cachedOnly)
                processor.scheduleLiteralArgListInBackground(viewer, readyCaret, "openCacheMiss",
                    () -> openLiteralArgPopup(readyCaret, autoOpenSeq));
        }
    }

    /**
     * {@code cachedListOnly} только если кэш этого контекста уже есть. После «.»
     * {@link SmartContentAssistProcessor#isWordListSeededOnUi()} остаётся true, а кэш
     * пуст — показ с cachedListOnly даёт n=0 и окно не открывается.
     */
    private boolean cachedListOnlyForAutoOpen(ITextViewer viewer, int caret)
    {
        return processor != null
            && processor.hasReadyFullListCacheForCaret(viewer, caret);
    }

    /** Потолок ожидания идущего разбора EDT перед штатным расчётом из ворот показа. */
    private static final long MODEL_SYNC_WAIT_CAP_MS = 8000;

    /** Когда отложенный показ начал ждать идущий разбор; 0 — не ждёт. Только UI. */
    private long modelSyncWaitSinceNs;

    /**
     * Штатный расчёт удерживает разбор EDT ({@link #withModelSyncHeld}), но идущий разбор
     * прервать нельзя, а ждать его в {@code beginRule} на UI — заморозка на секунды. Пока
     * он идёт, показ повторяем через ворота; UI при этом не ждёт.
     *
     * @return {@code true} — показ отложен (или снят по потолку ожидания)
     */
    private boolean deferUntilModelSynced(int expectedCaret, int autoOpenSeq)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        long now = System.nanoTime();
        long waitMs = modelSyncWaitSinceNs == 0L ? 0L : (now - modelSyncWaitSinceNs) / 1_000_000L;
        if (!isModelSyncRunning(doc))
        {
            if (modelSyncWaitSinceNs != 0L)
                SmartContentAssistProcessor.uiBlockLog("show.modelSync.done", //$NON-NLS-1$
                    "caret=" + expectedCaret + " waitMs=" + waitMs); //$NON-NLS-1$ //$NON-NLS-2$
            modelSyncWaitSinceNs = 0L;
            return false;
        }
        if (modelSyncWaitSinceNs == 0L)
        {
            modelSyncWaitSinceNs = now;
            SmartContentAssistProcessor.uiBlockLog("show.modelSync.wait", "caret=" + expectedCaret); //$NON-NLS-1$ //$NON-NLS-2$
        }
        else if (waitMs >= MODEL_SYNC_WAIT_CAP_MS)
        {
            SmartContentAssistProcessor.uiBlockLog("show.modelSync.drop", //$NON-NLS-1$
                "caret=" + expectedCaret + " waitMs=" + waitMs); //$NON-NLS-1$ //$NON-NLS-2$
            modelSyncWaitSinceNs = 0L;
            return true;
        }
        showGate.request("modelSync", () -> { //$NON-NLS-1$
            if (ContentAssistPopupSync.isPopupVisible(assistant))
            {
                modelSyncWaitSinceNs = 0L;
                return;
            }
            openCompletionAutoEdtPopup(expectedCaret, autoOpenSeq, false);
        });
        return true;
    }

    /** Единое разрешение автооткрытия EDT-списка для любого триггера ввода. */
    private boolean allowsContextWordAutoOpen(int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ContentAssistSettings settings = ContentAssistSettings.getInstance();
        if (settings == null || !settings.isEnabled())
        {
            contextPremiumAutoOpenCaret = -1;
            return false;
        }
        String prefix = doc != null && caret >= 0
            ? SmartContentAssistProcessor.computeIdentifierFilter(doc, caret) : ""; //$NON-NLS-1$
        boolean memberDot = false;
        boolean literalQuote = false;
        try
        {
            // В запросе это тоже обращение через точку, хотя BSL member-access
            // намеренно не распознаёт выражения внутри строкового литерала.
            memberDot = doc != null && caret > 0 && caret <= doc.getLength()
                && doc.getChar(caret - 1) == '.'
                && "dot".equals(CompletionAutoOpenTrigger.diagnoseFetch(doc, '.', caret - 1, caret, false, 0)); //$NON-NLS-1$
            literalQuote = doc != null && caret > 0 && caret <= doc.getLength()
                && doc.getChar(caret - 1) == '"'
                && "quote".equals(CompletionAutoOpenTrigger.diagnoseFetch(doc, '"', caret - 1, caret, false, 0)); //$NON-NLS-1$
        }
        catch (BadLocationException e)
        {
            // Нет точки — решает префикс ниже.
        }
        if (SmartContentAssistProcessor.sortDirectionKeyAt(doc, caret) >= 0)
        {
            contextPremiumAutoOpenCaret = -1;
            return true;
        }
        if (!prefix.isEmpty() || memberDot)
        {
            contextPremiumAutoOpenCaret = -1;
            return true;
        }
        IRSession session = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer);
        contextPremiumAutoOpenCaret = session == null ? caret : -1;
        if (session == null && processor != null && literalQuote)
        {
            boolean allowed = processor.allowsLiteralQuoteAutoOpen(viewer, caret);
            // Большой список тоже открывается по премии. Пока она считается, сохраняем
            // запрос для onContextPremiumsReady, как у остальных триггеров без префикса.
            if (allowed)
                contextPremiumAutoOpenCaret = -1;
            else
                completionAutoOpenPending = false;
            return allowed;
        }
        if (session == null && processor != null)
            processor.prepareAutoOpenPremiums(viewer, caret);
        boolean allowed = session != null
            ? irCompletionSnapshot != null && irCompletionSnapshot.caret == caret
                && shouldOpenFromIr(irCompletionSnapshot)
            : BslExpectedTypePremiums.hasAutoOpenWord(doc, caret);
        if (allowed)
            contextPremiumAutoOpenCaret = -1;
        else
            completionAutoOpenPending = false;
        return allowed;
    }

    /** UI-уведомление о готовой премии: повторяется только ещё актуальный запрос показа. */
    static void onContextPremiumsReady(IDocument document)
    {
        for (ContentAssistSessionReloader reloader : INSTALLED.values())
        {
            int caret = reloader.contextPremiumAutoOpenCaret;
            if (caret < 0 || reloader.viewer.getDocument() != document)
                continue;
            reloader.contextPremiumAutoOpenCaret = -1;
            int liveCaret = reloader.modelCaretOffset();
            boolean visible = ContentAssistPopupSync.isPopupVisible(reloader.assistant);
            boolean premium = BslExpectedTypePremiums.hasAutoOpenWord(document, caret);
            if (liveCaret != caret || visible || !premium)
                continue;
            int seq = reloader.completionAutoOpenSeq.get();
            reloader.showGate.request("contextPremium", () -> { //$NON-NLS-1$
                if (reloader.viewer.getDocument() == document && reloader.modelCaretOffset() == caret
                    && reloader.completionAutoOpenSeq.get() == seq)
                    reloader.beginCompletionAutoOpen(caret, seq);
            });
        }
    }

    private void openCompletionAutoEdtPopup(int expectedCaret, int autoOpenSeq,
                                            boolean cachedListOnly)
    {
        if (!cachedListOnly && deferUntilModelSynced(expectedCaret, autoOpenSeq))
            return;
        // Первый UI-расчёт нужен и для списка кандидатов, и для последующего расчёта премии.
        if (!cachedListOnly && processor != null)
            withModelSyncHeld(viewer.getDocument(), null,
                () -> processor.computeCompletionProposals(viewer, expectedCaret));
        if (!allowsContextWordAutoOpen(expectedCaret))
            return;
        // Ветки «пробел / = / буква» открываются с пустым словом, а «&~#» — со уже набранным
        // символом. Обнулять фильтр там нельзя: попап собирался по кэшированному полному
        // списку, и после амперсанда в него доливался весь список EDT для этого места модуля.
        SmartFilterTracker.setCurrentFilter(currentDocumentFilter(expectedCaret));
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, false); // false Заставляет штатную логику JFace вообще не открывать окно, если фильтрат пустой, но при этом вызывает звук Display.beep()
        beginLiteralOpenTracking();
        preShowLiteralBrowserPatch(expectedCaret);
        // Задержка уже выдержана в scheduleCompletionAutoOpen (settings.getTimeout).
        // AutoAssistListener.start() всегда создаёт НОВЫЙ поток, не останавливая прежний
        // (JFace): поток от «ф» доживает и вызывает showAssist на каретке буквы, снося
        // сессию членов. showPossibleCompletions сначала stop() у слушателя.
        // #region agent log
        long tShow = System.nanoTime();
        SmartContentAssistProcessor.uiBlockLog("openCompletionAutoEdtPopup.beforeShow", //$NON-NLS-1$
            "caret=" + expectedCaret //$NON-NLS-1$
                + " cachedListOnly=" + cachedListOnly //$NON-NLS-1$
                + " filter=" + currentDocumentFilter(expectedCaret)); //$NON-NLS-1$
        // #endregion
        // Штатный расчёт (не из кэша) — с удержанием разбора EDT, см. withModelSyncHeld.
        boolean shown = cachedListOnly
            ? ContentAssistPopupSync.showPossibleCompletions(assistant, true)
            : Boolean.TRUE.equals(withModelSyncHeld(viewer != null ? viewer.getDocument() : null, null,
                () -> Boolean.valueOf(ContentAssistPopupSync.showPossibleCompletions(assistant, false))));
        // #region agent log
        SmartContentAssistProcessor.uiBlockLog("openCompletionAutoEdtPopup.afterShow", //$NON-NLS-1$
            "ms=" + ((System.nanoTime() - tShow) / 1_000_000L) //$NON-NLS-1$
                + " caret=" + expectedCaret + " shown=" + shown //$NON-NLS-1$ //$NON-NLS-2$
                + " cachedListOnly=" + cachedListOnly); //$NON-NLS-1$
        if (shown && processor != null)
            processor.refreshRestoredWordList(viewer, modelCaretOffset());
        // #endregion

        IDtProject dtProject = facade.getDtProject();
        boolean irConnected = dtProject != null && IRApplication.hasConnectedSessionForKeys(dtProject);
        if (!irConnected)
        {
            return; // Иначе непустой список затирается пустым вероятно после фиктивного слияния с ИР 
        }
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(expectedCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        if (popupVisible && assistant != null && viewer != null && processor != null)
            syncLiteralPopupAfterShow(assistant, viewer, irCompletionSnapshot);
}

    private void openCompletionAutoIrPopup(IrBslCompletionSupport.Snapshot snapshot, int caret,
                                           int autoOpenSeq)
    {
        if (!shouldOpenFromIr(snapshot))
            return;
        Control widget = (Control)viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return;
        int liveCaret = modelCaretOffset();
        if (liveCaret < 0)
            liveCaret = caret;
        boolean inLiteral = SmartContentAssistProcessor.isStringLiteralAssistContext(
            viewer, liveCaret);
        boolean memberAccess = isMemberAccessAtCaret(liveCaret);
        // REGRESSION: на obj. с ИР нельзя открывать через irOnlyManualMode
        // (computeIrOnlyProposals → mergeIrForDisplay(EMPTY)): нет штатного
        // createProposals → нет DataEvent/LinkedMode → каретка в конце ();.
        // Ctrl+Space уже шёл через EDT+merge — auto должен совпадать (memberEdtFirst).
        if (memberAccess && !inLiteral)
        {
            openCompletionAutoMemberIrPopup(snapshot, liveCaret, autoOpenSeq);
            return;
        }
        processor.enterIrOnlyManualMode(liveCaret);
        processor.onAssistSessionContextReady(viewer, liveCaret);
        processor.primeIrSnapshotForDualAssist(snapshot);
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        beginLiteralOpenTracking();
        preShowLiteralBrowserPatch(liveCaret);
        boolean shown = ContentAssistPopupSync.showPossibleCompletionsAsCommand(assistant);
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(liveCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        if (popupVisible && assistant != null && viewer != null && processor != null)
            syncLiteralPopupAfterShow(assistant, viewer, snapshot);
        // Вне литерала finishDeferredLiteralPopupSetup не вызывается — иначе setupPhase
        // блокирует requestIrPopupRefresh при смене контекста (напр. «.» после «_»).
        if (popupVisible && inLiteral)
        {
            widget.getDisplay().asyncExec(
                () -> finishDeferredLiteralPopupSetup(assistant, viewer));
        }
        else
        {
            setLiteralOpenSetupComplete(true);
            if (processor != null)
                processor.exitIrOnlyManualMode();
            if (pendingPopupRefresh)
                flushPendingPopupRefreshIfAny();
        }
    }

    /**
     * Автооткрытие на {@code obj.} с ИР: штатный EDT-список (LinkedMode) + primed ИР.
     *
     * <p><b>Не</b> вызывать {@link SmartContentAssistProcessor#enterIrOnlyManualMode} и
     * <b>не</b> {@link #syncLiteralPopupAfterShow} / flush-{@code recomputePopupList}:
     * повторный {@code createProposals} сбрасывает {@code DataEvent}. Схлопывание —
     * {@link ContentAssistPopupSync#scheduleSessionPopupSync} → in-place collapse.
     * Маршрут в логе: {@code route=memberEdtFirst}.
     */
    private void openCompletionAutoMemberIrPopup(IrBslCompletionSupport.Snapshot snapshot,
                                                 int liveCaret, int autoOpenSeq)
    {
        if (suppressPopupForDotBeforeListedWord(snapshot != null ? snapshot.proposals : null))
            return;
        processor.exitIrOnlyManualMode();
        processor.onAssistSessionContextReady(viewer, liveCaret);
        processor.primeIrSnapshotForDualAssist(snapshot);
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        beginLiteralOpenTracking();
        preShowLiteralBrowserPatch(liveCaret);
        // Штатный show → EDT createProposals регистрирует DataEvent для LinkedMode.
        boolean shown = ContentAssistPopupSync.showPossibleCompletions(assistant);
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(liveCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        setLiteralOpenSetupComplete(true);
    }


    private void clearCompletionAutoOpenState(String reason, int autoOpenSeq)
    {
        completionAutoOpenPending = false;
        completionAutoOpenCaret = -1;
        completionAutoOpenEdtOpened = false;
        completionAutoOpenIrScheduled = false;
        completionAutoOpenAwaitingLogged = false;
    }

    private void cancelCompletionAutoOpenTimers(int autoOpenSeq, String reason)
    {
        completionAutoOpenScheduleGen.incrementAndGet();
    }

    /**
     * После {@code .} словарный Job и AutoAssistListener от предыдущей буквы не должны
     * переоткрывать обычный список и сносить сессию членов.
     */
    private void cancelPendingOrdinaryAssist(String why)
    {
        if (processor != null)
            processor.releaseWordListOpenGuard(why);
        stopAutoAssistListener();
        cancelCompletionAutoOpenTimers(completionAutoOpenActiveSeq, why);
    }

    private void stopAutoAssistListener()
    {
        Object listener = Global.getField(assistant, "fAutoAssistListener"); //$NON-NLS-1$
        if (listener == null)
            return;
        Thread thread = null;
        try
        {
            Object raw = Global.getField(listener, "fThread"); //$NON-NLS-1$
            if (raw instanceof Thread t)
                thread = t;
        }
        catch (Exception ignored)
        {
        }
        Global.invokeVoid(listener, "stop"); //$NON-NLS-1$
        if (thread != null && thread.isAlive())
            thread.interrupt();
    }

    private boolean isCompletionAutoOpenCaretMatch(int caret)
    {
        return completionAutoOpenCaret >= 0 && completionAutoOpenCaret == caret;
    }

    boolean isCompletionAutoOpenAwaitingWords()
    {
        if (!completionAutoOpenPending)
            return false;
        if (completionAutoOpenEdtOpened)
            return false;
        boolean inFlight = wordsTableFetchInFlight
            && wordsTableCaret == completionAutoOpenCaret;
        boolean result = inFlight;
        if (result)
            completionAutoOpenAwaitingLogged = true;
        return result;
    }

    int peekCompletionAutoOpenActiveSeq()
    {
        return completionAutoOpenActiveSeq;
    }

    private boolean isCompletionAutoOpenAwaitingIr()
    {
        if (!completionAutoOpenPending && !completionAutoOpenIrScheduled)
            return false;
        if (wordsTableFetchInFlight && wordsTableCaret == completionAutoOpenCaret)
            return true;
        return completionAutoOpenPending && !wordsTableReady
            && wordsTableCaret == completionAutoOpenCaret;
    }

    private boolean shouldIrAutoOpenPopup(IrBslCompletionSupport.Snapshot snapshot, int caret,
                                          boolean popupVisible)
    {
        String reject = null;
        if (snapshot == null || snapshot.proposals == null || snapshot.proposals.length == 0)
            reject = "noProposals"; //$NON-NLS-1$
        else if (!snapshot.autoOpenSuggested)
            reject = "autoOpenSuggestedFalse"; //$NON-NLS-1$
        else if (popupVisible)
            reject = "popupAlreadyVisible"; //$NON-NLS-1$
        else if (manualIrAssistPending)
            reject = "manualIrAssistPending"; //$NON-NLS-1$
        else
        {
            int liveCaret = modelCaretOffset();
            if (liveCaret != caret)
                reject = "caretMismatch:" + liveCaret + "!=" + caret; //$NON-NLS-1$ //$NON-NLS-2$
        }
        if (reject != null)
        {
return false;
        }
        return true;
    }

    private static boolean shouldOpenFromIr(IrBslCompletionSupport.Snapshot snapshot)
    {
        if (snapshot == null || snapshot.proposals == null)
            return false;
        return snapshot.proposals.length > 0 && snapshot.autoOpenSuggested;
    }

    private void onStyledTextKeyDown(Event event)
    {
        if (event.type != SWT.KeyDown || !isCtrlSpaceKeyEvent(event))
            return;
        StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
        if (text == null || text.isDisposed())
            return;
        int caret = toModelOffset(text.getCaretOffset());
        boolean inLiteral = caret >= 0
            && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
if (!inLiteral)
            return;
        if (ContentAssistPopupSync.isPopupVisible(assistant))
            return;
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        if (IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) == null)
            return;
        if (caret < 0)
            return;
        tryBeginManualDualAssist(caret);
        event.doit = false;
}

    /** Снимает признак ручного вызова следующим тактом UI — после штатной команды. */
    private static void scheduleCtrlSpaceMarkerRelease(StyledText text)
    {
        Display display = text != null && !text.isDisposed() ? text.getDisplay() : Display.getCurrent();
        if (display == null || display.isDisposed())
        {
            SmartContentAssistProcessor.clearCtrlSpaceInvocation();
            return;
        }
        display.asyncExec(SmartContentAssistProcessor::clearCtrlSpaceInvocation);
    }

    static boolean isCtrlSpaceKeyEvent(Event event)
    {
        if (event == null)
            return false;
        int sm = event.stateMask;
        if ((sm & SWT.CTRL) == 0 && (sm & SWT.MOD1) == 0)
            return false;
        return event.keyCode == SWT.SPACE
            || event.character == ' '
            || event.character == '\u0000' && event.keyCode == 32;
    }

    public static ContentAssistSessionReloader forViewer(SourceViewer viewer)
    {
        return viewer != null ? INSTALLED.get(viewer) : null;
    }

    /** UI: фоновые обновления уступают не только открытому списку, но и его подготовке. */
    boolean isCompletionOpeningOrVisible()
    {
        return completionAutoOpenPending || manualIrAssistPending
            || processor != null && processor.isAssistBackgroundInFlight()
            || ContentAssistPopupSync.isPopupVisible(assistant);
    }

    /** Редактор документа фонового расчёта; не зависит от контекста текущего UI-callback. */
    static ContentAssistSessionReloader forDocument(IDocument document)
    {
        if (document == null)
            return null;
        for (ContentAssistSessionReloader reloader : INSTALLED.values())
            if (reloader.viewer.getDocument() == document)
                return reloader;
        return null;
    }

    /** Публикация ожидаемого типа и нового порядка в том редакторе, где шёл расчёт. UI-поток. */
    static void refreshContextPremiums(IDocument document)
    {
        ContentAssistSessionReloader reloader = forDocument(document);
        if (reloader == null)
            return;
        ContentAssistPopupUi.updateContextTypeLabel(reloader.viewer);
        if (!ContentAssistPopupSync.isPopupVisible(reloader.assistant))
            return;
        ContentAssistPopupSync.refreshContextPremiums(reloader.assistant, reloader.viewer,
            reloader.processor);
        ContentAssistPopupSync.refreshAdditionalInfo(reloader.assistant);
    }

    /** Сессия редактора, которому принадлежит процессор (только UI-поток). */
    static ContentAssistSessionReloader forProcessor(SmartContentAssistProcessor processor)
    {
        if (processor == null)
            return null;
        for (ContentAssistSessionReloader reloader : INSTALLED.values())
            if (reloader.processor == processor)
                return reloader;
        return null;
    }

    /**
     * Взвести ворота показа (только с UI): таймер живёт, пока идёт фоновый расчёт, и
     * забирает результат сразу, как только скелет текста правильный. Ставится в такте
     * нажатия, когда задание уходит в фон.
     */
    static void armShowGate(ITextViewer viewer)
    {
        ContentAssistSessionReloader reloader = gateHost(viewer);
        if (reloader != null)
            reloader.showGate.arm();
    }

    /**
     * Отдать показ воротам. {@code false} — у вьюера нет сессии Комфорта, вызывающий
     * показывает сам.
     */
    static boolean requestGatedShow(ITextViewer viewer, String kind, Runnable action)
    {
        ContentAssistSessionReloader reloader = gateHost(viewer);
        if (reloader == null || action == null)
            return false;
        reloader.showGate.request(kind, action);
        return true;
    }

    /**
     * Первый расчёт в экземпляре редактора, когда изоляция {@code DataEvent} ещё не
     * встала: он обязан идти на UI-потоке (иначе штатный расчёт чистит {@code DataEvent}
     * и ломает LinkedMode), но и он — только после правильного скелета текста.
     */
    static void requestGatedFirstUiOpen(ITextViewer viewer, int caret)
    {
        ContentAssistSessionReloader reloader = gateHost(viewer);
        if (reloader == null || caret < 0)
            return;
        int seq = reloader.completionAutoOpenSeq.incrementAndGet();
        reloader.showGate.request("firstUi", () -> reloader.openFirstListOnUi(caret, seq)); //$NON-NLS-1$
    }

    private static ContentAssistSessionReloader gateHost(ITextViewer viewer)
    {
        return viewer instanceof SourceViewer sv ? forViewer(sv) : null;
    }

    /** Штатный расчёт на UI: только первое открытие в редакторе, дальше всё считает фон. */
    private void openFirstListOnUi(int caret, int autoOpenSeq)
    {
        if (ContentAssistPopupSync.isPopupVisible(assistant))
            return;
        int live = modelCaretOffset();
        if (live != caret)
        {
            SmartContentAssistProcessor.uiBlockLog("show.firstUi.skip", //$NON-NLS-1$
                "caret=" + caret + " live=" + live); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        SmartContentAssistProcessor.uiBlockLog("show.firstUi", "caret=" + caret); //$NON-NLS-1$ //$NON-NLS-2$
        openCompletionAutoEdtPopup(caret, autoOpenSeq, false);
    }

    private StyledText gateWidget()
    {
        return viewer != null && viewer.getTextWidget() instanceof StyledText st && !st.isDisposed()
            ? st : null;
    }

    public static ContentAssistant getActiveAssistant()
    {
        ContentAssistant fromThread = ACTIVE_ASSISTANT.get();
        if (fromThread != null)
            return fromThread;
        ContentAssistSessionReloader reloader = getActiveReloader();
        return reloader != null ? reloader.assistant : null;
    }

    public static SourceViewer getActiveViewer()
    {
        SourceViewer fromThread = ACTIVE_VIEWER.get();
        if (fromThread != null)
            return fromThread;
        ContentAssistSessionReloader reloader = getActiveReloader();
        return reloader != null ? reloader.viewer : null;
    }

    public static SmartContentAssistProcessor getActiveProcessor()
    {
        SmartContentAssistProcessor fromThread = ACTIVE_PROCESSOR.get();
        if (fromThread != null)
            return fromThread;
        ContentAssistSessionReloader reloader = getActiveReloader();
        return reloader != null ? reloader.processor : null;
    }

    public static ContentAssistSessionReloader getActiveReloader()
    {
        ContentAssistSessionReloader fromThread = ACTIVE_RELOADER.get();
        if (fromThread != null)
            return fromThread;
        return openSessionReloader;
    }

    public BslXtextEditor getBslEditor()
    {
        return bslEditor;
    }

    public TextEditorFacade getFacade()
    {
        return facade;
    }

    public SmartContentAssistProcessor getProcessor()
    {
        return processor;
    }

    SourceViewer getViewer()
    {
        return viewer;
    }

    ContentAssistant getAssistant()
    {
        return assistant;
    }

    public IInformationControlCreator getAssistBrowserCreator()
    {
        return assistBrowserCreator;
    }

    public void rememberAssistBrowserCreator(IInformationControlCreator creator)
    {
        if (creator != null)
        {
            assistBrowserCreator = creator;
            BslCompletionSideHintResolver.rememberEditorBrowserCreator(bslEditor, creator);
        }
    }

    private void warmupAssistBrowserCreator(int caret)
    {
        if (assistBrowserCreator != null)
            return;
        IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(caret);
        if (fresh != null)
            rememberAssistBrowserCreator(fresh);
    }

    private void preShowLiteralBrowserPatch(int caret)
    {
        BslCompletionSideHintResolver.primeRspHoverCreator(viewer, caret, bslEditor);
        warmupAssistBrowserCreator(caret);
        if (assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(caret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        if (assistBrowserCreator != null)
            ContentAssistPopupSync.patchAssistBrowserCreatorOnly(assistant, viewer);
        ContentAssistPopupSync.disposeStalePlainSidePanelIfNeeded(assistant);
    }

    /**
     * Cold literal-open: полная цепочка probe/editor/global/cold bootstrap (fix10f).
     */
    public IInformationControlCreator resolveAssistBrowserCreatorForLiteral()
    {
        int caret = SmartContentAssistProcessor.resolveSessionCaret(assistant, viewer);
        if (caret < 0 && manualIrAssistCaret >= 0)
            caret = manualIrAssistCaret;
        return resolveFreshAssistBrowserCreator(caret);
    }

    /** ИмяТипаКонтекста ИР для подписи «Родитель:» в строковом литерале. */
    public String getIrAssistContextTypeLabel()
    {
        IrBslCompletionSupport.Snapshot snapshot = irCompletionSnapshot;
        if (snapshot == null || snapshot.contextType == null || snapshot.contextType.isEmpty())
            return null;
        return SmartContentAssistProcessor.localizeAssistTypeSegment(snapshot.contextType);
    }

    public boolean isWordsTableReady()
    {
        return wordsTableReady;
    }

    public int getWordsTableCaret()
    {
        return wordsTableCaret;
    }

    public int nextIrFetchGeneration()
    {
        return irFetchGeneration.incrementAndGet();
    }

    /** Новый gen только при активации другой строки списка — иначе repin/apply не отменяются зря. */
    public int beginIrFetchForDisplay(String displayKey)
    {
        if (displayKey != null && displayKey.equals(activeIrDisplayKey))
            return irFetchGeneration.get();
        activeIrDisplayKey = displayKey;
        irSideHintPublishedKey = null;
        irSelectionEpochMs = System.currentTimeMillis();
        return irFetchGeneration.incrementAndGet();
    }

    /** Смена строки без bump gen (cache hit / повторный выбор). */
    public void noteActiveIrDisplayKey(String displayKey)
    {
        if (displayKey != null && !displayKey.isEmpty())
            activeIrDisplayKey = displayKey;
    }

    public long getIrSelectionEpochMs()
    {
        return irSelectionEpochMs;
    }

    public int getIrFetchGeneration()
    {
        return irFetchGeneration.get();
    }

    public String getIrMergedHtml(String displayKey)
    {
        if (displayKey == null || displayKey.isEmpty())
            return null;
        return irMergedHtmlByDisplay.get(displayKey);
    }

    public void putIrMergedHtml(String displayKey, String mergedHtml)
    {
        if (displayKey == null || displayKey.isEmpty()
            || mergedHtml == null || mergedHtml.isEmpty())
            return;
        irMergedHtmlByDisplay.put(displayKey, mergedHtml);
    }

    public IrBslCompletionSupport.ActivationDescription getIrActivation(String stableCacheKey)
    {
        if (stableCacheKey == null || stableCacheKey.isEmpty())
            return null;
        return irActivationByKey.get(stableCacheKey);
    }

    public void putIrActivation(
        String stableCacheKey, IrBslCompletionSupport.ActivationDescription desc)
    {
        if (stableCacheKey == null || stableCacheKey.isEmpty() || desc == null)
            return;
        irActivationByKey.put(stableCacheKey, desc);
    }

    public void removeIrActivation(String stableCacheKey)
    {
        if (stableCacheKey == null || stableCacheKey.isEmpty())
            return;
        irActivationByKey.remove(stableCacheKey);
    }

    /** Один COM {@code ОписаниеТекущегоСловаАвтодополнения} на ключ за одну активацию строки. */
    public boolean tryBeginIrActivation(String stableCacheKey)
    {
        return tryBeginIrActivation(stableCacheKey, false);
    }

    /** Фоновая подготовка EDT-описания нужна и при готовом ответе ИР; не дублируем её. */
    boolean tryBeginIrActivation(String stableCacheKey, boolean allowCached)
    {
        if (stableCacheKey == null || stableCacheKey.isEmpty())
            return false;
        if (!allowCached && irActivationByKey.containsKey(stableCacheKey))
            return false;
        return pendingIrActivationKeys.add(stableCacheKey);
    }

    public void endIrActivation(String stableCacheKey)
    {
        if (stableCacheKey != null && !stableCacheKey.isEmpty())
            pendingIrActivationKeys.remove(stableCacheKey);
    }

    public boolean isIrActivationPending(String stableCacheKey)
    {
        return stableCacheKey != null && !stableCacheKey.isEmpty()
            && pendingIrActivationKeys.contains(stableCacheKey);
    }

    private void clearIrSideHintCaches()
    {
        irActivationByKey.clear();
        clearTransientIrSideHintState();
    }

    /** Сброс merged/pending без кэша активации ИР (повторный выбор строки). */
    private void clearTransientIrSideHintState()
    {
        irMergedHtmlByDisplay.clear();
        pendingIrActivationKeys.clear();
        irSideHintPublishedKey = null;
    }

    public boolean isIrSideHintPublishedForKey(String cacheKey)
    {
        return cacheKey != null && !cacheKey.isEmpty() && cacheKey.equals(irSideHintPublishedKey);
    }

    public void markIrSideHintPublished(String cacheKey)
    {
        irSideHintPublishedKey = cacheKey;
    }

    int getLiteralOpenGen()
    {
        return literalOpenGen;
    }

    /** Ожидаемое число ИР-строк в literal popup (H37 audit). */
    int getExpectedLiteralIrCount()
    {
        IrBslCompletionSupport.Snapshot snap = irCompletionSnapshot;
        if (snap != null && snap.proposals != null)
            return snap.proposals.length;
        return processor != null ? processor.resolvedIrProposalCount() : -1;
    }

    long msSinceLiteralOpen()
    {
        if (literalOpenStartedAtMs < 0)
            return -1;
        return System.currentTimeMillis() - literalOpenStartedAtMs;
    }

    boolean isLiteralBrowserPrimed()
    {
        return literalBrowserPrimed;
    }

    void setLiteralBrowserPrimed(boolean primed)
    {
        literalBrowserPrimed = primed;
    }

    boolean isLiteralFinishPinPending()
    {
        return literalFinishPinPending;
    }

    void setLiteralFinishPinPending(boolean pending)
    {
        literalFinishPinPending = pending;
    }

    /** {@code true} между show и завершением {@code finishDeferredLiteralPopupSetup} (fix10d). */
    boolean isLiteralOpenSetupPhase()
    {
        return literalOpenStartedAtMs >= 0 && !literalOpenSetupComplete;
    }

    void notifyIrMergedFullList(int mergedCount)
    {
        if (mergedCount <= 0)
            return;
        irMergeGeneration++;
        irMergeGenerationBumpPending = true;
    }

    int getIrMergeGeneration()
    {
        return irMergeGeneration;
    }

    boolean isPendingPopupRefresh()
    {
        return pendingPopupRefresh;
    }

    boolean isPendingIrPopupRefresh()
    {
        return pendingPopupRefresh && pendingPopupRefreshIsIr;
    }

    private void cancelLiteralFlushTimer()
    {
        literalFlushTimerGen.incrementAndGet();
        literalFlushTimerActive = false;
    }

    private void ensureLiteralFlushScheduledAfterGuard(long msSinceOpen)
    {
        if (literalFlushTimerActive)
            return;
        literalFlushTimerActive = true;
        logLiteralMergeTimeline("flushGuardDefer"); //$NON-NLS-1$
        int delay = (int) Math.max(1, LITERAL_OPEN_FLUSH_GUARD_MS - msSinceOpen);
        final int gen = literalFlushTimerGen.get();
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
        {
            literalFlushTimerActive = false;
            return;
        }
        display.timerExec(delay, () -> {
            if (gen != literalFlushTimerGen.get())
                return;
            literalFlushTimerActive = false;
            flushPendingPopupRefreshIfAny();
        });
    }

    static void logLiteralMergeTimeline(String phase)
    {
        logLiteralMergeTimeline(phase, -1, false);
    }

    static void logLiteralMergeTimeline(String phase, int irN, boolean duplicate)
    {
        ContentAssistSessionReloader reloader = ACTIVE_RELOADER.get();
        long ms = reloader != null ? reloader.msSinceLiteralOpen() : -1L;
        int gen = reloader != null ? reloader.getLiteralOpenGen() : -1;
        boolean pending = reloader != null && reloader.isPendingPopupRefresh();
        int mergeGen = reloader != null ? reloader.getIrMergeGeneration() : -1;
        ContentAssistDebug.debugModeLog("H40", "literalMergeTimeline", phase, //$NON-NLS-1$ //$NON-NLS-2$
            "{\"gen\":" + gen + ",\"msSinceOpen\":" + ms //$NON-NLS-1$
                + ",\"irN\":" + irN + ",\"duplicate\":" + duplicate //$NON-NLS-1$
                + ",\"pendingRefresh\":" + pending + ",\"irMergeGen\":" + mergeGen + "}"); //$NON-NLS-1$
    }

    boolean consumeIrMergeGenerationBump()
    {
        if (!irMergeGenerationBumpPending)
            return false;
        irMergeGenerationBumpPending = false;
        return true;
    }

    boolean isIrMergeGenerationBumpPending()
    {
        return irMergeGenerationBumpPending;
    }

    void setLiteralOpenSetupComplete(boolean complete)
    {
        literalOpenSetupComplete = complete;
    }

    int beginLiteralOpenTracking()
    {
        cancelLiteralFlushTimer();
        literalOpenGen++;
        literalOpenStartedAtMs = System.currentTimeMillis();
        literalBrowserPrimed = false;
        literalFinishPinPending = false;
        literalOpenSetupComplete = false;
        return literalOpenGen;
    }

    void logLiteralOpenPhase(ContentAssistant ca, int irN, String phase)
    {
        long ms = msSinceLiteralOpen();
        int tableRows = ContentAssistPopupSync.tableItemCountForAssistant(ca);
        boolean hasBrowser = ca != null
            && ContentAssistPopupSync.hasAssistBrowserSidePanel(ca);
}

    private void clearLiteralOpenState()
    {
        cancelLiteralFlushTimer();
        literalOpenStartedAtMs = -1;
        literalBrowserPrimed = false;
        literalFinishPinPending = false;
        literalOpenSetupComplete = false;
    }

    void logLiteralListState(ContentAssistant ca, int irN, String phase)
    {
        int tableRows = ContentAssistPopupSync.tableItemCountForAssistant(ca);
        boolean irResolved = processor != null && processor.isIrWordsResolvedForContext();
        boolean firstIr = ContentAssistPopupSync.firstProposalIsIr(ca);
        boolean listReady = irN > 0 && tableRows == irN && irResolved && firstIr;
}

    private void logLiteralOpenFlash(ContentAssistant ca, int irN, int tableRows,
        String recomputeReason)
    {
}

    private void reprimeLiteralSnapshot(IrBslCompletionSupport.Snapshot snapshot, SourceViewer sv)
    {
        if (snapshot == null || processor == null)
            return;
        processor.primeIrSnapshotForDualAssist(snapshot);
        if (sv != null)
        {
            IDocument doc = sv.getDocument();
            if (doc != null)
                processor.rememberIrSnapshotCache(snapshot, doc);
        }
    }

    private void syncLiteralPopupAfterShow(ContentAssistant ca, SourceViewer sv,
        IrBslCompletionSupport.Snapshot snapshot)
    {
        int irN = snapshot != null && snapshot.proposals != null ? snapshot.proposals.length : -1;
        logLiteralOpenPhase(ca, irN, "show"); //$NON-NLS-1$
        reprimeLiteralSnapshot(snapshot, sv);
        logLiteralListState(ca, irN, "afterReprime"); //$NON-NLS-1$
        auditLiteralList(ca, sv, irN, "afterReprime"); //$NON-NLS-1$
        boolean patched = ContentAssistPopupSync.patchAssistBrowserCreatorOnly(ca, sv);
        if (!patched)
            patched = ContentAssistPopupSync.patchAssistBrowserCreatorOnly(ca, sv);
        logLiteralOpenPhase(ca, irN, patched ? "patchBeforeRecompute" : "patchRetry"); //$NON-NLS-1$ //$NON-NLS-2$
        ContentAssistPopupSync.invalidateSyncSnapshot();
        int tableRows = ContentAssistPopupSync.tableItemCountForAssistant(ca);
        boolean irResolved = processor.isIrWordsResolvedForContext();
        boolean firstIr = ContentAssistPopupSync.firstProposalIsIr(ca);
        boolean snapshotReady = irN > 0 && irResolved && firstIr
            && snapshot != null && snapshot.proposals != null
            && snapshot.proposals.length == irN;
        boolean tableReady = irN > 0 && tableRows == irN;
        boolean listReady = tableReady && snapshotReady;
        if (snapshotReady && !tableReady)
        {
            logLiteralOpenFlash(ca, irN, tableRows, "snapshotReady"); //$NON-NLS-1$
            logLiteralOpenPhase(ca, irN, "skipRecompute"); //$NON-NLS-1$
        }
        else if (!listReady)
        {
            logLiteralOpenFlash(ca, irN, tableRows, "earlyRowCount"); //$NON-NLS-1$
            ContentAssistPopupSync.recomputePopupList(ca, sv, processor);
            logLiteralOpenPhase(ca, irN, "recompute"); //$NON-NLS-1$
        }
        else
        {
            logLiteralOpenFlash(ca, irN, tableRows, "listReady"); //$NON-NLS-1$
            logLiteralOpenPhase(ca, irN, "skipRecompute"); //$NON-NLS-1$
        }
        tableRows = ContentAssistPopupSync.tableItemCountForAssistant(ca);
        logLiteralListState(ca, irN, "afterList"); //$NON-NLS-1$
        auditLiteralList(ca, sv, irN, "afterList"); //$NON-NLS-1$
        if (tableRows == 0 && irN > 0)
        {
            auditLiteralList(ca, sv, irN, "recoveryBefore"); //$NON-NLS-1$
            scheduleEmptyListRecovery(ca, sv, snapshot, irN);
        }
    }

    private void auditLiteralList(ContentAssistant ca, SourceViewer sv, int irN, String phase)
    {
        ContentAssistPopupSync.auditLiteralPopupList(ca, sv, processor, facade, irN, phase);
    }

    private void scheduleEmptyListRecovery(ContentAssistant ca, SourceViewer sv,
        IrBslCompletionSupport.Snapshot snapshot, int irN)
    {
        Control widget = viewer != null ? (Control) viewer.getTextWidget() : null;
        if (widget == null || widget.isDisposed())
            return;
        Display display = widget.getDisplay();
        if (display == null || display.isDisposed())
            return;
        final int gen = literalOpenGen;
        display.asyncExec(() -> {
            if (gen != literalOpenGen || ca == null || sv == null || processor == null)
                return;
            if (!ContentAssistPopupSync.isPopupVisible(ca))
                return;
            if (ContentAssistPopupSync.tableItemCountForAssistant(ca) > 0)
                return;
            reprimeLiteralSnapshot(snapshot, sv);
            ContentAssistPopupSync.invalidateSyncSnapshot();
            ContentAssistPopupSync.recomputePopupList(ca, sv, processor);
            auditLiteralList(ca, sv, irN, "recoveryAfter"); //$NON-NLS-1$
});
    }

    public void clearIrSideHintPublishedKey()
    {
        irSideHintPublishedKey = null;
    }

    /** Отменяет отложенные repin предыдущего элемента. */
    public int nextRepinScheduleId()
    {
        return repinScheduleId.incrementAndGet();
    }

    public boolean isCurrentRepinSchedule(int scheduleId)
    {
        return scheduleId == repinScheduleId.get();
    }

    public boolean isIrAssistCommandOpen()
    {
        return irAssistCommandOpen;
    }

    public void runWhenWordsTableReady(Runnable task)
    {
        if (task == null)
            return;
        if (wordsTableReady)
        {
            task.run();
            return;
        }
        synchronized (pendingAfterWordsTable)
        {
            pendingAfterWordsTable.add(task);
        }
    }

    private boolean isWordsTableFetchInFlightForCaret(int caret)
    {
        return wordsTableFetchInFlight && caret >= 0 && caret == wordsTableCaret;
    }

    boolean isWordsTableFetchInFlightForContext(int caret)
    {
        return isWordsTableFetchInFlightForCaret(caret);
    }

    private boolean isMemberAccessAtCaret(int caret)
    {
        if (caret < 0 || viewer == null)
            return false;
        if (SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret))
            return false;
        IDocument doc = viewer.getDocument();
        return doc != null
            && SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0;
    }

    private void openMemberAssistRecoveryPopup(int caret)
    {
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        boolean shown = ContentAssistPopupSync.showPossibleCompletions(assistant);
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistant != null && viewer != null && processor != null)
            ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor);
}

    private void clearManualIrAssistState()
    {
        manualIrAssistPending = false;
        manualIrAssistCaret = -1;
        manualDualPopupOpened = false;
        manualDualAssistOpening = false;
        irWordsResolvedForCaret = -1;
        clearLiteralOpenState();
    }

    private boolean isManualIrAssistAwaitingWords()
    {
        if (!manualIrAssistPending)
            return false;
        if (wordsTableFetchInFlight || !wordsTableReady
            || wordsTableCaret != manualIrAssistCaret)
            return true;
        if (processor != null && processor.isIrOnlyManualMode())
            return true;
        if (manualDualPopupOpened && ContentAssistPopupSync.isPopupVisible(assistant))
            return true;
        return false;
    }

    private void beginManualDualAssist(int caret)
    {
        tryBeginManualDualAssist(caret);
    }

    public void tryBeginManualDualAssist(int caret)
    {
        if (manualDualAssistOpening)
        {
            logAssistOpen("manual.skip", "{\"reason\":\"reentry\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (caret < 0)
        {
            logAssistOpen("manual.skip", "{\"reason\":\"caret\"}"); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
            logAssistOpen("manual.skip", "{\"reason\":\"filtersOff\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (ContentAssistPopupSync.isPopupVisible(assistant))
        {
            logAssistOpen("manual.skip", "{\"reason\":\"popupVisible\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        IRSession session = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer);
        if (session == null)
        {
            logAssistOpen("manual.skip", "{\"reason\":\"noIrSession\",\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        manualIrAssistCaret = caret;
        manualIrAssistPending = true;
        manualDualPopupOpened = false;
        irWordsResolvedForCaret = -1;
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        warmupAssistBrowserCreator(caret);
        boolean irCachedForCaret = wordsTableReady && wordsTableCaret == caret
            && irCompletionSnapshot != null;
        if (irCachedForCaret)
        {
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            processor.onAssistSessionContextReady(viewer, caret);
            processor.primeIrSnapshotForDualAssist(irCompletionSnapshot);
            if (doc != null)
                processor.rememberIrSnapshotCache(irCompletionSnapshot, doc);
        }
        if (!isWordsTableFetchInFlightForCaret(caret) && !irCachedForCaret)
            scheduleWordsTablePreparation(caret);
        boolean literal = SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
        if (!irCachedForCaret)
        {
            logAssistOpen("manual.defer", "{\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"literal\":" + literal //$NON-NLS-1$
                + ",\"fetchInFlight\":" + isWordsTableFetchInFlightForCaret(caret) + "}"); //$NON-NLS-1$ //$NON-NLS-2$
            IrCompletionDebug.log("manualDualAssist defer caret=" + caret); //$NON-NLS-1$
            return;
        }
        manualDualAssistOpening = true;
        try
        {
            processor.enterIrOnlyManualMode(caret);
            logAssistOpen("manual.open", "{\"caret\":" + caret + ",\"literal\":" + literal + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            openManualDualAssistPopupOnce(caret);
        }
        finally
        {
            manualDualAssistOpening = false;
        }
        IrCompletionDebug.log("manualDualAssist caret=" + caret); //$NON-NLS-1$
    }

    boolean isManualDualAssistOpening()
    {
        return manualDualAssistOpening;
    }

    /** @deprecated use {@link #tryBeginManualDualAssist} */
    public void tryBeginManualIrAssist(int caret)
    {
        tryBeginManualDualAssist(caret);
    }

    boolean isManualIrAssistPending()
    {
        return manualIrAssistPending;
    }

    boolean irConnectedForAssist()
    {
        return IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) != null;
    }

    int widgetSelectionLength()
    {
        StyledText st = viewer.getTextWidget() instanceof StyledText s ? s : null;
        return st != null && !st.isDisposed() ? st.getSelectionCount() : -1;
    }

    /** Выделение фрагмента + подключённый ИР + replaceListFilters → режим «только ИР». */
    boolean isSelectionIrOnlyContext()
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return false;
        // Отсутствие выделения исключает режим без дорогого поиска подключения ИР.
        if (widgetSelectionLength() <= 0)
            return false;
        return irConnectedForAssist();
    }

    private IrBslCompletionSupport.Snapshot buildSnapshotFromRaw(
        int caret, IrBslCompletionSupport.Snapshot raw)
    {
        if (raw != null)
            return new IrBslCompletionSupport.Snapshot(
                caret, raw.contextType, raw.proposals, raw.wordsTransferred, raw.wordsDisplayed,
                raw.autoOpenSuggested);
        return new IrBslCompletionSupport.Snapshot(
            caret, "", new org.eclipse.jface.text.contentassist.ICompletionProposal[0], 0, 0, false); //$NON-NLS-1$
    }

    private void openManualDualAssistPopupOnce(int expectedCaret)
    {
        if (manualDualPopupOpened)
            return;
        Control widget = (Control) viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return;
        int liveCaret = modelCaretOffset();
        if (liveCaret >= 0 && expectedCaret >= 0 && liveCaret != expectedCaret)
        {
return;
        }
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        beginLiteralOpenTracking();
        IrBslCompletionSupport.Snapshot snap = irCompletionSnapshot;
        int irN = snap != null && snap.proposals != null ? snap.proposals.length : -1;
        preShowLiteralBrowserPatch(expectedCaret);
        // До show: вложенный compute не должен снова зайти в tryBegin и сбросить флаг.
        manualDualPopupOpened = true;
        boolean shown = ContentAssistPopupSync.showPossibleCompletionsAsCommand(assistant);
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistBrowserCreator == null)
        {
            int probeCaret = liveCaret >= 0 ? liveCaret : expectedCaret;
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(probeCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        if (popupVisible)
        {
            syncLiteralPopupAfterShow(assistant, viewer, snap);
            widget.getDisplay().asyncExec(() -> finishDeferredLiteralPopupSetup(assistant, viewer));
        }
}

    private boolean isManualCaretMatch(int snapshotCaret)
    {
        if (manualIrAssistCaret < 0)
            return false;
        if (snapshotCaret == manualIrAssistCaret)
            return true;
        return modelCaretOffset() == manualIrAssistCaret;
    }

    private void openDeferredIrAssistPopup(IrBslCompletionSupport.Snapshot snapshot,
        int snapshotCaret)
    {
        Control widget = (Control) viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return;
        int liveCaret = modelCaretOffset();
        if (liveCaret < 0)
            liveCaret = snapshotCaret;
        processor.enterIrOnlyManualMode(liveCaret);
        processor.onAssistSessionContextReady(viewer, liveCaret);
        processor.primeIrSnapshotForDualAssist(snapshot);
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        int irN = snapshot.proposals != null ? snapshot.proposals.length : 0;
        beginLiteralOpenTracking();
        preShowLiteralBrowserPatch(liveCaret);
        boolean shown = ContentAssistPopupSync.showPossibleCompletionsAsCommand(assistant);
        boolean popupVisible = shown && ContentAssistPopupSync.isPopupVisible(assistant);
        if (popupVisible && assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(liveCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        if (popupVisible)
            manualDualPopupOpened = true;
        if (popupVisible && assistant != null && viewer != null && processor != null)
            syncLiteralPopupAfterShow(assistant, viewer, snapshot);
widget.getDisplay().asyncExec(() -> {
            if (assistant == null || viewer == null || processor == null)
                return;
            boolean stillVisible = ContentAssistPopupSync.isPopupVisible(assistant);
if (stillVisible)
            {
                finishDeferredLiteralPopupSetup(assistant, viewer);
            }
        });
    }

    /**
     * EDT уже показал popup до deferred open — adopt без повторного showPossibleCompletions (fix10j).
     */
    private void adoptEarlyVisibleLiteralPopup(IrBslCompletionSupport.Snapshot snapshot,
        int snapshotCaret)
    {
        Control widget = (Control) viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return;
        int liveCaret = modelCaretOffset();
        if (liveCaret < 0)
            liveCaret = snapshotCaret;
        boolean pendingBefore = manualIrAssistPending;
        boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
        int irN = snapshot.proposals != null ? snapshot.proposals.length : 0;
processor.enterIrOnlyManualMode(liveCaret);
        processor.primeIrSnapshotForDualAssist(snapshot);
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        beginLiteralOpenTracking();
        preShowLiteralBrowserPatch(liveCaret);
        if (assistBrowserCreator == null)
        {
            IInformationControlCreator fresh = resolveFreshAssistBrowserCreator(liveCaret);
            if (fresh != null)
                rememberAssistBrowserCreator(fresh);
        }
        manualDualPopupOpened = true;
        syncLiteralPopupAfterShow(assistant, viewer, snapshot);
        processor.applyIrCompletion(snapshot, true);
        widget.getDisplay().asyncExec(() -> {
            if (assistant == null || viewer == null || processor == null)
                return;
            boolean stillVisible = ContentAssistPopupSync.isPopupVisible(assistant);
if (stillVisible)
                finishDeferredLiteralPopupSetup(assistant, viewer);
        });
    }

    /** Активация первой строки и pin side hint после deferred / manual open. */
    private void finishDeferredLiteralPopupSetup(ContentAssistant assistant, SourceViewer viewer)
    {
        if (assistant == null || viewer == null || processor == null)
            return;
        if (!ContentAssistPopupSync.isPopupVisible(assistant))
        {
            setLiteralOpenSetupComplete(true);
            return;
        }
        IrBslCompletionSupport.Snapshot snap = irCompletionSnapshot;
        int irN = snap != null && snap.proposals != null ? snap.proposals.length : -1;
        setLiteralFinishPinPending(true);
        boolean browserMigrateAttempted = false;
        try
        {
            boolean hasBrowser = ContentAssistPopupSync.forceLiteralSidePanelBrowserReady(
                assistant, viewer);
            browserMigrateAttempted = true;
            setLiteralBrowserPrimed(hasBrowser);
            boolean pinOk = ContentAssistPopupSync.pinIrSideHintForCurrentSelection(
                assistant, viewer);
            if (!pinOk && !ContentAssistPopupSync.hasAssistBrowserSidePanel(assistant))
                ContentAssistPopupSync.scheduleLiteralPinFallback(assistant, viewer);
            logLiteralOpenPhase(assistant, irN, "pinSideHint"); //$NON-NLS-1$
            ContentAssistPopupSync.syncLiteralRowSelectionWithoutPlainSelected(
                assistant, viewer);
            logLiteralOpenPhase(assistant, irN, "rowActivation"); //$NON-NLS-1$
            ContentAssistPopupSync.scheduleFilterBarSetup(assistant, viewer, processor);
            logLiteralOpenPhase(assistant, irN, "filterBar"); //$NON-NLS-1$
        }
        finally
        {
            setLiteralFinishPinPending(false);
        }
        logLiteralOpenPhase(assistant, irN, "finishDone"); //$NON-NLS-1$
        auditLiteralList(assistant, viewer, irN, "finishDone"); //$NON-NLS-1$
        logLiteralMergeTimeline("finishDone"); //$NON-NLS-1$
        manualIrAssistPending = false;
        processor.exitIrOnlyManualMode();
        setLiteralOpenSetupComplete(true);
        if (pendingPopupRefresh)
            flushPendingPopupRefreshIfAny();
        else if (ContentAssistPopupSync.isPopupVisible(assistant))
            ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor);
        if (browserMigrateAttempted
            && !ContentAssistPopupSync.hasAssistBrowserSidePanel(assistant))
            ContentAssistPopupSync.finishLiteralBrowserVisualRefresh(assistant, viewer);
    }

    private IInformationControlCreator resolveFreshAssistBrowserCreator(int literalCaret)
    {
        BslCompletionSideHintResolver.primeRspHoverCreator(viewer, literalCaret, bslEditor);
        IInformationControlCreator fresh =
            assistBrowserCreator != null ? assistBrowserCreator : null;
        if (fresh == null)
            fresh = BslCompletionSideHintResolver.getEditorBrowserCreator(bslEditor);
        if (fresh == null)
            fresh = BslCompletionSideHintResolver.resolveAssistBrowserCreator(viewer);
        if (fresh == null)
            fresh = BslCompletionSideHintResolver.resolveAssistBrowserCreatorFromEditor(bslEditor);
        // probeDelegateBrowserCreator убран: он гонял computeCompletionProposals (полный
        // расчёт списка автодополнения) на UI-потоке только ради IInformationControlCreator.
        if (fresh == null)
            fresh = BslCompletionSideHintResolver
                .resolveAssistBrowserCreatorCold(bslEditor, viewer, processor).creator;
        if (fresh == null)
            fresh = BslCompletionSideHintResolver.resolveAssistBrowserCreator();
        return fresh;
    }

    private void scheduleWordsTablePreparation(int caret)
    {
        scheduleWordsTablePreparation(caret, false);
    }

    private boolean scheduleWordsTablePreparation(int caret, boolean autoInvoke)
    {
        if (facade == null || caret < 0)
            return false;
        IRSession session = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer);
        if (session == null)
        {
            logAssistOpen("wordsTable.schedule", "{\"caret\":" + caret + ",\"ok\":false,\"reason\":\"noIr\"}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return false;
        }
        if (isWordsTableFetchInFlightForCaret(caret))
        {
            logAssistOpen("wordsTable.schedule", "{\"caret\":" + caret + ",\"ok\":false,\"reason\":\"inFlight\"}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return false;
        }
        irWordsRequestStartedAtMs = System.currentTimeMillis();
        wordsTableReady = false;
        wordsTableCaret = caret;
        wordsTableFetchInFlight = true;
        irSnapshotAppliedCaret = -1;
        irSnapshotAppliedIrCount = -1;
        clearTransientIrSideHintState();
        irCompletionSnapshot = null;
        boolean closePrevious = irAssistCommandOpen;
        final int fetchDiagSeq = ++wordsTableFetchDiagSeq;
int syncCaretOffset = autoInvoke
            ? caret : IrBslCompletionSupport.SYNC_USE_EDITOR_SELECTION;
        IrBslCompletionSupport.prepareAssistContextAsync(session, facade, syncCaretOffset, autoInvoke,
            closePrevious, raw -> onWordsTablePrepared(caret, raw, fetchDiagSeq));
        logAssistOpen("wordsTable.schedule", "{\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + ",\"ok\":true,\"autoInvoke\":" + autoInvoke + "}"); //$NON-NLS-1$ //$NON-NLS-2$
        return true;
    }

    private void onWordsTablePrepared(int caret, IrBslCompletionSupport.Snapshot raw, int fetchDiagSeq)
    {
        boolean staleFetch = fetchDiagSeq < wordsTableFetchDiagSeq;
        if (staleFetch)
        {
runPendingAfterWordsTable();
            return;
        }
        wordsTableFetchInFlight = false;
        wordsTableReady = true;
        wordsTableCaret = caret;
        irWordsResolvedForCaret = caret;
        IrBslCompletionSupport.Snapshot snapshot = buildSnapshotFromRaw(caret, raw);
        int irCount = snapshot.proposals != null ? snapshot.proposals.length : 0;
        logAssistOpen("wordsTable", "{\"caret\":" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + ",\"irN\":" + irCount //$NON-NLS-1$
            + ",\"autoOpenSuggested\":" + (snapshot != null && snapshot.autoOpenSuggested) //$NON-NLS-1$
            + ",\"irPending\":" + manualIrAssistPending //$NON-NLS-1$
            + ",\"autoOpenPending\":" + completionAutoOpenPending //$NON-NLS-1$
            + ",\"popup\":" + ContentAssistPopupSync.isPopupVisible(assistant) + "}"); //$NON-NLS-1$ //$NON-NLS-2$
        int prevAppliedN = irSnapshotAppliedIrCount;
        int procIrN = processor.diagIrProposalCount();
        int procFullN = processor.diagFullListCacheCount();
        boolean popupNow = ContentAssistPopupSync.isPopupVisible(assistant);
        boolean wouldDowngradeApplied = prevAppliedN >= 0 && irCount < prevAppliedN;
        boolean wouldDowngradeProc = procIrN > irCount && processor.isIrWordsResolvedForContext();
        long sinceRequestMs = irWordsRequestStartedAtMs > 0
            ? System.currentTimeMillis() - irWordsRequestStartedAtMs : -1;
boolean duplicateSnapshot = irSnapshotAppliedCaret == caret
            && irSnapshotAppliedIrCount == irCount
            && processor.isIrWordsResolvedForContext();
        if (duplicateSnapshot)
        {
            logLiteralMergeTimeline("wordsTableDuplicate", irCount, true); //$NON-NLS-1$
runPendingAfterWordsTable();
            return;
        }
        logLiteralMergeTimeline("wordsTable", irCount, false); //$NON-NLS-1$
        processor.onAssistSessionContextReady(viewer, caret);
        if (raw != null)
        {
            irAssistCommandOpen = true;
            irCompletionSnapshot = snapshot;
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            processor.rememberIrSnapshotCache(irCompletionSnapshot, doc);
            IrCompletionDebug.log("assist snapshot caret=" + caret //$NON-NLS-1$
                + " ir=" + raw.proposals.length); //$NON-NLS-1$
        }
        else
        {
            // raw == null: ИР вернула autoOpenSuggested=false — это мягкий отказ строгого
            // гейта автооткрытия, а НЕ «в этом контексте у ИР нет слов». Такой результат
            // нельзя кэшировать как разрешённый контекст: следующий ручной Ctrl+Space
            // увидел бы cache hit с 0 слов и открыл пустой список вместо полного набора ИР.
            // Сбрасываем готовность таблицы слов — любой следующий вызов перезапросит ИР.
            wordsTableReady = false;
            wordsTableCaret = -1;
            irWordsResolvedForCaret = -1;
            irCompletionSnapshot = null;
            IrCompletionDebug.log("assist snapshot caret=" + caret + " ir=0 (не кэшируем)"); //$NON-NLS-1$ //$NON-NLS-2$
        }
        BslSideHintDebug.log("wordsTable ready caret=" + caret); //$NON-NLS-1$
        boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
        if (shouldIrAutoOpenPopup(snapshot, caret, popupVisible))
        {
            int autoOpenSeq = completionAutoOpenActiveSeq;
openCompletionAutoIrPopup(snapshot, caret, autoOpenSeq);
            clearCompletionAutoOpenState("irAutoOpen", autoOpenSeq); //$NON-NLS-1$
            ContentAssistDebug.logAutoOpenDecision("irAutoOpen", caret, irCount); //$NON-NLS-1$
            irSnapshotAppliedCaret = caret;
            irSnapshotAppliedIrCount = irCount;
            runPendingAfterWordsTable();
            return;
        }
if (isCompletionAutoOpenCaretMatch(caret)
            && (completionAutoOpenPending || completionAutoOpenEdtOpened
                || completionAutoOpenIrScheduled))
        {
            int autoOpenSeq = completionAutoOpenActiveSeq;
            boolean irGate = shouldOpenFromIr(snapshot);
            boolean edtOpened = completionAutoOpenEdtOpened;
            String decision;
            if (!irGate && !edtOpened)
            {
                decision = "clearBothFail"; //$NON-NLS-1$
                IDocument liveDoc = viewer != null ? viewer.getDocument() : null;
                String filter = liveDoc != null && caret >= 0
                    ? SmartContentAssistProcessor.computeIdentifierFilter(liveDoc, caret)
                    : ""; //$NON-NLS-1$
                if (!popupVisible && !filter.isEmpty()
                    && cachedListOnlyForAutoOpen(viewer, caret))
                    showGate.request("autoOpenIr", () -> { //$NON-NLS-1$
                        if (!ContentAssistPopupSync.isPopupVisible(assistant))
                            openCompletionAutoEdtPopup(caret, autoOpenSeq, true);
                    });
                clearCompletionAutoOpenState(decision, autoOpenSeq);
            }
            else if (edtOpened && popupVisible)
            {
                decision = "edtMerge"; //$NON-NLS-1$
                processor.applyIrCompletion(snapshot);
                if (assistant != null && viewer != null)
                    ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor);
                clearCompletionAutoOpenState(decision, autoOpenSeq);
                setLiteralOpenSetupComplete(true);
            }
            else if (irGate && popupVisible)
            {
                decision = "irMerge"; //$NON-NLS-1$
                processor.applyIrCompletion(snapshot);
                if (assistant != null && viewer != null)
                    ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor);
                clearCompletionAutoOpenState(decision, autoOpenSeq);
                setLiteralOpenSetupComplete(true);
            }
            else
            {
                decision = "noop"; //$NON-NLS-1$
                clearCompletionAutoOpenState(decision, autoOpenSeq);
            }
            ContentAssistDebug.logAutoOpenDecision(decision, caret, irCount);
            irSnapshotAppliedCaret = caret;
            irSnapshotAppliedIrCount = irCount;
            runPendingAfterWordsTable();
            return;
        }
        if (shouldOpenFromIr(snapshot) && !popupVisible && !manualIrAssistPending)
        {
            ContentAssistDebug.agentLog("H78", "onWordsTablePrepared", "autoOpenSkipped", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                "{\"caret\":" + caret //$NON-NLS-1$
                    + ",\"autoOpenSuggested\":" + snapshot.autoOpenSuggested //$NON-NLS-1$
                    + ",\"irN\":" + irCount + "}"); //$NON-NLS-1$ //$NON-NLS-2$
        }
        if (manualIrAssistPending && isManualCaretMatch(caret))
        {
            if (popupVisible)
            {
adoptEarlyVisibleLiteralPopup(snapshot, caret);
            }
            else
            {
openDeferredIrAssistPopup(snapshot, caret);
            }
        }
        else if (popupVisible)
        {
manualIrAssistPending = false;
            processor.applyIrCompletion(snapshot);
        }
        else
        {
processor.applyIrCompletion(snapshot);
            if (irCount > 0 && isMemberAccessAtCaret(caret) && !manualIrAssistPending)
                openMemberAssistRecoveryPopup(caret);
        }
        irSnapshotAppliedCaret = caret;
        irSnapshotAppliedIrCount = irCount;
        runPendingAfterWordsTable();
    }

    private void runPendingAfterWordsTable()
    {
        List<Runnable> pending;
        synchronized (pendingAfterWordsTable)
        {
            pending = new ArrayList<>(pendingAfterWordsTable);
            pendingAfterWordsTable.clear();
        }
        for (Runnable task : pending)
            task.run();
    }

    /** Повторная загрузка списка после reconcile (member-access после точки). */
    public static void refreshPopupIfOpen()
    {
        requestPopupRefresh(false, -1);
    }

    /**
     * То же с явной кареткой — для вызова из события документа: каретка виджета там ещё
     * стоит до вставленного текста (лог 15.10.2026 09:49:45 — после повторной «.» список
     * членов пересобран по каретке перед точкой с фильтром «схемаМоя»: «нет вариантов»).
     */
    public static void refreshPopupIfOpen(int caret)
    {
        requestPopupRefresh(false, caret);
    }

    /**
     * Открывает окно списка, посчитанного в фоне уже после того, как расчёт вернул пусто.
     *
     * <p>{@link #refreshPopupIfOpen} тут бессилен: он выходит на {@code !isPopupVisible}, а до
     * этого не находит сессию — {@code ACTIVE_*} это {@link ThreadLocal} на время расчёта.
     * Сессия достаётся по вьюеру из {@code INSTALLED}.
     *
     * <p>Открытие безусловное, как Ctrl+Space, поэтому вызывающий обязан открывать не более
     * одного раза на контекст: показ запускает новый расчёт, и при его неудаче получился бы
     * цикл.
     */
    public static boolean openPopupForBackgroundList(ITextViewer viewer)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return false;
        if (!(viewer instanceof SourceViewer sv))
            return false;
        ContentAssistSessionReloader reloader = forViewer(sv);
        ContentAssistant ca = reloader != null ? reloader.assistant : null;
        if (ca == null || ContentAssistPopupSync.isPopupVisible(ca))
            return false;
        if (Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get())
            || Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get()))
            return false;
        StyledText widget = sv.getTextWidget();
        if (widget == null || widget.isDisposed() || !widget.isFocusControl())
            return false;
        int caret = SmartContentAssistProcessor.resolveWidgetCaret(sv);
        IDocument doc = sv.getDocument();
        if (doc != null && caret >= 0
            && SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return false;
        if (!reloader.allowsContextWordAutoOpen(caret))
            return false;
        boolean ok = ContentAssistPopupSync.showPossibleCompletions(ca, true);
        return ok;
    }

    /**
     * Как {@link #openPopupForBackgroundList}, но для member-access: список уже в кэше
     * после фонового захвата членов. Обычный {@code showPossibleCompletions} здесь
     * нельзя — после точки штатный compute часто пустой и замыкает цикл reopen.
     */
    public static boolean openPopupForBackgroundMemberList(ITextViewer viewer)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
            return false;
        }
        if (!(viewer instanceof SourceViewer sv))
        {
            SmartContentAssistProcessor.uiBlockLog("openPopup.memberBg", "ok=false why=viewerType type=" //$NON-NLS-1$ //$NON-NLS-2$
                + (viewer == null ? null : viewer.getClass().getName()));
            return false;
        }
        ContentAssistSessionReloader reloader = forViewer(sv);
        ContentAssistant ca = reloader != null ? reloader.assistant : null;
        if (ca == null || ContentAssistPopupSync.isPopupVisible(ca))
        {
            SmartContentAssistProcessor.uiBlockLog("openPopup.memberBg", "ok=false why=visibleOrNoCa"); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        if (Boolean.TRUE.equals(SmartCompletionProposal.PROPOSAL_APPLY_IN_PROGRESS.get())
            || Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get()))
        {
            return false;
        }
        StyledText widget = sv.getTextWidget();
        if (widget == null || widget.isDisposed() || !widget.isFocusControl())
        {
            SmartContentAssistProcessor.uiBlockLog("openPopup.memberBg", "ok=false why=focus"); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        int caret = SmartContentAssistProcessor.resolveWidgetCaret(sv);
        if (!reloader.allowsContextWordAutoOpen(caret))
            return false;
        boolean ok = ContentAssistPopupSync.showPossibleCompletions(ca, true);
        SmartContentAssistProcessor.uiBlockLog("openPopup.memberBg", "ok=" + ok); //$NON-NLS-1$ //$NON-NLS-2$
        return ok;
    }

    /** Обновление popup после прихода слов ИР (сразу или в очередь при recompute). */
    public static void requestIrPopupRefresh()
    {
        requestPopupRefresh(true, -1);
    }

    private static boolean shouldDeferLiteralMergeUntilBrowser(ContentAssistant ca,
        SourceViewer viewer)
    {
        if (ca == null || viewer == null)
            return false;
        int caret = SmartContentAssistProcessor.resolveSessionCaret(ca, viewer);
        if (!SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret))
            return false;
        return !ContentAssistPopupSync.hasAssistBrowserSidePanel(ca);
    }

    static void flushPendingPopupRefreshIfAny()
    {
        ContentAssistSessionReloader reloader = ACTIVE_RELOADER.get();
        if (reloader == null || !reloader.pendingPopupRefresh)
            return;
        SmartContentAssistProcessor processor = ACTIVE_PROCESSOR.get();
        if (reloader.pendingPopupRefreshIsIr)
        {
            long ms = reloader.msSinceLiteralOpen();
            if (ms >= 0 && ms < LITERAL_OPEN_FLUSH_GUARD_MS)
            {
                reloader.ensureLiteralFlushScheduledAfterGuard(ms);
                return;
            }
        }
        reloader.literalFlushTimerActive = false;
        boolean wasIr = reloader.pendingPopupRefreshIsIr;
        reloader.pendingPopupRefresh = false;
        reloader.pendingPopupRefreshIsIr = false;
        ContentAssistant ca = ACTIVE_ASSISTANT.get();
        SourceViewer viewer = ACTIVE_VIEWER.get();
        if (ca == null || viewer == null || processor == null)
            return;
        if (wasIr && !processor.shouldRefreshIrPopup())
            return;
        if (!ContentAssistPopupSync.isPopupVisible(ca))
            return;
        if (ContentAssistPopupSync.isRecomputeInProgress())
        {
            reloader.pendingPopupRefresh = true;
            reloader.pendingPopupRefreshIsIr = wasIr;
            return;
        }
        if (wasIr)
        {
            logLiteralMergeTimeline("flush"); //$NON-NLS-1$
            IrCompletionDebug.logIrPopupRefresh("flush"); //$NON-NLS-1$
            ContentAssistPopupSync.invalidateSyncSnapshot();
        }
        ContentAssistPopupSync.recomputePopupList(ca, viewer, processor);
    }

    /** @param caretOverride {@code >= 0} — явная каретка, иначе каретка виджета */
    private static void requestPopupRefresh(boolean irOnly, int caretOverride)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        // После фонового расчёта UI-callback уже вне ThreadLocal-контекста compute.
        ContentAssistSessionReloader reloader = getActiveReloader();
        ContentAssistant ca = reloader != null ? reloader.assistant : null;
        SourceViewer viewer = reloader != null ? reloader.viewer : null;
        SmartContentAssistProcessor processor = reloader != null ? reloader.processor : null;
        if (ca == null || viewer == null || processor == null || reloader == null)
            return;
        if (irOnly && !processor.shouldRefreshIrPopup())
        {
return;
        }
        if (irOnly && (reloader.isLiteralOpenSetupPhase()
            || reloader.isManualIrAssistPending()
            || shouldDeferLiteralMergeUntilBrowser(ca, viewer)))
        {
            reloader.pendingPopupRefresh = true;
            reloader.pendingPopupRefreshIsIr = true;
            logLiteralMergeTimeline("queuedSetup"); //$NON-NLS-1$
            IrCompletionDebug.logIrPopupRefresh("queuedSetup"); //$NON-NLS-1$
            return;
        }
        if (!ContentAssistPopupSync.isPopupVisible(ca))
        {
            if (irOnly)
                logLiteralMergeTimeline("skipNotVisible"); //$NON-NLS-1$
return;
        }
        if (ContentAssistPopupSync.isRecomputeInProgress())
        {
            reloader.pendingPopupRefresh = true;
            reloader.pendingPopupRefreshIsIr = irOnly;
            if (irOnly)
            {
                logLiteralMergeTimeline("queued"); //$NON-NLS-1$
                IrCompletionDebug.logIrPopupRefresh("queued"); //$NON-NLS-1$
            }
            return;
        }
        if (irOnly)
        {
            logLiteralMergeTimeline("now"); //$NON-NLS-1$
            IrCompletionDebug.logIrPopupRefresh("now"); //$NON-NLS-1$
            ContentAssistPopupSync.invalidateSyncSnapshot();
        }
        ContentAssistPopupSync.recomputePopupList(ca, viewer, processor, caretOverride);
    }

    public static void scheduleFilterToggleUiSync()
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return;
        ContentAssistant ca = ACTIVE_ASSISTANT.get();
        SourceViewer viewer = ACTIVE_VIEWER.get();
        if (ca == null)
            return;
        Control c = null;
        try
        {
            Object popup = ContentAssistPopupSync.getPopupObject(ca);
            if (popup != null)
            {
                org.eclipse.swt.widgets.Shell shell =
                    ContentAssistPopupSync.getProposalShell(popup);
                if (shell != null && !shell.isDisposed())
                    c = shell;
            }
        }
        catch (Exception ignored) {}

        if (c == null)
            c = org.eclipse.ui.PlatformUI.getWorkbench().getDisplay().getActiveShell();
        if (c == null || c.isDisposed())
            return;
        SmartContentAssistProcessor processor = ACTIVE_PROCESSOR.get();
        c.getDisplay().asyncExec(() -> {
            ContentAssistPopupUi.syncFilterToggle(ca, viewer);
            if (ca != null && viewer != null && processor != null
                && ContentAssistPopupSync.isPopupVisible(ca))
            {
                ContentAssistPopupSync.beginRecomputeTrigger("toggle"); //$NON-NLS-1$
                ContentAssistPopupSync.recomputePopupList(ca, viewer, processor);
            }
        });
    }

    /** literal repeat Ctrl+Space: compute без delegate (EDT nextMode). */
    public static boolean consumeLiteralRepeatFromCommand()
    {
        boolean hadFlag = Boolean.TRUE.equals(LITERAL_REPEAT_FROM_COMMAND.get());
        SmartContentAssistProcessor processor = ACTIVE_PROCESSOR.get();
if (!hadFlag)
            return false;
        LITERAL_REPEAT_FROM_COMMAND.remove();
        return true;
    }

    private static void installContentAssistCommandListener()
    {
        if (contentAssistCommandListenerRefs.getAndIncrement() > 0)
            return;
        try
        {
            ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commandService == null)
                return;
            contentAssistCommandListener = new IExecutionListener() {
                @Override
                public void preExecute(String commandId, ExecutionEvent event)
                {
                    if (!CONTENT_ASSIST_PROPOSALS_COMMAND.equals(commandId))
                        return;
                    SmartContentAssistProcessor.markCtrlSpaceInvocation();
                    for (ContentAssistSessionReloader reloader : new java.util.ArrayList<>(INSTALLED.values()))
                    {
                        if (reloader != null && reloader.assistant != null)
                        {
                            StyledText text = reloader.viewer.getTextWidget();
                            if (text != null && !text.isDisposed() && text.isFocusControl())
                                ContentAssistPopupSync.closeStalePopupBeforeShow(reloader.assistant);
                            ContentAssistPopupSync.ensureEmptyListAllowed(reloader.assistant, true);
                        }
                    }
                    ContentAssistSessionReloader reloader = openSessionReloader;
                    if (reloader == null)
                        reloader = getActiveReloader();
                    if (reloader == null)
                        return;
                    reloader.onContentAssistProposalsCommand();
                }

                @Override
                public void notHandled(String commandId, NotHandledException exception)
                {
                    if (CONTENT_ASSIST_PROPOSALS_COMMAND.equals(commandId))
                        SmartContentAssistProcessor.clearCtrlSpaceInvocation();
                }

                @Override
                public void postExecuteFailure(String commandId, ExecutionException exception)
                {
                    if (!CONTENT_ASSIST_PROPOSALS_COMMAND.equals(commandId))
                        return;
                    SmartContentAssistProcessor.clearCtrlSpaceInvocation();
                    logContentAssistCommandPost("failure", null, exception); //$NON-NLS-1$
                }

                @Override
                public void postExecuteSuccess(String commandId, Object returnValue)
                {
                    if (!CONTENT_ASSIST_PROPOSALS_COMMAND.equals(commandId))
                        return;
                    SmartContentAssistProcessor.clearCtrlSpaceInvocation();
                    logContentAssistCommandPost("success", returnValue, null); //$NON-NLS-1$
                }
            };
            commandService.addExecutionListener(contentAssistCommandListener);
        }
        catch (Exception ignored) {}
    }

    private static void uninstallContentAssistCommandListener()
    {
        if (contentAssistCommandListenerRefs.decrementAndGet() > 0)
            return;
        try
        {
            ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commandService != null && contentAssistCommandListener != null)
                commandService.removeExecutionListener(contentAssistCommandListener);
        }
        catch (Exception ignored) {}
        contentAssistCommandListener = null;
    }

    private void onContentAssistProposalsCommand()
    {
        dotBeforeWordCaret = -1;
        boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
        int caret = ContentAssistPopupSync.syncSessionOffsets(assistant, viewer);
        boolean inLiteral = caret >= 0
            && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
        boolean irConnected = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(
            facade, viewer) != null;
if (!popupVisible)
            return;
        tryLiteralRepeatFilterToggle("command"); //$NON-NLS-1$
    }

    /** Checkbox-path toggle «Фильтр» для literal repeat (не member, не EDT nextMode). */
    private boolean tryLiteralRepeatFilterToggle(String source)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return false;
        if (!ContentAssistPopupSync.isPopupVisible(assistant))
            return false;
        int caret = ContentAssistPopupSync.syncSessionOffsets(assistant, viewer);
        if (caret < 0
            || !SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret))
            return false;
        boolean irConnected = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(
            facade, viewer) != null;
        int tableRowsBefore = ContentAssistPopupSync.tableItemCountForAssistant(assistant);
LITERAL_REPEAT_FROM_COMMAND.set(Boolean.TRUE);
        lastLiteralToggleMs = System.currentTimeMillis();
        ContentAssistPopupSync.seedStableDelegateFromVisiblePopup(assistant, processor, viewer, caret);
        ContentAssistPopupSync.captureSelectionBeforeFilterToggle(assistant);
        SmartAssistFilterState.toggle();
        scheduleFilterToggleUiSync();
        return true;
    }

    private static void logContentAssistCommandPost(String outcome, Object returnValue,
                                                    ExecutionException exception)
    {
        ContentAssistant ca = ACTIVE_ASSISTANT.get();
        SourceViewer viewer = ACTIVE_VIEWER.get();
        int caret = ca != null && viewer != null
            ? ContentAssistPopupSync.syncSessionOffsets(ca, viewer) : -1;
        boolean inLiteral = caret >= 0 && viewer != null
            && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, caret);
        ContentAssistSessionReloader reloader = getActiveReloader();
        boolean irConnected = reloader != null && viewer != null
            && IrBslExpressionHtmlSupport.resolveIrSessionForAssist(
                reloader.getFacade(), viewer) != null;
        String returnClass = returnValue != null ? returnValue.getClass().getSimpleName() : "null"; //$NON-NLS-1$
        String err = exception != null && exception.getMessage() != null
            ? ContentAssistDebug.jsonEscapeForLog(exception.getMessage()) : ""; //$NON-NLS-1$
}

    static CtrlSpaceFilter ctrlSpaceFilter(ContentAssistant assistant)
    {
        ContentAssistSessionReloader reloader = getActiveReloader();
        return reloader != null ? reloader.ctrlSpaceFilter : null;
    }

    private static String processorName(IContentAssistProcessor p)
    {
        if (p == null)
            return "null";
        if (p instanceof SmartContentAssistProcessor)
            return "Smart→" + ((SmartContentAssistProcessor) p).getDelegate().getClass().getSimpleName();
        return p.getClass().getSimpleName();
    }

    /** {@link ICompletionListener} + {@link ICompletionListenerExtension} на одном объекте для JFace. */
    private abstract static class CompletionListenerAdapter
        implements ICompletionListener, ICompletionListenerExtension
    {
        @Override
        public void assistSessionRestarted(ContentAssistEvent event)
        {
        }
    }

    /** Ctrl+Space: при закрытом popup — запрос ИР; при открытом — блок EDT (toggle в compute, как member). */
    final class CtrlSpaceFilter implements Listener
    {
        @Override
        public void handleEvent(Event event)
        {
            if (event.type != SWT.KeyDown)
                return;
            if (!isCtrlSpaceKeyEvent(event))
                return;
            StyledText text = viewer.getTextWidget() instanceof StyledText st ? st : null;
            if (!isOwnWidgetFocused(text))
                return;
            ContentAssistPopupSync.closeStalePopupBeforeShow(assistant);
            SmartContentAssistProcessor.markCtrlSpaceInvocation();
            // Признак ручного вызова живёт ровно один такт обработки клавиши: штатная
            // команда Ctrl+Space выполняется в том же dispatch, а её postExecute снимает
            // признак сам. Если команда не выполнилась (например, в диалоге инспектора
            // у неё нет контекста) или мы вышли ниже по раннему return, признак оставался
            // взведённым навсегда — и дальше каждый ввод давал wordListSkip why=manual,
            // то есть автооткрытие списка умирало до конца сессии (лог 12.09.2026 21:00).
            scheduleCtrlSpaceMarkerRelease(text);
            ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
            int probeCaret = modelCaretOffset();
            boolean popupVisible = ContentAssistPopupSync.isPopupVisible(assistant);
            boolean inLiteralProbe = probeCaret >= 0
                && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, probeCaret);
            boolean hasTextSelection = text != null && !text.isDisposed()
                && text.getSelectionCount() > 0;
            boolean irConn = IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) != null;
            logAssistOpen("ctrlSpace", "{\"caret\":" + probeCaret //$NON-NLS-1$ //$NON-NLS-2$
                + ",\"popup\":" + popupVisible //$NON-NLS-1$
                + ",\"inLiteral\":" + inLiteralProbe //$NON-NLS-1$
                + ",\"hasSel\":" + hasTextSelection //$NON-NLS-1$
                + ",\"selCount\":" + (text != null && !text.isDisposed() ? text.getSelectionCount() : -1) //$NON-NLS-1$
                + ",\"irConn\":" + irConn //$NON-NLS-1$
                + ",\"filters\":" + ComfortSettings.isReplaceListFiltersEnabled() //$NON-NLS-1$
                + ",\"irPending\":" + manualIrAssistPending //$NON-NLS-1$
                + ",\"autoOpenPending\":" + completionAutoOpenPending //$NON-NLS-1$
                + ",\"awaitingWords\":" + isCompletionAutoOpenAwaitingWords() + "}"); //$NON-NLS-1$ //$NON-NLS-2$
            if (popupVisible)
            {
                event.doit = false;
                return;
            }
            if (probeCaret >= 0
                && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, probeCaret))
            {
                if (!ComfortSettings.isReplaceListFiltersEnabled())
                    return;
                if (IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) == null)
                    return;
                if (text == null || text.isDisposed())
                    return;
                int caret = modelCaretOffset();
                if (caret < 0)
                    return;
beginManualDualAssist(caret);
                event.doit = false;
return;
            }
            if (!ComfortSettings.isReplaceListFiltersEnabled())
            {
                logAssistOpen("ctrlSpace.pass", "{\"reason\":\"filtersOff\"}"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (IrBslExpressionHtmlSupport.resolveIrSessionForAssist(facade, viewer) == null)
            {
                logAssistOpen("ctrlSpace.pass", "{\"reason\":\"noIr\"}"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (text == null || text.isDisposed())
            {
                return;
            }
            int caret = modelCaretOffset();
            if (caret < 0)
            {
                return;
            }
            beginManualDualAssist(caret);
            logAssistOpen("ctrlSpace.swallow", "{\"caret\":" + caret + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            event.doit = false;
        }

        /**
         * Фильтр висит на {@link Display} (по одному на каждый пропатченный редактор),
         * поэтому Ctrl+Space из ЛЮБОГО места (например, поле «результат объединения»
         * трёхстороннего сравнителя или другой BSL-редактор) доходит до всех фильтров сразу.
         * Без проверки «свой-чужой» каждый из них открывал popup своего фонового редактора
         * (чужая позиция, чужие элементы, недоступен для клика под модальным диалогом)
         * и съедал клавишу через {@code event.doit = false}.
         */
        private boolean isOwnWidgetFocused(StyledText text)
        {
            if (text == null || text.isDisposed())
                return false;
            Display display = text.getDisplay();
            if (display == null || display.isDisposed())
                return false;
            return display.getFocusControl() == text;
        }
    }

    /**
     * Ворота показа списка автодополнения: держат готовый список, пока в виджете не
     * окажется правильный скелет текста (применены свёртки) и кадр не будет дорисован.
     *
     * <p>Будильник — {@code Display.timerExec}, а не {@code asyncExec}. SWT выполняет
     * асинхронные задачи по одной и только когда очередь сообщений пуста
     * ({@code Display.readAndDispatch}), поэтому показ стоял в FIFO за раскраской большого
     * модуля: лог 11.09.2026 — список готов в 23:03:59.877, показан в 23:04:06.965.
     * Сообщение таймера Windows выдаёт после ввода и после всех ожидающих {@code WM_PAINT},
     * то есть тик приходит по дорисованному кадру и очереди не ждёт.
     */
    private static final class BackgroundShowGate
    {
        /** Шаг опроса: реже — заметная задержка окна, чаще — тики без пользы. */
        private static final int TICK_MS = 15;
        /** Сколько ждём правильного скелета, прежде чем показать как есть. */
        private static final long GATE_WAIT_CAP_MS = 2000;
        /** Потолок жизни таймера, пока нечего показывать. */
        private static final long IDLE_CAP_MS = 15_000;

        private final ContentAssistSessionReloader host;
        /** Действия показа по видам: новое того же вида вытесняет прежнее. */
        private final java.util.LinkedHashMap<String, Runnable> actions = new java.util.LinkedHashMap<>();
        private volatile boolean armed;
        private volatile long firstPendingNs;
        private long armedAtNs;
        private String lastGateWhy = ""; //$NON-NLS-1$

        BackgroundShowGate(ContentAssistSessionReloader host)
        {
            this.host = host;
        }

        /** С любого потока. Таймер уже тикает с такта нажатия ({@link #arm()}). */
        void request(String kind, Runnable action)
        {
            long requested = System.nanoTime();
            synchronized (actions)
            {
                actions.remove(kind);
                actions.put(kind, action);
                if (firstPendingNs == 0L)
                    firstPendingNs = System.nanoTime();
            }
            logAssistTiming(host.viewer != null ? host.viewer.getDocument() : null, "showRequested", requested, //$NON-NLS-1$
                "kind=" + kind); //$NON-NLS-1$
            SmartContentAssistProcessor.uiBlockLog("show.req", "kind=" + kind); //$NON-NLS-1$ //$NON-NLS-2$
            StyledText text = host.gateWidget();
            Display display = text != null ? text.getDisplay() : null;
            if (display == null || display.isDisposed())
                return;
            if (display.getThread() == Thread.currentThread())
                arm();
            else if (!armed)
                display.asyncExec(this::arm);
        }

        /** Только UI: {@code timerExec} с чужого потока — «Invalid thread access». */
        void arm()
        {
            if (armed)
                return;
            StyledText text = host.gateWidget();
            Display display = text != null ? text.getDisplay() : null;
            if (display == null || display.isDisposed())
                return;
            if (display.getThread() != Thread.currentThread())
            {
                display.asyncExec(this::arm);
                return;
            }
            armed = true;
            if (armedAtNs == 0L)
                armedAtNs = System.nanoTime();
            display.timerExec(TICK_MS, this::tick);
        }

        void dispose()
        {
            synchronized (actions)
            {
                actions.clear();
                firstPendingNs = 0L;
            }
            armed = false;
            armedAtNs = 0L;
        }

        private void tick()
        {
            armed = false;
            StyledText text = host.gateWidget();
            if (text == null)
            {
                dispose();
                return;
            }
            boolean hasActions;
            synchronized (actions)
            {
                hasActions = !actions.isEmpty();
            }
            if (!hasActions)
            {
                boolean inFlight = host.processor != null
                    && host.processor.isAssistBackgroundInFlight();
                long idleMs = armedAtNs == 0L ? 0L : (System.nanoTime() - armedAtNs) / 1_000_000L;
                if (inFlight && idleMs < IDLE_CAP_MS)
                {
                    arm();
                    return;
                }
                if (inFlight)
                    SmartContentAssistProcessor.uiBlockLog("show.stop", "why=idleCap"); //$NON-NLS-1$ //$NON-NLS-2$
                armedAtNs = 0L;
                return;
            }
            long waitMs = firstPendingNs == 0L ? 0L
                : (System.nanoTime() - firstPendingNs) / 1_000_000L;
            String why = ProjectionSkeleton.blockReason(host.viewer);
            if (why != null && waitMs < GATE_WAIT_CAP_MS)
            {
                if (!why.equals(lastGateWhy))
                {
                    lastGateWhy = why;
                    SmartContentAssistProcessor.uiBlockLog("show.gate", //$NON-NLS-1$
                        "why=" + why + " waitMs=" + waitMs); //$NON-NLS-1$ //$NON-NLS-2$
                }
                arm();
                return;
            }
            lastGateWhy = ""; //$NON-NLS-1$
            // Таймер Windows приходит после WM_PAINT, но на GTK порядок другой: добираем
            // недорисованное синхронно, чтобы показ не замер на неполном кадре.
            long beforeUpdateNs = System.nanoTime();
            try
            {
                text.update();
            }
            finally
            {
                SmartContentAssistProcessor.uiBlockLog("show.paint.before", //$NON-NLS-1$
                    "elapsedNs=" + (System.nanoTime() - beforeUpdateNs)); //$NON-NLS-1$
            }
            java.util.List<java.util.Map.Entry<String, Runnable>> batch;
            synchronized (actions)
            {
                batch = new ArrayList<>(actions.entrySet());
                actions.clear();
                firstPendingNs = 0L;
            }
            StringBuilder kinds = new StringBuilder();
            long t0 = System.nanoTime();
            boolean popupWasVisible = ContentAssistPopupSync.isPopupVisible(host.assistant);
            for (java.util.Map.Entry<String, Runnable> entry : batch)
            {
                if (kinds.length() > 0)
                    kinds.append(',');
                kinds.append(entry.getKey());
                try
                {
                    long actionStartedNs = System.nanoTime();
                    try
                    {
                        entry.getValue().run();
                    }
                    finally
                    {
                        SmartContentAssistProcessor.uiBlockLog("show.action", //$NON-NLS-1$
                            "kind=" + entry.getKey() + " elapsedNs=" //$NON-NLS-1$ //$NON-NLS-2$
                                + (System.nanoTime() - actionStartedNs));
                    }

                }
                catch (Exception | LinkageError e)
                {
                    SmartContentAssistProcessor.uiBlockLogThrowable("show.action.err", e); //$NON-NLS-1$
                }
            }
            long afterUpdateNs = System.nanoTime();
            boolean paintSkipped = text.isDisposed();
            try
            {
                if (!paintSkipped)
                    text.update();
            }
            finally
            {
                SmartContentAssistProcessor.uiBlockLog("show.paint.after", //$NON-NLS-1$
                    "elapsedNs=" + (System.nanoTime() - afterUpdateNs) //$NON-NLS-1$
                        + " skipped=" + paintSkipped); //$NON-NLS-1$
            }
            boolean popupVisible = ContentAssistPopupSync.isPopupVisible(host.assistant);
            logAssistTiming(host.viewer != null ? host.viewer.getDocument() : null, "showPaintDone", System.nanoTime(), //$NON-NLS-1$
                "kinds=" + kinds + " previouslyVisible=" + popupWasVisible + " visible=" + popupVisible //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " paintSkipped=" + paintSkipped + " gateWaitMs=" + waitMs); //$NON-NLS-1$ //$NON-NLS-2$
            SmartContentAssistProcessor.uiBlockLog("show.open", "kinds=" + kinds //$NON-NLS-1$ //$NON-NLS-2$
                + " waitMs=" + waitMs //$NON-NLS-1$
                + " gate=" + (why == null ? "ok" : "capRun:" + why) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " runMs=" + ((System.nanoTime() - t0) / 1_000_000L) //$NON-NLS-1$
                + " popup=" + popupVisible); //$NON-NLS-1$
            arm();
        }
    }

    /**
     * Скелет текста в виджете: применены ли свёртки.
     *
     * <p>EDT применяет их в {@code ProjectionViewer.catchupWithProjectionAnnotationModel},
     * поставленном в очередь {@code asyncExec} ({@code postCatchupRequest}). При более чем
     * 15 командах он идёт через {@code setRedraw(false)} → {@code fireTextSet} →
     * {@code setRedraw(true)}, и кадр между этими стадиями неполный. Ждать очередь нельзя —
     * она бывает занята раскраской на секунды, поэтому ожидающий catch-up выполняем сами:
     * тем же приватным методом, под тем же {@code fLock} и в том же порядке, что штатный
     * runnable (он потом найдёт список пустым и сразу вернётся).
     */
    private static final class ProjectionSkeleton
    {
        private static boolean initDone;
        private static boolean initOk;
        private static Field pendingRequestsField;
        private static Field lockField;
        private static java.lang.reflect.Method catchupMethod;
        private static java.lang.reflect.Method redrawsMethod;

        private ProjectionSkeleton()
        {
        }

        /** @return причина, по которой показывать рано, либо {@code null} */
        static String blockReason(ITextViewer viewer)
        {
            if (!(viewer instanceof ProjectionViewer projection))
                return null;
            if (!init())
                return null;
            try
            {
                Object redraws = redrawsMethod.invoke(projection);
                if (Boolean.FALSE.equals(redraws))
                    return "redrawOff"; //$NON-NLS-1$
                if (runPendingCatchups(projection) > 0)
                    return "catchup"; //$NON-NLS-1$
            }
            catch (Exception | LinkageError e)
            {
                initOk = false;
                SmartContentAssistProcessor.uiBlockLogThrowable("show.skeleton.err", e); //$NON-NLS-1$
            }
            return null;
        }

        private static int runPendingCatchups(ProjectionViewer projection) throws Exception
        {
            Object lock = lockField.get(projection);
            Object pending = pendingRequestsField.get(projection);
            if (lock == null || !(pending instanceof List<?> list))
                return 0;
            long t0 = System.nanoTime();
            int n = 0;
            while (true)
            {
                Object event;
                synchronized (lock)
                {
                    if (list.isEmpty())
                        break;
                    event = list.remove(0);
                }
                n++;
                try
                {
                    catchupMethod.invoke(projection, event);
                }
                catch (java.lang.reflect.InvocationTargetException ite)
                {
                    if (!(ite.getCause() instanceof BadLocationException))
                        throw ite;
                    // Как штатный runnable: полная переинициализация проекции и очистка.
                    try
                    {
                        catchupMethod.invoke(projection, (Object)null);
                    }
                    finally
                    {
                        synchronized (lock)
                        {
                            list.clear();
                        }
                    }
                    break;
                }
            }
            if (n > 0)
            {
                SmartContentAssistProcessor.uiBlockLog("show.catchup", "n=" + n //$NON-NLS-1$ //$NON-NLS-2$
                    + " ms=" + ((System.nanoTime() - t0) / 1_000_000L)); //$NON-NLS-1$
            }
            return n;
        }

        private static boolean init()
        {
            if (initDone)
                return initOk;
            initDone = true;
            try
            {
                pendingRequestsField = ProjectionViewer.class.getDeclaredField("fPendingRequests"); //$NON-NLS-1$
                pendingRequestsField.setAccessible(true);
                lockField = ProjectionViewer.class.getDeclaredField("fLock"); //$NON-NLS-1$
                lockField.setAccessible(true);
                catchupMethod = ProjectionViewer.class.getDeclaredMethod(
                    "catchupWithProjectionAnnotationModel", AnnotationModelEvent.class); //$NON-NLS-1$
                catchupMethod.setAccessible(true);
                redrawsMethod = TextViewer.class.getDeclaredMethod("redraws"); //$NON-NLS-1$
                redrawsMethod.setAccessible(true);
                initOk = true;
            }
            catch (Exception | LinkageError e)
            {
                initOk = false;
                // Определить момент применения свёрток нечем: показываем по готовности.
                SmartContentAssistProcessor.uiBlockLogThrowable("show.skeleton.noReflect", e); //$NON-NLS-1$
            }
            return initOk;
        }
    }

    /**
     * Временный зонд: в лог {@code assist-ui-block} резкий необъяснённый
     * скачок модельной каретки или верхней строки вьюпорта.
     */
    private static final class InputJumpProbe
    {
        private static final int CARET_JUMP_CHARS = 80;
        private static final int VIEWPORT_JUMP_LINES = 4;
        private static final int TYPING_WINDOW_MS = 800;
        private static final int EXPLAIN_PAD = 8;

        private final ContentAssistSessionReloader host;
        private CaretListener caretListener;
        private IViewportListener viewportListener;
        private long typingUntilNs;
        private int lastModel = -1;
        private int lastWidget = -1;
        private int lastTop = -1;
        private int lastDocOff = -1;
        private int lastDocReplaced;
        private int lastDocInserted;
        private int lastDocNewlines;
        private long lastDocNs;

        InputJumpProbe(ContentAssistSessionReloader host)
        {
            this.host = host;
        }

        void install(StyledText text)
        {
            seed(text);
            caretListener = event -> check();
            text.addCaretListener(caretListener);
            viewportListener = verticalOffset -> check();
            host.viewer.addViewportListener(viewportListener);
        }

        void uninstall(StyledText text)
        {
            if (text != null && !text.isDisposed() && caretListener != null)
                text.removeCaretListener(caretListener);
            if (viewportListener != null && host.viewer != null)
                host.viewer.removeViewportListener(viewportListener);
            caretListener = null;
            viewportListener = null;
        }

        void noteTyping()
        {
            typingUntilNs = System.nanoTime() + TYPING_WINDOW_MS * 1_000_000L;
        }

        void aboutToChange(DocumentEvent event)
        {
            if (event == null)
                return;
            lastDocReplaced = event.getLength();
        }

        void documentChanged(DocumentEvent event)
        {
            noteTyping();
            if (event == null)
                return;
            String text = event.getText();
            lastDocOff = event.getOffset();
            lastDocInserted = text == null ? 0 : text.length();
            lastDocNewlines = countNewlines(text);
            lastDocNs = System.nanoTime();
        }

        private void check()
        {
            StyledText text = widget();
            if (text == null)
                return;
            int model = host.toModelOffset(text.getCaretOffset());
            int widgetOff = text.getCaretOffset();
            int top = text.getTopIndex();
            if (lastModel < 0)
            {
                remember(model, widgetOff, top);
                return;
            }
            int dModel = model - lastModel;
            int dWidget = widgetOff - lastWidget;
            int dTop = top - lastTop;
            boolean caretJump = Math.abs(dModel) >= CARET_JUMP_CHARS
                && !explainedByDoc(model, Math.abs(dModel));
            boolean viewJump = Math.abs(dTop) >= VIEWPORT_JUMP_LINES
                && !explainedByDocLines(Math.abs(dTop));
            if (inTypingWindow() && (caretJump || viewJump))
            {
                String why = caretJump && viewJump ? "caret+view" //$NON-NLS-1$
                    : caretJump ? "caret" : "view"; //$NON-NLS-1$ //$NON-NLS-2$
                log("inputJump", model, widgetOff, top, dModel, dWidget, dTop, "why=" + why); //$NON-NLS-1$ //$NON-NLS-2$
            }
            remember(model, widgetOff, top);
        }

        private boolean explainedByDoc(int model, int absDelta)
        {
            if (lastDocNs == 0 || lastDocOff < 0)
                return false;
            if (System.nanoTime() - lastDocNs > TYPING_WINDOW_MS * 1_000_000L)
                return false;
            int from = lastDocOff - EXPLAIN_PAD;
            int to = lastDocOff + lastDocInserted + EXPLAIN_PAD;
            if (model >= from && model <= to)
                return true;
            int edit = lastDocInserted + lastDocReplaced;
            return edit > 0 && absDelta <= edit + EXPLAIN_PAD;
        }

        private boolean explainedByDocLines(int absTop)
        {
            if (lastDocNs == 0)
                return false;
            if (System.nanoTime() - lastDocNs > TYPING_WINDOW_MS * 1_000_000L)
                return false;
            return lastDocNewlines >= absTop - 1;
        }

        private boolean inTypingWindow()
        {
            return System.nanoTime() <= typingUntilNs;
        }

        private void remember(int model, int widgetOff, int top)
        {
            lastModel = model;
            lastWidget = widgetOff;
            lastTop = top;
        }

        private void seed(StyledText text)
        {
            if (text == null || text.isDisposed())
                return;
            remember(host.toModelOffset(text.getCaretOffset()), text.getCaretOffset(),
                text.getTopIndex());
        }

        private void log(String where, int model, int widgetOff, int top,
            int dModel, int dWidget, int dTop, String extra)
        {
            IDocument doc = host.viewer != null ? host.viewer.getDocument() : null;
            long now = System.nanoTime();
            long msKey = typingUntilNs == 0 ? -1
                : (TYPING_WINDOW_MS - (typingUntilNs - now) / 1_000_000L);
            long msDoc = lastDocNs == 0 ? -1 : (now - lastDocNs) / 1_000_000L;
            SmartContentAssistProcessor.uiBlockLog(where, extra
                + " model=" + model + " widget=" + widgetOff + " top=" + top //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " dModel=" + dModel + " dWidget=" + dWidget + " dTop=" + dTop //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " lastModel=" + lastModel + " lastTop=" + lastTop //$NON-NLS-1$ //$NON-NLS-2$
                + " docOff=" + lastDocOff + " ins=" + lastDocInserted //$NON-NLS-1$ //$NON-NLS-2$
                + " repl=" + lastDocReplaced //$NON-NLS-1$
                + " msKey=" + msKey + " msDoc=" + msDoc //$NON-NLS-1$ //$NON-NLS-2$
                + " popup=" + ContentAssistPopupSync.isPopupVisible(host.assistant) //$NON-NLS-1$
                + " apply=" + host.isAssistProposalInsertInProgress() //$NON-NLS-1$
                + " around=\"" + SmartContentAssistProcessor.uiBlockAround(doc, model) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + " trace=" + jumpTrace()); //$NON-NLS-1$
        }

        private StyledText widget()
        {
            if (host.viewer == null)
                return null;
            return host.viewer.getTextWidget() instanceof StyledText st && !st.isDisposed()
                ? st : null;
        }

        private static int countNewlines(String text)
        {
            if (text == null || text.isEmpty())
                return 0;
            int n = 0;
            for (int i = 0; i < text.length(); i++)
            {
                if (text.charAt(i) == '\n')
                    n++;
            }
            return n;
        }

        private static String jumpTrace()
        {
            StackTraceElement[] st = Thread.currentThread().getStackTrace();
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (int i = 2; i < st.length && n < 8; i++)
            {
                String cn = st[i].getClassName();
                if (cn == null)
                    continue;
                if (cn.contains("InputJumpProbe") || cn.startsWith("org.eclipse.swt.")
                    || "java.lang.Thread".equals(cn))
                    continue;
                String mn = st[i].getMethodName();
                if ("getStackTrace".equals(mn) || "jumpTrace".equals(mn) || "log".equals(mn)
                    || "check".equals(mn) || "onCaret".equals(mn) || "onViewport".equals(mn))
                    continue;
                int dot = cn.lastIndexOf('.');
                String shortName = dot >= 0 ? cn.substring(dot + 1) : cn;
                if (sb.length() > 0)
                    sb.append('|');
                sb.append(shortName).append('.').append(mn).append(':')
                    .append(st[i].getLineNumber());
                n++;
            }
            return sb.toString();
        }
    }
}
