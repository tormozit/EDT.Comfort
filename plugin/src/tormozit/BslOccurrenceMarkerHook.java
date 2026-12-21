package tormozit;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.function.Function;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationModelEvent;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelListener;
import org.eclipse.jface.text.source.IAnnotationModelListenerExtension;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.dialogs.IPageChangeProvider;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.viewers.IPostSelectionProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.ui.editor.XtextEditor;
import org.eclipse.xtext.ui.editor.occurrences.DefaultOccurrenceComputer;
import org.eclipse.xtext.ui.editor.occurrences.MarkOccurrenceActionContributor;
import org.eclipse.xtext.ui.editor.occurrences.OccurrenceMarker;
import org.eclipse.xtext.ui.editor.model.TerminalsTokenTypeToPartitionMapper;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com.google.inject.Injector;

/**
 * Доработки штатной подсветки текущего идентификатора в редакторе модуля BSL
 * ({@code BslOccurrenceMarker} бандла {@code com._1c.g5.v8.dt.bsl.ui}).
 *
 * <p><b>Граница слова на {@code _}</b> ({@code #452}). В стратегии «по совпадению строкового
 * представления» (значение {@code MarkOccurrencesAnalyzerType_PlainText} — она же по умолчанию)
 * шаблон подсветки EDT берёт в {@code BslOccurrenceMarker$InnerMarkOccurrencesJob.getPattern}:
 * при пустом выделении слово расширяется от каретки циклом по
 * {@link Character#isLetterOrDigit(char)}, для которого {@code _} — разделитель. У каретки внутри
 * {@code ОповеститьПользователя_Получатели} шаблоном становится {@code Получатели}, и подсвечены
 * не вхождения этого имени, а хвосты всех имён, кончающихся на {@code Получатели}. Тем же
 * {@code isLetterOrDigit} меряет границы слова и {@code AbstractMatcherEngine.isDelimiter}
 * (бандл {@code com._1c.g5.v8.dt.markermatcher}), поэтому «целое слово» его не спасает.
 *
 * <p><b>Обход.</b> Шаблон EDT считает сам, влезть в его расчёт нельзя: job — приватный вложенный
 * класс, создаётся Guice-провайдером маркера. Зато у {@code getPattern} есть вторая ветка: при
 * <i>непустом</i> выделении шаблон — просто текст выделения. Поэтому подменяется не расчёт, а
 * вход: у штатного маркера снимается его слушатель выделения
 * ({@code OccurrenceMarker.getSelectionChangedListener}, подписан на
 * {@link IPostSelectionProvider} редактора) и ставится обёртка. Каретка без выделения внутри
 * идентификатора с {@code _} — слушателю передаётся синтетическое выделение на весь
 * идентификатор; во всех остальных случаях событие уходит как есть.
 *
 * <p>Расширяем только в стратегии «строковое представление»: в семантической EDT ищет элемент по
 * офсету выделения, и сдвиг офсета к началу идентификатора менял бы результат поиска, а не только
 * ширину слова. Стратегия читается у самого маркера (его поле {@code preferenceStore} —
 * {@code MarkOccurencesPreferences}), чтобы совпадали и значения по умолчанию.
 *
 * <p>Остальное остаётся штатным: цвета и линейка обзора, парная подсветка логических скобок
 * ({@code Если} — {@code КонецЕсли}), переключатель «Переключить маркеры вхождений».
 */
public final class BslOccurrenceMarkerHook implements IStartup
{
    /** Функция контекста для вплетения из раннего бандла. */
    static void installLiteralCallbacks()
    {
        LiteralBracketSupport.install();
    }

    /**
     * EDT выбирает парные конструкции только по написанию слова, без проверки контекста.
     * В строковом литерале оставляем обычный поиск текста базового AbstractOccurrenceMarker.
     * Поля document/selection и метод isLogicalBracket подтверждены javap bsl-ui.
     */
    private static final class LiteralBracketSupport
    {
        private static final String CALLBACK = "tormozit.occurrences.insideLiteral"; //$NON-NLS-1$
        private static final String QUERY_CALLBACK = "tormozit.occurrences.queryBrackets"; //$NON-NLS-1$
        private static final AtomicBoolean INSTALLED = new AtomicBoolean();

        static void install()
        {
            if (!INSTALLED.compareAndSet(false, true))
                return;
            System.getProperties().put(CALLBACK, (Predicate<Object>) LiteralBracketSupport::insideLiteral);
            System.getProperties().put(QUERY_CALLBACK,
                (Function<Object, Object>) LiteralBracketSupport::queryBrackets);
        }

        /** Карта применяется штатным заданием с его отменой и заменой аннотаций. */
        private static Object queryBrackets(Object job)
        {
            if (!ComfortSettings.isQueryLiteralHighlightingEnabled())
            {
                return null;
            }
            try
            {
                Object document = Global.getField(job, "document"); //$NON-NLS-1$
                Object selection = Global.getField(job, "selection"); //$NON-NLS-1$
                if (!(document instanceof IDocument doc) || !(selection instanceof ITextSelection text))
                {
                    return null;
                }
                List<int[]> ranges = BslQueryLiteralSupport.queryLogicalBrackets(doc,
                    text.getOffset(), text.getLength());
                if (ranges == null)
                    return null;
                Map<Annotation, Position> annotations = new HashMap<>();
                for (int[] range : ranges)
                {
                    Annotation annotation = new Annotation(
                        "org.eclipse.xtext.ui.editor.defaultOccurrenceAnnotation", false, //$NON-NLS-1$
                        doc.get(range[0], range[1]));
                    annotations.put(annotation, new Position(range[0], range[1]));
                }
                return annotations;
            }
            catch (Exception | LinkageError error)
            {
                return null;
            }
        }

        private static boolean insideLiteral(Object job)
        {
            if (!ComfortSettings.isQueryLiteralHighlightingEnabled())
            {
                return false;
            }
            try
            {
                Object document = Global.getField(job, "document"); //$NON-NLS-1$
                Object selection = Global.getField(job, "selection"); //$NON-NLS-1$
                if (!(document instanceof IDocument doc) || !(selection instanceof ITextSelection text))
                {
                    return false;
                }
                String partition = doc.getPartition(text.getOffset()).getType();
                boolean literal = TerminalsTokenTypeToPartitionMapper.STRING_LITERAL_PARTITION.equals(partition);
                return literal;
            }
            catch (Exception error)
            {
                return false;
            }
        }
    }

    /** Сколько раз ждём появления маркера редактора (его создаёт callback при открытии). */
    private static final int MAX_ATTACH_ATTEMPTS = 100;

    /** Обёртки по редакторам: и отметка «уже подключено», и ссылка для отписки. */
    private static final Map<XtextEditor, ISelectionChangedListener> wrappers =
        Collections.synchronizedMap(new WeakHashMap<>());

    /** Многостраничные редакторы, на смену страницы которых уже подписаны. */
    private static final Map<IEditorPart, IEditorPart> pageListeners =
        Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public void earlyStartup()
    {
        // earlyStartup идёт не в потоке UI — вся работа с рабочим столом только через asyncExec.
        Display.getDefault().asyncExec(() ->
        {
            OccurrenceTrace.installJobListener();
            PlatformUI.getWorkbench().addWindowListener(new IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w) { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w) {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w) {}
            });
            for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
                hookWindow(window);
        });
    }

    private void hookWindow(IWorkbenchWindow window)
    {
        IWorkbenchPage page = window.getActivePage();
        if (page != null)
        {
            for (IEditorReference ref : page.getEditorReferences())
                hookEditor(ref.getEditor(false));
        }

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref) { hookFromPartRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref) { hookFromPartRef(ref); }
            @Override public void partClosed(IWorkbenchPartReference ref) { unhookFromPartRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partDeactivated(IWorkbenchPartReference r) {}
            @Override public void partHidden(IWorkbenchPartReference r) {}
            @Override public void partVisible(IWorkbenchPartReference r) {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        });
    }

    private void hookFromPartRef(IWorkbenchPartReference ref)
    {
        if (ref instanceof IEditorReference editorRef)
            hookEditor(editorRef.getEditor(false));
    }

    private void unhookFromPartRef(IWorkbenchPartReference ref)
    {
        if (!(ref instanceof IEditorReference editorRef))
            return;
        BslXtextEditor editor = GetRef.getActiveBslEditor(editorRef.getEditor(false));
        if (editor == null)
            return;
        ISelectionChangedListener wrapper = wrappers.remove(editor);
        if (wrapper != null && editor.getSelectionProvider() instanceof IPostSelectionProvider post)
        {
            post.removePostSelectionChangedListener(wrapper);
            OccurrenceTrace.log("detach editor=" + OccurrenceTrace.id(editor)); //$NON-NLS-1$
        }
    }

    /**
     * Модуль редко бывает редактором верхнего уровня: в редакторе объекта метаданных или формы
     * ({@code CommonModuleEditor}, {@code FormEditor}, {@code CatalogEditor} и т.п.)
     * {@link BslXtextEditor} — вложенный редактор страницы «Модуль», и открытая вкладка
     * {@code instanceof BslXtextEditor} не является. Поэтому редактор модуля вынимается через
     * {@link GetRef#getActiveBslEditor(org.eclipse.ui.IWorkbenchPart)}, а на смену страницы внутри
     * многостраничного редактора ставится {@link IPageChangedListener}: страницы создаются лениво,
     * и до первого открытия «Модуля» вкладка ещё не знает своего вложенного редактора.
     */
    private void hookEditor(IEditorPart part)
    {
        if (part == null)
            return;
        if (part instanceof IPageChangeProvider pages && pageListeners.putIfAbsent(part, part) == null)
            pages.addPageChangedListener(event -> hookEditor(part));

        BslXtextEditor editor = GetRef.getActiveBslEditor(part);
        if (editor == null)
            return;
        QueryBracketSupport.installModuleEditor(editor);
        if (wrappers.containsKey(editor))
            return;
        Display.getDefault().asyncExec(() -> attach(editor, 0));
    }

    /**
     * Подменяет слушателя выделения у штатного маркера редактора. Маркер создаётся
     * {@code MarkOccurrenceActionContributor.contributeActions} при открытии редактора — если его
     * ещё нет, пробуем позже.
     */
    private void attach(BslXtextEditor editor, int attempt)
    {
        if (editor.getSite() == null || wrappers.containsKey(editor))
            return;

        ISourceViewer viewer = editor.getInternalSourceViewer();
        OccurrenceTrace.observe(editor, viewer);
        OccurrenceMarker marker = findMarker(editor);
        ISelectionProvider provider = editor.getSelectionProvider();
        if (marker == null || !(provider instanceof IPostSelectionProvider post))
        {
            OccurrenceTrace.log("attach-wait editor=" + OccurrenceTrace.id(editor) + " attempt=" + attempt //$NON-NLS-1$ //$NON-NLS-2$
                + " viewer=" + OccurrenceTrace.id(viewer) + " marker=" + OccurrenceTrace.id(marker) //$NON-NLS-1$ //$NON-NLS-2$
                + " provider=" + OccurrenceTrace.id(provider)); //$NON-NLS-1$
            if (attempt >= MAX_ATTACH_ATTEMPTS)
                return;
            Display.getDefault().asyncExec(() -> attach(editor, attempt + 1));
            return;
        }

        Object listener = Global.invoke(marker, "getSelectionChangedListener"); //$NON-NLS-1$
        if (!(listener instanceof ISelectionChangedListener stock))
        {
            OccurrenceTrace.log("attach-no-listener editor=" + OccurrenceTrace.id(editor) //$NON-NLS-1$
                + " marker=" + OccurrenceTrace.id(marker)); //$NON-NLS-1$
            return;
        }

        ISelectionChangedListener wrapper = event ->
        {
            ISourceViewer currentViewer = editor.getInternalSourceViewer();
            String context = " editor=" + OccurrenceTrace.id(editor) + " viewer=" + OccurrenceTrace.id(currentViewer); //$NON-NLS-1$ //$NON-NLS-2$
            OccurrenceTrace.log("post-selection" + context + OccurrenceTrace.range(event.getSelection())); //$NON-NLS-1$
            OccurrenceTrace.observe(editor, currentViewer);
            if (currentViewer != null)
                TextEditorOccurrencesSupport.clearSearchHighlightIfSelectionEmpty(currentViewer.getTextWidget());
            SelectionChangedEvent forwarded = widen(editor, marker, event);
            OccurrenceTrace.log("stock-enter" + context + OccurrenceTrace.range(forwarded.getSelection()) //$NON-NLS-1$
                + " enabled=" + Global.getField(marker, "isMarkOccurrences")); //$NON-NLS-1$ //$NON-NLS-2$
            long start = System.nanoTime();
            try
            {
                stock.selectionChanged(forwarded);
            }
            catch (RuntimeException | Error failure)
            {
                Global.tempLogException(OccurrenceTrace.TOPIC, "stock-error" + context, failure); //$NON-NLS-1$
                throw failure;
            }
            finally
            {
                OccurrenceTrace.log("stock-exit" + context + " ms=" + (System.nanoTime() - start) / 1_000_000); //$NON-NLS-1$ //$NON-NLS-2$
            }
        };
        post.removePostSelectionChangedListener(stock);
        post.addPostSelectionChangedListener(wrapper);
        wrappers.put(editor, wrapper);
        OccurrenceTrace.log("attach-ok editor=" + OccurrenceTrace.id(editor) + " viewer=" + OccurrenceTrace.id(viewer) //$NON-NLS-1$ //$NON-NLS-2$
            + " marker=" + OccurrenceTrace.id(marker)); //$NON-NLS-1$
    }

    /** Штатный маркер вхождений редактора — {@code null}, если он ещё не создан. */
    private static OccurrenceMarker findMarker(XtextEditor editor)
    {
        try
        {
            Injector injector = bslUiInjector();
            if (injector == null)
                return null;
            return injector.getInstance(MarkOccurrenceActionContributor.class)
                .findOccurrenceMarker(editor);
        }
        catch (Exception e)
        {
            Global.tempLogException(OccurrenceTrace.TOPIC, "find-marker editor=" + OccurrenceTrace.id(editor), e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Guice-инжектор языка BSL — тот же, из которого редактор берёт свои части
     * ({@code MarkOccurrenceActionContributor} в нём — синглтон, у всех редакторов один).
     * У {@code BslActivator.getInjector} в этой версии EDT есть параметр языка.
     */
    static Injector bslUiInjector() throws Exception
    {
        Class<?> activatorClass =
            BslSyntaxAssist.bslUiClass("com._1c.g5.v8.dt.bsl.ui.internal.BslActivator"); //$NON-NLS-1$
        if (activatorClass == null)
            return null;
        Object activator = activatorClass.getMethod("getInstance").invoke(null); //$NON-NLS-1$
        if (activator == null)
            return null;
        Object language = activatorClass.getField("COM__1C_G5_V8_DT_BSL_BSL").get(null); //$NON-NLS-1$
        Object injector = activatorClass.getMethod("getInjector", String.class) //$NON-NLS-1$
            .invoke(activator, language);
        return injector instanceof Injector guice ? guice : null;
    }

    /**
     * Событие для штатного слушателя: если каретка стоит без выделения внутри идентификатора с
     * {@code _}, вместо неё подставляется выделение на весь идентификатор. Иначе — исходное
     * событие: там штатный расчёт слова уже верен, и трогать его незачем.
     */
    private static SelectionChangedEvent widen(BslXtextEditor editor, OccurrenceMarker marker,
        SelectionChangedEvent event)
    {
        try
        {
            ISelection selection = event.getSelection();
            if (!(selection instanceof ITextSelection text) || text.getLength() != 0)
                return event;
            if (!isPlainTextStrategy(marker))
                return event;

            ISourceViewer viewer = editor.getInternalSourceViewer();
            IDocument document = viewer != null ? viewer.getDocument() : null;
            if (document == null)
                return event;

            int[] word = identifierAt(document, text.getOffset());
            if (word == null)
                return event;

            return new SelectionChangedEvent(event.getSelectionProvider(),
                new TextSelection(document, word[0], word[1] - word[0]));
        }
        catch (Exception e)
        {
            Global.tempLogException(OccurrenceTrace.TOPIC, "widen editor=" + OccurrenceTrace.id(editor), e); //$NON-NLS-1$
            return event;
        }
    }

    /** Временная диагностика от каретки до изменения модели аннотаций. */
    private static final class OccurrenceTrace implements IAnnotationModelListener, IAnnotationModelListenerExtension
    {
        private static final String TOPIC = "bsl-occurrences"; //$NON-NLS-1$
        private static final String WIDGET_KEY = "tormozit.bslOccurrenceTrace"; //$NON-NLS-1$
        private static final String TEXT_JOB =
            "com._1c.g5.v8.dt.bsl.ui.editor.occurrences.BslOccurrenceMarker$InnerMarkOccurrencesJob"; //$NON-NLS-1$
        private static final String SEMANTIC_JOB =
            "org.eclipse.xtext.ui.editor.occurrences.OccurrenceMarker$MarkOccurrenceJob"; //$NON-NLS-1$

        private final String context;
        private IAnnotationModel model;

        private OccurrenceTrace(BslXtextEditor editor, ISourceViewer viewer)
        {
            context = " editor=" + id(editor) + " viewer=" + id(viewer); //$NON-NLS-1$ //$NON-NLS-2$
        }

        static void observe(BslXtextEditor editor, ISourceViewer viewer)
        {
            StyledText widget = viewer == null ? null : viewer.getTextWidget();
            if (widget == null || widget.isDisposed())
                return;
            if (widget.getData(WIDGET_KEY) instanceof OccurrenceTrace existing)
            {
                existing.observeModel(viewer.getAnnotationModel());
                return;
            }

            OccurrenceTrace trace = new OccurrenceTrace(editor, viewer);
            widget.setData(WIDGET_KEY, trace);
            widget.addCaretListener(event ->
            {
                log("caret" + trace.context + " widgetOffset=" + event.caretOffset); //$NON-NLS-1$ //$NON-NLS-2$
                trace.observeModel(viewer.getAnnotationModel());
            });
            widget.addDisposeListener(event -> trace.observeModel(null));
            IAnnotationModel current = viewer.getAnnotationModel();
            log("observe" + trace.context + " model=" + id(current)); //$NON-NLS-1$ //$NON-NLS-2$
            trace.observeModel(current);
        }

        void observeModel(IAnnotationModel current)
        {
            if (model == current)
                return;
            if (model != null)
                model.removeAnnotationModelListener(this);
            log("model" + context + " previous=" + id(model) + " current=" + id(current)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            model = current;
            if (model != null)
                model.addAnnotationModelListener(this);
        }

        @Override
        public void modelChanged(IAnnotationModel source)
        {
            log("model-changed" + context + " model=" + id(source)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        @Override
        public void modelChanged(AnnotationModelEvent event)
        {
            int added = countOccurrences(event.getAddedAnnotations());
            int removed = countOccurrences(event.getRemovedAnnotations());
            int changed = countOccurrences(event.getChangedAnnotations());
            if (added != 0 || removed != 0 || changed != 0)
                log("annotations" + context + " model=" + id(event.getAnnotationModel()) //$NON-NLS-1$ //$NON-NLS-2$
                    + " added=" + added + " removed=" + removed + " changed=" + changed); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        private static int countOccurrences(Annotation[] annotations)
        {
            int count = 0;
            for (Annotation annotation : annotations)
            {
                String type = annotation.getType();
                if (DefaultOccurrenceComputer.OCCURRENCE_ANNOTATION_TYPE.equals(type)
                    || DefaultOccurrenceComputer.DECLARATION_ANNOTATION_TYPE.equals(type))
                    count++;
            }
            return count;
        }

        static void installJobListener()
        {
            Job.getJobManager().addJobChangeListener(new JobChangeAdapter()
            {
                @Override public void scheduled(IJobChangeEvent event) { job("scheduled", event); } //$NON-NLS-1$
                @Override public void running(IJobChangeEvent event) { job("running", event); } //$NON-NLS-1$
                @Override public void done(IJobChangeEvent event) { job("done", event); } //$NON-NLS-1$
            });
        }

        private static void job(String stage, IJobChangeEvent event)
        {
            Job job = event.getJob();
            String type = job.getClass().getName();
            String detail;
            if (TEXT_JOB.equals(type))
            {
                detail = " mode=text viewer=" + id(Global.getField(job, "viewer")) //$NON-NLS-1$ //$NON-NLS-2$
                    + range(Global.getField(job, "selection")); //$NON-NLS-1$
            }
            else if (SEMANTIC_JOB.equals(type)
                && Global.getField(job, "initialEditor") instanceof BslXtextEditor editor) //$NON-NLS-1$
            {
                detail = " mode=semantic editor=" + id(editor) + range(Global.getField(job, "initialSelection")); //$NON-NLS-1$ //$NON-NLS-2$
            }
            else
                return;

            IStatus result = event.getResult();
            log("job-" + stage + " job=" + id(job) + detail + " state=" + job.getState() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " severity=" + (result == null ? "-" : result.getSeverity())); //$NON-NLS-1$ //$NON-NLS-2$
            if (result != null && result.getException() != null)
                Global.tempLogException(TOPIC, "job-error job=" + id(job), result.getException()); //$NON-NLS-1$
        }

        static String range(Object selection)
        {
            if (selection instanceof ITextSelection text)
                return " offset=" + text.getOffset() + " length=" + text.getLength(); //$NON-NLS-1$ //$NON-NLS-2$
            return " selection=" + (selection == null ? "-" : selection.getClass().getName()); //$NON-NLS-1$ //$NON-NLS-2$
        }

        static String id(Object object)
        {
            return object == null ? "-" : Integer.toHexString(System.identityHashCode(object)); //$NON-NLS-1$
        }

        static void log(String message)
        {
            Global.tempLog(TOPIC, message);
        }
    }

    /**
     * Границы идентификатора вокруг {@code offset}, если он содержит {@code _} — иначе
     * {@code null} (штатный расчёт даст то же слово). Символы идентификатора — как у навигации
     * по словам плагина ({@link IdentifierSelectionSupport#isIdentifierChar(char)}).
     *
     * @return {@code [начало, конец)} или {@code null}
     */
    private static int[] identifierAt(IDocument document, int offset) throws BadLocationException
    {
        int length = document.getLength();
        if (offset < 0 || offset > length)
            return null;

        int start = offset;
        while (start > 0 && IdentifierSelectionSupport.isIdentifierChar(document.getChar(start - 1)))
            start--;
        int end = offset;
        while (end < length && IdentifierSelectionSupport.isIdentifierChar(document.getChar(end)))
            end++;

        boolean underscore = false;
        for (int i = start; i < end && !underscore; i++)
            underscore = document.getChar(i) == '_';
        return underscore ? new int[] { start, end } : null;
    }

    /**
     * Стратегия «по совпадению строкового представления». Читается у самого маркера
     * ({@code MarkOccurencesPreferences} в его поле {@code preferenceStore}) — так учитывается и
     * значение по умолчанию, которое EDT задаёт своим инициализатором преференсов.
     */
    private static boolean isPlainTextStrategy(OccurrenceMarker marker)
    {
        Object preferences = marker != null ? Global.getField(marker, "preferenceStore") : null; //$NON-NLS-1$
        Object plainText = preferences != null
            ? Global.invoke(preferences, "isPlainTextAnalyzerType") //$NON-NLS-1$
            : null;
        return Boolean.TRUE.equals(plainText);
    }
}
