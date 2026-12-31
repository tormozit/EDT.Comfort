package tormozit;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.information.IInformationProviderExtension2;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationModelEvent;
import org.eclipse.jface.text.source.AnnotationRulerColumn;
import org.eclipse.jface.text.source.CompositeRuler;
import org.eclipse.jface.text.source.IAnnotationHover;
import org.eclipse.jface.text.source.IAnnotationHoverExtension;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelListener;
import org.eclipse.jface.text.source.IAnnotationModelListenerExtension;
import org.eclipse.jface.text.source.ILineRange;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.projection.IProjectionListener;
import org.eclipse.jface.text.source.projection.IProjectionPosition;
import org.eclipse.jface.text.source.projection.ProjectionAnnotation;
import org.eclipse.jface.text.source.projection.ProjectionAnnotationModel;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.dnd.ByteArrayTransfer;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSourceEvent;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Point;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.ui.editor.folding.FoldedPosition;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;

import com._1c.g5.v8.dt.bsl.model.RegionPreprocessor;

/**
 * Начальное сворачивание областей ({@code #Область}) по настройке «Автоматически сворачиваемые
 * области» (issue #527) — в том же месте, где EDT решает про штатные «Сворачивать автоматически»:
 * {@code BslFoldingRegionProvider.isInitiallyCollapsed(EObject)}. Тогда область рисуется свёрнутой
 * сразу, без кадра с развёрнутым текстом. Сворачивает и при открытии модуля, и по команде
 * «Сбросить сворачиваемые группы» ({@link ResetFoldingHandler}) — оба пути идут через
 * {@code initialize()} провайдера.
 *
 * <p>Вплетение в {@code isInitiallyCollapsed} делает ранний бандл {@code tormozit.comfort.early}
 * (см. его README): класс провайдера свёрток грузится раньше, чем активируется основной бандл, и
 * {@code WeavingHook} отсюда его уже не успевает. Вплетённый код вызывает функцию, которую
 * регистрирует {@link #install()} в {@code System.getProperties()}.
 */
public final class BslEditorFoldingHook
{
    /** Ключ функции; должен совпадать с {@code PROP_INITIALLY_COLLAPSED} в {@code tormozit.early.Activator}. */
    static final String PROP_INITIALLY_COLLAPSED = "tormozit.bslFolding.initiallyCollapsed"; //$NON-NLS-1$
    private static final String PROP_FOLDING_UPDATE = "tormozit.bslFolding.update"; //$NON-NLS-1$
    private static final String PROP_LITERAL_FOLDING = "tormozit.bslFolding.literals"; //$NON-NLS-1$
    private static final String PROP_FOLDING_PREFERENCES = "tormozit.bslFolding.preferences"; //$NON-NLS-1$
    private static final String PROP_INITIAL_FOLDING_PREFERENCES = "tormozit.bslFolding.initialPreferences"; //$NON-NLS-1$
    private static final java.util.Map<Object, FoldingUpdate> updates = new java.util.WeakHashMap<>();

    private static final AtomicBoolean installed = new AtomicBoolean();

    private static final String HOVER_MARKER = "tormozit.foldingCommentHover"; //$NON-NLS-1$

    private BslEditorFoldingHook()
    {
    }

    /** Предпросмотр на кнопке свёртки оставляем только для блоков комментариев (#805). */
    static void installCommentHover(ISourceViewer sourceViewer)
    {
        if (!(sourceViewer instanceof ProjectionViewer viewer))
            return;
        wrapProjectionHover(viewer);
        if (Boolean.TRUE.equals(viewer.getData(HOVER_MARKER)))
            return;
        viewer.setData(HOVER_MARKER, Boolean.TRUE);
        new FoldBatchTrace(viewer);
        viewer.getTextWidget().addPaintListener(event -> paintQueryIndices(viewer, event));
        viewer.addProjectionListener(new IProjectionListener()
        {
            @Override public void projectionEnabled()
            {
                wrapProjectionHover(viewer);
            }
            @Override public void projectionDisabled() {}
        });
    }

    /** Временный журнал источника события и решения JFace о пакетном обновлении. */
    private static final class FoldBatchTrace implements IProjectionListener, IAnnotationModelListener,
        IAnnotationModelListenerExtension
    {
        private static final String TOPIC = "bsl-folding-batch"; //$NON-NLS-1$
        private static final StackWalker STACK = StackWalker.getInstance();
        private final ProjectionViewer viewer;
        private ProjectionAnnotationModel model;

        private FoldBatchTrace(ProjectionViewer viewer)
        {
            this.viewer = viewer;
            viewer.addProjectionListener(this);
            viewer.getTextWidget().addDisposeListener(event -> {
                projectionDisabled();
                viewer.removeProjectionListener(this);
            });
            projectionEnabled();
        }

        @Override
        public void projectionEnabled()
        {
            ProjectionAnnotationModel current = viewer.getProjectionAnnotationModel();
            if (model == current)
                return;
            projectionDisabled();
            model = current;
            if (model != null)
                model.addAnnotationModelListener(this);
        }

        @Override
        public void projectionDisabled()
        {
            if (model != null)
            {
                model.removeAnnotationModelListener(this);
                model = null;
            }
        }

        @Override
        public void modelChanged(IAnnotationModel changedModel)
        {
        }

        @Override
        public void modelChanged(AnnotationModelEvent event)
        {
            try
            {
                IAnnotationModel producer = event.getAnnotationModel();
                StringBuilder details = new StringBuilder("publishEvent").append(eventKey(viewer, event)) //$NON-NLS-1$
                    .append(" world=").append(event.isWorldChange()); //$NON-NLS-1$
                appendFolds(details, " added", event, producer, event.getAddedAnnotations(), false); //$NON-NLS-1$
                appendFolds(details, " changed", event, producer, event.getChangedAnnotations(), false); //$NON-NLS-1$
                appendFolds(details, " removed", event, producer, event.getRemovedAnnotations(), true); //$NON-NLS-1$
                Global.tempLog(TOPIC, details.append(" source=").append(source()).toString()); //$NON-NLS-1$
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(TOPIC, "publishEvent", failure); //$NON-NLS-1$
            }
        }

        private static void appendFolds(StringBuilder details, String label, AnnotationModelEvent event,
            IAnnotationModel producer, Annotation[] annotations, boolean removed)
        {
            details.append(label).append('=').append(annotations.length).append('[');
            for (Annotation annotation : annotations)
            {
                Position position = removed ? event.getPositionOfRemovedAnnotation(annotation)
                    : producer.getPosition(annotation);
                details.append(System.identityHashCode(annotation)).append(':').append(annotation.getType());
                if (annotation instanceof ProjectionAnnotation fold)
                    details.append(fold.isCollapsed() ? ":collapsed" : ":expanded"); //$NON-NLS-1$ //$NON-NLS-2$
                if (position != null)
                {
                    details.append(':').append(position.getClass().getSimpleName()).append('@')
                        .append(position.getOffset()).append('+').append(position.getLength());
                    // Штатное слияние DefaultFoldedPosition сравнивает и границы скрываемого текста.
                    if (position instanceof org.eclipse.xtext.ui.editor.folding.DefaultFoldedPosition)
                        details.append(":content=").append(Global.getField(position, "contentStart")) //$NON-NLS-1$ //$NON-NLS-2$
                            .append('+').append(Global.getField(position, "contentLength")); //$NON-NLS-1$
                }
                details.append(' ');
            }
            details.append(']');
        }

        static void decision(Object[] args)
        {
            if (!(args[0] instanceof ProjectionViewer viewer) || !Boolean.TRUE.equals(viewer.getData(HOVER_MARKER))
                || !(args[1] instanceof AnnotationModelEvent event))
                return;
            try
            {
                Object queue = args[2];
                StringBuilder details = new StringBuilder("redrawDecision").append(eventKey(viewer, event)) //$NON-NLS-1$
                    .append(" batch=").append(args[3]) //$NON-NLS-1$
                    .append(" threshold=15") //$NON-NLS-1$
                    .append(" cost=").append(Global.getField(queue, "fExpectedExecutionCosts")); //$NON-NLS-1$ //$NON-NLS-2$
                Object commands = Global.getField(queue, "fList"); //$NON-NLS-1$
                if (commands instanceof List<?> list)
                {
                    details.append(" commands=").append(list.size()).append('['); //$NON-NLS-1$
                    for (Object command : list)
                        details.append(Global.getField(command, "fType")).append('@') //$NON-NLS-1$
                            .append(Global.getField(command, "fOffset")).append('+') //$NON-NLS-1$
                            .append(Global.getField(command, "fLength")).append(' '); //$NON-NLS-1$
                    details.append("] commandTypes=0:add,1:remove,2:invalidate"); //$NON-NLS-1$
                }
                else
                    details.append(" commands=unavailable"); //$NON-NLS-1$
                Global.tempLog(TOPIC, details.toString());
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(TOPIC, "redrawDecision", failure); //$NON-NLS-1$
            }
        }

        private static String eventKey(ProjectionViewer viewer, AnnotationModelEvent event)
        {
            return documentKey(viewer.getDocument()) + " model=" + System.identityHashCode(event.getAnnotationModel()) //$NON-NLS-1$
                + " event=" + System.identityHashCode(event); //$NON-NLS-1$
        }

        private static String documentKey(IDocument doc)
        {
            long stamp = doc instanceof IDocumentExtension4 versioned ? versioned.getModificationStamp() : -1;
            return " doc=" + System.identityHashCode(doc) + " stamp=" + stamp //$NON-NLS-1$ //$NON-NLS-2$
                + " thread=" + Thread.currentThread().getName(); //$NON-NLS-1$
        }

        private static String source()
        {
            return STACK.walk(frames -> frames.skip(1).limit(24).map(StackWalker.StackFrame::toString)
                .collect(java.util.stream.Collectors.joining(" <- "))); //$NON-NLS-1$
        }
    }

    /** Только видимые строки виджета; номера запросов рассчитаны вместе со свёртками. */
    private static void paintQueryIndices(ProjectionViewer viewer, org.eclipse.swt.events.PaintEvent event)
    {
        IDocument document = viewer.getDocument();
        var indices = BslQueryLiteralSupport.queryGroupIndices(document);
        var widget = viewer.getTextWidget();
        if (indices.isEmpty() || widget == null || widget.isDisposed())
            return;
        int top = widget.getLineIndex(Math.max(0, event.y));
        int bottom = widget.getLineIndex(Math.max(0, Math.min(widget.getClientArea().height - 1,
            event.y + event.height - 1)));
        for (int line = top; line <= bottom; line++)
        {
            int modelLine = viewer.widgetLine2ModelLine(line);
            String index = indices.get(modelLine);
            if (index == null)
                continue;
            int lineStart = widget.getOffsetAtLine(line);
            int lineEnd = lineStart + widget.getLine(line).length();
            var location = widget.getLocationAtOffset(lineEnd);
            // ProjectionSupport.ProjectionDrawingStrategy: маркер занимает среднюю ширину символа.
            int markerWidth = modelLine + 1 < document.getNumberOfLines()
                && viewer.modelLine2WidgetLine(modelLine + 1) == -1
                ? (int) event.gc.getFontMetrics().getAverageCharacterWidth() + 1 : 0;
            BracketContentHintPresenter.paintInlineHint(event.gc, widget,
                lineEnd > lineStart ? lineEnd - 1 : -1, index, location.x + markerWidth, location.y);
        }
    }

    /** Расчёт без блокировки UI; штатная замена аннотаций — только для той же версии текста. */
    private static final class FoldingUpdate
    {
        private final java.lang.ref.WeakReference<Object> provider;
        private final java.lang.ref.WeakReference<ProjectionViewer> viewer;
        private final java.lang.ref.WeakReference<org.eclipse.xtext.ui.editor.model.IXtextDocument> document;
        private final java.lang.reflect.Method filter;
        private final java.lang.reflect.Method merge;
        private final java.lang.reflect.Method update;
        private final java.lang.reflect.Method addAnnotation;
        private final java.lang.reflect.Method peek;
        private final org.eclipse.swt.widgets.Display display;
        private long requested;
        private long completed;
        private final org.eclipse.core.runtime.jobs.Job job;

        FoldingUpdate(Object provider, ProjectionViewer viewer,
            org.eclipse.xtext.ui.editor.model.IXtextDocument document) throws ReflectiveOperationException
        {
            this.provider = new java.lang.ref.WeakReference<>(provider);
            this.viewer = new java.lang.ref.WeakReference<>(viewer);
            this.document = new java.lang.ref.WeakReference<>(document);
            // Вызов приходит и из фонового notify: getDefault не обращается к SWT-контролу.
            display = org.eclipse.swt.widgets.Display.getDefault();
            Class<?> type = org.eclipse.xtext.ui.editor.folding.DefaultFoldingStructureProvider.class;
            filter = type.getDeclaredMethod("filterFoldedPositions", java.util.Collection.class); //$NON-NLS-1$
            merge = type.getDeclaredMethod("mergeFoldingRegions", java.util.Collection.class, ProjectionAnnotationModel.class); //$NON-NLS-1$
            update = type.getDeclaredMethod("updateFoldingRegions", boolean.class, ProjectionAnnotationModel.class, //$NON-NLS-1$
                java.util.Collection.class, Annotation[].class);
            addAnnotation = type.getDeclaredMethod("addProjectionAnnotation", boolean.class, Position.class, //$NON-NLS-1$
                Map.class);
            filter.setAccessible(true);
            merge.setAccessible(true);
            update.setAccessible(true);
            addAnnotation.setAccessible(true);
            peek = document.getClass().getMethod("readOnlyDataModelWithoutSync", org.eclipse.xtext.util.concurrent.IUnitOfWork.class); //$NON-NLS-1$
            job = org.eclipse.core.runtime.jobs.Job.create("Комфорт: обновление свёрток BSL", monitor -> { //$NON-NLS-1$
                return calculate(monitor);
            });
            job.setSystem(true);
            job.setPriority(org.eclipse.core.runtime.jobs.Job.DECORATE);
            job.addJobChangeListener(new org.eclipse.core.runtime.jobs.JobChangeAdapter()
            {
                @Override
                public void done(org.eclipse.core.runtime.jobs.IJobChangeEvent event)
                {
                    synchronized (FoldingUpdate.this)
                    {
                        if (requested != completed && FoldingUpdate.this.provider.get() != null)
                            job.schedule();
                    }
                }
            });
        }

        synchronized long request()
        {
            requested++;
            if (job.getState() == org.eclipse.core.runtime.jobs.Job.NONE)
                job.schedule();
            return requested;
        }

        private synchronized long generation()
        {
            return requested;
        }

        private org.eclipse.core.runtime.IStatus calculate(org.eclipse.core.runtime.IProgressMonitor monitor)
        {
            long generation = generation();
            try
            {
                Object target = provider.get();
                ProjectionViewer source = viewer.get();
                org.eclipse.xtext.ui.editor.model.IXtextDocument doc = document.get();
                if (target == null || source == null || doc == null || Global.getField(target, "editor") == null) //$NON-NLS-1$
                    return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                java.util.function.BooleanSupplier obsolete = () -> monitor.isCanceled()
                    || Global.getField(target, "editor") == null; //$NON-NLS-1$
                while (!obsolete.getAsBoolean())
                {
                    generation = generation();
                    // modelChanged уже сообщает о разобранной модели. Если текст успел
                    // уйти вперёд, новое уведомление принесёт следующий расчёт. Свёртки
                    // не должны сами запускать ContentAssistResourceSync на каждый символ.
                    Calculation calculated = (Calculation) peek.invoke(doc,
                        (org.eclipse.xtext.util.concurrent.IUnitOfWork<Calculation, org.eclipse.xtext.resource.XtextResource>) resource -> {
                        long stamp = ((IDocumentExtension4) doc).getModificationStamp();
                        String text = doc.get();
                        if (resource == null || resource.getParseResult() == null || resource.getParseResult().getRootNode() == null
                            || !text.equals(resource.getParseResult().getRootNode().getText()))
                            return null;
                        // То же условие, что в DefaultFoldingStructureProvider.modelChanged:
                        // при синтаксической ошибке существующие аннотации остаются на месте.
                        for (org.eclipse.emf.ecore.resource.Resource.Diagnostic error : resource.getErrors())
                            if (error instanceof org.eclipse.xtext.resource.XtextSyntaxDiagnostic)
                                return new Calculation(stamp, null);
                        Object regions = Global.getField(target, "foldingRegionProvider"); //$NON-NLS-1$
                        if (!(regions instanceof org.eclipse.xtext.ui.editor.folding.IFoldingRegionProvider nativeRegions))
                            throw new IllegalStateException("No native folding region provider"); //$NON-NLS-1$
                        java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition> positions =
                            nativeRegions.getFoldingRegions(doc);
                        if (stamp != ((IDocumentExtension4) doc).getModificationStamp()
                            || !text.equals(doc.get()))
                            return null;
                        return new Calculation(stamp, new java.util.LinkedHashSet<>(positions));
                    });
                    if (calculated == null)
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    if (calculated.positions == null)
                    {
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    }
                    final long readyGeneration = generation;
                    if (display.isDisposed())
                        return org.eclipse.core.runtime.Status.CANCEL_STATUS;
                    display.asyncExec(() -> publish(target, source, doc, readyGeneration, calculated));
                    return org.eclipse.core.runtime.Status.OK_STATUS;
                }
                return org.eclipse.core.runtime.Status.CANCEL_STATUS;
            }
            catch (Exception | LinkageError e)
            {
                return org.eclipse.core.runtime.Status.CANCEL_STATUS;
            }
            finally
            {
                synchronized (this)
                {
                    completed = generation;
                }
            }
        }

        @SuppressWarnings("unchecked")
        private void publish(Object target, ProjectionViewer source,
            org.eclipse.xtext.ui.editor.model.IXtextDocument doc, long generation, Calculation calculated)
        {
            if (source.getTextWidget() == null || source.getTextWidget().isDisposed()
                || source.getDocument() != doc || Global.getField(target, "editor") == null) //$NON-NLS-1$
                return;
            if (generation != generation())
            {
                return;
            }
            if (((IDocumentExtension4) doc).getModificationStamp() != calculated.stamp)
            {
                request();
                return;
            }
            ProjectionAnnotationModel model = source.getProjectionAnnotationModel();
            if (model == null)
                return;
            StyledText widget = source.getTextWidget();
            PendingFolds waiting = widget.getData(PENDING_FOLDS) instanceof PendingFolds pending ? pending : null;
            boolean transferring = waiting != null && waiting.hasPending();
            boolean replacingPreviews = transferring && waiting.hasPreviews();
            Point selection = transferring ? waiting.selectionForPublish(source) : null;
            TransferViewport viewport = transferring
                ? new TransferViewport(source, false) : null;
            try
            {
                if (replacingPreviews)
                    waiting.readPreviewStates(model);
                int calculatedCount = calculated.positions.size();
                java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition> positions =
                    (java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition>) filter.invoke(target, calculated.positions);
                int filteredCount = positions.size();
                Annotation[] removed = (Annotation[]) merge.invoke(target, positions, model);
                Annotation[] deletions = retainExpandedEndRegions(doc, model, positions, removed);
                Global.tempLog(FoldBatchTrace.TOPIC, "merge" + FoldBatchTrace.documentKey(doc) //$NON-NLS-1$
                    + " model=" + System.identityHashCode(model) + " generation=" + generation //$NON-NLS-1$ //$NON-NLS-2$
                    + " provider=" + target.getClass().getName() //$NON-NLS-1$
                    + " calculated=" + calculatedCount + " afterFilter=" + filteredCount //$NON-NLS-1$ //$NON-NLS-2$
                    + " retainedByMerge=" + (filteredCount - positions.size()) + " additions=" + positions.size() //$NON-NLS-1$ //$NON-NLS-2$
                    + " removedByMerge=" + removed.length + " deletions=" + deletions.length //$NON-NLS-1$ //$NON-NLS-2$
                    + " transferring=" + transferring); //$NON-NLS-1$
                if (transferring)
                    publishTransferredFolds(target, source, model, positions, deletions, waiting);
                else
                    update.invoke(target, false, model, positions, deletions);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
            }
            finally
            {
                if (viewport != null)
                {
                    try
                    {
                        viewport.restore(source, selection, false);
                    }
                    finally
                    {
                        waiting.foldingPublished();
                        viewport.close();
                    }
                }
            }
        }

        private void publishTransferredFolds(Object target, ProjectionViewer source, ProjectionAnnotationModel model,
            Collection<FoldedPosition> positions, Annotation[] deletions, PendingFolds waiting)
            throws ReflectiveOperationException
        {
            Map<Fold, FoldState> wanted = waiting.validStates(source.getDocument());
            Map<ProjectionAnnotation, Position> additions = new HashMap<>();
            for (FoldedPosition position : positions)
                addAnnotation.invoke(target, false, position, additions);

            var transferred = new ArrayList<ProjectionAnnotation>();
            additions.forEach((annotation, position) -> applyTransferredState(annotation, position, wanted, transferred));

            var deleted = new HashSet<>(Arrays.asList(deletions));
            var modified = new ArrayList<Annotation>();
            for (Iterator<Annotation> it = model.getAnnotationIterator(); it.hasNext();)
            {
                Annotation annotation = it.next();
                if (annotation instanceof ProjectionAnnotation fold && !deleted.contains(annotation)
                    && applyTransferredState(fold, model.getPosition(fold), wanted, transferred))
                    modified.add(fold);
            }

            // JFace получает удаление временных и добавление уже свёрнутых штатных групп одним событием.
            if (deletions.length != 0 || !additions.isEmpty() || !modified.isEmpty())
                model.modifyAnnotations(deletions, additions, modified.toArray(Annotation[]::new));
            waiting.published = List.copyOf(transferred);
            ensureFoldProjection(source, transferred);
            waiting.releasePending();
        }

        /** Замена развёрнутой области заставляет JFace повторно показать и скрыть вложенные свёртки. */
        private static Annotation[] retainExpandedEndRegions(IDocument doc, ProjectionAnnotationModel model,
            Collection<FoldedPosition> additions, Annotation[] removed)
        {
            if (removed.length == 0 || additions.isEmpty())
                return removed;

            int length = doc.getLength();
            int tailStart = length;
            try
            {
                while (tailStart > 0 && Character.isWhitespace(doc.getChar(tailStart - 1)))
                    tailStart--;
            }
            catch (BadLocationException e)
            {
                return removed;
            }
            if (tailStart == length || tailStart == 0)
                return removed;

            var deletions = new ArrayList<Annotation>(removed.length);
            for (Annotation annotation : removed)
            {
                Position position = model.getPosition(annotation);
                if (annotation instanceof ProjectionAnnotation projection && !projection.isCollapsed()
                    && position instanceof FoldedPosition existing && !existing.isDeleted()
                    && retainMatchingEndRegion(existing, additions, tailStart, length))
                    continue;
                deletions.add(annotation);
            }
            return deletions.size() == removed.length ? removed : deletions.toArray(Annotation[]::new);
        }

        private static boolean retainMatchingEndRegion(FoldedPosition existing, Collection<FoldedPosition> additions,
            int tailStart, int documentLength)
        {
            int offset = existing.getOffset();
            int previousLength = existing.getLength();
            int previousEnd = offset + previousLength;
            if (offset >= tailStart || previousEnd < tailStart || previousEnd > documentLength)
                return false;

            FoldedPosition match = null;
            for (FoldedPosition candidate : additions)
            {
                int candidateLength = candidate.getLength();
                int candidateEnd = offset + candidateLength;
                if (candidate.getClass() != existing.getClass() || candidate.getOffset() != offset
                    || candidateLength == previousLength || candidateEnd < tailStart || candidateEnd > documentLength)
                    continue;

                // Используем то же равенство позиций, что и штатное слияние, с новой длиной области.
                existing.setLength(candidateLength);
                boolean sameRegion;
                try
                {
                    sameRegion = existing.equals(candidate);
                }
                finally
                {
                    existing.setLength(previousLength);
                }
                if (sameRegion)
                {
                    if (match != null)
                        return false;
                    match = candidate;
                }
            }
            if (match == null || !additions.remove(match))
                return false;
            existing.setLength(match.getLength());
            return true;
        }

        private record Calculation(long stamp, java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition> positions) {}
    }

    /** Перенос состояния групп, целиком входящих в исходное выделение. */
    private static final class DragFolding
    {
        private static final ThreadLocal<DragFolding> active = new ThreadLocal<>();

        private final WeakReference<ProjectionViewer> source;
        private final String text;
        private final Map<Fold, FoldState> states;
        private Destination destination;
        private TransferViewport viewport;

        private DragFolding(ProjectionViewer source, String text, Map<Fold, FoldState> states)
        {
            this.source = new WeakReference<>(source);
            this.text = text;
            this.states = states;
        }

        static void handle(String phase, Object[] args)
        {
            if (!(args[0] instanceof ProjectionViewer viewer))
                return;
            try
            {
                switch (phase)
                {
                    case "start" -> start(viewer, (DragSourceEvent) args[1], (String) args[2]); //$NON-NLS-1$
                    case "beforeDrop" -> beforeDrop(viewer, (String) args[1]); //$NON-NLS-1$
                    case "drop" -> drop(viewer, (Integer) args[1], (String) args[2]); //$NON-NLS-1$
                    case "finish" -> finish(viewer, (DragSourceEvent) args[1]); //$NON-NLS-1$
                    case "abort" -> clear(); //$NON-NLS-1$
                }
            }
            catch (BadLocationException | RuntimeException e)
            {
            }
        }

        private static void start(ProjectionViewer viewer, DragSourceEvent event, String text)
            throws BadLocationException
        {
            clear();
            Point range = viewer.getSelectedRange();
            Map<Fold, FoldState> states = event.doit && text != null && text.length() == range.y
                && text.equals(viewer.getDocument().get(range.x, range.y))
                ? snapshotFolds(viewer, range) : Map.of();
            if (!states.isEmpty())
                active.set(new DragFolding(viewer, text, states));
        }

        private static void beforeDrop(ProjectionViewer viewer, String text)
        {
            DragFolding drag = active.get();
            if (drag == null || drag.viewport != null || !drag.text.equals(text))
                return;
            StyledText widget = viewer.getTextWidget();
            if (widget == null || widget.isDisposed() || !viewer.isProjectionMode())
                return;
            drag.viewport = new TransferViewport(viewer, true);
        }

        private static void drop(ProjectionViewer viewer, int offset, String text) throws BadLocationException
        {
            DragFolding drag = active.get();
            if (drag == null || drag.destination != null || !drag.text.equals(text))
                return;
            IDocument doc = viewer.getDocument();
            // При перемещении вверх/вниз позицию сдвинет штатный updater при удалении оригинала.
            Position inserted = new Position(offset, text.length());
            doc.addPosition(inserted);
            drag.destination = new Destination(new WeakReference<>(viewer), new WeakReference<>(doc), inserted);
        }

        private static void finish(ProjectionViewer source, DragSourceEvent event) throws BadLocationException
        {
            DragFolding drag = active.get();
            if (drag == null || drag.source.get() != source)
                return;
            try
            {
                Destination destination = drag.destination;
                if (destination == null || (event.detail != DND.DROP_MOVE && event.detail != DND.DROP_COPY))
                    return;
                ProjectionViewer viewer = destination.viewer.get();
                IDocument doc = destination.document.get();
                Position position = destination.position;
                if (viewer == null || doc == null || viewer.getDocument() != doc
                    || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed() || position.isDeleted()
                    || position.getLength() != drag.text.length()
                    || !drag.text.equals(doc.get(position.getOffset(), position.getLength())))
                    return;
                scheduleTransferredFolds(viewer, doc, position.getOffset(), drag.text, drag.states);
                selectTransferredRange(viewer, drag.viewport, position.getOffset(), position.getLength());
            }
            finally
            {
                clear();
            }
        }

        private static void clear()
        {
            DragFolding drag = active.get();
            active.remove();
            if (drag == null)
                return;
            try
            {
                if (drag.destination != null)
                {
                    IDocument doc = drag.destination.document.get();
                    if (doc != null)
                        doc.removePosition(drag.destination.position);
                }
            }
            finally
            {
                if (drag.viewport != null)
                    drag.viewport.close();
            }
        }

        private record Destination(WeakReference<ProjectionViewer> viewer, WeakReference<IDocument> document,
            Position position) {}
    }

    /** Верхняя видимая строка отслеживается в модели, пока редактор меняет текст и проекцию. */
    private static final class TransferViewport implements AutoCloseable
    {
        private final WeakReference<StyledText> widget;
        private final WeakReference<IDocument> document;
        private final Position top;
        private final boolean tracked;
        private final int linePixel;
        private final int vertical;
        private final int horizontal;
        private final boolean reversed;

        TransferViewport(ProjectionViewer viewer, boolean documentWillChange)
        {
            StyledText control = viewer.getTextWidget();
            IDocument doc = viewer.getDocument();
            widget = new WeakReference<>(control);
            document = new WeakReference<>(doc);
            vertical = control.getTopPixel();
            horizontal = control.getHorizontalPixel();
            linePixel = control.getLinePixel(control.getTopIndex()) - control.getTopMargin();
            Point visibleSelection = control.getSelectionRange();
            reversed = visibleSelection.y > 0 && control.getCaretOffset() == visibleSelection.x;
            int offset = viewer.getTopIndexStartOffset();
            top = offset < 0 ? null : new Position(offset);
            tracked = documentWillChange && track(doc);
            control.setRedraw(false);
        }

        private boolean track(IDocument doc)
        {
            if (top == null)
                return false;
            try
            {
                doc.addPosition(top);
                return true;
            }
            catch (BadLocationException e)
            {
                return false;
            }
        }

        void restore(ProjectionViewer viewer, Point selection, boolean reveal)
        {
            StyledText control = widget.get();
            IDocument doc = document.get();
            if (control == null || control.isDisposed() || control != viewer.getTextWidget()
                || doc == null || doc != viewer.getDocument())
                return;
            try
            {
                Point previous = viewer.getSelectedRange();
                Point visibleSelection = control.getSelectionRange();
                boolean directionChanged = !reveal && visibleSelection.y > 0
                    && reversed != (control.getCaretOffset() == visibleSelection.x);
                if (selection != null && selection.x >= 0 && selection.y >= 0
                    && (!selection.equals(previous) || directionChanged))
                {
                    if (!reveal && reversed)
                        viewer.setSelectedRange(selection.x + selection.y, -selection.y);
                    else
                        viewer.setSelectedRange(selection.x, selection.y);
                }

                int wanted = vertical;
                if (top != null && !top.isDeleted())
                {
                    int line = viewer.modelLine2WidgetLine(doc.getLineOfOffset(top.getOffset()));
                    if (line >= 0)
                        wanted = control.getTopPixel() + control.getLinePixel(line) - control.getTopMargin() - linePixel;
                }
                setTopPixel(control, wanted);
                if (reveal)
                    keepSelectionVisible(control);
                if (control.getHorizontalPixel() != horizontal)
                    control.setHorizontalPixel(horizontal);
                BslEditorRevealScrollFixHook.rememberTransferScroll(control);
            }
            catch (BadLocationException | RuntimeException e)
            {
            }
        }

        private static void keepSelectionVisible(StyledText control)
        {
            Point range = control.getSelectionRange();
            int firstLine = control.getLineAtOffset(range.x);
            int lastLine = control.getLineAtOffset(range.x + Math.max(0, range.y - 1));
            int start = control.getLinePixel(firstLine);
            int end = control.getLinePixel(lastLine + 1);
            int top = control.getTopMargin();
            int bottom = control.getClientArea().height - control.getBottomMargin();
            if (bottom <= top)
                return;
            if (end <= top)
                setTopPixel(control, control.getTopPixel() + control.getLinePixel(lastLine) - top);
            else if (start >= bottom)
                setTopPixel(control, control.getTopPixel() + control.getLinePixel(firstLine + 1) - bottom);
        }

        private static void setTopPixel(StyledText control, int pixel)
        {
            int target = Math.max(0, pixel);
            if (control.getTopPixel() != target)
                control.setTopPixel(target);
        }

        @Override
        public void close()
        {
            try
            {
                IDocument doc = document.get();
                if (tracked && doc != null)
                    doc.removePosition(top);
            }
            finally
            {
                StyledText control = widget.get();
                if (control != null && !control.isDisposed())
                    control.setRedraw(true);
            }
        }
    }

    private static final String PENDING_FOLDS = "tormozit.transferredFolds.pending"; //$NON-NLS-1$

    private static void selectTransferredRange(ProjectionViewer viewer, TransferViewport viewport, int offset,
        int length)
    {
        Point selection = new Point(offset, length);
        if (viewport == null)
            return;
        viewport.restore(viewer, selection, true);
        if (selection.equals(viewer.getSelectedRange())
            && viewer.getTextWidget().getData(PENDING_FOLDS) instanceof PendingFolds waiting)
            waiting.rememberSelection(viewer, selection);
    }

    static void beforeTransferPaint(StyledText widget)
    {
        if (widget.getData(PENDING_FOLDS) instanceof PendingFolds waiting)
            waiting.beforePaint();
    }

    private static Map<Fold, FoldState> snapshotFolds(ProjectionViewer viewer, Point range)
    {
        ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
        if (range.y <= 0 || model == null)
            return Map.of();
        Map<Fold, FoldState> states = new HashMap<>();
        for (Iterator<Annotation> it = model.getAnnotationIterator(); it.hasNext();)
        {
            Annotation annotation = it.next();
            Position position = model.getPosition(annotation);
            if (annotation instanceof ProjectionAnnotation fold && position != null && !position.isDeleted()
                && position.getOffset() >= range.x
                && position.getOffset() + position.getLength() <= range.x + range.y)
                states.put(Fold.relativeTo(position, range.x), FoldState.capture(viewer, position, range, fold.isCollapsed()));
        }
        return states;
    }

    private static final Consumer<Boolean> NO_SURROUND_FOLDS = replaced -> {};

    static void replaceSurroundedText(ITextViewer viewer, IDocument doc, int offset, int length, String replacement,
        int bodyOffset, int bodyLength, boolean indent) throws BadLocationException
    {
        Consumer<Boolean> complete = prepareSurroundFolds(viewer, doc, offset, length, replacement,
            bodyOffset, bodyLength, indent);
        boolean replaced = false;
        try
        {
            doc.replace(offset, length, replacement);
            replaced = true;
        }
        finally
        {
            complete.accept(replaced);
        }
    }

    private static Consumer<Boolean> prepareSurroundFolds(ITextViewer source, IDocument doc, int offset, int length,
        String replacement, int bodyOffset, int bodyLength, boolean indent)
    {
        if (!(source instanceof ProjectionViewer viewer) || !viewer.isProjectionMode()
            || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
            return NO_SURROUND_FOLDS;
        try
        {
            int lineStart = doc.getLineInformationOfOffset(offset).getOffset();
            int from = doc.get(lineStart, offset - lineStart).isBlank() ? lineStart : offset;
            int end = offset + bodyLength;
            IRegion line = doc.getLineInformationOfOffset(end);
            int lineEnd = line.getOffset() + line.getLength();
            boolean blankSuffix = end <= lineEnd && doc.get(end, lineEnd - end).isBlank();
            int to = offset + length;
            if (blankSuffix)
            {
                String delimiter = doc.getLineDelimiter(doc.getLineOfOffset(end));
                to = Math.max(to, lineEnd + (delimiter == null ? 0 : delimiter.length()));
            }
            Map<Fold, FoldState> original = snapshotFolds(viewer, new Point(from, to - from));
            if (original.isEmpty())
                return NO_SURROUND_FOLDS;

            var coordinates = SurroundCoordinates.map(doc.get(from, to - from), offset - from, end - from,
                replacement, bodyOffset, indent, blankSuffix && lineEnd == doc.getLength());
            Map<Fold, FoldState> mapped = new HashMap<>();
            if (coordinates != null)
                original.forEach((fold, state) -> {
                    int start = coordinates.at(fold.offset);
                    int stop = coordinates.at(fold.offset + fold.length);
                    if (start >= 0 && stop > start)
                        mapped.put(new Fold(start, stop - start, fold.type), state.map(coordinates::at));
                });
            if (mapped.isEmpty())
                return NO_SURROUND_FOLDS;

            // Правка имени области или условия сдвигает позицию тела вместе со свёртками.
            String body = replacement.substring(bodyOffset, bodyOffset + coordinates.length);
            TransferViewport viewport = new TransferViewport(viewer, true);
            return replaced -> {
                try
                {
                    if (replaced)
                    {
                        Point selection = viewer.getSelectedRange();
                        scheduleTransferredFolds(viewer, doc, offset + bodyOffset, body, mapped);
                        viewport.restore(viewer, selection, false);
                    }
                }
                catch (BadLocationException | RuntimeException e)
                {
                }
                finally
                {
                    viewport.close();
                }
            };
        }
        catch (BadLocationException | RuntimeException e)
        {
            return NO_SURROUND_FOLDS;
        }
    }

    private record SurroundCoordinates(int[] offsets, int length)
    {
        static SurroundCoordinates map(String original, int start, int end, String replacement, int bodyOffset,
            boolean indent, boolean endsDocument)
        {
            int[] offsets = new int[original.length() + 1];
            Arrays.fill(offsets, start, offsets.length, -1);
            int written = bodyOffset;
            for (int i = start; i < end; i++)
            {
                offsets[i] = written - bodyOffset;
                if (indent && (i == start || original.charAt(i - 1) == '\n'))
                {
                    if (written == replacement.length() || replacement.charAt(written++) != '\t')
                        return null;
                }
                if (written == replacement.length() || original.charAt(i) != replacement.charAt(written++))
                    return null;
            }
            offsets[end] = written - bodyOffset;
            int source = end;
            // Пробелы за концом выбранного тела остаются за закрывающей строкой.
            while (source < original.length() && delimiterLength(original, source) == 0
                && Character.isWhitespace(original.charAt(source)))
                offsets[++source] = written - bodyOffset;
            if (endsDocument)
            {
                written += delimiterLength(replacement, written);
                offsets[source] = written - bodyOffset;
            }
            while (source < original.length())
            {
                int previousBreak = delimiterLength(original, source);
                int newBreak = delimiterLength(replacement, written);
                if (previousBreak == 0 || newBreak == 0)
                    break;
                written += newBreak;
                source += previousBreak;
                offsets[source] = written - bodyOffset;
            }
            return new SurroundCoordinates(offsets, written - bodyOffset);
        }

        int at(int offset)
        {
            return offsets[offset];
        }

        private static int delimiterLength(String text, int index)
        {
            if (index >= text.length())
                return 0;
            char ch = text.charAt(index);
            if (ch == '\n')
                return 1;
            if (ch != '\r')
                return 0;
            return index + 1 < text.length() && text.charAt(index + 1) == '\n' ? 2 : 1;
        }
    }

    private static void scheduleTransferredFolds(ProjectionViewer viewer, IDocument doc, int offset,
        String text, Map<Fold, FoldState> states) throws BadLocationException
    {
        var widget = viewer.getTextWidget();
        if (viewer.getDocument() != doc || widget == null || widget.isDisposed())
            return;

        Position position = new Position(offset, text.length());
        doc.addPosition(position);
        Object existing = widget.getData(PENDING_FOLDS);
        PendingFolds waiting = existing instanceof PendingFolds pending ? pending : new PendingFolds(viewer);
        if (existing == null)
        {
            widget.setData(PENDING_FOLDS, waiting);
            widget.addDisposeListener(event -> waiting.dispose());
        }
        var pending = new Pending(new WeakReference<>(doc), position, text, new HashMap<>(states), new HashMap<>());
        waiting.add(pending, doc);
        pending.showPreviews(viewer);
        ensureFoldProjection(viewer, pending.previews.values());
        synchronized (updates)
        {
            for (FoldingUpdate update : updates.values())
                if (update.viewer.get() == viewer && update.document.get() == doc)
                    update.request();
        }
    }

    private static boolean applyTransferredState(ProjectionAnnotation annotation, Position position,
        Map<Fold, FoldState> wanted, Collection<ProjectionAnnotation> transferred)
    {
        if (position == null || position.isDeleted() || position instanceof PreviewPosition)
            return false;
        FoldState state = wanted.get(Fold.relativeTo(position, 0));
        if (state == null)
            return false;
        transferred.add(annotation);
        if (state.collapsed == annotation.isCollapsed())
            return false;
        if (state.collapsed)
            annotation.markCollapsed();
        else
            annotation.markExpanded();
        return true;
    }

    /**
     * Событие модели аннотаций может стоять в очереди JFace. Проверяем фактическую проекцию,
     * пока редактор ещё не нарисовал строки, которые уже помечены свёрнутыми.
     */
    private static void ensureFoldProjection(ProjectionViewer viewer, Collection<ProjectionAnnotation> folds)
    {
        if (folds.isEmpty() || !viewer.isProjectionMode())
            return;
        try
        {
            int visible = visibleFoldBodies(viewer, folds);
            if (visible == 0)
                return;
            Point selection = viewer.getSelectedRange();
            try (var viewport = new TransferViewport(viewer, false))
            {
                viewer.reinitializeProjection();
                viewport.restore(viewer, selection, false);
            }
        }
        catch (BadLocationException | RuntimeException e)
        {
        }
    }

    private static int visibleFoldBodies(ProjectionViewer viewer, Collection<ProjectionAnnotation> folds)
        throws BadLocationException
    {
        ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
        IDocument doc = viewer.getDocument();
        if (model == null || doc == null || doc.getLength() == 0)
            return 0;
        int lastLine = doc.getLineInformationOfOffset(doc.getLength() - 1).getOffset();
        int visible = 0;
        for (ProjectionAnnotation fold : folds)
        {
            Position position = model.getPosition(fold);
            if (!fold.isCollapsed() || position == null || position.isDeleted())
                continue;
            IRegion[] regions;
            if (position instanceof IProjectionPosition projection)
                regions = projection.computeProjectionRegions(doc);
            else
            {
                IRegion region = viewer.computeCollapsedRegion(position);
                regions = region == null ? null : new IRegion[] {region};
            }
            if (regions == null)
                continue;
            for (IRegion region : regions)
            {
                // ProjectionViewer.removeMasterDocumentRange округляет границы к началу строки.
                int start = doc.getLineInformationOfOffset(region.getOffset()).getOffset();
                int end = region.getOffset() + region.getLength();
                if (end < lastLine)
                    end = doc.getLineInformationOfOffset(end).getOffset();
                if (end <= start)
                    continue;
                IRegion[] coverage = viewer.getCoveredModelRanges(new Region(start, end - start));
                if (coverage != null && Arrays.stream(coverage).anyMatch(part -> part.getLength() > 0))
                {
                    visible++;
                    break;
                }
            }
        }
        return visible;
    }

    private record Fold(int offset, int length, String type)
    {
        static Fold relativeTo(Position position, int base)
        {
            // Повторный перенос может захватить группу до замены временной позиции штатной.
            String type = position instanceof PreviewPosition preview ? preview.fold.type : position.getClass().getName();
            return new Fold(position.getOffset() - base, position.getLength(), type);
        }
    }

    private record Section(int start, int end) {}

    /** Геометрия проекции отсчитывается от начала перенесённого текста. */
    private record FoldState(boolean collapsed, int caption, List<Section> sections)
    {
        static FoldState capture(ProjectionViewer viewer, Position position, Point range, boolean collapsed)
        {
            if (!collapsed)
                return withoutPreview(false);
            try
            {
                int caption = position.getOffset();
                IRegion[] regions;
                if (position instanceof IProjectionPosition projection)
                {
                    IDocument doc = viewer.getDocument();
                    caption += projection.computeCaptionOffset(doc);
                    regions = projection.computeProjectionRegions(doc);
                }
                else
                {
                    IRegion region = viewer.computeCollapsedRegion(position);
                    regions = region == null ? null : new IRegion[] {region};
                }
                if (regions == null || caption < position.getOffset()
                    || caption >= position.getOffset() + position.getLength())
                    return withoutPreview(true);

                var sections = new ArrayList<Section>(regions.length);
                for (IRegion region : regions)
                {
                    int start = region.getOffset();
                    int end = start + region.getLength();
                    if (start < position.getOffset() || end > position.getOffset() + position.getLength() || end <= start)
                        return withoutPreview(true);
                    sections.add(new Section(start - range.x, end - range.x));
                }
                return new FoldState(true, caption - range.x, sections);
            }
            catch (BadLocationException e)
            {
                return withoutPreview(true);
            }
        }

        static FoldState withoutPreview(boolean collapsed)
        {
            return new FoldState(collapsed, -1, List.of());
        }

        boolean hasPreview()
        {
            return collapsed && !sections.isEmpty();
        }

        FoldState withCollapsed(boolean value)
        {
            return new FoldState(value, caption, sections);
        }

        FoldState map(IntUnaryOperator coordinates)
        {
            if (!hasPreview())
                return withoutPreview(collapsed);
            int mappedCaption = coordinates.applyAsInt(caption);
            if (mappedCaption < 0)
                return withoutPreview(collapsed);
            var mapped = new ArrayList<Section>(sections.size());
            for (Section section : sections)
            {
                int start = coordinates.applyAsInt(section.start);
                int end = coordinates.applyAsInt(section.end);
                if (start < 0 || end <= start)
                    return withoutPreview(collapsed);
                mapped.add(new Section(start, end));
            }
            return new FoldState(collapsed, mappedCaption, mapped);
        }
    }

    /** Штатное слияние удаляет эту позицию и создаёт собственную аннотацию для той же области. */
    private static final class PreviewPosition extends Position implements IProjectionPosition
    {
        private final Fold fold;
        private final FoldState state;

        PreviewPosition(int base, Fold fold, FoldState state)
        {
            super(base + fold.offset, fold.length);
            this.fold = fold;
            this.state = state;
        }

        @Override
        public IRegion[] computeProjectionRegions(IDocument doc)
        {
            if (isDeleted() || getLength() != fold.length)
                return null;
            int base = getOffset() - fold.offset;
            return state.sections.stream().map(section -> new Region(base + section.start, section.end - section.start))
                .toArray(IRegion[]::new);
        }

        @Override
        public int computeCaptionOffset(IDocument doc)
        {
            return getLength() == fold.length ? state.caption - fold.offset : 0;
        }

        @Override
        public boolean equals(Object other)
        {
            return this == other;
        }

        @Override
        public int hashCode()
        {
            return System.identityHashCode(this);
        }
    }

    private record Pending(WeakReference<IDocument> document, Position position, String text,
        Map<Fold, FoldState> states, Map<Fold, ProjectionAnnotation> previews)
    {
        void showPreviews(ProjectionViewer viewer)
        {
            ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
            if (model == null)
                return;
            int base = position.getOffset();
            Map<ProjectionAnnotation, Position> additions = new HashMap<>();
            states.forEach((fold, state) -> {
                if (!state.hasPreview())
                    return;
                var annotation = new ProjectionAnnotation(true);
                additions.put(annotation, new PreviewPosition(base, fold, state));
                previews.put(fold, annotation);
            });
            if (!additions.isEmpty())
                model.modifyAnnotations(null, additions, null);
        }

        boolean matches() throws BadLocationException
        {
            IDocument doc = document.get();
            return doc != null && !position.isDeleted() && position.getLength() == text.length()
                && text.equals(doc.get(position.getOffset(), position.getLength()));
        }

        void release()
        {
            IDocument doc = document.get();
            if (doc != null)
                doc.removePosition(position);
        }
    }

    private static final class PendingFolds
    {
        private final ArrayList<Pending> items = new ArrayList<>();
        private final WeakReference<ProjectionViewer> viewer;
        private TransferredSelection selection;
        private List<ProjectionAnnotation> published = List.of();
        private boolean checkingPaint;

        PendingFolds(ProjectionViewer viewer)
        {
            this.viewer = new WeakReference<>(viewer);
        }

        void add(Pending pending, IDocument doc)
        {
            items.removeIf(item -> {
                if (item.document.get() == doc && !item.position.isDeleted())
                    return false;
                item.release();
                return true;
            });
            items.add(pending);
        }

        void releasePending()
        {
            items.forEach(Pending::release);
            items.clear();
        }

        Map<Fold, FoldState> validStates(IDocument doc)
        {
            Map<Fold, FoldState> states = new HashMap<>();
            for (Pending item : items)
            {
                try
                {
                    if (item.document.get() != doc || !item.matches())
                        continue;
                    int base = item.position.getOffset();
                    item.states.forEach((fold, state) ->
                        states.put(new Fold(base + fold.offset, fold.length, fold.type), state));
                }
                catch (BadLocationException e)
                {
                }
            }
            return states;
        }

        void beforePaint()
        {
            if (checkingPaint || (items.isEmpty() && published.isEmpty() && selection == null))
                return;
            ProjectionViewer source = viewer.get();
            if (source == null)
                return;
            checkingPaint = true;
            try
            {
                var folds = new ArrayList<>(published);
                items.forEach(item -> folds.addAll(item.previews.values()));
                ensureFoldProjection(source, folds);
                published = List.of();
                if (selection != null)
                {
                    selection.beforePaint();
                    if (!selection.active)
                        selection = null;
                }
            }
            finally
            {
                checkingPaint = false;
            }
        }

        boolean hasPreviews()
        {
            return items.stream().anyMatch(item -> !item.previews.isEmpty());
        }

        boolean hasPending()
        {
            return !items.isEmpty();
        }

        void rememberSelection(ProjectionViewer viewer, Point range)
        {
            if (selection != null)
                selection.stop();
            selection = viewer.getDocument() instanceof IDocumentExtension4 stamped
                ? new TransferredSelection(viewer, range, stamped.getModificationStamp()) : null;
        }

        Point selectionForPublish(ProjectionViewer viewer)
        {
            Point current = viewer.getSelectedRange();
            return selection == null ? current : selection.keep(viewer, current);
        }

        void foldingPublished()
        {
            if (selection != null)
                selection.published = true;
        }

        void readPreviewStates(ProjectionAnnotationModel model)
        {
            for (Pending item : items)
                item.previews.forEach((fold, annotation) -> {
                    if (model.getPosition(annotation) != null)
                        item.states.computeIfPresent(fold, (key, state) -> state.withCollapsed(annotation.isCollapsed()));
                });
        }

        void dispose()
        {
            if (selection != null)
                selection.stop();
            releasePending();
            published = List.of();
        }
    }

    /** Удерживает диапазон до первого кадра со штатными свёртками на той же версии документа. */
    private static final class TransferredSelection
    {
        private final WeakReference<ProjectionViewer> viewer;
        private final WeakReference<IDocument> document;
        private final Display display;
        private final Point range;
        private final long stamp;
        private final Listener userInput;
        private boolean active = true;
        private boolean painting;
        private boolean published;

        TransferredSelection(ProjectionViewer source, Point range, long stamp)
        {
            viewer = new WeakReference<>(source);
            document = new WeakReference<>(source.getDocument());
            display = source.getTextWidget().getDisplay();
            this.range = range;
            this.stamp = stamp;
            userInput = event -> stop();
            display.addFilter(SWT.MouseDown, userInput);
            display.addFilter(SWT.KeyDown, userInput);
        }

        Point keep(ProjectionViewer source, Point current)
        {
            if (!active)
                return current;
            IDocument doc = source.getDocument();
            if (doc != document.get() || !(doc instanceof IDocumentExtension4 stamped)
                || stamped.getModificationStamp() != stamp)
            {
                stop();
                return current;
            }
            if (current.equals(range))
                return current;
            int end = range.x + range.y;
            if (current.x < range.x || current.x > end || current.y < 0 || current.y > end - current.x)
            {
                stop();
                return current;
            }
            return range;
        }

        void beforePaint()
        {
            if (!active || painting)
                return;
            ProjectionViewer source = viewer.get();
            if (source == null)
            {
                stop();
                return;
            }
            Point current = source.getSelectedRange();
            Point stable = keep(source, current);
            if (stable.equals(current))
            {
                if (published)
                    stop();
                return;
            }
            painting = true;
            try (var viewport = new TransferViewport(source, false))
            {
                viewport.restore(source, stable, false);
                if (!stable.equals(source.getSelectedRange()))
                    stop();
            }
            finally
            {
                painting = false;
                if (published)
                    stop();
            }
        }

        void stop()
        {
            if (!active)
                return;
            active = false;
            if (!display.isDisposed())
            {
                display.removeFilter(SWT.MouseDown, userInput);
                display.removeFilter(SWT.KeyDown, userInput);
            }
        }
    }

    private static final class ClipboardFolding extends ByteArrayTransfer
    {
        private static final String FORMAT = "tormozit.bslFolds.v2"; //$NON-NLS-1$
        private static final int TYPE = registerType(FORMAT);
        private static final ClipboardFolding TRANSFER = new ClipboardFolding();
        private static final int FINGERPRINT_BYTES = 32;
        private static final Runnable NO_CLEANUP = () -> {};
        private static final ThreadLocal<CopyData> copying = new ThreadLocal<>();

        @Override protected int[] getTypeIds() { return new int[] {TYPE}; }
        @Override protected String[] getTypeNames() { return new String[] {FORMAT}; }

        static Runnable begin(Object source, int operation)
        {
            if (operation != -1 && operation != ITextOperationTarget.COPY && operation != ITextOperationTarget.CUT)
                return NO_CLEANUP;
            if (!(source instanceof ProjectionViewer viewer)
                || !BslEditorRevealScrollFixHook.isBslEditorText(viewer.getTextWidget())
                || viewer.getTextWidget().getBlockSelection() || viewer.getTextWidget().getSelectionRanges().length > 2)
                return NO_CLEANUP;
            try
            {
                return operation == -1 ? beginPaste(viewer) : beginCopy(viewer);
            }
            catch (BadLocationException | IOException | RuntimeException | SWTError e)
            {
                return NO_CLEANUP;
            }
        }

        private static Runnable beginCopy(ProjectionViewer viewer) throws BadLocationException, IOException
        {
            Point range = viewer.getSelectedRange();
            Map<Fold, FoldState> folds = snapshotFolds(viewer, range);
            if (folds.isEmpty())
                return NO_CLEANUP;
            LineOffsets text = LineOffsets.of(viewer.getDocument().get(range.x, range.y));
            CopyData previous = copying.get();
            copying.set(new CopyData(text.normalized, encode(text, folds)));
            return () -> {
                if (previous == null)
                    copying.remove();
                else
                    copying.set(previous);
            };
        }

        static Object[] extendFormats(Object[] data, Object[] types)
        {
            CopyData copy = copying.get();
            if (copy == null || data == null || !(types instanceof Transfer[] transfers) || data.length != types.length)
                return new Object[] {data, types};
            try
            {
                for (int i = 0; i < transfers.length; i++)
                {
                    if (transfers[i] != TextTransfer.getInstance() || !(data[i] instanceof String text)
                        || !copy.text.equals(LineOffsets.of(text).normalized))
                        continue;
                    Object[] extendedData = Arrays.copyOf(data, data.length + 1, Object[].class);
                    Transfer[] extendedTransfers = Arrays.copyOf(transfers, transfers.length + 1);
                    extendedData[data.length] = copy.metadata;
                    extendedTransfers[transfers.length] = TRANSFER;
                    return new Object[] {extendedData, extendedTransfers};
                }
            }
            catch (RuntimeException | SWTError e)
            {
            }
            return new Object[] {data, types};
        }

        private static Runnable beginPaste(ProjectionViewer viewer) throws IOException
        {
            Clipboard clipboard = new Clipboard(viewer.getTextWidget().getDisplay());
            String text;
            Map<Fold, FoldState> folds;
            try
            {
                Object metadata = clipboard.getContents(TRANSFER);
                if (!(metadata instanceof byte[] bytes)
                    || !(clipboard.getContents(TextTransfer.getInstance()) instanceof String plainText))
                    return NO_CLEANUP;
                text = LineOffsets.of(plainText).normalized;
                folds = decode(text, bytes);
            }
            finally
            {
                clipboard.dispose();
            }
            if (folds.isEmpty())
                return NO_CLEANUP;
            IDocument doc = viewer.getDocument();
            PasteEdit edit = new PasteEdit();
            TransferViewport viewport = new TransferViewport(viewer, true);
            try
            {
                doc.addDocumentListener(edit);
            }
            catch (RuntimeException e)
            {
                viewport.close();
                throw e;
            }
            return () -> {
                try
                {
                    finishPaste(viewer, doc, edit, text, folds, viewport);
                }
                finally
                {
                    viewport.close();
                }
            };
        }

        private static void finishPaste(ProjectionViewer viewer, IDocument doc, PasteEdit edit, String text,
            Map<Fold, FoldState> folds, TransferViewport viewport)
        {
            try
            {
                doc.removeDocumentListener(edit);
                DocumentEvent change = edit.change;
                if (edit.count != 1 || change.getText() == null || viewer.getDocument() != doc)
                    return;
                String inserted = change.getText();
                if (!inserted.equals(doc.get(change.getOffset(), inserted.length())))
                    return;
                LineOffsets actual = LineOffsets.of(inserted);
                int start = actual.normalized.indexOf(text);
                int end = start + text.length();
                // BslIndentLineAutoEditStrategy может добавить отступ к вставке с переводом строки.
                if (start < 0 || start != actual.normalized.lastIndexOf(text)
                    || !indentOnly(actual.normalized.substring(0, start))
                    || !indentOnly(actual.normalized.substring(end)))
                    return;
                int base = actual.actual(start);
                Map<Fold, FoldState> positioned = new HashMap<>();
                folds.forEach((fold, state) -> {
                    int from = actual.actual(start + fold.offset);
                    int to = actual.actual(start + fold.offset + fold.length);
                    positioned.put(new Fold(from - base, to - from, fold.type),
                        state.map(coordinate -> actual.actual(start + coordinate) - base));
                });
                int offset = change.getOffset() + base;
                String transferred = inserted.substring(base, actual.actual(end));
                scheduleTransferredFolds(viewer, doc, offset, transferred, positioned);
                selectTransferredRange(viewer, viewport, offset, transferred.length());
            }
            catch (BadLocationException | RuntimeException e)
            {
            }
        }

        private static boolean indentOnly(String text)
        {
            return text.chars().allMatch(ch -> ch == ' ' || ch == '\t');
        }

        private static byte[] encode(LineOffsets text, Map<Fold, FoldState> folds) throws IOException
        {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes))
            {
                out.write(fingerprint(text.normalized));
                for (var entry : folds.entrySet())
                {
                    Fold fold = entry.getKey();
                    int start = text.canonical(fold.offset);
                    int end = text.canonical(fold.offset + fold.length);
                    if (start < 0 || end <= start)
                        continue;
                    out.writeInt(start);
                    out.writeInt(end - start);
                    out.writeUTF(fold.type);
                    FoldState state = entry.getValue().map(text::canonical);
                    out.writeBoolean(state.collapsed);
                    out.writeInt(state.caption);
                    out.writeInt(state.sections.size());
                    for (Section section : state.sections)
                    {
                        out.writeInt(section.start);
                        out.writeInt(section.end);
                    }
                }
            }
            return bytes.toByteArray();
        }

        private static Map<Fold, FoldState> decode(String text, byte[] bytes) throws IOException
        {
            try (var in = new DataInputStream(new ByteArrayInputStream(bytes)))
            {
                if (!Arrays.equals(in.readNBytes(FINGERPRINT_BYTES), fingerprint(text)))
                    return Map.of();
                Map<Fold, FoldState> states = new HashMap<>();
                while (in.available() != 0)
                {
                    int offset = in.readInt();
                    int length = in.readInt();
                    String type = in.readUTF();
                    boolean collapsed = in.readBoolean();
                    if (offset < 0 || offset > text.length() || length <= 0 || length > text.length() - offset)
                        return Map.of();
                    int caption = in.readInt();
                    int count = in.readInt();
                    if (count < 0 || count > in.available() / (2 * Integer.BYTES)
                        || count > 0 && (caption < offset || caption >= offset + length))
                        return Map.of();
                    var sections = new ArrayList<Section>(count);
                    for (int i = 0; i < count; i++)
                    {
                        int start = in.readInt();
                        int end = in.readInt();
                        if (start < offset || end <= start || end > offset + length)
                            return Map.of();
                        sections.add(new Section(start, end));
                    }
                    states.put(new Fold(offset, length, type), new FoldState(collapsed, caption, sections));
                }
                return states;
            }
        }

        private static byte[] fingerprint(String text)
        {
            try
            {
                return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)); //$NON-NLS-1$
            }
            catch (NoSuchAlgorithmException e)
            {
                throw new IllegalStateException(e);
            }
        }

        private static final class PasteEdit implements IDocumentListener
        {
            private int count;
            private DocumentEvent change;

            @Override
            public void documentAboutToBeChanged(DocumentEvent event)
            {
            }

            @Override
            public void documentChanged(DocumentEvent event)
            {
                count++;
                change = event;
            }
        }

        private record CopyData(String text, byte[] metadata) {}

        /** Координаты формата буфера используют LF, как бы SWT ни преобразовал разделители строк. */
        private record LineOffsets(String normalized, int[] offsets)
        {
            static LineOffsets of(String text)
            {
                if (text.indexOf('\r') < 0)
                    return new LineOffsets(text, null);
                int[] offsets = new int[text.length() + 1];
                StringBuilder normalized = new StringBuilder(text.length());
                for (int i = 0; i < text.length(); i++)
                {
                    offsets[normalized.length()] = i;
                    char ch = text.charAt(i);
                    normalized.append(ch == '\r' ? '\n' : ch);
                    if (ch == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n')
                        i++;
                }
                offsets[normalized.length()] = text.length();
                return new LineOffsets(normalized.toString(), offsets);
            }

            int canonical(int offset)
            {
                return offsets == null ? offset : Arrays.binarySearch(offsets, 0, normalized.length() + 1, offset);
            }

            int actual(int offset)
            {
                return offsets == null ? offset : offsets[offset];
            }
        }
    }

    private static Boolean requestFoldingUpdate(Object provider, Boolean initialize)
    {
        if (Boolean.TRUE.equals(initialize) || provider == null || !provider.getClass().getName().equals(
            "com._1c.g5.v8.dt.bsl.ui.folding.BslFoldingStructureProvider")) //$NON-NLS-1$
            return Boolean.FALSE;
        try
        {
            IDocument requestedDocument;
            long generation;
            synchronized (updates)
            {
                Object source = Global.getField(provider, "viewer"); //$NON-NLS-1$
                if (!(source instanceof ProjectionViewer viewer)
                    || !(viewer.getDocument() instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument doc))
                    return Boolean.TRUE;
                FoldingUpdate current = updates.get(provider);
                if (current == null || current.viewer.get() != viewer || current.document.get() != doc)
                {
                    if (current != null)
                        current.job.cancel();
                    current = new FoldingUpdate(provider, viewer, doc);
                    updates.put(provider, current);
                }
                requestedDocument = doc;
                generation = current.request();
            }
            Global.tempLog(FoldBatchTrace.TOPIC, "request" + FoldBatchTrace.documentKey(requestedDocument) //$NON-NLS-1$
                + " generation=" + generation + " provider=" + provider.getClass().getName() //$NON-NLS-1$ //$NON-NLS-2$
                + " providerId=" + System.identityHashCode(provider) + " source=" + FoldBatchTrace.source()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (Exception | LinkageError e)
        {
        }
        return Boolean.TRUE;
    }

    private static void wrapProjectionHover(ProjectionViewer viewer)
    {
        // Поле SourceViewer и обход колонок — как в QuickDiffHook.
        if (!(Global.getField(viewer, "fVerticalRuler") instanceof CompositeRuler ruler)) //$NON-NLS-1$
            return;
        Iterator<?> columns = ruler.getDecoratorIterator();
        while (columns.hasNext())
        {
            // ProjectionRulerColumn имеет package visibility; методы hover доступны
            // через его публичный базовый класс AnnotationRulerColumn.
            if (columns.next() instanceof AnnotationRulerColumn column
                && column.getClass().getName().equals(
                    "org.eclipse.jface.text.source.projection.ProjectionRulerColumn")) //$NON-NLS-1$
            {
                IAnnotationHover hover = column.getHover();
                if (!(hover instanceof CommentProjectionHover)
                    && hover instanceof IAnnotationHoverExtension extension
                    && hover instanceof IInformationProviderExtension2 presenter)
                    column.setHover(new CommentProjectionHover(hover, extension, presenter));
            }
        }
    }

    private static final class CommentProjectionHover
        implements IAnnotationHover, IAnnotationHoverExtension, IInformationProviderExtension2
    {
        private final IAnnotationHover delegate;
        private final IAnnotationHoverExtension extension;
        private final IInformationProviderExtension2 presenter;

        CommentProjectionHover(IAnnotationHover delegate, IAnnotationHoverExtension extension,
            IInformationProviderExtension2 presenter)
        {
            this.delegate = delegate;
            this.extension = extension;
            this.presenter = presenter;
        }

        @Override
        public String getHoverInfo(ISourceViewer viewer, int line)
        {
            return isCommentFold(viewer, line) ? delegate.getHoverInfo(viewer, line) : null;
        }

        @Override
        public Object getHoverInfo(ISourceViewer viewer, ILineRange range, int visibleLines)
        {
            return isCommentFold(viewer, range.getStartLine())
                ? extension.getHoverInfo(viewer, range, visibleLines) : null;
        }

        @Override
        public ILineRange getHoverLineRange(ISourceViewer viewer, int line)
        {
            return isCommentFold(viewer, line) ? extension.getHoverLineRange(viewer, line) : null;
        }

        @Override public boolean canHandleMouseCursor() { return extension.canHandleMouseCursor(); }
        @Override public IInformationControlCreator getHoverControlCreator()
        {
            return extension.getHoverControlCreator();
        }
        @Override public IInformationControlCreator getInformationPresenterControlCreator()
        {
            return presenter.getInformationPresenterControlCreator();
        }

        private static boolean isCommentFold(ISourceViewer sourceViewer, int line)
        {
            if (!(sourceViewer instanceof ProjectionViewer viewer))
                return false;
            ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
            IDocument document = viewer.getDocument();
            if (model == null || document == null)
                return false;
            // Тот же выбор свёртки и строки заголовка, что у ProjectionAnnotationHover.
            Iterator<Annotation> annotations = model.getAnnotationIterator();
            while (annotations.hasNext())
            {
                Annotation annotation = annotations.next();
                if (!(annotation instanceof ProjectionAnnotation projection) || !projection.isCollapsed())
                    continue;
                Position position = model.getPosition(annotation);
                if (position == null || position.isDeleted() || position.getOffset() < 0
                    || position.getLength() <= 0)
                    continue;
                try
                {
                    int caption = position instanceof IProjectionPosition folding
                        ? folding.computeCaptionOffset(document) : 0;
                    if (document.getLineOfOffset(position.getOffset() + caption) != line)
                        continue;
                    // Проверяем весь блок: начало метода может включать его комментарий,
                    // а штатная подсказка возвращает лишь первые visibleLines строк.
                    int first = document.getLineOfOffset(position.getOffset());
                    int last = document.getLineOfOffset(position.getOffset() + position.getLength() - 1);
                    boolean comment = false;
                    for (int current = first; current <= last; current++)
                    {
                        IRegion info = document.getLineInformation(current);
                        String text = document.get(info.getOffset(), info.getLength()).stripLeading();
                        if (text.isBlank())
                            continue;
                        if (!text.startsWith("//")) //$NON-NLS-1$
                            return false;
                        comment = true;
                    }
                    return comment;
                }
                catch (BadLocationException e)
                {
                    return false;
                }
            }
            return false;
        }
    }

    /** Регистрация функции для вплетённого кода; как можно раньше из {@code Activator.start}. */
    public static void install()
    {
        if (!installed.compareAndSet(false, true))
            return;
        System.getProperties().put(PROP_INITIALLY_COLLAPSED,
            (Function<Object, Object>) BslEditorFoldingHook::isInitiallyCollapsed);
        System.getProperties().put(PROP_FOLDING_UPDATE,
            (java.util.function.BiFunction<Object, Boolean, Boolean>) BslEditorFoldingHook::requestFoldingUpdate);
        System.getProperties().put("tormozit.bslFolding.batchTrace", (Consumer<Object[]>) FoldBatchTrace::decision); //$NON-NLS-1$
        Global.tempLog(FoldBatchTrace.TOPIC, "installed redrawHookMatches=" //$NON-NLS-1$
            + System.getProperty("tormozit.bslFolding.batchTrace.patch", "pending")); //$NON-NLS-1$ //$NON-NLS-2$
        System.getProperties().put("tormozit.bslDragFolding", //$NON-NLS-1$
            (BiConsumer<String, Object[]>) DragFolding::handle);
        System.getProperties().put("tormozit.bslClipboardFolding.scope", //$NON-NLS-1$
            (BiFunction<Object, Integer, Runnable>) ClipboardFolding::begin);
        System.getProperties().put("tormozit.bslClipboardFolding.formats", //$NON-NLS-1$
            (BiFunction<Object[], Object[], Object[]>) ClipboardFolding::extendFormats);
        System.getProperties().put(PROP_LITERAL_FOLDING,
            (java.util.function.BiConsumer<Object, Object>) BslQueryLiteralSupport::addLiteralFolding);
        System.getProperties().put(PROP_FOLDING_PREFERENCES,
            (java.util.function.BiConsumer<Object, Object>) (page, parent) -> addFoldingPreferences(page, parent, false));
        System.getProperties().put(PROP_INITIAL_FOLDING_PREFERENCES,
            (java.util.function.BiConsumer<Object, Object>) (page, parent) -> addFoldingPreferences(page, parent, true));
    }

    /** Поля в обе штатные группы страницы сворачивания (#841). */
    private static void addFoldingPreferences(Object page, Object fieldParent, boolean initially)
    {
        if (!(page instanceof FieldEditorPreferencePage) || !(fieldParent instanceof Composite parent)
            || parent.isDisposed() || Boolean.TRUE.equals(parent.getData(PROP_FOLDING_PREFERENCES)))
            return;
        try
        {
            var addField = FieldEditorPreferencePage.class.getDeclaredMethod("addField", FieldEditor.class); //$NON-NLS-1$
            addField.setAccessible(true);
            if (!initially)
                for (var control : parent.getChildren())
                    if (control instanceof Button button && button.getText().startsWith("Сворачивать ")) //$NON-NLS-1$
                        button.setText("Группировать " + button.getText().substring("Сворачивать ".length())); //$NON-NLS-1$ //$NON-NLS-2$
            String[] keys = initially
                ? new String[] { ComfortSettings.PREF_FOLD_TEXT_LITERALS_INITIALLY }
                : new String[] { ComfortSettings.PREF_FOLD_TEXT_LITERALS, ComfortSettings.PREF_FOLD_BATCH_QUERIES };
            for (String key : keys)
            {
                var field = new FoldingFieldEditor(key, parent);
                addField.invoke(page, field);
            }
            parent.setData(PROP_FOLDING_PREFERENCES, Boolean.TRUE);
        }
        catch (ReflectiveOperationException | RuntimeException error)
        {
            // страница без доработки — штатный вид
        }
    }

    /** Штатные Apply/OK/Defaults страницы, хранилище и сохранение — Комфорта. */
    private static final class FoldingFieldEditor extends BooleanFieldEditor
    {
        FoldingFieldEditor(String key, Composite parent)
        {
            super(key, ComfortVisibleSettings.label(key), parent);
            // JFace initialize() сохраняет явно назначенное хранилище редактора поля.
            setPreferenceStore(ComfortSettings.getInstance().getPreferenceStore());
            var control = getDescriptionControl(parent);
            String description = ComfortSettings.PREF_FOLD_BATCH_QUERIES.equals(key)
                ? "Группировать отдельные запросы пакета по разделителю «;»."
                : "От 20 строк."
                    + (ComfortSettings.PREF_FOLD_TEXT_LITERALS_INITIALLY.equals(key)
                        ? " Сворачивать при открытии модуля и по команде «Сбросить сворачиваемые группы». "
                            + "Действует при включённой настройке «Группировать большой текстовый литерал»."
                        : " Группировать литерал целиком, включая текст запроса.");
            control.setToolTipText(TooltipText.wrap(control, description + " "
                + "После изменения настройки выполните «Сбросить сворачиваемые группы» или переоткройте модуль."
                + Global.pluginSignForTooltip()));
        }

        @Override
        public void store()
        {
            super.store();
            ComfortSettings.setAndSave(getPreferenceName(), getBooleanValue());
        }
    }

    /** Вызов из вплетённого {@code isInitiallyCollapsed}: {@code element → TRUE/FALSE}. */
    public static Object isInitiallyCollapsed(Object element)
    {
        try
        {
            if (!(element instanceof RegionPreprocessor region))
                return Boolean.FALSE;
            Set<String> names = ComfortSettings.getAutoCollapseRegionNames();
            String name = region.getName();
            if (names.isEmpty() || name == null || !names.contains(name.toLowerCase(Locale.ROOT)))
                return Boolean.FALSE;
            // Область с запомненной кареткой не сворачиваем: восстановление позиции
            // (BslModulePositionMemoryHook) её тут же развернёт.
            return !containsSavedCaret(region);
        }
        catch (Throwable t)
        {
            // Любой сбой — штатное поведение EDT, свёртки не должны ломаться.
            return Boolean.FALSE;
        }
    }

    private static boolean containsSavedCaret(RegionPreprocessor region)
    {
        ICompositeNode node = NodeModelUtils.getNode(region);
        URI uri = region.eResource() != null ? region.eResource().getURI() : null;
        if (node == null || uri == null || !uri.isPlatformResource())
            return false;
        IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(
            new org.eclipse.core.runtime.Path(uri.toPlatformString(true)));
        int caretLine = BslModulePositionMemoryHook.savedCaretLine(file) + 1; // строки узла — с 1
        if (caretLine <= 0)
            return false;
        int endOffset = BracketContentHintIndex.resolveEndOffset(region, node);
        int endLine = endOffset > node.getOffset()
            ? NodeModelUtils.getLineAndColumn(node, endOffset - 1).getLine()
            : node.getStartLine();
        return caretLine >= node.getStartLine() && caretLine <= endLine;
    }
}
