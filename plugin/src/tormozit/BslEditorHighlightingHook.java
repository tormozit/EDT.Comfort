package tormozit;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceConverter;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.TextAttribute;
import org.eclipse.jface.text.TextPresentation;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextPresentationListener;
import org.eclipse.jface.text.ITextInputListener;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CaretEvent;
import org.eclipse.swt.custom.CaretListener;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.editors.text.EditorsUI;
import org.eclipse.ui.texteditor.AbstractDecoratedTextEditorPreferenceConstants;
import org.eclipse.xtext.ide.editor.syntaxcoloring.IHighlightedPositionAcceptor;
import org.eclipse.xtext.ide.editor.syntaxcoloring.ISemanticHighlightingCalculator;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.XtextSourceViewer;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.syntaxcoloring.AttributedPosition;
import org.eclipse.xtext.ui.editor.syntaxcoloring.HighlightingPresenter;
import org.eclipse.xtext.ui.editor.syntaxcoloring.HighlightingReconciler;
import org.eclipse.xtext.ui.editor.syntaxcoloring.TextAttributeProvider;
import org.eclipse.xtext.util.CancelIndicator;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorXtextEditorPage;

/**
 * Подключает подсветку серверных вызовов и создаваемых
 * переменных к BSL-редакторам: оборачивает
 * {@code newCalculator} реконсилера и применяет полный цикл Xtext-highlighting
 * (включая {@code updatePresentation}) после открытия/активации.
 */
public final class BslEditorHighlightingHook implements IStartup
{
    private static final String TAG = "ServerCallHL"; //$NON-NLS-1$
    private static final AtomicBoolean installed = new AtomicBoolean();
    private static final List<Object> patchedReconcilers = new ArrayList<>();
    private static final Map<DtGranularEditor<?>, IPageChangedListener> pageListeners = new HashMap<>();
    /** Debounce Job'ов apply: partOpened+Activated+BroughtToTop иначе дают тройной залп. */
    private static final Map<Object, Job> pendingApplyJobs = new IdentityHashMap<>();
    private static final long APPLY_DEBOUNCE_MS = 50L;
    private static final String MODEL_CALLBACK = "tormozit.bslHighlighting.modelChanged"; //$NON-NLS-1$


    @Override
    public void earlyStartup()
    {
        if (!installed.compareAndSet(false, true))
            return;

        System.getProperties().put(MODEL_CALLBACK,
            (java.util.function.BiPredicate<Object, Object>) (reconciler, resource) -> {
                if (!(reconciler instanceof HighlightingReconciler hr) || !(resource instanceof XtextResource))
                    return false;
                XtextSourceViewer source = resolveSourceViewer(hr);
                if (source == null || source.getXtextDocument() == null)
                    return false;
                applyHighlightingNow(reconciler);
                return true;
            });

        PlatformUI.getWorkbench().getDisplay().asyncExec(() -> {
            for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
                registerWindow(window);
            PlatformUI.getWorkbench().addWindowListener(new WindowAdapter());
        });

        Activator.getDefault().getPreferenceStore()
            .addPropertyChangeListener(event -> {
                String prop = event.getProperty();
                if (ComfortSettings.PREF_SERVER_CALL_HIGHLIGHTING_ENABLED.equals(prop)
                    || ComfortSettings.PREF_SERVER_CALL_HIGHLIGHTING_COLOR.equals(prop)
                    || ComfortSettings.PREF_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR.equals(prop)
                    || ComfortSettings.PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED.equals(prop)
                    || ComfortSettings.PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR.equals(prop)
                    || ComfortSettings.PREF_QUERY_LITERAL_HIGHLIGHTING_ENABLED.equals(prop)
                    || ComfortSettings.PREF_FILTER_MATCH_COLOR.equals(prop))
                {
                    PlatformUI.getWorkbench().getDisplay().asyncExec(() -> {
                        SmartMatchHighlight.clearColorCache();
                        refreshAllEditors();
                    });
                }
            });

        // Смена e4 CSS темы (светлая↔тёмная): сброс кэша FG и пересчёт подсветки.
        IEclipsePreferences themeNode = InstanceScope.INSTANCE.getNode(
            "org.eclipse.e4.ui.css.swt.theme"); //$NON-NLS-1$
        themeNode.addPreferenceChangeListener(event -> {
            PlatformUI.getWorkbench().getDisplay().asyncExec(() -> {
                SmartMatchHighlight.clearColorCache();
                refreshAllEditors();
            });
        });
    }

    static void refreshAllEditors()
    {
        if (!installed.get())
            return;
        if (PlatformUI.getWorkbench().getDisplay() == null
            || PlatformUI.getWorkbench().getDisplay().isDisposed())
            return;
        for (Object reconciler : patchedReconcilers)
        {
            registerServerCallStyle(reconciler);
            applyHighlightingNow(reconciler);
        }
    }

    /**
     * Применяет подсветку после wrap калькулятора: полный пайплайн Xtext до
     * {@code updatePresentation}, с debounce на реконсилер. Штатный
     * {@code modelChanged} на переоткрытом standalone-модуле часто выходит рано
     * из‑за гонки с параллельными refresh Job'ами.
     */
    private static void applyHighlightingNow(Object reconciler)
    {
        try
        {
            if (!(reconciler instanceof HighlightingReconciler hr))
                return;

            XtextSourceViewer sourceViewer = resolveSourceViewer(hr);
            if (sourceViewer == null)
                return;
            IXtextDocument document = sourceViewer.getXtextDocument();
            if (document == null)
                return;


            synchronized (pendingApplyJobs)
            {
                Job previous = pendingApplyJobs.get(hr);
                if (previous != null)
                    previous.cancel();

                Job job = new Job("Comfort: server-call highlighting apply") //$NON-NLS-1$
                {
                    @Override
                    protected IStatus run(IProgressMonitor monitor)
                    {
                        long started = System.nanoTime();
                        try
                        {
                            if (monitor.isCanceled())
                                return Status.CANCEL_STATUS;

                            runFullHighlightingApply(hr, document, monitor);
                        }
                        catch (Exception e)
                        {
                            Global.log(TAG, "applyHighlightingNow job failed: " //$NON-NLS-1$
                                + e.getClass().getSimpleName() + " " + e.getMessage()); //$NON-NLS-1$
                        }
                        finally
                        {
                            Global.tempLog("bsl-module-open", "highlight job module=" + document.getResourceURI() //$NON-NLS-1$ //$NON-NLS-2$
                                + " ms=" + (System.nanoTime() - started) / 1_000_000L //$NON-NLS-1$
                                + " canceled=" + monitor.isCanceled()); //$NON-NLS-1$
                            synchronized (pendingApplyJobs)
                            {
                                if (pendingApplyJobs.get(hr) == this)
                                {
                                    pendingApplyJobs.remove(hr);
                                    // Уступив подсказке, не теряем последнее обновление раскраски.
                                    if (monitor.isCanceled() && resolveSourceViewer(hr) == sourceViewer
                                        && sourceViewer.getDocument() == document
                                        && sourceViewer.getTextWidget() != null
                                        && !sourceViewer.getTextWidget().isDisposed())
                                        applyHighlightingNow(hr);
                                }
                            }
                        }
                        return Status.OK_STATUS;
                    }
                };
                job.setSystem(true);
                job.setPriority(Job.DECORATE);
                pendingApplyJobs.put(hr, job);
                job.schedule(APPLY_DEBOUNCE_MS);
            }
        }
        catch (Exception e)
        {
            Global.log(TAG, "applyHighlightingNow failed: " + e.getClass().getSimpleName() //$NON-NLS-1$
                + " " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static XtextSourceViewer resolveSourceViewer(HighlightingReconciler hr)
    {
        try
        {
            Field sourceViewerField = findField(HighlightingReconciler.class, "sourceViewer"); //$NON-NLS-1$
            if (sourceViewerField == null)
                return null;
            sourceViewerField.setAccessible(true);
            Object sourceViewerObj = sourceViewerField.get(hr);
            return sourceViewerObj instanceof XtextSourceViewer sourceViewer ? sourceViewer : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Полный аналог тела {@code HighlightingReconciler.modelChanged} до
     * {@code updatePresentation}. Управляет флагом {@code reconciling}, чтобы
     * параллельный native reconcile не вошёл в середину.
     */
    @SuppressWarnings("unchecked")
    private static void runFullHighlightingApply(HighlightingReconciler hr, IXtextDocument document,
        IProgressMonitor monitor)
    {
        Field reconcileLockField = findField(HighlightingReconciler.class, "fReconcileLock"); //$NON-NLS-1$
        Field reconcilingField = findField(HighlightingReconciler.class, "reconciling"); //$NON-NLS-1$
        Field presenterField = findField(HighlightingReconciler.class, "presenter"); //$NON-NLS-1$
        Field addedField = findField(HighlightingReconciler.class, "addedPositions"); //$NON-NLS-1$
        Field removedField = findField(HighlightingReconciler.class, "removedPositions"); //$NON-NLS-1$
        Method startMethod = findMethod(HighlightingReconciler.class, "startReconcilingPositions"); //$NON-NLS-1$
        Method reconcileMethod = findMethod(HighlightingReconciler.class, "reconcilePositions", //$NON-NLS-1$
            XtextResource.class, CancelIndicator.class);
        Method updateMethod = findMethod(HighlightingReconciler.class, "updatePresentation", //$NON-NLS-1$
            TextPresentation.class, List.class, List.class, XtextResource.class);
        Method stopMethod = findMethod(HighlightingReconciler.class, "stopReconcilingPositions"); //$NON-NLS-1$

        if (reconcileLockField == null || reconcilingField == null || presenterField == null
            || addedField == null || removedField == null || startMethod == null
            || reconcileMethod == null || updateMethod == null || stopMethod == null)
        {
            Global.log(TAG, "runFullHighlightingApply: reflection members missing"); //$NON-NLS-1$
            return;
        }

        try
        {
            reconcileLockField.setAccessible(true);
            reconcilingField.setAccessible(true);
            presenterField.setAccessible(true);
            addedField.setAccessible(true);
            removedField.setAccessible(true);
            startMethod.setAccessible(true);
            reconcileMethod.setAccessible(true);
            updateMethod.setAccessible(true);
            stopMethod.setAccessible(true);

            Object lock = reconcileLockField.get(hr);
            if (lock == null)
                return;

            synchronized (lock)
            {
                if (reconcilingField.getBoolean(hr))
                {
                    monitor.setCanceled(true);
                    return;
                }
                reconcilingField.setBoolean(hr, true);
            }

            HighlightingPresenter presenter = null;
            try
            {
                if (monitor != null && monitor.isCanceled())
                    return;

                Object presenterObj = presenterField.get(hr);
                if (!(presenterObj instanceof HighlightingPresenter p))
                    return;
                presenter = p;

                presenter.setCanceled(false);
                if (presenter.isCanceled())
                    return;

                startMethod.invoke(hr);
                if (presenter.isCanceled() || (monitor != null && monitor.isCanceled()))
                    return;

                // Раскраска читает готовый AST: чтение для автодополнения отменяет проверку
                // и запускает её заново, из-за чего при каждом вводе мигают маркеры проблем (#1042).
                long readStarted = System.nanoTime();
                HighlightingRead prepared = ContentAssistSessionReloader.readOnlyPeekAstLowPriority(document, monitor,
                    resource -> {
                        long acquired = System.nanoTime();
                        Global.tempLog("bsl-module-open", "highlight read module=" + document.getResourceURI() //$NON-NLS-1$ //$NON-NLS-2$
                            + " waitMs=" + (acquired - readStarted) / 1_000_000L); //$NON-NLS-1$
                        if (monitor.isCanceled() || resource == null || resource.getParseResult() == null
                            || resource.getParseResult().getRootNode() == null
                            || !resource.getParseResult().getRootNode().getText().equals(document.get()))
                        {
                            monitor.setCanceled(true);
                            return null;
                        }
                        resetDelegateStamp(hr);
                        try
                        {
                            reconcileMethod.invoke(hr, resource, (CancelIndicator) monitor::isCanceled);
                        }
                        finally
                        {
                            Global.tempLog("bsl-module-open", "highlight reconcile module=" + resource.getURI() //$NON-NLS-1$ //$NON-NLS-2$
                                + " ms=" + (System.nanoTime() - acquired) / 1_000_000L); //$NON-NLS-1$
                        }
                        return new HighlightingRead(resource,
                            ((org.eclipse.jface.text.IDocumentExtension4) document).getModificationStamp(),
                            new ArrayList<>((List<AttributedPosition>) addedField.get(hr)),
                            new ArrayList<>((List<AttributedPosition>) removedField.get(hr)));
                    });
                if (prepared == null || presenter.isCanceled() || monitor.isCanceled())
                    return;
                // Текстовая presentation использует готовые позиции, а не AST. Модель уже свободна.
                List<AttributedPosition> added = prepared.added();
                List<AttributedPosition> removed = prepared.removed();
                long presentationStarted = System.nanoTime();
                TextPresentation textPresentation = presenter.createPresentation(added, removed);
                Global.tempLog("bsl-module-open", "highlight presentation module=" + document.getResourceURI() //$NON-NLS-1$ //$NON-NLS-2$
                    + " us=" + (System.nanoTime() - presentationStarted) / 1_000L //$NON-NLS-1$
                    + " added=" + added.size() + " removed=" + removed.size()); //$NON-NLS-1$ //$NON-NLS-2$
                if (textPresentation == null
                    || presenter.isCanceled()
                    || (monitor != null && monitor.isCanceled()))
                    return;

                if (prepared.stamp() != ((org.eclipse.jface.text.IDocumentExtension4) document).getModificationStamp())
                {
                    monitor.setCanceled(true);
                    return;
                }
                long updateStarted = System.nanoTime();
                updateMethod.invoke(hr, textPresentation, added, removed, prepared.resource());
                Global.tempLog("bsl-module-open", "highlight submit module=" + document.getResourceURI() //$NON-NLS-1$ //$NON-NLS-2$
                    + " us=" + (System.nanoTime() - updateStarted) / 1_000L); //$NON-NLS-1$
            }
            finally
            {
                if (presenter != null)
                    presenter.setCanceled(false);
                try
                {
                    stopMethod.invoke(hr);
                }
                catch (Exception ignored)
                {
                }
                synchronized (lock)
                {
                    reconcilingField.setBoolean(hr, false);
                }
            }
        }
        catch (Exception e)
        {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            Global.log(TAG, "runFullHighlightingApply failed: " //$NON-NLS-1$
                + cause.getClass().getSimpleName() + " " + cause.getMessage()); //$NON-NLS-1$
        }
    }

    private record HighlightingRead(XtextResource resource, long stamp,
        List<AttributedPosition> added, List<AttributedPosition> removed) {}

    /**
     * Штатный {@code BslSemanticHighlightingCalculator} ничего не отдаёт, если
     * {@code modificationStamp} ресурса не изменился с прошлого расчёта. При
     * принудительном пересчёте без правки модуля реконсилер тогда снимает его
     * позиции (директивы, встроенные функции, запросы в строках, препроцессор) —
     * директивы окрашиваются как ключевые слова. Сбрасываем запомненную метку.
     */
    private static void resetDelegateStamp(HighlightingReconciler hr)
    {
        try
        {
            Field newCalcField = findField(HighlightingReconciler.class, "newCalculator"); //$NON-NLS-1$
            if (newCalcField == null)
                return;
            newCalcField.setAccessible(true);
            if (!(newCalcField.get(hr) instanceof DelegatingCalculator calculator) || calculator.delegate == null)
                return;
            Field stampField = findField(calculator.delegate.getClass(), "modificationStamp"); //$NON-NLS-1$
            if (stampField == null || stampField.getType() != long.class)
            {
                if (!stampFieldMissingLogged)
                {
                    stampFieldMissingLogged = true;
                    Global.log(TAG, "resetDelegateStamp: modificationStamp not found in " //$NON-NLS-1$
                        + calculator.delegate.getClass().getName());
                }
                return;
            }
            stampField.setAccessible(true);
            stampField.setLong(calculator.delegate, Long.MIN_VALUE);
        }
        catch (Exception e)
        {
            Global.log(TAG, "resetDelegateStamp failed: " + e.getClass().getSimpleName() //$NON-NLS-1$
                + " " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static volatile boolean stampFieldMissingLogged;

    private static void registerWindow(IWorkbenchWindow window)
    {
        window.getPartService().addPartListener(new PartAdapter());
        for (IWorkbenchPage page : window.getPages())
        {
            for (IEditorReference ref : page.getEditorReferences())
                inspectEditor(ref);
        }
    }

    private static void inspectEditor(IEditorReference ref)
    {
        try
        {
            IWorkbenchPart part = ref.getPart(false);
            if (part instanceof BslXtextEditor)
                patchEditor((BslXtextEditor)part);
            else if (part instanceof DtGranularEditor)
                patchGranularEditor((DtGranularEditor<?>)part);
        }
        catch (Exception e)
        {
            Global.log(TAG, "inspectEditor failed: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    /** Повторный apply при активации standalone-редактора (у форм есть pageChanged). */
    private static void refreshOnActivate(IWorkbenchPartReference ref)
    {
        try
        {
            IWorkbenchPart part = ref.getPart(false);
            if (part instanceof BslXtextEditor editor)
                patchEditor(editor);
            else if (part instanceof DtGranularEditor)
                patchGranularEditor((DtGranularEditor<?>)part);
        }
        catch (Exception e)
        {
            Global.log(TAG, "refreshOnActivate failed: " + e.getClass().getSimpleName() //$NON-NLS-1$
                + " " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static void patchGranularEditor(DtGranularEditor<?> editor)
    {
        try
        {
            patchFormPageIfBsl(editor.getActivePageInstance());

            if (!pageListeners.containsKey(editor))
            {
                IPageChangedListener listener = event -> patchFormPageIfBsl(event.getSelectedPage());
                editor.addPageChangedListener(listener);
                pageListeners.put(editor, listener);
            }
        }
        catch (Exception e)
        {
            Global.log(TAG, "patchGranular failed: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    private static void unregisterGranularEditor(DtGranularEditor<?> editor)
    {
        IPageChangedListener listener = pageListeners.remove(editor);
        if (listener != null)
            editor.removePageChangedListener(listener);
    }

    private static void patchFormPageIfBsl(Object page)
    {
        if (page instanceof DtGranularEditorXtextEditorPage)
        {
            DtGranularEditorXtextEditorPage<?> xtextPage = (DtGranularEditorXtextEditorPage<?>)page;
            IEditorPart embedded = xtextPage.getEmbeddedEditor();
            if (embedded instanceof BslXtextEditor)
                patchEditor((BslXtextEditor)embedded);
        }
    }

    private static void patchEditor(BslXtextEditor editor)
    {
        try
        {
            Object viewer = editor.getInternalSourceViewer();
            if (viewer == null)
                return;

            Object reconciler = findHighlightingReconciler(viewer);
            if (reconciler == null)
                return;

            boolean firstTimeWrap = wrapCalculator(reconciler);
            if (firstTimeWrap && !patchedReconcilers.contains(reconciler))
                patchedReconcilers.add(reconciler);
            if (viewer instanceof XtextSourceViewer sourceViewer && reconciler instanceof HighlightingReconciler hr)
                HighlightingDocumentListener.install(sourceViewer, hr);
            registerServerCallStyle(reconciler);
            applyHighlightingNow(reconciler);
        }
        catch (Exception e)
        {
            Global.log(TAG, "patchEditor failed: " + e.getClass().getSimpleName() + " " + e.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    /** #1042: после автодополнения изменения текста могут не сопровождаться modelChanged. */
    private static final class HighlightingDocumentListener implements IDocumentListener, ITextInputListener
    {
        private static final String KEY = "tormozit.highlightingDocumentListener"; //$NON-NLS-1$
        private final HighlightingReconciler reconciler;
        private IDocument document;

        private HighlightingDocumentListener(HighlightingReconciler reconciler)
        {
            this.reconciler = reconciler;
        }

        static void install(XtextSourceViewer viewer, HighlightingReconciler reconciler)
        {
            StyledText text = viewer.getTextWidget();
            if (text == null || text.isDisposed() || text.getData(KEY) != null)
                return;
            HighlightingDocumentListener listener = new HighlightingDocumentListener(reconciler);
            text.setData(KEY, listener);
            viewer.addTextInputListener(listener);
            listener.bind(viewer.getDocument());
            text.addDisposeListener(event -> {
                listener.bind(null);
                viewer.removeTextInputListener(listener);
            });
        }

        private void bind(IDocument next)
        {
            if (document != null)
                document.removeDocumentListener(this);
            document = next;
            if (document != null)
                document.addDocumentListener(this);
        }

        @Override
        public void documentAboutToBeChanged(DocumentEvent event)
        {
        }

        @Override
        public void documentChanged(DocumentEvent event)
        {
            if (ComfortSettings.isQueryLiteralHighlightingEnabled())
                applyHighlightingNow(reconciler);
        }

        @Override
        public void inputDocumentAboutToBeChanged(IDocument oldInput, IDocument newInput)
        {
            bind(null);
        }

        @Override
        public void inputDocumentChanged(IDocument oldInput, IDocument newInput)
        {
            bind(newInput);
        }
    }

    private static Object getAttributeProvider(Object reconciler)
    {
        try
        {
            Field field = findField(reconciler.getClass(), "attributeProvider"); //$NON-NLS-1$
            if (field == null)
                return null;
            field.setAccessible(true);
            return field.get(reconciler);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Регистрирует/обновляет стили серверных вызовов в attributeProvider реконсилера. */
    @SuppressWarnings("unchecked")
    private static void registerServerCallStyle(Object reconciler)
    {
        Object attributeProvider = getAttributeProvider(reconciler);
        if (attributeProvider == null)
            return;
        try
        {
            Field attrsField = findField(attributeProvider.getClass(), "attributes"); //$NON-NLS-1$
            if (attrsField == null)
                return;
            attrsField.setAccessible(true);
            Object mapObj = attrsField.get(attributeProvider);
            if (!(mapObj instanceof HashMap))
                return;
            HashMap<String, TextAttribute> attributes = (HashMap<String, TextAttribute>)mapObj;

            putServerCallStyle(attributes, BslServerCallHighlightingConfiguration.SERVER_CALL_ID,
                ComfortSettings.getServerCallHighlightingColor(),
                ComfortSettings.DEFAULT_SERVER_CALL_HIGHLIGHTING_COLOR);
            putServerCallStyle(attributes, BslServerCallHighlightingConfiguration.SERVER_CALL_CONTEXT_ID,
                ComfortSettings.getServerCallContextHighlightingColor(),
                ComfortSettings.DEFAULT_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR);
            putServerCallStyle(attributes, BslServerCallHighlightingConfiguration.IMPLICIT_VARIABLE_ID,
                ComfortSettings.getImplicitVariableHighlightingColor(),
                ComfortSettings.DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR);
            // статический стиль: без цвета — обычный текст, null-foreground сбрасывает ключевую окраску
            putTextAttribute(attributes,
                BslServerCallHighlightingConfiguration.KEYWORD_MEMBER_NAME_ID,
                new TextAttribute(null, null, org.eclipse.swt.SWT.NONE, null));
            if (attributeProvider instanceof TextAttributeProvider provider
                && reconciler instanceof HighlightingReconciler hr)
                registerQueryStyles(provider, attributes, resolveSourceViewer(hr));
        }
        catch (Exception e)
        {
            Global.log(TAG, "registerStyle failed: " + e.getMessage()); //$NON-NLS-1$
        }
    }

    /**
     * Стили запроса в литерале (issue #817): цвет и начертание — из стилей редактора
     * запроса ({@code Ql_*}, их отдаёт штатный {@code QlInBslTextAttributeProvider}),
     * фон — фон редактора, слегка смещённый к чёрному (светлая тема) или к белому (тёмная).
     * Промежутки между токенами — цветом строки BSL.
     */
    private static void registerQueryStyles(TextAttributeProvider provider, HashMap<String, TextAttribute> attributes,
        XtextSourceViewer viewer)
    {
        StyledText text = viewer == null ? null : viewer.getTextWidget();
        if (text == null || text.isDisposed())
            return;
        boolean dark = ThemeAwareColors.isDarkTheme();
        RGB editorBackground = text.getBackground().getRGB();
        Color background = new Color(text.getDisplay(), dark
            ? blend(editorBackground, new RGB(255, 255, 255), 0.08)
            : blend(editorBackground, new RGB(0, 0, 0), 0.04));
        Color defaultForeground = text.getForeground();
        QueryCurrentLine.install(viewer, text, background);

        TextAttribute stringAttribute = provider.getAttribute(QUERY_FALLBACK_BSL_IDS.get("Ql_Strings")); //$NON-NLS-1$
        putTextAttribute(attributes, BslServerCallHighlightingConfiguration.QUERY_TEXT_ID,
            withBackground(stringAttribute, null, defaultForeground, background));
        for (String qlId : BslServerCallHighlightingConfiguration.QUERY_TOKEN_QL_IDS)
        {
            TextAttribute fallback = provider.getAttribute(QUERY_FALLBACK_BSL_IDS.get(qlId));
            putTextAttribute(attributes, BslServerCallHighlightingConfiguration.queryTokenId(qlId),
                withBackground(provider.getAttribute(qlId), fallback, defaultForeground, background));
        }
    }

    /**
     * Стиль BSL на случай, когда стили редактора запроса ещё недоступны
     * ({@code QlTextAttributeProvider.INSTANCE} не создан до первого открытия редактора запроса).
     */
    private static final Map<String, String> QUERY_FALLBACK_BSL_IDS = Map.of(
        "Ql_Keywords", "BSL_Keywords", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Function", "Builtin function", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Parameters", "BSL_Pragmas", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Comment", "Comment", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Strings", "Strings", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Operators", "Operators", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Brackets", "Brackets", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_SplitterQuery", "Operators", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Numbers", "Numbers", //$NON-NLS-1$ //$NON-NLS-2$
        "Ql_Others", "Others"); //$NON-NLS-1$ //$NON-NLS-2$

    /** Цвет непустой: при {@code null} StyleRange взял бы цвет строки из лексической раскраски. */
    private static TextAttribute withBackground(TextAttribute attribute, TextAttribute fallback,
        Color defaultForeground, Color background)
    {
        TextAttribute source = attribute != null && attribute.getForeground() != null ? attribute : fallback;
        Color foreground = source != null && source.getForeground() != null ? source.getForeground() : defaultForeground;
        int style = source != null ? source.getStyle() : SWT.NONE;
        return new TextAttribute(foreground, background, style, source != null ? source.getFont() : null);
    }

    /**
     * Фон запроса задан в {@link StyleRange} и перекрывает подсветку текущей строки:
     * {@code CursorLinePainter} рисует её фоном строки ({@code LineBackground}), а фон
     * диапазона в SWT всегда сильнее. На строке каретки фон запроса заменяется цветом
     * текущей строки — при применении представления и при переходе каретки на другую строку.
     */
    private static final class QueryCurrentLine implements ITextPresentationListener, CaretListener
    {
        private static final String KEY = "tormozit.queryCurrentLine"; //$NON-NLS-1$
        private final XtextSourceViewer viewer;
        private final StyledText text;
        private Color queryBackground;
        private int widgetLine = -1;

        private QueryCurrentLine(XtextSourceViewer viewer, StyledText text)
        {
            this.viewer = viewer;
            this.text = text;
        }

        static void install(XtextSourceViewer viewer, StyledText text, Color queryBackground)
        {
            QueryCurrentLine instance;
            if (text.getData(KEY) instanceof QueryCurrentLine existing)
                instance = existing;
            else
            {
                QueryCurrentLine created = new QueryCurrentLine(viewer, text);
                text.setData(KEY, created);
                text.addCaretListener(created);
                text.addDisposeListener(event -> viewer.removeTextPresentationListener(created));
                instance = created;
            }
            instance.queryBackground = queryBackground;
            // Xtext может переустановить свой HighlightingPresenter при смене ввода — держим слушатель последним.
            viewer.removeTextPresentationListener(instance);
            viewer.addTextPresentationListener(instance);
            instance.widgetLine = text.getLineAtOffset(text.getCaretOffset());
        }

        /** Представление в координатах модели: строка каретки — по модельному офсету. */
        @Override
        public void applyTextPresentation(TextPresentation presentation)
        {
            Color lineColor = currentLineColor();
            IDocument document = viewer.getDocument();
            if (lineColor == null || queryBackground == null || document == null)
                return;
            IRegion line;
            try
            {
                line = document.getLineInformationOfOffset(viewer.getSelectedRange().x);
            }
            catch (BadLocationException e)
            {
                return;
            }
            List<StyleRange> replacements = new ArrayList<>();
            Iterator<StyleRange> ranges = presentation.getAllStyleRangeIterator();
            while (ranges.hasNext())
            {
                StyleRange range = ranges.next();
                StyleRange clipped = clip(range, line.getOffset(), line.getOffset() + line.getLength());
                if (clipped != null && queryBackground.equals(range.background))
                {
                    clipped.background = lineColor;
                    replacements.add(clipped);
                }
            }
            if (!replacements.isEmpty())
                presentation.replaceStyleRanges(replacements.toArray(new StyleRange[0]));
        }

        /** Событие виджета — координаты виджета. */
        @Override
        public void caretMoved(CaretEvent event)
        {
            int line = text.getLineAtOffset(event.caretOffset);
            if (line == widgetLine)
                return;
            Color lineColor = currentLineColor();
            if (lineColor != null && queryBackground != null)
            {
                recolor(widgetLine, lineColor, queryBackground);
                recolor(line, queryBackground, lineColor);
            }
            widgetLine = line;
        }

        private void recolor(int line, Color from, Color to)
        {
            int start = -1;
            int end = -1;
            try
            {
                if (line < 0 || line >= text.getLineCount())
                    return;
                start = text.getOffsetAtLine(line);
                end = start + text.getLine(line).length();
                if (end <= start)
                    return;
                StyleRange[] ranges = text.getStyleRanges(start, end - start);
                List<StyleRange> result = new ArrayList<>(ranges.length);
                boolean changed = false;
                for (StyleRange range : ranges)
                {
                    StyleRange clipped = clip(range, start, end);
                    if (clipped == null)
                        continue;
                    if (from.equals(clipped.background))
                    {
                        clipped.background = to;
                        changed = true;
                    }
                    result.add(clipped);
                }
                if (changed)
                    text.replaceStyleRanges(start, end - start, result.toArray(new StyleRange[0]));
            }
            catch (RuntimeException failure)
            {
                throw failure;
            }
        }

        private static StyleRange clip(StyleRange range, int start, int end)
        {
            int from = Math.max(range.start, start);
            int to = Math.min(range.start + range.length, end);
            if (to <= from)
                return null;
            StyleRange clipped = (StyleRange)range.clone();
            clipped.start = from;
            clipped.length = to - from;
            return clipped;
        }

        /** Цвет подсветки текущей строки редактора; {@code null}, если подсветка выключена. */
        private Color currentLineColor()
        {
            IPreferenceStore store = EditorsUI.getPreferenceStore();
            if (!store.getBoolean(AbstractDecoratedTextEditorPreferenceConstants.EDITOR_CURRENT_LINE))
                return null;
            return new Color(text.getDisplay(), PreferenceConverter.getColor(store,
                AbstractDecoratedTextEditorPreferenceConstants.EDITOR_CURRENT_LINE_COLOR));
        }
    }

    private static RGB blend(RGB base, RGB target, double ratio)
    {
        return new RGB(
            (int)Math.round(base.red + (target.red - base.red) * ratio),
            (int)Math.round(base.green + (target.green - base.green) * ratio),
            (int)Math.round(base.blue + (target.blue - base.blue) * ratio));
    }

    private static void putServerCallStyle(HashMap<String, TextAttribute> attributes, String id, String colorStr,
            String fallback)
    {
        TextAttribute attr = createServerCallTextAttribute(colorStr, fallback);
        if (attr == null)
            return;
        putTextAttribute(attributes, id, attr);
    }

    /** Кладёт стиль и сбрасывает кэш merged-стилей с этим id. */
    private static void putTextAttribute(HashMap<String, TextAttribute> attributes, String id, TextAttribute attr)
    {
        attributes.put(id, attr);

        // TextAttributeProvider кэширует merged-стили под ключом "$$$Merged:...$$$";
        // сбрасываем записи с этим id, чтобы цвет из настроек применился заново.
        Iterator<String> keys = attributes.keySet().iterator();
        while (keys.hasNext())
        {
            String key = keys.next();
            if (key.startsWith("$$$Merged:") && key.contains(id)) //$NON-NLS-1$
                keys.remove();
        }
    }

    /** Только цвет, без жирного/курсива. */
    private static TextAttribute createServerCallTextAttribute(String colorStr, String fallback)
    {
        try
        {
            RGB light = ComfortSettings.parseRgb(colorStr, fallback);
            RGB effective = ThemeAwareColors.toEffectiveRgb(light);
            Color foreground = new Color(Display.getCurrent(), effective);
            return new TextAttribute(foreground, null, org.eclipse.swt.SWT.NONE, null);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static Object findHighlightingReconciler(Object viewer)
    {
        try
        {
            Field fTextInputListeners = findField(viewer.getClass(), "fTextInputListeners"); //$NON-NLS-1$
            if (fTextInputListeners == null)
                return null;
            fTextInputListeners.setAccessible(true);
            Object listenersObj = fTextInputListeners.get(viewer);
            if (listenersObj == null)
                return null;

            Class<?> reconcilerClass = loadClass(
                "org.eclipse.xtext.ui.editor.syntaxcoloring.HighlightingReconciler"); //$NON-NLS-1$
            if (reconcilerClass == null)
                return null;

            if (listenersObj instanceof List)
            {
                for (Object listener : (List<?>)listenersObj)
                {
                    if (reconcilerClass.isInstance(listener))
                        return listener;
                }
            }
        }
        catch (Exception ignored)
        {
        }

        return null;
    }

    private static boolean wrapCalculator(Object reconciler)
    {
        try
        {
            Field newCalcField = findField(reconciler.getClass(), "newCalculator"); //$NON-NLS-1$
            if (newCalcField == null)
                return false;
            newCalcField.setAccessible(true);

            Object original = newCalcField.get(reconciler);
            if (original instanceof DelegatingCalculator)
                return false;

            newCalcField.set(reconciler, new DelegatingCalculator(original));
            return true;
        }
        catch (Exception e)
        {
            Global.log(TAG, "wrapCalculator failed: " + e.getMessage()); //$NON-NLS-1$
            return false;
        }
    }

    private static Field findField(Class<?> clazz, String name)
    {
        Class<?> c = clazz;
        while (c != null)
        {
            try
            {
                return c.getDeclaredField(name);
            }
            catch (NoSuchFieldException e)
            {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> clazz, String name, Class<?>... paramTypes)
    {
        Class<?> c = clazz;
        while (c != null)
        {
            try
            {
                return c.getDeclaredMethod(name, paramTypes);
            }
            catch (NoSuchMethodException e)
            {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static Class<?> loadClass(String name)
    {
        try
        {
            return Class.forName(name);
        }
        catch (ClassNotFoundException e)
        {
            return null;
        }
    }

    static final class DelegatingCalculator implements ISemanticHighlightingCalculator
    {
        private final Object delegate;

        DelegatingCalculator(Object delegate)
        {
            this.delegate = delegate;
        }

        @Override
        public void provideHighlightingFor(XtextResource resource,
            IHighlightedPositionAcceptor acceptor, CancelIndicator cancelIndicator)
        {
            if (delegate instanceof ISemanticHighlightingCalculator calculator)
                calculator.provideHighlightingFor(resource, acceptor, cancelIndicator);
            new BslEditorHighlighting(delegate).provideHighlightingFor(resource, acceptor, cancelIndicator);
        }
    }

    private static final class PartAdapter implements IPartListener2
    {
        @Override
        public void partOpened(IWorkbenchPartReference ref)
        {
            if (ref instanceof IEditorReference)
                inspectEditor((IEditorReference)ref);
        }

        @Override
        public void partClosed(IWorkbenchPartReference ref)
        {
            IWorkbenchPart part = ref.getPart(false);
            if (part instanceof DtGranularEditor)
                unregisterGranularEditor((DtGranularEditor<?>)part);
        }

        @Override
        public void partActivated(IWorkbenchPartReference ref)
        {
            refreshOnActivate(ref);
        }

        @Override
        public void partBroughtToTop(IWorkbenchPartReference ref)
        {
            refreshOnActivate(ref);
        }

        @Override public void partDeactivated(IWorkbenchPartReference ref) {}
        @Override public void partHidden(IWorkbenchPartReference ref) {}
        @Override public void partInputChanged(IWorkbenchPartReference ref) {}
        @Override public void partVisible(IWorkbenchPartReference ref) {}
    }

    private static final class WindowAdapter implements org.eclipse.ui.IWindowListener
    {
        @Override public void windowActivated(IWorkbenchWindow window) {}
        @Override public void windowDeactivated(IWorkbenchWindow window) {}

        @Override
        public void windowOpened(IWorkbenchWindow window)
        {
            registerWindow(window);
        }

        @Override
        public void windowClosed(IWorkbenchWindow window) {}
    }
}
