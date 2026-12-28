package tormozit;

import java.io.StringReader;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.WeakHashMap;

import org.osgi.framework.Bundle;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.dialogs.IPageChangedListener;
import org.eclipse.jface.dialogs.PageChangedEvent;
import org.eclipse.jface.internal.text.InformationControlReplacer;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.AbstractInformationControlManager;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IInformationControl;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.IInformationControlExtension2;
import org.eclipse.jface.text.IInformationControlExtension3;
import org.eclipse.jface.text.IInformationControlExtension5;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.ITextHoverExtension;
import org.eclipse.jface.text.ITextHoverExtension2;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jdt.ui.PreferenceConstants;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.contentassist.CompletionProposal;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.jface.text.quickassist.IQuickAssistInvocationContext;
import org.eclipse.jface.text.quickassist.IQuickAssistAssistant;
import org.eclipse.jface.text.quickassist.IQuickAssistProcessor;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.ISourceViewerExtension3;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.text.edits.TextEdit;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.editors.text.EditorsUI;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.eclipse.ui.texteditor.AnnotationPreference;
import org.eclipse.ui.texteditor.MarkerAnnotation;
import org.eclipse.ui.texteditor.spelling.SpellingAnnotation;
import org.eclipse.ui.texteditor.spelling.SpellingProblem;
import org.eclipse.ui.texteditor.spelling.SpellingService;
import org.eclipse.xtext.AbstractRule;
import org.eclipse.xtext.CrossReference;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.GrammarUtil;
import org.eclipse.xtext.Keyword;
import org.eclipse.xtext.RuleCall;
import org.eclipse.xtext.diagnostics.Diagnostic;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.XtextEditor;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.ui.editor.hover.IEObjectHover;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.IXtextModelListener;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;
import org.eclipse.xtext.ui.refactoring.ui.IRenameContextFactory;
import org.eclipse.xtext.ui.refactoring.ui.IRenameElementContext;
import org.eclipse.xtext.ui.refactoring.ui.IRenameSupport;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.bm.index.emf.IBmEmfIndexManager;
import com._1c.g5.v8.dt.bm.index.emf.IBmEmfIndexProvider;
import com._1c.g5.v8.dt.bsl.linking.BslLinkingDiagnosticErrorCodes;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefProperty;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.GotoStatement;
import com._1c.g5.v8.dt.bsl.model.ImplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Label;
import com._1c.g5.v8.dt.bsl.model.LabeledStatement;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdtype.MdManagerType;
import com._1c.g5.v8.dt.metadata.mdtype.MdObjectType;
import com._1c.g5.v8.dt.metadata.mdtype.MdRecordSetType;
import com._1c.g5.v8.dt.metadata.mdtype.MdValueManagerType;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.ui.quickfix.AbstractExternalQuickfixProvider;
import com._1c.g5.v8.dt.bsl.ui.hover.BslDispatchingEObjectTextHover;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorXtextEditorPage;
import com._1c.g5.v8.dt.mcore.ContextsItem;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Event;
import com._1c.g5.v8.dt.mcore.Method;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.Version;

import tormozit.early.BslSyntaxErrors;

/**
 * Орфография Hunspell в редакторе модуля BSL: видимый диапазон, non-keyword листья
 * node model, camelCase-сегменты, {@link SpellingAnnotation}. Платформенные методы/
 * свойства/события/типы 1С не проверяем. Исправление в идентификаторе — через
 * Refactor/Rename всего имени (все обращения). Только при
 * {@link SpellCheckHook#isComfortPlatformSpellingActive()}.
 */
public final class BslModuleSpellCheckHook implements IStartup
{
    private static final String JOB_NAME = "Комфорт: орфография модуля"; //$NON-NLS-1$
    private static final String SUGGEST_JOB_NAME = "Комфорт: варианты орфографии"; //$NON-NLS-1$
    private static final int DEBOUNCE_MS = 600;
    private static final int SUGGEST_MAX = 12;
    private static final int SUGGEST_UI_THROTTLE_MS = 300;
    private static final String LOADING_MARKER = "..."; //$NON-NLS-1$
    /** Повторы ожидания viewer/document через asyncExec (restore при старте EDT). */
    private static final int MAX_ATTACH_ATTEMPTS = 100;
    /** Выше вариантов; Xtext {@code sortQuickfixes} иначе сортирует по алфавиту. */
    private static final int PRIORITY_ADD_TO_DICTIONARY = 1000;
    private static final int PRIORITY_SUGGESTION = 100;
    private static final int PRIORITY_LOADING = 1;

    private static final Map<BslXtextEditor, EditorSession> SESSIONS = new WeakHashMap<>();
    /** Granular-редакторы, на которые уже повешен {@link IPageChangedListener}. */
    private static final Set<DtGranularEditor<?>> HOOKED_GRANULAR =
        Collections.newSetFromMap(new WeakHashMap<>());
    private static final String ANNOTATION_HOVER_WRAP_KEY = "tormozit.comfort.annotationHoverWrapped"; //$NON-NLS-1$
    /** Состояние навигации маркеров в sticky annotation hover. */
    private static volatile AnnotationHoverNavState annotationHoverNav;
    /**
     * Кэш proposals ошибки валидации (без орфографии) по viewer.
     * Иначе после визита на страницу spelling {@code fillToolBar} затирает их пустым массивом.
     */
    private static final WeakHashMap<ISourceViewer, ICompletionProposal[]> NON_SPELL_PROPOSALS =
        new WeakHashMap<>();
    private static final Map<Object, java.lang.ref.WeakReference<Annotation>> HOVER_FIX_REQUESTS = new WeakHashMap<>();
    /** Активные сессии подсказок по слову (lowercase). */
    private static final ConcurrentHashMap<String, SuggestSession> SUGGEST_SESSIONS =
        new ConcurrentHashMap<>();
    /** EClass провайдеров IEObjectProvider (см. platform_v8.*.jar plugin.xml). */
    private static final EClass[] PLATFORM_CATALOG_CLASSES = {
        McorePackage.Literals.METHOD,
        McorePackage.Literals.PROPERTY,
        McorePackage.Literals.TYPE_ITEM
    };
    /** Кэш имён платформенного API (en+ru) из IEObjectProvider, в нижнем регистре. */
    private static volatile Set<String> PLATFORM_API_NAMES;
    /** Исходное написание каталога для исправлений; публикуется перед PLATFORM_API_NAMES. */
    private static Set<String> platformApiDeclaredNames = Set.of();

    @Override
    public void earlyStartup()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() ->
        {
            installWorkbenchHooks();
            installPreferenceListener();
            installHoverCopyExecutionListener();
        });
    }

    private static void installPreferenceListener()
    {
        IPropertyChangeListener listener = event ->
        {
            String prop = event.getProperty();
            if (prop == null)
                return;
            if (SpellingService.PREFERENCE_SPELLING_ENABLED.equals(prop)
                || SpellingService.PREFERENCE_SPELLING_ENGINE.equals(prop)
                || PreferenceConstants.SPELLING_LOCALE.equals(prop)
                || ComfortSettings.PREF_SPELLING_CHECK_IDENTIFIERS_VISIBLE.equals(prop)
                || ComfortSettings.PREF_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS.equals(prop)
                || isSpellingIgnorePreference(prop))
            {
                Display.getDefault().asyncExec(BslModuleSpellCheckHook::onSpellingPrefsChanged);
            }
        };
        EditorsUI.getPreferenceStore().addPropertyChangeListener(listener);
        PreferenceConstants.getPreferenceStore().addPropertyChangeListener(listener);
        ComfortSettings.getInstance().getPreferenceStore().addPropertyChangeListener(listener);
        ContentAssistSettings cas = ContentAssistSettings.getInstance();
        if (cas != null)
            cas.getPreferenceStore().addPropertyChangeListener(listener);
    }

    private static boolean isSpellingIgnorePreference(String prop)
    {
        return PreferenceConstants.SPELLING_IGNORE_DIGITS.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_MIXED.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_SENTENCE.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_UPPER.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_URLS.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_SINGLE_LETTERS.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_NON_LETTERS.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_JAVA_STRINGS.equals(prop)
            || PreferenceConstants.SPELLING_IGNORE_AMPERSAND_IN_PROPERTIES.equals(prop);
    }

    private static volatile boolean hoverCopyListenerInstalled;

    /**
     * Ctrl+C над ховером кода (annotation/quick-fix hover, {@code BrowserInformationControl})
     * не долетает как {@code SWT.KeyDown} — тот же архитектурный потолок, что и для
     * {@code KeyBindingToastHook}/Ctrl+Shift+F и {@code PreferenceSearchFilterAugmenter.wireTreeCopy}:
     * нативный Win32-акселератор съедает букву раньше SWT. Перехват — через
     * {@code ICommandService.addExecutionListener} на {@code org.eclipse.ui.edit.copy}.
     */
    private static void installHoverCopyExecutionListener()
    {
        if (hoverCopyListenerInstalled || PlatformUI.getWorkbench() == null)
            return;
        ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commandService == null)
            return;
        commandService.addExecutionListener(new IExecutionListener()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event)
            {
                // Намеренно пусто — писать в буфер здесь нельзя, штатный обработчик edit.copy
                // (если он есть в этом контексте) выполнится следом и перезапишет буфер обратно,
                // см. CopyCommandSupport.
            }

            @Override
            public void postExecuteSuccess(String commandId, Object returnValue)
            {
                handlePossibleHoverCopy(commandId);
            }

            @Override
            public void notHandled(String commandId, NotHandledException exception)
            {
                handlePossibleHoverCopy(commandId);
            }

            @Override
            public void postExecuteFailure(String commandId, ExecutionException exception)
            {
                handlePossibleHoverCopy(commandId);
            }
        });
        hoverCopyListenerInstalled = true;
    }

    private static void handlePossibleHoverCopy(String commandId)
    {
        if (!"org.eclipse.ui.edit.copy".equals(commandId)) //$NON-NLS-1$
            return;
        Display display = Display.getCurrent();
        if (display == null)
            return;
        Control focus = display.getFocusControl();
        if (focus == null)
            return;
        Shell hoverShell = findActiveHoverShellContaining(focus);
        if (hoverShell == null)
            return;
        String text = extractHoverCopyText(focus);
        if (text == null || text.isBlank())
            return;
        Clipboard clipboard = new Clipboard(display);
        try
        {
            clipboard.setContents(new Object[] { text }, new Transfer[] { TextTransfer.getInstance() });
        }
        finally
        {
            clipboard.dispose();
        }
    }

    /** Фокус — внутри shell'а сейчас видимого ховера одного из открытых BSL-редакторов. */
    private static Shell findActiveHoverShellContaining(Control focus)
    {
        for (EditorSession session : SESSIONS.values())
        {
            if (session == null || session.viewer == null)
                continue;
            HoverControlRef ref = findVisibleHoverControlRef(session.viewer);
            if (ref == null)
                continue;
            Shell shell = infoControlShell(ref.control);
            if (shell == null || shell.isDisposed())
                continue;
            if (isDescendantOrSelf(focus, shell))
                return shell;
        }
        return null;
    }

    private static boolean isDescendantOrSelf(Control control, Shell shell)
    {
        for (Control c = control; c != null; c = c.getParent())
        {
            if (c == shell)
                return true;
        }
        return false;
    }

    /** Выделение в ховере, иначе весь его текст ({@code Browser} — HTML, {@code StyledText} — как есть). */
    private static String extractHoverCopyText(Control focus)
    {
        Shell shell = focus.getShell();
        Browser browser = findDescendant(shell, Browser.class);
        if (browser != null)
        {
            Object selection = browser.evaluate(
                "return window.getSelection() ? window.getSelection().toString() : '';"); //$NON-NLS-1$
            if (selection instanceof String s && !s.isBlank())
                return s;
            Object full = browser.evaluate(
                "return document.body ? (document.body.innerText || document.body.textContent || '') : '';"); //$NON-NLS-1$
            return full instanceof String s ? s : null;
        }
        StyledText styled = focus instanceof StyledText st ? st : findDescendant(shell, StyledText.class);
        if (styled != null)
        {
            String selection = styled.getSelectionText();
            if (selection != null && !selection.isBlank())
                return selection;
            return styled.getText();
        }
        return null;
    }

    private static <T extends Control> T findDescendant(Control root, Class<T> type)
    {
        if (root == null)
            return null;
        if (type.isInstance(root))
            return type.cast(root);
        if (root instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
            {
                T found = findDescendant(child, type);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static void onSpellingPrefsChanged()
    {
        if (!SpellCheckHook.isComfortPlatformSpellingActive())
        {
            for (EditorSession session : new ArrayList<>(SESSIONS.values()))
                clearAnnotations(session);
            return;
        }
        for (EditorSession session : new ArrayList<>(SESSIONS.values()))
            session.schedule(0);
    }

    private static void installWorkbenchHooks()
    {
        IWorkbenchWindow[] windows = PlatformUI.getWorkbench().getWorkbenchWindows();
        for (IWorkbenchWindow window : windows)
            hookWindow(window);
        PlatformUI.getWorkbench().addWindowListener(new IWindowListener()
        {
            @Override public void windowOpened(IWorkbenchWindow w) { hookWindow(w); }
            @Override public void windowActivated(IWorkbenchWindow w) {}
            @Override public void windowDeactivated(IWorkbenchWindow w) {}
            @Override public void windowClosed(IWorkbenchWindow w) {}
        });
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null)
            return;
        for (IWorkbenchPage page : window.getPages())
        {
            if (page == null)
                continue;
            // Активный редактор при старте часто уже материализован; ref.getEditor(false)
            // для него всё равно может вернуть null из-за гонки с restore — берём напрямую.
            IEditorPart active = page.getActiveEditor();
            if (active != null)
                tryAttach(active);
            for (IEditorReference ref : page.getEditorReferences())
            {
                IEditorPart ed = ref.getEditor(false);
                if (ed != null && ed != active)
                    tryAttach(ed);
            }
        }
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref)    { tryAttachFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref) { tryAttachFromRef(ref); }
            @Override public void partVisible(IWorkbenchPartReference ref)   { tryAttachFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference ref) { tryAttachFromRef(ref); }
            @Override public void partInputChanged(IWorkbenchPartReference ref) { tryAttachFromRef(ref); }
            @Override public void partClosed(IWorkbenchPartReference ref)
            {
                IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
                detachPart(part);
            }
            @Override public void partDeactivated(IWorkbenchPartReference ref) {}
            @Override public void partHidden(IWorkbenchPartReference ref) {}

            private void tryAttachFromRef(IWorkbenchPartReference ref)
            {
                if (!(ref instanceof IEditorReference))
                    return;
                tryAttach(((IEditorReference) ref).getEditor(false));
            }
        });
    }

    private static void tryAttach(IWorkbenchPart part)
    {
        if (part instanceof BslXtextEditor bsl)
        {
            scheduleAttachEditor(bsl);
            return;
        }
        if (part instanceof DtGranularEditor<?> granular)
            hookGranularEditor(granular);
    }

    private static void hookGranularEditor(DtGranularEditor<?> granular)
    {
        hookGranularActivePage(granular);
        if (!HOOKED_GRANULAR.add(granular))
            return;
        granular.addPageChangedListener(new IPageChangedListener()
        {
            @Override
            public void pageChanged(PageChangedEvent event)
            {
                Object selectedPage = event.getSelectedPage();
                if (!(selectedPage instanceof DtGranularEditorXtextEditorPage<?> xtextPage))
                    return;
                IEditorPart embedded = xtextPage.getEmbeddedEditor();
                if (embedded instanceof BslXtextEditor bsl)
                    scheduleAttachEditor(bsl);
            }
        });
    }

    private static void hookGranularActivePage(DtGranularEditor<?> granular)
    {
        Object page = granular.getActivePageInstance();
        if (!(page instanceof DtGranularEditorXtextEditorPage<?> xtextPage))
            return;
        IEditorPart embedded = xtextPage.getEmbeddedEditor();
        if (embedded instanceof BslXtextEditor bsl)
            scheduleAttachEditor(bsl);
    }

    private static void detachPart(IWorkbenchPart part)
    {
        if (part instanceof BslXtextEditor bsl)
        {
            detachEditor(bsl);
            return;
        }
        if (part instanceof DtGranularEditor<?> granular)
        {
            HOOKED_GRANULAR.remove(granular);
            Object page = granular.getActivePageInstance();
            if (page instanceof DtGranularEditorXtextEditorPage<?> xtextPage)
            {
                IEditorPart embedded = xtextPage.getEmbeddedEditor();
                if (embedded instanceof BslXtextEditor bsl)
                    detachEditor(bsl);
            }
        }
    }

    private static void scheduleAttachEditor(BslXtextEditor editor)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> attachEditor(editor, 0));
    }

    private static void attachEditor(BslXtextEditor editor, int attempt)
    {
        if (editor == null || editor.getSite() == null)
            return;
        ISourceViewer viewer = editor.getInternalSourceViewer();
        IDocument document = viewer != null ? viewer.getDocument() : null;
        if (viewer == null || document == null)
        {
            if (attempt >= MAX_ATTACH_ATTEMPTS)
            {
                return;
            }
            if (attempt == 0 || attempt % 10 == 0)
            {
            }
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> attachEditor(editor, attempt + 1));
            return;
        }
        wrapAnnotationHover(viewer);
        if (viewer instanceof ISourceViewerExtension3 extension)
        {
            IQuickAssistAssistant assistant = extension.getQuickAssistAssistant();
            if (assistant != null && !(assistant.getQuickAssistProcessor() instanceof QueryResultQuickAssistProcessor))
                assistant.setQuickAssistProcessor(new QueryResultQuickAssistProcessor(assistant, assistant.getQuickAssistProcessor()));
        }
        if (SESSIONS.containsKey(editor))
        {
            EditorSession existing = SESSIONS.get(editor);
            if (existing != null && SpellCheckHook.isComfortPlatformSpellingActive())
                existing.schedule(0);
            if (attempt > 0)
            {
            }
            return;
        }
        EditorSession session = new EditorSession(editor, viewer);
        SESSIONS.put(editor, session);
        session.install();
        if (SpellCheckHook.isComfortPlatformSpellingActive())
        {
            session.schedule(0);
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
            {
                display.timerExec(500, () -> wrapAnnotationHover(viewer));
                display.timerExec(1500, () ->
                {
                    wrapAnnotationHover(viewer);
                    EditorSession later = SESSIONS.get(editor);
                    if (later != null)
                        later.schedule(0);
                });
            }
        }
    }

    private static void detachEditor(BslXtextEditor editor)
    {
        EditorSession session = SESSIONS.remove(editor);
        if (session != null)
            session.dispose();
    }

    private static void clearAnnotations(EditorSession session)
    {
        if (session == null)
            return;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(session::removeComfortAnnotations);
    }

    private static final class EditorSession
    {
        final BslXtextEditor editor;
        final ISourceViewer viewer;
        final IDocumentListener documentListener;
        final org.eclipse.jface.text.IViewportListener viewportListener;
        /**
         * Проверка запускается, когда EDT сама пересобрала модель: раньше её результат
         * недостоверен, а запуск по таймеру либо ждал разбора, либо сам его вызывал.
         */
        final IXtextModelListener modelListener;
        Job job;
        volatile int scheduleGeneration;

        EditorSession(BslXtextEditor editor, ISourceViewer viewer)
        {
            this.editor = editor;
            this.viewer = viewer;
            this.documentListener = new IDocumentListener()
            {
                @Override public void documentAboutToBeChanged(DocumentEvent event) {}
                @Override public void documentChanged(DocumentEvent event) { hideUntilModelReconciled(); }
            };
            this.viewportListener = verticalOffset -> schedule(DEBOUNCE_MS);
            this.modelListener = resource -> onModelReconciled();
        }

        void install()
        {
            IDocument doc = viewer.getDocument();
            if (doc != null)
                doc.addDocumentListener(documentListener);
            if (doc instanceof IXtextDocument xdoc)
                xdoc.addModelListener(modelListener);
            viewer.addViewportListener(viewportListener);
        }

        /**
         * Правка текста: подчёркивания устарели — снимаем сразу, а заново проверяем только
         * по пересборке модели ({@link #onModelReconciled}). Только UI.
         */
        private void hideUntilModelReconciled()
        {
            ++scheduleGeneration;
            cancelJob();
            removeComfortAnnotations();
        }

        /** Из потока разбора EDT: модель пересобрана — проверить заново (с UI, без ожидания). */
        private void onModelReconciled()
        {
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> schedule(0));
        }

        void dispose()
        {
            cancelJob();
            try
            {
                IDocument doc = viewer.getDocument();
                if (doc != null)
                    doc.removeDocumentListener(documentListener);
                if (doc instanceof IXtextDocument xdoc)
                    xdoc.removeModelListener(modelListener);
            }
            catch (Exception ignored)
            {
            }
            try
            {
                viewer.removeViewportListener(viewportListener);
            }
            catch (Exception ignored)
            {
            }
            removeComfortAnnotations();
        }

        void schedule(int delayMs)
        {
            if (!SpellCheckHook.isComfortPlatformSpellingActive())
            {
                cancelJob();
                removeComfortAnnotations();
                return;
            }
            final int gen = ++scheduleGeneration;
            cancelJob();
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(Math.max(0, delayMs), () ->
            {
                if (gen != scheduleGeneration)
                    return;
                startJob(gen);
            });
        }

        private void cancelJob()
        {
            if (job != null)
                job.cancel();
            job = null;
        }

        private void startJob(int gen)
        {
            if (!SpellCheckHook.isComfortPlatformSpellingActive())
                return;
            IDocument document = viewer.getDocument();
            if (!(document instanceof IXtextDocument xdoc))
                return;

            final int visOffset;
            final int visLength;
            try
            {
                int top = Math.max(0, viewer.getTopIndex());
                int bottom = viewer.getBottomIndex();
                int lines = document.getNumberOfLines();
                if (lines <= 0)
                    return;
                if (bottom < top)
                    bottom = top;
                if (bottom >= lines)
                    bottom = lines - 1;
                visOffset = document.getLineOffset(top);
                int endLineOffset = document.getLineOffset(bottom);
                int endLineLength = document.getLineLength(bottom);
                visLength = Math.max(0, endLineOffset + endLineLength - visOffset);
            }
            catch (Exception e)
            {
                return;
            }
            if (visLength <= 0)
                return;

            final int visEnd = visOffset + visLength;
            // Резолвим проект здесь, на UI-потоке (timerExec) — Job ниже выполняется на
            // фоновом потоке, где PlatformUI.getWorkbench().getActiveWorkbenchWindow()
            // возвращает null, и проектный словарь орфографии молча выпадает из проверки.
            final IProject checkProject = Global.getActiveProject(editor, false);
            Job checkJob = new Job(JOB_NAME)
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    if (monitor.isCanceled() || gen != scheduleGeneration)
                        return Status.CANCEL_STATUS;
                    // Второстепенная работа: разбор модуля не запускает (xdoc.readOnly вызывал
                    // полный разбор с разрешением всех ссылок, и подсказки ждали его — замер
                    // 15.10.2026 09:41) и уступает расчёту подсказок. Модель отстала — ждём
                    // штатного разбора EDT и пробуем позже.
                    if (!ContentAssistSessionReloader.isModelCurrent(xdoc))
                        return rescheduleLater();
                    List<ModuleProblem> problems;
                    Boolean held = ContentAssistSessionReloader.beginLowPriorityHold(xdoc, monitor,
                        () -> monitor.isCanceled() || gen != scheduleGeneration);
                    if (held == null)
                        return Status.CANCEL_STATUS;
                    ComfortSpellingEngine.setCheckProjectOverride(checkProject);
                    try
                    {
                        if (!ContentAssistSessionReloader.isModelCurrent(xdoc))
                            return rescheduleLater();
                        boolean checkIdents = ComfortSettings.isSpellingCheckIdentifiersVisible();
                        problems = ContentAssistSessionReloader.readOnlyPeekAst(xdoc,
                            new CollectProblems(visOffset, visEnd, checkIdents, monitor));
                    }
                    catch (Exception e)
                    {
                        return Status.CANCEL_STATUS;
                    }
                    finally
                    {
                        ComfortSpellingEngine.setCheckProjectOverride(null);
                        if (held.booleanValue())
                            ContentAssistSessionReloader.endLowPriorityHold(monitor);
                    }
                    // Прервана расчётом подсказок — не публикуем неполный список, повторим.
                    if (monitor.isCanceled() && gen == scheduleGeneration)
                        return rescheduleLater();
                    if (monitor.isCanceled() || gen != scheduleGeneration)
                        return Status.CANCEL_STATUS;
                    final List<ModuleProblem> toApply = problems != null ? problems : List.of();
                    Display.getDefault().asyncExec(() ->
                    {
                        if (gen != scheduleGeneration)
                            return;
                        // Замена аннотаций закрывает/чистит annotation hover — отложим
                        if (findVisibleHoverControl(viewer) != null)
                        {
                            schedule(Math.max(DEBOUNCE_MS, SUGGEST_UI_THROTTLE_MS * 2));
                            return;
                        }
                        applyAnnotations(toApply);
                    });
                    return Status.OK_STATUS;
                }

                private IStatus rescheduleLater()
                {
                    Display display = Display.getDefault();
                    if (display != null && !display.isDisposed())
                        display.asyncExec(() ->
                        {
                            if (gen == scheduleGeneration)
                                schedule(DEBOUNCE_MS);
                        });
                    return Status.CANCEL_STATUS;
                }
            };
            checkJob.setSystem(true);
            checkJob.setPriority(Job.DECORATE);
            this.job = checkJob;
            checkJob.schedule();
        }

        void removeComfortAnnotations()
        {
            IAnnotationModel model = viewer.getAnnotationModel();
            if (model == null)
                return;
            List<Annotation> toRemove = collectComfortAnnotations(model);
            if (toRemove.isEmpty())
                return;
            replaceComfortAnnotations(model, toRemove, Map.of());
        }

        void applyAnnotations(List<ModuleProblem> problems)
        {
            IAnnotationModel model = viewer.getAnnotationModel();
            if (model == null)
                return;
            List<Annotation> existing = collectComfortAnnotations(model);
            List<ModuleProblem> toApply = problems != null ? problems : List.of();
            if (sameComfortProblems(existing, toApply, model))
                return;
            final int hoverOffset = peekVisibleHoverOffset(viewer);
            final String hoverWord = peekVisibleHoverWord(viewer);
            Map<Annotation, Position> batch = new java.util.LinkedHashMap<>();
            ModuleProblem hoverMatch = null;
            for (ModuleProblem p : toApply)
            {
                SpellingAnnotation ann = new SpellingAnnotation(p);
                Position pos = new Position(p.getOffset(), p.getLength());
                p.attachPresentation(ann, pos, viewer, editor);
                batch.put(ann, pos);
                if (hoverMatch == null && matchesHover(p, hoverOffset, hoverWord))
                    hoverMatch = p;
            }
            replaceComfortAnnotations(model, existing, batch);
            if (hoverMatch != null)
                restoreHoverProposals(hoverMatch);
        }

        private static List<Annotation> collectComfortAnnotations(IAnnotationModel model)
        {
            List<Annotation> found = new ArrayList<>();
            Iterator<?> it = model.getAnnotationIterator();
            while (it.hasNext())
            {
                Object next = it.next();
                if (next instanceof SpellingAnnotation sa
                    && sa.getSpellingProblem() instanceof ModuleProblem)
                    found.add(sa);
            }
            return found;
        }

        private static boolean sameComfortProblems(List<Annotation> existing, List<ModuleProblem> problems,
            IAnnotationModel model)
        {
            if (existing.size() != problems.size())
                return false;
            List<String> have = new ArrayList<>(existing.size());
            for (Annotation annotation : existing)
            {
                Position position = model.getPosition(annotation);
                String word = ""; //$NON-NLS-1$
                if (annotation instanceof SpellingAnnotation sa
                    && sa.getSpellingProblem() instanceof ModuleProblem mp)
                    word = mp.word != null ? mp.word : ""; //$NON-NLS-1$
                have.add((position == null ? -1 : position.offset) + ":" //$NON-NLS-1$
                    + (position == null ? -1 : position.length) + ":" + word); //$NON-NLS-1$
            }
            List<String> want = new ArrayList<>(problems.size());
            for (ModuleProblem problem : problems)
                want.add(problem.getOffset() + ":" + problem.getLength() + ":" //$NON-NLS-1$ //$NON-NLS-2$
                    + (problem.word != null ? problem.word : "")); //$NON-NLS-1$
            Collections.sort(have);
            Collections.sort(want);
            return have.equals(want);
        }

        private static void replaceComfortAnnotations(IAnnotationModel model, List<Annotation> remove,
            Map<Annotation, Position> add)
        {
            if (remove.isEmpty() && add.isEmpty())
                return;
            if (model instanceof IAnnotationModelExtension ext)
            {
                Annotation[] arr = remove.toArray(new Annotation[0]);
                ext.replaceAnnotations(arr, add);
            }
            else
            {
                for (Annotation annotation : remove)
                    model.removeAnnotation(annotation);
                add.forEach(model::addAnnotation);
            }
        }
    }

    private static boolean matchesHover(ModuleProblem p, int hoverOffset, String hoverWord)
    {
        if (p == null)
            return false;
        if (hoverWord != null && hoverWord.equals(p.word))
            return true;
        if (hoverOffset < 0)
            return false;
        if (p.getOffset() <= hoverOffset && hoverOffset < p.getOffset() + p.getLength())
            return true;
        return p.leafOffset <= hoverOffset && hoverOffset < p.leafOffset + p.leafLength;
    }

    private static void restoreHoverProposals(ModuleProblem problem)
    {
        if (problem == null)
            return;
        List<String> cached = ComfortSpellingEngine.peekSuggestCache(problem.word, SUGGEST_MAX);
        if (cached == null || cached.isEmpty())
            cached = problem.lastGoodSuggestions;
        if (cached == null || cached.isEmpty())
        {
            return;
        }
        final List<String> snap = List.copyOf(cached);
        problem.rememberSuggestions(snap);
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() ->
        {
            problem.refreshHoverIfOpen(snap, false);
        });
    }

    private static int peekVisibleHoverOffset(ISourceViewer viewer)
    {
        try
        {
            Object control = findVisibleHoverControl(viewer);
            if (control == null)
                return -1;
            Object input = Global.getField(control, "fInput"); //$NON-NLS-1$
            if (input == null)
                return -1;
            Object pos = Global.getField(input, "position"); //$NON-NLS-1$
            if (pos instanceof Position p && !p.isDeleted)
                return p.getOffset();
        }
        catch (Exception ignored)
        {
        }
        return -1;
    }

    private static String peekVisibleHoverWord(ISourceViewer viewer)
    {
        try
        {
            Object control = findVisibleHoverControl(viewer);
            if (control == null)
                return null;
            Object input = Global.getField(control, "fInput"); //$NON-NLS-1$
            if (input == null)
                return null;
            Object ann = Global.getField(input, "annotation"); //$NON-NLS-1$
            if (ann instanceof SpellingAnnotation sa
                && sa.getSpellingProblem() instanceof ModuleProblem mp)
                return mp.word;
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static final class CollectProblems implements IUnitOfWork<List<ModuleProblem>, XtextResource>
    {
        private final int visOffset;
        private final int visEnd;
        private final boolean checkIdentifiers;
        private final IProgressMonitor monitor;

        CollectProblems(int visOffset, int visEnd, boolean checkIdentifiers, IProgressMonitor monitor)
        {
            this.visOffset = visOffset;
            this.visEnd = visEnd;
            this.checkIdentifiers = checkIdentifiers;
            this.monitor = monitor;
        }

        @Override
        public List<ModuleProblem> exec(XtextResource resource) throws Exception
        {
            List<ModuleProblem> result = new ArrayList<>();
            if (resource == null || resource.getParseResult() == null)
            {
                return result;
            }
            ICompositeNode root = resource.getParseResult().getRootNode();
            if (root == null)
            {
                return result;
            }
            String content = null;
            for (ILeafNode leaf : root.getLeafNodes())
            {
                if (monitor != null && monitor.isCanceled())
                    return result;
                int leafStart = leaf.getOffset();
                int leafEnd = leaf.getEndOffset();
                if (leafEnd <= visOffset || leafStart >= visEnd)
                    continue;
                if (isKeywordLeaf(leaf))
                    continue;
                // ТипЗнч/TypeOf и др. — terminal BUILTIN в Bsl.xtext, не IDENT:
                // иначе classifyLeaf=OTHER и platform-skip не срабатывает.
                if (isBuiltinTerminal(leaf))
                    continue;
                LeafKind kind = classifyLeaf(leaf);
                if (!checkIdentifiers)
                {
                    if (kind == LeafKind.IDENTIFIER)
                        continue;
                    // Литерал НСтр() — текст для пользователя, проверяется независимо от флажка.
                    if (kind == LeafKind.STRING)
                    {
                        if (content == null)
                            content = root.getText();
                        // Текст корня — весь документ с позиции 0, getOffset() корня его не сдвигает.
                        if (!ConfigSearchDialogHook.isInsideNStrLiteral(content, leafStart + 1))
                            continue;
                    }
                }
                String text = leaf.getText();
                if (kind == LeafKind.IDENTIFIER)
                {
                    String accessName = featureAccessName(leaf);
                    // Платформенные методы/свойства/типы — имена фиксированы платформой
                    if (isResolvedPlatformApiName(leaf)
                        || isPlatformApiName(text)
                        || isPlatformApiName(accessName))
                        continue;
                }
                if (text == null || text.isEmpty() || !containsLetter(text))
                    continue;
                List<int[]> relative = ComfortSpellingEngine.findMisspelledRanges(text);
                if (!relative.isEmpty() && kind == LeafKind.IDENTIFIER)
                {
                    // Повторная проверка: сегмент мог пройти мимо первого platform-skip
                    if (isPlatformApiName(text) || isPlatformApiName(featureAccessName(leaf)))
                        continue;
                }
                for (int[] r : relative)
                {
                    int abs = leafStart + r[0];
                    int len = r[1];
                    if (abs + len <= visOffset || abs >= visEnd)
                        continue;
                    String word = text.substring(r[0], r[0] + r[1]);
                    if (!checkIdentifiers && kind == LeafKind.COMMENT && looksLikeIdentifier(word))
                        continue;
                    // Часть имени вплотную к цифре в комментарии или строке — обозначение, а не текст.
                    if ((kind == LeafKind.COMMENT || kind == LeafKind.STRING)
                        && ComfortSpellingEngine.isSubwordNextToDigit(text, r[0], r[1]))
                        continue;
                    int leafLen = leafEnd - leafStart;
                    result.add(new ModuleProblem(abs, len, word, kind, leafStart, leafLen, text));
                }
            }
            return result;
        }
    }

    private enum LeafKind
    {
        IDENTIFIER, STRING, COMMENT, OTHER
    }

    private static boolean isKeywordLeaf(ILeafNode leaf)
    {
        EObject grammar = leaf.getGrammarElement();
        return grammar instanceof Keyword;
    }

    /** Terminal {@code BUILTIN} в Bsl.xtext (ТипЗнч, СтрДлина, …) — не IDENT. */
    private static boolean isBuiltinTerminal(ILeafNode leaf)
    {
        String rule = terminalRuleName(leaf);
        return rule != null && "BUILTIN".equalsIgnoreCase(rule); //$NON-NLS-1$
    }

    /**
     * Идентификатор резолвится только в платформенный API (метод/свойство/событие/тип).
     * Определения модуля ({@code bsl.model.Method}), {@code BslContextDef*}, переменные —
     * не считаем платформой (их имена проверяем).
     * <p>
     * FeatureEntry часто хранит lazy-proxy ({@code EcoreFactory.createEObject}) до линковки —
     * поэтому при пустых/нетипизированных entries резолвим через
     * {@link DynamicFeatureAccessComputer}, а для статических имён — каталог
     * {@link IEObjectProvider}.
     */
    private static boolean isResolvedPlatformApiName(ILeafNode leaf)
    {
        FeatureAccess access = findFeatureAccessForNameLeaf(leaf);
        if (access == null)
            return false;
        List<FeatureEntry> entries = collectFeatureEntries(access);
        boolean sawPlatform = false;
        boolean sawConfig = false;
        if (entries != null)
        {
            for (FeatureEntry entry : entries)
            {
                if (entry == null)
                    continue;
                EObject feature = resolveFeature(entry.getFeature(), access);
                if (feature == null)
                    continue;
                if (isConfigurationOwnedFeature(feature))
                    sawConfig = true;
                else if (isPlatformApiFeature(feature))
                    sawPlatform = true;
            }
        }
        if (sawConfig)
            return false;
        if (sawPlatform)
            return true;
        return access instanceof StaticFeatureAccess
            && isPlatformApiName(access.getName());
    }

    private static List<FeatureEntry> collectFeatureEntries(FeatureAccess access)
    {
        EList<FeatureEntry> existing = featureEntriesOf(access);
        if (existing != null && !existing.isEmpty() && hasTypedApiFeature(existing, access))
            return existing;
        List<FeatureEntry> resolved = resolveFeatureEntriesViaComputer(access);
        if (resolved != null && !resolved.isEmpty())
            return resolved;
        return existing != null ? existing : Collections.emptyList();
    }

    private static boolean hasTypedApiFeature(EList<FeatureEntry> entries, FeatureAccess access)
    {
        for (FeatureEntry entry : entries)
        {
            if (entry == null)
                continue;
            EObject feature = resolveFeature(entry.getFeature(), access);
            if (feature == null || feature.eIsProxy())
                continue;
            if (isConfigurationOwnedFeature(feature) || isPlatformApiFeature(feature))
                return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static List<FeatureEntry> resolveFeatureEntriesViaComputer(FeatureAccess access)
    {
        try
        {
            Resource resource = access.eResource();
            if (resource == null || resource.getURI() == null)
                return null;
            IResourceServiceProvider rsp =
                IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                    resource.getURI());
            if (rsp == null)
                return null;
            DynamicFeatureAccessComputer computer = rsp.get(DynamicFeatureAccessComputer.class);
            if (computer == null)
                return null;
            Environmental envOwner = EcoreUtil2.getContainerOfType(access, Environmental.class);
            Environments environments = envOwner != null
                ? envOwner.environments()
                : Environments.ALL;
            if (environments == null)
                environments = Environments.ALL;
            Object plain = computer.resolveObject(access, environments);
            if (plain instanceof List<?> list && !list.isEmpty())
                return (List<FeatureEntry>) list;
        }
        catch (Exception ex)
        {
        }
        return null;
    }

    private static EObject resolveFeature(EObject feature, EObject context)
    {
        if (feature == null)
            return null;
        if (!feature.eIsProxy())
            return feature;
        try
        {
            EObject resolved = EcoreUtil.resolve(feature, context);
            return resolved != null ? resolved : feature;
        }
        catch (Exception ignored)
        {
            return feature;
        }
    }

    /** Имя есть в индексе платформенного API (Method/Property/TypeItem, en+ru). */
    /** Имя есть в каталоге платформенного API (метод, свойство, тип) — на орфографию не проверяется. */
    static boolean isPlatformApiName(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        // Язык не различает регистр: «нрег» и «НРег» — одна и та же функция.
        if (platformApiNames().contains(name.toLowerCase(java.util.Locale.ROOT)))
            return true;
        // прямой lookup в descrByName (на случай расхождения с descrList)
        return platformProviderHasName(name);
    }

    private static boolean platformProviderHasName(String name)
    {
        if (name == null || name.isEmpty())
            return false;
        for (EClass eClass : PLATFORM_CATALOG_CLASSES)
        {
            try
            {
                IEObjectProvider provider =
                    IEObjectProvider.Registry.INSTANCE.get(eClass, Version.LATEST);
                if (provider == null)
                    continue;
                if (provider.getClass().getSimpleName().contains("Empty")) //$NON-NLS-1$
                    continue;
                if (provider.getEObjectDescription(name) != null)
                    return true;
            }
            catch (Exception ignored)
            {
            }
        }
        return false;
    }

    private static String featureAccessName(ILeafNode leaf)
    {
        FeatureAccess access = findFeatureAccessForNameLeaf(leaf);
        return access != null ? access.getName() : null;
    }

    private static String toHex(String text)
    {
        if (text == null || text.isEmpty())
            return ""; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder(text.length() * 5);
        for (int i = 0; i < text.length(); i++)
        {
            if (i > 0)
                sb.append(' ');
            sb.append(String.format("%04X", (int) text.charAt(i))); //$NON-NLS-1$
        }
        return sb.toString();
    }

    private static Set<String> platformApiNames()
    {
        Set<String> cached = PLATFORM_API_NAMES;
        if (cached != null)
            return cached;
        synchronized (BslModuleSpellCheckHook.class)
        {
            if (PLATFORM_API_NAMES != null)
                return PLATFORM_API_NAMES;
            Set<String> names = ConcurrentHashMap.newKeySet();
            Set<String> declaredNames = new LinkedHashSet<>();
            List<Version> versions = new ArrayList<>();
            versions.add(Version.LATEST);
            try
            {
                List<Version> all = Version.getPlatformSupportVersions();
                if (all != null)
                {
                    for (Version v : all)
                    {
                        if (v != null)
                            versions.add(v);
                    }
                }
            }
            catch (Exception ex)
            {
            }
            int providers = 0;
            for (Version version : versions)
            {
                for (EClass eClass : PLATFORM_CATALOG_CLASSES)
                {
                    try
                    {
                        IEObjectProvider provider =
                            IEObjectProvider.Registry.INSTANCE.get(eClass, version);
                        if (provider == null)
                            continue;
                        String simple = provider.getClass().getSimpleName();
                        if (simple != null && simple.contains("Empty")) //$NON-NLS-1$
                            continue;
                        providers++;
                        Iterable<IEObjectDescription> descs = provider.getEObjectDescriptions(null);
                        if (descs == null)
                            continue;
                        for (IEObjectDescription desc : descs)
                        {
                            if (desc == null)
                                continue;
                            QualifiedName qn = desc.getName();
                            if (qn == null || qn.isEmpty())
                                continue;
                            for (int s = 0; s < qn.getSegmentCount(); s++)
                            {
                                String seg = qn.getSegment(s);
                                if (seg != null && !seg.isEmpty())
                                {
                                    names.add(seg.toLowerCase(java.util.Locale.ROOT));
                                    declaredNames.add(seg);
                                }
                            }
                        }
                    }
                    catch (Exception ex)
                    {
                    }
                }
                // одного рабочего runtime достаточно
                if (names.size() > 500)
                    break;
            }
            platformApiDeclaredNames = Collections.unmodifiableSet(declaredNames);
            PLATFORM_API_NAMES = names;
            return names;
        }
    }

    private static FeatureAccess findFeatureAccessForNameLeaf(ILeafNode leaf)
    {
        if (leaf == null)
            return null;
        EObject sem = leaf.getSemanticElement();
        for (EObject cur = sem; cur != null; cur = cur.eContainer())
        {
            if (cur instanceof FeatureAccess access && isNameLeafOfFeatureAccess(access, leaf))
                return access;
            // Не уходим слишком высоко по модулю
            if (cur.eContainer() == null)
                break;
        }
        return null;
    }

    private static boolean isNameLeafOfFeatureAccess(FeatureAccess access, ILeafNode leaf)
    {
        List<INode> nodes = NodeModelUtils.findNodesForFeature(access,
            BslPackage.Literals.FEATURE_ACCESS__NAME);
        if (nodes == null || nodes.isEmpty())
            return false;
        int leafOff = leaf.getOffset();
        int leafEnd = leaf.getEndOffset();
        for (INode node : nodes)
        {
            if (node == null || node.getLength() <= 0)
                continue;
            if (node.getOffset() == leafOff && node.getEndOffset() == leafEnd)
                return true;
            if (leafOff >= node.getOffset() && leafEnd <= node.getEndOffset())
                return true;
        }
        return false;
    }

    private static EList<FeatureEntry> featureEntriesOf(FeatureAccess access)
    {
        if (access instanceof StaticFeatureAccess staticAccess)
            return staticAccess.getFeatureEntries();
        if (access instanceof DynamicFeatureAccess dynamicAccess)
            return dynamicAccess.getFeatureEntries();
        return null;
    }

    private static boolean isConfigurationOwnedFeature(EObject feature)
    {
        if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method)
            return true;
        if (feature instanceof BslContextDefMethod || feature instanceof BslContextDefProperty)
            return true;
        if (feature instanceof Variable || feature instanceof FormalParam
            || feature instanceof ImplicitVariable)
            return true;
        return false;
    }

    private static boolean isPlatformApiFeature(EObject feature)
    {
        if (feature instanceof BslContextDefMethod || feature instanceof BslContextDefProperty)
            return false;
        if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method)
            return false;
        if (feature instanceof Method || feature instanceof Property || feature instanceof Event
            || feature instanceof Type)
        {
            if (feature instanceof ContextsItem item && item.getCode() > 0)
                return true;
            return isPlatformPluginUri(eObjectUri(feature));
        }
        return false;
    }

    /** Элемент описания платформы: не модуль и не метаданные проекта. */
    static boolean isPlatformElement(EObject element)
    {
        if (isPlatformApiFeature(element))
            return true;
        if (element instanceof BslContextDefMethod || element instanceof BslContextDefProperty
            || element instanceof com._1c.g5.v8.dt.bsl.model.Method)
            return false;
        return isPlatformPluginUri(eObjectUri(element));
    }

    private static URI eObjectUri(EObject object)
    {
        if (object == null)
            return null;
        try
        {
            URI uri = EcoreUtil.getURI(object);
            if (uri != null)
                return uri;
        }
        catch (Exception ignored)
        {
            // fallback ниже
        }
        Resource resource = object.eResource();
        return resource != null ? resource.getURI() : null;
    }

    private static boolean isPlatformPluginUri(URI uri)
    {
        if (uri == null)
            return false;
        String text = uri.toString();
        return text != null && text.contains("com._1c.g5.v8.dt.platform"); //$NON-NLS-1$
    }

    private static LeafKind classifyLeaf(ILeafNode leaf)
    {
        String rule = terminalRuleName(leaf);
        if (rule != null)
        {
            String upper = rule.toUpperCase(java.util.Locale.ROOT);
            if (upper.contains("IDENT")) //$NON-NLS-1$
                return LeafKind.IDENTIFIER;
            if (upper.contains("STRING")) //$NON-NLS-1$
                return LeafKind.STRING;
            if (upper.contains("COMMENT")) //$NON-NLS-1$
                return LeafKind.COMMENT;
        }
        if (leaf.isHidden())
        {
            String t = leaf.getText();
            if (t != null && t.contains("//")) //$NON-NLS-1$
                return LeafKind.COMMENT;
        }
        return LeafKind.OTHER;
    }

    private static String terminalRuleName(ILeafNode leaf)
    {
        EObject grammar = leaf.getGrammarElement();
        if (grammar instanceof RuleCall ruleCall && ruleCall.getRule() != null)
            return ruleCall.getRule().getName();
        if (grammar instanceof AbstractRule rule)
            return rule.getName();
        return null;
    }

    /** Заглавная буква не на первой позиции — похоже на CamelCase-идентификатор. */
    private static boolean looksLikeIdentifier(String word)
    {
        if (word == null || word.length() < 2)
            return false;
        for (int i = 1; i < word.length(); i++)
        {
            if (Character.isUpperCase(word.charAt(i)))
                return true;
        }
        return false;
    }

    private static boolean containsLetter(String text)
    {
        for (int i = 0; i < text.length(); i++)
        {
            if (Character.isLetter(text.charAt(i)))
                return true;
        }
        return false;
    }

    /** Маркер наших проблем — чтобы снимать только Comfort-аннотации модуля. */
    private static final class ModuleProblem extends SpellingProblem
    {
        private final int offset;
        private final int length;
        private final String word;
        private final LeafKind kind;
        /** Полный leaf идентификатора (для Rename); для комментария/строки = сегмент. */
        private final int leafOffset;
        private final int leafLength;
        private final String leafText;
        private volatile SpellingAnnotation annotation;
        private volatile Position position;
        private volatile ISourceViewer viewer;
        private volatile BslXtextEditor editor;
        /** Последний непустой список вариантов — не даём hover затереть его пустым снимком. */
        private volatile List<String> lastGoodSuggestions = List.of();

        ModuleProblem(int offset, int length, String word, LeafKind kind, int leafOffset, int leafLength,
            String leafText)
        {
            this.offset = offset;
            this.length = length;
            this.word = word;
            this.kind = kind != null ? kind : LeafKind.OTHER;
            this.leafOffset = leafOffset;
            this.leafLength = leafLength;
            this.leafText = leafText != null ? leafText : word;
        }

        void attachPresentation(SpellingAnnotation annotation, Position position, ISourceViewer viewer,
            BslXtextEditor editor)
        {
            this.annotation = annotation;
            this.position = position;
            this.viewer = viewer;
            this.editor = editor;
        }

        boolean isIdentifierLeaf()
        {
            return kind == LeafKind.IDENTIFIER && leafLength > 0 && leafText != null;
        }

        /**
         * Текущее смещение проблемы в документе. {@link #offset} — снимок фонового Job на
         * момент анализа; {@link #position} тот же объект, что лежит в annotation model, и
         * документ сдвигает его при каждой правке (см. {@code model.getPosition(ann)} в других
         * местах файла). Без этого автофикс после правки текста перед словом (напр. вставки
         * символа) применяется по устаревшему месту.
         */
        int liveOffset()
        {
            Position p = position;
            return p != null && !p.isDeleted ? p.offset : offset;
        }

        /** Полное имя идентификатора после замены ошибочного сегмента на {@code suggestion}. */
        String correctedLeafName(String suggestion)
        {
            if (suggestion == null || leafText == null)
                return null;
            int rel = offset - leafOffset;
            if (rel < 0 || rel + length > leafText.length())
                return null;
            return leafText.substring(0, rel) + suggestion + leafText.substring(rel + length);
        }

        @Override
        public int getOffset()
        {
            return offset;
        }

        @Override
        public int getLength()
        {
            return length;
        }

        @Override
        public String getMessage()
        {
            return "Орфографическая ошибка: " + word; //$NON-NLS-1$
        }

        @Override
        public ICompletionProposal[] getProposals()
        {
            return buildProposals(viewer);
        }

        @Override
        public ICompletionProposal[] getProposals(IQuickAssistInvocationContext context)
        {
            ISourceViewer v = context != null ? context.getSourceViewer() : viewer;
            if (v != null)
                this.viewer = v;
            return buildProposals(v);
        }

        /**
         * Сразу: «Добавить в словарь» + «…»; варианты догружает фоновый Job
         * и обновляет открытый hover через {@code setInput}.
         * {@code loading} только пока сессия реально не завершена — иначе повторный
         * {@code getProposals} после готовности снова вставляет «…» и затирает список.
         */
        private ICompletionProposal[] buildProposals(ISourceViewer viewer)
        {
            ISourceViewer v = viewer != null ? viewer : this.viewer;
            List<String> cached = ComfortSpellingEngine.peekSuggestCache(word, SUGGEST_MAX);
            if (cached != null && !cached.isEmpty())
            {
                rememberSuggestions(cached);
                return snapshotProposals(v, cached, false);
            }
            String key = word.toLowerCase(java.util.Locale.ROOT);
            SuggestSession session = SUGGEST_SESSIONS.computeIfAbsent(key, k -> new SuggestSession(word));
            session.ensureStarted(this, v);
            cached = ComfortSpellingEngine.peekSuggestCache(word, SUGGEST_MAX);
            if (cached != null && !cached.isEmpty())
            {
                rememberSuggestions(cached);
                return snapshotProposals(v, cached, false);
            }
            List<String> snap = session.suggestionsSnapshot();
            if (snap.isEmpty() && !lastGoodSuggestions.isEmpty())
            {
                return snapshotProposals(v, lastGoodSuggestions, false);
            }
            if (!snap.isEmpty())
                rememberSuggestions(snap);
            boolean loading = !session.isDone() && snap.isEmpty();
            return snapshotProposals(v, snap, loading);
        }

        private void rememberSuggestions(List<String> suggestions)
        {
            if (suggestions != null && !suggestions.isEmpty())
                lastGoodSuggestions = List.copyOf(suggestions);
        }

        private ICompletionProposal[] snapshotProposals(ISourceViewer viewer, List<String> suggestions,
            boolean loading)
        {
            List<String> list = suggestions != null ? suggestions : List.of();
            List<ICompletionProposal> result = new ArrayList<>(list.size() + 2);
            result.add(new AddToDictionaryProposal(word));
            for (String s : list)
                result.add(new SpellingReplaceProposal(s, this));
            if (loading && list.isEmpty())
                result.add(LoadingProposal.INSTANCE);
            return result.toArray(new ICompletionProposal[0]);
        }

        void refreshHoverIfOpen(List<String> suggestions, boolean loading)
        {
            SpellingAnnotation ann = annotation;
            Position pos = position;
            ISourceViewer v = viewer;
            if (ann == null || pos == null || v == null)
            {
                return;
            }
            List<String> list = suggestions != null ? suggestions : List.of();
            // setInput всегда пересоздаёт UI: пустой снимок после заполненного — запрещаем
            if (list.isEmpty())
            {
                List<String> cached = ComfortSpellingEngine.peekSuggestCache(word, SUGGEST_MAX);
                if (cached != null && !cached.isEmpty())
                    list = cached;
                else if (!lastGoodSuggestions.isEmpty())
                    list = lastGoodSuggestions;
                if (!list.isEmpty())
                {
                    loading = false;
                }
            }
            if (!list.isEmpty())
                rememberSuggestions(list);
            boolean showLoading = loading && list.isEmpty();
            ICompletionProposal[] proposals = snapshotProposals(v, list, showLoading);
            refreshAnnotationHover(v, ann, pos, proposals);
        }
    }

    /**
     * Фоновый поиск вариантов; по мере нахождения — UI {@code setInput} у открытого hover.
     */
    private static final class SuggestSession
    {
        private final String word;
        private final CopyOnWriteArrayList<String> suggestions = new CopyOnWriteArrayList<>();
        private final CopyOnWriteArrayList<ModuleProblem> listeners = new CopyOnWriteArrayList<>();
        private final Object uiLock = new Object();
        private volatile Job job;
        private volatile boolean done;
        /** Инвалидирует отложенные timerExec flush при завершении Job. */
        private int flushGeneration;
        private long lastUiFlushMs;
        private boolean uiFlushScheduled;
        /** Макс. размер снимка, уже отправленного в hover (монотонность). */
        private int lastFlushedSize;

        SuggestSession(String word)
        {
            this.word = word;
        }

        boolean isDone()
        {
            return done;
        }

        List<String> suggestionsSnapshot()
        {
            return List.copyOf(suggestions);
        }

        synchronized void ensureStarted(ModuleProblem problem, ISourceViewer viewer)
        {
            if (problem != null)
            {
                if (!listeners.contains(problem))
                    listeners.add(problem);
                if (viewer != null)
                    problem.viewer = viewer;
            }
            if (done || job != null)
            {
                // Только async: sync refresh→setInput из getProposals/fillToolBar
                // внутри чужого setInput дублирует контент hover (два блока орфографии).
                if (done && problem != null)
                {
                    ModuleProblem p = problem;
                    List<String> snap = suggestionsSnapshot();
                    Display display = Display.getDefault();
                    if (display != null && !display.isDisposed())
                        display.asyncExec(() -> p.refreshHoverIfOpen(snap, false));
                }
                return;
            }
            final int catchUpGen = flushGeneration;
            Job suggestJob = new Job(SUGGEST_JOB_NAME)
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    ComfortSpellingEngine.suggestStreaming(word, SUGGEST_MAX, suggestion ->
                    {
                        if (monitor.isCanceled())
                            return;
                        if (!suggestions.contains(suggestion))
                            suggestions.add(suggestion);
                        scheduleUiFlush(false);
                    }, monitor);
                    // Кэш уже записан внутри suggestStreaming (если не cancel).
                    done = true;
                    // Инвалидируем отложенные catch-up / throttled flush.
                    synchronized (uiLock)
                    {
                        flushGeneration++;
                        uiFlushScheduled = false;
                    }
                    scheduleUiFlush(true);
                    // Сессию НЕ удаляем: повторный getProposals до прогрева кэша иначе
                    // поднимал пустую сессию и затирал список «…».
                    return Status.OK_STATUS;
                }
            };
            suggestJob.setSystem(true);
            suggestJob.setPriority(Job.DECORATE);
            this.job = suggestJob;
            suggestJob.schedule();
            // Hover может ещё не успеть открыться — догоняющие flush с тем же throttle.
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
            {
                display.timerExec(SUGGEST_UI_THROTTLE_MS,
                    () -> catchUpFlush(catchUpGen));
                display.timerExec(SUGGEST_UI_THROTTLE_MS * 2,
                    () -> catchUpFlush(catchUpGen));
                display.timerExec(SUGGEST_UI_THROTTLE_MS * 3,
                    () -> catchUpFlush(catchUpGen));
            }
        }

        private void catchUpFlush(int gen)
        {
            if (gen != flushGeneration || done)
                return;
            scheduleUiFlush(false);
        }

        /** Не чаще {@link #SUGGEST_UI_THROTTLE_MS}; {@code force} — финальный снимок без «…». */
        private void scheduleUiFlush(boolean force)
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            // timerExec / обновление hover — только из UI-потока (Job вызывает с Worker).
            if (display.getThread() != Thread.currentThread())
            {
                display.asyncExec(() -> scheduleUiFlush(force));
                return;
            }
            final int gen;
            long delay;
            synchronized (uiLock)
            {
                gen = flushGeneration;
                if (force)
                {
                    uiFlushScheduled = false;
                    delay = 0;
                }
                else
                {
                    if (done)
                        return;
                    long now = System.currentTimeMillis();
                    long wait = lastUiFlushMs + SUGGEST_UI_THROTTLE_MS - now;
                    if (wait <= 0)
                    {
                        lastUiFlushMs = now;
                        delay = 0;
                    }
                    else if (uiFlushScheduled)
                        return;
                    else
                    {
                        uiFlushScheduled = true;
                        delay = wait;
                    }
                }
            }
            Runnable flush = () ->
            {
                synchronized (uiLock)
                {
                    if (gen != flushGeneration && !force)
                        return;
                    uiFlushScheduled = false;
                    lastUiFlushMs = System.currentTimeMillis();
                }
                List<String> snap = suggestionsSnapshot();
                // Устаревший throttled flush после done не должен возвращать «…»
                if (!force && done)
                    return;
                // Не откатываем hover к меньшему списку (гонка throttle vs force)
                if (!force && snap.size() < lastFlushedSize)
                {
                    return;
                }
                if (snap.size() >= lastFlushedSize)
                    lastFlushedSize = snap.size();
                boolean showLoading = !done && snap.isEmpty();
                for (ModuleProblem p : listeners)
                {
                    if (p != null)
                        p.refreshHoverIfOpen(snap, showLoading);
                }
            };
            if (delay <= 0)
                flush.run();
            else
                display.timerExec((int) delay, flush);
        }
    }

    /**
     * Исправление опечатки: для идентификатора — Refactor/Rename всего имени (все ссылки);
     * иначе — замена сегмента в документе.
     * Штатный {@link ConfigurableCompletionProposal#apply(ITextViewer, char, int, int)}
     * пересчитывает length от каретки (length=0 → вставка без замещения) — не используем.
     */
    private static final class SpellingReplaceProposal extends ConfigurableCompletionProposal
    {
        private final String suggestion;
        private final ModuleProblem problem;

        SpellingReplaceProposal(String suggestion, ModuleProblem problem)
        {
            super(suggestion, problem.offset, problem.length, suggestion != null ? suggestion.length() : 0);
            this.suggestion = suggestion;
            this.problem = problem;
            setPriority(PRIORITY_SUGGESTION);
            setAutoInsertable(false);
            setReplaceContextLength(problem.length);
            if (problem.isIdentifierLeaf())
            {
                String full = problem.correctedLeafName(suggestion);
                if (full != null && !full.equals(problem.leafText))
                    setAdditionalProposalInfo(
                        "Переименовать «" + problem.leafText + "» → «" + full + "» (со всеми обращениями)"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
        }

        @Override
        public void apply(IDocument document)
        {
            if (problem != null && problem.isIdentifierLeaf() && tryRenameIdentifier())
                return;
            replaceInDocument(document);
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            if (problem != null && problem.isIdentifierLeaf() && tryRenameIdentifier())
                return;
            IDocument document = viewer != null ? viewer.getDocument() : null;
            replaceInDocument(document);
        }

        @Override
        public void apply(IDocument document, char trigger, int offset)
        {
            apply(document);
        }

        private void replaceInDocument(IDocument document)
        {
            if (document == null || suggestion == null)
                return;
            try
            {
                // Правки документа после анализа (напр. вставленный перед словом символ)
                // сдвигают live-позицию проблемы, но не застывшие offset/leafOffset — сносим
                // этот сдвиг явно, иначе замена уедет на старое место.
                int delta = problem != null ? problem.liveOffset() - problem.offset : 0;
                if (problem != null && problem.isIdentifierLeaf())
                {
                    String full = problem.correctedLeafName(suggestion);
                    if (full != null)
                    {
                        document.replace(problem.leafOffset + delta, problem.leafLength, full);
                        return;
                    }
                }
                document.replace(getReplacementOffset() + delta, getReplacementLength(), suggestion);
            }
            catch (Exception e)
            {
            }
        }

        /**
         * {@code true}, если имя обновлено во всех вхождениях (штатный Rename или
         * запасная замена всех identifier-листьев с тем же текстом).
         */
        private boolean tryRenameIdentifier()
        {
            String oldName = problem.leafText;
            String newName = problem.correctedLeafName(suggestion);
            if (newName == null || newName.isEmpty() || newName.equals(oldName))
                return false;
            BslXtextEditor editor = problem.editor;
            if (editor == null)
            {
                return false;
            }
            IXtextDocument xdoc = editor.getDocument();
            if (xdoc == null)
                return false;
            // См. replaceInDocument — leafOffset нужно сдвинуть на правки, случившиеся
            // после анализа (live-позиция проблемы), иначе резолвится не тот EObject.
            int leafOffset = problem.leafOffset + (problem.liveOffset() - problem.offset);
            ITextSelection selection = new TextSelection(leafOffset, problem.leafLength);
            try
            {
                editor.getSelectionProvider().setSelection(selection);
            }
            catch (Exception ignored)
            {
            }
            try
            {
                IRenameElementContext context = xdoc.priorityReadOnly(resource ->
                    createRenameContext(resource, editor, selection, leafOffset));
                if (context == null)
                {
                    return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
                }
                IResourceServiceProvider rsp = resolveRsp(editor);
                if (rsp == null)
                {
                    return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
                }
                IRenameSupport.Factory factory = rsp.get(IRenameSupport.Factory.class);
                if (factory == null)
                {
                    return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
                }
                IRenameSupport support = factory.create(context, newName);
                if (support == null)
                {
                    return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
                }
                support.startDirectRefactoring();
                return true;
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
            }
            catch (Exception e)
            {
                return replaceAllIdentifierOccurrences(xdoc, oldName, newName);
            }
        }
    }

    private static IResourceServiceProvider resolveRsp(XtextEditor editor)
    {
        if (editor == null)
            return null;
        try
        {
            IXtextDocument doc = editor.getDocument();
            if (doc == null)
                return null;
            return doc.priorityReadOnly(resource ->
            {
                if (resource == null || resource.getURI() == null)
                    return null;
                return IResourceServiceProvider.Registry.INSTANCE
                    .getResourceServiceProvider(resource.getURI());
            });
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Цель Rename — объявление (переменная/метод), не {@link FeatureAccess} в месте
     * использования: иначе обновляется одно вхождение.
     */
    private static IRenameElementContext createRenameContext(XtextResource resource, XtextEditor editor,
        ITextSelection selection, int offset)
    {
        if (resource == null || editor == null || selection == null)
            return null;
        EObject element = resolveRenameTarget(resource, offset);
        if (element == null)
        {
            return null;
        }
        // FeatureAccess без объявления — Rename обновит одно место; пусть сработает replaceAll
        if (element instanceof FeatureAccess)
        {
            return null;
        }
        IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(resource.getURI());
        if (rsp == null)
            return null;
        IRenameContextFactory contextFactory = rsp.get(IRenameContextFactory.class);
        if (contextFactory == null)
            return null;
        return contextFactory.createRenameElementContext(element, editor, selection, resource);
    }

    private static EObject resolveRenameTarget(XtextResource resource, int offset)
    {
        EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
        EObject atOffset = helper.resolveElementAt(resource, offset);
        EObject crossRef = helper.resolveCrossReferencedElementAt(resource, offset);
        if (atOffset instanceof FeatureAccess access)
        {
            EObject decl = declarationFromFeatureAccess(access);
            if (decl != null)
                return decl;
        }
        if (isRenameableDeclaration(crossRef))
            return crossRef;
        if (isRenameableDeclaration(atOffset))
            return atOffset;
        if (atOffset != null)
            return atOffset;
        return crossRef;
    }

    private static EObject declarationFromFeatureAccess(FeatureAccess access)
    {
        List<FeatureEntry> entries = collectFeatureEntries(access);
        if (entries == null)
            return null;
        for (FeatureEntry entry : entries)
        {
            if (entry == null)
                continue;
            EObject feature = resolveFeature(entry.getFeature(), access);
            if (isRenameableDeclaration(feature))
                return feature;
        }
        return null;
    }

    private static boolean isRenameableDeclaration(EObject object)
    {
        if (object == null || object.eIsProxy())
            return false;
        if (object instanceof Variable || object instanceof FormalParam
            || object instanceof ImplicitVariable)
            return true;
        if (object instanceof com._1c.g5.v8.dt.bsl.model.Method)
            return true;
        if (object instanceof BslContextDefMethod || object instanceof BslContextDefProperty)
            return true;
        return false;
    }

    /**
     * Запасной путь: все non-keyword identifier-листья с текстом {@code oldName}
     * в модуле → {@code newName} (от конца к началу).
     */
    private static boolean replaceAllIdentifierOccurrences(IXtextDocument xdoc, String oldName,
        String newName)
    {
        if (xdoc == null || oldName == null || newName == null || oldName.equals(newName))
            return false;
        try
        {
            List<int[]> ranges = xdoc.readOnly(resource ->
            {
                List<int[]> found = new ArrayList<>();
                if (resource == null || resource.getParseResult() == null)
                    return found;
                ICompositeNode root = resource.getParseResult().getRootNode();
                if (root == null)
                    return found;
                for (ILeafNode leaf : root.getLeafNodes())
                {
                    if (isKeywordLeaf(leaf))
                        continue;
                    if (classifyLeaf(leaf) != LeafKind.IDENTIFIER)
                        continue;
                    String text = leaf.getText();
                    if (oldName.equals(text))
                        found.add(new int[] { leaf.getOffset(), leaf.getLength() });
                }
                return found;
            });
            if (ranges == null || ranges.isEmpty())
            {
                return false;
            }
            for (int i = ranges.size() - 1; i >= 0; i--)
            {
                int[] r = ranges.get(i);
                xdoc.replace(r[0], r[1], newName);
            }
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private static final class LoadingProposal extends ConfigurableCompletionProposal
    {
        static final LoadingProposal INSTANCE = new LoadingProposal();

        private LoadingProposal()
        {
            super("", 0, 0, 0); //$NON-NLS-1$
            setDisplayString(LOADING_MARKER);
            setPriority(PRIORITY_LOADING);
            setAutoInsertable(false);
        }

        @Override
        public void apply(IDocument document)
        {
        }

        @Override
        public void apply(IDocument document, char trigger, int offset)
        {
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
        }

        @Override
        public Point getSelection(IDocument document)
        {
            // Иначе AnnotationInformationControl.revealRange(0,0) — прокрутка в начало модуля.
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Идёт поиск вариантов исправления…"; //$NON-NLS-1$
        }
    }

    private static final class AddToDictionaryProposal extends ConfigurableCompletionProposal
    {
        private final String word;

        AddToDictionaryProposal(String word)
        {
            super("", 0, 0, 0); //$NON-NLS-1$
            this.word = word;
            setDisplayString("Добавить в словарь: " + word); //$NON-NLS-1$
            setPriority(PRIORITY_ADD_TO_DICTIONARY);
            setAutoInsertable(false);
        }

        private void addWord()
        {
            // Зафиксировать границы hover до dispose при открытии модального диалога.
            BslModuleSpellCheckHook.peekSpellingHoverShellBounds();
            ComfortSpellingEngine.addUserWordFromUi(word);
        }

        @Override
        public void apply(IDocument document)
        {
            addWord();
        }

        @Override
        public void apply(IDocument document, char trigger, int offset)
        {
            addWord();
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            addWord();
        }

        @Override
        public Point getSelection(IDocument document)
        {
            // replacementOffset=0 → иначе hover делает revealRange(0) и уезжает в начало модуля.
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Больше не помечать это слово как ошибку в проверке орфографии Comfort."; //$NON-NLS-1$
        }
    }

    /**
     * Обновить открытый Xtext annotation hover новым списком proposals
     * ({@code AnnotationInformationControl#setInput}).
     * <p>
     * Только если сейчас показана та же аннотация.
     */
    private static void refreshAnnotationHover(ISourceViewer viewer, Annotation annotation,
        Position position, ICompletionProposal[] proposals)
    {
        refreshAnnotationHover(viewer, annotation, position, proposals, null);
    }

    private static void refreshAnnotationHover(ISourceViewer viewer, Annotation annotation,
        Position position, ICompletionProposal[] proposals, Object preparedInput)
    {
        if (viewer == null || annotation == null || position == null || proposals == null)
            return;
        try
        {
            HoverControlRef hover = findHoverControlRef(viewer, true, preparedInput);
            if (hover == null || !(hover.control instanceof IInformationControlExtension2 ext2))
            {
                return;
            }
            Object prevInfo = hover.manager != null
                ? Global.getField(hover.manager, "fInformation") : null; //$NON-NLS-1$
            Object controlInfo = Global.getField(hover.control, "fInput"); //$NON-NLS-1$
            if (!isCurrentAnnotationInfo(controlInfo, annotation)
                && !isCurrentAnnotationInfo(prevInfo, annotation))
            {
                return;
            }
            // Не подменять BslAnnotationInfo новым Xtext AnnotationInfo — иначе fillToolBar
            // не вызывает IBslHoverContributor и setInput стирает кнопки навигации.
            Object live = isCurrentAnnotationInfo(controlInfo, annotation) ? controlInfo : prevInfo;
            Object info = live;
            boolean mutated = false;
            if (live != null)
            {
                mutated = Global.setFieldForce(live, "annotation", annotation); //$NON-NLS-1$
                mutated = Global.setFieldForce(live, "position", position) || mutated; //$NON-NLS-1$
                mutated = Global.setFieldForce(live, "proposals", proposals) || mutated; //$NON-NLS-1$
            }
            else
            {
                info = newAnnotationInfo(annotation, position, viewer, proposals);
                if (info == null)
                    return;
            }
            boolean patched = patchManagerInformation(hover.manager, info);
            String sig = System.identityHashCode(hover.control) + ":" + proposalSignature(proposals); //$NON-NLS-1$
            // Один и тот же контрол EDT заново рисует исходный список при каждом открытии.
            // Фоновый расчёт выполняется один раз для текущего входа, даже если подписи ссылок совпали.
            if (preparedInput == null && sig.equals(lastHoverProposalSig))
            {
                return;
            }
            if (hoverSetInputDepth > 0)
            {
                ISourceViewer v = viewer;
                Annotation ann = annotation;
                Position pos = position;
                ICompletionProposal[] props = proposals;
                Display display = Display.getCurrent();
                if (display != null)
                    display.asyncExec(() -> refreshAnnotationHover(v, ann, pos, props, preparedInput));
                return;
            }
            lastHoverProposalSig = sig;
            hoverSetInputDepth++;
            try
            {
                ext2.setInput(info);
            }
            finally
            {
                hoverSetInputDepth--;
            }
            AnnotationHoverNavState nav = annotationHoverNav;
            if (nav != null && nav.viewer == viewer && nav.annotations.size() >= 2)
                forceAnnotationNavToolbar(hover.control, nav.annotations, viewer, nav.index);
            applyHoverSizeGrowOnly(hover.control);
            if (nav != null && nav.viewer == viewer && nav.annotations.size() >= 2)
            {
                Object controlRef = hover.control;
                List<Annotation> listRef = nav.annotations;
                int idxRef = nav.index;
                Display display = Display.getCurrent();
                if (display != null)
                    display.asyncExec(
                        () -> forceAnnotationNavToolbar(controlRef, listRef, viewer, idxRef));
            }
        }
        catch (Exception e)
        {
        }
    }

    private static final class HoverControlRef
    {
        final Object control;
        final Object manager;

        HoverControlRef(Object control, Object manager)
        {
            this.control = control;
            this.manager = manager;
        }
    }

    /** Подменить {@code fInformation} у менеджера видимого hover — для sticky recreate. */
    private static boolean patchManagerInformation(Object manager, Object info)
    {
        if (manager == null || info == null)
            return false;
        Object prev = Global.getField(manager, "fInformation"); //$NON-NLS-1$
        Global.setField(manager, "fInformation", info); //$NON-NLS-1$
        Object after = Global.getField(manager, "fInformation"); //$NON-NLS-1$
        boolean ok = after == info;
        return ok;
    }

    /** Записать актуальные proposals в существующий AnnotationInfo (поле final). */
    private static boolean isOurSpellingAnnotationInfo(Object info, Annotation expected)
    {
        if (info == null || expected == null || !isAnnotationInfo(info))
            return false;
        Object ann = Global.getField(info, "annotation"); //$NON-NLS-1$
        if (!(ann instanceof SpellingAnnotation sa)
            || !(expected instanceof SpellingAnnotation exp)
            || !(sa.getSpellingProblem() instanceof ModuleProblem a)
            || !(exp.getSpellingProblem() instanceof ModuleProblem b))
            return false;
        return a == b || a.offset == b.offset && a.length == b.length
            && (a.word == null ? b.word == null : a.word.equals(b.word));
    }

    private static boolean isCurrentAnnotationInfo(Object info, Annotation annotation)
    {
        return isAnnotationInfo(info) && (Global.getField(info, "annotation") == annotation //$NON-NLS-1$
            || isOurSpellingAnnotationInfo(info, annotation));
    }

    private static boolean isAnnotationInfo(Object info)
    {
        if (info == null)
            return false;
        String name = info.getClass().getName();
        return name.contains("AnnotationWithQuickFixesHover$AnnotationInfo") //$NON-NLS-1$
            || name.contains("BslAnnotationWithQuickFixesHover$BslAnnotationInfo"); //$NON-NLS-1$
    }

    private static Object newAnnotationInfo(Annotation annotation, Position position,
        ITextViewer viewer, ICompletionProposal[] proposals)
    {
        try
        {
            Class<?> infoClass = Class.forName(
                "org.eclipse.xtext.ui.editor.hover.AnnotationWithQuickFixesHover$AnnotationInfo"); //$NON-NLS-1$
            Constructor<?> ctor = infoClass.getConstructor(Annotation.class, Position.class,
                ITextViewer.class, ICompletionProposal[].class);
            return ctor.newInstance(annotation, position, viewer,
                proposals != null ? proposals : new ICompletionProposal[0]);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    static boolean isComfortSpellingProposal(ICompletionProposal proposal)
    {
        if (proposal == null)
            return false;
        if (proposal instanceof AddToDictionaryProposal
            || proposal instanceof SpellingReplaceProposal
            || proposal instanceof LoadingProposal)
            return true;
        String display = proposal.getDisplayString();
        if (display == null)
            return false;
        return display.startsWith("Добавить в словарь:") //$NON-NLS-1$
            || LOADING_MARKER.equals(display);
    }

    static ICompletionProposal[] withoutComfortSpellingProposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return proposals != null ? proposals : new ICompletionProposal[0];
        List<ICompletionProposal> kept = new ArrayList<>(proposals.length);
        for (ICompletionProposal p : proposals)
        {
            if (p != null && !isComfortSpellingProposal(p))
                kept.add(p);
        }
        return kept.toArray(new ICompletionProposal[0]);
    }

    /** Префикс display string у предложений issue #176 - см. {@link #isIssue176Proposal}. */
    private static final String ISSUE176_PROPOSAL_PREFIX = "Заменить на '"; //$NON-NLS-1$

    private static boolean isIssue176Proposal(ICompletionProposal p)
    {
        if (p == null)
            return false;
        if (p instanceof WordFoundInfoProposal)
            return true;
        String display = p.getDisplayString();
        return display != null && (display.startsWith(ISSUE176_PROPOSAL_PREFIX)
            || display.startsWith("Заменить на \"")); //$NON-NLS-1$
    }

    /**
     * issue #176: анализатор ИР может не знать о реально существующем слове (своя, отдельная от
     * EDT метаданных база) - информационная строка без изменения текста. Для ошибок ИР (marker !=
     * null) клик всё же должен снимать ложный marker - подтверждение "слово корректно", как и
     * замена в {@link MarkerClearingReplaceProposal}, просто без правки документа. Для
     * {@link XtextAnnotation} (marker == null) снимать нечего - живая валидация сама разберётся.
     */
    private static final class WordFoundInfoProposal extends ConfigurableCompletionProposal
    {
        private final IMarker marker;

        WordFoundInfoProposal(int offset, int length, IMarker marker)
        {
            super("", offset, length, 0); //$NON-NLS-1$
            setDisplayString("Слово найдено в штатном списке"); //$NON-NLS-1$
            setAutoInsertable(false);
            this.marker = marker;
        }

        @Override
        public void apply(IDocument document)
        {
            clearMarkerIfAny();
        }

        @Override
        public void apply(IDocument document, char trigger, int offset)
        {
            clearMarkerIfAny();
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            clearMarkerIfAny();
        }

        private void clearMarkerIfAny()
        {
            if (marker == null)
                return;
            try
            {
                IResource resource = marker.getResource();
                IProject project = resource != null ? resource.getProject() : null;
                if (project != null && resource instanceof IFile file)
                    IrModuleCheckHandler.removeSingleMarkerAfterFix(project, file, marker);
            }
            catch (Exception e)
            {
            }
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Проверка ИР могла не увидеть это слово в актуальных метаданных - " //$NON-NLS-1$
                + "оно найдено среди объявленных в модуле/платформенных/объектов метаданных."; //$NON-NLS-1$
        }
    }

    /**
     * issue #176: без этой очистки предложение "Заменить на '...'" дублируется при каждом
     * пересчёте hover (например, при листании страниц/маркеров sticky-тулбара) - filtered
     * читает уже накопленный nonSpellingFallback и снова добавляет своё поверх.
     */
    private static ICompletionProposal[] withoutIssue176Proposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return proposals != null ? proposals : new ICompletionProposal[0];
        List<ICompletionProposal> kept = new ArrayList<>(proposals.length);
        for (ICompletionProposal p : proposals)
        {
            if (p != null && !isIssue176Proposal(p))
                kept.add(p);
        }
        return kept.toArray(new ICompletionProposal[0]);
    }

    private static ICompletionProposal[] issue176Proposals(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return new ICompletionProposal[0];
        List<ICompletionProposal> kept = new ArrayList<>();
        for (ICompletionProposal p : proposals)
        {
            if (isIssue176Proposal(p))
                kept.add(p);
        }
        return kept.toArray(ICompletionProposal[]::new);
    }

    private static boolean hasIssue176Proposal(ICompletionProposal[] proposals)
    {
        if (proposals == null)
            return false;
        for (ICompletionProposal p : proposals)
        {
            if (isIssue176Proposal(p))
                return true;
        }
        return false;
    }

    private static ICompletionProposal[] appendProposals(ICompletionProposal[] base,
        ICompletionProposal[] extra)
    {
        if (extra == null || extra.length == 0)
            return base != null ? base : new ICompletionProposal[0];
        ICompletionProposal[] head = base != null ? base : new ICompletionProposal[0];
        ICompletionProposal[] result = Arrays.copyOf(head, head.length + extra.length);
        System.arraycopy(extra, 0, result, head.length, extra.length);
        return result;
    }

    /**
     * issue #709: «Создать метод» для вызова несуществующего метода модуля через точку
     * (проблема «Свойство (метод) объекта не обнаружено»). Целевой модуль определяется по выражению слева от точки: общий модуль — по
     * признаку объекта метаданных, остальные (менеджер, объект, набор записей, менеджер значения) —
     * по вычисленному типу выражения. Метод дописывается в открытый редактор целевого модуля.
     */
    private static final class CreateMethodFix
    {
        /**
         * Проверки «Свойство (метод) объекта не обнаружено»: идентификатор — префикс
         * {@code bsl-legacy-} плюс имя метода {@code BslJavaValidator}. Короткий код SU… у каждого
         * проекта свой, по нему проблему не узнать — только через реестр проверок.
         */
        private static final Set<String> CHECK_IDS = Set.of(
            "bsl-legacy-check-static-feature-access-for-unknown-left-part", //$NON-NLS-1$
            ComfortCheckIds.BUILTIN_DYNAMIC_UNKNOWN_LEFT_PART, ComfortCheckIds.DYNAMIC_ACCESS_UNKNOWN_MEMBER);
        /** Код той же проблемы в самом валидаторе — на случай, когда реестр не подменил его коротким. */
        private static final String VALIDATOR_CODE = "unknown-method-property"; //$NON-NLS-1$
        /** Имя типа объекта метаданных в модели EDT: {@code CatalogManager.Имя}. */
        private static final Pattern MD_TYPE_NAME =
            Pattern.compile("^(\\w+?)(ValueManager|Manager|Object|RecordSet)\\.(.+)$"); //$NON-NLS-1$
        private static final String COMMON_MODULE_TYPE_PREFIX = "CommonModule."; //$NON-NLS-1$
        private static final int MAX_TARGETS = 5;

        private CreateMethodFix()
        {
        }

        static List<ICompletionProposal> proposals(XtextAnnotation annotation, Image icon)
        {
            Issue issue = annotation.getIssue();
            IXtextDocument document = annotation.getDocument();
            if (issue == null || document == null || issue.getOffset() == null || issue.getCode() == null)
                return List.of();
            int offset = issue.getOffset();
            String code = issue.getCode();
            try
            {
                List<Target> targets = ContentAssistSessionReloader.readOnlyPeekAst(document,
                    (IUnitOfWork<List<Target>, XtextResource>) resource -> findTargets(resource, offset, code));
                if (targets == null)
                    return List.of();
                List<ICompletionProposal> result = new ArrayList<>();
                for (Target target : targets)
                    result.add(new Proposal(target, icon));
                return result;
            }
            catch (RuntimeException e)
            {
                return List.of();
            }
        }

        private static boolean isUnknownMethodCheck(String code, IProject project)
        {
            if (VALIDATOR_CODE.equals(code) || CHECK_IDS.contains(code))
                return true;
            ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
            CheckUid uid = repository == null ? null : repository.getUidForShortUid(code, project);
            return uid != null && CHECK_IDS.contains(uid.getCheckId());
        }

        private static List<Target> findTargets(XtextResource resource, int offset, String code)
        {
            if (resource == null || resource.getParseResult() == null)
                return List.of();
            URI uri = resource.getURI();
            ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
            if (uri == null || !uri.isPlatformResource() || leaf == null)
                return List.of();
            IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getFile(new Path(uri.toPlatformString(true))).getProject();
            if (!isUnknownMethodCheck(code, project))
                return List.of();
            EObject semantic = NodeModelUtils.findActualSemanticObjectFor(leaf);
            DynamicFeatureAccess access = semantic instanceof DynamicFeatureAccess dynamic ? dynamic
                : EcoreUtil2.getContainerOfType(semantic, DynamicFeatureAccess.class);
            if (access == null || access.getName() == null || access.getSource() == null
                || !(access.eContainer() instanceof Invocation invocation)
                || invocation.getMethodAccess() != access || !access.getName().equals(leaf.getText()))
                return List.of();
            Map<String, String> modules = targetModules(resource, project, access.getSource());
            boolean function = !(invocation.eContainer() instanceof SimpleStatement statement
                && statement.getLeft() == invocation && statement.getRight() == null);
            List<String> params = parameterNames(invocation);
            List<String> paramTypes = parameterTypes(resource, invocation);
            List<Target> result = new ArrayList<>();
            for (Map.Entry<String, String> module : modules.entrySet())
            {
                IFile file = project.getFile(module.getKey());
                // Файла модуля может ещё не быть — тогда он создаётся при применении; каталог объекта
                // существует всегда, по нему отсекаются несуществующие объекты.
                boolean available = file.exists() || file.getParent().exists();
                if (available && result.size() < MAX_TARGETS)
                    result.add(new Target(file, module.getValue(), access.getName(), params, paramTypes, function));
            }
            return result;
        }

        /**
         * Модули, в которых может жить метод выражения слева от точки: путь относительно проекта →
         * подпись. Источник — модель EDT: тип выражения лежит внутри объекта метаданных, его вид
         * (менеджер, объект, набор записей, менеджер значения) задаёт модуль.
         */
        private static Map<String, String> targetModules(XtextResource resource, IProject project, EObject source)
        {
            Map<String, String> result = new LinkedHashMap<>();
            boolean variable = false;
            if (source instanceof FeatureAccess featureAccess)
            {
                EList<FeatureEntry> entries = featureAccess instanceof StaticFeatureAccess staticAccess
                    ? staticAccess.getFeatureEntries()
                    : featureAccess instanceof DynamicFeatureAccess dynamicAccess
                        ? dynamicAccess.getFeatureEntries() : null;
                if (entries != null)
                {
                    for (FeatureEntry entry : entries)
                    {
                        EObject feature = entry == null ? null : entry.getFeature();
                        variable |= feature instanceof Variable;
                        addOwnerModule(result, feature, resource);
                    }
                }
            }
            if (source instanceof com._1c.g5.v8.dt.bsl.model.Expression expression)
            {
                for (TypeItem type : types(resource, expression))
                {
                    int before = result.size();
                    addOwnerModule(result, type, resource);
                    if (result.size() == before)
                        addModuleByTypeName(result, McoreUtil.getTypeName(type));
                }
            }
            // Общий модуль: его каталог существует под именем самого выражения.
            if (result.isEmpty() && !variable && source instanceof StaticFeatureAccess staticAccess
                && staticAccess.getName() != null)
            {
                String path = commonModulePath(staticAccess.getName());
                if (project.getFile(path).exists())
                    result.put(path, commonModuleLabel(staticAccess.getName()));
            }
            return result;
        }

        private static List<TypeItem> types(XtextResource resource, com._1c.g5.v8.dt.bsl.model.Expression expression)
        {
            if (!expression.getTypes().isEmpty())
                return new ArrayList<>(expression.getTypes());
            TypesComputer computer = resource.getResourceServiceProvider().get(TypesComputer.class);
            Environmental owner = EcoreUtil2.getContainerOfType(expression, Environmental.class);
            Environments environments = owner == null ? null : owner.environments();
            if (computer == null || environments == null)
                return List.of();
            List<TypeItem> computed = computer.computeTypes(expression, environments);
            return computed == null ? List.of() : computed;
        }

        /** Поднимается от типа или признака к объекту метаданных-владельцу и добавляет его модуль. */
        private static void addOwnerModule(Map<String, String> result, EObject object, XtextResource resource)
        {
            if (object == null)
                return;
            String file = null;
            for (EObject current = EcoreUtil.resolve(object, resource); current != null; current = current.eContainer())
            {
                if (current instanceof MdValueManagerType)
                    file = "ValueManagerModule.bsl"; //$NON-NLS-1$
                else if (current instanceof MdManagerType)
                    file = "ManagerModule.bsl"; //$NON-NLS-1$
                else if (current instanceof MdObjectType)
                    file = "ObjectModule.bsl"; //$NON-NLS-1$
                else if (current instanceof MdRecordSetType)
                    file = "RecordSetModule.bsl"; //$NON-NLS-1$
                else if (current instanceof CommonModule common)
                {
                    if (common.getName() != null)
                        result.put(commonModulePath(common.getName()), commonModuleLabel(common.getName()));
                    return;
                }
                else if (current instanceof MdObject mdObject)
                {
                    if (file != null && mdObject.getName() != null)
                        addMdModule(result, mdObject.eClass().getName(), mdObject.getName(), file);
                    return;
                }
            }
        }

        /** Запасной путь, когда тип не привёл к объекту метаданных: имя типа модели {@code CatalogManager.Имя}. */
        private static void addModuleByTypeName(Map<String, String> result, String typeName)
        {
            if (typeName == null)
                return;
            if (typeName.startsWith(COMMON_MODULE_TYPE_PREFIX))
            {
                String name = typeName.substring(COMMON_MODULE_TYPE_PREFIX.length());
                result.put(commonModulePath(name), commonModuleLabel(name));
                return;
            }
            Matcher matcher = MD_TYPE_NAME.matcher(typeName);
            if (!matcher.matches())
                return;
            String file = switch (matcher.group(2))
            {
                case "ValueManager" -> "ValueManagerModule.bsl"; //$NON-NLS-1$ //$NON-NLS-2$
                case "Manager" -> "ManagerModule.bsl"; //$NON-NLS-1$ //$NON-NLS-2$
                case "Object" -> "ObjectModule.bsl"; //$NON-NLS-1$ //$NON-NLS-2$
                default -> "RecordSetModule.bsl"; //$NON-NLS-1$
            };
            addMdModule(result, matcher.group(1), matcher.group(3), file);
        }

        private static void addMdModule(Map<String, String> result, String mdClass, String name, String file)
        {
            String folder = MdTypeMapping.anyToFolder(mdClass);
            if (folder == null)
                return;
            String moduleRu = MdTypeMapping.bslFilenameToModuleRu(file);
            result.put("src/" + folder + "/" + name + "/" + file, //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                MdTypeMapping.ru(mdClass) + "." + name + (moduleRu == null ? "" : "." + moduleRu)); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        private static String commonModulePath(String name)
        {
            return "src/CommonModules/" + name + "/Module.bsl"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static String commonModuleLabel(String name)
        {
            return "ОбщийМодуль." + name; //$NON-NLS-1$
        }

        /** Имена параметров: имя переменной из вызова, иначе «ПараметрN»; повторы получают номер. */
        private static List<String> parameterNames(Invocation invocation)
        {
            List<String> names = new ArrayList<>();
            Set<String> used = new LinkedHashSet<>();
            int index = 1;
            for (com._1c.g5.v8.dt.bsl.model.Expression param : invocation.getParams())
            {
                String name = param instanceof StaticFeatureAccess staticAccess && staticAccess.getName() != null
                    ? staticAccess.getName() : "Параметр" + index; //$NON-NLS-1$
                String unique = name;
                for (int n = 2; !used.add(unique.toLowerCase()); n++)
                    unique = name + n;
                names.add(unique);
                index++;
            }
            return names;
        }

        /**
         * Типы фактических аргументов для описания метода: по одной строке на параметр, составной
         * тип — через запятую. Тип не вычислился — «Произвольный».
         */
        private static List<String> parameterTypes(XtextResource resource, Invocation invocation)
        {
            List<String> result = new ArrayList<>();
            for (com._1c.g5.v8.dt.bsl.model.Expression param : invocation.getParams())
            {
                Set<String> names = new LinkedHashSet<>();
                if (param != null)
                {
                    for (TypeItem type : types(resource, param))
                    {
                        String name = McoreUtil.getTypeNameRu(type);
                        if (name == null || name.isBlank())
                            name = McoreUtil.getTypeName(type);
                        if (name != null && !name.isBlank())
                            names.add(name);
                    }
                }
                result.add(names.isEmpty() ? "Произвольный" : String.join(", ", names)); //$NON-NLS-1$ //$NON-NLS-2$
            }
            return result;
        }

        private record Target(IFile file, String label, String name, List<String> params, List<String> paramTypes,
            boolean function)
        {
            /** Описание метода с типами параметров; параметров нет — пусто. */
            String description(String delimiter)
            {
                if (params.isEmpty())
                    return ""; //$NON-NLS-1$
                // Строка «//.» обязательна: без текста перед «Параметры:» конфигуратор не распознаёт
                // описание параметров.
                StringBuilder text = new StringBuilder("//.").append(delimiter) //$NON-NLS-1$
                    .append("// Параметры:").append(delimiter); //$NON-NLS-1$
                for (int i = 0; i < params.size(); i++)
                    text.append("//  ").append(params.get(i)).append(" - ").append(paramTypes.get(i)) //$NON-NLS-1$ //$NON-NLS-2$
                        .append(delimiter);
                return text.toString();
            }
        }

        private static final class Proposal implements ICompletionProposal
        {
            private final Target target;
            private final Image icon;

            Proposal(Target target, Image icon)
            {
                this.target = target;
                this.icon = icon;
            }

            @Override
            public void apply(IDocument ignored)
            {
                NavigationHistoryScope.runFromActiveEditor(() -> {
                    try
                    {
                        IFile file = target.file();
                        if (!file.exists())
                        {
                            // Так же недостающий модуль создаёт сама EDT (OpenHelper.getFile): пустой файл.
                            file.create(new java.io.ByteArrayInputStream(new byte[0]), true, new org.eclipse.core.runtime.NullProgressMonitor());
                        }
                        // Тот же путь, что у «Перейти к определению»: редактор объекта со страницей модуля.
                        GoToDefinition.editBslModule(Global.getActivePage(), file, this::insert);
                    }
                    catch (Exception e)
                    {
                        // Правка не применена — метод не создан.
                    }
                });
            }

            private void insert(XtextEditor editor)
            {
                IDocument document = editor.getDocument();
                if (!editor.isEditable() || document == null)
                    return;
                String delimiter = org.eclipse.jface.text.TextUtilities.getDefaultLineDelimiter(document);
                String keyword = target.function() ? "Функция" : "Процедура"; //$NON-NLS-1$ //$NON-NLS-2$
                // Описание входит в «шапку», чтобы каретка считалась от конца строки заголовка.
                String header = target.description(delimiter) + keyword + " " + target.name() + "(" //$NON-NLS-1$ //$NON-NLS-2$
                    + String.join(", ", target.params()) + ") Экспорт" + delimiter; //$NON-NLS-1$ //$NON-NLS-2$
                String body = target.function() ? "\tВозврат Неопределено;" : "\t"; //$NON-NLS-1$ //$NON-NLS-2$
                String method = header + body + delimiter + (target.function() ? "КонецФункции" : "КонецПроцедуры"); //$NON-NLS-1$ //$NON-NLS-2$
                try
                {
                    int[] place = insertionPlace(document);
                    int offset = place[1];
                    String lead = ""; //$NON-NLS-1$
                    int replaced = 0;
                    String insertion;
                    if (place[0] == AFTER_METHOD)
                    {
                        lead = delimiter + delimiter;
                        insertion = lead + method;
                    }
                    else if (place[0] == BEFORE_STATEMENT)
                        insertion = method + delimiter + delimiter;
                    else
                    {
                        lead = offset == 0 ? "" : delimiter + delimiter; //$NON-NLS-1$
                        insertion = lead + method + delimiter;
                        replaced = document.getLength() - offset;
                    }
                    document.replace(offset, replaced, insertion);
                    // Каретка — в тело метода, сразу за отступом.
                    editor.selectAndReveal(offset + lead.length() + header.length() + 1, 0);
                }
                catch (org.eclipse.jface.text.BadLocationException e)
                {
                    // Вставка не удалась — документ не изменён.
                }
            }

            private static final int AFTER_METHOD = 0;
            private static final int BEFORE_STATEMENT = 1;
            private static final int AT_END = 2;

            /**
             * Место вставки: {@code [вид, смещение]}. После последнего экспортного метода (без них —
             * последнего метода): так новый метод остаётся в той же области и под тем же условием
             * компиляции. Методов нет — перед первым оператором модуля, иначе в конец текста.
             */
            private static int[] insertionPlace(IDocument document) throws org.eclipse.jface.text.BadLocationException
            {
                int[] place = !(document instanceof IXtextDocument xtextDocument) ? null
                    : xtextDocument.readOnly((IUnitOfWork<int[], XtextResource>) resource ->
                    {
                        if (resource.getContents().isEmpty()
                            || !(resource.getContents().get(0) instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                            return null;
                        ICompositeNode anchor = null;
                        boolean anchorExport = false;
                        for (com._1c.g5.v8.dt.bsl.model.Method method : module.allMethods())
                        {
                            ICompositeNode node = method == null ? null : NodeModelUtils.findActualNodeFor(method);
                            if (node == null || anchorExport && !method.isExport())
                                continue;
                            if (anchor == null || method.isExport() && !anchorExport
                                || node.getEndOffset() > anchor.getEndOffset())
                            {
                                anchor = node;
                                anchorExport = method.isExport();
                            }
                        }
                        if (anchor != null)
                            return new int[] { AFTER_METHOD, anchor.getEndOffset() };
                        if (module.getStatements().isEmpty())
                            return null;
                        ICompositeNode node = NodeModelUtils.findActualNodeFor(module.getStatements().get(0));
                        return node == null ? null : new int[] { BEFORE_STATEMENT, node.getOffset() };
                    });
                if (place == null)
                    return new int[] { AT_END, document.get().stripTrailing().length() };
                int line = document.getLineOfOffset(place[1]);
                // После метода — в конец его строки (за возможный комментарий), перед оператором — в начало строки.
                place[1] = place[0] == AFTER_METHOD
                    ? document.getLineOffset(line) + document.getLineInformation(line).getLength()
                    : document.getLineOffset(line);
                return place;
            }

            @Override
            public String getDisplayString()
            {
                return "Создать метод «" + target.name() + "» в модуле «" + target.label() + "»" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + (target.file().exists() ? "" : " (модуль будет создан)"); //$NON-NLS-1$ //$NON-NLS-2$
            }

            @Override
            public String getAdditionalProposalInfo()
            {
                return "Добавить экспортную " + (target.function() ? "функцию" : "процедуру") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " в целевой модуль и перейти к ней." + Global.pluginSignForTooltip(); //$NON-NLS-1$
            }

            @Override
            public Image getImage()
            {
                return icon;
            }

            @Override
            public Point getSelection(IDocument document)
            {
                return null;
            }

            @Override
            public IContextInformation getContextInformation()
            {
                return null;
            }
        }
    }

    /**
     * issue #862: «Заменить на функцию» для «Процедура не может возвращать значение» и
     * «Заменить на процедуру» для «Оператор 'Возврат' в функции должен возвращать определенное значение»
     * и «Функция должна возвращать значение».
     * Проблемы — legacy-проверка EDT: код аннотации короткий SU…, поэтому штатный
     * {@code @Fix} по коду валидатора их не находит — только живое предложение здесь.
     */
    private static final class MethodKindFix extends AbstractExternalQuickfixProvider
    {
        /** Идентификатор проверки: префикс {@code bsl-legacy-} плюс имя метода {@code BslJavaValidator}. */
        private static final String CHECK_ID = "bsl-legacy-check-return-statement"; //$NON-NLS-1$
        private static final String FUNCTION_CHECK_ID =
            "bsl-legacy-check-method-for-statements-after-return"; //$NON-NLS-1$
        private static final String FUNCTION_CODE = "function-should-return-value"; //$NON-NLS-1$
        /** Коды тех же проблем в самом валидаторе — на случай, когда реестр не подменил их коротким. */
        private static final Set<String> VALIDATOR_CODES =
            Set.of("procedure-return-value", "return-without-expression"); //$NON-NLS-1$ //$NON-NLS-2$

        static ICompletionProposal proposal(XtextAnnotation annotation, Image icon)
        {
            Issue issue = annotation.getIssue();
            IXtextDocument document = annotation.getDocument();
            if (issue == null || document == null || issue.getOffset() == null || issue.getCode() == null)
                return null;
            int offset = issue.getOffset();
            String code = issue.getCode();
            try
            {
                com._1c.g5.v8.dt.bsl.model.Method method = ContentAssistSessionReloader.readOnlyPeekAst(document,
                    (IUnitOfWork<com._1c.g5.v8.dt.bsl.model.Method, XtextResource>) resource -> {
                        if (resource == null || resource.getParseResult() == null)
                            return null;
                        ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
                        EObject element = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
                        if (!isReturnCheck(resource, code, element instanceof com._1c.g5.v8.dt.bsl.model.Function))
                            return null;
                        com._1c.g5.v8.dt.bsl.model.Method target =
                            method(element);
                        boolean available = edit(target) != null;
                        return available ? target : null;
                    });
                return method == null ? null : new Proposal(document, issue, method.getName(),
                    method instanceof com._1c.g5.v8.dt.bsl.model.Procedure, icon);
            }
            catch (RuntimeException e)
            {
                // Документ или аннотация уже недоступны — исправление не предлагается.
                return null;
            }
        }

        private static boolean isReturnCheck(XtextResource resource, String code, boolean onFunction)
        {
            if (onFunction ? FUNCTION_CODE.equals(code) : VALIDATOR_CODES.contains(code))
                return true;
            URI uri = resource.getURI();
            if (uri == null || !uri.isPlatformResource())
                return false;
            IProject project = ResourcesPlugin.getWorkspace().getRoot()
                .getFile(new Path(uri.toPlatformString(true))).getProject();
            ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
            CheckUid uid = repository == null ? null : repository.getUidForShortUid(code, project);
            return uid != null && (onFunction ? FUNCTION_CHECK_ID : CHECK_ID).equals(uid.getCheckId());
        }

        /**
         * Метод для исправления: функция без возврата либо метод с ошибочным оператором «Возврат».
         * Остальные проблемы тех же проверок (недостижимый код, «Возврат» вне метода) отсеиваются.
         */
        private static com._1c.g5.v8.dt.bsl.model.Method method(EObject element)
        {
            if (element instanceof com._1c.g5.v8.dt.bsl.model.Function function)
                return function;
            com._1c.g5.v8.dt.bsl.model.ReturnStatement statement =
                EcoreUtil2.getContainerOfType(element, com._1c.g5.v8.dt.bsl.model.ReturnStatement.class);
            com._1c.g5.v8.dt.bsl.model.Method method = statement == null ? null
                : EcoreUtil2.getContainerOfType(statement, com._1c.g5.v8.dt.bsl.model.Method.class);
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Procedure)
                return statement.getExpression() != null ? method : null;
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Function)
                return statement.getExpression() == null ? method : null;
            return null;
        }

        /** Смещения берутся из модели узлов: свёртки редактора на них не влияют. */
        private static TextEdit edit(com._1c.g5.v8.dt.bsl.model.Method method)
        {
            if (method == null || method.getName() == null)
                return null;
            boolean toFunction = method instanceof com._1c.g5.v8.dt.bsl.model.Procedure;
            List<com._1c.g5.v8.dt.bsl.model.ReturnStatement> returns =
                EcoreUtil2.getAllContentsOfType(method, com._1c.g5.v8.dt.bsl.model.ReturnStatement.class);
            // Значения возврата не выбрасываем: функция, где они есть, процедурой не становится.
            if (!toFunction && returns.stream().anyMatch(statement -> statement.getExpression() != null))
                return null;
            ICompositeNode methodNode = NodeModelUtils.findActualNodeFor(method);
            if (methodNode == null)
                return null;
            for (INode node : methodNode.getAsTreeIterable())
            {
                if (BslSyntaxErrors.message(node) != null)
                    return null;
            }
            String ruStart = toFunction ? "Процедура" : "Функция"; //$NON-NLS-1$ //$NON-NLS-2$
            String enStart = toFunction ? "Procedure" : "Function"; //$NON-NLS-1$ //$NON-NLS-2$
            String ruEnd = toFunction ? "КонецПроцедуры" : "КонецФункции"; //$NON-NLS-1$ //$NON-NLS-2$
            String enEnd = toFunction ? "EndProcedure" : "EndFunction"; //$NON-NLS-1$ //$NON-NLS-2$
            // Только ключевые слова самого метода, не вложенных операторов.
            ILeafNode start = null;
            ILeafNode end = null;
            for (ILeafNode leaf : methodNode.getLeafNodes())
            {
                if (leaf.isHidden() || NodeModelUtils.findActualSemanticObjectFor(leaf) != method)
                    continue;
                String text = leaf.getText();
                if (start == null && (ruStart.equalsIgnoreCase(text) || enStart.equalsIgnoreCase(text)))
                    start = leaf;
                else if (ruEnd.equalsIgnoreCase(text) || enEnd.equalsIgnoreCase(text))
                    end = leaf;
            }
            if (start == null || end == null)
                return null;
            org.eclipse.text.edits.MultiTextEdit edits = new org.eclipse.text.edits.MultiTextEdit();
            edits.addChild(new org.eclipse.text.edits.ReplaceEdit(start.getOffset(), start.getLength(),
                sameCase(start.getText(), enStart.equalsIgnoreCase(start.getText())
                    ? (toFunction ? "Function" : "Procedure") : (toFunction ? "Функция" : "Процедура")))); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            // В функции «Возврат;» без значения — ошибка, поэтому дополняем.
            for (com._1c.g5.v8.dt.bsl.model.ReturnStatement statement : returns)
            {
                if (!toFunction || statement.getExpression() != null)
                    continue;
                ICompositeNode node = NodeModelUtils.findActualNodeFor(statement);
                ILeafNode keyword = null;
                if (node != null)
                {
                    for (ILeafNode leaf : node.getLeafNodes())
                    {
                        if (!leaf.isHidden())
                        {
                            keyword = leaf;
                            break;
                        }
                    }
                }
                if (keyword == null)
                    return null;
                edits.addChild(new org.eclipse.text.edits.InsertEdit(keyword.getEndOffset(),
                    "Return".equalsIgnoreCase(keyword.getText()) ? " Undefined" : " Неопределено")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            edits.addChild(new org.eclipse.text.edits.ReplaceEdit(end.getOffset(), end.getLength(),
                sameCase(end.getText(), enEnd.equalsIgnoreCase(end.getText())
                    ? (toFunction ? "EndFunction" : "EndProcedure") : (toFunction ? "КонецФункции" : "КонецПроцедуры")))); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            return edits;
        }

        /** Регистр замены — как у исходного слова, если оно целиком в одном регистре. */
        private static String sameCase(String original, String replacement)
        {
            if (original.equals(original.toUpperCase(java.util.Locale.ROOT)))
                return replacement.toUpperCase(java.util.Locale.ROOT);
            if (original.equals(original.toLowerCase(java.util.Locale.ROOT)))
                return replacement.toLowerCase(java.util.Locale.ROOT);
            return replacement;
        }

        private static final class Proposal implements ICompletionProposal
        {
            private final IXtextDocument document;
            private final Issue issue;
            private final String name;
            private final boolean toFunction;
            private final Image icon;

            Proposal(IXtextDocument document, Issue issue, String name, boolean toFunction, Image icon)
            {
                this.document = document;
                this.issue = issue;
                this.name = name;
                this.toFunction = toFunction;
                this.icon = icon;
            }

            @Override
            public void apply(IDocument target)
            {
                if (target != document)
                    return;
                try
                {
                    // Штатное применение с поддержкой отмены, как ModuleAccessibilityAtClientFix.LiveProposal.
                    new ExternalQuickfixModification<EObject>(issue, EObject.class, element -> {
                        // Аннотация могла устареть, пока список исправлений был открыт.
                        com._1c.g5.v8.dt.bsl.model.Method current = method(element);
                        return current != null && name.equals(current.getName())
                            && toFunction == current instanceof com._1c.g5.v8.dt.bsl.model.Procedure
                            ? edit(current) : null;
                    }).apply(new org.eclipse.xtext.ui.editor.model.edit.IModificationContext() {
                        @Override
                        public IXtextDocument getXtextDocument()
                        {
                            return document;
                        }

                        @Override
                        public IXtextDocument getXtextDocument(URI uri)
                        {
                            return document;
                        }
                    });
                }
                catch (Exception e)
                {
                    // Исправление не применено — документ остался прежним.
                }
            }

            @Override
            public String getDisplayString()
            {
                return toFunction ? "Заменить на функцию" : "Заменить на процедуру"; //$NON-NLS-1$ //$NON-NLS-2$
            }

            @Override
            public String getAdditionalProposalInfo()
            {
                return (toFunction
                    ? "Сделать «" + name + "» функцией. Операторы «Возврат» без значения " //$NON-NLS-1$ //$NON-NLS-2$
                        + "дополняются значением «Неопределено»." //$NON-NLS-1$
                    : "Сделать «" + name + "» процедурой.") + Global.pluginSignForTooltip(); //$NON-NLS-1$ //$NON-NLS-2$
            }

            @Override
            public Image getImage()
            {
                return icon;
            }

            @Override
            public Point getSelection(IDocument target)
            {
                return null;
            }

            @Override
            public IContextInformation getContextInformation()
            {
                return null;
            }
        }
    }

    static ICompletionProposal[] proposalsForAnnotation(Annotation annotation, ISourceViewer viewer,
        ICompletionProposal[] nonSpellingFallback)
    {
        return proposalsForAnnotation(annotation, viewer, nonSpellingFallback, false);
    }

    /**
     * @param keepExistingSimilarName не пересчитывать «Заменить на …»: вариант уже найден
     *        фоновым расчётом подсказки. Повторный подбор из {@code fillToolBar}
     *        (показ и наведение указателя на тултип) идёт в UI-потоке и часто пустой —
     *        гиперссылка пропадала, хотя в исходном списке была.
     */
    private static ICompletionProposal[] proposalsForAnnotation(Annotation annotation, ISourceViewer viewer,
        ICompletionProposal[] nonSpellingFallback, boolean keepExistingSimilarName)
    {
        if (BslQueryLiteralSupport.isLiveQueryAnnotation(annotation))
            return BslQueryLiteralSupport.liveQueryProposals(annotation);
        if (annotation instanceof SpellingAnnotation sa
            && sa.getSpellingProblem() instanceof ModuleProblem mp)
        {
            ICompletionProposal[] fromProblem = mp.getProposals();
            return fromProblem != null ? fromProblem : new ICompletionProposal[0];
        }
        ICompletionProposal[] incoming = nonSpellingFallback != null ? nonSpellingFallback
            : new ICompletionProposal[0];
        ICompletionProposal[] existingSimilar = keepExistingSimilarName ? issue176Proposals(incoming)
            : new ICompletionProposal[0];
        ICompletionProposal[] base = withoutIssue176Proposals(incoming);
        base = Arrays.stream(base).filter(proposal -> !(proposal instanceof FormCollectionSuppression))
            .toArray(ICompletionProposal[]::new);
        // Свои "Заменить на '...'" визуально должны выглядеть как штатные исправления -
        // берём иконку у любого уже существующего предложения в этом же списке.
        Image fallbackIcon = null;
        for (ICompletionProposal p : base)
        {
            if (p != null && p.getImage() != null)
            {
                fallbackIcon = p.getImage();
                break;
            }
        }
        if (annotation instanceof XtextAnnotation liveAnnotation)
        {
            base = ModuleAccessibilityAtClientFix.withLiveProposal(base, liveAnnotation, fallbackIcon);
            base = FormModuleMissingPragmaFix.withLiveProposal(base, liveAnnotation, fallbackIcon);
            FormCollectionSuppression suppression = FormCollectionSuppression.from(liveAnnotation, fallbackIcon);
            if (suppression != null)
            {
                base = Arrays.copyOf(base, base.length + 1);
                base[base.length - 1] = suppression;
            }
        }
        if (annotation instanceof XtextAnnotation createAnnotation)
        {
            for (ICompletionProposal create : CreateMethodFix.proposals(createAnnotation, fallbackIcon))
            {
                base = Arrays.copyOf(base, base.length + 1);
                base[base.length - 1] = create;
            }
            ICompletionProposal methodKind = MethodKindFix.proposal(createAnnotation, fallbackIcon);
            if (methodKind != null)
            {
                base = Arrays.copyOf(base, base.length + 1);
                base[base.length - 1] = methodKind;
            }
            ICompletionProposal addParameter =
                CreateParameterQuickfixProvider.addParameterProposal(createAnnotation, fallbackIcon);
            if (addParameter != null)
            {
                base = Arrays.copyOf(base, base.length + 1);
                base[base.length - 1] = addParameter;
            }
            base = appendProposals(base, DocumentedCompositionProposal.proposals(createAnnotation, fallbackIcon));
            for (var kind : BslExpectedTypeQuickFix.Kind.values())
            {
                if (Arrays.stream(base).anyMatch(p -> p != null && kind.title.equals(p.getDisplayString())))
                    continue;
                var editType = BslExpectedTypeQuickFix.proposal(createAnnotation, fallbackIcon, kind);
                if (editType != null)
                    base = appendProposals(base, new ICompletionProposal[] {editType});
            }
        }
        if (existingSimilar.length > 0)
            return appendProposals(base, existingSimilar);
        ICompletionProposal extra = null;
        if (annotation instanceof XtextAnnotation xa)
            extra = similarNameProposalForUnresolvedReference(xa, fallbackIcon, false);
        else if (annotation instanceof MarkerAnnotation ma)
            extra = similarNameProposalForIrUnknownWord(ma.getMarker(), viewer, fallbackIcon);
        if (extra != null)
        {
            ICompletionProposal[] withExtra = Arrays.copyOf(base, base.length + 1);
            withExtra[base.length] = extra;
            return withExtra;
        }
        return base;
    }

    private static final class FormCollectionSuppression implements ICompletionProposal
    {
        private final Image icon;
        private final URI sourceModule;
        private final URI formModule;

        private FormCollectionSuppression(Image icon, URI sourceModule, URI formModule)
        {
            this.icon = icon;
            this.sourceModule = sourceModule;
            this.formModule = formModule;
        }

        static FormCollectionSuppression from(XtextAnnotation annotation, Image icon)
        {
            return fromIssue(annotation.getIssue(), icon);
        }

        private static FormCollectionSuppression fromIssue(Issue issue, Image icon)
        {
            if (issue == null || !ComfortCheckIds.FormMemberCollection.matchesProblem(issue.getMessage()))
                return null;
            String[] data = issue.getData();
            if (data == null || data.length != 2 || !ComfortCheckIds.FORM_SUPPRESSION_MODULE_DATA.equals(data[0])
                || data[1] == null)
                return null;
            try
            {
                URI formModule = URI.createURI(data[1]).trimFragment();
                if (!ForeignModuleModel.isBslResource(formModule))
                    return null;
                URI source = issue.getUriToProblem();
                return new FormCollectionSuppression(icon, source == null ? null : source.trimFragment(), formModule);
            }
            catch (IllegalArgumentException invalidUri)
            {
                return null;
            }
        }

        @Override
        public void apply(IDocument document)
        {
            applyTo(document, (uri, ready) ->
            {
                if (!GoToDefinition.editBslModule(Global.getActivePage(), ForeignModuleModel.fileOf(uri), editor ->
                    {
                        if (!editor.isEditable())
                        {
                            moduleUnavailable();
                            return;
                        }
                        editor.selectAndReveal(0, 0);
                        ready.accept(editor.getDocument());
                    }))
                    moduleUnavailable();
            }, BslFormDynamicNames::refreshSuppressionAfterSave);
        }

        private static void moduleUnavailable()
        {
            ToastNotification.show("Комфорт", "Не удалось открыть модуль формы для редактирования", 4_000); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private void applyTo(IDocument document, BiConsumer<URI, Consumer<IDocument>> openModule,
            BiConsumer<URI, URI> refreshAfterSave)
        {
            if (formModule.equals(sourceModule))
                insertSuppression(document);
            else
                openModule.accept(formModule, target ->
                {
                    if (insertSuppression(target) && sourceModule != null)
                        refreshAfterSave.accept(formModule, sourceModule);
                });
        }

        private static boolean insertSuppression(IDocument target)
        {
            if (target == null || target.get().lines().anyMatch(ComfortCheckIds::isFormMemberSuppression))
                return false;
            String delimiter = org.eclipse.jface.text.TextUtilities.getDefaultLineDelimiter(target);
            try
            {
                target.replace(0, 0, "//@skip-check " + ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER + delimiter); //$NON-NLS-1$
                return true;
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return false;
            }
        }

        @Override
        public String getDisplayString()
        {
            return "Подавить проверки элементов, команд и реквизитов этой формы";
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Вставить директиву подавления в начало модуля формы." + Global.pluginSignForTooltip();
        }

        @Override
        public Image getImage()
        {
            return icon;
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return null;
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }
    }

    private record DocumentedCompositionProposal(XtextAnnotation annotation, Image icon, ProposalTarget target, Kind kind)
        implements ICompletionProposal
    {
        private static final String OPEN_FIELD = "* -"; //$NON-NLS-1$

        private enum Kind { OPEN, ADD }

        private record CommentInsertion(int offset, String text, int selectionLength)
        {
            int selectionOffset()
            {
                return offset + text.length() - selectionLength;
            }
        }

        private record CommentInsertions(CommentInsertion open, CommentInsertion add)
        {
            CommentInsertion forKind(Kind kind)
            {
                return kind == Kind.OPEN ? open : add;
            }
        }

        private record ProposalTarget(DynamicFeatureAccessComputerHook.OpenConstructorLocation location,
            String member, String fieldType, CommentInsertions localInsertions) {}

        static ICompletionProposal[] proposals(XtextAnnotation annotation, Image icon)
        {
            var target = findTarget(annotation, false);
            if (target == null)
                return new ICompletionProposal[0];
            var insertions = target.localInsertions();
            if (insertions == null && !target.location().documentedFields())
            {
                if (Display.getCurrent() != null)
                    return new ICompletionProposal[0];
                insertions = readExternalComment(target);
                if (insertions == null)
                    return new ICompletionProposal[0];
            }
            List<ICompletionProposal> proposals = new ArrayList<>(2);
            if (insertions == null || insertions.open() != null)
                proposals.add(new DocumentedCompositionProposal(annotation, icon, target, Kind.OPEN));
            if (insertions == null || insertions.add() != null)
                proposals.add(new DocumentedCompositionProposal(annotation, icon, target, Kind.ADD));
            return proposals.toArray(ICompletionProposal[]::new);
        }

        private static CommentInsertions readExternalComment(ProposalTarget target)
        {
            var location = target.location();
            try
            {
                var services = IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(location.module());
                var parser = services == null ? null : services.get(IParser.class);
                String source = parser == null ? null : BslModuleMethodResolver.moduleText(ForeignModuleModel.fileOf(location.module()));
                if (source != null && parser.parse(new StringReader(source)).getRootASTElement() instanceof Module module)
                    return commentInsertions(new Document(source), module, services, location, target.member(), target.fieldType());
                return null;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
            {
                throw canceled;
            }
            catch (BadLocationException | RuntimeException | LinkageError failure)
            {
                return null;
            }
        }

        private static ProposalTarget findTarget(XtextAnnotation annotation, boolean calculateAssignment)
        {
            Issue issue = annotation.getIssue();
            IXtextDocument document = annotation.getDocument();
            if (issue == null || document == null || issue.getCode() == null
                || issue.getOffset() == null || issue.getLength() == null)
                return null;
            return ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                if (resource == null || resource.getParseResult() == null)
                    return null;
                ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), issue.getOffset());
                if (leaf == null || leaf.getOffset() != issue.getOffset() || leaf.getLength() != issue.getLength()
                    || !(findFeatureAccessForNameLeaf(leaf) instanceof DynamicFeatureAccess access))
                    return null;
                IProject project = projectOf(resource);
                ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
                CheckUid uid = project == null || repository == null ? null
                    : repository.getUidForShortUid(issue.getCode(), project);
                if (!new CheckUid(ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY, "tormozit.comfort.checks").equals(uid))
                    return null;
                boolean background = Display.getCurrent() == null;
                var target = DynamicFeatureAccessComputerHook.openConstructorForFix(access, background);
                if (target == null)
                    return null;
                boolean local = target.module().equals(resource.getURI());
                String member = access.getName();
                String fieldType = local || target.documentedFields() || calculateAssignment
                    ? fieldType(resource, document, leaf.getEndOffset(), access, calculateAssignment) : null;
                CommentInsertions insertions = local ? commentInsertions(document, resource, target, member, fieldType) : null;
                Global.tempLog("bsl-open-structure-fix", "module=" + resource.getURI() + " member=" + access.getName()
                    + " method=" + target.method() + " constructorModule=" + target.module() + " local=" + local
                    + " assignmentTarget=" + (access.eContainer() instanceof SimpleStatement s && s.getLeft() == access)
                    + " calculateAssignment=" + calculateAssignment + " fieldType=" + fieldType + " insertions=" + insertions);
                return local && insertions == null ? null : new ProposalTarget(target, member, fieldType, insertions);
            });
        }

        private static String fieldType(XtextResource resource, IDocument document, int wordEnd,
            DynamicFeatureAccess access, boolean calculateAssignment)
        {
            try
            {
                return BslExpectedTypePremiums.propertyTypeForComment(resource, document, wordEnd, access, calculateAssignment);
            }
            catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
            {
                throw canceled;
            }
            catch (Exception | LinkageError failure)
            {
                Global.tempLog("bsl-open-structure-fix", "module=" + resource.getURI() + " offset=" + wordEnd
                    + " fieldTypeError=" + failure);
                return null;
            }
        }

        private static CommentInsertions commentInsertions(IDocument document, XtextResource resource,
            DynamicFeatureAccessComputerHook.OpenConstructorLocation target, String member, String fieldType)
            throws BadLocationException
        {
            if (resource == null || !target.module().equals(resource.getURI()) || resource.getParseResult() == null
                || !(resource.getParseResult().getRootASTElement() instanceof Module module))
                return null;
            return commentInsertions(document, module, resource.getResourceServiceProvider(), target, member, fieldType);
        }

        private static CommentInsertions commentInsertions(IDocument document, Module module, IResourceServiceProvider services,
            DynamicFeatureAccessComputerHook.OpenConstructorLocation target, String member, String fieldType)
            throws BadLocationException
        {
            com._1c.g5.v8.dt.bsl.model.Method constructor = null;
            for (var method : module.allMethods())
            {
                if (!target.method().equalsIgnoreCase(method.getName()))
                    continue;
                if (constructor != null || target.returnValue()
                    && !(method instanceof com._1c.g5.v8.dt.bsl.model.Function))
                    return null;
                constructor = method;
            }
            if (constructor == null || services == null)
                return null;
            var kind = target.kind();
            var provider = services.get(BslMultiLineCommentDocumentationProvider.class);
            if (provider == null)
                return null;
            List<INode> nodes = provider.getDocumentationNodes(constructor);
            if (nodes.isEmpty())
                return null;
            List<String> lines = nodes.stream().map(node -> node.getText().stripTrailing()).toList();
            // Этот же разбор сохраняет пустое имя свойства при расчёте полноты структуры.
            var comment = BslCommentUtils.parseTemplateComment(lines, constructor, true);
            var documented = kind.documentedTypeRange(comment, target.path(), target.returnValue());
            if (documented == null)
                return null;
            var type = documented.definition();
            var fields = type.getFieldDefinitionExtension();
            if (fields.stream().anyMatch(BslStructureInsertCommentTypes.OpenReturnKind::isOpenField))
                return null;

            int typeLine = type.getLineNumber();
            if (typeLine < 0 || typeLine >= lines.size())
                return null;
            int last = Math.min(lines.size(), documented.nextLine()) - 1;
            for (var section : new BslDocumentationComment.Section[] {
                comment.getParametersSection(), comment.getReturnSection(), comment.getExampleSection(),
                comment.getCallOptionsSection() })
            {
                if (section != null && section.getLineNumber() > typeLine)
                    last = Math.min(last, section.getLineNumber() - 1);
            }
            while (last > typeLine && lines.get(last).equals("//"))
                last--;
            String prefix;
            if (fields.isEmpty())
            {
                if (!target.path().isEmpty())
                    return null;
                String typeText = lines.get(typeLine);
                int start = 2;
                while (start < typeText.length() && Character.isWhitespace(typeText.charAt(start)))
                    start++;
                prefix = typeText.substring(0, start) + "  ";
            }
            else
            {
                int fieldIndex = fields.get(0).getLineNumber();
                if (fieldIndex <= typeLine || fields.stream().mapToInt(field -> field.getLineNumber()).max().orElseThrow() > last)
                    return null;
                String fieldLine = lines.get(fieldIndex);
                int star = fieldLine.indexOf('*');
                if (star < 0)
                    return null;
                int lastStar = star;
                while (lastStar + 1 < fieldLine.length() && fieldLine.charAt(lastStar + 1) == '*')
                    lastStar++;
                prefix = fieldLine.substring(0, lastStar);
            }
            int commentOffset = nodes.get(last).getOffset();
            IRegion line = document.getLineInformationOfOffset(commentOffset);
            String indent = document.get(line.getOffset(), commentOffset - line.getOffset());
            if (!indent.isBlank() || !document.get(commentOffset, line.getOffset() + line.getLength() - commentOffset)
                .stripTrailing().equals(lines.get(last)))
                return null;
            String delimiter = document.getLineDelimiter(document.getLineOfOffset(commentOffset));
            if (delimiter == null)
                return null;
            int offset = line.getOffset() + line.getLength();
            int propertyLine = last + 1;
            String openField = prefix + OPEN_FIELD;
            CommentInsertion open = appendsField(lines, propertyLine, openField, constructor, target, null, false)
                ? new CommentInsertion(offset, delimiter + indent + openField, OPEN_FIELD.length()) : null;
            CommentInsertion add = null;
            if (!fields.isEmpty() && member != null && !member.isBlank()
                && fields.stream().noneMatch(field -> member.equalsIgnoreCase(field.getName())))
            {
                String namedField = prefix + "* " + member + " -" + (fieldType == null ? "" : " " + fieldType);
                if (appendsField(lines, propertyLine, namedField, constructor, target, member, fieldType != null))
                    add = new CommentInsertion(offset, delimiter + indent + namedField, 0);
            }
            Global.tempLog("bsl-open-structure-fix", "module=" + target.module() + " method=" + target.method()
                + " path=" + target.path() + " insertAfterLine=" + last
                + " open=" + (open != null) + " add=" + (add != null));
            return open == null && add == null ? null : new CommentInsertions(open, add);
        }

        private static boolean appendsField(List<String> lines, int propertyLine, String property,
            com._1c.g5.v8.dt.bsl.model.Method method, DynamicFeatureAccessComputerHook.OpenConstructorLocation target,
            String member, boolean requiresType)
        {
            List<String> edited = new ArrayList<>(lines);
            edited.add(propertyLine, property);
            var proposed = target.kind().documentedType(BslCommentUtils.parseTemplateComment(edited, method, true),
                target.path(), target.returnValue());
            if (proposed == null || proposed.getFieldDefinitionExtension().isEmpty())
                return false;
            var fields = proposed.getFieldDefinitionExtension();
            var lastField = fields.get(fields.size() - 1);
            return lastField.getLineNumber() == propertyLine && (member == null
                ? BslStructureInsertCommentTypes.OpenReturnKind.isOpenField(lastField)
                : member.equals(lastField.getName()) && (!requiresType
                    || lastField.getTypeSections().stream().anyMatch(section -> !section.getTypeDefinitions().isEmpty())));
        }

        @Override
        public void apply(IDocument document)
        {
            Display display = Display.getCurrent();
            if (display != null)
                // Закрытие списка исправлений может восстановить выделение в исходном редакторе.
                display.asyncExec(() -> applyInEditor(document));
        }

        private void applyInEditor(IDocument document)
        {
            if (annotation.getDocument() != document)
                return;
            var current = findTarget(annotation, kind == Kind.ADD);
            if (current == null || !target.member().equals(current.member()))
                return;

            var location = current.location();
            var original = target.location();
            if (!original.module().equals(location.module()) || !original.method().equals(location.method())
                || original.kind() != location.kind() || original.returnValue() != location.returnValue()
                || !original.path().equals(location.path()))
                return;
            IFile file = ForeignModuleModel.fileOf(location.module());
            boolean opened = GoToDefinition.editBslModule(Global.getActivePage(), file, editor -> {
                if (!editor.isEditable())
                {
                    moduleUnavailable();
                    return;
                }

                IXtextDocument targetDocument = editor.getDocument();
                try
                {
                    CommentInsertions insertions = current.localInsertions();
                    if (insertions == null)
                        // Для другого модуля планируем вставки по актуальной модели открытого редактора.
                        insertions = targetDocument.readOnly(resource -> commentInsertions(targetDocument, resource, location,
                            current.member(), current.fieldType()));
                    else if (targetDocument != document)
                        insertions = null;
                    CommentInsertion insertion = insertions == null ? null : insertions.forKind(kind);
                    Global.tempLog("bsl-open-structure-fix", "editor module=" + location.module() + " method=" + location.method()
                        + " kind=" + kind + " insertion=" + (insertion == null ? "none" : insertion.offset()));
                    if (insertion != null && applyInsertion(targetDocument, insertion))
                    {
                        editor.setFocus();
                        editor.selectAndReveal(insertion.selectionOffset(), insertion.selectionLength());
                        Global.tempLog("bsl-open-structure-fix", "selection module=" + location.module()
                            + " offset=" + insertion.selectionOffset() + " length=" + insertion.selectionLength());
                    }
                    else
                        ToastNotification.show("Комфорт", "Не удалось изменить документирующий комментарий к " + location.method() + "()", 4_000);
                }
                catch (RuntimeException e)
                {
                    Global.tempLog("bsl-open-structure-fix", "editor module=" + location.module() + " method=" + location.method()
                        + " error=" + e);
                    ToastNotification.show("Комфорт", "Не удалось прочитать документирующий комментарий к " + location.method() + "()", 4_000);
                }
            });
            Global.tempLog("bsl-open-structure-fix", "open module=" + location.module() + " method=" + location.method()
                + " opened=" + opened);
            if (!opened)
                moduleUnavailable();
        }

        private boolean applyInsertion(IDocument document, CommentInsertion insertion)
        {
            try
            {
                Global.tempLog("bsl-open-structure-fix", "method=" + target.location().method() + " apply=" + insertion.offset());
                document.replace(insertion.offset(), 0, insertion.text());
                return true;
            }
            catch (BadLocationException e)
            {
                Global.tempLog("bsl-open-structure-fix", "method=" + target.location().method() + " apply error=" + e);
                return false;
            }
        }

        private static void moduleUnavailable()
        {
            ToastNotification.show("Комфорт", "Не удалось открыть модуль конструктора для редактирования", 4_000);
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return null;
        }

        @Override
        public String getDisplayString()
        {
            String title = kind == Kind.ADD ? "Добавить в состав" : "Сделать состав нестрогим";
            var location = target.location();
            String method = location.method();
            if (!location.returnValue())
                return title + ": " + String.join(".", location.path());
            if (target.localInsertions() == null)
            {
                var path = new Path(location.module().toPlatformString(true)).removeFirstSegments(1);
                var module = GetRef.pathToModuleRef(path.toPortableString());
                method = module == null ? path.removeFileExtension().toPortableString() + "." + method
                    : module.toMethodRef(method);
            }
            if (!location.path().isEmpty())
                return title + " поля «" + String.join(".", location.path()) + "» результата " + method + "()";
            return title + (kind == Kind.ADD ? " результата " : " в ") + method + "()";
        }

        @Override
        public Image getImage()
        {
            return icon;
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }
    }

    /** Штатный Ctrl+1 плюс общие исправления имён и литералов из подсказки ошибки. */
    private static final class QueryResultQuickAssistProcessor implements IQuickAssistProcessor
    {
        private final IQuickAssistAssistant assistant;
        private final IQuickAssistProcessor delegate;
        private QuickAssistRequest previous;

        private record QuickAssistKey(IDocument document, long stamp, int typesGeneration,
            int offset, List<Annotation> annotations) {}

        private static final class QuickAssistRequest
        {
            final QuickAssistKey key;
            List<ICompletionProposal> proposals = List.of();

            QuickAssistRequest(QuickAssistKey key)
            {
                this.key = key;
            }
        }

        QueryResultQuickAssistProcessor(IQuickAssistAssistant assistant, IQuickAssistProcessor delegate)
        {
            this.assistant = assistant;
            this.delegate = delegate;
        }

        @Override
        public String getErrorMessage()
        {
            return delegate == null ? null : delegate.getErrorMessage();
        }

        @Override
        public boolean canFix(Annotation annotation)
        {
            return BslQueryLiteralSupport.isLiveQueryAnnotation(annotation)
                || delegate != null && delegate.canFix(annotation)
                || annotation instanceof XtextAnnotation live
                    && (isUnknownNameIssue(live) || FormCollectionSuppression.from(live, null) != null);
        }

        @Override
        public boolean canAssist(IQuickAssistInvocationContext context)
        {
            if (delegate != null && delegate.canAssist(context))
                return true;
            List<Annotation> unknownNames = new ArrayList<>();
            return !queryProposals(context, unknownNames).isEmpty() || !unknownNames.isEmpty();
        }

        @Override
        public ICompletionProposal[] computeQuickAssistProposals(IQuickAssistInvocationContext context)
        {
            ICompletionProposal[] base = delegate == null ? null : delegate.computeQuickAssistProposals(context);
            List<ICompletionProposal> result = new ArrayList<>();
            if (base != null)
                Collections.addAll(result, base);
            List<Annotation> unknownNames = new ArrayList<>();
            for (ICompletionProposal proposal : queryProposals(context, unknownNames))
                if (result.stream().noneMatch(existing -> existing.getDisplayString().equals(proposal.getDisplayString())))
                    result.add(proposal);
            for (ICompletionProposal proposal : requestUnknownNames(context, unknownNames))
                if (result.stream().noneMatch(existing -> existing.getDisplayString().equals(proposal.getDisplayString())))
                    result.add(proposal);
            return result.toArray(ICompletionProposal[]::new);
        }

        private List<ICompletionProposal> requestUnknownNames(IQuickAssistInvocationContext context,
            List<Annotation> annotations)
        {
            if (annotations.isEmpty())
                return List.of();
            ISourceViewer viewer = context.getSourceViewer();
            if (!(viewer.getDocument() instanceof IDocumentExtension4 versioned))
                return List.of();
            var widget = viewer.getTextWidget();
            if (widget == null || widget.isDisposed())
                return List.of();
            var key = new QuickAssistKey(viewer.getDocument(), versioned.getModificationStamp(),
                BslDocCommentComputedTypes.typesGeneration(), context.getOffset(), List.copyOf(annotations));
            if (previous != null && previous.key.equals(key))
                return previous.proposals;
            var request = new QuickAssistRequest(key);
            previous = request;
            var display = widget.getDisplay();
            Job.createSystem("Комфорт: подготовка быстрых исправлений", monitor -> {
                List<ICompletionProposal> proposals = new ArrayList<>();
                for (Annotation annotation : annotations)
                {
                    if (monitor.isCanceled() || versioned.getModificationStamp() != key.stamp())
                        return;
                    if (annotation instanceof XtextAnnotation xtext)
                        Collections.addAll(proposals, DocumentedCompositionProposal.proposals(xtext, null));
                    ICompletionProposal proposal = annotation instanceof XtextAnnotation xtext
                        ? similarNameProposalForUnresolvedReference(xtext, null, true)
                        : BslQueryLiteralSupport.requestedQueryNameProposal(annotation);
                    if (proposal != null)
                        proposals.add(proposal);
                }
                if (!display.isDisposed())
                    display.asyncExec(() -> {
                        if (previous != request || widget.isDisposed() || viewer.getDocument() != key.document()
                            || versioned.getModificationStamp() != key.stamp()
                            || BslDocCommentComputedTypes.typesGeneration() != key.typesGeneration()
                            || annotations.stream().anyMatch(Annotation::isMarkedDeleted))
                            return;
                        request.proposals = List.copyOf(proposals);
                        boolean current = widget.isFocusControl() && viewer.getSelectedRange().x == key.offset();
                        if (!proposals.isEmpty() && current)
                            assistant.showPossibleQuickAssists();
                    });
            }).schedule();
            return List.of();
        }

        private boolean isUnknownNameIssue(XtextAnnotation annotation)
        {
            Issue issue = annotation.getIssue();
            return issue != null && unknownNameKind(issue, true) != null;
        }

        private List<ICompletionProposal> queryProposals(IQuickAssistInvocationContext context,
            List<Annotation> unknownNames)
        {
            List<ICompletionProposal> result = new ArrayList<>();
            ISourceViewer viewer = context == null ? null : context.getSourceViewer();
            IAnnotationModel model = viewer == null ? null : viewer.getAnnotationModel();
            if (model == null)
                return result;
            Iterator<Annotation> annotations = model.getAnnotationIterator();
            while (annotations.hasNext())
            {
                Annotation annotation = annotations.next();
                Position position = model.getPosition(annotation);
                if (position == null || position.isDeleted || context.getOffset() < position.offset
                    || context.getOffset() > position.offset + position.length)
                    continue;
                if (BslQueryLiteralSupport.isLiveQueryAnnotation(annotation))
                {
                    Collections.addAll(result, BslQueryLiteralSupport.liveQueryProposals(annotation));
                    if (BslQueryLiteralSupport.hasQueryNameCandidates(annotation))
                        unknownNames.add(annotation);
                    continue;
                }
                if (!(annotation instanceof XtextAnnotation live))
                    continue;
                ICompletionProposal proposal = FormCollectionSuppression.from(live, null);
                if (proposal != null)
                    result.add(proposal);
                Collections.addAll(result, DocumentedCompositionProposal.proposals(live, null));
                if (isUnknownNameIssue(live))
                    unknownNames.add(live);
            }
            return result;
        }
    }

    /**
     * issue #176: ошибки проверки модуля через ИР (см. {@code IrModuleCheckHandler}) - это не
     * {@link XtextAnnotation}, а обычная {@link MarkerAnnotation} над штатным {@code IMarker.PROBLEM}
     * (своя, отдельная от Xtext-валидации система - см. {@code IrModuleCheckHandler.buildMessage}:
     * сообщение вида {@code "ИР: <errorType> «<слово>»..."}). Пока поддержан только вид
     * {@code НеизвестноеСлово}. Смысл поиска кандидата тот же, что и для {@link XtextAnnotation} -
     * переиспользуем {@link #buildSimilarNameProposal} по offset/length из marker'а.
     */
    private static ICompletionProposal similarNameProposalForIrUnknownWord(IMarker marker,
        ISourceViewer viewer, Image icon)
    {
        if (marker == null || viewer == null)
            return null;
        try
        {
            String message = marker.getAttribute(IMarker.MESSAGE, null);
            if (message == null || !message.contains("НеизвестноеСлово")) //$NON-NLS-1$
                return null;
            int offset = marker.getAttribute(IMarker.CHAR_START, -1);
            int end = marker.getAttribute(IMarker.CHAR_END, -1);
            if (offset < 0 || end <= offset || !(viewer.getDocument() instanceof IXtextDocument document))
                return null;
            int length = end - offset;
            return buildSimilarNameProposal(document, offset, length, icon, marker, false);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * issue #176: для штатной ошибки EDT "не найдено" - предложить близкое существующее имя. См.
     * {@link #buildSimilarNameProposal} - сначала {@link IScope} несвязавшейся ссылки (когда BSL
     * резолвит имя как cross-reference), затем {@link #candidateNameTable}. {@code undefined-type}
     * покрывается платформенными типами из {@link #platformApiNames()} (каталог
     * {@code McorePackage.Literals.TYPE_ITEM}). Для {@code undefined-label} (в API EDT константа
     * {@code UNDEFINED_LABLE}) и проверки «Неизвестная метка для перехода» кандидаты берутся
     * только из меток той же процедуры или функции - {@link #labelNamesAt}.
     *
     * <p>"Свойство (метод) объекта не обнаружено" - обращение через точку (`Объект.Метод`) к
     * несуществующему свойству/методу. Если состав членов получателя полный, поиск ограничен
     * этим составом. Проверка определяется через реестр, как в
     * {@link CreateMethodFix}: короткие коды SU… зависят от проекта.
     */
    private static final Set<String> DECLARED_NAME_ERROR_CODES = Set.of(
        BslLinkingDiagnosticErrorCodes.UNDEFINED_VARIABLE,
        BslLinkingDiagnosticErrorCodes.UNDEFINED_METHOD,
        BslLinkingDiagnosticErrorCodes.UNDEFINED_FUNCTION,
        BslLinkingDiagnosticErrorCodes.UNDEFINED_LABLE,
        BslLinkingDiagnosticErrorCodes.UNDEFINED_TYPE);

    private record PreparedUnknownNameEdit(long stamp, int typesGeneration, UnknownNameEdit edit) {}

    private static final Map<Issue, PreparedUnknownNameEdit> PREPARED_UNKNOWN_NAME_EDITS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static ICompletionProposal similarNameProposalForUnresolvedReference(XtextAnnotation xa,
        Image icon, boolean onlyComfortCheck)
    {
        try
        {
            Issue issue = xa.getIssue();
            if (issue == null)
                return null;
            Integer offset = issue.getOffset();
            Integer length = issue.getLength();
            IXtextDocument document = xa.getDocument();
            if (offset == null || length == null || document == null)
                return null;
            if (Display.getCurrent() != null)
                return null;
            var kind = unknownNameKind(issue, onlyComfortCheck);
            if (kind == null)
                return null;
            var versioned = document instanceof IDocumentExtension4 d ? d : null;
            long stamp = versioned == null ? IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
                : versioned.getModificationStamp();
            int typesGeneration = BslDocCommentComputedTypes.typesGeneration();
            PreparedUnknownNameEdit ready = PREPARED_UNKNOWN_NAME_EDITS.get(issue);
            if (ready != null && stamp == ready.stamp() && typesGeneration == ready.typesGeneration())
                return ready.edit().proposal(document, icon);
            var edit = ContentAssistSessionReloader.readOnlyPeekAst(document,
                resource -> unknownNameEdit(kind, issue, document, resource));
            if (edit == null || versioned != null && stamp != versioned.getModificationStamp())
                return null;
            if (stamp != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                PREPARED_UNKNOWN_NAME_EDITS.put(issue, new PreparedUnknownNameEdit(stamp, typesGeneration, edit));
            return edit.proposal(document, icon);
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    enum UnknownNameKind
    {
        DYNAMIC_PROPERTY, FORM_MEMBER, QUERY_FIELD, LITERAL, LABEL, REFERENCE
    }

    static UnknownNameKind unknownNameKind(Issue issue, boolean onlyComfortCheck)
    {
        String code = issue.getCode();
        if (code == null)
            return null;
        if (BslLinkingDiagnosticErrorCodes.UNDEFINED_LABLE.equals(code))
            return UnknownNameKind.LABEL;
        if (DECLARED_NAME_ERROR_CODES.contains(code) || Diagnostic.LINKING_DIAGNOSTIC.equals(code) && !onlyComfortCheck)
            return UnknownNameKind.REFERENCE;
        var file = ForeignModuleModel.fileOf(issue.getUriToProblem());
        if (file == null)
            return null;
        IProject project = file.getProject();
        var repository = Global.getOsgiService(ICheckRepository.class);
        CheckUid uid = repository == null ? null : repository.getUidForShortUid(code, project);
        String checkId = uid == null ? code : uid.getCheckId();
        if (new CheckUid("notify-description-to-server-procedure", "com.e1c.v8codestyle.bsl").equals(uid))
            return UnknownNameKind.LITERAL;
        if (uid != null && !new CheckUid(checkId, "tormozit.comfort.checks").equals(uid))
            return CreateMethodFix.isUnknownMethodCheck(code, project) ? UnknownNameKind.REFERENCE : null;
        return switch (checkId)
        {
            case ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY -> UnknownNameKind.DYNAMIC_PROPERTY;
            case ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER -> UnknownNameKind.FORM_MEMBER;
            case ComfortCheckIds.BSL_QUERY_RESULT_FIELD -> UnknownNameKind.QUERY_FIELD;
            case ComfortCheckIds.BSL_UNKNOWN_LITERAL -> UnknownNameKind.LITERAL;
            case ComfortCheckIds.BSL_GOTO_LABEL -> UnknownNameKind.LABEL;
            default -> CreateMethodFix.isUnknownMethodCheck(code, project) ? UnknownNameKind.REFERENCE : null;
        };
    }

    record UnknownNameEdit(int offset, String original, String replacement, String label, String typeLabel)
    {
        UnknownNameEdit(int offset, String original, String replacement, String label)
        {
            this(offset, original, replacement, label, null);
        }

        String title()
        {
            String suffix = typeLabel == null ? "" : " (" + typeLabel + ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return "Заменить на \"" + label + "\"" + suffix; //$NON-NLS-1$ //$NON-NLS-2$
        }

        boolean applyTo(IDocument document) throws BadLocationException
        {
            if (!original.equals(document.get(offset, original.length())))
                return false;
            document.replace(offset, original.length(), replacement);
            return true;
        }

        ICompletionProposal proposal(IDocument source, Image icon)
        {
            var versioned = source instanceof IDocumentExtension4 document ? document : null;
            long stamp = versioned == null ? IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP
                : versioned.getModificationStamp();
            return new ICompletionProposal()
            {
                @Override
                public void apply(IDocument document)
                {
                    if (document != source || versioned != null && stamp != versioned.getModificationStamp())
                        return;
                    try
                    {
                        applyTo(document);
                    }
                    catch (BadLocationException stale)
                    {
                        // Текст уже изменён.
                    }
                }

                @Override
                public Point getSelection(IDocument document)
                {
                    return new Point(offset + replacement.length(), 0);
                }

                @Override
                public String getDisplayString()
                {
                    return title();
                }

                @Override
                public Image getImage()
                {
                    return icon;
                }

                @Override
                public String getAdditionalProposalInfo()
                {
                    return null;
                }

                @Override
                public IContextInformation getContextInformation()
                {
                    return null;
                }
            };
        }
    }

    static UnknownNameEdit unknownNameEdit(UnknownNameKind kind, Issue issue, IDocument document,
        XtextResource resource) throws BadLocationException
    {
        if (Display.getCurrent() != null || issue.getOffset() == null || issue.getLength() == null
            || resource == null || resource.getParseResult() == null)
            return null;
        int offset = issue.getOffset();
        int length = issue.getLength();
        if (offset < 0 || length <= 0 || offset > document.getLength() || length > document.getLength() - offset)
            return null;
        ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
        if (leaf == null)
            return null;
        UnknownNameEdit edit = switch (kind)
        {
            case DYNAMIC_PROPERTY, FORM_MEMBER -> similarMemberEdit(document, offset, length, leaf, kind);
            case LITERAL -> similarLiteralEdit(document, offset, leaf);
            case LABEL -> similarLabelEdit(resource, document, offset, leaf);
            case QUERY_FIELD, REFERENCE -> similarReferenceEdit(document, resource, offset, length,
                kind == UnknownNameKind.QUERY_FIELD);
        };
        if (edit != null && kind != UnknownNameKind.LITERAL && kind != UnknownNameKind.LABEL
            && findFeatureAccessForNameLeaf(leaf) instanceof DynamicFeatureAccess access)
            edit = withReplacementPropertyTypes(edit, access, resource, document);
        return edit;
    }

    private static UnknownNameEdit withReplacementPropertyTypes(UnknownNameEdit edit, DynamicFeatureAccess access,
        XtextResource resource, IDocument document)
    {
        String actual;
        try
        {
            List<TypeItem> types = DynamicFeatureAccessComputerHook.replacementPropertyTypes(access, edit.replacement());
            actual = MdTypeMapping.diagnosticTypeName(types.stream()
                .filter(type -> !"Arbitrary".equals(McoreUtil.getTypeName(type))).toList()); //$NON-NLS-1$
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return edit;
        }
        if (actual == null)
            return edit;

        String expected;
        try
        {
            expected = BslExpectedTypePremiums.expectedTypeForReplacement(resource, document,
                edit.offset() + edit.original().length());
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (Exception | LinkageError failure)
        {
            expected = null;
        }
        String typeLabel = expected == null ? actual : actual + "->" + expected; //$NON-NLS-1$
        return new UnknownNameEdit(edit.offset(), edit.original(), edit.replacement(), edit.label(), typeLabel);
    }

    private static UnknownNameEdit similarReferenceEdit(IDocument document, XtextResource resource,
        int offset, int length, boolean queryFields) throws BadLocationException
    {
        LockedNameLookup lookup = lookupNameUnderLock(resource, offset, queryFields, true);
        String original = document.get(offset, length);
        if (lookup == null || lookup.match == null || lookup.match.exact || !lookup.typed.equals(original))
            return null;
        return new UnknownNameEdit(offset, original, lookup.match.name, lookup.match.name);
    }

    private static UnknownNameEdit similarMemberEdit(IDocument document, int offset, int length,
        ILeafNode leaf, UnknownNameKind kind) throws BadLocationException
    {
        DynamicFeatureAccess access = findFeatureAccessForNameLeaf(leaf) instanceof DynamicFeatureAccess dynamic
            ? dynamic : null;
        String original = document.get(offset, length);
        Iterable<String> names = List.of();
        if (access != null && leaf.getOffset() == offset && leaf.getLength() == length && leaf.getText().equals(original))
        {
            if (kind == UnknownNameKind.FORM_MEMBER)
                names = BslFormDynamicNames.confirmedNames(access, original);
            else
                names = DynamicFeatureAccessComputerHook.dynamicPropertyNamesForFix(access);
        }
        else if (kind == UnknownNameKind.FORM_MEMBER
            && NodeModelUtils.findActualSemanticObjectFor(leaf) instanceof StringLiteral literal)
            names = BslFormDynamicNames.confirmedNames(literal, original);
        String replacement = similarNameCorrection(names, original);
        return isIdentifierLike(replacement) ? new UnknownNameEdit(offset, original, replacement, replacement) : null;
    }

    /** Общий поиск по Левенштейну, ограниченный допустимыми значениями текущего литерала. */
    private static UnknownNameEdit similarLiteralEdit(IDocument document, int offset, ILeafNode leaf)
        throws BadLocationException
    {
        EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
        StringLiteral literal = semantic instanceof StringLiteral string ? string
            : EcoreUtil2.getContainerOfType(semantic, StringLiteral.class);
        ICompositeNode node = literal == null ? null : NodeModelUtils.findActualNodeFor(literal);
        if (node == null)
            return null;
        String source = document.get(node.getOffset(), node.getLength());
        var legal = BslLiteralValues.literalCorrectionNames(literal);
        for (var entry : legal.entrySet())
        {
            var part = entry.getKey();
            if (offset > node.getOffset() && part.offset() >= 0
                && (offset < part.offset() || offset >= part.offset() + part.length()))
                continue;
            NameMatch match = matchInNames(entry.getValue(), part.value(), false);
            if (match == null || match.exact)
                continue;
            String typed = part.value().replace("\"", "\"\""); //$NON-NLS-1$ //$NON-NLS-2$
            int at = part.offset() < 0 ? source.indexOf(typed) : part.offset() - node.getOffset();
            if (at < 0 || !source.startsWith(typed, at))
                continue;
            String replacement = match.name.replace("\"", "\"\""); //$NON-NLS-1$ //$NON-NLS-2$
            return new UnknownNameEdit(node.getOffset() + at, typed, replacement, match.name);
        }
        return null;
    }

    /**
     * issue #1075: быстрое исправление неизвестной метки после «Перейти» - то же «Заменить на '…'»,
     * что и для неизвестного свойства, но кандидаты берутся только из меток той же процедуры или
     * функции. Префикс {@code ~} в исходном тексте и в замене сохраняется.
     *
     * <p>Диапазон замены берётся из узла cross-reference {@code GOTO_STATEMENT__LABEL}, а не из
     * офсета annotations: метка - один терминал {@code LABEL_TOK} ({@code ~имя}), и офсет может
     * указывать на его середину.
     */
    private static UnknownNameEdit similarLabelEdit(XtextResource resource, IDocument document,
        int offset, ILeafNode leaf) throws BadLocationException
    {
        if (!(resource.getParseResult().getRootASTElement() instanceof Module module))
            return null;
        String typed = bareLabelName(leaf.getText());
        if (!isIdentifierLike(typed))
            return null;
        GotoStatement target = null;
        INode labelNode = null;
        for (GotoStatement goTo : EcoreUtil2.getAllContentsOfType(module, GotoStatement.class))
        {
            for (INode node : NodeModelUtils.findNodesForFeature(goTo,
                BslPackage.Literals.GOTO_STATEMENT__LABEL))
            {
                if (node.getOffset() <= offset && offset <= node.getOffset() + node.getLength())
                {
                    target = goTo;
                    labelNode = node;
                    break;
                }
            }
            if (target != null)
                break;
        }
        if (target == null)
            return null;
        Block block = EcoreUtil2.getContainerOfType(target, com._1c.g5.v8.dt.bsl.model.Method.class);
        if (block == null)
            block = EcoreUtil2.getContainerOfType(target, Module.class);
        if (block == null)
            return null;
        String corrected = similarNameCorrection(labelNamesAt(block), typed);
        if (corrected == null)
            return null;
        String replacement = "~" + corrected; //$NON-NLS-1$
        int replaceOffset = labelNode == null ? leaf.getOffset() : labelNode.getOffset();
        int replaceLength = labelNode == null ? leaf.getLength() : labelNode.getLength();
        String original = document.get(replaceOffset, replaceLength);
        return typed.equals(bareLabelName(original))
            ? new UnknownNameEdit(replaceOffset, original, replacement, replacement) : null;
    }

    /** Имена меток той же процедуры или функции, без префикса {@code ~} и двоеточия. */
    private static List<String> labelNamesAt(Block block)
    {
        List<String> names = new ArrayList<>();
        for (LabeledStatement labeled : BslUtil.getAllLabeledStatements(block))
            for (Label label : labeled.getLabels())
            {
                String name = bareLabelName(label.getName());
                if (name != null)
                    names.add(name);
            }
        return names;
    }

    /** {@code ~имя:} / {@code ~имя} → {@code имя} - единый вид для сравнения и замены. */
    private static String bareLabelName(String text)
    {
        if (text == null)
            return null;
        String name = text.strip();
        if (name.startsWith("~")) //$NON-NLS-1$
            name = name.substring(1);
        if (name.endsWith(":")) //$NON-NLS-1$
            name = name.substring(0, name.length() - 1);
        return name;
    }

    /**
     * issue #176: кандидаты из готовой области ссылки и индекса имён. Штатный список
     * автодополнения через readOnlyForContentAssist отменяет текущую проверку модуля.
     * Для полей запроса точность имени подтверждает список колонок конкретной выборки.
     */
    private static ICompletionProposal buildSimilarNameProposal(IXtextDocument document,
        int offset, int length, Image icon, IMarker markerToClear, boolean queryFields)
    {
        if (Display.getCurrent() != null)
            return null;
        LockedNameLookup found = ContentAssistSessionReloader.readOnlyPeekAst(document,
            (IUnitOfWork<LockedNameLookup, XtextResource>) resource -> lookupNameUnderLock(resource, offset, queryFields, false));
        if (found == null)
            return null;
        String typed = found.typed;
        NameMatch match = found.match;
        if (match == null || !queryFields && match.exact)
            return null;
        if (match.exact)
        {
            // issue #176: слово реально существует (анализатор ИР может не знать о нём - своя,
            // отдельная от EDT метаданных база) - показать информационную строку без действия,
            // а не "Заменить на 'X'" на то же самое слово.
            return new WordFoundInfoProposal(offset, length, markerToClear);
        }
        if (match.name.equals(typed))
            return null;
        if (markerToClear != null)
            return new MarkerClearingReplaceProposal(match.name, offset, length, icon, markerToClear);
        return new CompletionProposal(match.name, offset, length, match.name.length(), icon,
            ISSUE176_PROPOSAL_PREFIX + match.name + "'", null, null); //$NON-NLS-1$
    }

    /** Результат части поиска, выполняемой под блокировкой документа. */
    private static final class LockedNameLookup
    {
        final String typed;
        final NameMatch match;

        LockedNameLookup(String typed, NameMatch match)
        {
            this.typed = typed;
            this.match = match;
        }
    }

    /**
     * Часть {@link #buildSimilarNameProposal}, которой нужна модель документа: слово под офсетом и
     * кандидаты из {@link IScope} и общей таблицы. {@code null} - слова нет, предлагать нечего.
     * Не ждать здесь UI-поток: вызывается под {@code document.readOnly}.
     */
    private static LockedNameLookup lookupNameUnderLock(XtextResource resource, int offset, boolean queryFields,
        boolean requireCompleteMemberList)
    {
        if (resource == null || resource.getParseResult() == null)
            return null;
        ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(),
            offset);
        if (leaf == null)
        {
            return null;
        }
        String typed = leaf.getText();
        if (!isIdentifierLike(typed))
        {
            // issue #176 (2026-07-20): офсет из ИР-маркера иногда попадает не на слово, а на
            // соседний символ/пробел (см. лог issue176 - typed='=' и typed=' ' для одной и той же
            // ошибки при разных наведениях, хотя офсет в marker'е не менялся) - похоже на гонку с
            // фоновым пересчётом модели редактора, а не постоянно неверный офсет (тот же hover
            // чаще возвращает верное слово). Не подставлять случайный однобуквенный "вариант" -
            // честно ничего не предлагать, чем "Заменить на 'ф'".
            return null;
        }
        // Для результата запроса допустимы только поля конкретной выборки.
        if (queryFields)
            return new LockedNameLookup(typed, matchInNames(BslQueryResultTypes.fieldNamesAt(resource, offset), typed));
        FeatureAccess feature = findFeatureAccessForNameLeaf(leaf);
        boolean member = feature instanceof DynamicFeatureAccess dynamic && dynamic.getSource() != null;
        Global.tempLog("bsl-member-quick-fix", "lookup module=" + resource.getURI() + " offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " name=" + typed + " member=" + member); //$NON-NLS-1$ //$NON-NLS-2$
        if (feature instanceof DynamicFeatureAccess access && access.getSource() != null)
        {
            if (Display.getCurrent() != null)
            {
                Global.tempLog("bsl-member-quick-fix", "deferred module=" + resource.getURI() //$NON-NLS-1$ //$NON-NLS-2$
                    + " offset=" + offset + " name=" + typed); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            List<String> names = DynamicFeatureAccessComputerHook.completeMemberNames(access);
            if (names != null)
            {
                NameMatch match = matchInNames(names, typed);
                Global.tempLog("bsl-member-quick-fix", "module=" + resource.getURI() + " offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " name=" + typed + " complete=true candidates=" + names.size() //$NON-NLS-1$ //$NON-NLS-2$
                    + " match=" + (match == null ? null : match.name)); //$NON-NLS-1$
                return new LockedNameLookup(typed, match);
            }
            Global.tempLog("bsl-member-quick-fix", "module=" + resource.getURI() + " offset=" + offset //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " name=" + typed + " complete=false"); //$NON-NLS-1$ //$NON-NLS-2$
            if (requireCompleteMemberList)
                return null;
        }
        NameMatch match = matchFromScope(resource, leaf, typed);
        if (match == null)
            match = matchFromTable(resource, typed);
        return new LockedNameLookup(typed, match);
    }

    /**
     * issue #176: как обычная замена текста, но дополнительно снимает marker ошибки ИР после
     * применения - иначе устаревшее подчёркивание/запись в панели «Ошибки конфигурации» остаются
     * висеть до следующего ручного запуска проверки, а офсет в них после правки текста уже не
     * соответствует слову (см. {@link IrModuleCheckHandler#removeSingleMarkerAfterFix}). Для
     * {@link XtextAnnotation} такое снятие не нужно - живая валидация переисчитывается сама.
     */
    private static final class MarkerClearingReplaceProposal extends ConfigurableCompletionProposal
    {
        private final IMarker marker;

        MarkerClearingReplaceProposal(String replacement, int offset, int length, Image icon,
            IMarker marker)
        {
            super(replacement, offset, length, replacement.length());
            setImage(icon);
            setDisplayString(ISSUE176_PROPOSAL_PREFIX + replacement + "'"); //$NON-NLS-1$
            setAutoInsertable(false);
            this.marker = marker;
        }

        @Override
        public void apply(IDocument document)
        {
            replaceAndClearMarker(document);
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            replaceAndClearMarker(viewer != null ? viewer.getDocument() : null);
        }

        @Override
        public void apply(IDocument document, char trigger, int offset)
        {
            replaceAndClearMarker(document);
        }

        /**
         * issue #176: {@link ConfigurableCompletionProposal} реализует и
         * {@link org.eclipse.jface.text.contentassist.ICompletionProposalExtension2#apply(ITextViewer, char, int, int)},
         * и обычный {@link #apply(IDocument)} - UI этого hover'а вызывает свой вариант независимо
         * от базовой реализации (см. рабочий образец {@link SpellingReplaceProposal}, там та же
         * схема с единой точкой замены). Без единого метода-точки замена и снятие marker'а
         * происходили по разным путям и дублировались.
         */
        private void replaceAndClearMarker(IDocument document)
        {
            if (document != null)
            {
                try
                {
                    document.replace(getReplacementOffset(), getReplacementLength(),
                        getReplacementString());
                }
                catch (Exception e)
                {
                }
            }
            try
            {
                IResource resource = marker.getResource();
                IProject project = resource != null ? resource.getProject() : null;
                if (project != null && resource instanceof IFile file)
                    IrModuleCheckHandler.removeSingleMarkerAfterFix(project, file, marker);
            }
            catch (Exception e)
            {
            }
        }
    }

    /** Результат поиска в {@link #candidateNameTable}/{@link IScope}/content-assist. */
    private static final class NameMatch
    {
        final boolean exact;
        final String name;

        NameMatch(boolean exact, String name)
        {
            this.exact = exact;
            this.name = name;
        }
    }

    /**
     * issue #460: было фиксированное расстояние 1, не находило опечатки в реальном примере
     * (расстояние 3 на имени из 27 символов). Порог растёт вместе с длиной набранного слова -
     * иначе на коротких идентификаторах (3-4 символа) большое фиксированное расстояние даёт
     * случайные совпадения с несвязанными именами.
     */
    private static int maxEditDistance(int typedLength)
    {
        if (typedLength < 5)
            return 1;
        if (typedLength < 12)
            return 2;
        return 3;
    }

    /** Общий подбор опечаток для готового списка допустимых имён, без обращения к модели. */
    static String similarNameCorrection(Iterable<String> names, String typed)
    {
        NameMatch match = matchInNames(names, typed);
        return match == null || match.exact ? null : match.name;
    }

    /**
     * Точное совпадение имеет приоритет и останавливает перебор сразу; иначе - ближайшее по
     * расстоянию редактирования (issue #460: до {@link #maxEditDistance(int)} включительно), при
     * равном расстоянии - первое найденное.
     */
    private static NameMatch matchInNames(Iterable<String> names, String typed)
    {
        return matchInNames(names, typed, true);
    }

    private static NameMatch matchInNames(Iterable<String> names, String typed, boolean ignoreCase)
    {
        int max = maxEditDistance(typed.length());
        String typedKey = ignoreCase ? typed.toLowerCase(java.util.Locale.ROOT) : typed;
        String close = null;
        int closeDistance = Integer.MAX_VALUE;
        for (String name : names)
        {
            if (name == null)
                continue;
            if (ignoreCase ? name.equalsIgnoreCase(typed) : name.equals(typed))
                return new NameMatch(true, name);
            int distance = FuzzyStringSearch.editDistance(typedKey,
                ignoreCase ? name.toLowerCase(java.util.Locale.ROOT) : name, max);
            if (distance <= max && distance < closeDistance)
            {
                close = name;
                closeDistance = distance;
            }
        }
        return close != null ? new NameMatch(false, close) : null;
    }

    /** {@code true}, если текст похож на BSL-идентификатор (буква/underscore + буквы/цифры/underscore). */
    private static boolean isIdentifierLike(String text)
    {
        if (text == null || text.isEmpty())
            return false;
        char first = text.charAt(0);
        if (!Character.isLetter(first) && first != '_')
            return false;
        for (int i = 1; i < text.length(); i++)
        {
            char c = text.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_')
                return false;
        }
        return true;
    }

    private static NameMatch matchFromScope(XtextResource resource, ILeafNode leaf, String typed)
    {
        CrossReference crossReference = GrammarUtil.containingCrossReference(leaf.getGrammarElement());
        EReference reference = crossReference != null ? GrammarUtil.getReference(crossReference) : null;
        EObject semanticElement = NodeModelUtils.findActualSemanticObjectFor(leaf);
        EObject context = semanticElement != null ? semanticElement.eContainer() : null;
        if (reference == null || context == null)
            return null;
        IScopeProvider scopeProvider = resource.getResourceServiceProvider().get(IScopeProvider.class);
        IScope scope = scopeProvider.getScope(context, reference);
        List<String> names = new ArrayList<>();
        List<IEObjectDescription> descriptions = new ArrayList<>();
        for (IEObjectDescription d : scope.getAllElements())
        {
            names.add(d.getName().getLastSegment());
            descriptions.add(d);
        }
        NameMatch match = matchInNames(names, typed);
        if (match != null)
        {
            for (IEObjectDescription description : descriptions)
                if (description.getName().getLastSegment().equalsIgnoreCase(match.name))
                    return new NameMatch(match.exact, declaredCandidateName(description, resource, match.name));
        }
        return match;
    }

    private static NameMatch matchFromTable(XtextResource resource, String typed)
    {
        return matchInNames(candidateNameTable(resource), typed);
    }

    /** Индекс BSL хранит ключ без регистра; написание для замены берём из объявления. */
    private static String declaredCandidateName(IEObjectDescription description, XtextResource resource,
        String indexedName)
    {
        EObject declaration = EcoreUtil.resolve(description.getEObjectOrProxy(), resource);
        String name = null;
        if (declaration instanceof com._1c.g5.v8.dt.mcore.DuallyNamedElement dually
            && indexedName.equalsIgnoreCase(dually.getNameRu()))
            name = dually.getNameRu();
        else if (declaration instanceof com._1c.g5.v8.dt.mcore.NamedElement named)
            name = named.getName();
        else if (declaration instanceof com._1c.g5.v8.dt.bsl.model.Method method)
            name = method.getName();
        else if (declaration instanceof Variable variable)
            name = variable.getName();
        else if (declaration instanceof FormalParam param)
            name = param.getName();
        String result = name != null && indexedName.equalsIgnoreCase(name) ? name : indexedName;
        return result;
    }

    /**
     * issue #176: единая таблица валидных имён в модуле - без обращения к SWT/UI-потоку и без
     * Guice-override {@code bslUiModuleExtension} (оба пути закрыты, см. javadoc класса и память
     * feedback-bsl-ui-module-extension-verifyerror). Три безопасных источника, уже проверенных
     * в этом же файле/плагине:
     * <ul>
     * <li>объявленные в модуле {@link Variable}/{@link FormalParam}/процедуры и функции
     * ({@code com._1c.g5.v8.dt.bsl.model.Method}) - обход {@code eAllContents()};
     * <li>платформенный API (методы/свойства/типы) - {@link #platformApiNames()}, уже готовый
     * кэш из {@link IEObjectProvider};
     * <li>объекты метаданных проекта (общие модули, справочники, документы и т.п., то есть и
     * "типы", и "общие модули" из требования) - BM-индекс через {@code IBmEmfIndexManager}
     * (тот же паттерн, что в {@code ComfortNavigatorSearchEngine.buildTrie}).
     * </ul>
     */
    private static Set<String> candidateNameTable(XtextResource resource)
    {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        if (!resource.getContents().isEmpty())
        {
            TreeIterator<EObject> it = resource.getContents().get(0).eAllContents();
            while (it.hasNext())
            {
                EObject o = it.next();
                if (o instanceof Variable v && v.getName() != null)
                    names.add(v.getName());
                else if (o instanceof FormalParam p && p.getName() != null)
                    names.add(p.getName());
                else if (o instanceof com._1c.g5.v8.dt.bsl.model.Method m && m.getName() != null)
                    names.add(m.getName());
            }
        }
        platformApiNames();
        names.addAll(platformApiDeclaredNames);
        names.addAll(metadataObjectNames(resource));
        return names;
    }

    /** Имена всех объектов метаданных проекта (общие модули, справочники, документы и т.п.) - BM-индекс. */
    private static Set<String> metadataObjectNames(XtextResource resource)
    {
        try
        {
            IProject project = projectOf(resource);
            if (project == null)
            {
                return Set.of();
            }
            IBmEmfIndexManager manager = Global.getOsgiService(IBmEmfIndexManager.class);
            IBmEmfIndexProvider indexProvider = manager != null ? manager.getEmfIndexProvider(project) : null;
            if (indexProvider == null)
            {
                return Set.of();
            }
            Iterable<IEObjectDescription> index =
                indexProvider.getEObjectIndexByType(MdClassPackage.Literals.MD_OBJECT);
            if (index == null)
                return Set.of();
            LinkedHashSet<String> names = new LinkedHashSet<>();
            for (IEObjectDescription d : index)
            {
                QualifiedName qn = d != null ? d.getName() : null;
                String last = qn != null && !qn.isEmpty() ? qn.getLastSegment() : null;
                if (last != null && !last.isEmpty())
                    names.add(last);
            }
            return names;
        }
        catch (Exception e)
        {
            return Set.of();
        }
    }

    private static IProject projectOf(XtextResource resource)
    {
        URI uri = resource.getURI();
        if (uri == null || !uri.isPlatformResource())
            return null;
        String platformString = uri.toPlatformString(true);
        if (platformString == null)
            return null;
        IFile file = ResourcesPlugin.getWorkspace().getRoot().getFile(new Path(platformString));
        return file != null ? file.getProject() : null;
    }

    private static final String BSL_UI_BUNDLE = "com._1c.g5.v8.dt.bsl.ui"; //$NON-NLS-1$
    private static final String SYNTAX_HELP_ICON = "icons/eview/syntax_help.png"; //$NON-NLS-1$
    /** Отдельный presenter описания — без mouse-recompute {@code fTextHoverManager}. */
    private static volatile IdentifierDocHoverPresenter identifierDocPresenter;
    private static int identifierDocRequest;

    /**
     * Фильтр proposals + кнопки sticky toolbar BSL ({@code IBslHoverContributor}):
     * «Назад/Вперёд» между маркерами и справа кнопка с иконкой синтакс-помощника
     * (открывает подсказку с описанием идентификатора).
     */
    static void installAnnotationNavigationActions(IToolBarManager manager,
        Collection<Annotation> annotations)
    {
        if (annotations == null || annotations.isEmpty())
            return;
        List<Annotation> list = new ArrayList<>(annotations);
        ISourceViewer viewer = findViewerForAnnotations(list);
        // BSL getAnnotations иногда отдаёт 1 маркер, хотя на offset есть и spelling
        list = expandAnnotationsAtOffset(viewer, list);
        Object info = findLiveAnnotationInfo(viewer, list);
        applyProposalFilterToInfo(info, viewer, list);
        if (manager == null)
            return;
        int pageIndex = 0;
        boolean hasNav = list.size() >= 2;
        if (hasNav && viewer != null)
        {
            pageIndex = annotationHoverNav != null && annotationHoverNav.viewer == viewer
                ? annotationHoverNav.index : 0;
            annotationHoverNav = new AnnotationHoverNavState(viewer, list,
                annotationHoverNav != null && annotationHoverNav.viewer == viewer
                    ? annotationHoverNav.nonSpellingProposals : new ICompletionProposal[0],
                pageIndex);
        }
        addAnnotationToolbarActions(manager, list, viewer, pageIndex);
        scheduleAnnotationSyntaxHelp(manager, viewer, resolveHoverPointerOffset(viewer),
            resolveAnnotationOffset(viewer, list));
        manager.update(true);
        layoutNavToolbar(manager);
    }

    private static void addAnnotationToolbarActions(IToolBarManager manager, List<Annotation> list,
        ISourceViewer viewer, int index)
    {
        if (manager == null)
            return;
        removeAnnotationToolbarActions(manager);
        if (list != null && list.size() >= 2)
        {
            int page = index;
            if (page < 0 || page >= list.size())
                page = 0;
            // MODE_FORCE_TEXT: после setInput status-toolbar часто рисует только icon,
            // а shared-image после removeAll становится «пустой» — кнопки пропадают визуально.
            manager.add(forceTextContribution(new AnnotationNavAction(false, list, viewer)));
            manager.add(forceTextContribution(newAnnotationNavPageAction(page, list.size())));
            manager.add(forceTextContribution(new AnnotationNavAction(true, list, viewer)));
        }
        if (list != null && !list.isEmpty())
            manager.add(newAnnotationPreferencesAction(list, viewer, index));
    }

    private static Action newAnnotationPreferencesAction(List<Annotation> annotations,
        ISourceViewer viewer, int pageIndex)
    {
        Action action = new Action("Параметры аннотации") //$NON-NLS-1$
        {
            @Override
            public void run()
            {
                Annotation annotation = currentAnnotationHoverAnnotation(annotations);
                if (annotation == null)
                {
                    AnnotationHoverNavState state = annotationHoverNav;
                    int index = state != null && state.viewer == viewer ? state.index : pageIndex;
                    annotation = annotations.get(index >= 0 && index < annotations.size() ? index : 0);
                }
                AnnotationPreference preference = EditorsUI.getAnnotationPreferenceLookup()
                    .getAnnotationPreference(annotation);
                if (preference == null)
                    return;
                Shell shell = viewer != null && viewer.getTextWidget() != null
                    && !viewer.getTextWidget().isDisposed() ? viewer.getTextWidget().getShell()
                        : PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
                String pageId = "org.eclipse.ui.editors.preferencePages.Annotations"; //$NON-NLS-1$
                PreferencesUtil.createPreferenceDialogOn(shell, pageId, new String[] { pageId },
                    preference.getPreferenceLabel()).open();
            }
        };
        action.setId("tormozit.comfort.annPreferences"); //$NON-NLS-1$
        action.setImageDescriptor(AbstractUIPlugin.imageDescriptorFromPlugin(
            "com._1c.g5.v8.dt.md.ui.shared", "icons/obj16/palette_color.png")); //$NON-NLS-1$ //$NON-NLS-2$
        action.setToolTipText(TooltipText.wrap(viewer != null ? viewer.getTextWidget() : null,
            "Открыть параметры аннотации текущей страницы" + Global.pluginSignForTooltip())); //$NON-NLS-1$
        return action;
    }

    private static Action newAnnotationNavPageAction(int pageIndex, int pageCount)
    {
        Action page = new Action()
        {
            @Override
            public void run()
            {
                // Только отображение номера страницы.
            }
        };
        page.setId("tormozit.comfort.annNavPage"); //$NON-NLS-1$
        page.setEnabled(false);
        page.setText(" " + (pageIndex + 1) + "/" + pageCount + " "); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        page.setToolTipText("Маркер " + (pageIndex + 1) + " из " + pageCount); //$NON-NLS-1$ //$NON-NLS-2$
        return page;
    }

    private static final String ANNOTATION_SYNTAX_HELP = "tormozit.comfort.annSyntaxHelp"; //$NON-NLS-1$

    private static void scheduleAnnotationSyntaxHelp(IToolBarManager manager, ISourceViewer viewer,
        int pointerOffset, int annotationOffset)
    {
        StyledText widget = viewer != null ? viewer.getTextWidget() : null;
        if (widget == null || widget.isDisposed() || (pointerOffset < 0 && annotationOffset < 0))
            return;
        Display display = widget.getDisplay();
        IDocument document = viewer.getDocument();
        long stamp = document instanceof IDocumentExtension4 versioned ? versioned.getModificationStamp()
            : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
        Action pendingAction = new Action() {};
        pendingAction.setId(ANNOTATION_SYNTAX_HELP);
        ActionContributionItem pending = new ActionContributionItem(pendingAction);
        pending.setVisible(false);
        manager.add(pending);
        Job job = Job.create("Комфорт: описание для предупреждения", monitor -> { //$NON-NLS-1$
            // Как при наведении, описание читается в фоне с уточнением типов получателя.
            IdentifierDocHoverOpen result = prepareIdentifierDocHover(viewer, pointerOffset);
            if (result == null && annotationOffset != pointerOffset)
                result = prepareIdentifierDocHover(viewer, annotationOffset);
            IdentifierDocHoverOpen prepared = result;
            if (!monitor.isCanceled() && !display.isDisposed())
                display.asyncExec(() -> {
                    if (widget.isDisposed() || manager.find(ANNOTATION_SYNTAX_HELP) != pending)
                        return;
                    if (manager instanceof ToolBarManager toolbar
                        && (toolbar.getControl() == null || toolbar.getControl().isDisposed()))
                        return;
                    manager.remove(pending);
                    if (prepared == null || !isIdentifierDocCurrent(viewer, document, stamp))
                        return;
                    Action action = newAnnotationSyntaxHelpAction(viewer, document, stamp, prepared);
                    String preferencesId = "tormozit.comfort.annPreferences"; //$NON-NLS-1$
                    if (manager.find(preferencesId) != null)
                        manager.insertBefore(preferencesId, action);
                    else
                        manager.add(action);
                    manager.update(true);
                    layoutNavToolbar(manager);
                });
            return Status.OK_STATUS;
        });
        job.setSystem(true);
        job.schedule();
    }

    private static boolean isIdentifierDocCurrent(ISourceViewer viewer, IDocument document, long stamp)
    {
        return viewer.getDocument() == document && (!(document instanceof IDocumentExtension4 versioned)
            || versioned.getModificationStamp() == stamp);
    }

    private static Action newAnnotationSyntaxHelpAction(ISourceViewer viewer, IDocument document, long stamp,
        IdentifierDocHoverOpen prepared)
    {
        Action action = new Action()
        {
            @Override
            public void run()
            {
                if (isIdentifierDocCurrent(viewer, document, stamp))
                    openIdentifierDocHover(viewer, prepared);
            }
        };
        action.setId(ANNOTATION_SYNTAX_HELP);
        ImageDescriptor icon = syntaxHelpImageDescriptor();
        if (icon != null)
            action.setImageDescriptor(icon);
        else
            action.setText("?"); //$NON-NLS-1$
        action.setToolTipText(TooltipText.wrap(viewer.getTextWidget(),
            "Открыть описание" + Global.pluginSignForTooltip())); //$NON-NLS-1$
        return action;
    }

    private static ImageDescriptor syntaxHelpImageDescriptor()
    {
        try
        {
            Bundle bundle = Platform.getBundle(BSL_UI_BUNDLE);
            if (bundle == null)
                return null;
            URL url = bundle.getEntry(SYNTAX_HELP_ICON);
            return url != null ? ImageDescriptor.createFromURL(url) : null;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    private static ActionContributionItem forceTextContribution(Action action)
    {
        ActionContributionItem item = new ActionContributionItem(action);
        item.setMode(ActionContributionItem.MODE_FORCE_TEXT);
        return item;
    }

    private static void removeAnnotationToolbarActions(IToolBarManager manager)
    {
        if (manager == null)
            return;
        IContributionItem prev = manager.find("tormozit.comfort.annNavPrev"); //$NON-NLS-1$
        if (prev != null)
            manager.remove(prev);
        IContributionItem page = manager.find("tormozit.comfort.annNavPage"); //$NON-NLS-1$
        if (page != null)
            manager.remove(page);
        IContributionItem next = manager.find("tormozit.comfort.annNavNext"); //$NON-NLS-1$
        if (next != null)
            manager.remove(next);
        IContributionItem syntax = manager.find(ANNOTATION_SYNTAX_HELP);
        if (syntax != null)
            manager.remove(syntax);
        IContributionItem preferences = manager.find("tormozit.comfort.annPreferences"); //$NON-NLS-1$
        if (preferences != null)
            manager.remove(preferences);
    }

    private static int resolveAnnotationOffset(ISourceViewer viewer, List<Annotation> list)
    {
        if (viewer == null || list == null || list.isEmpty())
            return -1;
        IAnnotationModel model = viewer.getAnnotationModel();
        if (model == null)
            return -1;
        for (Annotation a : list)
        {
            Position p = model.getPosition(a);
            if (p != null && !p.isDeleted)
                return p.getOffset();
        }
        return -1;
    }

    private static final class IdentifierDocHoverOpen
    {
        final Object info;
        final IInformationControlCreator creator;
        final IRegion region;

        IdentifierDocHoverOpen(Object info, IInformationControlCreator creator, IRegion region)
        {
            this.info = info;
            this.creator = creator;
            this.region = region;
        }
    }

    private static IdentifierDocHoverOpen prepareIdentifierDocHover(ISourceViewer viewer, int offset)
    {
        if (viewer == null || offset < 0)
            return null;
        try
        {
            if (!(viewer.getDocument() instanceof IXtextDocument xdoc))
                return null;
            URI resourceUri = xdoc.getResourceURI();
            if (resourceUri == null)
                return null;
            IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(resourceUri);
            if (rsp == null)
                return null;
            IEObjectHover hover = rsp.get(IEObjectHover.class);
            if (!(hover instanceof BslDispatchingEObjectTextHover bslHover))
                return null;
            IRegion region = bslHover.getHoverRegion(viewer, offset);
            if (region == null)
                region = new Region(offset, 1);
            Object info = BslEditorHoverHook.readIdentifierDocumentation(bslHover, viewer, region, xdoc);
            if (info == null)
                return null;
            String html = IrBslHoverHtml.readHtml(info);
            if (html == null || html.isBlank())
                return null;
            String fragment = IrBslHoverHtml.extractInsertableFragment(html);
            fragment = IrBslHoverHtml.stripIrEmbeddedChrome(fragment);
            String plain = fragment.replaceAll("(?is)<[^>]+>", "").trim(); //$NON-NLS-1$ //$NON-NLS-2$
            if (plain.isBlank())
                return null;
            IInformationControlCreator creator = bslHover.getHoverControlCreator();
            if (creator == null)
                return null;
            return new IdentifierDocHoverOpen(info, creator, region);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * Закрыть sticky annotation hover и показать описание по offset исходного popup.
     * Отдельный presenter: constraints копируются с {@code fTextHoverManager}, без
     * mouse-{@code computeInformation} (иначе контент прыгает под указатель).
     */
    private static void openIdentifierDocHover(ISourceViewer viewer, IdentifierDocHoverOpen prepared)
    {
        StyledText widget = viewer != null ? viewer.getTextWidget() : null;
        if (widget == null || widget.isDisposed())
            return;
        int request = ++identifierDocRequest;
        IDocument document = viewer.getDocument();
        BslXtextEditor editor = null;
        for (EditorSession session : SESSIONS.values())
            if (session.viewer == viewer)
            {
                editor = session.editor;
                break;
            }
        if (editor == null)
        {
            ContentAssistSessionReloader reloader = ContentAssistSessionReloader.forDocument(document);
            editor = reloader != null ? reloader.getBslEditor() : null;
        }
        if (editor == null)
            return;

        BslXtextEditor targetEditor = editor;
        Display display = widget.getDisplay();
        IDocumentExtension4 versioned = document instanceof IDocumentExtension4 extension ? extension : null;
        long stamp = versioned != null
            ? versioned.getModificationStamp() : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
        String availabilityColor = PlatformWordAvailability.recentColor();
        closeAnnotationHover(viewer);
        Job job = Job.create("Комфорт: описание идентификатора", monitor -> { //$NON-NLS-1$
            Object info;
            try
            {
                BslExpressionDetails.request(prepared.info, null, viewer, prepared.region.getOffset());
                info = BslEditorHoverHook.decorateIdentifierDocumentation(targetEditor, viewer, prepared.region,
                    prepared.info, availabilityColor);
            }
            catch (RuntimeException | LinkageError ignored)
            {
                return Status.CANCEL_STATUS;
            }
            if (!monitor.isCanceled() && !display.isDisposed())
                display.asyncExec(() -> {
                    // При закрытии подсказки аннотации рабочая область может ещё не вернуть фокус редактору.
                    if (request == identifierDocRequest && !widget.isDisposed()
                        && viewer.getDocument() == document && (versioned == null || versioned.getModificationStamp() == stamp))
                        showPreparedIdentifierDocHover(viewer,
                            new IdentifierDocHoverOpen(info, prepared.creator, prepared.region));
                });
            return Status.OK_STATUS;
        });
        job.setSystem(true);
        job.schedule();
    }

    /**
     * Модельный offset символа под указателем в момент срабатывания подсказки (issue 952):
     * последнее {@code fHoverEvent} штатного менеджера подсказок редактора. -1 — не определён.
     */
    private static int resolveHoverPointerOffset(ISourceViewer viewer)
    {
        try
        {
            StyledText widget = viewer != null ? viewer.getTextWidget() : null;
            if (widget == null || widget.isDisposed())
                return -1;
            Object manager = Global.getField(viewer, "fTextHoverManager"); //$NON-NLS-1$
            Object event = manager != null ? Global.getField(manager, "fHoverEvent") : null; //$NON-NLS-1$
            if (!(event instanceof org.eclipse.swt.events.MouseEvent mouse))
                return -1;
            int widgetOffset = widget.getOffsetAtPoint(new Point(mouse.x, mouse.y));
            if (widgetOffset >= 0 && viewer instanceof ITextViewerExtension5 ext5)
                return ext5.widgetOffset2ModelOffset(widgetOffset);
            return widgetOffset;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    private static void showPreparedIdentifierDocHover(ISourceViewer viewer,
        IdentifierDocHoverOpen prepared)
    {
        if (viewer == null || prepared == null)
            return;
        try
        {
            StyledText widget = viewer.getTextWidget();
            if (widget == null || widget.isDisposed())
                return;
            Rectangle area = subjectAreaForRegion(viewer, prepared.region);
            if (area == null)
            {
                return;
            }
            disposeIdentifierDocPresenter();
            // Иначе штатный mouse-hover открывает второй попап поверх нашего.
            suppressEditorTextHovers(viewer);
            IdentifierDocHoverPresenter presenter =
                new IdentifierDocHoverPresenter(IrBslHoverHtml.wrapCreator(prepared.creator), viewer);
            Object srcMgr = Global.getField(viewer, "fTextHoverManager"); //$NON-NLS-1$
            copyHoverSizeConstraints(srcMgr, presenter);
            presenter.install(widget);
            presenter.show(prepared.info, area);
            identifierDocPresenter = presenter;
        }
        catch (Exception ignored)
        {
            restoreEditorTextHovers(viewer);
        }
    }

    private static void suppressEditorTextHovers(ISourceViewer viewer)
    {
        if (viewer == null)
            return;
        for (String field : new String[] { "fTextHoverManager", "fInformationPresenter" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Object mgr = Global.getField(viewer, field);
            if (!(mgr instanceof AbstractInformationControlManager aim))
                continue;
            try
            {
                aim.disposeInformationControl();
                aim.setEnabled(false);
            }
            catch (Exception ignored)
            {
            }
        }
    }

    private static void restoreEditorTextHovers(ISourceViewer viewer)
    {
        if (viewer == null)
            return;
        // Уважать глобальный тумблер «Подсказки при наведении»: если он выключен,
        // после закрытия собственного presenter-а text-hover не включаем обратно
        // (fInformationPresenter — Ctrl+hover/Ctrl+F2, он под тумблер не попадает).
        boolean textHoverEnabled = BslHoverHintState.isHoverHintsCurrentlyEnabled();
        for (String field : new String[] { "fTextHoverManager", "fInformationPresenter" }) //$NON-NLS-1$ //$NON-NLS-2$
        {
            Object mgr = Global.getField(viewer, field);
            if (!(mgr instanceof AbstractInformationControlManager aim))
                continue;
            try
            {
                boolean enable = "fTextHoverManager".equals(field) ? textHoverEnabled : true; //$NON-NLS-1$
                aim.setEnabled(enable);
            }
            catch (Exception ignored)
            {
            }
        }
    }

    private static void copyHoverSizeConstraints(Object fromManager,
        AbstractInformationControlManager to)
    {
        if (fromManager == null || to == null)
            return;
        try
        {
            Object w = Global.getField(fromManager, "fWidthConstraint"); //$NON-NLS-1$
            Object h = Global.getField(fromManager, "fHeightConstraint"); //$NON-NLS-1$
            Object min = Global.getField(fromManager, "fEnforceAsMinimalSize"); //$NON-NLS-1$
            Object max = Global.getField(fromManager, "fEnforceAsMaximalSize"); //$NON-NLS-1$
            if (w instanceof Integer width && h instanceof Integer height)
            {
                to.setSizeConstraints(width, height,
                    Boolean.TRUE.equals(min), Boolean.TRUE.equals(max));
            }
            Object mx = Global.getField(fromManager, "fMarginX"); //$NON-NLS-1$
            Object my = Global.getField(fromManager, "fMarginY"); //$NON-NLS-1$
            if (mx instanceof Integer marginX && my instanceof Integer marginY)
                to.setMargins(marginX, marginY);
        }
        catch (Exception ignored)
        {
        }
    }

    private static void disposeIdentifierDocPresenter()
    {
        IdentifierDocHoverPresenter prev = identifierDocPresenter;
        identifierDocPresenter = null;
        if (prev == null)
            return;
        ISourceViewer viewer = prev.viewer;
        try
        {
            prev.disposeInformationControl();
            prev.dispose();
        }
        catch (Exception ignored)
        {
        }
        restoreEditorTextHovers(viewer);
    }

    /**
     * Presenter описания идентификатора: constraints как у editor hover,
     * без пересчёта по текущей мыши. Closer — клик снаружи / Esc
     * ({@link AbstractInformationControlManager} сам closer не ставит).
     */
    private static final class IdentifierDocHoverPresenter extends AbstractInformationControlManager
    {
        private final ISourceViewer viewer;
        private Object pendingInfo;
        private Rectangle pendingArea;
        private final InformationControlReplacer replacer;
        private final DocHoverCloser closer = new DocHoverCloser();
        private boolean replacing;

        IdentifierDocHoverPresenter(IInformationControlCreator creator, ISourceViewer viewer)
        {
            super(creator);
            this.viewer = viewer;
            setCloser(closer);
            replacer = new InformationControlReplacer(creator);
            getInternalAccessor().setInformationControlReplacer(replacer);
        }

        @Override
        public void install(Control subject)
        {
            super.install(subject);
            replacer.install(subject);
        }

        /** JFace сохраняет содержимое и границы при переходе в фокусируемый контрол. */
        private void enrichInformationControl(IInformationControl control)
        {
            if (replacing || !getInternalAccessor().canReplace(control))
                return;
            Rectangle area = pendingArea;
            replacing = true;
            try
            {
                getInternalAccessor().replaceInformationControl(false);
            }
            finally
            {
                replacing = false;
            }
            IInformationControl enriched = replacer.getInternalAccessor().getCurrentInformationControl();
            if (enriched instanceof IInformationControlExtension5 ext5 && ext5.isVisible())
            {
                closer.setInformationControl(enriched);
                closer.start(area);
            }
            else
                hideInformationControl();
        }

        void show(Object info, Rectangle subjectArea)
        {
            pendingInfo = info;
            pendingArea = subjectArea;
            setInformation(info, subjectArea);
        }

        @Override
        protected void computeInformation()
        {
            if (pendingInfo != null && pendingArea != null)
                setInformation(pendingInfo, pendingArea);
            else
                setInformation((Object) null, null);
        }

        @Override
        protected void hideInformationControl()
        {
            super.hideInformationControl();
            // replaceInformationControl скрывает исходный контрол после показа нового.
            // В этот момент подсказка ещё открыта, штатные hover-ы включать рано.
            if (replacing)
                return;
            replacer.disposeInformationControl();
            pendingInfo = null;
            pendingArea = null;
            if (identifierDocPresenter == this)
                identifierDocPresenter = null;
            restoreEditorTextHovers(viewer);
        }

        private final class DocHoverCloser
            implements IInformationControlCloser, Listener
        {
            private Control subjectControl;
            private IInformationControl informationControl;
            private Display display;
            private boolean active;
            private boolean enrichmentScheduled;

            @Override
            public void setSubjectControl(Control control)
            {
                subjectControl = control;
            }

            @Override
            public void setInformationControl(IInformationControl control)
            {
                informationControl = control;
            }

            @Override
            public void start(Rectangle subjectArea)
            {
                if (active)
                    return;
                active = true;
                display = subjectControl != null && !subjectControl.isDisposed()
                    ? subjectControl.getDisplay() : Display.getCurrent();
                if (display == null || display.isDisposed())
                    return;
                // Не закрывать тем же MouseDown, которым нажали кнопку toolbar.
                display.asyncExec(() ->
                {
                    if (!active || display.isDisposed())
                        return;
                    display.addFilter(SWT.MouseDown, this);
                    display.addFilter(SWT.KeyDown, this);
                    display.addFilter(SWT.MouseMove, this);
                    display.addFilter(SWT.MouseEnter, this);
                });
            }

            @Override
            public void stop()
            {
                if (!active)
                    return;
                active = false;
                enrichmentScheduled = false;
                if (display == null || display.isDisposed())
                    return;
                display.removeFilter(SWT.MouseDown, this);
                display.removeFilter(SWT.KeyDown, this);
                display.removeFilter(SWT.MouseMove, this);
                display.removeFilter(SWT.MouseEnter, this);
            }

            @Override
            public void handleEvent(org.eclipse.swt.widgets.Event event)
            {
                if (!active)
                    return;
                if (event.type == SWT.MouseMove || event.type == SWT.MouseEnter)
                {
                    IInformationControl control = informationControl;
                    if (!enrichmentScheduled && control instanceof IInformationControlExtension5 ext5
                        && event.widget instanceof Control hovered && ext5.containsControl(hovered)
                        && getInternalAccessor().canReplace(control))
                    {
                        enrichmentScheduled = true;
                        // Штатный AFTER_DELAY в JFace также ждёт 200 мс внутри подсказки.
                        display.timerExec(200, () ->
                        {
                            enrichmentScheduled = false;
                            if (active && informationControl == control && ext5.isVisible()
                                && control instanceof IInformationControlExtension3 ext3)
                            {
                                Rectangle bounds = ext3.getBounds();
                                if (bounds != null && bounds.contains(display.getCursorLocation()))
                                    enrichInformationControl(control);
                            }
                        });
                    }
                    return;
                }
                if (event.type == SWT.KeyDown && event.keyCode == SWT.ESC)
                {
                    hideInformationControl();
                    return;
                }
                if (event.type != SWT.MouseDown)
                    return;
                Shell shell = infoControlShell(informationControl);
                if (shell != null && !shell.isDisposed()
                    && event.widget instanceof Control clicked
                    && isControlUnderShell(clicked, shell))
                    return;
                hideInformationControl();
            }
        }
    }

    private static boolean isControlUnderShell(Control control, Shell shell)
    {
        for (Control c = control; c != null; c = c.getParent())
        {
            if (c == shell)
                return true;
        }
        return false;
    }

    /** Subject area в координатах text widget — как у {@code TextViewerHoverManager}. */
    private static Rectangle subjectAreaForRegion(ISourceViewer viewer, IRegion region)
    {
        if (viewer == null || region == null)
            return null;
        StyledText widget = viewer.getTextWidget();
        if (widget == null || widget.isDisposed())
            return null;
        int modelStart = region.getOffset();
        int modelEnd = modelStart + Math.max(region.getLength(), 1);
        int widgetStart = modelStart;
        int widgetEnd = modelEnd;
        if (viewer instanceof ITextViewerExtension5 ext5)
        {
            int mappedStart = ext5.modelOffset2WidgetOffset(modelStart);
            int mappedEnd = ext5.modelOffset2WidgetOffset(modelEnd);
            if (mappedStart >= 0)
                widgetStart = mappedStart;
            if (mappedEnd >= 0)
                widgetEnd = mappedEnd;
        }
        int charCount = widget.getCharCount();
        widgetStart = Math.max(0, Math.min(widgetStart, charCount));
        widgetEnd = Math.max(widgetStart + 1, Math.min(widgetEnd, charCount));
        try
        {
            Point p1 = widget.getLocationAtOffset(widgetStart);
            Point p2 = widget.getLocationAtOffset(widgetEnd);
            int lineH = widget.getLineHeight(widgetStart);
            return new Rectangle(p1.x, p1.y, Math.max(p2.x - p1.x, 1), lineH);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static void closeAnnotationHover(ISourceViewer viewer)
    {
        HoverControlRef hover = findHoverControlRef(viewer, false);
        if (hover == null)
            return;
        try
        {
            if (hover.control instanceof IInformationControl ic)
                ic.setVisible(false);
            if (hover.manager instanceof AbstractInformationControlManager mgr)
                mgr.disposeInformationControl();
            else if (hover.manager != null)
                Global.invoke(hover.manager, "disposeInformationControl"); //$NON-NLS-1$
            Object replacer = hover.manager != null
                ? Global.getField(hover.manager, "fInformationControlReplacer") : null; //$NON-NLS-1$
            if (replacer != null)
                Global.invoke(replacer, "disposeInformationControl"); //$NON-NLS-1$
        }
        catch (Exception ignored)
        {
        }
    }

    private static List<Annotation> expandAnnotationsAtOffset(ISourceViewer viewer,
        List<Annotation> seed)
    {
        if (viewer == null || seed == null || seed.isEmpty())
            return seed != null ? seed : List.of();
        IAnnotationModel model = viewer.getAnnotationModel();
        if (model == null)
            return seed;
        int offset = -1;
        int length = 1;
        for (Annotation ann : seed)
        {
            Position pos = model.getPosition(ann);
            if (pos != null && !pos.isDeleted)
            {
                offset = pos.getOffset();
                length = Math.max(pos.getLength(), 1);
                break;
            }
        }
        if (offset < 0)
            return seed;
        // Пересечение диапазонов: spelling на camelCase-сегменте иначе не попадает
        List<Annotation> all = collectAnnotationsOverlapping(viewer, offset, length);
        if (all.size() <= seed.size())
            return seed;
        List<Annotation> merged = new ArrayList<>(seed);
        for (Annotation ann : all)
        {
            if (indexOfAnnotation(merged, ann) < 0)
                merged.add(ann);
        }
        return merged;
    }


    /** Текущий AnnotationInfo sticky/hover: предпочитаем fInformation менеджера и sticky-control. */
    private static Object findLiveAnnotationInfo(ISourceViewer viewer, List<Annotation> annotations)
    {
        List<ISourceViewer> viewers = new ArrayList<>();
        if (viewer != null)
            viewers.add(viewer);
        for (EditorSession session : new ArrayList<>(SESSIONS.values()))
        {
            if (session != null && session.viewer != null && !viewers.contains(session.viewer))
                viewers.add(session.viewer);
        }
        for (ISourceViewer v : viewers)
        {
            Object[] managers = {
                Global.getField(v, "fTextHoverManager"), //$NON-NLS-1$
                Global.getField(v, "fInformationPresenter") //$NON-NLS-1$
            };
            for (Object mgr : managers)
            {
                if (mgr == null)
                    continue;
                Object info = Global.getField(mgr, "fInformation"); //$NON-NLS-1$
                if (annotationInfoMatches(info, annotations))
                    return info;
                HoverControlRef hover = findHoverControlRef(v, false);
                if (hover != null)
                {
                    Object input = Global.getField(hover.control, "fInput"); //$NON-NLS-1$
                    if (annotationInfoMatches(input, annotations))
                        return input;
                }
            }
        }
        return null;
    }

    private static boolean annotationInfoMatches(Object info, List<Annotation> annotations)
    {
        if (!isAnnotationInfo(info) || annotations == null)
            return false;
        Object ann = Global.getField(info, "annotation"); //$NON-NLS-1$
        if (!(ann instanceof Annotation annotation))
            return false;
        if (annotations.contains(annotation))
            return true;
        return indexOfAnnotation(annotations, annotation) >= 0;
    }

    /** @return число proposals после фильтра, или -1 если info не трогали */
    private static int applyProposalFilterToInfo(Object info, ISourceViewer viewer,
        List<Annotation> atOffset)
    {
        if (!isAnnotationInfo(info))
            return -1;
        Object annObj = Global.getField(info, "annotation"); //$NON-NLS-1$
        Object propsObj = Global.getField(info, "proposals"); //$NON-NLS-1$
        if (!(annObj instanceof Annotation annotation))
            return -1;
        // Живая отметка запроса (issue 837): штатные исправления по позиции — от хаба, вместо
        // них — своё подавление хаба (issue 870).
        if (BslQueryLiteralSupport.isLiveQueryAnnotation(annotation))
        {
            ICompletionProposal[] live = propsObj instanceof ICompletionProposal[] ready && hasIssue176Proposal(ready)
                ? ready : BslQueryLiteralSupport.liveQueryProposals(annotation);
            Global.setFieldForce(info, "proposals", live); //$NON-NLS-1$
            if (viewer != null && !hasIssue176Proposal(live) && BslQueryLiteralSupport.hasQueryNameCandidates(annotation))
                prepareAnnotationHoverFixes(info, viewer, annotation, live);
            return live.length;
        }
        ICompletionProposal[] merged = propsObj instanceof ICompletionProposal[] arr
            ? arr : new ICompletionProposal[0];
        ICompletionProposal[] fromMerged = withoutComfortSpellingProposals(merged);
        ICompletionProposal[] cached = viewer != null ? NON_SPELL_PROPOSALS.get(viewer) : null;
        boolean spellingPage = annotation instanceof SpellingAnnotation;
        boolean prepareFixes = !spellingPage && viewer != null;
        ICompletionProposal[] nonSpelling;
        ICompletionProposal[] filtered;
        if (spellingPage)
        {
            // Страница орфографии: не затираем кэш non-spelling пустым результатом фильтра
            nonSpelling = cached != null && cached.length > 0 ? cached : fromMerged;
            filtered = proposalsForAnnotation(annotation, viewer, nonSpelling);
        }
        else
        {
            nonSpelling = fromMerged.length > 0 ? fromMerged
                : (cached != null ? cached : fromMerged);
            // «Заменить на …» уже в этом AnnotationInfo (фоновый расчёт). Пересчёт
            // из fillToolBar его теряет — оставляем готовые ссылки этой же отметки.
            ICompletionProposal[] alreadySimilar = issue176Proposals(fromMerged);
            filtered = prepareFixes ? fromMerged
                : proposalsForAnnotation(annotation, viewer, nonSpelling, alreadySimilar.length > 0);
            if (alreadySimilar.length > 0 && !hasIssue176Proposal(filtered))
                filtered = appendProposals(filtered, alreadySimilar);
            if (filtered.length > 0 && viewer != null)
                NON_SPELL_PROPOSALS.put(viewer, filtered);
            else if (!prepareFixes && nonSpelling.length > 0)
                filtered = nonSpelling;
        }
        int index = indexOfAnnotation(atOffset, annotation);
        if (index < 0)
            index = 0;
        if (viewer != null)
        {
            ICompletionProposal[] store = nonSpelling.length > 0 ? nonSpelling
                : (cached != null ? cached : nonSpelling);
            annotationHoverNav = new AnnotationHoverNavState(viewer, atOffset, store, index);
        }
        if (filtered != merged)
            Global.setFieldForce(info, "proposals", filtered); //$NON-NLS-1$
        if (prepareFixes)
            prepareAnnotationHoverFixes(info, viewer, annotation, filtered);
        return filtered.length;
    }

    private static void prepareAnnotationHoverFixes(Object info, ISourceViewer viewer,
        Annotation annotation, ICompletionProposal[] base)
    {
        if (!(viewer.getDocument() instanceof IDocumentExtension4 document))
            return;
        Display display = PlatformUI.getWorkbench().getDisplay();
        if (display.isDisposed())
            return;
        long stamp = document.getModificationStamp();
        synchronized (HOVER_FIX_REQUESTS)
        {
            var previous = HOVER_FIX_REQUESTS.get(info);
            if (previous != null && previous.get() == annotation)
                return;
            HOVER_FIX_REQUESTS.put(info, new java.lang.ref.WeakReference<>(annotation));
        }
        Job.createSystem("Комфорт: исправления для подсказки проблемы", monitor -> {
            long started = System.nanoTime();
            ICompletionProposal[] proposals = base;
            Issue issue = annotation instanceof XtextAnnotation xtext ? xtext.getIssue() : null;
            Global.tempLog("bsl-problem-hover-dispatch", issue == null ? "text=" + annotation.getText() //$NON-NLS-1$ //$NON-NLS-2$
                : "code=" + issue.getCode() + " uri=" + issue.getUriToProblem() + " offset=" + issue.getOffset() //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " text=" + issue.getMessage()); //$NON-NLS-1$
            try
            {
                if (!monitor.isCanceled() && document.getModificationStamp() == stamp)
                    proposals = proposalsForAnnotation(annotation, viewer, base, hasIssue176Proposal(base));
            }
            finally
            {
                Global.tempLog("bsl-problem-hover-dispatch", "quick fixes prepared stamp=" + stamp //$NON-NLS-1$ //$NON-NLS-2$
                    + " native=" + base.length + " total=" + proposals.length //$NON-NLS-1$ //$NON-NLS-2$
                    + " ms=" + (System.nanoTime() - started) / 1_000_000L); //$NON-NLS-1$
            }
            if (monitor.isCanceled() || display.isDisposed() || Arrays.equals(base, proposals))
                return;
            ICompletionProposal[] ready = proposals;
            display.asyncExec(() -> {
                if (viewer.getDocument() != document || document.getModificationStamp() != stamp
                    || annotation.isMarkedDeleted() || Global.getField(info, "annotation") != annotation) //$NON-NLS-1$
                    return;
                boolean stored = Global.setFieldForce(info, "proposals", ready); //$NON-NLS-1$
                var model = viewer.getAnnotationModel();
                Position position = model == null ? null : model.getPosition(annotation);
                if (stored && position != null && !position.isDeleted)
                    refreshAnnotationHover(viewer, annotation, position, ready, info);
            });
        }).schedule();
    }

    private static ISourceViewer findViewerForAnnotations(List<Annotation> annotations)
    {
        ISourceViewer active = resolveActiveBslViewer();
        if (active != null && annotationModelContains(active, annotations))
            return active;
        for (EditorSession session : new ArrayList<>(SESSIONS.values()))
        {
            if (session != null && session.viewer != null
                && annotationModelContains(session.viewer, annotations))
                return session.viewer;
        }
        return active;
    }

    private static boolean annotationModelContains(ISourceViewer viewer, List<Annotation> annotations)
    {
        if (viewer == null || annotations == null || annotations.isEmpty())
            return false;
        IAnnotationModel model = viewer.getAnnotationModel();
        if (model == null)
            return false;
        for (Annotation ann : annotations)
        {
            if (ann != null && model.getPosition(ann) != null)
                return true;
        }
        return false;
    }

    /** Сигнатура последнего setInput — не дёргать UI повторно тем же списком. */
    private static volatile String lastHoverProposalSig;
    /** Последние известные границы spelling hover (до dispose после клика proposal). */
    private static volatile Rectangle lastSpellingHoverBounds;
    /** Защита от reentrant setInput (fillToolBar → getProposals → refresh → setInput). */
    private static int hoverSetInputDepth;
    /** Макс. высота sticky-hover за сессию одного control — при смене маркера не сжимаем. */
    private static int annotationHoverMaxHeight;
    private static Object annotationHoverSizeControl;

    /**
     * Подгоняет размер sticky-hover: ширина по hint, высота только растёт
     * (кнопки навигации меньше скачут при переключении маркеров).
     */
    private static void applyHoverSizeGrowOnly(Object control)
    {
        if (!(control instanceof IInformationControl ic))
            return;
        Point hint = ic.computeSizeHint();
        if (hint == null)
            return;
        if (control != annotationHoverSizeControl)
        {
            annotationHoverSizeControl = control;
            annotationHoverMaxHeight = 0;
        }
        int curH = 0;
        Object shell = Global.invoke(control, "getShell"); //$NON-NLS-1$
        if (shell instanceof Shell s && !s.isDisposed())
        {
            curH = s.getSize().y;
            rememberSpellingHoverShellBounds(s.getBounds());
        }
        int h = Math.max(annotationHoverMaxHeight, Math.max(curH, hint.y));
        annotationHoverMaxHeight = h;
        ic.setSize(hint.x, h);
        rememberHoverControlBounds(control);
    }

    private static String proposalSignature(ICompletionProposal[] proposals)
    {
        if (proposals == null || proposals.length == 0)
            return ""; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder(proposals.length * 16);
        for (ICompletionProposal p : proposals)
        {
            if (sb.length() > 0)
                sb.append('|');
            if (p == null)
                continue;
            String d = p.getDisplayString();
            sb.append(d != null ? d : p.getClass().getSimpleName());
        }
        return sb.toString();
    }

    private static Object findVisibleHoverControl(ISourceViewer viewer)
    {
        HoverControlRef ref = findVisibleHoverControlRef(viewer);
        return ref != null ? ref.control : null;
    }

    /**
     * Границы shell annotation/sticky hover BSL. Сначала живой control (в т.ч. скрытый),
     * иначе последний кэш — к клику proposal hover уже dispose.
     */
    static Rectangle peekSpellingHoverShellBounds()
    {
        for (EditorSession session : SESSIONS.values())
        {
            if (session == null || session.viewer == null)
                continue;
            HoverControlRef ref = findHoverControlRef(session.viewer, false);
            if (ref == null)
                continue;
            Shell shell = infoControlShell(ref.control);
            if (shell == null || shell.isDisposed())
                continue;
            Rectangle b = shell.getBounds();
            if (b.width > 0 && b.height > 0)
            {
                rememberSpellingHoverShellBounds(b);
                return new Rectangle(b.x, b.y, b.width, b.height);
            }
        }
        Rectangle cached = lastSpellingHoverBounds;
        if (cached == null)
            return null;
        return new Rectangle(cached.x, cached.y, cached.width, cached.height);
    }

    private static void rememberSpellingHoverShellBounds(Rectangle b)
    {
        if (b == null || b.width < 80 || b.height < 40 || b.width >= 700 || b.height >= 500)
            return;
        lastSpellingHoverBounds = new Rectangle(b.x, b.y, b.width, b.height);
    }

    private static HoverControlRef findVisibleHoverControlRef(ISourceViewer viewer)
    {
        return findHoverControlRef(viewer, true);
    }

    /**
     * @param requireVisible {@code false} — во время {@code fillToolBar} shell ещё может
     *                       быть не visible; для навигации по клику тоже надёжнее.
     *                       Sticky (replacer) предпочтительнее основного hover-control.
     */
    private static HoverControlRef findHoverControlRef(ISourceViewer viewer, boolean requireVisible)
    {
        return findHoverControlRef(viewer, requireVisible, null);
    }

    private static HoverControlRef findHoverControlRef(ISourceViewer viewer, boolean requireVisible, Object input)
    {
        if (viewer == null)
            return null;
        Object[] managers = {
            Global.getField(viewer, "fTextHoverManager"), //$NON-NLS-1$
            Global.getField(viewer, "fInformationPresenter") //$NON-NLS-1$
        };
        // 1) sticky
        for (Object manager : managers)
        {
            if (manager == null)
                continue;
            Object replacer = Global.getField(manager, "fInformationControlReplacer"); //$NON-NLS-1$
            if (replacer == null)
                continue;
            Object sticky = Global.getField(replacer, "fInformationControl"); //$NON-NLS-1$
            if (isUsableInfoControl(sticky, requireVisible)
                && (input == null || Global.getField(sticky, "fInput") == input)) //$NON-NLS-1$
            {
                rememberHoverControlBounds(sticky);
                return new HoverControlRef(sticky, manager);
            }
        }
        // 2) обычный hover
        for (Object manager : managers)
        {
            if (manager == null)
                continue;
            Object control = Global.getField(manager, "fInformationControl"); //$NON-NLS-1$
            if (isUsableInfoControl(control, requireVisible)
                && (input == null || Global.getField(control, "fInput") == input)) //$NON-NLS-1$
            {
                rememberHoverControlBounds(control);
                return new HoverControlRef(control, manager);
            }
        }
        return null;
    }

    private static void rememberHoverControlBounds(Object control)
    {
        Shell shell = infoControlShell(control);
        if (shell == null || shell.isDisposed())
            return;
        rememberSpellingHoverShellBounds(shell.getBounds());
    }

    private static boolean isVisibleInfoControl(Object control)
    {
        return isUsableInfoControl(control, true);
    }

    private static boolean isUsableInfoControl(Object control, boolean requireVisible)
    {
        if (!(control instanceof IInformationControl))
            return false;
        Shell shell = infoControlShell(control);
        if (shell == null || shell.isDisposed())
            return false;
        return !requireVisible || shell.isVisible();
    }

    private static Shell infoControlShell(Object control)
    {
        try
        {
            Object shell = Global.invoke(control, "getShell"); //$NON-NLS-1$
            if (shell instanceof Shell s)
                return s;
        }
        catch (Exception ignored)
        {
        }
        Object field = Global.getField(control, "fShell"); //$NON-NLS-1$
        return field instanceof Shell s ? s : null;
    }

    private static void rescheduleAllSessions()
    {
        for (EditorSession session : new ArrayList<>(SESSIONS.values()))
        {
            if (session != null)
                session.schedule(0);
        }
    }

    /**
     * После изменения пользовательского словаря: снять/пересчитать аннотации
     * с данным словом во всех открытых модулях.
     */
    static void onUserDictionaryChanged(String word, boolean added)
    {
        if (word == null || word.isEmpty())
        {
            SUGGEST_SESSIONS.clear();
            rescheduleAllSessions();
            return;
        }
        SUGGEST_SESSIONS.remove(word.toLowerCase(java.util.Locale.ROOT));
        if (added)
        {
            for (EditorSession session : new ArrayList<>(SESSIONS.values()))
            {
                if (session == null || session.viewer == null)
                    continue;
                SpellingProblem.removeAll(session.viewer, word);
            }
        }
        rescheduleAllSessions();
    }

    private static void wrapAnnotationHover(ISourceViewer viewer)
    {
        if (!(viewer instanceof SourceViewer sourceViewer))
            return;
        @SuppressWarnings("unchecked")
        Map<Object, ITextHover> hovers =
            (Map<Object, ITextHover>) Global.getField(sourceViewer, "fTextHovers"); //$NON-NLS-1$
        if (hovers == null || hovers.isEmpty())
            return;
        boolean wrapped = false;
        int candidates = 0;
        for (Map.Entry<Object, ITextHover> entry : hovers.entrySet())
        {
            ITextHover hover = entry.getValue();
            if (hover instanceof AnnotationHoverProposalFilter)
            {
                wrapped = true;
                continue;
            }
            // Любой hover, который может вернуть AnnotationInfo (в т.ч. composite/dispatch).
            if (hover == null)
                continue;
            candidates++;
            entry.setValue(new AnnotationHoverProposalFilter(hover));
            wrapped = true;
        }
        if (wrapped)
        {
            sourceViewer.setData(ANNOTATION_HOVER_WRAP_KEY, Boolean.TRUE);
            Object manager = Global.getField(sourceViewer, "fTextHoverManager"); //$NON-NLS-1$
            if (manager != null)
                Global.setField(manager, "fTextHover", null); //$NON-NLS-1$
        }
    }

    /**
     * Фильтр proposals в annotation hover: орфография Comfort не попадает в hover
     * ошибки валидации; для spelling-победителя — только её proposals.
     */
    private static final class AnnotationHoverProposalFilter
        implements ITextHover, ITextHoverExtension, ITextHoverExtension2
    {
        private final ITextHover delegate;
        private final ITextHoverExtension delegateExt;
        private final ITextHoverExtension2 delegateExt2;

        AnnotationHoverProposalFilter(ITextHover delegate)
        {
            this.delegate = delegate;
            this.delegateExt = delegate instanceof ITextHoverExtension ext ? ext : null;
            this.delegateExt2 = delegate instanceof ITextHoverExtension2 ext2 ? ext2 : null;
        }

        @Override
        public IRegion getHoverRegion(ITextViewer textViewer, int offset)
        {
            return delegate.getHoverRegion(textViewer, offset);
        }

        @Override
        public String getHoverInfo(ITextViewer textViewer, IRegion hoverRegion)
        {
            Object info = getHoverInfo2(textViewer, hoverRegion);
            return info != null ? String.valueOf(info) : null;
        }

        @Override
        public Object getHoverInfo2(ITextViewer textViewer, IRegion hoverRegion)
        {
            Object info = delegateExt2 != null
                ? delegateExt2.getHoverInfo2(textViewer, hoverRegion)
                : null;
            if (!isAnnotationInfo(info) || !(textViewer instanceof ISourceViewer viewer))
                return info;
            return filterAnnotationInfoProposals(info, viewer, hoverRegion);
        }

        @Override
        public org.eclipse.jface.text.IInformationControlCreator getHoverControlCreator()
        {
            return delegateExt != null ? delegateExt.getHoverControlCreator() : null;
        }
    }

    private static Object filterAnnotationInfoProposals(Object info, ISourceViewer viewer,
        IRegion hoverRegion)
    {
        Object posObj = Global.getField(info, "position"); //$NON-NLS-1$
        int offset = hoverRegion != null ? hoverRegion.getOffset()
            : (posObj instanceof Position p ? p.getOffset() : -1);
        List<Annotation> atOffset = offset >= 0
            ? collectAnnotationsAtOffset(viewer, offset) : List.of();
        applyProposalFilterToInfo(info, viewer, atOffset);
        return info;
    }

    private static List<Annotation> collectAnnotationsAtOffset(ISourceViewer viewer, int offset)
    {
        return collectAnnotationsOverlapping(viewer, offset, 1);
    }

    private static List<Annotation> collectAnnotationsOverlapping(ISourceViewer viewer, int offset,
        int length)
    {
        List<Annotation> result = new ArrayList<>();
        if (viewer == null)
            return result;
        IAnnotationModel model = viewer.getAnnotationModel();
        if (model == null)
            return result;
        int end = offset + Math.max(length, 1);
        Iterator<?> it = model.getAnnotationIterator();
        while (it.hasNext())
        {
            Object next = it.next();
            if (!(next instanceof Annotation ann) || ann.isMarkedDeleted())
                continue;
            Position pos = model.getPosition(ann);
            if (pos == null || pos.isDeleted)
                continue;
            int posEnd = pos.getOffset() + Math.max(pos.getLength(), 1);
            if (posEnd <= offset || pos.getOffset() >= end)
                continue;
            String type = ann.getType();
            if (type == null)
                continue;
            // Как AbstractProblemHover.isHandled: error/warning/info/spelling
            if (type.contains("error") || type.contains("warning") || type.contains("info") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                || type.contains("spelling") || ann instanceof SpellingAnnotation) //$NON-NLS-1$
                result.add(ann);
        }
        return result;
    }

    private static int indexOfAnnotation(List<Annotation> list, Annotation annotation)
    {
        if (list == null || annotation == null)
            return -1;
        for (int i = 0; i < list.size(); i++)
        {
            if (list.get(i) == annotation)
                return i;
        }
        return -1;
    }

    private static final class AnnotationHoverNavState
    {
        final ISourceViewer viewer;
        final List<Annotation> annotations;
        final ICompletionProposal[] nonSpellingProposals;
        int index;

        AnnotationHoverNavState(ISourceViewer viewer, List<Annotation> annotations,
            ICompletionProposal[] nonSpellingProposals, int index)
        {
            this.viewer = viewer;
            this.annotations = annotations != null ? List.copyOf(annotations) : List.of();
            this.nonSpellingProposals = nonSpellingProposals != null
                ? nonSpellingProposals : new ICompletionProposal[0];
            this.index = index;
        }
    }

    private static final class AnnotationNavAction extends Action
    {
        private final boolean forward;
        private final List<Annotation> annotations;
        private final ISourceViewer viewer;

        AnnotationNavAction(boolean forward, List<Annotation> annotations, ISourceViewer viewer)
        {
            this.forward = forward;
            this.annotations = annotations;
            this.viewer = viewer;
            setId(forward ? "tormozit.comfort.annNavNext" : "tormozit.comfort.annNavPrev"); //$NON-NLS-1$ //$NON-NLS-2$
            setToolTipText(forward ? "Следующий маркер" : "Предыдущий маркер"); //$NON-NLS-1$ //$NON-NLS-2$
            // Только текст: иконки в status-toolbar sticky hover после setInput пропадают.
            setText(forward ? " ▶ " : " ◀ "); //$NON-NLS-1$ //$NON-NLS-2$
        }

        @Override
        public void run()
        {
            navigateAnnotationHover(forward, annotations, viewer);
        }
    }

    /**
     * Аннотация, которую сейчас показывает подсказка маркеров ({@code fInput} окна) —
     * текущая страница навигации «◀ n/m ▶». {@code null}, если окно не найдено.
     */
    static Annotation currentAnnotationHoverAnnotation(Collection<Annotation> annotations)
    {
        ISourceViewer viewer = annotations != null && !annotations.isEmpty()
            ? findViewerForAnnotations(new ArrayList<>(annotations)) : null;
        if (viewer == null)
            viewer = resolveActiveBslViewer();
        HoverControlRef hover = findHoverControlRef(viewer, false);
        if (hover == null)
            return null;
        Object info = Global.getField(hover.control, "fInput"); //$NON-NLS-1$
        if (info == null && hover.manager != null)
            info = Global.getField(hover.manager, "fInformation"); //$NON-NLS-1$
        if (!isAnnotationInfo(info))
            return null;
        return Global.getField(info, "annotation") instanceof Annotation a ? a : null; //$NON-NLS-1$
    }

    private static void navigateAnnotationHover(boolean forward, List<Annotation> annotations,
        ISourceViewer actionViewer)
    {
        if (annotations == null || annotations.size() < 2)
        {
            return;
        }
        AnnotationHoverNavState state = annotationHoverNav;
        ISourceViewer viewer = actionViewer;
        if (viewer == null && state != null)
            viewer = state.viewer;
        if (viewer == null)
            viewer = findViewerForAnnotations(new ArrayList<>(annotations));
        if (viewer == null)
            viewer = resolveActiveBslViewer();
        if (viewer == null)
        {
            return;
        }
        HoverControlRef hover = findHoverControlRef(viewer, false);
        if (hover == null || !(hover.control instanceof IInformationControlExtension2 ext2))
        {
            return;
        }
        Object curInfo = Global.getField(hover.control, "fInput"); //$NON-NLS-1$
        if (curInfo == null && hover.manager != null)
            curInfo = Global.getField(hover.manager, "fInformation"); //$NON-NLS-1$
        Annotation current = null;
        if (isAnnotationInfo(curInfo))
        {
            Object ann = Global.getField(curInfo, "annotation"); //$NON-NLS-1$
            if (ann instanceof Annotation a)
                current = a;
        }
        List<Annotation> list = new ArrayList<>(annotations);
        if (state != null && state.viewer == viewer && !state.annotations.isEmpty())
            list = state.annotations;
        int idx = indexOfAnnotation(list, current);
        if (idx < 0)
            idx = state != null ? state.index : 0;
        int next = forward ? (idx + 1) % list.size() : (idx - 1 + list.size()) % list.size();
        Annotation target = list.get(next);
        IAnnotationModel model = viewer.getAnnotationModel();
        if (model == null)
        {
            return;
        }
        Position position = model.getPosition(target);
        if (position == null || position.isDeleted)
        {
            return;
        }
        ICompletionProposal[] cached = NON_SPELL_PROPOSALS.get(viewer);
        ICompletionProposal[] nonSpell = state != null && state.nonSpellingProposals.length > 0
            ? state.nonSpellingProposals
            : (cached != null && cached.length > 0 ? cached : withoutComfortSpellingProposals(
                curInfo != null && Global.getField(curInfo, "proposals") instanceof ICompletionProposal[] arr //$NON-NLS-1$
                    ? arr : new ICompletionProposal[0]));
        // Замена относится к имени и позиции предыдущей отметки.
        if (target != current)
            nonSpell = withoutIssue176Proposals(nonSpell);
        if (!(target instanceof SpellingAnnotation) && nonSpell.length > 0)
            NON_SPELL_PROPOSALS.put(viewer, nonSpell);
        boolean prepareFixes = !(target instanceof SpellingAnnotation)
            && !BslQueryLiteralSupport.isLiveQueryAnnotation(target);
        ICompletionProposal[] proposals = prepareFixes ? nonSpell : proposalsForAnnotation(target, viewer, nonSpell);
        Object info = curInfo;
        boolean mutated = false;
        if (isAnnotationInfo(curInfo))
        {
            mutated = Global.setFieldForce(curInfo, "annotation", target); //$NON-NLS-1$
            mutated = Global.setFieldForce(curInfo, "position", position) || mutated; //$NON-NLS-1$
            mutated = Global.setFieldForce(curInfo, "proposals", proposals) || mutated; //$NON-NLS-1$
            info = curInfo;
        }
        if (!mutated || info == null)
            info = newAnnotationInfo(target, position, viewer, proposals);
        if (info == null)
        {
            return;
        }
        if (prepareFixes)
            prepareAnnotationHoverFixes(info, viewer, target, proposals);
        annotationHoverNav = new AnnotationHoverNavState(viewer, list, nonSpell, next);
        patchManagerInformation(hover.manager, info);
        // Сигнатура текущего setInput — async refresh с тем же списком не дублирует UI.
        lastHoverProposalSig = System.identityHashCode(hover.control) + ":" //$NON-NLS-1$
            + proposalSignature(proposals);
        hoverSetInputDepth++;
        try
        {
            ext2.setInput(info);
        }
        finally
        {
            hoverSetInputDepth--;
        }
        // setInput/fillToolBar: removeAll обнуляет ширину ToolBar — кнопки есть, но не видны.
        forceAnnotationNavToolbar(hover.control, list, viewer, next);
        applyHoverSizeGrowOnly(hover.control);
        // После setSize layout status-bar ещё раз (иначе ToolBar остаётся 0×0).
        Object controlRef = hover.control;
        List<Annotation> listRef = list;
        ISourceViewer viewerRef = viewer;
        int idxRef = next;
        Display display = Display.getCurrent();
        if (display != null)
        {
            display.asyncExec(() -> forceAnnotationNavToolbar(controlRef, listRef, viewerRef, idxRef));
        }
    }

    private static void forceAnnotationNavToolbar(Object control, List<Annotation> annotations,
        ISourceViewer viewer, int index)
    {
        if (control == null)
            return;
        try
        {
            Object tbm = Global.invoke(control, "getToolBarManager"); //$NON-NLS-1$
            if (!(tbm instanceof IToolBarManager))
                tbm = Global.getField(control, "fToolBarManager"); //$NON-NLS-1$
            if (!(tbm instanceof IToolBarManager manager))
            {
                return;
            }
            List<Annotation> list = annotations;
            if (list == null || list.isEmpty())
            {
                AnnotationHoverNavState state = annotationHoverNav;
                if (state != null && !state.annotations.isEmpty())
                    list = state.annotations;
            }
            if (list == null)
                list = List.of();
            int idx = index;
            if (list.size() >= 2 && (idx < 0 || idx >= list.size()))
            {
                AnnotationHoverNavState state = annotationHoverNav;
                idx = state != null ? state.index : 0;
            }
            if (list.isEmpty())
            {
                removeAnnotationToolbarActions(manager);
                manager.update(true);
                return;
            }
            addAnnotationToolbarActions(manager, list, viewer, idx);
            scheduleAnnotationSyntaxHelp(manager, viewer, -1, resolveAnnotationOffset(viewer, list));
            manager.update(true);
            layoutNavToolbar(manager);
        }
        catch (Exception e)
        {
        }
    }

    private static void layoutNavToolbar(IToolBarManager manager)
    {
        ToolBar tb = null;
        if (manager instanceof ToolBarManager tbm)
            tb = tbm.getControl();
        if (tb == null || tb.isDisposed())
            return;
        Composite parent = tb.getParent();
        if (parent != null && !parent.isDisposed())
        {
            parent.layout(true, true);
            Composite status = parent.getParent();
            if (status != null && !status.isDisposed())
                status.layout(true, true);
        }
    }

    private static ISourceViewer resolveActiveBslViewer()
    {
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return null;
            IWorkbenchPage page = window.getActivePage();
            if (page == null)
                return null;
            IEditorPart editor = page.getActiveEditor();
            if (editor instanceof BslXtextEditor bsl)
                return bsl.getInternalSourceViewer();
            if (editor instanceof DtGranularEditor<?> granular)
            {
                Object embedded = Global.invoke(granular, "getActiveEditorPage"); //$NON-NLS-1$
                if (embedded instanceof DtGranularEditorXtextEditorPage pageEd)
                {
                    Object inner = Global.invoke(pageEd, "getEditor"); //$NON-NLS-1$
                    if (inner instanceof BslXtextEditor bsl)
                        return bsl.getInternalSourceViewer();
                }
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }
}
