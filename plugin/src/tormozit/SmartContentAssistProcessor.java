package tormozit;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.ListenerList;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.AbstractDocument;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension3;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.TextUtilities;
import org.eclipse.jface.text.link.LinkedModeModel;
import org.eclipse.jface.text.link.LinkedPosition;
import org.eclipse.jface.text.link.LinkedPositionGroup;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension2;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension6;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.text.contentassist.ContentAssistant;
import org.eclipse.jface.text.contentassist.IContentAssistProcessor;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.jface.text.contentassist.IContextInformationValidator;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;

import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.ImplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Label;
import com._1c.g5.v8.dt.bsl.model.LabeledStatement;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.bsl.ui.BslSharedImages;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;
import com._1c.g5.v8.dt.mcore.Ctor;
import com._1c.g5.v8.dt.mcore.DuallyNamedElement;
import com._1c.g5.v8.dt.mcore.FakeCtor;
import com._1c.g5.v8.dt.mcore.FakeParameter;
import com._1c.g5.v8.dt.mcore.ITypeNameMapping;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;

import tormozit.early.BslSyntaxErrors;

/**
 * Обёртка над {@link IContentAssistProcessor}.
 *
 * <p>Загружает полный список у delegate и оборачивает в {@link SmartCompletionProposal}.
 * Фильтрация — {@link #filterAndSort} по кэшу; при вводе debounced {@code recomputePopupList}.
 * Полный список delegate грузится в фоне ({@link #scheduleLoadFullListCache}).
 */
public class SmartContentAssistProcessor implements IContentAssistProcessor
{
    private static final int NAME_WEIGHT = 10;
    private static final int PARAM_WEIGHT = 1;
    private static final String LABEL_PROPOSAL_INFO = "Метка текущего метода"; //$NON-NLS-1$
    static final ICompletionProposal[] EMPTY = new ICompletionProposal[0];
    /** Кэш member-access с большим списком — не дёргать delegate повторно. */
    private static final int MIN_STABLE_MEMBER_CACHE = 20;

    private static final ThreadLocal<Integer> LAST_COMPUTE_CARET = new ThreadLocal<>();

    private final IContentAssistProcessor delegate;
    private final String activationChars;

    private ICompletionProposal[] fullListCache = EMPTY;
    private ReadyWordList readyWordList;
    private boolean restoredReadyWordList;

    private record ReadyWordList(IDocument document, int key, List<String> surroundingText,
        ICompletionProposal[] proposals, Map<Object, Object> dataEvents)
    {
    }
    /** Порядок элементов в {@link #fullListCache} для tie-break при равном рейтинге. */
    private IdentityHashMap<ICompletionProposal, Integer> delegateOrderMap;
    /** Последний алфавитный список при выключенном smart-фильтре. */
    private ICompletionProposal[] lastStableEmptyList = EMPTY;
    /** Последний список в порядке delegate при smart-фильтре и пустом префиксе. */
    private ICompletionProposal[] lastStableDelegateList = EMPTY;
    private Runnable pendingEagerLoadTask;
    /** Отмена устаревших {@link #scheduleEagerFullListLoad}. */
    private int eagerLoadCancelGen;
    private boolean fullListReady = false;
    /** Полный список delegate загружен; иначе только interim с каретки. */
    private boolean fullListComplete = false;
    /** Позиция '.' контекста member-access для кэша, {@code Integer.MIN_VALUE} — без точки. */
    private int fullListContextKey = Integer.MIN_VALUE;
    /** Выражение слева от точки; смена при том же offset (имена одной длины) — новый контекст. */
    private String fullListContextReceiver = ""; //$NON-NLS-1$
    /**
     * Префикс идентификатора, под которым посеян {@link #fullListCache}; {@code ""} — база
     * честно полная (посчитана без префикса или догружена целиком).
     *
     * <p>Делегат Xtext сужает выдачу префиксом на каретке, поэтому список, посеянный из
     * {@code cacheSeed} в {@link #resolveProposalList}, полным не является: он годится только
     * для префиксов, <b>продолжающих</b> записанный. При удалении символов (Backspace)
     * корректный список — надмножество базы, и вырасти она не может; показывать её дальше
     * значит показывать урезанный список. См. {@link #isPopupListStaleForPrefix}.
     */
    private String fullListCachePrefix = ""; //$NON-NLS-1$
    /** Отмена устаревших {@link #scheduleMemberAccessReload}. */
    private int memberAccessReloadSeq = 0;
    /** Уже запланирована догрузка для текущего {@link #memberAccessReloadSeq}. */
    private int memberAccessReloadScheduledSeq = -1;
    /** Полный штатный список member-access у точки (без префикса идентификатора). */
    private ICompletionProposal[] memberStockFullList = EMPTY;
    /** Позиция {@code '.'} для {@link #memberStockFullList}. */
    private int memberStockFullListDot = -1;
    /**
     * {@link #memberStockFullList} для {@link #memberStockFullListDot} уже добыт полностью:
     * {@link #delegate} в позиции {@code dot + 1} вернул непустой список членов (тип получателя
     * разрешён). Пока флаг стоит и позиция точки не менялась — список не перезапрашивается
     * на каждую введённую букву имени члена (иначе для типов с < {@link #MIN_STABLE_MEMBER_CACHE}
     * членов кэш никогда не считался бы «полным»).
     */
    private boolean memberStockFullListComplete;
    /** Сколько раз ждать закрытия окна автодополнения перед расчётом member-stock. */
    private static final int MEMBER_STOCK_WAIT_ATTEMPTS = 8;
    private static final int MEMBER_STOCK_WAIT_STEP_MS = 25;
    /**
     * Повторы фонового расчёта членов: устаревший ресурс отдаёт пусто, ждать в фоне дёшево.
     * Столько же и с тем же шагом, что делал прежний путь на UI-потоке
     * ({@link #MEMBER_STOCK_WAIT_ATTEMPTS} × {@link #MEMBER_STOCK_WAIT_STEP_MS}) — повторы
     * впритык бесполезны, разбору нужно время догнать текст.
     */
    /**
     * Повторов немного и они короткие. Растягивать бессмысленно: замер 05.09.2026 — восемь
     * попыток за 922 мс для {@code стр.} дали восемь нулей, каждый вызов 4–36 мс (внутри
     * штатного расчёта не сработало ни одно ожидание). Если фон не увидел членов сразу, он
     * не увидит их и через секунду, а долгие повторы только откладывают переспрос с
     * UI-потока, который и есть рабочий путь для этого случая.
     */
    private static final int MEMBER_STOCK_BG_ATTEMPTS = 3;
    private static final long MEMBER_STOCK_BG_RETRY_MS = MEMBER_STOCK_WAIT_STEP_MS;
    private static final long ASSIST_SNAPSHOT_RETRY_MS = 100;
    /**
     * Поколение отмены {@link #scheduleMemberStockCapture}.
     * Инкремент в {@link #cancelDeferredDelegateComputes} — иначе отложенный
     * {@code createProposals} сбрасывает DataEvent после in-place collapse.
     */
    private int memberStockCaptureGen;
    /** Пауза без ввода и с пустым фильтром перед тяжёлой {@link #loadFullList}. */
    private static final int IDLE_FULL_LIST_MS = 1500;
    private Runnable pendingIdleLoadTask;
    private boolean pendingIdleLoadReadOnly;
    /** Префикс на прошлом шаге фильтра (тот же anchor, смена «сооб»→«мета»). */
    private String lastTrackedFilter = ""; //$NON-NLS-1$
    /** Member-access: приёмник без свойств (Число и т.п.) — пустой список окончательный. */
    private boolean terminalEmptyMemberAccess;
    /** Позиция {@code '.'} для {@link #terminalEmptyMemberAccess}. */
    private int cachedNonObjectDot = -1;
    /** Точка, для которой уже вызывали {@code isNonObjectReceiver} (и объект, и примитив). */
    private int nonObjectCheckedDot = -1;
    /** Результат последней проверки {@link #nonObjectCheckedDot}. */
    private boolean lastNonObjectResult;
    /** Sync {@link #fetchDelegateList} уже выполнен для {@link #fullListContextKey}. */
    private int delegateSyncProbedContextKey = Integer.MIN_VALUE;
    /** Слова ИР для текущего контекста assist (после {@link #applyIrCompletion}). */
    private ICompletionProposal[] irProposals = EMPTY;
    /**
     * Тип ИР для overlap EDT+ИР по dedup-ключу — переживает пересборку popup
     * (подпись каждой перегрузки собирается из сигнатуры EDT + тип из кэша).
     */ 
    private final java.util.Map<String, IrOverlapTypeMetadata> irOverlapTypeByKey =
        new java.util.HashMap<>();

    /** Метаданные типа ИР для overlap-строки EDT (общие для всех перегрузок имени). */
    private static final class IrOverlapTypeMetadata
    {
        final String listTypeLabel;
        final String parentContextType;
        String calculatedType;

        IrOverlapTypeMetadata(String listTypeLabel, String parentContextType)
        {
            this.listTypeLabel = listTypeLabel;
            this.parentContextType = parentContextType;
        }
    }
    private int irSnapshotContextKey = Integer.MIN_VALUE;
    /** Штатный список delegate без слов ИР. */
    private ICompletionProposal[] delegateListCache = EMPTY;
    /**
     * Выделенный однопоточный executor только для слияния/сортировки ИР+delegate
     * ({@link #mergeIrProposalsCore}). Не использует {@code session.executor} (COM-поток),
     * чтобы не ставить CPU-работу в очередь перед COM-вызовами.
     */
    private static final java.util.concurrent.ExecutorService IR_MERGE_EXECUTOR =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "tormozit-ir-merge"); //$NON-NLS-1$
            t.setDaemon(true);
            return t;
        });
    /** Поколение последнего запланированного фонового merge ({@link #applyIrCompletion}). */
    private final java.util.concurrent.atomic.AtomicInteger mergeGeneration =
        new java.util.concurrent.atomic.AtomicInteger();
    /**
     * Мемо-кэш последнего результата {@link #mergeIrProposals} по identity входов.
     * Используется, чтобы не пересчитывать merge заново при каждом нажатии клавиши
     * в mergeIrForDisplay (11 точек вызова), если ни IR-снэпшот, ни delegate-база не менялись.
     */
    private ICompletionProposal[] lastMergeDelegateList;
    private ICompletionProposal[] lastMergeIrProposalsRef;
    private int lastMergeIrCtxKey = Integer.MIN_VALUE;
    private ICompletionProposal[] lastMergeResult;
    private int irSnapshotCacheContextKey = Integer.MIN_VALUE;
    private long irSnapshotCacheDocStamp = -1L;
    private IrBslCompletionSupport.Snapshot irSnapshotCache;
    /** ИР ответил для текущего контекста (в т.ч. пустым списком). */
    private boolean irWordsResolved;
    /** Ручной Ctrl+Space — popup только со словами ИР (literal и др.). */
    private boolean irOnlyManualMode;

    // ---- Асинхронная/конкурентная загрузка delegate (EDT compute) ---------------

    /** Job для фоновой загрузки delegate (EDT). */
    private Job asyncDelegateLoadJob;
    /** Фоновый расчёт списка членов после точки. */
    /**
     * Поколение <b>контекста</b> member-access для фонового расчёта членов.
     *
     * <p>Отдельно от {@link #memberStockCaptureGen}, который гасит отложенные расчёты на
     * UI-потоке и растёт в том числе из {@code invalidateCache} — а тот вызывается в конце
     * каждого пустого расчёта. С общим счётчиком фоновый результат отбрасывался всегда:
     * поколение успевало вырасти за те 20 мс, что шёл расчёт (в логе — `dropGen was:12 now:13`
     * на каждую букву). Здесь счётчик растёт только при смене самого контекста — другая точка
     * или другой получатель.
     *
     * <p>Изоляция {@link BslDataEventGuard} делает это безопасным: фоновый расчёт не может
     * тронуть {@code DataEvent}, ради чего {@code memberStockCaptureGen} и вводился, а
     * публикация заново проверяет, что контекст жив.
     */
    private volatile int memberStockContextGen;

    /** Готовый результат фонового расчёта, доступный ожидающему UI-потоку. */
    private volatile BackgroundStock backgroundStock;

    /** Идёт повторный проход расчёта после ожидания фона — второй раз ждать нельзя. */
    private boolean memberStockAwaitInProgress;

    /**
     * Точка, на которой ожидание фонового расчёта уже не оправдалось. После точки, за которой
     * членов нет вовсе (получатель не объект), ждать на каждой букве нельзя — один раз
     * убедились и больше не ждём до смены контекста.
     */
    private int memberStockWaitFailedDot = -1;

    /**
     * Первое открытие попапа в этом экземпляре редактора уже прошло на UI.
     * Пока false — автооткрытие идёт штатным {@code showPossibleCompletions} на UI,
     * чтобы создались слушатель DataEvent и виджет попапа. Дальше список и фильтр — фон.
     */
    private boolean wordListSeededOnUi;
    /**
     * Провайдеры предложений, чьи иконки SWT уже созданы на UI.
     * {@code ImageDescriptor.createImage()} и {@code JFaceResources.getResources()} берут
     * {@code Display.getCurrent()}: с воркера это NPE «This is not an UI thread»,
     * диспетчер Xtext пишет warning в Error Log и теряет остаток ветки {@code complete_*}.
     *
     * <p>Учёт — по экземпляру провайдера, не одним флагом на плагин: у встроенного
     * редактора (поле «Выражение» инспектора отладки) свой процессор и свой экземпляр
     * {@code BslProposalProvider}, а прогрев по общему флагу доставался только первому.
     * Непрогретый экземпляр падал на {@code getDeclareMethodPropImg} внутри
     * {@code complete_FeatureResolving} — фоновый расчёт отдавал 9 предложений вместо 2009,
     * список отбрасывался как усечённый и окно не открывалось до первого Ctrl+Space
     * (лог 12.09.2026 15:39).
     */
    private static final java.util.Set<Object> assistImagesWarmedProviders =
        java.util.Collections.synchronizedSet(
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    /** Провайдеры, которым {@link #wrapAssistLabelProvider} уже подменил label provider. */
    private static final java.util.Set<Object> assistLabelProviderWrappedProviders =
        java.util.Collections.synchronizedSet(
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    /** Один раз пишем в temp-log, если с воркера getImage всё же бросил. */
    private static volatile boolean offUiImageLogged;
    /**
     * Каталог типов после «Новый». Не сбрасывается {@link #invalidateCache()}: закрытие
     * попапа не должно снова звать {@code delegate.compute} на каждую букву имени типа.
     */
    private ICompletionProposal[] ctorTypeCatalog = EMPTY;
    private String ctorTypeCatalogPrefix;
    /**
     * Место, для которого посчитан каталог ({@link #computeFullListContextKey}). Нужно,
     * только пока неизвестен набор контекстов компиляции: без него каталог не должен
     * переезжать в другое место, там может быть другой состав типов.
     */
    private int ctorTypeCatalogAnchor = Integer.MIN_VALUE;
    /** Набор контекстов компиляции, для которого посчитан каталог; {@code null} — неизвестен. */
    private String ctorTypeCatalogEnvKey;
    private long ctorTypeCatalogRevision = Long.MIN_VALUE;
    /** Снимок диапазонов с контекстами компиляции; собирает {@link #rebuildEnvRanges}. */
    private volatile EnvRanges envRanges;
    private org.eclipse.xtext.ui.editor.model.IXtextModelListener envRangesListener;
    private IDocument envRangesDoc;
    /** {@link #restoreCtorTypeCatalog} → {@link #assignFullListCache} не должен звать restore снова. */
    private boolean restoringCtorCatalog;

    /** Готовый к показу список после фонового {@link #filterAndSort}: UI его не пересчитывает. */
    private ICompletionProposal[] backgroundPopupList = EMPTY;
    private String backgroundPopupFilter = ""; //$NON-NLS-1$

    /** Каретка/документ для снятия «призрака» с рабочего потока (без {@code StyledText}). */
    private static final ThreadLocal<IDocument> GHOST_DOC = new ThreadLocal<>();
    private static final ThreadLocal<Integer> GHOST_CARET = new ThreadLocal<>();

    // #region agent log
    static final String UI_BLOCK_LOG = "assist-ui-block"; //$NON-NLS-1$

    static void uiBlockLog(String where, String data)
    {
        boolean onUi = org.eclipse.swt.widgets.Display.getCurrent() != null;
        String body = data == null || data.isEmpty() ? "" : " " + clipUiBlockCaller(data); //$NON-NLS-1$ //$NON-NLS-2$
        Global.tempLog(UI_BLOCK_LOG, where + " ui=" + onUi //$NON-NLS-1$
            + " th=" + Thread.currentThread().getName() //$NON-NLS-1$
            + body);
    }

    private static String clipUiBlockCaller(String data)
    {
        int idx = data.indexOf(" caller="); //$NON-NLS-1$
        if (idx < 0)
            return data;
        String prefix = data.substring(0, idx + " caller=".length()); //$NON-NLS-1$
        String caller = data.substring(idx + " caller=".length()); //$NON-NLS-1$
        int pipes = 0;
        int cut = caller.length();
        for (int i = 0; i < caller.length(); i++)
        {
            if (caller.charAt(i) == '|')
            {
                pipes++;
                if (pipes == 3)
                {
                    cut = i;
                    break;
                }
            }
        }
        return prefix + caller.substring(0, cut);
    }

    static String uiBlockCaller()
    {
        StackTraceElement[] st = Thread.currentThread().getStackTrace();
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 2; i < st.length && n < 3; i++)
        {
            String cn = st[i].getClassName();
            if (cn == null)
                continue;
            String mn = st[i].getMethodName();
            if ("uiBlockLog".equals(mn) || "uiBlockCaller".equals(mn) //$NON-NLS-1$ //$NON-NLS-2$
                || "clipUiBlockCaller".equals(mn) || "getStackTrace".equals(mn)) //$NON-NLS-1$ //$NON-NLS-2$
                continue;
            int dot = cn.lastIndexOf('.');
            String shortName = dot >= 0 ? cn.substring(dot + 1) : cn;
            if (sb.length() > 0)
                sb.append('|');
            sb.append(shortName).append('.').append(mn);
            n++;
        }
        return sb.toString();
    }

    static void uiBlockLogThrowable(String where, Throwable t)
    {
        if (t == null)
        {
            uiBlockLog(where, "null"); //$NON-NLS-1$
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getSimpleName());
        if (t.getMessage() != null && !t.getMessage().isEmpty())
            sb.append(':').append(t.getMessage());
        StackTraceElement[] st = t.getStackTrace();
        int n = 0;
        for (int i = 0; i < st.length && n < 16; i++)
        {
            String cn = st[i].getClassName();
            if (cn == null)
                continue;
            int dot = cn.lastIndexOf('.');
            String shortName = dot >= 0 ? cn.substring(dot + 1) : cn;
            sb.append('|').append(shortName).append('.').append(st[i].getMethodName())
                .append(':').append(st[i].getLineNumber());
            n++;
        }
        uiBlockLog(where, sb.toString());
    }

    static String uiBlockAround(IDocument doc, int offset)
    {
        if (doc == null || offset < 0)
            return ""; //$NON-NLS-1$
        try
        {
            int from = Math.max(0, offset - 20);
            int to = Math.min(doc.getLength(), offset + 4);
            if (to <= from)
                return ""; //$NON-NLS-1$
            return doc.get(from, to - from).replace('\r', ' ').replace('\n', ' ');
        }
        catch (Exception ignored)
        {
            return ""; //$NON-NLS-1$
        }
    }
    // #endregion

    boolean isWordListSeededOnUi()
    {
        return wordListSeededOnUi;
    }

    /** Фоновый расчёт словарного списка: контекст в работе, неудачный и уже показанный. */
    private Job wordListBackgroundJob;
    private volatile Job wordListModelRefreshJob;
    private volatile int wordListBackgroundKey = Integer.MIN_VALUE;
    /**
     * Ключ контекста, чей готовый список уже отдан воротам показа
     * ({@link ContentAssistSessionReloader#requestGatedShow}) и ждёт правильного скелета
     * текста. {@link Integer#MIN_VALUE} — ничего не ждёт.
     *
     * <p>Раньше здесь был {@code pendingWordListUi} + {@code Display.asyncExec} + слушатель
     * {@code SWT.Paint}. SWT берёт asyncExec по одному и только при пустой очереди сообщений,
     * поэтому показ стоял в FIFO за раскраской большого модуля (лог 11.09.2026: готов в
     * 23:03:59.877, показан в 23:04:06.965).
     */
    private volatile int pendingPublishKey = Integer.MIN_VALUE;
    /**
     * Модельная каретка последнего такта ввода. Воркеру SWT недоступен:
     * {@code resolveWidgetCaret} на фоновом потоке всегда возвращал -1 (SWTException внутри
     * гасился), поэтому все проверки «живой каретки» в Job были мёртвыми, а фильтр окна —
     * всегда пустым.
     */
    private volatile int liveAssistCaret = -1;
    private record LiveAssistPosition(IDocument document, int caret, int contextKey) {}
    private volatile LiveAssistPosition liveAssistPosition;
    /** Причина последнего отказа от фона: нужна вызывающему на UI. */
    private static volatile String lastWordListSkip = ""; //$NON-NLS-1$
    private int wordListFailedKey = Integer.MIN_VALUE;
    private int wordListOpenedKey = Integer.MIN_VALUE;
    /** Сколько раз перезапускали фон после пустого результата для {@link #wordListEmptyRestartKey}. */
    private int wordListEmptyRestartKey = Integer.MIN_VALUE;
    private int wordListEmptyRestarts;
    private static final int WORD_LIST_EMPTY_RESTARTS = 3;
    /** Пауза перед новым Job после пустого фона: 25 мс внутри Job не хватает ресурсу. */
    private static final long WORD_LIST_EMPTY_RETRY_MS = 150L;
    /**
     * Поколение фона словарного списка. Растёт при закрытии окна из‑за устаревшего префикса:
     * уже запущенный Job не должен открывать окно и ставить {@code wordListOpenedKey}.
     */
    private int wordListEpoch;
    /**
     * Показ окна после фонового списка: только фильтр кэша, без {@code fetchDelegateList}
     * и без нового Job на UI-потоке.
     */
    private static final ThreadLocal<Boolean> CACHE_ONLY_COMPUTE = new ThreadLocal<>();
    /** Ctrl+Space (команда Eclipse, не Display KeyDown). Не откладывать список в фон. */
    private static final ThreadLocal<Boolean> CTRL_SPACE_INVOCATION = new ThreadLocal<>();
    /**
     * Один {@code computeCompletionProposals} может зайти в {@link #computeCompletionProposalsImpl}
     * дважды: пустой результат → {@link #awaitMemberStockWhenEmpty} → повтор. Toggle «Фильтр»
     * (Ctrl+Space при открытом popup) должен сработать один раз, иначе первое нажатие
     * ON→OFF→ON (или наоборот) выглядит как «не сработало».
     */
    private static final ThreadLocal<Boolean> FILTER_TOGGLE_CONSUMED = new ThreadLocal<>();

    /**
     * Сколько UI-поток готов ждать фоновый список членов, когда иначе список будет пуст.
     *
     * <p>При Ctrl+Space пользователь явно попросил список и готов подождать; при
     * автооткрытии он всего лишь печатает, и лишнее ожидание там недопустимо.
     */
    private static final long MEMBER_STOCK_WAIT_MANUAL_MS = 1500;
    private static final long MEMBER_STOCK_WAIT_AUTO_MS = 60;

    /** Результат фонового расчёта вместе с контекстом, для которого он посчитан. */
    private record BackgroundStock(int dot, int gen, String receiver, ICompletionProposal[] list,
        java.util.Map<Object, Object> dataEvents, long dependencyRevision, boolean refined, List<String> parentTypes)
    {}

    private record MemberStockParent(IDocument document, int dot, long dependencyRevision, List<String> types) {}
    private MemberStockParent memberStockParent;

    private Job memberStockBackgroundJob;
    /**
     * Точка member-access контекста, для которого построен показываемый сейчас список;
     * -1 — контекст не member-access. По ней видно, что контекст ушёл (фрагмент удалили).
     */
    private volatile int activeMemberAccessDot = -1;
    /** Точка, для которой фоновый расчёт уже идёт; -1 — не идёт. */
    private volatile int memberStockBackgroundDot = -1;
    private volatile int memberStockBackgroundGen = -1;
    /** Поколение для отмены устаревших async-загрузок. */
    private int asyncDelegateLoadGen;

    /** Подготовка типов внутри штатного чтения ресурса фабрикой контекстов EDT. */
    private static final class QueryTypesPreparation implements AutoCloseable
    {
        private static final ThreadLocal<QueryTypesPreparation> CURRENT = new ThreadLocal<>();
        private final QueryTypesPreparation previous = CURRENT.get();
        private final ITextViewer viewer;
        private final int offset;
        private final int memberDot;
        private final SmartContentAssistProcessor processor;
        private boolean prepared;
        private boolean shown;

        QueryTypesPreparation(ITextViewer viewer, int offset, int memberDot, SmartContentAssistProcessor processor)
        {
            this.viewer = viewer;
            this.offset = offset;
            this.memberDot = memberDot;
            this.processor = processor;
            CURRENT.set(this);
        }

        void prepare(org.eclipse.xtext.resource.XtextResource resource)
        {
            if (prepared || org.eclipse.swt.widgets.Display.getCurrent() != null || viewer == null
                || !(viewer.getDocument() instanceof IXtextDocument document))
                return;
            prepared = true;
            long started = System.nanoTime();
            if (memberDot >= 0)
            {
                Expression receiver = resource == null ? null
                    : ReceiverTypeLabel.findReceiverExpression(resource, memberDot, offset);
                BslStructureInsertCommentTypes.prepareMemberCompletionTypes(receiver);
            }
            long memberReady = System.nanoTime();
            BslStructureInsertCommentTypes.refreshQueryTypesForAssist(resource, offset, status ->
            {
                shown = true;
                ContentAssistPopupUi.setRecomputeStatus(viewer, processor, status);
            });
            long queriesReady = System.nanoTime();
            BslTempTableSessions.refreshDocument(document, resource, offset);
            long tablesReady = System.nanoTime();
            BslExpectedTypePremiums.rememberInitialContext(document, offset, resource);
            long finished = System.nanoTime();
            ContentAssistSessionReloader.logAssistTiming(document, "assistContextPreparation", finished, //$NON-NLS-1$
                "offset=" + offset + " memberNs=" + (memberReady - started) //$NON-NLS-1$ //$NON-NLS-2$
                    + " queryNs=" + (queriesReady - memberReady) + " tempTableNs=" + (tablesReady - queriesReady) //$NON-NLS-1$ //$NON-NLS-2$
                    + " expectedTypeNs=" + (finished - tablesReady)); //$NON-NLS-1$
        }

        @Override
        public void close()
        {
            if (previous == null)
                CURRENT.remove();
            else
                CURRENT.set(previous);
            if (shown)
                ContentAssistPopupUi.setRecomputeStatus(viewer, processor, null);
        }
    }

    public SmartContentAssistProcessor(IContentAssistProcessor delegate, String activationChars)
    {
        this.delegate = delegate;
        this.activationChars = activationChars;
        BslNodeLookup.installAssistLeafLookup();
        if (delegate instanceof org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor processor
            && processor.getContextFactory() != null)
        {
            org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext.Factory factory = processor.getContextFactory();
            processor.setContextFactory((viewer, offset, resource) ->
                BslNodeLookup.assistRead(() ->
                {
                    long started = System.nanoTime();
                    QueryTypesPreparation preparation = QueryTypesPreparation.CURRENT.get();
                    if (preparation != null)
                        preparation.prepare(resource);
                    long prepared = System.nanoTime();
                    var contexts = factory.create(viewer, offset, resource);
                    long nativeReady = System.nanoTime();
                    contexts = ContentAssistSessionReloader.ensureVirtualMemberContext(viewer, offset, resource,
                        contexts);
                    contexts = ContentAssistSessionReloader.ensureConstructorContext(viewer, offset, resource, contexts);
                    contexts = ContentAssistSessionReloader.ensureWordSnapshotContext(viewer, offset, resource, contexts);
                    long virtualReady = System.nanoTime();
                    traceDocLinkContexts(offset, resource, contexts);
                    long finished = System.nanoTime();
                    ContentAssistSessionReloader.logAssistTiming(viewer.getDocument(), "assistContextFactory", finished, //$NON-NLS-1$
                        "offset=" + offset + " prepareNs=" + (prepared - started) + " factoryNs=" + (nativeReady - prepared) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            + " virtualNs=" + (virtualReady - nativeReady) + " traceNs=" + (finished - virtualReady)); //$NON-NLS-1$ //$NON-NLS-2$
                    return contexts;
                }));
        }
    }

    private static void traceDocLinkContexts(int offset, org.eclipse.xtext.resource.XtextResource resource,
        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext[] contexts)
    {
        StringBuilder message = new StringBuilder("context-factory") //$NON-NLS-1$
            .append(" thread=").append(Thread.currentThread().getName()) //$NON-NLS-1$
            .append(" offset=").append(offset) //$NON-NLS-1$
            .append(" resource=").append(resource == null ? null : resource.getURI()) //$NON-NLS-1$
            .append(" count=").append(contexts == null ? "null" : Integer.toString(contexts.length)); //$NON-NLS-1$ //$NON-NLS-2$
        if (contexts != null)
        {
            for (var context : contexts)
            {
                message.append(" context=").append(Integer.toHexString(System.identityHashCode(context))); //$NON-NLS-1$
                if (context == null)
                    continue;
                var current = context.getCurrentModel();
                var previous = context.getPreviousModel();
                message.append(" current=").append(current == null ? "-" : current.eClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
                    .append(" previous=").append(previous == null ? "-" : previous.eClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
                    .append(" prefix=").append(ContentAssistDebug.jsonEscapeForLog(context.getPrefix())) //$NON-NLS-1$
                    .append(" replace=").append(context.getReplaceRegion()) //$NON-NLS-1$
                    .append(" firstSet=["); //$NON-NLS-1$
                for (var element : context.getFirstSetGrammarElements())
                {
                    if (element instanceof org.eclipse.xtext.Keyword keyword)
                        message.append('"').append(keyword.getValue()).append('"');
                    else if (element instanceof org.eclipse.xtext.RuleCall call && call.getRule() != null)
                        message.append(call.getRule().getName());
                    else if (element instanceof org.eclipse.xtext.Assignment assignment)
                        message.append(assignment.getFeature());
                    else
                        message.append(element.eClass().getName());
                    message.append(' ');
                }
                message.append(']');
                var node = context.getCurrentNode();
                if (node != null)
                {
                    message.append(" node=").append(node.getClass().getSimpleName()) //$NON-NLS-1$
                        .append(" nodeRange=").append(node.getTotalOffset()).append("..").append(node.getTotalEndOffset()); //$NON-NLS-1$ //$NON-NLS-2$
                    if (node.getGrammarElement() instanceof org.eclipse.xtext.AbstractRule rule)
                        message.append(" rule=").append(rule.getName()); //$NON-NLS-1$
                }
            }
        }
        Global.tempLog("bsl-doc-link-proposals", message.toString()); //$NON-NLS-1$
    }

    public IContentAssistProcessor getDelegate()
    {
        return delegate;
    }

    /**
     * Полный тип выражения из фонового снимка: UI не обращается к модели EDT.
     * Родители строк списка нужны только для виртуального контекста (например, группы
     * общих модулей), для которого снимок не определил тип выражения.
     */
    public String resolveReceiverTypeLabel(IDocument document, int caret)
    {
        MemberStockParent parent = memberStockParent;
        boolean matchesStock = parent != null && parent.document() == document
            && parent.dot() == ReceiverTypeLabel.findMemberAccessDot(document, caret)
            && parent.dependencyRevision() == FunctionReturnTypes.localContextRevision(document);
        List<String> fullTypes = matchesStock ? parent.types() : BslExpectedTypePremiums.parentTypeNamesAt(document, caret);
        if (fullTypes == null)
            return ""; //$NON-NLS-1$
        java.util.LinkedHashSet<String> types = new java.util.LinkedHashSet<>(fullTypes);
        if (types.isEmpty())
        {
            types = collectParentTypesFromProposals(fullListCache);
            if (types.isEmpty())
                types = collectParentTypesFromProposals(memberStockFullList);
        }
        if (types.isEmpty())
            return ""; //$NON-NLS-1$
        if (types.size() == 1)
            return types.iterator().next();
        return "(" + types.size() + ") " + String.join(", ", types); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    /** Несколько родителей именно у строк списка — для пояснения конкретного члена в боковой подсказке. */
    boolean hasSeveralParentTypes()
    {
        java.util.LinkedHashSet<String> types = collectParentTypesFromProposals(fullListCache, true);
        if (types.isEmpty())
            types = collectParentTypesFromProposals(memberStockFullList, true);
        return types.size() > 1;
    }

    private static java.util.LinkedHashSet<String> collectParentTypesFromProposals(
            ICompletionProposal[] proposals)
    {
        return collectParentTypesFromProposals(proposals, false);
    }

    private static java.util.LinkedHashSet<String> collectParentTypesFromProposals(
            ICompletionProposal[] proposals, boolean declaredOwners)
    {
        java.util.LinkedHashSet<String> types = new java.util.LinkedHashSet<>();
        if (proposals == null || proposals.length == 0)
            return types;
        for (ICompletionProposal p : proposals)
        {
            String display = declaredOwners ? SmartCompletionProposal.displayWithDeclaredOwner(p)
                : displayString(unwrapProposal(p));
            if (display == null)
                continue;
            String parentType = extractParentType(display);
            if (parentType == null || parentType.isEmpty())
                continue;
            // Составной тип родителя приходит как "<А, Б>" / "А, Б" — разложить на отдельные
            // имена и убрать дубли между элементами списка.
            String unwrapped = parentType;
            if (unwrapped.length() >= 2 && unwrapped.charAt(0) == '<'
                && unwrapped.charAt(unwrapped.length() - 1) == '>')
            {
                unwrapped = unwrapped.substring(1, unwrapped.length() - 1);
            }
            for (String part : unwrapped.split(",")) //$NON-NLS-1$
            {
                String name = part.trim();
                if (!name.isEmpty())
                    types.add(name);
            }
        }
        return types;
    }

    /**
     * Извлекает часть после {@code ~} в displayString элемента автодополнения.
     * Формат: {@code Имя : ТипЗначения ~ ТипРодителя}
     */
    static String extractParentType(String displayString)
    {
        if (displayString == null)
            return null;
        int tilde = displayString.indexOf('~');
        if (tilde < 0)
            return null;
        String after = displayString.substring(tilde + 1).trim();
        return after.isEmpty() ? null : localizeAssistTypeSegment(after);
    }

    /**
     * Английские имена классов МД в типе и родителе подписи assist → русские
     * ({@code CommonModule.X} → {@code ОбщийМодуль.X}). Имя элемента не трогает.
     */
    static String localizeAssistTypeNames(String display)
    {
        if (display == null || display.isEmpty())
            return display;
        int tilde = display.indexOf(" ~ "); //$NON-NLS-1$
        String head = tilde >= 0 ? display.substring(0, tilde) : display;
        String localizedHead = localizeAssistHeadTypes(head);
        if (tilde < 0)
            return localizedHead;
        String parent = display.substring(tilde + 3).trim();
        String localizedParent = localizeAssistTypeSegment(parent);
        if (localizedHead.equals(head) && localizedParent.equals(parent))
            return display;
        return localizedHead + " ~ " + localizedParent; //$NON-NLS-1$
    }

    private static String localizeAssistHeadTypes(String head)
    {
        int closeParen = head.lastIndexOf(')');
        int searchFrom = closeParen >= 0 ? closeParen + 1 : 0;
        int colonIdx = head.indexOf(':', searchFrom);
        if (colonIdx < 0)
            return head;
        int typeStart = colonIdx + 1;
        while (typeStart < head.length() && head.charAt(typeStart) == ' ')
            typeStart++;
        if (typeStart >= head.length())
            return head;
        String type = head.substring(typeStart);
        String localizedType = localizeAssistTypeSegment(type);
        if (localizedType.equals(type))
            return head;
        return head.substring(0, typeStart) + localizedType;
    }

    /** Тип или родитель assist: {@code CommonModule.X} / {@code <CommonModule.X>} → русские имена классов. */
    static String localizeAssistTypeSegment(String type)
    {
        if (type == null || type.isEmpty())
            return type;
        String trimmed = type.trim();
        if (trimmed.isEmpty())
            return type;
        boolean angled = trimmed.length() >= 2
            && trimmed.charAt(0) == '<'
            && trimmed.charAt(trimmed.length() - 1) == '>';
        String inner = angled ? trimmed.substring(1, trimmed.length() - 1) : trimmed;
        String localized = localizeAssistTypeInner(inner);
        if (localized.equals(inner))
            return trimmed;
        return angled ? '<' + localized + '>' : localized;
    }

    private static String localizeAssistTypeInner(String inner)
    {
        if (inner.indexOf(',') < 0)
            return MdTypeMapping.translateDottedToRu(inner.trim());
        String[] parts = inner.split(","); //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++)
        {
            if (i > 0)
                sb.append(", "); //$NON-NLS-1$
            sb.append(MdTypeMapping.translateDottedToRu(parts[i].trim()));
        }
        return sb.toString();
    }

    /**
     * Имя элемента из штатного display assist EDT: {@code Имя(…) : <Тип> ~ Родитель}.
     * Для smart-фильтра, dedup и прокрутки списка — без типа и квалификатора родителя.
     */
    public static String parseProposalListName(String display)
    {
        if (display == null || display.isEmpty())
            return ""; //$NON-NLS-1$
        int parenIdx = display.indexOf('(');
        String withoutParams = parenIdx >= 0 ? display.substring(0, parenIdx).trim() : display.trim();
        int ownerSep = withoutParams.indexOf(" ~ "); //$NON-NLS-1$
        if (ownerSep >= 0)
            withoutParams = withoutParams.substring(0, ownerSep).trim();
        int colonIdx = withoutParams.indexOf(':');
        String name = colonIdx >= 0 ? withoutParams.substring(0, colonIdx).trim() : withoutParams;
        int dash = name.indexOf(" - "); //$NON-NLS-1$
        if (dash > 0)
            name = name.substring(0, dash).trim();
        return name.isEmpty() ? "" : name; //$NON-NLS-1$
    }

    /** Сигнатура {@code Имя(Параметры)} из display assist (без типа и {@code ~}). */
    static String parseProposalSignature(String display)
    {
        if (display == null || display.isEmpty())
            return ""; //$NON-NLS-1$
        String head = display;
        int ownerSep = head.indexOf(" ~ "); //$NON-NLS-1$
        if (ownerSep >= 0)
            head = head.substring(0, ownerSep).trim();
        int closeParen = head.lastIndexOf(')');
        int searchFrom = closeParen >= 0 ? closeParen + 1 : 0;
        int colonIdx = head.indexOf(':', searchFrom);
        String signature = colonIdx >= 0 ? head.substring(0, colonIdx).trim() : head.trim();
        return signature.isEmpty() ? "" : signature; //$NON-NLS-1$
    }

    /** Имена параметров из сигнатуры EDT (только имена, без типов). */
    static List<String> parseProposalParamNames(String display)
    {
        String signature = parseProposalSignature(display);
        if (signature.isEmpty())
            return java.util.Collections.emptyList();
        int open = signature.indexOf('(');
        if (open < 0)
            return java.util.Collections.emptyList();
        int close = signature.lastIndexOf(')');
        if (close <= open)
            return java.util.Collections.emptyList();
        String inside = signature.substring(open + 1, close).trim();
        if (inside.isEmpty())
            return java.util.Collections.emptyList();
        String[] parts = inside.split(","); //$NON-NLS-1$
        List<String> names = new ArrayList<>(parts.length);
        for (String part : parts)
        {
            String token = part.trim();
            int colon = token.indexOf(':');
            if (colon >= 0)
                token = token.substring(0, colon).trim();
            int eq = token.indexOf('=');
            if (eq >= 0)
                token = token.substring(0, eq).trim();
            if (!token.isEmpty())
                names.add(token);
        }
        return names;
    }

    /**
     * Длинная перегрузка — расширение короткой необязательными параметрами
     * ({@code Метод(A)} + {@code Метод(A, B)}). Пустая сигнатура {@code ()} не схлопывается.
     */
    static boolean isOptionalParamExtension(List<String> shorter, List<String> longer)
    {
        if (shorter == null || longer == null || shorter.isEmpty()
            || shorter.size() >= longer.size())
            return false;
        for (int i = 0; i < shorter.size(); i++)
        {
            if (!shorter.get(i).equals(longer.get(i)))
                return false;
        }
        return true;
    }

    /**
     * Длинная строка — та же сигнатура, что короткая, только с необязательными параметрами.
     * Платформенный метод EDT строит обе строки из одного {@code ParamSet}
     * ({@code createProposalForOneMcoreMethod} получает {@code List.of(paramSet)}): одинаковый
     * {@code ParamSet} — одна сигнатура (в т.ч. {@code Метод()} + {@code Метод(А)}), разные —
     * разные сигнатуры, даже если имена параметров одной — начало другой. Без {@code ParamSet}
     * (методы модулей, ИР) — по именам параметров.
     */
    private static boolean isSameSignatureExtension(ICompletionProposal shorter,
        List<String> shorterParams, ICompletionProposal longer, List<String> longerParams)
    {
        if (!signatureGroupKey(shorter).equals(signatureGroupKey(longer)))
            return false;
        ParamSet a = paramSetSignatureOf(shorter);
        ParamSet b = paramSetSignatureOf(longer);
        if (a != null && b != null)
            return a == b && shorterParams.size() < longerParams.size();
        return isOptionalParamExtension(shorterParams, longerParams);
    }

    /** {@code ParamSet} строки списка; {@code null} — не известен. */
    static ParamSet paramSetSignatureOf(ICompletionProposal proposal)
    {
        return unwrapProposal(proposal) instanceof ConfigurableCompletionProposal cp
            && CtorMinParamsInsert.readSignatureObject(cp) instanceof ParamSet set ? set : null;
    }

    /**
     * Схлопывает min/max перегрузки с необязательными параметрами; разные сигнатуры
     * (другие {@code ParamSet}, другие имена/типы параметров) остаются.
     */
    static List<ICompletionProposal> collapseOptionalParamOverlaps(
        List<ICompletionProposal> batch)
    {
        if (batch == null || batch.size() <= 1)
            return batch;
        logCollapseBatch("H-COLLAPSE", "collapseOptionalParamOverlaps", "batchIn", batch); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        List<ICompletionProposal> emptyPair = tryCollapseEmptyParamPair(batch);
        if (emptyPair != null)
        {
            logCollapseBatch("H-COLLAPSE", "collapseOptionalParamOverlaps", "emptyPairResult", emptyPair); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return emptyPair;
        }
        List<ICompletionProposal> sorted = new ArrayList<>(batch);
        sorted.sort((a, b) -> {
            int ca = parseProposalParamNames(displayString(unwrapProposal(a))).size();
            int cb = parseProposalParamNames(displayString(unwrapProposal(b))).size();
            if (ca != cb)
                return Integer.compare(ca, cb);
            return Integer.compare(batch.indexOf(a), batch.indexOf(b));
        });
        List<ICompletionProposal> kept = new ArrayList<>(sorted.size());
        List<List<String>> keptParams = new ArrayList<>(sorted.size());
        for (ICompletionProposal proposal : sorted)
        {
            List<String> params = parseProposalParamNames(
                displayString(unwrapProposal(proposal)));
            boolean extension = false;
            for (int k = 0; k < kept.size(); k++)
            {
                if (isSameSignatureExtension(kept.get(k), keptParams.get(k), proposal, params))
                {
                    extension = true;
                    break;
                }
            }
            if (!extension)
            {
                kept.add(proposal);
                keptParams.add(params);
            }
        }
        if (kept.size() == batch.size())
            return batch;
        Set<ICompletionProposal> keptSet =
            java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        keptSet.addAll(kept);
        List<ICompletionProposal> ordered = new ArrayList<>(kept.size());
        for (ICompletionProposal original : batch)
        {
            if (keptSet.contains(original))
                ordered.add(original);
        }
        logCollapseBatch("H-COLLAPSE", "collapseOptionalParamOverlaps", "generalResult", ordered); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return ordered;
    }

    /**
     * H-COLLAPSE: identity + replacement-поля каждого proposal в батче схлопывания,
     * чтобы сверить, меняется ли identityHashCode/replacementOffset у оставленного
     * объекта между схлопыванием и реальным apply().
     */
    private static void logCollapseBatch(String hypothesisId, String location, String message,
        List<ICompletionProposal> list)
    {
        if (list == null)
            return;
        StringBuilder sb = new StringBuilder();
        sb.append("{\"size\":").append(list.size()).append(",\"items\":["); //$NON-NLS-1$ //$NON-NLS-2$
        for (int i = 0; i < list.size(); i++)
        {
            if (i > 0)
                sb.append(',');
            ICompletionProposal p = list.get(i);
            ICompletionProposal raw = unwrapProposal(p);
            String disp = displayString(raw);
            sb.append("{\"wrapperIdentity\":").append(System.identityHashCode(p)) //$NON-NLS-1$
                .append(",\"rawIdentity\":").append(System.identityHashCode(raw)) //$NON-NLS-1$
                .append(",\"rawClass\":\"") //$NON-NLS-1$
                .append(ContentAssistDebug.jsonEscapeForLog(raw != null ? raw.getClass().getName() : "null")) //$NON-NLS-1$
                .append("\",\"display\":\"") //$NON-NLS-1$
                .append(ContentAssistDebug.jsonEscapeForLog(disp != null ? disp : "")) //$NON-NLS-1$
                .append('"');
            if (raw instanceof ConfigurableCompletionProposal cp)
            {
                sb.append(",\"replacementOffset\":").append(cp.getReplacementOffset()) //$NON-NLS-1$
                    .append(",\"replacementLength\":").append(cp.getReplacementLength()) //$NON-NLS-1$
                    .append(",\"replacementString\":\"") //$NON-NLS-1$
                    .append(ContentAssistDebug.jsonEscapeForLog(
                        cp.getReplacementString() != null ? cp.getReplacementString() : "")) //$NON-NLS-1$
                    .append('"');
                appendCcpCaretFields(sb, cp);
            }
            sb.append('}');
        }
        sb.append("]}"); //$NON-NLS-1$
        ContentAssistDebug.debugModeLog(hypothesisId, location, message, sb.toString());
    }

    /**
     * H-COLLAPSE / H-POPUP-LIST: caret-метаданные raw CCP для сравнения auto vs Ctrl+Space.
     */
    static void appendCcpCaretFields(StringBuilder sb, ConfigurableCompletionProposal cp)
    {
        if (sb == null || cp == null)
            return;
        String repl = cp.getReplacementString();
        int cursor = cp.getCursorPosition();
        int selStart = cp.getSelectionStart();
        int selLen = cp.getSelectionLength();
        int openParen = repl != null ? repl.indexOf('(') : -1;
        boolean caretInsideParens = openParen >= 0 && cursor == openParen + 1;
        int expectedJfaceCaret = cp.getReplacementOffset() + cursor;
        boolean noLink = cp.getClass().getName().indexOf("NoLinkModel") >= 0; //$NON-NLS-1$
        sb.append(",\"cursorPosition\":").append(cursor) //$NON-NLS-1$
            .append(",\"selectionStart\":").append(selStart) //$NON-NLS-1$
            .append(",\"selectionLength\":").append(selLen) //$NON-NLS-1$
            .append(",\"caretInsideParens\":").append(caretInsideParens) //$NON-NLS-1$
            .append(",\"expectedJfaceCaret\":").append(expectedJfaceCaret) //$NON-NLS-1$
            .append(",\"noLinkModel\":").append(noLink) //$NON-NLS-1$
            .append(",\"linkedMode\":").append(readCcpLinkedMode(cp)); //$NON-NLS-1$
    }

    private static boolean readCcpLinkedMode(ConfigurableCompletionProposal cp)
    {
        try
        {
            java.lang.reflect.Field f = ConfigurableCompletionProposal.class
                .getDeclaredField("linkedMode"); //$NON-NLS-1$
            f.setAccessible(true);
            return f.getBoolean(cp);
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    /**
     * H-POPUP-LIST: строки с {@code Вставить} / method {@code ()} — identity + caret на raw CCP.
     */
    static void logPopupListCaretProbe(String phase, List<ICompletionProposal> list)
    {
        if (list == null || list.isEmpty())
            return;
        StringBuilder sb = new StringBuilder();
        sb.append("{\"phase\":\"").append(ContentAssistDebug.jsonEscapeForLog(phase)) //$NON-NLS-1$
            .append("\",\"size\":").append(list.size()).append(",\"items\":["); //$NON-NLS-1$ //$NON-NLS-2$
        int logged = 0;
        for (int i = 0; i < list.size(); i++)
        {
            ICompletionProposal p = list.get(i);
            ICompletionProposal raw = unwrapProposal(p);
            String disp = displayString(raw);
            String repl = raw instanceof ConfigurableCompletionProposal cp
                ? cp.getReplacementString() : null;
            boolean interesting = (disp != null && disp.indexOf("Вставить") >= 0) //$NON-NLS-1$
                || (repl != null && repl.indexOf("Вставить") >= 0); //$NON-NLS-1$
            if (!interesting)
                continue;
            if (logged > 0)
                sb.append(',');
            logged++;
            sb.append("{\"index\":").append(i) //$NON-NLS-1$
                .append(",\"isSmartWrapper\":").append(p instanceof SmartCompletionProposal) //$NON-NLS-1$
                .append(",\"wrapperIdentity\":").append(System.identityHashCode(p)) //$NON-NLS-1$
                .append(",\"rawIdentity\":").append(System.identityHashCode(raw)) //$NON-NLS-1$
                .append(",\"rawClass\":\"") //$NON-NLS-1$
                .append(ContentAssistDebug.jsonEscapeForLog(
                    raw != null ? raw.getClass().getName() : "null")) //$NON-NLS-1$
                .append("\",\"display\":\"") //$NON-NLS-1$
                .append(ContentAssistDebug.jsonEscapeForLog(disp != null ? disp : "")) //$NON-NLS-1$
                .append('"');
            if (raw instanceof ConfigurableCompletionProposal cp)
            {
                sb.append(",\"replacementOffset\":").append(cp.getReplacementOffset()) //$NON-NLS-1$
                    .append(",\"replacementLength\":").append(cp.getReplacementLength()) //$NON-NLS-1$
                    .append(",\"replacementString\":\"") //$NON-NLS-1$
                    .append(ContentAssistDebug.jsonEscapeForLog(repl != null ? repl : "")) //$NON-NLS-1$
                    .append('"');
                appendCcpCaretFields(sb, cp);
            }
            sb.append('}');
            if (logged >= 4)
                break;
        }
        if (logged == 0)
            return;
        sb.append("]}"); //$NON-NLS-1$
        ContentAssistDebug.debugModeLog("H-POPUP-LIST", "popupListCaretProbe", phase, sb.toString()); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Ровно две перегрузки: {@code Метод()} и {@code Метод(…)} — оставить пустую.
     */
    private static List<ICompletionProposal> tryCollapseEmptyParamPair(
        List<ICompletionProposal> batch)
    {
        if (batch == null || batch.size() != 2)
            return null;
        ICompletionProposal emptyForm = null;
        ICompletionProposal paramForm = null;
        for (ICompletionProposal p : batch)
        {
            int n = parseProposalParamNames(displayString(unwrapProposal(p))).size();
            if (n == 0)
            {
                if (emptyForm != null)
                    return null;
                emptyForm = p;
            }
            else
            {
                if (paramForm != null)
                    return null;
                paramForm = p;
            }
        }
        if (emptyForm == null || paramForm == null)
            return null;
        if (!signatureGroupKey(emptyForm).equals(signatureGroupKey(paramForm)))
            return null;
        // Голое слово (тип «Строка») — не перегрузка метода «Строка(…)».
        if (parseProposalSignature(displayString(unwrapProposal(emptyForm))).indexOf('(') < 0)
            return null;
        ParamSet emptySet = paramSetSignatureOf(emptyForm);
        ParamSet paramSet = paramSetSignatureOf(paramForm);
        if (emptySet != null && paramSet != null && emptySet != paramSet)
            return null;
        return java.util.Collections.singletonList(emptyForm);
    }

    /**
     * Схлопывает optional-перегрузки EDT по dedup-ключу во всём merged-списке
     * (не только в очереди overlap ИР).
     *
     * <p>Оставляет те же объекты proposal (identity), что пришли из EDT — не клонировать
     * и не подменять через повторный {@code createProposals}: иначе теряется
     * {@code BslDocumentListener.DataEvent} для LinkedMode (каретка внутри {@code ()}).
     * In-place путь popup: {@link ContentAssistPopupSync#collapseOptionalOverlapsInVisiblePopup}.
     */
    static List<ICompletionProposal> collapseOptionalEdtOverlapsInMergedList(
        List<ICompletionProposal> merged)
    {
        if (merged == null || merged.isEmpty())
            return merged;
        int typeN = 0;
        for (ICompletionProposal p : merged)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (raw != null
                && "NoLinkModelCompletionProposal".equals(raw.getClass().getSimpleName())) //$NON-NLS-1$
                typeN++;
        }
        // NoLinkModel — не только типы после «Новый», но и строка метода без параметров
        // («Метод()»), поэтому без неё пропускается только подрезка вставки (ждёт замок
        // документа), а схлопывание перегрузок нужно всегда.
        if (typeN == 0)
        {
            for (ICompletionProposal p : merged)
                CtorMinParamsInsert.trimIfNeeded(unwrapProposal(p));
        }
        return collapseSameNameOverlaps(merged);
    }

    /**
     * Схлопывание перегрузок одного имени и родителя без подрезки вставки; слова ИР не трогает.
     * Те же объекты proposal (identity).
     */
    private static List<ICompletionProposal> collapseSameNameOverlaps(
        List<ICompletionProposal> merged)
    {
        if (merged.size() <= 1)
            return merged;
        Map<String, List<ICompletionProposal>> byKey = new LinkedHashMap<>();
        for (ICompletionProposal p : merged)
        {
            // Слова ИР и добавленные премиями — свои, не перегрузки
            if (unwrapProposal(p) instanceof IrCompletionProposal || p instanceof BslAddedWordProposal)
                continue;
            String key = signatureGroupKey(p);
            if (key.isEmpty())
                continue;
            byKey.computeIfAbsent(key.toLowerCase(java.util.Locale.ROOT), k -> new ArrayList<>())
                .add(p);
        }
        Map<String, Set<ICompletionProposal>> keptByKey = new HashMap<>();
        boolean anyCollapsed = false;
        for (Map.Entry<String, List<ICompletionProposal>> entry : byKey.entrySet())
        {
            List<ICompletionProposal> kept = collapseOptionalParamOverlaps(entry.getValue());
            Set<ICompletionProposal> keptSet =
                java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            keptSet.addAll(kept);
            keptByKey.put(entry.getKey(), keptSet);
            if (kept.size() < entry.getValue().size())
                anyCollapsed = true;
        }
        if (!anyCollapsed)
            return merged;
        List<ICompletionProposal> result = new ArrayList<>(merged.size());
        for (ICompletionProposal p : merged)
        {
            if (unwrapProposal(p) instanceof IrCompletionProposal || p instanceof BslAddedWordProposal)
            {
                result.add(p);
                continue;
            }
            String key = signatureGroupKey(p);
            if (key.isEmpty())
            {
                result.add(p);
                continue;
            }
            Set<ICompletionProposal> kept = keptByKey.get(key.toLowerCase(java.util.Locale.ROOT));
            if (kept == null || kept.contains(p))
                result.add(p);
        }
        return result;
    }

    static ICompletionProposal[] collapseOptionalEdtOverlapsArray(ICompletionProposal[] merged)
    {
        if (merged == null || merged.length == 0)
            return merged != null ? merged : EMPTY;
        // Типы после «Новый»: trimAll на 300 пунктах ждёт замок документа
        // (лог 10:30:41 fetch 539 мс → filterAndSort через 1147 мс, показ 2 с).
        int typeN = countNoLinkModelProposals(merged);
        // Только подрезка; схлопывание — всегда (см. collapseOptionalEdtOverlapsInMergedList).
        if (typeN == 0)
            CtorMinParamsInsert.trimAll(merged);
        if (merged.length <= 1)
            return merged;
        List<ICompletionProposal> collapsed =
            collapseOptionalEdtOverlapsInMergedList(java.util.Arrays.asList(merged));
        if (collapsed.size() == merged.length)
            return merged;
        return collapsed.toArray(new ICompletionProposal[collapsed.size()]);
    }

    /** Слово ИР с ведущим амперсандом — аннотация вида {@code &НаКлиенте}. */
    private static boolean isAmpersandIrWord(IrCompletionProposal ir)
    {
        if (ir == null)
            return false;
        String name = ir.getFilterName();
        if (name == null || name.isEmpty())
            name = ir.getWordValue();
        return name != null && !name.isEmpty() && name.charAt(0) == '&';
    }

    /**
     * Аннотации: в списке остаётся строка ИР, а не EDT. Имя ИР содержит амперсанд
     * ({@code &НаКлиенте}), у EDT он вынесен в иконку — при обычном мёрже (строка EDT
     * вместо слова ИР) в списке оставалась подпись без амперсанда.
     */
    private static boolean prefersIrOverDelegate(ICompletionProposal irP)
    {
        return unwrapProposal(irP) instanceof IrCompletionProposal ir && isAmpersandIrWord(ir);
    }

    /** Строки EDT из очереди перекрытия не попадают в список, но и не добавляются повторно. */
    private static void dropDelegateOverlapQueue(Deque<ICompletionProposal> queue,
        Set<ICompletionProposal> placedDelegates)
    {
        while (queue != null && !queue.isEmpty())
            placedDelegates.add(unwrapProposal(queue.removeFirst()));
    }

    private static void mergeDelegateOverlapQueue(Deque<ICompletionProposal> queue,
        List<ICompletionProposal> merged, Set<ICompletionProposal> placedDelegates)
    {
        if (queue == null || queue.isEmpty())
            return;
        List<ICompletionProposal> batch = new ArrayList<>(queue.size());
        while (!queue.isEmpty())
            batch.add(queue.removeFirst());
        for (ICompletionProposal d : collapseOptionalParamOverlaps(batch))
        {
            merged.add(d);
            placedDelegates.add(unwrapProposal(d));
        }
    }

    /**
     * Подпись overlap: сигнатура EDT (имя и параметры), тип и родитель — из ИР.
     */
    static String injectIrTypeIntoEdtDisplay(String edtDisplay, String irTypeLabel,
        String irCalculatedType, String irParentContext)
    {
        if (edtDisplay == null || edtDisplay.isEmpty())
            return edtDisplay;
        String signature = parseProposalSignature(edtDisplay);
        if (signature.isEmpty())
            return edtDisplay;
        String typeSegment = irCalculatedType != null && !irCalculatedType.isEmpty()
            ? IrBslCompletionSupport.wrapAngleType(irCalculatedType)
            : (irTypeLabel != null ? irTypeLabel : ""); //$NON-NLS-1$
        StringBuilder sb = new StringBuilder(signature);
        if (!typeSegment.isEmpty())
            sb.append(" : ").append(typeSegment); //$NON-NLS-1$
        if (irParentContext != null && !irParentContext.isEmpty())
            sb.append(" ~ ").append(irParentContext); //$NON-NLS-1$
        return sb.toString();
    }

    static String filterMatchName(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof IrCompletionProposal ir)
        {
            String word = ir.getWordValue();
            if (word != null && !word.isEmpty())
                return word;
        }
        // Слово целиком: «Если Х.Количество() Тогда», «Новый ОписаниеТипов("Строка")»
        if (raw instanceof BslAddedWordProposal added)
            return added.getWord();
        return parseProposalListName(displayString(raw));
    }

    public void invalidateCache()
    {
        fullListReady = false;
        fullListComplete = false;
        assignFullListCache(EMPTY);
        lastStableEmptyList = EMPTY;
        lastStableDelegateList = EMPTY;
        fullListContextKey = Integer.MIN_VALUE;
        fullListContextReceiver = ""; //$NON-NLS-1$
        memberAccessReloadSeq++;
        memberAccessReloadScheduledSeq = -1;
        cancelDeferredDelegateComputes();
        lastTrackedFilter = ""; //$NON-NLS-1$
        terminalEmptyMemberAccess = false;
        cachedNonObjectDot = -1;
        nonObjectCheckedDot = -1;
        lastNonObjectResult = false;
        clearDelegateSyncProbe();
        irProposals = EMPTY;
        irSnapshotContextKey = Integer.MIN_VALUE;
        delegateListCache = EMPTY;
        irWordsResolved = false;
        irOverlapTypeByKey.clear();
        ContentAssistDebug.log("invalidateCache"); //$NON-NLS-1$
    }

    /** Кэш полного списка уже есть для этой каретки — сессия не должна его сбрасывать. */
    boolean hasReadyFullListCacheForCaret(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        restoreCtorTypeCatalog(doc, caret);
        return isCacheValidForCaret(doc, caret);
    }

    /**
     * Отменяет отложенные {@code createProposals} (async/eager/idle/member-stock).
     *
     * <p>Вызывать вместе с
     * {@link ContentAssistPopupSync#collapseOptionalOverlapsInVisiblePopup}: иначе фоновый
     * {@code delegate.computeCompletionProposals} после in-place collapse снова сделает
     * {@code BslDocumentListener.reset} → {@code DataEvent} map clear → LinkedMode не войдёт,
     * каретка останется в конце {@code Метод();}. Инкремент {@link #memberStockCaptureGen}
     * гасит уже поставленные {@code asyncExec}/{@code timerExec} member-stock.
     */
    void cancelDeferredDelegateComputes()
    {
        cancelIdleFullListLoad();
        cancelEagerFullListLoad();
        cancelAsyncDelegateLoad();
        memberStockCaptureGen++;
    }

    void primeIrSnapshotForDualAssist(IrBslCompletionSupport.Snapshot snapshot)
    {
        applyIrSnapshotData(snapshot);
        applyStockAssistImagesFromDelegate(irProposals, delegateListCache);
    }

    void enterIrOnlyManualMode(int caret)
    {
        irOnlyManualMode = true;
        if (caret >= 0)
            LAST_COMPUTE_CARET.set(caret);
    }

    void exitIrOnlyManualMode()
    {
        irOnlyManualMode = false;
    }

    boolean isIrOnlyManualMode()
    {
        return irOnlyManualMode;
    }

    /** @deprecated use {@link #enterIrOnlyManualMode} */
    void enterLiteralManualIrMode(int caret)
    {
        enterIrOnlyManualMode(caret);
    }

    /** @deprecated use {@link #exitIrOnlyManualMode} */
    void exitLiteralManualIrMode()
    {
        exitIrOnlyManualMode();
    }

    /** @deprecated use {@link #isIrOnlyManualMode} */
    boolean isLiteralManualIrMode()
    {
        return isIrOnlyManualMode();
    }

    static boolean hasTextSelection(ITextViewer viewer)
    {
        Point range = (viewer != null ? viewer.getSelectedRange() : null);
        return ComfortSettings.isReplaceListFiltersEnabled() && range != null && range.y > 0;
    }

    /** Выделение: только перенесённые команды, без подключения ИР и списка EDT. */
    private ICompletionProposal[] computeSelectionProposals(ITextViewer viewer)
    {
        // В литерале preExecute команды уже переключил фильтр. Выделение обрабатывается
        // раньше общей ветки литерала, поэтому признак команды нужно потребить здесь.
        if (RepeatedInvocationDetect.isActive()
            && !ContentAssistSessionReloader.consumeLiteralRepeatFromCommand())
            applyRepeatedFilterToggleOnce();
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        if (assistant != null)
            ContentAssistPopupSync.ensureEmptyListAllowed(assistant, true);
        // Первый расчёт идёт в фоне; пустое окно дождётся обновления готовым снимком.
        return buildWrappedList(BslExpectedTypePremiums.forSelection(viewer));
    }

    /** IR-only список для отложенного ручного assist (literal и др.). */
    private ICompletionProposal[] computeIrOnlyProposals(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret, false);
        rebindIrSnapshotContext();
        String filter = SmartFilterTracker.getCurrentFilter();
        if (!isIrWordsResolvedForContext())
        {
            uiBlockLog("computeIrOnly.empty", "why=irNotResolved caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " irN=" + irProposals.length //$NON-NLS-1$
                + " irCtx=" + irSnapshotContextKey //$NON-NLS-1$
                + " ctx=" + fullListContextKey); //$NON-NLS-1$
            return EMPTY;
        }
        ICompletionProposal[] merged = mergeIrForDisplay(EMPTY);
        if (merged.length == 0)
        {
            uiBlockLog("computeIrOnly.empty", "why=mergeEmpty caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " irN=" + irProposals.length); //$NON-NLS-1$
            return EMPTY;
        }
        ICompletionProposal[] result = applyLiteralSmartFilter(merged, filter);
        uiBlockLog("computeIrOnly", "caret=" + caret + " n=" + result.length //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " irN=" + irProposals.length + " filter=[" + filter + "]"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        auditLiteralComputeReturn(viewer, resolveEditorForLiteralAudit(viewer),
            result.length, "computeReturn", null); //$NON-NLS-1$
        return result;
    }

    boolean isIrWordsResolvedForContext()
    {
        return irWordsResolved && irSnapshotContextKey == fullListContextKey;
    }

    /** ИР snapshot актуален для caret в том же literal (префикс меняется, ctxKey — нет). */
    boolean isIrWordsResolvedForLiteralCaret(ITextViewer viewer, int caret)
    {
        if (!isIrWordsResolvedForContext())
            return false;
        if (viewer == null || caret < 0)
            return false;
        IDocument doc = viewer.getDocument();
        if (doc == null)
            return false;
        return computeFullListContextKey(doc, caret) == fullListContextKey;
    }

    /** Число ИР-предложений в текущем контексте (H37 audit). */
    int resolvedIrProposalCount()
    {
        return isIrWordsResolvedForContext() ? irProposals.length : 0;
    }

    /** ИР-слово, которое мёрж действительно считает парой указанного EDT-предложения. */
    IrCompletionProposal findIrProposalForMergeMatch(ICompletionProposal proposal)
    {
        if (!hasIrProposalsForCurrentContext() || proposal == null)
            return null;
        String key = mergeMatchKey(proposal);
        if (key.isEmpty())
            return null;
        for (ICompletionProposal p : irProposals)
        {
            if (!key.equalsIgnoreCase(mergeMatchKey(p)))
                continue;
            ICompletionProposal raw = unwrapProposal(p);
            if (raw instanceof IrCompletionProposal ir)
                return ir;
        }
        return null;
    }

    /**
     * Подпись overlap-строки EDT после {@code ОписаниеТекущегоСловаАвтодополнения}:
     * тип из ИР, вставка — штатная EDT.
     */
    static boolean applyIrActivatedDisplayToEdtOverlap(ICompletionProposal edt,
        IrCompletionProposal ir, String calculatedType)
    {
        if (edt == null || ir == null)
            return false;
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        if (processor != null)
            processor.putIrOverlapTypeFromIr(dedupKey(edt), ir, calculatedType);
        String edtDisplay = displayString(unwrapProposal(edt));
        String display = injectIrTypeIntoEdtDisplay(edtDisplay, ir.getListTypeLabel(),
            calculatedType, ir.getParentContextType());
        return applyIrDisplayToEdt(edt, display);
    }

    /** Подпись overlap EDT+ИР: сигнатура EDT + тип из кэша (устойчива к пересборке списка). */
    String resolveIrOverlapDisplay(String edtDisplay, String dedupKey)
    {
        if (dedupKey == null || dedupKey.isEmpty() || edtDisplay == null || edtDisplay.isEmpty())
            return null;
        IrOverlapTypeMetadata meta = irOverlapTypeByKey.get(
            dedupKey.toLowerCase(java.util.Locale.ROOT));
        if (meta == null)
            return null;
        return injectIrTypeIntoEdtDisplay(edtDisplay, meta.listTypeLabel,
            meta.calculatedType, meta.parentContextType);
    }

    void putIrOverlapTypeFromIr(String dedupKey, IrCompletionProposal ir, String calculatedType)
    {
        if (dedupKey == null || dedupKey.isEmpty() || ir == null)
            return;
        String key = dedupKey.toLowerCase(java.util.Locale.ROOT);
        IrOverlapTypeMetadata meta = irOverlapTypeByKey.get(key);
        if (meta == null)
        {
            meta = new IrOverlapTypeMetadata(ir.getListTypeLabel(), ir.getParentContextType());
            irOverlapTypeByKey.put(key, meta);
        }
        if (calculatedType != null && !calculatedType.isEmpty())
            meta.calculatedType = calculatedType;
    }

    private void rememberIrOverlapDisplay(ICompletionProposal edt, IrCompletionProposal ir)
    {
        if (edt == null || ir == null)
            return;
        putIrOverlapTypeFromIr(dedupKey(edt), ir, null);
        String edtDisplay = displayString(unwrapProposal(edt));
        if (edtDisplay == null || edtDisplay.isEmpty())
            return;
        String display = injectIrTypeIntoEdtDisplay(edtDisplay, ir.getListTypeLabel(),
            null, ir.getParentContextType());
        applyIrDisplayToEdt(edt, display);
    }

    /** Подпись overlap-строки EDT при merge: начальный тип из таблицы слов ИР. */
    private void applyIrDisplayToEdtOverlap(ICompletionProposal edt, IrCompletionProposal ir)
    {
        rememberIrOverlapDisplay(edt, ir);
    }

    static boolean applyIrDisplayToEdt(ICompletionProposal proposal, String display)
    {
        if (display == null || display.isEmpty())
            return false;
        ICompletionProposal raw = unwrapProposal(proposal);
        if (!(raw instanceof ConfigurableCompletionProposal configurable))
            return false;
        String old = configurable.getDisplayString();
        if (display.equals(old))
            return false;
        configurable.setDisplayString(display);
        return true;
    }

    private void adoptIrTypeForEdtOverlaps(ICompletionProposal[] merged,
        ICompletionProposal[] irList)
    {
        if (merged == null || merged.length == 0 || irList == null || irList.length == 0)
            return;
        java.util.Map<String, IrCompletionProposal> irByKey = new java.util.HashMap<>();
        for (ICompletionProposal p : irList)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (!(raw instanceof IrCompletionProposal ir))
                continue;
            String key = mergeMatchKey(p);
            if (key.isEmpty())
                continue;
            irByKey.putIfAbsent(key.toLowerCase(java.util.Locale.ROOT), ir);
        }
        for (ICompletionProposal p : merged)
        {
            if (unwrapProposal(p) instanceof IrCompletionProposal)
                continue;
            String key = mergeMatchKey(p);
            if (key.isEmpty())
                continue;
            IrCompletionProposal ir = irByKey.get(key.toLowerCase(java.util.Locale.ROOT));
            if (ir != null)
                applyIrDisplayToEdtOverlap(p, ir);
        }
    }

    private void applyIrSnapshotData(IrBslCompletionSupport.Snapshot snapshot)
    {
        if (snapshot == null || snapshot.proposals == null)
            irProposals = EMPTY;
        else
            irProposals = snapshot.proposals;
        irWordsResolved = true;
        irSnapshotContextKey = fullListContextKey;
    }

    /**
     * Применяет snapshot слов ИР и запрашивает обновление popup (сразу или в очередь).
     */
    public void applyIrCompletion(IrBslCompletionSupport.Snapshot snapshot)
    {
        applyIrCompletion(snapshot, true);
    }

    /**
     * @param scheduleRefresh {@code false} — только данные snapshot; refresh отложит вызывающий код
     */
    public void applyIrCompletion(IrBslCompletionSupport.Snapshot snapshot,
        boolean scheduleRefresh)
    {
        if (snapshot == null)
            return;
        int beforeIrN = irProposals.length;
        int beforeFullN = fullListCache.length;
        int incomingIrN = snapshot.proposals != null ? snapshot.proposals.length : 0;
        applyIrSnapshotData(snapshot);
        if (irProposals.length == 0)
        {
            IrCompletionDebug.logApplyIrCompletion(0, "empty"); //$NON-NLS-1$
            if (scheduleRefresh)
                ContentAssistSessionReloader.requestIrPopupRefresh();
            return;
        }
String baseKind;
        ICompletionProposal[] delegateBase;
        boolean clearProbeOnEmptyBase = false;
        if (delegateListCache.length > 0)
        {
            delegateBase = delegateListCache;
            baseKind = "delegate"; //$NON-NLS-1$
        }
        else
        {
            ICompletionProposal[] interim = unwrapStableDelegateBase();
            if (interim.length > 0)
            {
                delegateBase = interim;
                baseKind = "interim"; //$NON-NLS-1$
            }
            else
            {
                delegateBase = EMPTY;
                baseKind = "irOnly"; //$NON-NLS-1$
                clearProbeOnEmptyBase = true;
            }
        }
        // applyStockAssistImagesFromDelegate трогает SWT Image — остаётся на UI-потоке.
        applyStockAssistImagesFromDelegate(irProposals, delegateBase);
        MemberEdtPriorityProfile delegateProfile = isIrAssistOrderingEnabled()
            ? MemberEdtPriorityProfile.analyze(delegateBase)
            : MemberEdtPriorityProfile.NONE;
        // Само слияние+сортировка (до нескольких сотен мс на больших списках) — в фоне,
        // чтобы не блокировать UI-поток (см. mergeIrProposals в логах, median 147ms/max 1881ms).
        int gen = mergeGeneration.incrementAndGet();
        int ctxKeyAtSchedule = fullListContextKey;
        ICompletionProposal[] irProposalsSnapshot = irProposals;
        ICompletionProposal[] delegateBaseSnapshot = delegateBase;
        String baseKindFinal = baseKind;
        boolean clearProbeOnEmptyBaseFinal = clearProbeOnEmptyBase;
        IR_MERGE_EXECUTOR.execute(() -> {
            ICompletionProposal[] merged;
            try
            {
                merged = mergeIrProposalsCore(irProposalsSnapshot, delegateBaseSnapshot,
                    delegateProfile);
            }
            catch (RuntimeException e)
            {
                ContentAssistDebug.log("mergeIrProposalsCore ERROR: " + e.getMessage()); //$NON-NLS-1$
                return;
            }
            org.eclipse.swt.widgets.Display display = org.eclipse.swt.widgets.Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() -> applyMergedFullListCache(gen, ctxKeyAtSchedule, merged,
                baseKindFinal, clearProbeOnEmptyBaseFinal, beforeIrN, beforeFullN, incomingIrN,
                scheduleRefresh));
        });
    }

    /**
     * Применяет результат фонового {@link #mergeIrProposalsCore} на UI-потоке.
     * Если за время вычисления пришёл более новый merge или сменился контекст —
     * результат отбрасывается ({@link #fullListCache} остаётся прежним, popup не дёргается).
     */
    private void applyMergedFullListCache(int gen, int ctxKeyAtSchedule,
        ICompletionProposal[] merged, String baseKind, boolean clearProbeOnEmptyBase,
        int beforeIrN, int beforeFullN, int incomingIrN, boolean scheduleRefresh)
    {
        if (gen != mergeGeneration.get() || ctxKeyAtSchedule != fullListContextKey)
        {
return;
        }
        adoptIrTypeForEdtOverlaps(merged, irProposals);
        fullListCache = merged;
        rebuildDelegateOrderMap();
        fullListReady = true;
        if (clearProbeOnEmptyBase)
            clearDelegateSyncProbe();
        IrCompletionDebug.logApplyIrCompletion(irProposals.length, baseKind);
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
        if (reloader != null && fullListReady && fullListCache.length > irProposals.length)
            reloader.notifyIrMergedFullList(fullListCache.length);
        if (scheduleRefresh)
            ContentAssistSessionReloader.requestIrPopupRefresh();
    }

    boolean hasIrProposalsForCurrentContext()
    {
        return irProposals.length > 0 && irSnapshotContextKey == fullListContextKey;
    }

    boolean shouldRefreshIrPopup()
    {
        return hasIrProposalsForCurrentContext() || isIrWordsResolvedForContext();
    }

    /** H54: текущее число IR-предложений в processor (только диагностика). */
    int diagIrProposalCount()
    {
        return irProposals.length;
    }

    /** H54: размер fullListCache (только диагностика). */
    int diagFullListCacheCount()
    {
        return fullListCache.length;
    }

    /** H66/H70: размер stable delegate cache. */
    int literalStableDelegateCount()
    {
        return lastStableDelegateList.length;
    }

    /** H66: snapshot кэшей для NDJSON. */
    String literalCacheSnapshotJson()
    {
        return "{\"stableN\":" + lastStableDelegateList.length //$NON-NLS-1$
            + ",\"delegateCacheN\":" + delegateListCache.length //$NON-NLS-1$
            + ",\"fullListN\":" + fullListCache.length + "}"; //$NON-NLS-1$
    }

    /** Заполнить stable/delegate cache из видимого popup (literal без ИР). */
    void absorbStableFromPopupProposals(ICompletionProposal[] raw, ITextViewer viewer, int caret)
    {
        if (raw == null || raw.length == 0)
            return;
        rememberInterimDelegateList(raw);
        if (hasIrProposalsForCurrentContext() || isIrWordsResolvedForContext())
            return;
        ICompletionProposal[] stock = stripIrProposals(unwrapProposals(raw));
        if (stock.length > 0)
        {
            assignFullListCache(stock);
            fullListReady = true;
            markDelegateSyncProbed();
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            if (doc != null && literalArgKeyAt(doc, caret) >= 0
                && !isQueryLiteralSegment(doc, caret)
                && !containsOnlyTemplateProposals(stock))
            {
                ICompletionProposal[] existing = literalArgListForCaret(doc, caret);
                if (existing == null || !hasReadyLiteralArgListForCaret(viewer, caret)
                    || stock.length > existing.length)
                {
                    storeLiteralArgList(doc, caret, stock);
                }
            }
        }
}

    void rebindIrSnapshotContext()
    {
        if (irWordsResolved)
            irSnapshotContextKey = fullListContextKey;
    }

    /** После {@link #invalidateCache} и {@link #ensureFullListForContext} — мгновенный snapshot из кэша. */
    void tryRestoreIrSnapshotFromCache(IDocument doc, int caret)
    {
        if (irSnapshotCache == null || doc == null || caret < 0)
        {
            IrCompletionDebug.logSnapshotCache(false, fullListContextKey, -1L);
            return;
        }
        long stamp = doc instanceof IDocumentExtension4 ext4
            ? ext4.getModificationStamp() : -1L;
        if (fullListContextKey != irSnapshotCacheContextKey || stamp != irSnapshotCacheDocStamp)
        {
            IrCompletionDebug.logSnapshotCache(false, fullListContextKey, stamp);
            return;
        }
        IrCompletionDebug.logSnapshotCache(true, fullListContextKey, stamp);
        applyIrCompletion(irSnapshotCache);
    }

    void rememberIrSnapshotCache(IrBslCompletionSupport.Snapshot snapshot, IDocument doc)
    {
        if (snapshot == null)
            return;
        irSnapshotCache = new IrBslCompletionSupport.Snapshot(
            snapshot.caret, snapshot.contextType, snapshot.proposals,
            snapshot.wordsTransferred, snapshot.wordsDisplayed, snapshot.autoOpenSuggested);
        irSnapshotCacheContextKey = fullListContextKey;
        irSnapshotCacheDocStamp = doc instanceof IDocumentExtension4 ext4
            ? ext4.getModificationStamp() : -1L;
    }

    void onAssistSessionContextReady(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        // В литерале не планируем member-stock / async delegate (см. ensureFullListForContext).
        ensureFullListForContext(viewer, doc, caret, false);
        tryRestoreIrSnapshotFromCache(doc, caret);
    }

    /**
     * Автооткрытие после точки: не звать {@code showPossibleCompletions} с пустым
     * кэшем. После первого UI-заполнения экземпляра ({@link #wordListSeededOnUi})
     * показ идёт {@code cachedListOnly}; кэш после «.» — другой контекст и обычно пуст
     * (лог 10.09.2026: {@code autoOpen.begin.edt} + {@code cacheOnly} n=0, окно не открылось).
     * Фон считает членов, окно откроет {@code publishMemberStock}.
     *
     * <p>Первое открытие попапа в экземпляре редактора сюда не входит — оно идёт
     * штатным UI-путём (слушатель DataEvent, сам попап).
     */
    boolean shouldDeferMemberAccessAutoOpen(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
            return false;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot < 0)
            return false;
        if (hasMemberListForDot(dot))
        {
            repairPopupListFromMemberStock(doc, caret);
            if (fullListCache.length == 0)
                assignFullListCache(memberStockFullList);
            fullListContextKey = dot;
            fullListReady = true;
            uiBlockLog("memberAccessDefer", "defer=false why=stockReady caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " cache=" + fullListCache.length + " dot=" + dot); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        if (isCacheValidForCaret(doc, caret) && fullListCache.length > 0)
        {
            uiBlockLog("memberAccessDefer", "defer=false why=cacheReady caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " cache=" + fullListCache.length + " dot=" + dot); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        if (!isMemberStockBackgroundInFlight(dot))
            scheduleMemberStockCapture(viewer, dot);
        uiBlockLog("memberAccessDefer", "defer=true caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " dot=" + dot //$NON-NLS-1$
            + " inFlight=" + isMemberStockBackgroundInFlight(dot)); //$NON-NLS-1$
        return true;
    }

    /**
     * Сразу из {@code documentChanged}: Job.schedule(0) + INTERACTIVE, без
     * {@code Display.timerExec}. Таймер автооткрытия на большом модуле не стреляет
     * секундами (лог 10.09.2026: 12 с только {@code autoOpen.schedule}, Job не стартовал;
     * Ctrl+Space за то же время открыл окно).
     */
    void kickWordListFromDocumentChange(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
        {
            uiBlockLog("wordList.kickDoc.skip", "why=noDoc caret=" + caret); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        liveAssistPosition = new LiveAssistPosition(doc, caret, computeFullListContextKey(doc, caret));
        liveAssistCaret = caret;
        ensureEnvRangesListener(viewer);
        if (isStringLiteralAssistContext(doc, caret))
        {
            uiBlockLog("wordList.kickDoc.skip", "why=literal caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " filter=" + computeIdentifierFilter(doc, caret)); //$NON-NLS-1$
            return;
        }
        int memberDot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (memberDot >= 0)
        {
            abortWordListBackground("memberDot"); //$NON-NLS-1$
            showMemberListAfterDot(viewer, memberDot, caret);
            uiBlockLog("wordList.kickDoc.skip", "why=memberDot caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " dot=" + memberDot + " stock=" + memberStockFullList.length); //$NON-NLS-1$ //$NON-NLS-2$
            return;
        }
        onAssistSessionContextReady(viewer, caret);
        if (restoreReadyWordList(doc, caret))
            return;
        // #region agent log
        uiBlockLog("wordList.kickDoc", "caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " filter=" + computeIdentifierFilter(doc, caret) //$NON-NLS-1$
            + " seeded=" + wordListSeededOnUi); //$NON-NLS-1$
        // #endregion
        // Сразу Job, без Display.asyncExec полного compute: посев списка на UI стоял
        // в той же очереди, что и подсветка большого модуля (~20 с, лог 10.09.2026
        // 22:28: kickDoc → seedUi). Иконки SWT сеет {@link #warmAssistImages} в
        // {@link #warmBslDocumentListener} — это миллисекунды, не полный список.
        if (scheduleWordListInBackground(viewer, doc, caret, caret))
            return;
        // Изоляция DataEvent ещё не встала: первый расчёт в этом редакторе обязан идти
        // на UI (иначе штатный расчёт затрёт DataEvent и сломает LinkedMode). Но и он —
        // только через ворота показа, то есть после правильного скелета текста.
        if ("noGuard".equals(lastWordListSkip)) //$NON-NLS-1$
            ContentAssistSessionReloader.requestGatedFirstUiOpen(viewer, caret);
    }

    /**
     * После «.»: подменить уже открытый словарь списком членов. Если попап слов
     * уже виден, {@code beginCompletionAutoOpen} выходит по {@code popupVisible}
     * и без этого кэш слов так и остаётся на экране.
     *
     * @param caret каретка после правки из события документа: каретка виджета в этот
     *     момент ещё стоит до вставленного текста
     */
    private void showMemberListAfterDot(ITextViewer viewer, int dot, int caret)
    {
        if (hasMemberListForDot(dot))
        {
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            if (doc != null && caret >= 0)
                repairPopupListFromMemberStock(doc, caret);
            if (fullListCache.length == 0)
                assignFullListCache(memberStockFullList);
            fullListContextKey = dot;
            fullListReady = true;
            uiBlockLog("memberList.afterDot", "stock=" + memberStockFullList.length //$NON-NLS-1$ //$NON-NLS-2$
                + " popup=" + isPopupVisible()); //$NON-NLS-1$
            if (ContentAssistSessionReloader.suppressMemberPopupForDotBeforeListedWord(viewer))
                return;
            if (isPopupVisible())
                ContentAssistSessionReloader.refreshPopupIfOpen(caret);
            else
                runWordListOnUi(viewer, null, "member", //$NON-NLS-1$
                    () -> ContentAssistSessionReloader.openPopupForBackgroundMemberList(viewer));
            return;
        }
        scheduleMemberStockCapture(viewer, dot);
    }

    /** Подготовить премию по уже готовым кандидатам; на UI расчёт остаётся фоновым. */
    void prepareAutoOpenPremiums(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        ICompletionProposal[] list = dot >= 0 && memberStockFullListDot == dot
            ? memberStockFullList : isCacheValidForCaret(doc, caret) ? fullListCache : EMPTY;
        list = withLabelProposals(list, doc, caret);
        BslExpectedTypePremiums.ensure(doc, caret, list);
    }

    /**
     * Автооткрытие после буквы: не звать {@code showPossibleCompletions} с пустым списком
     * и не считать делегат на UI. Словарь считает фон; окно откроет {@code publishWordList}.
     */
    boolean prepareWordListAutoOpen(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
            return false;
        if (isStringLiteralAssistContext(doc, caret))
        {
            uiBlockLog("prepareWordListAutoOpen", "defer=true why=literal caret=" + caret); //$NON-NLS-1$ //$NON-NLS-2$
            return true;
        }
        if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return false;
        if (restoreReadyWordList(doc, caret))
            return false;
        restoreCtorTypeCatalog(doc, caret);
        if (isCacheValidForCaret(doc, caret) && fullListCache.length > 0)
        {
            if ((countNoLinkModelProposals(fullListCache) > 0
                    && (!isAfterNewKeyword(doc, caret)
                        || looksLikeConstructorTypeList(fullListCache)))
                || !isAfterNewKeyword(doc, caret))
            {
                // #region agent log
                uiBlockLog("prepareWordListAutoOpen", "defer=false why=cacheReady caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                    + " cache=" + fullListCache.length //$NON-NLS-1$
                    + " filter=" + computeIdentifierFilter(doc, caret)); //$NON-NLS-1$
                // #endregion
                return false;
            }
        }
        int key = computeFullListContextKey(doc, caret);
        if (wordListBackgroundJob != null
            && wordListBackgroundJob.getState() != Job.NONE
            && wordListBackgroundKey == key)
        {
            // #region agent log
            uiBlockLog("prepareWordListAutoOpen", "defer=true why=inFlight caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " key=" + key); //$NON-NLS-1$
            // #endregion
            return true;
        }
        boolean deferred = scheduleWordListInBackground(viewer, doc, caret, caret);
        if (deferred)
        {
            uiBlockLog("prepareWordListAutoOpen", "defer=true why=job caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " filter=" + computeIdentifierFilter(doc, caret)); //$NON-NLS-1$
            return true;
        }
        if (isCacheValidForCaret(doc, caret) && fullListCache.length > 0)
        {
            uiBlockLog("prepareWordListAutoOpen", "defer=false why=cacheAfterSkip caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " cache=" + fullListCache.length); //$NON-NLS-1$
            return false;
        }
        // Skip (literal / ir / noKey / …) раньше означал «считай на UI».
        // В литерале это 0.5–1.5 с на символ (лог 10.09.2026 22:39).
        uiBlockLog("prepareWordListAutoOpen", "defer=true why=noUiCompute caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " filter=" + computeIdentifierFilter(doc, caret) //$NON-NLS-1$
            + " around=\"" + uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
        return true;
    }

    private boolean restoreReadyWordList(IDocument doc, int caret)
    {
        ReadyWordList saved = readyWordList;
        if (saved == null || saved.document() != doc || isAfterNewKeyword(doc, caret)
            || isAmpersandAnnotationFilter(doc, caret) || isStringLiteralAssistContext(doc, caret))
            return false;
        int key = computeFullListContextKey(doc, caret);
        if (saved.key() != key || fullListContextKey != key && fullListContextKey != Integer.MIN_VALUE)
            return false;
        if (isCacheValidForCaret(doc, caret)
            && (restoredReadyWordList || delegateListCache.length >= saved.proposals().length))
            return restoredReadyWordList;
        if (!saved.surroundingText().equals(wordListSurroundingText(doc, key)))
        {
            uiBlockLog("wordList.readySnapshot.skip", "key=" + key + " changedLine=true"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return false;
        }
        rebaseProposalsToWord(doc, caret, saved.proposals());
        BslDataEventGuard.mergeIntoReal(doc, saved.dataEvents());
        fullListContextKey = key;
        fullListContextReceiver = ""; //$NON-NLS-1$
        assignFullListCache(saved.proposals());
        fullListReady = true;
        fullListComplete = true;
        restoredReadyWordList = true;
        ContentAssistPopupSync.invalidateSyncSnapshot();
        uiBlockLog("wordList.readySnapshot.restore", "key=" + key + " n=" + fullListCache.length); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return true;
    }

    void refreshRestoredWordList(ITextViewer viewer, int caret)
    {
        if (!restoredReadyWordList || !isCacheValidForCaret(viewer.getDocument(), caret))
            return;
        restoredReadyWordList = false;
        scheduleWordListModelRefresh(viewer, fullListContextKey, memberStockContextGen, wordListEpoch);
    }

    private void rememberReadyWordList(IDocument doc, int caret, int key,
        ICompletionProposal[] proposals, Map<Object, Object> events)
    {
        if (doc == null || key >= 0 || key == Integer.MIN_VALUE || proposals.length == 0
            || key != computeFullListContextKey(doc, caret) || isAfterNewKeyword(doc, caret)
            || isAmpersandAnnotationFilter(doc, caret) || isStringLiteralAssistContext(doc, caret))
            return;
        List<String> surroundings = wordListSurroundingText(doc, key);
        if (surroundings == null)
            return;
        readyWordList = new ReadyWordList(doc, key, surroundings, unwrapProposals(proposals), events);
        uiBlockLog("wordList.readySnapshot.store", "key=" + key + " n=" + proposals.length); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static List<String> wordListSurroundingText(IDocument doc, int key)
    {
        int anchor = -key - 1;
        try
        {
            var line = doc.getLineInformationOfOffset(anchor);
            int right = computeIdentifierWordEnd(doc, anchor);
            int lineEnd = line.getOffset() + line.getLength();
            return List.of(doc.get(line.getOffset(), anchor - line.getOffset()), doc.get(right, lineEnd - right));
        }
        catch (BadLocationException ignored)
        {
            return null;
        }
    }

    private ICompletionProposal[] unwrapStableDelegateBase()
    {
        if (lastStableDelegateList.length > 0)
            return stripIrProposals(unwrapProposals(lastStableDelegateList));
        if (memberStockFullList.length > 0)
            return stripIrProposals(unwrapProposals(memberStockFullList));
        return EMPTY;
    }

    /**
     * Merge ИР в delegate для popup.
     */
    ICompletionProposal[] mergeIrForDisplay(ICompletionProposal[] delegateBase)
    {
        if (!isIrWordsResolvedForContext() && irProposals.length == 0)
            return collapseOptionalEdtOverlapsArray(
                delegateBase != null ? delegateBase : EMPTY);
        if (irSnapshotContextKey != fullListContextKey)
            return collapseOptionalEdtOverlapsArray(
                delegateBase != null ? delegateBase : EMPTY);
        if (delegateBase == null || delegateBase.length == 0)
        {
            if (isIrWordsResolvedForContext() && irProposals.length > 0)
                return mergeIrProposals(EMPTY);
            return EMPTY;
        }
        if (irProposals.length == 0)
            return collapseOptionalEdtOverlapsArray(delegateBase);
        return mergeIrProposals(delegateBase);
    }

    private ICompletionProposal[] popupListWithIr(ICompletionProposal[] base)
    {
        ICompletionProposal[] unwrapped = unwrapProposals(base != null ? base : EMPTY);
        int baseIrN = countIrProposals(unwrapped);
        ICompletionProposal[] delegateClean = stripIrProposals(unwrapped);
        ICompletionProposal[] merged = mergeIrForDisplay(delegateClean);
        if (merged.length == 0)
            return EMPTY;
        ICompletionProposal[] result = buildDelegateOrderedList(merged);
return result;
    }

    static void clearLastComputeCaret()
    {
        LAST_COMPUTE_CARET.remove();
    }

    /** Только каретка и префикс фильтра (debounced recompute, без idle load). */
    static void primeFilterTrackerOnly(ITextViewer viewer, int caret)
    {
        int widgetCaret = resolveWidgetCaret(viewer);
        if (widgetCaret >= 0)
            caret = widgetCaret;
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        String previous = processor != null
            ? processor.lastTrackedFilter
            : SmartFilterTracker.getCurrentFilter();
        updateFilterTracker(viewer, caret);
        if (processor != null)
        {
            processor.onFilterPrefixChanged(viewer, caret, previous,
                SmartFilterTracker.getCurrentFilter());
            processor.onFilterActivity(viewer);
        }
    }

    /** Каретка, фильтр и сброс контекста кэша (debounced recompute popup). */
    void primeAssistContextForCaret(ITextViewer viewer, int caret)
    {
        int widgetCaret = resolveWidgetCaret(viewer);
        if (widgetCaret >= 0)
            caret = widgetCaret;
        if (isStringLiteralAssistContext(viewer, caret))
            return;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret, isPopupVisible());
    }

    /** Каретка, фильтр и планирование idle-загрузки кэша (compute / старт сессии). */
    static void primeAssistContext(ITextViewer viewer, int caret)
    {
        int widgetCaret = resolveWidgetCaret(viewer);
        if (widgetCaret >= 0)
            caret = widgetCaret;
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        String previous = processor != null
            ? processor.lastTrackedFilter
            : SmartFilterTracker.getCurrentFilter();
        updateFilterTracker(viewer, caret);
        if (isStringLiteralAssistContext(viewer, caret))
            return;
        if (processor != null)
        {
            processor.onFilterPrefixChanged(viewer, caret, previous,
                SmartFilterTracker.getCurrentFilter());
            processor.scheduleEagerFullListLoad(viewer);
            processor.rescheduleIdleFullListLoad(viewer, false);
        }
    }

    /** Каретка в строковом литерале BSL — штатный assist EDT без smart-фильтра Комфорт. */
    static boolean isStringLiteralAssistContext(ITextViewer viewer, int caret)
    {
        return isStringLiteralAssistContext(viewer != null ? viewer.getDocument() : null, caret);
    }

    static boolean isStringLiteralAssistContext(IDocument doc, int caret)
    {
        boolean ixtext = doc instanceof IXtextDocument;
        boolean inLiteral = false;
        if (ixtext && caret >= 0)
            inLiteral = EditEmbeddedTextHandler.isCaretInStringLiteral((IXtextDocument) doc, caret);
        if (ixtext && caret >= 0)
            return inLiteral;
        return false;
    }

    /**
     * Каретка в комментарии BSL — отдельная партиция ({@code __sl_comment}), куда
     * {@link ContentAssistPatcher} ставит наш процессор наравне с кодом. Контекст там плоский:
     * список даёт делегат, а member-access, литерал и ИР-ветки к нему неприменимы — каждая
     * из них обходится по этой проверке.
     */
    static boolean isCommentAssistContext(ITextViewer viewer, int caret)
    {
        return isCommentAssistContext(viewer != null ? viewer.getDocument() : null, caret);
    }

    static boolean isCommentAssistContext(IDocument doc, int caret)
    {
        if (caret < 0 || !(doc instanceof IDocumentExtension3 ext3))
            return false;
        for (String partitioning : ext3.getPartitionings())
        {
            try
            {
                var region = TextUtilities.getPartition(doc, partitioning, caret, false);
                String type = region.getType();
                if (type != null && type.endsWith("_comment")) //$NON-NLS-1$
                {
                    // SL_COMMENT в Bsl.xtext включает перевод строки. Область предыдущей
                    // строки не означает, что каретка в начале следующей тоже в комментарии.
                    boolean sameLine = doc.getLineOfOffset(region.getOffset()) == doc.getLineOfOffset(caret);
                    boolean comment = !"__sl_comment".equals(type) || sameLine; //$NON-NLS-1$
                    if (comment)
                        return true;
                }
            }
            catch (Exception e)
            {
                // партиционирование не настроено на этот документ — пробуем следующее
            }
        }
        return false;
    }

    /** Бывший NDJSON-диагностический выход literal-контекста — no-op. */
    static void debugLiteralContext(ITextViewer viewer, int caret)
    {
    }

    private static void updateFilterTracker(ITextViewer viewer, int caret)
    {
        if (caret < 0)
            return;
        LAST_COMPUTE_CARET.set(caret);
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        SmartFilterTracker.setCurrentFilter(computeIdentifierFilter(doc, caret));
    }

    public boolean isFullListReady()
    {
        return fullListReady;
    }

    public boolean isFullListComplete()
    {
        return fullListComplete;
    }

    /** Отмена idle-загрузки при вводе; полная загрузка — только при пустом фильтре. */
    public void onFilterActivity(ITextViewer viewer)
    {
        cancelIdleFullListLoad();
        if (!fullListComplete && viewer != null
            && SmartFilterTracker.getCurrentFilter().isEmpty())
            rescheduleIdleFullListLoad(viewer, false);
    }

    /**
     * Контекст member-access, для которого показан список, исчез или сместился: точки в
     * позиции {@link #activeMemberAccessDot} больше нет (набранное удалили) либо каретка
     * ушла в другой контекст. Окно с членами прежнего типа в этом случае держать нельзя.
     */
    boolean isMemberAccessContextGone(IDocument doc, int caret)
    {
        int active = activeMemberAccessDot;
        if (active < 0 || doc == null || caret < 0)
            return false;
        // Каретка правее точки и точка на месте — контекст тот же: набор и удаление символов
        // имени члена окно не закрывают. Закрываем только когда удалили саму точку или ушли
        // левее неё. Сравнивать findMemberAccessDot нельзя: в момент documentChanged каретка
        // виджета ещё не сдвинулась, и любое удаление выглядело как смена контекста.
        if (caret <= active)
            return true;
        if (active >= doc.getLength())
            return true;
        try
        {
            return doc.getChar(active) != '.';
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return false;
        }
    }

    private static boolean isPopupVisible()
    {
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        return assistant != null && ContentAssistPopupSync.isPopupVisible(assistant);
    }

    /**
     * Поле выражения: EDT иногда отдаёт только локальные имена ({@code n=9},
     * {@code events=0}) до готовности ресурса. Это не корневой словарь.
     */
    private static boolean isTruncatedInspectRootList(boolean inspect, ICompletionProposal[] list,
        java.util.Map<?, ?> events)
    {
        return inspect && list != null && list.length > 0 && list.length < 50
            && (events == null || events.isEmpty());
    }

    private void markTerminalEmptyMemberAccess(int dot)
    {
        assignFullListCache(EMPTY);
        fullListReady = true;
        fullListComplete = true;
        terminalEmptyMemberAccess = true;
        if (dot >= 0)
            cachedNonObjectDot = dot;
        memberAccessReloadScheduledSeq = memberAccessReloadSeq;
        ContentAssistDebug.log("memberAccess terminal empty dot=" + dot); //$NON-NLS-1$
    }

    private boolean shouldScheduleMemberReload(int dot)
    {
        if (terminalEmptyMemberAccess)
            return false;
        if (dot >= 0 && cachedNonObjectDot == dot)
            return false;
        return true;
    }

    /**
     * @return {@link #EMPTY} если приёмник non-object; {@code null} — продолжать обычный путь
     */
    private ICompletionProposal[] tryTerminalNonObjectMemberAccess(ITextViewer viewer,
        IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return null;
        if (isStringLiteralAssistContext(doc, caret))
            return null;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot < 0)
            return null;
        if (terminalEmptyMemberAccess && cachedNonObjectDot == dot)
            return EMPTY;
        if (dot == nonObjectCheckedDot)
            return lastNonObjectResult ? EMPTY : null;
        // Вспомогательная проверка не должна ждать монитор на UI, в том числе при
        // Ctrl+Space: лог 16.10 23:35 — ожидание Bsl resolve cross references >82 с.
        // После пропуска обычный путь получает список членов из фонового расчёта.
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            return null;
        }
        boolean nonObject = ReceiverTypeLabel.isNonObjectReceiver(doc, dot, caret);
        nonObjectCheckedDot = dot;
        lastNonObjectResult = nonObject;
        if (!nonObject)
            return null;
        markTerminalEmptyMemberAccess(dot);
        return EMPTY;
    }

    /**
     * Без видимого popup: один delegate или фильтр по кэшу; без sync member-capture и reload.
     */
    private ICompletionProposal[] computeProposalsLight(ITextViewer viewer, int offset)
    {
        int caret = resolveInvocationCaret(viewer, offset);
        if (isStringLiteralAssistContext(viewer, caret))
            return computeLiteralPassthrough(viewer, offset, caret);
        primeFilterTrackerOnly(viewer, caret);
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret, false);

        ICompletionProposal[] terminal = tryTerminalNonObjectMemberAccess(viewer, doc, caret);
        if (terminal != null)
            return terminal;
        if (terminalEmptyMemberAccess)
            return EMPTY;

        int probeOffset = resolveDelegateProbeOffset(viewer, offset, caret);
        String filter = SmartFilterTracker.getCurrentFilter();
        boolean smart = SmartAssistFilterState.isSmartFilterEnabled();
        return resolveProposalList(viewer, probeOffset, caret, filter, smart);
    }

    private static void applyStockAssistImagesFromDelegate(
        ICompletionProposal[] irList, ICompletionProposal[] delegateList)
    {
        if (irList == null || irList.length == 0)
            return;
        long t0 = System.nanoTime();
        java.util.Map<String, org.eclipse.swt.graphics.Image> images = new java.util.HashMap<>();
        if (delegateList != null)
        {
            for (ICompletionProposal p : delegateList)
            {
                String key = dedupKey(p);
                if (key.isEmpty() || images.containsKey(key))
                    continue;
                org.eclipse.swt.graphics.Image img = unwrapProposal(p).getImage();
                if (img != null && !img.isDisposed())
                    images.put(key, img);
            }
        }
        for (ICompletionProposal p : irList)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (!(raw instanceof IrCompletionProposal ir))
                continue;
            if (isAmpersandIrWord(ir))
                continue; // амперсанд уже в самом слове — иконка EDT дала бы второй
            org.eclipse.swt.graphics.Image img = images.get(dedupKey(p));
            if (img != null)
                ir.applyStockAssistImage(img);
        }
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
}

    /**
     * In-place фильтр уже показанного списка (member-access без stock recompute).
     * Не трогает кэш; пустой {@code filter} сохраняет порядок и оборачивает подписи для показа.
     */
    ICompletionProposal[] filterProposalsInPlace(ICompletionProposal[] raw, String filter)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;
        if (filter == null || filter.isEmpty() || !SmartAssistFilterState.isSmartFilterEnabled())
            return buildDelegateOrderedList(dropTypedIdentifierGhost(raw));
        return filterAndSort(raw, filter);
    }

    /**
     * Быстрый пересчёт popup по тёплому кэшу; {@code null} — нужен полный {@link #computeForPopupRefresh}.
     */
    /**
     * Обёртка {@link #filterCachedProposalsForPopupImpl}: тем же критерием, что и
     * {@link #computeCompletionProposals}, добавляет бесскобочный {@code Тип} для
     * {@code Новый <Тип>}, когда среди перегрузок есть {@code Тип()} — issue 558. Этот путь
     * обновляет УЖЕ открытый попап (набор букв без пересчёта через computeCompletionProposals),
     * поэтому синтез нужен и здесь отдельно, тем же {@link #synthesizeBareConstructorProposals}.
     */
    ICompletionProposal[] filterCachedProposalsForPopup(ITextViewer viewer, int caret, String filter)
    {
        if (hasTextSelection(viewer))
            return computeSelectionProposals(viewer);
        ICompletionProposal[] result = filterCachedProposalsForPopupImpl(viewer, caret, filter);
        IDocument popupDoc = viewer != null ? viewer.getDocument() : null;
        result = withLabelProposals(result, popupDoc, caret);
        result = withMissingIteratorProposals(result, popupDoc, caret);
        if (result == null || result.length == 0)
        return result;
        return synthesizeBareConstructorProposals(result, popupDoc, caret);

    }

    private ICompletionProposal[] filterCachedProposalsForPopupImpl(ITextViewer viewer, int caret, String filter)
    {
        if (irOnlyManualMode || selectionIrOnlyActive())
        {
            boolean forceFull = selectionForcesIrOnlyFullList();
            ICompletionProposal[] irOnly = mergeIrForDisplay(EMPTY);
            ICompletionProposal[] result = (forceFull || filter == null || filter.isEmpty())
                ? finalizeListForIrAssistDisplay(irOnly)
                : filterAndSort(irOnly, filter);
            debugFilterCachedExit(viewer, caret, filter,
                viewer != null ? viewer.getDocument() : null, irOnly.length, "irOnly", result); //$NON-NLS-1$
            return result;
        }
        if (isStringLiteralAssistContext(viewer, caret)
            && !irOnlyManualMode)
        {
            rebindIrSnapshotContext();
        }
        if (isStringLiteralAssistContext(viewer, caret)
            && !irOnlyManualMode
            && !hasIrProposalsForCurrentContext()
            && !shouldRefreshIrPopup())
        {
            // Сегмент литерала-аргумента без своего списка (например, точка при открытом окне
            // в Тип("СправочникСсылка.")): список прошлого сегмента показывать нельзя — это
            // другой уровень. Список сегмента — в фоне, окно откроет/обновит публикация.
            if (requestLiteralArgListOnMiss(viewer, caret, "filterCached")) //$NON-NLS-1$
                return EMPTY;
            ICompletionProposal[] stock = resolveStockLiteralProposalSource(viewer, caret);
            if (stock.length > 0)
            {
                filter = literalArgFilter(viewer != null ? viewer.getDocument() : null, caret,
                    filter);
                ICompletionProposal[] result;
                if (!SmartAssistFilterState.isSmartFilterEnabled()
                    || filter == null || filter.isEmpty())
                    result = dropTypedIdentifierGhost(stock);
                else
                    result = filterAndSort(stock, filter);
                IDocument doc = viewer != null ? viewer.getDocument() : null;
                debugFilterCachedExit(viewer, caret, filter, doc, stock.length, "stockStable", //$NON-NLS-1$
                    result);
                return result;
            }
            return null;
        }
        if (!SmartAssistFilterState.isSmartFilterEnabled())
            return null;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        restoreCtorTypeCatalog(doc, caret);
        // Ключ сменился (например Метод(|) после member-access) — кэш и «уже зондировали
        // делегат» относятся к прошлому контексту, из них собирать попап нельзя.
        if (doc != null && caret >= 0
            && computeFullListContextKey(doc, caret) != fullListContextKey)
            return null;
        // fullListReady может означать «неполный IR-only merge» (applyMergedFullListCache
        // при готовых словах ИР раньше делегата явно сбрасывает delegateSyncProbed) — тогда
        // не отдаём кэш без шаблонов EDT напрямую, а проваливаемся к веткам с реальным fetch.
        if (isCacheValidForCaret(doc, caret)
            && (!hasIrProposalsForCurrentContext() || isDelegateSyncProbedForContext()))
        {
            ICompletionProposal[] result = filter == null || filter.isEmpty()
                ? finalizeListForIrAssistDisplay(fullListCache)
                : filterAndSort(fullListCache, filter);
            if (result.length == 0 && filter != null && !filter.isEmpty()
                && isAfterNewKeyword(doc, caret)
                && countNoLinkModelProposals(fullListCache) > 0)
            {
                try
                {
                    result = prefixFilterCtorCatalog(fullListCache, filter);
                }
                catch (StackOverflowError t)
                {
                    uiBlockLogThrowable("popup.prefixFallback.crash", t); //$NON-NLS-1$
                    result = EMPTY;
                }
                uiBlockLog("popup.prefixFallback", "filter=" + filter //$NON-NLS-1$ //$NON-NLS-2$
                    + " n=" + result.length); //$NON-NLS-1$
            }
            debugFilterCachedExit(viewer, caret, filter, doc, fullListCache.length, "cache", result); //$NON-NLS-1$
            return result;
        }
        ICompletionProposal[] interim = interimSourceForCaret(doc, caret);
        if (interim != null)
        {
            ICompletionProposal[] merged = mergeIrForDisplay(unwrapProposals(interim));
            ICompletionProposal[] result = filter == null || filter.isEmpty()
                ? finalizeListForIrAssistDisplay(merged)
                : filterAndSort(merged, filter);
            debugFilterCachedExit(viewer, caret, filter, doc, interim.length, "interim", result); //$NON-NLS-1$
            return result;
        }
        if (isDelegateSyncProbedForContext())
        {
            ICompletionProposal[] result;
            String path;
            if (hasIrProposalsForCurrentContext())
            {
                // Мёржим с результатом первого sync-пробника, а не с EMPTY — иначе
                // теряются нативные EDT-шаблоны («Процедура ...» и т.п.).
                ICompletionProposal[] merged = mergeIrForDisplay(unwrapStableDelegateBase());
                result = filter == null || filter.isEmpty()
                    ? finalizeListForIrAssistDisplay(merged)
                    : filterAndSort(merged, filter);
                path = "delegateProbedIr"; //$NON-NLS-1$
            }
            else
            {
                result = filter == null || filter.isEmpty()
                    ? EMPTY
                    : filterAndSort(EMPTY, filter);
                path = "delegateProbed"; //$NON-NLS-1$
            }
            debugFilterCachedExit(viewer, caret, filter, doc, 0, path, result);
            return result;
        }
        return null;
    }

    private ICompletionProposal[] resolveStockLiteralProposalSource(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ICompletionProposal[] literalArg = literalArgListForCaret(doc, caret);
        if (isSortDirectionList(literalArg))
            return literalArg;
        // В литерале с запросом списки EDT к делу не относятся (issue 837).
        if (isQueryLiteralSegment(doc, caret))
            return literalArg != null ? literalArg : EMPTY;
        // Ctrl+Space уже мог получить полноценный список EDT. Нельзя затем стирать
        // его старым фоновым ответом, в котором был только шаблон (488 -> «кстр» -> 0).
        if (literalArg != null && isCacheValidForCaret(doc, caret) && isDelegateSyncProbedForContext()
            && lastStableDelegateList.length > 0
            && !containsOnlyTemplateProposals(lastStableDelegateList)
            && (containsOnlyTemplateProposals(literalArg)
                || lastStableDelegateList.length > literalArg.length))
        {
            storeLiteralArgList(doc, caret, stripIrProposals(unwrapProposals(lastStableDelegateList)));
            literalArg = literalArgListForCaret(doc, caret);
        }
        if (literalArg != null)
            return literalArg;
        if (lastStableDelegateList.length > 0)
            return stripIrProposals(unwrapProposals(lastStableDelegateList));
        ICompletionProposal[] interim = interimSourceForCaret(doc, caret);
        if (interim != null && interim.length > 0)
            return stripIrProposals(unwrapProposals(interim));
        if (delegateListCache.length > 0 && isDelegateSyncProbedForContext())
            return stripIrProposals(unwrapProposals(delegateListCache));
        return EMPTY;
    }

    private void markDelegateSyncProbed()
    {
        delegateSyncProbedContextKey = fullListContextKey;
}

    private void clearDelegateSyncProbe()
    {
        delegateSyncProbedContextKey = Integer.MIN_VALUE;
    }

    private boolean isDelegateSyncProbedForContext()
    {
        return delegateSyncProbedContextKey == fullListContextKey;
    }

    /**
     * Сброс interim-кэша, если префикс заменён (сооб→пусто→мета), а не дописан.
     * Якорь тот же — {@link #computeFullListContextKey} не меняется, delegate-список устаревает.
     */
    private void onFilterPrefixChanged(ITextViewer viewer, int caret, String previous,
                                       String next)
    {
        if (previous == null)
            previous = ""; //$NON-NLS-1$
        if (next == null)
            next = ""; //$NON-NLS-1$

        IDocument doc = viewer != null ? viewer.getDocument() : null;
        String docFilter = computeIdentifierFilter(doc, caret);
        if (!next.equals(docFilter))
        {
            next = docFilter;
            SmartFilterTracker.setCurrentFilter(next);
        }
        previous = lastTrackedFilter;

        if (!next.isEmpty() || !previous.equals(next))
            cancelEagerFullListLoad();

        int dot = doc != null && caret >= 0
            ? ReceiverTypeLabel.findMemberAccessDot(doc, caret) : -1;
        if (!previous.isEmpty() && next.isEmpty() && dot >= 0)
            handleMemberAccessTransition(viewer, caret, dot);

        if (!shouldInvalidateInterimCache(previous, next))
        {
            lastTrackedFilter = next;
            return;
        }
        invalidateInterimListCache(viewer);
        lastTrackedFilter = next;
    }

    /**
     * Сброс interim-кэша: очистка слова или смена первого символа (сооб→мета).
     * Не по «ни один не префикс другого» — даёт ложные срабатывания при гонках каретки.
     */
    private static boolean shouldInvalidateInterimCache(String previous, String next)
    {
        if (next.isEmpty() && !previous.isEmpty())
            return true;
        if (!next.isEmpty() && !previous.isEmpty()
            && Character.toLowerCase(next.charAt(0))
                != Character.toLowerCase(previous.charAt(0)))
            return true;
        return false;
    }

    private void handleMemberAccessTransition(ITextViewer viewer, int caret, int dot)
    {
        SmartFilterTracker.setCurrentFilter(""); //$NON-NLS-1$
        lastTrackedFilter = ""; //$NON-NLS-1$
        lastStableEmptyList = EMPTY;
        lastStableDelegateList = EMPTY;
        fullListReady = false;
        fullListComplete = false;
        // Базу сбрасываем: она посеяна из результата делегата под префиксом и потому урезана.
        assignFullListCache(EMPTY);
        // А запас членов — нет. Он привязан к точке и посчитан без префикса (зонд в dot+1),
        // так что удаление префикса его не обесценивает. Сброс при той же точке означал бы
        // потерю единственного источника: пересчитать его при открытом окне нельзя
        // (блокировка ввода + сброс DataEvent → LinkedMode), и база оставалась бы пустой.
        if (memberStockFullListDot != dot)
            resetMemberStockFullList();
        memberAccessReloadSeq++;
        memberAccessReloadScheduledSeq = -1;
        clearDelegateSyncProbe();
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret);
        if (dot >= 0 && viewer != null)
            scheduleMemberAccessReload(viewer, dot);
        ContentAssistDebug.log("memberAccess transition dot=" + dot + " caret=" + caret); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private void invalidateInterimListCache(ITextViewer viewer)
    {
        lastStableEmptyList = EMPTY;
        lastStableDelegateList = EMPTY;
        clearDelegateSyncProbe();
        if (viewer != null && !fullListComplete)
            scheduleEagerFullListLoad(viewer);
    }

    /** Полный список у якоря (без префикса) — для delegateOrderMap и штатного priority. */
    void scheduleEagerFullListLoad(ITextViewer viewer)
    {
        if (viewer == null || fullListComplete)
            return;
        if (!SmartAssistFilterState.isSmartFilterEnabled())
            return;
        String prefix = SmartFilterTracker.getCurrentFilter();
        if (prefix != null && !prefix.isEmpty())
        {
return;
        }
        org.eclipse.swt.widgets.Control widget = viewer.getTextWidget()
            instanceof org.eclipse.swt.widgets.Control
            ? (org.eclipse.swt.widgets.Control) viewer.getTextWidget()
            : null;
        if (widget == null || widget.isDisposed())
            return;
        org.eclipse.swt.widgets.Display display = widget.getDisplay();
        if (display == null || display.isDisposed())
            return;
        if (pendingEagerLoadTask != null)
            return;

        final int contextKey = fullListContextKey;
        final int cancelGen = eagerLoadCancelGen;
        pendingEagerLoadTask = () -> {
            pendingEagerLoadTask = null;
            if (cancelGen != eagerLoadCancelGen)
                return;
            if (widget.isDisposed() || fullListComplete || contextKey != fullListContextKey)
                return;
            String livePrefix = SmartFilterTracker.getCurrentFilter();
            if (livePrefix != null && !livePrefix.isEmpty())
                return;
            scheduleAsyncDelegateLoad(viewer);
        };
        display.asyncExec(pendingEagerLoadTask);
    }

    private void cancelEagerFullListLoad()
    {
        // Выходим без лога если реально нечего отменять.
        // Старое условие "&& eagerLoadCancelGen == 0" пропускало все повторные вызовы после
        // первой отмены: eagerLoadCancelGen уже > 0, поэтому каждый из 5-6 вызовов на символ
        // уходил в Files.writeString на UI-потоке даже при pendingEagerLoadTask == null.
        if (pendingEagerLoadTask == null)
            return;
        eagerLoadCancelGen++;
        pendingEagerLoadTask = null;
}

    /** Отложенная загрузка полного списка на UI-потоке (не в hot path ввода). */
    public void scheduleLoadFullListCache(ITextViewer viewer)
    {
        if (fullListComplete && fullListCache.length > 0)
            return;
        int caret = resolveWidgetCaret(viewer);
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret);
        rescheduleIdleFullListLoad(viewer, false);
    }

    @Override
    public ICompletionProposal[] computeCompletionProposals(ITextViewer viewer, int offset)
    {
        {
        long tUi = System.nanoTime();
        boolean firstPopup = !wordListSeededOnUi;
        ICompletionProposal[] result = EMPTY;
        try
        {
        if (hasTextSelection(viewer))
        {
            result = computeSelectionProposals(viewer);
            return result;
        }
        dropMemberCachesOnOtherModuleChange(viewer != null ? viewer.getDocument() : null);
        refreshMemberReceiverTypes(viewer);

        result = computeCompletionProposalsImpl(viewer, offset);
        // В комментарии пустой список — это просто «нет подходящих типов»: ни ИР,
        // ни ожидания фонового списка членов (точка в тексте комментария — не
        // member-access, ждать там нечего, а ожидание держит UI до 1,5 с).
        if ((result == null || result.length == 0)
            && !isCommentAssistContext(viewer, resolveInvocationCaret(viewer, offset)))
        {
            if (hasIrProposalsForCurrentContext())
                result = popupListWithIr(EMPTY);
            else
                result = awaitMemberStockWhenEmpty(viewer, offset, result);
        }
        result = synthesizeBareConstructorProposals(result,
            viewer != null ? viewer.getDocument() : null, offset);

        result = queryParametersOnly(viewer, offset, result);
        IDocument document = viewer != null ? viewer.getDocument() : null;
        int caret = resolveInvocationCaret(viewer, offset);
        result = withLabelProposals(result, document, caret);
        result = withMissingIteratorProposals(result, document, caret);

        // После схлопывания перегрузок и штатного расчёта могут остаться исходные EDT proposal.
        // Перевод типов в подписи нужен при любом режиме фильтра и порядка ИР.
        if (ComfortSettings.isReplaceListFiltersEnabled() && result != null)
        {
            result = result.clone();
            for (int i = 0; i < result.length; i++)
            {
                if (result[i] != null && !(result[i] instanceof SmartCompletionProposal))
                {
                    result[i] = wrapProposal(result[i]);
                }
            }
        }
        result = NaparnikAssistRow.withRow(
            dropTemplateTypesInLiteral(viewer, resolveInvocationCaret(viewer, offset), result));
        return result;
        }
        finally
        {
        // Ставим изоляцию DataEvent сразу, как только штатный слушатель EDT появился.
        // Он создаётся лениво внутри первого же расчёта, а без изоляции фоновый расчёт
        // запускать нельзя — до этой строки перенос в фон не включался никогда.
        if (viewer != null)
            BslDataEventGuard.install(viewer.getDocument());
        FILTER_TOGGLE_CONSUMED.remove();
        int docLen = -1;
        int filterLen = 0;
        int dot = -1;
        try
        {
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            if (doc != null)
            {
                docLen = doc.getLength();
                String filter = computeIdentifierFilter(doc, offset);
                filterLen = filter == null ? 0 : filter.length();
                dot = ReceiverTypeLabel.findMemberAccessDot(doc, offset);
            }
        }
        catch (RuntimeException ignored)
        {
        }
        // #region agent log
        IDocument logDoc = viewer != null ? viewer.getDocument() : null;
        uiBlockLog("computeCompletionProposals", //$NON-NLS-1$
            "ms=" + ((System.nanoTime() - tUi) / 1_000_000L) //$NON-NLS-1$
                + " off=" + offset //$NON-NLS-1$
                + " n=" + (result == null ? -1 : result.length) //$NON-NLS-1$
                + " popup=" + isPopupVisible() //$NON-NLS-1$
                + " docLen=" + docLen //$NON-NLS-1$
                + " filterLen=" + filterLen //$NON-NLS-1$
                + " filter=" + (logDoc != null ? computeIdentifierFilter(logDoc, offset) : "") //$NON-NLS-1$ //$NON-NLS-2$
                + " around=\"" + uiBlockAround(logDoc, offset) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
                + " dot=" + dot //$NON-NLS-1$
                + " irN=" + irProposals.length //$NON-NLS-1$
                + " seeded=" + wordListSeededOnUi //$NON-NLS-1$
                + " cache=" + fullListCache.length //$NON-NLS-1$
                + " ctx=" + fullListContextKey //$NON-NLS-1$
                + " manual=" + ManualInvocationDetect.isActive() //$NON-NLS-1$
                + " inLiteral=" + isStringLiteralAssistContext(logDoc, offset) //$NON-NLS-1$
                + " cacheOnly=" + Boolean.TRUE.equals(CACHE_ONLY_COMPUTE.get()) //$NON-NLS-1$
                + " firstPopup=" + firstPopup //$NON-NLS-1$
                + " caller=" + uiBlockCaller()); //$NON-NLS-1$
        // #endregion
        // В каталог — полный кэш, не отфильтрованный return (лог 10:40:09 n=11).
        IDocument rememberDoc = viewer != null ? viewer.getDocument() : null;
        if (rememberDoc != null && !Boolean.TRUE.equals(CACHE_ONLY_COMPUTE.get()))
        {
            int rememberCaret = resolveInvocationCaret(viewer, offset);
            rememberCtorTypeCatalog(rememberDoc, rememberCaret, fullListCache);
        }
        }
        }
    }

    /**
     * Пустой список после точки — дожидаемся фонового расчёта членов прямо здесь.
     *
     * <p>Штатный расчёт после точки с набранным префиксом всегда возвращает 0 — окно не
     * откроется, и показать фоновый результат потом уже некому: {@code refreshPopupIfOpen}
     * работает только с открытым окном, а открывать его из публикации нельзя — показ
     * запускает новый расчёт, тот снова пуст, и получается бесконечный цикл (замер
     * 05.09.2026: 538 витков за секунду). Поэтому значение отдаём <b>внутри того же
     * расчёта</b>, до {@code return}: зациклиться тут нечему.
     *
     * <p>Ждём только когда альтернатива — пустой список. При открытом окне сюда не заходим:
     * там список не пуст, обновление идёт как раньше, асинхронно.
     *
     * @return список из фонового расчёта либо {@code fallback}, если ждать нечего или не
     *     дождались.
     */
    private ICompletionProposal[] awaitMemberStockWhenEmpty(ITextViewer viewer, int offset,
                                                            ICompletionProposal[] fallback)
    {
        if (memberStockAwaitInProgress || !ComfortSettings.isReplaceListFiltersEnabled())
            return fallback;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || offset < 0 || offset > doc.getLength())
            return fallback;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, offset);
        if (dot < 0 || isStringLiteralAssistContext(doc, offset))
            return fallback;
        if (dot == memberStockWaitFailedDot)
            return fallback;
        // Автооткрытие не join'ит фон на UI: окно откроет publishMemberStock
        // (cachedListOnly). Иначе 60 мс join поверх уже идущего Job.
        if (!ManualInvocationDetect.isActive())
            return fallback;
        boolean manual = true;
        long budgetMs = MEMBER_STOCK_WAIT_MANUAL_MS;
        long t0 = System.nanoTime();
        AwaitOutcome outcome = awaitBackgroundStock(viewer, dot, budgetMs);
        boolean got = outcome == AwaitOutcome.GOT;
        long waitMs = (System.nanoTime() - t0) / 1_000_000L;
        ICompletionProposal[] result = fallback;
        // Помечаем точку «ждать нечего» только если расчёт ЗАВЕРШИЛСЯ пустым. По таймауту
        // помечать нельзя: фон ещё работает (повторы идут с шагом 25 мс) и вполне может
        // ответить — иначе после одного долгого раза мы бы перестали ждать навсегда.
        if (outcome == AwaitOutcome.EMPTY)
            memberStockWaitFailedDot = dot;
        if (got)
        {
            memberStockAwaitInProgress = true;
            try
            {
                result = computeCompletionProposalsImpl(viewer, offset);
            }
            finally
            {
                memberStockAwaitInProgress = false;
            }
        }
        return result == null || result.length == 0 ? fallback : result;
    }

    /**
     * Дожидается фонового расчёта для точки {@code dot} и публикует его результат.
     *
     * <p>Забирать результат из полей, а не ждать {@code asyncExec}: пока UI-поток стоит в
     * {@code join}, очередь дисплея не крутится и публикация из неё не выполнится никогда.
     *
     * @return {@link AwaitOutcome#GOT} — список есть; {@link AwaitOutcome#EMPTY} — расчёт
     *     завершился и членов нет; {@link AwaitOutcome#TIMEOUT} — не дождались, фон ещё идёт.
     */
    private AwaitOutcome awaitBackgroundStock(ITextViewer viewer, int dot, long budgetMs)
    {
        if (hasMemberStock(dot))
            return AwaitOutcome.GOT;
        long deadline = System.nanoTime() + budgetMs * 1_000_000L;
        // Расчёт мог и не стартовать (например, окно уже было открыто на прошлом такте) —
        // запускаем сами, иначе ждать нечего.
        scheduleMemberStockCapture(viewer, dot);
        boolean jobFinished = false;
        while (System.nanoTime() < deadline)
        {
            if (takeBackgroundStock(viewer, dot))
                return AwaitOutcome.GOT;
            Job job = memberStockBackgroundJob;
            if (job == null)
            {
                jobFinished = true;
                break;
            }
            long leftMs = (deadline - System.nanoTime()) / 1_000_000L;
            if (leftMs <= 0)
                break;
            try
            {
                job.join(leftMs, null);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                break;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException ignored)
            {
                // задание отменили — результат заберём, если он всё же появился
            }
            if (takeBackgroundStock(viewer, dot))
                return AwaitOutcome.GOT;
            if (job.getState() == Job.NONE && memberStockBackgroundJob == job)
            {
                jobFinished = true;
                break;
            }
        }
        if (hasMemberStock(dot))
            return AwaitOutcome.GOT;
        return jobFinished ? AwaitOutcome.EMPTY : AwaitOutcome.TIMEOUT;
    }

    /** Чем кончилось ожидание фонового списка членов. */
    private enum AwaitOutcome
    {
        /** Список членов получен. */
        GOT,
        /** Расчёт завершился, членов для этой точки нет. */
        EMPTY,
        /** Бюджет вышел, расчёт ещё идёт. */
        TIMEOUT
    }

    /**
     * Уносит первичный штатный расчёт словарного списка из такта нажатия в фоновый Job.
     *
     * <p>Считаем <b>через selection-прокси</b>, как и список членов. Это обязательно: Xtext
     * в {@code ParserBasedContentAssistContextFactory.initializeAndAdjustCompletionOffset}
     * спрашивает у вьюера выделение, и настоящий вьюер уходит в {@code StyledText} — с
     * фонового потока это {@code SWTException: Invalid thread access}.
     *
     * <p><b>Полнота не приносится в жертву.</b> Если фон вернул пусто, тот же расчёт делается
     * синхронно — по ЖИВОЙ каретке, а не по запомненной. Короче имеющегося кэш не
     * перезаписываем.
     *
     * @return {@code true}, если расчёт унесён в фон и вызывающий должен вернуть пустой
     *     список <b>на этот такт</b>.
     */
    private boolean scheduleWordListInBackground(ITextViewer viewer, IDocument doc, int offset,
                                                 int caret)
    {
        return scheduleWordListInBackground(viewer, doc, offset, caret, 0L);
    }

    private boolean scheduleWordListInBackground(ITextViewer viewer, IDocument doc, int offset,
                                                 int caret, long delayMs)
    {
        if (memberStockAwaitInProgress || doc == null || caret < 0)
            return wordListSkip("state"); //$NON-NLS-1$
        if (!(doc instanceof IXtextDocument xtextDocument))
            return wordListSkip("nonXtext"); //$NON-NLS-1$
        // Ctrl+Space оставляем как был: там пользователь явно попросил список и ждёт его
        // сейчас, а откладывание дало бы задержку окна на ровном месте.
        if (ManualInvocationDetect.isActive())
            return wordListSkip("manual"); //$NON-NLS-1$
        // Слушатель DataEvent — {@link #warmBslDocumentListener}, без delegate.compute на UI.
        // Member-access живёт своей механикой (запас членов, ожидание, закрытие окна) —
        // сюда его не пускаем, иначе два механизма будут спорить за один контекст.
        if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return wordListSkip("memberAccess"); //$NON-NLS-1$
        int liveCaret = resolveWidgetCaret(viewer);
        if (liveCaret >= 0 && liveCaret != caret
            && ReceiverTypeLabel.findMemberAccessDot(doc, liveCaret) >= 0)
            return wordListSkip("liveMemberOrDot"); //$NON-NLS-1$
        if (isStringLiteralAssistContext(doc, caret))
            return wordListSkip("literal"); //$NON-NLS-1$
        if (hasIrProposalsForCurrentContext())
            return wordListSkip("ir"); //$NON-NLS-1$
        restoreCtorTypeCatalog(doc, caret);
        final int key = fullListContextKey;
        if (key == Integer.MIN_VALUE)
            return wordListSkip("noKey"); //$NON-NLS-1$
        if (key == wordListFailedKey)
            return wordListSkip("failedKey"); //$NON-NLS-1$
        if (key == wordListOpenedKey)
        {
            // Окно по этому якорю уже открывали. Повтор (после закрытия) не должен
            // идти на UI: кэш часто уже стёрт invalidateCache. Снимаем метку и
            // запускаем фон снова. Пока идёт показ из publish (CACHE_ONLY), сюда
            // не заходим. Типы после «Новый» не пересчитываем: повторный зонд на
            // ';' отдаёт локальные имена и перетирает каталог.
            if (countNoLinkModelProposals(fullListCache) > 0
                && (!isAfterNewKeyword(doc, caret)
                    || looksLikeConstructorTypeList(fullListCache)))
                return wordListSkip("alreadyOpenedTypes"); //$NON-NLS-1$
            wordListOpenedKey = Integer.MIN_VALUE;
        }
        if (countNoLinkModelProposals(fullListCache) > 0
            && isCacheValidForCaret(doc, caret)
            && (!isAfterNewKeyword(doc, caret)
                || looksLikeConstructorTypeList(fullListCache)))
            return wordListSkip("cacheHasTypes"); //$NON-NLS-1$
        if (wordListBackgroundJob != null
            && wordListBackgroundJob.getState() != Job.NONE
            && wordListBackgroundKey == key)
        {
            uiBlockLog("scheduleWordListInBackground", "reuse inFlight key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                + " caret=" + caret); //$NON-NLS-1$
            return true;
        }
        if (pendingPublishKey == key)
        {
            uiBlockLog("scheduleWordListInBackground", "reuse pendingUi key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                + " caret=" + caret); //$NON-NLS-1$
            return true;
        }
        // Слушатель DataEvent и addDisposeListener создаёт EDT только в первом
        // createProposals. С Job это NPE/SWTException (лог 17:13/17:17). Прогрев — на UI,
        // без самого compute.
        warmBslDocumentListener(viewer);
        // Без изоляции фоновый расчёт затирает DataEvent (ломается LinkedMode), поэтому
        // первый расчёт в редакторе идёт на UI — его закажет вызывающий.
        if (!BslDataEventGuard.install(doc))
        {
            return wordListSkip("noGuard"); //$NON-NLS-1$
        }
        if (wordListBackgroundJob != null)
        {
            wordListBackgroundJob.cancel();
            wordListBackgroundJob = null;
            wordListEpoch++;
        }
        org.eclipse.swt.custom.StyledText text = viewer.getTextWidget();
        if (text != null && text.isDisposed())
            text = null;
        org.eclipse.swt.widgets.Display display = text != null ? text.getDisplay() : null;
        if (display == null)
            return wordListSkip("noDisplay"); //$NON-NLS-1$
        ContentAssistSessionReloader.armShowGate(viewer);
        wordListBackgroundKey = key;
        final int gen = memberStockContextGen;
        final int epoch = wordListEpoch;
        var choiceProject = BslExpectedTypePremiums.projectOf(viewer instanceof SourceViewer source
            ? ContentAssistSessionReloader.forViewer(source) : null);
        // Слово набирают вплотную перед уже стоящей «.» — это не точка, набранная вдогонку.
        final boolean dotAhead = isDotAt(doc, caret);
        final boolean inspectJob = DebugInspectorHook.isInspectExpressionViewer(viewer);



        Job job = new Job("SCAP word list") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                uiBlockLog("wordListBackground.run", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                    + " canceled=" + monitor.isCanceled() //$NON-NLS-1$
                    + " seeded=" + wordListSeededOnUi); //$NON-NLS-1$
                Thread worker = Thread.currentThread();
                int workerPriority = worker.getPriority();
                raiseAssistWorkerPriority(worker);
                BslXtextDocumentHook.markAssistBackground(true);
                // Дождавшись замка, считать уже незачем, если контекст сменился (точка).
                DELEGATE_STALE_CHECK.set(() -> epoch != wordListEpoch
                    || gen != memberStockContextGen);
                BslExpectedTypePremiums.beginInitialContextRead();
                boolean passiveModel = ContentAssistSessionReloader.supportsAssistSnapshot(xtextDocument);
                Runnable resumeCallers = !passiveModel && !inspectJob
                    && ContentAssistSessionReloader.hasPeekRead(xtextDocument)
                    ? ContentAssistSessionReloader.deferCallersAndValidationForAssist(xtextDocument)
                    : () -> {};
                try
                {
                ICompletionProposal[] raw = EMPTY;
                java.util.Map<Object, Object> events = java.util.Collections.emptyMap();
                int attempts = 0;
                int lastProbe = offset;
                // «Новый <тип>»: список типов зависит только от контекстов компиляции,
                // поэтому он считается один раз на набор и лежит в общем каталоге.
                boolean ctorProbe = false;
                boolean provisionalModel = false;
                String ctorKey = null;
                // Сначала compute без waitResource: readOnlyForContentAssist на воркере
                // давал StackOverflow (лог 23:01 и раньше). Пустой ответ — короткий sleep.
                while (attempts < MEMBER_STOCK_BG_ATTEMPTS)
                {
                    if (monitor.isCanceled() || epoch != wordListEpoch
                        || gen != memberStockContextGen)
                        return Status.CANCEL_STATUS;
                    IDocument liveNow = viewer.getDocument();
                    int liveNowCaret = liveAssistCaret;
                    if (isOrdinaryWordListStaleForLiveCaret(liveNow, liveNowCaret, dotAhead))
                    {
                        uiBlockLog("wordListBackground.abort", "why=liveMemberDot"); //$NON-NLS-1$ //$NON-NLS-2$
                        return Status.CANCEL_STATUS;
                    }
                    attempts++;
                    int probe = offset;
                    boolean wordProbe = false;
                    IDocument live = viewer.getDocument();
                    if (live != null && key < 0)
                    {
                        int anchor = -key - 1;
                        if (anchor < 0)
                            anchor = 0;
                        // Зонд в НАЧАЛЕ идентификатора: у EDT пустой префикс, а при пустом
                        // префиксе Xtext (isValidProposal) пропускает всё — приходит полный
                        // список. Зонд на последней букве («мет») отдаёт 2–30 пунктов.
                        //
                        // Каретка — та, с которой задание запущено, а не живая: от зонда
                        // зависит, для какого префикса EDT посчитает список. Живая каретка
                        // уезжает, пока задание считает, и список получался для одного
                        // места, а показывался для другого.
                        //
                        // Исключение — «&…» (директива компиляции): зонд на начале & отдаёт
                        // общий словарь модуля, а не НаКлиенте/НаСервере. Нужна каретка
                        // задания (offset), где EDT уже отдаёт аннотации.
                        ctorProbe = isAfterNewKeyword(live, offset);
                        if (isAmpersandAnnotationFilter(live, offset))
                            probe = offset;
                        else if (ctorProbe)
                            // На первой букве имени («Новый Масс|ив») EDT отдаёт локальные
                            // имена, не типы. Этот список длиннее каталога и затирает его.
                            probe = ctorTypeProbeOffset(live, offset);
                        else
                        {
                            probe = anchor;
                            wordProbe = true;
                        }
                    }
                    lastProbe = probe;
                    // Полный список типов для этого набора контекстов компиляции уже
                    // посчитан — к EDT не ходим вовсе.
                    if (ctorProbe && ctorKey == null)
                        ctorKey = ctorCatalogContextKey(offset);
                    CachedProposals cached = ctorCatalogGet(ctorKey);
                    if (cached != null && cached.list().length > 0)
                    {
                        uiBlockLog("ctorCatalog.hit", "key=" + ctorKey //$NON-NLS-1$ //$NON-NLS-2$
                            + " n=" + cached.list().length //$NON-NLS-1$
                            + " events=" + cached.dataEvents().size()); //$NON-NLS-1$
                        raw = cached.list();
                        // Записи DataEvent идут вместе со списком: без них EDT при вставке
                        // не поднимет LinkedMode (каретка не встанет между скобок).
                        events = cached.dataEvents();
                        break;
                    }
                    try
                    {
                        final int probeOffset = probe;
                        final int probeAttempt = attempts;
                        provisionalModel |= !ContentAssistSessionReloader.isModelCurrent(doc, wordProbe);
                        // Как у списка членов: достаточно готового префикса до зонда.
                        // Хвост набираемого слова не должен заставлять ждать всю очередь sync.
                        java.util.function.BooleanSupplier stale = () -> monitor.isCanceled()
                            || epoch != wordListEpoch || gen != memberStockContextGen || display.isDisposed();
                        java.util.function.Supplier<ICompletionProposal[]> calculate = () -> BslDataEventGuard.runIsolated(
                            () -> computeMemberStockViaSelectionProxy(viewer, probeOffset));
                        if (passiveModel && ctorProbe)
                            raw = ContentAssistSessionReloader.tryComputeConstructorSnapshot(
                                xtextDocument, probeOffset, -key - 1, stale, calculate);
                        else if (passiveModel)
                            raw = ContentAssistSessionReloader.tryComputeOnReadyAssistSnapshot(
                                xtextDocument, probeOffset, wordProbe, stale, calculate);
                        else
                            raw = ContentAssistSessionReloader.withWordModelReady(
                                xtextDocument, probeOffset, wordProbe, stale, calculate);
                        provisionalModel |= !ContentAssistSessionReloader.isModelCurrent(doc, wordProbe);
                        events = BslDataEventGuard.drainIsolated(doc);
                        if (passiveModel && raw == null)
                        {
                            if (stale.getAsBoolean() || wordListBackgroundJob != this)
                                return Status.CANCEL_STATUS;
                            schedule(ASSIST_SNAPSHOT_RETRY_MS);
                            return Status.OK_STATUS;
                        }
                        if (ctorKey != null && raw != null && countNoLinkModelProposals(raw) > 0)
                        {
                            ctorCatalogPut(ctorKey, unwrapProposals(raw), events);
                            uiBlockLog("ctorCatalog.fill", "key=" + ctorKey //$NON-NLS-1$ //$NON-NLS-2$
                                + " n=" + raw.length //$NON-NLS-1$
                                + " types=" + countNoLinkModelProposals(raw)); //$NON-NLS-1$
                        }
                    }
                    catch (Exception | LinkageError e)
                    {
                        // Отмена от EDT: новый расчёт пометил документ устаревшим
                        // (cancelReaders → setOutdated), и наш расчёт бросил отмену на
                        // ближайшей проверке. Повторять НЕЛЬЗЯ: повтор снова отменит
                        // чужой расчёт, и ожидания копятся друг на друге.
                        if (isCanceledByNewerRequest(e))
                        {
                            uiBlockLog("wordListBackground.canceled", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                                + " attempt=" + attempts); //$NON-NLS-1$
                            return Status.CANCEL_STATUS;
                        }
                        raw = EMPTY;
                    }
                    // Язык запросов (документ не BSL) с начала уже набранного слова отдаёт
                    // пусто, а с каретки — список (лог #1003: «Валюты, докум» — 0 против 112).
                    // Зонд в начале слова нужен BSL ради полного списка; здесь — каретка.
                    if ((raw == null || raw.length == 0) && lastProbe != offset
                        && !ContentAssistSessionReloader.hasPeekRead(doc)
                        && !monitor.isCanceled() && epoch == wordListEpoch && gen == memberStockContextGen)
                    {
                        try
                        {
                            final int caretProbe = offset;
                            raw = ContentAssistSessionReloader.withMemberModelReady(xtextDocument, caretProbe,
                                () -> monitor.isCanceled() || epoch != wordListEpoch || gen != memberStockContextGen,
                                () -> BslDataEventGuard.runIsolated(
                                    () -> computeMemberStockViaSelectionProxy(viewer, caretProbe)));
                            events = BslDataEventGuard.drainIsolated(doc);
                            lastProbe = caretProbe;
                        }
                        catch (Exception | LinkageError e)
                        {
                            if (isCanceledByNewerRequest(e))
                                return Status.CANCEL_STATUS;
                            raw = EMPTY;
                        }
                    }
                    // Список кэшируется и дальше только фильтруется: эхо слова на момент расчёта
                    // убираем здесь, по живому слову его потом уже не узнать (issue 1003).
                    raw = dropQueryTextEcho(doc, lastProbe, raw);
                    // mode == 2 — штатный расчёт отдал второй проход: полный проход
                    // (mode 1) вернул пусто, а второй даёт лишь то, что не зависит от
                    // режима. Такой список брать за словарь нельзя: замер 12.09.2026
                    // 15:12 — 34 пункта без «Сообщить» вместо 1783, окно не открылось.
                    boolean secondPass = delegateAssistMode() == 2;
                    if (secondPass)
                    {
                        // #region agent log
                        uiBlockLog("wordListBackground.secondPass", "attempt=" + attempts //$NON-NLS-1$ //$NON-NLS-2$
                            + " n=" + (raw == null ? -1 : raw.length)); //$NON-NLS-1$
                        // #endregion
                    }
                    if (raw != null && raw.length > 0 && !secondPass
                        && !isTruncatedInspectRootList(inspectJob, raw, events))
                        break;
                    if (attempts < MEMBER_STOCK_BG_ATTEMPTS)
                    {
                        try
                        {
                            Thread.sleep(MEMBER_STOCK_BG_RETRY_MS);
                        }
                        catch (InterruptedException e)
                        {
                            Thread.currentThread().interrupt();
                            return Status.CANCEL_STATUS;
                        }
                    }
                }
                final ICompletionProposal[] result = raw == null ? EMPTY : raw;
                if (monitor.isCanceled() || epoch != wordListEpoch || gen != memberStockContextGen)
                    return Status.CANCEL_STATUS;
                final java.util.Map<Object, Object> dataEvents = events;
                ICompletionProposal[] popup = result;
                String popupFilter = ""; //$NON-NLS-1$
                IDocument liveDoc = viewer.getDocument();
                if (result.length > 0 && liveDoc != null)
                {
                    BslExpectedTypePremiums.prepareInitialPremiums(liveDoc, lastProbe, result, choiceProject);
                    // Фильтр и ghost-каретка — по зонду задания. По живой каретке список
                    // выходил «почти правильным»: на UI он проходил сверку префикса и
                    // попадал в окно вместе с позициями замены для другого места.
                    popupFilter = computeIdentifierFilter(liveDoc, lastProbe);
                    GHOST_DOC.set(liveDoc);
                    GHOST_CARET.set(Integer.valueOf(lastProbe));
                    try
                    {
                        // Первый показ использует готовый снимок. Новый снимок пересортирует открытый список.
                        long tFilter = System.nanoTime();
                        popup = popupFilter.isEmpty()
                            ? buildDelegateOrderedList(result, true) : filterAndSort(result, popupFilter, true);
                        uiBlockLog("wordListBackground.filter", //$NON-NLS-1$
                            "ms=" + ((System.nanoTime() - tFilter) / 1_000_000L) //$NON-NLS-1$
                                + " raw=" + result.length + " n=" + popup.length //$NON-NLS-1$ //$NON-NLS-2$
                                + " filter=" + popupFilter + " deferExpectedType=true"); //$NON-NLS-1$ //$NON-NLS-2$
                    }
                    finally
                    {
                        GHOST_DOC.remove();
                        GHOST_CARET.remove();
                    }
                }
                final ICompletionProposal[] popupList = popup;
                final String popupFilterFinal = popupFilter;
                final int probeOffset = lastProbe;
                uiBlockLog("wordList.done", "n=" + result.length //$NON-NLS-1$ //$NON-NLS-2$
                    + " key=" + key + " epoch=" + epoch //$NON-NLS-1$ //$NON-NLS-2$
                    + " probe=" + lastProbe); //$NON-NLS-1$
                IDocument liveAfter = viewer.getDocument();
                int liveAfterCaret = liveAssistCaret;
                if (monitor.isCanceled() || epoch != wordListEpoch
                    || isOrdinaryWordListStaleForLiveCaret(liveAfter, liveAfterCaret, dotAhead))
                {
                    uiBlockLog("wordListBackground.abort", "why=staleBeforePublish"); //$NON-NLS-1$ //$NON-NLS-2$
                    return Status.CANCEL_STATUS;
                }
                pendingPublishKey = key;
                // Пустой префикс + известный набор контекстов = список годен любому слову
                // в этом наборе, а не только набранному.
                final String ctorEnvKey = ctorKey;
                final boolean refreshOnCurrentModel = provisionalModel && !ctorProbe;
                final boolean completeWordList = passiveModel && !provisionalModel && !ctorProbe
                    && probeOffset == -key - 1;
                runWordListOnUi(viewer, display, "word", //$NON-NLS-1$
                    () -> {
                        {
                            publishWordList(viewer, key, gen, epoch, result,
                                dataEvents, popupList, popupFilterFinal, probeOffset, ctorEnvKey);
                            if (completeWordList && epoch == wordListEpoch && gen == memberStockContextGen)
                                rememberReadyWordList(viewer.getDocument(), resolveWidgetCaret(viewer), key,
                                    result, dataEvents);
                            if (refreshOnCurrentModel && epoch == wordListEpoch && gen == memberStockContextGen)
                                scheduleWordListModelRefresh(viewer, key, gen, epoch);
                        }
                    });
                return Status.OK_STATUS;
                }
                catch (StackOverflowError e)
                {
                    uiBlockLog("wordListBackground.soe", "key=" + key); //$NON-NLS-1$ //$NON-NLS-2$
                    return Status.CANCEL_STATUS;
                }
                finally
                {
                    BslExpectedTypePremiums.endInitialContextRead();
                    DELEGATE_STALE_CHECK.remove();
                    BslXtextDocumentHook.markAssistBackground(false);
                    restoreAssistWorkerPriority(worker, workerPriority);
                    resumeCallers.run();
                }
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        wordListBackgroundJob = job;
        ContentAssistSessionReloader.deferCallersAndValidationForAssistJob(xtextDocument, job);
        job.schedule(Math.max(0L, delayMs));
        // #region agent log
        uiBlockLog("scheduleWordListInBackground", "key=" + key + " caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " delayMs=" + delayMs + " prio=INTERACTIVE seeded=" + wordListSeededOnUi); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        return true;
    }

    /**
     * Воркер только кладёт результат. Показывают ворота скелета
     * ({@link ContentAssistSessionReloader#requestGatedShow}): UI-таймер, который ждёт,
     * пока свёртки применены, а кадр текста дорисован.
     *
     * <p>{@code Display.asyncExec} тут был неверным приёмом: SWT выполняет асинхронные
     * задачи по одной и только когда очередь сообщений пуста, поэтому показ стоял в FIFO
     * за раскраской большого модуля — 7 с в логе 11.09.2026 (готов 23:03:59.877, показан
     * 23:04:06.965). Слушатель {@code SWT.Paint} той же болезнью болел с другой стороны:
     * пока модуль не перерисовывался, показывать было некому.
     */
    private void runWordListOnUi(ITextViewer viewer, org.eclipse.swt.widgets.Display display,
        String kind, Runnable action)
    {
        if (action == null)
            return;
        if (ContentAssistSessionReloader.requestGatedShow(viewer, kind, action))
            return;
        // Вьюер без сессии Комфорта (не редактор модуля) — прежний путь.
        boolean onUi = display != null
            ? display.getThread() == Thread.currentThread()
            : org.eclipse.swt.widgets.Display.getCurrent() != null;
        if (onUi)
            action.run();
        else if (display != null && !display.isDisposed())
            display.asyncExec(action);
    }

    /** Идёт ли фоновый расчёт списка: ворота показа держат таймер, пока он не кончился. */
    boolean isAssistBackgroundInFlight()
    {
        if (wordListModelRefreshJob != null && wordListModelRefreshJob.getState() != Job.NONE)
            return true;
        if (cacheOnlyRefetchJob != null && cacheOnlyRefetchJob.getState() != Job.NONE)
            return true;
        if (pendingPublishKey != Integer.MIN_VALUE)
            return true;
        if (wordListBackgroundJob != null && wordListBackgroundJob.getState() != Job.NONE)
            return true;
        // Список литерала тоже: пока он ждёт догоняющий разбор, таймер иначе встаёт, а
        // будить его из фона — asyncExec, который стоит за перерисовкой тысяч аннотаций
        // после того же разбора (лог 15.10.2026 09:17: список готов, показан через 14 с).
        if (literalArgBusy)
            return true;
        return memberStockBackgroundJob != null
            && memberStockBackgroundJob.getState() != Job.NONE;
    }

    /**
     * Расчёт отменён более новым запросом.
     *
     * <p>Токен отмены у EDT свой: {@code readOnlyForContentAssist} начинается с
     * {@code BslXtextDocument.cancelReaders} → {@code setOutdated(true)}, а это
     * {@code CancelIndicator} Xtext — идущий расчёт на ближайшей проверке бросает
     * {@code OperationCanceledException}. Такой ответ нельзя путать с «список пуст»:
     * повтор после отмены снова отменит чужой расчёт, и ожидания лягут друг на друга.
     */
    private static boolean isCanceledByNewerRequest(Throwable error)
    {
        for (Throwable t = error; t != null; t = t.getCause())
        {
            if (t instanceof org.eclipse.core.runtime.OperationCanceledException
                || t instanceof InterruptedException)
                return true;
            String name = t.getClass().getName();
            if (name.endsWith("OperationCanceledException") //$NON-NLS-1$
                || name.endsWith("CancellationException")) //$NON-NLS-1$
                return true;
            if (t.getCause() == t)
                break;
        }
        return false;
    }

    /** Расчёт для набираемого символа — самый срочный счёт в системе. */
    private static void raiseAssistWorkerPriority(Thread worker)
    {
        try
        {
            worker.setPriority(Thread.MAX_PRIORITY);
        }
        catch (RuntimeException ignored)
        {
            // приоритет — лишь пожелание планировщику, отказ не влияет на результат
        }
    }

    /** Поток из общего пула Jobs: приоритет вернуть, иначе он утечёт в чужие задания. */
    private static void restoreAssistWorkerPriority(Thread worker, int priority)
    {
        try
        {
            worker.setPriority(priority);
        }
        catch (RuntimeException ignored)
        {
            // см. raiseAssistWorkerPriority
        }
    }

    /** Отказ от переноса в фон с указанием причины — чтобы не гадать по пустому логу. */
    private static boolean wordListSkip(String reason)
    {
        lastWordListSkip = reason;
        // #region agent log
        uiBlockLog("wordListSkip", "why=" + reason); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        return false;
    }

    /**
     * На воркере: дождаться актуальной модели без notify/подсветки. Тот же вызов, что
     * {@code isNonObjectReceiver} перед расчётом членов. Без него {@code compute} с
     * фонового потока возвращает null.
     */
    private static void waitContentAssistResource(IDocument doc)
    {
        if (!(doc instanceof IXtextDocument xdoc))
            return;
        long t0 = System.nanoTime();
        try
        {
            ContentAssistSessionReloader.readOnlyForContentAssist(xdoc, resource -> {
                if (resource != null)
                    resource.getContents();
                return Boolean.TRUE;
            });
        }
        catch (Exception | LinkageError ignored)
        {
        }
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        uiBlockLog("wordListBackground.waitResource", "ms=" + ms); //$NON-NLS-1$ //$NON-NLS-2$
    }

    void abortWordListBackground(String why)
    {
        if (wordListModelRefreshJob != null)
            wordListModelRefreshJob.cancel();
        if (cacheOnlyRefetchJob != null)
            cacheOnlyRefetchJob.cancel();
        boolean hadJob = wordListBackgroundJob != null;
        boolean hadPending = pendingPublishKey != Integer.MIN_VALUE;
        pendingPublishKey = Integer.MIN_VALUE;
        wordListBackgroundKey = Integer.MIN_VALUE;
        if (wordListBackgroundJob != null)
        {
            wordListBackgroundJob.cancel();
            wordListBackgroundJob = null;
        }
        wordListEpoch++;
        if (hadJob || hadPending)
            uiBlockLog("wordList.abort", "why=" + why + " epoch=" + wordListEpoch); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    /**
     * Окно закрыто из‑за устаревшего префикса: тот же якорь списка можно открыть снова.
     * {@link #ensureFullListForContext} ключи не сбрасывает — иначе цикл publish→show.
     */
    void releaseWordListOpenGuard(String why)
    {
        if (wordListModelRefreshJob != null)
            wordListModelRefreshJob.cancel();
        if (cacheOnlyRefetchJob != null)
            cacheOnlyRefetchJob.cancel();
        wordListEpoch++;
        wordListOpenedKey = Integer.MIN_VALUE;
        wordListFailedKey = Integer.MIN_VALUE;
        wordListBackgroundKey = Integer.MIN_VALUE;
        pendingPublishKey = Integer.MIN_VALUE;
        if (wordListBackgroundJob != null)
        {
            wordListBackgroundJob.cancel();
            wordListBackgroundJob = null;
        }
    }

    /**
     * Каретка уже после {@code .} или на точке — словарный Job буквы не должен открывать окно.
     * «На точке» — это точка, набранная вдогонку: запомненная каретка ещё не сдвинулась.
     *
     * @param dotAhead «.» стояла справа от каретки ещё при запуске расчёта (слово набирают
     *     перед готовой точкой) — тогда она расчёт не бракует
     */
    private static boolean isOrdinaryWordListStaleForLiveCaret(IDocument doc, int caret,
                                                               boolean dotAhead)
    {
        if (doc == null || caret < 0)
            return false;
        if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return true;
        return !dotAhead && isDotAt(doc, caret);
    }

    private static boolean isDotAt(IDocument doc, int offset)
    {
        try
        {
            return doc != null && offset >= 0 && offset < doc.getLength()
                && doc.getChar(offset) == '.';
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    /**
     * Текст запроса после {@code &}: в списке только параметры. Ключевые слова и прочие имена
     * QL отбрасываются, как и параметр, равный набранному слову (QL видит в тексте и его:
     * {@code &С} → «С»). Пусто — окно не открывается ({@code showEmptyList=false}).
     * Вызывать на выходе каждого пути, наполняющего окно: расчёт, пересчёт и кэш окна.
     */
    static ICompletionProposal[] queryParametersOnly(ITextViewer viewer, int offset,
                                                     ICompletionProposal[] list)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || list == null || list.length == 0)
            return list;
        try
        {
            return dropQueryTextEcho(doc, offset,
                dropTypedEcho(list, computeIdentifierFilter(doc, offset)));
        }
        catch (RuntimeException e)
        {
            return list;
        }
    }

    /**
     * Слово, которое язык запросов предлагает только потому, что его сейчас набирают: QL берёт в
     * список и имена из текста запроса, а там уже стоит недописанное слово (issue 1003). Как у
     * встроенного языка ({@code ЗаполнитьЛокальныеСвойстваИМетодыПоТексту} → частота
     * {@code Родитель.Член} в {@link BslExpectedTypePremiums}): считаются вхождения полного пути
     * слова у каретки без комментариев и строк, минус само вхождение у каретки. Других нет —
     * предложение с этим именем убирается. Только документ языка запросов (не BSL): у литерала
     * в модуле текст запроса — не весь документ.
     */
    static ICompletionProposal[] dropQueryTextEcho(IDocument doc, int offset, ICompletionProposal[] list)
    {
        if (doc == null || list == null || list.length == 0 || offset < 0
            || ContentAssistSessionReloader.hasPeekRead(doc) || !isQueryProposalList(list))
            return list;
        int[] range = identifierRangeAtCaret(doc, offset);
        if (range == null || range[1] <= range[0])
            return list;
        try
        {
            String word = doc.get(range[0], range[1] - range[0]);
            if (word.isEmpty() || word.charAt(0) == '&')
                return list;
            // Полный путь: «Родитель.Родитель.Слово» — как родительский контекст у встроенного языка.
            int pathStart = range[0];
            while (pathStart > 0 && doc.getChar(pathStart - 1) == '.')
            {
                int p = pathStart - 1;
                while (p > 0 && isFilterChar(doc.getChar(p - 1)) && doc.getChar(p - 1) != '&')
                    p--;
                if (p == pathStart - 1)
                    break;
                pathStart = p;
            }
            String path = doc.get(pathStart, range[1] - pathStart);
            String clean = BslExpectedTypePremiums.withoutCommentsAndStrings(doc.get());
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                "(?<![\\p{L}\\p{N}_.&])" + java.util.regex.Pattern.quote(path) + "(?![\\p{L}\\p{N}_])", //$NON-NLS-1$ //$NON-NLS-2$
                java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE).matcher(clean);
            while (matcher.find())
                if (matcher.start() != pathStart)
                    return list;
            java.util.List<ICompletionProposal> kept = new java.util.ArrayList<>(list.length);
            for (ICompletionProposal p : list)
                if (!word.equalsIgnoreCase(stripAllServicePrefixes(filterMatchName(unwrapProposal(p)))))
                    kept.add(p);
            return kept.size() == list.length ? list : kept.toArray(new ICompletionProposal[0]);
        }
        catch (Exception e)
        {
            return list;
        }
    }

    private static ICompletionProposal[] dropTypedEcho(ICompletionProposal[] list, String filter)
    {
        if (list == null || list.length == 0 || filter == null || !filter.startsWith("&") //$NON-NLS-1$
            || !isQueryProposalList(list))
            return list;
        String typed = stripAllServicePrefixes(filter);
        if (typed.isEmpty())
            return list;
        Image paramImage = queryParameterImage(list);
        java.util.List<ICompletionProposal> kept = new java.util.ArrayList<>(list.length);
        for (ICompletionProposal p : list)
        {
            if (typed.equalsIgnoreCase(stripAllServicePrefixes(p.getDisplayString())))
                continue;
            if (paramImage != null && unwrapProposal(p).getImage() != paramImage)
                continue;
            kept.add(p);
        }
        return kept.size() == list.length ? list : kept.toArray(new ICompletionProposal[0]);
    }

    private static boolean isQueryProposalList(ICompletionProposal[] list)
    {
        for (ICompletionProposal p : list)
            if (unwrapProposal(p).getClass().getName().startsWith("com._1c.g5.v8.dt.ql.")) //$NON-NLS-1$
                return true;
        return false;
    }

    /**
     * Иконка параметра запроса — та же, с которой {@code QlProposalProvider} создаёт предложения
     * параметров ({@code com._1c.g5.v8.dt.ql.ui/obj16/parameter.png}, ключевые слова идут с другой).
     * Берётся из {@code QlUiPlugin.getImage} через загрузчик бандла самого предложения;
     * {@code null} — не удалось, тогда список не фильтруется.
     */
    private static Image queryParameterImage(ICompletionProposal[] list)
    {
        for (ICompletionProposal p : list)
        {
            if (unwrapProposal(p).getClass().getName().startsWith("com._1c.g5.v8.dt.ql.")) //$NON-NLS-1$
                return queryParameterIcon();
        }
        return null;
    }

    /** Иконка параметра запроса из {@code QlUiPlugin}; {@code null} — бандл недоступен. */
    private static Image queryParameterIcon()
    {
        org.osgi.framework.Bundle bundle = org.eclipse.core.runtime.Platform.getBundle("com._1c.g5.v8.dt.ql.ui"); //$NON-NLS-1$
        if (bundle == null)
            return null;
        try
        {
            Class<?> plugin = bundle.loadClass("com._1c.g5.v8.dt.internal.ql.ui.QlUiPlugin"); //$NON-NLS-1$
            Object img = plugin.getMethod("getImage", String.class) //$NON-NLS-1$
                .invoke(null, "com._1c.g5.v8.dt.ql.ui/obj16/parameter.png"); //$NON-NLS-1$
            return img instanceof Image i ? i : null;
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            return null;
        }
    }

    private static String stripAllServicePrefixes(String s)
    {
        String t = s == null ? "" : s.trim(); //$NON-NLS-1$
        while (!t.isEmpty() && (t.charAt(0) == '&' || t.charAt(0) == '#' || t.charAt(0) == '~'))
            t = t.substring(1).trim();
        return t;
    }

    /** UI-показ по уже посчитанному кэшу: без делегата и без нового фонового Job. */
    static void runWithCachedListOnly(Runnable action)
    {
        CACHE_ONLY_COMPUTE.set(Boolean.TRUE);
        try
        {
            action.run();
        }
        finally
        {
            CACHE_ONLY_COMPUTE.remove();
        }
    }

    static void markCtrlSpaceInvocation()
    {
        CTRL_SPACE_INVOCATION.set(Boolean.TRUE);
    }

    static void clearCtrlSpaceInvocation()
    {
        CTRL_SPACE_INVOCATION.remove();
    }

    /**
     * Ctrl+Space при открытом popup: переключить «Фильтр» один раз на стек
     * {@code computeCompletionProposals} (повтор из {@link #awaitMemberStockWhenEmpty}
     * не должен отменять первое переключение).
     */
    private static void applyRepeatedFilterToggleOnce()
    {
        if (Boolean.TRUE.equals(FILTER_TOGGLE_CONSUMED.get()))
            return;
        FILTER_TOGGLE_CONSUMED.set(Boolean.TRUE);
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        if (assistant != null)
            ContentAssistPopupSync.captureSelectionBeforeFilterToggle(assistant);
        SmartAssistFilterState.toggle();
        ContentAssistSessionReloader.scheduleFilterToggleUiSync();
    }

    private void publishWordList(ITextViewer viewer, int key, int gen, int epoch,
                                 ICompletionProposal[] result,
                                 java.util.Map<Object, Object> dataEvents)
    {
        publishWordList(viewer, key, gen, epoch, result, dataEvents, null, "", -1, null); //$NON-NLS-1$
    }

    /** Публикация словарного списка из фона — только на UI-потоке. */
    private void publishWordList(ITextViewer viewer, int key, int gen, int epoch,
                                 ICompletionProposal[] result,
                                 java.util.Map<Object, Object> dataEvents,
                                 ICompletionProposal[] popupList, String popupFilter)
    {
        publishWordList(viewer, key, gen, epoch, result, dataEvents, popupList, popupFilter, -1,
            null);
    }

    /**
     * Публикация словарного списка из фона — только на UI-потоке.
     *
     * @param ctorEnvKey набор контекстов компиляции, для которого посчитан полный список
     *     типов; {@code null} — набор неизвестен, список годен только своему месту
     */
    private void publishWordList(ITextViewer viewer, int key, int gen, int epoch,
                                 ICompletionProposal[] result,
                                 java.util.Map<Object, Object> dataEvents,
                                 ICompletionProposal[] popupList, String popupFilter,
                                 int probeOffset, String ctorEnvKey)
    {
        if (pendingPublishKey == key)
            pendingPublishKey = Integer.MIN_VALUE;
        int publishN = result == null ? -1 : result.length;
        boolean inspectPublish = DebugInspectorHook.isInspectExpressionViewer(viewer);
        uiBlockLog("wordListBackground.publish.enter", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
            + " n=" + publishN //$NON-NLS-1$
            + " epoch=" + epoch + "/" + wordListEpoch); //$NON-NLS-1$ //$NON-NLS-2$
        if (publishN >= 0 && publishN < 50)
            uiBlockLog("wordList.shortList", "n=" + publishN); //$NON-NLS-1$ //$NON-NLS-2$
        if (epoch != wordListEpoch)
        {
            uiBlockLog("wordListBackground.dropEpoch", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                + " n=" + publishN + " epoch=" + epoch + "/" + wordListEpoch); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        if (gen != memberStockContextGen)
        {
            return;
        }
        if (wordListBackgroundKey == key)
            wordListBackgroundKey = Integer.MIN_VALUE;
        IDocument liveDoc = viewer != null ? viewer.getDocument() : null;
        int liveCaret = resolveWidgetCaret(viewer);
        int liveKey = liveDoc != null && liveCaret >= 0
            ? computeFullListContextKey(liveDoc, liveCaret) : Integer.MIN_VALUE;
        ContentAssistant thisCa = viewer instanceof SourceViewer sv
            ? ContentAssistPatcher.getContentAssistant(sv) : null;
        boolean thisPopup = thisCa != null && ContentAssistPopupSync.isPopupVisible(thisCa);
        if (liveDoc == null || liveCaret < 0 || liveKey != key)
        {
            boolean keepCtor = liveDoc != null && liveCaret >= 0
                && isAfterNewKeyword(liveDoc, liveCaret)
                && countNoLinkModelProposals(result) > 0;
            uiBlockLog("wordListBackground.dropKey", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                + " liveKey=" + liveKey + " caret=" + liveCaret //$NON-NLS-1$ //$NON-NLS-2$
                + " keepCtor=" + keepCtor); //$NON-NLS-1$
            if (!keepCtor)
            {
                return;
            }
            key = liveKey;
        }
        // UI-поток, живая каретка: «.» справа от неё стояла там и раньше.
        if (isOrdinaryWordListStaleForLiveCaret(liveDoc, liveCaret, true))
        {
            uiBlockLog("wordListBackground.dropStale", "key=" + key //$NON-NLS-1$ //$NON-NLS-2$
                + " caret=" + liveCaret); //$NON-NLS-1$
            return;
        }
        ICompletionProposal[] list = result;
        if (list.length == 0)
        {
            rescheduleWordListAfterEmpty(viewer, liveDoc, liveCaret, key);
            return;
        }
        if (isTruncatedInspectRootList(inspectPublish, list, dataEvents))
        {
            uiBlockLog("wordList.dropTruncatedInspect", "n=" + list.length //$NON-NLS-1$ //$NON-NLS-2$
                + " events=" + (dataEvents == null ? -1 : dataEvents.size())); //$NON-NLS-1$
            rescheduleWordListAfterEmpty(viewer, liveDoc, liveCaret, key);
            return;
        }
        // Кэш заменяем только если новый список не короче: усечённый список показывать нельзя.
        // И не подменяем каталог типов после «Новый» словарём локальных/шаблонов (лог:
        // n=24 типы → n=30 «#Если» / n=38 «ДляСвойства», потому что 30>20).
        int cacheTypes = countNoLinkModelProposals(fullListCache);
        int newTypes = countNoLinkModelProposals(list);
        if (list.length == 0 || list.length < fullListCache.length
            || (cacheTypes > 0 && newTypes == 0))
        {
            // #region agent log
            uiBlockLog("wordListBackground.drop", "n=" + list.length //$NON-NLS-1$ //$NON-NLS-2$
                + " cache=" + fullListCache.length //$NON-NLS-1$
                + " cacheTypes=" + cacheTypes + " newTypes=" + newTypes); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            if (!isPopupVisible() && cacheTypes > 0)
            {
                uiBlockLog("wordListBackground.drop.openCache", //$NON-NLS-1$
                    "n=" + fullListCache.length); //$NON-NLS-1$
                ContentAssistSessionReloader.openPopupForBackgroundList(viewer);
            }
            return;
        }
        if (!dataEvents.isEmpty())
            BslDataEventGuard.mergeIntoReal(liveDoc, dataEvents);
        // Список мог прийти из кэша типов (посчитан в другом месте) — позиции замены
        // переносим на набранное сейчас слово, иначе штатная вставка уходит в откат
        // документа целиком (см. rebaseProposalsToWord).
        if (ctorEnvKey != null)
            rebaseProposalsToWord(liveDoc, liveCaret, list);
        assignFullListCache(unwrapProposals(list));
        fullListReady = true;
        fullListContextKey = key;
        // Префикс базы — у зонда, не у живой каретки: иначе «мет» помечает полный
        // словарь stale при Backspace до «м».
        int prefixAt = probeOffset >= 0 ? probeOffset : liveCaret;
        fullListCachePrefix = computeIdentifierFilter(liveDoc, prefixAt);
        clearDelegateSyncProbe();
        rememberInterimDelegateList(list);
        rememberCtorTypeCatalog(liveDoc, liveCaret, list, ctorEnvKey);
        // Открываем окно ровно один раз на контекст: повторный показ снова запустил бы
        // расчёт, и при неудаче получился бы цикл.
        wordListOpenedKey = key;
        boolean opened = false;
        if (!thisPopup)
        {
            String liveFilter = computeIdentifierFilter(liveDoc, liveCaret);
            if (popupList != null && popupList.length > 0 && liveFilter.equals(popupFilter))
            {
                backgroundPopupList = popupList;
                backgroundPopupFilter = popupFilter == null ? "" : popupFilter; //$NON-NLS-1$
            }
            else
            {
                backgroundPopupList = EMPTY;
                backgroundPopupFilter = ""; //$NON-NLS-1$
            }
            try
            {
                opened = ContentAssistSessionReloader.openPopupForBackgroundList(viewer);
            }
            finally
            {
                backgroundPopupList = EMPTY;
                backgroundPopupFilter = ""; //$NON-NLS-1$
            }
        }
        else if (viewer instanceof SourceViewer sv && thisCa != null)
        {
            ContentAssistPopupSync.recomputePopupList(thisCa, sv, this);
        }
    }

    /**
     * Фон вернул пусто — ресурс часто ещё не догнал набор. Не сдаёмся: новый Job
     * по живой каретке того же слова (лог 16:22: dropEmpty и окно так и не открылось).
     */
    private void rescheduleWordListAfterEmpty(ITextViewer viewer, IDocument liveDoc,
                                              int liveCaret, int key)
    {
        if (viewer == null || liveDoc == null || liveCaret < 0)
            return;
        if (computeFullListContextKey(liveDoc, liveCaret) != key)
            return;
        if (ReceiverTypeLabel.findMemberAccessDot(liveDoc, liveCaret) >= 0)
            return;
        if (key != wordListEmptyRestartKey)
        {
            wordListEmptyRestartKey = key;
            wordListEmptyRestarts = 0;
        }
        wordListEmptyRestarts++;
        if (wordListEmptyRestarts > WORD_LIST_EMPTY_RESTARTS)
        {
            return;
        }
        // Пустая сессия уже могла обнулить ключ. Без восстановления schedule
        // выходит с noKey, и после последней буквы Job больше не стартует.
        if (fullListContextKey == Integer.MIN_VALUE)
            fullListContextKey = key;
        scheduleWordListInBackground(viewer, liveDoc, liveCaret, liveCaret,
            WORD_LIST_EMPTY_RETRY_MS);
    }

    /** Публикует готовый результат фонового расчёта, если он про эту точку. */
    private boolean takeBackgroundStock(ITextViewer viewer, int dot)
    {
        BackgroundStock stock = backgroundStock;
        if (stock == null || stock.dot() != dot)
            return hasMemberStock(dot);
        backgroundStock = null;
        if (stock.dependencyRevision() != FunctionReturnTypes.localContextRevision(viewer.getDocument()))
            return false;
        publishMemberStock(viewer, stock.dot(), stock.gen(), stock.receiver(), stock.list(),
            stock.dataEvents(), stock.refined(), stock.dependencyRevision(), stock.parentTypes());
        return hasMemberStock(dot);
    }

    /** Второй проход предварительного списка: ожидание и чтение модели — только на воркере. */
    private void scheduleWordListModelRefresh(ITextViewer viewer, int key, int gen, int epoch)
    {
        if (!(viewer instanceof SourceViewer source) || key >= 0)
            return;
        ContentAssistant assistant = ContentAssistPatcher.getContentAssistant(source);
        IDocument doc = viewer.getDocument();
        if (assistant == null || !ContentAssistPopupSync.isPopupVisible(assistant)
            || !(doc instanceof IDocumentExtension4 stamped)
            || isAmpersandAnnotationFilter(doc, resolveWidgetCaret(viewer))
            || isAfterNewKeyword(doc, resolveWidgetCaret(viewer)))
            return;
        int refreshCaret = resolveWidgetCaret(viewer);
        liveAssistPosition = new LiveAssistPosition(doc, refreshCaret,
            computeFullListContextKey(doc, refreshCaret));
        org.eclipse.swt.widgets.Display display = source.getTextWidget().getDisplay();
        if (wordListModelRefreshJob != null)
            wordListModelRefreshJob.cancel();
        Job refresh = new Job("Комфорт: обновление списка по актуальной модели") //$NON-NLS-1$
        {
            private boolean stale(IProgressMonitor monitor)
            {
                // Документ уже мог измениться, а каретка события ещё не опубликована.
                // Вычислять по этой паре ключ в фоне нельзя: удаление буквы отменяло
                // единственную догрузку, оставляя в окне временный усечённый список.
                LiveAssistPosition position = liveAssistPosition;
                boolean stale = monitor.isCanceled() || epoch != wordListEpoch || gen != memberStockContextGen
                    || position == null || position.document() != doc || position.caret() < 0
                    || position.contextKey() != key;
                return stale;
            }

            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                BslXtextDocumentHook.markAssistBackground(true);
                DELEGATE_STALE_CHECK.set(() -> stale(monitor));
                try
                {
                    while (!stale(monitor))
                    {
                        long computedStamp = stamped.getModificationStamp();
                        ICompletionProposal[] raw = BslDataEventGuard.runIsolated(
                            () -> computeDelegateListOnReadyModel(viewer, -key - 1, () -> stale(monitor)));
                        java.util.Map<Object, Object> events = BslDataEventGuard.drainIsolated(doc);
                        if (stale(monitor))
                            return Status.CANCEL_STATUS;
                        // Потолок одного ожидания не означает, что модель не станет готова:
                        // пока та же сессия открыта, продолжаем ждать в том же воркере.
                        if (raw == null && ContentAssistSessionReloader.isModelCurrent(doc))
                        {
                            return Status.CANCEL_STATUS;
                        }
                        if (raw == null || stamped.getModificationStamp() != computedStamp)
                            continue;
                        runWordListOnUi(viewer, display, "wordModelRefresh", () -> { //$NON-NLS-1$
                            int caret = resolveWidgetCaret(viewer);
                            if (stale(monitor) || wordListModelRefreshJob != this
                                || !ContentAssistPopupSync.isPopupVisible(assistant)
                                || caret < 0 || computeFullListContextKey(doc, caret) != key
                                || fullListContextKey != key)
                            {
                                return;
                            }
                            if (stamped.getModificationStamp() != computedStamp)
                            {
                                scheduleWordListModelRefresh(viewer, key, gen, epoch);
                                return;
                            }
                            if (raw.length == 0)
                            {
                                return;
                            }
                            BslDataEventGuard.mergeIntoReal(doc, events);
                            // Зонд в начале слова дал широкую базу. Фильтр берётся заново
                            // при обновлении popup, поэтому ввод во время ожидания сохраняется.
                            rememberRecoveredDelegateList(viewer, caret, "", raw); //$NON-NLS-1$
                            rememberReadyWordList(doc, caret, key, raw, events);
                            ContentAssistPopupSync.recomputePopupList(assistant, source,
                                SmartContentAssistProcessor.this);
                        });
                        return Status.OK_STATUS;
                    }
                    return Status.CANCEL_STATUS;
                }
                catch (Exception | LinkageError | StackOverflowError e)
                {
                    return Status.CANCEL_STATUS;
                }
                finally
                {
                    DELEGATE_STALE_CHECK.remove();
                    BslXtextDocumentHook.markAssistBackground(false);
                }
            }
        };
        refresh.setSystem(true);
        refresh.setPriority(Job.INTERACTIVE);
        wordListModelRefreshJob = refresh;
        refresh.schedule();
    }

    private int cacheOnlyRefetchCaret = -1;
    private IDocument cacheOnlyRefetchDoc;
    private long cacheOnlyRefetchStamp;
    private int cacheOnlyRefetchGen = -1;
    private int cacheOnlyRefetchEpoch = -1;
    private Job cacheOnlyRefetchJob;

    /**
     * Пустой результат фильтрации не означает, что в EDT нет предложений: фоновая
     * база бывает неполной. Досчитываем у текущей каретки в изоляции DataEvent.
     * Даже при опечатке UI только ставит задание, а не ждёт блокировок модели.
     */
    private void scheduleCacheOnlyRefetch(ITextViewer viewer, IDocument doc, int caret,
        String filter)
    {
        if (viewer == null || !(doc instanceof IDocumentExtension4 ext4)
            || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
            return;
        long stamp = ext4.getModificationStamp();
        if (cacheOnlyRefetchDoc == doc && cacheOnlyRefetchStamp == stamp
            && cacheOnlyRefetchCaret == caret && cacheOnlyRefetchGen == memberStockContextGen
            && cacheOnlyRefetchEpoch == wordListEpoch)
            return;
        warmBslDocumentListener(viewer);
        if (!BslDataEventGuard.install(doc))
        {
            return;
        }
        if (cacheOnlyRefetchJob != null)
            cacheOnlyRefetchJob.cancel();
        cacheOnlyRefetchDoc = doc;
        cacheOnlyRefetchStamp = stamp;
        cacheOnlyRefetchCaret = caret;
        cacheOnlyRefetchGen = memberStockContextGen;
        cacheOnlyRefetchEpoch = wordListEpoch;
        final int gen = memberStockContextGen;
        final int epoch = wordListEpoch;
        final int key = fullListContextKey;
        ContentAssistSessionReloader.armShowGate(viewer);
        Job job = new Job("SCAP cache refetch") //$NON-NLS-1$
        {
            private boolean stale(IProgressMonitor monitor)
            {
                return monitor.isCanceled() || gen != memberStockContextGen
                    || epoch != wordListEpoch || viewer.getDocument() != doc
                    || ext4.getModificationStamp() != stamp;
            }

            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                BslXtextDocumentHook.markAssistBackground(true);
                DELEGATE_STALE_CHECK.set(() -> stale(monitor));
                try
                {
                    if (stale(monitor))
                        return Status.CANCEL_STATUS;
                    ICompletionProposal[] raw = BslDataEventGuard.runIsolated(
                        () -> computeMemberStockViaSelectionProxy(viewer, caret));
                    java.util.Map<Object, Object> events = BslDataEventGuard.drainIsolated(doc);
                    if (stale(monitor))
                        return Status.CANCEL_STATUS;
                    boolean queued = ContentAssistSessionReloader.requestGatedShow(viewer,
                        "cacheRefetch", () -> {
                            if (stale(monitor) || cacheOnlyRefetchJob != this
                                || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed()
                                || resolveWidgetCaret(viewer) != caret
                                || computeFullListContextKey(doc, caret) != key
                                || (fullListContextKey != Integer.MIN_VALUE && fullListContextKey != key)
                                || !filter.equals(computeIdentifierFilter(doc, caret)))
                            {
                                return;
                            }
                            ICompletionProposal[] cached = filterAndSort(mergeIrForDisplay(raw), filter);
                            if (cached.length == 0)
                                return;
                            BslDataEventGuard.mergeIntoReal(doc, events);
                            // Пустое открытие сбрасывает ключ кэша; живой документ уже проверен.
                            fullListContextKey = key;
                            rememberRecoveredDelegateList(viewer, caret, filter, raw);
                            ContentAssistant ca = viewer instanceof SourceViewer sv
                                ? ContentAssistPatcher.getContentAssistant(sv) : null;
                            if (ca != null && ContentAssistPopupSync.isPopupVisible(ca)
                                && viewer instanceof SourceViewer sv)
                            {
                                ContentAssistPopupSync.recomputePopupList(ca, sv,
                                    SmartContentAssistProcessor.this);
                                return;
                            }
                            backgroundPopupList = cached;
                            backgroundPopupFilter = filter;
                            try
                            {
                                if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
                                    ContentAssistSessionReloader.openPopupForBackgroundMemberList(viewer);
                                else
                                    ContentAssistSessionReloader.openPopupForBackgroundList(viewer);
                            }
                            finally
                            {
                                backgroundPopupList = EMPTY;
                                backgroundPopupFilter = ""; //$NON-NLS-1$
                            }
                        });
                    return Status.OK_STATUS;
                }
                catch (Exception | LinkageError | StackOverflowError e)
                {
                    return Status.CANCEL_STATUS;
                }
                finally
                {
                    DELEGATE_STALE_CHECK.remove();
                    BslXtextDocumentHook.markAssistBackground(false);
                }
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        cacheOnlyRefetchJob = job;
        job.schedule();
    }

    private ICompletionProposal[] computeCompletionProposalsImpl(ITextViewer viewer, int offset)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
        {
return probeDelegateOnce(viewer, offset);
        }
        IDocument restoreDoc = viewer != null ? viewer.getDocument() : null;
        restoreCtorTypeCatalog(restoreDoc, resolveInvocationCaret(viewer, offset));
        if (Boolean.TRUE.equals(CACHE_ONLY_COMPUTE.get()))
        {
            int caret = resolveInvocationCaret(viewer, offset);
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            ICompletionProposal[] literalArg = literalArgListForCaret(doc, caret);
            if (literalArgPopupBaseForCaret(viewer, caret) != null
                && isStringLiteralAssistContext(doc, caret))
            {
                String literalFilter = literalArgFilter(doc, caret, SmartFilterTracker.getCurrentFilter());
                return applyLiteralSmartFilter(literalArg, literalFilter);
            }
            restoreCtorTypeCatalog(doc, caret);
            String filter = computeIdentifierFilter(doc, caret);
            boolean unfilteredText = !SmartAssistFilterState.isSmartFilterEnabled()
                && (isCommentAssistContext(doc, caret) || isStringLiteralAssistContext(doc, caret));
            if (!unfilteredText && backgroundPopupList.length > 0 && backgroundPopupFilter.equals(filter))
            {
                // #region agent log
                uiBlockLog("cacheOnly.ready", "filter=" + filter //$NON-NLS-1$ //$NON-NLS-2$
                    + " n=" + backgroundPopupList.length); //$NON-NLS-1$
                // #endregion
                return dropTypedEcho(backgroundPopupList, filter);
            }
            if (!isCacheValidForCaret(doc, caret) || fullListCache.length == 0)
            {
                int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
                if (dot >= 0 && hasMemberStock(dot))
                    repairPopupListFromMemberStock(doc, caret);
            }
            if (!isCacheValidForCaret(doc, caret) || fullListCache.length == 0)
            {
                return EMPTY;
            }
            ICompletionProposal[] cached;
            try
            {
                cached = unfilteredText ? unwrapProposals(fullListCache)
                    : filter.isEmpty() ? buildDelegateOrderedList(fullListCache)
                    : filterAndSort(fullListCache, filter);
            }
            catch (RuntimeException ex)
            {
                uiBlockLog("cacheOnly.filterCrash", "filter=" + filter //$NON-NLS-1$ //$NON-NLS-2$
                    + " err=" + ex.getClass().getSimpleName()); //$NON-NLS-1$
                cached = EMPTY;
            }
            catch (StackOverflowError ex)
            {
                uiBlockLogThrowable("cacheOnly.filterCrash", ex); //$NON-NLS-1$
                cached = EMPTY;
            }
            if (cached.length == 0 && !filter.isEmpty() && fullListCache.length > 0)
            {
                try
                {
                    cached = prefixFilterCtorCatalog(fullListCache, filter);
                }
                catch (StackOverflowError t)
                {
                    uiBlockLogThrowable("cacheOnly.prefixFallback.crash", t); //$NON-NLS-1$
                    cached = EMPTY;
                }
                uiBlockLog("cacheOnly.prefixFallback", "filter=" + filter //$NON-NLS-1$ //$NON-NLS-2$
                    + " n=" + cached.length); //$NON-NLS-1$
            }
            if (cached.length == 0 && !filter.isEmpty())
            {
                scheduleCacheOnlyRefetch(viewer, doc, caret, filter);
            }
            return dropTypedEcho(cached, filter);
        }
        int literalCaret = resolveInvocationCaret(viewer, offset);
        if (isCommentAssistContext(viewer, literalCaret))
            return computeCommentProposals(viewer, offset, literalCaret);
        boolean inLiteral = isStringLiteralAssistContext(viewer, literalCaret);
        String delegateName = delegate != null ? delegate.getClass().getSimpleName() : "null"; //$NON-NLS-1$
ContentAssistSessionReloader reloader = viewer instanceof SourceViewer sv
            ? ContentAssistSessionReloader.forViewer(sv) : null;
        boolean manualDetect = ManualInvocationDetect.isActive();
        debugLiteralContext(viewer, literalCaret);
        boolean selectionIrOnly = reloader != null && reloader.isSelectionIrOnlyContext();
        if ((manualDetect || selectionIrOnly) && reloader != null
            && !reloader.isManualDualAssistOpening()
            && !irOnlyManualMode)
            reloader.tryBeginManualDualAssist(literalCaret);
        if (reloader != null && reloader.isManualIrAssistPending()
            && !irOnlyManualMode
            && !isIrWordsResolvedForContext())
        {
            uiBlockLog("compute.empty", "why=irPending caret=" + literalCaret); //$NON-NLS-1$ //$NON-NLS-2$
            return EMPTY;
        }
        if (reloader != null && reloader.isCompletionAutoOpenAwaitingWords()
            && !irOnlyManualMode)
        {
            IDocument awaitDoc = viewer != null ? viewer.getDocument() : null;
            boolean cacheReady = isCacheValidForCaret(awaitDoc, literalCaret)
                && fullListCache.length > 0;
            if (!cacheReady)
            {
                uiBlockLog("compute.empty", "why=awaitingWords caret=" + literalCaret); //$NON-NLS-1$ //$NON-NLS-2$
                return EMPTY;
            }
        }
        // Повторный Ctrl+Space (toggle фильтра) в режиме выделения+ИР: сохраняем штатное
        // переключение флажка «Фильтр», но список ниже остаётся только ИР (не EDT+ИР).
        if (selectionIrOnly && RepeatedInvocationDetect.isActive())
            applyRepeatedFilterToggleOnce();
        if (irOnlyManualMode || selectionIrOnly)
            return computeIrOnlyProposals(viewer, literalCaret);
        if (ContentAssistSessionReloader.consumeLiteralRepeatFromCommand() && inLiteral)
        {
return computeLiteralRepeatWithoutDelegate(viewer, literalCaret);
        }
if (RepeatedInvocationDetect.isActive())
        {
            int widgetCaret = resolveWidgetCaret(viewer);
            int caretProbe = resolveInvocationCaret(viewer, offset);
            SourceViewer sourceViewer = viewer instanceof SourceViewer sv ? sv : null;
            BslXtextEditor repeatEditor = resolveEditorForLiteralAudit(viewer);
            boolean irConnected = sourceViewer != null
                && IrBslExpressionHtmlSupport.resolveIrSessionForAssist(repeatEditor, sourceViewer) != null;
            boolean repeatLiteral = isStringLiteralAssistContext(viewer, caretProbe) && irConnected;
            if (repeatLiteral)
            {
                applyRepeatedFilterToggleOnce();
                int caret = widgetCaret >= 0 ? widgetCaret : caretProbe;
                return computeLiteralPopupRefresh(viewer, offset, caret);
            }
            if (!isStringLiteralAssistContext(viewer, caretProbe))
            {
                applyRepeatedFilterToggleOnce();
                int caret = caretProbe;
                primeAssistContext(viewer, caret);
                IDocument doc = viewer == null ? null : viewer.getDocument();
                String filter = SmartFilterTracker.getCurrentFilter();
                ensureFullListForContext(viewer, doc, caret);
                boolean syncSmart = SmartAssistFilterState.isSmartFilterEnabled();
                if (!syncSmart)
                    applyUnfilteredReloadIfNeeded(viewer);
                int probeOffset = resolveDelegateProbeOffset(viewer, offset, caret);
                ICompletionProposal[] kept = resolveProposalList(viewer, probeOffset, caret, filter,
                    syncSmart);
                return kept;
            }
        }

        if (inLiteral)
        {
            uiBlockLog("compute.literal", "manual=" + ManualInvocationDetect.isActive() //$NON-NLS-1$ //$NON-NLS-2$
                + " popup=" + isPopupVisible() //$NON-NLS-1$
                + " cacheOnly=" + Boolean.TRUE.equals(CACHE_ONLY_COMPUTE.get()) //$NON-NLS-1$
                + " ir=" + isIrWordsResolvedForContext() //$NON-NLS-1$
                + " irN=" + irProposals.length //$NON-NLS-1$
                + " irCtx=" + irSnapshotContextKey //$NON-NLS-1$
                + " ctx=" + fullListContextKey); //$NON-NLS-1$
            return computeLiteralPassthrough(viewer, offset, literalCaret);
        }

        return computeProposalsLight(viewer, offset);
    }

    /**
     * Явное обновление popup (toggle, Ctrl+Space, догрузка кэша): может вернуть
     * уже отфильтрованный список (toggle, debounced ввод, догрузка кэша).
     */
    public ICompletionProposal[] computeForPopupRefresh(ITextViewer viewer, int offset)
    {
        ICompletionProposal[] result = EMPTY;
        {
            result = hasTextSelection(viewer) ? computeSelectionProposals(viewer)
                : queryParametersOnly(viewer, offset, computeForPopupRefreshImpl(viewer, offset));
            return result;
        }
    }

    private ICompletionProposal[] computeForPopupRefreshImpl(ITextViewer viewer, int offset)
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return probeDelegateOnce(viewer, offset);

        int caret = offset >= 0 ? clampCaret(viewer != null ? viewer.getDocument() : null, offset)
            : resolveWidgetCaret(viewer);
        if (isCommentAssistContext(viewer, caret))
            return computeCommentProposals(viewer, offset, caret);
        if (isStringLiteralAssistContext(viewer, caret))
        {
            if (irOnlyManualMode)
                return computeIrOnlyProposals(viewer, caret);
            return computeLiteralPopupRefresh(viewer, offset, caret);
        }
        primeFilterTrackerOnly(viewer, caret);
        IDocument doc = viewer == null ? null : viewer.getDocument();
        String filter = SmartFilterTracker.getCurrentFilter();

        ensureFullListForContext(viewer, doc, caret, false);

        applyUnfilteredReloadIfNeeded(viewer);

        int probeOffset = resolveDelegateProbeOffset(viewer, offset, caret);
        ICompletionProposal[] result = resolveProposalList(viewer, probeOffset, caret, filter,
            SmartAssistFilterState.isSmartFilterEnabled());
        return withMissingIteratorProposals(withLabelProposals(result, doc, caret), doc, caret);
    }

    /** Popup/toggle в литерале+ИР: smart ON — по префиксу, OFF — полный merged. */
    private ICompletionProposal[] computeLiteralPopupRefresh(ITextViewer viewer, int offset, int caret)
    {
        return computeLiteralPassthrough(viewer, offset, caret);
    }

    /** Repeat Ctrl+Space в literal: список из кэша, без delegate (EDT ModeAware.nextMode). */
    private ICompletionProposal[] computeLiteralRepeatWithoutDelegate(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ensureFullListForContext(viewer, doc, caret, false);
        String filter = SmartFilterTracker.getCurrentFilter();
        boolean stockOnly = !hasIrProposalsForCurrentContext() && !isIrWordsResolvedForContext();
if (stockOnly)
        {
            ICompletionProposal[] stable = unwrapStableDelegateBase();
            if (stable.length > 0)
            {
return applyLiteralSmartFilter(stable, filter);
            }
            if (delegateListCache.length > 0 && isDelegateSyncProbedForContext())
            {
                return applyLiteralSmartFilter(
                    stripIrProposals(unwrapProposals(delegateListCache)), filter);
            }
return EMPTY;
        }
        if (SmartAssistFilterState.isSmartFilterEnabled())
        {
            ICompletionProposal[] filtered = filterCachedProposalsForPopup(viewer, caret, filter);
            if (filtered != null)
                return filtered;
        }
        if (isCacheValidForCaret(doc, caret) && fullListCache.length > 0)
            return finalizeListForIrAssistDisplay(fullListCache);
        ICompletionProposal[] interim = interimSourceForCaret(doc, caret);
        if (interim != null)
            return finalizeListForIrAssistDisplay(mergeIrForDisplay(unwrapProposals(interim)));
        ICompletionProposal[] fallback = unwrapStableDelegateBase();
        if (fallback.length > 0)
            return applyLiteralSmartFilter(fallback, filter);
return EMPTY;
    }

    private ICompletionProposal[] applyLiteralSmartFilter(ICompletionProposal[] merged, String filter)
    {
        if (isSortDirectionList(merged))
            return filterSortDirections(merged, filter);
        if (!SmartAssistFilterState.isSmartFilterEnabled() || filter == null || filter.isEmpty())
            return finalizeListForIrAssistDisplay(merged);
        return filterAndSort(merged, filter);
    }

    /** EDT delegate в литерале пуст на всех probe-offset'ах. */
    boolean probeLiteralDelegateEmpty(ITextViewer viewer, int caret)
    {
        return probeLiteralDelegateBest(viewer, caret, caret).length == 0;
    }

    /**
     * Комментарий BSL: штатные предложения дополнены именами типов и общих модулей.
     * Фильтр, сортировка и подсветка — наши, как в коде. База кэшируется
     * <b>не сужённой</b> префиксом: делегат опрашивается с начала набранного слова, иначе
     * многословному фильтру нечего было бы искать — делегат отдаёт только элементы с этим
     * префиксом. Позиции замены переносит на текущее слово {@code fetchDelegateList}.
     */
    private ICompletionProposal[] computeCommentProposals(ITextViewer viewer, int offset, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        // Повторный Ctrl+Space при открытом окне — тот же смысл, что в коде: переключить
        // флажок «Фильтр», а не пересобрать список заново.
        if (RepeatedInvocationDetect.isActive())
            applyRepeatedFilterToggleOnce();
        updateFilterTracker(viewer, caret);
        String filter = SmartFilterTracker.getCurrentFilter();
        ICompletionProposal[] base = ensureCommentBaseList(viewer, doc, offset, caret);
        ICompletionProposal[] result;
        if (filter.isEmpty() || !SmartAssistFilterState.isSmartFilterEnabled())
            result = unwrapProposals(base);
        else
            result = filterAndSort(base, filter);
        // #region agent log
        uiBlockLog("compute.comment", "caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " filter=" + filter //$NON-NLS-1$
            + " base=" + base.length //$NON-NLS-1$
            + " n=" + result.length //$NON-NLS-1$
            + " smart=" + SmartAssistFilterState.isSmartFilterEnabled()); //$NON-NLS-1$
        // #endregion
        return result;
    }

    /**
     * Полный список делегата для текущего слова комментария. Живёт в тех же полях кэша,
     * что и список для кода, — поэтому попап, догрузка и {@code cacheOnly}-расчёт работают
     * без отдельной ветки. Пересчитывается при смене контекста (слова), а не на каждую букву.
     */
    /** База комментария посчитана с именами «Имя.Б» (см. {@link #ensureCommentBaseList}). */
    private boolean commentListNames;

    private ICompletionProposal[] ensureCommentBaseList(ITextViewer viewer, IDocument doc,
                                                        int offset, int caret)
    {
        int key = computeFullListContextKey(doc, caret);
        int probe = computeIdentifierWordStart(doc, caret);
        // Список, взятый сразу после «Имя.», без имён: первая буква должна их получить.
        boolean names = isLetterAfterIdentifierDot(doc, probe);
        if (fullListReady && fullListCache.length > 0 && key == fullListContextKey
            && fullListCachePrefix.isEmpty() && (commentListNames || !names))
            return fullListCache;
        ICompletionProposal[] raw =
            unwrapProposals(fetchDelegateList(viewer, probe >= 0 ? probe : offset, caret));
        commentListNames = names;
        fullListContextKey = key;
        fullListReady = raw.length > 0;
        // Список делегата на начале слова — уже полный: догружать в комментарии нечего.
        fullListComplete = raw.length > 0;
        assignFullListCache(raw);
        return fullListCache;
    }

    /** Фоновый расчёт литерала после «Имя.Б»: имена issue 844 разрешены и без Ctrl+Space. */
    private static final ThreadLocal<Boolean> TEXT_NAMES_AFTER_DOT = new ThreadLocal<>();

    /** Имена для свободного текста (issue 844); все позиции — модельные. */
    private static final class TextNameProposals
    {
        static ICompletionProposal[] merge(ITextViewer viewer, int caret, ICompletionProposal[] delegateStock)
        {
            IDocument doc = viewer != null ? viewer.getDocument() : null;
            boolean comment = isCommentAssistContext(doc, caret);
            if (comment && doc instanceof IXtextDocument commentDoc && caret >= 0)
                delegateStock = withTypeFirstSegments(commentDoc, caret, delegateStock);
            if (!(doc instanceof IXtextDocument xdoc) || caret < 0
                || (!comment && !isStringLiteralAssistContext(viewer, caret))
                || (!comment && isQueryLiteralSegment(doc, caret)))
                return delegateStock;
            // В комментарии и литерале неизвестного назначения имена — только по самой команде
            // Ctrl+Space. Иначе фоновый расчёт автооткрытия получал непустой список и открывал окно
            // в любом литерале (ф = "", Сообщить("")). ManualInvocationDetect не годится: ручным
            // он считает и показ автооткрытого окна (showPossibleCompletions в стеке).
            // В комментарии «Имя.Б» — как в литерале (TEXT_NAMES_AFTER_DOT): после первой буквы.
            if (!Boolean.TRUE.equals(CTRL_SPACE_INVOCATION.get())
                && !Boolean.TRUE.equals(TEXT_NAMES_AFTER_DOT.get())
                && !(comment && isLetterAfterIdentifierDot(doc, caret)))
                return delegateStock;
            if (IrBslExpressionHtmlSupport.resolveIrSessionForAssist(resolveEditorForLiteralAudit(viewer),
                viewer instanceof SourceViewer sv ? sv : null) != null)
                return delegateStock;
            ICompletionProposal[] stock = comment ? delegateStock
                : dropTemplateTypesInLiteral(viewer, caret, delegateStock);
            // Неполный список со свойствами/методами модели уже задаёт смысл литерала (#1039).
            // Только текстовые догадки (#983) допускают рядом низковероятные слова.
            boolean modelValues = !comment && BslLiteralValues.hasModelValues(stock);
            List<ICompletionProposal> partialValues = new ArrayList<>();
            List<ICompletionProposal> otherStock = new ArrayList<>();
            if (stock != null)
                for (ICompletionProposal proposal : stock)
                    (BslLiteralValues.isPartialValue(proposal) ? partialValues : otherStock).add(proposal);
            boolean nativeVariants = hasNativeVariants(otherStock.toArray(ICompletionProposal[]::new));
            if (stock == null || modelValues || nativeVariants)
                return stock;
            try
            {
                return xdoc.readOnly(resource ->
                {
                    if (resource == null || resource.getContents().isEmpty())
                        return stock;
                    EObject root = resource.getContents().get(0);
                    var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
                    var project = projects != null ? projects.getProject(resource.getURI()) : null;
                    boolean english = project != null && project.getScriptVariant() == ScriptVariant.ENGLISH;
                    Map<String, String> names = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                    String receiver = receiverAt(doc, caret);
                    Type receiverType = null;
                    IScopeProvider scopes = resource.getResourceServiceProvider().get(IScopeProvider.class);
                    IScope scope = scopes.getScope(root, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
                    for (IEObjectDescription desc : scope.getAllElements())
                    {
                        // СправочникСсылка — группа, а СправочникСсылка.Имя — конкретный тип.
                        // Иерархию имён берём из того же scope EDT, не из списка видов МД.
                        if (receiver != null && desc.getName() != null)
                        {
                            String exportedName = desc.getName().toString();
                            String localizedName = ITypeNameMapping.DEFAULT.getRussianTypeName(exportedName);
                            String child = childTypeName(receiver, exportedName);
                            if (child == null)
                                child = childTypeName(receiver, localizedName);
                            if (child != null)
                                names.put(child, "Тип"); //$NON-NLS-1$
                        }
                        if (!McorePackage.Literals.TYPE.isSuperTypeOf(desc.getEClass()))
                            continue;
                        EObject object = EcoreUtil.resolve(desc.getEObjectOrProxy(), resource);
                        if (object instanceof Type type && !type.eIsProxy())
                        {
                            String name = english ? type.getName() : type.getNameRu();
                            if (name == null || name.isBlank())
                                name = type.getName();
                            if (!english && name != null)
                                name = ITypeNameMapping.DEFAULT.getRussianTypeName(name);
                            if (receiver != null)
                            {
                                String en = type.getName();
                                String ru = type.getNameRu();
                                String child = name != null ? childTypeName(receiver, name) : null;
                                if (child != null)
                                    names.put(child, "Тип"); //$NON-NLS-1$
                                if (receiver.equalsIgnoreCase(name) || receiver.equalsIgnoreCase(en)
                                    || receiver.equalsIgnoreCase(ru)
                                    || (en != null && en.startsWith("CommonModule.") //$NON-NLS-1$
                                        && receiver.equalsIgnoreCase(en.substring("CommonModule.".length())))) //$NON-NLS-1$
                                {
                                    receiverType = type;
                                    break;
                                }
                                continue;
                            }
                            // Общие модули ниже добавляются короткими именами из конфигурации.
                            // Тип CommonModule нужен для разрешения членов, но не как вторая строка списка.
                            if (isCommonModuleTypeName(type.getName()))
                                continue;
                            // Полное имя вводится посекционно: в корне — только первый сегмент.
                            // В литерале вводится имя реального типа: имя шаблона не его начало.
                            if (name != null && !name.isBlank()
                                && (comment || !PlatformTemplateTypes.isTemplateName(type.getName())))
                            {
                                String note = PlatformTemplateTypes.noteText(type.getName());
                                names.put(MdTypeMapping.firstSegment(name), note != null ? "Тип. " + note : "Тип"); //$NON-NLS-1$ //$NON-NLS-2$
                            }
                        }
                    }
                    if (receiver == null)
                    {
                        // Менеджеры: «Справочники», «Документы», … — за ними идут имена объектов.
                        for (String manager : MdTypeMapping.managerPluralNames())
                            names.put(english ? MdTypeMapping.anyToFolder(MdTypeMapping.ruPluralToRu(manager))
                                : manager, "Менеджер"); //$NON-NLS-1$
                        // Виды метаданных: «Справочник», «Документ», … — первый сегмент «Справочник.Имя».
                        for (String kind : (english ? MdTypeMapping.EN_SING_TO_FOLDER : MdTypeMapping.RU_TO_FOLDER)
                            .keySet())
                            names.putIfAbsent(kind, "Вид метаданных"); //$NON-NLS-1$
                    }
                    else if (project instanceof IConfigurationAware aware && aware.getConfiguration() != null)
                        addManagerObjectNames(names, aware.getConfiguration(), receiver, resource);
                    if (receiver != null)
                    {
                        if (receiverType == null && names.isEmpty())
                            return stock;
                        var context = receiverType != null ? receiverType.getContextDef() : null;
                        if (context != null)
                        {
                            for (var property : context.allProperties())
                                addMember(names, property, english, "Свойство"); //$NON-NLS-1$
                            for (var method : context.allMethods())
                                addMember(names, method, english, "Метод"); //$NON-NLS-1$
                        }
                    }
                    else if (project instanceof IConfigurationAware aware && aware.getConfiguration() != null)
                        for (var module : aware.getConfiguration().getCommonModules())
                            names.put(module.getName(), "Общий модуль"); //$NON-NLS-1$
                    List<ICompletionProposal> result = new ArrayList<>();
                    Set<String> existing = new HashSet<>();
                    if (receiver != null)
                        for (ICompletionProposal proposal : partialValues)
                        {
                            result.add(proposal);
                            existing.add(filterMatchName(proposal).toLowerCase(java.util.Locale.ROOT));
                        }
                    if (receiver == null && stock != null)
                        for (ICompletionProposal proposal : stock)
                        {
                            String name = filterMatchName(proposal);
                            if (isCommonModuleTypeName(name))
                            {
                                continue;
                            }
                            // Полное имя штатного списка — тоже посекционно (первый сегмент уже в names).
                            if (name != null && name.indexOf('.') > 0)
                            {
                                names.putIfAbsent(MdTypeMapping.firstSegment(name), "Тип"); //$NON-NLS-1$
                                continue;
                            }
                            result.add(proposal);
                            existing.add(name.toLowerCase(java.util.Locale.ROOT));
                        }
                    int start = computeIdentifierWordStart(doc, caret);
                    for (var entry : names.entrySet())
                    {
                        String name = entry.getKey();
                        if (!existing.add(name.toLowerCase(java.util.Locale.ROOT)))
                            continue;
                        boolean method = "Метод".equals(entry.getValue()); //$NON-NLS-1$
                        String display = method ? name + "()" : name; //$NON-NLS-1$
                        result.add(new NameProposal(name, start, caret - start,
                            name.length(), null, new StyledString(display), null, entry.getValue()));
                    }
                    return result.toArray(ICompletionProposal[]::new);
                });
            }
            catch (Exception ex)
            {
                return stock;
            }
        }

        /**
         * Штатный список типов комментария берёт имена из области конструкторов: в ней нет первых
         * сегментов конкретных типов («ОбработкаОбъект» из «ОбработкаОбъект.Обработка1»), которые
         * список литерала даёт из области типов. Они добавляются к списку типов комментария (его строки
         * со значком конструктора) с тем же диапазоном замены.
         */
        private static ICompletionProposal[] withTypeFirstSegments(IXtextDocument xdoc, int caret,
            ICompletionProposal[] stock)
        {
            if (stock == null || stock.length == 0)
                return stock;
            try
            {
                // После «Имя.» — члены и дочерние типы, а не первые сегменты.
                if (receiverAt(xdoc, caret) != null)
                    return stock;
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return stock;
            }
            Image constructor = BslSharedImages.getImage("com._1c.g5.v8.dt.bsl.ui/obj16/constructor.png"); //$NON-NLS-1$
            ConfigurableCompletionProposal source = null;
            Set<String> existing = new HashSet<>();
            for (ICompletionProposal proposal : stock)
            {
                String name = proposal != null ? filterMatchName(proposal) : null;
                if (name != null)
                    existing.add(name.toLowerCase(java.util.Locale.ROOT));
                if (source == null && constructor != null
                    && unwrapProposal(proposal) instanceof ConfigurableCompletionProposal typeRow
                    && typeRow.getImage() == constructor)
                    source = typeRow;
            }
            if (source == null)
            {
                // #region agent log — допущение: список типов комментария узнаётся по значку конструктора
                // #endregion
                return stock;
            }
            ConfigurableCompletionProposal from = source;
            List<ICompletionProposal> added;
            try
            {
                added = xdoc.readOnly(resource ->
                {
                    List<ICompletionProposal> result = new ArrayList<>();
                    if (resource == null || resource.getContents().isEmpty())
                        return result;
                    var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
                    var project = projects != null ? projects.getProject(resource.getURI()) : null;
                    boolean english = project != null && project.getScriptVariant() == ScriptVariant.ENGLISH;
                    IScope scope = resource.getResourceServiceProvider().get(IScopeProvider.class)
                        .getScope(resource.getContents().get(0), McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
                    for (IEObjectDescription desc : scope.getAllElements())
                    {
                        if (!McorePackage.Literals.TYPE.isSuperTypeOf(desc.getEClass()))
                            continue;
                        EObject object = EcoreUtil.resolve(desc.getEObjectOrProxy(), resource);
                        if (!(object instanceof Type type) || type.eIsProxy() || isCommonModuleTypeName(type.getName()))
                            continue;
                        String name = english ? type.getName() : type.getNameRu();
                        if (name == null || name.isBlank())
                            name = type.getName();
                        if (!english && name != null)
                            name = ITypeNameMapping.DEFAULT.getRussianTypeName(name);
                        if (name == null || name.indexOf('.') <= 0)
                            continue;
                        String segment = MdTypeMapping.firstSegment(name);
                        if (existing.add(segment.toLowerCase(java.util.Locale.ROOT)))
                            result.add(new NameProposal(segment, from.getReplacementOffset(),
                                from.getReplacementLength(), segment.length(), from.getImage(),
                                new StyledString(segment), null, "Тип")); //$NON-NLS-1$
                    }
                    return result;
                });
            }
            catch (RuntimeException failure)
            {
                return stock;
            }
            // #region agent log
            StringBuilder names = new StringBuilder();
            for (ICompletionProposal proposal : added)
                names.append(' ').append(filterMatchName(proposal));
            // #endregion
            if (added.isEmpty())
                return stock;
            List<ICompletionProposal> result = new ArrayList<>(Arrays.asList(stock));
            result.addAll(added);
            return result.toArray(ICompletionProposal[]::new);
        }

        /**
         * После «Справочники.» — имена справочников конфигурации, после «Справочники.Имя.» — экспортные
         * методы модуля менеджера (текст «Справочники.Имя.Метод» ведёт туда же по Ctrl+F12).
         */
        private static void addManagerObjectNames(Map<String, String> names, EObject configuration,
            String receiver, org.eclipse.xtext.resource.XtextResource resource)
        {
            String path = receiver.regionMatches(true, 0, "Метаданные.", 0, 11) ? receiver.substring(11) : receiver; //$NON-NLS-1$
            String[] parts = path.split("\\.", -1); //$NON-NLS-1$
            if (parts.length > 2)
                return;
            String singular = MdTypeMapping.ruPluralToRu(parts[0]);
            String folder = singular != null ? MdTypeMapping.anyToFolder(singular)
                : MdTypeMapping.anyToFolder(parts[0]);
            // «Справочник.» (ед. ч.) — только имена объектов: дальше идут не методы менеджера.
            boolean kind = singular == null && MdTypeMapping.isKnownMdRootType(parts[0]);
            if (folder == null || !(singular != null || kind || folder.equalsIgnoreCase(parts[0]))
                || (kind && parts.length > 1))
                return;
            var feature = configuration.eClass()
                .getEStructuralFeature(Character.toLowerCase(folder.charAt(0)) + folder.substring(1));
            if (feature == null || !feature.isMany())
                return;
            for (Object item : (List<?>) configuration.eGet(feature))
            {
                if (!(item instanceof com._1c.g5.v8.dt.metadata.mdclass.MdObject md) || md.getName() == null)
                    continue;
                if (parts.length == 1)
                {
                    names.put(md.getName(), "Объект"); //$NON-NLS-1$
                    continue;
                }
                if (!md.getName().equalsIgnoreCase(parts[1]))
                    continue;
                var moduleFeature = md.eClass().getEStructuralFeature("managerModule"); //$NON-NLS-1$
                Object module = moduleFeature == null ? null : md.eGet(moduleFeature, false);
                if (module instanceof EObject proxy && proxy.eIsProxy())
                    module = EcoreUtil.resolve(proxy, resource);
                if (module instanceof com._1c.g5.v8.dt.bsl.model.Module bsl)
                    for (com._1c.g5.v8.dt.bsl.model.Method method : bsl.allMethods())
                        if (method.isExport() && method.getName() != null)
                            names.put(method.getName(), "Метод"); //$NON-NLS-1$
                return;
            }
        }

        private static String childTypeName(String parent, String qualifiedName)
        {
            int start = parent.length() + 1;
            if (qualifiedName.length() <= start
                || !qualifiedName.regionMatches(true, 0, parent + '.', 0, start)
                || qualifiedName.indexOf('.', start) >= 0)
                return null;
            return qualifiedName.substring(start);
        }

        private static boolean isCommonModuleTypeName(String name)
        {
            return name != null && (name.startsWith("CommonModule.") //$NON-NLS-1$
                || name.startsWith("ОбщийМодуль.")); //$NON-NLS-1$
        }

        /** Отмечает наши предложения для validate: снятый флажок отменяет и префиксный отбор. */
        private static final class NameProposal extends ConfigurableCompletionProposal
        {
            NameProposal(String replacement, int offset, int length, int cursor,
                Image image, StyledString display, IContextInformation context, String info)
            {
                super(replacement, offset, length, cursor, image, display, context, info);
            }
        }

        private static void addMember(Map<String, String> names, DuallyNamedElement member,
            boolean english, String kind)
        {
            String name = english ? member.getName() : member.getNameRu();
            if (name == null || name.isBlank())
                name = member.getName();
            if (name != null && !name.isBlank())
                names.put(name, kind);
        }

        /** Только имя непосредственно перед точкой; границы строки/комментария не пересекаем. */
        private static String receiverAt(IDocument doc, int caret) throws org.eclipse.jface.text.BadLocationException
        {
            int wordStart = computeIdentifierWordStart(doc, caret);
            if (wordStart <= 0 || doc.getChar(wordStart - 1) != '.')
                return null;
            int end = wordStart - 1;
            int start = end;
            while (start > 0)
            {
                char c = doc.getChar(start - 1);
                if (c != '.' && c != '_' && !Character.isLetterOrDigit(c))
                    break;
                start--;
            }
            return start < end ? doc.get(start, end - start) : null;
        }

        /** Вызывается только после завершения штатного computeCompletionProposals. */
        private static boolean hasNativeVariants(ICompletionProposal[] stock)
        {
            if (stock == null)
                return true;
            return countNativeVariants(stock, 1) > 0;
        }

        private static int countNativeVariants(ICompletionProposal[] stock, int limit)
        {
            int count = 0;
            // Тем же значком EDT помечает простые шаблоны «см. …» и имена полей.
            Image templateImage = BslSharedImages.getImage(
                "com._1c.g5.v8.dt.bsl.ui/obj16/templateprop_co.png"); //$NON-NLS-1$
            for (ICompletionProposal proposal : stock)
            {
                ICompletionProposal raw = unwrapProposal(proposal);
                if (raw == null || isEmptyPlaceholderProposal(raw))
                    continue;
                if (NaparnikAssistRow.isRow(raw) || raw.getClass().getName().startsWith("com.e1c.edt.ai.")) //$NON-NLS-1$
                    continue;
                if (isTemplateProposal(raw) || (templateImage != null && raw.getImage() == templateImage))
                    continue;
                if (++count >= limit)
                    break;
            }
            return count;
        }
    }

    /** В литерале — delegate + merge ИР; EDT пуст + ИР in-flight → EMPTY без beep. */
    private ICompletionProposal[] computeLiteralPassthrough(ITextViewer viewer, int offset, int caret)
    {
        long t0 = System.nanoTime();
        uiBlockLog("computeLiteralPassthrough.enter", "off=" + offset + " caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " manual=" + ManualInvocationDetect.isActive()); //$NON-NLS-1$
        try
        {
            return computeLiteralPassthroughImpl(viewer, offset, caret);
        }
        finally
        {
            uiBlockLog("computeLiteralPassthrough.exit", "ms=" //$NON-NLS-1$ //$NON-NLS-2$
                + ((System.nanoTime() - t0) / 1_000_000L) //$NON-NLS-1$
                + " off=" + offset); //$NON-NLS-1$
        }
    }

    // --- Список для литерала-аргумента вызова (issue 628) ---
    // Ключ — документ + граница сегмента ({@link #literalArgKeyAt}: кавычка или последняя
    // точка) + набранный после неё при расчёте текст. Фон считает с начала сегмента
    // (набранное пусто — список годен всему сегменту); разовый Ctrl+Space считает на каретке,
    // EDT сужает по набранному — годен его продолжениям. Поля *Quote хранят эту границу.

    /** Начало направления после имени колонки в текущем элементе списка сортировки. */
    static int sortDirectionWordStart(String typed)
    {
        int start = typed.lastIndexOf(',') + 1;
        while (start < typed.length() && (typed.charAt(start) == ' ' || typed.charAt(start) == '\t'))
            start++;
        int nameStart = start;
        while (start < typed.length())
        {
            char c = typed.charAt(start);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '.')
                break;
            start++;
        }
        if (start == nameStart || start == typed.length()
            || (typed.charAt(start) != ' ' && typed.charAt(start) != '\t'))
            return -1;
        while (start < typed.length() && (typed.charAt(start) == ' ' || typed.charAt(start) == '\t'))
            start++;
        for (int i = start; i < typed.length(); i++)
            if (!Character.isLetter(typed.charAt(i)))
                return -1;
        return start;
    }

    static boolean isSortCall(String method)
    {
        return "Сортировать".equalsIgnoreCase(method) || "Sort".equalsIgnoreCase(method);
    }

    static int sortDirectionKeyAt(IDocument doc, int caret)
    {
        if (!isSortCall(BslAssistSourceHeuristics.literalCallMethodName(doc, caret)))
            return -1;
        int quote = BslAssistSourceHeuristics.literalCallOpenQuote(doc, caret);
        try
        {
            int start = quote >= 0 ? sortDirectionWordStart(doc.get(quote + 1, caret - quote - 1)) : -1;
            return start >= 0 ? quote + start : -1;
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return -1;
        }
    }

    /** Отдельный тип сохраняет заданный порядок без колонок и генераторов. */
    private static final class SortDirectionProposal extends ConfigurableCompletionProposal
    {
        SortDirectionProposal(String word, int offset)
        {
            super(word, offset, 0, word.length(), null, new StyledString(word), null, null);
        }
    }

    private static boolean isSortDirectionList(ICompletionProposal[] list)
    {
        return list != null && list.length > 0 && unwrapProposal(list[0]) instanceof SortDirectionProposal;
    }

    /** Направления имеют фиксированный порядок и при выключенном умном фильтре. */
    static Integer compareSortDirections(ICompletionProposal first, ICompletionProposal second)
    {
        ICompletionProposal left = unwrapProposal(first);
        ICompletionProposal right = unwrapProposal(second);
        boolean leftDirection = left instanceof SortDirectionProposal;
        boolean rightDirection = right instanceof SortDirectionProposal;
        if (!leftDirection && !rightDirection)
            return null;
        int result = leftDirection && rightDirection
            ? Integer.compare("Убыв".equals(left.getDisplayString()) ? 0 : 1,
                "Убыв".equals(right.getDisplayString()) ? 0 : 1)
            : leftDirection ? -1 : 1;
        return result;
    }

    private ICompletionProposal[] filterSortDirections(ICompletionProposal[] list, String filter)
    {
        SmartCodeMatcher matcher = new SmartCodeMatcher(filter != null ? filter : "");
        List<ICompletionProposal> result = new ArrayList<>();
        for (int i = 0; i < list.length; i++)
            if (filter == null || filter.isEmpty() || matcher.computeNamePremium(displayString(list[i])) > 0)
                result.add(wrapProposal(unwrapProposal(list[i]), i));
        return result.toArray(ICompletionProposal[]::new);
    }

    private void prepareSortDirections(IDocument doc, int caret, int key)
    {
        if (literalArgListForCaret(doc, caret) != null && isSortDirectionList(literalArgList))
            return;
        // Старый расчёт колонок не должен опубликоваться поверх нового контекста.
        if (literalArgJob != null)
            literalArgJob.cancel();
        literalArgEpoch++;
        literalArgBusy = false;
        literalArgJobOnReady = null;
        storeLiteralArgList(doc, key + 1, new ICompletionProposal[] {
            new SortDirectionProposal("Убыв", key + 1), new SortDirectionProposal("Возр", key + 1) });
        literalArgTyped = "";
        literalArgListConfirmed = true;
    }

    /**
     * Граница текущего сегмента литерала-аргумента: последняя точка между открывающей
     * кавычкой и кареткой, иначе сама кавычка; {@code -1} — не литерал-аргумент вызова.
     * Список EDT в литерале иерархический: в {@code Тип("")} первый уровень —
     * {@code СправочникСсылка}, а после {@code СправочникСсылка.} — уже имена справочников
     * (замер 29.09.2026: 2589 пунктов против 109). Поэтому расчёт, кэш и фильтр ведутся от
     * этой границы — как у слов, где после точки начинается новый контекст.
     * В литерале с текстом запроса (issue 837) граница — символ перед текущим словом, в том
     * числе когда литерал — аргумент вызова ({@code Новый Запрос("ВЫБРАТЬ …")}).
     */
    private static int literalArgKeyAt(IDocument doc, int caret)
    {
        int queryKey = BslQueryLiteralSupport.segmentKeyAt(doc, caret);
        if (queryKey >= 0)
            return queryKey;
        int directionKey = sortDirectionKeyAt(doc, caret);
        if (directionKey >= 0)
            return directionKey;
        int quote = BslAssistSourceHeuristics.literalCallOpenQuote(doc, caret);
        if (quote < 0)
        {
            // Многострочный литерал состоит из нескольких партиций EDT.
            if (!(doc instanceof IXtextDocument) || caret <= 0 || caret > doc.getLength())
                return -1;
            try
            {
                var partition = doc.getPartition(caret - 1);
                if (!org.eclipse.xtext.ui.editor.model.TerminalsTokenTypeToPartitionMapper
                    .STRING_LITERAL_PARTITION.equals(partition.getType()))
                    return -1;
                quote = BslQueryLiteralSupport.literalOpenQuoteBefore(doc, caret);
                if (quote < 0)
                    return -1;
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return -1;
            }
        }
        try
        {
            for (int i = caret - 1; i > quote; i--)
            {
                char c = doc.getChar(i);
                if (c == '.' || c == ',')
                    return i;
                if (c == '|')
                {
                    int lineStart = doc.getLineOffset(doc.getLineOfOffset(i));
                    if (doc.get(lineStart, i - lineStart).isBlank())
                        return i;
                }
            }
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return -1;
        }
        return quote;
    }

    /** Каретка в литерале с текстом запроса (issue 837): список даёт редактор запроса, не EDT. */
    private static boolean isQueryLiteralSegment(IDocument doc, int caret)
    {
        return BslQueryLiteralSupport.segmentKeyAt(doc, caret) >= 0;
    }

    /**
     * Текст документа вне литерала (до его начала и после конца) на момент расчёта списка. Значения литерала
     * зависят от кода вокруг (issue 888: ключи структуры по месту её передачи), поэтому правка снаружи делает
     * список устаревшим. Набор внутри литерала отпечаток не меняет.
     */
    private record LiteralOutside(String before, String after, char delimiter)
    {
        static LiteralOutside of(IDocument doc, int key)
        {
            if (doc == null || key < 0 || key >= doc.getLength())
                return null;
            try
            {
                var partition = doc.getPartition(key);
                if (!org.eclipse.xtext.ui.editor.model.TerminalsTokenTypeToPartitionMapper
                    .STRING_LITERAL_PARTITION.equals(partition.getType()))
                    return null;
                int end = partition.getOffset() + partition.getLength();
                return new LiteralOutside(doc.get(0, partition.getOffset()),
                    doc.get(end, doc.getLength() - end), doc.getChar(key));
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return null;
            }
        }

        static boolean isCurrent(LiteralOutside recorded, IDocument doc, int key)
        {
            if (recorded == null)
                return true;
            LiteralOutside now = of(doc, key);
            boolean current = now != null && recorded.before.equals(now.before)
                && recorded.after.equals(now.after) && recorded.delimiter == now.delimiter;
            return current;
        }
    }

    private LiteralOutside literalArgOutside;
    private LiteralOutside literalArgJobOutside;
    private LiteralOutside literalArgEmptyOutside;
    private ICompletionProposal[] literalArgList = EMPTY;
    private static final int LITERAL_QUOTE_AUTO_OPEN_LIMIT = 50;
    private int literalArgSourceVariantCount;
    private boolean literalArgListConfirmed;
    private IDocument literalArgDoc;
    private int literalArgQuote = -1;
    private String literalArgTyped = ""; //$NON-NLS-1$
    private Job literalArgJob;
    private int literalArgJobQuote = -1;
    private IDocument literalArgJobDoc;
    private String literalArgJobTyped;
    /** Последний {@code onReady}, пришедший, пока расчёт литерала в полёте (только UI). */
    private Runnable literalArgJobOnReady;
    /** Расчёт в полёте добавляет имена issue 844 («Имя.Б», см. scheduleLiteralArgListInBackground). */
    private boolean literalArgJobNames;
    /** Расчёт литерала запущен и ещё не опубликован на UI (или брошен). */
    private volatile boolean literalArgBusy;
    private volatile int literalArgEpoch;

    private static String literalTyped(IDocument doc, int quote, int caret)
    {
        try
        {
            return caret > quote ? doc.get(quote + 1, caret - quote - 1) : ""; //$NON-NLS-1$
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
    }

    // Пустой ответ EDT с начала сегмента — сегмент пуст целиком, поэтому в тексте вроде
    // Сообщить("длинная фраза") расчёт не повторяется ни на букве, ни на Backspace.
    private IDocument literalArgEmptyDoc;
    private int literalArgEmptyQuote = -1;
    private String literalArgEmptyTyped;

    private boolean isLiteralArgKnownEmpty(IDocument doc, int quote, String typed)
    {
        return doc == literalArgEmptyDoc && quote == literalArgEmptyQuote
            && literalArgEmptyTyped != null && typed.length() >= literalArgEmptyTyped.length()
            && typed.regionMatches(true, 0, literalArgEmptyTyped, 0, literalArgEmptyTyped.length())
            && LiteralOutside.isCurrent(literalArgEmptyOutside, doc, quote);
    }

    /**
     * Фильтр для списка литерала: текст, набранный в текущем сегменте (после кавычки или
     * последней точки). Список фона полный для сегмента (зонд с его начала), сужать его —
     * наша задача, как у списка слов; штатный фильтр при открытии окна в литерале пуст.
     * Без списка литерала — {@code fallback}.
     */
    private String literalArgFilter(IDocument doc, int caret, String fallback)
    {
        if (literalArgListForCaret(doc, caret) == null)
            return fallback;
        String typed = literalTyped(doc, literalArgQuote, caret);
        if (typed == null)
            return fallback;
        // Свободный текст литерала: перед словом бывают скобки, пробелы, знаки — «(Перечисление».
        // Фильтр — только набираемое слово, иначе ему не подходит ничто.
        for (int i = 0; i < typed.length(); i++)
        {
            if (!isFilterChar(typed.charAt(i)))
                return computeIdentifierFilter(doc, caret);
        }
        return typed;
    }

    /**
     * Режим без ИР, каретка в строковом литерале, а списка текущего сегмента нет и
     * это не Ctrl+Space: запросить список в фоне (публикация откроет или обновит окно).
     *
     * @return {@code true} — вызывающий не должен показывать другие списки литерала: они
     *     от другого сегмента или другого места.
     */
    private boolean requestLiteralArgListOnMiss(ITextViewer viewer, int caret, String why)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (ManualInvocationDetect.isActive() || literalArgKeyAt(doc, caret) < 0
            || literalArgListForCaret(doc, caret) != null || isLiteralArgIrMode(viewer))
            return false;
        scheduleLiteralArgListInBackground(viewer, caret, why,
            () -> ContentAssistSessionReloader.openLiteralArgPopupFor(viewer));
        return true;
    }

    /** С ИР литералом занимается ИР-путь — список литерала-аргумента только без ИР. */
    private boolean isLiteralArgIrMode(ITextViewer viewer)
    {
        if (hasIrProposalsForCurrentContext())
            return true;
        SourceViewer sourceViewer = viewer instanceof SourceViewer sv ? sv : null;
        return sourceViewer != null && IrBslExpressionHtmlSupport.resolveIrSessionForAssist(
            resolveEditorForLiteralAudit(viewer), sourceViewer) != null;
    }

    /** Готовая база текущего сегмента, в том числе подтверждённая пустая. */
    ICompletionProposal[] literalArgPopupBaseForCaret(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ICompletionProposal[] list = literalArgListForCaret(doc, caret);
        return list != null && (literalArgListConfirmed || !containsOnlyTemplateProposals(list))
            ? list : null;
    }

    String literalArgPopupFilterForCaret(ITextViewer viewer, int caret)
    {
        return literalArgFilter(viewer != null ? viewer.getDocument() : null, caret,
            SmartFilterTracker.getCurrentFilter());
    }

    boolean hasReadyLiteralArgListForCaret(ITextViewer viewer, int caret)
    {
        ICompletionProposal[] list = literalArgPopupBaseForCaret(viewer, caret);
        // Ноль совпадений с введённым префиксом не делает готовую базу неполной.
        return list != null;
    }

    /** По кавычке — небольшой список либо слово с разрешающей автооткрытие премией, как в ИР. */
    boolean allowsLiteralQuoteAutoOpen(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ICompletionProposal[] list = literalArgPopupBaseForCaret(viewer, caret);
        if (list != null)
            BslExpectedTypePremiums.ensure(doc, caret, list);
        int count = list != null ? literalArgSourceVariantCount : 0;
        boolean premium = list != null && BslExpectedTypePremiums.hasAutoOpenWord(doc, caret);
        boolean allowed = count > 0 && count <= LITERAL_QUOTE_AUTO_OPEN_LIMIT || premium;
        return allowed;
    }

    private ICompletionProposal[] literalArgListForCaret(IDocument doc, int caret)
    {
        if (doc == null || doc != literalArgDoc
            || literalArgList.length == 0 && !literalArgListConfirmed)
            return null;
        int quote = literalArgKeyAt(doc, caret);
        if (quote < 0 || quote != literalArgQuote)
            return null;
        String typed = literalTyped(doc, quote, caret);
        if (typed == null || typed.length() < literalArgTyped.length()
            || !typed.regionMatches(true, 0, literalArgTyped, 0, literalArgTyped.length()))
            return null;
        if (!LiteralOutside.isCurrent(literalArgOutside, doc, quote))
            return null;
        return literalArgList;
    }

    /**
     * Готовый список литерала документа устарел без правки текста (опубликован сеанс менеджера временных
     * таблиц, issue 889): следующий расчёт посчитает его заново. Только UI.
     */
    void invalidateLiteralArgList(IDocument doc)
    {
        if (doc == null || doc != literalArgDoc)
            return;
        literalArgDoc = null;
        literalArgList = EMPTY;
        literalArgSourceVariantCount = 0;
        literalArgListConfirmed = false;
    }

    private void storeLiteralArgList(IDocument doc, int caret, ICompletionProposal[] list)
    {
        int quote = literalArgKeyAt(doc, caret);
        String typed = quote >= 0 ? literalTyped(doc, quote, caret) : null;
        if (typed == null || list == null || list.length == 0)
            return;
        literalArgDoc = doc;
        literalArgQuote = quote;
        literalArgTyped = typed;
        literalArgOutside = LiteralOutside.of(doc, quote);
        // В обёртках, как список слов: иначе при пустом фильтре окно получает сырые
        // предложения EDT и рисует штатную, а не нашу подсветку вхождений фильтра.
        cacheLiteralArgProposals(list);
        literalArgListConfirmed = false;
    }

    private void cacheLiteralArgProposals(ICompletionProposal[] source)
    {
        // Размер для автооткрытия берётся до добавления контекстных предложений.
        int count = TextNameProposals.countNativeVariants(source, LITERAL_QUOTE_AUTO_OPEN_LIMIT + 1);
        literalArgList = buildDelegateOrderedList(source);
        literalArgSourceVariantCount = count;
    }

    /**
     * Список для строкового литерала в режиме без ИР — только в фоне: такт набора
     * в литерале ничего не ждёт. Готовый список кладётся в кэш
     * литерала, {@code onReady} выполняется на UI через ворота показа и только если каретка
     * всё ещё в том же литерале, а список непуст.
     *
     * @return {@code true}, если список уже есть или расчёт запущен/идёт.
     */
    boolean scheduleLiteralArgListInBackground(ITextViewer viewer, int caret, String why,
                                               Runnable onReady)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int quote = literalArgKeyAt(doc, caret);
        String method = BslAssistSourceHeuristics.literalCallMethodName(doc, caret);
        String typed = quote >= 0 ? literalTyped(doc, quote, caret) : null;
        if (quote < 0 || typed == null)
            return false;
        if (sortDirectionKeyAt(doc, caret) == quote)
            prepareSortDirections(doc, caret, quote);
        if (literalArgPopupBaseForCaret(viewer, caret) != null)
        {
            if (onReady != null && !ContentAssistSessionReloader.requestGatedShow(viewer,
                "literalArgCached", onReady)) //$NON-NLS-1$
                return false;
            return true;
        }
        // Первый расчёт по сегменту побеждает, как у списка слов (reuse inFlight/pendingUi):
        // он с начала сегмента, его список полный, и после открытия окно догоняет набор
        // фильтрацией. Новый расчёт на каждую букву только множил параллельные вызовы EDT
        // (замер 29.09.2026: три расчёта на «в/ва/вап»).
        // «В полёте» — до публикации на UI, а не до конца Job: публикация ждёт ворот показа.
        // «Имя.Б» — первая буква после точки за идентификатором: обычным текстом это вряд ли
        // окажется, поэтому имена issue 844 (свойства и методы типа/модуля) — и без Ctrl+Space.
        // Сразу после точки — ещё нет: «т.е.» и т.п.
        final boolean namesAfterDot = isIdentifierDotKey(doc, quote) && !typed.isEmpty()
            && Character.isLetter(typed.charAt(0));
        if (literalArgBusy && literalArgJobDoc == doc
            && literalArgJobQuote == quote && literalArgJobTyped != null
            && typed.length() >= literalArgJobTyped.length()
            && typed.regionMatches(true, 0, literalArgJobTyped, 0, literalArgJobTyped.length())
            && (literalArgJobNames || !namesAfterDot)
            && LiteralOutside.isCurrent(literalArgJobOutside, doc, quote))
        {
            if (onReady != null)
                literalArgJobOnReady = onReady;
            return true;
        }
        if (isLiteralArgKnownEmpty(doc, quote, typed))
            return false;
        if (BslQueryLiteralSupport.segmentKeyAt(doc, caret) == quote)
            return scheduleQueryLiteralList(viewer, doc, quote, onReady);
        if (isQuerySetParameterCall(method))
            return scheduleQueryParameterList(viewer, doc, quote, caret, onReady);
        warmBslDocumentListener(viewer);
        if (!BslDataEventGuard.install(doc))
            return false;
        if (literalArgJob != null)
            literalArgJob.cancel();
        final int epoch = ++literalArgEpoch;
        literalArgJobQuote = quote;
        literalArgJobDoc = doc;
        literalArgJobOutside = LiteralOutside.of(doc, quote);
        final LiteralOutside outside = literalArgJobOutside;
        // Зонд на начале сегмента — как у списка слов (зонд на начале слова): у EDT пустой
        // префикс, список полный и годен всему сегменту, включая Backspace. Ключ набранного
        // поэтому пустой: кэш, «в полёте» и «заведомо пусто» относятся ко всему сегменту.
        literalArgJobTyped = ""; //$NON-NLS-1$
        literalArgJobOnReady = onReady;
        literalArgJobNames = namesAfterDot;
        literalArgBusy = true;
        ContentAssistSessionReloader.armShowGate(viewer);
        final long tSchedule = System.nanoTime();
        Job job = new Job("SCAP literal arg list") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                DELEGATE_LOCK_WAIT_BG.set(Boolean.TRUE);
                if (namesAfterDot)
                    TEXT_NAMES_AFTER_DOT.set(Boolean.TRUE);
                Thread worker = Thread.currentThread();
                int workerPriority = worker.getPriority();
                raiseAssistWorkerPriority(worker);
                BslXtextDocumentHook.markAssistBackground(true);
                DELEGATE_STALE_CHECK.set(() -> epoch != literalArgEpoch);
                boolean handedToUi = false;
                try
                {
                    long tStart = System.nanoTime();
                    ICompletionProposal[] raw = EMPTY;
                    java.util.Map<Object, Object> events = java.util.Collections.emptyMap();
                    String error = null;
                    // Пустой ответ окончателен после расчёта по текущей модели
                    // и подготовки доступных тел вызываемых методов.
                    if (monitor.isCanceled() || epoch != literalArgEpoch)
                        return Status.CANCEL_STATUS;
                    try
                    {
                        // Зонд в начале сегмента (за кавычкой или за последней точкой). Позиции замены переносить не
                        // нужно: ConfigurableCompletionProposal.apply(doc, trigger, offset)
                        // сам берёт длину замены как offset − replacementOffset, а validate
                        // сверяет набранное от replacementOffset до каретки.
                        raw = BslDataEventGuard.runIsolated(() -> computeLiteralListWithSourceModules(viewer,
                            doc, quote + 1, monitor, () -> monitor.isCanceled() || epoch != literalArgEpoch
                                || !LiteralOutside.isCurrent(outside, doc, quote)
                                || System.nanoTime() - tStart >= 15_000_000_000L));
                        events = BslDataEventGuard.drainIsolated(doc);
                        if (raw == null)
                            return Status.CANCEL_STATUS;
                    }
                    catch (Exception | LinkageError e)
                    {
                        if (isCanceledByNewerRequest(e))
                        {
                            return Status.CANCEL_STATUS;
                        }
                        error = e.getClass().getSimpleName() + ": " + e.getMessage(); //$NON-NLS-1$
                        raw = EMPTY;
                    }
                    if (error != null)
                    {
                        return Status.CANCEL_STATUS;
                    }
                    final ICompletionProposal[] list = stripIrProposals(
                        unwrapProposals(raw == null ? EMPTY : raw));
                    final java.util.Map<Object, Object> dataEvents = events;
                    if (monitor.isCanceled() || epoch != literalArgEpoch)
                        return Status.CANCEL_STATUS;
                    handedToUi = ContentAssistSessionReloader.requestGatedShow(viewer, "literalArg", () -> //$NON-NLS-1$
                    {
                        // Без собственных вариантов EDT (только шаблоны, Напарник) смысл литерала
                        // неизвестен — само окно не открываем (ф = "" давал «ВЫБРАТЬ»). Пустоту не
                        // публикуем: она заслонила бы список Ctrl+Space в этом литерале.
                        boolean known = TextNameProposals.hasNativeVariants(list) && list.length > 0;
                        if (known)
                        {
                            publishLiteralArgList(viewer, epoch, quote, doc, list, dataEvents, tSchedule);
                            return;
                        }
                        if (epoch != literalArgEpoch)
                            return;
                        literalArgBusy = false;
                        literalArgJobOnReady = null;
                        // Сразу после «Имя.» пустоту не запоминаем: первая буква ещё спросит имена.
                        if (namesAfterDot || !isIdentifierDotKey(doc, quote))
                            markLiteralArgEmpty(doc, quote);
                        // Как при публикации: записи штатного расчёта переносятся в реальный документ.
                        if (viewer.getDocument() == doc)
                            BslDataEventGuard.mergeIntoReal(doc, dataEvents);
                    });
                    return Status.OK_STATUS;
                }
                catch (StackOverflowError e)
                {
                    return Status.CANCEL_STATUS;
                }
                finally
                {
                    // Брошенный без публикации расчёт не держит литерал: следующая буква
                    // запустит новый. Опубликованный снимает флаг сам, на UI.
                    if (!handedToUi && epoch == literalArgEpoch)
                        literalArgBusy = false;
                    TEXT_NAMES_AFTER_DOT.remove();
                    DELEGATE_STALE_CHECK.remove();
                    DELEGATE_LOCK_WAIT_BG.remove();
                    BslXtextDocumentHook.markAssistBackground(false);
                    restoreAssistWorkerPriority(worker, workerPriority);
                }
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        literalArgJob = job;
        job.schedule();
        return true;
    }

    /**
     * Список сегмента литерала-запроса (issue 837). Скрытый редактор запроса живёт на
     * виджетах, поэтому расчёт идёт на UI — из ворот показа, вместе с публикацией: такт набора
     * его не ждёт. Кэш, «в полёте» и «заведомо пусто» — общие с литералом-аргументом.
     */
    private boolean scheduleQueryLiteralList(ITextViewer viewer, IDocument doc, int key, Runnable onReady)
    {
        if (literalArgJob != null)
            literalArgJob.cancel();
        final int epoch = ++literalArgEpoch;
        literalArgJobQuote = key;
        literalArgJobDoc = doc;
        literalArgJobOutside = LiteralOutside.of(doc, key);
        literalArgJobTyped = ""; //$NON-NLS-1$
        literalArgJobOnReady = onReady;
        literalArgBusy = true;
        ContentAssistSessionReloader.armShowGate(viewer);
        final long tSchedule = System.nanoTime();
        boolean handed = ContentAssistSessionReloader.requestGatedShow(viewer, "queryLiteral", () -> //$NON-NLS-1$
        {
            if (epoch != literalArgEpoch)
                return;
            IDocument liveDoc = viewer.getDocument();
            int liveCaret = resolveWidgetCaret(viewer);
            // Каретка ушла из сегмента — расчёт не нужен, publish отметит отказ.
            ICompletionProposal[] list = liveDoc == doc && liveCaret >= 0
                && literalArgKeyAt(liveDoc, liveCaret) == key
                ? BslQueryLiteralSupport.compute(viewer, key) : EMPTY;
            publishLiteralArgList(viewer, epoch, key, doc, list, Collections.emptyMap(), tSchedule);
        });
        if (!handed && epoch == literalArgEpoch)
            literalArgBusy = false;
        return handed;
    }

    private static boolean isQuerySetParameterCall(String method)
    {
        return "УстановитьПараметр".equalsIgnoreCase(method) || "SetParameter".equalsIgnoreCase(method); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Литерал — имя параметра в {@code Запрос.УстановитьПараметр("…")}. Смысла этого литерала EDT
     * не знает, а список, который она в нём даёт, к параметрам отношения не имеет. Поэтому
     * автооткрытие — только со списком параметров текста запроса из его модели (расширенный
     * расчёт типов), иначе окна нет. Ctrl+Space использует тот же источник имён на UI.
     */
    private boolean scheduleQueryParameterList(ITextViewer viewer, IDocument doc, int quote, int caret,
                                               Runnable onReady)
    {
        // После точки в литерале имени параметра уже нет.
        if (!(doc instanceof IXtextDocument xtext)
            || quote != BslAssistSourceHeuristics.literalCallOpenQuote(doc, caret))
        {
            markLiteralArgEmpty(doc, quote);
            return false;
        }
        if (literalArgJob != null)
            literalArgJob.cancel();
        final int epoch = ++literalArgEpoch;
        literalArgJobQuote = quote;
        literalArgJobDoc = doc;
        literalArgJobOutside = LiteralOutside.of(doc, quote);
        literalArgJobTyped = ""; //$NON-NLS-1$
        literalArgJobOnReady = onReady;
        literalArgBusy = true;
        ContentAssistSessionReloader.armShowGate(viewer);
        final long tSchedule = System.nanoTime();
        Job job = new Job("SCAP query parameters") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                java.util.function.BooleanSupplier abort = () -> monitor.isCanceled() || epoch != literalArgEpoch;
                boolean handedToUi = false;
                try
                {
                    if (!ContentAssistSessionReloader.waitModelReadyUpTo(doc, Integer.MAX_VALUE, abort))
                    {
                        return Status.CANCEL_STATUS;
                    }
                    Map<String, com._1c.g5.v8.dt.mcore.Property> names = xtext.readOnly(
                        resource -> BslQueryResultTypes.queryParametersAt(resource, quote + 1));
                    if (abort.getAsBoolean())
                        return Status.CANCEL_STATUS;
                    handedToUi = ContentAssistSessionReloader.requestGatedShow(viewer, "queryParameters", () -> //$NON-NLS-1$
                    {
                        if (names != null && !names.isEmpty())
                        {
                            publishLiteralArgList(viewer, epoch, quote, doc, queryParameterProposals(viewer, names, quote + 1),
                                Collections.emptyMap(), tSchedule);
                            return;
                        }
                        // Пустой список не публикуем: подтверждённая пустота заслонила бы
                        // штатный список Ctrl+Space в этом литерале.
                        if (epoch != literalArgEpoch)
                            return;
                        literalArgBusy = false;
                        literalArgJobOnReady = null;
                        markLiteralArgEmpty(doc, quote);
                    });
                    return Status.OK_STATUS;
                }
                catch (RuntimeException | LinkageError e)
                {
                    Global.logError("SmartContentAssistProcessor", "scheduleQueryParameterList", e); //$NON-NLS-1$ //$NON-NLS-2$
                    return Status.CANCEL_STATUS;
                }
                finally
                {
                    if (!handedToUi && epoch == literalArgEpoch)
                        literalArgBusy = false;
                }
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        literalArgJob = job;
        job.schedule();
        return true;
    }

    /** Граница сегмента литерала — точка сразу за идентификатором («Справочник.»). */
    private static boolean isIdentifierDotKey(IDocument doc, int key)
    {
        try
        {
            return doc != null && key > 0 && doc.getChar(key) == '.'
                && Character.isLetterOrDigit(doc.getChar(key - 1));
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return false;
        }
    }

    /** На {@code wordStart} уже набрана буква, а перед ним — «Имя.». */
    private static boolean isLetterAfterIdentifierDot(IDocument doc, int wordStart)
    {
        try
        {
            return isIdentifierDotKey(doc, wordStart - 1) && wordStart < doc.getLength()
                && Character.isLetter(doc.getChar(wordStart));
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return false;
        }
    }

    /** Литерал без списка для автооткрытия: следующие буквы в нём расчёт не запускают. */
    private void markLiteralArgEmpty(IDocument doc, int quote)
    {
        literalArgEmptyDoc = doc;
        literalArgEmptyQuote = quote;
        literalArgEmptyTyped = ""; //$NON-NLS-1$
        literalArgEmptyOutside = LiteralOutside.of(doc, quote);
    }

    /** UI: предложения параметров запроса; длину замены Xtext берёт при вставке от {@code offset}. */
    private static ICompletionProposal[] queryParameterProposals(ITextViewer viewer,
        Map<String, com._1c.g5.v8.dt.mcore.Property> names, int offset)
    {
        Image image = queryParameterIcon();
        ICompletionProposal[] proposals = new ICompletionProposal[names.size()];
        int i = 0;
        for (var entry : names.entrySet())
        {
            String name = entry.getKey();
            ConfigurableCompletionProposal proposal = new ConfigurableCompletionProposal(name,
                offset, 0, name.length(), image, new StyledString(name), null, null);
            BslLiteralValues.describeProposal(proposal, entry.getValue(), viewer);
            proposals[i++] = proposal;
        }
        return proposals;
    }

    /**
     * Подготовка чужого модуля выполняется между проходами, когда блокировки делегата
     * и модели вызывающего модуля уже отпущены.
     */
    private ICompletionProposal[] computeLiteralListWithSourceModules(ITextViewer viewer, IDocument doc,
        int offset, IProgressMonitor monitor, java.util.function.BooleanSupplier abort)
    {
        Set<URI> attempted = new HashSet<>();
        while (!abort.getAsBoolean())
        {
            Set<URI> missing = new java.util.LinkedHashSet<>();
            ICompletionProposal[] result = BslLiteralValues.collectMissingCompletionModules(missing,
                () -> computeDelegateListOnReadyModel(viewer, offset, abort));
            missing.removeAll(attempted);
            if (result == null || missing.isEmpty())
                return result;

            boolean prepared = false;
            Job.getJobManager().beginRule(ForeignModuleModel.SERIAL, monitor);
            try
            {
                for (URI uri : missing)
                {
                    if (abort.getAsBoolean())
                        return null;
                    attempted.add(uri);
                    var file = ForeignModuleModel.fileOf(uri);
                    try
                    {
                        var model = file != null ? Activator.prepareBslModule(uri, file, true) : null;
                        prepared |= model != null && model.resource() != null;
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        // Остальные модули ещё можно подготовить. При полном промахе остаётся исходный список.
                    }
                }
            }
            finally
            {
                Job.getJobManager().endRule(ForeignModuleModel.SERIAL);
            }
            if (!prepared)
                return result;
            BslDataEventGuard.drainIsolated(doc);
        }
        return null;
    }

    /**
     * Фоновый расчёт по текущей модели. Даём штатному редактору обновить её самостоятельно,
     * пока запрос актуален: открытие списка в другом контексте не должно ждать разбора литерала.
     */
    private ICompletionProposal[] computeDelegateListOnReadyModel(ITextViewer viewer,
        int probeOffset, java.util.function.BooleanSupplier abort)
    {
        IDocument doc = viewer.getDocument();
        if (doc instanceof IXtextDocument xtext && ContentAssistSessionReloader.supportsAssistSnapshot(doc))
        {
            long started = System.nanoTime();
            ContentAssistSessionReloader.logAssistTiming(doc, "backgroundSnapshot", started, //$NON-NLS-1$
                "offset=" + probeOffset); //$NON-NLS-1$
            while (!abort.getAsBoolean() && System.nanoTime() - started < 15_000_000_000L)
            {
                ICompletionProposal[] result = ContentAssistSessionReloader.tryComputeOnCurrentAssistSnapshot(
                    xtext, abort, () -> computeMemberStockViaSelectionProxy(viewer, probeOffset));
                if (result != null)
                    return result;
                BslDataEventGuard.drainIsolated(doc);
                try
                {
                    Thread.sleep(25);
                }
                catch (InterruptedException interrupted)
                {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
            return null;
        }
        while (!abort.getAsBoolean())
        {
            if (!ContentAssistSessionReloader.waitModelReadyUpTo(doc, Integer.MAX_VALUE, abort))
            {
                return null;
            }
            String text = doc.get();
            ICompletionProposal[] result = computeMemberStockViaSelectionProxy(viewer, probeOffset);
            boolean sameText = text.equals(doc.get());
            boolean currentModel = ContentAssistSessionReloader.isModelCurrent(doc);
            if (sameText && currentModel)
                return result;
            // Эти записи относятся к отброшенному ответу, в UI их переносить нельзя.
            BslDataEventGuard.drainIsolated(doc);
        }
        return null;
    }

    /**
     * UI (ворота показа): кэш литерала и последний {@code onReady} (пришедший в том числе
     * от букв, набранных, пока расчёт был в полёте), если каретка в том же литерале.
     */
    private void publishLiteralArgList(ITextViewer viewer, int epoch, int quote, IDocument doc,
                                       ICompletionProposal[] list,
                                       java.util.Map<Object, Object> dataEvents,
                                       long tSchedule)
    {
        Runnable onReady = literalArgJobOnReady;
        if (epoch == literalArgEpoch)
        {
            literalArgBusy = false;
            literalArgJobOnReady = null;
        }
        IDocument liveDoc = viewer != null ? viewer.getDocument() : null;
        int liveCaret = resolveWidgetCaret(viewer);
        String drop = null;
        if (epoch != literalArgEpoch)
            drop = "epoch"; //$NON-NLS-1$
        else if (liveDoc != doc || liveCaret < 0
            || literalArgKeyAt(liveDoc, liveCaret) != quote)
            drop = "leftLiteral"; //$NON-NLS-1$
        else if (list.length == 0)
        {
            literalArgEmptyDoc = doc;
            literalArgEmptyQuote = quote;
            literalArgEmptyTyped = literalArgJobTyped;
            literalArgEmptyOutside = literalArgJobOutside;
        }
        if (drop != null)
        {
            return;
        }
        ICompletionProposal[] existing = literalArgListForCaret(liveDoc, liveCaret);
        if (existing != null && !containsOnlyTemplateProposals(existing)
            && containsOnlyTemplateProposals(list))
        {
            return;
        }
        BslDataEventGuard.mergeIntoReal(liveDoc, dataEvents);
        literalArgDoc = doc;
        literalArgQuote = quote;
        literalArgTyped = literalArgJobTyped != null ? literalArgJobTyped : ""; //$NON-NLS-1$
        literalArgOutside = literalArgJobOutside;
        // В обёртках, как список слов (см. storeLiteralArgList).
        cacheLiteralArgProposals(list);
        literalArgListConfirmed = true;
        boolean activePopup = ContentAssistSessionReloader.getActiveProcessor() == this
            && ContentAssistSessionReloader.getActiveViewer() == viewer && isPopupVisible();
        if (onReady != null)
            onReady.run();
        else if (activePopup)
            // manualFullBase приходит без onReady: обновить уже открытый список тем же
            // алгоритмом, которым публикуются ИР и премии, из новой базы литерала.
            ContentAssistSessionReloader.refreshPopupIfOpen(liveCaret);
    }

    private ICompletionProposal[] computeLiteralPassthroughImpl(ITextViewer viewer, int offset, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int directionKey = sortDirectionKeyAt(doc, caret);
        if (directionKey >= 0)
        {
            prepareSortDirections(doc, caret, directionKey);
            return filterSortDirections(literalArgList, literalArgFilter(doc, caret, ""));
        }
        ensureFullListForContext(viewer, doc, caret, false);
        rebindIrSnapshotContext();
        String filter = literalArgFilter(doc, caret, SmartFilterTracker.getCurrentFilter());
        // Явный вызов тоже получает параметры запроса: штатный BSL-список
        // не знает смысла первого аргумента УстановитьПараметр.
        int parameterQuote = BslAssistSourceHeuristics.literalCallOpenQuote(doc, caret);
        if (ManualInvocationDetect.isActive() && doc instanceof IXtextDocument xtext
            && parameterQuote >= 0 && parameterQuote == literalArgKeyAt(doc, caret)
            && isQuerySetParameterCall(BslAssistSourceHeuristics.literalCallMethodName(doc, caret)))
        {
            try
            {
                Map<String, com._1c.g5.v8.dt.mcore.Property> names = xtext.readOnly(
                    resource -> BslQueryResultTypes.queryParametersAt(resource, parameterQuote + 1));
                if (names != null && !names.isEmpty())
                {
                    storeLiteralArgList(doc, caret, queryParameterProposals(viewer, names, parameterQuote + 1));
                    // Общий кэш EDT не должен вытеснить имена более длинным списком.
                    clearDelegateSyncProbe();
                    // Имена собраны целиком, без ограничения текущим префиксом.
                    literalArgTyped = ""; //$NON-NLS-1$
                    filter = literalArgFilter(doc, caret, filter);
                }
            }
            catch (RuntimeException | LinkageError failure)
            {
                // Не удалось определить параметры — остаётся штатный список EDT.
            }
        }
        ICompletionProposal[] edtClean = resolveStockLiteralProposalSource(viewer, caret);
        // В литерале с запросом список EDT не подставляем (issue 837): он про строку BSL.
        if (edtClean.length == 0 && delegateListCache.length > 0
            && !isQueryLiteralSegment(doc, caret))
            edtClean = stripIrProposals(unwrapProposals(delegateListCache));
        // Литерал — аргумент вызова, списка текущего сегмента ещё нет (issue 628). Без
        // Ctrl+Space — только фон, набор в литерале не ждёт штатного расчёта; списки прошлого
        // сегмента или другого места не показываем (после точки это другой уровень).
        if (requestLiteralArgListOnMiss(viewer, caret, "passthrough")) //$NON-NLS-1$
            edtClean = EMPTY;
        // Ctrl+Space — разовый зонд делегата EDT на UI: список просили явно. В литерале с
        // запросом — расчёт скрытого редактора запроса от начала слова (issue 837).
        else if ((edtClean.length == 0 || isQueryLiteralSegment(doc, caret))
            && ManualInvocationDetect.isActive()
            && literalArgListForCaret(doc, caret) == null && literalArgKeyAt(doc, caret) >= 0)
        {
            boolean query = isQueryLiteralSegment(doc, caret);
            int quote = literalArgKeyAt(doc, caret);
            String typed = literalTyped(doc, quote, caret);
            Set<URI> missing = new HashSet<>();
            ICompletionProposal[] probed = query
                ? BslQueryLiteralSupport.compute(viewer, quote)
                : unwrapProposals(BslLiteralValues.collectMissingCompletionModules(missing,
                    () -> probeLiteralDelegateBest(viewer, offset, caret)));
            edtClean = stripIrProposals(probed);
            // Фон дождётся модели и подготовит тела методов. Пустой ответ на начале сегмента
            // тоже требует прогона по готовой модели, например сразу после правки тела обёртки.
            if (!missing.isEmpty() && literalArgEmptyDoc == doc && literalArgEmptyQuote == quote)
                literalArgEmptyDoc = null;
            if (!query && (edtClean.length == 0 || !missing.isEmpty() || typed != null && !typed.isEmpty()))
                scheduleLiteralArgListInBackground(viewer, caret, "manualFullBase", null); //$NON-NLS-1$
            storeLiteralArgList(doc, caret, edtClean);
            // Список запроса посчитан от начала слова — годен всему сегменту.
            if (query && literalArgDoc == doc && literalArgQuote == literalArgKeyAt(doc, caret))
                literalArgTyped = ""; //$NON-NLS-1$
            // Дальше — сохранённый список в обёртках и фильтр по нему (до сохранения фильтр
            // был штатный): иначе первое окно Ctrl+Space шло со штатной подсветкой.
            ICompletionProposal[] stored = literalArgListForCaret(doc, caret);
            if (stored != null)
            {
                edtClean = stored;
                filter = literalArgFilter(doc, caret, filter);
            }
            uiBlockLog("computeLiteralPassthrough.literalArgProbe", "off=" + offset //$NON-NLS-1$ //$NON-NLS-2$
                + " caret=" + caret + " n=" + edtClean.length); //$NON-NLS-1$ //$NON-NLS-2$
        }
        int edtN = edtClean.length;
        int irN = isIrWordsResolvedForContext() ? irProposals.length : 0;
        uiBlockLog("computeLiteralPassthrough.noDelegateUi", "off=" + offset //$NON-NLS-1$ //$NON-NLS-2$
            + " caret=" + caret //$NON-NLS-1$
            + " edtN=" + edtN //$NON-NLS-1$
            + " irN=" + irN //$NON-NLS-1$
            + " irCtx=" + irSnapshotContextKey //$NON-NLS-1$
            + " ctx=" + fullListContextKey); //$NON-NLS-1$
        if (isIrWordsResolvedForContext() && irProposals.length > 0)
        {
            ICompletionProposal[] merged;
            if (edtN == 0 && fullListReady && fullListCache.length > 0
                && irSnapshotContextKey == fullListContextKey)
                merged = fullListCache;
            else if (edtN == 0 && delegateListCache.length > 0)
                merged = mergeIrForDisplay(delegateListCache);
            else
                merged = mergeIrForDisplay(edtClean);
            ICompletionProposal[] result = applyLiteralSmartFilter(merged, filter);
            auditLiteralComputeReturn(viewer, resolveEditorForLiteralAudit(viewer),
                result.length, "computePassthrough", null); //$NON-NLS-1$
            return result;
        }
        ContentAssistSessionReloader reloader = viewer instanceof SourceViewer sv
            ? ContentAssistSessionReloader.forViewer(sv) : null;
        if (reloader != null && reloader.isManualIrAssistPending() && edtN == 0
            && !isIrWordsResolvedForContext())
        {
            return EMPTY;
        }
        ICompletionProposal[] result = edtN > 0 ? edtClean : EMPTY;
        if (result.length > 0)
            rememberInterimDelegateList(result);
        return applyLiteralSmartFilter(result, filter);
    }

    /** Gate EDT для автооткрытия: непустой список предложений. */
    public static boolean mayAutoOpenFromEdt(int proposalCount)
    {
        return proposalCount > 0;
    }

    /** Результат probe delegate для диагностики автооткрытия. */
    public static final class ProbeResult
    {
        public final ICompletionProposal[] proposals;
        public final int count;
        public final int bestOffset;
        private final String offsetsSummary;

        ProbeResult(ICompletionProposal[] proposals, int bestOffset, String offsetsSummary)
        {
            this.proposals = proposals != null ? proposals : EMPTY;
            this.count = this.proposals.length;
            this.bestOffset = bestOffset;
            this.offsetsSummary = offsetsSummary != null ? offsetsSummary : ""; //$NON-NLS-1$
        }

        public String offsetsSummary()
        {
            return offsetsSummary;
        }
    }

    /** Синхронный probe delegate для race автооткрытия (не только literal). */
    public ICompletionProposal[] probeDelegateForCaret(ITextViewer viewer, int caret)
    {
        return probeDelegateForCaretDiag(viewer, caret).proposals;
    }

    ProbeResult probeDelegateForCaretDiag(ITextViewer viewer, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
        addProbeOffset(set, caret);
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot >= 0)
            addProbeOffset(set, dot + 1);
        if (assistant != null)
        {
            addProbeOffset(set, ContentAssistPopupSync.getInvocationOffset(assistant));
            addProbeOffset(set, ContentAssistPopupSync.getFilterOffset(assistant));
        }
        ICompletionProposal[] best = EMPTY;
        int bestOffset = caret;
        StringBuilder offsetsSummary = new StringBuilder();
        for (Integer off : set)
        {
            if (off == null || off < 0)
                continue;
            ICompletionProposal[] raw = probeDelegateOnce(viewer, off);
            int count = raw != null ? raw.length : 0;
            if (offsetsSummary.length() > 0)
                offsetsSummary.append(',');
            offsetsSummary.append(off).append(':').append(count);
            if (count > best.length)
            {
                best = raw != null ? raw : EMPTY;
                bestOffset = off;
            }
        }
        return new ProbeResult(best, bestOffset, offsetsSummary.toString());
    }

    private ICompletionProposal[] probeLiteralDelegateBest(ITextViewer viewer, int offset, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
        addProbeOffset(set, offset);
        addProbeOffset(set, caret);
        if (assistant != null)
        {
            addProbeOffset(set, ContentAssistPopupSync.getInvocationOffset(assistant));
            addProbeOffset(set, ContentAssistPopupSync.getFilterOffset(assistant));
        }
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot >= 0)
            addProbeOffset(set, dot + 1);
        ICompletionProposal[] best = EMPTY;
        StringBuilder perOffset = new StringBuilder();
        for (Integer off : set)
        {
            if (off == null || off < 0)
                continue;
            long tOne = System.nanoTime();
            ICompletionProposal[] raw = probeDelegateOnce(viewer, off);
            int count = raw != null ? raw.length : 0;
            perOffset.append(' ').append(off).append(':').append(count).append('/') //$NON-NLS-1$
                .append((System.nanoTime() - tOne) / 1_000_000L).append("ms"); //$NON-NLS-1$
            if (count > best.length)
                best = raw != null ? raw : EMPTY;
        }
        return best;
    }

    /**
     * После снятия smart-фильтра: сброс interim-кэша и синхронная догрузка полного списка.
     * {@link #rescheduleIdleFullListLoad} при непустом префиксе не вызывается — только прямой {@link #loadFullList}.
     */
    private void applyUnfilteredReloadIfNeeded(ITextViewer viewer)
    {
        if (!SmartAssistFilterState.isUnfilteredReloadPending())
            return;
        lastStableEmptyList = EMPTY;
        lastStableDelegateList = EMPTY;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int caret = resolveWidgetCaret(viewer);
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        boolean reload = shouldReloadDelegateOnUnfiltered();
        if (reload)
        {
            fullListReady = false;
            fullListComplete = false;
            assignFullListCache(EMPTY);
            memberAccessReloadScheduledSeq = -1;
            clearDelegateSyncProbe();
            if (dot < 0)
                scheduleAsyncDelegateLoad(viewer);
            // member-access: полный список — в async fetchStockDelegateList (без sync probe на Ctrl+Space)
        }
        SmartAssistFilterState.clearUnfilteredReloadPending();
    }

    /**
     * Кэш готов — smart-фильтр по полному списку.
     * Кэш не готов — штатный список delegate (popup не пустой), догрузка кэша отложена.
     */
    private ICompletionProposal[] resolveProposalList(ITextViewer viewer, int offset, int caret,
                                                      String filter, boolean smartEnabled)
    {
        long tUi = System.nanoTime();
        ICompletionProposal[] result = EMPTY;
        try
        {
            result = resolveProposalListImpl(viewer, offset, caret, filter, smartEnabled);
            return result;
        }
        finally
        {
            // #region agent log
            uiBlockLog("resolveProposalList", //$NON-NLS-1$
                "ms=" + ((System.nanoTime() - tUi) / 1_000_000L) //$NON-NLS-1$
                    + " caret=" + caret //$NON-NLS-1$
                    + " filter=" + (filter == null ? "" : filter) //$NON-NLS-1$ //$NON-NLS-2$
                    + " smart=" + smartEnabled //$NON-NLS-1$
                    + " cache=" + fullListCache.length //$NON-NLS-1$
                    + " n=" + (result == null ? -1 : result.length) //$NON-NLS-1$
                    + " popup=" + isPopupVisible() //$NON-NLS-1$
                    + " seeded=" + wordListSeededOnUi); //$NON-NLS-1$
            // #endregion
        }
    }

    private ICompletionProposal[] resolveProposalListImpl(ITextViewer viewer, int offset, int caret,
                                                          String filter, boolean smartEnabled)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        restoreCtorTypeCatalog(doc, caret);
        if (doc != null && caret >= 0)
            filter = computeIdentifierFilter(doc, caret);

        if (terminalEmptyMemberAccess && doc != null && caret >= 0)
        {
            int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
            if (dot >= 0 && cachedNonObjectDot == dot)
            {
                debugResolveExit(doc, caret, filter, 0, false, "terminalEmpty", EMPTY); //$NON-NLS-1$
                return EMPTY;
            }
        }

        if (!smartEnabled)
        {
            ICompletionProposal[] alpha = resolveAlphabeticalList(viewer, offset, caret);
            debugResolveExit(doc, caret, filter, 0, false, "alphabetical", alpha); //$NON-NLS-1$
            return alpha;
        }
        if (filter.isEmpty())
        {
            ICompletionProposal[] ordered = resolveDelegateOrderedList(viewer, offset, caret);
            debugResolveExit(doc, caret, filter, 0, false, "delegateOrdered", ordered); //$NON-NLS-1$
            return ordered;
        }

        scheduleEagerFullListLoad(viewer);
        if (isCacheValidForCaret(doc, caret)
            && (!hasIrProposalsForCurrentContext() || isDelegateSyncProbedForContext()))
        {
            ICompletionProposal[] result = filterAndSort(fullListCache, filter);
            debugResolveExit(doc, caret, filter, fullListCache.length, true, "cacheValid", result); //$NON-NLS-1$
            return result;
        }

        ICompletionProposal[] interim = interimSourceForCaret(doc, caret);
        if (interim != null)
        {
            ICompletionProposal[] result = filterAndSort(
                mergeIrForDisplay(unwrapProposals(interim)), filter);
            debugResolveExit(doc, caret, filter, interim.length, false, "interim", result); //$NON-NLS-1$
            return result;
        }
        if (isDelegateSyncProbedForContext())
        {
            if (hasIrProposalsForCurrentContext())
            {
                ICompletionProposal[] result = filterAndSort(mergeIrForDisplay(EMPTY), filter);
                debugResolveExit(doc, caret, filter, 0, false, "delegateProbedIr", result); //$NON-NLS-1$
                return result;
            }
            debugResolveExit(doc, caret, filter, 0, false, "delegateProbed", EMPTY); //$NON-NLS-1$
            return EMPTY;
        }
        // Повторные открытия — фон. Первое заполнение в экземпляре редактора
        // (wordListSeededOnUi == false) schedule не берёт: ниже fetchDelegateList на UI.
        if (!isPopupVisible() && scheduleWordListInBackground(viewer, doc, offset, caret))
        {
            debugResolveExit(doc, caret, filter, 0, false, "wordListDeferred", EMPTY); //$NON-NLS-1$
            return EMPTY;
        }
        if (!isPopupVisible())
        {
            int memberDot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
            if (memberDot >= 0)
            {
                ICompletionProposal[] deferred = memberAccessUiDeferredList(viewer, memberDot,
                    filter);
                if (deferred != null)
                {
                    ICompletionProposal[] shown = deferred.length == 0
                        ? filterAndSort(mergeIrForDisplay(EMPTY), filter) : deferred;
                    debugResolveExit(doc, caret, filter, 0, false, "memberStockDeferred", shown); //$NON-NLS-1$
                    return shown;
                }
            }
            if (wordListSeededOnUi && !ManualInvocationDetect.isActive())
            {
                if (fullListCache.length > 0)
                {
                    ICompletionProposal[] result = filterAndSort(fullListCache, filter);
                    debugResolveExit(doc, caret, filter, fullListCache.length, true, "seededNoUiFetch", result); //$NON-NLS-1$
                    return result;
                }
                debugResolveExit(doc, caret, filter, 0, false, "seededNoUiFetchEmpty", EMPTY); //$NON-NLS-1$
                return EMPTY;
            }
            ICompletionProposal[] raw = unwrapProposals(fetchDelegateList(viewer, offset, caret));
            if (isAfterNewKeyword(doc, caret) && !looksLikeConstructorTypeList(raw))
            {
                uiBlockLog("ctorCatalog.rejectShow", "n=" + (raw == null ? -1 : raw.length) //$NON-NLS-1$ //$NON-NLS-2$
                    + " head=\"" + previewProposals(raw) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
                debugResolveExit(doc, caret, filter, raw == null ? 0 : raw.length, false,
                    "ctorReject", EMPTY); //$NON-NLS-1$
                return EMPTY;
            }
            ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
            if (reloader == null || !reloader.isWordsTableFetchInFlightForContext(caret))
                markDelegateSyncProbed();
            ICompletionProposal[] filtered = filterAndSort(mergeIrForDisplay(raw), filter);
            // После «Новый» в кэш — сырой зонд, не срез по первой букве (лог 11:03:
            // cacheSeed=filtered n=333 при filter=т, дальше «схе» ищет только в этом срезе).
            boolean ctorTypes = isAfterNewKeyword(doc, caret)
                && countNoLinkModelProposals(raw) > 0;
            boolean fullWordProbe = offset == computeIdentifierWordStart(doc, caret);
            ICompletionProposal[] cacheSeed = (ctorTypes || fullWordProbe) ? raw
                : (!filter.isEmpty() && filtered.length > 0 ? filtered : raw);
            rememberInterimDelegateList(cacheSeed);
            absorbInterimIntoCache(viewer, caret, cacheSeed);
            if (fullWordProbe)
                fullListCachePrefix = ""; //$NON-NLS-1$
            if (ctorTypes)
                rememberCtorTypeCatalog(doc, caret, raw);
            if (filtered.length > 0)
            {
                debugResolveExit(doc, caret, filter, raw.length, false, "fetchFiltered", filtered);
                return filtered;
            }
            if (fullListCache.length > 0)
            {
                ICompletionProposal[] result = filterAndSort(fullListCache, filter);
                debugResolveExit(doc, caret, filter, fullListCache.length, true, "fullListFallback", result);
                return result;
            }
            debugResolveExit(doc, caret, filter, raw.length, false, "fetchEmpty", EMPTY);
            return EMPTY;
        }
        // Попап уже открыт — быстрый sync probe (1 delegate.compute, ~1-5ms);
        // тяжёлый loadFullList остаётся в async Job. Мёржим с результатом первого
        // sync-пробника (unwrapStableDelegateBase), а не с EMPTY — иначе теряются
        // нативные EDT-шаблоны («Процедура ...» и т.п.), которых нет среди слов ИР.
        if (hasIrProposalsForCurrentContext())
        {
            ICompletionProposal[] stableBase = unwrapStableDelegateBase();
            // Попап мог открыть сам ИР программно (showPossibleCompletions), минуя
            // ветку «!isPopupVisible()» выше — делегат EDT тогда ни разу не запрошен
            // и stableBase пуст. Разовый sync-пробник — не молча мёржить с EMPTY.
            if (stableBase.length == 0 && !isDelegateSyncProbedForContext()
                && (!wordListSeededOnUi || ManualInvocationDetect.isActive()))
            {
                stableBase = unwrapProposals(fetchDelegateList(viewer, offset, caret));
                rememberInterimDelegateList(stableBase);
                markDelegateSyncProbed();
            }
            ICompletionProposal[] result = filterAndSort(
                mergeIrForDisplay(stableBase), filter);
            debugResolveExit(doc, caret, filter, 0, false, "h84IrOnly", result);
            return result;
        }
        if (wordListSeededOnUi && !ManualInvocationDetect.isActive())
        {
            if (fullListCache.length > 0)
            {
                ICompletionProposal[] result = filterAndSort(fullListCache, filter);
                debugResolveExit(doc, caret, filter, fullListCache.length, true, "h84SeededCache", result); //$NON-NLS-1$
                return result;
            }
            ICompletionProposal[] stable = unwrapStableDelegateBase();
            if (stable.length > 0)
            {
                ICompletionProposal[] result = filterAndSort(mergeIrForDisplay(stable), filter);
                debugResolveExit(doc, caret, filter, stable.length, false, "h84SeededStable", result); //$NON-NLS-1$
                return result;
            }
            debugResolveExit(doc, caret, filter, 0, false, "h84SeededNoFetch", EMPTY); //$NON-NLS-1$
            return EMPTY;
        }
        ICompletionProposal[] raw = unwrapProposals(fetchDelegateList(viewer, offset, caret));
        ICompletionProposal[] filtered = filterAndSort(mergeIrForDisplay(raw), filter);
        boolean fullWordProbe = offset == computeIdentifierWordStart(doc, caret);
        ICompletionProposal[] cacheSeed = fullWordProbe ? raw
            : (!filter.isEmpty() && filtered.length > 0 ? filtered : raw);
        rememberInterimDelegateList(cacheSeed);
        absorbInterimIntoCache(viewer, caret, cacheSeed);
        if (fullWordProbe)
            fullListCachePrefix = ""; //$NON-NLS-1$
        if (filtered.length > 0)
        {
            debugResolveExit(doc, caret, filter, raw.length, false, "h84Probe", filtered);
            return filtered;
        }
        if (fullListCache.length > 0)
        {
            ICompletionProposal[] result = filterAndSort(fullListCache, filter);
            debugResolveExit(doc, caret, filter, fullListCache.length, true, "h84CacheFallback", result);
            return result;
        }
        debugResolveExit(doc, caret, filter, raw.length, false, "h84ProbeEmpty", EMPTY);
        return EMPTY;
    }

    private ICompletionProposal[] interimSourceForCaret(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return null;
        if (computeFullListContextKey(doc, caret) != fullListContextKey)
            return null;
        // fullListCache может быть неполным IR-only merge (делегат EDT ещё не опрошен,
        // applyMergedFullListCache сбросил delegateSyncProbed) — не отдавать его как interim.
        if (fullListCache.length > 0
            && (!hasIrProposalsForCurrentContext() || isDelegateSyncProbedForContext()))
            return fullListCache;
        if (lastStableDelegateList.length > 0)
            return lastStableDelegateList;
        return null;
    }

    private void rememberInterimDelegateList(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return;
        ICompletionProposal[] built = buildDelegateOrderedList(unwrapProposals(raw));
        if (built.length > lastStableDelegateList.length)
            lastStableDelegateList = built;
}

    private boolean isCacheValidForCaret(IDocument doc, int caret)
    {
        return fullListReady && fullListCache.length > 0
            && doc != null && caret >= 0
            && computeFullListContextKey(doc, caret) == fullListContextKey;
    }

    private void absorbInterimIntoCache(ITextViewer viewer, int caret, ICompletionProposal[] raw)
    {
        if (fullListComplete || raw == null || raw.length == 0)
            return;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
            return;
        if (computeFullListContextKey(doc, caret) != fullListContextKey)
            return;
        ICompletionProposal[] unwrapped = unwrapProposals(raw);
        if (irProposals.length > 0 && irSnapshotContextKey == fullListContextKey)
            unwrapped = stripEmptyPlaceholderProposals(unwrapped);
        if (unwrapped.length > fullListCache.length)
        {
            assignFullListCache(unwrapped);
            // Метим базу префиксом, которым делегат её сузил (assignFullListCache сбросил тег).
            fullListCachePrefix = computeIdentifierFilter(doc, caret);
            fullListReady = true;
        }
    }

    /**
     * Досчёт у текущей каретки нашёл совпадения, которых нет в базе. Сохраняем его
     * результат для текущего префикса: число элементов не определяет полноту базы.
     * При удалении префикса обычная проверка fullListCachePrefix запросит широкую базу.
     */
    private void rememberRecoveredDelegateList(ITextViewer viewer, int caret, String filter,
        ICompletionProposal[] raw)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || raw == null || raw.length == 0
            || computeFullListContextKey(doc, caret) != fullListContextKey)
            return;
        assignFullListCache(unwrapProposals(raw));
        fullListReady = true;
        fullListComplete = false;
        fullListCachePrefix = filter;
        lastStableDelegateList = buildDelegateOrderedList(unwrapProposals(raw));
        lastStableEmptyList = EMPTY;
        ContentAssistPopupSync.invalidateSyncSnapshot();
    }

    /**
     * База popup посчитана под более длинным префиксом, чем текущий: показывать её дальше
     * нельзя — корректный список был бы её надмножеством. Вызывающий сначала пробует
     * {@link #repairPopupListFromMemberStock}, и только затем закрывает окно.
     */
    boolean isPopupListStaleForPrefix(IDocument doc, int caret)
    {
        if (fullListComplete || fullListCachePrefix.isEmpty())
            return false;
        // Типы после «Новый» не зависят от префикса: Backspace не должен закрывать попап
        // и запускать Job на 2+ с (лог 10:18:23 waitResource + dropKey).
        if (isAfterNewKeyword(doc, caret) && countNoLinkModelProposals(fullListCache) > 0)
            return false;
        if (!isCacheValidForCaret(doc, caret))
            return false;
        String now = computeIdentifierFilter(doc, caret);
        return !now.regionMatches(true, 0, fullListCachePrefix, 0, fullListCachePrefix.length());
    }

    /**
     * Заменяет урезанную базу префикс-свободным запасом членов той же точки.
     *
     * <p>Вызывается перед закрытием окна: закрытие — выход «показать нечего», а если запас
     * членов есть, показать есть что. Запас посчитан зондом в {@code dot+1} и от префикса не
     * зависит, поэтому годится для любого префикса этой точки. Обращения к делегату здесь
     * нет — инвариант «при открытом окне делегата не трогаем» не нарушается.
     *
     * @return {@code true} — база отремонтирована, окно закрывать не нужно
     */
    boolean repairPopupListFromMemberStock(IDocument doc, int caret)
    {
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot < 0 || memberStockFullListDot != dot || memberStockFullList.length == 0)
            return false;
        assignFullListCache(memberStockFullList);
        fullListReady = true;
        return true;
    }

    private record ResolvedMemberReceiver(String signature, Map<String, BslAddedWordProposal> columns,
        Set<String> obsoleteColumns, List<String> types)
    {
        boolean hasColumnChanges()
        {
            return !columns.isEmpty() || !obsoleteColumns.isEmpty();
        }
    }

    private record MemberReceiverTypes(IDocument document, long stamp, int dot, String members, long revision,
        ResolvedMemberReceiver resolved)
    {
        static long stamp(IDocument document)
        {
            return document instanceof IDocumentExtension4 stamped ? stamped.getModificationStamp() : -1;
        }
    }

    private volatile MemberReceiverTypes memberReceiverTypes;
    private Job memberReceiverTypesJob;

    private record MemberCallingModules(IDocument document, int dot, Set<URI> pending) {}
    private MemberCallingModules memberCallingModules;

    static void callingModuleTypesReady(URI target)
    {
        var display = org.eclipse.swt.widgets.Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> {
            var processor = ContentAssistSessionReloader.getActiveProcessor();
            var viewer = ContentAssistSessionReloader.getActiveViewer();
            MemberCallingModules request = processor != null ? processor.memberCallingModules : null;
            boolean waiting = request != null && request.pending().remove(target);
            boolean current = waiting && viewer != null && viewer.getDocument() == request.document()
                && ReceiverTypeLabel.findMemberAccessDot(request.document(), resolveWidgetCaret(viewer)) == request.dot();
            boolean active = current && (isPopupVisible() || processor.isMemberStockBackgroundInFlight(request.dot()));
            if (active)
                processor.recomputeMemberStock(viewer, request.dot());
        });
    }

    /**
     * После правки проверяем тип родителя и имена его членов в фоне.
     * UI читает готовый список, без чтения модели и ожидания сверки.
     */
    void refreshMemberReceiverTypes(ITextViewer viewer)
    {
        IDocument document = viewer != null ? viewer.getDocument() : null;
        int caret = resolveWidgetCaret(viewer);
        int dot = ReceiverTypeLabel.findMemberAccessDot(document, caret);
        MemberReceiverTypes previous = memberReceiverTypes;
        long revision = FunctionReturnTypes.localContextRevision(document);
        long stamp = MemberReceiverTypes.stamp(document);
        if (dot < 0 || !(document instanceof IXtextDocument xtext)
            || previous == null || previous.document() != document || previous.stamp() != stamp || previous.dot() != dot
            || previous.resolved() != null && previous.revision() == revision
            || memberReceiverTypesJob != null && memberReceiverTypesJob.getState() != Job.NONE)
            return;
        org.eclipse.swt.widgets.Display display = viewer.getTextWidget().getDisplay();
        Job job = new Job("Комфорт: тип родителя списка членов")
        {
            private int retries;

            @Override
            protected IStatus run(org.eclipse.core.runtime.IProgressMonitor monitor)
            {
                var readMonitor = new org.eclipse.core.runtime.NullProgressMonitor()
                {
                    @Override
                    public boolean isCanceled()
                    {
                        return super.isCanceled() || monitor.isCanceled() || memberReceiverTypes != previous;
                    }
                };
                ResolvedMemberReceiver resolved;
                try (var scope = BslStructureInsertCommentTypes.interactiveTypes(monitor::isCanceled))
                {
                    resolved = ContentAssistSessionReloader.readOnlyPeekAstLowPriority(xtext, readMonitor,
                        resource -> ReceiverTypeLabel.resolveMemberReceiver(resource, dot));
                }
                catch (BslStructureInsertCommentTypes.ExpressionTypesPending busy)
                {
                    resolved = null;
                }
                if (monitor.isCanceled() || memberReceiverTypes != previous || MemberReceiverTypes.stamp(document) != stamp
                    || revision != FunctionReturnTypes.localContextRevision(document))
                    return Status.CANCEL_STATUS;
                if (resolved == null || readMonitor.isCanceled() || !ContentAssistSessionReloader.isModelCurrent(document))
                {
                    if (retries++ < 10)
                        schedule(75);
                    return Status.OK_STATUS;
                }
                if (display.isDisposed())
                    return Status.CANCEL_STATUS;
                ResolvedMemberReceiver result = resolved;
                display.asyncExec(() -> {
                    int liveCaret = resolveWidgetCaret(viewer);
                    if (viewer.getDocument() != document || MemberReceiverTypes.stamp(document) != stamp
                        || memberReceiverTypes != previous
                        || ReceiverTypeLabel.findMemberAccessDot(document, liveCaret) != dot
                        || FunctionReturnTypes.localContextRevision(document) != revision
                        || !ContentAssistSessionReloader.isModelCurrent(document))
                        return;
                    memberReceiverTypes = new MemberReceiverTypes(document, stamp, dot, result.signature(), revision, result);
                    if (result.hasColumnChanges())
                        promoteRowColumns(viewer, dot, revision, result);
                    else if (!previous.members().equals(result.signature()))
                        recomputeMemberStock(viewer, dot);
                });
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        memberReceiverTypesJob = job;
        job.schedule();
    }

    private void recomputeMemberStock(ITextViewer viewer, int dot)
    {
        resetMemberStockFullList();
        backgroundStock = null;
        if (fullListContextKey == dot)
        {
            assignFullListCache(EMPTY);
            fullListReady = false;
            fullListComplete = false;
        }
        clearDelegateSyncProbe();
        memberStockContextGen++;
        if (memberStockBackgroundJob != null)
            memberStockBackgroundJob.cancel();
        memberStockBackgroundDot = -1;
        scheduleMemberStockCapture(viewer, dot);
    }

    private void promoteRowColumns(ITextViewer viewer, int dot, long revision, ResolvedMemberReceiver receiver)
    {
        MemberReceiverTypes resolved = memberReceiverTypes;
        IDocument document = viewer.getDocument();
        String context = memberAccessReceiver(document, resolveWidgetCaret(viewer));
        BackgroundStock background = backgroundStock;
        boolean useBackground = background != null && background.dot() == dot && background.receiver().equals(context)
            && background.dependencyRevision() == revision;
        ICompletionProposal[] current = memberStockFullListDot == dot ? memberStockFullList : EMPTY;
        boolean takeBackground = useBackground && (current.length == 0
            || nativeMemberCount(background.list()) > nativeMemberCount(current));
        if (takeBackground)
            current = background.list();
        MemberStockParent currentParent = memberStockParent;
        boolean fullStock = nativeMemberCount(current) > 0 && (takeBackground ? !background.parentTypes().isEmpty()
            : currentParent != null && currentParent.document() == document && currentParent.dot() == dot
                && currentParent.dependencyRevision() == revision && !currentParent.types().isEmpty());
        ICompletionProposal[] promoted = withRowColumns(current, receiver);
        if (useBackground)
            backgroundStock = new BackgroundStock(dot, background.gen(), context, promoted, background.dataEvents(),
                revision, true, receiver.types());
        Global.tempLog("bsl-assist-ready-receiver", "promote dot=" + dot + " columns=" + receiver.columns().keySet()
            + " previous=" + current.length + " result=" + promoted.length);
        publishMemberStock(viewer, dot, memberStockContextGen, context, promoted,
            takeBackground ? background.dataEvents() : Map.of(), true, revision,
            receiver.types(), false);
        if (!fullStock && memberReceiverTypes == resolved)
            completeReadyMemberStock(viewer, context, resolved);
    }

    private void completeReadyMemberStock(ITextViewer viewer, String context, MemberReceiverTypes resolved)
    {
        org.eclipse.swt.widgets.Display display = viewer.getTextWidget().getDisplay();
        Runnable start = () -> {
            if (memberReceiverTypes != resolved || viewer.getDocument() != resolved.document()
                || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed()
                || MemberReceiverTypes.stamp(resolved.document()) != resolved.stamp()
                || ReceiverTypeLabel.findMemberAccessDot(resolved.document(), resolveWidgetCaret(viewer)) != resolved.dot()
                || FunctionReturnTypes.localContextRevision(resolved.document()) != resolved.revision())
                return;
            Global.tempLog("bsl-assist-ready-receiver", "complete stock dot=" + resolved.dot()
                + " popup=" + isPopupVisible() + " parent=" + resolved.resolved().types());
            runMemberStockCaptureInBackground(viewer, display, resolved.dot(), memberStockContextGen, context, false);
        };
        Job pending = memberStockBackgroundDot == resolved.dot() ? memberStockBackgroundJob : null;
        if (pending == null || pending.getState() == Job.NONE)
        {
            start.run();
            return;
        }
        var queued = new java.util.concurrent.atomic.AtomicBoolean();
        var afterPending = new org.eclipse.core.runtime.jobs.JobChangeAdapter()
        {
            @Override
            public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
            {
                pending.removeJobChangeListener(this);
                if (queued.compareAndSet(false, true) && !display.isDisposed())
                    display.asyncExec(start);
            }
        };
        pending.addJobChangeListener(afterPending);
        if (pending.getState() == Job.NONE)
            afterPending.done(null);
    }

    private static ICompletionProposal[] withRowColumns(ICompletionProposal[] proposals,
        ResolvedMemberReceiver receiver)
    {
        Map<String, BslAddedWordProposal> columns = receiver.columns();
        Map<String, BslAddedWordProposal> remaining = new LinkedHashMap<>(columns);
        Map<ICompletionProposal, BslAddedWordProposal> fromDocumentation = new java.util.IdentityHashMap<>();
        for (ICompletionProposal proposal : proposals)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (!(raw instanceof BslAddedWordProposal) && !proposalIsMethod(proposal))
            {
                BslAddedWordProposal column = remaining.remove(filterMatchName(raw).toLowerCase(java.util.Locale.ROOT));
                if (column != null && column.columnSource() != null)
                    fromDocumentation.put(proposal, column);
                else if (column != null && raw instanceof ConfigurableCompletionProposal configurable)
                {
                    String original = configurable.getDisplayString();
                    int parent = original == null ? -1 : original.lastIndexOf(" ~ "); //$NON-NLS-1$
                    applyIrDisplayToEdt(configurable, injectIrTypeIntoEdtDisplay(original, null,
                        String.join(" | ", column.getInferredTypes()), parent < 0 ? null : original.substring(parent + 3))); //$NON-NLS-1$
                }
            }
        }
        List<ICompletionProposal> result = new ArrayList<>(proposals.length + remaining.size());
        for (ICompletionProposal proposal : proposals)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            String name = filterMatchName(raw).toLowerCase(java.util.Locale.ROOT);
            if (receiver.obsoleteColumns().contains(name) && !proposalIsMethod(proposal))
                continue;
            BslAddedWordProposal replacement = fromDocumentation.get(proposal);
            if (replacement != null)
            {
                result.add(replacement);
                continue;
            }
            BslAddedWordProposal documented = columns.get(name);
            if (!(raw instanceof BslAddedWordProposal) && documented != null && documented.columnSource() != null
                && !proposalIsMethod(proposal))
                continue;
            if (raw instanceof BslAddedWordProposal word
                && (word.isRowColumn() || word.isGhostMember() && !word.isMethod()))
            {
                String key = word.getWord().toLowerCase(java.util.Locale.ROOT);
                if (columns.containsKey(key))
                {
                    BslAddedWordProposal column = remaining.remove(key);
                    if (column != null)
                        result.add(word.isRowColumn() && java.util.Objects.equals(word.columnSource(), column.columnSource())
                            && word.getInferredTypes().equals(column.getInferredTypes())
                            ? proposal : column);
                    continue;
                }
            }
            result.add(proposal);
        }
        result.addAll(remaining.values());
        return result.toArray(ICompletionProposal[]::new);
    }

    /** Типы родителя той модели, по которой штатный расчёт только что построил членов. */
    private void rememberMemberReceiverTypes(ITextViewer viewer, IDocument document, int caret)
    {
        int dot = ReceiverTypeLabel.findMemberAccessDot(document, caret);
        if (dot < 0 || !(document instanceof IXtextDocument xtext))
            return;
        long revision = FunctionReturnTypes.localContextRevision(document);
        long stamp = MemberReceiverTypes.stamp(document);
        String members = ContentAssistSessionReloader.readOnlyPeekAst(xtext,
            resource -> ReceiverTypeLabel.memberTypesSignature(resource, dot));
        MemberReceiverTypes previous = memberReceiverTypes;
        boolean sameBase = previous != null && previous.document() == document && previous.stamp() == stamp && previous.dot() == dot;
        // Более короткий ответ EDT ещё может быть вытеснен старым запасом. Пока он жив,
        // сохраняем его прежний тип, чтобы новый зонд не замаскировал смену родителя.
        boolean keepPrevious = sameBase && (previous.revision() == revision && (previous.resolved() != null
            || previous.members().equals(members == null ? "" : members))
            || !previous.members().equals(members)
                && (hasMemberListForDot(dot) || fullListContextKey == dot && fullListCache.length > 0));
        if (!keepPrevious && revision == FunctionReturnTypes.localContextRevision(document)
            && MemberReceiverTypes.stamp(document) == stamp)
            memberReceiverTypes = new MemberReceiverTypes(document, stamp, dot, members == null ? "" : members, revision, null);
        var display = org.eclipse.swt.widgets.Display.getDefault();
        if (!display.isDisposed())
            display.asyncExec(() -> {
                if (viewer.getDocument() == document && viewer.getTextWidget() != null && !viewer.getTextWidget().isDisposed())
                    refreshMemberReceiverTypes(viewer);
            });
    }

    /**
     * Любая правка, кроме набора имени сразу после точки, сбрасывает кэши списка этой точки.
     * Кэш привязан к смещению точки, а переименование той же длины в теле функции-получателя
     * (выше или ниже вызова) смещение не двигает: «ОписаниеУзла().» отдавал члены до правки, пока
     * EDT 4 с пересчитывал модуль БСП и не сменил поколение типов (18.10 10:00:38). Набор и
     * удаление символов имени после точки (фильтр списка) кэш не трогают.
     */
    void dropListCachesOnEditOutsideName(DocumentEvent event)
    {
        if (event == null)
            return;
        boolean stock = memberStockFullListDot >= 0 && memberStockFullList.length > 0
            && !isNameTypingAfterDot(event, memberStockFullListDot);
        boolean list = fullListContextKey >= 0 && fullListCache.length > 0
            && !isNameTypingAfterDot(event, fullListContextKey);
        if (stock)
            resetMemberStockFullList();
        if (list)
        {
            assignFullListCache(EMPTY);
            fullListComplete = false;
        }
    }

    /**
     * Правка внутри имени, набираемого сразу после точки. Зовётся до изменения документа: от точки
     * до конца заменяемого куска — только символы имени, и вставляются тоже только они.
     */
    private static boolean isNameTypingAfterDot(DocumentEvent event, int dot)
    {
        int offset = event.getOffset();
        IDocument document = event.getDocument();
        if (offset <= dot || document == null)
            return false;
        try
        {
            int end = offset + event.getLength();
            if (end > document.getLength())
                return false;
            for (int i = dot + 1; i < end; i++)
                if (!isNameChar(document.getChar(i)))
                    return false;
            String text = event.getText();
            if (text != null)
                for (int i = 0; i < text.length(); i++)
                    if (!isNameChar(text.charAt(i)))
                        return false;
            return true;
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return false;
        }
    }

    private static boolean isNameChar(char c)
    {
        return c == '_' || Character.isLetterOrDigit(c);
    }

    private void assignFullListCache(ICompletionProposal[] cache)
    {
        restoredReadyWordList = false;
        fullListCachePrefix = ""; //$NON-NLS-1$
        ICompletionProposal[] stock = stripIrProposals(cache != null ? cache : EMPTY);
        if (irProposals.length > 0 && irSnapshotContextKey == fullListContextKey)
            stock = stripEmptyPlaceholderProposals(stock);
        delegateListCache = stock;
        // Откачено: bump mergeGeneration здесь ломал список ("нет вариантов") — промежуточные
        // синхронные assignFullListCache(EMPTY) (их несколько по коду, штатная очистка перед
        // пересчётом) обнуляли generation и глушили последующий фоновый merge ИР, который как
        // раз и должен был список починить. Гипотеза о гонке была верна не полностью — тот же
        // счётчик нельзя использовать для инвалидации синхронного пути без разбора каждого
        // caller'а assignFullListCache(EMPTY). Не повторять без раздельного счётчика/анализа.
        rebuildMergedFullListCache();
    }

    private void rebuildMergedFullListCache()
    {
        fullListCache = mergeIrProposals(delegateListCache);
        rebuildDelegateOrderMap();
    }

    private static ICompletionProposal[] stripIrProposals(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;
        List<ICompletionProposal> kept = new ArrayList<>(raw.length);
        for (ICompletionProposal p : raw)
        {
            if (!(unwrapProposal(p) instanceof IrCompletionProposal))
                kept.add(p);
        }
        return kept.isEmpty() ? EMPTY : kept.toArray(new ICompletionProposal[kept.size()]);
    }

    /** JFace {@code CompletionProposalPopup$EmptyProposal} («нет вариантов»). */
    static boolean isEmptyPlaceholderProposal(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw == null || raw instanceof IrCompletionProposal)
            return false;
        String cn = raw.getClass().getName();
        if (cn.contains("CompletionProposalPopup$EmptyProposal")) //$NON-NLS-1$
            return true;
        String display = raw.getDisplayString();
        if (display == null || display.isEmpty())
            return false;
        String name = parseProposalListName(display);
        if (name.isEmpty())
            name = display.trim();
        return isEmptyPlaceholderDisplayName(name);
    }

    private static boolean isEmptyPlaceholderDisplayName(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        if ("no proposals".equalsIgnoreCase(name)) //$NON-NLS-1$
            return true;
        if ("нет вариантов".equalsIgnoreCase(name)) //$NON-NLS-1$
            return true;
        if ("без вариантов".equalsIgnoreCase(name)) //$NON-NLS-1$
            return true;
        return false;
    }

    static ICompletionProposal[] stripEmptyPlaceholderProposals(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;
        List<ICompletionProposal> kept = new ArrayList<>(raw.length);
        ICompletionProposal lastStripped = null;
        for (ICompletionProposal p : raw)
        {
            if (isEmptyPlaceholderProposal(p))
                lastStripped = p;
            else
                kept.add(p);
        }
        if (lastStripped == null)
            return raw;
        logEmptyPlaceholderStrip(raw.length, kept.size(), lastStripped);
        return kept.isEmpty() ? EMPTY : kept.toArray(new ICompletionProposal[kept.size()]);
    }

    static List<ICompletionProposal> stripEmptyPlaceholderList(List<ICompletionProposal> raw)
    {
        if (raw == null || raw.isEmpty())
            return raw;
        ICompletionProposal[] stripped = stripEmptyPlaceholderProposals(
            raw.toArray(new ICompletionProposal[raw.size()]));
        if (stripped.length == raw.size())
            return raw;
        return new ArrayList<>(java.util.Arrays.asList(stripped));
    }

    private static final java.util.concurrent.atomic.AtomicInteger emptyPlaceholderStripLogs =
        new java.util.concurrent.atomic.AtomicInteger();

    private static void logEmptyPlaceholderStrip(int beforeN, int afterN,
                                                   ICompletionProposal lastStripped)
    {
        if (emptyPlaceholderStripLogs.incrementAndGet() > 10)
            return;
        ICompletionProposal raw = unwrapProposal(lastStripped);
        String display = raw != null ? raw.getDisplayString() : null;
        String cn = raw != null ? raw.getClass().getName() : ""; //$NON-NLS-1$
}

    private ICompletionProposal[] mergeIrProposals(ICompletionProposal[] delegateList)
    {
        long t0 = System.nanoTime();
if (irProposals.length == 0 || irSnapshotContextKey != fullListContextKey)
        {
            long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
return collapseOptionalEdtOverlapsArray(
                delegateList != null ? delegateList : EMPTY);
        }
        if (Arrays.equals(delegateList, lastMergeDelegateList) && irProposals == lastMergeIrProposalsRef
            && irSnapshotContextKey == lastMergeIrCtxKey && lastMergeResult != null)
        {
            long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
return lastMergeResult;
        }
        ICompletionProposal[] delegateListKey = delegateList;
        ICompletionProposal[] irProposalsKey = irProposals;
        int irCtxKeyForCache = irSnapshotContextKey;
        if (delegateList != null && delegateList.length > 0)
            delegateList = stripEmptyPlaceholderProposals(delegateList);
        applyStockAssistImagesFromDelegate(irProposals, delegateList);
        MemberEdtPriorityProfile delegateProfile = isIrAssistOrderingEnabled()
            ? MemberEdtPriorityProfile.analyze(delegateList)
            : MemberEdtPriorityProfile.NONE;
        if (delegateList == null || delegateList.length == 0)
        {
            Map<String, Integer> irPriorityByKey = buildIrPriorityByKey(irProposals);
            ICompletionProposal[] r0 = stripEmptyPlaceholderProposals(
                sortMergedList(irProposals, irPriorityByKey, delegateProfile));
            lastMergeDelegateList = delegateListKey;
            lastMergeIrProposalsRef = irProposalsKey;
            lastMergeIrCtxKey = irCtxKeyForCache;
            lastMergeResult = r0;
            return r0;
        }

        Map<String, Integer> irPriorityByKey = buildIrPriorityByKey(irProposals);
        Map<String, Deque<ICompletionProposal>> delegateByKey = indexDelegateByKey(delegateList);
        Set<ICompletionProposal> placedDelegates =
            java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        List<ICompletionProposal> merged = new ArrayList<>(delegateList.length + irProposals.length);

        for (int i = 0; i < irProposals.length; i++)
        {
            ICompletionProposal irP = irProposals[i];
            String key = mergeMatchKey(irP);
            Deque<ICompletionProposal> queue = key.isEmpty() ? null : delegateByKey.get(key);
            if (queue != null && !queue.isEmpty())
            {
                if (prefersIrOverDelegate(irP))
                {
                    dropDelegateOverlapQueue(queue, placedDelegates);
                    merged.add(irP);
                }
                else
                    mergeDelegateOverlapQueue(queue, merged, placedDelegates);
            }
            else if (!key.isEmpty() && isBareUnmatchedIrProposalAllowed(irP, delegateByKey))
                merged.add(irP);
        }
        for (ICompletionProposal p : delegateList)
        {
            if (!placedDelegates.contains(unwrapProposal(p)))
                merged.add(p);
        }

        merged = collapseOptionalEdtOverlapsInMergedList(merged);
        merged = preferBareOverEmptyParens(merged);

        ICompletionProposal[] result = sortMergedList(
            merged.toArray(new ICompletionProposal[merged.size()]), irPriorityByKey,
            delegateProfile);
ICompletionProposal[] finalResult = stripEmptyPlaceholderProposals(result);
        adoptIrTypeForEdtOverlaps(finalResult, irProposals);
lastMergeDelegateList = delegateListKey;
        lastMergeIrProposalsRef = irProposalsKey;
        lastMergeIrCtxKey = irCtxKeyForCache;
        lastMergeResult = finalResult;
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000;
return finalResult;
    }

    /**
     * Чистая версия {@link #mergeIrProposals} для фонового потока ({@link #applyIrCompletion}):
     * без обращения к SWT ({@code applyStockAssistImagesFromDelegate} уже выполнен на UI-потоке
     * вызывающим кодом) и без проверки контекста (актуальность результата проверяется отдельно,
     * через {@link #mergeGeneration}, после возврата на UI-поток).
     */
    private ICompletionProposal[] mergeIrProposalsCore(ICompletionProposal[] irProposalsSnap,
        ICompletionProposal[] delegateList, MemberEdtPriorityProfile delegateProfile)
    {
        if (delegateList != null && delegateList.length > 0)
            delegateList = stripEmptyPlaceholderProposals(delegateList);
        if (delegateList == null || delegateList.length == 0)
        {
            Map<String, Integer> irPriorityByKey = buildIrPriorityByKey(irProposalsSnap);
            return stripEmptyPlaceholderProposals(
                sortMergedList(irProposalsSnap, irPriorityByKey, delegateProfile));
        }

        Map<String, Integer> irPriorityByKey = buildIrPriorityByKey(irProposalsSnap);
        Map<String, Deque<ICompletionProposal>> delegateByKey = indexDelegateByKey(delegateList);
        Set<ICompletionProposal> placedDelegates =
            java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        List<ICompletionProposal> merged =
            new ArrayList<>(delegateList.length + irProposalsSnap.length);

        for (int i = 0; i < irProposalsSnap.length; i++)
        {
            ICompletionProposal irP = irProposalsSnap[i];
            String key = mergeMatchKey(irP);
            Deque<ICompletionProposal> queue = key.isEmpty() ? null : delegateByKey.get(key);
            if (queue != null && !queue.isEmpty())
            {
                if (prefersIrOverDelegate(irP))
                {
                    dropDelegateOverlapQueue(queue, placedDelegates);
                    merged.add(irP);
                }
                else
                    mergeDelegateOverlapQueue(queue, merged, placedDelegates);
            }
            else if (!key.isEmpty() && isBareUnmatchedIrProposalAllowed(irP, delegateByKey))
                merged.add(irP);
        }
        for (ICompletionProposal p : delegateList)
        {
            if (!placedDelegates.contains(unwrapProposal(p)))
                merged.add(p);
        }

        merged = collapseOptionalEdtOverlapsInMergedList(merged);
        merged = preferBareOverEmptyParens(merged);

        ICompletionProposal[] result = sortMergedList(
            merged.toArray(new ICompletionProposal[merged.size()]), irPriorityByKey,
            delegateProfile);
return stripEmptyPlaceholderProposals(result);
    }

    private static Map<String, Deque<ICompletionProposal>> indexDelegateByKey(
        ICompletionProposal[] delegateList)
    {
        Map<String, Deque<ICompletionProposal>> map = new HashMap<>();
        for (ICompletionProposal p : delegateList)
        {
            String key = mergeMatchKey(p);
            if (key.isEmpty())
                continue;
            map.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(p);
        }
        return map;
    }

    private static Map<String, Integer> buildIrPriorityByKey(ICompletionProposal[] proposals)
    {
        Map<String, Integer> map = new HashMap<>();
        if (proposals == null)
            return map;
        for (ICompletionProposal p : proposals)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (!(raw instanceof IrCompletionProposal ir))
                continue;
            String key = dedupKey(p);
            if (key.isEmpty())
                continue;
            map.merge(key, ir.getIrPriority(), Math::max);
        }
        return map;
    }

    private ICompletionProposal[] sortMergedList(ICompletionProposal[] merged,
                                                 Map<String, Integer> irPriorityByKey,
                                                 MemberEdtPriorityProfile profile)
    {
        return sortListForIrAssist(merged, irPriorityByKey, profile);
    }

    /**
     * Временно: без второго ключа compare, когда в merge участвуют слова ИР
     * ({@code irPriorityByKey} непустой).
     */
    private static final boolean IR_ASSIST_SKIP_EDT_SORT_WITH_IR_WORDS = true;

    private static boolean useEdtSortKey(Map<String, Integer> irPriorityByKey)
    {
        if (!IR_ASSIST_SKIP_EDT_SORT_WITH_IR_WORDS)
            return true;
        return irPriorityByKey == null || irPriorityByKey.isEmpty();
    }

    /** ИР.Приоритет ↓, [EDT.Приоритет ↓], алфавит ↑. */
    private ICompletionProposal[] sortListForIrAssist(ICompletionProposal[] raw,
                                                      Map<String, Integer> irPriorityByKey)
    {
        MemberEdtPriorityProfile profile = isIrAssistOrderingEnabled()
            ? MemberEdtPriorityProfile.analyze(raw)
            : MemberEdtPriorityProfile.NONE;
        return sortListForIrAssist(raw, irPriorityByKey, profile);
    }

    private ICompletionProposal[] sortListForIrAssist(ICompletionProposal[] raw,
                                                      Map<String, Integer> irPriorityByKey,
                                                      MemberEdtPriorityProfile profile)
    {
        if (raw == null || raw.length <= 1)
            return raw != null ? raw : EMPTY;
        final MemberEdtPriorityProfile sortProfile = profile != null
            ? profile
            : MemberEdtPriorityProfile.NONE;
        Map<String, Integer> irMap = irPriorityByKey != null
            ? irPriorityByKey
            : java.util.Collections.emptyMap();
        ICompletionProposal[] copy = raw.clone();
        Arrays.sort(copy, (a, b) -> compareForIrAssistList(a, b, irMap, sortProfile));
        return copy;
    }

    private static int compareForIrAssistList(ICompletionProposal p1, ICompletionProposal p2,
                                              Map<String, Integer> irPriorityByKey,
                                              MemberEdtPriorityProfile profile)
    {
        Map<String, Integer> irMap = irPriorityByKey != null
            ? irPriorityByKey
            : java.util.Collections.emptyMap();
        int ir1 = resolveIrPriorityForMerge(p1, irMap);
        int ir2 = resolveIrPriorityForMerge(p2, irMap);
        if (ir1 != ir2)
            return Integer.compare(ir2, ir1);
        if (useEdtSortKey(irMap))
        {
            int edt = compareEdtPriorityForIrAssist(p1, p2, profile);
            if (edt != 0)
                return edt;
        }
        return dedupKey(p1).compareToIgnoreCase(dedupKey(p2));
    }

    private static int compareEdtPriorityForIrAssist(ICompletionProposal p1,
                                                     ICompletionProposal p2,
                                                     MemberEdtPriorityProfile profile)
    {
        int pr1 = profile.effectiveEdtForIrSort(p1);
        int pr2 = profile.effectiveEdtForIrSort(p2);
        if (pr1 != pr2)
            return Integer.compare(pr2, pr1);
        return 0;
    }

    private static boolean isIrAssistOrderingEnabled()
    {
        if (!ComfortSettings.isReplaceListFiltersEnabled())
            return false;
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
        if (reloader == null)
            return false;
        BslXtextEditor editor = reloader.getBslEditor();
        return IrBslExpressionHtmlSupport.resolveConnectedSession(editor) != null;
    }

    /**
     * Доминирующий EDT-priority в выборке (первые {@link #DOMINANT_SAMPLE_LIMIT} свойств/методов);
     * подмена propertyDominant → methodDominant только для сортировки при ИР.
     */
    private static final class MemberEdtPriorityProfile
    {
        private static final double DOMINANT_SHARE = 0.8;
        private static final int DOMINANT_SAMPLE_LIMIT = 50;

        static final MemberEdtPriorityProfile NONE = new MemberEdtPriorityProfile(false, 0, 0);

        private final boolean remapActive;
        private final int propertyDominant;
        private final int methodDominant;

        private MemberEdtPriorityProfile(boolean remapActive, int propertyDominant,
                                        int methodDominant)
        {
            this.remapActive = remapActive;
            this.propertyDominant = propertyDominant;
            this.methodDominant = methodDominant;
        }

        boolean isRemapActive()
        {
            return remapActive;
        }

        int methodDominantValue()
        {
            return methodDominant;
        }

        int propertyDominantValue()
        {
            return propertyDominant;
        }

        static MemberEdtPriorityProfile analyze(ICompletionProposal[] batch)
        {
            if (batch == null || batch.length == 0)
                return NONE;
            int[] propertyPriorities = new int[DOMINANT_SAMPLE_LIMIT];
            int propertyCount = 0;
            int[] methodPriorities = new int[DOMINANT_SAMPLE_LIMIT];
            int methodCount = 0;
            for (ICompletionProposal p : batch)
            {
                ICompletionProposal raw = unwrapProposal(p);
                if (!(raw instanceof ConfigurableCompletionProposal configurable))
                    continue;
                String kind = BslCompletionSideHintResolver.resolveElementKind(p);
                int pri = configurable.getPriority();
                if (IrBslExpressionHtmlSupport.KIND_PROPERTY.equals(kind))
                {
                    if (propertyCount < DOMINANT_SAMPLE_LIMIT)
                        propertyPriorities[propertyCount++] = pri;
                }
                else if (IrBslExpressionHtmlSupport.KIND_METHOD.equals(kind))
                {
                    if (methodCount < DOMINANT_SAMPLE_LIMIT)
                        methodPriorities[methodCount++] = pri;
                }
            }
            Integer propDom = dominantPriority(propertyPriorities, propertyCount);
            Integer methDom = dominantPriority(methodPriorities, methodCount);
            if (propDom != null && methDom != null && propDom.intValue() != methDom.intValue())
                return new MemberEdtPriorityProfile(true, propDom.intValue(), methDom.intValue());
            if (methDom != null)
                return new MemberEdtPriorityProfile(false, 0, methDom.intValue());
            if (propDom != null)
                return new MemberEdtPriorityProfile(false, propDom.intValue(), 0);
            return NONE;
        }

        private static Integer dominantPriority(int[] priorities, int count)
        {
            if (count < 2)
                return null;
            Map<Integer, Integer> freq = new HashMap<>();
            for (int i = 0; i < count; i++)
                freq.merge(priorities[i], 1, Integer::sum);
            for (Map.Entry<Integer, Integer> e : freq.entrySet())
            {
                if (e.getValue().intValue() > count * DOMINANT_SHARE)
                    return e.getKey();
            }
            return null;
        }

        int effectiveEdtPriority(ICompletionProposal proposal)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (!(raw instanceof ConfigurableCompletionProposal configurable))
                return Integer.MIN_VALUE;
            int pri = configurable.getPriority();
            if (!remapActive)
                return pri;
            String kind = BslCompletionSideHintResolver.resolveElementKind(proposal);
            if (IrBslExpressionHtmlSupport.KIND_PROPERTY.equals(kind)
                && pri == propertyDominant)
                return methodDominant;
            return pri;
        }

        /** EDT-полоса для сортировки merge: Configurable + IrCompletionProposal. */
        int effectiveEdtForIrSort(ICompletionProposal proposal)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (raw instanceof ConfigurableCompletionProposal)
                return effectiveEdtPriority(proposal);
            if (raw instanceof IrCompletionProposal ir)
                return ir.isMethod() ? methodBandForIrSort() : propertyBandForIrSort();
            return Integer.MIN_VALUE;
        }

        private int methodBandForIrSort()
        {
            return methodDominant != 0 ? methodDominant : propertyDominant;
        }

        private int propertyBandForIrSort()
        {
            if (remapActive)
                return methodDominant;
            return propertyDominant != 0 ? propertyDominant : methodDominant;
        }
    }

    private static int resolveIrPriorityForMerge(ICompletionProposal proposal,
                                                 Map<String, Integer> irPriorityByKey)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof IrCompletionProposal ir)
            return ir.getIrPriority();
        String key = dedupKey(proposal);
        if (!key.isEmpty() && irPriorityByKey != null)
        {
            Integer inherited = irPriorityByKey.get(key);
            if (inherited != null)
                return inherited.intValue();
        }
        return Integer.MIN_VALUE;
    }

    private static String dedupKey(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof IrCompletionProposal ir)
            return stripServicePrefix(IrBslCompletionSupport.normalizeFilterKey(ir.getFilterName()));
        return stripServicePrefix(IrBslCompletionSupport.normalizeFilterKey(
            parseProposalListName(raw.getDisplayString())));
    }

    /**
     * Ключ мёржа без ведущего амперсанда: имя аннотации ИР пишет как {@code &НаКлиенте},
     * а штатная EDT — как {@code НаКлиенте} (амперсанд там иконка), и одно слово от двух
     * источников попадало в список дважды.
     * <p>Решётку срезать нельзя: её пишут оба источника, а вот {@code #Если} и оператор
     * {@code Если} — разные слова, и без символа их ключи схлопнулись бы в один.
     */
    private static String stripServicePrefix(String key)
    {
        if (key == null)
            return ""; //$NON-NLS-1$
        return !key.isEmpty() && key.charAt(0) == '&' ? key.substring(1) : key;
    }

    private static final char MERGE_MATCH_PAREN_SEP = '';
    private static final char MERGE_MATCH_KIND_SEP = '';

    /**
     * Строгий ключ только для решения «заменить ИР-предложение EDT-очередью при мёрже»
     * ({@link #indexDelegateByKey} + поиск {@code delegateByKey.get(key)} в циклах мёржа).
     * В отличие от {@link #dedupKey} (сортировка/наследование приоритета/идентичность попапа —
     * не трогать) учитывает «скобочность» вставки, чтобы бесскобочное ИР-слово (например
     * «Структура» для {@code Новый Структура}) не подменялось EDT-очередью только скобочных
     * перегрузок ({@code Структура()}, {@code Структура(параметры)}). Для бесскобочных слов
     * также учитывает вид элемента: одноимённые функция ИР и оператор EDT (например «Новый»)
     * должны остаться двумя самостоятельными предложениями.
     */
    private static String mergeMatchKey(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        String base;
        boolean hasParens;
        if (raw instanceof IrCompletionProposal ir)
        {
            base = stripServicePrefix(
                IrBslCompletionSupport.normalizeFilterKey(ir.getFilterName()));
            hasParens = irProposalHasParens(ir);
        }
        else
        {
            base = stripServicePrefix(IrBslCompletionSupport.normalizeFilterKey(
                parseProposalListName(raw.getDisplayString())));
            hasParens = edtProposalHasParens(raw);
        }
        if (base.isEmpty())
            return ""; //$NON-NLS-1$
        String key = base + MERGE_MATCH_PAREN_SEP + (hasParens ? '1' : '0');
        if (!hasParens)
            key += MERGE_MATCH_KIND_SEP + (proposalIsMethod(proposal) ? '1' : '0');
        return key;
    }

    private static boolean proposalIsMethod(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof IrCompletionProposal ir)
            return ir.isMethod();
        return IrBslExpressionHtmlSupport.KIND_METHOD.equals(
            BslCompletionSideHintResolver.resolveElementKind(raw));
    }

    private static boolean irProposalHasParens(IrCompletionProposal ir)
    {
        String template = ir.getTemplateText();
        if (template != null && !template.isEmpty())
            return template.indexOf('(') >= 0;
        return ir.isMethod();
    }

    private static boolean edtProposalHasParens(ICompletionProposal raw)
    {
        String signature = parseProposalSignature(displayString(raw));
        return signature.indexOf('(') >= 0;
    }

    /**
     * Кэш {@link #isBareConstructorTypeName} на сеанс EDT (не на окно модуля — минимум
     * параметров платформенного конструктора от конкретного редактора не зависит, пересчитывать
     * его для каждого окна незачем). Issue 558: раньше — хардкод-список имён, теперь — модель
     * типов EDT ({@link CtorMinParamsInsert#resolveType}/{@code Ctor.getMinParams()}).
     */
    private static final Map<String, Boolean> BARE_CTOR_TYPE_CACHE =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * {@code Новый Тип} без скобок валиден, если хотя бы у одного конструктора типа
     * {@code getMinParams()==0} — источник модель типов EDT, не хардкод-список (issue 558).
     * Первый запрос ставит фоновое чтение готовой модели, дальше результат берётся из кэша.
     */
    static boolean isBareConstructorTypeName(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        String key = name.toLowerCase(java.util.Locale.ROOT);
        Boolean cached = BARE_CTOR_TYPE_CACHE.get(key);
        if (cached != null)
            return cached.booleanValue();
        BareConstructorWarmup.request(name);
        return false;
    }

    /** Конструктор типа: имена параметров (рус., англ.) и {@code getMinParams()}. */
    private record CtorSignature(List<String> namesRu, List<String> names, int minParams)
    {}

    /** Конструкторы по имени типа на сеанс EDT; заполняет {@link BareConstructorWarmup}. */
    private static final Map<String, List<CtorSignature>> CTOR_SIGNATURE_CACHE =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Номер последнего обязательного параметра конструктора с такими именами параметров
     * ({@code FakeCtor} их обязательность не несёт); {@code -1} — ещё не известен: модель на UI
     * не читаем, запрос уходит в фон, по готовности окно пересчитывается.
     */
    static int ctorLastRequiredParam(String typeName, List<String> paramNames)
    {
        if (typeName == null || typeName.isEmpty() || paramNames == null)
            return -1;
        List<CtorSignature> ctors = CTOR_SIGNATURE_CACHE.get(typeName.toLowerCase(java.util.Locale.ROOT));
        if (ctors == null)
        {
            if (org.eclipse.swt.widgets.Display.getCurrent() != null)
                BareConstructorWarmup.request(typeName);
            return -1;
        }
        for (CtorSignature ctor : ctors)
        {
            if (sameNamesIgnoreCase(ctor.namesRu(), paramNames) || sameNamesIgnoreCase(ctor.names(), paramNames))
                return Math.min(ctor.minParams(), paramNames.size());
        }
        return -1;
    }

    private static boolean sameNamesIgnoreCase(List<String> a, List<String> b)
    {
        if (a.size() != b.size())
            return false;
        for (int i = 0; i < a.size(); i++)
        {
            if (!a.get(i).equalsIgnoreCase(b.get(i)))
                return false;
        }
        return true;
    }

    private static List<CtorSignature> ctorSignatures(Type type)
    {
        List<CtorSignature> result = new ArrayList<>();
        for (Ctor ctor : Global.typeConstructors(type))
        {
            if (ctor == null || ctor.getParams() == null)
                continue;
            List<String> namesRu = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (com._1c.g5.v8.dt.mcore.Parameter param : ctor.getParams())
            {
                namesRu.add(param.getNameRu() != null ? param.getNameRu() : ""); //$NON-NLS-1$
                names.add(param.getName() != null ? param.getName() : ""); //$NON-NLS-1$
            }
            result.add(new CtorSignature(namesRu, names, Math.max(0, ctor.getMinParams())));
        }
        return result;
    }

    private static boolean hasZeroMinParamsConstructor(Type type)
    {
        for (Ctor ctor : Global.typeConstructors(type))
        {
            if (ctor != null && ctor.getMinParams() == 0)
                return true;
        }
        return false;
    }

    /** Одна очередь на документ: модель типов читается в фоне, UI берёт только кэш. */
    private static final class BareConstructorWarmup extends Job
    {
        private static final Map<IXtextDocument, BareConstructorWarmup> JOBS = new IdentityHashMap<>();
        private final IXtextDocument document;
        private final SourceViewer viewer;
        private final Map<String, String> pending = new LinkedHashMap<>();

        private BareConstructorWarmup(IXtextDocument document, SourceViewer viewer)
        {
            super("SCAP bare constructors"); //$NON-NLS-1$
            this.document = document;
            this.viewer = viewer;
            setSystem(true);
            setPriority(Job.DECORATE);
        }

        static void request(String name)
        {
            SourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
            if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument document)
                || !ContentAssistSessionReloader.hasPeekRead(document))
                return;
            String key = name.toLowerCase(java.util.Locale.ROOT);
            synchronized (JOBS)
            {
                BareConstructorWarmup job = JOBS.get(document);
                boolean fresh = job == null;
                if (fresh)
                {
                    job = new BareConstructorWarmup(document, viewer);
                    JOBS.put(document, job);
                }
                job.pending.putIfAbsent(key, name);
                if (fresh)
                    job.schedule();
            }
        }

        @Override
        protected IStatus run(IProgressMonitor monitor)
        {
            long started = System.nanoTime();
            boolean retryPending = false;
            int resolvedCount = 0;
            try
            {
                var widget = viewer.getTextWidget();
                if (viewer.getDocument() != document || widget == null || widget.isDisposed())
                    return Status.CANCEL_STATUS;
                Map<String, String> batch;
                synchronized (JOBS)
                {
                    if (pending.isEmpty())
                        return Status.OK_STATUS;
                    batch = new LinkedHashMap<>(pending);
                }
                retryPending = true;
                Map<String, Boolean> resolved = ContentAssistSessionReloader
                    .readOnlyPeekAstLowPriority(document, monitor, resource -> {
                        if (BslNodeLookup.rootAst(resource) == null)
                            return null;
                        Map<String, Boolean> values = new HashMap<>();
                        for (Map.Entry<String, String> entry : batch.entrySet())
                        {
                            if (monitor.isCanceled())
                                break;
                            Type type = CtorMinParamsInsert.resolveTypeInResource(resource, entry.getValue());
                            values.put(entry.getKey(), Boolean.valueOf(hasZeroMinParamsConstructor(type)));
                            CTOR_SIGNATURE_CACHE.put(entry.getKey(), ctorSignatures(type));
                        }
                        return values;
                    });
                if (resolved == null || resolved.isEmpty())
                    return Status.OK_STATUS;
                BARE_CTOR_TYPE_CACHE.putAll(resolved);
                resolvedCount = resolved.size();
                synchronized (JOBS)
                {
                    resolved.keySet().forEach(pending::remove);
                }
                ContentAssistSessionReloader.requestGatedShow(viewer, "bareConstructors", () -> {
                    if (viewer.getDocument() != document
                        || ContentAssistSessionReloader.getActiveViewer() != viewer)
                        return;
                    ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
                    SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
                    if (assistant != null && processor != null
                        && ContentAssistPopupSync.isPopupVisible(assistant))
                    {
                        ContentAssistPopupSync.invalidateSyncSnapshot();
                        ContentAssistPopupSync.recomputePopupList(assistant, viewer, processor);
                    }
                });
                return Status.OK_STATUS;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                return Status.CANCEL_STATUS;
            }
            catch (Exception | LinkageError | StackOverflowError e)
            {
                retryPending = false;
                uiBlockLogThrowable("bareConstructors.failure", e); //$NON-NLS-1$
                return Status.CANCEL_STATUS;
            }
            finally
            {
                int remaining;
                synchronized (JOBS)
                {
                    remaining = pending.size();
                    if (retryPending && remaining > 0)
                        schedule(ASSIST_SNAPSHOT_RETRY_MS);
                    else
                        JOBS.remove(document);
                }
                ContentAssistSessionReloader.logAssistTiming(document, "bareConstructorsSnapshot", System.nanoTime(), //$NON-NLS-1$
                    "resolved=" + resolvedCount + " remaining=" + remaining + " retry=" + (retryPending && remaining > 0) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        + " canceled=" + monitor.isCanceled() + " elapsedNs=" + (System.nanoTime() - started)); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /**
     * Разрешено ли добавить в merged ИР-предложение, не совпавшее по {@link #mergeMatchKey}
     * ни с одной EDT-очередью. Для не-бесскобочных (метод/скобочный шаблон) — не наша забота,
     * всегда {@code true}. Для бесскобочных — только если EDT либо вообще не знает такого
     * имени (нет конфликта), либо {@link #isBareConstructorTypeName} подтверждает через модель
     * типов, что у конструктора есть перегрузка с {@code getMinParams()==0} (иначе конструктор
     * может требовать обязательные аргументы, и «Тип» без скобок рискует быть невалидным
     * синтаксисом).
     */
    private static boolean isBareUnmatchedIrProposalAllowed(ICompletionProposal irP,
        Map<String, Deque<ICompletionProposal>> delegateByKey)
    {
        ICompletionProposal raw = unwrapProposal(irP);
        if (!(raw instanceof IrCompletionProposal ir) || irProposalHasParens(ir))
            return true;
        String base = dedupKey(irP);
        if (base.isEmpty())
            return true;
        Deque<ICompletionProposal> parenQueue =
            delegateByKey.get(base + MERGE_MATCH_PAREN_SEP + '1');
        if (parenQueue == null || parenQueue.isEmpty())
            return true;
        for (ICompletionProposal p : parenQueue)
        {
            // EDT сам показывает «Имя()» без параметров — конструктор точно поддерживает
            // пустой вызов, безопасно добавить и бесскобочную форму (дубль уберёт
            // preferBareOverEmptyParens).
            if (parseProposalParamNames(displayString(unwrapProposal(p))).isEmpty())
                return true;
        }
        // У EDT для этого имени нет явной 0-параметровой перегрузки (как у «Структура»/
        // «Массив»/«Запрос» — все перегрузки с 1+ параметрами) — проверяем через модель типов.
        return isBareConstructorTypeName(base);
    }

    /**
     * «Имя» и «Имя()» (0 параметров) — семантически один и тот же вызов; если в списке есть
     * бесскобочный вариант ИР либо синтезированный конструктор, скобочный «Имя()»-дубль
     * (из EDT или ИР) убираем. Произвольное бесскобочное предложение EDT здесь не подходит:
     * одноимённые оператор {@code Новый} и функция ИР {@code Новый()} — разные элементы.
     */
    private static List<ICompletionProposal> preferBareOverEmptyParens(
        List<ICompletionProposal> merged)
    {
        Set<String> bareKeys = null;
        for (ICompletionProposal p : merged)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (!isEffectivelyBare(p)
                || !(raw instanceof IrCompletionProposal || raw instanceof BareConstructorProposal))
                continue;
            String key = dedupKey(p);
            if (key.isEmpty())
                continue;
            if (bareKeys == null)
                bareKeys = new HashSet<>();
            bareKeys.add(key.toLowerCase(java.util.Locale.ROOT));
        }
        if (bareKeys == null || bareKeys.isEmpty())
            return merged;
        List<ICompletionProposal> result = new ArrayList<>(merged.size());
        for (ICompletionProposal p : merged)
        {
            String key = dedupKey(p).toLowerCase(java.util.Locale.ROOT);
            if (!key.isEmpty() && bareKeys.contains(key) && isEffectivelyZeroArgWithParens(p))
                continue;
            result.add(p);
        }
        return result;
    }

    private static boolean isEffectivelyBare(ICompletionProposal p)
    {
        ICompletionProposal raw = unwrapProposal(p);
        if (raw instanceof IrCompletionProposal ir)
            return !irProposalHasParens(ir);
        return !edtProposalHasParens(raw);
    }

    private static boolean isEffectivelyZeroArgWithParens(ICompletionProposal p)
    {
        ICompletionProposal raw = unwrapProposal(p);
        if (raw instanceof IrCompletionProposal ir)
            return irProposalHasParens(ir);
        return edtProposalHasParens(raw)
            && parseProposalParamNames(displayString(raw)).isEmpty();
    }

    /**
     * Синтезирует бесскобочный {@code Тип} — issue 558/156. Два источника: (1) среди перегрузок
     * есть штатный EDT-вариант {@code Тип()} (0 параметров) — раньше бесскобочный вариант
     * зависел от того, вернёт ли ИР соответствующее слово, и пропадал целиком, если ИР в моменте
     * слово не отдавал (гонка, отключен); (2) явного {@code Тип()} у EDT нет (все перегрузки
     * с параметрами, как у «Структура»/«Массив»/«Запрос» — параметры опциональные, EDT их не
     * разворачивает в отдельный 0-параметровый пункт) — тогда через модель типов EDT
     * ({@link #isBareConstructorTypeName}, {@code Ctor.getMinParams()==0}).
     * <p>Только в контексте {@code Новый <Тип>} ({@link #isAfterNewKeyword}) — вне его бесскобочная
     * форма для метода/функции была бы невалидным синтаксисом.
     */
    private static ICompletionProposal[] synthesizeBareConstructorProposals(
        ICompletionProposal[] list, IDocument doc, int caret)
    {
        if (list == null || list.length == 0 || doc == null || !isAfterNewKeyword(doc, caret))
            return list;
        Set<String> bareKeysPresent = new HashSet<>();
        Map<String, ICompletionProposal> zeroArgByKey = new LinkedHashMap<>();
        Map<String, ICompletionProposal> firstByKey = new LinkedHashMap<>();
        for (ICompletionProposal p : list)
        {
            String key = dedupKey(p);
            if (key.isEmpty())
                continue;
            String lower = key.toLowerCase(java.util.Locale.ROOT);
            firstByKey.putIfAbsent(lower, p);
            if (isEffectivelyBare(p))
                bareKeysPresent.add(lower);
            else if (isEffectivelyZeroArgWithParens(p) && !zeroArgByKey.containsKey(lower))
                zeroArgByKey.put(lower, p);
        }
        Map<String, ICompletionProposal> toInsert = new LinkedHashMap<>();
        for (Map.Entry<String, ICompletionProposal> e : zeroArgByKey.entrySet())
        {
            if (bareKeysPresent.contains(e.getKey()))
                continue; // бесскобочный уже есть (обычно от ИР) — preferBareOverEmptyParens уберёт "()"
            ICompletionProposal raw = unwrapProposal(e.getValue());
            String typeName = parseProposalListName(displayString(raw));
            if (typeName.isEmpty())
                continue;
            // +1 — чтобы при равном имени сортировщик (SmartCodeProposalSorter →
            // compareProposals → resolveNativePriority) ставил бесскобочный НАД перегрузками
            // своей же группы, а не наравне/ниже (issue 558: без этого тонет в общем списке,
            // т.к. у синтезированного predlozhenия нет "родного" приоритета EDT).
            toInsert.put(e.getKey(),
                new BareConstructorProposal(typeName, raw.getImage(), resolveNativePriority(raw) + 1, raw));
        }
        // Структура/Массив/Запрос и подобные: EDT не выдаёт отдельную перегрузку "Тип()" — все
        // параметры опциональные, EDT показывает одну перегрузку "Тип(Ключи, Значения)" без
        // нулевой (issue 558: залогировано — "Структура()" не приходит никогда). Синтезировать
        // не из чего напрямую — спрашиваем модель типов EDT (isBareConstructorTypeName).
        for (Map.Entry<String, ICompletionProposal> e : firstByKey.entrySet())
        {
            String key = e.getKey();
            if (toInsert.containsKey(key) || bareKeysPresent.contains(key))
                continue;
            ICompletionProposal raw = unwrapProposal(e.getValue());
            String typeName = parseProposalListName(displayString(raw));
            // Оригинальный регистр — точнее для QualifiedName-поиска в isBareConstructorTypeName
            // (кэш промахнётся один раз мимо, дальше по-любому из кэша).
            if (typeName.isEmpty() || !isBareConstructorTypeName(typeName))
                continue;
            toInsert.put(key,
                new BareConstructorProposal(typeName, raw.getImage(), resolveNativePriority(raw) + 1, raw));
        }
        if (toInsert.isEmpty())
            return list;
        // Бесскобочный вариант — самый частый выбор (issue 156), вставляем ПЕРЕД первым
        // предложением своей группы, а не в конец всего списка (issue 558: иначе тонет внизу
        // среди совсем других типов).
        List<ICompletionProposal> merged = new ArrayList<>(list.length + toInsert.size());
        Set<String> insertedKeys = new HashSet<>();
        for (ICompletionProposal p : list)
        {
            String lower = dedupKey(p).toLowerCase(java.util.Locale.ROOT);
            ICompletionProposal bare = !lower.isEmpty() && insertedKeys.add(lower)
                ? toInsert.get(lower) : null;
            if (bare != null)
                merged.add(bare);
            merged.add(p);
        }
        List<ICompletionProposal> deduped = preferBareOverEmptyParens(merged);
        return deduped.toArray(new ICompletionProposal[deduped.size()]);

    }

    /**
     * Proposal для {@link #synthesizeBareConstructorProposals} — не оборачивается в
     * {@link SmartCompletionProposal} (не нужно: своя, уже корректная apply-логика для
     * простой вставки имени типа, без пересечения с IR-специфичным диспетчером обёртки).
     */
    private static final class BareConstructorProposal implements ICompletionProposal,
        ICompletionProposalExtension2, org.eclipse.jface.text.contentassist.ICompletionProposalExtension3,
        org.eclipse.jface.text.contentassist.ICompletionProposalExtension5, ICompletionProposalExtension6
    {
        private final String typeName;
        private final org.eclipse.swt.graphics.Image image;
        /** Приоритет для {@link #resolveNativePriority} — issue 558, см. вызовы конструктора. */
        private final int priority;
        /** Источник (перегрузка того же типа) — для бокового попапа с описанием (issue 558). */
        private final ICompletionProposal source;
        private Point selection;

        BareConstructorProposal(String typeName, org.eclipse.swt.graphics.Image image, int priority,
            ICompletionProposal source)
        {
            this.typeName = typeName;
            this.image = image;
            this.priority = priority;
            this.source = source;
        }

        int getPriority()
        {
            return priority;
        }

        @Override
        public Object getAdditionalProposalInfo(IProgressMonitor monitor)
        {
            return source == null ? null
                : SmartCompletionProposal.readDelegateEdtAdditionalInfo(source, monitor);
        }

        /**
         * Без этого боковой попап рисует штатный текстовый control JFace, а не HTML-браузер
         * EDT — HTML из {@link #getAdditionalProposalInfo(IProgressMonitor)} показывается сырым
         * текстом (issue 558, давняя тема — см. issue 545). Источник сигнатуры уже умеет это
         * (обычно {@code ConfigurableCompletionProposal}) — переиспользуем его creator.
         */
        @Override
        public org.eclipse.jface.text.IInformationControlCreator getInformationControlCreator()
        {
            if (source instanceof org.eclipse.jface.text.contentassist.ICompletionProposalExtension3 ext3)
                return ext3.getInformationControlCreator();
            return null;
        }

        @Override
        public CharSequence getPrefixCompletionText(IDocument document, int completionOffset)
        {
            return null;
        }

        @Override
        public int getPrefixCompletionStart(IDocument document, int completionOffset)
        {
            return completionOffset;
        }

        private void doApply(IDocument document, int offset)
        {
            if (document == null)
                return;
            int caret = offset >= 0 ? offset : document.getLength();
            int from = computeIdentifierWordStart(document, caret);
            int len = Math.max(0, caret - from);
            // Штатный EDT-конструктор сам решает, нужен ли завершающий ";" (законченный
            // оператор присваивания и т.п.) — переносим то же решение на бесскобочную вставку
            // по replacementString ИСТОЧНИКА (issue 558): он посчитан EDT для текущего места.
            // Справа «;» или продолжение выражения — не дублируем: штатная вставка
            // «Тип()» несёт «;» в своём тексте, а здесь заменяется только имя.
            String insertText = shouldAppendSemicolon(document, caret)
                ? typeName + ";" : typeName; //$NON-NLS-1$
            try
            {
                document.replace(from, len, insertText);
                // В конце, после ";" — скобок для параметров нет, останавливать каретку
                // перед ";" незачем (в отличие от "Тип(|)", где внутри есть что печатать).
                selection = new Point(from + insertText.length(), 0);
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                selection = new Point(caret, 0);
            }
        }

        private boolean shouldAppendSemicolon(IDocument document, int caret)
        {
            if (!(source instanceof ConfigurableCompletionProposal cp))
                return false;
            String repl = cp.getReplacementString();
            if (repl == null || !repl.trim().endsWith(";")) //$NON-NLS-1$
                return false;
            // Справа пусто в «Сообщить(Новый Массив|» — хвоста нет, но скобка слева
            // уже держит имя внутри выражения. EDT всё равно кладёт «;» в замену,
            // потому что текущая модель — простой оператор целиком.
            return !semicolonFollowsOrExpressionContinues(document, caret)
                && !insideOpenBracket(document, caret);
        }

        /**
         * Незакрытые {@code (} или {@code [} между началом оператора и кареткой.
         * Окно — от начала строки не дальше 16 КБ слева. Кавычки и {@code //} не считаются.
         */
        private static boolean insideOpenBracket(IDocument document, int caret)
        {
            if (document == null || caret <= 0)
                return false;
            try
            {
                int window = Math.max(0, caret - 16_384);
                int from = document.getLineOffset(document.getLineOfOffset(window));
                int depth = 0;
                boolean inString = false;
                for (int i = from; i < caret; i++)
                {
                    char c = document.getChar(i);
                    if (inString)
                    {
                        if (c == '"')
                        {
                            if (i + 1 < caret && document.getChar(i + 1) == '"')
                                i++;
                            else
                                inString = false;
                        }
                        else if (c == '\n' || c == '\r')
                            inString = false;
                        continue;
                    }
                    if (c == '"')
                    {
                        inString = true;
                        continue;
                    }
                    if (c == '/' && i + 1 < caret && document.getChar(i + 1) == '/')
                    {
                        while (i < caret && document.getChar(i) != '\n' && document.getChar(i) != '\r')
                            i++;
                        continue;
                    }
                    if (c == '(' || c == '[')
                        depth++;
                    else if ((c == ')' || c == ']') && depth > 0)
                        depth--;
                }
                return depth > 0;
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return false;
            }
        }

        /**
         * Справа от каретки «;» уже стоит, либо имя конструктора не заканчивает оператор:
         * закрывающая скобка, запятая, обращение через точку, индекс, операция.
         * Пробелы и переводы строк пропускаются. Комментарий {@code //} оператор не продолжает.
         */
        private static boolean semicolonFollowsOrExpressionContinues(IDocument document, int caret)
        {
            if (document == null || caret < 0)
                return false;
            int len = document.getLength();
            int i = caret;
            try
            {
                while (i < len)
                {
                    char c = document.getChar(i);
                    if (c == ' ' || c == '\t' || c == '\r' || c == '\n')
                    {
                        i++;
                        continue;
                    }
                    if (c == '/' && i + 1 < len && document.getChar(i + 1) == '/')
                        return false;
                    return c == ';' || c == ')' || c == ']' || c == ',' || c == '.'
                        || c == '[' || c == '+' || c == '-' || c == '*' || c == '/'
                        || c == '%' || c == '=' || c == '<' || c == '>';
                }
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return false;
            }
            return false;
        }

        @Override
        public void apply(IDocument document)
        {
            doApply(document, document != null ? document.getLength() : -1);
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            doApply(viewer != null ? viewer.getDocument() : null, offset);
        }

        @Override
        public void selected(ITextViewer viewer, boolean smartToggle)
        {
        }

        @Override
        public void unselected(ITextViewer viewer)
        {
        }

        @Override
        public boolean validate(IDocument document, int offset, DocumentEvent event)
        {
            int caret = resolveFilterCaret(document, offset, event);
            String prefix = document != null && caret >= 0
                ? computeIdentifierFilter(document, caret) : ""; //$NON-NLS-1$
            return prefix.isEmpty() || (SmartAssistFilterState.isSmartFilterEnabled()
                ? new SmartCodeMatcher(prefix).computeNamePremium(typeName) > 0
                : typeName.regionMatches(true, 0, prefix, 0, prefix.length()));
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return selection;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return source != null ? source.getAdditionalProposalInfo() : null;
        }

        @Override
        public String getDisplayString()
        {
            return typeName;
        }

        @Override
        public StyledString getStyledDisplayString()
        {
            StyledString styled = new StyledString(typeName);
            SmartCodeMatcher matcher = new SmartCodeMatcher(SmartFilterTracker.getCurrentFilter());
            SmartMatchHighlight.applyRanges(styled, matcher.getHighlightRanges(typeName));
            return styled;

        }

        @Override
        public org.eclipse.swt.graphics.Image getImage()
        {
            return image;
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }
    }

    static String dedupKeyForMerge(ICompletionProposal proposal)
    {
        return dedupKey(proposal);
    }

    /**
     * Группа сигнатур: имя и родитель из исходной подписи EDT. Одноимённые методы
     * разных модулей не являются перегрузками друг друга. Общий ключ мёржа не меняем.
     */
    static String signatureGroupKey(ICompletionProposal proposal)
    {
        String name = dedupKey(proposal);
        if (name.isEmpty())
            return name;
        String display = displayString(unwrapProposal(proposal));
        int ownerSep = display != null ? display.indexOf(" ~ ") : -1; //$NON-NLS-1$
        String owner = ownerSep >= 0 ? display.substring(ownerSep + 3).trim() : ""; //$NON-NLS-1$
        return (name + '\n' + owner).toLowerCase(java.util.Locale.ROOT);
    }

    private static int countIrProposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return 0;
        int n = 0;
        for (ICompletionProposal p : proposals)
        {
            if (unwrapProposal(p) instanceof IrCompletionProposal)
                n++;
        }
        return n;
    }

    @SuppressWarnings("unused")
    private void debugFilterCachedExit(ITextViewer viewer, int caret, String filter, IDocument doc,
        int interimN, String path, ICompletionProposal[] result)
    {
    }

    @SuppressWarnings("unused")
    private void debugResolveExit(IDocument doc, int caret, String filter, int interimN,
        boolean cacheValid, String exit, ICompletionProposal[] result)
    {
        // #region agent log
        uiBlockLog("resolveExit", "exit=" + exit //$NON-NLS-1$ //$NON-NLS-2$
            + " caret=" + caret //$NON-NLS-1$
            + " filter=" + (filter == null ? "" : filter) //$NON-NLS-1$ //$NON-NLS-2$
            + " around=\"" + uiBlockAround(doc, caret) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
            + " interimN=" + interimN //$NON-NLS-1$
            + " cacheValid=" + cacheValid //$NON-NLS-1$
            + " cache=" + fullListCache.length //$NON-NLS-1$
            + " n=" + (result == null ? -1 : result.length) //$NON-NLS-1$
            + " popup=" + isPopupVisible() //$NON-NLS-1$
            + " seeded=" + wordListSeededOnUi //$NON-NLS-1$
            + " irN=" + irProposals.length); //$NON-NLS-1$
        // #endregion
    }

    // ---------------------------------------------------------------------------------
    // Ключевые слова — только живой расчёт в позиции каретки
    // ---------------------------------------------------------------------------------

    /**
     * Ключевые слова грамматики BSL в нижнем регистре; {@code null} — ещё не прочитаны.
     * Это состав языка, а не список предложений: от места и набранного текста не зависит.
     */
    private static volatile Set<String> grammarKeywords;

    /**
     * Правила, для которых EDT сама создаёт завершающие ключевые слова
     * ({@code createKeywordProposalWithHighPriority} в {@code complete_<Правило>}).
     */
    private static final Set<String> END_KEYWORD_RULES = Set.of(
        "IfStatement", "WhileStatement", "ForStatement", "TryExceptStatement", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "END_IFPREPROCESSOR", "END_REGION", "END_DELETE", "END_INSERT"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

    /** {@code BslProposalProvider.createProposalForEndMethodKeyword} — закрытый метод EDT. */
    private static java.lang.reflect.Method endMethodKeywordMethod;
    private static boolean endMethodKeywordLookedUp;

    /**
     * Предложение EDT, которое является ключевым словом: предложение Xtext (не шаблон), чей
     * текст — ключевое слово грамматики BSL.
     */
    static boolean isKeywordProposal(ICompletionProposal proposal)
    {
        Set<String> keywords = grammarKeywords;
        if (keywords == null)
            return false;
        ICompletionProposal raw = unwrapProposal(proposal);
        if (!(raw instanceof ConfigurableCompletionProposal))
            return false;
        String text = displayString(raw);
        if (text == null)
            return false;
        text = text.trim();
        while (!text.isEmpty() && (text.charAt(0) == '#' || text.charAt(0) == '&'))
            text = text.substring(1);
        return !text.isEmpty() && keywords.contains(text.toLowerCase(java.util.Locale.ROOT));
    }

    private static void ensureGrammarKeywords(org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext context)
    {
        if (grammarKeywords != null || context == null)
            return;
        for (org.eclipse.xtext.AbstractElement element : context.getFirstSetGrammarElements())
        {
            org.eclipse.xtext.Grammar grammar = org.eclipse.xtext.GrammarUtil.getGrammar(element);
            if (grammar == null)
                continue;
            Set<String> keywords = new HashSet<>();
            for (String keyword : org.eclipse.xtext.GrammarUtil.getAllKeywords(grammar))
            {
                if (keyword != null && keyword.chars().anyMatch(Character::isLetter))
                    keywords.add(keyword.toLowerCase(java.util.Locale.ROOT));
            }
            grammarKeywords = Collections.unmodifiableSet(keywords);
            return;
        }
    }

    /** Опрос EDT, к которому подключён расчёт ключевых слов ({@link #beginKeywordProbe}). */
    private static final class KeywordProbe
    {
        final Thread thread = Thread.currentThread();
        final org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor processor;
        final org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext.Factory original;
        /** Ключевые слова в каретке; {@code null} — EDT контекстов не строила или сбой. */
        ICompletionProposal[] live;

        KeywordProbe(org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor processor)
        {
            this.processor = processor;
            this.original = processor.getContextFactory();
        }
    }

    /**
     * Подключает расчёт ключевых слов в каретке к опросу EDT: на время опроса фабрика
     * контекстов процессора EDT заменяется обёрткой. Обёртка отдаёт EDT её же контексты и по
     * ним, под тем же чтением модели, считает ключевые слова — второго разбора позиции нет.
     *
     * <p>Зачем. Плагин опрашивает EDT в начале слова, а ключевые слова зависят от набранного
     * текста: {@code КонецФункции} EDT предлагает, только если вся строка совпадает с префиксом
     * ({@code BslProposalProvider.lineContentIsEmpty}). Зонд в начале слова «Конец» видит пустой
     * префикс при непустой строке и этого пункта не даёт. Поэтому в копии контекстов
     * подставляются набранное слово и каретка.
     *
     * <p>Только вместе с опросом EDT: на нажатии при открытом окне список, как и в EDT без
     * плагина, дальше только сужается. Замена фабрики безопасна, пока опрос идёт под
     * {@code DELEGATE_LOCK}: других расчётов списка в это время нет. Чужой поток (например,
     * подсказка параметров на UI, пока фон держит замену) получает штатные контексты без
     * добавок.
     *
     * @param probeOffset смещение опроса EDT; каретка — конец слова, начинающегося с него
     * @return {@code null} — здесь ключевые слова не считаются; иначе — вызвать
     *     {@link #endKeywordProbe} в {@code finally}
     */
    private KeywordProbe beginKeywordProbe(ITextViewer viewer, int probeOffset)
    {
        if (viewer == null)
            return null;
        IDocument doc = viewer.getDocument();
        if (!(doc instanceof IXtextDocument) || probeOffset < 0 || probeOffset > doc.getLength())
            return null;
        // Конец слова здесь намеренно: probeOffset обычно стоит в начале идентификатора,
        // а ключевым словам нужен набранный текст целиком. В фоне позиция виджета недоступна,
        // сохранённая каретка запроса может отставать от уже изменившегося документа.
        // Проверено 15.10.2026: замена конца слова кареткой UI/фонового запроса при правке
        // issue #813 убрала «КонецФункции» для отдельной строки «конец» внутри функции;
        // после отката пункт вернулся. EDT проверяет совпадение строки с префиксом
        // (lineContentIsEmpty), поэтому эту позицию нельзя механически заменять кареткой.
        // Учёт букв справа от каретки (#813) требует сохранения этого сценария.
        int caret = computeIdentifierWordEnd(doc, probeOffset);
        if (caret < 0 || ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0
            || isAfterNewKeyword(doc, caret)
            || isStringLiteralAssistContext(doc, caret)
            || isCommentAssistContext(doc, caret))
            return null;
        if (!(delegate instanceof org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor processor)
            || !(processor.getContentProposalProvider()
                instanceof org.eclipse.xtext.ui.editor.contentassist.AbstractContentProposalProvider provider)
            || processor.getContextFactory() == null)
            return null;
        KeywordProbe probe = new KeywordProbe(processor);
        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext.Factory original = probe.original;
        processor.setContextFactory((contextViewer, offset, resource) -> {
            org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext[] contexts =
                original.create(contextViewer, offset, resource);
            if (Thread.currentThread() == probe.thread && probe.live == null && contexts != null)
                probe.live = keywordsFromContexts(provider, contexts, doc, caret);
            return contexts;
        });
        return probe;
    }

    /** Возвращает процессору EDT его фабрику контекстов. */
    private static void endKeywordProbe(KeywordProbe probe)
    {
        if (probe != null)
            probe.processor.setContextFactory(probe.original);
    }

    /** Слово у каретки начинается с «&» — место аннотации ({@code &НаКлиенте}). */
    private static boolean isAnnotationPosition(ITextViewer viewer, int off)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || off < 0)
            return false;
        try
        {
            return computeIdentifierFilter(doc, off).startsWith("&"); //$NON-NLS-1$
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    /**
     * Добавляет к ответу EDT ключевые слова, посчитанные в каретке ({@link #beginKeywordProbe});
     * одноимённые слова EDT заменяются посчитанными. Не посчитали — остаётся ответ EDT как есть.
     *
     * <p>Ключевые слова EDT из ответа не выбрасываются: они верны для этого места, а расчёт в
     * каретке берёт слово целиком, вместе с буквами справа от каретки. Внутри слова
     * ({@code ист|ро}) он ничего не находит, и замена набора теряла «Истина»/«Ложь» (#813).
     */
    private ICompletionProposal[] mergeLiveKeywords(ICompletionProposal[] raw, KeywordProbe probe)
    {
        if (probe == null || raw == null || raw.length == 0)
            return raw;
        ICompletionProposal[] live = probe.live;
        if (grammarKeywords == null || live == null)
            return raw;
        Set<String> liveNames = new HashSet<>();
        for (ICompletionProposal p : live)
        {
            String name = displayString(p);
            if (name != null)
                liveNames.add(name.toLowerCase(java.util.Locale.ROOT));
        }
        List<ICompletionProposal> out = new ArrayList<>(raw.length + live.length);
        for (ICompletionProposal p : raw)
        {
            String name = isKeywordProposal(p) ? displayString(unwrapProposal(p)) : null;
            if (name == null || !liveNames.contains(name.toLowerCase(java.util.Locale.ROOT)))
                out.add(p);
        }
        // Список EDT упорядочен по приоритету, от него плагин берёт порядок пунктов. Ставим
        // ключевое слово перед первым пунктом с меньшим приоритетом — туда, где его
        // поставила бы сама EDT.
        for (ICompletionProposal p : live)
        {
            int priority = resolveNativePriority(p);
            int at = out.size();
            for (int i = 0; i < out.size(); i++)
            {
                if (resolveNativePriority(out.get(i)) < priority)
                {
                    at = i;
                    break;
                }
            }
            out.add(at, p);
        }
        return out.toArray(new ICompletionProposal[0]);
    }

    /**
     * Ключевые слова по контекстам, которые EDT только что построила для своего расчёта списка —
     * та часть штатного расчёта, которая их создаёт, без перебора областей видимости.
     * Зовётся из обёртки фабрики ({@link #beginKeywordProbe}) под чтением модели EDT.
     *
     * @return ключевые слова; {@code null} — сбой
     */
    private ICompletionProposal[] keywordsFromContexts(
        org.eclipse.xtext.ui.editor.contentassist.AbstractContentProposalProvider provider,
        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext[] edtContexts,
        IDocument doc, int caret)
    {
        try
        {
            List<ICompletionProposal> out = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor acceptor =
                new org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor()
                {
                    @Override
                    public void accept(ICompletionProposal proposal)
                    {
                        // Правила END_KEYWORD_RULES создают и шаблоны — берём только слова.
                        if (proposal == null || !isKeywordProposal(proposal))
                            return;
                        String key = displayString(proposal);
                        if (key != null && seen.add(key.toLowerCase(java.util.Locale.ROOT)))
                            out.add(proposal);
                    }

                    @Override
                    public boolean canAcceptMoreProposals()
                    {
                        return true;
                    }
                };
            // Опрос идёт в начале слова, а модель к тому же может отставать от набора
            // (EDT/Handly переразбирает модуль в фоне с задержкой; лог 26.09.2026 11:42:55:
            // документ 9006, модель 9005). До начала слова модель совпадает с текстом — в
            // копию контекстов EDT подставляем набранное слово и каретку. Контексты самой
            // EDT не трогаем: по ним она дальше считает свой список.
            int wordStart = computeIdentifierWordStart(doc, caret);
            String typed = wordStart >= 0 && wordStart < caret
                ? doc.get(wordStart, caret - wordStart) : ""; //$NON-NLS-1$
            org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext[] contexts =
                edtContexts.clone();
            if (!typed.isEmpty())
            {
                for (int i = 0; i < contexts.length; i++)
                {
                    contexts[i] = contexts[i].copy()
                        .setPrefix(typed)
                        .setOffset(caret)
                        .setReplaceRegion(new org.eclipse.jface.text.Region(wordStart, typed.length()))
                        .toContext();
                }
            }
            if (contexts.length == 0)
                return new ICompletionProposal[0];
            ensureGrammarKeywords(contexts[0]);
            // Поля, которые штатный createProposals выставляет в начале каждого расчёта, —
            // а мы считаем раньше него (в фабрике контекстов). Остаток от прошлого расчёта
            // («Для Каждого … Из») глушит все ключевые слова; язык без первого расчёта
            // остаётся английским (EndFunction вместо КонецФункции).
            Global.setFieldForce(provider, "noProposals", Boolean.FALSE); //$NON-NLS-1$
            Global.setFieldForce(provider, "noKeywords", Boolean.FALSE); //$NON-NLS-1$
            if (Global.getField(provider, "v8projectManager") //$NON-NLS-1$
                instanceof com._1c.g5.v8.dt.core.platform.IV8ProjectManager manager)
            {
                Global.setFieldForce(provider, "isRussian", Boolean.valueOf( //$NON-NLS-1$
                    com._1c.g5.v8.dt.bsl.util.BslUtil.isRussian(contexts[0].getRootModel(), manager)));
            }
            for (org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext context : contexts)
            {
                invokeEndMethodKeyword(provider, context, acceptor);
                for (org.eclipse.xtext.AbstractElement element : context.getFirstSetGrammarElements())
                {
                    // Сбой одного элемента не должен срывать остальные ключевые слова.
                    try
                    {
                        if (element instanceof org.eclipse.xtext.Keyword keyword)
                        {
                            provider.completeKeyword(keyword, context, acceptor);
                        }
                        else if (element instanceof org.eclipse.xtext.RuleCall ruleCall
                            && ruleCall.getRule() != null
                            && END_KEYWORD_RULES.contains(ruleCall.getRule().getName()))
                        {
                            invokeCompleteRule(provider, ruleCall, context, acceptor);
                        }
                    }
                    catch (Exception | LinkageError ignored)
                    {
                        // следующий элемент
                    }
                }
            }
            return out.toArray(new ICompletionProposal[0]);
        }
        catch (Exception | LinkageError e)
        {
            return null;
        }
    }

    /**
     * {@code complete_<Правило>(модель, вызов, контекст, приёмщик)} поставщика EDT напрямую.
     *
     * <p>Не через {@code completeRuleCall}: тот ведёт учёт обработанных аргументов, который
     * заводит только штатный {@code createProposals}, а вне его падает
     * ({@code NullPointerException: handledArguments is null}).
     */
    private static void invokeCompleteRule(Object provider, org.eclipse.xtext.RuleCall ruleCall,
        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext context,
        org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor acceptor)
        throws Exception
    {
        String name = "complete_" + ruleCall.getRule().getName(); //$NON-NLS-1$
        java.lang.reflect.Method method = provider.getClass().getMethod(name, EObject.class,
            org.eclipse.xtext.RuleCall.class,
            org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext.class,
            org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor.class);
        // Класс поставщика может быть непубличным наследником — доступ открываем явно.
        method.setAccessible(true);
        method.invoke(provider, context.getCurrentModel(), ruleCall, context, acceptor);
    }

    /** {@code КонецФункции}/{@code КонецПроцедуры}: EDT создаёт их отдельно от грамматики. */
    private static void invokeEndMethodKeyword(Object provider,
        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext context,
        org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor acceptor)
    {
        if (!endMethodKeywordLookedUp)
        {
            endMethodKeywordLookedUp = true;
            for (Class<?> c = provider.getClass(); c != null && endMethodKeywordMethod == null;
                c = c.getSuperclass())
            {
                try
                {
                    java.lang.reflect.Method method = c.getDeclaredMethod("createProposalForEndMethodKeyword", //$NON-NLS-1$
                        org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext.class,
                        org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor.class);
                    method.setAccessible(true);
                    endMethodKeywordMethod = method;
                }
                catch (NoSuchMethodException ignored)
                {
                    // ищем выше по иерархии
                }
            }
        }
        if (endMethodKeywordMethod == null)
            return;
        try
        {
            endMethodKeywordMethod.invoke(provider, context, acceptor);
        }
        catch (Exception ignored)
        {
            // без КонецФункции/КонецПроцедуры — остальные ключевые слова остаются
        }
    }

    /**
     * H90: аудит дублей merge ИР+EDT — только диагностика, без изменения списка.
     * Пишет в журнал при включённом «Вести журнал».
     */
    private static void debugMergeDedupAudit(String phase, ICompletionProposal[] delegateList,
        ICompletionProposal[] irList, ICompletionProposal[] result, int delegateIrN)
    {
        if (result == null || result.length == 0)
            return;
        java.util.Map<String, Integer> keyCounts = new java.util.LinkedHashMap<>();
        java.util.Map<String, StringBuilder> keyKinds = new java.util.LinkedHashMap<>();
        for (ICompletionProposal p : result)
        {
            String key = dedupKey(p);
            if (key.isEmpty())
                continue;
            String mapKey = key.toLowerCase(java.util.Locale.ROOT);
            keyCounts.merge(mapKey, 1, Integer::sum);
            String kind = proposalKindLabel(p);
            String display = abbreviateForMergeLog(displayString(unwrapProposal(p)));
            StringBuilder kinds = keyKinds.computeIfAbsent(mapKey, k -> new StringBuilder());
            if (kinds.length() > 0)
                kinds.append('|');
            kinds.append(kind).append(':').append(display);
        }
        StringBuilder dupes = new StringBuilder();
        int dupeKeyN = 0;
        for (java.util.Map.Entry<String, Integer> e : keyCounts.entrySet())
        {
            if (e.getValue() <= 1)
                continue;
            dupeKeyN++;
            if (dupes.length() > 0)
                dupes.append(';');
            dupes.append(e.getKey()).append('(').append(e.getValue()).append(")=") //$NON-NLS-1$
                .append(keyKinds.get(e.getKey()));
            if (dupeKeyN >= 8)
                break;
        }
        int delegateN = delegateList != null ? delegateList.length : 0;
        int irN = irList != null ? irList.length : 0;
        String data = "{\"phase\":\"" + ContentAssistDebug.jsonEscapeForLog(phase) //$NON-NLS-1$
            + "\",\"delegateN\":" + delegateN //$NON-NLS-1$
            + ",\"delegateIrN\":" + delegateIrN //$NON-NLS-1$
            + ",\"irN\":" + irN //$NON-NLS-1$
            + ",\"resultN\":" + result.length //$NON-NLS-1$
            + ",\"dupeKeyN\":" + dupeKeyN //$NON-NLS-1$
            + ",\"dupes\":\"" + ContentAssistDebug.jsonEscapeForLog(dupes.toString()) + "\"}"; //$NON-NLS-1$ //$NON-NLS-2$
        ContentAssistDebug.debugModeLog("H90", "mergeDedupAudit", "summary", data); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        if (dupeKeyN == 0)
            return;
        debugMergeDedupMismatch(phase, delegateList, irList, keyCounts);
    }

    /** H90: для дублирующихся ключей — почему ИР и EDT не схлопнулись. */
    private static void debugMergeDedupMismatch(String phase, ICompletionProposal[] delegateList,
        ICompletionProposal[] irList, java.util.Map<String, Integer> dupeKeyCounts)
    {
        java.util.Set<String> targets = new java.util.LinkedHashSet<>();
        for (java.util.Map.Entry<String, Integer> e : dupeKeyCounts.entrySet())
        {
            if (e.getValue() > 1)
                targets.add(e.getKey());
            if (targets.size() >= 6)
                break;
        }
        if (targets.isEmpty())
            return;
        StringBuilder detail = new StringBuilder();
        int rows = 0;
        for (String target : targets)
        {
            if (rows > 0)
                detail.append(';');
            detail.append(target).append('{');
            appendMergeKeyEntries(detail, "ir", irList, target); //$NON-NLS-1$
            detail.append(',');
            appendMergeKeyEntries(detail, "edt", delegateList, target); //$NON-NLS-1$
            detail.append('}');
            rows++;
        }
        ContentAssistDebug.debugModeLog("H90", "mergeDedupAudit", "mismatch", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            "{\"phase\":\"" + ContentAssistDebug.jsonEscapeForLog(phase) //$NON-NLS-1$
                + "\",\"detail\":\"" + ContentAssistDebug.jsonEscapeForLog(detail.toString()) //$NON-NLS-1$
                + "\"}"); //$NON-NLS-1$
    }

    private static void appendMergeKeyEntries(StringBuilder sb, String label,
        ICompletionProposal[] list, String targetKeyLower)
    {
        sb.append(label).append('[');
        if (list == null)
        {
            sb.append(']');
            return;
        }
        boolean first = true;
        int n = 0;
        for (ICompletionProposal p : list)
        {
            String key = dedupKey(p);
            if (key.isEmpty() || !key.equalsIgnoreCase(targetKeyLower))
                continue;
            if (!first)
                sb.append(',');
            first = false;
            ICompletionProposal raw = unwrapProposal(p);
            sb.append(proposalKindLabel(p)).append(':').append(key);
            if (raw instanceof IrCompletionProposal ir)
                sb.append("/f=").append(abbreviateForMergeLog(ir.getFilterName())); //$NON-NLS-1$
            else
                sb.append("/d=").append(abbreviateForMergeLog(raw.getDisplayString())); //$NON-NLS-1$
            if (++n >= 3)
                break;
        }
        sb.append(']');
    }

    private static String proposalKindLabel(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof IrCompletionProposal)
            return "IR"; //$NON-NLS-1$
        if (raw instanceof ConfigurableCompletionProposal)
            return "EDT"; //$NON-NLS-1$
        String cn = raw != null ? raw.getClass().getSimpleName() : "?"; //$NON-NLS-1$
        return cn.length() > 8 ? cn.substring(0, 8) : cn;
    }

    private static String abbreviateForMergeLog(String text)
    {
        if (text == null)
            return ""; //$NON-NLS-1$
        String s = text.replace('\n', ' ').trim(); //$NON-NLS-1$
        if (s.length() > 72)
            s = s.substring(0, 69) + "..."; //$NON-NLS-1$
        return s;
    }

    static String firstProposalDedupKey(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return ""; //$NON-NLS-1$
        return dedupKey(proposals[0]);
    }

    private void rebuildDelegateOrderMap()
    {
        if (fullListCache.length == 0)
        {
            delegateOrderMap = null;
            return;
        }
        IdentityHashMap<ICompletionProposal, Integer> map =
            new IdentityHashMap<>(fullListCache.length * 2);
        for (int i = 0; i < fullListCache.length; i++)
            map.put(fullListCache[i], i);
        delegateOrderMap = map;
    }

    int lookupDelegateOrder(ICompletionProposal proposal)
    {
        if (delegateOrderMap == null || proposal == null)
            return -1;
        Integer idx = delegateOrderMap.get(unwrapProposal(proposal));
        return idx != null ? idx.intValue() : -1;
    }

    /** Штатный список delegate при выключенном smart-фильтре (порядок EDT, не smart-сортировка). */
    private ICompletionProposal[] resolveAlphabeticalList(ITextViewer viewer, int offset, int caret)
    {
        return fetchStockDelegateList(viewer, offset, caret);
    }

    private ICompletionProposal[] fetchStockDelegateList(ITextViewer viewer, int offset, int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        int[] offsets = stockProbeOffsets(assistant, caret, dot, doc);
        ICompletionProposal[] raw = probeDelegateAtOffsets(viewer, offsets, dot);
int probe = -1;
        if (raw.length == 0)
        {
            probe = resolveDelegateProbeOffset(viewer, offset, caret);
            ICompletionProposal[] fallback = probeDelegateOnce(viewer, probe);
            raw = unwrapProposals(fallback != null ? fallback : EMPTY);
}
        if (dot >= 0)
        {
            // Штатный (неотфильтрованный) список. Делегат на живой каретке отдаёт результат,
            // уже суженный префиксом, — показывать его нельзя. Запас членов считается без
            // префикса, поэтому при его отсутствии считаем принудительно, не откладывая:
            // снятие флажка «Фильтр» — редкое явное действие пользователя, а не набор символов.
            // Порог MIN_STABLE_MEMBER_CACHE здесь не годился: у типа с 11 членами он не давал
            // отличить полный список от урезанного.
            if (memberStockFullListDot != dot || memberStockFullList.length == 0)
                captureMemberStockAtDot(viewer, dot, true);
            if (memberStockFullListDot == dot && memberStockFullList.length > raw.length)
                raw = memberStockFullList;
        }
        // При «&…» полный кэш словаря длиннее списка аннотаций с каретки — не подменять.
        else if (!isAmpersandAnnotationFilter(doc, caret)
            && isCacheValidForCaret(doc, caret) && fullListCache.length > raw.length)
            raw = fullListCache;
        ICompletionProposal[] result = finalizeListForIrAssistDisplay(raw);
return result;
    }

    /** Probe для штатного списка: invocation / filter offset / начало слова / каретка. */
    private static int[] stockProbeOffsets(ContentAssistant assistant, int caret, int dot,
                                           IDocument doc)
    {
        if (dot >= 0)
            return memberAccessProbeOffsets(caret, dot, assistant, doc);
        java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
        addProbeOffset(set, caret);
        // «&На…»: EDT на начале & и на filterOffset (= начало слова) отдаёт общий словарь
        // (~тысячи имён), а директивы — только зонд на каретке. Лишние офсеты + «кто
        // длиннее» в probeDelegateAtOffsets затирали НаКлиенте/НаСервере.
        if (isAmpersandAnnotationFilter(doc, caret))
            return toProbeOffsetArray(set);
        if (assistant != null)
        {
            addProbeOffset(set, ContentAssistPopupSync.getInvocationOffset(assistant));
            addProbeOffset(set, ContentAssistPopupSync.getFilterOffset(assistant));
        }
        if (doc != null)
        {
            String prefix = computeIdentifierFilter(doc, caret);
            if (!prefix.isEmpty())
                addProbeOffset(set, Math.max(0, caret - prefix.length()));
        }
        return toProbeOffsetArray(set);
    }

    private static int[] toProbeOffsetArray(java.util.LinkedHashSet<Integer> set)
    {
        int[] a = new int[set.size()];
        int i = 0;
        for (Integer o : set)
            a[i++] = o;
        return a;
    }

    private ICompletionProposal[] finalizeListForIrAssistDisplay(ICompletionProposal[] raw)
    {
        return dropTypedIdentifierGhost(finalizeListForIrAssistDisplayCore(raw));
    }

    private ICompletionProposal[] finalizeListForIrAssistDisplayCore(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
        {
            if (hasIrProposalsForCurrentContext())
                return popupListWithIr(EMPTY);
            return EMPTY;
        }
        if (!isIrAssistOrderingEnabled())
        {
            if (hasIrProposalsForCurrentContext())
                return popupListWithIr(raw);
            // Без ИР: схлопывание на уже созданном EDT-списке. Не заменять на
            // повторный delegate.compute — см. javadoc ContentAssistPopupSync (DataEvent).
            // Обёртка — и без флажка «Фильтр»: подпись (типы, свёртка параметров, цвет типа)
            // делает SmartCompletionProposal. Порядок штатный.
            return buildDelegateOrderedList(collapseOptionalEdtOverlapsArray(unwrapProposals(raw)));
        }
        if (hasIrProposalsForCurrentContext())
            return popupListWithIr(raw);
        // Схлопывание до wrap: identity EDT proposal сохраняется для LinkedMode.
        return buildDelegateOrderedList(sortListForIrAssist(
            collapseOptionalEdtOverlapsArray(unwrapProposals(raw)), null));
    }

    /** Порядок delegate при smart-фильтре и пустом префиксе (штатный priority, не алфавит). */
    private ICompletionProposal[] resolveDelegateOrderedList(ITextViewer viewer, int offset,
                                                             int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc != null && caret >= 0)
        {
            int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
            if (dot >= 0)
            {
                ICompletionProposal[] member = resolveMemberAccessOrderedList(viewer, offset,
                    caret, dot);
                ICompletionProposal[] built = finalizeListForIrAssistDisplay(member);
                if (built.length > 0)
                    return built;
                // Пустой member + фон уже считает: не падать в fetchFullDelegateListAtAnchor.
                // Тот probeDelegateOnce на UI ждал lock фона (лог 15:53: 199+171 мс).
                // Без Job (первый раз в редакторе, noGuard) — как раньше, через fetch.
                if (isMemberStockBackgroundInFlight(dot))
                {
                    return built;
                }
            }
        }

        scheduleEagerFullListLoad(viewer);
        if (fullListReady && fullListCache.length > 0)
        {
            ICompletionProposal[] built = finalizeListForIrAssistDisplay(fullListCache);
            if (built.length > 0)
            {
                lastStableDelegateList = built;
                return built;
            }
        }
        if (lastStableDelegateList.length > 0)
            return finalizeListForIrAssistDisplay(lastStableDelegateList);

        if (wordListSeededOnUi && !ManualInvocationDetect.isActive())
        {
            // #region agent log
            uiBlockLog("resolveDelegateOrderedList.skipFetch", "caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + " around=\"" + uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            if (scheduleWordListInBackground(viewer, doc, offset, caret))
                return EMPTY;
            return EMPTY;
        }

        ICompletionProposal[] raw = fetchFullDelegateListAtAnchor(viewer, offset, caret);
        // #region agent log
        uiBlockLog("resolveDelegateOrderedList.fetch", "caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " n=" + (raw == null ? -1 : raw.length) //$NON-NLS-1$
            + " cache=" + fullListCache.length //$NON-NLS-1$
            + " around=\"" + uiBlockAround(doc, caret) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
        // #endregion
        if (raw.length > 0)
        {
            ICompletionProposal[] built = finalizeListForIrAssistDisplay(raw);
            lastStableDelegateList = built;
            return built;
        }
        if (fullListCache.length > 0)
            return finalizeListForIrAssistDisplay(fullListCache);
        return finalizeListForIrAssistDisplay(EMPTY);
    }

    private ICompletionProposal[] fetchFullDelegateListAtAnchor(ITextViewer viewer, int offset,
                                                                int caret)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int invokeOffset = caret >= 0 ? caret : offset;
        if (invokeOffset < 0)
            invokeOffset = offset;
        if (doc != null && caret >= 0
            && computeFullListContextKey(doc, caret) != fullListContextKey)
            return EMPTY;
        int dot = doc != null && caret >= 0
            ? ReceiverTypeLabel.findMemberAccessDot(doc, caret) : -1;
        if (dot >= 0)
        {
            ICompletionProposal[] member = resolveMemberAccessOrderedList(viewer, offset, caret,
                dot);
            if (member.length > 0)
            {
                assignFullListCache(unwrapProposals(member));
                fullListReady = true;
                if (member.length >= MIN_STABLE_MEMBER_CACHE)
                    fullListComplete = true;
                return member;
            }
            if (isMemberStockBackgroundInFlight(dot))
                return EMPTY;
        }
        ICompletionProposal[] nativeList =
            probeDelegateOnce(viewer, invokeOffset);
        ICompletionProposal[] raw = unwrapProposals(nativeList != null ? nativeList : EMPTY);
        if (raw.length > 0)
        {
            assignFullListCache(raw);
            fullListReady = true;
            fullListComplete = true;
        }
        return raw;
    }

    private ICompletionProposal[] fetchDelegateList(ITextViewer viewer, int probeOffset, int caret)
    {
        long t0 = System.nanoTime();
        ICompletionProposal[] nativeList = probeDelegateOnce(viewer, probeOffset);
        if ((nativeList == null || nativeList.length == 0) && caret >= 0 && caret != probeOffset)
            nativeList = probeDelegateOnce(viewer, caret);
        ICompletionProposal[] result = nativeList != null ? nativeList : EMPTY;
        // #region agent log
        uiBlockLog("fetchDelegateList", "ms=" + ((System.nanoTime() - t0) / 1_000_000L) //$NON-NLS-1$ //$NON-NLS-2$
            + " probe=" + probeOffset + " caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + " n=" + result.length //$NON-NLS-1$
            + " popup=" + isPopupVisible() //$NON-NLS-1$
            + " caller=" + uiBlockCaller()); //$NON-NLS-1$
        // #endregion
        IDocument fetchDoc = viewer != null ? viewer.getDocument() : null;
        if (result.length > 0 && caret >= 0 && probeOffset != caret && fetchDoc != null)
            rebaseProposalsToWord(fetchDoc, caret, result);
        return result;
    }

    static int computeIdentifierWordStart(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return caret;
        String filter = computeIdentifierFilter(doc, caret);
        if (filter.isEmpty())
            return caret;
        return Math.max(0, caret - filter.length());
    }

    /**
     * Конец идентификатора в документе (без виджета — можно звать с фона).
     * Пока печатают, зонд первой буквы отстаёт; штатный CA на старом offset часто пустой.
     */
    static int computeIdentifierWordEnd(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return caret;
        try
        {
            int end = caret;
            int len = doc.getLength();
            while (end < len && isFilterChar(doc.getChar(end)))
                end++;
            return end;
        }
        catch (Exception ignored)
        {
            return caret;
        }
    }

    /**
     * Зонд имени типа после {@code Новый}: последний символ идентификатора, не позиция
     * после него. {@link #computeIdentifierWordEnd} на {@code новый с;} даёт индекс {@code ;}
     * — там EDT предлагает локальные и шаблоны.
     */
    static int computeTypeNameProbeOffset(IDocument doc, int caret)
    {
        int end = computeIdentifierWordEnd(doc, caret);
        return end > caret ? end - 1 : caret;
    }

    /**
     * Зонд каталога типов — каретка в набранном имени, не пробел перед ним и не
     * первая буква.
     *
     * <p>Пробел перед уже набранной буквой не попадает в контекст типа: EDT
     * возвращает чужое значение (лог 08:52, после перезапуска, {@code Ф = Новый М},
     * off=145, n=2, head «ИспользованиеНечисловыхЗначенийДиаграммы»). Первая
     * буква даёт пустой префикс и общий словарь (лог 08:13, off=141, n=1310,
     * head «Отказ»).
     */
    static int ctorTypeProbeOffset(IDocument doc, int caret)
    {
        return computeTypeNameProbeOffset(doc, caret);
    }

    /**
     * Список конструкторов EDT начинается с {@code Тип(...)}.
     * Локальные имена ({@code Отказ}) в начале — это общий словарь, не каталог типов.
     */
    static boolean looksLikeConstructorTypeList(ICompletionProposal[] list)
    {
        if (list == null || list.length == 0)
            return false;
        int seen = 0;
        int calls = 0;
        int signatures = 0;
        for (ICompletionProposal proposal : list)
        {
            if (seen >= 8)
                break;
            String name = displayString(unwrapProposal(proposal));
            if (name == null || name.isEmpty())
                continue;
            seen++;
            // «Имя() : <Тип>» — метод, не конструктор. Каталог типов начинается
            // с «COMSafeArray(Источник)», без возврата «: <».
            if (name.indexOf(": <") >= 0 || name.indexOf(":<") >= 0) //$NON-NLS-1$ //$NON-NLS-2$
                signatures++;
            else if (name.indexOf('(') >= 0)
                calls++;
        }
        return seen > 0 && signatures * 2 < seen && calls * 2 >= seen;
    }

    /** Каретка в имени типа после {@code Новый}/{@code New} (пробел и недописанный идентификатор тоже). */
    static boolean isAfterNewKeyword(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return false;
        try
        {
            int i = caret;
            while (i > 0 && isFilterChar(doc.getChar(i - 1)))
                i--;
            while (i > 0 && Character.isWhitespace(doc.getChar(i - 1)))
                i--;
            int wordEnd = i;
            while (i > 0 && isFilterChar(doc.getChar(i - 1)))
                i--;
            if (wordEnd <= i)
                return false;
            String word = doc.get(i, wordEnd - i);
            return "новый".equalsIgnoreCase(word) || "new".equalsIgnoreCase(word); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    static int countNoLinkModelProposals(ICompletionProposal[] list)
    {
        if (list == null || list.length == 0)
            return 0;
        int n = 0;
        for (ICompletionProposal p : list)
        {
            ICompletionProposal raw = unwrapProposal(p);
            if (raw != null
                && "NoLinkModelCompletionProposal".equals(raw.getClass().getSimpleName())) //$NON-NLS-1$
                n++;
        }
        return n;
    }

    /**
     * Полный список предложений конструктора «Новый» по наборам контекстов компиляции —
     * <b>в пределах своего редактора</b>.
     *
     * <p>Список типов от набранных букв не зависит: EDT перебирает весь scope типов
     * ({@code BslProposalProvider.createProposalsForCtors} → {@code ISlicedScope.getAllElements}),
     * а по префиксу отсеивает уже Xtext ({@code isValidProposal}: при пустом префиксе
     * проходит всё). Поэтому считаем один раз на набор контекстов и фильтруем у себя.
     *
     * <p>Общим на все редакторы этот кэш быть не может: предложения EDT держат ссылки на
     * модель своего ресурса, и в чужом редакторе их разрешение уходит в рекурсию
     * {@code BslDerivedStateComputer.installProxiesForBlock} → {@code BslLazyUriEncoder}
     * → {@code EcoreUtil.resolve} → {@code StackOverflowError} (замер 12.09.2026 11:22).
     */
    private final java.util.LinkedHashMap<String, CachedProposals> ctorCatalogByEnv =
        new java.util.LinkedHashMap<>(8, 0.75f, true)
        {
            private static final long serialVersionUID = 1L;

            @Override
            protected boolean removeEldestEntry(
                java.util.Map.Entry<String, CachedProposals> eldest)
            {
                return size() > 8;
            }
        };

    /**
     * Список вместе с записями {@code DataEvent}, которые создал считавший его расчёт.
     *
     * <p>Записи хранить обязательно: по ним EDT при вставке поднимает LinkedMode (каретка
     * между скобок у {@code Метод()}). Расчёт создаёт их побочно, поэтому список, отданный
     * из кэша без расчёта, оставляет карту пустой — ключ по вставленному тексту не
     * находится, и каретка встаёт в конец.
     */
    private record CachedProposals(ICompletionProposal[] list,
                                   java.util.Map<Object, Object> dataEvents, long revision)
    {}

    // Полный каталог принадлежит набору окружений, а не поколению AST.

    private CachedProposals ctorCatalogGet(String key)
    {
        if (key == null)
            return null;
        CachedProposals cached = ctorCatalogByEnv.get(key);
        if (cached != null && cached.revision() != ctorCatalogRevision(key))
        {
            ctorCatalogByEnv.remove(key);
            cached = null;
        }
        return cached;
    }

    private static long ctorCatalogRevision(String key)
    {
        int separator = key != null ? key.indexOf('|') : -1;
        return separator >= 0 ? BslTypeCatalog.revision(key.substring(0, separator)) : Long.MIN_VALUE;
    }

    /**
     * Переносит позиции замены кэшированных предложений на набранное сейчас слово.
     *
     * <p>Предложение EDT несёт смещения того места, где посчитано. Из кэша оно приходит в
     * другое место, и штатная вставка получает недопустимый диапазон. Дальше Xtext в
     * {@code ConfigurableCompletionProposal.apply} ловит {@code BadLocationException} и
     * откатывает документ целиком через {@code IDocument.set} — на модуле 1.4 МБ это
     * разворот всех свёрток и перерисовка всего текста: дамп 12.09.2026 11:33, UI-поток
     * 106 с процессорного времени внутри {@code ProjectionAnnotationModel.expandAll}.
     */
    private static void rebaseProposalsToWord(IDocument document, int caret,
                                              ICompletionProposal[] list)
    {
        if (document == null || caret < 0 || list == null || list.length == 0)
            return;
        if (caret > document.getLength())
            return;
        String prefix = computeIdentifierFilter(document, caret);
        int identStart = caret - (prefix == null ? 0 : prefix.length());
        if (identStart < 0)
            return;
        int length = caret - identStart;
        int rebased = 0;
        for (ICompletionProposal proposal : list)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (!(raw instanceof org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal cp))
                continue;
            try
            {
                if (cp.getReplacementOffset() == identStart && cp.getReplacementLength() == length)
                    continue;
                cp.setReplacementOffset(identStart);
                cp.setReplacementLength(length);
                rebased++;
            }
            catch (Exception | StackOverflowError e)
            {
                uiBlockLogThrowable("ctorCatalog.rebase.err", e); //$NON-NLS-1$
                return;
            }
        }
        if (rebased > 0)
        {
            uiBlockLog("ctorCatalog.rebase", "n=" + rebased //$NON-NLS-1$ //$NON-NLS-2$
                + " offset=" + identStart + " length=" + length); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private void ctorCatalogPut(String key, ICompletionProposal[] list,
                                java.util.Map<Object, Object> dataEvents)
    {
        if (key == null || list == null || list.length == 0)
            return;
        if (!looksLikeConstructorTypeList(list))
        {
            uiBlockLog("ctorCatalog.reject", "n=" + list.length + " key=" + key); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        CachedProposals saved = ctorCatalogByEnv.get(key);
        // Полнее — значит правильнее: усечённый ответ (разбор не догнал текст) не должен
        // вытеснять уже посчитанный полный список.
        long revision = ctorCatalogRevision(key);
        if (saved != null && saved.revision() == revision && saved.list().length >= list.length)
            return;
        ctorCatalogByEnv.put(key, new CachedProposals(list,
            dataEvents == null ? java.util.Collections.emptyMap()
                : new java.util.LinkedHashMap<>(dataEvents), revision));
    }

    /**
     * Диапазоны текста с эффективным набором контекстов компиляции — снимок, собранный
     * из уведомления EDT о модели.
     *
     * <p>Своего чтения ресурса тут нет и быть не может: чтение рядом с расчётом
     * автодополнения — второй захват того же {@code ReentrantReadWriteLock}, и EDT
     * зависает (замер 12.09.2026 10:59). Снимок строится в {@code modelChanged}, где
     * замок уже держит сама EDT, а поиск по позиции идёт по массивам без блокировок.
     */
    private static final class EnvRanges
    {
        private final int[] starts;
        private final int[] ends;
        private final String[] keys;

        EnvRanges(int[] starts, int[] ends, String[] keys)
        {
            this.starts = starts;
            this.ends = ends;
            this.keys = keys;
        }

        /** Самый узкий диапазон, накрывающий позицию (метод), иначе модуль. */
        String keyAt(int offset)
        {
            String best = null;
            int bestLen = Integer.MAX_VALUE;
            for (int i = 0; i < starts.length; i++)
            {
                if (offset < starts[i] || offset > ends[i])
                    continue;
                int len = ends[i] - starts[i];
                if (len < bestLen)
                {
                    bestLen = len;
                    best = keys[i];
                }
            }
            return best;
        }
    }

    /**
     * Слушатель модели EDT: после каждого разбора пересобирает {@link EnvRanges}.
     * Ставится один раз на документ.
     */
    private void ensureEnvRangesListener(ITextViewer viewer)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (!(doc instanceof IXtextDocument xdoc) || doc == envRangesDoc)
            return;
        if (envRangesDoc instanceof IXtextDocument old && envRangesListener != null)
            old.removeModelListener(envRangesListener);
        envRangesListener = resource -> rebuildEnvRanges(resource);
        envRangesDoc = doc;
        xdoc.addModelListener(envRangesListener);
        uiBlockLog("envRanges.install", "doc=" + System.identityHashCode(doc)); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Вызывается EDT после разбора, с её замком. Только чтение уже готовых значений:
     * {@code environments()} у метода — это сумма контекстов модуля, директивы компиляции
     * и {@code #Если}, которую EDT сама сложила в {@code BslUtil.installModuleEnvironments}.
     */
    private void rebuildEnvRanges(org.eclipse.xtext.resource.XtextResource resource)
    {
        try
        {
            if (resource == null || resource.getContents().isEmpty())
                return;
            EObject root = resource.getContents().get(0);
            if (!(root instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                return;
            String project = resource.getURI() != null && resource.getURI().segmentCount() > 1
                ? resource.getURI().segment(1) : ""; //$NON-NLS-1$
            java.util.List<int[]> bounds = new java.util.ArrayList<>();
            java.util.List<String> keys = new java.util.ArrayList<>();
            addEnvRange(bounds, keys, project, module);
            for (com._1c.g5.v8.dt.bsl.model.Method method : module.allMethods())
                addEnvRange(bounds, keys, project, method);
            int n = bounds.size();
            int[] starts = new int[n];
            int[] ends = new int[n];
            for (int i = 0; i < n; i++)
            {
                starts[i] = bounds.get(i)[0];
                ends[i] = bounds.get(i)[1];
            }
            envRanges = new EnvRanges(starts, ends, keys.toArray(new String[0]));
        }
        catch (Exception | LinkageError e)
        {
            uiBlockLogThrowable("envRanges.build.err", e); //$NON-NLS-1$
        }
    }


    private static void addEnvRange(java.util.List<int[]> bounds, java.util.List<String> keys,
                                    String project, EObject element)
    {
        if (!(element instanceof com._1c.g5.v8.dt.mcore.Environmental environmental))
            return;
        com._1c.g5.v8.dt.mcore.util.Environments environments = environmental.environments();
        if (environments == null)
            return;
        org.eclipse.xtext.nodemodel.INode node =
            org.eclipse.xtext.nodemodel.util.NodeModelUtils.findActualNodeFor(element);
        if (node == null)
            return;
        java.util.List<String> names = new java.util.ArrayList<>();
        for (Object environment : environments.toArray())
            names.add(String.valueOf(environment));
        java.util.Collections.sort(names);
        bounds.add(new int[] {node.getOffset(), node.getOffset() + node.getLength()});
        keys.add(project + "|" + String.join(",", names)); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Эффективный набор контекстов компиляции для позиции — по снимку, без блокировок. */
    private String ctorCatalogContextKey(int offset)
    {
        EnvRanges ranges = envRanges;
        return ranges == null || offset < 0 ? null : ranges.keyAt(offset);
    }

    /**
     * Запоминает каталог типов после «Новый» вместе с префиксом, на котором его посчитали.
     *
     * <p>Список от EDT — это <b>срез по набранному префиксу</b>, а не полный перечень типов.
     * Пока каталог хранился с пустым префиксом («тот же каталог на любую букву»), срез на
     * «с» отдавался слову «табли»: в списке было 143 типа, все с буквой «с» внутри, и не
     * было «ТаблицаЗначений» (замер 12.09.2026 10:42, {@code in=304 … NoLinkModel:143}).
     *
     * <p>Сравнение «шире/уже» имеет смысл только для одного и того же слова: срез по более
     * длинному префиксу того же слова не затирает более широкий.
     */
    private void rememberCtorTypeCatalog(IDocument document, int offset,
                                         ICompletionProposal[] result)
    {
        rememberCtorTypeCatalog(document, offset, result, null);
    }

    /**
     * @param envKey набор контекстов компиляции, для которого посчитан полный список;
     *     {@code null} — набор неизвестен, каталог остаётся срезом по своему префиксу
     */
    private void rememberCtorTypeCatalog(IDocument document, int offset,
                                         ICompletionProposal[] result, String envKey)
    {
        if (result == null || result.length == 0 || document == null || offset < 0)
            return;
        if (!isAfterNewKeyword(document, offset))
            return;
        int newTypes = countNoLinkModelProposals(result);
        if (newTypes <= 0 || !looksLikeConstructorTypeList(result))
            return;
        String newPrefix = envKey != null ? "" : computeIdentifierFilter(document, offset); //$NON-NLS-1$
        if (newPrefix == null)
            newPrefix = ""; //$NON-NLS-1$
        String savedPrefix = ctorTypeCatalogPrefix == null ? "" : ctorTypeCatalogPrefix; //$NON-NLS-1$
        int savedTypes = countNoLinkModelProposals(ctorTypeCatalog);
        boolean sameWord = savedTypes > 0
            && newPrefix.regionMatches(true, 0, savedPrefix, 0, savedPrefix.length());
        if (sameWord && savedPrefix.length() <= newPrefix.length())
        {
            if (newTypes < savedTypes)
            {
                uiBlockLog("ctorCatalog.keepBroader", "savedTypes=" + savedTypes //$NON-NLS-1$ //$NON-NLS-2$
                    + " newTypes=" + newTypes + " n=" + ctorTypeCatalog.length //$NON-NLS-1$ //$NON-NLS-2$
                    + " saved=\"" + savedPrefix + "\" new=\"" + newPrefix + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                return;
            }
            if (newTypes == savedTypes && result.length < ctorTypeCatalog.length)
            {
                uiBlockLog("ctorCatalog.keepBroader", "savedN=" + ctorTypeCatalog.length //$NON-NLS-1$ //$NON-NLS-2$
                    + " newN=" + result.length //$NON-NLS-1$
                    + " saved=\"" + savedPrefix + "\" new=\"" + newPrefix + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                return;
            }
        }
        ctorTypeCatalog = unwrapProposals(result);
        ctorTypeCatalogPrefix = newPrefix;
        ctorTypeCatalogEnvKey = envKey;
        ctorTypeCatalogRevision = ctorCatalogRevision(envKey);
        ctorTypeCatalogAnchor = computeFullListContextKey(document, offset);
        fullListComplete = true;
        uiBlockLog("ctorCatalog.remember", "n=" + ctorTypeCatalog.length //$NON-NLS-1$ //$NON-NLS-2$
            + " types=" + newTypes + " prefix=\"" + newPrefix + "\"" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " anchor=" + ctorTypeCatalogAnchor); //$NON-NLS-1$
    }

    /**
     * Возвращает каталог типов в {@link #fullListCache} после закрытия попапа.
     *
     * @return {@code true}, если кэш снова годится для текущей каретки
     */
    private boolean restoreCtorTypeCatalog(IDocument document, int offset)
    {
        if (restoringCtorCatalog)
            return isCacheValidForCaret(document, offset)
                && countNoLinkModelProposals(fullListCache) > 0;
        if (document == null || offset < 0)
            return false;
        if (!isAfterNewKeyword(document, offset))
            return false;
        // Полный список для этого набора контекстов компиляции мог посчитать другой метод
        // этого же редактора: состав типов зависит от набора, а не от места.
        String liveEnvKey = ctorCatalogContextKey(offset);
        if (liveEnvKey != null)
        {
            CachedProposals shared = ctorCatalogGet(liveEnvKey);
            // Сессия EDT могла очистить карту вставки при закрытии предыдущего окна.
            // Возвращать записи надо при каждом использовании каталога, а не только
            // когда список впервые принят из общего кэша.
            if (shared != null && !shared.dataEvents().isEmpty())
                BslDataEventGuard.mergeIntoReal(document, shared.dataEvents());
            if (shared != null && shared.list().length > 0
                && (!liveEnvKey.equals(ctorTypeCatalogEnvKey)
                    || ctorTypeCatalog.length < shared.list().length))
            {
                ctorTypeCatalog = shared.list();
                ctorTypeCatalogPrefix = ""; //$NON-NLS-1$
                ctorTypeCatalogEnvKey = liveEnvKey;
                ctorTypeCatalogRevision = shared.revision();
                ctorTypeCatalogAnchor = computeFullListContextKey(document, offset);
                uiBlockLog("ctorCatalog.shared", "key=" + liveEnvKey //$NON-NLS-1$ //$NON-NLS-2$
                    + " n=" + shared.list().length //$NON-NLS-1$
                    + " events=" + shared.dataEvents().size()); //$NON-NLS-1$
            }
        }
        if (ctorTypeCatalog.length == 0)
            return false;
        if (ctorTypeCatalogEnvKey != null
            && ctorTypeCatalogRevision != ctorCatalogRevision(ctorTypeCatalogEnvKey))
        {
            ctorTypeCatalog = EMPTY;
            ctorTypeCatalogEnvKey = null;
            if (countNoLinkModelProposals(fullListCache) > 0)
            {
                assignFullListCache(EMPTY);
                fullListReady = false;
                fullListComplete = false;
            }
            return false;
        }
        if (ctorTypeCatalogEnvKey != null && liveEnvKey != null
            && !ctorTypeCatalogEnvKey.equals(liveEnvKey))
        {
            return false;
        }
        String prefix = computeIdentifierFilter(document, offset);
        if (prefix == null)
            prefix = ""; //$NON-NLS-1$
        String saved = ctorTypeCatalogPrefix == null ? "" : ctorTypeCatalogPrefix; //$NON-NLS-1$
        // Набор контекстов известен — каталог годится любому месту с тем же набором.
        // Неизвестен (модель ещё не разобрана) — только своему месту: в другом методе
        // может быть другая директива компиляции и другой состав типов.
        if (ctorTypeCatalogEnvKey == null || !ctorTypeCatalogEnvKey.equals(liveEnvKey))
        {
            int liveAnchor = computeFullListContextKey(document, offset);
            if (ctorTypeCatalogAnchor != liveAnchor)
            {
                uiBlockLog("ctorCatalog.skip", "why=otherPlace saved=" + ctorTypeCatalogAnchor //$NON-NLS-1$ //$NON-NLS-2$
                    + " live=" + liveAnchor + " env=" + ctorTypeCatalogEnvKey //$NON-NLS-1$ //$NON-NLS-2$
                    + " liveEnv=" + liveEnvKey); //$NON-NLS-1$
                return false;
            }
        }
        // Каталог — срез EDT по тому префиксу, на котором его посчитали. Он годится только
        // слову, которое с этого префикса начинается. Пустой префикс у каталога — полный
        // список, годится всем. Слову «табли» каталог на «с» отдавал 143 типа без
        // «ТаблицаЗначений» (замер 12.09.2026 10:42).
        if (!saved.isEmpty() && !prefix.regionMatches(true, 0, saved, 0, saved.length()))
        {
            uiBlockLog("ctorCatalog.skip", "why=otherWord saved=\"" + saved //$NON-NLS-1$ //$NON-NLS-2$
                + "\" prefix=\"" + prefix + "\""); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
        if (isCacheValidForCaret(document, offset) && countNoLinkModelProposals(fullListCache) > 0)
            return true;
        restoringCtorCatalog = true;
        try
        {
            int key = computeFullListContextKey(document, offset);
            fullListContextKey = key;
            fullListReady = true;
            fullListComplete = true;
            // Каталог пришёл из другого места — позиции замены переносим на это слово.
            rebaseProposalsToWord(document, offset, ctorTypeCatalog);
            assignFullListCache(ctorTypeCatalog);
            fullListCachePrefix = saved;
            uiBlockLog("ctorCatalog.restore", "n=" + ctorTypeCatalog.length //$NON-NLS-1$ //$NON-NLS-2$
                + " saved=\"" + saved + "\" prefix=\"" + prefix + "\" key=" + key); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return true;
        }
        finally
        {
            restoringCtorCatalog = false;
        }
    }

    /** Запасной отбор каталога типов, если smart-фильтр обнулил список (лог 10:19:02 n=0). */
    private static ICompletionProposal[] prefixFilterCtorCatalog(ICompletionProposal[] raw,
                                                                 String prefix)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;
        if (prefix == null || prefix.isEmpty())
            return unwrapProposals(raw);
        List<ICompletionProposal> kept = new ArrayList<>(raw.length);
        for (ICompletionProposal p : raw)
        {
            try
            {
                ICompletionProposal rawP = unwrapProposal(p);
                String name = filterMatchName(rawP);
                if (name != null && name.regionMatches(true, 0, prefix, 0, prefix.length()))
                    kept.add(rawP);
            }
            catch (RuntimeException ignored)
            {
            }
        }
        if (kept.isEmpty())
            return EMPTY;
        return kept.toArray(new ICompletionProposal[kept.size()]);
    }

    private static int resolveDelegateProbeOffset(ITextViewer viewer, int invocationOffset,
                                                  int caret)
    {
        int at = caret >= 0 ? caret : invocationOffset;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        // «&На…»: зонд на начале слова — общий словарь, не директивы (см. stockProbeOffsets).
        if (isAmpersandAnnotationFilter(doc, at))
            return at;
        // Ctrl+Space: зонд в начале идентификатора. Зонд на каретке (последняя буква)
        // даёт префикс-срез EDT (лог 12.09.2026 13:44: n=122 → filterAndSort n=2
        // «Окр,РежимОкругления» при Окр|()). Фон словаря уже так делает.
        if (ManualInvocationDetect.isActive() && doc != null && at >= 0
            && ReceiverTypeLabel.findMemberAccessDot(doc, at) < 0)
        {
            if (isAfterNewKeyword(doc, at))
                return ctorTypeProbeOffset(doc, at);
            int wordStart = computeIdentifierWordStart(doc, at);
            if (wordStart >= 0)
                return wordStart;
        }
        if (caret >= 0)
            return caret;
        if (viewer != null && invocationOffset >= 0)
        {
            if (doc != null && invocationOffset <= doc.getLength())
                return invocationOffset;
        }
        return invocationOffset;
    }

    /** Сбрасывает таймер при каждом символе; {@link #loadFullList} — только после паузы. */
    void rescheduleIdleFullListLoad(ITextViewer viewer, boolean forceDelegateReadOnly)
    {
        if (viewer == null || fullListComplete)
            return;
        if (!SmartFilterTracker.getCurrentFilter().isEmpty())
        {
            cancelIdleFullListLoad();
            return;
        }
        org.eclipse.swt.widgets.Control widget = viewer.getTextWidget()
            instanceof org.eclipse.swt.widgets.Control
            ? (org.eclipse.swt.widgets.Control) viewer.getTextWidget()
            : null;
        if (widget == null || widget.isDisposed())
            return;
        org.eclipse.swt.widgets.Display display = widget.getDisplay();
        if (display == null || display.isDisposed())
            return;

        pendingIdleLoadReadOnly = forceDelegateReadOnly;
        if (pendingIdleLoadTask != null)
            display.timerExec(-1, pendingIdleLoadTask);

        final int contextKey = fullListContextKey;
        final boolean readOnly = forceDelegateReadOnly;
        pendingIdleLoadTask = () -> {
            pendingIdleLoadTask = null;
            if (widget.isDisposed() || fullListComplete || contextKey != fullListContextKey)
                return;
            if (!SmartFilterTracker.getCurrentFilter().isEmpty())
            {
                scheduleAsyncDelegateLoad(viewer);
                return;
            }
            scheduleAsyncDelegateLoad(viewer);
        };
        display.timerExec(IDLE_FULL_LIST_MS, pendingIdleLoadTask);
    }

    private void cancelIdleFullListLoad()
    {
        if (pendingIdleLoadTask == null)
            return;
        SourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
        if (viewer != null && viewer.getTextWidget() instanceof org.eclipse.swt.widgets.Control)
        {
            org.eclipse.swt.widgets.Control widget = (org.eclipse.swt.widgets.Control) viewer.getTextWidget();
            if (!widget.isDisposed())
                widget.getDisplay().timerExec(-1, pendingIdleLoadTask);
        }
        pendingIdleLoadTask = null;
    }

    // ---- Точка вызова алгоритма для popup.validate / isValidFor ----------------

    private static final ThreadLocal<SmartCodeMatcher> VALIDATE_MATCHER = new ThreadLocal<>();
    private static final ThreadLocal<String> VALIDATE_FILTER = new ThreadLocal<>();

    /**
     * Выделение фрагмента в режиме IR-only (ручной Ctrl+Space при подключённом ИР):
     * префикс фильтрации принудительно пустой — показываем полный список слов ИР,
     * не сужая его по тексту выделения. Список EDT уже исключён через
     * {@link #irOnlyManualMode} (см. {@code ContentAssistSessionReloader.beginManualDualAssist}).
     */

    /** Выделение фрагмента + подключённый ИР + replaceListFilters (см. {@code ContentAssistSessionReloader#isSelectionIrOnlyContext}). */
    private static boolean selectionIrOnlyActive()
    {
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
        return reloader != null && reloader.isSelectionIrOnlyContext();
    }

    private static boolean selectionForcesIrOnlyFullList()
    {
        // Без выделения этот режим невозможен. Проверяем до поиска проекта/сессии ИР:
        // JFace вызывает validate для каждого предложения одного и того же списка.
        SourceViewer sv = ContentAssistSessionReloader.getActiveViewer();
        if (sv == null)
            return false;
        org.eclipse.swt.graphics.Point sel = sv.getSelectedRange();
        if (sel == null || sel.y <= 0)
            return false;
        SmartContentAssistProcessor proc = ContentAssistSessionReloader.getActiveProcessor();
        return (proc != null && proc.isIrOnlyManualMode()) || selectionIrOnlyActive();
    }

    static boolean proposalMatchesFilter(ICompletionProposal proposal, IDocument document,
                                         int offset, DocumentEvent event)
    {
        if (hasTextSelection(ContentAssistSessionReloader.getActiveViewer()))
            return unwrapProposal(proposal) instanceof BslAddedWordProposal;
        if (selectionForcesIrOnlyFullList())
            return true;
if (!SmartAssistFilterState.isSmartFilterEnabled())
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (raw instanceof TextNameProposals.NameProposal
                || isCommentAssistContext(document, resolveFilterCaret(document, offset, event)))
                return true;
            if (raw instanceof IrCompletionProposal ir)
                return matchesIrStockPrefixFilter(ir, document, offset, event);
            return matchesStockDelegateFilter(proposal, document, offset, event);
        }
        if (isMemberAccessContextChange(document, event))
            return true;
        int caret = resolveFilterCaret(document, offset, event);
        String filter = computeIdentifierFilter(document, caret);
        if (filter.isEmpty())
        {
            if (ReceiverTypeLabel.findMemberAccessDot(document, caret) >= 0
                && computeIdentifierFilter(document, caret).isEmpty())
                return true;
            String tracked = SmartFilterTracker.getCurrentFilter();
            if (!tracked.isEmpty())
                filter = tracked;
            else
                return true;
        }
        SmartCodeMatcher matcher = VALIDATE_MATCHER.get();
        if (matcher == null || !filter.equals(VALIDATE_FILTER.get()))
        {
            matcher = new SmartCodeMatcher(filter);
            VALIDATE_MATCHER.set(matcher);
            VALIDATE_FILTER.set(filter);
        }
        boolean ok = computeScore(matcher, proposal) > 0;
        return ok;
    }

    static void clearValidateMatcherCache()
    {
        VALIDATE_MATCHER.remove();
        VALIDATE_FILTER.remove();
    }

    /** Точка в документе или смена контекста — не сужать старый список через validate. */
    private static boolean isMemberAccessContextChange(IDocument document, DocumentEvent event)
    {
        if (document == null)
            return false;
        if (event != null && event.getText() != null && event.getText().indexOf('.') >= 0)
            return true;
        int caret = resolveFilterCaret(document, 0, event);
        return ReceiverTypeLabel.findMemberAccessDot(document, caret) >= 0
            && computeIdentifierFilter(document, caret).isEmpty();
    }

    // ---- Кэш полного списка ---------------------------------------------------

    /**
     * После точки (новый контекст свойств) — сброс кэша и перезапрос полного списка у delegate.
     */
    private void ensureFullListForContext(ITextViewer viewer, IDocument doc, int caret)
    {
        ensureFullListForContext(viewer, doc, caret, isPopupVisible());
    }

    private void ensureFullListForContext(ITextViewer viewer, IDocument doc, int caret,
                                          boolean allowSyncMemberCapture)
    {
        dropMemberCachesOnOtherModuleChange(doc);
        ensureFullListForContextImpl(viewer, doc, caret, allowSyncMemberCapture);

    }

    private void ensureFullListForContextImpl(ITextViewer viewer, IDocument doc, int caret,
                                              boolean allowSyncMemberCapture)
    {
        int contextKey = computeFullListContextKey(doc, caret);
        String receiver = memberAccessReceiver(doc, caret);
        int previousKey = fullListContextKey;
        if (contextKey != previousKey || !receiver.equals(fullListContextReceiver))
        {
            // invalidateCache (пустая сессия после отложенного списка) ставит ключ в
            // MIN_VALUE. Следующая буква того же слова выглядит как «смена контекста» —
            // cancel Job + memberStockContextGen++ выбрасывали уже посчитанные 327 слов
            // (лог 16:10: пять SCAP word list, publish не было, окно не открылось).
            boolean keepWord = wordListBackgroundJob != null
                && wordListBackgroundKey == contextKey;
            boolean keepMember = contextKey >= 0
                && (isMemberStockBackgroundInFlight(contextKey)
                    || hasMemberListForDot(contextKey)
                    || (backgroundStock != null && backgroundStock.dot() == contextKey));
            boolean keepInFlight = previousKey == Integer.MIN_VALUE
                && contextKey != Integer.MIN_VALUE
                && (keepWord || keepMember);
            // kickDoc уже запустил member stock, ключ ещё словарный. gen++ отменял Job.
            boolean keepWordToMember = previousKey < 0 && previousKey != Integer.MIN_VALUE
                && keepMember;
            fullListContextKey = contextKey;
            fullListContextReceiver = receiver;
            if (keepWordToMember)
            {
                if (hasMemberListForDot(contextKey))
                    assignFullListCache(memberStockFullList);
                else
                    assignFullListCache(EMPTY);
            }
            if (keepInFlight || keepWordToMember)
            {
                uiBlockLog("contextRestore.keepBg", "key=" + contextKey //$NON-NLS-1$ //$NON-NLS-2$
                    + " prev=" + previousKey + " wordToMember=" + keepWordToMember); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            fullListReady = false;
            fullListComplete = false;
            terminalEmptyMemberAccess = false;
            cachedNonObjectDot = -1;
            nonObjectCheckedDot = -1;
            lastNonObjectResult = false;
            if (isStringLiteralAssistContext(doc, caret))
                rebindIrSnapshotContext();
            assignFullListCache(EMPTY);
            lastStableEmptyList = EMPTY;
            lastStableDelegateList = EMPTY;
            lastTrackedFilter = ""; //$NON-NLS-1$
            memberAccessReloadSeq++;
            memberAccessReloadScheduledSeq = -1;
            memberStockCaptureGen++;
            memberStockContextGen++;
            memberStockWaitFailedDot = -1;
            wordListEmptyRestartKey = Integer.MIN_VALUE;
            wordListEmptyRestarts = 0;
            // wordListFailedKey / wordListOpenedKey здесь НЕ сбрасываем. Они привязаны к
            // ключу контекста и обесцениваются сами, а этот блок выполняется в том числе
            // вхолостую: invalidateCache в начале каждой сессии ставит fullListContextKey в
            // MIN_VALUE, и следующий расчёт видит «смену контекста» с тем же самым ключом.
            // Сброс защиты здесь давал 84 витка publish → открытие окна → пустой расчёт →
            // фон → publish, с писком на каждом витке (замер 05.09.2026).
            if (wordListBackgroundJob != null)
            {
                wordListBackgroundJob.cancel();
                wordListBackgroundKey = Integer.MIN_VALUE;
            }
            boolean keepMemberStock = previousKey >= 0 && contextKey < 0
                && (hasMemberListForDot(previousKey)
                    || (backgroundStock != null && backgroundStock.dot() == previousKey));
            if (!keepMemberStock)
                resetMemberStockFullList();
            else
                uiBlockLog("contextChange.keepMemberStock", "dot=" + previousKey //$NON-NLS-1$ //$NON-NLS-2$
                    + " n=" + memberStockFullList.length); //$NON-NLS-1$
            cancelIdleFullListLoad();
            cancelAsyncDelegateLoad();
            clearDelegateSyncProbe();
            ContentAssistDebug.log("fullList context change key=" + contextKey //$NON-NLS-1$
                + " caret=" + caret); //$NON-NLS-1$
            activeMemberAccessDot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
            // В строковом литерале «.» — не member-access: иначе scheduleMemberStockCapture
            // (readOnly + computeCompletionProposals) занимает UI ~2 с и блокирует IR callback.
            if (isStringLiteralAssistContext(doc, caret))
                return;
            int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
            if (dot >= 0)
            {
                if (tryTerminalNonObjectMemberAccess(viewer, doc, caret) != null)
                    return;
                if (viewer != null)
                {
                    if (allowSyncMemberCapture)
                    {
                        // При открытом окне список членов захватывается прямо на UI — фон тут
                        // не задействован вовсе.
                        captureMemberStockAtDot(viewer, dot);
                    }
                    else
                        scheduleMemberStockCapture(viewer, dot);
                }
            }
            scheduleAsyncDelegateLoad(viewer);
            return;
        }
        if (doc != null && caret >= 0 && !terminalEmptyMemberAccess)
            tryTerminalNonObjectMemberAccess(viewer, doc, caret);
    }

    static String memberAccessReceiver(IDocument doc, int caret)
    {
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot < 0)
            return ""; //$NON-NLS-1$
        String text = ReceiverTypeLabel.readReceiverExpressionText(doc, dot);
        return text != null ? text : ""; //$NON-NLS-1$
    }

    static int computeFullListContextKey(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return Integer.MIN_VALUE;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot >= 0)
            return dot;
        // Якорь = начало вводимого идентификатора; не меняется при наборе префикса
        int anchor = caret;
        String filter = computeIdentifierFilter(doc, caret);
        if (!filter.isEmpty())
            anchor = Math.max(0, caret - filter.length());
        return -(anchor + 1);
    }

    /**
     * При снятии smart-фильтра delegate перезапрашиваем только если кэш пустой
     * или подозрительно мал; иначе {@link #buildUnfilteredList} по уже загруженному кэшу.
     */
    private boolean shouldReloadDelegateOnUnfiltered()
    {
        if (terminalEmptyMemberAccess)
            return false;
        if (!fullListReady || fullListCache.length == 0)
            return true;
        return fullListCache.length < MIN_STABLE_MEMBER_CACHE;
    }

    private void loadFullList(ITextViewer viewer)
    {
        loadFullList(viewer, false);
    }

    private void loadFullList(ITextViewer viewer, boolean forceDelegateReadOnly)
    {
        long loadStarted = System.currentTimeMillis();
        int caret = resolveWidgetCaret(viewer);
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        int contextKey = computeFullListContextKey(doc, caret);
        if (contextKey != fullListContextKey)
            return;

        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        // #region agent log
        uiBlockLog("loadFullList.enter", "caret=" + caret + " dot=" + dot //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " forceRO=" + forceDelegateReadOnly //$NON-NLS-1$
            + " around=\"" + uiBlockAround(doc, caret) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
            + " caller=" + uiBlockCaller()); //$NON-NLS-1$
        // #endregion
        ICompletionProposal[] raw = loadDelegateProposals(viewer, doc, caret, dot, assistant,
            forceDelegateReadOnly);
        if (dot >= 0)
            raw = preferMemberFullList(viewer, dot, raw);
        if (raw == null || raw.length == 0)
        {
            if (tryTerminalNonObjectMemberAccess(viewer, doc, caret) != null)
                return;
            ContentAssistDebug.log("loadFullList EMPTY dot=" + dot + " caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
                + (forceDelegateReadOnly ? " readOnly" : "")); //$NON-NLS-1$ //$NON-NLS-2$
            fullListReady = false;
            if (dot >= 0 && shouldScheduleMemberReload(dot))
                scheduleMemberAccessReload(viewer, dot);
            // #region agent log
            uiBlockLog("loadFullList.empty", "ms=" + (System.currentTimeMillis() - loadStarted) //$NON-NLS-1$ //$NON-NLS-2$
                + " caret=" + caret + " dot=" + dot); //$NON-NLS-1$ //$NON-NLS-2$
            // #endregion
            return;
        }
        if (computeFullListContextKey(doc, caret) != fullListContextKey)
            return;
        assignFullListCache(unwrapProposals(raw));
        fullListReady = true;
        fullListComplete = true;
        rememberCtorTypeCatalog(doc, caret, raw);
        ContentAssistDebug.log("loadFullList count=" + fullListCache.length //$NON-NLS-1$
            + " dot=" + dot + " caret=" + caret //$NON-NLS-1$ //$NON-NLS-2$
            + (forceDelegateReadOnly ? " readOnly" : "") + " complete"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        // #region agent log
        uiBlockLog("loadFullList.done", "ms=" + (System.currentTimeMillis() - loadStarted) //$NON-NLS-1$ //$NON-NLS-2$
            + " n=" + fullListCache.length + " caret=" + caret + " dot=" + dot); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        // #endregion
if (dot >= 0 && fullListCache.length < MIN_STABLE_MEMBER_CACHE
            && shouldScheduleMemberReload(dot))
            scheduleMemberAccessReload(viewer, dot);
    }

    /**
     * Загрузка member-access: быстрый probe без {@code readOnly} (не блокируем UI).
     * Догрузка — {@link #scheduleMemberAccessReload} на EDT, тоже без readOnly.
     */
    private ICompletionProposal[] loadDelegateProposals(ITextViewer viewer, IDocument doc,
                                                        int caret, int dot,
                                                        ContentAssistant assistant,
                                                        boolean forceDelegateReadOnly)
    {
        if (dot >= 0)
        {
            int[] offsets = memberAccessProbeOffsets(caret, dot, assistant, doc);
            if (forceDelegateReadOnly || !SmartAssistFilterState.isSmartFilterEnabled())
                return requestDelegateProposals(viewer, doc, caret, dot, assistant, offsets);
            return probeDelegateAtOffsets(viewer, offsets, dot);
        }
        int[] offsets = completionProbeOffsets(assistant, caret, dot, doc);
        if (forceDelegateReadOnly || !SmartAssistFilterState.isSmartFilterEnabled())
            return probeDelegateAtOffsets(viewer, offsets, dot);
        return requestDelegateProposals(viewer, doc, caret, dot, assistant, offsets);
    }

    private ICompletionProposal[] requestDelegateProposals(ITextViewer viewer, IDocument doc,
                                                          int caret, int dot,
                                                          ContentAssistant assistant)
    {
        int[] offsets = completionProbeOffsets(assistant, caret, dot, doc);
        return requestDelegateProposals(viewer, doc, caret, dot, assistant, offsets);
    }

    private ICompletionProposal[] requestDelegateProposals(ITextViewer viewer, IDocument doc,
                                                          int caret, int dot,
                                                          ContentAssistant assistant,
                                                          int[] offsets)
    {
        if (doc instanceof IXtextDocument)
        {
            try
            {
                return ((IXtextDocument) doc).readOnly(new IUnitOfWork<ICompletionProposal[], XtextResource>() {
                    @Override
                    public ICompletionProposal[] exec(XtextResource state) throws Exception
                    {
                        return probeDelegateAtOffsets(viewer, offsets, dot);
                    }
                });
            }
            catch (Exception e)
            {
                ContentAssistDebug.log("loadFullList readOnly ERROR: " + e.getMessage()); //$NON-NLS-1$
            }
        }
        return probeDelegateAtOffsets(viewer, offsets, dot);
    }

    private ICompletionProposal[] probeDelegateAtOffsets(ITextViewer viewer, int[] offsets,
                                                         int dot)
    {
        ICompletionProposal[] outcome = EMPTY;
        {
            if (dot < 0)
            {
                ICompletionProposal[] best = EMPTY;
                for (int off : offsets)
                {
                    if (off < 0)
                        continue;
                    ICompletionProposal[] raw = probeDelegateOnce(viewer, off);
                    int count = raw != null ? raw.length : 0;
                    if (count == 0)
                        continue;
                    if (count > best.length)
                        best = raw;
                }

                return best;
            }
            ICompletionProposal[] best = EMPTY;
            for (int off : offsets)
            {
                if (off < 0)
                    continue;
                ICompletionProposal[] raw = probeDelegateOnce(viewer, off);
                int count = raw != null ? raw.length : 0;
                if (count == 0)
                    continue;
                if (count > best.length)
                    best = raw;
                if (best.length >= MIN_STABLE_MEMBER_CACHE)
                    break;
            }

            return best;
        }
    }

    /**
     * Замок вокруг штатного расчёта: двух одновременных заходов в {@code BslProposalProvider}
     * быть не должно.
     *
     * <p>{@code AbstractJavaBasedContentProposalProvider.createProposals} на входе пишет
     * {@code handledArguments = newHashSet()}, а в {@code finally} — {@code null}. Поле
     * обычное, провайдер один на язык: кто вышел первым, обнулил его у того, кто ещё считает,
     * и тот падает {@code NullPointerException} в {@code announceProcessing}. Падает любая
     * из сторон — в замере 05.09.2026 трижды фоновая и один раз <b>UI</b>
     * ({@code delegate.compute ui:true n:-1}), а упавший UI-расчёт даёт пустой список, и окно
     * автодополнения не открывается вовсе.
     *
     * <p>Замок один на все редакторы, потому что провайдер — синглтон Guice-модуля языка.
     */
    private static final java.util.concurrent.locks.ReentrantLock DELEGATE_LOCK =
        new java.util.concurrent.locks.ReentrantLock();

    /**
     * Расчёт членов ждёт замок без лимита: словарный Job cancel() уже идущий compute
     * не прерывает. tryLock(300)×3 давал null ≈ пусто и тишину после «ф.».
     */
    private static final ThreadLocal<Boolean> DELEGATE_LOCK_WAIT_BG = new ThreadLocal<>();

    /** Сколько фоновый расчёт ждёт освобождения замка, прежде чем сдаться до следующей попытки. */
    private static final long DELEGATE_LOCK_BG_WAIT_MS = 300;

    /** Шаг ожидания замка расчётом членов: между шагами проверяется, нужен ли он ещё. */
    private static final long DELEGATE_LOCK_BG_STEP_MS = 50;

    /**
     * Проверка «расчёт ещё нужен», которую спрашивают сразу после захвата замка.
     *
     * <p>Пока задание стоит в очереди за замком, контекст успевает смениться: замер
     * 12.09.2026 — словарное задание для буквы «ф» считалось 1.45 с, а точка пришла через
     * 182 мс после его старта, и расчёт членов всё это время ждал замок. Обратный случай
     * такой же: устаревшее задание, дождавшись замка, занимало его ещё на один разбор
     * большого модуля перед нужным расчётом. Устаревший расчёт замок отпускает не считая.
     */
    private static final ThreadLocal<java.util.function.BooleanSupplier> DELEGATE_STALE_CHECK =
        new ThreadLocal<>();

    /**
     * Штатный расчёт по текущей модели с удержанием догоняющего разбора EDT
     * ({@link ContentAssistSessionReloader#withModelSyncHeld}). Правило берётся раньше
     * {@link #DELEGATE_LOCK} и всегда в этом порядке: штатный показ из ворот берёт его
     * и уже под ним доходит до этого замка — обратный порядок дал бы взаимную блокировку.
     * Фон бросает ожидание идущего разбора, когда запрос устарел.
     */
    private ICompletionProposal[] probeDelegateOnce(ITextViewer viewer, int off)
    {
        boolean onUi = org.eclipse.swt.widgets.Display.getCurrent() != null;
        return ContentAssistSessionReloader.withModelSyncHeld(viewer != null ? viewer.getDocument() : null,
            onUi ? null : DELEGATE_STALE_CHECK.get(), () -> probeDelegateOnceHeld(viewer, off));
    }

    /**
     * Один вызов штатного процессора с замером: главный источник блокировки UI.
     *
     * <p>Расчёты сериализованы {@link #DELEGATE_LOCK}. UI-поток ждёт замок сколько нужно —
     * пропустить расчёт он не может, иначе список будет неполным. Фоновый поток словаря
     * ждёт ограниченно и при занятости возвращает {@code null}. Расчёт членов
     * ({@link #DELEGATE_LOCK_WAIT_BG}) ждёт замок без лимита.
     */
    private ICompletionProposal[] probeDelegateOnceHeld(ITextViewer viewer, int off)
    {
        boolean onUi = org.eclipse.swt.widgets.Display.getCurrent() != null;
        long tLock = System.nanoTime();
        boolean locked;
        try
        {
        if (onUi)
        {
            DELEGATE_LOCK.lock();
            locked = true;
        }
        else if (Boolean.TRUE.equals(DELEGATE_LOCK_WAIT_BG.get()))
        {
            // Ждём замок шагами и на каждом проверяем, нужен ли ещё этот расчёт.
            // Прервать сам compute EDT нечем (монитор туда не передаётся), но держать
            // место в очереди для ненужного расчёта — чистая потеря: в логе 12.09.2026
            // 11:39 это waitMs=651 и waitMs=1035 перед вычислением, которое затем
            // выбрасывалось.
            java.util.function.BooleanSupplier staleWhileWaiting = DELEGATE_STALE_CHECK.get();
            locked = false;
            while (!locked)
            {
                locked = DELEGATE_LOCK.tryLock(DELEGATE_LOCK_BG_STEP_MS,
                    java.util.concurrent.TimeUnit.MILLISECONDS);
                if (locked || (staleWhileWaiting != null && staleWhileWaiting.getAsBoolean()))
                    break;
            }
            if (!locked)
            {
                uiBlockLog("probeDelegateOnce", "off=" + off //$NON-NLS-1$ //$NON-NLS-2$
                    + " staleWhileWaiting waitMs=" //$NON-NLS-1$
                    + ((System.nanoTime() - tLock) / 1_000_000L));
                return null;
            }
        }
        else
        {
            locked = DELEGATE_LOCK.tryLock(DELEGATE_LOCK_BG_WAIT_MS,
                java.util.concurrent.TimeUnit.MILLISECONDS);
        }
        }
        catch (InterruptedException e)
        {
        Thread.currentThread().interrupt();
        // #region agent log
        uiBlockLog("probeDelegateOnce", "off=" + off + " interrupted"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        // #endregion
        return null;
        }
        if (!locked)
        {
        // #region agent log
        uiBlockLog("probeDelegateOnce", "off=" + off + " lockBusy waitMs=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + ((System.nanoTime() - tLock) / 1_000_000L));
        // #endregion
        return null;
        }
        long waitMs = (System.nanoTime() - tLock) / 1_000_000L;
        java.util.function.BooleanSupplier staleCheck = DELEGATE_STALE_CHECK.get();
        if (staleCheck != null && staleCheck.getAsBoolean())
        {
        DELEGATE_LOCK.unlock();
        uiBlockLog("probeDelegateOnce", "off=" + off //$NON-NLS-1$ //$NON-NLS-2$
            + " staleAfterLock waitMs=" + waitMs); //$NON-NLS-1$
        return null;
        }
        uiBlockLog("probeDelegateOnce.lockAcquired", "off=" + off //$NON-NLS-1$ //$NON-NLS-2$
            + " waitMs=" + waitMs + " onUi=" + onUi); //$NON-NLS-1$ //$NON-NLS-2$
        long tCompute = System.nanoTime();
        ICompletionProposal[] raw = null;
        int modeBefore = delegateAssistMode();
        try
        {
        // Штатный compute всегда делает nextMode до расчёта. Без reset() после
        // прошлого вызова mode остаётся 1, nextMode даёт 2: ключевые слова
        // отключены (mode&1==0), в кэш попадают 3 шаблона вроде «~Метка».
        // После «Новый» то же на UI: режим 2 не вызывает complete*, и вместо
        // имён типов остаётся чужое значение (лог 08:52, mode=2/1, n=2).
        IDocument modeDoc = viewer != null ? viewer.getDocument() : null;
        if (!onUi || isAfterNewKeyword(modeDoc, off))
            resetDelegateAssistMode();
        KeywordProbe keywordProbe = beginKeywordProbe(viewer, off);
        boolean delegateCompleted = false;
        // Провайдер значений литерала (issue 888) отвечает только внутри этого расчёта.
        BslLiteralValues.beginAssist(Boolean.TRUE.equals(CTRL_SPACE_INVOCATION.get()));
        IDocument completionDocument = viewer != null ? viewer.getDocument() : null;
        int memberDot = !onUi ? ReceiverTypeLabel.findMemberAccessDot(completionDocument, off) : -1;
        boolean receiverOnly = memberDot >= 0
            && delegate instanceof org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor xtext
            && xtext.getContextFactory() != null;
        QueryTypesPreparation preparation = new QueryTypesPreparation(viewer, off, receiverOnly ? memberDot : -1, this);
        // В общем словаре EDT спрашивает типы сотен ещё не выбранных слов.
        // Уточнение каждого из них обходило тела почти всего модуля (471 метод,
        // 725–799 мс в логе). Здесь нужен тот же штатный словарь, что в 1.0.9.
        // Для получателя после точки первый список использует готовый результат общего расчёта.
        // Если результата ещё нет, уточнение получателя идёт после первого показа списка.
        boolean expressionTypes = !onUi && completionDocument != null
            && (memberDot >= 0 || isStringLiteralAssistContext(completionDocument, off));
        try (BslStructureInsertCommentTypes.InteractiveTypesScope ignored = expressionTypes
            ? BslStructureInsertCommentTypes.interactiveTypes(DELEGATE_STALE_CHECK.get(), receiverOnly) : null)
        {
            long nativeStarted = System.nanoTime();
            try
            {
                raw = BslNodeLookup.assistRead(() -> delegate.computeCompletionProposals(viewer, off));
            }
            finally
            {
                long finished = System.nanoTime();
                ContentAssistSessionReloader.logAssistTiming(completionDocument, "assistNativeDelegate", finished, //$NON-NLS-1$
                    "offset=" + off + " startedNs=" + nativeStarted + " elapsedNs=" + (finished - nativeStarted)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            if (memberDot >= 0)
                rememberMemberReceiverTypes(viewer, completionDocument, off);
            if (memberDot >= 0)
                raw = dropQuerySelectionFieldPlaceholder(raw);
            raw = dropTemplateTypesInLiteral(viewer, off, raw);
            FunctionReturnTypes.rememberVariableTargets(raw);
            delegateCompleted = true;
        }
        catch (NullPointerException npe)
        {
            // SWT Image / getDisplay с воркера: Xtext пишет в Error Log
            // «This is not an UI thread» и часть proposal теряется.
            uiBlockLog("probeDelegateOnce.offUiNpe", "off=" + off //$NON-NLS-1$ //$NON-NLS-2$
                + " msg=" + String.valueOf(npe.getMessage())); //$NON-NLS-1$
            raw = EMPTY;
        }
        finally
        {
            preparation.close();
            endKeywordProbe(keywordProbe);
        }
        if (delegateCompleted)
        {
            raw = TextNameProposals.merge(viewer, off, raw);
            raw = BslLiteralValues.merge(viewer, off, raw);
            raw = BslLiteralValues.mergeGuardedMembers(viewer, off, raw);
            raw = BslFormDynamicNames.mergeCompletions(viewer, off, raw);
        }
        // Ключевые слова — в каретке, из контекстов этого же опроса. После «&» грамматика
        // допускает только аннотации, и ответ EDT там окончательный. Грамматика EDT
        // (Bsl.xtext, PreprocessorLiteralName) объявляет «НаКлиенте» и «НаСервере»
        // ключевыми словами, хотя платформа их в препроцессоре не принимает, — и замена
        // ключевых слов выбрасывала эти аннотации из списка.
        if (!isAnnotationPosition(viewer, off))
            raw = mergeLiveKeywords(raw, keywordProbe);
        adjustEdtLiteralPriorities(raw);
        if (onUi && raw != null && raw.length > 0)
            wordListSeededOnUi = true;
        return raw;
        }
        finally
        {
        BslLiteralValues.endAssist();
        DELEGATE_LOCK.unlock();
        IDocument d = viewer != null ? viewer.getDocument() : null;
        long computeMs = (System.nanoTime() - tCompute) / 1_000_000L;
        // #region agent log
        uiBlockLog("probeDelegateOnce", "off=" + off //$NON-NLS-1$ //$NON-NLS-2$
            + " waitMs=" + waitMs //$NON-NLS-1$
            + " computeMs=" + computeMs //$NON-NLS-1$
            + " n=" + (raw == null ? -1 : raw.length) //$NON-NLS-1$
            + " docLen=" + (d == null ? -1 : d.getLength()) //$NON-NLS-1$
            + " around=\"" + uiBlockAround(d, off) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
            + " seeded=" + wordListSeededOnUi //$NON-NLS-1$
            + " mode=" + modeBefore + "/" + delegateAssistMode() //$NON-NLS-1$ //$NON-NLS-2$
            + " head=\"" + previewProposals(raw) + "\"" //$NON-NLS-1$ //$NON-NLS-2$
            + " popup=" + isPopupVisible() //$NON-NLS-1$
            + " caller=" + uiBlockCaller()); //$NON-NLS-1$
        // #endregion
        }

    }

    /** Шаблон платформы может прийти из базового типа даже рядом с рассчитанными колонками. */
    private static ICompletionProposal[] dropQuerySelectionFieldPlaceholder(ICompletionProposal[] proposals)
    {
        if (proposals == null)
            return null;
        List<ICompletionProposal> kept = null;
        for (int i = 0; i < proposals.length; i++)
        {
            ICompletionProposal proposal = proposals[i];
            boolean drop = unwrapProposal(proposal) instanceof ConfigurableCompletionProposal configurable
                && isQuerySelectionFieldPlaceholder(Global.getField(configurable, "additionalProposalInfo")); //$NON-NLS-1$
            if (drop && kept == null)
                kept = new ArrayList<>(Arrays.asList(proposals).subList(0, i));
            if (!drop && kept != null)
                kept.add(proposal);
        }
        return kept == null ? proposals : kept.toArray(new ICompletionProposal[0]);
    }

    private static boolean isQuerySelectionFieldPlaceholder(Object info)
    {
        if (info instanceof FeatureEntry entry)
            return isQuerySelectionFieldPlaceholder(entry.getFeature());
        if (info instanceof ProposalElement element)
            return !element.getList().isEmpty()
                && element.getList().stream().allMatch(SmartContentAssistProcessor::isQuerySelectionFieldPlaceholder);
        if (!(info instanceof Property property) || property.eIsProxy()
            || !"FieldName".equals(property.getName())) //$NON-NLS-1$
            return false;
        Type owner = EcoreUtil2.getContainerOfType(property, Type.class);
        return owner != null && "QueryResultSelection".equals(owner.getName()) //$NON-NLS-1$
            && BslModuleSpellCheckHook.isPlatformElement(property);
    }

    /** Литералы EDT непосредственно перед первым методом в списке автодополнения. */
    private static void adjustEdtLiteralPriorities(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return;
        int firstMethodIndex = -1;
        int firstMethodPriority = Integer.MIN_VALUE;
        boolean hasLiteral = false;
        for (int i = 0; i < proposals.length; i++)
        {
            ICompletionProposal proposal = proposals[i];
            if (proposal instanceof ConfigurableCompletionProposal edt
                && isEdtPriorityLiteral(edt.getReplacementString()))
                hasLiteral = true;
            else if (firstMethodIndex < 0 && proposalIsMethod(proposal))
            {
                firstMethodIndex = i;
                firstMethodPriority = resolveNativePriority(proposal);
            }
        }
        if (!hasLiteral || firstMethodIndex < 0)
            return;
        int literalPriority = firstMethodPriority == Integer.MAX_VALUE
            ? Integer.MAX_VALUE : firstMethodPriority + 1;
        ICompletionProposal[] original = proposals.clone();
        int next = 0;
        for (int i = 0; i < firstMethodIndex; i++)
            if (!isEdtPriorityLiteralProposal(original[i]))
                proposals[next++] = original[i];
        for (ICompletionProposal proposal : original)
        {
            if (proposal instanceof ConfigurableCompletionProposal edt
                && isEdtPriorityLiteral(edt.getReplacementString()))
            {
                edt.setPriority(literalPriority);
                proposals[next++] = proposal;
            }
        }
        for (int i = firstMethodIndex; i < original.length; i++)
            if (!isEdtPriorityLiteralProposal(original[i]))
                proposals[next++] = original[i];
    }

    private static boolean isEdtPriorityLiteralProposal(ICompletionProposal proposal)
    {
        return proposal instanceof ConfigurableCompletionProposal edt
            && isEdtPriorityLiteral(edt.getReplacementString());
    }

    private static boolean isEdtPriorityLiteral(String name)
    {
        return "Неопределено".equalsIgnoreCase(name) //$NON-NLS-1$
            || "Истина".equalsIgnoreCase(name) //$NON-NLS-1$
            || "Ложь".equalsIgnoreCase(name); //$NON-NLS-1$
    }

    // ---- Асинхронная загрузка delegate (EDT compute) в фоновом Job -------------

    /** Отменяет текущий async-загрузчик delegate. */
    private void cancelAsyncDelegateLoad()
    {
        asyncDelegateLoadGen++;
        if (asyncDelegateLoadJob != null)
        {
            asyncDelegateLoadJob.cancel();
            asyncDelegateLoadJob = null;
        }
    }

    /**
     * Фоновая загрузка полного списка через delegate — <b>отключена по результатам замеров</b>.
     *
     * <p>Она оборачивала расчёт во внешний {@code readOnly} на фоновом потоке, а это даёт
     * «устаревшее состояние»: 05.09.2026 все без исключения такие расчёты возвращали
     * {@code null}, потратив по 1–2 с, и при этом держали блокировку ресурса, мешая полезному
     * фоновому расчёту членов — в логе «SCAP delegate async» крутился рядом с «SCAP member
     * stock» на том же offset.
     *
     * <p>Список членов после точки считает {@link #runMemberStockCaptureInBackground}: он
     * берёт блокировку так же, как штатный процессор, и результат отдаёт непустым.
     */
    private void scheduleAsyncDelegateLoad(ITextViewer viewer)
    {
        // намеренно ничего не делает, см. javadoc
    }




    private static int[] completionProbeOffsets(ContentAssistant assistant, int caret, int dot,
                                                IDocument doc)
    {
        java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
        if (dot < 0)
        {
            // Не probe по wordStart: replacementOffset в delegate привязан к offset вызова
            addProbeOffset(set, caret);
            if (assistant != null)
            {
                int inv = ContentAssistPopupSync.getInvocationOffset(assistant);
                if (inv >= 0)
                    set.add(inv);
            }
        }
        else
            return memberAccessProbeOffsets(caret, dot, assistant, doc);
        int[] a = new int[set.size()];
        int i = 0;
        for (Integer o : set)
            a[i++] = o;
        return a;
    }

    private static void addProbeOffset(java.util.LinkedHashSet<Integer> set, int offset)
    {
        if (offset >= 0)
            set.add(offset);
    }

    private static int[] memberAccessProbeOffsets(int caret, int dot, ContentAssistant assistant,
                                                  IDocument doc)
    {
        java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
        // Сразу после точки — полный member-access без префикса идентификатора
        addProbeOffset(set, dot + 1);
        if (doc != null)
        {
            String prefix = computeIdentifierFilter(doc, caret);
            if (!prefix.isEmpty())
            {
                int wordStart = caret - prefix.length();
                if (wordStart > dot)
                    addProbeOffset(set, wordStart);
            }
        }
        addProbeOffset(set, caret);
        if (assistant != null)
        {
            int popupOffset = ContentAssistPopupSync.getFilterOffset(assistant);
            if (popupOffset > dot)
                addProbeOffset(set, popupOffset);
        }
        int[] a = new int[set.size()];
        int i = 0;
        for (Integer o : set)
            a[i++] = o;
        return a;
    }

    private void resetMemberStockFullList()
    {
        memberStockFullList = EMPTY;
        memberStockFullListDot = -1;
        memberStockFullListComplete = false;
        memberStockParent = null;
    }

    private IDocument memberDependencyDocument;
    private long memberDependencyRevision;

    /** Точка осталась на месте, но код другого модуля мог изменить тип выражения слева от неё. */
    private void dropMemberCachesOnOtherModuleChange(IDocument document)
    {
        if (document == null)
            return;
        long revision = FunctionReturnTypes.localContextRevision(document);
        if (memberDependencyDocument != document)
        {
            memberDependencyDocument = document;
            memberDependencyRevision = revision;
            return;
        }
        if (memberDependencyRevision == revision)
            return;
        memberDependencyRevision = revision;
        memberStockContextGen++;
        memberStockCaptureGen++;
        if (memberStockBackgroundJob != null)
            memberStockBackgroundJob.cancel();
        memberStockBackgroundDot = -1;
        memberStockBackgroundGen = -1;
        backgroundStock = null;
        resetMemberStockFullList();
        if (fullListContextKey >= 0 || activeMemberAccessDot >= 0)
        {
            assignFullListCache(EMPTY);
            fullListReady = false;
            fullListComplete = false;
            delegateListCache = EMPTY;
            lastStableDelegateList = EMPTY;
            lastStableEmptyList = EMPTY;
            fullListContextKey = Integer.MIN_VALUE;
            fullListContextReceiver = ""; //$NON-NLS-1$
        }
        terminalEmptyMemberAccess = false;
        cachedNonObjectDot = -1;
        nonObjectCheckedDot = -1;
        lastNonObjectResult = false;
        memberStockWaitFailedDot = -1;
        memberAccessReloadSeq++;
        memberAccessReloadScheduledSeq = -1;
        clearDelegateSyncProbe();
    }

    private void captureMemberStockFullList(ICompletionProposal[] raw, int dot)
    {
        if (dot < 0 || raw == null || raw.length == 0)
            return;
        ICompletionProposal[] unwrapped = unwrapProposals(raw);
        if (memberStockFullListDot != dot)
        {
            memberStockFullListDot = dot;
            memberStockFullList = EMPTY;
            memberStockFullListComplete = false;
        }
        if (unwrapped.length > memberStockFullList.length)
        {
            memberStockFullList = unwrapped;
            memberStockParent = null;
        }
    }

    /**
     * Ctrl+Space: запас членов, посчитанный до последнего переразбора, держит ссылки в
     * заменённую модель (боковая подсказка без типа) и без сброса живёт, пока точка на месте.
     * Сбрасываем — список считается заново штатным путём. При наборе не трогаем: там это был
     * бы пересчёт на каждую букву. Сброс полный: свежий список той же длины иначе отбросило бы
     * правило «не короче имеющегося».
     */
    private void dropStaleMemberStockOnManual(int dot)
    {
        if (!ManualInvocationDetect.isActive() || !hasMemberStock(dot) || !isMemberStockStale())
            return;
        uiBlockLog("memberStock.staleOnManual", "dot=" + dot + " n=" + memberStockFullList.length); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        resetMemberStockFullList();
    }

    /**
     * Модуль не связан и после ожидания модели — связываем сами, тем же штатным вызовом, что
     * сверка документа ({@code HandlyXtextDocument.PostReconcileProcessor} →
     * {@code EcoreUtil2.resolveLazyCrossReferences}). Сразу после запуска EDT модуль БСП никто не
     * связывал: три попытки по 1,5 с давали только шаблон «…», и окно оставалось пустым (18.10
     * 10:59, {@code localResolved=false}, ни одной перевязки). Раньше это побочно делал запрос
     * Напарника, теперь он ждёт связанный модуль сам.
     */
    private void linkModuleIfNeeded(ITextViewer viewer, IDocument doc, java.util.function.BooleanSupplier stale)
    {
        if (!(doc instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument xtext) || stale.getAsBoolean())
            return;
        // Связанный модуль не прогоняем через readOnly: оно догоняет и хвост фильтра.
        if (Boolean.TRUE.equals(ContentAssistSessionReloader.readOnlyPeekAst(xtext,
            resource -> resource instanceof com._1c.g5.v8.dt.bsl.resource.BslResource bsl && bsl.isLinkedBatch())))
            return;
        ContentAssistSessionReloader.readOnlyForContentAssist(xtext, resource ->
        {
            if (!(resource instanceof com._1c.g5.v8.dt.bsl.resource.BslResource bsl) || bsl.isLinkedBatch()
                || stale.getAsBoolean())
                return null;
            ContentAssistPopupUi.setRecomputeStatus(viewer, this, "Связывание модуля…"); //$NON-NLS-1$
            org.eclipse.xtext.EcoreUtil2.resolveLazyCrossReferences(resource, stale::getAsBoolean);
            return null;
        });
    }

    /**
     * Видимое задание, пока список членов ждёт готовую модель модуля. Появляется через
     * {@link #SHOW_DELAY_MS}: короткое ожидание не мелькает в «Ходе выполнения».
     */
    private static final class ModelWaitProgress extends Job
    {
        static final String STATUS = "Ожидание расчёта типов модуля…"; //$NON-NLS-1$
        private static final long SHOW_DELAY_MS = 500;

        private volatile boolean finished;

        ModelWaitProgress()
        {
            super("Комфорт: список членов ждёт расчёт типов модуля"); //$NON-NLS-1$
            setPriority(Job.SHORT);
            schedule(SHOW_DELAY_MS);
        }

        void finish()
        {
            finished = true;
            cancel();
        }

        @Override
        protected IStatus run(IProgressMonitor monitor)
        {
            monitor.beginTask(STATUS, IProgressMonitor.UNKNOWN);
            while (!finished && !monitor.isCanceled())
            {
                try
                {
                    Thread.sleep(100);
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            monitor.done();
            return Status.OK_STATUS;
        }
    }

    /** Контекст первых предложений запаса устарел: смотрим несколько, не весь список. */
    private boolean isMemberStockStale()
    {
        int checked = 0;
        for (ICompletionProposal proposal : memberStockFullList)
        {
            if (SmartCompletionProposal.isProposalContextStale(proposal))
                return true;
            if (++checked >= 3)
                break;
        }
        return false;
    }

    /** Полный список членов для {@code dot} уже в кэше (полон или заведомо большой). */
    private boolean hasMemberStock(int dot)
    {
        return memberStockFullListDot == dot
            && (memberStockFullListComplete
                || memberStockFullList.length >= MIN_STABLE_MEMBER_CACHE);
    }

    /** Есть что показать после «.» — не ждать новый Job (у типа может быть < 20 членов). */
    private boolean hasMemberListForDot(int dot)
    {
        return dot >= 0 && memberStockFullListDot == dot && memberStockFullList.length > 0;
    }

    /** В списке есть предложение с таким именем (без учёта регистра). */
    static boolean containsProposalName(ICompletionProposal[] list, String name)
    {
        if (list == null || name == null || name.isEmpty())
            return false;
        for (ICompletionProposal p : list)
        {
            if (p != null && name.equalsIgnoreCase(filterMatchName(p)))
                return true;
        }
        return false;
    }

    /** Имя есть среди уже посчитанных членов получателя для точки перед {@code caret}. */
    boolean memberListContainsName(IDocument doc, int caret, String name)
    {
        if (doc == null || caret < 0)
            return false;
        int dot = ReceiverTypeLabel.findMemberAccessDot(doc, caret);
        if (dot < 0)
            return false;
        if (hasMemberListForDot(dot) && containsProposalName(memberStockFullList, name))
            return true;
        return fullListContextKey == dot && containsProposalName(fullListCache, name);
    }

    /** Исходный запас членов, до фильтрации и схлопывания отображаемого списка. Без чтения модели. */
    ICompletionProposal[] memberAccessBaseForPopup(IDocument doc, int caret)
    {
        dropMemberCachesOnOtherModuleChange(doc);
        int dot = doc != null ? ReceiverTypeLabel.findMemberAccessDot(doc, caret) : -1;
        ICompletionProposal[] base = hasMemberListForDot(dot) ? memberStockFullList : EMPTY;
        return base;
    }

    private ICompletionProposal[] preferMemberFullList(ITextViewer viewer, int dot,
                                                       ICompletionProposal[] raw)
    {
        if (terminalEmptyMemberAccess && cachedNonObjectDot == dot)
            return EMPTY;
        ICompletionProposal[] best = raw != null ? raw : EMPTY;
        if (memberStockFullListDot == dot && memberStockFullList.length > best.length)
            return memberStockFullList;
        if (best.length >= MIN_STABLE_MEMBER_CACHE)
            return best;
        captureMemberStockAtDot(viewer, dot);
        if (memberStockFullListDot == dot && memberStockFullList.length > best.length)
            return memberStockFullList;
        return best;
    }

    /** Фон уже считает членов для этой точки (Job не NONE). */
    private boolean isMemberStockBackgroundInFlight(int dot)
    {
        return dot >= 0 && memberStockBackgroundDot == dot
            && memberStockBackgroundJob != null
            && memberStockBackgroundJob.getState() != Job.NONE;
    }

    /**
     * Не звать {@code delegate.compute} на UI, пока фон считает список членов.
     *
     * @return {@code null} — можно идти в штатный probe; иначе список для показа
     *     (часто {@link #EMPTY}: окно откроет {@code publishMemberStock})
     */
    private ICompletionProposal[] memberAccessUiDeferredList(ITextViewer viewer, int dot,
        String filter)
    {
        if (dot < 0)
            return null;
        if (hasMemberListForDot(dot))
        {
            ICompletionProposal[] stock = buildDelegateOrderedList(memberStockFullList);
            if (filter == null || filter.isEmpty())
                return finalizeListForIrAssistDisplay(stock);
            return filterAndSort(stock, filter);
        }
        if (!isMemberStockBackgroundInFlight(dot) && viewer != null)
            scheduleMemberStockCapture(viewer, dot);
        if (!isMemberStockBackgroundInFlight(dot))
            return null;
        if (fullListCache.length > 0 && fullListContextKey == dot)
        {
            if (filter == null || filter.isEmpty())
                return finalizeListForIrAssistDisplay(fullListCache);
            return filterAndSort(fullListCache, filter);
        }
        return EMPTY;
    }

    /**
     * Отложенная догрузка полного списка членов — {@code asyncExec}, то есть <b>на UI-потоке</b>.
     *
     * <p>Выносить этот расчёт в {@link Job} нельзя: {@code delegate.computeCompletionProposals}
     * делает {@code BslDocumentListener.reset} → чистит {@code DataEvent}. Отмена
     * ({@code cancelDeferredDelegateComputes} → инкремент {@link #memberStockCaptureGen})
     * выполняется на UI-потоке, и только пока расчёт тоже на UI-потоке, отмена строго
     * упорядочена с ним и всегда успевает раньше. С фонового потока уже начатый расчёт
     * не остановить ничем — он затирает {@code DataEvent} параллельно вставке proposal,
     * и каретка не встаёт между скобок {@code Метод()} (сломанный LinkedMode).
     */
    private void scheduleMemberStockCapture(ITextViewer viewer, int dotContextKey)
    {
        if (viewer == null || dotContextKey < 0)
            return;
        dropMemberCachesOnOtherModuleChange(viewer.getDocument());
        // «.» в строковом литерале — не member-access; readOnly здесь держит UI ~2 с.
        int caretProbe = resolveWidgetCaret(viewer);
        if (caretProbe >= 0 && isStringLiteralAssistContext(viewer, caretProbe))
            return;
        if (hasMemberListForDot(dotContextKey))
            return;
        abortWordListBackground("memberStock"); //$NON-NLS-1$
        try
        {
            if (viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
                return;
            org.eclipse.swt.widgets.Display display = viewer.getTextWidget().getDisplay();
            IDocument liveDoc = viewer.getDocument();
            int caretForReceiver = caretProbe >= 0 ? caretProbe : dotContextKey + 1;
            String receiver = memberAccessReceiver(liveDoc, caretForReceiver);
            if (runMemberStockCaptureInBackground(viewer, display, dotContextKey,
                memberStockContextGen, receiver))
                return;
            final int captureGen = memberStockCaptureGen;
            // Расчёт на UI — только через ворота показа: иначе он занимает UI на сотни
            // миллисекунд в произвольный момент, в том числе на недорисованном кадре.
            runWordListOnUi(viewer, display, "memberUi", //$NON-NLS-1$
                () -> runMemberStockCapture(viewer, dotContextKey, 0, captureGen));
        }
        catch (Exception ignored) {}
    }

    /**
     * Шаблон EDT не наследует JFace TemplateProposal. Иерархия подтверждена в
     * .tmp/bundles/lcore-ui-templates/TemplateProposal.javap.txt; имя проверяется точно,
     * без дополнительной зависимости основного бандла от lcore.ui.templates.
     */
    static boolean isTemplateProposal(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw instanceof org.eclipse.jface.text.templates.TemplateProposal)
            return true;
        for (Class<?> type = raw == null ? null : raw.getClass(); type != null; type = type.getSuperclass())
            if ("com.e1c.g5.v8.dt.lcore.ui.templates.contentassist.TemplateProposal".equals(type.getName()))
                return true;
        return false;
    }

    /** Шаблоны сохраняются в смешанном ответе, но сами по себе не составляют список членов. */
    private static boolean containsOnlyTemplateProposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return false;
        for (ICompletionProposal proposal : proposals)
            if (!isTemplateProposal(proposal))
                return false;
        return true;
    }

    /**
     * Расчёт списка членов в фоновом потоке. Такт нажатия клавиши не занимается ничем:
     * буква печатается сразу, список приходит, когда посчитается.
     *
     * <p>Штатный расчёт побочно чистит {@code BslDocumentListener.DataEvent}, по которому EDT
     * поднимает LinkedMode. Из фонового потока это опасно — поэтому карта {@code DataEvent}
     * на время расчёта изолируется по потоку ({@link BslDataEventGuard}): всё, что фоновый
     * расчёт в неё пишет и чистит, уходит в теневую копию, настоящая карта не меняется.
     * Если изоляцию поставить не удалось — фон не запускаем и работаем как раньше.
     * Записанные в теневую карту {@code DataEvent} не выбрасываются: они нужны для LinkedMode
     * и возвращаются в настоящую карту при публикации (см. {@code publishMemberStock}).
     *
     * <p>Расчёт может вернуть пусто, если ресурс в этот момент устарел: повторяем в фоне,
     * там повторы ничего не стоят. Публикация результата — только на UI-потоке.
     *
     * @return {@code true}, если фоновый расчёт запущен.
     */
    private boolean runMemberStockCaptureInBackground(ITextViewer viewer,
        org.eclipse.swt.widgets.Display display, int dotContextKey, int contextGen,
        String contextReceiver)
    {
        return runMemberStockCaptureInBackground(viewer, display, dotContextKey, contextGen, contextReceiver, true);
    }

    private boolean runMemberStockCaptureInBackground(ITextViewer requestViewer, org.eclipse.swt.widgets.Display display,
        int dotContextKey, int contextGen, String contextReceiver, boolean openIfClosed)
    {
        ITextViewer viewer = memberStockEditor(requestViewer);
        IDocument doc = viewer.getDocument();
        final long dependencyRevision = FunctionReturnTypes.localContextRevision(doc);
        if (doc == null || !(doc instanceof IXtextDocument))
            return false;
        // Изоляция ставится в finally расчёта, то есть впервые — только после того, как
        // расчёт закончился. На первом расчёте в документе её ещё нет, фон отказывает, и
        // список членов считается на UI-потоке через asyncExec. Молчать об этом нельзя:
        // именно отсюда берутся «а почему это на UI».
        warmBslDocumentListener(viewer);
        if (!BslDataEventGuard.install(doc))
            return false;
        // Один расчёт на точку. Job.cancel() уже запущенный расчёт не останавливает (монитор
        // проверяется только между попытками), поэтому без этой проверки на каждый повторный
        // заход рождался ещё один поток: замер 05.09.2026 — ПЯТЬ параллельных «SCAP member
        // stock» на один и тот же offset, каждый по ~2030 мс и все с пустым результатом.
        // Они просто ждали друг друга на блокировке ресурса, отсюда и 3-4 секунды.
        // Только точка, без поколения: поколение контекста успевает смениться между
        // такта́ми «.» и автооткрытия, и на ту же точку заводилось второе задание. Замер
        // 12.09.2026 11:29 для «Метаданные.Справочники.»: первое задание посчитало за
        // 1.06 с и его результат выбросили по поколению, второе ждало замок 1.03 с и
        // считало то же самое ещё 0.68 с.
        if (memberStockBackgroundDot == dotContextKey)
            return true;
        if (memberStockBackgroundJob != null)
            memberStockBackgroundJob.cancel();
        memberStockBackgroundDot = dotContextKey;
        memberStockBackgroundGen = contextGen;
        ContentAssistSessionReloader.armShowGate(viewer);
        final int probeOffset = dotContextKey + 1;
        var insertedReceiver = ContentAssistSessionReloader.insertedReceiverAt(requestViewer, dotContextKey);
        var callingModules = new MemberCallingModules(doc, dotContextKey,
            java.util.concurrent.ConcurrentHashMap.newKeySet());
        memberCallingModules = callingModules;
        var choiceProject = BslExpectedTypePremiums.projectOf(viewer instanceof SourceViewer source
            ? ContentAssistSessionReloader.forViewer(source) : null);
        Job job = new Job("SCAP member stock") { //$NON-NLS-1$
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                // Не isNonObjectReceiver до compute: readOnlyForContentAssist на модуле
                // 1.4 млн ждёт reconciler 0.2–1.3 с (лог 11.09.2026 00:33: точка → probe).
                // Штатный compute и так берёт тот же readOnly; для объекта это двойная пауза.
                DELEGATE_LOCK_WAIT_BG.set(Boolean.TRUE);
                Thread worker = Thread.currentThread();
                int workerPriority = worker.getPriority();
                raiseAssistWorkerPriority(worker);
                BslXtextDocumentHook.markAssistBackground(true);
                // Дождавшись замка, считать уже незачем, если контекст сменился.
                DELEGATE_STALE_CHECK.set(() -> contextGen != memberStockContextGen);
                BslExpectedTypePremiums.beginInitialContextRead();
                boolean passiveModel = ContentAssistSessionReloader.supportsAssistSnapshot(doc);
                Runnable resumeCallers = passiveModel ? () -> {}
                    : ContentAssistSessionReloader.deferCallersAndValidationForAssist((IXtextDocument)doc);
                boolean retryModel = false;
                try (var external = new BslStructureInsertCommentTypes.ExportedMemberTypesPreparation(callingModules.pending()))
                {
                    uiBlockLog("memberStock.bg.run", "dot=" + dotContextKey //$NON-NLS-1$ //$NON-NLS-2$
                        + " selectionProxy=" + (viewer != requestViewer) //$NON-NLS-1$
                        + " sourceViewer=" + (viewer instanceof SourceViewer)); //$NON-NLS-1$
                    ICompletionProposal[] raw = EMPTY;
                    List<String> rawParentTypes = List.of();
                    java.util.Map<Object, Object> dataEvents = java.util.Collections.emptyMap();
                    // «База_.» — группа общих модулей (issue 891): у EDT такого имени нет, члены — свои
                    ICompletionProposal[] group = CommonModuleAssistGroups.members(viewer, (IXtextDocument)doc,
                        dotContextKey);
                    if (group != null)
                        raw = group;
                    int attempts = 0;
                    while (group == null && attempts < MEMBER_STOCK_BG_ATTEMPTS)
                    {
                        // Бросаем расчёт, только если место ввода действительно сменилось
                        // (новое задание на другую точку), а не по смене поколения.
                        if (monitor.isCanceled() || memberStockBackgroundDot != dotContextKey)
                            return Status.CANCEL_STATUS;
                        // Сначала пробуем штатный список с новой точкой на готовой модели.
                        ModelWaitProgress waitProgress = passiveModel ? null : new ModelWaitProgress();
                        if (waitProgress != null)
                            ContentAssistPopupUi.setRecomputeStatus(viewer, SmartContentAssistProcessor.this,
                                ModelWaitProgress.STATUS);
                        attempts++;
                        try
                        {
                            java.util.function.BooleanSupplier stale = () -> monitor.isCanceled()
                                || memberStockBackgroundDot != dotContextKey || contextGen != memberStockContextGen
                                || display.isDisposed();
                            // Проверка модели, штатный список и его база — под одним удержанием.
                            // Хвост фильтра после точки не требует нового списка членов.
                            java.util.function.Supplier<ICompletionProposal[]> calculate = () ->
                                BslDataEventGuard.runIsolated(() -> computeMemberStockViaSelectionProxy(viewer, probeOffset));
                            raw = ContentAssistSessionReloader.tryComputeWithVirtualMemberDot(
                                (IXtextDocument)doc, probeOffset, insertedReceiver, stale, calculate,
                                list -> list != null && list.length != 0 && !containsOnlyTemplateProposals(list));
                            if (raw == null)
                            {
                                BslDataEventGuard.drainIsolated(doc);
                                raw = passiveModel
                                    ? ContentAssistSessionReloader.tryComputeOnReadyAssistSnapshot(
                                        (IXtextDocument)doc, probeOffset, false, stale, calculate)
                                    : ContentAssistSessionReloader.withMemberModelReady(
                                        (IXtextDocument)doc, probeOffset, stale, () ->
                                        {
                                            linkModuleIfNeeded(viewer, doc, stale);
                                            return calculate.get();
                                        });
                            }
                            rawParentTypes = external.receiverTypes();
                            dataEvents = BslDataEventGuard.drainIsolated(doc);
                            if (passiveModel && raw == null)
                            {
                                if (stale.getAsBoolean() || memberStockBackgroundJob != this)
                                    return Status.CANCEL_STATUS;
                                schedule(ASSIST_SNAPSHOT_RETRY_MS);
                                retryModel = true;
                                return Status.OK_STATUS;
                            }
                            if (raw == null)
                                break;
                        }
                        catch (Exception | LinkageError e)
                        {
                            // Отмена от EDT (новый расчёт пометил документ устаревшим) —
                            // это не «пусто», повторять нечего: расчёт уже не нужен.
                            if (isCanceledByNewerRequest(e))
                            {
                                uiBlockLog("memberStock.bg.canceled", "dot=" + dotContextKey //$NON-NLS-1$ //$NON-NLS-2$
                                    + " attempt=" + attempts); //$NON-NLS-1$
                                return Status.CANCEL_STATUS;
                            }
                            raw = EMPTY;
                        }
                        finally
                        {
                            if (waitProgress != null)
                            {
                                waitProgress.finish();
                                ContentAssistPopupUi.setRecomputeStatus(viewer, SmartContentAssistProcessor.this, null);
                            }
                        }
                        // Шаблон (например «кстр») не является членом получателя.
                        // Такой ответ не подтверждает готовность базы: используем те же
                        // ограниченные повторы, что и для пустого ответа EDT.
                        if (containsOnlyTemplateProposals(raw))
                            raw = EMPTY;
                        if (raw != null && (raw.length > 0 || external.hasSources()
                            || BslExpectedTypePremiums.hasInitialRowColumns(doc, probeOffset)))
                            break;
                        // Пусто — значит разбор ещё не догнал текст (типичный случай сразу после
                        // набранной точки: тип локальной переменной ещё не выведен). Повторять
                        // ВПРИТЫК бессмысленно: замер 05.09.2026 — три попытки за 6 мс, все
                        // пустые, и так пять заданий подряд, а в окне оставался прежний список
                        // слов. Штатному разбору надо дать время, как это делал прежний путь на
                        // UI-потоке (повтор через 25 мс). Спим в фоновом потоке — UI не страдает.
                        if (attempts < MEMBER_STOCK_BG_ATTEMPTS)
                        {
                            try
                            {
                                Thread.sleep(MEMBER_STOCK_BG_RETRY_MS);
                            }
                            catch (InterruptedException e)
                            {
                                Thread.currentThread().interrupt();
                                return Status.CANCEL_STATUS;
                            }
                        }
                    }
                    boolean refine = raw != null && external.hasSources();
                    if (refine)
                    {
                        if (raw.length > 0)
                            publish(raw, dataEvents, false, rawParentTypes);
                        java.util.function.BooleanSupplier stale = () -> monitor.isCanceled()
                            || memberStockBackgroundDot != dotContextKey || contextGen != memberStockContextGen
                            || dependencyRevision != FunctionReturnTypes.localContextRevision(doc);
                        try
                        {
                            external.prepare(stale);
                            for (int attempt = 1; attempt <= MEMBER_STOCK_BG_ATTEMPTS; attempt++)
                            {
                                if (stale.getAsBoolean())
                                    return Status.CANCEL_STATUS;
                                java.util.function.Supplier<ICompletionProposal[]> calculate =
                                    () -> BslDataEventGuard.runIsolated(
                                        () -> computeMemberStockViaSelectionProxy(viewer, probeOffset));
                                ICompletionProposal[] enriched = passiveModel
                                    ? ContentAssistSessionReloader.tryComputeOnReadyAssistSnapshot(
                                        (IXtextDocument)doc, probeOffset, false, stale, calculate)
                                    : ContentAssistSessionReloader.withMemberModelReady(
                                        (IXtextDocument)doc, probeOffset, stale, calculate);
                                List<String> enrichedParentTypes = external.receiverTypes();
                                dataEvents = BslDataEventGuard.drainIsolated(doc);
                                if (stale.getAsBoolean())
                                    return Status.CANCEL_STATUS;
                                boolean templates = containsOnlyTemplateProposals(enriched);
                                uiBlockLog("memberStock.bg.refineAttempt", "dot=" + dotContextKey + " attempt=" + attempt
                                    + " n=" + (enriched == null ? -1 : enriched.length) + " templates=" + templates);
                                if (enriched == null)
                                    break;
                                if (enriched.length > 0 && !templates)
                                {
                                    publish(enriched, dataEvents, true, enrichedParentTypes);
                                    return Status.OK_STATUS;
                                }
                                // Открытие окна из готового списка тоже сбрасывает режим EDT.
                                if (attempt < MEMBER_STOCK_BG_ATTEMPTS)
                                    Thread.sleep(MEMBER_STOCK_BG_RETRY_MS);
                            }
                        }
                        catch (InterruptedException interrupted)
                        {
                            Thread.currentThread().interrupt();
                            return Status.CANCEL_STATUS;
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            BslDataEventGuard.drainIsolated(doc);
                            if (stale.getAsBoolean() || isCanceledByNewerRequest(failure))
                                return Status.CANCEL_STATUS;
                            uiBlockLogThrowable("memberStock.bg.refineError", failure);
                        }
                        if (raw.length > 0)
                            return Status.OK_STATUS;
                    }
                    if (raw == null)
                    {
                        uiBlockLog("memberStock.bg.lockBusyGiveUp", "dot=" + dotContextKey); //$NON-NLS-1$ //$NON-NLS-2$
                        return Status.CANCEL_STATUS;
                    }
                    if (!publish(raw, dataEvents, false, rawParentTypes))
                    {
                        if (openIfClosed)
                            runWordListOnUi(viewer, display, "member", //$NON-NLS-1$
                                () -> dropStalePopupForEmptyMemberStock(viewer, dotContextKey, contextGen,
                                    contextReceiver));
                        return Status.CANCEL_STATUS;
                    }
                    return Status.OK_STATUS;
                }
                finally
                {
                    if (!retryModel && memberStockBackgroundGen == contextGen && memberStockBackgroundDot == dotContextKey)
                        memberStockBackgroundDot = -1;
                    BslExpectedTypePremiums.endInitialContextRead();
                    DELEGATE_STALE_CHECK.remove();
                    BslXtextDocumentHook.markAssistBackground(false);
                    restoreAssistWorkerPriority(worker, workerPriority);
                    DELEGATE_LOCK_WAIT_BG.remove();
                    resumeCallers.run();
                }
            }

            private boolean publish(ICompletionProposal[] raw, java.util.Map<Object, Object> events, boolean refined,
                List<String> parentTypes)
            {
                List<BslAddedWordProposal> added =
                    BslExpectedTypePremiums.prepareInitialPremiums(doc, probeOffset, raw, choiceProject);
                List<BslAddedWordProposal> ghosts = added.stream()
                    .filter(word -> (word.isGhostMember() || word.isRowColumn()) && !containsProposalName(raw, word.getWord())).toList();
                if (raw.length == 0 && ghosts.isEmpty())
                    return false;
                ICompletionProposal[] result = ghosts.isEmpty() ? raw : Arrays.copyOf(raw, raw.length + ghosts.size());
                for (int i = 0; i < ghosts.size(); i++)
                    result[raw.length + i] = ghosts.get(i);
                var stockEvents = raw.length == 0 ? java.util.Map.<Object, Object>of() : events;
                BackgroundStock previous = backgroundStock;
                if (previous == null || previous.dot() != dotContextKey || previous.gen() != contextGen
                    || previous.dependencyRevision() != dependencyRevision || !previous.receiver().equals(contextReceiver)
                    || nativeMemberCount(previous.list()) <= nativeMemberCount(result))
                    backgroundStock = new BackgroundStock(dotContextKey, contextGen, contextReceiver,
                        result, stockEvents, dependencyRevision, refined, parentTypes);
                uiBlockLog("memberStock.bg.result", "dot=" + dotContextKey + " n=" + result.length + " refined=" + refined
                    + " parentTypes=" + parentTypes);
                runWordListOnUi(viewer, display, "member", () -> {
                    if (dependencyRevision == FunctionReturnTypes.localContextRevision(doc))
                        publishMemberStock(viewer, dotContextKey, contextGen, contextReceiver, result, stockEvents, refined,
                            dependencyRevision, parentTypes, openIfClosed);
                });
                return true;
            }
        };
        job.setSystem(true);
        job.setPriority(Job.INTERACTIVE);
        memberStockBackgroundJob = job;
        ContentAssistSessionReloader.deferCallersAndValidationForAssistJob((IXtextDocument)doc, job);
        job.schedule();
        return true;
    }

    /**
     * Для новой точки нет ни штатных членов, ни призрачных — закрываем список прошлого контекста.
     *
     * <p>Пустота здесь именно от EDT, а не от нашей механики. Замер 05.09.2026 для
     * {@code стр.}: восемь попыток за 922 мс дали восемь нулей, каждый вызов 4–36 мс (внутри
     * штатного расчёта не сработало ни одно ожидание — ресурс считался готовым), и
     * переспрос <b>с UI-потока</b> тем же способом дал тот же ноль за 5 мс. Ни время, ни
     * поток ни при чём.
     *
     * <p>Закрытие согласовано с пользователем и совпадает с уже принятым решением
     * {@code syncMemberAccessPopupInPlace}: «закрытие — выход "показать нечего"». Это не
     * жертва по контракту «никаких жертв»: жертва — это урезанный список вместо полного,
     * а здесь показывать нечего вообще, и полного списка не существует.
     */
    private void dropStalePopupForEmptyMemberStock(ITextViewer viewer, int dotContextKey,
                                                   int contextGen, String contextReceiver)
    {
        if (contextGen != memberStockContextGen || hasMemberStock(dotContextKey))
            return;
        IDocument liveDoc = viewer != null ? viewer.getDocument() : null;
        int liveCaret = resolveWidgetCaret(viewer);
        if (liveDoc == null || liveCaret < 0
            || ReceiverTypeLabel.findMemberAccessDot(liveDoc, liveCaret) != dotContextKey)
            return;
        // В окне заведомо чужой список: контекст сменился на member-access, а для него у нас
        // нет ничего (кэш контекста пуст и запаса членов нет). Показывать список прошлого
        // контекста нельзя, дорастить его нечем — окно закрывается, как это уже делает
        // syncMemberAccessPopupInPlace в аналогичном случае. Зацикливания нет: закрытие
        // расчёта не запускает.
        if (isPopupVisible() && fullListContextKey == dotContextKey && fullListCache.length == 0)
        {
            ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
            if (assistant != null)
            {
                int shown = ContentAssistPopupSync.filteredProposalCountForAssistant(assistant);
                if (shown > 0)
                    return;
                ContentAssistPopupSync.hideProposalPopup(assistant);
            }
        }
    }

    /**
     * Публикация фонового результата — только на UI-потоке.
     *
     * @param dataEvents записи {@code DataEvent}, добытые фоновым расчётом в изоляции. Их
     *     нужно вернуть в настоящую карту, иначе при вставке предложения EDT не найдёт ключ
     *     по вставленному тексту и LinkedMode не поднимется — каретка не встанет между
     *     скобок {@code ЗначениеРеквизитаОбъектов(, )}. Перенос здесь безопасен: UI-поток,
     *     контекст уже проверен, вставка строго после.
     */
    private void publishMemberStock(ITextViewer viewer, int dotContextKey, int contextGen,
                                    String contextReceiver, ICompletionProposal[] result,
                                    java.util.Map<Object, Object> dataEvents, boolean refined,
                                    long dependencyRevision, List<String> parentTypes)
    {
        publishMemberStock(viewer, dotContextKey, contextGen, contextReceiver, result, dataEvents, refined,
            dependencyRevision, parentTypes, true);
    }

    private void publishMemberStock(ITextViewer requestViewer, int dotContextKey, int contextGen, String contextReceiver,
        ICompletionProposal[] result, Map<Object, Object> dataEvents, boolean refined, long dependencyRevision,
        List<String> parentTypes, boolean openIfClosed)
    {
        ITextViewer viewer = memberStockEditor(requestViewer);
        // Поколение контекста результат больше не бракует: годность решает живой контекст
        // (точка и получатель проверяются ниже). По поколению выбрасывался уже посчитанный
        // список, и второе задание считало то же самое заново — замер 12.09.2026 11:29 для
        // «Метаданные.Справочники.»: 1.06 с в мусор, потом 1.03 с ожидания замка и ещё
        // 0.68 с расчёта.
        if (contextGen != memberStockContextGen)
        {
            uiBlockLog("memberStock.publish.genChanged", "dot=" + dotContextKey //$NON-NLS-1$ //$NON-NLS-2$
                + " was=" + contextGen + " now=" + memberStockContextGen); //$NON-NLS-1$ //$NON-NLS-2$
        }
        // Пока считали, текст мог измениться — например, набранное удалили. Публиковать
        // результат для исчезнувшего контекста нельзя: он не только показал бы чужие члены,
        // но и удержал бы окно открытым (refreshPopupIfOpen), хотя контекст уже другой.
        //
        // Сверяемся с ЖИВЫМ документом и с получателем, запомненным на старте расчёта, а не с
        // полями кэша: `invalidateCache()` в конце каждого пустого расчёта ставит
        // `fullListContextKey = Integer.MIN_VALUE` и чистит получателя — по ним публикация
        // отбрасывалась всегда (в логе `dropKey key:-2147483648`), хотя контекст на экране
        // никуда не девался.
        IDocument liveDoc = viewer.getDocument();
        int liveCaret = resolveWidgetCaret(viewer);
        int liveDot = liveDoc != null && liveCaret >= 0
            ? ReceiverTypeLabel.findMemberAccessDot(liveDoc, liveCaret) : -1;
        String liveReceiver = liveDoc != null && liveCaret >= 0
            ? memberAccessReceiver(liveDoc, liveCaret) : ""; //$NON-NLS-1$
        boolean inLiteral = liveDoc != null && liveCaret >= 0
            && isStringLiteralAssistContext(liveDoc, liveCaret);
        if (liveDot != dotContextKey && liveDoc != null && liveCaret == dotContextKey + 1
            && !inLiteral)
        {
            try
            {
                if (dotContextKey >= 0 && dotContextKey < liveDoc.getLength()
                    && liveDoc.getChar(dotContextKey) == '.')
                    liveDot = dotContextKey;
            }
            catch (Exception ignored)
            {
            }
        }
        if (liveDoc == null || liveCaret < 0 || liveDot != dotContextKey || inLiteral)
        {
            uiBlockLog("memberStock.publish.drop", "why=contextGone caret=" + liveCaret //$NON-NLS-1$ //$NON-NLS-2$
                + " liveDot=" + liveDot + " dot=" + dotContextKey //$NON-NLS-1$ //$NON-NLS-2$
                + " inLiteral=" + inLiteral //$NON-NLS-1$
                + " liveRcv=\"" + liveReceiver + "\" ctxRcv=\"" + contextReceiver + "\""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return;
        }
        MemberReceiverTypes receiver = memberReceiverTypes;
        if (receiver != null && receiver.document() == liveDoc && receiver.stamp() == MemberReceiverTypes.stamp(liveDoc)
            && receiver.dot() == dotContextKey && receiver.revision() == dependencyRevision && receiver.resolved() != null
            && receiver.resolved().hasColumnChanges())
        {
            result = withRowColumns(result, receiver.resolved());
            parentTypes = receiver.resolved().types();
        }
        // Контекст на экране жив, а кэш его уже забыл — восстанавливаем ключ. Без этого
        // следующий расчёт снова уйдёт в ветку смены контекста и сотрёт (`resetMemberStock-
        // FullList`) ровно то, что мы сейчас публикуем.
        if (fullListContextKey != dotContextKey || !liveReceiver.equals(fullListContextReceiver))
        {
            fullListContextKey = dotContextKey;
            fullListContextReceiver = liveReceiver;
        }
        // Контекст жив и совпадает с тем, для которого считали, — значит offset'ы в DataEvent
        // те же (правки шли только правее точки и при вставке будут заменены целиком).
        if (!dataEvents.isEmpty())
        {
            BslDataEventGuard.mergeIntoReal(liveDoc, dataEvents);
        }
        if (memberStockFullListDot == dotContextKey)
        {
            int previousStockCount = nativeMemberCount(memberStockFullList);
            int stockCount = nativeMemberCount(result);
            if (!refined && (stockCount < previousStockCount
                || stockCount == previousStockCount && result.length <= memberStockFullList.length))
                return;
            memberStockFullList = unwrapProposals(result);
        }
        else
        {
            captureMemberStockFullList(result, dotContextKey);
        }
        if (memberStockFullListDot == dotContextKey)
        {
            memberStockFullListComplete = true;
            memberStockParent = parentTypes.isEmpty() ? null
                : new MemberStockParent(liveDoc, dotContextKey, dependencyRevision, parentTypes);
        }
        // Положить список в поле мало — его никто не спросит. Расчёт, уже сходивший к делегату
        // в этом контексте, помечен `markDelegateSyncProbed` и на следующем заходе выходит по
        // «delegateProbed» → EMPTY, не заглянув в список членов вовсе. Именно поэтому Ctrl+Space
        // после «ОбщегоНазначения.ЗначениеРеквизитаОбъектов» не давал НИЧЕГО, хотя 229 членов
        // были посчитаны и опубликованы. Зонд устарел — у нас теперь строго больше данных.
        boolean repaired = repairPopupListFromMemberStock(liveDoc, liveCaret);
        clearDelegateSyncProbe();
        if (viewer instanceof SourceViewer)
            ContentAssistPopupUi.updateContextTypeLabel((SourceViewer)viewer);
        // Открытое окно — обновить на месте. Закрытое открываем только cachedListOnly:
        // обычный show снова зовёт compute, после точки он часто пустой, и замыкается
        // цикл publish → reopen → n:0 (замер 05.09.2026: 538 витков за секунду).
        if (ContentAssistSessionReloader.suppressMemberPopupForDotBeforeListedWord(viewer))
            return;
        if (isPopupVisible())
            ContentAssistSessionReloader.refreshPopupIfOpen();
        else if (openIfClosed && hasMemberStock(dotContextKey))
        {
            uiBlockLog("memberStock.publish.open", "dot=" + dotContextKey //$NON-NLS-1$ //$NON-NLS-2$
                + " n=" + memberStockFullList.length + " caller=" + uiBlockCaller()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            ContentAssistSessionReloader.openPopupForBackgroundMemberList(viewer);
        }
        // Готовый список уже показан. Строка «Родитель» и дополнительные варианты
        // обновятся по снимку ожидаемого типа, который считает фоновый читатель.
        if (isPopupVisible())
            BslExpectedTypePremiums.ensure(liveDoc, liveCaret, result, true);
    }

    /** При сравнении списков дополнительные строки не считаются результатом EDT. */
    private static int nativeMemberCount(ICompletionProposal[] proposals)
    {
        int count = 0;
        for (ICompletionProposal proposal : proposals)
            if (unwrapProposal(proposal) instanceof BslAddedWordProposal word ? word.isFormModuleMember()
                : !isTemplateProposal(proposal))
                count++;
        return count;
    }

    private void runMemberStockCapture(ITextViewer viewer, int dotContextKey, int attempt,
                                       int captureGen)
    {
        try
        {
            if (captureGen != memberStockCaptureGen)
                return;
            IDocument doc = viewer.getDocument();
            int caret = resolveWidgetCaret(viewer);
            if (fullListContextKey != dotContextKey)
                return;
            if (!memberAccessReceiver(doc, caret).equals(fullListContextReceiver))
                return;
            if (isStringLiteralAssistContext(doc, caret))
                return;
            if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) != dotContextKey)
                return;
            // Идёт вставка предложения — расчёт запрещён: он чистит DataEvent, и каретка
            // не встанет между скобок Метод() (сломанный LinkedMode). Раньше здесь стояла
            // проверка «окно открыто», но открытое окно ≠ идущая вставка: из-за неё после
            // точки список членов не считался НИ РАЗУ (лог 05.09.2026: 8 повторов подряд
            // с popup:true и stock:0), и в окне оставался прежний список слов.
            if (ContentAssistSessionReloader.isProposalInsertInProgressGlobally())
            {
                if (attempt >= MEMBER_STOCK_WAIT_ATTEMPTS)
                    return;
                org.eclipse.swt.widgets.Display display = viewer.getTextWidget().getDisplay();
                if (display != null && !display.isDisposed())
                    display.timerExec(MEMBER_STOCK_WAIT_STEP_MS,
                        () -> runMemberStockCapture(viewer, dotContextKey, attempt + 1, captureGen));
                return;
            }
            // Ждать «готовности» ресурса перед расчётом нельзя: сама по себе она не наступает.
            // Разбор догоняет текст внутри штатного readOnlyForContentAssist — тот планирует
            // contentAssistSyncJob и ждёт его, попутно отменяя XtextReconciler. Замер
            // 05.09.2026: фоновое ожидание 4019 мс закончилось «не готов», список членов
            // так и не появился.
            if (captureGen != memberStockCaptureGen)
                return;
            int prev = memberStockFullListDot == dotContextKey ? memberStockFullList.length : 0;
            captureMemberStockNow(viewer, dotContextKey);
            if (captureGen != memberStockCaptureGen)
                return;
            if (memberStockFullList.length > prev)
            {
                repairPopupListFromMemberStock(doc, caret);
                if (viewer instanceof SourceViewer)
                    ContentAssistPopupUi.updateContextTypeLabel((SourceViewer) viewer);
                if (ContentAssistSessionReloader.suppressMemberPopupForDotBeforeListedWord(viewer))
                    return;
                if (isPopupVisible())
                    ContentAssistSessionReloader.refreshPopupIfOpen();
                else if (hasMemberStock(dotContextKey))
                    ContentAssistSessionReloader.openPopupForBackgroundMemberList(viewer);
            }
        }
        catch (Exception ignored) {}
    }

    private ICompletionProposal[] resolveMemberAccessOrderedList(ITextViewer viewer, int offset,
                                                                 int caret, int dot)
    {
        if (terminalEmptyMemberAccess && cachedNonObjectDot == dot)
            return EMPTY;
        dropStaleMemberStockOnManual(dot);
        if (hasMemberStock(dot))
            return finalizeListForIrAssistDisplay(buildDelegateOrderedList(memberStockFullList));
        ICompletionProposal[] inFlight = memberAccessUiDeferredList(viewer, dot, ""); //$NON-NLS-1$
        if (inFlight != null)
            return inFlight.length == 0 ? finalizeListForIrAssistDisplay(EMPTY) : inFlight;
        // ИР уже вернула слова: не блокировать UI синхронным probe EDT.
        // Запас EDT догружается фоном и вольётся в открытый попап.
        if (hasIrProposalsForCurrentContext())
        {
            scheduleMemberStockCapture(viewer, dot);
            return EMPTY;
        }

        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int[] offsets = memberAccessProbeOffsets(caret, dot, assistant, doc);
        ICompletionProposal[] probed = probeDelegateAtOffsets(viewer, offsets, dot);
        if (probed.length >= MIN_STABLE_MEMBER_CACHE)
        {
            captureMemberStockFullList(probed, dot);
            ICompletionProposal[] built = buildDelegateOrderedList(probed);
            lastStableDelegateList = built;
            return finalizeListForIrAssistDisplay(built);
        }

        captureMemberStockAtDot(viewer, dot);
        if (memberStockFullListDot == dot && memberStockFullList.length > probed.length)
        {
            ICompletionProposal[] built = buildDelegateOrderedList(memberStockFullList);
            lastStableDelegateList = built;
            return finalizeListForIrAssistDisplay(built);
        }

        if (probed.length > 0)
        {
            ICompletionProposal[] built = buildDelegateOrderedList(probed);
            lastStableDelegateList = built;
            return finalizeListForIrAssistDisplay(built);
        }
        return EMPTY;
    }

    /**
     * Полный (неотфильтрованный) список членов типа получателя в позиции {@code dot + 1}.
     * Один раз на позицию точки: при {@link #memberStockFullListComplete} — сразу из кэша,
     * без обращения к {@link #delegate} (иначе перезапрос на каждую букву имени члена).
     */
    private ICompletionProposal[] captureMemberStockAtDot(ITextViewer viewer, int dot)
    {
        return captureMemberStockAtDot(viewer, dot, false);
    }

    /**
     * @param force считать немедленно даже при открытом окне. Только для редких явных действий
     *     пользователя (снятие флажка «Фильтр»), где показать урезанный список нельзя. При
     *     наборе символов — всегда {@code false}: там расчёт на каждую букву блокирует ввод и
     *     затирает {@code DataEvent} (ломается LinkedMode).
     */
    private ICompletionProposal[] captureMemberStockAtDot(ITextViewer viewer, int dot,
                                                          boolean force)
    {
        if (viewer == null || dot < 0)
            return EMPTY;
        dropStaleMemberStockOnManual(dot);
        if (hasMemberStock(dot))
            return memberStockFullList;
        // Набор символов: считать здесь нельзя — это блокировка ввода на время штатного
        // ожидания (замер 05.09.2026: до 4138 мс на один вызов). Уходим в фон, буква при
        // этом печатается сразу; список приходит, когда посчитается.
        // Отдельно запрещено считать во время вставки предложения: расчёт чистит DataEvent
        // и ломает LinkedMode (в фоне карта изолирована, см. BslDataEventGuard).
        if (!force)
        {
            scheduleMemberStockCapture(viewer, dot);
            return memberStockFullListDot == dot ? memberStockFullList : EMPTY;
        }
        return captureMemberStockNow(viewer, dot);
    }

    /**
     * Синхронный расчёт полного списка членов. При наборе символов — только когда окно
     * автодополнения закрыто; при явном действии пользователя допустим и с открытым окном
     * (см. {@code force} в {@link #captureMemberStockAtDot(ITextViewer, int, boolean)}).
     */
    private ICompletionProposal[] captureMemberStockNow(ITextViewer viewer, int dot)
    {
        if (viewer == null || dot < 0 || hasMemberStock(dot))
            return memberStockFullListDot == dot ? memberStockFullList : EMPTY;
        ICompletionProposal[] raw = requestMemberStockAtOffset(viewer, dot + 1, dot);
        if (raw.length > 0)
        {
            captureMemberStockFullList(raw, dot);
            if (memberStockFullListDot == dot)
                memberStockFullListComplete = true;
        }
        return memberStockFullListDot == dot ? memberStockFullList : raw;
    }

    /**
     * {@link #delegate} строит member-access-контекст только когда offset выделения в редакторе
     * совпадает с offset запроса. Физически двигать каретку виджета нельзя — это видимое
     * мерцание и гонка с обновлением selection-provider на BSL-viewer со свёртками
     * (см. правило «Каретка редактора: виджет ≠ модель»). Поэтому {@link #delegate}
     * вызывается через обёртку {@link ITextViewer}, у которой
     * {@code getSelectionProvider().getSelection()} возвращает
     * {@link org.eclipse.jface.text.TextSelection} в {@code probeOffset} (длина 0).
     * Каретка не трогается.
     */
    private ICompletionProposal[] requestMemberStockAtOffset(ITextViewer viewer, int probeOffset,
                                                             int dot)
    {
        IDocument doc = viewer.getDocument();
        long[] insideNanos = new long[1];
        try
        {
            if (doc instanceof IXtextDocument)
            {
                return ((IXtextDocument)doc).readOnly(
                    (IUnitOfWork<ICompletionProposal[], XtextResource>)state -> {
                        long t1 = System.nanoTime();
                        try
                        {
                            return computeMemberStockViaSelectionProxy(viewer, probeOffset);
                        }
                        finally
                        {
                            insideNanos[0] = System.nanoTime() - t1;
                        }
                    });
            }
            return computeMemberStockViaSelectionProxy(viewer, probeOffset);
        }
        catch (Exception e)
        {
            ContentAssistDebug.log("captureMemberStockAtDot ERROR: " + e.getMessage()); //$NON-NLS-1$
            return EMPTY;
        }
    }

    /**
     * {@code BslProposalProvider} — singleton: {@code reset()} ставит mode=2, штатный
     * {@code RepeatedContentAssistProcessor} перед compute делает {@code nextMode}
     * ({@code (mode%2)+1} → 1). Ключевые слова идут только при {@code (mode&1)!=0}.
     * Без reset после прошлого фона mode=1 → nextMode=2 → в кэш шаблоны, не словарь.
     * Только с рабочего потока: на UI Ctrl+Space сам крутит nextMode.
     */
    /**
     * Режим штатного поставщика предложений ({@code BslProposalProvider.mode}) или −1.
     *
     * <p>{@code reset()} ставит 2, {@code nextMode()} считает {@code mode % 2 + 1}, а все
     * методы {@code complete*} выходят сразу при {@code (mode & 1) == 0}. То есть полный
     * список считается только в режиме 1, а режим 2 отдаёт лишь то, что от режима не
     * зависит. Значение нужно в логе, чтобы отличать урезанный второй проход от полного.
     */
    private int delegateAssistMode()
    {
        try
        {
            Object provider = delegate.getClass().getMethod("getContentProposalProvider") //$NON-NLS-1$
                .invoke(delegate);
            if (provider == null)
                return -1;
            for (Class<?> c = provider.getClass(); c != null; c = c.getSuperclass())
            {
                try
                {
                    java.lang.reflect.Field f = c.getDeclaredField("mode"); //$NON-NLS-1$
                    f.setAccessible(true);
                    return f.getInt(provider);
                }
                catch (NoSuchFieldException ignored)
                {
                }
            }
        }
        catch (Exception ignored)
        {
        }
        return -1;
    }

    /** Первые пункты списка — чтобы в логе было видно, ЧТО именно вернул штатный расчёт. */
    private static String previewProposals(ICompletionProposal[] list)
    {
        if (list == null || list.length == 0)
            return ""; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length && i < 3; i++)
        {
            if (i > 0)
                sb.append('|');
            try
            {
                sb.append(String.valueOf(list[i].getDisplayString()));
            }
            catch (Exception | LinkageError e)
            {
                sb.append('?');
            }
        }
        return sb.toString().replace('"', '\'');
    }

    private void resetDelegateAssistMode()
    {
        try
        {
            java.lang.reflect.Method getter =
                delegate.getClass().getMethod("getContentProposalProvider"); //$NON-NLS-1$
            Object provider = getter.invoke(delegate);
            if (!(provider instanceof
                org.eclipse.xtext.ui.editor.contentassist.RepeatedContentAssistProcessor.ModeAware modeAware))
            {
                return;
            }
            int before = -1;
            try
            {
                java.lang.reflect.Field modeField = null;
                for (Class<?> c = provider.getClass(); c != null && modeField == null;
                    c = c.getSuperclass())
                {
                    try
                    {
                        modeField = c.getDeclaredField("mode"); //$NON-NLS-1$
                    }
                    catch (NoSuchFieldException ignored)
                    {
                    }
                }
                if (modeField != null)
                {
                    modeField.setAccessible(true);
                    before = modeField.getInt(provider);
                }
            }
            catch (Exception ignored)
            {
            }
            modeAware.reset();
        }
        catch (Exception e)
        {
        }
    }

    /**
     * Первый {@code BslProposalProvider.createProposals} вызывает {@code getDocEvent}:
     * {@code viewer.getTextWidget().addDisposeListener}. С фонового потока это либо NPE
     * (прокси отдавал {@code null}), либо {@code SWTException}. Слушатель одноразовый:
     * после создания {@code computeIfAbsent} больше не трогает виджет. Только UI-поток,
     * без {@code delegate.compute}.
     */
    private void warmBslDocumentListener(ITextViewer viewer)
    {
        if (viewer == null)
            return;
        try
        {
            java.lang.reflect.Method getter =
                delegate.getClass().getMethod("getContentProposalProvider"); //$NON-NLS-1$
            Object provider = getter.invoke(delegate);
            if (provider == null)
            {
                return;
            }
            // Иконки — на UI, до Job: иначе createImage с воркера забивает Error Log.
            warmAssistImages(provider);
            java.lang.reflect.Method getDocEvent = null;
            for (Class<?> c = provider.getClass(); c != null && getDocEvent == null;
                c = c.getSuperclass())
            {
                try
                {
                    getDocEvent = c.getDeclaredMethod("getDocEvent", ITextViewer.class); //$NON-NLS-1$
                }
                catch (NoSuchMethodException ignored)
                {
                }
            }
            if (getDocEvent == null)
            {
                return;
            }
            getDocEvent.setAccessible(true);
            getDocEvent.invoke(provider, viewer);
        }
        catch (Exception e)
        {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
        }
    }

    /**
     * Создаёт иконки автодополнения на UI, пока Job ещё не стартовал. Полный
     * {@code delegate.compute} сюда не входит — только реестр BSL и штатные
     * {@code get*Img} провайдера.
     */
    private static void warmAssistImages(Object provider)
    {
        if (provider == null || org.eclipse.swt.widgets.Display.getCurrent() == null)
            return;
        wrapAssistLabelProvider(provider);
        if (assistImagesWarmedProviders.contains(provider))
            return;
        long t0 = System.nanoTime();
        int shared = 0;
        int methods = 0;
        try
        {
            shared = warmBslSharedImages();
            methods = warmProposalProviderImages(provider);
            assistImagesWarmedProviders.add(provider);
        }
        catch (RuntimeException e)
        {
            uiBlockLog("assistImages.warm.err", e.getClass().getSimpleName() //$NON-NLS-1$
                + " " + String.valueOf(e.getMessage())); //$NON-NLS-1$
        }
        uiBlockLog("assistImages.warm", "ms=" + ((System.nanoTime() - t0) / 1_000_000L) //$NON-NLS-1$ //$NON-NLS-2$
            + " shared=" + shared + " imgMethods=" + methods //$NON-NLS-1$ //$NON-NLS-2$
            + " wrapped=" + assistLabelProviderWrappedProviders.contains(provider) //$NON-NLS-1$
            + " provider=" + provider.getClass().getSimpleName() //$NON-NLS-1$
            + "@" + Integer.toHexString(System.identityHashCode(provider))); //$NON-NLS-1$
    }

    /** Материализует все {@code IMG_*} из {@link BslSharedImages} в реестре иконок. */
    private static int warmBslSharedImages()
    {
        int n = 0;
        for (java.lang.reflect.Field field : BslSharedImages.class.getFields())
        {
            if (field.getType() != String.class)
                continue;
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                continue;
            if (!field.getName().startsWith("IMG_")) //$NON-NLS-1$
                continue;
            try
            {
                String key = (String) field.get(null);
                if (key == null || key.isEmpty())
                    continue;
                if (BslSharedImages.getImage(key) != null)
                    n++;
            }
            catch (Exception ignored)
            {
            }
        }
        return n;
    }

    /**
     * Штатные {@code get*Img}/{@code get*Image} без EObject: оверлеи
     * тоже создаются здесь, на UI.
     */
    private static int warmProposalProviderImages(Object provider)
    {
        int n = 0;
        for (java.lang.reflect.Method method : provider.getClass().getDeclaredMethods())
        {
            if (method.getReturnType() != org.eclipse.swt.graphics.Image.class)
                continue;
            String name = method.getName();
            if (!name.startsWith("get")) //$NON-NLS-1$
                continue;
            if (!name.contains("Img") && !name.contains("Image")) //$NON-NLS-1$ //$NON-NLS-2$
                continue;
            Class<?>[] types = method.getParameterTypes();
            boolean simple = true;
            for (Class<?> type : types)
            {
                if (type != boolean.class && type != Boolean.class
                    && type != int.class && type != Integer.class)
                {
                    simple = false;
                    break;
                }
            }
            if (!simple)
                continue;
            method.setAccessible(true);
            n += invokeImgMethodCombos(provider, method, types, new Object[types.length], 0);
        }
        return n;
    }

    private static int invokeImgMethodCombos(Object target, java.lang.reflect.Method method,
        Class<?>[] types, Object[] args, int index)
    {
        if (index == types.length)
        {
            try
            {
                return method.invoke(target, args) != null ? 1 : 0;
            }
            catch (Exception ignored)
            {
                return 0;
            }
        }
        Class<?> type = types[index];
        int n = 0;
        if (type == boolean.class || type == Boolean.class)
        {
            args[index] = Boolean.FALSE;
            n += invokeImgMethodCombos(target, method, types, args, index + 1);
            args[index] = Boolean.TRUE;
            n += invokeImgMethodCombos(target, method, types, args, index + 1);
            return n;
        }
        args[index] = Integer.valueOf(0);
        return invokeImgMethodCombos(target, method, types, args, index + 1);
    }

    /**
     * {@code ILabelProvider.getImage} (ключевые слова / cross-ref) тоже зовёт
     * {@code ImageDescriptor.createImage()} через Xtext {@code PluginImageHelper}.
     * С воркера NPE уходит в polymorphic dispatcher и в Error Log.
     */
    private static void wrapAssistLabelProvider(Object provider)
    {
        if (provider == null || assistLabelProviderWrappedProviders.contains(provider))
            return;
        try
        {
            java.lang.reflect.Method getter = null;
            java.lang.reflect.Method setter = null;
            for (Class<?> c = provider.getClass(); c != null && (getter == null || setter == null);
                c = c.getSuperclass())
            {
                if (getter == null)
                {
                    try
                    {
                        getter = c.getDeclaredMethod("getLabelProvider"); //$NON-NLS-1$
                    }
                    catch (NoSuchMethodException ignored)
                    {
                    }
                }
                if (setter == null)
                {
                    try
                    {
                        setter = c.getDeclaredMethod("setLabelProvider", //$NON-NLS-1$
                            org.eclipse.jface.viewers.ILabelProvider.class);
                    }
                    catch (NoSuchMethodException ignored)
                    {
                    }
                }
            }
            if (getter == null || setter == null)
                return;
            getter.setAccessible(true);
            setter.setAccessible(true);
            Object original = getter.invoke(provider);
            if (original == null)
                return;
            if (java.lang.reflect.Proxy.isProxyClass(original.getClass())
                && java.lang.reflect.Proxy.getInvocationHandler(
                    original) instanceof OffUiSafeAssistImages)
            {
                assistLabelProviderWrappedProviders.add(provider);
                return;
            }
            java.util.LinkedHashSet<Class<?>> ifaces = new java.util.LinkedHashSet<>();
            collectIfaces(original.getClass(), ifaces);
            ifaces.add(org.eclipse.jface.viewers.ILabelProvider.class);
            Object wrapped = java.lang.reflect.Proxy.newProxyInstance(
                original.getClass().getClassLoader(),
                ifaces.toArray(Class<?>[]::new),
                new OffUiSafeAssistImages(original));
            setter.invoke(provider, wrapped);
            assistLabelProviderWrappedProviders.add(provider);
        }
        catch (Exception e)
        {
            uiBlockLog("assistImages.wrap.err", e.getClass().getSimpleName() //$NON-NLS-1$
                + " " + String.valueOf(e.getMessage())); //$NON-NLS-1$
        }
    }

    private static void collectIfaces(Class<?> type, java.util.Set<Class<?>> out)
    {
        if (type == null || type == Object.class)
            return;
        if (type.isInterface() && java.lang.reflect.Modifier.isPublic(type.getModifiers()))
            out.add(type);
        for (Class<?> iface : type.getInterfaces())
            collectIfaces(iface, out);
        collectIfaces(type.getSuperclass(), out);
    }

    /**
     * С воркера {@code getImage} не создаёт SWT Image: либо кэш уже тёплый, либо
     * {@code null} вместо NPE в Error Log.
     */
    private static final class OffUiSafeAssistImages implements java.lang.reflect.InvocationHandler
    {
        private final Object delegate;

        OffUiSafeAssistImages(Object delegate)
        {
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args)
            throws Throwable
        {
            try
            {
                return method.invoke(delegate, args);
            }
            catch (java.lang.reflect.InvocationTargetException ite)
            {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                if ("getImage".equals(method.getName()) && isOffUiImageFailure(cause)) //$NON-NLS-1$
                {
                    if (!offUiImageLogged)
                    {
                        offUiImageLogged = true;
                        uiBlockLog("assistImages.offUiGetImage", //$NON-NLS-1$
                            cause.getClass().getSimpleName() + " " //$NON-NLS-1$
                                + String.valueOf(cause.getMessage()));
                    }
                    return null;
                }
                throw cause;
            }
        }
    }

    private static boolean isOffUiImageFailure(Throwable t)
    {
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
            return false;
        if (t instanceof NullPointerException)
            return true;
        if (t instanceof org.eclipse.swt.SWTException)
        {
            String msg = t.getMessage();
            return msg != null && (msg.contains("Invalid thread") //$NON-NLS-1$
                || msg.contains("disposed")); //$NON-NLS-1$
        }
        return false;
    }

    private record MemberSelectionProxy(ITextViewer editor, java.lang.reflect.InvocationHandler delegate)
        implements java.lang.reflect.InvocationHandler
    {
        @Override
        public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) throws Throwable
        {
            return delegate.invoke(proxy, method, args);
        }
    }

    /** Повторный расчёт из делегата открывает список в редакторе, который создал selection-прокси. */
    private static ITextViewer memberStockEditor(ITextViewer viewer)
    {
        while (viewer != null && java.lang.reflect.Proxy.isProxyClass(viewer.getClass())
            && java.lang.reflect.Proxy.getInvocationHandler(viewer) instanceof MemberSelectionProxy proxy)
            viewer = proxy.editor();
        return viewer;
    }

    private ICompletionProposal[] computeMemberStockViaSelectionProxy(ITextViewer real,
                                                                      int probeOffset)
    {
        final IDocument rdoc = real.getDocument();
        org.eclipse.jface.viewers.ISelectionProvider fakeSel =
            new org.eclipse.jface.viewers.ISelectionProvider()
        {
            @Override public org.eclipse.jface.viewers.ISelection getSelection()
            {
                return new org.eclipse.jface.text.TextSelection(rdoc, probeOffset, 0);
            }
            @Override public void setSelection(org.eclipse.jface.viewers.ISelection s) {}
            @Override public void addSelectionChangedListener(
                org.eclipse.jface.viewers.ISelectionChangedListener l) {}
            @Override public void removeSelectionChangedListener(
                org.eclipse.jface.viewers.ISelectionChangedListener l) {}
        };
        java.util.LinkedHashSet<Class<?>> ifaces = new java.util.LinkedHashSet<>();
        ifaces.add(ITextViewer.class);
        for (Class<?> c = real.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            java.util.Collections.addAll(ifaces, c.getInterfaces());
        java.lang.reflect.InvocationHandler h = (p, m, args) ->
        {
            String name = m.getName();
            int argc = m.getParameterCount();
            boolean offUi = org.eclipse.swt.widgets.Display.getCurrent() == null;
            if ("getSelectionProvider".equals(name) && argc == 0) //$NON-NLS-1$
                return fakeSel;
            if (offUi)
            {
                if ("getSelectedRange".equals(name) && argc == 0) //$NON-NLS-1$
                    return new org.eclipse.swt.graphics.Point(probeOffset, 0);
                // getTextWidget не заглушаем: ключ docEvent — сам виджет. После
                // warmBslDocumentListener computeIfAbsent его уже не трогает.
                if (("widgetOffset2ModelOffset".equals(name) //$NON-NLS-1$
                    || "modelOffset2WidgetOffset".equals(name)) //$NON-NLS-1$
                    && argc == 1 && args != null && args[0] instanceof Integer off)
                    return off;
                if ("getVisibleRegion".equals(name) && argc == 0) //$NON-NLS-1$
                    return new org.eclipse.jface.text.Region(0, rdoc.getLength());
            }
            try
            {
                return m.invoke(real, args);
            }
            catch (java.lang.reflect.InvocationTargetException ite)
            {
                Throwable c = ite.getCause() != null ? ite.getCause() : ite;
                if (offUi && (c instanceof org.eclipse.swt.SWTException
                    || c instanceof NullPointerException))
                {
                    return defaultOffUiViewerResult(m, probeOffset, rdoc);
                }
                throw c;
            }
        };
        ITextViewer proxy = (ITextViewer) java.lang.reflect.Proxy.newProxyInstance(
            real.getClass().getClassLoader(), ifaces.toArray(new Class<?>[0]), new MemberSelectionProxy(real, h));
        ICompletionProposal[] r = probeDelegateOnce(proxy, probeOffset);
        return unwrapProposals(r != null ? r : EMPTY);
    }

    /** Заглушка вместо SWT-вызова вьюера с рабочего потока. */
    private static Object defaultOffUiViewerResult(java.lang.reflect.Method m, int probeOffset,
                                                      IDocument doc)
    {
        Class<?> rt = m.getReturnType();
        if (rt == Void.TYPE)
            return null;
        if (rt == boolean.class || rt == Boolean.class)
            return Boolean.FALSE;
        if (rt == int.class || rt == Integer.class)
            return Integer.valueOf(0);
        if (rt == org.eclipse.swt.graphics.Point.class)
            return new org.eclipse.swt.graphics.Point(probeOffset, 0);
        if (rt == org.eclipse.jface.text.IRegion.class)
            return new org.eclipse.jface.text.Region(0, doc == null ? 0 : doc.getLength());
        return null;
    }

    /** Повторная догрузка member-access только при маленьком кэше, без readOnly на UI. */
    private void scheduleMemberAccessReload(ITextViewer viewer, int dotContextKey)
    {
        if (viewer == null)
            return;
        if (!SmartFilterTracker.getCurrentFilter().isEmpty())
            return;
        if (!shouldScheduleMemberReload(dotContextKey))
            return;
        if (fullListCache.length >= MIN_STABLE_MEMBER_CACHE)
            return;
        if (memberAccessReloadScheduledSeq == memberAccessReloadSeq)
            return;
        memberAccessReloadScheduledSeq = memberAccessReloadSeq;
        try
        {
            if (viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
                return;
            org.eclipse.swt.widgets.Display display = viewer.getTextWidget().getDisplay();
            final int seq = memberAccessReloadSeq;
            int[] delaysMs = { 0, 50, 150, 400 };
            for (int delay : delaysMs)
            {
                display.timerExec(delay, () -> retryMemberAccessLoad(viewer, dotContextKey, seq));
            }
        }
        catch (Exception ignored) {}
    }

    private void retryMemberAccessLoad(ITextViewer viewer, int dotContextKey, int seq)
    {
        try
        {
            if (seq != memberAccessReloadSeq)
                return;
            if (!shouldScheduleMemberReload(dotContextKey))
                return;
            IDocument doc = viewer.getDocument();
            int caret = resolveWidgetCaret(viewer);
            if (fullListContextKey != dotContextKey)
                return;
            if (!memberAccessReceiver(doc, caret).equals(fullListContextReceiver))
                return;
            if (fullListCache.length >= MIN_STABLE_MEMBER_CACHE)
                return;
            if (ReceiverTypeLabel.findMemberAccessDot(doc, caret) != dotContextKey)
                return;
            int prev = fullListCache.length;
            // Только зонд в dot+1 через selection-прокси. probeDelegateAtOffsets здесь
            // непригоден: он выбирает результат по размеру, не проверяя, что список вообще
            // member-access. Среди его offset есть getFilterOffset(assistant), который после
            // Backspace указывает на позицию до удаления — там делегат отдаёт корневой
            // контекст (замер: 1822 предложения против 11 членов «Запрос»), и «больше значит
            // лучше» выбирает именно его. У типов с < MIN_STABLE_MEMBER_CACHE членов ретрай
            // запускается всегда (условие выше), поэтому подмена была не случайной, а
            // систематической.
            captureMemberStockAtDot(viewer, dotContextKey);
            ICompletionProposal[] raw =
                memberStockFullListDot == dotContextKey ? memberStockFullList : EMPTY;
            if (raw == null || raw.length <= prev)
                return;
            captureMemberStockFullList(raw, dotContextKey);
            ContentAssistDebug.log("loadFullList member-access retry count=" + raw.length //$NON-NLS-1$
                + " prev=" + prev + " dot=" + dotContextKey); //$NON-NLS-1$ //$NON-NLS-2$
            assignFullListCache(unwrapProposals(raw));
            fullListReady = true;
            if (fullListCache.length >= MIN_STABLE_MEMBER_CACHE)
            {
                fullListComplete = true;
                memberAccessReloadScheduledSeq = memberAccessReloadSeq;
            }
            ContentAssistSessionReloader.refreshPopupIfOpen();
        }
        catch (Exception ignored) {}
    }

    /**
     * Каретка на момент вызова assist: {@code invocationOffset} от ContentAssistant
     * (позиция Ctrl+Space). {@code StyledText.getCaretOffset()} на первом вызове часто
     * отстаёт от неё.
     */
    static int resolveInvocationCaret(ITextViewer viewer, int invocationOffset)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int widget = resolveWidgetCaret(viewer);
        if (invocationOffset >= 0 && widget >= 0)
            return clampCaret(doc, Math.max(invocationOffset, widget));
        if (invocationOffset >= 0)
            return clampCaret(doc, invocationOffset);
        return widget >= 0 ? widget : 0;
    }

    /** Каретка в координатах документа (не StyledText / folding). */
    static int resolveWidgetCaret(ITextViewer viewer)
    {
        if (viewer == null)
            return -1;
        try
        {
            Point sel = viewer.getSelectedRange();
            int fromSel = -1;
            if (sel != null && sel.x >= 0)
                fromSel = sel.x + Math.max(0, sel.y);
            int fromWidget = -1;
            if (viewer.getTextWidget() != null)
            {
                int caret = viewer.getTextWidget().getCaretOffset();
                if (caret >= 0)
                    fromWidget = widgetToModelOffset(viewer, caret);
            }
            // После вставки «.» getSelectedRange иногда остаётся на букве (1628), а виджет
            // уже на 1629. Берём виджет только если он впереди и выделения нет — иначе
            // сломается обратный случай, когда виджет отстаёт от invocationOffset.
            if (fromSel >= 0 && (sel == null || sel.y == 0) && fromWidget > fromSel)
                return fromWidget;
            if (fromSel >= 0)
                return fromSel;
            if (fromWidget >= 0)
                return fromWidget;
        }
        catch (Exception ignored) {}
        return -1;
    }

    static int widgetToModelOffset(ITextViewer viewer, int widgetOffset)
    {
        if (widgetOffset < 0 || viewer == null)
            return widgetOffset;
        if (viewer instanceof ITextViewerExtension5 ext5)
        {
            int mapped = ext5.widgetOffset2ModelOffset(widgetOffset);
            if (mapped >= 0)
                return mapped;
        }
        return widgetOffset;
    }

    static int resolveSessionCaret(ContentAssistant assistant, ITextViewer viewer)
    {
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        int best = -1;
        int widget = resolveWidgetCaret(viewer);
        if (widget >= 0)
            best = widget;
        // Отключил грубую ошибку - брать старую позицию открытия окна автодополнения здесь нельзя!
//        if (assistant != null)
//        {
//            int completion = ContentAssistPopupSync.getLastCompletionOffset(assistant);
//            if (completion >= 0)
//                best = Math.max(best, completion);
//            int inv = ContentAssistPopupSync.getInvocationOffset(assistant);
//            if (inv >= 0)
//                best = Math.max(best, inv);
//        }
        return best >= 0 ? clampCaret(doc, best) : 0;
    }

    /**
     * Полный список при smart-фильтре и пустом префиксе: порядок delegate с индексами.
     */
    private ICompletionProposal[] buildDelegateOrderedList(ICompletionProposal[] raw)
    {
        return buildDelegateOrderedList(raw, false);
    }

    private ICompletionProposal[] buildDelegateOrderedList(ICompletionProposal[] raw, boolean deferExpectedType)
    {
        if (isSortDirectionList(raw))
            return filterSortDirections(raw, "");
        {
        if (raw == null || raw.length == 0)
            return EMPTY;

        // Пустой префикс: премия контекста впереди, внутри равной премии — порядок EDT. Номер
        // строки EDT сохраняется — по нему досортировывает и штатный sorter окна.
        ensureContextPremiums(raw, deferExpectedType);
        // Слова, которых нет у EDT (генераторы, конструкции, копии строк выше), — в конец, дальше по премии
        ICompletionProposal[] list = BslExpectedTypePremiums.withAddedWords(raw);
        Integer[] order = new Integer[list.length];
        for (int i = 0; i < list.length; i++)
            order[i] = Integer.valueOf(i);
        if ((BslExpectedTypePremiums.hasPremiums() || BslQueryLiteralSupport.hasPremiums(list))
            && !irProposalsActiveForCurrentContext())
            Arrays.sort(order, (a, b) -> comparePremiums(list[a.intValue()], list[b.intValue()]));
        // Значения строкового литерала приходят из нескольких источников, каждый отсортирован отдельно:
        // при равных премиях — общий алфавит. Новый номер строки, иначе штатный sorter вернёт прежний порядок.
        boolean alphabetical = isLiteralValueListContext();
        if (alphabetical)
            Arrays.sort(order, (a, b) ->
            {
                int byPremium = comparePremiums(list[a.intValue()], list[b.intValue()]);
                return byPremium != 0 ? byPremium : compareDisplayStrings(list[a.intValue()], list[b.intValue()]);
            });
        ICompletionProposal[] result = new ICompletionProposal[list.length];
        for (int i = 0; i < list.length; i++)
        {
            int index = order[i].intValue();
            result[i] = wrapProposal(unwrapProposal(list[index]), alphabetical ? i : index);
        }
        return result;
        }
    }

    /** Строковый литерал (не запрос) в месте расчёта списка. */
    private static boolean isLiteralValueListContext()
    {
        IDocument doc = GHOST_DOC.get();
        Integer ghostCaret = GHOST_CARET.get();
        ISourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
        int caret;
        if (doc != null && ghostCaret != null)
            caret = ghostCaret.intValue();
        else
        {
            doc = viewer != null ? viewer.getDocument() : null;
            caret = resolveWidgetCaret(viewer);
        }
        return doc != null && caret >= 0 && viewer != null && isStringLiteralAssistContext(viewer, caret)
            && BslQueryLiteralSupport.segmentKeyAt(doc, caret) < 0;
    }

    /**
     * Снимок премий ожидаемого типа ({@link BslExpectedTypePremiums}) для сортируемого списка; документ и
     * каретка — как у {@link #dropTypedIdentifierGhostInPlace}.
     */
    private static void ensureContextPremiums(ICompletionProposal[] list, boolean deferExpectedType)
    {
        IDocument doc = GHOST_DOC.get();
        Integer ghostCaret = GHOST_CARET.get();
        int caret;
        if (doc != null && ghostCaret != null)
            caret = ghostCaret.intValue();
        else
        {
            ISourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
            doc = viewer != null ? viewer.getDocument() : null;
            caret = resolveWidgetCaret(viewer);
        }
        BslExpectedTypePremiums.ensure(doc, caret, list, deferExpectedType);
    }

    /** Полный список при выключенном smart-фильтре: все элементы, алфавит (legacy). */
    private ICompletionProposal[] buildUnfilteredList(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;

        List<ICompletionProposal> list = new ArrayList<>(raw.length);
        for (ICompletionProposal p : raw)
            list.add(unwrapProposal(p));
        list.sort((a, b) -> compareDisplayStrings(a, b));

        ICompletionProposal[] result = new ICompletionProposal[list.size()];
        for (int i = 0; i < list.size(); i++)
            result[i] = wrapProposal(list.get(i));
        return result;
    }

    /** Полный кэш, обёрнутый для штатного {@code validate} + {@link SmartCodeProposalSorter}. */
    private ICompletionProposal[] buildWrappedList(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;

        ICompletionProposal[] result = new ICompletionProposal[raw.length];
        for (int i = 0; i < raw.length; i++)
            result[i] = wrapProposal(unwrapProposal(raw[i]));
        return result;
    }

    /** Штатный префиксный фильтр EDT: {@code validate} или {@code isValidFor} у delegate. */
    static boolean matchesStockDelegateFilter(ICompletionProposal proposal,
                                              IDocument document, int offset,
                                              DocumentEvent event)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        // Тот же режим выделения, что в proposalMatchesFilter: текст выделения —
        // аргумент генератора, а не префикс его названия. Правило действует и без smart.
        SourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
        if (hasTextSelection(viewer))
        {
            return raw instanceof BslAddedWordProposal;
        }
        if (raw instanceof IrCompletionProposal ir)
            return matchesIrStockPrefixFilter(ir, document, offset, event);
        if (raw instanceof BslAddedWordProposal added)
        {
            // validate() этого предложения возвращается в proposalMatchesFilter: вызываем отбор напрямую.
            boolean matches = matchesStockPrefixFilter(added.getWord(), document, offset, event);
            return matches;
        }
        if (raw instanceof SmartCompletionProposal)
            return true;
        if (raw instanceof ICompletionProposalExtension2)
            return ((ICompletionProposalExtension2) raw).validate(document, offset, event);
        if (raw instanceof ICompletionProposalExtension)
            return ((ICompletionProposalExtension) raw).isValidFor(document, offset);
        return true;
    }

    /** Prefix match для ИР при выключенном smart-фильтре (без рекурсии через validate). */
    private static boolean matchesIrStockPrefixFilter(IrCompletionProposal ir, IDocument document,
        int offset, DocumentEvent event)
    {
        if (ir == null)
            return false;
        String name = ir.getWordValue();
        if (name == null || name.isEmpty())
            name = ir.getFilterName();
        return matchesStockPrefixFilter(name, document, offset, event);
    }

    /** Префиксный отбор собственных предложений без повторного вызова их validate. */
    private static boolean matchesStockPrefixFilter(String name, IDocument document,
        int offset, DocumentEvent event)
    {
        int caret = resolveFilterCaret(document, offset, event);
        String prefix = document != null && caret >= 0
            ? computeIdentifierFilter(document, caret) : ""; //$NON-NLS-1$
        if (prefix.isEmpty())
        {
            String tracked = SmartFilterTracker.getCurrentFilter();
            if (tracked != null && !tracked.isEmpty())
                prefix = tracked;
        }
        if (prefix.isEmpty())
            return true;
        if (name == null || name.isEmpty())
            return false;
        return name.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    /** Штатный префиксный отбор для popup при выключенном smart-фильтре (без повторного {@code fFilterRunnable}). */
    static ICompletionProposal[] filterStockDelegateProposals(ITextViewer viewer, int caret,
                                                                ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return EMPTY;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        if (doc == null || caret < 0)
            return raw;
        List<ICompletionProposal> kept = new ArrayList<>(raw.length);
        for (ICompletionProposal p : raw)
        {
            if (matchesStockDelegateFilter(p, doc, caret, null))
                kept.add(p);
        }
        return kept.isEmpty() ? EMPTY : kept.toArray(new ICompletionProposal[kept.size()]);
    }

    private static ICompletionProposal wrapProposal(ICompletionProposal proposal)
    {
        return wrapProposal(proposal, -1);
    }

    /**
     * Обёртка строки, ставшей видимой без нашей обёртки: та же на каждой перефильтровке (сравнение порядка).
     * Значение — слабая ссылка: обёртка держит свою строку, сильная ссылка не дала бы записи уйти.
     */
    private static final Map<ICompletionProposal, java.lang.ref.WeakReference<SmartCompletionProposal>> SIDE_HINT_WRAPPERS =
        Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * Боковую подсказку плагина (описание, «Приемник», замечание о типе) даёт только
     * {@link SmartCompletionProposal}. При снятом флажке «Фильтр» строки штатного списка доходят до окна
     * без обёртки — оборачиваем; фильтр обёртки при снятом флажке штатный ({@link #proposalMatchesFilter}).
     */
    static List<ICompletionProposal> wrapForSideHint(List<ICompletionProposal> list)
    {
        if (list == null || !ComfortSettings.isReplaceListFiltersEnabled())
            return list;
        List<ICompletionProposal> out = null;
        for (int i = 0; i < list.size(); i++)
        {
            ICompletionProposal p = list.get(i);
            ICompletionProposal wrapped = sideHintWrapper(p);
            if (wrapped != p && out == null)
                out = new ArrayList<>(list.subList(0, i));
            if (out != null)
                out.add(wrapped);
        }
        return out != null ? out : list;
    }

    static ICompletionProposal[] wrapForSideHint(ICompletionProposal[] proposals)
    {
        if (proposals == null || !ComfortSettings.isReplaceListFiltersEnabled())
            return proposals;
        List<ICompletionProposal> list = Arrays.asList(proposals);
        List<ICompletionProposal> out = wrapForSideHint(list);
        return out == list ? proposals : out.toArray(new ICompletionProposal[0]);
    }

    private static ICompletionProposal sideHintWrapper(ICompletionProposal p)
    {
        if (p == null || p instanceof SmartCompletionProposal || p instanceof BslAddedWordProposal
            || NaparnikAssistRow.isRow(p) || isEmptyPlaceholderProposal(p))
            return p;
        synchronized (SIDE_HINT_WRAPPERS)
        {
            java.lang.ref.WeakReference<SmartCompletionProposal> ref = SIDE_HINT_WRAPPERS.get(p);
            SmartCompletionProposal wrapper = ref != null ? ref.get() : null;
            if (wrapper == null)
            {
                wrapper = new SmartCompletionProposal(p, -1);
                SIDE_HINT_WRAPPERS.put(p, new java.lang.ref.WeakReference<>(wrapper));
            }
            return wrapper;
        }
    }

    private static ICompletionProposal wrapProposal(ICompletionProposal proposal, int delegateOrder)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw == null)
            return proposal;
        if (raw instanceof SmartCompletionProposal || raw instanceof BslAddedWordProposal)
            return raw;
        if (proposal instanceof SmartCompletionProposal wrapped
            && wrapped.getDelegate() == raw
            && (delegateOrder < 0 || wrapped.getDelegateOrder() == delegateOrder))
            return proposal;
        // Обрезка слотов конструктора — только в bindSelectedFakeCtorBeforeApply.
        // trimIfNeeded здесь ждёт замок документа на каждом пункте списка (большой модуль:
        // wrapMs ≈ blkMs секунды на каждую букву).
        return new SmartCompletionProposal(raw, delegateOrder);
    }

    /** Перед apply конструктора — FakeCtor выбранной перегрузки в DataEvent. */
    static void bindCtorFakeCtorBeforeApply(ICompletionProposal proposal)
    {
        bindCtorFakeCtorBeforeApply(proposal, null);
    }

    static void bindCtorFakeCtorBeforeApply(ICompletionProposal proposal, IDocument document)
    {
        CtorMinParamsInsert.bindSelectedFakeCtorBeforeApply(proposal, document);
    }

    /** Набор параметров выбранного пункта списка: {@code FakeCtor}, {@code ParamSet} или {@code null}. */
    static EObject selectedSignature(ICompletionProposal proposal)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        return raw instanceof ConfigurableCompletionProposal cp ? CtorMinParamsInsert.readSignatureObject(cp) : null;
    }

    /** Число параметров сигнатуры выбранного пункта списка; {@code -1} — сигнатура неизвестна. */
    static int selectedSignatureParamCount(ICompletionProposal proposal)
    {
        return CtorMinParamsInsert.signatureSlotHint(selectedSignature(proposal));
    }

    /**
     * Текст вставки EDT-{@code apply}: {@code CustomBslConfigurableCompletionProposal}
     * берёт {@code initialReplacementContent}, не {@code setReplacementString}.
     */
    static void writeReplacementContent(ConfigurableCompletionProposal cp, String newRepl)
    {
        if (cp == null || newRepl == null)
            return;
        cp.setReplacementString(newRepl);
        CtorMinParamsInsert.syncInitialReplacementContent(cp, newRepl);
    }

    /** Страховка в documentAboutToBeChanged: ключ DataEvent = фактический текст вставки. */
    static void ensureCtorDataEventForInsert(DocumentEvent event)
    {
        CtorMinParamsInsert.ensureDataEventForInsert(event);
    }

    static void clearCtorPendingApplyState()
    {
        CtorMinParamsInsert.clearPendingApplyState();
    }

    /** Только для {@link #computeForPopupRefresh} — не для штатного keystroke path. */
    private ICompletionProposal[] filterAndSort(ICompletionProposal[] raw, String filter)
    {
        return filterAndSort(raw, filter, false);
    }

    private ICompletionProposal[] filterAndSort(ICompletionProposal[] raw, String filter, boolean deferExpectedType)
    {
        if (isSortDirectionList(raw))
            return filterSortDirections(raw, filter);
        if (raw == null || raw.length == 0)
        return EMPTY;

        long t0 = System.nanoTime();
        boolean dropGhost = true;
        java.lang.management.ThreadMXBean mx =
        java.lang.management.ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        if (mx.isThreadCpuTimeSupported() && !mx.isThreadCpuTimeEnabled())
        mx.setThreadCpuTimeEnabled(true);
        if (mx.isThreadContentionMonitoringSupported() && !mx.isThreadContentionMonitoringEnabled())
        mx.setThreadContentionMonitoringEnabled(true);
        long cpu0 = mx.isThreadCpuTimeEnabled() ? mx.getCurrentThreadCpuTime() : -1L;
        java.lang.management.ThreadInfo ti0 = mx.getThreadInfo(tid);
        long blk0 = ti0 != null ? ti0.getBlockedTime() : -1L;
        long wait0 = ti0 != null ? ti0.getWaitedTime() : -1L;
        int wrappedN = 0;
        Map<String, Integer> classHist = new LinkedHashMap<>();
        for (ICompletionProposal p : raw)
        {
        if (p instanceof SmartCompletionProposal)
            wrappedN++;
        ICompletionProposal u = unwrapProposal(p);
        String cn = u == null ? "null" : u.getClass().getSimpleName(); //$NON-NLS-1$
        classHist.merge(cn, 1, Integer::sum);
        }
        StringBuilder classes = new StringBuilder();
        for (Map.Entry<String, Integer> e : classHist.entrySet())
        {
        if (classes.length() > 0)
            classes.append(',');
        classes.append(e.getKey()).append(':').append(e.getValue());
        }
        long scoreMs = -1L;
        long ghostMs = -1L;
        long sortMs = -1L;
        long wrapMs = -1L;
        long firstNs = -1L;
        long maxItemNs = 0L;
        long maxDispNs = 0L;
        long maxMatchNs = 0L;
        int maxIdx = -1;
        int maxDispLen = -1;
        int slowItems = 0;
        String maxClass = ""; //$NON-NLS-1$
        String maxDisp = ""; //$NON-NLS-1$
        ICompletionProposal[] result = EMPTY;
        try
        {
        ensureContextPremiums(raw, deferExpectedType);
        raw = BslExpectedTypePremiums.withAddedWords(raw);
        SmartCodeMatcher matcher = new SmartCodeMatcher(filter);
        List<ICompletionProposal> filtered = new ArrayList<>(raw.length);
        long tScore = System.nanoTime();
        for (int i = 0; i < raw.length; i++)
        {
            ICompletionProposal p = raw[i];
            long i0 = System.nanoTime();
            ICompletionProposal unwrapped = unwrapProposal(p);
            long tDisp = System.nanoTime();
            String display = displayString(unwrapped);
            long dispNs = System.nanoTime() - tDisp;
            int score = 0;
            long tMatch = System.nanoTime();
            if (display != null && !display.isEmpty())
            {
                String name = filterMatchName(p);
                if (!name.isEmpty())
                {
                    int nameScore = namePremium(matcher, p, name);
                    if (nameScore > 0)
                        score = nameScore * NAME_WEIGHT
                            + matcher.computeParamPremium(display) * PARAM_WEIGHT;
                }
            }
            long matchNs = System.nanoTime() - tMatch;
            long iNs = System.nanoTime() - i0;
            if (firstNs < 0)
                firstNs = iNs;
            if (dispNs > maxDispNs)
                maxDispNs = dispNs;
            if (matchNs > maxMatchNs)
                maxMatchNs = matchNs;
            if (iNs > maxItemNs)
            {
                maxItemNs = iNs;
                maxIdx = i;
                maxClass = unwrapped == null ? "null" : unwrapped.getClass().getSimpleName(); //$NON-NLS-1$
                maxDispLen = display == null ? -1 : display.length();
                maxDisp = clipLogDisplay(display);
            }
            if (iNs >= 5_000_000L)
            {
                slowItems++;
                // #region agent log
                uiBlockLog("filterAndSort.item", "i=" + i //$NON-NLS-1$ //$NON-NLS-2$
                    + " ms=" + (iNs / 1_000_000L) //$NON-NLS-1$
                    + " dispMs=" + (dispNs / 1_000_000L) //$NON-NLS-1$
                    + " matchMs=" + (matchNs / 1_000_000L) //$NON-NLS-1$
                    + " cls=" + (unwrapped == null ? "null" : unwrapped.getClass().getSimpleName()) //$NON-NLS-1$ //$NON-NLS-2$
                    + " dispLen=" + (display == null ? -1 : display.length()) //$NON-NLS-1$
                    + " disp=\"" + clipLogDisplay(display) + "\""); //$NON-NLS-1$ //$NON-NLS-2$
                // #endregion
            }
            if (score > 0)
                filtered.add(unwrapped);
        }
        scoreMs = (System.nanoTime() - tScore) / 1_000_000L;
        if (filtered.isEmpty())
        {
            return EMPTY;
        }

        long tGhost = System.nanoTime();
        dropTypedIdentifierGhostInPlace(filtered);
        ghostMs = (System.nanoTime() - tGhost) / 1_000_000L;
        if (filtered.isEmpty())
            return EMPTY;
        // Сюда список приходит мимо collapseOptionalEdtOverlapsArray (кэш полного списка):
        // перегрузки одной сигнатуры схлопываем на отфильтрованном срезе.
        List<ICompletionProposal> collapsed = collapseSameNameOverlaps(filtered);
        if (collapsed != filtered)
        {
            filtered.clear();
            filtered.addAll(collapsed);
        }

        Integer[] idx = new Integer[filtered.size()];
        for (int i = 0; i < idx.length; i++)
            idx[i] = i;
        long tSort = System.nanoTime();
        {
            Arrays.sort(idx, (a, b) -> compareProposals(matcher,
                filtered.get(a), filtered.get(b)));
        }
        sortMs = (System.nanoTime() - tSort) / 1_000_000L;

        result = new ICompletionProposal[idx.length];
        long tWrap = System.nanoTime();
        for (int i = 0; i < idx.length; i++)
        {
            ICompletionProposal p = filtered.get(idx[i]);
            int order = delegateOrderOf(p);
            result[i] = wrapProposal(p, order >= 0 ? order : idx[i]);
        }
        wrapMs = (System.nanoTime() - tWrap) / 1_000_000L;
        return result;
        }
        catch (RuntimeException ex)
        {
        uiBlockLogThrowable("filterAndSort.crash", ex); //$NON-NLS-1$
        return EMPTY;
        }
        catch (StackOverflowError t)
        {
        uiBlockLogThrowable("filterAndSort.crash", t); //$NON-NLS-1$
        return EMPTY;
        }
        finally
        {
        long cpu1 = mx.isThreadCpuTimeEnabled() ? mx.getCurrentThreadCpuTime() : -1L;
        java.lang.management.ThreadInfo ti1 = mx.getThreadInfo(tid);
        long blk1 = ti1 != null ? ti1.getBlockedTime() : -1L;
        long wait1 = ti1 != null ? ti1.getWaitedTime() : -1L;
        long cpuMs = cpu0 >= 0 && cpu1 >= 0 ? (cpu1 - cpu0) / 1_000_000L : -1L;
        long blkMs = blk0 >= 0 && blk1 >= 0 ? blk1 - blk0 : -1L;
        long waitMs = wait0 >= 0 && wait1 >= 0 ? wait1 - wait0 : -1L;
        // #region agent log
        uiBlockLog("filterAndSort", "ms=" + ((System.nanoTime() - t0) / 1_000_000L) //$NON-NLS-1$ //$NON-NLS-2$
            + " cpuMs=" + cpuMs + " blkMs=" + blkMs + " waitMs=" + waitMs //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " scoreMs=" + scoreMs + " ghostMs=" + ghostMs //$NON-NLS-1$ //$NON-NLS-2$
            + " sortMs=" + sortMs + " wrapMs=" + wrapMs //$NON-NLS-1$ //$NON-NLS-2$
            + " firstMs=" + (firstNs < 0 ? -1L : firstNs / 1_000_000L) //$NON-NLS-1$
            + " maxItemMs=" + (maxItemNs / 1_000_000L) //$NON-NLS-1$
            + " maxDispMs=" + (maxDispNs / 1_000_000L) //$NON-NLS-1$
            + " maxMatchMs=" + (maxMatchNs / 1_000_000L) //$NON-NLS-1$
            + " maxIdx=" + maxIdx + " maxCls=" + maxClass //$NON-NLS-1$ //$NON-NLS-2$
            + " maxDispLen=" + maxDispLen + " maxDisp=\"" + maxDisp + "\"" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " slowItems=" + slowItems //$NON-NLS-1$
            + " in=" + raw.length + " n=" + result.length //$NON-NLS-1$ //$NON-NLS-2$
            + " wrapped=" + wrappedN //$NON-NLS-1$
            + " dropGhost=" + dropGhost + " filter=" + filter //$NON-NLS-1$ //$NON-NLS-2$
            + " classes=" + classes //$NON-NLS-1$
            + " caller=" + uiBlockCaller()); //$NON-NLS-1$
        // #endregion
        }

    }

    private static String clipLogDisplay(String display)
    {
        if (display == null || display.isEmpty())
            return ""; //$NON-NLS-1$
        String s = display.replace('\r', ' ').replace('\n', ' ').replace('"', '\'');
        return s.length() > 80 ? s.substring(0, 80) : s;
    }

    /**
     * EDT ({@code BslProposalProvider.getSortedLocalVariable}) кладёт в список все
     * {@link ImplicitVariable} метода. Реконсилер вешает неявную переменную и на недописанное
     * слово у каретки ({@code SimpleStatement} без {@code =}, см.
     * {@link BslEditorHighlighting#isImplicitVariableCreationSite}). Умный фильтр ставит точное
     * совпадение первым — Enter вставляет обрывок.
     * <p>Убираем предложение только если это новая неявная переменная, чьё определяющее
     * обращение ({@code eContainer}) — узел у каретки, и это не место создания
     * ({@code Перем} / присваивание / цикл). Повторное обращение (каретка не на
     * {@code eContainer}) не трогаем.
     */
    private static ICompletionProposal[] dropTypedIdentifierGhost(ICompletionProposal[] raw)
    {
        if (raw == null || raw.length == 0)
            return raw == null ? EMPTY : raw;
        List<ICompletionProposal> list = new ArrayList<>(raw.length);
        Collections.addAll(list, raw);
        dropTypedIdentifierGhostInPlace(list);
        if (list.size() == raw.length)
            return raw;
        return list.isEmpty() ? EMPTY : list.toArray(new ICompletionProposal[0]);
    }

    private static void dropTypedIdentifierGhostInPlace(List<ICompletionProposal> list)
    {
        int before = list == null ? 0 : list.size();
        try
        {
            if (list == null || list.isEmpty())
                return;
            IDocument doc = GHOST_DOC.get();
            Integer ghostCaret = GHOST_CARET.get();
            int caret;
            if (doc != null && ghostCaret != null)
                caret = ghostCaret.intValue();
            else
            {
                ISourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
                doc = viewer != null ? viewer.getDocument() : null;
                caret = resolveWidgetCaret(viewer);
            }
            String typed = identifierAtCaret(doc, caret);
            if (typed.isEmpty())
                return;
            // Без точного совпадения удалять нечего: AST и ленивые ссылки не нужны.
            boolean hasCandidate = false;
            for (ICompletionProposal proposal : list)
            {
                ICompletionProposal raw = unwrapProposal(proposal);
                if (raw != null && typed.equals(filterMatchName(raw))
                    && isNoOpReplacement(raw, typed))
                {
                    hasCandidate = true;
                    break;
                }
            }
            if (!hasCandidate)
                return;
            ImplicitVariable phantom = phantomImplicitAtCaret(list, doc, caret, typed);
            list.removeIf(p -> isTypedIdentifierGhost(p, typed, caret, phantom));
        }
        catch (StackOverflowError t)
        {
            uiBlockLogThrowable("ghost.drop.soe", t); //$NON-NLS-1$
        }
    }

    private static boolean isTypedIdentifierGhost(ICompletionProposal proposal, String typed,
        int caret, ImplicitVariable phantomAtCaret)
    {
        ICompletionProposal raw = unwrapProposal(proposal);
        if (raw == null || typed == null || typed.isEmpty() || caret < 0)
            return false;
        if (!typed.equals(filterMatchName(raw)))
            return false;
        if (!isNoOpReplacement(raw, typed))
            return false;
        ImplicitVariable variable = implicitVariableOf(raw);
        if (variable == null)
            variable = phantomAtCaret;
        if (variable == null || !typed.equals(variable.getName()))
            return false;
        StaticFeatureAccess access = uniqueAccessAtCaret(variable, caret);
        if (access == null)
            return false;
        return !BslEditorHighlighting.isImplicitVariableCreationSite(access);
    }

    private static boolean isNoOpReplacement(ICompletionProposal raw, String typed)
    {
        if (!(raw instanceof ConfigurableCompletionProposal cp))
            return true;
        String repl = cp.getReplacementString();
        if (repl == null || repl.isEmpty())
            return true;
        return typed.equals(repl);
    }

    private static ImplicitVariable implicitVariableOf(ICompletionProposal raw)
    {
        if (!(raw instanceof ConfigurableCompletionProposal))
            return null;
        Object additional = Global.getField(raw, "additionalProposalInfo"); //$NON-NLS-1$
        if (additional instanceof EObject object && object.eIsProxy())
            return null;
        if (additional instanceof ImplicitVariable variable)
            return variable;
        if (additional instanceof StaticFeatureAccess access)
            return access.getImplicitVariable();
        return null;
    }

    /**
     * Неявная переменная недописанного слова у каретки. Нужна, когда у самого предложения
     * нет {@code additionalProposalInfo} (штатный список имён из
     * {@code getSortedLocalVariable}). Ресурс — у соседнего предложения или из документа
     * через {@code readOnlyPeekAst} (без notify и без отмены reconciler).
     */
    private static ImplicitVariable phantomImplicitAtCaret(List<ICompletionProposal> list,
        IDocument doc, int caret, String typed)
    {
        if (caret < 0 || typed == null || typed.isEmpty())
            return null;
        ImplicitVariable fromList = phantomFromResource(xtextResourceFrom(list), caret, typed);
        if (fromList != null)
            return fromList;
        if (!(doc instanceof IXtextDocument xdoc))
            return null;
        try
        {
            return ContentAssistSessionReloader.readOnlyPeekAst(xdoc,
                resource -> phantomFromResource(resource, caret, typed));
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private static ImplicitVariable phantomFromResource(XtextResource resource, int caret,
        String typed)
    {
        if (resource == null || caret < 0 || typed == null || typed.isEmpty())
            return null;
        try
        {
            EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
            EObject obj = BslNodeLookup.containedAt(helper, resource, caret);
            if (obj == null && caret > 0)
                obj = BslNodeLookup.containedAt(helper, resource, caret - 1);
            Set<EObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            while (obj != null && !obj.eIsProxy() && !(obj instanceof StaticFeatureAccess)
                && seen.add(obj))
                obj = ghostBasicContainer(obj);
            if (!(obj instanceof StaticFeatureAccess access) || access.eIsProxy()
                || ghostBasicContainer(access) == null)
                return null;
            ImplicitVariable variable = access.getImplicitVariable();
            if (variable == null || !typed.equals(variable.getName()))
                return null;
            if (uniqueAccessAtCaret(variable, caret) == null)
                return null;
            if (BslEditorHighlighting.isImplicitVariableCreationSite(access))
                return null;
            return variable;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private static XtextResource xtextResourceFrom(List<ICompletionProposal> list)
    {
        if (list == null)
            return null;
        for (ICompletionProposal proposal : list)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (!(raw instanceof ConfigurableCompletionProposal))
                continue;
            Object additional = Global.getField(raw, "additionalProposalInfo"); //$NON-NLS-1$
            InternalEObject object = additional instanceof InternalEObject e ? e : null;
            Set<InternalEObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            while (object != null && !object.eIsProxy() && seen.add(object))
            {
                if (object.eDirectResource() instanceof XtextResource resource)
                    return resource;
                object = ghostBasicContainer(object);
            }
        }
        return null;
    }

    /**
     * Определяющее обращение неявной переменной покрывает каретку.
     * {@code null} — это не первое обращение (есть другие: {@code eContainer} — другой узел)
     * или разобрать не удалось.
     */
    private static StaticFeatureAccess uniqueAccessAtCaret(ImplicitVariable variable, int caret)
    {
        if (variable == null || variable.eIsProxy())
            return null;
        EObject container = ghostBasicContainer(variable);
        if (!(container instanceof StaticFeatureAccess access)
            || ghostBasicContainer(access) == null)
            return null;
        if (!nodeCoversCaret(access, caret))
            return null;
        return access;
    }

    /**
     * Только уже загруженный родитель. eContainer() резолвит proxy родителя и может
     * повторно войти в installProxiesForBlock (ghost.drop.soe на большом модуле).
     */
    private static InternalEObject ghostBasicContainer(EObject object)
    {
        if (!(object instanceof InternalEObject internal) || object.eIsProxy())
            return null;
        InternalEObject parent = internal.eInternalContainer();
        return parent == null || parent.eIsProxy() ? null : parent;
    }

    private static boolean nodeCoversCaret(EObject object, int caret)
    {
        if (object == null || caret < 0)
            return false;
        ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
        if (node == null)
            node = NodeModelUtils.getNode(object);
        if (node == null)
            return false;
        return caret >= node.getOffset() && caret <= node.getEndOffset();
    }

    private static String identifierAtCaret(IDocument doc, int caret)
    {
        int[] range = identifierRangeAtCaret(doc, caret);
        if (range == null)
            return ""; //$NON-NLS-1$
        try
        {
            return doc.get(range[0], range[1] - range[0]);
        }
        catch (Exception ignored)
        {
            return ""; //$NON-NLS-1$
        }
    }

    private static int[] identifierRangeAtCaret(IDocument doc, int caret)
    {
        try
        {
            if (doc == null || caret < 0)
                return null;
            int len = doc.getLength();
            int start = Math.min(caret, len);
            while (start > 0 && isFilterChar(doc.getChar(start - 1)))
                start--;
            int end = Math.min(caret, len);
            while (end < len && isFilterChar(doc.getChar(end)))
                end++;
            if (start >= end)
                return null;
            return new int[] { start, end };
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    static int computeScore(SmartCodeMatcher matcher, ICompletionProposal proposal)
    {
        if (matcher.isEmpty)
            return 1;
        String display = displayString(unwrapProposal(proposal));
        if (display == null || display.isEmpty())
            return 0;
        String name = filterMatchName(proposal);
        if (name.isEmpty())
            return 0;
        int nameScore = namePremium(matcher, proposal, name);
        if (nameScore <= 0)
            return 0;
        return nameScore * NAME_WEIGHT + matcher.computeParamPremium(display) * PARAM_WEIGHT;
    }

    static ICompletionProposal unwrapProposal(ICompletionProposal proposal)
    {
        ICompletionProposal start = proposal;
        int depth = 0;
        while (proposal instanceof SmartCompletionProposal)
        {
            ICompletionProposal next = ((SmartCompletionProposal) proposal).getDelegate();
            if (next == null || next == proposal || next == start || ++depth > 8)
                return next == null || next == proposal || next == start ? start : next;
            proposal = next;
        }
        return proposal;
    }

    /**
     * В литерале вводится имя реального типа, а имя шаблонного («ДокументОбъектИмяДокумента») не его
     * начало — такие строки убираются. В комментарии шаблонный тип допустим.
     */
    static ICompletionProposal[] dropTemplateTypesInLiteral(ITextViewer viewer, int caret,
        ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0 || caret < 0
            || !isStringLiteralAssistContext(viewer, caret) || isCommentAssistContext(viewer, caret))
            return proposals;
        ICompletionProposal[] result = Arrays.stream(proposals)
            .filter(p -> p == null || !PlatformTemplateTypes.isTemplateName(filterMatchName(p)))
            .toArray(ICompletionProposal[]::new);
        return result.length == proposals.length ? proposals : result;
    }

    private static ICompletionProposal[] unwrapProposals(ICompletionProposal[] raw)
    {
        ICompletionProposal[] result = new ICompletionProposal[raw.length];
        for (int i = 0; i < raw.length; i++)
            result[i] = unwrapProposal(raw[i]);
        return result;
    }

    public static int compareProposals(SmartCodeMatcher matcher,
                                       ICompletionProposal p1,
                                       ICompletionProposal p2)
    {
        Integer directionOrder = compareSortDirections(p1, p2);
        if (directionOrder != null)
            return directionOrder.intValue();
        int n1 = computeNameScore(matcher, p1);
        int n2 = computeNameScore(matcher, p2);
        if (n1 != n2)
            return Integer.compare(n2, n1);

        // Премия контекста (ожидаемый тип) — сразу за рейтингом фильтра; при словах ИР ранжирует ИР.
        if (!irProposalsActiveForCurrentContext())
        {
            int byPremium = comparePremiums(p1, p2);
            if (byPremium != 0)
                return byPremium;
        }

        int o1 = delegateOrderOf(p1);
        int o2 = delegateOrderOf(p2);
        if (o1 >= 0 && o2 >= 0)
        {
            int byOrder = Integer.compare(o1, o2);
            if (byOrder != 0)
                return byOrder;
            return compareDisplayStrings(p1, p2);
        }

        int pr1 = resolveNativePriority(p1);
        int pr2 = resolveNativePriority(p2);
        if (pr1 != pr2)
            return Integer.compare(pr2, pr1);

        if (matcher.isEmpty)
            return compareDelegateOrder(p1, p2);
        return compareDisplayStrings(p1, p2);
    }

    /**
     * Порядок по премии контекста: больше — выше; при равной премии слово, добавленное под место
     * ({@link BslAddedWordProposal}: генератор, конструкция, выражение под ожидаемый тип), — выше строки EDT:
     * его добавляют именно потому, что здесь его выбор вероятнее.
     */
    private static int comparePremiums(ICompletionProposal p1, ICompletionProposal p2)
    {
        int c1 = BslExpectedTypePremiums.premiumOf(p1);
        int c2 = BslExpectedTypePremiums.premiumOf(p2);
        if (c1 != c2)
            return Integer.compare(c2, c1);
        boolean added1 = unwrapProposal(p1) instanceof BslAddedWordProposal word1 && !word1.isRankedWithStock();
        boolean added2 = unwrapProposal(p2) instanceof BslAddedWordProposal word2 && !word2.isRankedWithStock();
        if (added1 != added2)
            return added1 ? -1 : 1;
        // При равных премиях «Истина» выше «Ложь», независимо от исходного порядка EDT.
        // Отдельный ключ для всех строк сохраняет транзитивность компаратора.
        boolean true1 = "Истина".equalsIgnoreCase(filterMatchName(p1)) //$NON-NLS-1$
            || "True".equalsIgnoreCase(filterMatchName(p1)); //$NON-NLS-1$
        boolean true2 = "Истина".equalsIgnoreCase(filterMatchName(p2)) //$NON-NLS-1$
            || "True".equalsIgnoreCase(filterMatchName(p2)); //$NON-NLS-1$
        return true1 == true2 ? 0 : true1 ? -1 : 1;
    }

    static int computeNameScore(SmartCodeMatcher matcher, ICompletionProposal proposal)
    {
        if (matcher.isEmpty)
            return 1;
        String name = filterMatchName(proposal);
        if (name.isEmpty())
            return 0;
        int nameScore = namePremium(matcher, proposal, name);
        // Только сортировка автодополнения: точное имя и совпадение с начала слова
        // равны. В других сценариях SmartCodeMatcher сохраняет премию 50.
        if (nameScore == 50)
            nameScore = 40;
        return nameScore <= 0 ? 0 : nameScore * NAME_WEIGHT;
    }

    /**
     * Слова ИР всегда содержат ведущий {@code &}/{@code #} в имени, поэтому для них премия
     * считается строго. Штатная EDT отдаёт аннотации без амперсанда (иконка отдельно) —
     * там символ в фильтре можно не требовать.
     */
    private static int namePremium(SmartCodeMatcher matcher, ICompletionProposal proposal,
                                   String name)
    {
        if (unwrapProposal(proposal) instanceof IrCompletionProposal)
            return matcher.computeNamePremiumStrict(name);
        // Фильтр из одного служебного символа: имена без него — это общий список EDT,
        // он доливался в попап целиком. При активном ИР строки со символом уже есть,
        // поэтому остальные отсекаем; без ИР отбирать нечем — там EDT сама отдаёт
        // только аннотации, и мягкий путь нужен, чтобы список не оказался пустым.
        if (matcher.isServicePrefixOnly() && irProposalsActiveForCurrentContext())
            return matcher.computeNamePremiumStrict(name);
        return matcher.computeNamePremium(name);
    }

    private static boolean irProposalsActiveForCurrentContext()
    {
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        return processor != null && processor.hasIrProposalsForCurrentContext();
    }

    static int resolveNativePriority(ICompletionProposal proposal)
    {
        ICompletionProposal p = unwrapProposal(proposal);
        if (p instanceof BslAddedWordProposal word && word.getRankingMember() != null)
            return resolveNativePriority(word.getRankingMember());
        if (p instanceof BareConstructorProposal bare)
            return bare.getPriority();
        if (p instanceof IrCompletionProposal ir)
            return ir.getIrPriority();
        if (p instanceof ConfigurableCompletionProposal)
            return ((ConfigurableCompletionProposal) p).getPriority();
        return Integer.MIN_VALUE;
    }

private static int compareDelegateOrder(ICompletionProposal p1, ICompletionProposal p2)
    {
        int o1 = delegateOrderOf(p1);
        int o2 = delegateOrderOf(p2);
        if (o1 >= 0 && o2 >= 0)
            return Integer.compare(o1, o2);
        return compareDisplayStrings(p1, p2);
    }

    private static int delegateOrderOf(ICompletionProposal proposal)
    {
        if (unwrapProposal(proposal) instanceof BslAddedWordProposal word && word.getRankingMember() != null)
            return delegateOrderOf(word.getRankingMember());
        if (proposal == null)
            return -1;
        for (ICompletionProposal cur = proposal; cur instanceof SmartCompletionProposal; )
        {
            SmartCompletionProposal wrapped = (SmartCompletionProposal) cur;
            int order = wrapped.getDelegateOrder();
            if (order >= 0)
                return order;
            ICompletionProposal next = wrapped.getDelegate();
            if (next == null || next == cur)
                break;
            cur = next;
        }
        SmartContentAssistProcessor processor = ContentAssistSessionReloader.getActiveProcessor();
        if (processor != null)
            return processor.lookupDelegateOrder(proposal);
        return -1;
    }

    private static int compareDisplayStrings(ICompletionProposal p1, ICompletionProposal p2)
    {
        String d1 = displayString(p1);
        String d2 = displayString(p2);
        if (d1 == null) return d2 == null ? 0 : 1;
        if (d2 == null) return -1;
        return d1.compareToIgnoreCase(d2);
    }

    static String displayString(ICompletionProposal p)
    {
        return (p == null) ? null : p.getDisplayString();
    }

    /** Префикс идентификатора только слева от каретки (не захватывает текст справа). */
    static String computeIdentifierFilter(IDocument doc, int offset)
    {
        try
        {
            if (doc == null || offset < 0)
                return ""; //$NON-NLS-1$
            int start = offset;
            while (start > 0 && isFilterChar(doc.getChar(start - 1)))
                start--;
            if (start < offset)
                return doc.get(start, offset - start);
            return ""; //$NON-NLS-1$
        }
        catch (Exception ignored)
        {
            return ""; //$NON-NLS-1$
        }
    }

    /**
     * После {@code ~} и сразу после {@code Перейти }/{@code Goto } показываем только метки
     * текущего метода. Список берём из готовой модели через
     * {@link ContentAssistSessionReloader#readOnlyPeekAst}, без проверки и пересчёта.
     */
    private ICompletionProposal[] withLabelProposals(ICompletionProposal[] result, IDocument doc, int caret)
    {
        if (result == null || doc == null || caret < 0)
            return result;
        String filter = computeIdentifierFilter(doc, caret);
        boolean tilde = !filter.isEmpty() && filter.charAt(0) == '~';
        if ((!tilde && !isGotoLabelPosition(doc, caret, filter)) || isStringLiteralAssistContext(doc, caret)
            || isCommentAssistContext(doc, caret) || ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return result;
        if (!(doc instanceof IXtextDocument xtext))
            return result;
        List<String> labels = ContentAssistSessionReloader.readOnlyPeekAst(xtext,
            resource -> methodLabels(resource, caret));
        if (labels == null || labels.isEmpty())
            return result;
        SmartCodeMatcher matcher = new SmartCodeMatcher(filter);
        List<BslAddedWordProposal> matched = new ArrayList<>();
        for (String label : labels)
        {
            if (!filter.isEmpty() && matcher.computeNamePremium(label) <= 0)
                continue;
            matched.add(new BslAddedWordProposal(label, BslAddedWordProposal.Kind.CONSTRUCTION, label,
                BslAddedWordProposal.Absorb.WORD, -1, null, null, false, false, false)
                    .withAdditionalInfo(LABEL_PROPOSAL_INFO));
        }
        matched.sort((left, right) -> {
            int byScore = Integer.compare(matcher.computeNamePremium(right.getWord()),
                matcher.computeNamePremium(left.getWord()));
            return byScore != 0 ? byScore : left.getWord().compareToIgnoreCase(right.getWord());
        });
        return matched.isEmpty() ? EMPTY : matched.toArray(new ICompletionProposal[0]);
    }

    private ICompletionProposal[] withMissingIteratorProposals(ICompletionProposal[] result, IDocument document, int caret)
    {
        return result != null && result.length == 0 && ComfortSettings.isReplaceListFiltersEnabled()
            && !irOnlyManualMode && !hasIrProposalsForCurrentContext()
            ? BslExpectedTypePremiums.loopIteratorProposals(document, caret, result) : result;
    }

    /** Каретка сразу после {@code Перейти }/{@code Goto } (или после начатого имени метки). */
    static boolean isGotoLabelPosition(IDocument doc, int caret)
    {
        return isGotoLabelPosition(doc, caret, null);
    }

    private static boolean isGotoLabelPosition(IDocument doc, int caret, String filter)
    {
        if (doc == null || caret < 0 || caret > doc.getLength() || isStringLiteralAssistContext(doc, caret)
            || isCommentAssistContext(doc, caret) || ReceiverTypeLabel.findMemberAccessDot(doc, caret) >= 0)
            return false;
        try
        {
            String word = filter != null ? filter : computeIdentifierFilter(doc, caret);
            int start = caret - word.length();
            if (start < 0)
                return false;
            int keywordEnd = start;
            while (keywordEnd > 0)
            {
                char before = doc.getChar(keywordEnd - 1);
                if (before != ' ' && before != '\t')
                    break;
                keywordEnd--;
            }
            // Между ключевым словом и меткой должен быть хотя бы один пробел.
            if (keywordEnd == start)
                return false;
            int keywordStart = keywordEnd;
            while (keywordStart > 0 && Character.isLetterOrDigit(doc.getChar(keywordStart - 1)))
                keywordStart--;
            String keyword = doc.get(keywordStart, keywordEnd - keywordStart);
            return "перейти".equalsIgnoreCase(keyword) || "goto".equalsIgnoreCase(keyword); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (BadLocationException | RuntimeException ignored)
        {
            return false;
        }
    }

    /** Есть ли в методе каретки хотя бы одна метка — без проверки и пересчёта модели. */
    static boolean hasMethodLabels(IDocument doc, int caret)
    {
        if (!(doc instanceof IXtextDocument xtext) || caret < 0)
            return false;
        List<String> labels = ContentAssistSessionReloader.readOnlyPeekAst(xtext,
            resource -> methodLabels(resource, caret));
        return labels != null && !labels.isEmpty();
    }

    /** Метки метода, в котором стоит каретка; повторы по имени (без учёта регистра) убираем. */
    private static List<String> methodLabels(XtextResource resource, int caret)
    {
        if (resource == null || resource.getParseResult() == null)
            return List.of();
        INode root = resource.getParseResult().getRootNode();
        if (root == null)
            return List.of();
        INode leaf = BslNodeLookup.leafAt(root, caret);
        if (leaf == null && caret > 0)
            leaf = BslNodeLookup.leafAt(root, caret - 1);
        EObject semantic = leaf != null ? leaf.getSemanticElement() : null;
        EObject actual = leaf != null ? NodeModelUtils.findActualSemanticObjectFor(leaf) : null;
        EObject parentSemantic = leaf != null && leaf.getParent() != null
            ? leaf.getParent().getSemanticElement() : null;
        com._1c.g5.v8.dt.bsl.model.Method method =
            EcoreUtil2.getContainerOfType(semantic, com._1c.g5.v8.dt.bsl.model.Method.class);
        if (method == null)
            method = EcoreUtil2.getContainerOfType(actual, com._1c.g5.v8.dt.bsl.model.Method.class);
        if (method == null)
            method = EcoreUtil2.getContainerOfType(parentSemantic, com._1c.g5.v8.dt.bsl.model.Method.class);
        if (method == null)
            return List.of();
        Map<String, String> labels = new LinkedHashMap<>();
        for (LabeledStatement statement : BslUtil.getAllLabeledStatements(method))
        {
            for (Label label : statement.getLabels())
            {
                String name = normalizeLabelName(label.getName());
                if (name != null)
                    labels.putIfAbsent(name.toLowerCase(java.util.Locale.ROOT), name);
            }
        }
        return List.copyOf(labels.values());
    }

    private static String normalizeLabelName(String raw)
    {
        if (raw == null)
            return null;
        String name = raw.trim();
        while (!name.isEmpty() && name.charAt(0) == '~')
            name = name.substring(1).trim();
        int colon = name.indexOf(':');
        if (colon >= 0)
            name = name.substring(0, colon).trim();
        return name.isEmpty() ? null : "~" + name; //$NON-NLS-1$
    }

    /**
     * Ввод директивы компиляции ({@code &НаКлиенте} и т.п.). Зонд EDT на символе {@code &}
     * возвращает общий словарь модуля, а не аннотации — их даёт только зонд на каретке.
     */
    static boolean isAmpersandAnnotationFilter(IDocument doc, int caret)
    {
        return isAmpersandAnnotationFilter(computeIdentifierFilter(doc, caret));
    }

    static boolean isAmpersandAnnotationFilter(String filter)
    {
        return filter != null && !filter.isEmpty() && filter.charAt(0) == '&';
    }

    static String computeActiveFilter(IDocument doc, int offset, DocumentEvent event)
    {
        return computeIdentifierFilter(doc, resolveFilterCaret(doc, offset, event));
    }

    static int resolveFilterCaret(IDocument doc, int offset, DocumentEvent event)
    {
        // offset из popup.validate — это fFilterOffset (начало слова), не каретка
        int caret = resolveFilterCaretPreferWidget(doc);
        if (caret >= 0)
            return caret;

        if (event != null)
        {
            try
            {
                String text = event.getText();
                int eventEnd = event.getOffset() + (text != null ? text.length() : 0);
                return clampCaret(doc, eventEnd);
            }
            catch (Exception ignored) {}
        }

        if (doc != null && offset >= 0)
        {
            String tracked = SmartFilterTracker.getCurrentFilter();
            if (!tracked.isEmpty())
            {
                int candidate = offset + tracked.length();
                if (candidate <= doc.getLength()
                    && tracked.equals(computeIdentifierFilter(doc, candidate)))
                    return candidate;
            }
            String atOffset = computeIdentifierFilter(doc, offset);
            if (!atOffset.isEmpty())
                return clampCaret(doc, offset + atOffset.length());
            return clampCaret(doc, offset);
        }
        return offset;
    }

    private static int resolveFilterCaretPreferWidget(IDocument doc)
    {
        org.eclipse.jface.text.source.ISourceViewer active =
            ContentAssistSessionReloader.getActiveViewer();
        if (active != null)
        {
            int widgetCaret = resolveWidgetCaret(active);
            if (widgetCaret >= 0)
                return clampCaret(doc, widgetCaret);
        }
        ContentAssistant assistant = ContentAssistSessionReloader.getActiveAssistant();
        if (assistant != null)
        {
            int completionOff = ContentAssistPopupSync.getLastCompletionOffset(assistant);
            if (completionOff >= 0)
                return clampCaret(doc, completionOff);
        }
        Integer last = LAST_COMPUTE_CARET.get();
        if (last != null && last >= 0)
            return clampCaret(doc, last);
        return -1;
    }

    private static int clampCaret(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return caret;
        int len = doc.getLength();
        return caret > len ? len : caret;
    }

    static boolean isFilterChar(char c)
    {
        // '#' — как '&' у аннотаций: часть вводимого слова препроцессора (#Область).
        // Без него фильтр для "#Об" равен "Об", предложения ИР приходят с решёткой,
        // и "#Область" не может получить премию «начало имени» (issue 313).
        return Character.isLetterOrDigit(c) || c == '_' || c == '&' || c == '~' || c == '#';
    }

    /** Закрыть assist, если в документ вставлен символ вне {@link #isFilterChar}. */
    static boolean shouldCloseAssistOnDocumentEvent(DocumentEvent event)
    {
        if (event == null)
            return false;
        String text = event.getText();
        if (text == null || text.isEmpty())
            return false;
        // Точка после идентификатора — member-access, popup не закрываем
        if (".".equals(text)) //$NON-NLS-1$
            return false;
        for (int i = 0; i < text.length(); i++)
        {
            if (!isFilterChar(text.charAt(i)))
                return true;
        }
        return false;
    }

    @Override
    public IContextInformation[] computeContextInformation(ITextViewer viewer, int offset)
    {
        return delegate.computeContextInformation(viewer, offset);
    }

    @Override
    public char[] getCompletionProposalAutoActivationCharacters()
    {
        if (activationChars != null)
            return activationChars.toCharArray();
        return delegate.getCompletionProposalAutoActivationCharacters();
    }

    @Override
    public char[] getContextInformationAutoActivationCharacters()
    {
        return delegate.getContextInformationAutoActivationCharacters();
    }

    @Override
    public String getErrorMessage()
    {
        return delegate.getErrorMessage();
    }

    @Override
    public IContextInformationValidator getContextInformationValidator()
    {
        return delegate.getContextInformationValidator();
    }

    // ---- Вложенные утилиты content assist -------------------------------------

    /** Ctrl+Space → {@code handleRepeatedInvocation} в {@code CompletionProposalPopup}. */
    private static final class RepeatedInvocationDetect
    {
        private RepeatedInvocationDetect() {}

        static boolean isActive()
        {
            for (StackTraceElement frame : Thread.currentThread().getStackTrace())
            {
                if (!"handleRepeatedInvocation".equals(frame.getMethodName())) //$NON-NLS-1$
                    continue;
                String cn = frame.getClassName();
                if (cn != null && cn.contains("CompletionProposalPopup")) //$NON-NLS-1$
                    return true;
            }
            return false;
        }
    }

    /** Краткая подсказка по stack для H62 (JFace vs Xtext/EDT repeat). */
    static String repeatInvocationStackHint()
    {
        boolean jfaceRepeat = false;
        boolean xtextRepeat = false;
        boolean bslRepeat = false;
        for (StackTraceElement frame : Thread.currentThread().getStackTrace())
        {
            String cn = frame.getClassName();
            if (cn == null)
                continue;
            if ("handleRepeatedInvocation".equals(frame.getMethodName()) //$NON-NLS-1$
                && cn.contains("CompletionProposalPopup")) //$NON-NLS-1$
                jfaceRepeat = true;
            if (cn.contains("RepeatedContentAssistProcessor")) //$NON-NLS-1$
                xtextRepeat = true;
            if (cn.contains("BslRepeatedContentAssistProcessor")) //$NON-NLS-1$
                bslRepeat = true;
        }
        if (jfaceRepeat)
            return "jfaceRepeat"; //$NON-NLS-1$
        if (bslRepeat)
            return "bslRepeated"; //$NON-NLS-1$
        if (xtextRepeat)
            return "xtextRepeated"; //$NON-NLS-1$
        return "none"; //$NON-NLS-1$
    }

    private static int countEdtConfigurableProposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return 0;
        int n = 0;
        for (ICompletionProposal proposal : proposals)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            if (raw == null)
                continue;
            String cn = raw.getClass().getName();
            if (cn.contains("BslConfigurable") || cn.contains("EventCompletionProposal")) //$NON-NLS-1$ //$NON-NLS-2$
                n++;
        }
        return n;
    }

    /** Ручной {@code showPossibleCompletions} (Ctrl+Space), не auto-activation. */
    private static final class ManualInvocationDetect
    {
        private ManualInvocationDetect() {}

        static boolean isActive()
        {
            if (Boolean.TRUE.equals(CTRL_SPACE_INVOCATION.get()))
                return true;
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            boolean inShow = false;
            for (StackTraceElement frame : stack)
            {
                if ("showPossibleCompletions".equals(frame.getMethodName())) //$NON-NLS-1$
                {
                    String cn = frame.getClassName();
                    if (cn != null && cn.contains("ContentAssistant")) //$NON-NLS-1$
                        inShow = true;
                }
                if (inShow && "computeCompletionProposals".equals(frame.getMethodName())) //$NON-NLS-1$
                    return true;
            }
            return false;
        }
    }

    static BslXtextEditor resolveEditorForLiteralAudit(ITextViewer viewer)
    {
        ContentAssistSessionReloader reloader = viewer instanceof SourceViewer sv
            ? ContentAssistSessionReloader.forViewer(sv)
            : ContentAssistSessionReloader.getActiveReloader();
        return reloader != null ? reloader.getBslEditor() : null;
    }

    private static void auditLiteralComputeReturn(ITextViewer viewer, BslXtextEditor editor,
        int returnedN, String computePhase, String extraReason)
    {
        if (!(viewer instanceof SourceViewer sv))
            return;
        ContentAssistSessionReloader reloader = ContentAssistSessionReloader.forViewer(sv);
        SmartContentAssistProcessor proc = reloader != null
            ? reloader.getProcessor() : ContentAssistSessionReloader.getActiveProcessor();
        if (proc == null)
            proc = ContentAssistSessionReloader.getActiveProcessor();
        if (proc == null)
            return;
        ContentAssistPopupSync.auditLiteralComputeReturn(sv, editor, proc, returnedN,
            computePhase, extraReason);
    }

    /** Тип выражения слева от точки ({@code obj.|}). */
    public static final class ReceiverTypeLabel
    {
        private ReceiverTypeLabel() {}

        public static String resolve(ISourceViewer viewer)
        {
            if (viewer == null)
                return ""; //$NON-NLS-1$
            IDocument doc = viewer.getDocument();
            if (doc == null)
                return ""; //$NON-NLS-1$

            int caret = resolveCaretOffset(viewer);
            if (caret < 0)
                return ""; //$NON-NLS-1$

            int dotOffset = findMemberAccessDot(doc, caret);
            if (dotOffset < 0)
                return ""; //$NON-NLS-1$

            if (doc instanceof IXtextDocument)
            {
                try
                {
                    IXtextDocument xtextDoc = (IXtextDocument) doc;
                    String fromModel = xtextDoc.readOnly(new IUnitOfWork<String, XtextResource>() {
                        @Override
                        public String exec(XtextResource resource) throws Exception
                        {
                            return resolveFromResource(resource, dotOffset, caret);
                        }
                    });
                    if (fromModel != null && !fromModel.isEmpty())
                        return fromModel;
                }
                catch (Exception e)
                {
                    ContentAssistDebug.log("receiverType ERROR: " + e.getMessage()); //$NON-NLS-1$
                }
            }

            return readReceiverExpressionText(doc, dotOffset);
        }

        static int findMemberAccessDot(IDocument doc, int caret)
        {
            if (doc == null || caret < 0)
            {
                return -1;
            }
            try
            {
                // Только имя члена: obj.| / obj.префикс|. Скобки не перескакивать —
                // после вставки Метод(|) это аргументы, не члены obj. Иначе ключ кэша
                // остаётся на той же точке, и попап фильтрует старый список членов.
                int pos = caret;
                while (pos > 0 && isFilterChar(doc.getChar(pos - 1)))
                    pos--;
                if (pos <= 0 || doc.getChar(pos - 1) != '.')
                {
                    return -1;
                }
                // До проверки литерала дошли только при реальной точке слева от слова.
                // Для обычного идентификатора извлекать содержимое литерала не нужно.
                if (isStringLiteralAssistContext(doc, caret))
                    return -1;
                return pos - 1;
            }
            catch (Exception e)
            {
                return -1;
            }
        }


        private static final java.util.Set<String> NON_OBJECT_TYPE_NAMES = java.util.Set.of(
            "Число", "Строка", "Булево", "Дата", "Неопределено", //$NON-NLS-1$
            "Number", "String", "Boolean", "Date", "Undefined", "Null"); //$NON-NLS-1$

        /**
         * Приёмник member-access — примитив / не-объект (нет свойств после точки).
         *
         * <p>Только {@code BslXtextDocument.readOnlyForContentAssist} (через reflection,
         * без импорта типа: его суперкласс {@code HandlyXtextDocument} не всегда есть
         * в classpath PDE). Штатный {@code IXtextDocument.readOnly} после работы вызывает
         * {@code notifyModelListenersOnUiThread} и reconciler подсветки обходит весь
         * модуль ({@code NodeModelUtils.findActualNodeFor}). На файле ~590 тыс. символов
         * это ~2.7 с на UI при автооткрытии после точки.
         */
        static boolean isNonObjectReceiver(IDocument doc, int dotOffset, int caret)
        {
            if (!(doc instanceof IXtextDocument xtextDoc))
                return false;
            boolean result = false;
            try
            {
                IUnitOfWork<Boolean, XtextResource> work =
                    resource -> Boolean.valueOf(isNonObjectReceiverInResource(resource,
                        dotOffset, caret));
                Object raw = Global.invoke(doc, "readOnlyForContentAssist", work); //$NON-NLS-1$
                Boolean nonObject = raw instanceof Boolean flag
                    ? flag
                    : xtextDoc.readOnly(work);
                result = Boolean.TRUE.equals(nonObject);
                return result;
            }
            catch (Exception e)
            {
                ContentAssistDebug.log("isNonObjectReceiver ERROR: " + e.getMessage()); //$NON-NLS-1$
                return false;
            }
        }

        private static boolean isNonObjectReceiverInResource(XtextResource resource, int dotOffset,
            int caret)
        {
            Expression receiver = findReceiverExpression(resource, dotOffset, caret);
            if (receiver == null || receiver.getTypes().isEmpty())
                return false;
            for (TypeItem type : receiver.getTypes())
            {
                if (type == null)
                    continue;
                if (!isNonObjectTypeName(formatTypeItem(type)))
                    return false;
            }
            return true;
        }

        private static boolean isNonObjectTypeName(String name)
        {
            if (name == null || name.isEmpty())
                return false;
            String trimmed = name.trim();
            for (String known : NON_OBJECT_TYPE_NAMES)
            {
                if (known.equalsIgnoreCase(trimmed))
                    return true;
            }
            return false;
        }

        /**
         * Типы приёмника по уже загруженному ресурсу модуля — для потребителей вне редактора
         * (колонка «Тип родителя» в {@link BslOccurrenceContextResolver}). В отличие от
         * {@link #resolveFromResource} текстом выражения не подменяет: пусто — значит тип не
         * вычислен, и потребитель показывает это отдельно.
         *
         * @param dotOffset смещение точки member-access
         * @param offsetAfterDot смещение сразу за точкой (имя члена)
         */
        static String resolveTypesInResource(XtextResource resource, int dotOffset, int offsetAfterDot)
        {
            Expression receiver = findReceiverExpression(resource, dotOffset, offsetAfterDot);
            return receiver == null ? "" : formatExpressionTypes(receiver); //$NON-NLS-1$
        }

        /** Состав типов родителя и имена членов, без типов свойств и результатов методов. */
        private static String memberTypesSignature(XtextResource resource, int dotOffset)
        {
            Expression receiver = findReceiverExpression(resource, dotOffset, dotOffset + 1);
            return receiver == null ? null : memberTypesSignature(receiver.getTypes());
        }

        private static ResolvedMemberReceiver resolveMemberReceiver(XtextResource resource, int dotOffset)
        {
            Expression receiver = findReceiverExpression(resource, dotOffset, dotOffset + 1);
            if (receiver == null)
                return null;
            List<TypeItem> types = BslStructureInsertCommentTypes.editorExpressionTypes(receiver);
            String signature = memberTypesSignature(types);
            if (signature == null)
                return null;
            Map<String, BslAddedWordProposal> columns = new LinkedHashMap<>();
            var row = BslStructureInsertCommentTypes.readyRowColumns(receiver, types);
            for (var column : row.columns())
                columns.put(column.name().toLowerCase(java.util.Locale.ROOT), BslAddedWordProposal.rowColumn(column.name(),
                    column.displayTypes(resource), column.source()));
            return new ResolvedMemberReceiver(signature, columns, row.obsolete(),
                BslExpectedTypePremiums.displayTypeNames(types, resource));
        }

        private static String memberTypesSignature(List<TypeItem> receiverTypes)
        {
            java.util.TreeSet<String> types = new java.util.TreeSet<>();
            for (TypeItem item : receiverTypes)
            {
                if (item == null || item.eIsProxy())
                    return null;
                java.util.TreeSet<String> members = new java.util.TreeSet<>();
                if (item instanceof Type type)
                {
                    var context = type.getContextDef();
                    if (context != null)
                    {
                        if (context.eIsProxy())
                            return null;
                        for (var property : context.allProperties())
                            members.add("p:" + property.getName()); //$NON-NLS-1$
                        for (var method : context.allMethods())
                            members.add("m:" + method.getName()); //$NON-NLS-1$
                    }
                }
                types.add(item.getName() + "{" + String.join(",", members) + "}"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            return String.join("|", types); //$NON-NLS-1$
        }

        // #region agent log
        /**
         * Диагностика: получатель перед точкой — класс, текст, типы; для вызова — найденный
         * метод и состояния его возврата (NORMAL/LIGHT). Только из фонового потока.
         */
        static String describeReceiverBeforeDot(IDocument doc, int dotOffset, int offsetAfterDot)
        {
            if (!(doc instanceof IXtextDocument xtextDoc))
                return "noXtextDoc"; //$NON-NLS-1$
            try
            {
                IUnitOfWork<String, XtextResource> work =
                    resource -> describeReceiverInResource(resource, dotOffset, offsetAfterDot);
                Object raw = Global.invoke(doc, "readOnlyForContentAssist", work); //$NON-NLS-1$
                return raw instanceof String s ? s : xtextDoc.readOnly(work);
            }
            catch (Throwable e)
            {
                return "ERR:" + e; //$NON-NLS-1$
            }
        }

        private static String describeReceiverInResource(XtextResource resource, int dotOffset,
            int offsetAfterDot)
        {
            StringBuilder sb = new StringBuilder();
            if (resource == null)
                return "resource=null"; //$NON-NLS-1$
            sb.append("parseErrors=").append(resource.getParseResult() == null ? "noParse" //$NON-NLS-1$ //$NON-NLS-2$
                : String.valueOf(BslSyntaxErrors.hasErrors(resource.getParseResult())));
            INode dotNode = findNodeAtOffset(resource, dotOffset);
            sb.append(" dotNode=").append(dotNode == null ? "null" //$NON-NLS-1$ //$NON-NLS-2$
                : "'" + dotNode.getText() + "'@" + dotNode.getOffset() //$NON-NLS-1$ //$NON-NLS-2$
                    + " sem=" + simpleClass(dotNode.getSemanticElement())); //$NON-NLS-1$
            Expression receiver = findReceiverExpression(resource, dotOffset, offsetAfterDot);
            if (receiver == null)
                return sb.append(" receiver=null").toString(); //$NON-NLS-1$
            sb.append(" receiver=").append(simpleClass(receiver)) //$NON-NLS-1$
                .append(" text='").append(formatExpressionSourceText(receiver)).append('\'') //$NON-NLS-1$
                .append(" types=[").append(formatExpressionTypes(receiver)).append("]#") //$NON-NLS-1$ //$NON-NLS-2$
                .append(receiver.getTypes().size());
            if (receiver instanceof com._1c.g5.v8.dt.bsl.model.Invocation invocation)
            {
                com._1c.g5.v8.dt.bsl.model.FeatureAccess access = invocation.getMethodAccess();
                sb.append(" methodAccess=").append(simpleClass(access)); //$NON-NLS-1$
                if (access != null)
                    sb.append(" name=").append(access.getName()) //$NON-NLS-1$
                        .append(" accessTypes=[").append(formatExpressionTypes(access)).append(']'); //$NON-NLS-1$
                if (access instanceof StaticFeatureAccess sfa)
                {
                    sb.append(" entries=").append(sfa.getFeatureEntries().size()); //$NON-NLS-1$
                    int i = 0;
                    for (com._1c.g5.v8.dt.bsl.model.FeatureEntry entry : sfa.getFeatureEntries())
                    {
                        EObject feature = entry == null ? null : entry.getFeature();
                        sb.append(" [").append(i++).append("] feature=").append(simpleClass(feature)) //$NON-NLS-1$ //$NON-NLS-2$
                            .append(" proxy=").append(feature != null && feature.eIsProxy()) //$NON-NLS-1$
                            .append(" envs=").append(entry == null ? null : entry.getEnvironments()); //$NON-NLS-1$
                        if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method method)
                        {
                            sb.append(" method=").append(method.getName()) //$NON-NLS-1$
                                .append(" sameResource=").append(method.eResource() == resource) //$NON-NLS-1$
                                .append(" res=").append(method.eResource() == null ? null //$NON-NLS-1$
                                    : method.eResource().getURI().lastSegment())
                                .append(" declLine=").append(diagLine(method)) //$NON-NLS-1$
                                .append(" dotLine=").append(dotNode == null ? -1 : dotNode.getStartLine()) //$NON-NLS-1$
                                .append(" dotInMethod=").append(diagEnclosingMethod(receiver)) //$NON-NLS-1$
                                .append(" incompleteModule=") //$NON-NLS-1$
                                .append(BslStructureInsertCommentTypes.isIncompleteResourceForDiag(method.eResource()))
                                .append(" deep=").append(BslDocCommentComputedTypes.diagReturnStateDeep(method)) //$NON-NLS-1$
                                .append(" return{").append(BslDocCommentComputedTypes.describeFinalReturnState(method)) //$NON-NLS-1$
                                .append('}');
                            int r = 0;
                            for (java.util.Iterator<EObject> it = method.eAllContents(); it.hasNext();)
                            {
                                if (!(it.next() instanceof com._1c.g5.v8.dt.bsl.model.ReturnStatement ret))
                                    continue;
                                Expression value = ret.getExpression();
                                ICompositeNode retNode = NodeModelUtils.findActualNodeFor(ret);
                                sb.append(" ret").append(r++).append("@") //$NON-NLS-1$ //$NON-NLS-2$
                                    .append(retNode == null ? -1 : retNode.getStartLine())
                                    .append("{expr=").append(simpleClass(value)) //$NON-NLS-1$
                                    .append(" text='").append(value == null ? "" : formatExpressionSourceText(value)) //$NON-NLS-1$ //$NON-NLS-2$
                                    .append("' types=[").append(value == null ? "" : formatExpressionTypes(value)) //$NON-NLS-1$ //$NON-NLS-2$
                                    .append("]}"); //$NON-NLS-1$
                            }
                            sb.append(" returns=").append(r); //$NON-NLS-1$
                        }
                    }
                }
            }
            return sb.toString();
        }

        private static String simpleClass(Object o)
        {
            return o == null ? "null" : o.getClass().getSimpleName(); //$NON-NLS-1$
        }

        private static int diagLine(EObject o)
        {
            ICompositeNode node = o == null ? null : NodeModelUtils.findActualNodeFor(o);
            return node == null ? -1 : node.getStartLine();
        }

        private static String diagEnclosingMethod(EObject o)
        {
            for (EObject e = o; e != null; e = e.eContainer())
            {
                if (e instanceof com._1c.g5.v8.dt.bsl.model.Method m)
                    return m.getName() + "@" + diagLine(m); //$NON-NLS-1$
            }
            return "null"; //$NON-NLS-1$
        }
        // #endregion

        /** Выражение-приёмник member-access по загруженному ресурсу (для принудительного расчёта типов). */
        static Expression receiverInResource(XtextResource resource, int dotOffset, int offsetAfterDot)
        {
            return findReceiverExpression(resource, dotOffset, offsetAfterDot);
        }

        /** Типы выражения строкой: составные — через запятую, русские имена. */
        static String formatTypes(Expression expression)
        {
            return formatExpressionTypes(expression);
        }

        /** Список типов строкой: составные — через запятую, русские имена. */
        static String formatTypeItems(Iterable<? extends TypeItem> types)
        {
            if (types == null)
                return ""; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            for (TypeItem type : FormItemTypes.displayTypes(types))
            {
                if (type == null)
                    continue;
                if (sb.length() > 0)
                    sb.append(", "); //$NON-NLS-1$
                sb.append(formatTypeItem(type));
            }
            return sb.toString();
        }

        private static String resolveFromResource(XtextResource resource, int dotOffset,
                                                int completionOffset)
        {
            Expression receiver = findReceiverExpression(resource, dotOffset, completionOffset);
            if (receiver == null)
                return ""; //$NON-NLS-1$
            String types = formatExpressionTypes(receiver);
            if (!types.isEmpty())
                return types;
            return formatExpressionSourceText(receiver);
        }

        private static int resolveCaretOffset(ISourceViewer viewer)
        {
            return resolveWidgetCaret(viewer);
        }

        /**
         * Находит выражение-источник (receiver) слева от точки в позиции dotOffset.
         *
         * <p>Алгоритм:
         * <ol>
         *   <li>Ищем листовую ноду на позиции точки.</li>
         *   <li>Поднимаемся по семантическому дереву от найденного элемента.</li>
         *   <li>Ищем ближайший {@link DynamicFeatureAccess}, у которого source-поддерево
         *       заканчивается не позже dotOffset — это и есть receiver.</li>
         *   <li>Если receiver не найден через node-модель, пробуем через
         *       {@link EObjectAtOffsetHelper} как запасной вариант.</li>
         * </ol>
         */
        private static Expression findReceiverExpression(XtextResource resource, int dotOffset,
                                                       int completionOffset)
        {
            // Основной путь: через ноду точки поднимаемся по семантическому дереву
            INode dotNode = findNodeAtOffset(resource, dotOffset);
            if (dotNode != null)
            {
                Expression receiver = findReceiverFromNode(dotNode, dotOffset);
                if (receiver != null)
                    return receiver;
            }

            // Запасной путь: через EObjectAtOffsetHelper
            EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
            for (int probe : new int[] { dotOffset, dotOffset - 1, completionOffset - 1 })
            {
                if (probe < 0)
                    continue;
                EObject at = helper.resolveElementAt(resource, probe);
                if (at == null)
                    continue;
                Expression receiver = findReceiverInAncestors(at, dotOffset);
                if (receiver != null)
                    return receiver;
            }
            return null;
        }

        /**
         * Поднимается по цепочке семантических предков, начиная с семантического элемента
         * листа {@code dotNode}, и ищет ближайший {@link DynamicFeatureAccess},
         * чей source-поддерево заканчивается до dotOffset включительно.
         */
        private static Expression findReceiverFromNode(INode dotNode, int dotOffset)
        {
            EObject startSemantic = dotNode.getSemanticElement();
            if (startSemantic == null)
            {
                // Пробуем родителей ноды
                for (INode n = dotNode.getParent(); n != null; n = n.getParent())
                {
                    startSemantic = n.getSemanticElement();
                    if (startSemantic != null)
                        break;
                }
            }
            if (startSemantic == null)
                return null;
            return findReceiverInAncestors(startSemantic, dotOffset);
        }

        /**
         * Перебирает element и его контейнеры снизу вверх.
         * Возвращает source первого {@link DynamicFeatureAccess}, у которого точка
         * действительно стоит после source-поддерева.
         */
        private static Expression findReceiverInAncestors(EObject element, int dotOffset)
        {
            for (EObject e = element; e != null; e = e.eContainer())
            {
                if (e instanceof DynamicFeatureAccess)
                {
                    DynamicFeatureAccess access = (DynamicFeatureAccess) e;
                    Expression source = access.getSource();
                    if (source == null)
                        continue;
                    // Точка должна стоять после конца source-поддерева
                    if (sourceEndsBeforeDot(source, dotOffset))
                        return source;
                }
            }
            return null;
        }

        /**
         * Возвращает true, если нода выражения {@code source} заканчивается
         * не позже позиции точки (т.е. точка стоит после source, а не внутри него).
         */
        private static boolean sourceEndsBeforeDot(Expression source, int dotOffset)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(source);
            if (node == null)
                return false; // не знаем — не рискуем
            return node.getEndOffset() <= dotOffset;
        }

        private static INode findNodeAtOffset(XtextResource resource, int offset)
        {
            if (resource == null || resource.getParseResult() == null)
                return null;
            ICompositeNode root = resource.getParseResult().getRootNode();
            if (root == null)
                return null;
            INode at = BslNodeLookup.leafAt(root, offset);
            if (at != null)
                return at;
            if (offset > 0)
                return BslNodeLookup.leafAt(root, offset - 1);
            return null;
        }

        private static String formatExpressionTypes(Expression expression)
        {
            if (expression == null || expression.getTypes().isEmpty())
                return ""; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            for (TypeItem type : FormItemTypes.displayTypes(expression.getTypes()))
            {
                if (type == null)
                    continue;
                if (sb.length() > 0)
                    sb.append(", "); //$NON-NLS-1$
                sb.append(formatTypeItem(type));
            }
            return sb.toString();
        }

        private static String formatExpressionSourceText(Expression expression)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(expression);
            if (node == null)
                return ""; //$NON-NLS-1$
            String text = NodeModelUtils.getTokenText(node);
            return text != null ? text.trim() : ""; //$NON-NLS-1$
        }

        static String readReceiverExpressionText(IDocument doc, int dotOffset)
        {
            try
            {
                int start = dotOffset;
                while (start > 0 && isReceiverTextChar(doc.getChar(start - 1)))
                    start--;
                if (start >= dotOffset)
                    return ""; //$NON-NLS-1$
                return doc.get(start, dotOffset - start).trim();
            }
            catch (Exception ignored)
            {
                return ""; //$NON-NLS-1$
            }
        }

        private static boolean isReceiverTextChar(char c)
        {
            return Character.isLetterOrDigit(c) || c == '_' || c == '.' || c == ']' || c == ')';
        }

        private static String formatTypeItem(TypeItem type)
        {
            type = FormItemTypes.displayType(type);
            if (type instanceof DuallyNamedElement)
            {
                String ru = ((DuallyNamedElement) type).getNameRu();
                if (ru != null && !ru.isEmpty())
                    return localizeAssistTypeSegment(ru);
            }
            String name = type.getName();
            return name != null ? localizeAssistTypeSegment(name) : type.toString();
        }
    }

    /**
     * Конструкторы EDT часто вставляют max-слоты. Обрезаем их replacement до
     * {@code getMinParams()}; методы вставляем по выбранной видимой сигнатуре.
     * Перед apply кладём выбранный {@link FakeCtor}/{@link ParamSet}
     * в {@code DataEvent.objects} (иначе при общем ключе вставки побеждает чужая перегрузка).
     */
    private static final class CtorMinParamsInsert
    {
        private static final String BSL_DOCUMENT_LISTENER_SIMPLE =
            "BslProposalProvider$BslDocumentListener"; //$NON-NLS-1$

        /** Исходный ключ DataEvent до обрезки replacement (identity proposal → oldKey). */
        private static final IdentityHashMap<ConfigurableCompletionProposal, String> ORIGINAL_DATA_EVENT_KEY =
            new IdentityHashMap<>();

        /** Выбранная сигнатура (FakeCtor / ParamSet) на время apply. */
        private static final ThreadLocal<EObject> PENDING_SIGNATURE = new ThreadLocal<>();

        /** Ожидаемый текст вставки / ключ DataEvent на время apply. */
        private static final ThreadLocal<String> PENDING_INSERT_KEY = new ThreadLocal<>();

        /** Ключ DataEvent до обрезки (max-запятые). */
        private static final ThreadLocal<String> PENDING_OLD_KEY = new ThreadLocal<>();

        /**
         * Не трогать {@code objects} штатного {@code DataEvent}: перегрузку закреплять не надо.
         *
         * <p>Замещение {@code objects} нужно только конструкторам: там выбранный
         * {@code FakeCtor} задаёт число слотов LinkedMode. Для платформенного метода
         * {@code additionalProposalInfo} — это {@code ProposalElement} со списком
         * {@code ParamSet}; сигнатуру мы достаём изнутри него для подсчёта слотов, но список
         * {@code objects} EDT уже построил правильно, и любое наше вмешательство там только
         * вредит: в {@code DataEvent.doIt} по каждому элементу {@code objects} зовётся
         * {@code getHoverDocumentationPages}, и {@code BslSelectionChangedListener} —
         * единственный, кто показывает и затем освобождает подсказку параметров — создаётся,
         * только если набралась хотя бы одна страница. Подставленный нами голый
         * {@code ParamSet} страниц не давал, и подсказка не появлялась вовсе.
         */
        private static final ThreadLocal<Boolean> KEEP_STOCK_OBJECTS = new ThreadLocal<>();

        private CtorMinParamsInsert()
        {
        }

        static void clearPendingApplyState()
        {
            PENDING_SIGNATURE.remove();
            PENDING_INSERT_KEY.remove();
            PENDING_OLD_KEY.remove();
            KEEP_STOCK_OBJECTS.remove();
        }

        /**
         * До {@code DataEvent.doIt}: перенести ключ при обрезке и/или подставить
         * выбранную сигнатуру в {@code objects}.
         */
        static void ensureDataEventForInsert(DocumentEvent event)
        {
            if (event == null || event.getText() == null || event.getText().isEmpty())
                return;
            if (Boolean.TRUE.equals(SmartCompletionProposal.IR_PROPOSAL_APPLY_IN_PROGRESS.get()))
                return;
            rekeyDataEventForLeadingSpace(event);
            prepareEmptyArgumentDataEventForInsert(event);
            EObject pending = PENDING_SIGNATURE.get();
            String text = event.getText();
            if (pending == null)
                return;
            String oldKey = PENDING_OLD_KEY.get();
            IDocument doc = event.getDocument();
            IDocumentListener listener = findBslDocumentListener(doc);
            if (listener == null)
            {
                return;
            }
            try
            {
                Field mapField = listener.getClass().getDeclaredField("map"); //$NON-NLS-1$
                mapField.setAccessible(true);
                Object mapObj = mapField.get(listener);
                if (!(mapObj instanceof Map<?, ?> rawMap))
                    return;
                @SuppressWarnings("unchecked")
                Map<Object, Object> map = (Map<Object, Object>) rawMap;
                Object existing = map.get(text);
                if (existing != null)
                {
                    setDataEventObjects(existing, pending);
                    return;
                }
                migrateDataEvent(listener, doc, text, oldKey, pending, event.getOffset());
            }
            catch (Exception ex)
            {
            }
        }

        /**
         * Пробел вставлен в {@code initialReplacementContent} до apply: ключ DataEvent
         * остался без пробела, а {@code posStart}/{@code stopPos} — final. Перенос ключа
         * и новый DataEvent со сдвигом позиций на 1.
         */
        private static void rekeyDataEventForLeadingSpace(DocumentEvent event)
        {
            String text = event.getText();
            if (text == null || text.length() < 2 || text.charAt(0) != ' '
                || text.indexOf('(') < 0)
                return;
            String oldKey = text.substring(1);
            IDocumentListener listener = findBslDocumentListener(event.getDocument());
            if (listener == null)
                return;
            try
            {
                Field mapField = listener.getClass().getDeclaredField("map"); //$NON-NLS-1$
                mapField.setAccessible(true);
                Object mapObj = mapField.get(listener);
                if (!(mapObj instanceof Map<?, ?> rawMap))
                    return;
                @SuppressWarnings("unchecked")
                Map<Object, Object> map = (Map<Object, Object>) rawMap;
                if (map.get(text) != null)
                    return;
                Object dataEvent = map.get(oldKey);
                if (dataEvent == null)
                    return;
                int posStart = readEventInt(dataEvent, "posStart") + 1; //$NON-NLS-1$
                int length = readEventInt(dataEvent, "length"); //$NON-NLS-1$
                int stopPos = readEventInt(dataEvent, "stopPos"); //$NON-NLS-1$
                if (stopPos >= 0)
                    stopPos++;
                LinkedModeModel model = (LinkedModeModel) Global.getField(dataEvent, "model"); //$NON-NLS-1$
                Object allInfoObj = Global.getField(dataEvent, "allInfo"); //$NON-NLS-1$
                Object objects = Global.getField(dataEvent, "objects"); //$NON-NLS-1$
                List<LinkedPosition> positions = new ArrayList<>();
                if (allInfoObj instanceof List<?> list)
                {
                    for (Object item : list)
                    {
                        if (item instanceof LinkedPosition pos)
                        {
                            pos.setOffset(pos.getOffset() + 1);
                            positions.add(pos);
                        }
                    }
                }
                Object newEvent = newDataEvent(listener, dataEvent.getClass(), posStart, length,
                    stopPos, model, positions, objects);
                map.remove(oldKey);
                map.put(text, newEvent != null ? newEvent : dataEvent);
            }
            catch (Exception ignored)
            {
            }
        }

        /**
         * Кэш возвращает тот же DataEvent даже после использования его модели EDT.
         * Для пустых аргументов строим одноразовый DataEvent по фактическому тексту
         * вставки. EDT создаёт отдельную группу на каждую позицию аргумента.
         */
        private static void prepareEmptyArgumentDataEventForInsert(DocumentEvent event)
        {
            String text = event.getText();
            if (!text.matches(" ?[\\p{L}_][\\p{L}\\p{N}_]*\\((?:, *)*\\);?")) //$NON-NLS-1$
                return;
            IDocument doc = event.getDocument();
            int open = text.indexOf('(');
            int close = text.indexOf(')', open + 1);
            int start = event.getOffset();
            int desired = start + open + 1;
            String trace = "freshArgumentModel doc=" + System.identityHashCode(doc) //$NON-NLS-1$
                + " offset=" + start + " desired=" + desired; //$NON-NLS-1$ //$NON-NLS-2$
            try
            {
                IDocumentListener listener = findBslDocumentListener(doc);
                if (listener == null)
                {
                    Global.tempLog("bsl-insert-caret", trace + " listener=missing"); //$NON-NLS-1$ //$NON-NLS-2$
                    return;
                }
                Field mapField = listener.getClass().getDeclaredField("map"); //$NON-NLS-1$
                mapField.setAccessible(true);
                if (!(mapField.get(listener) instanceof Map<?, ?> rawMap))
                {
                    Global.tempLog("bsl-insert-caret", trace + " map=missing"); //$NON-NLS-1$ //$NON-NLS-2$
                    return;
                }
                @SuppressWarnings("unchecked")
                Map<Object, Object> map = (Map<Object, Object>) rawMap;
                Object previous = map.get(text);
                if (previous == null)
                {
                    Global.tempLog("bsl-insert-caret", trace + " event=missing"); //$NON-NLS-1$ //$NON-NLS-2$
                    return;
                }
                int oldStart = readEventInt(previous, "posStart"); //$NON-NLS-1$
                Object info = Global.getField(previous, "allInfo"); //$NON-NLS-1$
                int slots = Math.max(1, countEmptySlots(text.substring(open + 1, close)));
                if (!(info instanceof List<?> positions) || positions.size() != slots || oldStart < 0
                    || readEventInt(previous, "length") != 0) //$NON-NLS-1$
                {
                    Global.tempLog("bsl-insert-caret", trace + " shapeMismatch slots=" + slots //$NON-NLS-1$ //$NON-NLS-2$
                        + " positions=" + (info instanceof List<?> list ? list.size() : -1)); //$NON-NLS-1$
                    return;
                }
                var freshPositions = new ArrayList<LinkedPosition>(slots);
                LinkedModeModel model = new LinkedModeModel();
                int relative = open + 1;
                for (Object item : positions)
                {
                    if (!(item instanceof LinkedPosition position))
                        throw new IllegalStateException("DataEvent argument is not a LinkedPosition"); //$NON-NLS-1$
                    var fresh = new LinkedPosition(doc, start + relative, 0, position.getSequenceNumber());
                    var group = new LinkedPositionGroup();
                    group.addPosition(fresh);
                    model.addGroup(group);
                    freshPositions.add(fresh);
                    relative = text.indexOf(',', relative) + 1;
                    while (relative > 0 && relative < close && text.charAt(relative) == ' ')
                        relative++;
                }
                int stop = readEventInt(previous, "stopPos"); //$NON-NLS-1$
                Object replacement = newDataEvent(listener, previous.getClass(), desired, 0,
                    stop < 0 ? stop : stop + desired - oldStart, model, freshPositions,
                    Global.getField(previous, "objects")); //$NON-NLS-1$
                if (replacement != null)
                    map.put(text, replacement);
                Global.tempLog("bsl-insert-caret", trace + " rebuilt=" + (replacement != null) //$NON-NLS-1$ //$NON-NLS-2$
                    + " oldStart=" + oldStart + " slots=" + slots); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (Exception failure)
            {
                Global.tempLogException("bsl-insert-caret", trace, failure); //$NON-NLS-1$
            }
        }

        private static int readEventInt(Object target, String name)
        {
            Object v = Global.getField(target, name);
            return v instanceof Integer i ? i.intValue() : -1;
        }

        static void trimAll(ICompletionProposal[] proposals)
        {
            if (proposals == null)
                return;
            for (ICompletionProposal p : proposals)
                trimIfNeeded(unwrapProposal(p));
        }

        static void trimIfNeeded(ICompletionProposal proposal)
        {
            if (!(proposal instanceof ConfigurableCompletionProposal cp))
                return;
            EObject signature = readSignatureObject(cp);
            if (signature == null)
                return;
            String oldRepl = cp.getReplacementString();
            if (oldRepl == null || oldRepl.isEmpty())
                return;
            int open = oldRepl.indexOf('(');
            int close = oldRepl.lastIndexOf(')');
            if (open < 0 || close <= open)
                return;
            String inside = oldRepl.substring(open + 1, close);
            int currentSlots = countEmptySlots(inside);
            boolean method = signature instanceof ParamSet;
            if (!method && currentSlots <= 0)
                return;
            // ParamSet описывает диапазон min/max. Две строки «Свойство(Ключ)» и
            // «Свойство(Ключ, НайденноеЗначение)» должны вставлять разное число слотов,
            // даже когда их additionalProposalInfo ссылается на один ParamSet.
            String display = displayString(cp);
            if (method && (display == null || display.indexOf('(') < 0 || display.lastIndexOf(')') < 0
                || !inside.chars().allMatch(c -> c == ',' || Character.isWhitespace(c))))
                return;
            // Прежняя обрезка методов до минимума сохранена для возможного возврата:
            // раскомментировать ветку ParamSet в resolveMinParams и заменить расчёт ниже на:
            // int targetSlots = resolveMinParams(signature, currentSlots);
            // if (targetSlots < 0 || targetSlots >= currentSlots)
            //     return;
            int targetSlots = method ? parseProposalParamNames(display).size()
                : resolveMinParams(signature, currentSlots);
            if (targetSlots < 0 || (!method && targetSlots >= currentSlots))
                return;
            String commaStr = detectCommaStr(inside);
            String newInside = buildEmptyInside(targetSlots, commaStr);
            String newRepl = oldRepl.substring(0, open + 1) + newInside + oldRepl.substring(close);
            if (newRepl.equals(oldRepl))
                return;
            if (!ORIGINAL_DATA_EVENT_KEY.containsKey(cp))
            {
                String linkKey = readStringField(cp, "linkModelContent"); //$NON-NLS-1$
                ORIGINAL_DATA_EVENT_KEY.put(cp, linkKey != null && !linkKey.isEmpty()
                    ? linkKey
                    : oldRepl);
            }
            cp.setReplacementString(newRepl);
            cp.setCursorPosition(open + 1);
            syncInitialReplacementContent(cp, newRepl);
        }

        /**
         * Перед apply: выбранная перегрузка в DataEvent; при обрезке — перенос ключа.
         */
        static void bindSelectedFakeCtorBeforeApply(ICompletionProposal proposal, IDocument document)
        {
            ICompletionProposal raw = unwrapProposal(proposal);
            CtorMinParamsInsert.trimIfNeeded(raw);
            if (!(raw instanceof ConfigurableCompletionProposal cp))
                return;
            EObject signature = readSignatureObject(cp);
            String key = cp.getReplacementString();
            String oldKey = ORIGINAL_DATA_EVENT_KEY.get(cp);
            if (oldKey == null)
                oldKey = readStringField(cp, "linkModelContent"); //$NON-NLS-1$
            Object additional = Global.getField(cp, "additionalProposalInfo"); //$NON-NLS-1$
            if (signature == null || key == null || key.isEmpty())
                return;
            PENDING_SIGNATURE.set(signature);
            PENDING_INSERT_KEY.set(key);
            PENDING_OLD_KEY.set(oldKey);
            KEEP_STOCK_OBJECTS.set(additional instanceof ProposalElement);
            IDocument doc = document;
            if (doc == null)
            {
                SourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
                doc = viewer != null ? viewer.getDocument() : null;
            }
            // без документа/слушателя — подстановка отложена до ensureDataEventForInsert
            if (doc == null)
            {
                return;
            }
            IDocumentListener listener = resolveDocEventListener(cp, doc);
            if (listener == null)
            {
                return;
            }
            try
            {
                boolean needMigrate = oldKey != null && !oldKey.equals(key);
                if (!needMigrate)
                {
                    if (bindObjectsOnly(listener, key, oldKey, signature))
                    {
                        ORIGINAL_DATA_EVENT_KEY.remove(cp);
                        return;
                    }
                }
                migrateDataEvent(listener, doc, key, oldKey, signature, cp.getReplacementOffset());
                ORIGINAL_DATA_EVENT_KEY.remove(cp);
            }
            catch (Exception ex)
            {
            }
        }

        /** Подставить objects без пересборки LinkedMode (общий ключ перегрузок). */
        private static boolean bindObjectsOnly(IDocumentListener listener, String newKey,
            String oldKey, EObject signature) throws Exception
        {
            Field mapField = listener.getClass().getDeclaredField("map"); //$NON-NLS-1$
            mapField.setAccessible(true);
            Object mapObj = mapField.get(listener);
            if (!(mapObj instanceof Map<?, ?> rawMap))
                return false;
            @SuppressWarnings("unchecked")
            Map<Object, Object> map = (Map<Object, Object>) rawMap;
            Object dataEvent = map.get(newKey);
            if (dataEvent == null && oldKey != null)
                dataEvent = map.get(oldKey);
            if (dataEvent == null)
            {
                String namePrefix = insertNamePrefix(newKey);
                int wantSlots = signatureSlotHint(signature);
                for (Map.Entry<Object, Object> e : map.entrySet())
                {
                    if (!(e.getKey() instanceof String mapKey) || namePrefix == null)
                        continue;
                    if (!mapKey.startsWith(namePrefix))
                        continue;
                    if (wantSlots > 0 && countEmptySlots(insideOf(mapKey)) == wantSlots)
                    {
                        dataEvent = e.getValue();
                        break;
                    }
                    if (dataEvent == null)
                        dataEvent = e.getValue();
                }
            }
            if (dataEvent == null)
                return false;
            setDataEventObjects(dataEvent, signature);
            // Если нашли под другим ключом с тем же текстом вставки — уже newKey.
            if (!map.containsKey(newKey))
            {
                // donor мог быть oldKey с тем же содержимым слотов
                for (Map.Entry<Object, Object> e : new ArrayList<>(map.entrySet()))
                {
                    if (e.getValue() == dataEvent && e.getKey() instanceof String dk
                        && !dk.equals(newKey))
                    {
                        map.remove(dk);
                        break;
                    }
                }
                map.put(newKey, dataEvent);
            }
            return true;
        }

        private static void setDataEventObjects(Object dataEvent, EObject signature)
            throws Exception
        {
            if (keepStockObjects(signature))
                return;
            Field objectsField = dataEvent.getClass().getDeclaredField("objects"); //$NON-NLS-1$
            objectsField.setAccessible(true);
            objectsField.set(dataEvent, List.of(signature));
        }

        /** Штатный {@code objects} правильный — не подменять (см. {@link #KEEP_STOCK_OBJECTS}). */
        private static boolean keepStockObjects(EObject signature)
        {
            return Boolean.TRUE.equals(KEEP_STOCK_OBJECTS.get()) && signature instanceof ParamSet;
        }

        /** Список {@code objects} штатного {@code DataEvent} — чтобы перенести его как есть. */
        private static List<?> readDataEventObjects(Object dataEvent)
        {
            try
            {
                Field objectsField = dataEvent.getClass().getDeclaredField("objects"); //$NON-NLS-1$
                objectsField.setAccessible(true);
                Object value = objectsField.get(dataEvent);
                return value instanceof List<?> list ? list : null;
            }
            catch (Exception e)
            {
                return null;
            }
        }

        private static void migrateDataEvent(IDocumentListener listener, IDocument doc,
            String newKey, String oldKey, EObject signature, int replacementOffset)
            throws Exception
        {
            if (listener == null || doc == null || newKey == null || signature == null)
                return;
            Field mapField = listener.getClass().getDeclaredField("map"); //$NON-NLS-1$
            mapField.setAccessible(true);
            Object mapObj = mapField.get(listener);
            if (!(mapObj instanceof Map<?, ?> rawMap))
                return;
            @SuppressWarnings("unchecked")
            Map<Object, Object> map = (Map<Object, Object>) rawMap;
            Object dataEvent = map.get(newKey);
            String donorKey = dataEvent != null ? newKey : null;
            if (dataEvent == null && oldKey != null && !oldKey.equals(newKey))
            {
                dataEvent = map.get(oldKey);
                if (dataEvent != null)
                    donorKey = oldKey;
            }
            if (dataEvent == null)
            {
                String namePrefix = insertNamePrefix(newKey);
                Object best = null;
                String bestKey = null;
                int bestSlots = -1;
                int wantSlots = signatureSlotHint(signature);
                for (Map.Entry<Object, Object> e : map.entrySet())
                {
                    if (!(e.getKey() instanceof String mapKey) || namePrefix == null)
                        continue;
                    if (!mapKey.startsWith(namePrefix))
                        continue;
                    int mapSlots = countEmptySlots(insideOf(mapKey));
                    if (wantSlots > 0 && mapSlots == wantSlots)
                    {
                        best = e.getValue();
                        bestKey = mapKey;
                        break;
                    }
                    if (mapSlots > bestSlots)
                    {
                        best = e.getValue();
                        bestKey = mapKey;
                        bestSlots = mapSlots;
                    }
                }
                dataEvent = best;
                donorKey = bestKey;
            }
            if (dataEvent == null)
                return;
            int open = newKey.indexOf('(');
            int close = newKey.lastIndexOf(')');
            String inside = open >= 0 && close > open ? newKey.substring(open + 1, close) : ""; //$NON-NLS-1$
            int slots = Math.max(countEmptySlots(inside), 1);
            String commaStr = detectCommaStr(inside.isEmpty() ? ", " : inside); //$NON-NLS-1$

            Field allInfoField = dataEvent.getClass().getDeclaredField("allInfo"); //$NON-NLS-1$
            allInfoField.setAccessible(true);
            Object allInfoObj = allInfoField.get(dataEvent);
            int base;
            if (allInfoObj instanceof List<?> oldPositions && !oldPositions.isEmpty()
                && oldPositions.get(0) instanceof LinkedPosition firstPos)
                base = firstPos.getOffset();
            else if (replacementOffset >= 0 && open >= 0)
                base = replacementOffset + open + 1;
            else
                base = -1;
            if (base < 0)
                return;

            List<LinkedPosition> trimmed = new ArrayList<>(slots);
            LinkedModeModel model = new LinkedModeModel();
            for (int i = 0; i < slots; i++)
            {
                LinkedPosition pos = new LinkedPosition(doc, base + i * commaStr.length(), 0);
                trimmed.add(pos);
                LinkedPositionGroup group = new LinkedPositionGroup();
                group.addPosition(pos);
                model.addGroup(group);
            }
            int stopPos = base + (slots <= 1 ? 0 : (slots - 1) * commaStr.length()) + 1;
            List<?> stockObjects = keepStockObjects(signature) ? readDataEventObjects(dataEvent) : null;
            Object newEvent = newDataEvent(listener, dataEvent.getClass(), base, 0, stopPos,
                model, trimmed, stockObjects != null ? stockObjects : List.of(signature));
            if (newEvent == null)
            {
                setDataEventObjects(dataEvent, signature);
                if (donorKey != null && !donorKey.equals(newKey))
                    map.remove(donorKey);
                map.put(newKey, dataEvent);
                return;
            }
            if (donorKey != null)
                map.remove(donorKey);
            map.remove(newKey);
            map.put(newKey, newEvent);
        }

        private static String insertNamePrefix(String key)
        {
            if (key == null)
                return null;
            int open = key.indexOf('(');
            if (open <= 0)
                return null;
            return key.substring(0, open + 1);
        }

        private static String insideOf(String key)
        {
            if (key == null)
                return ""; //$NON-NLS-1$
            int open = key.indexOf('(');
            int close = key.lastIndexOf(')');
            if (open < 0 || close <= open)
                return ""; //$NON-NLS-1$
            return key.substring(open + 1, close);
        }

        private static IDocumentListener resolveDocEventListener(ConfigurableCompletionProposal cp,
            IDocument doc)
        {
            Object fromField = Global.getField(cp, "docEvent"); //$NON-NLS-1$
            if (fromField instanceof IDocumentListener listener)
                return listener;
            return findBslDocumentListener(doc);
        }

        private static void syncInitialReplacementContent(ConfigurableCompletionProposal cp,
            String newRepl)
        {
            syncStringField(cp, "initialReplacementContent", newRepl); //$NON-NLS-1$
            // Сброс кэша CustomBsl.getReplacementString().
            syncStringField(cp, "replacementString", newRepl); //$NON-NLS-1$
        }

        private static String readStringField(Object target, String fieldName)
        {
            try
            {
                Field f = findDeclaredField(target.getClass(), fieldName);
                if (f == null)
                    return null;
                f.setAccessible(true);
                Object v = f.get(target);
                return v instanceof String s ? s : null;
            }
            catch (Exception ignored)
            {
                return null;
            }
        }

        private static void syncStringField(Object target, String fieldName, String value)
        {
            try
            {
                Field f = findDeclaredField(target.getClass(), fieldName);
                if (f == null)
                    return;
                f.setAccessible(true);
                f.set(target, value);
            }
            catch (Exception ignored)
            {
            }
        }

        private static Field findDeclaredField(Class<?> start, String fieldName)
        {
            Class<?> c = start;
            while (c != null)
            {
                try
                {
                    return c.getDeclaredField(fieldName);
                }
                catch (NoSuchFieldException ignored)
                {
                    c = c.getSuperclass();
                }
            }
            return null;
        }

        private static EObject readSignatureObject(ConfigurableCompletionProposal cp)
        {
            Object additional = Global.getField(cp, "additionalProposalInfo"); //$NON-NLS-1$
            if (additional instanceof FakeCtor fake)
                return fake;
            if (additional instanceof ParamSet set)
                return set;
            // Платформенные методы: createPopumMenu кладёт ProposalElement со списком ParamSet.
            if (additional instanceof ProposalElement pe)
            {
                EList<EObject> list = pe.getList();
                if (list != null)
                {
                    for (EObject o : list)
                    {
                        if (o instanceof ParamSet set)
                            return set;
                    }
                }
            }
            return null;
        }

        static int signatureSlotHint(EObject signature)
        {
            if (signature instanceof FakeCtor fake)
                return fake.getParams() != null ? fake.getParams().size() : -1;
            if (signature instanceof ParamSet set)
            {
                int max = set.getMaxParams();
                if (max >= 0)
                    return max;
                return set.getParams() != null ? set.getParams().size() : -1;
            }
            return -1;
        }

        private static int countEmptySlots(String inside)
        {
            if (inside == null || inside.isEmpty())
                return 0;
            int commas = 0;
            for (int i = 0; i < inside.length(); i++)
            {
                if (inside.charAt(i) == ',')
                    commas++;
            }
            return commas + 1;
        }

        private static String detectCommaStr(String inside)
        {
            int comma = inside.indexOf(',');
            if (comma < 0)
                return ", "; //$NON-NLS-1$
            int end = comma + 1;
            while (end < inside.length() && inside.charAt(end) == ' ')
                end++;
            return inside.substring(comma, end);
        }

        private static String buildEmptyInside(int minParams, String commaStr)
        {
            if (minParams <= 1)
                return ""; //$NON-NLS-1$
            String sep = commaStr != null ? commaStr : ", "; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < minParams; i++)
            {
                if (i > 0)
                    sb.append(sep);
            }
            return sb.toString();
        }

        private static int resolveMinParams(EObject signature, int currentSlots)
        {
            // Отключено по просьбе пользователя; оставить для возможного возврата.
            // if (signature instanceof ParamSet set)
            // {
            //     int min = set.getMinParams();
            //     return Math.max(0, Math.min(min, currentSlots));
            // }
            if (!(signature instanceof FakeCtor fakeCtor))
                return -1;
            try
            {
                Type type = resolveType(fakeCtor.getTypeName());
                if (type == null)
                    return -1;
                List<Ctor> ctors = Global.typeConstructors(type);
                if (ctors.isEmpty())
                    return -1;
                List<String> fakeNames = fakeParamNames(fakeCtor);
                Ctor matched = null;
                for (Ctor ctor : ctors)
                {
                    if (ctor == null)
                        continue;
                    int max = ctor.getMaxParams();
                    if (max < 0)
                        max = ctor.getParams() != null ? ctor.getParams().size() : -1;
                    if (max != currentSlots && (ctor.getParams() == null
                        || ctor.getParams().size() != currentSlots))
                        continue;
                    if (!paramNamesMatch(ctor, fakeNames))
                        continue;
                    matched = ctor;
                    break;
                }
                if (matched == null)
                    return -1;
                int min = matched.getMinParams();
                return Math.max(0, Math.min(min, currentSlots));
            }
            catch (Exception ex)
            {
                return -1;
            }
        }

        private static List<String> fakeParamNames(FakeCtor fakeCtor)
        {
            EList<FakeParameter> params = fakeCtor.getParams();
            if (params == null || params.isEmpty())
                return Collections.emptyList();
            List<String> names = new ArrayList<>(params.size());
            for (FakeParameter p : params)
            {
                if (p == null)
                    continue;
                String name = p.getName();
                names.add(name != null ? name : ""); //$NON-NLS-1$
            }
            return names;
        }

        private static boolean paramNamesMatch(Ctor ctor, List<String> fakeNames)
        {
            if (fakeNames == null || fakeNames.isEmpty())
                return true;
            EList<Parameter> params = ctor.getParams();
            if (params == null || params.size() < fakeNames.size())
                return false;
            for (int i = 0; i < fakeNames.size(); i++)
            {
                String want = fakeNames.get(i);
                if (want == null || want.isEmpty())
                    continue;
                Parameter p = params.get(i);
                if (p == null)
                    return false;
                String ru = p.getNameRu();
                String en = p.getName();
                if (!want.equalsIgnoreCase(ru != null ? ru : "") //$NON-NLS-1$
                    && !want.equalsIgnoreCase(en != null ? en : "")) //$NON-NLS-1$
                    return false;
            }
            return true;
        }

        private static Type resolveType(String typeName)
        {
            if (typeName == null || typeName.isBlank())
                return null;
            SourceViewer viewer = ContentAssistSessionReloader.getActiveViewer();
            if (viewer == null)
                return null;
            IDocument doc = viewer.getDocument();
            if (!(doc instanceof IXtextDocument xdoc))
                return null;
            try
            {
                return xdoc.readOnly(new IUnitOfWork<Type, XtextResource>()
                {
                    @Override
                    public Type exec(XtextResource resource) throws Exception
                    {
                        return resolveTypeInResource(resource, typeName);
                    }
                });
            }
            catch (Exception ex)
            {
                return null;
            }
        }

        private static Type resolveTypeInResource(XtextResource resource, String typeName)
        {
            EObject model = BslNodeLookup.rootAst(resource);
            if (model == null)
                return null;
            IScopeProvider scopes = resource.getResourceServiceProvider()
                .get(IScopeProvider.class);
            if (scopes == null)
                return null;
            IScope scope = scopes.getScope(model,
                McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            if (scope == null)
                return null;
            IEObjectDescription desc = scope.getSingleElement(
                QualifiedName.create(typeName));
            if (desc == null)
            {
                for (IEObjectDescription d : scope.getAllElements())
                {
                    if (d == null || d.getName() == null)
                        continue;
                    if (typeName.equalsIgnoreCase(d.getName().toString()))
                    {
                        desc = d;
                        break;
                    }
                }
            }
            if (desc == null)
                return null;
            EObject obj = desc.getEObjectOrProxy();
            if (obj != null && obj.eIsProxy())
                obj = EcoreUtil.resolve(obj, resource);
            return obj instanceof Type t ? t : null;
        }

        private static Object newDataEvent(IDocumentListener listener, Class<?> eventClass,
            int posStart, int length, int stopPos, LinkedModeModel model,
            List<LinkedPosition> positions, Object objects) throws Exception
        {
            Constructor<?>[] ctors = eventClass.getDeclaredConstructors();
            for (Constructor<?> ctor : ctors)
            {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length != 7)
                    continue;
                ctor.setAccessible(true);
                return ctor.newInstance(listener, Integer.valueOf(posStart),
                    Integer.valueOf(length), Integer.valueOf(stopPos), model, positions, objects);
            }
            return null;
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
    }

}
