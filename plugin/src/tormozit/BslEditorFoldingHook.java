package tormozit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.information.IInformationProviderExtension2;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationRulerColumn;
import org.eclipse.jface.text.source.CompositeRuler;
import org.eclipse.jface.text.source.IAnnotationHover;
import org.eclipse.jface.text.source.IAnnotationHoverExtension;
import org.eclipse.jface.text.source.ILineRange;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.projection.IProjectionListener;
import org.eclipse.jface.text.source.projection.IProjectionPosition;
import org.eclipse.jface.text.source.projection.ProjectionAnnotation;
import org.eclipse.jface.text.source.projection.ProjectionAnnotationModel;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.ui.editor.folding.FoldedPosition;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Button;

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
            filter.setAccessible(true);
            merge.setAccessible(true);
            update.setAccessible(true);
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

        synchronized void request()
        {
            requested++;
            if (job.getState() == org.eclipse.core.runtime.jobs.Job.NONE)
                job.schedule();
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
                        long stamp = ((org.eclipse.jface.text.IDocumentExtension4) doc).getModificationStamp();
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
                        if (stamp != ((org.eclipse.jface.text.IDocumentExtension4) doc).getModificationStamp()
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
            if (((org.eclipse.jface.text.IDocumentExtension4) doc).getModificationStamp() != calculated.stamp)
            {
                request();
                return;
            }
            ProjectionAnnotationModel model = source.getProjectionAnnotationModel();
            if (model == null)
                return;
            try
            {
                java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition> positions =
                    (java.util.Collection<org.eclipse.xtext.ui.editor.folding.FoldedPosition>) filter.invoke(target, calculated.positions);
                Annotation[] removed = (Annotation[]) merge.invoke(target, positions, model);
                Annotation[] deletions = retainExpandedEndRegions(doc, model, positions, removed);
                update.invoke(target, false, model, positions, deletions);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
            }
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

    private static Boolean requestFoldingUpdate(Object provider, Boolean initialize)
    {
        if (Boolean.TRUE.equals(initialize) || provider == null || !provider.getClass().getName().equals(
            "com._1c.g5.v8.dt.bsl.ui.folding.BslFoldingStructureProvider")) //$NON-NLS-1$
            return Boolean.FALSE;
        try
        {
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
                current.request();
            }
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
